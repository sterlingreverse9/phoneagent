package com.studyjolt.phoneagent

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
        val enable = Button(this).apply {
            text = "Turn on Accessibility"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        val run = Button(this).apply {
            text = "Run"
            setOnClickListener {
                prefs.edit().putString("key", key.text.toString().trim()).apply()
                val service = AgentService.instance
                if (service == null) {
                    Toast.makeText(this@MainActivity, "Turn on Accessibility first", Toast.LENGTH_LONG).show()
                } else {
                    service.start(goal.text.toString())
                }
            }
        }
        listOf(key, goal, enable, run).forEach { box.addView(it) }
        setContentView(box)
    }
}