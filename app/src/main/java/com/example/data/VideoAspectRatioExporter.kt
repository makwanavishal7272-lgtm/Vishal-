package com.example.data

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Hardware-accelerated on-device MP4 aspect ratio transcoder powered by Jetpack Media3 Transformer.
 * Re-encodes a talking avatar video to exact target dimensions (e.g., 720x1280 for 9:16 Reels/Shorts,
 * 1280x720 for 16:9 YouTube, 720x720 for 1:1 Square Feed) using center-crop scaling while preserving
 * lip-synced audio.
 */
object VideoAspectRatioExporter {

    @OptIn(UnstableApi::class)
    suspend fun transcodeToAspectRatio(
        context: Context,
        inputFile: File,
        outputFile: File,
        aspectRatio: VideoAspectRatio,
        onProgressPercent: (Int) -> Unit
    ) {
        if (!aspectRatio.requiresTranscode) {
            inputFile.copyTo(outputFile, overwrite = true)
            onProgressPercent(100)
            return
        }

        if (outputFile.exists()) {
            outputFile.delete()
        }

        val mainHandler = Handler(Looper.getMainLooper())

        suspendCancellableCoroutine<Unit> { continuation ->
            var transformerRef: Transformer? = null
            var pollingRunnable: Runnable? = null

            val stopPolling = {
                pollingRunnable?.let { mainHandler.removeCallbacks(it) }
                pollingRunnable = null
            }

            continuation.invokeOnCancellation {
                mainHandler.post {
                    stopPolling()
                    runCatching { transformerRef?.cancel() }
                    runCatching { if (outputFile.exists()) outputFile.delete() }
                }
            }

            mainHandler.post {
                if (!continuation.isActive) return@post
                try {
                    val presentation = Presentation.createForWidthAndHeight(
                        aspectRatio.outputWidth,
                        aspectRatio.outputHeight,
                        Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                    )

                    val editedMediaItem = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(inputFile)))
                        .setEffects(
                            Effects(
                                /* audioProcessors = */ emptyList(),
                                /* videoEffects = */ listOf(presentation)
                            )
                        )
                        .build()

                    val listener = object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            stopPolling()
                            onProgressPercent(100)
                            if (continuation.isActive) {
                                continuation.resume(Unit)
                            }
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            stopPolling()
                            runCatching { if (outputFile.exists()) outputFile.delete() }
                            if (continuation.isActive) {
                                continuation.resumeWithException(
                                    IOException(
                                        "Failed to export ${aspectRatio.ratioLabel} MP4: ${exportException.message ?: "codec error"}",
                                        exportException
                                    )
                                )
                            }
                        }
                    }

                    val transformer = Transformer.Builder(context.applicationContext)
                        .setVideoMimeType(MimeTypes.VIDEO_H264)
                        .addListener(listener)
                        .build()
                    transformerRef = transformer

                    val progressHolder = ProgressHolder()
                    val poller = object : Runnable {
                        override fun run() {
                            val state = transformer.getProgress(progressHolder)
                            if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                                onProgressPercent(progressHolder.progress.coerceIn(0, 99))
                            }
                            if (state != Transformer.PROGRESS_STATE_NOT_STARTED && continuation.isActive) {
                                mainHandler.postDelayed(this, 250L)
                            }
                        }
                    }
                    pollingRunnable = poller

                    transformer.start(editedMediaItem, outputFile.absolutePath)
                    mainHandler.postDelayed(poller, 250L)
                } catch (e: Throwable) {
                    stopPolling()
                    if (continuation.isActive) {
                        continuation.resumeWithException(e)
                    }
                }
            }
        }
    }
}
