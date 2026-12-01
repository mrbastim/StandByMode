"""Derive Android resources from the reviewed raster, without redrawing its artwork.

Requires Pillow. Run from repository root: python tools/prepare_icon.py
"""
from pathlib import Path
import math
from PIL import Image, ImageChops, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'app/src/main/res'
DOC = ROOT / 'docs/design/about-and-icon'
source = Image.open(DOC / 'approved-reference.png').convert('L')
# Exclude the presentation tile/rim, retaining clock endpoints and both hills.
mask = Image.new('L', source.size)
ImageDraw.Draw(mask).rectangle((180, 210, 1040, 1000), fill=255)
alpha = ImageChops.multiply(source.point(lambda v: max(0, round((v - 40) * 255 / 215))), mask)
art = Image.new('RGBA', source.size, (255, 255, 255, 0))
art.putalpha(alpha)
cx, cy = 627, 620
radius = max(math.hypot(x-cx, y-cy) for y in range(source.height)
             for x in range(source.width) if alpha.getpixel((x, y)) > 0)
# Central 66dp circle in a 108dp canvas, with an additional 1.2dp margin.
scale = 318 / radius
n = round(source.width * scale)
fg = Image.new('RGBA', (1080, 1080))
fg.alpha_composite(art.resize((n, n), Image.Resampling.LANCZOS),
                   (round(540-cx*scale), round(540-cy*scale)))
for name in ['ic_launcher_foreground']:
    fg.save(RES / f'drawable-nodpi/{name}.png')
base = Image.new('RGBA', fg.size, 'black')
base.alpha_composite(fg)
visible = base.crop((180, 180, 900, 900))
rounded = Image.new('L', (720, 720))
ImageDraw.Draw(rounded).rounded_rectangle((0, 0, 719, 719), radius=156, fill=255)
about = visible.copy()
about.putalpha(rounded)
about.resize((448, 448), Image.Resampling.LANCZOS).save(RES / 'drawable-nodpi/about_app_icon.png')
for density, size in [('mdpi', 48), ('hdpi', 72), ('xhdpi', 96), ('xxhdpi', 144), ('xxxhdpi', 192)]:
    p = RES / f'mipmap-{density}'
    about.resize((size, size), Image.Resampling.LANCZOS).save(p / 'ic_launcher.png')
    circle = Image.new('L', (720, 720))
    ImageDraw.Draw(circle).ellipse((0, 0, 719, 719), fill=255)
    icon = visible.copy()
    icon.putalpha(circle)
    icon.resize((size, size), Image.Resampling.LANCZOS).save(p / 'ic_launcher_round.png')
canvas = Image.new('RGB', (1400, 450), (38, 38, 38))
draw = ImageDraw.Draw(canvas)
for i, (label, kind) in enumerate([('Approved source', 'source'), ('Adaptive rounded', 'rounded'),
                                    ('Adaptive circle', 'circle'), ('Themed icon', 'theme')]):
    x = 25 + i*350
    draw.text((x, 20), label, fill='white')
    if kind == 'source':
        pic = Image.open(DOC / 'approved-reference.png').convert('RGBA').resize((320, 320))
    else:
        pic = visible.resize((320, 320))
        m = Image.new('L', (320, 320))
        md = ImageDraw.Draw(m)
        if kind == 'rounded':
            md.rounded_rectangle((0, 0, 319, 319), radius=70, fill=255)
        else:
            md.ellipse((0, 0, 319, 319), fill=255)
        if kind == 'theme':
            a = fg.getchannel('A').crop((180, 180, 900, 900)).resize((320, 320))
            pic = Image.new('RGBA', (320, 320), (215, 225, 230))
            pic.paste((35, 45, 50), (0, 0, 320, 320), a)
        pic.putalpha(m)
    canvas.paste(pic, (x, 65), pic)
canvas.save(DOC / 'icon-masks-preview.png')
