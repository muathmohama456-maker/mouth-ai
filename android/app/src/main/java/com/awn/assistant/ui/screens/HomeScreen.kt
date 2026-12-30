package com.awn.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.awn.assistant.engine.VoiceState
import com.awn.assistant.model.ActionBadge
import com.awn.assistant.model.ChatMessage
import com.awn.assistant.model.Sender
import com.awn.assistant.ui.components.VoiceOrb
import com.awn.assistant.ui.theme.AmberInfo
import com.awn.assistant.ui.theme.CoralWarn
import com.awn.assistant.ui.theme.ObsidianBg
import com.awn.assistant.ui.theme.ObsidianElevated
import com.awn.assistant.ui.theme.ObsidianSurface
import com.awn.assistant.ui.theme.TealAccent
import com.awn.assistant.ui.theme.TealBorder
import com.awn.assistant.ui.theme.TealMuted
import com.awn.assistant.ui.theme.TextPrimary
import com.awn.assistant.ui.theme.TextSecondary

private val quickCommands = listOf(
    "كم الساعة؟",
    "عيّن وقت 5 دقايق",
    "شغّل الفلاش",
    "طفّي الفلاش",
    "علّي الصوت",
    "كم البطارية؟",
    "افتح يوتيوب",
    "حط الموبايل صامت",
    "لقطة شاشة"
)

@Composable
fun HomeScreen(
    messages: List<ChatMessage>,
    voiceState: VoiceState,
    partialText: String,
    rmsLevel: Float,
    notesCount: Int,
    isAccessibilityEnabled: Boolean,
    onMicClick: () -> Unit,
    onSendTextCommand: (String) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var typedInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A1D1F),
                        ObsidianBg,
                        Color(0xFF050A0B)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(TealMuted)
                        .border(1.dp, TealAccent.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = TealAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "mouth AI",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "مساعدك الصوتي للتحكم بالجهاز",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenNotes) {
                    BadgedBox(
                        badge = {
                            if (notesCount > 0) {
                                Badge(containerColor = TealAccent, contentColor = Color(0xFF03231D)) {
                                    Text(notesCount.toString())
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.NoteAlt, contentDescription = "الملاحظات", tint = TextPrimary)
                    }
                }
                IconButton(onClick = onOpenGuide) {
                    Icon(Icons.Rounded.Book, contentDescription = "دليل الأوامر", tint = TextPrimary)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "الإعدادات", tint = TextPrimary)
                }
            }
        }

        // Compact Accessibility power status pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isAccessibilityEnabled) TealMuted.copy(alpha = 0.7f)
                        else AmberInfo.copy(alpha = 0.14f)
                    )
                    .border(
                        1.dp,
                        if (isAccessibilityEnabled) TealAccent.copy(alpha = 0.5f)
                        else AmberInfo.copy(alpha = 0.45f),
                        RoundedCornerShape(50)
                    )
                    .clickable(onClick = onOpenSettings)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = if (isAccessibilityEnabled) TealAccent else AmberInfo,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isAccessibilityEnabled) "التحكم المتقدم بالشاشة: مفعّل"
                    else "فعّل التحكم المتقدم بالشاشة (رجوع / سكرين شوت / قفل)",
                    fontSize = 11.sp,
                    color = if (isAccessibilityEnabled) TealAccent else AmberInfo
                )
            }
        }

        // Voice Orb hero section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            VoiceOrb(
                state = voiceState,
                rmsLevel = rmsLevel,
                onClick = onMicClick,
                size = 116.dp
            )
            val statusLabel = when (voiceState) {
                VoiceState.LISTENING -> if (partialText.isNotBlank()) "«$partialText»" else "سامعك… احكي أمرك هلأ"
                VoiceState.PROCESSING -> "جاري تنفيذ الأمر…"
                VoiceState.SPEAKING -> "جاري الرد…"
                VoiceState.IDLE -> "اضغط عالمايك واحكي بصوتك"
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = if (voiceState == VoiceState.LISTENING) TealAccent else TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }

        // Conversation feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                MessageBubble(msg)
            }
        }

        // Quick-tap Arabic command chips
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickCommands) { cmd ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ObsidianElevated)
                        .border(1.dp, TealBorder, RoundedCornerShape(50))
                        .clickable { onSendTextCommand(cmd) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(cmd, fontSize = 12.sp, color = TextPrimary)
                }
            }
        }

        // Bottom input dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface.copy(alpha = 0.96f))
                .border(1.dp, TealBorder.copy(alpha = 0.6f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = typedInput,
                onValueChange = { typedInput = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("أو اكتب أمرك هون...", color = TextSecondary, fontSize = 14.sp) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (typedInput.isNotBlank()) {
                            onSendTextCommand(typedInput.trim())
                            typedInput = ""
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TealAccent,
                    unfocusedBorderColor = TealBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = ObsidianElevated,
                    unfocusedContainerColor = ObsidianElevated
                )
            )

            if (typedInput.isNotBlank()) {
                IconButton(
                    onClick = {
                        onSendTextCommand(typedInput.trim())
                        typedInput = ""
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(TealAccent)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "إرسال",
                        tint = Color(0xFF03231D)
                    )
                }
            } else {
                IconButton(
                    onClick = onMicClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (voiceState == VoiceState.LISTENING) CoralWarn else TealAccent)
                ) {
                    Icon(
                        imageVector = if (voiceState == VoiceState.LISTENING) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = "تحدث",
                        tint = Color(0xFF03231D)
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val isUser = message.sender == Sender.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.Start else Arrangement.End
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 4.dp else 18.dp,
                        bottomEnd = if (isUser) 18.dp else 4.dp
                    )
                )
                .background(if (isUser) TealMuted else ObsidianElevated)
                .border(
                    width = 1.dp,
                    color = when {
                        isUser -> TealAccent.copy(alpha = 0.45f)
                        !message.isSuccess -> CoralWarn.copy(alpha = 0.45f)
                        else -> TealBorder
                    },
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 4.dp else 18.dp,
                        bottomEnd = if (isUser) 18.dp else 4.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (!isUser && message.badge != ActionBadge.NONE) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (message.isSuccess) TealAccent.copy(alpha = 0.16f)
                            else CoralWarn.copy(alpha = 0.16f)
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = message.badge.label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (message.isSuccess) TealAccent else CoralWarn
                    )
                }
            }
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
        }
    }
}
