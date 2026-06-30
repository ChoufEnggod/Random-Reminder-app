package com.feng.randomreminder.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import com.feng.randomreminder.ui.theme.AppColors
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.theme.AppSpacing

enum class StatusBadgeTone {
    Neutral,
    Info,
    Success,
    Warning,
    Error
}

@Composable
fun StatusBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: StatusBadgeTone = StatusBadgeTone.Neutral,
    padding: PaddingValues = PaddingValues(
        horizontal = AppSpacing.current.badgeHorizontalPadding,
        vertical = AppSpacing.current.badgeVerticalPadding
    )
) {
    val colors = badgeColors(tone)

    Row(
        modifier = modifier
            .background(
                color = colors.container,
                shape = AppRadius.current.badgeShape
            )
            .padding(padding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            color = colors.content,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

private data class BadgeColors(
    val container: Color,
    val content: Color
)

@Composable
private fun badgeColors(tone: StatusBadgeTone): BadgeColors {
    val colorScheme = MaterialTheme.colorScheme
    val appColors = if (colorScheme.background.luminance() < 0.5f) {
        AppColors.dark
    } else {
        AppColors.light
    }

    return when (tone) {
        StatusBadgeTone.Neutral -> BadgeColors(
            container = colorScheme.surfaceVariant,
            content = colorScheme.onSurfaceVariant
        )

        StatusBadgeTone.Info -> BadgeColors(appColors.info, appColors.onInfo)
        StatusBadgeTone.Success -> BadgeColors(appColors.success, appColors.onSuccess)
        StatusBadgeTone.Warning -> BadgeColors(appColors.warning, appColors.onWarning)
        StatusBadgeTone.Error -> BadgeColors(appColors.error, appColors.onError)
    }
}
