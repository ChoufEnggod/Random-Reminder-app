package com.feng.randomreminder.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import com.feng.randomreminder.ui.animation.AppMotion
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.theme.AppSpacing

enum class AppButtonVariant {
    Primary,
    Secondary,
    Outline,
    Ghost
}

@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: AppButtonVariant = AppButtonVariant.Primary,
    shape: Shape = AppRadius.current.mediumShape,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = AppSpacing.current.large,
        vertical = AppSpacing.current.small
    ),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.97f else 1f,
        animationSpec = AppMotion.quickSpec(),
        label = "app-button-press-scale"
    )
    val animatedModifier = modifier.graphicsLayer {
        scaleX = pressScale
        scaleY = pressScale
    }

    when (variant) {
        AppButtonVariant.Primary -> Button(
            onClick = onClick,
            modifier = animatedModifier,
            enabled = enabled,
            interactionSource = interactionSource,
            shape = shape,
            contentPadding = contentPadding,
            content = content
        )

        AppButtonVariant.Secondary -> Button(
            onClick = onClick,
            modifier = animatedModifier,
            enabled = enabled,
            interactionSource = interactionSource,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.primary
            ),
            contentPadding = contentPadding,
            content = content
        )

        AppButtonVariant.Outline -> OutlinedButton(
            onClick = onClick,
            modifier = animatedModifier,
            enabled = enabled,
            interactionSource = interactionSource,
            shape = shape,
            contentPadding = contentPadding,
            content = content
        )

        AppButtonVariant.Ghost -> TextButton(
            onClick = onClick,
            modifier = animatedModifier,
            enabled = enabled,
            interactionSource = interactionSource,
            shape = shape,
            contentPadding = contentPadding,
            content = content
        )
    }
}
