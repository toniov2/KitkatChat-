package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CallKind
import com.example.data.ChatThread
import com.example.data.FontSizeTier
import com.example.data.WhatsAppRepository
import com.example.ui.components.ContactAvatar
import com.example.ui.components.KitKatHeaderFrame
import com.example.ui.theme.WhatsAppDivider
import com.example.ui.theme.WhatsAppLightGreen
import com.example.ui.theme.WhatsAppMediumTeal
import com.example.ui.theme.WhatsAppMissedRed
import com.example.ui.theme.WhatsAppSurface
import com.example.ui.theme.WhatsAppTeal
import com.example.ui.theme.WhatsAppTextPrimary
import com.example.ui.theme.WhatsAppTextSecondary
import com.example.ui.theme.WhatsAppWallpaperBeige
import com.example.util.CompatUtils
import com.example.viewmodel.UiState
import com.example.viewmodel.WhatsAppViewModel
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
  viewModel: WhatsAppViewModel,
  currentUser: FirebaseUser,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val profileState by viewModel.profileState.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val profile = (profileState as? UiState.Success)?.data

  var displayName by remember(profile?.displayName) {
    mutableStateOf(profile?.displayName ?: currentUser.displayName.orEmpty().ifBlank { "Пользователь" })
  }
  var aboutStatus by remember(profile?.aboutStatus) {
    mutableStateOf(profile?.aboutStatus ?: "Hey there! I am using WhatsApp.")
  }
  var phoneLabel by remember(profile?.phoneLabel) {
    mutableStateOf(profile?.phoneLabel ?: currentUser.email.orEmpty())
  }
  val readReceipts = profile?.readReceiptsEnabled ?: true

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(viewModel) {
    viewModel.feedback.collect { snackbarHostState.showSnackbar(it) }
  }

  val statusPresets =
    listOf(
      "Hey there! I am using WhatsApp.",
      "Доступен",
      "На работе",
      "В школе",
      "В кино",
      "Батарея садится",
    )

  Scaffold(
    containerColor = WhatsAppWallpaperBeige,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      KitKatHeaderFrame(elevation = 4.dp) {
        Row(
          modifier = Modifier.fillMaxWidth().height(56.dp).padding(end = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Назад",
              tint = Color.White,
            )
          }
          Text(
            text = stringResource(R.string.profile_title),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = {
              viewModel.updateProfile(displayName, aboutStatus, phoneLabel, readReceipts)
            },
            enabled = !isBusy,
            modifier = Modifier.testTag("profile_save_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Check,
              contentDescription = "Сохранить профиль",
              tint = Color.White,
            )
          }
        }
      }
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        ContactAvatar(
          initials = WhatsAppRepository.computeInitials(displayName),
          colorHex = WhatsAppRepository.pickAvatarColor(displayName),
          size = 104.dp,
          photoUrl = currentUser.photoUrl?.toString(),
        )
      }

      Surface(
        color = WhatsAppSurface,
        shape = RoundedCornerShape(4.dp),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = "ДАННЫЕ ПРОФИЛЯ",
            style = MaterialTheme.typography.titleSmall,
            color = WhatsAppTeal,
          )
          OutlinedTextField(
            value = displayName,
            onValueChange = { if (it.length <= 60) displayName = it },
            label = { Text("Ваше имя") },
            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = WhatsAppTeal) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
          )
          OutlinedTextField(
            value = phoneLabel,
            onValueChange = { if (it.length <= 40) phoneLabel = it },
            label = { Text("Телефон или контактная подпись") },
            leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, tint = WhatsAppTeal) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = aboutStatus,
            onValueChange = { if (it.length <= 139) aboutStatus = it },
            label = { Text("Статус (${aboutStatus.length}/139)") },
            leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null, tint = WhatsAppTeal) },
            modifier = Modifier.fillMaxWidth().testTag("profile_status_input"),
          )
          Text(
            text = "Быстрый выбор классического статуса:",
            style = MaterialTheme.typography.labelMedium,
            color = WhatsAppTextSecondary,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            statusPresets.forEach { preset ->
              FilterChip(
                selected = aboutStatus == preset,
                onClick = { aboutStatus = preset },
                label = { Text(preset, maxLines = 1) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = WhatsAppLightGreen.copy(alpha = 0.2f),
                    selectedLabelColor = WhatsAppTeal,
                  ),
              )
            }
          }
          Button(
            onClick = {
              viewModel.updateProfile(displayName, aboutStatus, phoneLabel, readReceipts)
            },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppTeal),
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
          ) {
            Text("СОХРАНИТЬ ИЗМЕНЕНИЯ")
          }
        }
      }

      Surface(
        color = WhatsAppSurface,
        shape = RoundedCornerShape(4.dp),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "ВАШ UID ДЛЯ ОБЛАЧНЫХ ЧАТОВ",
            style = MaterialTheme.typography.titleSmall,
            color = WhatsAppTeal,
          )
          Text(
            text = currentUser.uid,
            style = MaterialTheme.typography.bodyMedium,
            color = WhatsAppTextPrimary,
          )
          OutlinedButton(
            onClick = {
              val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
              cm.setPrimaryClip(ClipData.newPlainText("WhatsApp UID", currentUser.uid))
              scope.launch { snackbarHostState.showSnackbar("UID скопирован в буфер обмена") }
            },
            shape = RoundedCornerShape(4.dp),
          ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Копировать UID")
          }
        }
      }
    }
  }
}

@Composable
fun SettingsScreen(
  viewModel: WhatsAppViewModel,
  onBack: () -> Unit,
  onOpenProfile: () -> Unit,
  onSignOut: () -> Unit,
) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val profileState by viewModel.profileState.collectAsStateWithLifecycle()
  val profile = (profileState as? UiState.Success)?.data

  Scaffold(
    containerColor = WhatsAppWallpaperBeige,
    topBar = {
      KitKatHeaderFrame(elevation = 4.dp) {
        Row(
          modifier = Modifier.fillMaxWidth().height(56.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Назад",
              tint = Color.White,
            )
          }
          Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
        }
      }
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Profile Summary Card
      Surface(
        color = WhatsAppSurface,
        shape = RoundedCornerShape(4.dp),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenProfile),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val name = profile?.displayName?.ifBlank { "Профиль" } ?: "Профиль"
          ContactAvatar(
            initials = WhatsAppRepository.computeInitials(name),
            colorHex = WhatsAppRepository.pickAvatarColor(name),
            size = 56.dp,
            photoUrl = profile?.photoUrl,
          )
          Spacer(Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(text = name, style = MaterialTheme.typography.titleMedium, color = WhatsAppTextPrimary)
            Spacer(Modifier.height(2.dp))
            Text(
              text = profile?.aboutStatus ?: "Hey there! I am using WhatsApp.",
              style = MaterialTheme.typography.bodyMedium,
              color = WhatsAppTextSecondary,
            )
          }
        }
      }

      // Chat Settings Card
      Surface(
        color = WhatsAppSurface,
        shape = RoundedCornerShape(4.dp),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
          Text(
            text = "ЧАТЫ И ИНТЕРФЕЙС KITKAT",
            style = MaterialTheme.typography.titleSmall,
            color = WhatsAppTeal,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          )
          SettingsSwitchRow(
            title = "Классический узор обоев",
            subtitle = "Традиционный фон #ECE5DD с мелкими иконками",
            checked = settings.showDoodleWallpaper,
            onCheckedChange = viewModel::setShowDoodleWallpaper,
          )
          HorizontalDivider(color = WhatsAppDivider)
          SettingsSwitchRow(
            title = "Отправка клавишей Enter",
            subtitle = "Клавиша Enter сразу отправляет сообщение",
            checked = settings.enterIsSend,
            onCheckedChange = viewModel::setEnterIsSend,
          )
          HorizontalDivider(color = WhatsAppDivider)
          SettingsSwitchRow(
            title = "Синие галочки прочтения",
            subtitle = "Показывать двойные синие галочки #34B7F1",
            checked = profile?.readReceiptsEnabled ?: true,
            onCheckedChange = { enabled ->
              viewModel.updateProfile(
                displayName = profile?.displayName ?: "Пользователь",
                aboutStatus = profile?.aboutStatus ?: "Hey there! I am using WhatsApp.",
                phoneLabel = profile?.phoneLabel ?: "",
                readReceiptsEnabled = enabled,
              )
            },
          )
          HorizontalDivider(color = WhatsAppDivider)
          SettingsSwitchRow(
            title = "Тактильный отклик (Haptics)",
            subtitle = "Лёгкая вибрация при отправке и записи голоса",
            checked = settings.classicSoundsEnabled,
            onCheckedChange = viewModel::setClassicSoundsEnabled,
          )
          HorizontalDivider(color = WhatsAppDivider)
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = "Размер шрифта сообщений",
              style = MaterialTheme.typography.titleMedium,
              color = WhatsAppTextPrimary,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FontSizeTier.entries.forEach { tier ->
                FilterChip(
                  selected = settings.fontSizeTier == tier,
                  onClick = { viewModel.setFontSizeTier(tier) },
                  label = { Text(tier.label) },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = WhatsAppLightGreen.copy(alpha = 0.22f),
                      selectedLabelColor = WhatsAppTeal,
                    ),
                )
              }
            }
          }
        }
      }

      // Compatibility & Account Card
      Surface(
        color = WhatsAppSurface,
        shape = RoundedCornerShape(4.dp),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "СОВМЕСТИМОСТЬ И АККАУНТ",
            style = MaterialTheme.typography.titleSmall,
            color = WhatsAppTeal,
          )
          Text(
            text = CompatUtils.apiCompatibilitySummary(),
            style = MaterialTheme.typography.bodyMedium,
            color = WhatsAppTextPrimary,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = "Поддержка устаревших API обеспечена через API-независимое форматирование дат, векторную/растровую графику и адаптивный виброотклик (minSdk 24 – targetSdk 36).",
            style = MaterialTheme.typography.bodyMedium,
            color = WhatsAppTextSecondary,
          )
          Spacer(Modifier.height(6.dp))
          OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_sign_out_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ExitToApp,
              contentDescription = null,
              tint = WhatsAppMissedRed,
            )
            Spacer(Modifier.width(8.dp))
            Text("Выйти из аккаунта", color = WhatsAppMissedRed)
          }
        }
      }
    }
  }
}

@Composable
fun ContactInfoScreen(
  chatId: String,
  viewModel: WhatsAppViewModel,
  onBack: () -> Unit,
  onChatDeleted: () -> Unit,
) {
  val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
  val chat =
    (chatsState as? UiState.Success)?.data?.firstOrNull { it.id == chatId }
      ?: ChatThread(id = chatId, title = "Контакт", subtitle = "Hey there! I am using WhatsApp.")

  Scaffold(
    containerColor = WhatsAppWallpaperBeige,
    topBar = {
      KitKatHeaderFrame(elevation = 4.dp) {
        Row(
          modifier = Modifier.fillMaxWidth().height(56.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("contact_info_back")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Назад",
              tint = Color.White,
            )
          }
          Text(
            text = if (chat.chatType == "GROUP") "Данные группы" else "Данные контакта",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
        }
      }
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Classic Banner
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .background(WhatsAppTeal)
            .padding(vertical = 24.dp, horizontal = 20.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          ContactAvatar(
            initials = chat.avatarInitials,
            colorHex = chat.avatarColorHex,
            size = 96.dp,
            isGroup = chat.chatType == "GROUP",
          )
          Spacer(Modifier.height(12.dp))
          Text(
            text = chat.title,
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = chat.subtitle.ifBlank { "в сети" },
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFD0ECE8),
          )
        }
      }

      Column(
        modifier = Modifier.padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          color = WhatsAppSurface,
          shape = RoundedCornerShape(4.dp),
          shadowElevation = 2.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier =
                Modifier.clickable {
                    viewModel.startCall(
                      chatId = chat.id,
                      contactName = chat.title,
                      avatarColorHex = chat.avatarColorHex,
                      avatarInitials = chat.avatarInitials,
                      callKind = CallKind.VOICE,
                    )
                  }
                  .padding(12.dp),
            ) {
              Icon(Icons.Filled.Call, contentDescription = "Аудиозвонок", tint = WhatsAppTeal)
              Spacer(Modifier.height(4.dp))
              Text("Аудио", style = MaterialTheme.typography.labelMedium, color = WhatsAppTeal)
            }
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier =
                Modifier.clickable {
                    viewModel.startCall(
                      chatId = chat.id,
                      contactName = chat.title,
                      avatarColorHex = chat.avatarColorHex,
                      avatarInitials = chat.avatarInitials,
                      callKind = CallKind.VIDEO,
                    )
                  }
                  .padding(12.dp),
            ) {
              Icon(Icons.Filled.Videocam, contentDescription = "Видеозвонок", tint = WhatsAppTeal)
              Spacer(Modifier.height(4.dp))
              Text("Видео", style = MaterialTheme.typography.labelMedium, color = WhatsAppTeal)
            }
          }
        }

        Surface(
          color = WhatsAppSurface,
          shape = RoundedCornerShape(4.dp),
          shadowElevation = 2.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Filled.NotificationsOff, contentDescription = null, tint = WhatsAppMediumTeal)
              Spacer(Modifier.width(14.dp))
              Text(
                text = "Без звука",
                style = MaterialTheme.typography.titleMedium,
                color = WhatsAppTextPrimary,
                modifier = Modifier.weight(1f),
              )
              Switch(
                checked = chat.muted,
                onCheckedChange = { viewModel.toggleMuteChat(chat) },
                colors = SwitchDefaults.colors(checkedTrackColor = WhatsAppMediumTeal),
              )
            }
            HorizontalDivider(color = WhatsAppDivider)
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Filled.PushPin, contentDescription = null, tint = WhatsAppMediumTeal)
              Spacer(Modifier.width(14.dp))
              Text(
                text = "Закрепить чат",
                style = MaterialTheme.typography.titleMedium,
                color = WhatsAppTextPrimary,
                modifier = Modifier.weight(1f),
              )
              Switch(
                checked = chat.pinned,
                onCheckedChange = { viewModel.togglePinChat(chat) },
                colors = SwitchDefaults.colors(checkedTrackColor = WhatsAppMediumTeal),
              )
            }
          }
        }

        Surface(
          color = WhatsAppSurface,
          shape = RoundedCornerShape(4.dp),
          shadowElevation = 2.dp,
          modifier =
            Modifier.fillMaxWidth().clickable {
              viewModel.deleteChat(chat.id) { onChatDeleted() }
            },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.Delete, contentDescription = null, tint = WhatsAppMissedRed)
            Spacer(Modifier.width(14.dp))
            Text(
              text = "Удалить чат",
              style = MaterialTheme.typography.titleMedium,
              color = WhatsAppMissedRed,
            )
          }
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable { onCheckedChange(!checked) }
        .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.titleMedium, color = WhatsAppTextPrimary)
      Spacer(Modifier.height(2.dp))
      Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = WhatsAppTextSecondary)
    }
    Spacer(Modifier.width(12.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(checkedTrackColor = WhatsAppMediumTeal),
    )
  }
}
