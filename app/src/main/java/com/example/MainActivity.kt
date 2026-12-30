package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.ai.AiAutoAction
import com.example.ai.AiAutoActionType
import com.example.ai.AiFriendViewModel
import com.example.ai.configureAppCheck
import com.example.cloud.CloudAnalyticsViewModel
import com.example.cloud.attemptAutoSignIn
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.ui.components.AiLiveReactionDialog
import com.example.ui.components.DailyAssistantSheet
import com.example.ui.components.DeveloperCongratsDialog
import com.example.ui.components.OnboardingScreen
import com.example.ui.screens.AiFriendScreen
import com.example.ui.screens.Challenge365Screen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeveloperAndSupportScreen
import com.example.ui.screens.FinanceHubScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LoginRequiredDialog
import com.example.ui.screens.MandatoryLoginGateScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartPlannerScreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MySavingsTheme
import com.example.ui.viewmodel.FinanceViewModel
import com.example.ui.viewmodel.MainViewModel

enum class AppTab {
  DASHBOARD,
  FINANCE,
  CHALLENGE_365,
  HISTORY,
  PLANNER,
  SETTINGS,
  AI_FRIEND,
  DEVELOPER,
}

class MainActivity : ComponentActivity() {
  private val viewModel: MainViewModel by viewModels { MainViewModel.Factory(application) }
  private val financeViewModel: FinanceViewModel by viewModels { FinanceViewModel.Factory(application) }
  private val aiViewModel: AiFriendViewModel by viewModels { AiFriendViewModel.Factory(application) }
  private val cloudViewModel: CloudAnalyticsViewModel by viewModels { CloudAnalyticsViewModel.Factory(application) }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // CRITICAL: Configure Firebase App Check with launch intent before setContent/ViewModels/Firebase calls
    configureAppCheck(this, intent)

    enableEdgeToEdge()
    val openAssistantFromNotif = intent?.getBooleanExtra("open_daily_assistant", false) == true
    val openReportFromNotif = intent?.getBooleanExtra("open_daily_report", false) == true
    val openAiFromNotif = intent?.getBooleanExtra("open_ai_companion", false) == true

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val financeState by financeViewModel.uiState.collectAsStateWithLifecycle()
      val monthlyAiAnalysis by financeViewModel.monthlyAiAnalysis.collectAsStateWithLifecycle()
      val isMonthlyAiLoading by financeViewModel.isMonthlyAiLoading.collectAsStateWithLifecycle()
      val dailyAiInsight by financeViewModel.dailyAiInsight.collectAsStateWithLifecycle()
      val isDailyAiLoading by financeViewModel.isDailyAiLoading.collectAsStateWithLifecycle()

      val aiState by aiViewModel.dataState.collectAsStateWithLifecycle()
      val chatUiState by aiViewModel.chatUiState.collectAsStateWithLifecycle()
      val liveGreetingText by aiViewModel.liveGreetingText.collectAsStateWithLifecycle()
      val isGreetingStreaming by aiViewModel.isGreetingStreaming.collectAsStateWithLifecycle()
      val liveReaction by aiViewModel.liveReaction.collectAsStateWithLifecycle()
      val cloudProfile by cloudViewModel.profileState.collectAsStateWithLifecycle()
      val allCloudUsersState by cloudViewModel.allUsersState.collectAsStateWithLifecycle()
      val liveCongratsEvent by cloudViewModel.liveCongratsEvent.collectAsStateWithLifecycle()
      val customNotifyEvent by cloudViewModel.customNotifyEvent.collectAsStateWithLifecycle()
      val availableUpdate by cloudViewModel.availableUpdate.collectAsStateWithLifecycle()
      val credentialManager = remember { CredentialManager.create(this@MainActivity) }
      val strings = AppStrings.get(uiState.settings.language)
      val snackbarHostState = remember { SnackbarHostState() }

      var currentTab by rememberSaveable {
        mutableStateOf(
          when {
            openReportFromNotif -> AppTab.FINANCE
            openAiFromNotif -> AppTab.AI_FRIEND
            else -> AppTab.DASHBOARD
          }
        )
      }
      var showDailyAssistant by rememberSaveable { mutableStateOf(openAssistantFromNotif) }
      var showWithdrawalAdvisor by rememberSaveable { mutableStateOf(false) }
      var forceOnboarding by rememberSaveable { mutableStateOf(false) }
      var openIncomeOnFinance by remember { mutableStateOf(false) }
      var openExpenseOnFinance by remember { mutableStateOf(false) }
      var requestedNotifOnce by rememberSaveable { mutableStateOf(false) }
      var isGuestExploreMode by rememberSaveable { mutableStateOf(false) }
      var showLoginPromptDialog by remember { mutableStateOf(false) }

      val isSignedIn = cloudProfile.currentUser != null
      LaunchedEffect(isSignedIn) {
        if (isSignedIn) {
          isGuestExploreMode = false
          showLoginPromptDialog = false
        }
      }

      fun requireGmailForAction(action: () -> Unit) {
        if (cloudProfile.currentUser == null) {
          showLoginPromptDialog = true
        } else {
          action()
        }
      }

      val autoNotifPermissionLauncher =
        androidx.activity.compose.rememberLauncherForActivityResult(
          androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
        ) { _ ->
          com.example.notifications.NotificationHelper.ensureAllAutoNotificationsScheduled(
            this@MainActivity
          )
        }

      val executeAutoAction: suspend (AiAutoAction) -> String? = { action ->
        when (action.type) {
          AiAutoActionType.SAVE_MONEY -> {
            val avail =
              if (action.availableAmount > 0) action.availableAmount
              else uiState.todayAvailable.coerceAtLeast(action.saveAmount)
            viewModel.saveToday(
              availableToday = avail,
              saveAmount = action.saveAmount,
              note = action.note.ifBlank { "AI অটো-সেভ" },
              challengeDayNumber = null,
            )
            cloudViewModel.triggerInstantDeveloperCongratsIfRegularUser(
              savedAmount = action.saveAmount,
              newTotalSaved = uiState.totalSavedActive + action.saveAmount,
              targetAmount = uiState.activeChallenge?.targetAmount ?: 0,
            )
            "✅ অটো-সেভ সম্পন্ন: ৳${action.saveAmount}"
          }
          AiAutoActionType.SAVE_365_BOX -> {
            val boxNum = action.boxDayNumber
            when {
              boxNum == null || boxNum !in 1..365 -> null
              uiState.active365CompletedNumbers.containsKey(boxNum) ->
                "বক্স #$boxNum ইতিমধ্যেই সম্পন্ন করা আছে স্যার!"
              else -> {
                viewModel.complete365Number(boxNum)
                cloudViewModel.triggerInstantDeveloperCongratsIfRegularUser(
                  savedAmount = boxNum,
                  newTotalSaved = uiState.totalSavedActive + boxNum,
                  targetAmount = uiState.activeChallenge?.targetAmount ?: 0,
                  boxDayNumber = boxNum,
                )
                "✅ ৩৬৫ চ্যালেঞ্জ বক্স #$boxNum (৳$boxNum) সম্পন্ন হয়েছে"
              }
            }
          }
          AiAutoActionType.UPDATE_AVAILABLE -> {
            viewModel.setTodayAvailableAmount(action.availableAmount)
            "হাতে থাকা টাকা ৳${action.availableAmount} আপডেট হয়েছে"
          }
          AiAutoActionType.SKIP_TODAY -> null
          AiAutoActionType.NONE -> null
        }
      }

      LaunchedEffect(Unit) {
        com.example.notifications.NotificationHelper.createNotificationChannel(this@MainActivity)
        com.example.notifications.NotificationHelper.ensureAllAutoNotificationsScheduled(
          this@MainActivity
        )
        if (!requestedNotifOnce) {
          requestedNotifOnce = true
          if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            !com.example.notifications.NotificationHelper.hasNotificationPermission(this@MainActivity)
          ) {
            autoNotifPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
          }
        }
      }

      LaunchedEffect(Unit) {
        attemptAutoSignIn(
          context = this@MainActivity,
          credentialManager = credentialManager,
          onAuthSuccess = { cloudViewModel.refreshAuthState() },
          onUnauthenticated = {},
          scope = lifecycleScope,
        )
      }

      LaunchedEffect(
        uiState.isLoaded,
        uiState.totalSavedActive,
        uiState.totalWithdrawnActive,
        uiState.activeChallenge?.methodId,
        cloudProfile.currentUser?.uid,
      ) {
        if (uiState.isLoaded && cloudProfile.currentUser != null) {
          cloudViewModel.syncNow(uiState)
        }
      }

      LaunchedEffect(
        uiState.isLoaded,
        financeState.isLoaded,
        uiState.settings.onboardingCompleted,
        cloudProfile.currentUser?.uid,
      ) {
        if (
          uiState.isLoaded &&
            financeState.isLoaded &&
            uiState.settings.onboardingCompleted &&
            cloudProfile.currentUser != null
        ) {
          aiViewModel.triggerAutoAppOpenGreeting(
            mainUiState = uiState,
            financeUiState = financeState,
            isDeveloperAccount = cloudProfile.isVerifiedDeveloper,
            activeUserName = cloudProfile.effectiveDisplayName,
          )
        }
      }

      LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { message -> snackbarHostState.showSnackbar(message) }
      }

      LaunchedEffect(Unit) {
        financeViewModel.events.collect { message -> snackbarHostState.showSnackbar(message) }
      }

      LaunchedEffect(Unit) {
        aiViewModel.events.collect { message -> snackbarHostState.showSnackbar(message) }
      }

      LaunchedEffect(Unit) {
        cloudViewModel.events.collect { message -> snackbarHostState.showSnackbar(message) }
      }

      MySavingsTheme(darkTheme = uiState.settings.isDarkTheme) {
        if (!uiState.isLoaded) {
          Box(modifier = Modifier.fillMaxSize())
        } else if (cloudProfile.currentUser == null && !isGuestExploreMode) {
          Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
          ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
              MandatoryLoginGateScreen(
                language = uiState.settings.language,
                onToggleLanguage = { viewModel.toggleLanguage() },
                onAuthSuccess = {
                  cloudViewModel.refreshAuthState()
                  isGuestExploreMode = false
                  android.widget.Toast.makeText(
                    this@MainActivity,
                    "স্বাগতম! আপনার Gmail সফলভাবে যুক্ত হয়েছে ✅",
                    android.widget.Toast.LENGTH_SHORT,
                  ).show()
                },
                onExploreApp = {
                  isGuestExploreMode = true
                  currentTab = AppTab.DASHBOARD
                },
              )
            }
          }
        } else if (
          cloudProfile.currentUser != null &&
            !cloudProfile.isVerifiedDeveloper &&
            cloudProfile.effectivePhotoBase64.isBlank()
        ) {
          Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
          ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
              com.example.ui.screens.MandatoryPhotoGateScreen(
                language = uiState.settings.language,
                profileState = cloudProfile,
                onPickPhoto = { uri -> cloudViewModel.uploadAvatar(uri) },
              )
            }
          }
        } else if (cloudProfile.currentUser != null && (!uiState.settings.onboardingCompleted || forceOnboarding)) {
          Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
          ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
              OnboardingScreen(
                language = uiState.settings.language,
                onToggleLanguage = { viewModel.toggleLanguage() },
                onComplete = { title, target, days, hour, minute, method ->
                  viewModel.completeOnboarding(title, target, days, hour, minute, method)
                  forceOnboarding = false
                },
              )
            }
          }
        } else {
          if (currentTab == AppTab.DEVELOPER) {
            BackHandler { currentTab = AppTab.SETTINGS }
          } else if (currentTab != AppTab.DASHBOARD) {
            BackHandler { currentTab = AppTab.DASHBOARD }
          }

          BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompactWidth = maxWidth < 600.dp

            Scaffold(
              modifier = Modifier.fillMaxSize(),
              snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
              contentWindowInsets = WindowInsets.safeDrawing,
              floatingActionButton = {
                if (currentTab == AppTab.DASHBOARD || currentTab == AppTab.CHALLENGE_365) {
                  Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    SmallFloatingActionButton(
                      onClick = { currentTab = AppTab.AI_FRIEND },
                      containerColor = GoldAccent,
                      contentColor = Color(0xFF1F1300),
                      modifier = Modifier.testTag("fab_ai_friend"),
                    ) {
                      Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = "আমার সঞ্চয় বন্ধু",
                      )
                    }
                    FloatingActionButton(
                      onClick = { requireGmailForAction { showDailyAssistant = true } },
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                      modifier = Modifier.testTag("fab_daily_assistant"),
                    ) {
                      Icon(Icons.Filled.Add, contentDescription = strings.dailyAssistantBtn)
                    }
                  }
                }
              },
              bottomBar = {
                if (isCompactWidth) {
                  AppBottomNavigation(
                    currentTab = currentTab,
                    strings = strings,
                    language = uiState.settings.language,
                    onSelectTab = { currentTab = it },
                  )
                }
              },
            ) { innerPadding ->
              Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (!isCompactWidth) {
                  AppNavigationRail(
                    currentTab = currentTab,
                    strings = strings,
                    language = uiState.settings.language,
                    onSelectTab = { currentTab = it },
                  )
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                  if (cloudProfile.currentUser == null) {
                    androidx.compose.material3.Surface(
                      onClick = { showLoginPromptDialog = true },
                      color = GoldAccent.copy(alpha = 0.2f),
                      border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).testTag("explore_mode_banner"),
                      shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Text(
                          text =
                            if (uiState.settings.language == AppLanguage.BN)
                              "👁️ ঘুরে দেখছেন — ব্যবহার করতে Gmail লগইন করুন"
                            else "👁️ Preview Mode — Sign in with Gmail to use",
                          style = MaterialTheme.typography.labelSmall,
                          color = GoldAccent,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.weight(1f),
                        )
                        androidx.compose.material3.TextButton(
                          onClick = { showLoginPromptDialog = true },
                        ) {
                          Text(
                            text = if (uiState.settings.language == AppLanguage.BN) "লগইন" else "Login",
                            color = MaterialTheme.colorScheme.primary,
                          )
                        }
                      }
                    }
                  }
                  Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                  when (currentTab) {
                    AppTab.DASHBOARD ->
                      DashboardScreen(
                        uiState = uiState,
                        strings = strings,
                        onOpenDailyAssistant = { requireGmailForAction { showDailyAssistant = true } },
                        onDismissReminder = { viewModel.dismissInAppReminder() },
                        onToggleLanguage = { viewModel.toggleLanguage() },
                        onToggleTheme = { viewModel.toggleTheme() },
                        onSwitchChallenge = { id -> requireGmailForAction { viewModel.switchChallenge(id) } },
                        onNavigateToHistory = { currentTab = AppTab.HISTORY },
                        onNavigateTo365 = { currentTab = AppTab.CHALLENGE_365 },
                        onOpenAiFriend = { currentTab = AppTab.AI_FRIEND },
                        liveGreetingText = liveGreetingText,
                        isGreetingStreaming = isGreetingStreaming,
                        availableBalanceNow = financeState.availableBalanceNow,
                        todayIncome = financeState.todayIncome,
                        todayExpense = financeState.todayExpense,
                        budgetAlertCount = financeState.budgetAlerts.size,
                        onOpenFinanceTab = { currentTab = AppTab.FINANCE },
                        onQuickAddIncome = {
                          requireGmailForAction {
                            openIncomeOnFinance = true
                            currentTab = AppTab.FINANCE
                          }
                        },
                        onQuickAddExpense = {
                          requireGmailForAction {
                            openExpenseOnFinance = true
                            currentTab = AppTab.FINANCE
                          }
                        },
                        onOpenWithdrawalAdvisor = { requireGmailForAction { showWithdrawalAdvisor = true } },
                        userDisplayName = cloudProfile.effectiveDisplayName,
                        userPhotoBase64 = cloudProfile.effectivePhotoBase64,
                        userPhotoUrl = cloudProfile.effectivePhotoUrl,
                        isDeveloperAccount = cloudProfile.isVerifiedDeveloper,
                        developerBroadcastMessage =
                          if (!cloudProfile.isVerifiedDeveloper) cloudProfile.broadcast?.message
                          else null,
                        onOpenSettings = { currentTab = AppTab.SETTINGS },
                        onOpenDeveloperSupport = { currentTab = AppTab.DEVELOPER },
                      )
                    AppTab.FINANCE ->
                      FinanceHubScreen(
                        financeState = financeState,
                        ownerName = uiState.settings.userName,
                        language = uiState.settings.language,
                        monthlyAiAnalysis = monthlyAiAnalysis,
                        isMonthlyAiLoading = isMonthlyAiLoading,
                        dailyAiInsight = dailyAiInsight,
                        isDailyAiLoading = isDailyAiLoading,
                        initialOpenExpenseDialog = openExpenseOnFinance,
                        initialOpenIncomeDialog = openIncomeOnFinance,
                        onClearInitialDialogFlags = {
                          openExpenseOnFinance = false
                          openIncomeOnFinance = false
                        },
                        onAddIncome = { amt, cat, dk, note ->
                          requireGmailForAction {
                            financeViewModel.addIncome(amt, cat, dk, note, uiState.settings.language)
                          }
                        },
                        onUpdateIncome = { id, amt, cat, dk, note ->
                          requireGmailForAction {
                            financeViewModel.updateIncome(id, amt, cat, dk, note, uiState.settings.language)
                          }
                        },
                        onDeleteIncome = { id ->
                          requireGmailForAction {
                            financeViewModel.deleteIncome(id, uiState.settings.language)
                          }
                        },
                        onAddExpense = { amt, cat, pm, dk, note ->
                          requireGmailForAction {
                            financeViewModel.addExpense(amt, cat, pm, dk, note, uiState.settings.language)
                          }
                        },
                        onUpdateExpense = { id, amt, cat, pm, dk, note ->
                          requireGmailForAction {
                            financeViewModel.updateExpense(id, amt, cat, pm, dk, note, uiState.settings.language)
                          }
                        },
                        onDeleteExpense = { id ->
                          requireGmailForAction {
                            financeViewModel.deleteExpense(id, uiState.settings.language)
                          }
                        },
                        onAddCustomCategory = { type, name ->
                          requireGmailForAction {
                            financeViewModel.addCustomCategory(type, name, uiState.settings.language)
                          }
                        },
                        onSetMonthlyBudget = { mKey, cat, limit ->
                          requireGmailForAction {
                            financeViewModel.saveBudgetLimit(mKey, cat, limit, uiState.settings.language)
                          }
                        },
                        onSetOpeningBalance = { bal ->
                          requireGmailForAction {
                            financeViewModel.setOpeningBalance(bal, uiState.settings.language)
                          }
                        },
                        onShiftDate = { financeViewModel.shiftSelectedDate(it) },
                        onShiftMonth = { financeViewModel.shiftSelectedMonth(it) },
                        onShiftYear = { financeViewModel.shiftSelectedYear(it) },
                        onRequestMonthlyAiAnalysis = {
                          requireGmailForAction {
                            financeState.monthlyReport?.let { rep ->
                              aiViewModel.generateMonthlyAiAnalysis(rep, uiState.settings.userName) { txt, loading ->
                                financeViewModel.setMonthlyAiResult(txt, loading)
                              }
                            }
                          }
                        },
                        onRequestDailyAiInsight = {
                          requireGmailForAction {
                            financeState.dailyReport?.let { rep ->
                              aiViewModel.generateDailyAiInsight(rep, uiState.settings.userName) { txt, loading ->
                                financeViewModel.setDailyAiResult(txt, loading)
                              }
                            }
                          }
                        },
                        onShowMessage = { msg ->
                          android.widget.Toast.makeText(this@MainActivity, msg, android.widget.Toast.LENGTH_SHORT).show()
                        },
                        onOpenPlanner = { currentTab = AppTab.PLANNER },
                      )
                    AppTab.CHALLENGE_365 ->
                      Challenge365Screen(
                        uiState = uiState,
                        strings = strings,
                        onConfirmBox = { dayNum ->
                          requireGmailForAction {
                            viewModel.complete365Number(dayNum)
                            cloudViewModel.triggerInstantDeveloperCongratsIfRegularUser(
                              savedAmount = dayNum,
                              newTotalSaved = uiState.totalSavedActive + dayNum,
                              targetAmount = uiState.activeChallenge?.targetAmount ?: 0,
                              boxDayNumber = dayNum,
                            )
                            aiViewModel.triggerAutoDepositReaction(
                              availableToday = uiState.todayAvailable.coerceAtLeast(dayNum),
                              savedAmount = dayNum,
                              suggestedAmount = dayNum,
                              note = "৩৬৫ চ্যালেঞ্জ বক্স #$dayNum",
                              boxDayNumber = dayNum,
                              mainUiState = uiState,
                              financeUiState = financeState,
                              isDeveloperAccount = cloudProfile.isVerifiedDeveloper,
                              activeUserName = cloudProfile.effectiveDisplayName,
                            )
                          }
                        },
                      )
                    AppTab.HISTORY ->
                      HistoryScreen(
                        uiState = uiState,
                        strings = strings,
                        onUpdateTransaction = { id, amt, note ->
                          requireGmailForAction { viewModel.updateTransaction(id, amt, note) }
                        },
                        onDeleteTransaction = { id ->
                          requireGmailForAction { viewModel.deleteTransaction(id) }
                        },
                        onDeleteWithdrawal = { id ->
                          requireGmailForAction { viewModel.deleteWithdrawal(id) }
                        },
                      )
                    AppTab.PLANNER ->
                      SmartPlannerScreen(
                        uiState = uiState,
                        strings = strings,
                        onAddChallenge = { title, method, target, days ->
                          requireGmailForAction { viewModel.addChallenge(title, method, target, days) }
                        },
                        onSwitchChallenge = { id ->
                          requireGmailForAction { viewModel.switchChallenge(id) }
                        },
                        onTogglePauseChallenge = { id ->
                          requireGmailForAction { viewModel.togglePauseChallenge(id) }
                        },
                      )
                    AppTab.SETTINGS ->
                      SettingsScreen(
                        uiState = uiState,
                        strings = strings,
                        onToggleLanguage = { viewModel.toggleLanguage() },
                        onToggleTheme = { viewModel.toggleTheme() },
                        onSaveNotificationSettings = { enabled, h, m, msg ->
                          requireGmailForAction { viewModel.updateNotificationSettings(enabled, h, m, msg) }
                        },
                        onSendTestNotification = {
                          requireGmailForAction {
                            val sent =
                              com.example.notifications.NotificationHelper.showAutoTestNotification(
                                context = this@MainActivity,
                                isDeveloper = cloudProfile.isVerifiedDeveloper,
                              )
                            android.widget.Toast.makeText(
                              this@MainActivity,
                              if (sent) "AI অটো নোটিফিকেশন টেস্ট পাঠানো হয়েছে!"
                              else "নোটিফিকেশন পারমিশন চালু করুন",
                              android.widget.Toast.LENGTH_SHORT,
                            ).show()
                          }
                        },
                        onExportCsv = { viewModel.exportCsv() },
                        onExportBackupJson = { viewModel.exportBackupJson() },
                        onRestoreBackupJson = { json ->
                          requireGmailForAction { viewModel.restoreBackupJson(json) }
                        },
                        onReopenOnboarding = {
                          requireGmailForAction { forceOnboarding = true }
                        },
                        onResetChallenge = {
                          requireGmailForAction { viewModel.resetActiveChallenge() }
                        },
                        onSelectAiPersonality = { p ->
                          requireGmailForAction { aiViewModel.setPersonality(p) }
                        },
                        onOpenAiFriend = { currentTab = AppTab.AI_FRIEND },
                        onSaveDailyReportSettings = { enabled, h, m ->
                          requireGmailForAction {
                            financeViewModel.updateDailyReportNotification(enabled, h, m, uiState.settings.language)
                          }
                        },
                        onSendTestDailyReport = {
                          requireGmailForAction {
                            financeViewModel.sendTestDailyReportNotification(uiState.settings.language)
                          }
                        },
                        onSaveProactiveCompanionSettings = { mEn, mH, mM, fEn, wEn, moEn ->
                          requireGmailForAction {
                            viewModel.updateProactiveCompanionSettings(mEn, mH, mM, fEn, wEn, moEn)
                          }
                        },
                        onSendTestGentleFollowUp = {
                          requireGmailForAction {
                            val sent =
                              com.example.notifications.NotificationHelper.showFollowUpNotification(
                                this@MainActivity,
                                com.example.notifications.NotificationHelper.gentleFollowUpMessages.first(),
                              )
                            android.widget.Toast.makeText(
                              this@MainActivity,
                              if (sent) "যত্নশীল ফলো-আপ টেস্ট পাঠানো হয়েছে!" else "নোটিফিকেশন পারমিশন চালু করুন",
                              android.widget.Toast.LENGTH_SHORT,
                            )
                              .show()
                          }
                        },
                        cloudProfile = cloudProfile,
                        onAuthSuccess = { cloudViewModel.refreshAuthState() },
                        onAuthError = { msg ->
                          android.widget.Toast.makeText(this@MainActivity, msg, android.widget.Toast.LENGTH_LONG).show()
                        },
                        onSignOut = {
                          isGuestExploreMode = false
                          cloudViewModel.signOut(credentialManager)
                        },
                        onUploadAvatar = { uri ->
                          requireGmailForAction { cloudViewModel.uploadAvatar(uri) }
                        },
                        onSetLocationLabel = { label ->
                          requireGmailForAction { cloudViewModel.setLocationLabel(label) }
                        },
                        onDetectLocation = {
                          requireGmailForAction { cloudViewModel.detectLocationWithConsent() }
                        },
                        onOpenDeveloperSupport = { currentTab = AppTab.DEVELOPER },
                        onCheckForUpdates = { cloudViewModel.checkForUpdates(manual = true) },
                      )
                    AppTab.AI_FRIEND ->
                      AiFriendScreen(
                        mainUiState = uiState,
                        aiState = aiState,
                        chatUiState = chatUiState,
                        onSendMessage = { msg ->
                          requireGmailForAction {
                            cloudViewModel.recordUserEngagement()
                            aiViewModel.sendMessage(
                              userText = msg,
                              mainUiState = uiState,
                              financeUiState = financeState,
                              onExecuteAutoAction = executeAutoAction,
                              isDeveloperAccount = cloudProfile.isVerifiedDeveloper,
                              activeUserName = cloudProfile.effectiveDisplayName,
                            )
                          }
                        },
                        onClearConversation = {
                          requireGmailForAction { aiViewModel.clearConversation() }
                        },
                        onSelectPersonality = { p ->
                          requireGmailForAction { aiViewModel.setPersonality(p) }
                        },
                        onAddMemory = { cat, text ->
                          requireGmailForAction { aiViewModel.addMemory(cat, text) }
                        },
                        onUpdateMemory = { id, cat, text ->
                          requireGmailForAction { aiViewModel.updateMemory(id, cat, text) }
                        },
                        onDeleteMemory = { id ->
                          requireGmailForAction { aiViewModel.deleteMemory(id) }
                        },
                        onDismissError = { aiViewModel.dismissError() },
                        onOpenWithdrawalAdvisor = {
                          requireGmailForAction { showWithdrawalAdvisor = true }
                        },
                        isDeveloperAccount = cloudProfile.isVerifiedDeveloper,
                        onOpenDeveloperSupport = { currentTab = AppTab.DEVELOPER },
                      )
                    AppTab.DEVELOPER ->
                      DeveloperAndSupportScreen(
                        language = uiState.settings.language,
                        profileState = cloudProfile,
                        allUsersState = allCloudUsersState,
                        onBack = { currentTab = AppTab.SETTINGS },
                        onAuthSuccess = { cloudViewModel.refreshAuthState() },
                        onAuthError = { msg ->
                          android.widget.Toast.makeText(this@MainActivity, msg, android.widget.Toast.LENGTH_LONG).show()
                        },
                        onSendCongrats = { uid, name, msg ->
                          cloudViewModel.sendDeveloperCongrats(uid, name, msg)
                        },
                        onPublishBroadcast = { msg ->
                          cloudViewModel.publishBroadcast(msg)
                        },
                        onSendCustomNotification = { uid, name, title, msg ->
                          cloudViewModel.sendCustomNotification(uid, name, title, msg)
                        },
                        onSendAutoAiReminders = { users ->
                          cloudViewModel.sendAutoAiRemindersToInactiveUsers(users)
                        },
                        savedGitHubRepo = cloudViewModel.getSavedGitHubRepo(),
                        onPublishAppUpdate = { code, verName, url, notes, repo, notifyAll, users ->
                          cloudViewModel.publishAppUpdate(
                            versionCode = code,
                            versionName = verName,
                            downloadUrl = url,
                            releaseNotes = notes,
                            githubRepo = repo,
                            notifyAllExistingUsers = notifyAll,
                            allUsers = users,
                          )
                        },
                        onCheckForUpdates = { cloudViewModel.checkForUpdates(manual = true) },
                      )
                  }
                  }
                }
              }
            }
          }

          if (showDailyAssistant) {
            DailyAssistantSheet(
              uiState = uiState,
              strings = strings,
              onDismiss = { showDailyAssistant = false },
              onConfirmSave = { avail, saveAmt, suggestedAmt, note, boxNum ->
                viewModel.saveToday(avail, saveAmt, note, boxNum)
                cloudViewModel.recordUserEngagement()
                cloudViewModel.triggerInstantDeveloperCongratsIfRegularUser(
                  savedAmount = saveAmt,
                  newTotalSaved = uiState.totalSavedActive + saveAmt,
                  targetAmount = uiState.activeChallenge?.targetAmount ?: 0,
                  boxDayNumber = boxNum,
                )
                aiViewModel.triggerAutoDepositReaction(
                  availableToday = avail,
                  savedAmount = saveAmt,
                  suggestedAmount = suggestedAmt,
                  note = note,
                  boxDayNumber = boxNum,
                  mainUiState = uiState,
                  financeUiState = financeState,
                  isDeveloperAccount = cloudProfile.isVerifiedDeveloper,
                  activeUserName = cloudProfile.effectiveDisplayName,
                )
              },
            )
          }

          if (showWithdrawalAdvisor) {
            com.example.ui.components.WithdrawalAdvisorSheet(
              currentSavingsBalance = uiState.totalSavedActive,
              targetAmount = uiState.activeChallenge?.targetAmount ?: com.example.domain.SmartSavingsEngine.CHALLENGE_365_MAX_TOTAL,
              remainingDays = uiState.remainingDaysCount,
              onRequestAiAnalysis = { reqAmt, reason, extra, impact, onResult ->
                aiViewModel.analyzeWithdrawalRequest(
                  requestedAmount = reqAmt,
                  reason = reason,
                  extraContext = extra,
                  impact = impact,
                  mainUiState = uiState,
                  financeUiState = financeState,
                  onResult = onResult,
                )
              },
              onConfirmWithdrawal = { amt, reason, clsId, aiRec, status ->
                viewModel.confirmSavingsWithdrawal(amt, reason, clsId, aiRec, status)
                showWithdrawalAdvisor = false
              },
              onDismiss = { showWithdrawalAdvisor = false },
            )
          }

          liveReaction?.let { reaction ->
            AiLiveReactionDialog(
              reaction = reaction,
              onDismiss = { aiViewModel.dismissLiveReaction() },
              onContinueInChat = {
                aiViewModel.dismissLiveReaction()
                currentTab = AppTab.AI_FRIEND
              },
              onQuickActionClick = { label ->
                aiViewModel.handleQuickChipOnDialog(
                  label = label,
                  mainUiState = uiState,
                  financeUiState = financeState,
                  onExecuteAutoAction = executeAutoAction,
                  isDeveloperAccount = cloudProfile.isVerifiedDeveloper,
                  activeUserName = cloudProfile.effectiveDisplayName,
                )
                currentTab = AppTab.AI_FRIEND
              },
            )
          }

          liveCongratsEvent?.let { congratsEvent ->
            DeveloperCongratsDialog(
              event = congratsEvent,
              onDismiss = { cloudViewModel.dismissLiveCongrats() },
              onOpenDeveloperSupport = { currentTab = AppTab.DEVELOPER },
            )
          }

          customNotifyEvent?.let { notifyEvent ->
            androidx.compose.material3.AlertDialog(
              onDismissRequest = { cloudViewModel.dismissCustomNotifyEvent(markResponded = true) },
              title = {
                Text(
                  text = notifyEvent.title,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                )
              },
              text = {
                Text(
                  text = notifyEvent.message,
                  style = MaterialTheme.typography.bodyMedium,
                )
              },
              confirmButton = {
                androidx.compose.material3.Button(
                  onClick = { cloudViewModel.dismissCustomNotifyEvent(markResponded = true) }
                ) {
                  Text("ঠিক আছে / দেখলাম ✅")
                }
              },
            )
          }

          if (showLoginPromptDialog && cloudProfile.currentUser == null) {
            LoginRequiredDialog(
              language = uiState.settings.language,
              onAuthSuccess = {
                showLoginPromptDialog = false
                isGuestExploreMode = false
                cloudViewModel.refreshAuthState()
                android.widget.Toast.makeText(
                  this@MainActivity,
                  "স্বাগতম! আপনার Gmail সফলভাবে যুক্ত হয়েছে ✅",
                  android.widget.Toast.LENGTH_SHORT,
                ).show()
              },
              onDismiss = { showLoginPromptDialog = false },
            )
          }

          availableUpdate?.let { update ->
            val isBn = uiState.settings.language == AppLanguage.BN
            androidx.compose.material3.AlertDialog(
              onDismissRequest = { cloudViewModel.dismissAvailableUpdate(rememberChoice = true) },
              title = {
                Text(
                  text =
                    if (isBn) "🚀 নতুন আপডেট এসেছে! (v${update.versionName})"
                    else "🚀 New Update Available (v${update.versionName})",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                )
              },
              text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(
                    text =
                      if (isBn)
                        "বর্তমান ভার্সন: v${BuildConfig.VERSION_NAME} → নতুন ভার্সন: v${update.versionName}"
                      else
                        "Current: v${BuildConfig.VERSION_NAME} → Latest: v${update.versionName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                  )
                  Text(
                    text = update.releaseNotes,
                    style = MaterialTheme.typography.bodyMedium,
                  )
                  Text(
                    text =
                      if (isBn)
                        "ডাউনলোড করে ইনস্টল করলে আপনার কোনো ডাটা হারাবে না — আগের অ্যাপের উপরেই সুন্দরভাবে আপডেট হয়ে যাবে।"
                      else
                        "Installing the update preserves all your existing savings data cleanly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              },
              confirmButton = {
                androidx.compose.material3.Button(
                  onClick = {
                    runCatching {
                      startActivity(
                        Intent(Intent.ACTION_VIEW, android.net.Uri.parse(update.downloadUrl))
                      )
                    }.onFailure {
                      android.widget.Toast.makeText(
                        this@MainActivity,
                        "ব্রাউজারে লিংক খোলা যায়নি।",
                        android.widget.Toast.LENGTH_SHORT,
                      ).show()
                    }
                    cloudViewModel.dismissAvailableUpdate(rememberChoice = false)
                  },
                  modifier = Modifier.testTag("download_app_update_btn"),
                ) {
                  Text(if (isBn) "এখনই ডাউনলোড করুন" else "Download Update")
                }
              },
              dismissButton = {
                androidx.compose.material3.TextButton(
                  onClick = { cloudViewModel.dismissAvailableUpdate(rememberChoice = true) },
                  modifier = Modifier.testTag("dismiss_app_update_btn"),
                ) {
                  Text(if (isBn) "পরে করব" else "Later")
                }
              },
            )
          }
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    // Stop gentle unopened follow-ups immediately once user opens the app
    com.example.notifications.NotificationHelper.markAppOpenedToday(this)
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
  }
}

private data class NavDestination(
  val tab: AppTab,
  val label: String,
  val icon: ImageVector,
)

@Composable
private fun AppBottomNavigation(
  currentTab: AppTab,
  strings: AppStrings,
  language: AppLanguage,
  onSelectTab: (AppTab) -> Unit,
) {
  val items =
    listOf(
      NavDestination(AppTab.DASHBOARD, strings.navDashboard, Icons.Filled.Dashboard),
      NavDestination(
        AppTab.FINANCE,
        if (language == AppLanguage.BN) "হিসাব" else "Reports",
        Icons.Filled.AccountBalanceWallet,
      ),
      NavDestination(AppTab.CHALLENGE_365, strings.nav365, Icons.Filled.GridView),
      NavDestination(
        AppTab.AI_FRIEND,
        if (language == AppLanguage.BN) "বন্ধু" else "AI Friend",
        Icons.Filled.AutoAwesome,
      ),
      NavDestination(AppTab.SETTINGS, strings.navSettings, Icons.Filled.Settings),
    )

  NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
    items.forEach { dest ->
      NavigationBarItem(
        selected = currentTab == dest.tab,
        onClick = { onSelectTab(dest.tab) },
        icon = { Icon(dest.icon, contentDescription = dest.label) },
        label = {
          Text(
            text = dest.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall,
          )
        },
        modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}"),
      )
    }
  }
}

@Composable
private fun AppNavigationRail(
  currentTab: AppTab,
  strings: AppStrings,
  language: AppLanguage,
  onSelectTab: (AppTab) -> Unit,
) {
  val items =
    listOf(
      NavDestination(AppTab.DASHBOARD, strings.navDashboard, Icons.Filled.Dashboard),
      NavDestination(
        AppTab.FINANCE,
        if (language == AppLanguage.BN) "হিসাব/রিপোর্ট" else "Reports",
        Icons.Filled.AccountBalanceWallet,
      ),
      NavDestination(AppTab.CHALLENGE_365, strings.nav365, Icons.Filled.GridView),
      NavDestination(
        AppTab.AI_FRIEND,
        if (language == AppLanguage.BN) "সঞ্চয় বন্ধু" else "AI Friend",
        Icons.Filled.AutoAwesome,
      ),
      NavDestination(AppTab.HISTORY, strings.navHistory, Icons.Filled.History),
      NavDestination(AppTab.PLANNER, strings.navPlanner, Icons.Filled.Calculate),
      NavDestination(AppTab.SETTINGS, strings.navSettings, Icons.Filled.Settings),
    )

  NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
    items.forEach { dest ->
      NavigationRailItem(
        selected = currentTab == dest.tab,
        onClick = { onSelectTab(dest.tab) },
        icon = { Icon(dest.icon, contentDescription = dest.label) },
        label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
      )
    }
  }
}
