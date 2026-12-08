"""Freedom Fighters Recarnet's people who aren't characters (Dec 2026; from the user's pictures where there are some): Komatsu Norio
(the disco master of the Disco Dojo), Gale Manchester Aurora (the President's rich grandson) and Jacob Matador (the F1
interrogator in a vest). Built with spr_people's builder.
Run: python3 ffr_people.py [keys...]  (then story_portraits2.py komatsu gale jacob, tools/xw/cel/make_cel_npc.py)."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import spr_people as SP
from spr_people import SPECS, lock, build
from npcs import shell, pants, shoes, tee, hair, fringe_locks, crown_spikes, clothes
from PIL import Image, ImageDraw
import ultima as U

# ================================================================== Komatsu Norio (the user's picture, Dec 2026)
# tan-brown skin; a huge round black afro with little grey triangle-and-dot clips in it; a red wraparound visor over
# his eyes; a big grin, a grey moustache and goatee with a black pointed beard; a red-and-black checked shirt, short
# sleeves, under an open black vest; black fingerless gloves; wide dark maroon trousers; red-brown boots
KM_R, KM_K, KM_V, KM_V2, KM_P, KM_B = '#a8242c', '#1a1416', '#d01818', '#7a0c10', '#3a1614', '#5a2418'
def km_check(part, face, x, y, W, H, o):
    if part == 'body': return KM_R if (x + y) % 2 == 0 else KM_K                    # the checked shirt
    if part in ('rarm', 'larm'):
        if y < 4: return KM_R if (x + y) % 2 == 0 else KM_K                          # (short sleeves)
        if y >= 9: return KM_K                                                       # (gloves)
    return None
SPECS['komatsu'] = dict(name='Komatsu Norio', skin='#b07052', eyes='#2a1a10', hair=['#0e0d10', '#1a1820'],
    paint=clothes(KM_R, 4, KM_P, 12, KM_B, 2, extra=km_check),
    brow=['.........', '.........'], mouth=['kwwwwwk', '.kkkkk.'], mouth_x=12, mouth_y=24)
def km_fit(f):
    A = '#0e0d10'
    f.add('head', [-6.4, 30.6, -5.2], [6.4, 37.6, 6.6], A)                            # the afro: a big round ball of hair
    f.add('head', [-6.4, 27.4, -3.9], [6.4, 30.6, 6.6], A)                            # (its lower sides and back, behind the face)
    f.add('head', [-7.1, 29.4, -3.4], [7.1, 36.4, 5.9], A)
    f.add('head', [-5.5, 37.6, -4.3], [5.5, 38.8, 5.7], A)
    f.add('head', [-5.4, 31.0, -5.7], [5.4, 36.8, -5.2], A)
    f.add('head', [-5.0, 28.85, -5.15], [5.0, 31.0, -4.4], A)                         # (down over his forehead to the visor)
    f.add('head', [-4.6, 38.8, -3.0], [4.6, 39.4, 4.4], A)
    G = '#7a7478'                                                                     # the grey clips: little triangles and dots
    for x, y, w in ((-4.9, 35.6, 0.9), (-3.7, 35.2, 0.4), (-3.0, 35.0, 0.3), (1.6, 35.9, 0.4), (3.0, 35.2, 0.3), (3.8, 34.6, 0.9), (4.9, 34.2, 0.4)):
        f.add('head', [x, y, -5.85], [x + w, y + w, -5.6], G)
    f.add('head', [-4.6, 37.0, -4.5], [-3.6, 38.0, -4.2], G)
    # the visor: red, wrapped round to his ears, darker stripes across it
    vis = lambda x, y: '#ff6060' if y > .78 and x < .5 else (KM_V2 if (x > .45 and x < .52) or (x > .6 and x < .64) or (x > .7 and x < .73) else KM_V)
    f.add('head', [-4.7, 26.4, -4.9], [4.7, 28.9, -4.35], KM_V, {'front': vis})
    for sx in (1, -1): f.add('head', [4.35 if sx > 0 else -4.85, 26.6, -4.6], [4.85 if sx > 0 else -4.35, 28.7, -1.2], KM_V2)
    # the moustache and goatee (grey) and the pointed black beard
    B = '#5e5c60'
    f.add('head', [-1.5, 26.05, -4.3], [1.5, 26.4, -4.05], B)
    for sx in (1, -1): f.add('head', [1.05 if sx > 0 else -1.5, 24.3, -4.3], [1.5 if sx > 0 else -1.05, 26.4, -4.05], B)
    f.add('head', [-1.5, 24.0, -4.3], [1.5, 24.45, -3.2], B)
    f.add('head', [-0.95, 22.6, -4.45], [0.95, 24.3, -3.4], '#121014')
    f.add('head', [-0.45, 21.8, -4.3], [0.45, 22.7, -3.7], '#121014')
    # the open black vest over the checked shirt
    V = '#141216'
    for sx in (1, -1):
        f.add('body', [1.5 if sx > 0 else -4.35, 12.6, -2.4], [4.35 if sx > 0 else -1.5, 24.3, -2.1], V)
        f.add('body', [4.05 if sx > 0 else -4.35, 12.6, -2.4], [4.35 if sx > 0 else -4.05, 24.3, 2.4], V)
    f.add('body', [-4.35, 12.6, 2.1], [4.35, 24.3, 2.4], V)
    for sx in (1, -1): f.add('body', [2.2 if sx > 0 else -4.35, 22.6, -2.6], [4.35 if sx > 0 else -2.2, 24.5, 2.6], V)   # (over the shoulders)
    f.add('body', [-4.5, 11.6, -2.5], [4.5, 12.6, 2.5], '#0e0c10')                  # the belt
    f.both('right_arm', [3.55, 11.9, -2.45], [8.45, 14.4, 2.45], '#121014')         # fingerless gloves
    pants(f, KM_P, 2.9, None, baggy=0.6)                                             # wide trousers
    f.both('right_leg', [-0.75, 0, -2.95], [4.75, 2.9, 2.75], KM_B)                  # big red-brown boots under them
    f.both('right_leg', [0.0, 0, -3.6], [4.0, 1.7, -2.95], KM_B)
    f.both('right_leg', [-0.85, 0, -3.7], [4.85, 0.45, 2.85], '#141214')
SPECS['komatsu']['fit'] = km_fit

# ================================================================== Gale Manchester Aurora (the user's picture, Dec 2026)
# warm tan; brown eyes; messy auburn hair with a long fringe over one eye; a black top with copper trim and a white
# crest, a copper shoulder guard with two spikes, brown wrist straps; a copper belt with a pouch; black trousers; grey
# laced boots with copper cuffs; a copper cape hanging off one shoulder; gold pocket watches on chains in his hands
GL_K, GL_C, GL_C2, GL_H, GL_H2 = '#18181c', '#c08868', '#8a5a40', '#a04a20', '#7a3418'
SPECS['gale'] = dict(name='Gale Manchester Aurora', skin='#c89478', eyes='#5a3420', hair=[GL_H, GL_H2],
    paint=clothes(GL_K, 6, GL_K, 12, '#6a6a70', 3, extra=lambda part, face, x, y, W, H, o:
        (('#f2f2f4' if face == 'front' and x in (3, 4) and y in (3, 4) else GL_C if face == 'front' and (x == 2 or x == 5) and y < 6 else None) if part == 'body' else
         ('#6a4028' if part in ('rarm', 'larm') and y in (9, 10) else None))),
    brow=['kkkkkk...', '.......k.'], mouth=['k.kk.k', '.k..k.'], mouth_x=13, mouth_y=24)
def gl_fit(f):
    # wild and long: chunks swept across the forehead over one eye, long side locks to the jaw, messy spikes flying out
    # sideways and back (not up)
    hair(f, GL_H, GL_H2, fringe=False, back_len=24.4, side_len=25.6,
         spikes=[([s * 3.4, 32.4, 2.0], [s * 1, 0.25, 0.5], 4.4, 2.0) for s in (1, -1)] + [([s * 4.0, 31.0, -0.8], [s * 1, 0.05, -0.2], 3.8, 1.8) for s in (1, -1)]
                + [([0, 32.4, 3.6], [0, 0.3, 1], 4.6, 2.4)]
                + [([s * 2.0, 32.0, 3.6], [s * 0.5, -0.2, 1], 4.0, 2.0) for s in (1, -1)] + [([-1.8, 33.0, 0.6], [-0.4, 1, 0.2], 2.6, 1.8)],
         locks=[([x, 32.4, -4.75], [0.8, -1, -0.35], ln, 2.4) for x, ln in ((-3.2, 5.0), (-1.2, 5.4), (0.8, 4.6))]
               + [([s * 4.75, 30.4, z], [s * 0.3, -1, 0.05], 6.0, 2.2) for s in (1, -1) for z in (-2.2, 1.0)])
    top = lambda x, y: ('#f2f2f4' if abs(x - .5) < .07 and abs(y - .62) < .07 else GL_C if abs(x - .5) > .3 and abs(x - .5) < .36 and y > .45 else GL_K)
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.3, GL_K, {'front': top})
    f.add('body', [-4.6, 12.0, -2.6], [4.6, 13.2, 2.6], GL_C, {'front': lambda x, y: GL_C2 if x < .35 or x > .65 else GL_C})   # the copper belt
    f.add('body', [-2.4, 9.8, -2.9], [0.6, 12.6, -2.4], GL_C2, {'front': lambda x, y: '#d8a888' if abs(x - .3) < .1 and abs(y - .6) < .12 else GL_C2})   # the pouch
    f.both('right_arm', [3.55, 19.0, -2.45], [8.45, 24.45, 2.45], GL_K)
    f.add('right_arm', [3.3, 21.2, -2.8], [8.8, 25.2, 2.8], GL_C)                      # the shoulder guard
    for z in (-1.2, 1.0): f.add('right_arm', [6.0, 24.6, z - 0.4], [7.0, 27.0, z + 0.4], GL_C2, rot=[0, 0, -30], origin=[6.5, 24.6, z])   # its spikes
    f.both('right_arm', [3.45, 12.6, -2.55], [8.55, 13.8, 2.55], '#6a4028')             # wrist straps
    for s in (1, -1):                                                                   # the pocket watches on their chains
        arm = 'right_arm' if s > 0 else 'left_arm'
        f.add(arm, [s * 6.0 - 0.15, 10.4, -0.15], [s * 6.0 + 0.15, 12.2, 0.15], '#c8b040')        # (from the middle of each hand)
        f.add(arm, [s * 6.0 - 1.0, 8.4, -0.5], [s * 6.0 + 1.0, 10.4, 0.5], '#d8c040', {'front': lambda x, y: '#8a7a20' if abs(x - .5) + abs(y - .5) < .22 else '#d8c040'})
    f.add('body', [-4.6, 4.0, 2.3], [-0.8, 23.6, 2.8], GL_C, {'back': lambda x, y: GL_C2 if x < .15 else GL_C})   # the cape off one shoulder
    pants(f, GL_K, 2.8, baggy=0.3)
    shoes(f, '#5a5a62', '#2a2a2e', 3.6, lace='#1a1a1e')
    f.both('right_leg', [-0.55, 3.2, -2.85], [4.55, 4.0, 2.55], '#8a4a3a')               # copper boot cuffs
SPECS['gale']['fit'] = gl_fit

# ================================================================== the Government's uniform (Jacob, Gov Guy 2306 - the user's pictures)
# a grey shirt with white short sleeves, black shoulder guards, a chest plate, a grey belt with pouches, baggy black
# trousers, black-and-white trainers
GV_G, GV_K = '#8a8a90', '#1c1c20'
def gov_paint(plate):
    return clothes(GV_G, 4, '#1c1c22', 12, '#222226', 3, extra=lambda part, face, x, y, W, H, o:
        ((plate if face == 'front' and 2 <= x <= 5 and y < 7 else None) if part == 'body' else
         ('#f2f2f4' if part in ('rarm', 'larm') and y < 4 else None)))
def gov_body(f, plate, crest=None, gloves=False):
    shell(f, 'body', [-4, 12.2, -2], [4, 24, 2], 0.28, GV_G)
    pl = lambda x, y: (crest if crest and abs(x - .5) < .12 and abs(y - .5) < .14 else plate)
    f.add('body', [-3.0, 16.6, -2.62], [3.0, 23.6, -2.2], plate, {'front': pl})       # the chest plate
    f.both('right_arm', [3.55, 20.0, -2.45], [8.45, 24.45, 2.45], '#f2f2f4')           # white short sleeves
    f.both('right_arm', [3.3, 21.6, -2.7], [8.7, 25.0, 2.7], GV_K)                     # shoulder guards
    if gloves: f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 15.0, 2.5], '#2a1416')     # fingerless gloves
    f.add('body', [-4.5, 12.0, -2.5], [4.5, 13.0, 2.5], '#6a6a70', {'front': lambda x, y: '#c8c8cc' if abs(x - .5) < .12 else '#6a6a70'})
    for s in (1, -1): f.add('body', [s * 3.6 - 0.9, 10.8, -2.4], [s * 3.6 + 0.9, 12.8, -0.6], '#7a7a82')   # pouches
    pants(f, '#1c1c22', 2.6, '#1c1c22', baggy=0.5)
    shoes(f, '#1c1c20', '#f0f0f2', 2.6, lace='#f0f0f2')

# Jacob Matador: pale; brown eyes; messy dark brown hair, a fringe; silver rectangular glasses; a black plate with a star crest
SPECS['jacob'] = dict(name='Jacob Matador', skin='#f2c8b4', eyes='#5a4028', hair=['#3a2418', '#2a1810'], paint=gov_paint(GV_K),
    brow=['kkkkkk...', '.........'], mouth=['.kkk.'], mouth_x=13, mouth_y=24)
def jm_fit(f):
    # neat and smooth - no spikes: a rounded bowl, a blunt fringe straight across, straight sides to the jaw, one cowlick at the back
    hair(f, '#3a2418', '#2a1810', fringe=False, back_len=26.4, side_len=26.6, spikes=[([1.0, 33.2, 2.6], [0.4, 1, 0.8], 2.4, 1.2)])
    f.add('head', [-4.85, 31.0, -4.85], [4.85, 33.5, 4.85], '#3a2418')              # the rounded crown
    f.add('head', [-4.75, 30.3, -4.9], [4.75, 32.0, -4.1], '#2e1c12')                 # the blunt fringe
    for s in (1, -1): f.add('head', [s * 4.7 - 0.45 if s > 0 else -5.15, 26.6, -4.2], [5.15 if s > 0 else -4.25, 31.2, 4.4], '#2e1c12')   # the straight sides
    G = '#c8c8d0'
    # the glasses: a rectangular frame round each eye (the eyes are at x 1.0-3.25 either side, y 26.75-28.5 on the face)
    for x0, x1 in ((-3.65, -0.6), (0.6, 3.65)):
        f.add('head', [x0, 28.65, -4.55], [x1, 28.95, -4.25], G); f.add('head', [x0, 26.35, -4.55], [x1, 26.65, -4.25], G)
        f.add('head', [x0, 26.35, -4.55], [x0 + 0.3, 28.95, -4.25], G); f.add('head', [x1 - 0.3, 26.35, -4.55], [x1, 28.95, -4.25], G)
    f.add('head', [-0.6, 28.0, -4.55], [0.6, 28.3, -4.25], G)                          # the bridge
    for s in (1, -1): f.add('head', [4.0 if s > 0 else -4.25, 28.0, -4.4], [4.25 if s > 0 else -4.0, 28.3, -1.0], G)   # the arms, along the sides to the ears
    for s in (1, -1): f.add('head', [3.35 if s > 0 else -4.25, 28.0, -4.4], [4.25 if s > 0 else -3.35, 28.3, -4.1], G)  # (frame corner to arm)
    gov_body(f, GV_K, crest='#f2f2f4')
SPECS['jacob']['fit'] = jm_fit

# Gov Guy 2306 (quit the Government, says karma's real): pale, scarred cheeks; light brown hair fading lighter at the
# ends; brown eyes; a white chest plate; black fingerless gloves
SPECS['gov_guy'] = dict(name='Gov Guy 2306', skin='#f4d0c0', eyes='#5a4028', hair=['#a07a62', '#c8a490'], paint=gov_paint('#f2f2f4'),
    brow=['.kkkkkk..', 'k........'], mouth=['.kkk.'], mouth_x=13, mouth_y=24,
    marks=True)
def gg_fit(f):
    # short and spiky, standing up, a quiff at the front, two thin strands parted over the forehead; short sides and back
    hair(f, '#a07a62', '#c8a490', fringe=False, back_len=28.6, side_len=29.4,
         spikes=crown_spikes(9, 3.2, 1.6, y=32.9, r=2.6, up=2.4, seed=41) + [([0, 32.8, -3.4], [0, 1, -0.7], 4.4, 3.0), ([-1.6, 32.8, -3.2], [-0.3, 1, -0.5], 3.4, 2.2),
                                                                         ([1.8, 32.8, -3.0], [0.4, 1, -0.3], 3.0, 2.0)],
         locks=[([s * 1.4, 32.4, -4.75], [s * 0.45, -1, -0.3], 2.2, 1.6) for s in (1, -1)])
    for s in (1, -1):                                                                  # the scars on his cheeks
        x = 2.0 if s > 0 else -3.4
        for y in (25.5, 26.0): f.add('head', [x, y, -4.2], [x + 1.4, y + 0.3, -4.1], '#4a2220')   # (under the eyes, just in front of the face)
    gov_body(f, '#f2f2f4', gloves=True)
SPECS['gov_guy']['fit'] = gg_fit

ORDER = ['komatsu', 'gale', 'jacob', 'gov_guy']

if __name__ == '__main__':
    which = sys.argv[1:] or ORDER
    tiles = []
    for key in which:
        mj, skin, atlas, face = build(key)
        im = U.preview(mj, skin, atlas, face, yaws=(20, 160), scale=6)
        ImageDraw.Draw(im).text((6, 6), key, fill=(255, 255, 255)); tiles.append(im)
    tw, th = tiles[0].size
    sheet = Image.new('RGB', (tw * len(tiles), th), (30, 30, 36))
    for i, t in enumerate(tiles): sheet.paste(t, (i * tw, 0))
    sheet.save('/tmp/claude-0/-home-claude/b2fe60cb-fd40-5a94-8ee2-7d1a501fd998/scratchpad/people/ffr_sheet.png'); print(sheet.size)
