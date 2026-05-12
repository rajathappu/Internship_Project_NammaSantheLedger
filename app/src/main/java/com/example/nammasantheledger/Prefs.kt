package com.example.nammasantheledger

import android.content.Context

class Prefs(context: Context) {
    private val p = context.getSharedPreferences("santhe_prefs", Context.MODE_PRIVATE)

    fun setUserId(id: String) = p.edit().putString("user_id", id).apply()
    fun getUserId(): String = p.getString("user_id", "") ?: ""

    fun logout() = p.edit().clear().apply()
}