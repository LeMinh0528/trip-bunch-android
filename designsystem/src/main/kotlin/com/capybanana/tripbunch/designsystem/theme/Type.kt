package com.capybanana.tripbunch.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import com.capybanana.tripbunch.designsystem.R

/** Be Vietnam Pro 400 / 500 / 600 / 700, bundled (full Vietnamese coverage). Android falls back to Roboto. */
val BeVietnamPro = FontFamily(
    Font(R.font.be_vietnam_pro_regular, FontWeight(Tokens.Type.WEIGHT_REGULAR)),
    Font(R.font.be_vietnam_pro_medium, FontWeight(Tokens.Type.WEIGHT_MEDIUM)),
    Font(R.font.be_vietnam_pro_semibold, FontWeight(Tokens.Type.WEIGHT_SEMIBOLD)),
    Font(R.font.be_vietnam_pro_bold, FontWeight(Tokens.Type.WEIGHT_BOLD)),
)

/** Tabular figures for every amount (DESIGN "Tabular Money Rule"). */
private const val TABULAR = "tnum"

/**
 * CSS line box: the full line height is kept above the first and below the last line (Compose's default trims it,
 * which made every text 2–4dp shorter than the wireframe and squeezed stacked lines together).
 */
private val CssLineBox = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

private fun style(size: TextUnit, lineHeight: TextUnit, weight: Int, tracking: TextUnit) = TextStyle(
    fontFamily = BeVietnamPro,
    fontSize = size,
    lineHeight = lineHeight,
    fontWeight = FontWeight(weight),
    letterSpacing = tracking,
    lineHeightStyle = CssLineBox,
)

private fun TextStyle.figures() = copy(fontFeatureSettings = TABULAR, fontWeight = FontWeight(Tokens.Type.WEIGHT_BOLD), letterSpacing = Tokens.Type.displaySmallTracking)

/**
 * M3 type scale on Be Vietnam Pro (tokens.json `typography`). Weight has a job: text 400, labels / buttons 500,
 * small titles 600, headline figures 700 (never 800).
 */
@Immutable
data class TripTypography(
    /** The user's balance, paid-card total, ticket count: the largest figure on a screen (tabular, 700). */
    val displaySmall: TextStyle = style(Tokens.Type.displaySmallSize, Tokens.Type.displaySmallLineHeight, Tokens.Type.DISPLAYSMALL_WEIGHT, Tokens.Type.displaySmallTracking)
        .copy(fontFeatureSettings = TABULAR),
    /** Large top app bar title of the 3 root screens; titles inside auth content. */
    val headlineMedium: TextStyle = style(Tokens.Type.headlineMediumSize, Tokens.Type.headlineMediumLineHeight, Tokens.Type.HEADLINEMEDIUM_WEIGHT, Tokens.Type.headlineMediumTracking),
    /** Trip name in the medium top app bar. */
    val headlineSmall: TextStyle = style(Tokens.Type.headlineSmallSize, Tokens.Type.headlineSmallLineHeight, Tokens.Type.HEADLINESMALL_WEIGHT, Tokens.Type.headlineSmallTracking),
    /** Small top app bar title, profile-card name. */
    val titleLarge: TextStyle = style(Tokens.Type.titleLargeSize, Tokens.Type.titleLargeLineHeight, Tokens.Type.TITLELARGE_WEIGHT, Tokens.Type.titleLargeTracking),
    /** Footer button label (56dp), FAB menu items, current period. */
    val titleMedium: TextStyle = style(Tokens.Type.titleMediumSize, Tokens.Type.titleMediumLineHeight, Tokens.Type.TITLEMEDIUM_WEIGHT, Tokens.Type.titleMediumTracking),
    /** Tabs, group headings above lists (primary, sentence case), emphasised row titles. */
    val titleSmall: TextStyle = style(Tokens.Type.titleSmallSize, Tokens.Type.titleSmallLineHeight, Tokens.Type.TITLESMALL_WEIGHT, Tokens.Type.titleSmallTracking),
    /** Card titles ("Đã thanh toán"), trip card name. */
    val titleCard: TextStyle = style(Tokens.Type.titleMediumEmphasisSize, Tokens.Type.titleMediumEmphasisLineHeight, Tokens.Type.TITLEMEDIUMEMPHASIS_WEIGHT, Tokens.Type.titleMediumEmphasisTracking),
    /** Bottom-sheet titles and the full-screen sheet head. */
    val titleSheet: TextStyle = style(Tokens.Type.titleSheetSize, Tokens.Type.titleSheetLineHeight, Tokens.Type.TITLESHEET_WEIGHT, Tokens.Type.titleSheetTracking),
    /** Month name of the date picker, dates of the range summary. */
    val titleMonth: TextStyle = style(Tokens.Type.titleMonthSize, Tokens.Type.titleMonthLineHeight, Tokens.Type.TITLEMONTH_WEIGHT, Tokens.Type.titleMonthTracking),
    /** Dialog title, left aligned (20/28/700). */
    val dialogTitle: TextStyle = style(Tokens.Type.dialogTitleSize, Tokens.Type.dialogTitleLineHeight, Tokens.Type.DIALOGTITLE_WEIGHT, Tokens.Type.dialogTitleTracking),
    /** The one sentence of a Stats empty card (15/21/600). */
    val emptyCardText: TextStyle = style(Tokens.Type.emptyCardTextSize, Tokens.Type.emptyCardTextLineHeight, Tokens.Type.EMPTYCARDTEXT_WEIGHT, Tokens.Type.emptyCardTextTracking),
    /** Balance card label, invite button title (15/22/600). */
    val balanceLabel: TextStyle = style(Tokens.Type.balanceLabelSize, Tokens.Type.balanceLabelLineHeight, Tokens.Type.BALANCELABEL_WEIGHT, Tokens.Type.balanceLabelTracking),
    /** Input values. */
    val bodyLarge: TextStyle = style(Tokens.Type.bodyLargeSize, Tokens.Type.bodyLargeLineHeight, Tokens.Type.BODYLARGE_WEIGHT, Tokens.Type.bodyLargeTracking),
    /** List items, running text, snackbar, banner. */
    val bodyMedium: TextStyle = style(Tokens.Type.bodyMediumSize, Tokens.Type.bodyMediumLineHeight, Tokens.Type.BODYMEDIUM_WEIGHT, Tokens.Type.bodyMediumTracking),
    /** Secondary lines, app-bar subtitles, field errors. */
    val bodySmall: TextStyle = style(Tokens.Type.bodySmallSize, Tokens.Type.bodySmallLineHeight, Tokens.Type.BODYSMALL_WEIGHT, Tokens.Type.bodySmallTracking),
    /** Buttons, chips, segmented buttons, extended FAB. */
    val labelLarge: TextStyle = style(Tokens.Type.labelLargeSize, Tokens.Type.labelLargeLineHeight, Tokens.Type.LABELLARGE_WEIGHT, Tokens.Type.labelLargeTracking),
    /** Navigation bar, tags, category tiles, label inside a text field. */
    val labelMedium: TextStyle = style(Tokens.Type.labelMediumSize, Tokens.Type.labelMediumLineHeight, Tokens.Type.LABELMEDIUM_WEIGHT, Tokens.Type.labelMediumTracking),
    /** Badges, chart and timeline axis labels. */
    val labelSmall: TextStyle = style(Tokens.Type.labelSmallSize, Tokens.Type.labelSmallLineHeight, Tokens.Type.LABELSMALL_WEIGHT, Tokens.Type.labelSmallTracking),
    /** Stat tiles and other secondary headline figures (24/32, 700, tabular). */
    val amount: TextStyle = headlineSmall.figures(),
    /** Totals in sheet heads, ticket stub numbers (16/24, 700, tabular). */
    val amountSmall: TextStyle = titleMedium.figures(),
    /** Money inside a muted secondary line (wireframe `.m .num`): body small, tabular. */
    val moneySmall: TextStyle = bodySmall.copy(fontFeatureSettings = TABULAR),
    /** Wireframe `.big` (stats total): 28/36 700 tabular. */
    val amountLarge: TextStyle = headlineMedium.figures(),
    /** Inline money inside rows: body medium, tabular. */
    val money: TextStyle = bodyMedium.copy(fontFeatureSettings = TABULAR),
    /** Emphasised inline money (row totals, balances): 14 / 500, tabular. */
    val moneyStrong: TextStyle = titleSmall.copy(fontFeatureSettings = TABULAR),
) {
    internal fun toMaterial() = Typography(
        displaySmall = displaySmall,
        headlineMedium = headlineMedium,
        headlineSmall = headlineSmall,
        titleLarge = titleLarge,
        titleMedium = titleMedium,
        titleSmall = titleSmall,
        bodyLarge = bodyLarge,
        bodyMedium = bodyMedium,
        bodySmall = bodySmall,
        labelLarge = labelLarge,
        labelMedium = labelMedium,
        labelSmall = labelSmall,
    )
}
