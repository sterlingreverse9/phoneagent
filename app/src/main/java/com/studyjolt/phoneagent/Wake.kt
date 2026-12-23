package com.studyjolt.phoneagent

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.SpeechRecognizer
import android.widget.Toast

object Wake {
    private var until = 0L
    private val main = Handler(Looper.getMainLooper())

    private fun audio(c: Context) = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun filter(c: Context, said: String): String? {
        val wake = c.getSharedPreferences("agent", Context.MODE_PRIVATE)
            .getString("wake", "")!!.lowercase().trim()
        if (wake.isEmpty()) return said
        val s = said.lowercase()
        val now = SystemClock.uptimeMillis()
        if (s.contains(wake)) {
            until = now + 8000
            return s.substringAfter(wake).trim(' ', ',', '.')
        }
        if (now < until && !audio(c).isMusicActive) {
            until = 0
            return said
        }
        Toast.makeText(c, "Ignored: $said", Toast.LENGTH_SHORT).show()
        return null
    }

    fun quiet(c: Context, ears: SpeechRecognizer?, intent: Intent) {
        val a = audio(c)
        if (!a.isMusicActive) {
            a.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)
            main.postDelayed({
                a.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
            }, 700)
        }
        ears?.startListening(intent)
    }
}