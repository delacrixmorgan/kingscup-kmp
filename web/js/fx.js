// Celebration effects: canvas confetti, a light flash, a shake and haptics.
// Everything here is skipped when the visitor prefers reduced motion.

const reduce = matchMedia('(prefers-reduced-motion: reduce)');
export const reducedMotion = () => reduce.matches;
export const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

export const GOLD = ['#FFEB3B', '#FFC72C', '#FFE082', '#F5B700', '#FFFFFF'];
export const PARTY = ['#FFEB3B', '#FFC72C', '#DD2269', '#FF8FAE', '#FFFFFF', '#BCC6E9'];

export function vibrate(pattern) {
  if (reducedMotion()) return;
  try { navigator.vibrate?.(pattern); } catch { /* not supported */ }
}

/**
 * Throws confetti on a canvas inside `container` (pass an open dialog so it draws above it).
 * bursts:  one-off explosions  { x, y, count, angle, spread, speed }
 * streams: continuous emitters { x(), y(), rate, duration, angle, spread, speed }
 * Returns a function that stops and removes the effect.
 */
export function confetti({ container = document.body, bursts = [], streams = [], colors = PARTY, gravity = 0.3, drag = 0.985 } = {}) {
  if (reducedMotion()) return () => {};
  const canvas = document.createElement('canvas');
  canvas.className = 'fx-canvas';
  canvas.setAttribute('aria-hidden', 'true');
  container.append(canvas);
  const ctx = canvas.getContext('2d');
  const dpr = Math.min(window.devicePixelRatio || 1, 2);
  const resize = () => {
    canvas.width = innerWidth * dpr;
    canvas.height = innerHeight * dpr;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  };
  resize();
  addEventListener('resize', resize);

  const parts = [];
  const spawn = (x, y, angle = -Math.PI / 2, spread = Math.PI * 2, speed = 14) => {
    const a = angle + (Math.random() - 0.5) * spread;
    const v = speed * (0.5 + Math.random() * 0.7);
    const r = Math.random();
    parts.push({
      x, y, vx: Math.cos(a) * v, vy: Math.sin(a) * v,
      w: 6 + Math.random() * 7, h: 8 + Math.random() * 10,
      rot: Math.random() * Math.PI * 2, vr: (Math.random() - 0.5) * 0.4,
      tilt: Math.random() * Math.PI * 2, vt: 0.06 + Math.random() * 0.14,
      color: colors[(Math.random() * colors.length) | 0],
      shape: r < 0.2 ? 'circle' : r < 0.45 ? 'triangle' : 'rect',
    });
  };
  for (const b of bursts) for (let i = 0; i < b.count; i++) spawn(b.x, b.y, b.angle, b.spread, b.speed);

  let raf = 0;
  let last = performance.now();
  const start = last;
  const frame = (now) => {
    const k = Math.min((now - last) / 16.667, 3);
    last = now;
    const elapsed = now - start;
    for (const s of streams) {
      if (elapsed < s.duration) for (let i = 0; i < s.rate * k; i++) spawn(s.x(), s.y(), s.angle, s.spread, s.speed);
    }
    ctx.clearRect(0, 0, innerWidth, innerHeight);
    for (let i = parts.length - 1; i >= 0; i--) {
      const p = parts[i];
      const d = Math.pow(drag, k);
      p.vx *= d;
      p.vy = p.vy * d + gravity * k;
      p.x += p.vx * k;
      p.y += p.vy * k;
      p.rot += p.vr * k;
      p.tilt += p.vt * k;
      if (p.y > innerHeight + 40 || p.x < -60 || p.x > innerWidth + 60) { parts.splice(i, 1); continue; }
      ctx.save();
      ctx.translate(p.x, p.y);
      ctx.rotate(p.rot);
      ctx.scale(1, Math.cos(p.tilt));
      ctx.fillStyle = p.color;
      if (p.shape === 'circle') {
        ctx.beginPath(); ctx.arc(0, 0, p.w / 2, 0, Math.PI * 2); ctx.fill();
      } else if (p.shape === 'triangle') {
        ctx.beginPath(); ctx.moveTo(0, -p.h / 2); ctx.lineTo(p.w / 2, p.h / 2); ctx.lineTo(-p.w / 2, p.h / 2); ctx.closePath(); ctx.fill();
      } else {
        ctx.fillRect(-p.w / 2, -p.h / 2, p.w, p.h);
      }
      ctx.restore();
    }
    if (parts.length || streams.some((s) => elapsed < s.duration)) raf = requestAnimationFrame(frame);
    else stop();
  };
  const stop = () => {
    cancelAnimationFrame(raf);
    removeEventListener('resize', resize);
    canvas.remove();
  };
  raf = requestAnimationFrame(frame);
  return stop;
}

export function flash(container = document.body, { color, peak = 0.7, duration = 900 } = {}) {
  if (reducedMotion()) return;
  const layer = document.createElement('div');
  layer.className = 'fx-flash';
  if (color) layer.style.setProperty('--flash', color);
  container.append(layer);
  layer.animate([{ opacity: 0 }, { opacity: peak, offset: 0.12 }, { opacity: 0 }], { duration, easing: 'ease-out' })
    .finished.finally(() => layer.remove());
}

/** Shakes with the `translate` property so it never fights an element's own transform animation. */
export function shake(el, strength = 12, duration = 600) {
  if (reducedMotion()) return;
  const s = strength;
  el.animate([
    { translate: '0 0' }, { translate: `${-s}px ${s * 0.3}px` }, { translate: `${s * 0.9}px ${-s * 0.4}px` },
    { translate: `${-s * 0.6}px ${s * 0.2}px` }, { translate: `${s * 0.4}px 0` }, { translate: `${-s * 0.2}px 0` }, { translate: '0 0' },
  ], { duration, easing: 'ease-out' });
}
