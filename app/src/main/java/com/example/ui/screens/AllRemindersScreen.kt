package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.ReminderDisplayItem
import com.example.domain.model.SortOption
import com.example.domain.model.StatusFilter
import com.example.ui.components.CategoryIconMapper
import com.example.ui.components.EmptyRemindersState
import com.example.ui.components.NewCategoryDialog
import com.example.ui.components.ReminderListCard
import com.example.ui.viewmodel.MainUiState

@Composable
fun AllRemindersScreen(
  uiState: MainUiState,
  onSearchChange: (String) -> Unit,
  onCategoryFilterChange: (Long?) -> Unit,
  onStatusFilterChange: (StatusFilter) -> Unit,
  onSortChange: (SortOption) -> Unit,
  onReminderClick: (Long) -> Unit,
  onToggleNotifications: (Long, Boolean) -> Unit,
  onToggleCompleted: (Long, Boolean) -> Unit,
  onDeleteReminder: (Long) -> Unit,
  onAddReminderClick: () -> Unit,
  onCreateCategory: (String, String, Long, Boolean, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  var sortMenuExpanded by remember { mutableStateOf(false) }
  var pendingDeleteItem by remember { mutableStateOf<ReminderDisplayItem?>(null) }
  var showNewCategoryDialog by remember { mutableStateOf(false) }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 760.dp),
    ) {
      // Search & Sort Row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = uiState.searchQuery,
          onValueChange = onSearchChange,
          placeholder = { Text("Search title, person, notes...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          trailingIcon = {
            if (uiState.searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchChange("") }) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("search_reminders_input"),
        )

        Box {
          IconButton(
            onClick = { sortMenuExpanded = true },
            modifier = Modifier
              .size(48.dp)
              .testTag("sort_reminders_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort reminders")
          }
          DropdownMenu(
            expanded = sortMenuExpanded,
            onDismissRequest = { sortMenuExpanded = false },
          ) {
            SortOption.entries.forEach { option ->
              DropdownMenuItem(
                text = {
                  Text(
                    text = option.label,
                    color = if (uiState.sortOption == option) {
                      MaterialTheme.colorScheme.primary
                    } else {
                      MaterialTheme.colorScheme.onSurface
                    },
                  )
                },
                onClick = {
                  onSortChange(option)
                  sortMenuExpanded = false
                },
              )
            }
          }
        }
      }

      // Upcoming / Completed / All segmented filter
      SingleChoiceSegmentedButtonRow(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
      ) {
        StatusFilter.entries.forEachIndexed { index, status ->
          SegmentedButton(
            selected = uiState.statusFilter == status,
            onClick = { onStatusFilterChange(status) },
            shape = SegmentedButtonDefaults.itemShape(
              index = index,
              count = StatusFilter.entries.size,
            ),
            modifier = Modifier.testTag("status_filter_${status.name.lowercase()}"),
          ) {
            Text(status.label)
          }
        }
      }

      // Category Filter Chips
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          FilterChip(
            selected = uiState.selectedCategoryId == null,
            onClick = { onCategoryFilterChange(null) },
            label = { Text("All (${uiState.allItems.size})") },
          )
        }
        items(uiState.categories, key = { it.id }) { category ->
          val selected = uiState.selectedCategoryId == category.id
          FilterChip(
            selected = selected,
            onClick = {
              onCategoryFilterChange(if (selected) null else category.id)
            },
            leadingIcon = {
              Icon(
                imageVector = CategoryIconMapper.iconForKey(category.iconKey),
                contentDescription = null,
                tint = CategoryIconMapper.colorForHex(category.colorHex),
                modifier = Modifier.size(16.dp),
              )
            },
            label = { Text(category.name) },
          )
        }
        item {
          FilterChip(
            selected = false,
            onClick = { showNewCategoryDialog = true },
            leadingIcon = {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            label = { Text("New Category") },
          )
        }
      }

      // Reminder List
      if (uiState.filteredReminders.isEmpty()) {
        Box(modifier = Modifier.padding(16.dp)) {
          EmptyRemindersState(
            title = if (uiState.searchQuery.isNotBlank() || uiState.selectedCategoryId != null) {
              "No matching reminders"
            } else {
              "Nothing here yet"
            },
            subtitle = if (uiState.searchQuery.isNotBlank() || uiState.selectedCategoryId != null) {
              "Try clearing your search or choosing a different category filter."
            } else {
              "Tap Add Reminder to save your first birthday, anniversary, or task."
            },
            onAddClick = onAddReminderClick,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(uiState.filteredReminders, key = { it.reminder.id }) { item ->
            ReminderListCard(
              item = item,
              onClick = { onReminderClick(item.reminder.id) },
              onToggleNotifications = { onToggleNotifications(item.reminder.id, it) },
              onToggleCompleted = { onToggleCompleted(item.reminder.id, it) },
              onDelete = { pendingDeleteItem = item },
            )
          }
        }
      }
    }
  }

  pendingDeleteItem?.let { item ->
    AlertDialog(
      onDismissRequest = { pendingDeleteItem = null },
      title = { Text("Delete Reminder") },
      text = { Text("Delete \"${item.reminder.title}\"? Any scheduled alerts for it will also be canceled.") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteReminder(item.reminder.id)
            pendingDeleteItem = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteItem = null }) {
          Text("Cancel")
        }
      },
    )
  }

  if (showNewCategoryDialog) {
    NewCategoryDialog(
      onDismiss = { showNewCategoryDialog = false },
      onCreate = { name, iconKey, colorHex, isBirthday, isAnniversary ->
        onCreateCategory(name, iconKey, colorHex, isBirthday, isAnniversary)
        showNewCategoryDialog = false
      },
    )
  }
}
