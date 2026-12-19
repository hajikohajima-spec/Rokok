package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PackTracker
import com.example.data.UserProfile
import com.example.data.WellnessCatalog
import com.example.data.cigarettesAvoided
import com.example.data.dailyCost
import com.example.data.daysSmokeFree
import com.example.data.formatCurrency
import com.example.data.formatFriendlyDate
import com.example.data.moneySaved
import com.example.data.packsAvoided
import com.example.ui.components.RecoveryRingGauge
import java.util.Locale

@Composable
fun PackTrackerScreen(
    packs: List<PackTracker>,
    profile: UserProfile?,
    nowMillis: Long,
    onAddPack: () -> Unit,
    onEditPack: (PackTracker) -> Unit,
    onDeletePack: (PackTracker) -> Unit
) {
    val activePacks = remember(packs) { packs.filter { it.active } }
    val primaryCurrency = activePacks.firstOrNull()?.currencyCode ?: profile?.currencyCode ?: "USD"
    val totalSaved = remember(activePacks, nowMillis) {
        activePacks.sumOf { it.moneySaved(nowMillis) }
    }
    val totalDailyRate = remember(activePacks) { activePacks.sumOf { it.dailyCost() } }
    val totalPacksAvoided = remember(activePacks, nowMillis) {
        activePacks.sumOf { it.packsAvoided(nowMillis) }
    }
    val maxDaysFree = remember(activePacks, nowMillis) {
        activePacks.maxOfOrNull { it.daysSmokeFree(nowMillis) } ?: 0.0
    }
    val nextGoal = WellnessCatalog.savingsGoals.firstOrNull { totalSaved < it.amount }
        ?: WellnessCatalog.savingsGoals.last()
    val goalProgress = (totalSaved / nextGoal.amount).toFloat().coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Total Financial Savings Hero
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    )
                    .padding(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "TOTAL FINANCIAL SAVINGS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                    Text(
                        text = formatCurrency(totalSaved, primaryCurrency),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SavingsMiniStat(
                            label = "Smoke-free",
                            value = "${maxDaysFree.toInt()}d",
                            modifier = Modifier.weight(1f)
                        )
                        SavingsMiniStat(
                            label = "Packs avoided",
                            value = String.format(Locale.getDefault(), "%.1f", totalPacksAvoided),
                            modifier = Modifier.weight(1f)
                        )
                        SavingsMiniStat(
                            label = "Per month",
                            value = formatCurrency(totalDailyRate * 30.0, primaryCurrency),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (totalDailyRate > 0.0) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Projected yearly savings: ${formatCurrency(totalDailyRate * 365.0, primaryCurrency)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Next Reward Milestone
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Next treat: ${nextGoal.label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Text(
                            text = "${(goalProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { goalProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.tertiary,
                        trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${formatCurrency(totalSaved, primaryCurrency)} of ${formatCurrency(nextGoal.amount, primaryCurrency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }

        if (packs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = "Add your first pack tracker",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Enter your usual brand, price per pack, and daily habit to visualize exact money saved and days smoke-free.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onAddPack,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Add pack tracker")
                        }
                    }
                }
            }
        } else {
            items(packs, key = { it.id.ifEmpty { it.hashCode().toString() } }) { pack ->
                PackTrackerCard(
                    pack = pack,
                    nowMillis = nowMillis,
                    onEdit = { onEditPack(pack) },
                    onDelete = { onDeletePack(pack) }
                )
            }
        }
    }
}

@Composable
private fun SavingsMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PackTrackerCard(
    pack: PackTracker,
    nowMillis: Long,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val saved = pack.moneySaved(nowMillis)
    val days = pack.daysSmokeFree(nowMillis)
    val packsAvoided = pack.packsAvoided(nowMillis)
    val cigsAvoided = pack.cigarettesAvoided(nowMillis)
    val nextPackGoal = ((saved / 100.0).toInt() + 1) * 100.0
    val progress = ((saved % 100.0) / 100.0).toFloat().coerceIn(0.03f, 1f)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = pack.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!pack.active) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "Paused",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${formatCurrency(pack.pricePerPack, pack.currencyCode)}/pack · ${pack.cigsPerPack} cigs · Since ${formatFriendlyDate(pack.startDateMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.edit),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.delete),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                RecoveryRingGauge(
                    progress = progress,
                    modifier = Modifier.size(86.dp),
                    strokeWidth = 9.dp,
                    accentStart = MaterialTheme.colorScheme.primary,
                    accentEnd = MaterialTheme.colorScheme.tertiary
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${days.toInt()}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "days",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatCurrency(saved, pack.currencyCode),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${String.format(Locale.getDefault(), "%.1f", packsAvoided)} packs · $cigsAvoided cigarettes avoided",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Saving ${formatCurrency(pack.dailyCost(), pack.currencyCode)}/day (${formatCurrency(pack.dailyCost() * 30.0, pack.currencyCode)}/mo)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = "Next milestone: ${formatCurrency(nextPackGoal, pack.currencyCode)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackTrackerEditorSheet(
    initialPack: PackTracker?,
    defaultProfile: UserProfile?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        pricePerPack: Double,
        cigsPerPack: Long,
        cigsPerDayBefore: Long,
        currencyCode: String,
        startDateMillis: Long,
        active: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initialPack?.name ?: "") }
    var priceText by remember {
        mutableStateOf(
            String.format(Locale.US, "%.2f", initialPack?.pricePerPack ?: defaultProfile?.pricePerPack ?: 10.0)
        )
    }
    var cigsPerPackText by remember {
        mutableStateOf((initialPack?.cigsPerPack ?: defaultProfile?.cigsPerPack ?: 20L).toString())
    }
    var cigsPerDayText by remember {
        mutableStateOf((initialPack?.cigsPerDayBefore ?: defaultProfile?.baselineCigsPerDay ?: 15L).toString())
    }
    var currency by remember {
        mutableStateOf(initialPack?.currencyCode ?: defaultProfile?.currencyCode ?: "USD")
    }
    var startDateMillis by remember {
        mutableLongStateOf(initialPack?.startDateMillis ?: defaultProfile?.quitDateMillis ?: System.currentTimeMillis())
    }
    var active by remember { mutableStateOf(initialPack?.active ?: true) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedPrice = priceText.toDoubleOrNull()?.coerceIn(0.01, 500.0) ?: 10.0
    val parsedPackSize = cigsPerPackText.toLongOrNull()?.coerceIn(1L, 100L) ?: 20L
    val parsedPerDay = cigsPerDayText.toLongOrNull()?.coerceIn(1L, 200L) ?: 15L
    val estDaily = (parsedPerDay.toDouble() / parsedPackSize.toDouble()) * parsedPrice

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = startDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { startDateMillis = it }
                        showDatePicker = false
                    }
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialPack == null) "Add pack tracker" else "Edit pack tracker",
                    style = MaterialTheme.typography.headlineMedium
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 80) name = it },
                label = { Text("Pack name or brand") },
                placeholder = { Text("e.g., Daily Pack") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pack_name_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Price per pack") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pack_price_input")
                )
                OutlinedTextField(
                    value = cigsPerPackText,
                    onValueChange = { cigsPerPackText = it.filter(Char::isDigit) },
                    label = { Text("Cigs / pack") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = cigsPerDayText,
                onValueChange = { cigsPerDayText = it.filter(Char::isDigit) },
                label = { Text("Cigarettes smoked per day before quitting") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Currency", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WellnessCatalog.currencies.forEach { code ->
                    FilterChip(
                        selected = currency == code,
                        onClick = { currency = code },
                        label = { Text(code) }
                    )
                }
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Start date: ${formatFriendlyDate(startDateMillis)}")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Count toward total savings", style = MaterialTheme.typography.titleSmall)
                Switch(checked = active, onCheckedChange = { active = it })
            }

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Saves ${formatCurrency(estDaily, currency)}/day · ${formatCurrency(estDaily * 30, currency)}/month · ${formatCurrency(estDaily * 365, currency)}/year",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Button(
                onClick = {
                    onSave(
                        name.ifBlank { "My Pack" },
                        parsedPrice,
                        parsedPackSize,
                        parsedPerDay,
                        currency,
                        startDateMillis,
                        active
                    )
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_pack_button"),
                shape = MaterialTheme.shapes.large
            ) {
                Text(if (isSaving) "Saving..." else stringResource(R.string.save))
            }
        }
    }
}
