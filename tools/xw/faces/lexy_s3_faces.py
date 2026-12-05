"""Lexy's Season 3 faces: no more mask (the user's pictures) - every expression of hers with the mask taken off and an open
grin with fangs drawn in -> lexy_s3_face*.png; and fused with Persephone (red eyes) -> lexy_s3fused_face*.png."""
import glob, sys, os
from PIL import Image
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'story'))
CH = '/home/claude/xeno-warriors-mod/src/main/resources/assets/xenowarriors/textures/entity/character/'
SK = (162, 112, 78, 255); SKD = (138, 92, 62, 255)
K, P, PD, W = (24, 14, 18, 255), (232, 112, 122, 255), (150, 40, 58, 255), (250, 250, 252, 255)
GRIN = {23: {x: K for x in range(13, 19)},
        24: {12: K, 13: W, 14: P, 15: P, 16: P, 17: W, 18: W, 19: K},
        25: {12: K, 13: PD, 14: P, 15: P, 16: P, 17: P, 18: PD, 19: K},
        26: {x: K for x in range(13, 19)}}
import colorsys
def gold(r, g, b):
    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255); h *= 360
    return 30 <= h <= 62 and s > 0.3 and v > 0.15
def red(r, g, b):
    v = max(r, g, b) / 255
    return (255, 96, 84) if v > 0.88 else (232, 42, 40) if v > 0.6 else (160, 20, 26) if v > 0.33 else (72, 8, 12)
n = 0
for f in sorted(glob.glob(CH + 'lexy_face*.png')):
    if 'damage' in f: continue
    im = Image.open(f).convert('RGBA'); px = im.load()
    for y in range(21, 30):
        for x in range(2, 30): px[x, y] = SK
    for x in range(2, 30): px[x, 29] = SKD                        # (a little shade under her chin)
    for y, row in GRIN.items():
        for x, c in row.items(): px[x, y] = c
    im.save(f.replace('lexy_face', 'lexy_s3_face'))
    for y in range(8, 24):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a and gold(r, g, b): px[x, y] = red(r, g, b) + (a,)
    im.save(f.replace('lexy_face', 'lexy_s3fused_face')); n += 1
print(n, 'faces each')
