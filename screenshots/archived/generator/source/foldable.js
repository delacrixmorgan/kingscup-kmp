// The panorama for foldables, in the three shapes Play asks for: two pictures of each, 1:1 and 4:3 of the open screens and 10:16 of the closed one.
const { cfg, C, headline, sub, fold, tag, poly, cup, sized, mirror } = require('./kit.js');
const F = cfg.foldable;
const kinds = ['square', 'square', 'wide', 'wide', 'outer', 'outer'];
const sizes = kinds.map((k) => [F[k].width, F[k].height]);
const widths = sizes.map(([w, h]) => w / h), starts = widths.map((_, i) => widths.slice(0, i).reduce((a, b) => a + b, 0));
module.exports = (t) => {
  // Everything is in heights of a picture, across as well as down, so the shapes also run on where a picture has another width.
  // The seams are at 1, 2, 3.33, 4.67 and 5.29, and the end is at 5.92. Devices only cross a seam between two pictures of one shape.
  const [, , S3, S4, S5, S6] = starts, end = S6 + widths[5];
  const shapes = [
    ['darkPink', [0, .7], [.36, 1], [0, 1]], ['pink', [.56, 0], [1.42, 0], [1, .36]], ['darkPink', [1, 0], [1.42, 0], [1, .36]],
    ['pink', [2, .5], [2, 1], [1.5, 1]], ['darkPink', [2, .5], [2.5, 1], [2, 1]],
    ['pink', [S4 - .5, 0], [S4 + .5, 0], [S4, .46]], ['darkPink', [S4, 0], [S4 + .5, 0], [S4, .46]],
    ['pink', [S5, .5], [S5, 1], [S5 - .5, 1]], ['darkPink', [S5, .5], [S5 + .42, 1], [S5, 1]],
    ['pink', [S6 - .34, 0], [S6 + .36, 0], [S6, .34]], ['darkPink', [S6, 0], [S6 + .36, 0], [S6, .34]], ['pink', [end, .68], [end, 1], [end - .32, 1]],
  ];
  const things = [
    ['king', { x: .69, y: .385, w: .69, r: 9, z: 3 }], ['table_mid', { x: 1.53, y: .69, w: .7, r: -3, z: 4 }],
    ['thumb', { x: S3 + .37, y: .3, w: .62, r: -9, z: 1 }], ['chicks', { x: S3 + .96, y: .3, w: .62, r: 9, z: 2 }], ['waterfall', { x: S3 + .667, y: .365, w: .74, r: 0, z: 3 }],
    ['decks', { x: S4 + .667, y: .73, w: .96, r: -3, z: 3 }],
    ['never', { x: S5 + .335, y: .37, w: .46, r: -8, z: 3 }],
    ['mate_es', { x: S6 + .17, y: .66, w: .36, r: -7, z: 2 }], ['mate_ja_light', { x: S6 + .45, y: .76, w: .38, r: 7, z: 3 }],
  ];
  const kindOf = { king: 'square', table_mid: 'square', never: 'outer', mate_es: 'outer', mate_ja_light: 'outer' };
  const at = (i) => { const [W, H] = sizes[i], X = (x) => (x - starts[i]) * H; return [
    ...shapes.map(([color, ...p]) => poly(p.map(([x, y]) => [mirror({ x: X(x) }, W).x, y * H]), C[color], W, H)),
    ...things.filter(([, o]) => o.x + .6 > starts[i] && o.x - .6 < starts[i] + widths[i]).map(([name, o]) => fold(kindOf[name] || 'wide', name, mirror({ ...o, x: X(o.x), y: o.y * H, w: o.w * H }, W))),
  ]; };
  // Text of one picture: headline at y, the line below it, in heights again
  const words = (i, { x = .05, y, size, small, align }) => { const [W, H] = sizes[i], max = W * .9, o = { x: align === 'center' ? 0 : x * H, w: align === 'center' ? W : undefined, align, max };
    return [headline(t.shots[i], { ...o, y: y * H, size: size * H }), sub(t.subs[i], { ...o, x: o.x && o.x + 4, y: (y + size * 2.2) * H, size: small * H })]; };
  const H = F.square.height, first = [
    cup(mirror({ x: .125 * H, y: .165 * H, h: .2 * H }, F.square.width)), headline(t.shots[0], { x: .05 * H, y: .755 * H, size: .105 * H, max: .9 * H }),
    sub(t.subs[0], { x: .053 * H, y: .87 * H, size: .042 * H, color: C.gold, max: .46 * H }), tag(t.downloads, { x: .05 * H, end: true, y: .87 * H, size: .028 * H, color: C.white, border: `.18em solid ${C.gold}` })];
  const texts = [first, words(1, { y: .05, size: .1, small: .034, align: 'right' }), words(2, { y: .7, size: .1, small: .038, align: 'center' }), words(3, { y: .05, size: .1, small: .038 }),
    words(4, { y: .765, size: .073, small: .026, align: 'center' }), words(5, { y: .055, size: .073, small: .026, align: 'center' })];
  return { sizes, shots: texts.map((w, i) => sized(sizes[i], C.navy, at(i), w)) };
};
