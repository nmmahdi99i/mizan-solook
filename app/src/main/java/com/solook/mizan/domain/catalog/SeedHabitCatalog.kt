package com.solook.mizan.domain.catalog

import com.solook.mizan.domain.model.AxisVector
import com.solook.mizan.domain.model.HabitDefinition
import com.solook.mizan.domain.model.HabitFrequency
import com.solook.mizan.domain.model.HabitVariant

/**
 * Locked seed catalog of all 17 worship practices (13 DAILY + 2 WEEKLY + 2 BOOSTER).
 * Exact capacity and dailyBaseGain values follow SPEC.md Section 4.2.
 * Sum of 13 daily habits on JINN_OFFENSE = 430.0.
 */
object SeedHabitCatalog {

    const val DAILY_PRAYERS_ID = "daily_prayers"
    const val TASBIHAT_ZAHRA_ID = "tasbihat_zahra"
    const val ZIYARAT_ASHURA_ID = "ziyarat_ashura"
    const val DUA_NAD_ALI_ID = "dua_nad_ali"
    const val QURAN_SHIHAB_ID = "quran_shihab"
    const val ISTIGHFAR_SALAWAT_ID = "istighfar_salawat"
    const val NAMAZ_SHAB_ID = "namaz_shab"
    const val DUA_AHD_KISA_ID = "dua_ahd_kisa"
    const val DAIM_AL_WUDU_ID = "daim_al_wudu"
    const val ADHAN_TAKBIR_ID = "adhan_takbir"
    const val MOAVIZAT_FOUR_QUL_ID = "moavizat_four_qul"
    const val HIRZ_IMAM_JAWAD_ID = "hirz_imam_jawad"
    const val SADAQAH_ID = "sadaqah"
    const val DUA_KUMAYL_ID = "dua_kumayl"
    const val GHUSL_JUMUAH_ID = "ghusl_jumuah"
    const val FASTING_ID = "fasting"
    const val BIRR_HAQQ_AL_NAS_ID = "birr_haqq_al_nas"

    val allHabits: List<HabitDefinition> = listOf(
        // -------------------- 13 DAILY HABITS --------------------
        HabitDefinition(
            id = DAILY_PRAYERS_ID,
            titleFa = "نمازهای یومیه (۵ وعده)",
            descriptionFa = "ستون خیمه سلوک و تعیین‌کننده ضریب هسته سایر عبادات (اصل عمودالدین).",
            frequency = HabitFrequency.DAILY,
            defaultEnabled = true,
            targetCount = 5,
            capacity = AxisVector(90.0, 120.0, 65.0, 65.0, 65.0, 45.0),
            dailyBaseGain = AxisVector(8.0, 9.0, 4.2, 6.0, 4.8, 3.5),
            sortOrder = 1
        ),
        HabitDefinition(
            id = TASBIHAT_ZAHRA_ID,
            titleFa = "تسبیحات حضرت زهرا(س)",
            descriptionFa = "۳۴ الله‌اکبر، ۳۳ الحمدلله، ۳۳ سبحان‌الله بعد از هر نماز (تا ۵ نوبت در روز).",
            frequency = HabitFrequency.DAILY,
            defaultEnabled = true,
            targetCount = 5,
            capacity = AxisVector(45.0, 40.0, 25.0, 35.0, 25.0, 20.0),
            dailyBaseGain = AxisVector(3.4, 2.5, 1.3, 2.8, 1.6, 1.3),
            linkedDuaId = "tasbihat_zahra",
            sortOrder = 2
        ),
        HabitDefinition(
            id = ZIYARAT_ASHURA_ID,
            titleFa = "زیارت عاشورا",
            descriptionFa = "توسل عمیق به سیدالشهدا(ع)؛ اهرم قوی اتصال معنوی، بعد ماورا و اقتدار ولایی.",
            frequency = HabitFrequency.DAILY,
            defaultEnabled = false,
            targetCount = 1,
            capacity = AxisVector(30.0, 55.0, 50.0, 35.0, 45.0, 50.0),
            dailyBaseGain = AxisVector(2.2, 3.4, 2.6, 2.8, 2.8, 3.3),
            linkedDuaId = "ziyarat_ashura",
            sortOrder = 3
        ),
        HabitDefinition(
            id = DUA_NAD_ALI_ID,
            titleFa = "دعای ناد علی",
            descriptionFa = "توسل به امیرالمؤمنین(ع)؛ گشایش باطنی، دفع شرور و سلاح تهاجمی اصلی در چله.",
            frequency = HabitFrequency.DAILY,
            defaultEnabled = false,
            targetCount = 1,
            capacity = AxisVector(20.0, 30.0, 40.0, 35.0, 50.0, 55.0),
            dailyBaseGain = AxisVector(1.5, 1.9, 2.1, 2.8, 3.1, 3.6),
            linkedDuaId = "dua_nad_ali",
            sortOrder = 4
        ),
        HabitDefinition(
            id = QURAN_SHIHAB_ID,
            titleFa = "تلاوت قرآن و آیات شهاب",
            discreetTitleFa = "تلاوت روزانه قرآن و آیات منتخب",
            descriptionFa = "آیت‌الکرسی، آیات ۱ تا ۱۰ صافات یا تلاوت روزانه با معنی (۳ سطح قابل انتخاب).",
            frequency = HabitFrequency.DAILY,
            defaultEnabled = true,
            targetCount = 1,
            supportedVariants = listOf(
                HabitVariant.QURAN_KURSI_ONLY,
                HabitVariant.QURAN_SHIHAB_KURSI,
                HabitVariant.QURAN_FULL_BAQARAH
            ),
            defaultVariant = HabitVariant.QURAN_SHIHAB_KURSI,
            capacity = AxisVector(40.0, 45.0, 50.0, 60.0, 60.0, 50.0),
            dailyBaseGain = AxisVector(3.0, 2.8, 2.6, 4.8, 3.7, 3.3),
            linkedDuaId = "ayat_al_kursi",
            sortOrder = 5
        ),
        HabitDefinition(
            id = ISTIGHFAR_SALAWAT_ID,
            titleFa = "استغفار، صلوات و لاحول (۱۰۰ تایی)",
            descriptionFa = "پاکسازی کدورت دل، کاهش اضطراب و خنثی‌سازی وسوسه‌های ذهنی.",
            frequency = HabitFrequency.DAILY,
            defaultEnabled = true,
            targetCount = 1,
            capacity = AxisVector(50.0, 40.0, 25.0, 30.0, 30.0, 15.0),
            dailyBaseGain = AxisVector(3.8, 2.5, 1.3, 2.4, 1.9, 1.0),
            sortOrder = 6
        ),
        HabitDefinition(
            id = NAMAZ_SHAB_ID,
            titleFa = "نماز شب",
            descriptionFa = "قوی‌ترین موتور اتصال معنوی، بصیرت ماورایی و اقتدار نوری (۱۱ رکعت، ۳ رکعت یا قضا).",
            frequency = HabitFrequency.DAILY,
            defaultEnabled = false,
            targetCount = 1,
            supportedVariants = listOf(
                HabitVariant.NAMAZ_SHAB_11,
                HabitVariant.NAMAZ_SHAB_3,
                HabitVariant.NAMAZ_SHAB_QADA
            ),
            defaultVariant = HabitVariant.NAMAZ_SHAB_11,
            capacity = AxisVector(55.0, 80.0, 90.0, 40.0, 55.0, 75.0),
            dailyBaseGain = AxisVector(4.1, 5.0, 4.7, 3.2, 3.4, 5.0),
            sortOrder = 7
        ),
        HabitDefinition(
            id = DUA_AHD_KISA_ID,
            titleFa = "دعای عهد / حدیث کساء",
            descriptionFa = "تجدید پیوند صبحگاهی با امام زمان(عج) و انس با اهل‌بیت(ع).",
            frequency = HabitFrequency.DAILY,
            defaultEnabled = false,
            targetCount = 1,
            capacity = AxisVector(30.0, 45.0, 40.0, 30.0, 30.0, 25.0),
            dailyBaseGain = AxisVector(2.2, 2.8, 2.1, 2.4, 1.9, 1.7),
            linkedDuaId = "dua_ahd",
            sortOrder = 8
        ),
        HabitDefinition(
            id = DAIM_AL_WUDU_ID,
            titleFa = "دائم‌الوضو بودن (سلاح مؤمن)",
            descriptionFa = "حفظ طهارت در طول روز برای هوشیاری باطنی و بستن روزنه‌های نفوذ.",
            frequency = HabitFrequency.DAILY,
            defaultEnabled = false,
            targetCount = 1,
            capacity = AxisVector(35.0, 30.0, 35.0, 45.0, 45.0, 35.0),
            dailyBaseGain = AxisVector(2.6, 1.9, 1.8, 3.6, 2.8, 2.3),
            sortOrder = 9
        ),
        HabitDefinition(
            id = ADHAN_TAKBIR_ID,
            titleFa = "اذان و تکبیر با صدای بلند در محیط",
            descriptionFa = "پاک‌سازی محیط زندگی و ایجاد موج طردکننده در برابر حضور مزاحم.",
            frequency = HabitFrequency.DAILY,
            defaultEnabled = false,
            targetCount = 1,
            capacity = AxisVector(15.0, 15.0, 20.0, 30.0, 40.0, 30.0),
            dailyBaseGain = AxisVector(1.1, 0.9, 1.0, 2.4, 2.5, 2.0),
            sortOrder = 10
        ),
        HabitDefinition(
            id = MOAVIZAT_FOUR_QUL_ID,
            titleFa = "معوذتین و چهار قل (صبح و شب)",
            descriptionFa = "نسخه مستقیم قرآنی برای سپر چشم‌زخم، سحر و وسوسه (۲ نوبت: صبح و شب).",
            frequency = HabitFrequency.DAILY,
            defaultEnabled = true,
            targetCount = 2,
            capacity = AxisVector(25.0, 20.0, 15.0, 65.0, 45.0, 12.0),
            dailyBaseGain = AxisVector(1.9, 1.2, 0.8, 5.2, 2.8, 0.8),
            linkedDuaId = "four_qul",
            sortOrder = 11
        ),
        HabitDefinition(
            id = HIRZ_IMAM_JAWAD_ID,
            titleFa = "حرز امام جواد(ع) / تعویذات",
            descriptionFa = "حصن دفاعی مستحکم در برابر چشم‌زخم، سحر و انرژی‌های منفی.",
            frequency = HabitFrequency.DAILY,
            defaultEnabled = false,
            targetCount = 1,
            capacity = AxisVector(20.0, 15.0, 15.0, 70.0, 50.0, 10.0),
            dailyBaseGain = AxisVector(1.5, 0.9, 0.8, 5.6, 3.1, 0.7),
            sortOrder = 12
        ),
        HabitDefinition(
            id = SADAQAH_ID,
            titleFa = "صدقه روزانه",
            descriptionFa = "دفع بلا، چشم‌زخم و ایجاد برکت و آرامش قلبی در روزمره.",
            frequency = HabitFrequency.DAILY,
            defaultEnabled = true,
            targetCount = 1,
            capacity = AxisVector(35.0, 25.0, 20.0, 50.0, 20.0, 8.0),
            dailyBaseGain = AxisVector(2.6, 1.6, 1.0, 4.0, 1.2, 0.5),
            sortOrder = 13
        ),

        // -------------------- 2 WEEKLY HABITS --------------------
        HabitDefinition(
            id = DUA_KUMAYL_ID,
            titleFa = "دعای کمیل (شب جمعه)",
            descriptionFa = "مناجات عمیق شب جمعه با استریک هفتگی مستقل.",
            frequency = HabitFrequency.WEEKLY,
            defaultEnabled = false,
            targetCount = 1,
            capacity = AxisVector(25.0, 35.0, 30.0, 20.0, 20.0, 15.0),
            dailyBaseGain = AxisVector(9.0, 11.0, 8.0, 7.5, 6.5, 5.0),
            sortOrder = 14
        ),
        HabitDefinition(
            id = GHUSL_JUMUAH_ID,
            titleFa = "غسل جمعه",
            descriptionFa = "طهارت ویژه روز جمعه برای جلای باطن و تقویت سپر حفاظتی.",
            frequency = HabitFrequency.WEEKLY,
            defaultEnabled = false,
            targetCount = 1,
            capacity = AxisVector(20.0, 20.0, 20.0, 30.0, 25.0, 15.0),
            dailyBaseGain = AxisVector(7.5, 6.5, 5.5, 11.5, 8.0, 5.0),
            sortOrder = 15
        ),

        // -------------------- 2 BOOSTER HABITS --------------------
        HabitDefinition(
            id = FASTING_ID,
            titleFa = "روزه (واجب / مستحبی)",
            descriptionFa = "«الصوم جُنّة» — بوستر سنگین روی بعد ماورا، دفاع و قدرت نبرد بدون نیاز به استریک.",
            frequency = HabitFrequency.BOOSTER,
            defaultEnabled = true,
            targetCount = 1,
            supportedVariants = listOf(
                HabitVariant.BOOSTER_FASTING_MUSTAHAB,
                HabitVariant.BOOSTER_FASTING_WAJIB
            ),
            defaultVariant = HabitVariant.BOOSTER_FASTING_MUSTAHAB,
            capacity = AxisVector(35.0, 45.0, 65.0, 40.0, 55.0, 55.0),
            dailyBaseGain = AxisVector(12.0, 14.0, 22.0, 14.0, 19.0, 20.0),
            sortOrder = 16
        ),
        HabitDefinition(
            id = BIRR_HAQQ_AL_NAS_ID,
            titleFa = "نیکی به والدین / جبران حق‌الناس",
            descriptionFa = "بوستر گشایش قلبی و آزادسازی فوری ترمز ۴۸ ساعته در صورت ثبت جبران حق‌الناس.",
            frequency = HabitFrequency.BOOSTER,
            defaultEnabled = true,
            targetCount = 1,
            supportedVariants = listOf(
                HabitVariant.BOOSTER_BIRR,
                HabitVariant.BOOSTER_HAQQ_AL_NAS
            ),
            defaultVariant = HabitVariant.BOOSTER_BIRR,
            capacity = AxisVector(45.0, 40.0, 25.0, 35.0, 20.0, 15.0),
            dailyBaseGain = AxisVector(15.0, 13.0, 8.0, 12.0, 7.0, 5.0),
            sortOrder = 17
        )
    )

    val byId: Map<String, HabitDefinition> = allHabits.associateBy { it.id }

    fun getOrNull(habitId: String): HabitDefinition? = byId[habitId]
}
