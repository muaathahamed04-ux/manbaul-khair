package com.example.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.AcademicProgress
import com.example.model.DisciplineCategory
import com.example.model.DisciplineRemark
import com.example.model.DisciplineSeverity
import com.example.model.ExamResult
import com.example.model.FeeRecord
import com.example.model.FeeStatus
import com.example.model.HomeworkItem
import com.example.model.HomeworkType
import com.example.model.MadrasaInfo
import com.example.model.MadrasaSection
import com.example.model.Notice
import com.example.model.NoticeCategory
import com.example.model.ProgressCategory
import com.example.model.QualityRating
import com.example.model.Student
import com.example.model.StudentGender
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AddEditStudentDialog(
    strings: AppStrings,
    existing: Student?,
    defaultParentEmail: String,
    customClassesCsv: String = "",
    onDismiss: () -> Unit,
    onSave: (Student) -> Unit
) {
    val presetClasses = remember(customClassesCsv) {
        customClassesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()
    }
    var admissionNo by remember { mutableStateOf(existing?.admissionNo ?: "") }
    var fullName by remember { mutableStateOf(existing?.fullName ?: "") }
    var tamilName by remember { mutableStateOf(existing?.tamilName ?: "") }
    var classLevel by remember { mutableStateOf(existing?.classLevel ?: (presetClasses.firstOrNull() ?: "Level 1")) }
    var section by remember { mutableStateOf(MadrasaSection.safeValueOf(existing?.section)) }
    var gender by remember { mutableStateOf(StudentGender.safeValueOf(existing?.gender)) }
    var parentName by remember { mutableStateOf(existing?.parentName ?: "") }
    var parentEmail by remember { mutableStateOf(existing?.parentEmail ?: defaultParentEmail) }
    var parentPhone by remember { mutableStateOf(existing?.parentPhone ?: "") }
    var ustadName by remember { mutableStateOf(existing?.ustadName ?: "") }
    var currentLesson by remember { mutableStateOf(existing?.currentSurahOrBook ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Enroll Student" else "Edit Student") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = admissionNo,
                    onValueChange = { admissionNo = it },
                    label = { Text("Admission No *") },
                    placeholder = { Text("MKIC-101") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_admission_input")
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Student Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_name_input")
                )
                OutlinedTextField(
                    value = tamilName,
                    onValueChange = { tamilName = it },
                    label = { Text("Tamil Name (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MadrasaSection.entries.forEach { sec ->
                        FilterChip(
                            selected = section == sec,
                            onClick = { section = sec },
                            label = { Text(sec.name) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudentGender.entries.forEach { g ->
                        FilterChip(
                            selected = gender == g,
                            onClick = { gender = g },
                            label = { Text(g.name) }
                        )
                    }
                }
                if (presetClasses.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presetClasses.forEach { preset ->
                            FilterChip(
                                selected = classLevel.equals(preset, ignoreCase = true),
                                onClick = { classLevel = preset },
                                label = { Text(preset) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = classLevel,
                    onValueChange = { classLevel = it },
                    label = { Text("Class / Juz Level *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = currentLesson,
                    onValueChange = { currentLesson = it },
                    label = { Text("Current Surah / Kitab") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ustadName,
                    onValueChange = { ustadName = it },
                    label = { Text("Ustad / Teacher Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = parentName,
                    onValueChange = { parentName = it },
                    label = { Text("Parent Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_parent_name_input")
                )
                OutlinedTextField(
                    value = parentEmail,
                    onValueChange = { parentEmail = it },
                    label = { Text("Parent Google Email (for Parent Login)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_parent_email_input")
                )
                OutlinedTextField(
                    value = parentPhone,
                    onValueChange = { parentPhone = it },
                    label = { Text("Parent Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val model = (existing ?: Student()).copy(
                        admissionNo = admissionNo,
                        fullName = fullName,
                        tamilName = tamilName,
                        classLevel = classLevel,
                        section = section.name,
                        gender = gender.name,
                        parentName = parentName,
                        parentEmail = parentEmail,
                        parentPhone = parentPhone,
                        ustadName = ustadName,
                        currentSurahOrBook = currentLesson,
                        active = true
                    )
                    onSave(model)
                    onDismiss()
                },
                enabled = admissionNo.isNotBlank() && fullName.isNotBlank() && classLevel.isNotBlank() && parentName.isNotBlank(),
                modifier = Modifier.testTag("save_student_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) }
        }
    )
}

@Composable
fun AddProgressDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (AcademicProgress) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var category by remember { mutableStateOf(ProgressCategory.HIFZ) }
    var subject by remember { mutableStateOf("") }
    var lesson by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf(QualityRating.EXCELLENT) }
    var remarks by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Hifz / Kitab Progress") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProgressCategory.entries.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.name) })
                    }
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Surah / Kitab / Subject *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lesson,
                    onValueChange = { lesson = it },
                    label = { Text("Current Ayah / Chapter *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QualityRating.entries.forEach { q ->
                        FilterChip(selected = rating == q, onClick = { rating = q }, label = { Text(q.name) })
                    }
                }
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Teacher Remarks") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        AcademicProgress(
                            category = category.name,
                            subjectOrSurah = subject,
                            currentLesson = lesson,
                            qualityRating = rating.name,
                            remarks = remarks,
                            recordedDate = today
                        )
                    )
                    onDismiss()
                },
                enabled = subject.isNotBlank() && lesson.isNotBlank()
            ) { Text(strings.saveLabel) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) } }
    )
}

@Composable
fun AddExamDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (ExamResult) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var examTitle by remember { mutableStateOf("Term 1 Exam") }
    var subject by remember { mutableStateOf("") }
    var marks by remember { mutableStateOf("") }
    var maxMarks by remember { mutableStateOf("100") }
    var grade by remember { mutableStateOf("A") }
    var remarks by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Exam Marks") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = examTitle, onValueChange = { examTitle = it }, label = { Text("Exam Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = marks,
                        onValueChange = { marks = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Marks *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxMarks,
                        onValueChange = { maxMarks = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Max *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = grade, onValueChange = { grade = it }, label = { Text("Grade (A+, A, B)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Teacher Remarks") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            val m = marks.toLongOrNull() ?: -1L
            val mx = maxMarks.toLongOrNull() ?: 0L
            Button(
                onClick = {
                    onSave(
                        ExamResult(
                            examTitle = examTitle,
                            subject = subject,
                            marksObtained = m,
                            maxMarks = mx,
                            grade = grade,
                            teacherRemarks = remarks,
                            examDate = today
                        )
                    )
                    onDismiss()
                },
                enabled = examTitle.isNotBlank() && subject.isNotBlank() && m in 0L..1000L && mx in 1L..1000L
            ) { Text(strings.saveLabel) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) } }
    )
}

@Composable
fun AddHomeworkDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (HomeworkItem) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf(today) }
    var hwType by remember { mutableStateOf(HomeworkType.MEMORIZATION) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Homework / Revision") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HomeworkType.entries.forEach { t ->
                        FilterChip(selected = hwType == t, onClick = { hwType = t }, label = { Text(t.name) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject / Surah *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Instructions *") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        HomeworkItem(
                            title = title,
                            subject = subject,
                            description = description,
                            dueDate = dueDate,
                            homeworkType = hwType.name,
                            status = "ASSIGNED"
                        )
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank() && subject.isNotBlank() && description.isNotBlank()
            ) { Text(strings.saveLabel) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) } }
    )
}

@Composable
fun AddDisciplineDialog(
    strings: AppStrings,
    teacherName: String,
    onDismiss: () -> Unit,
    onSave: (DisciplineRemark) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var category by remember { mutableStateOf(DisciplineCategory.CONDUCT) }
    var severity by remember { mutableStateOf(DisciplineSeverity.POSITIVE) }
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Conduct & Discipline Note") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DisciplineCategory.entries.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.name) })
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DisciplineSeverity.entries.forEach { s ->
                        FilterChip(selected = severity == s, onClick = { severity = s }, label = { Text(s.name) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Summary Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Details *") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        DisciplineRemark(
                            category = category.name,
                            title = title,
                            notes = notes,
                            severity = severity.name,
                            recordedDate = today,
                            recordedByName = teacherName.ifBlank { "Madrasa Ustad" }
                        )
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank() && notes.isNotBlank()
            ) { Text(strings.saveLabel) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) } }
    )
}

@Composable
fun AddFeeDialog(
    strings: AppStrings,
    defaultAmount: Long = 2500L,
    defaultCurrency: String = "LKR",
    onDismiss: () -> Unit,
    onSave: (FeeRecord) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val monthDefault = remember { SimpleDateFormat("MMM yyyy", Locale.US).format(Date()) }
    var title by remember { mutableStateOf("Monthly Madrasa Fee") }
    var monthLabel by remember { mutableStateOf(monthDefault) }
    var amount by remember { mutableStateOf(defaultAmount.coerceAtLeast(0L).toString()) }
    var currency by remember { mutableStateOf(defaultCurrency.ifBlank { "LKR" }) }
    var status by remember { mutableStateOf(FeeStatus.PENDING) }
    var dueDate by remember { mutableStateOf(today) }
    var receiptNo by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Fee Record") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Fee Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = monthLabel, onValueChange = { monthLabel = it }, label = { Text("Month Label *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { c -> c.isDigit() } },
                        label = { Text("Amount *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = currency,
                        onValueChange = { currency = it },
                        label = { Text("Currency") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FeeStatus.entries.forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.name) })
                    }
                }
                OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (status == FeeStatus.PAID) {
                    OutlinedTextField(value = receiptNo, onValueChange = { receiptNo = it }, label = { Text("Receipt No") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            val amt = amount.toLongOrNull() ?: -1L
            Button(
                onClick = {
                    onSave(
                        FeeRecord(
                            title = title,
                            monthLabel = monthLabel,
                            amount = amt,
                            currency = currency.ifBlank { "LKR" },
                            status = status.name,
                            dueDate = dueDate,
                            paidDate = if (status == FeeStatus.PAID) today else "",
                            receiptNo = if (status == FeeStatus.PAID) receiptNo.ifBlank { "RCPT-${System.currentTimeMillis() % 10000}" } else "",
                            paymentMethod = if (status == FeeStatus.PAID) "Madrasa Office" else ""
                        )
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank() && monthLabel.isNotBlank() && amt >= 0L
            ) { Text(strings.saveLabel) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) } }
    )
}

@Composable
fun PublishNoticeDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onPublish: (Notice) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var title by remember { mutableStateOf("") }
    var titleTamil by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var bodyTamil by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf(today) }
    var category by remember { mutableStateOf(NoticeCategory.GENERAL) }
    var urgent by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Notice / Event") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NoticeCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.name) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("English Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titleTamil, onValueChange = { titleTamil = it }, label = { Text("Tamil Title (தமிழ் தலைப்பு)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("English Message *") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bodyTamil, onValueChange = { bodyTamil = it }, label = { Text("Tamil Message (தமிழ் விபரம்)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = eventDate, onValueChange = { eventDate = it }, label = { Text("Event Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = urgent, onCheckedChange = { urgent = it })
                    Text("Mark as Urgent Alert")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onPublish(
                        Notice(
                            title = title,
                            titleTamil = titleTamil,
                            body = body,
                            bodyTamil = bodyTamil,
                            category = category.name,
                            eventDate = eventDate,
                            urgent = urgent
                        )
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank() && body.isNotBlank()
            ) { Text(strings.submitLabel) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) } }
    )
}

@Composable
fun EditMadrasaInfoDialog(
    strings: AppStrings,
    current: MadrasaInfo,
    onDismiss: () -> Unit,
    onSave: (MadrasaInfo) -> Unit
) {
    var collegeName by remember { mutableStateOf(current.collegeName) }
    var arabicName by remember { mutableStateOf(current.arabicName) }
    var tamilName by remember { mutableStateOf(current.tamilName) }
    var address by remember { mutableStateOf(current.address) }
    var phone by remember { mutableStateOf(current.phone) }
    var emergencyPhone by remember { mutableStateOf(current.emergencyPhone) }
    var email by remember { mutableStateOf(current.email) }
    var officeHours by remember { mutableStateOf(current.officeHours) }
    var principal by remember { mutableStateOf(current.principalName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Madrasa Office Info") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = collegeName, onValueChange = { collegeName = it }, label = { Text("College Name (English) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = arabicName, onValueChange = { arabicName = it }, label = { Text("Arabic Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tamilName, onValueChange = { tamilName = it }, label = { Text("Tamil Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = principal, onValueChange = { principal = it }, label = { Text("Principal Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Campus Address *") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Office Phone *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = emergencyPhone, onValueChange = { emergencyPhone = it }, label = { Text("Emergency Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Office Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = officeHours, onValueChange = { officeHours = it }, label = { Text("Office Hours") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        current.copy(
                            collegeName = collegeName,
                            arabicName = arabicName,
                            tamilName = tamilName,
                            principalName = principal,
                            address = address,
                            phone = phone,
                            emergencyPhone = emergencyPhone,
                            email = email,
                            officeHours = officeHours
                        )
                    )
                    onDismiss()
                },
                enabled = collegeName.isNotBlank() && address.isNotBlank() && phone.isNotBlank()
            ) { Text(strings.saveLabel) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) } }
    )
}
