"""Home Key icon: a gold key whose bow is a little house."""
import sys
from PIL import Image
D = sys.argv[1]
G, L, S, R, W = (230, 180, 50, 255), (255, 225, 120, 255), (150, 100, 20, 255), (200, 60, 50, 255), (90, 50, 20, 255)
PIC = [
    "......SS........",
    ".....SRRS.......",
    "....SRRRRS......",
    "...SRRRRRRS.....",
    "..SRRRRRRRRS....",
    "...SGLGGLGS.....",
    "...SGLGWGGS.....",
    "...SGGGWGGS.....",
    "...SSSSSSSS.....",
    "......SGS.......",
    "......SGLS......",
    "......SGS.......",
    "......SGLLS.....",
    "......SGS.......",
    "......SGLS......",
    ".......S........",
]
C = {"S": S, "G": G, "L": L, "R": R, "W": W}
im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
for y, row in enumerate(PIC):
    for x, ch in enumerate(row):
        if ch in C: im.putpixel((x, y), C[ch])
im.save(D + "/home_key.png")
print("ok")
