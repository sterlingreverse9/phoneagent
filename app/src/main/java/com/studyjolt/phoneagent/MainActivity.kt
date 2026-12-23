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
        val key = EditText(this).apply {
            hint = "Gemini API key"
            inputType = 129
            setText(prefs.getString("key", ""))
        }
        val goal = EditText(this).apply { hint = "What should I do?" }
        fun button(name: String, onTap: () -> Unit) = Button(this).apply {
            text = name
            setOnClickListener { onTap() }
        }
        fun agent(use: (AgentService) -> Unit) {
            prefs.edit().putString("key", key.text.toString().trim()).apply()
            val s = AgentService.instance
            if (s == null) Toast.makeText(this, "Turn on Accessibility first", Toast.LENGTH_LONG).show()
            else use(s)
        }
        box.addView(key)
        box.addView(goal)
        box.addView(button("Turn on Accessibility") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        box.addView(button("Run") { agent { it.start(goal.text.toString()) } })
        box.addView(button("Live mode") { agent { it.startLive() } })
        setContentView(box)
    }
}