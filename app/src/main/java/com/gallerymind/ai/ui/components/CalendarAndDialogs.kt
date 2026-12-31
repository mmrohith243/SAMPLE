package com.gallerymind.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmType
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarComponent(
    displayedMonth: YearMonth,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
    indicatorColors: Map<LocalDate, List<Color>> = emptyMap(),
) {
    val colors = GalleryMindTokens.colors
    val firstDay = displayedMonth.atDay(1)
    // Sunday-first grid matching Figma (`SMTWTFS`)
    val startOffset = firstDay.dayOfWeek.value % 7
    val daysInMonth = displayedMonth.lengthOfMonth()
    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7
    val today = LocalDate.now()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(GalleryMindTokens.CardRadius),
        color = colors.surface
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onPrevMonth),
                    contentAlignment = Alignment.Center
                ) {
                    Text("‹", fontSize = 26.sp, color = colors.primaryBlue)
                }
                Text(
                    text = "${displayedMonth.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${displayedMonth.year}",
                    style = GmType.SectionHeading,
                    color = colors.ink,
                    textAlign = TextAlign.Center
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onNextMonth),
                    contentAlignment = Alignment.Center
                ) {
                    Text("›", fontSize = 26.sp, color = colors.primaryBlue)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                    Text(
                        text = day,
                        style = GmType.Label,
                        color = colors.caption,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            for (week in 0 until totalCells / 7) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = week * 7 + col
                        val dayNum = cellIndex - startOffset + 1
                        if (dayNum < 1 || dayNum > daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f).height(42.dp))
                        } else {
                            val date = displayedMonth.atDay(dayNum)
                            val isSelected = date == selectedDate
                            val isToday = date == today
                            val dots = indicatorColors[date].orEmpty()
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectDate(date) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> colors.primaryBlue
                                                isToday -> colors.tintBlue
                                                else -> Color.Transparent
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = GmType.Label,
                                        color = when {
                                            isSelected -> Color.White
                                            isToday -> colors.primaryBlue
                                            else -> colors.ink
                                        }
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    dots.take(3).forEach { dotColor ->
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    confirmText: String = "Confirm",
    cancelText: String = "Cancel",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    content: (@Composable () -> Unit)? = null,
) {
    val colors = GalleryMindTokens.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            shadowElevation = 12.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(title, style = GmType.AppBarTitle, color = colors.ink)
                if (message.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(message, style = GmType.Body, color = colors.caption)
                }
                if (content != null) {
                    Spacer(Modifier.height(14.dp))
                    content()
                }
                Spacer(Modifier.height(20.dp))
                PrimaryButton(
                    text = confirmText,
                    onClick = onConfirm,
                    state = if (isDestructive) ButtonVisualState.ERROR else ButtonVisualState.DEFAULT
                )
                Spacer(Modifier.height(10.dp))
                SecondaryButton(
                    text = cancelText,
                    onClick = onDismiss
                )
            }
        }
    }
}

@Composable
fun InfoOverlayDialog(
    title: String,
    message: String,
    primaryText: String = "Continue",
    secondaryText: String? = "Cancel",
    onPrimary: () -> Unit,
    onDismiss: () -> Unit,
    content: (@Composable () -> Unit)? = null,
) {
    val colors = GalleryMindTokens.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            shadowElevation = 12.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(title, style = GmType.AppBarTitle, color = colors.ink)
                if (message.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(message, style = GmType.Body, color = colors.caption)
                }
                if (content != null) {
                    Spacer(Modifier.height(14.dp))
                    content()
                }
                Spacer(Modifier.height(20.dp))
                PrimaryButton(text = primaryText, onClick = onPrimary)
                if (secondaryText != null) {
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(text = secondaryText, onClick = onDismiss)
                }
            }
        }
    }
}

@Composable
fun SelectionOptionDialog(
    title: String,
    options: List<String>,
    selectedOption: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    InfoOverlayDialog(
        title = title,
        message = "",
        primaryText = "Done",
        secondaryText = "Cancel",
        onPrimary = onDismiss,
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                if (option == selectedOption) {
                    PrimaryButton(text = option, onClick = { onSelect(option) })
                } else {
                    SecondaryButton(text = option, onClick = { onSelect(option) })
                }
            }
        }
    }
}
