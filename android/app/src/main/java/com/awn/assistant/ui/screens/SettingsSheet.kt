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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.awn.assistant.engine.AppSettings
import com.awn.assistant.ui.theme.AmberInfo
import com.awn.assistant.ui.theme.ObsidianElevated
import com.awn.assistant.ui.theme.ObsidianSurface
import com.awn.assistant.ui.theme.TealAccent
import com.awn.assistant.ui.theme.TealBorder
import com.awn.assistant.ui.theme.TealMuted
import com.awn.assistant.ui.theme.TextPrimary
import com.awn.assistant.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    isAccessibilityEnabled: Boolean,
    canWriteSettings: Boolean,
    hasDndAccess: Boolean,
    onSaveSettings: (AppSettings) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onRequestPermissions: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var apiKeyText by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "إعدادات mouth AI والصلاحيات",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "صلاحيات التحكم بالجهاز",
                style = MaterialTheme.typography.titleMedium,
                color = TealAccent
            )

            PermissionStatusRow(
                title = "التحكم المتقدم بالشاشة (رجوع، هوم، سكرين شوت، قفل، تمرير)",
                isGranted = isAccessibilityEnabled,
                onClick = onOpenAccessibilitySettings
            )
            PermissionStatusRow(
                title = "التحكم بسطوع الشاشة",
                isGranted = canWriteSettings,
                onClick = onOpenWriteSettings
            )
            PermissionStatusRow(
                title = "تفعيل الوضع الصامت (عدم الإزعاج)",
                isGranted = hasDndAccess,
                onClick = onOpenDndSettings
            )

            Button(
                onClick = onRequestPermissions,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealMuted,
                    contentColor = TextPrimary
                )
            ) {
                Text("طلب صلاحيات الميكروفون وجهات الاتصال والاتصال")
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "تفضيلات المساعد",
                style = MaterialTheme.typography.titleMedium,
                color = TealAccent
            )

            SettingSwitchRow(
                title = "الرد الصوتي",
                subtitle = "mouth AI يحكي الإجابة بصوت عالٍ",
                checked = settings.speakReplies,
                onCheckedChange = { onSaveSettings(settings.copy(speakReplies = it)) }
            )
            SettingSwitchRow(
                title = "اتصال مباشر بدون تأكيد",
                subtitle = "إجراء المكالمة فوراً عند قول «اتصل على...»",
                checked = settings.directCallEnabled,
                onCheckedChange = { onSaveSettings(settings.copy(directCallEnabled = it)) }
            )
            SettingSwitchRow(
                title = "استماع تلقائي عند فتح التطبيق",
                subtitle = "يبدأ mouth AI يسمعك مباشرة أول ما تفتحه",
                checked = settings.autoListenOnLaunch,
                onCheckedChange = { onSaveSettings(settings.copy(autoListenOnLaunch = it)) }
            )

            Text(
                text = "اللهجة المفضلة للاستماع",
                style = MaterialTheme.typography.titleMedium,
                color = TealAccent
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val locales = listOf(
                    "ar-JO" to "الأردن",
                    "ar-SA" to "السعودية",
                    "ar-EG" to "مصر",
                    "ar-AE" to "الإمارات"
                )
                locales.forEach { (code, label) ->
                    FilterChip(
                        selected = settings.speechLocale == code,
                        onClick = { onSaveSettings(settings.copy(speechLocale = code)) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TealAccent,
                            selectedLabelColor = Color(0xFF03231D)
                        )
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "ذكاء اصطناعي اختياري (Gemini API)",
                style = MaterialTheme.typography.titleMedium,
                color = TealAccent
            )
            Text(
                text = "كل أوامر الجهاز تشتغل مجاناً بدون مفتاح. لو بدك mouth AI يجاوب على أي سؤال مفتوح أو محادثة عامة، أضف مفتاح Gemini الخاص فيك.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            OutlinedTextField(
                value = apiKeyText,
                onValueChange = { apiKeyText = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("AIza...") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TealAccent,
                    unfocusedBorderColor = TealBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
            Button(
                onClick = {
                    onSaveSettings(settings.copy(geminiApiKey = apiKeyText.trim()))
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealAccent,
                    contentColor = Color(0xFF03231D)
                )
            ) {
                Text("حفظ الإعدادات", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    isGranted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianElevated)
            .border(
                width = 1.dp,
                color = if (isGranted) TealAccent.copy(alpha = 0.5f) else AmberInfo.copy(alpha = 0.35f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = if (isGranted) TealAccent else AmberInfo
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = if (isGranted) "مفعّلة وجاهزة" else "اضغط للتفعيل",
                style = MaterialTheme.typography.bodyMedium,
                color = if (isGranted) TealAccent else AmberInfo
            )
        }
        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = TextSecondary)
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianElevated)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF03231D),
                checkedTrackColor = TealAccent
            )
        )
    }
}
