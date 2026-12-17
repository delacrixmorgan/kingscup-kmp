// Offline support: everything the game needs is cached on first visit.
// Bump VERSION whenever you deploy changes so returning players get the new files.
const VERSION = 'kingscup-web-13';

const CORE = [
  './', 'index.html', 'manifest.webmanifest',
  'css/app.css', 'js/main.js', 'js/game.js', 'js/rules.js', 'js/i18n.js', 'js/fx.js',
  'i18n/en.json', 'vendor/lottie_light.min.js',
  'assets/fonts/league-spartan-600.woff', 'assets/fonts/lato-400.woff', 'assets/fonts/lato-700.woff',
  'assets/icons/favicon.svg', 'assets/icons/icon-192.png', 'assets/icons/icon-512.png',
  'assets/icons/icon-maskable-512.png', 'assets/icons/apple-touch-icon.png',
];

const LANGUAGES = ['cs', 'da', 'de', 'el', 'es', 'fa', 'fi', 'fil', 'fr', 'he', 'hr', 'hu', 'id', 'it', 'ja', 'ko', 'lo', 'nl', 'pl', 'pt-BR', 'ro', 'ru', 'sk', 'th', 'tr', 'uk', 'vi', 'zh'];
const LOTTIE = ['glowing_star', 'question', 'thinking_face', 'crystal_ball', 'snake', 'heart_hands', 'point_up', 'dancer_woman', 'cowboy',
  'thumbs_up', 'fist', 'handshake', 'ocean', 'imp_smile', 'screaming', 'pointing', 't_rex', 'nerd_face', 'woozy', 'selfie', 'cursing',
  'camera', 'rofl', 'raised_hand', 'biohazard', 'clinking_beer_mugs'];
const EXTRA = [...LANGUAGES.map((l) => `i18n/${l}.json`), ...LOTTIE.map((n) => `assets/lottie/${n}.json`)];

self.addEventListener('install', (event) => {
  event.waitUntil((async () => {
    const cache = await caches.open(VERSION);
    // 'reload' skips the browser's HTTP cache, so a new version never caches the files it replaces.
    const fresh = (url) => new Request(url, { cache: 'reload' });
    await cache.addAll(CORE.map(fresh));
    await Promise.allSettled(EXTRA.map((url) => cache.add(fresh(url))));
    await self.skipWaiting();
  })());
});

self.addEventListener('activate', (event) => {
  event.waitUntil((async () => {
    const keys = await caches.keys();
    await Promise.all(keys.filter((k) => k !== VERSION).map((k) => caches.delete(k)));
    await self.clients.claim();
  })());
});

// Stale-while-revalidate: answer from the cache instantly, refresh it in the background.
self.addEventListener('fetch', (event) => {
  const { request } = event;
  if (request.method !== 'GET' || new URL(request.url).origin !== location.origin) return;
  event.respondWith((async () => {
    const cache = await caches.open(VERSION);
    const cached = await cache.match(request, { ignoreSearch: request.mode === 'navigate' });
    const network = fetch(request).then((response) => {
      if (response.ok) cache.put(request, response.clone());
      return response;
    });
    if (cached) {
      event.waitUntil(network.catch(() => {}));
      return cached;
    }
    try {
      return await network;
    } catch {
      return (request.mode === 'navigate' && (await cache.match('index.html'))) || Response.error();
    }
  })());
});
