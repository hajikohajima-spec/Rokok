package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.JournalEntry
import com.example.data.JournalEntryType
import com.example.data.WellnessCatalog
import com.example.data.formatShortTime
import kotlin.math.roundToInt

@Composable
fun JournalScreen(
    entries: List<JournalEntry>,
    onEditEntry: (JournalEntry) -> Unit,
    onDeleteEntry: (JournalEntry) -> Unit,
    onQuickAddType: (JournalEntryType) -> Unit
) {
    var selectedFilter by remember { mutableStateOf<JournalEntryType?>(null) }
    val filteredEntries = remember(entries, selectedFilter) {
        if (selectedFilter == null) entries
        else entries.filter { JournalEntryType.fromRaw(it.entryType) == selectedFilter }
    }
    val resistedCount = entries.count {
        JournalEntryType.fromRaw(it.entryType) == JournalEntryType.CRAVING && it.resisted
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Warm Journal Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(28.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_journal_tea),
                    contentDescription = stringResource(R.string.cd_journal_tea),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.65f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Reflect & notice patterns",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "${entries.size} entries · $resistedCount cravings overcome",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Filter chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null },
                    label = { Text("All (${entries.size})") }
                )
                JournalEntryType.entries.forEach { type ->
                    val count = entries.count { JournalEntryType.fromRaw(it.entryType) == type }
                    FilterChip(
                        selected = selectedFilter == type,
                        onClick = { selectedFilter = type },
                        label = { Text("${type.label} ($count)") }
                    )
                }
            }
        }

        if (filteredEntries.isEmpty()) {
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
                            imageVector = Icons.Rounded.Book,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = "Your calm journal awaits",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Logging cravings, triggers, and daily reflections helps you understand habits without judgment.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = false,
                                onClick = { onQuickAddType(JournalEntryType.CRAVING) },
                                label = { Text("+ Craving") }
                            )
                            FilterChip(
                                selected = false,
                                onClick = { onQuickAddType(JournalEntryType.TRIGGER) },
                                label = { Text("+ Trigger") }
                            )
                            FilterChip(
                                selected = false,
                                onClick = { onQuickAddType(JournalEntryType.REFLECTION) },
                                label = { Text("+ Reflection") }
                            )
                        }
                    }
                }
            }
        } else {
            items(filteredEntries, key = { it.id.ifEmpty { it.hashCode().toString() } }) { entry ->
                JournalEntryCard(
                    entry = entry,
                    onEdit = { onEditEntry(entry) },
                    onDelete = { onDeleteEntry(entry) }
                )
            }
        }
    }
}

@Composable
private fun JournalEntryCard(
    entry: JournalEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val type = JournalEntryType.fromRaw(entry.entryType)
    val badgeColor = when (type) {
        JournalEntryType.CRAVING -> MaterialTheme.colorScheme.tertiaryContainer
        JournalEntryType.TRIGGER -> MaterialTheme.colorScheme.secondaryContainer
        JournalEntryType.REFLECTION -> MaterialTheme.colorScheme.primaryContainer
    }
    val onBadgeColor = when (type) {
        JournalEntryType.CRAVING -> MaterialTheme.colorScheme.onTertiaryContainer
        JournalEntryType.TRIGGER -> MaterialTheme.colorScheme.onSecondaryContainer
        JournalEntryType.REFLECTION -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val icon = when (type) {
        JournalEntryType.CRAVING -> Icons.Rounded.Spa
        JournalEntryType.TRIGGER -> Icons.Rounded.WarningAmber
        JournalEntryType.REFLECTION -> Icons.Rounded.Psychology
    }

    val tsMillis = entry.createdAt?.toDate()?.time ?: System.currentTimeMillis()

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
                Surface(shape = CircleShape, color = badgeColor) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = onBadgeColor, modifier = Modifier.size(14.dp))
                        Text(type.label, style = MaterialTheme.typography.labelSmall, color = onBadgeColor)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.edit),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = formatShortTime(tsMillis),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (entry.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = entry.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!entry.triggerTag.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = entry.triggerTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (!entry.mood.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = entry.mood,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (type == JournalEntryType.CRAVING && entry.resisted) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Resisted",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                if (entry.intensity > 0L) {
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Intensity ${entry.intensity}/5",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JournalEditorSheet(
    initialEntry: JournalEntry?,
    defaultType: JournalEntryType,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        type: JournalEntryType,
        title: String,
        notes: String,
        triggerTag: String?,
        mood: String?,
        intensity: Int,
        resisted: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var entryType by remember {
        mutableStateOf(
            if (initialEntry != null) JournalEntryType.fromRaw(initialEntry.entryType) else defaultType
        )
    }
    var title by remember { mutableStateOf(initialEntry?.title ?: "") }
    var notes by remember { mutableStateOf(initialEntry?.notes ?: "") }
    var selectedTrigger by remember { mutableStateOf(initialEntry?.triggerTag ?: "Stress") }
    var selectedMood by remember { mutableStateOf(initialEntry?.mood ?: "Calm") }
    var intensity by remember { mutableIntStateOf((initialEntry?.intensity ?: if (defaultType == JournalEntryType.REFLECTION) 0L else 3L).toInt()) }
    var resisted by remember { mutableStateOf(initialEntry?.resisted ?: true) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialEntry == null) "New journal entry" else "Edit entry",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JournalEntryType.entries.forEach { type ->
                    FilterChip(
                        selected = entryType == type,
                        onClick = {
                            entryType = type
                            if (type == JournalEntryType.REFLECTION) intensity = 0
                            else if (intensity == 0) intensity = 3
                        },
                        label = { Text(type.label) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("Headline") },
                placeholder = {
                    Text(
                        when (entryType) {
                            JournalEntryType.CRAVING -> "e.g., Sudden afternoon urge"
                            JournalEntryType.TRIGGER -> "e.g., Walking past smokers"
                            JournalEntryType.REFLECTION -> "e.g., Proud of my clear morning"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_title_input")
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 2000) notes = it },
                label = { Text("What happened & what helped?") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_notes_input")
            )

            if (entryType != JournalEntryType.REFLECTION) {
                Column {
                    Text(
                        text = "Trigger tag",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        WellnessCatalog.triggers.forEach { tag ->
                            FilterChip(
                                selected = selectedTrigger == tag,
                                onClick = { selectedTrigger = tag },
                                label = { Text(tag) }
                            )
                        }
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Intensity",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "$intensity / 5",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Slider(
                        value = intensity.toFloat(),
                        onValueChange = { intensity = it.roundToInt().coerceIn(1, 5) },
                        valueRange = 1f..5f,
                        steps = 3
                    )
                }
            }

            if (entryType == JournalEntryType.CRAVING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "I rode out this craving",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Celebrate every urge you pause through",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(checked = resisted, onCheckedChange = { resisted = it })
                }
            }

            Column {
                Text(
                    text = "Mood",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    WellnessCatalog.moods.forEach { mood ->
                        FilterChip(
                            selected = selectedMood == mood,
                            onClick = { selectedMood = mood },
                            label = { Text(mood) }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        entryType,
                        title.ifBlank { entryType.label },
                        notes,
                        if (entryType == JournalEntryType.REFLECTION) null else selectedTrigger,
                        selectedMood,
                        if (entryType == JournalEntryType.REFLECTION) 0 else intensity,
                        resisted
                    )
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_journal_button"),
                shape = MaterialTheme.shapes.large
            ) {
                Text(if (isSaving) "Saving..." else stringResource(R.string.save))
            }
        }
    }
}
