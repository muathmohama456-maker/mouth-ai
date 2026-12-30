package com.awn.assistant.engine

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.awn.assistant.model.RingerTarget
import com.awn.assistant.model.SettingsPanelType
import java.net.URLEncoder
import kotlin.math.roundToInt

class DeviceController(private val context: Context) {

    private var flashlightOn = false

    fun setFlashlight(enabled: Boolean): Pair<Boolean, String> {
        return runCatching {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false to "ما لقيت فلاش متاح بهذا الجهاز."

            cameraManager.setTorchMode(cameraId, enabled)
            flashlightOn = enabled
            if (enabled) true to "تم، شغّلت الفلاش." else true to "تم، طفّيت الفلاش."
        }.getOrElse {
            false to "تعذّر التحكم بالفلاش حالياً. تأكد إن الكاميرا مش مفتوحة بتطبيق ثاني."
        }
    }

    fun isFlashlightOn(): Boolean = flashlightOn

    fun adjustVolume(direction: Int): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val adj = if (direction >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, adj, AudioManager.FLAG_SHOW_UI)
        val pct = getVolumePercent()
        return if (direction >= 0) "علّيت الصوت، صار تقريباً $pct%." else "وطّيت الصوت، صار تقريباً $pct%."
    }

    fun setVolumePercent(percent: Int): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val clamped = percent.coerceIn(0, 100)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = ((max * clamped) / 100f).roundToInt()
        am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
        return "ضبطت صوت الوسائط على $clamped%."
    }

    fun getVolumePercent(): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((cur * 100f) / max).roundToInt()
    }

    fun setMute(muted: Boolean): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val flag = if (muted) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, flag, AudioManager.FLAG_SHOW_UI)
        return if (muted) "كتمت صوت الوسائط." else "رجّعت صوت الوسائط."
    }

    fun setRingerMode(target: RingerTarget): Pair<Boolean, String> {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (target == RingerTarget.SILENT && !nm.isNotificationPolicyAccessGranted) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return false to "عشان أحط الموبايل صامت، فعّل صلاحية عدم الإزعاج لتطبيق mouth AI من الشاشة اللي فتحتلك إياها."
        }
        return runCatching {
            am.ringerMode = when (target) {
                RingerTarget.SILENT -> AudioManager.RINGER_MODE_SILENT
                RingerTarget.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
                RingerTarget.NORMAL -> AudioManager.RINGER_MODE_NORMAL
            }
            val msg = when (target) {
                RingerTarget.SILENT -> "تمام، حطيت الموبايل على الوضع الصامت."
                RingerTarget.VIBRATE -> "تمام، حطيت الموبايل على وضع الهزّاز."
                RingerTarget.NORMAL -> "تمام، رجّعت الموبايل للوضع العادي."
            }
            true to msg
        }.getOrElse {
            false to "تعذّر تغيير وضع الرنين. تأكد من صلاحية عدم الإزعاج."
        }
    }

    fun setBrightnessPercent(percent: Int): Pair<Boolean, String> {
        if (!Settings.System.canWrite(context)) {
            openWriteSettingsPermission()
            return false to "عشان أتحكم بسطوع الشاشة، اسمح لتطبيق mouth AI بتعديل إعدادات النظام من الصفحة اللي فتحتها."
        }
        val clamped = percent.coerceIn(5, 100)
        val value = ((clamped * 255f) / 100f).roundToInt().coerceIn(10, 255)
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
        return true to "ضبطت سطوع الشاشة على $clamped%."
    }

    fun adjustBrightness(direction: Int): Pair<Boolean, String> {
        if (!Settings.System.canWrite(context)) {
            openWriteSettingsPermission()
            return false to "اسمح لتطبيق mouth AI بتعديل إعدادات النظام أولاً عشان أقدر أرفع أو أوطّي السطوع."
        }
        val current = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(128)
        val next = (current + if (direction >= 0) 55 else -55).coerceIn(15, 255)
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, next)
        val pct = ((next * 100f) / 255f).roundToInt()
        return true to if (direction >= 0) "رفعت سطوع الشاشة إلى $pct%." else "خفّضت سطوع الشاشة إلى $pct%."
    }

    private fun openWriteSettingsPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun setAlarm(hour24: Int, minute: Int, message: String?): Pair<Boolean, String> {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour24)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, message ?: "منبّه mouth AI")
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            val period = if (hour24 >= 12) "مساءً" else "صباحاً"
            val minText = minute.toString().padStart(2, '0')
            true to "تم! عيّنت لك المنبّه على الساعة $hour12:$minText $period."
        }.getOrElse {
            false to "ما قدرت أفتح تطبيق الساعة لتعيين المنبّه."
        }
    }

    fun showAlarms(): Pair<Boolean, String> {
        val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true to "فتحت لك قائمة المنبهات."
        }.getOrElse {
            false to "تعذّر فتح قائمة المنبهات."
        }
    }

    fun setTimer(seconds: Int, message: String?): Pair<Boolean, String> {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, message ?: "مؤقّت mouth AI")
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true to "تم! شغّلت مؤقّت لمدة ${ArabicNumberParser.formatDurationArabic(seconds)}."
        }.getOrElse {
            false to "ما قدرت أفتح مؤقّت النظام على هذا الجهاز."
        }
    }

    fun showTimers(): Pair<Boolean, String> {
        val intent = Intent(AlarmClock.ACTION_SHOW_TIMERS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true to "فتحت لك المؤقتات."
        }.getOrElse {
            false to "تعذّر فتح المؤقتات."
        }
    }

    fun getBatteryInfo(): String {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        if (pct < 0) return "ما قدرت أقرأ نسبة البطارية حالياً."
        val stateText = if (charging) "والجهاز حالياً على الشاحن" else "ومش موصول بالشاحن"
        return "البطارية حالياً $pct% $stateText."
    }

    fun getDeviceSummary(): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val ringer = when (am.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "صامت"
            AudioManager.RINGER_MODE_VIBRATE -> "هزّاز"
            else -> "عادي"
        }
        val vol = getVolumePercent()
        val flash = if (flashlightOn) "شغّال" else "مطفي"
        return "${getBatteryInfo()} صوت الوسائط $vol%، وضع الرنين $ringer، والفلاش $flash."
    }

    fun openCamera(selfie: Boolean = false, capture: Boolean = false): Pair<Boolean, String> {
        val action = if (capture) MediaStore.ACTION_IMAGE_CAPTURE else MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA
        val intent = Intent(action).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (selfie) {
                putExtra("android.intent.extras.CAMERA_FACING", 1)
                putExtra("android.intent.extras.LENS_FACING_FRONT", 1)
                putExtra("android.intent.extra.USE_FRONT_CAMERA", true)
            }
        }
        return runCatching {
            context.startActivity(intent)
            true to if (selfie) "فتحت الكاميرا الأمامية." else "فتحت الكاميرا."
        }.getOrElse {
            false to "تعذّر فتح الكاميرا."
        }
    }

    fun openApp(rawQuery: String): Pair<Boolean, String> {
        val query = ArabicNumberParser.normalizeArabic(rawQuery)
        val pm = context.packageManager

        // Fast known Arabic/English aliases
        val aliases = mapOf(
            listOf("يوتيوب", "youtube") to "com.google.android.youtube",
            listOf("واتساب", "واتس", "whatsapp") to "com.whatsapp",
            listOf("واتساب اعمال", "واتساب بيزنس") to "com.whatsapp.w4b",
            listOf("انستغرام", "انستا", "انستقرام", "instagram") to "com.instagram.android",
            listOf("فيسبوك", "فيس", "facebook") to "com.facebook.katana",
            listOf("ماسنجر", "messenger") to "com.facebook.orca",
            listOf("تيك توك", "تيكتوك", "tiktok") to "com.zhiliaoapp.musically",
            listOf("سناب", "سناب شات", "snapchat") to "com.snapchat.android",
            listOf("تيليجرام", "تلغرام", "telegram") to "org.telegram.messenger",
            listOf("كروم", "جوجل كروم", "chrome", "المتصفح") to "com.android.chrome",
            listOf("خرائط", "خرايط", "الخرائط", "خرائط جوجل", "maps") to "com.google.android.apps.maps",
            listOf("جيميل", "الايميل", "البريد", "gmail") to "com.google.android.gm",
            listOf("سبوتيفاي", "spotify") to "com.spotify.music",
            listOf("نتفلكس", "netflix") to "com.netflix.mediaclient",
            listOf("اكس", "تويتر", "twitter") to "com.twitter.android",
            listOf("متجر", "بلاي ستور", "جوجل بلاي", "play store") to "com.android.vending",
            listOf("التقويم", "تقويم", "calendar") to "com.google.android.calendar",
            listOf("الساعه", "ساعه", "المنبه") to "com.google.android.deskclock",
            listOf("الحاسبه", "الاله الحاسبه", "اله حاسبه", "calculator") to "com.google.android.calculator"
        )

        aliases.forEach { (keys, pkg) ->
            if (keys.any { query == it || query.contains(it) }) {
                val launch = pm.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launch)
                    return true to "فتحت لك ${rawQuery.trim()}."
                }
            }
        }

        // Special fallback for phone dialer / settings / gallery
        if (query.contains("الاعدادات") || query.contains("اعدادات")) {
            return openSettingsPanel(SettingsPanelType.GENERAL)
        }
        if (query.contains("الهاتف") || query.contains("الاتصال")) {
            val intent = Intent(Intent.ACTION_DIAL).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
            return true to "فتحت تطبيق الهاتف."
        }
        if (query.contains("المعرض") || query.contains("الصور") || query.contains("الاستوديو")) {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                type = "image/*"
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return runCatching {
                context.startActivity(intent)
                true to "فتحت معرض الصور."
            }.getOrElse { false to "ما لقيت تطبيق معرض الصور." }
        }

        // Dynamic scan of all installed launchable apps
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = pm.queryIntentActivities(mainIntent, 0)
        val matched = apps.firstOrNull { resolve ->
            val label = ArabicNumberParser.normalizeArabic(resolve.loadLabel(pm).toString())
            label == query || label.contains(query) || query.contains(label)
        }
        if (matched != null) {
            val pkg = matched.activityInfo.packageName
            val launch = pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                val appLabel = matched.loadLabel(pm).toString()
                return true to "فتحت لك تطبيق $appLabel."
            }
        }

        return false to "ما لقيت تطبيق باسم «${rawQuery.trim()}» مثبّت على جهازك."
    }

    fun callTarget(target: String, directCall: Boolean): Pair<Boolean, String> {
        val normalizedDigits = ArabicNumberParser.normalizeDigits(target).filter { it.isDigit() || it == '+' }
        val resolved = if (normalizedDigits.length >= 3) {
            target to normalizedDigits
        } else {
            findContactByName(target) ?: return false to "ما لقيت رقم أو جهة اتصال باسم «$target». تأكد من إعطاء صلاحية جهات الاتصال."
        }

        val (displayName, phone) = resolved
        val canDirectCall = directCall &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        val action = if (canDirectCall) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:$phone")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            if (canDirectCall) true to "جاري الاتصال بـ $displayName."
            else true to "جهّزت الاتصال بـ $displayName، اضغط زر الاتصال للتأكيد."
        }.getOrElse {
            false to "تعذّر إجراء المكالمة حالياً."
        }
    }

    fun sendWhatsApp(target: String, message: String): Pair<Boolean, String> {
        val normalizedDigits = ArabicNumberParser.normalizeDigits(target).filter { it.isDigit() || it == '+' }
        val phone = if (normalizedDigits.length >= 7) {
            normalizedDigits.replace("+", "")
        } else {
            findContactByName(target)?.second?.replace(Regex("[^0-9]"), "")
                ?: return false to "ما لقيت رقم لـ «$target» في جهات الاتصال."
        }
        val encodedMsg = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://api.whatsapp.com/send?phone=$phone&text=$encodedMsg")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true to "فتحت لك محادثة واتساب مع $target."
        }.getOrElse {
            false to "تأكد إن تطبيق واتساب مثبّت على جهازك."
        }
    }

    fun sendSms(target: String, message: String): Pair<Boolean, String> {
        val normalizedDigits = ArabicNumberParser.normalizeDigits(target).filter { it.isDigit() || it == '+' }
        val phone = if (normalizedDigits.length >= 3) {
            normalizedDigits
        } else {
            findContactByName(target)?.second
                ?: return false to "ما لقيت رقم لـ «$target» في جهات الاتصال."
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true to "جهّزت رسالة SMS لـ $target."
        }.getOrElse {
            false to "تعذّر فتح تطبيق الرسائل."
        }
    }

    private fun findContactByName(rawName: String): Pair<String, String>? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        val target = ArabicNumberParser.normalizeArabic(rawName)
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameIdx) ?: continue
                val num = cursor.getString(numIdx) ?: continue
                val normName = ArabicNumberParser.normalizeArabic(name)
                if (normName == target || normName.contains(target) || target.contains(normName)) {
                    return name to num
                }
            }
        }
        return null
    }

    fun searchGoogle(query: String): Pair<Boolean, String> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true to "فتحت البحث في جوجل عن «$query»."
        }.getOrElse {
            false to "تعذّر فتح المتصفح."
        }
    }

    fun searchYouTube(query: String): Pair<Boolean, String> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true to "فتحت يوتيوب للبحث عن «$query»."
        }.getOrElse {
            false to "تعذّر فتح يوتيوب."
        }
    }

    fun openMaps(destination: String): Pair<Boolean, String> {
        val encoded = URLEncoder.encode(destination, "UTF-8")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true to "فتحت الخرائط على «$destination»."
        }.getOrElse {
            val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=$encoded")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(web)
            true to "فتحت الخرائط على «$destination»."
        }
    }

    fun openSettingsPanel(panel: SettingsPanelType): Pair<Boolean, String> {
        val (action, label) = when (panel) {
            SettingsPanelType.WIFI -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_WIFI to "لوحة الواي فاي"
                else Settings.ACTION_WIFI_SETTINGS to "إعدادات الواي فاي"
            }
            SettingsPanelType.INTERNET -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_INTERNET_CONNECTIVITY to "لوحة الإنترنت"
                else Settings.ACTION_WIRELESS_SETTINGS to "إعدادات الإنترنت"
            }
            SettingsPanelType.VOLUME -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_VOLUME to "لوحة الصوت"
                else Settings.ACTION_SOUND_SETTINGS to "إعدادات الصوت"
            }
            SettingsPanelType.BLUETOOTH -> Settings.ACTION_BLUETOOTH_SETTINGS to "إعدادات البلوتوث"
            SettingsPanelType.BRIGHTNESS -> Settings.ACTION_DISPLAY_SETTINGS to "إعدادات الشاشة والسطوع"
            SettingsPanelType.LOCATION -> Settings.ACTION_LOCATION_SOURCE_SETTINGS to "إعدادات الموقع"
            SettingsPanelType.HOTSPOT -> Settings.ACTION_WIRELESS_SETTINGS to "إعدادات نقطة الاتصال"
            SettingsPanelType.BATTERY -> Intent.ACTION_POWER_USAGE_SUMMARY to "إعدادات البطارية"
            SettingsPanelType.AIRPLANE -> Settings.ACTION_AIRPLANE_MODE_SETTINGS to "إعدادات وضع الطيران"
            SettingsPanelType.GENERAL -> Settings.ACTION_SETTINGS to "الإعدادات"
        }
        return runCatching {
            context.startActivity(Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            true to "فتحت لك $label."
        }.getOrElse {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                true to "فتحت الإعدادات العامة."
            }.getOrElse {
                false to "تعذّر فتح الإعدادات."
            }
        }
    }
}
