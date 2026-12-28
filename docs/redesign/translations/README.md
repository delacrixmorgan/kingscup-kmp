# Review files for the translators

One spreadsheet per language. The app already uses the drafts, so nothing has to wait for these.

**The drafts were written by an AI, and no native speaker has checked them.**

1. Send each translator their file. It explains itself on the first sheet. There is a message to copy below.
2. When a file comes back, its corrections go into `composeApp/src/commonMain/composeResources/values-xx/strings.xml`. The Code column has the name of each line.
3. Run `TranslationsTest`. It checks that every line is there, that `%1$s` survived, and that rules aren't too long.

Twelve lines are newer than the spreadsheets. Only the web version shows the first seven. Ask for them along with the rest:

| Code | English |
|---|---|
| `settings_androidAppLabel` | Get the Android app |
| `visits_title` | Can we count your visit? |
| `visits_description` | Google Analytics then sets cookies, to show how many people play and in which language. You can change this in Settings. |
| `visits_buttonNo` | No |
| `visits_buttonYes` | Yes |
| `settings_visitsLabel` | Count my visits |
| `settings_visitsDescription` | With Google Analytics, which sets cookies |
| `settings_shuffleLabel` | Shuffle the cards |
| `settings_shuffleDescription` | Same cards, new order |
| `settings_shuffleConfirmTitle` | Shuffle the cards? |
| `settings_shuffleConfirmDescription` | You keep the same cards, in a new order. |
| `settings_shuffleCancel` | Keep this order |

"New lines" are new or changed in the redesign. "Older lines" were in the app before and looked wrong, so all 208 were replaced as well. That sheet shows the text before and after, so a translator can also ask for the old one back.

## Who has what

| Language | Translator | New lines | Older lines | Sent | Back |
|---|---|---|---|---|---|
| [Brazilian Portuguese](Brazilian%20Portuguese.xlsx) | Lays Correia | 83 | 6 | | |
| [Chinese](Chinese.xlsx) | Wang Ruihao | 82 | 4 | | |
| [Croatian](Croatian.xlsx) | **nobody yet** | 83 | 10 | | |
| [Czech](Czech.xlsx) | Michal Matlach | 84 | 5 | | |
| [Danish](Danish.xlsx) | **nobody yet** | 84 | 6 | | |
| [Dutch](Dutch.xlsx) | Kasper Nooteboom | 83 | 6 | | |
| [Filipino](Filipino.xlsx) | Rexson Bernal | 84 | 5 | | |
| [Finnish](Finnish.xlsx) | Karim Moubarik | 84 | 7 | | |
| [French](French.xlsx) | David Chitchong Thingee | 83 | 5 | | |
| [German](German.xlsx) | Roland Stuhler | 83 | 7 | | |
| [Greek](Greek.xlsx) | **nobody yet** | 83 | 10 | | |
| [Hebrew](Hebrew.xlsx) | **nobody yet** | 82 | 12 | | |
| [Hungarian](Hungarian.xlsx) | Dávid Kardos | 84 | 9 | | |
| [Indonesian](Indonesian.xlsx) | Julius Lukman | 83 | 6 | | |
| [Italian](Italian.xlsx) | Andrea Castaldi | 83 | 8 | | |
| [Japanese](Japanese.xlsx) | Yukiko Kimura | 82 | 8 | | |
| [Korean](Korean.xlsx) | **nobody yet** | 82 | none | | |
| [Lao](Lao.xlsx) | **nobody yet** | 82 | 8 | | |
| [Persian](Persian.xlsx) | **nobody yet** | 82 | 9 | | |
| [Polish](Polish.xlsx) | Kamil Kowalik | 83 | 7 | | |
| [Romanian](Romanian.xlsx) | **nobody yet** | 84 | 7 | | |
| [Russian](Russian.xlsx) | Alexander Bondarevskyi | 83 | 12 | | |
| [Slovak](Slovak.xlsx) | **nobody yet** | 84 | 7 | | |
| [Spanish](Spanish.xlsx) | Santos Martinez and Gonzo Fernandez | 83 | 11 | | |
| [Thai](Thai.xlsx) | **nobody yet** | 82 | 10 | | |
| [Turkish](Turkish.xlsx) | **nobody yet** | 83 | 8 | | |
| [Ukrainian](Ukrainian.xlsx) | Alexander Bondarevskyi | 83 | 7 | | |
| [Vietnamese](Vietnamese.xlsx) | **nobody yet** | 83 | 8 | | |

Alexander translates both Russian and Ukrainian.

## A message to send

> Hi (name)! King's Cup is getting a new design, and you helped translate it into (language). There are about 80 short new lines, and a few older ones that changed. An AI wrote the first draft, and I'd love for someone who really speaks (language) to look it over. Everything is in the attached spreadsheet: only write something where the draft sounds wrong. Doing just a part is fine too. Thank you!
