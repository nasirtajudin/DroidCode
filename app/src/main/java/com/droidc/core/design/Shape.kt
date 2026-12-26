package com.droidc.core.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Radius tokens from the prototype: r1 8 / r2 13 / r3 19 / r4 27, pills = 50%.
val DcShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(13.dp),
    large = RoundedCornerShape(19.dp),
    extraLarge = RoundedCornerShape(27.dp),
)

val PillShape = RoundedCornerShape(50)

object DcDimens {
    val s1 = 4.dp
    val s2 = 8.dp
    val s3 = 12.dp
    val s4 = 16.dp
    val s5 = 24.dp
    val pad = 16.dp
    val appbar = 52.dp
    val navItemMin = 49.dp
    val buttonMin = 36.dp
    val chipMin = 27.dp
    val iconButton = 35.dp
    val tile = 34.dp
}
