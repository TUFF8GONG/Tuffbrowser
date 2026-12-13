package com.tuff.browser

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.matchParentSize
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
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
    val dark = when (Store.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val pageBg = if (dark) Color(0xFF0B0D2A) else Color.White
    val bd = rememberLayerBackdrop { drawRect(pageBg); drawContent() }
    val tab = Host.current
    val webShowing = tab != null && (tab.webView != null || tab.url.isNotBlank())
    // WebView'i iki kez çizmek titreme yapıyor. Bunun yerine sayfanın küçük bir anlık görüntüsü alınıp cam o görüntüyü bulanıklaştırıyor.
    val glassOn = Store.lens && android.os.Build.VERSION.SDK_INT >= 31
    val webLive = webShowing && glassOn && Store.glassMode == 0
    val webSnap = webShowing && glassOn && Store.glassMode == 1
    val act = ctx as? android.app.Activity
    androidx.compose.runtime.SideEffect {
        act?.window?.let { w -> androidx.core.view.WindowCompat.getInsetsController(w, w.decorView).isAppearanceLightStatusBars = !(if (webShowing) dark else true) }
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
    LaunchedEffect(tab?.id, barUp, editing, navDp, Store.liftFixed, tab?.hasFixed) {
        tab?.let {
            val px = when {
                barUp && !editing -> navDp + 67f
                it.hasFixed -> navDp          // küçülen çubuk gizlenir, sayfanın alt öğesi en altta kalır
                else -> navDp + 48f
            }
            updateBarInset(it, px.toInt())
        }
    }
    // Sayfada alta yapışık öğe var mı? (JS her taramada window.__tuffHas yazar)
    LaunchedEffect(tab?.id, Store.liftFixed) {
        while (true) {
            kotlinx.coroutines.delay(700L)
            val t = Host.current ?: continue
            if (!Store.liftFixed) { t.hasFixed = false; continue }
            try { t.webView?.evaluateJavascript("(window.__tuffHas|0)") { r -> t.hasFixed = (r == "1") } } catch (_: Throwable) {}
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
        Box(Modifier.fillMaxSize().background(pageBg)) {
            // 0) Sayfa anlık görüntüsü: WebView'in altında, yalnızca cam için örneklenir
            if (webSnap) Box(Modifier.fillMaxSize().layerBackdrop(snapBd)) { SnapLayer(snap) }
            // 1) İçerik (cam yüzeylerin örnekleyeceği katman)
            Box(Modifier.fillMaxSize().then(if (webShowing && !webLive) Modifier else Modifier.layerBackdrop(bd))) {
                if (tab != null && (tab.webView != null || tab.url.isNotBlank())) {
                    androidx.compose.runtime.key(tab.id) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize().statusBarsPadding(),
                            update = { v -> v.setLayerType(if (Store.glassMode == 0 && Store.lens) android.view.View.LAYER_TYPE_HARDWARE else android.view.View.LAYER_TYPE_NONE, null) },
                            factory = { c ->
                                val wv = tab.webView ?: createWebView(c, tab).also { tab.webView = it }
                                (wv.parent as? ViewGroup)?.removeView(wv)
                                tab.pending?.let { u -> wv.loadUrl(u); tab.pending = null }
                                wv
                            },
                        )
                    }
                } else {
                    StartPage(onSearch = { editing = true })
                }
            }

            // 2) Cam arayüz
            CompositionLocalProvider(LocalBackdrop provides (if (!webShowing || webLive) bd else if (webSnap && snapReady) snapBd else null)) {
                var lastFind by remember { mutableStateOf("") }
                if (find != null) lastFind = find!!
                AnimatedVisibility(
                    visible = find != null && tab != null,
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
                    enter = fadeIn(tween(200)) + slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 2 } + scaleIn(tween(240), 0.94f, TransformOrigin(0.5f, 0f)),
                    exit = fadeOut(tween(130)) + slideOutVertically(tween(160)) { -it / 2 }
                ) { if (tab != null) FindBar(tab, find ?: lastFind, { find = it }, { tab.webView?.clearMatches(); find = null }) }
                // Android gezinme çubuğunun arkası: tam genişlikte cam şerit (Chrome'daki siyah alanın yerine)
                if (navDp > 0f) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(navDp.dp).glass(androidx.compose.foundation.shape.RoundedCornerShape(0.dp)))
                if (menuOpen || Host.linkMenu != null) Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { menuOpen = false })

                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                ) {
                    if (Engine.outdated && tab?.url.isNullOrBlank()) EngineBanner()
                    AnimatedVisibility(
                        visible = menuOpen && tab != null,
                        enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), 0.82f, TransformOrigin(0f, 1f)) + slideInVertically(tween(220)) { it / 8 },
                        exit = fadeOut(tween(120)) + scaleOut(tween(160), 0.9f, TransformOrigin(0f, 1f))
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
                    enter = fadeIn(tween(200)) + scaleIn(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow), 0.92f),
                    exit = fadeOut(tween(140)) + scaleOut(tween(170), 0.95f)
                ) {
                    Panel(when (shown) {
                        "bookmarks" -> t("Yer imleri", "Bookmarks"); "history" -> t("Geçmiş", "History")
                        "downloads" -> t("İndirilenler", "Downloads"); "settings" -> t("Ayarlar", "Settings")
                        else -> t("Sekmeler", "Tabs")
                    }, onClose = { panel = null }, wide = shown == "tabs", header = shown != "downloads") {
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
            AlertDialog(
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
            AlertDialog(
                onDismissRequest = { p.deny(); Host.permAsk = null },
                title = { Text(hostOf(p.origin).ifBlank { p.origin }) },
                text = { Text(t("Bu site ${p.what} erişimi istiyor.", "This site wants to use your ${p.what}.")) },
                confirmButton = { TextButton({ Host.permAsk = null; p.allow() }) { Text(t("İzin ver", "Allow")) } },
                dismissButton = { TextButton({ Host.permAsk = null; p.deny() }) { Text(t("Reddet", "Deny")) } }
            )
        }
        Host.linkMenu?.let { link ->
            AlertDialog(
                onDismissRequest = { Host.linkMenu = null },
                title = { Text(link, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 14.sp) },
                text = {
                    Column {
                        TextButton({ Host.open(link, true); Host.linkMenu = null }) { Text(t("Yeni sekmede aç", "Open in new tab")) }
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
        Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Suggestions(tv.text) { Host.open(it); setEditing(false) }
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
        Box(Modifier.weight(1f).height(48.dp).glass(PillShape)) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clickable(onClick = onMenu), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Menu, t("Menü", "Menu"), tint = fg, modifier = Modifier.size(22.dp))
                }
                Row(Modifier.weight(1f).fillMaxHeight().clickable { setEditing(true) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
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
        Box(Modifier.width(55.dp).height(48.dp).glass(PillShape).clickable(onClick = onTabs), contentAlignment = Alignment.Center) {
            Box(Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).background(Color.Transparent), contentAlignment = Alignment.Center) {
                Text(Host.tabs.size.toString(), color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        GlassButton(Icons.Filled.Add, t("Yeni sekme", "New tab"), aspect = 1.15f) { Host.newTab("") }
    }
}

@Composable
private fun Suggestions(q: String, onPick: (String) -> Unit) {
    val fg = glassContent()
    val query = q.trim()
    val items = remember(query, Store.bookmarks.size, Store.history.size) {
        val src = Store.bookmarks.map { it.title to it.url } + Store.history.take(300).map { it.title to it.url }
        val m = if (query.isEmpty()) Store.bookmarks.take(5).map { it.title to it.url }
        else src.filter { it.first.contains(query, true) || it.second.contains(query, true) }.distinctBy { it.second }.take(5)
        m
    }
    if (query.isEmpty() && items.isEmpty()) return
    Column(Modifier.fillMaxWidth().glass(CardShape).padding(vertical = 6.dp)) {
        if (query.isNotEmpty()) SuggestRow(Icons.Filled.Search, query, null, fg) { onPick(query) }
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
private fun BoxScope.StartPageContent(onSearch: () -> Unit) {
    val fg = Color.White
    Column(Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("TuffBrowser", color = fg, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(22.dp))
        Box(Modifier.fillMaxWidth().height(52.dp).glass(PillShape).clickable(onClick = onSearch), contentAlignment = Alignment.CenterStart) {
            Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Search, null, tint = fg.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(t("Ara veya adres yaz", "Search or enter address"), color = fg.copy(alpha = 0.85f), fontSize = 16.sp)
            }
        }
        Spacer(Modifier.height(28.dp))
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
    }
}

@Composable
private fun StartPage(onSearch: () -> Unit) {
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    Box(Modifier.fillMaxSize()) {
        Image(painterResource(if (land) R.drawable.bg_glass_land else R.drawable.bg_glass_port), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        // Başlangıç sayfasındaki cam yüzeyler duvar kâğıdını örneklesin diye ayrı bir yakalama katmanı
        val inner = rememberLayerBackdrop { drawContent() }
        Box(Modifier.fillMaxSize().layerBackdrop(inner)) {
            Image(painterResource(if (land) R.drawable.bg_glass_land else R.drawable.bg_glass_port), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        CompositionLocalProvider(LocalBackdrop provides inner, LocalIsDark provides true) {
            Box(Modifier.fillMaxSize()) { StartPageContent(onSearch) }
        }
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
                Image(painterResource(if (land) R.drawable.bg_glass_land else R.drawable.bg_glass_port), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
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
            Box(Modifier.height(40.dp).glass(PillShape).clickable(onClick = onSync).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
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

private class Dl(val id: Long, val title: String, val status: Int, val total: Long, val done: Long, val mime: String?, val src: String, val ts: Long)
private sealed class DlRow { class Head(val label: String) : DlRow(); class Item(val d: Dl) : DlRow() }

private fun dlKind(d: Dl): String {
    val m = d.mime ?: ""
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
    val dm = remember { ctx.getSystemService(Context.DOWNLOAD_SERVICE) as android.app.DownloadManager }
    var list by remember { mutableStateOf(emptyList<Dl>()) }
    var filter by remember { mutableStateOf("all") }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var openMenu by remember { mutableStateOf<Long?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(searching) { if (searching) { try { focus.requestFocus() } catch (_: Throwable) {} } }
    LaunchedEffect(Unit) {
        while (true) {
            val out = mutableListOf<Dl>()
            try {
                dm.query(android.app.DownloadManager.Query()).use { c ->
                    fun col(n: String) = c.getColumnIndexOrThrow(n)
                    while (c.moveToNext()) {
                        out += Dl(
                            c.getLong(col(android.app.DownloadManager.COLUMN_ID)),
                            c.getString(col(android.app.DownloadManager.COLUMN_TITLE)) ?: "",
                            c.getInt(col(android.app.DownloadManager.COLUMN_STATUS)),
                            c.getLong(col(android.app.DownloadManager.COLUMN_TOTAL_SIZE_BYTES)),
                            c.getLong(col(android.app.DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)),
                            c.getString(col(android.app.DownloadManager.COLUMN_MEDIA_TYPE)),
                            hostOf(c.getString(col(android.app.DownloadManager.COLUMN_URI)) ?: ""),
                            c.getLong(col(android.app.DownloadManager.COLUMN_LAST_MODIFIED_TIMESTAMP))
                        )
                    }
                }
            } catch (_: Throwable) {}
            list = out.sortedByDescending { it.ts }
            kotlinx.coroutines.delay(1000)
        }
    }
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
            items(rows) { r ->
                when (r) {
                    is DlRow.Head -> Text(r.label, color = fg, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp, start = 4.dp))
                    is DlRow.Item -> DlItem(r.d, dm, openMenu == r.d.id, { openMenu = if (openMenu == r.d.id) null else r.d.id })
                }
            }
        }
    }
}

@Composable
private fun DlItem(d: Dl, dm: android.app.DownloadManager, menuOpen: Boolean, toggleMenu: () -> Unit) {
    val ctx = LocalContext.current
    val fg = Color.White
    val ok = d.status == android.app.DownloadManager.STATUS_SUCCESSFUL
    val kind = dlKind(d)
    val uri = remember(d.id, ok) { if (!ok) null else { try { dm.getUriForDownloadedFile(d.id) } catch (_: Throwable) { null } } }
    fun open() {
        try { ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, d.mime ?: "*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) {}
    }
    val sub = when (d.status) {
        android.app.DownloadManager.STATUS_SUCCESSFUL -> fmtSize(d.total) + (if (d.src.isNotBlank()) " • ${d.src}" else "")
        android.app.DownloadManager.STATUS_FAILED -> t("Başarısız", "Failed")
        android.app.DownloadManager.STATUS_PAUSED -> t("Duraklatıldı", "Paused")
        else -> if (d.total > 0) "${fmtSize(d.done)} / ${fmtSize(d.total)} (${(d.done * 100 / d.total)}%)" else t("İndiriliyor…", "Downloading…")
    }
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
                Text(d.title, color = fg, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sub, color = fg.copy(alpha = 0.65f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (d.status == android.app.DownloadManager.STATUS_RUNNING && d.total > 0) {
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))) {
                        Box(Modifier.fillMaxWidth((d.done.toFloat() / d.total).coerceIn(0f, 1f)).height(3.dp).background(Accent))
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            GlassButton(Icons.Filled.MoreVert, t("Seçenekler", "Options"), 40.dp, onClick = toggleMenu)
        }
        if (menuOpen) {
            Row(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (ok) GlassPill(t("Aç", "Open"), height = 38.dp) { open() }
                if (ok && uri != null) GlassPill(t("Paylaş", "Share"), height = 38.dp) {
                    try { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(d.mime ?: "*/*").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) {}
                }
                GlassPill(t("Sil", "Delete"), height = 38.dp) { dm.remove(d.id) }
            }
        }
    }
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
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(Host.tabs.toList(), key = { it.id }) { tb ->
                TabCard(tb, Host.current === tb, onOpen = { Host.select(tb); onClose() }, modifier = Modifier.animateItem())
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.height(48.dp).glass(PillShape).clickable { Host.newTab(""); onClose() }.padding(horizontal = 22.dp), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Add, null, tint = fg, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(6.dp))
                    Text(t("Yeni sekme", "New tab"), color = fg, fontSize = 15.sp)
                }
            }
            Box(Modifier.height(48.dp).glass(PillShape).clickable(onClick = onClose).padding(horizontal = 26.dp), contentAlignment = Alignment.Center) {
                Text(t("Bitti", "Done"), color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}


/** Sekme kartı: sağa/sola kaydırınca (ya da X'e basınca) toza dönüşerek kapanır. */
@Composable
private fun TabCard(tb: Tab, selected: Boolean, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val fg = Color.White
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    val offX = remember { Animatable(0f) }
    val prog = remember { Animatable(0f) }
    var snap by remember { mutableStateOf<ImageBitmap?>(null) }
    var dissolving by remember { mutableStateOf(false) }
    var dir by remember { mutableStateOf(1f) }
    var widthPx by remember { mutableStateOf(1f) }
    val cellDp = 9.dp
    val rnd = remember { FloatArray(6144) { kotlin.random.Random.nextFloat() } }

    fun dissolve(d: Float) {
        if (dissolving) return
        dissolving = true; dir = d
        scope.launch {
            snap = try { layer.toImageBitmap() } catch (_: Throwable) { null }
            prog.animateTo(1f, tween(if (snap != null) 900 else 200, easing = LinearEasing))
            Host.closeTab(tb)
        }
    }

    Box(
        modifier
            .onSizeChanged { widthPx = it.width.toFloat() }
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
        val chromeAlpha = if (dissolving) 1f - (prog.value * 4f).coerceIn(0f, 1f) else 1f - (kotlin.math.abs(offX.value) / (widthPx * 1.6f)).coerceIn(0f, 0.5f)
        Column(Modifier.graphicsLayer { alpha = chromeAlpha }.glass(CardShape).clickable { if (!dissolving) onOpen() }.padding(8.dp)) {
            Box(Modifier.drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                if (!(dissolving && snap != null)) drawLayer(layer)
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
        // Toz parçacıkları: içerik küçük karelere bölünür, kaydırma yönüne doğru savrulup solar
        val img = snap
        if (dissolving && img != null) Canvas(Modifier.matchParentSize()) {
            val p = prog.value
            val pad = 8.dp.toPx()
            val cell = cellDp.toPx()
            val cols = kotlin.math.ceil(img.width / cell).toInt()
            val rows = kotlin.math.ceil(img.height / cell).toInt()
            val dens = density
            var i = 0
            for (r in 0 until rows) for (c in 0 until cols) {
                val sx = (c * cell).toInt(); val sy = (r * cell).toInt()
                val sw = kotlin.math.min(cell.toInt(), img.width - sx); val sh = kotlin.math.min(cell.toInt(), img.height - sy)
                val k = (i * 3) % (rnd.size - 3); i++
                if (sw <= 0 || sh <= 0) continue
                val r1 = rnd[k]; val r2 = rnd[k + 1]; val r3 = rnd[k + 2]
                val sweep = if (dir > 0f) c.toFloat() / cols else 1f - c.toFloat() / cols
                val delay = sweep * 0.45f + r1 * 0.15f
                val lp = ((p - delay) / 0.4f).coerceIn(0f, 1f)
                val ease = lp * lp
                val dx = dir * (20f + r2 * 130f) * dens * ease
                val dy = -(10f + r3 * 90f) * dens * ease + kotlin.math.sin(r1 * 6.28f + lp * 5f) * 6f * dens * lp
                val sc = 1f - 0.55f * lp
                drawImage(
                    img, IntOffset(sx, sy), IntSize(sw, sh),
                    IntOffset((pad + sx + dx).toInt(), (pad + sy + dy).toInt()),
                    IntSize((sw * sc).toInt().coerceAtLeast(1), (sh * sc).toInt().coerceAtLeast(1)),
                    alpha = 1f - lp
                )
            }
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
                chips(listOf(t("Sistem", "System"), t("Açık", "Light"), t("Koyu", "Dark")), Store.theme) { Store.theme = it }
                toggle(t("Gerçek cam bulanıklığı (Android 12+)", "Real glass blur (Android 12+)"), Store.lens) { Store.lens = it }
                if (Store.lens) {
                    Text(t("Sayfa üstünde cam yöntemi", "Glass method over pages"), color = fg.copy(alpha = 0.7f), fontSize = 13.sp)
                    chips(listOf(t("Canlı", "Live"), t("Anlık görüntü", "Snapshot")), Store.glassMode) { Store.glassMode = it }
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
        item { Text("TuffBrowser 0.1.13", color = fg.copy(alpha = 0.5f), fontSize = 12.sp, modifier = Modifier.padding(8.dp)) }
    }
}
