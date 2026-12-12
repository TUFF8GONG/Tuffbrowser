package com.tuff.browser

import android.app.Activity
import android.app.PendingIntent
import android.os.Handler
import android.os.Looper
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Yer imi senkronu: kullanıcının kendi Google Drive'ında gizli "uygulama verisi" klasörüne (drive.appdata) tek bir JSON dosyası yazılır.
 * Chrome'un kendi senkronu üçüncü taraf uygulamalara açık olmadığı için kendi biçimimiz kullanılır.
 * Kurulum: Google Cloud'da Drive API açık, "Android" türünde OAuth istemcisi (paket com.tuff.browser + imza SHA-1) tanımlı olmalı.
 */
object Sync {
    private const val FILE = "tuffbrowser-bookmarks.json"
    private val http = OkHttpClient.Builder().callTimeout(30, TimeUnit.SECONDS).build()
    private val main = Handler(Looper.getMainLooper())
    var status = androidx.compose.runtime.mutableStateOf("")

    /** Önce yetki alınır; izin ekranı gerekirse pendingIntent döner, yoksa doğrudan senkron çalışır. */
    fun run(activity: Activity, needConsent: (PendingIntent) -> Unit) {
        status.value = t("Bağlanılıyor…", "Connecting…")
        val req = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope("https://www.googleapis.com/auth/drive.appdata")))
            .build()
        Identity.getAuthorizationClient(activity).authorize(req)
            .addOnSuccessListener { r ->
                val pi = r.pendingIntent
                if (r.hasResolution() && pi != null) needConsent(pi)
                else if (r.accessToken != null) upload(r.accessToken!!)
                else status.value = t("Yetki alınamadı", "Authorization failed")
            }
            .addOnFailureListener { e -> status.value = t("Giriş başarısız: ", "Sign-in failed: ") + (e.message ?: "") }
    }

    /** İzin ekranından dönen sonucu işler. */
    fun onConsentResult(activity: Activity, data: android.content.Intent?) {
        try {
            val r = Identity.getAuthorizationClient(activity).getAuthorizationResultFromIntent(data)
            val tok = r.accessToken
            if (tok != null) upload(tok) else status.value = t("Yetki alınamadı", "Authorization failed")
        } catch (e: Throwable) { status.value = t("Giriş iptal edildi", "Sign-in cancelled") }
    }

    private fun upload(token: String) {
        status.value = t("Eşitleniyor…", "Syncing…")
        Thread {
            val msg = try {
                val id = findFile(token)
                val remote = if (id != null) parse(download(token, id)) else emptyList()
                val merged = Store.mergeBookmarks(remote)
                val body = serialize(merged)
                if (id == null) create(token, body) else update(token, id, body)
                Store.lastSync = System.currentTimeMillis(); Store.savePrefs()
                t("Eşitlendi (", "Synced (") + merged.count { !it.deleted } + t(" yer imi)", " bookmarks)")
            } catch (e: Throwable) { t("Eşitleme hatası: ", "Sync error: ") + (e.message ?: e.javaClass.simpleName) }
            main.post { status.value = msg }
        }.start()
    }

    private fun auth(token: String) = "Bearer $token"
    private fun findFile(token: String): String? {
        val url = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=" +
            java.net.URLEncoder.encode("name='$FILE'", "UTF-8") + "&fields=files(id)"
        http.newCall(Request.Builder().url(url).header("Authorization", auth(token)).build()).execute().use { r ->
            if (!r.isSuccessful) throw RuntimeException("Drive ${r.code}")
            val a = JSONObject(r.body?.string() ?: "{}").optJSONArray("files") ?: return null
            return if (a.length() > 0) a.getJSONObject(0).getString("id") else null
        }
    }
    private fun download(token: String, id: String): String {
        http.newCall(Request.Builder().url("https://www.googleapis.com/drive/v3/files/$id?alt=media").header("Authorization", auth(token)).build()).execute().use { r ->
            if (!r.isSuccessful) throw RuntimeException("Drive ${r.code}")
            return r.body?.string() ?: "[]"
        }
    }
    private fun create(token: String, json: String) {
        val meta = JSONObject().put("name", FILE).put("parents", JSONArray().put("appDataFolder")).toString()
        val body = MultipartBody.Builder().setType("multipart/related".toMediaType())
            .addPart(meta.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .addPart(json.toRequestBody("application/json".toMediaType())).build()
        http.newCall(Request.Builder().url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
            .header("Authorization", auth(token)).post(body).build()).execute().use { if (!it.isSuccessful) throw RuntimeException("Drive ${it.code}") }
    }
    private fun update(token: String, id: String, json: String) {
        http.newCall(Request.Builder().url("https://www.googleapis.com/upload/drive/v3/files/$id?uploadType=media")
            .header("Authorization", auth(token)).patch(json.toRequestBody("application/json".toMediaType())).build()).execute()
            .use { if (!it.isSuccessful) throw RuntimeException("Drive ${it.code}") }
    }
    private fun serialize(l: List<Bookmark>): String {
        val a = JSONArray()
        for (b in l) a.put(JSONObject().put("id", b.id).put("title", b.title).put("url", b.url).put("ts", b.ts).put("del", b.deleted))
        return a.toString()
    }
    private fun parse(s: String): List<Bookmark> {
        val a = JSONArray(s)
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Bookmark(o.getString("id"), o.optString("title"), o.getString("url"), o.optLong("ts"), o.optBoolean("del"))
        }
    }
}
