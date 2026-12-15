package com.devpaul.pagocontrol.features.home.ui.home.components

import com.devpaul.pagocontrol.features.home.ui.home.util.ChartMovementFilter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.devpaul.pagocontrol.designsystem.PagoMonthSelector
import com.devpaul.pagocontrol.designsystem.PagoMonthDialog
import java.time.YearMonth
import java.time.Instant
import java.time.ZoneId
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devpaul.pagocontrol.features.home.R
import com.devpaul.pagocontrol.features.home.domain.entity.Movement

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllMovementsScreen(
    movements: List<Movement>,
    mail: Boolean,
    saving: Boolean,
    onDelete: (Movement) -> Unit,
    onBack: () -> Unit,
    filter: ChartMovementFilter? = null,
    onClearFilter: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    var selectedMonth by rememberSaveable { mutableStateOf((filter?.start?.let(YearMonth::from) ?: YearMonth.now()).toString()) }
    var showMonthPicker by rememberSaveable { mutableStateOf(false) }
    val month = YearMonth.parse(selectedMonth)
    val zone = ZoneId.systemDefault()
    val monthMovements = movements.filter {
        YearMonth.from(Instant.ofEpochMilli(it.postedAt).atZone(zone)) == month
    }
    val visible = (filter?.apply(monthMovements) ?: monthMovements).sortedByDescending { it.postedAt }
    if (showMonthPicker) PagoMonthDialog(
        selected = month,
        onDismiss = { showMonthPicker = false },
        onSelect = {
            selectedMonth = it.toString()
            showMonthPicker = false
            onClearFilter()
        },
    )
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (mail) R.string.gmail_all_transactions else R.string.home_all_payments))
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.gmail_review_back))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    PagoMonthSelector(month = month, onClick = { showMonthPicker = true })
                }
                if (filter != null) item {
                    MovementFilterSummaryCard(
                        filter = filter,
                        amountCents = visible.sumOf { it.amountCents },
                        count = visible.size,
                        onClearFilter = onClearFilter,
                    )
                }
                if (visible.isEmpty()) item {
                    Text(stringResource(if (mail) R.string.gmail_empty else R.string.home_empty))
                }
                items(visible, key = { it.id }) { movement ->
                    MovementRow(
                        movement = movement,
                        deleting = saving,
                        showDeleteIcon = mail,
                        onDelete = { onDelete(movement) },
                    )
                }
            }
        }
    }
}
