package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String) {
    TAMIL("ta"),
    ENGLISH("en");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code == raw } ?: ENGLISH
    }
}

enum class MadrasaSection {
    HIFZ, KITAB, NAZIRA, ALIM;

    companion object {
        fun safeValueOf(raw: String?): MadrasaSection =
            entries.firstOrNull { it.name == raw } ?: HIFZ
    }
}

enum class StudentGender {
    BOY, GIRL;

    companion object {
        fun safeValueOf(raw: String?): StudentGender =
            entries.firstOrNull { it.name == raw } ?: BOY
    }
}

enum class AttendanceStatus {
    PRESENT, ABSENT, LEAVE;

    companion object {
        fun safeValueOf(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

enum class ProgressCategory {
    HIFZ, KITAB, NAZIRA, ACADEMIC;

    companion object {
        fun safeValueOf(raw: String?): ProgressCategory =
            entries.firstOrNull { it.name == raw } ?: HIFZ
    }
}

enum class QualityRating {
    EXCELLENT, GOOD, NEEDS_PRACTICE;

    companion object {
        fun safeValueOf(raw: String?): QualityRating =
            entries.firstOrNull { it.name == raw } ?: GOOD
    }
}

enum class HomeworkType {
    MEMORIZATION, REVISION, WRITTEN;

    companion object {
        fun safeValueOf(raw: String?): HomeworkType =
            entries.firstOrNull { it.name == raw } ?: MEMORIZATION
    }
}

enum class HomeworkStatus {
    ASSIGNED, COMPLETED;

    companion object {
        fun safeValueOf(raw: String?): HomeworkStatus =
            entries.firstOrNull { it.name == raw } ?: ASSIGNED
    }
}

enum class DisciplineCategory {
    CONDUCT, UNIFORM, RESPECT, ACHIEVEMENT, ATTENTION;

    companion object {
        fun safeValueOf(raw: String?): DisciplineCategory =
            entries.firstOrNull { it.name == raw } ?: CONDUCT
    }
}

enum class DisciplineSeverity {
    POSITIVE, ADVISORY, NEEDS_ATTENTION;

    companion object {
        fun safeValueOf(raw: String?): DisciplineSeverity =
            entries.firstOrNull { it.name == raw } ?: POSITIVE
    }
}

enum class FeeStatus {
    PAID, PENDING, OVERDUE;

    companion object {
        fun safeValueOf(raw: String?): FeeStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class NoticeCategory {
    HOLIDAY, MEETING, EVENT, GENERAL;

    companion object {
        fun safeValueOf(raw: String?): NoticeCategory =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val preferredLanguage: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val staffUid: String = "",
    val name: String = "",
    val email: String = "",
    val designation: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAccessEntry(
    @DocumentId val id: String = "",
    val email: String = "",
    val name: String = "",
    val active: Boolean = true,
    val addedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EmailStaffEntry(
    @DocumentId val id: String = "",
    val email: String = "",
    val name: String = "",
    val designation: String = "",
    val active: Boolean = true,
    val addedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val admissionNo: String = "",
    val fullName: String = "",
    val arabicName: String = "",
    val tamilName: String = "",
    val classLevel: String = "",
    val section: String = "HIFZ",
    val gender: String = "BOY",
    val parentName: String = "",
    val parentEmail: String = "",
    val parentUid: String = "",
    val parentPhone: String = "",
    val ustadName: String = "",
    val currentSurahOrBook: String = "",
    val teacherUids: List<String> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val parentUid: String = "",
    val parentEmail: String = "",
    val teacherUids: List<String> = emptyList(),
    val dateKey: String = "",
    val status: String = "PRESENT",
    val note: String = "",
    val alertSent: Boolean = false,
    val markedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AcademicProgress(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val parentUid: String = "",
    val parentEmail: String = "",
    val teacherUids: List<String> = emptyList(),
    val category: String = "HIFZ",
    val subjectOrSurah: String = "",
    val currentLesson: String = "",
    val qualityRating: String = "GOOD",
    val remarks: String = "",
    val recordedDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamResult(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val parentUid: String = "",
    val parentEmail: String = "",
    val teacherUids: List<String> = emptyList(),
    val examTitle: String = "",
    val subject: String = "",
    val marksObtained: Long = 0L,
    val maxMarks: Long = 100L,
    val grade: String = "",
    val teacherRemarks: String = "",
    val examDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HomeworkItem(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val parentUid: String = "",
    val parentEmail: String = "",
    val teacherUids: List<String> = emptyList(),
    val title: String = "",
    val subject: String = "",
    val description: String = "",
    val dueDate: String = "",
    val homeworkType: String = "MEMORIZATION",
    val status: String = "ASSIGNED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DisciplineRemark(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val parentUid: String = "",
    val parentEmail: String = "",
    val teacherUids: List<String> = emptyList(),
    val category: String = "CONDUCT",
    val title: String = "",
    val notes: String = "",
    val severity: String = "POSITIVE",
    val recordedDate: String = "",
    val recordedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeeRecord(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val parentUid: String = "",
    val parentEmail: String = "",
    val teacherUids: List<String> = emptyList(),
    val title: String = "",
    val monthLabel: String = "",
    val amount: Long = 0L,
    val currency: String = "LKR",
    val status: String = "PENDING",
    val dueDate: String = "",
    val paidDate: String = "",
    val receiptNo: String = "",
    val paymentMethod: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Notice(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleTamil: String = "",
    val body: String = "",
    val bodyTamil: String = "",
    val category: String = "GENERAL",
    val eventDate: String = "",
    val urgent: Boolean = false,
    val visibility: String = "published",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MadrasaInfo(
    @DocumentId val id: String = "",
    val collegeName: String = "Manbaul Khairath Islamic College",
    val arabicName: String = "المدرسة المنبع الخيرات",
    val tamilName: String = "மன்பஉல் கைராத் இஸ்லாமியக் கல்லூரி",
    val address: String = "Manbaul Khairath Campus, Mosque Road",
    val phone: String = "+94 65 224 5678",
    val emergencyPhone: String = "+94 77 123 4567",
    val email: String = "office@manbaulkhairath.edu",
    val officeHours: String = "Mon - Sat, 8:00 AM - 4:30 PM",
    val principalName: String = "Principal Office",
    val visibility: String = "public",
    val bannerImageBase64: String = "",
    val backgroundImageBase64: String = "",
    val backgroundOpacity: Int = 18,
    val cardOpacity: Int = 90,
    val welcomeBannerTitle: String = "",
    val welcomeBannerMessage: String = "",
    val defaultFeeCurrency: String = "LKR",
    val defaultMonthlyFee: Long = 2500L,
    val customClassesCsv: String = "Hifz A, Hifz B, Nazira 1, Kitab 1, Alim Year 1",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LinkRequest(
    @DocumentId val id: String = "",
    val parentUid: String = "",
    val parentEmail: String = "",
    val parentName: String = "",
    val parentPhone: String = "",
    val admissionNo: String = "",
    val studentName: String = "",
    val note: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentMessage(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val parentUid: String = "",
    val parentEmail: String = "",
    val teacherUids: List<String> = emptyList(),
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = "PARENT",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun consecutiveLeaveDays(records: List<AttendanceRecord>): Int {
    val sorted = records.sortedByDescending { it.dateKey }
    var count = 0
    for (rec in sorted) {
        if (rec.status == AttendanceStatus.ABSENT.name || rec.status == AttendanceStatus.LEAVE.name) {
            count++
        } else {
            break
        }
    }
    return count
}

fun serverTimestampsForCreate(): Map<String, Any> = mapOf(
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
)
