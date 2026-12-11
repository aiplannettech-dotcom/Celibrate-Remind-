package com.example

import com.example.data.local.DefaultCategories
import com.example.data.local.ReminderCategoryEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.ReminderWithDetails
import com.example.domain.date.ReminderDateCalculator
import com.example.domain.model.RepeatFrequency
import com.example.domain.model.SimpleDate
import com.example.domain.model.WeekStartDay
import com.example.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderDateCalculatorTest {

  private val birthdayCategory = ReminderCategoryEntity(
    id = 1L,
    name = "Birthday Reminder",
    iconKey = "cake",
    colorHex = 0xFFEC4899,
    isBuiltIn = true,
    isBirthday = true,
  )

  private val anniversaryCategory = ReminderCategoryEntity(
    id = 2L,
    name = "Wedding Anniversary Reminder",
    iconKey = "favorite",
    colorHex = 0xFFF43F5E,
    isBuiltIn = true,
    isAnniversary = true,
  )

  @Test
  fun `leap year detection handles century rules accurately`() {
    assertTrue(ReminderDateCalculator.isLeapYear(2024))
    assertTrue(ReminderDateCalculator.isLeapYear(2000))
    assertFalse(ReminderDateCalculator.isLeapYear(1900))
    assertFalse(ReminderDateCalculator.isLeapYear(2026))
  }

  @Test
  fun `feb 29 birthday clamps to feb 28 in non leap year and stays feb 29 in leap year`() {
    val leapBirthday = ReminderEntity(
      id = 10L,
      title = "Leap Day Birthday",
      categoryId = 1L,
      eventYear = 2000,
      eventMonth = 2,
      eventDay = 29,
      hasKnownYear = true,
      repeatFrequency = RepeatFrequency.YEARLY,
    )

    val item2026 = ReminderDateCalculator.toDisplayItem(
      ReminderWithDetails(leapBirthday, birthdayCategory, emptyList()),
      today = SimpleDate(2026, 2, 10),
    )
    assertEquals(SimpleDate(2026, 2, 28), item2026.nextOccurrence)
    assertEquals(18, item2026.daysRemaining)
    assertEquals(26, item2026.turningAge)

    val item2028 = ReminderDateCalculator.toDisplayItem(
      ReminderWithDetails(leapBirthday, birthdayCategory, emptyList()),
      today = SimpleDate(2028, 2, 1),
    )
    assertEquals(SimpleDate(2028, 2, 29), item2028.nextOccurrence)
    assertEquals(28, item2028.daysRemaining)
    assertEquals(28, item2028.turningAge)
  }

  @Test
  fun `past yearly birthday rolls over to next year and computes turning age`() {
    val birthday = ReminderEntity(
      id = 11L,
      title = "Maya's Birthday",
      categoryId = 1L,
      eventYear = 1998,
      eventMonth = 5,
      eventDay = 15,
      hasKnownYear = true,
      repeatFrequency = RepeatFrequency.YEARLY,
    )

    val item = ReminderDateCalculator.toDisplayItem(
      ReminderWithDetails(birthday, birthdayCategory, emptyList()),
      today = SimpleDate(2026, 12, 11),
    )
    assertEquals(SimpleDate(2027, 5, 15), item.nextOccurrence)
    assertEquals(29, item.turningAge)
    assertTrue(item.daysRemaining > 100)
  }

  @Test
  fun `anniversary computes years completed accurately`() {
    val anniversary = ReminderEntity(
      id = 12L,
      title = "Wedding Anniversary",
      categoryId = 2L,
      eventYear = 2020,
      eventMonth = 12,
      eventDay = 14,
      hasKnownYear = true,
      repeatFrequency = RepeatFrequency.YEARLY,
    )

    val item = ReminderDateCalculator.toDisplayItem(
      ReminderWithDetails(anniversary, anniversaryCategory, emptyList()),
      today = SimpleDate(2026, 12, 11),
    )
    assertEquals(SimpleDate(2026, 12, 14), item.nextOccurrence)
    assertEquals(3, item.daysRemaining)
    assertEquals(6, item.yearsCompleted)
    assertTrue(item.isThisMonth)
  }

  @Test
  fun `monthly reminder on 31st clamps to 28th in february`() {
    val bill = ReminderEntity(
      id = 13L,
      title = "Month End Bill",
      eventYear = 2026,
      eventMonth = 1,
      eventDay = 31,
      repeatFrequency = RepeatFrequency.MONTHLY,
    )

    val next = ReminderDateCalculator.nextOccurrence(bill, SimpleDate(2026, 2, 5))
    assertEquals(SimpleDate(2026, 2, 28), next)
  }

  @Test
  fun `weekly occurrences in month generate expected dates`() {
    val weekly = ReminderEntity(
      id = 14L,
      title = "Weekly Sync",
      eventYear = 2026,
      eventMonth = 12,
      eventDay = 4,
      repeatFrequency = RepeatFrequency.WEEKLY,
    )
    val occurrences = ReminderDateCalculator.occurrencesInMonth(weekly, null, 2026, 12)
    assertEquals(
      listOf(
        SimpleDate(2026, 12, 4),
        SimpleDate(2026, 12, 11),
        SimpleDate(2026, 12, 18),
        SimpleDate(2026, 12, 25),
      ),
      occurrences,
    )
  }

  @Test
  fun `calendar grid respects week start day and contains full month`() {
    val headersSun = ReminderDateCalculator.weekdayHeaders(WeekStartDay.SUNDAY)
    assertEquals("Sun", headersSun.first())

    val headersMon = ReminderDateCalculator.weekdayHeaders(WeekStartDay.MONDAY)
    assertEquals("Mon", headersMon.first())

    val grid = ReminderDateCalculator.buildMonthGrid(2026, 12, WeekStartDay.MONDAY)
    assertTrue(grid.size == 35 || grid.size == 42)
    assertTrue(grid.contains(SimpleDate(2026, 12, 1)))
    assertTrue(grid.contains(SimpleDate(2026, 12, 31)))
  }

  @Test
  fun `all 11 default categories are seeded and requestCodes are unique per offset`() {
    val builtIn = DefaultCategories.builtInCategories()
    assertEquals(11, builtIn.size)

    val codes = listOf(0, 1, 3, 7).map { offset ->
      ReminderScheduler.requestCodeFor(reminderId = 42L, offsetDays = offset)
    }
    assertEquals(4, codes.distinct().size)
  }
}
