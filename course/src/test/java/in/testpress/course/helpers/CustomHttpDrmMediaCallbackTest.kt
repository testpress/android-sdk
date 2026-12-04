package `in`.testpress.course.helpers

import `in`.testpress.course.network.NetworkDRMLicenseAPIResult
import `in`.testpress.network.RetrofitCall
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.drm.ExoMediaDrm
import com.google.android.exoplayer2.drm.MediaDrmCallback
import okhttp3.ResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.mockito.Mockito
import retrofit2.Response
import java.io.IOException
import java.util.UUID

class CustomHttpDrmMediaCallbackTest {

    private val dummyKeyRequest = ExoMediaDrm.KeyRequest(byteArrayOf(1, 2, 3), "")

    @Test
    fun executeKeyRequest_forwardsFetchedLicenseUrl() {
        val expectedBytes = byteArrayOf(9, 8, 7)
        var capturedLicenseUrl: String? = null
        val delegate = object : MediaDrmCallback {
            override fun executeProvisionRequest(
                uuid: UUID,
                request: ExoMediaDrm.ProvisionRequest
            ): ByteArray = ByteArray(0)

            override fun executeKeyRequest(uuid: UUID, request: ExoMediaDrm.KeyRequest): ByteArray {
                capturedLicenseUrl = request.licenseServerUrl
                return expectedBytes
            }
        }
        @Suppress("UNCHECKED_CAST")
        val call = Mockito.mock(RetrofitCall::class.java) as RetrofitCall<NetworkDRMLicenseAPIResult>
        Mockito.`when`(call.execute()).thenReturn(
            Response.success(NetworkDRMLicenseAPIResult("https://license.testpress.in/widevine"))
        )

        val callback = CustomHttpDrmMediaCallback(
            contentId = 42L,
            isDownload = false,
            httpMediaDrmCallback = delegate,
            drmLicenseCallProvider = { _, _ -> call }
        )

        val result = callback.executeKeyRequest(C.WIDEVINE_UUID, dummyKeyRequest)
        assertEquals("https://license.testpress.in/widevine", capturedLicenseUrl)
        assertArrayEquals(expectedBytes, result)
    }

    @Test
    fun executeKeyRequest_throwsIOExceptionWithHttpStatusOnApiFailure() {
        @Suppress("UNCHECKED_CAST")
        val call = Mockito.mock(RetrofitCall::class.java) as RetrofitCall<NetworkDRMLicenseAPIResult>
        Mockito.`when`(call.execute()).thenReturn(
            Response.error(401, ResponseBody.create(null, "Unauthorized"))
        )

        val callback = CustomHttpDrmMediaCallback(
            contentId = 42L,
            isDownload = false,
            httpMediaDrmCallback = Mockito.mock(MediaDrmCallback::class.java),
            drmLicenseCallProvider = { _, _ -> call }
        )

        try {
            callback.executeKeyRequest(C.WIDEVINE_UUID, dummyKeyRequest)
            fail("Expected IOException for HTTP 401 response")
        } catch (e: IOException) {
            assertTrue(e.message?.contains("HTTP 401") == true)
        }
    }

    @Test
    fun executeKeyRequest_throwsIOExceptionWhenLicenseUrlIsBlank() {
        @Suppress("UNCHECKED_CAST")
        val call = Mockito.mock(RetrofitCall::class.java) as RetrofitCall<NetworkDRMLicenseAPIResult>
        Mockito.`when`(call.execute()).thenReturn(
            Response.success(NetworkDRMLicenseAPIResult("  "))
        )

        val callback = CustomHttpDrmMediaCallback(
            contentId = 42L,
            isDownload = false,
            httpMediaDrmCallback = Mockito.mock(MediaDrmCallback::class.java),
            drmLicenseCallProvider = { _, _ -> call }
        )

        try {
            callback.executeKeyRequest(C.WIDEVINE_UUID, dummyKeyRequest)
            fail("Expected IOException for blank licenseUrl")
        } catch (e: IOException) {
            assertTrue(e.message?.contains("missing") == true)
        }
    }
}
