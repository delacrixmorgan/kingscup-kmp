// Every screenshot is a card from the app: its colours, dashed edge, crowns, rank and suit, with the phone bursting out.
const { cfg, C, W, H, headline, sub, phone, card, ui, tones, crown, suit, svg, shot, feature } = require('./kit.js');
const PAPER = '0 0 0 8px #fff, 0 40px 80px rgba(4,6,24,.45)'; // The edge of a real card, so a card stands out on its own colour
const face = (name, kings, w = W, h = H) => {
  const c = cfg.cards[name], king = name === 'king', m = 30, k = Math.min(w, h) * .068, at = w === W ? 104 : 74;
  const line = king ? '#2B1608' : '#FFC933', none = king ? 'rgba(43,22,8,.6)' : 'rgba(255,255,255,.75)';
  return [tones(c, w, h), svg(`<rect x="${m}" y="${m}" width="${w - 2 * m}" height="${h - 2 * m}" rx="${w === W ? 96 : 60}" stroke="${c.text}" fill="none" stroke-width="${w === W ? 16 : 9}" stroke-dasharray="${w === W ? '74 38' : '44 24'}"/>`, w, h, `0 0 ${w} ${h}`, 'left:0;top:0'),
    [[at, at, -45], [w - at, at, 45], [w - at, h - at, 135], [at, h - at, -135]].map(([x, y, r], i) => crown({ x, y, w: k, r, fill: i < kings ? line : null, line: i < kings ? '#2B1608' : none }))];
};
const rank = (r, s, color, y) => `<div class="headline" style="left:92px;top:${y}px;font-size:250px;line-height:1;color:${color};display:flex;align-items:center;gap:26px;z-index:6" data-max="900">${r ? `<span style="line-height:.8;padding-top:.08em">${r}</span>` : ''}${suit(s, r ? 96 : 200, color)}</div>`;
module.exports = (t) => {
  const make = (name, r, s, kings, i, ...pictures) => {
    const color = cfg.cards[name].text;
    return shot(cfg.cards[name].lower, face(name, kings), pictures, rank(r, s, color, 1130), headline(t.shots[i], { x: 92, y: 1392, size: 138, color, em: color }), sub(t.subs[i], { x: 96, y: 1682, size: 50, color }));
  };
  return {
    shots: [
      make('spade', 'A', 'spade', 0, 0, phone('table_new', { x: 640, y: 462, w: 600, r: 6, z: 3 })),
      make('heart', '2', 'heart', 1, 1, card('mate', { x: 330, y: 560, w: 430, r: -12, z: 2, shadow: PAPER }), card('waterfall', { x: 770, y: 560, w: 430, r: 12, z: 3, shadow: PAPER }), card('thumb', { x: 550, y: 545, w: 460, z: 4, shadow: PAPER })),
      make('club', '3', 'club', 1, 2, phone('never', { x: 590, y: 462, w: 600, r: -7, z: 3 })),
      make('diamond', '4', 'diamond', 2, 3, phone('decks', { x: 630, y: 470, w: 600, r: 6, z: 3 }), ui('rowJack', { x: 540, y: 345, w: 940, r: -4, z: 5 })),
      make('joker', '', 'star', 3, 4, card('viking', { x: 320, y: 560, w: 430, r: -12, z: 2, shadow: PAPER }), card('billy', { x: 770, y: 560, w: 430, r: 12, z: 3, shadow: PAPER }), card('trex', { x: 545, y: 545, w: 460, z: 4, shadow: PAPER })),
      make('king', 'K', 'heart', 4, 5, phone('over', { x: 650, y: 462, w: 600, r: -6, z: 3 })),
    ],
    feature: feature(cfg.cards.heart.lower, face('heart', 1, 1024, 500), headline(t.feature, { x: 104, y: 152, size: 100, max: 400 }),
      card('mate', { x: 670, y: 300, w: 196, r: -12, z: 2, shadow: PAPER.replace('8px', '4px') }), card('waterfall', { x: 880, y: 300, w: 196, r: 12, z: 2, shadow: PAPER.replace('8px', '4px') }), card('king', { x: 775, y: 284, w: 208, z: 3, shadow: PAPER.replace('8px', '4px') })),
  };
};
