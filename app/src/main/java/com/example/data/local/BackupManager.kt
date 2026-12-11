package com.example.data.local

import com.example.domain.model.ReminderPriority
import com.example.domain.model.RepeatFrequency
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
  val customCategories: List<ReminderCategoryEntity>,
  val reminders: List<Pair<ReminderEntity, String?>>, // reminder + categoryName
)

object BackupManager {

  fun exportToJson(
    categories: List<ReminderCategoryEntity>,
    reminders: List<ReminderWithDetails>,
  ): String {
    val root = JSONObject()
    root.put("version", 1)
    root.put("exportedAt", System.currentTimeMillis())

    val catArray = JSONArray()
    categories.filter { !it.isBuiltIn }.forEach { cat ->
      catArray.put(
        JSONObject().apply {
          put("name", cat.name)
          put("iconKey", cat.iconKey)
          put("colorHex", cat.colorHex)
          put("isBirthday", cat.isBirthday)
          put("isAnniversary", cat.isAnniversary)
        }
      )
    }
    root.put("customCategories", catArray)

    val remArray = JSONArray()
    reminders.forEach { item ->
      val r = item.reminder
      remArray.put(
        JSONObject().apply {
          put("title", r.title)
          put("personName", r.personName ?: JSONObject.NULL)
          put("categoryName", item.category?.name ?: DefaultCategories.CUSTOM)
          put("eventYear", r.eventYear)
          put("eventMonth", r.eventMonth)
          put("eventDay", r.eventDay)
          put("hasKnownYear", r.hasKnownYear)
          put("eventHour", r.eventHour ?: JSONObject.NULL)
          put("eventMinute", r.eventMinute ?: JSONObject.NULL)
          put("description", r.description ?: JSONObject.NULL)
          put("repeatFrequency", r.repeatFrequency.name)
          put("priority", r.priority.name)
          put("notificationsEnabled", r.notificationsEnabled)
          put("notifyOnDay", r.notifyOnDay)
          put("notifyOneDayBefore", r.notifyOneDayBefore)
          put("notifyThreeDaysBefore", r.notifyThreeDaysBefore)
          put("notifySevenDaysBefore", r.notifySevenDaysBefore)
          put("customNotifyHour", r.customNotifyHour)
          put("customNotifyMinute", r.customNotifyMinute)
          put("isCompleted", r.isCompleted)
        }
      )
    }
    root.put("reminders", remArray)
    return root.toString(2)
  }

  fun parseBackupJson(jsonString: String): BackupPayload {
    val root = JSONObject(jsonString)
    val customCategories = mutableListOf<ReminderCategoryEntity>()
    val catArray = root.optJSONArray("customCategories")
    if (catArray != null) {
      for (i in 0 until catArray.length()) {
        val obj = catArray.getJSONObject(i)
        val name = obj.optString("name").trim()
        if (name.isNotEmpty()) {
          customCategories.add(
            ReminderCategoryEntity(
              name = name,
              iconKey = obj.optString("iconKey", "bookmark"),
              colorHex = obj.optLong("colorHex", 0xFF7C3AED),
              isBuiltIn = false,
              isBirthday = obj.optBoolean("isBirthday", false),
              isAnniversary = obj.optBoolean("isAnniversary", false),
              sortOrder = 100 + i,
            )
          )
        }
      }
    }

    val reminders = mutableListOf<Pair<ReminderEntity, String?>>()
    val remArray = root.optJSONArray("reminders") ?: throw IllegalArgumentException("Missing reminders array")
    for (i in 0 until remArray.length()) {
      val obj = remArray.getJSONObject(i)
      val title = obj.optString("title").trim()
      if (title.isEmpty()) continue
      val categoryName = obj.optString("categoryName", DefaultCategories.CUSTOM)
      val personName = if (obj.isNull("personName")) null else obj.optString("personName").takeIf { it.isNotBlank() }
      val description = if (obj.isNull("description")) null else obj.optString("description").takeIf { it.isNotBlank() }
      val eventHour = if (obj.isNull("eventHour")) null else obj.optInt("eventHour")
      val eventMinute = if (obj.isNull("eventMinute")) null else obj.optInt("eventMinute")

      val reminder = ReminderEntity(
        title = title,
        personName = personName,
        eventYear = obj.optInt("eventYear", 2026),
        eventMonth = obj.optInt("eventMonth", 1).coerceIn(1, 12),
        eventDay = obj.optInt("eventDay", 1).coerceIn(1, 31),
        hasKnownYear = obj.optBoolean("hasKnownYear", true),
        eventHour = eventHour,
        eventMinute = eventMinute,
        description = description,
        repeatFrequency = runCatching {
          RepeatFrequency.valueOf(obj.optString("repeatFrequency", "NONE"))
        }.getOrDefault(RepeatFrequency.NONE),
        priority = runCatching {
          ReminderPriority.valueOf(obj.optString("priority", "MEDIUM"))
        }.getOrDefault(ReminderPriority.MEDIUM),
        notificationsEnabled = obj.optBoolean("notificationsEnabled", true),
        notifyOnDay = obj.optBoolean("notifyOnDay", true),
        notifyOneDayBefore = obj.optBoolean("notifyOneDayBefore", true),
        notifyThreeDaysBefore = obj.optBoolean("notifyThreeDaysBefore", false),
        notifySevenDaysBefore = obj.optBoolean("notifySevenDaysBefore", false),
        customNotifyHour = obj.optInt("customNotifyHour", 9).coerceIn(0, 23),
        customNotifyMinute = obj.optInt("customNotifyMinute", 0).coerceIn(0, 59),
        isCompleted = obj.optBoolean("isCompleted", false),
      )
      reminders.add(reminder to categoryName)
    }

    return BackupPayload(customCategories = customCategories, reminders = reminders)
  }
}
