package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.model.SimpleDate
import com.example.notifications.NotificationHelper
import com.example.ui.screens.AddEditReminderScreen
import com.example.ui.screens.AllRemindersScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReminderDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CelebrateRemindTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

object Routes {
  const val HOME = "home"
  const val CALENDAR = "calendar"
  const val REMINDERS = "reminders"
  const val SETTINGS = "settings"
  const val DETAIL = "detail/{reminderId}"
  const val ADD_EDIT = "add_edit?reminderId={reminderId}&year={year}&month={month}&day={day}"

  fun detail(reminderId: Long) = "detail/$reminderId"

  fun addEdit(
    reminderId: Long? = null,
    date: SimpleDate? = null,
  ): String {
    val rid = reminderId ?: -1L
    val y = date?.year ?: -1
    val m = date?.month ?: -1
    val d = date?.day ?: -1
    return "add_edit?reminderId=$rid&year=$y&month=$m&day=$d"
  }
}

private data class TopTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val topTabs = listOf(
  TopTab(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
  TopTab(Routes.CALENDAR, "Calendar", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
  TopTab(Routes.REMINDERS, "Reminders", Icons.Rounded.EventNote, Icons.Outlined.EventNote),
  TopTab(Routes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
)

class MainActivity : ComponentActivity() {

  private var pendingDeepLinkId by mutableStateOf<Long?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    pendingDeepLinkId = extractReminderId(intent)

    setContent {
      val viewModel: MainViewModel = viewModel()
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      CelebrateRemindTheme(themeMode = uiState.preferences.themeMode) {
        CelebrateRemindRoot(
          viewModel = viewModel,
          deepLinkReminderId = pendingDeepLinkId,
          onConsumedDeepLink = { pendingDeepLinkId = null },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    val id = extractReminderId(intent)
    if (id != null) {
      pendingDeepLinkId = id
    }
  }

  private fun extractReminderId(intent: Intent?): Long? {
    val id = intent?.getLongExtra(NotificationHelper.EXTRA_REMINDER_ID, -1L) ?: -1L
    return id.takeIf { it > 0L }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CelebrateRemindRoot(
  viewModel: MainViewModel,
  deepLinkReminderId: Long?,
  onConsumedDeepLink: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  var hasNotificationPermission by remember {
    mutableStateOf(NotificationHelper.hasNotificationPermission(context))
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasNotificationPermission = granted || NotificationHelper.hasNotificationPermission(context)
    scope.launch {
      snackbarHostState.showSnackbar(
        if (hasNotificationPermission) "Notifications enabled" else "Notifications permission denied",
      )
    }
  }

  fun requestNotificationPermission() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  LaunchedEffect(deepLinkReminderId) {
    if (deepLinkReminderId != null) {
      navController.navigate(Routes.detail(deepLinkReminderId))
      onConsumedDeepLink()
    }
  }

  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val isTopLevel = currentRoute in setOf(Routes.HOME, Routes.CALENDAR, Routes.REMINDERS, Routes.SETTINGS)

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (isTopLevel && useNavRail) {
        NavigationRail(
          header = {
            FloatingActionButton(
              onClick = { navController.navigate(Routes.addEdit()) },
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.padding(top = 8.dp),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "Add Reminder")
            }
          },
        ) {
          Spacer(Modifier.weight(0.2f))
          topTabs.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationRailItem(
              selected = selected,
              onClick = {
                navController.navigate(tab.route) {
                  popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              icon = {
                Icon(
                  imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                  contentDescription = tab.label,
                )
              },
              label = { Text(tab.label) },
              modifier = Modifier.testTag("nav_${tab.route}"),
            )
          }
          Spacer(Modifier.weight(1f))
        }
      }

      Scaffold(
        modifier = Modifier.weight(1f),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
          if (isTopLevel) {
            val topTitle = when (currentRoute) {
              Routes.HOME -> "Celebrate & Remind"
              Routes.CALENDAR -> "Calendar"
              Routes.REMINDERS -> "All Reminders"
              Routes.SETTINGS -> "Settings"
              else -> "Celebrate & Remind"
            }
            TopAppBar(
              title = {
                Text(
                  text = topTitle,
                  style = MaterialTheme.typography.headlineSmall,
                )
              },
            )
          }
        },
        bottomBar = {
          if (isTopLevel && !useNavRail) {
            NavigationBar(windowInsets = WindowInsets.navigationBars) {
              topTabs.forEach { tab ->
                val selected = currentRoute == tab.route
                NavigationBarItem(
                  selected = selected,
                  onClick = {
                    navController.navigate(tab.route) {
                      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                      launchSingleTop = true
                      restoreState = true
                    }
                  },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.label,
                    )
                  },
                  label = { Text(tab.label) },
                  modifier = Modifier.testTag("nav_${tab.route}"),
                )
              }
            }
          }
        },
        floatingActionButton = {
          if (isTopLevel && !useNavRail && currentRoute != Routes.SETTINGS) {
            ExtendedFloatingActionButton(
              onClick = {
                val initialDate = if (currentRoute == Routes.CALENDAR) uiState.selectedCalendarDate else null
                navController.navigate(Routes.addEdit(date = initialDate))
              },
              icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
              text = { Text("Add Reminder") },
              modifier = Modifier.testTag("fab_add_reminder"),
            )
          }
        },
      ) { innerPadding ->
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
          ) {
            composable(Routes.HOME) {
              HomeScreen(
                uiState = uiState,
                hasNotificationPermission = hasNotificationPermission,
                onRequestNotificationPermission = ::requestNotificationPermission,
                onQuickAddClick = { navController.navigate(Routes.addEdit()) },
                onReminderClick = { id -> navController.navigate(Routes.detail(id)) },
                onToggleNotifications = { id, enabled -> viewModel.toggleNotifications(id, enabled) },
                onToggleCompleted = { id, completed -> viewModel.toggleCompleted(id, completed) },
                onSeeAllReminders = {
                  navController.navigate(Routes.REMINDERS) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                onOpenCalendar = {
                  navController.navigate(Routes.CALENDAR) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                onEnableDemoMode = {
                  viewModel.setDemoMode(true)
                  scope.launch { snackbarHostState.showSnackbar("Demo reminders loaded") }
                },
              )
            }

            composable(Routes.CALENDAR) {
              CalendarScreen(
                uiState = uiState,
                onPreviousMonth = viewModel::goToPreviousMonth,
                onNextMonth = viewModel::goToNextMonth,
                onJumpToday = viewModel::jumpToTodayOnCalendar,
                onSelectDate = viewModel::selectCalendarDate,
                onAddForDate = { date -> navController.navigate(Routes.addEdit(date = date)) },
                onReminderClick = { id -> navController.navigate(Routes.detail(id)) },
                onToggleNotifications = { id, enabled -> viewModel.toggleNotifications(id, enabled) },
                onToggleCompleted = { id, completed -> viewModel.toggleCompleted(id, completed) },
              )
            }

            composable(Routes.REMINDERS) {
              AllRemindersScreen(
                uiState = uiState,
                onSearchChange = viewModel::setSearchQuery,
                onCategoryFilterChange = viewModel::setSelectedCategoryFilter,
                onStatusFilterChange = viewModel::setStatusFilter,
                onSortChange = viewModel::setSortOption,
                onReminderClick = { id -> navController.navigate(Routes.detail(id)) },
                onToggleNotifications = { id, enabled -> viewModel.toggleNotifications(id, enabled) },
                onToggleCompleted = { id, completed -> viewModel.toggleCompleted(id, completed) },
                onDeleteReminder = { id ->
                  viewModel.deleteReminder(id)
                  scope.launch { snackbarHostState.showSnackbar("Reminder deleted") }
                },
                onAddReminderClick = { navController.navigate(Routes.addEdit()) },
                onCreateCategory = { name, iconKey, colorHex, isBday, isAnniv ->
                  viewModel.createCategory(name, iconKey, colorHex, isBday, isAnniv)
                },
              )
            }

            composable(Routes.SETTINGS) {
              SettingsScreen(
                uiState = uiState,
                onThemeChange = viewModel::setThemeMode,
                onFirstDayOfWeekChange = viewModel::setFirstDayOfWeek,
                onSoundChange = viewModel::setNotificationSound,
                onVibrationChange = viewModel::setNotificationVibration,
                onUpdateDefaultPrefs = viewModel::updateDefaultReminderPreferences,
                onCreateCategory = { name, iconKey, colorHex, isBday, isAnniv ->
                  viewModel.createCategory(name, iconKey, colorHex, isBday, isAnniv)
                },
                onDeleteCustomCategory = viewModel::deleteCustomCategory,
                onToggleDemoMode = viewModel::setDemoMode,
                onClearAllReminders = viewModel::clearAllReminders,
                onExportBackup = viewModel::exportBackupJson,
                onRestoreBackup = viewModel::restoreBackupJson,
                onSendTestNotification = {
                  if (!hasNotificationPermission) {
                    requestNotificationPermission()
                  } else {
                    viewModel.sendTestNotification()
                    scope.launch { snackbarHostState.showSnackbar("Test notification sent") }
                  }
                },
                onRequestNotificationPermission = ::requestNotificationPermission,
                onShowMessage = { msg ->
                  scope.launch { snackbarHostState.showSnackbar(msg) }
                },
              )
            }

            composable(
              route = Routes.DETAIL,
              arguments = listOf(navArgument("reminderId") { type = NavType.LongType }),
            ) { entry ->
              val reminderId = entry.arguments?.getLong("reminderId") ?: -1L
              val detailItem by remember(reminderId) {
                viewModel.observeReminder(reminderId)
              }.collectAsStateWithLifecycle(initialValue = null)

              ReminderDetailScreen(
                item = detailItem,
                onBack = { navController.popBackStack() },
                onEdit = { id -> navController.navigate(Routes.addEdit(reminderId = id)) },
                onDelete = { id ->
                  viewModel.deleteReminder(id) {
                    navController.popBackStack()
                  }
                  scope.launch { snackbarHostState.showSnackbar("Reminder deleted") }
                },
                onToggleNotifications = { id, enabled -> viewModel.toggleNotifications(id, enabled) },
                onToggleCompleted = { id, completed -> viewModel.toggleCompleted(id, completed) },
                onSendTestNotification = { id ->
                  if (!hasNotificationPermission) {
                    requestNotificationPermission()
                  } else {
                    viewModel.sendTestNotification(id)
                    scope.launch { snackbarHostState.showSnackbar("Preview notification sent") }
                  }
                },
              )
            }

            composable(
              route = Routes.ADD_EDIT,
              arguments = listOf(
                navArgument("reminderId") {
                  type = NavType.LongType
                  defaultValue = -1L
                },
                navArgument("year") {
                  type = NavType.IntType
                  defaultValue = -1
                },
                navArgument("month") {
                  type = NavType.IntType
                  defaultValue = -1
                },
                navArgument("day") {
                  type = NavType.IntType
                  defaultValue = -1
                },
              ),
            ) { entry ->
              val rid = entry.arguments?.getLong("reminderId")?.takeIf { it > 0L }
              val y = entry.arguments?.getInt("year") ?: -1
              val m = entry.arguments?.getInt("month") ?: -1
              val d = entry.arguments?.getInt("day") ?: -1
              val initialDate = if (y > 0 && m in 1..12 && d in 1..31) SimpleDate(y, m, d) else null

              AddEditReminderScreen(
                editingReminderId = rid,
                initialDate = initialDate,
                categories = uiState.categories,
                preferences = uiState.preferences,
                loadReminder = { id -> viewModel.getReminderOnce(id) },
                onImportPhoto = { uri -> viewModel.importPhoto(uri) },
                onCreateCategory = { name, iconKey, colorHex, isBday, isAnniv, onCreated ->
                  viewModel.createCategory(name, iconKey, colorHex, isBday, isAnniv, onCreated)
                },
                onSave = { entity ->
                  viewModel.saveReminder(entity) {
                    navController.popBackStack()
                  }
                  scope.launch {
                    snackbarHostState.showSnackbar(
                      if (rid == null) "Reminder saved" else "Reminder updated",
                    )
                  }
                },
                onBack = { navController.popBackStack() },
              )
            }
          }
        }
      }
    }
  }
}
