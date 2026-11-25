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
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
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
import com.example.model.AttendanceStatus
import com.example.model.DisciplineRemark
import com.example.model.ExamResult
import com.example.model.FeeRecord
import com.example.model.FeeStatus
import com.example.model.HomeworkItem
import com.example.model.HomeworkStatus
import com.example.model.LinkRequest
import com.example.model.MadrasaInfo
import com.example.model.Notice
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
import java.util.Date
import java.util.Locale

@Composable
fun TeacherAdminStudentsTab(
    strings: AppStrings,
    studentsState: UiState<List<Student>>,
    linkRequestsState: UiState<List<LinkRequest>>,
    currentUserEmail: String,
    onSaveStudent: (Student) -> Unit,
    onResolveLinkRequest: (LinkRequest, Boolean, Student?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showStudentDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<Student?>(null) }

    if (showStudentDialog) {
        AddEditStudentDialog(
            strings = strings,
            existing = editingStudent,
            defaultParentEmail = currentUserEmail,
            onDismiss = {
                showStudentDialog = false
                editingStudent = null
            },
            onSave = onSaveStudent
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
                            Text("No student matches Admission No '${req.admissionNo}' yet.", style = MaterialTheme.typography.labelSmall, color = AbsentCrimson)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onResolveLinkRequest(req, true, matching) },
                                enabled = matching != null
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${stu.fullName} (${stu.admissionNo})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${stu.section} • ${stu.classLevel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text("Parent: ${stu.parentEmail.ifBlank { stu.parentName }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = {
                                    editingStudent = stu
                                    showStudentDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit student")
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
    onMarkAttendance: (Student, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var dateKey by remember { mutableStateOf(today) }
    var note by remember { mutableStateOf("") }
    var markedMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    val students = (studentsState as? UiState.Success)?.data.orEmpty()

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
                    OutlinedTextField(
                        value = dateKey,
                        onValueChange = { dateKey = it },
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
                val currentMarked = markedMap[stu.id]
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
                            Column {
                                Text(stu.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${stu.admissionNo} • ${stu.section}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (currentMarked != null) {
                                val st = AttendanceStatus.safeValueOf(currentMarked)
                                val (bg, fg) = when (st) {
                                    AttendanceStatus.PRESENT -> PresentGreenContainer to PresentGreen
                                    AttendanceStatus.ABSENT -> AbsentCrimsonContainer to AbsentCrimson
                                    AttendanceStatus.LEAVE -> LeaveAmberContainer to LeaveAmber
                                }
                                StatusPill(label = strings.attendanceShortLabel(st), containerColor = bg, contentColor = fg)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    markedMap = markedMap + (stu.id to "PRESENT")
                                    onMarkAttendance(stu, dateKey, "PRESENT", note)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PresentGreen),
                                modifier = Modifier.weight(1f).testTag("mark_present_${stu.id}")
                            ) {
                                Text("Present")
                            }
                            Button(
                                onClick = {
                                    markedMap = markedMap + (stu.id to "ABSENT")
                                    onMarkAttendance(stu, dateKey, "ABSENT", note)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AbsentCrimson),
                                modifier = Modifier.weight(1f).testTag("mark_absent_${stu.id}")
                            ) {
                                Text("Absent")
                            }
                            OutlinedButton(
                                onClick = {
                                    markedMap = markedMap + (stu.id to "LEAVE")
                                    onMarkAttendance(stu, dateKey, "LEAVE", note)
                                },
                                modifier = Modifier.weight(1f).testTag("mark_leave_${stu.id}")
                            ) {
                                Text("Leave")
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
    homeworkState: UiState<List<HomeworkItem>>,
    feesState: UiState<List<FeeRecord>>,
    teacherName: String,
    onSelectStudent: (String) -> Unit,
    onAddProgress: (Student, AcademicProgress) -> Unit,
    onAddExam: (Student, ExamResult) -> Unit,
    onAddHomework: (Student, HomeworkItem) -> Unit,
    onToggleHomework: (String, String, String) -> Unit,
    onAddDiscipline: (Student, DisciplineRemark) -> Unit,
    onAddFee: (Student, FeeRecord) -> Unit,
    onMarkFeePaid: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeDialog by remember { mutableStateOf<String?>(null) }
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    if (selectedStudent != null) {
        when (activeDialog) {
            "progress" -> AddProgressDialog(strings, { activeDialog = null }) { onAddProgress(selectedStudent, it) }
            "exam" -> AddExamDialog(strings, { activeDialog = null }) { onAddExam(selectedStudent, it) }
            "homework" -> AddHomeworkDialog(strings, { activeDialog = null }) { onAddHomework(selectedStudent, it) }
            "discipline" -> AddDisciplineDialog(strings, teacherName, { activeDialog = null }) { onAddDiscipline(selectedStudent, it) }
            "fee" -> AddFeeDialog(strings, { activeDialog = null }) { onAddFee(selectedStudent, it) }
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
                subtitle = "Enroll a student first to log Hifz/Kitab progress, exam marks, homework, conduct, or fees."
            )
            return
        }

        val homeworkList = (homeworkState as? UiState.Success)?.data.orEmpty()
        val feesList = (feesState as? UiState.Success)?.data.orEmpty()

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
    onPublishNotice: (Notice) -> Unit,
    onDeleteNotice: (String) -> Unit,
    onSaveMadrasaInfo: (MadrasaInfo) -> Unit,
    onAddStaffMember: (uid: String, name: String, email: String, designation: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showNoticeDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showAddStaff by remember { mutableStateOf(false) }

    if (showNoticeDialog) {
        PublishNoticeDialog(strings, { showNoticeDialog = false }, onPublishNotice)
    }
    if (showInfoDialog) {
        EditMadrasaInfoDialog(strings, madrasaInfo, { showInfoDialog = false }, onSaveMadrasaInfo)
    }
    if (showAddStaff) {
        var uid by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var designation by remember { mutableStateOf("Hifz Ustad") }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAddStaff = false },
            title = { Text("Authorize Staff / Teacher") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = uid, onValueChange = { uid = it }, label = { Text("Teacher Account UID *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Teacher Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Teacher Email *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text("Designation *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddStaffMember(uid, name, email, designation)
                        showAddStaff = false
                    },
                    enabled = uid.isNotBlank() && name.isNotBlank() && email.isNotBlank() && designation.isNotBlank()
                ) { Text(strings.saveLabel) }
            },
            dismissButton = { OutlinedButton(onClick = { showAddStaff = false }) { Text(strings.cancelLabel) } }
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
                OutlinedButton(onClick = { showInfoDialog = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Office Info")
                }
                OutlinedButton(onClick = { showAddStaff = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Teacher")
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
