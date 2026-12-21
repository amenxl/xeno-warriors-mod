"""The Aurora Trader's own look (the user: not the Seedling King's): a travelling merchant from Aurora City - a long
light-purple coat with silver trim, a flat cap with Aurora's star, a satchel across the chest, a scarf, travel boots;
two of them (a man and a woman) so every village's isn't the same. Run: python3 aurora_trader.py"""
import sys, math
sys.path.insert(0, '/home/claude/xw/npcs'); sys.path.insert(0, '/home/claude/xw/outfits'); sys.path.insert(0, '/home/claude/xw/detail')
import npcs, core
from npcs import Fit, pack, paint_skin, face_img, darken, export, preview, clothes, shell, hair, fringe_locks, pants, shoes, TEX, MOD
from PIL import Image

COAT, COAT2, TRIM, DARK = '#b89ae8', '#9a7ad0', '#e8e8f4', '#2a2438'

def coat(f):
    shell(f, 'body', [-4, 10.0, -2], [4, 24, 2], 0.34, COAT, {k: (lambda x, y: TRIM if abs(x - .5) < .05 else COAT) for k in ('front',)})
    for s in (1, -1):                                                               # the long coat tails
        x0, x1 = (0.2, 4.5) if s > 0 else (-4.5, -0.2)
        f.add('body', [x0, 5.6, -2.55], [x1, 10.4, -2.3], COAT2)
        f.add('body', [x0, 5.6, 2.3], [x1, 10.4, 2.55], COAT2)
    f.add('body', [-4.5, 5.6, -2.55], [-4.2, 10.4, 2.55], COAT2); f.add('body', [4.2, 5.6, -2.55], [4.5, 10.4, 2.55], COAT2)
    f.both('right_arm', [3.4, 13.0, -2.4], [8.6, 24.4, 2.4], COAT)
    f.both('right_arm', [3.3, 12.6, -2.5], [8.7, 13.6, 2.5], TRIM)                  # silver cuffs
    f.add('body', [-4.6, 21.6, -2.6], [4.6, 24.4, 2.6], '#6a4ac0')                  # the scarf
    f.add('body', [2.0, 17.0, -2.7], [3.6, 21.8, -2.45], '#6a4ac0')                 #   (its end hanging)
    # the satchel strap across the chest, the satchel at the hip
    f.add('body', [-0.6, 11.0, -2.55], [0.6, 24.4, -2.4], '#5a3a1a', rot=[0, 0, 38], origin=[0, 17.5, -2.5])
    f.add('body', [-5.4, 9.6, -1.6], [-4.3, 13.4, 1.6], '#7a4e22', {'left': lambda x, y: '#f2d24a' if abs(x - .5) < .15 and abs(y - .4) < .15 else '#7a4e22'})

def cap(f):
    f.add('head', [-4.7, 31.4, -4.7], [4.7, 33.0, 4.7], DARK, {'front': lambda x, y: '#f2d24a' if abs(x - .5) < .1 and y < .7 else DARK})   # Aurora's star
    f.add('head', [-4.2, 31.4, -7.2], [4.2, 31.9, -4.6], DARK)                       # the brim

def trader_m(f):
    hair(f, '#3a2a1a', '#4a3622', fringe=False, back_len=27.5, side_len=28.5, locks=fringe_locks(4, 31.0, 6.0, 2.2, 1.3))
    cap(f); coat(f); pants(f, '#3a3448', 1.8); shoes(f, '#4a2e18', '#2a1a10', 2.4)

def trader_f(f):
    hair(f, '#e8d8f4', '#cbb8e0', fringe=True, back_len=20.0, side_len=22.0,
         locks=[([s * 4.5, 30.0, z], [s * 0.15, -1, 0.05], 7.0, 1.8) for s in (1, -1) for z in (-2.0, 1.0)] + [([x, 29.0, 4.6], [0, -1, 0.15], 9.0, 2.0) for x in (-2.4, 0, 2.4)])
    cap(f); coat(f); pants(f, '#3a3448', 1.8); shoes(f, '#4a2e18', '#2a1a10', 2.4)

SPECS = {
    'aurora_trader': dict(skin='#e8c4a8', eyes='#7a4ad8', hair=['#3a2a1a', '#4a3622'], fit=trader_m,
                          paint=clothes(COAT, 12, '#3a3448', 12, '#4a2e18', 3), brow=['.........', '.kkkkkk..'], mouth=['k....k', '.kkkk.'], mouth_x=13, mouth_y=24),
    'aurora_trader_f': dict(skin='#c89070', eyes='#d0a0f0', hair=['#e8d8f4', '#cbb8e0'], fit=trader_f,
                            paint=clothes(COAT, 12, '#3a3448', 12, '#4a2e18', 3), eye=['..kkkkkk.', 'kkkkkkkkk', '.wddpddw.', '.wWoppow.', '.wWoopow.', '..wOOOw..', '..kkkkk..'],
                            brow=['.........', '..kkkkk..'], mouth=['k.kk.k', '.k..k.'], mouth_x=13, mouth_y=24),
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
    big = Image.new('RGB', (tw * 2, th), (30, 30, 36))
    for i, s in enumerate(sheets): big.paste(s, (i * tw, 0))
    big.save('/tmp/claude-0/-home-claude/b2fe60cb-fd40-5a94-8ee2-7d1a501fd998/scratchpad/aurora.png'); print(big.size)
