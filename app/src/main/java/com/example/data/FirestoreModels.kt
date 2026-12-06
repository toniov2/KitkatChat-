package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DeliveryStatus {
  SENT,
  DELIVERED,
  READ;

  companion object {
    fun fromRaw(raw: String?): DeliveryStatus =
      entries.firstOrNull { it.name == raw } ?: SENT
  }
}

enum class MessageType {
  TEXT,
  VOICE,
  IMAGE,
  SYSTEM;

  companion object {
    fun fromRaw(raw: String?): MessageType =
      entries.firstOrNull { it.name == raw } ?: TEXT
  }
}

enum class CallDirection {
  INCOMING,
  OUTGOING,
  MISSED;

  companion object {
    fun fromRaw(raw: String?): CallDirection =
      entries.firstOrNull { it.name == raw } ?: OUTGOING
  }
}

enum class CallKind {
  VOICE,
  VIDEO;

  companion object {
    fun fromRaw(raw: String?): CallKind =
      entries.firstOrNull { it.name == raw } ?: VOICE
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val aboutStatus: String = "Hey there! I am using WhatsApp.",
  val phoneLabel: String = "",
  val photoUrl: String? = null,
  val readReceiptsEnabled: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Contact(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val phone: String = "",
  val aboutStatus: String = "Hey there! I am using WhatsApp.",
  val avatarColorHex: String = "#128C7E",
  val avatarInitials: String = "?",
  val linkedUid: String? = null,
  val lastSeenLabel: String = "был(а) недавно",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CallLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val chatId: String = "",
  val contactName: String = "",
  val avatarColorHex: String = "#128C7E",
  val avatarInitials: String = "?",
  val callDirection: String = CallDirection.OUTGOING.name,
  val callKind: String = CallKind.VOICE.name,
  val durationSeconds: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
  @DocumentId val id: String = "",
  val ownerId: String = "",
  val memberUids: List<String> = emptyList(),
  val title: String = "",
  val subtitle: String = "",
  val avatarColorHex: String = "#128C7E",
  val avatarInitials: String = "?",
  val chatType: String = "DIRECT",
  val lastMessageText: String = "",
  val lastMessageSenderId: String = "",
  val lastMessageStatus: String = DeliveryStatus.SENT.name,
  val unreadCount: Long = 0L,
  val pinned: Boolean = false,
  val muted: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
  @DocumentId val id: String = "",
  val chatId: String = "",
  val senderId: String = "",
  val senderName: String = "",
  val senderRole: String = "SELF",
  val text: String = "",
  val messageType: String = MessageType.TEXT.name,
  val voiceDurationSec: Long = 0L,
  val deliveryStatus: String = DeliveryStatus.SENT.name,
  val memberUids: List<String> = emptyList(),
  val replyToText: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)
