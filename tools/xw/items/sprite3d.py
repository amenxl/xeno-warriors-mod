"""3D held models for the mod's flat weapons, built from their own sprites (as Mikiko's Dark Blade was): each row of the
sprite extruded, thicker toward the middle (bevelled edges), so in hand it has real depth; strong red bits glow a
little. The inventory keeps the flat sprite (forge:separate_transforms). The sprites are already drawn on the handheld
diagonal, so the 3D model sits exactly where the flat one did (vanilla handheld transforms).
Run: python3 -I sprite3d.py name [name ...]"""
import json, sys
from collections import deque
from PIL import Image
RES = '/home/claude/xeno-warriors-mod/src/main/resources/assets/xenowarriors/'
HALF = {0: 0.3, 1: 0.55, 2: 0.75, 3: 0.9}                 # half the thickness (16ths of a block) by how far in from the edge
GLOW = {'aioni_guitar', 'soul_dark_blade'}
HANDHELD = {"thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
            "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
            "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
            "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]}}


def depth(p, N):
    d = [[-1] * N for _ in range(N)]
    dq = deque()
    op = lambda x, y: 0 <= x < N and 0 <= y < N and p[x, y][3] > 0
    for y in range(N):
        for x in range(N):
            if op(x, y) and any(not op(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                d[y][x] = 0; dq.append((x, y))
    while dq:
        x, y = dq.popleft()
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            X, Y = x + dx, y + dy
            if op(X, Y) and d[Y][X] < 0: d[Y][X] = d[y][x] + 1; dq.append((X, Y))
    return d


def build(name):
    im = Image.open(RES + f'textures/item/{name}.png').convert('RGBA')
    N = im.width
    p = im.load()
    for y in range(N):
        for x in range(N):
            if p[x, y][3] < 100: p[x, y] = (0, 0, 0, 0)
    d = depth(p, N)
    u = 16 / N
    top = max(HALF)
    glow = lambda c: name in GLOW and c[0] > 140 and c[1] < 90 and c[2] < 100
    els = []
    for y in range(N):
        x = 0
        while x < N:
            if d[y][x] < 0: x += 1; continue
            c = min(top, d[y][x]); g = glow(p[x, y]); x0 = x
            while x < N and d[y][x] >= 0 and min(top, d[y][x]) == c and glow(p[x, y]) == g: x += 1
            h = HALF[c]
            Y0, Y1 = 16 - (y + 1) * u, 16 - y * u
            uv = [x0 * u, y * u, x * u, (y + 1) * u]
            px = lambda i: [i * u, y * u, (i + 1) * u, (y + 1) * u]
            f = {'south': {'uv': uv, 'texture': '#t'}, 'north': {'uv': [uv[2], uv[1], uv[0], uv[3]], 'texture': '#t'},
                 'up': {'uv': uv, 'texture': '#t'}, 'down': {'uv': uv, 'texture': '#t'},
                 'west': {'uv': px(x0), 'texture': '#t'}, 'east': {'uv': px(x - 1), 'texture': '#t'}}
            if g:
                for k in f.values(): k['forge_data'] = {'block_light': 9, 'sky_light': 9}
            els.append({'from': [round(x0 * u, 4), round(Y0, 4), round(8 - h, 4)], 'to': [round(x * u, 4), round(Y1, 4), round(8 + h, 4)], 'faces': f})
    old = json.load(open(RES + f'models/item/{name}.json'))
    three = {'credit': f"Xeno Warriors - from the {name} sprite (tools/xw/items/sprite3d.py)", 'texture_size': [N, N],
             'textures': {'t': f'xenowarriors:item/{name}', 'particle': f'xenowarriors:item/{name}'}, 'elements': els, 'display': old.get('display', HANDHELD)}   # (its own hand transforms, as the flat one had)
    json.dump(three, open(RES + f'models/item/3d/{name}.json', 'w'), separators=(',', ':'))
    flat = {'parent': 'minecraft:item/handheld', 'textures': {'layer0': old.get('textures', {}).get('layer0', f'xenowarriors:item/{name}')}}
    json.dump({'credit': 'Xeno Warriors', 'loader': 'forge:separate_transforms', 'gui_light': 'front', 'render_type': 'minecraft:cutout',
               'textures': {'particle': f'xenowarriors:item/{name}'}, 'base': {'parent': f'xenowarriors:item/3d/{name}'},
               'perspectives': {'gui': flat, 'fixed': flat, 'ground': flat}}, open(RES + f'models/item/{name}.json', 'w'), indent=1)
    print(name, N, 'elements', len(els))


if __name__ == '__main__':
    for n in sys.argv[1:]: build(n)
