package com.madblocker.data.model

import android.graphics.drawable.Drawable

enum class ProtectionState {
    DISCONNECTED,
    CONNECTING,
    PROTECTED,
    ERROR
}

enum class RuleType {
    BLOCK,
    ALLOW
}

enum class ThemeMode {
    DARK,
    LIGHT
}

enum class LanguageMode(val code: String, val label: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिन्दी")
}

data class AppInfo(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val isSelected: Boolean = false
)

data class VpnStats(
    val state: ProtectionState = ProtectionState.DISCONNECTED,
    val connectedSinceMs: Long? = null,
    val blockedCount: Long = 0L,
    val allowedCount: Long = 0L,
    val selectedAppCount: Int = 0,
    val errorMessage: String? = null
)

enum class SponsorBlockCategory(val apiKey: String, val displayName: String) {
    SPONSOR("sponsor", "Sponsored Segments"),
    SELF_PROMO("selfpromo", "Self-Promotion"),
    INTRO("intro", "Intro"),
    OUTRO("outro", "Outro"),
    INTERACTION("interaction", "Interaction Reminders")
}

data class SponsorBlockSegment(
    val category: String,
    val startSeconds: Double,
    val endSeconds: Double,
    val uuid: String
)

enum class BlocklistFilter {
    ALL,
    BLOCKED,
    ALLOWED
}
