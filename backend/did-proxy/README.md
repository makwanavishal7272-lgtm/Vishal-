# Secure D-ID Backend Proxy (Firebase Cloud Functions v2)

`DID_API_KEY` is stored **only** on this secure Firebase Cloud Functions backend via Google Cloud Secret Manager and is **never** embedded in the Android client APK.

Every request from the Android app is authenticated using the signed-in user's Firebase Auth ID token (`Authorization: Bearer <idToken>`).

## Deployment Steps (Firebase Project: `gen-lang-client-0435375275`)

1. Store your D-ID API key securely in Firebase Functions Secret Manager (paste only the raw key from D-ID Studio without quotes):
   ```bash
   firebase functions:secrets:set DID_API_KEY --project gen-lang-client-0435375275
   ```
2. Install dependencies, compile TypeScript, and deploy the function:
   ```bash
   cd backend/did-proxy
   npm install
   npm run build
   firebase deploy --only functions:didProxy --project gen-lang-client-0435375275
   ```
3. Copy the deployed HTTPS function URL (e.g. `https://us-central1-gen-lang-client-0435375275.cloudfunctions.net/didProxy`).
4. In **Google AI Studio → Settings → Secrets**, add:
   - Key: `DID_BACKEND_PROXY_URL`
   - Value: `https://us-central1-gen-lang-client-0435375275.cloudfunctions.net/didProxy`
5. Rebuild Preview and tap the **Refresh** button inside **AI Avatar Studio → Video Creator** to run a live `GET /credits` check against your secure backend.
