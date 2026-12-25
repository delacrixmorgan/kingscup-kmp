// Cuts the fonts for the website down to the letters each language needs, because the complete ones are up to 17 MB.
// Runs in the build, so a new line in a strings.xml brings its letters along. See WebFonts.kt for how they are used.
//
// node subset.mjs <folder with node_modules> <folder with the downloaded fonts> <src/commonMain> <output folder>
import { copyFile, mkdir, readdir, readFile, rm, writeFile } from 'node:fs/promises'
import { createRequire } from 'node:module'
import { join } from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'

const [modules, sources, commonMain, output] = process.argv.slice(2)
const resources = join(commonMain, 'composeResources')
const readKotlin = async (path) => unescape(await readFile(join(commonMain, 'kotlin/com/delacrixmorgan/kingscup', path), 'utf8'))
const require = createRequire(join(modules, 'node_modules', 'index.js'))
const fontverter = require('fontverter')
const subsetFont = require('subset-font')
const harfbuzz = await import(pathToFileURL(join(modules, 'node_modules/harfbuzzjs/dist/index.mjs')).href)

// What \uD83C means in Kotlin and in strings.xml. Emoji are written as two of them
const unescape = (text) => text.replace(/\\u([0-9a-fA-F]{4})/g, (_, code) => String.fromCharCode(parseInt(code, 16)))

const range = (from, to = from) => Array.from({ length: to - from + 1 }, (_, i) => String.fromCodePoint(from + i)).join('')

const spaces = range(0x20) + range(0xA0)
const latin = range(0x20, 0x7E) + range(0xA0, 0xFF) + range(0x2010, 0x2026) + range(0x20AC)
const greek = range(0x370, 0x3FF)
const cyrillic = range(0x400, 0x45F) + range(0x490, 0x491)
const joiners = range(0x200B, 0x200F) // Invisible, but they change how the letters beside them look

// Everything Lato has for languages with these alphabets, so what people type looks right as well
const lato = range(0x20, 0x36F) + greek + cyrillic + range(0x1E00, 0x1EFF) + range(0x2000, 0x206F) + range(0x20A0, 0x20BF) + range(0x2100, 0x2122) + range(0x2212)

// Lato has the letters of the other languages. League Spartan, for the headings, only has Latin ones.
// WebFonts.kt has the same lists.
// The alphabets are complete. Chinese, Japanese and Korean have too many characters for that, so those get the ones in the texts.
const languages = {
  el: { font: 'NotoSans', letters: greek, isBodyInLato: true },
  ru: { font: 'NotoSans', letters: cyrillic, isBodyInLato: true },
  uk: { font: 'NotoSans', letters: cyrillic, isBodyInLato: true },
  // This font leaves room for scripts that are much taller than Farsi, which would make every line twice as high
  fa: { font: 'NotoSansArabic', letters: range(0x600, 0x6FF) + joiners, height: { above: 1.05, below: 0.5 } },
  he: { font: 'NotoSansHebrew', letters: range(0x590, 0x5FF) + joiners },
  lo: { font: 'NotoSansLao', letters: range(0xE80, 0xEFF) + joiners },
  th: { font: 'NotoSansThai', letters: range(0xE00, 0xE7F) + joiners },
  ja: { font: 'NotoSansJP', letters: range(0x3001, 0x30FF) },
  ko: { font: 'NotoSansKR', letters: range(0x3001, 0x3003) + range(0x3008, 0x3011) },
  zh: { font: 'NotoSansSC', letters: range(0x3001, 0x3003) + range(0x3008, 0x3011) + range(0xFF01, 0xFF5E) },
}

// Without what decides how letters join and where accents go, some of these languages can't be read.
// Leaves out what the app never asks for, such as vertical text, which would bring many more characters along.
const keepFeatures = [
  'abvm', 'blwm', 'calt', 'ccmp', 'clig', 'curs', 'dist', 'fina', 'init', 'isol', 'kern', 'liga', 'ljmo', 'locl', 'mark', 'medi', 'mkmk', 'mset',
  'rclt', 'rlig', 'tjmo', 'vjmo',
]

const isEmoji = (character) => /\p{Extended_Pictographic}|\p{Emoji_Modifier}|\uFE0F/u.test(character) && character > range(0x2122)
const isFlagLetter = (character) => /\p{Regional_Indicator}/u.test(character)
const unique = (text) => [...new Set(text)].filter((it) => !isEmoji(it) && it >= ' ').join('')

async function textsIn(folder) {
  const xml = await readFile(join(resources, folder, 'strings.xml'), 'utf8')
  return unescape(xml.replace(/<!--[\s\S]*?-->/g, ''))
    .replace(/&#(x?)([0-9a-fA-F]+);/g, (_, hex, code) => String.fromCodePoint(parseInt(code, hex ? 16 : 10)))
}

function lettersIn(font) {
  const face = new harfbuzz.Face(new harfbuzz.Blob(font), 0)
  return new Set([...face.collectUnicodes()].map((it) => String.fromCodePoint(it)))
}

// Changes how much room a font asks for above and below the baseline, as a part of its size
function setHeight(font, { above, below }) {
  const tables = Object.fromEntries(
    Array.from({ length: font.readUInt16BE(4) }, (_, i) => 12 + i * 16).map((at) => [font.toString('latin1', at, at + 4), font.readUInt32BE(at + 8)]),
  )
  const unitsPerEm = font.readUInt16BE(tables.head + 18)
  const [ascent, descent] = [Math.round(above * unitsPerEm), Math.round(below * unitsPerEm)]
  for (const at of [tables.hhea + 4, tables['OS/2'] + 68]) {
    font.writeInt16BE(ascent, at)
    font.writeInt16BE(-descent, at + 2)
    font.writeInt16BE(0, at + 4)
  }
  font.writeUInt16BE(ascent, tables['OS/2'] + 74)
  font.writeUInt16BE(descent, tables['OS/2'] + 76)
}

async function save(name, font, letters, weight, height) {
  // Every font has its own axes, and all of them have to be fixed to get a font with one weight
  const variationAxes = weight && (font.name.includes('wdth') ? { wght: weight, wdth: 100 } : { wght: weight })
  const preserveNameIds = [13, 14] // The licence, which has to stay with the font
  const cut = await subsetFont(font.data, letters, { targetFormat: 'truetype', noHinting: true, keepFeatures, preserveNameIds, variationAxes })
  if (height) setHeight(cut, height)
  const subset = await fontverter.convert(cut, 'woff2')
  await writeFile(join(output, `${name}.woff2`), subset)
  return subset.length
}

const load = async (path) => ({ name: path, data: await readFile(path) })
const noto = async (name) => {
  const axes = ['NotoSansJP', 'NotoSansKR', 'NotoSansSC'].includes(name) ? '[wght]' : '[wdth,wght]'
  return load(join(sources, `${name}${axes}.ttf`))
}

await rm(output, { recursive: true, force: true })
await mkdir(output, { recursive: true })

const latoRegular = await load(join(modules, 'node_modules/lato-font/fonts/lato-normal/lato-normal.woff2'))
const latoBold = await load(join(modules, 'node_modules/lato-font/fonts/lato-bold/lato-bold.woff2'))
const inLeagueSpartan = lettersIn(await readFile(join(resources, 'font/league_spartan_black.ttf')))

// The list of languages shows all of them at once, whichever one the app is in
const kotlin = await readKotlin('data/preferences/model/LocalePreference.kt')
const names = Object.fromEntries([...kotlin.matchAll(/code = "([^"]*)"[^)]*?localisedName = "([^"]*)"/g)].map(([, code, name]) => [code, name]))
const allNames = [...kotlin.matchAll(/(?:localisedName|contributorName) = "([^"]*)"/g)].map((it) => it[1]).join('')

// A letter that no font has would show as an empty box
const checked = new Set()
async function check(folder, ...fonts) {
  checked.add(folder)
  const missing = [...unique(await textsIn(folder))].filter((it) => !fonts.some((font) => font.has(it)))
  if (missing.length > 0) throw new Error(`No font for these letters of ${folder}: ${missing.join(' ')}. Add one here and in WebFonts.kt`)
}

const sizes = {}
sizes.lato_regular = await save('lato_regular', latoRegular, lato)
sizes.lato_bold = await save('lato_bold', latoBold, lato)
sizes.names_lato = await save('names_lato', latoBold, unique(allNames).replace(/[\0-\u00FF]/g, ''))

for (const [language, { font: fontName, letters, height, isBodyInLato }] of Object.entries(languages)) {
  const font = await noto(fontName)
  const inFont = lettersIn(font.data)
  const folder = `values-${language}`
  const inTexts = await textsIn(folder)
  const own = unique(letters + inTexts)
  await check(folder, inFont, inLeagueSpartan)

  // Without what League Spartan has, so numbers and Latin names in a heading still look like those in other languages
  const inHeadings = [...own].filter((it) => !inLeagueSpartan.has(it)).join('') + spaces
  sizes[`${language}_black`] = await save(`${language}_black`, font, inHeadings, 900, height)
  if (isBodyInLato) continue
  sizes[`${language}_regular`] = await save(`${language}_regular`, font, own + latin + allNames, 400, height)
  sizes[`${language}_bold`] = await save(`${language}_bold`, font, own + latin + allNames, 700, height)

  sizes[`names_${language}`] = await save(`names_${language}`, font, names[language], 700, height)
}

// The other languages, which only have Latin letters
const inLato = lettersIn(await subsetFont(latoBold.data, lato, { targetFormat: 'truetype' }))
for (const folder of await readdir(resources, { withFileTypes: true })) {
  // Not values-iw and values-in, which are links
  if (folder.isDirectory() && folder.name.startsWith('values') && !checked.has(folder.name)) await check(folder.name, inLato)
}

// Ready-made, see emoji.py
const emojiFont = fileURLToPath(new URL('emoji.woff2', import.meta.url))
const withEmoji = ['ui/component/AnimatedEmoji.kt', 'ui/decks/EditedRule.kt', 'data/card/model/Card.kt'].map(readKotlin)
const emoji = [...new Set((await Promise.all([textsIn('values'), ...withEmoji])).join('') + kotlin)].filter((it) => isEmoji(it) || isFlagLetter(it))
const inEmojiFont = lettersIn(await fontverter.convert(await readFile(emojiFont), 'truetype'))
const newEmoji = emoji.filter((it) => !inEmojiFont.has(it) && it !== '\uFE0F')
if (newEmoji.length > 0) throw new Error(`Run emoji.py first, because emoji.woff2 doesn't have ${newEmoji.join(' ')}`)
await copyFile(emojiFont, join(output, 'emoji.woff2'))
sizes.emoji = (await readFile(emojiFont)).length

for (const [name, size] of Object.entries(sizes)) console.log(`${name.padEnd(14)} ${(size / 1024).toFixed(0).padStart(4)} KB`)
