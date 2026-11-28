const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_muaath";
const ADMIN_EMAIL = "muaathahamed04@gmail.com";
const ADMIN_2_UID = "admin_muaath_02";
const ADMIN_2_EMAIL = "muaathahamed02@gmail.com";
const TEACHER_UID = "ustad_bilal";
const TEACHER_EMAIL = "bilal@manbaul.edu";
const PARENT_A_UID = "parent_ibrahim";
const PARENT_A_EMAIL = "ibrahim@example.com";
const PARENT_B_UID = "parent_karim";
const PARENT_B_EMAIL = "karim@example.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("students").get());
  await assertFails(unauthDb.collection("notices").where("visibility", "==", "published").get());
  await assertFails(unauthDb.collection("madrasa_info").doc("main").get());
  await assertFails(
    unauthDb.collection("users").doc("anon").set({
      userId: "anon",
      displayName: "Anon",
      email: "a@b.com",
      preferredLanguage: "ta",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profiles enforce ownership, validation, and block ghost/immutable updates", async () => {
  const parentDb = testEnv.authenticatedContext(PARENT_A_UID, {
    email: PARENT_A_EMAIL,
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext(PARENT_B_UID, {
    email: PARENT_B_EMAIL,
    email_verified: true,
  }).firestore();

  const created = pastDate(10000);
  await assertSucceeds(
    parentDb.collection("users").doc(PARENT_A_UID).set({
      userId: PARENT_A_UID,
      displayName: "Ibrahim",
      email: PARENT_A_EMAIL,
      phone: "+94771234567",
      preferredLanguage: "ta",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    parentDb.collection("users").doc(PARENT_A_UID).update({
      preferredLanguage: "en",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user get/write fails
  await assertFails(otherDb.collection("users").doc(PARENT_A_UID).get());
  await assertFails(otherDb.collection("users").doc(PARENT_A_UID).update({ displayName: "Hack", updatedAt: pastDate() }));

  // Ghost field & future timestamp rejected
  await assertFails(
    parentDb.collection("users").doc(PARENT_A_UID).update({
      role: "admin",
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    parentDb.collection("users").doc(PARENT_A_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Spoofed unverified admin email is rejected; verified admin can manage staff", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofedAdminDb.collection("staff").doc(TEACHER_UID).set({
      staffUid: TEACHER_UID,
      name: "Ustad Bilal",
      email: TEACHER_EMAIL,
      designation: "Hifz Ustad",
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("staff").doc(TEACHER_UID).set({
      staffUid: TEACHER_UID,
      name: "Ustad Bilal",
      email: TEACHER_EMAIL,
      designation: "Hifz Ustad",
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Secondary admin (muaathahamed02@gmail.com) must also be verified and can manage staff & students
  const spoofedAdmin2Db = testEnv.authenticatedContext("spoof_uid_2", {
    email: ADMIN_2_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofedAdmin2Db.collection("students").get());

  const admin2Db = testEnv.authenticatedContext(ADMIN_2_UID, {
    email: ADMIN_2_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(admin2Db.collection("students").get());
  await assertSucceeds(
    admin2Db.collection("staff").doc("ustad_zayd").set({
      staffUid: "ustad_zayd",
      name: "Ustad Zayd",
      email: "zayd@manbaul.edu",
      designation: "Kitab Ustad",
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Staff & Parent student + subcollection parity, query alignment, and isolation", async () => {
  // Seed staff teacher & student via verified admin
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const created = pastDate(20000);
  await assertSucceeds(
    adminDb.collection("staff").doc(TEACHER_UID).set({
      staffUid: TEACHER_UID,
      name: "Ustad Bilal",
      email: TEACHER_EMAIL,
      designation: "Hifz Ustad",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, {
    email: TEACHER_EMAIL,
    email_verified: true,
  }).firestore();

  // Teacher creates student (NO @DocumentId 'id' field)
  await assertSucceeds(
    teacherDb.collection("students").doc("stu_01").set({
      admissionNo: "MKIC-101",
      fullName: "Muhammad Yusuf",
      arabicName: "محمد يوسف",
      tamilName: "முஹம்மது யூசுப்",
      classLevel: "Juz 12 - Hifz",
      section: "HIFZ",
      gender: "BOY",
      parentName: "Ibrahim",
      parentEmail: PARENT_A_EMAIL,
      parentUid: "",
      parentPhone: "+94771234567",
      ustadName: "Ustad Bilal",
      currentSurahOrBook: "Surah Yusuf",
      teacherUids: [TEACHER_UID],
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject payload containing 'id' field
  await assertFails(
    teacherDb.collection("students").doc("stu_02").set({
      id: "stu_02",
      admissionNo: "MKIC-102",
      fullName: "Bad Payload",
      classLevel: "Level 1",
      section: "KITAB",
      gender: "BOY",
      parentName: "Ibrahim",
      parentEmail: PARENT_A_EMAIL,
      parentUid: "",
      parentPhone: "",
      teacherUids: [TEACHER_UID],
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Teacher writes subcollections matching Kotlin payloads
  await assertSucceeds(
    teacherDb.collection("students").doc("stu_01").collection("attendance").doc("2026-11-25").set({
      studentId: "stu_01",
      parentUid: "",
      parentEmail: PARENT_A_EMAIL,
      teacherUids: [TEACHER_UID],
      dateKey: "2026-11-25",
      status: "ABSENT",
      note: "Family travel",
      alertSent: true,
      markedByUid: TEACHER_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    teacherDb.collection("students").doc("stu_01").collection("progress").doc("prog_1").set({
      studentId: "stu_01",
      parentUid: "",
      parentEmail: PARENT_A_EMAIL,
      teacherUids: [TEACHER_UID],
      category: "HIFZ",
      subjectOrSurah: "Surah Yusuf",
      currentLesson: "Ayah 1 - 30",
      qualityRating: "EXCELLENT",
      remarks: "Clear tajweed",
      recordedDate: "2026-11-25",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    teacherDb.collection("students").doc("stu_01").collection("exams").doc("exam_1").set({
      studentId: "stu_01",
      parentUid: "",
      parentEmail: PARENT_A_EMAIL,
      teacherUids: [TEACHER_UID],
      examTitle: "Term 1",
      subject: "Tajweed & Hifz",
      marksObtained: 94,
      maxMarks: 100,
      grade: "A+",
      teacherRemarks: "MashaAllah",
      examDate: "2026-11-20",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    teacherDb.collection("students").doc("stu_01").collection("homework").doc("hw_1").set({
      studentId: "stu_01",
      parentUid: "",
      parentEmail: PARENT_A_EMAIL,
      teacherUids: [TEACHER_UID],
      title: "Revise Surah Hud",
      subject: "Hifz Revision",
      description: "Revise last 2 pages before Fajr",
      dueDate: "2026-11-26",
      homeworkType: "REVISION",
      status: "ASSIGNED",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    teacherDb.collection("students").doc("stu_01").collection("discipline").doc("disc_1").set({
      studentId: "stu_01",
      parentUid: "",
      parentEmail: PARENT_A_EMAIL,
      teacherUids: [TEACHER_UID],
      category: "RESPECT",
      title: "Exemplary Adab",
      notes: "Helpful to younger students",
      severity: "POSITIVE",
      recordedDate: "2026-11-25",
      recordedByName: "Ustad Bilal",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    teacherDb.collection("students").doc("stu_01").collection("fees").doc("fee_nov").set({
      studentId: "stu_01",
      parentUid: "",
      parentEmail: PARENT_A_EMAIL,
      teacherUids: [TEACHER_UID],
      title: "Monthly Madrasa Fee",
      monthLabel: "Nov 2026",
      amount: 2500,
      currency: "LKR",
      status: "PAID",
      dueDate: "2026-11-05",
      paidDate: "2026-11-03",
      receiptNo: "RCPT-2026-118",
      paymentMethod: "Cash",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Parent A queries aligned with Kotlin repositories
  const parentADb = testEnv.authenticatedContext(PARENT_A_UID, {
    email: PARENT_A_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    parentADb.collection("students").where("parentEmail", "==", PARENT_A_EMAIL).get()
  );
  await assertSucceeds(
    parentADb.collection("students").doc("stu_01").collection("attendance")
      .where("parentEmail", "==", PARENT_A_EMAIL).get()
  );
  await assertSucceeds(
    parentADb.collection("students").doc("stu_01").collection("fees")
      .where("parentEmail", "==", PARENT_A_EMAIL).get()
  );

  // Unfiltered query by Parent A must fail
  await assertFails(parentADb.collection("students").get());
  await assertFails(parentADb.collection("students").doc("stu_01").collection("attendance").get());

  // Parent A cannot write attendance or fees
  await assertFails(
    parentADb.collection("students").doc("stu_01").collection("attendance").doc("2026-11-25").update({
      status: "PRESENT",
      updatedAt: pastDate(),
    })
  );

  // Parent B cannot read Parent A's student or subcollections
  const parentBDb = testEnv.authenticatedContext(PARENT_B_UID, {
    email: PARENT_B_EMAIL,
    email_verified: true,
  }).firestore();
  await assertFails(parentBDb.collection("students").doc("stu_01").get());
  await assertFails(
    parentBDb.collection("students").doc("stu_01").collection("fees")
      .where("parentEmail", "==", PARENT_A_EMAIL).get()
  );

  // Teacher query with teacherUids succeeds
  await assertSucceeds(
    teacherDb.collection("students").where("teacherUids", "array-contains", TEACHER_UID).get()
  );
  // Admin unfiltered query succeeds
  await assertSucceeds(adminDb.collection("students").get());
});

test("Notices, Madrasa Info, and Parent Link Requests enforce RBAC & terminal state locking", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const parentADb = testEnv.authenticatedContext(PARENT_A_UID, {
    email: PARENT_A_EMAIL,
    email_verified: true,
  }).firestore();
  const parentBDb = testEnv.authenticatedContext(PARENT_B_UID, {
    email: PARENT_B_EMAIL,
    email_verified: true,
  }).firestore();

  const created = pastDate(10000);
  await assertSucceeds(
    adminDb.collection("notices").doc("n_1").set({
      title: "Parents Meeting",
      titleTamil: "பெற்றோர் கூட்டம்",
      body: "Monthly review on Sunday 10 AM.",
      bodyTamil: "ஞாயிறு காலை 10 மணிக்கு மாதாந்திர பெற்றோர் கூட்டம்.",
      category: "MEETING",
      eventDate: "2026-11-29",
      urgent: true,
      visibility: "published",
      createdByUid: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    adminDb.collection("madrasa_info").doc("main").set({
      collegeName: "Manbaul Khairath Islamic College",
      arabicName: "المدرسة المنبع الخيرات",
      tamilName: "மன்பஉல் கைராத் இஸ்லாமியக் கல்லூரி",
      address: "12 Mosque Road, Kattankudy",
      phone: "+94652245678",
      emergencyPhone: "+94770001122",
      email: "office@manbaulkhairath.edu",
      officeHours: "Mon - Sat, 8:00 AM - 4:30 PM",
      principalName: "Ash-Sheikh M.H. Abdullah",
      visibility: "public",
      updatedAt: created,
    })
  );

  // Parents can read published notices & madrasa_info, cannot write
  await assertSucceeds(parentADb.collection("notices").where("visibility", "==", "published").get());
  await assertSucceeds(parentADb.collection("madrasa_info").doc("main").get());
  await assertFails(parentADb.collection("notices").doc("n_1").delete());
  await assertFails(parentADb.collection("madrasa_info").doc("main").update({ phone: "000", updatedAt: pastDate() }));

  // Parent A creates a link request (must be pending)
  await assertFails(
    parentADb.collection("link_requests").doc("req_1").set({
      parentUid: PARENT_A_UID,
      parentEmail: PARENT_A_EMAIL,
      parentName: "Ibrahim",
      parentPhone: "+94771234567",
      admissionNo: "MKIC-101",
      studentName: "Muhammad Yusuf",
      status: "approved",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    parentADb.collection("link_requests").doc("req_1").set({
      parentUid: PARENT_A_UID,
      parentEmail: PARENT_A_EMAIL,
      parentName: "Ibrahim",
      parentPhone: "+94771234567",
      admissionNo: "MKIC-101",
      studentName: "Muhammad Yusuf",
      note: "Please link my son",
      status: "pending",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Parent A can list own link requests; Parent B cannot
  await assertSucceeds(parentADb.collection("link_requests").where("parentUid", "==", PARENT_A_UID).get());
  await assertFails(parentBDb.collection("link_requests").doc("req_1").get());

  // Admin approves link request
  await assertSucceeds(
    adminDb.collection("link_requests").doc("req_1").update({
      status: "approved",
      updatedAt: pastDate(1000),
    })
  );
});

test("Co-admins, email teachers, live branding/transparency fields, and record deletions work cleanly", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const parentADb = testEnv.authenticatedContext(PARENT_A_UID, {
    email: PARENT_A_EMAIL,
    email_verified: true,
  }).firestore();

  const coAdminEmail = "coadmin@manbaul.edu";
  const emailTeacherEmail = "ustad.noor@manbaul.edu";
  const created = pastDate(10000);

  // Non-admin cannot add co-admin or email teacher
  await assertFails(
    parentADb.collection("admins").doc(coAdminEmail).set({
      email: coAdminEmail,
      name: "Co Admin",
      active: true,
      addedByEmail: PARENT_A_EMAIL,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Admin adds co-admin & email teacher
  await assertSucceeds(
    adminDb.collection("admins").doc(coAdminEmail).set({
      email: coAdminEmail,
      name: "Maulavi Tariq",
      active: true,
      addedByEmail: ADMIN_EMAIL,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    adminDb.collection("staff_by_email").doc(emailTeacherEmail).set({
      email: emailTeacherEmail,
      name: "Ustad Noor",
      designation: "Kitab Ustad",
      active: true,
      addedByEmail: ADMIN_EMAIL,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Co-admin gets full Admin privileges (can list students, update branding/transparency in madrasa_info)
  const coAdminDb = testEnv.authenticatedContext("coadmin_uid", {
    email: coAdminEmail,
    email_verified: true,
  }).firestore();
  await assertSucceeds(coAdminDb.collection("students").get());
  await assertSucceeds(
    coAdminDb.collection("madrasa_info").doc("main").set({
      collegeName: "Manbaul Khairath Islamic College",
      arabicName: "المدرسة المنبع الخيرات",
      tamilName: "மன்பஉல் கைராத் இஸ்லாமியக் கல்லூரி",
      address: "12 Mosque Road, Kattankudy",
      phone: "+94652245678",
      emergencyPhone: "+94770001122",
      email: "office@manbaulkhairath.edu",
      officeHours: "Mon - Sat, 8:00 AM - 4:30 PM",
      principalName: "Ash-Sheikh M.H. Abdullah",
      visibility: "public",
      bannerImageBase64: "dGVzdGJhbm5lcg==",
      backgroundImageBase64: "dGVzdGJn",
      backgroundOpacity: 24,
      cardOpacity: 88,
      welcomeBannerTitle: "Assalamu Alaikum",
      welcomeBannerMessage: "Ramadan schedule starts next Monday.",
      defaultFeeCurrency: "LKR",
      defaultMonthlyFee: 3000,
      customClassesCsv: "Hifz A, Hifz B, Alim Year 1",
      updatedAt: pastDate(2000),
    })
  );

  // Reject out-of-range backgroundOpacity
  await assertFails(
    coAdminDb.collection("madrasa_info").doc("main").update({
      backgroundOpacity: 95,
      updatedAt: pastDate(1000),
    })
  );

  // Email-authorized teacher can create & delete student + subcollection record; parent cannot
  const emailTeacherDb = testEnv.authenticatedContext("noor_uid", {
    email: emailTeacherEmail,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    emailTeacherDb.collection("students").doc("stu_del").set({
      admissionNo: "MKIC-500",
      fullName: "Zayd Ali",
      classLevel: "Hifz A",
      section: "HIFZ",
      gender: "BOY",
      parentName: "Ibrahim",
      parentEmail: PARENT_A_EMAIL,
      parentUid: "",
      parentPhone: "+94771234567",
      teacherUids: ["noor_uid"],
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    emailTeacherDb.collection("students").doc("stu_del").collection("fees").doc("f_del").set({
      studentId: "stu_del",
      parentUid: "",
      parentEmail: PARENT_A_EMAIL,
      teacherUids: ["noor_uid"],
      title: "Monthly Fee",
      monthLabel: "Dec 2026",
      amount: 3000,
      currency: "LKR",
      status: "PENDING",
      dueDate: "2026-12-05",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(parentADb.collection("students").doc("stu_del").collection("fees").doc("f_del").delete());
  await assertSucceeds(emailTeacherDb.collection("students").doc("stu_del").collection("fees").doc("f_del").delete());
  await assertSucceeds(emailTeacherDb.collection("students").doc("stu_del").delete());

  // Admin can remove email teacher and co-admin
  await assertSucceeds(adminDb.collection("staff_by_email").doc(emailTeacherEmail).delete());
  await assertSucceeds(adminDb.collection("admins").doc(coAdminEmail).delete());
});

test("Private student messages allow two-way Parent & Ustad/Admin chat while isolating other families", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, {
    email: TEACHER_EMAIL,
    email_verified: true,
  }).firestore();
  const parentADb = testEnv.authenticatedContext(PARENT_A_UID, {
    email: PARENT_A_EMAIL,
    email_verified: true,
  }).firestore();
  const parentBDb = testEnv.authenticatedContext(PARENT_B_UID, {
    email: PARENT_B_EMAIL,
    email_verified: true,
  }).firestore();

  const created = pastDate(15000);
  await assertSucceeds(
    adminDb.collection("staff").doc(TEACHER_UID).set({
      staffUid: TEACHER_UID,
      name: "Ustad Bilal",
      email: TEACHER_EMAIL,
      designation: "Hifz Ustad",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    adminDb.collection("students").doc("stu_msg").set({
      admissionNo: "MKIC-777",
      fullName: "Hassan Ali",
      classLevel: "Hifz A",
      section: "HIFZ",
      gender: "BOY",
      parentName: "Ibrahim",
      parentEmail: PARENT_A_EMAIL,
      parentUid: "",
      parentPhone: "+94771234567",
      teacherUids: [TEACHER_UID],
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Ustad initiates private message about continuous leave
  await assertSucceeds(
    teacherDb.collection("students").doc("stu_msg").collection("messages").doc("msg_1").set({
      studentId: "stu_msg",
      parentUid: "",
      parentEmail: PARENT_A_EMAIL,
      teacherUids: [TEACHER_UID],
      senderUid: TEACHER_UID,
      senderName: "Ustad Bilal",
      senderRole: "USTAD",
      body: "Assalamu Alaikum, child has been absent for 3 consecutive days.",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Parent A reads & replies anytime
  await assertSucceeds(
    parentADb.collection("students").doc("stu_msg").collection("messages")
      .where("parentEmail", "==", PARENT_A_EMAIL).get()
  );
  await assertSucceeds(
    parentADb.collection("students").doc("stu_msg").collection("messages").doc("msg_2").set({
      studentId: "stu_msg",
      parentUid: "",
      parentEmail: PARENT_A_EMAIL,
      teacherUids: [TEACHER_UID],
      senderUid: PARENT_A_UID,
      senderName: "Ibrahim",
      senderRole: "PARENT",
      body: "Wa alaikum salam, he has mild fever and will return tomorrow.",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Parent A cannot spoof senderRole as ADMIN or USTAD
  await assertFails(
    parentADb.collection("students").doc("stu_msg").collection("messages").doc("msg_spoof").set({
      studentId: "stu_msg",
      parentUid: "",
      parentEmail: PARENT_A_EMAIL,
      teacherUids: [TEACHER_UID],
      senderUid: PARENT_A_UID,
      senderName: "Ibrahim",
      senderRole: "ADMIN",
      body: "Fake admin message",
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );

  // Parent B (different family) cannot read or post to Parent A's student
  await assertFails(
    parentBDb.collection("students").doc("stu_msg").collection("messages")
      .where("parentEmail", "==", PARENT_A_EMAIL).get()
  );
  await assertFails(
    parentBDb.collection("students").doc("stu_msg").collection("messages").doc("msg_intrude").set({
      studentId: "stu_msg",
      parentUid: PARENT_B_UID,
      parentEmail: PARENT_B_EMAIL,
      teacherUids: [TEACHER_UID],
      senderUid: PARENT_B_UID,
      senderName: "Karim",
      senderRole: "PARENT",
      body: "Unauthorized message",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Admin can delete a message; parent cannot
  await assertFails(parentADb.collection("students").doc("stu_msg").collection("messages").doc("msg_1").delete());
  await assertSucceeds(adminDb.collection("students").doc("stu_msg").collection("messages").doc("msg_1").delete());
});

