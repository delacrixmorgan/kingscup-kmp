// Converts the app's Compose string resources into the JSON files the web app loads.
// Run from the repo root after the app's translations change:
//   node web/tools/build-i18n.mjs
import { readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const resources = join(here, '../../composeApp/src/commonMain/composeResources');
const out = join(here, '../i18n');

// Android resource folder suffix -> BCP 47 tag used by the web app.
const folderToTag = { '': 'en', 'pt-rBR': 'pt-BR', kr: 'ko' };
const keep = /^(app_name|rules_|board_|card_|setup_|support_|appInfo_sourceCode)/;

const unescape = (s) => s
  .replace(/\\n/g, '\n')
  .replace(/\\(['"@?])/g, '$1')
  .replace(/&lt;/g, '<').replace(/&gt;/g, '>')
  .replace(/&quot;/g, '"').replace(/&apos;/g, "'")
  .replace(/&amp;/g, '&')
  .trim();

const webStrings = JSON.parse(readFileSync(join(here, 'web-strings.json'), 'utf8'));
const tags = [];

for (const dir of readdirSync(resources).filter((d) => /^values(-|$)/.test(d)).sort()) {
  const suffix = dir.replace(/^values-?/, '');
  const tag = folderToTag[suffix] ?? suffix;
  const xml = readFileSync(join(resources, dir, 'strings.xml'), 'utf8');
  const strings = {};
  for (const [, name, value] of xml.matchAll(/<string name="([^"]+)"[^>]*>([\s\S]*?)<\/string>/g)) {
    if (keep.test(name) && value.trim()) strings[name] = unescape(value);
  }
  if (tag === 'en') Object.assign(strings, webStrings);
  const sorted = Object.fromEntries(Object.keys(strings).sort().map((k) => [k, strings[k]]));
  writeFileSync(join(out, `${tag}.json`), JSON.stringify(sorted) + '\n');
  tags.push(tag);
}

console.log(`Wrote ${tags.length} languages: ${tags.join(', ')}`);
