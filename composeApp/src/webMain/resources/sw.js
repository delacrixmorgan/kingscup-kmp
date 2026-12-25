// Makes the game work without a connection. The build fills in what is between the stars, see WriteServiceWorker in build.gradle.kts.
// It has to stay at this address, because browsers that had the first web version look for its successor here.

/** The files of the website with a part of their SHA-256, so a new version only downloads what changed. */
const FILES = {/*files*/};

const CACHE = 'kingscup-app-/*version*/';
const APP_CACHES = 'kingscup-app-'; // Other websites share these caches, everything on delacrixmorgan.github.io
const FIRST_WEB_VERSION = 'kingscup-web-';
const FALLBACK_FONTS = 'fallback-fonts/'; // About a thousand, and their addresses have a version. So they aren't in FILES
const FILE_LIST = 'file-list.json'; // What a cache has, kept inside it

// The same test as in composeApp.js, which picks the build for this browser
const hasWasm = WebAssembly.validate(new Uint8Array([
  0, 97, 115, 109, 1, 0, 0, 0, 1, 8, 2, 95, 1, 120, 0, 96, 0, 0, 3, 3, 2, 1, 1, 10, 14, 2, 6, 0, 6, 64, 25, 11, 11, 5, 0, 208, 112, 26, 11,
  0, 45, 4, 110, 97, 109, 101, 1, 15, 2, 0, 5, 102, 117, 110, 99, 48, 1, 5, 102, 117, 110, 99, 49, 4, 8, 1, 0, 5, 116, 121, 112, 101, 48,
  10, 11, 1, 0, 1, 0, 6, 102, 105, 101, 108, 100, 48,
]));
const NEEDED = [/*shared*/].concat(hasWasm ? [/*wasm*/] : [/*js*/]);

const urlOf = (path) => new URL(path, self.registration.scope).href;

/** The path as in FILES, or null for anything that isn't in this version. */
function pathOf(url) {
  const { origin, pathname } = new URL(url);
  const scope = new URL(self.registration.scope);
  if (origin !== scope.origin || !pathname.startsWith(scope.pathname)) return null;
  const path = decodeURIComponent(pathname.slice(scope.pathname.length)) || 'index.html';
  return Object.hasOwn(FILES, path) || path.startsWith(FALLBACK_FONTS) ? path : null;
}

/** Fails for another version of the file, which can happen while a new version is being published. The browser tries again later. */
async function download(path) {
  const response = await fetch(new Request(urlOf(path), { cache: 'no-cache' }));
  if (!response.ok) throw new Error(`${path}: ${response.status}`);
  const content = await response.arrayBuffer();
  const digest = new Uint8Array(await crypto.subtle.digest('SHA-256', content));
  const hash = Array.from(digest.subarray(0, 8), (it) => it.toString(16).padStart(2, '0')).join('');
  if (Object.hasOwn(FILES, path) && hash !== FILES[path]) throw new Error(`${path} is from another version`);
  return new Response(content, { headers: { 'Content-Type': response.headers.get('Content-Type') || 'application/octet-stream' } });
}

async function install() {
  // From the version before this one: the files that didn't change, and which languages someone uses
  const older = [];
  for (const name of await caches.keys()) {
    if (!name.startsWith(APP_CACHES) || name === CACHE) continue;
    const cache = await caches.open(name);
    const list = await cache.match(urlOf(FILE_LIST));
    if (list) older.push({ cache, files: await list.json(), saved: await cache.keys() });
  }
  const used = new Set(older.flatMap(({ saved }) => saved.map((request) => pathOf(request.url))));
  const cache = await caches.open(CACHE);
  const store = async (path) => {
    if (await cache.match(urlOf(path))) return; // From an earlier try
    const same = older.find(({ files }) => files[path] === FILES[path]);
    await cache.put(urlOf(path), (same && (await same.cache.match(urlOf(path)))) || (await download(path)));
  };
  await Promise.all(NEEDED.map(store));
  // The game works without these
  await Promise.allSettled([...used].filter((path) => path && !NEEDED.includes(path)).map(store));
  await cache.put(urlOf(FILE_LIST), new Response(JSON.stringify(FILES), { headers: { 'Content-Type': 'application/json' } }));
}

self.addEventListener('install', (event) => {
  event.waitUntil((async () => {
    await install();
    // Over the first web version at once. Otherwise when no tab uses the old version any more, or when index.html asks for it
    if ((await caches.keys()).some((name) => name.startsWith(FIRST_WEB_VERSION))) await self.skipWaiting();
  })());
});

self.addEventListener('activate', (event) => {
  event.waitUntil((async () => {
    const names = await caches.keys();
    await Promise.all(names.filter((name) => name.startsWith(APP_CACHES) && name !== CACHE).map((name) => caches.delete(name)));
    await self.clients.claim();
  })());
});

self.addEventListener('message', (event) => {
  // A new version is ready, and nobody is playing in the old one yet
  if (event.data === 'use-new-version') event.waitUntil(self.skipWaiting());
  // The page of this version is open, so the first web version isn't needed for a game that was still going on
  if (event.data && event.data.loaded) {
    event.waitUntil((async () => {
      const names = await caches.keys();
      await Promise.all(names.filter((name) => name.startsWith(FIRST_WEB_VERSION)).map((name) => caches.delete(name)));
      // On a first visit the page loads its files before this is there, such as the fonts of its language
      await Promise.allSettled(event.data.loaded.filter(pathOf).map((url) => answer(new Request(url))));
    })());
  }
});

/** For a game in the first web version that is still going on. Its files aren't on the website any more. */
async function inFirstWebVersion(request) {
  const names = (await caches.keys()).filter((name) => name.startsWith(FIRST_WEB_VERSION));
  for (const name of names) {
    const saved = await (await caches.open(name)).match(request);
    if (saved) return saved;
  }
  return null;
}

async function answer(request) {
  const path = pathOf(request.url);
  if (!path) return (await inFirstWebVersion(request)) || fetch(request);
  const cache = await caches.open(CACHE);
  const saved = await cache.match(urlOf(path));
  if (saved) return saved;
  let response;
  try {
    response = await download(path);
  } catch {
    return fetch(request);
  }
  await cache.put(urlOf(path), response.clone()).catch(() => {}); // There may be no space left
  return response;
}

self.addEventListener('fetch', (event) => {
  const { request } = event;
  if (request.method !== 'GET' || new URL(request.url).origin !== location.origin) return; // Google Analytics is not ours to answer
  event.respondWith(answer(request));
});
