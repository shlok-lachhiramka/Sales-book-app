package com.shlok.salesbook.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class VoiceLanguage(val tag: String, val label: String) {
    HINDI_ENGLISH("hi-IN", "Hindi + English"),
    ENGLISH("en-IN", "English (India)"),
}

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _voice = MutableStateFlow(
        VoiceLanguage.entries.firstOrNull { it.name == sp.getString("voice", null) } ?: VoiceLanguage.HINDI_ENGLISH
    )
    val voice: StateFlow<VoiceLanguage> = _voice.asStateFlow()

    private val _lastBackup = MutableStateFlow(sp.getLong("lastBackup", 0L))
    val lastBackup: StateFlow<Long> = _lastBackup.asStateFlow()

    private val _confirmVoice = MutableStateFlow(sp.getBoolean("confirmVoice", true))
    /** When true, a spoken sale opens the form for checking; when false it is saved straight away if complete. */
    val confirmVoice: StateFlow<Boolean> = _confirmVoice.asStateFlow()

    fun setVoice(v: VoiceLanguage) {
        sp.edit().putString("voice", v.name).apply(); _voice.value = v
    }

    fun markBackedUp() {
        val now = System.currentTimeMillis()
        sp.edit().putLong("lastBackup", now).apply(); _lastBackup.value = now
    }

    fun setConfirmVoice(on: Boolean) {
        sp.edit().putBoolean("confirmVoice", on).apply(); _confirmVoice.value = on
    }
}
