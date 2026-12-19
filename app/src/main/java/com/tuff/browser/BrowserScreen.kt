package com.tuff.browser

import android.content.Context
import android.content.Intent
import android.webkit.CookieManager
import android.widget.Toast
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.key
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

private fun captureThumb(tab: Tab) {
    val wv = tab.webView ?: return
    if (wv.width <= 0 || wv.height <= 0) return
    try {
        val w = 360
        val h = (w * wv.height.toFloat() / wv.width).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val sc = w.toFloat() / wv.width
        c.scale(sc, sc)
        wv.draw(c)
        tab.thumb = bmp
    } catch (_: Throwable) {}
}

@Composable
fun BrowserScreen(onSync: () -> Unit) {
    val ctx = LocalContext.current
    Store.sysDark = isSystemInDarkTheme()
    val dark = Store.effective != ThemeMode.LIGHT
    val pageBg = themeBase()
    val bd = rememberLayerBackdrop { drawRect(pageBg); drawContent() }
    val tab = Host.current
    val webShowing = tab != null && (tab.webView != null || tab.url.isNotBlank())
    // WebView'i iki kez çizmek titreme yapıyor. Bunun yerine sayfanın küçük bir anlık görüntüsü alınıp cam o görüntüyü bulanıklaştırıyor.
    val glassOn = Store.lens && android.os.Build.VERSION.SDK_INT >= 31
    val webLive = webShowing && glassOn && Store.glassMode == 0
    val webSnap = webShowing && glassOn && Store.glassMode == 1
    val act = ctx as? android.app.Activity
    // Sitenin rengi bilinirse durum ve gezinme çubuğu onu alır; yoksa uygulama teması
    val useSite = webShowing && tab?.pageColor != null
    val siteColor by androidx.compose.animation.animateColorAsState(tab?.pageColor ?: pageBg, tween(300), label = "siteColor")
    val lightBars = if (useSite) siteColor.luminance() > 0.5f else (webShowing && !dark)
    androidx.compose.runtime.SideEffect {
        act?.window?.let { w ->
            val c = androidx.core.view.WindowCompat.getInsetsController(w, w.decorView)
            c.isAppearanceLightStatusBars = lightBars
            c.isAppearanceLightNavigationBars = lightBars
        }
    }
    val snap = remember { mutableStateOf<ImageBitmap?>(null) }
    val snapBd = rememberLayerBackdrop { drawRect(pageBg); drawContent() }
    val snapReady by remember { androidx.compose.runtime.derivedStateOf { snap.value != null } }
    LaunchedEffect(webSnap, tab?.id, pageBg) {
        if (!webSnap) { snap.value = null; return@LaunchedEffect }
        while (true) {
            val cur = Host.current
            val wv = cur?.webView
            if (wv != null && wv.width > 0 && wv.height > 0 && wv.isAttachedToWindow) {
                pageSnapshot(wv, pageBg.toArgb())?.let { snap.value = it.asImageBitmap() }
            }
            val active = System.currentTimeMillis() - Host.lastScroll < 500 || cur?.loading == true
            kotlinx.coroutines.delay(if (active) 120L else 700L)
        }
    }

    var editing by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf<String?>(null) }
    var find by remember { mutableStateOf<String?>(null) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val navDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp().value }
    val barUp = Host.barVisible
    // Alta yapışık öğe varken WebView, adres çubuğunun üstünde biter (Chrome/Safari gibi); öğe çubuğun altına girmez
    val liftDp = if (Store.liftFixed && tab?.hasFixed == true && barUp && !editing) 67.dp else 0.dp
    // Sayfada alta yapışık öğe var mı? (JS her taramada window.__tuffHas yazar)
    LaunchedEffect(tab?.id, Store.liftFixed) {
        while (true) {
            kotlinx.coroutines.delay(700L)
            val t = Host.current ?: continue
            if (panel != null || Host.dlPrompt != null) continue
            if (!Store.liftFixed) { t.hasFixed = false; continue }
            try { t.webView?.evaluateJavascript("(window.__tuffHas|0)") { r -> t.hasFixed = (r == "1") } } catch (_: Throwable) {}
        }
    }
    // Sayfa rengi: durum ve gezinme çubuğu sitenin arka planına uysun
    LaunchedEffect(tab?.id) {
        while (true) {
            kotlinx.coroutines.delay(900L)
            val t = Host.current ?: continue
            if (panel != null || Host.dlPrompt != null) continue
            try {
                t.webView?.evaluateJavascript(COLOR_JS) { r ->
                    val p = r?.trim('"')?.split(',')?.mapNotNull { it.toIntOrNull() }
                    t.pageColor = if (p != null && p.size == 4 && p[3] > 200) Color(p[0], p[1], p[2]) else null
                }
            } catch (_: Throwable) {}
        }
    }

    BackHandler(enabled = Host.customView != null) { Host.customCb?.onCustomViewHidden(); Host.customView = null; Host.customCb = null }
    BackHandler(enabled = Host.customView == null && (menuOpen || panel != null || editing || find != null || Host.linkMenu != null)) {
        when {
            Host.linkMenu != null -> Host.linkMenu = null
            menuOpen -> menuOpen = false
            panel != null -> panel = null
            find != null -> { tab?.webView?.clearMatches(); find = null }
            editing -> editing = false
        }
    }
    BackHandler(enabled = Host.customView == null && !menuOpen && panel == null && !editing && find == null && tab != null && (tab.canBack || Host.tabs.size > 1)) {
        val cur = tab!!
        if (cur.canBack) cur.webView?.goBack() else Host.closeTab(cur)
    }

    CompositionLocalProvider(LocalIsDark provides dark) {
        Box(Modifier.fillMaxSize().background(if (useSite) siteColor else pageBg)) {
            // 0) Sayfa anlık görüntüsü: WebView'in altında, yalnızca cam için örneklenir
            if (webSnap) Box(Modifier.fillMaxSize().layerBackdrop(snapBd)) { SnapLayer(snap) }
            // 1) İçerik (cam yüzeylerin örnekleyeceği katman)
            Box(Modifier.fillMaxSize().then(if (webShowing && !webLive) Modifier else Modifier.layerBackdrop(bd))) {
                if (tab != null && (tab.webView != null || tab.url.isNotBlank())) {
                    androidx.compose.runtime.key(tab.id) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize().statusBarsPadding().windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = liftDp),
                            update = { v -> v.setLayerType(if (Store.glassMode == 0 && Store.lens) android.view.View.LAYER_TYPE_HARDWARE else android.view.View.LAYER_TYPE_NONE, null) },
                            factory = { c ->
                                val wv = tab.webView ?: createWebView(c, tab).also { tab.webView = it }
                                (wv.parent as? ViewGroup)?.removeView(wv)
                                tab.pending?.let { u -> wv.loadUrl(Privacy.prepare(tab, u), Privacy.headers()); tab.pending = null }
                                wv
                            },
                        )
                    }
                } else {
                    StartPage(incognito = tab?.incognito == true, onSearch = { editing = true })
                }
            }

            // Durum çubuğu alanı: sitenin rengiyle dolar (WebView bu alanın altından başlıyor)
            if (useSite) Box(Modifier.align(Alignment.TopStart).fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(siteColor))
            // Yükleme çubuğu: alt çubuk küçülse ya da gizlense de her zaman görünür (durum çubuğunun hemen altında)
            if (tab != null && webShowing) {
                val pr by androidx.compose.animation.core.animateFloatAsState(
                    if (tab.loading) (tab.progress.coerceIn(4, 100) / 100f) else 1f,
                    androidx.compose.animation.core.tween(220), label = "loadbar")
                val show by androidx.compose.animation.core.animateFloatAsState(
                    if (tab.loading) 1f else 0f, androidx.compose.animation.core.tween(if (tab.loading) 80 else 350), label = "loadbarA")
                if (show > 0.01f) Box(Modifier.align(Alignment.TopStart).statusBarsPadding().fillMaxWidth().height(3.dp).graphicsLayer { alpha = show }) {
                    Box(Modifier.fillMaxWidth(pr).fillMaxHeight().background(Accent, RoundedCornerShape(topEndPercent = 50, bottomEndPercent = 50)))
                }
            }

            // 2) Cam arayüz
            CompositionLocalProvider(LocalBackdrop provides (if (!webShowing || webLive) bd else if (webSnap && snapReady) snapBd else null)) {
                var lastFind by remember { mutableStateOf("") }
                if (find != null) lastFind = find!!
                AnimatedVisibility(
                    visible = find != null && tab != null,
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
                    enter = fadeIn(tween(160)) + slideInVertically(iosPop()) { -it } + scaleIn(iosPop(), 0.9f, TransformOrigin(0.5f, 0f)),
                    exit = fadeOut(tween(140)) + slideOutVertically(tween(220, easing = IosEase)) { -it } + scaleOut(tween(220, easing = IosEase), 0.94f, TransformOrigin(0.5f, 0f))
                ) { if (tab != null) FindBar(tab, find ?: lastFind, { find = it }, { tab.webView?.clearMatches(); find = null }) }
                // Android gezinme çubuğunun arkası: tam genişlikte cam şerit (Chrome'daki siyah alanın yerine)
                if (navDp > 0f) {
                    if (useSite) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(navDp.dp).background(siteColor))
                    else Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(navDp.dp).glass(androidx.compose.foundation.shape.RoundedCornerShape(0.dp)))
                }
                if (menuOpen || Host.linkMenu != null) Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { menuOpen = false })

                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                ) {
                    if (Engine.outdated && tab?.url.isNullOrBlank()) EngineBanner()
                    AnimatedVisibility(
                        visible = menuOpen && tab != null,
                        enter = fadeIn(tween(140)) + scaleIn(iosPop(), 0.6f, TransformOrigin(0f, 1f)) + slideInVertically(iosSpring()) { it / 10 },
                        exit = fadeOut(tween(110)) + scaleOut(tween(190, easing = IosEase), 0.7f, TransformOrigin(0f, 1f))
                    ) {
                        if (tab != null) MenuCard(tab, onClose = { menuOpen = false }, onPanel = { panel = it }, onFind = { find = ""; menuOpen = false })
                    }
                    if (tab != null) BottomBar(tab, editing, { editing = it }, { menuOpen = !menuOpen }, onTabs = {
                        Host.current?.let { captureThumb(it) }; panel = "tabs"
                    })
                }
            }

            // 3) Tam ekran paneller (kendi arka planları var; cam yüzeyleri örneklemesin)
            run {
                var lastPanel by remember { mutableStateOf("tabs") }
                if (panel != null) lastPanel = panel!!
                val shown = panel ?: lastPanel
                AnimatedVisibility(
                    visible = panel != null,
                    enter = fadeIn(tween(220, easing = IosEase)) + slideInVertically(iosSpring()) { it / 6 } + scaleIn(iosSpring(), 0.94f, TransformOrigin(0.5f, 1f)),
                    exit = fadeOut(tween(200, easing = IosEase)) + slideOutVertically(tween(280, easing = IosEase)) { it / 5 } + scaleOut(tween(280, easing = IosEase), 0.96f, TransformOrigin(0.5f, 1f))
                ) {
                    Panel(when (shown) {
                        "bookmarks" -> t("Yer imleri", "Bookmarks"); "history" -> t("Geçmiş", "History")
                        "downloads" -> t("İndirilenler", "Downloads"); "settings" -> t("Ayarlar", "Settings")
                        else -> t("Sekmeler", "Tabs")
                    }, onClose = { panel = null }, wide = shown == "tabs", header = shown != "downloads") {
                        CompositionLocalProvider(LocalLiteGlass provides (shown != "tabs")) {
                            when (shown) {
                                "bookmarks" -> BookmarksPanel(onOpen = { Host.open(it); panel = null }, onSync = onSync)
                                "history" -> HistoryPanel(onOpen = { Host.open(it); panel = null })
                                "downloads" -> DownloadsPanel(onClose = { panel = null })
                                "settings" -> SettingsPanel(onSync = onSync)
                                "tabs" -> TabsPanel(onClose = { panel = null })
                            }
                        }
                    }
                }
            }

            // 4) Tam ekran video
            val cv = Host.customView
            if (cv != null) {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    AndroidView(factory = { (cv.parent as? ViewGroup)?.removeView(cv); cv }, modifier = Modifier.fillMaxSize())
                }
            }
        }

        // Diyaloglar
        var crash by remember { mutableStateOf(takeCrash(ctx)) }
        crash?.let { txt ->
            IosDialog(
                onDismissRequest = { crash = null },
                title = { Text(t("Önceki çökme", "Previous crash")) },
                text = { Text(txt.take(1500), fontSize = 11.sp) },
                confirmButton = { TextButton(onClick = {
                    (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager)
                        .setPrimaryClip(android.content.ClipData.newPlainText("crash", txt)); crash = null
                }) { Text(t("Kopyala", "Copy")) } },
                dismissButton = { TextButton(onClick = { crash = null }) { Text(t("Kapat", "Close")) } }
            )
        }
        Host.permAsk?.let { p ->
            IosDialog(
                onDismissRequest = { p.deny(); Host.permAsk = null },
                title = { Text(hostOf(p.origin).ifBlank { p.origin }) },
                text = { Text(t("Bu site ${p.what} erişimi istiyor.", "This site wants to use your ${p.what}.")) },
                confirmButton = { TextButton({ Host.permAsk = null; p.allow() }) { Text(t("İzin ver", "Allow")) } },
                dismissButton = { TextButton({ Host.permAsk = null; p.deny() }) { Text(t("Reddet", "Deny")) } }
            )
        }
        Host.dlPrompt?.let { p -> DownloadPrompt(p) { Host.dlPrompt = null } }
        Host.linkMenu?.let { link ->
            IosDialog(
                onDismissRequest = { Host.linkMenu = null },
                title = { Text(link, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 14.sp) },
                text = {
                    Column {
                        TextButton({ Host.open(link, true, select = false); Host.linkMenu = null; Toast.makeText(ctx, t("Arka planda açıldı", "Opened in background"), Toast.LENGTH_SHORT).show() }) { Text(t("Yeni sekmede aç (arka planda)", "Open in new tab (background)")) }
                        TextButton({ copyText(ctx, link); Host.linkMenu = null }) { Text(t("Bağlantıyı kopyala", "Copy link")) }
                        TextButton({ share(ctx, link); Host.linkMenu = null }) { Text(t("Paylaş", "Share")) }
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton({ Host.linkMenu = null }) { Text(t("Kapat", "Close")) } }
            )
        }
    }
}

fun copyText(ctx: Context, s: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    cm.setPrimaryClip(android.content.ClipData.newPlainText("url", s))
    android.widget.Toast.makeText(ctx, t("Kopyalandı", "Copied"), android.widget.Toast.LENGTH_SHORT).show()
}
fun share(ctx: Context, url: String) {
    val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url)
    ctx.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

@Composable
private fun SnapLayer(snap: androidx.compose.runtime.State<ImageBitmap?>) {
    val b = snap.value
    if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
}

/** WebView'in küçültülmüş yazılım anlık görüntüsü (gerçek cam için kaynak). Başarısızsa null: düz cama dönülür. */
private fun pageSnapshot(wv: android.webkit.WebView, bg: Int): android.graphics.Bitmap? = try {
    val sc = 0.3f
    val w = (wv.width * sc).toInt().coerceAtLeast(1); val h = (wv.height * sc).toInt().coerceAtLeast(1)
    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    c.drawColor(bg); c.scale(sc, sc); wv.draw(c)
    bmp
} catch (_: Throwable) { null }

// ---------------------------------------------------------------- Alt cam çubuk

@Composable
private fun BottomBar(tab: Tab, editing: Boolean, setEditing: (Boolean) -> Unit, onMenu: () -> Unit, onTabs: () -> Unit) {
    val compactNow = !Host.barVisible && !editing && tab.url.isNotBlank()
    // 0 adres düzenleme · 1 küçük hap · 2 tam çubuk · 3 gizli (alta yapışık sayfa öğesi var)
    val mode = when { editing -> 0; compactNow && tab.hasFixed -> 3; compactNow -> 1; else -> 2 }
    AnimatedContent(
        targetState = mode,
        transitionSpec = {
            (fadeIn(tween(220, delayMillis = 50)) + scaleIn(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow), 0.86f, TransformOrigin(0.5f, 1f)))
                .togetherWith(fadeOut(tween(110)) + scaleOut(tween(150), 0.9f, TransformOrigin(0.5f, 1f)))
                .using(SizeTransform(clip = false) { _, _ -> spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow) })
        },
        label = "bar"
    ) { m -> BottomBarImpl(tab, m, setEditing, onMenu, onTabs) }
}

@Composable
private fun BottomBarImpl(tab: Tab, mode: Int, setEditing: (Boolean) -> Unit, onMenu: () -> Unit, onTabs: () -> Unit) {
    val fg = glassContent()
    val editing = mode == 0
    val compact = mode == 1
    if (mode == 3) return
    var tv by remember { mutableStateOf(TextFieldValue("")) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(editing) {
        if (editing) {
            tv = TextFieldValue(tab.url, TextRange(0, tab.url.length))
            try { focus.requestFocus() } catch (_: Throwable) {}
        }
    }

    if (editing) {
        Column(Modifier.animateContentSize(iosSpring()).padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var online by remember { mutableStateOf<List<String>>(emptyList()) }
            LaunchedEffect(tv.text) {
                val q = tv.text.trim()
                if (q.isEmpty() || q == tab.url || (q.contains('.') && !q.contains(' ') && q.length > 3) || q.startsWith("http")) { online = emptyList(); return@LaunchedEffect }
                kotlinx.coroutines.delay(90)   // her tuşta değil, kısa bir duraksamada; ama yazma bitmeden
                online = fetchSuggestions(q)
            }
            Suggestions(tv.text, online) { Host.open(it); setEditing(false) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(48.dp).glass(PillShape), contentAlignment = Alignment.CenterStart) {
                    Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Search, null, tint = fg.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        BasicTextField(
                            value = tv, onValueChange = { tv = it }, singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = fg, fontSize = 16.sp),
                            cursorBrush = SolidColor(Accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go, keyboardType = KeyboardType.Uri),
                            keyboardActions = KeyboardActions(onGo = { Host.open(tv.text); setEditing(false) }),
                            modifier = Modifier.weight(1f).focusRequester(focus)
                        )
                        if (tv.text.isNotEmpty()) Icon(Icons.Filled.Close, t("Temizle", "Clear"), tint = fg.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp).clickable { tv = TextFieldValue("") })
                    }
                }
                GlassButton(Icons.Filled.Check, t("Git", "Go")) { Host.open(tv.text); setEditing(false) }
            }
        }
        return
    }

    if (compact) {
        Box(Modifier.fillMaxWidth().padding(bottom = 6.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.height(34.dp).glass(PillShape).clickable { Host.barVisible = true }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                Text(hostOf(tab.url).ifBlank { tab.title }, color = fg, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        return
    }

    Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        GlassButton(Icons.Filled.ArrowBackIosNew, t("Geri", "Back"), enabled = tab.canBack, aspect = 1.15f) { tab.webView?.goBack() }
        var dragX by remember { mutableStateOf(0f) }
        var dragging by remember { mutableStateOf(false) }
        val shift by androidx.compose.animation.core.animateFloatAsState(if (dragging) dragX else 0f,
            if (dragging) androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(dampingRatio = 0.5f, stiffness = 400f), label = "swipe")
        val swipePx = with(androidx.compose.ui.platform.LocalDensity.current) { 70.dp.toPx() }
        Box(Modifier.weight(1f).height(48.dp)
            .pointerInput(Host.tabs.size, Host.cur) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true; dragX = 0f },
                    onDragEnd = {
                        val i = Host.cur
                        val to = if (dragX <= -swipePx) i + 1 else if (dragX >= swipePx) i - 1 else i
                        dragging = false
                        if (to != i && to in Host.tabs.indices) { Host.cur = to; Host.barVisible = true }
                    },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { c, d -> c.consume(); dragX = (dragX + d).coerceIn(-swipePx * 1.6f, swipePx * 1.6f) }
                )
            }
            .graphicsLayer { translationX = shift * 0.45f }
            .glass(PillShape)) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).bubble(onClick = onMenu), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Menu, t("Menü", "Menu"), tint = fg, modifier = Modifier.size(22.dp))
                }
                Row(Modifier.weight(1f).fillMaxHeight().clickable { setEditing(true) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    if (tab.incognito) { Icon(Icons.Filled.VisibilityOff, null, tint = fg.copy(alpha = 0.8f), modifier = Modifier.size(15.dp)); Spacer(Modifier.width(5.dp)) }
                    if (tab.url.isNotBlank() && tab.secure) { Icon(Icons.Filled.Lock, null, tint = fg.copy(alpha = 0.6f), modifier = Modifier.size(13.dp)); Spacer(Modifier.width(5.dp)) }
                    Text(
                        if (tab.url.isBlank()) t("Ara veya adres yaz", "Search or enter address") else hostOf(tab.url).ifBlank { tab.url },
                        color = if (tab.url.isBlank()) fg.copy(alpha = 0.6f) else fg, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Box(Modifier.size(48.dp).clickable {
                    if (tab.loading) tab.webView?.stopLoading() else if (tab.url.isNotBlank()) tab.webView?.reload()
                }, contentAlignment = Alignment.Center) {
                    if (tab.url.isNotBlank()) Icon(if (tab.loading) Icons.Filled.Close else Icons.Filled.Refresh, null, tint = fg, modifier = Modifier.size(22.dp))
                }
            }
            if (tab.loading) Box(Modifier.align(Alignment.BottomStart).padding(horizontal = 24.dp).fillMaxWidth(tab.progress / 100f).height(2.dp).clip(CircleShape).background(Accent))
        }
        Box(Modifier.width(55.dp).height(48.dp).bubble(onClick = onTabs).glass(PillShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).background(Color.Transparent), contentAlignment = Alignment.Center) {
                Text(Host.tabs.size.toString(), color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        GlassButton(Icons.Filled.Add, t("Yeni sekme", "New tab"), aspect = 1.15f) { Host.newTab("", incognito = tab.incognito) }
    }
}

private val sugClient by lazy { okhttp3.OkHttpClient.Builder().callTimeout(4, java.util.concurrent.TimeUnit.SECONDS).build() }

/** Arama motorunun öneri servisinden, yazarken canlı öneriler. Hata olursa boş liste. */
private suspend fun fetchSuggestions(q: String): List<String> = withContext(Dispatchers.IO) {
    try {
        val e = java.net.URLEncoder.encode(q, "UTF-8")
        val url = when (Store.searchEngine) {
            1 -> "https://duckduckgo.com/ac/?type=list&q=$e"
            2 -> "https://api.bing.com/osjson.aspx?query=$e"
            3 -> "https://search.brave.com/api/suggest?q=$e"
            else -> "https://suggestqueries.google.com/complete/search?client=firefox&q=$e"
        }
        sugClient.newCall(okhttp3.Request.Builder().url(url).build()).execute().use { r ->
            val arr = org.json.JSONArray(r.body?.string() ?: "[]").getJSONArray(1)
            (0 until minOf(arr.length(), 7)).map { arr.getString(it) }.filter { !it.equals(q, true) }
        }
    } catch (_: Throwable) { emptyList() }
}

@Composable
private fun Suggestions(q: String, online: List<String>, onPick: (String) -> Unit) {
    val fg = glassContent()
    val query = q.trim()
    val items = remember(query, Store.bookmarks.size, Store.history.size) {
        val src = Store.bookmarks.map { it.title to it.url } + Store.history.take(300).map { it.title to it.url }
        if (query.isEmpty()) Store.bookmarks.take(5).map { it.title to it.url }
        else src.filter { it.first.contains(query, true) || it.second.contains(query, true) }.distinctBy { it.second }.take(3)
    }
    if (query.isEmpty() && items.isEmpty()) return
    Column(Modifier.fillMaxWidth().glass(CardShape).padding(vertical = 6.dp)) {
        if (query.isNotEmpty()) SuggestRow(Icons.Filled.Search, query, null, fg) { onPick(query) }
        online.forEach { sg -> SuggestRow(Icons.Filled.Search, sg, null, fg) { onPick(sg) } }
        items.forEach { (ti, u) -> SuggestRow(Icons.Filled.Star, ti, u, fg) { onPick(u) } }
    }
}
@Composable
private fun SuggestRow(icon: ImageVector, title: String, sub: String?, fg: Color, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = fg.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = fg, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub != null) Text(sub, color = fg.copy(alpha = 0.55f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun EngineBanner() {
    val ctx = LocalContext.current
    val fg = glassContent()
    val ver = Engine.info?.let { " (WebView ${it.major}, Chrome ${Engine.latestMajor})" } ?: ""
    Row(Modifier.padding(horizontal = 14.dp).fillMaxWidth().glass(CardShape).clickable { Engine.openStore(ctx) }.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(t("Tarayıcı motoru (WebView) geride$ver. Play Store'da güncelleme varsa dokun.", "The browser engine (WebView) is behind$ver. Tap to check Play Store for an update."), color = fg, fontSize = 13.sp, modifier = Modifier.weight(1f))
        GlassButton(Icons.Filled.Close, t("Gizle", "Dismiss"), 36.dp) { Engine.dismiss(ctx) }
    }
}

@Composable
private fun FindBar(tab: Tab, q: String, setQ: (String) -> Unit, onClose: () -> Unit) {
    val fg = glassContent()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { try { focus.requestFocus() } catch (_: Throwable) {} }
    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(44.dp).glass(PillShape), contentAlignment = Alignment.CenterStart) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = q, onValueChange = { setQ(it); if (it.isEmpty()) tab.webView?.clearMatches() else tab.webView?.findAllAsync(it) }, singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = fg, fontSize = 16.sp), cursorBrush = SolidColor(Accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { tab.webView?.findNext(true) }),
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    decorationBox = { inner ->
                        if (q.isEmpty()) Text(t("Sayfada bul", "Find in page"), color = fg.copy(alpha = 0.5f), fontSize = 16.sp)
                        inner()
                    }
                )
                if (q.isNotEmpty()) Text(if (tab.findCount == 0) "0/0" else "${tab.findIdx + 1}/${tab.findCount}", color = fg.copy(alpha = 0.7f), fontSize = 13.sp)
            }
        }
        GlassButton(Icons.Filled.KeyboardArrowUp, t("Önceki", "Previous"), 44.dp) { tab.webView?.findNext(false) }
        GlassButton(Icons.Filled.KeyboardArrowDown, t("Sonraki", "Next"), 44.dp) { tab.webView?.findNext(true) }
        GlassButton(Icons.Filled.Close, t("Kapat", "Close"), 44.dp, onClick = onClose)
    }
}

@Composable
private fun MenuCard(tab: Tab, onClose: () -> Unit, onPanel: (String) -> Unit, onFind: () -> Unit) {
    val ctx = LocalContext.current
    val fg = glassContent()
    val marked = Store.bookmarks.any { it.url == tab.url }
    val hasPage = tab.url.isNotBlank()
    @Composable fun item(icon: ImageVector, label: String, enabled: Boolean = true, trailing: (@Composable () -> Unit)? = null, keepOpen: Boolean = false, action: () -> Unit) {
        Row(Modifier.fillMaxWidth().clickable(enabled = enabled) { if (!keepOpen) onClose(); action() }.padding(horizontal = 18.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = fg.copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Text(label, color = fg.copy(alpha = if (enabled) 1f else 0.35f), fontSize = 16.sp, modifier = Modifier.weight(1f))
            trailing?.invoke()
        }
    }
    Column(Modifier.padding(start = 14.dp, bottom = 6.dp).width(290.dp).glass(CardShape).padding(vertical = 8.dp)) {
        // Chrome'daki gibi üstte hızlı eylem satırı: ileri · yer imi · paylaş · yenile
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            GlassButton(Icons.Filled.ArrowForwardIos, t("İleri", "Forward"), 44.dp, enabled = tab.canForward) { onClose(); tab.webView?.goForward() }
            GlassButton(if (marked) Icons.Filled.Star else Icons.Filled.StarBorder, t("Yer imi", "Bookmark"), 44.dp, enabled = hasPage) { onClose(); Store.toggleBookmark(tab.title, tab.url) }
            GlassButton(Icons.Filled.Share, t("Paylaş", "Share"), 44.dp, enabled = hasPage) { onClose(); share(ctx, tab.url) }
            GlassButton(Icons.Filled.Refresh, t("Yenile", "Refresh"), 44.dp, enabled = hasPage) { onClose(); tab.webView?.reload() }
        }
        item(Icons.Filled.Add, t("Yeni sekme", "New tab")) { Host.newTab("") }
        item(Icons.Filled.VisibilityOff, t("Yeni gizli sekme", "New incognito tab")) { Host.newTab("", incognito = true) }
        item(Icons.Filled.Bookmark, t("Yer imleri", "Bookmarks")) { onPanel("bookmarks") }
        item(Icons.Filled.History, t("Geçmiş", "History")) { onPanel("history") }
        item(Icons.Filled.Download, t("İndirilenler", "Downloads")) { onPanel("downloads") }
        item(Icons.Filled.Search, t("Sayfada bul", "Find in page"), enabled = hasPage) { onFind() }
        item(Icons.Filled.DesktopWindows, t("Masaüstü sitesi", "Desktop site"), enabled = hasPage, keepOpen = true,
            trailing = { GlassSwitch(tab.desktop) { tab.desktop = it; applyDesktop(tab); onClose() } }) { tab.desktop = !tab.desktop; applyDesktop(tab); onClose() }
        item(Icons.Filled.Settings, t("Ayarlar", "Settings")) { onPanel("settings") }
    }
}

// ---------------------------------------------------------------- Başlangıç sayfası

@Composable
private fun BoxScope.StartPageContent(incognito: Boolean, onSearch: () -> Unit) {
    val fg = Color.White
    var q by remember { mutableStateOf(TextFieldValue("")) }
    var online by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(q.text) {
        val s = q.text.trim()
        if (s.isEmpty() || (s.contains('.') && !s.contains(' ') && s.length > 3) || s.startsWith("http")) { online = emptyList(); return@LaunchedEffect }
        kotlinx.coroutines.delay(90)
        online = fetchSuggestions(s)
    }
    val go = { s: String -> if (s.isNotBlank()) { Host.open(s); q = TextFieldValue("") } }
    Column(Modifier.align(Alignment.Center).imePadding().verticalScroll(rememberScrollState()).fillMaxWidth().animateContentSize(iosSpring()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (incognito) {
            Icon(Icons.Filled.VisibilityOff, null, tint = fg.copy(alpha = 0.9f), modifier = Modifier.size(54.dp))
            Spacer(Modifier.height(12.dp))
            Text(t("Gizli sekme", "Incognito tab"), color = fg, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(
                t("Bu sekmelerde gezdiğin sayfalar geçmişe kaydedilmez. Tüm gizli sekmeleri kapatınca çerezler ve site verileri silinir. İndirdiğin dosyalar ve yer imleri kalır.",
                  "Pages you visit in these tabs are not saved to history. Cookies and site data are deleted when you close all incognito tabs. Downloads and bookmarks are kept."),
                color = fg.copy(alpha = 0.7f), fontSize = 13.sp, textAlign = TextAlign.Center)
            if (!Host.incognitoIsolated) {
                Spacer(Modifier.height(8.dp))
                Text(t("Bu cihazda çerezler normal sekmelerle ortak kullanılıyor.", "On this device cookies are shared with normal tabs."),
                    color = Color(0xFFFFB74D), fontSize = 12.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(22.dp))
        } else {
            Text("TuffBrowser", color = fg, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(22.dp))
        }
        // Büyük arama hapı: + · metin · mikrofon · Lens
        Row(Modifier.fillMaxWidth().height(56.dp).glass(PillShape), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clickable { Host.newTab("", incognito = incognito) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Add, t("Yeni sekme", "New tab"), tint = fg, modifier = Modifier.size(24.dp))
            }
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                if (q.text.isEmpty()) Text(t("Google'da ara veya adres yaz", "Search Google or type URL"), color = fg.copy(alpha = 0.85f), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                androidx.compose.foundation.text.BasicTextField(
                    value = q, onValueChange = { q = it }, singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = fg, fontSize = 16.sp),
                    cursorBrush = SolidColor(Accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go, keyboardType = KeyboardType.Uri),
                    keyboardActions = KeyboardActions(onGo = { go(q.text) }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (q.text.isNotEmpty()) Box(Modifier.size(44.dp).clickable { q = TextFieldValue("") }, contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Close, t("Temizle", "Clear"), tint = fg.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
            } else Box(Modifier.size(52.dp).clickable { Host.voiceSearch?.invoke() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Mic, t("Sesli arama", "Voice search"), tint = fg, modifier = Modifier.size(23.dp))
            }
            Box(Modifier.size(52.dp).clickable { Host.lensSearch?.invoke() ?: Host.open("https://lens.google.com/") }, contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.CameraAlt, "Lens", tint = fg, modifier = Modifier.size(23.dp))
            }
        }
        if (q.text.isNotBlank()) { Spacer(Modifier.height(10.dp)); Suggestions(q.text, online) { go(it) } }
        if (q.text.isBlank()) {
        Spacer(Modifier.height(12.dp))
        // AI Modu · Gizli sekme
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.weight(1f).height(48.dp).glass(PillShape).clickable { Host.open("https://www.google.com/search?udm=50") }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Icon(Icons.Filled.AutoAwesome, null, tint = fg, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                Text(t("AI Modu", "AI Mode"), color = fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            if (incognito) {
                Row(Modifier.weight(1f).height(48.dp).glass(PillShape).clickable { Host.newTab("") }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.Filled.Add, null, tint = fg, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Text(t("Normal sekme", "Normal tab"), color = fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            } else {
                Row(Modifier.weight(1f).height(48.dp).glass(PillShape).clickable { Host.newTab("", incognito = true) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.Filled.VisibilityOff, null, tint = fg, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Text(t("Gizli sekme", "Incognito"), color = fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        if (!incognito) {
            Spacer(Modifier.height(26.dp))
            val tiles = Store.bookmarks.take(8)
            tiles.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { b ->
                        Column(Modifier.width(72.dp).clickable { Host.open(b.url) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.width(68.dp).height(46.dp).glass(PillShape), contentAlignment = Alignment.Center) {
                                Text((b.title.firstOrNull() ?: '•').uppercaseChar().toString(), color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(b.title, color = fg, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.width(72.dp)) }
                }
            }
            val top = remember(Store.history.size) { topSites(10) }
            if (top.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(t("En çok ziyaret edilenler", "Most visited"), color = fg.copy(alpha = 0.75f), fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.align(Alignment.Start).padding(start = 6.dp, bottom = 10.dp))
                top.chunked(5).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        row.forEach { s -> TopSiteTile(s) }
                        repeat(5 - row.size) { Spacer(Modifier.width(58.dp)) }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        }
    }
}

@Composable
private fun StartPage(incognito: Boolean, onSearch: () -> Unit) {
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    Box(Modifier.fillMaxSize()) {
        Wallpaper(land)
        // Başlangıç sayfasındaki cam yüzeyler duvar kâğıdını örneklesin diye ayrı bir yakalama katmanı
        val inner = rememberLayerBackdrop { drawContent() }
        Box(Modifier.fillMaxSize().layerBackdrop(inner)) {
            Wallpaper(land)
        }
        CompositionLocalProvider(LocalBackdrop provides inner, LocalIsDark provides true) {
            Box(Modifier.fillMaxSize()) {
                if (incognito) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)))
                StartPageContent(incognito, onSearch)
            }
        }
    }
}

@Composable
private fun TopSiteTile(s: TopSite) {
    val ctx = LocalContext.current
    val bmp by produceState<android.graphics.Bitmap?>(null, s.host) { value = Favicons.get(ctx, s.host) }
    Column(Modifier.width(58.dp).clickable { Host.open(s.url) }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(52.dp).glass(RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
            val b = bmp
            if (b != null) Image(b.asImageBitmap(), s.host, Modifier.size(30.dp).clip(RoundedCornerShape(6.dp)))
            else Text((s.host.firstOrNull() ?: '•').uppercaseChar().toString(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(5.dp))
        Text(s.host.substringBefore('.').ifBlank { s.host }.replaceFirstChar { it.uppercaseChar() }, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---------------------------------------------------------------- Tam ekran paneller

@Composable
private fun Panel(title: String, onClose: () -> Unit, wide: Boolean, header: Boolean = true, content: @Composable () -> Unit) {
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val inner = rememberLayerBackdrop { drawContent() }
    CompositionLocalProvider(LocalIsDark provides true) {
        Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}) {
            // Cam yüzeylerin örnekleyeceği katman: duvar kâğıdı + karartma
            Box(Modifier.fillMaxSize().layerBackdrop(inner)) {
                Wallpaper(land)
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
            }
            CompositionLocalProvider(LocalBackdrop provides inner) {
                Column(Modifier.fillMaxSize().statusBarsPadding().windowInsetsPadding(WindowInsets.navigationBars)) {
                    if (header) Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        GlassButton(Icons.Filled.Close, t("Kapat", "Close"), 44.dp, onClick = onClose)
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) { content() }
                }
            }
        }
    }
}

@Composable
private fun BookmarksPanel(onOpen: (String) -> Unit, onSync: () -> Unit) {
    val fg = Color.White
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.height(40.dp).bubble(onClick = onSync).glass(PillShape).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Text(t("Google ile eşitle", "Sync with Google"), color = fg, fontSize = 14.sp)
            }
            Spacer(Modifier.width(10.dp))
            Text(Sync.status.value, color = fg.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.weight(1f))
        }
        if (Store.bookmarks.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(t("Henüz yer imi yok", "No bookmarks yet"), color = fg.copy(alpha = 0.7f)) }
        } else LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Store.bookmarks.toList(), key = { it.id }) { b ->
                Row(Modifier.fillMaxWidth().glass(CardShape).clickable { onOpen(b.url) }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(b.title, color = fg, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(b.url, color = fg.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Filled.Delete, t("Sil", "Delete"), tint = fg.copy(alpha = 0.8f), modifier = Modifier.size(22.dp).clickable { Store.removeBookmark(b.id) })
                }
            }
        }
    }
}

@Composable
private fun HistoryPanel(onOpen: (String) -> Unit) {
    val fg = Color.White
    val df = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
            Box(Modifier.height(40.dp).glass(PillShape).clickable { Store.clearHistory() }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Text(t("Geçmişi temizle", "Clear history"), color = fg, fontSize = 14.sp)
            }
        }
        if (Store.history.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(t("Geçmiş boş", "History is empty"), color = fg.copy(alpha = 0.7f)) }
        } else LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Store.history.take(500).toList()) { h ->
                Row(Modifier.fillMaxWidth().glass(CardShape).clickable { onOpen(h.url) }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(h.title, color = fg, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(hostOf(h.url) + " · " + df.format(Date(h.ts)), color = fg.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Filled.Close, t("Sil", "Remove"), tint = fg.copy(alpha = 0.8f), modifier = Modifier.size(20.dp).clickable { Store.removeHistory(h) })
                }
            }
        }
    }
}

private class Dl(val id: Long, val title: String, val status: Int, val total: Long, val done: Long, val mime: String?, val src: String, val ts: Long, val task: DlTask? = null)
private sealed class DlRow { class Head(val label: String) : DlRow(); class Item(val d: Dl) : DlRow() }

private fun dlKind(d: Dl): String {
    val m = d.mime ?: (try { java.net.URLConnection.guessContentTypeFromName(d.title) } catch (_: Throwable) { null }) ?: ""
    return when {
        m.startsWith("audio") -> "audio"
        m.startsWith("video") -> "video"
        m.startsWith("image") -> "image"
        m.startsWith("text") || m.contains("pdf") || m.contains("document") || m.contains("msword") || m.contains("sheet") || m.contains("presentation") -> "doc"
        else -> "other"
    }
}
private fun dayLabel(ts: Long): String {
    val now = System.currentTimeMillis()
    if (now - ts < 10 * 60 * 1000) return t("Az önce", "Just now")
    val cal = java.util.Calendar.getInstance()
    fun dayOf(x: Long): Long { cal.timeInMillis = x; cal.set(java.util.Calendar.HOUR_OF_DAY, 0); cal.set(java.util.Calendar.MINUTE, 0); cal.set(java.util.Calendar.SECOND, 0); cal.set(java.util.Calendar.MILLISECOND, 0); return cal.timeInMillis }
    val diff = (dayOf(now) - dayOf(ts)) / (24L * 3600 * 1000)
    val date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(ts))
    return when (diff) { 0L -> t("Bugün", "Today"); 1L -> t("Dün - ", "Yesterday - ") + date; else -> date }
}

@Composable
private fun DlThumb(uri: android.net.Uri?, modifier: Modifier) {
    val ctx = LocalContext.current
    val bmp = produceState<Bitmap?>(null, uri) {
        value = if (uri == null) null else withContext(Dispatchers.IO) {
            try {
                val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, o) }
                var sample = 1
                while (o.outWidth / sample > 1000) sample *= 2
                val o2 = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, o2) }
            } catch (_: Throwable) { null }
        }
    }.value
    Box(modifier.background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
        if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(Icons.Filled.Image, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(36.dp))
    }
}

@Composable
private fun DownloadsPanel(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val fg = Color.White
    var filter by remember { mutableStateOf("all") }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var openMenu by remember { mutableStateOf<Long?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(searching) { if (searching) { try { focus.requestFocus() } catch (_: Throwable) {} } }
    val list = Downloader.items.map { x ->
        Dl(x.id, x.name, when (x.status) { DlStatus.DONE -> 8; DlStatus.PAUSED -> 4; DlStatus.FAILED, DlStatus.CANCELED -> 16; else -> 2 },
            x.total, x.done, x.mime, if (x.incognito) t("Gizli", "Incognito") else hostOf(x.url), x.ts, x)
    }.sortedByDescending { it.ts }
    val used = list.filter { it.status == android.app.DownloadManager.STATUS_SUCCESSFUL }.sumOf { it.total.coerceAtLeast(0) }
    val total = remember { try { val st = android.os.StatFs(android.os.Environment.getExternalStorageDirectory().path); st.blockCountLong * st.blockSizeLong } catch (_: Throwable) { 0L } }
    val shown = list.filter { d ->
        (filter == "all" || dlKind(d) == filter) && (query.isBlank() || d.title.contains(query, true))
    }
    val rows = remember(shown) {
        val out = mutableListOf<DlRow>(); var last = ""
        for (d in shown) { val l = dayLabel(d.ts); if (l != last) { out += DlRow.Head(l); last = l }; out += DlRow.Item(d) }
        out
    }

    Column(Modifier.fillMaxSize()) {
        // Başlık satırı: Chrome gibi sol başlık, sağda ayarlar · ara · kapat (hepsi cam)
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(t("İndirilenler", "Downloads"), color = fg, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            GlassButton(Icons.Filled.Settings, t("Ayarlar", "Settings"), 44.dp) {
                try { ctx.startActivity(Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) {}
            }
            GlassButton(Icons.Filled.Search, t("Ara", "Search"), 44.dp) { searching = !searching; if (!searching) query = "" }
            GlassButton(Icons.Filled.Close, t("Kapat", "Close"), 44.dp, onClick = onClose)
        }
        if (searching) {
            Box(Modifier.padding(horizontal = 14.dp, vertical = 4.dp).fillMaxWidth().height(44.dp).glass(PillShape), contentAlignment = Alignment.CenterStart) {
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Search, null, tint = fg.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(value = query, onValueChange = { query = it }, singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = fg, fontSize = 16.sp), cursorBrush = SolidColor(Accent),
                        modifier = Modifier.weight(1f).focusRequester(focus))
                }
            }
        } else if (total > 0) {
            Text(t("${fmtSize(used)} kullanılıyor (toplam ${fmtSize(total)})", "Using ${fmtSize(used)} of ${fmtSize(total)}"), color = fg.copy(alpha = 0.7f), fontSize = 14.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("all" to t("Tümü", "All"), "audio" to t("Ses", "Audio"), "video" to t("Video", "Video"), "image" to t("Resimler", "Images"),
                "doc" to t("Belgeler", "Documents"), "other" to t("Diğer", "Other")).forEach { (k, l) ->
                GlassChip(l, filter == k) { filter = k }
            }
        }
        if (rows.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(t("İndirme yok", "No downloads"), color = fg.copy(alpha = 0.7f)) }
        } else LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(rows, key = { r -> when (r) { is DlRow.Head -> "h" + r.label; is DlRow.Item -> "i" + r.d.id } }) { r ->
              Box(Modifier.animateItem()) {
                when (r) {
                    is DlRow.Head -> Text(r.label, color = fg, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp, start = 4.dp))
                    is DlRow.Item -> DlItem(r.d, openMenu == r.d.id, { openMenu = if (openMenu == r.d.id) null else r.d.id })
                }
              }
            }
        }
    }
}

@Composable
private fun DlItem(d: Dl, menuOpen: Boolean, toggleMenu: () -> Unit) {
    val ctx = LocalContext.current
    val fg = Color.White
    val tk = d.task ?: return
    val st = tk.status
    val ok = st == DlStatus.DONE
    val kind = dlKind(d)
    val uri = remember(tk.uri) { tk.uri?.let { android.net.Uri.parse(it) } }
    fun open() { Downloader.open(ctx, tk) }
    val prog = if (tk.total > 0) "${fmtSize(tk.done)} / ${fmtSize(tk.total)} (${(tk.done * 100 / tk.total)}%)" else fmtSize(tk.done)
    val eta = if (st == DlStatus.RUNNING && tk.speed > 0 && tk.total > tk.done) {
        val s = (tk.total - tk.done) / tk.speed
        " • " + (if (s >= 3600) "${s / 3600} sa ${(s % 3600) / 60} dk" else if (s >= 60) "${s / 60} dk ${s % 60} sn" else "$s sn")
    } else ""
    val sub = when (st) {
        DlStatus.DONE -> fmtSize(if (tk.total > 0) tk.total else tk.done) + (if (d.src.isNotBlank()) " • ${d.src}" else "")
        DlStatus.FAILED -> t("Başarısız", "Failed") + (if (tk.error.isNotBlank()) ": ${tk.error}" else "") + " • " + prog
        DlStatus.PAUSED -> t("Duraklatıldı", "Paused") + " • " + prog
        DlStatus.QUEUED -> t("Sırada…", "Queued…")
        else -> prog + (if (tk.speed > 0) " • ${fmtSize(tk.speed)}/s" else "") + eta
    }
    val showBar = (st == DlStatus.RUNNING || st == DlStatus.PAUSED || st == DlStatus.FAILED) && tk.total > 0
    Column(Modifier.fillMaxWidth().glass(CardShape)) {
        if (kind == "image" && ok) {
            DlThumb(uri, Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).clickable { open() })
        }
        Row(Modifier.fillMaxWidth().clickable(enabled = ok) { open() }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!(kind == "image" && ok)) {
                Box(Modifier.width(62.dp).height(46.dp).glass(PillShape), contentAlignment = Alignment.Center) {
                    Icon(when (kind) { "audio" -> Icons.Filled.MusicNote; "video" -> Icons.Filled.Movie; "image" -> Icons.Filled.Image; "doc" -> Icons.Filled.Description; else -> Icons.Filled.InsertDriveFile },
                        null, tint = fg, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (tk.incognito) { Icon(Icons.Filled.VisibilityOff, null, tint = fg.copy(alpha = 0.7f), modifier = Modifier.size(14.dp)); Spacer(Modifier.width(5.dp)) }
                    Text(d.title, color = fg, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(sub, color = fg.copy(alpha = 0.65f), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (showBar) {
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))) {
                        Box(Modifier.fillMaxWidth((tk.done.toFloat() / tk.total).coerceIn(0f, 1f)).height(4.dp).background(if (st == DlStatus.RUNNING) Accent else fg.copy(alpha = 0.5f)))
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            if (st == DlStatus.RUNNING && tk.resumable) GlassButton(Icons.Filled.Pause, t("Duraklat", "Pause"), 40.dp) { Downloader.pause(tk) }
            else if ((st == DlStatus.PAUSED || st == DlStatus.FAILED) && tk.kind == 0) GlassButton(Icons.Filled.PlayArrow, t("Devam et", "Resume"), 40.dp) { Downloader.resume(tk) }
            else GlassButton(Icons.Filled.MoreVert, t("Seçenekler", "Options"), 40.dp, onClick = toggleMenu)
        }
        AnimatedVisibility(
            visible = st == DlStatus.RUNNING || st == DlStatus.PAUSED || st == DlStatus.QUEUED || st == DlStatus.FAILED || menuOpen,
            enter = androidx.compose.animation.expandVertically(iosSpring()) + fadeIn(tween(200)),
            exit = androidx.compose.animation.shrinkVertically(tween(220, easing = IosEase)) + fadeOut(tween(140))
        ) {
            Row(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (ok) GlassPill(t("Aç", "Open"), height = 38.dp) { open() }
                if (ok && uri != null) GlassPill(t("Paylaş", "Share"), height = 38.dp) { Downloader.share(ctx, tk) }
                GlassPill(if (ok) t("Listeden sil", "Remove") else t("İptal", "Cancel"), height = 38.dp) { Downloader.cancel(tk) }
            }
        }
    }
}

@Composable
private fun DownloadPrompt(p: DlPrompt, onDone: () -> Unit) {
    var name by remember { mutableStateOf(p.name) }
    var edited by remember { mutableStateOf(false) }
    var probe by remember { mutableStateOf<Probe?>(null) }
    var probing by remember { mutableStateOf(p.req.kind == 0) }
    LaunchedEffect(p) {
        if (p.req.kind == 0) {
            val r = withContext(Dispatchers.IO) { Downloader.probe(p.req) }
            probe = r; probing = false
            if (r?.name != null && !edited) name = r.name
        }
    }
    val info = when {
        probing -> t("Dosya bilgisi alınıyor…", "Getting file info…")
        probe == null -> if (p.req.kind == 0) t("Boyut bilinmiyor", "Size unknown") else t("Sayfadaki dosya", "File from the page")
        probe!!.total > 0 -> Downloader.humanSize(probe!!.total) + " • " + (if (probe!!.resumable) t("hızlı (çoklu bağlantı) ve devam ettirilebilir", "fast (multi-connection) and resumable") else t("tek bağlantı", "single connection"))
        else -> t("Boyut bilinmiyor", "Size unknown")
    }
    IosDialog(
        onDismissRequest = onDone,
        title = { Text(t("İndir", "Download")) },
        text = {
            Column {
                androidx.compose.material3.OutlinedTextField(value = name, onValueChange = { name = it; edited = true }, singleLine = true,
                    label = { Text(t("Dosya adı", "File name")) })
                Spacer(Modifier.height(10.dp))
                Text(info, fontSize = 13.sp)
                if (p.req.kind == 0) Text(hostOf(p.req.url), fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                if (p.req.incognito) Text(t("Gizli sekme: indirme listede kaydedilmez.", "Incognito: this download is not saved in the list."), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
        },
        confirmButton = { TextButton({ Downloader.begin(p.req, Downloader.sanitize(name), p.wv, probe); onDone() }) { Text(t("İndir", "Download")) } },
        dismissButton = { TextButton(onDone) { Text(t("İptal", "Cancel")) } }
    )
}

private fun fmtSize(b: Long): String = when {
    b >= 1L shl 30 -> String.format("%.2f GB", b / (1L shl 30).toDouble())
    b >= 1L shl 20 -> String.format("%.1f MB", b / (1L shl 20).toDouble())
    b >= 1L shl 10 -> String.format("%.0f KB", b / 1024.0)
    else -> "$b B"
}

@Composable
private fun TabsPanel(onClose: () -> Unit) {
    val fg = Color.White
    var incog by remember { mutableStateOf(Host.current?.incognito == true) }
    val ghosts = remember { mutableStateListOf<Ghost>() }
    var swipe by remember { mutableStateOf(0f) }
    Box(Modifier.fillMaxSize().pointerInput(Unit) {
        detectHorizontalDragGestures(
            onDragStart = { swipe = 0f },
            onDragEnd = { if (swipe < -120f) incog = true else if (swipe > 120f) incog = false },
            onHorizontalDrag = { _, d -> swipe += d }
        )
    }) {
        Row(Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassChip(t("Sekmeler", "Tabs") + " ${Host.tabs.count { !it.incognito }}", !incog) { incog = false }
            GlassChip(t("Gizli", "Incognito") + " ${Host.tabs.count { it.incognito }}", incog) { incog = true }
        }
        if (Host.tabs.none { it.incognito == incog }) {
            // Boş görünüm: buradan tek dokunuşla yeni (gizli) sekme açılır
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(if (incog) Icons.Filled.VisibilityOff else Icons.Filled.Add, null, tint = fg.copy(alpha = 0.7f), modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(10.dp))
                Text(if (incog) t("Açık gizli sekme yok", "No incognito tabs open") else t("Açık sekme yok", "No tabs open"), color = fg.copy(alpha = 0.75f), fontSize = 15.sp)
                Spacer(Modifier.height(16.dp))
                GlassPill(if (incog) t("Yeni gizli sekme", "New incognito tab") else t("Yeni sekme", "New tab"), height = 50.dp) { Host.newTab("", incognito = incog); onClose() }
            }
        }
        LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 52.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(Host.tabs.filter { it.incognito == incog }, key = { it.id }) { tb ->
                TabCard(tb, Host.current === tb, onOpen = { Host.select(tb); onClose() },
                    onShatter = { bmp, pos, d -> ghosts.add(Ghost(bmp, pos, d)) }, modifier = Modifier.animateItem())
            }
        }
        // Kırılan cam parçaları: dokunmaları engellemez (işaretçi girdisi yok)
        var ovPos by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.fillMaxSize().onGloballyPositioned { ovPos = it.positionInRoot() }) {
            ghosts.toList().forEach { g -> key(g.id) { ShatterGhost(g, ovPos) { ghosts.remove(g) } } }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.height(48.dp).glass(PillShape).clickable { Host.newTab("", incognito = incog); onClose() }.padding(horizontal = 22.dp), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Add, null, tint = fg, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(6.dp))
                    Text(if (incog) t("Yeni gizli sekme", "New incognito") else t("Yeni sekme", "New tab"), color = fg, fontSize = 15.sp)
                }
            }
            Box(Modifier.height(48.dp).bubble(onClick = onClose).glass(PillShape).padding(horizontal = 26.dp), contentAlignment = Alignment.Center) {
                Text(t("Bitti", "Done"), color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}


/** Sekme kartı: sağa/sola kaydırınca (ya da X'e basınca) cam gibi kırılarak kapanır. */
@Composable
private fun TabCard(tb: Tab, selected: Boolean, onOpen: () -> Unit, onShatter: (ImageBitmap, Offset, Float) -> Unit, modifier: Modifier = Modifier) {
    val fg = Color.White
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    val offX = remember { Animatable(0f) }
    var dissolving by remember { mutableStateOf(false) }
    var widthPx by remember { mutableStateOf(1f) }
    var basePos by remember { mutableStateOf(Offset.Zero) }

    fun dissolve(d: Float) {
        if (dissolving) return
        dissolving = true
        scope.launch {
            val bmp = try { layer.toImageBitmap() } catch (_: Throwable) { null }
            // Sekme listeden hemen çıkar (diğer kartlar anında yer değiştirip dokunulabilir kalır); kırılma ayrı katmanda oynar
            if (bmp != null) onShatter(bmp, basePos + Offset(offX.value, 0f), d)
            Host.closeTab(tb)
        }
    }

    Box(
        modifier
            .onSizeChanged { widthPx = it.width.toFloat() }
            .onGloballyPositioned { basePos = it.positionInRoot() }
            .graphicsLayer { translationX = offX.value; rotationZ = offX.value / 45f }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (!dissolving) {
                            if (kotlin.math.abs(offX.value) > widthPx * 0.3f) dissolve(if (offX.value > 0f) 1f else -1f)
                            else scope.launch { offX.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)) }
                        }
                    },
                    onDragCancel = { if (!dissolving) scope.launch { offX.animateTo(0f, spring()) } },
                    onHorizontalDrag = { change, amount -> if (!dissolving) { change.consume(); scope.launch { offX.snapTo(offX.value + amount) } } }
                )
            }
    ) {
        val chromeAlpha = if (dissolving) 0f else 1f - (kotlin.math.abs(offX.value) / (widthPx * 1.6f)).coerceIn(0f, 0.5f)
        Column(Modifier.graphicsLayer { alpha = chromeAlpha }.glass(CardShape).clickable { if (!dissolving) onOpen() }.padding(8.dp)) {
            Box(Modifier.drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            }) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tb.title.ifBlank { hostOf(tb.url).ifBlank { t("Yeni sekme", "New tab") } }, color = fg, fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Icon(Icons.Filled.Close, t("Kapat", "Close"), tint = fg, modifier = Modifier.size(20.dp).clickable { dissolve(1f) })
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().aspectRatio(0.78f).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
                        val b = tb.thumb
                        if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
                        else Text(hostOf(tb.url).ifBlank { "TuffBrowser" }, color = fg.copy(alpha = 0.7f), fontSize = 14.sp)
                    }
                }
            }
        }
    }
}


private class Ghost(val img: ImageBitmap, val pos: Offset, val dir: Float) { val id = System.nanoTime() }

/** Cam kırılması: çatlak çizgileri çakar, sonra üçgen parçalar düşerek dönüp solar. Bağımsız katman; dokunmayı engellemez. */
@Composable
private fun ShatterGhost(g: Ghost, ovPos: Offset, onDone: () -> Unit) {
    val prog = remember { Animatable(0f) }
    val rnd = remember { FloatArray(6144) { kotlin.random.Random.nextFloat() } }
    LaunchedEffect(Unit) { prog.animateTo(1f, tween(950, easing = LinearEasing)); onDone() }
    val img = g.img; val dir = g.dir
    Canvas(Modifier.fillMaxSize()) {
        val p = prog.value
        val pad = 8.dp.toPx()
        val ox = g.pos.x - ovPos.x + pad; val oy = g.pos.y - ovPos.y + pad
        val w = img.width.toFloat(); val h = img.height.toFloat()
            val cols = 5; val rows = 7
            val gx = w / cols; val gy = h / rows
            // Düzensiz köşe noktaları (sabit tohum: her karede aynı)
            fun vx(c: Int, r: Int): Float {
                val k = ((r * (cols + 1) + c) * 2) % (rnd.size - 2)
                val edge = c == 0 || c == cols
                return c * gx + if (edge) 0f else (rnd[k] - 0.5f) * gx * 0.7f
            }
            fun vy(c: Int, r: Int): Float {
                val k = ((r * (cols + 1) + c) * 2 + 1) % (rnd.size - 2)
                val edge = r == 0 || r == rows
                return r * gy + if (edge) 0f else (rnd[k] - 0.5f) * gy * 0.7f
            }
            val impX = w * (if (dir > 0f) 0.65f else 0.35f); val impY = h * 0.42f   // darbe noktası
            val crack = (p / 0.12f).coerceIn(0f, 1f)           // çatlak aşaması
            val fall = ((p - 0.10f) / 0.9f).coerceIn(0f, 1f)   // düşme aşaması
            var idx = 0
            for (r in 0 until rows) for (c in 0 until cols) for (half in 0..1) {
                val x0 = vx(c, r); val y0 = vy(c, r)
                val x1 = vx(c + 1, r); val y1 = vy(c + 1, r)
                val x2 = vx(c + 1, r + 1); val y2 = vy(c + 1, r + 1)
                val x3 = vx(c, r + 1); val y3 = vy(c, r + 1)
                val tri = if (half == 0) floatArrayOf(x0, y0, x1, y1, x2, y2) else floatArrayOf(x0, y0, x2, y2, x3, y3)
                val cx = (tri[0] + tri[2] + tri[4]) / 3f; val cy = (tri[1] + tri[3] + tri[5]) / 3f
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(ox + tri[0], oy + tri[1]); lineTo(ox + tri[2], oy + tri[3]); lineTo(ox + tri[4], oy + tri[5]); close()
                }
                val k = (idx * 4) % (rnd.size - 4); idx++
                val r1 = rnd[k]; val r2 = rnd[k + 1]; val r3 = rnd[k + 2]
                // Darbe noktasına yakın parçalar önce kopar
                val dist = kotlin.math.hypot(cx - impX, cy - impY) / kotlin.math.hypot(w, h)
                val lp = ((fall - dist * 0.35f - r1 * 0.08f) / 0.65f).coerceIn(0f, 1f)
                val gravity = lp * lp * h * (0.9f + r2 * 0.8f)
                val drift = (cx - impX) * 0.35f * lp + (r3 - 0.5f) * w * 0.18f * lp
                val rot = (r3 - 0.5f) * 140f * lp
                withTransform({
                    translate(drift, gravity)
                    rotate(rot, Offset(ox + cx, oy + cy))
                }) {
                    clipPath(path) { drawImage(img, Offset(ox, oy), alpha = 1f - lp * lp) }
                    // Cam kenarı parıltısı
                    drawPath(path, Color.White.copy(alpha = (0.55f * (1f - lp)).coerceIn(0f, 1f)), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx()))
                }
            }
            // Çatlak anı: darbe noktasından yıldız çizgileri + beyaz parlama
            if (p < 0.22f) {
                val a2 = (1f - p / 0.22f).coerceIn(0f, 1f)
                val reach = crack * kotlin.math.hypot(w, h) * 0.7f
                for (i in 0 until 9) {
                    val ang = (i / 9f) * 6.2832f + rnd[i] * 0.5f
                    drawLine(Color.White.copy(alpha = 0.9f * a2), Offset(ox + impX, oy + impY),
                        Offset(ox + impX + kotlin.math.cos(ang) * reach, oy + impY + kotlin.math.sin(ang) * reach), strokeWidth = 1.6.dp.toPx())
                }
                drawCircle(Color.White.copy(alpha = 0.45f * a2), 18.dp.toPx() * (0.4f + crack), Offset(ox + impX, oy + impY))
            }
    }
}

// ---------------------------------------------------------------- Ayarlar

@Composable
private fun SettingsPanel(onSync: () -> Unit) {
    val ctx = LocalContext.current
    val fg = Color.White
    @Composable fun card(content: @Composable () -> Unit) {
        Column(Modifier.fillMaxWidth().glass(CardShape).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
    @Composable fun toggle(label: String, v: Boolean, on: (Boolean) -> Unit) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = fg, fontSize = 15.sp, modifier = Modifier.weight(1f))
            GlassSwitch(v) { on(it); Store.savePrefs() }
        }
    }
    @Composable fun action(label: String, onClick: () -> Unit) { GlassPill(label, Modifier.fillMaxWidth(), onClick = onClick) }
    @Composable fun chips(opts: List<String>, sel: Int, on: (Int) -> Unit) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            opts.forEachIndexed { i, o -> GlassChip(o, i == sel) { on(i); Store.savePrefs() } }
        }
    }
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            card {
                Text(t("Tarayıcı motoru", "Browser engine"), color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                val i = Engine.info
                Text(if (i != null) "Chromium ${i.version}\n${i.pkg}" else t("WebView bilgisi alınamadı", "WebView info unavailable"), color = fg.copy(alpha = 0.8f), fontSize = 13.sp)
                Text(
                    if (Engine.outdated) t("Motor güncel değil. Güncelleyin.", "Engine is out of date. Please update.")
                    else t("Motor, Android sistem WebView'iyle Play Store'dan otomatik güncellenir.", "The engine updates automatically with Android System WebView from Play Store."),
                    color = if (Engine.outdated) Color(0xFFFFB74D) else fg.copy(alpha = 0.7f), fontSize = 13.sp
                )
                action(t("WebView'i Play Store'da aç", "Open WebView in Play Store")) { Engine.openStore(ctx) }
            }
        }
        item {
            card {
                Text(t("Arama motoru", "Search engine"), color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    chips(SEARCH_ENGINES.take(3).map { it.first }, Store.searchEngine.takeIf { it < 3 } ?: -1) { Store.searchEngine = it }
                }
                chips(SEARCH_ENGINES.drop(3).map { it.first }, (Store.searchEngine - 3).takeIf { it >= 0 } ?: -1) { Store.searchEngine = it + 3 }
            }
        }
        item {
            card {
                Text(t("Görünüm", "Appearance"), color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                val tm = ThemeMode.values()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    chips(tm.take(3).map { it.label }, Store.themeMode.ordinal.takeIf { it < 3 } ?: -1) { Store.themeMode = tm[it] }
                }
                chips(tm.drop(3).map { it.label }, (Store.themeMode.ordinal - 3).takeIf { it >= 0 } ?: -1) { Store.themeMode = tm[it + 3] }
                toggle(t("Gerçek cam bulanıklığı (Android 12+)", "Real glass blur (Android 12+)"), Store.lens) { Store.lens = it }
                AnimatedVisibility(
                    visible = Store.lens,
                    enter = androidx.compose.animation.expandVertically(iosSpring()) + fadeIn(tween(200)),
                    exit = androidx.compose.animation.shrinkVertically(tween(220, easing = IosEase)) + fadeOut(tween(140))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(t("Sayfa üstünde cam yöntemi", "Glass method over pages"), color = fg.copy(alpha = 0.7f), fontSize = 13.sp)
                        chips(listOf(t("Canlı", "Live"), t("Anlık görüntü", "Snapshot")), Store.glassMode) { Store.glassMode = it }
                    }
                }
                toggle(t("Çerez/açılır pencereleri çubuğun üstüne taşı", "Lift page popups above the bar"), Store.liftFixed) { Store.liftFixed = it }
                toggle(t("Sayfaları karart (deneysel)", "Dark web pages (experimental)"), Store.forceDark) { Store.forceDark = it; Host.tabs.forEach { tb ->
                    try { if (androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.ALGORITHMIC_DARKENING)) tb.webView?.let { w -> androidx.webkit.WebSettingsCompat.setAlgorithmicDarkeningAllowed(w.settings, it) } } catch (_: Throwable) {}
                } }
                toggle(t("Varsayılan olarak masaüstü sitesi", "Desktop site by default"), Store.desktopDefault) { Store.desktopDefault = it }
            }
        }
        item {
            card {
                Text(t("Gizlilik", "Privacy"), color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(t("Firefox'un sıkı koruma modunun yaptığı şeylere yakın, WebView'in izin verdiği ölçüde.", "Close to Firefox's strict mode, as far as WebView allows."), color = fg.copy(alpha = 0.7f), fontSize = 13.sp)
                toggle(t("Üçüncü taraf çerezlerini engelle", "Block third-party cookies"), Store.blockThirdCookies) { Store.blockThirdCookies = it
                    Host.tabs.forEach { tb -> tb.webView?.let { w -> CookieManager.getInstance().setAcceptThirdPartyCookies(w, !it) } } }
                toggle(t("Reklam ve izleyicileri engelle", "Block ads and trackers"), Store.trackerBlock) { Store.trackerBlock = it }
                toggle(t("Takip parametrelerini temizle (utm, fbclid, gclid…)", "Strip tracking parameters (utm, fbclid, gclid…)"), Store.stripParams) { Store.stripParams = it }
                toggle(t("Global Privacy Control ve Do Not Track gönder", "Send Global Privacy Control and Do Not Track"), Store.gpc) { Store.gpc = it }
                toggle(t("Yalnızca HTTPS (http'yi yükselt)", "HTTPS-only (upgrade http)"), Store.httpsOnly) { Store.httpsOnly = it }
                toggle(t("Referer bilgisini kısalt", "Trim Referer"), Store.trimReferrer) { Store.trimReferrer = it }
                toggle(t("Parmak izi azaltma (canvas, işlemci, pil)", "Fingerprint reduction (canvas, CPU, battery)"), Store.fingerprint) { Store.fingerprint = it }
                toggle(t("WebRTC IP sızıntısını engelle (görüşmeler yavaşlayabilir)", "Prevent WebRTC IP leak (calls may be slower)"), Store.webrtcRelay) { Store.webrtcRelay = it }
                toggle(t("Çıkışta çerez ve geçmişi sil", "Clear cookies and history on exit"), Store.clearOnExit) { Store.clearOnExit = it }
                Text(t("Değişiklikler yeni açılan sayfalarda ve sekmelerde geçerli olur. Bu oturumda engellenen istek: ${Privacy.blockedTotal}", "Changes apply to newly opened pages and tabs. Requests blocked this session: ${Privacy.blockedTotal}"), color = fg.copy(alpha = 0.6f), fontSize = 12.sp)
                Text(t("İndirmeler", "Downloads"), color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                toggle(t("İndirmeden önce dosya adını sor", "Ask for file name before downloading"), Store.askDownload) { Store.askDownload = it }
                Text(t("Hızlı indirme: paralel bağlantı sayısı", "Fast download: parallel connections"), color = fg.copy(alpha = 0.7f), fontSize = 13.sp)
                chips(listOf("1", "4", "8", "16"), listOf(1, 4, 8, 16).indexOf(Store.dlConnections)) { Store.dlConnections = listOf(1, 4, 8, 16)[it] }
                action(t("Çerezleri ve site verilerini şimdi sil", "Clear cookies and site data now")) { Privacy.wipe(false); Toast.makeText(ctx, t("Silindi", "Cleared"), Toast.LENGTH_SHORT).show() }
            }
        }
        item {
            card {
                Text(t("Şifreler ve yer imleri", "Passwords & bookmarks"), color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(t("Şifreler Android'in otomatik doldurma hizmetiyle (ör. Google Şifre Yöneticisi) doldurulur.", "Passwords are filled by Android's autofill service (e.g. Google Password Manager)."), color = fg.copy(alpha = 0.75f), fontSize = 13.sp)
                action(t("Otomatik doldurma hizmetini seç", "Choose autofill service")) {
                    try { ctx.startActivity(Intent("android.settings.REQUEST_SET_AUTOFILL_SERVICE").setData(Uri.parse("package:com.google.android.gms")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    catch (_: Throwable) { try { ctx.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) {} }
                }
                action(t("Google ile yer imlerini eşitle", "Sync bookmarks with Google"), onSync)
                val st = Sync.status.value
                if (st.isNotBlank()) Text(st, color = fg.copy(alpha = 0.75f), fontSize = 12.sp)
                else if (Store.lastSync > 0) Text(t("Son eşitleme: ", "Last sync: ") + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(Store.lastSync)), color = fg.copy(alpha = 0.6f), fontSize = 12.sp)
            }
        }
        item {
            card {
                Text(t("Gizlilik", "Privacy"), color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                action(t("Geçmişi temizle", "Clear history")) { Store.clearHistory() }
                action(t("Çerezleri ve önbelleği temizle", "Clear cookies & cache")) {
                    android.webkit.CookieManager.getInstance().removeAllCookies(null)
                    android.webkit.WebStorage.getInstance().deleteAllData()
                    Host.tabs.forEach { it.webView?.clearCache(true) }
                    android.widget.Toast.makeText(ctx, t("Temizlendi", "Cleared"), android.widget.Toast.LENGTH_SHORT).show()
                }
                action(t("Varsayılan tarayıcı ayarları", "Default browser settings")) {
                    try { ctx.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) {}
                }
            }
        }
        item { Text("TuffBrowser 0.1.33", color = fg.copy(alpha = 0.5f), fontSize = 12.sp, modifier = Modifier.padding(8.dp)) }
    }
}
