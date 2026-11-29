package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.MadrasaRepository
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.i18n.AppStrings
import com.example.model.AttendanceStatus
import com.example.model.UiState
import com.example.notifications.MadrasaNotificationHelper
import com.example.ui.AcademicsScreen
import com.example.ui.AuthScreen
import com.example.ui.ContactAndProfileScreen
import com.example.ui.FeesAndNoticesScreen
import com.example.ui.ParentDashboardScreen
import com.example.ui.TeacherAdminNoticesTab
import com.example.ui.TeacherAdminRecordsTab
import com.example.ui.TeacherAdminRollCallTab
import com.example.ui.TeacherAdminStudentsTab
import com.example.ui.AttendanceScreen
import com.example.ui.components.MadrasaTopHeader
import com.example.ui.components.PremiumTranslucentBackdrop
import com.example.ui.theme.ManbaulKhairathTheme
import com.example.viewmodel.MadrasaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ManbaulKhairathTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    val collectedUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = currentUser)
    val user = collectedUser ?: currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        val uid = user.uid
        val email = user.email.orEmpty()
        val displayName = user.displayName.orEmpty()
        key(uid) {
            AuthenticatedMadrasaApp(
                currentUserId = uid,
                currentUserEmail = email,
                currentUserName = displayName
            )
        }
    }
}

@Composable
private fun AuthenticatedMadrasaApp(
    currentUserId: String,
    currentUserEmail: String,
    currentUserName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: MadrasaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MadrasaViewModel(
                    repository = MadrasaRepository(db),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                    currentUserName = currentUserName
                )
            }
        }
    )

    val language by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val strings = remember(language) { AppStrings(language) }
    val isAdminUser by viewModel.isAdminUser.collectAsStateWithLifecycle()
    val isStaffUser by viewModel.isStaffUser.collectAsStateWithLifecycle()
    val isStaffPortalActive by viewModel.isStaffPortalActive.collectAsStateWithLifecycle()
    val activeStudentsState by viewModel.activeStudentsState.collectAsStateWithLifecycle()
    val selectedStudent by viewModel.selectedStudent.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val progressState by viewModel.progressState.collectAsStateWithLifecycle()
    val examsState by viewModel.examsState.collectAsStateWithLifecycle()
    val homeworkState by viewModel.homeworkState.collectAsStateWithLifecycle()
    val disciplineState by viewModel.disciplineState.collectAsStateWithLifecycle()
    val feesState by viewModel.feesState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val noticesState by viewModel.noticesState.collectAsStateWithLifecycle()
    val madrasaInfo by viewModel.madrasaInfoState.collectAsStateWithLifecycle()
    val linkRequestsState by viewModel.linkRequestsState.collectAsStateWithLifecycle()
    val staffList by viewModel.staffListState.collectAsStateWithLifecycle()
    val adminAccessList by viewModel.adminAccessList.collectAsStateWithLifecycle()
    val emailStaffList by viewModel.emailStaffList.collectAsStateWithLifecycle()
    val rollCallDateKey by viewModel.rollCallDateKey.collectAsStateWithLifecycle()
    val rollCallRecords by viewModel.rollCallRecordsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var parentTab by rememberSaveable { mutableIntStateOf(0) }
    var staffTab by rememberSaveable { mutableIntStateOf(0) }
    var openParentChat by rememberSaveable { mutableStateOf(false) }
    var openStaffChat by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Trigger local Android notifications for today's absence or urgent notices
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    LaunchedEffect(attendanceState, selectedStudent) {
        val student = selectedStudent ?: return@LaunchedEffect
        val list = (attendanceState as? UiState.Success)?.data.orEmpty()
        val todayAbsent = list.firstOrNull {
            it.dateKey == todayKey && it.status == AttendanceStatus.ABSENT.name
        }
        if (todayAbsent != null && !isStaffPortalActive) {
            MadrasaNotificationHelper.notifyOnce(
                context = context,
                uniqueKey = "absent_${student.id}_$todayKey",
                title = "${strings.absenceAlertTitle} (${student.fullName})",
                message = strings.absenceAlertBody
            )
        }
    }

    LaunchedEffect(noticesState) {
        val list = (noticesState as? UiState.Success)?.data.orEmpty()
        val urgent = list.firstOrNull { it.urgent }
        if (urgent != null && !isStaffPortalActive) {
            MadrasaNotificationHelper.notifyOnce(
                context = context,
                uniqueKey = "notice_${urgent.id}",
                title = urgent.title,
                message = urgent.body
            )
        }
    }

    LaunchedEffect(messagesState, selectedStudent) {
        val student = selectedStudent ?: return@LaunchedEffect
        val list = (messagesState as? UiState.Success)?.data.orEmpty()
        val latest = list.lastOrNull() ?: return@LaunchedEffect
        if (latest.senderUid.isNotBlank() && latest.senderUid != currentUserId && latest.id.isNotBlank()) {
            MadrasaNotificationHelper.notifyOnce(
                context = context,
                uniqueKey = "msg_${student.id}_${latest.id}",
                title = "${latest.senderName} (${student.fullName})",
                message = latest.body
            )
        }
    }

    if (isStaffPortalActive) {
        BackHandler {
            if (staffTab != 0) staffTab = 0 else viewModel.setPortalMode(false)
        }
    } else if (parentTab != 0) {
        BackHandler { parentTab = 0 }
    }

    val activeStudents = (activeStudentsState as? UiState.Success)?.data.orEmpty()
    val cardAlpha = (madrasaInfo.cardOpacity.coerceIn(75, 100) / 100f)

    ManbaulKhairathTheme(cardAlpha = cardAlpha) {
        Box(modifier = Modifier.fillMaxSize()) {
            PremiumTranslucentBackdrop(madrasaInfo = madrasaInfo)

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        MadrasaTopHeader(
                            strings = strings,
                            isStaffUser = isStaffUser,
                            isStaffPortalActive = isStaffPortalActive,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onTogglePortal = { viewModel.setPortalMode(!isStaffPortalActive) },
                            madrasaInfo = madrasaInfo
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            if (isStaffPortalActive) {
                                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            NavigationBarItem(
                                selected = staffTab == 0,
                                onClick = { staffTab = 0 },
                                icon = { Icon(if (staffTab == 0) Icons.Filled.Groups else Icons.Outlined.Groups, null) },
                                label = { Text(strings.tabStudents, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("staff_nav_students")
                            )
                            NavigationBarItem(
                                selected = staffTab == 1,
                                onClick = { staffTab = 1 },
                                icon = { Icon(if (staffTab == 1) Icons.Filled.FactCheck else Icons.Outlined.FactCheck, null) },
                                label = { Text(strings.tabRollCall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("staff_nav_rollcall")
                            )
                            NavigationBarItem(
                                selected = staffTab == 2,
                                onClick = { staffTab = 2 },
                                icon = { Icon(Icons.Filled.Assignment, null) },
                                label = { Text(strings.tabRecords, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("staff_nav_records")
                            )
                            NavigationBarItem(
                                selected = staffTab == 3,
                                onClick = { staffTab = 3 },
                                icon = { Icon(if (staffTab == 3) Icons.Filled.Campaign else Icons.Outlined.Campaign, null) },
                                label = { Text(strings.tabNoticesOffice, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("staff_nav_notices")
                            )
                        }
                    } else {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            NavigationBarItem(
                                selected = parentTab == 0,
                                onClick = { parentTab = 0 },
                                icon = { Icon(if (parentTab == 0) Icons.Filled.Home else Icons.Outlined.Home, null) },
                                label = { Text(strings.navHome, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("parent_nav_home")
                            )
                            NavigationBarItem(
                                selected = parentTab == 1,
                                onClick = { parentTab = 1 },
                                icon = { Icon(if (parentTab == 1) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth, null) },
                                label = { Text(strings.navAttendance, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("parent_nav_attendance")
                            )
                            NavigationBarItem(
                                selected = parentTab == 2,
                                onClick = { parentTab = 2 },
                                icon = { Icon(if (parentTab == 2) Icons.Filled.School else Icons.Outlined.School, null) },
                                label = { Text(strings.navAcademics, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("parent_nav_academics")
                            )
                            NavigationBarItem(
                                selected = parentTab == 3,
                                onClick = { parentTab = 3 },
                                icon = { Icon(if (parentTab == 3) Icons.Filled.Payments else Icons.Outlined.Payments, null) },
                                label = { Text(strings.navFeesNotices, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("parent_nav_fees")
                            )
                            NavigationBarItem(
                                selected = parentTab == 4,
                                onClick = { parentTab = 4 },
                                icon = { Icon(if (parentTab == 4) Icons.Filled.ContactPhone else Icons.Outlined.ContactPhone, null) },
                                label = { Text(strings.navContact, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("parent_nav_contact")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        if (isStaffPortalActive) {
                            NavigationRailItem(selected = staffTab == 0, onClick = { staffTab = 0 }, icon = { Icon(Icons.Filled.Groups, null) }, label = { Text(strings.tabStudents) })
                            NavigationRailItem(selected = staffTab == 1, onClick = { staffTab = 1 }, icon = { Icon(Icons.Filled.FactCheck, null) }, label = { Text(strings.tabRollCall) })
                            NavigationRailItem(selected = staffTab == 2, onClick = { staffTab = 2 }, icon = { Icon(Icons.Filled.Assignment, null) }, label = { Text(strings.tabRecords) })
                            NavigationRailItem(selected = staffTab == 3, onClick = { staffTab = 3 }, icon = { Icon(Icons.Filled.Campaign, null) }, label = { Text(strings.tabNoticesOffice) })
                        } else {
                            NavigationRailItem(selected = parentTab == 0, onClick = { parentTab = 0 }, icon = { Icon(Icons.Filled.Home, null) }, label = { Text(strings.navHome) })
                            NavigationRailItem(selected = parentTab == 1, onClick = { parentTab = 1 }, icon = { Icon(Icons.Filled.CalendarMonth, null) }, label = { Text(strings.navAttendance) })
                            NavigationRailItem(selected = parentTab == 2, onClick = { parentTab = 2 }, icon = { Icon(Icons.Filled.School, null) }, label = { Text(strings.navAcademics) })
                            NavigationRailItem(selected = parentTab == 3, onClick = { parentTab = 3 }, icon = { Icon(Icons.Filled.Payments, null) }, label = { Text(strings.navFeesNotices) })
                            NavigationRailItem(selected = parentTab == 4, onClick = { parentTab = 4 }, icon = { Icon(Icons.Filled.ContactPhone, null) }, label = { Text(strings.navContact) })
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (isStaffPortalActive && isStaffUser) {
                        when (staffTab) {
                            0 -> TeacherAdminStudentsTab(
                                strings = strings,
                                studentsState = activeStudentsState,
                                linkRequestsState = linkRequestsState,
                                currentUserEmail = currentUserEmail,
                                customClassesCsv = madrasaInfo.customClassesCsv,
                                onSaveStudent = viewModel::saveStudent,
                                onDeleteStudent = viewModel::deleteStudent,
                                onResolveLinkRequest = viewModel::resolveLinkRequest,
                                onMessageStudent = { stu ->
                                    viewModel.selectStudent(stu.id)
                                    openStaffChat = true
                                    staffTab = 2
                                }
                            )
                            1 -> TeacherAdminRollCallTab(
                                strings = strings,
                                studentsState = activeStudentsState,
                                dateKey = rollCallDateKey,
                                rollCallRecords = rollCallRecords,
                                onDateChange = viewModel::setRollCallDate,
                                onMarkAttendance = viewModel::markAttendance,
                                onMessageStudent = { stu ->
                                    viewModel.selectStudent(stu.id)
                                    openStaffChat = true
                                    staffTab = 2
                                }
                            )
                            2 -> TeacherAdminRecordsTab(
                                strings = strings,
                                students = activeStudents,
                                selectedStudent = selectedStudent,
                                attendanceState = attendanceState,
                                progressState = progressState,
                                examsState = examsState,
                                homeworkState = homeworkState,
                                disciplineState = disciplineState,
                                feesState = feesState,
                                messagesState = messagesState,
                                teacherName = currentUserName,
                                currentUserId = currentUserId,
                                isAdminUser = isAdminUser,
                                openMessagesInitially = openStaffChat,
                                onConsumedOpenMessages = { openStaffChat = false },
                                defaultFeeAmount = madrasaInfo.defaultMonthlyFee,
                                defaultFeeCurrency = madrasaInfo.defaultFeeCurrency,
                                onSelectStudent = viewModel::selectStudent,
                                onAddProgress = viewModel::addProgress,
                                onDeleteProgress = viewModel::deleteProgress,
                                onAddExam = viewModel::addExamResult,
                                onDeleteExam = viewModel::deleteExamResult,
                                onAddHomework = viewModel::addHomework,
                                onToggleHomework = viewModel::toggleHomeworkStatus,
                                onDeleteHomework = viewModel::deleteHomework,
                                onAddDiscipline = viewModel::addDisciplineRemark,
                                onDeleteDiscipline = viewModel::deleteDisciplineRemark,
                                onAddFee = viewModel::addFeeRecord,
                                onMarkFeePaid = viewModel::markFeePaid,
                                onDeleteFee = viewModel::deleteFeeRecord,
                                onSendMessage = viewModel::sendStudentMessage,
                                onDeleteMessage = viewModel::deleteStudentMessage
                            )
                            else -> TeacherAdminNoticesTab(
                                strings = strings,
                                noticesState = noticesState,
                                madrasaInfo = madrasaInfo,
                                isAdminUser = isAdminUser,
                                currentUserEmail = currentUserEmail,
                                adminAccessList = adminAccessList,
                                emailStaffList = emailStaffList,
                                staffList = staffList,
                                onPublishNotice = viewModel::publishNotice,
                                onDeleteNotice = viewModel::deleteNotice,
                                onSaveMadrasaInfo = viewModel::saveMadrasaInfo,
                                onAddAdminByEmail = viewModel::addAdminByEmail,
                                onRemoveAdminByEmail = viewModel::removeAdminByEmail,
                                onAddStaffByEmail = viewModel::addStaffByEmail,
                                onRemoveStaffByEmail = viewModel::removeStaffByEmail
                            )
                        }
                    } else {
                        when (parentTab) {
                            0 -> ParentDashboardScreen(
                                strings = strings,
                                madrasaInfo = madrasaInfo,
                                studentsState = activeStudentsState,
                                selectedStudent = selectedStudent,
                                attendanceState = attendanceState,
                                progressState = progressState,
                                examsState = examsState,
                                homeworkState = homeworkState,
                                feesState = feesState,
                                noticesState = noticesState,
                                linkRequestsState = linkRequestsState,
                                onSelectStudent = viewModel::selectStudent,
                                onSubmitLinkRequest = viewModel::submitLinkRequest,
                                onNavigateToTab = { parentTab = it },
                                onOpenStudentChat = {
                                    openParentChat = true
                                    parentTab = 2
                                }
                            )
                            1 -> AttendanceScreen(
                                strings = strings,
                                students = activeStudents,
                                selectedStudent = selectedStudent,
                                attendanceState = attendanceState,
                                onSelectStudent = viewModel::selectStudent
                            )
                            2 -> AcademicsScreen(
                                strings = strings,
                                students = activeStudents,
                                selectedStudent = selectedStudent,
                                progressState = progressState,
                                examsState = examsState,
                                homeworkState = homeworkState,
                                disciplineState = disciplineState,
                                attendanceState = attendanceState,
                                messagesState = messagesState,
                                currentUserId = currentUserId,
                                officePhone = madrasaInfo.phone,
                                openMessagesInitially = openParentChat,
                                onConsumedOpenMessages = { openParentChat = false },
                                onSelectStudent = viewModel::selectStudent,
                                onSendMessage = viewModel::sendStudentMessage
                            )
                            3 -> FeesAndNoticesScreen(
                                strings = strings,
                                students = activeStudents,
                                selectedStudent = selectedStudent,
                                feesState = feesState,
                                noticesState = noticesState,
                                onSelectStudent = viewModel::selectStudent
                            )
                            else -> ContactAndProfileScreen(
                                strings = strings,
                                madrasaInfo = madrasaInfo,
                                userName = currentUserName,
                                userEmail = currentUserEmail,
                                userUid = currentUserId,
                                isStaffUser = isStaffUser,
                                onSelectLanguage = viewModel::setLanguage,
                                onSubmitLinkRequest = viewModel::submitLinkRequest,
                                onOpenStaffPortal = { viewModel.setPortalMode(true) },
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                }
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
