// King's Cup, the 2026 "Loud Cards" app. Colours, cup and crowns come from the app: LoudColors.kt, Cup.kt and Crown.kt.
const card = (upper, lower, text = '#FFFFFF') => ({ upper, lower, text });
module.exports = {
  width: 1080, height: 1920,                  // Play phone screenshot, 9:16
  captureWidth: 1620, captureHeight: 3510, corner: 180, // px of the images in screens/, and the radius of the screen's corners
  tablet: { width: 1920, height: 1080, captureWidth: 2880, captureHeight: 1800, corner: 64 }, // 16:9, for the 7 and 10 inch slots
  foldable: { // the shapes and sizes of Play's foldable slot, which are also those of the captures
    square: { width: 2106, height: 2106 }, wide: { width: 2688, height: 2016 }, outer: { width: 1260, height: 2016 }, corner: 80,
  },
  colors: { navy: '#161D4D', night: '#0F1539', gold: '#FFC933', white: '#FFFFFF', pink: '#FF2E6E', darkPink: '#E0195A', brown: '#2B1608' },
  cards: {
    spade: card('#3346E0', '#2A3AC6'), heart: card('#FF2E6E', '#E71D5D'), club: card('#29338A', '#323D9C'),
    diamond: card('#E8452E', '#D23520'), joker: card('#8B1460', '#79094F'), king: card('#FFC928', '#F7B500', '#2B1608'),
  },
  // Pieces of UI cut from the captures: [file, x, y, width, height, corner radius] in capture px.
  crops: {
    rowKing: ['decks', 71, 640, 1477, 228, 60], rowJack: ['decks', 71, 1096, 1477, 228, 60], rowNine: ['decks', 71, 1552, 1477, 228, 60],
    deckTabs: ['decks', 71, 404, 1172, 188, 94],
  },
};
