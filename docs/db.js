import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  signOut,
  onAuthStateChanged
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  addDoc,
  query,
  where,
  onSnapshot,
  serverTimestamp
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";
import {
  getFirebaseConfig,
  FIRESTORE_DATABASE_ID,
  BOOTSTRAPPED_ADMIN_EMAILS
} from "./firebase-config.js";

const firebaseApp = initializeApp(getFirebaseConfig());
export const auth = getAuth(firebaseApp);
export const db = getFirestore(firebaseApp, FIRESTORE_DATABASE_ID);

const EMAIL_REGEX = /^[^/\s@]+@[^/\s@]+\.[^/\s@]+$/;

function todayStr() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}

function safeDateStr(raw) {
  const clean = (raw || "").trim().slice(0, 16);
  return clean.length >= 8 ? clean : todayStr();
}

export function isBootstrappedAdmin(user) {
  if (!user || !user.emailVerified || !user.email) return false;
  return BOOTSTRAPPED_ADMIN_EMAILS.includes(user.email.trim().toLowerCase());
}

export async function signInWithGoogle() {
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: "select_account" });
  try {
    return await signInWithPopup(auth, provider);
  } catch (err) {
    if (err?.code === "auth/popup-blocked") {
      await signInWithRedirect(auth, provider);
      return null;
    }
    throw err;
  }
}

export async function checkRedirectSignIn() {
  try {
    return await getRedirectResult(auth);
  } catch (_) {
    return null;
  }
}

export function logoutUser() {
  return signOut(auth);
}

export function subscribeAuth(cb) {
  return onAuthStateChanged(auth, cb);
}

export async function ensureUserProfile(user) {
  if (!user) return;
  const ref = doc(db, "users", user.uid);
  const snap = await getDoc(ref);
  if (!snap.exists()) {
    await setDoc(ref, {
      userId: user.uid,
      displayName: (user.displayName || "Parent").trim().slice(0, 80),
      email: (user.email || `${user.uid}@madrasa.local`).trim().slice(0, 120),
      phone: "",
      preferredLanguage: "en",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
  }
}

export async function updatePreferredLanguage(uid, lang) {
  await updateDoc(doc(db, "users", uid), {
    preferredLanguage: lang,
    updatedAt: serverTimestamp()
  });
}

export function observeDoc(pathSegments, onData, onErr) {
  return onSnapshot(
    doc(db, ...pathSegments),
    (snap) => onData(snap.exists() ? { id: snap.id, ...snap.data() } : null),
    onErr
  );
}

export function observeQuery(q, onData, onErr) {
  return onSnapshot(
    q,
    (snap) => onData(snap.docs.map((d) => ({ id: d.id, ...d.data() }))),
    onErr
  );
}

export function subscribeUserProfile(uid, onData) {
  return observeDoc(["users", uid], onData, () => {});
}

export function subscribeAdminAccess(user, onData) {
  if (isBootstrappedAdmin(user)) {
    onData(true);
    return () => {};
  }
  const email = (user?.email || "").trim().toLowerCase();
  if (!user?.emailVerified || !EMAIL_REGEX.test(email)) {
    onData(false);
    return () => {};
  }
  return observeDoc(
    ["admins", email],
    (data) => onData(Boolean(data && data.active !== false)),
    () => onData(false)
  );
}

export function subscribeStaffByUid(uid, onData) {
  return observeDoc(
    ["staff", uid],
    (data) => onData(Boolean(data && data.active !== false)),
    () => onData(false)
  );
}

export function subscribeStaffByEmail(user, onData) {
  const email = (user?.email || "").trim().toLowerCase();
  if (!user?.emailVerified || !EMAIL_REGEX.test(email)) {
    onData(false);
    return () => {};
  }
  return observeDoc(
    ["staff_by_email", email],
    (data) => onData(Boolean(data && data.active !== false)),
    () => onData(false)
  );
}

export function subscribeStudents(user, staffMode, isAdmin, onData, onErr) {
  const base = collection(db, "students");
  let q;
  if (staffMode) {
    q = isAdmin ? base : query(base, where("teacherUids", "array-contains", user.uid));
  } else if (user.email && user.emailVerified) {
    q = query(base, where("parentEmail", "==", user.email.trim().toLowerCase()));
  } else {
    q = query(base, where("parentUid", "==", user.uid));
  }
  return observeQuery(q, (list) => {
    list.sort((a, b) => (staffMode ? (a.admissionNo || "").localeCompare(b.admissionNo || "") : (a.fullName || "").localeCompare(b.fullName || "")));
    onData(list);
  }, onErr);
}

export function subscribeStudentSub(studentId, subName, user, staffMode, isAdmin, onData) {
  const base = collection(db, "students", studentId, subName);
  let q;
  if (staffMode) {
    q = isAdmin ? base : query(base, where("teacherUids", "array-contains", user.uid));
  } else if (user.email && user.emailVerified) {
    q = query(base, where("parentEmail", "==", user.email.trim().toLowerCase()));
  } else {
    q = query(base, where("parentUid", "==", user.uid));
  }
  return observeQuery(q, onData, () => onData([]));
}

export function subscribeRollCallForDate(students, dateKey, onData) {
  const cleanKey = safeDateStr(dateKey).slice(0, 12);
  if (!Array.isArray(students) || !students.length || cleanKey.length < 8) {
    onData({});
    return () => {};
  }
  const map = {};
  const unsubs = students.slice(0, 200).map((stu) =>
    onSnapshot(
      doc(db, "students", stu.id, "attendance", cleanKey),
      (snap) => {
        if (snap.exists()) {
          map[stu.id] = { id: snap.id, ...snap.data() };
        } else {
          delete map[stu.id];
        }
        onData({ ...map });
      },
      () => {}
    )
  );
  return () => unsubs.forEach((u) => u());
}

export function subscribeNotices(onData) {
  const q = query(collection(db, "notices"), where("visibility", "==", "published"));
  return observeQuery(q, (list) => {
    list.sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
    onData(list);
  }, () => onData([]));
}

export function subscribeMadrasaInfo(onData) {
  return observeDoc(["madrasa_info", "main"], onData, () => {});
}

export function subscribeLinkRequests(uid, staffMode, isAdmin, onData) {
  const base = collection(db, "link_requests");
  const q = staffMode && isAdmin ? base : query(base, where("parentUid", "==", uid));
  return observeQuery(q, (list) => {
    list.sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
    onData(list);
  }, () => onData([]));
}

export function subscribeAdminList(isAdmin, onData) {
  if (!isAdmin) { onData([]); return () => {}; }
  return observeQuery(collection(db, "admins"), onData, () => onData([]));
}

export function subscribeEmailStaffList(isAdmin, onData) {
  if (!isAdmin) { onData([]); return () => {}; }
  return observeQuery(collection(db, "staff_by_email"), onData, () => onData([]));
}

// Mutations matching firestore.rules strictly
export async function upsertStudent(uid, student) {
  const admissionNo = (student.admissionNo || "").trim().slice(0, 40);
  const fullName = (student.fullName || "").trim().slice(0, 80);
  if (!admissionNo || !fullName) throw new Error("Admission No and Student Name are required");
  const teachers = Array.from(new Set([...(student.teacherUids || []), uid].filter(Boolean))).slice(0, 20);
  const payload = {
    admissionNo,
    fullName,
    arabicName: (student.arabicName || "").trim().slice(0, 80),
    tamilName: (student.tamilName || "").trim().slice(0, 80),
    classLevel: (student.classLevel || "").trim().slice(0, 60) || "Hifz A",
    section: student.section || "HIFZ",
    gender: student.gender || "BOY",
    parentName: (student.parentName || "").trim().slice(0, 80) || "Parent",
    parentEmail: (student.parentEmail || "").trim().toLowerCase().slice(0, 120),
    parentUid: (student.parentUid || "").trim().slice(0, 128),
    parentPhone: (student.parentPhone || "").trim().slice(0, 30),
    ustadName: (student.ustadName || "").trim().slice(0, 80),
    currentSurahOrBook: (student.currentSurahOrBook || "").trim().slice(0, 100),
    teacherUids: teachers,
    active: true,
    updatedAt: serverTimestamp()
  };
  if (student.id) {
    await updateDoc(doc(db, "students", student.id), payload);
  } else {
    await addDoc(collection(db, "students"), { ...payload, createdAt: serverTimestamp() });
  }
}

export function deleteStudent(studentId) {
  return deleteDoc(doc(db, "students", studentId));
}

export async function markAttendance(uid, student, dateKey, status, note) {
  const cleanKey = safeDateStr(dateKey).slice(0, 12);
  const ref = doc(db, "students", student.id, "attendance", cleanKey);
  const existing = await getDoc(ref);
  const teachers = Array.from(new Set([...(student.teacherUids || []), uid].filter(Boolean))).slice(0, 20);
  const payload = {
    parentUid: student.parentUid || "",
    parentEmail: student.parentEmail || "",
    teacherUids: teachers,
    dateKey: cleanKey,
    status,
    note: (note || "").trim().slice(0, 240),
    alertSent: status === "ABSENT",
    markedByUid: uid,
    updatedAt: serverTimestamp()
  };
  if (existing.exists()) {
    await updateDoc(ref, payload);
  } else {
    await setDoc(ref, { ...payload, studentId: student.id, createdAt: serverTimestamp() });
  }
}

function subBaseFields(uid, student) {
  return {
    studentId: student.id,
    parentUid: student.parentUid || "",
    parentEmail: student.parentEmail || "",
    teacherUids: Array.from(new Set([...(student.teacherUids || []), uid].filter(Boolean))).slice(0, 20),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };
}

export function addProgress(uid, student, p) {
  return addDoc(collection(db, "students", student.id, "progress"), {
    ...subBaseFields(uid, student),
    category: p.category,
    subjectOrSurah: p.subjectOrSurah.trim().slice(0, 100),
    currentLesson: p.currentLesson.trim().slice(0, 120),
    qualityRating: p.qualityRating,
    remarks: (p.remarks || "").trim().slice(0, 300),
    recordedDate: safeDateStr(p.recordedDate)
  });
}

export function addExam(uid, student, e) {
  const obtained = Math.max(0, Math.min(1000, Math.round(Number(e.marksObtained) || 0)));
  const max = Math.max(1, Math.min(1000, Math.round(Number(e.maxMarks) || 100)));
  return addDoc(collection(db, "students", student.id, "exams"), {
    ...subBaseFields(uid, student),
    examTitle: e.examTitle.trim().slice(0, 80),
    subject: e.subject.trim().slice(0, 80),
    marksObtained: obtained,
    maxMarks: max,
    grade: (e.grade || "").trim().slice(0, 12) || "A",
    teacherRemarks: (e.teacherRemarks || "").trim().slice(0, 300),
    examDate: safeDateStr(e.examDate)
  });
}

export function addHomework(uid, student, h) {
  return addDoc(collection(db, "students", student.id, "homework"), {
    ...subBaseFields(uid, student),
    title: h.title.trim().slice(0, 100),
    subject: h.subject.trim().slice(0, 80),
    description: (h.description || h.title).trim().slice(0, 400) || "Homework assigned",
    dueDate: safeDateStr(h.dueDate),
    homeworkType: h.homeworkType,
    status: "ASSIGNED"
  });
}

export function toggleHomework(studentId, hwId, newStatus) {
  return updateDoc(doc(db, "students", studentId, "homework", hwId), {
    status: newStatus,
    updatedAt: serverTimestamp()
  });
}

export function addDiscipline(uid, student, d) {
  return addDoc(collection(db, "students", student.id, "discipline"), {
    ...subBaseFields(uid, student),
    category: d.category,
    title: d.title.trim().slice(0, 100),
    notes: (d.notes || d.title).trim().slice(0, 400) || "Noted by Madrasa",
    severity: d.severity,
    recordedDate: safeDateStr(d.recordedDate),
    recordedByName: (d.recordedByName || "").trim().slice(0, 80) || "Madrasa Ustad"
  });
}

export function addFee(uid, student, f) {
  const cleanDue = safeDateStr(f.dueDate);
  const parsedAmt = Math.round(Number(f.amount) || 0);
  return addDoc(collection(db, "students", student.id, "fees"), {
    ...subBaseFields(uid, student),
    title: f.title.trim().slice(0, 100),
    monthLabel: f.monthLabel.trim().slice(0, 40),
    amount: Math.max(0, Math.min(1000000, parsedAmt)),
    currency: (f.currency || "").trim().slice(0, 8) || "LKR",
    status: f.status,
    dueDate: cleanDue,
    paidDate: f.status === "PAID" ? cleanDue : "",
    receiptNo: f.status === "PAID" ? (f.receiptNo || `RCPT-${Date.now() % 10000}`).trim().slice(0, 40) : "",
    paymentMethod: f.status === "PAID" ? "Madrasa Office" : ""
  });
}

export function markFeePaid(studentId, feeId, today) {
  return updateDoc(doc(db, "students", studentId, "fees", feeId), {
    status: "PAID",
    paidDate: safeDateStr(today),
    receiptNo: `RCPT-${Date.now() % 10000}`,
    paymentMethod: "Madrasa Office",
    updatedAt: serverTimestamp()
  });
}

export function deleteStudentRecord(studentId, subName, docId) {
  return deleteDoc(doc(db, "students", studentId, subName, docId));
}

export function sendStudentMessage(uid, student, senderName, senderRole, body) {
  const cleanBody = (body || "").trim().slice(0, 1000);
  if (!cleanBody) throw new Error("Message cannot be empty");
  const cleanRole = ["PARENT", "USTAD", "ADMIN"].includes(senderRole) ? senderRole : "PARENT";
  const teachers = cleanRole === "PARENT"
    ? Array.from(new Set((student.teacherUids || []).filter(Boolean))).slice(0, 20)
    : Array.from(new Set([...(student.teacherUids || []), uid].filter(Boolean))).slice(0, 20);
  return addDoc(collection(db, "students", student.id, "messages"), {
    studentId: student.id,
    parentUid: student.parentUid || "",
    parentEmail: student.parentEmail || "",
    teacherUids: teachers,
    senderUid: uid,
    senderName: (senderName || (cleanRole === "PARENT" ? "Parent" : "Ustad")).trim().slice(0, 80) || "User",
    senderRole: cleanRole,
    body: cleanBody,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
}

export function deleteStudentMessage(studentId, messageId) {
  return deleteDoc(doc(db, "students", studentId, "messages", messageId));
}

export function publishNotice(uid, n) {
  return addDoc(collection(db, "notices"), {
    title: n.title.trim().slice(0, 120),
    titleTamil: (n.titleTamil || "").trim().slice(0, 120),
    body: n.body.trim().slice(0, 1000),
    bodyTamil: (n.bodyTamil || "").trim().slice(0, 1000),
    category: n.category || "GENERAL",
    eventDate: (n.eventDate || "").trim().slice(0, 24),
    urgent: Boolean(n.urgent),
    visibility: "published",
    createdByUid: uid,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
}

export function deleteNotice(noticeId) {
  return deleteDoc(doc(db, "notices", noticeId));
}

export function saveMadrasaInfo(info) {
  const phone = (info.phone || "").trim().slice(0, 30) || "+94 65 224 5678";
  return setDoc(doc(db, "madrasa_info", "main"), {
    collegeName: (info.collegeName || "").trim().slice(0, 100) || "Manbaul Khairath Islamic College",
    arabicName: (info.arabicName || "").trim().slice(0, 100) || "المدرسة المنبع الخيرات",
    tamilName: (info.tamilName || "").trim().slice(0, 100) || "மன்பஉல் கைராத் இஸ்லாமியக் கல்லூரி",
    address: (info.address || "").trim().slice(0, 240) || "Manbaul Khairath Campus",
    phone,
    emergencyPhone: (info.emergencyPhone || "").trim().slice(0, 30) || phone,
    email: (info.email || "").trim().slice(0, 120) || "office@manbaulkhairath.edu",
    officeHours: (info.officeHours || "").trim().slice(0, 100) || "Mon - Sat, 8:00 AM - 4:30 PM",
    principalName: (info.principalName || "").trim().slice(0, 80) || "Principal Office",
    visibility: "public",
    bannerImageBase64: info.bannerImageBase64 || "",
    backgroundImageBase64: info.backgroundImageBase64 || "",
    backgroundOpacity: Math.max(0, Math.min(55, parseInt(info.backgroundOpacity, 10) || 0)),
    cardOpacity: Math.max(75, Math.min(100, parseInt(info.cardOpacity, 10) || 90)),
    welcomeBannerTitle: (info.welcomeBannerTitle || "").trim().slice(0, 120),
    welcomeBannerMessage: (info.welcomeBannerMessage || "").trim().slice(0, 320),
    defaultFeeCurrency: (info.defaultFeeCurrency || "").trim().slice(0, 8) || "LKR",
    defaultMonthlyFee: Math.max(0, Math.min(1000000, parseInt(info.defaultMonthlyFee, 10) || 0)),
    customClassesCsv: (info.customClassesCsv || "").trim().slice(0, 400),
    updatedAt: serverTimestamp()
  });
}

export function submitLinkRequest(user, phone, admissionNo, studentName, note) {
  return addDoc(collection(db, "link_requests"), {
    parentUid: user.uid,
    parentEmail: (user.email || `${user.uid}@madrasa.local`).trim().toLowerCase().slice(0, 120),
    parentName: (user.displayName || "").trim().slice(0, 80) || "Parent",
    parentPhone: (phone || "").trim().slice(0, 30),
    admissionNo: admissionNo.trim().slice(0, 40),
    studentName: studentName.trim().slice(0, 80),
    note: (note || "").trim().slice(0, 240),
    status: "pending",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
}

export async function resolveLinkRequest(uid, req, approve, matchingStudent, defaultClass = "Hifz A") {
  const cleanEmail = (req.parentEmail || "").trim().toLowerCase().slice(0, 120);
  if (approve) {
    if (matchingStudent) {
      await updateDoc(doc(db, "students", matchingStudent.id), {
        parentUid: req.parentUid || "",
        parentEmail: cleanEmail,
        parentName: (req.parentName || matchingStudent.parentName || "Parent").trim().slice(0, 80) || "Parent",
        parentPhone: (req.parentPhone || matchingStudent.parentPhone || "").trim().slice(0, 30),
        updatedAt: serverTimestamp()
      });
    } else {
      await upsertStudent(uid, {
        admissionNo: req.admissionNo,
        fullName: req.studentName,
        classLevel: defaultClass || "Hifz A",
        section: "HIFZ",
        gender: "BOY",
        parentName: req.parentName || "Parent",
        parentEmail: cleanEmail,
        parentUid: req.parentUid || "",
        parentPhone: req.parentPhone || ""
      });
    }
  }
  await updateDoc(doc(db, "link_requests", req.id), {
    status: approve ? "approved" : "rejected",
    updatedAt: serverTimestamp()
  });
}

export function addAdminByEmail(addedByEmail, email, name) {
  const clean = email.trim().toLowerCase();
  if (!EMAIL_REGEX.test(clean)) throw new Error("Enter a valid Gmail address");
  return setDoc(doc(db, "admins", clean), {
    email: clean,
    name: (name || "").trim().slice(0, 80) || "Co-Admin",
    active: true,
    addedByEmail: (addedByEmail || "").trim().toLowerCase().slice(0, 120) || "admin@manbaul.edu",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
}

export function removeAdminByEmail(email) {
  return deleteDoc(doc(db, "admins", email.trim().toLowerCase()));
}

export function addStaffByEmail(addedByEmail, email, name, designation) {
  const clean = email.trim().toLowerCase();
  if (!EMAIL_REGEX.test(clean)) throw new Error("Enter a valid Gmail address");
  return setDoc(doc(db, "staff_by_email", clean), {
    email: clean,
    name: (name || "").trim().slice(0, 80) || "Teacher",
    designation: (designation || "").trim().slice(0, 60) || "Ustad",
    active: true,
    addedByEmail: (addedByEmail || "").trim().toLowerCase().slice(0, 120) || "admin@manbaul.edu",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
}

export function removeStaffByEmail(email) {
  return deleteDoc(doc(db, "staff_by_email", email.trim().toLowerCase()));
}
