// Exact SVG ports of app/src/main/java/com/wird/ibadah/ui/components/IslamicIcons.kt

const svg = (inner, size = 22, extraClass = "") =>
  `<svg class="wird-icon ${extraClass}" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${inner}</svg>`;

const svgRaw = (inner, size = 22, extraClass = "") =>
  `<svg class="wird-icon ${extraClass}" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" aria-hidden="true">${inner}</svg>`;

function starPolygon(cx, cy, points, outerR, innerR) {
  const coords = [];
  const total = points * 2;
  for (let i = 0; i < total; i++) {
    const a = (i * 2 * Math.PI) / total - Math.PI / 2;
    const r = i % 2 === 0 ? outerR : innerR;
    coords.push(`${(cx + r * Math.cos(a)).toFixed(2)},${(cy + r * Math.sin(a)).toFixed(2)}`);
  }
  return coords.join(" ");
}

function tasbihBeadsMarkup(filled = false) {
  const cx = 12, cy = 9.6, r = 6.2, count = 10;
  let beads = `<circle cx="${cx}" cy="${cy}" r="${r}" stroke="currentColor" stroke-width="${filled ? 1.6 : 1.25}" fill="none"/>`;
  const br = filled ? 1.85 : 1.45;
  for (let i = 0; i < count; i++) {
    if (i === 5) continue;
    const angle = -Math.PI / 2 + i * ((2 * Math.PI) / count);
    const bx = (cx + r * Math.cos(angle)).toFixed(2);
    const by = (cy + r * Math.sin(angle)).toFixed(2);
    beads += `<circle cx="${bx}" cy="${by}" r="${br}" fill="currentColor" stroke="none"/>`;
  }
  if (filled) {
    beads += `<path d="M12 14C13.3 14 14.2 14.9 14.2 16C14.2 17 13.6 17.7 13.1 18L15 21.6H9L10.9 18C10.4 17.7 9.8 17 9.8 16C9.8 14.9 10.7 14 12 14Z" fill="currentColor" stroke="none"/>`;
  } else {
    beads += `<path d="M12 15.6V18.2M12 18.2L9.8 21.4M12 18.2V21.8M12 18.2L14.2 21.4" stroke="currentColor" stroke-width="1.65" stroke-linecap="round"/>`;
    beads += `<circle cx="12" cy="15.9" r="1.85" fill="currentColor" stroke="none"/>`;
  }
  return beads;
}

const ICONS = {
  mosque: (s) => svg(`<path d="M12 2.5V4.6M5.6 11.4C5.6 7.6 9 6.2 12 4.6C15 6.2 18.4 7.6 18.4 11.4H19.6V20.5H4.4V11.4Z M9.4 20.5V16.4C9.4 14.6 10.8 13.8 12 13C13.2 13.8 14.6 14.6 14.6 16.4V20.5M3 20.5H21"/>`, s),
  mosqueFilled: (s) => svgRaw(`<path d="M12 2.5V4.6" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/><path fill-rule="evenodd" d="M12 4.3C15.2 6 18.7 7.5 18.7 11.2H19.8C20.4 11.2 20.8 11.6 20.8 12.2V20.2C20.8 20.9 20.3 21.4 19.6 21.4H4.4C3.7 21.4 3.2 20.9 3.2 20.2V12.2C3.2 11.6 3.6 11.2 4.2 11.2H5.3C5.3 7.5 8.8 6 12 4.3ZM9.4 21.4V16.5C9.4 14.5 10.8 13.7 12 12.9C13.2 13.7 14.6 14.5 14.6 16.5V21.4Z" fill="currentColor"/>`, s),

  tasbih: (s) => svgRaw(tasbihBeadsMarkup(false), s),
  tasbihFilled: (s) => svgRaw(tasbihBeadsMarkup(true), s),

  dua: (s) => svg(`<path d="M11.3 19.8V12.6C11.3 11.4 10.2 10.8 9.4 11.5L7.1 13.6L5.6 9.2C5.2 8.2 4 8.6 3.8 9.6L3.4 14.8C3.2 17.6 5.2 19.8 7.9 19.8Z M12.7 19.8V12.6C12.7 11.4 13.8 10.8 14.6 11.5L16.9 13.6L18.4 9.2C18.8 8.2 20 8.6 20.2 9.6L20.6 14.8C20.8 17.6 18.8 19.8 16.1 19.8Z M12 3.4V7.4M10 5.4H14"/>`, s),
  duaFilled: (s) => svgRaw(`<path d="M11.3 20.3H7.8C4.7 20.3 2.5 17.8 2.8 14.6L3.3 9.4C3.5 7.9 5.5 7.6 6.2 9L7.6 12.1L9 10.9C10.2 10 11.5 10.9 11.5 12.4V20.3ZM12.7 20.3H16.2C19.3 20.3 21.5 17.8 21.2 14.6L20.7 9.4C20.5 7.9 18.5 7.6 17.8 9L16.4 12.1L15 10.9C13.8 10 12.5 10.9 12.5 12.4V20.3Z" fill="currentColor"/><path d="M12 2.5Q12.6 4.9 14.8 5.5Q12.6 6.1 12 8.5Q11.4 6.1 9.2 5.5Q11.4 4.9 12 2.5Z" fill="currentColor"/>`, s),

  profile: (s) => svg(`<path d="M4.5 20.8V11.4C4.5 6.9 8.4 4.5 12 2.8C15.6 4.5 19.5 6.9 19.5 11.4V20.8Z"/><circle cx="12" cy="10.8" r="2.5"/><path d="M7.4 20.6C7.6 17.2 9.5 15.6 12 15.6C14.5 15.6 16.4 17.2 16.6 20.6"/>`, s),
  profileFilled: (s) => svgRaw(`<path fill-rule="evenodd" d="M12 2.6C15.9 4.4 20 6.9 20 11.5V20.2C20 20.9 19.4 21.4 18.7 21.4H5.3C4.6 21.4 4 20.9 4 20.2V11.5C4 6.9 8.1 4.4 12 2.6ZM14.8 10.7A2.8 2.8 0 1 0 9.2 10.7A2.8 2.8 0 1 0 14.8 10.7ZM7.1 20.4C7.4 16.8 9.4 15.2 12 15.2C14.6 15.2 16.6 16.8 16.9 20.4Z" fill="currentColor"/>`, s),

  sections: (s) => svg(`<rect x="4.2" y="4.2" width="6.3" height="6.3" rx="1.6" stroke-width="1.9"/><path d="M16.6 3.8L20.2 7.4L16.6 11L13 7.4Z" stroke-width="1.9"/><rect x="4.2" y="13.5" width="6.3" height="6.3" rx="1.6" stroke-width="1.9"/><rect x="13.5" y="13.5" width="6.3" height="6.3" rx="1.6" stroke-width="1.9"/>`, s),

  settings: (s) => svg(`<polygon points="${starPolygon(12, 12, 8, 9.2, 6.9)}" stroke-width="1.75"/><circle cx="12" cy="12" r="3.1" stroke-width="1.75"/>`, s),
  settingsFilled: (s) => svgRaw(`<path fill-rule="evenodd" d="M${starPolygon(12, 12, 8, 9.5, 7.0).replace(/ /g, "L")}ZM15.4 12A3.4 3.4 0 1 0 8.6 12A3.4 3.4 0 1 0 15.4 12Z" fill="currentColor"/>`, s),

  mushaf: (s) => svg(`<path d="M12 12.2C10 10.6 6.2 9.6 3.2 9.8V5.2C6.2 5 10 6 12 7.8C14 6 17.8 5 20.8 5.2V9.8C17.8 9.6 14 10.6 12 12.2ZM12 7.8V12.2M5.6 12.2L16.6 20.4M18.4 12.2L7.4 20.4"/>`, s),
  mushafFilled: (s) => svgRaw(`<path d="M12 7.4C10 5.5 6 4.4 2.7 4.6V10.2C6 10 9.9 11.1 12 12.8C14.1 11.1 18 10 21.3 10.2V4.6C18 4.4 14 5.5 12 7.4Z" fill="currentColor"/><path d="M5.8 12.8L16.8 20.5M18.2 12.8L7.2 20.5" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>`, s),

  flag: (s) => svg(`<path d="M6 21V3.8M6 4.8H19L15.6 9.4L19 14H6M12.2 7.2C10.2 7.3 9.1 8.6 9.2 10.1C9.3 11.3 10.4 12.1 11.8 11.9M4 21H8"/>`, s),
  flagFilled: (s) => svgRaw(`<path d="M5.8 21V3.8M3.8 21H7.8" stroke="currentColor" stroke-width="2" stroke-linecap="round"/><path fill-rule="evenodd" d="M6 4.4H19.6L15.9 9.4L19.6 14.4H6ZM11.3 6.8L12.1 8.6L13.9 9.4L12.1 10.2L11.3 12L10.5 10.2L8.7 9.4L10.5 8.6Z" fill="currentColor"/>`, s),

  bookmark: (s) => svg(`<path d="M6 4.8C6 3.8 6.8 3 7.8 3H16.2C17.2 3 18 3.8 18 4.8V20.8L12 16.8L6 20.8ZM12 7.1V12.3M9.4 9.7H14.6"/>`, s),
  qalam: (s) => svg(`<path d="M19.6 4.4C16.2 4.2 12.6 6 9.8 9L6.6 13.8L5.4 17.6L9.2 16.4L14 13.2C17 10.4 19.2 7.2 19.6 4.4ZM5.4 17.6L10.8 12.2M3.8 20.6H19.6"/>`, s),
  lantern: (s) => svg(`<path d="M12 2.4V4.2M8.6 7.4C9.2 5.2 10.6 4.2 12 4.2C13.4 4.2 14.8 5.2 15.4 7.4ZM8 7.4H16L17 13.8L15.2 18.2H8.8L7 13.8ZM12 10.2V15M10 12.6H14M7.6 20.8H16.4M9.2 18.2L8.6 20.8M14.8 18.2L15.4 20.8"/>`, s),
  crescentStar: (s) => svg(`<path d="M18.6 14.9A7.4 7.4 0 1 1 9.1 5.4A5.8 5.8 0 0 0 18.6 14.9ZM17.8 4.4V8.6M15.7 6.5H19.9"/>`, s),
  eightStar: (s) => svg(`<rect x="6.2" y="6.2" width="11.6" height="11.6"/><rect x="6.2" y="6.2" width="11.6" height="11.6" transform="rotate(45 12 12)"/>`, s),
  eightStarFilled: (s) => svgRaw(`<g fill="currentColor"><rect x="6.2" y="6.2" width="11.6" height="11.6"/><rect x="6.2" y="6.2" width="11.6" height="11.6" transform="rotate(45 12 12)"/></g>`, s),
  share: (s) => svg(`<path d="M12 4.2V14.8M8.2 7.8L12 4L15.8 7.8M4.6 13.8V17.6C4.6 19.2 5.8 20.4 7.4 20.4H16.6C18.2 20.4 19.4 19.2 19.4 17.6V13.8"/>`, s),
  bell: (s) => svg(`<path d="M12 2.8V4.2M18 14C18 9.6 16.2 4.8 12 4.8C7.8 4.8 6 9.6 6 14L4.2 17.2H19.8ZM9.8 19.4C10.3 20.6 11.1 21.2 12 21.2C12.9 21.2 13.7 20.6 14.2 19.4"/>`, s),
  bellFilled: (s) => svgRaw(`<path d="M12 2.8V4.4" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/><path d="M18 14C18 9.6 16.2 4.8 12 4.8C7.8 4.8 6 9.6 6 14L4.2 17.2H19.8Z" fill="currentColor"/><path d="M9.8 19.4C10.3 20.6 11.1 21.2 12 21.2C12.9 21.2 13.7 20.6 14.2 19.4" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>`, s),
  plus: (s) => svg(`<path d="M12 5.2V18.8M5.2 12H18.8" stroke-width="2"/>`, s),
  minus: (s) => svg(`<path d="M5.5 12H18.5" stroke-width="2"/>`, s),
  close: (s) => svg(`<path d="M6.5 6.5L17.5 17.5M17.5 6.5L6.5 17.5" stroke-width="1.95"/>`, s),
  check: (s) => svg(`<path d="M4.8 12.6L9.6 17.4L19.4 6.8" stroke-width="2.1"/>`, s),
  checkCircle: (s) => svg(`<circle cx="12" cy="12" r="8.6"/><path d="M8.4 12.3L10.9 14.8L15.8 9.4"/>`, s),
  heart: (s) => svg(`<path d="M12 20C12 20 3.8 14.8 3.8 9C3.8 6.2 6 4.2 8.5 4.2C10.1 4.2 11.4 5 12 6.2C12.6 5 13.9 4.2 15.5 4.2C18 4.2 20.2 6.2 20.2 9C20.2 14.8 12 20 12 20Z"/>`, s),
  heartFilled: (s) => svgRaw(`<path d="M12 20.4C12 20.4 3.4 15 3.4 9C3.4 6 5.8 3.8 8.5 3.8C10.2 3.8 11.5 4.7 12 6C12.5 4.7 13.8 3.8 15.5 3.8C18.2 3.8 20.6 6 20.6 9C20.6 15 12 20.4 12 20.4Z" fill="currentColor"/>`, s),
  star: (s) => svg(`<polygon points="${starPolygon(12, 12, 8, 9.0, 4.6)}"/>`, s),
  starFilled: (s) => svgRaw(`<polygon points="${starPolygon(12, 12, 8, 9.2, 4.5)}" fill="currentColor"/>`, s),
  sparkles: (s) => svg(`<path d="M10.5 3.8Q11.3 8.7 16.2 9.5Q11.3 10.3 10.5 15.2Q9.7 10.3 4.8 9.5Q9.7 8.7 10.5 3.8ZM18 14.2V19.6M15.3 16.9H20.7" stroke-width="1.65"/>`, s),
  copy: (s) => svg(`<path d="M8.5 8.5V5.8C8.5 4.6 9.4 3.8 10.5 3.8H18.2C19.4 3.8 20.2 4.6 20.2 5.8V13.5C20.2 14.6 19.4 15.5 18.2 15.5H15.5"/><rect x="3.8" y="8.5" width="11.7" height="11.7" rx="2"/>`, s),
  trash: (s) => svg(`<path d="M4.2 6.8H19.8M9.2 6.8V4.8C9.2 4.1 9.8 3.6 10.5 3.6H13.5C14.2 3.6 14.8 4.1 14.8 4.8V6.8M6.4 6.8L7.4 18.6C7.5 19.7 8.4 20.6 9.5 20.6H14.5C15.6 20.6 16.5 19.7 16.6 18.6L17.6 6.8M10.3 11.2L10.6 16.2M13.7 11.2L13.4 16.2"/>`, s),
  refresh: (s) => svg(`<path d="M19.4 12A7.4 7.4 0 1 1 16.8 6.3L19.4 8.6M19.6 4.4V8.8H15.2"/>`, s),
  undo: (s) => svg(`<path d="M7.4 8.6L4 11.8L7.4 15M4.4 11.8H14.4C17.5 11.8 19.8 14 19.8 16.8C19.8 18.4 19 19.6 17.8 20.2"/>`, s, "auto-mirror"),
  play: (s) => svg(`<polygon points="7.4,5.4 18.6,12 7.4,18.6"/>`, s),
  pause: (s) => svg(`<path d="M8.5 5.8V18.2M15.5 5.8V18.2" stroke-width="2"/>`, s),
  pin: (s) => svg(`<path d="M8.2 4.4H15.8M9.4 4.4V10.6L6.8 13.6H17.2L14.6 10.6V4.4M12 13.6V20.6"/>`, s),
  moreVert: (s) => svgRaw(`<circle cx="12" cy="6" r="1.6" fill="currentColor"/><circle cx="12" cy="12" r="1.6" fill="currentColor"/><circle cx="12" cy="18" r="1.6" fill="currentColor"/>`, s),
  flame: (s) => svg(`<path d="M12 3.4C14.6 6.8 18.2 9.8 18.2 14C18.2 17.8 15.4 20.4 12 20.4C8.6 20.4 5.8 17.8 5.8 14C5.8 11.4 7.6 9.2 9.2 7.6C9.4 9.4 10.6 9.8 10.8 8.2C11.1 6.4 11.4 4.8 12 3.4Z"/>`, s),
  camera: (s) => svg(`<path d="M4 9.2C4 7.8 5.1 6.8 6.4 6.8H8.2L9.8 4.6H14.2L15.8 6.8H17.6C18.9 6.8 20 7.8 20 9.2V17.2C20 18.6 18.9 19.6 17.6 19.6H6.4C5.1 19.6 4 18.6 4 17.2Z"/><circle cx="12" cy="13.1" r="3.2"/>`, s),
  clock: (s) => svg(`<circle cx="12" cy="12" r="8.6"/><path d="M12 7.4V12.2L15.4 14"/>`, s),
  shield: (s) => svg(`<path d="M12 3L19.2 5.8V11.4C19.2 15.8 16 19.2 12 21C8 19.2 4.8 15.8 4.8 11.4V5.8Z"/>`, s),
  scale: (s) => svg(`<path d="M12 3.6V20.2M8 20.2H16M4.6 7H19.4M6.4 7L4 13H8.8ZM17.6 7L15.2 13H20Z"/>`, s),
  sun: (s) => svg(`<circle cx="12" cy="12" r="3.8"/><path d="M12 3.2V5.6M12 18.4V20.8M3.2 12H5.6M18.4 12H20.8M5.8 5.8L7.5 7.5M16.5 16.5L18.2 18.2M18.2 5.8L16.5 7.5M7.5 16.5L5.8 18.2"/>`, s),
  chevronDown: (s) => svg(`<path d="M6.2 9.4L12 15.2L17.8 9.4" stroke-width="2"/>`, s),
  chevronUp: (s) => svg(`<path d="M6.2 14.8L12 9L17.8 14.8" stroke-width="2"/>`, s),
  chevronLeft: (s) => svg(`<path d="M14.8 6.2L9 12L14.8 17.8" stroke-width="2"/>`, s, "auto-mirror"),
  chevronRight: (s) => svg(`<path d="M9.2 6.2L15 12L9.2 17.8" stroke-width="2"/>`, s, "auto-mirror"),
  arrowForward: (s) => svg(`<path d="M4.8 12H19M13.2 6.4L19 12L13.2 17.6" stroke-width="2"/>`, s, "auto-mirror"),
  arrowUp: (s) => svg(`<path d="M12 19V5.2M6.8 10.4L12 5.2L17.2 10.4" stroke-width="2"/>`, s),
  arrowDown: (s) => svg(`<path d="M12 5V18.8M6.8 13.6L12 18.8L17.2 13.6" stroke-width="2"/>`, s),
  search: (s) => svg(`<circle cx="11" cy="11" r="6.8"/><path d="M16.2 16.2L20.4 20.4"/>`, s),
  expand: (s) => svg(`<path d="M14 4H20V10M20 4L13 11M10 20H4V14M4 20L11 13"/>`, s),
  panel: (s) => svg(`<rect x="3.5" y="4.5" width="17" height="15" rx="2.5"/><path d="M14.5 4.5V19.5"/>`, s),
  download: (s) => svg(`<path d="M12 4V15M8 11L12 15L16 11M4.5 19.5H19.5"/>`, s),
  upload: (s) => svg(`<path d="M12 15V4M8 8L12 4L16 8M4.5 19.5H19.5"/>`, s),
  externalLink: (s) => svg(`<path d="M14 4H20V10M20 4L11 13M18 14V18.5C18 19.3 17.3 20 16.5 20H5.5C4.7 20 4 19.3 4 18.5V7.5C4 6.7 4.7 6 5.5 6H10"/>`, s),
  filter: (s) => svg(`<path d="M4 6H20M7 12H17M10 18H14"/>`, s)
};

export function icon(name, size = 22) {
  const fn = ICONS[name] || ICONS.eightStar;
  return fn(size);
}

export function glyphIcon(glyph, filled = false, size = 22) {
  switch (glyph) {
    case "house": return icon(filled ? "mosqueFilled" : "mosque", size);
    case "circle-dot": return icon(filled ? "tasbihFilled" : "tasbih", size);
    case "heart-handshake": return icon(filled ? "duaFilled" : "dua", size);
    case "flag-triangle-right": return icon(filled ? "flagFilled" : "flag", size);
    case "heart":
    case "heart-filled": return icon(filled ? "heartFilled" : "heart", size);
    case "notebook-pen": return icon("qalam", size);
    case "share-2": return icon("share", size);
    case "book-open-check": return icon(filled ? "mushafFilled" : "mushaf", size);
    case "id-card": return icon(filled ? "profileFilled" : "profile", size);
    case "settings-2": return icon(filled ? "settingsFilled" : "settings", size);
    case "moon-star": return icon("crescentStar", size);
    case "lightbulb": return icon("lantern", size);
    case "sparkles": return icon("sparkles", size);
    case "sun": return icon("sun", size);
    case "shield": return icon("shield", size);
    case "scale": return icon("scale", size);
    case "flame": return icon("flame", size);
    default: return icon("eightStar", size);
  }
}

export function starMedallion(size = 13, color = "currentColor", filled = true) {
  return `<span class="star-medallion" style="width:${size}px;height:${size}px;color:${color}">${icon(filled ? "eightStarFilled" : "eightStar", size)}</span>`;
}
