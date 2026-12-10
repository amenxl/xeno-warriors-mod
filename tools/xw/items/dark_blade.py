"""Mikiko's Dark Blade, from the user's picture: a jagged black crystal blade of faceted dark planes, a crimson outline
(glowing faintly), a thin crimson-striped grip ending in a hooked pommel. The picture's blade is turned to the handheld
diagonal (tip up and right), cut to a 64x64 sprite (four facet tones and the crimson edge), and built in 3D from it:
every row of the sprite is extruded, thicker toward the middle (bevelled edges), the outline thin and lit.
The inventory shows the flat sprite (forge:separate_transforms).
Run: python3 dark_blade.py <the picture>   (its background a flat green)"""
import json, math, sys, os
from PIL import Image, ImageOps
RES = '/home/claude/xeno-warriors-mod/src/main/resources/assets/xenowarriors/'
N = 64
EDGE = (120, 14, 52)
TONES = [(10, 9, 12), (24, 23, 28), (42, 41, 48), (62, 61, 70)]

def sprite(src):
    im = Image.open(src).convert('RGBA'); p = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = p[x, y]
            if g > 90 and g > r + 30 and g > b + 30: p[x, y] = (0, 0, 0, 0)
    bb = im.getbbox()
    # its axis, pommel (bottom right) to tip (top left): turned so the tip's up and right at 45 degrees
    im = ImageOps.mirror(im)
    ang = math.degrees(math.atan2(bb[3] - bb[1] - 2, bb[2] - bb[0] - 20)) - 45
    im = im.rotate(-ang, resample=Image.BICUBIC, expand=True)
    im = im.crop(im.getbbox())
    s = max(im.size); sq = Image.new('RGBA', (s, s), (0, 0, 0, 0)); sq.paste(im, ((s - im.width) // 2, (s - im.height) // 2))
    t = sq.resize((N, N), Image.LANCZOS); q = t.load()
    for y in range(N):
        for x in range(N):
            r, g, b, a = q[x, y]
            q[x, y] = (r, g, b, 255) if a > 110 else (0, 0, 0, 0)
    out = t.copy(); o = out.load()
    op = lambda x, y: 0 <= x < N and 0 <= y < N and q[x, y][3] > 0
    for y in range(N):
        for x in range(N):
            if not op(x, y): continue
            r, g, b, a = q[x, y]
            if any(not op(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))): o[x, y] = EDGE + (255,); continue
            l = (r + g + b) / 3
            if r > g + 25: l = min(l, 20)
            o[x, y] = TONES[0 if l < 16 else 1 if l < 30 else 2 if l < 48 else 3] + (255,)
    return out

def depth(im):
    """How far each pixel is from the outline (0 the outline itself, -1 empty)."""
    p = im.load(); d = [[-1] * N for _ in range(N)]
    from collections import deque
    dq = deque()
    for y in range(N):
        for x in range(N):
            if p[x, y][3] == 0: continue
            if p[x, y][:3] == EDGE: d[y][x] = 0; dq.append((x, y))
    while dq:
        x, y = dq.popleft()
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            X, Y = x + dx, y + dy
            if 0 <= X < N and 0 <= Y < N and p[X, Y][3] and d[Y][X] < 0: d[Y][X] = d[y][x] + 1; dq.append((X, Y))
    return d

HALF = {0: 0.35, 1: 0.6, 2: 0.8}                         # (half the thickness, by how deep in: bevelled)

def model(im):
    d = depth(im); els = []
    u = 16 / N
    for y in range(N):
        x = 0
        while x < N:
            if d[y][x] < 0: x += 1; continue
            c = min(2, d[y][x]); x0 = x
            while x < N and d[y][x] >= 0 and min(2, d[y][x]) == c: x += 1
            h = HALF[c]
            Y0, Y1 = 16 - (y + 1) * u, 16 - y * u
            uv = [x0 * u, y * u, x * u, (y + 1) * u]
            px = lambda i: [i * u, y * u, (i + 1) * u, (y + 1) * u]
            f = {'south': {'uv': uv, 'texture': '#t'}, 'north': {'uv': [uv[2], uv[1], uv[0], uv[3]], 'texture': '#t'},
                 'up': {'uv': uv, 'texture': '#t'}, 'down': {'uv': uv, 'texture': '#t'},
                 'west': {'uv': px(x0), 'texture': '#t'}, 'east': {'uv': px(x - 1), 'texture': '#t'}}
            e = {'from': [round(x0 * u, 4), round(Y0, 4), round(8 - h, 4)], 'to': [round(x * u, 4), round(Y1, 4), round(8 + h, 4)], 'faces': f}
            if c == 0:                                             # (the crimson outline glows a little)
                for k in f.values(): k['forge_data'] = {'block_light': 9, 'sky_light': 9}
            els.append(e)
    return els

def main():
    src = sys.argv[1] if len(sys.argv) > 1 else '/mnt/user-data/attachments/b2fe60cb-fd40-5a94-8ee2-7d1a501fd998/df26b50d-image.png'
    im = sprite(src)
    im.save(RES + 'textures/item/dark_blade.png')
    if os.path.exists(RES + 'textures/item/dark_blade_3d.png'): os.remove(RES + 'textures/item/dark_blade_3d.png')
    old = json.load(open(RES + 'models/item/3d/dark_blade.json'))
    display = old.get('display', {})
    three = {'credit': "Xeno Warriors - Mikiko's Dark Blade, from the user's picture (tools/xw/items/dark_blade.py)",  # (no parent: an item/generated one would throw the cubes away - invisible in hand)
            
             'texture_size': [N, N], 'textures': {'t': 'xenowarriors:item/dark_blade', 'particle': 'xenowarriors:item/dark_blade'}, 'elements': model(im), 'display': display}
    flat = {'parent': 'minecraft:item/handheld', 'textures': {'layer0': 'xenowarriors:item/dark_blade'}}
    json.dump(three, open(RES + 'models/item/3d/dark_blade.json', 'w'), separators=(',', ':'))
    json.dump({'credit': "Xeno Warriors (the user's picture)", 'loader': 'forge:separate_transforms', 'gui_light': 'front', 'textures': {'particle': 'xenowarriors:item/dark_blade'},
               'base': {'parent': 'xenowarriors:item/3d/dark_blade'},
               'perspectives': {'gui': flat, 'fixed': flat, 'ground': flat}}, open(RES + 'models/item/dark_blade.json', 'w'), indent=1)
    print('elements', len(three['elements']))

main()
