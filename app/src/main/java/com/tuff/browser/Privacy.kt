package com.tuff.browser

import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebStorage

/** Gizlilik özellikleri: izleyici engelleme, takip parametresi temizliği, GPC/DNT, parmak izi azaltma. */
object Privacy {
    private val TRACKERS = listOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com", "google-analytics.com", "googletagmanager.com",
        "googletagservices.com", "adservice.google.com", "pagead2.googlesyndication.com", "2mdn.net", "pixel.facebook.com",
        "an.facebook.com", "analytics.twitter.com", "ads-twitter.com", "ads.linkedin.com", "px.ads.linkedin.com", "snap.licdn.com",
        "analytics.tiktok.com", "business-api.tiktok.com", "hotjar.com", "hotjar.io", "fullstory.com", "mouseflow.com", "crazyegg.com",
        "clarity.ms", "scorecardresearch.com", "quantserve.com", "quantcount.com", "outbrain.com", "taboola.com", "criteo.com",
        "criteo.net", "adnxs.com", "rubiconproject.com", "pubmatic.com", "openx.net", "casalemedia.com", "amazon-adsystem.com",
        "adsrvr.org", "bluekai.com", "demdex.net", "omtrdc.net", "everesttech.net", "krxd.net", "mathtag.com", "rlcdn.com",
        "moatads.com", "adsafeprotected.com", "doubleverify.com", "serving-sys.com", "yieldmo.com", "smartadserver.com", "teads.tv",
        "sharethrough.com", "tremorhub.com", "mixpanel.com", "segment.io", "amplitude.com", "optimizely.com", "app.adjust.com",
        "appsflyer.com", "mgid.com", "revcontent.com", "mc.yandex.ru", "mc.yandex.com", "an.yandex.ru", "adfox.ru", "ads.yahoo.com",
        "analytics.yahoo.com", "gemini.yahoo.com", "bat.bing.com", "hs-analytics.net", "static.cloudflareinsights.com",
        "top-fwz1.mail.ru", "counter.yadro.ru", "adsymptotic.com", "adform.net", "bidswitch.net", "contextweb.com", "lijit.com",
        "sovrn.com", "33across.com", "indexww.com", "media.net", "tapad.com", "liveramp.com", "id5-sync.com", "pippio.com",
        "eyeota.net", "exelator.com", "agkn.com", "simpli.fi", "spotxchange.com", "advertising.com", "ml314.com", "adsafeprotected.com",
        "zedo.com", "popads.net", "propellerads.com", "exoclick.com", "juicyads.com", "trafficjunky.net", "adcolony.com", "unity3d.com/ads",
    ).filter { !it.contains("/") }.toSet()

    private val PARAMS = setOf(
        "fbclid", "gclid", "gclsrc", "dclid", "gbraid", "wbraid", "msclkid", "yclid", "twclid", "ttclid", "li_fat_id", "igshid", "igsh",
        "mc_cid", "mc_eid", "_hsenc", "_hsmi", "mkt_tok", "vero_id", "oly_enc_id", "oly_anon_id", "ref_src", "ref_url", "s_cid",
        "spm", "scid", "si_fbclid", "__s", "_ga", "_gl", "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content",
        "utm_id", "utm_name", "utm_brand", "utm_social", "utm_social-type", "utm_reader", "utm_viz_id", "utm_pubreferrer",
    )

    @Volatile var blockedTotal = 0

    fun isTracker(host: String?): Boolean {
        if (host.isNullOrEmpty()) return false
        var h = host.lowercase()
        while (true) {
            if (h in TRACKERS) return true
            val i = h.indexOf('.')
            if (i < 0 || h.length - i < 4) return false
            h = h.substring(i + 1)
        }
    }

    /** Takip parametrelerini siler; değişiklik yoksa aynı metni döndürür. */
    fun clean(url: String): String {
        return try {
            val u = Uri.parse(url)
            if (!u.isHierarchical || u.encodedQuery.isNullOrEmpty()) return url
            val names = u.queryParameterNames
            if (names.none { it.lowercase() in PARAMS }) return url
            val b = u.buildUpon().clearQuery()
            for (n in names) if (n.lowercase() !in PARAMS) for (v in u.getQueryParameters(n)) b.appendQueryParameter(n, v)
            b.build().toString()
        } catch (_: Throwable) { url }
    }

    private val ipv4 = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
    fun upgradable(u: Uri): Boolean {
        val h = u.host?.lowercase() ?: return false
        if (u.scheme != "http") return false
        if (h == "localhost" || h.endsWith(".local") || h.endsWith(".lan") || h.endsWith(".internal") || ipv4.matches(h) || !h.contains('.')) return false
        return true
    }

    /** Adres çubuğundan/bekleyen yüklemeden gelen adresi temizler ve gerekirse https'e yükseltir. */
    fun prepare(t: Tab, url: String): String {
        var u = if (Store.stripParams) clean(url) else url
        t.upgradedFrom = null
        if (Store.httpsOnly && upgradable(Uri.parse(u))) { t.upgradedFrom = u; u = "https" + u.removePrefix("http") }
        return u
    }

    fun headers(): Map<String, String> = buildMap {
        if (Store.gpc) { put("Sec-GPC", "1"); put("DNT", "1") }
    }

    /** Sayfa başlarken çalışan betik: GPC/DNT, Referer kısaltma, parmak izi ve WebRTC koruması. */
    fun script(): String {
        val sb = StringBuilder("(function(){try{")
        if (Store.gpc) sb.append("try{Object.defineProperty(navigator,'globalPrivacyControl',{get:function(){return true},configurable:true});Object.defineProperty(navigator,'doNotTrack',{get:function(){return '1'},configurable:true})}catch(e){}")
        if (Store.trimReferrer) sb.append("try{var m=document.createElement('meta');m.name='referrer';m.content='strict-origin-when-cross-origin';(document.head||document.documentElement).appendChild(m)}catch(e){}")
        if (Store.fingerprint) sb.append(
            "try{Object.defineProperty(navigator,'hardwareConcurrency',{get:function(){return 4}});Object.defineProperty(navigator,'deviceMemory',{get:function(){return 8}})}catch(e){}" +
            "try{navigator.getBattery=function(){return Promise.reject(new DOMException('NotAllowedError'))}}catch(e){}" +
            "try{var seed=(Math.random()*255)|0;" +
            "var gid=CanvasRenderingContext2D.prototype.getImageData;" +
            "function noise(d){for(var i=0;i<d.length;i+=4){d[i]=d[i]^(seed&1);d[i+1]=d[i+1]^((seed>>1)&1);d[i+2]=d[i+2]^((seed>>2)&1)}return d}" +
            "CanvasRenderingContext2D.prototype.getImageData=function(){var r=gid.apply(this,arguments);try{noise(r.data)}catch(e){}return r};" +
            "var tdu=HTMLCanvasElement.prototype.toDataURL;" +
            "HTMLCanvasElement.prototype.toDataURL=function(){try{var c=document.createElement('canvas');c.width=this.width;c.height=this.height;var x=c.getContext('2d');if(x&&this.width&&this.height){x.drawImage(this,0,0);var im=gid.call(x,0,0,c.width,c.height);noise(im.data);x.putImageData(im,0,0);return tdu.apply(c,arguments)}}catch(e){}return tdu.apply(this,arguments)}}catch(e){}"
        )
        if (Store.webrtcRelay) sb.append(
            "try{['RTCPeerConnection','webkitRTCPeerConnection'].forEach(function(n){var O=window[n];if(!O)return;" +
            "var W=function(c,o){c=c||{};c.iceTransportPolicy='relay';return new O(c,o)};W.prototype=O.prototype;" +
            "W.generateCertificate=O.generateCertificate;window[n]=W})}catch(e){}"
        )
        sb.append("}catch(e){}})();")
        return sb.toString()
    }

    /** Çerez, depolama ve geçmişi siler (sekmeler korunur). */
    fun wipe(clearHistory: Boolean = true) {
        try { CookieManager.getInstance().removeAllCookies(null); CookieManager.getInstance().flush() } catch (_: Throwable) {}
        try { WebStorage.getInstance().deleteAllData() } catch (_: Throwable) {}
        try { Host.tabs.forEach { it.webView?.clearCache(true) } } catch (_: Throwable) {}
        if (clearHistory) try { Store.clearHistory(); Favicons.clear(Host.appCtx) } catch (_: Throwable) {}
    }
}
