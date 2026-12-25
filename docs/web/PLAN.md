# King's Cup on the web: build plan

Written 25 December 2026 against the `redesign` branch. **W1 to W4 are built, on the `web` branch. W4 already replaces the handwritten version, so it includes the swap from W5. Nothing is published yet.**

**Goal:** the redesigned app runs in a browser from the same Kotlin code, and replaces the handwritten version at https://delacrixmorgan.github.io/kingscup-kmp/.

**Approach:** Compose Multiplatform, built twice: as Wasm for current browsers and as JavaScript for older ones. The page picks the right one by itself. It was going to be published beside the handwritten version first. Morgan chose to replace that one right away.

## Does it work? A trial says yes

Tried on a throwaway copy of the project, in one Chromium browser on a Mac. Not tried in Safari, in Firefox or on a phone.

| Tried | Result |
|---|---|
| Libraries | All of them have a web build at today's versions |
| Missing code | Only 15 declarations in 8 files need a web counterpart |
| Playing | The table, pulling a card, the deck list and the animated emoji work |
| Saving | An unfinished game is still there after a reload |
| JavaScript build | Shows the table and the same saved game |
| Shared tests | All 164 pass in a browser. The 3 in `PreferencesRepositoryTest` were left out, because one of them needs real files |
| Size of a first visit | About 5.3 MB compressed, plus 0.2 MB of fonts. Today's version is about 0.2 MB |
| Firebase Analytics | Builds for the web from the shared code, and adds under 0.02 MB. Google's own script comes on top, for visitors who say yes. Counting a real visit was not tried, because it needs your Firebase settings |

The trial also found these problems, and the phases below fix them:

| Problem | Fixed in |
|---|---|
| The release build runs out of memory with the 2 GB in `gradle.properties`. It works with 6 GB | W1 |
| `App()` calls Firebase when it opens, and the web version has no Firebase set up | W1, and W4 for the visitor count |
| `createDataStore` would save for one tab only, so closing it would lose the game | W1 |
| Thai, Japanese and Hebrew show empty boxes on the table | W2 |
| The browser's Back button leaves the game | W3 |
| Compose doesn't pass on the browser's Reduce Motion setting | W3 |
| No labels for screen readers were found in the page | W3 |

## The phases

| # | Phase | What you can do at the end | Size |
|---|---|---|---|
| W1 | [It runs](#phase-w1-it-runs) | Play in a browser on your computer, in English | Medium |
| W2 | [Languages](#phase-w2-languages) | Play in all 29 languages | Medium |
| W3 | [At home in a browser](#phase-w3-at-home-in-a-browser) | Play with a mouse, a keyboard or a screen reader | Medium to large |
| W4 | [Replaces the handwritten version](#phase-w4-replaces-the-handwritten-version) | **The new version is the web version**, installs and plays offline, and visits show up in Google Analytics | Large |
| W5 | [Real devices](#phase-w5-real-devices) | Know that it works on your friends' phones | Small |

**When to start:** after the redesign is released and merged. GitHub Pages only accepts deployments from `main`, and W1 changes shared code that the Android and iPhone release is being tested with. Work happens on its own `web` branch.

## Already decided

- Wasm first, with the JavaScript build for older browsers. Wasm needs Chrome 119, Firefox 120 or Safari 18.2.
- GitHub Pages, published by a GitHub Action that is started by hand, as today.
- A first visit of about 5.5 MB is fine, with a loading screen. Later visits come from the browser's cache.
- The web version counts visitors, with the same Firebase Analytics as the phone apps.
- Every visitor is asked once before being counted, wherever they are. Nothing is sent before a yes. People who say no, or don't answer, are missing from the numbers.
- The handwritten version goes away in W4. Its saved games and settings are not brought over, so everyone starts fresh.
- Each phase ends with Android and iOS still building and passing their tests.
- New code follows the same [architecture rules as the redesign](../redesign/PLAN.md#how-the-code-is-set-up).

---

## Phase W1: It runs

**Goal:** the game runs in a browser on your computer, and nothing changes on phones.

**Status:** built on 25 December 2026. One check is still open: whether the iOS release app reports to Firebase. That needs `Config.xcconfig` and `GoogleService-Info.plist`, which weren't on the computer.

How to play and test it is in the [README](README.md).

**Different from the plan below:** what only Android and iOS share is in `phoneMain` and `phoneTest`. `createDataStore` for files is there too, so the web can't use it by accident. If a browser doesn't let the game save, the game still works.

- Add `wasmJs` and `js` to `composeApp/build.gradle.kts`. Both share one `webMain` folder.
- Write the 15 web counterparts in `webMain`:

| File | On the web |
|---|---|
| `expect.kt` | `Platform.Web`, version from the build, no Rate us link, saving in the browser |
| `LocaleHelper.kt` | The browser's language. Choosing one in the app came in W2 |
| `Camera.kt`, `Fold.kt`, `ScreenCorners.kt` | No camera, no fold, square corners |
| `StatusBar.kt`, `StillEmoji.kt` | Nothing to hide, every emoji is known |
| `SettingsLinks.kt` | Opens links in the browser, copies text |

- Save in `localStorage`, which stays after the tab is closed. `createWithPath`, which the app uses now, picks `sessionStorage` on the web:

```kotlin
PreferenceDataStoreFactory.create(
    storage = WebLocalStorage(PreferencesSerializer, name),
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)
```

- Keep Firebase in `commonMain`. The library has a web build, so nothing moves. `logLocale` does nothing until analytics has started, which on the web is not before W4. Crash reports stay on phones only, because Crashlytics does nothing on the web.
- Add the start of the web app, `main.kt` with `ComposeViewport`, and a simple `index.html`.
- Give the Kotlin compiler 6 GB in `gradle.properties`.
- Move `damagedFileStartsAgainInsteadOfCrashing` out of the shared tests to Android and iOS, and write the same test for `localStorage`.
- Commit the new `kotlin-js-store` folder, so every build uses the same JavaScript packages. After a library changes, run `kotlinUpgradeYarnLock` and `kotlinWasmUpgradeYarnLock`, or the build stops.

**Check:** a whole game, an edited card and an own deck, each still there after closing the tab. Shared tests pass on Android, iOS and in a browser. Release builds of both apps still report to Firebase.

**Mostly touches:** `composeApp/build.gradle.kts`, `gradle.properties`, new `webMain/`, `Analytics.kt`.

## Phase W2: Languages

**Goal:** all 29 languages look right from the first moment, also without a connection.

**Status:** built on 25 December 2026. All 29 languages were checked in Chromium on a Mac, in pictures of the table, a card, the deck list, editing a card and settings. Not tried in Safari, in Firefox or on a phone. Opening the website itself without a connection came in W4. The iPhone app wasn't built in Xcode, because `Config.xcconfig` wasn't on the computer. Its shared code builds and passes its tests.

**Different from the plan below:**

- The Lato with more letters is Lato 2, from the npm package `lato-font`. It also has Greek, Russian and Ukrainian, so those three only need a Noto font for headings.
- Every font is cut down to the characters in `strings.xml`, not only Chinese, Japanese and Korean. A language needs between 45 and 205 KB of its own. The build stops when a letter or emoji in the texts has no font.
- Emoji have their own small font, `composeApp/webFonts/emoji.woff2`. The tool in the build loses their colours, so this one is made by hand. After adding an emoji to the app, run `uv run composeApp/webFonts/emoji.py`.
- The fonts for other alphabets are taller than League Spartan. `WebFonts.kt` gives headings more line height in those languages, or marks above and below the letters are cut off. Phones keep the line heights they had.
- The first build downloads about 1,060 fonts, from Google's GitHub and from Google Fonts: the Noto fonts in `composeApp/webFonts/sources.txt`, and the copy of Compose's own list (25 MB) for what people type. Visitors only download the few they need, from our own site.
- After changing the npm packages for the fonts, run `kotlinUpgradeYarnLock`.

**Why it goes wrong:** the app's fonts, Lato and League Spartan, lack the letters of several languages. Phones fill those in by themselves, a browser doesn't. Compose downloads a font from Google when letters are missing, but it only asks when *new* ones turn up. In the trial the table was drawn too early, and stayed empty until the deck list opened.

Compared letter by letter with `strings.xml`, 17 of the 29 languages miss something:

| Languages | What is missing | Fix |
|---|---|---|
| Croatian, Czech, Hungarian, Romanian, Slovak, Turkish, Vietnamese | 2 to 8 accented letters in Lato, and 45 for Vietnamese. League Spartan has them all | A Lato with more letters. If it still lacks some, a Noto font for the rest |
| Chinese, Farsi, Greek, Hebrew, Japanese, Korean, Lao, Russian, Thai, Ukrainian | Their whole alphabet, in both fonts | A Noto font for each alphabet |

- Add those fonts to the website.
- Load only the chosen language's font, with `FontFamily.Resolver.preload()`, before the table appears.
- Chinese, Japanese and Korean fonts are several MB. Cut them down to the characters in `strings.xml`, with a script that runs in the build.
- What people type themselves can still need other letters or emoji. Leave Compose's own download on for those, but point `fontFallbackUrl` to a copy on our own site. By default it contacts Google, and nothing may be sent there before a yes.
- Make Select language work in the app, and remember the choice.

**Check:** a picture of the table, a card, the deck list and settings in every language. No empty boxes, and Hebrew and Farsi run from right to left.

**Mostly touches:** `webMain/`, `theme/`, `LocaleHelper.web.kt`.

## Phase W3: At home in a browser

**Goal:** it feels like a good website, not a phone app in a window.

**Status:** built on 25 December 2026. Pulling a card, editing it with the on-screen keyboard and going back were tried in Safari on an iPhone simulator with iOS 27.2 and in Chrome on an Android emulator. The keyboard, Reduce Motion and big windows up to 2560 × 1200 were tried in Chromium on a Mac. In Safari 27.3.1 on a Mac the game starts and draws, but it wasn't played there. All tests pass on Android, iOS and in both web builds.

Still open, because they need a person or a real device:

- Firefox
- Listening with VoiceOver and TalkBack. The labels were only read from the page
- Smoothness on an older phone

**Different from the plan below:**

- **Safari 27.2 showed an empty page,** and so does every browser on an iPhone with iOS 27.2. It is [a mistake in Safari itself](https://bugs.webkit.org/show_bug.cgi?id=329421), which hits every app made with Compose for the web. Safari 27.3.1 on the Mac doesn't have it. A small script in `index.html` works around it, and can go once hardly anyone has 27.2 any more.
- Settings only links to Google Play. The iPhone app has no App Store address yet, `APP_STORE_ID` in `expect.ios.kt` is empty. Its link can join once it does.
- The labels for screen readers were there all along, but Compose keeps them in a closed-off part of the page where the trial didn't look. What was missing or read twice is fixed.
- Compose gives screen readers the wrong place for anything that is drawn scaled: the middle of the table, an open card, and sheets while they move. Swiping from one thing to the next, reading and pressing work. Exploring by touch, and the frame around what is being read, are a bit off. That needs a fix in Compose.
- Big windows needed no new look.
- Space also puts a card away and starts the next game, so a whole game can be played with it.

- A loading screen in `index.html` with the crown and cup, which shows straight away. The small icons load with it, as they now appear a moment later than the table.
- The browser's Back button closes an open card or panel first. Leaving the game is the last step.
- Keyboard: Space pulls a card, as in today's version. Escape closes, Tab reaches every button.
- Reduce Motion follows the browser's `prefers-reduced-motion`, through `ReducedMotion.kt`.
- Screen readers: Compose should offer labels, but the trial found none. Test with VoiceOver and TalkBack first, then fix what is missing.
- Phones: keep clear of the notch with `enableBrowserWindowInsets`, and try the edit screen with the on-screen keyboard.
- Big windows: check the table and panels at 1440 × 900 and wider. Anything that needs a new look goes to you as a picture first.
- Settings: Play on the web makes no sense here. Replace it with links to the app stores.

**Check:** Chrome, Safari and Firefox on a computer, Safari on an iPhone and Chrome on an Android phone. Smoothness on an older phone, since 56 cards are drawn at once.

**Mostly touches:** `webMain/`, `ReducedMotion.kt`, `ui/table/`, `ui/settings/Settings.kt`.

## Phase W4: Replaces the handwritten version

**Goal:** the new version is at `/kingscup-kmp/`, does everything the handwritten one did, and counts visits of people who agree.

**Status:** built on 25 December 2026, not published. The handwritten version in `web/` is removed. Its last commit is `203da9b`. **Counting is off until the settings of the Firebase web app are filled in.**

Checked in Chromium on a Mac, at the real address but with a server on the computer:

- With no answer or a no, the browser contacts nobody but the website. With a yes, Firebase and Google's script are asked for, without permission for ads. **Google's answers were made up for this,** so a visit hasn't been seen in Google Analytics yet.
- Switching it off in Settings deletes the cookies, and the next visit contacts nobody. With Google blocked, the game still works.
- The question fits in all 29 languages on a small phone, and on wide and low screens. The translations are AI drafts, see [the list for translators](../redesign/translations/README.md).
- The game opens and a card can be pulled without a connection.
- The handwritten version turned into the new one after opening it again, and its saved game was deleted. A newer version of the new one took over in the same way, and only downloaded the file that changed.

Not checked: Safari, Firefox, a real phone, installing it, and the workflow on GitHub.

How to run it, publish it, go back and turn on counting is in the [README](README.md).

**Different from the first plan:**

- There is no `/next/`. Morgan chose to replace the handwritten version at once, so what W5 had for the swap is part of this.
- `buildWebsite` puts the website together and writes the list of files in `sw.js`. The workflow runs that and the tests, and publishes `composeApp/build/website`.
- An open tab with the handwritten version can finish its game. The next time it opens, the new version is there.
- A new version waits until the game is opened again, because it can't be mixed with the old one during a game.
- The question sits below the table, which gets a bit lower until someone answers. It hides while the keyboard is open.
- Turning the switch off also deletes what Google Analytics and Firebase keep in the browser.
- GoatCounter, which counted visits to the handwritten version without asking, is gone with it.
- GitHub Pages sends Wasm files compressed. That was checked on another website there.
- What the handwritten version had and the app doesn't: its own text size setting, and a button in Settings to install it. Browsers have both themselves.

### Counting visitors

- **Ask first.** One short question with No and Yes, which look the same. It never blocks the game. A switch in Settings changes the answer later.
- **Nothing before a yes.** Firebase starts, and loads Google's script, only after the visitor agrees. A no, or no answer, sends nothing to Google.
- **What is counted:** visits, plus the app language and device language that the phone apps already send. No ads, and no card texts or player names.
- **Only the published site counts.** Playing on your own computer is left out.
- **It may fail quietly.** The game works the same with an ad blocker or without a connection.

**Your part:**

1. Merge `web` into `main`, once the redesign is released. GitHub Pages only accepts deployments from there.
2. Read the new part of `PRIVACY_POLICY.md`. The website links to the one on `main`.
3. Add the web app in Firebase and fill in its settings, see [the README](README.md#turn-on-counting-visits). This can also come after publishing.
4. Start the Action.

**Mostly touches:** `.github/workflows/pages.yml`, `composeApp/build.gradle.kts`, `webMain/`, `Analytics.kt`, `ui/settings/`, `PRIVACY_POLICY.md`.

## Phase W5: Real devices

**Goal:** know that the published version works for everyone. The swap was going to wait for this list, so it is best to go through it soon after publishing, or before with a phone on the same network.

- [ ] It plays a whole game in Chrome, Safari and Firefox, on a computer and on a phone
- [ ] All 29 languages look right on a phone
- [ ] It installs as an app and plays without a connection
- [ ] An installed handwritten version turns into the new one by itself
- [ ] A screen reader can play a game
- [ ] Visits show up in Google Analytics as web, next to Android and iOS, and only from people who said yes
- [ ] It is smooth on an older phone
- [ ] You and a few friends prefer it

**If something is wrong:** [go back](README.md#publish-it) to the handwritten version, and publish the new one again when it is fixed.

---

## Main risks

| Risk | How the plan handles it |
|---|---|
| The first visit is slow on a phone connection | Loading screen in W3, real phones before you publish. The last commit with the handwritten version can be published again |
| Compose for the web is still in beta | The handwritten version is one run of the Action away, see [going back](README.md#publish-it) |
| Animation stutters in phone browsers | Tried on an older phone in W3, before anything is public |
| The web work breaks the phone apps | Firebase stays where it is. Every phase ends with both apps tested |
| Visitor numbers look too low | Expected: people who say no and people with an ad blocker are missing. Use them to compare weeks, not as a total |
| AGP 10 no longer allows Android and shared code in one module | Not needed for the web. Splitting `composeApp` is a job of its own, before moving to AGP 10 |

## Sources

- [Firebase Analytics on the web](https://firebase.google.com/docs/analytics/web/get-started)
- [Google's consent policy for Europe and the UK](https://www.google.com/about/company/user-consent-policy/)
- [What Google receives before and after consent](https://developers.google.com/tag-platform/security/concepts/consent-mode)
- [Browsers that support Wasm](https://kotlinlang.org/docs/wasm-faq.html)
- [Compose Multiplatform's supported platforms](https://kotlinlang.org/docs/multiplatform/supported-platforms.html)
- [Fonts and other resources on the web](https://kotlinlang.org/docs/multiplatform/compose-web-resources.html)
- [DataStore releases, with web storage in 1.3.0](https://developer.android.com/jetpack/androidx/releases/datastore)
- [Splitting the Android app for AGP 9 and later](https://kotlinlang.org/docs/multiplatform/multiplatform-project-agp-9-migration.html)
