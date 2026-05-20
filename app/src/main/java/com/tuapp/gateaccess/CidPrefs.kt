package com.tuapp.gateaccess
import android.content.Context
import android.content.SharedPreferences
class CidPrefs(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("gate_cids", Context.MODE_PRIVATE)
    companion object { private const val KEY_NUMBERS = "gate_numbers" }
    fun getNumbers(): Set<String> = prefs.getStringSet(KEY_NUMBERS, emptySet()) ?: emptySet()
    fun addNumber(number: String) {
        val current = getNumbers().toMutableSet()
        current.add(normalize(number))
        prefs.edit().putStringSet(KEY_NUMBERS, current).apply()
    }
    fun removeNumber(number: String) {
        val current = getNumbers().toMutableSet()
        current.remove(normalize(number))
        prefs.edit().putStringSet(KEY_NUMBERS, current).apply()
    }
    fun isGateNumber(incoming: String): Boolean {
        val n = normalize(incoming)
        return getNumbers().any { s -> n == s || (n.length >= 7 && s.length >= 7 && n.takeLast(7) == s.takeLast(7)) }
    }
    private fun normalize(number: String) = number.filter { it.isDigit() }
}
