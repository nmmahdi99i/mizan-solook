package com.solook.mizan.domain.model

enum class HabitFrequency(val titleFa: String) {
    DAILY("روزانه"),
    WEEKLY("هفتگی"),
    BOOSTER("بوستر مقطعی")
}

enum class PrayerSlot(val titleFa: String, val sortIndex: Int) {
    FAJR("نماز صبح", 0),
    DHUHR("نماز ظهر", 1),
    ASR("نماز عصر", 2),
    MAGHRIB("نماز مغرب", 3),
    ISHA("نماز عشاء", 4)
}

enum class PrayerTiming(val titleFa: String, val timingFactor: Double) {
    UNLOGGED("ثبت‌نشده", 0.0),
    AWWAL_WAQT("اول وقت", 1.00),
    ON_TIME("در وقت", 0.65),
    QADA("قضا", 0.25),
    MISSED("ترک‌شده", 0.0)
}

enum class KhushuLevel(val titleFa: String, val multiplier: Double) {
    RUSHED("سرسری", 0.70),
    NORMAL("معمولی", 1.00),
    DEEP("حضور قلب عمیق", 1.30)
}

enum class HabitVariant(val titleFa: String, val completionFactor: Double) {
    DEFAULT("استاندارد", 1.00),

    // Namaz Shab variants
    NAMAZ_SHAB_11("کامل (۱۱ رکعت)", 1.00),
    NAMAZ_SHAB_3("شفع و وتر (۳ رکعت)", 0.55),
    NAMAZ_SHAB_QADA("قضا در روز", 0.45),

    // Quran & Shihab variants
    QURAN_KURSI_ONLY("آیت‌الکرسی", 0.45),
    QURAN_SHIHAB_KURSI("آیات شهاب + آیت‌الکرسی", 0.75),
    QURAN_FULL_BAQARAH("تلاوت کامل / سوره بقره", 1.00),

    // Booster variants
    BOOSTER_FASTING_WAJIB("روزه واجب / قضا", 1.00),
    BOOSTER_FASTING_MUSTAHAB("روزه مستحبی", 1.00),
    BOOSTER_BIRR("نیکی به والدین", 1.00),
    BOOSTER_HAQQ_AL_NAS("جبران حق‌الناس / حلالیت", 1.00)
}

enum class LeakType(
    val titleFa: String,
    val discreetTitleFa: String,
    val isCompensation: Boolean = false
) {
    MINOR_SLIP("لغزش جزئی (عصبانیت/غیبت)", "افت تمرکز جزئی"),
    FEAR_WASWAS("ترس و وسواس شدید", "تنش و اضطراب شدید"),
    MAJOR_SIN_OR_HAQQ_AL_NAS("گناه سنگین یا حق‌الناس", "اختلال جدی مسیر"),
    TAUBAH_COMPENSATION("توبه، استغفار و جبران", "بازیابی و جبران", isCompensation = true);

    fun displayTitle(isDiscreet: Boolean): String = if (isDiscreet) discreetTitleFa else titleFa
}

enum class SynergyCombo(
    val titleFa: String,
    val discreetTitleFa: String,
    val bonusPercent: Int
) {
    TAQIBAT_COMBO("کومبوی تعقیبات (+۱۲٪)", "هم‌افزایی تعقیبات (+۱۲٪)", 12),
    FORTRESS_24H_COMBO("کومبوی حفاظتی ۲۴ ساعته (+۱۵٪)", "هم‌افزایی پایداری (+۱۵٪)", 15),
    NIGHT_COMBAT_COMBO("کومبوی رزمی شبانه (+۱۵٪)", "هم‌افزایی خلوت شبانه (+۱۵٪)", 15);

    fun displayTitle(isDiscreet: Boolean): String = if (isDiscreet) discreetTitleFa else titleFa
}

enum class GoldenDayTier(val titleFa: String, val multiplier: Double) {
    NONE("روز عادی", 1.00),
    SHAB_JUMUAH("شب جمعه", 1.15),
    SACRED_SEASON("ایام نورانی (رجب/شعبان/رمضان/دهه محرم)", 1.20),
    LAYLATUL_QADR("لیالی قدر", 1.40)
}

/**
 * Static, locked metadata and 6-axis weights for a single worship habit in the catalog.
 */
data class HabitDefinition(
    val id: String,
    val titleFa: String,
    val discreetTitleFa: String = titleFa,
    val descriptionFa: String,
    val frequency: HabitFrequency,
    val defaultEnabled: Boolean,
    val targetCount: Int = 1,
    val supportedVariants: List<HabitVariant> = listOf(HabitVariant.DEFAULT),
    val defaultVariant: HabitVariant = HabitVariant.DEFAULT,
    val capacity: AxisVector,
    val dailyBaseGain: AxisVector,
    val linkedDuaId: String? = null,
    val sortOrder: Int
) {
    fun displayTitle(isDiscreet: Boolean): String = if (isDiscreet) discreetTitleFa else titleFa
}
