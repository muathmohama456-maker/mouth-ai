package com.awn.assistant

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.awn.assistant.engine.AppSettingsStore
import com.awn.assistant.engine.ArabicCommandParser
import com.awn.assistant.engine.CommandExecutor
import com.awn.assistant.engine.DeviceController
import com.awn.assistant.engine.GeminiClient
import com.awn.assistant.engine.NotesStore
import com.awn.assistant.engine.VoiceManager
import com.awn.assistant.engine.VoiceNote
import com.awn.assistant.engine.VoiceState
import com.awn.assistant.model.ActionBadge
import com.awn.assistant.model.ChatMessage
import com.awn.assistant.model.Sender
import com.awn.assistant.service.AwnAccessibilityService
import com.awn.assistant.ui.screens.CommandsGuideSheet
import com.awn.assistant.ui.screens.HomeScreen
import com.awn.assistant.ui.screens.NotesSheet
import com.awn.assistant.ui.screens.SettingsSheet
import com.awn.assistant.ui.theme.AwnTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var settingsStore: AppSettingsStore
    private lateinit var notesStore: NotesStore
    private lateinit var controller: DeviceController
    private lateinit var executor: CommandExecutor
    private lateinit var voiceManager: VoiceManager

    private val messages = mutableStateListOf<ChatMessage>()
    private var appSettings by mutableStateOf(com.awn.assistant.engine.AppSettings())
    private var notesList by mutableStateOf(emptyList<VoiceNote>())
    private var isAccessibilityEnabled by mutableStateOf(false)
    private var canWriteSettings by mutableStateOf(false)
    private var hasDndAccess by mutableStateOf(false)

    private var showGuide by mutableStateOf(false)
    private var showNotes by mutableStateOf(false)
    private var showSettings by mutableStateOf(false)
    private var pendingAutoListen = false

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceManager.startListening(appSettings.speechLocale)
        } else {
            addAssistantMessage(
                "لازم توافق على صلاحية الميكروفون عشان أسمع أوامرك الصوتية. بتقدر كمان تكتب الأوامر تحت.",
                isSuccess = false
            )
        }
    }

    private val multiPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        addAssistantMessage("حدّثت صلاحيات التطبيق. جاهز لتنفيذ أوامرك!")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        settingsStore = AppSettingsStore(this)
        notesStore = NotesStore(this)
        controller = DeviceController(this)
        executor = CommandExecutor(this, controller, notesStore)

        appSettings = settingsStore.load()
        notesList = notesStore.getAll()

        voiceManager = VoiceManager(
            context = this,
            onResult = { spokenText -> handleCommand(spokenText) },
            onError = { errMsg ->
                addAssistantMessage(errMsg, isSuccess = false)
            }
        )

        if (messages.isEmpty()) {
            messages.add(
                ChatMessage(
                    sender = Sender.ASSISTANT,
                    text = "أهلاً! أنا mouth AI، مساعدك الصوتي للتحكم الكامل بتلفونك. اضغط على المايك واحكيلي مثلاً: «كم الساعة؟»، «عيّن وقت 5 دقايق»، «شغّل الفلاش»، أو «افتح يوتيوب»."
                )
            )
        }

        val triggeredFromShortcut = intent?.getBooleanExtra(EXTRA_AUTO_LISTEN, false) == true ||
            intent?.action == Intent.ACTION_ASSIST
        if (triggeredFromShortcut || appSettings.autoListenOnLaunch) {
            pendingAutoListen = true
        }

        refreshPermissionStates()

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AwnTheme {
                    val voiceState by voiceManager.voiceState.collectAsState()
                    val partialText by voiceManager.partialText.collectAsState()
                    val rmsLevel by voiceManager.rmsLevel.collectAsState()

                    HomeScreen(
                        messages = messages,
                        voiceState = voiceState,
                        partialText = partialText,
                        rmsLevel = rmsLevel,
                        notesCount = notesList.size,
                        isAccessibilityEnabled = isAccessibilityEnabled,
                        onMicClick = { toggleListening() },
                        onSendTextCommand = { handleCommand(it) },
                        onOpenGuide = { showGuide = true },
                        onOpenNotes = {
                            notesList = notesStore.getAll()
                            showNotes = true
                        },
                        onOpenSettings = {
                            refreshPermissionStates()
                            showSettings = true
                        }
                    )

                    if (showGuide) {
                        CommandsGuideSheet(
                            onRunCommand = { handleCommand(it) },
                            onDismiss = { showGuide = false }
                        )
                    }

                    if (showNotes) {
                        NotesSheet(
                            notes = notesList,
                            onDeleteNote = { id ->
                                notesStore.delete(id)
                                notesList = notesStore.getAll()
                            },
                            onClearAll = {
                                notesStore.clear()
                                notesList = emptyList()
                            },
                            onDismiss = { showNotes = false }
                        )
                    }

                    if (showSettings) {
                        SettingsSheet(
                            settings = appSettings,
                            isAccessibilityEnabled = isAccessibilityEnabled,
                            canWriteSettings = canWriteSettings,
                            hasDndAccess = hasDndAccess,
                            onSaveSettings = { updated ->
                                appSettings = updated
                                settingsStore.save(updated)
                            },
                            onOpenAccessibilitySettings = {
                                runCatching {
                                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                }
                            },
                            onOpenWriteSettings = {
                                runCatching {
                                    startActivity(
                                        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                            data = Uri.parse("package:$packageName")
                                        }
                                    )
                                }
                            },
                            onOpenDndSettings = {
                                runCatching {
                                    startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                                }
                            },
                            onRequestPermissions = { requestAllRuntimePermissions() },
                            onDismiss = { showSettings = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_AUTO_LISTEN, false) || intent.action == Intent.ACTION_ASSIST) {
            toggleListening(forceStart = true)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionStates()
        if (pendingAutoListen) {
            pendingAutoListen = false
            window.decorView.postDelayed({ toggleListening(forceStart = true) }, 450)
        }
    }

    override fun onDestroy() {
        voiceManager.destroy()
        super.onDestroy()
    }

    private fun refreshPermissionStates() {
        isAccessibilityEnabled = AwnAccessibilityService.isEnabled(this)
        canWriteSettings = Settings.System.canWrite(this)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        hasDndAccess = nm.isNotificationPolicyAccessGranted
    }

    private fun toggleListening(forceStart: Boolean = false) {
        val current = voiceManager.voiceState.value
        if (current == VoiceState.LISTENING && !forceStart) {
            voiceManager.stopListening()
            return
        }
        if (current == VoiceState.SPEAKING && !forceStart) {
            voiceManager.stopSpeaking()
            return
        }

        val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            voiceManager.startListening(appSettings.speechLocale)
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun requestAllRuntimePermissions() {
        val perms = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.CAMERA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        multiPermissionLauncher.launch(perms)
    }

    private fun handleCommand(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        messages.add(ChatMessage(sender = Sender.USER, text = text))
        val parsed = ArabicCommandParser.parse(text)
        val result = executor.execute(parsed, appSettings)
        notesList = notesStore.getAll()

        if (result.shouldAskAi) {
            voiceManager.setProcessing()
            lifecycleScope.launch {
                val aiRes = GeminiClient.ask(appSettings.geminiApiKey, text)
                aiRes.onSuccess { answer ->
                    addAssistantMessage(answer, ActionBadge.AI, true)
                    if (appSettings.speakReplies) voiceManager.speak(answer) else voiceManager.setIdle()
                }.onFailure { err ->
                    val fallback = "ما قدرت أتصل بالذكاء الاصطناعي (${err.message ?: "خطأ اتصال"}). تأكد من الإنترنت ومفتاح Gemini بالإعدادات."
                    addAssistantMessage(fallback, ActionBadge.AI, false)
                    if (appSettings.speakReplies) voiceManager.speak(fallback) else voiceManager.setIdle()
                }
            }
        } else {
            addAssistantMessage(result.reply, result.badge, result.isSuccess)
            if (appSettings.speakReplies) {
                voiceManager.speak(result.reply)
            } else {
                voiceManager.setIdle()
            }
        }
    }

    private fun addAssistantMessage(
        text: String,
        badge: ActionBadge = ActionBadge.NONE,
        isSuccess: Boolean = true
    ) {
        messages.add(
            ChatMessage(
                sender = Sender.ASSISTANT,
                text = text,
                badge = badge,
                isSuccess = isSuccess
            )
        )
    }

    companion object {
        const val EXTRA_AUTO_LISTEN = "extra_auto_listen"
    }
}
