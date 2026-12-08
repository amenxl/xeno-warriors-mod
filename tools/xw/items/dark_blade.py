"""Mikiko's Dark Blade, in 3D: a jagged black blade with a crimson edge and a glowing crimson line down its middle, spiked
guard, a wrapped grip and a crimson gem pommel. Built upright, then the whole model is tipped 45 degrees so it lies
along the handheld diagonal like the old flat sprite (so the usual handheld poses still fit). In the inventory it's
the flat sprite (forge:separate_transforms). Writes models/item/dark_blade.json (+ 3d/dark_blade.json) and
textures/item/dark_blade_3d.png.  Run: python3 dark_blade.py"""
import json, os
from PIL import Image
RES = '/home/claude/xeno-warriors-mod/src/main/resources/assets/xenowarriors/'

# the colour sheet: 16x16, 4x4 patches
P = {'black': (0, 0), 'gray': (4, 0), 'crimson': (8, 0), 'bright': (12, 0), 'wrap': (0, 4), 'gem': (4, 4), 'metal': (8, 4), 'dark': (12, 4)}
def sheet():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); p = im.load()
    cols = {'black': [(21, 20, 26), (26, 24, 32)], 'gray': [(44, 43, 51), (52, 50, 60)], 'crimson': [(138, 15, 42), (120, 12, 36)],
            'bright': [(220, 40, 70), (255, 80, 105)], 'gem': [(200, 20, 55), (255, 90, 120)], 'metal': [(68, 66, 76), (84, 82, 94)], 'dark': [(12, 11, 15), (16, 14, 20)]}
    for k, (u, v) in P.items():
        for y in range(4):
            for x in range(4):
                if k == 'wrap': c = (58, 10, 20) if y % 2 == 0 else (18, 16, 22)        # (the grip's wrapping: crimson and black bands)
                else: a, b = cols[k]; c = a if (x + y) % 3 else b
                p[u + x, v + y] = c + (255,)
    im.save(RES + 'textures/item/dark_blade_3d.png')

def box(fr, to, mat, rot=None, faces_mat=None):
    u, v = P[mat]
    f = {d: {'uv': [u, v, u + 4, v + 4], 'texture': '#t'} for d in ('north', 'south', 'east', 'west', 'up', 'down')}
    if faces_mat:
        for d, m in faces_mat.items(): uu, vv = P[m]; f[d] = {'uv': [uu, vv, uu + 4, vv + 4], 'texture': '#t'}
    e = {'from': [round(x, 3) for x in fr], 'to': [round(x, 3) for x in to], 'faces': f}
    e['rotation'] = rot or {'angle': -45, 'axis': 'z', 'origin': [8, 8, 8]}
    return e

def build():
    els = []
    Z0, Z1 = 7.5, 8.5                                   # (the blade's thickness)
    y0 = -3.3
    # pommel gem, grip, guard
    els.append(box((6.9, y0, 6.9), (9.1, y0 + 1.2, 9.1), 'gem'))
    els.append(box((7.2, y0 + 1.2, 7.2), (8.8, y0 + 6.2, 8.8), 'wrap', faces_mat={'up': 'black', 'down': 'black'}))
    g = y0 + 6.2
    els.append(box((4.0, g, 6.9), (12.0, g + 1.4, 9.1), 'metal', faces_mat={'up': 'gray'}))
    els.append(box((3.2, g + 0.3, 7.2), (4.0, g + 2.4, 8.8), 'crimson'))          # (its ends turn up into spikes)
    els.append(box((12.0, g + 0.3, 7.2), (12.8, g + 2.4, 8.8), 'crimson'))
    els.append(box((7.4, g + 1.0, 6.7), (8.6, g + 2.0, 9.3), 'gem'))               # (a gem in the guard)
    # the blade: wide near the guard, tapering to the tip, one side jagged
    b = g + 1.4
    segs = [(b, b + 4.0, 5.6, 10.6), (b + 4.0, b + 7.5, 5.9, 10.3), (b + 7.5, b + 10.5, 6.3, 10.0), (b + 10.5, b + 12.6, 6.8, 9.6), (b + 12.6, 19.3, 7.5, 9.0)]
    for y1, y2, x1, x2 in segs:
        els.append(box((x1, y1, Z0), (x2, y2, Z1), 'black', faces_mat={'north': 'black', 'south': 'black', 'up': 'gray', 'down': 'gray'}))
        els.append(box((x2 - 0.01, y1, Z0 - 0.15), (x2 + 0.45, y2, Z1 + 0.15), 'crimson'))   # (the crimson edge, the cutting side)
        els.append(box((x1 - 0.45, y1, Z0 - 0.15), (x1 + 0.01, y2, Z1 + 0.15), 'crimson'))   # (and the back)
    els.append(box((7.95, 19.3, Z0 + 0.1), (8.75, 20.3, Z1 - 0.1), 'crimson'))                 # (the point)
    for k, (y1, y2, x1, x2) in enumerate(segs[:4]):                                           # the jagged teeth on the back
        ty = (y1 + y2) / 2
        els.append(box((x1 - 1.3, ty - 0.5, Z0 + 0.1), (x1 - 0.3, ty + 0.7, Z1 - 0.1), 'crimson'))
    els.append(box((7.85, b + 0.6, Z0 - 0.2), (8.15, b + 12.0, Z1 + 0.2), 'bright'))         # the glowing line down its middle
    els.append(box((6.4, b + 1.0, Z0 - 0.1), (7.4, b + 5.0, Z0), 'gray'))                       # (a darker plate, a bit of shape)
    els.append(box((6.4, b + 1.0, Z1), (7.4, b + 5.0, Z1 + 0.1), 'gray'))
    return els

def main():
    sheet()
    old = json.load(open(RES + 'models/item/3d/dark_blade.json')) if os.path.exists(RES + 'models/item/3d/dark_blade.json') else json.load(open(RES + 'models/item/dark_blade.json'))
    display = old.get('display', {})
    if 'gui' in display: display = {k: v for k, v in display.items() if k != 'gui'}
    three = {'credit': "Xeno Warriors - Mikiko's Dark Blade in 3D (tools/xw/items/dark_blade.py)", 'parent': 'minecraft:item/handheld',
             'textures': {'t': 'xenowarriors:item/dark_blade_3d', 'particle': 'xenowarriors:item/dark_blade'}, 'elements': build(), 'display': display}
    flat = {'parent': 'minecraft:item/handheld', 'textures': {'layer0': 'xenowarriors:item/dark_blade'}}
    json.dump(three, open(RES + 'models/item/3d/dark_blade.json', 'w'), indent=1)
    json.dump({'credit': old.get('credit', ''), 'loader': 'forge:separate_transforms', 'gui_light': 'front', 'textures': {'particle': 'xenowarriors:item/dark_blade'},
               'base': {'parent': 'xenowarriors:item/3d/dark_blade'},
               'perspectives': {'gui': flat, 'fixed': flat, 'ground': flat}}, open(RES + 'models/item/dark_blade.json', 'w'), indent=1)
    print('elements', len(three['elements']))

main()
