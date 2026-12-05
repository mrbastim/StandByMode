"""Derive Android resources from the reviewed raster, without redrawing its artwork.

Requires Pillow. Run from repository root: python tools/prepare_icon.py /path/to/source.png
"""
from pathlib import Path
import math
import argparse
from PIL import Image, ImageChops, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'app/src/main/res'
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('source', type=Path, help='Local original icon artwork (not tracked in Git)')
args = parser.parse_args()
OUTPUT = ROOT / 'tools/output'
source = Image.open(args.source).convert('L')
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
# The current mask preview shows rounded, circular and themed icons.
canvas = Image.new('RGBA', (864, 288), (38,38,38,255))
for i in range(3):
    pic = legacy(256, circular=i>0)
    if i == 2:
        pixels = []
        for tone, _, _, opacity in pic.getdata():
            rgb = [quantize(light*(1-tone/255)+dark*tone/255)
                   for light, dark in zip((215,225,230),(35,45,50))]
            pixels.append((*rgb,opacity))
        pic.putdata(pixels)
    canvas.alpha_composite(pic, (16+i*288,16))
OUTPUT.mkdir(parents=True, exist_ok=True)
canvas.convert('RGB').save(OUTPUT / 'icon-masks-preview.png')
