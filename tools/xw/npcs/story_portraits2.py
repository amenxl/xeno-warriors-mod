"""Story dialogue portraits for story people (textures/gui/story/portrait_<key>.png) in the same style as the playable
characters' HUD portraits (tools/xw/hud/portraits_all.py): a close-up of the head rendered from their model and skin, the
face keyed in, inside a dark disc with a ring of their colour. 128px.
Run: python3 story_portraits2.py [key ...]   (no keys: every story portrait there is)"""
import sys, json, os, glob, colorsys
sys.path.insert(0, '/home/claude/xw/outfits')
from kit import preview
from PIL import Image, ImageDraw, ImageChops
RES = '/home/claude/xeno-warriors-mod/src/main/resources/assets/xenowarriors/'
NPC_M = RES + 'models/detail/npc/'; NPC_T = RES + 'textures/entity/npc/'
CH_M = RES + 'models/detail/'; CH_T = RES + 'textures/entity/character/'
OUT = RES + 'textures/gui/story/'
S = 14; N = 128; K = 4
# who's drawn with what: (model, skin/details, face, folder) - a story person with their own look by default
CHAR = {'aniri': ('ultima_aniri', 'ultima_aniri', 'ultima', 'char')}
LOOK = {'brinta': 'woman', 'gracie': 'redhair', 'euphoria': 'girl', 'examiner': 'briefcase', 'council': 'briefcase', 'skylander_guy': 'messy',
        'sku': 'briefcase', 'genezer': 'messy', 'lead_chef': 'woman', 'luma': 'woman', 'kiara': 'redhair', 'injuri': 'woman', 'notad': 'capboy',
        'village_girl': 'girl', 'corrupted': 'dark_mikiko', 'c_soul': 'dark_mikiko', 'num3602': 'recruiter'}
# their ring's colour (else: their outfit's colour, from the skin)
RING = {'corrupted': (200, 30, 40), 'c_soul': (120, 40, 200), 'dark_mikiko': (200, 30, 40), 'mimicry': (150, 60, 200), 'moon_goddess': (190, 200, 230), 'aniri': (31, 224, 122)}
BANNERS = {'finale', 'gov', 'mikiko', 'past', 'rhalix', 'sr'}

def src(key):
    if key in CHAR:
        m, sk, fc, _ = CHAR[key]
        return CH_M + m + '.json', CH_T + sk + '.png', CH_T + sk + '_details.png', CH_T + fc + '_face.png'
    k = LOOK.get(key, key)
    return NPC_M + k + '.json', NPC_T + k + '.png', NPC_T + k + '_details.png', NPC_T + k + '_face.png'

def clean(im):
    im = im.convert('RGBA'); p = im.load(); bg = p[2, 2]
    for y in range(im.height):
        for x in range(im.width):
            if p[x, y][:3] == bg[:3]: p[x, y] = (0, 0, 0, 0)
    return im

def head(key):
    mf, sf, df, ff = src(key)
    mj = json.load(open(mf))
    for b in mj['bones']:
        if b != 'head': mj['bones'][b]['cubes'] = []; mj['bones'][b]['children'] = []
    skin = Image.open(sf).convert('RGBA')
    keyed = skin.copy(); kp = keyed.load()
    for y in range(16, 64):
        for x in range(64): kp[x, y] = (0, 0, 0, 0)
    for y in range(8, 16):
        for x in range(8, 16): kp[x, y] = (255, 0, 255, 255)
    det = Image.open(df).convert('RGBA')
    A = clean(preview(mj, keyed, det, None, yaws=(0,), scale=S))
    W = 30 * S
    face = Image.open(ff).convert('RGBA').crop((0, 0, 32, 32)).resize((8 * S, 8 * S), Image.NEAREST)
    im = A.copy(); p = im.load(); fp = face.load(); ox, oy = W // 2 - 4 * S, 3 * S
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = p[x, y]
            if a and g < 40 and r > 100 and b > 100 and abs(r - b) < 24 and 0 <= x - ox < 8 * S and 0 <= y - oy < 8 * S:
                c = fp[x - ox, y - oy]
                p[x, y] = c if c[3] else (0, 0, 0, 0)
    side = int(8 * S * 1.32); cx, cy = W // 2, oy + 4 * S - int(0.35 * S)
    return im.crop((cx - side // 2, cy - side // 2, cx + side // 2, cy + side // 2)), skin

def colour(key, skin):
    if key in RING: return RING[key]
    best, bs = (150, 150, 170), -1
    counts = {}
    for y in range(20, 32):                                  # the torso's front: their outfit
        for x in range(20, 28):
            c = skin.getpixel((x, y))
            if c[3] == 0: continue
            q = (c[0] // 16 * 16, c[1] // 16 * 16, c[2] // 16 * 16)
            counts[q] = counts.get(q, 0) + 1
    for q, n in counts.items():
        h, l, s = colorsys.rgb_to_hls(*[v / 255 for v in q])
        score = n * (0.25 + s) * (0.3 + min(l, 1 - l))
        if score > bs: bs, best = score, q
    h, l, s = colorsys.rgb_to_hls(*[v / 255 for v in best])
    r, g, b = colorsys.hls_to_rgb(h, max(0.42, min(0.6, l)), max(0.45, s))   # (bright enough to read as a ring)
    return int(r * 255), int(g * 255), int(b * 255)

def ring(key, p, col):
    big = Image.new('RGBA', (N * K, N * K), (0, 0, 0, 0)); d = ImageDraw.Draw(big)
    d.ellipse((0, 0, N * K - 1, N * K - 1), fill=(12, 12, 20, 255))
    d.ellipse((5 * K, 5 * K, (N - 5) * K, (N - 5) * K), fill=col + (255,))
    d.ellipse((11 * K, 11 * K, (N - 11) * K, (N - 11) * K), fill=(30, 34, 52, 255))
    R = (N - 22) * K / 2
    s = (2 * R * 1.02) / max(p.width, p.height); p = p.resize((int(p.width * s), int(p.height * s)), Image.NEAREST)
    layer = Image.new('RGBA', big.size, (0, 0, 0, 0)); layer.paste(p, (int(N * K / 2 - p.width / 2), int(N * K / 2 - p.height / 2)), p)
    mask = Image.new('L', big.size, 0); ImageDraw.Draw(mask).ellipse((11 * K, 11 * K, (N - 11) * K, (N - 11) * K), fill=255)
    layer.putalpha(ImageChops.multiply(layer.split()[3], mask))
    big.alpha_composite(layer)
    big.resize((N, N), Image.LANCZOS).save(OUT + f'portrait_{key}.png')

keys = sys.argv[1:] or sorted(os.path.basename(f)[9:-4] for f in glob.glob(OUT + 'portrait_*.png'))
for key in keys:
    if key in BANNERS or key.startswith('s2_'): continue                 # (those are storyline banners, not people)
    try:
        h, skin = head(key)
        ring(key, h, colour(key, skin))
        print('ok', key)
    except Exception as e:
        print('FAILED', key, e)
