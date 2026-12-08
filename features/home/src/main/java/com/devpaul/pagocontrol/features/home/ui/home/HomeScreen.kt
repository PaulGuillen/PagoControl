package com.devpaul.pagocontrol.features.home.ui.home

import com.devpaul.pagocontrol.platform.analytics.AppAnalytics
import com.devpaul.pagocontrol.features.home.ui.home.components.MonitoringDisclosureDialog
import com.devpaul.pagocontrol.features.home.ui.home.util.forSummaryMonth
import com.devpaul.pagocontrol.features.home.ui.home.util.ChartMovementFilter
import com.devpaul.pagocontrol.features.home.ui.home.util.chartMovementFilter
import java.time.LocalDate
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.devpaul.pagocontrol.designsystem.PagoCard
import com.devpaul.pagocontrol.designsystem.PagoDock
import com.devpaul.pagocontrol.designsystem.PagoHeader
import com.devpaul.pagocontrol.features.home.R
import com.devpaul.pagocontrol.features.home.domain.entity.PaymentSyncState
import com.devpaul.pagocontrol.features.home.ui.home.components.AllMovementsScreen
import com.devpaul.pagocontrol.features.home.ui.home.components.FlowCard
import com.devpaul.pagocontrol.features.home.ui.home.components.GmailMonitoringCard
import com.devpaul.pagocontrol.features.home.ui.home.components.HomeGuideOverlay
import com.devpaul.pagocontrol.features.home.ui.home.components.HomeSectionTabs
import com.devpaul.pagocontrol.features.home.ui.home.components.MailBalanceCard
import com.devpaul.pagocontrol.features.home.ui.home.components.MailReviewTitle
import com.devpaul.pagocontrol.features.home.ui.home.components.MailSummaryCard
import com.devpaul.pagocontrol.features.home.ui.home.components.MovementRow
import com.devpaul.pagocontrol.features.home.ui.home.components.NotificationAccessCard
import com.devpaul.pagocontrol.features.home.ui.home.components.NotificationControls
import com.devpaul.pagocontrol.features.home.ui.home.components.ReceivedPaymentsCard
import com.devpaul.pagocontrol.features.home.ui.home.components.model.HomeGuideAction
import com.devpaul.pagocontrol.features.home.ui.home.model.HomeContent
import com.devpaul.pagocontrol.features.home.ui.home.model.HomeSection
import com.devpaul.pagocontrol.features.home.ui.home.util.rememberNotificationAccess
import com.devpaul.pagocontrol.features.home.ui.notificationreview.NotificationReviewScreen

@Composable
fun HomeScreen(
    state: HomeUiState,
    name: String,
    onIntent: (HomeUiIntent) -> Unit,
    themeIndex: Int,
    onThemeSelected: (Int) -> Unit,
    onMovements: () -> Unit = {},
    onProfile: () -> Unit = {},
    onReports: () -> Unit = {},
    notificationAccessGranted: Boolean = rememberNotificationAccess(),
    syncState: PaymentSyncState = PaymentSyncState(),
    onSync: () -> Unit = {},
    monitoringConsent: Boolean? = null,
    consentSaving: Boolean = false,
    consentError: Boolean = false,
    onMonitoringConsent: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    var settingsFailed by remember { mutableStateOf(false) }
    var showDisclosure by rememberSaveable { mutableStateOf(false) }
    var disclosureDismissed by rememberSaveable { mutableStateOf(false) }
    var requestSettingsAfterConsent by rememberSaveable { mutableStateOf(false) }
    val openAccessSettings: () -> Unit = {
        AppAnalytics.click("open_notification_access_settings")
        settingsFailed =
            runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                .onFailure { AppAnalytics.error("open_notification_access_settings", it) }.isFailure
    }
    val activateAccess: () -> Unit = {
        if (monitoringConsent == true) openAccessSettings()
        else {
            requestSettingsAfterConsent = true
            showDisclosure = true
        }
    }
    LaunchedEffect(monitoringConsent) {
        if (monitoringConsent == false) showDisclosure = !disclosureDismissed
        if (monitoringConsent == true) {
            showDisclosure = false
            if (requestSettingsAfterConsent && !notificationAccessGranted) openAccessSettings()
            requestSettingsAfterConsent = false
        }
    }
    if (showDisclosure) MonitoringDisclosureDialog(
        accepted = monitoringConsent == true,
        saving = consentSaving,
        error = consentError,
        onChange = { accepted ->
            if (!accepted) {
                disclosureDismissed = true
            }
            onMonitoringConsent(accepted)
        },
        onDismiss = {
            disclosureDismissed = true
            showDisclosure = false
            requestSettingsAfterConsent = false
        },
    )
    var previousAccess by remember { mutableStateOf(notificationAccessGranted) }
    LaunchedEffect(notificationAccessGranted) {
        AppAnalytics.selection("notification_access", notificationAccessGranted.toString())
        if (notificationAccessGranted && !previousAccess && state.guideStep == 0) onIntent(
            HomeUiIntent.NextGuideStep
        )
        previousAccess = notificationAccessGranted
    }
    val mail = state.section == HomeSection.Mail
    val listState = rememberLazyListState()
    val ready = (if (mail) state.gmailContent else state.content) is HomeContent.Ready
    var barFilterStart by rememberSaveable(state.section) { mutableStateOf<String?>(null) }
    var barFilterEnd by rememberSaveable(state.section) { mutableStateOf<String?>(null) }
    var barFilterIncome by rememberSaveable(state.section) { mutableStateOf(true) }
    val barFilter = barFilterStart?.let { start ->
        barFilterEnd?.let { end -> ChartMovementFilter(LocalDate.parse(start), LocalDate.parse(end), barFilterIncome) }
    }
    var showAllMovements by rememberSaveable(state.section) { mutableStateOf(false) }
    var showMovementReview by rememberSaveable(state.section) { mutableStateOf(false) }
    var reviewedIds by rememberSaveable(state.section) { mutableStateOf(arrayListOf<String>()) }
    val pendingNotifications =
        if (mail) state.gmailPendingNotifications else state.pendingNotifications
    val pendingIds = pendingNotifications.map { it.id }
    val hasNewMovement = pendingIds.any { it !in reviewedIds }
    LaunchedEffect(pendingIds, showMovementReview) {
        if (showMovementReview) reviewedIds = ArrayList(pendingIds)
    }
    val reviewCount = pendingNotifications.size
    val pendingCount = if (reviewCount > 0) 1 else 0
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingTitle by rememberSaveable { mutableStateOf("") }
    val guideTargets =
        remember(state.section, notificationAccessGranted) { mutableStateMapOf<Int, Rect>() }
    val actionTargets =
        remember(state.section, notificationAccessGranted) { mutableStateMapOf<String, Rect>() }
    val accessButtonRequester = remember { BringIntoViewRequester() }
    var showApps by rememberSaveable { mutableStateOf(false) }
    var gmailSwitchEnabled by remember(state.section) { mutableStateOf(false) }
    LaunchedEffect(showApps, showMovementReview, showAllMovements) {
        if (showApps) AppAnalytics.componentView("notification_sources")
        if (showMovementReview) AppAnalytics.componentView("notification_review")
        if (showAllMovements) AppAnalytics.componentView("home_movement_history")
    }
    val guiding = ready && state.guideStep != null && !showApps && !showDisclosure
    val guideAction = when {
        state.guideStep == 0 && !notificationAccessGranted -> actionTargets["access"]?.let {
            HomeGuideAction(
                bounds = it,
                label = stringResource(R.string.notifications_access),
                onClick = activateAccess
            )
        }

        state.guideStep == 1 && mail -> actionTargets["gmail"]?.let {
            HomeGuideAction(
                bounds = it,
                label = stringResource(R.string.gmail_switch),
                enabled = gmailSwitchEnabled,
                checked = state.gmailMonitoring,
                onClick = { onIntent(HomeUiIntent.SetGmailMonitoring(!state.gmailMonitoring)) },
            )
        }

        state.guideStep == 1 -> actionTargets["wallet"]?.let {
            HomeGuideAction(
                bounds = it,
                label = stringResource(R.string.notifications_add_apps),
                onClick = { showApps = true })
        }

        else -> null
    }
    LaunchedEffect(state.section, state.guideStep, ready, notificationAccessGranted) {
        if (ready && state.guideStep != null) {
            val index = when (state.guideStep) {
                0 -> if (notificationAccessGranted) 3 else 2
                1 -> (if (mail) 5 else 4) + if (notificationAccessGranted) 0 else 1
                2 -> (if (mail) 6 else 5) + pendingCount + (if (notificationAccessGranted) 0 else 1)
                else -> (if (mail) 7 else 6) + pendingCount + (if (notificationAccessGranted) 0 else 1)
            }
            listState.scrollToItem(index + 1)
            if (state.guideStep == 0 && !notificationAccessGranted) {
                withFrameNanos { }
                accessButtonRequester.bringIntoView()
            }
        } else if (state.guideStep == null) {
            listState.scrollToItem(0)
        }
    }
    if (showMovementReview) {
        NotificationReviewScreen(
            notifications = pendingNotifications,
            saving = state.savingNotification,
            error = if (mail) state.gmailError else state.notificationError,
            mail = mail,
            onIntent = onIntent,
            onBack = { showMovementReview = false },
        )
        return
    }
    if (showAllMovements) {
        val content = (if (mail) state.gmailContent else state.content) as? HomeContent.Ready
        AllMovementsScreen(
            movements = content?.dashboard?.let {
                if (mail) it.movements else it.receivedMovements
            }.orEmpty(),
            mail = mail,
            saving = state.savingNotification,
            filter = barFilter,
            onClearFilter = { barFilterStart = null; barFilterEnd = null },
            onDelete = { movement ->
                deletingId = movement.id
                deletingTitle = movement.title
            },
            onBack = { showAllMovements = false },
        )
    } else Box(Modifier.fillMaxSize()) {
        Scaffold(
            modifier = if (guiding) Modifier.clearAndSetSemantics {} else Modifier,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                PagoDock(
                    false,
                    {},
                    onMovements,
                    onProfile = onProfile,
                    onReports = onReports
                )
            },
        ) { padding ->
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        PagoHeader(stringResource(R.string.home_title)) {
                            val helpPulse = rememberInfiniteTransition(label = "helpPulse")
                            val helpScale by helpPulse.animateFloat(
                                initialValue = 1f,
                                targetValue = 1.18f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(800, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse,
                                ),
                                label = "helpScale",
                            )
                            IconButton(onClick = { onIntent(HomeUiIntent.ShowGuide) }) {
                                Icon(
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = helpScale
                                        scaleY = helpScale
                                    },
                                    imageVector = Icons.Outlined.HelpOutline,
                                    contentDescription = stringResource(
                                        if (mail) R.string.home_guide_help_mail else R.string.home_guide_help_wallets,
                                    ),
                                )
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                stringResource(R.string.home_greeting, name),
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = stringResource(
                                    when {
                                        syncState.securityBlocked -> R.string.home_sync_security_blocked
                                        syncState.hasError -> R.string.home_sync_error
                                        syncState.isSyncing && !syncState.initialDownloadComplete -> R.string.home_sync_initial
                                        syncState.isSyncing -> R.string.home_sync_active
                                        syncState.pendingWrites > 0 -> R.string.home_sync_pending
                                        syncState.initialDownloadComplete -> R.string.home_sync_complete
                                        else -> R.string.home_sync_local
                                    }
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (syncState.hasError) {
                                TextButton(onClick = onSync, enabled = !syncState.isSyncing) {
                                    Text(stringResource(R.string.home_sync_action))
                                }
                            }
                        }
                    }
                    item(key = "monitoring-privacy") {
                        Column {
                            Text(
                                stringResource(if (monitoringConsent == true) R.string.monitoring_active else R.string.monitoring_paused),
                                style = MaterialTheme.typography.bodySmall
                            )
                            TextButton(
                                onClick = { showDisclosure = true },
                                enabled = monitoringConsent != null && !consentSaving
                            ) {
                                Text(stringResource(R.string.monitoring_manage))
                            }
                            if (consentError) Text(
                                stringResource(R.string.monitoring_consent_error),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    if (!notificationAccessGranted) {
                        item(key = "notification-access") {
                            Column(Modifier.onGloballyPositioned {
                                guideTargets[0] = it.boundsInRoot()
                            }) {
                                NotificationAccessCard(
                                    settingsFailed = settingsFailed,
                                    onActivate = activateAccess,
                                    actionModifier = Modifier.bringIntoViewRequester(
                                        accessButtonRequester
                                    )
                                        .onGloballyPositioned {
                                            actionTargets["access"] = it.boundsInRoot()
                                        },
                                )
                            }
                        }
                    }
                    item { HomeSectionTabs(section = state.section, onIntent = onIntent) }
                    when (val content = if (mail) state.gmailContent else state.content) {
                        HomeContent.Loading -> item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        HomeContent.Error -> item {
                            PagoCard(Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.home_error))
                                Button(onClick = { onIntent(HomeUiIntent.Retry) }) {
                                    Text(
                                        stringResource(R.string.home_retry)
                                    )
                                }
                            }
                        }

                        is HomeContent.Ready -> {
                            val dashboard = content.dashboard
                            val summary = dashboard.forSummaryMonth(state.chartMonth)
                            if (mail) {
                                item {
                                    Column(Modifier.onGloballyPositioned {
                                        if (notificationAccessGranted) guideTargets[0] =
                                            it.boundsInRoot()
                                    }) {
                                        MailBalanceCard(summary, state.chartMonth)
                                    }
                                }
                                item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        MailSummaryCard(
                                            income = true,
                                            dashboard = summary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        MailSummaryCard(
                                            income = false,
                                            dashboard = summary,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                item {
                                    Column(Modifier.onGloballyPositioned {
                                        guideTargets[1] = it.boundsInRoot()
                                    }) {
                                        GmailMonitoringCard(
                                            state = state,
                                            onIntent = onIntent,
                                            access = notificationAccessGranted,
                                            consentAccepted = monitoringConsent == true,
                                            switchModifier = Modifier.onGloballyPositioned {
                                                actionTargets["gmail"] = it.boundsInRoot()
                                            },
                                            onSwitchEnabled = { gmailSwitchEnabled = it },
                                        )
                                    }
                                }
                            } else {
                                item {
                                    Column(Modifier.onGloballyPositioned {
                                        if (notificationAccessGranted) guideTargets[0] =
                                            it.boundsInRoot()
                                    }) {
                                        ReceivedPaymentsCard(summary, state.chartMonth)
                                    }
                                }
                                item {
                                    Column(Modifier.onGloballyPositioned {
                                        guideTargets[1] = it.boundsInRoot()
                                    }) {
                                        NotificationControls(
                                            state = state,
                                            onIntent = onIntent,
                                            showApps = showApps,
                                            onShowAppsChange = { showApps = it },
                                            onAddPositioned = { actionTargets["wallet"] = it },
                                        )
                                    }
                                }
                            }
                            if (reviewCount > 0) item {
                                PagoCard(
                                    Modifier.fillMaxWidth().clickable(role = Role.Button) {
                                        showMovementReview = true
                                    }) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            MailReviewTitle(pulsing = hasNewMovement && !showMovementReview)
                                            Text(
                                                stringResource(
                                                    R.string.gmail_review_count,
                                                    reviewCount
                                                ), style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Text(
                                            stringResource(R.string.gmail_review_show),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            item {
                                Column(Modifier.onGloballyPositioned {
                                    guideTargets[2] = it.boundsInRoot()
                                }) {
                                    FlowCard(
                                        dashboard = dashboard,
                                        monthly = state.monthly,
                                        chartMonth = state.chartMonth,
                                        chartWeek = state.chartWeek,
                                        onOpenBar = { index, income ->
                                            val filter = chartMovementFilter(state.chartMonth, state.chartWeek,
                                                state.monthly, index, income)
                                            barFilterStart = filter.start.toString()
                                            barFilterEnd = filter.endExclusive.toString()
                                            barFilterIncome = income
                                            onIntent(HomeUiIntent.SelectBar(index))
                                            showAllMovements = true
                                        },
                                        selected = state.selectedBar,
                                        onIntent = onIntent,
                                        mail = mail
                                    )
                                }
                            }
                            val movements =
                                if (mail) dashboard.movements else dashboard.receivedMovements
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().onGloballyPositioned {
                                        guideTargets[3] = it.boundsInRoot()
                                    },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        stringResource(if (mail) R.string.gmail_recent else R.string.home_recent),
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    if (movements.size > RECENT_MOVEMENTS_LIMIT) {
                                        TextButton(onClick = { barFilterStart = null; barFilterEnd = null; showAllMovements = true }) {
                                            Text(stringResource(R.string.home_view_all))
                                        }
                                    }
                                }
                            }
                            if (movements.isEmpty()) item { Text(stringResource(if (mail) R.string.gmail_empty else R.string.home_empty)) }
                            items(items = movements.take(RECENT_MOVEMENTS_LIMIT), key = { it.id }) { movement ->
                                MovementRow(
                                    movement = movement,
                                    deleting = state.savingNotification,
                                    showDeleteIcon = mail,
                                    onDelete = {
                                        deletingId = movement.id
                                        deletingTitle = movement.title
                                    },
                                )
                            }
                            item { Spacer(Modifier.height(8.dp)) }
                        }
                    }
                }
            }
        }
        if (guiding) {
            HomeGuideOverlay(
                state = state,
                target = guideAction?.bounds ?: guideTargets[state.guideStep],
                onIntent = onIntent,
                permissionStep = !notificationAccessGranted && state.guideStep == 0,
                settingsFailed = settingsFailed,
                action = guideAction,
            )
        }
    }
    deletingId?.let { id ->
        AlertDialog(
            onDismissRequest = { deletingId = null },
            title = { Text(stringResource(R.string.gmail_delete_title)) },
            text = { Text(stringResource(R.string.gmail_delete_message, deletingTitle)) },
            confirmButton = {
                TextButton(enabled = !state.savingNotification, onClick = {
                    onIntent(HomeUiIntent.DeleteMovement(id, mail = mail))
                    deletingId = null
                }) {
                    Text(
                        stringResource(R.string.gmail_delete_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    deletingId = null
                }) { Text(stringResource(R.string.notifications_cancel)) }
            },
        )
    }

}

private const val RECENT_MOVEMENTS_LIMIT = 3
