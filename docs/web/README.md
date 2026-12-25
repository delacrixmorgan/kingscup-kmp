# King's Cup on the web

The website at https://delacrixmorgan.github.io/kingscup-kmp/ is the same Kotlin app as on phones, built with Compose Multiplatform. It is built twice, as Wasm for current browsers and as JavaScript for older ones, and the page picks the right one by itself. How it came to be is in [PLAN.md](PLAN.md).

## Play it on your computer

```bash
./gradlew :composeApp:buildWebsite
```

```bash
python3 -m http.server 8137 --directory composeApp/build/website
```

Then open http://localhost:8137. Visits are never counted there, and nobody is asked.

The page keeps itself in the browser to work without a connection. After building again, reload it twice to see the new version: once to fetch it, and once to use it.

## Test it

```bash
./gradlew :composeApp:wasmJsBrowserTest :composeApp:jsBrowserTest
```

This needs Chrome, or the path to a Chromium in `CHROME_BIN`.

## Publish it

**Actions → Deploy web to GitHub Pages → Run workflow**, on `main`. It runs the tests, builds the website and publishes it. Pushing to `main` does **not** publish anything.

There is no version to raise. The build puts a list of all files in `sw.js`, and browsers get what changed. People who have the game open get the new version the next time they open it.

**To go back to the handwritten version**, bring back its files, commit them on `main` and run the workflow. People who already have the new version get the old one back by themselves.

```bash
git checkout 203da9b -- web .github/workflows/pages.yml
```

## Turn on counting visits

Until this is done, nobody is asked and nothing is counted.

1. In the [Firebase console](https://console.firebase.google.com/), open the project of the phone apps. Under **Project settings → Your apps**, choose **Add app → Web**. Leave Firebase Hosting off.
2. Copy `apiKey`, `appId` and `projectId` from the block it shows into [FirebaseWebApp.kt](../../composeApp/src/webMain/kotlin/com/delacrixmorgan/kingscup/visits/FirebaseWebApp.kt). They aren't secret, because every visitor's browser gets them. GitHub may still send you a warning about the key.
3. In Google Analytics, open **Admin → Data streams**, choose the new web stream and turn **Enhanced measurement** off. Otherwise it also counts opened cards as pages and records clicks on links, and the privacy policy doesn't mention that.
4. Publish the website, say yes to the question, and look for your visit under **Reports → Realtime**.

Only https://delacrixmorgan.github.io counts, and only for people who said yes.

## Where things are

| Path | What it is |
|---|---|
| `composeApp/src/webMain/kotlin/` | What only the web version needs: saving, languages and fonts, the Back button, the question about visits |
| `composeApp/src/webMain/resources/index.html` | The page: loading screen, title and description, and the text for search engines |
| `composeApp/src/webMain/resources/sw.js` | Keeps the game in the browser, so it plays without a connection |
| `composeApp/src/webMain/resources/manifest.webmanifest` | Name, icons and pictures for installing it as an app |
| `composeApp/webFonts/` | Cuts the fonts down to the letters of each language |
| `composeApp/build/website/` | The finished website, after `buildWebsite` |
