const patterns = {
  tap: 12,
  count: 18,
  favorite: [18, 34, 18],
  success: [24, 48, 30],
};

export function vibrate(kind = "tap", enabled = true) {
  if (!enabled || typeof navigator === "undefined" || typeof navigator.vibrate !== "function") return false;
  try {
    return navigator.vibrate(patterns[kind] || patterns.tap);
  } catch {
    return false;
  }
}