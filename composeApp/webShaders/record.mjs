// Plays the website in Chrome and writes down every shader it needs, for the page to compile in advance. See index.html.
//
// Run it again after an update of Compose or a change in what the cards look like. A list that is out of date does no harm, but new
// cards get stuck for a moment while they open.
//
// ./gradlew :composeApp:buildWebsite && CHROME_BIN=<path to Chrome> node composeApp/webShaders/record.mjs
import { spawn } from 'node:child_process'
import { mkdtemp, readFile, rm, writeFile } from 'node:fs/promises'
import { createServer } from 'node:http'
import { tmpdir } from 'node:os'
import { extname, join, normalize } from 'node:path'
import { fileURLToPath } from 'node:url'

const website = fileURLToPath(new URL('../build/website', import.meta.url))
const output = fileURLToPath(new URL('../src/webMain/resources/shaders.json', import.meta.url))
const chromePath = process.env.CHROME_BIN || '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'

// Different cards come in a different order, and the size of the screen changes some of the shaders
const games = [
  { seed: 1, width: 1280, height: 800, density: 2 },
  { seed: 2, width: 1440, height: 900, density: 1 },
  { seed: 3, width: 390, height: 844, density: 3 },
  { seed: 4, width: 820, height: 1180, density: 2 },
]
const CARDS = 56

const types = { '.html': 'text/html', '.js': 'text/javascript', '.mjs': 'text/javascript', '.json': 'application/json', '.wasm': 'application/wasm' }
const server = createServer(async (request, response) => {
  const { pathname } = new URL(request.url, 'http://localhost')
  const path = pathname === '/' ? '/index.html' : normalize(decodeURIComponent(pathname))
  try {
    // Without the old list, or it would be recorded again
    if (path === '/shaders.json' || path === '/sw.js') throw new Error('Not for a recording')
    const content = await readFile(join(website, path))
    response.writeHead(200, { 'Content-Type': types[extname(path)] || 'application/octet-stream' }).end(content)
  } catch {
    response.writeHead(404).end()
  }
})
await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve))
const address = `http://localhost:${server.address().port}/`

/** Runs in the page, before the game. */
function listen(seed) {
  Math.random = () => (seed = (seed * 1103515245 + 12345) & 0x7fffffff) / 0x7fffffff
  window.recorded = []
  const gl = WebGL2RenderingContext.prototype
  const texts = new WeakMap(), shaders = new WeakMap(), attributes = new WeakMap()
  const before = (name, action) => {
    const original = gl[name]
    gl[name] = function (...values) { action(...values); return original.apply(this, values) }
  }
  before('shaderSource', (shader, text) => texts.set(shader, text))
  before('attachShader', (program, shader) => shaders.set(program, [...(shaders.get(program) ?? []), texts.get(shader)]))
  before('bindAttribLocation', (program, index, name) => {
    attributes.set(program, [...(attributes.get(program) ?? []), [index, name]])
  })
  before('linkProgram', (program) => {
    const [first, second] = shaders.get(program)
    const [vertex, fragment] = first.includes('gl_Position') ? [first, second] : [second, first]
    window.recorded.push({ vertex, fragment, attributes: attributes.get(program) ?? [] })
  })
}

const sleep = (millis) => new Promise((resolve) => setTimeout(resolve, millis))

async function play({ seed, width, height, density }) {
  const profile = await mkdtemp(join(tmpdir(), 'kingscup-shaders-'))
  const chrome = spawn(chromePath, [
    '--headless=new', '--remote-debugging-port=0', `--user-data-dir=${profile}`, '--no-first-run', '--enable-gpu', 'about:blank',
  ], { stdio: ['ignore', 'ignore', 'pipe'] })
  try {
    const port = await new Promise((resolve, reject) => {
      chrome.on('error', reject)
      chrome.on('exit', () => reject(new Error("Chrome didn't start")))
      chrome.stderr.on('data', (text) => { const found = /ws:\/\/[^:]+:(\d+)/.exec(text); if (found) resolve(found[1]) })
    })
    const page = (await (await fetch(`http://127.0.0.1:${port}/json`)).json()).find((it) => it.type === 'page')
    const socket = new WebSocket(page.webSocketDebuggerUrl)
    await new Promise((resolve, reject) => { socket.onopen = resolve; socket.onerror = reject })
    const answers = new Map()
    let lastId = 0
    socket.onmessage = ({ data }) => { const { id, result } = JSON.parse(data); answers.get(id)?.(result); answers.delete(id) }
    const send = (method, params = {}) => new Promise((resolve) => { answers.set(++lastId, resolve); socket.send(JSON.stringify({ id: lastId, method, params })) })
    const read = async (expression) => (await send('Runtime.evaluate', { expression, returnByValue: true })).result?.value
    const pressSpace = async () => {
      for (const type of ['rawKeyDown', 'keyUp']) await send('Input.dispatchKeyEvent', { type, key: ' ', code: 'Space', windowsVirtualKeyCode: 32 })
    }

    await send('Page.enable')
    await send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: density, mobile: false })
    await send('Page.addScriptToEvaluateOnNewDocument', { source: `(${listen})(${seed})` })
    const { errorText } = await send('Page.navigate', { url: address })
    if (errorText) throw new Error(`The website didn't open: ${errorText}`)
    for (let tries = 0; !(await read("!!document.getElementById('app') && !document.getElementById('loading')")); tries++) {
      if (tries > 300) throw new Error("The game didn't load")
      await sleep(100)
    }
    await sleep(500)
    for (let card = 0; card < CARDS; card++) {
      await pressSpace() // Pulls a card
      await sleep(600)
      await pressSpace() // Puts it away
      await sleep(400)
    }
    await sleep(2_000) // The last King, if it was there
    return await read('window.recorded')
  } finally {
    chrome.removeAllListeners('exit')
    const gone = new Promise((resolve) => chrome.once('exit', resolve))
    if (chrome.kill()) await gone
    await rm(profile, { recursive: true, force: true, maxRetries: 5 })
  }
}

try {
  const recorded = (await Promise.all(games.map(play))).flat()
  const unique = (values) => [...new Set(values)].sort()
  const vertex = unique(recorded.map((it) => it.vertex))
  const fragment = unique(recorded.map((it) => it.fragment))
  // Many programs share one of their two shaders, so those are only in the file once
  const programs = unique(recorded.map((it) => JSON.stringify([vertex.indexOf(it.vertex), fragment.indexOf(it.fragment), it.attributes])))
  if (programs.length < 50) throw new Error(`Only found ${programs.length}, so the cards probably didn't open`)
  await writeFile(output, `{"vertex":${lines(vertex)},\n"fragment":${lines(fragment)},\n"programs":[\n${programs.join(',\n')}\n]}\n`)
  console.log(`${programs.length} programs from ${vertex.length} vertex and ${fragment.length} fragment shaders`)
} finally {
  server.close()
}

function lines(texts) {
  return `[\n${texts.map((it) => JSON.stringify(it)).join(',\n')}\n]`
}
