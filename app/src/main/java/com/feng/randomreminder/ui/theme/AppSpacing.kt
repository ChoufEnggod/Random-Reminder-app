package com.feng.randomreminder.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class AppSpacingScale(
    val none: Dp = 0.dp,
    val extraSmall: Dp = 4.dp,
    val small: Dp = 8.dp,
    val medium: Dp = 12.dp,
    val large: Dp = 16.dp,
    val extraLarge: Dp = 24.dp,
    val section: Dp = 32.dp,
    val screen: Dp = 40.dp,
    val cardPadding: Dp = 16.dp,
    val compactCardPadding: Dp = 14.dp,
    val cardSpacing: Dp = 8.dp,
    val sectionSpacing: Dp = 16.dp,
    val contentSpacing: Dp = 8.dp,
    val supportingSpacing: Dp = 4.dp,
    val badgeHorizontalPadding: Dp = 10.dp,
    val badgeVerticalPadding: Dp = 4.dp
)

object AppSpacing {
    val current = AppSpacingScale()
}
