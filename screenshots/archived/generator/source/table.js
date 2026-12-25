// Every screenshot is the table from the app. Swiping plays one game: cards leave the edge, Kings fill the cup, and it ends.
const { cfg, C, W, H, headline, sub, phone, card, ui, tones, crown, cup, px, shot, feature } = require('./kit.js');
const PAPER = '0 0 0 6px rgba(255,255,255,.9), 0 40px 80px rgba(4,6,24,.5)'; // Keeps three plum cards apart
// Card backs around the edge, like TableLayout.kt. `gone` are the places of cards that were pulled.
const ring = (count, gone, w = W, h = H, cw = 92, ch = 178, rad = 120) => {
  const m = ch / 2 + 12, X = w - 2 * m, Y = h - 2 * m, sx = X - 2 * rad, sy = Y - 2 * rad, arc = Math.PI * rad / 2, total = 2 * (sx + sy) + 4 * arc;
  const sides = [[m + rad, m, 1, 0, 0, sx], [w - m, m + rad, 0, 1, 90, sy], [w - m - rad, h - m, -1, 0, 180, sx], [m, h - m - rad, 0, -1, 270, sy]];
  const at = (d) => { for (const [x, y, dx, dy, r, len] of sides) {
    if (d <= len) return [x + dx * d, y + dy * d, r]; d -= len;
    if (d <= arc) { const a = d / arc * 90, q = (r + a - 90) * Math.PI / 180, cx = x + dx * len - dy * rad, cy = y + dy * len + dx * rad; return [cx + rad * Math.cos(q), cy + rad * Math.sin(q), r + a]; } d -= arc; } return [m + rad, m, 0]; };
  return Array.from({ length: count }, (_, i) => i).filter((i) => !gone.includes(i)).map((i) => { const [x, y, r] = at(total * i / count);
    return `<div style="${px({ left: x - cw / 2, top: y - ch / 2, width: cw, height: ch, 'border-radius': 16, transform: `rotate(${r}deg)`, 'z-index': 1, border: `3px solid ${C.night}`, background: `linear-gradient(155deg,${C.darkPink} 50%,${C.pink} 50%)` })}"></div>`; });
};
// The same shuffle for the whole set, so a card that is gone stays gone.
const COUNT = 48, ORDER = Array.from({ length: COUNT }, (_, i) => i * 29 % COUNT);
const table = (pulled, kings, ...rest) => shot(C.navy, tones({ upper: C.night, lower: C.navy }), ring(COUNT, ORDER.slice(0, pulled)),
  [[250, 250, -45], [830, 250, 45], [830, 1670, 135], [250, 1670, -135]].map(([x, y, r], i) => crown({ x, y, w: 62, r, fill: i < kings ? C.gold : null, line: i < kings ? '#2B1608' : 'rgba(255,255,255,.5)' })), rest);
module.exports = (t) => {
  const words = (i, y = 300, size = 124) => [headline(t.shots[i], { y, size, align: 'center', max: 700 }), t.subs[i] && sub(t.subs[i], { y: y + size * 2.18, size: 42, align: 'center' })];
  return {
    shots: [
      table(0, 0, words(0), cup({ x: 540, y: 1130, h: 860 })),
      table(8, 1, words(1), card('never', { x: 540, y: 1215, w: 580, r: -6, z: 4 })),
      table(17, 1, words(2), card('viking', { x: 300, y: 1215, w: 480, r: -11, z: 3, shadow: PAPER }), card('billy', { x: 780, y: 1215, w: 480, r: 11, z: 3, shadow: PAPER }), card('trex', { x: 540, y: 1215, w: 530, z: 4, shadow: PAPER })),
      table(24, 2, words(3), phone('edit', { x: 540, y: 1215, w: 580, r: 5, z: 3 })),
      table(32, 3, words(4), card('king', { x: 540, y: 1255, w: 540, r: 6, z: 4 })),
      table(40, 4, words(5, 300, 150), cup({ x: 540, y: 1200, h: 860, kings: 5 })),
    ],
    feature: feature(C.navy, tones({ upper: C.night, lower: C.navy }, 1024, 500), ring(26, [3, 9, 17, 18], 1024, 500, 78, 118, 74),
      headline(t.feature, { x: 176, y: 176, size: 70, max: 420 }), cup({ x: 760, y: 250, h: 236, kings: 3 })),
  };
};
