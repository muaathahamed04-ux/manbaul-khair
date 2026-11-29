package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MadrasaRepository
import com.example.model.AcademicProgress
import com.example.model.AdminAccessEntry
import com.example.model.AppLanguage
import com.example.model.AttendanceRecord
import com.example.model.DisciplineRemark
import com.example.model.EmailStaffEntry
import com.example.model.ExamResult
import com.example.model.FeeRecord
import com.example.model.HomeworkItem
import com.example.model.LinkRequest
import com.example.model.MadrasaInfo
import com.example.model.Notice
import com.example.model.StaffMember
import com.example.model.Student
import com.example.model.StudentMessage
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MadrasaViewModel(
    private val repository: MadrasaRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String
) : ViewModel() {

    private val _selectedLanguage = MutableStateFlow(AppLanguage.ENGLISH)
    val selectedLanguage: StateFlow<AppLanguage> = _selectedLanguage.asStateFlow()

    private val _isStaffPortalActive = MutableStateFlow(false)
    val isStaffPortalActive: StateFlow<Boolean> = _isStaffPortalActive.asStateFlow()

    private val _selectedStudentId = MutableStateFlow<String?>(null)

    private val _rollCallDateKey = MutableStateFlow(
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    )
    val rollCallDateKey: StateFlow<String> = _rollCallDateKey.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserName, currentUserEmail)
        }
    }

    private fun <T> Flow<T>.toUiState(tag: String, fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(tag, fallbackError, rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .map { profile ->
            if (profile != null) {
                val explicitlyChosen = profile.updatedAt != null &&
                    profile.createdAt != null &&
                    profile.updatedAt.seconds > profile.createdAt.seconds
                _selectedLanguage.value = if (profile.preferredLanguage == AppLanguage.ENGLISH.code || explicitlyChosen) {
                    AppLanguage.fromCode(profile.preferredLanguage)
                } else {
                    AppLanguage.ENGLISH
                }
            }
            profile
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Profile stream error", error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val isAdminUser: StateFlow<Boolean> = repository.observeIsAdmin(currentUserId, currentUserEmail)
        .catch { error ->
            if (error is CancellationException) throw error
            emit(false)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val isStaffUser: StateFlow<Boolean> = repository.observeIsStaff(currentUserId, currentUserEmail)
        .catch { error ->
            if (error is CancellationException) throw error
            emit(false)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val parentStudentsState: StateFlow<UiState<List<Student>>> =
        repository.observeStudentsForParent(currentUserId, currentUserEmail)
            .toUiState(TAG, "Failed to load linked students")

    val staffStudentsState: StateFlow<UiState<List<Student>>> =
        combine(isStaffUser, isAdminUser) { staff, admin -> staff to admin }
            .flatMapLatest { (staff, admin) ->
                if (staff) repository.observeStudentsForStaff(currentUserId, admin)
                else flowOf(emptyList())
            }
            .toUiState(TAG, "Failed to load madrasa students")

    val activeStudentsState: StateFlow<UiState<List<Student>>> =
        combine(isStaffPortalActive, parentStudentsState, staffStudentsState) { staffMode, parentState, staffState ->
            if (staffMode) staffState else parentState
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val selectedStudent: StateFlow<Student?> =
        combine(activeStudentsState, _selectedStudentId) { state, selectedId ->
            val list = (state as? UiState.Success)?.data.orEmpty()
            list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    private val activeStudentKey: Flow<Triple<String?, Boolean, Boolean>> =
        combine(selectedStudent, isStaffPortalActive, isAdminUser) { student, staffMode, admin ->
            Triple(student?.id, staffMode, admin)
        }

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> = activeStudentKey
        .flatMapLatest { (studentId, staffMode, admin) ->
            if (studentId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeAttendance(studentId, currentUserId, currentUserEmail, staffMode, admin)
        }
        .toUiState(TAG, "Failed to load attendance")

    val rollCallRecordsState: StateFlow<Map<String, AttendanceRecord>> =
        combine(isStaffPortalActive, staffStudentsState, _rollCallDateKey) { staffMode, studentsState, dateKey ->
            Triple(staffMode, (studentsState as? UiState.Success)?.data.orEmpty(), dateKey)
        }.flatMapLatest { (staffMode, students, dateKey) ->
            if (!staffMode || students.isEmpty()) flowOf(emptyMap())
            else repository.observeAttendanceForDate(students, dateKey)
        }.catch { error ->
            if (error is CancellationException) throw error
            emit(emptyMap())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val progressState: StateFlow<UiState<List<AcademicProgress>>> = activeStudentKey
        .flatMapLatest { (studentId, staffMode, admin) ->
            if (studentId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeProgress(studentId, currentUserId, currentUserEmail, staffMode, admin)
        }
        .toUiState(TAG, "Failed to load academic progress")

    val examsState: StateFlow<UiState<List<ExamResult>>> = activeStudentKey
        .flatMapLatest { (studentId, staffMode, admin) ->
            if (studentId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeExams(studentId, currentUserId, currentUserEmail, staffMode, admin)
        }
        .toUiState(TAG, "Failed to load exam results")

    val homeworkState: StateFlow<UiState<List<HomeworkItem>>> = activeStudentKey
        .flatMapLatest { (studentId, staffMode, admin) ->
            if (studentId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeHomework(studentId, currentUserId, currentUserEmail, staffMode, admin)
        }
        .toUiState(TAG, "Failed to load homework")

    val disciplineState: StateFlow<UiState<List<DisciplineRemark>>> = activeStudentKey
        .flatMapLatest { (studentId, staffMode, admin) ->
            if (studentId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeDiscipline(studentId, currentUserId, currentUserEmail, staffMode, admin)
        }
        .toUiState(TAG, "Failed to load discipline remarks")

    val feesState: StateFlow<UiState<List<FeeRecord>>> = activeStudentKey
        .flatMapLatest { (studentId, staffMode, admin) ->
            if (studentId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeFees(studentId, currentUserId, currentUserEmail, staffMode, admin)
        }
        .toUiState(TAG, "Failed to load fees")

    val messagesState: StateFlow<UiState<List<StudentMessage>>> = activeStudentKey
        .flatMapLatest { (studentId, staffMode, admin) ->
            if (studentId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(studentId, currentUserId, currentUserEmail, staffMode, admin)
        }
        .toUiState(TAG, "Failed to load messages")

    val noticesState: StateFlow<UiState<List<Notice>>> = repository.observeNotices(currentUserId)
        .toUiState(TAG, "Failed to load notices")

    val madrasaInfoState: StateFlow<MadrasaInfo> = repository.observeMadrasaInfo(currentUserId)
        .map { it ?: MadrasaInfo() }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(MadrasaInfo())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), MadrasaInfo())

    val linkRequestsState: StateFlow<UiState<List<LinkRequest>>> =
        combine(isStaffPortalActive, isAdminUser) { staffMode, admin -> staffMode to admin }
            .flatMapLatest { (staffMode, admin) -> repository.observeLinkRequests(currentUserId, staffMode, admin) }
            .toUiState(TAG, "Failed to load link requests")

    val staffListState: StateFlow<List<StaffMember>> = isAdminUser
        .flatMapLatest { admin ->
            if (admin) repository.observeStaffList(currentUserId, true)
            else flowOf(emptyList())
        }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val adminAccessList: StateFlow<List<AdminAccessEntry>> = isAdminUser
        .flatMapLatest { admin ->
            if (admin) repository.observeAdminAccessList(currentUserId, true)
            else flowOf(emptyList())
        }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val emailStaffList: StateFlow<List<EmailStaffEntry>> = isAdminUser
        .flatMapLatest { admin ->
            if (admin) repository.observeEmailStaffList(currentUserId, true)
            else flowOf(emptyList())
        }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    fun selectStudent(studentId: String) {
        _selectedStudentId.value = studentId
    }

    fun setRollCallDate(dateKey: String) {
        _rollCallDateKey.value = dateKey
    }

    fun setPortalMode(staffPortal: Boolean) {
        _isStaffPortalActive.value = staffPortal
        _selectedStudentId.value = null
    }

    fun toggleLanguage() {
        val next = if (_selectedLanguage.value == AppLanguage.TAMIL) AppLanguage.ENGLISH else AppLanguage.TAMIL
        _selectedLanguage.value = next
        viewModelScope.launch {
            repository.updatePreferredLanguage(next.code)
        }
    }

    fun setLanguage(language: AppLanguage) {
        _selectedLanguage.value = language
        viewModelScope.launch {
            repository.updatePreferredLanguage(language.code)
        }
    }

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val result = block()
            if (result.isSuccess) {
                _events.tryEmit(successMessage)
            } else {
                val msg = result.exceptionOrNull()?.localizedMessage ?: "Operation failed"
                _events.tryEmit(msg)
            }
        }
    }

    fun saveStudent(student: Student) = runMutation("Student saved") {
        repository.upsertStudent(student)
    }

    fun markAttendance(student: Student, dateKey: String, status: String, note: String) =
        runMutation("Attendance marked: $status") {
            repository.markAttendance(student, dateKey, status, note)
        }

    fun addProgress(student: Student, progress: AcademicProgress) =
        runMutation("Progress recorded") {
            repository.addProgress(student, progress)
        }

    fun addExamResult(student: Student, exam: ExamResult) =
        runMutation("Exam result saved") {
            repository.addExamResult(student, exam)
        }

    fun addHomework(student: Student, homework: HomeworkItem) =
        runMutation("Homework assigned") {
            repository.addHomework(student, homework)
        }

    fun toggleHomeworkStatus(studentId: String, homeworkId: String, newStatus: String) =
        runMutation("Homework updated") {
            repository.toggleHomeworkStatus(studentId, homeworkId, newStatus)
        }

    fun addDisciplineRemark(student: Student, remark: DisciplineRemark) =
        runMutation("Conduct remark recorded") {
            repository.addDisciplineRemark(student, remark)
        }

    fun addFeeRecord(student: Student, fee: FeeRecord) =
        runMutation("Fee record saved") {
            repository.addFeeRecord(student, fee)
        }

    fun markFeePaid(studentId: String, feeId: String, paidDate: String, receiptNo: String) =
        runMutation("Fee marked as Paid") {
            repository.markFeePaid(studentId, feeId, paidDate, receiptNo)
        }

    fun publishNotice(notice: Notice) =
        runMutation("Notice published") {
            repository.publishNotice(notice)
        }

    fun deleteNotice(noticeId: String) =
        runMutation("Notice removed") {
            repository.deleteNotice(noticeId)
        }

    fun saveMadrasaInfo(info: MadrasaInfo) =
        runMutation("Madrasa office info updated") {
            repository.saveMadrasaInfo(info)
        }

    fun submitLinkRequest(
        parentPhone: String,
        admissionNo: String,
        studentName: String,
        note: String
    ) = runMutation("Link request submitted") {
        repository.submitLinkRequest(
            parentEmail = currentUserEmail,
            parentName = currentUserName,
            parentPhone = parentPhone,
            admissionNo = admissionNo,
            studentName = studentName,
            note = note
        )
    }

    fun resolveLinkRequest(request: LinkRequest, approve: Boolean, matchingStudent: Student?) =
        runMutation(
            if (approve) {
                if (matchingStudent != null) "Parent linked to student" else "Student enrolled & parent linked"
            } else {
                "Request rejected"
            }
        ) {
            val defaultClass = madrasaInfoState.value.customClassesCsv
                .split(',')
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() }
                ?: "Hifz A"
            repository.resolveLinkRequest(request, approve, matchingStudent, defaultClass)
        }

    fun addStaffMember(staffUid: String, name: String, email: String, designation: String) =
        runMutation("Staff teacher added") {
            repository.addStaffMember(staffUid, name, email, designation)
        }

    fun deleteStudent(studentId: String) =
        runMutation("Student deleted") {
            repository.deleteStudent(studentId)
        }

    fun deleteProgress(studentId: String, progressId: String) =
        runMutation("Progress entry deleted") {
            repository.deleteProgress(studentId, progressId)
        }

    fun deleteExamResult(studentId: String, examId: String) =
        runMutation("Exam entry deleted") {
            repository.deleteExamResult(studentId, examId)
        }

    fun deleteHomework(studentId: String, homeworkId: String) =
        runMutation("Homework removed") {
            repository.deleteHomework(studentId, homeworkId)
        }

    fun deleteDisciplineRemark(studentId: String, remarkId: String) =
        runMutation("Conduct remark deleted") {
            repository.deleteDisciplineRemark(studentId, remarkId)
        }

    fun deleteFeeRecord(studentId: String, feeId: String) =
        runMutation("Fee record deleted") {
            repository.deleteFeeRecord(studentId, feeId)
        }

    fun sendStudentMessage(student: Student, body: String) =
        runMutation("Message sent") {
            val role = if (isStaffPortalActive.value && isStaffUser.value) {
                if (isAdminUser.value) "ADMIN" else "USTAD"
            } else {
                "PARENT"
            }
            repository.sendStudentMessage(
                student = student,
                senderName = currentUserName.ifBlank { currentUserEmail.substringBefore("@") },
                senderRole = role,
                body = body
            )
        }

    fun deleteStudentMessage(studentId: String, messageId: String) =
        runMutation("Message deleted") {
            repository.deleteStudentMessage(studentId, messageId)
        }

    fun addAdminByEmail(email: String, name: String) =
        runMutation("Co-Admin added") {
            repository.addAdminByEmail(email, name)
        }

    fun removeAdminByEmail(email: String) =
        runMutation("Co-Admin removed") {
            repository.removeAdminByEmail(email)
        }

    fun addStaffByEmail(email: String, name: String, designation: String) =
        runMutation("Teacher added by Gmail") {
            repository.addStaffByEmail(email, name, designation)
        }

    fun removeStaffByEmail(email: String) =
        runMutation("Teacher removed") {
            repository.removeStaffByEmail(email)
        }

    private companion object {
        const val TAG = "MadrasaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
