"""Music disc textures for the Season 7 songs: the Crown for Heroine disc, its label recoloured (ring, label) per song."""
import sys
from PIL import Image
D = sys.argv[1]
SONGS = {
    "athrea_beat": (0xff8ccf, 0x7a2a8c), "fox_king": (0xffa030, 0x8c3a10), "angel_of_death_showcase": (0xf0f0ff, 0x3a3a4a),
    "bounce": (0xa0ff50, 0x2a7a3a), "holy_matrimony_battle": (0xffe08a, 0xe8e0d0), "rap_note": (0x50e0ff, 0x1e3c8c),
    "ranrea_ada": (0xff5ab4, 0x5a1e5a), "ranrea_eyecatcher_jingle": (0xffb4e0, 0xff5ab4), "skybreak_pursuit": (0x8cd2ff, 0x2a5aa0),
    "immortal_sin": (0xff3c3c, 0x3a0a14), "the_blade_within": (0xc8d2dc, 0x5a1e1e), "untitled_song": (0xa0a0a0, 0x505060),
    "updated_demon": (0xc050ff, 0x280a3c), "fighting_ultima": (0x50ff8c, 0x1e3c2a), "jigg_in_ya_boots": (0xd29650, 0x6e3c1e),
    "tonight_its_goin_down": (0x9a6aff, 0x3a1e6e),
}
base = Image.open(D + "/music_disc_crown_for_heroine.png").convert("RGBA")
rgb = lambda c: ((c >> 16) & 255, (c >> 8) & 255, c & 255, 255)
for sid, (a, b) in SONGS.items():
    im = base.copy()
    for y in range(16):
        for x in range(16):
            r, g, bl, al = base.getpixel((x, y))
            hexc = "%02x%02x%02x" % (r, g, bl)
            if hexc in ("ffdc5a", "ffd75a"):
                im.putpixel((x, y), rgb(a) if y >= 5 else (0x22, 0x1e, 0x26, 255))   # (the crown's points go)
            elif hexc == "b41e3c":
                im.putpixel((x, y), rgb(b))
    im.save(D + "/music_disc_%s.png" % sid)
print(len(SONGS))
