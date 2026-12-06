package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CallKind
import com.example.data.DeliveryStatus
import com.example.ui.theme.WhatsAppCheckBlue
import com.example.ui.theme.WhatsAppDarkTeal
import com.example.ui.theme.WhatsAppIncomingBorder
import com.example.ui.theme.WhatsAppIncomingBubble
import com.example.ui.theme.WhatsAppLightGreen
import com.example.ui.theme.WhatsAppMissedRed
import com.example.ui.theme.WhatsAppOutgoingBorder
import com.example.ui.theme.WhatsAppOutgoingBubble
import com.example.ui.theme.WhatsAppTeal
import com.example.ui.theme.WhatsAppTickGray
import com.example.util.CompatUtils
import com.example.viewmodel.ActiveCallState

@Composable
fun ContactAvatar(
  initials: String,
  colorHex: String,
  size: Dp = 48.dp,
  isGroup: Boolean = false,
  photoUrl: String? = null,
  showOnlineDot: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val bgColor = CompatUtils.parseHexColor(colorHex)
  Box(modifier = modifier.size(size)) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .clip(CircleShape)
          .background(bgColor),
      contentAlignment = Alignment.Center,
    ) {
      if (!photoUrl.isNullOrBlank()) {
        AsyncImage(
          model = photoUrl,
          contentDescription = "Аватар",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
        )
      } else if (isGroup) {
        Icon(
          imageVector = Icons.Filled.Group,
          contentDescription = "Группа",
          tint = Color.White,
          modifier = Modifier.size(size * 0.54f),
        )
      } else {
        Text(
          text = initials.take(2),
          color = Color.White,
          fontWeight = FontWeight.Medium,
          fontSize = (size.value * 0.36f).sp,
        )
      }
    }
    if (showOnlineDot) {
      Box(
        modifier =
          Modifier.size(12.dp)
            .align(Alignment.BottomEnd)
            .clip(CircleShape)
            .background(WhatsAppLightGreen)
            .border(2.dp, Color.White, CircleShape)
      )
    }
  }
}

@Composable
fun DeliveryTicks(
  status: DeliveryStatus,
  modifier: Modifier = Modifier,
  size: Dp = 16.dp,
) {
  val icon =
    when (status) {
      DeliveryStatus.SENT -> Icons.Filled.Done
      DeliveryStatus.DELIVERED,
      DeliveryStatus.READ -> Icons.Filled.DoneAll
    }
  val tint =
    when (status) {
      DeliveryStatus.READ -> WhatsAppCheckBlue
      DeliveryStatus.SENT,
      DeliveryStatus.DELIVERED -> WhatsAppTickGray
    }
  val desc =
    when (status) {
      DeliveryStatus.SENT -> "Отправлено"
      DeliveryStatus.DELIVERED -> "Доставлено"
      DeliveryStatus.READ -> "Прочитано"
    }
  Icon(
    imageVector = icon,
    contentDescription = desc,
    tint = tint,
    modifier = modifier.size(size),
  )
}

/**
 * Classic 2014 KitKat-era WhatsApp speech bubble with crisp corner tail.
 */
@Composable
fun KitKatSpeechBubble(
  isOutgoing: Boolean,
  showTail: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val fillColor = if (isOutgoing) WhatsAppOutgoingBubble else WhatsAppIncomingBubble
  val borderColor = if (isOutgoing) WhatsAppOutgoingBorder else WhatsAppIncomingBorder

  Box(
    modifier =
      modifier
        .padding(
          start = if (!isOutgoing && showTail) 0.dp else if (!isOutgoing) 8.dp else 0.dp,
          end = if (isOutgoing && showTail) 0.dp else if (isOutgoing) 8.dp else 0.dp,
        )
        .drawBehind {
          val tailW = if (showTail) 8.dp.toPx() else 0f
          val radius = 7.dp.toPx()
          val left = if (!isOutgoing) tailW else 0f
          val right = if (isOutgoing) size.width - tailW else size.width
          val bodyW = (right - left).coerceAtLeast(1f)

          // Subtle KitKat 1dp drop shadow
          drawRoundRect(
            color = Color(0x1E000000),
            topLeft = Offset(left, 1.5.dp.toPx()),
            size = Size(bodyW, size.height),
            cornerRadius = CornerRadius(radius, radius),
          )

          drawRoundRect(
            color = fillColor,
            topLeft = Offset(left, 0f),
            size = Size(bodyW, size.height),
            cornerRadius = CornerRadius(radius, radius),
          )

          drawRoundRect(
            color = borderColor,
            topLeft = Offset(left, 0f),
            size = Size(bodyW, size.height),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = 0.7.dp.toPx()),
          )

          if (showTail) {
            val tailPath = Path()
            if (isOutgoing) {
              val startX = right - 4.dp.toPx()
              tailPath.moveTo(startX, 0f)
              tailPath.lineTo(size.width, 0f)
              tailPath.lineTo(right, 10.dp.toPx())
              tailPath.close()
            } else {
              val startX = left + 4.dp.toPx()
              tailPath.moveTo(startX, 0f)
              tailPath.lineTo(0f, 0f)
              tailPath.lineTo(left, 10.dp.toPx())
              tailPath.close()
            }
            drawPath(path = tailPath, color = fillColor, style = Fill)
          }
        }
        .padding(
          start = if (!isOutgoing && showTail) 16.dp else 10.dp,
          end = if (isOutgoing && showTail) 16.dp else 10.dp,
          top = 6.dp,
          bottom = 6.dp,
        )
  ) {
    content()
  }
}

@Composable
fun KitKatHeaderFrame(
  modifier: Modifier = Modifier,
  elevation: Dp = 4.dp,
  content: @Composable () -> Unit,
) {
  Surface(
    color = WhatsAppTeal,
    contentColor = Color.White,
    shadowElevation = elevation,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column {
      // Classic Android L/KitKat tinted status bar strip
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .background(WhatsAppDarkTeal)
            .windowInsetsPadding(WindowInsets.statusBars)
      )
      content()
    }
  }
}

@Composable
fun ActiveCallOverlay(
  callState: ActiveCallState,
  onToggleMute: () -> Unit,
  onToggleSpeaker: () -> Unit,
  onHangUp: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(WhatsAppDarkTeal)
        .windowInsetsPadding(WindowInsets.statusBars)
        .navigationBarsPadding()
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (callState.callKind == CallKind.VIDEO) {
            Icon(
              imageVector = Icons.Filled.Videocam,
              contentDescription = "Видеозвонок",
              tint = Color(0xFFB3D3CE),
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text =
              if (callState.callKind == CallKind.VIDEO) "ВИДЕОЗВОНОК WHATSAPP"
              else "ЗВОНОК WHATSAPP",
            style = MaterialTheme.typography.titleSmall,
            color = Color(0xFFB3D3CE),
          )
        }
        Spacer(Modifier.height(14.dp))
        Text(
          text = callState.contactName,
          style = MaterialTheme.typography.headlineSmall,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text =
            if (callState.elapsedSeconds < 2L) "Вызов…"
            else CompatUtils.formatDuration(callState.elapsedSeconds.toInt()),
          style = MaterialTheme.typography.bodyLarge,
          color = Color(0xFFD0ECE8),
        )
      }

      ContactAvatar(
        initials = callState.avatarInitials,
        colorHex = callState.avatarColorHex,
        size = 132.dp,
      )

      Surface(
        color = WhatsAppTeal,
        shape = MaterialTheme.shapes.large,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onToggleSpeaker,
            modifier =
              Modifier.size(56.dp)
                .clip(CircleShape)
                .background(if (callState.isSpeakerOn) Color(0x33FFFFFF) else Color.Transparent)
                .testTag("call_speaker_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.VolumeUp,
              contentDescription = "Громкая связь",
              tint = Color.White,
              modifier = Modifier.size(28.dp),
            )
          }

          IconButton(
            onClick = onHangUp,
            modifier =
              Modifier.size(64.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(WhatsAppMissedRed)
                .testTag("call_hangup_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.CallEnd,
              contentDescription = "Завершить звонок",
              tint = Color.White,
              modifier = Modifier.size(30.dp),
            )
          }

          IconButton(
            onClick = onToggleMute,
            modifier =
              Modifier.size(56.dp)
                .clip(CircleShape)
                .background(if (callState.isMuted) Color(0x33FFFFFF) else Color.Transparent)
                .testTag("call_mute_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.MicOff,
              contentDescription = "Отключить микрофон",
              tint = Color.White,
              modifier = Modifier.size(28.dp),
            )
          }
        }
      }
    }
  }
}
