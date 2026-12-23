package com.solook.mizan.domain.model

/**
 * The two visual and conceptual layers of the 6-axis dashboard.
 */
enum class AxisLayer(val titleFa: String) {
    ASCENT("صعود و رشد"),
    FORTRESS("حصن و اقتدار")
}

/**
 * The 6 spiritual & protective axes of Mizan-e Solook.
 * Decay rates (d_k) are locked according to SPEC.md Section 4.1.
 */
enum class SpiritualAxis(
    val index: Int,
    val layer: AxisLayer,
    val titleFa: String,
    val shortTitleFa: String,
    val discreetTitleFa: String,
    val dailyDecayRate: Double
) {
    PEACE(
        index = 0,
        layer = AxisLayer.ASCENT,
        titleFa = "آرامش داخلی",
        shortTitleFa = "آرامش",
        discreetTitleFa = "آرامش داخلی",
        dailyDecayRate = 0.065
    ),
    CONNECTION(
        index = 1,
        layer = AxisLayer.ASCENT,
        titleFa = "اتصال معنوی",
        shortTitleFa = "اتصال",
        discreetTitleFa = "تمرکز و اتصال",
        dailyDecayRate = 0.050
    ),
    METAPHYSICAL(
        index = 2,
        layer = AxisLayer.ASCENT,
        titleFa = "بعد ماورا",
        shortTitleFa = "ماورا",
        discreetTitleFa = "بصیرت و عمق",
        dailyDecayRate = 0.040
    ),
    SHIELD(
        index = 3,
        layer = AxisLayer.FORTRESS,
        titleFa = "مقاومت در برابر انرژی منفی، چشم‌زخم و سحر",
        shortTitleFa = "سپر و حرز",
        discreetTitleFa = "سپر پایداری محیطی",
        dailyDecayRate = 0.070
    ),
    JINN_DEFENSE(
        index = 4,
        layer = AxisLayer.FORTRESS,
        titleFa = "مقاومت در برابر جن و شیاطین",
        shortTitleFa = "دفاع",
        discreetTitleFa = "حصن ایمنی درونی",
        dailyDecayRate = 0.050
    ),
    JINN_OFFENSE(
        index = 5,
        layer = AxisLayer.FORTRESS,
        titleFa = "قدرت حمله و نبرد با جن",
        shortTitleFa = "قدرت حمله",
        discreetTitleFa = "اقتدار و اراده نافذ",
        dailyDecayRate = 0.055
    );

    fun displayTitle(isDiscreet: Boolean): String = if (isDiscreet) discreetTitleFa else titleFa

    fun displayShortTitle(isDiscreet: Boolean): String =
        if (isDiscreet) discreetTitleFa else shortTitleFa
}

/**
 * Immutable 6-dimensional numeric vector representing scores, capacities, gains, or leaks.
 */
data class AxisVector(
    val peace: Double = 0.0,
    val connection: Double = 0.0,
    val metaphysical: Double = 0.0,
    val shield: Double = 0.0,
    val jinnDefense: Double = 0.0,
    val jinnOffense: Double = 0.0
) {
    operator fun get(axis: SpiritualAxis): Double = when (axis) {
        SpiritualAxis.PEACE -> peace
        SpiritualAxis.CONNECTION -> connection
        SpiritualAxis.METAPHYSICAL -> metaphysical
        SpiritualAxis.SHIELD -> shield
        SpiritualAxis.JINN_DEFENSE -> jinnDefense
        SpiritualAxis.JINN_OFFENSE -> jinnOffense
    }

    operator fun plus(other: AxisVector): AxisVector = AxisVector(
        peace = peace + other.peace,
        connection = connection + other.connection,
        metaphysical = metaphysical + other.metaphysical,
        shield = shield + other.shield,
        jinnDefense = jinnDefense + other.jinnDefense,
        jinnOffense = jinnOffense + other.jinnOffense
    )

    operator fun times(scalar: Double): AxisVector = AxisVector(
        peace = peace * scalar,
        connection = connection * scalar,
        metaphysical = metaphysical * scalar,
        shield = shield * scalar,
        jinnDefense = jinnDefense * scalar,
        jinnOffense = jinnOffense * scalar
    )

    fun toList(): List<Double> = listOf(
        peace,
        connection,
        metaphysical,
        shield,
        jinnDefense,
        jinnOffense
    )

    companion object {
        val ZERO = AxisVector()

        fun fromList(values: List<Double>): AxisVector {
            require(values.size == 6) { "AxisVector requires exactly 6 elements, got ${values.size}" }
            return AxisVector(
                peace = values[0],
                connection = values[1],
                metaphysical = values[2],
                shield = values[3],
                jinnDefense = values[4],
                jinnOffense = values[5]
            )
        }
    }
}

/**
 * Represents one of the 5 absolute-score ranks for a given axis.
 */
data class AxisRank(
    val level: Int,
    val minScore: Double,
    val nextThreshold: Double?,
    val titleFa: String,
    val discreetTitleFa: String = titleFa
) {
    fun displayTitle(isDiscreet: Boolean): String = if (isDiscreet) discreetTitleFa else titleFa
}

/**
 * Locked 5-rank catalog per axis (SPEC.md Section 4.4).
 * Ranks are strictly based on absolute score (P_k) so expanding capacity never demotes rank.
 */
object AxisRankCatalog {

    private val ranksByAxis: Map<SpiritualAxis, List<AxisRank>> = mapOf(
        SpiritualAxis.PEACE to listOf(
            AxisRank(1, 0.0, 80.0, "مبتدی سکون"),
            AxisRank(2, 80.0, 175.0, "آرام‌دل"),
            AxisRank(3, 175.0, 290.0, "ساکنِ یاد"),
            AxisRank(4, 290.0, 410.0, "صاحب طمأنینه"),
            AxisRank(5, 410.0, null, "نفس مطمئنه")
        ),
        SpiritualAxis.CONNECTION to listOf(
            AxisRank(1, 0.0, 95.0, "رهجوی وصل"),
            AxisRank(2, 95.0, 205.0, "ذاکرِ مقیم"),
            AxisRank(3, 205.0, 335.0, "اهلِ انس"),
            AxisRank(4, 335.0, 470.0, "مقربِ حضور"),
            AxisRank(5, 470.0, null, "واصلِ خلوت")
        ),
        SpiritualAxis.METAPHYSICAL to listOf(
            AxisRank(1, 0.0, 80.0, "بیدارشده"),
            AxisRank(2, 80.0, 175.0, "ناظرِ اشارات"),
            AxisRank(3, 175.0, 290.0, "سالکِ بصیرت"),
            AxisRank(4, 290.0, 410.0, "اهلِ اشراق"),
            AxisRank(5, 410.0, null, "صاحبِ شهود")
        ),
        SpiritualAxis.SHIELD to listOf(
            AxisRank(1, 0.0, 100.0, "پوشش اولیه"),
            AxisRank(2, 100.0, 215.0, "محفوظِ ذکر"),
            AxisRank(3, 215.0, 355.0, "دارای سپر ایمن"),
            AxisRank(4, 355.0, 495.0, "حصنِ استوار"),
            AxisRank(5, 495.0, null, "دژِ نفوذناپذیر")
        ),
        SpiritualAxis.JINN_DEFENSE to listOf(
            AxisRank(1, 0.0, 95.0, "نگهبانِ آستانه"),
            AxisRank(2, 95.0, 205.0, "مقاومِ وسواس"),
            AxisRank(3, 205.0, 335.0, "حصارِ نورانی"),
            AxisRank(4, 335.0, 470.0, "قلعهٔ محکم"),
            AxisRank(5, 470.0, null, "حصنِ حصین")
        ),
        SpiritualAxis.JINN_OFFENSE to listOf(
            AxisRank(1, 0.0, 70.0, "جرقّهٔ اقتدار", "آغاز اراده"),
            AxisRank(2, 70.0, 155.0, "تیغِ ذکر", "تمرکز نافذ"),
            AxisRank(3, 155.0, 255.0, "شهابِ رادع", "اقتدار پایدار"),
            AxisRank(4, 255.0, 360.0, "سوارِ نور", "نفوذ عمیق"),
            AxisRank(5, 360.0, null, "صاحبِ صولت", "ارادهٔ قاطع")
        )
    )

    fun ranksFor(axis: SpiritualAxis): List<AxisRank> = ranksByAxis.getValue(axis)

    fun rankFor(axis: SpiritualAxis, score: Double): AxisRank {
        val safeScore = score.coerceAtLeast(0.0)
        val ranks = ranksFor(axis)
        return ranks.lastOrNull { safeScore >= it.minScore } ?: ranks.first()
    }
}
