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
    private var playerParent: ViewGroup? = null
    private var playerIndex = 0
    private var playerLayoutParams: ViewGroup.LayoutParams? = null
    private var followedControls: PlayerControlView? = null
    private val controlsVisibilityListener = PlayerControlView.VisibilityListener { visibility ->
        fadeForControls(isShowing = visibility == View.VISIBLE)
    }
    private var onOverlayUrlLoaded: ((String?) -> Unit)? = null

    init {
        visibility = View.GONE
        isClickable = false
        isFocusable = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }

    /** Starts the overlay where it is laid out, such as over an embedded player's WebView. */
    fun show(lifecycleOwner: LifecycleOwner) {
        if (isStarted) return
        isStarted = true
        lifecycleOwner.lifecycle.addObserver(this)
        val onLoaded: (String?) -> Unit = { overlayUrl ->
            onOverlayUrlLoaded = null
            if (overlayUrl != null && isOnInstituteSite(overlayUrl)) {
                load(overlayUrl)
            }
        }
        onOverlayUrlLoaded = onLoaded
        FestiveCampaignRepository.loadVideoPlayerOverlayUrl(context, onLoaded)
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

    // The animation stays on the player's baseline and steps aside for the controls
    // instead of moving above them, which on a portrait player would be mid-screen.
    private fun fadeWhileControlsShowOn(playerView: PlayerView) {
        val controls = playerView.findViewById<PlayerControlView>(
            com.google.android.exoplayer2.ui.R.id.exo_controller
        ) ?: return
        followedControls = controls
        alpha = if (controls.visibility == View.VISIBLE) 0f else 1f
        controls.addVisibilityListener(controlsVisibilityListener)
    }

    private fun fadeForControls(isShowing: Boolean) {
        animate().cancel()
        animate().alpha(if (isShowing) 0f else 1f).setDuration(FADE_DURATION_MS)
    }

    private fun isOnInstituteSite(url: String): Boolean {
        val baseUrl = TestpressSdk.getTestpressSession(context)?.instituteSettings?.baseUrl ?: return false
        val site = Uri.parse(baseUrl)
        val page = Uri.parse(url)
        return page.scheme != null && page.host != null &&
            page.scheme.equals(site.scheme, ignoreCase = true) &&
            page.host.equals(site.host, ignoreCase = true)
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

    private fun onPageReady() {
        visibility = View.VISIBLE
    }

    private fun onPageFailed() {
        visibility = View.GONE
    }

    private fun release(lifecycleOwner: LifecycleOwner) {
        lifecycleOwner.lifecycle.removeObserver(this)
        onOverlayUrlLoaded?.let { FestiveCampaignRepository.cancel(it) }
        onOverlayUrlLoaded = null
        followedControls?.removeVisibilityListener(controlsVisibilityListener)
        followedControls = null
        animate().cancel()
        if (playerParent != null) {
            (parent as? ViewGroup)?.removeView(this)
            playerParent = null
        }
        webView?.let {
            removeView(it)
            it.destroy()
        }
        webView = null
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
            if (webView == null || view == null) return
            if (hasFailed) {
                onPageFailed()
                return
            }
            // Show only when the artwork really rendered; if a stylesheet or script failed
            // to load, the page would otherwise show bare greeting text over the video.
            view.evaluateJavascript(ARTWORK_RENDERED_SCRIPT) { result ->
                if (webView == null) return@evaluateJavascript
                if (result == "true") onPageReady() else onPageFailed()
            }
        }
    }

    companion object {
        private const val FADE_DURATION_MS = 200L
        private const val ARTWORK_RENDERED_SCRIPT =
            "(function () {" +
                "var overlay = document.querySelector('[data-festive-video]');" +
                "return !!(window.tpFestives && overlay && getComputedStyle(overlay).position === 'absolute');" +
                "})()"

        /** Lays the animation inside a native player, under its controls, fading out while they show. */
        @JvmStatic
        fun showInside(playerView: PlayerView, lifecycleOwner: LifecycleOwner) {
            val overlayFrame = playerView.overlayFrameLayout ?: return
            val isAlreadyShowing = (0 until overlayFrame.childCount).any {
                overlayFrame.getChildAt(it) is FestiveOverlayView
            }
            if (isAlreadyShowing) return
            val overlay = FestiveOverlayView(playerView.context)
            overlayFrame.addView(overlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            overlay.fadeWhileControlsShowOn(playerView)
            overlay.show(lifecycleOwner)
        }
    }
}
