package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.AcademicProgress
import com.example.model.AdminAccessEntry
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.DisciplineRemark
import com.example.model.EmailStaffEntry
import com.example.model.ExamResult
import com.example.model.FeeRecord
import com.example.model.FeeStatus
import com.example.model.HomeworkItem
import com.example.model.HomeworkStatus
import com.example.model.LinkRequest
import com.example.model.MadrasaInfo
import com.example.model.Notice
import com.example.model.StaffMember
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TeacherAdminStudentsTab(
    strings: AppStrings,
    studentsState: UiState<List<Student>>,
    linkRequestsState: UiState<List<LinkRequest>>,
    currentUserEmail: String,
    customClassesCsv: String,
    onSaveStudent: (Student) -> Unit,
    onDeleteStudent: (String) -> Unit,
    onResolveLinkRequest: (LinkRequest, Boolean, Student?) -> Unit,
    onMessageStudent: (Student) -> Unit,
    modifier: Modifier = Modifier
) {
    var showStudentDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var confirmingDeleteStudent by remember { mutableStateOf<Student?>(null) }

    if (showStudentDialog) {
        AddEditStudentDialog(
            strings = strings,
            existing = editingStudent,
            defaultParentEmail = currentUserEmail,
            customClassesCsv = customClassesCsv,
            onDismiss = {
                showStudentDialog = false
                editingStudent = null
            },
            onSave = onSaveStudent
        )
    }

    confirmingDeleteStudent?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmingDeleteStudent = null },
            title = { Text("Remove Student?") },
            text = { Text("Delete ${target.fullName} (${target.admissionNo}) from active enrollment?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStudent(target.id)
                        confirmingDeleteStudent = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmingDeleteStudent = null }) {
                    Text(strings.cancelLabel)
                }
            }
        )
    }

    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val pendingRequests = ((linkRequestsState as? UiState.Success)?.data.orEmpty())
        .filter { it.status == "pending" }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = {
                    editingStudent = null
                    showStudentDialog = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("add_student_button")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Enroll New Student")
            }
        }

        if (pendingRequests.isNotEmpty()) {
            item {
                Text(
                    text = strings.pendingLinkRequests,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            items(pendingRequests, key = { it.id }) { req ->
                val matching = students.firstOrNull {
                    it.admissionNo.equals(req.admissionNo.trim(), ignoreCase = true)
                }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${req.studentName} (${req.admissionNo})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Parent: ${req.parentName} • ${req.parentEmail}", style = MaterialTheme.typography.bodySmall)
                        if (matching == null) {
                            Text(
                                "New Admission No '${req.admissionNo}' — tapping Approve will enroll as a student & link this parent.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onResolveLinkRequest(req, true, matching) }
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.approveLabel)
                            }
                            OutlinedButton(onClick = { onResolveLinkRequest(req, false, null) }) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.rejectLabel)
                            }
                        }
                    }
                }
            }
        }

        when (studentsState) {
            is UiState.Loading -> item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                EmptyMadrasaState(title = "Error", subtitle = studentsState.message)
            }
            is UiState.Success -> {
                if (students.isEmpty()) {
                    item {
                        EmptyMadrasaState(
                            title = "No Students Enrolled",
                            subtitle = "Tap 'Enroll New Student' above to add students and link parent Google emails."
                        )
                    }
                } else {
                    items(students, key = { it.id }) { stu ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text("${stu.fullName} (${stu.admissionNo})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${stu.section} • ${stu.classLevel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        "Parent: ${stu.parentEmail.ifBlank { stu.parentName }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onMessageStudent(stu) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Chat, contentDescription = strings.messageParentBtn, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Chat", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            editingStudent = stu
                                            showStudentDialog = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f).testTag("edit_student_${stu.id}")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit student", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { confirmingDeleteStudent = stu },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f).testTag("delete_student_${stu.id}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete student", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Delete", maxLines = 1)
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
fun TeacherAdminRollCallTab(
    strings: AppStrings,
    studentsState: UiState<List<Student>>,
    dateKey: String,
    rollCallRecords: Map<String, AttendanceRecord>,
    onDateChange: (String) -> Unit,
    onMarkAttendance: (Student, String, String, String) -> Unit,
    onMessageStudent: (Student) -> Unit,
    modifier: Modifier = Modifier
) {
    var note by remember { mutableStateOf("") }
    var optimisticMap by remember(dateKey) { mutableStateOf<Map<String, String>>(emptyMap()) }
    LaunchedEffect(rollCallRecords) {
        if (optimisticMap.isNotEmpty()) {
            optimisticMap = optimisticMap.filter { (id, st) -> rollCallRecords[id]?.status != st }
        }
    }

    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val effectiveStatusFor: (String) -> String? = { stuId ->
        optimisticMap[stuId] ?: rollCallRecords[stuId]?.status
    }
    val presentCount = students.count { effectiveStatusFor(it.id) == AttendanceStatus.PRESENT.name }
    val absentCount = students.count { effectiveStatusFor(it.id) == AttendanceStatus.ABSENT.name }
    val leaveCount = students.count { effectiveStatusFor(it.id) == AttendanceStatus.LEAVE.name }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Daily Roll Call", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(label = "P: $presentCount", containerColor = PresentGreenContainer, contentColor = PresentGreen)
                        StatusPill(label = "A: $absentCount", containerColor = AbsentCrimsonContainer, contentColor = AbsentCrimson)
                        StatusPill(label = "L: $leaveCount", containerColor = LeaveAmberContainer, contentColor = LeaveAmber)
                    }
                    OutlinedTextField(
                        value = dateKey,
                        onValueChange = onDateChange,
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Optional Note (for all taps below)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (students.isEmpty()) {
            item {
                EmptyMadrasaState(
                    title = "No Students Yet",
                    subtitle = "Enroll students in the Students tab before marking attendance."
                )
            }
        } else {
            items(students, key = { it.id }) { stu ->
                val currentMarked = effectiveStatusFor(stu.id)
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stu.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${stu.admissionNo} • ${stu.section}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (currentMarked != null) {
                                    val st = AttendanceStatus.safeValueOf(currentMarked)
                                    val (bg, fg) = when (st) {
                                        AttendanceStatus.PRESENT -> PresentGreenContainer to PresentGreen
                                        AttendanceStatus.ABSENT -> AbsentCrimsonContainer to AbsentCrimson
                                        AttendanceStatus.LEAVE -> LeaveAmberContainer to LeaveAmber
                                    }
                                    StatusPill(label = strings.attendanceShortLabel(st), containerColor = bg, contentColor = fg)
                                } else {
                                    StatusPill(
                                        label = strings.notMarkedYet,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onMessageStudent(stu) }) {
                                    Icon(Icons.Default.Chat, contentDescription = strings.messageParentBtn, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isP = currentMarked == "PRESENT"
                            val isA = currentMarked == "ABSENT"
                            val isL = currentMarked == "LEAVE"
                            Button(
                                onClick = {
                                    optimisticMap = optimisticMap + (stu.id to "PRESENT")
                                    onMarkAttendance(stu, dateKey, "PRESENT", note)
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isP) PresentGreen else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (isP) MaterialTheme.colorScheme.onPrimary else PresentGreen
                                ),
                                modifier = Modifier.weight(1f).testTag("mark_present_${stu.id}")
                            ) {
                                Text(if (isP) "✓ Present" else "Present", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    optimisticMap = optimisticMap + (stu.id to "ABSENT")
                                    onMarkAttendance(stu, dateKey, "ABSENT", note)
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isA) AbsentCrimson else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (isA) MaterialTheme.colorScheme.onError else AbsentCrimson
                                ),
                                modifier = Modifier.weight(1f).testTag("mark_absent_${stu.id}")
                            ) {
                                Text(if (isA) "✓ Absent" else "Absent", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    optimisticMap = optimisticMap + (stu.id to "LEAVE")
                                    onMarkAttendance(stu, dateKey, "LEAVE", note)
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isL) LeaveAmber else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (isL) MaterialTheme.colorScheme.onPrimary else LeaveAmber
                                ),
                                modifier = Modifier.weight(1f).testTag("mark_leave_${stu.id}")
                            ) {
                                Text(if (isL) "✓ Leave" else "Leave", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TeacherAdminRecordsTab(
    strings: AppStrings,
    students: List<Student>,
    selectedStudent: Student?,
    attendanceState: UiState<List<AttendanceRecord>>,
    progressState: UiState<List<AcademicProgress>>,
    examsState: UiState<List<ExamResult>>,
    homeworkState: UiState<List<HomeworkItem>>,
    disciplineState: UiState<List<DisciplineRemark>>,
    feesState: UiState<List<FeeRecord>>,
    messagesState: UiState<List<StudentMessage>>,
    teacherName: String,
    currentUserId: String,
    isAdminUser: Boolean,
    openMessagesInitially: Boolean,
    onConsumedOpenMessages: () -> Unit,
    defaultFeeAmount: Long,
    defaultFeeCurrency: String,
    onSelectStudent: (String) -> Unit,
    onAddProgress: (Student, AcademicProgress) -> Unit,
    onDeleteProgress: (String, String) -> Unit,
    onAddExam: (Student, ExamResult) -> Unit,
    onDeleteExam: (String, String) -> Unit,
    onAddHomework: (Student, HomeworkItem) -> Unit,
    onToggleHomework: (String, String, String) -> Unit,
    onDeleteHomework: (String, String) -> Unit,
    onAddDiscipline: (Student, DisciplineRemark) -> Unit,
    onDeleteDiscipline: (String, String) -> Unit,
    onAddFee: (Student, FeeRecord) -> Unit,
    onMarkFeePaid: (String, String, String, String) -> Unit,
    onDeleteFee: (String, String) -> Unit,
    onSendMessage: (Student, String) -> Unit,
    onDeleteMessage: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeDialog by remember { mutableStateOf<String?>(null) }
    var showChatMode by remember { mutableStateOf(openMessagesInitially) }
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    LaunchedEffect(openMessagesInitially) {
        if (openMessagesInitially) {
            showChatMode = true
            onConsumedOpenMessages()
        }
    }

    if (selectedStudent != null) {
        when (activeDialog) {
            "progress" -> AddProgressDialog(strings, { activeDialog = null }) { onAddProgress(selectedStudent, it) }
            "exam" -> AddExamDialog(strings, { activeDialog = null }) { onAddExam(selectedStudent, it) }
            "homework" -> AddHomeworkDialog(strings, { activeDialog = null }) { onAddHomework(selectedStudent, it) }
            "discipline" -> AddDisciplineDialog(strings, teacherName, { activeDialog = null }) { onAddDiscipline(selectedStudent, it) }
            "fee" -> AddFeeDialog(strings, defaultFeeAmount, defaultFeeCurrency, { activeDialog = null }) { onAddFee(selectedStudent, it) }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        StudentSelectorBar(
            students = students,
            selectedStudentId = selectedStudent?.id,
            onSelectStudent = onSelectStudent
        )

        if (selectedStudent == null) {
            EmptyMadrasaState(
                title = "Select or Enroll a Student",
                subtitle = "Enroll a student first to log Hifz/Kitab progress, exam marks, homework, conduct, or chat with parents."
            )
            return
        }

        val progressList = (progressState as? UiState.Success)?.data.orEmpty()
        val examsList = (examsState as? UiState.Success)?.data.orEmpty()
        val homeworkList = (homeworkState as? UiState.Success)?.data.orEmpty()
        val disciplineList = (disciplineState as? UiState.Success)?.data.orEmpty()
        val feesList = (feesState as? UiState.Success)?.data.orEmpty()
        val messagesList = (messagesState as? UiState.Success)?.data.orEmpty()
        val leaveDays = consecutiveLeaveDays((attendanceState as? UiState.Success)?.data.orEmpty())

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !showChatMode,
                onClick = { showChatMode = false },
                label = { Text("Records") },
                modifier = Modifier.testTag("staff_records_mode_entries")
            )
            FilterChip(
                selected = showChatMode,
                onClick = { showChatMode = true },
                label = { Text("${strings.subTabChat} (${messagesList.size})") },
                leadingIcon = { Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("staff_records_mode_chat")
            )
        }

        if (showChatMode) {
            StudentChatPanel(
                strings = strings,
                student = selectedStudent,
                messagesState = messagesState,
                currentUserId = currentUserId,
                isStaffMode = true,
                isAdminUser = isAdminUser,
                consecutiveLeaveDays = leaveDays,
                contactPhone = selectedStudent.parentPhone,
                onSendMessage = { body -> onSendMessage(selectedStudent, body) },
                onDeleteMessage = { msgId -> onDeleteMessage(selectedStudent.id, msgId) },
                modifier = Modifier.weight(1f)
            )
        } else {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (leaveDays >= 2) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AbsentCrimsonContainer),
                        border = BorderStroke(1.dp, AbsentCrimson.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.continuousLeaveTitle(leaveDays),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AbsentCrimson
                                )
                                Text(
                                    text = strings.continuousLeaveBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AbsentCrimson
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { showChatMode = true },
                                colors = ButtonDefaults.buttonColors(containerColor = AbsentCrimson)
                            ) {
                                Text(strings.messageParentBtn)
                            }
                        }
                    }
                }
            }
            item {
                Text("Add Academic / Conduct / Fee Entry for ${selectedStudent.fullName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { activeDialog = "progress" }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hifz / Kitab")
                    }
                    Button(onClick = { activeDialog = "exam" }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exam Marks")
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { activeDialog = "homework" }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Homework")
                    }
                    Button(onClick = { activeDialog = "discipline" }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Conduct")
                    }
                }
            }
            item {
                Button(onClick = { activeDialog = "fee" }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create Fee Invoice / Receipt")
                }
            }

            if (homeworkList.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Homework Status Management", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(homeworkList, key = { it.id }) { hw ->
                    val isDone = hw.status == HomeworkStatus.COMPLETED.name
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(hw.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("${hw.subject} • Due ${hw.dueDate}", style = MaterialTheme.typography.labelSmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = {
                                        onToggleHomework(
                                            selectedStudent.id,
                                            hw.id,
                                            if (isDone) "ASSIGNED" else "COMPLETED"
                                        )
                                    }
                                ) {
                                    Text(if (isDone) "Completed" else "Mark Done")
                                }
                                IconButton(onClick = { onDeleteHomework(selectedStudent.id, hw.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete homework", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            if (feesList.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Fee Invoices", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(feesList, key = { it.id }) { fee ->
                    val isPaid = fee.status == FeeStatus.PAID.name
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${fee.monthLabel} — ${fee.currency} ${fee.amount}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(fee.status, style = MaterialTheme.typography.labelSmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!isPaid) {
                                    Button(
                                        onClick = {
                                            onMarkFeePaid(
                                                selectedStudent.id,
                                                fee.id,
                                                today,
                                                "RCPT-${System.currentTimeMillis() % 10000}"
                                            )
                                        }
                                    ) {
                                        Text("Mark Paid")
                                    }
                                }
                                IconButton(onClick = { onDeleteFee(selectedStudent.id, fee.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete fee record", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            if (progressList.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Hifz / Kitab Progress Entries", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(progressList, key = { it.id }) { prog ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${prog.subjectOrSurah} (${prog.category})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("${prog.currentLesson} • ${prog.recordedDate}", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { onDeleteProgress(selectedStudent.id, prog.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete progress entry", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            if (examsList.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Exam Marks", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(examsList, key = { it.id }) { exam ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${exam.examTitle}: ${exam.subject}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("${exam.marksObtained}/${exam.maxMarks} (${exam.grade})", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { onDeleteExam(selectedStudent.id, exam.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete exam entry", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            if (disciplineList.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Conduct & Discipline Notes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(disciplineList, key = { it.id }) { remark ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${remark.title} (${remark.severity})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(remark.recordedDate, style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { onDeleteDiscipline(selectedStudent.id, remark.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete conduct note", tint = MaterialTheme.colorScheme.error)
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
fun TeacherAdminNoticesTab(
    strings: AppStrings,
    noticesState: UiState<List<Notice>>,
    madrasaInfo: MadrasaInfo,
    isAdminUser: Boolean,
    currentUserEmail: String,
    adminAccessList: List<AdminAccessEntry>,
    emailStaffList: List<EmailStaffEntry>,
    staffList: List<StaffMember>,
    onPublishNotice: (Notice) -> Unit,
    onDeleteNotice: (String) -> Unit,
    onSaveMadrasaInfo: (MadrasaInfo) -> Unit,
    onAddAdminByEmail: (email: String, name: String) -> Unit,
    onRemoveAdminByEmail: (email: String) -> Unit,
    onAddStaffByEmail: (email: String, name: String, designation: String) -> Unit,
    onRemoveStaffByEmail: (email: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showNoticeDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showBrandingDialog by remember { mutableStateOf(false) }
    var showTeamDialog by remember { mutableStateOf(false) }

    if (showNoticeDialog) {
        PublishNoticeDialog(strings, { showNoticeDialog = false }, onPublishNotice)
    }
    if (showInfoDialog) {
        EditMadrasaInfoDialog(strings, madrasaInfo, { showInfoDialog = false }, onSaveMadrasaInfo)
    }
    if (showBrandingDialog) {
        EditBrandingAndThemeDialog(strings, madrasaInfo, { showBrandingDialog = false }, onSaveMadrasaInfo)
    }
    if (showTeamDialog) {
        ManageTeamAccessDialog(
            strings = strings,
            currentUserEmail = currentUserEmail,
            adminAccessList = adminAccessList,
            emailStaffList = emailStaffList,
            uidStaffList = staffList,
            onDismiss = { showTeamDialog = false },
            onAddAdminByEmail = onAddAdminByEmail,
            onRemoveAdminByEmail = onRemoveAdminByEmail,
            onAddStaffByEmail = onAddStaffByEmail,
            onRemoveStaffByEmail = onRemoveStaffByEmail
        )
    }

    val notices = (noticesState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = { showNoticeDialog = true },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("publish_notice_button")
            ) {
                Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Publish Notice / Event")
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showInfoDialog = true },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Office & Titles")
                }
                OutlinedButton(
                    onClick = { showBrandingDialog = true },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("edit_branding_button")
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Photos & Theme")
                }
            }
        }
        if (isAdminUser) {
            item {
                OutlinedButton(
                    onClick = { showTeamDialog = true },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("manage_team_button")
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Manage Co-Admins & Teachers (Gmail)")
                }
            }
        }
        items(notices, key = { it.id }) { notice ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(notice.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (notice.titleTamil.isNotBlank()) {
                            Text(notice.titleTamil, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(notice.eventDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteNotice(notice.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete notice", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
