package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.format.DateUtils
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Backward-compatible helpers covering Android API 24 through API 36 without requiring
 * API-26+ java.time desugaring or newer system-only APIs.
 */
object CompatUtils {

  @Suppress("DEPRECATION")
  fun triggerHapticTick(context: Context, durationMs: Long = 28L) {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator?.vibrate(
          VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
        )
      } else {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          vibrator?.vibrate(
            VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
          )
        } else {
          vibrator?.vibrate(durationMs)
        }
      }
    } catch (_: Exception) {
      // Ignore if device lacks vibrator hardware
    }
  }

  fun formatMessageTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    return formatter.format(date)
  }

  fun formatChatListTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return ""
    val timeMillis = date.time
    return when {
      DateUtils.isToday(timeMillis) -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
      DateUtils.isToday(timeMillis + DateUtils.DAY_IN_MILLIS) -> "Вчера"
      else -> SimpleDateFormat("dd.MM.yy", Locale.getDefault()).format(date)
    }
  }

  fun formatCallDateTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val timeMillis = date.time
    val timePart = SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
    return when {
      DateUtils.isToday(timeMillis) -> "Сегодня, $timePart"
      DateUtils.isToday(timeMillis + DateUtils.DAY_IN_MILLIS) -> "Вчера, $timePart"
      else -> SimpleDateFormat("d MMM, HH:mm", Locale("ru")).format(date)
    }
  }

  fun formatDayDivider(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val timeMillis = date.time
    return when {
      DateUtils.isToday(timeMillis) -> "СЕГОДНЯ"
      DateUtils.isToday(timeMillis + DateUtils.DAY_IN_MILLIS) -> "ВЧЕРА"
      else -> SimpleDateFormat("d MMMM yyyy", Locale("ru")).format(date).uppercase(Locale.getDefault())
    }
  }

  fun formatDuration(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
  }

  fun parseHexColor(hex: String, fallback: Color = Color(0xFF128C7E)): Color {
    return try {
      val clean = hex.trim().removePrefix("#")
      val parsed =
        when (clean.length) {
          6 -> ("FF$clean").toLong(16)
          8 -> clean.toLong(16)
          else -> return fallback
        }
      Color(parsed)
    } catch (_: Exception) {
      fallback
    }
  }

  fun apiCompatibilitySummary(): String {
    val codename =
      when {
        Build.VERSION.SDK_INT >= 35 -> "Android 15+ (Vanilla/Baklava)"
        Build.VERSION.SDK_INT == 34 -> "Android 14 (UpsideDownCake)"
        Build.VERSION.SDK_INT == 33 -> "Android 13 (Tiramisu)"
        Build.VERSION.SDK_INT >= 31 -> "Android 12"
        Build.VERSION.SDK_INT == 30 -> "Android 11"
        Build.VERSION.SDK_INT == 29 -> "Android 10"
        Build.VERSION.SDK_INT >= 26 -> "Android 8–9"
        else -> "Android 7 (Legacy Compat)"
      }
    return "API ${Build.VERSION.SDK_INT} · $codename (KitKat Visual Skin)"
  }
}
