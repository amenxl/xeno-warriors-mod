"""Freedom Fighters Recarnet's people who aren't characters (Dec 2026, from the script - no pictures yet): Komatsu Norio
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

# ================================================================== Komatsu Norio ("the genuine and passionate ultimate disco dancer")
# brown skin; a big round black afro; gold shades; a white disco suit - wide open collar over a red shirt, a gold chain,
# flared trousers - and white platform shoes
KM_W, KM_W2, KM_R, KM_G = '#f4f2ec', '#d8d4ca', '#d42a3a', '#e8c040'
SPECS['komatsu'] = dict(name='Komatsu Norio', skin='#8a5a3a', eyes='#2a1a10', hair=['#141210', '#1e1a16'],
    paint=clothes(KM_W, 12, KM_W, 12, KM_W2, 2, extra=lambda part, face, x, y, W, H, o:
        ((KM_R if face == 'front' and 2 <= x <= 5 and y < 7 else KM_G if face == 'front' and y == 3 and 2 <= x <= 5 else None) if part == 'body' else None)),
    brow=['kkkkkk...', '.......k.'], mouth=['kwwwwwk', '.kkkkk.'], mouth_x=12, mouth_y=23)
def km_fit(f):
    hair(f, '#1e1a16', '#141210', fringe=False, back_len=26.5, side_len=27.0)
    f.add('head', [-5.6, 29.5, -5.0], [5.6, 37.0, 5.6], '#1a1614')                # the afro
    f.add('head', [-4.8, 36.6, -4.2], [4.8, 38.2, 4.8], '#1a1614')
    f.add('head', [-6.2, 28.0, -3.6], [6.2, 34.6, 4.6], '#1a1614')
    for s in (1, -1):                                                              # gold shades
        f.add('head', [s * 0.4 if s > 0 else -3.6, 28.4, -4.75], [3.6 if s > 0 else -0.4, 29.9, -4.35], '#2a2210', {'front': lambda x, y: '#f0d060' if x < .3 and y > .5 else '#5a4410'})
    f.add('head', [-0.5, 29.2, -4.75], [0.5, 29.6, -4.4], KM_G)
    col = lambda x, y: KM_R if .3 < x < .7 and y > .45 else (KM_G if .3 < x < .7 and abs(y - .55) < .05 else KM_W)
    shell(f, 'body', [-4, 11.4, -2], [4, 24, 2], 0.34, KM_W, {'front': col})
    for s in (1, -1):                                                              # the big disco collar
        f.add('body', [s * 1.2 if s > 0 else -3.8, 22.4, -2.7], [3.8 if s > 0 else -1.2, 24.6, -2.3], KM_W, rot=[0, 0, s * 18], origin=[s * 2.5, 23.5, -2.5])
    f.add('body', [-1.6, 19.6, -2.62], [1.6, 20.0, -2.34], KM_G)                   # the chain
    f.add('body', [-4.5, 11.4, -2.5], [4.5, 12.4, 2.5], '#2a2420', {'front': lambda x, y: KM_G if .42 < x < .58 else '#2a2420'})
    f.both('right_arm', [3.55, 12.4, -2.45], [8.45, 24.45, 2.45], KM_W)
    f.both('right_arm', [3.3, 12.0, -2.7], [8.7, 13.6, 2.7], KM_W2)                # flared cuffs
    pants(f, KM_W, 1.8, KM_W2, baggy=0.55)                                        # flares
    shoes(f, '#f8f8f4', '#c8c0b0', 2.6)                                            # platforms
SPECS['komatsu']['fit'] = km_fit

# ================================================================== Gale Manchester Aurora (the President's grandson; "Hohohoho")
# pale; slicked-back blond hair with a curl in front; a royal blue blazer with gold buttons over a white shirt and a red
# cravat; white trousers; brown loafers
GL_B, GL_B2, GL_GOLD = '#2a44b8', '#1e3290', '#e8c040'
SPECS['gale'] = dict(name='Gale Manchester Aurora', skin='#f0d0bc', eyes='#3a6ad8', hair=['#e8c860', '#c8a440'],
    paint=clothes(GL_B, 12, '#f0f0ea', 12, '#6a3a1c', 2, extra=lambda part, face, x, y, W, H, o:
        (('#f6f6f2' if face == 'front' and 3 <= x <= 4 and y < 8 else '#c82a2a' if face == 'front' and 3 <= x <= 4 and y < 10 else
          GL_GOLD if face == 'front' and x == 2 and y in (5, 8) else None) if part == 'body' else None)),
    brow=['.kkkkk...', 'k........'], mouth=['.kkkkk', 'k.....'], mouth_x=13, mouth_y=24)
def gl_fit(f):
    hair(f, '#e8c860', '#c8a440', fringe=False, back_len=26.5, side_len=28.0,
         locks=[([0.6, 32.2, -4.6], [0.25, 0.4, -1], 3.2, 2.4), ([-1.4, 32.6, -4.4], [-0.1, 0.6, -1], 2.4, 2.0)])
    f.add('head', [-4.6, 31.8, -4.6], [4.6, 33.0, 4.8], '#dcbc54')                 # slicked back
    blazer = lambda x, y: ('#f6f6f2' if .4 < x < .6 and y > .55 else '#c82a2a' if .42 < x < .58 and y > .35 else
                           GL_GOLD if abs(x - .3) < .05 and int(y * 8) in (2, 4) else GL_B)
    shell(f, 'body', [-4, 11.2, -2], [4, 24, 2], 0.34, GL_B, {'front': blazer})
    f.add('body', [-1.2, 21.8, -2.66], [1.2, 23.2, -2.3], '#c82a2a')               # the cravat
    f.add('body', [2.4, 20.0, -2.6], [3.4, 20.8, -2.32], '#f6f6f2')                # pocket square
    f.both('right_arm', [3.55, 12.4, -2.45], [8.45, 24.45, 2.45], GL_B)
    f.both('right_arm', [3.45, 12.0, -2.55], [8.55, 12.8, 2.55], '#f6f6f2')
    pants(f, '#f0f0ea', 1.8, baggy=0.25); shoes(f, '#6a3a1c', '#3a1e0c', 1.8)
SPECS['gale']['fit'] = gl_fit

# ================================================================== Jacob Matador (the interrogator)
# tan; neat black hair, a side part; a charcoal vest (one Yuri doesn't recognise) with a teal crest over a black shirt,
# an earpiece; black gloves and trousers, black shoes
JM_V, JM_T = '#3a3c42', '#22c4b0'
SPECS['jacob'] = dict(name='Jacob Matador', skin='#c89270', eyes='#1a2a2a', hair=['#121214', '#1a1a1e'],
    paint=clothes('#18181c', 12, '#1a1a1e', 12, '#101012', 2, extra=lambda part, face, x, y, W, H, o:
        ((JM_V if face in ('front', 'back') and (x < 3 or x > 4) else JM_T if face == 'front' and x == 2 and y == 3 else None) if part == 'body' else
         ('#0e0e10' if part in ('rarm', 'larm') and y >= 10 else None))),
    brow=['kkkkkkk..', '.........'], mouth=['.kkkk.'], mouth_x=13, mouth_y=24)
def jm_fit(f):
    hair(f, '#1a1a1e', '#121214', back_len=27.5, side_len=28.0, locks=[([-1.6, 32.6, -4.4], [0.9, -0.2, -0.3], 5.4, 1.8), ([1.8, 32.4, -4.4], [0.9, -0.4, -0.2], 3.4, 1.6)])
    shell(f, 'body', [-4, 12.0, -2], [4, 24, 2], 0.26, '#18181c')
    vest = lambda x, y: '#18181c' if .4 < x < .6 and y > .4 else (JM_T if abs(x - .27) < .07 and abs(y - .7) < .07 else JM_V)
    shell(f, 'body', [-4, 12.4, -2], [4, 23.4, 2], 0.42, JM_V, {'front': vest})
    f.add('head', [4.5, 27.4, -1.2], [5.3, 29.0, 0.2], '#22c4b0')                  # the earpiece
    f.both('right_arm', [3.55, 12.5, -2.45], [8.45, 24.45, 2.45], '#18181c')
    f.both('right_arm', [3.5, 12.0, -2.5], [8.5, 14.6, 2.5], '#0e0e10')            # gloves
    pants(f, '#1a1a1e', 1.8); shoes(f, '#101012', '#2a2a2e', 1.8)
SPECS['jacob']['fit'] = jm_fit

ORDER = ['komatsu', 'gale', 'jacob']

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
