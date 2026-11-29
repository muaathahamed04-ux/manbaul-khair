package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AcademicProgress
import com.example.model.AdminAccessEntry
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
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MadrasaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        val BOOTSTRAPPED_ADMIN_EMAILS = setOf(
            "muaathahamed04@gmail.com",
            "muaathahamed02@gmail.com"
        )
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun safeDateString(raw: String): String {
        val clean = raw.trim().take(16)
        return if (clean.length >= 8) clean else java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    }

    private fun isBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && (user.email?.lowercase() in BOOTSTRAPPED_ADMIN_EMAILS)
    }

    private fun <T> Flow<T>.handleStreamError(uid: String, path: String, op: OperationType = OperationType.LIST): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.GET)
        )
    }

    private fun isEmailFormatValid(email: String): Boolean =
        email.matches(Regex("^[^/\\s@]+@[^/\\s@]+\\.[^/\\s@]+$")) && email.length in 3..120

    fun observeIsAdmin(uid: String, email: String): Flow<Boolean> = flow {
        if (isBootstrappedAdmin()) {
            emit(true)
            return@flow
        }
        val normalized = email.trim().lowercase()
        val verified = auth.currentUser?.isEmailVerified == true
        if (!verified || !isEmailFormatValid(normalized)) {
            emit(false)
            return@flow
        }
        val path = "admins/$normalized"
        emitAll(
            db.collection("admins").document(normalized)
                .snapshots()
                .map { snap ->
                    val entry = snap.toObject(AdminAccessEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    snap.exists() && (entry?.active != false)
                }
                .handleStreamError(uid, path, OperationType.GET)
        )
    }

    fun observeIsStaff(uid: String, email: String): Flow<Boolean> {
        val adminFlow = observeIsAdmin(uid, email)
        val uidStaffFlow = db.collection("staff").document(uid)
            .snapshots()
            .map { snap ->
                val staff = snap.toObject(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                snap.exists() && (staff?.active != false)
            }
            .handleStreamError(uid, "staff/$uid", OperationType.GET)

        val normalized = email.trim().lowercase()
        val emailStaffFlow = if (auth.currentUser?.isEmailVerified == true && isEmailFormatValid(normalized)) {
            db.collection("staff_by_email").document(normalized)
                .snapshots()
                .map { snap ->
                    val staff = snap.toObject(EmailStaffEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    snap.exists() && (staff?.active != false)
                }
                .handleStreamError(uid, "staff_by_email/$normalized", OperationType.GET)
        } else {
            flowOf(false)
        }

        return combine(adminFlow, uidStaffFlow, emailStaffFlow) { isAdmin, isUidStaff, isEmailStaff ->
            isAdmin || isUidStaff || isEmailStaff
        }
    }

    fun observeStudentsForParent(uid: String, email: String): Flow<List<Student>> = flow {
        val path = "students"
        val query = if (email.isNotBlank() && auth.currentUser?.isEmailVerified == true) {
            db.collection("students").whereEqualTo("parentEmail", email)
        } else {
            db.collection("students").whereEqualTo("parentUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeStudentsForStaff(uid: String, isAdmin: Boolean): Flow<List<Student>> = flow {
        val path = "students"
        val query = if (isAdmin || isBootstrappedAdmin()) {
            db.collection("students")
        } else {
            db.collection("students").whereArrayContains("teacherUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.admissionNo }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    private fun <T> observeStudentSubcollection(
        studentId: String,
        subcollection: String,
        uid: String,
        email: String,
        staffMode: Boolean,
        isAdmin: Boolean,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val path = "students/$studentId/$subcollection"
        val base = db.collection("students").document(studentId).collection(subcollection)
        val query = when {
            staffMode && (isAdmin || isBootstrappedAdmin()) -> base
            staffMode -> base.whereArrayContains("teacherUids", uid)
            email.isNotBlank() && auth.currentUser?.isEmailVerified == true -> base.whereEqualTo("parentEmail", email)
            else -> base.whereEqualTo("parentUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeAttendance(studentId: String, uid: String, email: String, staffMode: Boolean, isAdmin: Boolean): Flow<List<AttendanceRecord>> =
        observeStudentSubcollection(studentId, "attendance", uid, email, staffMode, isAdmin, AttendanceRecord::class.java)
            .map { list -> list.sortedByDescending { it.dateKey } }

    fun observeAttendanceForDate(students: List<Student>, dateKey: String): Flow<Map<String, AttendanceRecord>> {
        val cleanKey = dateKey.trim().take(12)
        if (students.isEmpty() || !cleanKey.matches(Regex("^[a-zA-Z0-9_\\-]{8,12}$"))) {
            return flowOf(emptyMap())
        }
        val perStudentFlows = students.take(200).map { stu ->
            db.collection("students").document(stu.id)
                .collection("attendance").document(cleanKey)
                .snapshots()
                .map { snap ->
                    stu.id to snap.toObject(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(stu.id to null)
                }
        }
        return combine(perStudentFlows) { pairs ->
            pairs.mapNotNull { (id, rec) -> rec?.let { id to it } }.toMap()
        }
    }

    fun observeProgress(studentId: String, uid: String, email: String, staffMode: Boolean, isAdmin: Boolean): Flow<List<AcademicProgress>> =
        observeStudentSubcollection(studentId, "progress", uid, email, staffMode, isAdmin, AcademicProgress::class.java)
            .map { list -> list.sortedByDescending { it.recordedDate } }

    fun observeExams(studentId: String, uid: String, email: String, staffMode: Boolean, isAdmin: Boolean): Flow<List<ExamResult>> =
        observeStudentSubcollection(studentId, "exams", uid, email, staffMode, isAdmin, ExamResult::class.java)
            .map { list -> list.sortedByDescending { it.examDate } }

    fun observeHomework(studentId: String, uid: String, email: String, staffMode: Boolean, isAdmin: Boolean): Flow<List<HomeworkItem>> =
        observeStudentSubcollection(studentId, "homework", uid, email, staffMode, isAdmin, HomeworkItem::class.java)
            .map { list -> list.sortedByDescending { it.dueDate } }

    fun observeDiscipline(studentId: String, uid: String, email: String, staffMode: Boolean, isAdmin: Boolean): Flow<List<DisciplineRemark>> =
        observeStudentSubcollection(studentId, "discipline", uid, email, staffMode, isAdmin, DisciplineRemark::class.java)
            .map { list -> list.sortedByDescending { it.recordedDate } }

    fun observeFees(studentId: String, uid: String, email: String, staffMode: Boolean, isAdmin: Boolean): Flow<List<FeeRecord>> =
        observeStudentSubcollection(studentId, "fees", uid, email, staffMode, isAdmin, FeeRecord::class.java)
            .map { list -> list.sortedByDescending { it.dueDate } }

    fun observeMessages(studentId: String, uid: String, email: String, staffMode: Boolean, isAdmin: Boolean): Flow<List<StudentMessage>> =
        observeStudentSubcollection(studentId, "messages", uid, email, staffMode, isAdmin, StudentMessage::class.java)
            .map { list -> list.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE } }

    fun observeNotices(uid: String): Flow<List<Notice>> = flow {
        val path = "notices"
        emitAll(
            db.collection("notices")
                .whereEqualTo("visibility", "published")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Notice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeMadrasaInfo(uid: String): Flow<MadrasaInfo?> = flow {
        val path = "madrasa_info/main"
        emitAll(
            db.collection("madrasa_info").document("main")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(MadrasaInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .handleStreamError(uid, path, OperationType.GET)
        )
    }

    fun observeLinkRequests(uid: String, staffMode: Boolean, isAdmin: Boolean): Flow<List<LinkRequest>> = flow {
        val path = "link_requests"
        val query = if (staffMode && (isAdmin || isBootstrappedAdmin())) {
            db.collection("link_requests")
        } else {
            db.collection("link_requests").whereEqualTo("parentUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(LinkRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeStaffList(uid: String, isAdmin: Boolean): Flow<List<StaffMember>> = flow {
        if (!isAdmin && !isBootstrappedAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "staff"
        emitAll(
            db.collection("staff")
                .snapshots()
                .map { snap -> snap.toObjects(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeAdminAccessList(uid: String, isAdmin: Boolean): Flow<List<AdminAccessEntry>> = flow {
        if (!isAdmin && !isBootstrappedAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "admins"
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snap -> snap.toObjects(AdminAccessEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeEmailStaffList(uid: String, isAdmin: Boolean): Flow<List<EmailStaffEntry>> = flow {
        if (!isAdmin && !isBootstrappedAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "staff_by_email"
        emitAll(
            db.collection("staff_by_email")
                .snapshots()
                .map { snap -> snap.toObjects(EmailStaffEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    // --- Mutations (all wrapped in try/catch returning Result<Unit>) ---

    suspend fun ensureUserProfile(displayName: String, email: String): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Parent" }.take(80)
                val safeEmail = email.trim().ifBlank { "$uid@madrasa.local" }.take(120)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "phone" to "",
                    "preferredLanguage" to "en",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredLanguage(languageCode: String): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            require(languageCode == "ta" || languageCode == "en") { "Invalid language code" }
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "preferredLanguage" to languageCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertStudent(student: Student): Result<Unit> {
        var docPath = "students"
        return try {
            val uid = requireUserId()
            require(student.admissionNo.isNotBlank() && student.admissionNo.length <= 40) { "Admission No is required (1-40 chars)" }
            require(student.fullName.isNotBlank() && student.fullName.length <= 80) { "Student name is required (1-80 chars)" }
            require(student.classLevel.isNotBlank() && student.classLevel.length <= 60) { "Class level is required" }
            require(student.parentName.isNotBlank() && student.parentName.length <= 80) { "Parent name is required" }

            val teacherList = (student.teacherUids + uid).distinct().filter { it.isNotBlank() }.take(20)
            val isNew = student.id.isBlank()
            val ref = if (isNew) db.collection("students").document() else db.collection("students").document(student.id)
            docPath = ref.path

            val baseFields = mutableMapOf<String, Any?>(
                "admissionNo" to student.admissionNo.trim().take(40),
                "fullName" to student.fullName.trim().take(80),
                "arabicName" to student.arabicName.trim().take(80),
                "tamilName" to student.tamilName.trim().take(80),
                "classLevel" to student.classLevel.trim().take(60),
                "section" to student.section,
                "gender" to student.gender,
                "parentName" to student.parentName.trim().take(80),
                "parentEmail" to student.parentEmail.trim().lowercase().take(120),
                "parentUid" to student.parentUid.trim().take(128),
                "parentPhone" to student.parentPhone.trim().take(30),
                "ustadName" to student.ustadName.trim().take(80),
                "currentSurahOrBook" to student.currentSurahOrBook.trim().take(100),
                "teacherUids" to teacherList,
                "active" to student.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                @Suppress("UNCHECKED_CAST")
                ref.set(baseFields.filterValues { it != null } as Map<String, Any>).await()
            } else {
                @Suppress("UNCHECKED_CAST")
                ref.update(baseFields.filterValues { it != null } as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markAttendance(
        student: Student,
        dateKey: String,
        status: String,
        note: String
    ): Result<Unit> {
        var docPath = "students/${student.id}/attendance/$dateKey"
        return try {
            val uid = requireUserId()
            require(student.id.isNotBlank()) { "Student ID required" }
            require(dateKey.matches(Regex("^[a-zA-Z0-9_\\-]{8,12}$"))) { "Invalid date key" }
            require(status in listOf("PRESENT", "ABSENT", "LEAVE")) { "Invalid status" }

            val ref = db.collection("students").document(student.id)
                .collection("attendance").document(dateKey)
            docPath = ref.path
            val existing = ref.get().await()
            val payload = mutableMapOf<String, Any>(
                "studentId" to student.id,
                "parentUid" to student.parentUid,
                "parentEmail" to student.parentEmail,
                "teacherUids" to (student.teacherUids + uid).distinct().take(20),
                "dateKey" to dateKey,
                "status" to status,
                "note" to note.trim().take(240),
                "alertSent" to (status == "ABSENT"),
                "markedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                payload.remove("studentId")
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addProgress(student: Student, progress: AcademicProgress): Result<Unit> {
        var docPath = "students/${student.id}/progress"
        return try {
            val uid = requireUserId()
            require(student.id.isNotBlank())
            require(progress.subjectOrSurah.isNotBlank()) { "Subject / Surah is required" }
            require(progress.currentLesson.isNotBlank()) { "Current lesson is required" }
            val ref = db.collection("students").document(student.id).collection("progress").document()
            docPath = ref.path
            val payload = mapOf(
                "studentId" to student.id,
                "parentUid" to student.parentUid,
                "parentEmail" to student.parentEmail,
                "teacherUids" to (student.teacherUids + uid).distinct().take(20),
                "category" to progress.category,
                "subjectOrSurah" to progress.subjectOrSurah.trim().take(100),
                "currentLesson" to progress.currentLesson.trim().take(120),
                "qualityRating" to progress.qualityRating,
                "remarks" to progress.remarks.trim().take(300),
                "recordedDate" to safeDateString(progress.recordedDate),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addExamResult(student: Student, exam: ExamResult): Result<Unit> {
        var docPath = "students/${student.id}/exams"
        return try {
            val uid = requireUserId()
            require(student.id.isNotBlank())
            require(exam.examTitle.isNotBlank() && exam.subject.isNotBlank()) { "Exam title and subject required" }
            require(exam.marksObtained in 0L..1000L && exam.maxMarks in 1L..1000L) { "Marks out of range" }
            val ref = db.collection("students").document(student.id).collection("exams").document()
            docPath = ref.path
            val payload = mapOf(
                "studentId" to student.id,
                "parentUid" to student.parentUid,
                "parentEmail" to student.parentEmail,
                "teacherUids" to (student.teacherUids + uid).distinct().take(20),
                "examTitle" to exam.examTitle.trim().take(80),
                "subject" to exam.subject.trim().take(80),
                "marksObtained" to exam.marksObtained,
                "maxMarks" to exam.maxMarks,
                "grade" to exam.grade.trim().ifBlank { "A" }.take(12),
                "teacherRemarks" to exam.teacherRemarks.trim().take(300),
                "examDate" to safeDateString(exam.examDate),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addHomework(student: Student, hw: HomeworkItem): Result<Unit> {
        var docPath = "students/${student.id}/homework"
        return try {
            val uid = requireUserId()
            require(student.id.isNotBlank())
            require(hw.title.isNotBlank() && hw.subject.isNotBlank() && hw.description.isNotBlank()) {
                "Title, subject, and instructions are required"
            }
            val ref = db.collection("students").document(student.id).collection("homework").document()
            docPath = ref.path
            val payload = mapOf(
                "studentId" to student.id,
                "parentUid" to student.parentUid,
                "parentEmail" to student.parentEmail,
                "teacherUids" to (student.teacherUids + uid).distinct().take(20),
                "title" to hw.title.trim().take(100),
                "subject" to hw.subject.trim().take(80),
                "description" to hw.description.trim().take(400),
                "dueDate" to safeDateString(hw.dueDate),
                "homeworkType" to hw.homeworkType,
                "status" to hw.status,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleHomeworkStatus(studentId: String, homeworkId: String, newStatus: String): Result<Unit> {
        val docPath = "students/$studentId/homework/$homeworkId"
        return try {
            requireUserId()
            require(newStatus in listOf("ASSIGNED", "COMPLETED"))
            db.collection("students").document(studentId)
                .collection("homework").document(homeworkId)
                .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addDisciplineRemark(student: Student, remark: DisciplineRemark): Result<Unit> {
        var docPath = "students/${student.id}/discipline"
        return try {
            val uid = requireUserId()
            require(student.id.isNotBlank())
            require(remark.title.isNotBlank() && remark.notes.isNotBlank()) { "Title and notes required" }
            val ref = db.collection("students").document(student.id).collection("discipline").document()
            docPath = ref.path
            val payload = mapOf(
                "studentId" to student.id,
                "parentUid" to student.parentUid,
                "parentEmail" to student.parentEmail,
                "teacherUids" to (student.teacherUids + uid).distinct().take(20),
                "category" to remark.category,
                "title" to remark.title.trim().take(100),
                "notes" to remark.notes.trim().take(400),
                "severity" to remark.severity,
                "recordedDate" to safeDateString(remark.recordedDate),
                "recordedByName" to remark.recordedByName.trim().ifBlank { "Madrasa Ustad" }.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addFeeRecord(student: Student, fee: FeeRecord): Result<Unit> {
        var docPath = "students/${student.id}/fees"
        return try {
            val uid = requireUserId()
            require(student.id.isNotBlank())
            require(fee.title.isNotBlank() && fee.monthLabel.isNotBlank()) { "Fee title and month required" }
            require(fee.amount in 0L..1000000L) { "Amount out of bounds" }
            val ref = db.collection("students").document(student.id).collection("fees").document()
            docPath = ref.path
            val cleanDue = safeDateString(fee.dueDate)
            val payload = mapOf(
                "studentId" to student.id,
                "parentUid" to student.parentUid,
                "parentEmail" to student.parentEmail,
                "teacherUids" to (student.teacherUids + uid).distinct().take(20),
                "title" to fee.title.trim().take(100),
                "monthLabel" to fee.monthLabel.trim().take(40),
                "amount" to fee.amount,
                "currency" to fee.currency.trim().ifBlank { "LKR" }.take(8),
                "status" to fee.status,
                "dueDate" to cleanDue,
                "paidDate" to if (fee.status == "PAID") safeDateString(fee.paidDate.ifBlank { cleanDue }) else "",
                "receiptNo" to fee.receiptNo.trim().take(40),
                "paymentMethod" to fee.paymentMethod.trim().take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markFeePaid(studentId: String, feeId: String, paidDate: String, receiptNo: String): Result<Unit> {
        val docPath = "students/$studentId/fees/$feeId"
        return try {
            requireUserId()
            db.collection("students").document(studentId).collection("fees").document(feeId)
                .update(
                    mapOf(
                        "status" to "PAID",
                        "paidDate" to safeDateString(paidDate),
                        "receiptNo" to receiptNo.trim().take(40),
                        "paymentMethod" to "Madrasa Office",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishNotice(notice: Notice): Result<Unit> {
        var docPath = "notices"
        return try {
            val uid = requireUserId()
            require(notice.title.isNotBlank() && notice.body.isNotBlank()) { "Notice title and body required" }
            val ref = db.collection("notices").document()
            docPath = ref.path
            val payload = mapOf(
                "title" to notice.title.trim().take(120),
                "titleTamil" to notice.titleTamil.trim().take(120),
                "body" to notice.body.trim().take(1000),
                "bodyTamil" to notice.bodyTamil.trim().take(1000),
                "category" to notice.category,
                "eventDate" to notice.eventDate.trim().take(24),
                "urgent" to notice.urgent,
                "visibility" to "published",
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(noticeId: String): Result<Unit> {
        val docPath = "notices/$noticeId"
        return try {
            requireUserId()
            db.collection("notices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveMadrasaInfo(info: MadrasaInfo): Result<Unit> {
        val docPath = "madrasa_info/main"
        return try {
            requireUserId()
            require(info.phone.isNotBlank() && info.address.isNotBlank()) { "Address and phone are required" }
            require(info.bannerImageBase64.length <= 450000) { "Banner image is too large. Choose a smaller photo." }
            require(info.backgroundImageBase64.length <= 450000) { "Background image is too large. Choose a smaller photo." }
            val payload = mapOf(
                "collegeName" to info.collegeName.trim().ifBlank { "Manbaul Khairath Islamic College" }.take(100),
                "arabicName" to info.arabicName.trim().ifBlank { "المدرسة المنبع الخيرات" }.take(100),
                "tamilName" to info.tamilName.trim().ifBlank { "மன்பஉல் கைராத் இஸ்லாமியக் கல்லூரி" }.take(100),
                "address" to info.address.trim().take(240),
                "phone" to info.phone.trim().take(30),
                "emergencyPhone" to info.emergencyPhone.trim().ifBlank { info.phone }.take(30),
                "email" to info.email.trim().ifBlank { "office@manbaulkhairath.edu" }.take(120),
                "officeHours" to info.officeHours.trim().ifBlank { "Mon - Sat, 8:00 AM - 4:30 PM" }.take(100),
                "principalName" to info.principalName.trim().ifBlank { "Principal Office" }.take(80),
                "visibility" to "public",
                "bannerImageBase64" to info.bannerImageBase64,
                "backgroundImageBase64" to info.backgroundImageBase64,
                "backgroundOpacity" to info.backgroundOpacity.coerceIn(0, 55),
                "cardOpacity" to info.cardOpacity.coerceIn(75, 100),
                "welcomeBannerTitle" to info.welcomeBannerTitle.trim().take(120),
                "welcomeBannerMessage" to info.welcomeBannerMessage.trim().take(320),
                "defaultFeeCurrency" to info.defaultFeeCurrency.trim().ifBlank { "LKR" }.take(8),
                "defaultMonthlyFee" to info.defaultMonthlyFee.coerceIn(0L, 1_000_000L),
                "customClassesCsv" to info.customClassesCsv.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("madrasa_info").document("main").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(studentId: String): Result<Unit> {
        val docPath = "students/$studentId"
        return try {
            requireUserId()
            require(studentId.isNotBlank())
            db.collection("students").document(studentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun deleteStudentSubcollectionDoc(
        studentId: String,
        subcollection: String,
        docId: String
    ): Result<Unit> {
        val docPath = "students/$studentId/$subcollection/$docId"
        return try {
            requireUserId()
            require(studentId.isNotBlank() && docId.isNotBlank())
            db.collection("students").document(studentId)
                .collection(subcollection).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProgress(studentId: String, progressId: String): Result<Unit> =
        deleteStudentSubcollectionDoc(studentId, "progress", progressId)

    suspend fun deleteExamResult(studentId: String, examId: String): Result<Unit> =
        deleteStudentSubcollectionDoc(studentId, "exams", examId)

    suspend fun deleteHomework(studentId: String, homeworkId: String): Result<Unit> =
        deleteStudentSubcollectionDoc(studentId, "homework", homeworkId)

    suspend fun deleteDisciplineRemark(studentId: String, remarkId: String): Result<Unit> =
        deleteStudentSubcollectionDoc(studentId, "discipline", remarkId)

    suspend fun deleteFeeRecord(studentId: String, feeId: String): Result<Unit> =
        deleteStudentSubcollectionDoc(studentId, "fees", feeId)

    suspend fun sendStudentMessage(
        student: Student,
        senderName: String,
        senderRole: String,
        body: String
    ): Result<Unit> {
        var docPath = "students/${student.id}/messages"
        return try {
            val uid = requireUserId()
            require(student.id.isNotBlank())
            val cleanBody = body.trim().take(1000)
            require(cleanBody.isNotBlank()) { "Message cannot be empty" }
            require(senderRole in listOf("PARENT", "USTAD", "ADMIN")) { "Invalid sender role" }

            val teacherList = if (senderRole == "PARENT") {
                student.teacherUids.take(20)
            } else {
                (student.teacherUids + uid).distinct().filter { it.isNotBlank() }.take(20)
            }
            val ref = db.collection("students").document(student.id).collection("messages").document()
            docPath = ref.path
            val payload = mapOf(
                "studentId" to student.id,
                "parentUid" to student.parentUid,
                "parentEmail" to student.parentEmail,
                "teacherUids" to teacherList,
                "senderUid" to uid,
                "senderName" to senderName.trim().ifBlank { senderRole }.take(80),
                "senderRole" to senderRole,
                "body" to cleanBody,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudentMessage(studentId: String, messageId: String): Result<Unit> =
        deleteStudentSubcollectionDoc(studentId, "messages", messageId)

    suspend fun submitLinkRequest(
        parentEmail: String,
        parentName: String,
        parentPhone: String,
        admissionNo: String,
        studentName: String,
        note: String
    ): Result<Unit> {
        var docPath = "link_requests"
        return try {
            val uid = requireUserId()
            require(admissionNo.isNotBlank() && studentName.isNotBlank()) { "Admission No & Student Name required" }
            val ref = db.collection("link_requests").document()
            docPath = ref.path
            val payload = mapOf(
                "parentUid" to uid,
                "parentEmail" to parentEmail.trim().lowercase().take(120),
                "parentName" to parentName.trim().ifBlank { "Parent" }.take(80),
                "parentPhone" to parentPhone.trim().take(30),
                "admissionNo" to admissionNo.trim().take(40),
                "studentName" to studentName.trim().take(80),
                "note" to note.trim().take(240),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resolveLinkRequest(
        request: LinkRequest,
        approve: Boolean,
        matchingStudent: Student?,
        defaultClass: String = "Hifz A"
    ): Result<Unit> {
        val docPath = "link_requests/${request.id}"
        return try {
            requireUserId()
            val cleanParentEmail = request.parentEmail.trim().lowercase()
            if (approve) {
                if (matchingStudent != null) {
                    db.collection("students").document(matchingStudent.id)
                        .update(
                            mapOf(
                                "parentUid" to request.parentUid,
                                "parentEmail" to cleanParentEmail,
                                "parentName" to request.parentName.trim().ifBlank { matchingStudent.parentName.ifBlank { "Parent" } }.take(80),
                                "parentPhone" to request.parentPhone.trim().ifBlank { matchingStudent.parentPhone }.take(30),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                } else {
                    val createResult = upsertStudent(
                        Student(
                            admissionNo = request.admissionNo.trim().take(40),
                            fullName = request.studentName.trim().take(80),
                            classLevel = defaultClass.trim().ifBlank { "Hifz A" }.take(60),
                            section = "HIFZ",
                            gender = "BOY",
                            parentName = request.parentName.trim().ifBlank { "Parent" }.take(80),
                            parentEmail = cleanParentEmail,
                            parentUid = request.parentUid,
                            parentPhone = request.parentPhone.trim().take(30),
                            active = true
                        )
                    )
                    if (createResult.isFailure) {
                        return Result.failure(createResult.exceptionOrNull() ?: IllegalStateException("Failed to enroll student"))
                    }
                }
            }
            db.collection("link_requests").document(request.id)
                .update(
                    mapOf(
                        "status" to if (approve) "approved" else "rejected",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addStaffMember(staffUid: String, name: String, email: String, designation: String): Result<Unit> {
        val cleanUid = staffUid.trim()
        val docPath = "staff/$cleanUid"
        return try {
            requireUserId()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid Staff UID format" }
            require(name.isNotBlank() && email.isNotBlank() && designation.isNotBlank()) { "All staff fields required" }
            val payload = mapOf(
                "staffUid" to cleanUid,
                "name" to name.trim().take(80),
                "email" to email.trim().lowercase().take(120),
                "designation" to designation.trim().take(60),
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("staff").document(cleanUid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addAdminByEmail(email: String, name: String): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        val docPath = "admins/$cleanEmail"
        return try {
            requireUserId()
            val addedBy = auth.currentUser?.email?.trim()?.lowercase().orEmpty().ifBlank { "admin@manbaul.edu" }
            require(isEmailFormatValid(cleanEmail)) { "Enter a valid Gmail address" }
            require(name.isNotBlank()) { "Admin name is required" }
            val payload = mapOf(
                "email" to cleanEmail,
                "name" to name.trim().take(80),
                "active" to true,
                "addedByEmail" to addedBy.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("admins").document(cleanEmail).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeAdminByEmail(email: String): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        val docPath = "admins/$cleanEmail"
        return try {
            requireUserId()
            require(isEmailFormatValid(cleanEmail)) { "Invalid email" }
            db.collection("admins").document(cleanEmail).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addStaffByEmail(email: String, name: String, designation: String): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        val docPath = "staff_by_email/$cleanEmail"
        return try {
            requireUserId()
            val addedBy = auth.currentUser?.email?.trim()?.lowercase().orEmpty().ifBlank { "admin@manbaul.edu" }
            require(isEmailFormatValid(cleanEmail)) { "Enter a valid Gmail address" }
            require(name.isNotBlank() && designation.isNotBlank()) { "Name and designation required" }
            val payload = mapOf(
                "email" to cleanEmail,
                "name" to name.trim().take(80),
                "designation" to designation.trim().take(60),
                "active" to true,
                "addedByEmail" to addedBy.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("staff_by_email").document(cleanEmail).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeStaffByEmail(email: String): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        val docPath = "staff_by_email/$cleanEmail"
        return try {
            requireUserId()
            require(isEmailFormatValid(cleanEmail)) { "Invalid email" }
            db.collection("staff_by_email").document(cleanEmail).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
