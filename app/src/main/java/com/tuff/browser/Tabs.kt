package com.tuff.browser

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.webkit.ProfileStore
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

/** Bir sekme: adres/başlık durumu ve (varsa) kendi WebView'i. */
class Tab(val id: Int, startUrl: String, val incognito: Boolean = false) {
    var url by mutableStateOf(startUrl)
    var title by mutableStateOf("")
    var progress by mutableIntStateOf(0)
    var loading by mutableStateOf(false)
    var canBack by mutableStateOf(false)
    var canForward by mutableStateOf(false)
    var desktop by mutableStateOf(Store.desktopDefault)
    var thumb by mutableStateOf<Bitmap?>(null)
    var findIdx by mutableIntStateOf(0)
    var findCount by mutableIntStateOf(0)
    var webView: WebView? = null
    /** Alttaki cam çubuğun sayfa üstündeki yüksekliği (CSS px); sabit alt öğeler bu kadar yukarı taşınır */
    var barInset = 96
    /** Sayfada görünür, alta yapışık bir öğe (alt menü, çerez penceresi…) var mı */
    var hasFixed by mutableStateOf(false)
    var blocked by mutableStateOf(0)
    var pageColor by mutableStateOf<androidx.compose.ui.graphics.Color?>(null)   // sitenin arka plan/tema rengi
    @Volatile var touchLink: String = ""
    var upgradedFrom by mutableStateOf<String?>(null)
    /** WebView henüz yokken yüklenecek adres */
    var pending: String? = if (startUrl.isBlank()) null else startUrl
    val secure: Boolean get() = url.startsWith("https://")
}

/** Uygulama genelindeki durum: sekmeler, tam ekran video, izin istekleri. */
object Host {
    val tabs = mutableStateListOf<Tab>()
    var cur by mutableIntStateOf(0)
    private var nextId = 1
    val current: Tab? get() = tabs.getOrNull(cur)

    @Volatile var lastScroll = 0L
    var barVisible by mutableStateOf(true)
    var customView by mutableStateOf<View?>(null)
    var customCb: WebChromeClient.CustomViewCallback? = null

    /** Siteden gelen izin isteği (kamera/mikrofon/konum) – arayüzde onay penceresi gösterilir. */
    class PermAsk(val origin: String, val what: String, val allow: () -> Unit, val deny: () -> Unit)
    var permAsk by mutableStateOf<PermAsk?>(null)
    /** Uzun basılan bağlantı (menü gösterilir) */
    var linkMenu by mutableStateOf<String?>(null)

    // Etkinlik tarafından doldurulur
    var fileChooser: ((ValueCallback<Array<Uri>>, WebChromeClient.FileChooserParams) -> Unit)? = null
    var requestPermissions: ((Array<String>, (Boolean) -> Unit) -> Unit)? = null
    lateinit var appCtx: Context

    /** Cihaz, gizli sekmeler için ayrı bir çerez/önbellek profilini destekliyor mu (WebView multi-profile) */
    val incognitoIsolated: Boolean get() = try { WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE) } catch (_: Throwable) { false }
    const val INCOG_PROFILE = "incognito"
    var voiceSearch: (() -> Unit)? = null
    var lensSearch: (() -> Unit)? = null

    fun newTab(url: String = "", select: Boolean = true, incognito: Boolean = false): Tab {
        val t = Tab(nextId++, url, incognito)
        tabs.add(t)
        if (select) cur = tabs.size - 1
        return t
    }
    fun closeTab(t: Tab) {
        val i = tabs.indexOf(t)
        if (i < 0) return
        t.webView?.let { (it.parent as? ViewGroup)?.removeView(it); it.destroy() }
        t.webView = null
        tabs.removeAt(i)
        // Son gizli sekme kapanınca gizli profilin tüm çerez ve önbelleği silinir
        if (t.incognito && tabs.none { it.incognito }) wipeIncognito()
        if (tabs.isEmpty()) { newTab(""); return }
        cur = when {
            i < cur -> cur - 1
            cur >= tabs.size -> tabs.size - 1
            else -> cur
        }
    }
    fun select(t: Tab) { val i = tabs.indexOf(t); if (i >= 0) { cur = i; barVisible = true } }
    fun wipeIncognito() {
        try { if (incognitoIsolated) ProfileStore.getInstance().deleteProfile(INCOG_PROFILE) } catch (_: Throwable) {}
    }
    fun save() {
        val normal = tabs.filter { !it.incognito }
        val sel = normal.indexOf(current).let { if (it < 0) 0 else it }
        Store.saveTabs(normal.map { it.webView?.url ?: it.pending ?: it.url }, sel)
    }
    fun restore() {
        if (Store.clearOnExit) Privacy.wipe(true)
        wipeIncognito()   // önceki oturumdan kalmış gizli veri olmasın
        val (urls, sel) = Store.loadTabs()
        if (urls.isEmpty()) newTab("") else { urls.forEach { newTab(it, false) }; cur = sel.coerceIn(0, tabs.size - 1) }
    }
    fun open(url: String, inNewTab: Boolean = false, select: Boolean = true) {
        val u = toUrl(url)
        if (u.isEmpty()) return
        val t = if (inNewTab || current == null) newTab(u, select, incognito = current?.incognito == true) else current!!
        t.url = u
        if (select) barVisible = true
        val wv = t.webView
        if (wv != null) wv.loadUrl(Privacy.prepare(t, u), Privacy.headers()) else t.pending = u
    }
}

private fun chromeMajor(ctx: Context): String = try {
    Regex("Chrome/(\\d+)").find(WebSettings.getDefaultUserAgent(ctx))?.groupValues?.get(1) ?: "130"
} catch (_: Throwable) { "130" }

/** Chrome'un "küçültülmüş" UA biçimi: siteler bunu normal Chrome sayar (WebView'e özel "; wv" ve "Version/4.0" yok). */
fun userAgent(ctx: Context, desktop: Boolean): String {
    val v = chromeMajor(ctx)
    return if (desktop) "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$v.0.0.0 Safari/537.36"
    else "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$v.0.0.0 Mobile Safari/537.36"
}

fun applyDesktop(tab: Tab) {
    val wv = tab.webView ?: return
    wv.settings.userAgentString = userAgent(wv.context, tab.desktop)
    wv.settings.useWideViewPort = true
    wv.settings.loadWithOverviewMode = tab.desktop
    wv.reload()
}

/** Sitenin tema rengi (meta theme-color) ya da gövde/sayfa arka plan rengi; "r,g,b,a" ya da boş döner. */
const val COLOR_JS = "(function(){try{var c='';var ms=document.querySelectorAll('meta[name=theme-color]');for(var i=0;i<ms.length;i++){var md=ms[i].media;if(!md||matchMedia(md).matches){c=ms[i].content;break}}" +
    "function ok(v){return v&&v!=='transparent'&&!/rgba\\(\\s*0,\\s*0,\\s*0,\\s*0\\s*\\)/.test(v)}" +
    "if(!ok(c)){c=document.body?getComputedStyle(document.body).backgroundColor:'';if(!ok(c))c=getComputedStyle(document.documentElement).backgroundColor}" +
    "if(!ok(c))return '';var cv=document.createElement('canvas');cv.width=cv.height=1;var x=cv.getContext('2d');x.fillStyle='#fff';x.fillStyle=c;x.fillRect(0,0,1,1);var d=Object.getPrototypeOf(x).getImageData.call(x,0,0,1,1).data;return d[0]+','+d[1]+','+d[2]+','+d[3]}catch(e){return ''}})()"

private const val LINK_JS = "(function(){try{document.addEventListener('touchstart',function(e){var h='';try{var n=e.target;while(n&&n!==document){if(n.tagName==='A'&&n.href){h=n.href;break}n=n.parentNode||n.host}}catch(x){}try{__tuff.l(h)}catch(x){}},{capture:true,passive:true})}catch(e){}})();"
private val safeSchemes = setOf("http", "https", "about", "data", "blob", "javascript", "file")

@SuppressLint("SetJavaScriptEnabled", "RequiresFeature")
fun createWebView(ctx: Context, tab: Tab): WebView {
    val wv = WebView(ctx)
    if (tab.incognito) {
        // Gizli sekme: ayrı profil (çerez/önbellek/depolama normal sekmelerden ayrı), önbellek kapalı
        try { if (Host.incognitoIsolated) WebViewCompat.setProfile(wv, Host.INCOG_PROFILE) } catch (_: Throwable) {}
        wv.settings.cacheMode = WebSettings.LOAD_NO_CACHE
    }
    wv.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_YES
    wv.isFocusable = true
    wv.isFocusableInTouchMode = true
    val s = wv.settings
    s.javaScriptEnabled = true
    s.domStorageEnabled = true
    s.databaseEnabled = true
    s.setSupportMultipleWindows(true)
    s.javaScriptCanOpenWindowsAutomatically = true
    s.mediaPlaybackRequiresUserGesture = false
    s.useWideViewPort = true
    s.loadWithOverviewMode = tab.desktop
    s.setSupportZoom(true)
    s.builtInZoomControls = true
    s.displayZoomControls = false
    s.allowFileAccess = false
    s.allowContentAccess = false
    s.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
    s.userAgentString = userAgent(ctx, tab.desktop)
    if (Build.VERSION.SDK_INT >= 26) s.safeBrowsingEnabled = true
    try {
        // "X-Requested-With: paket adı" başlığını kaldır: bazı siteler (ör. Google girişi) bunu gömülü tarayıcı sayıp engeller
        if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST))
            WebSettingsCompat.setRequestedWithHeaderOriginAllowList(s, emptySet())
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING))
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(s, Store.forceDark)
    } catch (_: Throwable) {}
    CookieManager.getInstance().setAcceptCookie(true)
    CookieManager.getInstance().setAcceptThirdPartyCookies(wv, !Store.blockThirdCookies)

    wv.addJavascriptInterface(object { @android.webkit.JavascriptInterface fun l(h: String?) { tab.touchLink = h ?: "" } }, "__tuff")
    val pjs = Privacy.script() + LINK_JS
    try {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) WebViewCompat.addDocumentStartJavaScript(wv, pjs, setOf("*"))
    } catch (_: Throwable) {}
    val hasDocStart = try { WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT) } catch (_: Throwable) { false }

    wv.setFindListener { active, count, _ -> tab.findIdx = active; tab.findCount = count }
    var acc = 0
    wv.setOnScrollChangeListener { _, _, y, _, oy ->
        val dy = y - oy
        Host.lastScroll = System.currentTimeMillis()
        if (y < 8) { acc = 0; if (!Host.barVisible) Host.barVisible = true; return@setOnScrollChangeListener }
        // aynı yöndeki kaydırmayı topla; küçük titreşimlerde çubuğu oynatma
        acc = if ((acc >= 0) == (dy >= 0)) acc + dy else dy
        if (acc < -120 && !Host.barVisible) { Host.barVisible = true; acc = 0 }
        else if (acc > 240 && Host.barVisible) { Host.barVisible = false; acc = 0 }
    }

    wv.webViewClient = object : WebViewClient() {
        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            if (view == null || url == null) return
            tab.url = url; tab.loading = true; tab.progress = 5; tab.blocked = 0
            if (!hasDocStart) view.evaluateJavascript(pjs, null)
            tab.canBack = view.canGoBack(); tab.canForward = view.canGoForward()
        }
        override fun onPageFinished(view: WebView?, url: String?) {
            if (view == null || url == null) return
            tab.url = url; tab.loading = false; tab.progress = 100
            tab.title = view.title ?: ""
            tab.canBack = view.canGoBack(); tab.canForward = view.canGoForward()
            if (!tab.incognito) Store.addHistory(tab.title, url)
            injectBarInset(view, tab)
        }
        override fun onPageCommitVisible(view: WebView?, url: String?) { if (view != null) injectBarInset(view, tab) }
        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
            if (view == null || url == null) return
            tab.url = url
            tab.canBack = view.canGoBack(); tab.canForward = view.canGoForward()
        }
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            if (view == null || request == null) return false
            val u = request.url
            val scheme = u.scheme?.lowercase() ?: return false
            if (scheme == "http" || scheme == "https") {
                if (request.isForMainFrame && request.method == "GET" && !request.isRedirect) {
                    var target = u.toString()
                    if (Store.stripParams) target = Privacy.clean(target)
                    var up = false
                    if (Store.httpsOnly && Privacy.upgradable(Uri.parse(target))) { tab.upgradedFrom = target; target = "https" + target.removePrefix("http"); up = true }
                    else tab.upgradedFrom = null
                    if (up || target != u.toString() || Store.gpc) { tab.loading = true; tab.progress = 5; view.loadUrl(target, Privacy.headers()); return true }
                }
                if (request.isForMainFrame) { tab.loading = true; tab.progress = 5 }
                return false
            }
            if (scheme in safeSchemes) return false
            if (!request.isForMainFrame && !request.hasGesture()) return true
            try {
                val intent = if (scheme == "intent") Intent.parseUri(u.toString(), Intent.URI_INTENT_SCHEME) else Intent(Intent.ACTION_VIEW, u)
                intent.addCategory(Intent.CATEGORY_BROWSABLE)
                intent.component = null
                intent.selector = null
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                try { ctx.startActivity(intent) }
                catch (_: ActivityNotFoundException) {
                    val fb = intent.getStringExtra("browser_fallback_url")
                    if (fb != null && fb.startsWith("http")) view.loadUrl(fb)
                    else Toast.makeText(ctx, t("Bu bağlantıyı açacak uygulama yok", "No app can open this link"), Toast.LENGTH_SHORT).show()
                }
            } catch (_: Throwable) {}
            return true
        }
        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
            if (!Store.trackerBlock || request == null) return null
            if (request.isForMainFrame) return null
            if (Privacy.isTracker(request.url.host)) {
                tab.blocked++; Privacy.blockedTotal++
                return WebResourceResponse("text/plain", "utf-8", java.io.ByteArrayInputStream(ByteArray(0)))
            }
            return null
        }
        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
            if (view == null || request == null || !request.isForMainFrame) return
            val msg = error?.description?.toString() ?: ""
            val httpUrl = tab.upgradedFrom
            val plain = if (httpUrl != null && request.url.toString().startsWith("https")) """<button style="background:#444" onclick="location.href='${httpUrl.replace("'", "%27")}'">${t("Güvenli olmayan HTTP ile aç", "Open with insecure HTTP")}</button>""" else ""
            val html = """<html><head><meta name="viewport" content="width=device-width,initial-scale=1"><style>
                body{font-family:sans-serif;background:#0B0D2A;color:#fff;display:flex;flex-direction:column;align-items:center;justify-content:center;height:100vh;margin:0;text-align:center;padding:24px}
                button{margin-top:18px;padding:12px 26px;border:0;border-radius:24px;background:#7C5CFF;color:#fff;font-size:16px}
                small{opacity:.6;margin-top:8px;word-break:break-all}</style></head><body>
                <h2>${t("Sayfa açılamadı", "Can't open this page")}</h2><div>$msg</div><small>${request.url}</small>
                <button onclick="location.href='${request.url.toString().replace("'", "%27")}'">${t("Tekrar dene", "Try again")}</button> $plain</body></html>"""
            view.loadDataWithBaseURL(request.url.toString(), html, "text/html", "utf-8", request.url.toString())
        }
    }

    wv.webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) { tab.progress = newProgress }
        override fun onReceivedIcon(view: WebView?, icon: android.graphics.Bitmap?) { if (!tab.incognito && icon != null) Favicons.save(view?.url ?: tab.url, icon) }
        override fun onReceivedTitle(view: WebView?, title: String?) { tab.title = title ?: "" }
        override fun onCreateWindow(view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message?): Boolean {
            if (resultMsg == null) return false
            val nt = Host.newTab("", true, Host.tabs.firstOrNull { it.webView === view }?.incognito == true)
            val nw = createWebView(ctx, nt)
            nt.webView = nw
            val tr = resultMsg.obj as WebView.WebViewTransport
            tr.webView = nw
            resultMsg.sendToTarget()
            return true
        }
        override fun onCloseWindow(window: WebView?) {
            Host.tabs.firstOrNull { it.webView === window }?.let { Host.closeTab(it) }
        }
        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
            if (view == null) return
            Host.customCb?.onCustomViewHidden()
            Host.customView = view; Host.customCb = callback
        }
        override fun onHideCustomView() {
            Host.customView = null
            Host.customCb?.onCustomViewHidden(); Host.customCb = null
        }
        override fun onShowFileChooser(webView: WebView?, cb: ValueCallback<Array<Uri>>?, params: FileChooserParams?): Boolean {
            val h = Host.fileChooser ?: return false
            if (cb == null || params == null) return false
            h(cb, params); return true
        }
        override fun onPermissionRequest(request: PermissionRequest?) {
            if (request == null) return
            val res = request.resources
            val perms = mutableListOf<String>(); val names = mutableListOf<String>()
            if (PermissionRequest.RESOURCE_VIDEO_CAPTURE in res) { perms += android.Manifest.permission.CAMERA; names += t("kamera", "camera") }
            if (PermissionRequest.RESOURCE_AUDIO_CAPTURE in res) { perms += android.Manifest.permission.RECORD_AUDIO; names += t("mikrofon", "microphone") }
            if (perms.isEmpty()) { // DRM vb. – sessizce ver
                if (PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID in res) request.grant(arrayOf(PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID)) else request.deny()
                return
            }
            Host.permAsk = Host.PermAsk(request.origin.toString(), names.joinToString(" + "),
                allow = {
                    Host.requestPermissions?.invoke(perms.toTypedArray()) { ok ->
                        if (ok) request.grant(res) else request.deny()
                    } ?: request.deny()
                },
                deny = { request.deny() })
        }
        override fun onGeolocationPermissionsShowPrompt(origin: String?, callback: GeolocationPermissions.Callback?) {
            if (origin == null || callback == null) return
            Host.permAsk = Host.PermAsk(origin, t("konum", "location"),
                allow = {
                    Host.requestPermissions?.invoke(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION)) { ok -> callback.invoke(origin, ok, false) }
                        ?: callback.invoke(origin, false, false)
                },
                deny = { callback.invoke(origin, false, false) })
        }
    }

    wv.setDownloadListener { url, ua, cd, mime, _ ->
        startDownload(ctx, url, ua, cd, mime)
    }
    wv.setOnLongClickListener {
        val r = wv.hitTestResult
        val hit = when (r.type) {
            WebView.HitTestResult.SRC_ANCHOR_TYPE, WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> r.extra
            else -> null
        }
        // Metin, kart ve her tür öğenin içindeki bağlantıyı da yakala: dokunulan öğeden yukarı en yakın <a href>
        val link = tab.touchLink.takeIf { it.startsWith("http") } ?: hit
        if (link != null) { Host.linkMenu = link; true } else false
    }
    return wv
}

fun startDownload(ctx: Context, url: String, ua: String?, cd: String?, mime: String?) {
    if (url.startsWith("blob:") || url.startsWith("data:")) {
        Toast.makeText(ctx, t("Bu indirme türü desteklenmiyor", "This kind of download isn't supported"), Toast.LENGTH_SHORT).show(); return
    }
    fun go() {
        try {
            val name = URLUtil.guessFileName(url, cd, mime)
            val req = DownloadManager.Request(Uri.parse(url))
                .setMimeType(mime)
                .addRequestHeader("User-Agent", ua ?: "")
                .addRequestHeader("Cookie", CookieManager.getInstance().getCookie(url) ?: "")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
            (ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
            Toast.makeText(ctx, t("İndiriliyor: ", "Downloading: ") + name, Toast.LENGTH_SHORT).show()
        } catch (e: Throwable) {
            Toast.makeText(ctx, t("İndirilemedi", "Download failed"), Toast.LENGTH_SHORT).show()
        }
    }
    if (Build.VERSION.SDK_INT <= 28) {
        Host.requestPermissions?.invoke(arrayOf(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)) { ok -> if (ok) go() } ?: go()
    } else go()
}


/** Sayfadaki "position:fixed; bottom:…" öğeleri (çerez penceresi, sohbet balonu…) cam çubuğun üstünde kalsın diye yukarı iter. */
private const val BAR_JS = """(function(b){
 if(window.__tuffBar){window.__tuffBar(b);return;}
 var bar=b,pend=false,has=false;
 function one(el){
  var cs=getComputedStyle(el);
  if(cs.position!=='fixed'||cs.bottom==='auto')return;
  var o=el.__tb;
  if(o===undefined){var cur=parseFloat(cs.bottom);if(!(cur<160))return;o=el.__tb=cur;}
  if(el.offsetHeight>20&&cs.display!=='none'&&cs.visibility!=='hidden')has=true;
  var want=(o+bar)+'px';
  if(el.style.getPropertyValue('bottom')!==want||el.style.getPropertyPriority('bottom')!=='important')el.style.setProperty('bottom',want,'important');
 }
 function scan(){pend=false;has=false;var all=document.body?document.body.getElementsByTagName('*'):[];for(var i=0;i<all.length&&i<4000;i++){try{one(all[i])}catch(e){}}window.__tuffHas=has?1:0;}
 function sched(){if(!pend){pend=true;setTimeout(scan,250);}}
 try{new MutationObserver(sched).observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['style','class']});}catch(e){}
 window.__tuffBar=function(n){bar=n;scan();};
 scan();
})(__BAR__);"""

fun injectBarInset(wv: WebView, tab: Tab) {
    val px = if (Store.liftFixed) tab.barInset else 0
    try { wv.evaluateJavascript(BAR_JS.replace("__BAR__", px.toString()), null) } catch (_: Throwable) {}
}

fun updateBarInset(tab: Tab, px: Int) {
    tab.barInset = px
    val v = if (Store.liftFixed) px else 0
    try { tab.webView?.evaluateJavascript("window.__tuffBar&&window.__tuffBar($v)", null) } catch (_: Throwable) {}
}
