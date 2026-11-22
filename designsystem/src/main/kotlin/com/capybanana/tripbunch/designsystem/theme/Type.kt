package com.capybanana.tripbunch.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// TODO(setup): bundle Be Vietnam Pro (Vietnamese subset) under res/font; Roboto is the tokens.json Android fallback.
private val Brand = FontFamily.Default
private const val TABULAR = "tnum"

private fun style(size: TextUnit, lineHeight: TextUnit, weight: Int) =
    TextStyle(fontFamily = Brand, fontSize = size, lineHeight = lineHeight, fontWeight = FontWeight(weight))

/**
 * Type roles. tokens.json defines titleLarge, title, amountLarge, body, label, caption; DESIGN.md also uses
 * amount (26), titleHero (20) and micro (11).
 * TODO(design): add `amount`, `titleHero`, `micro` to tokens.json (design-system gap, CODING_RULES §6).
 */
@Immutable
data class TripTypography(
    /** The user's balance: the largest number on any screen (tabular). */
    val amountHero: TextStyle = style(Tokens.Type.amountLargeSize, Tokens.Type.amountLargeLineHeight, Tokens.Type.AMOUNTLARGE_WEIGHT)
        .copy(fontFeatureSettings = TABULAR, letterSpacing = (-0.02).em),
    /** Other headline figures (totals, stats). */
    val amount: TextStyle = style(26.sp, 32.sp, 800).copy(fontFeatureSettings = TABULAR, letterSpacing = (-0.02).em),
    val headline: TextStyle = style(Tokens.Type.titleLargeSize, Tokens.Type.titleLargeLineHeight, Tokens.Type.TITLELARGE_WEIGHT),
    /** Trip name inside the teal band. */
    val titleHero: TextStyle = style(20.sp, 26.sp, 800),
    val title: TextStyle = style(Tokens.Type.titleSize, Tokens.Type.titleLineHeight, Tokens.Type.TITLE_WEIGHT),
    val body: TextStyle = style(Tokens.Type.bodySize, Tokens.Type.bodyLineHeight, Tokens.Type.BODY_WEIGHT),
    val bodyStrong: TextStyle = style(Tokens.Type.bodySize, Tokens.Type.bodyLineHeight, 700),
    /** Section labels ("Từng người"), field labels. */
    val label: TextStyle = style(Tokens.Type.labelSize, Tokens.Type.labelLineHeight, Tokens.Type.LABEL_WEIGHT),
    val caption: TextStyle = style(Tokens.Type.captionSize, Tokens.Type.captionLineHeight, Tokens.Type.CAPTION_WEIGHT),
    /** Tags, badges, bottom-nav labels, chart labels. */
    val micro: TextStyle = style(11.sp, 14.sp, 600),
    /** Inline money inside rows: body size, tabular. */
    val money: TextStyle = body.copy(fontFeatureSettings = TABULAR),
    val moneyStrong: TextStyle = bodyStrong.copy(fontFeatureSettings = TABULAR),
) {
    internal fun toMaterial() = Typography(
        headlineSmall = headline,
        titleLarge = headline,
        titleMedium = title,
        titleSmall = bodyStrong,
        bodyLarge = body,
        bodyMedium = body,
        bodySmall = caption,
        labelLarge = bodyStrong,
        labelMedium = label,
        labelSmall = micro,
    )
}
