package com.feng.randomreminder.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.feng.randomreminder.ui.theme.AppRadius

@Composable
fun SegmentedProgressBar(
    completedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    if (totalCount <= 0) {
        return
    }

    val safeCompletedCount = completedCount.coerceIn(0, totalCount)
    val completedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)

    if (totalCount <= MaxSegmentCount) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(totalCount) { index ->
                ProgressSegment(
                    color = if (index < safeCompletedCount) completedColor else trackColor
                )
            }
        }
    } else {
        ContinuousProgressBar(
            completedCount = safeCompletedCount,
            totalCount = totalCount,
            completedColor = completedColor,
            trackColor = trackColor,
            modifier = modifier
        )
    }
}

@Composable
private fun ProgressSegment(
    color: Color
) {
    Box(
        modifier = Modifier
            .width(16.dp)
            .height(5.dp)
            .clip(AppRadius.current.pillShape)
            .background(color)
    )
}

@Composable
private fun ContinuousProgressBar(
    completedCount: Int,
    totalCount: Int,
    completedColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val progress = (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(AppRadius.current.pillShape)
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress)
                .height(5.dp)
                .clip(AppRadius.current.pillShape)
                .background(completedColor)
        )
    }
}

private const val MaxSegmentCount = 8
