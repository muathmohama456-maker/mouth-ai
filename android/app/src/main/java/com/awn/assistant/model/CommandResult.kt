package com.awn.assistant.model

sealed class ParsedCommand {
    data object GetTime : ParsedCommand()
    data object GetDate : ParsedCommand()
    data object GetBattery : ParsedCommand()
    data object GetDeviceStatus : ParsedCommand()

    data class SetAlarm(
        val hour24: Int,
        val minute: Int,
        val message: String? = null
    ) : ParsedCommand()

    data object ShowAlarms : ParsedCommand()

    data class SetTimer(
        val durationSeconds: Int,
        val message: String? = null
    ) : ParsedCommand()

    data object ShowTimers : ParsedCommand()

    data class SetFlashlight(val enabled: Boolean) : ParsedCommand()

    data class AdjustVolume(val direction: Int) : ParsedCommand() // +1 up, -1 down
    data class SetVolumePercent(val percent: Int) : ParsedCommand()
    data class SetMute(val muted: Boolean) : ParsedCommand()

    data class AdjustBrightness(val direction: Int) : ParsedCommand()
    data class SetBrightnessPercent(val percent: Int) : ParsedCommand()

    data class SetRingerMode(val mode: RingerTarget) : ParsedCommand()

    data class OpenApp(val appQuery: String) : ParsedCommand()
    data object OpenCamera : ParsedCommand()
    data object TakePhoto : ParsedCommand()
    data object OpenSelfieCamera : ParsedCommand()

    data class CallTarget(val target: String) : ParsedCommand()
    data class SendWhatsApp(val target: String, val message: String) : ParsedCommand()
    data class SendSms(val target: String, val message: String) : ParsedCommand()

    data class SearchGoogle(val query: String) : ParsedCommand()
    data class SearchYouTube(val query: String) : ParsedCommand()
    data class OpenMaps(val destination: String) : ParsedCommand()

    data class OpenSettingsPanel(val panel: SettingsPanelType) : ParsedCommand()

    data class SaveNote(val content: String) : ParsedCommand()
    data object ReadNotes : ParsedCommand()
    data object ClearNotes : ParsedCommand()

    data class Calculate(val expression: String, val formattedResult: String) : ParsedCommand()

    data class GlobalAction(val action: AccessibilityActionType) : ParsedCommand()

    data object Help : ParsedCommand()
    data class Greeting(val reply: String) : ParsedCommand()
    data class Unknown(val rawText: String) : ParsedCommand()
}

enum class RingerTarget { SILENT, VIBRATE, NORMAL }

enum class SettingsPanelType {
    WIFI,
    INTERNET,
    BLUETOOTH,
    VOLUME,
    BRIGHTNESS,
    LOCATION,
    HOTSPOT,
    BATTERY,
    AIRPLANE,
    GENERAL
}

enum class AccessibilityActionType {
    BACK,
    HOME,
    RECENTS,
    NOTIFICATIONS,
    QUICK_SETTINGS,
    SCREENSHOT,
    LOCK_SCREEN,
    SCROLL_DOWN,
    SCROLL_UP
}

data class CommandExecutionResult(
    val reply: String,
    val badge: ActionBadge = ActionBadge.NONE,
    val isSuccess: Boolean = true,
    val shouldAskAi: Boolean = false
)
