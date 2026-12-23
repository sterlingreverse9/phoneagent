package com.studyjolt.phoneagent

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 1)
        val prefs = getSharedPreferences("agent", MODE_PRIVATE)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 40, 40, 40)
        }
        fun field(label: String, name: String, secret: Boolean) = EditText(this).apply {
            hint = label
            if (secret) inputType = 129
            setText(prefs.getString(name, ""))
        }
        val key = field("Gemini API key", "key", true)
        val sarvam = field("Sarvam API key", "sarvam", true)
        val wake = field("Wake word (empty = off)", "wake", false)
        val goal = EditText(this).apply { hint = "What should I do?" }
        val hindi = CheckBox(this).apply {
            text = "Listen in Hindi"
            isChecked = prefs.getBoolean("hindi", true)
        }
        fun button(name: String, onTap: () -> Unit) = Button(this).apply {
            text = name
            setOnClickListener { onTap() }
        }
        fun agent(use: (AgentService) -> Unit) {
            prefs.edit()
                .putString("key", key.text.toString().trim())
                .putString("sarvam", sarvam.text.toString().trim())
                .putString("wake", wake.text.toString().trim())
                .putBoolean("hindi", hindi.isChecked)
                .apply()
            val s = AgentService.instance
            if (s == null) Toast.makeText(this, "Turn on Accessibility first", Toast.LENGTH_LONG).show()
            else use(s)
        }
        listOf(key, sarvam, wake, goal, hindi).forEach { box.addView(it) }
        box.addView(button("Save wake word") { agent { it.refresh() } })
        box.addView(button("Turn on Accessibility") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        box.addView(button("Run") { agent { it.start(goal.text.toString()) } })
        box.addView(button("Live mode") { agent { it.startLive() } })
        box.addView(button("Clear memory") {
            prefs.edit().remove("facts").remove("log").apply()
            Toast.makeText(this, "Memory cleared", Toast.LENGTH_SHORT).show()
        })
        setContentView(box)
    }
}