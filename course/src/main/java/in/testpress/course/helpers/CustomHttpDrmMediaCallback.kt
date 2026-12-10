package `in`.testpress.course.helpers

import `in`.testpress.course.network.CourseNetwork
import `in`.testpress.course.util.ExoPlayerDataSourceFactory
import android.content.Context
import com.google.android.exoplayer2.drm.ExoMediaDrm
import com.google.android.exoplayer2.drm.HttpMediaDrmCallback
import com.google.android.exoplayer2.drm.MediaDrmCallback
import java.io.IOException
import java.util.*

internal class DrmLicenseRequestException(message: String) : IOException(message)

internal class CustomHttpDrmMediaCallback @JvmOverloads constructor(
    val context: Context, 
    val contentId: Long, 
    val isDownload: Boolean = false
) : MediaDrmCallback {

    private val httpMediaDrmCallback = HttpMediaDrmCallback(
        "",
        false,
        ExoPlayerDataSourceFactory(context).getHttpDataSourceFactory()
    )
    val courseNetwork = CourseNetwork(context)

    @Throws(IOException::class)
    private fun fetchDrmLicenseURL(): String {
        val response = courseNetwork.getDRMLicenseURL(contentId, isDownload).execute()
        if (!response.isSuccessful) {
            throw DrmLicenseRequestException("License service returned an unsuccessful response")
        }
        return response.body()?.licenseUrl?.takeIf { it.isNotBlank() }
            ?: throw DrmLicenseRequestException("License service returned no license URL")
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