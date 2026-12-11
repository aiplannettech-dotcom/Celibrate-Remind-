package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIconMapper {

  data class IconChoice(val key: String, val label: String, val icon: ImageVector)

  val customIconChoices: List<IconChoice> = listOf(
    IconChoice("bookmark", "Bookmark", Icons.Rounded.Bookmark),
    IconChoice("cake", "Birthday", Icons.Rounded.Cake),
    IconChoice("favorite", "Love", Icons.Rounded.Favorite),
    IconChoice("celebration", "Party", Icons.Rounded.Celebration),
    IconChoice("auto_awesome", "Special", Icons.Rounded.AutoAwesome),
    IconChoice("work", "Work", Icons.Rounded.Work),
    IconChoice("flight", "Travel", Icons.Rounded.Flight),
    IconChoice("school", "Study", Icons.Rounded.School),
    IconChoice("pets", "Pets", Icons.Rounded.Pets),
    IconChoice("fitness_center", "Fitness", Icons.Rounded.FitnessCenter),
    IconChoice("shopping_bag", "Shopping", Icons.Rounded.ShoppingBag),
    IconChoice("home", "Home", Icons.Rounded.Home),
    IconChoice("music_note", "Music", Icons.Rounded.MusicNote),
    IconChoice("receipt_long", "Bills", Icons.Rounded.ReceiptLong),
    IconChoice("medication", "Health", Icons.Rounded.Medication),
    IconChoice("task_alt", "Task", Icons.Rounded.TaskAlt),
  )

  val customColorChoices: List<Long> = listOf(
    0xFF5B21B6, // Deep Purple
    0xFF7C3AED, // Violet
    0xFFEC4899, // Celebration Pink
    0xFFF43F5E, // Rose
    0xFF0EA5E9, // Sky Blue
    0xFFF97316, // Soft Orange
    0xFFF59E0B, // Amber
    0xFF10B981, // Emerald
    0xFF14B8A6, // Teal
    0xFF4F46E5, // Indigo
  )

  fun iconForKey(key: String?): ImageVector {
    return when (key) {
      "cake" -> Icons.Rounded.Cake
      "favorite" -> Icons.Rounded.Favorite
      "volunteer_activism" -> Icons.Rounded.VolunteerActivism
      "diamond" -> Icons.Rounded.Diamond
      "work" -> Icons.Rounded.Work
      "celebration" -> Icons.Rounded.Celebration
      "auto_awesome" -> Icons.Rounded.AutoAwesome
      "receipt_long" -> Icons.Rounded.ReceiptLong
      "medication" -> Icons.Rounded.Medication
      "task_alt" -> Icons.Rounded.TaskAlt
      "bookmark" -> Icons.Rounded.Bookmark
      "flight" -> Icons.Rounded.Flight
      "school" -> Icons.Rounded.School
      "pets" -> Icons.Rounded.Pets
      "fitness_center" -> Icons.Rounded.FitnessCenter
      "shopping_bag" -> Icons.Rounded.ShoppingBag
      "home" -> Icons.Rounded.Home
      "music_note" -> Icons.Rounded.MusicNote
      else -> Icons.Rounded.NotificationsActive
    }
  }

  fun colorForHex(hex: Long?): Color {
    return if (hex != null) Color(hex) else Color(0xFF5B21B6)
  }
}
