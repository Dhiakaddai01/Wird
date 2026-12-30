import { sections, esc, icon } from './common.js';

const defaultQuickSections = ['dhikr', 'dua', 'quran-favorites', 'hadiths'];
const desktopSections = sections.filter(([id]) => !['home', 'profile', 'settings'].includes(id));
let preferences = {};
let route = 'home';
let initialized = false;

function syncWindowControlsOverlay() {
  document.documentElement.dataset.windowControlsOverlay = window.navigator.windowControlsOverlay?.visible ? 'true' : 'false';
}

function renderNavigation() {
  const sidebar = document.getElementById('desktopSidebarNav');
  const quickNav = document.getElementById('desktopQuickNav');
  const quickSections = Array.isArray(preferences.desktopQuickSections)
    ? preferences.desktopQuickSections.filter(id => desktopSections.some(([sectionId]) => sectionId === id)).slice(0, 5)
    : defaultQuickSections;

  if (sidebar) {
    sidebar.innerHTML = desktopSections.map(([id, label, glyph]) => `<button class="desktop-nav-item" type="button" data-route="${id}" aria-label="${esc(label)}" title="${esc(label)}">${icon(glyph, 18)}<span>${esc(label)}</span></button>`).join('');
  }
  if (quickNav) {
    quickNav.innerHTML = quickSections.map(id => {
      const [sectionId, label, glyph] = desktopSections.find(([candidate]) => candidate === id);
      return `<button class="desktop-quick-item" type="button" data-route="${sectionId}" aria-label="${esc(label)}" title="${esc(label)}">${icon(glyph, 17)}<span>${esc(label)}</span></button>`;
    }).join('');
  }
}

function updateLayout() {
  const root = document.documentElement;
  const isWide = window.matchMedia(preferences.desktopMode === 'always' ? '(min-width: 960px)' : '(min-width: 1100px)').matches;
  const mode = preferences.desktopMode || 'auto';
  const enabled = mode !== 'off' && isWide;

  root.dataset.desktop = enabled ? 'true' : 'false';
  root.dataset.desktopSide = preferences.desktopSidebarSide === 'left' ? 'left' : 'right';
  root.dataset.desktopNav = preferences.desktopNavDisplay === 'icons' ? 'icons' : 'labels';
  root.dataset.desktopWidth = preferences.desktopContentWidth === 'medium' ? 'medium' : 'wide';
  root.dataset.desktopCards = preferences.desktopCardStyle === 'flat' ? 'flat' : 'soft';
  root.dataset.desktopCollapsed = preferences.desktopSidebarCollapsed ? 'true' : 'false';

  const sidebarToggle = document.getElementById('desktopSidebarToggle');
  if (sidebarToggle) {
    const collapsed = Boolean(preferences.desktopSidebarCollapsed);
    const label = collapsed ? 'توسيع الشريط الجانبي' : 'طي الشريط الجانبي';
    sidebarToggle.setAttribute('aria-label', label);
    sidebarToggle.setAttribute('title', label);
    sidebarToggle.setAttribute('aria-expanded', String(!collapsed));
    const side = preferences.desktopSidebarSide === 'left' ? 'left' : 'right';
    const glyph = side === 'right'
      ? (collapsed ? 'chevron-left' : 'chevron-right')
      : (collapsed ? 'chevron-right' : 'chevron-left');
    sidebarToggle.innerHTML = icon(glyph, 18);
  }

  document.querySelectorAll('.desktop-nav-item, .desktop-quick-item, .desktop-profile-button, .theme-button').forEach(button => {
    button.classList.toggle('active', button.dataset.route === route);
  });
}

export function initializeDesktopMode() {
  if (initialized) return;
  initialized = true;
  renderNavigation();
  window.matchMedia('(min-width: 960px)').addEventListener('change', updateLayout);
  window.matchMedia('(min-width: 1100px)').addEventListener('change', updateLayout);
  const windowControlsOverlay = window.navigator.windowControlsOverlay;
  windowControlsOverlay?.addEventListener?.('geometrychange', syncWindowControlsOverlay);
  syncWindowControlsOverlay();
}

export function syncDesktopLayout(nextPreferences = {}, nextRoute = 'home') {
  preferences = nextPreferences || {};
  route = nextRoute;
  initializeDesktopMode();
  renderNavigation();
  updateLayout();
  if (window.lucide?.createIcons) window.lucide.createIcons({ attrs: { stroke: 'currentColor', 'stroke-width': 1.8 } });
}

export { defaultQuickSections, desktopSections };