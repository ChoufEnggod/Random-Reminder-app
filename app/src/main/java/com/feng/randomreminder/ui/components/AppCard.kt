package com.feng.randomreminder.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.theme.AppSpacing

enum class AppCardVariant {
    Filled,
    Elevated,
    Outlined
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    variant: AppCardVariant = AppCardVariant.Filled,
    shape: Shape = AppRadius.current.cardShape,
    containerColor: Color? = null,
    contentColor: Color? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(AppSpacing.current.cardPadding),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = shape,
        colors = appCardColors(containerColor, contentColor),
        elevation = CardDefaults.cardElevation(defaultElevation = appCardElevation(variant)),
        border = border ?: appCardBorder(variant)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun AppCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: AppCardVariant = AppCardVariant.Filled,
    shape: Shape = AppRadius.current.cardShape,
    containerColor: Color? = null,
    contentColor: Color? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(AppSpacing.current.cardPadding),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        colors = appCardColors(containerColor, contentColor),
        elevation = CardDefaults.cardElevation(defaultElevation = appCardElevation(variant)),
        border = border ?: appCardBorder(variant)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
private fun appCardColors(
    containerColor: Color?,
    contentColor: Color?
) = CardDefaults.cardColors(
    containerColor = containerColor ?: MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.24f),
    contentColor = contentColor ?: MaterialTheme.colorScheme.onSurface
)

@Composable
private fun appCardElevation(variant: AppCardVariant): Dp =
    when (variant) {
        AppCardVariant.Elevated -> AppSpacing.current.extraSmall
        AppCardVariant.Filled,
        AppCardVariant.Outlined -> AppSpacing.current.none
    }

@Composable
private fun appCardBorder(variant: AppCardVariant): BorderStroke? =
    when (variant) {
        AppCardVariant.Filled,
        AppCardVariant.Outlined -> BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(
                alpha = if (variant == AppCardVariant.Outlined) 0.46f else 0.34f
            )
        )

        AppCardVariant.Elevated -> null
    }
