package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ReminderCategoryEntity
import com.example.data.local.ReminderEntity
import com.example.domain.date.ReminderDateCalculator
import com.example.domain.model.ReminderPriority
import com.example.domain.model.RepeatFrequency
import com.example.domain.model.SimpleDate
import com.example.domain.model.UserPreferencesState
import com.example.ui.components.CategoryIconMapper
import com.example.ui.components.NewCategoryDialog
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditReminderScreen(
  editingReminderId: Long?,
  initialDate: SimpleDate?,
  categories: List<ReminderCategoryEntity>,
  preferences: UserPreferencesState,
  loadReminder: suspend (Long) -> ReminderEntity?,
  onImportPhoto: suspend (Uri) -> String?,
  onCreateCategory: (String, String, Long, Boolean, Boolean, (Long) -> Unit) -> Unit,
  onSave: (ReminderEntity) -> Unit,
  onBack: () -> Unit,
) {
  val scope = rememberCoroutineScope()
  val today = remember { ReminderDateCalculator.today() }
  val startDate = initialDate ?: today

  var loadedId by remember { mutableStateOf(editingReminderId ?: 0L) }
  var title by remember { mutableStateOf("") }
  var personName by remember { mutableStateOf("") }
  var selectedCategoryId by remember { mutableStateOf<Long?>(categories.firstOrNull()?.id) }
  var eventYear by remember { mutableIntStateOf(startDate.year) }
  var eventMonth by remember { mutableIntStateOf(startDate.month) }
  var eventDay by remember { mutableIntStateOf(startDate.day) }
  var hasKnownYear by remember { mutableStateOf(true) }
  var eventHour by remember { mutableStateOf<Int?>(null) }
  var eventMinute by remember { mutableStateOf<Int?>(null) }
  var description by remember { mutableStateOf("") }
  var photoPath by remember { mutableStateOf<String?>(null) }
  var repeatFrequency by remember { mutableStateOf(RepeatFrequency.NONE) }
  var priority by remember { mutableStateOf(ReminderPriority.MEDIUM) }
  var notificationsEnabled by remember { mutableStateOf(true) }
  var notifyOnDay by remember { mutableStateOf(preferences.defaultNotifyOnDay) }
  var notifyOneDayBefore by remember { mutableStateOf(preferences.defaultNotifyOneDayBefore) }
  var notifyThreeDaysBefore by remember { mutableStateOf(preferences.defaultNotifyThreeDaysBefore) }
  var notifySevenDaysBefore by remember { mutableStateOf(preferences.defaultNotifySevenDaysBefore) }
  var customNotifyHour by remember { mutableIntStateOf(preferences.defaultNotifyHour) }
  var customNotifyMinute by remember { mutableIntStateOf(preferences.defaultNotifyMinute) }
  var isCompleted by remember { mutableStateOf(false) }
  var createdAt by remember { mutableStateOf(System.currentTimeMillis()) }

  var titleError by remember { mutableStateOf<String?>(null) }
  var showDatePicker by remember { mutableStateOf(false) }
  var showEventTimePicker by remember { mutableStateOf(false) }
  var showNotifyTimePicker by remember { mutableStateOf(false) }
  var showNewCategoryDialog by remember { mutableStateOf(false) }
  var hasInitializedFromDb by remember { mutableStateOf(editingReminderId == null) }

  LaunchedEffect(categories) {
    if (selectedCategoryId == null && categories.isNotEmpty()) {
      selectedCategoryId = categories.first().id
      val first = categories.first()
      if ((first.isBirthday || first.isAnniversary) && editingReminderId == null) {
        repeatFrequency = RepeatFrequency.YEARLY
      }
    }
  }

  LaunchedEffect(editingReminderId) {
    if (editingReminderId != null && !hasInitializedFromDb) {
      val existing = loadReminder(editingReminderId)
      if (existing != null) {
        loadedId = existing.id
        title = existing.title
        personName = existing.personName.orEmpty()
        selectedCategoryId = existing.categoryId ?: categories.firstOrNull()?.id
        eventYear = existing.eventYear
        eventMonth = existing.eventMonth
        eventDay = existing.eventDay
        hasKnownYear = existing.hasKnownYear
        eventHour = existing.eventHour
        eventMinute = existing.eventMinute
        description = existing.description.orEmpty()
        photoPath = existing.photoPath
        repeatFrequency = existing.repeatFrequency
        priority = existing.priority
        notificationsEnabled = existing.notificationsEnabled
        notifyOnDay = existing.notifyOnDay
        notifyOneDayBefore = existing.notifyOneDayBefore
        notifyThreeDaysBefore = existing.notifyThreeDaysBefore
        notifySevenDaysBefore = existing.notifySevenDaysBefore
        customNotifyHour = existing.customNotifyHour
        customNotifyMinute = existing.customNotifyMinute
        isCompleted = existing.isCompleted
        createdAt = existing.createdAt
      }
      hasInitializedFromDb = true
    }
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val savedPath = onImportPhoto(uri)
        if (savedPath != null) {
          photoPath = savedPath
        }
      }
    }
  }

  val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
  val isCelebrationCategory = selectedCategory?.isBirthday == true || selectedCategory?.isAnniversary == true
  val currentEventDate = SimpleDate(eventYear, eventMonth, eventDay)

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(if (editingReminderId == null) "Add Reminder" else "Edit Reminder")
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("add_edit_back_button")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          TextButton(
            onClick = {
              if (title.trim().isEmpty()) {
                titleError = "Please enter a reminder title"
                return@TextButton
              }
              onSave(
                ReminderEntity(
                  id = loadedId,
                  title = title.trim(),
                  personName = personName.trim().takeIf { it.isNotEmpty() },
                  categoryId = selectedCategoryId,
                  eventYear = eventYear,
                  eventMonth = eventMonth,
                  eventDay = eventDay,
                  hasKnownYear = hasKnownYear,
                  eventHour = eventHour,
                  eventMinute = eventMinute,
                  description = description.trim().takeIf { it.isNotEmpty() },
                  photoPath = photoPath,
                  repeatFrequency = repeatFrequency,
                  priority = priority,
                  notificationsEnabled = notificationsEnabled,
                  notifyOnDay = notifyOnDay,
                  notifyOneDayBefore = notifyOneDayBefore,
                  notifyThreeDaysBefore = notifyThreeDaysBefore,
                  notifySevenDaysBefore = notifySevenDaysBefore,
                  customNotifyHour = customNotifyHour,
                  customNotifyMinute = customNotifyMinute,
                  isCompleted = isCompleted,
                  createdAt = createdAt,
                )
              )
            },
            modifier = Modifier.testTag("top_save_reminder_button"),
          ) {
            Text("Save")
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Profile Photo Picker
        item {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(64.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer)
                  .clickable {
                    photoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  },
                contentAlignment = Alignment.Center,
              ) {
                if (!photoPath.isNullOrBlank() && File(photoPath!!).exists()) {
                  AsyncImage(
                    model = File(photoPath!!),
                    contentDescription = "Selected profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  Icon(
                    imageVector = Icons.Rounded.AddAPhoto,
                    contentDescription = "Add profile photo",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text("Profile Photo (Optional)", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "Add a photo for birthdays, anniversaries, or special people.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (photoPath != null) {
                IconButton(onClick = { photoPath = null }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove photo")
                }
              } else {
                TextButton(
                  onClick = {
                    photoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  },
                ) {
                  Text("Choose")
                }
              }
            }
          }
        }

        // Title & Person Name
        item {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
              value = title,
              onValueChange = {
                title = it
                titleError = null
              },
              label = { Text("Reminder Title *") },
              placeholder = { Text("e.g., Sarah's Birthday, Rent Payment") },
              isError = titleError != null,
              supportingText = titleError?.let { { Text(it) } },
              singleLine = true,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("reminder_title_input"),
            )

            OutlinedTextField(
              value = personName,
              onValueChange = { personName = it },
              label = { Text("Person's Name (Optional)") },
              placeholder = { Text("e.g., Sarah Jenkins") },
              singleLine = true,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("reminder_person_input"),
            )
          }
        }

        // Category Selection
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Category", style = MaterialTheme.typography.titleMedium)
              TextButton(onClick = { showNewCategoryDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Category")
              }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(categories, key = { it.id }) { cat ->
                val selected = cat.id == selectedCategoryId
                FilterChip(
                  selected = selected,
                  onClick = {
                    selectedCategoryId = cat.id
                    if (editingReminderId == null && (cat.isBirthday || cat.isAnniversary)) {
                      repeatFrequency = RepeatFrequency.YEARLY
                    }
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = CategoryIconMapper.iconForKey(cat.iconKey),
                      contentDescription = null,
                      tint = CategoryIconMapper.colorForHex(cat.colorHex),
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  label = { Text(cat.name) },
                )
              }
            }
          }
        }

        // Event Date & Optional Time
        item {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text("Date & Time", style = MaterialTheme.typography.titleMedium)

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                OutlinedButton(
                  onClick = { showDatePicker = true },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .weight(1.3f)
                    .testTag("pick_event_date_button"),
                ) {
                  Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = ReminderDateCalculator.formatShortDate(currentEventDate, includeYear = hasKnownYear),
                  )
                }

                OutlinedButton(
                  onClick = { showEventTimePicker = true },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("pick_event_time_button"),
                ) {
                  Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = if (eventHour != null && eventMinute != null) {
                      ReminderDateCalculator.formatTime(eventHour!!, eventMinute!!)
                    } else {
                      "Add Time"
                    },
                  )
                }
                if (eventHour != null) {
                  IconButton(onClick = {
                    eventHour = null
                    eventMinute = null
                  }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear event time")
                  }
                }
              }

              if (isCelebrationCategory) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = if (selectedCategory?.isBirthday == true) "Birth year is known" else "Original year is known",
                      style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                      text = "Used to calculate turning age or years completed",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Switch(
                    checked = hasKnownYear,
                    onCheckedChange = { hasKnownYear = it },
                  )
                }
              }
            }
          }
        }

        // Repeat & Priority
        item {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text("Repeat Frequency", style = MaterialTheme.typography.titleMedium)
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                RepeatFrequency.entries.forEach { freq ->
                  FilterChip(
                    selected = repeatFrequency == freq,
                    onClick = { repeatFrequency = freq },
                    label = { Text(freq.label) },
                  )
                }
              }

              Text("Priority", style = MaterialTheme.typography.titleMedium)
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ReminderPriority.entries.forEachIndexed { index, prio ->
                  SegmentedButton(
                    selected = priority == prio,
                    onClick = { priority = prio },
                    shape = SegmentedButtonDefaults.itemShape(
                      index = index,
                      count = ReminderPriority.entries.size,
                    ),
                  ) {
                    Text(prio.label)
                  }
                }
              }
            }
          }
        }

        // Description
        item {
          OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description / Notes (Optional)") },
            placeholder = { Text("Gift ideas, venue details, account number, or instructions...") },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("reminder_description_input"),
          )
        }

        // Notification Settings
        item {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Column {
                    Text("Reminder Notifications", style = MaterialTheme.typography.titleMedium)
                    Text(
                      text = "Schedule alerts before and on the event day",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Switch(
                  checked = notificationsEnabled,
                  onCheckedChange = { notificationsEnabled = it },
                )
              }

              if (notificationsEnabled) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  FilterChip(
                    selected = notifyOnDay,
                    onClick = { notifyOnDay = !notifyOnDay },
                    label = { Text("On event day") },
                  )
                  FilterChip(
                    selected = notifyOneDayBefore,
                    onClick = { notifyOneDayBefore = !notifyOneDayBefore },
                    label = { Text("1 day before") },
                  )
                  FilterChip(
                    selected = notifyThreeDaysBefore,
                    onClick = { notifyThreeDaysBefore = !notifyThreeDaysBefore },
                    label = { Text("3 days before") },
                  )
                  FilterChip(
                    selected = notifySevenDaysBefore,
                    onClick = { notifySevenDaysBefore = !notifySevenDaysBefore },
                    label = { Text("7 days before") },
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text("Alert Time", style = MaterialTheme.typography.bodyMedium)
                  OutlinedButton(onClick = { showNotifyTimePicker = true }) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(ReminderDateCalculator.formatTime(customNotifyHour, customNotifyMinute))
                  }
                }
              }
            }
          }
        }

        // Save Button
        item {
          Button(
            onClick = {
              if (title.trim().isEmpty()) {
                titleError = "Please enter a reminder title"
                return@Button
              }
              onSave(
                ReminderEntity(
                  id = loadedId,
                  title = title.trim(),
                  personName = personName.trim().takeIf { it.isNotEmpty() },
                  categoryId = selectedCategoryId,
                  eventYear = eventYear,
                  eventMonth = eventMonth,
                  eventDay = eventDay,
                  hasKnownYear = hasKnownYear,
                  eventHour = eventHour,
                  eventMinute = eventMinute,
                  description = description.trim().takeIf { it.isNotEmpty() },
                  photoPath = photoPath,
                  repeatFrequency = repeatFrequency,
                  priority = priority,
                  notificationsEnabled = notificationsEnabled,
                  notifyOnDay = notifyOnDay,
                  notifyOneDayBefore = notifyOneDayBefore,
                  notifyThreeDaysBefore = notifyThreeDaysBefore,
                  notifySevenDaysBefore = notifySevenDaysBefore,
                  customNotifyHour = customNotifyHour,
                  customNotifyMinute = customNotifyMinute,
                  isCompleted = isCompleted,
                  createdAt = createdAt,
                )
              )
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("save_reminder_button"),
          ) {
            Text(if (editingReminderId == null) "Save Reminder" else "Update Reminder")
          }
          Spacer(Modifier.height(24.dp))
        }
      }
    }
  }

  if (showDatePicker) {
    val initialUtcMillis = remember(eventYear, eventMonth, eventDay) {
      val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(eventYear, eventMonth - 1, eventDay, 12, 0, 0)
      }
      cal.timeInMillis
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = millis
              }
              eventYear = cal.get(Calendar.YEAR)
              eventMonth = cal.get(Calendar.MONTH) + 1
              eventDay = cal.get(Calendar.DAY_OF_MONTH)
            }
            showDatePicker = false
          },
        ) {
          Text("OK")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text("Cancel")
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (showEventTimePicker) {
    val timeState = rememberTimePickerState(
      initialHour = eventHour ?: 12,
      initialMinute = eventMinute ?: 0,
    )
    AlertDialog(
      onDismissRequest = { showEventTimePicker = false },
      title = { Text("Select Event Time") },
      text = { TimePicker(state = timeState) },
      confirmButton = {
        TextButton(
          onClick = {
            eventHour = timeState.hour
            eventMinute = timeState.minute
            showEventTimePicker = false
          },
        ) {
          Text("Set Time")
        }
      },
      dismissButton = {
        TextButton(onClick = { showEventTimePicker = false }) {
          Text("Cancel")
        }
      },
    )
  }

  if (showNotifyTimePicker) {
    val timeState = rememberTimePickerState(
      initialHour = customNotifyHour,
      initialMinute = customNotifyMinute,
    )
    AlertDialog(
      onDismissRequest = { showNotifyTimePicker = false },
      title = { Text("Notification Alert Time") },
      text = { TimePicker(state = timeState) },
      confirmButton = {
        TextButton(
          onClick = {
            customNotifyHour = timeState.hour
            customNotifyMinute = timeState.minute
            showNotifyTimePicker = false
          },
        ) {
          Text("Set Time")
        }
      },
      dismissButton = {
        TextButton(onClick = { showNotifyTimePicker = false }) {
          Text("Cancel")
        }
      },
    )
  }

  if (showNewCategoryDialog) {
    NewCategoryDialog(
      onDismiss = { showNewCategoryDialog = false },
      onCreate = { name, iconKey, colorHex, isBirthday, isAnniversary ->
        onCreateCategory(name, iconKey, colorHex, isBirthday, isAnniversary) { newId ->
          selectedCategoryId = newId
          if (isBirthday || isAnniversary) {
            repeatFrequency = RepeatFrequency.YEARLY
          }
        }
        showNewCategoryDialog = false
      },
    )
  }
}
