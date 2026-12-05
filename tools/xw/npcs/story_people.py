"""Story people's own looks, from the user's pictures (Dec 2026): the Old Fox King, Mimicry, the Seedling King, Xylan
the Warlord, and Maddie (her SR look with her angel wings, for the story scenes). Skins, 3D details, HD faces.
Run: python3 story_people.py [keys...]  (then tools/xw/cel/make_cel_npc.py and female/slim.py's convert_all)."""
import sys, json, math, os
sys.path.insert(0, '/home/claude/xw/npcs'); sys.path.insert(0, '/home/claude/xw/outfits'); sys.path.insert(0, '/home/claude/xw/detail'); sys.path.insert(0, '/home/claude/xw/ultima')
import npcs, core
from npcs import Fit, pack, shell, pants, shoes, paint_skin, face_img, export, hair, fringe_locks, crown_spikes, Adapter, TEX, MOD, RES
from PIL import Image, ImageDraw
import ultima as U

def strand(f, bone, root, d, segs, widths, thick, cols, wide='x'):
    core.strand(Adapter(f), bone, root, d, segs, widths, thick, cols, wide=wide)

def lock(f, bone, root, d, ln, w, thick, cols, taper=(0.62, 0.3), tip=(0.38, 0.22), wide='x'):
    core.lock(Adapter(f), bone, root, d, ln, w, thick, cols, wide=wide, taper=taper, tip_len=tip)

def end(root, d, ln): return core.ray_end(root, d, ln)

def diamond(f, bone, cx, cy, z, size, col, inner=None):
    """A little diamond badge (a square turned 45 degrees) on the front of the body."""
    f.add(bone, [cx - size / 2, cy - size / 2, z - 0.12], [cx + size / 2, cy + size / 2, z], col, rot=[0, 0, 45], origin=[cx, cy, z])
    if inner: f.add(bone, [cx - size / 4, cy - size / 4, z - 0.2], [cx + size / 4, cy + size / 4, z - 0.1], inner, rot=[0, 0, 45], origin=[cx, cy, z])

SPECS = {}

# ================================================================== the Old Fox King
# dark skin, red dreads (one over his eye), red spike marks on his cheeks, purple eyes; a black zip jacket with red bands
# on the sleeves and red stars on the shoulders over a red shirt (black diamond on it); black belt, red buckle; baggy
# black trousers with red flames; red flames round his ankles; grey trainers; a big red fox tail
FK_R1, FK_R2, FK_R3, FK_RD = '#d81e26', '#b0161c', '#ee3a2e', '#7e1014'
FK_K, FK_K2 = '#18161a', '#232027'
def fk_paint(part, face, x, y, W, H, o):
    if part == 'body':
        if face == 'front' and 2 <= x <= 5 and y < 10: return FK_R1                  # the red shirt in the open jacket
        return FK_K
    if part in ('rarm', 'larm'):
        if y >= 11 and face != 'top': return None                                     # hands
        if y in (8, 9) and face != 'top': return FK_R1                                # red bands near the cuffs
        return FK_K
    if part in ('rleg', 'lleg'):
        if face == 'bottom': return '#2a2a2e'
        if y >= 10: return '#55555c'
        if face in ('front', 'right', 'left') and y >= 6 and (x + y) % 3 == 0: return FK_R1
        return FK_K
    return None
def fk_face(px, cm, dark):
    if dark: return
    red = (214, 30, 38, 255)
    for (x0, y0) in ((4, 21), (24, 21)):                                              # spike marks on the cheeks
        for i in range(4):
            px[x0 + i, y0 + i // 2] = red
            px[x0 + i, y0 + 1 + i // 2] = red
        px[x0 + 1, y0 - 1] = red
SPECS['old_fox_king'] = dict(name='The Old Fox King', skin='#7a4a32', eyes='#6a2a6a', hair=['#b0161c', '#d81e26'], paint=fk_paint,
    brow=['..kkkk...', 'kk.......'], mouth=['k......k', '.kWWWWk.', '..kkkk..'], mouth_x=12, mouth_y=23, face_extra=[fk_face])
def fk_fit(f):
    import random
    rnd = random.Random(5)
    A = lambda frm, to, c: f.add('head', frm, to, c)
    A([-4.55, 32.0, -4.55], [4.55, 32.9, 4.55], FK_R2); A([-4.55, 30.9, -4.7], [4.55, 32.0, -4.0], FK_R1)
    A([-4.6, 25.0, 4.0], [4.6, 32.0, 4.7], FK_RD)
    for s in (1, -1):
        x0, x1 = sorted([s * 4.0, s * 4.7]); A([x0, 26.0, -4.55], [x1, 32.0, 4.7], FK_RD)
    def dread(root, d, ln, light=False):
        n = max(2, int(round(ln / 0.95))); seg = [ln / n] * n
        cols = [(FK_R3 if light else FK_R1) if i % 2 == 0 else FK_R2 for i in range(n)]
        strand(f, 'head', root, d, seg, [1.1 if i % 2 == 0 else 0.95 for i in range(n)], 1.05, cols)
    for k in range(7):                                                                 # over the crown, swept to his left
        x = -3.4 + k * 1.1
        dread([x, 32.9, -3.6 + (k % 2) * 0.6], [-0.35, 0.1, 1], 7.5 + rnd.uniform(-.4, .4), light=(k % 2 == 0))
    for k in range(5):
        dread([-3.2 + k * 1.5, 32.6, 1.5], [-0.2, -0.6, 1], 4.5, light=(k % 2 == 1))
    dread([1.2, 31.9, -4.85], [0.12, -1, -0.15], 4.6, light=True)                    # the dread over his eye
    dread([2.4, 31.9, -4.85], [0.2, -1, -0.12], 4.0)
    for s in (1, -1):
        for z in (-2.8, -0.6, 1.6, 3.8):
            dread([s * 4.9, 31.6, z], [s * 0.18, -1, 0.08], 4.8 + rnd.uniform(-.5, .5), light=(int(z * 10) % 2 == 0))
    for x in (-3.0, -1.0, 1.0, 3.0):
        dread([x, 31.6, 4.95], [x * 0.03, -1, 0.14], 6.2 + rnd.uniform(-.4, .4), light=(int(x) % 2 == 0))
    # the jacket: open over the red shirt, black diamond on it, red stars on the shoulders
    shell(f, 'body', [-4, 12.3, -2], [4, 24, 2], 0.3, FK_K, {'front': lambda x, y: FK_R1 if .3 < x < .7 and y < .82 else FK_K})
    diamond(f, 'body', 0, 19.6, -2.32, 1.5, FK_K, FK_R1)
    for s in (1, -1):
        f.add('body', [s * 2.8 - 0.8, 22.4, -2.5], [s * 2.8 + 0.8, 23.8, -2.32], FK_R1, rot=[0, 0, 45], origin=[s * 2.8, 23.1, -2.4])
        f.add('body', [s * 1.6 - 0.25, 23.0, -2.6], [s * 1.6 + 0.25, 25.0, -2.3], FK_R1)          # red collar
    f.add('body', [-4.5, 11.6, -2.55], [4.5, 12.8, 2.55], FK_K2)                                   # belt
    f.add('body', [-0.9, 11.4, -2.75], [0.9, 13.0, -2.5], FK_R1, {'front': lambda x, y: FK_K if .3 < x < .7 and .3 < y < .7 else FK_R1})
    f.both('right_arm', [3.6, 14.0, -2.4], [8.4, 24.4, 2.4], FK_K)
    f.both('right_arm', [3.55, 14.6, -2.45], [8.45, 15.4, 2.45], FK_R1); f.both('right_arm', [3.55, 16.0, -2.45], [8.45, 16.6, 2.45], FK_R1)
    f.both('right_arm', [3.4, 22.8, -2.6], [8.6, 24.6, 2.6], FK_K, {'top': lambda x, y: FK_R1 if abs(x - .5) < .2 and abs(y - .5) < .2 else FK_K})
    pants(f, FK_K, 1.8, baggy=0.45)
    flame = lambda x, y: FK_R1 if (y > .55 and abs(((x * 5 + y * 3) % 1) - .5) < .18) else FK_K
    f.both('right_leg', [-0.48, 2.0, -2.48], [4.48, 8.0, 2.48], FK_K, {'front': flame, 'right': flame, 'left': flame})
    shoes(f, '#55555c', '#2a2a2e', 1.8, lace='#9a9aa2')
    for s in (1, -1):                                                                  # flames round the ankles
        for a in (-1, 1):
            for x0 in ((0.0, 4.0) if s > 0 else (-4.0, 0.0)):
                pass
        cx = 2.0 if s > 0 else -2.0
        for k, (dx, dz) in enumerate(((2.3, -1.0), (2.4, 1.2), (-2.3, 0.0), (0.6, -2.6))):
            col = (FK_R1, FK_R3, '#ff7a2a')
            lock(f, 'right_leg' if s > 0 else 'left_leg', [cx + dx * s, 2.0, dz], [dx * s * 0.6, 1, dz * 0.4], 2.6 if k % 2 == 0 else 2.0, 1.2, 0.6, col, taper=(0.6, 0.25))
    # the fox tail: big, red, a darker root and a pointed tip, swinging out low behind him
    r0 = [0.3, 13.6, 2.1]; d0 = [0.1, -1, 0.6]
    lock(f, 'body', r0, d0, 5.5, 3.0, 2.8, (FK_RD, FK_R2, FK_R2), taper=(1.05, 1.1), tip=(0.3, 0.2))
    r1 = end(r0, d0, 5.0); d1 = [0.2, -0.25, 1]
    lock(f, 'body', r1, d1, 5.5, 4.2, 3.6, (FK_R2, FK_R1, FK_R1), taper=(1.0, 0.95), tip=(0.3, 0.2))
    r2 = end(r1, d1, 5.0); d2 = [0.3, 0.9, 0.55]
    lock(f, 'body', r2, d2, 5.5, 3.8, 3.2, (FK_R1, FK_R3, FK_RD), taper=(0.65, 0.3), tip=(0.35, 0.3))
SPECS['old_fox_king']['fit'] = fk_fit

# ================================================================== Mimicry
# tan skin, messy black spiky hair over one eye, red eyes, a ":3" smile; a black short-sleeved jacket with a red collar and
# red shoulder panels over a black shirt with a grey-white diamond; black fingerless gloves; a red sash at his hip;
# baggy black trousers cuffed at the shin; grey trainers
MI_K, MI_K2, MI_R, MI_G = '#1c1b20', '#28262e', '#d42026', '#c8c8d0'
def mi_paint(part, face, x, y, W, H, o):
    if part == 'body': return MI_K
    if part in ('rarm', 'larm'):
        if y < 4: return MI_K2
        if y >= 9: return '#121114'                                                     # gloves
        return None
    if part in ('rleg', 'lleg'):
        if face == 'bottom': return '#2a2a2e'
        if y >= 10: return '#55555c'
        if y == 9: return '#121114'                                                      # dark socks
        return MI_K
    return None
SPECS['mimicry'] = dict(name='Mimicry', skin='#c98a64', eyes='#d01818', hair=['#121114', '#1c1b20'], paint=mi_paint,
    brow=['...kkkk..', 'kkk......'], eye=['.........', 'kkkkkkkkk', '.wdoopow.', '.wWoopow.', '..kkkkk..', '', ''],
    mouth=['k.k.k', '.k.k.'], mouth_x=14, mouth_y=24)
def mi_fit(f):
    hair(f, '#1c1b20', '#121114', back_len=24.5, side_len=26,
         spikes=[([0, 33, 0.5], [0.2, 1, 0.7], 3.4, 2.6), ([-2.4, 32.8, 0], [-0.7, 1, 0.4], 3.2, 2.4), ([2.6, 32.8, 0.2], [0.8, 0.9, 0.4], 3.4, 2.4),
                 ([-4.5, 31, 0.5], [-1, 0.25, 0.2], 3.4, 2.2), ([4.5, 31, 0.5], [1, 0.2, 0.3], 3.6, 2.2), ([-4.4, 28.5, 1.5], [-1, -0.45, 0.3], 3.0, 2.0),
                 ([4.4, 28.5, 1.5], [1, -0.4, 0.3], 3.0, 2.0), ([0, 32, 3.8], [0, 0.3, 1], 3.4, 2.6), ([-3, 31, 3.8], [-0.6, 0.0, 1], 3.0, 2.4), ([3, 31, 3.8], [0.6, 0.0, 1], 3.0, 2.4)],
         locks=fringe_locks(5, 31.4, 6.5, 3.4, 1.5, 0.4)
         + [([s * 4.6, 30.5, z], [s * 0.5, -1, 0.1], 3.8, 1.8) for s in (1, -1) for z in (-2.4, 0.2)])
    lock(f, 'head', [1.8, 31.6, -4.85], [0.35, -1, -0.25], 5.2, 2.6, 0.8, ('#1c1b20', '#1c1b20', '#121114'))        # the lock over his eye
    lock(f, 'head', [-1.2, 31.8, -4.85], [-0.6, -0.8, -0.25], 3.4, 2.2, 0.8, ('#1c1b20', '#1c1b20', '#121114'))
    # jacket open over the black shirt (diamond on it), red collar standing up, red on the shoulders
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.32, MI_K2, {'front': lambda x, y: MI_K if .3 < x < .7 else MI_K2})
    diamond(f, 'body', 0, 20.0, -2.38, 1.7, MI_G, MI_K)
    for s in (1, -1):
        f.add('body', [s * 2.2 - 0.9, 23.4, -2.7], [s * 2.2 + 0.9, 25.4, -2.3], MI_R, rot=[0, s * -15, s * 10], origin=[s * 2.2, 23.8, -2.5])
        f.add('body', [s * 3.0 - 1.0, 23.8, -2.4], [s * 3.0 + 1.0, 24.6, 2.4], MI_R)
    f.add('body', [-4.5, 11.4, -2.6], [4.5, 12.9, 2.6], MI_K)                                   # waist wrap
    f.add('body', [3.7, 11.0, -2.0], [4.8, 12.8, -0.4], MI_R)                                    # the red sash: its knot...
    lock(f, 'body', [4.3, 11.2, -1.2], [0.15, -1, -0.1], 5.2, 1.8, 0.5, (MI_R, MI_R, '#a8161c'), taper=(0.9, 0.75))   # ...and its tail
    f.both('right_arm', [3.6, 19.8, -2.4], [8.4, 24.4, 2.4], MI_K2, {'top': MI_R})              # short sleeves, red on the shoulders
    f.both('right_arm', [3.55, 12.0, -2.45], [8.45, 14.2, 2.45], '#121114')                    # fingerless gloves
    pants(f, MI_K, 3.0, MI_K2, baggy=0.5)
    shoes(f, '#55555c', '#2a2a2e', 2.0, lace='#9a9aa2')
SPECS['mimicry']['fit'] = mi_fit

# ================================================================== the Seedling King
# dark skin, black hair fading to green with a curl on top, a red stitched scar down his forehead, red cracks on his cheek,
# red eyes, a sharp grin; a black jacket with red cuffs and two red-buckled belts over a dark green shirt; black trousers,
# grey trainers; a ragged leafy green cape at his back; and his great root - brown and green bands - rising behind him
SK_K, SK_K2, SK_R, SK_G, SK_G2, SK_BR = '#18171c', '#222128', '#d42026', '#2e8a2a', '#1e5a1c', '#7a4a34'
def sk_paint(part, face, x, y, W, H, o):
    if part == 'body':
        if face == 'front' and 3 <= x <= 4 and y < 6: return SK_G2
        return SK_K
    if part in ('rarm', 'larm'):
        if y >= 11 and face != 'top': return None
        if y in (8, 10) and face != 'top': return SK_R
        return SK_K
    if part in ('rleg', 'lleg'):
        if face == 'bottom': return '#2a2a2e'
        if y >= 10: return '#55555c'
        return SK_K
    return None
def sk_face(px, cm, dark):
    if dark: return
    red = (150, 20, 24, 255)
    for i in range(10):                                                                 # the stitched scar: forehead down over his eye
        x, y = 14 + i // 2, 6 + i
        px[x, y] = red
        if i % 2 == 0: px[x - 1, y] = red; px[x + 1, y] = red
    for (x, y) in ((24, 21), (25, 22), (26, 22), (25, 23), (27, 21), (26, 24), (24, 24)):       # cracks on his cheek
        px[x, y] = (200, 30, 34, 255)
SPECS['seedling'] = dict(name='Seedling King', skin='#5a3424', eyes='#d01818', hair=['#121114', '#2e8a2a'], paint=sk_paint,
    brow=['..kkkkk..', 'kk.......'], mouth=['k.......k', '.kWWWWWk.', '..kkkkk..'], mouth_x=11, mouth_y=23, face_extra=[sk_face])
def sk_fit(f):
    hair(f, '#121114', '#1a3a18', back_len=24, side_len=25.5,
         locks=fringe_locks(5, 31.4, 7, 3.4, 1.6, 0.35)
         + [([s * 4.6, 30.5, z], [s * 0.35, -1, 0.1], 5.5, 1.7) for s in (1, -1) for z in (-2.6, -0.2, 2.2)]
         + [([x, 30.5, 4.7], [x * 0.05, -1, 0.2], 6.5, 2.0) for x in (-2.6, 0, 2.6)])
    for x, ln in ((-2.6, 4.2), (-0.8, 3.4), (1.2, 4.6), (3.0, 3.8)):                  # green ends over the face
        lock(f, 'head', [x, 31.0, -4.9], [x * 0.08, -1, -0.2], ln, 1.6, 0.7, (SK_G2, SK_G, SK_G))
    for s in (1, -1):
        for z in (-2.6, -0.2, 2.2):
            f.add('head', [s * 4.6 + (-0.2 if s > 0 else -1.4), 24.6, z - 0.7], [s * 4.6 + (1.4 if s > 0 else 0.2), 26.2, z + 0.7], SK_G)
    # the curl on top
    for i in range(6):
        a = i / 6 * math.tau
        cx, cz = math.cos(a) * 1.3, math.sin(a) * 1.3 - 0.5
        f.add('head', [cx - 0.55, 33.6 + i * 0.25, cz - 0.55], [cx + 0.55, 34.4 + i * 0.25, cz + 0.55], '#121114' if i < 4 else SK_G2)
    f.add('head', [-0.6, 32.8, -1.1], [0.6, 33.8, 0.1], '#121114')
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.32, SK_K, {'front': lambda x, y: SK_G2 if .38 < x < .62 and y < .5 else SK_K})
    for s in (1, -1):
        f.add('body', [s * 2.0 - 0.6, 23.0, -2.6], [s * 2.0 + 0.6, 25.0, -2.3], SK_R)            # red-lined hood edges
    for k, (y0, rot) in enumerate(((13.6, 8), (12.2, -6))):                            # two belts, red buckles
        f.add('body', [-4.6, y0, -2.6], [4.6, y0 + 1.0, 2.6], SK_K2, rot=[0, 0, rot], origin=[0, y0 + .5, 0])
        f.add('body', [-1.6 + k * 2.4, y0 - 0.2, -2.85], [-0.2 + k * 2.4, y0 + 1.2, -2.6], SK_R, {'front': lambda x, y: SK_K if .3 < x < .7 and .3 < y < .7 else SK_R})
    f.both('right_arm', [3.6, 14.0, -2.4], [8.4, 24.4, 2.4], SK_K)
    f.both('right_arm', [3.55, 14.4, -2.45], [8.45, 15.2, 2.45], SK_R); f.both('right_arm', [3.55, 16.0, -2.45], [8.45, 16.6, 2.45], SK_R)
    pants(f, SK_K, 2.0, baggy=0.45); shoes(f, '#55555c', '#2a2a2e', 2.0, lace='#9a9aa2')
    # the leafy cape: ragged strips of dark green hanging at his back
    for i, (x, ln) in enumerate(((-3.2, 9.0), (-1.6, 11.0), (0.0, 9.5), (1.6, 12.0), (3.2, 8.5))):
        f.add('body', [x - 0.85, 23.0 - ln, 2.35 + i % 2 * 0.15], [x + 0.85, 23.0, 2.75 + i % 2 * 0.15], SK_G2 if i % 2 else '#245e22')
    # his great root: banded brown and green, rising from his back over his shoulder, and another down behind him
    def root(r, d, segs, w):
        cols = [SK_BR if i % 2 == 0 else SK_G for i in range(len(segs))]
        strand(f, 'body', r, d, segs, [w * (1 - i * 0.03) for i in range(len(segs))], w * 0.9, cols)
    root([3.0, 20.0, 3.0], [-0.55, 1, 0.45], [2.2, 1.4] * 5, 3.6)
    root([1.5, 13.5, 3.0], [0.55, -0.7, 0.55], [2.0, 1.3] * 4, 3.2)
SPECS['seedling']['fit'] = sk_fit

# ================================================================== Xylan the Warlord
# pale, blue hair, blue eyes, stitched scars across both cheeks and a grin; a purple knight's helmet pushed up on his head
# (black visor bars, a horn); a purple high-collared coat with a ragged long skirt, a dark belt; black gloves; dark
# trousers in purple armoured boots; two swords on his back; his great double-bladed axe
XY_P, XY_P2, XY_P3, XY_B, XY_K = '#8a6ad8', '#6a52c0', '#a88ae8', '#4a4ab0', '#1c1a24'
def xy_paint(part, face, x, y, W, H, o):
    if part == 'body': return XY_P
    if part in ('rarm', 'larm'):
        if y >= 9: return XY_K
        return XY_P
    if part in ('rleg', 'lleg'):
        if face == 'bottom': return '#22203a'
        if y >= 6: return XY_P2
        return '#222026'
    return None
def xy_face(px, cm, dark):
    if dark: return
    st = (120, 14, 18, 255)
    for s in (0, 1):                                                                    # the stitched scars across his cheeks
        for i in range(8):
            x = (4 + i) if s == 0 else (27 - i); y = 23 - i // 3
            px[x, y] = st
            if i % 2 == 1: px[x, y - 1] = st; px[x, y + 1] = st
SPECS['xylan'] = dict(name='Xylan', skin='#f2dcd4', eyes='#3a6ad8', hair=['#22348a', '#3a5ad8'], paint=xy_paint,
    brow=['.kkkkk...', 'kk.......'], mouth=['k........k', '.kWkWkWkk.', '..kkkkkk..'], mouth_x=11, mouth_y=23, face_extra=[xy_face])
def xy_fit(f):
    hair(f, '#3a5ad8', '#22348a', back_len=23.5, side_len=25,
         locks=fringe_locks(6, 31.4, 7.6, 3.6, 1.6, 0.35) + [([2.2, 31.4, -4.85], [0.35, -1, -0.2], 5.0, 2.4)]
         + [([s * 4.6, 30.5, z], [s * 0.3, -1, 0.1], 5.0, 1.8) for s in (1, -1) for z in (-2.6, -0.2, 2.2)]
         + [([x, 30.5, 4.7], [x * 0.06, -1, 0.25], 7.0, 2.0) for x in (-2.6, 0, 2.6)])
    # the helmet, pushed up and back on his head: black visor bars across its front, a horn up and one out the side
    bars = lambda x, y: '#121018' if (.12 < x < .88 and .2 < y < .85 and int(x * 9) % 2 == 0) else XY_P2
    f.add('head', [-4.9, 32.6, -5.6], [4.9, 36.2, 1.6], XY_P2, {'front': bars, 'top': XY_P}, rot=[-14, 0, 0], origin=[0, 33.1, -1])
    f.add('head', [-5.0, 32.4, -5.8], [5.0, 33.0, 1.8], XY_P, rot=[-14, 0, 0], origin=[0, 33.1, -1])
    lock(f, 'head', [0.6, 36.0, -2.6], [0.1, 1, 0.25], 5.5, 1.8, 1.8, (XY_P, XY_P3, XY_P3), taper=(0.6, 0.3))
    lock(f, 'head', [-4.8, 34.6, -2.0], [-1, 0.35, 0.1], 4.2, 1.5, 1.5, (XY_P, XY_P3, XY_P3), taper=(0.6, 0.3))
    # coat: high collar, the body, a dark belt, a long ragged skirt open at the front
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.32, XY_P, {'front': lambda x, y: XY_P2 if abs(x - .5) < .05 else XY_P})
    f.add('body', [-3.6, 23.6, -2.8], [3.6, 26.0, 2.6], XY_P, {'front': lambda x, y: XY_P3 if y > .7 else XY_P})
    f.add('body', [-4.6, 12.2, -2.65], [4.6, 13.4, 2.65], XY_B, {'front': lambda x, y: '#9a9ac8' if .42 < x < .58 else XY_B})
    for side, (x0, x1) in (('r', (1.0, 4.6)), ('l', (-4.6, -1.0))):                   # front flaps, ragged hems
        for k in range(3):
            a = x0 + (x1 - x0) * k / 3; b = x0 + (x1 - x0) * (k + 1) / 3
            f.add('body', [a, 3.0 + (k % 2) * 1.6, -2.75], [b, 12.4, -2.35], XY_P if k % 2 else XY_P2)
    for k in range(6):                                                                  # back and sides
        a = -4.6 + k * 9.2 / 6
        f.add('body', [a, 2.2 + (k % 3) * 1.2, 2.35], [a + 9.2 / 6, 12.4, 2.75], XY_P if k % 2 else XY_P2)
    for s in (1, -1):
        f.add('body', [s * 4.35 - 0.2, 4.0, -2.4], [s * 4.35 + 0.2, 12.4, 2.4], XY_P2)
    f.both('right_arm', [3.6, 14.5, -2.4], [8.4, 24.6, 2.4], XY_P, {'top': XY_P3})
    f.both('right_arm', [3.55, 12.0, -2.45], [8.45, 14.6, 2.45], XY_K)                # black gloves
    f.both('right_arm', [3.3, 22.0, -2.7], [8.7, 25.0, 2.7], XY_B)                     # shoulder guards
    # armoured boots: purple plates with a diamond on the shin, pointed toes
    pants(f, '#222026', 6.0, baggy=0.3)
    shin = lambda x, y: XY_P3 if abs(x - .5) + abs(y - .45) * .6 < .22 else XY_P2
    f.both('right_leg', [-0.5, 0, -2.75], [4.5, 7.0, 2.5], XY_P2, {'front': shin, 'top': XY_P})
    f.both('right_leg', [0.6, 0, -4.0], [3.4, 1.4, -2.7], XY_P2)
    f.both('right_leg', [-0.6, 0, -2.9], [4.6, 0.4, 2.6], '#22203a')
    # two swords on his back, crossed
    for s in (1, -1):
        rot = [0, 0, s * 32]; o = [0, 17, 3.2]
        f.add('body', [-0.7, 9.0, 2.8], [0.7, 24.5, 3.8], XY_B, rot=rot, origin=o)                   # scabbard
        f.add('body', [-0.5, 24.5, 2.9], [0.5, 28.0, 3.7], '#3a3a52', rot=rot, origin=o)               # hilt
        f.add('body', [-1.4, 24.3, 2.7], [1.4, 24.9, 3.9], '#8a8ab0', rot=rot, origin=o)               # guard
    # the axe in his right hand: a long shaft, two crescent blades at the top
    A = lambda frm, to, c, rot=None, origin=None: f.add('right_arm', frm, to, c, rot=rot, origin=origin)
    A([5.5, 2.0, -3.6], [6.5, 30.0, -2.6], '#6a62a0')
    for y in range(4, 30, 3): A([5.4, y, -3.7], [6.6, y + 0.6, -2.5], '#8a8ac8')
    A([5.2, 29.6, -3.9], [6.8, 31.0, -2.3], '#4a3a9a')
    for s in (1, -1):                                                                  # the blades: out front and behind the shaft
        z0 = -3.1
        for k, (h, w, col) in enumerate(((10.0, 1.6, '#8a7ad8'), (8.6, 1.6, '#9a8ae0'), (6.6, 1.4, '#a898e8'), (4.0, 1.0, '#c4c4cc'))):
            za, zb = sorted([z0 + s * (0.5 + k * 1.5), z0 + s * (0.5 + k * 1.5 + w)])
            A([5.7, 25.0 - h / 2, za], [6.3, 25.0 + h / 2, zb], col)
        tipz = z0 + s * 6.4
        A([5.65, 30.0, min(tipz, tipz - s * 1.6)], [6.35, 31.6, max(tipz, tipz - s * 1.6)], '#c4c4cc')     # the crescent's horns
        A([5.65, 18.4, min(tipz, tipz - s * 1.6)], [6.35, 20.0, max(tipz, tipz - s * 1.6)], '#c4c4cc')
SPECS['xylan']['fit'] = xy_fit

# ================================================================== Queen Sainea
# pale, long hair black at the top running to dark red (a fringe over one eye, red flowers in it), brown eyes; a red
# off-the-shoulder sweater, a dark corset belt, dark grey cropped trousers, red-and-black striped socks, black lace-up boots
# with red laces, red flower cuffs (her parasol is her weapon: held, not part of the look)
SN_R, SN_R2, SN_K, SN_G = '#7a1410', '#5a0e0c', '#121014', '#2e2e32'
def sn_paint(part, face, x, y, W, H, o):
    if part == 'body':
        if y < 2 and face in ('front', 'back') and (x < 2 or x > 5): return '#f2e4e2'      # bare shoulders
        if 7 <= y <= 9: return '#3a3a40'                                                  # the corset belt
        return SN_R
    if part in ('rarm', 'larm'):
        return SN_R if y < 5 else None
    if part in ('rleg', 'lleg'):
        if face == 'bottom': return SN_K
        if y >= 9: return SN_K                                                            # boots
        if y >= 6: return SN_R if y % 2 == 0 else SN_K                                    # striped socks
        return SN_G
    return None
SPECS['sainea'] = dict(name='Queen Sainea', skin='#f2e4e2', eyes='#5a2a1a', hair=['#121014', '#5a0e0c'], paint=sn_paint,
    brow=['.kkkkkk..', 'k........'], eye=['..kkkkkk.', 'kkkkkkkkk', '.kooppok.', '.kWopook.', '.kooooOk.', '..kkkkk..', ''],
    mouth=['.kkkk.'], mouth_x=13, mouth_y=24)
def sn_fit(f):
    hair(f, '#121014', '#3a0a0a', back_len=14, side_len=18,
         locks=fringe_locks(5, 31.4, 7, 3.4, 1.6, 0.3) + [([1.8, 31.6, -4.85], [0.4, -1, -0.2], 6.0, 2.8)]
         + [([s * 4.6, 30, z], [s * 0.35, -1, 0.1], 10.0, 2.0) for s in (1, -1) for z in (-2.4, 0.2, 2.6)]
         + [([x, 30, 4.7], [x * 0.04, -1, 0.2], 13.0, 2.4) for x in (-2.8, 0, 2.8)])
    for s in (1, -1):                                                                  # the red ends of her hair
        for z in (-2.4, 0.2, 2.6): f.add('head', [s * 4.6 - 0.9, 20.0, z - 0.9], [s * 4.6 + 0.9, 23.0, z + 0.9], SN_R2)
    for x in (-2.8, 0, 2.8): f.add('head', [x - 1.1, 17.0, 4.0], [x + 1.1, 20.5, 6.2], SN_R2)
    for k, (x, y, z) in enumerate(((-4.6, 31.5, 1.0), (-4.9, 29.6, 2.6), (-3.6, 32.6, 3.2), (-4.7, 28.0, 0.0))):   # red flowers in her hair
        f.add('head', [x - 0.8, y - 0.8, z - 0.8], [x + 0.8, y + 0.8, z + 0.8], '#8a1812' if k % 2 else '#6a100c', rot=[0, 45, 45], origin=[x, y, z])
    # the sweater (off the shoulder), the corset belt, a cropped hem
    shell(f, 'body', [-4, 13.0, -2], [4, 22.6, 2], 0.28, SN_R, {'front': lambda x, y: '#3a3a40' if .2 < y < .45 else SN_R})
    f.add('body', [-4.4, 22.0, -2.4], [4.4, 22.9, 2.4], SN_R2)
    f.add('body', [-0.8, 15.2, -2.6], [0.8, 17.4, -2.35], '#8a1812')                     # the lacing
    pants(f, SN_G, 6.0, SN_R, baggy=0.2)
    shoes(f, SN_K, '#0a0a0c', 4.0, lace='#8a1812')
    # (her parasol is a weapon she holds - item xenowarriors:sainea_parasol - not part of her)
    for s in (1, -1):                                                                    # red flower cuffs
        f.add('right_arm' if s > 0 else 'left_arm', [s * 6 - 1.8, 12.4, -1.8], [s * 6 + 1.8, 13.6, 1.8], '#6a100c')
SPECS['sainea']['fit'] = sn_fit

# ================================================================== The Teacher (the Elementalist School, the user's manga panels)
# fair, messy black hair, round glasses pushed up on top of his head; a white lab coat (open, long sleeves) over a black
# shirt with a white tie, grey trousers, brown shoes (he carries a book)
TE_W, TE_W2, TE_K, TE_G = '#eeeef0', '#d4d4da', '#16161a', '#8a8a90'
def te_paint(part, face, x, y, W, H, o):
    if part == 'body':
        if face == 'front' and 3 <= x <= 4: return '#f4f4f6' if y < 9 else TE_K     # the white tie on the black shirt
        if face == 'front' and 2 <= x <= 5: return TE_K                              # the shirt between the coat
        return TE_W
    if part in ('rarm', 'larm'):
        return TE_W if y < 11 else None                                                # long coat sleeves
    if part in ('rleg', 'lleg'):
        if y >= 10: return '#5a3a22'                                                   # brown shoes
        return TE_G
    return None
SPECS['teacher'] = dict(name='Teacher', skin='#eccab0', eyes='#2a2018', hair=['#121214', '#26262c'], paint=te_paint,
    brow=['.kkkkk...', '.........'], eye=['..kkkkk..', '.kkkkkkk.', '.kWoppk..', '.kooook..', '..kkkk...', '', ''],
    mouth=['.kkkk.'], mouth_x=13, mouth_y=24)
def te_fit(f):
    hair(f, '#121214', '#26262c', back_len=26.5, side_len=28.5,
         locks=fringe_locks(6, 31.6, 6, 3.6, 1.6, 0.3) + [([s * 4.4, 31, z], [s * 0.45, -0.6, 0], 3.5, 1.8) for s in (1, -1) for z in (-2, 1.5)])
    for s in (1, -1):                                                                  # round glasses pushed up on his head
        cx = s * 1.9
        for (x0, y0, x1, y1) in ((cx - 1.5, 33.0, cx + 1.5, 33.4), (cx - 1.5, 35.6, cx + 1.5, 36.0), (cx - 1.7, 33.2, cx - 1.3, 35.8), (cx + 1.3, 33.2, cx + 1.7, 35.8)):
            f.add('head', [x0, y0, -3.6], [x1, y1, -3.2], '#2a2a30', rot=[-35, 0, 0], origin=[0, 32.5, -2.5])
        f.add('head', [cx - 1.3, 33.4, -3.45], [cx + 1.3, 35.6, -3.35], '#cfe6f2', rot=[-35, 0, 0], origin=[0, 32.5, -2.5])
        f.add('head', [s * 4.1, 32.2, -2.8], [s * 4.5, 32.6, 1.5], '#2a2a30')                # the arms over his ears
    f.add('head', [-0.4, 34.0, -3.6], [0.4, 34.4, -3.2], '#2a2a30', rot=[-35, 0, 0], origin=[0, 32.5, -2.5])   # the bridge
    # the open white coat: long, lapels, over the black shirt and white tie
    shell(f, 'body', [-4, 6.5, -2], [4, 24, 2], 0.3, TE_W, {'front': lambda x, y: TE_K if .3 < x < .7 and y > .3 else (TE_W2 if .25 < x < .3 or .7 < x < .75 else TE_W)})
    f.add('body', [-0.5, 14.5, -2.45], [0.5, 23.2, -2.3], '#f4f4f6')                     # the tie
    f.add('body', [-1.4, 22.6, -2.5], [1.4, 24.0, -2.3], TE_K)                           # the shirt collar
    for s in (1, -1):
        f.add('body', [s * 1.2 - (0.9 if s > 0 else -0.9) * 0 - 0.4, 18.0, -2.5], [s * 1.2 + 0.4, 23.6, -2.32], TE_W2)   # lapels
    pants(f, TE_G, 0.0, TE_G, baggy=0.15)
    shoes(f, '#5a3a22', '#3a2412', 3.0)
SPECS['teacher']['fit'] = te_fit

ORDER = ['old_fox_king', 'mimicry', 'seedling', 'xylan', 'sainea', 'teacher']

def build(key):
    spec = SPECS[key]
    fit = Fit(); spec['fit'](fit)
    atlas = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    pack(fit, atlas, region=(0, 0, 256, 256))
    skin = paint_skin(spec); face = face_img(spec)
    skin.save(TEX + key + '.png'); atlas.save(TEX + key + '_details.png'); face.save(TEX + key + '_face.png')
    npcs.darken(skin).save(TEX + key + '_dark.png'); npcs.darken(atlas).save(TEX + key + '_dark_details.png')
    face_img(spec, dark=True).save(TEX + key + '_face_dark.png')
    mj = export(fit, MOD + key + '.json')
    print(key, len(fit.cubes))
    return mj, skin, atlas, face

def build_maddie():
    """Maddie for the story scenes: her SR look with her angel wings (white, black tips) in the one model."""
    sys.path.insert(0, '/home/claude/xw/sr'); import sr_named
    spec = sr_named.SPECS['sr_maddie']
    wj = json.load(open(MOD + 'wing_angel_maddie.json'))
    watlas = Image.open(TEX + 'wing_angel_maddie_details.png').convert('RGBA')
    atlas = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    atlas.paste(watlas.crop((0, 0, 256, 140)), (0, 0))
    fit = Fit(); spec['fit'](fit)
    pack(fit, atlas, region=(0, 144, 256, 256))
    atlas.save(TEX + 'maddie_details.png')
    for suf in ('', '_face'):                                                             # her skin and face as they are (the skin's slim already)
        Image.open(TEX + 'sr_maddie' + suf + '.png').save(TEX + 'maddie' + suf + '.png')
    face = Image.open(TEX + 'maddie_face.png').convert('RGBA')
    mj = export(fit, MOD + 'maddie.json')
    mj['bones']['body']['children'] += [c for c in wj['bones']['body']['children'] if c.get('name') in ('right_wing', 'left_wing')]
    json.dump(mj, open(MOD + 'maddie.json', 'w'), separators=(',', ':'))
    print('maddie', len(fit.cubes))
    return mj, Image.open(TEX + 'maddie.png').convert('RGBA'), atlas, face

if __name__ == '__main__':
    which = sys.argv[1:] or ORDER + ['maddie']
    tiles = []
    for key in which:
        mj, skin, atlas, face = build_maddie() if key == 'maddie' else build(key)
        im = U.preview(mj, skin, atlas, face, yaws=(20, 160), scale=6)
        ImageDraw.Draw(im).text((6, 6), key, fill=(255, 255, 255)); tiles.append(im)
    tw, th = tiles[0].size
    cols = min(3, len(tiles))
    sheet = Image.new('RGB', (tw * cols, th * ((len(tiles) + cols - 1) // cols)), (30, 30, 36))
    for i, t in enumerate(tiles): sheet.paste(t, ((i % cols) * tw, (i // cols) * th))
    sheet.save('/tmp/claude-0/-home-claude/b2fe60cb-fd40-5a94-8ee2-7d1a501fd998/scratchpad/people/sheet.png'); print(sheet.size)
