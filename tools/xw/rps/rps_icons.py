# Rock / paper / scissors hand icons for client/party/RpsScreen (64x64, drawn at 4x and smoothed down).
from PIL import Image, ImageDraw, ImageFilter
import sys, os
OUT = sys.argv[1]
S = 4; N = 64 * S
SKIN, SHADE, LINE, NAIL = (238, 190, 140, 255), (206, 150, 104, 255), (70, 40, 28, 255), (250, 214, 186, 255)
SLEEVE, SLEEVE_D = (70, 110, 200, 255), (44, 70, 140, 255)

def sc(v): return [int(x * S) for x in v]

def rr(d, box, r, fill, w=2.2):
    d.rounded_rectangle(sc(box), radius=int(r * S), fill=LINE)
    b = [box[0] + w, box[1] + w, box[2] - w, box[3] - w]
    d.rounded_rectangle(sc(b), radius=int(max(1, r - w) * S), fill=fill)

def finger(d, x, top, bottom, wdt=8.5):
    rr(d, (x, top, x + wdt, bottom), wdt / 2, SKIN)
    d.rounded_rectangle(sc((x + 2.6, top + 2.4, x + wdt - 2.6, top + 6.2)), radius=int(1.6 * S), fill=NAIL)

def sleeve(d):
    rr(d, (18, 50, 46, 64.5), 2, SLEEVE)
    d.rectangle(sc((20.5, 52.5, 43.5, 55)), fill=SLEEVE_D)

def rock(d):
    sleeve(d)
    rr(d, (12, 20, 52, 54), 10, SKIN)
    for i in range(3):  # knuckle creases
        x = 20 + i * 9.5
        d.line(sc((x, 22.5, x, 31)), fill=SHADE, width=int(1.6 * S))
    d.line(sc((15, 33, 49, 33)), fill=SHADE, width=int(1.4 * S))
    rr(d, (10, 33, 34, 44), 5.5, SKIN)  # thumb across
    d.line(sc((14, 38.5, 30, 38.5)), fill=SHADE, width=int(1.2 * S))

def paper(d):
    sleeve(d)
    for i, (x, t) in enumerate([(14, 13), (23, 7), (32, 6), (41, 11)]):
        finger(d, x, t, 40)
    rr(d, (13, 28, 51, 55), 8, SKIN)  # palm
    d.line(sc((20, 44, 44, 41)), fill=SHADE, width=int(1.3 * S))
    rr(d, (2, 30, 22, 40), 5, SKIN)  # thumb out to the side
    d.rounded_rectangle(sc((4.2, 32.4, 8.6, 37.6)), radius=int(1.6 * S), fill=NAIL)

def scissors(d):
    sleeve(d)
    # two fingers in a V
    for ang, cx in ((20, 26), (-20, 39)):
        f = Image.new("RGBA", (N, N), (0, 0, 0, 0)); fd = ImageDraw.Draw(f)
        finger(fd, cx - 4.5, 3, 36, 9)
        f = f.rotate(ang, center=(cx * S, 36 * S), resample=Image.BICUBIC)
        d._image.alpha_composite(f)
    rr(d, (13, 28, 51, 55), 10, SKIN)  # fist under them
    for i in range(2):
        x = 33 + i * 8.5
        d.line(sc((x, 31, x, 38)), fill=SHADE, width=int(1.5 * S))
    rr(d, (11, 38, 34, 48), 5, SKIN)  # thumb tucked
    d.line(sc((15, 43, 30, 43)), fill=SHADE, width=int(1.1 * S))

def card_back(d):
    rr(d, (8, 6, 56, 58), 8, (60, 56, 90, 255))
    d.text((0, 0), "")
    # a big "?" from shapes
    d.arc(sc((22, 14, 42, 34)), start=200, end=90, fill=(255, 210, 74, 255), width=int(5 * S))
    d.line(sc((32, 34, 32, 41)), fill=(255, 210, 74, 255), width=int(5 * S))
    d.ellipse(sc((29, 45, 35, 51)), fill=(255, 210, 74, 255))

for name, fn in (("rock", rock), ("paper", paper), ("scissors", scissors), ("unknown", card_back)):
    im = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    fn(ImageDraw.Draw(im))
    im = im.resize((64, 64), Image.LANCZOS)
    im.save(os.path.join(OUT, f"rps_{name}.png"))
print("ok")
