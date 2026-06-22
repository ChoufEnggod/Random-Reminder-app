package com.feng.randomreminder.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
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
    shape: Shape = AppRadius.current.largeShape,
    contentPadding: PaddingValues = PaddingValues(AppSpacing.current.large),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    )

    val elevation: Dp = when (variant) {
        AppCardVariant.Elevated -> AppSpacing.current.extraSmall
        AppCardVariant.Filled,
        AppCardVariant.Outlined -> AppSpacing.current.none
    }

    Card(
        modifier = modifier,
        shape = shape,
        colors = colors,
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        border = if (variant == AppCardVariant.Outlined) {
            CardDefaults.outlinedCardBorder()
        } else {
            null
        }
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}
