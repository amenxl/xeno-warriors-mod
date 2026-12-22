"""3D held models for the mod's flat (item/generated) items - food, materials, crystals, music discs, boosts - built from
their own sprites the way sprite3d.py does the weapons: each row extruded, a little thicker toward the middle. Layered
sprites (the stat boosts: a tier frame + an icon) are merged into one texture under textures/item/3d/. In the inventory,
an item frame and on the ground it stays the flat sprite (forge:separate_transforms); vanilla 'generated' hand transforms.
Run: python3 -I flat3d.py name [name ...]"""
import json, os, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from sprite3d import depth, RES
HALF = {0: 0.3, 1: 0.45, 2: 0.6}
GEN = {"thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]},
       "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]},
       "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
       "firstperson_lefthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
       "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]}}


def tex_path(ref):
    ns, p = ref.split(':', 1) if ':' in ref else ('minecraft', ref)
    assert ns == 'xenowarriors', ref
    return RES + 'textures/' + p + '.png'


def build(name):
    old = json.load(open(RES + f'models/item/{name}.json'))
    assert old.get('parent') in ('item/generated', 'minecraft:item/generated') and 'loader' not in old, name
    layers = [old['textures'][k] for k in sorted(old['textures']) if k.startswith('layer')]
    ims = [Image.open(tex_path(l)).convert('RGBA') for l in layers]
    N = max(i.width for i in ims)
    im = Image.new('RGBA', (N, N))
    for i in ims: im.alpha_composite(i.resize((N, N), Image.NEAREST))
    if len(layers) > 1:
        os.makedirs(RES + 'textures/item/3d', exist_ok=True)
        im.save(RES + f'textures/item/3d/{name}.png'); tref = f'xenowarriors:item/3d/{name}'
    else: tref = layers[0]
    p = im.load()
    for y in range(N):
        for x in range(N):
            if p[x, y][3] < 100: p[x, y] = (0, 0, 0, 0)
    d = depth(p, N)
    u = 16 / N; top = max(HALF); els = []
    for y in range(N):
        x = 0
        while x < N:
            if d[y][x] < 0: x += 1; continue
            c = min(top, d[y][x]); x0 = x
            while x < N and d[y][x] >= 0 and min(top, d[y][x]) == c: x += 1
            h = HALF[c]
            uv = [x0 * u, y * u, x * u, (y + 1) * u]
            px = lambda i: [i * u, y * u, (i + 1) * u, (y + 1) * u]
            f = {'south': {'uv': uv, 'texture': '#t'}, 'north': {'uv': [uv[2], uv[1], uv[0], uv[3]], 'texture': '#t'},
                 'up': {'uv': uv, 'texture': '#t'}, 'down': {'uv': uv, 'texture': '#t'},
                 'west': {'uv': px(x0), 'texture': '#t'}, 'east': {'uv': px(x - 1), 'texture': '#t'}}
            els.append({'from': [round(x0 * u, 4), round(16 - (y + 1) * u, 4), round(8 - h, 4)], 'to': [round(x * u, 4), round(16 - y * u, 4), round(8 + h, 4)], 'faces': f})
    assert els, name
    os.makedirs(RES + 'models/item/3d', exist_ok=True)
    json.dump({'credit': f"Xeno Warriors - from the {name} sprite (tools/xw/items/flat3d.py)", 'texture_size': [N, N],
               'textures': {'t': tref, 'particle': tref}, 'elements': els, 'display': GEN}, open(RES + f'models/item/3d/{name}.json', 'w'), separators=(',', ':'))
    flat = {'parent': 'minecraft:item/generated', 'textures': old['textures']}
    json.dump({'credit': 'Xeno Warriors', 'loader': 'forge:separate_transforms', 'gui_light': 'front', 'render_type': 'minecraft:cutout',
               'textures': {'particle': layers[0]}, 'base': {'parent': f'xenowarriors:item/3d/{name}'},
               'perspectives': {'gui': flat, 'fixed': flat, 'ground': flat}}, open(RES + f'models/item/{name}.json', 'w'), indent=1)
    return len(els)


if __name__ == '__main__':
    for n in sys.argv[1:]: print(n, build(n))
