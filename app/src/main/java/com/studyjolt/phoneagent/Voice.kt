package com.studyjolt.phoneagent

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Base64
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class Voice(private val ctx: Context, private val finished: () -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    @Volatile private var turn = 0
    val playing get() = player?.isPlaying == true || tts?.isSpeaking == true

    init {
        tts = TextToSpeech(ctx) {
            tts?.language = Locale("hi", "IN")
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onError(id: String?) {}
                override fun onDone(id: String?) {
                    if (id == "listen") main.post { finished() }
                }
            })
        }
    }

    fun stop() {
        turn++
        player?.release()
        player = null
        tts?.stop()
    }

    fun close() { stop(); tts?.shutdown() }

    private fun phone(msg: String, listen: Boolean) {
        tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, if (listen) "listen" else "x")
    }

    fun say(msg: String, listen: Boolean, key: String) {
        stop()
        val mine = turn
        if (key.isEmpty() || msg.length < 25) { phone(msg, listen); return }
        Thread {
            try {
                val audio = fetch(msg.take(1500), key)
                main.post { if (mine == turn) play(audio, listen) }
            } catch (e: Exception) {
                main.post { if (mine == turn) phone(msg, listen) }
            }
        }.start()
    }

    private fun play(audio: ByteArray, listen: Boolean) {
        val file = File(ctx.cacheDir, "say.wav")
        file.writeBytes(audio)
        player = MediaPlayer().apply {
            setDataSource(file.path)
            setOnCompletionListener { if (listen) finished() }
            prepare()
            start()
        }
    }

    private fun fetch(msg: String, key: String): ByteArray {
        val c = URL("https://api.sarvam.ai/text-to-speech").openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.doOutput = true
        c.connectTimeout = 5000
        c.readTimeout = 8000
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("api-subscription-key", key)
        val body = JSONObject()
            .put("text", msg)
            .put("language_code", "hi-IN")
            .put("model", "bulbul:v4-flash")
            .put("speaker", "simran_enhi_customer")
            .put("speech_sample_rate", 16000)
        c.outputStream.use { it.write(body.toString().toByteArray()) }
        val res = JSONObject(c.inputStream.bufferedReader().readText())
        return Base64.decode(res.getJSONArray("audios").getString(0), Base64.DEFAULT)
    }
}