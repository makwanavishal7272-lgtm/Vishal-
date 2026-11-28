import { onRequest } from "firebase-functions/v2/https";
import { defineSecret } from "firebase-functions/params";
import * as admin from "firebase-admin";

admin.initializeApp();

const didApiKeySecret = defineSecret("DID_API_KEY");
const DID_BASE_URL = "https://api.d-id.com";

/**
 * Normalizes a D-ID API key into candidate HTTP Authorization headers.
 *
 * D-ID Studio issues keys in `<base64_email>:<password>` format which D-ID
 * expects directly as `Authorization: Basic <API_KEY>` (without Base64-encoding
 * the entire key a second time). If a raw `email@domain:password` credential
 * is supplied instead, standard Base64 HTTP Basic auth is used first.
 */
export function buildDidAuthHeaderCandidates(rawKey: string): string[] {
  const cleaned = rawKey.trim().replace(/^['"]|['"]$/g, "").trim();
  if (!cleaned) return [];

  if (/^(Basic|Bearer)\s+/i.test(cleaned)) {
    return [cleaned];
  }

  const colonIdx = cleaned.indexOf(":");
  if (colonIdx <= 0) {
    return [`Basic ${cleaned}`];
  }

  const left = cleaned.slice(0, colonIdx);
  const directBasic = `Basic ${cleaned}`;
  const base64Basic = `Basic ${Buffer.from(cleaned, "utf8").toString("base64")}`;

  // Plaintext email on left -> standard Base64 first, direct fallback second.
  // Otherwise (D-ID Studio's native base64_email:secret) -> direct Basic first, Base64 fallback second.
  return left.includes("@") ? [base64Basic, directBasic] : [directBasic, base64Basic];
}

async function fetchDidWithAuth(
  url: string,
  init: Omit<RequestInit, "headers"> & { headers?: Record<string, string> },
  rawKey: string
): Promise<Response> {
  const candidates = buildDidAuthHeaderCandidates(rawKey);
  if (candidates.length === 0) {
    throw new Error("EMPTY_DID_SECRET");
  }

  let lastResponse: Response | null = null;
  for (let i = 0; i < candidates.length; i++) {
    const response = await fetch(url, {
      ...init,
      headers: {
        ...(init.headers ?? {}),
        Authorization: candidates[i],
      },
    });
    if (response.status !== 401 || i === candidates.length - 1) {
      return response;
    }
    lastResponse = response;
  }
  return lastResponse!;
}

async function verifyFirebaseUser(authHeader: string | undefined): Promise<admin.auth.DecodedIdToken> {
  if (!authHeader || !authHeader.startsWith("Bearer ")) {
    throw new Error("MISSING_AUTH_TOKEN");
  }
  const idToken = authHeader.slice("Bearer ".length).trim();
  return admin.auth().verifyIdToken(idToken);
}

/**
 * Secure Firebase Cloud Functions v2 proxy for D-ID Talks API.
 * Keeps DID_API_KEY strictly on the server via Google Cloud Secret Manager
 * and verifies every caller using Firebase Auth ID tokens.
 *
 * Routes:
 *   GET  /health        -> Verifies server secret presence & live D-ID /credits auth
 *   GET  /credits       -> GET  https://api.d-id.com/credits
 *   POST /images        -> POST https://api.d-id.com/images
 *   POST /talks         -> POST https://api.d-id.com/talks
 *   GET  /talks/:talkId -> GET  https://api.d-id.com/talks/:talkId
 */
export const didProxy = onRequest(
  {
    region: "us-central1",
    timeoutSeconds: 120,
    secrets: [didApiKeySecret],
    cors: false,
  },
  async (req, res) => {
    try {
      await verifyFirebaseUser(req.headers.authorization);
    } catch {
      res.status(401).json({
        error_code: "FIREBASE_AUTH_REQUIRED",
        message: "Unauthorized: valid Firebase Auth token required.",
      });
      return;
    }

    const rawKey = didApiKeySecret.value()?.trim() ?? "";
    if (!rawKey || rawKey === "YOUR_DID_API_KEY") {
      res.status(503).json({
        error_code: "SERVER_SECRET_MISSING",
        message: "Server secret DID_API_KEY is not configured in Google Cloud Secret Manager.",
      });
      return;
    }

    const path = req.path.replace(/^\/+/, "");

    try {
      if (req.method === "GET" && (path === "health" || path === "credits")) {
        const upstream = await fetchDidWithAuth(
          `${DID_BASE_URL}/credits`,
          {
            method: "GET",
            headers: { Accept: "application/json" },
          },
          rawKey
        );
        const body = await upstream.text();
        if (path === "health") {
          res.status(upstream.status).json({
            ok: upstream.ok,
            secretConfigured: true,
            upstreamStatus: upstream.status,
            credits: upstream.ok ? JSON.parse(body) : undefined,
            message: upstream.ok ? "D-ID backend secret verified." : "D-ID rejected backend API key.",
          });
          return;
        }
        res.status(upstream.status).type("application/json").send(body);
        return;
      }

      if (req.method === "POST" && path === "talks") {
        const upstream = await fetchDidWithAuth(
          `${DID_BASE_URL}/talks`,
          {
            method: "POST",
            headers: {
              Accept: "application/json",
              "Content-Type": "application/json",
            },
            body: JSON.stringify(req.body),
          },
          rawKey
        );
        const body = await upstream.text();
        res.status(upstream.status).type("application/json").send(body);
        return;
      }

      if (req.method === "POST" && path === "images") {
        const contentType = req.headers["content-type"] || "application/octet-stream";
        const upstream = await fetchDidWithAuth(
          `${DID_BASE_URL}/images`,
          {
            method: "POST",
            headers: {
              Accept: "application/json",
              "Content-Type": contentType,
            },
            body: new Uint8Array(req.rawBody),
          },
          rawKey
        );
        const body = await upstream.text();
        res.status(upstream.status).type("application/json").send(body);
        return;
      }

      const talkMatch = path.match(/^talks\/([a-zA-Z0-9_-]+)$/);
      if (req.method === "GET" && talkMatch) {
        const talkId = encodeURIComponent(talkMatch[1]);
        const upstream = await fetchDidWithAuth(
          `${DID_BASE_URL}/talks/${talkId}`,
          {
            method: "GET",
            headers: { Accept: "application/json" },
          },
          rawKey
        );
        const body = await upstream.text();
        res.status(upstream.status).type("application/json").send(body);
        return;
      }

      res.status(404).json({ message: "Unsupported D-ID proxy endpoint." });
    } catch (err) {
      const msg = err instanceof Error ? err.message : "Upstream D-ID request failed";
      res.status(502).json({ message: msg });
    }
  }
);
