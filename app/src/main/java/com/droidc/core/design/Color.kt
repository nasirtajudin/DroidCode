package com.droidc.core.design

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Design tokens ported 1:1 from the approved HTML prototype (dark / light / amoled).
 * Names mirror the CSS custom properties so the mapping stays auditable.
 */
@Immutable
data class DcColors(
    val bg: Color,
    val surface: Color,
    val raised: Color,
    val hover: Color,
    val line: Color,
    val ink: Color,
    val sub: Color,
    val dim: Color,
    val accent: Color,
    val primary: Color,
    val onPrimary: Color,
    val bluewash: Color,
    val green: Color,
    val amber: Color,
    val red: Color,
    val violet: Color,
    val code: Color,
)

val DarkDcColors = DcColors(
    bg = Color(0xFF0E1010),
    surface = Color(0xFF191B19),
    raised = Color(0xFF222421),
    hover = Color(0xFF2A2D2A),
    line = Color(0xFF343733),
    ink = Color(0xFFF3F4F1),
    sub = Color(0xFFA8ADA7),
    dim = Color(0xFF818780),
    accent = Color(0xFFA8BCFF),
    primary = Color(0xFFB9C8FF),
    onPrimary = Color(0xFF141E3A),
    bluewash = Color(0xFF232C43),
    green = Color(0xFFA0D9B3),
    amber = Color(0xFFEBC384),
    red = Color(0xFFFFAAA6),
    violet = Color(0xFFC0B4FF),
    code = Color(0xFF101311),
)

val LightDcColors = DarkDcColors.copy(
    bg = Color(0xFFF2F3EF),
    surface = Color(0xFFFBFCF8),
    raised = Color(0xFFE9EDE6),
    hover = Color(0xFFDFE5DD),
    line = Color(0xFFC9D0C8),
    ink = Color(0xFF202623),
    sub = Color(0xFF4E5A53),
    dim = Color(0xFF5D6862),
    accent = Color(0xFF344F9E),
    primary = Color(0xFF3854A5),
    onPrimary = Color(0xFFFFFFFF),
    bluewash = Color(0xFFDDE6FF),
    green = Color(0xFF236C49),
    amber = Color(0xFF805004),
    red = Color(0xFFA32834),
    violet = Color(0xFF6545AB),
    code = Color(0xFFEDF0EB),
)

val AmoledDcColors = DarkDcColors.copy(
    bg = Color(0xFF000000),
    code = Color(0xFF050605),
    surface = Color(0xFF121412),
    raised = Color(0xFF1C1E1C),
)

val LocalDcColors = staticCompositionLocalOf { DarkDcColors }

// Translucent mixes that replace the mockup's color-mix() helpers.
fun Color.dcTintBg(): Color = copy(alpha = 0.09f)
fun Color.dcTintRow(): Color = copy(alpha = 0.12f)
fun Color.dcTintLine(): Color = copy(alpha = 0.25f)
fun Color.dcTintBorder(): Color = copy(alpha = 0.35f)
