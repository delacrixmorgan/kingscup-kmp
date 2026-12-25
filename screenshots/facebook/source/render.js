// The evolution of King's Cup, five portrait pictures for Facebook (1080 x 1350, written at 2x).
//     npm install --no-save playwright && node render.js      # writes ../1-cover.png to ../5-2027.png
// Built like the Play Store set: 2017 to 2027 are one scene that runs on from one picture to the next, and phones run off the edges.
// Each year keeps its own colours, shapes and typeface. All words are in COPY.
const fs = require('fs'), path = require('path'), { pathToFileURL } = require('url');
const launch = require('../../archived/generator/source/browser.js');
process.chdir(__dirname);
const COPY = {
  cover: ['10 Years', 'Same Drinking Game'],
  17: ['Red Gradients', 'On Every Button'],
  20: ['I Discovered Pink', 'I Never Recovered'],
  26: ['Then The Emojis', 'Moved In'],
  27: ['Read It From Any Side', 'Even Upside Down'],
};
const W = 1080, H = 1350, A = '../../archived/', GEN = A + 'generator/source/';
const P = { navy: '#161D4D', gold: '#FFC933', pink: '#FF2E6E', dark: '#E0195A', p20: '#E63A74', d20: '#D0366A', n20: '#28314E', p26: '#DD2269', n26: '#121D38', l26: '#FBF8FB', purple: '#512DA8', cyan: '#00BCD4', blue: '#2196F3', yellow: '#FFEB3B' };
const J17 = A + "2017/03 - King's Cup 2017 Jack.png", M17 = A + "2017/02- King's Cup 2017 Menu.png", M20 = A + "2020/01 - King's Cup 2020 Menu.png", C20 = A + "2020/02 - King's Cup 2020 Card.png";
const app = (n) => [`${GEN}screens/${n}.png`, 1620, 0, 0, 1620, 3510];
// [file, picture width, and the part to show: x, y, width, height]. The 2020 pictures have three screens in one.
const SHOTS = {
  17: [J17, 1080, 0, 0, 1080, 1920], '17menu': [M17, 1080, 0, 0, 1080, 1920],
  20: [C20, 3732, 1324, 114, 1085, 1932], '20board': [M20, 3732, 1324, 113, 1085, 1935], '20thumb': [C20, 3732, 120, 114, 1085, 1932],
  26: [A + '2026/6_never_have_i_ever.png', 1080, 0, 0, 1080, 2400], '26board': [A + '2026/4_board.png', 1080, 0, 0, 1080, 2400],
  27: app('never'), '27table': app('table_mid'), '27king': app('king'), '27chicks': app('chicks'), '27thumb': app('thumb'), '27trex': app('trex'),
};
const BUTTONS = { hit: [J17, 1080, 159, 1736, 762, 141], game: [M17, 1080, 57, 1011, 966, 141], how: [M17, 1080, 57, 1170, 966, 141], deck: [M17, 1080, 57, 1329, 966, 141], who: [M17, 1080, 57, 1488, 966, 141] };
const LOGOS = { 17: 2017, 20: 2020, 26: 2026, 27: 2026 }; // the logo did not change from 2026 to 2027
// Phones age too. Parts of the width: side bezel, top and bottom bezel, corner of the body, corner of the screen, camera hole.
const BODY = { 17: [.045, .155, .1, 0, 0], 20: [.032, .06, .11, .075, 0], 26: [.026, .026, .125, .1, .04], 27: [.024, .024, .13, .106, .041] };
const css = (o) => Object.entries(o).filter(([, v]) => v !== undefined).map(([k, v]) => `${k}:${typeof v === 'number' && !['z-index', 'line-height', 'font-weight', 'opacity'].includes(k) ? v + 'px' : v}`).join(';');
const url = (f) => encodeURI(f).replace(/'/g, '%27');
const box = (o, inner = '') => `<div style="${css({ position: 'absolute', ...o })}">${inner}</div>`;
const part = ([file, fw, cx, cy, cw], w) => { const s = w / cw; return `<img src="${url(file)}" style="position:absolute;max-width:none;width:${fw * s}px;left:${-cx * s}px;top:${-cy * s}px">`; };
// Everything below is placed by its middle.
const phone = (name, { x, y, w, r = 0, z = 2 }) => {
  const era = parseInt(name), [side, end, body, screen, hole] = BODY[era].map((v) => v * w), shot = SHOTS[name], sw = w - 2 * side, sh = shot[5] * sw / shot[4], h = sh + 2 * end;
  const extra = era === 17 ? box({ left: w * .41, top: end * .46, width: w * .18, height: w * .014, 'border-radius': 9, background: '#3b3f4c' }) + box({ left: w * .3, top: end * .42, width: w * .026, height: w * .026, 'border-radius': '50%', background: '#2b2f3b' })
    : era === 20 ? box({ left: w * .44, top: end * .42, width: w * .12, height: w * .01, 'border-radius': 9, background: '#3b3f4c' }) : box({ left: (w - hole) / 2, top: side + sw * .024, width: hole, height: hole, 'border-radius': '50%', background: '#000' });
  return box({ left: x - w / 2, top: y - h / 2, width: w, height: h, 'z-index': z, 'border-radius': body, background: '#07090F', transform: `rotate(${r}deg)`, 'box-shadow': `0 0 0 ${Math.max(1.5, w * .005)}px #4a5070,0 ${w * .08}px ${w * .16}px rgba(6,8,30,.5)` },
    box({ left: side, top: end, width: sw, height: sh, overflow: 'hidden', 'border-radius': screen }, part(shot, sw)) + extra);
};
const card = (name, { x, y, w, r = 0, z = 1 }) => { const h = w * 3510 / 1620; return box({ left: x - w / 2, top: y - h / 2, width: w, height: h, 'z-index': z, overflow: 'hidden', 'border-radius': w * .111, transform: `rotate(${r}deg)`, 'box-shadow': `0 ${w * .06}px ${w * .14}px rgba(6,8,30,.45)` }, part(SHOTS[name], w)); };
const button = (name, { x, y, w, r = 0, z = 5 }) => { const b = BUTTONS[name], h = w * b[5] / b[4]; return box({ left: x - w / 2, top: y - h / 2, width: w, height: h, 'z-index': z, overflow: 'hidden', transform: `rotate(${r}deg)`, 'box-shadow': `0 ${h * .22}px ${h * .42}px rgba(10,6,40,.5)` }, part(b, w)); };
const picture = (file, { x, y, w, h, r = 0, z = 4, filter }) => `<img src="${url(file)}" style="${css({ position: 'absolute', width: w, height: h, left: x, top: y, 'z-index': z, transform: `translate(-50%,-50%) rotate(${r}deg)`, filter })}">`;
const emoji = (name, o) => picture(`cutouts/${name}.png`, { filter: 'drop-shadow(0 22px 26px rgba(18,20,60,.38))', ...o });
const sticker = (era, o) => picture(`cutouts/logo_${LOGOS[era]}.png`, { z: 6, filter: `drop-shadow(0 ${o.h * .04}px ${o.h * .05}px rgba(6,8,30,.45))`, ...o });
const FONT = { 17: { 'font-family': 'Roboto', 'font-weight': 800 }, 20: { 'font-family': 'Spartan20' }, 26: { 'font-family': 'Spartan26' }, 27: { 'font-family': 'Spartan27' } };
const text = (era, t, { x, right, y, size, color = '#fff', ...o }) => `<div class="text" style="${css({ position: 'absolute', left: x, right, top: y, 'font-size': size, color, 'line-height': 1, 'z-index': 8, 'white-space': 'nowrap', 'letter-spacing': '-.02em', ...FONT[era], ...o })}">${t}</div>`;
const svg = (inner, z = 0) => `<svg style="position:absolute;left:0;top:0;z-index:${z}" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}">${inner}</svg>`;
const poly = (fill, ...p) => `<polygon fill="${fill}" points="${p.map((q) => q.join()).join(' ')}"/>`;
const circle = (fill, x, y, r) => `<circle fill="${fill}" cx="${x}" cy="${y}" r="${r}"/>`;
const cookie = (fill, x, y, R, n = 12) => `<path fill="${fill}" d="M${Array.from({ length: 361 }, (_, i) => { const a = i * Math.PI / 180, r = R * (1 + .055 * Math.cos(n * a)); return `${(x + r * Math.cos(a)).toFixed(1)} ${(y + r * Math.sin(a)).toFixed(1)}`; }).join('L')}Z"/>`;
// The suits as 2020 drew them, in two tones.
const SUITS = {
  heart: [32, 'M16 32C14 26.5 0 19.5 0 9C0 3.8 3.8 0 8.4 0C12 0 14.8 2 16 5.5C17.2 2 20 0 23.6 0C28.2 0 32 3.8 32 9C32 19.5 18 26.5 16 32Z'], diamond: [32, 'M16 0L32 16L16 32L0 16Z'],
  club: [30, 'M15 0A7.3 7.3 0 0 1 15 14.6A7.3 7.3 0 0 1 15 0ZM7.3 11.7A7.3 7.3 0 0 1 7.3 26.3A7.3 7.3 0 0 1 7.3 11.7ZM22.7 11.7A7.3 7.3 0 0 1 22.7 26.3A7.3 7.3 0 0 1 22.7 11.7ZM10 12H20V20H10ZM14 18H16C16 24.5 16.6 29.5 18.6 32H11.4C13.4 29.5 14 24.5 14 18Z'],
  spade: [26, 'M13 0C14.5 5 26 12 26 20.5C26 24.5 23 27 19.8 27C17.3 27 15.2 25.8 14.2 23.8C14.3 27.5 15 30 17 32H9C11 30 11.7 27.5 11.8 23.8C10.8 25.8 8.7 27 6.2 27C3 27 0 24.5 0 20.5C0 12 11.5 5 13 0Z'],
};
let ids = 0;
const suit = (name, { x, y, h, r = 0, z = 4, light = P.p20, dark = P.d20 }) => { const [w, d] = SUITS[name], id = `s${ids++}`; return `<svg width="${h * w / 32}" height="${h}" viewBox="0 0 ${w} 32" style="${css({ position: 'absolute', overflow: 'visible', left: x - h * w / 64, top: y - h / 2, 'z-index': z, transform: `rotate(${r}deg)`, filter: `drop-shadow(0 ${h * .07}px ${h * .09}px rgba(10,14,40,.45))` })}"><clipPath id="${id}"><path d="${d}"/></clipPath><g clip-path="url(#${id})"><rect width="${w}" height="32" fill="${light}"/><rect x="${w / 2}" width="${w / 2}" height="32" fill="${dark}"/></g></svg>`; };
const slide = (bg, ...parts) => `<section style="background:${bg}">${parts.flat(9).join('')}</section>`;

// ---- The cover: the same card from every year, held like a hand of cards in front of a sunburst in their colours.
const cx = 540, cy = 1980, ray = (fill, a, b, R = 1450) => { const q = (d) => [cx + R * Math.sin(d * Math.PI / 180), cy - R * Math.cos(d * Math.PI / 180)]; return `<path fill="${fill}" d="M${cx} ${cy}L${q(a)}A${R} ${R} 0 0 1 ${q(b)}Z"/>`; };
const polar = (R, a) => ({ x: cx + R * Math.sin(a * Math.PI / 180), y: cy - R * Math.cos(a * Math.PI / 180) });
const fan = [[17, -18.6, 1015, '#fff'], [20, -6.4, 1015, '#fff'], [26, 5.6, 1000, P.n26], [27, 17.4, 1000, '#2B1608']];
const cover = slide(P.navy,
  svg(poly(P.pink, [640, 0], [W, 0], [W, 400]) + poly(P.dark, [900, 0], [W, 0], [W, 400], [900, 236]) + ray(P.purple, -40, -12.4, 1475) + ray(P.p20, -12.4, -.4, 1475) + ray(P.l26, -.4, 11.2, 1475) + ray(P.gold, 11.2, 40, 1475)),
  text(27, COPY.cover[0], { x: 52, y: 142, size: 218 }), text(27, COPY.cover[1], { x: 58, y: 356, size: 96, color: P.gold }),
  fan.map(([e, a, R], i) => phone(String(e), { ...polar(R, a), w: 318, r: a, z: 2 + i })),
  fan.map(([e, a, , color], i) => { const q = polar(1412, a + [1.5, -.6, -.4, -.4][i]); return text(e, `20${e}`, { x: q.x, y: q.y, size: [68, 62, 68, 66][i], color, transform: `translate(-50%,-50%) rotate(${a}deg)`, 'z-index': 1 }); }),
  [[17, 96, 1222, -14], [20, 312, 1238, -6], [26, 520, 1240, 4], [27, 984, 1222, 14]].map(([e, x, y, r]) => sticker(e, { x, y, h: 178, r, z: 9 })));

// ---- 2017 to 2027: one scene. x counts from the left of 2017, so 1080 is the seam with 2020.
const scene = [
  [phone, '17', { x: 610, y: 990, w: 490, r: -9, z: 3 }], [phone, '17menu', { x: 1075, y: 1010, w: 440, r: 11, z: 2 }],
  [button, 'hit', { x: 666, y: 1300, w: 590, r: -9 }], [button, 'game', { x: 150, y: 860, w: 470, r: -14 }], [button, 'who', { x: 190, y: 1085, w: 480, r: 8, z: 2 }], [button, 'deck', { x: 930, y: 620, w: 430, r: 9, z: 4 }],
  [phone, '20', { x: 1710, y: 985, w: 520, r: 8, z: 3 }], [phone, '20board', { x: 2170, y: 900, w: 400, r: -9, z: 2 }],
  [suit, 'heart', { x: 1385, y: 640, h: 250, r: -18 }], [suit, 'diamond', { x: 2035, y: 610, h: 210, r: 14, z: 4 }], [suit, 'spade', { x: 1395, y: 1190, h: 270, r: 12, z: 5 }],
  [phone, '26', { x: 2650, y: 290, w: 500, r: -10, z: 3 }],
  [emoji, 'clover', { x: 3225, y: 690, w: 380, r: 12, z: 5 }], [emoji, 'dancer', { x: 2345, y: 1130, w: 400, r: -12, z: 4 }], [emoji, 'hands', { x: 3040, y: 235, w: 330, r: 14, z: 2 }],
];
const world = (i) => scene.filter(([, , o]) => o.x > i * W - 500 && o.x < (i + 1) * W + 500).map(([f, n, o]) => f(n, { ...o, x: o.x - i * W }));
const title = (era, o, second, y, size, line = 92) => [text(era, `20${era}`, { ...o, y, size }), text(era, COPY[era][0], { ...o, y: y + size * .98, size: line }), text(era, COPY[era][1], { ...o, y: y + size * .98 + line * 1.06, size: line, color: second })];

const s17 = slide(P.cyan, svg(circle(P.purple, 180, 130, 1090) + circle(P.blue, 1130, -60, 420) + circle(P.yellow, -40, 1420, 430)), world(0),
  title(17, { x: 58 }, P.yellow, 108, 203, 88), sticker(17, { x: 925, y: 250, h: 330, r: 10 }));
const s20 = slide(P.n20, svg(poly(P.p20, [0, 0], [760, 0], [0, 660]) + poly(P.d20, [0, 0], [330, 0], [330, 373], [0, 660]) + poly(P.p20, [W, 640], [W, H], [330, H]) + poly(P.d20, [W, 640], [W, H], [760, H], [760, 943])), world(1),
  title(20, { right: 56, 'text-align': 'right' }, P.yellow, 113, 196, 88), sticker(20, { x: 150, y: 178, h: 270, r: -10 }));
const s26 = slide(P.l26, svg(cookie(P.n26, 1010, 300, 520) + cookie('#F7C9DC', 60, 1180, 330)), world(2),
  title(26, { right: 60, 'text-align': 'right', color: P.n26 }, P.p26, 866, 186, 88), sticker(26, { x: 118, y: 200, h: 270, r: -10 }));
const s27 = slide(P.navy, svg(poly(P.pink, [470, 0], [W, 0], [W, 620]) + poly(P.dark, [800, 0], [W, 0], [W, 620], [800, 335]) + poly(P.dark, [0, 640], [0, H], [620, H]) + poly(P.pink, [W, 760], [W, H], [520, H])), world(3),
  [['27trex', -34], ['27thumb', -17], ['27chicks', 34], ['27king', 17]].map(([n, a], i) => { const t = a * Math.PI / 180; return card(n, { x: 560 + 900 * Math.sin(t), y: 1890 - 900 * Math.cos(t), w: 400, r: a, z: [1, 2, 1, 2][i] }); }),
  phone('27', { x: 560, y: 968, w: 440, z: 3 }),
  title(27, { x: 56 }, P.gold, 113, 196, 84), sticker(27, { x: 940, y: 178, h: 250, r: 10 }));

const html = `<!doctype html><meta charset="utf-8"><style>
@font-face{font-family:Roboto;font-weight:100 900;src:url(${GEN}fonts/roboto_regular.ttf)}@font-face{font-family:Spartan20;src:url(fonts/league_spartan_2020.otf)}
@font-face{font-family:Spartan26;src:url(fonts/league_spartan_2026.ttf)}@font-face{font-family:Spartan27;src:url(${GEN}fonts/league_spartan_black.ttf)}
*{box-sizing:border-box;margin:0}section{position:relative;overflow:hidden;width:${W}px;height:${H}px}</style>${[cover, s17, s20, s26, s27].join('')}`;
(async () => {
  const b = await launch(), p = await b.newPage({ viewport: { width: W, height: H }, deviceScaleFactor: 2 });
  fs.writeFileSync('.page.html', html); await p.goto(pathToFileURL(path.resolve('.page.html')).href); await p.evaluate(() => document.fonts.ready);
  const bad = await p.evaluate(() => [...[...document.fonts].filter((f) => f.status !== 'loaded').map((f) => `font ${f.family} ${f.status}`), ...[...document.images].filter((i) => !i.naturalWidth).map((i) => `missing ${i.src}`),
    ...[...document.querySelectorAll('.text')].filter((e) => { const q = e.getBoundingClientRect(); return q.left < 14 || q.right > 1066; }).map((e) => `too wide: ${e.textContent}`)]);
  const names = ['1-cover', '2-2017', '3-2020', '4-2026', '5-2027'];
  for (const [i, e] of (await p.$$('section')).entries()) await e.screenshot({ path: `../${names[i]}.png` });
  await b.close(); fs.rmSync('.page.html'); console.log(bad.length ? bad : 'fonts, images and text widths are fine');
})();
