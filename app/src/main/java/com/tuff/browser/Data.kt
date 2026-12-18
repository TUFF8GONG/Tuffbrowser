package com.tuff.browser

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.Locale

/** Türkçe cihazlarda Türkçe, diğerlerinde İngilizce. */
fun t(tr: String, en: String): String = if (Locale.getDefault().language == "tr") tr else en

data class Bookmark(val id: String, val title: String, val url: String, val ts: Long, val deleted: Boolean = false)
data class HistoryItem(val title: String, val url: String, val ts: Long)

val SEARCH_ENGINES = listOf(
    "Google" to "https://www.google.com/search?q=",
    "DuckDuckGo" to "https://duckduckgo.com/?q=",
    "Bing" to "https://www.bing.com/search?q=",
    "Brave" to "https://search.brave.com/search?q=",
    "Yandex" to "https://yandex.com/search/?text="
)

/** Kalıcı ayarlar, yer imleri ve geçmiş. Dosyalar uygulamanın özel klasöründe JSON olarak tutulur. */
enum class ThemeMode {
    GLASS, RED, YELLOW, AMOLED, LIGHT, SYSTEM;
    val label: String get() = when (this) {
        GLASS -> "Purple"; RED -> "Red"; YELLOW -> "Gold"
        AMOLED -> t("Koyu (AMOLED)", "Dark (AMOLED)"); LIGHT -> t("Açık", "Light"); SYSTEM -> t("Sistem", "System")
    }
}

object Store {
    private lateinit var dir: File
    private lateinit var prefs: android.content.SharedPreferences
    private val lock = Any()

    /** Silinenler (mezar taşı) dâhil tüm yer imleri; senkron için gerekli. */
    private val all = mutableListOf<Bookmark>()
    val bookmarks = mutableStateListOf<Bookmark>()
    val history = mutableStateListOf<HistoryItem>()

    var searchEngine by mutableStateOf(0)
    var lens by mutableStateOf(true)
    var blockThirdCookies by mutableStateOf(false)   // üçüncü taraf çerezlerini engelle
    var trackerBlock by mutableStateOf(true)         // bilinen reklam/izleyici alan adlarını engelle
    var stripParams by mutableStateOf(true)          // utm_*, fbclid, gclid vb. temizle
    var gpc by mutableStateOf(true)                  // Global Privacy Control + Do Not Track
    var httpsOnly by mutableStateOf(false)           // http bağlantıları https'e yükselt
    var trimReferrer by mutableStateOf(true)         // Referer'i alan adına kısalt
    var fingerprint by mutableStateOf(false)          // parmak izi azaltma
    var webrtcRelay by mutableStateOf(false)         // WebRTC yerel IP sızıntısını engelle
    var askDownload by mutableStateOf(true)          // indirmeden önce dosya adı/onay sor
    var dlConnections by mutableStateOf(8)           // paralel bağlantı sayısı
    var clearOnExit by mutableStateOf(false)         // çıkışta çerez/geçmişi sil
    var liftFixed by mutableStateOf(true)     // sabit alt öğeleri çubuğun üstüne taşı
    var glassMode by mutableStateOf(0)        // 0 canlı, 1 anlık görüntü
    var desktopDefault by mutableStateOf(false)
    var forceDark by mutableStateOf(false)
    var theme by mutableStateOf(0)            // eski ayar (yalnızca taşıma için)
    var themeMode by mutableStateOf(ThemeMode.GLASS)
    var sysDark by mutableStateOf(true)       // sistem koyu temada mı (BrowserScreen günceller)
    /** Sistem seçiliyse gerçek görünüm: koyuysa AMOLED, açıksa Açık. */
    val effective: ThemeMode get() = if (themeMode == ThemeMode.SYSTEM) (if (sysDark) ThemeMode.AMOLED else ThemeMode.LIGHT) else themeMode
    var homepage by mutableStateOf("")
    var lastSync by mutableStateOf(0L)
    var syncOn by mutableStateOf(false)

    fun init(ctx: Context) {
        dir = ctx.filesDir
        prefs = ctx.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        searchEngine = prefs.getInt("engine", 0).coerceIn(0, SEARCH_ENGINES.size - 1)
        lens = prefs.getBoolean("lens", true)
        blockThirdCookies = prefs.getBoolean("p3c2", false)
        trackerBlock = prefs.getBoolean("ptrk", true)
        stripParams = prefs.getBoolean("pstrip", true)
        gpc = prefs.getBoolean("pgpc", true)
        httpsOnly = prefs.getBoolean("phttps", false)
        trimReferrer = prefs.getBoolean("pref", true)
        fingerprint = prefs.getBoolean("pfp2", false)
        webrtcRelay = prefs.getBoolean("prtc", false)
        clearOnExit = prefs.getBoolean("pclear", false)
        askDownload = prefs.getBoolean("askDl", true)
        dlConnections = prefs.getInt("dlConn", 8).coerceIn(1, 16)
        glassMode = prefs.getInt("glassMode", 0).coerceIn(0, 1)
        liftFixed = prefs.getBoolean("liftFixed", true)
        desktopDefault = prefs.getBoolean("desktop", false)
        forceDark = prefs.getBoolean("forceDark", false)
        theme = prefs.getInt("theme", 0)
        themeMode = try { ThemeMode.valueOf(prefs.getString("themeMode", null) ?: throw IllegalStateException()) }
        catch (_: Throwable) { when (theme) { 1 -> ThemeMode.LIGHT; 0 -> if (prefs.contains("theme")) ThemeMode.SYSTEM else ThemeMode.GLASS; else -> ThemeMode.GLASS } }
        homepage = prefs.getString("home", "") ?: ""
        lastSync = prefs.getLong("lastSync", 0L)
        syncOn = prefs.getBoolean("syncOn", false)
        try {
            val a = JSONArray(File(dir, "bookmarks.json").takeIf { it.exists() }?.readText() ?: "[]")
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                all += Bookmark(o.getString("id"), o.optString("title"), o.getString("url"), o.optLong("ts"), o.optBoolean("del"))
            }
        } catch (_: Throwable) {}
        try {
            val a = JSONArray(File(dir, "history.json").takeIf { it.exists() }?.readText() ?: "[]")
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                history += HistoryItem(o.optString("title"), o.getString("url"), o.optLong("ts"))
            }
        } catch (_: Throwable) {}
        refreshBookmarks()
    }

    fun savePrefs() {
        prefs.edit().putInt("engine", searchEngine).putBoolean("lens", lens).putInt("glassMode", glassMode).putBoolean("liftFixed", liftFixed).putBoolean("desktop", desktopDefault)
            .putBoolean("p3c2", blockThirdCookies).putBoolean("ptrk", trackerBlock).putBoolean("pstrip", stripParams).putBoolean("pgpc", gpc)
            .putBoolean("phttps", httpsOnly).putBoolean("pref", trimReferrer).putBoolean("pfp2", fingerprint).putBoolean("prtc", webrtcRelay).putBoolean("pclear", clearOnExit).putBoolean("askDl", askDownload).putInt("dlConn", dlConnections)
            .putBoolean("forceDark", forceDark).putInt("theme", theme).putString("themeMode", themeMode.name).putString("home", homepage)
            .putLong("lastSync", lastSync).putBoolean("syncOn", syncOn).apply()
    }

    private fun refreshBookmarks() {
        bookmarks.clear()
        bookmarks.addAll(all.filter { !it.deleted }.sortedByDescending { it.ts })
    }
    private fun saveBookmarks() {
        val a = JSONArray()
        for (b in all) a.put(JSONObject().put("id", b.id).put("title", b.title).put("url", b.url).put("ts", b.ts).put("del", b.deleted))
        try { File(dir, "bookmarks.json").writeText(a.toString()) } catch (_: Throwable) {}
    }

    fun isBookmarked(url: String) = bookmarks.any { it.url == url }
    fun addBookmark(title: String, url: String) {
        synchronized(lock) {
            if (all.any { it.url == url && !it.deleted }) return
            all += Bookmark(java.util.UUID.randomUUID().toString(), title.ifBlank { url }, url, System.currentTimeMillis())
            saveBookmarks(); refreshBookmarks()
        }
    }
    fun removeBookmark(id: String) {
        synchronized(lock) {
            val i = all.indexOfFirst { it.id == id }
            if (i >= 0) { all[i] = all[i].copy(deleted = true, ts = System.currentTimeMillis()); saveBookmarks(); refreshBookmarks() }
        }
    }
    fun toggleBookmark(title: String, url: String) {
        val b = bookmarks.firstOrNull { it.url == url }
        if (b != null) removeBookmark(b.id) else addBookmark(title, url)
    }
    /** Senkron için: yereldeki tüm kayıtlar (silinenler dâhil). */
    fun snapshotBookmarks(): List<Bookmark> = synchronized(lock) { all.toList() }
    /** Senkron sonucu: yerel ve uzak liste birleştirilir (kimlik başına en yeni kayıt kazanır, 30 günden eski silinenler atılır). */
    fun mergeBookmarks(remote: List<Bookmark>): List<Bookmark> = synchronized(lock) {
        val map = LinkedHashMap<String, Bookmark>()
        for (b in all + remote) { val o = map[b.id]; if (o == null || b.ts > o.ts) map[b.id] = b }
        val limit = System.currentTimeMillis() - 30L * 24 * 3600 * 1000
        val merged = map.values.filter { !(it.deleted && it.ts < limit) }
        all.clear(); all.addAll(merged)
        saveBookmarks(); refreshBookmarks()
        merged
    }

    fun addHistory(title: String, url: String) {
        if (!url.startsWith("http")) return
        val last = history.firstOrNull()
        if (last != null && last.url == url) return
        history.add(0, HistoryItem(title.ifBlank { url }, url, System.currentTimeMillis()))
        while (history.size > 2000) history.removeAt(history.size - 1)
        saveHistoryLater()
    }
    fun clearHistory() { history.clear(); saveHistoryLater() }
    fun removeHistory(h: HistoryItem) { history.remove(h); saveHistoryLater() }
    private var histJob = 0L
    private fun saveHistoryLater() {
        val my = System.nanoTime(); histJob = my
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            if (histJob != my) return@postDelayed
            val a = JSONArray()
            for (h in history) a.put(JSONObject().put("title", h.title).put("url", h.url).put("ts", h.ts))
            try { File(dir, "history.json").writeText(a.toString()) } catch (_: Throwable) {}
        }, 1500)
    }

    // Sekmeler: yalnızca adresler kaydedilir
    fun saveTabs(urls: List<String>, sel: Int) {
        prefs.edit().putString("tabs", JSONArray(urls).toString()).putInt("sel", sel).apply()
    }
    fun loadTabs(): Pair<List<String>, Int> {
        return try {
            val a = JSONArray(prefs.getString("tabs", "[]"))
            (0 until a.length()).map { a.getString(it) } to prefs.getInt("sel", 0)
        } catch (_: Throwable) { emptyList<String>() to 0 }
    }
}

/** Yazılan metni adres ya da arama olarak yorumlar. */
fun toUrl(input: String): String {
    val s = input.trim()
    if (s.isEmpty()) return ""
    if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:.*").matches(s) && (s.contains("://") || s.startsWith("about:") || s.startsWith("data:"))) return s
    val local = s.startsWith("localhost") || Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?([/?#].*)?$").matches(s)
    if (local) return "http://$s"
    if (!s.contains(' ') && Regex("^[^/\\s]+\\.[a-zA-Z]{2,}(:\\d+)?([/?#].*)?$").matches(s)) return "https://$s"
    return SEARCH_ENGINES[Store.searchEngine].second + URLEncoder.encode(s, "UTF-8")
}

fun hostOf(url: String): String = try {
    val h = android.net.Uri.parse(url).host ?: ""
    if (h.startsWith("www.")) h.substring(4) else h
} catch (_: Throwable) { "" }
