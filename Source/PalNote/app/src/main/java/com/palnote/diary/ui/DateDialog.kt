package com.palnote.diary.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private const val MOST_TEXT_SCALE = 1.5f

/** A calendar on paper. Its words grow less than others with the phone's text size, because its days have a fixed place. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(day: LocalDate, onChange: (LocalDate) -> Unit, onClose: () -> Unit) {
    val paper = DatePickerDefaults.colors(containerColor = LocalDiaryColors.current.paper)
    val picker = rememberDatePickerState(day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    val density = LocalDensity.current
    val calendarText = Density(density.density, density.fontScale.coerceAtMost(MOST_TEXT_SCALE))
    DatePickerDialog(
        onDismissRequest = onClose,
        confirmButton = {
            MainButton(
                stringResource(R.string.done),
                onClick = {
                    picker.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atOffset(ZoneOffset.UTC).toLocalDate()) }
                    onClose()
                },
                Modifier.padding(end = 16.dp, bottom = 16.dp),
            )
        },
        colors = paper,
    ) {
        CompositionLocalProvider(LocalDensity provides calendarText) {
            DatePicker(picker, showModeToggle = false, colors = paper)
        }
    }
}
