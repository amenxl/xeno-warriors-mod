"""Sky Patrol Recarnet's people and the extra Season 2 episodes' (from the user's pictures, Dec 2026): the News Girl,
Ongaku, the SkyHigh students, Tatsu, Peri, Natturo, Cindy, King Arling, Maddie as a royal guard (Year 90) and the
Government recruiter 3602. Skins, 3D details (with their own wings), HD faces.
Run: python3 spr_people.py [keys...]  (then story_portraits.py, tools/xw/cel/make_cel_npc.py and female/slim.py)."""
import sys, json, math, os
sys.path.insert(0, '/home/claude/xw/npcs'); sys.path.insert(0, '/home/claude/xw/outfits'); sys.path.insert(0, '/home/claude/xw/detail'); sys.path.insert(0, '/home/claude/xw/ultima')
import npcs, core
from npcs import Fit, pack, shell, pants, shoes, tee, paint_skin, face_img, export, hair, fringe_locks, crown_spikes, clothes, Adapter, TEX, MOD, RES, C
from PIL import Image, ImageDraw
import ultima as U

def lock(f, bone, root, d, ln, w, thick, cols, taper=(0.62, 0.3), tip=(0.38, 0.22), wide='x'):
    core.lock(Adapter(f), bone, root, d, ln, w, thick, cols, wide=wide, taper=taper, tip_len=tip)

def twintail(f, side, col, col2, y=31.0, ln=11.0, w=2.6, bow=None, wavy=False):
    """A twin tail from the side of the head (side 1 = the model's right), hanging down and out, a bow on its root."""
    x = side * 5.0
    z = 3.4                                                                          # (behind the shoulders: the arms are in the way at the sides)
    o = [x, y, z]
    rot = [-8, 0, side * 14]
    seg = ln / 3
    for i, (c, ww) in enumerate(((col, w), (col2 if wavy else col, w * 0.95), (col2, w * 0.75))):
        f.add('head', [x - ww / 2 + side * (0.6 if wavy and i == 1 else 0), y - seg * (i + 1), z - ww / 2], [x + ww / 2 + side * (0.6 if wavy and i == 1 else 0), y - seg * i, z + ww / 2], c, rot=rot, origin=o)
    if bow:
        f.add('head', [x - 1.4, y - 0.4, z - 1.2], [x + 1.4, y + 1.6, z + 0.8], bow, rot=[0, 0, side * 20], origin=o)

SPECS = {}
# wings: ('feather', colour) recolours Rhalix's feathered wings; ('style', model, colour) a wing style's model recoloured;
# ('copy', model) a wing model as it is.

# ================================================================== the News Girl (reports the news after Ultima's fall)
# tan, brown eyes; dark hair fading to brown, curly bunches at the sides; a blue headset with a mic; black tee under a
# blue-purple jacket with rolled sleeves; dark grey jeans; blue trainers
NG_J, NG_J2 = '#5a5ae6', '#4444c4'
SPECS['news_girl'] = dict(name='News Girl', skin='#b8805c', eyes='#5a3a1c', hair=['#5a3020', '#1a1418'], girl=True,
    paint=clothes('#1c1c22', 4, '#3a3a42', 12, '#2a3ab4', 2, extra=lambda part, face, x, y, W, H, o:
        (NG_J if part in ('rarm', 'larm') and y < 6 else None) if part in ('rarm', 'larm') else
        ((NG_J if (face == 'front' and (x < 2 or x > 5)) or face in ('right', 'left', 'back') else None) if part == 'body' and y < 10 else
         ('#2a3ab4' if part == 'body' and y == 10 else None))),
    mouth=['k..k', '.kk.'], mouth_x=14, mouth_y=24)
def ng_fit(f):
    hair(f, '#1a1418', '#5a3020', back_len=25, side_len=26, locks=fringe_locks(5, 31.6, 7.5, 3.0, 1.7, 0.3)
         + [([s * 4.7, 29.0, z], [s * 0.5, -1, 0.1], 5.0, 2.4) for s in (1, -1) for z in (-1.0, 1.6)])
    for s in (1, -1):                                                                  # the curly brown bunches
        lock(f, 'head', [s * 5.0, 27.5, 0.4], [s * 0.7, -1, 0.2], 4.2, 2.8, 2.6, ('#6a3a22', '#7a4426', '#5a3020'), taper=(0.9, 0.7))
    f.add('head', [-4.9, 31.6, -1.0], [4.9, 32.5, 0.2], '#3a8ae0')                    # the headset band
    f.add('head', [4.6, 27.6, -1.6], [5.4, 30.4, 0.8], '#2a6ac8')                     # earpiece
    f.add('head', [-5.4, 27.6, -1.6], [-4.6, 30.4, 0.8], '#2a6ac8')
    f.add('head', [-4.6, 26.4, -4.8], [-2.2, 26.8, -4.4], '#1c1c22')                  # the mic arm
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.26, '#1c1c22')
    jac = lambda x, y: '#1c1c22' if .3 < x < .7 else NG_J
    shell(f, 'body', [-4, 12.6, -2], [4, 24, 2], 0.42, NG_J, {'front': jac})
    f.add('body', [-4.5, 12.2, -2.5], [4.5, 13.0, 2.5], '#2a3ab4')                    # blue belt
    f.both('right_arm', [3.5, 18.6, -2.5], [8.5, 24.5, 2.5], NG_J)
    f.both('right_arm', [3.4, 18.0, -2.6], [8.6, 19.2, 2.6], NG_J2)                   # rolled-up cuffs
    pants(f, '#3a3a42', 1.8); shoes(f, '#2a3ab4', '#1a1a2a', 2.2)
SPECS['news_girl']['fit'] = ng_fit

# ================================================================== Ongaku (Rhalix's adopted daughter)
# tan, blue-grey eyes; black hair fading to grey in two big wavy twin tails, blue bows; grey headphones; a grey hoodie,
# black trousers with grey bands, black boots; small dark wings
OG_G, OG_G2 = '#6a6a70', '#4a4a50'
SPECS['ongaku'] = dict(name='Ongaku', skin='#c48c62', eyes='#5a6a9a', hair=['#8a8a92', '#18181c'], girl=True,
    paint=clothes(OG_G, 12, '#1e1e22', 12, '#141416', 3, extra=lambda part, face, x, y, W, H, o:
        ('#9a9aa0' if part in ('rleg', 'lleg') and y in (4, 8) else None)),
    mouth=['.kk.'], mouth_x=14, mouth_y=24, wings=('style', 'wing_falcon_small', '#3a3a42'))
def og_fit(f):
    hair(f, '#18181c', '#2a2a30', back_len=24, side_len=26, locks=fringe_locks(6, 31.6, 7.8, 3.2, 1.6, 0.35))
    for s in (1, -1):
        twintail(f, s, '#3a3a40', '#9a9aa2', ln=12.0, w=3.0, bow='#3a8ae0', wavy=True)
    for s in (1, -1):                                                                  # headphones
        f.add('head', [s * 4.7 - 0.7, 27.4, -1.6], [s * 4.7 + 0.7, 30.6, 1.0], '#7a7a82')
    f.add('head', [-5.0, 32.5, -0.8], [5.0, 33.3, 0.2], '#7a7a82')
    hood = lambda x, y: '#8a8a90' if .44 < x < .56 and y > .5 else OG_G
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.34, OG_G, {'front': hood})
    f.add('body', [-3.4, 23.4, 1.8], [3.4, 25.0, 3.2], OG_G2)                          # the hood, down
    f.both('right_arm', [3.55, 12.5, -2.45], [8.45, 24.45, 2.45], OG_G)
    pants(f, '#1e1e22', 3.6, '#8a8a90'); shoes(f, '#141416', '#0a0a0c', 3.6)
SPECS['ongaku']['fit'] = og_fit

# ================================================================== Student 1 (Earth) - a SkyHigh student
# dark skin, green eyes; messy black hair; a bright green wrap top with a grey sash, grey cuffs; grey trousers with
# black bands; green trainers; bright green wings
S1_G = '#3ed43a'
SPECS['student1'] = dict(name='Student 1', skin='#7a4a30', eyes='#2aa83a', hair=['#141416', '#1e1e22'],
    paint=clothes(S1_G, 4, '#5a5a62', 12, S1_G, 3), mouth=['.kkk.'], mouth_x=13, mouth_y=24, wings=('feather', '#3ed43a'))
def s1_fit(f):
    hair(f, '#1e1e22', '#141416', back_len=25, side_len=26, spikes=crown_spikes(8, 2.4, 1.6, seed=61),
         locks=fringe_locks(6, 31.6, 8.0, 3.0, 1.7, 0.35) + [([s * 4.7, 30.0, z], [s * 0.6, -1, 0.1], 4.0, 1.8) for s in (1, -1) for z in (-2.0, 1.0)])
    wrap = lambda x, y: '#2aa828' if abs((x - .5) - (y - .5) * .6) < .06 else S1_G
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.3, S1_G, {'front': wrap})
    f.add('body', [-4.5, 13.0, -2.5], [4.5, 14.6, 2.5], '#9a9aa2', {'front': lambda x, y: '#e8e8ee' if .4 < x < .6 else '#9a9aa2'})   # the sash, a knot
    f.both('right_arm', [3.6, 19.6, -2.4], [8.4, 24.4, 2.4], S1_G)
    f.both('right_arm', [3.5, 13.0, -2.5], [8.5, 14.2, 2.5], '#9a9aa2')
    pants(f, '#5a5a62', 3.4, '#1e1e22'); shoes(f, S1_G, '#1e1e22', 3.0)
SPECS['student1']['fit'] = s1_fit

# ================================================================== Student 2 (Fire) - a SkyHigh student
# pale, red eyes, a fang; long bright yellow hair with two big locks swept up like horns, a blue headband; a yellow
# turtleneck tee with a black triangle; black shorts with grey cuffs; white trainers
S2_Y, S2_Y2 = '#e6f020', '#b8c018'
SPECS['student2'] = dict(name='Student 2', skin='#f2e8e4', eyes='#d86a6a', hair=[S2_Y, S2_Y2],
    paint=clothes(S2_Y, 4, '#16161c', 6, '#eeeef2', 2, extra=lambda part, face, x, y, W, H, o:
        ('#16161c' if part == 'body' and face == 'front' and 3 <= x <= 4 and 3 <= y <= 5 else None)),
    mouth=['.kkk', '..W.'], mouth_x=14, mouth_y=24)
def s2_fit(f):
    hair(f, S2_Y, S2_Y2, back_len=18, side_len=20, locks=fringe_locks(5, 31.6, 8.0, 3.0, 1.8, 0.4)
         + [([s * 4.7, 30.5, z], [s * 0.4, -1, 0.2], 9.0, 2.4) for s in (1, -1) for z in (-1.6, 1.4)]
         + [([x, 30.0, 4.7], [x * 0.08, -1, 0.3], 11.0, 2.8) for x in (-2.4, 0, 2.4)])
    for s in (1, -1):                                                                  # the two "horn" locks, swept up and out
        lock(f, 'head', [s * 3.8, 32.6, 1.5], [s * 0.6, 1, 0.5], 7.0, 2.6, 2.2, (S2_Y, S2_Y, S2_Y2), taper=(0.6, 0.25))
    f.add('head', [-4.8, 31.0, -4.8], [4.8, 31.9, 4.8], '#4a8ad8')                    # the blue headband
    tri = lambda x, y: '#16161c' if (y > .3 and y < .62 and abs(x - .5) < (y - .3) * .9) else S2_Y
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.3, S2_Y, {'front': tri})
    f.add('body', [-2.6, 23.6, -2.6], [2.6, 25.0, 2.6], S2_Y2)                          # turtleneck
    f.both('right_arm', [3.6, 20.4, -2.4], [8.4, 24.4, 2.4], S2_Y)
    f.both('right_arm', [3.5, 20.0, -2.5], [8.5, 20.8, 2.5], '#16161c')
    pants(f, '#16161c', 6.4, '#5a5a66'); shoes(f, '#eeeef2', '#b8b8c4', 2.4)
SPECS['student2']['fit'] = s2_fit

# ================================================================== Tatsu (ex-thief, Sintrie's old crew; a sword)
# very pale, red eyes; wild spiky black hair; a red jacket open over a black shirt, dark cuffs; black ripped jeans
# (white rips); red shoes; red bat wings
TS_R, TS_R2 = '#e02828', '#a81c1c'
SPECS['tatsu'] = dict(name='Tatsu', skin='#f4eeee', eyes='#b01c1c', hair=['#121214', '#1a1a1e'],
    paint=clothes(TS_R, 12, '#121216', 12, TS_R, 2), brow=['.kkkkk...', 'kk.......'], mouth=['.k.'], mouth_x=15, mouth_y=24,
    wings=('style', 'wing_bat', TS_R))
def ts_fit(f):
    hair(f, '#1a1a1e', '#121214', back_len=24, side_len=25, spikes=crown_spikes(11, 3.4, 1.6, seed=71),
         locks=fringe_locks(7, 31.6, 8.2, 3.4, 1.6, 0.45) + [([s * 4.7, 30.0, z], [s * 0.7, -0.8, 0.1], 5.0, 1.8) for s in (1, -1) for z in (-2.4, 0.4, 2.8)]
         + [([x, 29.0, 4.7], [x * 0.1, -1, 0.5], 6.0, 2.0) for x in (-2.6, 0, 2.6)])
    jac = lambda x, y: '#121216' if .3 < x < .7 else TS_R
    shell(f, 'body', [-4, 11.6, -2], [4, 24, 2], 0.4, TS_R, {'front': jac})
    f.add('body', [-1.0, 11.6, -2.5], [-0.6, 24.0, -2.3], TS_R2); f.add('body', [0.6, 11.6, -2.5], [1.0, 24.0, -2.3], TS_R2)
    f.both('right_arm', [3.5, 12.6, -2.5], [8.5, 24.5, 2.5], TS_R)
    f.both('right_arm', [3.4, 12.2, -2.6], [8.6, 13.4, 2.6], '#121216')
    rips = lambda x, y: '#f2f2f2' if (int(x * 5) + int(y * 7)) % 4 == 0 and .15 < y < .9 else '#121216'
    pants(f, '#121216', 1.8)
    f.both('right_leg', [-0.36, 2.0, -2.62], [4.36, 11.8, -2.5], '#121216', {'front': rips})
    shoes(f, TS_R, '#2a0a0a', 2.0)
SPECS['tatsu']['fit'] = ts_fit

# ================================================================== Peri (ex-thief, fast talker, tea)
# fair, cyan eyes with stars, a big grin; cyan twin tails with blue bows; a black long-sleeved top with a cyan heart,
# a choker; cyan trousers, black knee boots with cyan bows; dark wings with cyan veins
PR_C, PR_C2 = '#2ae4f0', '#18b0c8'
SPECS['peri'] = dict(name='Peri', skin='#eec4ae', eyes='#20c8e0', hair=[PR_C, PR_C2], girl=True,
    paint=clothes('#121216', 12, PR_C, 12, '#121216', 6, extra=lambda part, face, x, y, W, H, o:
        (PR_C if part == 'body' and face == 'front' and 3 <= x <= 4 and 3 <= y <= 4 else None)),
    mouth=['kWWWWk', '.kkkk.'], mouth_x=13, mouth_y=23, wings=('style', 'wing_butterfly', '#163a48'))
def pr_fit(f):
    hair(f, PR_C, PR_C2, back_len=25, side_len=26, locks=fringe_locks(6, 31.6, 7.8, 3.2, 1.6, 0.35))
    for s in (1, -1): twintail(f, s, PR_C, PR_C2, y=32.0, ln=8.0, w=2.6, bow='#3a7ad8')
    heart = lambda x, y: PR_C if (abs(x - .5) < .16 and .3 < y < .5) else '#121216'
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.3, '#121216', {'front': heart})
    f.add('body', [-2.0, 23.8, -2.4], [2.0, 24.4, 2.4], '#121216')                     # choker
    f.both('right_arm', [3.55, 12.5, -2.45], [8.45, 24.45, 2.45], '#121216')
    pants(f, PR_C, 6.0)
    f.both('right_leg', [-0.4, 0, -2.6], [4.4, 6.4, 2.6], '#121216', {'top': '#121216'})   # knee boots
    f.both('right_leg', [0.6, 5.2, -3.0], [3.4, 6.8, -2.5], '#3a7ad8')                     # their bows
    shoes(f, '#121216', '#0a0a0c', 1.4)
SPECS['peri']['fit'] = pr_fit

# ================================================================== Natturo (the commoner gang's leader)
# fair, deep blue eyes, a fang; a black bob fading to blue; a blue crop top under a cropped black shrug; blue shorts with a
# belt; black thigh-high boots with white stripes, blue boot tops; blue bat wings
NT_B, NT_B2 = '#2a2ae0', '#1a1aa8'
SPECS['natturo'] = dict(name='Natturo', skin='#f0c8b8', eyes='#1a1ad0', hair=['#2020c0', '#0e0e14'], girl=True,
    paint=clothes(NT_B, 4, NT_B, 4, NT_B, 4, extra=lambda part, face, x, y, W, H, o:
        (None if (part == 'body' and 5 <= y <= 7) else None)),
    mouth=['.kk', '..W'], mouth_x=14, mouth_y=24, wings=('style', 'wing_bat', NT_B))
def nt_fit(f):
    hair(f, '#0e0e14', '#2020c0', back_len=25, side_len=25, locks=fringe_locks(6, 31.6, 8.0, 3.2, 1.8, 0.4)
         + [([s * 4.8, 29.5, z], [s * 0.2, -1, 0.1], 4.6, 2.4) for s in (1, -1) for z in (-2.2, 0.6)])
    f.add('body', [-4.3, 18.4, -2.3], [4.3, 22.0, 2.3], NT_B)                          # crop top (midriff bare below)
    f.add('body', [-4.4, 21.6, -2.45], [4.4, 24.4, 2.45], '#121216', {'front': lambda x, y: '#121216' if x < .25 or x > .75 else NT_B})   # the shrug
    f.both('right_arm', [3.5, 20.4, -2.5], [8.5, 24.5, 2.5], '#121216', {'bottom': NT_B})
    f.both('right_arm', [3.4, 20.0, -2.6], [8.6, 21.0, 2.6], NT_B)
    f.add('body', [-4.4, 12.0, -2.4], [4.4, 14.0, 2.4], NT_B)                          # shorts
    f.add('body', [-4.5, 13.6, -2.5], [4.5, 14.4, 2.5], '#2a2a30', {'front': lambda x, y: '#9a9aa2' if .42 < x < .58 else '#2a2a30'})   # belt
    pants(f, NT_B, 9.2)
    stripes = lambda x, y: '#f2f2f2' if y in () or .55 < y < .6 or .66 < y < .71 else '#121216'
    f.both('right_leg', [-0.36, 2.4, -2.5], [4.36, 9.4, 2.5], '#121216', {'front': stripes, 'right': stripes, 'left': stripes, 'back': stripes})
    f.both('right_leg', [-0.42, 0, -2.6], [4.42, 3.0, 2.6], NT_B, {'top': NT_B})
    shoes(f, NT_B, '#0a0a20', 0.8)
SPECS['natturo']['fit'] = nt_fit

# ================================================================== Cindy (Cindeny Midori, Sam's big sister, Year 90)
# fair-tan, grey-violet eyes; long teal hair in high twin tails; a white jacket with a green triangle over a grey top;
# black shorts with white stripes; green-and-black striped socks; black shoes with grey bows; green wings
CI_T, CI_T2 = '#1c5a6a', '#123e4a'
SPECS['cindy'] = dict(name='Cindy', skin='#eab892', eyes='#8a8aa8', hair=[CI_T, CI_T2], girl=True,
    paint=clothes('#8a8a90', 4, '#16161a', 6, '#16161a', 2, extra=lambda part, face, x, y, W, H, o:
        (('#3a8a4a' if (y % 2 == 0) else '#16161a') if part in ('rleg', 'lleg') and 6 <= y <= 9 else None)),
    mouth=['.kk.'], mouth_x=14, mouth_y=24, wings=('feather', '#3a8a4a'))
def ci_fit(f):
    hair(f, CI_T, CI_T2, back_len=22, side_len=24, locks=fringe_locks(6, 31.6, 7.8, 3.4, 1.7, 0.3)
         + [([s * 4.7, 30.5, z], [s * 0.3, -1, 0.1], 7.0, 2.0) for s in (1, -1) for z in (-2.2, 0.8)])
    for s in (1, -1): twintail(f, s, CI_T, CI_T2, y=32.4, ln=14.0, w=3.0)
    jac = lambda x, y: ('#3a9a4a' if (y > .55 and abs(x - .5) < (y - .55) * .6) else '#8a8a90') if .3 < x < .7 else '#f2f2f4'
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.4, '#f2f2f4', {'front': jac})
    f.both('right_arm', [3.5, 12.4, -2.5], [8.5, 24.5, 2.5], '#f2f2f4')
    f.both('right_arm', [3.4, 12.0, -2.6], [8.6, 13.2, 2.6], '#d8d8de')
    pants(f, '#16161a', 6.4, '#f2f2f4'); shoes(f, '#16161a', '#0a0a0c', 2.4)
    f.both('right_leg', [0.4, 1.6, -3.0], [3.6, 3.0, -2.5], '#9a9aa2')               # the grey bows
SPECS['cindy']['fit'] = ci_fit

# ================================================================== King Arling (Section 1's King, Year 90)
# dark skin, purple eyes; purple hair with a white streak; a white jacket (black diamonds, black cuffs) open over a black
# shirt, a white belt; black shorts, dark socks, black shoes; grey wings
AR_W = '#eeeef4'
SPECS['arling'] = dict(name='King Arling', skin='#7a4c36', eyes='#6a3ad8', hair=['#5a3a6a', '#3e2a4e'],
    paint=clothes('#16161a', 4, '#16161a', 6, '#121214', 3), mouth=['k.kk.k', '.k..k.'], mouth_x=13, mouth_y=24, wings=('feather', '#9a9aa2'))
def ar_fit(f):
    hair(f, '#5a3a6a', '#3e2a4e', back_len=25, side_len=26, locks=fringe_locks(6, 31.6, 7.8, 3.4, 1.7, 0.35)
         + [([1.4, 31.8, -4.8], [0.25, -1, -0.2], 4.0, 1.4)]
         + [([s * 4.7, 30.0, z], [s * 0.4, -1, 0.1], 4.0, 1.8) for s in (1, -1) for z in (-2.0, 1.0)], spikes=crown_spikes(6, 2.0, 1.6, seed=81))
    lock(f, 'head', [1.0, 32.4, -4.6], [0.2, -1, -0.25], 4.6, 1.2, 1.0, (AR_W, AR_W, '#d8d8e0'))     # the white streak
    dia = lambda x, y: '#16161a' if (abs(x - .7) + abs(y - .45) < .08 or abs(x - .3) + abs(y - .3) < .06) else AR_W
    jac = lambda x, y: '#16161a' if .34 < x < .66 else dia(x, y)
    shell(f, 'body', [-4, 11.4, -2], [4, 24, 2], 0.42, AR_W, {'front': jac, 'back': dia})
    f.add('body', [-4.5, 12.4, -2.5], [4.5, 13.4, 2.5], AR_W, {'front': lambda x, y: '#5a5a66' if .44 < x < .56 else AR_W})   # white belt
    f.both('right_arm', [3.5, 13.0, -2.5], [8.5, 24.5, 2.5], AR_W, {'front': dia})
    f.both('right_arm', [3.3, 12.0, -2.7], [8.7, 14.2, 2.7], '#121214')               # wide black cuffs
    pants(f, '#16161a', 6.6); shoes(f, '#121214', '#e8e8ee', 2.6)
SPECS['arling']['fit'] = ar_fit

# ================================================================== Maddie, Year 90 (a royal guard of Section 1)
# pale, bright blue eyes; black hair fading to blonde, two braids with red ties, a hair clip; a grey guard's dress with
# star-badged cuffs, a dark grey skirt with a sheer green underskirt; white fishnet tights; brown shoes; her angel wings
MG_G, MG_G2 = '#8a8a90', '#4a4a50'
SPECS['maddie_guard'] = dict(name='Maddie', skin='#f6e2dc', eyes='#1aa8f0', hair=['#d8cc80', '#121214'], girl=True,
    paint=clothes(MG_G, 12, '#e8e8ec', 10, '#5a2a18', 2, extra=lambda part, face, x, y, W, H, o:
        (('#c8c8d0' if (x + y) % 2 == 0 else '#f6e2dc') if part in ('rleg', 'lleg') and 4 <= y < 10 else None)),
    mouth=['.kk.'], mouth_x=14, mouth_y=24, wings=('copy', 'wing_angel_maddie'))
def mg_fit(f):
    hair(f, '#121214', '#3a3420', back_len=24, side_len=25, locks=fringe_locks(6, 31.6, 7.8, 3.4, 1.6, 0.35)
         + [([s * 4.7, 30.5, z], [s * 0.6, -0.8, 0.1], 5.0, 2.2) for s in (1, -1) for z in (-1.8, 1.0)])
    for s in (1, -1):                                                                  # blonde sides, braids with red ties
        lock(f, 'head', [s * 4.6, 29.0, -1.6], [s * 0.15, -1, -0.1], 8.0, 1.6, 1.6, ('#c8bc70', '#d8cc80', '#b8ac60'), taper=(0.9, 0.7))
        f.add('head', [s * 4.8 - 0.9, 23.2, -2.6], [s * 4.8 + 0.9, 24.2, -0.8], '#d82020')
    f.add('head', [1.0, 31.4, -4.9], [2.4, 32.0, -4.6], '#d8cc80')                    # the hair clip
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.3, MG_G, {'front': lambda x, y: '#b8b8c0' if y > .82 and abs(x - .5) < (y - .82) * 1.4 else MG_G})
    f.both('right_arm', [3.55, 12.5, -2.45], [8.45, 24.45, 2.45], MG_G)
    f.both('right_arm', [3.4, 12.0, -2.6], [8.6, 13.6, 2.6], '#b0b0b8', {'front': lambda x, y: '#2a2a30' if abs(x - .5) + abs(y - .5) < .2 else '#b0b0b8'})   # star cuffs
    for k in range(8):                                                                 # the skirt: dark grey over sheer green points
        a = k * math.tau / 8
        f.add('body', [-0.9, 7.2, -3.2], [0.9, 12.8, -2.6], '#6aa878', rot=[0, k * 45, 0], origin=[0, 10, 0])
    f.add('body', [-4.6, 8.4, -2.7], [4.6, 13.0, 2.7], MG_G2)
    shoes(f, '#5a2a18', '#2a1408', 1.6)
SPECS['maddie_guard']['fit'] = mg_fit

# ================================================================== 3602 (the Government recruiter)
# light brown skin, dark eyes; messy black hair; a salmon-pink suit over a cream shirt, a black belt; black shoes
RC_P, RC_P2 = '#f06a6a', '#d05454'
SPECS['recruiter'] = dict(name='3602', skin='#d89a88', eyes='#1e1a1a', hair=['#121214', '#1a1a1e'],
    paint=clothes(RC_P, 12, RC_P, 12, '#121214', 2), mouth=['.kkkk.'], mouth_x=13, mouth_y=24)
def rc_fit(f):
    hair(f, '#1a1a1e', '#121214', back_len=27, side_len=27.5, spikes=crown_spikes(8, 2.2, 1.6, seed=91), locks=fringe_locks(5, 31.6, 7.6, 2.6, 1.6, 0.4))
    lap = lambda x, y: '#f2ecd8' if .38 < x < .62 and y > .55 else ('#121214' if .46 < x < .54 and .3 < y <= .55 else RC_P)
    shell(f, 'body', [-4, 11.6, -2], [4, 24, 2], 0.34, RC_P, {'front': lap})
    f.add('body', [-4.5, 12.2, -2.5], [4.5, 13.2, 2.5], '#121214', {'front': lambda x, y: '#d8d8e0' if .44 < x < .56 else '#121214'})
    f.both('right_arm', [3.55, 12.5, -2.45], [8.45, 24.45, 2.45], RC_P)
    f.both('right_arm', [3.45, 12.0, -2.55], [8.55, 13.0, 2.55], RC_P2)
    pants(f, RC_P, 2.4, RC_P2, baggy=0.35); shoes(f, '#121214', '#e8e8ee', 2.0)
SPECS['recruiter']['fit'] = rc_fit

ORDER = ['news_girl', 'ongaku', 'student1', 'student2', 'tatsu', 'peri', 'natturo', 'cindy', 'arling', 'maddie_guard', 'recruiter']

def recolour(atlas, target, region=(0, 0, 256, 64)):
    """A wing sheet in this colour (its shading kept: darker and lighter by how bright each pixel was)."""
    out = Image.new('RGBA', atlas.size, (0, 0, 0, 0)); src = atlas.load(); dst = out.load()
    t = C(target)
    for y in range(region[1], region[3]):
        for x in range(region[0], region[2]):
            p = src[x, y]
            if p[3] == 0: continue
            l = (p[0] + p[1] + p[2]) / 3
            f_ = 0.55 + 0.9 * (l / 255.0)
            dst[x, y] = tuple(max(0, min(255, int(c * f_))) for c in t) + (p[3],)
    return out

def build(key):
    spec = SPECS[key]
    atlas = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    wings = []; w = spec.get('wings'); top = 0
    if w and w[0] == 'feather':
        rh = json.load(open(RES + 'models/detail/rhalix.json'))
        ratlas = Image.open(RES + 'textures/entity/character/rhalix_details.png').convert('RGBA')
        wings = [c for c in rh['bones']['body']['children'] if c.get('name') in ('right_wing', 'left_wing')]
        target = C(w[1])
        def walk(n):
            for c in n.get('cubes', []):
                ww, h, d = c['size']; u, v = c['uv']
                for yy in range(v, min(256, v + math.ceil(d + h))):
                    for xx in range(u, min(256, u + math.ceil(2 * d + 2 * ww))):
                        p = ratlas.getpixel((xx, yy))
                        if p[3] == 0: continue
                        l = (p[0] + p[1] + p[2]) / 3
                        f_ = 0.78 + 0.55 * (l / 120.0)
                        atlas.putpixel((xx, yy), tuple(max(0, min(255, int(c_ * f_))) for c_ in target) + (255,))
            for ch in n.get('children', []): walk(ch)
        for wg in wings: walk(wg)
        top = 148
    elif w:
        wj = json.load(open(MOD + w[1] + '.json'))
        wa = Image.open(TEX + w[1] + '_details.png').convert('RGBA')
        bb = wa.getbbox(); h = bb[3] if bb else 64
        part = wa.crop((0, 0, 256, h)) if w[0] == 'copy' else recolour(wa, w[2], (0, 0, 256, h)).crop((0, 0, 256, h))
        atlas.paste(part, (0, 0))
        wings = [c for c in wj['bones']['body']['children'] if c.get('name') in ('right_wing', 'left_wing')]
        top = h + 4
    fit = Fit(); spec['fit'](fit)
    pack(fit, atlas, region=(0, top, 256, 256))
    skin = paint_skin(spec); face = face_img(spec)
    skin.save(TEX + key + '.png'); atlas.save(TEX + key + '_details.png'); face.save(TEX + key + '_face.png')
    npcs.darken(skin).save(TEX + key + '_dark.png'); npcs.darken(atlas).save(TEX + key + '_dark_details.png')
    face_img(spec, dark=True).save(TEX + key + '_face_dark.png')
    mj = export(fit, MOD + key + '.json')
    if wings:
        mj['bones']['body']['children'] += wings
        json.dump(mj, open(MOD + key + '.json', 'w'), separators=(',', ':'))
    print(key, len(fit.cubes), 'wings' if wings else '')
    return mj, skin, atlas, face

if __name__ == '__main__':
    which = sys.argv[1:] or ORDER
    tiles = []
    for key in which:
        mj, skin, atlas, face = build(key)
        im = U.preview(mj, skin, atlas, face, yaws=(20, 160), scale=6)
        ImageDraw.Draw(im).text((6, 6), key, fill=(255, 255, 255)); tiles.append(im)
    tw, th = tiles[0].size
    cols = min(4, len(tiles))
    sheet = Image.new('RGB', (tw * cols, th * ((len(tiles) + cols - 1) // cols)), (30, 30, 36))
    for i, t in enumerate(tiles): sheet.paste(t, ((i % cols) * tw, (i // cols) * th))
    os.makedirs('/tmp/claude-0/-home-claude/b2fe60cb-fd40-5a94-8ee2-7d1a501fd998/scratchpad/people', exist_ok=True)
    sheet.save('/tmp/claude-0/-home-claude/b2fe60cb-fd40-5a94-8ee2-7d1a501fd998/scratchpad/people/spr_sheet.png'); print(sheet.size)
