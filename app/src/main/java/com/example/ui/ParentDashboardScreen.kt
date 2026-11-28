package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.AppStrings
import com.example.model.AcademicProgress
import com.example.model.AppLanguage
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.ExamResult
import com.example.model.FeeRecord
import com.example.model.FeeStatus
import com.example.model.HomeworkItem
import com.example.model.HomeworkStatus
import com.example.model.LinkRequest
import com.example.model.MadrasaInfo
import com.example.model.MadrasaSection
import com.example.model.Notice
import com.example.model.QualityRating
import com.example.model.Student
import com.example.model.StudentGender
import com.example.model.UiState
import com.example.model.consecutiveLeaveDays
import com.example.ui.components.EmptyMadrasaState
import com.example.ui.components.LinkChildDialog
import com.example.ui.components.MadrasaBannerImage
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
fun ParentDashboardScreen(
    strings: AppStrings,
    madrasaInfo: MadrasaInfo,
    studentsState: UiState<List<Student>>,
    selectedStudent: Student?,
    attendanceState: UiState<List<AttendanceRecord>>,
    progressState: UiState<List<AcademicProgress>>,
    examsState: UiState<List<ExamResult>>,
    homeworkState: UiState<List<HomeworkItem>>,
    feesState: UiState<List<FeeRecord>>,
    noticesState: UiState<List<Notice>>,
    linkRequestsState: UiState<List<LinkRequest>>,
    onSelectStudent: (String) -> Unit,
    onSubmitLinkRequest: (phone: String, admissionNo: String, studentName: String, note: String) -> Unit,
    onNavigateToTab: (Int) -> Unit,
    onOpenStudentChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLinkDialog by remember { mutableStateOf(false) }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val currentMonthPrefix = remember { SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) }

    if (showLinkDialog) {
        LinkChildDialog(
            strings = strings,
            onDismiss = { showLinkDialog = false },
            onSubmit = onSubmitLinkRequest
        )
    }

    when (studentsState) {
        is UiState.Loading -> {
            Column(
                modifier = modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
            }
        }

        is UiState.Error -> {
            EmptyMadrasaState(
                title = if (strings.language == AppLanguage.TAMIL) "தகவல்களைப் பெற முடியவில்லை" else "Unable to Load",
                subtitle = studentsState.message,
                modifier = modifier
            )
        }

        is UiState.Success -> {
            val students = studentsState.data
            val linkRequests = (linkRequestsState as? UiState.Success)?.data.orEmpty()
            val notices = (noticesState as? UiState.Success)?.data.orEmpty()

            if (students.isEmpty() || selectedStudent == null) {
                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (madrasaInfo.welcomeBannerTitle.isNotBlank() ||
                        madrasaInfo.welcomeBannerMessage.isNotBlank() ||
                        madrasaInfo.bannerImageBase64.isNotBlank()
                    ) {
                        item {
                            AdminWelcomeBannerCard(madrasaInfo = madrasaInfo)
                        }
                    }
                    item {
                        EmptyMadrasaState(
                            title = strings.noStudentsTitle,
                            subtitle = strings.noStudentsSubtitle,
                            actionLabel = strings.requestLinkBtn,
                            onActionClick = { showLinkDialog = true }
                        )
                    }
                    if (linkRequests.isNotEmpty()) {
                        item {
                            LinkRequestsSummaryCard(strings = strings, requests = linkRequests)
                        }
                    }
                    if (notices.isNotEmpty()) {
                        item {
                            LatestNoticePreviewCard(
                                strings = strings,
                                notice = notices.first(),
                                onClick = { onNavigateToTab(3) }
                            )
                        }
                    }
                }
                return
            }

            val attendanceList = (attendanceState as? UiState.Success)?.data.orEmpty()
            val progressList = (progressState as? UiState.Success)?.data.orEmpty()
            val examsList = (examsState as? UiState.Success)?.data.orEmpty()
            val homeworkList = (homeworkState as? UiState.Success)?.data.orEmpty()
            val feesList = (feesState as? UiState.Success)?.data.orEmpty()

            val todayRecord = attendanceList.firstOrNull { it.dateKey == todayKey }
            val monthRecords = attendanceList.filter { it.dateKey.startsWith(currentMonthPrefix) }
            val presentDays = monthRecords.count { it.status == AttendanceStatus.PRESENT.name }
            val monthRate = if (monthRecords.isEmpty()) 0 else (presentDays * 100) / monthRecords.size
            val pendingHomework = homeworkList.count { it.status != HomeworkStatus.COMPLETED.name }
            val pendingFees = feesList.count { it.status != FeeStatus.PAID.name }
            val latestExam = examsList.firstOrNull()
            val latestProgress = progressList.firstOrNull()
            val urgentNotice = notices.firstOrNull { it.urgent } ?: notices.firstOrNull()

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (madrasaInfo.welcomeBannerTitle.isNotBlank() ||
                    madrasaInfo.welcomeBannerMessage.isNotBlank() ||
                    madrasaInfo.bannerImageBase64.isNotBlank()
                ) {
                    item {
                        AdminWelcomeBannerCard(
                            madrasaInfo = madrasaInfo,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
                item {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Text(
                            text = strings.myChildren,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        StudentSelectorBar(
                            students = students,
                            selectedStudentId = selectedStudent.id,
                            onSelectStudent = onSelectStudent
                        )
                    }
                }

                val consecutiveDays = consecutiveLeaveDays(attendanceList)
                if (consecutiveDays >= 2) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable { onOpenStudentChat() },
                            colors = CardDefaults.cardColors(containerColor = AbsentCrimsonContainer),
                            border = BorderStroke(1.dp, AbsentCrimson.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = AbsentCrimson, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.continuousLeaveTitle(consecutiveDays), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = AbsentCrimson)
                                    Text(strings.continuousLeaveBody, style = MaterialTheme.typography.bodySmall, color = Color(0xFF5D1213))
                                }
                            }
                        }
                    }
                } else if (todayRecord?.status == AttendanceStatus.ABSENT.name) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("absence_alert_banner"),
                            colors = CardDefaults.cardColors(containerColor = AbsentCrimsonContainer),
                            border = BorderStroke(1.dp, AbsentCrimson.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = strings.absenceAlertTitle,
                                    tint = AbsentCrimson,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = strings.absenceAlertTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AbsentCrimson
                                    )
                                    Text(
                                        text = if (todayRecord.note.isNotBlank()) {
                                            "${strings.absenceAlertBody} (${todayRecord.note})"
                                        } else strings.absenceAlertBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF5D1213)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    StudentHeroCard(
                        strings = strings,
                        student = selectedStudent,
                        todayRecord = todayRecord,
                        onOpenAttendance = { onNavigateToTab(1) },
                        onOpenChat = onOpenStudentChat
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardMetricTile(
                            title = strings.attendanceRate,
                            value = if (monthRecords.isEmpty()) "—" else "$monthRate%",
                            icon = Icons.Default.CalendarMonth,
                            accent = PresentGreen,
                            onClick = { onNavigateToTab(1) },
                            modifier = Modifier.weight(1f)
                        )
                        DashboardMetricTile(
                            title = strings.subTabHomework,
                            value = "$pendingHomework",
                            icon = Icons.Default.Assignment,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = { onNavigateToTab(2) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardMetricTile(
                            title = strings.subTabFees,
                            value = if (pendingFees == 0) "0" else "$pendingFees Due",
                            icon = Icons.Default.Payments,
                            accent = if (pendingFees > 0) LeaveAmber else PresentGreen,
                            onClick = { onNavigateToTab(3) },
                            modifier = Modifier.weight(1f)
                        )
                        DashboardMetricTile(
                            title = strings.subTabExams,
                            value = latestExam?.grade ?: "—",
                            icon = Icons.Default.School,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = { onNavigateToTab(2) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (latestProgress != null) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable { onNavigateToTab(2) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.MenuBook,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = strings.subTabProgress,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    StatusPill(
                                        label = strings.qualityLabel(QualityRating.safeValueOf(latestProgress.qualityRating)),
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = latestProgress.subjectOrSurah,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = latestProgress.currentLesson,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (urgentNotice != null) {
                    item {
                        LatestNoticePreviewCard(
                            strings = strings,
                            notice = urgentNotice,
                            onClick = { onNavigateToTab(3) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentHeroCard(
    strings: AppStrings,
    student: Student,
    todayRecord: AttendanceRecord?,
    onOpenAttendance: () -> Unit,
    onOpenChat: () -> Unit
) {
    val avatarRes = if (StudentGender.safeValueOf(student.gender) == StudentGender.GIRL) {
        R.drawable.img_avatar_girl
    } else {
        R.drawable.img_avatar_boy
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onOpenAttendance),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = avatarRes),
                    contentDescription = stringResource(R.string.cd_student_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (strings.language == AppLanguage.TAMIL && student.tamilName.isNotBlank()) {
                            student.tamilName
                        } else student.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${strings.sectionLabel(MadrasaSection.safeValueOf(student.section))} • ${student.classLevel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (student.ustadName.isNotBlank()) {
                        Text(
                            text = "Ustad: ${student.ustadName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val status = todayRecord?.status?.let { AttendanceStatus.safeValueOf(it) }
            val (bgColor, fgColor, statusText) = when (status) {
                AttendanceStatus.PRESENT -> Triple(PresentGreenContainer, PresentGreen, strings.attendanceStatusLabel(AttendanceStatus.PRESENT))
                AttendanceStatus.ABSENT -> Triple(AbsentCrimsonContainer, AbsentCrimson, strings.attendanceStatusLabel(AttendanceStatus.ABSENT))
                AttendanceStatus.LEAVE -> Triple(LeaveAmberContainer, LeaveAmber, strings.attendanceStatusLabel(AttendanceStatus.LEAVE))
                null -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, strings.notMarkedYet)
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = bgColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.todayStatus,
                        style = MaterialTheme.typography.labelLarge,
                        color = fgColor
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (status == AttendanceStatus.ABSENT) Icons.Default.Warning else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = fgColor
                        )
                    }
                }
            }

            if (student.currentSurahOrBook.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${if (strings.language == AppLanguage.TAMIL) "தற்போதைய பாடம்:" else "Current Lesson:"} ${student.currentSurahOrBook}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenChat,
                modifier = Modifier.fillMaxWidth().testTag("parent_open_chat_btn")
            ) {
                Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.messageUstadBtn)
            }
        }
    }
}

@Composable
private fun DashboardMetricTile(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LatestNoticePreviewCard(
    strings: AppStrings,
    notice: Notice,
    onClick: () -> Unit
) {
    val displayTitle = if (strings.language == AppLanguage.TAMIL && notice.titleTamil.isNotBlank()) {
        notice.titleTamil
    } else notice.title
    val displayBody = if (strings.language == AppLanguage.TAMIL && notice.bodyTamil.isNotBlank()) {
        notice.bodyTamil
    } else notice.body

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (notice.urgent) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = displayBody,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (notice.eventDate.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = notice.eventDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun LinkRequestsSummaryCard(
    strings: AppStrings,
    requests: List<LinkRequest>
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = strings.pendingLinkRequests,
                style = MaterialTheme.typography.titleMedium
            )
            requests.forEach { req ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(req.studentName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("${strings.admissionNoLabel}: ${req.admissionNo}", style = MaterialTheme.typography.bodySmall)
                    }
                    StatusPill(
                        label = req.status.uppercase(),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminWelcomeBannerCard(
    madrasaInfo: MadrasaInfo,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("admin_welcome_banner"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            if (madrasaInfo.bannerImageBase64.isNotBlank()) {
                MadrasaBannerImage(
                    bannerBase64 = madrasaInfo.bannerImageBase64,
                    contentDescription = stringResource(R.string.cd_madrasa_banner),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(135.dp)
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                )
            }
            if (madrasaInfo.welcomeBannerTitle.isNotBlank() || madrasaInfo.welcomeBannerMessage.isNotBlank()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (madrasaInfo.welcomeBannerTitle.isNotBlank()) {
                        Text(
                            text = madrasaInfo.welcomeBannerTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (madrasaInfo.welcomeBannerMessage.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = madrasaInfo.welcomeBannerMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
