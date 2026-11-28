package com.example.i18n

import com.example.model.AppLanguage
import com.example.model.AttendanceStatus
import com.example.model.DisciplineCategory
import com.example.model.DisciplineSeverity
import com.example.model.FeeStatus
import com.example.model.HomeworkStatus
import com.example.model.HomeworkType
import com.example.model.MadrasaSection
import com.example.model.NoticeCategory
import com.example.model.ProgressCategory
import com.example.model.QualityRating

data class AppStrings(
    val language: AppLanguage
) {
    private val ta: Boolean get() = language == AppLanguage.TAMIL

    val arabicTitle: String = "المدرسة المنبع الخيرات"
    val collegeName: String get() = if (ta) "மன்பஉல் கைராத் இஸ்லாமியக் கல்லூரி" else "Manbaul Khairath Islamic College"
    val collegeSubtitle: String get() = if (ta) "பெற்றோர் & ஆசிரியர் கல்விச் செயலி" else "Parent & Madrasa Academic Portal"

    // Auth
    val welcomeTitle: String get() = if (ta) "அஸ்ஸலாமு அலைக்கும்" else "Assalamu Alaikum"
    val welcomeSubtitle: String get() = if (ta) {
        "உங்கள் பிள்ளைகளின் வருகைப் பதிவு, ஹிப்ழ் / கிதாப் முன்னேற்றம், பரீட்சை மதிப்பெண்கள், கட்டணம் மற்றும் அறிவிப்புகளை உடனுக்குடன் பார்வையிடுங்கள்."
    } else {
        "Stay connected with your children's daily attendance, Hifz & Kitab progress, exam results, fees, and madrasa notices."
    }
    val signInWithGoogle: String get() = if (ta) "Google மூலம் உள்நுழையவும்" else "Sign in with Google"
    val singleAccountNote: String get() = if (ta) {
        "ஒரே கணக்கில் உங்கள் அனைத்துப் பிள்ளைகளின் விபரங்களையும் மாற்றிப் பார்க்கலாம்."
    } else {
        "Switch seamlessly between all your children from a single parent account."
    }

    // Bottom Navigation Tabs (Parent)
    val navHome: String get() = if (ta) "முகப்பு" else "Home"
    val navAttendance: String get() = if (ta) "வருகை" else "Attendance"
    val navAcademics: String get() = if (ta) "கல்வி" else "Academics"
    val navFeesNotices: String get() = if (ta) "கட்டணம்" else "Fees & News"
    val navContact: String get() = if (ta) "தொடர்பு" else "More"

    // Teacher/Admin Tabs
    val adminModeLabel: String get() = if (ta) "ஆசிரியர் / நிர்வாகப் பகுதி" else "Teacher & Admin Portal"
    val parentModeLabel: String get() = if (ta) "பெற்றோர் பார்வை" else "Parent Portal"
    val switchToAdmin: String get() = if (ta) "ஆசிரியர் பகுதிக்கு மாறவும்" else "Open Teacher / Admin Portal"
    val switchToParent: String get() = if (ta) "பெற்றோர் பார்வைக்கு மாறவும்" else "Switch to Parent View"
    val tabStudents: String get() = if (ta) "மாணவர்கள்" else "Students"
    val tabRollCall: String get() = if (ta) "வருகைப்பதிவு" else "Roll Call"
    val tabRecords: String get() = if (ta) "பதிவுகள்" else "Records"
    val tabNoticesOffice: String get() = if (ta) "அறிவிப்புகள்" else "Notices"

    // Student & Empty States
    val myChildren: String get() = if (ta) "என் பிள்ளைகள்" else "My Children"
    val admissionNoLabel: String get() = if (ta) "சேர்க்கை எண்" else "Admission No"
    val noStudentsTitle: String get() = if (ta) "மாணவர் விபரம் இணைக்கப்படவில்லை" else "No Children Linked Yet"
    val noStudentsSubtitle: String get() = if (ta) {
        "உங்கள் பிள்ளையின் சேர்க்கை எண்ணை (Admission No) உள்ளிட்டு இணைப்பு கோரிக்கை அனுப்புங்கள் அல்லது மதரஸா அலுவலகத்தைத் தொடர்பு கொள்ளவும்."
    } else {
        "Submit a student link request with your child's Admission No, or contact the Madrasa office with your signed-in email."
    }
    val requestLinkBtn: String get() = if (ta) "பிள்ளையை இணைக்க கோரிக்கை அனுப்பு" else "Request Student Link"
    val pendingLinkRequests: String get() = if (ta) "நிலுவையில் உள்ள இணைப்பு கோரிக்கைகள்" else "Pending Link Requests"

    // Attendance
    val todayStatus: String get() = if (ta) "இன்றைய வருகை" else "Today's Attendance"
    val notMarkedYet: String get() = if (ta) "இன்று இன்னும் பதிவு செய்யப்படவில்லை" else "Not marked yet today"
    val absenceAlertTitle: String get() = if (ta) "வருகை இல்லை எச்சரிக்கை!" else "Absence Alert!"
    val absenceAlertBody: String get() = if (ta) {
        "இன்று மாணவர் மதரஸாவிற்கு வரவில்லை எனப் பதிவு செய்யப்பட்டுள்ளது."
    } else {
        "Your child has been marked Absent today at the Madrasa."
    }
    val monthlySummary: String get() = if (ta) "மாதாந்திர வருகை சுருக்கம்" else "Monthly Summary"
    val attendanceRate: String get() = if (ta) "வருகை சதவீதம்" else "Attendance Rate"
    val calendarView: String get() = if (ta) "மாதாந்திர காலண்டர்" else "Calendar View"
    val dailyHistory: String get() = if (ta) "தினசரி வருகை விபரம்" else "Daily Attendance Log"
    val noAttendanceYet: String get() = if (ta) "இந்த மாதத்திற்கு வருகை பதிவுகள் இல்லை." else "No attendance records for this month yet."

    fun attendanceStatusLabel(status: AttendanceStatus): String = when (status) {
        AttendanceStatus.PRESENT -> if (ta) "வருகை (Present)" else "Present"
        AttendanceStatus.ABSENT -> if (ta) "வரவில்லை (Absent)" else "Absent"
        AttendanceStatus.LEAVE -> if (ta) "விடுமுறை (Leave)" else "Leave"
    }

    fun attendanceShortLabel(status: AttendanceStatus): String = when (status) {
        AttendanceStatus.PRESENT -> if (ta) "வருகை" else "Present"
        AttendanceStatus.ABSENT -> if (ta) "வரவில்லை" else "Absent"
        AttendanceStatus.LEAVE -> if (ta) "விடுப்பு" else "Leave"
    }

    // Academics subtabs
    val subTabProgress: String get() = if (ta) "ஹிப்ழ்/கிதாப்" else "Progress"
    val subTabExams: String get() = if (ta) "பரீட்சை" else "Exams"
    val subTabHomework: String get() = if (ta) "வீட்டுப்பாடம்" else "Homework"
    val subTabDiscipline: String get() = if (ta) "ஒழுக்கம்" else "Conduct"
    val subTabChat: String get() = if (ta) "செய்திகள்" else "Messages"
    val messageUstadBtn: String get() = if (ta) "உஸ்தாத் / நிர்வாகத்துடன் பேசு" else "Message Ustad / Office"
    val messageParentBtn: String get() = if (ta) "பெற்றோருக்கு செய்தி அனுப்பு" else "Message Parent"
    val writeMessageHint: String get() = if (ta) "செய்தி எழுதவும்..." else "Write a message..."
    val sendBtnLabel: String get() = if (ta) "அனுப்பு" else "Send"
    fun continuousLeaveTitle(days: Int): String = if (ta) {
        "தொடர்ந்து $days நாட்கள் விடுமுறை!"
    } else {
        "$days Consecutive Days Absent / Leave!"
    }
    val continuousLeaveBody: String get() = if (ta) {
        "தொடர் விடுமுறை காரணமாக உடனே செய்தி மூலம் காரணம் தெரிவிக்கவும் அல்லது தொடர்பு கொள்ளவும்."
    } else {
        "Student has been away consecutively. Please check in via message or call."
    }

    fun sectionLabel(section: MadrasaSection): String = when (section) {
        MadrasaSection.HIFZ -> if (ta) "ஹிப்ழ் (Hifz)" else "Hifz"
        MadrasaSection.KITAB -> if (ta) "கிதாப் (Kitab)" else "Kitab"
        MadrasaSection.NAZIRA -> if (ta) "நாழிரா (Nazira)" else "Nazira"
        MadrasaSection.ALIM -> if (ta) "ஆலிம் (Alim)" else "Alim"
    }

    fun progressCategoryLabel(cat: ProgressCategory): String = when (cat) {
        ProgressCategory.HIFZ -> if (ta) "ஹிப்ழ்" else "Hifz"
        ProgressCategory.KITAB -> if (ta) "கிதாப்" else "Kitab"
        ProgressCategory.NAZIRA -> if (ta) "நாழிரா" else "Nazira"
        ProgressCategory.ACADEMIC -> if (ta) "கல்வி" else "Academic"
    }

    fun qualityLabel(q: QualityRating): String = when (q) {
        QualityRating.EXCELLENT -> if (ta) "மிகச் சிறப்பு" else "Excellent"
        QualityRating.GOOD -> if (ta) "நன்று" else "Good"
        QualityRating.NEEDS_PRACTICE -> if (ta) "பயிற்சி தேவை" else "Needs Practice"
    }

    fun homeworkTypeLabel(t: HomeworkType): String = when (t) {
        HomeworkType.MEMORIZATION -> if (ta) "மனனம்" else "Memorization"
        HomeworkType.REVISION -> if (ta) "மீள்பார்வை" else "Revision"
        HomeworkType.WRITTEN -> if (ta) "எழுத்துப் பாடம்" else "Written"
    }

    fun homeworkStatusLabel(s: HomeworkStatus): String = when (s) {
        HomeworkStatus.ASSIGNED -> if (ta) "செய்ய வேண்டியது" else "Assigned"
        HomeworkStatus.COMPLETED -> if (ta) "முடிந்தது" else "Completed"
    }

    fun disciplineCategoryLabel(c: DisciplineCategory): String = when (c) {
        DisciplineCategory.CONDUCT -> if (ta) "நடத்தை" else "Conduct"
        DisciplineCategory.UNIFORM -> if (ta) "சீருடை" else "Uniform"
        DisciplineCategory.RESPECT -> if (ta) "மரியாதை / அதப்" else "Respect & Adab"
        DisciplineCategory.ACHIEVEMENT -> if (ta) "சாதனை" else "Achievement"
        DisciplineCategory.ATTENTION -> if (ta) "சிறப்பு கவனம்" else "Needs Attention"
    }

    fun disciplineSeverityLabel(s: DisciplineSeverity): String = when (s) {
        DisciplineSeverity.POSITIVE -> if (ta) "பாராட்டு" else "Positive"
        DisciplineSeverity.ADVISORY -> if (ta) "ஆலோசனை" else "Advisory"
        DisciplineSeverity.NEEDS_ATTENTION -> if (ta) "கவனம் தேவை" else "Needs Attention"
    }

    // Fees & Notices
    val subTabFees: String get() = if (ta) "கட்டண விபரம்" else "Fees & Receipts"
    val subTabNotices: String get() = if (ta) "அறிவிப்புகள்" else "Notices & Events"
    val receiptLabel: String get() = if (ta) "ரசீது எண்" else "Receipt No"
    val dueDateLabel: String get() = if (ta) "கடைசி தேதி" else "Due Date"
    val paidDateLabel: String get() = if (ta) "செலுத்திய தேதி" else "Paid On"

    fun feeStatusLabel(s: FeeStatus): String = when (s) {
        FeeStatus.PAID -> if (ta) "செலுத்தப்பட்டது (Paid)" else "Paid"
        FeeStatus.PENDING -> if (ta) "நிலுவை (Pending)" else "Pending"
        FeeStatus.OVERDUE -> if (ta) "காலம் கடந்தது (Overdue)" else "Overdue"
    }

    fun noticeCategoryLabel(c: NoticeCategory): String = when (c) {
        NoticeCategory.HOLIDAY -> if (ta) "விடுமுறை" else "Holiday"
        NoticeCategory.MEETING -> if (ta) "பெற்றோர் கூட்டம்" else "Parent Meeting"
        NoticeCategory.EVENT -> if (ta) "சிறப்பு நிகழ்வு" else "Event"
        NoticeCategory.GENERAL -> if (ta) "பொது அறிவிப்பு" else "General"
    }

    // Contact & Settings
    val madrasaContactTitle: String get() = if (ta) "மதரஸா அலுவலகத் தொடர்பு" else "Madrasa Office & Support"
    val callOffice: String get() = if (ta) "அலுவலக அழைப்பு" else "Call Office"
    val emergencyContact: String get() = if (ta) "அவசரத் தொடர்பு" else "Emergency Line"
    val emailOffice: String get() = if (ta) "மின்னஞ்சல்" else "Email Office"
    val officeHoursLabel: String get() = if (ta) "அலுவலக நேரம்" else "Office Hours"
    val principalLabel: String get() = if (ta) "அதிபர்" else "Principal"
    val languageSettingTitle: String get() = if (ta) "மொழி (Language)" else "App Language"
    val alertsPermissionTitle: String get() = if (ta) "வருகை & அறிவிப்பு அலர்ட்" else "Absence & Notice Alerts"
    val enableAlertsBtn: String get() = if (ta) "நோட்டிபிகேஷன் அனுமதி" else "Enable Alerts"
    val alertsEnabledLabel: String get() = if (ta) "அலர்ட் இயக்கப்பட்டது" else "Alerts Enabled"
    val signOutLabel: String get() = if (ta) "வெளியேறு (Sign Out)" else "Sign Out"

    // Generic actions & empty
    val saveLabel: String get() = if (ta) "சேமிக்கவும்" else "Save"
    val cancelLabel: String get() = if (ta) "ரத்து" else "Cancel"
    val submitLabel: String get() = if (ta) "சமர்ப்பிக்கவும்" else "Submit"
    val retryLabel: String get() = if (ta) "மீண்டும் முயற்சி" else "Retry"
    val approveLabel: String get() = if (ta) "அனுமதி" else "Approve"
    val rejectLabel: String get() = if (ta) "நிராகரி" else "Reject"
    val noRecordsYet: String get() = if (ta) "தற்போது பதிவுகள் எதுவும் இல்லை." else "No records found yet."
}
