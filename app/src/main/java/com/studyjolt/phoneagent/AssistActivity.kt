package com.studyjolt.phoneagent

import android.app.Activity
import android.os.Bundle
import android.widget.Toast

class AssistActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val service = AgentService.instance
        if (service == null) Toast.makeText(this, "Turn on Accessibility first", Toast.LENGTH_LONG).show()
        else service.activate()
        finish()
    }
}
