package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CallDirection
import com.example.data.CallKind
import com.example.data.CallLog
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.ClientSettings
import com.example.data.Contact
import com.example.data.DeliveryStatus
import com.example.data.FontSizeTier
import com.example.data.MessageType
import com.example.data.SettingsDataStore
import com.example.data.UserProfile
import com.example.data.WhatsAppRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>

  data class Success<T>(val data: T) : UiState<T>

  data class Error(val message: String) : UiState<Nothing>
}

data class ActiveCallState(
  val chatId: String,
  val contactName: String,
  val avatarColorHex: String,
  val avatarInitials: String,
  val callKind: CallKind,
  val elapsedSeconds: Long = 0L,
  val isMuted: Boolean = false,
  val isSpeakerOn: Boolean = false,
)

class WhatsAppViewModel(
  private val repository: WhatsAppRepository,
  private val settingsStore: SettingsDataStore,
  val currentUserId: String,
  currentUser: FirebaseUser,
) : ViewModel() {

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val feedback: SharedFlow<String> = _feedback.asSharedFlow()

  private val _activeChatId = MutableStateFlow<String?>(null)

  private val _activeCall = MutableStateFlow<ActiveCallState?>(null)
  val activeCall: StateFlow<ActiveCallState?> = _activeCall.asStateFlow()
  private var callTimerJob: Job? = null

  val settings: StateFlow<ClientSettings> =
    settingsStore.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = ClientSettings(),
    )

  val profileState: StateFlow<UiState<UserProfile?>> =
    repository
      .observeUserProfile(currentUserId)
      .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
      .catchFirestoreError("observeProfile")
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val chatsState: StateFlow<UiState<List<ChatThread>>> =
    repository
      .observeChats(currentUserId)
      .map<List<ChatThread>, UiState<List<ChatThread>>> { UiState.Success(it) }
      .catchFirestoreError("observeChats")
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val contactsState: StateFlow<UiState<List<Contact>>> =
    repository
      .observeContacts(currentUserId)
      .map<List<Contact>, UiState<List<Contact>>> { UiState.Success(it) }
      .catchFirestoreError("observeContacts")
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val callsState: StateFlow<UiState<List<CallLog>>> =
    repository
      .observeCalls(currentUserId)
      .map<List<CallLog>, UiState<List<CallLog>>> { UiState.Success(it) }
      .catchFirestoreError("observeCalls")
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  @OptIn(ExperimentalCoroutinesApi::class)
  val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> =
    _activeChatId
      .flatMapLatest { chatId ->
        if (chatId.isNullOrBlank()) {
          flowOf(UiState.Success(emptyList()))
        } else {
          repository
            .observeMessages(chatId, currentUserId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .catchFirestoreError("observeMessages")
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  init {
    viewModelScope.launch {
      repository.ensureUserProfile(currentUser).onFailure { err ->
        _feedback.tryEmit(err.localizedMessage ?: "Не удалось инициализировать профиль")
      }
    }
  }

  fun setActiveChat(chatId: String?) {
    _activeChatId.value = chatId
    if (!chatId.isNullOrBlank()) {
      val chat = (chatsState.value as? UiState.Success)?.data?.firstOrNull { it.id == chatId }
      if (chat != null && chat.unreadCount > 0L) {
        viewModelScope.launch {
          repository.updateChatPreferences(
            chatId = chat.id,
            pinned = chat.pinned,
            muted = chat.muted,
            unreadCount = 0L,
            title = chat.title,
            subtitle = chat.subtitle,
          )
        }
      }
    }
  }

  fun sendMessage(
    chat: ChatThread,
    text: String,
    messageType: MessageType = MessageType.TEXT,
    voiceDurationSec: Long = 0L,
    replyToText: String? = null,
    asContactReply: Boolean = false,
  ) {
    val clean = text.trim()
    if (clean.isEmpty()) return
    val myName =
      (profileState.value as? UiState.Success)?.data?.displayName?.takeIf { it.isNotBlank() }
        ?: "Вы"
    val senderName = if (asContactReply) chat.title else myName
    val senderRole = if (asContactReply) "CONTACT" else "SELF"
    val readReceipts =
      (profileState.value as? UiState.Success)?.data?.readReceiptsEnabled ?: true
    val initialStatus =
      if (asContactReply) DeliveryStatus.READ
      else if (readReceipts) DeliveryStatus.READ else DeliveryStatus.DELIVERED

    viewModelScope.launch {
      repository
        .sendMessage(
          chatId = chat.id,
          memberUids = chat.memberUids,
          senderName = senderName,
          senderRole = senderRole,
          text = clean,
          messageType = messageType,
          voiceDurationSec = voiceDurationSec,
          replyToText = replyToText,
          deliveryStatus = initialStatus,
        )
        .onFailure { err -> _feedback.tryEmit(err.localizedMessage ?: "Ошибка отправки") }
    }
  }

  fun cycleMessageReceipt(chatId: String, message: ChatMessage) {
    val current = DeliveryStatus.fromRaw(message.deliveryStatus)
    viewModelScope.launch {
      repository.cycleMessageDeliveryStatus(chatId, message.id, current).onFailure { err ->
        _feedback.tryEmit(err.localizedMessage ?: "Не удалось обновить статус")
      }
    }
  }

  fun deleteMessage(chatId: String, messageId: String) {
    viewModelScope.launch {
      repository.deleteMessage(chatId, messageId).onFailure { err ->
        _feedback.tryEmit(err.localizedMessage ?: "Не удалось удалить сообщение")
      }
    }
  }

  fun createNewChat(
    title: String,
    subtitle: String,
    chatType: String,
    partnerUid: String? = null,
    initialMessage: String? = null,
    onCreated: (String) -> Unit,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repository
        .createChat(title, subtitle, chatType, partnerUid, initialMessage)
        .onSuccess { chatId -> onCreated(chatId) }
        .onFailure { err -> _feedback.tryEmit(err.localizedMessage ?: "Не удалось создать чат") }
      _isBusy.value = false
    }
  }

  fun openOrCreateChatForContact(contact: Contact, onReady: (String) -> Unit) {
    val existingChats = (chatsState.value as? UiState.Success)?.data.orEmpty()
    val matched =
      existingChats.firstOrNull { chat ->
        chat.chatType == "DIRECT" &&
          (chat.title.equals(contact.name, ignoreCase = true) ||
            (!contact.linkedUid.isNullOrBlank() && contact.linkedUid in chat.memberUids))
      }
    if (matched != null) {
      onReady(matched.id)
      return
    }
    createNewChat(
      title = contact.name,
      subtitle = contact.lastSeenLabel.ifBlank { contact.aboutStatus },
      chatType = "DIRECT",
      partnerUid = contact.linkedUid,
      initialMessage = null,
      onCreated = onReady,
    )
  }

  fun addContact(
    name: String,
    phone: String,
    aboutStatus: String,
    linkedUid: String?,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repository
        .addContact(name, phone, aboutStatus, linkedUid)
        .onSuccess {
          _feedback.tryEmit("Контакт «${it.name}» добавлен")
          onDone()
        }
        .onFailure { err -> _feedback.tryEmit(err.localizedMessage ?: "Ошибка добавления контакта") }
      _isBusy.value = false
    }
  }

  fun deleteContact(contactId: String) {
    viewModelScope.launch {
      repository.deleteContact(contactId).onFailure { err ->
        _feedback.tryEmit(err.localizedMessage ?: "Не удалось удалить контакт")
      }
    }
  }

  fun togglePinChat(chat: ChatThread) {
    viewModelScope.launch {
      repository
        .updateChatPreferences(
          chatId = chat.id,
          pinned = !chat.pinned,
          muted = chat.muted,
          unreadCount = chat.unreadCount,
          title = chat.title,
          subtitle = chat.subtitle,
        )
        .onFailure { _feedback.tryEmit(it.localizedMessage ?: "Ошибка обновления чата") }
    }
  }

  fun toggleMuteChat(chat: ChatThread) {
    viewModelScope.launch {
      repository
        .updateChatPreferences(
          chatId = chat.id,
          pinned = chat.pinned,
          muted = !chat.muted,
          unreadCount = chat.unreadCount,
          title = chat.title,
          subtitle = chat.subtitle,
        )
        .onFailure { _feedback.tryEmit(it.localizedMessage ?: "Ошибка обновления чата") }
    }
  }

  fun markChatRead(chat: ChatThread) {
    viewModelScope.launch {
      repository.updateChatPreferences(
        chatId = chat.id,
        pinned = chat.pinned,
        muted = chat.muted,
        unreadCount = 0L,
        title = chat.title,
        subtitle = chat.subtitle,
      )
    }
  }

  fun deleteChat(chatId: String, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      repository
        .deleteChat(chatId)
        .onSuccess {
          _feedback.tryEmit("Чат удалён")
          onDeleted()
        }
        .onFailure { _feedback.tryEmit(it.localizedMessage ?: "Не удалось удалить чат") }
    }
  }

  fun updateProfile(
    displayName: String,
    aboutStatus: String,
    phoneLabel: String,
    readReceiptsEnabled: Boolean,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repository
        .updateUserProfile(displayName, aboutStatus, phoneLabel, readReceiptsEnabled)
        .onSuccess { _feedback.tryEmit("Профиль обновлён") }
        .onFailure { _feedback.tryEmit(it.localizedMessage ?: "Не удалось обновить профиль") }
      _isBusy.value = false
    }
  }

  fun seedDemoData(currentUser: FirebaseUser) {
    viewModelScope.launch {
      _isBusy.value = true
      repository
        .seedClassicKitKatDemo(currentUser)
        .onSuccess { _feedback.tryEmit("Демо-чаты в стиле KitKat загружены") }
        .onFailure { _feedback.tryEmit(it.localizedMessage ?: "Ошибка загрузки демо-данных") }
      _isBusy.value = false
    }
  }

  fun startCall(
    chatId: String,
    contactName: String,
    avatarColorHex: String,
    avatarInitials: String,
    callKind: CallKind,
  ) {
    callTimerJob?.cancel()
    _activeCall.value =
      ActiveCallState(
        chatId = chatId,
        contactName = contactName,
        avatarColorHex = avatarColorHex,
        avatarInitials = avatarInitials,
        callKind = callKind,
      )
    callTimerJob =
      viewModelScope.launch {
        while (true) {
          delay(1000L)
          _activeCall.value = _activeCall.value?.let { it.copy(elapsedSeconds = it.elapsedSeconds + 1L) }
        }
      }
  }

  fun toggleCallMute() {
    _activeCall.value = _activeCall.value?.let { it.copy(isMuted = !it.isMuted) }
  }

  fun toggleCallSpeaker() {
    _activeCall.value = _activeCall.value?.let { it.copy(isSpeakerOn = !it.isSpeakerOn) }
  }

  fun endActiveCall() {
    val call = _activeCall.value ?: return
    callTimerJob?.cancel()
    callTimerJob = null
    _activeCall.value = null
    viewModelScope.launch {
      val direction = if (call.elapsedSeconds < 2L) CallDirection.MISSED else CallDirection.OUTGOING
      repository.recordCall(
        chatId = call.chatId,
        contactName = call.contactName,
        avatarColorHex = call.avatarColorHex,
        avatarInitials = call.avatarInitials,
        callDirection = direction,
        callKind = call.callKind,
        durationSeconds = call.elapsedSeconds,
      )
    }
  }

  fun setShowDoodleWallpaper(enabled: Boolean) {
    viewModelScope.launch { settingsStore.setShowDoodleWallpaper(enabled) }
  }

  fun setEnterIsSend(enabled: Boolean) {
    viewModelScope.launch { settingsStore.setEnterIsSend(enabled) }
  }

  fun setFontSizeTier(tier: FontSizeTier) {
    viewModelScope.launch { settingsStore.setFontSizeTier(tier) }
  }

  fun setClassicSoundsEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsStore.setClassicSoundsEnabled(enabled) }
  }

  override fun onCleared() {
    super.onCleared()
    callTimerJob?.cancel()
  }

  private fun <T> Flow<UiState<T>>.catchFirestoreError(label: String): Flow<UiState<T>> =
    catch { error ->
      val firestoreError =
        generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error in $label", rootError)
      emit(UiState.Error(rootError.localizedMessage ?: "Ошибка синхронизации данных"))
    }

  private companion object {
    const val TAG = "WhatsAppVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
