# /// script
# requires-python = ">=3.10"
# dependencies = ["fonttools==4.62.1", "brotli==1.2.0"]
# ///
"""Makes emoji.woff2, with the emoji of the rules and the flags in the list of languages. Everything else comes from the fallback fonts.

Not part of the build, because the tool that subset.mjs uses can't keep the colours. The build stops when an emoji is missing here.
Then run this from the project folder, with https://docs.astral.sh/uv installed, and commit the new font:

    uv run composeApp/webFonts/emoji.py
"""
import hashlib
import re
import unicodedata
import urllib.request
from io import BytesIO
from pathlib import Path

from fontTools import subset
from fontTools.ttLib import TTFont

SOURCE = "https://raw.githubusercontent.com/google/fonts/ba5b6e57f9ba58c967fbe54dafb5eaa12fcc77c9/ofl/notocoloremoji/NotoColorEmoji-Regular.ttf"
SHA_256 = "4d82a18d8d95f60ba883ce242bbadbf84a576e987745dd7ba38d71c67cff2d73"
FOLDER = Path(__file__).parent
KOTLIN = FOLDER.parent / "src/commonMain/kotlin/com/delacrixmorgan/kingscup"
TEXTS = [
    FOLDER.parent / "src/commonMain/composeResources/values/strings.xml",
    KOTLIN / "ui/component/AnimatedEmoji.kt",
    KOTLIN / "ui/decks/EditedRule.kt",
    KOTLIN / "data/card/model/Card.kt",
    KOTLIN / "data/preferences/model/LocalePreference.kt",
]


def is_emoji(character: str) -> bool:
    return unicodedata.category(character) in ("So", "Sk") and ord(character) > 0x2122 or character == "\uFE0F"


def is_flag_letter(character: str) -> bool:
    return 0x1F1E6 <= ord(character) <= 0x1F1FF


text = "".join(path.read_text("utf-8") for path in TEXTS)
text = re.sub(r"\\u([0-9a-fA-F]{4})", lambda match: chr(int(match[1], 16)), text)
text = text.encode("utf-16", "surrogatepass").decode("utf-16")  # Kotlin writes an emoji as two characters
emoji = {character for character in text if is_emoji(character)}
flags = {(ord(a), ord(b)) for a, b in zip(text, text[1:]) if is_flag_letter(a) and is_flag_letter(b)}

data = urllib.request.urlopen(SOURCE).read()
if hashlib.sha256(data).hexdigest() != SHA_256:
    raise SystemExit(f"{SOURCE} is a different file than before")
font = TTFont(BytesIO(data))
del font["SVG "]  # The same pictures again, for browsers. Compose uses the other ones

# The font has a flag for every pair of letters. Without this, all combinations of the letters in our flags would stay
letters = {name: code for code, name in font.getBestCmap().items() if is_flag_letter(chr(code))}
for lookup in font["GSUB"].table.LookupList.Lookup:
    for table in lookup.SubTable:
        table = getattr(table, "ExtSubTable", table)
        for first, ligatures in getattr(table, "ligatures", {}).items():
            if first in letters:
                pairs = [ligature for ligature in ligatures if len(ligature.Component) == 1]
                ligatures[:] = [ligature for ligature in pairs if (letters[first], letters.get(ligature.Component[0])) in flags]

options = subset.Options(flavor="woff2", hinting=False, name_IDs=["*"], layout_features=["*"])
subsetter = subset.Subsetter(options)
subsetter.populate(text="".join(emoji))
subsetter.subset(font)
target = FOLDER / "emoji.woff2"
subset.save_font(font, target, options)
print(f"{len(emoji)} characters and {len(flags)} flags, {target.stat().st_size // 1024} KB")
