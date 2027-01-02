// Exact port of ArabicFormatting.kt and IslamicAtmosphere.kt period labels

const HIJRI_MONTHS_AR = [
  "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
  "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
  "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
];

const HIJRI_MONTHS_EN = [
  "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
  "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
  "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
];

export function formatNumber(val, lang = "ar") {
  const n = Math.trunc(Number(val) || 0);
  try {
    return new Intl.NumberFormat(lang === "en" ? "en-US" : "ar-EG", { useGrouping: true }).format(n);
  } catch (_) {
    return String(n);
  }
}

export function todayKey(date = new Date()) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, "0");
  const d = String(date.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

export function parseDateKey(key) {
  const [y, m, d] = String(key).split("-").map(Number);
  if (!y || !m || !d) return new Date();
  return new Date(y, m - 1, d);
}

export function addDays(date, days) {
  const next = new Date(date.getFullYear(), date.getMonth(), date.getDate());
  next.setDate(next.getDate() + days);
  return next;
}

export function isoDayOfWeek(date) {
  // JS: 0=Sun..6=Sat -> ISO: 1=Mon..7=Sun
  const d = date.getDay();
  return d === 0 ? 7 : d;
}

export function todayHeaderLabel(lang = "ar") {
  const now = new Date();
  try {
    const loc = lang === "en" ? "en-US" : "ar-EG";
    return new Intl.DateTimeFormat(loc, { weekday: "long", day: "numeric", month: "long" }).format(now);
  } catch (_) {
    return todayKey(now);
  }
}

export function hijriTodayLabel(lang = "ar") {
  const now = new Date();
  try {
    const parts = new Intl.DateTimeFormat("en-u-ca-islamic-umalqura", {
      day: "numeric",
      month: "numeric",
      year: "numeric"
    }).formatToParts(now);
    const day = Number(parts.find((p) => p.type === "day")?.value || 1);
    const month = Number(parts.find((p) => p.type === "month")?.value || 1);
    const months = lang === "en" ? HIJRI_MONTHS_EN : HIJRI_MONTHS_AR;
    const monthName = months[Math.min(11, Math.max(0, month - 1))];
    return `${formatNumber(day, lang)} ${monthName}`;
  } catch (_) {
    return todayHeaderLabel(lang);
  }
}

export function currentAtmospherePeriod(lang = "ar", hour = new Date().getHours()) {
  const isEn = lang === "en";
  if (hour >= 4 && hour <= 6) {
    return { key: "dawn", label: isEn ? "Dawn Light" : "نور الفجر" };
  }
  if (hour >= 7 && hour <= 14) {
    return { key: "morning", label: isEn ? "Morning Calm" : "سكينة الضحى" };
  }
  if (hour >= 15 && hour <= 18) {
    return { key: "evening", label: isEn ? "Evening Peace" : "هدوء الأصيل" };
  }
  return { key: "night", label: isEn ? "Night Stillness" : "سكون الليل" };
}

export function formatIsoTime(iso, lang = "ar") {
  if (!iso) return lang === "en" ? "Still open" : "ما زالت مفتوحة";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "--:--";
  const hh = String(d.getHours()).padStart(2, "0");
  const mm = String(d.getMinutes()).padStart(2, "0");
  return `${hh}:${mm}`;
}

export function formatIsoDateShort(iso, lang = "ar") {
  if (!iso) return "";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return String(iso).slice(0, 10);
  try {
    return new Intl.DateTimeFormat(lang === "en" ? "en-US" : "ar-EG", {
      day: "numeric",
      month: "short",
      year: "numeric"
    }).format(d);
  } catch (_) {
    return String(iso).slice(0, 10);
  }
}

export function formatIsoDateTime(iso, lang = "ar") {
  if (!iso) return "";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return String(iso);
  try {
    const datePart = new Intl.DateTimeFormat(lang === "en" ? "en-US" : "ar-EG", {
      day: "numeric",
      month: "short"
    }).format(d);
    const sep = lang === "en" ? ", " : "، ";
    return `${datePart}${sep}${formatIsoTime(iso, lang)}`;
  } catch (_) {
    return String(iso);
  }
}

export function stripArabicDiacritics(input) {
  return String(input || "")
    .replace(/[\u064B-\u065F\u0670\u06D6-\u06ED]/g, "")
    .replace(/أ/g, "ا")
    .replace(/إ/g, "ا")
    .replace(/آ/g, "ا")
    .replace(/ى/g, "ي")
    .replace(/ة/g, "ه")
    .replace(/\s+/g, " ")
    .trim()
    .toLowerCase();
}

export function escapeHtml(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

export function safeHttpUrl(raw) {
  const s = String(raw || "").trim();
  if (!/^https?:\/\//i.test(s)) return "";
  try {
    const u = new URL(s);
    if (u.protocol === "http:" || u.protocol === "https:") return u.href;
  } catch (_) {}
  return "";
}
