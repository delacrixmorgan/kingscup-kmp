"""
Unfinished: the layout for the new store pictures, not drawn yet. ``python3 pictures.py`` writes a page into build/.
"""

from pathlib import Path

HERE = Path(__file__).parent
FONTS = "../../../../composeApp/src/commonMain/composeResources/font"
CROWN = (
    '<path fill="#FFC933" d="M0 50 76 103 62 150Q101 178 140 150L104 103 150 0 212 77 183 128Q230 162 278 128L249 77 311 0 '
    '357 103 321 150Q360 178 399 150L385 103 461 50 386 258Q230 228 75 258Z"/>'
    '<path fill="#FFC933" d="M77 268Q230 238 384 268L379 288Q230 260 82 288Z"/>'
)
CUP = f'<svg viewBox="0 0 461 603">{CROWN}<path fill="#D24D43" d="M89 300Q230 274 372 300L302 603H159Z"/></svg>'

STYLE = f"""
@font-face {{ font-family: Spartan; src: url({FONTS}/league_spartan_black.ttf); }}
@font-face {{ font-family: Lato; font-weight: 400; src: url({FONTS}/lato_regular.ttf); }}
@font-face {{ font-family: Lato; font-weight: 700; src: url({FONTS}/lato_bold.ttf); }}
* {{ margin: 0; box-sizing: border-box; }}
body {{ background: #222A5E; color: #fff; font: 700 1px Lato; overflow: hidden; position: relative; }}
body > * {{ position: absolute; }}
.sky {{ inset: 0; }}
.text h1 {{ font: 400 1px/1 Spartan; letter-spacing: -.01em; white-space: nowrap; }}
.text h1 b {{ font-weight: 400; color: #FFC933; display: block; }}
.text p {{ font-weight: 700; }}
.device {{ background: #05070F; box-shadow: 0 .05em .14em rgba(5, 7, 25, .55); transform: translate(-50%, -50%) rotate(var(--r)); }}
.device img {{ display: block; width: 100%; }}
.pill {{ border-radius: 9em; white-space: nowrap; display: inline-block; }}
.badge {{ background: #FFC933; color: #1F1330; border-radius: .9em; transform: rotate(-5deg); box-shadow: 0 .4em 1.1em rgba(5, 7, 25, .4); padding: .7em .9em; }}
.badge h2 {{ font: 400 3.1em/1 Spartan; margin: .08em 0 .1em; }}
.badge svg {{ height: 1.05em; margin-right: .22em; vertical-align: -.12em; }}
.badge .no path {{ fill: none; stroke: #1F1330; stroke-width: 34; }}
.badge .yes path {{ fill: #1F1330; }}
.pills span {{ background: #fff; color: #161D4D; margin: 0 .35em .5em 0; padding: .42em .85em .46em; }}
.pills .more {{ background: #FFC933; }}
"""


class Page:
    """One long picture that is cut into [count] pieces of [width] by [height]."""

    def __init__(self, name, width, height, count, screens, corner, bezel=0.026):
        self.name, self.width, self.height, self.count = name, width, height, count
        self.screens, self.corner, self.bezel = screens, corner, bezel
        self.parts = []

    def triangle(self, color, *points):
        path = " ".join(f"{x * self.width:.0f},{y * self.height:.0f}" for x, y in points)
        self.parts.append(f'<svg class="sky" width="100%" height="100%"><polygon fill="{color}" points="{path}"/></svg>')

    def device(self, screen, x, y, width, turn):
        """[x] counts pieces, so 1.5 is the middle of the second one."""
        w = width * self.width
        edge, radius = w * self.bezel, w * self.corner
        self.parts.append(
            f'<div class="device" style="left:{x * self.width:.0f}px;top:{y * self.height:.0f}px;width:{w + 2 * edge:.0f}px;'
            f'padding:{edge:.0f}px;border-radius:{radius + edge:.0f}px;--r:{turn}deg;font-size:{w:.0f}px">'
            f'<img src="../{self.screens}/{screen}.png" style="border-radius:{radius:.0f}px"></div>'
        )

    def text(self, x, y, size, title, accent, body=None, align="left", accent_scale=1.0, more=""):
        """[y] is the top. With align right, [x] is the right edge, and with center the middle."""
        left = {"left": "0", "center": "-50%", "right": "-100%"}[align]
        body = f'<p style="font-size:{size * .3:.0f}px;margin-top:{size * .3:.0f}px">{body}</p>' if body else ""
        self.parts.append(
            f'<div class="text" style="left:{x * self.width:.0f}px;top:{y * self.height:.0f}px;text-align:{align};'
            f'transform:translateX({left})"><h1 style="font-size:{size}px">{title}'
            f'<b style="font-size:{accent_scale}em;margin-top:.06em">{accent}</b></h1>{body}{more}</div>'
        )

    def html(self, x, y, size, html, extra=""):
        self.parts.append(
            f'<div style="left:{x * self.width:.0f}px;top:{y * self.height:.0f}px;font-size:{size}px;{extra}">{html}</div>'
        )

    def write(self):
        folder = HERE / "build"
        folder.mkdir(exist_ok=True)
        size = f"body {{ width: {self.width * self.count}px; height: {self.height}px; }}"
        page = f'<!doctype html><meta charset="utf-8"><style>{STYLE}{size}</style><body>{"".join(self.parts)}</body>'
        (folder / f"{self.name}.html").write_text(page, encoding="utf-8")
        print(self.name, self.width, self.height, self.count)


def logo(height):
    return CUP.replace("<svg", f'<svg style="height:{height}px;display:block"')


def downloads(size):
    return (
        f'<span class="pill" style="font-size:{size:.0f}px;margin-top:.9em;padding:.28em .8em .34em;'
        f'border:.1em solid #FFC933">200,000+ Downloads</span>'
    )


def cards_left(count, kings):
    crown = '<svg class="{}" viewBox="-20 -20 501 300">' + CROWN.split("/>")[0].replace('fill="#FFC933"', "") + "/></svg>"
    crowns = crown.format("yes") * kings + crown.format("no") * (4 - kings)
    return f'<div class="badge">Cards left<h2>{count}</h2>{crowns} {kings} of 4 Kings</div>'


def languages(size, center):
    names = ["English", "Español", "Deutsch", "日本語", "中文"]
    pills = "".join(f'<span class="pill">{name}</span>' for name in names) + '<span class="pill more">+24 more</span>'
    align = "center" if center else "left"
    return f'<div class="pills" style="font-size:{size:.0f}px;margin-top:1.3em;text-align:{align};width:21em">{pills}</div>'


PINK, DARK_PINK = "#FF2E6E", "#E0195A"


def phone_page(name, width, height, screens, corner):
    """Five upright pictures. The sizes are for 1080 wide, and grow with the page."""
    page = Page(name, width, height, 5, screens, corner)
    s = width / 1080
    # Taller pictures keep the same text and larger phones
    page.triangle(DARK_PINK, (0, .73), (.46, 1), (0, 1))
    page.triangle(PINK, (.48, 0), (1.52, 0), (1.12, .27), (.8, .22))
    page.triangle(PINK, (2, .6), (2, 1), (1.38, 1))
    page.triangle(DARK_PINK, (2, .6), (2.62, 1), (2, 1))
    page.triangle(PINK, (2.46, 0), (3.52, 0), (3.02, .33))
    page.triangle(DARK_PINK, (4, .63), (4, 1), (3.42, 1))
    page.triangle(PINK, (4, .63), (4.62, 1), (4, 1))
    page.triangle(PINK, (4.56, 0), (5, 0), (5, .26))

    page.device("never", .93, .285, .54, 14)
    page.html(.135, .075, 10, logo(240 * s))
    page.text(.135, .655, 150 * s, "KING'S CUP", "Beverages not included!", accent_scale=.5, more=downloads(44 * s))

    page.text(1.885, .085, 124 * s, "1 Deck", "Endless Chaos", "Draw a card. Follow the rule. Repeat.", align="right")
    page.device("table", 1.55, .665, .6, 0)
    page.html(1.05, .65, 36 * s, cards_left(TABLE["count"], TABLE["kings"]))

    page.device("chicks", 2.27, .28, .52, -11)
    page.device("mate", 2.74, .335, .52, 12)
    page.text(2.5, .745, 128 * s, "Every Card", "A New Rule", "Classic rules to keep the night wild!", align="center")

    page.text(3.12, .085, 108 * s, "Add Your Own Rules", "Personalised mayhem", accent_scale=.72)
    page.device("decks", 3.33, .62, .5, -7)
    page.device("edit", 3.72, .68, .52, 6)

    page.text(4.5, .085, 122 * s, "29 Languages", "Light &amp; Dark", "Play your way, in your language.", align="center",
              more=languages(34 * s, center=True))
    page.device("light", 4.29, .73, .5, -8)
    page.device("dark", 4.77, .77, .5, 9)
    page.write()


def tablet_page(name, width, height, screens, phones, corner, phone_corner):
    """Five sideways pictures with tablets, and the phone beside them where a card is open."""
    page = Page(name, width, height, 5, screens, corner, bezel=.022)
    s = width / 1920
    page.triangle(DARK_PINK, (0, .57), (.26, 1), (0, 1))
    page.triangle(PINK, (.7, 0), (1.29, 0), (.98, .32))
    page.triangle(PINK, (2, .52), (2, 1), (1.68, 1))
    page.triangle(DARK_PINK, (2, .52), (2.31, 1), (2, 1))
    page.triangle(PINK, (2.71, 0), (3.29, 0), (3.02, .46))
    page.triangle(PINK, (4, .52), (4, 1), (3.68, 1))
    page.triangle(DARK_PINK, (4, .52), (4.31, 1), (4, 1))
    page.triangle(PINK, (4.76, 0), (5, 0), (5, .5))

    page.device("never", .8, .6, .56, 8)
    page.html(.062, .11, 10, logo(220 * s))
    page.text(.062, .4, 150 * s, "KING'S CUP", "Beverages not included!", accent_scale=.5, more=downloads(44 * s))

    page.device("table", 1.33, .62, .56, -3)
    page.html(1.075, .1, 34 * s, cards_left(TABLET_TABLE["count"], TABLET_TABLE["kings"]))
    page.text(1.94, .28, 118 * s, "1 Deck", "Endless Chaos", "Draw a card. Follow the rule. Repeat.", align="right")

    page.text(2.062, .27, 128 * s, "Every Card", "A New Rule", "Classic rules to keep the night wild!")
    page.device("mate", 2.78, .6, .56, 9)

    page.device("edit", 3.3, .6, .56, -5)
    page.text(3.63, .27, 112 * s, "Add Your<br>Own Rules", "Personalised mayhem", accent_scale=.6)

    page.text(4.062, .17, 122 * s, "29 Languages", "Light &amp; Dark", "Play your way, in your language.",
              more=languages(36 * s, center=False))
    page.device("light", 4.72, .4, .5, 7)
    page.device("dark", 4.86, .87, .5, 7)
    page.write()


# What the game in the picture of the table shows
TABLE = {"count": 31, "kings": 2}
TABLET_TABLE = {"count": 31, "kings": 2}

if __name__ == "__main__":
    phone_page("playstore-phone", 1080, 1920, "android", .1)
