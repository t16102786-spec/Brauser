package com.example.antidetect

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView
import java.util.UUID
import kotlin.math.abs
import kotlin.random.Random

class MainActivity : AppCompatActivity() {

    private lateinit var geckoView: GeckoView
    private lateinit var session: GeckoSession
    private var profileId: String = ""
    private var fpSeed: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("antidetect", MODE_PRIVATE)
        profileId = prefs.getString("profile_id", null) ?: UUID.randomUUID().toString().take(8).also {
            prefs.edit().putString("profile_id", it).apply()
        }
        fpSeed = prefs.getLong("fp_seed", 0L).takeIf { it != 0L }
            ?: (System.nanoTime() xor profileId.hashCode().toLong()).also {
                prefs.edit().putLong("fp_seed", it).apply()
            }

        // --- GeckoRuntimeSettings: общие настройки движка ---
        val runtimeSettings = GeckoRuntimeSettings.Builder()
            .aboutConfigEnabled(true)                       // нужно для prefs
            .consoleOutput(true)                            // отладка
            .remoteDebuggingEnabled(false)                  // выключаем для безопасности
            // Отключаем утечки, которые не перекрывает JS-инъекция
            .preferences(mapOf(
                "media.peerconnection.enabled" to false,     // WebRTC off
                "privacy.resistFingerprinting" to true,      // базовый RFP Firefox
                "privacy.trackingprotection.enabled" to true
            ))
            .build()

        val runtime = GeckoRuntime.create(applicationContext, runtimeSettings)

        // --- GeckoSessionSettings: изоляция и UA на сессию ---
        val sessionSettings = GeckoSessionSettings.Builder()
            .contextId("p_$profileId")                       // изоляция cookies/storage
            .userAgentOverride(buildUA())                    // Firefox UA, не Chrome
            .usePrivateMode(false)                           // профиль постоянный
            .build()

        session = GeckoSession(sessionSettings)
        session.open(runtime)

        // --- Инъекция JS-отпечатка через WebExtension ---
        // GeckoView не даёт addDocumentStartJavaScript как WebView,
        // поэтому используем встроенный механизм WebExtension.
        installFingerprintExtension(runtime)

        // --- UI ---
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val urlEdit = EditText(this).apply {
            hint = "https://browserleaks.com/canvas"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val goBtn = Button(this).apply {
            text = "Go"
            setOnClickListener {
                val raw = urlEdit.text.toString().trim()
                val url = if (raw.startsWith("http")) raw else "https://$raw"
                session.loadUri(url)
            }
        }
        bar.addView(urlEdit)
        bar.addView(goBtn)

        geckoView = GeckoView(this)
        geckoView.setSession(session)

        root.addView(bar)
        root.addView(
            geckoView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        )
        setContentView(root)

        session.loadUri("https://browserleaks.com/canvas")
    }

    private fun buildUA(): String =
        "Mozilla/5.0 (Android 14; Mobile; rv:128.0) Gecko/128.0 Firefox/128.0"

    /**
     * Устанавливает WebExtension, который инжектит JS в document_start
     * каждого фрейма. Это правильный способ подмены отпечатка в GeckoView.
     */
    private fun installFingerprintExtension(runtime: GeckoRuntime) {
        // В реальном проекте extension лежит в assets/extension/ (manifest.json + content.js).
        // Здесь — заглушка: расширение можно добавить позже, положив файлы в assets.
        // Пример: runtime.webExtensionController.install("resource://android/assets/extension/")
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // В GeckoView история управляется через session.goBack()
        session.goBack()
    }

    override fun onDestroy() {
        session.close()
        super.onDestroy()
    }
}
