package com.tuff.browser

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import android.webkit.WebView
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicLongArray
import java.util.concurrent.atomic.AtomicReference

/** İndirme isteği. kind: 0 http(s), 1 blob:, 2 data: */
class DlReq(val url: String, val ua: String?, val referer: String?, val mime: String?, val cd: String?, val incognito: Boolean, val kind: Int = 0)
class Probe(val total: Long, val resumable: Boolean, val name: String?, val mime: String?, val etag: String?)
class DlPrompt(val req: DlReq, val name: String, val wv: WebView?)

enum class DlStatus { QUEUED, RUNNING, PAUSED, DONE, FAILED, CANCELED }

class DlTask(val id: Long, val url: String, name: String, var mime: String?, val ua: String?, val referer: String?, val incognito: Boolean, val kind: Int, var connections: Int) {
    var name by mutableStateOf(name)
    var status by mutableStateOf(DlStatus.QUEUED)
    var total by mutableLongStateOf(-1L)
    var done by mutableLongStateOf(0L)
    var speed by mutableLongStateOf(0L)
    var error by mutableStateOf("")
    var resumable by mutableStateOf(false)
    var uri by mutableStateOf<String?>(null)
    var ts: Long = System.currentTimeMillis()
    var etag: String? = null
    var chunkSize = 0L
    var chunkDone = AtomicLongArray(0)
    val doneAtomic = AtomicLong(0)
    var lastDone = 0L
    @Volatile var stop = false
    @Volatile var cancelReq = false
    @Volatile var active = false
    val calls = CopyOnWriteArrayList<Call>()
}

/**
 * Kendi indirme yöneticimiz (IDM benzeri): dosyayı parçalara bölüp birden çok bağlantıyla paralel indirir,
 * duraklatılabilir ve kaldığı yerden devam eder; blob:/data: indirmelerini de destekler.
 */
object Downloader {
    const val NID = 4711
    private const val CH = "downloads"
    val items = mutableStateListOf<DlTask>()
    private lateinit var app: Context
    private val pool = Executors.newCachedThreadPool()
    private val ids = AtomicLong(System.currentTimeMillis())
    private val client = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()
    private val blobs = ConcurrentHashMap<Long, RandomAccessFile>()
    @Volatile private var svcOn = false
    val bridge = Bridge()

    fun init(c: Context) {
        app = c.applicationContext
        try {
            val ch = NotificationChannel(CH, tx("İndirmeler", "Downloads"), NotificationManager.IMPORTANCE_LOW)
            (app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        } catch (_: Throwable) {}
        load()
        Thread {
            var tick = 0
            while (true) {
                try { Thread.sleep(500) } catch (_: InterruptedException) {}
                try { tickOnce(tick++) } catch (_: Throwable) {}
            }
        }.apply { isDaemon = true; start() }
    }

    private fun tx(a: String, b: String): String = com.tuff.browser.t(a, b)

    private fun dlDir() = File(app.filesDir, "dl").also { it.mkdirs() }
    private fun part(t: DlTask) = File(dlDir(), "${t.id}.part")

    fun sanitize(n: String): String = n.replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001f]"), "_").trim().ifBlank { "download" }.take(120)

    fun guessName(r: DlReq): String {
        val u = if (r.kind == 0) r.url else "https://download.local/download"
        return sanitize(URLUtil.guessFileName(u, r.cd, r.mime))
    }

    fun humanSize(b: Long): String = when {
        b >= 1L shl 30 -> String.format("%.2f GB", b / (1L shl 30).toDouble())
        b >= 1L shl 20 -> String.format("%.1f MB", b / (1L shl 20).toDouble())
        b >= 1L shl 10 -> String.format("%.0f KB", b / 1024.0)
        else -> "$b B"
    }

    // ------------------------------------------------------------------ ağ yardımcıları

    private fun build(url: String, ua: String?, referer: String?): Request.Builder {
        val b = Request.Builder().url(url)
        if (!ua.isNullOrBlank()) b.header("User-Agent", ua)
        try { CookieManager.getInstance().getCookie(url)?.let { if (it.isNotBlank()) b.header("Cookie", it) } } catch (_: Throwable) {}
        if (!referer.isNullOrBlank()) b.header("Referer", referer)
        if (Store.gpc) { b.header("Sec-GPC", "1"); b.header("DNT", "1") }
        return b
    }

    /** Boyut, aralık (Range) desteği ve dosya adı için sunucuyu yoklar. Arka plan iş parçacığında çağrılır. */
    fun probe(r: DlReq): Probe? {
        if (r.kind != 0) return null
        return try {
            client.newCall(build(r.url, r.ua, r.referer).header("Range", "bytes=0-0").build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val cr = resp.header("Content-Range")
                val partial = resp.code == 206 && cr != null
                val total = if (partial) (cr!!.substringAfter('/').toLongOrNull() ?: -1L) else (resp.header("Content-Length")?.toLongOrNull() ?: -1L)
                val mime = resp.header("Content-Type")?.substringBefore(';')?.trim()
                val name = sanitize(URLUtil.guessFileName(resp.request.url.toString(), resp.header("Content-Disposition"), mime ?: r.mime))
                val tag = resp.header("ETag")?.takeIf { !it.startsWith("W/") } ?: resp.header("Last-Modified")
                Probe(total, partial && total > 0, name, mime, tag)
            }
        } catch (_: Throwable) { null }
    }

    // ------------------------------------------------------------------ başlatma

    fun begin(r: DlReq, name: String, wv: WebView?, p: Probe?) {
        fun go() {
            when (r.kind) {
                0 -> start(r, name, p)
                1 -> if (wv != null) startBlob(wv, r, name)
                2 -> startData(r, name)
            }
            Toast.makeText(app, tx("İndirme başladı: ", "Download started: ") + name, Toast.LENGTH_SHORT).show()
        }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            Host.requestPermissions?.invoke(arrayOf(Manifest.permission.POST_NOTIFICATIONS)) {}
        if (Build.VERSION.SDK_INT <= 28) {
            val rp = Host.requestPermissions
            if (rp != null) rp(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE)) { ok -> if (ok) go() } else go()
        } else go()
    }

    private fun newTask(r: DlReq, name: String, mime: String?): DlTask {
        val t = DlTask(ids.incrementAndGet(), if (r.kind == 0) r.url else "", sanitize(name), mime ?: r.mime, r.ua, r.referer, r.incognito, r.kind, Store.dlConnections.coerceIn(1, 16))
        items.add(0, t)
        return t
    }

    private fun start(r: DlReq, name: String, p: Probe?) {
        val t = newTask(r, name, p?.mime)
        if (p != null) { t.total = p.total; t.resumable = p.resumable; t.etag = p.etag }
        pool.execute { run(t) }
    }

    private fun startData(r: DlReq, name: String) {
        val t = newTask(r, name, null)
        pool.execute {
            t.active = true
            try {
                t.status = DlStatus.RUNNING
                val head = r.url.substringBefore(',')
                val body = r.url.substringAfter(',')
                val bytes = if (head.contains(";base64")) android.util.Base64.decode(body, android.util.Base64.DEFAULT) else Uri.decode(body).toByteArray()
                if (t.mime.isNullOrBlank()) t.mime = head.removePrefix("data:").substringBefore(';').ifBlank { null }
                part(t).writeBytes(bytes)
                t.total = bytes.size.toLong(); t.doneAtomic.set(t.total)
                finish(t)
            } catch (e: Throwable) { failTask(t, e.message ?: "error") } finally { t.active = false }
        }
    }

    private fun startBlob(wv: WebView, r: DlReq, name: String) {
        val t = newTask(r, name, null)
        t.status = DlStatus.RUNNING
        val js = "(function(id,url){fetch(url).then(function(r){return r.blob()}).then(function(b){" +
            "__tuffDl.begin(id,b.size,b.type||'');var CH=1048576,pos=0;" +
            "function next(){if(pos>=b.size){__tuffDl.end(id);return}" +
            "var fr=new FileReader();fr.onload=function(){var s=fr.result;if(__tuffDl.chunk(id,s.substring(s.indexOf(',')+1))===false)return;pos+=CH;next()};" +
            "fr.onerror=function(){__tuffDl.fail(id,'read')};fr.readAsDataURL(b.slice(pos,pos+CH))}next()})" +
            ".catch(function(e){__tuffDl.fail(id,String(e))})})(" + JSONObject.quote(t.id.toString()) + "," + JSONObject.quote(r.url) + ");"
        wv.evaluateJavascript(js, null)
    }

    /** Sayfadaki JS'in blob içeriğini parça parça teslim ettiği köprü. */
    class Bridge {
        private fun task(id: String) = items.firstOrNull { it.id.toString() == id }
        @JavascriptInterface fun begin(id: String, size: Double, mime: String) {
            val t = task(id) ?: return
            t.total = size.toLong()
            if (t.mime.isNullOrBlank() && mime.isNotBlank()) t.mime = mime
            try { blobs[t.id] = RandomAccessFile(part(t), "rw").also { it.setLength(0) } } catch (e: Throwable) { failTask(t, e.message ?: "io") }
        }
        @JavascriptInterface fun chunk(id: String, b64: String): Boolean {
            val t = task(id) ?: return false
            val raf = blobs[t.id] ?: return false
            if (t.stop) { closeBlob(t); return false }
            return try {
                val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
                raf.write(bytes); t.doneAtomic.addAndGet(bytes.size.toLong()); true
            } catch (e: Throwable) { failTask(t, e.message ?: "io"); false }
        }
        @JavascriptInterface fun end(id: String) {
            val t = task(id) ?: return
            closeBlob(t)
            pool.execute { t.active = true; try { finish(t) } finally { t.active = false } }
        }
        @JavascriptInterface fun fail(id: String, msg: String) { val t = task(id) ?: return; closeBlob(t); failTask(t, msg) }
    }
    private fun closeBlob(t: DlTask) { try { blobs.remove(t.id)?.close() } catch (_: Throwable) {} }

    // ------------------------------------------------------------------ http indirme

    private fun run(t: DlTask) {
        while (t.active) { try { Thread.sleep(100) } catch (_: InterruptedException) {} }
        t.active = true
        t.stop = false; t.cancelReq = false; t.error = ""
        t.status = DlStatus.RUNNING
        try {
            if (t.total <= 0 && !t.resumable) {
                probe(DlReq(t.url, t.ua, t.referer, t.mime, null, t.incognito))?.let { p -> t.total = p.total; t.resumable = p.resumable; t.etag = p.etag }
            }
            val err = if (t.resumable && t.total > 0) runChunks(t) else runSingle(t)
            when {
                t.stop -> {}
                err != null -> failTask(t, err)
                t.total > 0 && t.doneAtomic.get() < t.total -> failTask(t, tx("Eksik indirildi", "Incomplete"))
                else -> finish(t)
            }
        } catch (e: Throwable) {
            if (!t.stop) failTask(t, e.message ?: "error")
        } finally {
            if (t.stop) {
                if (t.cancelReq) { t.status = DlStatus.CANCELED; cleanup(t); items.remove(t) } else t.status = DlStatus.PAUSED
                t.speed = 0
            }
            t.done = t.doneAtomic.get()
            t.active = false
            saveSoon()
        }
    }

    private fun chunkLen(t: DlTask, i: Int) = minOf(t.chunkSize, t.total - i * t.chunkSize)

    private fun runChunks(t: DlTask): String? {
        if (t.chunkDone.length() == 0 || t.chunkSize <= 0) {
            t.chunkSize = maxOf(512L * 1024, (t.total + t.connections * 8L - 1) / (t.connections * 8L))
            t.chunkDone = AtomicLongArray(((t.total + t.chunkSize - 1) / t.chunkSize).toInt())
        }
        var sum = 0L
        for (i in 0 until t.chunkDone.length()) sum += t.chunkDone.get(i)
        t.doneAtomic.set(sum)
        val pf = part(t)
        if (!pf.exists() || pf.length() != t.total) {
            // Ön dosya yoksa ya da boyutu tutmuyorsa baştan başla
            for (i in 0 until t.chunkDone.length()) t.chunkDone.set(i, 0)
            t.doneAtomic.set(0)
            RandomAccessFile(pf, "rw").use { it.setLength(t.total) }
        }
        val next = AtomicInteger(0)
        val err = AtomicReference<String?>(null)
        val n = minOf(t.connections, t.chunkDone.length()).coerceAtLeast(1)
        val fs = (0 until n).map { pool.submit { worker(t, next, err) } }
        fs.forEach { try { it.get() } catch (_: Throwable) {} }
        return err.get()
    }

    private fun worker(t: DlTask, next: AtomicInteger, err: AtomicReference<String?>) {
        val raf = try { RandomAccessFile(part(t), "rw") } catch (e: Throwable) { err.compareAndSet(null, e.message ?: "io"); return }
        raf.use {
            while (!t.stop && err.get() == null) {
                val i = next.getAndIncrement()
                if (i >= t.chunkDone.length()) break
                val size = chunkLen(t, i)
                if (t.chunkDone.get(i) >= size) continue
                var attempt = 0
                while (!t.stop) {
                    try { fetchChunk(t, raf, i, size); break }
                    catch (e: Throwable) {
                        if (t.stop) break
                        attempt++
                        if (attempt > 4) { err.compareAndSet(null, e.message ?: "network"); break }
                        try { Thread.sleep(800L * attempt) } catch (_: InterruptedException) {}
                    }
                }
            }
        }
    }

    private fun fetchChunk(t: DlTask, raf: RandomAccessFile, i: Int, size: Long) {
        val start = i * t.chunkSize + t.chunkDone.get(i)
        val end = i * t.chunkSize + size - 1
        val b = build(t.url, t.ua, t.referer).header("Range", "bytes=$start-$end")
        t.etag?.let { b.header("If-Range", it) }
        val call = client.newCall(b.build())
        t.calls.add(call)
        try {
            call.execute().use { resp ->
                if (resp.code != 206) throw IOException(if (resp.code == 200) tx("Dosya değişmiş", "File changed") else "HTTP ${resp.code}")
                val body = resp.body ?: throw IOException("empty")
                val buf = ByteArray(64 * 1024)
                raf.seek(start)
                body.byteStream().use { ins ->
                    while (true) {
                        if (t.stop) return
                        val n = ins.read(buf)
                        if (n < 0) break
                        raf.write(buf, 0, n)
                        t.chunkDone.addAndGet(i, n.toLong())
                        t.doneAtomic.addAndGet(n.toLong())
                    }
                }
                if (t.chunkDone.get(i) < size) throw IOException("short")
            }
        } finally { t.calls.remove(call) }
    }

    /** Sunucu aralık desteklemiyorsa tek akış; bu modda devam ettirme yok. */
    private fun runSingle(t: DlTask): String? {
        t.doneAtomic.set(0)
        val call = client.newCall(build(t.url, t.ua, t.referer).build())
        t.calls.add(call)
        try {
            call.execute().use { resp ->
                if (!resp.isSuccessful) return "HTTP ${resp.code}"
                val body = resp.body ?: return "empty"
                val len = body.contentLength()
                if (len > 0) t.total = len
                RandomAccessFile(part(t), "rw").use { raf ->
                    raf.setLength(0)
                    val buf = ByteArray(64 * 1024)
                    body.byteStream().use { ins ->
                        while (true) {
                            if (t.stop) return null
                            val n = ins.read(buf)
                            if (n < 0) break
                            raf.write(buf, 0, n)
                            t.doneAtomic.addAndGet(n.toLong())
                        }
                    }
                }
            }
        } catch (e: Throwable) { return if (t.stop) null else (e.message ?: "network") } finally { t.calls.remove(call) }
        if (t.total <= 0) t.total = t.doneAtomic.get()
        return null
    }

    // ------------------------------------------------------------------ bitirme

    private fun failTask(t: DlTask, msg: String) {
        t.error = msg; t.status = DlStatus.FAILED; t.speed = 0; t.done = t.doneAtomic.get()
        saveSoon(); notifyDone(t, false)
    }

    private fun cleanup(t: DlTask) { try { part(t).delete() } catch (_: Throwable) {} }

    /** Ön dosyayı herkese açık İndirilenler klasörüne taşır. */
    private fun finish(t: DlTask) {
        try {
            val pf = part(t)
            val mime = t.mime?.takeIf { it.isNotBlank() } ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(t.name.substringAfterLast('.', "")) ?: "application/octet-stream"
            if (Build.VERSION.SDK_INT >= 29) {
                val cv = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, t.name)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv) ?: throw IOException("MediaStore")
                app.contentResolver.openOutputStream(uri)!!.use { out -> pf.inputStream().use { it.copyTo(out, 256 * 1024) } }
                val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                app.contentResolver.update(uri, done, null, null)
                t.uri = uri.toString()
            } else {
                val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).also { it.mkdirs() }
                var f = File(dir, t.name)
                var n = 1
                val base = t.name.substringBeforeLast('.', t.name)
                val ext = t.name.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }
                while (f.exists()) { f = File(dir, "$base ($n)$ext"); n++ }
                pf.inputStream().use { ins -> f.outputStream().use { ins.copyTo(it, 256 * 1024) } }
                android.media.MediaScannerConnection.scanFile(app, arrayOf(f.path), null, null)
                t.uri = FileProvider.getUriForFile(app, app.packageName + ".files", f).toString()
            }
            cleanup(t)
            if (t.total <= 0) t.total = t.doneAtomic.get()
            t.done = t.total; t.speed = 0
            t.status = DlStatus.DONE
            saveSoon(); notifyDone(t, true)
        } catch (e: Throwable) { failTask(t, e.message ?: "save") }
    }

    // ------------------------------------------------------------------ kullanıcı eylemleri

    fun pause(t: DlTask) {
        if (t.status != DlStatus.RUNNING || !t.resumable) return
        t.stop = true
        t.calls.forEach { try { it.cancel() } catch (_: Throwable) {} }
    }

    fun resume(t: DlTask) {
        if (t.kind != 0 || (t.status != DlStatus.PAUSED && t.status != DlStatus.FAILED)) return
        t.status = DlStatus.QUEUED
        pool.execute { run(t) }
    }

    /** Çalışıyorsa durdurup siler; bittiyse yalnızca listeden çıkarır (dosya kalır). */
    fun cancel(t: DlTask) {
        if (t.status == DlStatus.RUNNING || t.status == DlStatus.QUEUED) {
            t.cancelReq = true; t.stop = true
            t.calls.forEach { try { it.cancel() } catch (_: Throwable) {} }
            if (t.kind == 1) { closeBlob(t); t.status = DlStatus.CANCELED; cleanup(t); items.remove(t); saveSoon() }
            else if (!t.active) { t.status = DlStatus.CANCELED; cleanup(t); items.remove(t); saveSoon() }
        } else { cleanup(t); items.remove(t); saveSoon() }
    }

    fun open(ctx: Context, t: DlTask) {
        val u = t.uri ?: return
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(u), t.mime ?: "*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) { Toast.makeText(ctx, tx("Bu dosyayı açacak uygulama yok", "No app can open this file"), Toast.LENGTH_SHORT).show() }
    }

    fun share(ctx: Context, t: DlTask) {
        val u = t.uri ?: return
        try {
            ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(t.mime ?: "*/*").putExtra(Intent.EXTRA_STREAM, Uri.parse(u)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {}
    }

    // ------------------------------------------------------------------ ilerleme, bildirim, kalıcılık

    private fun tickOnce(tick: Int) {
        var active = 0
        for (t in items.toList()) {
            if (t.status == DlStatus.RUNNING || t.status == DlStatus.QUEUED) {
                active++
                val d = t.doneAtomic.get()
                t.speed = (d - t.lastDone) * 2
                t.lastDone = d
                t.done = d
            } else if (t.incognito && Host.tabs.none { it.incognito } && t.status != DlStatus.RUNNING) {
                // Gizli sekmeler kapandıysa biten gizli indirmeler listeden de silinir
                items.remove(t)
            }
        }
        if (active > 0) {
            if (!svcOn) startService()
            try { (app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(NID, buildNotification()) } catch (_: Throwable) {}
            if (tick % 4 == 0) save()
        } else if (svcOn) stopService()
    }

    private fun startService() {
        try { svcOn = true; ContextCompat.startForegroundService(app, Intent(app, DownloadService::class.java)) } catch (_: Throwable) { svcOn = false }
    }
    private fun stopService() {
        svcOn = false
        try { app.stopService(Intent(app, DownloadService::class.java)) } catch (_: Throwable) {}
    }

    private fun openAppIntent(): PendingIntent =
        PendingIntent.getActivity(app, 0, Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)

    fun buildNotification(): Notification {
        val act = items.filter { it.status == DlStatus.RUNNING || it.status == DlStatus.QUEUED }
        val priv = act.isNotEmpty() && act.all { it.incognito }
        val title = when {
            priv -> tx("Gizli indirme", "Incognito download") + (if (act.size > 1) " (${act.size})" else "")
            act.size == 1 -> act[0].name
            else -> tx("${act.size} indirme", "${act.size} downloads")
        }
        val total = act.sumOf { it.total.coerceAtLeast(0) }
        val done = act.sumOf { it.done }
        val speed = act.sumOf { it.speed }
        val b = NotificationCompat.Builder(app, CH)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(if (speed > 0) humanSize(speed) + "/s" else "")
            .setOngoing(true).setOnlyAlertOnce(true).setContentIntent(openAppIntent())
        if (total > 0) b.setProgress(1000, (done * 1000 / total).toInt().coerceIn(0, 1000), false) else b.setProgress(0, 0, true)
        return b.build()
    }

    private fun notifyDone(t: DlTask, ok: Boolean) {
        try {
            val title = if (t.incognito) tx("Gizli indirme", "Incognito download") else t.name
            val n = NotificationCompat.Builder(app, CH)
                .setSmallIcon(if (ok) android.R.drawable.stat_sys_download_done else android.R.drawable.stat_notify_error)
                .setContentTitle(title)
                .setContentText(if (ok) tx("İndirme tamamlandı", "Download complete") else tx("İndirme başarısız", "Download failed") + (if (t.error.isNotBlank()) ": ${t.error}" else ""))
                .setAutoCancel(true).setContentIntent(openAppIntent()).build()
            (app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify((t.id % 100000).toInt() + 10, n)
        } catch (_: Throwable) {}
    }

    private fun saveSoon() { pool.execute { save() } }

    @Synchronized private fun save() {
        try {
            val arr = JSONArray()
            for (t in items.toList()) {
                if (t.incognito) continue
                if (t.kind != 0 && t.status != DlStatus.DONE) continue
                val o = JSONObject()
                o.put("id", t.id); o.put("url", t.url); o.put("name", t.name); o.put("mime", t.mime ?: "")
                o.put("ua", t.ua ?: ""); o.put("ref", t.referer ?: ""); o.put("kind", t.kind)
                o.put("status", t.status.name); o.put("total", t.total); o.put("done", t.doneAtomic.get().coerceAtLeast(t.done))
                o.put("res", t.resumable); o.put("etag", t.etag ?: ""); o.put("cs", t.chunkSize); o.put("ts", t.ts); o.put("uri", t.uri ?: "")
                val cd = JSONArray(); for (i in 0 until t.chunkDone.length()) cd.put(t.chunkDone.get(i)); o.put("cd", cd)
                arr.put(o)
            }
            val f = File(app.filesDir, "downloads.json")
            val tmp = File(app.filesDir, "downloads.json.tmp")
            tmp.writeText(arr.toString()); tmp.renameTo(f)
        } catch (_: Throwable) {}
    }

    private fun load() {
        try {
            val f = File(app.filesDir, "downloads.json")
            if (!f.exists()) return
            val arr = JSONArray(f.readText())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val t = DlTask(o.getLong("id"), o.optString("url"), o.optString("name"), o.optString("mime").ifBlank { null },
                    o.optString("ua").ifBlank { null }, o.optString("ref").ifBlank { null }, false, o.optInt("kind"), Store.dlConnections.coerceIn(1, 16))
                t.total = o.optLong("total", -1); t.resumable = o.optBoolean("res"); t.etag = o.optString("etag").ifBlank { null }
                t.chunkSize = o.optLong("cs"); t.ts = o.optLong("ts"); t.uri = o.optString("uri").ifBlank { null }
                val cd = o.optJSONArray("cd")
                if (cd != null && cd.length() > 0) t.chunkDone = AtomicLongArray(cd.length()).also { a -> for (k in 0 until cd.length()) a.set(k, cd.getLong(k)) }
                val st = try { DlStatus.valueOf(o.optString("status")) } catch (_: Throwable) { DlStatus.FAILED }
                t.status = when (st) { DlStatus.RUNNING, DlStatus.QUEUED -> DlStatus.PAUSED; else -> st }
                var d = o.optLong("done")
                if (t.status == DlStatus.PAUSED || t.status == DlStatus.FAILED) {
                    if (!part(t).exists()) { d = 0; for (k in 0 until t.chunkDone.length()) t.chunkDone.set(k, 0) }
                }
                t.doneAtomic.set(d); t.done = d; t.lastDone = d
                items.add(t)
            }
        } catch (_: Throwable) {}
    }
}
