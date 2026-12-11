"""Blend the login illustration into white with a soft elliptical feather.

The artwork ships with a lavender backdrop. Fading only the outer elliptical
margin (baked here) removes the visible rectangular edge, so the CSS can place
it on a white page without any mask or filter trick.
"""
import math
from PIL import Image

SRC = "assets/login-illustration.src.jpg"
DST = "web/assets/login-illustration.jpg"

im = Image.open(SRC).convert("RGB")
w, h = im.size
px = im.load()

cx, cy = w / 2.0, h * 0.5
rx, ry = w * 0.56, h * 0.585
inner, outer = 0.72, 1.0

out = Image.new("RGB", (w, h), (255, 255, 255))
dst = out.load()

for y in range(h):
    ny = (y - cy) / ry
    for x in range(w):
        nx = (x - cx) / rx
        r = math.sqrt(nx * nx + ny * ny)
        if r <= inner:
            a = 1.0
        elif r >= outer:
            a = 0.0
        else:
            t = (r - inner) / (outer - inner)
            a = 1.0 - (t * t * (3.0 - 2.0 * t))
        r0, g0, b0 = px[x, y]
        # lift the backdrop toward white so it reads as page, not as a card
        r0 = min(255, int(r0 * 1.13))
        g0 = min(255, int(g0 * 1.13))
        b0 = min(255, int(b0 * 1.13))
        dst[x, y] = (
            int(r0 * a + 255 * (1 - a)),
            int(g0 * a + 255 * (1 - a)),
            int(b0 * a + 255 * (1 - a)),
        )

out.save(DST, quality=93, subsampling=0)
print("saved", DST, out.size)
