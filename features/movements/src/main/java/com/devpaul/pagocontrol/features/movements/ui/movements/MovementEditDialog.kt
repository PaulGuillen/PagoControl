package com.devpaul.pagocontrol.features.movements.ui.movements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

@Composable
internal fun MovementEditDialog(
    movement: HistoryMovement,
    saving: Boolean,
    saveError: Boolean,
    onIntent: (MovementsUiIntent) -> Unit,
) {
    var description by rememberSaveable(movement.id) { mutableStateOf(movement.title) }
    var amount by rememberSaveable(movement.id) { mutableStateOf(BigDecimal.valueOf(abs(movement.amountCents), 2).toPlainString()) }
    var date by rememberSaveable(movement.id) { mutableStateOf(movement.date.toString()) }
    var income by rememberSaveable(movement.id) { mutableStateOf(movement.amountCents > 0) }
    val cents = runCatching { BigDecimal(amount.replace(',', '.')).movePointRight(2).longValueExact() }.getOrNull()
    val timestamp = runCatching { LocalDate.parse(date).atTime(movement.time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }.getOrNull()
    val valid = description.isNotBlank() && description.length <= 200 && cents != null && cents in 1..99_999_999_999L && timestamp != null && timestamp >= 0
    AlertDialog(
        onDismissRequest = { if (!saving) onIntent(MovementsUiIntent.Dismiss) },
        title = { Text(if (movement.excluded) "Movimiento excluido" else "Corregir movimiento") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (movement.corrected) Text("Corregido por ti")
                OutlinedTextField(description, { description = it }, label = { Text("Descripción") }, enabled = !saving && !movement.excluded)
                OutlinedTextField(amount, { amount = it }, label = { Text("Importe (S/)") }, singleLine = true, enabled = !saving && !movement.excluded)
                OutlinedTextField(date, { date = it }, label = { Text("Fecha (AAAA-MM-DD)") }, singleLine = true, enabled = !saving && !movement.excluded)
                FilterChip(selected = income, onClick = { income = !income }, enabled = !saving && !movement.excluded, label = { Text(if (income) "Ingreso · cambiar a gasto" else "Gasto · cambiar a ingreso", textAlign = TextAlign.Center) })
                Text("Notificación original", style = MaterialTheme.typography.titleSmall)
                Text(movement.notificationTitle)
                Text(movement.notificationText)
                if (saveError) Text("No se pudo guardar. Inténtalo de nuevo.", color = MaterialTheme.colorScheme.error)
                TextButton(enabled = !saving, onClick = { onIntent(MovementsUiIntent.Exclude(movement.id, !movement.excluded)) }) {
                    Text(if (movement.excluded) "Restaurar movimiento" else "Excluir de los totales", textAlign = TextAlign.Center)
                }
            }
        },
        confirmButton = {
            if (!movement.excluded) TextButton(enabled = valid && !saving, onClick = {
                onIntent(MovementsUiIntent.Save(movement.id, description, requireNotNull(cents) * if (income) 1 else -1, requireNotNull(timestamp)))
            }) { Text(if (saving) "Guardando…" else "Guardar", textAlign = TextAlign.Center) }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = { onIntent(MovementsUiIntent.Dismiss) }) { Text("Cerrar", textAlign = TextAlign.Center) } },
    )
}
