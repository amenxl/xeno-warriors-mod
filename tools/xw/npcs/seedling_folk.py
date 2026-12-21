"""Seedling townsfolk: humanoid grass people (the user: "a race of humanoid grass people" - not the Seedling King's
look). Green skin, hair of grass blades standing up, leaf clothes, bark-brown wraps; three looks. With their dark
(possessed) variants, like every NPC. Run: python3 seedling_folk.py"""
import sys, os, math
sys.path.insert(0, '/home/claude/xw/npcs'); sys.path.insert(0, '/home/claude/xw/outfits'); sys.path.insert(0, '/home/claude/xw/detail')
import npcs, core
from npcs import CH, Fit, pack, paint_skin, face_img, darken, export, preview, clothes, shell, Adapter, TEX, MOD
from PIL import Image

def blade(f, root, d, ln, w, cols):
    core.lock(Adapter(f), 'Head', root, d, ln, w, w * 0.5, cols, wide='x', taper=(0.6, 0.15))

def grass_hair(f, g1, g2, g3, tall=1.0, n=14, seed=1):
    """A cap of grass and blades standing up all over, leaning out."""
    import random
    rnd = random.Random(seed)
    f.add('head', [-4.5, 31.8, -4.5], [4.5, 32.6, 4.5], g2)
    f.add('head', [-4.6, 27.0, 3.9], [4.6, 32.0, 4.6], g1)
    for s in (1, -1):
        x0, x1 = sorted([s * 3.9, s * 4.6]); f.add('head', [x0, 28.5, -4.5], [x1, 32.0, 4.6], g1)
    for i in range(n):
        a = i / n * math.tau + rnd.random() * 0.4
        r = 2.2 + rnd.random() * 1.6
        x, z = math.sin(a) * r, math.cos(a) * r
        blade(f, [x, 32.4, z], [math.sin(a) * 0.45, 1, math.cos(a) * 0.45], (4.2 + rnd.random() * 3.0) * tall, 1.2, (g1, g2, g3))
    for x in (-3.0, -1.0, 1.0, 3.0):                                                # a fringe of short blades
        blade(f, [x, 32.0, -4.6], [x * 0.08, -0.4, -1], 1.8, 1.0, (g2, g3, g3))

def leaf_tunic(f, c1, c2, belt):
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.3, c1, {k: (lambda x, y: c2 if int(x * 6 + y * 3) % 3 == 0 else c1) for k in ('front', 'back', 'right', 'left')})
    for i, x in enumerate((-3.4, -1.2, 1.0, 3.2)):                                 # leaf points hanging from the hem
        f.add('body', [x - 0.9, 10.2, -2.6], [x + 0.9, 12.2, -2.3], c2 if i % 2 else c1)
        f.add('body', [x - 0.9, 10.2, 2.3], [x + 0.9, 12.2, 2.6], c1 if i % 2 else c2)
    f.add('body', [-4.4, 12.2, -2.45], [4.4, 13.2, 2.45], belt)
    f.both('right_arm', [3.45, 20.0, -2.45], [8.55, 24.4, 2.45], c1)                 # leaf sleeves

def wraps(f, col):
    f.both('right_leg', [-0.35, 0.0, -2.35], [4.35, 4.0, 2.35], col, {k: (lambda x, y: '#3a2410' if int(y * 6) % 2 else col) for k in ('front', 'back', 'right', 'left')})
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 13.6, 2.5], col)

def flower(f, petal, mid):
    for a in range(5):
        t = a / 5 * math.tau
        x, z = math.cos(t) * 1.1, math.sin(t) * 1.1
        f.add('head', [1.6 + x - 0.6, 33.2, -1.0 + z - 0.6], [1.6 + x + 0.6, 33.6, -1.0 + z + 0.6], petal)
    f.add('head', [1.0, 33.3, -1.6], [2.2, 33.8, -0.4], mid)

def seedfolk_a(f):
    grass_hair(f, '#2e6a1e', '#4a9a2a', '#7ac83e', 1.0, 14, 1)
    leaf_tunic(f, '#3e8a26', '#5aaa34', '#6a4a22'); wraps(f, '#6a4a22')

def seedfolk_b(f):
    grass_hair(f, '#2a5e22', '#3e8a2e', '#64b444', 0.7, 10, 2); flower(f, '#f2a0c8', '#f6d84a')
    leaf_tunic(f, '#6a4a22', '#7e5a2a', '#3e8a26'); wraps(f, '#3e8a26')

def seedfolk_c(f):
    grass_hair(f, '#24521a', '#367a22', '#5aa434', 1.5, 18, 3)
    leaf_tunic(f, '#2e6a3a', '#3e8a4a', '#4a3418'); wraps(f, '#4a3418')

GREEN_EYE = ['.........', 'kkkkkkkkk', '.wddpddw.', '.wWoppow.', '..wOOOw..', '..kkkkk..', '.........']
def leaf_mark(px, cm, dark):                                                    # a little leaf mark on one cheek
    if not dark:
        for x, y in ((25, 21), (26, 21), (26, 22), (27, 22)): px[x, y] = (40, 110, 40, 255)

SPECS = {
    'seedfolk_a': dict(skin='#7cc456', eyes='#2a5a1a', hair=['#2e6a1e', '#4a9a2a'], fit=seedfolk_a,
                       paint=clothes('#3e8a26', 4, '#7cc456', 0, '#6a4a22', 3), eye=GREEN_EYE, brow=['.........', '.kkkkk...'],
                       mouth=['k....k', '.kkkk.'], mouth_x=13, mouth_y=24, face_extra=[leaf_mark]),
    'seedfolk_b': dict(skin='#94d06a', eyes='#6a3a1a', hair=['#2a5e22', '#3e8a2e'], fit=seedfolk_b,
                       paint=clothes('#6a4a22', 4, '#94d06a', 0, '#3e8a26', 3), eye=GREEN_EYE, brow=['.........', '..kkkk...'],
                       mouth=['.kkkk.'], mouth_x=13, mouth_y=24, face_extra=[leaf_mark]),
    'seedfolk_c': dict(skin='#68b04a', eyes='#e0c040', hair=['#24521a', '#367a22'], fit=seedfolk_c,
                       paint=clothes('#2e6a3a', 4, '#68b04a', 0, '#4a3418', 3), eye=GREEN_EYE, brow=['.........', 'kkkkk....'],
                       mouth=['kkkkkk'], mouth_x=13, mouth_y=24, face_extra=[leaf_mark]),
}

if __name__ == '__main__':
    sheets = []
    for key, spec in SPECS.items():
        fit = Fit(); spec['fit'](fit)
        atlas = Image.new('RGBA', (256, 256), (0, 0, 0, 0)); pack(fit, atlas, region=(0, 0, 256, 256))
        skin = paint_skin(spec); face = face_img(spec)
        skin.save(TEX + key + '.png'); atlas.save(TEX + key + '_details.png'); face.save(TEX + key + '_face.png')
        darken(skin).save(TEX + key + '_dark.png'); darken(atlas).save(TEX + key + '_dark_details.png')
        face_img(spec, dark=True).save(TEX + key + '_face_dark.png')
        mj = export(fit, MOD + key + '.json')
        sheets.append(preview(mj, skin, atlas, face, yaws=(20, 200), scale=7)); print(key, len(fit.cubes))
    tw, th = sheets[0].size
    big = Image.new('RGB', (tw * 3, th), (30, 30, 36))
    for i, s in enumerate(sheets): big.paste(s, (i * tw, 0))
    big.save('/tmp/claude-0/-home-claude/b2fe60cb-fd40-5a94-8ee2-7d1a501fd998/scratchpad/seedfolk.png'); print(big.size)
