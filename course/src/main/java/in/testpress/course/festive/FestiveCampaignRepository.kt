package `in`.testpress.course.festive

import `in`.testpress.core.TestpressCallback
import `in`.testpress.core.TestpressException
import `in`.testpress.core.TestpressSdk
import `in`.testpress.course.network.CourseNetwork
import `in`.testpress.course.network.NetworkAppFestiveCampaign
import android.content.Context
import android.os.SystemClock

/**
 * Asks the server whether a festive campaign is running for this institute's app.
 *
 * The campaign itself is configured only in testpress_python (app/domain/festives/config.py);
 * the answer is kept in memory for an hour so opening videos does not call the API each time.
 */
object FestiveCampaignRepository {
    private const val CACHE_DURATION_MS = 60 * 60 * 1000L

    private var cachedOverlayUrl: String? = null
    private var cachedAt: Long? = null
    private val pendingCallbacks = mutableListOf<(String?) -> Unit>()
    private var isFetching = false

    /** Callbacks run on the main thread, where Retrofit delivers responses; call [cancel] when the caller goes away. */
    fun loadVideoPlayerOverlayUrl(context: Context, onLoaded: (String?) -> Unit) {
        if (isCacheFresh()) {
            onLoaded(cachedOverlayUrl)
            return
        }
        if (!TestpressSdk.hasActiveSession(context)) {
            onLoaded(null)
            return
        }
        pendingCallbacks.add(onLoaded)
        if (!isFetching) {
            fetch(context.applicationContext)
        }
    }

    fun cancel(onLoaded: (String?) -> Unit) {
        pendingCallbacks.remove(onLoaded)
    }

    private fun fetch(context: Context) {
        isFetching = true
        CourseNetwork(context).getAppFestiveCampaign()
            .enqueue(object : TestpressCallback<NetworkAppFestiveCampaign>() {
                override fun onSuccess(result: NetworkAppFestiveCampaign) {
                    cachedOverlayUrl = result.videoPlayerOverlayUrl
                    cachedAt = SystemClock.elapsedRealtime()
                    deliver(cachedOverlayUrl)
                }

                override fun onException(exception: TestpressException?) {
                    deliver(null)
                }
            })
    }

    private fun deliver(overlayUrl: String?) {
        isFetching = false
        val callbacks = pendingCallbacks.toList()
        pendingCallbacks.clear()
        callbacks.forEach { it(overlayUrl) }
    }

    private fun isCacheFresh(): Boolean {
        val cachedAt = cachedAt ?: return false
        return SystemClock.elapsedRealtime() - cachedAt < CACHE_DURATION_MS
    }
}
