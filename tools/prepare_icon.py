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
# Retain the reviewed extraction and original resampling as the source layer.
# The clock hand pivot, not the composition's bounding box, is the new anchor.
cx, cy = 627, 620
radius = max(math.hypot(x-cx, y-cy) for y in range(source.height)
             for x in range(source.width) if alpha.getpixel((x, y)) > 0)
scale = 318 / radius
n = round(source.width * scale)
origin_x, origin_y = round(540-cx*scale), round(540-cy*scale)
extracted = Image.new('RGBA', (1080, 1080))
extracted.alpha_composite(art.resize((n, n), Image.Resampling.LANCZOS),
                         (origin_x, origin_y))
a = extracted.getchannel('A')
anchor_x = origin_x + 624 * n / source.width
anchor_y = origin_y + 580 * n / source.height
extent = max(math.hypot(x-anchor_x, y-anchor_y)
             for y in range(1080) for x in range(1080) if a.getpixel((x,y)) > 0)
# 31.6dp radius plus margin for interpolation, inside the 33dp safe circle.
fit = 316 / extent

def sample(layer, x, y):
    ix, iy = math.floor(x), math.floor(y)
    fx, fy = x-ix, y-iy
    def at(i, j):
        return layer.getpixel((i,j)) if 0 <= i < 1080 and 0 <= j < 1080 else 0
    return ((at(ix,iy)*(1-fx)+at(ix+1,iy)*fx)*(1-fy)
            +(at(ix,iy+1)*(1-fx)+at(ix+1,iy+1)*fx)*fy)

def quantize(v):
    return min(255, max(0, math.floor(v+0.5)))

centered = Image.new('L', (1080, 1080))
centered.putdata([quantize(sample(a, anchor_x+(x-540)/fit, anchor_y+(y-540)/fit))
                  for y in range(1080) for x in range(1080)])
fg = Image.new('RGBA', (1080, 1080), (255,255,255,0))
fg.putalpha(centered)
fg.save(RES / 'drawable-nodpi/ic_launcher_foreground.png')
base = Image.new('RGBA', fg.size, 'black')
base.alpha_composite(fg)
visible = base.crop((180, 180, 900, 900))

def legacy(size, circular=False):
    """Sample the same centered layer and mask with antialiased pixel coverage."""
    pic = Image.new('RGBA', (size, size))
    samples = max(2, min(8, math.ceil(720/size)))
    radius = 156/720
    pixels = []
    for y in range(size):
        for x in range(size):
            grey = mask_count = 0
            for sy in range(samples):
                for sx in range(samples):
                    u = (x+(sx+.5)/samples)/size
                    v = (y+(sy+.5)/samples)/size
                    inside = (math.hypot(u-.5, v-.5) <= .5 if circular else
                              math.hypot(max(0, abs(u-.5)-(.5-radius)),
                                         max(0, abs(v-.5)-(.5-radius))) <= radius)
                    if inside:
                        mask_count += 1
                        grey += sample(centered, 180+720*u-.5, 180+720*v-.5)
            tone = quantize(grey/mask_count) if mask_count else 0
            opacity = quantize(255*mask_count/(samples*samples))
            pixels.append((tone,tone,tone,opacity))
    pic.putdata(pixels)
    return pic

legacy(448).save(RES / 'drawable-nodpi/about_app_icon.png')
for density, size in [('mdpi', 48), ('hdpi', 72), ('xhdpi', 96), ('xxhdpi', 144), ('xxxhdpi', 192)]:
    folder = RES / f'mipmap-{density}'
    legacy(size).save(folder / 'ic_launcher.png')
    legacy(size, circular=True).save(folder / 'ic_launcher_round.png')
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
