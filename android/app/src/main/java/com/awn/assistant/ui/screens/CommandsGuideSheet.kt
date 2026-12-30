package com.awn.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.awn.assistant.ui.theme.ObsidianElevated
import com.awn.assistant.ui.theme.ObsidianSurface
import com.awn.assistant.ui.theme.TealAccent
import com.awn.assistant.ui.theme.TealBorder
import com.awn.assistant.ui.theme.TextPrimary
import com.awn.assistant.ui.theme.TextSecondary

private data class CommandCategory(
    val title: String,
    val examples: List<String>
)

private val commandCategories = listOf(
    CommandCategory(
        "الوقت والمنبّه والمؤقّت",
        listOf(
            "كم الساعة؟",
            "شو التاريخ اليوم؟",
            "عيّن وقت 5 دقايق",
            "حط مؤقت نص ساعة",
            "صحّيني الساعة 7 ونص الصبح",
            "ورجيني المنبهات"
        )
    ),
    CommandCategory(
        "التحكم الحقيقي بالجهاز",
        listOf(
            "شغّل الفلاش",
            "طفّي الفلاش",
            "علّي الصوت",
            "وطّي الصوت",
            "خلّي الصوت 50 بالمية",
            "حط الموبايل صامت",
            "حط هزّاز",
            "رجّع الرنين عادي",
            "علّي السطوع",
            "كم البطارية؟",
            "حالة الجهاز"
        )
    ),
    CommandCategory(
        "التطبيقات والاتصالات والرسائل",
        listOf(
            "افتح يوتيوب",
            "افتح واتساب",
            "افتح الكاميرا",
            "افتح إعدادات الواي فاي",
            "افتح البلوتوث",
            "اتصل على أحمد",
            "ابعث واتساب لـ 0791234567 مرحبا",
            "ابحث في جوجل عن الطقس اليوم",
            "شغّل سورة الكهف على يوتيوب",
            "ودّيني على عمان"
        )
    ),
    CommandCategory(
        "التحكم المتقدم بالشاشة (بعد تفعيله)",
        listOf(
            "رجوع",
            "الصفحة الرئيسية",
            "التطبيقات الأخيرة",
            "نزّل الإشعارات",
            "خذ لقطة شاشة",
            "اقفل الشاشة",
            "انزل لتحت",
            "اطلع لفوق"
        )
    ),
    CommandCategory(
        "الملاحظات والحساب",
        listOf(
            "سجّل ملاحظة اشتر خبز وحليب",
            "اقرأ ملاحظاتي",
            "كم 25 ضرب 4؟",
            "قديش نص الـ 80؟"
        )
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommandsGuideSheet(
    onRunCommand: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "دليل أوامر mouth AI الصوتية",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "اضغط على أي أمر عشان تجرّبه فوراً، أو احكيه بصوتك",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(16.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(commandCategories) { category ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = category.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TealAccent
                        )
                        category.examples.forEach { example ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ObsidianElevated)
                                    .border(1.dp, TealBorder, RoundedCornerShape(14.dp))
                                    .clickable {
                                        onRunCommand(example)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "«$example»",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "جرّب الأمر",
                                    tint = TealAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
