// Building blocks for the layouts. Positions are px on the final image, `r` is rotation in degrees.
// Phones, cards and triangles are placed by their middle, text by its corner.
const fs = require('fs'), cfg = require('./config.js');
const C = cfg.colors, W = cfg.width, H = cfg.height, CW = cfg.captureWidth, CH = cfg.captureHeight;
let captures = 'screens/';
const setCaptures = (dir) => { captures = dir; };
const capture = (file) => fs.existsSync(`${captures}${file}.png`) ? `${captures}${file}.png` : `screens/${file}.png`; // the same picture in every language if there is no own one
// How a language is set: [headline font, text font, line height of headlines, their size, letter spacing, extra thickness, size of the text]. The fonts are the ones Android uses,
// except for Chinese, Japanese and Korean, which need a Mac. Scripts with marks above or below get more height and a smaller size.
const roboto = ['Spartan', 'Roboto'], own = (font, lh, size, thick, text) => [font, font, lh, size, 0, thick, text];
const TYPE = {
  cs: roboto, tr: roboto, ro: roboto, hu: roboto, hr: roboto, sk: roboto, vi: ['Spartan', 'Roboto', 1.14, .92],
  el: ['Roboto', 'Roboto', 1.04, .94], ru: ['Roboto', 'Roboto', 1.04, .94], uk: ['Roboto', 'Roboto', 1.04, .94],
  he: own('Hebrew', 1.06, .98, .02, 1.06), fa: own('Persian', 1.26, .94, .028, 1.14), th: own('Thai', 1.22, .9, .034, 1.1), lo: own('Lao', 1.26, .88, .034, 1.1),
  ja: own('Hiragino Sans', 1.14, .88), ko: own('Apple SD Gothic Neo', 1.12, .92), zh: own('PingFang SC', 1.12, .98, .036, 1.06),
};
let type = [], lang = 'en';
const setLang = (l) => { lang = l; type = TYPE[l] || []; };
// Play shows screenshots from right to left in these languages, so the whole picture is mirrored to still run on. The screens aren't.
const rtl = () => ['he', 'fa'].includes(lang);
const mirror = (o, w) => rtl() ? { ...o, x: w - o.x, r: -(o.r || 0) } : o;
const px = (o) => Object.entries(o).filter(([, v]) => v !== undefined).map(([k, v]) => `${k}:${typeof v === 'number' && !['z-index', 'opacity', 'line-height'].includes(k) ? v + 'px' : v}`).join(';');
const middle = ({ x, y, r = 0, z }, w, h) => ({ left: x - w / 2, top: y - h / 2, width: w, height: h, transform: r ? `rotate(${r}deg)` : undefined, 'z-index': z });

const css = `@font-face{font-family:Spartan;font-weight:900;src:url(fonts/league_spartan_black.ttf)}
@font-face{font-family:Lato;font-weight:400;src:url(fonts/lato_regular.ttf)}@font-face{font-family:Lato;font-weight:700;src:url(fonts/lato_bold.ttf)}
@font-face{font-family:Roboto;font-weight:100 900;src:url(fonts/roboto_regular.ttf)}@font-face{font-family:Hebrew;font-weight:700 900;src:url(fonts/notosanshebrew_bold.ttf)}@font-face{font-family:Persian;font-weight:700 900;src:url(fonts/notonaskharabicui_bold.ttf)}
@font-face{font-family:Thai;font-weight:700 900;src:url(fonts/notosansthai_bold.ttf)}@font-face{font-family:Lao;font-weight:700 900;src:url(fonts/notosanslao_bold.ttf)}
*{box-sizing:border-box;margin:0;padding:0}body{font:700 40px Lato;color:${C.white}}
.shot,.feature{position:relative;overflow:hidden}.shot{width:${W}px;height:${H}px}.feature{width:1024px;height:500px}
.shot>*,.feature>*{position:absolute}.text{white-space:nowrap}em{font-style:normal;color:var(--em)}
.headline{font-weight:900;letter-spacing:-.02em;line-height:.98}
.sub{line-height:1.28}.ui,.card{overflow:hidden}.ui img,.card img,.screen img{position:absolute;max-width:none}
.phone{background:#05070F;box-shadow:0 0 0 3px #3a4274,0 46px 90px rgba(4,6,24,.55)}.screen{position:absolute;overflow:hidden}
.tag{border-radius:999px;line-height:1}`;

const text = (cls, t, { x = 0, y, w, size, color = C.white, em = C.gold, align = 'left', max, r, z = 6, lh, extra }) => {
  const width = w ?? (align === 'center' ? W : undefined), right = (align === 'right') !== rtl() && align !== 'center';
  if (right || align === 'right') align = right ? 'right' : 'left';
  return `<div class="${cls} text" data-max="${max ?? W - 120}" style="${px({ left: right ? undefined : x, right: right ? x : undefined, top: y, width, 'text-align': align, 'font-size': size, color, '--em': em, transform: r ? `rotate(${r}deg)` : undefined, 'z-index': z, 'line-height': lh, ...extra })}">${t}</div>`;
};
const headline = (t, o) => { // smaller type keeps the middle of the lines where it was, so what follows still fits
  const [font = 'Spartan', , lh = .98, k = 1, spacing, thick] = /^[ -~’]+$/.test(t) ? [] : type, n = t.split('<br>').length;
  return text('headline', t, { ...o, y: o.y - n * o.size * (lh * k - .98) / 2, size: o.size * k, lh, extra: { 'font-family': `'${font}',Spartan`, 'letter-spacing': spacing, '-webkit-text-stroke': thick && `${thick}em` } });
};
const sub = (t, o) => text('sub', t, { ...o, size: o.size * (type[6] || 1), extra: { 'font-family': `'${type[1] || 'Lato'}',Lato` } });

// A phone with a whole capture. The app hides the status bar, so there is none, and it leaves room for the camera.
const phone = (file, { w, ...at }) => {
  const b = w * .024, sw = w - 2 * b, sh = sw * CH / CW, rad = sw * cfg.corner / CW, hole = sw * .043;
  return `<div class="phone" style="${px({ ...middle(at, w, sh + 2 * b), 'border-radius': rad + b })}"><div class="screen" style="${px({ left: b, top: b, width: sw, height: sh, 'border-radius': rad })}">
<img src="${capture(file)}" style="width:${sw}px;left:0;top:0"><div style="${px({ position: 'absolute', left: (sw - hole) / 2, top: sw * .024, width: hole, height: hole, 'border-radius': '50%', background: '#000' })}"></div></div></div>`;
};
// A tablet on its side. The app sees no camera there, so none is drawn.
const tablet = (file, { w, ...at }) => {
  const t = cfg.tablet, b = w * .02, sw = w - 2 * b, sh = sw * t.captureHeight / t.captureWidth, rad = sw * t.corner / t.captureWidth;
  return `<div class="phone" style="${px({ ...middle(at, w, sh + 2 * b), 'border-radius': rad + b })}"><div class="screen" style="${px({ left: b, top: b, width: sw, height: sh, 'border-radius': rad })}"><img src="${capture(`tablet/${file}`)}" style="width:${sw}px;left:0;top:0"></div></div>`;
};
// A foldable: open ('square' or 'wide') with the ends of the hinge on its frame, and no crease over the app, or closed ('outer') with the hinge on the left.
const fold = (kind, file, { w, ...at }) => {
  const f = cfg.foldable, c = f[kind], open = kind !== 'outer', b = w * (open ? .017 : .026), side = open ? 0 : b * .8, sw = w - 2 * b - side, sh = sw * c.height / c.width, rad = sw * f.corner / c.width, h = sh + 2 * b;
  const line = (o) => `<div style="${px({ position: 'absolute', ...o })}"></div>`, steel = 'linear-gradient(90deg,#1b2145,#59629c,#1b2145)';
  const hinge = open ? [0, h - b * .55].map((top) => line({ left: w / 2 - b * 1.5, top, width: b * 3, height: b * .55, background: steel })).join('')
    : line({ left: 0, top: 0, width: side, height: h, background: steel, 'border-radius': `${side}px 0 0 ${side}px` });
  return `<div class="phone" style="${px({ ...middle(at, w, h), 'border-radius': open ? rad + b : `${side}px ${rad + b}px ${rad + b}px ${side}px`, 'box-shadow': `0 0 0 ${w * .003}px #3a4274,0 ${w * .04}px ${w * .08}px rgba(4,6,24,.55)` })}"><div class="screen" style="${px({ left: b + side, top: b, width: sw, height: sh, 'border-radius': rad })}"><img src="${capture(`${kind}/${file}`)}" style="width:${sw}px;left:0;top:0"></div>${hinge}</div>`;
};
// A card as the app shows it, without a phone around it. `cut` leaves out that part of the bottom.
const card = (file, { w, shadow = '0 40px 80px rgba(4,6,24,.5)', ...at }) =>
  `<div class="card" style="${px({ ...middle(at, w, w * CH / CW), 'border-radius': w * cfg.corner / CW, 'box-shadow': shadow })}"><img src="${capture(file)}" style="width:${w}px;left:0;top:0"></div>`;
// A piece of UI, by its name in config.crops.
const ui = (name, { w, shadow = '0 26px 60px rgba(4,6,24,.55)', ...at }) => {
  const [file, cx, cy, cw, ch, rad] = cfg.crops[name], s = w / cw;
  return `<div class="ui" data-name="${name}" style="${px({ ...middle(at, w, ch * s), 'border-radius': rad * s, 'box-shadow': shadow })}"><img src="${capture(file)}" style="${px({ width: CW * s, left: -cx * s, top: -cy * s })}"></div>`;
};
const tag = (t, { x, y, size, bg, color = C.brown, border, r, z = 9, end }) => `<div class="tag text" style="${px({ [rtl() !== !!end ? 'right' : 'left']: x, top: y, 'font-family': `'${type[1] || 'Lato'}',Lato`, 'font-size': size, background: bg, color, border, padding: `${size * .38}px ${size * .72}px ${size * .42}px`, transform: r ? `rotate(${r}deg)` : undefined, 'z-index': z })}">${t}</div>`;

const svg = (inner, w, h, box, style = '') => `<svg width="${w}" height="${h}" viewBox="${box}" style="${style}">${inner}</svg>`;
const poly = (points, color, w = W, h = H) => svg(`<polygon points="${points.map((p) => p.join()).join(' ')}" fill="${color}"/>`, w, h, `0 0 ${w} ${h}`, 'left:0;top:0');
// The app's two-tone background, split from 58% down the left to 42% down the right.
const tones = ({ upper, lower }, w = W, h = H) => `linear-gradient(${upper},${upper})`.length && `<div style="left:0;top:0;width:${w}px;height:${h}px;background:${upper}"></div>${poly([[0, h * .58], [w, h * .42], [w, h], [0, h]], lower, w, h)}`;

const CROWN = 'M5 26L2 6L13 15L20 3L27 15L38 6L35 26ZM6.5 29H33.5A1.5 1.5 0 0 1 35 30.5V31.5A1.5 1.5 0 0 1 33.5 33H6.5A1.5 1.5 0 0 1 5 31.5V30.5A1.5 1.5 0 0 1 6.5 29Z';
const crown = ({ x, y, w, r = 0, fill, line, z = 1 }) => svg(`<path d="${CROWN}" fill="${fill || 'none'}" stroke="${line}" stroke-width="${fill ? 1.5 : 2.6}" stroke-linejoin="round"/>`, w * 1.1, w * .95, '-2 0 44 38', px({ left: x - w * .55, top: y - w * .475, transform: `rotate(${r}deg)`, 'z-index': z }));
const SUITS = {
  spade: [26, 'M13 0C14.5 5 26 12 26 20.5C26 24.5 23 27 19.8 27C17.3 27 15.2 25.8 14.2 23.8C14.3 27.5 15 30 17 32H9C11 30 11.7 27.5 11.8 23.8C10.8 25.8 8.7 27 6.2 27C3 27 0 24.5 0 20.5C0 12 11.5 5 13 0Z'],
  heart: [32, 'M16 32C14 26.5 0 19.5 0 9C0 3.8 3.8 0 8.4 0C12 0 14.8 2 16 5.5C17.2 2 20 0 23.6 0C28.2 0 32 3.8 32 9C32 19.5 18 26.5 16 32Z'],
  club: [30, 'M15 0A7.3 7.3 0 0 1 15 14.6A7.3 7.3 0 0 1 15 0ZM7.3 11.7A7.3 7.3 0 0 1 7.3 26.3A7.3 7.3 0 0 1 7.3 11.7ZM22.7 11.7A7.3 7.3 0 0 1 22.7 26.3A7.3 7.3 0 0 1 22.7 11.7ZM10 12H20V20H10ZM14 18H16C16 24.5 16.6 29.5 18.6 32H11.4C13.4 29.5 14 24.5 14 18Z'],
  diamond: [25, 'M12.5 0L25 16L12.5 32L0 16Z'],
  star: [95.1, 'M47.55 0L58.78 34.55L95.1 34.55L65.72 55.9L76.94 90.45L47.55 69.1L18.16 90.45L29.39 55.9L0 34.55L36.33 34.55Z', 90.45],
};
const suit = (name, h, color) => { const [w, d, bh = 32] = SUITS[name]; return svg(`<path d="${d}" fill="${color}"/>`, h * w / bh, h, `0 0 ${w} ${bh}`); };

// The cup from the logo. `kings` fills it, a quarter for each, and 5 makes it overflow like the end of a game.
const cup = ({ h, kings = 0, id = Math.random().toString(36).slice(2), ...at }) => {
  const top = 603 - Math.min(kings, 4.65) * 66, over = kings > 4;
  const wave = (y, d) => `M-40 ${y}q65 ${-d} 130 0t130 0t130 0t130 0t130 0V640H-40Z`;
  const inner = `<path fill="#FFC933" d="M0 50 76 103 62 150Q101 178 140 150L104 103 150 0 212 77 183 128Q230 162 278 128L249 77 311 0 357 103 321 150Q360 178 399 150L385 103 461 50 386 258Q230 228 75 258Z"/><path fill="#FFC933" d="M77 268Q230 238 384 268L379 288Q230 260 82 288Z"/>
<clipPath id="${id}"><path d="M89 300Q230 274 372 300L302 603H159Z"/></clipPath><g clip-path="url(#${id})"><rect y="270" width="461" height="340" fill="#D24D43"/>${kings ? `<path fill="#E8694F" d="${wave(top - 8, -24)}"/><path fill="#FF8A5C" d="${wave(top, 24)}"/>` : ''}</g>
${over ? '<g fill="#FFE0B0"><rect x="82" y="284" width="296" height="34" rx="17"/><rect x="92" y="290" width="38" height="170" rx="19"/><rect x="142" y="290" width="30" height="92" rx="15"/><rect x="322" y="290" width="40" height="128" rx="20"/></g>' : ''}`;
  const w = h * 461 / 603, m = middle(at, w, h);
  return svg(inner, w, h, '0 0 461 603', px({ left: m.left, top: m.top, transform: m.transform, 'z-index': at.z ?? 3 }));
};

const shot = (bg, ...parts) => `<div class="shot" style="background:${bg}">${parts.flat(9).join('')}</div>`;
const wide = (bg, ...parts) => `<div class="shot" style="width:${cfg.tablet.width}px;height:${cfg.tablet.height}px;background:${bg}">${parts.flat(9).join('')}</div>`;
const sized = ([w, h], bg, ...parts) => `<div class="shot" style="width:${w}px;height:${h}px;background:${bg}">${parts.flat(9).join('')}</div>`;
const feature = (bg, ...parts) => `<div class="feature" style="background:${bg}">${parts.flat(9).join('')}</div>`;
const page = (body) => `<!doctype html><html lang="${lang}" dir="${rtl() ? 'rtl' : 'ltr'}"><meta charset="utf-8"><style>${css}</style>${body.join('')}`;

module.exports = { cfg, C, W, H, headline, sub, phone, tablet, fold, wide, sized, card, ui, tag, poly, tones, crown, suit, cup, svg, px, shot, feature, page, setCaptures, setLang, mirror };
