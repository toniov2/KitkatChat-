package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WhatsAppRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth,
) {

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Требуется авторизация через Google.")
  }

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Active user mismatch" }
    val path = "users/$uid"
    emitAll(
      db.collection("users")
        .document(uid)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              UserProfile::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
    val uid = user.uid
    val path = "users/$uid"
    return try {
      val currentUid = requireUserId()
      check(currentUid == uid)
      val docRef = db.collection("users").document(uid)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        val displayName =
          user.displayName?.takeIf { it.isNotBlank() }?.take(60)
            ?: user.email?.substringBefore("@")?.take(60)
            ?: "Пользователь"
        val phoneLabel = user.email?.take(40) ?: "+7 (900) 000-00-00"
        val payload =
          mapOf(
              "userId" to uid,
              "displayName" to displayName,
              "aboutStatus" to "Hey there! I am using WhatsApp.",
              "phoneLabel" to phoneLabel,
              "photoUrl" to user.photoUrl?.toString()?.take(500),
              "readReceiptsEnabled" to true,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
            .filterValues { it != null }
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateUserProfile(
    displayName: String,
    aboutStatus: String,
    phoneLabel: String,
    readReceiptsEnabled: Boolean,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid
    val path = "users/${uid ?: "unauthenticated"}"
    return try {
      val activeUid = requireUserId()
      val cleanName = displayName.trim().take(60).ifEmpty { "Пользователь" }
      val cleanAbout = aboutStatus.trim().take(139)
      val cleanPhone = phoneLabel.trim().take(40)
      db.collection("users")
        .document(activeUid)
        .update(
          mapOf(
            "displayName" to cleanName,
            "aboutStatus" to cleanAbout,
            "phoneLabel" to cleanPhone,
            "readReceiptsEnabled" to readReceiptsEnabled,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  fun observeContacts(userId: String): Flow<List<Contact>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/contacts"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("contacts")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Contact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.name.lowercase() }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun addContact(
    name: String,
    phone: String,
    aboutStatus: String,
    linkedUid: String?,
  ): Result<Contact> {
    val uid = auth.currentUser?.uid
    val basePath = "users/${uid ?: "unauthenticated"}/contacts"
    return try {
      val activeUid = requireUserId()
      val cleanName = name.trim().take(60)
      require(cleanName.isNotEmpty()) { "Имя контакта не может быть пустым" }
      val cleanPhone = phone.trim().take(32).ifEmpty { "+7 (900) 123-45-67" }
      val cleanAbout = aboutStatus.trim().take(139).ifEmpty { "Hey there! I am using WhatsApp." }
      val cleanLinked = linkedUid?.trim()?.take(128)?.takeIf { it.isNotEmpty() }
      val initials = computeInitials(cleanName)
      val colorHex = pickAvatarColor(cleanName)
      val docRef = db.collection("users").document(activeUid).collection("contacts").document()
      val payload =
        mapOf(
            "userId" to activeUid,
            "name" to cleanName,
            "phone" to cleanPhone,
            "aboutStatus" to cleanAbout,
            "avatarColorHex" to colorHex,
            "avatarInitials" to initials,
            "linkedUid" to cleanLinked,
            "lastSeenLabel" to "был(а) сегодня в 12:30",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          .filterValues { it != null }
      docRef.set(payload).await()
      Result.success(
        Contact(
          id = docRef.id,
          userId = activeUid,
          name = cleanName,
          phone = cleanPhone,
          aboutStatus = cleanAbout,
          avatarColorHex = colorHex,
          avatarInitials = initials,
          linkedUid = cleanLinked,
          lastSeenLabel = "был(а) сегодня в 12:30",
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, basePath)
      Result.failure(e)
    }
  }

  suspend fun deleteContact(contactId: String): Result<Unit> {
    val uid = auth.currentUser?.uid
    val path = "users/${uid ?: "unauthenticated"}/contacts/$contactId"
    return try {
      val activeUid = requireUserId()
      require(contactId.isNotBlank())
      db.collection("users").document(activeUid).collection("contacts").document(contactId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  fun observeCalls(userId: String): Flow<List<CallLog>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/calls"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("calls")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(CallLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun recordCall(
    chatId: String,
    contactName: String,
    avatarColorHex: String,
    avatarInitials: String,
    callDirection: CallDirection,
    callKind: CallKind,
    durationSeconds: Long,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid
    val path = "users/${uid ?: "unauthenticated"}/calls"
    return try {
      val activeUid = requireUserId()
      val docRef = db.collection("users").document(activeUid).collection("calls").document()
      val payload =
        mapOf(
          "userId" to activeUid,
          "chatId" to chatId.take(128),
          "contactName" to contactName.trim().take(60).ifEmpty { "Собеседник" },
          "avatarColorHex" to avatarColorHex.take(9),
          "avatarInitials" to avatarInitials.take(3).ifEmpty { "?" },
          "callDirection" to callDirection.name,
          "callKind" to callKind.name,
          "durationSeconds" to durationSeconds.coerceIn(0L, 86400L),
          "createdAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  fun observeChats(userId: String): Flow<List<ChatThread>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "chats"
    emitAll(
      db.collection("chats")
        .whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareByDescending<ChatThread> { it.pinned }
                .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeMessages(chatId: String, userId: String): Flow<List<ChatMessage>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    require(chatId.isNotBlank())
    val path = "chats/$chatId/messages"
    emitAll(
      db.collection("chats")
        .document(chatId)
        .collection("messages")
        .whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun createChat(
    title: String,
    subtitle: String,
    chatType: String,
    partnerUid: String? = null,
    initialMessage: String? = null,
  ): Result<String> {
    val uid = auth.currentUser?.uid
    val path = "chats"
    return try {
      val activeUid = requireUserId()
      val cleanTitle = title.trim().take(80)
      require(cleanTitle.isNotEmpty()) { "Название чата не может быть пустым" }
      val cleanSubtitle = subtitle.trim().take(140)
      val cleanType = if (chatType == "GROUP") "GROUP" else "DIRECT"
      val members =
        buildList {
            add(activeUid)
            val cleanPartner = partnerUid?.trim()?.take(128)
            if (!cleanPartner.isNullOrEmpty() && cleanPartner != activeUid && isValidIdFormat(cleanPartner)) {
              add(cleanPartner)
            }
          }
          .distinct()
          .take(10)

      val docRef = db.collection("chats").document()
      val initials = computeInitials(cleanTitle)
      val colorHex = pickAvatarColor(cleanTitle)
      val cleanInitMsg = initialMessage?.trim()?.take(500) ?: ""

      val chatPayload =
        mapOf(
          "ownerId" to activeUid,
          "memberUids" to members,
          "title" to cleanTitle,
          "subtitle" to cleanSubtitle,
          "avatarColorHex" to colorHex,
          "avatarInitials" to initials,
          "chatType" to cleanType,
          "lastMessageText" to cleanInitMsg,
          "lastMessageSenderId" to if (cleanInitMsg.isNotEmpty()) activeUid else "",
          "lastMessageStatus" to DeliveryStatus.READ.name,
          "unreadCount" to 0L,
          "pinned" to false,
          "muted" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(chatPayload).await()

      if (cleanInitMsg.isNotEmpty()) {
        val msgRef = docRef.collection("messages").document()
        val msgPayload =
          mapOf(
            "chatId" to docRef.id,
            "senderId" to activeUid,
            "senderName" to cleanTitle,
            "senderRole" to if (cleanType == "GROUP") "CONTACT" else "SELF",
            "text" to cleanInitMsg,
            "messageType" to MessageType.SYSTEM.name,
            "voiceDurationSec" to 0L,
            "deliveryStatus" to DeliveryStatus.READ.name,
            "memberUids" to members,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        msgRef.set(msgPayload).await()
      }

      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun sendMessage(
    chatId: String,
    memberUids: List<String>,
    senderName: String,
    senderRole: String,
    text: String,
    messageType: MessageType = MessageType.TEXT,
    voiceDurationSec: Long = 0L,
    replyToText: String? = null,
    deliveryStatus: DeliveryStatus = DeliveryStatus.DELIVERED,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid
    val msgPath = "chats/$chatId/messages"
    return try {
      val activeUid = requireUserId()
      require(chatId.isNotBlank())
      val cleanText = text.trim().take(2000)
      require(cleanText.isNotEmpty()) { "Сообщение не может быть пустым" }
      val safeMembers =
        if (activeUid in memberUids) memberUids else (listOf(activeUid) + memberUids).distinct()
      val cleanSenderName = senderName.trim().take(80).ifEmpty { "Вы" }
      val cleanRole = if (senderRole == "CONTACT") "CONTACT" else "SELF"
      val cleanReply = replyToText?.trim()?.take(200)?.takeIf { it.isNotEmpty() }

      val chatRef = db.collection("chats").document(chatId)
      val msgRef = chatRef.collection("messages").document()

      val msgPayload =
        mapOf(
            "chatId" to chatId,
            "senderId" to activeUid,
            "senderName" to cleanSenderName,
            "senderRole" to cleanRole,
            "text" to cleanText,
            "messageType" to messageType.name,
            "voiceDurationSec" to voiceDurationSec.coerceIn(0L, 3600L),
            "deliveryStatus" to deliveryStatus.name,
            "memberUids" to safeMembers,
            "replyToText" to cleanReply,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          .filterValues { it != null }

      val previewText =
        when (messageType) {
          MessageType.VOICE -> "Голосовое сообщение (${voiceDurationSec}с)"
          else -> cleanText
        }.take(500)

      msgRef.set(msgPayload).await()

      chatRef
        .update(
          mapOf(
            "lastMessageText" to previewText,
            "lastMessageSenderId" to if (cleanRole == "SELF") activeUid else "contact",
            "lastMessageStatus" to deliveryStatus.name,
            "unreadCount" to 0L,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, msgPath)
      Result.failure(e)
    }
  }

  suspend fun cycleMessageDeliveryStatus(
    chatId: String,
    messageId: String,
    currentStatus: DeliveryStatus,
  ): Result<Unit> {
    val path = "chats/$chatId/messages/$messageId"
    return try {
      requireUserId()
      val next =
        when (currentStatus) {
          DeliveryStatus.SENT -> DeliveryStatus.DELIVERED
          DeliveryStatus.DELIVERED -> DeliveryStatus.READ
          DeliveryStatus.READ -> DeliveryStatus.SENT
        }
      db.collection("chats")
        .document(chatId)
        .collection("messages")
        .document(messageId)
        .update(
          mapOf(
            "deliveryStatus" to next.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteMessage(chatId: String, messageId: String): Result<Unit> {
    val path = "chats/$chatId/messages/$messageId"
    return try {
      requireUserId()
      db.collection("chats").document(chatId).collection("messages").document(messageId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun updateChatPreferences(
    chatId: String,
    pinned: Boolean,
    muted: Boolean,
    unreadCount: Long,
    title: String,
    subtitle: String,
  ): Result<Unit> {
    val path = "chats/$chatId"
    return try {
      requireUserId()
      db.collection("chats")
        .document(chatId)
        .update(
          mapOf(
            "pinned" to pinned,
            "muted" to muted,
            "unreadCount" to unreadCount.coerceIn(0L, 9999L),
            "title" to title.trim().take(80).ifEmpty { "Чат" },
            "subtitle" to subtitle.trim().take(140),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteChat(chatId: String): Result<Unit> {
    val path = "chats/$chatId"
    return try {
      requireUserId()
      db.collection("chats").document(chatId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun seedClassicKitKatDemo(user: FirebaseUser): Result<Unit> {
    val uid = user.uid
    return try {
      val activeUid = requireUserId()
      check(activeUid == uid)
      val senderName = user.displayName?.takeIf { it.isNotBlank() } ?: "Вы"

      // 1. Seed Contacts
      val contacts =
        listOf(
          Triple("Алина Смирнова", "+7 (916) 442-18-90", "В сети · Nexus 5 (KitKat 4.4.4)"),
          Triple("Максим Волков", "+7 (903) 785-04-12", "На работе"),
          Triple("Елена Ковалёва", "+7 (926) 310-55-08", "Hey there! I am using WhatsApp."),
          Triple("Артём Соколов", "+7 (985) 609-21-77", "В кино 🎬"),
        )
      contacts.forEach { (name, phone, about) ->
        addContact(name = name, phone = phone, aboutStatus = about, linkedUid = null)
      }

      // 2. Seed Chats + Messages
      val chat1 =
        createChat(
            title = "Алина Смирнова",
            subtitle = "в сети",
            chatType = "DIRECT",
          )
          .getOrThrow()
      sendMessage(
        chatId = chat1,
        memberUids = listOf(uid),
        senderName = "Алина Смирнова",
        senderRole = "CONTACT",
        text = "Привет! Поставила 4.4.4 KitKat на Nexus 5 — интерфейс просто летает 🚀",
        deliveryStatus = DeliveryStatus.READ,
      )
      sendMessage(
        chatId = chat1,
        memberUids = listOf(uid),
        senderName = senderName,
        senderRole = "SELF",
        text = "Круто! А как тебе новая тёмно-бирюзовая шапка и синие галочки?",
        deliveryStatus = DeliveryStatus.READ,
      )
      sendMessage(
        chatId = chat1,
        memberUids = listOf(uid),
        senderName = "Алина Смирнова",
        senderRole = "CONTACT",
        text = "Классическая палитра #075E54 смотрится максимально уютно!",
        messageType = MessageType.TEXT,
        deliveryStatus = DeliveryStatus.READ,
      )

      val group1 =
        createChat(
            title = "Android 4.4 KitKat Dev",
            subtitle = "Вы, Максим, Артём, Алина",
            chatType = "GROUP",
          )
          .getOrThrow()
      sendMessage(
        chatId = group1,
        memberUids = listOf(uid),
        senderName = "Максим Волков",
        senderRole = "CONTACT",
        text = "Ребята, проверили обратную совместимость на старых API? Всё работает плавно.",
        deliveryStatus = DeliveryStatus.READ,
      )
      sendMessage(
        chatId = group1,
        memberUids = listOf(uid),
        senderName = senderName,
        senderRole = "SELF",
        text = "Голосовое сообщение: тесты прошли успешно!",
        messageType = MessageType.VOICE,
        voiceDurationSec = 14L,
        deliveryStatus = DeliveryStatus.DELIVERED,
      )

      val chat2 =
        createChat(
            title = "Елена Ковалёва",
            subtitle = "был(а) сегодня в 18:45",
            chatType = "DIRECT",
          )
          .getOrThrow()
      sendMessage(
        chatId = chat2,
        memberUids = listOf(uid),
        senderName = senderName,
        senderRole = "SELF",
        text = "Не забудь захватить зарядку mini-USB к вечеру",
        deliveryStatus = DeliveryStatus.SENT,
      )

      // 3. Seed Call Logs
      recordCall(
        chatId = chat1,
        contactName = "Алина Смирнова",
        avatarColorHex = pickAvatarColor("Алина Смирнова"),
        avatarInitials = computeInitials("Алина Смирнова"),
        callDirection = CallDirection.INCOMING,
        callKind = CallKind.VOICE,
        durationSeconds = 184L,
      )
      recordCall(
        chatId = chat2,
        contactName = "Елена Ковалёва",
        avatarColorHex = pickAvatarColor("Елена Ковалёва"),
        avatarInitials = computeInitials("Елена Ковалёва"),
        callDirection = CallDirection.MISSED,
        callKind = CallKind.VOICE,
        durationSeconds = 0L,
      )
      recordCall(
        chatId = group1,
        contactName = "Максим Волков",
        avatarColorHex = pickAvatarColor("Максим Волков"),
        avatarInitials = computeInitials("Максим Волков"),
        callDirection = CallDirection.OUTGOING,
        callKind = CallKind.VIDEO,
        durationSeconds = 342L,
      )

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "seedClassicKitKatDemo")
      Result.failure(e)
    }
  }

  private fun isValidIdFormat(id: String): Boolean =
    id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))

  companion object {
    private val AVATAR_PALETTE =
      listOf("#128C7E", "#00897B", "#3949AB", "#D81B60", "#FB8C00", "#5E35B1", "#039BE5", "#43A047")

    fun computeInitials(name: String): String {
      val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
      return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
      }.take(3)
    }

    fun pickAvatarColor(seed: String): String {
      val idx = (seed.hashCode() and 0x7FFFFFFF) % AVATAR_PALETTE.size
      return AVATAR_PALETTE[idx]
    }
  }
}
