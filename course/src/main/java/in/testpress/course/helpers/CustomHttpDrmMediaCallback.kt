package `in`.testpress.course.helpers

import `in`.testpress.course.network.CourseNetwork
import `in`.testpress.course.network.NetworkDRMLicenseAPIResult
import `in`.testpress.course.util.ExoPlayerDataSourceFactory
import `in`.testpress.network.RetrofitCall
import android.content.Context
import androidx.annotation.VisibleForTesting
import com.google.android.exoplayer2.drm.ExoMediaDrm
import com.google.android.exoplayer2.drm.HttpMediaDrmCallback
import com.google.android.exoplayer2.drm.MediaDrmCallback
import java.io.IOException
import java.util.*


internal class CustomHttpDrmMediaCallback @VisibleForTesting internal constructor(
    val contentId: Long,
    val isDownload: Boolean = false,
    private val httpMediaDrmCallback: MediaDrmCallback,
    private val drmLicenseCallProvider: (Long, Boolean) -> RetrofitCall<NetworkDRMLicenseAPIResult>
) : MediaDrmCallback {

    @JvmOverloads
    constructor(
        context: Context,
        contentId: Long,
        isDownload: Boolean = false
    ) : this(
        contentId = contentId,
        isDownload = isDownload,
        httpMediaDrmCallback = HttpMediaDrmCallback(
            "",
            false,
            ExoPlayerDataSourceFactory(context.applicationContext).getHttpDataSourceFactory()
        ),
        drmLicenseCallProvider = { id, download ->
            CourseNetwork(context.applicationContext).getDRMLicenseURL(id, download)
        }
    )

    @Throws(IOException::class)
    private fun fetchDrmLicenseURL(): String {
        val response = drmLicenseCallProvider(contentId, isDownload).execute()
        if (response.isSuccessful) {
            return response.body()?.licenseUrl?.takeIf { it.isNotBlank() }
                ?: throw IOException("DRM license URL missing in API response for contentId=$contentId")
        }
        throw IOException("Failed to fetch DRM license URL (HTTP ${response.code()}) for contentId=$contentId")
    }

    override fun executeKeyRequest(uuid: UUID, request: ExoMediaDrm.KeyRequest): ByteArray {
        val drmLicenseURL: String = fetchDrmLicenseURL()
        val updatedRequest = ExoMediaDrm.KeyRequest(request.data, drmLicenseURL)
        return httpMediaDrmCallback.executeKeyRequest(uuid, updatedRequest)
    }

    override fun executeProvisionRequest(
        uuid: UUID,
        request: ExoMediaDrm.ProvisionRequest
    ): ByteArray {
        val updatedRequest = ExoMediaDrm.ProvisionRequest(request.data, request.defaultUrl)
        return httpMediaDrmCallback.executeProvisionRequest(uuid, updatedRequest)
    }
}