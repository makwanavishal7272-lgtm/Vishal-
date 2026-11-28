package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.BuildConfig
import com.example.core.AppLanguage
import com.google.firebase.auth.FirebaseAuth
import java.net.URI
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Real Talking-Avatar Video Generation client backed by the secure D-ID Firebase
 * Cloud Function proxy (`backend/did-proxy`) — strictly separate from conversational
 * chat avatars.
 *
 * Security boundary:
 * - `DID_API_KEY` is NEVER compiled into `BuildConfig` or read in Android client code.
 * - All requests go exclusively to `BuildConfig.DID_BACKEND_PROXY_URL` authenticated
 *   with the signed-in user's Firebase Auth ID token (`Authorization: Bearer <idToken>`).
 */
class AvatarVideoRepository(
    private val appContext: Context,
    private val backendProxyUrlProvider: () -> String = { BuildConfig.DID_BACKEND_PROXY_URL },
    private val firebaseIdTokenProvider: suspend () -> String? = {
        runCatching { FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token }.getOrNull()
    },
    private val httpClient: OkHttpClient = defaultHttpClient()
) {

    fun isUsingBackendProxy(): Boolean = isValidProxyUrl(backendProxyUrlProvider())

    fun isApiConfigured(): Boolean = isUsingBackendProxy()

    private fun activeBaseUrl(language: AppLanguage): String {
        val rawUrl = backendProxyUrlProvider().trim()
        if (!isValidProxyUrl(rawUrl)) {
            throw MissingVideoApiKeyException(localizedMissingProxyMessage(language))
        }
        return rawUrl.trimEnd('/')
    }

    private suspend fun resolveAuthorizationHeader(language: AppLanguage): String {
        if (!isUsingBackendProxy()) {
            throw MissingVideoApiKeyException(localizedMissingProxyMessage(language))
        }
        val idToken = firebaseIdTokenProvider()?.trim().orEmpty()
        if (idToken.isEmpty()) {
            throw DidApiException(
                kind = DidErrorKind.UNAUTHORIZED,
                httpCode = 401,
                message = localizedSignInRequiredForProxyMessage(language)
            )
        }
        return "Bearer $idToken"
    }

    /**
     * Performs a real read-only `GET /credits` call to verify D-ID API credentials
     * and inspect remaining credits without consuming any credits.
     */
    suspend fun fetchAccountCredits(language: AppLanguage): DidCreditsInfo = withContext(Dispatchers.IO) {
        val baseUrl = activeBaseUrl(language)
        val authHeader = resolveAuthorizationHeader(language)
        val request = Request.Builder()
            .url("$baseUrl/credits")
            .header("Authorization", authHeader)
            .header("Accept", "application/json")
            .get()
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw buildDidApiException(response.code, raw, language)
                }
                parseCreditsJson(raw)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: DidApiException) {
            throw e
        } catch (e: Exception) {
            throw mapNetworkException(e, language)
        }
    }

    suspend fun generateTalkingAvatarVideo(
        presenterPreset: AvatarPreset,
        presenterDisplayName: String,
        customAvatarPath: String?,
        optionalHttpsSourceUrl: String?,
        scriptText: String,
        language: AppLanguage,
        voiceGender: VideoVoiceGender,
        onProgress: (VideoGenerationStage, Float, String, String?) -> Unit
    ): AvatarVideoResult = withContext(Dispatchers.IO) {
        val cleanedScript = scriptText.trim()
        if (cleanedScript.isEmpty()) {
            throw IllegalArgumentException(localizedEmptyScriptMessage(language))
        }

        val authHeader = resolveAuthorizationHeader(language)
        val voiceId = voiceGender.microsoftNeuralVoiceId(language)

        try {
            onProgress(
                VideoGenerationStage.PREPARING,
                0.08f,
                localizedStatusConnecting(language),
                null
            )

            // 1. Resolve or upload presenter portrait image to D-ID
            val sourceImageUrl = when {
                !optionalHttpsSourceUrl.isNullOrBlank() &&
                    (optionalHttpsSourceUrl.startsWith("https://") || optionalHttpsSourceUrl.startsWith("http://")) -> {
                    optionalHttpsSourceUrl.trim()
                }
                presenterPreset == AvatarPreset.CUSTOM &&
                    !customAvatarPath.isNullOrBlank() &&
                    File(customAvatarPath).exists() -> {
                    onProgress(
                        VideoGenerationStage.UPLOADING_AVATAR,
                        0.18f,
                        localizedStatusUploading(language),
                        null
                    )
                    val bytes = File(customAvatarPath).readBytes()
                    uploadImageBytes(bytes, "custom_avatar.jpg", authHeader, language)
                }
                else -> {
                    onProgress(
                        VideoGenerationStage.UPLOADING_AVATAR,
                        0.18f,
                        localizedStatusUploading(language),
                        null
                    )
                    val bytes = encodeDrawableAsJpeg(presenterPreset.drawableRes)
                    uploadImageBytes(bytes, "${presenterPreset.id}_avatar.jpg", authHeader, language)
                }
            }

            // 2. Submit real talking-avatar video job to POST /talks
            onProgress(
                VideoGenerationStage.CREATING_TALK,
                0.36f,
                localizedStatusSubmitting(language),
                null
            )
            val talkId = createTalkJob(
                sourceImageUrl = sourceImageUrl,
                scriptText = cleanedScript,
                voiceId = voiceId,
                authHeader = authHeader,
                language = language
            )

            // 3. Poll GET /talks/{id} until D-ID finishes rendering the MP4 video
            onProgress(
                VideoGenerationStage.RENDERING,
                0.45f,
                localizedStatusRendering(language),
                talkId
            )
            pollTalkUntilDone(
                talkId = talkId,
                voiceId = voiceId,
                scriptText = cleanedScript,
                presenterDisplayName = presenterDisplayName,
                language = language,
                authHeader = authHeader,
                onProgress = onProgress
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: MissingVideoApiKeyException) {
            throw e
        } catch (e: DidApiException) {
            Log.e(TAG, "D-ID API error (${e.kind}, HTTP ${e.httpCode})")
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "D-ID Talking Avatar Video generation failed", e)
            throw mapNetworkException(e, language)
        }
    }

    /**
     * Downloads the rendered MP4 video, optionally transcodes it on-device using Jetpack Media3
     * Transformer to the requested [VideoAspectRatio] (e.g. 9:16 Reels/Shorts, 16:9 YouTube,
     * 1:1 Square Feed), and saves the final MP4 to the device Movies gallery (API 29+ MediaStore,
     * zero storage permissions required) or app-private Movies directory (API 24-28).
     */
    suspend fun exportVideoWithAspectRatio(
        videoUrl: String,
        talkId: String,
        aspectRatio: VideoAspectRatio,
        language: AppLanguage,
        onProgress: (percent: Int, stageLabel: String) -> Unit
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val safeId = talkId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(24).ifBlank {
            System.currentTimeMillis().toString()
        }
        val fileName = buildExportFileName(safeId, aspectRatio)
        val downloadStage = when (language) {
            AppLanguage.GUJARATI -> "સોર્સ MP4 ડાઉનલોડ થઈ રહ્યો છે..."
            AppLanguage.HINDI -> "सोर्स MP4 डाउनलोड हो रहा है..."
            AppLanguage.ENGLISH -> "Downloading source MP4..."
        }
        val transcodeStage = when (language) {
            AppLanguage.GUJARATI -> "${aspectRatio.ratioLabel} (${aspectRatio.resolutionLabel}) માં કન્વર્ટ થઈ રહ્યું છે..."
            AppLanguage.HINDI -> "${aspectRatio.ratioLabel} (${aspectRatio.resolutionLabel}) में कन्वर्ट हो रहा है..."
            AppLanguage.ENGLISH -> "Exporting ${aspectRatio.ratioLabel} (${aspectRatio.resolutionLabel}) MP4..."
        }
        val savingStage = when (language) {
            AppLanguage.GUJARATI -> "ગેલેરીમાં સેવ થઈ રહ્યું છે..."
            AppLanguage.HINDI -> "गैलरी में सेव हो रहा है..."
            AppLanguage.ENGLISH -> "Saving to Movies gallery..."
        }

        val tempSource = File(appContext.cacheDir, "did_src_${safeId}_${System.currentTimeMillis()}.mp4")
        val tempExport = File(appContext.cacheDir, "did_exp_${safeId}_${aspectRatio.fileSuffix}_${System.currentTimeMillis()}.mp4")

        try {
            onProgress(2, downloadStage)
            val request = Request.Builder().url(videoUrl).get().build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Failed to download MP4 video (HTTP ${response.code}).")
                }
                val body = response.body ?: throw IOException("Empty MP4 video stream.")
                val totalBytes = body.contentLength()
                FileOutputStream(tempSource).use { out ->
                    copyStreamWithProgress(body.byteStream(), out, totalBytes) { dlPct ->
                        val mapped = if (aspectRatio.requiresTranscode) {
                            (dlPct * 0.35f).toInt().coerceIn(2, 35)
                        } else {
                            (dlPct * 0.90f).toInt().coerceIn(2, 90)
                        }
                        onProgress(mapped, downloadStage)
                    }
                }
            }

            val finalFileToSave = if (aspectRatio.requiresTranscode) {
                onProgress(36, transcodeStage)
                VideoAspectRatioExporter.transcodeToAspectRatio(
                    context = appContext,
                    inputFile = tempSource,
                    outputFile = tempExport,
                    aspectRatio = aspectRatio,
                    onProgressPercent = { transcodePct ->
                        val mapped = (36 + (transcodePct * 0.58f).toInt()).coerceIn(36, 94)
                        onProgress(mapped, transcodeStage)
                    }
                )
                tempExport
            } else {
                tempSource
            }

            onProgress(95, savingStage)
            val savedLocation = saveMp4FileToDeviceGallery(finalFileToSave, fileName)
            onProgress(100, savingStage)
            savedLocation to fileName
        } finally {
            runCatching { if (tempSource.exists()) tempSource.delete() }
            runCatching { if (tempExport.exists()) tempExport.delete() }
        }
    }

    suspend fun downloadVideoToDevice(
        videoUrl: String,
        talkId: String,
        onProgress: (Int) -> Unit
    ): Pair<String, String> = exportVideoWithAspectRatio(
        videoUrl = videoUrl,
        talkId = talkId,
        aspectRatio = VideoAspectRatio.ORIGINAL,
        language = AppLanguage.ENGLISH,
        onProgress = { pct, _ -> onProgress(pct) }
    )

    private fun saveMp4FileToDeviceGallery(sourceFile: File, fileName: String): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = appContext.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/VishalAIAgent")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Unable to create video entry in Movies folder.")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                    out.flush()
                } ?: throw IOException("Unable to write MP4 file to Movies folder.")

                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                return "Movies/VishalAIAgent"
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
        } else {
            val moviesDir = appContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                ?: File(appContext.filesDir, "videos")
            if (!moviesDir.exists()) moviesDir.mkdirs()
            val outFile = File(moviesDir, fileName)
            sourceFile.copyTo(outFile, overwrite = true)
            return outFile.parentFile?.name.orEmpty().ifBlank { "Movies" }
        }
    }

    private fun buildExportFileName(safeId: String, aspectRatio: VideoAspectRatio): String =
        "VishalAI_Avatar_${safeId}_${aspectRatio.fileSuffix}.mp4"

    private fun copyStreamWithProgress(
        input: java.io.InputStream,
        output: java.io.OutputStream,
        totalBytes: Long,
        onProgress: (Int) -> Unit
    ) {
        val buffer = ByteArray(16 * 1024)
        var downloaded = 0L
        var lastPct = -1
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            output.write(buffer, 0, read)
            downloaded += read
            if (totalBytes > 0L) {
                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                if (pct != lastPct) {
                    lastPct = pct
                    onProgress(pct)
                }
            }
        }
        output.flush()
        onProgress(100)
    }

    private fun encodeDrawableAsJpeg(drawableResId: Int): ByteArray {
        val bitmap = BitmapFactory.decodeResource(appContext.resources, drawableResId)
            ?: throw IOException("Unable to load presenter avatar image resource.")
        return ByteArrayOutputStream().use { baos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos)
            bitmap.recycle()
            baos.toByteArray()
        }
    }

    private fun uploadImageBytes(
        imageBytes: ByteArray,
        fileName: String,
        authHeader: String,
        language: AppLanguage
    ): String {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                name = "image",
                filename = fileName,
                body = imageBytes.toRequestBody("image/jpeg".toMediaType())
            )
            .build()

        val request = Request.Builder()
            .url("${activeBaseUrl(language)}/images")
            .header("Authorization", authHeader)
            .header("Accept", "application/json")
            .post(body)
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw buildDidApiException(response.code, raw, language)
            }
            val json = JSONObject(raw)
            val uploadedUrl = json.optString("url", "")
            if (uploadedUrl.isBlank()) {
                throw DidApiException(
                    kind = DidErrorKind.SERVER_ERROR,
                    httpCode = response.code,
                    message = "D-ID image upload succeeded without returning a portrait URL."
                )
            }
            return uploadedUrl
        }
    }

    private fun createTalkJob(
        sourceImageUrl: String,
        scriptText: String,
        voiceId: String,
        authHeader: String,
        language: AppLanguage
    ): String {
        val payload = JSONObject().apply {
            put("source_url", sourceImageUrl)
            put(
                "script",
                JSONObject().apply {
                    put("type", "text")
                    put("input", scriptText)
                    put(
                        "provider",
                        JSONObject().apply {
                            put("type", "microsoft")
                            put("voice_id", voiceId)
                        }
                    )
                }
            )
            put(
                "config",
                JSONObject().apply {
                    put("fluent", true)
                    put("pad_audio", 0.0)
                }
            )
        }

        val request = Request.Builder()
            .url("${activeBaseUrl(language)}/talks")
            .header("Authorization", authHeader)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw buildDidApiException(response.code, raw, language)
            }
            val json = JSONObject(raw)
            val talkId = json.optString("id", "")
            if (talkId.isBlank()) {
                throw DidApiException(
                    kind = DidErrorKind.SERVER_ERROR,
                    httpCode = response.code,
                    message = "D-ID Talks API did not return a valid job ID."
                )
            }
            return talkId
        }
    }

    private suspend fun pollTalkUntilDone(
        talkId: String,
        voiceId: String,
        scriptText: String,
        presenterDisplayName: String,
        language: AppLanguage,
        authHeader: String,
        onProgress: (VideoGenerationStage, Float, String, String?) -> Unit
    ): AvatarVideoResult {
        repeat(MAX_POLL_ATTEMPTS) { attempt ->
            val request = Request.Builder()
                .url("${activeBaseUrl(language)}/talks/$talkId")
                .header("Authorization", authHeader)
                .header("Accept", "application/json")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw buildDidApiException(response.code, raw, language)
                }
                val json = JSONObject(raw)
                val status = json.optString("status", "").lowercase()
                when (status) {
                    "done" -> {
                        val resultUrl = json.optString("result_url", "")
                        if (resultUrl.isBlank()) {
                            throw DidApiException(
                                kind = DidErrorKind.SERVER_ERROR,
                                httpCode = response.code,
                                message = "D-ID finished rendering but no video URL was returned."
                            )
                        }
                        onProgress(
                            VideoGenerationStage.FINALIZING,
                            1.0f,
                            localizedStatusDone(language),
                            talkId
                        )
                        val duration = json.optDouble("duration").takeIf { !it.isNaN() && it > 0.0 }
                        return AvatarVideoResult(
                            talkId = talkId,
                            videoUrl = resultUrl,
                            voiceId = voiceId,
                            durationSeconds = duration,
                            scriptText = scriptText,
                            language = language,
                            presenterName = presenterDisplayName
                        )
                    }
                    "error", "rejected" -> {
                        val errObj = json.optJSONObject("error")
                        val desc = errObj?.optString("description")
                            ?.takeIf { it.isNotBlank() }
                            ?: json.optString("description").takeIf { it.isNotBlank() }
                            ?: "D-ID rejected or failed the video job ($status)."
                        throw buildDidApiException(422, desc, language)
                    }
                    else -> {
                        val progress = (0.45f + ((attempt + 1).toFloat() / MAX_POLL_ATTEMPTS) * 0.50f)
                            .coerceIn(0.45f, 0.95f)
                        val pct = (progress * 100f).toInt()
                        onProgress(
                            VideoGenerationStage.RENDERING,
                            progress,
                            "${localizedStatusRendering(language)} ($pct%)",
                            talkId
                        )
                    }
                }
            }
            delay(POLL_INTERVAL_MS)
        }
        throw DidApiException(
            kind = DidErrorKind.TIMEOUT,
            httpCode = 408,
            message = localizedTimeoutMessage(language, talkId)
        )
    }

    private fun mapNetworkException(error: Exception, language: AppLanguage): DidApiException {
        if (error is DidApiException) return error
        val chain = generateSequence<Throwable>(error) { it.cause }.toList()
        return when {
            chain.any { it is SocketTimeoutException } -> DidApiException(
                kind = DidErrorKind.TIMEOUT,
                httpCode = null,
                message = localizedTimeoutMessage(language, null)
            )
            chain.any { it is UnknownHostException || it is ConnectException || it is SocketException } ->
                DidApiException(
                    kind = DidErrorKind.NETWORK,
                    httpCode = null,
                    message = localizedNetworkErrorMessage(language)
                )
            else -> DidApiException(
                kind = DidErrorKind.SERVER_ERROR,
                httpCode = null,
                message = error.localizedMessage ?: localizedGenericErrorMessage(language)
            )
        }
    }

    private fun localizedMissingProxyMessage(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI ->
            "સુરક્ષિત D-ID બેકએન્ડ પ્રોક્સી (DID_BACKEND_PROXY_URL) સેટ નથી. DID_API_KEY ફક્ત Firebase Cloud Function બેકએન્ડ પર સેટ કરો અને તેનો HTTPS URL AI Studio Secrets માં ઉમેરો."
        AppLanguage.HINDI ->
            "सुरक्षित D-ID बैकएंड प्रॉक्सी (DID_BACKEND_PROXY_URL) सेट नहीं है। DID_API_KEY केवल Firebase Cloud Function बैकएंड पर सेट करें और उसका HTTPS URL AI Studio Secrets में जोड़ें।"
        AppLanguage.ENGLISH ->
            "Secure D-ID backend proxy (DID_BACKEND_PROXY_URL) is not configured. Store DID_API_KEY only on the Firebase Cloud Function backend and add its HTTPS URL in AI Studio Secrets."
    }

    private fun localizedSignInRequiredForProxyMessage(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> "સુરક્ષિત વિડિઓ બેકએન્ડ માટે કૃપા કરીને Google વડે સાઇન ઇન કરો."
        AppLanguage.HINDI -> "सुरक्षित वीडियो बैकएंड के लिए कृपया Google से साइन इन करें।"
        AppLanguage.ENGLISH -> "Please sign in with Google to authenticate with the secure D-ID video backend."
    }

    private fun localizedEmptyScriptMessage(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> "કૃપા કરીને અવતાર માટે બોલવાની સ્ક્રિપ્ટ લખો."
        AppLanguage.HINDI -> "कृपया अवतार के लिए बोलने की स्क्रिप्ट लिखें।"
        AppLanguage.ENGLISH -> "Please enter a spoken script for the talking avatar video."
    }

    private fun localizedStatusConnecting(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> "D-ID Talks API સાથે સુરક્ષિત કનેક્શન બનાવાઈ રહ્યું છે..."
        AppLanguage.HINDI -> "D-ID Talks API से सुरक्षित कनेक्शन बन रहा है..."
        AppLanguage.ENGLISH -> "Connecting securely to D-ID Talks API..."
    }

    private fun localizedStatusUploading(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> "પગલું 1/4: અવતાર ફોટો D-ID પર અપલોડ થઈ રહ્યો છે..."
        AppLanguage.HINDI -> "चरण 1/4: अवतार फोटो D-ID पर अपलोड हो रही है..."
        AppLanguage.ENGLISH -> "Step 1/4: Uploading avatar portrait to D-ID..."
    }

    private fun localizedStatusSubmitting(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> "પગલું 2/4: ટોકિંગ વિડિઓ જોબ D-ID પર મોકલાઈ રહ્યું છે..."
        AppLanguage.HINDI -> "चरण 2/4: टॉकिंग वीडियो जॉब D-ID पर भेजा जा रहा है..."
        AppLanguage.ENGLISH -> "Step 2/4: Submitting talking avatar job to D-ID..."
    }

    private fun localizedStatusRendering(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> "પગલું 3/4: લિપ-સિંક અવતાર વિડિઓ રેન્ડર થઈ રહ્યો છે..."
        AppLanguage.HINDI -> "चरण 3/4: लिप-सिंक अवतार वीडियो रेंडर हो रहा है..."
        AppLanguage.ENGLISH -> "Step 3/4: Rendering lip-synced talking avatar video..."
    }

    private fun localizedStatusDone(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> "પગલું 4/4: વિડિઓ તૈયાર છે!"
        AppLanguage.HINDI -> "चरण 4/4: वीडियो तैयार है!"
        AppLanguage.ENGLISH -> "Step 4/4: Talking avatar video ready!"
    }

    private fun localizedTimeoutMessage(language: AppLanguage, talkId: String?): String = when (language) {
        AppLanguage.GUJARATI ->
            "વિડિઓ રેન્ડરિંગમાં અપેક્ષા કરતાં વધુ સમય લાગ્યો. થોડી વારમાં ફરી પ્રયાસ કરો." + (talkId?.let { " (Job: $it)" } ?: "")
        AppLanguage.HINDI ->
            "वीडियो रेंडरिंग में अपेक्षा से अधिक समय लगा। कृपया थोड़ी देर बाद पुनः प्रयास करें।" + (talkId?.let { " (Job: $it)" } ?: "")
        AppLanguage.ENGLISH ->
            "Talking avatar video rendering timed out. Please try again shortly." + (talkId?.let { " (Job: $it)" } ?: "")
    }

    private fun localizedNetworkErrorMessage(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> "ઇન્ટરનેટ કનેક્શન ઉપલબ્ધ નથી. કૃપા કરીને નેટવર્ક તપાસી ફરી પ્રયાસ કરો."
        AppLanguage.HINDI -> "इंटरनेट कनेक्शन उपलब्ध नहीं है। कृपया नेटवर्क जांचकर पुनः प्रयास करें।"
        AppLanguage.ENGLISH -> "Unable to reach D-ID API. Please check your internet connection and try again."
    }

    private fun localizedGenericErrorMessage(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> "અવતાર વિડિઓ બનાવવામાં સમસ્યા આવી. કૃપા કરીને ફરી પ્રયાસ કરો."
        AppLanguage.HINDI -> "अवतार वीडियो बनाने में समस्या आई। कृपया पुनः प्रयास करें।"
        AppLanguage.ENGLISH -> "Avatar video generation failed. Please try again."
    }

    open class DidApiException(
        val kind: DidErrorKind,
        val httpCode: Int?,
        override val message: String
    ) : IOException(message)

    class MissingVideoApiKeyException(message: String) :
        DidApiException(DidErrorKind.MISSING_KEY, null, message)

    companion object {
        private const val TAG = "AvatarVideoRepository"
        private const val PLACEHOLDER_PROXY = "YOUR_DID_BACKEND_PROXY_URL"
        private const val MAX_POLL_ATTEMPTS = 45
        private const val POLL_INTERVAL_MS = 2_500L

        fun isValidProxyUrl(rawUrl: String?): Boolean {
            val trimmed = rawUrl?.trim().orEmpty()
            if (trimmed.isEmpty()) return false
            if (trimmed.equals(PLACEHOLDER_PROXY, ignoreCase = true)) return false
            val lower = trimmed.lowercase()
            if (!lower.startsWith("https://") || lower.contains("your_did_backend_proxy")) return false
            val parsed = runCatching { URI(trimmed) }.getOrNull() ?: return false
            val host = parsed.host?.lowercase().orEmpty()
            if (host.isBlank() || !host.contains('.')) return false
            if (host == "localhost" ||
                host.startsWith("127.") ||
                host == "169.254.169.254" ||
                host.startsWith("10.") ||
                host.startsWith("192.168.") ||
                host.endsWith(".local")
            ) {
                return false
            }
            return true
        }

        internal fun parseCreditsJson(rawBody: String): DidCreditsInfo {
            val json = JSONObject(rawBody)
            val remaining = json.optDouble("remaining", Double.NaN).takeIf { !it.isNaN() }
                ?: json.optJSONArray("credits")?.optJSONObject(0)?.optDouble("remaining", 0.0)
                ?: 0.0
            val total = json.optDouble("total", Double.NaN).takeIf { !it.isNaN() }
                ?: json.optJSONArray("credits")?.optJSONObject(0)?.optDouble("total", remaining)
                ?: remaining
            val ownerId = json.optString("owner_id", "").takeIf { it.isNotBlank() }
            return DidCreditsInfo(remaining = remaining, total = total, ownerId = ownerId)
        }

        internal fun classifyDidError(code: Int, rawBody: String): DidErrorKind {
            val lower = rawBody.lowercase()
            return when {
                lower.contains("server_secret_missing") ||
                    (lower.contains("did_api_key") && lower.contains("not configured")) ->
                    DidErrorKind.MISSING_KEY
                code == 402 ||
                    lower.contains("insufficient") ||
                    lower.contains("credit") ||
                    lower.contains("payment") ||
                    lower.contains("quota") ||
                    lower.contains("plan limit") -> DidErrorKind.INSUFFICIENT_CREDITS
                code == 401 || code == 403 ||
                    lower.contains("unauthorized") ||
                    lower.contains("invalid api key") ||
                    lower.contains("forbidden") -> DidErrorKind.UNAUTHORIZED
                lower.contains("face") && (
                    lower.contains("not detected") ||
                        lower.contains("no face") ||
                        lower.contains("detected") ||
                        lower.contains("pose")
                    ) -> DidErrorKind.FACE_NOT_DETECTED
                code == 429 || lower.contains("rate limit") || lower.contains("too many") ->
                    DidErrorKind.RATE_LIMITED
                code == 408 || code == 504 -> DidErrorKind.TIMEOUT
                else -> DidErrorKind.SERVER_ERROR
            }
        }

        internal fun buildDidApiException(
            code: Int,
            rawBody: String,
            language: AppLanguage
        ): DidApiException {
            val kind = classifyDidError(code, rawBody)
            val apiDetail = runCatching {
                val json = JSONObject(rawBody)
                json.optString("description")
                    .ifBlank { json.optString("message") }
                    .ifBlank { json.optJSONObject("error")?.optString("description").orEmpty() }
            }.getOrNull()?.takeIf { it.isNotBlank() }

            val friendly = when (kind) {
                DidErrorKind.MISSING_KEY -> when (language) {
                    AppLanguage.GUJARATI ->
                        "બેકએન્ડ સર્વર પર DID_API_KEY સિક્રેટ સેટ નથી (HTTP $code). Firebase Functions Secret Manager માં DID_API_KEY સેટ કરીને ફરી પ્રયાસ કરો."
                    AppLanguage.HINDI ->
                        "बैकएंड सर्वर पर DID_API_KEY सीक्रेट सेट नहीं है (HTTP $code)। Firebase Functions Secret Manager में DID_API_KEY सेट करके पुनः प्रयास करें।"
                    AppLanguage.ENGLISH ->
                        "Backend server secret DID_API_KEY is not configured (HTTP $code). Set DID_API_KEY in Firebase Functions Secret Manager and retry."
                }
                DidErrorKind.INSUFFICIENT_CREDITS -> when (language) {
                    AppLanguage.GUJARATI ->
                        "તમારા D-ID ખાતામાં પૂરતા ક્રેડિટ્સ ઉપલબ્ધ નથી (HTTP $code). નવો ટોકિંગ વિડિઓ બનાવવા D-ID ડેશબોર્ડ પર ક્રેડિટ્સ ઉમેરો."
                    AppLanguage.HINDI ->
                        "आपके D-ID खाते में पर्याप्त क्रेडिट नहीं हैं (HTTP $code)। नया टॉकिंग वीडियो बनाने के लिए D-ID डैशबोर्ड पर क्रेडिट जोड़ें।"
                    AppLanguage.ENGLISH ->
                        "Insufficient D-ID credits (HTTP $code). Please top up credits in your D-ID account to generate more talking avatar videos."
                }
                DidErrorKind.UNAUTHORIZED -> when (language) {
                    AppLanguage.GUJARATI ->
                        "D-ID બેકએન્ડ પ્રમાણીકરણ નિષ્ફળ થયું (HTTP $code). બેકએન્ડ સિક્રેટ DID_API_KEY અને Google સાઇન-ઇન તપાસો."
                    AppLanguage.HINDI ->
                        "D-ID बैकएंड प्रमाणीकरण विफल हुआ (HTTP $code)। बैकएंड सीक्रेट DID_API_KEY और Google साइन-इन जांचें।"
                    AppLanguage.ENGLISH ->
                        "D-ID backend authentication failed (HTTP $code). Verify DID_API_KEY in Firebase Secret Manager and your Google Sign-In session."
                }
                DidErrorKind.FACE_NOT_DETECTED -> when (language) {
                    AppLanguage.GUJARATI ->
                        "પસંદ કરેલ ફોટામાં સ્પષ્ટ માનવ ચહેરો મળ્યો નથી. શ્રેષ્ઠ લિપ-સિંક માટે 'આરવ', 'મીરા' અથવા સ્પષ્ટ ફ્રન્ટ-ફેસિંગ ફોટો પસંદ કરો."
                    AppLanguage.HINDI ->
                        "चुनी गई तस्वीर में स्पष्ट मानव चेहरा नहीं मिला। बेहतर लिप-सिंक के लिए 'आरव', 'मीरा' या स्पष्ट फ्रंट-फेसिंग फोटो चुनें।"
                    AppLanguage.ENGLISH ->
                        "D-ID could not detect a clear front-facing human face in this portrait. Choose Aarav, Meera, or upload a clear front-facing photo."
                }
                DidErrorKind.RATE_LIMITED -> when (language) {
                    AppLanguage.GUJARATI ->
                        "D-ID સર્વર પર હાલમાં ઘણી વિનંતીઓ છે (HTTP 429). થોડી સેકન્ડ પછી ફરી પ્રયાસ કરો."
                    AppLanguage.HINDI ->
                        "D-ID सर्वर पर अभी बहुत अधिक अनुरोध हैं (HTTP 429)। कुछ सेकंड बाद पुनः प्रयास करें।"
                    AppLanguage.ENGLISH ->
                        "D-ID rate limit reached (HTTP 429). Please wait a few seconds and try again."
                }
                DidErrorKind.TIMEOUT -> when (language) {
                    AppLanguage.GUJARATI -> "D-ID સર્વરનો જવાબ સમયસર મળ્યો નથી (HTTP $code). ફરી પ્રયાસ કરો."
                    AppLanguage.HINDI -> "D-ID सर्वर से समय पर उत्तर नहीं मिला (HTTP $code)। पुनः प्रयास करें।"
                    AppLanguage.ENGLISH -> "D-ID server timed out (HTTP $code). Please retry."
                }
                else -> {
                    val base = when (language) {
                        AppLanguage.GUJARATI -> "D-ID API ભૂલ (HTTP $code)"
                        AppLanguage.HINDI -> "D-ID API त्रुटि (HTTP $code)"
                        AppLanguage.ENGLISH -> "D-ID API error (HTTP $code)"
                    }
                    if (!apiDetail.isNullOrBlank()) "$base: $apiDetail" else base
                }
            }
            return DidApiException(kind = kind, httpCode = code, message = friendly)
        }

        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}
