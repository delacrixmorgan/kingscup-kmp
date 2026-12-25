const fs = require('fs'), path = require('path');
const { chromium } = require('playwright');
// Playwright's own browser, else any version already in its cache, else installed Chrome.
async function launch() {
  const tries = [{}];
  const cache = process.env.PLAYWRIGHT_BROWSERS_PATH || path.join(process.env.HOME || '', process.platform === 'darwin' ? 'Library/Caches/ms-playwright' : '.cache/ms-playwright');
  if (fs.existsSync(cache)) for (const d of fs.readdirSync(cache).filter((d) => d.startsWith('chromium_headless_shell-')).sort().reverse())
    for (const s of fs.readdirSync(path.join(cache, d))) for (const f of ['chrome-headless-shell', 'headless_shell']) {
      const p = path.join(cache, d, s, f); if (fs.existsSync(p)) tries.push({ executablePath: p });
    }
  tries.push({ channel: 'chrome' });
  for (const t of tries) try { return await chromium.launch(t); } catch (e) { /* try the next one */ }
  throw new Error('No browser found. Run: npx playwright install chromium');
}
module.exports = launch;
