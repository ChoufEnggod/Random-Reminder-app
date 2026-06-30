package com.feng.randomreminder.ui.screens.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.feng.randomreminder.data.repository.ReminderRecord
import com.feng.randomreminder.domain.model.AlertMode
import com.feng.randomreminder.domain.model.RandomReminderRule
import com.feng.randomreminder.domain.model.ReminderRule
import com.feng.randomreminder.domain.model.ReminderType
import com.feng.randomreminder.domain.model.RepeatRule
import com.feng.randomreminder.domain.model.ScheduledReminderRule
import com.feng.randomreminder.domain.model.TimeOfDay
import com.feng.randomreminder.domain.rule.RandomReminderValidator
import com.feng.randomreminder.domain.rule.RandomReminderValidationResult
import com.feng.randomreminder.domain.usecase.GetReminderDisplayTextUseCase
import com.feng.randomreminder.ui.components.AppButton
import com.feng.randomreminder.ui.components.AppButtonVariant
import com.feng.randomreminder.ui.components.AppCard
import com.feng.randomreminder.ui.components.StatusBadge
import com.feng.randomreminder.ui.components.StatusBadgeTone
import com.feng.randomreminder.ui.isOnceReminderExpired
import com.feng.randomreminder.ui.theme.AppRadius
import com.feng.randomreminder.ui.theme.AppSpacing
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

enum class ReminderEditorMode {
    Create,
    Edit
}

internal enum class ReminderScheduleType {
    Timed,
    Random
}

internal data class ReminderEditorVisibleFields(
    val showFixedTime: Boolean,
    val showRandomStartTime: Boolean,
    val showRandomEndTime: Boolean,
    val showRandomCount: Boolean,
    val showMinInterval: Boolean
)

internal data class ReminderEditorDefaultTimes(
    val fixedTime: String,
    val randomStartTime: String,
    val randomEndTime: String
)

private val RepeatRuleOptions = listOf("仅一次", "每天", "工作日", "周末", "每周")
private val AlertModeOptions = listOf(
    AlertMode.NORMAL,
    AlertMode.VIBRATE,
    AlertMode.RING_AND_VIBRATE
)
private val WeekdayOptions = listOf(
    WeekdayOption(dayOfWeek = 1, label = "周一"),
    WeekdayOption(dayOfWeek = 2, label = "周二"),
    WeekdayOption(dayOfWeek = 3, label = "周三"),
    WeekdayOption(dayOfWeek = 4, label = "周四"),
    WeekdayOption(dayOfWeek = 5, label = "周五"),
    WeekdayOption(dayOfWeek = 6, label = "周六"),
    WeekdayOption(dayOfWeek = 7, label = "周日")
)
private const val MinutesPerDay = 24 * 60
private const val WheelLoopItemCount = 720
private const val WheelCenterOffset = 2

private enum class TimeField {
    Fixed,
    Start,
    End
}

internal data class ClockSelection(
    val hour: Int,
    val minute: Int
)

private data class WeekdayOption(
    val dayOfWeek: Int,
    val label: String
)

@Composable
fun EditorScreen(
    modifier: Modifier = Modifier,
    mode: ReminderEditorMode = ReminderEditorMode.Edit,
    initialReminder: ReminderRecord? = null,
    onCreateReminder: suspend (content: String, rule: ReminderRule) -> Unit = { _, _ -> },
    onUpdateReminder: suspend (id: String, content: String, rule: ReminderRule) -> Unit = { _, _, _ -> },
    onSaveComplete: () -> Unit = {}
) {
    val title = when (mode) {
        ReminderEditorMode.Create -> "新建提醒"
        ReminderEditorMode.Edit -> "编辑提醒"
    }
    val actionText = when (mode) {
        ReminderEditorMode.Create -> "保存"
        ReminderEditorMode.Edit -> "更新"
    }
    val stateKey = "${mode.name}-${initialReminder?.id.orEmpty()}"
    val initialRule = initialReminder?.rule
    val defaultTimes = remember(stateKey) { defaultReminderEditorTimes(LocalTime.now()) }
    val defaultWeeklyDayOfWeek = remember(stateKey) {
        defaultReminderEditorWeeklyDayOfWeek(LocalDate.now())
    }
    val initialTimes = remember(stateKey, defaultTimes) {
        initialReminderEditorTimes(
            initialRule = initialRule,
            defaultTimes = defaultTimes
        )
    }
    val initialWeeklyDayOfWeek = remember(stateKey, defaultWeeklyDayOfWeek) {
        initialReminderEditorWeeklyDayOfWeek(
            initialRule = initialRule,
            defaultDayOfWeek = defaultWeeklyDayOfWeek
        )
    }
    val reminderEnabled = initialRule?.isEnabled ?: true
    var selectedTypeName by rememberSaveable(stateKey, "selectedType") {
        mutableStateOf(
            when (initialRule?.type) {
                ReminderType.RANDOM -> ReminderScheduleType.Random.name
                else -> ReminderScheduleType.Timed.name
            }
        )
    }
    val selectedType = ReminderScheduleType.valueOf(selectedTypeName)
    var reminderTitle by rememberSaveable(stateKey, "title") {
        mutableStateOf(initialReminder?.title.orEmpty())
    }
    var reminderContent by rememberSaveable(stateKey, "content") {
        mutableStateOf(initialReminder?.content.orEmpty())
    }
    var repeatRule by rememberSaveable(stateKey, "repeatRule") {
        mutableStateOf(initialRule?.repeatRule?.toEditorDisplayText() ?: "每天")
    }
    var selectedAlertModeName by rememberSaveable(stateKey, "alertMode") {
        mutableStateOf((initialRule?.alertMode ?: AlertMode.NORMAL).name)
    }
    val selectedAlertMode = selectedAlertModeName.toAlertMode()
    var weeklyDayOfWeek by rememberSaveable(stateKey, "weeklyDayOfWeek") {
        mutableStateOf(initialWeeklyDayOfWeek)
    }
    var showRepeatRuleDialog by rememberSaveable(stateKey, "repeatDialog") { mutableStateOf(false) }
    var fixedTime by rememberSaveable(stateKey, "fixedTime") {
        mutableStateOf(initialTimes.fixedTime)
    }
    var startTime by rememberSaveable(stateKey, "startTime") {
        mutableStateOf(initialTimes.randomStartTime)
    }
    var endTime by rememberSaveable(stateKey, "endTime") {
        mutableStateOf(initialTimes.randomEndTime)
    }
    var timeFieldName by rememberSaveable(stateKey, "timeField") { mutableStateOf<String?>(null) }
    var randomCount by rememberSaveable(stateKey, "randomCount") {
        mutableStateOf(((initialRule as? RandomReminderRule)?.triggerCount ?: 3).toString())
    }
    var minInterval by rememberSaveable(stateKey, "minInterval") {
        mutableStateOf(((initialRule as? RandomReminderRule)?.minIntervalMinutes ?: 30).toString())
    }
    val visibleFields = selectedType.visibleFields()
    val switchScheduleType: (ReminderScheduleType) -> Unit = { nextType ->
        selectedTypeName = nextType.name
        timeFieldName = null
        when (nextType) {
            ReminderScheduleType.Timed -> {
                fixedTime = fixedTime.takeIf { it.toTimeOfDay() != null } ?: defaultTimes.fixedTime
            }

            ReminderScheduleType.Random -> {
                startTime = startTime.takeIf { it.toTimeOfDay() != null } ?: defaultTimes.randomStartTime
                endTime = endTime.takeIf { it.toTimeOfDay() != null } ?: defaultTimes.randomEndTime
                randomCount = randomCount.takeIf { it.toIntOrNull()?.let { count -> count > 0 } == true } ?: "3"
                minInterval = minInterval.takeIf { it.toIntOrNull()?.let { interval -> interval >= 0 } == true } ?: "30"
            }
        }
    }
    val coroutineScope = rememberCoroutineScope()
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    val showMessage: (String) -> Unit = { message ->
        feedbackMessage = message
    }
    val validateForm = {
        validateReminderForm(
            mode = mode,
            selectedType = selectedType,
            title = reminderTitle,
            repeatRule = repeatRule,
            fixedTime = fixedTime,
            startTime = startTime,
            endTime = endTime,
            randomCount = randomCount,
            minInterval = minInterval,
            weeklyDayOfWeek = weeklyDayOfWeek,
            isEnabled = reminderEnabled,
            alertMode = selectedAlertMode,
            now = LocalTime.now()
        )
    }

    if (showRepeatRuleDialog) {
        RepeatRuleDialog(
            selectedRule = repeatRule,
            onDismiss = { showRepeatRuleDialog = false },
            onSelect = { rule ->
                repeatRule = rule
                showRepeatRuleDialog = false
            }
        )
    }
    val activeTimeField = timeFieldName?.let { TimeField.valueOf(it) }
    if (activeTimeField != null) {
        val currentValue = when (activeTimeField) {
            TimeField.Fixed -> fixedTime
            TimeField.Start -> startTime
            TimeField.End -> endTime
        }
        val fieldTitle = when (activeTimeField) {
            TimeField.Fixed -> "固定时间"
            TimeField.Start -> "开始时间"
            TimeField.End -> "结束时间"
        }
        TimePickerDialog(
            title = fieldTitle,
            value = currentValue,
            onDismiss = { timeFieldName = null },
            onConfirm = { selectedTime ->
                when (activeTimeField) {
                    TimeField.Fixed -> fixedTime = selectedTime
                    TimeField.Start -> startTime = selectedTime
                    TimeField.End -> endTime = selectedTime
                }
                timeFieldName = null
            }
        )
    }

    LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null) {
            kotlinx.coroutines.delay(3_000)
            feedbackMessage = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize(),
            contentPadding = PaddingValues(AppSpacing.current.extraLarge),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.current.large)
        ) {
            item {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            item {
                AppCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = AppRadius.current.largeShape
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
                    ) {
                        Text(
                            text = "提醒类型",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.current.small)
                        ) {
                            ModeChip(
                                text = "定时提醒",
                                selected = selectedType == ReminderScheduleType.Timed,
                                onClick = { switchScheduleType(ReminderScheduleType.Timed) }
                            )
                            ModeChip(
                                text = "随机提醒",
                                selected = selectedType == ReminderScheduleType.Random,
                                onClick = { switchScheduleType(ReminderScheduleType.Random) }
                            )
                        }

                        ReminderBaseFields(
                            title = reminderTitle,
                            onTitleChange = { reminderTitle = it },
                            content = reminderContent,
                            onContentChange = { reminderContent = it },
                            repeatRule = repeatRule.toEditorDisplayValue(weeklyDayOfWeek),
                            onRepeatRuleClick = { showRepeatRuleDialog = true }
                        )
                        AlertModeFields(
                            selectedAlertMode = selectedAlertMode,
                            onSelect = { selectedAlertModeName = it.name }
                        )

                        if (repeatRule == "每周") {
                            WeeklyDayFields(
                                selectedDayOfWeek = weeklyDayOfWeek,
                                onDaySelected = { weeklyDayOfWeek = it }
                            )
                        }

                        key(selectedType) {
                            when (selectedType) {
                                ReminderScheduleType.Timed -> if (visibleFields.showFixedTime) {
                                    TimedReminderFields(
                                        fixedTime = fixedTime,
                                        onFixedTimeClick = { timeFieldName = TimeField.Fixed.name }
                                    )
                                }

                                ReminderScheduleType.Random -> if (
                                    visibleFields.showRandomStartTime &&
                                    visibleFields.showRandomEndTime &&
                                    visibleFields.showRandomCount &&
                                    visibleFields.showMinInterval
                                ) {
                                    RandomReminderFields(
                                        startTime = startTime,
                                        onStartTimeClick = { timeFieldName = TimeField.Start.name },
                                        endTime = endTime,
                                        onEndTimeClick = { timeFieldName = TimeField.End.name },
                                        randomCount = randomCount,
                                        onRandomCountChange = { randomCount = it },
                                        minInterval = minInterval,
                                        onMinIntervalChange = { minInterval = it }
                                    )
                                }
                            }
                        }

                        AppButton(
                            onClick = {
                                when (val result = validateForm()) {
                                    is ReminderFormValidationResult.Invalid -> showMessage(result.message)
                                    is ReminderFormValidationResult.Valid -> {
                                        coroutineScope.launch {
                                            if (mode == ReminderEditorMode.Create) {
                                                onCreateReminder(reminderContent, result.rule)
                                            } else {
                                                val reminderId = initialReminder?.id
                                                if (reminderId == null) {
                                                    showMessage("未找到要更新的提醒。")
                                                    return@launch
                                                }
                                                onUpdateReminder(reminderId, reminderContent, result.rule)
                                            }
                                            onSaveComplete()
                                        }
                                    }
                                }
                            },
                            shape = AppRadius.current.pillShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = actionText)
                        }
                    }
                }
            }
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = feedbackMessage != null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(
                    horizontal = AppSpacing.current.large,
                    vertical = AppSpacing.current.large
                ),
            enter = androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.fadeOut()
        ) {
            EditorFeedbackBanner(message = feedbackMessage.orEmpty())
        }
    }
}

@Composable
private fun EditorFeedbackBanner(message: String) {
    Surface(
        shape = AppRadius.current.pillShape,
        color = MaterialTheme.colorScheme.inverseSurface,
        tonalElevation = AppSpacing.current.extraSmall,
        shadowElevation = AppSpacing.current.small
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(
                horizontal = AppSpacing.current.large,
                vertical = AppSpacing.current.medium
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.inverseOnSurface
        )
    }
}

@Composable
private fun ModeChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = text) },
        shape = AppRadius.current.pillShape
    )
}

@Composable
private fun ReminderBaseFields(
    title: String,
    onTitleChange: (String) -> Unit,
    content: String,
    onContentChange: (String) -> Unit,
    repeatRule: String,
    onRepeatRuleClick: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
    ) {
        EditorTextField(
            value = title,
            onValueChange = onTitleChange,
            label = "标题"
        )
        EditorTextField(
            value = content,
            onValueChange = onContentChange,
            label = "内容",
            minLines = 3
        )
        RepeatRuleRow(
            value = repeatRule,
            onClick = onRepeatRuleClick
        )
    }
}

@Composable
private fun TimedReminderFields(
    fixedTime: String,
    onFixedTimeClick: () -> Unit
) {
    SelectionRow(
        label = "固定时间",
        value = fixedTime,
        onClick = onFixedTimeClick
    )
}

@Composable
private fun RandomReminderFields(
    startTime: String,
    onStartTimeClick: () -> Unit,
    endTime: String,
    onEndTimeClick: () -> Unit,
    randomCount: String,
    onRandomCountChange: (String) -> Unit,
    minInterval: String,
    onMinIntervalChange: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
    ) {
        Text(
            text = "随机提醒只显示时间范围和次数，不展示具体触发时间。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SelectionRow(
            label = "开始时间",
            value = startTime,
            onClick = onStartTimeClick
        )
        SelectionRow(
            label = "结束时间",
            value = endTime,
            onClick = onEndTimeClick
        )
        EditorTextField(
            value = randomCount,
            onValueChange = onRandomCountChange,
            label = "随机次数",
            keyboardType = KeyboardType.Number
        )
        EditorTextField(
            value = minInterval,
            onValueChange = onMinIntervalChange,
            label = "最小间隔（分钟）",
            keyboardType = KeyboardType.Number
        )
    }
}

@Composable
private fun AlertModeFields(
    selectedAlertMode: AlertMode,
    onSelect: (AlertMode) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.small)
    ) {
        Text(
            text = "提醒方式",
            style = MaterialTheme.typography.bodyLarge
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.current.small)
        ) {
            AlertModeOptions.forEach { option ->
                ModeChip(
                    text = option.toEditorDisplayText(),
                    selected = selectedAlertMode == option,
                    onClick = { onSelect(option) }
                )
            }
        }
    }
}

@Composable
private fun RepeatRuleRow(
    value: String,
    onClick: () -> Unit
) {
    SelectionRow(
        label = "重复规则",
        value = value,
        onClick = onClick
    )
}

@Composable
private fun WeeklyDayFields(
    selectedDayOfWeek: Int,
    onDaySelected: (Int) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.small)
    ) {
        Text(
            text = "每周几",
            style = MaterialTheme.typography.bodyLarge
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.current.small)
        ) {
            WeekdayOptions.take(4).forEach { option ->
                ModeChip(
                    text = option.label,
                    selected = selectedDayOfWeek == option.dayOfWeek,
                    onClick = { onDaySelected(option.dayOfWeek) }
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.current.small)
        ) {
            WeekdayOptions.drop(4).forEach { option ->
                ModeChip(
                    text = option.label,
                    selected = selectedDayOfWeek == option.dayOfWeek,
                    onClick = { onDaySelected(option.dayOfWeek) }
                )
            }
        }
    }
}

@Composable
private fun SelectionRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = AppSpacing.current.medium),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.current.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "›",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TimePickerDialog(
    title: String,
    value: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val initialSelection = remember(value) {
        parseClockSelection(value)
    }
    val hourValues = remember { (0..23).toList() }
    val minuteValues = remember { (0..59).toList() }
    var selectedHour by rememberSaveable(value, "hour") {
        mutableStateOf(initialSelection.hour)
    }
    var selectedMinute by rememberSaveable(value, "minute") {
        mutableStateOf(initialSelection.minute)
    }
    val displayTime = formatClockTime(selectedHour, selectedMinute)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = AppRadius.current.extraLargeShape,
        title = { Text(text = title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = displayTime,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        AppSpacing.current.medium,
                        Alignment.CenterHorizontally
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimeWheelColumn(
                        label = "小时",
                        values = hourValues,
                        selectedValue = selectedHour,
                        onSelect = { selectedHour = it }
                    )
                    TimeWheelColumn(
                        label = "分钟",
                        values = minuteValues,
                        selectedValue = selectedMinute,
                        onSelect = { selectedMinute = it }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(displayTime) }) {
                Text(text = "确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "取消")
            }
        }
    )
}

@Composable
private fun TimeWheelColumn(
    label: String,
    values: List<Int>,
    selectedValue: Int,
    onSelect: (Int) -> Unit
) {
    val selectedIndex = values.indexOf(selectedValue).coerceAtLeast(0)
    val loopAnchor = (WheelLoopItemCount / 2).let { center ->
        center - (center % values.size)
    }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (loopAnchor + selectedIndex - WheelCenterOffset)
            .coerceIn(0, WheelLoopItemCount - 1)
    )

    LaunchedEffect(listState, values) {
        snapshotFlow { listState.firstVisibleItemIndex + WheelCenterOffset }
            .map { centeredIndex -> values[centeredIndex.toLoopedValueIndex(values.size)] }
            .distinctUntilChanged()
            .collect { value -> onSelect(value) }
    }

    Column(
        modifier = Modifier.width(104.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.small)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            shape = AppRadius.current.extraLargeShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .height(180.dp)
                    .padding(
                        horizontal = AppSpacing.current.small,
                        vertical = AppSpacing.current.small
                    ),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.extraSmall)
            ) {
                items(
                    count = WheelLoopItemCount,
                    key = { index -> "$label-$index" }
                ) { index ->
                    val value = values[index.toLoopedValueIndex(values.size)]
                    TimeWheelItem(
                        value = value,
                        selected = value == selectedValue,
                        onClick = { onSelect(value) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeWheelItem(
    value: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val itemColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val textColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = AppRadius.current.pillShape,
        color = itemColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AppSpacing.current.small),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value.toClockPart(),
                style = MaterialTheme.typography.titleMedium,
                color = textColor
            )
        }
    }
}

@Composable
private fun RepeatRuleDialog(
    selectedRule: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = AppRadius.current.extraLargeShape,
        title = { Text(text = "重复规则") },
        text = {
            Column {
                RepeatRuleOptions.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(vertical = AppSpacing.current.medium),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        if (option == selectedRule) {
                            Text(
                                text = "已选",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "关闭")
            }
        }
    )
}

@Composable
private fun EditorTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(text = label) },
        placeholder = if (placeholder == null) {
            null
        } else {
            { Text(text = placeholder) }
        },
        minLines = minLines,
        shape = AppRadius.current.largeShape,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = minLines == 1
    )
}

internal fun ReminderScheduleType.visibleFields(): ReminderEditorVisibleFields =
    when (this) {
        ReminderScheduleType.Timed -> ReminderEditorVisibleFields(
            showFixedTime = true,
            showRandomStartTime = false,
            showRandomEndTime = false,
            showRandomCount = false,
            showMinInterval = false
        )

        ReminderScheduleType.Random -> ReminderEditorVisibleFields(
            showFixedTime = false,
            showRandomStartTime = true,
            showRandomEndTime = true,
            showRandomCount = true,
            showMinInterval = true
        )
    }

internal fun defaultReminderEditorTimes(now: LocalTime): ReminderEditorDefaultTimes {
    val roundedMinuteOfDay = (now.hour * 60 + now.minute + 1)
        .coerceAtMost(MinutesPerDay - 1)
    val randomEndMinuteOfDay = (roundedMinuteOfDay + 60).coerceAtMost(MinutesPerDay - 1)
    val randomStartMinuteOfDay = if (roundedMinuteOfDay < randomEndMinuteOfDay) {
        roundedMinuteOfDay
    } else {
        (randomEndMinuteOfDay - 1).coerceAtLeast(0)
    }
    return ReminderEditorDefaultTimes(
        fixedTime = formatMinuteOfDay(roundedMinuteOfDay),
        randomStartTime = formatMinuteOfDay(randomStartMinuteOfDay),
        randomEndTime = formatMinuteOfDay(randomEndMinuteOfDay)
    )
}

internal fun initialReminderEditorTimes(
    initialRule: ReminderRule?,
    defaultTimes: ReminderEditorDefaultTimes
): ReminderEditorDefaultTimes =
    ReminderEditorDefaultTimes(
        fixedTime = (initialRule as? ScheduledReminderRule)?.triggerTime?.toDisplayText()
            ?: defaultTimes.fixedTime,
        randomStartTime = (initialRule as? RandomReminderRule)?.startTime?.toDisplayText()
            ?: defaultTimes.randomStartTime,
        randomEndTime = (initialRule as? RandomReminderRule)?.endTime?.toDisplayText()
            ?: defaultTimes.randomEndTime
    )

internal fun defaultReminderEditorWeeklyDayOfWeek(today: LocalDate): Int =
    today.dayOfWeek.value

internal fun initialReminderEditorWeeklyDayOfWeek(
    initialRule: ReminderRule?,
    defaultDayOfWeek: Int
): Int =
    initialRule
        ?.repeatRule
        ?.singleWeeklyDayOfWeek()
        ?: defaultDayOfWeek.coerceIn(1, 7)

internal fun validateReminderForm(
    mode: ReminderEditorMode,
    selectedType: ReminderScheduleType,
    title: String,
    repeatRule: String,
    fixedTime: String,
    startTime: String,
    endTime: String,
    randomCount: String,
    minInterval: String,
    weeklyDayOfWeek: Int = 1,
    isEnabled: Boolean,
    alertMode: AlertMode = AlertMode.NORMAL,
    now: LocalTime = LocalTime.now()
): ReminderFormValidationResult {
    if (title.isBlank()) {
        return ReminderFormValidationResult.Invalid("请输入提醒标题。")
    }

    val ruleResult = when (selectedType) {
        ReminderScheduleType.Timed -> buildScheduledReminderRule(
            mode = mode,
            title = title,
            repeatRule = repeatRule,
            fixedTime = fixedTime,
            weeklyDayOfWeek = weeklyDayOfWeek,
            isEnabled = isEnabled,
            alertMode = alertMode
        )

        ReminderScheduleType.Random -> buildRandomReminderRule(
            mode = mode,
            title = title,
            repeatRule = repeatRule,
            startTime = startTime,
            endTime = endTime,
            randomCount = randomCount,
            minInterval = minInterval,
            weeklyDayOfWeek = weeklyDayOfWeek,
            isEnabled = isEnabled,
            alertMode = alertMode
        )
    }

    val validRule = when (ruleResult) {
        is ReminderRuleBuildResult.Invalid -> {
            return ReminderFormValidationResult.Invalid(ruleResult.message)
        }

        is ReminderRuleBuildResult.Valid -> ruleResult.rule
    }

    return ReminderFormValidationResult.Valid(
        rule = validRule,
        message = when {
            mode == ReminderEditorMode.Create &&
                validRule is ScheduledReminderRule &&
                validRule.repeatRule == RepeatRule.Once &&
                validRule.triggerTime.toMinuteOfDay() <= now.toMinuteOfDay() ->
                "已安排至明天 ${validRule.triggerTime.toDisplayText()}"
            mode == ReminderEditorMode.Create -> "保存成功。"
            mode == ReminderEditorMode.Edit -> "更新成功。"
            else -> "保存成功。"
        }
    )
}

internal fun buildScheduledReminderRule(
    mode: ReminderEditorMode,
    title: String,
    repeatRule: String,
    fixedTime: String,
    weeklyDayOfWeek: Int = 1,
    isEnabled: Boolean,
    alertMode: AlertMode = AlertMode.NORMAL
): ReminderRuleBuildResult {
    val triggerTime = fixedTime.toTimeOfDay()
        ?: return ReminderRuleBuildResult.Invalid("时间格式无效。")
    val domainRepeatRule = repeatRule.toDomainRepeatRule(weeklyDayOfWeek)

    return ReminderRuleBuildResult.Valid(
        ScheduledReminderRule(
            id = mode.formRuleId(),
            title = title.trim(),
            triggerTime = triggerTime,
            repeatRule = domainRepeatRule,
            isEnabled = isEnabled,
            alertMode = alertMode
        )
    )
}

internal fun buildRandomReminderRule(
    mode: ReminderEditorMode,
    title: String,
    repeatRule: String,
    startTime: String,
    endTime: String,
    randomCount: String,
    minInterval: String,
    weeklyDayOfWeek: Int = 1,
    isEnabled: Boolean,
    alertMode: AlertMode = AlertMode.NORMAL
): ReminderRuleBuildResult {
    val start = startTime.toTimeOfDay()
        ?: return ReminderRuleBuildResult.Invalid("时间格式无效。")
    val end = endTime.toTimeOfDay()
        ?: return ReminderRuleBuildResult.Invalid("时间格式无效。")
    val count = randomCount.toIntOrNull() ?: 0
    val interval = minInterval.toIntOrNull() ?: -1
    val rule = RandomReminderRule(
        id = mode.formRuleId(),
        title = title.trim(),
        startTime = start,
        endTime = end,
        triggerCount = count,
        minIntervalMinutes = interval,
        repeatRule = repeatRule.toDomainRepeatRule(weeklyDayOfWeek),
        isEnabled = isEnabled,
        alertMode = alertMode
    )

    val validationResult = RandomReminderValidator().validate(
        startTime = rule.startTime,
        endTime = rule.endTime,
        triggerCount = rule.triggerCount,
        minIntervalMinutes = rule.minIntervalMinutes
    )

    return when (validationResult) {
        RandomReminderValidationResult.Valid -> {
            ReminderRuleBuildResult.Valid(rule)
        }

        is RandomReminderValidationResult.Invalid -> {
            ReminderRuleBuildResult.Invalid(validationResult.error.message)
        }
    }
}

private fun String.toTimeOfDay(): TimeOfDay? {
    val parts = trim().split(":")
    if (parts.size != 2) {
        return null
    }
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    val time = TimeOfDay(hour = hour, minute = minute)
    return if (time.isValid) time else null
}

private fun String.toDomainRepeatRule(weeklyDayOfWeek: Int): RepeatRule =
    when (this) {
        "仅一次" -> RepeatRule.Once
        "每天" -> RepeatRule.Daily
        "工作日" -> RepeatRule.Weekly(setOf(1, 2, 3, 4, 5))
        "周末" -> RepeatRule.Weekly(setOf(6, 7))
        "每周" -> RepeatRule.Weekly(setOf(weeklyDayOfWeek.coerceIn(1, 7)))
        else -> RepeatRule.Daily
    }

private fun String.toAlertMode(): AlertMode =
    AlertMode.entries.firstOrNull { it.name == this } ?: AlertMode.NORMAL

private fun ReminderEditorMode.formRuleId(): String =
    when (this) {
        ReminderEditorMode.Create -> "draft-create-reminder"
        ReminderEditorMode.Edit -> "draft-edit-reminder"
    }

internal sealed interface ReminderFormValidationResult {
    val message: String

    data class Valid(
        val rule: ReminderRule,
        override val message: String
    ) : ReminderFormValidationResult

    data class Invalid(override val message: String) : ReminderFormValidationResult
}

internal sealed interface ReminderRuleBuildResult {
    data class Valid(val rule: ReminderRule) : ReminderRuleBuildResult
    data class Invalid(val message: String) : ReminderRuleBuildResult
}

private fun parseClockMinutes(value: String): Int? {
    val parts = value.trim().split(":")
    if (parts.size != 2) {
        return null
    }
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) {
        return null
    }
    return hour * 60 + minute
}

private fun LocalTime.toMinuteOfDay(): Int = hour * 60 + minute

internal fun parseClockSelection(value: String): ClockSelection {
    val parsedMinutes = parseClockMinutes(value) ?: 9 * 60
    return ClockSelection(
        hour = parsedMinutes / 60,
        minute = parsedMinutes % 60
    )
}

internal fun formatClockTime(hour: Int, minute: Int): String {
    return "${hour.coerceIn(0, 23).toClockPart()}:${minute.coerceIn(0, 59).toClockPart()}"
}

private fun formatMinuteOfDay(minuteOfDay: Int): String {
    val safeMinuteOfDay = minuteOfDay.coerceIn(0, MinutesPerDay - 1)
    return formatClockTime(
        hour = safeMinuteOfDay / 60,
        minute = safeMinuteOfDay % 60
    )
}

internal fun Int.toLoopedValueIndex(valueCount: Int): Int {
    if (valueCount <= 0) {
        return 0
    }
    return ((this % valueCount) + valueCount) % valueCount
}

private fun Int.toClockPart(): String {
    return "%02d".format(this)
}

private fun String.toEditorDisplayValue(weeklyDayOfWeek: Int): String =
    if (this == "每周") {
        "每周${weeklyDayOfWeek.toWeekdayText()}"
    } else {
        this
    }

private fun RepeatRule.toEditorDisplayText(): String =
    when (this) {
        RepeatRule.Once -> "仅一次"
        RepeatRule.Daily -> "每天"
        is RepeatRule.Weekly -> when (daysOfWeek) {
            setOf(1, 2, 3, 4, 5) -> "工作日"
            setOf(6, 7) -> "周末"
            else -> "每周"
        }
    }

private fun RepeatRule.singleWeeklyDayOfWeek(): Int? =
    (this as? RepeatRule.Weekly)
        ?.daysOfWeek
        ?.singleOrNull()
        ?.takeIf { it in 1..7 }

private fun Int.toWeekdayText(): String =
    when (this) {
        1 -> "一"
        2 -> "二"
        3 -> "三"
        4 -> "四"
        5 -> "五"
        6 -> "六"
        7 -> "日"
        else -> "?"
    }

private fun RepeatRule.toDetailRepeatText(): String =
    when (this) {
        RepeatRule.Once -> "仅一次"
        RepeatRule.Daily -> "每天"
        is RepeatRule.Weekly -> when (daysOfWeek) {
            setOf(1, 2, 3, 4, 5) -> "工作日"
            setOf(6, 7) -> "周末"
            else -> daysOfWeek
                .sorted()
                .joinToString(prefix = "每周", separator = "、") { it.toWeekdayText() }
        }
    }

private fun AlertMode.toEditorDisplayText(): String =
    when (this) {
        AlertMode.NORMAL -> "普通"
        AlertMode.VIBRATE -> "震动"
        AlertMode.RING_AND_VIBRATE -> "响铃 + 震动"
    }

@Composable
fun ReminderDetailScreen(
    modifier: Modifier = Modifier,
    reminder: ReminderRecord? = null,
    onOpenEditReminder: () -> Unit = {},
    onUpdateEnabled: suspend (String, Boolean) -> Unit = { _, _ -> },
    onDeleteReminder: suspend (String) -> Unit = {},
    onDeleteComplete: () -> Unit = {}
) {
    val displayTextUseCase = remember { GetReminderDisplayTextUseCase() }
    val coroutineScope = rememberCoroutineScope()
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    if (reminder == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(AppSpacing.current.extraLarge),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.current.large)
        ) {
            Text(
                text = "提醒详情",
                style = MaterialTheme.typography.headlineMedium
            )
            AppCard(
                modifier = Modifier.fillMaxWidth(),
                shape = AppRadius.current.largeShape
            ) {
                Text(
                    text = "未找到这个提醒。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }
    val rule = reminder.rule
    val isOnceExpired = reminder.isOnceReminderExpired(System.currentTimeMillis())
    val detailStatusText = when {
        isOnceExpired -> "已过期"
        rule.isEnabled -> "已启用"
        else -> "已暂停"
    }
    val timeRuleText = if (isOnceExpired) {
        displayTextUseCase(rule).replace("已启用", "已过期")
    } else {
        displayTextUseCase(rule)
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            shape = AppRadius.current.extraLargeShape,
            title = { Text(text = "删除提醒？") },
            text = {
                Text(
                    text = "删除后，这条提醒将不再显示在提醒列表中。",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        coroutineScope.launch {
                            onDeleteReminder(reminder.id)
                            onDeleteComplete()
                        }
                    }
                ) {
                    Text(text = "删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = "取消")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AppSpacing.current.extraLarge),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.current.large)
    ) {
        Text(
            text = "提醒详情",
            style = MaterialTheme.typography.headlineMedium
        )

        AppCard(
            modifier = Modifier.fillMaxWidth(),
            shape = AppRadius.current.largeShape
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.current.medium)
            ) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium
                )
                DetailRow(label = "内容", value = reminder.content.ifBlank { "无" })
                DetailRow(
                    label = "提醒类型",
                    value = when (rule.type) {
                        ReminderType.SCHEDULED -> "定时提醒"
                        ReminderType.RANDOM -> "随机提醒"
                    }
                )
                DetailRow(label = "重复规则", value = rule.repeatRule.toDetailRepeatText())
                DetailRow(label = "提醒方式", value = rule.alertMode.toEditorDisplayText())
                DetailRow(label = "时间规则", value = timeRuleText)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "状态",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StatusBadge(
                        text = detailStatusText,
                        tone = if (rule.isEnabled && !isOnceExpired) {
                            StatusBadgeTone.Success
                        } else {
                            StatusBadgeTone.Neutral
                        }
                    )
                }
                AppButton(
                    onClick = onOpenEditReminder,
                    shape = AppRadius.current.pillShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "编辑")
                }
                if (!isOnceExpired) {
                    AppButton(
                        onClick = {
                            coroutineScope.launch {
                                onUpdateEnabled(reminder.id, !rule.isEnabled)
                            }
                        },
                        shape = AppRadius.current.pillShape,
                        variant = AppButtonVariant.Outline,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = if (rule.isEnabled) "暂停提醒" else "启用提醒")
                    }
                }
                AppButton(
                    onClick = { showDeleteDialog = true },
                    shape = AppRadius.current.pillShape,
                    variant = AppButtonVariant.Ghost,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "删除提醒")
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
