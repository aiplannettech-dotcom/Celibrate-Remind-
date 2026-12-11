package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.CelebrateRemindApp
import com.example.data.local.ReminderCategoryEntity
import com.example.data.local.ReminderEntity
import com.example.domain.date.ReminderDateCalculator
import com.example.domain.model.ReminderDisplayItem
import com.example.domain.model.ReminderPriority
import com.example.domain.model.RepeatFrequency
import com.example.domain.model.SimpleDate
import com.example.domain.model.SortOption
import com.example.domain.model.StatusFilter
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPreferencesState
import com.example.domain.model.WeekStartDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
  val isLoading: Boolean = true,
  val today: SimpleDate = ReminderDateCalculator.today(),
  val greeting: String = ReminderDateCalculator.greetingForHour(ReminderDateCalculator.currentHour()),
  val categories: List<ReminderCategoryEntity> = emptyList(),
  val allItems: List<ReminderDisplayItem> = emptyList(),
  val todayEvents: List<ReminderDisplayItem> = emptyList(),
  val upcomingCountdowns: List<ReminderDisplayItem> = emptyList(),
  val upcomingBirthdays: List<ReminderDisplayItem> = emptyList(),
  val upcomingAnniversaries: List<ReminderDisplayItem> = emptyList(),
  val thisMonthEvents: List<ReminderDisplayItem> = emptyList(),
  val recentlyAdded: List<ReminderDisplayItem> = emptyList(),
  val preferences: UserPreferencesState = UserPreferencesState(),
  val searchQuery: String = "",
  val selectedCategoryId: Long? = null,
  val statusFilter: StatusFilter = StatusFilter.UPCOMING,
  val sortOption: SortOption = SortOption.NEAREST_DATE,
  val filteredReminders: List<ReminderDisplayItem> = emptyList(),
  val calendarYear: Int = ReminderDateCalculator.today().year,
  val calendarMonth: Int = ReminderDateCalculator.today().month,
  val selectedCalendarDate: SimpleDate = ReminderDateCalculator.today(),
)

private data class FilterQuery(
  val searchQuery: String,
  val selectedCategoryId: Long?,
  val statusFilter: StatusFilter,
  val sortOption: SortOption,
  val calendarYear: Int,
  val calendarMonth: Int,
  val selectedCalendarDate: SimpleDate,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = (application as CelebrateRemindApp).repository

  private val searchQuery = MutableStateFlow("")
  private val selectedCategoryId = MutableStateFlow<Long?>(null)
  private val statusFilter = MutableStateFlow(StatusFilter.UPCOMING)
  private val sortOption = MutableStateFlow(SortOption.NEAREST_DATE)

  private val initialToday = ReminderDateCalculator.today()
  private val calendarYear = MutableStateFlow(initialToday.year)
  private val calendarMonth = MutableStateFlow(initialToday.month)
  private val selectedCalendarDate = MutableStateFlow(initialToday)

  private val filterFlow: Flow<FilterQuery> = combine(
    searchQuery,
    selectedCategoryId,
    statusFilter,
    sortOption,
    calendarYear,
    calendarMonth,
    selectedCalendarDate,
  ) { values ->
    FilterQuery(
      searchQuery = values[0] as String,
      selectedCategoryId = values[1] as Long?,
      statusFilter = values[2] as StatusFilter,
      sortOption = values[3] as SortOption,
      calendarYear = values[4] as Int,
      calendarMonth = values[5] as Int,
      selectedCalendarDate = values[6] as SimpleDate,
    )
  }

  val uiState: StateFlow<MainUiState> = combine(
    repository.remindersFlow,
    repository.categoriesFlow,
    repository.preferencesFlow,
    filterFlow,
  ) { reminders, categories, prefs, filter ->
    val today = ReminderDateCalculator.today()
    val greeting = ReminderDateCalculator.greetingForHour(ReminderDateCalculator.currentHour())
    val displayItems = reminders.map { ReminderDateCalculator.toDisplayItem(it, today) }

    val activeItems = displayItems.filter { !it.reminder.isCompleted }
    val upcomingSorted = activeItems
      .filter { it.daysRemaining >= 0 }
      .sortedBy { it.daysRemaining }

    val todayEvents = activeItems.filter { it.isToday }
      .sortedByDescending { it.reminder.priority.weight }

    val upcomingCountdowns = upcomingSorted.take(10)

    val upcomingBirthdays = upcomingSorted
      .filter { it.category?.isBirthday == true }
      .take(6)

    val upcomingAnniversaries = upcomingSorted
      .filter { it.category?.isAnniversary == true }
      .take(6)

    val thisMonthEvents = activeItems
      .filter { it.isThisMonth && it.daysRemaining >= 0 }
      .sortedBy { it.daysRemaining }

    val recentlyAdded = displayItems
      .sortedByDescending { it.reminder.createdAt }
      .take(5)

    val filtered = applyFilterAndSort(displayItems, filter)

    MainUiState(
      isLoading = false,
      today = today,
      greeting = greeting,
      categories = categories,
      allItems = displayItems,
      todayEvents = todayEvents,
      upcomingCountdowns = upcomingCountdowns,
      upcomingBirthdays = upcomingBirthdays,
      upcomingAnniversaries = upcomingAnniversaries,
      thisMonthEvents = thisMonthEvents,
      recentlyAdded = recentlyAdded,
      preferences = prefs,
      searchQuery = filter.searchQuery,
      selectedCategoryId = filter.selectedCategoryId,
      statusFilter = filter.statusFilter,
      sortOption = filter.sortOption,
      filteredReminders = filtered,
      calendarYear = filter.calendarYear,
      calendarMonth = filter.calendarMonth,
      selectedCalendarDate = filter.selectedCalendarDate,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = MainUiState(),
  )

  private fun applyFilterAndSort(
    items: List<ReminderDisplayItem>,
    filter: FilterQuery,
  ): List<ReminderDisplayItem> {
    val query = filter.searchQuery.trim().lowercase()
    val filtered = items.filter { item ->
      val matchesStatus = when (filter.statusFilter) {
        StatusFilter.UPCOMING -> !item.reminder.isCompleted
        StatusFilter.COMPLETED -> item.reminder.isCompleted
        StatusFilter.ALL -> true
      }
      val matchesCategory =
        filter.selectedCategoryId == null || item.reminder.categoryId == filter.selectedCategoryId
      val matchesQuery =
        query.isEmpty() ||
          item.reminder.title.lowercase().contains(query) ||
          (item.reminder.personName?.lowercase()?.contains(query) == true) ||
          (item.reminder.description?.lowercase()?.contains(query) == true) ||
          (item.category?.name?.lowercase()?.contains(query) == true)

      matchesStatus && matchesCategory && matchesQuery
    }

    return when (filter.sortOption) {
      SortOption.NEAREST_DATE -> filtered.sortedWith(
        compareBy<ReminderDisplayItem> { it.reminder.isCompleted }
          .thenBy { if (it.daysRemaining < 0) Int.MAX_VALUE + it.daysRemaining else it.daysRemaining }
      )
      SortOption.TITLE_ASC -> filtered.sortedBy { it.reminder.title.lowercase() }
      SortOption.PRIORITY_DESC -> filtered.sortedByDescending { it.reminder.priority.weight }
      SortOption.RECENTLY_ADDED -> filtered.sortedByDescending { it.reminder.createdAt }
    }
  }

  fun observeReminder(id: Long): Flow<ReminderDisplayItem?> {
    return repository.observeReminder(id).map { details ->
      details?.let { ReminderDateCalculator.toDisplayItem(it, ReminderDateCalculator.today()) }
    }
  }

  suspend fun getReminderOnce(id: Long): ReminderEntity? {
    return repository.getReminderOnce(id)?.reminder
  }

  fun setSearchQuery(value: String) {
    searchQuery.value = value
  }

  fun setSelectedCategoryFilter(categoryId: Long?) {
    selectedCategoryId.value = categoryId
  }

  fun setStatusFilter(status: StatusFilter) {
    statusFilter.value = status
  }

  fun setSortOption(sort: SortOption) {
    sortOption.value = sort
  }

  fun selectCalendarDate(date: SimpleDate) {
    selectedCalendarDate.value = date
  }

  fun goToPreviousMonth() {
    val m = calendarMonth.value
    if (m == 1) {
      calendarYear.value -= 1
      calendarMonth.value = 12
    } else {
      calendarMonth.value = m - 1
    }
  }

  fun goToNextMonth() {
    val m = calendarMonth.value
    if (m == 12) {
      calendarYear.value += 1
      calendarMonth.value = 1
    } else {
      calendarMonth.value = m + 1
    }
  }

  fun jumpToTodayOnCalendar() {
    val now = ReminderDateCalculator.today()
    calendarYear.value = now.year
    calendarMonth.value = now.month
    selectedCalendarDate.value = now
  }

  fun saveReminder(reminder: ReminderEntity, onSaved: (Long) -> Unit = {}) {
    viewModelScope.launch {
      val id = repository.saveReminder(reminder)
      onSaved(id)
    }
  }

  fun deleteReminder(reminderId: Long, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      repository.deleteReminder(reminderId)
      onDeleted()
    }
  }

  fun toggleNotifications(reminderId: Long, enabled: Boolean) {
    viewModelScope.launch {
      repository.toggleNotifications(reminderId, enabled)
    }
  }

  fun toggleCompleted(reminderId: Long, completed: Boolean) {
    viewModelScope.launch {
      repository.toggleCompleted(reminderId, completed)
    }
  }

  fun createCategory(
    name: String,
    iconKey: String,
    colorHex: Long,
    isBirthday: Boolean = false,
    isAnniversary: Boolean = false,
    onCreated: (Long) -> Unit = {},
  ) {
    viewModelScope.launch {
      val id = repository.createCategory(name, iconKey, colorHex, isBirthday, isAnniversary)
      onCreated(id)
    }
  }

  fun deleteCustomCategory(categoryId: Long) {
    viewModelScope.launch {
      if (selectedCategoryId.value == categoryId) {
        selectedCategoryId.value = null
      }
      repository.deleteCustomCategory(categoryId)
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch {
      repository.updatePreferences { it.copy(themeMode = mode) }
    }
  }

  fun setFirstDayOfWeek(day: WeekStartDay) {
    viewModelScope.launch {
      repository.updatePreferences { it.copy(firstDayOfWeek = day) }
    }
  }

  fun setNotificationSound(enabled: Boolean) {
    viewModelScope.launch {
      repository.updatePreferences { it.copy(soundEnabled = enabled) }
    }
  }

  fun setNotificationVibration(enabled: Boolean) {
    viewModelScope.launch {
      repository.updatePreferences { it.copy(vibrationEnabled = enabled) }
    }
  }

  fun updateDefaultReminderPreferences(
    hour: Int? = null,
    minute: Int? = null,
    onDay: Boolean? = null,
    oneDayBefore: Boolean? = null,
    threeDaysBefore: Boolean? = null,
    sevenDaysBefore: Boolean? = null,
  ) {
    viewModelScope.launch {
      repository.updatePreferences { prefs ->
        prefs.copy(
          defaultNotifyHour = hour ?: prefs.defaultNotifyHour,
          defaultNotifyMinute = minute ?: prefs.defaultNotifyMinute,
          defaultNotifyOnDay = onDay ?: prefs.defaultNotifyOnDay,
          defaultNotifyOneDayBefore = oneDayBefore ?: prefs.defaultNotifyOneDayBefore,
          defaultNotifyThreeDaysBefore = threeDaysBefore ?: prefs.defaultNotifyThreeDaysBefore,
          defaultNotifySevenDaysBefore = sevenDaysBefore ?: prefs.defaultNotifySevenDaysBefore,
        )
      }
    }
  }

  fun setDemoMode(enabled: Boolean) {
    viewModelScope.launch {
      repository.setDemoMode(enabled)
    }
  }

  fun clearAllReminders() {
    viewModelScope.launch {
      repository.clearAllReminders()
    }
  }

  suspend fun importPhoto(uri: Uri): String? {
    return repository.importPhotoFromUri(uri)
  }

  suspend fun exportBackupJson(): String {
    return repository.exportBackupJson()
  }

  suspend fun restoreBackupJson(json: String): Result<Int> {
    return runCatching { repository.restoreBackupJson(json) }
  }

  fun sendTestNotification(reminderId: Long = -1L) {
    viewModelScope.launch {
      repository.sendTestNotification(reminderId)
    }
  }
}
