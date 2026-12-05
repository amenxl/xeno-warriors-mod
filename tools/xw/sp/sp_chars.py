"""The Sky Patrol playables, season 1 looks: Kyrie, Lexy, Max (Sintrie) and Sam. Each gets a skin, 3D details (hair,
clothes, gear), an HD face and Skylander wings (a wing style from tools/xw/wings, recoloured), all on one detail atlas."""
import sys, math, json, copy
sys.path.insert(0, '/home/claude/xw/ultima'); sys.path.insert(0, '/home/claude/xw/npcs'); sys.path.insert(0, '/home/claude/xw/outfits'); sys.path.insert(0, '/home/claude/xw/detail')
import ultima as U
import npcs, core
from npcs import hair, shell, Fit, pack, paint_skin, face_img, fringe_locks, Adapter, C
from PIL import Image

RES = '/home/claude/xeno-warriors-mod/src/main/resources/assets/xenowarriors/'

def lock(f, root, d, ln, w, cols, thick=0.8, taper=(0.8, 0.55), bone='Head', tip=(0.3, 0.2)):
    core.lock(Adapter(f), bone, root, d, ln, w, thick, cols, wide='x', taper=taper, tip_len=tip)

STAR = ['...k...', '..kkk..', 'kkkkkkk', '.kkkkk.', '..kkk..', '.kk.kk.', 'kk...kk']

def plate(f, bone, rows, cx, ytop, z, cell, col):
    """A pixel pattern built from thin plates (so it stays sharp), merged into horizontal runs."""
    x0 = cx - len(rows[0]) * cell / 2
    for r, row in enumerate(rows):
        c = 0
        while c < len(row):
            if row[c] != 'k': c += 1; continue
            e = c
            while e < len(row) and row[e] == 'k': e += 1
            f.add(bone, [x0 + c * cell, ytop - (r + 1) * cell, z], [x0 + e * cell, ytop - r * cell, z + 0.12], col, shade=False)
            c = e

def stripes(a, b, n=2):
    """Horizontal stripes: rows alternate every n pixels (for the skin painter)."""
    return lambda y: a if (y // n) % 2 == 0 else b

# ====================================================================== KYRIE
K_SKIN, K_EYE = '#7a4c34', '#7a4ad8'
KH1, KH2, KH3 = '#2e1a3a', '#4a2a5c', '#6a4480'
K_BLK, K_WHT, K_LAV = '#18161c', '#ecebf0', '#d6d2e6'

def kyrie_paint(part, face, x, y, W, H, outer):
    if part == 'body':
        if y >= 9: return K_BLK if not (y == 9) else '#2a2a30'                # belt line
        if face == 'top': return K_WHT
        return K_BLK if (y // 2) % 2 == 0 else K_WHT                          # black & white stripes
    if part in ('rarm', 'larm'):
        if y < 8: return K_LAV                                                # pale sleeves pushed up
        if part == 'larm' and y >= 9: return K_BLK                           # one fingerless glove (her left)
        return None
    if part in ('rleg', 'lleg'):
        if y >= 10: return K_BLK if y < 11 or face != 'front' else K_WHT     # boots with white toes
        if face == 'front' and 4 <= y <= 5 and 1 <= x <= 2: return K_WHT     # ripped knees
        return K_BLK
    return None

def kyrie(f):
    kyrie_hair(f)
    kyrie_clothes(f)

def kyrie_hair(f):
    # long side locks framing her face, a white streak at the part, two shell space-buns and a heart ahoge
    hair(f, KH1, KH2, back_len=25, side_len=26,
         locks=[([s * 3.7, 31.6, -4.55], [s * 0.1, -1, -0.1], 11.0, 2.0) for s in (1, -1)]
         + [([s * 1.6, 32.0, -4.7], [s * 0.35, -1, -0.2], 3.2, 2.2) for s in (1, -1)]
         + [([s * 4.6, 30, z], [s * 0.2, -1, 0.1], 4.5, 1.8) for s in (1, -1) for z in (-0.5, 2.5)])
    f.add('head', [-0.6, 31.2, -4.85], [0.3, 32.4, -4.55], '#f2eef6')                      # white streak at the part
    for s_ in (1, -1):                                                                  # the shell buns: round, ridged
        cx, cz = s_ * 2.7, 0.6
        for (w, y0, y1) in ((3.6, 32.8, 33.8), (4.2, 33.8, 35.0), (4.0, 35.0, 36.0), (3.2, 36.0, 36.8), (2.0, 36.8, 37.4)):
            f.add('head', [cx - w / 2, y0, cz - w / 2], [cx + w / 2, y1, cz + w / 2], KH2,
                  {'front': lambda x, y: KH3 if int(x * 5) % 2 == 0 else KH2, 'top': lambda x, y: KH3 if int(x * 4) % 2 == 0 else KH2,
                   'right': lambda x, y: KH3 if int(x * 5) % 2 == 0 else KH2, 'left': lambda x, y: KH3 if int(x * 5) % 2 == 0 else KH2})
        f.add('head', [cx - 1.4, 32.5, cz - 1.4], [cx + 1.4, 33.0, cz + 1.4], '#a8a0b8')    # little hair ring
    for dx, dy in ((-0.9, 0.6), (0.9, 0.6), (-0.5, 0.0), (0.5, 0.0), (0, -0.5), (-1.3, 1.1), (1.3, 1.1), (-0.5, 1.4), (0.5, 1.4)):
        f.add('head', [dx - 0.25, 33.4 + dy, -2.6], [dx + 0.25, 33.9 + dy, -2.2], KH3)     # heart ahoge

def kyrie_clothes(f):
    # striped long-sleeve with the sleeves pushed up, belt, ripped black jeans, boots
    shell(f, 'body', [-4, 12.4, -2], [4, 24, 2], 0.3, K_WHT, {'front': lambda x, y: K_BLK if int(y * 11.6) % 2 == 0 else K_WHT,
                                                            'back': lambda x, y: K_BLK if int(y * 11.6) % 2 == 0 else K_WHT,
                                                            'right': lambda x, y: K_BLK if int(y * 11.6) % 2 == 0 else K_WHT,
                                                            'left': lambda x, y: K_BLK if int(y * 11.6) % 2 == 0 else K_WHT})
    f.add('body', [-4.4, 11.8, -2.45], [4.4, 12.8, 2.45], '#2a2a30')                   # belt
    f.add('body', [-1.0, 11.9, -2.6], [1.0, 12.7, -2.4], '#c8c8d0')                    # buckle
    f.add('body', [-4.5, 11.6, -2.5], [-2.0, 12.2, 2.5], '#ececf0')                    # white sash end
    f.both('right_arm', [3.62, 17.4, -2.38], [8.38, 24.38, 2.38], K_LAV)
    f.both('right_arm', [3.5, 16.8, -2.5], [8.5, 17.8, 2.5], '#c4bfd8')                 # pushed-up roll
    f.add('left_arm', [-8.5, 12.0, -2.5], [-3.5, 15.2, 2.5], K_BLK, {'bottom': K_SKIN})  # fingerless glove (her left)
    f.add('left_arm', [-8.55, 14.8, -2.55], [-3.45, 15.2, 2.55], '#f0f0f0')
    f.both('right_leg', [-0.35, 2.4, -2.35], [4.35, 12.3, 2.35], K_BLK,
           {'front': lambda x, y: '#e8e8ee' if .5 < y < .62 and .2 < x < .8 and int(x * 9) % 2 == 0 else K_BLK})
    f.both('right_leg', [-0.4, 0, -2.6], [4.4, 3.4, 2.4], '#121016', {'front': lambda x, y: '#ececf0' if y > .55 else '#121016'})
    f.both('right_leg', [0.1, 0, -3.15], [3.9, 1.4, -2.6], '#ececf0')                  # white toe cap
    f.both('right_leg', [-0.45, 0, -3.25], [4.45, 0.35, 2.45], '#ececf0')

def kyrie_marks(px, cm, dark):
    for x, y in [(4, 21), (5, 22), (5, 23), (25, 21), (26, 22), (26, 23)]: px[x, y] = (24, 14, 20, 255)   # dark liner drips
KYRIE = dict(skin=K_SKIN, eyes=K_EYE, hair=[KH1, KH2], paint=kyrie_paint,
             brow=['..kkkkkk.', 'kk.......'],
             eye=['.kkkkkkk.', 'kkkkkkkkk', '.wdOOodw.', '.wWOpoOw.', '.wOoopOw.', '..wOOOw..', '.kkkkkk..'],
             mouth=['.rrrr.', '.rRRr.'], mouth_x=13, mouth_y=24, face_extra=[kyrie_marks],
             wing=('kyrie', '#5e3a80'), fit=kyrie)

# ---------------------------------------------------------------------- KYRIE, SEASON 2
# (the user's picture: a black tank top, white off-the-shoulder sleeves with flared cuffs, a short white pleated skirt
#  with a black belt and a dotted teal-to-purple sash tied in a bow at her hip, bare legs, dark knee socks with a band
#  at the top and a white band at the ankle, little white ribbon bows, dark purple flats; a cross earring)
K2_TOP, K2_WHT, K2_WHT2, K2_SOCK, K2_SOCK2, K2_SHOE = '#1c1820', '#eeecf4', '#cfcadc', '#5a3a3a', '#2c1a22', '#2a1e34'
K2_SASH = ['#3a6a7a', '#4a5a8a', '#6a4a9a', '#8a5ab8']

def kyrie_s2_paint(part, face, x, y, W, H, outer):
    if part == 'body':
        if y >= 8: return K2_WHT                                              # (under the skirt)
        if y == 0 and (x <= 1 or x >= W - 2): return K_SKIN                   # bare shoulders by the straps
        return K2_TOP
    if part in ('rarm', 'larm'):
        if y < 2: return K_SKIN                                               # bare shoulder
        if y >= 11: return K_SKIN                                             # hands
        return K2_WHT
    if part in ('rleg', 'lleg'):
        if y < 5: return K_SKIN                                               # bare thighs
        if y == 5: return K2_SOCK2                                            # the band at the sock top
        if y == 10: return K2_WHT                                             # white band at the ankle
        if y == 11: return K2_SHOE
        return K2_SOCK
    return None

def kyrie_s2(f):
    kyrie_hair(f)
    for s_ in (1, -1):                                                                   # cross earrings
        f.add('head', [s_ * 4.2 - 0.12, 26.0, -0.3], [s_ * 4.2 + 0.12, 27.6, 0.3], '#e8e8f0')
        f.add('head', [s_ * 4.2 - 0.12, 27.0, -0.75], [s_ * 4.2 + 0.12, 27.3, 0.75], '#e8e8f0')
    # black tank top with thin straps
    shell(f, 'body', [-4, 15.6, -2], [4, 23.6, 2], 0.25, K2_TOP)
    for sx in (1, -1):
        f.add('body', [sx * 2.6 - 0.5, 23.4, -2.3], [sx * 2.6 + 0.5, 24.1, 2.3], K2_TOP)
    # short white pleated skirt, flaring out (pleats: alternating light / shade)
    pleat = lambda x, y: K2_WHT2 if int(x * 10) % 2 == 0 else K2_WHT
    f.add('body', [-4.35, 13.6, -2.35], [4.35, 15.9, 2.35], K2_WHT, {'front': pleat, 'back': pleat, 'right': pleat, 'left': pleat})
    f.add('body', [-4.8, 11.2, -2.8], [4.8, 13.8, 2.8], K2_WHT, {'front': pleat, 'back': pleat, 'right': pleat, 'left': pleat, 'bottom': K2_WHT2})
    f.add('body', [-4.5, 15.4, -2.5], [4.5, 16.0, 2.5], '#141216')                       # black belt
    f.add('body', [-0.5, 15.35, -2.62], [0.5, 16.05, -2.5], '#b8b8c4')                   # buckle
    # the sash: dotted panels draped over the skirt's front-left, teal fading to purple, a big bow at her left hip
    dots = lambda c: (lambda x, y: '#1a1a24' if (int(x * 9) + 2 * int(y * 4)) % 5 == 0 else c)
    for i, c in enumerate(K2_SASH):
        x0 = -4.95 + i * 0.35
        f.add('body', [x0, 11.0 + (3 - i) * 0.5, -2.95 - i * 0.02], [x0 + 2.6, 15.6 - i * 0.3, -2.82 - i * 0.02], c,
              {'front': dots(c), 'left': dots(c)})
    f.add('body', [-5.15, 11.2, -2.6], [-4.85, 15.4, 0.8], K2_SASH[0], {'left': dots(K2_SASH[0])})   # round the hip
    f.add('body', [-5.3, 14.4, -2.2], [-4.95, 16.6, -0.4], K2_SASH[2])                 # bow loops at the hip
    f.add('body', [-5.3, 14.4, 0.2], [-4.95, 16.4, 1.8], K2_SASH[3])
    f.add('body', [-5.4, 14.9, -0.5], [-5.0, 15.9, 0.3], '#1a1a24')                    # the knot
    f.add('body', [-5.25, 11.6, -0.4], [-4.95, 14.6, 0.2], K2_SASH[1])                 # its tails
    # white off-the-shoulder sleeves: loose, flaring at the wrist
    f.both('right_arm', [3.62, 13.2, -2.38], [8.38, 21.8, 2.38], K2_WHT, {'top': K2_WHT2})
    f.both('right_arm', [3.35, 12.2, -2.65], [8.65, 14.0, 2.65], K2_WHT, {'bottom': K_SKIN, 'front': lambda x, y: K2_WHT2 if int(x * 6) % 2 else K2_WHT})
    f.both('right_arm', [3.5, 21.4, -2.5], [8.5, 22.0, 2.5], K2_WHT2)                    # the sleeve's top hem
    # socks are painted on; ribbon bows at the ankles, flats
    f.both('right_leg', [4.25, 1.6, -0.15], [4.6, 2.2, 0.15], K2_WHT)                    # bow knot
    f.both('right_leg', [4.3, 1.9, -0.9], [4.55, 2.9, -0.15], K2_WHT2)                   # loops
    f.both('right_leg', [4.3, 1.9, 0.15], [4.55, 2.9, 0.9], K2_WHT2)
    f.both('right_leg', [-0.3, 0, -2.55], [4.3, 1.05, 2.35], K2_SHOE)
    f.both('right_leg', [0.2, 0, -3.0], [3.8, 0.85, -2.5], K2_SHOE)
    f.both('right_leg', [-0.35, 0, -3.1], [4.35, 0.25, 2.4], '#16101e')                 # soles

KYRIE_S2 = dict(KYRIE, paint=kyrie_s2_paint, fit=kyrie_s2)

# ====================================================================== LEXY
L_SKIN, L_EYE = '#a2704e', '#c89048'
LH1, LH2, LH3 = '#3a3aa0', '#5050c0', '#7070d8'
L_BLUE, L_BLK, L_PANT, L_STRIPE = '#2a3ac8', '#141418', '#16242a', '#6050c8'

def lexy_paint(part, face, x, y, W, H, outer):
    if part == 'body':
        if y >= 10: return L_PANT
        return L_BLUE
    if part in ('rarm', 'larm'):
        if y < 4: return L_BLUE
        if 6 <= y <= 7: return L_BLK                                         # wristbands
        return None
    if part in ('rleg', 'lleg'):
        if y >= 11: return L_BLK                                             # flats
        if face in ('right', 'left') and x == W // 2: return L_STRIPE
        return L_PANT
    return None

def lexy(f):
    # long blue-violet hair up in a high ponytail with a cream bow, white diamond clips
    hair(f, LH1, LH2, back_len=22, side_len=24,
         locks=fringe_locks(5, 31, 7.0, 4.0, 1.8, 0.3) + [([s * 3.9, 31.0, -4.4], [s * 0.15, -1, -0.1], 7.5, 2.0) for s in (1, -1)])
    f.add('head', [-1.6, 31.2, 4.2], [1.6, 33.2, 6.0], LH2)                              # ponytail root
    lock(f, [0.0, 32.2, 5.4], [0, -0.35, 1.0], 6.0, 3.4, (LH1, LH2, LH3), thick=2.4)
    lock(f, [0.0, 29.5, 8.6], [0, -1, 0.35], 16.0, 3.2, (LH2, LH1, LH3), thick=2.2, taper=(0.75, 0.35))
    for s in (1, -1):                                                                   # cream bow
        f.add('head', [s * 0.7 if s > 0 else -2.9, 32.2, 5.4], [2.9 if s > 0 else -0.7, 34.0, 6.4], '#f2ead2')
    f.add('head', [-0.7, 32.6, 5.3], [0.7, 33.6, 6.6], '#e2d8b8')
    for s in (1, -1):                                                                   # diamond clips
        f.add('head', [s * 3.4 - 0.5, 29.6, -5.4], [s * 3.4 + 0.5, 31.0, -5.1], '#f4f4ff')
        f.add('head', [s * 2.5 - 0.4, 30.6, -5.4], [s * 2.5 + 0.4, 31.8, -5.1], '#f4f4ff')
    # the black mask with the white zigzag, tied over the lower face
    # her mask, fully 3D: a black scarf over the lower face, wrapping round, tied at the back, the end draped down the front
    f.add('head', [-4.45, 23.8, -4.8], [4.45, 26.8, -4.35], L_BLK)                        # front
    for s_ in (1, -1):
        x0, x1 = (4.1, 4.5) if s_ > 0 else (-4.5, -4.1)
        f.add('head', [x0, 24.2, -4.8], [x1, 26.6, 4.5], L_BLK)                            # wraps round the sides
    f.add('head', [-4.5, 24.2, 4.1], [4.5, 26.6, 4.5], L_BLK)                               # and the back
    f.add('head', [-1.0, 24.6, 4.5], [1.0, 26.2, 5.4], '#222228')                            # the knot
    lock(f, [0.4, 25.0, 5.2], [0.15, -1, 0.35], 3.6, 1.2, (L_BLK, '#222228', L_BLK), thick=0.3)
    ZIG = ['k.....k.....k.....k...', '.k...k.k...k.k...k.k..', '..k.k...k.k...k.k...k.', '...k.....k.....k.....k',
           '......................', '.k.k...k.k...k.k...k..', '..k.....k.....k.....k.']
    C_ = 0.4; X0 = -4.4
    for r, row in enumerate(ZIG):                                                          # the white zigzag, as thin plates
        for c, ch in enumerate(row):
            if ch == 'k':
                f.add('head', [X0 + c * C_, 26.5 - (r + 1) * C_, -4.9], [X0 + (c + 1) * C_, 26.5 - r * C_, -4.8], '#eceef8', shade=False)
    f.add('head', [-3.4, 22.2, -4.75], [-0.4, 24.0, -4.4], L_BLK)                          # the end draped under her chin
    f.add('head', [-3.0, 23.0, -4.85], [-2.2, 23.6, -4.74], '#d8d8e0')                      # with a little buckle
    # blue tee, black capelet with a strap, wristbands, baggy pants with stripes and little bows, flats
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.3, L_BLUE)
    f.both('right_arm', [3.62, 20.0, -2.38], [8.38, 24.38, 2.38], L_BLUE)
    shell(f, 'body', [-4.6, 19.0, -2.6], [4.6, 24.4, 2.6], 0.25, L_BLK, {'bottom': L_BLK})          # capelet
    f.both('right_arm', [3.3, 20.0, -2.8], [8.8, 24.8, 2.8], L_BLK)
    f.add('body', [-3.2, 20.6, -3.15], [0.6, 21.4, -2.9], '#d8d8e0', rot=[0, 0, -25], origin=[-1.3, 21.0, -3.0])   # strap
    f.add('body', [1.6, 19.8, -3.1], [2.4, 20.6, -2.9], '#f4f4ff')                     # little white x
    f.both('right_arm', [3.5, 14.4, -2.5], [8.5, 16.0, 2.5], L_BLK)                    # wristbands
    f.both('right_leg', [-0.55, 1.2, -2.55], [4.55, 12.3, 2.55], L_PANT,
           {'right': lambda x, y: L_STRIPE if .4 < x < .6 else L_PANT, 'left': lambda x, y: L_STRIPE if .4 < x < .6 else L_PANT})
    for y in (8.0, 4.0):
        f.both('right_leg', [4.4, y, -0.9], [4.9, y + 1.0, 0.9], '#c8c8f0')            # little bows on the side
    f.both('right_leg', [-0.6, 1.0, -2.6], [4.6, 2.0, 2.6], L_STRIPE)                  # cuffs
    f.both('right_leg', [-0.3, 0, -2.6], [4.3, 1.1, 2.3], L_BLK)
    f.both('right_leg', [0.2, 0, -3.1], [3.8, 0.8, -2.6], L_BLK)

def lexy_mask(px, cm, dark):
    W = (236, 238, 248, 255)
    for y in range(21, 30):
        for x in range(2, 30): px[x, y] = (20, 20, 24, 255)
    for x in range(2, 30):                                                    # a white zigzag across it, like her mask
        px[x, 23 + abs((x + 2) % 8 - 4) * 3 // 4] = W
    for x in range(3, 30, 8):                                                 # little diamonds under the points
        px[x + 1, 27] = W; px[x, 28] = W; px[x + 2, 28] = W; px[x + 1, 29] = W
    for x in (2, 29):
        for y in range(22, 30): px[x, y] = (12, 12, 14, 255)
LEXY = dict(skin=L_SKIN, eyes=L_EYE, hair=[LH1, LH2], paint=lexy_paint,
            brow=['.........', '..kkkkk..', 'kk.......'],
            eye=['..kkkkkk.', 'kkkkkkkkk', '.wOOooOw.', '.wWOpoOw.', '.wOoopOw.', '..wOOOw..', '..kkkkk..'],
            mouth=['......'], mouth_x=13, mouth_y=26, face_extra=[lexy_mask],
            wing=('angel_small', '#f4f2f8'), fit=lexy)

# ---------------------------------------------------------------------- LEXY, SEASON 2 (with the Sky Rebellion)
# (the user's picture: a black hood up with a red lining and a pointed tip, her blue-violet ponytail out the back and a
#  cream ear poking out; red eyes; a thick black scarf-mask with red patterns and a red strap with a buckle wrapped up to
#  her eyes; a black top with white straps; long black claw gloves with red claws; black shorts to the knee; white socks,
#  black shoes; small blue wings)
L2_K, L2_K2, L2_RED, L2_RED2, L2_SOCK = '#121216', '#1e1e24', '#c8242c', '#7a1418', '#ecebf2'
L2_WING = '#3050d0'

def lexy_s2_paint(part, face, x, y, W, H, outer):
    if part == 'body':
        if y >= 10: return L2_K
        if face == 'front' and x in (1, 6) and y < 8: return L2_SOCK            # white straps
        if face == 'front' and y == 9: return '#2a2a30'
        return L2_K
    if part in ('rarm', 'larm'):
        if y < 5: return None                                                 # bare arms
        if y == 5: return L2_SOCK                                             # glove tops
        return L2_K
    if part in ('rleg', 'lleg'):
        if y < 6: return '#3a3a42' if face in ('right', 'left') and x == W // 2 else L2_K
        if y >= 11: return L2_K
        return L2_SOCK
    return None

def lexy_s2(f):
    # her hair under the hood: bangs and side locks, then the ponytail out the back
    hair(f, LH1, LH2, back_len=26, side_len=27, locks=fringe_locks(5, 31, 7.0, 3.6, 1.8, 0.3) + [([s * 3.9, 31.0, -4.4], [s * 0.15, -1, -0.1], 6.0, 1.8) for s in (1, -1)])
    lock(f, [1.4, 33.6, 3.8], [0.35, 0.9, 0.6], 5.0, 3.2, (LH2, LH3, LH2), thick=2.4)            # up out of the hood
    lock(f, [3.4, 37.4, 6.4], [0.35, -1, 0.45], 22.0, 3.4, (LH3, LH2, '#1e1e50'), thick=2.4, taper=(0.8, 0.4))   # and all the way down
    # the hood: black, a red lining round the face, a pointed tip at the top
    f.add('head', [-5.0, 32.2, -4.4], [5.0, 33.8, 5.2], L2_K)                              # top
    f.add('head', [-5.0, 23.6, 4.4], [5.0, 33.8, 5.4], L2_K)                               # back
    for s_ in (1, -1):
        x0, x1 = (4.3, 5.2) if s_ > 0 else (-5.2, -4.3)
        f.add('head', [x0, 23.6, -4.6], [x1, 33.8, 5.4], L2_K)                             # sides
        f.add('head', [x0 - (0.2 if s_ > 0 else -0.2), 23.8, -4.9], [x1 - (0.2 if s_ > 0 else -0.2), 32.4, -4.5], L2_RED)   # the red lining
    f.add('head', [-4.6, 31.8, -4.9], [4.6, 32.6, -4.5], L2_RED)
    f.add('head', [-4.2, 33.0, -3.2], [-0.6, 35.6, 1.2], L2_K, rot=[0, 0, 28], origin=[-2.4, 33.6, -1])   # the tip
    f.add('head', [1.8, 33.4, 0.4], [3.4, 36.0, 1.4], '#e0c4a2', rot=[0, 0, -12], origin=[2.6, 33.6, 0.9])  # cream ear
    f.add('head', [2.2, 33.8, 0.3], [3.0, 35.2, 0.5], '#c8a482', rot=[0, 0, -12], origin=[2.6, 33.6, 0.9])
    # the scarf-mask: thick black wraps from her neck up to her eyes, red patterns, a red strap and buckle
    patt = lambda x, y: L2_RED if (int(x * 14) + int(y * 6)) % 5 == 0 or abs(y - 0.5) < 0.06 else L2_K
    f.add('head', [-4.9, 21.6, -5.2], [4.9, 26.8, 4.9], L2_K, {'front': patt, 'right': patt, 'left': patt, 'back': patt})
    f.add('head', [-5.3, 21.8, -5.6], [5.3, 24.0, 5.3], L2_K2, {'front': patt})             # the outer wrap
    f.add('body', [-4.8, 21.4, -3.0], [4.8, 24.6, 3.0], L2_K, {'front': patt})               # round the neck
    f.add('body', [-4.4, 19.0, -3.3], [-0.8, 22.4, -2.8], L2_K2, {'front': patt}, rot=[0, 0, -8], origin=[-2.6, 22, -3])   # the end hanging down
    f.add('body', [-5.2, 21.0, -3.5], [1.8, 21.8, -3.2], L2_RED, rot=[0, 0, -32], origin=[-1.7, 21.4, -3.3])   # red strap
    f.add('body', [-4.6, 18.8, -3.6], [-3.4, 19.8, -3.3], '#c8c8d0')                          # buckle
    plate(f, 'head', ['k.k', '.k.', 'k.k'], 1.6, 26.2, -5.32, 0.4, L2_RED)                    # little red x's
    plate(f, 'body', ['k.k', '.k.', 'k.k'], 1.4, 23.6, -3.12, 0.35, L2_RED)
    # black top, white straps, belt with a white buckle
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.3, L2_K, {'front': lambda x, y: L2_SOCK if abs(x - .2) < .05 or abs(x - .8) < .05 else L2_K})
    f.add('body', [-4.4, 12.0, -2.4], [4.4, 12.9, 2.4], '#1a1a1e')
    f.add('body', [-0.6, 12.1, -2.55], [0.6, 12.8, -2.4], '#e8e8ee')
    # long claw gloves: black, red claws
    f.both('right_arm', [3.62, 12.4, -2.38], [8.38, 18.2, 2.38], L2_K)
    f.both('right_arm', [3.55, 17.8, -2.45], [8.45, 18.4, 2.45], L2_SOCK)
    for k in range(3):
        f.both('right_arm', [4.3 + k * 1.3, 10.2, -1.9], [4.8 + k * 1.3, 12.4, -1.4], L2_RED2)
        f.both('right_arm', [4.35 + k * 1.3, 9.4, -1.85], [4.75 + k * 1.3, 10.3, -1.45], L2_RED)
    # black shorts to the knee, white socks painted, black shoes with light soles
    npcs.pants(f, L2_K, 6.2, '#1a1a1e', baggy=0.35)
    npcs.shoes(f, L2_K, "#d8eef0", 1.6)

LEXY_S2 = dict(LEXY, eyes='#c82828', paint=lexy_s2_paint, wing=('angel_small', L2_WING), fit=lexy_s2)

# ====================================================================== MAX (Sintrie)
M_SKIN, M_EYE = '#e8c0a8', '#8a3a2a'
MH1, MH2, MH3 = '#94a6a2', '#c2d8d2', '#e2f4ee'
M_TEE, M_STAR, M_SHORT = '#f8ecd4', '#a8a0e8', '#9a9aa2'

def max_paint(part, face, x, y, W, H, outer):
    if part == 'body':
        if y >= 9: return M_SHORT if y > 9 else '#1a1a1e'
        if face == 'front' and 2 <= y <= 5 and 3 <= x <= 5 and not (y == 2 and x != 4) and not (y == 5 and x == 4): return M_STAR
        return M_TEE
    if part in ('rarm', 'larm'):
        if y < 4: return M_TEE
        if y >= 9: return '#1a1a1e'                                          # black gloves
        return None
    if part in ('rleg', 'lleg'):
        if y < 4: return M_SHORT
        if y >= 8: return '#2a2a30'                                          # socks + shoes
        return None
    return None

def max_fit(f, royal=False):
    if royal: return max_royal(f)
    max_hair(f)
    max_clothes(f)

def max_hair(f):
    # messy silver-white hair hanging over his eyes
    hair(f, MH1, MH2, back_len=25, side_len=26,
         locks=[([x, 32.3, -4.7], [x * 0.08, -1, -0.45], 3.0 if abs(x) < 2 else 4.4, 2.0) for x in (-3.2, -1.6, 0.0, 1.6, 3.2)]
         + [([s * 4.6, 30.5, z], [s * 0.4, -1, 0.1], 4.6, 1.8) for s in (1, -1) for z in (-2.2, 0.8, 3.4)]
         + [([x, 31.0, 4.7], [x * 0.1, -1, 0.3], 5.2, 2.2) for x in (-2.6, 0.0, 2.6)])
    O_ = [-0.9, 25.8, -4.7]                                                                           # his cigarette, from the corner of his mouth
    f.add('head', [-3.6, 25.55, -4.95], [-1.4, 26.05, -4.45], '#f2f0ec', rot=[0, -30, 22], origin=O_, shade=False)
    f.add('head', [-1.4, 25.55, -4.95], [-0.9, 26.05, -4.45], '#d8a860', rot=[0, -30, 22], origin=O_, shade=False)
    f.add('head', [-4.0, 25.53, -4.97], [-3.6, 26.07, -4.43], '#ff7a2a', rot=[0, -30, 22], origin=O_, shade=False)
    for sx in (1, -1):
        lock(f, [sx * 0.4, 32.9, -3.6], [sx * 0.9, -0.5, -0.4], 3.6, 2.0, (MH2, MH1, MH3), thick=0.8)        # swept from his centre part
        lock(f, [sx * 0.5, 31.6, -4.8], [sx * 0.05, -1, -0.2], 4.4, 1.0, (MH1, MH2, MH3), thick=0.5)        # thin strands between his eyes
    for x, z in ((-2.2, -1.6), (1.0, -0.4), (2.6, 1.8), (-0.8, 2.2)):
        lock(f, [x, 32.6, z], [x * 0.3, 0.35, -0.8], 3.0, 2.2, (MH2, MH2, MH3), thick=0.9)   # messy, flat tufts

def max_clothes(f, royal=False):
    # cream tee with the lavender star, dark shoulder strap, black belt with pale-blue clips, grey cargo shorts
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.3, M_TEE)
    plate(f, 'body', STAR, 0.6, 21.4, -2.42, 0.48, M_STAR)                            # the lavender star
    f.both('right_arm', [3.62, 20.0, -2.38], [8.38, 24.38, 2.38], M_TEE)
    f.both('right_arm', [3.5, 19.6, -2.5], [8.5, 20.4, 2.5], '#1a1a1e')                  # black sleeve trim
    f.add('body', [-1.6, 21.6, -2.45], [1.6, 24.3, -2.3], '#1a1a1e')                       # black collar
    f.add('body', [-4.3, 23.6, -2.45], [4.3, 24.4, 2.45], '#1a1a1e')
    f.add('body', [-4.4, 11.6, -2.45], [4.4, 12.6, 2.45], '#18181c')                    # belt
    for x in (-2.6, 2.6): f.add('body', [x - 0.6, 11.0, -2.7], [x + 0.6, 12.8, -2.45], '#bfe4ec')   # pale-blue clips
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 15.0, 2.5], '#1a1a1e', {'bottom': '#1a1a1e'})      # gloves
    f.both('right_leg', [-0.55, 7.2, -2.55], [4.55, 12.3, 2.55], M_SHORT)
    f.both('right_leg', [4.4, 8.0, -1.6], [4.9, 10.6, 1.6], '#8a8a92')                 # cargo pockets
    if royal:
        f.both('right_arm', [3.45, 18.0, -2.45], [8.55, 18.8, 2.45], '#1a1a1e')             # black arm bands
        f.both('right_leg', [-0.5, 0, -2.5], [4.5, 5.0, 2.5], '#3a3a42', {'top': '#2a2a30'})   # tall black boots
        f.both('right_leg', [-0.6, 4.4, -2.6], [4.6, 5.2, 2.6], '#2a2a30')
        f.both('right_leg', [0.1, 0, -3.1], [3.9, 1.1, -2.5], '#3a3a42')
        f.both('right_leg', [-0.55, 0, -3.25], [4.55, 0.3, 2.55], '#222226')
        return
    f.both('right_leg', [-0.32, 1.6, -2.32], [4.32, 4.4, 2.32], '#2a2a30')             # socks
    f.both('right_leg', [-0.36, 0, -2.6], [4.36, 1.8, 2.36], '#3a3a42')
    f.both('right_leg', [0.1, 0, -3.1], [3.9, 1.1, -2.6], '#3a3a42')
    f.both('right_leg', [-0.44, 0, -3.25], [4.44, 0.3, 2.44], '#222226')

def max_royal(f):
    """Max's Royal Capital disguise: long silver hair in two low pigtails tied with pink ribbons, the star crop top, boots."""
    hair(f, MH1, MH2, back_len=21, side_len=22,
         locks=[([x, 32.3, -4.7], [x * 0.1, -1, -0.45], 3.0 if abs(x) < 2 else 4.6, 2.0) for x in (-3.2, -1.6, 0.0, 1.6, 3.2)]
         + [([s * 4.6, 30.5, z], [s * 0.25, -1, 0.05], 7.0, 1.9) for s in (1, -1) for z in (-2.4, 0.4, 3.0)]
         + [([x, 31.0, 4.7], [x * 0.06, -1, 0.15], 9.0, 2.3) for x in (-2.6, 0.0, 2.6)])
    for sx in (1, -1):
        lock(f, [sx * 0.4, 32.9, -3.6], [sx * 0.9, -0.5, -0.4], 3.6, 2.0, (MH2, MH1, MH3), thick=0.8)
        lock(f, [sx * 0.5, 31.6, -4.8], [sx * 0.05, -1, -0.2], 4.4, 1.0, (MH1, MH2, MH3), thick=0.5)
        # a low pigtail behind each ear, tied with a pink ribbon, hanging down past the shoulders
        PX, PZ = sx * 8.0, 2.0
        lock(f, [sx * 4.6, 26.4, 2.2], [sx * 1.0, -0.45, -0.1], 4.2, 2.6, (MH1, MH2, MH1), thick=2.2, taper=(1.0, 0.9))   # flaring out
        lock(f, [sx * 8.0, 24.6, 2.0], [sx * 0.12, -1, 0.0], 11.0, 2.8, (MH2, MH1, MH3), thick=2.2, taper=(0.9, 0.45))   # hanging down
        f.add('head', [PX - 1.2, 24.0, PZ - 1.2], [PX + 1.2, 25.4, PZ + 1.2], '#e05ab8')                 # ribbon knot
        for k in (-1, 1):
            f.add('head', [PX - 0.3, 24.2, PZ + k * 1.2 - 0.9], [PX + 0.3, 25.2, PZ + k * 1.2 + 0.9],
                  '#f07ad0', rot=[35 * k, 0, 0], origin=[PX, 24.7, PZ])                                   # ribbon loops
    max_clothes(f, royal=True)
    f.add('body', [-4.35, 23.0, -2.4], [4.35, 23.6, 2.4], '#1a1a1e')                                     # choker

def max_blush(px, cm, dark):
    for x in (5, 6, 25, 26): px[x, 21] = (232, 150, 150, 255)
MAX = dict(skin=M_SKIN, eyes=M_EYE, hair=[MH1, MH2], paint=max_paint,
           brow=['.........', 'kkkkkkk..'],
           eye=['mmmmmmmm.', 'kkkkkkkkk', '.wdpppdw.', '.wdpWpdw.', '..wdddw..', '..mkkkm..', '.........'],
           mouth=['..kkk.'], mouth_x=13, mouth_y=25, face_extra=[max_blush],
           wing=('falcon_small', '#c6f0e6'), fit=max_fit)

# ====================================================================== SAM
S_SKIN, S_EYE = '#f0c8a8', '#1a2238'
SH1, SH2, SH3 = '#1a6a64', '#2a8a80', '#40a89a'
S_WHT, S_GRY, S_PANT, S_PUR = '#f2f2f6', '#5a5a64', '#18181c', '#6a3ac8'

def sam_paint(part, face, x, y, W, H, outer):
    if part == 'body':
        if y >= 10: return S_PANT
        if face == 'front' and 1 <= x <= 6: return S_GRY
        return S_WHT
    if part in ('rarm', 'larm'):
        if y < 5: return S_WHT
        if part == 'rarm' and y >= 9: return '#1a1a1e'                      # glove on his right hand
        return None
    if part in ('rleg', 'lleg'):
        if y >= 11: return '#141418'
        if 9 <= y <= 10: return S_WHT if y == 9 else S_PANT                  # white cuff stripes
        return S_PANT
    return None

def sam(f):
    # messy teal-green hair
    hair(f, SH1, SH2, back_len=26, side_len=27,
         locks=fringe_locks(6, 31.8, 7.6, 4.4, 1.8, 0.45)
         + [([x, 32.0, -4.7], [x * 0.12, -1, -0.3], 3.2, 2.0) for x in (-2.8, 1.4, 3.4)]
         + [([s * 4.6, 30.5, z], [s * 0.55, -1, 0.15], 3.8, 1.8) for s in (1, -1) for z in (-2.4, 0.6, 3.2)])
    for x, z in ((-2.2, -1.8), (0.4, 0.6), (2.6, -0.6), (-1.0, 2.6), (2.0, 2.8)):
        lock(f, [x, 32.8, z], [x * 0.25, 0.8, z * 0.15 - 0.3], 2.8, 1.8, (SH2, SH2, SH3))   # spiky top
    # open white hoodie (short sleeves) over a grey tee with a white star, purple drawstrings
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.28, S_GRY)
    plate(f, 'body', STAR, 0.0, 19.6, -2.4, 0.42, S_WHT)                              # the white star
    for s in (1, -1):                                                                  # the open hoodie front panels
        x0, x1 = (1.9, 4.5) if s > 0 else (-4.5, -1.9)
        f.add('body', [x0, 11.6, -2.6], [x1, 24.4, -2.3], S_WHT,
              {'front': (lambda s_: lambda x, y: '#9a86d8' if (x < .22 if s_ > 0 else x > .78) else S_WHT)(s)})
        f.add('body', [s * 1.7 - 0.22, 19.8, -2.75], [s * 1.7 + 0.22, 23.8, -2.55], S_PUR)          # drawstrings
    shell(f, 'body', [-4, 11.8, -2], [4, 24.2, 2], 0.42, S_WHT, {'front': lambda x, y: None})
    f.add('body', [-4.2, 21.0, 2.3], [4.2, 24.8, 4.2], S_WHT, {'back': lambda x, y: '#dcdce4' if y > .7 else S_WHT})   # hood down
    f.both('right_arm', [3.5, 19.6, -2.5], [8.5, 24.5, 2.5], S_WHT)
    f.add('right_arm', [3.5, 12.0, -2.5], [8.5, 15.0, 2.5], '#1a1a1e', {'bottom': '#1a1a1e'})   # glove
    f.both('right_leg', [-0.5, 1.6, -2.5], [4.5, 12.3, 2.5], S_PANT,
           {'front': lambda x, y: S_WHT if .78 < y < .84 or .9 < y < .95 else S_PANT, 'right': lambda x, y: S_WHT if .78 < y < .84 or .9 < y < .95 else S_PANT,
            'left': lambda x, y: S_WHT if .78 < y < .84 or .9 < y < .95 else S_PANT, 'back': lambda x, y: S_WHT if .78 < y < .84 or .9 < y < .95 else S_PANT})
    f.both('right_leg', [-0.36, 0, -2.6], [4.36, 1.8, 2.36], '#141418', {'front': lambda x, y: S_WHT if y > .7 else '#141418'})
    f.both('right_leg', [0.1, 0, -3.15], [3.9, 1.1, -2.6], '#141418')
    f.both('right_leg', [-0.44, 0, -3.25], [4.44, 0.4, 2.44], S_WHT)

def sam_marks(px, cm, dark):
    for y in (20, 22):
        for x in range(3, 8): px[x, y] = (110, 60, 200, 255)
        for x in range(24, 29): px[x, y] = (110, 60, 200, 255)
SAM = dict(skin=S_SKIN, eyes=S_EYE, hair=[SH1, SH2], paint=sam_paint,
           brow=['..kkkkk..', 'kk.....k.'],
           eye=['.........', '.........', '..kkkkk..', '.k.....k.', 'k.......k', '.........', '.........'],
           mouth=['kkkkkkkk', 'kwwwwwwk', '.krrrrk.', '..kkkk..'], mouth_x=12, mouth_y=24, face_extra=[sam_marks],
           wing=('hawk_small', '#3a6a4a'), fit=sam)

MAX_ROYAL = dict(MAX, fit=lambda f: max_fit(f, royal=True))

def sam_royal(f):
    """Sam's Royal Capital disguise: long teal hair in two drill curls with a green star bow, a zipped white hoodie
    with a lavender hood, fingerless gloves, black joggers with white bands, white shoes."""
    hair(f, SH1, SH2, back_len=20, side_len=22,
         locks=fringe_locks(6, 31.8, 7.6, 4.4, 1.9, 0.45)
         + [([x, 32.0, -4.7], [x * 0.12, -1, -0.3], 4.0, 2.0) for x in (-2.8, 1.4, 3.4)]
         + [([s * 4.6, 30.5, z], [s * 0.3, -1, 0.1], 7.5, 1.9) for s in (1, -1) for z in (-2.4, 0.6, 3.2)]
         + [([x, 31.0, 4.7], [x * 0.08, -1, 0.2], 10.0, 2.4) for x in (-2.6, 0.0, 2.6)])
    for x, z in ((-2.2, -1.8), (0.4, 0.6), (2.6, -0.6)):
        lock(f, [x, 32.8, z], [x * 0.25, 0.6, z * 0.15 - 0.3], 2.4, 1.8, (SH2, SH2, SH3))
    # the drill curls: a spiral of round sections down each side
    for sx in (1, -1):
        for i in range(10):
            a = i * 1.15
            cx, cy, cz = sx * (8.6 + 0.6 * math.sin(a)), 25.5 - i * 1.45, 1.0 + 0.6 * math.cos(a)
            w = 2.4 - i * 0.08
            f.add('head', [cx - w / 2, cy - 0.9, cz - w / 2], [cx + w / 2, cy + 0.9, cz + w / 2], (SH2 if i % 2 else SH1))
        lock(f, [sx * 4.6, 27.6, 1.2], [sx * 1.0, -0.35, 0.0], 4.6, 2.6, (SH1, SH2, SH1), thick=2.2, taper=(1.0, 0.9))   # out to the curls
    # green bow with a star (her right, on top)
    f.add('head', [1.6, 32.4, -0.6], [3.4, 34.0, 1.0], '#3ad85a')
    for k in (-1, 1):
        f.add('head', [2.5 + k * 1.5 - 0.9, 32.0, -0.4], [2.5 + k * 1.5 + 0.9, 34.4, 0.8], '#2ab84a', rot=[0, 0, 25 * k], origin=[2.5, 33.2, 0.2])
    f.add('head', [2.2, 32.9, -0.75], [2.8, 33.5, -0.6], '#c8ffc8', shade=False)                          # the star
    # zipped white hoodie with a lavender hood down, purple drawstrings
    shell(f, 'body', [-4, 11.8, -2], [4, 24.2, 2], 0.42, S_WHT, {'front': lambda x, y: '#c8c8d2' if abs(x - .5) < .03 else S_WHT})
    f.add('body', [-4.2, 21.0, 2.3], [4.2, 24.8, 4.2], '#b8a0e8', {'back': lambda x, y: '#9a86d8' if y > .7 else '#b8a0e8'})
    f.add('body', [-3.4, 23.6, -2.7], [3.4, 24.8, 2.6], '#b8a0e8')                                       # hood lining at the collar
    for sx in (1, -1): f.add('body', [sx * 1.5 - 0.22, 19.6, -2.85], [sx * 1.5 + 0.22, 23.8, -2.65], S_PUR)
    f.both('right_arm', [3.5, 19.6, -2.5], [8.5, 24.5, 2.5], S_WHT)
    f.both('right_arm', [3.4, 19.2, -2.6], [8.6, 19.8, 2.6], '#1a1a1e')                                   # black sleeve trim
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 15.0, 2.5], '#2a2a30', {'bottom': S_SKIN})               # fingerless gloves
    f.both('right_leg', [-0.5, 1.6, -2.5], [4.5, 12.3, 2.5], S_PANT,
           {k: (lambda x, y: S_WHT if .72 < y < .79 or .85 < y < .92 else S_PANT) for k in ('front', 'back', 'right', 'left')})
    f.both('right_leg', [-0.36, 0, -2.6], [4.36, 1.8, 2.36], S_WHT, {'front': lambda x, y: '#141418' if y < .35 else S_WHT})
    f.both('right_leg', [0.1, 0, -3.15], [3.9, 1.1, -2.6], S_WHT)
    f.both('right_leg', [-0.44, 0, -3.25], [4.44, 0.4, 2.44], '#e8e8ee')

def sam_royal_paint(part, face, x, y, W, H, outer):
    if part == 'body': return S_WHT if y < 10 else S_PANT
    if part in ('rarm', 'larm'): return S_WHT if y < 5 else ('#2a2a30' if y >= 9 else None)
    return sam_paint(part, face, x, y, W, H, outer)

SAM_ROYAL = dict(SAM, paint=sam_royal_paint, fit=sam_royal,
                 mouth=['k.kk.k', '.k..k.'], mouth_x=13, mouth_y=25)

def max_royal_paint(part, face, x, y, W, H, outer):
    if part in ('rleg', 'lleg') and y >= 7: return '#3a3a42'
    return max_paint(part, face, x, y, W, H, outer)
MAX_ROYAL['paint'] = max_royal_paint

# ====================================================================== AI-ONI (demon)
A_SKIN, A_EYE = '#f2d6c2', '#d0182a'
AH1, AH2, A_RED = '#121014', '#1e1a22', '#c41e30'
A_GREY, A_GREYD, A_BLK = '#8a8a90', '#6e6e74', '#1a181c'

def aioni_paint(part, face, x, y, W, H, outer):
    if part == 'body':
        if y >= 10: return A_GREY                                            # her long grey top
        return A_GREY
    if part in ('rarm', 'larm'):
        if face == 'bottom': return A_GREYD
        return A_GREY if y < 10 else (A_GREYD if y == 10 else None)          # long sleeves to the wrist
    if part in ('rleg', 'lleg'):
        if y < 2: return A_BLK                                               # black shorts
        if y < 4: return None                                                # bare thigh
        if y == 4: return A_GREY                                             # grey band on the thigh-highs
        if y >= 8:
            return A_BLK
        return A_BLK
    return None

def aioni(f):
    # black bob with red streaks, a little side bun with a red ribbon, cream horns, a gold star clip
    hair(f, AH1, AH2, back_len=25.5, side_len=26,
         locks=fringe_locks(6, 31.8, 7.6, 4.6, 1.8, 0.3) + [([s * 3.9, 31.4, -4.5], [s * 0.12, -1, -0.05], 6.4, 2.2) for s in (1, -1)]
         + [([s * 4.6, 30, z], [s * 0.2, -1, 0.15], 5.2, 1.9) for s in (1, -1) for z in (-1.2, 1.6, 3.8)])
    for x in (-3.9, 3.4):
        f.add('head', [x, 28.6, -4.95], [x + 0.5, 31.8, -4.7], A_RED)                         # red streaks in the side locks
    f.add('head', [4.4, 27.0, 1.0], [4.75, 31.5, 2.2], A_RED)
    f.add('head', [-6.0, 30.0, 1.2], [-3.8, 32.6, 3.6], AH2)                                  # side bun (her left)
    f.add('head', [-6.6, 30.6, 1.6], [-5.6, 32.2, 3.2], AH1)
    f.add('head', [-5.0, 29.4, 1.0], [-4.4, 30.4, 3.8], A_RED)                                # red ribbon
    lock(f, [-5.2, 29.6, 3.6], [-0.2, -1, 0.4], 3.0, 0.9, (A_RED, A_RED, '#e04050'), thick=0.3)
    for sx in (1, -1):                                                                     # cream horns curving back
        core.lock(Adapter(f), 'Head', [sx * 2.4, 32.6, -1.6], [sx * 0.3, 1, 0.35], 3.6, 1.4, 1.4, ('#efe6cc', '#e2d6b2', '#fff6e2'),
                  wide='x', taper=(0.7, 0.35), tip_len=(0.4, 0.35))
    for (dx, dy) in ((0, 0.5), (-0.5, 0), (0.5, 0), (-0.3, -0.5), (0.3, -0.5), (0, 0)):
        f.add('head', [3.3 + dx - 0.25, 30.6 + dy - 0.25, -4.95], [3.3 + dx + 0.25, 30.6 + dy + 0.25, -4.75], '#e8c030')   # star clip
    # long grey top, black open hoodie vest with red trim and a grey hood down
    shell(f, 'body', [-4, 9.4, -2], [4, 24, 2], 0.28, A_GREY)
    for sx in (1, -1):
        x0, x1 = (2.3, 4.55) if sx > 0 else (-4.55, -2.3)
        f.add('body', [x0, 11.0, -2.6], [x1, 24.4, -2.35], A_BLK)
        t0, t1 = (2.3, 2.75) if sx > 0 else (-2.75, -2.3)
        f.add('body', [t0, 11.0, -2.7], [t1, 24.4, -2.55], A_RED, shade=False)                 # red trim
    shell(f, 'body', [-4, 11.0, -2], [4, 24.2, 2], 0.45, A_BLK, {'front': lambda x, y: None})
    f.add('body', [-3.9, 20.8, 2.3], [3.9, 24.8, 4.2], A_GREY, {'back': lambda x, y: A_GREYD if y > .7 else A_GREY})       # hood
    f.both('right_arm', [3.45, 12.0, -2.55], [8.55, 24.4, 2.55], A_GREY, {'bottom': A_GREYD})                               # baggy sleeves
    f.both('right_arm', [3.4, 18.6, -2.6], [8.6, 19.0, 2.6], A_GREYD)
    # black shorts, thigh-highs with a grey band, laced boots with red laces and chunky soles
    f.both('right_leg', [-0.4, 10.0, -2.4], [4.4, 12.3, 2.4], A_BLK)
    f.both('right_leg', [-0.32, 3.4, -2.32], [4.32, 8.0, 2.32], A_BLK)
    f.both('right_leg', [-0.36, 7.4, -2.36], [4.36, 8.2, 2.36], A_GREY)
    f.both('right_leg', [-0.42, 0.0, -2.62], [4.42, 4.0, 2.42], '#121014')
    for yy in (1.0, 1.7, 2.4, 3.1):
        f.both('right_leg', [1.1, yy, -2.74], [2.9, yy + 0.3, -2.6], A_RED)                # red laces, criss-crossed
    f.both('right_leg', [1.85, 0.8, -2.72], [2.15, 3.6, -2.6], '#e04050')
    f.both('right_leg', [0.1, 0.0, -3.2], [3.9, 1.6, -2.6], '#121014')
    f.both('right_leg', [-0.5, 0.0, -3.35], [4.5, 0.6, 2.5], '#2a2a2e')                    # chunky soles

def aioni_marks(px, cm, dark):
    for y in range(21, 25): px[6, y] = (200, 20, 36, 255); px[25, y] = (200, 20, 36, 255)   # red tear streaks
AIONI = dict(skin=A_SKIN, eyes=A_EYE, hair=[AH1, AH2], paint=aioni_paint,
             brow=['.........', '..kkkkkk.', 'kk.......'],
             eye=['..kkkkkk.', 'kkkkkkkkk', '.wOOooOw.', '.wWOpoOw.', '.wOoopOw.', '..wOOOw..', '..kkkkk..'],
             mouth=['kkkkkkkk', 'kWrrrrWk', '.krrrrk.', '..kkkk..'], mouth_x=12, mouth_y=24, face_extra=[aioni_marks],
             wing=('demon', '#c42a38'), fit=aioni)

# ====================================================================== TECHNICA ("Tech")
T_SKIN, T_EYE = '#f4dcd0', '#e0408a'
TH1, TH2, TH3 = '#8a1a5a', '#c42a7e', '#e858a4'
T_COAT, T_COATD, T_PINK, T_BLK = '#f2f0f4', '#d6d2dc', '#ec5aa0', '#1a181e'

def tech_paint(part, face, x, y, W, H, outer):
    if part == 'body':
        if y >= 10: return T_BLK
        return T_BLK
    if part in ('rarm', 'larm'):
        if y >= 10: return '#f4f4f6'                                         # white gloves
        return T_COAT
    if part in ('rleg', 'lleg'):
        if y >= 8: return '#9a9aa2' if y != 8 else '#f2a8cc'                 # grey boots, pink band
        return T_BLK
    return None

def technica(f):
    # magenta hair fading darker at the ends, a messy bun with a flower crown, a long lock on one side, a headphone
    hair(f, TH2, TH1, back_len=25, side_len=25.5,
         locks=fringe_locks(6, 31.8, 7.6, 4.4, 1.8, 0.35) + [([3.9, 31.2, -4.4], [0.15, -1, -0.1], 6.0, 2.2)]
         + [([-4.2, 30.8, -3.4], [-0.2, -1, -0.15], 11.0, 2.4)]
         + [([s * 4.6, 30, z], [s * 0.3, -1, 0.15], 5.0, 1.9) for s in (1, -1) for z in (0.0, 2.8)])
    f.add('head', [2.2, 30.6, 0.4], [6.0, 34.6, 4.4], TH2, {'top': TH3, 'front': lambda x, y: TH3 if int(x * 6 + y * 4) % 3 == 0 else TH2})   # messy bun
    f.add('head', [2.8, 34.0, 1.0], [5.4, 35.4, 3.8], TH3)
    for (x, y, z) in ((2.2, 34.2, 0.2), (3.6, 35.0, 0.2), (5.0, 34.6, 0.2), (6.1, 33.4, 1.2), (6.1, 31.8, 2.6)):   # flower crown
        f.add('head', [x - 0.5, y - 0.5, z - 0.4], [x + 0.5, y + 0.5, z + 0.4], '#d86ad8')
        f.add('head', [x - 0.2, y - 0.2, z - 0.5], [x + 0.2, y + 0.2, z - 0.35], '#f6c8f0')
    f.add('head', [4.2, 26.4, -1.6], [5.4, 29.6, 1.6], '#5a1238', {'right': lambda x, y: '#c42a7e' if (x - .5) ** 2 + (y - .5) ** 2 < .06 else '#5a1238'})   # headphone
    f.add('head', [3.6, 29.4, -0.6], [4.6, 33.0, 0.6], '#3a0c26')
    # inventor's goggles pushed up on her forehead: two round pink-tinted lenses in dark frames, strap round her head
    GF, GL, GL2, GS = '#2a2430', '#f07ab8', '#ffc2e2', '#3a3440'
    for sx in (1, -1):
        cx = sx * 2.0
        f.add('head', [cx - 1.75, 29.6, -5.35], [cx + 1.75, 32.6, -4.6], GF)                      # frame
        f.add('head', [cx - 1.35, 29.95, -5.5], [cx + 1.35, 32.25, -5.3], GL, shade=False)          # lens
        f.add('head', [cx - 0.95, 31.4, -5.56], [cx - 0.35, 32.0, -5.48], GL2, shade=False)         # glint
    f.add('head', [-0.35, 30.6, -5.2], [0.35, 31.5, -4.7], GF)                                   # bridge
    f.add('head', [-4.85, 30.5, -4.85], [4.85, 31.6, 4.85], GS, {'top': lambda x, y: None, 'bottom': lambda x, y: None,
                                                               'front': lambda x, y: None})        # strap round her head
    # black top with a pink collar and the C3 logo, open white lab coat with pink bands
    shell(f, 'body', [-4, 11.6, -2], [4, 24, 2], 0.26, T_BLK)
    f.add('body', [-1.4, 22.6, -2.42], [1.4, 24.4, -2.25], T_PINK)                          # pink collar
    f.add('body', [-0.25, 20.0, -2.44], [0.25, 23.0, -2.28], '#8a8a92')                     # zip
    C3 = [r[::-1] for r in ['.kkkkk.', 'k.....k', 'k.kkk..', 'k...k..', 'k.kkk..', 'k...k.k', 'k.kkk.k', '.kkkkk.']]   # mirrored: +x is her right
    plate(f, 'body', C3, 0.0, 19.8, -2.42, 0.36, T_PINK)
    for sx in (1, -1):
        x0, x1 = (2.0, 4.55) if sx > 0 else (-4.55, -2.0)
        f.add('body', [x0, 9.0, -2.6], [x1, 24.4, -2.35], T_COAT)
    shell(f, 'body', [-4, 9.0, -2], [4, 24.2, 2], 0.45, T_COAT, {'front': lambda x, y: None})
    f.add('body', [-3.6, 23.4, 1.9], [3.6, 25.2, 2.9], T_COATD)                             # collar
    f.both('right_arm', [3.45, 13.0, -2.55], [8.55, 24.4, 2.55], T_COAT, {'bottom': T_COATD})
    f.both('right_arm', [3.4, 19.4, -2.6], [8.6, 20.8, 2.6], T_PINK)                        # pink sleeve bands
    f.both('right_arm', [3.4, 13.0, -2.6], [8.6, 14.0, 2.6], T_PINK)                        # pink cuffs
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 13.2, 2.5], '#f6f6f8', {'bottom': '#e8e8ec'})   # white gloves
    # black pants, chunky grey boots with a pink top
    f.both('right_leg', [-0.35, 3.6, -2.35], [4.35, 12.3, 2.35], T_BLK)
    f.both('right_leg', [-0.55, 0.0, -2.75], [4.55, 4.4, 2.55], '#9a9aa2', {'top': '#f2a8cc'})
    f.both('right_leg', [-0.6, 3.6, -2.8], [4.6, 4.6, 2.6], '#f2a8cc')
    f.both('right_leg', [0.0, 0.0, -3.3], [4.0, 1.6, -2.7], '#8a8a92')
    f.both('right_leg', [-0.6, 0.0, -3.4], [4.6, 0.5, 2.6], '#6a6a72')

TECHNICA = dict(skin=T_SKIN, eyes=T_EYE, hair=[TH1, TH2], paint=tech_paint,
                brow=['.........', '..kkkkk..', 'kk.......'],
                eye=['..kkkkkk.', 'kkkkkkkkk', '.wOOooOw.', '.wWOpoOw.', '.wOoopOw.', '..wOOOw..', '..kkkkk..'],
                mouth=['..kkkk..'], mouth_x=12, mouth_y=25, wing=None, fit=technica)   # (her artificial wings come later in the show)

# ====================================================================== STEVIE and GARRY (Disco Dojo brothers)
D_SKIN = '#f0caa8'
SV1, SV2, SV3 = '#141428', '#222044', '#34306a'
SV_SHIRT, SV_SCARF, D_GREY, D_GREYD = '#2a1e5a', '#4a2a9a', '#9a9aa2', '#7e7e86'

def stevie_paint(part, face, x, y, W, H, outer):
    if part == 'body':
        if y >= 10: return D_GREY
        if face == 'front' and 2 <= x <= 5: return SV_SHIRT
        return '#1c1838'
    if part in ('rarm', 'larm'):
        if y < 4: return SV_SHIRT
        if y >= 10: return '#141418'                                         # fingerless gloves
        return None
    if part in ('rleg', 'lleg'):
        if y >= 7: return '#2a2060' if y not in (8, 10) else D_GREYD         # purple boots with grey straps
        return D_GREY
    return None

def stevie(f):
    # wild spiky dark hair, spikes up and back
    hair(f, SV1, SV2, back_len=24, side_len=25.5,
         spikes=[([x, 32.4, z], [x * 0.25, 1.0, 0.5 + z * 0.1], ln, 2.0) for (x, z, ln) in
                 ((-2.4, -2.0, 4.2), (0.0, -2.6, 5.0), (2.4, -2.0, 4.4), (-3.2, 1.0, 4.6), (0.0, 0.6, 5.6), (3.2, 1.0, 4.6), (-1.6, 3.2, 4.4), (1.6, 3.2, 4.4))],
         locks=fringe_locks(5, 31.8, 7.0, 4.6, 1.8, 0.5) + [([s * 4.5, 30.5, z], [s * 0.5, -1, 0.3], 4.6, 1.8) for s in (1, -1) for z in (-1.0, 2.0)]
         + [([x, 30.5, 4.7], [x * 0.15, -1, 0.5], 6.0, 2.0) for x in (-2.4, 0.0, 2.4)])
    for (x, y) in ((-1.0, 33.4), (1.4, 33.0)):
        lock(f, [x, 32.6, -3.0], [x * 0.2, 1, -0.5], 3.0, 1.6, (SV2, SV3, SV1), thick=1.4)
    f.add('head', [-3.4, 26.0, -4.65], [-1.6, 26.8, -4.5], '#f0c890')                        # bandage on his cheek
    f.add('head', [-2.9, 25.6, -4.66], [-2.1, 27.2, -4.52], '#e8b878')
    # purple scarf, dark shirt with a purple front, gloves, grey baggy pants, purple strapped boots
    f.add('body', [-4.5, 22.4, -2.8], [4.5, 24.6, 2.8], SV_SCARF, {'top': SV_SCARF})
    lock(f, [-2.6, 22.6, -2.9], [-0.3, -1, -0.2], 3.2, 2.0, (SV_SCARF, '#3a1e7a', SV_SCARF), thick=0.5, bone='Body')
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.3, '#1c1838', {'front': lambda x, y: SV_SHIRT if .25 < x < .75 else '#1c1838'})
    f.both('right_arm', [3.62, 20.0, -2.38], [8.38, 24.38, 2.38], '#1c1838')
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 14.6, 2.5], '#141418', {'bottom': D_SKIN})
    f.both('right_leg', [-0.5, 5.0, -2.5], [4.5, 12.3, 2.5], D_GREY)
    f.both('right_leg', [-0.4, 0.0, -2.7], [4.4, 5.6, 2.45], '#2a2060')
    for y in (1.6, 3.4): f.both('right_leg', [-0.5, y, -2.8], [4.5, y + 0.8, 2.55], D_GREYD)
    f.both('right_leg', [0.1, 0.0, -3.2], [3.9, 1.4, -2.7], '#2a2060')
    f.both('right_leg', [-0.5, 0.0, -3.3], [4.5, 0.4, 2.55], '#141418')

def stevie_grin(px, cm, dark): pass
STEVIE = dict(skin=D_SKIN, eyes='#2a2240', hair=[SV1, SV2], paint=stevie_paint,
              brow=['kkkkkkk..', '.......kk'],
              eye=['.........', 'kkkkkkkkk', '.wddpddw.', '.wdpppdw.', '..kkkkk..', '.........', '.........'],
              mouth=['kkkkkkkk', 'kWWWWWWk', '.kkkkkk.'], mouth_x=12, mouth_y=24, wing=None, fit=stevie)

G1, G2, G3 = '#1a6a1a', '#2aa82a', '#5ad84a'
def garry_paint(part, face, x, y, W, H, outer):
    if part == 'body':
        if y >= 10: return D_GREY
        if face == 'front' and 1 <= x <= 6 and y >= 2: return '#1e3a1e'
        return '#161816'
    if part in ('rarm', 'larm'):
        if y < 4: return '#161816'
        if y >= 10: return '#141418'
        return None
    if part in ('rleg', 'lleg'):
        if y >= 9: return '#5a5a62'                                          # grey boots
        if y >= 6: return None                                               # bare shins
        return D_GREY
    return None

def garry(f):
    # messy bright green hair under a backwards black cap
    hair(f, G1, G2, back_len=25, side_len=25.5,
         locks=fringe_locks(6, 31.4, 7.6, 4.6, 1.9, 0.4) + [([s * 4.5, 30, z], [s * 0.4, -1, 0.2], 5.4, 1.9) for s in (1, -1) for z in (-1.4, 1.4, 3.6)]
         + [([x, 30.0, 4.7], [x * 0.12, -1, 0.4], 5.4, 2.0) for x in (-2.6, 0.0, 2.6)])
    for s_ in (1, -1):
        lock(f, [s_ * 3.4, 31.8, -4.4], [s_ * 0.5, -0.8, -0.3], 3.6, 1.6, (G2, G3, G1), thick=0.8)                  # tufts poking out the sides
    f.add('head', [-4.7, 31.0, -4.7], [4.7, 34.0, 4.7], '#141416', {'top': '#1a1a1e'})                            # cap
    f.add('head', [-3.0, 30.8, 4.7], [3.0, 32.0, 7.6], '#141416')                                                # brim, turned to the back
    f.add('head', [-1.0, 31.2, -4.85], [1.0, 32.6, -4.7], '#2aa82a')                                             # strap gap showing green
    # stubble along the jaw (on the face), green bandana round his neck
    f.add('body', [-4.5, 22.0, -2.8], [4.5, 24.6, 2.8], G2)
    lock(f, [0.0, 22.2, -2.9], [0, -1, -0.15], 3.0, 3.0, (G2, G1, G2), thick=0.4, bone='Body')
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.3, '#161816', {'front': lambda x, y: '#1e3a1e' if .15 < x < .85 and y > .2 else '#161816'})
    f.both('right_arm', [3.62, 20.0, -2.38], [8.38, 24.38, 2.38], '#161816')
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 14.6, 2.5], '#141418', {'bottom': D_SKIN})
    f.both('right_leg', [-0.5, 6.4, -2.5], [4.5, 12.3, 2.5], D_GREY)
    f.both('right_leg', [-0.4, 0.0, -2.7], [4.4, 3.4, 2.45], '#5a5a62')
    f.both('right_leg', [0.1, 0.0, -3.2], [3.9, 1.2, -2.7], '#5a5a62')
    f.both('right_leg', [-0.5, 0.0, -3.3], [4.5, 0.4, 2.55], '#2a2a2e')

def stubble(px, cm, dark):
    for x in range(9, 23):
        for y in (27, 28):
            if (x + y) % 2 == 0: px[x, y] = (150, 110, 80, 255)
GARRY = dict(skin=D_SKIN, eyes='#2a9a2a', hair=[G1, G2], paint=garry_paint,
             brow=['.........', 'kkkkkkk..', '.......kk'],
             eye=['.........', 'kkkkkkkkk', '.wOOooOw.', '.wWOpoOw.', '..wOOOw..', '..kkkkk..', '.........'],
             mouth=['.kkkk.', 'k.rr.k', '.kkkk.'], mouth_x=13, mouth_y=24, face_extra=[stubble], wing=None, fit=garry)

# ====================================================================== YURI (Tenjo)
Y_SKIN, Y_EYE = '#f0c8b2', '#3ac83a'
YH1, YH2, YH3 = '#0e100e', '#181c18', '#263026'
Y_COAT, Y_COATD, Y_GRN, Y_GRN2, Y_BLK = '#eeeef0', '#d0d0d6', '#3ad04a', '#1e8a2a', '#141614'

def yuri_hair(f):
    # black bob with blunt bangs, a little side ponytail tied with a red ribbon
    hair(f, YH1, YH2, back_len=25.0, side_len=25.0,
         locks=[([x, 31.9, -4.75], [0, -1, -0.12], 3.0, 1.9) for x in (-3.4, -1.7, 0.0, 1.7, 3.4)]
         + [([s * 4.55, 31.0, z], [s * 0.05, -1, 0.05], 6.4, 2.0) for s in (1, -1) for z in (-3.4, -1.2, 1.2, 3.4)]
         + [([x, 31.0, 4.65], [0, -1, 0.08], 6.4, 2.2) for x in (-2.8, 0.0, 2.8)])
    f.add('head', [3.9, 29.6, 0.4], [5.6, 31.6, 2.6], YH2)                                    # side ponytail (her right)
    lock(f, [5.4, 30.4, 1.5], [0.7, -0.6, 0.3], 3.6, 1.8, (YH2, YH1, YH3), thick=1.6)
    f.add('head', [4.4, 30.0, 0.2], [5.0, 32.4, 2.8], '#d42a2a')                              # red ribbon
    lock(f, [4.8, 32.2, 1.4], [0.3, 1, -0.2], 2.2, 0.8, ('#d42a2a', '#e84040', '#d42a2a'), thick=0.25)
    # her glasses: only out for her laptop idle (the game shows the 'glasses' part then)
    G = ('glasses', [0, 28, -4.7])
    for sx in (1, -1):
        x0, x1 = (0.4, 3.6) if sx > 0 else (-3.6, -0.4)
        for lo, hi in (([x0, 28.6], [x1, 28.95]), ([x0, 26.9], [x1, 27.25]), ([x0, 26.9], [x0 + 0.32, 28.95]), ([x1 - 0.32, 26.9], [x1, 28.95])):
            f.add('head', [lo[0], lo[1], -4.85], [hi[0], hi[1], -4.65], Y_GRN, shade=False, group=G)
    f.add('head', [-0.4, 28.2, -4.85], [0.4, 28.55, -4.65], Y_GRN, shade=False, group=G)
    for sx in (1, -1):
        x0, x1 = (3.6, 4.0) if sx > 0 else (-4.0, -3.6)
        f.add('head', [x0, 28.3, -4.75], [x1, 28.65, -1.0], Y_GRN2, shade=False, group=G)

C1 = [r[::-1] for r in ['.kkkkk.', 'k.....k', 'k..k...', 'k.kk...', 'k..k...', 'k..k..k', 'k.kkk.k', '.kkkkk.']]   # mirrored: +x is her right

def yuri_paint(part, face, x, y, W, H, outer):
    if part == 'body': return Y_BLK if y < 10 else Y_BLK
    if part in ('rarm', 'larm'): return Y_COAT if y < 10 else ('#141418' if y >= 10 else None)
    if part in ('rleg', 'lleg'):
        if y >= 9: return '#8a8a92'
        if 6 <= y <= 8: return Y_GRN2
        return Y_BLK
    return None

def yuri(f):
    yuri_hair(f)
    # black top with green lines in a V down to the C1, a green gem brooch at the collar
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.26, Y_BLK)
    for sx in (1, -1):
        for k in range(6):
            t = k / 5
            x, y = sx * (1.5 - 1.2 * t), 23.6 - 3.2 * t
            f.add('body', [x - 0.16, y - 0.36, -2.36], [x + 0.16, y + 0.36, -2.24], Y_GRN, shade=False)
    plate(f, 'body', C1, 0.0, 19.6, -2.36, 0.32, Y_GRN)
    f.add('body', [-0.8, 23.4, -2.6], [0.8, 24.6, -2.3], '#5ae86a', shade=False)                # gem brooch
    f.add('body', [-1.4, 23.8, -2.45], [1.4, 24.2, -2.3], '#c8c8cc')
    # white lab coat, long, with green piping, shoulder panels and green gem buttons
    for sx in (1, -1):
        x0, x1 = (1.8, 4.55) if sx > 0 else (-4.55, -1.8)
        f.add('body', [x0, 6.0, -2.6], [x1, 24.4, -2.35], Y_COAT)
        xi = 1.8 if sx > 0 else -2.15                                                       # green piping down the lapel edge
        f.add('body', [xi, 15.0, -2.72], [xi + 0.35, 24.4, -2.58], Y_GRN, shade=False)
        f.add('body', [sx * 3.0 - 0.45, 21.4, -2.72], [sx * 3.0 + 0.45, 22.3, -2.58], '#5ae86a', shade=False)   # green gem buttons
        f.add('body', [sx * 3.0 - 0.45, 18.6, -2.72], [sx * 3.0 + 0.45, 19.5, -2.58], '#5ae86a', shade=False)
    shell(f, 'body', [-4, 6.0, -2], [4, 24.2, 2], 0.45, Y_COAT, {'front': lambda x, y: None})
    f.add('body', [-4.5, 6.0, 2.3], [4.5, 12.0, 2.6], Y_COAT, {'back': lambda x, y: Y_GRN if y > .88 else Y_COAT})   # coat tail, green hem
    f.add('body', [-3.4, 23.4, 1.9], [3.4, 25.2, 2.9], Y_COATD)                                 # collar
    for sx in (1, -1):
        f.both('right_arm', [3.4, 22.6, -2.65], [8.6, 24.7, 2.65], Y_COAT, {'top': Y_COAT, 'front': lambda x, y: Y_GRN if y > .7 else Y_COAT}) if sx > 0 else None
    f.both('right_arm', [6.0, 23.4, -0.9], [7.6, 25.0, 0.9], '#5ae86a', shade=False)              # shoulder gems
    f.both('right_arm', [3.45, 12.4, -2.55], [8.55, 24.4, 2.55], Y_COAT, {'bottom': Y_COATD})    # long sleeves
    f.both('right_arm', [3.4, 12.0, -2.6], [8.6, 12.8, 2.6], Y_COATD)
    f.both('right_arm', [3.5, 11.6, -2.5], [8.5, 12.4, 2.5], '#141418')                         # fingerless gloves peeking out
    # black pants, big green rolled cuffs, grey boots with green soles
    f.both('right_leg', [-0.35, 5.0, -2.35], [4.35, 12.3, 2.35], Y_BLK)
    f.both('right_leg', [-0.65, 4.0, -2.65], [4.65, 6.8, 2.65], Y_GRN2, {'top': Y_GRN})
    f.both('right_leg', [-0.4, 0.0, -2.7], [4.4, 4.2, 2.45], '#8a8a92')
    f.both('right_leg', [0.1, 0.0, -3.2], [3.9, 1.6, -2.7], '#8a8a92')
    f.both('right_leg', [-0.5, 0.0, -3.3], [4.5, 0.5, 2.55], Y_GRN2)

def yuri_mark(px, cm, dark):
    G = (58, 200, 74, 255)
    for (x, y) in ((23, 22), (24, 22), (25, 22), (22, 23), (26, 23), (22, 24), (26, 24), (23, 25), (24, 25), (25, 25), (24, 21), (24, 23)):
        px[x, y] = G                                                                        # the green power mark under her eye
YURI = dict(skin=Y_SKIN, eyes=Y_EYE, hair=[YH1, YH2], paint=yuri_paint,
            brow=['.........', '.........'],
            eye=['..kkkkkk.', 'kkkkkkkkk', '.wOOooOw.', '.wWOpoOw.', '.wOoopOw.', '..wOOOw..', '..kkkkk..'],
            mouth=['..kk..'], mouth_x=13, mouth_y=25, face_extra=[yuri_mark], wing=None, fit=yuri)

# C1 PJs: an oversized bright green sweater-dress with white sunburst stripes at the cuffs, black hems and the C1 badge
PJ, PJ2 = '#5ae80a', '#46c008'
def pjs_paint(part, face, x, y, W, H, outer):
    if part == 'body': return PJ
    if part in ('rarm', 'larm'): return PJ
    if part in ('rleg', 'lleg'): return None                                               # bare legs
    return None

def yuri_pjs(f):
    yuri_hair(f)
    shell(f, 'body', [-4, 6.4, -2], [4, 24, 2], 0.5, PJ, {'front': lambda x, y: PJ2 if y > .92 else PJ})
    f.add('body', [-4.55, 6.0, -2.55], [4.55, 7.2, 2.55], '#141414')                            # black hem
    f.add('body', [-1.8, 15.6, -2.62], [1.8, 19.2, -2.5], '#f4f4f4', shade=False)                 # the C1 badge
    plate(f, 'body', C1, 0.0, 18.9, -2.66, 0.38, '#141414')
    sun = lambda x, y: '#f4f4f4' if int((x * 3 + y * 5) * 2) % 3 == 0 else PJ
    f.both('right_arm', [3.4, 10.4, -2.6], [8.6, 24.5, 2.6], PJ, {k: (lambda x, y: (sun(x, y) if y > .7 else PJ)) for k in ('front', 'back', 'right', 'left')})
    f.both('right_arm', [3.3, 10.0, -2.7], [8.7, 11.0, 2.7], '#141414')                          # long sleeves over her hands

YURI_PJS = dict(YURI, paint=pjs_paint, fit=yuri_pjs)

# ====================================================================== ZANE (the Magical Mage)
Z_SKIN, Z_EYE = '#d89a82', '#6a4ab8'
ZH1, ZH2, ZP1, ZP2 = '#14102a', '#1e1838', '#8a5ae6', '#a87cf2'
Z_SHIRT, Z_SHIRT2, Z_HAMSA, Z_BLK = '#b04ac4', '#9a3cae', '#b8a4f2', '#141418'
HAMSA = ['..k.k.k..', '..k.k.k..', '.kk.k.k.k', 'kkkkkkkkk', 'kkk...kkk', 'kk.kkk.kk', 'kkk...kkk', '.kkkkkkk.', '..kkkkk..', '...kkk...']

def zane_paint(part, face, x, y, W, H, outer):
    if part == 'body':
        if y >= 10: return Z_BLK
        return Z_SHIRT
    if part in ('rarm', 'larm'):
        if y < 7: return Z_BLK                                                # black sleeves down past the elbow
        return None
    if part in ('rleg', 'lleg'):
        if y >= 11: return Z_BLK if not (face in ('front',) and y == 11) else '#e8eef0'
        if y >= 6: return None                                                # bare shins
        if y == 5: return '#e8eef0'                                           # white hem stripe
        return Z_BLK
    return None

def zane(f):
    # messy navy-black hair, spiky on top, with purple streaks on both sides of the front
    hair(f, ZH1, ZH2, back_len=25.5, side_len=26.0,
         locks=[([x, 31.9, -4.75], [x * 0.12, -1, -0.3], 2.8, 1.9) for x in (-3.3, -1.5, 0.4, 2.2)]
         + [([s * 4.55, 31.0, z], [s * 0.35, -1, 0.1], 5.0, 1.9) for s in (1, -1) for z in (-2.8, 0.0, 2.8)]
         + [([x, 31.0, 4.7], [x * 0.1, -1, 0.35], 5.6, 2.1) for x in (-2.6, 0.0, 2.6)],
         spikes=[([-0.6, 32.8, -0.6], [-0.3, 1, -0.5], 3.0, 1.4), ([0.8, 32.8, 0.6], [0.4, 1, 0.2], 2.6, 1.3),
                 ([2.4, 32.6, -1.8], [0.8, 0.6, -0.4], 2.4, 1.2), ([-2.6, 32.6, 1.6], [-0.8, 0.6, 0.3], 2.2, 1.2)])
    for (x, z, d) in ((3.2, -4.5, [0.5, -1, -0.2]), (4.5, -2.6, [0.4, -1, -0.1]), (4.6, -0.6, [0.4, -1, 0.1]),     # purple streak (his right)
                      (-2.0, -4.6, [-0.2, -1, -0.3]), (-4.5, -2.8, [-0.4, -1, -0.1])):                             # and (his left)
        lock(f, [x, 32.0, z], d, 3.4, 1.8, (ZP1, ZP2, ZP1), thick=0.9)
    f.add('head', [2.0, 32.4, -4.7], [4.7, 33.2, -1.0], ZP1)                                      # purple on top at the front
    # navy rectangle glasses
    for sx in (1, -1):
        x0, x1 = (0.5, 3.7) if sx > 0 else (-3.7, -0.5)
        for lo, hi in (([x0, 28.5], [x1, 28.85]), ([x0, 26.6], [x1, 26.95]), ([x0, 26.6], [x0 + 0.32, 28.85]), ([x1 - 0.32, 26.6], [x1, 28.85])):
            f.add('head', [lo[0], lo[1], -4.85], [hi[0], hi[1], -4.65], '#1c2050', shade=False)
        f.add('head', [x0 + 0.3, 28.35, -4.82], [x1 - 0.3, 28.5, -4.68], '#e8e8f4', shade=False)     # glint
        xa, xb = (3.7, 4.05) if sx > 0 else (-4.05, -3.7)
        f.add('head', [xa, 28.4, -4.75], [xb, 28.75, -1.0], '#1c2050', shade=False)
    f.add('head', [-0.5, 28.1, -4.85], [0.5, 28.45, -4.65], '#1c2050', shade=False)
    # magenta tee with the lavender hamsa (hand with an eye), black sleeves
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.26, Z_SHIRT, {'front': lambda x, y: Z_SHIRT2 if y > .93 else Z_SHIRT})
    plate(f, 'body', HAMSA, 0.0, 20.6, -2.38, 0.42, Z_HAMSA)
    f.add('body', [-0.4, 18.0, -2.42], [0.4, 18.4, -2.3], Z_SHIRT2, shade=False)                    # the eye's pupil
    f.both('right_arm', [3.62, 17.0, -2.38], [8.38, 24.38, 2.38], Z_BLK)
    f.both('right_arm', [3.5, 16.6, -2.5], [8.5, 17.6, 2.5], '#22222a')                            # rolled cuff
    # black shorts, white hem stripes, a white band on his left leg; black shoes with white toes
    shell(f, 'body', [-4, 10.6, -2], [4, 12.6, 2], 0.32, Z_BLK)
    f.both('right_leg', [-0.5, 6.0, -2.5], [4.5, 12.3, 2.5], Z_BLK)
    f.both('right_leg', [-0.55, 5.6, -2.55], [4.55, 6.3, 2.55], '#e8eef0')
    f.add('left_leg', [-4.56, 9.0, -2.56], [0.56, 9.6, 2.56], '#e8eef0')
    f.both('right_leg', [-0.4, 0.0, -2.7], [4.4, 1.8, 2.45], Z_BLK)
    f.both('right_leg', [0.1, 0.0, -3.2], [3.9, 1.0, -2.7], '#e8eef0')
    f.both('right_leg', [-0.5, 0.0, -3.3], [4.5, 0.35, 2.55], '#e8eef0')

ZANE = dict(skin=Z_SKIN, eyes=Z_EYE, hair=[ZH1, ZH2], paint=zane_paint,
            brow=['.........', 'kkkkkkk..', '.........'],
            eye=['..kkkkkk.', 'kkkkkkkkk', '.wOOooOw.', '.wWOpoOw.', '.wOoopOw.', '..wOOOw..', '..kkkkk..'],
            mouth=['k....k', '.kkkk.'], mouth_x=13, mouth_y=25, wing=None, fit=zane)

# ---------------------------------------------------------------------- Zane's school outfit (the Elementalist School: the user's picture)
# purple shirt with rolled sleeves and a black collar, a black wrap panel across the front with a purple triangle and a
# black strap down the middle, black shorts with white hems and a navy-and-white band on his left leg, black/white shoes
ZS_P, ZS_P2, ZS_PL = '#7a1ea0', '#5e1680', '#9a3ac0'
def zane_school_paint(part, face, x, y, W, H, outer):
    if part == 'body':
        if y >= 10: return Z_BLK
        if face == 'front' and y == 0 and 3 <= x <= 4: return Z_BLK
        if face == 'front' and x + y in (8, 9) and y >= 2: return Z_BLK
        return ZS_P
    if part in ('rarm', 'larm'):
        if y < 5: return ZS_P if y != 4 else ZS_P2
        return None
    return zane_paint(part, face, x, y, W, H, outer)

def zane_school(f):
    zane(f)
    f.cubes[:] = [c for c in f.cubes if c['bone'].lower() in ('head', 'right_leg', 'left_leg')]   # his hair, glasses, shorts and shoes stay; the top is swapped
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.26, ZS_P, {'front': lambda x, y: ZS_P2 if y > .93 else (ZS_PL if x > .55 else ZS_P)})
    f.add('body', [-2.2, 23.5, -2.55], [2.2, 24.9, 2.2], Z_BLK, {'top': '#22222a'})                      # black collar
    f.add('body', [-3.4, 15.0, -2.6], [3.2, 22.6, -2.32], Z_BLK, {'front': lambda x, y: Z_BLK if y > x - .1 else '#22222a'})   # the black wrap panel
    f.add('body', [-1.5, 18.6, -2.74], [0.1, 20.2, -2.58], ZS_P, rot=[0, 0, 45], origin=[-0.7, 19.4, -2.66])   # purple triangle
    f.add('body', [-0.9, 18.0, -2.78], [0.5, 19.4, -2.62], Z_BLK)
    f.add('body', [0.3, 12.2, -2.72], [1.0, 18.0, -2.5], Z_BLK)                                      # the strap down the middle
    f.both('right_arm', [3.62, 18.6, -2.38], [8.38, 24.38, 2.38], ZS_P)
    f.both('right_arm', [3.5, 18.0, -2.5], [8.5, 19.2, 2.5], ZS_P2, {'front': lambda x, y: ZS_PL if y > .6 else ZS_P2})   # rolled cuffs
    shell(f, 'body', [-4, 10.6, -2], [4, 12.6, 2], 0.32, Z_BLK)
    f.add('left_leg', [-4.58, 8.8, -2.58], [0.58, 9.7, 2.58], '#1c2050', {'front': lambda x, y: '#e8eef0' if .3 < y < .7 else '#1c2050'})   # navy and white band

ZANE_SCHOOL = dict(ZANE, paint=zane_school_paint, fit=zane_school)

# ====================================================================== SR members as playables (Logan, Kill, Keita): their boss looks
sys.path.insert(0, '/home/claude/xeno-warriors-mod/tools/xw/sr')
import sr_named as SRN
def _sr(key, wing):
    sp = dict(SRN.SPECS['sr_' + key]); sp.pop('name', None); sp['wing'] = wing
    sp.setdefault('eye', ['..kkkkkk.', 'kkkkkkkkk', '.wddpddw.', '.wWWoodw.', '.wWoopow.', '..wOOOw..', '..kkkkk..'])
    sp.setdefault('brow', ['..kkkkk..', 'kk.....k.'])
    return sp
LOGAN = _sr('logan', ('hawk_small', '#e8c860'))
KILL = _sr('kill', ('demon_small', '#3a2e44'))
KEITA = _sr('keita', ('bat_small', '#2a3070'))


# ====================================================================== SEASON 3 OUTFITS (Max and Sam)
CAMO_A, CAMO_B, CAMO_C = '#f4ecd2', '#b9b39f', '#d8d0b8'

def camo(seed):
    """Desert camo blotches (cream with taupe and pale clouds), stable per face."""
    def fn(x, y):
        v = (math.sin(x * 9.1 + seed) + math.sin(y * 7.3 + seed * 1.7) + math.sin((x + y) * 5.2 + seed * 0.6)
             + 0.6 * math.sin(x * 17 - y * 13 + seed * 2.3))
        return CAMO_B if v > 1.15 else CAMO_C if v > 0.55 else CAMO_A
    return fn

def camo_faces(seed):
    return {k: camo(seed + i * 3.1) for i, k in enumerate(('front', 'back', 'left', 'right', 'top', 'bottom'))}

# the black winged-shield badge on his vest
SHIELD = ['k.....kkk.....k',
          'kk...kkkkk...kk',
          '.kk..kk.kk..kk.',
          '.kkk.kkkkk.kkk.',
          '..kk.kk.kk.kk..',
          '...k..kkk..k...',
          '.......k.......']

def max_s3_paint(part, face, x, y, W, H, outer):
    c = camo(len(face) + (0 if part == 'body' else 5))(x / max(W, 1), y / max(H, 1))
    if part == 'body': return '#18181c' if face == 'front' and y < 1 else c
    if part in ('rarm', 'larm'):
        if y < 7: return c
        if y >= 9: return '#1a1a1e'
        return None
    if part in ('rleg', 'lleg'): return '#2a2a30' if y >= 7 else c
    return None

def max_s3(f):
    """Max in season 3: desert-camo fatigues with the sleeves rolled up, a cream plate carrier with the black winged
    shield, black shoulder pads and pack straps, black turtleneck, wide belt with a mint buckle, fingerless gloves,
    a star bracelet, baggy camo cargo pants tucked into buckled combat boots. (His cigarette stays.)"""
    max_hair(f)
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.3, CAMO_A, camo_faces(1.0))
    f.add('body', [-2.4, 22.4, -2.5], [2.4, 24.6, 2.5], '#16161a')                                   # turtleneck
    f.add('body', [-1.8, 24.2, -1.9], [1.8, 24.9, 1.9], '#16161a')
    # plate carrier: front and back panels
    f.add('body', [-3.9, 14.0, -2.75], [3.9, 22.6, -2.4], '#f6efdc', {'front': lambda x, y: '#e2dac4' if y > .82 else '#f6efdc'})
    f.add('body', [-3.9, 14.0, 2.4], [3.9, 22.6, 2.75], '#f6efdc')
    f.add('body', [-3.0, 14.4, -2.85], [3.0, 16.4, -2.7], '#e8e0ca')                                  # the pouch at the bottom
    plate(f, 'body', SHIELD, 0.0, 21.3, -2.9, 0.48, '#1e2420')                                       # winged shield badge
    for sx in (1, -1):                                                                               # pack straps over the shoulders
        f.add('body', [sx * 2.9 - 0.45, 15.0, -2.95], [sx * 2.9 + 0.45, 24.5, -2.75], '#16161a')
        f.add('body', [sx * 2.9 - 0.45, 24.2, -2.8], [sx * 2.9 + 0.45, 24.6, 2.8], '#16161a')
        f.add('body', [sx * 2.9 - 0.45, 15.0, 2.75], [sx * 2.9 + 0.45, 24.5, 2.95], '#16161a')
    f.add('body', [-4.5, 11.3, -2.6], [4.5, 13.4, 2.6], '#16161a')                                   # wide belt
    f.add('body', [-1.1, 11.6, -2.8], [1.1, 13.1, -2.6], '#c6f0e6')                                  # mint buckle
    f.add('body', [-0.4, 11.9, -2.9], [0.4, 12.8, -2.75], '#16161a')
    # sleeves rolled to the elbow, black shoulder pads, fingerless gloves, a star bracelet on his right wrist
    f.both('right_arm', [3.62, 17.4, -2.38], [8.38, 24.38, 2.38], CAMO_A, camo_faces(4.0))
    f.both('right_arm', [3.45, 16.6, -2.55], [8.55, 18.0, 2.55], '#e8e0c8')                          # the roll
    f.both('right_arm', [3.3, 21.4, -2.7], [8.7, 24.7, 2.7], '#2a2a2e', {'top': '#3a3a40'})           # shoulder pads
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 14.2, 2.5], '#1a1a1e', {'bottom': M_SKIN})          # fingerless gloves
    f.add('right_arm', [3.45, 14.3, -2.55], [8.55, 14.7, 2.55], '#c8b8f0')                           # star bracelet
    f.add('right_arm', [5.4, 13.8, -2.9], [6.4, 14.8, -2.55], '#e8d890')
    # baggy camo cargo pants, buckled combat boots
    f.both('right_leg', [-0.65, 4.4, -2.65], [4.65, 12.3, 2.65], CAMO_A, camo_faces(7.0))
    f.both('right_leg', [4.55, 6.4, -1.4], [5.0, 9.4, 1.4], '#cfc7ae')                               # thigh pockets
    f.both('right_leg', [-0.55, 0, -2.6], [4.55, 5.4, 2.6], '#26262a', {'top': '#1e1e22'})            # boots
    for y in (2.6, 4.0): f.both('right_leg', [-0.65, y, -2.7], [4.65, y + 0.6, 2.7], '#4a4a52')        # buckle straps
    f.both('right_leg', [0.0, 0, -3.25], [4.0, 1.4, -2.6], '#26262a')                                 # toe caps
    f.both('right_leg', [-0.6, 0, -3.35], [4.6, 0.4, 2.65], '#8a8a92')                                # treaded soles

MAX_S3 = dict(MAX, paint=max_s3_paint, fit=max_s3)

SAM_JUMP, SAM_JUMP2, SAM_POCK = '#3a3a3e', '#2c2c30', '#d4d4d8'

def sam_s3_paint(part, face, x, y, W, H, outer):
    if part == 'body': return SAM_JUMP
    if part in ('rarm', 'larm'):
        if y < 3: return SAM_JUMP
        if y < 4: return '#1a1a1e'
        if y >= 9: return '#1a1a1e'
        return None
    if part in ('rleg', 'lleg'):
        if y >= 11: return '#e8e8ee'
        if y >= 9: return '#1e1e22'
        return SAM_JUMP
    return None

def sam_s3(f):
    """Sam in season 3: a charcoal short-sleeved jumpsuit (mandarin collar, zip, pale chest pockets, grey hip panels,
    a thin black belt), green work goggles pushed up on his hair, fingerless gloves, baggy legs with big pale cargo
    pockets, black boots with white soles."""
    hair(f, SH1, SH2, back_len=26, side_len=27,
         locks=fringe_locks(6, 31.8, 7.6, 4.4, 1.8, 0.45)
         + [([x, 32.0, -4.7], [x * 0.12, -1, -0.3], 3.2, 2.0) for x in (-2.8, 1.4, 3.4)]
         + [([s * 4.6, 30.5, z], [s * 0.55, -1, 0.15], 3.8, 1.8) for s in (1, -1) for z in (-2.4, 0.6, 3.2)])
    for x, z in ((-2.2, -1.8), (0.4, 0.6), (2.6, -0.6), (-1.0, 2.6), (2.0, 2.8)):
        lock(f, [x, 32.8, z], [x * 0.25, 0.8, z * 0.15 - 0.3], 2.8, 1.8, (SH2, SH2, SH3))
    # green goggles pushed up on his hair: strap all round, two lenses at the front
    f.add('head', [-4.75, 30.6, -4.75], [4.75, 31.5, 4.75], '#1c1c20')
    for sx in (1, -1):
        x0, x1 = (0.3, 3.9) if sx > 0 else (-3.9, -0.3)
        f.add('head', [x0, 30.0, -5.35], [x1, 32.6, -4.75], '#2ab84a')                               # frame
        f.add('head', [x0 + 0.4, 30.4, -5.45], [x1 - 0.4, 32.2, -5.3], '#1e4a44', shade=False)       # dark tinted lens
        f.add('head', [x0 + 0.6, 31.6, -5.5], [x0 + 1.3, 32.0, -5.42], '#7ad8b0', shade=False)       # glint
    f.add('head', [-0.4, 30.4, -5.25], [0.4, 31.4, -4.8], '#2ab84a')                                  # nose bridge
    # the jumpsuit
    shell(f, 'body', [-4, 11.8, -2], [4, 24, 2], 0.32, SAM_JUMP,
          {'front': lambda x, y: SAM_JUMP2 if abs(x - .5) < .03 else SAM_JUMP})                      # zip line
    f.add('body', [-2.2, 22.9, -2.5], [2.2, 24.7, 2.5], SAM_JUMP2)                                   # mandarin collar
    for sx in (1, -1):
        x0, x1 = (0.8, 3.4) if sx > 0 else (-3.4, -0.8)
        f.add('body', [x0, 18.6, -2.55], [x1, 21.4, -2.4], SAM_POCK)                                 # chest pockets
        f.add('body', [x0 - 0.1, 20.9, -2.62], [x1 + 0.1, 21.6, -2.5], '#b8b8be')                    # flaps
        f.add('body', [sx * 4.15 - 0.3, 12.6, -2.5], [sx * 4.15 + 0.3, 15.4, 2.5], '#9a9aa0')         # grey hip panels
    f.add('body', [-4.4, 12.4, -2.5], [4.4, 13.1, 2.5], '#121214')                                   # thin belt
    f.both('right_arm', [3.62, 20.2, -2.38], [8.38, 24.38, 2.38], SAM_JUMP)                          # short sleeves
    f.both('right_arm', [3.5, 19.8, -2.5], [8.5, 20.6, 2.5], '#1a1a1e')                              # black cuffs
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 14.6, 2.5], '#1a1a1e', {'bottom': S_SKIN})          # fingerless gloves
    f.both('right_arm', [3.45, 14.3, -2.55], [8.55, 14.9, 2.55], '#121214')                          # glove wrist band
    # baggy legs with big pale cargo pockets on the outside, black boots, white soles
    f.both('right_leg', [-0.6, 2.4, -2.6], [4.6, 12.3, 2.6], SAM_JUMP)
    f.both('right_leg', [4.5, 6.6, -1.7], [5.1, 10.0, 1.7], SAM_POCK, {'right': lambda x, y: '#b8b8be' if y < .2 else SAM_POCK})
    f.both('right_leg', [4.5, 3.0, -1.4], [5.0, 5.4, 1.4], SAM_POCK)
    f.both('right_leg', [-0.5, 0.5, -2.55], [4.5, 3.6, 2.55], '#1e1e22')                              # boots
    f.both('right_leg', [0.1, 0.5, -3.15], [3.9, 1.6, -2.55], '#1e1e22')
    f.both('right_leg', [-0.55, 0, -3.25], [4.55, 0.6, 2.6], '#e8e8ee')                               # white soles

SAM_S3 = dict(SAM, paint=sam_s3_paint, fit=sam_s3, mouth=['k.kk.k', '.k..k.'], mouth_x=13, mouth_y=25)

# ====================================================================== the new seven (Nov 2026): SR's Senju, Ava and Persephone (their boss
# looks), and Kyle, Zack, Kaitlyn and Chase (tools/xw/s3chars/new_chars.py)
def _sr_plain(key, wing=None):
    sp = dict(SRN.SPECS['sr_' + key]); sp.pop('name', None)
    if wing: sp['wing'] = wing
    else: sp.pop('wing', None)
    sp.setdefault('eye', ['..kkkkkk.', 'kkkkkkkkk', '.wddpddw.', '.wWWoodw.', '.wWoopow.', '..wOOOw..', '..kkkkk..'])
    sp.setdefault('brow', ['..kkkkk..', 'kk.....k.'])
    return sp
SENJU = _sr_plain('senju', ('falcon_small', '#2a2226'))
AVA = _sr_plain('ava'); AVA_DEMON = _sr_plain('ava_demon')
PERSEPHONE = _sr_plain('persephone'); PERSEPHONE_DEMON = _sr_plain('persephone_demon')
sys.path.insert(0, '/home/claude/xeno-warriors-mod/tools/xw/s3chars')
import new_chars as NEW
def _new(key):
    sp = dict(NEW.SPECS[key]); sp.pop('name', None)
    sp.setdefault('eye', ['..kkkkkk.', 'kkkkkkkkk', '.wddpddw.', '.wWWoodw.', '.wWoopow.', '..wOOOw..', '..kkkkk..'])
    sp.setdefault('brow', ['..kkkkk..', 'kk.....k.'])
    return sp
KYLE, ZACK, KAITLYN, CHASE = _new('kyle'), _new('zack'), _new('kaitlyn'), _new('chase')
CHASE_CAP = _new('chase_cap')
ATHREA, RANREA = _new('athrea'), _new('ranrea')                                   # the princesses (Season 2)
FOX_GIRL, FOX_GIRL_SAKURA = _new('fox_girl'), _new('fox_girl_sakura')            # Kitsune (Season 5): the Gacha look + Sakura                                                     # his navy cap + headphones look (an outfit)
AVA_CASUAL = dict(AVA, fit=lambda f: SRN.ava(f, casual=True), paint=SRN.bare(0, '#55555c', '#141216', '#f0607a', 0, 6))
PERSEPHONE_CASUAL = dict(PERSEPHONE, fit=lambda f: SRN.persephone(f, casual=True), paint=SRN.bare(0, '#7a3ab8', '#2a1236', '#f0c8d8', 4, 12))


# ====================================================================== more outfits from the user's pictures (Dec 2026)
def _keep_head(f, build):
    """Build a character's normal look, then keep only its head (hair, glasses...) - the clothes get swapped."""
    build(f)
    f.cubes[:] = [c for c in f.cubes if c['bone'].lower() == 'head']

def _legs_skin(base_paint, top=None, arm=None, leg=None):
    def fn(part, face, x, y, W, H, outer):
        if part == 'body' and top: return top(face, x, y)
        if part in ('rarm', 'larm') and arm: return arm(part, face, x, y)
        if part in ('rleg', 'lleg') and leg: return leg(face, x, y)
        return base_paint(part, face, x, y, W, H, outer)
    return fn

# ---- Max working for the Government: an open white zip jacket (torn cuffs, grey bands), a cream shirt with the lavender
# Gov star, a grey zip collar; black shorts with white-and-grey hems, black socks with grey bands, black boots (white soles)
MG_W, MG_WD, MG_G, MG_CR, MG_K = '#f2f2f4', '#d2d4d8', '#9a9ca2', '#f8f0cc', '#141416'
STAR4 = ['...k...', '..kkk..', '.k.k.k.', 'kkk.kkk', '.k.k.k.', '..kkk..', '...k...']
def max_gov(f):
    max_hair(f)
    shell(f, 'body', [-4, 11.6, -2], [4, 24, 2], 0.26, MG_CR)
    plate(f, 'body', STAR4, 0.0, 21.0, -2.36, 0.42, '#b8b0e8')
    f.add('body', [-1.6, 23.2, -2.5], [1.6, 25.0, 2.0], MG_G, {'front': lambda x, y: '#6a6c72' if abs(x - .5) < .08 else MG_G})   # grey zip collar
    for sx in (1, -1):                                                                   # the open jacket
        x0, x1 = (1.8, 4.55) if sx > 0 else (-4.55, -1.8)
        f.add('body', [x0, 10.6, -2.6], [x1, 24.4, -2.35], MG_W, {'front': lambda x, y: MG_WD if y > .9 else MG_W})
    shell(f, 'body', [-4, 10.6, -2], [4, 24.2, 2], 0.45, MG_W, {'front': lambda x, y: None})
    torn = lambda x, y: None if y > .82 and int(x * 9) % 3 == 0 else (MG_WD if y > .7 else MG_W)
    f.both('right_arm', [3.45, 13.4, -2.55], [8.55, 24.4, 2.55], MG_W, {k: torn for k in ('front', 'back', 'right', 'left')})
    f.both('right_arm', [3.4, 21.0, -2.6], [8.6, 22.0, 2.6], MG_G)                      # grey bands
    f.both('right_leg', [-0.45, 6.0, -2.45], [4.45, 12.3, 2.45], MG_K)                   # black shorts
    f.both('right_leg', [-0.55, 5.4, -2.55], [4.55, 6.2, 2.55], '#f4f4f6')
    f.both('right_leg', [-0.52, 6.2, -2.52], [4.52, 6.8, 2.52], MG_G)
    f.both('right_leg', [-0.34, 2.4, -2.34], [4.34, 4.6, 2.34], MG_K)                   # socks with grey bands
    f.both('right_leg', [-0.38, 3.6, -2.38], [4.38, 4.1, 2.38], MG_G)
    f.both('right_leg', [-0.45, 0.0, -2.7], [4.45, 2.8, 2.5], '#1a1a1e', {'top': MG_K})
    f.both('right_leg', [0.1, 0.0, -3.2], [3.9, 1.3, -2.7], '#1a1a1e')
    f.both('right_leg', [-0.55, 0.0, -3.3], [4.55, 0.35, 2.55], '#f0f0f2')
def max_gov_paint(part, face, x, y, W, H, outer):
    if part == 'body': return MG_CR
    if part in ('rarm', 'larm'): return MG_W if y < 9 else None
    if part in ('rleg', 'lleg'):
        if y <= 5: return MG_K
        if y in (6, 7, 9): return None
        return MG_K
    return None
MAX_GOV = dict(MAX, paint=max_gov_paint, fit=max_gov)

# ---- Kyle in Government armor (hunting Yuri and the Tenjo family): black shirt with white short sleeves and black shoulder
# pads, a grey harness with a white chest plate, grey high collar, a grey belt with a pouch on his hip, baggy black joggers
# gathered at the ankle, black sneakers with white laces
KG_K, KG_G, KG_GD, KG_W = '#18171c', '#8a8c94', '#5a5c64', '#f4f4f6'
def kyle_gov(f):
    _keep_head(f, NEW.kyle)
    shell(f, 'body', [-4, 11.6, -2], [4, 24, 2], 0.26, KG_K)
    f.add('body', [-1.8, 23.0, -2.55], [1.8, 25.4, 2.2], KG_G, {'top': KG_GD})                       # high collar
    for sx in (1, -1):                                                                               # the harness
        f.add('body', [sx * 2.6 - 0.7, 12.6, -2.62], [sx * 2.6 + 0.7, 24.4, -2.4], KG_GD)
        f.add('body', [sx * 2.6 - 0.7, 24.1, -2.62], [sx * 2.6 + 0.7, 24.5, 2.62], KG_GD)
        f.add('body', [sx * 2.6 - 0.7, 12.6, 2.4], [sx * 2.6 + 0.7, 24.4, 2.62], KG_GD)
    f.add('body', [-2.2, 16.0, -2.95], [2.2, 22.4, -2.6], KG_W, {'front': lambda x, y: KG_G if y < .12 or x < .08 or x > .92 else KG_W})   # the chest plate
    f.add('body', [-1.5, 22.2, -2.9], [1.5, 23.0, -2.62], KG_W)
    f.add('body', [-4.45, 11.2, -2.55], [4.45, 12.8, 2.55], KG_GD)                                    # belt
    f.add('body', [-0.9, 11.4, -2.7], [0.9, 12.6, -2.5], '#b8bac2')                                  # buckle
    f.add('body', [4.3, 9.6, -1.4], [5.4, 12.2, 1.2], KG_G, {'top': KG_GD})                          # the pouch on his hip
    f.both('right_arm', [3.62, 19.2, -2.42], [8.42, 24.42, 2.42], KG_W)                             # white short sleeves
    f.both('right_arm', [3.3, 21.6, -2.75], [8.7, 25.0, 2.75], KG_K, {'top': '#2a2a30'})            # shoulder pads
    f.both('right_leg', [-0.65, 2.2, -2.65], [4.65, 12.3, 2.65], KG_K)                              # baggy joggers
    f.both('right_leg', [-0.4, 1.4, -2.4], [4.4, 2.6, 2.4], '#101014')                              # gathered at the ankle
    npcs.shoes(f, KG_K, '#f0f0f2', 1.6, lace=KG_W)
def kyle_gov_paint(part, face, x, y, W, H, outer):
    if part == 'body': return KG_K
    if part in ('rarm', 'larm'): return KG_W if y < 5 else None
    if part in ('rleg', 'lleg'): return KG_K
    return None
KYLE_GOV = dict(KYLE, paint=kyle_gov_paint, fit=kyle_gov)

# ---- Zane in Season 3: an open purple short-sleeve hoodie with magenta trim over a black tee with the lavender hamsa, a
# magenta belt with a Z buckle and a strap slung across, a purple pouch on his hip, one black fingerless glove (his left),
# black shorts (white hems, the navy band), white wraps round his shins, black shoes with magenta soles
ZT_P, ZT_PD, ZT_M = '#5a2a9a', '#3e1c72', '#b03ab0'
ZBUCKLE = ['kkkk', '..k.', '.k..', 'kkkk']
def zane_s3(f):
    _keep_head(f, zane)
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.26, Z_BLK)
    plate(f, 'body', HAMSA, 0.0, 21.4, -2.38, 0.38, Z_HAMSA)
    for sx in (1, -1):                                                                               # the open hoodie
        x0, x1 = (2.0, 4.55) if sx > 0 else (-4.55, -2.0)
        f.add('body', [x0, 12.2, -2.6], [x1, 24.4, -2.35], ZT_P, {'front': lambda x, y: ZT_M if (x < .2 if sx > 0 else x > .8) else ZT_P})
    shell(f, 'body', [-4, 12.2, -2], [4, 24.2, 2], 0.45, ZT_P, {'front': lambda x, y: None})
    f.add('body', [-3.8, 21.0, 2.3], [3.8, 24.6, 3.9], ZT_P, {'back': lambda x, y: ZT_PD if y > .7 else ZT_P})   # the hood, down
    f.add('body', [-4.5, 12.0, -2.6], [4.5, 13.2, 2.6], ZT_M)                                        # belt
    plate(f, 'body', ZBUCKLE, 0.0, 13.6, -2.78, 0.42, ZT_PD)
    f.add('body', [-0.5, 10.0, -2.85], [0.5, 22.0, -2.65], ZT_M, rot=[0, 0, 55], origin=[0, 13, -2.75])   # the strap slung across
    f.add('body', [-5.6, 8.6, -1.6], [-4.3, 11.6, 1.4], ZT_P, {'top': ZT_PD, 'left': lambda x, y: ZT_PD if y < .3 else ZT_P})   # the pouch
    f.both('right_arm', [3.62, 19.6, -2.42], [8.42, 24.42, 2.42], ZT_P, {'front': lambda x, y: ZT_PD if x > .5 else ZT_P})
    f.both('right_arm', [3.55, 19.2, -2.48], [8.45, 19.9, 2.48], ZT_M)
    f.add('left_arm', [-8.5, 12.0, -2.5], [-3.5, 14.6, 2.5], Z_BLK, {'bottom': Z_SKIN})              # fingerless glove (his left)
    shell(f, 'body', [-4, 10.6, -2], [4, 12.2, 2], 0.32, Z_BLK)
    f.both('right_leg', [-0.5, 6.0, -2.5], [4.5, 12.3, 2.5], Z_BLK)
    f.both('right_leg', [-0.55, 5.6, -2.55], [4.55, 6.3, 2.55], '#e8eef0')
    f.add('left_leg', [-4.58, 8.8, -2.58], [0.58, 9.7, 2.58], '#1c2050', {'front': lambda x, y: '#e8eef0' if .3 < y < .7 else '#1c2050'})
    f.both('right_leg', [-0.36, 1.6, -2.36], [4.36, 5.6, 2.36], '#e8e8ec',                         # the shin wraps
           {k: (lambda x, y: '#b8b8c0' if abs((y * 4 + x * 0.8) % 1 - .5) < .08 else '#e8e8ec') for k in ('front', 'back', 'right', 'left')})
    f.both('right_leg', [-0.4, 0.0, -2.7], [4.4, 1.8, 2.45], Z_BLK)
    f.both('right_leg', [0.1, 0.0, -3.2], [3.9, 1.0, -2.7], Z_BLK)
    f.both('right_leg', [-0.5, 0.0, -3.3], [4.5, 0.4, 2.55], ZT_M)
def zane_s3_paint(part, face, x, y, W, H, outer):
    if part == 'body': return Z_BLK
    if part in ('rarm', 'larm'): return ZT_P if y < 5 else None
    if part in ('rleg', 'lleg'):
        if y >= 6: return '#e8e8ec' if y < 11 else Z_BLK
        return Z_BLK
    return None
ZANE_S3 = dict(ZANE, paint=zane_s3_paint, fit=zane_s3)

# ---- Technica under Kyle's control, a Skylander now: her look, but rectangular glasses down over her eyes instead of the
# goggles, blood running down from her right eye, and pale mint Skylander wings
def tech_controlled(f):
    technica(f)
    goggle_cols = {'#2a2430', '#f07ab8', '#ffc2e2', '#3a3440'}
    f.cubes[:] = [c for c in f.cubes if not (c['bone'].lower() == 'head' and c['col'] in goggle_cols)]
    GF = '#3a0c26'
    for sx in (1, -1):                                                                   # rectangular glasses, over her eyes
        x0, x1 = (0.5, 3.8) if sx > 0 else (-3.8, -0.5)
        for lo, hi in (([x0, 28.6], [x1, 28.95]), ([x0, 26.4], [x1, 26.75]), ([x0, 26.4], [x0 + 0.32, 28.95]), ([x1 - 0.32, 26.4], [x1, 28.95])):
            f.add('head', [lo[0], lo[1], -4.9], [hi[0], hi[1], -4.7], GF, shade=False)
        f.add('head', [x0 + 0.3, 28.4, -4.86], [x1 - 0.3, 28.55, -4.74], '#ffc2e2', shade=False)
        xa, xb = (3.8, 4.15) if sx > 0 else (-4.15, -3.8)
        f.add('head', [xa, 28.5, -4.8], [xb, 28.85, -1.0], GF, shade=False)
    f.add('head', [-0.5, 28.2, -4.9], [0.5, 28.55, -4.7], GF, shade=False)
    BL, BL2 = '#6a0a0e', '#8a1014'                                                       # blood from her right eye, down her cheek
    for (x0, y0, x1, y1, c) in ((1.0, 24.0, 3.6, 28.4, BL), (1.4, 22.4, 2.4, 24.2, BL2), (3.0, 23.0, 3.6, 24.2, BL2), (2.2, 25.0, 4.0, 27.0, BL2)):
        f.add('head', [x0, y0, -4.2], [x1, y1, -4.1], c, shade=False)
TECH_CONTROLLED = dict(TECHNICA, fit=tech_controlled, wing=('falcon_small', '#d6f4ee'))


# ---- Stevie in Season 3: a black cap tipped back with a purple band round his head, a dark purple puffer jacket (short
# sleeves, a hood collar, a zip), black fingerless gloves with purple trim, baggy black trousers, dark purple shoes
ST_P, ST_PD, ST_K = '#2a1e46', '#1c1430', '#0e0c12'
def stevie_s3(f):
    _keep_head(f, stevie)
    f.add('head', [-4.9, 30.6, -5.0], [4.9, 33.6, 4.2], ST_K, {'top': '#18161c'}, rot=[-14, 0, 8], origin=[0, 32, 0])   # the cap, tipped
    f.add('head', [-5.6, 30.4, -7.4], [2.4, 31.2, -4.6], ST_K, rot=[-14, 0, 8], origin=[0, 32, 0])                    # its brim
    f.add('head', [-4.75, 29.8, -4.75], [4.75, 30.4, 4.75], '#5a3aa8')                                              # purple band
    puff = lambda x, y: ST_PD if int(y * 7) % 2 == 0 and (y * 7) % 1 < .18 else ST_P
    shell(f, 'body', [-4, 11.6, -2], [4, 24, 2], 0.45, ST_P, {k: puff for k in ('front', 'back', 'right', 'left')})
    f.add('body', [-0.2, 12.0, -2.6], [0.2, 24.2, -2.4], ST_K)                                                      # zip
    f.add('body', [-3.4, 23.2, -2.0], [3.4, 25.4, 3.4], ST_P, {'top': ST_PD})                                       # hood collar
    f.add('body', [-0.8, 23.0, -2.7], [0.8, 24.0, -2.5], '#5a3aa8')                                                 # the pull
    f.both('right_arm', [3.5, 19.2, -2.55], [8.5, 24.55, 2.55], ST_P, {k: puff for k in ('front', 'back', 'right', 'left')})
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 14.6, 2.5], ST_K, {'bottom': D_SKIN})
    f.both('right_arm', [3.45, 14.2, -2.55], [8.55, 14.7, 2.55], '#5a3aa8')
    f.both('right_leg', [-0.7, 1.4, -2.7], [4.7, 12.3, 2.7], ST_K)
    f.both('right_leg', [-0.45, 0.0, -2.8], [4.45, 1.8, 2.45], ST_PD)
    f.both('right_leg', [0.1, 0.0, -3.25], [3.9, 1.1, -2.8], ST_PD)
    f.both('right_leg', [-0.55, 0.0, -3.35], [4.55, 0.35, 2.55], ST_K)
def stevie_s3_paint(part, face, x, y, W, H, outer):
    if part == 'body': return ST_P
    if part in ('rarm', 'larm'):
        if y < 5: return ST_P
        if y >= 10: return ST_K
        return None
    if part in ('rleg', 'lleg'): return ST_K if y < 10 else ST_PD
    return None
STEVIE_S3 = dict(STEVIE, paint=stevie_s3_paint, fit=stevie_s3)

# ---- Garry in Season 3: his backwards cap; a green checked tee with dark green sleeves (black cuffs), a dark green sash
# slung across and knotted at his hip, black fingerless gloves, baggy dark green shorts, bare shins, black boots
GS_G, GS_GD, GS_GL, GS_K = '#2a8a2a', '#153a15', '#46c03a', '#121412'
def garry_s3(f):
    _keep_head(f, garry)
    check = lambda x, y: GS_GD if int(x * 6) % 2 == 0 and (x * 6) % 1 < .2 or (y * 7) % 1 < .18 else GS_G
    shell(f, 'body', [-4, 11.8, -2], [4, 24, 2], 0.28, GS_G, {k: check for k in ('front', 'back', 'right', 'left')})
    f.add('body', [-4.4, 11.6, -2.45], [4.4, 12.8, 2.45], GS_GD)                                                    # waistband
    f.add('body', [-0.55, 11.0, -2.85], [0.55, 25.0, -2.62], GS_GD, rot=[0, 0, -25], origin=[0, 18, -2.75])         # the sash, across
    f.add('body', [-0.55, 11.0, 2.62], [0.55, 25.0, 2.85], GS_GD, rot=[0, 0, 25], origin=[0, 18, 2.75])
    f.add('body', [-3.0, 10.6, -3.1], [-1.4, 12.8, -2.55], GS_GD)                                                   # the knot
    f.add('body', [-2.6, 6.0, -3.0], [-1.8, 10.8, -2.7], GS_GD)                                                     # and its tail
    f.add('body', [-0.6, 19.0, -3.0], [0.6, 20.2, -2.8], GS_GL, rot=[0, 0, 45], origin=[0, 19.6, -2.9])            # the diamond clasp
    f.both('right_arm', [3.62, 19.8, -2.42], [8.42, 24.42, 2.42], GS_GD)
    f.both('right_arm', [3.55, 19.4, -2.48], [8.45, 20.0, 2.48], GS_K)
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 14.6, 2.5], GS_K, {'bottom': D_SKIN})
    f.both('right_leg', [-0.7, 5.0, -2.7], [4.7, 12.3, 2.7], GS_GD, {'front': lambda x, y: '#0e2a0e' if y > .85 else GS_GD})
    f.both('right_leg', [-0.4, 0.0, -2.7], [4.4, 2.8, 2.45], GS_K, {'top': '#2a2a2e'})
    f.both('right_leg', [0.1, 0.0, -3.2], [3.9, 1.2, -2.7], GS_K)
    f.both('right_leg', [-0.5, 0.0, -3.3], [4.5, 0.4, 2.55], '#2a2a2e')
def garry_s3_paint(part, face, x, y, W, H, outer):
    if part == 'body': return GS_G
    if part in ('rarm', 'larm'):
        if y < 4: return GS_GD
        if y >= 10: return GS_K
        return None
    if part in ('rleg', 'lleg'):
        if y >= 9: return GS_K
        if y >= 6: return None
        return GS_GD
    return None
GARRY_S3 = dict(GARRY, paint=garry_s3_paint, fit=garry_s3)


# ---- Lexy in Season 3 (no more mask): a lavender sweatshirt with a white-and-black band across the chest and a white
# shield with a cross on it, a ribbed hem and cuffs; black clawed gloves with lavender claw tips; black trousers tied with
# white wraps under the knee; black boots with mint toes
LX_L, LX_LD, LX_K = '#7a72dc', '#5e56c0', '#121216'
SHIELDX = ['kkkkk', 'kk.kk', 'k...k', 'kk.kk', '.kkk.', '..k..']
def lexy_s3(f, fused=False):
    _keep_head(f, lexy)
    mask = {L_BLK, '#222228', '#eceef8', '#d8d8e0'}
    f.cubes[:] = [c for c in f.cubes if c['col'] not in mask]
    body = LX_L
    if fused:                                         # fused with Persephone: her hair black to purple, a white bow, lavender horns, a purple top
        hc = {LH1: '#1a0e26', LH2: '#3a1658', LH3: '#6a2a98', '#f2ead2': '#f6f6fa', '#e2d8b8': '#dcdce4'}
        for c in f.cubes:
            if isinstance(c['col'], str) and c['col'] in hc: c['col'] = hc[c['col']]
        for sx in (1, -1):
            lock(f, [sx * 1.9, 32.6, -1.6], [sx * 0.25, 1, 0.15], 3.2, 1.6, ('#c8a0e8', '#a878d8', '#e8d0f8'), thick=1.4, taper=(0.7, 0.2))
        body = '#7a1ea8'
    LX_Lb = body
    shell(f, 'body', [-4, 11.0, -2], [4, 24, 2], 0.4, LX_Lb, {'front': lambda x, y: LX_LD if y > .92 and int(x * 16) % 2 == 0 else LX_Lb,
                                                            'back': lambda x, y: LX_LD if y > .92 and int(x * 16) % 2 == 0 else LX_Lb})
    f.add('body', [-4.5, 20.6, -2.55], [4.5, 22.4, -2.42], LX_K)                                                   # the black band
    f.add('body', [-4.5, 22.2, -2.55], [4.5, 23.4, -2.42], '#f2f2f6')                                              # the white band
    plate(f, 'body', SHIELDX, 0.0, 22.2, -2.62, 0.5, '#f4f4f8')
    f.add('body', [-3.4, 23.2, -2.3], [3.4, 25.0, 2.6], LX_L, {'top': LX_LD})                                      # the hood, round her neck
    f.both('right_arm', [3.5, 13.0, -2.5], [8.5, 24.5, 2.5], '#8a80e0' if fused else LX_L)
    f.both('right_arm', [3.45, 12.8, -2.55], [8.55, 13.8, 2.55], LX_LD)                                            # ribbed cuffs
    f.both('right_arm', [3.55, 12.0, -2.45], [8.45, 13.0, 2.45], LX_K, {'bottom': LX_K})                          # black gloves
    for k in range(3):                                                                                              # claws, lavender tips
        x = 4.3 + k * 1.6
        f.both('right_arm', [x, 9.6, -2.3], [x + 0.6, 12.0, -1.7], LX_K)
        f.both('right_arm', [x, 8.6, -2.3], [x + 0.6, 9.6, -1.7], '#9a90f0')
    f.both('right_leg', [-0.45, 3.0, -2.45], [4.45, 12.3, 2.45], LX_K)
    f.both('right_leg', [-0.6, 4.6, -2.6], [4.6, 6.0, 2.6], '#f2f2f6')                                            # the white wraps
    f.both('right_leg', [4.4, 4.2, -2.9], [4.9, 5.8, -1.8], '#d8d8e0')                                             # the tied end
    f.both('right_leg', [-0.4, 0.0, -2.7], [4.4, 4.6, 2.45], '#1a1a1e', {'top': LX_K})
    f.both('right_leg', [0.1, 0.0, -3.2], [3.9, 1.0, -2.7], '#c8f4ec')
    f.both('right_leg', [-0.5, 0.0, -3.3], [4.5, 0.35, 2.55], '#c8f4ec')
def lexy_s3_paint(part, face, x, y, W, H, outer):
    if part == 'body': return LX_L
    if part in ('rarm', 'larm'): return LX_L if y < 10 else LX_K
    if part in ('rleg', 'lleg'): return LX_K
    return None
LEXY_S3 = dict(LEXY, paint=lexy_s3_paint, fit=lexy_s3, wing=('angel_small', '#2a4ad0'))
def lexy_s3fused_paint(part, face, x, y, W, H, outer):
    if part == 'body': return '#7a1ea8'
    if part in ('rarm', 'larm'): return '#8a80e0' if y < 10 else LX_K
    return lexy_s3_paint(part, face, x, y, W, H, outer)
LEXY_S3FUSED = dict(LEXY, hair=['#1a0e26', '#3a1658'], eyes='#c82828', paint=lexy_s3fused_paint, fit=lambda f: lexy_s3(f, True), wing=('angel_small', '#5a3ac8'))


# ---- Kyle's clones (the user's picture): him, a little darker; a white jacket (black bands round the arms and cuffs) over a
# black top with the white star emblem, grey zip collar; black shorts, black fingerless gloves, black socks with a grey
# band, black shoes with white soles
KC_SKIN = '#dcae96'
def kyle_clone(f):
    _keep_head(f, NEW.kyle)
    shell(f, 'body', [-4, 11.6, -2], [4, 24, 2], 0.26, '#141317')
    plate(f, 'body', STAR4, 0.0, 20.8, -2.36, 0.42, '#eeeef2')
    f.add('body', [-1.3, 23.4, -2.5], [1.3, 25.2, 2.0], '#a0a2aa', {'front': lambda x, y: '#5a5c64' if abs(x - .5) < .08 else '#a0a2aa'})
    for sx in (1, -1):
        x0, x1 = (1.9, 4.55) if sx > 0 else (-4.55, -1.9)
        f.add('body', [x0, 11.4, -2.6], [x1, 24.4, -2.35], '#eeeef0', {'front': lambda x, y: '#d4d4da' if y < .08 else '#eeeef0'})
    shell(f, 'body', [-4, 11.4, -2], [4, 24.2, 2], 0.45, '#eeeef0', {'front': lambda x, y: None})
    f.both('right_arm', [3.45, 14.0, -2.55], [8.55, 24.4, 2.55], '#eeeef0')
    f.both('right_arm', [3.4, 20.2, -2.6], [8.6, 21.6, 2.6], '#141317')                     # black bands
    f.both('right_arm', [3.4, 14.0, -2.6], [8.6, 15.6, 2.6], '#141317')
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 14.0, 2.5], '#1a1a1e', {'bottom': KC_SKIN})   # fingerless gloves
    f.both('right_leg', [-0.45, 6.4, -2.45], [4.45, 12.3, 2.45], '#121215')                 # shorts
    f.both('right_leg', [-0.34, 1.6, -2.34], [4.34, 5.0, 2.34], '#141417')                  # socks
    f.both('right_leg', [-0.38, 4.0, -2.38], [4.38, 4.6, 2.38], '#8a8c94')
    f.both('right_leg', [-0.42, 0.0, -2.7], [4.42, 1.8, 2.45], '#141417')
    f.both('right_leg', [0.1, 0.0, -3.2], [3.9, 1.0, -2.7], '#141417')
    f.both('right_leg', [-0.5, 0.0, -3.3], [4.5, 0.35, 2.55], '#f2f2f4')
def kyle_clone_paint(part, face, x, y, W, H, outer):
    if part == 'body': return '#141317'
    if part in ('rarm', 'larm'): return '#eeeef0' if y < 8 else ('#1a1a1e' if y >= 10 else None)
    if part in ('rleg', 'lleg'): return '#121215' if y <= 5 else (None if y < 7 else '#141417')
    return None
KYLE_CLONE = dict(KYLE, skin=KC_SKIN, paint=kyle_clone_paint, fit=kyle_clone)


# ====================================================================== story people from the user's pictures (Dec 2026)
# ---- the Tree Demon (one of Duo's Keepers): spiky black hair with green through it, green eyes; a black jacket with red
# stars on the shoulders and red bands round the sleeves, a green shirt with a dark emblem, a black belt with a red G
# buckle, a black pouch with a red tassel; baggy black trousers, white socks, grey shoes
def tree_demon(f):
    TK, TG, TG2 = '#141416', '#1e8a2a', '#2ac83a'
    hair(f, TK, '#1e1e22', back_len=25.0, side_len=25.5,
         locks=fringe_locks(6, 31.8, 7.6, 4.6, 1.8, 0.35) + [([s * 4.5, 30.6, z], [s * 0.6, -0.8, 0.1], 5.0, 1.8) for s in (1, -1) for z in (-2.4, 0.4, 3.0)]
         + [([x, 30.6, 4.7], [x * 0.2, -0.8, 0.6], 5.0, 2.0) for x in (-2.4, 0.0, 2.4)],
         spikes=[([0.6, 33.0, -1.2], [0.6, 1, -0.3], 6.0, 1.6), ([-1.2, 33.0, 0.6], [-0.5, 1, 0.2], 4.4, 1.5), ([2.4, 32.8, 1.2], [0.9, 0.8, 0.2], 4.0, 1.3),
                 ([-2.6, 32.6, -1.6], [-0.9, 0.7, -0.3], 3.6, 1.3)])
    for (x, z, d) in ((0.4, -4.6, [0.1, -1, -0.3]), (-3.4, -3.0, [-0.3, -1, -0.1]), (3.8, -2.6, [0.4, -1, 0]), (0.6, 32.6, None)):
        if d: lock(f, [x, 31.8, z], d, 4.6, 1.8, (TG, TG2, TG), thick=0.9)
    lock(f, [0.6, 33.0, -1.4], [0.5, 1, -0.4], 4.4, 1.2, (TG, TG2, TG), thick=1.0)
    shell(f, 'body', [-4, 11.6, -2], [4, 24, 2], 0.26, TG2, {'front': lambda x, y: '#0e3a14' if abs(x - .5) < .12 and abs(y - .62) < .14 else TG2})
    for sx in (1, -1):
        x0, x1 = (1.9, 4.55) if sx > 0 else (-4.55, -1.9)
        f.add('body', [x0, 11.4, -2.6], [x1, 24.4, -2.35], TK)
        f.add('body', [sx * 3.4 - 0.9, 22.4, -2.7], [sx * 3.4 + 0.9, 24.2, -2.55], '#d81e26', rot=[0, 0, 45], origin=[sx * 3.4, 23.3, -2.6])   # red stars
    shell(f, 'body', [-4, 11.4, -2], [4, 24.2, 2], 0.45, TK, {'front': lambda x, y: None})
    f.add('body', [-1.8, 23.2, -2.55], [1.8, 25.0, 2.2], TK, {'front': lambda x, y: '#d81e26' if x < .25 or x > .75 else TK})       # collar, red inside
    f.add('body', [-4.5, 11.0, -2.6], [4.5, 12.4, 2.6], TK)
    f.add('body', [-0.9, 11.1, -2.78], [0.9, 12.3, -2.58], '#d81e26')                            # the red buckle
    f.add('body', [-4.4, 7.6, -3.0], [-1.6, 11.0, -2.5], TK, {'top': '#2a2a30'})                 # the pouch
    f.add('body', [-3.2, 5.0, -3.1], [-2.8, 7.8, -2.9], '#d81e26')                               # its red tassel
    f.both('right_arm', [3.45, 12.0, -2.55], [8.55, 24.4, 2.55], TK)
    for yy in (14.6, 15.8): f.both('right_arm', [3.4, yy, -2.6], [8.6, yy + 0.6, 2.6], '#d81e26')
    f.both('right_leg', [-0.65, 3.4, -2.65], [4.65, 12.3, 2.65], TK)
    f.both('right_leg', [-0.4, 1.6, -2.4], [4.4, 3.6, 2.4], '#f2f2f4')                           # white socks
    f.both('right_leg', [-0.42, 0.0, -2.7], [4.42, 1.8, 2.45], '#8a8c94')
    f.both('right_leg', [0.1, 0.0, -3.2], [3.9, 1.0, -2.7], '#8a8c94')
    f.both('right_leg', [-0.5, 0.0, -3.3], [4.5, 0.35, 2.55], '#4a4a52')
def tree_demon_paint(part, face, x, y, W, H, outer):
    if part == 'body': return '#2ac83a' if face == 'front' and 2 <= x <= 5 else '#141416'
    if part in ('rarm', 'larm'): return '#141416' if y < 11 else None
    if part in ('rleg', 'lleg'): return '#141416' if y < 8 else ('#f2f2f4' if y < 10 else '#8a8c94')
    return None
TREE_DEMON = dict(skin='#f0d4c8', eyes='#1e8a2a', hair=['#141416', '#1e8a2a'], paint=tree_demon_paint,
                  brow=['.........', 'kkkkkkk..', '.......kk'], eye=['..kkkkkk.', 'kkkkkkkkk', '.wOOooOw.', '.wWOpoOw.', '..wOOOw..', '..kkkkk..', '.........'],
                  mouth=['kkkkkk', 'kWWWWk', 'kkkkkk'], mouth_x=13, mouth_y=24, wing=None, fit=tree_demon)

# ---- Queen Lovery (Kyrie's mother): dark skin, long dark-purple hair with blue flowers, violet eyes; a white off-the-
# shoulder blouse with a frilled neckline and long sleeves, a black corset tied with a white ribbon, a long open white
# overskirt edged in dark green lace, black frilled shorts, black shoes with white laces; dark purple wings
def lovery(f):
    PH1, PH2, PH3 = '#2a0e3a', '#4a1a62', '#6a2a8a'
    hair(f, PH1, PH2, back_len=18, side_len=20,
         locks=fringe_locks(6, 31.6, 7.8, 4.6, 1.9, 0.3) + [([-2.2, 31.6, -4.8], [-0.2, -1, -0.2], 7.0, 2.6)]
         + [([s * 4.6, 30, z], [s * 0.25, -1, 0.1], 11.0, 2.2) for s in (1, -1) for z in (-2.6, 0.0, 2.6)]
         + [([x, 30.5, 4.7], [x * 0.05, -1, 0.15], 13.0, 2.4) for x in (-2.8, 0.0, 2.8)])
    for (x, y, z) in ((-4.7, 30.6, -0.8), (4.7, 31.2, -1.2), (-4.6, 28.6, 0.8)):                 # blue flowers
        f.add('head', [x - 0.8, y - 0.8, z - 0.8], [x + 0.8, y + 0.8, z + 0.8], '#3a8ae8', rot=[0, 45, 45], origin=[x, y, z])
        f.add('head', [x - 0.3, y - 0.3, z - 0.9], [x + 0.3, y + 0.3, z + 0.9], '#bfe0ff')
    W1, W2 = '#eeeaf6', '#d4cfe2'
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.28, W1, {'front': lambda x, y: W1 if y > .25 else W2})
    f.add('body', [-4.4, 21.8, -2.5], [4.4, 22.8, 2.5], '#f8f8fc', {'front': lambda x, y: W2 if int(x * 16) % 2 else '#f8f8fc'})   # the frilled neckline
    f.add('body', [-4.35, 13.6, -2.55], [4.35, 18.4, 2.55], '#1a1a22')                          # the corset
    f.add('body', [-0.5, 16.0, -2.7], [0.5, 18.0, -2.55], '#f4f4f8')                           # ribbon
    for sx in (1, -1):                                                                          # the long open overskirt (back panels swing with the legs)
        f.add('body', [sx * 2.6 - 1.8, 4.0, -2.6], [sx * 2.6 + 1.8, 13.8, 2.7], W1,
              {k: (lambda x, y: '#2a4a3a' if y > .9 else W1) for k in ('front', 'back', 'right', 'left')}, group=('coat_side_r' if sx > 0 else 'coat_side_l', [sx * 2.6, 13.8, 0]))
    f.both('right_arm', [3.45, 12.0, -2.55], [8.55, 22.0, 2.55], W1, {'bottom': W2})
    f.both('right_arm', [3.4, 12.0, -2.6], [8.6, 12.8, 2.6], '#f8f8fc')
    f.both('right_leg', [-0.45, 8.4, -2.45], [4.45, 12.3, 2.45], '#1a1a22')                     # black shorts
    f.both('right_leg', [-0.6, 7.8, -2.6], [4.6, 8.6, 2.6], '#f4f4f8')                          # frill
    f.both('right_leg', [-0.42, 0.0, -2.7], [4.42, 1.8, 2.45], '#16161a', {'front': lambda x, y: '#f4f4f8' if .3 < x < .7 and y > .4 else '#16161a'})
    f.both('right_leg', [0.1, 0.0, -3.2], [3.9, 1.0, -2.7], '#16161a')
    f.both('right_leg', [-0.5, 0.0, -3.3], [4.5, 0.35, 2.55], '#f4f4f8')
def lovery_paint(part, face, x, y, W, H, outer):
    if part == 'body': return '#eeeaf6'
    if part in ('rarm', 'larm'): return '#eeeaf6' if y < 10 else None
    if part in ('rleg', 'lleg'): return '#1a1a22' if y < 3 else (None if y < 10 else '#16161a')
    return None
LOVERY = dict(skin='#8a5644', eyes='#8a4ae8', hair=['#2a0e3a', '#4a1a62'], paint=lovery_paint,
              brow=['.........', '..kkkkk..', '.........'], eye=['..kkkkkk.', 'kkkkkkkkk', '.wOOooOw.', '.wWOpoOw.', '.wOoopOw.', '..wOOOw..', '..kkkkk..'],
              mouth=['.kkkk.'], mouth_x=13, mouth_y=25, wing=('falcon_small', '#4a2a6a'), fit=lovery)

# ---- the Moon Goddess: silver hair going dark at the top, an ahoge, a black crescent-and-star clip, black glasses; a dark
# grey blouse with a black ribbon, a big dark-grey gown with a white band and crystal studs; two great crescent moons
# behind her with silver stars hanging from them
def moon_goddess(f):
    MG1, MG2, MG3 = '#4a4a52', '#9a9aa2', '#d4d4da'
    hair(f, MG1, MG2, back_len=24, side_len=24.5,
         locks=[([x, 31.9, -4.75], [0, -1, -0.12], 3.0, 1.9) for x in (-3.4, -1.7, 0.0, 1.7, 3.4)]
         + [([s * 4.55, 31.0, z], [s * 0.5, -1, 0.1], 6.4, 2.0) for s in (1, -1) for z in (-2.6, 0.4, 3.0)]
         + [([x, 31.0, 4.65], [x * 0.1, -1, 0.1], 7.0, 2.2) for x in (-2.8, 0.0, 2.8)])
    for s_ in (1, -1):
        lock(f, [s_ * 4.0, 30.0, 1.0], [s_ * 1.0, -0.4, 0.0], 3.6, 2.2, (MG2, MG3, MG2), thick=1.4)         # the side bunches
    lock(f, [0.0, 33.0, -0.4], [0, 1, 0.3], 3.0, 0.8, (MG1, MG1, MG1), thick=0.4, taper=(1.0, 1.0))         # ahoge
    f.add('head', [-5.0, 29.6, -2.2], [-4.6, 31.8, 0.0], '#121214')                                       # the crescent clip
    f.add('head', [-5.1, 30.4, -1.6], [-4.9, 31.0, -1.0], '#f4f4f8')
    for sx in (1, -1):                                                                                     # black rectangular glasses
        x0, x1 = (0.5, 3.8) if sx > 0 else (-3.8, -0.5)
        for lo, hi in (([x0, 28.6], [x1, 28.95]), ([x0, 26.4], [x1, 26.75]), ([x0, 26.4], [x0 + 0.32, 28.95]), ([x1 - 0.32, 26.4], [x1, 28.95])):
            f.add('head', [lo[0], lo[1], -4.9], [hi[0], hi[1], -4.7], '#121214', shade=False)
        xa, xb = (3.8, 4.15) if sx > 0 else (-4.15, -3.8)
        f.add('head', [xa, 28.5, -4.8], [xb, 28.85, -1.0], '#121214', shade=False)
    f.add('head', [-0.5, 28.2, -4.9], [0.5, 28.55, -4.7], '#121214', shade=False)
    G1, G2 = '#4a4a50', '#2e2e34'
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.28, G2)
    f.add('body', [-0.9, 21.4, -2.6], [0.9, 23.4, -2.4], '#121214')                                       # the ribbon
    f.both('right_arm', [3.45, 12.0, -2.55], [8.55, 24.4, 2.55], G2, {'bottom': G1})
    f.both('right_arm', [3.3, 12.0, -2.7], [8.7, 13.4, 2.7], G1)                                           # wide cuffs
    gown = lambda x, y: '#f2f2f6' if abs(y - .45) < .04 else (G1 if int(x * 8) % 2 else '#56565e')
    f.add('body', [-6.0, 0.0, -4.2], [6.0, 12.6, 4.2], G1, {k: gown for k in ('front', 'back', 'right', 'left')}, group=('coat_back', [0, 12.6, 0]))   # the gown
    for x in (-4.0, 0.0, 4.0):
        f.add('body', [x - 0.5, 7.0, -4.5], [x + 0.5, 9.0, -4.2], '#c8c8d0', rot=[0, 0, 45], origin=[x, 8.0, -4.35])            # crystal studs
    f.add('body', [-6.2, 0.0, -4.4], [6.2, 0.8, 4.4], '#1e1e22')                                          # the dark frill at the hem
    for sx in (1, -1):                                                                                     # the crescent moons and their stars
        for k in range(9):
            a = math.radians(-70 + k * 17.5)
            cx, cy = sx * (4.0 + 7.0 * math.cos(a)), 16.0 + 9.0 * math.sin(a)
            w = 1.6 - abs(k - 4) * 0.25
            f.add('body', [cx - w / 2, cy - 1.2, 3.0], [cx + w / 2, cy + 1.2, 3.6], '#2a2a30', rot=[0, 0, sx * math.degrees(a)], origin=[cx, cy, 3.3])
        for (dx, dy) in ((10.0, 22.0), (12.0, 15.0), (9.0, 8.0)):
            f.add('body', [sx * dx - 0.8, dy - 0.8, 3.1], [sx * dx + 0.8, dy + 0.8, 3.5], '#d8d8e0', rot=[0, 0, 45], origin=[sx * dx, dy, 3.3])
            f.add('body', [sx * dx - 0.1, dy + 0.8, 3.2], [sx * dx + 0.1, dy + 2.6, 3.4], '#8a8a92')
def moon_goddess_paint(part, face, x, y, W, H, outer):
    if part == 'body': return '#2e2e34'
    if part in ('rarm', 'larm'): return '#2e2e34' if y < 10 else None
    if part in ('rleg', 'lleg'): return '#4a4a50'
    return None
MOON_GODDESS = dict(skin='#f0d2c8', eyes='#4a4a52', hair=['#4a4a52', '#9a9aa2'], paint=moon_goddess_paint,
                    brow=['.........', '..kkkkk..', '.........'], eye=['..kkkkkk.', 'kkkkkkkkk', '.wOOooOw.', '.wWOpoOw.', '.wOoopOw.', '..wOOOw..', '..kkkkk..'],
                    mouth=['..kk..', '.k..k.'], mouth_x=13, mouth_y=25, wing=None, fit=moon_goddess)


# ---- Technica working with Kyle (hunting the Tenjo family): her hair and goggles; Kyle's Government armor - a black top,
# white short sleeves and black shoulder pads, the grey harness and white chest plate, a grey belt; black joggers, black
# sneakers with white laces
def tech_gov(f):
    _keep_head(f, technica)
    for c in kyle_gov_body():
        f.cubes.append(c)
def kyle_gov_body():
    g = Fit(); kyle_gov(g)
    return [c for c in g.cubes if c['bone'].lower() != 'head']
def tech_gov_paint(part, face, x, y, W, H, outer):
    if part in ('rarm', 'larm'): return '#f4f4f6' if y < 5 else None
    return kyle_gov_paint(part, face, x, y, W, H, outer)
TECH_GOV = dict(TECHNICA, paint=tech_gov_paint, fit=tech_gov)

# ---- Hannah ("Gov girl", 3523): a white helmet with a black night-vision mount and a headset (mic at her mouth), long messy
# black hair, gold eyes; a black sleeveless top with yellow stripes at the collar and the yellow Gov emblem, yellow trim at
# the hem; black cargo trousers with yellow pockets, black shoes with yellow; her sword
def hannah(f):
    HK, HY, HW = '#121214', '#e8c418', '#f4f4f6'
    hair(f, HK, '#1c1c20', back_len=20, side_len=22,
         locks=fringe_locks(7, 31.4, 7.8, 5.0, 1.7, 0.4) + [([s * 4.6, 29.6, z], [s * 0.7, -1, 0.1], 7.0, 2.0) for s in (1, -1) for z in (-2.6, 0.0, 2.6)]
         + [([x, 30.0, 4.7], [x * 0.2, -1, 0.3], 10.0, 2.4) for x in (-2.8, 0.0, 2.8)])
    f.add('head', [-4.9, 30.8, -4.9], [4.9, 34.0, 4.9], HW, {'top': '#e8e8ec', 'front': lambda x, y: '#c8c8d0' if y > .8 else HW})   # helmet
    f.add('head', [-5.2, 30.6, -5.2], [5.2, 31.2, 5.2], '#d8d8de')                               # its rim
    for sx in (1, -1):
        f.add('head', [sx * 1.6 - 0.8, 32.0, -6.2], [sx * 1.6 + 0.8, 35.0, -4.8], HK)              # the night-vision mount, up
        f.add('head', [sx * 5.0 - 0.6, 26.4, -1.4], [sx * 5.0 + 0.6, 29.6, 1.4], HW)               # headset
    f.add('head', [-0.6, 32.2, -6.0], [0.6, 33.0, -5.0], '#3a3a40')
    f.add('head', [-4.6, 25.4, -4.9], [-0.6, 25.7, -4.7], '#3a3a40', shade=False)               # mic boom
    f.add('head', [-0.9, 25.2, -5.0], [0.1, 25.9, -4.7], HK)
    shell(f, 'body', [-4, 11.6, -2], [4, 24, 2], 0.26, '#1e1e22', {'front': lambda x, y: HY if (abs(x - .5) < .14 and y > .82) or y < .05 else '#1e1e22'})
    plate(f, 'body', STAR4, 0.6, 20.0, -2.36, 0.36, HY)
    f.add('body', [-4.4, 11.2, -2.5], [4.4, 12.4, 2.5], '#3a3a40')                               # belt
    f.add('body', [-4.6, 10.4, -2.7], [-1.6, 11.6, -2.45], HY)                                   # yellow hem flap
    f.both('right_leg', [-0.55, 1.4, -2.55], [4.55, 12.3, 2.55], HK)
    f.both('right_leg', [-0.7, 6.2, -2.0], [-0.4, 9.0, 1.0], HY)                                 # yellow pockets
    f.add('right_leg', [0.6, 5.0, -2.7], [3.4, 7.4, -2.5], HY)
    f.both('right_leg', [-0.42, 0.0, -2.7], [4.42, 1.8, 2.45], HK, {'front': lambda x, y: HY if .3 < y < .6 else HK})
    f.both('right_leg', [-0.5, 0.0, -3.3], [4.5, 0.35, 2.55], HY)
    f.add('body', [3.8, 4.0, -3.0], [4.4, 16.0, -2.6], '#6a6c74', rot=[0, 0, -25], origin=[4.1, 12, -2.8])   # her sword, at her side
    f.add('body', [3.2, 14.8, -3.1], [5.0, 15.4, -2.5], HK, rot=[0, 0, -25], origin=[4.1, 12, -2.8])
def hannah_paint(part, face, x, y, W, H, outer):
    if part == 'body': return '#1e1e22'
    if part in ('rarm', 'larm'): return None
    if part in ('rleg', 'lleg'): return '#121214'
    return None
HANNAH = dict(skin='#f0d4c8', eyes='#c8a818', hair=['#121214', '#1c1c20'], paint=hannah_paint,
              brow=['.........', '..kkkkk..', '.........'], eye=['..kkkkkk.', 'kkkkkkkkk', '.wOOooOw.', '.wWOpoOw.', '.wOoopOw.', '..wOOOw..', '..kkkkk..'],
              mouth=['k.kk.k', '.k..k.'], mouth_x=13, mouth_y=25, wing=None, fit=hannah)


# ---- Barry, when he was human: messy dark-brown hair, green eyes, dark skin; a grey tank top over dark sleeves, black
# wristbands, a black sash tied in a knot at his waist, black rolled capris, black sandals with white straps
def barry(f):
    BH1, BH2 = '#3e3238', '#56464c'
    hair(f, BH2, BH1, back_len=25.5, side_len=26.0,
         locks=fringe_locks(6, 31.6, 7.8, 5.0, 1.9, 0.5) + [([-1.0, 31.8, -4.8], [-0.3, -1, -0.3], 5.2, 2.2)]
         + [([s * 4.5, 30.6, z], [s * 0.9, -0.6, 0.1], 5.4, 1.9) for s in (1, -1) for z in (-2.4, 0.4, 3.0)]
         + [([x, 30.6, 4.7], [x * 0.25, -0.7, 0.6], 5.4, 2.0) for x in (-2.6, 0.0, 2.6)])
    shell(f, 'body', [-4, 11.6, -2], [4, 24, 2], 0.26, '#6a6c74', {'front': lambda x, y: '#26242a' if y > .9 and abs(x - .5) < .2 else '#6a6c74'})
    f.both('right_arm', [3.62, 19.2, -2.42], [8.42, 24.42, 2.42], '#2e2a30')                    # dark sleeves
    f.both('right_arm', [3.45, 13.4, -2.55], [8.55, 14.8, 2.55], '#141416')                     # wristbands
    f.add('body', [-4.45, 10.8, -2.55], [4.45, 13.0, 2.55], '#141416')                          # the sash
    f.add('body', [-1.0, 10.6, -3.0], [1.0, 12.8, -2.55], '#1e1e22')                            # its knot
    for sx in (1, -1):
        f.add('body', [sx * 0.9 - 0.6, 6.0, -3.0], [sx * 0.9 + 0.6, 11.0, -2.75], '#141416', rot=[0, 0, sx * 12], origin=[sx * 0.9, 11, -2.9])   # the ends
    f.both('right_leg', [-0.6, 4.6, -2.6], [4.6, 12.3, 2.6], '#1a1a1e')
    f.both('right_leg', [-0.7, 4.2, -2.7], [4.7, 5.2, 2.7], '#121214')
    f.both('right_leg', [-0.3, 0.0, -2.6], [4.3, 0.9, 2.35], '#121214')                          # sandals
    for yy in (0.8, 1.6): f.both('right_leg', [-0.36, yy, -2.5], [4.36, yy + 0.35, 2.36], '#f0f0f2')
def barry_paint(part, face, x, y, W, H, outer):
    if part == 'body': return '#6a6c74'
    if part in ('rarm', 'larm'): return '#2e2a30' if y < 5 else None
    if part in ('rleg', 'lleg'): return '#1a1a1e' if y < 7 else None
    return None
BARRY = dict(skin='#8a5a40', eyes='#2a8a3a', hair=['#3e3238', '#56464c'], paint=barry_paint,
             brow=['.........', 'kkkkkkk..', '.......k.'], eye=['..kkkkkk.', 'kkkkkkkkk', '.wOOooOw.', '.wWOpoOw.', '.wOoopOw.', '..wOOOw..', '..kkkkk..'],
             mouth=['..kk..', '.k..k.'], mouth_x=13, mouth_y=25, wing=None, fit=barry)


# ====================================================================== the Royal Skylanders (playable, Dec 2026)
sys.path.insert(0, '/home/claude/xeno-warriors-mod/tools/xw/npcs')
import story_people as SPP
# ---- Queen Sainea ("Majesty of Elegance"): her story look (story_people.py), with her Skylander wings (dark red)
SAINEA = dict(SPP.SPECS['sainea']); SAINEA.pop('name', None); SAINEA['wing'] = ('falcon_small', ('#5a0e0c', '#8a1812'))

# ---- Queen Koixea ("Majesty of Strength", Ranrea's mother; the user's picture): long hair black at the top running to
# royal blue, two long braids, a black spiked crown set with blue gems, a little white star clip, blue eyes, fangs; a royal-
# blue long coat over a black dress, black shorts with a blue frilled garter, black laced boots with blue laces; blue wings
# with coral-red tips
KX_B1, KX_B2, KX_B3, KX_K = '#1e2a8a', '#2e4ad8', '#5a78f0', '#121218'
def koixea(f):
    hair(f, KX_K, KX_B1, back_len=17, side_len=19,
         locks=fringe_locks(6, 31.6, 7.6, 4.6, 1.9, 0.3) + [([2.2, 31.6, -4.8], [0.3, -1, -0.2], 6.0, 2.4)]
         + [([s * 4.6, 30.4, z], [s * 0.2, -1, 0.1], 10.0, 2.2) for s in (1, -1) for z in (-1.6, 1.4)]
         + [([x, 30.6, 4.7], [x * 0.05, -1, 0.15], 14.0, 2.4) for x in (-2.8, 0.0, 2.8)])
    for sx in (1, -1):                                                                       # the two long braids
        for k in range(7):
            y = 28.0 - k * 2.0
            f.add('head', [sx * 4.8 - 1.0, y - 1.0, -2.6], [sx * 4.8 + 1.0, y + 1.0, -0.6], KX_B2 if k % 2 else KX_B1, rot=[0, 0, 45 * (1 if k % 2 else 0)], origin=[sx * 4.8, y, -1.6])
        f.add('head', [sx * 4.8 - 0.7, 13.0, -2.3], [sx * 4.8 + 0.7, 14.4, -0.9], KX_K)
    # the black crown, spiked, with blue gems on the points
    f.add('head', [-4.0, 32.6, -3.6], [4.0, 33.8, 2.0], KX_K)
    for k, x in enumerate((-3.2, -1.6, 0.0, 1.6, 3.2)):
        h = 2.6 if k == 2 else 1.8
        f.add('head', [x - 0.45, 33.6, -3.4], [x + 0.45, 33.6 + h, -2.6], KX_K)
        f.add('head', [x - 0.4, 33.6 + h, -3.2], [x + 0.4, 34.4 + h, -2.8], KX_B3, rot=[0, 0, 45], origin=[x, 34.0 + h, -3.0])
    f.add('head', [3.3, 30.0, -4.95], [4.1, 30.8, -4.8], '#f4f4fa')                          # star clip
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.28, KX_K, {'front': lambda x, y: '#f2d0c0' if y > .85 and .3 < x < .7 else KX_K})
    for sx in (1, -1):                                                                       # the long blue coat (open), its back flaps swing with the legs
        x0, x1 = (1.8, 4.55) if sx > 0 else (-4.55, -1.8)
        f.add('body', [x0, 12.0, -2.6], [x1, 24.4, -2.35], KX_B2, {'front': lambda x, y: KX_B1 if (x < .15 if sx > 0 else x > .85) else KX_B2})
        f.add('body', [sx * 2.6 - 1.9, 3.6, -2.6], [sx * 2.6 + 1.9, 12.2, 2.75], KX_B2,
              {k: (lambda x, y: KX_B1 if y > .88 else KX_B2) for k in ('front', 'back', 'right', 'left')}, group=('coat_side_r' if sx > 0 else 'coat_side_l', [sx * 2.6, 12.2, 0]))
    shell(f, 'body', [-4, 12.0, -2], [4, 24.2, 2], 0.45, KX_B2, {'front': lambda x, y: None})
    f.add('body', [-4.45, 12.4, -2.55], [4.45, 13.4, 2.55], KX_K)                            # sash
    f.both('right_arm', [3.45, 12.4, -2.55], [8.55, 24.4, 2.55], KX_B2, {'bottom': KX_B1})
    f.both('right_arm', [3.4, 12.4, -2.6], [8.6, 13.6, 2.6], KX_B3)                           # cuffs
    f.both('right_leg', [-0.4, 9.6, -2.4], [4.4, 12.3, 2.4], KX_K)                            # black shorts
    f.add('left_leg', [-4.55, 8.6, -2.55], [0.55, 9.6, 2.55], KX_B3)                          # blue frilled garter
    f.both('right_leg', [-0.42, 0.0, -2.7], [4.42, 4.6, 2.45], KX_K, {'top': KX_K})           # laced boots
    for yy in (0.9, 1.9, 2.9, 3.9): f.both('right_leg', [1.1, yy, -2.82], [2.9, yy + 0.35, -2.68], KX_B3)
    f.both('right_leg', [0.1, 0.0, -3.2], [3.9, 1.2, -2.7], KX_K)
    f.both('right_leg', [-0.5, 0.0, -3.3], [4.5, 0.35, 2.55], '#2a2a30')
def koixea_paint(part, face, x, y, W, H, outer):
    if part == 'body': return KX_K
    if part in ('rarm', 'larm'): return KX_B2 if y < 11 else None
    if part in ('rleg', 'lleg'): return KX_K if y < 3 or y >= 7 else None
    return None
def koixea_blush(px, cm, dark):
    for x in (5, 6, 25, 26): px[x, 21] = (232, 130, 140, 255)
KOIXEA = dict(skin='#d8a08a', eyes='#2e6ad8', hair=[KX_K, KX_B1], paint=koixea_paint,
              brow=['.........', '..kkkkkk.', 'kk.......'],
              eye=['..kkkkkk.', 'kkkkkkkkk', '.wOOooOw.', '.wWOpoOw.', '.wOoopOw.', '..wOOOw..', '..kkkkk..'],
              mouth=['kkkkkk', 'kW..Wk', '.krrk.'], mouth_x=13, mouth_y=24, face_extra=[koixea_blush],
              wing=('falcon_small', ('#2e4ad8', '#e0605a')), fit=koixea)

# ---- Demon Barry (the user's picture): Barry turned demon - red horns, a black band slanting over one eye, red eyes; a black
# high-collared zip top with a green zip line and green trim, green wristbands, the black sash, dark baggy capris, black
# leg wraps, sandals with white straps; small dark demon wings (his twin daggers are his skills)
def demon_barry(f):
    barry(f)
    f.cubes[:] = [c for c in f.cubes if c['bone'].lower() == 'head' or c['bone'].lower() in ('right_leg', 'left_leg')]
    for sx in (1, -1):                                                                       # red horns
        lock(f, [sx * 2.2, 32.6, -1.6], [sx * 0.2, 1, 0.1], 5.4, 1.7, ('#c81a20', '#e8282e', '#8a1014'), thick=1.5, taper=(0.75, 0.15))
    f.add('head', [-4.9, 26.4, -4.95], [4.9, 28.2, -4.7], '#0e0e16', rot=[0, 0, -28], origin=[0, 28.0, -4.8])   # the band over his eye
    f.add('head', [-4.75, 30.2, -4.75], [4.75, 31.0, 4.75], '#0e0e16')
    BK, GN = '#16161a', '#2a8a3a'
    shell(f, 'body', [-4, 11.6, -2], [4, 24, 2], 0.28, BK, {'front': lambda x, y: GN if abs(x - .5) < .05 else BK})
    f.add('body', [-2.0, 23.0, -2.55], [2.0, 25.4, 2.2], BK, {'front': lambda x, y: GN if abs(x - .5) < .08 else BK})   # high collar
    f.add('body', [-4.45, 13.0, -2.55], [4.45, 13.6, 2.55], GN)                              # green trim at the hem
    f.add('body', [-4.45, 10.8, -2.55], [4.45, 13.0, 2.55], '#0e0e12')                        # the sash
    f.add('body', [-1.0, 10.6, -3.0], [1.0, 12.8, -2.55], '#1a1a20')
    for sx in (1, -1):
        f.add('body', [sx * 0.9 - 0.6, 6.0, -3.0], [sx * 0.9 + 0.6, 11.0, -2.75], '#0e0e12', rot=[0, 0, sx * 12], origin=[sx * 0.9, 11, -2.9])
    f.both('right_arm', [3.62, 18.8, -2.42], [8.42, 24.42, 2.42], '#2a2630')                 # dark sheer sleeves
    f.both('right_arm', [3.45, 14.6, -2.55], [8.55, 16.0, 2.55], GN)                          # green wristbands
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 14.6, 2.5], BK, {'bottom': '#8a5a40'})        # fingerless gloves
    f.both('right_leg', [-0.34, 1.0, -2.34], [4.34, 4.8, 2.34], '#0e0e12')                    # leg wraps
DEMON_BARRY = dict(BARRY, eyes='#d81e26', paint=lambda part, face, x, y, W, H, o: ('#16161a' if part == 'body' else barry_paint(part, face, x, y, W, H, o)),
                   brow=['.........', 'kkkkkkk..', '.......k.'], wing=('bat_small', '#2a2228'), fit=demon_barry)

CHARS = {'sainea': SAINEA, 'koixea': KOIXEA, 'demon_barry': DEMON_BARRY, 'barry': BARRY, 'technica_gov': TECH_GOV, 'hannah': HANNAH, 'tree_demon': TREE_DEMON, 'lovery': LOVERY, 'moon_goddess': MOON_GODDESS, 'kyle_clone': KYLE_CLONE, 'lexy_s3': LEXY_S3, 'lexy_s3fused': LEXY_S3FUSED, 'stevie_s3': STEVIE_S3, 'garry_s3': GARRY_S3, 'max_gov': MAX_GOV, 'kyle_gov': KYLE_GOV, 'zane_s3': ZANE_S3, 'technica_s2kyle': TECH_CONTROLLED, 'zane_school': ZANE_SCHOOL, 'max_s3': MAX_S3, 'sam_s3': SAM_S3, 'logan': LOGAN, 'kill': KILL, 'keita': KEITA, 'max_royal': MAX_ROYAL, 'sam_royal': SAM_ROYAL, 'zane': ZANE, 'yuri': YURI, 'yuri_c1pjs': YURI_PJS, 'kyrie': KYRIE, 'kyrie_s2': KYRIE_S2, 'lexy': LEXY, 'lexy_s2': LEXY_S2, 'max': MAX, 'sam': SAM, 'aioni': AIONI, 'technica': TECHNICA, 'stevie': STEVIE, 'garry': GARRY,
         'senju': SENJU, 'ava': AVA, 'ava_demon': AVA_DEMON, 'persephone': PERSEPHONE, 'persephone_demon': PERSEPHONE_DEMON,
         'kyle': KYLE, 'zack': ZACK, 'kaitlyn': KAITLYN, 'chase': CHASE,
         'chase_cap': CHASE_CAP, 'fox_girl': FOX_GIRL, 'fox_girl_sakura': FOX_GIRL_SAKURA, 'athrea': ATHREA, 'ranrea': RANREA, 'ava_casual': AVA_CASUAL, 'persephone_casual': PERSEPHONE_CASUAL}

# ---------------------------------------------------------------------- building
def face(spec, **kw):
    s = dict(spec); s.update(kw)
    red = 'r' in ''.join(s.get('mouth', [])) or 'R' in ''.join(s.get('mouth', []))
    mouth = s.get('mouth', [])
    s['mouth'] = [row.replace('r', 'k').replace('R', 'k') for row in mouth]
    im = face_img(s)
    if red:
        px = im.load()
        for j, row in enumerate(mouth):
            for i, ch in enumerate(row):
                if ch == 'r': px[s.get('mouth_x', 12) + i, s.get('mouth_y', 24) + j] = (196, 30, 44, 255)
                if ch == 'R': px[s.get('mouth_x', 12) + i, s.get('mouth_y', 24) + j] = (236, 80, 90, 255)
    return im

def wings(style, colour, atlas):
    """Merge a wing style's cubes in (UVs at the atlas top), recoloured from its light greys to `colour`."""
    wj = json.load(open(RES + f'models/detail/npc/wing_{style}.json'))
    wt = Image.open(RES + f'textures/entity/npc/wing_{style}_details.png').convert('RGBA')
    two = isinstance(colour, (tuple, list))                     # (base, tips): the lightest feathers take the second colour
    tgt = C(colour[0] if two else colour); tip = C(colour[1]) if two else None; src = wt.load(); dst = atlas.load()
    for y in range(wt.height):
        for x in range(wt.width):
            p = src[x, y]
            if p[3] == 0: continue
            l = (p[0] + p[1] + p[2]) / 3 / 235.0
            dst[x, y] = tuple(max(0, min(255, int(c * (0.45 + 0.75 * l)))) for c in tgt) + (255,)
    if two:                                                     # the long flight feathers (thin and long) in the second colour
        def walk(n, out=False):
            for c in n.get('cubes', []):
                W_, H_, D_ = c['size']
                if D_ < 0.7 and W_ >= 6.0 and out:                  # (the outer ones: their feathers fan out from far along the arm)
                    u, v = c['uv']
                    for yy in range(v, v + math.ceil(D_ + H_) + 1):
                        for xx in range(u, u + 2 * math.ceil(D_ + W_) + 1):
                            if 0 <= xx < wt.width and 0 <= yy < wt.height:
                                p = src[xx, yy]
                                if p[3]: l = (p[0] + p[1] + p[2]) / 3 / 235.0; dst[xx, yy] = tuple(max(0, min(255, int(c_ * (0.45 + 0.75 * l)))) for c_ in tip) + (255,)
            for ch in n.get('children', []): walk(ch, abs(ch.get('pivot', [0, 0, 0])[0]) > 5.5)
        for c in wj['bones']['body']['children']:
            if c.get('name') in ('right_wing', 'left_wing'): walk(c)
    return [c for c in wj['bones']['body']['children'] if c.get('name') in ('right_wing', 'left_wing')]

def wing_rows(style):
    wj = json.load(open(RES + f'models/detail/npc/wing_{style}.json')); m = [0]
    def w(n):
        for c in n.get('cubes', []): W, H, D = c['size']; m[0] = max(m[0], c['uv'][1] + math.ceil(D + H) + 1)
        for ch in n.get('children', []): w(ch)
    for c in wj['bones']['body']['children']: w(c)
    return m[0] + 1

def make(key):
    spec = CHARS[key]
    fit = Fit(); spec['fit'](fit)
    atlas = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    if spec.get('wing'):
        style, col = spec['wing']
        pack(fit, atlas, region=(0, wing_rows(style), 256, 256))
        w = wings(style, col, atlas)
    else:
        pack(fit, atlas, region=(0, 0, 256, 256)); w = []
    skin = paint_skin(spec)
    return fit, atlas, skin, w

def export(key, path):
    fit, atlas, skin, w = make(key)
    mj = npcs.export(fit, path)
    mj['bones']['body']['children'] = [c for c in mj['bones']['body']['children'] if c.get('name') not in ('right_wing', 'left_wing')] + w
    json.dump(mj, open(path, 'w'), separators=(',', ':'))
    return mj, fit, atlas, skin

if __name__ == '__main__':
    tiles = []
    for key in (sys.argv[1:] or CHARS):
        mj, fit, atlas, skin = export(key, f'/tmp/sp_{key}.json')
        fc = face(CHARS[key])
        tiles.append(U.preview(mj, skin, atlas, fc, yaws=(25, 0, 200), scale=8, wide=44, tall=46, top=12))
        print(key, len(fit.cubes))
    w = max(t.width for t in tiles); h = sum(t.height for t in tiles)
    S = Image.new('RGB', (w, h), (30, 32, 40)); y = 0
    for t in tiles: S.paste(t, (0, y)); y += t.height
    S.save('/tmp/sp_preview.png'); print(S.size)
