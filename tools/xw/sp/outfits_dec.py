"""Outfits from the user's pictures (Dec 2026), for the story's flashbacks: Kaeru at 13 (before Fox Girl's blood), Fox
Girl when she first landed in Recarnet, Sam and Sintrie in Year 90, Logan as King Arling's royal guard, the SR Leader
in his Keepers outfit. Each keeps the character's own hair (their head pieces) and gets new clothes.
Run: python3 tools/xw/sp/outfits_dec.py [key...] [--preview out.png]  (then hair_masks.py, form_bodies.py, the cel script, slim)"""
import sys, os, json, math
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, '/home/claude/xw/kaeru')
import sp_chars as S
from npcs import Fit, pack, shell, hair, fringe_locks, paint_skin
import npcs
from PIL import Image
RES = '/home/claude/xeno-warriors-mod/src/main/resources/assets/xenowarriors/'
CH = RES + 'textures/entity/character/'

def head_only(base_fit_fn, drop=None):
    """The character's own head pieces (hair, accessories) from their base look; drop(cube) leaves some out."""
    def fn(f):
        g = Fit(); base_fit_fn(g)
        for c in g.cubes:
            if c['bone'] == 'head' and not (drop and drop(c)): f.cubes.append(c)
    return fn

# ------------------------------------------------------------------ Kaeru at 13 (Year 95): black hair, an orange romper
K_SKIN, K_OR, K_OR2, K_BLK = '#a86a4a', '#d8741e', '#b05a14', '#1a181c'
def kaeru_young_paint(part, face, x, y, W, H, outer):
    if part == 'body': return K_OR
    if part in ('rarm', 'larm'):
        if y >= 9: return K_BLK                                              # fingerless gloves
        if y in (2, 3): return K_BLK                                         # arm bands
        return None
    if part in ('rleg', 'lleg'):
        if face == 'top' or y < 4: return K_OR
        if y >= 7: return K_BLK                                              # socks + shoes
        return None
    return None
def kaeru_young(f):
    hair(f, '#141216', '#1e1b20', back_len=22, side_len=23,
         locks=fringe_locks(6, 31, 7.8, 4.4, 1.7, 0.35)
         + [([-1.6, 31.8, -4.7], [0.35, -1, -0.15], 3.4, 2.0)]
         + [([s * 4.6, 30, z], [s * 0.35, -1, 0.15], 6.2, 1.9) for s in (1, -1) for z in (-2.6, 0.2, 3.0)]
         + [([x, 30, 4.7], [0, -1, 0.25], 7.0, 2.3) for x in (-2.8, 0, 2.8)])
    f.add('head', [-2.0, 24.0, -2.3], [2.0, 24.5, 2.3], K_BLK)                          # choker
    romper = lambda x, y: K_OR2 if abs(x - .5) < .03 and y > .5 else K_OR
    shell(f, 'body', [-4, 9.6, -2], [4, 24, 2], 0.3, K_OR, {'front': romper})
    f.add('body', [-1.6, 21.6, -2.42], [1.6, 23.8, -2.3], K_OR2)                        # the V neck
    LOGO = ['..kkkkk..', '.kk...kk.', 'kk.kkk.kk', 'k.kk.kk.k', 'kk.kkk.kk', '.kk...kk.', '..kkkkk..']
    C, X0, YT, Z = 0.36, -9 * 0.36 / 2, 17.4, -2.42
    for r, row in enumerate(LOGO):
        for c, ch in enumerate(row):
            if ch == 'k': f.add('body', [X0 + c * C, YT - (r + 1) * C, Z - 0.06], [X0 + (c + 1) * C, YT - r * C, Z + 0.04], K_BLK, shade=False)
    f.both('right_leg', [-0.55, 7.2, -2.55], [4.55, 12.3, 2.55], K_OR)                 # the romper's shorts
    f.both('right_leg', [-0.6, 7.0, -2.6], [4.6, 7.6, 2.6], K_BLK)
    f.both('right_arm', [3.45, 21.4, -2.55], [8.55, 22.4, 2.55], K_BLK)                # arm bands
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 14.6, 2.5], K_BLK, {'bottom': K_SKIN})
    f.both('right_leg', [-0.3, 1.8, -2.3], [4.3, 5.6, 2.3], K_BLK)                     # socks
    f.both('right_leg', [-0.36, 0, -2.6], [4.36, 2.0, 2.36], K_BLK, {'front': lambda x, y: K_OR if .4 < y < .6 else K_BLK})
    f.both('right_leg', [0.1, 0, -3.15], [3.9, 1.2, -2.6], K_BLK)
KAERU_YOUNG = dict(skin=K_SKIN, eyes='#e8901c', hair=['#141216', '#1e1b20'], paint=kaeru_young_paint, fit=kaeru_young)

# ------------------------------------------------------------------ Fox Girl, first landing: a pink hoodie, white trousers
FG = S.CHARS['fox_girl']
P1, P2, P3, PW = '#e0287a', '#a81a5a', '#5a0e32', '#f4f4f6'
def fox_landing_paint(part, face, x, y, W, H, outer):
    if part == 'body': return P1 if y < 9 else PW
    if part in ('rarm', 'larm'): return P1 if y < 11 else None
    if part in ('rleg', 'lleg'):
        if y >= 10: return P2
        if 7 <= y < 10: return P3 if y % 2 == 0 else P2                    # striped socks
        return PW
    return None
def fox_landing(f):
    head_only(FG['fit'])(f)
    pocket = lambda x, y: P2 if (.25 < x < .75 and .55 < y < .75 and (abs(y - .55) < .03 or x < .28 or x > .72)) else P1
    shell(f, 'body', [-4, 11.0, -2], [4, 24, 2], 0.4, P1, {'front': pocket})
    f.add('body', [-3.6, 22.2, 2.2], [3.6, 24.8, 3.8], P3)                                # hood, down (dark)
    f.add('body', [-1.0, 20.4, -2.55], [-0.7, 23.6, -2.4], P3); f.add('body', [0.7, 20.4, -2.55], [1.0, 23.6, -2.4], P3)   # drawstrings
    stripes = lambda x, y: P3 if .2 < x < .3 or .7 < x < .8 else P1
    f.both('right_arm', [3.5, 13.0, -2.5], [8.5, 24.5, 2.5], P1, {'front': stripes, 'back': stripes, 'right': stripes, 'left': stripes})
    f.both('right_arm', [3.4, 12.2, -2.6], [8.6, 13.6, 2.6], P2)                           # cuffs
    f.both('right_leg', [-0.55, 4.6, -2.55], [4.55, 12.3, 2.55], PW)                       # white trousers
    f.both('right_leg', [-0.4, 0, -2.6], [4.4, 1.8, 2.4], P2, {'front': lambda x, y: P1 if y > .5 else P2})
    f.both('right_leg', [-0.45, 0, -3.25], [4.45, 0.35, 2.45], '#1a1a1e')
FOX_GIRL_LANDING = dict(FG, paint=fox_landing_paint, fit=fox_landing)

# ------------------------------------------------------------------ Sam / Dylan, Year 90: a grey star tee
SM = S.CHARS['sam']
def sam_y90_paint(part, face, x, y, W, H, outer):
    if part == 'body': return '#7a7a82' if y < 10 else '#18181c'
    if part in ('rarm', 'larm'): return '#7a7a82' if y < 3 else ('#3a3a42' if y >= 9 else None)
    return S.sam_paint(part, face, x, y, W, H, outer)
def sam_y90(f):
    head_only(SM['fit'])(f)
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.3, '#7a7a82')
    S.plate(f, 'body', S.STAR, 0.0, 20.4, -2.42, 0.42, '#b8b8e8')                          # the lavender star
    f.add('body', [-1.8, 23.0, -2.45], [1.8, 24.3, -2.3], '#3a3a42')                         # dark V collar
    f.both('right_arm', [3.62, 21.4, -2.38], [8.38, 24.38, 2.38], '#7a7a82')
    f.both('right_arm', [3.5, 21.0, -2.5], [8.5, 21.6, 2.5], '#3a3a42')
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 15.0, 2.5], '#3a3a42', {'bottom': '#f0c8a8'})   # fingerless gloves
    band = lambda x, y: '#f2f2f6' if .08 < y < .14 or .2 < y < .26 else '#18181c'
    f.both('right_leg', [-0.5, 1.6, -2.5], [4.5, 12.3, 2.5], '#18181c', {k: band for k in ('front', 'back', 'right', 'left')})
    f.both('right_leg', [-0.36, 0, -2.6], [4.36, 1.8, 2.36], '#141418', {'front': lambda x, y: '#f2f2f6' if y > .6 else '#141418'})
    f.both('right_leg', [-0.44, 0, -3.25], [4.44, 0.4, 2.44], '#f2f2f6')
SAM_Y90 = dict(SM, paint=sam_y90_paint, fit=sam_y90)

# ------------------------------------------------------------------ Sintrie, Year 90: a white jacket, a lollipop
MX = S.CHARS['max']
def max_y90_paint(part, face, x, y, W, H, outer):
    if part == 'body': return '#f0e6c8' if y < 10 else '#121214'
    if part in ('rarm', 'larm'): return '#f2f2f4' if y < 3 else ('#9a9aa2' if y >= 9 else None)
    if part in ('rleg', 'lleg'): return '#121214' if y < 10 else '#1a1a1e'
    return None
def max_y90(f):
    head_only(MX['fit'], drop=lambda c: c['col'] in ('#ff7a2a', '#d8a860'))(f)              # (no cigarette yet: a lollipop stick)
    f.add('head', [-2.8, 25.4, -4.95], [-0.9, 25.8, -4.55], '#f4c8d8', rot=[0, -20, 15], origin=[-0.9, 25.6, -4.7], shade=False)
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.26, '#f0e6c8', {'front': lambda x, y: '#d8ceb0' if abs(y - .55) < .03 else '#f0e6c8'})   # cream top, a seam
    jac = lambda x, y: '#121214' if (.32 < x < .68 and y > .75) else ('#e8e8ec' if x < .32 or x > .68 else None)
    for s in (1, -1):                                                                          # the open white jacket, black at the shoulders
        x0, x1 = (1.6, 4.45) if s > 0 else (-4.45, -1.6)
        f.add('body', [x0, 11.2, -2.6], [x1, 24.4, -2.3], '#e8e8ec', {'front': lambda x, y: '#121214' if y > .78 else '#e8e8ec'})
    f.add('body', [-4.45, 11.2, 2.3], [4.45, 24.4, 2.6], '#e8e8ec', {'back': lambda x, y: '#121214' if y > .78 else '#e8e8ec'})
    f.add('body', [-4.6, 11.2, -2.6], [-4.3, 24.4, 2.6], '#e8e8ec'); f.add('body', [4.3, 11.2, -2.6], [4.6, 24.4, 2.6], '#e8e8ec')
    f.both('right_arm', [3.5, 20.6, -2.5], [8.5, 24.5, 2.5], '#e8e8ec', {'top': '#121214'})
    f.both('right_arm', [3.4, 20.2, -2.6], [8.6, 20.9, 2.6], '#121214')
    f.add('right_arm', [3.5, 12.0, -2.5], [8.5, 14.8, 2.5], '#9a9aa2', {'bottom': '#d8a888'})   # one grey fingerless glove
    f.both('right_leg', [-0.55, 1.8, -2.55], [4.55, 12.3, 2.55], '#121214')
    f.both('right_leg', [-0.4, 0, -2.6], [4.4, 2.0, 2.4], '#1a1a1e', {'front': lambda x, y: '#e8e8ec' if .3 < x < .7 and y > .4 else '#1a1a1e'})
    f.both('right_leg', [-0.45, 0, -3.25], [4.45, 0.35, 2.45], '#e8e8ec')
MAX_Y90 = dict(MX, paint=max_y90_paint, fit=max_y90)

# ------------------------------------------------------------------ Logan, royal guard of Section 1 (Year 90)
LG = S.CHARS['logan']
LG_G, LG_R, LG_K = '#8a8a90', '#a81c24', '#1c1c20'
def logan_guard_paint(part, face, x, y, W, H, outer):
    if part == 'body': return LG_G if y < 10 else LG_K
    if part in ('rarm', 'larm'): return LG_G
    if part in ('rleg', 'lleg'): return LG_K if y < 7 else '#5a2a1c'
    return None
def logan_guard(f):
    head_only(LG['fit'])(f)
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.3, LG_G)
    f.add('body', [-2.0, 23.4, -2.5], [2.0, 25.0, 2.5], '#a8a8b0')                         # high collar
    for s in (1, -1):                                                                     # red X straps on the shoulders
        for k in (1, -1):
            f.add('body', [s * 2.6 - 0.25, 21.0, -2.55], [s * 2.6 + 0.25, 24.2, -2.4], LG_R, rot=[0, 0, 35 * k], origin=[s * 2.6, 22.6, -2.5])
    f.add('body', [-4.5, 12.0, -2.5], [4.5, 13.2, 2.5], '#3a3a40', {'front': lambda x, y: '#b8b8c0' if .42 < x < .58 else '#3a3a40'})   # belt
    f.both('right_arm', [3.55, 12.5, -2.45], [8.45, 24.45, 2.45], LG_G)
    f.both('right_arm', [3.4, 12.0, -2.6], [8.6, 14.4, 2.6], '#b8b8c0', {'front': lambda x, y: '#2a2a30' if abs(x - .5) + abs(y - .5) < .2 else '#b8b8c0'})   # star cuffs
    f.both('right_leg', [-0.55, 5.0, -2.55], [4.55, 12.3, 2.55], LG_K)
    for y in (7.0, 9.4): f.both('right_leg', [-0.65, y, -2.65], [4.65, y + 0.6, 2.65], LG_R)     # red straps
    f.both('right_leg', [0.6, 7.6, -2.75], [2.0, 11.4, -2.55], '#5a1a1a')                       # holsters
    f.both('right_leg', [-0.45, 0, -2.6], [4.45, 5.4, 2.6], '#5a2a1c', {'top': '#5a2a1c'})       # brown boots
    f.both('right_leg', [0.1, 0, -3.2], [3.9, 1.2, -2.6], '#5a2a1c')
    f.both('right_leg', [-0.5, 0, -3.3], [4.5, 0.35, 2.5], '#2a140c')
LOGAN_GUARD = dict(LG, paint=logan_guard_paint, fit=logan_guard)

# ------------------------------------------------------------------ the SR Leader in his Keepers outfit
SJ = S.CHARS['senju']
SJ_K, SJ_R = '#141216', '#c41e24'
def senju_keeper_paint(part, face, x, y, W, H, outer):
    if part == 'body': return SJ_K
    if part in ('rarm', 'larm'): return SJ_K
    if part in ('rleg', 'lleg'): return SJ_K if y < 10 else '#6a6a72'
    return None
def senju_keeper(f):
    head_only(SJ['fit'])(f)
    jac = lambda x, y: (SJ_R if abs(x - .5) < .04 and y > .55 else SJ_K)
    shell(f, 'body', [-4, 11.4, -2], [4, 24, 2], 0.4, SJ_K, {'front': jac})
    f.add('body', [-2.4, 23.4, -2.6], [2.4, 25.2, 2.6], SJ_K, {'front': lambda x, y: SJ_R if y > .5 else SJ_K})   # red-lined collar
    stripe = lambda x, y: SJ_R if .6 < x < .8 else SJ_K
    f.both('right_arm', [3.5, 12.5, -2.5], [8.5, 24.5, 2.5], SJ_K, {'front': stripe, 'back': stripe})
    f.both('right_arm', [3.4, 12.0, -2.6], [8.6, 14.0, 2.6], '#0c0a0c')                       # gloves
    f.both('right_leg', [-0.55, 2.2, -2.55], [4.55, 12.3, 2.55], SJ_K, {'right': lambda x, y: SJ_R if .4 < x < .6 else SJ_K})
    f.add('body', [-4.8, 8.4, -1.4], [-4.3, 11.4, 1.4], '#c41e24')                            # red pouch at his hip
    f.both('right_leg', [-0.4, 0, -2.6], [4.4, 2.4, 2.4], '#6a6a72', {'front': lambda x, y: '#2a2a30' if (int(x * 6) + int(y * 6)) % 2 == 0 and y > .3 else '#6a6a72'})
    f.both('right_leg', [-0.45, 0, -3.25], [4.45, 0.35, 2.45], '#2a2a30')
    O = [0, 18, 3.2]                                                                          # his sword, across his back
    f.add('body', [-0.4, 9.0, 2.7], [0.4, 30.0, 3.4], '#2a2226', rot=[0, 0, -28], origin=O)
    f.add('body', [-1.2, 15.8, 2.6], [1.2, 16.4, 3.5], '#5a5a62', rot=[0, 0, -28], origin=O)
SENJU_KEEPER = dict(SJ, paint=senju_keeper_paint, fit=senju_keeper)

OUTFITS = {'kaeru_young': KAERU_YOUNG, 'fox_girl_landing': FOX_GIRL_LANDING, 'sam_y90': SAM_Y90, 'max_y90': MAX_Y90,
           'logan_guard': LOGAN_GUARD, 'senju_keeper': SENJU_KEEPER}
GIRLS = ('kaeru_young', 'fox_girl_landing')

if __name__ == '__main__':
    keys = [a for a in sys.argv[1:] if not a.startswith('--') and not a.endswith('.png')] or list(OUTFITS)
    for k, v in OUTFITS.items(): S.CHARS[k] = v
    for key in keys:
        mj, fit, atlas, skin = S.export(key, RES + f'models/detail/{key}.json')
        skin.save(CH + f'{key}.png'); atlas.save(CH + f'{key}_details.png')
        print('built', key, len(fit.cubes))
    if '--preview' in sys.argv:
        sys.path.insert(0, '/home/claude/xw/ultima'); import ultima as U
        from PIL import ImageDraw
        tiles = []
        for key in keys:
            mj = json.load(open(RES + f'models/detail/{key}.json'))
            base = key.split('_')[0] if not key.startswith('fox_girl') else 'fox_girl'
            im = U.preview(mj, Image.open(CH + key + '.png').convert('RGBA'), Image.open(CH + key + '_details.png').convert('RGBA'),
                           Image.open(CH + base + '_face.png').convert('RGBA'), yaws=(20, 200), scale=6)
            ImageDraw.Draw(im).text((6, 6), key, fill=(255, 255, 255)); tiles.append(im)
        tw, th = tiles[0].size
        cols = 3
        sheet = Image.new('RGB', (tw * cols, th * ((len(tiles) + cols - 1) // cols)), (30, 30, 36))
        for i, t in enumerate(tiles): sheet.paste(t, ((i % cols) * tw, (i // cols) * th))
        sheet.save(sys.argv[sys.argv.index('--preview') + 1]); print(sheet.size)
