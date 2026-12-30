package com.awn.assistant.engine

import java.util.Calendar

object ArabicNumberParser {

    fun normalizeDigits(input: String): String {
        val map = mapOf(
            '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
            '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9',
            '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
            '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9'
        )
        return buildString(input.length) {
            for (ch in input) append(map[ch] ?: ch)
        }
    }

    fun normalizeArabic(input: String): String {
        var s = normalizeDigits(input.trim().lowercase())
        // Remove tashkeel (diacritics) and tatweel
        s = s.replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
        // Unify alef forms, taa marbuta, and alef maqsura
        s = s.replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
        // Normalize punctuation to spaces except : . + - * / %
        s = s.replace(Regex("[؟?,!،؛\"'()]"), " ")
        s = s.replace(Regex("\\s+"), " ").trim()
        return s
    }

    private val numberWords = mapOf(
        "صفر" to 0,
        "واحد" to 1, "وحده" to 1, "واحده" to 1,
        "اثنين" to 2, "اتنين" to 2, "تنين" to 2, "اثنتين" to 2, "ثنتين" to 2,
        "ثلاثه" to 3, "ثلاث" to 3, "تلاته" to 3, "تلات" to 3, "ثلت" to 3,
        "اربعه" to 4, "اربع" to 4,
        "خمسه" to 5, "خمس" to 5,
        "سته" to 6, "ست" to 6,
        "سبعه" to 7, "سبع" to 7,
        "ثمانيه" to 8, "ثماني" to 8, "ثمان" to 8, "تمانيه" to 8, "تمان" to 8,
        "تسعه" to 9, "تسع" to 9,
        "عشره" to 10, "عشر" to 10,
        "احدعش" to 11, "حداشر" to 11, "احداشر" to 11, "احدي عشر" to 11, "احد عشر" to 11,
        "اثنعش" to 12, "طناشر" to 12, "اتناشر" to 12, "اثنا عشر" to 12, "اثني عشر" to 12,
        "ثلاثطعش" to 13, "تلتعش" to 13, "تلاتاشر" to 13,
        "اربعطعش" to 14, "اربعتاشر" to 14,
        "خمسطعش" to 15, "خمستاشر" to 15,
        "ستطعش" to 16, "ستاشر" to 16,
        "سبعطعش" to 17, "سبعتاشر" to 17,
        "ثمنطعش" to 18, "تمنتاشر" to 18,
        "تسعطعش" to 19, "تسعتاشر" to 19,
        "عشرين" to 20, "عشرون" to 20,
        "ثلاثين" to 30, "تلاتين" to 30, "ثلاثون" to 30,
        "اربعين" to 40, "اربعون" to 40,
        "خمسين" to 50, "خمسون" to 50,
        "ستين" to 60, "ستون" to 60,
        "سبعين" to 70, "سبعون" to 70,
        "ثمانين" to 80, "تمانين" to 80, "ثمانون" to 80,
        "تسعين" to 90, "تسعون" to 90,
        "ميه" to 100, "مائه" to 100, "مئه" to 100
    )

    fun extractFirstNumber(text: String): Int? {
        val norm = normalizeArabic(text)
        Regex("\\b(\\d+)\\b").find(norm)?.let {
            return it.groupValues[1].toIntOrNull()
        }
        // Check compound words like "خمسه وعشرين"
        val compound = Regex("(\\S+)\\s+و(\\S+)").find(norm)
        if (compound != null) {
            val a = numberWords[compound.groupValues[1]]
            val b = numberWords[compound.groupValues[2]]
            if (a != null && b != null) return a + b
        }
        val tokens = norm.split(' ')
        for (token in tokens) {
            val cleaned = token.removePrefix("ال").removePrefix("ب").removePrefix("و")
            numberWords[token]?.let { return it }
            numberWords[cleaned]?.let { return it }
        }
        return null
    }

    /**
     * Parses spoken Arabic timer durations into total seconds.
     * Supports: "5 دقايق", "نص ساعه", "ربع ساعه", "ساعه ونص", "دقيقتين", "30 ثانيه", "ساعتين و10 دقايق".
     */
    fun parseDurationSeconds(normalized: String): Int? {
        var total = 0
        var matched = false

        // Hours
        when {
            normalized.contains("ساعتين") -> {
                total += 7200; matched = true
            }
            normalized.contains("نص ساعه") || normalized.contains("نصف ساعه") -> {
                total += 1800; matched = true
            }
            normalized.contains("ربع ساعه") -> {
                total += 900; matched = true
            }
            normalized.contains("ثلث ساعه") || normalized.contains("تلت ساعه") -> {
                total += 1200; matched = true
            }
            Regex("(\\d+|واحد|وحده|واحده|ثلاث|تلات|اربع|خمس|ست|سبع|ثمان|تمان|تسع|عشر)?\\s*(ساعات|ساعه)").containsMatchIn(normalized) -> {
                val m = Regex("(\\d+|واحد|وحده|واحده|ثلاث|تلات|اربع|خمس|ست|سبع|ثمان|تمان|تسع|عشر)?\\s*(ساعات|ساعه)").find(normalized)
                if (m != null) {
                    val rawNum = m.groupValues[1]
                    val hours = when {
                        rawNum.isBlank() -> 1
                        else -> rawNum.toIntOrNull() ?: numberWords[rawNum] ?: 1
                    }
                    total += hours * 3600
                    matched = true
                }
            }
        }

        // Minutes
        when {
            normalized.contains("دقيقتين") -> {
                total += 120; matched = true
            }
            normalized.contains("نص دقيقه") || normalized.contains("نصف دقيقه") -> {
                total += 30; matched = true
            }
            normalized.contains("ربع دقيقه") -> {
                total += 15; matched = true
            }
            else -> {
                val m = Regex("(\\d+|وحده|واحده|ثلاث|تلات|اربع|خمس|ست|سبع|ثمان|تمان|تسع|عشر|عشرين|ثلاثين|تلاتين|اربعين|خمسين|خمسه|سته|سبعه|ثمانيه|تسعه|عشره|ثلاثه|تلاته|اربعه)?\\s*(دقايق|دقائق|دقيقه)").find(normalized)
                if (m != null) {
                    val rawNum = m.groupValues[1]
                    val mins = when {
                        rawNum.isBlank() -> 1
                        else -> rawNum.toIntOrNull() ?: numberWords[rawNum] ?: 1
                    }
                    total += mins * 60
                    matched = true
                }
            }
        }

        // Seconds
        when {
            normalized.contains("ثانيتين") -> {
                total += 2; matched = true
            }
            else -> {
                val m = Regex("(\\d+|خمس|عشر|عشرين|ثلاثين|تلاتين|اربعين|خمسين|خمسه|عشره|خمسطعش|خمستاشر|ستين)?\\s*(ثواني|ثانيه)").find(normalized)
                if (m != null) {
                    val rawNum = m.groupValues[1]
                    val secs = when {
                        rawNum.isBlank() -> 1
                        else -> rawNum.toIntOrNull() ?: numberWords[rawNum] ?: 1
                    }
                    total += secs
                    matched = true
                }
            }
        }

        // Fractional additions ("ساعه ونص", "دقيقه ونص", "ساعه وربع")
        if (matched && Regex("(ساعه|ساعتين)\\s+ونص").containsMatchIn(normalized)) {
            total += 1800
        } else if (matched && Regex("(ساعه|ساعتين)\\s+وربع").containsMatchIn(normalized)) {
            total += 900
        } else if (matched && Regex("(ساعه|ساعتين)\\s+وثلث").containsMatchIn(normalized)) {
            total += 1200
        } else if (matched && Regex("دقيقه\\s+ونص").containsMatchIn(normalized)) {
            total += 30
        }

        // Fallback: "عين وقت 5" -> assume minutes
        if (!matched) {
            val num = extractFirstNumber(normalized)
            if (num != null && num > 0) {
                total = num * 60
                matched = true
            }
        }

        return if (matched && total > 0) total else null
    }

    /**
     * Parses alarm time (24h hour & minute).
     * Supports: "7:30", "الساعه 7 الصبح", "عالسبعه ونص بالليل", "بعد ساعه", "بعد نص ساعه", "الساعه تسعه الا ربع".
     */
    fun parseAlarmTime(normalized: String): Pair<Int, Int>? {
        // Relative alarm: "بعد ساعه / بعد نص ساعه / بعد 20 دقيقه"
        if (normalized.contains("بعد ")) {
            val afterPart = normalized.substringAfter("بعد ")
            val durationSec = parseDurationSeconds(afterPart)
            if (durationSec != null && durationSec >= 60) {
                val cal = Calendar.getInstance()
                cal.add(Calendar.SECOND, durationSec)
                return cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
            }
        }

        val isPm = listOf("مسا", "مساء", "بالليل", "الليل", "ليل", "العصر", "عصر", "المغرب", "مغرب", "الضهر", "الظهر", "pm")
            .any { normalized.contains(it) }
        val isAm = listOf("الصبح", "صبح", "صباحا", "صباح", "الفجر", "فجر", "am")
            .any { normalized.contains(it) }

        var hour: Int? = null
        var minute = 0

        // Exact HH:MM format
        val hhmm = Regex("\\b(\\d{1,2})\\s*:\\s*(\\d{1,2})\\b").find(normalized)
        if (hhmm != null) {
            hour = hhmm.groupValues[1].toIntOrNull()
            minute = hhmm.groupValues[2].toIntOrNull() ?: 0
        } else {
            // Spoken hour (handle "عالسبعه" -> "السبعه" -> "سبعه")
            val hourRegex = Regex("(?:الساعه|ساعه|علي|ع|على)\\s+(?:ال)?(\\d{1,2}|واحده|وحده|ثنتين|اثنتين|تنتين|تنين|ثلاثه|تلاته|ثلاث|تلات|اربعه|اربع|خمسه|خمس|سته|ست|سبعه|سبع|ثمانيه|تمانيه|ثمان|تمان|تسعه|تسع|عشره|عشر|حداشر|احدعش|احداشر|طناشر|اثنعش|اتناشر)")
            val hm = hourRegex.find(normalized)
            if (hm != null) {
                val token = hm.groupValues[1]
                hour = token.toIntOrNull() ?: numberWords[token]
            } else {
                hour = extractFirstNumber(normalized)
            }

            // Spoken minute modifiers
            when {
                normalized.contains("ونص") || normalized.contains("ونصف") -> minute = 30
                normalized.contains("وربع") -> minute = 15
                normalized.contains("وثلث") || normalized.contains("وتلت") -> minute = 20
                normalized.contains("وخمسه") -> minute = 5
                normalized.contains("وعشره") -> minute = 10
                normalized.contains("الا ربع") -> {
                    if (hour != null) {
                        hour = if (hour == 1) 12 else hour - 1
                        minute = 45
                    }
                }
                normalized.contains("الا ثلث") || normalized.contains("الا تلت") -> {
                    if (hour != null) {
                        hour = if (hour == 1) 12 else hour - 1
                        minute = 40
                    }
                }
                normalized.contains("الا عشره") -> {
                    if (hour != null) {
                        hour = if (hour == 1) 12 else hour - 1
                        minute = 50
                    }
                }
                normalized.contains("الا خمسه") -> {
                    if (hour != null) {
                        hour = if (hour == 1) 12 else hour - 1
                        minute = 55
                    }
                }
            }
        }

        val h = hour ?: return null
        if (h !in 0..23 || minute !in 0..59) return null

        val finalHour = when {
            isPm && h in 1..11 -> h + 12
            isAm && h == 12 -> 0
            !isPm && !isAm && h in 1..11 -> {
                // Pick the next upcoming occurrence (AM or PM)
                val now = Calendar.getInstance()
                val amCandidate = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, h)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                }
                if (amCandidate.after(now)) h else h + 12
            }
            else -> h
        }

        return finalHour to minute
    }

    fun formatDurationArabic(totalSeconds: Int): String {
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        val parts = mutableListOf<String>()
        if (h > 0) parts.add(if (h == 1) "ساعة" else if (h == 2) "ساعتين" else "$h ساعات")
        if (m > 0) parts.add(if (m == 1) "دقيقة" else if (m == 2) "دقيقتين" else "$m دقائق")
        if (s > 0) parts.add(if (s == 1) "ثانية" else if (s == 2) "ثانيتين" else "$s ثانية")
        return parts.joinToString(" و ")
    }
}
