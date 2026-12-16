package com.devpaul.pagocontrol.features.home.ui.home.components

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.devpaul.pagocontrol.designsystem.PagoCard
import com.devpaul.pagocontrol.features.home.R
import com.devpaul.pagocontrol.features.home.ui.home.HomeUiIntent
import com.devpaul.pagocontrol.features.home.ui.home.HomeUiState
import com.devpaul.pagocontrol.features.home.ui.home.components.model.MonitoredApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationControls(
    state: HomeUiState,
    onIntent: (HomeUiIntent) -> Unit,
    showApps: Boolean,
    onShowAppsChange: (Boolean) -> Unit,
    onAddPositioned: (Rect) -> Unit,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var removalPackage by remember { mutableStateOf<String?>(null) }
    var query by rememberSaveable(showApps) { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<MonitoredApp>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var appsFailed by remember { mutableStateOf(false) }
    var refreshToken by remember { mutableIntStateOf(0) }
    DisposableEffect(owner, context) {
        fun refresh() {
            refreshToken++
        }
        refresh()
        val observer =
            LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh() }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(refreshToken) {
        loading = true
        try {
            apps = withContext(Dispatchers.IO) {
                val manager = context.packageManager
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                manager.queryIntentActivities(intent, 0)
                    .filter { it.activityInfo.packageName != context.packageName && it.activityInfo.packageName != "com.google.android.gm" }
                    .distinctBy { it.activityInfo.packageName }
                    .mapNotNull { info ->
                        val application = info.activityInfo.applicationInfo
                        val label = info.loadLabel(manager).toString()
                        val systemApp = application.flags and
                            (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                        val excludedCategory = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                            application.category in setOf(
                            ApplicationInfo.CATEGORY_GAME, ApplicationInfo.CATEGORY_AUDIO,
                            ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_SOCIAL,
                        )
                        if (!PaymentAppFilter.matches(info.activityInfo.packageName, label, systemApp, excludedCategory)) {
                            return@mapNotNull null
                        }
                        MonitoredApp(
                            packageName = info.activityInfo.packageName,
                            label = label,
                            icon = runCatching {
                                info.loadIcon(manager).toBitmap(width = 96, height = 96)
                                    .asImageBitmap()
                            }.getOrNull(),
                        )
                    }.sortedBy { it.label.lowercase() }
            }
            appsFailed = false
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            appsFailed = true
        } finally {
            loading = false
        }
    }
    val selectedApps = state.notificationSources.map { packageName ->
        apps.find { it.packageName == packageName } ?: MonitoredApp(
            packageName = packageName,
            label = packageName.substringAfterLast('.')
        )
    }
    val appsListState = rememberLazyListState()
    LaunchedEffect(showApps, state.guideStep, selectedApps.size) {
        if (!showApps && state.guideStep == 1) appsListState.scrollToItem(0)
    }
    PagoCard(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .clickable(role = Role.Button) { onShowAppsChange(true) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.notifications_title),
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            Icon(imageVector = Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null)
        }
        LazyRow(state = appsListState, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "add-payment-app") {
                Column(
                    modifier = Modifier.width(72.dp)
                        .onGloballyPositioned { onAddPositioned(it.boundsInRoot()) }
                        .clickable(role = Role.Button) { onShowAppsChange(true) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.padding(12.dp).size(24.dp)
                        )
                    }
                    Text(
                        stringResource(R.string.notifications_add_apps),
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }
            items(items = selectedApps, key = { it.packageName }) { app ->
                Box {
                    Column(
                        modifier = Modifier.width(72.dp)
                            .combinedClickable(
                                role = Role.Button,
                                onClick = { onShowAppsChange(true) },
                                onLongClickLabel = stringResource(R.string.notifications_remove_app),
                                onLongClick = { removalPackage = app.packageName },
                            )
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppIcon(app)
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                    DropdownMenu(
                        expanded = removalPackage == app.packageName,
                        onDismissRequest = { removalPackage = null },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.notifications_remove_app)) },
                            enabled = !state.savingNotification,
                            onClick = {
                                removalPackage = null
                                onIntent(HomeUiIntent.SetNotificationSource(app.packageName, false))
                            },
                        )
                    }
                }
            }
        }
        if (state.notificationError) {
            Text(
                stringResource(R.string.notifications_error),
                color = MaterialTheme.colorScheme.error
            )
            TextButton(onClick = { onIntent(HomeUiIntent.Retry) }) { Text(stringResource(R.string.home_retry), textAlign = TextAlign.Center) }
        }
    }
    if (showApps) ModalBottomSheet(
        onDismissRequest = { onShowAppsChange(false) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetGesturesEnabled = false,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .height(with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } * 0.85f)
                .testTag("payment-app-picker")
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.notifications_choose_apps),
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.notifications_search_apps)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null
                    )
                },
                singleLine = true,
            )
            val filteredApps = apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
            LazyColumn(modifier = Modifier.weight(1f).testTag("payment-app-picker-list")) {
                if (loading) item { CircularProgressIndicator(Modifier.padding(16.dp)) }
                if (appsFailed) item {
                    Text(stringResource(R.string.notifications_apps_error))
                    TextButton(onClick = { refreshToken++ }) { Text(stringResource(R.string.home_retry), textAlign = TextAlign.Center) }
                }
                if (!loading && !appsFailed && filteredApps.isEmpty()) item { Text(stringResource(R.string.notifications_no_apps)) }
                items(items = filteredApps, key = { it.packageName }) { app ->
                    val selected = app.packageName in state.notificationSources
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)
                            .testTag("monitored-app-${app.packageName}")
                            .toggleable(
                                value = selected,
                                enabled = !state.savingNotification,
                                role = Role.Checkbox
                            ) {
                                onIntent(
                                    HomeUiIntent.SetNotificationSource(
                                        packageName = app.packageName,
                                        enabled = it
                                    )
                                )
                            }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AppIcon(app)
                        Text(
                            text = app.label,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Checkbox(
                            checked = selected,
                            onCheckedChange = null,
                            enabled = !state.savingNotification
                        )
                    }
                }
            }
            Text(
                stringResource(R.string.notifications_payment_apps_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.notifications_gmail_separate),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { onShowAppsChange(false) },
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            ) {
                Text(stringResource(R.string.notifications_done), textAlign = TextAlign.Center)
            }
        }
    }
}
