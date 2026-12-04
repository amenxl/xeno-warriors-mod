"""Party cakes: textures (top, side, inner, bottom per flavour), block models per bite, blockstates, item models, names."""
import json, os, random
from PIL import Image

R = os.path.join(os.path.dirname(__file__), '..', '..', '..', 'src', 'main', 'resources', 'assets', 'xenowarriors')
TEX = os.path.join(R, 'textures', 'block', 'cake'); os.makedirs(TEX, exist_ok=True)
MB = os.path.join(R, 'models', 'block', 'cake'); os.makedirs(MB, exist_ok=True)
MI = os.path.join(R, 'models', 'item'); BS = os.path.join(R, 'blockstates')

# flavour: frosting, body, filling, deco colours, deco style, title, sizes
F = {
 'chocolate':    ((96, 56, 32), (116, 68, 42), (62, 34, 20), [(240, 236, 228)], 'drizzle', 'Chocolate', ['', '_tiered', '_grand']),
 'strawberry':   ((250, 242, 236), (248, 224, 186), (214, 44, 64), [(214, 30, 50), (90, 160, 60)], 'berries', 'Strawberry Shortcake', ['', '_tiered']),
 'vanilla':      ((252, 248, 232), (244, 220, 160), (250, 240, 206), [(240, 70, 90), (70, 160, 240), (250, 210, 60), (110, 200, 90)], 'sprinkles', 'Vanilla Sprinkle', ['', '_tiered']),
 'lemon':        ((255, 244, 150), (250, 226, 124), (255, 236, 90), [(255, 255, 230), (240, 200, 40)], 'slices', 'Lemon Drizzle', ['']),
 'matcha':       ((150, 192, 104), (182, 206, 132), (242, 242, 222), [(250, 250, 240)], 'dots', 'Matcha', ['']),
 'red_velvet':   ((250, 246, 240), (172, 32, 48), (250, 244, 236), [(150, 24, 40)], 'crumbs', 'Red Velvet', ['', '_tiered', '_grand']),
 'blueberry':    ((204, 194, 242), (242, 226, 200), (84, 72, 172), [(60, 60, 150), (90, 90, 190)], 'berries', 'Blueberry', ['']),
 'rainbow':      ((252, 252, 252), None, (252, 252, 252), [(240, 70, 90), (70, 160, 240), (250, 210, 60), (110, 200, 90), (190, 100, 230)], 'sprinkles', 'Rainbow Birthday', ['', '_tiered', '_grand']),
 'carrot':       ((250, 244, 232), (204, 144, 74), (250, 240, 222), [(240, 130, 40), (80, 160, 60)], 'carrots', 'Carrot', ['']),
 'black_forest': ((72, 42, 26), (84, 48, 32), (250, 246, 240), [(186, 20, 34), (250, 246, 240)], 'cherries', 'Black Forest', ['', '_tiered', '_grand']),
}
RAINBOW = [(230, 60, 70), (245, 150, 50), (245, 215, 60), (90, 190, 90), (70, 140, 230), (150, 90, 210)]
TIERS = {'': [(1, 15, 0, 8)], '_tiered': [(0, 16, 0, 8), (3, 13, 8, 14)], '_grand': [(0, 16, 0, 8), (2, 14, 8, 14), (4, 12, 14, 20)]}
BITES = {'': 7, '_tiered': 11, '_grand': 15}
TITLE = {'': '{} Cake', '_tiered': 'Tiered {} Cake', '_grand': 'Grand {} Cake'}

def shade(c, k): return tuple(max(0, min(255, int(v * k))) for v in c)

def body_at(f, y):
    if f[1] is None: return RAINBOW[(y // 1) % len(RAINBOW)]
    return f[1]

def textures(name, f):
    rnd = random.Random(name)
    frost, body, fill, deco, style = f[0], f[1], f[2], f[3], f[4]
    # top: frosting with a darker rim and the decorations
    top = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            c = frost
            if (x + y * 3) % 7 == 0: c = shade(frost, 0.96)
            if x in (0, 15) or y in (0, 15): c = shade(frost, 0.9)
            top.putpixel((x, y), c + (255,))
    if style == 'sprinkles':
        for _ in range(26): top.putpixel((rnd.randrange(1, 15), rnd.randrange(1, 15)), rnd.choice(deco) + (255,))
    elif style == 'dots' or style == 'crumbs':
        for _ in range(14): top.putpixel((rnd.randrange(1, 15), rnd.randrange(1, 15)), deco[0] + (255,))
    elif style == 'drizzle':
        for x in range(1, 15):
            y = 3 + int(2.5 * ((x * 7) % 5) / 4); top.putpixel((x, y), deco[0] + (255,)); top.putpixel((x, y + 6), deco[0] + (255,))
    else:   # berries / cherries / slices / carrots: a ring of them
        pts = [(3, 3), (7, 2), (11, 3), (13, 7), (11, 12), (7, 13), (3, 12), (2, 7), (7, 7)]
        for (px, py) in pts:
            c = deco[0]
            top.putpixel((px, py), c + (255,)); top.putpixel((px + 1, py), shade(c, 0.8) + (255,))
            top.putpixel((px, py + 1), shade(c, 0.85) + (255,))
            if len(deco) > 1 and style in ('berries', 'cherries', 'carrots'): top.putpixel((px + 1, py - 1), deco[1] + (255,))
            if style == 'slices': top.putpixel((px + 1, py + 1), deco[1] + (255,))
    top.save(os.path.join(TEX, name + '_top.png'))
    # side: rows 8-15 are one layer (frosting at the top, the sponge with a filling stripe, a darker base)
    side = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for x in range(16):
        for y in range(8, 16):
            if y == 8: c = frost
            elif y == 9: c = frost if (x * 5) % 3 != 0 else body_at(f, y)      # (drips)
            elif y == 12: c = fill
            elif y == 15: c = shade(body_at(f, y), 0.85)
            else: c = body_at(f, y)
            if f[1] is None and y not in (8, 9): c = RAINBOW[(y - 10) % 6]
            side.putpixel((x, y), c + (255,))
        for y in range(0, 8): side.putpixel((x, y), frost + (255,))
    side.save(os.path.join(TEX, name + '_side.png'))
    inner = side.copy()
    for x in range(16):
        for y in range(10, 15):
            c = inner.getpixel((x, y))[:3]
            if (x * 3 + y) % 5 == 0: inner.putpixel((x, y), shade(c, 0.9) + (255,))   # (crumb)
    inner.save(os.path.join(TEX, name + '_inner.png'))
    bottom = Image.new('RGBA', (16, 16), shade(body_at(f, 15), 0.8) + (255,))
    bottom.save(os.path.join(TEX, name + '_bottom.png'))

def model(name, size, bites):
    tiers = TIERS[size]; n = BITES[size]
    lo, hi = tiers[0][0], tiers[0][1]
    cut = lo + (hi - lo) * bites / n
    els = []
    for i, (a, b, y0, y1) in enumerate(tiers):
        x0 = max(a, cut)
        if x0 >= b: continue
        h = y1 - y0
        t = '#top'
        faces = {
            'down': {'uv': [x0, a, b, b], 'texture': '#bottom'} | ({'cullface': 'down'} if i == 0 else {}),
            'up': {'uv': [x0, a, b, b], 'texture': '#top'},
            'north': {'uv': [16 - b, 8, 16 - x0, 8 + h], 'texture': '#side'},
            'south': {'uv': [x0, 8, b, 8 + h], 'texture': '#side'},
            'west': {'uv': [a, 8, b, 8 + h], 'texture': '#inside' if x0 > a else '#side'},
            'east': {'uv': [16 - b, 8, 16 - a, 8 + h], 'texture': '#side'},
        }
        els.append({'from': [round(x0, 3), y0, a], 'to': [b, y1, b], 'faces': faces})
    if not els: els = [{'from': [7, 0, 7], 'to': [9, 1, 9], 'faces': {k: {'texture': '#inside'} for k in ('down', 'up', 'north', 'south', 'west', 'east')}}]
    return {'parent': 'block/block', 'textures': {'particle': 'xenowarriors:block/cake/%s_side' % name.split('_cake')[0],
             'top': 'xenowarriors:block/cake/%s_top' % name.split('_cake')[0], 'bottom': 'xenowarriors:block/cake/%s_bottom' % name.split('_cake')[0],
             'side': 'xenowarriors:block/cake/%s_side' % name.split('_cake')[0], 'inside': 'xenowarriors:block/cake/%s_inner' % name.split('_cake')[0]},
            'elements': els}

lang_p = os.path.join(R, 'lang', 'en_us.json')
lang = json.load(open(lang_p, encoding='utf-8'))
for fl, f in F.items():
    textures(fl, f)
    for size in f[6]:
        name = fl + '_cake' + size
        n = BITES[size]
        for b in range(n):
            json.dump(model(name, size, b), open(os.path.join(MB, '%s_%d.json' % (name, b)), 'w'), indent=2)
        variants = {'bites=%d' % b: {'model': 'xenowarriors:block/cake/%s_%d' % (name, min(b, n - 1))} for b in range(15)}
        json.dump({'variants': variants}, open(os.path.join(BS, name + '.json'), 'w'), indent=2)
        json.dump({'parent': 'xenowarriors:block/cake/%s_0' % name}, open(os.path.join(MI, name + '.json'), 'w'), indent=2)
        lang['block.xenowarriors.' + name] = TITLE[size].format(f[5])
json.dump(lang, open(lang_p, 'w', encoding='utf-8'), indent=2, ensure_ascii=False)
print('ok')
