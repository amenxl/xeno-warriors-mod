"""Garage decals: for each vehicle paint (textures/entity/vehicle/<kind>_<variant>.png) makes <kind>_<variant>_<decal>.png
with racing stripes, flames or stars painted on - only over the paint (the pixels that change between a vehicle's
colours), laid out per cube face from the model's box UVs (the nose is -z: the north face).
Run: python3 decals.py"""
import json, math, colorsys
from PIL import Image
RES = '/home/claude/xeno-warriors-mod/src/main/resources/assets/xenowarriors/'
TEX = RES + 'textures/entity/vehicle/'
KINDS = {'car': ['red', 'blue', 'black', 'white', 'yellow'], 'motorbike': ['red', 'black', 'green', 'orange'], 'helicopter': ['skyblue', 'white', 'black']}

def faces(geo):
    """Every cube face's rect in the texture: (x0, y0, x1, y1, kind, front) - kind top/bottom/north/south/side;
    front: for a side face which edge is the nose (+1: its right edge, -1: its left), for top its bottom edge."""
    g = json.load(open(RES + 'geo/' + geo + '.geo.json'))['minecraft:geometry'][0]
    out = []
    for b in g['bones']:
        for c in b.get('cubes', []):
            u, v = c['uv']; w, h, d = c['size']
            out += [(u + d, v, u + d + w, v + d, 'top', 1), (u + d + w, v, u + d + 2 * w, v + d, 'bottom', -1),
                    (u, v + d, u + d, v + d + h, 'side', 1), (u + d, v + d, u + d + w, v + d + h, 'north', 0),
                    (u + d + w, v + d, u + 2 * d + w, v + d + h, 'side', -1), (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h, 'south', 0)]
    return out

def lum(c): return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]

def star(fx, fy, seed, scale):
    # a few small stars scattered over the face (deterministic), as + shapes
    for k in range(3):
        h = math.sin(seed * 12.9898 + k * 78.233) * 43758.5453
        sx, sy = h - math.floor(h), (h * 7.13) - math.floor(h * 7.13)
        dx, dy = abs(fx - sx) * scale[0], abs(fy - sy) * scale[1]
        if (dx < 0.6 and dy < 1.6) or (dy < 0.6 and dx < 1.6): return k % 2
    return -1

def decal(kind, fx, fy, face, front, paint, seed, size):
    light = lum(paint) > 150
    ink = (25, 25, 30) if light else (245, 245, 240)
    if kind == 'stripes':
        if face in ('top', 'bottom', 'north', 'south'):
            if 0.07 <= abs(fx - 0.5) <= 0.17: return ink
        elif face == 'side' and 0.42 <= fy <= 0.56: return ink
        return None
    if kind == 'flames':
        if face == 'side':
            t = (1 - fx) if front == 1 else fx                       # 0 at the nose
            if fy < 0.3: return None
            q = (fy - 0.3) / 0.7
            L = 0.22 + 0.38 * q + 0.10 * abs(math.sin(fy * 17 + seed))
            if t > L: return None
            r = t / L
            return (255, 236, 90) if r < 0.4 else (255, 150, 30) if r < 0.75 else (225, 60, 25)
        if face == 'top':
            t = 1 - fy                                                # 0 at the nose (its bottom edge)
            L = 0.30 + 0.10 * abs(math.sin(fx * 15 + seed))
            if t > L: return None
            r = t / L
            return (255, 236, 90) if r < 0.4 else (255, 150, 30) if r < 0.75 else (225, 60, 25)
        return None
    if kind == 'stars':
        if face in ('side', 'top', 'north', 'south'):
            s = star(fx, fy, seed, size)
            if s == 0: return (255, 220, 70)
            if s == 1: return ink
        return None

def run():
    n = 0
    for base, cols in KINDS.items():
        fl = faces(base)
        for kid in (base, base + '_mk2'):
            ims = {c: Image.open(TEX + f'{kid}_{c}.png').convert('RGBA') for c in cols}
            W, H = ims[cols[0]].size
            px = {c: ims[c].load() for c in cols}
            paint = [[any(px[c][x, y] != px[cols[0]][x, y] for c in cols) and px[cols[0]][x, y][3] > 0 for y in range(H)] for x in range(W)]
            for col in cols:
                src = ims[col]
                avg = [lum(px[col][x, y]) for x in range(W) for y in range(H) if paint[x][y]]
                avg = sum(avg) / max(1, len(avg))
                for dk in ('stripes', 'flames', 'stars'):
                    im = src.copy(); p = im.load()
                    for i, (x0, y0, x1, y1, face, front) in enumerate(fl):
                        fw, fh = x1 - x0, y1 - y0
                        if min(fw, fh) < 3 or fw * fh < 30: continue             # (tiny bits - lights, trim, pillars: left plain)
                        for y in range(int(math.floor(y0)), int(math.ceil(y1))):
                            for x in range(int(math.floor(x0)), int(math.ceil(x1))):
                                if not (0 <= x < W and 0 <= y < H) or not paint[x][y]: continue
                                fx = (x + 0.5 - x0) / (x1 - x0); fy = (y + 0.5 - y0) / (y1 - y0)
                                if not (0 <= fx <= 1 and 0 <= fy <= 1): continue
                                c = decal(dk, fx, fy, face, front, p[x, y], i * 1.7, (x1 - x0, y1 - y0))
                                if c is None: continue
                                k = max(0.85, min(1.15, lum(px[col][x, y]) / max(1, avg)))
                                p[x, y] = tuple(max(0, min(255, int(v * k))) for v in c) + (255,)
                    im.save(TEX + f'{kid}_{col}_{dk}.png'); n += 1
    print('made', n)

run()
