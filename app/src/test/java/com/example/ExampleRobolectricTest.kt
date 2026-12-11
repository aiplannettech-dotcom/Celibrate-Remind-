package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BackupManager
import com.example.data.local.DefaultCategories
import com.example.data.local.ReminderEntity
import com.example.data.local.ReminderWithDetails
import com.example.domain.model.ReminderPriority
import com.example.domain.model.RepeatFrequency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app_name string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Celebrate & Remind", appName)
  }

  @Test
  fun `backup export and restore preserves reminders and custom categories`() {
    val customCategory = DefaultCategories.builtInCategories().first().copy(
      id = 99L,
      name = "Travel Trips",
      isBuiltIn = false,
      isBirthday = false,
      isAnniversary = false,
    )
    val reminder = ReminderEntity(
      id = 1L,
      title = "Japan Cherry Blossom",
      personName = "Family",
      categoryId = 99L,
      eventYear = 2027,
      eventMonth = 4,
      eventDay = 5,
      hasKnownYear = true,
      description = "Book flights early",
      repeatFrequency = RepeatFrequency.YEARLY,
      priority = ReminderPriority.HIGH,
      notifyOnDay = true,
      notifyOneDayBefore = true,
      notifySevenDaysBefore = true,
    )

    val json = BackupManager.exportToJson(
      categories = listOf(customCategory),
      reminders = listOf(ReminderWithDetails(reminder, customCategory, emptyList())),
    )

    val parsed = BackupManager.parseBackupJson(json)
    assertEquals(1, parsed.customCategories.size)
    assertEquals("Travel Trips", parsed.customCategories.first().name)
    assertEquals(1, parsed.reminders.size)
    val (restoredReminder, catName) = parsed.reminders.first()
    assertEquals("Japan Cherry Blossom", restoredReminder.title)
    assertEquals("Travel Trips", catName)
    assertEquals(RepeatFrequency.YEARLY, restoredReminder.repeatFrequency)
    assertTrue(restoredReminder.notifySevenDaysBefore)
  }
}
