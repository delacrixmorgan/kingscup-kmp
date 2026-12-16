// Game state, ported from the app's CardRepository: 52 cards plus 4 random jokers,
// four Kings fill the cup, and whoever draws the last King ends the game.
import { RANKS, SUITS, CARD_RULES, JOKER_RULES } from './rules.js';

const KEY = 'kingscup.game.v1';
const TAUNTS = ['One', 'Two', 'Three', 'Four', 'Five', 'Six', 'Seven', 'Eight', 'Nine', 'Ten'].map((n) => `board_taunt${n}`);

function randomInt(max) {
  const buf = new Uint32Array(1);
  crypto.getRandomValues(buf);
  return buf[0] % max;
}

function shuffle(list) {
  for (let i = list.length - 1; i > 0; i--) {
    const j = randomInt(i + 1);
    [list[i], list[j]] = [list[j], list[i]];
  }
  return list;
}

export class Game {
  state = null;

  newGame(withJokers) {
    const cards = [];
    for (const suit of SUITS) {
      for (const rank of RANKS) cards.push({ id: `${rank}${suit[0]}`, suit, rank, rule: CARD_RULES[rank].id });
    }
    if (withJokers) {
      shuffle([...JOKER_RULES]).slice(0, 4).forEach((rule, i) => {
        cards.push({ id: `X${i}`, suit: 'joker', rank: 'joker', rule: rule.id });
      });
    }
    shuffle(cards).forEach((card, slot) => { card.slot = slot; });
    this.state = { cards, total: cards.length, kings: 0, jokers: [], taunt: TAUNTS[0], over: false, hasJokers: !!withJokers, history: [] };
    this.save();
  }

  get remaining() { return this.state.cards.length; }
  get drawn() { return this.state.total - this.state.cards.length; }
  get over() { return this.state.over; }
  get canUndo() { return this.state.history.length > 0; }

  find(id) { return this.state.cards.find((c) => c.id === id); }
  next() { return this.state.cards[0]; }
  random() { return this.state.cards[randomInt(this.state.cards.length)]; }

  /** True when this card is the fourth King, which ends the game. */
  isFinalKing(card) { return card.rank === 'K' && this.state.kings === 3; }

  /** Discards a card that has been read, the way the app does once its card screen closes. */
  commit(card) {
    const s = this.state;
    s.history.push({ card, index: s.cards.findIndex((c) => c.id === card.id), last: s.last, taunt: s.taunt });
    s.cards = s.cards.filter((c) => c.id !== card.id);
    if (card.rank === 'K') s.kings += 1;
    if (card.suit === 'joker') s.jokers.push(card);
    s.last = card.rank;
    if (s.kings >= 4 || s.cards.length === 0) s.over = true;
    const others = TAUNTS.filter((t) => t !== s.taunt);
    s.taunt = others[randomInt(others.length)];
    this.save();
  }

  /** Puts the card drawn last back where it was in the deck, as if it had never been drawn. */
  undo() {
    const s = this.state;
    const step = s.history.pop();
    if (!step) return null;
    const { card } = step;
    s.cards.splice(step.index, 0, card);
    if (card.rank === 'K') s.kings -= 1;
    if (card.suit === 'joker') s.jokers = s.jokers.filter((c) => c.id !== card.id);
    s.last = step.last;
    s.taunt = step.taunt;
    s.over = false;
    this.save();
    return card;
  }

  save() {
    try { localStorage.setItem(KEY, JSON.stringify(this.state)); } catch { /* storage full or blocked */ }
  }

  /** Restores an unfinished game after a reload. */
  load() {
    try {
      const s = JSON.parse(localStorage.getItem(KEY));
      if (s && Array.isArray(s.cards) && s.cards.length && !s.over && Number.isInteger(s.total)) {
        s.history ??= [];
        this.state = s;
        return true;
      }
    } catch { /* corrupt entry: start fresh */ }
    return false;
  }
}
