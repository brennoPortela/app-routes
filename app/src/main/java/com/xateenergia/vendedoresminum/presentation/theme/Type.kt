package com.xateenergia.vendedoresminum.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Os mockups usam Segoe UI. No Android usamos a fonte do sistema (Roboto) com
 * os mesmos pesos e uma escala equivalente a de `shared.css`.
 */
private val MinumFontFamily = FontFamily.Default

private fun style(
    size: Float,
    lineHeight: Float,
    weight: FontWeight = FontWeight.Normal,
    letterSpacing: Float = 0f
) = TextStyle(
    fontFamily = MinumFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp
)

/**
 * Papeis do Material 3:
 * - `titleLarge` 21 sp bold: titulo de tela (`.mn-h1`).
 * - `titleMedium` 16 sp bold: titulo de secao (`.mn-section__title`).
 * - `titleSmall` 15 sp bold: titulo de card (`.mn-card-title`).
 * - `bodyMedium` 14 sp: corpo. `bodySmall` 12,5 sp: ajuda (`.mn-help`).
 * - `labelLarge` 15 sp semibold: botoes (`.mn-btn`).
 * - `labelMedium` 12 sp semibold: pilulas (`.mn-pill`).
 * - `labelSmall` 11 sp bold: rotulo de secao (`.mn-eyebrow`).
 */
internal val MinumTypography = Typography(
    displaySmall = style(32f, 38f, FontWeight.Bold),
    headlineLarge = style(28f, 34f, FontWeight.Bold),
    headlineMedium = style(24f, 30f, FontWeight.Bold),
    headlineSmall = style(22f, 28f, FontWeight.Bold),
    titleLarge = style(21f, 27f, FontWeight.Bold),
    titleMedium = style(16f, 22f, FontWeight.Bold),
    titleSmall = style(15f, 21f, FontWeight.Bold),
    bodyLarge = style(15f, 22f),
    bodyMedium = style(14f, 21f),
    bodySmall = style(12.5f, 19f),
    labelLarge = style(15f, 18f, FontWeight.SemiBold),
    labelMedium = style(12f, 16f, FontWeight.SemiBold),
    labelSmall = style(11f, 14f, FontWeight.Bold)
)

/** Estilos dos mockups que o Material 3 nao cobre diretamente. */
object MinumTextStyles {
    /** `.mn-h1`: titulo de tela, 21 sp bold em verde escuro. */
    val PageTitle: TextStyle = MinumTypography.titleLarge.copy(color = MinumColors.Dark)

    /** `.mn-chapeu`: frase de apoio sob o titulo de tela. */
    val PageLead: TextStyle = MinumTypography.bodyMedium.copy(color = MinumColors.TextSecondary)

    /** `.mn-section__title`. */
    val SectionTitle: TextStyle = MinumTypography.titleMedium.copy(color = MinumColors.Dark)

    /** `.mn-card-title`. */
    val CardTitle: TextStyle = MinumTypography.titleSmall.copy(color = MinumColors.Dark)

    /** `.mn-drawer__title` e `.mn-modal__title`. */
    val SheetTitle: TextStyle = style(17f, 23f, FontWeight.Bold).copy(color = MinumColors.Dark)

    /** `.mn-eyebrow`: 11 sp, maiusculas, espacamento de letra. */
    val Eyebrow: TextStyle = MinumTypography.labelSmall.copy(
        color = MinumColors.TextSecondary,
        letterSpacing = 0.06.em
    )

    /** `.mn-label`: rotulo de campo de formulario. */
    val FieldLabel: TextStyle = style(12f, 16f, FontWeight.Bold).copy(
        color = MinumColors.Dark,
        letterSpacing = 0.05.em
    )

    /** `.mn-help`: texto de ajuda, 12,5 sp em texto secundario. */
    val Help: TextStyle = MinumTypography.bodySmall.copy(color = MinumColors.TextSecondary)

    /** `.mn-name`: nome em destaque numa linha de lista. */
    val RowName: TextStyle = style(14f, 20f, FontWeight.SemiBold).copy(color = MinumColors.Dark)

    /** `.mn-sub`: linha secundaria de uma lista. */
    val RowSub: TextStyle = style(12f, 17f).copy(color = MinumColors.TextSecondary)

    /** `.mn-kpi__value`: numero grande com algarismos tabulares. */
    val KpiValue: TextStyle = style(22f, 28f, FontWeight.Bold).copy(
        color = MinumColors.Dark,
        fontFeatureSettings = "tnum"
    )

    /** `.mn-kpicard .mn-kpi__value`. */
    val KpiCardValue: TextStyle = KpiValue.copy(fontSize = 24.sp, lineHeight = 30.sp)

    /** `.mn-kpi__caption`. */
    val KpiCaption: TextStyle = style(12f, 16f).copy(color = MinumColors.TextSecondary)

    /** `.mn-metric .v`: valor de uma metrica de detalhe. */
    val MetricValue: TextStyle = style(14f, 20f, FontWeight.Bold).copy(
        color = MinumColors.Dark,
        fontFeatureSettings = "tnum"
    )

    /** `.mn-metric .l`. */
    val MetricLabel: TextStyle = style(12f, 16f).copy(color = MinumColors.TextSecondary)

    /** `.mn-pill`. `.mn-pill--sm` usa [PillSmall]. */
    val Pill: TextStyle = MinumTypography.labelMedium
    val PillSmall: TextStyle = style(11.5f, 15f, FontWeight.SemiBold)

    /** `.mn-chip`. */
    val Chip: TextStyle = style(11f, 14f, FontWeight.SemiBold)

    /** `.mn-btn--sm` e `.mn-btn--filter`. */
    val ButtonSmall: TextStyle = style(13f, 16f, FontWeight.SemiBold)

    /** `.mn-stop__n` e `.mn-map__pin`. */
    val StopNumber: TextStyle = style(12f, 14f, FontWeight.Bold).copy(fontFeatureSettings = "tnum")

    /** `.mn-callout`. */
    val Callout: TextStyle = style(13.5f, 20f)

    /** `.mn-logo__word`: palavra MINUM sobre fundo escuro. */
    val LogoWord: TextStyle = style(19f, 24f, FontWeight.Bold).copy(letterSpacing = 0.16.em)
}
