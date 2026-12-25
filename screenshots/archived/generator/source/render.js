// node render.js a b c            every proposal, English
// node render.js b --lang en,nl   one proposal, two languages
// Writes out/<lang>/<proposal>/{1..n,feature}.png and overview.png, then checks them.
const fs = require('fs'), path = require('path'), { pathToFileURL } = require('url');
const launch = require('./browser.js');
const cfg = require('./config.js'), kit = require('./kit.js');
const args = process.argv.slice(2), li = args.indexOf('--lang');
const langs = li < 0 ? ['en'] : args.splice(li, 2)[1].split(',');
process.chdir(__dirname);

// Runs in the page: shrink headlines to fit, then look for the mistakes that are easy to miss by eye.
function inspect() {
  const out = [];
  for (const f of document.fonts) if (f.status === 'error') out.push(`font ${f.weight} did not load`);
  document.querySelectorAll('img').forEach((i) => { if (!i.naturalWidth) out.push(`missing image ${i.getAttribute('src')}`); });
  const lines = (el) => { const r = document.createRange(); r.selectNodeContents(el); return [...r.getClientRects()].filter((q) => q.width > 2).map((q) => ({ l: q.left, r: q.right, t: q.top + q.height * .2, b: q.bottom - q.height * .2 })); };
  const inside = (el, x, y) => { // is a point inside a rotated box?
    const q = el.getBoundingClientRect(), cx = (q.left + q.right) / 2, cy = (q.top + q.bottom) / 2, m = new DOMMatrix(getComputedStyle(el).transform).inverse();
    const dx = x - cx, dy = y - cy; return Math.abs(m.a * dx + m.c * dy) < el.offsetWidth / 2 && Math.abs(m.b * dx + m.d * dy) < el.offsetHeight / 2; };
  const clear = (s, el) => { // move or shrink text that runs into a phone or a piece of UI, by a third at most
    const touching = () => { const L = lines(el); return [...s.querySelectorAll('.ui,.phone')].find((e) => L.some((q) => { for (let k = 0; k <= 20; k++) for (const y of [q.t, q.b]) if (inside(e, q.l - 14 + (q.r - q.l + 28) * k / 20, y)) return true; })); };
    let k = 1, hit; const size = parseFloat(el.style.fontSize);
    const top = parseFloat(el.style.top); for (let d = 0; touching() && d <= 44; d += 4) el.style.top = top + d + 'px'; // moving down a little may be enough
    if (touching()) el.style.top = top + 'px';
    while ((hit = touching()) && k > .67) { k -= .02; el.style.fontSize = size * k + 'px'; }
    return [hit, k];
  };
  document.querySelectorAll('.shot,.feature').forEach((s, i) => {
    const name = s.className === 'feature' ? 'feature' : String(i + 1), box = s.getBoundingClientRect(); let area = 0;
    s.querySelectorAll('.headline').forEach((h) => {
      const w = Math.max(...lines(h).map((q) => q.r - q.l)), max = +h.dataset.max;
      if (w > max) { h.style.fontSize = parseFloat(h.style.fontSize) * max / w + 'px'; if (max / w < .9) out.push(`${name}: headline shrunk to ${Math.round(100 * max / w)}% to fit: consider shorter words or another line break`); }
      const [hit, k] = clear(s, h); if (k < .85) out.push(`${name}: headline shrunk to ${Math.round(100 * k)}% to stay clear of the phone`);
      const L = lines(h); area += L.reduce((a, q) => a + (q.r - q.l) * (q.b - q.t), 0);
      if (hit) out.push(`${name}: headline touches ${hit.dataset.name || 'the phone'}`);
    });
    s.querySelectorAll('.sub').forEach((e) => { // long lines shrink too
      const w = Math.max(...lines(e).map((q) => q.r - q.l)), max = +e.dataset.max;
      if (w > max) { e.style.fontSize = parseFloat(e.style.fontSize) * max / w + 'px'; if (max / w < .8) out.push(`${name}: text shrunk to ${Math.round(100 * max / w)}%: "${e.textContent}"`); }
      const [hit, k] = clear(s, e); if (hit || k < .8) out.push(`${name}: text ${hit ? 'touches the phone' : `shrunk to ${Math.round(100 * k)}% to stay clear of the phone`}: "${e.textContent}"`);
      const y = Math.min(...lines(e).map((q) => q.t)), h = s.querySelector('.headline'); if (h && y < Math.max(...lines(h).map((q) => q.b))) out.push(`${name}: headline and text overlap`);
    });
    s.querySelectorAll('.text').forEach((e) => { if (lines(e).some((q) => q.l < box.left + 12 || q.r > box.right - 12 || q.t < box.top + 12 || q.b > box.bottom - 12)) out.push(`${name}: text cut off or at the edge: "${e.textContent.slice(0, 30)}"`); });
    const share = Math.round(100 * area / (box.width * box.height));
    if (share > 20) out.push(`${name}: headline covers about ${share}% (Google recommends 20% at most)`);
  });
  return out;
}

const png = (f) => { const b = fs.readFileSync(f); return { w: b.readUInt32BE(16), h: b.readUInt32BE(20), rgb24: b[24] === 8 && b[25] === 2, mb: b.length / 1048576 }; };

(async () => {
  const browser = await launch(); let problems = 0;
  for (const lang of langs) {
    const copy = require(`./copy/${lang}.js`);
    kit.setLang(lang); kit.setCaptures(fs.existsSync(`screens/${lang}`) ? `screens/${lang}/` : 'screens/');
    for (const name of args) {
      // A set can have its own size, or one for each picture (`sizes`), and be without a feature graphic, like the tablet pictures.
      const { shots, feature, size = [cfg.width, cfg.height], sizes = shots.map(() => size) } = require(`./${name}.js`)(copy[name] || copy.panorama);
      const [width, height] = [0, 1].map((k) => Math.max(...sizes.map((s) => s[k])));
      const dir = `out/${lang}/${name}`, html = `.${lang}-${name}.html`; fs.rmSync(dir, { recursive: true, force: true }); fs.mkdirSync(dir, { recursive: true });
      fs.writeFileSync(html, kit.page([...shots, feature || '']));
      const p = await browser.newPage({ viewport: { width, height } });
      await p.goto(pathToFileURL(path.resolve(html)).href); await p.evaluate(() => document.fonts.ready);
      const notes = await p.evaluate(inspect), files = [];
      for (const [i, e] of (await p.$$('.shot')).entries()) { files.push(`${i + 1}.png`); await e.screenshot({ path: `${dir}/${i + 1}.png` }); }
      if (feature) await (await p.$('.feature')).screenshot({ path: `${dir}/feature.png` });
      for (const [i, f] of (feature ? [...files, 'feature.png'] : files).entries()) {
        const q = png(`${dir}/${f}`), [w, h] = f === 'feature.png' ? [1024, 500] : sizes[i];
        if (q.w !== w || q.h !== h) notes.push(`${f}: ${q.w}x${q.h}, expected ${w}x${h}`);
        if (!q.rgb24) notes.push(`${f}: not a 24-bit PNG without alpha`);
        if (q.mb > 8) notes.push(`${f}: over 8 MB`);
      }
      if (files.length < 4 || files.length > 8) notes.push(`${files.length} screenshots: Play takes 2 to 8, and wants 4 or more to recommend an app`);
      const mixed = new Set(sizes.map(String)).size > 1, tall = 480; // pictures of different shapes get the same height in the overview, in one row
      const thumb = width > height ? 640 : 336, row = width > height ? 3 : files.length;
      await p.setViewportSize(mixed ? { width: Math.ceil(sizes.reduce((a, [w, h]) => a + tall * w / h + 14, 6)), height: tall + 20 } : { width: row * (thumb + 14) + 6, height: Math.ceil(files.length / row) * (Math.round(thumb * height / width) + 14) + 6 });
      fs.writeFileSync(html, `<body style="margin:0;padding:10px;display:flex;flex-wrap:wrap;align-content:flex-start;gap:14px;background:#e3e3e3">${files.map((f) => `<img style="${mixed ? `height:${tall}px` : `width:${thumb}px`};border-radius:26px" src="${dir}/${f}">`).join('')}`);
      await p.goto(pathToFileURL(path.resolve(html)).href); await p.screenshot({ path: `${dir}/overview.png` }); await p.close(); fs.rmSync(html);
      console.log(`\n${lang}/${name}: ${files.length} screenshots ${feature ? '+ feature graphic ' : ''}-> ${dir}`); notes.forEach((x) => console.log('  - ' + x)); if (!notes.length) console.log('  checks passed'); problems += notes.length;
    }
  }
  await browser.close(); console.log(`\n${problems} thing(s) to look at. Now open every overview.png and feature.png yourself.`);
})().catch((e) => { console.error(e.message); process.exit(1); });
