package app.anclass

import kotlin.math.abs

enum class Platform(val label: String) { Android("Android"), Ios("iOS") }

/**
 * Every selectable look. Android 3 (tablet only) and 13 (minor refresh of 12) are skipped on purpose;
 * iOS 26 / Liquid Glass is not here yet.
 *
 * [darkStatusIcons] is whether the real system status bar needs dark icons on top of this look.
 */
enum class Era(
    val platform: Platform,
    val version: Int,
    val nickname: String,
    val year: Int,
    val darkStatusIcons: Boolean = false,
) {
    A1(Platform.Android, 1, "Cupcake & Donut", 2008, true),
    A2(Platform.Android, 2, "Gingerbread", 2010),
    A4(Platform.Android, 4, "Holo", 2011),
    A5(Platform.Android, 5, "Lollipop", 2014),
    A6(Platform.Android, 6, "Marshmallow", 2015),
    A7(Platform.Android, 7, "Nougat", 2016),
    A8(Platform.Android, 8, "Oreo", 2017),
    A9(Platform.Android, 9, "Pie", 2018, true),
    A10(Platform.Android, 10, "Dark theme", 2019),
    A11(Platform.Android, 11, "Cards", 2020),
    A12(Platform.Android, 12, "Material You", 2021, true),
    A14(Platform.Android, 14, "Material You", 2023),
    A15(Platform.Android, 15, "Material You", 2024),
    A16(Platform.Android, 16, "Expressive", 2025),
    A17(Platform.Android, 17, "Expressive", 2026),

    I1(Platform.Ios, 1, "iPhone OS", 2007, true),
    I2(Platform.Ios, 2, "iPhone OS", 2008, true),
    I3(Platform.Ios, 3, "iPhone OS", 2009, true),
    I4(Platform.Ios, 4, "Retina", 2010, true),
    I5(Platform.Ios, 5, "Skeuomorphic", 2011, true),
    I6(Platform.Ios, 6, "Last of the gloss", 2012),
    I7(Platform.Ios, 7, "Flat", 2013, true),
    I8(Platform.Ios, 8, "Flat", 2014, true),
    I9(Platform.Ios, 9, "San Francisco", 2015, true),
    I10(Platform.Ios, 10, "Goes dark", 2016),
    I11(Platform.Ios, 11, "Progress ring", 2017),
    I12(Platform.Ios, 12, "Progress ring", 2018),
    I13(Platform.Ios, 13, "Progress ring", 2019),
    I14(Platform.Ios, 14, "Rounded picker", 2020),
    I15(Platform.Ios, 15, "Rounded picker", 2021),
    I16(Platform.Ios, 16, "Rounded picker", 2022),
    I17(Platform.Ios, 17, "Timer list", 2023),
    I18(Platform.Ios, 18, "Timer list", 2024),
    ;

    val title get() = "${platform.label} $version"

    /** Neighbour within the same platform, or null at either end. */
    fun step(by: Int): Era? = entries.getOrNull(ordinal + by)?.takeIf { it.platform == platform }

    /** The look the other platform had around the same time. */
    fun counterpart(target: Platform): Era =
        if (target == platform) this else of(target).minBy { abs(it.year - year) }

    companion object {
        fun of(platform: Platform) = entries.filter { it.platform == platform }
    }
}
