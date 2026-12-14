package com.deve.os

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.webkit.JavascriptInterface
import android.webkit.WebView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var listenFlag = false
    private var fileCb: android.webkit.ValueCallback<Array<android.net.Uri>>? = null
    private var sr: android.speech.SpeechRecognizer? = null
    private var hfOn = false
    private var pendingHf = false
    private var speakingNow = false
    private val hfHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private val SERVER = "http://127.0.0.1:8080/v1/chat/completions"
    private var blockedCount = 0
    // The page is served from DEVE's own origin and may only talk to native code. Nothing else loads.
    private val CSP = "default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data:; " +
        "connect-src 'none'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) {
            if (it == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                    override fun onStart(id: String?) { speakingNow = true; runOnUiThread { sr?.cancel() }; call("onSpeakStart") }
                    override fun onDone(id: String?) { speakingNow = false; runOnUiThread { hfRestart(500) }; call("onSpeakEnd") }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) { speakingNow = false; runOnUiThread { hfRestart(500) }; call("onSpeakEnd") }
                })
            }
        }
        window.setFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE, android.view.WindowManager.LayoutParams.FLAG_SECURE)
        web = WebView(this)
        web.settings.allowFileAccess = false
        web.settings.allowContentAccess = false
        @Suppress("DEPRECATION") run {
            web.settings.allowFileAccessFromFileURLs = false
            web.settings.allowUniversalAccessFromFileURLs = false
        }
        web.settings.javaScriptCanOpenWindowsAutomatically = false
        web.settings.setSupportMultipleWindows(false)
        web.settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
        web.settings.setGeolocationEnabled(false)
        WebView.setWebContentsDebuggingEnabled(false)
        web.webViewClient = object : android.webkit.WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView?, r: android.webkit.WebResourceRequest?): Boolean = true

            // App firewall: only DEVE's own page is served. Every other request is refused and counted.
            override fun shouldInterceptRequest(v: WebView?, r: android.webkit.WebResourceRequest?): android.webkit.WebResourceResponse? {
                val u = r?.url
                if (u != null && u.scheme == "https" && u.host == "deve.local" && (u.path == "/" || u.path == "/index.html")) {
                    return android.webkit.WebResourceResponse("text/html", "utf-8", 200, "OK",
                        mapOf("Content-Security-Policy" to CSP, "X-Content-Type-Options" to "nosniff", "Referrer-Policy" to "no-referrer"),
                        assets.open("index.html"))
                }
                if (u?.path != "/favicon.ico") blockedCount++
                return android.webkit.WebResourceResponse("text/plain", "utf-8", 403, "Blocked", mapOf(), java.io.ByteArrayInputStream(ByteArray(0)))
            }
        }
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        // Lets the statement-import screen open the phone's file picker. Only runs when you tap "Choose file".
        web.webChromeClient = object : android.webkit.WebChromeClient() {
            override fun onShowFileChooser(w: WebView?, cb: android.webkit.ValueCallback<Array<android.net.Uri>>?,
                                           params: android.webkit.WebChromeClient.FileChooserParams?): Boolean {
                fileCb?.onReceiveValue(null)
                fileCb = cb
                return try {
                    startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES,
                            arrayOf("text/csv", "text/plain", "text/comma-separated-values", "application/vnd.ms-excel", "application/x-ofx", "application/octet-stream")), 31)
                    true
                } catch (e: Exception) { fileCb = null; false }
            }
        }
        web.addJavascriptInterface(Bridge(), "Android")
        web.loadUrl("https://deve.local/index.html")
        setContentView(web)
        goImmersive()
        if (intent?.getBooleanExtra("listen", false) == true) listenFlag = true
    }

    override fun onNewIntent(i: Intent?) {
        super.onNewIntent(i)
        setIntent(i)
        if (i?.getBooleanExtra("listen", false) == true) listenFlag = true
    }

    @Suppress("DEPRECATION")
    private fun goImmersive() {
        window.decorView.systemUiVisibility = (android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
            or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goImmersive()
    }

    private fun jsBool(fn: String, v: Boolean) = runOnUiThread {
        web.evaluateJavascript("window.$fn && window.$fn($v)", null)
    }

    private fun call(fn: String) = runOnUiThread {
        web.evaluateJavascript("window.$fn && window.$fn()", null)
    }

    private fun js(fn: String, text: String) = runOnUiThread {
        web.evaluateJavascript("window.$fn(${JSONObject.quote(text)})", null)
    }

    inner class Bridge {
        @JavascriptInterface fun speak(text: String) { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "deve") }

        @JavascriptInterface fun getApps(): String {
            val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val arr = org.json.JSONArray()
            for (r in packageManager.queryIntentActivities(i, 0)) {
                if (r.activityInfo.packageName == packageName) continue
                arr.put(JSONObject().put("n", r.loadLabel(packageManager).toString()).put("p", r.activityInfo.packageName))
            }
            return arr.toString()
        }

        @JavascriptInterface fun launch(pkg: String) {
            packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
        }

        @JavascriptInterface fun hasBiometric(): Boolean = try {
            android.os.Build.VERSION.SDK_INT >= 29 &&
                getSystemService(android.hardware.biometrics.BiometricManager::class.java).canAuthenticate() ==
                android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS
        } catch (e: Exception) { false }

        @JavascriptInterface fun biometric() {
            if (android.os.Build.VERSION.SDK_INT < 29) { jsBool("onBio", false); return }
            runOnUiThread {
                try {
                    val ex = mainExecutor
                    val bp = android.hardware.biometrics.BiometricPrompt.Builder(this@MainActivity)
                        .setTitle("Unlock DEVE")
                        .setNegativeButton("Use PIN", ex) { _, _ -> jsBool("onBio", false) }
                        .build()
                    bp.authenticate(android.os.CancellationSignal(), ex,
                        object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(r: android.hardware.biometrics.BiometricPrompt.AuthenticationResult?) { jsBool("onBio", true) }
                            override fun onAuthenticationError(code: Int, msg: CharSequence?) { jsBool("onBio", false) }
                        })
                } catch (e: Exception) { jsBool("onBio", false) }
            }
        }

        @JavascriptInterface fun getSystem(): String {
            val bi = registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val lvl = bi?.getIntExtra("level", 0) ?: 0
            val sc = bi?.getIntExtra("scale", 100) ?: 100
            val st = bi?.getIntExtra("status", 0) ?: 0
            val mi = android.app.ActivityManager.MemoryInfo()
            (getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager).getMemoryInfo(mi)
            val fs = android.os.StatFs(android.os.Environment.getDataDirectory().path)
            val sT = fs.totalBytes
            val sF = fs.availableBytes
            return JSONObject().put("bat", lvl * 100 / sc).put("chg", st == 2 || st == 5)
                .put("ram", ((mi.totalMem - mi.availMem) * 100 / mi.totalMem).toInt())
                .put("ramT", Math.round(mi.totalMem / 1.0e8) / 10.0)
                .put("sto", ((sT - sF) * 100 / sT).toInt()).put("stoT", Math.round(sT / 1.0e9))
                .put("model", android.os.Build.MODEL).put("os", android.os.Build.VERSION.RELEASE).toString()
        }

        @JavascriptInterface fun getNotifs(): String = DeveNotifService.snapshot()
        @JavascriptInterface fun notifAccess(): Boolean =
            (android.provider.Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: "").contains(packageName)
        @JavascriptInterface fun openNotifAccess() {
            startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }

        @JavascriptInterface fun torch(on: Boolean) {
            try {
                val cm = getSystemService(CAMERA_SERVICE) as android.hardware.camera2.CameraManager
                val id = cm.cameraIdList.firstOrNull {
                    cm.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                }
                if (id != null) cm.setTorchMode(id, on)
            } catch (e: Exception) { }
        }

        @JavascriptInterface fun vol(d: Int) {
            val am = getSystemService(AUDIO_SERVICE) as android.media.AudioManager
            am.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC,
                if (d > 0) android.media.AudioManager.ADJUST_RAISE else android.media.AudioManager.ADJUST_LOWER,
                android.media.AudioManager.FLAG_SHOW_UI)
        }

        @JavascriptInterface fun haptic() {
            runOnUiThread { web.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP) }
        }
        @JavascriptInterface fun stopSpeak() { tts?.stop() }
        @JavascriptInterface fun accent(hex: String) {
            try { FloatOrbService.setAccent(android.graphics.Color.parseColor(hex)) } catch (e: Exception) { }
        }
        @JavascriptInterface fun takeListen(): Boolean { val v = listenFlag; listenFlag = false; return v }
        @JavascriptInterface fun floatOrb(on: Boolean): String {
            if (!on) { stopService(Intent(this@MainActivity, FloatOrbService::class.java)); return "ok" }
            if (!android.provider.Settings.canDrawOverlays(this@MainActivity)) {
                startActivity(Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:$packageName")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return "perm"
            }
            startForegroundService(Intent(this@MainActivity, FloatOrbService::class.java))
            return "ok"
        }

        @JavascriptInterface fun handsFree(on: Boolean): String {
            if (!on) { runOnUiThread { hfStop() }; return "ok" }
            if (!android.speech.SpeechRecognizer.isRecognitionAvailable(this@MainActivity)) return "unsupported"
            if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                pendingHf = true
                requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 9)
                return "perm"
            }
            runOnUiThread { hfOn = true; hfStart() }
            return "ok"
        }

        @JavascriptInterface fun timerNative(sec: Int) {
            if (android.os.Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 10)
            }
            val am = getSystemService(ALARM_SERVICE) as android.app.AlarmManager
            val flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            val fire = android.app.PendingIntent.getBroadcast(this@MainActivity, 5, Intent(this@MainActivity, TimerReceiver::class.java), flags)
            val show = android.app.PendingIntent.getActivity(this@MainActivity, 6, Intent(this@MainActivity, MainActivity::class.java), flags)
            am.setAlarmClock(android.app.AlarmManager.AlarmClockInfo(System.currentTimeMillis() + sec * 1000L, show), fire)
        }

        @JavascriptInterface fun cancelTimerNative() {
            val am = getSystemService(ALARM_SERVICE) as android.app.AlarmManager
            val flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            am.cancel(android.app.PendingIntent.getBroadcast(this@MainActivity, 5, Intent(this@MainActivity, TimerReceiver::class.java), flags))
        }

        @JavascriptInterface fun setAlarm(h: Int, m: Int): Boolean = try {
            startActivity(Intent(android.provider.AlarmClock.ACTION_SET_ALARM)
                .putExtra(android.provider.AlarmClock.EXTRA_HOUR, h)
                .putExtra(android.provider.AlarmClock.EXTRA_MINUTES, m)
                .putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, "DEVE")
                .putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: Exception) { false }

        @JavascriptInterface fun settings(name: String) {
            val a = when (name) {
                "wifi" -> android.provider.Settings.ACTION_WIFI_SETTINGS
                "bluetooth" -> android.provider.Settings.ACTION_BLUETOOTH_SETTINGS
                "display" -> android.provider.Settings.ACTION_DISPLAY_SETTINGS
                "sound" -> android.provider.Settings.ACTION_SOUND_SETTINGS
                "battery" -> android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS
                "location" -> android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS
                "storage" -> android.provider.Settings.ACTION_INTERNAL_STORAGE_SETTINGS
                "network" -> android.provider.Settings.ACTION_WIRELESS_SETTINGS
                "accessibility" -> android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS
                else -> android.provider.Settings.ACTION_AIRPLANE_MODE_SETTINGS
            }
            try { startActivity(Intent(a).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { }
        }

        @JavascriptInterface fun encrypt(t: String): String = try {
            val c = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
            c.init(javax.crypto.Cipher.ENCRYPT_MODE, memKey())
            android.util.Base64.encodeToString(c.iv + c.doFinal(t.toByteArray()), android.util.Base64.NO_WRAP)
        } catch (e: Exception) { "" }

        @JavascriptInterface fun decrypt(b: String): String = try {
            val raw = android.util.Base64.decode(b, android.util.Base64.NO_WRAP)
            val c = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
            c.init(javax.crypto.Cipher.DECRYPT_MODE, memKey(), javax.crypto.spec.GCMParameterSpec(128, raw, 0, 12))
            String(c.doFinal(raw, 12, raw.size - 12))
        } catch (e: Exception) { "" }

        @JavascriptInterface fun diag(): String {
            var model = false
            try {
                val config = readAIConfig()
                val healthUrl = if (config != null) config.getString("url").trimEnd('/') + "/health" else "http://127.0.0.1:8080/health"
                val c = URL(healthUrl).openConnection() as HttpURLConnection
                c.connectTimeout = 800; c.readTimeout = 800
                if (config != null) c.setRequestProperty("Authorization", "Bearer ${config.getString("token")}")
                model = c.responseCode in 200..299
                c.disconnect()
            } catch (e: Exception) { }
            return JSONObject().put("model", model).put("bio", hasBiometric()).put("notif", notifAccess())
                .put("overlay", android.provider.Settings.canDrawOverlays(this@MainActivity))
                .put("mic", checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED)
                .put("contacts", checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED)
                .put("rec", android.speech.SpeechRecognizer.isRecognitionAvailable(this@MainActivity)).toString()
        }

        @JavascriptInterface fun contacts(): String {
            if (checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED) return "ok"
            requestPermissions(arrayOf(android.Manifest.permission.READ_CONTACTS), 11)
            return "perm"
        }

        @JavascriptInterface fun getContacts(): String {
            val arr = org.json.JSONArray()
            if (checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return "[]"
            try {
                val seen = HashSet<String>()
                val phoneUri = android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                val displayName = android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                val phoneNumber = android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER
                contentResolver.query(phoneUri, arrayOf(displayName, phoneNumber), null, null, null)?.use { c ->
                    while (c.moveToNext() && arr.length() < 1500) {
                        val n = c.getString(0) ?: continue
                        val num = c.getString(1) ?: continue
                        if (seen.add(n.lowercase())) arr.put(JSONObject().put("n", n).put("p", num))
                    }
                }
            } catch (e: Exception) { }
            return arr.toString()
        }

        // Opens the dialer or a prefilled text. The user taps call / send, so nothing is sent without approval.
        @JavascriptInterface fun dial(num: String) {
            try { startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + android.net.Uri.encode(num))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { }
        }

        @JavascriptInterface fun sms(num: String, body: String) {
            try {
                startActivity(Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:" + android.net.Uri.encode(num)))
                    .putExtra("sms_body", body).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: Exception) { }
        }

        @JavascriptInterface fun remind(ms: String, text: String): Boolean = try {
            val whenMs = ms.toLong()
            val am = getSystemService(ALARM_SERVICE) as android.app.AlarmManager
            val flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            val fire = android.app.PendingIntent.getBroadcast(this@MainActivity, (whenMs / 1000).toInt(),
                Intent(this@MainActivity, TimerReceiver::class.java).putExtra("text", "Reminder: $text"), flags)
            val show = android.app.PendingIntent.getActivity(this@MainActivity, 6, Intent(this@MainActivity, MainActivity::class.java), flags)
            am.setAlarmClock(android.app.AlarmManager.AlarmClockInfo(whenMs, show), fire)
            true
        } catch (e: Exception) { false }

        @JavascriptInterface fun cancelRemind(ms: String) {
            try {
                val am = getSystemService(ALARM_SERVICE) as android.app.AlarmManager
                val flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                am.cancel(android.app.PendingIntent.getBroadcast(this@MainActivity, (ms.toLong() / 1000).toInt(),
                    Intent(this@MainActivity, TimerReceiver::class.java), flags))
            } catch (e: Exception) { }
        }

        @JavascriptInterface fun nav(place: String) {
            try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("geo:0,0?q=" + android.net.Uri.encode(place))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { }
        }

        @JavascriptInterface fun media(cmd: String) {
            val code = when (cmd) {
                "play" -> android.view.KeyEvent.KEYCODE_MEDIA_PLAY
                "pause" -> android.view.KeyEvent.KEYCODE_MEDIA_PAUSE
                "next" -> android.view.KeyEvent.KEYCODE_MEDIA_NEXT
                else -> android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS
            }
            val am = getSystemService(AUDIO_SERVICE) as android.media.AudioManager
            am.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code))
            am.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, code))
        }

        @JavascriptInterface fun copy(text: String) {
            (getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager)
                .setPrimaryClip(android.content.ClipData.newPlainText("DEVE", text))
        }

        @JavascriptInterface fun share(text: String) {
            val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            startActivity(Intent.createChooser(i, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }

        // Basic tamper checks: root traces, debug build, debugger attached, signature changed since first run.
        @JavascriptInterface fun integrity(): String {
            val paths = arrayOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/system/app/Superuser.apk", "/su/bin/su")
            val rooted = paths.any { java.io.File(it).exists() } || (android.os.Build.TAGS ?: "").contains("test-keys")
            val debuggable = (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
            var changed = false
            try {
                if (android.os.Build.VERSION.SDK_INT >= 28) {
                    val sig = packageManager.getPackageInfo(packageName, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)
                        .signingInfo?.apkContentsSigners?.firstOrNull()
                    if (sig != null) {
                        val h = java.security.MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
                            .joinToString("") { "%02x".format(it) }
                        val sp = getSharedPreferences("deve_sec", 0)
                        val old = sp.getString("sig", null)
                        if (old == null) sp.edit().putString("sig", h).apply() else changed = old != h
                    }
                }
            } catch (e: Exception) { }
            return JSONObject().put("rooted", rooted).put("debuggable", debuggable)
                .put("debugger", android.os.Debug.isDebuggerConnected()).put("sigChanged", changed)
                .put("blocked", blockedCount).toString()
        }

        // Erase everything: encryption key, stored flags, floating orb, web storage.
        @JavascriptInterface fun wipe() {
            try {
                val ks = java.security.KeyStore.getInstance("AndroidKeyStore")
                ks.load(null)
                ks.deleteEntry("deve_mem")
            } catch (e: Exception) { }
            getSharedPreferences("deve_sec", 0).edit().clear().apply()
            stopService(Intent(this@MainActivity, FloatOrbService::class.java))
            try { android.webkit.WebStorage.getInstance().deleteAllData() } catch (e: Exception) { }
        }

        // Each mode has its own voice: pitch and speaking rate.
        @JavascriptInterface fun voice(pitch: Double, rate: Double) {
            tts?.setPitch(pitch.toFloat())
            tts?.setSpeechRate(rate.toFloat())
        }

        @JavascriptInterface fun listen() {
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            try { startActivityForResult(i, 1) } catch (e: Exception) { js("onReply", "Speech recognition isn't available on this phone.") }
        }

        @JavascriptInterface fun getAIConfigStatus(): String {
            val config = readAIConfig()
            return JSONObject().put("configured", config != null)
                .put("provider", config?.optString("provider", "") ?: "")
                .put("model", config?.optString("model", "") ?: "").toString()
        }

        @JavascriptInterface fun configureAI() {
            runOnUiThread {
                val existing = readAIConfig()
                val content = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    val pad = (20 * resources.displayMetrics.density).toInt()
                    setPadding(pad, pad / 2, pad, pad / 2)
                }
                fun field(hint: String, value: String, type: Int): EditText {
                    val input = EditText(this@MainActivity).apply {
                        this.hint = hint
                        setText(value)
                        inputType = type
                        isSingleLine = true
                    }
                    content.addView(input, LinearLayout.LayoutParams(-1, -2))
                    return input
                }
                val note = TextView(this@MainActivity).apply {
                    text = "Use your D.E.V.E server URL, access token, provider ID and model ID. The token is encrypted on this phone. Leave the server blank to use a local llama.cpp server."
                    textSize = 13f
                    setPadding(0, 0, 0, (6 * resources.displayMetrics.density).toInt())
                }
                content.addView(note)
                val url = field("HTTPS server URL", existing?.optString("url", "") ?: "", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI)
                val provider = field("Provider ID (example: openai)", existing?.optString("provider", "openai") ?: "openai", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)
                val model = field("Model ID (example: gpt-4.1-mini)", existing?.optString("model", "") ?: "", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)
                val token = field("Server access token", existing?.optString("token", "") ?: "", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
                val dialog = AlertDialog.Builder(this@MainActivity)
                    .setTitle("Connect an AI server")
                    .setView(content)
                    .setPositiveButton("Save", null)
                    .setNeutralButton("Use local model", null)
                    .setNegativeButton("Cancel", null)
                    .create()
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val serverUrl = url.text.toString().trim().trimEnd('/')
                        val providerId = provider.text.toString().trim().lowercase(Locale.ROOT)
                        val modelId = model.text.toString().trim()
                        val accessToken = token.text.toString().trim()
                        val parsed = android.net.Uri.parse(serverUrl)
                        val localHost = parsed.host in setOf("127.0.0.1", "localhost", "[::1]")
                        val secureScheme = parsed.scheme == "https" || (parsed.scheme == "http" && localHost)
                        if (serverUrl.isBlank() || !secureScheme || parsed.userInfo != null || parsed.query != null || parsed.fragment != null) {
                            url.error = "Enter an HTTPS server URL (HTTP is allowed only for localhost)."
                            return@setOnClickListener
                        }
                        if (!providerId.matches(Regex("[a-z0-9_-]{2,40}"))) {
                            provider.error = "Use a provider ID from the server, such as openai or gemini."
                            return@setOnClickListener
                        }
                        if (modelId.isBlank() || modelId.length > 180) {
                            model.error = "Enter the model ID configured on the server."
                            return@setOnClickListener
                        }
                        if (accessToken.length < 24) {
                            token.error = "Enter the server access token."
                            return@setOnClickListener
                        }
                        saveAIConfig(JSONObject().put("url", serverUrl).put("provider", providerId).put("model", modelId).put("token", accessToken))
                        dialog.dismiss()
                        js("onAIConfigStatus", "Checking $providerId · $modelId…")
                        thread { checkAIConfig() }
                    }
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                        saveAIConfig(null)
                        dialog.dismiss()
                        js("onAIConfigStatus", "LOCAL · llama.cpp")
                    }
                }
                dialog.show()
            }
        }

        @JavascriptInterface fun ask(requestJson: String) {
            thread {
                val reply = try {
                    val config = readAIConfig()
                    val target = if (config == null) SERVER else config.getString("url").trimEnd('/') + "/v1/chat"
                    val c = URL(target).openConnection() as HttpURLConnection
                    c.requestMethod = "POST"
                    c.doOutput = true
                    c.connectTimeout = 8000
                    c.readTimeout = 120000
                    c.setRequestProperty("Content-Type", "application/json")
                    if (config != null) c.setRequestProperty("Authorization", "Bearer ${config.getString("token")}")
                    val payload = JSONObject(requestJson)
                    if (config != null) payload.put("provider", config.getString("provider")).put("model", config.getString("model"))
                    c.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                    val status = c.responseCode
                    val stream = if (status in 200..299) c.inputStream else c.errorStream
                    val body = stream?.bufferedReader()?.use { it.readText() } ?: "{}"
                    c.disconnect()
                    if (status !in 200..299) {
                        val error = try { JSONObject(body).optString("error", "request failed") } catch (e: Exception) { "request failed" }
                        throw IllegalStateException("Server returned HTTP $status: ${error.take(180)}")
                    }
                    if (config == null) JSONObject(body).getJSONArray("choices").getJSONObject(0)
                        .getJSONObject("message").getString("content").trim()
                    else JSONObject(body).getString("content").trim()
                } catch (e: Exception) {
                    if (readAIConfig() != null) "AI server request failed: ${e.message?.take(180) ?: "connection error"}"
                    else "My brain isn't running. Start the llama server in Termux or connect an AI server."
                }
                js("onReply", reply)
            }
        }
    }

    private fun hfStart() {
        if (!hfOn || speakingNow) return
        try {
            if (sr == null) {
                sr = android.speech.SpeechRecognizer.createSpeechRecognizer(this)
                sr?.setRecognitionListener(object : android.speech.RecognitionListener {
                    override fun onResults(b: Bundle?) {
                        val t = b?.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        if (!t.isNullOrBlank()) js("onHF", t)
                        hfRestart(250)
                    }
                    override fun onError(e: Int) { hfRestart(if (e == 7 || e == 6) 200 else 900) }
                    override fun onReadyForSpeech(p: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(v: Float) {}
                    override fun onBufferReceived(b: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onPartialResults(b: Bundle?) {}
                    override fun onEvent(t: Int, b: Bundle?) {}
                })
            }
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            sr?.startListening(i)
        } catch (e: Exception) { hfRestart(1500) }
    }

    private fun hfRestart(ms: Long) {
        hfHandler.removeCallbacksAndMessages(null)
        if (hfOn && !speakingNow) hfHandler.postDelayed({ hfStart() }, ms)
    }

    private fun hfStop() {
        hfOn = false
        hfHandler.removeCallbacksAndMessages(null)
        sr?.cancel(); sr?.destroy(); sr = null
    }

    override fun onPause() { super.onPause(); hfHandler.removeCallbacksAndMessages(null); sr?.cancel() }
    override fun onResume() { super.onResume(); if (hfOn) hfRestart(400) }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(code, perms, res)
        if (code == 11) {
            jsBool("onContactsReady", res.isNotEmpty() && res[0] == android.content.pm.PackageManager.PERMISSION_GRANTED)
        }
        if (code == 9 && pendingHf) {
            pendingHf = false
            val ok = res.isNotEmpty() && res[0] == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (ok) { hfOn = true; hfStart() }
            jsBool("onHFReady", ok)
        }
    }

    private fun memKey(): javax.crypto.SecretKey {
        val ks = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey("deve_mem", null) as? javax.crypto.SecretKey)?.let { return it }
        val kg = javax.crypto.KeyGenerator.getInstance(android.security.keystore.KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        kg.init(android.security.keystore.KeyGenParameterSpec.Builder("deve_mem",
            android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build())
        return kg.generateKey()
    }

    private fun saveAIConfig(config: JSONObject?) {
        val prefs = getSharedPreferences("deve_sec", 0)
        if (config == null) {
            prefs.edit().remove("ai_config").apply()
            return
        }
        try { prefs.edit().putString("ai_config", protectSetting(config.toString())).apply() }
        catch (e: Exception) { runOnUiThread { js("onAIConfigStatus", "Could not encrypt the server settings.") } }
    }

    private fun readAIConfig(): JSONObject? {
        return try {
            val encrypted = getSharedPreferences("deve_sec", 0).getString("ai_config", null) ?: return null
            JSONObject(unprotectSetting(encrypted))
        } catch (e: Exception) { null }
    }

    private fun protectSetting(value: String): String {
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, memKey())
        return android.util.Base64.encodeToString(cipher.iv + cipher.doFinal(value.toByteArray(Charsets.UTF_8)), android.util.Base64.NO_WRAP)
    }

    private fun unprotectSetting(value: String): String {
        val raw = android.util.Base64.decode(value, android.util.Base64.NO_WRAP)
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(javax.crypto.Cipher.DECRYPT_MODE, memKey(), javax.crypto.spec.GCMParameterSpec(128, raw, 0, 12))
        return String(cipher.doFinal(raw, 12, raw.size - 12), Charsets.UTF_8)
    }

    private fun checkAIConfig() {
        val config = readAIConfig() ?: return
        val status = try {
            val c = URL(config.getString("url").trimEnd('/') + "/v1/providers").openConnection() as HttpURLConnection
            c.requestMethod = "GET"
            c.connectTimeout = 8000
            c.readTimeout = 12000
            c.setRequestProperty("Authorization", "Bearer ${config.getString("token")}")
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: "{}"
            c.disconnect()
            if (code !in 200..299) {
                val error = try { JSONObject(body).optString("error", "request failed") } catch (e: Exception) { "request failed" }
                "Server returned HTTP $code: ${error.take(150)}"
            } else {
                val items = JSONObject(body).optJSONArray("providers")
                val matched = (0 until (items?.length() ?: 0)).any { items?.optJSONObject(it)?.optString("id") == config.optString("provider") }
                if (matched) "Connected · ${config.optString("provider")} · ${config.optString("model")}"
                else "Server is reachable, but ${config.optString("provider")} is not configured there."
            }
        } catch (e: Exception) { "Connection failed: ${e.message?.take(150) ?: "network error"}" }
        js("onAIConfigStatus", status)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 31) {
            val u = data?.data
            fileCb?.onReceiveValue(if (resultCode == RESULT_OK && u != null) arrayOf(u) else null)
            fileCb = null
            return
        }
        if (requestCode == 1 && resultCode == RESULT_OK) {
            val text = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: ""
            js("onHeard", text)
        }
    }

    override fun onDestroy() { tts?.shutdown(); super.onDestroy() }
}
