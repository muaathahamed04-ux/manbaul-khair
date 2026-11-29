import {
  submitLinkRequest,
  upsertStudent,
  addProgress,
  addExam,
  addHomework,
  addDiscipline,
  addFee,
  publishNotice,
  saveMadrasaInfo,
  addAdminByEmail,
  removeAdminByEmail,
  addStaffByEmail,
  removeStaffByEmail
} from "./db.js";
import { BOOTSTRAPPED_ADMIN_EMAILS, getFirebaseConfig } from "./firebase-config.js";

export function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

export function toDataUrl(rawOrDataUrl) {
  if (!rawOrDataUrl) return "";
  if (rawOrDataUrl.startsWith("data:")) return rawOrDataUrl;
  return `data:image/jpeg;base64,${rawOrDataUrl}`;
}

export function todayKey() {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

export async function compressImageFileToRawBase64(file, maxDim = 900) {
  const bitmapUrl = URL.createObjectURL(file);
  try {
    const img = await new Promise((resolve, reject) => {
      const i = new Image();
      i.onload = () => resolve(i);
      i.onerror = () => reject(new Error("Invalid image file"));
      i.src = bitmapUrl;
    });
    const ratio = Math.min(1, maxDim / Math.max(img.width || 1, img.height || 1));
    const w = Math.max(1, Math.round((img.width || maxDim) * ratio));
    const h = Math.max(1, Math.round((img.height || maxDim) * ratio));
    const canvas = document.createElement("canvas");
    canvas.width = w;
    canvas.height = h;
    const ctx = canvas.getContext("2d");
    ctx.drawImage(img, 0, 0, w, h);

    for (const q of [0.75, 0.6, 0.45, 0.35]) {
      const dataUrl = canvas.toDataURL("image/jpeg", q);
      const raw = dataUrl.split(",")[1] || "";
      if (raw.length <= 260000) return raw;
    }
    const fallback = canvas.toDataURL("image/jpeg", 0.3).split(",")[1] || "";
    if (fallback.length > 420000) {
      throw new Error("Image too large. Pick a smaller photo.");
    }
    return fallback;
  } finally {
    URL.revokeObjectURL(bitmapUrl);
  }
}

function showModal(html, onBind) {
  const root = document.getElementById("modalRoot");
  root.innerHTML = `<div class="modal-backdrop" id="modalBackdrop"><div class="modal-panel">${html}</div></div>`;
  const close = () => { root.innerHTML = ""; };
  root.querySelector("#modalBackdrop").addEventListener("click", (e) => {
    if (e.target.id === "modalBackdrop") close();
  });
  root.querySelectorAll("[data-close-modal]").forEach((btn) => btn.addEventListener("click", close));
  onBind(root, close);
}

export function openLinkModal({ user, s, showToast }) {
  showModal(`
    <h3 style="margin:0;">${escapeHtml(s.requestLinkBtn)}</h3>
    <div class="field-group"><label>Admission No *</label><input class="input" id="lrAdm" placeholder="MK-2026-001" /></div>
    <div class="field-group"><label>Student Name *</label><input class="input" id="lrName" /></div>
    <div class="field-group"><label>Parent Phone</label><input class="input" id="lrPhone" type="tel" /></div>
    <div class="field-group"><label>Note for Office</label><textarea id="lrNote"></textarea></div>
    <div class="row" style="justify-content:flex-end;">
      <button class="btn btn-outline btn-sm" data-close-modal>${escapeHtml(s.cancelLabel)}</button>
      <button class="btn btn-primary btn-sm" id="lrSubmit">${escapeHtml(s.submitLabel)}</button>
    </div>
  `, (root, close) => {
    root.querySelector("#lrSubmit").addEventListener("click", async () => {
      const adm = root.querySelector("#lrAdm").value.trim();
      const name = root.querySelector("#lrName").value.trim();
      if (!adm || !name) return showToast("Enter Admission No and Student Name");
      try {
        await submitLinkRequest(
          user,
          root.querySelector("#lrPhone").value,
          adm,
          name,
          root.querySelector("#lrNote").value
        );
        close();
        showToast("Link request submitted");
      } catch (e) {
        showToast(e.message || "Failed to submit");
      }
    });
  });
}

export function openStudentModal({ user, student, madrasaInfo, s, showToast }) {
  const presetClasses = (madrasaInfo?.customClassesCsv || "Hifz A, Hifz B, Kitab Year 1, Kitab Year 2, Nazira")
    .split(",")
    .map((x) => x.trim())
    .filter(Boolean);
  let selectedSection = student?.section || "HIFZ";
  let selectedGender = student?.gender || "BOY";

  showModal(`
    <h3 style="margin:0;">${student ? "Edit Student" : "Add Student"}</h3>
    <div class="grid-2">
      <div class="field-group"><label>Admission No *</label><input class="input" id="stAdm" value="${escapeHtml(student?.admissionNo || "")}" placeholder="MK-2026-001" /></div>
      <div class="field-group"><label>Full Name *</label><input class="input" id="stName" value="${escapeHtml(student?.fullName || "")}" /></div>
    </div>
    <div class="grid-2">
      <div class="field-group"><label>Arabic Name</label><input class="input" id="stAr" value="${escapeHtml(student?.arabicName || "")}" /></div>
      <div class="field-group"><label>Tamil Name</label><input class="input" id="stTa" value="${escapeHtml(student?.tamilName || "")}" /></div>
    </div>
    <div class="field-group">
      <label>Class Level</label>
      <input class="input" id="stClass" value="${escapeHtml(student?.classLevel || presetClasses[0] || "Hifz A")}" />
      <div class="chip-wrap" id="classPresets">
        ${presetClasses.map((c) => `<button type="button" class="chip-btn" data-class="${escapeHtml(c)}">${escapeHtml(c)}</button>`).join("")}
      </div>
    </div>
    <div class="field-group">
      <label>Section & Gender</label>
      <div class="chip-wrap">
        ${["HIFZ", "KITAB", "NAZIRA", "ALIM"].map((sec) => `<button type="button" class="chip-btn ${selectedSection === sec ? "active" : ""}" data-sec="${sec}">${sec}</button>`).join("")}
        ${["BOY", "GIRL"].map((g) => `<button type="button" class="chip-btn ${selectedGender === g ? "active" : ""}" data-gen="${g}">${g}</button>`).join("")}
      </div>
    </div>
    <div class="field-group"><label>Parent Name</label><input class="input" id="stPName" value="${escapeHtml(student?.parentName || "")}" /></div>
    <div class="field-group"><label>Parent Gmail (auto-links parent)</label><input class="input" id="stPEmail" type="email" value="${escapeHtml(student?.parentEmail || "")}" placeholder="parent@gmail.com" /></div>
    <div class="grid-2">
      <div class="field-group"><label>Parent Phone</label><input class="input" id="stPPhone" type="tel" value="${escapeHtml(student?.parentPhone || "")}" /></div>
      <div class="field-group"><label>Ustad Name</label><input class="input" id="stUstad" value="${escapeHtml(student?.ustadName || "")}" /></div>
    </div>
    <div class="field-group"><label>Current Surah / Kitab</label><input class="input" id="stBook" value="${escapeHtml(student?.currentSurahOrBook || "")}" /></div>
    <div class="row" style="justify-content:flex-end;">
      <button class="btn btn-outline btn-sm" data-close-modal>${escapeHtml(s.cancelLabel)}</button>
      <button class="btn btn-primary btn-sm" id="stSave">${escapeHtml(s.saveLabel)}</button>
    </div>
  `, (root, close) => {
    root.querySelectorAll("[data-class]").forEach((btn) => btn.addEventListener("click", () => {
      root.querySelector("#stClass").value = btn.dataset.class;
    }));
    root.querySelectorAll("[data-sec]").forEach((btn) => btn.addEventListener("click", () => {
      selectedSection = btn.dataset.sec;
      root.querySelectorAll("[data-sec]").forEach((b) => b.classList.toggle("active", b.dataset.sec === selectedSection));
    }));
    root.querySelectorAll("[data-gen]").forEach((btn) => btn.addEventListener("click", () => {
      selectedGender = btn.dataset.gen;
      root.querySelectorAll("[data-gen]").forEach((b) => b.classList.toggle("active", b.dataset.gen === selectedGender));
    }));
    root.querySelector("#stSave").addEventListener("click", async () => {
      const admissionNo = root.querySelector("#stAdm").value.trim();
      const fullName = root.querySelector("#stName").value.trim();
      if (!admissionNo || !fullName) return showToast("Admission No and Name are required");
      try {
        await upsertStudent(user.uid, {
          ...(student || {}),
          admissionNo,
          fullName,
          arabicName: root.querySelector("#stAr").value,
          tamilName: root.querySelector("#stTa").value,
          classLevel: root.querySelector("#stClass").value,
          section: selectedSection,
          gender: selectedGender,
          parentName: root.querySelector("#stPName").value,
          parentEmail: root.querySelector("#stPEmail").value,
          parentPhone: root.querySelector("#stPPhone").value,
          ustadName: root.querySelector("#stUstad").value,
          currentSurahOrBook: root.querySelector("#stBook").value
        });
        close();
        showToast(student ? "Student updated" : "Student added");
      } catch (e) {
        showToast(e.message || "Save failed");
      }
    });
  });
}

export function openRecordModal({ type, user, student, madrasaInfo, s, showToast }) {
  const kind = type === "exams" ? "exam" : (type === "fees" ? "fee" : type);
  const today = todayKey();
  const defaultFeeAmt = madrasaInfo?.defaultMonthlyFee ?? 2500;
  const defaultCurrency = madrasaInfo?.defaultFeeCurrency || "LKR";

  const bodies = {
    progress: `
      <h3 style="margin:0;">Add Hifz / Kitab Progress — ${escapeHtml(student.fullName)}</h3>
      <div class="field-group"><label>Category</label>
        <select id="recCat"><option value="HIFZ">Hifz</option><option value="KITAB">Kitab</option><option value="NAZIRA">Nazira</option><option value="ACADEMIC">Academic</option></select>
      </div>
      <div class="field-group"><label>Subject / Surah *</label><input class="input" id="recSub" placeholder="Surah Yaseen / Hidayah" /></div>
      <div class="field-group"><label>Current Lesson / Ayah *</label><input class="input" id="recLes" placeholder="Ayah 1 - 25 / Page 14" /></div>
      <div class="field-group"><label>Quality</label>
        <select id="recQual"><option value="EXCELLENT">Excellent</option><option value="GOOD">Good</option><option value="NEEDS_PRACTICE">Needs Practice</option></select>
      </div>
      <div class="field-group"><label>Remarks</label><textarea id="recRem"></textarea></div>
      <div class="field-group"><label>Date</label><input class="input" id="recDate" value="${today}" /></div>
    `,
    exam: `
      <h3 style="margin:0;">Add Exam Result — ${escapeHtml(student.fullName)}</h3>
      <div class="field-group"><label>Exam Title *</label><input class="input" id="exTitle" placeholder="Term 1 Assessment" /></div>
      <div class="field-group"><label>Subject *</label><input class="input" id="exSub" placeholder="Fiqh / Hifz" /></div>
      <div class="grid-2">
        <div class="field-group"><label>Marks Obtained *</label><input class="input" id="exMarks" type="number" /></div>
        <div class="field-group"><label>Max Marks</label><input class="input" id="exMax" type="number" value="100" /></div>
      </div>
      <div class="grid-2">
        <div class="field-group"><label>Grade</label><input class="input" id="exGrade" value="A" /></div>
        <div class="field-group"><label>Exam Date</label><input class="input" id="exDate" value="${today}" /></div>
      </div>
      <div class="field-group"><label>Remarks</label><textarea id="exRem"></textarea></div>
    `,
    homework: `
      <h3 style="margin:0;">Assign Homework — ${escapeHtml(student.fullName)}</h3>
      <div class="field-group"><label>Title *</label><input class="input" id="hwTitle" placeholder="Revise Juz 29" /></div>
      <div class="field-group"><label>Subject *</label><input class="input" id="hwSub" placeholder="Hifz / Arabic" /></div>
      <div class="field-group"><label>Type</label>
        <select id="hwType"><option value="MEMORIZATION">Memorization</option><option value="WRITTEN">Written</option><option value="REVISION">Revision</option></select>
      </div>
      <div class="field-group"><label>Due Date</label><input class="input" id="hwDue" value="${today}" /></div>
      <div class="field-group"><label>Description</label><textarea id="hwDesc"></textarea></div>
    `,
    discipline: `
      <h3 style="margin:0;">Add Conduct Note — ${escapeHtml(student.fullName)}</h3>
      <div class="grid-2">
        <div class="field-group"><label>Category</label>
          <select id="diCat"><option value="CONDUCT">Conduct</option><option value="UNIFORM">Uniform</option><option value="RESPECT">Respect</option><option value="ACHIEVEMENT">Achievement</option><option value="ATTENTION">Attention</option></select>
        </div>
        <div class="field-group"><label>Severity</label>
          <select id="diSev"><option value="POSITIVE">Positive</option><option value="ADVISORY">Advisory</option><option value="NEEDS_ATTENTION">Needs Attention</option></select>
        </div>
      </div>
      <div class="field-group"><label>Title *</label><input class="input" id="diTitle" placeholder="Exemplary Adab in Class" /></div>
      <div class="field-group"><label>Notes</label><textarea id="diNotes"></textarea></div>
      <div class="field-group"><label>Date</label><input class="input" id="diDate" value="${today}" /></div>
    `,
    fee: `
      <h3 style="margin:0;">Add Fee Invoice — ${escapeHtml(student.fullName)}</h3>
      <div class="field-group"><label>Title *</label><input class="input" id="feTitle" value="Monthly Madrasa Fee" /></div>
      <div class="grid-2">
        <div class="field-group"><label>Month *</label><input class="input" id="feMonth" placeholder="November 2026" /></div>
        <div class="field-group"><label>Amount (${escapeHtml(defaultCurrency)}) *</label><input class="input" id="feAmt" type="number" value="${defaultFeeAmt}" /></div>
      </div>
      <div class="grid-2">
        <div class="field-group"><label>Status</label>
          <select id="feStatus"><option value="PENDING">Pending</option><option value="PAID">Paid</option><option value="OVERDUE">Overdue</option></select>
        </div>
        <div class="field-group"><label>Due Date</label><input class="input" id="feDue" value="${today}" /></div>
      </div>
    `
  };

  showModal(`
    ${bodies[kind] || `<p class="muted">Select a valid record tab first.</p>`}
    <div class="row" style="justify-content:flex-end;">
      <button class="btn btn-outline btn-sm" data-close-modal>${escapeHtml(s.cancelLabel)}</button>
      <button class="btn btn-primary btn-sm" id="recSave">${escapeHtml(s.saveLabel)}</button>
    </div>
  `, (root, close) => {
    root.querySelector("#recSave").addEventListener("click", async () => {
      try {
        if (kind === "progress") {
          const subjectOrSurah = root.querySelector("#recSub").value.trim();
          const currentLesson = root.querySelector("#recLes").value.trim();
          if (!subjectOrSurah || !currentLesson) return showToast("Fill Surah/Subject and Lesson");
          await addProgress(user.uid, student, {
            category: root.querySelector("#recCat").value,
            subjectOrSurah,
            currentLesson,
            qualityRating: root.querySelector("#recQual").value,
            remarks: root.querySelector("#recRem").value,
            recordedDate: root.querySelector("#recDate").value || today
          });
        } else if (kind === "exam") {
          const examTitle = root.querySelector("#exTitle").value.trim();
          const subject = root.querySelector("#exSub").value.trim();
          const marksRaw = root.querySelector("#exMarks").value.trim();
          const maxRaw = root.querySelector("#exMax").value.trim();
          if (!examTitle || !subject || marksRaw === "") return showToast("Fill Exam Title, Subject, and Marks");
          const marksNum = Number(marksRaw);
          const maxNum = maxRaw === "" ? 100 : Number(maxRaw);
          if (!Number.isFinite(marksNum) || marksNum < 0 || marksNum > 1000) return showToast("Marks must be between 0 and 1000");
          if (!Number.isFinite(maxNum) || maxNum < 1 || maxNum > 1000) return showToast("Max Marks must be between 1 and 1000");
          await addExam(user.uid, student, {
            examTitle,
            subject,
            marksObtained: Math.round(marksNum),
            maxMarks: Math.round(maxNum),
            grade: root.querySelector("#exGrade").value,
            teacherRemarks: root.querySelector("#exRem").value,
            examDate: root.querySelector("#exDate").value || today
          });
        } else if (kind === "homework") {
          const title = root.querySelector("#hwTitle").value.trim();
          const subject = root.querySelector("#hwSub").value.trim();
          if (!title || !subject) return showToast("Fill Title and Subject");
          await addHomework(user.uid, student, {
            title,
            subject,
            homeworkType: root.querySelector("#hwType").value,
            dueDate: root.querySelector("#hwDue").value || today,
            description: root.querySelector("#hwDesc").value
          });
        } else if (kind === "discipline") {
          const title = root.querySelector("#diTitle").value.trim();
          if (!title) return showToast("Fill Title");
          await addDiscipline(user.uid, student, {
            category: root.querySelector("#diCat").value,
            severity: root.querySelector("#diSev").value,
            title,
            notes: root.querySelector("#diNotes").value,
            recordedDate: root.querySelector("#diDate").value || today,
            recordedByName: user.displayName || "Madrasa Ustad"
          });
        } else if (kind === "fee") {
          const title = root.querySelector("#feTitle").value.trim();
          const monthLabel = root.querySelector("#feMonth").value.trim();
          const amtRaw = root.querySelector("#feAmt").value.trim();
          const amtNum = Number(amtRaw);
          if (!title || !monthLabel) return showToast("Fill Fee Title and Month");
          if (amtRaw === "" || !Number.isFinite(amtNum) || amtNum < 0 || amtNum > 1000000) return showToast("Enter a valid fee amount (0 - 1,000,000)");
          await addFee(user.uid, student, {
            title,
            monthLabel,
            amount: Math.round(amtNum),
            currency: defaultCurrency,
            status: root.querySelector("#feStatus").value,
            dueDate: root.querySelector("#feDue").value || today
          });
        }
        close();
        showToast("Record saved");
      } catch (e) {
        showToast(e.message || "Failed to save");
      }
    });
  });
}

export function openNoticeModal({ user, s, showToast }) {
  showModal(`
    <h3 style="margin:0;">Publish Madrasa Notice</h3>
    <div class="field-group"><label>Title (English) *</label><input class="input" id="ntTitle" /></div>
    <div class="field-group"><label>Title (Tamil)</label><input class="input" id="ntTitleTa" /></div>
    <div class="field-group"><label>Message (English) *</label><textarea id="ntBody"></textarea></div>
    <div class="field-group"><label>Message (Tamil)</label><textarea id="ntBodyTa"></textarea></div>
    <div class="grid-2">
      <div class="field-group"><label>Category</label>
        <select id="ntCat"><option value="GENERAL">General</option><option value="EVENT">Event</option><option value="MEETING">Meeting</option><option value="HOLIDAY">Holiday</option></select>
      </div>
      <div class="field-group"><label>Event Date</label><input class="input" id="ntDate" value="${todayKey()}" /></div>
    </div>
    <label class="row" style="font-size:0.86rem; font-weight:600; cursor:pointer;">
      <input type="checkbox" id="ntUrgent" /> Mark as Urgent Announcement
    </label>
    <div class="row" style="justify-content:flex-end;">
      <button class="btn btn-outline btn-sm" data-close-modal>${escapeHtml(s.cancelLabel)}</button>
      <button class="btn btn-primary btn-sm" id="ntSave">Publish</button>
    </div>
  `, (root, close) => {
    root.querySelector("#ntSave").addEventListener("click", async () => {
      const title = root.querySelector("#ntTitle").value.trim();
      const body = root.querySelector("#ntBody").value.trim();
      if (!title || !body) return showToast("Title and Body are required");
      try {
        await publishNotice(user.uid, {
          title,
          titleTamil: root.querySelector("#ntTitleTa").value,
          body,
          bodyTamil: root.querySelector("#ntBodyTa").value,
          category: root.querySelector("#ntCat").value,
          eventDate: root.querySelector("#ntDate").value,
          urgent: root.querySelector("#ntUrgent").checked
        });
        close();
        showToast("Notice published");
      } catch (e) {
        showToast(e.message || "Failed to publish");
      }
    });
  });
}

export function openOfficeModal({ madrasaInfo, s, showToast }) {
  const m = madrasaInfo || {};
  showModal(`
    <h3 style="margin:0;">Edit College Name & Office Info</h3>
    <div class="field-group"><label>College Name (English)</label><input class="input" id="ofEn" value="${escapeHtml(m.collegeName || "Manbaul Khairath Islamic College")}" /></div>
    <div class="field-group"><label>College Name (Tamil)</label><input class="input" id="ofTa" value="${escapeHtml(m.tamilName || "மன்பஉல் கைராத் இஸ்லாமியக் கல்லூரி")}" /></div>
    <div class="field-group"><label>College Name (Arabic)</label><input class="input arabic" id="ofAr" value="${escapeHtml(m.arabicName || "المدرسة المنبع الخيرات")}" /></div>
    <div class="field-group"><label>Principal Name</label><input class="input" id="ofPr" value="${escapeHtml(m.principalName || "Principal Office")}" /></div>
    <div class="grid-2">
      <div class="field-group"><label>Office Phone</label><input class="input" id="ofPh" value="${escapeHtml(m.phone || "")}" /></div>
      <div class="field-group"><label>Emergency Phone</label><input class="input" id="ofEm" value="${escapeHtml(m.emergencyPhone || "")}" /></div>
    </div>
    <div class="field-group"><label>Office Email</label><input class="input" id="ofMail" value="${escapeHtml(m.email || "")}" /></div>
    <div class="field-group"><label>Address</label><input class="input" id="ofAddr" value="${escapeHtml(m.address || "")}" /></div>
    <div class="field-group"><label>Office Hours</label><input class="input" id="ofHrs" value="${escapeHtml(m.officeHours || "")}" /></div>
    <div class="row" style="justify-content:flex-end;">
      <button class="btn btn-outline btn-sm" data-close-modal>${escapeHtml(s.cancelLabel)}</button>
      <button class="btn btn-primary btn-sm" id="ofSave">${escapeHtml(s.saveLabel)}</button>
    </div>
  `, (root, close) => {
    root.querySelector("#ofSave").addEventListener("click", async () => {
      try {
        await saveMadrasaInfo({
          ...m,
          collegeName: root.querySelector("#ofEn").value,
          tamilName: root.querySelector("#ofTa").value,
          arabicName: root.querySelector("#ofAr").value,
          principalName: root.querySelector("#ofPr").value,
          phone: root.querySelector("#ofPh").value,
          emergencyPhone: root.querySelector("#ofEm").value,
          email: root.querySelector("#ofMail").value,
          address: root.querySelector("#ofAddr").value,
          officeHours: root.querySelector("#ofHrs").value
        });
        close();
        showToast("Office info updated");
      } catch (e) {
        showToast(e.message || "Update failed");
      }
    });
  });
}

export function openBrandingModal({ madrasaInfo, s, showToast }) {
  const m = madrasaInfo || {};
  let bannerB64 = m.bannerImageBase64 || "";
  let bgB64 = m.backgroundImageBase64 || "";

  showModal(`
    <h3 style="margin:0;">Madrasa Photo, Transparency & Defaults</h3>
    <div class="field-group">
      <label>College Banner Photo (Gallery / File)</label>
      <img id="brBannerPrev" src="${bannerB64 ? toDataUrl(bannerB64) : "./assets/img_madrasa_banner.jpg"}" style="width:100%; height:110px; object-fit:cover; border-radius:12px;" alt="Banner preview" />
      <div class="row">
        <label class="btn btn-outline btn-sm" style="flex:1; cursor:pointer;">Choose Photo<input type="file" accept="image/*" id="brBannerFile" hidden /></label>
        <button type="button" class="btn btn-outline btn-sm" id="brBannerReset">Reset Default</button>
      </div>
    </div>
    <hr class="divider" />
    <div class="field-group">
      <label>Premium Translucent Background Photo</label>
      <div id="brBgPreviewBox">${bgB64 ? `<img src="${toDataUrl(bgB64)}" style="width:100%; height:90px; object-fit:cover; border-radius:12px;" alt="Bg preview" />` : `<p class="muted" style="margin:4px 0;">Using subtle Islamic geometric gradient</p>`}</div>
      <div class="row">
        <label class="btn btn-outline btn-sm" style="flex:1; cursor:pointer;">Upload Wallpaper<input type="file" accept="image/*" id="brBgFile" hidden /></label>
        <button type="button" class="btn btn-outline btn-sm" id="brBgClear">Clear</button>
      </div>
    </div>
    <div class="field-group">
      <label>Background Photo Intensity: <span id="bgOpVal">${m.backgroundOpacity ?? 20}%</span></label>
      <input type="range" id="brBgOp" min="0" max="55" value="${m.backgroundOpacity ?? 20}" />
    </div>
    <div class="field-group">
      <label>Card Glass Opacity: <span id="cardOpVal">${m.cardOpacity ?? 90}%</span></label>
      <input type="range" id="brCardOp" min="75" max="100" value="${m.cardOpacity ?? 90}" />
    </div>
    <hr class="divider" />
    <div class="field-group"><label>Welcome Banner Title (Home Screen)</label><input class="input" id="brWTitle" value="${escapeHtml(m.welcomeBannerTitle || "")}" placeholder="Ramadan Timetable Updated" /></div>
    <div class="field-group"><label>Welcome Banner Message</label><textarea id="brWMsg">${escapeHtml(m.welcomeBannerMessage || "")}</textarea></div>
    <div class="grid-2">
      <div class="field-group"><label>Fee Currency</label><input class="input" id="brCurr" value="${escapeHtml(m.defaultFeeCurrency || "LKR")}" /></div>
      <div class="field-group"><label>Default Monthly Fee</label><input class="input" id="brFee" type="number" value="${m.defaultMonthlyFee ?? 2500}" /></div>
    </div>
    <div class="field-group"><label>Custom Classes (comma separated)</label><input class="input" id="brClasses" value="${escapeHtml(m.customClassesCsv || "Hifz A, Hifz B, Kitab Year 1, Kitab Year 2, Nazira")}" /></div>
    <div class="row" style="justify-content:flex-end;">
      <button class="btn btn-outline btn-sm" data-close-modal>${escapeHtml(s.cancelLabel)}</button>
      <button class="btn btn-primary btn-sm" id="brSave">${escapeHtml(s.saveLabel)}</button>
    </div>
  `, (root, close) => {
    root.querySelector("#brBannerFile").addEventListener("change", async (e) => {
      const f = e.target.files?.[0];
      if (!f) return;
      try {
        bannerB64 = await compressImageFileToRawBase64(f, 960);
        root.querySelector("#brBannerPrev").src = toDataUrl(bannerB64);
      } catch (err) {
        showToast(err.message);
      }
    });
    root.querySelector("#brBannerReset").addEventListener("click", () => {
      bannerB64 = "";
      root.querySelector("#brBannerPrev").src = "./assets/img_madrasa_banner.jpg";
    });
    root.querySelector("#brBgFile").addEventListener("change", async (e) => {
      const f = e.target.files?.[0];
      if (!f) return;
      try {
        bgB64 = await compressImageFileToRawBase64(f, 1080);
        root.querySelector("#brBgPreviewBox").innerHTML = `<img src="${toDataUrl(bgB64)}" style="width:100%; height:90px; object-fit:cover; border-radius:12px;" alt="Bg preview" />`;
      } catch (err) {
        showToast(err.message);
      }
    });
    root.querySelector("#brBgClear").addEventListener("click", () => {
      bgB64 = "";
      root.querySelector("#brBgPreviewBox").innerHTML = `<p class="muted" style="margin:4px 0;">Cleared</p>`;
    });
    root.querySelector("#brBgOp").addEventListener("input", (e) => {
      root.querySelector("#bgOpVal").textContent = `${e.target.value}%`;
    });
    root.querySelector("#brCardOp").addEventListener("input", (e) => {
      root.querySelector("#cardOpVal").textContent = `${e.target.value}%`;
    });
    root.querySelector("#brSave").addEventListener("click", async () => {
      try {
        await saveMadrasaInfo({
          ...m,
          bannerImageBase64: bannerB64,
          backgroundImageBase64: bgB64,
          backgroundOpacity: root.querySelector("#brBgOp").value,
          cardOpacity: root.querySelector("#brCardOp").value,
          welcomeBannerTitle: root.querySelector("#brWTitle").value,
          welcomeBannerMessage: root.querySelector("#brWMsg").value,
          defaultFeeCurrency: root.querySelector("#brCurr").value,
          defaultMonthlyFee: root.querySelector("#brFee").value,
          customClassesCsv: root.querySelector("#brClasses").value
        });
        close();
        showToast("Branding & glass theme updated for everyone!");
      } catch (e) {
        showToast(e.message || "Failed to update");
      }
    });
  });
}

export function openTeamModal({ user, admins, staffList, s, showToast }) {
  let curAdmins = [...admins];
  let curStaff = [...staffList];

  const renderRows = (root) => {
    const adminHtml = [
      ...BOOTSTRAPPED_ADMIN_EMAILS.map((em) => `<div class="row-between" style="padding:6px 0;"><span style="font-size:0.84rem;">${escapeHtml(em)}</span><span class="pill pill-gold">Primary</span></div>`),
      ...curAdmins.map((a) => `<div class="row-between" style="padding:6px 0;"><span style="font-size:0.84rem;">${escapeHtml(a.name || a.email)} (${escapeHtml(a.email)})</span><button class="btn btn-outline btn-sm" data-del-admin="${escapeHtml(a.email)}">Remove</button></div>`)
    ].join("");
    const staffHtml = curStaff.length
      ? curStaff.map((st) => `<div class="row-between" style="padding:6px 0;"><span style="font-size:0.84rem;">${escapeHtml(st.name || st.email)} — ${escapeHtml(st.designation || "Teacher")} (${escapeHtml(st.email)})</span><button class="btn btn-outline btn-sm" data-del-staff="${escapeHtml(st.email)}">Remove</button></div>`).join("")
      : `<p class="muted">No extra teachers added yet.</p>`;

    root.querySelector("#tmAdmins").innerHTML = adminHtml;
    root.querySelector("#tmStaff").innerHTML = staffHtml;
    root.querySelectorAll("[data-del-admin]").forEach((b) => b.addEventListener("click", async () => {
      const target = b.dataset.delAdmin;
      try {
        await removeAdminByEmail(target);
        curAdmins = curAdmins.filter((a) => a.email !== target);
        renderRows(root);
        showToast("Admin removed");
      } catch (e) { showToast(e.message || "Remove failed"); }
    }));
    root.querySelectorAll("[data-del-staff]").forEach((b) => b.addEventListener("click", async () => {
      const target = b.dataset.delStaff;
      try {
        await removeStaffByEmail(target);
        curStaff = curStaff.filter((st) => st.email !== target);
        renderRows(root);
        showToast("Teacher removed");
      } catch (e) { showToast(e.message || "Remove failed"); }
    }));
  };

  showModal(`
    <h3 style="margin:0;">Co-Admins & Teachers (Gmail Access)</h3>
    <div class="field-group"><label>Gmail Address *</label><input class="input" id="tmEmail" type="email" placeholder="ustad@gmail.com" /></div>
    <div class="grid-2">
      <div class="field-group"><label>Full Name *</label><input class="input" id="tmName" placeholder="Ustad Name" /></div>
      <div class="field-group"><label>Role / Designation</label><input class="input" id="tmRole" value="Hifz Ustad" /></div>
    </div>
    <div class="row">
      <button class="btn btn-primary btn-sm" style="flex:1;" id="tmAddStaff">+ Add Teacher</button>
      <button class="btn btn-outline btn-sm" style="flex:1;" id="tmAddAdmin">+ Add Co-Admin</button>
    </div>
    <hr class="divider" />
    <strong style="font-size:0.86rem;">Admins</strong>
    <div id="tmAdmins"></div>
    <strong style="font-size:0.86rem;">Teachers</strong>
    <div id="tmStaff"></div>
    <div class="row" style="justify-content:flex-end;">
      <button class="btn btn-outline btn-sm" data-close-modal>${escapeHtml(s.cancelLabel)}</button>
    </div>
  `, (root, close) => {
    renderRows(root);
    root.querySelector("#tmAddStaff").addEventListener("click", async () => {
      try {
        await addStaffByEmail(user.email, root.querySelector("#tmEmail").value, root.querySelector("#tmName").value || "Teacher", root.querySelector("#tmRole").value || "Ustad");
        close();
        showToast("Teacher granted access");
      } catch (e) { showToast(e.message); }
    });
    root.querySelector("#tmAddAdmin").addEventListener("click", async () => {
      try {
        await addAdminByEmail(user.email, root.querySelector("#tmEmail").value, root.querySelector("#tmName").value || "Co-Admin");
        close();
        showToast("Co-Admin granted access");
      } catch (e) { showToast(e.message); }
    });
  });
}

export function openWebConfigModal({ showToast }) {
  const cur = getFirebaseConfig();
  showModal(`
    <h3 style="margin:0;">Firebase Web App Config</h3>
    <p class="muted" style="margin:0;">Only change this if Google Sign-In shows an API key or Web App ID error. Saved only on this browser.</p>
    <div class="field-group"><label>Web API Key</label><input class="input" id="wcKey" value="${escapeHtml(cur.apiKey)}" /></div>
    <div class="field-group"><label>Web App ID</label><input class="input" id="wcAppId" value="${escapeHtml(cur.appId)}" /></div>
    <div class="field-group"><label>Auth Domain</label><input class="input" id="wcAuth" value="${escapeHtml(cur.authDomain)}" /></div>
    <div class="row" style="justify-content:flex-end;">
      <button class="btn btn-outline btn-sm" id="wcReset">Reset</button>
      <button class="btn btn-primary btn-sm" id="wcSave">Save & Reload</button>
    </div>
  `, (root) => {
    root.querySelector("#wcReset").addEventListener("click", () => {
      localStorage.removeItem("mkic_web_firebase_config");
      location.reload();
    });
    root.querySelector("#wcSave").addEventListener("click", () => {
      const next = {
        apiKey: root.querySelector("#wcKey").value.trim(),
        appId: root.querySelector("#wcAppId").value.trim(),
        authDomain: root.querySelector("#wcAuth").value.trim()
      };
      if (!next.apiKey || !next.appId) return showToast("Fill API Key and App ID");
      localStorage.setItem("mkic_web_firebase_config", JSON.stringify(next));
      location.reload();
    });
  });
}
