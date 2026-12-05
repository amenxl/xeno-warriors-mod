"""Mikiko's Dark mode (C-soul) textures, from the user's show frames (Dec 2026): his outfits gone near-black with the
reds kept as dark-red edges, and a face of glowing red eyes (black pupils) and a white grin.
Writes <skin>_csoul.png next to each of his skins, mikiko_csoul_face.png, and the story's dark_mikiko NPC look's face."""
from PIL import Image
CH = '/home/claude/xeno-warriors-mod/src/main/resources/assets/xenowarriors/textures/entity/character/'
SKINS = ['mikiko', 'mikiko_s3', 'mikiko_s3b', 'mikiko_origins1', 'mikiko_origins2', 'mikiko_shiyoken', 'mikiko_school']

def dark(c):
    r, g, b, a = c
    if a == 0: return c
    red = max(0, (r - max(g, b)) - 80)
    return (min(255, int(10 + r * 0.10 + red * 0.6)), int(6 + g * 0.08), int(8 + b * 0.08), a)

def skin(name):
    im = Image.open(CH + name + '.png').convert('RGBA'); px = im.load()
    for y in range(im.height):
        for x in range(im.width): px[x, y] = dark(px[x, y])
    im.save(CH + name + '_csoul.png')

def face(grin=True):
    """Big glowing red eyes with black pupils under a dark-red lid line, a white grin, on a dark face (32x32 in the sheet)."""
    out = Image.new('RGBA', (64, 64), (0, 0, 0, 0)); o = out.load()
    for y in range(32):
        for x in range(32): o[x, y] = (22, 12, 14, 255)
    for cx, px_ in ((7.5, 9), (24.5, 23)):                                           # (pupils turned a little inward)
        for y in range(11, 22):
            for x in range(int(cx) - 6, int(cx) + 7):
                dx, dy = (x + .5 - cx - .5) / 4.6, (y + .5 - 16.5) / 4.0
                if dx * dx + dy * dy <= 1: o[x, y] = (235, 24, 28, 255) if dy > -0.55 else (150, 10, 14, 255)
        for y in (15, 16, 17):
            for x in (px_, px_ + 1): o[x, y] = (8, 4, 6, 255)
        for x in range(int(cx) - 5, int(cx) + 6): o[x, 11] = (90, 6, 10, 255)            # the lid line
    if grin:
        for x in range(11, 21):
            o[x, 24] = (8, 4, 6, 255); o[x, 27] = (8, 4, 6, 255)
            o[x, 25] = (245, 245, 245, 255); o[x, 26] = (245, 245, 245, 255) if 12 <= x <= 19 else (8, 4, 6, 255)
        o[10, 25] = (8, 4, 6, 255); o[21, 25] = (8, 4, 6, 255); o[10, 24] = (22, 12, 14, 255)
    out.save(CH + 'mikiko_csoul_face.png')
    return out

if __name__ == '__main__':
    for n in SKINS: skin(n)
    face(); print('ok')
