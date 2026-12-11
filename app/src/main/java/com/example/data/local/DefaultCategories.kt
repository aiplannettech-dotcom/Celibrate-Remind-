package com.example.data.local

import com.example.domain.date.ReminderDateCalculator
import com.example.domain.model.ReminderPriority
import com.example.domain.model.RepeatFrequency
import com.example.domain.model.SimpleDate

object DefaultCategories {
  const val BIRTHDAY = "Birthday Reminder"
  const val WEDDING_ANNIVERSARY = "Wedding Anniversary Reminder"
  const val RELATIONSHIP_ANNIVERSARY = "Relationship Anniversary Reminder"
  const val ENGAGEMENT_ANNIVERSARY = "Engagement Anniversary"
  const val WORK_ANNIVERSARY = "Work Anniversary"
  const val FESTIVAL = "Festival Reminder"
  const val SPECIAL_OCCASION = "Special Occasion Reminder"
  const val BILL_PAYMENT = "Bill Payment Reminder"
  const val MEDICINE = "Medicine Reminder"
  const val PERSONAL_TASK = "Personal Task Reminder"
  const val CUSTOM = "Custom Reminder"

  fun builtInCategories(): List<ReminderCategoryEntity> = listOf(
    ReminderCategoryEntity(
      name = BIRTHDAY,
      iconKey = "cake",
      colorHex = 0xFFEC4899,
      isBuiltIn = true,
      isBirthday = true,
      isAnniversary = false,
      sortOrder = 1,
    ),
    ReminderCategoryEntity(
      name = WEDDING_ANNIVERSARY,
      iconKey = "favorite",
      colorHex = 0xFFF43F5E,
      isBuiltIn = true,
      isBirthday = false,
      isAnniversary = true,
      sortOrder = 2,
    ),
    ReminderCategoryEntity(
      name = RELATIONSHIP_ANNIVERSARY,
      iconKey = "volunteer_activism",
      colorHex = 0xFFDB2777,
      isBuiltIn = true,
      isBirthday = false,
      isAnniversary = true,
      sortOrder = 3,
    ),
    ReminderCategoryEntity(
      name = ENGAGEMENT_ANNIVERSARY,
      iconKey = "diamond",
      colorHex = 0xFF8B5CF6,
      isBuiltIn = true,
      isBirthday = false,
      isAnniversary = true,
      sortOrder = 4,
    ),
    ReminderCategoryEntity(
      name = WORK_ANNIVERSARY,
      iconKey = "work",
      colorHex = 0xFF0EA5E9,
      isBuiltIn = true,
      isBirthday = false,
      isAnniversary = true,
      sortOrder = 5,
    ),
    ReminderCategoryEntity(
      name = FESTIVAL,
      iconKey = "celebration",
      colorHex = 0xFFF97316,
      isBuiltIn = true,
      isBirthday = false,
      isAnniversary = false,
      sortOrder = 6,
    ),
    ReminderCategoryEntity(
      name = SPECIAL_OCCASION,
      iconKey = "auto_awesome",
      colorHex = 0xFF6D28D9,
      isBuiltIn = true,
      isBirthday = false,
      isAnniversary = false,
      sortOrder = 7,
    ),
    ReminderCategoryEntity(
      name = BILL_PAYMENT,
      iconKey = "receipt_long",
      colorHex = 0xFFF59E0B,
      isBuiltIn = true,
      isBirthday = false,
      isAnniversary = false,
      sortOrder = 8,
    ),
    ReminderCategoryEntity(
      name = MEDICINE,
      iconKey = "medication",
      colorHex = 0xFF10B981,
      isBuiltIn = true,
      isBirthday = false,
      isAnniversary = false,
      sortOrder = 9,
    ),
    ReminderCategoryEntity(
      name = PERSONAL_TASK,
      iconKey = "task_alt",
      colorHex = 0xFF4F46E5,
      isBuiltIn = true,
      isBirthday = false,
      isAnniversary = false,
      sortOrder = 10,
    ),
    ReminderCategoryEntity(
      name = CUSTOM,
      iconKey = "bookmark",
      colorHex = 0xFF14B8A6,
      isBuiltIn = true,
      isBirthday = false,
      isAnniversary = false,
      sortOrder = 11,
    ),
  )

  fun buildDemoReminders(
    categories: List<ReminderCategoryEntity>,
    today: SimpleDate = ReminderDateCalculator.today(),
  ): List<ReminderEntity> {
    fun catId(name: String): Long? =
      categories.firstOrNull { it.name == name }?.id ?: categories.firstOrNull()?.id

    val tomorrow = ReminderDateCalculator.addDays(today, 1)
    val in3Days = ReminderDateCalculator.addDays(today, 3)
    val in6Days = ReminderDateCalculator.addDays(today, 6)
    val in12Days = ReminderDateCalculator.addDays(today, 12)
    val in18Days = ReminderDateCalculator.addDays(today, 18)

    return listOf(
      ReminderEntity(
        title = "Maya's Birthday",
        personName = "Maya Lin",
        categoryId = catId(BIRTHDAY),
        eventYear = today.year - 28,
        eventMonth = today.month,
        eventDay = today.day,
        hasKnownYear = true,
        eventHour = 19,
        eventMinute = 0,
        description = "Surprise dinner at the rooftop bistro. Bring lavender bouquet!",
        repeatFrequency = RepeatFrequency.YEARLY,
        priority = ReminderPriority.HIGH,
        notifyOnDay = true,
        notifyOneDayBefore = true,
        notifyThreeDaysBefore = true,
        notifySevenDaysBefore = false,
        customNotifyHour = 9,
        customNotifyMinute = 0,
        isDemoSample = true,
      ),
      ReminderEntity(
        title = "Wedding Anniversary",
        personName = "Alex & Jordan",
        categoryId = catId(WEDDING_ANNIVERSARY),
        eventYear = today.year - 5,
        eventMonth = in3Days.month,
        eventDay = in3Days.day,
        hasKnownYear = true,
        eventHour = 20,
        eventMinute = 0,
        description = "5th wooden anniversary celebration. Reservation confirmed.",
        repeatFrequency = RepeatFrequency.YEARLY,
        priority = ReminderPriority.HIGH,
        notifyOnDay = true,
        notifyOneDayBefore = true,
        notifyThreeDaysBefore = true,
        notifySevenDaysBefore = true,
        customNotifyHour = 8,
        customNotifyMinute = 30,
        isDemoSample = true,
      ),
      ReminderEntity(
        title = "Dad's Birthday",
        personName = "Robert Carter",
        categoryId = catId(BIRTHDAY),
        eventYear = today.year - 60,
        eventMonth = in6Days.month,
        eventDay = in6Days.day,
        hasKnownYear = true,
        description = "Milestone 60th birthday family brunch!",
        repeatFrequency = RepeatFrequency.YEARLY,
        priority = ReminderPriority.HIGH,
        notifyOnDay = true,
        notifyOneDayBefore = true,
        notifyThreeDaysBefore = true,
        notifySevenDaysBefore = true,
        isDemoSample = true,
      ),
      ReminderEntity(
        title = "Internet & Fiber Bill",
        categoryId = catId(BILL_PAYMENT),
        eventYear = tomorrow.year,
        eventMonth = tomorrow.month,
        eventDay = tomorrow.day,
        hasKnownYear = true,
        description = "Monthly auto-pay check and invoice archive.",
        repeatFrequency = RepeatFrequency.MONTHLY,
        priority = ReminderPriority.MEDIUM,
        notifyOnDay = true,
        notifyOneDayBefore = true,
        isDemoSample = true,
      ),
      ReminderEntity(
        title = "Evening Vitamin D3",
        categoryId = catId(MEDICINE),
        eventYear = today.year,
        eventMonth = today.month,
        eventDay = today.day,
        hasKnownYear = true,
        eventHour = 20,
        eventMinute = 30,
        description = "Take 1 capsule after dinner.",
        repeatFrequency = RepeatFrequency.DAILY,
        priority = ReminderPriority.MEDIUM,
        notifyOnDay = true,
        notifyOneDayBefore = false,
        customNotifyHour = 20,
        customNotifyMinute = 30,
        isDemoSample = true,
      ),
      ReminderEntity(
        title = "Work Anniversary at Studio",
        personName = "Priya Nair",
        categoryId = catId(WORK_ANNIVERSARY),
        eventYear = today.year - 3,
        eventMonth = in12Days.month,
        eventDay = in12Days.day,
        hasKnownYear = true,
        description = "Send congratulatory team card and coffee gift.",
        repeatFrequency = RepeatFrequency.YEARLY,
        priority = ReminderPriority.LOW,
        notifyOnDay = true,
        notifyOneDayBefore = true,
        isDemoSample = true,
      ),
      ReminderEntity(
        title = "Winter Lantern Festival",
        categoryId = catId(FESTIVAL),
        eventYear = in18Days.year,
        eventMonth = in18Days.month,
        eventDay = in18Days.day,
        hasKnownYear = true,
        eventHour = 18,
        eventMinute = 0,
        description = "Community lantern walk and street food night.",
        repeatFrequency = RepeatFrequency.YEARLY,
        priority = ReminderPriority.MEDIUM,
        notifyOnDay = true,
        notifyOneDayBefore = true,
        notifyThreeDaysBefore = true,
        isDemoSample = true,
      ),
    )
  }
}
