"""Base Kit item icons: a rolled blueprint with a little picture of the base on it."""
import sys
from PIL import Image
D = sys.argv[1]
PAPER, LINE, EDGE, ROLL = (60, 110, 200, 255), (225, 240, 255, 255), (30, 60, 130, 255), (200, 170, 110, 255)
PICS = {
    "cabin": ["....#....", "...###...", "..#####..", ".#######.", "..#...#..", "..#.#.#..", "..#.#.#.."],
    "sky_island": ["...#.....", "..###....", "..#.#....", "#######..", ".#####...", "..###....", "...#....."],
    "village": ["#....#...", "##..###..", "##..#.#..", ".........", "...#.....", "..###.#..", "..#.###.."],
    "castle": ["#.#...#.#", "###.#.###", "#########", "#########", "###...###", "###...###", "###...###"],
}
for k, pic in PICS.items():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(2, 14):
        for x in range(2, 14):
            im.putpixel((x, y), EDGE if x in (2, 13) or y in (2, 13) else PAPER)
    for y in range(1, 15):
        im.putpixel((1, y), ROLL); im.putpixel((14, y), ROLL)
    for r, row in enumerate(pic):
        for c, ch in enumerate(row):
            if ch == "#": im.putpixel((3 + c + 1, 4 + r), LINE)
    im.save(D + "/base_kit_%s.png" % k)
print("ok")
