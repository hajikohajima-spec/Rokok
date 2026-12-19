package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Currency
import java.util.Date
import java.util.Locale
import kotlin.math.max

enum class JournalEntryType(val label: String) {
    CRAVING("Craving"),
    TRIGGER("Trigger"),
    REFLECTION("Reflection");

    companion object {
        fun fromRaw(raw: String?): JournalEntryType =
            entries.firstOrNull { it.name == raw } ?: REFLECTION
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val quitDateMillis: Long = System.currentTimeMillis(),
    val dailyGoalCigs: Long = 0L,
    val baselineCigsPerDay: Long = 15L,
    val pricePerPack: Double = 10.0,
    val cigsPerPack: Long = 20L,
    val currencyCode: String = "USD",
    val celebratedMilestones: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = todayDateKey(),
    val cigarettesSmoked: Long = 0L,
    val cravingsResisted: Long = 0L,
    val goalCigs: Long = 0L,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entryType: String = JournalEntryType.REFLECTION.name,
    val title: String = "",
    val notes: String = "",
    val triggerTag: String? = null,
    val mood: String? = null,
    val intensity: Long = 0L,
    val resisted: Boolean = true,
    val dateKey: String = todayDateKey(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PackTracker(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val pricePerPack: Double = 10.0,
    val cigsPerPack: Long = 20L,
    val cigsPerDayBefore: Long = 20L,
    val currencyCode: String = "USD",
    val startDateMillis: Long = System.currentTimeMillis(),
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class HealthMilestone(
    val id: String,
    val title: String,
    val timeframeLabel: String,
    val durationMillis: Long,
    val category: String,
    val summary: String,
    val encouragement: String
)

data class HealthAdvice(
    val id: String,
    val category: String,
    val title: String,
    val body: String,
    val actionStep: String
)

data class SavingsGoal(
    val label: String,
    val amount: Double
)

object WellnessCatalog {
    val triggers = listOf(
        "Morning Coffee",
        "Stress",
        "After Meal",
        "Work Break",
        "Driving",
        "Social",
        "Boredom",
        "Late Night"
    )

    val moods = listOf(
        "Calm",
        "Proud",
        "Hopeful",
        "Anxious",
        "Restless",
        "Tired"
    )

    val currencies = listOf("USD", "EUR", "GBP", "CAD", "AUD", "JPY")

    val savingsGoals = listOf(
        SavingsGoal("Artisan coffee & pastry", 15.0),
        SavingsGoal("Relaxing dinner out", 60.0),
        SavingsGoal("Wellness massage", 120.0),
        SavingsGoal("Weekend getaway", 320.0),
        SavingsGoal("New bike or gear", 650.0),
        SavingsGoal("Dream vacation fund", 1500.0)
    )

    val healthMilestones = listOf(
        HealthMilestone(
            id = "m_20m",
            title = "Heart Rate Settles",
            timeframeLabel = "20 minutes",
            durationMillis = 20L * 60L * 1000L,
            category = "Heart",
            summary = "Your heart rate and blood pressure begin to drop back toward calmer resting levels.",
            encouragement = "Your body starts thanking you almost immediately after your last cigarette."
        ),
        HealthMilestone(
            id = "m_8h",
            title = "Oxygen Rebounds",
            timeframeLabel = "8 hours",
            durationMillis = 8L * 3600L * 1000L,
            category = "Blood",
            summary = "Carbon monoxide levels drop by half and oxygen in your bloodstream rises toward normal.",
            encouragement = "Fresh oxygen is already nourishing your muscles, skin, and mind."
        ),
        HealthMilestone(
            id = "m_24h",
            title = "Clearer Airwaves",
            timeframeLabel = "24 hours",
            durationMillis = 24L * 3600L * 1000L,
            category = "Lungs",
            summary = "Your lungs start clearing out mucus and leftover smoke debris from the airways.",
            encouragement = "One full day complete—every hour past this builds deeper momentum."
        ),
        HealthMilestone(
            id = "m_48h",
            title = "Taste & Smell Awaken",
            timeframeLabel = "48 hours",
            durationMillis = 48L * 3600L * 1000L,
            category = "Senses",
            summary = "Nicotine has cleared your system and nerve endings begin to regrow, sharpening flavor and scent.",
            encouragement = "Notice the aroma of morning tea, fresh air, or your favorite meal today."
        ),
        HealthMilestone(
            id = "m_72h",
            title = "Easier Breathing",
            timeframeLabel = "72 hours",
            durationMillis = 72L * 3600L * 1000L,
            category = "Lungs",
            summary = "Bronchial tubes relax, opening up your airways so breathing feels deeper and steadier.",
            encouragement = "Physical withdrawal peaks around day three—getting here is a huge victory."
        ),
        HealthMilestone(
            id = "m_2w",
            title = "Circulation Flows",
            timeframeLabel = "2 weeks",
            durationMillis = 14L * 24L * 3600L * 1000L,
            category = "Heart",
            summary = "Blood flow improves noticeably across your body, making walks and exercise feel lighter.",
            encouragement = "Two weeks of calm choices are turning into a lasting new rhythm."
        ),
        HealthMilestone(
            id = "m_1m",
            title = "Lungs Self-Clean",
            timeframeLabel = "1 month",
            durationMillis = 30L * 24L * 3600L * 1000L,
            category = "Lungs",
            summary = "Tiny hair-like cilia recover and sweep out dust and toxins more effectively, reducing coughing.",
            encouragement = "A full month smoke-free! Celebrate how far your stamina and clarity have come."
        ),
        HealthMilestone(
            id = "m_3m",
            title = "Lung Capacity Rises",
            timeframeLabel = "3 months",
            durationMillis = 90L * 24L * 3600L * 1000L,
            category = "Lungs",
            summary = "Lung function can increase up to 30%, giving you fuller energy for everyday life.",
            encouragement = "Three months is true transformation—your breath belongs to you again."
        ),
        HealthMilestone(
            id = "m_1y",
            title = "Heart Risk Halved",
            timeframeLabel = "1 year",
            durationMillis = 365L * 24L * 3600L * 1000L,
            category = "Heart",
            summary = "Your added risk of coronary heart disease drops to about half that of a smoker.",
            encouragement = "A whole year of freedom—every season met with clearer air and strength."
        ),
        HealthMilestone(
            id = "m_5y",
            title = "Long-Term Resilience",
            timeframeLabel = "5 years",
            durationMillis = 5L * 365L * 24L * 3600L * 1000L,
            category = "Vitality",
            summary = "Blood vessels widen and long-term risk of stroke drops dramatically toward non-smoker levels.",
            encouragement = "Five years of investing in your future health and peace of mind."
        )
    )

    val adviceList = listOf(
        HealthAdvice(
            id = "a1",
            category = "Cravings",
            title = "Ride the 5-Minute Wave",
            body = "Most intense nicotine cravings peak and fade within 3 to 5 minutes—whether you smoke or not.",
            actionStep = "Pause, open the breathing ring, and sip cool water until the wave passes."
        ),
        HealthAdvice(
            id = "a2",
            category = "Cravings",
            title = "Use the 4 D's",
            body = "When an urge surprises you, step through four gentle anchors: Delay, Deep breathe, Drink water, Do something else.",
            actionStep = "Delay your decision by 10 minutes and switch rooms or stretch."
        ),
        HealthAdvice(
            id = "a3",
            category = "Mindset",
            title = "Progress Over Perfection",
            body = "A slip does not erase the healthy hours, insights, or money you have already earned.",
            actionStep = "Log what triggered the moment in your journal with curiosity, not guilt."
        ),
        HealthAdvice(
            id = "a4",
            category = "Nutrition",
            title = "Keep Hands & Mouth Busy",
            body = "Crunchy snacks like crisp apples, carrots, or herbal mints soothe the familiar hand-to-mouth habit.",
            actionStep = "Keep a glass bottle of water or sugar-free cinnamon gum near your desk."
        ),
        HealthAdvice(
            id = "a5",
            category = "Sleep",
            title = "Wind Down Without Nicotine",
            body = "Nicotine is a stimulant that fragments deep sleep. Even in week one, evening restlessness is temporary healing.",
            actionStep = "Swap late-night cravings for warm chamomile tea and three slow exhales."
        ),
        HealthAdvice(
            id = "a6",
            category = "Mindset",
            title = "Rewire Familiar Routines",
            body = "Coffee, driving, and work breaks become paired with smoking cues. Slightly changing the ritual breaks the loop.",
            actionStep = "Try sitting in a different chair for your morning drink for the next 7 days."
        ),
        HealthAdvice(
            id = "a7",
            category = "Nutrition",
            title = "Steady Blood Sugar",
            body = "Low blood sugar mimics withdrawal irritability. Balanced meals with protein and fiber calm your nervous system.",
            actionStep = "Add nuts, yogurt, or fruit between meals during your first two weeks."
        ),
        HealthAdvice(
            id = "a8",
            category = "Sleep",
            title = "Morning Sunlight Boost",
            body = "Stepping outside for 5 minutes of morning daylight naturally steadies mood and boosts focus without nicotine.",
            actionStep = "Take 5 slow breaths outdoors right after waking."
        )
    )
}

fun todayDateKey(): String = dateKeyForMillis(System.currentTimeMillis())

fun dateKeyForMillis(millis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(Date(millis))
}

fun last7DateKeys(): List<String> {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -6)
    return (0..6).map { offset ->
        val key = dateKeyForMillis(cal.timeInMillis)
        cal.add(Calendar.DAY_OF_YEAR, 1)
        key
    }
}

fun shortDayLabel(dateKey: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = parser.parse(dateKey) ?: return dateKey.takeLast(2)
        SimpleDateFormat("EEE", Locale.getDefault()).format(date).take(3)
    } catch (_: Exception) {
        dateKey.takeLast(2)
    }
}

fun formatFriendlyDate(millis: Long): String =
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(millis))

fun formatShortTime(millis: Long): String =
    SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(Date(millis))

fun formatCurrency(amount: Double, currencyCode: String): String {
    return try {
        val nf = NumberFormat.getCurrencyInstance(Locale.getDefault())
        nf.currency = Currency.getInstance(currencyCode)
        nf.maximumFractionDigits = if (currencyCode == "JPY") 0 else 2
        nf.minimumFractionDigits = if (currencyCode == "JPY") 0 else 2
        nf.format(max(0.0, amount))
    } catch (_: Exception) {
        String.format(Locale.getDefault(), "$%.2f", max(0.0, amount))
    }
}

fun formatOneDecimal(value: Double): String =
    String.format(Locale.getDefault(), "%.1f", max(0.0, value))

fun formatDurationShort(millis: Long): String {
    val totalMinutes = max(0L, millis / 60_000L)
    val days = totalMinutes / (60 * 24)
    val hours = (totalMinutes % (60 * 24)) / 60
    val mins = totalMinutes % 60
    return when {
        days >= 365 -> "${days / 365}y ${(days % 365) / 30}mo"
        days >= 1 -> "${days}d ${hours}h"
        hours >= 1 -> "${hours}h ${mins}m"
        else -> "${mins}m"
    }
}

fun PackTracker.daysSmokeFree(nowMillis: Long = System.currentTimeMillis()): Double {
    return max(0.0, (nowMillis - startDateMillis).toDouble() / (24.0 * 3600.0 * 1000.0))
}

fun PackTracker.dailyCost(): Double {
    val packsPerDay = cigsPerDayBefore.toDouble() / max(1L, cigsPerPack).toDouble()
    return packsPerDay * pricePerPack
}

fun PackTracker.cigarettesAvoided(nowMillis: Long = System.currentTimeMillis()): Long {
    return (daysSmokeFree(nowMillis) * cigsPerDayBefore.toDouble()).toLong()
}

fun PackTracker.packsAvoided(nowMillis: Long = System.currentTimeMillis()): Double {
    return daysSmokeFree(nowMillis) * (cigsPerDayBefore.toDouble() / max(1L, cigsPerPack).toDouble())
}

fun PackTracker.moneySaved(nowMillis: Long = System.currentTimeMillis()): Double {
    return daysSmokeFree(nowMillis) * dailyCost()
}
