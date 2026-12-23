package com.studyjolt.phoneagent

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Color
import android.media.AudioManager
import android.net.Uri
import android.os.*
import android.speech.*
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentLinkedQueue

class AgentService : AccessibilityService() {
    companion object { var instance: AgentService? = null }
    @Volatile private var busy = false
    @Volatile private var stop = false
    @Volatile private var live = false
    @Volatile private var lastEvent = 0L
    private var speaking = false
    private var chat = ""
    private var errors = 0
    private val queue = ConcurrentLinkedQueue<String>()
    private val main = Handler(Looper.getMainLooper())
    private var voice: Voice? = null
    private var orb: Orb? = null
    private var ears: SpeechRecognizer? = null
    private val relisten: Runnable = Runnable { listen() }
    private val prefs get() = getSharedPreferences("agent", MODE_PRIVATE)

    private val appNames: String by lazy {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        packageManager.queryIntentActivities(i, 0)
            .joinToString(", ") { it.loadLabel(packageManager).toString() }.take(1500)
    }

    override fun onServiceConnected() {
        instance = this
        voice = Voice(this) {
            speaking = false
            again()
        }
        orb = Orb(this, {
            voice?.stop()
            speaking = false
            again()
        }, { endLive() })
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) { lastEvent = SystemClock.uptimeMillis() }
    override fun onInterrupt() {}

    override fun onDestroy() {
        stop = true
        endLive()
        voice?.close()
        instance = null
        super.onDestroy()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val active = busy || live || voice?.playing == true
        if (active && event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                stop = true
                queue.clear()
                voice?.stop()
                endLive()
                toast("Stopped")
            }
            return true
        }
        return false
    }

    private fun toast(msg: String) {
        main.post { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() }
    }

    private fun speak(msg: String) {
        toast(msg)
        main.post {
            speaking = live
            if (live) {
                ears?.cancel()
                orb?.show(Color.GREEN)
            }
            voice?.say(msg, live, prefs.getString("sarvam", "")!!)
        }
    }

    fun startLive() {
        live = true
        errors = 0
        speak("हाँ, बोलो")
    }

    private fun endLive() {
        live = false
        speaking = false
        main.removeCallbacks(relisten)
        ears?.destroy()
        ears = null
        orb?.hide()
    }

    private fun again() {
        main.removeCallbacks(relisten)
        if (live) main.postDelayed(relisten, 200)
    }

    private fun listen() {
        if (!live || speaking) return
        orb?.show(if (busy) Color.YELLOW else Color.BLUE)
        ears?.destroy()
        ears = SpeechRecognizer.createSpeechRecognizer(this)
        ears?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                errors = 0
                results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.let { heard(it) }
                again()
            }
            override fun onError(error: Int) {
                if (error != 6 && error != 7) errors++
                if (error == 9 ||