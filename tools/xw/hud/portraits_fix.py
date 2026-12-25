# Two repairs to the finished HUD portraits, without rebuilding them:
#  - "damage1" (a big hit) was made from the damage OVERLAY alone, so the face was a hole: it's the hurt face with the overlay's scratches on it.
#  - Kill's and Keita's blink and hurt had their eye highlight (a white plus) left on the closed lids: painted over from the repaired faces.
from PIL import Image
import glob, os
R = os.path.dirname(os.path.abspath(__file__)) + '/../../../src/main/resources/assets/xenowarriors/textures/'
H, C = R + 'gui/hud/', R + 'entity/character/'
def box(bare):                                   # where the 32x32 face sits in the 128px picture: left, top, one face pixel's size
    f = (128 if bare else 106) * 1.02 / 1.32
    return 64 - f / 2, 64 - f / 2 + f * 0.35 / 8, f / 32
for ch in ('kill', 'keita'):
    for ex in ('blink', 'hurt'):
        f = Image.open(C + ch + f'_face_{ex}.png').convert('RGBA'); sk = f.getpixel((16, 12)); sl = sum(sk[:3])
        for b in ('', '_bare'):
            n = H + f'portrait_{ch}_{ex}{b}.png'; im = Image.open(n).convert('RGBA'); x0, y0, k = box(b != '')
            for y in range(128):
                for x in range(128):
                    u, v = int((x - x0) / k), int((y - y0) / k); p = im.getpixel((x, y))
                    if (4 <= u <= 8 or 21 <= u <= 25) and 14 <= v <= 18 and sum(p[:3]) > sl + 12:
                        q = f.getpixel((u, v)); im.putpixel((x, y), q[:3] + (p[3],)) if q[3] else None
            im.save(n)
for n in sorted(glob.glob(H + 'portrait_*_damage1*.png')):
    bare = n.endswith('_bare.png'); ch = os.path.basename(n)[9:].split('_damage1')[0]
    hurt, ov = n.replace('_damage1', '_hurt'), C + ch + '_face_damage1.png'
    im = Image.open(hurt).convert('RGBA')
    if os.path.exists(ov):
        o = Image.open(ov).convert('RGBA'); x0, y0, k = box(bare)
        for y in range(128):
            for x in range(128):
                u, v = int((x - x0) / k), int((y - y0) / k)
                if x < x0 or y < y0 or not (0 <= u < 32 and 0 <= v < 32) or (x - 64) ** 2 + (y - 64) ** 2 > (63 if bare else 52) ** 2: continue
                c = o.getpixel((u, v))
                if c[3]:
                    p = im.getpixel((x, y)); a = c[3] / 255
                    im.putpixel((x, y), tuple(round(p[i] * (1 - a) + c[i] * a) for i in range(3)) + (p[3],))
    im.save(n)
