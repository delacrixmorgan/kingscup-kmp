// The store set you already had, one picture that runs on from one screenshot to the next, with the new app in it.
const { C, W, H, headline, sub, phone, card, ui, tag, poly, cup, shot, feature, mirror } = require('./kit.js');
module.exports = (t) => {
  // x counts screenshots, so 1.5 is the middle of the second one. Everything here can cross a seam.
  const shapes = [
    ['darkPink', [0, .74], [.44, 1], [0, 1]], ['pink', [.4, 0], [1.6, 0], [1, .34]], ['darkPink', [1, 0], [1.6, 0], [1, .34]],
    ['pink', [2, .52], [2, 1], [1.2, 1]], ['darkPink', [2, .52], [2.72, 1], [2, 1]],
    ['pink', [2.5, 0], [3.62, 0], [3, .36]], ['darkPink', [3, 0], [3.62, 0], [3, .36]],
    ['pink', [4, .55], [4, 1], [3.3, 1]], ['darkPink', [4, .55], [4.7, 1], [4, 1]],
    ['pink', [4.52, 0], [5.66, 0], [5, .34]], ['darkPink', [5, 0], [5.66, 0], [5, .34]], ['pink', [6, .66], [6, 1], [5.45, 1]],
  ];
  const things = [
    [phone, 'king', { x: .765, y: .325, w: 640, r: 13, z: 3 }],
    [phone, 'table_mid', { x: 1.5, y: .665, w: 720, r: 0, z: 2 }],
    [phone, 'thumb', { x: 2.285, y: .345, w: 440, r: -8, z: 2 }], [phone, 'chicks', { x: 2.715, y: .345, w: 440, r: 8, z: 2 }], [phone, 'waterfall', { x: 2.5, y: .35, w: 530, r: 0, z: 3 }],
    [phone, 'decks', { x: 3.3, y: .7, w: 640, r: -6, z: 2 }], [phone, 'dance', { x: 3.79, y: .755, w: 540, r: 8, z: 3 }],
    [phone, 'never', { x: 4.6, y: .345, w: 640, r: -16, z: 3 }],
    [phone, 'mate_es', { x: 5.27, y: .715, w: 560, r: -8, z: 2 }], [phone, 'mate_ja_light', { x: 5.76, y: .74, w: 560, r: 8, z: 3 }],
  ];
  const at = (i) => [
    ...shapes.map(([color, ...p]) => poly(p.map(([x, y]) => [mirror({ x: (x - i) * W }, W).x, y * H]), C[color])),
    ...things.filter(([, , o]) => Math.abs(o.x - i - .5) < 1.1).map(([f, name, o]) => f(name, mirror({ ...o, x: (o.x - i) * W, y: o.y * H }, W))),
  ];
  const words = [
    [cup(mirror({ x: 190, y: 270, h: 300 }, W)), headline(t.shots[0], { x: 76, y: 1360, size: 166 }), sub(t.subs[0], { x: 80, y: 1540, size: 66, color: C.gold }), tag(t.downloads, { x: 78, y: 1672, size: 46, color: C.white, border: `5px solid ${C.gold}` })],
    [headline(t.shots[1], { x: 64, y: 110, size: 132, align: 'right' }), sub(t.subs[1], { x: 68, y: 392, size: 44, align: 'right' })],
    [headline(t.shots[2], { y: 1390, size: 150, align: 'center' }), sub(t.subs[2], { y: 1712, size: 48, align: 'center' })],
    [headline(t.shots[3], { x: 72, y: 110, size: 150 }), sub(t.subs[3], { x: 76, y: 424, size: 52 })],
    [headline(t.shots[4], { y: 1390, size: 150, align: 'center' }), sub(t.subs[4], { y: 1712, size: 48, align: 'center' })],
    [headline(t.shots[5], { y: 110, size: 140, align: 'center' }), sub(t.subs[5], { y: 408, size: 48, align: 'center' })],
  ];
  const side = (points, color) => poly(points.map(([x, y]) => [mirror({ x }, 1024).x, y]), color, 1024, 500);
  return {
    shots: words.map((w, i) => shot(C.navy, at(i), w)),
    feature: feature(C.navy, side([[0, 230], [250, 500], [0, 500]], C.darkPink), side([[520, 0], [1024, 0], [1024, 330], [800, 330]], C.pink), side([[800, 330], [1024, 90], [1024, 500], [960, 500]], C.darkPink),
      headline(t.feature, { x: 76, y: 168, size: 78, max: 410 }),
      ...[['chicks', { x: 664, y: 285, w: 200, r: -12, z: 2 }], ['waterfall', { x: 890, y: 285, w: 200, r: 12, z: 2 }], ['king', { x: 777, y: 268, w: 214, z: 3 }]].map(([name, o]) => card(name, mirror(o, 1024)))),
  };
};
