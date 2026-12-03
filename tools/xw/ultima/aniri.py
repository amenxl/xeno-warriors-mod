"""Ultima's Aniri outfit (the user's picture: him as Aniri Tenjo, in the flashbacks): his messy dark hair with the white
streak in the fringe, an open brown jacket with the sleeves rolled to the elbow over a black tee with a tan band, black
shorts with tan rolled cuffs, black-and-white sneakers. Skin, details and model; then run hair_masks.py ultima_aniri,
form_bodies.py ultima, portrait_frames.py ultima and the cel script.  Run: python3 tools/xw/ultima/aniri.py [--preview out.png]"""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import ultima as U
from PIL import Image
RES = '/home/claude/xeno-warriors-mod/src/main/resources/assets/xenowarriors/'
CH = RES + 'textures/entity/character/'
BR, BR2, BR3, TEE, TAN, TAN2, SHORT, WHITE = '#b8743e', '#9a5c2e', '#c8844a', '#18181c', '#c89a6a', '#a8784a', '#141418', '#f2f2f4'

def paint(part, face, x, y, W, H, outer):
    if part == 'body':
        if face == 'front' and y in (4, 5): return TAN                       # the tan band across his chest
        if face == 'front' and y == 6 and 2 <= x <= 5: return TAN2
        return TEE
    if part in ('rarm', 'larm'):
        return BR if y < 5 else None                                          # (sleeves to the elbow; the rest is bare)
    if part in ('rleg', 'lleg'):
        if face == 'top': return SHORT
        if y < 5: return SHORT
        if y == 5: return TAN                                                 # rolled cuffs
        if y >= 10: return WHITE if y == 11 else SHORT                        # sneakers
        return None
    return None

def fit(f):
    U.ultima_hair(f)
    m = U.npcs.Adapter(f)
    import core
    # the white streak, a zigzag in the fringe over his right eye
    core.lock(m, 'Head', [2.0, 32.2, -4.95], [0.35, -1, -0.25], 3.6, 0.8, 0.5, (WHITE, WHITE, '#c8d0d8'), wide='x')
    core.lock(m, 'Head', [1.0, 32.6, -4.9], [-0.25, -0.6, -0.4], 2.0, 0.7, 0.5, (WHITE, WHITE, '#c8d0d8'), wide='x')
    # the open jacket: back, sides and two front panels (the tee shows between), a collar standing up at the back
    f.add('body', [-4.32, 12.2, 2.0], [4.32, 24.3, 2.36], BR)
    for s in (1, -1):
        x0, x1 = (4.0, 4.32) if s > 0 else (-4.32, -4.0)
        f.add('body', [x0, 12.2, -2.36], [x1, 24.3, 2.36], BR)
        px0, px1 = (1.5, 4.32) if s > 0 else (-4.32, -1.5)
        f.add('body', [px0, 12.2, -2.36], [px1, 24.3, -2.0], BR, {'front': (lambda x, y: BR3 if (x < .14 if s > 0 else x > .86) else BR)})
        f.add('body', [s * 1.5 - (0.3 if s > 0 else 0), 12.2, -2.42], [s * 1.5 + (0 if s > 0 else 0.3), 24.3, -2.3], BR2)   # the opening's edge
        f.add('body', [s * 3.0 - 0.4, 15.4, -2.5], [s * 3.0 + 0.4, 15.9, -2.36], '#2a2018')                                  # pocket line
    f.add('body', [-3.4, 23.6, 0.2], [3.4, 25.4, 2.7], BR2, {'top': BR})
    for s in (1, -1):
        f.add('body', [3.0 if s > 0 else -3.5, 23.6, -1.6], [3.5 if s > 0 else -3.0, 25.2, 2.7], BR2)
    # sleeves rolled up to the elbow
    f.both('right_arm', [3.62, 17.8, -2.38], [8.38, 24.38, 2.38], BR)
    f.both('right_arm', [3.48, 17.0, -2.52], [8.52, 18.4, 2.52], BR3)
    # black shorts with tan rolled cuffs, black-and-white sneakers
    U.npcs.pants(f, SHORT, 5.4, TAN, baggy=0.3)
    U.npcs.shoes(f, SHORT, WHITE, 2.0, lace=WHITE)
    f.both('right_leg', [0.15, 0, -3.3], [3.85, 0.9, -2.6], WHITE)                       # white toe caps
    f.both('right_leg', [-0.42, 1.8, -2.62], [4.42, 2.3, 2.42], WHITE)                  # the sneakers' white top edge

if __name__ == '__main__':
    F = U.Fit(); fit(F)
    atlas = Image.new('RGBA', (256, 256), (0, 0, 0, 0)); U.pack(F, atlas, region=(0, 0, 256, 256))
    spec = dict(U.SPEC); spec['paint'] = paint
    skin = U.paint_skin(spec)
    skin.save(CH + 'ultima_aniri.png'); atlas.save(CH + 'ultima_aniri_details.png')
    mj = U.npcs.export(F, RES + 'models/detail/ultima_aniri.json')
    print('aniri', len(F.cubes))
    if '--preview' in sys.argv:
        face = Image.open(CH + 'ultima_face.png').convert('RGBA')
        U.preview(mj, skin, atlas, face, yaws=(0, 35, 180), scale=8).save(sys.argv[sys.argv.index('--preview') + 1])
