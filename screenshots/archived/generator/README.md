# Play Store pictures for the 2026 redesign

`../../playstore/` is the set for the store, with a folder for each of the app's 29 languages: six phone screenshots (1080 x 1920), six tablet screenshots (1920 x 1080, for both the 7 and 10 inch slots), six foldable screenshots and the feature graphic (1024 x 500). The overviews in each folder are only for looking at. In Play Console, Hebrew is called `iw-IL`.

The foldable screenshots go in Play Console's own foldable section, which takes 3 to 8 and needs at least one of each shape: 1 and 2 are 1:1 (2106 x 2106, open), 3 and 4 are 4:3 (2688 x 2016, open wide), 5 and 6 are 10:16 (1260 x 2016, closed). They use the text of the phone set.

`proposals/` has the three sets it was chosen from: `panorama` (the chosen one), `cards` and `table`.

To change one, edit `source/copy/<language>.js` (all text; a line break is `|`, or `<br>` in English) or `source/<set>.js` (layout), then:

    cd source
    npm install --no-save playwright && npx playwright install chromium
    node render.js panorama tablet foldable --lang en,nl     # writes out/<language>/<set>/; cards and table are English only

The screens in `source/screens/` are captures of the real app. `source/capture.sh` makes them again, for example `./capture.sh mate Dark mate_es es`. Run `./capture.sh tablet` first for the ones in `screens/tablet/`, then for example `POS=33 ./capture.sh trex Dark tablet/trex`. `./capture.sh square`, `wide` and `outer` do the same for the foldable shapes, and `PORT=5602` in front uses a second emulator at the same time.

For another language, add `source/copy/<language>.js` and capture the app in it: `./capture.sh start`, `./capture.sh all nl` for the phone, then `./capture.sh tablet` and `./capture.sh all nl` again, and the same for `square`, `wide` and `outer`. Hebrew and Persian are mirrored, because Play shows screenshots from right to left there. The Chinese, Japanese and Korean headlines use fonts that come with a Mac.
