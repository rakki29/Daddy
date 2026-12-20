package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Message
import android.util.Rational
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.ChannelItem
import com.example.data.network.PopupGuard
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.nativeKeyCode
import android.view.KeyEvent as AndroidKeyEvent
import com.example.ui.components.ChannelCard
import com.example.ui.components.rememberIsAndroidTv
import com.example.ui.components.tvFocusHighlight
import com.example.ui.theme.FavoriteAmber
import com.example.ui.theme.LivePulseRed
import com.example.ui.theme.StadiumObsidian

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PlayerScreen(
    channel: ChannelItem,
    allChannels: List<ChannelItem>,
    settings: AppSettings,
    onBack: () -> Unit,
    onToggleFavorite: (ChannelItem) -> Unit,
    onSwitchChannel: (ChannelItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var blockedCount by remember { mutableIntStateOf(0) }
    var currentPageUrl by remember(channel.url) { mutableStateOf(channel.url) }
    var hasLoadError by remember(channel.url) { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var showSwitcherSheet by remember { mutableStateOf(false) }

    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // Keep screen on & restore orientation/system bars cleanly on exit
    DisposableEffect(settings.keepScreenOn) {
        if (settings.keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, view)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Handle WebView destruction on exit so audio stops immediately
    DisposableEffect(Unit) {
        onDispose {
            customViewCallback?.onCustomViewHidden()
            webViewRef?.let { wv ->
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.removeAllViews()
                wv.destroy()
            }
            webViewRef = null
        }
    }

    // Load new URL whenever channel switches
    LaunchedEffect(channel.url) {
        hasLoadError = false
        blockedCount = 0
        currentPageUrl = channel.url
        webViewRef?.loadUrl(channel.url)
    }

    fun exitCustomFullscreen() {
        customViewCallback?.onCustomViewHidden()
        customFullscreenView = null
        customViewCallback = null
        activity?.window?.let { window ->
            WindowCompat.getInsetsController(window, view)
                .show(WindowInsetsCompat.Type.systemBars())
        }
        if (settings.autoLandscape) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            isLandscape = false
        }
    }

    BackHandler {
        when {
            customFullscreenView != null -> exitCustomFullscreen()
            webViewRef?.canGoBack() == true -> webViewRef?.goBack()
            else -> onBack()
        }
    }

    val isTv = rememberIsAndroidTv()

    fun switchRelativeChannel(delta: Int) {
        if (allChannels.size < 2) return
        val currentIndex = allChannels.indexOfFirst { it.id == channel.id }
        val nextIndex = if (currentIndex == -1) 0 else (currentIndex + delta + allChannels.size) % allChannels.size
        onSwitchChannel(allChannels[nextIndex])
    }

    val hasExternalBrowser = remember(context) {
        val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
        probe.resolveActivity(context.packageManager) != null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StadiumObsidian)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key.nativeKeyCode) {
                        AndroidKeyEvent.KEYCODE_CHANNEL_UP,
                        AndroidKeyEvent.KEYCODE_PAGE_UP -> {
                            switchRelativeChannel(1)
                            true
                        }
                        AndroidKeyEvent.KEYCODE_CHANNEL_DOWN,
                        AndroidKeyEvent.KEYCODE_PAGE_DOWN -> {
                            switchRelativeChannel(-1)
                            true
                        }
                        AndroidKeyEvent.KEYCODE_INFO,
                        AndroidKeyEvent.KEYCODE_MENU,
                        AndroidKeyEvent.KEYCODE_GUIDE -> {
                            showSwitcherSheet = true
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Top Player Control Bar
            Surface(
                color = StadiumObsidian,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .tvFocusHighlight(shape = CircleShape, focusedBorderWidth = 2.dp, focusedScale = 1.08f)
                                .testTag("player_back_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.player_back),
                                tint = Color.White,
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = channel.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(LivePulseRed)
                                    )
                                    Text(
                                        text = stringResource(R.string.player_live_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LivePulseRed,
                                    )
                                }
                                if (settings.popupShieldEnabled) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Shield,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = if (blockedCount > 0) {
                                                stringResource(R.string.player_shield_blocked_format, blockedCount)
                                            } else {
                                                stringResource(R.string.player_shield_active)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = { onToggleFavorite(channel) },
                            modifier = Modifier
                                .tvFocusHighlight(shape = CircleShape, focusedBorderWidth = 2.dp, focusedScale = 1.08f)
                                .testTag("player_fav_btn"),
                        ) {
                            Icon(
                                imageVector = if (channel.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = stringResource(R.string.cd_toggle_favorite),
                                tint = if (channel.isFavorite) FavoriteAmber else Color.White,
                            )
                        }

                        IconButton(
                            onClick = { showSwitcherSheet = true },
                            modifier = Modifier
                                .tvFocusHighlight(shape = CircleShape, focusedBorderWidth = 2.dp, focusedScale = 1.08f)
                                .testTag("player_switch_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = stringResource(R.string.player_switch_channel),
                                tint = Color.White,
                            )
                        }
                    }

                    if (progress in 1..99) {
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Stream WebView Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.Black),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            setBackgroundColor(android.graphics.Color.BLACK)
                            isFocusable = true
                            isFocusableInTouchMode = true
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                            this@apply.settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                mediaPlaybackRequiresUserGesture = false
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                allowFileAccess = false
                                allowContentAccess = false
                                javaScriptCanOpenWindowsAutomatically = false
                                setSupportMultipleWindows(true)
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    val target = request?.url?.toString() ?: return false
                                    val isMainFrame = request.isForMainFrame
                                    val shouldBlock = if (isMainFrame) {
                                        PopupGuard.shouldBlockNavigation(
                                            targetUrl = target,
                                            currentPageUrl = currentPageUrl,
                                            portalUrl = settings.portalUrl,
                                            popupShieldEnabled = settings.popupShieldEnabled,
                                            strictDomainLock = settings.strictDomainLock,
                                        )
                                    } else {
                                        !PopupGuard.isAllowedScheme(target) ||
                                            (settings.popupShieldEnabled && PopupGuard.isBlockedAdOrTrackerUrl(target))
                                    }
                                    if (shouldBlock) {
                                        blockedCount++
                                        return true
                                    }
                                    return false
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    hasLoadError = false
                                    if (!url.isNullOrBlank()) currentPageUrl = url
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (!url.isNullOrBlank()) currentPageUrl = url
                                    if (settings.popupShieldEnabled) {
                                        view?.evaluateJavascript(PopupGuard.POPUP_SHIELD_JS, null)
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?,
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        hasLoadError = true
                                    }
                                }
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                }

                                override fun onCreateWindow(
                                    view: WebView?,
                                    isDialog: Boolean,
                                    isUserGesture: Boolean,
                                    resultMsg: Message?,
                                ): Boolean {
                                    if (settings.popupShieldEnabled) {
                                        blockedCount++
                                        return false
                                    }
                                    return super.onCreateWindow(view, isDialog, isUserGesture, resultMsg)
                                }

                                override fun onShowCustomView(
                                    customView: View?,
                                    callback: CustomViewCallback?,
                                ) {
                                    if (customFullscreenView != null) {
                                        callback?.onCustomViewHidden()
                                        return
                                    }
                                    customFullscreenView = customView
                                    customViewCallback = callback
                                    activity?.window?.let { window ->
                                        val controller = WindowCompat.getInsetsController(window, view)
                                        controller.systemBarsBehavior =
                                            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                                        controller.hide(WindowInsetsCompat.Type.systemBars())
                                    }
                                    if (settings.autoLandscape) {
                                        activity?.requestedOrientation =
                                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                        isLandscape = true
                                    }
                                }

                                override fun onHideCustomView() {
                                    exitCustomFullscreen()
                                }
                            }

                            loadUrl(channel.url)
                            webViewRef = this
                        }
                    },
                )

                if (hasLoadError) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(StadiumObsidian.copy(alpha = 0.94f))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.player_error_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.player_error_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = {
                                hasLoadError = false
                                webViewRef?.loadUrl(channel.url)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("player_error_retry_btn"),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.player_reload))
                        }
                    }
                }
            }

            // Bottom Action Bar
            Surface(
                color = StadiumObsidian,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (isTv) {
                        Text(
                            text = stringResource(R.string.tv_remote_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { webViewRef?.reload() },
                            modifier = Modifier
                                .tvFocusHighlight(shape = CircleShape, focusedBorderWidth = 2.dp, focusedScale = 1.08f)
                                .testTag("player_reload_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.player_reload),
                                tint = Color.White,
                            )
                        }

                        if (!isTv) {
                            IconButton(
                                onClick = {
                                    isLandscape = !isLandscape
                                    activity?.requestedOrientation = if (isLandscape) {
                                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                    } else {
                                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                    }
                                },
                                modifier = Modifier
                                    .tvFocusHighlight(shape = CircleShape, focusedBorderWidth = 2.dp, focusedScale = 1.08f)
                                    .testTag("player_rotate_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ScreenRotation,
                                    contentDescription = stringResource(R.string.player_rotate),
                                    tint = if (isLandscape) MaterialTheme.colorScheme.primary else Color.White,
                                )
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null && !isTv) {
                            IconButton(
                                onClick = {
                                    runCatching {
                                        val params = PictureInPictureParams.Builder()
                                            .setAspectRatio(Rational(16, 9))
                                            .build()
                                        activity.enterPictureInPictureMode(params)
                                    }
                                },
                                modifier = Modifier
                                    .tvFocusHighlight(shape = CircleShape, focusedBorderWidth = 2.dp, focusedScale = 1.08f)
                                    .testTag("player_pip_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureInPictureAlt,
                                    contentDescription = stringResource(R.string.player_pip),
                                    tint = Color.White,
                                )
                            }
                        }

                        if (hasExternalBrowser) {
                            IconButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(currentPageUrl))
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier
                                    .tvFocusHighlight(shape = CircleShape, focusedBorderWidth = 2.dp, focusedScale = 1.08f)
                                    .testTag("player_external_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.OpenInBrowser,
                                    contentDescription = stringResource(R.string.player_open_external),
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fullscreen HTML5 Video Overlay
        customFullscreenView?.let { fsView ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            (fsView.parent as? ViewGroup)?.removeView(fsView)
                            addView(
                                fsView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                    },
                )
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(12.dp),
                ) {
                    IconButton(
                        onClick = { exitCustomFullscreen() },
                        modifier = Modifier.testTag("player_exit_fullscreen_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FullscreenExit,
                            contentDescription = stringResource(R.string.player_exit_fullscreen),
                            tint = Color.White,
                        )
                    }
                }
            }
        }

        // Quick Channel Switcher Bottom Sheet
        if (showSwitcherSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSwitcherSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.player_switch_channel),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 28.dp),
                    ) {
                        items(allChannels, key = { "switch_${it.id}" }) { ch ->
                            ChannelCard(
                                channel = ch,
                                onClick = {
                                    showSwitcherSheet = false
                                    onSwitchChannel(ch)
                                },
                                onToggleFavorite = { onToggleFavorite(ch) },
                            )
                        }
                    }
                }
            }
        }
    }
}
