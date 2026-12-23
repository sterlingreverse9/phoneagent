package com.studyjolt.phoneagent

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object Memory {
    private fun file(c: Context) = File(c.filesDir, "memory.json")

    private fun load(c: Context): List<JSONObject> = try {
        val a = JSONArray(file(c).readText())
        (0 until a.length()).map { a.getJSONObject(it) }
    } catch (e: Exception) { emptyList() }

    fun add(c: Context, goal: String, steps: String) {
        val kept = load(c).filter { !it.getString("goal").equals(goal, true) }.takeLast(99)
        val all = kept + JSONObject().put("goal", goal).put("steps", steps)
        file(c).writeText(JSONArray(all).toString())
    }

    fun find(c: Context, goal: String): String {
        val words = goal.lowercase().split(" ").filter { it.length > 2 }.toSet()
        return load(c)
            .map { item -> item to item.getString("goal").lowercase().split(" ").count { it in words } }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(3)
            .joinToString("\n") { "${it.first.getString("goal")}: ${it.first.getString("steps")}" }
    }

    fun clear(c: Context) { file(c).delete() }
}
