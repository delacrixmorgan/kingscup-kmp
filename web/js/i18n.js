// Loads the strings converted from the app's translations (see tools/build-i18n.mjs).
// English is always loaded as the fallback for keys a language does not have yet.

export const LANGUAGES = ['en', 'cs', 'da', 'de', 'el', 'es', 'fa', 'fi', 'fil', 'fr', 'he', 'hr', 'hu', 'id', 'it', 'ja', 'ko', 'lo', 'nl', 'pl', 'pt-BR', 'ro', 'ru', 'sk', 'th', 'tr', 'uk', 'vi', 'zh'];
const RTL = new Set(['he', 'fa']);
const ALIASES = { pt: 'pt-BR', tl: 'fil', iw: 'he', in: 'id', kr: 'ko' };

let base = {};
let dict = {};
let current = 'en';
let numberFormat = new Intl.NumberFormat('en');

async function fetchStrings(code) {
  const res = await fetch(`i18n/${code}.json`);
  if (!res.ok) throw new Error(`Missing language ${code}`);
  return res.json();
}

/** Maps a requested tag like "pt-PT" or "zh-Hant" to a language this site has. */
export function match(tag) {
  if (!tag) return null;
  const exact = LANGUAGES.find((l) => l.toLowerCase() === tag.toLowerCase());
  if (exact) return exact;
  const primary = tag.split(/[-_]/)[0].toLowerCase();
  return ALIASES[primary] ?? LANGUAGES.find((l) => l.split('-')[0] === primary) ?? null;
}

export function detect() {
  for (const tag of navigator.languages ?? [navigator.language]) {
    const found = match(tag);
    if (found) return found;
  }
  return 'en';
}

export async function use(code) {
  if (!base.app_name) base = await fetchStrings('en');
  const lang = match(code) ?? 'en';
  try {
    dict = lang === 'en' ? base : await fetchStrings(lang);
    current = lang;
  } catch {
    dict = base;
    current = 'en';
  }
  numberFormat = new Intl.NumberFormat(current);
  document.documentElement.lang = current;
  document.documentElement.dir = RTL.has(current) ? 'rtl' : 'ltr';
  return current;
}

export const lang = () => current;

export function t(key, vars) {
  let s = dict[key] ?? base[key] ?? '';
  if (vars) for (const [k, v] of Object.entries(vars)) s = s.replaceAll(`{${k}}`, v);
  return s;
}

export const formatNumber = (n) => numberFormat.format(n);

export function nativeName(code) {
  try {
    const name = new Intl.DisplayNames([code], { type: 'language' }).of(code);
    return name.charAt(0).toLocaleUpperCase(code) + name.slice(1);
  } catch {
    return code;
  }
}

/** Fills every element marked with data-i18n / data-i18n-aria. */
export function applyStatic(root = document) {
  root.querySelectorAll('[data-i18n]').forEach((node) => {
    const value = t(node.dataset.i18n);
    if (value) node.textContent = value;
  });
  // **word** in these strings becomes <strong>word</strong>; everything else stays plain text.
  root.querySelectorAll('[data-i18n-rich]').forEach((node) => {
    const value = t(node.dataset.i18nRich);
    if (!value) return;
    node.replaceChildren(...value.split(/\*\*(.+?)\*\*/g).map((part, i) => {
      if (i % 2 === 0) return part;
      const strong = document.createElement('strong');
      strong.textContent = part;
      return strong;
    }));
  });
  root.querySelectorAll('[data-i18n-aria]').forEach((node) => {
    const value = t(node.dataset.i18nAria);
    if (value) node.setAttribute('aria-label', value);
  });
}
