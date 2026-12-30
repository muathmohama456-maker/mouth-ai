package com.awn.assistant.engine

import com.awn.assistant.model.AccessibilityActionType
import com.awn.assistant.model.ParsedCommand
import com.awn.assistant.model.RingerTarget
import com.awn.assistant.model.SettingsPanelType
import java.text.DecimalFormat

object ArabicCommandParser {

    fun parse(rawInput: String): ParsedCommand {
        val raw = rawInput.trim()
        if (raw.isEmpty()) return ParsedCommand.Unknown("")

        val norm = ArabicNumberParser.normalizeArabic(raw)

        // 1. Greetings
        if (isGreeting(norm)) {
            return ParsedCommand.Greeting("أهلاً وسهلاً! أنا mouth AI، جاهز أتحكم بتلفونك. احكيلي شو بدك أعمل؟")
        }

        // 2. Help / Capabilities
        if (matchesAny(norm, listOf("شو بتعمل", "شو بتقدر تعمل", "مساعده", "الاوامر", "كيف اشتغل", "شو اوامرك"))) {
            return ParsedCommand.Help
        }

        // 3. Time & Date
        if (matchesAny(norm, listOf("كم الساعه", "قديش الساعه", "شو الساعه", "شو الوقت", "الوقت الان", "الساعه كم", "الساعه قديش", "اعطيني الوقت"))) {
            return ParsedCommand.GetTime
        }
        if (matchesAny(norm, listOf("كم التاريخ", "شو التاريخ", "تاريخ اليوم", "شو اليوم", "اي يوم اليوم", "اي يوم احنا"))) {
            return ParsedCommand.GetDate
        }

        // 4. Battery & Device status
        if (matchesAny(norm, listOf("كم البطاريه", "قديش البطاريه", "قديش الشحن", "كم الشحن", "نسبه البطاريه", "البطاريه كم", "الشحن كم"))) {
            return ParsedCommand.GetBattery
        }
        if (matchesAny(norm, listOf("حاله الجهاز", "ملخص الجهاز", "معلومات الجهاز", "تقرير الجهاز", "وضع الجهاز"))) {
            return ParsedCommand.GetDeviceStatus
        }

        // 5. Show Alarms / Timers
        if (matchesAny(norm, listOf("اعرض المنبهات", "ورجيني المنبهات", "شو المنبهات", "افتح المنبهات", "قائمه المنبهات"))) {
            return ParsedCommand.ShowAlarms
        }
        if (matchesAny(norm, listOf("اعرض الموقتات", "ورجيني الموقتات", "افتح الموقت", "افتح التايمر", "الموقتات"))) {
            return ParsedCommand.ShowTimers
        }

        // 6. Alarms (must check before generic timer when explicit alarm words are present)
        if (matchesAny(norm, listOf("منبه", "صحيني", "فيقني", "نبهني", "ايقظني"))) {
            val time = ArabicNumberParser.parseAlarmTime(norm)
            if (time != null) {
                return ParsedCommand.SetAlarm(time.first, time.second, extractOptionalLabel(raw))
            }
            // If user says "نبهني بعد 5 دقايق" and duration parsed cleanly
            val dur = ArabicNumberParser.parseDurationSeconds(norm)
            if (dur != null && dur > 0) {
                return ParsedCommand.SetTimer(dur, extractOptionalLabel(raw))
            }
            return ParsedCommand.ShowAlarms
        }

        // 7. Timers ("عين وقت", "حط مؤقت", "تايمر", "عداد")
        if (matchesAny(norm, listOf("موقت", "تايمر", "عداد", "عين وقت", "اضبط وقت", "حط وقت", "شغل وقت", "وقت ل"))) {
            val seconds = ArabicNumberParser.parseDurationSeconds(norm)
            return if (seconds != null) {
                ParsedCommand.SetTimer(seconds, "مؤقّت mouth AI")
            } else {
                ParsedCommand.ShowTimers
            }
        }

        // 8. Flashlight
        if (matchesAny(norm, listOf("الفلاش", "فلاش", "الكشاف", "كشاف", "الضو", "الضوء", "ضو التلفون", "اضاءه الكاميرا"))) {
            val turnOff = matchesAny(norm, listOf("طفي", "اطفي", "سكر", "اقفل", "وقف", "اغلق", "ايقاف"))
            val turnOn = matchesAny(norm, listOf("شغل", "افتح", "ولع", "تفعيل", "تشغيل"))
            return when {
                turnOff -> ParsedCommand.SetFlashlight(false)
                turnOn -> ParsedCommand.SetFlashlight(true)
                else -> ParsedCommand.SetFlashlight(true)
            }
        }

        // 9. Accessibility Global Actions (Back, Home, Recents, Notifications, Screenshot, Lock, Scroll)
        if (matchesAny(norm, listOf("لقطه شاشه", "سكرين شوت", "صور الشاشه", "خذ سكرين"))) {
            return ParsedCommand.GlobalAction(AccessibilityActionType.SCREENSHOT)
        }
        if (matchesAny(norm, listOf("اقفل الشاشه", "قفل الشاشه", "سكر الشاشه"))) {
            return ParsedCommand.GlobalAction(AccessibilityActionType.LOCK_SCREEN)
        }
        if (matchesAny(norm, listOf("نزل الاشعارات", "افتح الاشعارات", "شريط الاشعارات", "اسحب الشريط", "ورجيني الاشعارات"))) {
            return ParsedCommand.GlobalAction(AccessibilityActionType.NOTIFICATIONS)
        }
        if (matchesAny(norm, listOf("الاعدادات السريعه", "لوحه التحكم السريعه", "الشريط السريع"))) {
            return ParsedCommand.GlobalAction(AccessibilityActionType.QUICK_SETTINGS)
        }
        if (matchesAny(norm, listOf("التطبيقات الاخيره", "اخر التطبيقات", "البرامج المفتوحه"))) {
            return ParsedCommand.GlobalAction(AccessibilityActionType.RECENTS)
        }
        if (matchesAny(norm, listOf("الصفحه الرئيسيه", "الشاشه الرئيسيه", "روح عالهوم", "هوم", "ارجع للرئيسيه"))) {
            return ParsedCommand.GlobalAction(AccessibilityActionType.HOME)
        }
        if (matchesAny(norm, listOf("انزل لتحت", "اسحب لتحت", "مرر لتحت", "انزل للاسفل"))) {
            return ParsedCommand.GlobalAction(AccessibilityActionType.SCROLL_DOWN)
        }
        if (matchesAny(norm, listOf("اطلع لفوق", "اسحب لفوق", "مرر لفوق", "اطلع للاعلي"))) {
            return ParsedCommand.GlobalAction(AccessibilityActionType.SCROLL_UP)
        }
        if (norm == "رجوع" || norm == "ارجع" || norm == "ارجع لورا" || norm == "خطوه لورا") {
            return ParsedCommand.GlobalAction(AccessibilityActionType.BACK)
        }

        // 10. Ringer mode (Silent / Vibrate / Normal)
        if (matchesAny(norm, listOf("صامت", "سايلنت", "بدون صوت", "اكتم الرنين"))) {
            return ParsedCommand.SetRingerMode(RingerTarget.SILENT)
        }
        if (matchesAny(norm, listOf("هزاز", "اهتزاز", "فايبريشن"))) {
            return ParsedCommand.SetRingerMode(RingerTarget.VIBRATE)
        }
        if (matchesAny(norm, listOf("رجع الرنين", "وضع عادي", "شغل الرنين", "الغ الكتم", "فك الكتم", "فك الصامت", "شيل الصامت"))) {
            return ParsedCommand.SetRingerMode(RingerTarget.NORMAL)
        }

        // 11. Brightness
        if (matchesAny(norm, listOf("السطوع", "سطوع", "الاضاءه", "اضاءه الشاشه", "ضو الشاشه", "سطوع الشاشه"))) {
            val pct = parsePercentOrLevel(norm)
            if (pct != null) return ParsedCommand.SetBrightnessPercent(pct)
            if (matchesAny(norm, listOf("علي", "ارفع", "زيد", "قوي", "اعلي"))) {
                return ParsedCommand.AdjustBrightness(+1)
            }
            if (matchesAny(norm, listOf("وطي", "نزل", "خفف", "قلل", "اخفض"))) {
                return ParsedCommand.AdjustBrightness(-1)
            }
            return ParsedCommand.OpenSettingsPanel(SettingsPanelType.BRIGHTNESS)
        }

        // 12. Volume
        if (matchesAny(norm, listOf("الصوت", "صوت"))) {
            if (matchesAny(norm, listOf("اكتم", "كتم", "اسكت", "طفي الصوت", "سكر الصوت"))) {
                return ParsedCommand.SetMute(true)
            }
            if (matchesAny(norm, listOf("شغل الصوت", "رجع الصوت", "فك الكتم", "الغ الكتم"))) {
                return ParsedCommand.SetMute(false)
            }
            val pct = parsePercentOrLevel(norm)
            if (pct != null) return ParsedCommand.SetVolumePercent(pct)
            if (matchesAny(norm, listOf("علي", "ارفع", "زيد", "اعلي", "قوي"))) {
                return ParsedCommand.AdjustVolume(+1)
            }
            if (matchesAny(norm, listOf("وطي", "نزل", "خفف", "قلل", "اخفض"))) {
                return ParsedCommand.AdjustVolume(-1)
            }
            return ParsedCommand.OpenSettingsPanel(SettingsPanelType.VOLUME)
        }

        // 13. Notes & Reminders
        if (matchesAny(norm, listOf("امسح الملاحظات", "احذف الملاحظات", "نظف الملاحظات", "امسح كل الملاحظات"))) {
            return ParsedCommand.ClearNotes
        }
        if (matchesAny(norm, listOf("اقرا ملاحظاتي", "شو ملاحظاتي", "ورجيني ملاحظاتي", "افتح الملاحظات", "اعرض الملاحظات"))) {
            return ParsedCommand.ReadNotes
        }
        val notePrefixes = listOf("سجل ملاحظه ", "احفظ ملاحظه ", "اكتب ملاحظه ", "ملاحظه ", "سجل تذكير ", "احفظ تذكير ", "ذكرني ", "تذكير ")
        for (prefix in notePrefixes) {
            if (norm.startsWith(prefix)) {
                val content = norm.removePrefix(prefix).trim()
                if (content.isNotEmpty()) return ParsedCommand.SaveNote(content)
            }
        }

        // 14. WhatsApp message
        val waTrigger = listOf("ابعث واتساب ل", "ارسل واتساب ل", "راسل واتساب ", "رساله واتساب ل", "واتساب ل")
        for (t in waTrigger) {
            val idx = norm.indexOf(t)
            if (idx != -1) {
                val rest = norm.substring(idx + t.length).trim()
                val (target, msg) = splitTargetAndMessage(rest)
                if (target.isNotEmpty()) return ParsedCommand.SendWhatsApp(target, msg)
            }
        }

        // 15. SMS message
        val smsTrigger = listOf("ابعث رساله ل", "ارسل رساله ل", "رساله ل", "ابعث مسج ل", "ارسل مسج ل")
        for (t in smsTrigger) {
            val idx = norm.indexOf(t)
            if (idx != -1) {
                val rest = norm.substring(idx + t.length).trim()
                val (target, msg) = splitTargetAndMessage(rest)
                if (target.isNotEmpty()) return ParsedCommand.SendSms(target, msg)
            }
        }

        // 16. Phone Call
        val callPrefixes = listOf("اتصل علي ", "اتصل على ", "اتصل ب ", "اتصل ب", "اتصل ", "رن علي ", "دق علي ", "مكالمه ل ")
        for (p in callPrefixes) {
            val np = ArabicNumberParser.normalizeArabic(p) + " "
            if (norm.startsWith(np) || (p.endsWith("ب") && norm.startsWith("اتصل ب"))) {
                val target = norm
                    .removePrefix(np)
                    .removePrefix("اتصل ب")
                    .removePrefix("ل")
                    .trim()
                if (target.isNotEmpty()) return ParsedCommand.CallTarget(target)
            }
        }

        // 17. Camera shortcuts
        if (matchesAny(norm, listOf("افتح السيلفي", "صورني سيلفي", "كاميرا اماميه", "سيلفي"))) {
            return ParsedCommand.OpenSelfieCamera
        }
        if (matchesAny(norm, listOf("خذ صوره", "صور صوره", "التقط صوره", "صور"))) {
            return ParsedCommand.TakePhoto
        }

        // 18. YouTube search / play
        val ytPrefixes = listOf("دور علي يوتيوب عن ", "ابحث في يوتيوب عن ", "ابحث علي يوتيوب عن ", "شغل علي يوتيوب ", "افتح يوتيوب علي ")
        for (p in ytPrefixes) {
            if (norm.contains(p)) {
                val q = norm.substringAfter(p).trim()
                if (q.isNotEmpty()) return ParsedCommand.SearchYouTube(q)
            }
        }
        if (norm.startsWith("شغل ") && norm.contains("يوتيوب")) {
            val q = norm.removePrefix("شغل ")
                .replace("علي يوتيوب", "")
                .replace("في يوتيوب", "")
                .replace("باليوتيوب", "")
                .replace("يوتيوب", "")
                .trim()
            if (q.isNotEmpty()) return ParsedCommand.SearchYouTube(q)
        }

        // 19. Google search
        val googlePrefixes = listOf("ابحث في جوجل عن ", "ابحث عن ", "دور في جوجل عن ", "دور علي جوجل عن ", "دور علي ", "ابحث لي عن ")
        for (p in googlePrefixes) {
            if (norm.startsWith(p)) {
                val q = norm.removePrefix(p).trim()
                if (q.isNotEmpty()) return ParsedCommand.SearchGoogle(q)
            }
        }

        // 20. Maps navigation
        val mapPrefixes = listOf("وديني علي ", "خذني علي ", "افتح الخرائط علي ", "افتح الخرايط علي ", "وين موقع ", "طريق الي ", "اتجاهات الي ")
        for (p in mapPrefixes) {
            if (norm.startsWith(p)) {
                val dest = norm.removePrefix(p).trim()
                if (dest.isNotEmpty()) return ParsedCommand.OpenMaps(dest)
            }
        }

        // 21. System Settings shortcuts
        detectSettingsPanel(norm)?.let { return ParsedCommand.OpenSettingsPanel(it) }

        // 22. Open App ("افتح ...", "شغل ...")
        val openPrefixes = listOf("افتح تطبيق ", "افتح برنامج ", "افتح ", "شغل تطبيق ", "شغل برنامج ", "شغل ")
        for (p in openPrefixes) {
            if (norm.startsWith(p)) {
                val target = norm.removePrefix(p).trim()
                if (target.isNotEmpty()) {
                    if (target.contains("كاميرا")) return ParsedCommand.OpenCamera
                    return ParsedCommand.OpenApp(target)
                }
            }
        }

        // 23. Calculator (spoken Arabic math)
        tryCalculate(norm)?.let { (expr, formatted) ->
            return ParsedCommand.Calculate(expr, formatted)
        }

        return ParsedCommand.Unknown(raw)
    }

    private fun isGreeting(norm: String): Boolean {
        val exact = listOf(
            "مرحبا", "اهلا", "هلا", "سلام", "السلام عليكم", "صباح الخير", "مساء الخير",
            "كيفك", "شو اخبارك", "يعطيك العافيه", "يسعد مساك", "يسعد صباحك", "mouth ai", "يا mouth ai", "ماوث اي اي"
        )
        return exact.any { norm == it || norm.startsWith("$it ") && norm.split(' ').size <= 3 }
    }

    private fun detectSettingsPanel(norm: String): SettingsPanelType? {
        val asksSettings = matchesAny(norm, listOf("اعدادات", "واي فاي", "الواي فاي", "انترنت", "بيانات الهاتف", "بلوتوث", "البلوتوث", "نقطه الاتصال", "الهوت سبوت", "الموقع", "gps", "وضع الطيران"))
        if (!asksSettings) return null
        return when {
            matchesAny(norm, listOf("واي فاي", "الواي فاي", "wifi")) -> SettingsPanelType.WIFI
            matchesAny(norm, listOf("بيانات", "انترنت", "النت")) -> SettingsPanelType.INTERNET
            matchesAny(norm, listOf("بلوتوث", "bluetooth")) -> SettingsPanelType.BLUETOOTH
            matchesAny(norm, listOf("نقطه الاتصال", "هوت سبوت", "مشاركه الانترنت")) -> SettingsPanelType.HOTSPOT
            matchesAny(norm, listOf("الموقع", "جي بي اس", "gps")) -> SettingsPanelType.LOCATION
            matchesAny(norm, listOf("طيران", "وضع الطيران")) -> SettingsPanelType.AIRPLANE
            matchesAny(norm, listOf("البطاريه")) -> SettingsPanelType.BATTERY
            matchesAny(norm, listOf("الصوت")) -> SettingsPanelType.VOLUME
            matchesAny(norm, listOf("السطوع", "الشاشه", "الاضاءه")) -> SettingsPanelType.BRIGHTNESS
            matchesAny(norm, listOf("الاعدادات", "اعدادات")) -> SettingsPanelType.GENERAL
            else -> null
        }
    }

    private fun parsePercentOrLevel(norm: String): Int? {
        return when {
            matchesAny(norm, listOf("فل", "اقصي", "علي الاخر", "اعلي شي", "ميه بالميه")) -> 100
            matchesAny(norm, listOf("النص", "نص")) -> 50
            matchesAny(norm, listOf("ربع")) -> 25
            matchesAny(norm, listOf("ثلاث ارباع", "تلت ارباع")) -> 75
            else -> {
                val n = ArabicNumberParser.extractFirstNumber(norm)
                if (n != null && n in 0..100 && (norm.contains("بالميه") || norm.contains("%") || norm.contains("علي ") || norm.contains("ل"))) {
                    n
                } else {
                    null
                }
            }
        }
    }

    private fun splitTargetAndMessage(rest: String): Pair<String, String> {
        // Check if user gave a phone number followed by message text
        val phoneMatch = Regex("^([+0-9٠-٩\\s]{7,15})\\s*(.*)$").find(rest)
        if (phoneMatch != null) {
            val number = phoneMatch.groupValues[1].trim()
            val msg = phoneMatch.groupValues[2]
                .removePrefix("وقله ")
                .removePrefix("وقول له ")
                .removePrefix("رساله ")
                .trim()
            return number to msg
        }
        val markers = listOf(" وقله ", " وقول له ", " وقليله ", " اكتب ", " نص ", " رساله ")
        for (m in markers) {
            if (rest.contains(m)) {
                val parts = rest.split(m, limit = 2)
                return parts[0].trim() to parts[1].trim()
            }
        }
        return rest.trim() to ""
    }

    private fun extractOptionalLabel(raw: String): String? {
        val norm = ArabicNumberParser.normalizeArabic(raw)
        val markers = listOf(" عشان ", " لـ ", " بعنوان ")
        for (m in markers) {
            if (norm.contains(m)) return norm.substringAfter(m).trim().takeIf { it.isNotEmpty() }
        }
        return null
    }

    private fun tryCalculate(norm: String): Pair<String, String>? {
        val cleaned = norm
            .replace("كم ", "")
            .replace("قديش ", "")
            .replace("احسب ", "")
            .replace("ناتج ", "")
            .replace("بالميه من", "%*")
            .replace("ضرب", "*")
            .replace("في ", "* ")
            .replace("×", "*")
            .replace("x", "*")
            .replace("تقسيم", "/")
            .replace("قسمه", "/")
            .replace("علي", "/")
            .replace("÷", "/")
            .replace("زايد", "+")
            .replace("زائد", "+")
            .replace("و", " ")
            .replace("ناقص", "-")
            .trim()

        val simple = Regex("^(-?\\d+(?:\\.\\d+)?)\\s*([+\\-*/])\\s*(-?\\d+(?:\\.\\d+)?)$").find(cleaned)
        if (simple != null) {
            val a = simple.groupValues[1].toDoubleOrNull() ?: return null
            val op = simple.groupValues[2]
            val b = simple.groupValues[3].toDoubleOrNull() ?: return null
            val result = when (op) {
                "+" -> a + b
                "-" -> a - b
                "*" -> a * b
                "/" -> if (b != 0.0) a / b else return null
                else -> return null
            }
            val df = DecimalFormat("#,##0.##")
            val opSymbol = when (op) {
                "*" -> "×"
                "/" -> "÷"
                else -> op
            }
            return "${df.format(a)} $opSymbol ${df.format(b)}" to df.format(result)
        }

        // Handle "قديش نص الـ 80؟" / "نص 80"
        val half = Regex("^نص\\s+(?:ال\\s*)?(\\d+(?:\\.\\d+)?)$").find(cleaned)
        if (half != null) {
            val n = half.groupValues[1].toDoubleOrNull() ?: return null
            val df = DecimalFormat("#,##0.##")
            return "نصف ${df.format(n)}" to df.format(n / 2.0)
        }

        return null
    }

    private fun matchesAny(text: String, keywords: List<String>): Boolean {
        return keywords.any { text.contains(it) }
    }
}
