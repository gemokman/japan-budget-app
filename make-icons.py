"""Draws the app icon: a red Japanese sun with a yellow yen sign on the dark olive theme colour.
Usage: python -I make-icons.py <output-folder>
Writes icon-192.png, icon-512.png (web, also used as maskable) and
ic_fg.png (transparent Android adaptive-icon foreground, 432x432)."""
import sys, os
from PIL import Image, ImageDraw

BG = (0x40, 0x3F, 0x3D, 255)    # app background
SUN = (0xE8, 0x45, 0x3C, 255)   # vermilion
YEN = (0xFF, 0xF3, 0xA0, 255)   # app accent yellow
SS = 4                          # supersampling for smooth edges


def draw(size, sun_r, bg):
    S = size * SS
    im = Image.new("RGBA", (S, S), BG if bg else (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    cx = cy = S / 2
    r = sun_r * S
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=SUN)

    w = 0.165 * r
    def line(x1, y1, x2, y2):
        p1, p2 = (cx + x1 * r, cy + y1 * r), (cx + x2 * r, cy + y2 * r)
        d.line([p1, p2], fill=YEN, width=round(w))
        for x, y in (p1, p2):
            d.ellipse([x - w / 2, y - w / 2, x + w / 2, y + w / 2], fill=YEN)

    oy = -0.03                               # optical centring
    line(-0.46, -0.52 + oy, 0, 0.0 + oy)     # left arm
    line(0.46, -0.52 + oy, 0, 0.0 + oy)      # right arm
    line(0, 0.0 + oy, 0, 0.60 + oy)          # stem
    line(-0.36, 0.12 + oy, 0.36, 0.12 + oy)  # upper bar
    line(-0.36, 0.36 + oy, 0.36, 0.36 + oy)  # lower bar
    return im.resize((size, size), Image.LANCZOS)


out = sys.argv[1]
os.makedirs(out, exist_ok=True)
# Web icons: sun fits inside the 80% maskable safe zone, so one image serves "any" and "maskable".
draw(192, 0.36, True).save(os.path.join(out, "icon-192.png"), optimize=True)
draw(512, 0.36, True).save(os.path.join(out, "icon-512.png"), optimize=True)
# Android adaptive foreground (108dp canvas, ~66dp visible circle): sun radius 30dp.
draw(432, 30 / 108, False).save(os.path.join(out, "ic_fg.png"), optimize=True)
# Home-screen widget icon: just the sun, filling the image (goes in android/res/drawable-nodpi/).
draw(144, 0.5, False).save(os.path.join(out, "widget_icon.png"), optimize=True)
print("icons written to", out)
