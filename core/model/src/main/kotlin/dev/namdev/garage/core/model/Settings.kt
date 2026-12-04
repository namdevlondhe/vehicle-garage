package dev.namdev.garage.core.model

enum class ThemePreference { SYSTEM, LIGHT, DARK }

data class UserSettings(
    val theme: ThemePreference = ThemePreference.SYSTEM,
    /** Check for new recalls in the background and notify. */
    val recallChecks: Boolean = true,
    val wifiOnly: Boolean = false,
)
