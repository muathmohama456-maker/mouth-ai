package com.awn.assistant.engine

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.awn.assistant.model.AccessibilityActionType
import com.awn.assistant.model.ActionBadge
import com.awn.assistant.model.CommandExecutionResult
import com.awn.assistant.model.ParsedCommand
import com.awn.assistant.service.AwnAccessibilityService
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CommandExecutor(
    private val context: Context,
    private val controller: DeviceController,
    private val notesStore: NotesStore
) {

    fun execute(command: ParsedCommand, settings: AppSettings): CommandExecutionResult {
        return when (command) {
            is ParsedCommand.Greeting -> CommandExecutionResult(command.reply)

            ParsedCommand.Help -> CommandExecutionResult(
                "بقدر أعملك: أجاوبك كم الساعة والتاريخ، أعيّن منبّه أو مؤقت (عين وقت 5 دقايق)، أشغّل وأطفي الفلاش، أعلّي وأوطّي الصوت والسطوع، أحط الجهاز صامت أو هزّاز، أفتح أي تطبيق، أتصل وأبعث واتساب ورسائل، أسجّل ملاحظاتك، أحسب، وحتى أرجّعك أو آخذ سكرين شوت لما تفعّل التحكم المتقدم بالشاشة."
            )

            ParsedCommand.GetTime -> {
                val reply = buildSpokenTimeReply()
                CommandExecutionResult(reply, ActionBadge.TIME)
            }

            ParsedCommand.GetDate -> {
                val locale = Locale("ar")
                val formatted = SimpleDateFormat("EEEE، d MMMM yyyy", locale).format(Date())
                CommandExecutionResult("اليوم هو $formatted.", ActionBadge.TIME)
            }

            ParsedCommand.GetBattery -> CommandExecutionResult(
                controller.getBatteryInfo(),
                ActionBadge.BATTERY
            )

            ParsedCommand.GetDeviceStatus -> CommandExecutionResult(
                controller.getDeviceSummary(),
                ActionBadge.BATTERY
            )

            is ParsedCommand.SetAlarm -> {
                val (ok, msg) = controller.setAlarm(command.hour24, command.minute, command.message)
                CommandExecutionResult(msg, ActionBadge.ALARM, ok)
            }

            ParsedCommand.ShowAlarms -> {
                val (ok, msg) = controller.showAlarms()
                CommandExecutionResult(msg, ActionBadge.ALARM, ok)
            }

            is ParsedCommand.SetTimer -> {
                val (ok, msg) = controller.setTimer(command.durationSeconds, command.message)
                CommandExecutionResult(msg, ActionBadge.TIMER, ok)
            }

            ParsedCommand.ShowTimers -> {
                val (ok, msg) = controller.showTimers()
                CommandExecutionResult(msg, ActionBadge.TIMER, ok)
            }

            is ParsedCommand.SetFlashlight -> {
                val (ok, msg) = controller.setFlashlight(command.enabled)
                CommandExecutionResult(msg, ActionBadge.FLASHLIGHT, ok)
            }

            is ParsedCommand.AdjustVolume -> CommandExecutionResult(
                controller.adjustVolume(command.direction),
                ActionBadge.VOLUME
            )

            is ParsedCommand.SetVolumePercent -> CommandExecutionResult(
                controller.setVolumePercent(command.percent),
                ActionBadge.VOLUME
            )

            is ParsedCommand.SetMute -> CommandExecutionResult(
                controller.setMute(command.muted),
                ActionBadge.VOLUME
            )

            is ParsedCommand.AdjustBrightness -> {
                val (ok, msg) = controller.adjustBrightness(command.direction)
                CommandExecutionResult(msg, ActionBadge.BRIGHTNESS, ok)
            }

            is ParsedCommand.SetBrightnessPercent -> {
                val (ok, msg) = controller.setBrightnessPercent(command.percent)
                CommandExecutionResult(msg, ActionBadge.BRIGHTNESS, ok)
            }

            is ParsedCommand.SetRingerMode -> {
                val (ok, msg) = controller.setRingerMode(command.mode)
                CommandExecutionResult(msg, ActionBadge.RINGER, ok)
            }

            is ParsedCommand.OpenApp -> {
                val (ok, msg) = controller.openApp(command.appQuery)
                CommandExecutionResult(msg, ActionBadge.APP, ok)
            }

            ParsedCommand.OpenCamera -> {
                val (ok, msg) = controller.openCamera()
                CommandExecutionResult(msg, ActionBadge.APP, ok)
            }

            ParsedCommand.TakePhoto -> {
                val (ok, msg) = controller.openCamera(capture = true)
                CommandExecutionResult(msg, ActionBadge.APP, ok)
            }

            ParsedCommand.OpenSelfieCamera -> {
                val (ok, msg) = controller.openCamera(selfie = true)
                CommandExecutionResult(msg, ActionBadge.APP, ok)
            }

            is ParsedCommand.CallTarget -> {
                val (ok, msg) = controller.callTarget(command.target, settings.directCallEnabled)
                CommandExecutionResult(msg, ActionBadge.CALL, ok)
            }

            is ParsedCommand.SendWhatsApp -> {
                val (ok, msg) = controller.sendWhatsApp(command.target, command.message)
                CommandExecutionResult(msg, ActionBadge.MESSAGE, ok)
            }

            is ParsedCommand.SendSms -> {
                val (ok, msg) = controller.sendSms(command.target, command.message)
                CommandExecutionResult(msg, ActionBadge.MESSAGE, ok)
            }

            is ParsedCommand.SearchGoogle -> {
                val (ok, msg) = controller.searchGoogle(command.query)
                CommandExecutionResult(msg, ActionBadge.SEARCH, ok)
            }

            is ParsedCommand.SearchYouTube -> {
                val (ok, msg) = controller.searchYouTube(command.query)
                CommandExecutionResult(msg, ActionBadge.SEARCH, ok)
            }

            is ParsedCommand.OpenMaps -> {
                val (ok, msg) = controller.openMaps(command.destination)
                CommandExecutionResult(msg, ActionBadge.MAPS, ok)
            }

            is ParsedCommand.OpenSettingsPanel -> {
                val (ok, msg) = controller.openSettingsPanel(command.panel)
                CommandExecutionResult(msg, ActionBadge.SETTINGS, ok)
            }

            is ParsedCommand.SaveNote -> {
                notesStore.add(command.content)
                CommandExecutionResult("تم، حفظت لك ملاحظة: «${command.content}».", ActionBadge.NOTE)
            }

            ParsedCommand.ReadNotes -> {
                val notes = notesStore.getAll()
                val reply = if (notes.isEmpty()) {
                    "ما عندك ملاحظات محفوظة حالياً."
                } else {
                    val preview = notes.take(4).mapIndexed { i, n -> "${i + 1}. ${n.text}" }.joinToString(" | ")
                    "عندك ${notes.size} ملاحظات: $preview"
                }
                CommandExecutionResult(reply, ActionBadge.NOTE)
            }

            ParsedCommand.ClearNotes -> {
                notesStore.clear()
                CommandExecutionResult("مسحت كل الملاحظات المحفوظة.", ActionBadge.NOTE)
            }

            is ParsedCommand.Calculate -> CommandExecutionResult(
                "${command.expression} = ${command.formattedResult}",
                ActionBadge.CALC
            )

            is ParsedCommand.GlobalAction -> executeAccessibilityAction(command.action)

            is ParsedCommand.Unknown -> {
                if (settings.geminiApiKey.isNotBlank()) {
                    CommandExecutionResult("", ActionBadge.AI, shouldAskAi = true)
                } else {
                    CommandExecutionResult(
                        "ما فهمت أمر «${command.rawText}» بشكل مباشر. جرّب مثلاً: كم الساعة، عيّن وقت 5 دقايق، شغّل الفلاش، أو افتح يوتيوب. وإذا بدك إجابات ذكاء اصطناعي لأي سؤال، أضف مفتاح Gemini من الإعدادات.",
                        ActionBadge.NONE,
                        isSuccess = false
                    )
                }
            }
        }
    }

    private fun executeAccessibilityAction(action: AccessibilityActionType): CommandExecutionResult {
        val service = AwnAccessibilityService.instance
        if (service == null) {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }
            return CommandExecutionResult(
                "عشان أتحكم بالشاشة (رجوع، هوم، سكرين شوت، قفل، تمرير)، فعّل «mouth AI - التحكم المتقدم بالشاشة» من إعدادات تسهيلات الاستخدام.",
                ActionBadge.ACCESSIBILITY,
                isSuccess = false
            )
        }

        val (ok, msg) = when (action) {
            AccessibilityActionType.BACK -> service.performBack() to "رجعت خطوة للخلف."
            AccessibilityActionType.HOME -> service.performHome() to "رحت للشاشة الرئيسية."
            AccessibilityActionType.RECENTS -> service.performRecents() to "فتحت التطبيقات الأخيرة."
            AccessibilityActionType.NOTIFICATIONS -> service.openNotifications() to "نزّلت شريط الإشعارات."
            AccessibilityActionType.QUICK_SETTINGS -> service.openQuickSettings() to "فتحت الإعدادات السريعة."
            AccessibilityActionType.SCREENSHOT -> service.takeScreenshot() to "أخذت لقطة شاشة."
            AccessibilityActionType.LOCK_SCREEN -> service.lockScreen() to "قفلت الشاشة."
            AccessibilityActionType.SCROLL_DOWN -> service.scrollDown() to "نزلت لتحت."
            AccessibilityActionType.SCROLL_UP -> service.scrollUp() to "طلعت لفوق."
        }
        return CommandExecutionResult(
            if (ok) msg else "هذا الإجراء غير مدعوم على إصدار أندرويد الحالي.",
            ActionBadge.ACCESSIBILITY,
            ok
        )
    }

    private fun buildSpokenTimeReply(): String {
        val cal = Calendar.getInstance()
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val period = when {
            hour24 in 5..11 -> "الصبح"
            hour24 in 12..15 -> "الظهر"
            hour24 in 16..18 -> "العصر"
            else -> "بالليل"
        }
        val minText = minute.toString().padStart(2, '0')
        return when (minute) {
            0 -> "الساعة هلأ $hour12 تماماً $period."
            15 -> "الساعة هلأ $hour12 وربع $period ($hour12:$minText)."
            30 -> "الساعة هلأ $hour12 ونص $period ($hour12:$minText)."
            45 -> {
                val nextHour = if (hour12 == 12) 1 else hour12 + 1
                "الساعة هلأ $nextHour إلا ربع $period ($hour12:$minText)."
            }
            else -> "الساعة هلأ $hour12:$minText $period."
        }
    }
}
