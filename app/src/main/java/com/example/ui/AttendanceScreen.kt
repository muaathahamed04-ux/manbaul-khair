package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.AppLanguage
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.Student
import com.example.model.UiState
import com.example.ui.components.EmptyMadrasaState
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentSelectorBar
import com.example.ui.theme.AbsentCrimson
import com.example.ui.theme.AbsentCrimsonContainer
import com.example.ui.theme.LeaveAmber
import com.example.ui.theme.LeaveAmberContainer
import com.example.ui.theme.PresentGreen
import com.example.ui.theme.PresentGreenContainer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun AttendanceScreen(
    strings: AppStrings,
    students: List<Student>,
    selectedStudent: Student?,
    attendanceState: UiState<List<AttendanceRecord>>,
    onSelectStudent: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val initialCal = remember { Calendar.getInstance() }
    var displayedYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) } // 0-indexed
    var selectedDateKey by remember { mutableStateOf<String?>(null) }

    if (selectedStudent == null) {
        EmptyMadrasaState(
            title = strings.noStudentsTitle,
            subtitle = strings.noStudentsSubtitle,
            modifier = modifier
        )
        return
    }

    val monthPrefix = remember(displayedYear, displayedMonth) {
        String.format(Locale.US, "%04d-%02d", displayedYear, displayedMonth + 1)
    }
    val monthTitle = remember(displayedYear, displayedMonth, strings.language) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(cal.time)
    }

    Column(modifier = modifier.fillMaxSize()) {
        StudentSelectorBar(
            students = students,
            selectedStudentId = selectedStudent.id,
            onSelectStudent = onSelectStudent
        )

        when (attendanceState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                EmptyMadrasaState(
                    title = if (strings.language == AppLanguage.TAMIL) "பிழை" else "Error",
                    subtitle = attendanceState.message
                )
            }

            is UiState.Success -> {
                val monthRecords = attendanceState.data.filter { it.dateKey.startsWith(monthPrefix) }
                val byDate = monthRecords.associateBy { it.dateKey }
                val presentCount = monthRecords.count { it.status == AttendanceStatus.PRESENT.name }
                val absentCount = monthRecords.count { it.status == AttendanceStatus.ABSENT.name }
                val leaveCount = monthRecords.count { it.status == AttendanceStatus.LEAVE.name }
                val totalMarked = monthRecords.size
                val rate = if (totalMarked == 0) 0 else (presentCount * 100) / totalMarked

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.monthlySummary,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (totalMarked == 0) "—" else "$rate%",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PresentGreen
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { if (totalMarked == 0) 0f else presentCount.toFloat() / totalMarked.toFloat() },
                                    color = PresentGreen,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    SummaryStatPill(
                                        label = strings.attendanceShortLabel(AttendanceStatus.PRESENT),
                                        count = presentCount,
                                        bg = PresentGreenContainer,
                                        fg = PresentGreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    SummaryStatPill(
                                        label = strings.attendanceShortLabel(AttendanceStatus.ABSENT),
                                        count = absentCount,
                                        bg = AbsentCrimsonContainer,
                                        fg = AbsentCrimson,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    SummaryStatPill(
                                        label = strings.attendanceShortLabel(AttendanceStatus.LEAVE),
                                        count = leaveCount,
                                        bg = LeaveAmberContainer,
                                        fg = LeaveAmber,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (displayedMonth == 0) {
                                                displayedMonth = 11
                                                displayedYear -= 1
                                            } else {
                                                displayedMonth -= 1
                                            }
                                            selectedDateKey = null
                                        },
                                        modifier = Modifier.testTag("prev_month_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = strings.calendarView,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = monthTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (displayedMonth == 11) {
                                                displayedMonth = 0
                                                displayedYear += 1
                                            } else {
                                                displayedMonth += 1
                                            }
                                            selectedDateKey = null
                                        },
                                        modifier = Modifier.testTag("next_month_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                val dayHeaders = listOf("S", "M", "T", "W", "T", "F", "S")
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    dayHeaders.forEach { d ->
                                        Text(
                                            text = d,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                val cal = Calendar.getInstance().apply {
                                    set(Calendar.YEAR, displayedYear)
                                    set(Calendar.MONTH, displayedMonth)
                                    set(Calendar.DAY_OF_MONTH, 1)
                                }
                                val firstDowOffset = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0..6
                                val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                                val totalCells = ((firstDowOffset + daysInMonth + 6) / 7) * 7

                                for (weekStart in 0 until totalCells step 7) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        for (offset in 0 until 7) {
                                            val cellIdx = weekStart + offset
                                            val dayNum = cellIdx - firstDowOffset + 1
                                            if (dayNum in 1..daysInMonth) {
                                                val key = String.format(Locale.US, "%s-%02d", monthPrefix, dayNum)
                                                val rec = byDate[key]
                                                val status = rec?.status?.let { AttendanceStatus.safeValueOf(it) }
                                                val (bg, fg) = when (status) {
                                                    AttendanceStatus.PRESENT -> PresentGreenContainer to PresentGreen
                                                    AttendanceStatus.ABSENT -> AbsentCrimsonContainer to AbsentCrimson
                                                    AttendanceStatus.LEAVE -> LeaveAmberContainer to LeaveAmber
                                                    null -> Color.Transparent to MaterialTheme.colorScheme.onSurface
                                                }
                                                val isPicked = selectedDateKey == key
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .padding(2.dp)
                                                        .clip(CircleShape)
                                                        .background(bg)
                                                        .clickable(enabled = rec != null) {
                                                            selectedDateKey = if (isPicked) null else key
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "$dayNum",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (rec != null) FontWeight.Bold else FontWeight.Normal,
                                                        color = fg
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                            }
                                        }
                                    }
                                }

                                val inspected = selectedDateKey?.let { byDate[it] }
                                if (inspected != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    val st = AttendanceStatus.safeValueOf(inspected.status)
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "${inspected.dateKey}: ${strings.attendanceStatusLabel(st)}" +
                                                if (inspected.note.isNotBlank()) " — ${inspected.note}" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = strings.dailyHistory,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (monthRecords.isEmpty()) {
                        item {
                            Text(
                                text = strings.noAttendanceYet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(monthRecords, key = { it.id.ifBlank { it.dateKey } }) { rec ->
                            val st = AttendanceStatus.safeValueOf(rec.status)
                            val (bg, fg) = when (st) {
                                AttendanceStatus.PRESENT -> PresentGreenContainer to PresentGreen
                                AttendanceStatus.ABSENT -> AbsentCrimsonContainer to AbsentCrimson
                                AttendanceStatus.LEAVE -> LeaveAmberContainer to LeaveAmber
                            }
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rec.dateKey,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (rec.note.isNotBlank()) {
                                            Text(
                                                text = rec.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    StatusPill(
                                        label = strings.attendanceShortLabel(st),
                                        containerColor = bg,
                                        contentColor = fg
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

@Composable
private fun SummaryStatPill(
    label: String,
    count: Int,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = fg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }
    }
}
