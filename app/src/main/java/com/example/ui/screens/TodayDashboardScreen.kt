package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.data.AppPreferences
import com.example.data.DailyLog
import com.example.data.HealthMilestone
import com.example.data.PackTracker
import com.example.data.UserProfile
import com.example.data.WellnessCatalog
import com.example.data.dailyCost
import com.example.data.formatCurrency
import com.example.data.formatDurationShort
import com.example.data.last7DateKeys
import com.example.data.moneySaved
import com.example.data.todayDateKey
import com.example.ui.components.DayBarPoint
import com.example.ui.components.RecoveryRingGauge
import com.example.ui.components.SevenDayUsageChart
import java.util.Calendar
import kotlin.math.max

@Composable
fun TodayDashboardScreen(
    profile: UserProfile?,
    dailyLogs: List<DailyLog>,
    packs: List<PackTracker>,
    preferences: AppPreferences,
    nowMillis: Long,
    onIncrementCigs: () -> Unit,
    onDecrementCigs: () -> Unit,
    onCravingResisted: () -> Unit,
    onOpenBreathing: () -> Unit,
    onEditQuitPlan: () -> Unit,
    onNavigateHealth: () -> Unit,
    onNavigatePacks: () -> Unit,
    onOpenJournalNew: () -> Unit,
    onOpenReminders: () -> Unit,
    onCelebrateMilestone: (HealthMilestone) -> Unit
) {
    val todayKey = todayDateKey()
    val todayLog = dailyLogs.firstOrNull { it.dateKey == todayKey }
    val cigsToday = todayLog?.cigarettesSmoked ?: 0L
    val cravingsToday = todayLog?.cravingsResisted ?: 0L
    val dailyGoal = profile?.dailyGoalCigs ?: 0L

    val quitMillis = profile?.quitDateMillis ?: nowMillis
    val elapsedMillis = max(0L, nowMillis - quitMillis)
    val daysFreeInt = (elapsedMillis / (24L * 3600L * 1000L)).toInt()
    val hoursPart = ((elapsedMillis % (24L * 3600L * 1000L)) / (3600L * 1000L)).toInt()
    val minsPart = ((elapsedMillis % (3600L * 1000L)) / 60_000L).toInt()

    val currencyCode = packs.firstOrNull { it.active }?.currencyCode ?: profile?.currencyCode ?: "USD"
    val totalSaved = remember(packs, profile, nowMillis) {
        val activePacks = packs.filter { it.active }
        if (activePacks.isNotEmpty()) {
            activePacks.sumOf { it.moneySaved(nowMillis) }
        } else {
            val days = elapsedMillis.toDouble() / (24.0 * 3600.0 * 1000.0)
            val baseCigs = (profile?.baselineCigsPerDay ?: 15L).toDouble()
            val packSize = max(1L, profile?.cigsPerPack ?: 20L).toDouble()
            val price = profile?.pricePerPack ?: 10.0
            days * (baseCigs / packSize) * price
        }
    }
    val dailyCostSaved = remember(packs, profile) {
        val activePacks = packs.filter { it.active }
        if (activePacks.isNotEmpty()) activePacks.sumOf { it.dailyCost() }
        else ((profile?.baselineCigsPerDay ?: 15L).toDouble() / max(1L, profile?.cigsPerPack ?: 20L).toDouble()) * (profile?.pricePerPack ?: 10.0)
    }
    val totalCigsAvoided = remember(packs, profile, nowMillis) {
        val activePacks = packs.filter { it.active }
        if (activePacks.isNotEmpty()) {
            activePacks.sumOf {
                val d = max(0.0, (nowMillis - it.startDateMillis).toDouble() / (24.0 * 3600.0 * 1000.0))
                (d * it.cigsPerDayBefore).toLong()
            }
        } else {
            val d = elapsedMillis.toDouble() / (24.0 * 3600.0 * 1000.0)
            (d * (profile?.baselineCigsPerDay ?: 15L)).toLong()
        }
    }

    val nextMilestone = WellnessCatalog.healthMilestones.firstOrNull { elapsedMillis < it.durationMillis }
        ?: WellnessCatalog.healthMilestones.last()
    val prevMilestone = WellnessCatalog.healthMilestones.lastOrNull { elapsedMillis >= it.durationMillis }
    val nextProgress = (elapsedMillis.toFloat() / nextMilestone.durationMillis.toFloat()).coerceIn(0f, 1f)

    val dayPoints = remember(dailyLogs) {
        val byKey = dailyLogs.associateBy { it.dateKey }
        last7DateKeys().map { key ->
            val log = byKey[key]
            DayBarPoint(key, log?.cigarettesSmoked ?: 0L, log?.cravingsResisted ?: 0L)
        }
    }

    val dailyAdvice = remember {
        val idx = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % WellnessCatalog.adviceList.size
        WellnessCatalog.adviceList[idx]
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Smoke-Free Horizon Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(RoundedCornerShape(28.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_morning),
                    contentDescription = stringResource(R.string.cd_hero_morning),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.08f),
                                    Color.Black.copy(alpha = 0.62f)
                                )
                            )
                        )
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .clickable(onClick = onEditQuitPlan)
                        .testTag("edit_quit_plan_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Edit plan",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp)
                ) {
                    Text(
                        text = "SMOKE-FREE JOURNEY",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "$daysFreeInt",
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White
                        )
                        Text(
                            text = if (daysFreeInt == 1) "day" else "days",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Text(
                            text = "${hoursPart}h ${minsPart}m",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.86f),
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                    Text(
                        text = "$totalCigsAvoided cigarettes avoided so far",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // 2. Quick Stat Row: Money Saved & Daily Cravings Resisted
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onNavigatePacks)
                        .testTag("dashboard_savings_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = formatCurrency(totalSaved, currencyCode),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "Saved · ${formatCurrency(dailyCostSaved, currencyCode)}/day",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.82f)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenBreathing)
                        .testTag("dashboard_calm_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.SelfImprovement,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "$cravingsToday",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Cravings resisted today",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f)
                        )
                    }
                }
            }
        }

        // 3. Daily Cigarette Usage Tracker + 7-Day Chart
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Today's usage",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (dailyGoal == 0L) "Goal: Smoke-free day" else "Daily limit: $dailyGoal cigarettes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = when {
                                cigsToday == 0L -> MaterialTheme.colorScheme.primaryContainer
                                cigsToday <= dailyGoal -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.errorContainer
                            },
                            shape = CircleShape
                        ) {
                            Text(
                                text = when {
                                    cigsToday == 0L -> "Smoke-free"
                                    cigsToday <= dailyGoal -> "On track"
                                    else -> "Keep going"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    cigsToday == 0L -> MaterialTheme.colorScheme.onPrimaryContainer
                                    cigsToday <= dailyGoal -> MaterialTheme.colorScheme.onTertiaryContainer
                                    else -> MaterialTheme.colorScheme.onErrorContainer
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FilledTonalIconButton(
                            onClick = onDecrementCigs,
                            enabled = cigsToday > 0L,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("decrement_cig_button"),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.cd_remove_cigarette)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$cigsToday",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (cigsToday == 1L) "cigarette logged" else "cigarettes logged",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        FilledTonalIconButton(
                            onClick = onIncrementCigs,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("increment_cig_button"),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_add_cigarette),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onCravingResisted,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("resisted_craving_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Rounded.Spa, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Resisted craving", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenBreathing,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_breathing_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Rounded.Air, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Breathe calm", maxLines = 1)
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Last 7 days",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SevenDayUsageChart(points = dayPoints, dailyGoal = dailyGoal)
                }
            }
        }

        // 4. Next Health Milestone Progress Ring
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateHealth)
                    .testTag("next_milestone_card")
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RecoveryRingGauge(
                        progress = nextProgress,
                        modifier = Modifier.size(84.dp),
                        strokeWidth = 9.dp
                    ) {
                        Text(
                            text = "${(nextProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NEXT HEALTH MILESTONE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = nextMilestone.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${nextMilestone.timeframeLabel} · ${
                                if (elapsedMillis >= nextMilestone.durationMillis) "Reached!"
                                else "${formatDurationShort(nextMilestone.durationMillis - elapsedMillis)} remaining"
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { nextProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 5. Latest unlocked milestone celebration banner
        if (prevMilestone != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCelebrateMilestone(prevMilestone) }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Milestone achieved: ${prevMilestone.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Tap to celebrate your ${prevMilestone.timeframeLabel} win",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }

        // 6. Supportive Daily Health Advice + Journal Prompt
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "DAILY ENCOURAGEMENT · ${dailyAdvice.category.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = dailyAdvice.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = dailyAdvice.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Try this: ${dailyAdvice.actionStep}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = onOpenJournalNew,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Write a reflection")
                    }
                }
            }
        }

        // 7. Gentle Daily Push Reminder Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenReminders)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (preferences.reminderEnabled) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (preferences.reminderEnabled) Icons.Rounded.NotificationsActive
                                else Icons.Rounded.NotificationsOff,
                                contentDescription = null,
                                tint = if (preferences.reminderEnabled) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (preferences.reminderEnabled) "Daily reminder active" else "Daily push reminders",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (preferences.reminderEnabled) {
                                String.format(
                                    "Scheduled around %02d:%02d daily",
                                    preferences.reminderHour,
                                    preferences.reminderMinute
                                )
                            } else {
                                "Set a calm daily check-in notification"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onOpenReminders,
                        colors = ButtonDefaults.textButtonColors(),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(if (preferences.reminderEnabled) "Manage" else "Set up")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
