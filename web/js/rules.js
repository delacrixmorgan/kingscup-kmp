// Card and joker rules, mirroring the app's Normal and Joker rule sets.
// `key` is the string prefix in i18n (`${key}Label`, `${key}Description`, `${key}Emoji`).

export const RANKS = ['K', 'Q', 'J', '10', '9', '8', '7', '6', '5', '4', '3', '2', 'A'];
export const SUITS = ['spade', 'heart', 'club', 'diamond'];
export const SUIT_SYMBOL = { spade: '♠', heart: '♥', club: '♣', diamond: '♦', joker: '★' };
export const RED_SUITS = new Set(['heart', 'diamond']);

export const CARD_RULES = {
  K: { id: 'king', key: 'rules_king', lottie: 'glowing_star' },
  Q: { id: 'questionMaster', key: 'rules_questionMaster', lottie: 'question' },
  J: { id: 'neverHaveIEver', key: 'rules_neverHaveIEver', lottie: 'thinking_face' },
  10: { id: 'categories', key: 'rules_categories', lottie: 'crystal_ball' },
  9: { id: 'snakeEyes', key: 'rules_snakeEyes', lottie: 'snake' },
  8: { id: 'mate', key: 'rules_mate', lottie: 'heart_hands' },
  7: { id: 'heaven', key: 'rules_heaven', lottie: 'point_up' },
  6: { id: 'chicks', key: 'rules_chicks', lottie: 'dancer_woman' },
  5: { id: 'dudes', key: 'rules_dudes', lottie: 'cowboy' },
  4: { id: 'thumbMaster', key: 'rules_thumbMaster', lottie: 'thumbs_up' },
  3: { id: 'me', key: 'rules_me', lottie: 'fist' },
  2: { id: 'you', key: 'rules_you', lottie: 'handshake' },
  A: { id: 'waterfall', key: 'rules_waterfall', lottie: 'ocean' },
};

export const JOKER_RULES = [
  { id: 'viking', key: 'rules_viking', lottie: 'imp_smile' },
  { id: 'noFirstNames', key: 'rules_noFirstNames', lottie: 'screaming' },
  { id: 'noPointing', key: 'rules_noPointing', lottie: 'pointing' },
  { id: 'tRexArms', key: 'rules_tRexArms', lottie: 't_rex' },
  { id: 'beLikeBilly', key: 'rules_beLikeBilly', lottie: 'nerd_face' },
  { id: 'iWillTellYouWhat', key: 'rules_iWillTellYouWhat', lottie: 'woozy' },
  { id: 'noPhones', key: 'rules_noPhones', lottie: 'selfie' },
  { id: 'noSwearing', key: 'rules_noSwearing', lottie: 'cursing' },
  { id: 'photographer', key: 'rules_photographer', lottie: 'camera' },
  { id: 'lastOneLaughing', key: 'rules_lastOneLaughing', lottie: 'rofl' },
  { id: 'leftHand', key: 'rules_leftHand', lottie: 'raised_hand' },
  { id: 'toilet', key: 'rules_toilet', lottie: 'biohazard' },
];

const JOKER_BY_ID = new Map(JOKER_RULES.map((r) => [r.id, r]));

export const ruleFor = (card) => (card.suit === 'joker' ? JOKER_BY_ID.get(card.rule) : CARD_RULES[card.rank]);
