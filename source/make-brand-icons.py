# Tesseract CAD Tools icons (logo kit, Dec 2026).
#   App icon (phone home screen / app list): the 3D red-lacquer TC, close-up (brand/tc/tc-icon-3d-layer.png).
#   Small or one-colour places: the flat TC plan mark from TC_App.svg (red #f12032): browser tab (favicon.ico from
#   the kit), the app's top bar (mark.svg.txt -> part1.html) and Android's themed (monochrome) icon layer.
#   python3 brand/make-brand-icons.py site            -> web icons into site/
#   python3 brand/make-brand-icons.py site android    -> also android/res/mipmap-*/ic_launcher_{fg,mono}.png
from PIL import Image, ImageDraw
import os, sys, shutil

HERE = os.path.dirname(os.path.abspath(__file__))
LAYER = Image.open(os.path.join(HERE, 'tc', 'tc-icon-3d-layer.png')).convert('RGB')  # one 108 dp adaptive layer
T_POLY = [(20.5, 56.5), (93.5, 56.5), (93.5, 135.5), (80.5, 135.5), (80.5, 69.5), (20.5, 69.5)]
C_POLY = [(101.5, 56.5), (171.5, 56.5), (171.5, 69.5), (114.5, 69.5), (114.5, 122.5), (171.5, 122.5), (171.5, 135.5), (101.5, 135.5)]

def cut3d(size, frac):
    """The middle `frac` of the 3D layer (2/3 = what a launcher shows), as a size x size icon."""
    L = LAYER.size[0]; s = L * frac; o = (L - s) / 2
    return LAYER.crop((round(o), round(o), round(o + s), round(o + s))).resize((size, size), Image.LANCZOS)

def flat(size, scale, bg, fg, mode='RGB'):
    S = size * 4; im = Image.new(mode, (S, S), bg); d = ImageDraw.Draw(im)
    k = S / 192 * scale; o = S / 2 - 96 * k
    for poly in (T_POLY, C_POLY):
        d.polygon([(o + x * k, o + y * k) for x, y in poly], fill=fg)
    return im.resize((size, size), Image.LANCZOS)

def svg_mark(box=28, width=23):
    vb = 151 * box / width; o = 96 - vb / 2
    pts = lambda p: ' '.join(f'{x:g},{y:g}' for x, y in p)
    return f'<svg viewBox="{o:.2f} {o:.2f} {vb:.2f} {vb:.2f}"><polygon points="{pts(T_POLY)}"/><polygon points="{pts(C_POLY)}"/></svg>'

out = sys.argv[1] if len(sys.argv) > 1 else 'site'
cut3d(192, 2 / 3).save(f'{out}/icon-192.png')
cut3d(512, 2 / 3).save(f'{out}/icon-512.png')
cut3d(512, 2 / 3 * 1.25).save(f'{out}/icon-maskable-512.png')   # the visible design sits inside the 80 % safe circle
cut3d(180, 2 / 3).save(f'{out}/apple-touch-icon.png')
shutil.copy(os.path.join(HERE, 'tc', 'favicon.ico'), f'{out}/favicon.ico')   # flat, 16/32/48 from the kit

if len(sys.argv) > 2:  # Android adaptive icon: 3D foreground (full bleed) on #131213; flat mark for themed icons
    res = os.path.join(sys.argv[2], 'res')
    for dpi, px in (('mdpi', 108), ('hdpi', 162), ('xhdpi', 216), ('xxhdpi', 324), ('xxxhdpi', 432)):
        d = os.path.join(res, f'mipmap-{dpi}')
        cut3d(px, 1).save(os.path.join(d, 'ic_launcher_fg.png'))
        flat(px, 0.64, (0, 0, 0, 0), (255, 255, 255, 255), 'RGBA').save(os.path.join(d, 'ic_launcher_mono.png'))

open(os.path.join(HERE, 'mark.svg.txt'), 'w').write(svg_mark() + '\n')
