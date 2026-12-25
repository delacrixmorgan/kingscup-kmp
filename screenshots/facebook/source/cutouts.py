# Cuts the 2026 emoji shapes out of the app's screens (needs Pillow): python3 cutouts.py
from PIL import Image, ImageDraw, ImageFilter, ImageChops
A = '../../archived/2026/'
for name, f in (('diamond', '6_never_have_i_ever'), ('clover', '7_thumb_master'), ('dancer', '5_chicks'), ('hands', '8_mate')):
    im = Image.open(f'{A}{f}.png').convert('RGB').crop((40, 280, 1040, 1310)); bg = im.getpixel((3, 3))
    mark = im.copy(); ImageDraw.floodfill(mark, (3, 3), (0, 255, 0), thresh=60)
    # anything the flood did not reach is the shape, softened by a pixel
    mask = ImageChops.difference(mark, Image.new('RGB', im.size, (0, 255, 0))).convert('L').point(lambda v: 255 if v > 8 else 0).filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(1))
    im.putalpha(mask); im = im.crop(mask.point(lambda v: 255 if v > 128 else 0).getbbox()); im.save(f'cutouts/{name}.png'); print(name, im.size, bg)

# Each era's logo as a sticker with a white edge. 2017 is cut out of the store icon; 2020 and 2026 are the app's own files, from the git history.
def store_icon():
    im = Image.open("../../archived/2017/00 - King's Cup 2017 Icon.png").convert('RGB').crop((143, 69, 371, 401)); bg = (40, 50, 78)
    im = im.resize((im.width * 3, im.height * 3), Image.LANCZOS)
    far = ImageChops.difference(im, Image.new('RGB', im.size, bg)).split()
    im.putalpha(ImageChops.lighter(ImageChops.lighter(*far[:2]), far[2]).point(lambda v: min(255, max(0, (v - 40) * 4))))
    return im.crop(im.getchannel('A').getbbox())
for era, im in ((2017, store_icon()), (2020, Image.open('logos/2020.webp')), (2026, Image.open('logos/2026.webp'))):
    im = im.convert('RGBA'); im = im.resize((round(im.width * 800 / im.height), 800), Image.LANCZOS); pad, edge = 60, 22
    art = Image.new('RGBA', (im.width + 2 * pad, 800 + 2 * pad)); art.paste(im, (pad, pad)); a = art.getchannel('A').point(lambda v: 255 if v > 128 else 0)
    disc = Image.new('L', art.size); d = ImageDraw.Draw(disc); px = a.load()
    for y in range(0, a.height, 2):
        for x in range(0, a.width, 2):
            if px[x, y] and not (px[x - 2, y] and px[x + 2, y] and px[x, y - 2] and px[x, y + 2]): d.ellipse((x - edge, y - edge, x + edge, y + edge), fill=255)
    disc = ImageChops.lighter(disc, a).filter(ImageFilter.GaussianBlur(1.2))
    out = Image.new('RGBA', art.size, (255, 255, 255, 0)); out.putalpha(disc)
    if era == 2017:  # its crown is line work, so the gaps keep the navy it was drawn on
        gaps = a.copy(); ImageDraw.floodfill(gaps, (0, 0), 128); solid = gaps.point(lambda v: 0 if v == 128 else 255).filter(ImageFilter.GaussianBlur(1))
        navy = Image.new('RGBA', art.size, (40, 50, 78, 255)); navy.putalpha(solid); out.putalpha(ImageChops.lighter(disc, solid)); out = Image.alpha_composite(out, navy)
    Image.alpha_composite(out, art).save(f'cutouts/logo_{era}.png'); print(era, art.size)
