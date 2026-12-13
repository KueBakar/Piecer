package com.piecer.app.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.piecer.app.R
import com.piecer.app.ui.components.PiecerCard
import com.piecer.app.ui.components.PiecerCardVariant
import com.piecer.app.ui.components.ScrollEdgeFade
import com.piecer.app.ui.components.ScrollHeaderDivider
import com.piecer.app.ui.components.lazyListTopProgress
import com.piecer.app.ui.components.rememberFadeThresholdPx
import com.piecer.app.ui.theme.PiecerTheme
import com.piecer.app.util.ReminderScheduleCalculator
import com.piecer.app.util.ReminderTemplate
import com.piecer.app.util.ReminderTimeSlot
import java.util.Locale

private sealed interface ReminderTimeEditTarget {
    data class Slot(val index: Int, val hour: Int, val minute: Int) : ReminderTimeEditTarget
    data class QuietStart(val hour: Int, val minute: Int) : ReminderTimeEditTarget
    data class QuietEnd(val hour: Int, val minute: Int) : ReminderTimeEditTarget
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderSettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenReminderStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val spacing = PiecerTheme.spacing
    val colors = PiecerTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val config = remember(uiState.settings) { uiState.settings.toReminderConfig() }
    var timeEditTarget by remember { mutableStateOf<ReminderTimeEditTarget?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateReminderConfig(config.copy(enabled = true))
        }
    }

    val listState = rememberLazyListState()
    val fadeThresholdPx = rememberFadeThresholdPx()

    val dayLabels = remember {
        listOf(
            1 to R.string.reminder_day_mon,
            2 to R.string.reminder_day_tue,
            3 to R.string.reminder_day_wed,
            4 to R.string.reminder_day_thu,
            5 to R.string.reminder_day_fri,
            6 to R.string.reminder_day_sat,
            7 to R.string.reminder_day_sun
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(id = R.string.reminder_settings_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(id = R.string.action_back)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colorScheme.background,
                        scrolledContainerColor = colorScheme.background
                    )
                )
                ScrollHeaderDivider(
                    progressProvider = { lazyListTopProgress(listState, fadeThresholdPx) }
                )
            }
        }
    ) { innerPadding ->
        ScrollEdgeFade(
            listState = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = spacing.screenPadding,
                    end = spacing.screenPadding,
                    top = spacing.md,
                    bottom = spacing.xxl
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                item {
                    PiecerCard(variant = PiecerCardVariant.Light) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(id = R.string.reminder_settings_master_title),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.onCardLight
                                )
                                Text(
                                    text = stringResource(id = R.string.reminder_settings_master_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.enabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (!granted) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            return@Switch
                                        }
                                    }
                                    viewModel.updateReminderConfig(config.copy(enabled = enabled))
                                }
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(id = R.string.reminder_settings_templates_header),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(spacing.xs))
                    PiecerCard(variant = PiecerCardVariant.Light) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs)
                        ) {
                            val templates = listOf(
                                ReminderTemplate.ONCE_20_00 to R.string.reminder_template_once_20,
                                ReminderTemplate.THREE_TIMES to R.string.reminder_template_three_times,
                                ReminderTemplate.AFTER_MEALS to R.string.reminder_template_after_meals
                            )
                            templates.forEach { (template, labelRes) ->
                                OutlinedButton(
                                    onClick = {
                                        viewModel.updateReminderConfig(
                                            config.copy(
                                                enabled = true,
                                                slots = ReminderScheduleCalculator.applyTemplate(template)
                                            )
                                        )
                                    }
                                ) {
                                    Text(text = stringResource(id = labelRes))
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(id = R.string.reminder_settings_slots_header),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(spacing.xs))
                    PiecerCard(variant = PiecerCardVariant.Light) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            config.slots.forEachIndexed { index, slot ->
                                if (index > 0) {
                                    HorizontalDivider(color = colorScheme.outlineVariant)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = String.format(
                                            Locale.getDefault(),
                                            "%02d:%02d",
                                            slot.hour,
                                            slot.minute
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (slot.enabled) colors.onCardLight else colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                timeEditTarget = ReminderTimeEditTarget.Slot(
                                                    index = index,
                                                    hour = slot.hour,
                                                    minute = slot.minute
                                                )
                                            }
                                            .padding(vertical = spacing.xs)
                                    )
                                    if (config.slots.size > 1) {
                                        IconButton(
                                            onClick = {
                                                val updated = config.slots.filterIndexed { i, _ -> i != index }
                                                viewModel.updateReminderConfig(config.copy(slots = updated))
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(id = R.string.reminder_settings_delete_slot),
                                                tint = colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = slot.enabled,
                                        onCheckedChange = { checked ->
                                            val updated = config.slots.mapIndexed { i, item ->
                                                if (i == index) item.copy(enabled = checked) else item
                                            }
                                            viewModel.updateReminderConfig(config.copy(slots = updated))
                                        }
                                    )
                                }
                            }

                            if (config.slots.size < ReminderScheduleCalculator.MAX_SLOTS) {
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                OutlinedButton(
                                    onClick = {
                                        val nextHour = (config.slots.lastOrNull()?.hour?.plus(2) ?: 20) % 24
                                        val updated = config.slots + ReminderTimeSlot(
                                            id = config.slots.size,
                                            hour = nextHour,
                                            minute = 0,
                                            enabled = true
                                        )
                                        viewModel.updateReminderConfig(config.copy(slots = updated))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null
                                    )
                                    Text(
                                        text = stringResource(id = R.string.reminder_settings_add_slot),
                                        modifier = Modifier.padding(start = spacing.xs)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(id = R.string.reminder_settings_days_header),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(spacing.xs))
                    PiecerCard(variant = PiecerCardVariant.Light) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs)
                        ) {
                            dayLabels.forEach { (dayValue, labelRes) ->
                                val selected = dayValue in config.daysOfWeek
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val updatedDays = if (selected && config.daysOfWeek.size > 1) {
                                            config.daysOfWeek - dayValue
                                        } else {
                                            config.daysOfWeek + dayValue
                                        }
                                        viewModel.updateReminderConfig(config.copy(daysOfWeek = updatedDays))
                                    },
                                    label = { Text(text = stringResource(id = labelRes)) }
                                )
                            }
                        }
                    }
                }

                item {
                    PiecerCard(variant = PiecerCardVariant.Light) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(id = R.string.reminder_settings_repeat_header),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.onCardLight
                                    )
                                    Text(
                                        text = stringResource(id = R.string.reminder_settings_repeat_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = config.repeatEnabled,
                                    onCheckedChange = { checked ->
                                        viewModel.updateReminderConfig(config.copy(repeatEnabled = checked))
                                    }
                                )
                            }

                            if (config.repeatEnabled) {
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                Text(
                                    text = stringResource(id = R.string.reminder_settings_repeat_interval_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                    verticalArrangement = Arrangement.spacedBy(spacing.xs)
                                ) {
                                    listOf(30, 60, 120).forEach { mins ->
                                        FilterChip(
                                            selected = config.repeatIntervalMinutes == mins,
                                            onClick = {
                                                viewModel.updateReminderConfig(config.copy(repeatIntervalMinutes = mins))
                                            },
                                            label = {
                                                Text(text = stringResource(id = R.string.reminder_interval_minutes, mins))
                                            }
                                        )
                                    }
                                }

                                Text(
                                    text = stringResource(id = R.string.reminder_settings_repeat_max_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                    verticalArrangement = Arrangement.spacedBy(spacing.xs)
                                ) {
                                    (1..5).forEach { count ->
                                        FilterChip(
                                            selected = config.repeatMaxCount == count,
                                            onClick = {
                                                viewModel.updateReminderConfig(config.copy(repeatMaxCount = count))
                                            },
                                            label = {
                                                Text(text = stringResource(id = R.string.reminder_max_count_value, count))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    PiecerCard(variant = PiecerCardVariant.Light) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(id = R.string.reminder_settings_quiet_header),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.onCardLight
                                    )
                                    Text(
                                        text = stringResource(id = R.string.reminder_settings_quiet_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = config.quietHoursEnabled,
                                    onCheckedChange = { checked ->
                                        viewModel.updateReminderConfig(config.copy(quietHoursEnabled = checked))
                                    }
                                )
                            }

                            if (config.quietHoursEnabled) {
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            timeEditTarget = ReminderTimeEditTarget.QuietStart(
                                                hour = config.quietStartHour,
                                                minute = config.quietStartMinute
                                            )
                                        }
                                        .padding(vertical = spacing.xs),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.reminder_settings_quiet_start),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onCardLight
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.getDefault(),
                                            "%02d:%02d",
                                            config.quietStartHour,
                                            config.quietStartMinute
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colorScheme.primary
                                    )
                                }
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            timeEditTarget = ReminderTimeEditTarget.QuietEnd(
                                                hour = config.quietEndHour,
                                                minute = config.quietEndMinute
                                            )
                                        }
                                        .padding(vertical = spacing.xs),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.reminder_settings_quiet_end),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onCardLight
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.getDefault(),
                                            "%02d:%02d",
                                            config.quietEndHour,
                                            config.quietEndMinute
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    PiecerCard(variant = PiecerCardVariant.Light) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenReminderStatus)
                                .padding(vertical = spacing.xs),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(id = R.string.settings_reminder_status_title),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.onCardLight
                                )
                                Text(
                                    text = stringResource(id = R.string.settings_reminder_status_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    timeEditTarget?.let { target ->
        val (initHour, initMinute, titleRes) = when (target) {
            is ReminderTimeEditTarget.Slot -> Triple(target.hour, target.minute, R.string.settings_reminder_time_label)
            is ReminderTimeEditTarget.QuietStart -> Triple(target.hour, target.minute, R.string.reminder_settings_quiet_start)
            is ReminderTimeEditTarget.QuietEnd -> Triple(target.hour, target.minute, R.string.reminder_settings_quiet_end)
        }
        val timeState = rememberTimePickerState(
            initialHour = initHour,
            initialMinute = initMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { timeEditTarget = null },
            title = { Text(text = stringResource(id = titleRes)) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (target) {
                            is ReminderTimeEditTarget.Slot -> {
                                val updated = config.slots.mapIndexed { i, item ->
                                    if (i == target.index) {
                                        item.copy(hour = timeState.hour, minute = timeState.minute, enabled = true)
                                    } else {
                                        item
                                    }
                                }
                                viewModel.updateReminderConfig(config.copy(slots = updated))
                            }
                            is ReminderTimeEditTarget.QuietStart -> {
                                viewModel.updateReminderConfig(
                                    config.copy(
                                        quietStartHour = timeState.hour,
                                        quietStartMinute = timeState.minute
                                    )
                                )
                            }
                            is ReminderTimeEditTarget.QuietEnd -> {
                                viewModel.updateReminderConfig(
                                    config.copy(
                                        quietEndHour = timeState.hour,
                                        quietEndMinute = timeState.minute
                                    )
                                )
                            }
                        }
                        timeEditTarget = null
                    }
                ) {
                    Text(text = stringResource(id = R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { timeEditTarget = null }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            }
        )
    }
}
