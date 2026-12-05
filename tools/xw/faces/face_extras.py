"""Extra expressions and alternate faces for every character's face set (Dec 2026, the user's ask): made from each set's
own faces with a small mark added, so they fit every style (normal and drawn faces, forms, outfits' faces).
New expressions:      sweat (calm + a sweat drop), nervous (surprised + sweat), teary (sad + tears),
                      irritated (annoyed + an anger vein), flustered (blush + sweat)
Alternates (<expr>_b): happy_b (+blush), grin_b (+sparkle), excited_b (+sparkle), fierce_b (+vein), shout_b (+vein),
                      focused_b (+sweat), concentrate_b (+sweat), determined_b (+sweat), hurt_b (+sweat), sad_b (+tear)
Run: python3 face_extras.py   (every <set>_face_<base>.png in textures/entity/character)"""
import glob, os
from PIL import Image
CH = '/home/claude/xeno-warriors-mod/src/main/resources/assets/xenowarriors/textures/entity/character/'
SW, SWO, SWH = (150, 205, 255), (50, 110, 200), (245, 250, 255)
RED, PINK, TEAR = (215, 30, 40), (240, 120, 140), (120, 185, 255)

def sweat(px, put):
    put(27, 7, SWO); put(26, 8, SWO); put(27, 8, SWH); put(28, 8, SWO); put(26, 9, SW); put(27, 9, SW); put(28, 9, SWO); put(27, 10, SWO)
def vein(px, put):
    for x, y in ((4, 7), (7, 7), (5, 8), (6, 8), (5, 9), (6, 9), (4, 10), (7, 10)): put(x, y, RED)
def blush(px, put):
    for x in (5, 6, 7, 24, 25, 26): put(x, 21, PINK, 0.65)
def tear(px, put):
    for y in (21, 22, 23): put(6, y, TEAR); put(25, y, TEAR)
def sparkle(px, put):
    for x, y in ((27, 11), (26, 12), (28, 12), (27, 13)): put(x, y, (255, 255, 255)); put(27, 12, (255, 240, 150))

MAKE = {'sweat': ('calm', [sweat]), 'nervous': ('surprised', [sweat]), 'teary': ('sad', [tear]), 'irritated': ('annoyed', [vein]), 'flustered': ('blush', [sweat]),
        'happy_b': ('happy', [blush]), 'grin_b': ('grin', [sparkle]), 'excited_b': ('excited', [sparkle]), 'fierce_b': ('fierce', [vein]), 'shout_b': ('shout', [vein]),
        'focused_b': ('focused', [sweat]), 'concentrate_b': ('concentrate', [sweat]), 'determined_b': ('determined', [sweat]), 'hurt_b': ('hurt', [sweat]), 'sad_b': ('sad', [tear])}

def apply(src, dst, marks):
    im = Image.open(src).convert('RGBA'); px = im.load(); s = im.width // 64
    def put(x, y, c, a=1.0):
        for dy in range(s):
            for dx in range(s):
                X, Y = x * s + dx, y * s + dy
                o = px[X, Y]
                if o[3] == 0 and a < 1: continue
                px[X, Y] = tuple(int(o[i] * (1 - a) + c[i] * a) for i in range(3)) + (255,)
    for m in marks: m(px, put)
    im.save(dst)

n = 0
sets = sorted({os.path.basename(f)[:-len('_face_calm.png')] for f in glob.glob(CH + '*_face_calm.png')})
for st in sets:
    for new, (base, marks) in MAKE.items():
        src = CH + f'{st}_face_{base}.png'
        if not os.path.exists(src): continue
        apply(src, CH + f'{st}_face_{new}.png', marks); n += 1
print(len(sets), 'sets', n, 'faces')
