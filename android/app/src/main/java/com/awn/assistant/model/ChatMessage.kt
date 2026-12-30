package com.awn.assistant.model

import java.util.UUID

enum class Sender {
    USER,
    ASSISTANT
}

enum class ActionBadge(val label: String) {
    NONE(""),
    TIME("الوقت والتاريخ"),
    ALARM("منبّه"),
    TIMER("مؤقّت"),
    FLASHLIGHT("الفلاش"),
    VOLUME("الصوت"),
    BRIGHTNESS("السطوع"),
    RINGER("وضع الرنين"),
    APP("تشغيل تطبيق"),
    CALL("اتصال"),
    MESSAGE("رسالة"),
    SEARCH("بحث"),
    MAPS("خرائط"),
    SETTINGS("إعدادات"),
    BATTERY("البطارية"),
    NOTE("ملاحظة"),
    CALC("حساب"),
    ACCESSIBILITY("تحكم بالشاشة"),
    AI("ذكاء اصطناعي")
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: Sender,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val badge: ActionBadge = ActionBadge.NONE,
    val isSuccess: Boolean = true
)
