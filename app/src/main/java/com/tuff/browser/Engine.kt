package com.tuff.browser

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** WebView motoru (Chromium) bilgisi ve güncellik denetimi. Motor, "Android System WebView" paketiyle Play Store'dan güncellenir. */
object Engine {
    class Info(val pkg: String, val version: String, val major: Int)
    var info: Info? = null
    var latestMajor by androidx.compose.runtime.mutableStateOf(0)
    /** Kullanıcının "gizle" dediği en son sürüm; yeni bir Chrome sürümü çıkana kadar uyarı gelmez */
    var dismissedMajor by androidx.compose.runtime.mutableStateOf(0)
    /** Chrome kararlı sürümü kademeli dağıtılır; Play Store'a 2-3 sürüm geç ulaşabilir. Bu yüzden 3+ sürüm gerideyse uyarırız. */
    val outdated: Boolean get() { val i = info ?: return false; return latestMajor > 0 && i.major > 0 && i.major < latestMajor - 2 && dismissedMajor != latestMajor }

    fun dismiss(ctx: Context) {
        dismissedMajor = latestMajor
        ctx.getSharedPreferences("prefs", Context.MODE_PRIVATE).edit().putInt("engDismiss", latestMajor).apply()
    }

    fun load(ctx: Context) {
        try {
            val p = WebView.getCurrentWebViewPackage()
            if (p != null) {
                val v = p.versionName ?: ""
                info = Info(p.packageName, v, v.substringBefore('.').toIntOrNull() ?: 0)
            }
        } catch (_: Throwable) {}
        val prefs = ctx.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val last = prefs.getLong("engCheck", 0L)
        latestMajor = prefs.getInt("engLatest", 0)
        dismissedMajor = prefs.getInt("engDismiss", 0)
        if (System.currentTimeMillis() - last < 12L * 3600 * 1000) return
        Thread {
            try {
                val c = OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build()
                val r = c.newCall(Request.Builder().url("https://versionhistory.googleapis.com/v1/chrome/platforms/android/channels/stable/versions?pageSize=1&orderBy=version%20desc").build()).execute()
                val body = r.body?.string() ?: ""
                val ver = JSONObject(body).getJSONArray("versions").getJSONObject(0).getString("version")
                val major = ver.substringBefore('.').toInt()
                Handler(Looper.getMainLooper()).post {
                    latestMajor = major
                    prefs.edit().putLong("engCheck", System.currentTimeMillis()).putInt("engLatest", major).apply()
                }
            } catch (_: Throwable) {}
        }.start()
    }

    /** WebView paketinin Play Store sayfasını açar (güncelleme için). */
    fun openStore(ctx: Context) {
        val pkg = info?.pkg ?: "com.google.android.webview"
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {
            try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) {}
        }
    }
}
