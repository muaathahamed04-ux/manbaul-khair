package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.AcademicProgress
import com.example.model.AttendanceRecord
import com.example.model.DisciplineCategory
import com.example.model.DisciplineRemark
import com.example.model.DisciplineSeverity
import com.example.model.ExamResult
import com.example.model.HomeworkItem
import com.example.model.HomeworkStatus
import com.example.model.HomeworkType
import com.example.model.ProgressCategory
import com.example.model.QualityRating
import com.example.model.Student
import com.example.model.StudentMessage
import com.example.model.UiState
import com.example.model.consecutiveLeaveDays
import com.example.ui.components.EmptyMadrasaState
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentChatPanel
import com.example.ui.components.StudentSelectorBar
import com.example.ui.theme.AbsentCrimson
import com.example.ui.theme.AbsentCrimsonContainer
import com.example.ui.theme.LeaveAmber
import com.example.ui.theme.LeaveAmberContainer
import com.example.ui.theme.PresentGreen
import com.example.ui.theme.PresentGreenContainer

@Composable
fun AcademicsScreen(
    strings: AppStrings,
    students: List<Student>,
    selectedStudent: Student?,
    progressState: UiState<List<AcademicProgress>>,
    examsState: UiState<List<ExamResult>>,
    homeworkState: UiState<List<HomeworkItem>>,
    disciplineState: UiState<List<DisciplineRemark>>,
    attendanceState: UiState<List<AttendanceRecord>>,
    messagesState: UiState<List<StudentMessage>>,
    currentUserId: String,
    officePhone: String,
    openMessagesInitially: Boolean,
    onConsumedOpenMessages: () -> Unit,
    onSelectStudent: (String) -> Unit,
    onSendMessage: (Student, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableIntStateOf(if (openMessagesInitially) 4 else 0) }
    androidx.compose.runtime.LaunchedEffect(openMessagesInitially) {
        if (openMessagesInitially) {
            selectedSubTab = 4
            onConsumedOpenMessages()
        }
    }

    if (selectedStudent == null) {
        EmptyMadrasaState(
            title = strings.noStudentsTitle,
            subtitle = strings.noStudentsSubtitle,
            modifier = modifier
        )
        return
    }

    val subTabs = listOf(
        strings.subTabProgress,
        strings.subTabExams,
        strings.subTabHomework,
        strings.subTabDiscipline,
        strings.subTabChat
    )

    Column(modifier = modifier.fillMaxSize()) {
        StudentSelectorBar(
            students = students,
            selectedStudentId = selectedStudent.id,
            onSelectStudent = onSelectStudent
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            subTabs.forEachIndexed { index, label ->
                FilterChip(
                    selected = selectedSubTab == index,
                    onClick = { selectedSubTab = index },
                    label = { Text(label) },
                    modifier = Modifier.testTag("academics_subtab_$index")
                )
            }
        }

        val leaveDays = consecutiveLeaveDays((attendanceState as? UiState.Success)?.data.orEmpty())
        when (selectedSubTab) {
            0 -> ProgressTabContent(strings, progressState)
            1 -> ExamsTabContent(strings, examsState)
            2 -> HomeworkTabContent(strings, homeworkState)
            3 -> DisciplineTabContent(strings, disciplineState)
            else -> StudentChatPanel(
                strings = strings,
                student = selectedStudent,
                messagesState = messagesState,
                currentUserId = currentUserId,
                isStaffMode = false,
                isAdminUser = false,
                consecutiveLeaveDays = leaveDays,
                contactPhone = officePhone,
                onSendMessage = { body -> onSendMessage(selectedStudent, body) },
                onDeleteMessage = {}
            )
        }
    }
}

@Composable
private fun ProgressTabContent(
    strings: AppStrings,
    state: UiState<List<AcademicProgress>>
) {
    when (state) {
        is UiState.Loading -> LoadingBox()
        is UiState.Error -> EmptyMadrasaState(title = "Error", subtitle = state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyMadrasaState(title = strings.subTabProgress, subtitle = strings.noRecordsYet)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.data, key = { it.id }) { item ->
                        val rating = QualityRating.safeValueOf(item.qualityRating)
                        val (bg, fg) = when (rating) {
                            QualityRating.EXCELLENT -> PresentGreenContainer to PresentGreen
                            QualityRating.GOOD -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                            QualityRating.NEEDS_PRACTICE -> LeaveAmberContainer to LeaveAmber
                        }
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
                                    StatusPill(
                                        label = strings.progressCategoryLabel(ProgressCategory.safeValueOf(item.category)),
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    StatusPill(
                                        label = strings.qualityLabel(rating),
                                        containerColor = bg,
                                        contentColor = fg
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = item.subjectOrSurah,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.currentLesson,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (item.remarks.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = item.remarks,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.recordedDate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamsTabContent(
    strings: AppStrings,
    state: UiState<List<ExamResult>>
) {
    when (state) {
        is UiState.Loading -> LoadingBox()
        is UiState.Error -> EmptyMadrasaState(title = "Error", subtitle = state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyMadrasaState(title = strings.subTabExams, subtitle = strings.noRecordsYet)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.data, key = { it.id }) { exam ->
                        val ratio = if (exam.maxMarks > 0) {
                            (exam.marksObtained.toFloat() / exam.maxMarks.toFloat()).coerceIn(0f, 1f)
                        } else 0f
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = exam.examTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = exam.subject,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = exam.grade,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${exam.marksObtained} / ${exam.maxMarks}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = exam.examDate,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = PresentGreen,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                )
                                if (exam.teacherRemarks.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = exam.teacherRemarks,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun HomeworkTabContent(
    strings: AppStrings,
    state: UiState<List<HomeworkItem>>
) {
    when (state) {
        is UiState.Loading -> LoadingBox()
        is UiState.Error -> EmptyMadrasaState(title = "Error", subtitle = state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyMadrasaState(title = strings.subTabHomework, subtitle = strings.noRecordsYet)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.data, key = { it.id }) { hw ->
                        val status = HomeworkStatus.safeValueOf(hw.status)
                        val isDone = status == HomeworkStatus.COMPLETED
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
                                    StatusPill(
                                        label = strings.homeworkTypeLabel(HomeworkType.safeValueOf(hw.homeworkType)),
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    StatusPill(
                                        label = strings.homeworkStatusLabel(status),
                                        containerColor = if (isDone) PresentGreenContainer else LeaveAmberContainer,
                                        contentColor = if (isDone) PresentGreen else LeaveAmber
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = hw.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = hw.subject,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = hw.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${strings.dueDateLabel}: ${hw.dueDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DisciplineTabContent(
    strings: AppStrings,
    state: UiState<List<DisciplineRemark>>
) {
    when (state) {
        is UiState.Loading -> LoadingBox()
        is UiState.Error -> EmptyMadrasaState(title = "Error", subtitle = state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyMadrasaState(title = strings.subTabDiscipline, subtitle = strings.noRecordsYet)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.data, key = { it.id }) { remark ->
                        val severity = DisciplineSeverity.safeValueOf(remark.severity)
                        val (bg, fg) = when (severity) {
                            DisciplineSeverity.POSITIVE -> PresentGreenContainer to PresentGreen
                            DisciplineSeverity.ADVISORY -> LeaveAmberContainer to LeaveAmber
                            DisciplineSeverity.NEEDS_ATTENTION -> AbsentCrimsonContainer to AbsentCrimson
                        }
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
                                    StatusPill(
                                        label = strings.disciplineCategoryLabel(DisciplineCategory.safeValueOf(remark.category)),
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    StatusPill(
                                        label = strings.disciplineSeverityLabel(severity),
                                        containerColor = bg,
                                        contentColor = fg
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = remark.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = remark.notes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = remark.recordedByName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = remark.recordedDate,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun LoadingBox() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
