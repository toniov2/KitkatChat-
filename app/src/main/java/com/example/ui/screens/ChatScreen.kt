package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CallKind
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.DeliveryStatus
import com.example.data.MessageType
import com.example.ui.components.ContactAvatar
import com.example.ui.components.DeliveryTicks
import com.example.ui.components.KitKatHeaderFrame
import com.example.ui.components.KitKatSpeechBubble
import com.example.ui.theme.WhatsAppDatePillBg
import com.example.ui.theme.WhatsAppDatePillText
import com.example.ui.theme.WhatsAppLightGreen
import com.example.ui.theme.WhatsAppMediumTeal
import com.example.ui.theme.WhatsAppMissedRed
import com.example.ui.theme.WhatsAppTeal
import com.example.ui.theme.WhatsAppTextPrimary
import com.example.ui.theme.WhatsAppTextSecondary
import com.example.ui.theme.WhatsAppTextTimestamp
import com.example.ui.theme.WhatsAppWallpaperBeige
import com.example.util.CompatUtils
import com.example.viewmodel.UiState
import com.example.viewmodel.WhatsAppViewModel
import kotlinx.coroutines.delay

@Composable
fun ChatScreen(
  chatId: String,
  viewModel: WhatsAppViewModel,
  onBack: () -> Unit,
  onOpenContactInfo: (String) -> Unit,
) {
  val context = LocalContext.current
  val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
  val messagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()

  val chat =
    (chatsState as? UiState.Success)?.data?.firstOrNull { it.id == chatId }
      ?: ChatThread(id = chatId, title = "Чат", subtitle = "загрузка…", memberUids = listOf(viewModel.currentUserId))

  DisposableEffect(chatId) {
    viewModel.setActiveChat(chatId)
    onDispose { viewModel.setActiveChat(null) }
  }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(viewModel) {
    viewModel.feedback.collect { snackbarHostState.showSnackbar(it) }
  }

  var inputText by remember { mutableStateOf("") }
  var showEmojiPanel by remember { mutableStateOf(false) }
  var showAttachGrid by remember { mutableStateOf(false) }
  var showOverflowMenu by remember { mutableStateOf(false) }
  var replyToMessage by remember { mutableStateOf<ChatMessage?>(null) }
  var selectedMessageForActions by remember { mutableStateOf<ChatMessage?>(null) }
  var showSimulateIncomingDialog by remember { mutableStateOf(false) }

  var isRecordingVoice by remember { mutableStateOf(false) }
  var voiceElapsedSec by remember { mutableLongStateOf(0L) }
  var playingVoiceMsgId by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(isRecordingVoice) {
    if (isRecordingVoice) {
      voiceElapsedSec = 1L
      while (isRecordingVoice) {
        delay(1000L)
        voiceElapsedSec += 1L
      }
    }
  }

  val listState = rememberLazyListState()
  val messages = (messagesState as? UiState.Success)?.data.orEmpty()
  LaunchedEffect(messages.size) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.lastIndex)
    }
  }

  val fontDelta = settings.fontSizeTier.deltaSp

  Scaffold(
    containerColor = WhatsAppWallpaperBeige,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      KitKatHeaderFrame(elevation = 4.dp) {
        Row(
          modifier = Modifier.fillMaxWidth().height(56.dp).padding(end = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Назад",
              tint = Color.White,
            )
          }
          Row(
            modifier =
              Modifier.weight(1f)
                .clickable { onOpenContactInfo(chatId) }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ContactAvatar(
              initials = chat.avatarInitials,
              colorHex = chat.avatarColorHex,
              size = 38.dp,
              isGroup = chat.chatType == "GROUP",
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = chat.title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = chat.subtitle.ifBlank { "в сети" },
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD0ECE8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          IconButton(
            onClick = {
              viewModel.startCall(
                chatId = chat.id,
                contactName = chat.title,
                avatarColorHex = chat.avatarColorHex,
                avatarInitials = chat.avatarInitials,
                callKind = CallKind.VIDEO,
              )
            },
            modifier = Modifier.testTag("chat_video_call_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Videocam,
              contentDescription = "Видеозвонок",
              tint = Color.White,
            )
          }
          IconButton(
            onClick = {
              viewModel.startCall(
                chatId = chat.id,
                contactName = chat.title,
                avatarColorHex = chat.avatarColorHex,
                avatarInitials = chat.avatarInitials,
                callKind = CallKind.VOICE,
              )
            },
            modifier = Modifier.testTag("chat_voice_call_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Call,
              contentDescription = "Голосовой звонок",
              tint = Color.White,
            )
          }
          Box {
            IconButton(onClick = { showOverflowMenu = true }) {
              Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "Меню чата",
                tint = Color.White,
              )
            }
            DropdownMenu(
              expanded = showOverflowMenu,
              onDismissRequest = { showOverflowMenu = false },
              containerColor = Color.White,
            ) {
              DropdownMenuItem(
                text = { Text("Данные контакта", color = WhatsAppTextPrimary) },
                onClick = {
                  showOverflowMenu = false
                  onOpenContactInfo(chatId)
                },
              )
              DropdownMenuItem(
                text = { Text("Симулировать входящий ответ", color = WhatsAppTextPrimary) },
                onClick = {
                  showOverflowMenu = false
                  showSimulateIncomingDialog = true
                },
              )
              DropdownMenuItem(
                text = { Text(if (chat.muted) "Включить звук" else "Без звука", color = WhatsAppTextPrimary) },
                onClick = {
                  showOverflowMenu = false
                  viewModel.toggleMuteChat(chat)
                },
              )
              DropdownMenuItem(
                text = { Text("Удалить чат", color = WhatsAppMissedRed) },
                onClick = {
                  showOverflowMenu = false
                  viewModel.deleteChat(chat.id) { onBack() }
                },
              )
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .imePadding()
          .navigationBarsPadding()
    ) {
      if (settings.showDoodleWallpaper) {
        Image(
          painter = painterResource(id = R.drawable.img_chat_wallpaper),
          contentDescription = null,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
        )
      } else {
        Box(modifier = Modifier.fillMaxSize().background(WhatsAppWallpaperBeige))
      }

      Column(modifier = Modifier.fillMaxSize()) {
        // Messages List
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          when (messagesState) {
            UiState.Loading ->
              Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = WhatsAppMediumTeal)
              }
            is UiState.Error ->
              Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                  text = (messagesState as UiState.Error).message,
                  color = WhatsAppMissedRed,
                  textAlign = TextAlign.Center,
                )
              }
            is UiState.Success -> {
              if (messages.isEmpty()) {
                Box(
                  modifier = Modifier.fillMaxSize().padding(24.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Surface(
                    color = WhatsAppDatePillBg,
                    shape = RoundedCornerShape(8.dp),
                    shadowElevation = 1.dp,
                  ) {
                    Text(
                      text = "Сообщения защищены классическим стилем KitKat.\nНапишите первое сообщение ниже!",
                      style = MaterialTheme.typography.bodyMedium,
                      color = WhatsAppDatePillText,
                      textAlign = TextAlign.Center,
                      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                  }
                }
              } else {
                LazyColumn(
                  state = listState,
                  modifier = Modifier.fillMaxSize(),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  itemsIndexed(messages, key = { _, msg -> msg.id }) { index, message ->
                    val prev = messages.getOrNull(index - 1)
                    val curDay = CompatUtils.formatDayDivider(message.createdAt)
                    val prevDay = prev?.let { CompatUtils.formatDayDivider(it.createdAt) }
                    if (index == 0 || curDay != prevDay) {
                      Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                      ) {
                        Surface(
                          color = WhatsAppDatePillBg,
                          shape = RoundedCornerShape(6.dp),
                          shadowElevation = 1.dp,
                        ) {
                          Text(
                            text = curDay,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = WhatsAppDatePillText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                          )
                        }
                      }
                    }

                    val msgType = MessageType.fromRaw(message.messageType)
                    if (msgType == MessageType.SYSTEM) {
                      Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                      ) {
                        Surface(
                          color = Color(0xFFFFF4C2),
                          shape = RoundedCornerShape(6.dp),
                          shadowElevation = 1.dp,
                        ) {
                          Text(
                            text = message.text,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF5D5333),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                          )
                        }
                      }
                    } else {
                      val isOutgoing =
                        message.senderId == viewModel.currentUserId &&
                          message.senderRole != "CONTACT"
                      val showTail =
                        prev == null ||
                          MessageType.fromRaw(prev.messageType) == MessageType.SYSTEM ||
                          (prev.senderId == viewModel.currentUserId && prev.senderRole != "CONTACT") !=
                            isOutgoing

                      ChatMessageBubbleRow(
                        message = message,
                        isOutgoing = isOutgoing,
                        showTail = showTail,
                        isGroup = chat.chatType == "GROUP",
                        fontDeltaSp = fontDelta,
                        isPlayingVoice = playingVoiceMsgId == message.id,
                        onToggleVoicePlay = {
                          playingVoiceMsgId =
                            if (playingVoiceMsgId == message.id) null else message.id
                        },
                        onClick = {
                          if (isOutgoing) {
                            viewModel.cycleMessageReceipt(chat.id, message)
                          }
                        },
                        onLongClick = { selectedMessageForActions = message },
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // Attachment Grid (KitKat classic 2x3 circular buttons)
        AnimatedVisibility(visible = showAttachGrid) {
          Surface(
            color = Color.White,
            shape = RoundedCornerShape(8.dp),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
              ) {
                AttachCircleButton("Документ", Icons.Filled.Description, Color(0xFF5157AE)) {
                  showAttachGrid = false
                  viewModel.sendMessage(chat, "📄 KitKat_Design_Spec.pdf (1.4 МБ)")
                }
                AttachCircleButton("Камера", Icons.Filled.CameraAlt, Color(0xFFD3396D)) {
                  showAttachGrid = false
                  viewModel.sendMessage(chat, "📷 Фотография с камеры", MessageType.IMAGE)
                }
                AttachCircleButton("Галерея", Icons.Filled.Image, Color(0xFFAC44CF)) {
                  showAttachGrid = false
                  viewModel.sendMessage(chat, "🖼️ Изображение из галереи", MessageType.IMAGE)
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
              ) {
                AttachCircleButton("Аудио", Icons.Filled.Headphones, Color(0xFFEF6C00)) {
                  showAttachGrid = false
                  viewModel.sendMessage(
                    chat = chat,
                    text = "Аудиозапись",
                    messageType = MessageType.VOICE,
                    voiceDurationSec = 18L,
                  )
                }
                AttachCircleButton("Место", Icons.Filled.LocationOn, Color(0xFF1F9D55)) {
                  showAttachGrid = false
                  viewModel.sendMessage(chat, "📍 Моя геопозиция: Москва, ул. Тверская")
                }
                AttachCircleButton("Контакт", Icons.Filled.Contacts, Color(0xFF0E90D2)) {
                  showAttachGrid = false
                  viewModel.sendMessage(chat, "👤 Контакт: Техподдержка KitKat")
                }
              }
            }
          }
        }

        // Reply Banner
        replyToMessage?.let { reply ->
          Surface(
            color = Color.White,
            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.width(4.dp).height(34.dp).background(WhatsAppMediumTeal)
              )
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = reply.senderName,
                  style = MaterialTheme.typography.labelMedium,
                  color = WhatsAppTeal,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = reply.text,
                  style = MaterialTheme.typography.bodyMedium,
                  color = WhatsAppTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              IconButton(onClick = { replyToMessage = null }) {
                Icon(Icons.Filled.Close, contentDescription = "Отменить ответ")
              }
            }
          }
        }

        // Bottom Input Bar
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 6.dp, vertical = 6.dp),
          verticalAlignment = Alignment.Bottom,
        ) {
          Surface(
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 2.dp,
            modifier = Modifier.weight(1f),
          ) {
            if (isRecordingVoice) {
              Row(
                modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.Mic,
                  contentDescription = null,
                  tint = WhatsAppMissedRed,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "Запись… ${CompatUtils.formatDuration(voiceElapsedSec.toInt())}",
                  style = MaterialTheme.typography.bodyLarge,
                  color = WhatsAppMissedRed,
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.weight(1f),
                )
                TextButton(
                  onClick = { isRecordingVoice = false }
                ) {
                  Text("ОТМЕНА", color = WhatsAppTextSecondary)
                }
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                IconButton(
                  onClick = {
                    showAttachGrid = false
                    showEmojiPanel = !showEmojiPanel
                  }
                ) {
                  Icon(
                    imageVector = Icons.Filled.EmojiEmotions,
                    contentDescription = "Эмодзи",
                    tint = if (showEmojiPanel) WhatsAppTeal else WhatsAppTextSecondary,
                  )
                }
                BasicTextField(
                  value = inputText,
                  onValueChange = { inputText = it },
                  textStyle =
                    MaterialTheme.typography.bodyLarge.copy(
                      color = WhatsAppTextPrimary,
                      fontSize = (15f + fontDelta).sp,
                    ),
                  keyboardOptions =
                    KeyboardOptions(
                      imeAction = if (settings.enterIsSend) ImeAction.Send else ImeAction.Default
                    ),
                  keyboardActions =
                    KeyboardActions(
                      onSend = {
                        if (inputText.isNotBlank()) {
                          viewModel.sendMessage(
                            chat = chat,
                            text = inputText,
                            replyToText = replyToMessage?.text,
                          )
                          inputText = ""
                          replyToMessage = null
                        }
                      }
                    ),
                  maxLines = 4,
                  modifier =
                    Modifier.weight(1f)
                      .padding(vertical = 12.dp)
                      .testTag("chat_message_input"),
                  decorationBox = { inner ->
                    if (inputText.isEmpty()) {
                      Text(
                        text = stringResource(R.string.type_message_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = WhatsAppTextSecondary,
                      )
                    }
                    inner()
                  },
                )
                IconButton(
                  onClick = {
                    showEmojiPanel = false
                    showAttachGrid = !showAttachGrid
                  },
                  modifier = Modifier.testTag("chat_attach_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.AttachFile,
                    contentDescription = "Прикрепить",
                    tint = if (showAttachGrid) WhatsAppTeal else WhatsAppTextSecondary,
                  )
                }
                if (inputText.isBlank()) {
                  IconButton(
                    onClick = {
                      viewModel.sendMessage(chat, "📷 Фотография", MessageType.IMAGE)
                    }
                  ) {
                    Icon(
                      imageVector = Icons.Filled.CameraAlt,
                      contentDescription = "Камера",
                      tint = WhatsAppTextSecondary,
                    )
                  }
                }
              }
            }
          }

          Spacer(Modifier.width(6.dp))

          // Green Circular Send / Mic Button
          IconButton(
            onClick = {
              if (settings.classicSoundsEnabled) {
                CompatUtils.triggerHapticTick(context)
              }
              if (isRecordingVoice) {
                isRecordingVoice = false
                viewModel.sendMessage(
                  chat = chat,
                  text = "Голосовое сообщение",
                  messageType = MessageType.VOICE,
                  voiceDurationSec = voiceElapsedSec.coerceAtLeast(1L),
                )
              } else if (inputText.isNotBlank()) {
                viewModel.sendMessage(
                  chat = chat,
                  text = inputText,
                  replyToText = replyToMessage?.text,
                )
                inputText = ""
                replyToMessage = null
              } else {
                isRecordingVoice = true
              }
            },
            modifier =
              Modifier.size(48.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(if (isRecordingVoice) WhatsAppMissedRed else WhatsAppTeal)
                .testTag("chat_send_or_mic_button"),
          ) {
            Icon(
              imageVector =
                when {
                  isRecordingVoice -> Icons.Filled.Stop
                  inputText.isNotBlank() -> Icons.AutoMirrored.Filled.Send
                  else -> Icons.Filled.Mic
                },
              contentDescription =
                if (inputText.isNotBlank()) "Отправить" else "Голосовое сообщение",
              tint = Color.White,
            )
          }
        }

        // Classic Emoji Tray
        AnimatedVisibility(visible = showEmojiPanel) {
          val emojis =
            listOf(
              "😊", "😂", "❤️", "👍", "🙏", "🎉", "🔥", "😎",
              "🤔", "😢", "😍", "👌", "🚀", "📱", "☕", "✨",
            )
          Surface(
            color = Color(0xFFECEFF1),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              emojis.chunked(8).forEach { row ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                  row.forEach { emoji ->
                    Box(
                      modifier =
                        Modifier.size(40.dp)
                          .clip(CircleShape)
                          .clickable { inputText += emoji },
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(text = emoji, fontSize = 22.sp)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  selectedMessageForActions?.let { msg ->
    AlertDialog(
      onDismissRequest = { selectedMessageForActions = null },
      containerColor = Color.White,
      title = { Text("Действия с сообщением", style = MaterialTheme.typography.titleMedium) },
      text = {
        Column {
          TextButton(
            onClick = {
              replyToMessage = msg
              selectedMessageForActions = null
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Ответить", color = WhatsAppTextPrimary, modifier = Modifier.fillMaxWidth())
          }
          if (msg.senderId == viewModel.currentUserId) {
            TextButton(
              onClick = {
                viewModel.cycleMessageReceipt(chat.id, msg)
                selectedMessageForActions = null
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                "Переключить статус доставки (✓ / ✓✓)",
                color = WhatsAppTextPrimary,
                modifier = Modifier.fillMaxWidth(),
              )
            }
            TextButton(
              onClick = {
                viewModel.deleteMessage(chat.id, msg.id)
                selectedMessageForActions = null
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Удалить", color = WhatsAppMissedRed, modifier = Modifier.fillMaxWidth())
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { selectedMessageForActions = null }) {
          Text("Закрыть", color = WhatsAppTeal)
        }
      },
    )
  }

  if (showSimulateIncomingDialog) {
    var replyText by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showSimulateIncomingDialog = false },
      containerColor = Color.White,
      title = { Text("Входящий ответ от ${chat.title}", color = WhatsAppTeal) },
      text = {
        OutlinedTextField(
          value = replyText,
          onValueChange = { replyText = it },
          label = { Text("Текст входящего сообщения") },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            if (replyText.isNotBlank()) {
              viewModel.sendMessage(
                chat = chat,
                text = replyText,
                asContactReply = true,
              )
              showSimulateIncomingDialog = false
            }
          }
        ) {
          Text("Получить", color = WhatsAppTeal)
        }
      },
      dismissButton = {
        TextButton(onClick = { showSimulateIncomingDialog = false }) {
          Text("Отмена", color = WhatsAppTextSecondary)
        }
      },
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageBubbleRow(
  message: ChatMessage,
  isOutgoing: Boolean,
  showTail: Boolean,
  isGroup: Boolean,
  fontDeltaSp: Float,
  isPlayingVoice: Boolean,
  onToggleVoicePlay: () -> Unit,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (isOutgoing) Arrangement.End else Arrangement.Start,
  ) {
    KitKatSpeechBubble(
      isOutgoing = isOutgoing,
      showTail = showTail,
      modifier =
        Modifier.widthIn(max = 300.dp)
          .combinedClickable(onClick = onClick, onLongClick = onLongClick)
          .testTag("message_bubble_${message.id}"),
    ) {
      Column {
        if (!isOutgoing && isGroup) {
          Text(
            text = message.senderName,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = WhatsAppMediumTeal,
          )
          Spacer(Modifier.height(2.dp))
        }

        if (!message.replyToText.isNullOrBlank()) {
          Surface(
            color = Color(0x14000000),
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
          ) {
            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
              Box(modifier = Modifier.width(3.dp).height(18.dp).background(WhatsAppTeal))
              Spacer(Modifier.width(6.dp))
              Text(
                text = message.replyToText,
                style = MaterialTheme.typography.labelMedium,
                color = WhatsAppTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        if (MessageType.fromRaw(message.messageType) == MessageType.VOICE) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.widthIn(min = 180.dp),
          ) {
            IconButton(
              onClick = onToggleVoicePlay,
              modifier = Modifier.size(36.dp),
            ) {
              Icon(
                imageVector = if (isPlayingVoice) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = "Воспроизвести голосовое",
                tint = WhatsAppTeal,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              LinearProgressIndicator(
                progress = { if (isPlayingVoice) 0.65f else 0.0f },
                color = WhatsAppLightGreen,
                trackColor = Color(0x33075E54),
                modifier = Modifier.fillMaxWidth().height(3.dp),
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = CompatUtils.formatDuration(message.voiceDurationSec.toInt()),
                style = MaterialTheme.typography.labelSmall,
                color = WhatsAppTextSecondary,
              )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
              imageVector = Icons.Filled.Mic,
              contentDescription = null,
              tint = WhatsAppLightGreen,
              modifier = Modifier.size(18.dp),
            )
          }
        } else {
          Text(
            text = message.text,
            style =
              MaterialTheme.typography.bodyLarge.copy(
                fontSize = (15f + fontDeltaSp).sp,
                lineHeight = (20f + fontDeltaSp).sp,
              ),
            color = WhatsAppTextPrimary,
          )
        }

        Spacer(Modifier.height(2.dp))

        Row(
          modifier = Modifier.align(Alignment.End),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = CompatUtils.formatMessageTime(message.createdAt),
            style = MaterialTheme.typography.labelSmall,
            color = WhatsAppTextTimestamp,
            fontSize = 11.sp,
          )
          if (isOutgoing) {
            DeliveryTicks(
              status = DeliveryStatus.fromRaw(message.deliveryStatus),
              size = 15.dp,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AttachCircleButton(
  label: String,
  icon: ImageVector,
  color: Color,
  onClick: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.clickable(onClick = onClick).padding(4.dp),
  ) {
    Box(
      modifier = Modifier.size(50.dp).clip(CircleShape).background(color),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = Color.White,
        modifier = Modifier.size(24.dp),
      )
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = WhatsAppTextSecondary,
    )
  }
}
