package com.feng.randomreminder.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class AppRadiusScale(
    val none: Dp = 0.dp,
    val small: Dp = 4.dp,
    val medium: Dp = 8.dp,
    val large: Dp = 12.dp,
    val extraLarge: Dp = 16.dp,
    val card: Dp = 16.dp,
    val pill: Dp = 999.dp
) {
    val smallShape: Shape = RoundedCornerShape(small)
    val mediumShape: Shape = RoundedCornerShape(medium)
    val largeShape: Shape = RoundedCornerShape(large)
    val extraLargeShape: Shape = RoundedCornerShape(extraLarge)
    val cardShape: Shape = RoundedCornerShape(card)
    val pillShape: Shape = RoundedCornerShape(pill)
    val badgeShape: Shape = pillShape
}

object AppRadius {
    val current = AppRadiusScale()
}
