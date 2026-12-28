# Loud Cards: build plan

Written 24 December 2026 against `main` at `f14e2d3`. **Phases 1 to 8 are built, on the `redesign` branch, and phase 9 is partly done. Phase 3 was measured on a Pixel 8a. Later phases haven't been tried on a real phone, and nothing has been tried on an iPhone yet. Each next phase starts when Morgan says so.**

- Playable prototype: https://claude.ai/artifact/EJm3WH1bT1uWciDbAhVg2H (private to Morgan)
- Every screen, with exact colours, sizes and timings: [REFERENCE.md](REFERENCE.md)
- How the code is set up: [Google's recommendations](#how-the-code-is-set-up)

![The game, from new deck to game over](pictures/overview-game-dark.png)

## The phases

| # | Phase | What you can do at the end | Size |
|---|---|---|---|
| 1 ✅ | [Game rules and saved data](#phase-1-game-rules-and-saved-data) | Nothing new to see. The rules are tested | Medium |
| 2 ✅ | [The look](#phase-2-the-look) | See every card design in the style guide | Medium |
| 3 (to try on iPhone) | [The table](#phase-3-the-table) | Open the app and pull cards | Large |
| 4 (to try with friends) | [The ending and picking up again](#phase-4-the-ending-and-picking-up-again) | **Play a whole game on your phone** | Medium |
| 5 (to try on a phone) | [Decks and editing](#phase-5-decks-and-editing) | Change any card and save your own decks | Large |
| 6 (to try on a phone) | [Settings, and the old screens go](#phase-6-settings-and-the-old-screens-go) | **Use the finished app on a phone, in English** | Medium |
| 7 | [Every screen shape](#phase-7-every-screen-shape) | Play on tablets, foldables and sideways | Large |
| 8 (waiting on translators) | [Languages](#phase-8-languages) | Play in all 29 languages | Medium, then waiting on volunteers |
| 9 (in progress) | [Polish and release](#phase-9-polish-and-release) | Release it | Medium |

Phases go in order, with two exceptions: 1 and 2 don't depend on each other, and 7 and 8 can overlap.

All work happens on one `redesign` branch, so `main` can still ship fixes to today's app. Each phase ends with the app building and running on Android and iOS, and with you trying it before the next one starts.

**The two best moments to change your mind** are the end of phase 4, when the game is first playable for real, and the end of phase 6, before the work spreads to other shapes and languages.

## Already decided

- The app opens on a shuffled deck. The first tap pulls a card. An unfinished game is still there when you come back.
- Two built-in decks: Classic and Ring of Fire. Any card can be changed, Jokers included. No sharing yet.
- Jokers are on for new players, with a switch. Anyone who has already used the switch keeps their choice.
- Changing the rules, the deck or the Jokers switch during a game needs a new game. Apply changes asks first: start a new game, or discard the changes.
- Text people type themselves stays as typed. Everything else follows the app's language.
- The last King's message can't be edited.
- Restarting lives in Settings, as Start new game. It asks first. Before the first card is pulled, Shuffle the cards is in its place, which keeps the same cards and asks first too.
- On iPhone the language row opens iPhone Settings, because iOS doesn't let an app switch its own language.
- Android and iOS are released together. The web version stays as it is.

## Not drawn yet

These came up while planning. You asked to see screens before they are coded, so I'll add each one to the prototype for your approval before its phase starts.

| What is missing | Before | My suggestion |
|---|---|---|
| Large text sizes and long translations | Phase 7 | Text shrinks a little, then the card scrolls |

## How the code is set up

All new code follows [Google's architecture recommendations](https://developer.android.com/topic/architecture/recommendations). They are written for Android, so this is what they mean for an app that also runs on iOS. The old screens are gone since phase 6.

| Google recommends | What we do | Phase |
|---|---|---|
| A data layer and a UI layer | `data/` never imports from `ui/`. Screens only reach saved data through a repository | All |
| Repositories that are safe to call from any screen | They do their own work off the main thread. A save finishes even if its screen is gone | 1, 5 |
| State goes down, actions go up | One ViewModel per screen, with one `uiState` as a `StateFlow`, from `stateIn` with `WhileSubscribed(5_000)`. The screen collects it with `collectAsStateWithLifecycle` | 3 to 6 |
| No events from a ViewModel to the screen | The ViewModel changes its state and the screen reacts. ViewModels don't know about navigation | 3 to 6 |
| Plain state holders for reusable UI | Card movement and the cup get their own state classes, without a ViewModel | 2, 3 |
| Use cases only where logic is shared | None. `BuildCardDeckUseCase` went with the old screens | 6 |
| Navigation 3 when there is more than one screen | Done. `Route` lists the full screens, `AppNavDisplay` shows them | 6 |
| Test repositories, ViewModels and navigation, with fakes instead of mocks | Repositories, ViewModels and navigation are tested. `EveryScreenTest` goes through the real app on the computer, without a phone | All |
| R8 in full mode, Baseline and Startup Profiles, Macrobenchmark | R8 is off today. The benchmark comes first, because phase 3 has to measure the table anyway | 3, 9 |

**One exception:** Google suggests Hilt for dependency injection. It only works on Android, so the app stays with Koin, which does the same job on both.

---

## Phase 1: Game rules and saved data

**Goal:** the new game logic works and is tested before any screen depends on it.

- Create the `redesign` branch and a `commonTest` folder. The app has no tests today.
- Move the game out of `CardRepository` into a plain, testable game state: deal, pull, put away, undo, Jokers in play, Kings pulled, game over.
- Count Kings by the card, not by its rule. `CardRepository.kt:93` checks `rule == Normal.King`, so an edited King would stop counting and the game would never end.
- Let a card's rule be either a built-in one, stored by its id so it stays translated, or text someone typed. `Rule` only accepts translated strings today.
- Drop the unused `info` text. It is empty for all 29 rules.
- Save decks and the current game on the device. This needs `kotlinx-serialization-json`, which the app already contains through another library.
- Turn Jokers on by default in `PreferencesRepository.kt`. The setting is only stored once someone uses the switch, so existing choices are safe.

**Done when** these tests pass: 56 cards with Jokers and 52 without, no card twice; undo restores the count, Kings and Jokers, including after the last King; an edited King still counts; the fourth King ends the game; the Jokers switch waits for the next game; a saved game and deck load back the same; a damaged save starts a fresh game instead of crashing.

**Status:** built, with 41 tests that pass on Android and iOS. The old screens already run on the new game, except that nothing is saved for them. `GameRepository` and `DeckRepository` are ready for phases 3 and 5.

**Good to know for later phases:** a game only stores the card order and what was pulled, never a rule, so a saved change to the selected deck shows in the game straight away. That is why `DecksViewModel` holds changes back during a game. A deck only stores the cards that differ from Classic. Rule ids are now part of people's saves, so they must never change.

**Mostly touches:** new `data/game/` and `data/deck/`, `data/card/`, `data/preferences/PreferencesRepository.kt`, `gradle/libs.versions.toml`.

## Phase 2: The look

**Goal:** the new colours, type and card design exist as reusable pieces.

![All six card designs, dark](pictures/overview-cards-dark.png)
![All six card designs, light](pictures/overview-cards-light.png)

- New light and dark palettes, plus the six card colours in [REFERENCE.md](REFERENCE.md#colours).
- Add League Spartan at its heaviest weight. The app only has SemiBold, and the big type needs Black. The font is free to bundle.
- The Loud Card: both facing halves, dashed edge that doubles as the card count, four crowns, animated emoji.
- The cup, drawn in code so it can fill up and overflow.
- Show all of it in the existing style guide.

**Done when** each card in the style guide matches its picture in both themes, on Android and iOS.

**Status:** built, and compared with the pictures on an Android emulator and an iPhone simulator, not yet on real phones. It was under Support → App Info → Style Guide, which phase 3 put out of reach until phase 6. The old screens look the same as before.

**Decided along the way:**

- The red question mark was hard to see on red Heart cards as well as Diamonds, so it sits on a dark disc on both.
- Suits and the Joker's star are drawn in code. The fonts don't have them, and phones would show their own version.
- A rule that doesn't fit first loses its blank lines, then shrinks to 70% at most. The sample cards fit in German, and the longest ones at 150% text size. Scrolling comes in phase 7.
- Big numbers ignore the phone's text size. Rule text follows it as far as the card has room.

**Good to know for later phases:**

- The new colours are in `LoudColors`. The old colour scheme went in phase 6.
- Fitting the text took about 8 ms a card, and about 40 ms for the first ones, in a debug build on an emulator. Phase 3 should measure this on a phone, and prepare the text before the card opens if needed.
- The card's corners are 44 dp for now. Phase 3 matches them to the phone's own.
- Building for iOS needs `Config.xcconfig` and `GoogleService-Info.plist`, which are not in git.

**Mostly touches:** `theme/`, `ui/component/`, `ui/styleguide/`, `composeResources/font/`.

## Phase 3: The table

**Goal:** open the app, tap a card, read it, put it away.

![A card opening, step by step](pictures/motion-open.png)
![A card being put away, step by step](pictures/motion-away.png)
![A card being put back, step by step](pictures/motion-undo.png)

- Arrange the cards around the edge with the prototype's formula. It works for any size, so phase 7 reuses it.
- Keep the camera and rounded corners clear from the start, since cards sit exactly where cameras are.
- Table and card become one screen. The card grows out of the table, which today's separate Board and Card screens can't do.
- Pull any card, tap the cup for a random one, tap a gap for the nearest card, undo from the table, read a Joker again.
- The card faces whoever pulled it, and again for the person opposite.
- Back puts an open card away. On the table, back leaves the app with the game saved.
- The app opens here. The old screens stay in the code until phase 6, out of reach.
- A `TableViewModel` turns the saved game and the chosen deck into one `uiState`, with its own tests.

**Done when** the opening animation is smooth on a real Android phone and iPhone, quick double taps never make a card jump, and the camera covers no card.

**Main risk:** 56 cards plus a full-screen flip on older phones. I'll measure that first with Macrobenchmark, before finishing the details.

**Status:** built, with 74 tests in total that pass on Android and iOS. **Not done yet: Morgan still has to judge the opening on the Pixel 8a, and nobody has tried a real iPhone.**

- Checked on a foldable Android emulator and an iPhone 18 Pro simulator: opening, putting away, undo from the card and the table, clear of the camera. On Android also a double tap, Jokers from both sides, the fourth King, a new game, closing the app with a card open, folding, turning sideways, light and dark.
- Measured on a Pixel 8a (Android 17, 120 frames a second), an optimised build, five rounds of two cards each:

| Movement | Without a visible hitch | The hitches |
|---|---|---|
| Opening | 7 of 10. Longest wait between frames 16 to 22 ms | 3 of 10 had one wait of 42 to 46 ms, as the face first shows |
| Putting away | 8 of 10. Longest wait 14 to 27 ms | One of 42 ms and one of 63 ms |
| Undo from the table | 10 of 10. Longest wait 12 to 17 ms | None |

- The app opened in about 0.2 seconds from a cold start. The 56 cards are fine, so the table doesn't have to become one picture.
- The hitches are the phone preparing graphics, not the app's own code. They also happen on second cards, so warming up one card at the start wouldn't cure them. Morgan chose to leave this for [phase 9](#phase-9-polish-and-release).
- On the iPhone simulator, the first card after a launch often freezes for up to a second. The app itself keeps going meanwhile, so this looks like the simulator. **Watch for it on a real iPhone.** If the first card stutters there, draw one card out of sight while the app opens. That saved about one frame on the simulator, too little to keep.

**Decided along the way:**

- The phone's status bar is hidden, because the cards and crowns sit where the clock and battery are.
- The bottom cards stay clear of the navigation bar, also when that is only the line of gesture navigation.
- An open card has a close button and no undo. Undo is only on the table. (Changed after the redesign: the card had undo first.)
- The book button and the pencil are left out until phase 5, as they would open nothing.
- After the fourth King there is a plain One More Game button, until phase 4 brings the real ending.

**Good to know for later phases:**

- On a phone on its side the middle is small. Phase 7 has the wide layout for it.
- To measure on a phone, see the top of `TableBenchmark.kt` in `macrobenchmark/`. It takes back the pulled cards of the game on that phone, and keeps settings and decks. On Android 17 its analysis crashes (benchmark 1.5.0), so the numbers above come from `adb shell dumpsys gfxinfo com.delacrixmorgan.kingscup framestats` instead.
- `cameraDistance` counts in units of 72 pixels on Android as well as iOS, whatever its documentation suggests.
- An emoji is read from its file when a card opens, so a big one can appear just after the card does.

**Mostly touches:** new `ui/table/`, `nav/Routes.kt`, `nav/NavHost.kt`.

## Phase 4: The ending and picking up again

**Goal:** a complete game, start to finish.

![The leftover cards sweeping into the cup](pictures/motion-sweep.png)

- The fourth King: all crowns filled, the full cup, a burst of confetti. The app already includes the confetti library.
- The leftover cards sweep into the cup, it spills over, and the ending appears with One More Game.
- Undo still works from the ending, in case someone tapped by mistake.
- Reopening the app returns to the same table, even if the phone closed it. Coming back to an ended game shows the ending.

**Done when** you can play a full game, close the app halfway and carry on, and undo the last King.

**Your part:** play it with friends. This is the best time to change how it feels.

**Status:** built, with 83 tests in total that pass on Android and iOS. **Not done yet: nobody has played it on a real phone, and the sweep and confetti haven't been measured on one.**

- Played to the end on a foldable Android emulator and an iPhone 18 Pro simulator: the last King, the sweep, the ending, and undo from there. On Android also closing the app with a card open and on the ending, a new game, light and dark, folded, open and sideways, right-to-left, and the longest translation at 150% text size.

**Decided along the way:**

- Undo from the ending deals all the leftover cards back out of the cup, the King included. In the prototype they were simply there again.
- A game that was over already when the app opens shows the ending without movement or confetti. Confetti is only for the moment itself.
- Jokers in play stay on the table until the sweep, as in the prototype. They can't be read again once the last King is out.
- "Drink It Up!" and One More Game keep their size when the phone has large text, so long translations fit.
- "Cards left" was broken in Dutch, Turkish and Brazilian Portuguese, and is fixed. The Portuguese line was rewritten, so its translator should check it in phase 8.

**Good to know for later phases:**

- `TableMotion` decides when the sweep starts and when the ending shows. The game itself only knows that it is over.
- The confetti library keeps the screen drawing for as long as it is on it, so `LoudConfetti` has to be taken away once everything has landed.
- The wide ending for a phone on its side comes in phase 7. Until then the tall one is shown small.
- The Xcode project doesn't copy `GoogleService-Info.plist` into the app, and without it the app stops at launch. For the simulator a placeholder was added to the built app by hand.

**Mostly touches:** `ui/table/`, with the new `TableEnding.kt`, and `LoudConfetti.kt` in `ui/component/loud/`.

## Phase 5: Decks and editing

**Goal:** the second thing players asked for, custom rules.

![Decks, editing and settings](pictures/overview-sheets-dark.png)
![Ring of Fire, your own deck, Jokers off](pictures/overview-variants.png)

- The deck list: Classic, Ring of Fire, your own decks, New deck.
- Edit a card from the list, or from an open card with the pencil. Editing a built-in deck saves to a copy.
- Swap in a ready-made rule: the four already translated but never used (Bust A Rhyme, Final Countdown, Swap Cups, Tell A Joke), plus Floor and Make a Rule.
- The Jokers switch and Joker editing.
- Limits from the prototype: 30 characters for a name, 140 for the text.
- Renaming, deleting and emoji choice, as approved in the prototype.
- If a deck can't be saved, for example because the phone is full, the sheet says so and keeps what was typed.

**Done when** a changed card shows up in the game, survives closing the app, and leaves Classic untouched, and the keyboard never covers the field being edited.

**Status:** built, with 123 tests in total that pass on Android and iOS. Renaming, deleting and choosing an emoji follow the drawings Morgan approved, in the prototype under "New: your own decks and emoji". **Not done yet: nobody has tried the sheets on a real phone.**

- Tried on a foldable Android emulator, closed, and on iPhone 18 Pro and 17e simulators: renaming a deck, the emoji, the deck list, editing from the list and from an open card, the keyboard, and decks that are still there after a restart. On Android also deleting a deck during a game, Ring of Fire, the Jokers switch during a game, light and dark, a small screen, text at 150% and 200%, Hebrew and German, a save that fails, and the phone closing the app halfway through typing.

**Decided along the way:**

- A first change to a built-in deck makes "My rules", and the next ones "My rules 2" and so on. Saving without changing anything makes no copy.
- A rule keeps its emoji when only its text changes, and gets ✍️ with a new name, until you pick another. A rule you wrote before keeps its emoji, also with a new name.
- A deck name that is empty or taken isn't saved, and the cursor goes back to the name. As in the drawing, nothing says why.
- Going back closes the rename or delete panel first, and then the sheet.
- The original rule is among the ready-made ones once a card is changed, so there is always a way back. Jokers only offer their own.
- Some translations are longer than the limits. Those stay whole and can be made shorter, but not longer.
- Bust A Rhyme now has 🎤 in every language, as in the prototype, because Floor has 🫳.
- The last King has no pencil, and neither has a Joker that is read again.
- After phase 7, Morgan asked for an Apply changes button. During a game, another or a new deck, changed cards and the Jokers switch now wait for it. It asks whether to start a new game or discard the changes, and so does closing the sheets. Going back from the question keeps the changes and the sheet open.
- The deck the game is played with has a play icon in front of its name, also while another one is chosen and waits. Like a [Material chip](https://m3.material.io/components/chips/guidelines): one line and an icon of 18. Not a check mark, because that means selected on a chip.
- What doesn't affect the game is still saved at once: a name, and everything before the first card or after the last King. A card changed with the pencil while it is open on the table also changes at once.

**Good to know for later phases:**

- The sheets lie over the table in the same screen, so the table keeps its state and movement. `DecksSheet` says which one is open.
- A sheet's `contentKey` has to be text that is the same each time the app starts. Otherwise typed text is lost when the phone closes the app.
- At 200% text size the deck's name at the bottom of the table is slightly cut off. That belongs with large text in phase 7.

**Mostly touches:** new `ui/decks/`, `data/deck/`, `data/card/model/Normal.kt`, `values/strings.xml`.

## Phase 6: Settings, and the old screens go

**Goal:** everything from the old screens has a new home, and the old ones are gone.

- Settings, in this order: Start new game (only during a game, and asks first) or Shuffle the cards (only before the first card, and asks first), theme, Select language, web version, App Info with the version, Send Feedback, Rate Us, Privacy Policy. App Info opens a bottom sheet with the developer, source code and style guide.
- Language list with your translators credited.
- Remove Start, Setup, Loading, Rules, Board, Card, Support and App Info, along with their unused text and components.
- Move the few screens that are left to Navigation 3, after checking that its iOS version is stable.
- Tests that every screen can be reached and left again. Google advises running these on every change. On GitHub that needs your `google-services.json` as a secret, so that part is your choice.

**Done when** every link and setting in today's app can be reached in the new one, and nothing still points to a removed screen.

**Your part:** check the English wording. Phase 8 translates it, so changes after this cost 28 more edits each.

**Status:** built, with 139 tests that pass on Android, 130 of them on iOS as well. The other 9 open the real screens and go through every sheet, link and way back, on Android only. **Not done yet: nobody has tried the settings on a real phone, the English wording isn't checked, and the tests don't run on GitHub.**

- Tried on Android 17 (a foldable, closed and open) and Android 12 emulators, and on an iPhone 18 Pro simulator: every row of the settings, the theme, the style guide and back. On Android also the language, One More Game in the middle of a game, the phone closing the app with the settings or style guide open, Hebrew, text at 200%, and sideways.
- **To check on a real iPhone:** the language row should open the King's Cup page in Settings. On the simulator it opened the main list of Settings instead. The page does exist there, under Apps, with the language on it. The link is Apple's own and the same as in today's app.

**Decided along the way:**

- Settings opens from the deck list. Back goes one sheet back, and the close button goes straight to the table.
- Choosing a language now also works before Android 13. Today's app shows the list there, but nothing happens. The system remembers the choice, so the app no longer saves it itself.
- Languages without a named translator show only their name.
- The style guide only shows the new design. After phase 7 its tabs became one scrolling page: theme, colours, type, icons, buttons, cards and cup. Its text is in `strings.xml`, translated in phase 8. The names of colours, type and sample cards stay in English.
- After phase 7, Morgan took out Twilight and Squark, replaced Toilet Break with Start new game, and moved the developer, source code and style guide into App Info. The pictures of the settings still show the old arrangement.
- App Info is a real bottom sheet and the question before a new game a dialog, each in its own window. Going back from the style guide leads to the settings, not to App Info.
- The question before a new game and the message about a missing mail app look like a card: two tones, a large emoji, and one main button. `CardDialog` draws both. On a half-open phone it stays on the flat half.
- After a review against Apple's guidelines: a darker pink behind white text, a heading and a check mark for the theme, the current language by name, an arrow pointing out on rows that leave the app, and buttons on top of each other when their text doesn't fit side by side. Without a mail app, Send feedback shows the address to copy.
- Settings leaves out Rate us on iPhone until the App Store number is filled in, as `APP_STORE_ID` in `expect.ios.kt`.

**Good to know for later phases:**

- Navigation 3 is version 1.2.0, a stable release that supports iOS. The sheets are not part of it, because the table stays where it is underneath them. A new full screen has to be added to both `Route` and `savedRoutes`, and a test checks that.
- Running the tests on GitHub needs `google-services.json` as a secret, because the app doesn't build without it.
- Several translated lines got a new name in `strings.xml`, such as `settings_rateUsLabel`. The translations themselves didn't change.
- `HingeSplitLayout` and `WindowLayout` aren't used now, and stay for phase 7. `FOLDABLE_AUDIT.md` still describes the old screens.
- At 200% text size the longest theme names are cut off, such as "Sistema" in Portuguese. That belongs with large text in phase 7.
- The iPhone app calls itself version 1.0, from `iosApp/iosApp/Info.plist`, and Android 2026.6. Settings shows whichever it is.

**Mostly touches:** new `ui/settings/`, `nav/`, `ui/decks/`, `ui/styleguide/`, `data/localemanager/`, `values*/strings.xml`.

## Phase 7: Every screen shape

**Goal:** the same table on any screen, and the game carries on when the shape changes.

![Foldable, half open](pictures/overview-foldable-half-open.png)
![Tablet on its side](pictures/overview-tablet-sideways.png)
![Phone on its side](pictures/overview-phone-sideways.png)

- Wide layout: the count sits on either side of the cup. Sheets use two columns.
- Tablets and open foldables: decks and settings become a panel over the table.
- Half open: scoreboard on the standing half, table on the flat half, nothing across the fold. The app already has `HingeSplitLayout` and `WindowLayout` for this.
- Turning or folding with a card open keeps the card open.
- Large system text, long words, and right-to-left in Hebrew and Persian.

**Done when** every shape matches its picture, including the sizes in `FOLDABLE_AUDIT.md` and split screen. Your Pixel 10 Pro Fold emulator covers folding.

**More pictures:** [tablet upright](pictures/overview-tablet-upright.png), [foldable closed](pictures/overview-foldable-closed.png), [foldable open](pictures/overview-foldable-open.png).

## Phase 8: Languages

**Goal:** no English left over in the other 28 languages.

- I draft every new line in all 28 languages.
- You get one review file per language with the English, my draft and where it appears, ready to send to your translators.
- Their corrections go in as they arrive. The app can be tested with the drafts meanwhile.

New lines, all short:

| Where | Lines |
|---|---|
| Table | Pull any card, left (the small word beside the count) |
| Decks | Your decks, New deck, Classic, Ring of Fire, My rules, Changes with your next game, Apply changes, Apply your changes?, They need a new game. This ends the one you're playing, and you can't get it back., Discard changes |
| Editing | Copy of (deck), (deck) stays as it is. This saves to a copy., Save this card, This couldn't be saved. Your phone may be full. |
| Rules | Floor and Make a Rule, each with a name and a description |
| Settings | Settings, Translated by (name), Version (number), Start new game, Shuffle and empty the cup, Start a new game?, This ends the game you're playing, and you can't get it back., Keep playing, Theme, No mail app here, You can still write to (address) from anywhere else., Copy address. Play on the web and its description changed in English, so their translations need a look |
| Screen readers | About ten, such as Pull a random card and Put the last card back. Already in the app in English: Put this card back, Change this rule, Close, Back, Rule name, What happens |
| Rename, delete, emoji | Save name, Delete deck, Delete (deck)?, Its cards go with it, and you can't get them back., Keep it, Delete. For screen readers: Rename or delete, In play, Deck name, Choose another emoji |

"left" is the hard one: many languages change the word with the number, so translators may prefer the full "56 cards left", which already exists.

**Your part:** contact the volunteers. This is the only step that waits on other people. The files, who gets which, and a message to send are in [translations/](translations/README.md).

**Status:** every line is drafted in all 28 languages, and a test fails if one is missing. **Not done yet: the drafts were written by an AI and no native speaker has checked them. Twelve languages have no translator: Croatian, Danish, Greek, Hebrew, Korean, Lao, Persian, Romanian, Slovak, Thai, Turkish and Vietnamese. Nothing has been tried on a real phone.**

- All tests pass, 224 on Android and 160 on iOS. The main screens were drawn on the computer in all 28 languages, at the size of a small phone. An automatic check found no text that is cut off. Large text sizes weren't tried with the new lines.
- Hebrew and Indonesian did show in English on phones that use their old codes. That is fixed, and the whole app opens in both languages in a test with those codes.

**Decided along the way:**

- "left" stays a single word beside the number. Where the word changes with the number, the draft avoids it, such as "in the deck" in Russian and Ukrainian. It now shrinks if it is too long, because it ran over the cards in several languages.
- A few older lines were still in English, such as Be Like Billy in 18 languages. Those are drafted too.
- Many older translations looked wrong. Chicks were baby chickens in 14 languages, for example. Morgan chose to replace all 191 of them now, before the translators look. They are AI drafts as well. The "Older lines" sheet in each review file shows the text before and after.

**Good to know for later phases:**

- A new line in `values/strings.xml` now has to be added to all 28 languages, or `TranslationsTest` fails.
- `values-iw` and `values-in` are links to `values-he` and `values-id`, for the old codes. On Windows, git needs `core.symlinks` turned on for them.

**Mostly touches:** `values*/strings.xml`, `ui/table/TableMiddle.kt`, `LocalePreference.kt`, new `docs/redesign/translations/`.

## Phase 9: Polish and release

**Goal:** ready for the stores.

- Screen readers: every card, button and count is announced sensibly, and upside-down copies are skipped.
- Reduced motion: cards fade instead of flying, there is no confetti, and each emoji rests on a complete picture. The prototype can stop on a half-drawn one. The emoji already keep still, the rest is to do.
- Turn on R8 in full mode for a smaller, faster Android app, and test the release build again completely. Add Baseline and Startup Profiles for a quicker start, measured with the benchmark from phase 3.
- The short hitch when a card opens or is put away: on a Pixel 8a, 5 of 20 movements had one wait of 42 to 63 ms ([measured in phase 3](#phase-3-the-table)). First try drawing the face behind the back from the start of the flip, and keep that only if a new measurement is better.
- Older phones, battery during a long game, and updating from 2026.6 without losing settings. A language picked in the app on Android 12 or older never worked there, so nothing carries over.
- Store screenshots and README pictures, improving on your existing ones in `../../screenshots/archived/playstore`.
- A test release first, then both stores.

**Your part:** approve the store pictures, pick the version number, fill in the App Store number for Rate us and press release.

**Status:** partly done. **Everything so far was tried on emulators with Android 17 and Android 12, not on a real phone. The new code passes its tests on iOS, but the iPhone app wasn't built or opened.**

Done:

- **Screen readers:** tried with TalkBack on the table, an open card, the deck list and the edit screen. A card says its name, its rule, how many cards are left and how many Kings are out. Upside-down copies are skipped. The ending and settings weren't listened to, and neither was VoiceOver.
- **Reduced motion:** cards fade, there is no confetti, and the cup keeps still. Seen on Android, not on iOS.
- **R8 in full mode:** the app went from 16.2 to 4.6 MB.
- **The whole release build**, on Android 17 and Android 12: whole games, editing cards, own decks, settings, links, turning the phone and coming back after Android closed the app. It never crashed. On Android 12 also on a small screen with large text. It was the `benchmark` build, which is the release without Firebase. Four things turned up and are fixed:
  - Android 12 doesn't know three of the emoji and showed empty boxes. It now shows a still picture from the animation, see `StillEmoji.kt`.
  - Before Android 13, the table stayed in the old language after choosing another, and turning the phone brought the old one back. See `ChosenLanguage.kt`.
  - The clock and battery appeared over the settings while App info was open.
  - The bar with the three buttons followed the phone's theme instead of the one chosen in the app.
- **Baseline and Startup Profiles:** a cold start took 153 ms instead of about 172 ms (middle of 12 starts, twice each, on a busy computer).
- **Updating from 2026.6:** the theme and the Jokers switch stay, and from Android 13 the language too. Anyone who never used the Jokers switch gets Jokers, as planned. Android forgot the language at first, because 2026.6 only told it about two languages. The app now puts it back once, see `OldLanguage.kt`.
- **Battery:** the cup's waves are drawn about 30 times a second instead of at full speed. A long game wasn't measured.
- All tests pass, 239 on Android and 164 on iOS.

Still to do:

- Try the release build on real phones.
- Build the iPhone app, and try VoiceOver and Reduce Motion there.
- The hitch when a card opens needs the Pixel 8a. Measure first without a change, since the profiles may already help.
- Store and README pictures. `screenshots/loud-cards/source/` has the start: `pictures.py` follows the layout of `../../screenshots/archived/playstore`, but it has never been drawn, and only two of the app's own pictures are there.
- A test release.

**Good to know:**

- The names of the cards for screen readers are 11 new lines. They are AI drafts in all 28 languages, and are in the review files.
- `res/xml/locale_config.xml` lists the languages for Android, and a test checks it. It replaces the generated list, so `res/resources.properties` is gone.
- After big changes, record the profiles again. The commands are at the top of `ProfileRecorder.kt`.

**Mostly touches:** `ui/component/loud/ScreenReader.kt`, `ui/motion/ReducedMotion.kt`, `ui/table/`, `composeApp/build.gradle.kts`, `macrobenchmark/`.

---

## Main risks

| Risk | How the plan handles it |
|---|---|
| Animation stutters on older phones | 56 pieces were fine on a Pixel 8a in phase 3. Still to measure on an older phone. If needed, the table is drawn as one picture |
| People miss a menu before the game | Decks and settings sit beside the cup at all times. Tested with friends after phase 4 |
| Long translations don't fit the big type | Designed and approved before phase 7, checked with the longest real text |
| R8 removes something the app needs | Turned on in phase 9, and a game works with it. The release build is tested on real phones before anything ships |
| Volunteers are slow to reply | Drafts are complete by themselves, so you choose whether to wait |
| Today's app needs an urgent fix | `main` stays releasable until the redesign is merged |
