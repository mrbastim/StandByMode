"""Validate shipped icon geometry and legacy density outputs."""
import math
from statistics import median
from pathlib import Path
import unittest
from PIL import Image
R=Path(__file__).resolve().parents[1]/'app/src/main/res'
class IconAssetsTest(unittest.TestCase):
 def test_artwork_stays_in_safe_circle_with_transparent_outer_margin(self):
  a=Image.open(R/'drawable-nodpi/ic_launcher_foreground.png').getchannel('A')
  self.assertEqual(a.size,(1080,1080))
  pixels=a.load()
  radius=max(math.hypot(x-540,y-540) for y in range(1080) for x in range(1080) if pixels[x,y]>8)
  self.assertLessEqual(radius,330)
  self.assertGreater(radius,240)
  self.assertEqual(a.getpixel((0,0)),0)
 def test_clock_arc_is_optically_centered(self):
  a=Image.open(R/'drawable-nodpi/ic_launcher_foreground.png').getchannel('A')
  pixels=a.load()
  bright=[(x,y) for y in range(1080) for x in range(1080) if pixels[x,y]>=230]
  left=min(x for x,y in bright); right=max(x for x,y in bright)
  left_y=median(y for x,y in bright if x<=left+3)
  right_y=median(y for x,y in bright if x>=right-3)
  self.assertAlmostEqual((left+right)/2,540,delta=12)
  self.assertAlmostEqual((left_y+right_y)/2,540,delta=12)
 def test_legacy_density_and_round_corners(self):
  for density,n in [('mdpi',48),('hdpi',72),('xhdpi',96),('xxhdpi',144),('xxxhdpi',192)]:
   for name in ['ic_launcher','ic_launcher_round']:
    im=Image.open(R/f'mipmap-{density}/{name}.png')
    self.assertEqual(im.size,(n,n))
    self.assertEqual(im.getpixel((0,0))[3],0)
 def test_monochrome_alias_uses_alpha_artwork(self):
  self.assertIn('@drawable/ic_launcher_foreground',(R/'values/launcher.xml').read_text())
  for name in ['ic_launcher','ic_launcher_round']:
   self.assertIn('@drawable/ic_launcher_monochrome',(R/f'mipmap-anydpi/{name}.xml').read_text())
if __name__=='__main__': unittest.main()
