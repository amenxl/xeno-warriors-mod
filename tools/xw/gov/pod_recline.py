"""The reclining healing pod (Rhalix's, in the Season 2 manga): a white capsule leaning back 45 degrees on a plinth,
green glass over it; whoever's inside lies back in it. Block/item models, blockstate, loot, tags, recipe.
Run: python3 tools/xw/gov/pod_recline.py"""
import json, os
RES = '/home/claude/xeno-warriors-mod/src/main/resources/'
A = RES + 'assets/xenowarriors/'; D = RES + 'data/'
N = 'healing_pod_recline'
TEX = {"particle": "xenowarriors:block/healing_pod_shell", "shell": "xenowarriors:block/healing_pod_shell", "base": "xenowarriors:block/healing_pod_base",
       "glass": "xenowarriors:block/healing_pod_glass", "glow": "xenowarriors:block/healing_pod_glow", "liquid": "xenowarriors:block/healing_pod_liquid"}

def uv(frm, to, d):
    x0, y0, z0 = frm; x1, y1, z1 = to
    c = lambda v: max(0, min(16, round(v, 2)))
    if d in ('north', 'south'): return [c(x0), 0, c(x1), c(min(16, y1 - y0))]
    if d in ('east', 'west'): return [c(z0), 0, c(z1), c(min(16, y1 - y0))]
    return [c(x0), c(z0), c(x1), c(z1)]

def el(frm, to, t, rot=None):
    e = {"from": frm, "to": to, "faces": {d: {"texture": "#" + t, "uv": uv(frm, to, d)} for d in ('north', 'south', 'east', 'west', 'up', 'down')}}
    if rot: e["rotation"] = rot
    return e

# the capsule stands z 4..12 before it's leant back 45 degrees about its back-bottom edge (it leans away from the front)
LEAN = {"angle": 45, "axis": "x", "origin": [8, 4, 12]}
frame = [
    el([-1, 0, -1], [17, 4, 17], 'base'),                          # the plinth
    el([3, 4, 12], [13, 10, 22], 'shell'),                         # the support under the capsule's back
    el([1, 4, 9], [15, 31, 12], 'shell', LEAN),                    # the capsule's back shell
    el([2, 6, 8.5], [14, 29, 9], 'glow', LEAN),                    # the glowing bed in it
    el([1, 4, 3], [15, 6, 12], 'shell', LEAN),                     # foot cap
    el([1, 29, 3], [15, 31, 12], 'shell', LEAN),                   # head cap
    el([0.5, 5, 3.5], [1.5, 30, 11.5], 'shell', LEAN), el([14.5, 5, 3.5], [15.5, 30, 11.5], 'shell', LEAN),   # side rims
]
glass = [el([1.5, 6, 3], [14.5, 29, 4], 'glass', LEAN), el([3, 8, 2.2], [13, 27, 3], 'glass', LEAN)]   # the green glass dome over the front
liquid = [el([1.6, 6.2, 4.1], [14.4, 28.8, 8.4], 'liquid', LEAN)]

def model(els):
    return {"parent": "block/block", "render_type": "minecraft:translucent", "ambientocclusion": False, "textures": TEX, "elements": els}
os.makedirs(A + 'models/block', exist_ok=True)
json.dump(model(frame), open(A + f'models/block/{N}.json', 'w'), indent=1)
json.dump(model(glass), open(A + f'models/block/{N}_glass.json', 'w'), indent=1)
json.dump(model(liquid), open(A + f'models/block/{N}_liquid.json', 'w'), indent=1)
json.dump({"textures": {"particle": "xenowarriors:block/healing_pod_shell"}}, open(A + f'models/block/{N}_upper.json', 'w'), indent=1)
json.dump({"parent": f"xenowarriors:block/{N}", "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, -3, 0], "scale": [0.4, 0.4, 0.4]},
           "ground": {"scale": [0.3, 0.3, 0.3]}, "fixed": {"scale": [0.45, 0.45, 0.45]}, "thirdperson_righthand": {"rotation": [75, 45, 0], "scale": [0.3, 0.3, 0.3]},
           "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.3, 0.3, 0.3]}}}, open(A + f'models/item/{N}.json', 'w'), indent=1)
mp = []
for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
    mp.append({"when": {"half": "lower", "facing": f}, "apply": {"model": f"xenowarriors:block/{N}", "y": y}})
    mp.append({"when": {"half": "lower", "facing": f, "open": "false"}, "apply": {"model": f"xenowarriors:block/{N}_glass", "y": y}})
    mp.append({"when": {"half": "lower", "facing": f, "occupied": "true", "open": "false"}, "apply": {"model": f"xenowarriors:block/{N}_liquid", "y": y}})
    mp.append({"when": {"half": "upper", "facing": f}, "apply": {"model": f"xenowarriors:block/{N}_upper", "y": y}})
json.dump({"multipart": mp}, open(A + f'blockstates/{N}.json', 'w'), indent=1)
loot = {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"xenowarriors:{N}"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}, {"condition": "minecraft:block_state_property", "block": f"xenowarriors:{N}", "properties": {"half": "lower"}}]}]}
json.dump(loot, open(D + f'xenowarriors/loot_tables/blocks/{N}.json', 'w'), indent=1)
json.dump({"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "xenowarriors:healing_pod"}, {"item": "minecraft:white_wool"}],
           "result": {"item": f"xenowarriors:{N}"}}, open(D + f'xenowarriors/recipes/{N}.json', 'w'), indent=1)
for tag in ('mineable/pickaxe', 'needs_diamond_tool'):
    p = D + f'minecraft/tags/blocks/{tag}.json'
    raw = open(p).read()
    d = json.loads(raw)
    if f"xenowarriors:{N}" not in d["values"]:
        d["values"].append(f"xenowarriors:{N}")
        open(p, 'w').write(json.dumps(d, indent=1) if raw.startswith('{\n') else json.dumps(d))   # (as it was laid out)
print('ok')
