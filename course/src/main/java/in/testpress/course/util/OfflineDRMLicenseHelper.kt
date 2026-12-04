package `in`.testpress.course.util

import `in`.testpress.course.helpers.CustomHttpDrmMediaCallback
import `in`.testpress.course.helpers.VideoDownload
import `in`.testpress.course.helpers.VideoDownload.getDownloadRequest
import `in`.testpress.course.helpers.VideoDownloadManager
import android.content.Context
import android.net.Uri
import com.google.android.exoplayer2.drm.DefaultDrmSessionManager
import com.google.android.exoplayer2.drm.DrmSession
import com.google.android.exoplayer2.drm.DrmSessionEventListener
import com.google.android.exoplayer2.drm.OfflineLicenseHelper
import com.google.android.exoplayer2.offline.Download
import com.google.android.exoplayer2.offline.DownloadHelper
import com.google.android.exoplayer2.offline.DownloadRequest
import com.google.android.exoplayer2.source.dash.DashUtil
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource
import io.sentry.Sentry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch


object OfflineDRMLicenseHelper {
    @JvmStatic
    fun renewLicense(url: String, contentId: Long, context: Context, callback: DRMLicenseFetchCallback) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            var offlineLicenseHelper: OfflineLicenseHelper? = null
            try {
                val dataSource = DefaultHttpDataSource.Factory().createDataSource()
                val dashManifest = DashUtil.loadManifest(dataSource, Uri.parse(url))
                val sessionManager = DefaultDrmSessionManager.Builder()
                    .build(CustomHttpDrmMediaCallback(appContext, contentId, true))
                val drmInitData = DashUtil.loadFormatWithDrmInitData(dataSource, dashManifest.getPeriod(0))
                    ?: throw IllegalStateException("Missing DRM init data for offline license renewal")
                offlineLicenseHelper = OfflineLicenseHelper(
                    sessionManager,
                    DrmSessionEventListener.EventDispatcher()
                )
                val keySetId = offlineLicenseHelper.downloadLicense(drmInitData)
                replaceKeysInExistingDownloadedVideo(url, appContext, keySetId)
                callback.onLicenseFetchSuccess(keySetId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Sentry.captureException(e)
                callback.onLicenseFetchFailure()
            } finally {
                offlineLicenseHelper?.release()
            }
        }
    }

    private fun replaceKeysInExistingDownloadedVideo(
        url: String,
        context: Context,
        keySetId: ByteArray
    ) {
        val downloadRequest = getDownloadRequest(url, context) ?: return
        val download = VideoDownload.getDownload(url, context) ?: return
        val newDownloadRequest: DownloadRequest =
            cloneDownloadRequestWithNewKeys(downloadRequest, keySetId)
        val newDownload = cloneDownloadWithNewDownloadRequest(download, newDownloadRequest)
        val downloadIndex = VideoDownloadManager(context).getDownloadIndex()
        downloadIndex.putDownload(newDownload)
    }

    private fun cloneDownloadRequestWithNewKeys(downloadRequest: DownloadRequest, keySetId: ByteArray): DownloadRequest {
        return DownloadRequest.Builder(
            downloadRequest.id,
            downloadRequest.uri
        )
            .setStreamKeys(downloadRequest.streamKeys)
            .setCustomCacheKey(downloadRequest.customCacheKey)
            .setKeySetId(keySetId)
            .setData(downloadRequest.data)
            .setMimeType(downloadRequest.mimeType)
            .build()
    }

    fun cloneDownloadWithNewDownloadRequest(download: Download, downloadRequest: DownloadRequest): Download {
        return Download(
            download.request.copyWithMergedRequest(downloadRequest),
            download.state,
            download.startTimeMs,
            download.updateTimeMs,
            download.contentLength,
            download.stopReason,
            download.failureReason
        )
    }

    fun fetchLicense(context: Context, contentId: Long, downloadHelper: DownloadHelper, callback: DRMLicenseFetchCallback) {
        val appContext = context.applicationContext
        val sessionManager = DefaultDrmSessionManager.Builder()
            .build(CustomHttpDrmMediaCallback(appContext, contentId, true))
        val offlineLicenseHelper = OfflineLicenseHelper(
            sessionManager, DrmSessionEventListener.EventDispatcher()
        )

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val drmFormat = VideoUtils.getAudioOrVideoInfoWithDrmInitData(downloadHelper)
                    ?: throw IllegalStateException("Missing DRM init data for download")
                val keySetId = offlineLicenseHelper.downloadLicense(drmFormat)
                callback.onLicenseFetchSuccess(keySetId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Sentry.captureException(e)
                callback.onLicenseFetchFailure()
            } finally {
                offlineLicenseHelper.release()
            }
        }
    }
}

interface DRMLicenseFetchCallback {
    fun onLicenseFetchSuccess(keySetId: ByteArray)
    fun onLicenseFetchFailure()
}