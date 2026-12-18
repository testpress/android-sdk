package `in`.testpress.course.festive

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import `in`.testpress.core.TestpressSdk
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.exoplayer2.ui.PlayerControlView
import com.google.android.exoplayer2.ui.PlayerView

/**
 * Lays the festive animation over a video player.
 *
 * The artwork is not bundled in the app: this view loads a transparent page from the
 * institute's site that renders the same templates, styles and script as the website,
 * so the design is maintained only in testpress_python. The page's WebView is created
 * only while a campaign is running, and the view never takes touches, so player
 * gestures keep working underneath it. Only pages on the institute's own site are
 * loaded, and the page is not allowed to navigate anywhere else.
 */
class FestiveOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs), LifecycleEventObserver {

    private var webView: WebView? = null
    private var isStarted = false
    private var isPageReady = false
    private var bottomInsetPixels = 0
    private var playerParent: ViewGroup? = null
    private var playerIndex = 0
    private var playerLayoutParams: ViewGroup.LayoutParams? = null
    private var followedControls: PlayerControlView? = null
    private val controlsVisibilityListener = PlayerControlView.VisibilityListener {
        followedControls?.let { controls -> controls.post { setBottomInset(heightOfVisible(controls)) } }
    }
    private var onOverlayUrlLoaded: ((String?) -> Unit)? = null

    init {
        visibility = View.GONE
        isClickable = false
        isFocusable = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }

    fun show(lifecycleOwner: LifecycleOwner, player: FestivePlayer) {
        if (isStarted) return
        isStarted = true
        lifecycleOwner.lifecycle.addObserver(this)
        val onLoaded: (String?) -> Unit = { overlayUrl ->
            onOverlayUrlLoaded = null
            if (overlayUrl != null && isOnInstituteSite(overlayUrl)) {
                load(withPlayer(overlayUrl, player))
            }
        }
        onOverlayUrlLoaded = onLoaded
        FestiveCampaignRepository.loadVideoPlayerOverlayUrl(context, onLoaded)
    }

    /** Keeps the animation above the native player's controls while they are showing. */
    fun followControlsOf(playerView: PlayerView) {
        val controls = playerView.findViewById<PlayerControlView>(
            com.google.android.exoplayer2.ui.R.id.exo_controller
        ) ?: return
        if (followedControls === controls) return
        followedControls?.removeVisibilityListener(controlsVisibilityListener)
        followedControls = controls
        controls.addVisibilityListener(controlsVisibilityListener)
        controls.post { setBottomInset(heightOfVisible(controls)) }
    }

    /** Moves the overlay over a fullscreen view that is drawn outside the player, such as an embedded player's fullscreen. */
    fun moveOnTopOf(container: ViewGroup) {
        val currentParent = parent as? ViewGroup ?: return
        if (currentParent === container) return
        if (playerParent == null) {
            playerParent = currentParent
            playerIndex = currentParent.indexOfChild(this)
            playerLayoutParams = layoutParams
        }
        currentParent.removeView(this)
        container.addView(this, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    fun returnToPlayer() {
        val home = playerParent ?: return
        (parent as? ViewGroup)?.removeView(this)
        home.addView(this, playerIndex, playerLayoutParams)
        playerParent = null
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun dispatchTouchEvent(event: MotionEvent): Boolean = false

    override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
        when (event) {
            Lifecycle.Event.ON_RESUME -> webView?.onResume()
            Lifecycle.Event.ON_PAUSE -> webView?.onPause()
            Lifecycle.Event.ON_DESTROY -> release(source)
            else -> {}
        }
    }

    private fun isOnInstituteSite(url: String): Boolean {
        val baseUrl = TestpressSdk.getTestpressSession(context)?.instituteSettings?.baseUrl ?: return false
        val site = Uri.parse(baseUrl)
        val page = Uri.parse(url)
        return page.scheme != null && page.host != null &&
            page.scheme.equals(site.scheme, ignoreCase = true) &&
            page.host.equals(site.host, ignoreCase = true)
    }

    private fun withPlayer(overlayUrl: String, player: FestivePlayer): String {
        return Uri.parse(overlayUrl).buildUpon()
            .appendQueryParameter("player", player.queryValue)
            .build()
            .toString()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun load(url: String) {
        val overlayWebView = WebView(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            isFocusable = false
            settings.javaScriptEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = OverlayWebViewClient()
        }
        addView(overlayWebView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        webView = overlayWebView
        // INVISIBLE rather than GONE so the page is laid out at the player's size while it loads.
        visibility = View.INVISIBLE
        overlayWebView.loadUrl(url)
    }

    private fun setBottomInset(pixels: Int) {
        bottomInsetPixels = pixels
        applyBottomInset()
    }

    private fun applyBottomInset() {
        if (!isPageReady) return
        val cssPixels = bottomInsetPixels / resources.displayMetrics.density
        webView?.evaluateJavascript("window.tpFestives && window.tpFestives.setBottomInset($cssPixels)", null)
    }

    private fun heightOfVisible(controls: ViewGroup): Int {
        if (controls.visibility != View.VISIBLE) return 0
        return controls.getChildAt(0)?.height ?: 0
    }

    private fun onPageReady() {
        isPageReady = true
        applyBottomInset()
        visibility = View.VISIBLE
    }

    private fun onPageFailed() {
        isPageReady = false
        visibility = View.GONE
    }

    private fun release(lifecycleOwner: LifecycleOwner) {
        lifecycleOwner.lifecycle.removeObserver(this)
        onOverlayUrlLoaded?.let { FestiveCampaignRepository.cancel(it) }
        onOverlayUrlLoaded = null
        followedControls?.removeVisibilityListener(controlsVisibilityListener)
        followedControls = null
        if (playerParent != null) {
            (parent as? ViewGroup)?.removeView(this)
            playerParent = null
        }
        webView?.let {
            removeView(it)
            it.destroy()
        }
        webView = null
        isPageReady = false
    }

    private inner class OverlayWebViewClient : WebViewClient() {
        private var hasFailed = false

        // The overlay is a single page; block links, redirects and script navigation.
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            if (request?.isForMainFrame == true) {
                hasFailed = true
                onPageFailed()
            }
            return true
        }

        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
            if (request?.isForMainFrame == true) hasFailed = true
        }

        override fun onReceivedHttpError(
            view: WebView?,
            request: WebResourceRequest?,
            errorResponse: WebResourceResponse?
        ) {
            if (request?.isForMainFrame == true) hasFailed = true
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            if (webView == null) return
            if (hasFailed) onPageFailed() else onPageReady()
        }
    }
}
