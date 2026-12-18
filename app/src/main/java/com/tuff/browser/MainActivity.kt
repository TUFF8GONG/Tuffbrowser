package com.tuff.browser

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.CookieManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import okhttp3.MediaType.Companion.toMediaType
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {
    private var fileCb: ValueCallback<Array<Uri>>? = null
    private var permCb: ((Boolean) -> Unit)? = null

    private val fileLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val res = if (r.resultCode == Activity.RESULT_OK) WebChromeClient.FileChooserParams.parseResult(r.resultCode, r.data) else null
        fileCb?.onReceiveValue(res); fileCb = null
    }
    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { m ->
        permCb?.invoke(m.isNotEmpty() && m.values.all { it }); permCb = null
    }
    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val txt = r.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!txt.isNullOrBlank()) Host.open(txt)
    }
    private val lensPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) lensUpload(uri) }
    private val syncLauncher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        Sync.onConsentResult(this, r.data)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashLogger(applicationContext)
        enableEdgeToEdge()
        Store.init(applicationContext)
        Downloader.init(applicationContext)
        Host.appCtx = applicationContext
        Engine.load(applicationContext)
        if (Host.tabs.isEmpty()) Host.restore()

        Host.voiceSearch = {
            try {
                voiceLauncher.launch(android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM))
            } catch (_: Throwable) { android.widget.Toast.makeText(this, t("Sesli arama bu cihazda kullanılamıyor", "Voice search is not available on this device"), android.widget.Toast.LENGTH_SHORT).show() }
        }
        Host.lensSearch = {
            // 1) Google uygulaması varsa gerçek Lens'i aç; 2) yoksa görsel seç, Google'ın görsel arama adresine yükle
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("googleapp://lens")).setPackage("com.google.android.googlequicksearchbox"))
            } catch (_: Throwable) {
                try { lensPicker.launch("image/*") } catch (_: Throwable) { Host.open("https://lens.google.com/") }
            }
        }
        Host.fileChooser = { cb, params ->
            fileCb?.onReceiveValue(null)
            fileCb = cb
            try { fileLauncher.launch(params.createIntent()) } catch (_: Throwable) { fileCb?.onReceiveValue(null); fileCb = null }
        }
        Host.requestPermissions = { perms, cb ->
            permCb = cb
            permLauncher.launch(perms)
        }

        setContent {
            androidx.compose.runtime.LaunchedEffect(Host.customView) { applyImmersive(Host.customView != null) }
            BrowserScreen(onSync = { startSync() })
        }
        handleIntent(intent)
    }

    /** Seçilen görseli küçültüp Google'a yükler; dönen sonuç adresini sekmede açar. */
    private fun lensUpload(uri: Uri) {
        android.widget.Toast.makeText(this, t("Görsel aranıyor…", "Searching image…"), android.widget.Toast.LENGTH_SHORT).show()
        Thread {
            var target: String? = null
            try {
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw java.io.IOException("empty")
                val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
                var ss = 1
                while (o.outWidth / ss > 1600 || o.outHeight / ss > 1600) ss *= 2
                val bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, android.graphics.BitmapFactory.Options().apply { inSampleSize = ss })
                val out = java.io.ByteArrayOutputStream()
                bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, out)
                val body = okhttp3.MultipartBody.Builder().setType(okhttp3.MultipartBody.FORM)
                    .addFormDataPart("encoded_image", "image.jpg", okhttp3.RequestBody.create("image/jpeg".toMediaType(), out.toByteArray()))
                    .addFormDataPart("image_content", "").build()
                val client = okhttp3.OkHttpClient.Builder().followRedirects(false).callTimeout(20, java.util.concurrent.TimeUnit.SECONDS).build()
                val resp = client.newCall(okhttp3.Request.Builder().url("https://www.google.com/searchbyimage/upload").post(body)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36").build()).execute()
                target = resp.header("Location")?.takeIf { resp.code in 300..399 }
                resp.close()
            } catch (_: Throwable) {}
            runOnUiThread {
                if (target != null) Host.open(target, true)
                else { android.widget.Toast.makeText(this, t("Lens araması başlatılamadı", "Couldn't start Lens search"), android.widget.Toast.LENGTH_LONG).show(); Host.open("https://lens.google.com/") }
            }
        }.start()
    }

    private fun applyImmersive(on: Boolean) {
        val c = WindowInsetsControllerCompat(window, window.decorView)
        if (on) { c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE; c.hide(WindowInsetsCompat.Type.systemBars()) }
        else c.show(WindowInsetsCompat.Type.systemBars())
        WindowCompat.setDecorFitsSystemWindows(window, false)
    }

    private fun startSync() {
        Store.syncOn = true; Store.savePrefs()
        Sync.run(this) { pi ->
            try { syncLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(pi.intentSender).build()) }
            catch (e: Throwable) { Sync.status.value = t("Giriş penceresi açılamadı", "Couldn't open sign-in") }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(i: Intent?) {
        if (i == null) return
        when (i.action) {
            Intent.ACTION_VIEW -> i.data?.toString()?.let { Host.open(it, true) }
            Intent.ACTION_WEB_SEARCH -> i.getStringExtra("query")?.let { Host.open(it, true) }
        }
        i.action = null
    }

    override fun onResume() { super.onResume(); Host.current?.webView?.onResume(); Host.current?.webView?.resumeTimers() }
    override fun onPause() {
        Host.current?.webView?.onPause()
        CookieManager.getInstance().flush()
        Host.save()
        super.onPause()
    }
    override fun onStop() { Host.save(); super.onStop() }
    override fun onDestroy() {
        if (isFinishing && Store.clearOnExit) Privacy.wipe(true)
        super.onDestroy()
    }
}


/** Çökme olursa yığın izini dosyaya yazar; uygulama yeniden açılınca ekranda gösterilir. */
fun installCrashLogger(c: android.content.Context) {
    val old = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { th, e ->
        try {
            val sw = java.io.StringWriter(); e.printStackTrace(java.io.PrintWriter(sw))
            java.io.File(c.filesDir, "crash.txt").writeText("TuffBrowser ${android.os.Build.MODEL} Android ${android.os.Build.VERSION.SDK_INT}\n${th.name}\n$sw".take(6000))
        } catch (_: Throwable) {}
        old?.uncaughtException(th, e)
    }
}

fun takeCrash(c: android.content.Context): String? = try {
    val f = java.io.File(c.filesDir, "crash.txt")
    if (f.exists()) f.readText().also { f.delete() } else null
} catch (_: Throwable) { null }
