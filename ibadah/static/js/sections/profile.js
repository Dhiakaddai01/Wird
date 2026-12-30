import { esc, number, icon } from "../common.js";
import { localDateKey, summarizeDuaReadings } from "./dua-tracking.js";
import { summarizeDailyPlan } from "./daily-plan-state.js";

export function render({ state, privateStats = {} }) {
  const profile = state["profile/user_stats"] || {};
  const total = (state["dhikr/counters"] || []).reduce((sum, item) => sum + (Number(item.total) || 0), 0);
  const days = new Set([...(state["dhikr/counters"] || []).flatMap(item => item.activityDates || []), ...(state["challenges/active"] || []).flatMap(item => item.dates || [])]).size;
  const privateMinutes = Math.floor((Number(privateStats.elapsedSeconds) || 0) / 60);
  const todayKey = localDateKey();
  const duaStats = summarizeDuaReadings(state["dua/items"] || [], state["dua/readings"] || [], todayKey);
  const dailyPlanStats = summarizeDailyPlan(state["daily-plan/plan"] || {}, todayKey);
  const privateDuration = privateMinutes >= 60 ? `${number(Math.floor(privateMinutes / 60))} س ${number(privateMinutes % 60)} د` : `${number(privateMinutes)} د`;
  const nightSessions = state["private-worship/night-sessions"] || [];
  const nightMinutes = Math.floor(nightSessions.reduce((sum, session) => sum + (session.activities || session.segments || []).reduce((activitySum, activity) => activitySum + (Number(activity.elapsedSeconds) || 0), 0), 0) / 60);
  const nightDuration = nightMinutes >= 60 ? `${number(Math.floor(nightMinutes / 60))} س ${number(nightMinutes % 60)} د` : `${number(nightMinutes)} د`;
  const completedNightSegments = nightSessions.reduce((sum, session) => sum + (session.activities || []).filter(activity => activity.type === "qiyam" ? activity.witrDone : activity.type === "quran" ? Number(activity.currentPage) - Number(activity.startPage) >= Number(activity.targetPages || 2) : Number(activity.count) >= Number(activity.targetCount)).length + (session.segments || []).filter(segment => segment.completedAt).length, 0);
  const initials = (profile.name || "").trim().slice(0, 1);
  const photo = /^data:image\/(jpeg|webp);base64,/.test(profile.photo || "") ? profile.photo : "";
  const details = [
    ["focus", "التركيز", "target"], ["zone", "المنطقة", "map"],
    ["quranPlan", "الورد القرآني", "book-open-check"], ["favoriteSurah", "السورة الأقرب", "bookmark"],
    ["preferredDhikr", "الذكر المفضل", "heart"], ["commitment", "التزام اليوم", "flag"],
    ["silence", "وقت السكينة", "moon-star"], ["review", "خطة المراجعة", "rotate-ccw"],
    ["calm", "مستوى الهدوء", "wind"], ["intention", "نية أعتز بها", "sparkles"],
    ["about", "نبذة عني", "file-user"],
    ["occupation", "العمل أو الدراسة", "briefcase-business"], ["education", "مجال التعلم", "graduation-cap"],
    ["familyRole", "دوري الأسري", "house-heart"], ["healthFocus", "عناية أركز عليها", "heart-pulse"],
    ["learningFocus", "ما أتعلمه الآن", "book-open"], ["lifeGoal", "هدف حياتي الحالي", "mountain"],
    ["strengths", "نقاط قوة أطورها", "sparkles"], ["values", "قيم أتمسك بها", "scale"],
    ["personalProject", "مشروع شخصي", "blocks"], ["dailyRoutine", "عادة أريد تثبيتها", "repeat-2"],
    ["gratitude", "شيء أمتن له", "hand-heart"], ["favoriteSection", "القسم الأقرب لي", "panels-top-left"],
    ["appGoal", "هدفي من وِرد", "target"],
  ].filter(([key]) => String(profile[key] || "").trim());

  return `<article class="identity-card glass-panel">
    <div class="identity-cover"><img src="/static/section-images/profile-courtyard.jpg" alt="فناء مسجد السليمانية في إسطنبول"></div>
    <div class="identity-topline"><span>بطاقتي</span>${icon("sparkles", 17)}</div>
    <div class="identity-master">
      <div class="avatar-control">
        <div class="identity-monogram ${photo ? "has-photo" : ""}">${photo ? `<img src="${esc(photo)}" alt="الصورة الشخصية">` : esc(initials || "·")}</div>
        <button class="avatar-action" type="button" data-action="profile-photo" aria-label="إضافة أو تغيير الصورة الشخصية" title="إضافة أو تغيير الصورة">${icon("camera", 15)}</button>
        ${photo ? `<button class="avatar-remove" type="button" data-action="remove-profile-photo" aria-label="إزالة الصورة الشخصية" title="إزالة الصورة">${icon("x", 13)}</button>` : ""}
        <input class="visually-hidden" id="profilePhotoInput" type="file" accept="image/jpeg,image/png,image/webp" aria-label="اختر صورة شخصية">
      </div>
      <div class="identity-meta">
        <h2>${esc(profile.name || "")}</h2>
        <p>${esc(profile.title || "")}</p>
      </div>
    </div>
    ${profile.city || profile.country ? `<p class="identity-location">${profile.city ? `${icon("map-pin", 14)} ${esc(profile.city)}` : ""}${profile.country ? `${profile.city ? " · " : ""}${icon("globe-2", 14)} ${esc(profile.country)}` : ""}</p>` : ""}
    <div class="identity-divider"><span></span><i>۞</i><span></span></div>
    ${profile.motto ? `<blockquote class="identity-motto"><span>${icon("sparkles", 15)}</span>${esc(profile.motto)}</blockquote>` : ""}
    <small class="identity-caption">بطاقة شخصية تحفظ على هذا الجهاز فقط.</small>
    <a class="photo-credit" href="https://commons.wikimedia.org/wiki/File:Courtyard_of_the_S%C3%BCleymaniye_Mosque_in_Istanbul,_Turkey_004.jpg" target="_blank" rel="noopener noreferrer">صورة الغلاف: Moonik · CC BY-SA 3.0</a>
  </article>
  <div class="profile-stats">
    <div class="profile-stat glass-panel"><strong>${number(total)}</strong><span>ذكر محفوظ</span></div>
    <div class="profile-stat glass-panel"><strong>${number(days)}</strong><span>يوم نشاط</span></div>
    <div class="profile-stat glass-panel"><strong>${number(privateStats.days || 0)}</strong><span>أيام العبادات</span></div>
    <div class="profile-stat glass-panel"><strong>${number(privateStats.activities || 0)}</strong><span>أعمال مسجلة</span></div>
    <div class="profile-stat glass-panel"><strong>${number(privateStats.repetitions || 0)}</strong><span>تكرارات</span></div>
    <div class="profile-stat glass-panel"><strong>${number(duaStats.readsToday)}</strong><span>قراءة دعاء اليوم</span></div>
    <div class="profile-stat glass-panel"><strong>${number(dailyPlanStats.done)} / ${number(dailyPlanStats.total)}</strong><span>مهام اليوم</span></div>
    <div class="profile-stat glass-panel"><strong>${number(nightSessions.filter(session => session.status !== "active").length)}</strong><span>جلسات ليلية مسجلة</span></div>
    <div class="profile-stat glass-panel"><strong>${number(completedNightSegments)}</strong><span>عبادات ليلية مكتملة</span></div>
    <div class="profile-stat glass-panel"><strong>${nightDuration}</strong><span>وقت عبادة ليلي</span></div>
    <div class="profile-stat glass-panel"><strong>${privateDuration}</strong><span>وقت مسجل</span></div>
  </div>
  ${details.length ? `<details class="profile-more fold-section"><summary><span><strong>تفاصيل بطاقتي</strong><small>${number(details.length)} معلومة محفوظة</small></span>${icon("chevron-down", 16)}</summary><div class="profile-meta-grid">${details.map(([key, label, glyph]) => `<div class="glass-panel"><span class="profile-field-heading">${icon(glyph, 15)}<small>${label}</small></span><strong>${esc(profile[key])}</strong></div>`).join("")}</div></details>` : ""}
  <button class="primary-button profile-edit" data-action="edit-profile">${icon("square-pen")} تعديل بطاقة التعريف</button>
  <button class="profile-settings-link" type="button" data-route="settings">${icon("settings-2", 17)} إعدادات التطبيق ${icon("arrow-left", 15)}</button>`;
}
