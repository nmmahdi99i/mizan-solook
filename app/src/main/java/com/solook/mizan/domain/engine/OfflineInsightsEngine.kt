package com.solook.mizan.domain.engine

import com.solook.mizan.domain.catalog.SeedHabitCatalog
import com.solook.mizan.domain.model.AxisVector
import com.solook.mizan.domain.model.SpiritualAxis
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Pure domain record representing one day in the analytics window.
 */
data class InsightDayRecord(
    val date: LocalDate,
    val scores: AxisVector,
    val capacities: AxisVector,
    val foundationMultiplier: Double,
    val isLowEnergyDay: Boolean,
    val subjectivePeace: Int?,
    val subjectiveConnection: Int?
)

/**
 * Pure domain record for active habit streaks and Chehelleh goals.
 */
data class InsightHabitStreak(
    val habitId: String,
    val currentStreak: Int,
    val isChehellehGoalActive: Boolean
)

/**
 * Pure domain representation of an offline analytical insight card.
 */
data class OfflineInsight(
    val id: String,
    val titleFa: String,
    val bodyFa: String,
    val severity: String // "POSITIVE" | "INFO" | "WARNING"
)

/**
 * 100% offline rule-based analytical engine generating personal spiritual & behavioral insights
 * from historical snapshots, streaks, and subjective mood logs.
 */
object OfflineInsightsEngine {

    fun generateInsights(
        records: List<InsightDayRecord>,
        habitStreaks: List<InsightHabitStreak>,
        isDiscreetMode: Boolean
    ): List<OfflineInsight> {
        if (records.isEmpty()) {
            return listOf(
                OfflineInsight(
                    id = "welcome_start",
                    titleFa = "آغاز ثبت مسیر سلوک",
                    bodyFa = "با ثبت نمازهای امروز و عادت‌های فعال، نمودار رشد شش‌محوره و تحلیل‌های شخصی شما به‌صورت کاملاً آفلاین شکل می‌گیرد.",
                    severity = "INFO"
                )
            )
        }

        val sorted = records.sortedBy { it.date }
        val latest = sorted.last()
        val insights = mutableListOf<OfflineInsight>()

        // 1. Defense-before-Offense bottleneck check (Axis 5 -> Axis 6)
        val defCap = latest.capacities.jinnDefense
        val defRatio = if (defCap > 0.0) (latest.scores.jinnDefense / defCap).coerceIn(0.0, 1.0) else 0.0
        if (defCap > 0.0 && defRatio < 0.50 && latest.scores.jinnOffense > 1.0) {
            val defPct = (defRatio * 100.0).roundToInt().toString().toPersianDigits()
            val title = if (isDiscreetMode) {
                "اولویت تقویت پایه ایمنی درونی"
            } else {
                "هشدار «سپر قبل از شمشیر» فعال است"
            }
            val body = if (isDiscreetMode) {
                "ظرف حصن ایمنی درونی اکنون $defPct٪ پُر است؛ تا پیش از رسیدن به ۵۰٪، ضریب اقتدار مؤثر روی ۰.۷× محدود می‌ماند."
            } else {
                "مقاومت در برابر جن اکنون $defPct٪ ظرف خود را پُر کرده است. برای آزادسازی ۱۰۰٪ قدرت حمله (حذف ضریب ۰.۷×)، دائم‌الوضویی، آیت‌الکرسی و معوذتین را تقویت کنید."
            }
            insights += OfflineInsight(
                id = "defense_bottleneck",
                titleFa = title,
                bodyFa = body,
                severity = "WARNING"
            )
        }

        // 2. Foundation Prayer Multiplier stability
        val avgFoundation = sorted.map { it.foundationMultiplier }.average()
        val foundationPct = (avgFoundation * 100.0).roundToInt().toString().toPersianDigits()
        when {
            avgFoundation >= 0.94 -> {
                insights += OfflineInsight(
                    id = "foundation_excellent",
                    titleFa = "ستون نماز در اوج استواری ($foundationPct٪)",
                    bodyFa = "میانگین ضریب هسته نماز شما در این بازه عالی بوده است؛ تمام مستحبات و چله‌های شما با حداکثر توان روی ۶ محور اعمال می‌شوند.",
                    severity = "POSITIVE"
                )
            }
            avgFoundation < 0.78 -> {
                insights += OfflineInsight(
                    id = "foundation_low",
                    titleFa = "گلوگاه اصلی: ضریب هسته نماز ($foundationPct٪)",
                    bodyFa = "به‌دلیل قضا یا بی‌نظمی در برخی وعده‌ها، بخشی از اثر مستحبات شما تضعیف شده است. تثبیت نماز اول وقت سریع‌ترین اهرم جهش هر ۶ محور است.",
                    severity = "WARNING"
                )
            }
            else -> {
                insights += OfflineInsight(
                    id = "foundation_mid",
                    titleFa = "ثبات خوب هسته نماز ($foundationPct٪)",
                    bodyFa = "عملکرد نمازهای یومیه قابل قبول است؛ تبدیل نمازهای «در وقت» به «اول وقت» ضریب کل مستحبات را از ۸۵٪ به ۱۰۰٪ می‌رساند.",
                    severity = "INFO"
                )
            }
        }

        // 3. Chehelleh & streak momentum insights
        val topChehelleh = habitStreaks
            .filter { it.currentStreak >= 5 }
            .maxByOrNull { it.currentStreak }
        if (topChehelleh != null) {
            val def = SeedHabitCatalog.getOrNull(topChehelleh.habitId)
            val habitTitle = def?.displayTitle(isDiscreetMode) ?: topChehelleh.habitId
            val dayStr = topChehelleh.currentStreak.toString().toPersianDigits()
            if (topChehelleh.currentStreak >= 40) {
                insights += OfflineInsight(
                    id = "chehelleh_completed_${topChehelleh.habitId}",
                    titleFa = "تثبیت چله در «$habitTitle» (روز $dayStr)",
                    bodyFa = "مداومت شما از مرز ۴۰ روز عبور کرده و این عمل اکنون با بالاترین ضریب استمرار چله‌ای در حال تغذیه ظرف شماست.",
                    severity = "POSITIVE"
                )
            } else {
                val remaining = (40 - topChehelleh.currentStreak).toString().toPersianDigits()
                insights += OfflineInsight(
                    id = "chehelleh_progress_${topChehelleh.habitId}",
                    titleFa = "شتاب استمرار در «$habitTitle» (روز $dayStr)",
                    bodyFa = "تنها $remaining روز تا تثبیت چله کامل باقی مانده است؛ در پله‌های بالاتر چله، اثر روزانه این عمل تا ۳.۱ برابر روز اول رشد می‌کند.",
                    severity = "POSITIVE"
                )
            }
        }

        // 4. Subjective mood calibration correlation (when at least 4 mood logs exist)
        val moodDays = sorted.filter { it.subjectivePeace != null && it.subjectiveConnection != null }
        if (moodDays.size >= 4) {
            val medianPeace = moodDays.map { it.scores.peace }.sorted()[moodDays.size / 2]
            val highDays = moodDays.filter { it.scores.peace >= medianPeace }
            val lowDays = moodDays.filter { it.scores.peace < medianPeace }
            if (highDays.isNotEmpty() && lowDays.isNotEmpty()) {
                val highMoodAvg = highDays.mapNotNull { it.subjectivePeace }.average()
                val lowMoodAvg = lowDays.mapNotNull { it.subjectivePeace }.average()
                val diff = highMoodAvg - lowMoodAvg
                if (diff >= 0.8) {
                    val diffStr = diff.formatOneDecimalFa()
                    insights += OfflineInsight(
                        id = "mood_positive_corr",
                        titleFa = "همسویی روشن محاسبه اپ با حال واقعی دل",
                        bodyFa = "در روزهایی که امتیاز آرامش محاسبه‌شده بالاتر از میانه بوده، حس واقعی آرامش ثبت‌شده شما به‌طور میانگین +$diffStr نمره (از ۱۰) بهتر بوده است.",
                        severity = "POSITIVE"
                    )
                } else {
                    insights += OfflineInsight(
                        id = "mood_neutral_corr",
                        titleFa = "کالیبراسیون حال درونی و حضور قلب",
                        bodyFa = "ثبت مداوم اسلایدر شبانه به شما نشان می‌دهد کدام اعمال (مانند تسبیحات یا حضور قلب عمیق در نماز) بیشترین اثر واقعی را روی دل شما دارند.",
                        severity = "INFO"
                    )
                }
            }
        }

        // 5. Spiritual Residue detection
        val residueAxis = SpiritualAxis.entries.firstOrNull { axis ->
            latest.scores[axis] > latest.capacities[axis] + 0.5
        }
        if (residueAxis != null) {
            val excess = (latest.scores[residueAxis] - latest.capacities[residueAxis]).formatOneDecimalFa()
            insights += OfflineInsight(
                id = "spiritual_residue_${residueAxis.name}",
                titleFa = "رسوب معنوی فعال در ${residueAxis.displayShortTitle(isDiscreetMode)}",
                bodyFa = "حدود +$excess امتیاز فراتر از سقف فعلی (از عادت‌های قبلی یا بوسترهایی مانند روزه) در وجود شما ذخیره مانده که به آرامی پایدار می‌ماند.",
                severity = "INFO"
            )
        }

        // 6. Fastest growing axis over the window
        if (sorted.size >= 2) {
            val first = sorted.first()
            val bestAxis = SpiritualAxis.entries.maxByOrNull { axis ->
                latest.scores[axis] - first.scores[axis]
            }
            if (bestAxis != null) {
                val delta = latest.scores[bestAxis] - first.scores[bestAxis]
                if (delta >= 2.0) {
                    val deltaStr = delta.formatOneDecimalFa()
                    insights += OfflineInsight(
                        id = "fastest_axis_${bestAxis.name}",
                        titleFa = "بیشترین صعود بازه: ${bestAxis.displayShortTitle(isDiscreetMode)}",
                        bodyFa = "این محور در طول این بازه +$deltaStr امتیاز رشد خالص داشته و پیشتاز مسیر فعلی شماست.",
                        severity = "POSITIVE"
                    )
                }
            }
        }

        return insights.take(5)
    }
}
