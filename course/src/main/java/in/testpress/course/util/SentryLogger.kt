package `in`.testpress.course.util

import android.media.MediaCodecList
import com.google.android.exoplayer2.PlaybackException
import io.sentry.Scope
import io.sentry.Sentry
import io.sentry.SentryLevel

@JvmOverloads
fun logPlaybackException(
    username: String,
    packageName: String,
    contentId: Long,
    errorMessage: String,
    playbackId: String,
    exception: PlaybackException,
    level: SentryLevel = SentryLevel.ERROR,
    drmL3FallbackTriggered: Boolean = false
) {
    val extraInfo = mutableMapOf<String, Any?>(
        "Content Id" to contentId,
        "Playback Id" to playbackId,
        "Error Code" to exception.errorCode,
        "Error Code Name" to exception.errorCodeName,
        "DRM L3 Fallback Triggered" to drmL3FallbackTriggered,
        "Player Error Message" to errorMessage,
        "Exception Error Message" to exception.message,
        "Error Cause" to (exception.cause?.toString() ?: "Cause not found")
    )

    if (exception.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
        exception.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED) {
        extraInfo["Codec Details"] = runCatching { getAVCCodecSupportInfo() }
            .getOrElse { ex -> "Failed to get codec info: ${ex.message}" }
    }

    Sentry.captureException(exception) { scope ->
        scope.level = level
        scope.setTag("playback_id", playbackId)
        scope.setTag("package_name", packageName)
        scope.setTag("user_name", username)
        scope.setTag("exoplayer_error_code", exception.errorCode.toString())
        if (drmL3FallbackTriggered) {
            scope.setTag("drm_l3_fallback", "true")
            scope.setFingerprint(listOf("drm-l3-fallback", exception.errorCode.toString()))
        }
        scope.setContexts("Player Error", extraInfo)
    }
}

private fun getAVCCodecSupportInfo(): Map<String, Map<String, Any>> {
    val codecList = MediaCodecList(MediaCodecList.ALL_CODECS)
    return codecList.codecInfos
        .filter { !it.isEncoder && "avc" in it.name.lowercase() }
        .associate { codec ->
            val capabilities = codec.getCapabilitiesForType("video/avc")
            val videoCapabilities = capabilities.videoCapabilities
            val profileLevels = capabilities.profileLevels?.map {
                mapOf(
                    "Profile" to it.profile,
                    "Level" to it.level
                )
            } ?: emptyList()

            codec.name to mapOf(
                "Width Alignment" to videoCapabilities.widthAlignment,
                "Height Alignment" to videoCapabilities.heightAlignment,
                "Supported Widths" to videoCapabilities.supportedWidths.toString(),
                "Supported Heights" to videoCapabilities.supportedHeights.toString(),
                "Supported Profiles & Levels" to profileLevels
            )
        }
}

fun logZoomSdkInitializationError(extraInfo: Map<String, Any?>) {
    Sentry.captureMessage("Zoom SDK Initialization Failed") { scope ->
        scope.level = SentryLevel.ERROR
        scope.setTag("package_name", extraInfo["Package Name"].toString())
        scope.setTag("user_name", extraInfo["User Name"].toString())
        scope.setTag("user_email", extraInfo["User Email"].toString())
        scope.setContexts("Zoom SDK Error", extraInfo)
    }
}