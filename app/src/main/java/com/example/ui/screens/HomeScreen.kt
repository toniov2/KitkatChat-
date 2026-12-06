package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.AddIcCall
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CallDirection
import com.example.data.CallKind
import com.example.data.CallLog
import com.example.data.ChatThread
import com.example.data.Contact
import com.example.data.DeliveryStatus
import com.example.ui.components.ContactAvatar
import com.example.ui.components.DeliveryTicks
import com.example.ui.components.KitKatHeaderFrame
import com.example.ui.theme.WhatsAppDivider
import com.example.ui.theme.WhatsAppLightGreen
import com.example.ui.theme.WhatsAppMediumTeal
import com.example.ui.theme.WhatsAppMissedRed
import com.example.ui.theme.WhatsAppSurface
import com.example.ui.theme.WhatsAppTabInactive
import com.example.ui.theme.WhatsAppTeal
import com.example.ui.theme.WhatsAppTextPrimary
import com.example.ui.theme.WhatsAppTextSecondary
import com.example.ui.theme.WhatsAppTextTimestamp
import com.example.util.CompatUtils
import com.example.viewmodel.UiState
import com.example.viewmodel.WhatsAppViewModel
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
  viewModel: WhatsAppViewModel,
  currentUser: FirebaseUser,
  onOpenChat: (String) -> Unit,
  onOpenProfile: () -> Unit,
  onOpenSettings: () -> Unit,
  onSignOut: () -> Unit,
) {
  val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
  val contactsState by viewModel.contactsState.collectAsStateWithLifecycle()
  val callsState by viewModel.callsState.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })

  var isSearching by remember { mutableStateOf(false) }
  var searchQuery by remember { mutableStateOf("") }
  var showOverflowMenu by remember { mutableStateOf(false) }

  var showNewChatDialog by remember { mutableStateOf(false) }
  var showNewGroupDialog by remember { mutableStateOf(false) }
  var showAddContactDialog by remember { mutableStateOf(false) }
  var selectedChatForMenu by remember { mutableStateOf<ChatThread?>(null) }

  LaunchedEffect(viewModel) {
    viewModel.feedback.collect { msg -> snackbarHostState.showSnackbar(msg) }
  }

  val totalUnread =
    (chatsState as? UiState.Success)?.data?.sumOf { it.unreadCount } ?: 0L

  val tabTitles =
    listOf(
      stringResource(R.string.tab_calls),
      stringResource(R.string.tab_chats),
      stringResource(R.string.tab_contacts),
    )

  Scaffold(
    containerColor = WhatsAppSurface,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      KitKatHeaderFrame(elevation = 4.dp) {
        if (isSearching) {
          Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = {
                isSearching = false
                searchQuery = ""
              },
              modifier = Modifier.testTag("search_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Закрыть поиск",
                tint = Color.White,
              )
            }
            BasicTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              singleLine = true,
              cursorBrush = SolidColor(Color.White),
              textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
              modifier = Modifier.weight(1f).padding(horizontal = 8.dp).testTag("home_search_input"),
              decorationBox = { inner ->
                if (searchQuery.isEmpty()) {
                  Text(
                    text = stringResource(R.string.search_hint),
                    color = WhatsAppTabInactive,
                    style = MaterialTheme.typography.bodyLarge,
                  )
                }
                inner()
              },
            )
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Очистить",
                  tint = Color.White,
                )
              }
            }
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "WhatsApp",
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = { isSearching = true },
              modifier = Modifier.testTag("home_search_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "Поиск",
                tint = Color.White,
              )
            }
            Box {
              IconButton(
                onClick = { showOverflowMenu = true },
                modifier = Modifier.testTag("home_overflow_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.MoreVert,
                  contentDescription = "Меню",
                  tint = Color.White,
                )
              }
              DropdownMenu(
                expanded = showOverflowMenu,
                onDismissRequest = { showOverflowMenu = false },
                containerColor = Color.White,
              ) {
                DropdownMenuItem(
                  text = { Text("Новая группа", color = WhatsAppTextPrimary) },
                  onClick = {
                    showOverflowMenu = false
                    showNewGroupDialog = true
                  },
                )
                DropdownMenuItem(
                  text = { Text("Новый контакт", color = WhatsAppTextPrimary) },
                  onClick = {
                    showOverflowMenu = false
                    showAddContactDialog = true
                  },
                )
                DropdownMenuItem(
                  text = { Text("Загрузить демо-чаты 2014", color = WhatsAppTextPrimary) },
                  onClick = {
                    showOverflowMenu = false
                    viewModel.seedDemoData(currentUser)
                  },
                )
                DropdownMenuItem(
                  text = { Text("Профиль и статус", color = WhatsAppTextPrimary) },
                  onClick = {
                    showOverflowMenu = false
                    onOpenProfile()
                  },
                )
                DropdownMenuItem(
                  text = { Text("Настройки", color = WhatsAppTextPrimary) },
                  onClick = {
                    showOverflowMenu = false
                    onOpenSettings()
                  },
                )
                DropdownMenuItem(
                  text = { Text("Выйти", color = WhatsAppMissedRed) },
                  onClick = {
                    showOverflowMenu = false
                    onSignOut()
                  },
                )
              }
            }
          }
        }

        TabRow(
          selectedTabIndex = pagerState.currentPage,
          containerColor = WhatsAppTeal,
          contentColor = Color.White,
          indicator = { tabPositions ->
            if (pagerState.currentPage < tabPositions.size) {
              TabRowDefaults.SecondaryIndicator(
                modifier = Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                height = 3.dp,
                color = Color.White,
              )
            }
          },
          divider = {},
        ) {
          tabTitles.forEachIndexed { index, title ->
            val selected = pagerState.currentPage == index
            Tab(
              selected = selected,
              onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
              modifier = Modifier.height(44.dp).testTag("tab_$index"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = title,
                  style = MaterialTheme.typography.titleSmall,
                  color = if (selected) Color.White else WhatsAppTabInactive,
                )
                if (index == 1 && totalUnread > 0L) {
                  Box(
                    modifier =
                      Modifier.clip(CircleShape)
                        .background(if (selected) Color.White else WhatsAppTabInactive)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = totalUnread.toString(),
                      color = WhatsAppTeal,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
          }
        }
      }
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          when (pagerState.currentPage) {
            0 -> {
              val firstChat = (chatsState as? UiState.Success)?.data?.firstOrNull()
              if (firstChat != null) {
                viewModel.startCall(
                  chatId = firstChat.id,
                  contactName = firstChat.title,
                  avatarColorHex = firstChat.avatarColorHex,
                  avatarInitials = firstChat.avatarInitials,
                  callKind = CallKind.VOICE,
                )
              } else {
                showNewChatDialog = true
              }
            }
            1 -> showNewChatDialog = true
            else -> showAddContactDialog = true
          }
        },
        containerColor = WhatsAppLightGreen,
        contentColor = Color.White,
        shape = CircleShape,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
        modifier = Modifier.navigationBarsPadding().testTag("home_fab"),
      ) {
        Icon(
          imageVector =
            when (pagerState.currentPage) {
              0 -> Icons.Filled.AddIcCall
              1 -> Icons.AutoMirrored.Filled.Chat
              else -> Icons.Filled.PersonAdd
            },
          contentDescription = "Создать",
        )
      }
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
      ) { page ->
        when (page) {
          0 ->
            CallsTabContent(
              callsState = callsState,
              query = searchQuery,
              onCallClick = { call ->
                viewModel.startCall(
                  chatId = call.chatId,
                  contactName = call.contactName,
                  avatarColorHex = call.avatarColorHex,
                  avatarInitials = call.avatarInitials,
                  callKind = CallKind.fromRaw(call.callKind),
                )
              },
            )
          1 ->
            ChatsTabContent(
              chatsState = chatsState,
              currentUserId = viewModel.currentUserId,
              query = searchQuery,
              isBusy = isBusy,
              onChatClick = onOpenChat,
              onChatLongClick = { selectedChatForMenu = it },
              onNewChat = { showNewChatDialog = true },
              onLoadDemo = { viewModel.seedDemoData(currentUser) },
            )
          2 ->
            ContactsTabContent(
              contactsState = contactsState,
              query = searchQuery,
              onContactClick = { contact ->
                viewModel.openOrCreateChatForContact(contact) { chatId -> onOpenChat(chatId) }
              },
              onAddContact = { showAddContactDialog = true },
            )
        }
      }
    }
  }

  // Context dialog for long-pressed chat
  selectedChatForMenu?.let { chat ->
    AlertDialog(
      onDismissRequest = { selectedChatForMenu = null },
      containerColor = Color.White,
      title = { Text(chat.title, style = MaterialTheme.typography.titleMedium) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          TextButton(
            onClick = {
              viewModel.togglePinChat(chat)
              selectedChatForMenu = null
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = if (chat.pinned) "Открепить чат" else "Закрепить чат сверху",
              color = WhatsAppTextPrimary,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          TextButton(
            onClick = {
              viewModel.toggleMuteChat(chat)
              selectedChatForMenu = null
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = if (chat.muted) "Включить уведомления" else "Отключить уведомления",
              color = WhatsAppTextPrimary,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          if (chat.unreadCount > 0L) {
            TextButton(
              onClick = {
                viewModel.markChatRead(chat)
                selectedChatForMenu = null
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "Отметить как прочитанный",
                color = WhatsAppTextPrimary,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
          TextButton(
            onClick = {
              viewModel.deleteChat(chat.id)
              selectedChatForMenu = null
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Удалить чат",
              color = WhatsAppMissedRed,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { selectedChatForMenu = null }) {
          Text("Закрыть", color = WhatsAppTeal)
        }
      },
    )
  }

  if (showNewChatDialog) {
    CreateChatDialog(
      isGroup = false,
      onDismiss = { showNewChatDialog = false },
      onConfirm = { title, subtitle, partnerUid, initMsg ->
        showNewChatDialog = false
        viewModel.createNewChat(
          title = title,
          subtitle = subtitle.ifBlank { "в сети" },
          chatType = "DIRECT",
          partnerUid = partnerUid,
          initialMessage = initMsg,
        ) { chatId ->
          onOpenChat(chatId)
        }
      },
    )
  }

  if (showNewGroupDialog) {
    CreateChatDialog(
      isGroup = true,
      onDismiss = { showNewGroupDialog = false },
      onConfirm = { title, subtitle, partnerUid, initMsg ->
        showNewGroupDialog = false
        viewModel.createNewChat(
          title = title,
          subtitle = subtitle.ifBlank { "Вы и участники" },
          chatType = "GROUP",
          partnerUid = partnerUid,
          initialMessage = initMsg.ifBlank { "Группа «$title» создана" },
        ) { chatId ->
          onOpenChat(chatId)
        }
      },
    )
  }

  if (showAddContactDialog) {
    AddContactDialog(
      onDismiss = { showAddContactDialog = false },
      onConfirm = { name, phone, about, uid ->
        showAddContactDialog = false
        viewModel.addContact(name, phone, about, uid)
      },
    )
  }
}

@Composable
private fun ChatsTabContent(
  chatsState: UiState<List<ChatThread>>,
  currentUserId: String,
  query: String,
  isBusy: Boolean,
  onChatClick: (String) -> Unit,
  onChatLongClick: (ChatThread) -> Unit,
  onNewChat: () -> Unit,
  onLoadDemo: () -> Unit,
) {
  when (chatsState) {
    UiState.Loading ->
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = WhatsAppMediumTeal)
      }
    is UiState.Error ->
      Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(
          text = chatsState.message,
          color = WhatsAppMissedRed,
          textAlign = TextAlign.Center,
        )
      }
    is UiState.Success -> {
      val filtered =
        remember(chatsState.data, query) {
          if (query.isBlank()) chatsState.data
          else
            chatsState.data.filter {
              it.title.contains(query, ignoreCase = true) ||
                it.lastMessageText.contains(query, ignoreCase = true)
            }
        }
      if (filtered.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxSize().padding(32.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Chat,
            contentDescription = null,
            tint = WhatsAppMediumTeal.copy(alpha = 0.45f),
            modifier = Modifier.size(64.dp),
          )
          Spacer(Modifier.height(14.dp))
          Text(
            text = stringResource(R.string.empty_chats_title),
            style = MaterialTheme.typography.titleMedium,
            color = WhatsAppTextPrimary,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.empty_chats_body),
            style = MaterialTheme.typography.bodyMedium,
            color = WhatsAppTextSecondary,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(20.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
              onClick = onNewChat,
              colors = ButtonDefaults.buttonColors(containerColor = WhatsAppTeal),
              shape = RoundedCornerShape(4.dp),
            ) {
              Text("Новый чат")
            }
            OutlinedButton(
              onClick = onLoadDemo,
              enabled = !isBusy,
              shape = RoundedCornerShape(4.dp),
              modifier = Modifier.testTag("load_demo_chats_button"),
            ) {
              Text("Демо-чаты", color = WhatsAppTeal)
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 88.dp),
        ) {
          items(filtered, key = { it.id }) { chat ->
            ChatListItemRow(
              chat = chat,
              currentUserId = currentUserId,
              onClick = { onChatClick(chat.id) },
              onLongClick = { onChatLongClick(chat) },
            )
            HorizontalDivider(
              modifier = Modifier.padding(start = 76.dp, end = 16.dp),
              thickness = 0.7.dp,
              color = WhatsAppDivider,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatListItemRow(
  chat: ChatThread,
  currentUserId: String,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
) {
  val hasUnread = chat.unreadCount > 0L
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        .padding(horizontal = 14.dp, vertical = 11.dp)
        .testTag("chat_row_${chat.id}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ContactAvatar(
      initials = chat.avatarInitials,
      colorHex = chat.avatarColorHex,
      size = 50.dp,
      isGroup = chat.chatType == "GROUP",
    )
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = chat.title,
          style = MaterialTheme.typography.titleMedium,
          color = WhatsAppTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = CompatUtils.formatChatListTime(chat.updatedAt ?: chat.createdAt),
          style = MaterialTheme.typography.labelSmall,
          color = if (hasUnread) WhatsAppLightGreen else WhatsAppTextTimestamp,
          fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.Normal,
        )
      }
      Spacer(Modifier.height(3.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (chat.lastMessageSenderId == currentUserId && chat.lastMessageText.isNotEmpty()) {
          DeliveryTicks(
            status = DeliveryStatus.fromRaw(chat.lastMessageStatus),
            size = 16.dp,
          )
          Spacer(Modifier.width(4.dp))
        }
        Text(
          text = chat.lastMessageText.ifEmpty { chat.subtitle.ifEmpty { "Начните переписку" } },
          style = MaterialTheme.typography.bodyMedium,
          color = WhatsAppTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (chat.pinned) {
          Spacer(Modifier.width(6.dp))
          Icon(
            imageVector = Icons.Filled.PushPin,
            contentDescription = "Закреплён",
            tint = WhatsAppTextTimestamp,
            modifier = Modifier.size(15.dp),
          )
        }
        if (chat.muted) {
          Spacer(Modifier.width(4.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.VolumeOff,
            contentDescription = "Без звука",
            tint = WhatsAppTextTimestamp,
            modifier = Modifier.size(16.dp),
          )
        }
        if (hasUnread) {
          Spacer(Modifier.width(6.dp))
          Box(
            modifier =
              Modifier.clip(CircleShape)
                .background(WhatsAppLightGreen)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = chat.unreadCount.toString(),
              color = Color.White,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CallsTabContent(
  callsState: UiState<List<CallLog>>,
  query: String,
  onCallClick: (CallLog) -> Unit,
) {
  when (callsState) {
    UiState.Loading ->
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = WhatsAppMediumTeal)
      }
    is UiState.Error ->
      Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text = callsState.message, color = WhatsAppMissedRed, textAlign = TextAlign.Center)
      }
    is UiState.Success -> {
      val filtered =
        remember(callsState.data, query) {
          if (query.isBlank()) callsState.data
          else callsState.data.filter { it.contactName.contains(query, ignoreCase = true) }
        }
      if (filtered.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxSize().padding(32.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Call,
            contentDescription = null,
            tint = WhatsAppMediumTeal.copy(alpha = 0.45f),
            modifier = Modifier.size(64.dp),
          )
          Spacer(Modifier.height(14.dp))
          Text(
            text = stringResource(R.string.empty_calls_title),
            style = MaterialTheme.typography.titleMedium,
            color = WhatsAppTextPrimary,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.empty_calls_body),
            style = MaterialTheme.typography.bodyMedium,
            color = WhatsAppTextSecondary,
            textAlign = TextAlign.Center,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 88.dp),
        ) {
          items(filtered, key = { it.id }) { call ->
            val direction = CallDirection.fromRaw(call.callDirection)
            val kind = CallKind.fromRaw(call.callKind)
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable { onCallClick(call) }
                  .padding(horizontal = 14.dp, vertical = 11.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              ContactAvatar(
                initials = call.avatarInitials,
                colorHex = call.avatarColorHex,
                size = 48.dp,
              )
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = call.contactName,
                  style = MaterialTheme.typography.titleMedium,
                  color = WhatsAppTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector =
                      when (direction) {
                        CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived
                        CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade
                        CallDirection.MISSED -> Icons.AutoMirrored.Filled.CallMissed
                      },
                    contentDescription = null,
                    tint =
                      if (direction == CallDirection.MISSED) WhatsAppMissedRed
                      else WhatsAppLightGreen,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  val durationText =
                    if (call.durationSeconds > 0L)
                      " · ${CompatUtils.formatDuration(call.durationSeconds.toInt())}"
                    else ""
                  Text(
                    text = "${CompatUtils.formatCallDateTime(call.createdAt)}$durationText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WhatsAppTextSecondary,
                  )
                }
              }
              IconButton(onClick = { onCallClick(call) }) {
                Icon(
                  imageVector =
                    if (kind == CallKind.VIDEO) Icons.Filled.Videocam else Icons.Filled.Call,
                  contentDescription = "Позвонить",
                  tint = WhatsAppTeal,
                )
              }
            }
            HorizontalDivider(
              modifier = Modifier.padding(start = 74.dp, end = 16.dp),
              thickness = 0.7.dp,
              color = WhatsAppDivider,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ContactsTabContent(
  contactsState: UiState<List<Contact>>,
  query: String,
  onContactClick: (Contact) -> Unit,
  onAddContact: () -> Unit,
) {
  when (contactsState) {
    UiState.Loading ->
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = WhatsAppMediumTeal)
      }
    is UiState.Error ->
      Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text = contactsState.message, color = WhatsAppMissedRed, textAlign = TextAlign.Center)
      }
    is UiState.Success -> {
      val filtered =
        remember(contactsState.data, query) {
          if (query.isBlank()) contactsState.data
          else
            contactsState.data.filter {
              it.name.contains(query, ignoreCase = true) ||
                it.phone.contains(query, ignoreCase = true)
            }
        }
      if (filtered.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxSize().padding(32.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.PersonAdd,
            contentDescription = null,
            tint = WhatsAppMediumTeal.copy(alpha = 0.45f),
            modifier = Modifier.size(64.dp),
          )
          Spacer(Modifier.height(14.dp))
          Text(
            text = stringResource(R.string.empty_contacts_title),
            style = MaterialTheme.typography.titleMedium,
            color = WhatsAppTextPrimary,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.empty_contacts_body),
            style = MaterialTheme.typography.bodyMedium,
            color = WhatsAppTextSecondary,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(20.dp))
          Button(
            onClick = onAddContact,
            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppTeal),
            shape = RoundedCornerShape(4.dp),
          ) {
            Text("Добавить контакт")
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 88.dp),
        ) {
          items(filtered, key = { it.id }) { contact ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable { onContactClick(contact) }
                  .padding(horizontal = 14.dp, vertical = 11.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              ContactAvatar(
                initials = contact.avatarInitials,
                colorHex = contact.avatarColorHex,
                size = 48.dp,
              )
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = contact.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = WhatsAppTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  text = contact.aboutStatus.ifBlank { contact.phone },
                  style = MaterialTheme.typography.bodyMedium,
                  color = WhatsAppTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = "MOBILE",
                style = MaterialTheme.typography.labelSmall,
                color = WhatsAppMediumTeal,
                fontWeight = FontWeight.Bold,
              )
            }
            HorizontalDivider(
              modifier = Modifier.padding(start = 74.dp, end = 16.dp),
              thickness = 0.7.dp,
              color = WhatsAppDivider,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CreateChatDialog(
  isGroup: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (title: String, subtitle: String, partnerUid: String?, initMsg: String) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var subtitle by remember { mutableStateOf("") }
  var partnerUid by remember { mutableStateOf("") }
  var initMsg by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    title = {
      Text(
        text = if (isGroup) "Новая группа" else "Новый чат",
        style = MaterialTheme.typography.titleLarge,
        color = WhatsAppTeal,
      )
    },
    text = {
      Column(
        modifier = Modifier.widthIn(max = 400.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(if (isGroup) "Название группы" else "Имя собеседника") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_chat_title"),
        )
        OutlinedTextField(
          value = subtitle,
          onValueChange = { subtitle = it },
          label = { Text(if (isGroup) "Участники" else "Статус (например: в сети)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = partnerUid,
          onValueChange = { partnerUid = it },
          label = { Text("UID собеседника (опционально)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = initMsg,
          onValueChange = { initMsg = it },
          label = { Text("Первое сообщение (опционально)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.isNotBlank()) {
            onConfirm(title, subtitle, partnerUid.takeIf { it.isNotBlank() }, initMsg)
          }
        },
        enabled = title.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppTeal),
        modifier = Modifier.testTag("dialog_chat_create"),
      ) {
        Text("Создать")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Отмена", color = WhatsAppTextSecondary) }
    },
  )
}

@Composable
private fun AddContactDialog(
  onDismiss: () -> Unit,
  onConfirm: (name: String, phone: String, about: String, uid: String?) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("+7 (900) ") }
  var about by remember { mutableStateOf("Hey there! I am using WhatsApp.") }
  var linkedUid by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    title = {
      Text(
        text = "Новый контакт",
        style = MaterialTheme.typography.titleLarge,
        color = WhatsAppTeal,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Имя") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_contact_name"),
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Телефон") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = about,
          onValueChange = { about = it },
          label = { Text("Статус") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = linkedUid,
          onValueChange = { linkedUid = it },
          label = { Text("UID для облачного чата (опционально)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.isNotBlank()) {
            onConfirm(name, phone, about, linkedUid.takeIf { it.isNotBlank() })
          }
        },
        enabled = name.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppTeal),
        modifier = Modifier.testTag("dialog_contact_save"),
      ) {
        Text("Сохранить")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Отмена", color = WhatsAppTextSecondary) }
    },
  )
}
