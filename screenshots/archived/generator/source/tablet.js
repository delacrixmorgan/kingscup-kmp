// The panorama for tablets: the same story and shapes on their side, with the app's own tablet layout.
const { cfg, C, headline, sub, tablet, tag, poly, cup, wide, mirror } = require('./kit.js');
const { width: W, height: H } = cfg.tablet;
module.exports = (t) => {
  // x counts screenshots, like in panorama.js
  const shapes = [
    ['darkPink', [0, .6], [.25, 1], [0, 1]], ['pink', [.66, 0], [1.32, 0], [1, .5]], ['darkPink', [1, 0], [1.32, 0], [1, .5]],
    ['pink', [2, .5], [2, 1], [1.68, 1]], ['darkPink', [2, .5], [2.32, 1], [2, 1]],
    ['pink', [2.68, 0], [3.32, 0], [3, .48]], ['darkPink', [3, 0], [3.32, 0], [3, .48]],
    ['pink', [4, .5], [4, 1], [3.68, 1]], ['darkPink', [4, .5], [4.32, 1], [4, 1]],
    ['pink', [4.7, 0], [5.32, 0], [5, .48]], ['darkPink', [5, 0], [5.32, 0], [5, .48]], ['pink', [6, .5], [6, 1], [5.68, 1]],
  ];
  const things = [
    ['king', { x: .75, y: .56, w: 1130, r: 8, z: 2 }], ['table_mid', { x: 1.3, y: .56, w: 1080, r: -3, z: 3 }],
    ['chicks', { x: 2.735, y: .345, w: 860, r: 7, z: 1 }], ['thumb', { x: 2.72, y: .49, w: 880, r: 1, z: 2 }], ['waterfall', { x: 2.7, y: .66, w: 940, r: -5, z: 3 }],
    ['decks', { x: 3.3, y: .54, w: 1080, r: 3, z: 3 }],
    ['never', { x: 4.74, y: .56, w: 1110, r: -9, z: 2 }],
    ['mate_es', { x: 5.27, y: .36, w: 900, r: -5, z: 2 }], ['mate_ja_light', { x: 5.31, y: .74, w: 940, r: 5, z: 3 }],
  ];
  const at = (i) => [
    ...shapes.map(([color, ...p]) => poly(p.map(([x, y]) => [mirror({ x: (x - i) * W }, W).x, y * H]), C[color], W, H)),
    ...things.filter(([, o]) => Math.abs(o.x - i - .5) < .95).map(([name, o]) => tablet(name, mirror({ ...o, x: (o.x - i) * W, y: o.y * H }, W))),
  ];
  const sizes = [0, 106, 120, 120, 116, 106], max = 720;
  const left = { x: 92, max }, right = { x: 84, align: 'right', max };
  const words = [
    [cup(mirror({ x: 188, y: 250, h: 250 }, W)), headline(t.shots[0], { ...left, y: 440, size: 122 }), sub(t.subs[0], { x: 94, y: 574, size: 54, color: C.gold }), tag(t.downloads, { x: 92, y: 680, size: 38, color: C.white, border: `4px solid ${C.gold}` })],
    ...[1, 2, 3, 4, 5].map((i) => { const o = i % 2 ? right : left, size = sizes[i], y = 496 - size;
      return [headline(t.shots[i], { ...o, y, size }), sub(t.subs[i], { x: o.x + 3, align: o.align, y: y + size * 2.2, size: 40, max })]; }),
  ];
  return { size: [W, H], shots: words.map((w, i) => wide(C.navy, at(i), w)) };
};
