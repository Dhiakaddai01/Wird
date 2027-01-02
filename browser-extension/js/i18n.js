// Exact port of WirdLanguage.kt — strictly ar (RTL) and en (LTR)

export const SOURCE_REPO = "https://github.com/DhiaDevX/Wird";

export const FEATURE_FLAGS = {
  ACHIEVEMENTS_ENABLED: false,
  DAILY_PLAN_ENABLED: false
};

export const ROUTES = [
  { id: "home", labelAr: "مساحة اليوم", labelEn: "Today", dockAr: "اليوم", dockEn: "Today", glyph: "house", enabled: true },
  { id: "dhikr", labelAr: "المسبحة", labelEn: "Tasbih", dockAr: "المسبحة", dockEn: "Tasbih", glyph: "circle-dot", enabled: true },
  { id: "dua", labelAr: "الأدعية", labelEn: "Duas", dockAr: "الأدعية", dockEn: "Duas", glyph: "heart-handshake", enabled: true },
  { id: "challenges", labelAr: "التحديات", labelEn: "Challenges", dockAr: "التحديات", dockEn: "Challenges", glyph: "flag-triangle-right", enabled: true },
  { id: "achievements", labelAr: "الإنجازات", labelEn: "Achievements", dockAr: "الإنجازات", dockEn: "Achievements", glyph: "award", enabled: FEATURE_FLAGS.ACHIEVEMENTS_ENABLED },
  { id: "quran-favorites", labelAr: "الآيات المفضلة", labelEn: "Saved Verses", dockAr: "الآيات المفضلة", dockEn: "Saved Verses", glyph: "heart", enabled: true },
  { id: "daily-plan", labelAr: "يومي", labelEn: "Daily Plan", dockAr: "يومي", dockEn: "Daily Plan", glyph: "list-check", enabled: FEATURE_FLAGS.DAILY_PLAN_ENABLED },
  { id: "ideas", labelAr: "مسودة الأفكار", labelEn: "Ideas", dockAr: "مسودة الأفكار", dockEn: "Ideas", glyph: "notebook-pen", enabled: true },
  { id: "shares", labelAr: "مشاركاتي", labelEn: "Shares", dockAr: "مشاركاتي", dockEn: "Shares", glyph: "share-2", enabled: true },
  { id: "hadiths", labelAr: "الأحاديث النبوية", labelEn: "Hadiths", dockAr: "الأحاديث النبوية", dockEn: "Hadiths", glyph: "book-open-check", enabled: true },
  { id: "profile", labelAr: "بطاقة المسلم", labelEn: "Profile", dockAr: "البطاقة", dockEn: "Card", glyph: "id-card", enabled: true },
  { id: "settings", labelAr: "الإعدادات", labelEn: "Settings", dockAr: "الإعدادات", dockEn: "Settings", glyph: "settings-2", enabled: true }
];

export const ENABLED_ROUTES = ROUTES.filter((r) => r.enabled);
export const PRIMARY_ROUTES = ["home", "dhikr", "dua", "profile"];

export function getRoute(id) {
  return ENABLED_ROUTES.find((r) => r.id === id) || ENABLED_ROUTES[0];
}

export function getRouteOrNull(id) {
  return ENABLED_ROUTES.find((r) => r.id === id) || null;
}

export function routeLabel(routeId, lang) {
  const r = getRoute(routeId);
  return lang === "en" ? r.labelEn : r.labelAr;
}

export function routeDockLabel(routeId, lang) {
  const r = getRoute(routeId);
  return lang === "en" ? r.dockEn : r.dockAr;
}

export function trLang(lang, ar, en) {
  return lang === "en" ? en : ar;
}
