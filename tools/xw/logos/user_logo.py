"""A logo the user sent (on a dark background) -> a 256x128 transparent gui logo.
Run: python3 -I tools/xw/logos/user_logo.py <picture> <out.png> [dark threshold]"""
import sys, numpy as np
from PIL import Image
from scipy import ndimage
src, out = sys.argv[1], sys.argv[2]
th = float(sys.argv[3]) if len(sys.argv) > 3 else 40
a = np.asarray(Image.open(src).convert("RGB")).astype(float)
m = a.max(axis=2)
lab, _ = ndimage.label(m < th)                                   # the dark background, reached from the edges
edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
bg = np.isin(lab, list(edge))
dist = ndimage.distance_transform_edt(bg)
alpha = np.where(bg, np.clip(1 - dist / 6, 0, 1) * np.clip((m - 8) / 40, 0, 1), 1.0)   # (its glow fades out)
im = Image.fromarray(np.dstack([a, alpha * 255]).astype(np.uint8), "RGBA")
im = im.crop(im.getbbox())
s = min(256 / im.width, 128 / im.height)
n = im.resize((int(im.width * s), int(im.height * s)), Image.LANCZOS)
c = Image.new("RGBA", (256, 128), (0, 0, 0, 0)); c.paste(n, ((256 - n.width) // 2, (128 - n.height) // 2), n); c.save(out)
