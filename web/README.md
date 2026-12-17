# King's Cup for the web

![Desktop](/screenshots/web_1_desktop.png?raw=true "Desktop")

## Overview

No app? No problem. Open a browser, gather around with your pints and let's go for a round of King's Cup. Beverages still not included!

## Description

The same King's Cup 👑 you know and love, now as a single web page. Plain HTML, CSS and JavaScript, **NO** build step, and nothing shared with the Kotlin Multiplatform app.

__a) A Whole Table on Your Desktop__ 🖥️

On a big screen (900 × 560 and up) the cards swirl in a ring around the King's Cup, just like a real game night. Click any card you like, or press Space and let fate decide. Jokers stick their house rules onto the table as tilted notes, so nobody can pretend they forgot.

The card chart and how to play sit in the bottom corners. Tap the chart to open every rule, with the last drawn card marked. Below 1100 × 900 (or a bit bigger with a larger text size), how to play folds down to its title to make room.

__b) One Deck in Your Pocket__ 📱

On your phone it's one deck and one big "Draw a card" button. Swipe the card away when you're done and pass it on.

__c) Picks Up Where You Left Off__ 💾

Settings, the rules and "new game" pop open as overlays. Your progress and settings are saved in the browser, so a refresh **WON'T** save anyone from the King's Cup.

Squinting at the screen after a few rounds? **Settings → Accessibility → Text size** makes every word bigger, in four steps.

__d) Every Language the App Speaks__ 🌏

All the translations from the community come along for the ride, straight from the app's strings.

__e) Right on Your Home Screen__ 📲

Install it like an app: **Settings → Install King's Cup**. Chrome and Edge ask right away; on an iPhone or iPad it's **Share → Add to Home Screen**, and on a Mac in Safari it's **File → Add to Dock**. It opens full screen and, after the first visit, plays without a connection, so a dead bar Wi-Fi **WON'T** end the round.

## Screenshots

![Desktop Card](/screenshots/web_2_desktop_card.png?raw=true "Desktop Card")

<p>
  <img src="/screenshots/web_3_mobile.png?raw=true" alt="Mobile" title="Mobile" width="300">
  <img src="/screenshots/web_4_mobile_card.png?raw=true" alt="Mobile Card" title="Mobile Card" width="300">
</p>

## Run it locally

ES modules and the service worker need a web server, so opening `index.html` straight from disk **WON'T** work:

```sh
python3 -m http.server 8080 --directory web
# then open http://localhost:8080
```

## Deploy

`.github/workflows/pages.yml` publishes this folder when you run it by hand: **Actions → Deploy web to GitHub Pages → Run workflow**, on `main`. Pushing to `main` does **NOT** deploy anything. One-time setup: **Settings → Pages → Build and deployment → Source: GitHub Actions**.

Whenever you change a file, bump `VERSION` in `sw.js` so returning players get the new version.

## Translations

`i18n/*.json` are generated from the app's `composeResources/values*/strings.xml`. After the app's strings change, run this from the repo root:

```sh
node web/tools/build-i18n.mjs
```

Web-only strings live in `tools/web-strings.json` (English). Other languages fall back to English for those until someone translates them. Drop me a message if you'd like to help, the **MORE** the merrier!

## Files

| Path | What it is |
|---|---|
| `index.html` | The one screen, its dialogs and the icon sprite |
| `css/app.css` | Colour tokens (dark only), both layouts, motion |
| `js/game.js` | Deck, Kings and Jokers, ported from `CardRepository` |
| `js/rules.js` | Which rule and animation belongs to each card |
| `js/main.js` | Rendering, card flip, celebrations, settings, credits |
| `js/fx.js` | Confetti, flash, shake, haptics |
| `js/i18n.js` | Language loading and detection |
| `manifest.webmanifest` | Name, icons and screenshots for installing it as an app |
| `sw.js` | Service worker: caches every file so it plays offline |
| `assets/screenshots/` | The install sheet's screenshots, JPEG copies of `/screenshots/web_*.png` |
| `assets/lottie/` | The app's animated emoji, played with `vendor/lottie_light.min.js` (lottie-web 5.12.2, MIT) |

## License
```
King's Cup © by Delacrix Morgan
Licensed under the Creative Commons Attribution-ShareAlike 4.0 International License.
```
[Creative Commons CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/legalcode)
