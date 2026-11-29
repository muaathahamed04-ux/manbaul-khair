import {
  checkRedirectSignIn,
  signInWithGoogle,
  logoutUser,
  subscribeAuth,
  ensureUserProfile,
  updatePreferredLanguage,
  subscribeUserProfile,
  subscribeAdminAccess,
  subscribeStaffByUid,
  subscribeStaffByEmail,
  subscribeStudents,
  subscribeStudentSub,
  subscribeRollCallForDate,
  subscribeNotices,
  subscribeMadrasaInfo,
  subscribeLinkRequests,
  subscribeAdminList,
  subscribeEmailStaffList,
  deleteStudent,
  markAttendance,
  toggleHomework,
  markFeePaid,
  deleteStudentRecord,
  sendStudentMessage,
  deleteStudentMessage,
  deleteNotice,
  resolveLinkRequest
} from "./db.js";
import { STRINGS } from "./i18n.js";
import {
  escapeHtml,
  toDataUrl,
  todayKey,
  openLinkModal,
  openStudentModal,
  openRecordModal,
  openNoticeModal,
  openOfficeModal,
  openBrandingModal,
  openTeamModal,
  openWebConfigModal
} from "./modals.js";

const state = {
  authLoading: true,
  user: null,
  authError: null,
  lang: localStorage.getItem("mkic_lang_pref") || "en",
  isAdmin: false,
  isStaffUid: false,
  isStaffEmail: false,
  staffMode: false,
  parentTab: "home",
  staffTab: "students",
  acadSubTab: "progress",
  feesSubTab: "fees",
  recSubTab: "progress",
  searchQuery: "",
  students: [],
  selectedStudentId: null,
  attendance: [],
  progress: [],
  exams: [],
  homework: [],
  discipline: [],
  fees: [],
  messages: [],
  chatDraft: "",
  rollCallDate: todayKey(),
  rollCallMap: {},
  notices: [],
  madrasaInfo: null,
  linkRequests: [],
  admins: [],
  staffList: [],
  deferredInstallPrompt: null,
  isInstalled: window.matchMedia?.("(display-mode: standalone)").matches || window.navigator.standalone === true
};

const unsubs = {
  profile: null,
  admin: null,
  staffUid: null,
  staffEmail: null,
  students: null,
  linkReq: null,
  admins: null,
  staffList: null,
  rollCall: null,
  subCollections: []
};

function clearUserSubs() {
  ["profile", "admin", "staffUid", "staffEmail", "students", "linkReq", "admins", "staffList", "rollCall"].forEach((k) => {
    if (unsubs[k]) { unsubs[k](); unsubs[k] = null; }
  });
  unsubs.subCollections.forEach((u) => u());
  unsubs.subCollections = [];
}

function showToast(msg) {
  const el = document.getElementById("toastRoot");
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(showToast._t);
  showToast._t = setTimeout(() => el.classList.add("hidden"), 3000);
}

function isStaff() {
  return state.isAdmin || state.isStaffUid || state.isStaffEmail;
}

function selectedStudent() {
  return state.students.find((st) => st.id === state.selectedStudentId) || state.students[0] || null;
}

function applyThemeFromInfo() {
  const m = state.madrasaInfo;
  const root = document.documentElement;
  const bgOp = m?.backgroundOpacity != null ? Math.max(0, Math.min(55, Number(m.backgroundOpacity))) : 18;
  const cardOp = m?.cardOpacity != null ? Math.max(75, Math.min(100, Number(m.cardOpacity))) : 90;
  root.style.setProperty("--bg-alpha", (bgOp / 100).toFixed(2));
  root.style.setProperty("--card-alpha", (cardOp / 100).toFixed(2));

  const bgPhotoEl = document.getElementById("backdropPhoto");
  if (m?.backgroundImageBase64 && bgOp > 0) {
    bgPhotoEl.style.backgroundImage = `url("${toDataUrl(m.backgroundImageBase64)}")`;
    bgPhotoEl.classList.remove("hidden");
  } else {
    bgPhotoEl.style.backgroundImage = "";
    bgPhotoEl.classList.add("hidden");
  }
}

function bindStudentSubCollections() {
  unsubs.subCollections.forEach((u) => u());
  unsubs.subCollections = [];
  const stu = selectedStudent();
  if (!stu || !state.user) {
    state.attendance = [];
    state.progress = [];
    state.exams = [];
    state.homework = [];
    state.discipline = [];
    state.fees = [];
    state.messages = [];
    return;
  }
  const staffMode = isStaff() && state.staffMode;
  const map = {
    attendance: (list) => { state.attendance = list.sort((a, b) => (b.dateKey || "").localeCompare(a.dateKey || "")); render(); },
    progress: (list) => { state.progress = list.sort((a, b) => (b.recordedDate || "").localeCompare(a.recordedDate || "")); render(); },
    exams: (list) => { state.exams = list.sort((a, b) => (b.examDate || "").localeCompare(a.examDate || "")); render(); },
    homework: (list) => { state.homework = list.sort((a, b) => (b.dueDate || "").localeCompare(a.dueDate || "")); render(); },
    discipline: (list) => { state.discipline = list.sort((a, b) => (b.recordedDate || "").localeCompare(a.recordedDate || "")); render(); },
    fees: (list) => { state.fees = list.sort((a, b) => (b.dueDate || "").localeCompare(a.dueDate || "")); render(); },
    messages: (list) => { state.messages = list.sort((a, b) => (a.createdAt?.seconds || 0) - (b.createdAt?.seconds || 0)); render(); }
  };
  Object.entries(map).forEach(([subName, cb]) => {
    unsubs.subCollections.push(subscribeStudentSub(stu.id, subName, state.user, staffMode, state.isAdmin, cb));
  });
}

function bindRollCall() {
  if (unsubs.rollCall) { unsubs.rollCall(); unsubs.rollCall = null; }
  const staffMode = isStaff() && state.staffMode;
  if (!staffMode || !state.user || !state.students.length) {
    state.rollCallMap = {};
    return;
  }
  unsubs.rollCall = subscribeRollCallForDate(state.students, state.rollCallDate || todayKey(), (map) => {
    state.rollCallMap = map;
    render();
  });
}

function bindStudents() {
  if (unsubs.students) unsubs.students();
  if (unsubs.linkReq) unsubs.linkReq();
  if (!state.user) return;
  const staffMode = isStaff() && state.staffMode;
  unsubs.students = subscribeStudents(state.user, staffMode, state.isAdmin, (list) => {
    state.students = list;
    if (!state.students.some((x) => x.id === state.selectedStudentId)) {
      state.selectedStudentId = state.students[0]?.id || null;
    }
    bindStudentSubCollections();
    bindRollCall();
    render();
  }, () => {});
  unsubs.linkReq = subscribeLinkRequests(state.user.uid, staffMode, state.isAdmin, (list) => {
    state.linkRequests = list;
    render();
  });
}

function bindAdminLists() {
  if (unsubs.admins) unsubs.admins();
  if (unsubs.staffList) unsubs.staffList();
  unsubs.admins = subscribeAdminList(state.isAdmin, (list) => { state.admins = list; render(); });
  unsubs.staffList = subscribeEmailStaffList(state.isAdmin, (list) => { state.staffList = list; render(); });
}

function renderInstallBanner(s) {
  if (state.isInstalled) return "";
  const isIos = /iphone|ipad|ipod/i.test(navigator.userAgent);
  if (!state.deferredInstallPrompt && !isIos) return "";
  return `
    <div class="install-banner row-between">
      <div style="min-width:0; flex:1;">
        <div style="font-weight:800; font-size:0.9rem;">${escapeHtml(s.installBannerTitle)}</div>
        <div class="muted" style="font-size:0.78rem;">${escapeHtml(isIos && !state.deferredInstallPrompt ? s.iosInstallHint : s.installBannerSub)}</div>
      </div>
      ${state.deferredInstallPrompt ? `<button class="btn btn-primary btn-sm" id="pwaInstallBtn">${escapeHtml(s.installBtn)}</button>` : ""}
    </div>
  `;
}

function pillClass(status) {
  if (["PRESENT", "PAID", "COMPLETED", "EXCELLENT", "POSITIVE"].includes(status)) return "pill-present";
  if (["ABSENT", "OVERDUE", "NEEDS_ATTENTION"].includes(status)) return "pill-absent";
  if (["LEAVE", "PENDING", "ASSIGNED", "GOOD", "NEEDS_PRACTICE", "ADVISORY"].includes(status)) return "pill-leave";
  return "pill-neutral";
}

function statusLabel(s, code) {
  return s.statusMap?.[code] || code || "";
}

function consecutiveLeaveDays(records) {
  const sorted = [...(records || [])].sort((a, b) => (b.dateKey || "").localeCompare(a.dateKey || ""));
  let streak = 0;
  for (const r of sorted) {
    if (r.status === "ABSENT" || r.status === "LEAVE") streak++;
    else break;
  }
  return streak;
}

function renderStudentChatSection(s, stu, staffMode) {
  if (!stu) return "";
  const m = state.madrasaInfo;
  const contactPhone = staffMode ? (stu.parentPhone || "") : (m?.phone || "");
  const digits = contactPhone.replace(/\D/g, "");
  const leaveDays = consecutiveLeaveDays(state.attendance);
  const daysPrefix = leaveDays >= 2 ? `${leaveDays} ` : "";
  const quickReplies = staffMode
    ? [
        state.lang === "ta"
          ? `அஸ்ஸலாமு அலைக்கும், உங்கள் பிள்ளை தொடர்ந்து ${daysPrefix}நாட்கள் மதரஸாவிற்கு வரவில்லை. நலமா? காரணம் தெரிவிக்கவும்.`
          : `Assalamu Alaikum, ${stu.fullName} has been away for ${daysPrefix}days. Is everything well? Please update us.`,
        state.lang === "ta"
          ? "உங்கள் பிள்ளையின் ஹிப்ழ் / பாட முன்னேற்றம் குறித்து பெற்றோர் இங்கு அல்லது நேரில் தொடர்பு கொள்ளவும்."
          : `Please check in regarding ${stu.fullName}'s class progress.`
      ]
    : [
        state.lang === "ta"
          ? "அஸ்ஸலாமு அலைக்கும் உஸ்தாத், உடல்நிலை / குடும்பக் காரணத்தால் இன்று வர இயலவில்லை."
          : "Assalamu Alaikum Ustad, my child is unable to attend today due to health/family reasons.",
        state.lang === "ta"
          ? "இன்ஷா அல்லாஹ் நாளை வழக்கம்போல் மதரஸா வருவார்."
          : "InshaAllah will attend madrasa tomorrow as usual."
      ];

  return `
    ${leaveDays >= 2 ? `
      <div class="alert-banner">
        <strong>${escapeHtml(s.continuousLeaveTitle(leaveDays))}</strong>
        <div>${escapeHtml(s.continuousLeaveBody)}</div>
      </div>
    ` : ""}
    ${contactPhone ? `
      <div class="grid-2">
        <a class="btn btn-outline btn-sm" href="tel:${escapeHtml(contactPhone)}">📞 ${escapeHtml(staffMode ? "Call Parent" : s.callOffice)}</a>
        ${digits ? `<a class="btn btn-outline btn-sm" href="https://wa.me/${escapeHtml(digits)}" target="_blank" rel="noopener">💬 WhatsApp</a>` : ""}
      </div>
    ` : ""}
    <div class="glass-card card-pad" style="display:flex; flex-direction:column; gap:10px;">
      <div class="chat-list" id="chatList">
        ${state.messages.length
          ? state.messages.map((msg) => {
              const mine = msg.senderUid === state.user?.uid;
              const canDel = state.isAdmin || (staffMode && mine);
              return `
                <div class="chat-row ${mine ? "mine" : ""}">
                  <div class="chat-bubble">
                    <div class="row-between" style="gap:8px; margin-bottom:3px;">
                      <span class="small-label" style="color:var(--emerald);">${escapeHtml(msg.senderName)} (${escapeHtml(msg.senderRole)})</span>
                      ${canDel ? `<button class="btn btn-outline btn-sm" style="min-height:24px; padding:2px 7px; font-size:0.7rem;" data-del-msg="${escapeHtml(msg.id)}">✕</button>` : ""}
                    </div>
                    <div style="font-size:0.9rem; white-space:pre-wrap;">${escapeHtml(msg.body)}</div>
                  </div>
                </div>
              `;
            }).join("")
          : `<p class="muted" style="text-align:center; margin:16px 0;">${escapeHtml(state.lang === "ta" ? "உஸ்தாத் மற்றும் பெற்றோர் இருவரும் எப்போது வேண்டுமானாலும் இங்கு தனிப்பட்ட முறையில் பேசலாம்." : "Parent and Ustad/Admin can message each other privately anytime here.")}</p>`}
      </div>
      <div class="chip-wrap">
        ${quickReplies.map((tpl, idx) => `<button type="button" class="chip-btn" data-quick-msg="${idx}">${escapeHtml(tpl.slice(0, 38))}${tpl.length > 38 ? "..." : ""}</button>`).join("")}
      </div>
      <form class="chat-composer" id="chatForm">
        <input class="input" id="chatInput" placeholder="${escapeHtml(s.writeMessageHint)}" value="${escapeHtml(state.chatDraft)}" maxlength="1000" />
        <button type="submit" class="btn btn-primary btn-sm" style="flex-shrink:0;">${escapeHtml(s.sendBtnLabel)}</button>
      </form>
    </div>
  `;
}

function renderChildStrip() {
  if (!state.students.length) return "";
  return `
    <div class="student-strip">
      ${state.students.map((st) => `
        <button class="student-chip ${st.id === (selectedStudent()?.id) ? "selected" : ""}" data-select-stu="${escapeHtml(st.id)}">
          <img class="avatar-sm" src="${st.gender === "GIRL" ? "./assets/img_avatar_girl.jpg" : "./assets/img_avatar_boy.jpg"}" alt="Avatar" />
          <div>
            <div style="font-weight:700; font-size:0.86rem;">${escapeHtml(st.fullName)}</div>
            <div class="muted" style="font-size:0.72rem;">${escapeHtml(st.classLevel || st.section)}</div>
          </div>
        </button>
      `).join("")}
    </div>
  `;
}

function renderAuth(s) {
  const m = state.madrasaInfo;
  const ar = m?.arabicName || s.arabicTitle;
  const title = state.lang === "ta" ? (m?.tamilName || s.collegeName) : (m?.collegeName || s.collegeName);
  const banner = m?.bannerImageBase64 ? toDataUrl(m.bannerImageBase64) : "./assets/img_madrasa_banner.jpg";
  const host = window.location.hostname || "your-site.github.io";

  let authErrHtml = "";
  if (state.authError) {
    const code = state.authError.code || "";
    const extraHint = code === "auth/unauthorized-domain"
      ? (state.lang === "ta"
        ? `Firebase Console → Authentication → Settings → Authorized domains-இல் <strong>${escapeHtml(host)}</strong> என்பதைச் சேர்க்கவும்.`
        : `Add <strong>${escapeHtml(host)}</strong> under Firebase Console → Authentication → Settings → Authorized domains.`)
      : (code.includes("api-key") || code.includes("invalid-api-key")
        ? (state.lang === "ta"
          ? `Firebase Web App API Key சரிபார்க்க கீழே உள்ள Web Config பட்டனை பயன்படுத்தலாம்.`
          : `Use the Firebase Web Config button below to check your Web API Key & App ID.`)
        : "");
    authErrHtml = `
      <div class="alert-banner" style="text-align:left; font-size:0.82rem; margin-top:10px;">
        <strong>Sign-In Issue (${escapeHtml(code || "error")}):</strong> ${escapeHtml(state.authError.message || "")}
        ${extraHint ? `<div style="margin-top:6px;">${extraHint}</div>` : ""}
        <div style="margin-top:8px;"><button class="btn btn-outline btn-sm" id="openWebCfgBtn">Firebase Web Config</button></div>
      </div>
    `;
  }

  return `
    <div class="main-container">
      ${renderInstallBanner(s)}
      <div class="glass-card auth-hero">
        <img class="banner-img" src="${banner}" alt="Madrasa Campus" />
        <img class="emblem-circle" src="./assets/ic_madrasa_emblem_img.jpg" alt="Madrasa Emblem" />
        <div class="card-pad" style="padding-top:4px;">
          <p class="arabic" style="font-size:1.55rem; color:var(--emerald); margin:0;">${escapeHtml(ar)}</p>
          <h2 style="margin:4px 0 4px; font-size:1.18rem;">${escapeHtml(title)}</h2>
          <p class="muted" style="margin:0 0 12px;">${escapeHtml(s.collegeSubtitle)}</p>

          <div class="row" style="justify-content:center; margin-bottom:14px;">
            <button class="chip-btn ${state.lang === "en" ? "active" : ""}" data-lang="en">English</button>
            <button class="chip-btn ${state.lang === "ta" ? "active" : ""}" data-lang="ta">தமிழ்</button>
          </div>

          <p style="font-weight:700; margin:0 0 4px;">${escapeHtml(s.welcomeTitle)}</p>
          <p class="muted" style="margin:0 0 16px;">${escapeHtml(s.welcomeSubtitle)}</p>

          <button class="btn btn-primary btn-full" id="googleSignInBtn">${escapeHtml(s.signInWithGoogle)}</button>
          <p class="muted" style="font-size:0.78rem; margin:10px 0 0;">${escapeHtml(s.singleAccountNote)}</p>
          ${authErrHtml}
        </div>
      </div>
    </div>
  `;
}

function renderRecordsList(items, type, s, allowDelete, allowHwToggle, allowFeePaid, stu) {
  if (!items.length) return `<div class="glass-card card-pad"><p class="muted" style="margin:0; text-align:center;">${escapeHtml(s.noRecordsYet)}</p></div>`;
  return items.map((item) => {
    const delBtn = allowDelete
      ? `<button class="btn btn-outline btn-sm" data-del-rec="${type}:${escapeHtml(item.id)}">Delete</button>`
      : "";
    if (type === "progress") {
      return `<div class="glass-card card-pad">
        <div class="row-between"><strong>${escapeHtml(item.subjectOrSurah)}</strong><span class="pill ${pillClass(item.qualityRating)}">${escapeHtml(statusLabel(s, item.qualityRating))}</span></div>
        <div class="muted">${escapeHtml(item.category)} • ${escapeHtml(item.currentLesson)}</div>
        ${item.remarks ? `<p style="margin:6px 0 0; font-size:0.86rem;">${escapeHtml(item.remarks)}</p>` : ""}
        <div class="row-between" style="margin-top:8px;"><span class="small-label">${escapeHtml(item.recordedDate)}</span>${delBtn}</div>
      </div>`;
    }
    if (type === "exams") {
      return `<div class="glass-card card-pad">
        <div class="row-between"><strong>${escapeHtml(item.examTitle)} — ${escapeHtml(item.subject)}</strong><span class="pill pill-gold">${escapeHtml(item.marksObtained)}/${escapeHtml(item.maxMarks)} (${escapeHtml(item.grade)})</span></div>
        ${item.teacherRemarks ? `<p style="margin:6px 0 0; font-size:0.86rem;">${escapeHtml(item.teacherRemarks)}</p>` : ""}
        <div class="row-between" style="margin-top:8px;"><span class="small-label">${escapeHtml(item.examDate)}</span>${delBtn}</div>
      </div>`;
    }
    if (type === "homework") {
      const done = item.status === "COMPLETED";
      return `<div class="glass-card card-pad">
        <div class="row-between"><strong>${escapeHtml(item.title)}</strong><span class="pill ${pillClass(item.status)}">${escapeHtml(statusLabel(s, item.status))}</span></div>
        <div class="muted">${escapeHtml(item.subject)} • Due ${escapeHtml(item.dueDate)}</div>
        ${item.description ? `<p style="margin:6px 0 0; font-size:0.86rem;">${escapeHtml(item.description)}</p>` : ""}
        <div class="row-between" style="margin-top:8px;">
          ${allowHwToggle ? `<button class="btn btn-outline btn-sm" data-toggle-hw="${escapeHtml(item.id)}" data-next="${done ? "ASSIGNED" : "COMPLETED"}">${done ? "Reopen" : "Mark Completed"}</button>` : `<span></span>`}
          ${delBtn}
        </div>
      </div>`;
    }
    if (type === "discipline") {
      return `<div class="glass-card card-pad">
        <div class="row-between"><strong>${escapeHtml(item.title)}</strong><span class="pill ${pillClass(item.severity)}">${escapeHtml(statusLabel(s, item.severity))}</span></div>
        <div class="muted">${escapeHtml(item.category)} • ${escapeHtml(item.recordedByName)}</div>
        ${item.notes ? `<p style="margin:6px 0 0; font-size:0.86rem;">${escapeHtml(item.notes)}</p>` : ""}
        <div class="row-between" style="margin-top:8px;"><span class="small-label">${escapeHtml(item.recordedDate)}</span>${delBtn}</div>
      </div>`;
    }
    if (type === "fees") {
      return `<div class="glass-card card-pad">
        <div class="row-between"><strong>${escapeHtml(item.title)} (${escapeHtml(item.monthLabel)})</strong><span class="pill ${pillClass(item.status)}">${escapeHtml(statusLabel(s, item.status))}</span></div>
        <div style="font-size:1.1rem; font-weight:800; margin:4px 0;">${escapeHtml(item.currency)} ${escapeHtml(item.amount)}</div>
        <div class="muted">Due: ${escapeHtml(item.dueDate)}${item.receiptNo ? ` • Receipt: ${escapeHtml(item.receiptNo)}` : ""}</div>
        <div class="row-between" style="margin-top:8px;">
          ${allowFeePaid && item.status !== "PAID" ? `<button class="btn btn-present btn-sm" data-pay-fee="${escapeHtml(stu.id)}:${escapeHtml(item.id)}">Mark Paid</button>` : `<span></span>`}
          ${delBtn}
        </div>
      </div>`;
    }
    return "";
  }).join("");
}

function renderParentBody(s) {
  const m = state.madrasaInfo;
  const stu = selectedStudent();
  const banner = m?.bannerImageBase64 ? toDataUrl(m.bannerImageBase64) : "./assets/img_madrasa_banner.jpg";

  if (state.parentTab === "home") {
    if (!stu) {
      return `
        ${renderInstallBanner(s)}
        <div class="glass-card">
          <img class="banner-img" src="${banner}" alt="Madrasa Campus" />
          <div class="card-pad" style="text-align:center;">
            <img src="./assets/img_empty_rehal.jpg" alt="Bookstand" style="width:96px; height:96px; border-radius:18px; object-fit:cover; margin-bottom:8px;" />
            <h3 style="margin:4px 0;">${escapeHtml(s.noStudentsTitle)}</h3>
            <p class="muted">${escapeHtml(s.noStudentsSubtitle)}</p>
            <p class="small-label">Signed in: ${escapeHtml(state.user?.email)}</p>
            <button class="btn btn-primary btn-full" id="openLinkBtn">${escapeHtml(s.requestLinkBtn)}</button>
          </div>
        </div>
        ${state.linkRequests.length ? `<div class="glass-card card-pad"><strong>${escapeHtml(s.pendingLinkRequests)}</strong>
          ${state.linkRequests.map((r) => {
            const cls = r.status === "approved" ? "pill-present" : (r.status === "rejected" ? "pill-absent" : "pill-leave");
            return `<div class="row-between" style="margin-top:8px;"><span>${escapeHtml(r.studentName)} (${escapeHtml(r.admissionNo)})</span><span class="pill ${cls}">${escapeHtml((r.status || "pending").toUpperCase())}</span></div>`;
          }).join("")}
        </div>` : ""}
      `;
    }
    const todayRec = state.attendance.find((a) => a.dateKey === todayKey());
    const leaveDays = consecutiveLeaveDays(state.attendance);
    const presentCount = state.attendance.filter((a) => a.status === "PRESENT").length;
    const rate = state.attendance.length ? Math.round((presentCount * 100) / state.attendance.length) : 100;
    const pendingFees = state.fees.filter((f) => f.status !== "PAID").reduce((acc, f) => acc + (Number(f.amount) || 0), 0);

    return `
      ${renderInstallBanner(s)}
      <div class="glass-card">
        <img class="banner-img" src="${banner}" alt="Madrasa Campus" />
        ${(m?.welcomeBannerTitle || m?.welcomeBannerMessage) ? `
          <div class="card-pad" style="background:rgba(200,155,60,0.14); border-top:1px solid var(--outline);">
            ${m.welcomeBannerTitle ? `<div style="font-weight:800; color:var(--gold);">${escapeHtml(m.welcomeBannerTitle)}</div>` : ""}
            ${m.welcomeBannerMessage ? `<div class="muted" style="color:var(--ink); font-size:0.84rem;">${escapeHtml(m.welcomeBannerMessage)}</div>` : ""}
          </div>
        ` : ""}
      </div>
      ${renderChildStrip()}
      ${leaveDays >= 2 ? `
        <div class="alert-banner row-between">
          <div>
            <strong>${escapeHtml(s.continuousLeaveTitle(leaveDays))}</strong>
            <div style="font-size:0.82rem;">${escapeHtml(s.continuousLeaveBody)}</div>
          </div>
          <button class="btn btn-danger btn-sm" data-open-chat="${escapeHtml(stu.id)}" style="flex-shrink:0;">💬 ${escapeHtml(s.sendBtnLabel)}</button>
        </div>
      ` : (todayRec?.status === "ABSENT" ? `<div class="alert-banner"><strong>${escapeHtml(s.absenceAlertTitle)}</strong><div>${escapeHtml(s.absenceAlertBody)}</div></div>` : "")}
      <div class="glass-card card-pad">
        <div class="row">
          <img class="avatar-lg" src="${stu.gender === "GIRL" ? "./assets/img_avatar_girl.jpg" : "./assets/img_avatar_boy.jpg"}" alt="Student" />
          <div style="flex:1;">
            <div style="font-weight:800; font-size:1.05rem;">${escapeHtml(stu.fullName)}</div>
            <div class="muted">${escapeHtml(stu.classLevel || stu.section)} • ${escapeHtml(s.admissionNoLabel)}: ${escapeHtml(stu.admissionNo)}</div>
            ${stu.ustadName ? `<div class="small-label">Ustad: ${escapeHtml(stu.ustadName)}</div>` : ""}
          </div>
        </div>
        <hr class="divider" style="margin:10px 0;" />
        <div class="row-between">
          <span class="small-label">${escapeHtml(s.todayStatus)} (${todayKey()})</span>
          <span class="pill ${todayRec ? pillClass(todayRec.status) : "pill-neutral"}">${todayRec ? escapeHtml(statusLabel(s, todayRec.status)) : escapeHtml(s.notMarkedYet)}</span>
        </div>
        <button class="btn btn-outline btn-full btn-sm" style="margin-top:10px;" data-open-chat="${escapeHtml(stu.id)}">💬 ${escapeHtml(s.messageUstadBtn)}</button>
      </div>
      <div class="grid-3">
        <div class="glass-card card-pad" style="text-align:center;"><div class="small-label">${escapeHtml(s.attendanceRate)}</div><div class="metric-val">${rate}%</div></div>
        <div class="glass-card card-pad" style="text-align:center;"><div class="small-label">${escapeHtml(s.subTabExams)}</div><div class="metric-val">${state.exams.length}</div></div>
        <div class="glass-card card-pad" style="text-align:center;"><div class="small-label">${escapeHtml(s.subTabFees)}</div><div class="metric-val" style="font-size:1.1rem;">${escapeHtml(m?.defaultFeeCurrency || "LKR")} ${pendingFees}</div></div>
      </div>
    `;
  }

  if (state.parentTab === "attendance") {
    const presentCount = state.attendance.filter((a) => a.status === "PRESENT").length;
    const rate = state.attendance.length ? Math.round((presentCount * 100) / state.attendance.length) : 100;
    return `
      ${renderChildStrip()}
      <div class="glass-card card-pad row-between">
        <strong>${escapeHtml(s.attendanceRate)}</strong>
        <span class="pill pill-present">${rate}% (${presentCount}/${state.attendance.length})</span>
      </div>
      ${state.attendance.length
        ? state.attendance.map((a) => `<div class="glass-card card-pad row-between">
            <div><strong>${escapeHtml(a.dateKey)}</strong>${a.note ? `<div class="muted">${escapeHtml(a.note)}</div>` : ""}</div>
            <span class="pill ${pillClass(a.status)}">${escapeHtml(statusLabel(s, a.status))}</span>
          </div>`).join("")
        : `<div class="glass-card card-pad"><p class="muted" style="margin:0;">${escapeHtml(s.noAttendanceYet)}</p></div>`}
    `;
  }

  if (state.parentTab === "academics") {
    const tabs = [
      ["progress", s.subTabProgress],
      ["exams", s.subTabExams],
      ["homework", s.subTabHomework],
      ["discipline", s.subTabDiscipline],
      ["chat", `💬 ${s.subTabChat}`]
    ];
    return `
      ${renderChildStrip()}
      <div class="subtabs">
        ${tabs.map(([id, lbl]) => `<button class="subtab ${state.acadSubTab === id ? "active" : ""}" data-acad-sub="${id}">${escapeHtml(lbl)}</button>`).join("")}
      </div>
      ${state.acadSubTab === "chat"
        ? renderStudentChatSection(s, stu, false)
        : renderRecordsList(state[state.acadSubTab] || [], state.acadSubTab, s, false, false, false, stu)}
    `;
  }

  if (state.parentTab === "fees") {
    return `
      ${renderChildStrip()}
      <div class="subtabs">
        <button class="subtab ${state.feesSubTab === "fees" ? "active" : ""}" data-fees-sub="fees">${escapeHtml(s.subTabFees)}</button>
        <button class="subtab ${state.feesSubTab === "notices" ? "active" : ""}" data-fees-sub="notices">${escapeHtml(s.subTabNotices)}</button>
      </div>
      ${state.feesSubTab === "fees"
        ? renderRecordsList(state.fees, "fees", s, false, false, false, stu)
        : (state.notices.length
          ? state.notices.map((n) => `<div class="glass-card card-pad">
              <div class="row-between"><strong>${escapeHtml(state.lang === "ta" && n.titleTamil ? n.titleTamil : n.title)}</strong>${n.urgent ? `<span class="pill pill-absent">URGENT</span>` : `<span class="pill pill-gold">${escapeHtml(n.category)}</span>`}</div>
              <p style="margin:6px 0 4px; font-size:0.88rem;">${escapeHtml(state.lang === "ta" && n.bodyTamil ? n.bodyTamil : n.body)}</p>
              ${n.eventDate ? `<span class="small-label">${escapeHtml(n.eventDate)}</span>` : ""}
            </div>`).join("")
          : `<div class="glass-card card-pad"><p class="muted" style="margin:0;">${escapeHtml(s.noRecordsYet)}</p></div>`)}
    `;
  }

  return `
    ${renderInstallBanner(s)}
    <div class="glass-card card-pad" style="display:flex; flex-direction:column; gap:10px;">
      <h3 style="margin:0;">${escapeHtml(state.lang === "ta" ? (m?.tamilName || s.collegeName) : (m?.collegeName || s.collegeName))}</h3>
      <div class="muted">${escapeHtml(m?.address || "Manbaul Khairath Campus")}</div>
      <div class="small-label">${escapeHtml(s.principalLabel)}: ${escapeHtml(m?.principalName || "Principal Office")}</div>
      <div class="small-label">${escapeHtml(s.officeHoursLabel)}: ${escapeHtml(m?.officeHours || "Mon - Sat, 8:00 AM - 4:30 PM")}</div>
      <div class="grid-2">
        <a class="btn btn-primary btn-sm" href="tel:${escapeHtml(m?.phone || "")}">${escapeHtml(s.callOffice)}</a>
        <a class="btn btn-outline btn-sm" href="tel:${escapeHtml(m?.emergencyPhone || m?.phone || "")}">${escapeHtml(s.emergencyContact)}</a>
      </div>
      <a class="btn btn-outline btn-sm" href="mailto:${escapeHtml(m?.email || "")}">${escapeHtml(s.emailOffice)}: ${escapeHtml(m?.email || "office@manbaulkhairath.edu")}</a>
      <button class="btn btn-outline btn-sm" id="openLinkBtn">${escapeHtml(s.requestLinkBtn)}</button>
    </div>
    <div class="glass-card card-pad">
      <div class="row-between">
        <strong>${escapeHtml(s.languageSettingTitle)}</strong>
        <div class="row">
          <button class="chip-btn ${state.lang === "en" ? "active" : ""}" data-lang="en">English</button>
          <button class="chip-btn ${state.lang === "ta" ? "active" : ""}" data-lang="ta">தமிழ்</button>
        </div>
      </div>
      <hr class="divider" style="margin:12px 0;" />
      <div class="row-between">
        <span class="muted">${escapeHtml(state.user?.email || "")}</span>
        <button class="btn btn-danger btn-sm" id="signOutBtn">${escapeHtml(s.signOutLabel)}</button>
      </div>
    </div>
  `;
}

function renderStaffBody(s) {
  const m = state.madrasaInfo;
  const stu = selectedStudent();

  if (state.staffTab === "students") {
    const q = state.searchQuery.trim().toLowerCase();
    const list = state.students.filter((st) =>
      !q || [st.fullName, st.admissionNo, st.classLevel, st.parentEmail].some((f) => (f || "").toLowerCase().includes(q))
    );
    return `
      <div class="row">
        <input class="input" id="stuSearch" placeholder="Search name, Admission No, Parent Gmail..." value="${escapeHtml(state.searchQuery)}" />
        <button class="btn btn-primary btn-sm" id="addStuBtn" style="flex-shrink:0;">+ Add</button>
      </div>
      ${list.length
        ? list.map((st) => `<div class="glass-card card-pad">
            <div class="student-card-head">
              <img class="avatar-sm" src="${st.gender === "GIRL" ? "./assets/img_avatar_girl.jpg" : "./assets/img_avatar_boy.jpg"}" alt="Student" />
              <div class="student-card-meta">
                <strong>${escapeHtml(st.fullName)}</strong>
                <div class="muted">${escapeHtml(st.admissionNo)} • ${escapeHtml(st.classLevel || st.section)}</div>
                ${st.parentEmail ? `<div class="small-label">Parent: ${escapeHtml(st.parentEmail)}</div>` : `<div class="small-label" style="color:var(--absent);">Parent email not linked</div>`}
              </div>
            </div>
            <div class="student-card-actions">
              <button class="btn btn-outline btn-sm" data-open-chat="${escapeHtml(st.id)}" title="${escapeHtml(s.messageParentBtn)}">💬 Chat</button>
              <button class="btn btn-outline btn-sm" data-edit-stu="${escapeHtml(st.id)}">Edit</button>
              ${state.isAdmin ? `<button class="btn btn-danger btn-sm" data-del-stu="${escapeHtml(st.id)}">Del</button>` : ""}
            </div>
          </div>`).join("")
        : `<div class="glass-card card-pad"><p class="muted" style="margin:0;">No students found. Tap + Add to register.</p></div>`}
    `;
  }

  if (state.staffTab === "rollcall") {
    const activeDate = state.rollCallDate || todayKey();
    const presentCnt = state.students.filter((st) => state.rollCallMap[st.id]?.status === "PRESENT").length;
    const absentCnt = state.students.filter((st) => state.rollCallMap[st.id]?.status === "ABSENT").length;
    const leaveCnt = state.students.filter((st) => state.rollCallMap[st.id]?.status === "LEAVE").length;
    return `
      <div class="glass-card card-pad">
        <div class="row-between" style="flex-wrap:wrap;">
          <strong>Daily Roll Call</strong>
          <input type="date" class="input" id="rollCallDate" value="${escapeHtml(activeDate)}" style="width:auto; min-height:38px; padding:6px 10px;" />
        </div>
        <div class="chip-wrap" style="margin-top:8px;">
          <span class="pill pill-present">${escapeHtml(statusLabel(s, "PRESENT"))}: ${presentCnt}</span>
          <span class="pill pill-absent">${escapeHtml(statusLabel(s, "ABSENT"))}: ${absentCnt}</span>
          <span class="pill pill-leave">${escapeHtml(statusLabel(s, "LEAVE"))}: ${leaveCnt}</span>
          <span class="pill pill-neutral">${escapeHtml(s.notMarkedYet)}: ${Math.max(0, state.students.length - presentCnt - absentCnt - leaveCnt)}</span>
        </div>
      </div>
      ${state.students.map((st) => {
        const rec = state.rollCallMap[st.id];
        const cur = rec?.status || "";
        return `<div class="glass-card card-pad">
          <div class="row-between" style="margin-bottom:8px; flex-wrap:wrap;">
            <div style="font-weight:700; min-width:0; flex:1; overflow-wrap:anywhere;">
              ${escapeHtml(st.fullName)} <span class="muted">(${escapeHtml(st.classLevel || st.section)})</span>
            </div>
            <div class="row" style="gap:6px; flex-shrink:0;">
              <span class="pill ${cur ? pillClass(cur) : "pill-neutral"}">${cur ? escapeHtml(statusLabel(s, cur)) : escapeHtml(s.notMarkedYet)}</span>
              <button class="btn btn-outline btn-sm" data-open-chat="${escapeHtml(st.id)}">💬</button>
            </div>
          </div>
          <div class="grid-3">
            <button class="btn ${cur === "PRESENT" ? "btn-present" : "btn-outline"} btn-sm" data-att="${escapeHtml(st.id)}:PRESENT">${cur === "PRESENT" ? "✓ " : ""}Present</button>
            <button class="btn ${cur === "ABSENT" ? "btn-absent" : "btn-outline"} btn-sm" data-att="${escapeHtml(st.id)}:ABSENT">${cur === "ABSENT" ? "✓ " : ""}Absent</button>
            <button class="btn ${cur === "LEAVE" ? "btn-leave" : "btn-outline"} btn-sm" data-att="${escapeHtml(st.id)}:LEAVE">${cur === "LEAVE" ? "✓ " : ""}Leave</button>
          </div>
        </div>`;
      }).join("")}
    `;
  }

  if (state.staffTab === "records") {
    const tabs = [["progress", s.subTabProgress], ["exams", s.subTabExams], ["homework", s.subTabHomework], ["discipline", s.subTabDiscipline], ["fees", s.subTabFees], ["chat", `💬 ${s.subTabChat} (${state.messages.length})`]];
    const leaveDays = consecutiveLeaveDays(state.attendance);
    return `
      ${renderChildStrip()}
      <div class="subtabs">
        ${tabs.map(([id, lbl]) => `<button class="subtab ${state.recSubTab === id ? "active" : ""}" data-rec-sub="${id}">${escapeHtml(lbl)}</button>`).join("")}
      </div>
      ${state.recSubTab === "chat"
        ? renderStudentChatSection(s, stu, true)
        : `
          ${stu && leaveDays >= 2 ? `
            <div class="alert-banner row-between">
              <div><strong>${escapeHtml(s.continuousLeaveTitle(leaveDays))}</strong><div style="font-size:0.82rem;">${escapeHtml(s.continuousLeaveBody)}</div></div>
              <button class="btn btn-danger btn-sm" data-open-chat="${escapeHtml(stu.id)}" style="flex-shrink:0;">💬 ${escapeHtml(s.messageParentBtn)}</button>
            </div>
          ` : ""}
          ${stu ? `<button class="btn btn-primary btn-full" id="addRecBtn">+ Add ${escapeHtml(tabs.find((x) => x[0] === state.recSubTab)?.[1] || "Record")} for ${escapeHtml(stu.fullName)}</button>` : ""}
          ${stu ? renderRecordsList(state[state.recSubTab] || [], state.recSubTab, s, state.isAdmin, true, true, stu) : ""}
        `}
    `;
  }

  return `
    ${state.isAdmin ? `
      <div class="glass-card card-pad" style="display:flex; flex-direction:column; gap:8px;">
        <h3 style="margin:0;">Admin Controls (Instant Sync)</h3>
        <button class="btn btn-outline btn-full" id="openOfficeBtn">Edit College Name & Office Info</button>
        <button class="btn btn-outline btn-full" id="openBrandingBtn">Photos, Transparency Glass & Defaults</button>
        <button class="btn btn-outline btn-full" id="openTeamBtn">Manage Co-Admins & Teachers (Gmail)</button>
      </div>
      ${state.linkRequests.filter((r) => r.status === "pending").map((r) => {
        const match = state.students.find((st) => (st.admissionNo || "").trim().toLowerCase() === (r.admissionNo || "").trim().toLowerCase());
        return `
        <div class="glass-card card-pad">
          <strong>Link Request: ${escapeHtml(r.studentName)} (${escapeHtml(r.admissionNo)})</strong>
          <div class="muted">Parent: ${escapeHtml(r.parentName)} (${escapeHtml(r.parentEmail)})</div>
          <div class="small-label" style="margin-top:4px; color:${match ? "var(--present)" : "var(--gold)"};">
            ${match ? `Matches student: ${escapeHtml(match.fullName)}` : "Approving will enroll as a new student & link this parent"}
          </div>
          <div class="row" style="margin-top:8px;">
            <button class="btn btn-present btn-sm" data-req-ok="${escapeHtml(r.id)}">${escapeHtml(s.approveLabel)}</button>
            <button class="btn btn-absent btn-sm" data-req-no="${escapeHtml(r.id)}">${escapeHtml(s.rejectLabel)}</button>
          </div>
        </div>
      `;
      }).join("")}
    ` : ""}
    <div class="glass-card card-pad row-between">
      <strong>Notices & Events</strong>
      <button class="btn btn-primary btn-sm" id="addNoticeBtn">+ Publish Notice</button>
    </div>
    ${state.notices.map((n) => `
      <div class="glass-card card-pad">
        <div class="row-between"><strong>${escapeHtml(state.lang === "ta" && n.titleTamil ? n.titleTamil : n.title)}</strong>${state.isAdmin ? `<button class="btn btn-outline btn-sm" data-del-notice="${escapeHtml(n.id)}">Delete</button>` : ""}</div>
        <p style="margin:6px 0 0; font-size:0.86rem;">${escapeHtml(state.lang === "ta" && n.bodyTamil ? n.bodyTamil : n.body)}</p>
      </div>
    `).join("")}
    <div class="glass-card card-pad row-between">
      <div class="row">
        <button class="chip-btn ${state.lang === "en" ? "active" : ""}" data-lang="en">English</button>
        <button class="chip-btn ${state.lang === "ta" ? "active" : ""}" data-lang="ta">தமிழ்</button>
      </div>
      <button class="btn btn-danger btn-sm" id="signOutBtn">${escapeHtml(s.signOutLabel)}</button>
    </div>
  `;
}

function render() {
  applyThemeFromInfo();
  const s = STRINGS[state.lang] || STRINGS.en;
  const appEl = document.getElementById("app");
  if (state.authLoading) return;

  const activeId = document.activeElement?.id;
  const selStart = document.activeElement?.selectionStart;

  if (!state.user) {
    appEl.innerHTML = renderAuth(s);
    bindEvents();
    return;
  }

  const m = state.madrasaInfo;
  const ar = m?.arabicName || s.arabicTitle;
  const college = state.lang === "ta" ? (m?.tamilName || s.collegeName) : (m?.collegeName || s.collegeName);
  const staffMode = isStaff() && state.staffMode;

  const navItems = staffMode
    ? [["students", "👥", s.tabStudents], ["rollcall", "✓", s.tabRollCall], ["records", "📚", s.tabRecords], ["admin", "⚙️", s.tabNoticesOffice]]
    : [["home", "🏠", s.navHome], ["attendance", "📅", s.navAttendance], ["academics", "📖", s.navAcademics], ["fees", "💳", s.navFeesNotices], ["contact", "☎️", s.navContact]];
  const curTab = staffMode ? state.staffTab : state.parentTab;

  appEl.innerHTML = `
    <header class="top-header">
      <div class="top-header-inner">
        <div class="brand-titles">
          <p class="brand-arabic arabic">${escapeHtml(ar)}</p>
          <p class="brand-name">${escapeHtml(college)}</p>
        </div>
        <div class="header-actions">
          ${isStaff() ? `<button class="pill-btn ${staffMode ? "active-gold" : ""}" id="modeToggleBtn">${escapeHtml(staffMode ? s.switchToParent : s.switchToAdmin)}</button>` : ""}
          <button class="pill-btn" data-lang="${state.lang === "en" ? "ta" : "en"}" title="${escapeHtml(s.languageSettingTitle)}">🌐 ${state.lang === "ta" ? "தமிழ்" : "EN"}</button>
        </div>
      </div>
    </header>
    <main class="main-container">${staffMode ? renderStaffBody(s) : renderParentBody(s)}</main>
    <nav class="bottom-nav">
      ${navItems.map(([id, icon, lbl]) => `
        <button class="nav-item ${curTab === id ? "active" : ""}" data-nav="${id}">
          <span class="nav-icon">${icon}</span><span>${escapeHtml(lbl)}</span>
        </button>
      `).join("")}
    </nav>
  `;
  bindEvents();

  if (activeId === "chatInput" || activeId === "stuSearch") {
    const restored = document.getElementById(activeId);
    if (restored) {
      restored.focus();
      if (typeof selStart === "number") restored.setSelectionRange(selStart, selStart);
    }
  }
  const chatListEl = document.getElementById("chatList");
  if (chatListEl) chatListEl.scrollTop = chatListEl.scrollHeight;
}

function bindEvents() {
  const s = STRINGS[state.lang] || STRINGS.en;
  const appEl = document.getElementById("app");

  appEl.querySelector("#googleSignInBtn")?.addEventListener("click", async () => {
    state.authError = null;
    try { await signInWithGoogle(); } catch (err) { state.authError = err; render(); }
  });
  appEl.querySelector("#openWebCfgBtn")?.addEventListener("click", () => openWebConfigModal({ showToast }));
  appEl.querySelector("#pwaInstallBtn")?.addEventListener("click", async () => {
    if (!state.deferredInstallPrompt) return;
    state.deferredInstallPrompt.prompt();
    const res = await state.deferredInstallPrompt.userChoice;
    if (res?.outcome === "accepted") state.deferredInstallPrompt = null;
    render();
  });
  appEl.querySelectorAll("[data-lang]").forEach((b) => b.addEventListener("click", async () => {
    state.lang = b.dataset.lang;
    localStorage.setItem("mkic_lang_pref", state.lang);
    if (state.user) updatePreferredLanguage(state.user.uid, state.lang).catch(() => {});
    render();
  }));
  appEl.querySelector("#signOutBtn")?.addEventListener("click", () => logoutUser());
  appEl.querySelector("#modeToggleBtn")?.addEventListener("click", () => {
    state.staffMode = !state.staffMode;
    bindStudents();
    render();
  });
  appEl.querySelectorAll("[data-nav]").forEach((b) => b.addEventListener("click", () => {
    if (isStaff() && state.staffMode) state.staffTab = b.dataset.nav; else state.parentTab = b.dataset.nav;
    render();
  }));
  appEl.querySelectorAll("[data-select-stu]").forEach((b) => b.addEventListener("click", () => {
    state.selectedStudentId = b.dataset.selectStu;
    bindStudentSubCollections();
    render();
  }));
  appEl.querySelectorAll("[data-acad-sub]").forEach((b) => b.addEventListener("click", () => { state.acadSubTab = b.dataset.acadSub; render(); }));
  appEl.querySelectorAll("[data-fees-sub]").forEach((b) => b.addEventListener("click", () => { state.feesSubTab = b.dataset.feesSub; render(); }));
  appEl.querySelectorAll("[data-rec-sub]").forEach((b) => b.addEventListener("click", () => { state.recSubTab = b.dataset.recSub; render(); }));
  appEl.querySelector("#openLinkBtn")?.addEventListener("click", () => openLinkModal({ user: state.user, s, showToast }));

  appEl.querySelector("#stuSearch")?.addEventListener("input", (e) => {
    const pos = e.target.selectionStart ?? e.target.value.length;
    state.searchQuery = e.target.value;
    render();
    const nextInput = document.getElementById("stuSearch");
    if (nextInput) {
      nextInput.focus();
      nextInput.setSelectionRange(pos, pos);
    }
  });
  appEl.querySelector("#addStuBtn")?.addEventListener("click", () => openStudentModal({ user: state.user, student: null, madrasaInfo: state.madrasaInfo, s, showToast }));
  appEl.querySelectorAll("[data-edit-stu]").forEach((b) => b.addEventListener("click", () => {
    const stu = state.students.find((x) => x.id === b.dataset.editStu);
    if (stu) openStudentModal({ user: state.user, student: stu, madrasaInfo: state.madrasaInfo, s, showToast });
  }));
  appEl.querySelectorAll("[data-del-stu]").forEach((b) => b.addEventListener("click", async () => {
    if (!confirm("Delete this student permanently?")) return;
    try {
      await deleteStudent(b.dataset.delStu);
      showToast("Student deleted");
    } catch (e) {
      showToast(e.message || "Delete failed");
    }
  }));
  appEl.querySelector("#rollCallDate")?.addEventListener("change", (e) => {
    state.rollCallDate = e.target.value || todayKey();
    bindRollCall();
    render();
  });
  appEl.querySelectorAll("[data-att]").forEach((b) => b.addEventListener("click", async () => {
    const [stuId, status] = b.dataset.att.split(":");
    const stu = state.students.find((x) => x.id === stuId);
    if (!stu) return;
    const activeDate = state.rollCallDate || todayKey();
    try {
      state.rollCallMap = { ...state.rollCallMap, [stu.id]: { ...(state.rollCallMap[stu.id] || {}), status, dateKey: activeDate } };
      render();
      await markAttendance(state.user.uid, stu, activeDate, status, "");
      showToast(`${stu.fullName}: ${statusLabel(s, status)}`);
    } catch (e) {
      showToast(e.message || "Attendance update failed");
    }
  }));
  appEl.querySelector("#addRecBtn")?.addEventListener("click", () => {
    const stu = selectedStudent();
    if (stu) openRecordModal({ type: state.recSubTab, user: state.user, student: stu, madrasaInfo: state.madrasaInfo, s, showToast });
  });
  appEl.querySelectorAll("[data-toggle-hw]").forEach((b) => b.addEventListener("click", async () => {
    const stu = selectedStudent();
    if (!stu) return;
    try {
      await toggleHomework(stu.id, b.dataset.toggleHw, b.dataset.next);
    } catch (e) {
      showToast(e.message || "Update failed");
    }
  }));
  appEl.querySelectorAll("[data-pay-fee]").forEach((b) => b.addEventListener("click", async () => {
    const [stuId, feeId] = b.dataset.payFee.split(":");
    try {
      await markFeePaid(stuId, feeId, todayKey());
      showToast("Fee marked Paid");
    } catch (e) {
      showToast(e.message || "Payment update failed");
    }
  }));
  appEl.querySelectorAll("[data-del-rec]").forEach((b) => b.addEventListener("click", async () => {
    const [sub, docId] = b.dataset.delRec.split(":");
    const stu = selectedStudent();
    if (!stu) return;
    try {
      await deleteStudentRecord(stu.id, sub, docId);
      showToast("Record deleted");
    } catch (e) {
      showToast(e.message || "Delete failed");
    }
  }));
  appEl.querySelector("#addNoticeBtn")?.addEventListener("click", () => openNoticeModal({ user: state.user, s, showToast }));
  appEl.querySelectorAll("[data-del-notice]").forEach((b) => b.addEventListener("click", async () => {
    try {
      await deleteNotice(b.dataset.delNotice);
      showToast("Notice deleted");
    } catch (e) {
      showToast(e.message || "Delete failed");
    }
  }));
  appEl.querySelector("#openOfficeBtn")?.addEventListener("click", () => openOfficeModal({ madrasaInfo: state.madrasaInfo, s, showToast }));
  appEl.querySelector("#openBrandingBtn")?.addEventListener("click", () => openBrandingModal({ madrasaInfo: state.madrasaInfo, s, showToast }));
  appEl.querySelector("#openTeamBtn")?.addEventListener("click", () => openTeamModal({ user: state.user, admins: state.admins, staffList: state.staffList, s, showToast }));
  appEl.querySelectorAll("[data-req-ok], [data-req-no]").forEach((b) => b.addEventListener("click", async () => {
    const approve = Boolean(b.dataset.reqOk);
    const id = b.dataset.reqOk || b.dataset.reqNo;
    const req = state.linkRequests.find((r) => r.id === id);
    if (!req) return;
    const match = state.students.find((st) => (st.admissionNo || "").trim().toLowerCase() === (req.admissionNo || "").trim().toLowerCase());
    const defaultClass = (state.madrasaInfo?.customClassesCsv || "").split(",").map((x) => x.trim()).filter(Boolean)[0] || "Hifz A";
    try {
      await resolveLinkRequest(state.user.uid, req, approve, match, defaultClass);
      showToast(approve ? (match ? "Approved & linked to student" : "Student enrolled & parent linked") : "Request rejected");
    } catch (e) {
      showToast(e.message || "Action failed");
    }
  }));
  appEl.querySelectorAll("[data-open-chat]").forEach((b) => b.addEventListener("click", () => {
    const stuId = b.dataset.openChat;
    if (stuId && state.selectedStudentId !== stuId) {
      state.selectedStudentId = stuId;
      bindStudentSubCollections();
    }
    if (isStaff() && state.staffMode) {
      state.staffTab = "records";
      state.recSubTab = "chat";
    } else {
      state.parentTab = "academics";
      state.acadSubTab = "chat";
    }
    render();
  }));
  appEl.querySelector("#chatInput")?.addEventListener("input", (e) => {
    state.chatDraft = e.target.value;
  });
  appEl.querySelectorAll("[data-quick-msg]").forEach((b) => b.addEventListener("click", () => {
    const stu = selectedStudent();
    if (!stu) return;
    const staffMode = isStaff() && state.staffMode;
    const leaveDays = consecutiveLeaveDays(state.attendance);
    const daysPrefix = leaveDays >= 2 ? `${leaveDays} ` : "";
    const templates = staffMode
      ? [
          state.lang === "ta"
            ? `அஸ்ஸலாமு அலைக்கும், உங்கள் பிள்ளை தொடர்ந்து ${daysPrefix}நாட்கள் மதரஸாவிற்கு வரவில்லை. நலமா? காரணம் தெரிவிக்கவும்.`
            : `Assalamu Alaikum, ${stu.fullName} has been away for ${daysPrefix}days. Is everything well? Please update us.`,
          state.lang === "ta"
            ? "உங்கள் பிள்ளையின் ஹிப்ழ் / பாட முன்னேற்றம் குறித்து பெற்றோர் இங்கு அல்லது நேரில் தொடர்பு கொள்ளவும்."
            : `Please check in regarding ${stu.fullName}'s class progress.`
        ]
      : [
          state.lang === "ta"
            ? "அஸ்ஸலாமு அலைக்கும் உஸ்தாத், உடல்நிலை / குடும்பக் காரணத்தால் இன்று வர இயலவில்லை."
            : "Assalamu Alaikum Ustad, my child is unable to attend today due to health/family reasons.",
          state.lang === "ta"
            ? "இன்ஷா அல்லாஹ் நாளை வழக்கம்போல் மதரஸா வருவார்."
            : "InshaAllah will attend madrasa tomorrow as usual."
        ];
    const picked = templates[Number(b.dataset.quickMsg)];
    if (picked) {
      state.chatDraft = picked;
      const inp = document.getElementById("chatInput");
      if (inp) { inp.value = picked; inp.focus(); }
    }
  }));
  appEl.querySelector("#chatForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const stu = selectedStudent();
    const body = (state.chatDraft || document.getElementById("chatInput")?.value || "").trim();
    if (!stu || !body || !state.user) return;
    const staffMode = isStaff() && state.staffMode;
    const role = staffMode ? (state.isAdmin ? "ADMIN" : "USTAD") : "PARENT";
    const senderName = state.user.displayName || state.user.email || (role === "PARENT" ? "Parent" : "Ustad");
    try {
      state.chatDraft = "";
      await sendStudentMessage(state.user.uid, stu, senderName, role, body);
      render();
    } catch (err) {
      showToast(err.message || "Failed to send message");
    }
  });
  appEl.querySelectorAll("[data-del-msg]").forEach((b) => b.addEventListener("click", async () => {
    const stu = selectedStudent();
    if (!stu) return;
    try {
      await deleteStudentMessage(stu.id, b.dataset.delMsg);
      showToast("Message deleted");
    } catch (err) {
      showToast(err.message || "Delete failed");
    }
  }));
}

// Bootstrap PWA & Firebase listeners
if ("serviceWorker" in navigator) {
  navigator.serviceWorker.register("./sw.js").catch(() => {});
}
window.addEventListener("beforeinstallprompt", (e) => {
  e.preventDefault();
  state.deferredInstallPrompt = e;
  render();
});
window.addEventListener("appinstalled", () => {
  state.isInstalled = true;
  state.deferredInstallPrompt = null;
  render();
});

subscribeMadrasaInfo((info) => { state.madrasaInfo = info; render(); });
subscribeNotices((list) => { state.notices = list; render(); });
checkRedirectSignIn();

subscribeAuth(async (user) => {
  clearUserSubs();
  state.authLoading = false;
  state.user = user;
  if (!user) {
    state.isAdmin = false;
    state.isStaffUid = false;
    state.isStaffEmail = false;
    state.staffMode = false;
    state.students = [];
    state.selectedStudentId = null;
    state.attendance = [];
    state.progress = [];
    state.exams = [];
    state.homework = [];
    state.discipline = [];
    state.fees = [];
    state.messages = [];
    state.chatDraft = "";
    state.rollCallMap = {};
    state.linkRequests = [];
    state.admins = [];
    state.staffList = [];
    render();
    return;
  }
  ensureUserProfile(user).catch(() => {});
  unsubs.profile = subscribeUserProfile(user.uid, (p) => {
    const explicitlyChosen = p?.updatedAt?.seconds && p?.createdAt?.seconds && p.updatedAt.seconds > p.createdAt.seconds;
    if (p?.preferredLanguage && !localStorage.getItem("mkic_lang_pref") && (p.preferredLanguage === "en" || explicitlyChosen)) {
      state.lang = p.preferredLanguage;
    }
    render();
  });
  unsubs.admin = subscribeAdminAccess(user, (v) => { state.isAdmin = v; bindAdminLists(); bindStudents(); render(); });
  unsubs.staffUid = subscribeStaffByUid(user.uid, (v) => { state.isStaffUid = v; bindStudents(); render(); });
  unsubs.staffEmail = subscribeStaffByEmail(user, (v) => { state.isStaffEmail = v; bindStudents(); render(); });
  bindStudents();
  render();
});
