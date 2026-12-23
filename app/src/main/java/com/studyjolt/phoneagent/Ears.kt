package com.studyjolt.phoneagent

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors

class Ears(
    private val key: () -> String,
    private val hindi: () -> Boolean,
    private val muted: () -> Boolean,
    private val heard: (String) -> Unit,
    private val failed: (String) -> Unit
) {
    @Volatile private var running = false
    private val sender = Executors.newSingleThreadExecutor()

    fun start() {
        running = true
        Thread { record() }.start()
    }

    fun stop() {
        running = false
        sender.shutdown()
    }

    private fun record() {
        val min = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT)
        val mic = try {
            AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, 16000,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, 12800))
        } catch (e: Exception) {
            failed("Mic error: ${e.message}")
            return
        }
        if (mic.state != AudioRecord.STATE_INITIALIZED) {
            mic.release()
            failed("Allow the mic permission")
            return
        }
        mic.startRecording()
        val frame = ShortArray(1600)
        val before = ArrayDeque<ShortArray>()
        val speech = ArrayList<ShortArray>()
        var noise = 300.0
        var quiet = 0
        var loudFrames = 0
        while (running) {
            val n = mic.read(frame, 0, frame.size)
            if (n <= 0) {
                Thread.sleep(100)
                continue
            }
            if (muted()) {
                speech.clear()
                before.clear()
                continue
            }
            val part = frame.copyOf(n)
            val level = part.sumOf { Math.abs(it.toInt()) }.toDouble() / n
            val loud = level > maxOf(700.0, noise * 3)
            if (speech.isEmpty()) {
                before.addLast(part)
                if (before.size > 4) before.removeFirst()
                if (loud) {
                    speech.addAll(before)
                    before.clear()
                    quiet = 0
                    loudFrames = 1
                } else noise = noise * 0.95 + level * 0.05
            } else {
                speech.add(part)
                if (loud) {
                    loudFrames++
                    quiet = 0
                } else quiet++
                if (quiet >= 7 || speech.size >= 200) {
                    if (loudFrames >= 3) send(speech.toList())
                    speech.clear()
                }
            }
        }
        mic.stop()
        mic.release()
    }

    private fun send(parts: List<ShortArray>) {
        if (!running) return
        sender.execute {
            try {
                val text = transcribe(wav(parts))
                if (running && text.isNotBlank()) heard(text)
            } catch (e: Exception) {
                failed("Speech error: ${e.message}")
            }
        }
    }

    private fun wav(parts: List<ShortArray>): ByteArray {
        val size = parts.sumOf { it.size } * 2
        val b = ByteBuffer.allocate(44 + size).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + size).put("WAVEfmt ".toByteArray())
        b.putInt(16).putShort(1).putShort(1).putInt(16000).putInt(32000)
        b.putShort(2).putShort(16).put("data".toByteArray()).putInt(size)
        parts.forEach { part -> part.forEach { b.putShort(it) } }
        return b.array()
    }

    private fun transcribe(audio: ByteArray): String {
        val edge = "----phoneagent"
        val body = ByteArrayOutputStream()
        fun add(text: String) = body.write(text.toByteArray())
        fun field(name: String, value: String) =
            add("--$edge\r\nContent-Disposition: form-data; name=\"$name\"\r\n\r\n$value\r\n")
        field("model", "saaras:v3")
        field("mode", "codemix")
        field("language_code", if (hindi()) "hi-IN" else "en-IN")
        add("--$edge\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.wav\"\r\n")
        add("Content-Type: audio/wav\r\n\r\n")
        body.write(audio)
        add("\r\n--$edge--\r\n")
        val c = URL("https://api.sarvam.ai/speech-to-text").openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.doOutput = true
        c.connectTimeout = 8000
        c.readTimeout = 12000
        c.setRequestProperty("Content-Type", "multipart/form-data; boundary=$edge")
        c.setRequestProperty("api-subscription-key", key())
        c.outputStream.use { it.write(body.toByteArray()) }
        if (c.responseCode != 200) throw Exception("Sarvam ${c.responseCode}")
        return JSONObject(c.inputStream.bufferedReader().readText()).optString("transcript")
    }
}
