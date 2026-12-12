# Foldable Readiness Audit — King's Cup KMP

_Audited 2026-12-13 against `main` @ `ffbe5f8` plus staged changes to `Rules.kt` and `LocaleBottomSheetSelector.kt`._

## Already handled

| Screen | Status |
|---|---|
| `CardScreen` | Two-pane at ≥600dp, capped widths, scrolls in two-pane (`ffbe5f8`) |
| `RulesScreen` | `GridCells.Adaptive(140.dp)` plus folded/unfolded/expanded previews (staged) |
| `LocaleBottomSheetSelector` | Sheet capped at 640dp, carousel fills the width, content scrolls (staged) |

## Reference window sizes used below

| Posture | Approx. size (dp) | Width class |
|---|---|---|
| Cover screen, portrait | 344 × 882 | Compact |
| Cover screen, landscape | 882 × 344 | Expanded width, **very short** |
| Inner screen, portrait-ish | 673 × 841 | Medium |
| Inner screen, landscape | 841 × 701 | Expanded |
| Tabletop (half-open, horizontal hinge) | 841 × ~350 per half | — |

`targetSdk = 37`: on Android 16+ the system ignores orientation and resizability limits on displays ≥600dp wide, so the app **will** run at every one of these sizes and never falls back to letterboxing. Each screen has to cope with them.

---

## Findings

Severity: 🔴 broken or clipped · 🟠 looks wrong or wastes space · 🟡 polish

### 1. 🔴 Board: the card row takes up the short screens
[Board.kt:76-84](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/board/Board.kt#L76-L84), [BouncyLazyRow.kt:66](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/component/BouncyLazyRow.kt#L66)

The card row always needs about **315dp** of height: a 180dp-wide card at 63:88 is 251dp tall, plus 32dp of padding above and below. `BoardStatusSection` only gets whatever height is left (`weight(1F)`).

- **Cover screen in landscape (~344dp tall):** after the status bar and top bar there is no room left. The status section collapses to zero and the row itself is clipped.
- **Inner screen in landscape (~701dp):** the status section gets about 310dp. That is enough while playing, but at **game over** it also has to hold the cookie (120dp), the taunt, the count and two 56dp buttons. The New Game and Exit buttons get pushed off-screen or clipped.
- **Wide screens:** the cards stay 180dp wide, so an 841dp row shows about 4 small cards with a lot of empty space above them.

**Suggestions**
- Work out the card size from the space available instead of using a fixed value, for example `cardWidth = (maxHeight * 0.4f / (88f/63f)).coerceIn(120.dp, 240.dp)` inside a `BoxWithConstraints`.
- When the window is **short** (height < 480dp), switch to a side-by-side layout: status and jokers on the left, the card row on the right, or the card row as a `LazyVerticalGrid`/vertical fan.
- Make the status column scrollable, or let it use `Arrangement.Center` with a minimum height, so the game-over buttons can never be clipped.

### 2. 🔴 Start screen: fixed 220dp spacer overflows short windows
[Start.kt:66-130](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/start/Start.kt#L66-L130)

The content is anchored to the bottom and ends with `Spacer(Modifier.height(220.dp))`. Logo, spacing, title and FABs add up to roughly 530dp, so on a cover screen in landscape (344dp) the logo and title are pushed off the **top**. On tall inner screens the 220dp is chosen to line up with the 2.12 : 1 colour split in `BoxBackground`. Once the height changes it no longer lines up, so the FABs no longer sit on the colour boundary.

**Suggestions**
- Position the content relative to the boundary between the two colours. For example, use `BoxWithConstraints` and set the bottom spacer to `maxHeight * (1f / 3.12f)` minus half the FAB height, so the large FAB always sits on the boundary.
- In short or landscape windows, put the logo and title on the left and the FAB row on the right, or let the column scroll.
- The FAB `Row` is `fillMaxWidth()` with `SpaceEvenly`, so on an 841dp screen the Support and Language buttons sit about 280dp from the Play button. Cap it with `widthIn(max = 360.dp)`.

### 3. 🔴 Display-cutout insets are calculated but never applied
[MainActivity.kt:50-53](composeApp/src/androidMain/kotlin/com/delacrixmorgan/kingscup/MainActivity.kt#L50-L53), [App.kt:8-9](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/App.kt#L8-L9)

`MainActivity` builds `insetModifier` (cutout padding plus `consumeWindowInsets`) and passes it to `App(modifier)`. `App` never uses `modifier`; it calls `AppNavHost()` directly. Foldable cover screens have punch-hole cameras, and in landscape the hole sits on the left or right edge, exactly where the **Joker tabs** and the crown list are drawn.

**Suggestion:** pass the modifier into `AppNavHost(modifier)` and on to `NavHost(modifier = …)`. Alternatively, drop it and handle `WindowInsets.safeDrawing` per screen (see #4).

### 4. 🟠 Board ignores horizontal insets; the Joker tabs are glued to the screen edges
[Board.kt:64](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/board/Board.kt#L64), [JokerList.kt:70-127](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/component/JokerList.kt#L70-L127)

The top bar only applies `systemBars` **top** padding. In landscape with 3-button navigation, the navigation bar sits on the left or right edge and covers the end-side Joker tabs and the pause button. The tabs are deliberately offset ±2dp to look attached to the bezel, which also means they are the first thing a curved edge, rounded corner or cutout hides.

**Suggestions**
- Apply `WindowInsets.safeDrawing.only(Horizontal)` to the Board content, and add the start/end inset to the Joker column offsets.
- On expanded widths the tabs end up about 800dp apart, far from the centre of the board. Consider moving them inwards, for example next to the status column, once the width is ≥600dp.

### 5. 🟠 Support: carousel hard-coded to 412dp
[Support.kt:125-131](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/support/Support.kt#L125-L131)

This is the same bug that was just fixed in `LocaleBottomSheetSelector`. On a 344dp cover screen the carousel is wider than the window. On an 841dp inner screen it fills only the left half and leaves a blank area on the right.

**Suggestion:** use `Modifier.fillMaxWidth()` (optionally `widthIn(max = …)` and centred). On expanded widths, consider showing the portfolio as a grid instead.

### 6. 🟠 Setup, Support and AppInfo: content stretches edge to edge and does not scroll
[Setup.kt:89-107](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/setup/Setup.kt#L89-L107), [Support.kt:85-97](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/support/Support.kt#L85-L97), [AppInfo.kt:67-100](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/appinfo/AppInfo.kt#L67-L100)

- The list cards are `padding(horizontal = 16.dp)` with no maximum width. At 841dp a `ListItem` puts the headline about 800dp away from its switch or chevron, which makes it hard to scan.
- None of these columns scroll, but each uses `Spacer(Modifier.weight(1F))` to push the Play button or the version label to the bottom. On a short window (cover screen in landscape, split screen) the Play button is pushed off-screen. Setup's FlowRow of theme buttons makes this worse.
- `AppScaffold` sets up `exitUntilCollapsed` scrolling, but since nothing scrolls, the top bar never collapses.

**Suggestions**
- Wrap the content in a centred column with `widthIn(max = 600.dp)`, which matches the Material guidance for a single column.
- Use `verticalScroll` with the pattern `Column(Modifier.verticalScroll(...).height(IntrinsicSize.Max))` / `fillMaxHeight()`, so the bottom button still sits at the bottom when there is room and scrolls when there is not.
- **Setup on expanded widths:** a natural two-pane layout is the settings list on the left and the Rules grid preview or a large Play panel on the right.

### 7. 🟠 Card screen: the breakpoint ignores aspect ratio, and the single pane does not scroll
[Card.kt:87-90](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/card/Card.kt#L87-L90), [Card.kt:105-136](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/card/Card.kt#L105-L136)

This is a follow-up to `ffbe5f8`.
- The inner screen in portrait (673 × 841) is ≥600dp wide, so it gets the **side-by-side** layout. The card face then fills only about 300dp of a tall screen, while the stacked layout would fit a 480dp card comfortably. Decide based on both width and shape, for example `maxWidth >= 600.dp && maxWidth > maxHeight`.
- `CardSinglePaneLayout` has no scrolling. A compact-width window that is also short (split screen on the cover display) clips the description and the Done button.

### 8. 🟠 No hinge or posture awareness (tabletop and book modes)
App-wide

Nothing reads `FoldingFeature` or the window posture. Two concrete problems:
- **Tabletop (half-open, horizontal hinge):** the stacked layouts (Card single pane, Board) run straight through the fold. The Board would work well in this posture: status and crowns on the upper half, the tappable card row on the lower half. The same goes for Card: face up top, description and Done button below.
- **Book posture (half-open, vertical hinge):** the Board's centred cookie and taunt, the Start title and the Loading indicator all sit right on the crease.

**Suggestion:** add `org.jetbrains.compose.material3.adaptive:adaptive`, which is multiplatform and backed by Jetpack WindowManager on Android. Read `currentWindowAdaptiveInfo().windowPosture` (`isTabletop`, `hingeList`) in commonMain, then split layouts at the hinge bounds when `isTabletop` is true or a hinge is separating.

### 9. 🟡 No shared breakpoints or window-size abstraction
`Card.kt` defines a private `ExpandedLayoutMinWidth = 600.dp`, `Rules.kt` uses `MinCardWidth = 140.dp`, and everything else uses fixed dp values. As more screens become responsive, these values will drift apart.

**Suggestion:** use the same adaptive dependency's `WindowSizeClass` (`isWidthAtLeastBreakpoint(...)`, `isHeightAtLeastBreakpoint(...)`), provided once through a small helper or `CompositionLocal`, instead of a separate `BoxWithConstraints` threshold per screen. Height classes matter here because most of the 🔴 issues above are caused by **short** windows, not narrow ones.

### 10. 🟡 Style guide uses a bottom `NavigationBar` on every width
[StyleGuide.kt:84](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/styleguide/StyleGuide.kt#L84)

It is a developer-facing screen, but it is the only screen with app-level navigation. On expanded widths a navigation rail is the expected pattern. `NavigationSuiteScaffold` from `material3-adaptive-navigation-suite` switches between bar and rail automatically.

### 11. 🟡 Smaller details
- **The card row's slide-in starts at a hard-coded `1_000F` px** ([BouncyLazyRow.kt:67](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/component/BouncyLazyRow.kt#L67)). On an inner screen about 2200px wide, the cards start mid-screen instead of off-screen. Start the offset from the measured width.
- **Board status column** ([BoardStatusSection.kt:59-60](composeApp/src/commonMain/kotlin/com/delacrixmorgan/kingscup/ui/board/BoardStatusSection.kt#L59-L60)): the 52dp horizontal padding and the fixed 120dp cookie do not scale. Cap the taunt with `widthIn(max = 480.dp)` and scale the cookie with the available height.
- **`Color.White`** on the Support version label and the portfolio text ignores the theme. This is not specific to foldables, but it shows up more on large, bright inner screens in light mode.
- **Previews:** only Card and Rules have foldable previews. Add a shared multipreview annotation (for example `@FoldablePreviews` covering 344×882, 882×344, 673×841 and 841×701) and apply it to Start, Setup, Board, Support and Loading. The short 882×344 preview would have caught #1, #2 and #6.

---

## Suggested order of work

1. **#3 Cutout insets** (one-line fix) and **#5 Support carousel** (one-line fix).
2. **#1 Board** and **#2 Start**: the main gameplay and landing screens, and the only ones that break outright.
3. **#6** Scroll plus max width on Setup, Support and AppInfo (a shared `ResponsiveColumn` composable covers all three).
4. **#9** Add `material3-adaptive`, centralise the breakpoints, then do **#7**.
5. **#8** Tabletop layouts for Board and Card (the most noticeable foldable feature).
6. **#4**, **#10**, **#11**: polish.

## How to verify

- Android Studio **Resizable** emulator, or the Pixel Fold / Galaxy Z Fold AVDs. Toggle fold state and use **Extended controls → Virtual sensors → Posture** for tabletop and book modes.
- Test the cover screen in landscape and split screen (50/50 on the inner display) specifically; these are the short-window cases.
- iOS: the same fixes cover iPad Split View and Slide Over, which produce the same compact-width and short-height windows.
