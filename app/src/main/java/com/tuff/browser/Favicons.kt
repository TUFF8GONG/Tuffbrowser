package com.tuff.browser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

/** Ziyaret edilen sitelerin simgeleri. Sayfa yüklenirken WebView'in verdiği simge diske yazılır; üçüncü tarafa istek gitmez. */
object Favicons {
    private val mem = LruCache<String, Bitmap>(60)
    private val client by lazy { OkHttpClient.Builder().callTimeout(5, java.util.concurrent.TimeUnit.SECONDS).build() }
    private fun dir(ctx: Context) = File(ctx.filesDir, "fav").also { it.mkdirs() }
    private fun file(ctx: Context, host: String) = File(dir(ctx), host.lowercase().replace(Regex("[^a-z0-9.-]"), "_") + ".png")

    fun save(url: String?, icon: Bitmap) {
        val ctx = Host.appCtx
        val host = hostOf(url ?: return)
        if (host.isEmpty()) return
        Thread {
            try {
                val s = if (icon.width > 96) Bitmap.createScaledBitmap(icon, 96, 96 * icon.height / icon.width.coerceAtLeast(1), true) else icon
                file(ctx, host).outputStream().use { s.compress(Bitmap.CompressFormat.PNG, 100, it) }
                mem.put(host, s)
            } catch (_: Throwable) {}
        }.start()
    }

    suspend fun get(ctx: Context, host: String): Bitmap? = withContext(Dispatchers.IO) {
        mem.get(host)?.let { return@withContext it }
        val f = file(ctx, host)
        try { if (f.exists()) BitmapFactory.decodeFile(f.path)?.let { mem.put(host, it); return@withContext it } } catch (_: Throwable) {}
        // Henüz kaydedilmemişse, sitenin kendi /favicon.ico dosyasını dene (zaten ziyaret ettiğin siteye istek)
        try {
            client.newCall(Request.Builder().url("https://$host/favicon.ico").build()).execute().use { r ->
                if (r.isSuccessful) {
                    val b = r.body?.bytes()
                    val bmp = b?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                    if (bmp != null && bmp.width >= 16) { f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }; mem.put(host, bmp); return@withContext bmp }
                }
            }
        } catch (_: Throwable) {}
        null
    }

    fun clear(ctx: Context) { try { dir(ctx).listFiles()?.forEach { it.delete() }; mem.evictAll() } catch (_: Throwable) {} }
}

data class TopSite(val host: String, val url: String)

private val SEARCH_HOSTS = setOf(
    "google.com", "google.com.tr", "bing.com", "duckduckgo.com", "search.brave.com", "yandex.com", "yandex.com.tr", "yandex.ru",
    "ya.ru", "ecosia.org", "startpage.com", "search.yahoo.com", "yahoo.com", "lens.google.com", "images.google.com"
)

/** Geçmişte en çok ziyaret edilen siteler; arama motoru sayfaları dışarıda tutulur. */
fun topSites(limit: Int = 10): List<TopSite> {
    val count = HashMap<String, Int>()
    val first = HashMap<String, String>()
    for (h in Store.history) {
        val host = hostOf(h.url)
        if (host.isEmpty() || host in SEARCH_HOSTS || host.startsWith("google.") && host.count { it == '.' } <= 2) continue
        count[host] = (count[host] ?: 0) + 1
        if (host !in first) first[host] = h.url
    }
    return count.entries.sortedByDescending { it.value }.take(limit).map { e ->
        val scheme = android.net.Uri.parse(first[e.key] ?: "").scheme ?: "https"
        TopSite(e.key, "$scheme://${e.key}/")
    }
}
