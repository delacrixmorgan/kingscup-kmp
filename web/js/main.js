import { Game } from './game.js';
import { RANKS, CARD_RULES, JOKER_RULES, SUIT_SYMBOL, RED_SUITS, ruleFor } from './rules.js';
import * as i18n from './i18n.js';
import { t } from './i18n.js';
import { confetti, flash, shake, vibrate, reducedMotion, wait, GOLD, PARTY } from './fx.js';

const $ = (id) => document.getElementById(id);
const desktopQuery = matchMedia('(min-width: 900px) and (min-height: 560px)');
const isDesktop = () => desktopQuery.matches;
/**
 * Desktop screens too small to keep how-to-play open next to the ring: under 1100 × 900, and
 * proportionally more with a bigger text size, since bigger text makes the panels bigger too.
 */
const isCompact = () => {
  const scale = TEXT_SIZES[settings.textSize] ?? 1;
  return innerWidth < 1100 * scale || innerHeight < 900 * scale;
};

const rootStyle = getComputedStyle(document.documentElement);
const SPRING = rootStyle.getPropertyValue('--spring').trim() || 'ease-out';
const SPRING_SOFT = rootStyle.getPropertyValue('--spring-soft').trim() || 'ease-out';
const EASE_OUT = 'cubic-bezier(.16, 1, .3, 1)';
const EASE_IN = 'cubic-bezier(.55, 0, .75, .2)';
const EASE_IN_OUT = 'cubic-bezier(.65, 0, .35, 1)';
/** The app keeps its Done button disabled this long so nobody skips a card by double tapping. */
const DONE_DELAY_MS = 700;
/** How far each ring card turns away from the radius, which gives the desktop ring its pinwheel swirl. */
const RING_TWIST = 18;

/**
 * A steady pseudo-random number in [-1, 1) for one card and one purpose. Seeded by the card and
 * its shuffled slot, so the ring looks hand-dealt, keeps its shape across reloads and changes each game.
 */
function wobble(card, salt) {
  let h = 2166136261;
  for (const ch of `${card.id}:${card.slot}:${salt}`) h = Math.imul(h ^ ch.charCodeAt(0), 16777619);
  h ^= h >>> 15;
  h = Math.imul(h, 2246822507);
  h ^= h >>> 13;
  return ((h >>> 0) / 4294967296) * 2 - 1;
}

const el = {
  board: $('board'), table: $('table'), ring: $('ring'), cup: $('cup'), cupSvg: $('cupSvg'),
  cupLiquid: document.querySelector('.cup-liquid'), deck: $('deck'), deckTop: $('deckTop'),
  houseList: $('houseList'), houseOff: $('houseOff'), kingsPill: $('kingsPill'),
  countNum: $('countNum'), drawBtn: $('drawBtn'), againBtn: $('againBtn'),
  cardDialog: $('cardDialog'), cardScrim: $('cardScrim'), face: $('face'), faceActions: $('faceActions'), doneBtn: $('doneBtn'),
  settingsDialog: $('settingsDialog'), rulesDialog: $('rulesDialog'), confirmDialog: $('confirmDialog'), creditsDialog: $('creditsDialog'),
  cupCount: $('cupCount'), chartPanel: $('chartPanel'), howPanel: $('howPanel'), howSummary: document.querySelector('#howPanel summary'),
};

// ---------- Settings ----------
const SETTINGS_KEY = 'kingscup.settings.v1';
const settings = (() => {
  const defaults = { lang: null, jokers: true, textSize: 'default' };
  try { return { ...defaults, ...JSON.parse(localStorage.getItem(SETTINGS_KEY) || '{}') }; } catch { return defaults; }
})();
const saveSettings = () => { try { localStorage.setItem(SETTINGS_KEY, JSON.stringify(settings)); } catch { /* blocked */ } };

/** Settings → Accessibility → Text size: how much every text size in app.css is multiplied by (its --fs). */
const TEXT_SIZES = { default: 1, large: 1.15, larger: 1.3, largest: 1.5 };
function applyTextSize() {
  if (!(settings.textSize in TEXT_SIZES)) settings.textSize = 'default';
  document.documentElement.style.setProperty('--fs', String(TEXT_SIZES[settings.textSize]));
}
applyTextSize();

const game = new Game();
const ringEls = new Map();
let current = null; // the card on screen: { card, source, final, review, kingNo, rect, token, opened, closing }
let busy = false;
let stopFx = null;
let lastInputWasKeyboard = false;
addEventListener('keydown', () => { lastInputWasKeyboard = true; }, true);
addEventListener('pointerdown', () => { lastInputWasKeyboard = false; }, true);

// ---------- Rendering ----------
const fmt = (n) => i18n.formatNumber(n);

function renderAll({ deal = false, animate = false } = {}) {
  markLast();
  renderStatus(animate);
  renderCrowns();
  renderCup();
  renderRing({ deal });
  renderDeck(animate);
  renderHouse();
  syncSettingsUI();
}

function setText(node, text, animate) {
  if (node.textContent === text) return;
  node.textContent = text;
  if (animate && !reducedMotion()) {
    node.animate([{ opacity: 0, transform: 'translateY(10px)', filter: 'blur(6px)' }, { opacity: 1, transform: 'none', filter: 'blur(0)' }],
      { duration: 650, easing: EASE_OUT });
  }
}

function renderStatus(animate = false) {
  const s = game.state;
  $('eyebrow').textContent = s.over ? t('web_gameOverEyebrow') : t('web_yourTurn');
  setText($('taunt'), s.over ? t('board_gameOver') : t(s.taunt), animate);
  const [pre, post = ''] = t('board_cardsLeft').split('%1$s');
  document.querySelector('.count-pre').textContent = pre;
  document.querySelector('.count-post').textContent = post;
  setCount(game.remaining, animate);
  const [before, after = ''] = t('web_hintDesktop').split('{key}');
  const kbd = document.createElement('kbd');
  kbd.textContent = t('web_hintKey');
  $('hint').replaceChildren(before, kbd, after);
  el.cupCount.textContent = s.over ? '' : t('board_cardsLeft').replace('%1$s', fmt(game.remaining));
  $('overActions').hidden = !s.over;
  $('count').hidden = s.over;
  $('hint').hidden = s.over;
  el.drawBtn.textContent = s.over ? t('board_buttonNewGame') : t('web_drawCard');
  el.board.classList.toggle('is-over', s.over);
  el.howPanel.dataset.phase = s.over ? 'end' : game.drawn ? 'play' : 'setup';
}

/** Rolls the old number up and out while the new one rises in. */
function setCount(n, animate) {
  const text = fmt(n);
  const old = el.countNum.lastElementChild;
  if (old && old.textContent === text) return;
  const fresh = document.createElement('span');
  fresh.textContent = text;
  if (!animate || !old || reducedMotion()) { el.countNum.replaceChildren(fresh); return; }
  old.style.cssText = 'position:absolute; inset-block-start:0; inset-inline-start:0';
  el.countNum.append(fresh);
  old.animate([{ transform: 'none', opacity: 1 }, { transform: 'translateY(-60%)', opacity: 0, filter: 'blur(8px)' }],
    { duration: 450, easing: EASE_OUT, fill: 'forwards' }).finished.then(() => old.remove());
  fresh.animate([{ transform: 'translateY(60%)', opacity: 0, filter: 'blur(8px)' }, { transform: 'none', opacity: 1, filter: 'blur(0)' }],
    { duration: 700, easing: SPRING_SOFT });
}

/** Counts up to the starting number on first load. */
function countUp(n) {
  if (reducedMotion()) return setCount(n, false);
  const span = document.createElement('span');
  el.countNum.replaceChildren(span);
  const start = performance.now();
  const duration = 1100;
  const step = (now) => {
    const p = Math.min((now - start) / duration, 1);
    span.textContent = fmt(Math.round(n * (1 - Math.pow(2, -10 * p))));
    if (p < 1) requestAnimationFrame(step); else span.textContent = fmt(n);
  };
  requestAnimationFrame(step);
}

/** One crown per King, gold once drawn. With `gaining`, a crown that just turned gold pops. */
function renderCrowns(gaining = false) {
  const kings = game.state.kings;
  document.querySelectorAll('.crowns').forEach((box) => {
    if (box.children.length !== 4) {
      box.innerHTML = '<svg class="crown" viewBox="0 0 40 34"><use href="#crown-full"/></svg>'.repeat(4);
    }
    [...box.children].forEach((crown, i) => {
      const on = i < kings;
      const was = crown.classList.contains('is-on');
      crown.classList.toggle('is-on', on);
      if (gaining && on && !was && !reducedMotion()) {
        crown.classList.remove('is-new');
        void crown.getBoundingClientRect();
        crown.classList.add('is-new');
      }
    });
  });
  document.querySelectorAll('.kings-text').forEach((n) => { n.textContent = t('web_kingsDrawn', { n: fmt(kings) }); });
}

function renderCup() {
  const s = game.state;
  el.cupLiquid.style.setProperty('--f', String(s.over ? 1.08 : s.kings / 4));
  el.cup.classList.toggle('is-full', s.over);
}

function renderRing({ deal = false } = {}) {
  const s = game.state;
  ringEls.clear();
  el.ring.classList.remove('is-gathering', 'is-dealing');
  const cards = [...s.cards].sort((a, b) => a.slot - b.slot);
  const nodes = cards.map((card, i) => {
    // Loosely dealt: each card is a little off its slot, its distance from the cup and its tilt.
    const angle = (card.slot * 360) / s.total + wobble(card, 'a') * 2.4;
    const twist = RING_TWIST + wobble(card, 't') * 16;
    const radius = 35 + wobble(card, 'r') * 3;
    const b = document.createElement('button');
    b.type = 'button';
    b.className = 'rc';
    b.tabIndex = i === 0 ? 0 : -1;
    b.dataset.id = card.id;
    b.dataset.angle = String(angle + twist);
    b.style.setProperty('--a', `${angle.toFixed(2)}deg`);
    b.style.setProperty('--t', `${twist.toFixed(2)}deg`);
    b.style.setProperty('--r', `${radius.toFixed(2)}cqmin`);
    b.style.setProperty('--i', String(i));
    b.setAttribute('aria-label', t('web_drawThis'));
    ringEls.set(card.id, b);
    return b;
  });
  el.ring.replaceChildren(...nodes);
  if (s.over) el.ring.replaceChildren();
  if (deal && !reducedMotion()) {
    void el.ring.offsetWidth;
    el.ring.classList.add('is-dealing');
    setTimeout(() => el.ring.classList.remove('is-dealing'), 1300 + nodes.length * 14);
  }
}

function renderDeck(arrive = false) {
  const left = game.remaining;
  el.deck.dataset.left = String(Math.min(left, 3));
  el.deckTop.disabled = game.over || !left;
  el.deckTop.classList.remove('is-flying');
  if (arrive && !reducedMotion()) {
    el.deckTop.classList.remove('is-arriving');
    void el.deckTop.offsetWidth;
    el.deckTop.classList.add('is-arriving');
  }
}

function renderHouse(newId = null) {
  const s = game.state;
  el.houseOff.hidden = s.hasJokers;
  if (!s.hasJokers) { el.houseList.replaceChildren(); return; }
  const items = [];
  for (let i = 0; i < 4; i++) {
    const li = document.createElement('li');
    const card = s.jokers[i];
    if (card) {
      const rule = ruleFor(card);
      const chip = document.createElement('button');
      chip.type = 'button';
      chip.className = 'chip';
      chip.dataset.id = card.id;
      const emoji = document.createElement('span');
      emoji.className = 'chip-emoji';
      emoji.setAttribute('aria-hidden', 'true');
      emoji.textContent = t(`${rule.key}Emoji`);
      const text = document.createElement('span');
      text.className = 'chip-text';
      const label = document.createElement('span');
      label.className = 'chip-label';
      label.textContent = t(`${rule.key}Label`);
      // Desktop notes put the emoji after the title, so it follows the last word when the title wraps.
      label.append(emoji.cloneNode(true));
      const desc = document.createElement('span');
      desc.className = 'chip-desc';
      desc.textContent = t(`${rule.key}Description`);
      text.append(label, desc);
      chip.append(emoji, text);
      if (card.id === newId) chip.classList.add('is-new');
      li.append(chip);
    } else {
      const slot = document.createElement('span');
      slot.className = 'house-slot';
      slot.textContent = t('web_jokerSlot');
      li.append(slot);
    }
    items.push(li);
  }
  el.houseList.replaceChildren(...items);
  placeNotes();
}

function renderRules() {
  const item = ({ rule, i, rank }) => {
    const li = document.createElement('li');
    li.className = 'rule';
    li.style.setProperty('--i', String(i));
    const card = document.createElement('div');
    card.className = rank ? 'rule-card' : 'rule-card rule-card--joker';
    card.setAttribute('aria-hidden', 'true');
    if (rank) { const b = document.createElement('b'); b.textContent = rank; card.append(b); }
    const emoji = document.createElement('span');
    emoji.textContent = t(`${rule.key}Emoji`);
    card.append(emoji);
    const text = document.createElement('div');
    text.className = 'rule-text';
    const label = document.createElement('p');
    label.className = 'rule-label';
    label.textContent = rank ? `${rank} · ${t(`${rule.key}Label`)}` : t(`${rule.key}Label`);
    const desc = document.createElement('p');
    desc.className = 'rule-desc';
    desc.textContent = t(`${rule.key}Description`);
    text.append(label, desc);
    li.append(card, text);
    return li;
  };
  $('cardRulesList').replaceChildren(...RANKS.map((rank, i) => item({ rule: CARD_RULES[rank], i, rank })));
  $('jokerRulesList').replaceChildren(...JOKER_RULES.map((rule, i) => item({ rule, i: i + RANKS.length })));

  // The desktop chart: every rank but the King, which heads the chart.
  $('chartList').replaceChildren(...RANKS.slice(1).map((rank, i) => {
    const li = document.createElement('li');
    li.className = 'chart-row';
    li.dataset.rank = rank;
    // Suits cycle down the chart, like a fanned hand of red and black cards.
    const suit = CHART_SUITS[i % CHART_SUITS.length];
    const mini = document.createElement('span');
    mini.className = RED_SUITS.has(suit) ? 'mini mini--red' : 'mini mini--black';
    mini.setAttribute('aria-hidden', 'true');
    const b = document.createElement('b');
    b.textContent = rank;
    const pip = document.createElement('i');
    pip.textContent = SUIT_SYMBOL[suit];
    mini.append(b, pip);
    const label = document.createElement('span');
    label.className = 'chart-label';
    label.textContent = t(`${CARD_RULES[rank].key}Label`);
    const emoji = document.createElement('span');
    emoji.className = 'chart-emoji';
    emoji.setAttribute('aria-hidden', 'true');
    emoji.textContent = t(`${CARD_RULES[rank].key}Emoji`);
    li.append(mini, label, emoji);
    return li;
  }));
  markLast();
}

const CHART_SUITS = ['heart', 'spade', 'diamond', 'club'];

/**
 * Marks the chart row of the card drawn last, so players can glance back at the rule they just
 * played. With `blink`, the row pulses a few times before settling into a faint tint.
 */
function markLast(blink = false) {
  const rank = game.state && !game.over ? game.state.last : null;
  el.chartPanel.querySelectorAll('[data-rank].is-last').forEach((n) => n.classList.remove('is-last', 'is-blinking'));
  const row = rank && el.chartPanel.querySelector(`[data-rank="${rank}"]`);
  if (!row) return;
  row.classList.add('is-last');
  if (blink && isDesktop()) {
    void row.offsetWidth;
    row.classList.add('is-blinking');
    row.addEventListener('animationend', () => row.classList.remove('is-blinking'), { once: true });
  }
}

// ---------- Drawing a card ----------
function drawNext() {
  if (busy || game.over || !game.remaining) return;
  if (isDesktop()) {
    const card = game.random();
    drawCard(card, ringEls.get(card.id));
  } else {
    drawCard(game.next(), el.deckTop);
  }
}

function drawCard(card, source, { review = false } = {}) {
  if (busy || !card || (!review && game.over)) return;
  busy = true;
  const final = !review && game.isFinalKing(card);
  const kingNo = !review && card.rank === 'K' ? game.state.kings + 1 : 0;
  current = { card, source, final, review, kingNo, token: Symbol('card'), opened: false, closing: false };
  populateFace(card, { final, kingNo, review });
  if (source && !review) source.classList.add('is-flying');
  openCard(source);
  playLottie(final ? 'clinking_beer_mugs' : ruleFor(card).lottie, current.token);

  el.doneBtn.disabled = !review;
  if (!review) {
    const token = current.token;
    setTimeout(() => {
      if (current?.token !== token) return;
      el.doneBtn.disabled = false;
      if (lastInputWasKeyboard) el.doneBtn.focus({ preventScroll: true });
    }, DONE_DELAY_MS);
  }

  if (final) setTimeout(celebrateFinal, 480);
  else if (kingNo) setTimeout(celebrateKing, 480);
  else if (card.suit === 'joker' && !review) setTimeout(celebrateJoker, 480);
}

function populateFace(card, { final, kingNo, review }) {
  const rule = ruleFor(card);
  const joker = card.suit === 'joker';
  const symbol = SUIT_SYMBOL[card.suit];
  const tone = final ? 'final' : card.rank === 'K' ? 'king' : joker ? 'joker' : RED_SUITS.has(card.suit) ? 'red' : 'black';
  el.cardDialog.dataset.tone = tone;
  el.cardDialog.dataset.suit = joker ? 'joker' : RED_SUITS.has(card.suit) ? 'red' : 'black';
  el.face.classList.toggle('is-king', card.rank === 'K' && !final);
  el.face.classList.toggle('is-final', final);

  $('faceRank').textContent = joker ? t('web_joker') : `${card.rank} ${symbol}`;
  const progress = review ? t('web_houseRules') : t('web_cardProgress', { n: fmt(game.drawn + 1), total: fmt(game.state.total) });
  $('faceProgress').textContent = progress;
  renderMeta({ review, kingNo });
  el.face.querySelectorAll('.corner').forEach((corner) => {
    corner.querySelector('b').textContent = joker ? '★' : card.rank;
    corner.querySelector('i').textContent = joker ? '' : symbol;
  });

  const badge = $('faceBadge');
  const badgeText = final ? t('web_lastKingBadge') : kingNo ? t('web_kingBadge', { n: fmt(kingNo) }) : joker && !review ? t('web_jokerBadge') : '';
  badge.textContent = badgeText;
  badge.hidden = !badgeText;

  $('faceEmoji').textContent = final ? '🍻' : t(`${rule.key}Emoji`);
  $('faceTitle').textContent = t(`${rule.key}Label`);
  $('faceDesc').textContent = final ? t('rules_kingGameOverDescription') : t(`${rule.key}Description`);
  $('doneLabel').textContent = final ? t('card_buttonGameOver') : t('card_buttonDone');
  el.doneBtn.querySelector('use').setAttribute('href', final ? '#i-drink' : '#i-check');
}

/** Flips the card face over from wherever the card sat (ring slot, deck or joker chip). */
function openCard(source) {
  el.cardDialog.showModal();
  const face = el.face;
  const to = face.getBoundingClientRect();
  current.rect = to;
  el.cardScrim.animate([{ opacity: 0 }, { opacity: 1 }], { duration: 450, easing: 'ease-out', fill: 'backwards' });

  if (reducedMotion() || !source) {
    face.animate([{ opacity: 0, transform: 'scale(.96)' }, { opacity: 1, transform: 'none' }], { duration: 220, easing: 'ease-out', fill: 'backwards' })
      .finished.then(() => { if (current) current.opened = true; });
    return;
  }

  const from = source.getBoundingClientRect();
  const sw = source.offsetWidth || from.width;
  const sh = source.offsetHeight || from.height;
  let angle = Number(source.dataset.angle || 0) % 360;
  if (angle > 180) angle -= 360;
  const dx = from.left + from.width / 2 - (to.left + to.width / 2);
  const dy = from.top + from.height / 2 - (to.top + to.height / 2);
  const sx = sw / to.width;
  const sy = sh / to.height;
  const duration = isDesktop() ? 950 : 850;

  face.animate([
    { transform: `translate(${dx}px, ${dy}px) rotate(${angle}deg) scale(${sx}, ${sy}) rotateY(180deg)` },
    { transform: 'none' },
  ], { duration, easing: SPRING_SOFT, fill: 'backwards' }).finished.then(() => { if (current) current.opened = true; });
  reveal();
}

/** The pill above the card: how far through the deck this card is, and the Kings drawn so far, this one included. */
function renderMeta({ review, kingNo }) {
  const meta = $('cardMeta');
  const label = $('metaLabel');
  meta.classList.toggle('is-review', review);
  if (review) {
    label.textContent = t('web_houseRules');
    return;
  }
  const n = game.drawn + 1;
  const total = game.state.total;
  const [before, after = ''] = t('web_cardProgress', { total: fmt(total) }).split('{n}');
  const num = document.createElement('b');
  num.textContent = fmt(n);
  label.replaceChildren(before, num, after);
  const bar = $('metaBar');
  bar.style.setProperty('--p', String(n / total));
  bar.dataset.from = String((n - 1) / total);

  const kings = game.state.kings + (kingNo ? 1 : 0);
  $('metaCrowns').innerHTML = [0, 1, 2, 3].map((i) => {
    const cls = `meta-crown${i < kings ? ' is-on' : ''}${kingNo && i === kingNo - 1 ? ' is-new' : ''}`;
    return `<svg class="${cls}" viewBox="0 0 40 34"><use href="#crown-full"/></svg>`;
  }).join('');
  $('metaKings').setAttribute('aria-label', t('web_kingsDrawn', { n: fmt(kings) }));
}

function reveal() {
  if (reducedMotion()) return;
  const rise = (node, delay, distance = 18) => node.animate(
    [{ transform: `translateY(${distance}px)`, opacity: 0 }, { transform: 'none', opacity: 1 }],
    { duration: 700, delay, easing: EASE_OUT, fill: 'backwards' });
  $('faceArt').animate([{ transform: 'scale(.3) rotate(-18deg)', opacity: 0 }, { transform: 'none', opacity: 1 }],
    { duration: 1000, delay: 380, easing: SPRING, fill: 'backwards' });
  rise($('faceTitle'), 470);
  rise($('faceDesc'), 550);
  el.face.querySelectorAll('.face-top, .corner').forEach((n) => n.animate([{ opacity: 0 }, { opacity: 1 }], { duration: 500, delay: 420, fill: 'backwards' }));
  rise(el.faceActions, 620, 26);
  rise($('cardMeta'), 300, -10);
  const bar = $('metaBar');
  if (!$('cardMeta').classList.contains('is-review')) {
    bar.animate([{ transform: `scaleX(${bar.dataset.from})` }, { transform: `scaleX(${bar.style.getPropertyValue('--p')})` }],
      { duration: 900, delay: 500, easing: EASE_OUT, fill: 'backwards' });
  }
  const badge = $('faceBadge');
  if (!badge.hidden) {
    badge.animate([{ transform: 'scale(2.6) rotate(-12deg)', opacity: 0 }, { transform: 'none', opacity: 1 }],
      { duration: 750, delay: 520, easing: SPRING, fill: 'backwards' });
  }
}

function centreOf(rect) { return { x: rect.left + rect.width / 2, y: rect.top + rect.height / 2 }; }

/** Where a dismissed card flies: Kings into the cup, jokers into the house rules, the rest off the table. */
function dismissTarget(card, final, review, source) {
  if (review) return source?.getBoundingClientRect();
  if (final) return null;
  if (card.rank === 'K') return (isDesktop() ? el.cupSvg : el.kingsPill).getBoundingClientRect();
  if (card.suit === 'joker') {
    if (isDesktop()) return el.houseList.querySelector('.house-slot')?.getBoundingClientRect();
    const list = el.houseList.getBoundingClientRect();
    return { left: list.left, top: list.top, width: 140, height: 44 };
  }
  return null;
}

async function dismiss({ dir } = {}) {
  if (!current || current.closing || el.doneBtn.disabled) return;
  current.closing = true;
  const { card, final, review, source, rect } = current;
  const face = el.face;
  const base = face.style.transform || 'none';
  const target = dismissTarget(card, final, review, source);
  let keyframes;
  let duration = 600;
  let easing = EASE_IN;

  if (reducedMotion()) {
    keyframes = [{ opacity: 1 }, { opacity: 0 }];
    duration = 200;
  } else if (final) {
    keyframes = [{ transform: base, opacity: 1, filter: 'blur(0)' }, { transform: 'scale(1.3)', opacity: 0, filter: 'blur(14px)' }];
    duration = 650;
    easing = EASE_OUT;
  } else if (target && target.width) {
    const a = centreOf(rect);
    const b = centreOf(target);
    const scale = Math.max(Math.min(target.width / rect.width, target.height / rect.height), 0.04);
    keyframes = [
      { transform: base, opacity: 1 },
      { opacity: 1, offset: 0.7 },
      { transform: `translate(${b.x - a.x}px, ${b.y - a.y}px) rotate(-8deg) scale(${scale})`, opacity: 0 },
    ];
    duration = 750;
    easing = EASE_IN_OUT;
  } else if (dir) {
    keyframes = [{ transform: base }, { transform: `translateX(${dir * 130}vw) rotate(${dir * 28}deg)` }];
    duration = 450;
  } else {
    const side = Math.random() < 0.5 ? -1 : 1;
    keyframes = [{ transform: base, opacity: 1 }, { transform: `translate(${side * 75}vw, -18vh) rotate(${side * 38}deg)`, opacity: 0.6 }];
  }

  el.faceActions.animate([{ opacity: 1 }, { opacity: 0 }], { duration: 200, fill: 'forwards' });
  el.cardScrim.animate([{ opacity: 1 }, { opacity: 0 }], { duration: duration + 100, easing: 'ease-in', fill: 'forwards' });
  face.style.transform = '';
  await face.animate(keyframes, { duration, easing, fill: 'forwards' }).finished.catch(() => {});
  if (el.cardDialog.open) el.cardDialog.close(); else finishCard();
}

/** Runs once the card dialog has closed, whether through Done, a swipe or the browser forcing it shut. */
function finishCard() {
  if (!current) return;
  const done = current;
  current = null;
  stopFx?.();
  stopFx = null;
  destroyLottie();
  const animated = [el.face, el.cardScrim, el.faceActions, ...el.face.querySelectorAll('*'), $('cardMeta'), $('metaBar')];
  animated.forEach((n) => n.getAnimations().forEach((a) => a.cancel()));
  el.face.style.transform = '';
  busy = false;
  if (done.review) return;
  afterCommit(done.card);
}

function afterCommit(card) {
  const node = ringEls.get(card.id);
  let neighbour = null;
  if (node) {
    neighbour = node.nextElementSibling || node.previousElementSibling;
    node.remove();
    ringEls.delete(card.id);
    if (!el.ring.querySelector('.rc[tabindex="0"]') && el.ring.firstElementChild) (neighbour || el.ring.firstElementChild).tabIndex = 0;
  }
  game.commit(card);

  if (card.rank === 'K' && !reducedMotion()) {
    el.cup.classList.remove('is-splash');
    void el.cup.offsetWidth;
    el.cup.classList.add('is-splash');
  }
  renderStatus(true);
  renderCrowns(card.rank === 'K');
  renderCup();
  renderDeck(true);
  renderHouse(card.suit === 'joker' ? card.id : null);
  markLast(true);
  syncSettingsUI();

  if (game.over) { endGame(); return; }
  if (lastInputWasKeyboard) {
    if (isDesktop() && neighbour?.isConnected) {
      el.ring.querySelectorAll('.rc[tabindex="0"]').forEach((n) => { n.tabIndex = -1; });
      neighbour.tabIndex = 0;
      neighbour.focus({ preventScroll: true });
    } else if (!isDesktop()) {
      el.drawBtn.focus({ preventScroll: true });
    }
  }
}

// ---------- Celebrations ----------
function faceCentre() {
  const r = el.face.getBoundingClientRect();
  return { x: r.left + r.width / 2, y: r.top + r.height * 0.36 };
}

function celebrateKing() {
  if (!current) return;
  const c = faceCentre();
  stopFx = confetti({ container: el.cardDialog, colors: GOLD, bursts: [{ x: c.x, y: c.y, count: 130, speed: 17 }] });
  flash(el.cardDialog, { peak: 0.5, duration: 900 });
  vibrate([30, 60, 30]);
}

function celebrateFinal() {
  if (!current) return;
  const c = faceCentre();
  flash(el.cardDialog, { peak: 0.95, duration: 1400 });
  shake(el.face, 14, 700);
  vibrate([90, 60, 90, 60, 260]);
  const cannon = (fromRight) => ({
    x: () => (fromRight ? innerWidth + 10 : -10),
    y: () => innerHeight * 0.95,
    rate: 5, duration: 2600, speed: 27,
    angle: fromRight ? (-2 * Math.PI) / 3 : -Math.PI / 3, spread: 0.55,
  });
  stopFx = confetti({ container: el.cardDialog, colors: PARTY, bursts: [{ x: c.x, y: c.y, count: 180, speed: 19 }], streams: [cannon(false), cannon(true)] });
  setTimeout(() => current && flash(el.cardDialog, { peak: 0.5, duration: 900 }), 1000);
}

function celebrateJoker() {
  if (!current) return;
  const c = faceCentre();
  stopFx = confetti({ container: el.cardDialog, colors: ['#DD2269', '#FF8FAE', '#FFFFFF', '#B70052'], bursts: [{ x: c.x, y: c.y, count: 60, speed: 12 }] });
  vibrate(25);
}

function endGame() {
  vibrate([60, 40, 60]);
  if (!reducedMotion() && el.ring.children.length) {
    el.ring.classList.add('is-gathering');
    setTimeout(() => { if (game.over) el.ring.replaceChildren(); el.ring.classList.remove('is-gathering'); }, 700 + el.ring.children.length * 7);
  } else {
    el.ring.replaceChildren();
  }
  confetti({
    colors: PARTY, gravity: 0.1, drag: 0.99,
    streams: [{ x: () => Math.random() * innerWidth, y: () => -20, rate: 2.4, duration: 4500, angle: Math.PI / 2, spread: 0.9, speed: 3 }],
  });
  if (lastInputWasKeyboard) setTimeout(() => (isDesktop() ? el.againBtn : el.drawBtn).focus({ preventScroll: true }), 900);
}

// ---------- Lottie ----------
let lottieLib = null;
let lottieAnim = null;
function loadLottie() {
  lottieLib ??= new Promise((resolve, reject) => {
    const script = document.createElement('script');
    script.src = 'vendor/lottie_light.min.js';
    script.onload = () => resolve(window.lottie);
    script.onerror = reject;
    document.head.append(script);
  });
  return lottieLib;
}

async function playLottie(name, token) {
  destroyLottie();
  if (reducedMotion() || !name) return;
  try {
    const lottie = await loadLottie();
    if (current?.token !== token) return;
    lottieAnim = lottie.loadAnimation({ container: $('faceLottie'), renderer: 'svg', loop: true, autoplay: true, path: `assets/lottie/${name}.json` });
    lottieAnim.addEventListener('DOMLoaded', () => { if (current?.token === token) $('faceArt').classList.add('has-lottie'); });
  } catch { /* the emoji stays */ }
}

function destroyLottie() {
  lottieAnim?.destroy();
  lottieAnim = null;
  $('faceLottie').replaceChildren();
  $('faceArt').classList.remove('has-lottie');
}

// ---------- Undo ----------
/** Takes back the card drawn last: it returns to its place in the ring or deck, and any King or Joker it brought is taken back too. */
function undo() {
  if (busy || current || !game.canUndo) return;
  const card = game.undo();
  renderAll({ animate: true });
  const node = ringEls.get(card.id);
  if (node && !reducedMotion()) {
    node.classList.add('is-returning');
    node.addEventListener('animationend', () => node.classList.remove('is-returning'), { once: true });
  }
}

// ---------- New game ----------
function requestNewGame() {
  if (game.over || game.drawn === 0) { newGame(); return; }
  el.confirmDialog.showModal();
}

async function newGame() {
  if (busy) return;
  busy = true;
  [el.settingsDialog, el.confirmDialog, el.rulesDialog, el.creditsDialog].forEach((d) => d.open && d.close());
  const animate = !reducedMotion();
  if (animate && isDesktop() && el.ring.children.length) {
    el.ring.classList.add('is-gathering');
    await wait(600 + el.ring.children.length * 7);
  }
  if (animate && !isDesktop()) {
    el.deck.classList.remove('is-shuffling');
    void el.deck.offsetWidth;
    el.deck.classList.add('is-shuffling');
    setTimeout(() => el.deck.classList.remove('is-shuffling'), 900);
  }
  game.newGame(settings.jokers);
  renderAll({ deal: true, animate: true });
  busy = false;
}

// ---------- Settings UI ----------
function syncSettingsUI() {
  $('undoBtn').disabled = !game.canUndo;
  $('jokersSwitch').setAttribute('aria-checked', String(settings.jokers));
  $('jokersNote').hidden = !(game.state && game.drawn > 0 && !game.over && settings.jokers !== game.state.hasJokers);
  $('langSelect').value = i18n.lang();
  document.querySelector(`#textSize input[value="${settings.textSize}"]`).checked = true;
}

function populateLanguages() {
  const select = $('langSelect');
  const options = i18n.LANGUAGES
    .map((code) => ({ code, name: i18n.nativeName(code) }))
    .sort((a, b) => a.name.localeCompare(b.name));
  select.replaceChildren(...options.map(({ code, name }) => {
    const o = document.createElement('option');
    o.value = code;
    o.lang = code;
    o.textContent = name;
    return o;
  }));
  select.value = i18n.lang();
}

// ---------- Credits ----------
/** Translators from the project README, keyed by the language they translated. */
const TRANSLATORS = [
  ['zh', ['Wang Ruihao']],
  ['pt', ['Lays Correia']],
  ['nl', ['Kasper Nooteboom']],
  ['es', ['Santos Martinez', 'Gonzo Fernandez']],
  ['fi', ['Karim Moubarik']],
  ['fr', ['David Chitchong Thingee']],
  ['de', ['Roland Stuhler']],
  ['cs', ['Michal Matlach']],
  ['hu', ['Dávid Kardos']],
  ['fil', ['Rexson Bernal']],
  ['ja', ['Yukiko Kimura']],
  ['uk', ['Alexander Bondarevskyi']],
  ['ru', ['Alexander Bondarevskyi']],
  ['pl', ['Kamil Kowalik']],
  ['id', ['Julius Lukman']],
];

/** Lists each translation with its translators, naming the languages in the language on screen. */
function renderCredits() {
  const lang = i18n.lang();
  const languageName = (code) => {
    try { return new Intl.DisplayNames([lang], { type: 'language' }).of(code); } catch { return code; }
  };
  const joinNames = (names) => {
    try { return new Intl.ListFormat(lang, { type: 'conjunction' }).format(names); } catch { return names.join(', '); }
  };
  // Same tiles as the rules list: a little card with the language code, then who translated it.
  $('creditsList').replaceChildren(...TRANSLATORS.map(([code, names], i) => {
    const li = document.createElement('li');
    li.className = 'rule';
    li.style.setProperty('--i', String(i));
    const card = document.createElement('div');
    card.className = 'rule-card rule-card--lang';
    card.setAttribute('aria-hidden', 'true');
    const tag = document.createElement('b');
    tag.textContent = code.toUpperCase();
    const heart = document.createElement('span');
    heart.textContent = '❤️';
    card.append(tag, heart);
    const text = document.createElement('div');
    text.className = 'rule-text';
    const label = document.createElement('p');
    label.className = 'rule-label';
    label.textContent = joinNames(names);
    const desc = document.createElement('p');
    desc.className = 'rule-desc';
    desc.textContent = languageName(code);
    text.append(label, desc);
    li.append(card, text);
    return li;
  }));
}

async function setLanguage(code) {
  settings.lang = code;
  saveSettings();
  await i18n.use(code);
  i18n.applyStatic();
  populateLanguages();
  renderCredits();
  renderStatus(false);
  renderCrowns();
  renderHouse();
  renderRules();
  el.ring.querySelectorAll('.rc').forEach((b) => b.setAttribute('aria-label', t('web_drawThis')));
}

// ---------- Desktop layout ----------
/** On small screens how-to-play opens over the table, so only its title counts for layout. */
function howRect() {
  const panel = el.howPanel.getBoundingClientRect();
  const at = (height) => ({ left: panel.left, right: panel.right, bottom: panel.bottom, top: panel.bottom - height });
  if (isCompact()) return at(el.howSummary.getBoundingClientRect().height);
  // Folded on a big screen, it still holds its open space, so folding it moves nothing else.
  return el.howPanel.open || !howOpenHeight ? panel : at(howOpenHeight);
}

/** How tall how-to-play was when last open on a big screen. */
let howOpenHeight = 0;

/**
 * Gives the two corner panels the same height so their headers line up. The chart keeps that
 * height while how-to-play is folded, so folding and unfolding it never resizes the chart.
 */
function matchPanelHeights() {
  const { chartPanel: chart, howPanel: how } = el;
  chart.style.minHeight = '';
  how.style.minHeight = '';
  if (isCompact()) return;
  if (how.open) howOpenHeight = how.offsetHeight;
  const height = Math.max(chart.offsetHeight, howOpenHeight);
  chart.style.minHeight = `${height}px`;
  if (how.open) how.style.minHeight = `${height}px`;
}

/** How far the ring reaches from its centre, as a share of its size: the swirl pokes out about 2% past its box. */
const RING_REACH = 0.52;
/** Grid step, in pixels, when searching for the ring's centre. */
const RING_STEP = 6;

/**
 * Sizes and places the ring as large as the screen allows. The corner panels take the bottom
 * corners, so a ring pinned to the middle runs into their top edges early. Instead the ring's
 * centre floats to wherever the biggest circle fits, staying as close to the middle as it can.
 */
function layoutDesktop() {
  if (!isDesktop()) return;
  matchPanelHeights();
  const board = el.board.getBoundingClientRect();
  const air = 8;
  const blocks = [el.chartPanel.getBoundingClientRect(), howRect(), document.querySelector('.topbar .actions').getBoundingClientRect()]
    .map((r) => ({ left: r.left - board.left, right: r.right - board.left, top: r.top - board.top, bottom: r.bottom - board.top }));
  const maxReach = Math.min(board.height * 0.86, 940) * RING_REACH;
  // How far the ring may reach from a centre at (x, y) before it meets an edge or a panel.
  const room = (x, y) => {
    let r = Math.min(x, board.width - x, y, board.height - y);
    for (const b of blocks) r = Math.min(r, Math.hypot(Math.max(b.left - x, 0, x - b.right), Math.max(b.top - y, 0, y - b.bottom)));
    return Math.min(r - air, maxReach);
  };
  const mx = board.width / 2;
  const my = board.height / 2;
  const spots = [];
  let most = -Infinity;
  for (let y = RING_STEP / 2; y < board.height; y += RING_STEP) {
    for (let x = RING_STEP / 2; x < board.width; x += RING_STEP) {
      const r = room(x, y);
      spots.push(x, y, r);
      if (r > most) most = r;
    }
  }
  // Of the spots that fit (nearly) the biggest ring, take the one closest to the middle.
  let best = { x: mx, y: my, r: room(mx, my), d: 0 };
  if (best.r < most - RING_STEP) best.d = Infinity;
  for (let i = 0; i < spots.length; i += 3) {
    if (spots[i + 2] < most - RING_STEP) continue;
    const d = Math.hypot(spots[i] - mx, spots[i + 1] - my);
    if (d < best.d) best = { x: spots[i], y: spots[i + 1], r: spots[i + 2], d };
  }
  const size = Math.max(best.r / RING_REACH, 280);
  el.board.style.setProperty('--s', `${Math.round(size)}px`);
  el.board.style.setProperty('--cx', `${Math.round(best.x)}px`);
  el.board.style.setProperty('--cy', `${Math.round(best.y)}px`);
  placeNotes();
}

/**
 * Notes 1 and 3 go on the start side above the chart, 2 and 4 on the end side between the
 * top bar and how-to-play. Each side's notes share out the free height there evenly.
 */
function placeNotes() {
  if (!isDesktop()) return;
  const notes = [...el.houseList.children];
  if (!notes.length) return;
  const board = el.board.getBoundingClientRect();
  const actions = document.querySelector('.topbar .actions').getBoundingClientRect().bottom - board.top;
  const bands = [
    { from: 12, to: el.chartPanel.getBoundingClientRect().top - board.top - 12 },
    { from: actions + 10, to: howRect().top - board.top - 12 },
  ];
  notes.forEach((li, i) => {
    const band = bands[i % 2];
    const count = Math.ceil((notes.length - (i % 2)) / 2);
    const slot = Math.floor(i / 2);
    // Notes are tilted, so space them by the height they really take up on screen.
    const half = li.getBoundingClientRect().height / 2;
    let centre = band.from + ((band.to - band.from) * (2 * slot + 1)) / (2 * count);
    centre = Math.max(Math.min(centre, band.to - half), band.from + half);
    li.style.setProperty('--y', `${Math.round(centre - li.offsetHeight / 2)}px`);
  });
}
/** The running fold or unfold of how-to-play, if any. */
let howAnim = null;
// Layout waits while how-to-play folds: the space it holds doesn't change, so there's nothing to redo each frame.
const layoutObserver = new ResizeObserver(() => { if (!howAnim) layoutDesktop(); });
[el.board, el.chartPanel, el.howPanel].forEach((node) => layoutObserver.observe(node));
desktopQuery.addEventListener('change', layoutDesktop);
/** Opens how-to-play on big screens and folds it on compact ones, only when the screen crosses between them. */
let wasCompact = null;
function syncHowPanel() {
  const compact = isCompact();
  if (compact === wasCompact) return;
  wasCompact = compact;
  el.howPanel.open = !compact;
}
addEventListener('resize', syncHowPanel);
syncHowPanel();

/**
 * Folds and unfolds how-to-play smoothly. The panel sits on the bottom corner, so it grows
 * upward from its title. Clicking again mid-way turns it around from where it is.
 */
el.howSummary.addEventListener('click', (e) => {
  if (reducedMotion()) return;
  e.preventDefault();
  const how = el.howPanel;
  const opening = howAnim ? !howAnim.opening : !how.open;
  const from = how.offsetHeight;
  const body = how.querySelector('.how-body');
  const fade = getComputedStyle(body).opacity;
  howAnim?.cancel();
  body.getAnimations().forEach((a) => a.cancel());
  // Measure the end height with the panel really open, its height matched to the chart.
  how.open = true;
  if (isDesktop()) matchPanelHeights();
  const to = opening ? how.offsetHeight : el.howSummary.offsetHeight;
  how.classList.toggle('is-folding', !opening);
  const timing = { duration: opening ? 460 : 340, easing: opening ? EASE_OUT : 'cubic-bezier(.4, 0, .2, 1)' };
  const anim = how.animate({ height: [`${from}px`, `${to}px`], minHeight: ['0px', '0px'] }, timing);
  body.animate({ opacity: [fade, opening ? 1 : 0] }, { ...timing, fill: 'forwards' });
  anim.opening = opening;
  howAnim = anim;
  anim.onfinish = () => {
    how.open = opening;
    how.classList.remove('is-folding');
    body.getAnimations().forEach((a) => a.cancel());
    howAnim = null;
    layoutDesktop();
  };
});

// ---------- Events ----------
el.ring.addEventListener('click', (e) => {
  const b = e.target.closest('.rc');
  if (b) drawCard(game.find(b.dataset.id), b);
});

el.ring.addEventListener('keydown', (e) => {
  const steps = { ArrowRight: 1, ArrowDown: 1, ArrowLeft: -1, ArrowUp: -1 };
  if (!(e.key in steps) && e.key !== 'Home' && e.key !== 'End') return;
  e.preventDefault();
  const list = [...el.ring.children];
  if (!list.length) return;
  const i = list.indexOf(document.activeElement);
  const n = e.key === 'Home' ? 0 : e.key === 'End' ? list.length - 1 : (i + steps[e.key] + list.length) % list.length;
  list.forEach((b) => { b.tabIndex = -1; });
  list[n].tabIndex = 0;
  list[n].focus();
});

el.deckTop.addEventListener('click', drawNext);
el.drawBtn.addEventListener('click', () => (game.over ? newGame() : drawNext()));
el.againBtn.addEventListener('click', newGame);
$('undoBtn').addEventListener('click', undo);
$('confirmShuffle').addEventListener('click', newGame);

el.houseList.addEventListener('click', (e) => {
  const chip = e.target.closest('.chip');
  if (!chip) return;
  const card = game.state.jokers.find((c) => c.id === chip.dataset.id);
  drawCard(card, chip, { review: true });
});

el.doneBtn.addEventListener('click', () => dismiss());
$('faceClose').addEventListener('click', () => dismiss());
el.cardDialog.addEventListener('cancel', (e) => { e.preventDefault(); dismiss(); });
el.cardDialog.addEventListener('close', finishCard);

// Space or Enter anywhere on the board draws a card.
document.addEventListener('keydown', (e) => {
  if (e.defaultPrevented || e.repeat || e.altKey || e.ctrlKey || e.metaKey) return;
  if (e.key !== ' ' && e.key !== 'Enter') return;
  if (document.querySelector('dialog[open]')) return;
  if (e.target.closest?.('button, a, input, select, textarea')) return;
  e.preventDefault();
  if (game.over) newGame(); else drawNext();
});

// Ctrl+Z or Cmd+Z takes back the last card.
document.addEventListener('keydown', (e) => {
  if (e.defaultPrevented || e.repeat || e.altKey || e.shiftKey || !(e.ctrlKey || e.metaKey) || e.key.toLowerCase() !== 'z') return;
  if (document.querySelector('dialog[open]') || e.target.closest?.('input, select, textarea')) return;
  e.preventDefault();
  undo();
});

// Swipe the card away on phones.
let drag = null;
el.face.addEventListener('pointerdown', (e) => {
  if (isDesktop() || !current?.opened || current.closing || e.button > 0 || e.target.closest('button')) return;
  drag = { id: e.pointerId, x: e.clientX, y: e.clientY, dx: 0, lastX: e.clientX, lastT: performance.now(), v: 0, active: false };
});
el.face.addEventListener('pointermove', (e) => {
  if (!drag || e.pointerId !== drag.id) return;
  const dx = e.clientX - drag.x;
  const dy = e.clientY - drag.y;
  if (!drag.active) {
    if (Math.abs(dx) < 8 && Math.abs(dy) < 8) return;
    if (Math.abs(dy) > Math.abs(dx)) { drag = null; return; }
    drag.active = true;
    el.face.setPointerCapture(e.pointerId);
  }
  const now = performance.now();
  drag.v = (e.clientX - drag.lastX) / Math.max(now - drag.lastT, 1);
  drag.lastX = e.clientX;
  drag.lastT = now;
  drag.dx = dx;
  el.face.style.transform = `translateX(${dx}px) rotate(${dx * 0.03}deg)`;
});
const endDrag = () => {
  if (!drag) return;
  const d = drag;
  drag = null;
  if (!d.active) return;
  const fling = Math.abs(d.dx) > innerWidth * 0.28 || Math.abs(d.v) > 0.6;
  if (fling && !el.doneBtn.disabled) { dismiss({ dir: Math.sign(d.dx) || 1 }); return; }
  const from = el.face.style.transform;
  el.face.style.transform = '';
  el.face.animate([{ transform: from }, { transform: 'none' }], { duration: 600, easing: SPRING });
};
el.face.addEventListener('pointerup', endDrag);
el.face.addEventListener('pointercancel', endDrag);

// A gentle 3D tilt of the table that follows the mouse.
el.board.addEventListener('pointermove', (e) => {
  if (!isDesktop() || reducedMotion() || e.pointerType !== 'mouse') return;
  const r = el.table.getBoundingClientRect();
  const x = (e.clientX - (r.left + r.width / 2)) / r.width;
  const y = (e.clientY - (r.top + r.height / 2)) / r.height;
  el.table.style.setProperty('--tilt-x', `${(-y * 7).toFixed(2)}deg`);
  el.table.style.setProperty('--tilt-y', `${(x * 7).toFixed(2)}deg`);
});
el.board.addEventListener('pointerleave', () => {
  el.table.style.setProperty('--tilt-x', '0deg');
  el.table.style.setProperty('--tilt-y', '0deg');
});

// Dialog chrome: close buttons and clicks on the backdrop.
[el.settingsDialog, el.rulesDialog, el.confirmDialog, el.creditsDialog].forEach((dialog) => {
  dialog.addEventListener('click', (e) => {
    if (e.target.closest('[data-close]')) { dialog.close(); return; }
    if (e.target !== dialog) return;
    const r = dialog.getBoundingClientRect();
    if (e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom) dialog.close();
  });
});

$('settingsBtn').addEventListener('click', () => { syncSettingsUI(); el.settingsDialog.showModal(); });
$('rulesBtn').addEventListener('click', () => el.rulesDialog.showModal());
// The whole chart opens the full rules; its header is the button keyboards and screen readers reach.
el.chartPanel.addEventListener('click', () => el.rulesDialog.showModal());
$('settingsRules').addEventListener('click', () => el.rulesDialog.showModal());
$('settingsCredits').addEventListener('click', () => el.creditsDialog.showModal());
$('settingsNewGame').addEventListener('click', requestNewGame);
$('jokersSwitch').addEventListener('click', () => {
  settings.jokers = !settings.jokers;
  saveSettings();
  if (game.drawn === 0 && !game.over) {
    game.newGame(settings.jokers);
    renderAll({ deal: true, animate: true });
  }
  syncSettingsUI();
});
$('langSelect').addEventListener('change', (e) => setLanguage(e.target.value));
$('textSize').addEventListener('change', (e) => {
  settings.textSize = e.target.value;
  saveSettings();
  applyTextSize();
  syncHowPanel();
  // The corner panels refit on their own; the house rule notes need placing again at their new height.
  requestAnimationFrame(layoutDesktop);
});

// ---------- Install ----------
// Chromium browsers hand over an install prompt; Safari has none, so it gets the steps to follow instead.
const standaloneQuery = matchMedia('(display-mode: standalone)');
const isInstalled = () => standaloneQuery.matches || navigator.standalone === true;
const ua = navigator.userAgent;
const isIOS = /iPhone|iPad|iPod/.test(ua) || (/Macintosh/.test(ua) && navigator.maxTouchPoints > 1);
const isMacSafari = !isIOS && /Macintosh/.test(ua) && Number(ua.match(/Version\/(\d+)[\d.]* Safari/)?.[1]) >= 17;
const installStepsKey = isIOS ? 'web_installStepsIos' : isMacSafari ? 'web_installStepsMac' : null;
let installPrompt = null;

function syncInstallUI() {
  $('installSection').hidden = isInstalled() || !(installPrompt || installStepsKey);
}

if (installStepsKey) {
  $('installSteps').dataset.i18n = installStepsKey;
  $('installRow').setAttribute('aria-expanded', 'false');
  $('installRow').setAttribute('aria-controls', 'installSteps');
}
addEventListener('beforeinstallprompt', (e) => {
  e.preventDefault(); // No mini-infobar over the game: Settings offers the install instead.
  installPrompt = e;
  syncInstallUI();
});
addEventListener('appinstalled', () => { installPrompt = null; syncInstallUI(); });
standaloneQuery.addEventListener('change', syncInstallUI);
$('installRow').addEventListener('click', async () => {
  if (installPrompt) {
    // A prompt works once. If it is dismissed, the browser sends a fresh one when it is ready to offer again.
    const prompt = installPrompt;
    installPrompt = null;
    await prompt.prompt().catch(() => {});
    syncInstallUI();
    return;
  }
  const steps = $('installSteps');
  steps.hidden = !steps.hidden;
  $('installRow').setAttribute('aria-expanded', String(!steps.hidden));
});
syncInstallUI();

// ---------- Start ----------
function intro() {
  if (reducedMotion()) return;
  const parts = [
    document.querySelector('.topbar'),
    ...[...document.querySelector('.status').children].filter((n) => n.offsetParent && !n.hidden),
    $('house'),
    document.querySelector('.dock'),
    ...(isDesktop() ? [el.chartPanel, el.howPanel] : []),
  ].filter(Boolean);
  parts.forEach((node, i) => node.animate([{ opacity: 0, transform: 'translateY(16px)' }, { opacity: 1, transform: 'none' }],
    { duration: 900, delay: 60 + i * 70, easing: EASE_OUT, fill: 'backwards' }));
  el.cup.animate([{ opacity: 0, transform: 'scale(.6)' }, { opacity: 1, transform: 'none' }], { duration: 1100, delay: 250, easing: SPRING, fill: 'backwards' });
  el.deck.animate([{ opacity: 0, transform: 'translateY(30%) scale(.85)' }, { opacity: 1, transform: 'none' }], { duration: 1000, delay: 250, easing: SPRING_SOFT, fill: 'backwards' });
}

async function boot() {
  const fromUrl = new URLSearchParams(location.search).get('lang');
  await i18n.use(i18n.match(fromUrl) || settings.lang || i18n.detect());
  i18n.applyStatic();
  populateLanguages();
  renderCredits();
  renderRules();
  if (!game.load()) game.newGame(settings.jokers);
  renderAll({ deal: true });
  countUp(game.remaining);
  intro();
  const idle = window.requestIdleCallback ?? ((fn) => setTimeout(fn, 1500));
  idle(() => loadLottie().catch(() => {}));
}

boot();

if ('serviceWorker' in navigator && (location.protocol === 'https:' || ['localhost', '127.0.0.1'].includes(location.hostname))) {
  addEventListener('load', () => navigator.serviceWorker.register('sw.js').catch(() => {}));
}
