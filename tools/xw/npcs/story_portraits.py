"""Story dialogue portraits (textures/gui/story/portrait_<key>.png, 64x64) for story people: their head and shoulders
from their NPC model, on a dark backdrop. Run: python3 story_portraits.py key [key...]"""
import sys, json
sys.path.insert(0, '/home/claude/xw/ultima')
import ultima as U
from PIL import Image
RES = '/home/claude/xeno-warriors-mod/src/main/resources/assets/xenowarriors/'
# people who are a playable character in one of their looks (key -> model, skin, face): Aniri is Ultima's "aniri" look
CHAR = {'aniri': ('ultima_aniri', 'ultima_aniri', 'ultima')}
# story people drawn with one of the townsfolk's looks (key -> that look)
LOOK = {'brinta': 'woman', 'gracie': 'redhair', 'euphoria': 'girl', 'examiner': 'briefcase', 'council': 'briefcase', 'skylander_guy': 'messy',
        'sku': 'briefcase', 'genezer': 'messy', 'lead_chef': 'woman', 'luma': 'woman', 'kiara': 'redhair', 'injuri': 'woman', 'notad': 'capboy',
        'village_girl': 'girl'}
for key in sys.argv[1:]:
    if key in CHAR:
        m, sk, fc = CHAR[key]
        mj = json.load(open(RES + f'models/detail/{m}.json'))
        T = RES + 'textures/entity/character/'
        im = U.preview(mj, Image.open(T + sk + '.png').convert('RGBA'), Image.open(T + sk + '_details.png').convert('RGBA'),
                       Image.open(T + fc + '_face.png').convert('RGBA'), yaws=(18,), scale=8).convert('RGBA')
    else:
        k = LOOK.get(key, key)
        mj = json.load(open(RES + f'models/detail/npc/{k}.json'))
        T = RES + 'textures/entity/npc/'
        im = U.preview(mj, Image.open(T + k + '.png').convert('RGBA'), Image.open(T + k + '_details.png').convert('RGBA'),
                       Image.open(T + k + '_face.png').convert('RGBA'), yaws=(18,), scale=8).convert('RGBA')
    bb = im.getbbox() if False else None
    W, H = im.size
    # the head: the top of the figure (find the first non-background row)
    px = im.load(); bg = px[1, 1]
    top = next(y for y in range(H) if any(px[x, y] != bg for x in range(0, W, 2)))
    side = int(W * 0.5)
    cx = W // 2
    crop = im.crop((cx - side // 2, max(0, top - 4), cx + side // 2, max(0, top - 4) + side)).resize((64, 64), Image.LANCZOS)
    out = Image.new('RGB', (64, 64), (28, 24, 34)); out.paste(crop, (0, 0), crop)
    out.save(RES + f'textures/gui/story/portrait_{key}.png'); print(key, im.size, top)
