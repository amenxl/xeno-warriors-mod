"""Makes both healing pods bigger (December '26), so a DragonMineZ buffed form (up to 1.5x tall, about 2.7 blocks) fits:
- the upright pod: 1.18x wider, its plinth and roof thinner and the tank taller - 3 blocks in all, 2.69 blocks inside;
- the reclining pod: its capsule 1.62x longer (2.75 blocks) and 1.2x wider, its plinth and the strut under it bigger;
  the capsule's cubes go into the upper half's models (a model's cubes can't reach past 2 blocks up), so its glass and
  liquid now hang off the upper half (blockstates/healing_pod_recline.json).
Run once (it marks the models it did)."""
import json, os
D = os.path.join(os.path.dirname(__file__), '../../../src/main/resources/assets/xenowarriors/')
M = D + 'models/block/'
MARK = 'scaled bigger (tools/xw/blocks/pod_scale.py)'

def load(n): return json.load(open(M + n + '.json'))
def save(n, m): m['credit'] = MARK; json.dump(m, open(M + n + '.json', 'w'), indent=1)

def r2(v): return round(v, 4)

# ---- the upright pod: lower (0..) and upper (+16) models as one column
SX = 1.18
def fy(y):                                        # plinth 0..3 -> 0..2.5, tank 3..38 -> 2.5..45.5, roof 38..45 -> 45.5..48
    if y <= 3: return y * 2.5 / 3
    if y <= 38: return 2.5 + (y - 3) * 43 / 35
    return 45.5 + (y - 38) * 2.5 / 7
def fx(x): return 8 + (x - 8) * SX

for n, up in [('healing_pod', 0), ('healing_pod_doors', 0), ('healing_pod_glass', 0), ('healing_pod_liquid', 0),
              ('healing_pod_top', 16), ('healing_pod_doors_top', 16), ('healing_pod_glass_top', 16), ('healing_pod_liquid_top', 16)]:
    m = load(n)
    if m.get('credit') == MARK: continue
    for e in m['elements']:
        for k in ('from', 'to'):
            x, y, z = e[k]
            e[k] = [r2(fx(x)), r2(fy(y + up) - up), r2(fx(z))]
        if 'rotation' in e:
            o = e['rotation']['origin']; e['rotation']['origin'] = [r2(fx(o[0])), r2(fy(o[1] + up) - up), r2(fx(o[2]))]
        for k in ('from', 'to'):
            assert all(-16 <= c <= 32 for c in e[k]), (n, e[k])
    save(n, m)

# ---- the reclining pod
PIV = (8, 4, 12)
LEN, WID = 1.62, 1.2
def cap(p): return [r2(PIV[0] + (p[0] - PIV[0]) * WID), r2(PIV[1] + (p[1] - PIV[1]) * LEN), r2(PIV[2] + (p[2] - PIV[2]) * WID)]
def shifted(e):                                   # into the upper half's model: 16 lower
    for k in ('from', 'to'): e[k] = [e[k][0], r2(e[k][1] - 16), e[k][2]]
    if 'rotation' in e: o = e['rotation']['origin']; e['rotation']['origin'] = [o[0], r2(o[1] - 16), o[2]]
    for k in ('from', 'to'): assert all(-16 <= c <= 32 for c in e[k]), e[k]
    return e

body = load('healing_pod_recline')
if body.get('credit') != MARK:
    upper = load('healing_pod_recline_upper')
    stay, move = [], []
    for e in body['elements']:
        if 'rotation' in e:                       # the capsule
            e['from'], e['to'] = cap(e['from']), cap(e['to'])
            move.append(shifted(e))
        elif e['to'][1] <= 4:                     # the plinth: wider
            e['from'] = [r2(8 + (e['from'][0] - 8) * 1.25), e['from'][1], r2(8 + (e['from'][2] - 8) * 1.25)]
            e['to'] = [r2(8 + (e['to'][0] - 8) * 1.25), e['to'][1], r2(8 + (e['to'][2] - 8) * 1.25)]
            stay.append(e)
        else:                                     # the strut under the capsule's back: taller, further back
            e['to'] = [e['to'][0], 14, 30]
            stay.append(e)
    body['elements'] = stay
    upper['textures'] = {**body.get('textures', {}), **upper.get('textures', {})}
    upper['elements'] = upper.get('elements', []) + move
    save('healing_pod_recline', body); save('healing_pod_recline_upper', upper)
    for n in ('healing_pod_recline_glass', 'healing_pod_recline_liquid'):
        m = load(n)
        for e in m['elements']:
            e['from'], e['to'] = cap(e['from']), cap(e['to'])
            shifted(e)
        save(n, m)
    bs = json.load(open(D + 'blockstates/healing_pod_recline.json'))
    for p in bs['multipart']:
        if p['apply']['model'].endswith(('_recline_glass', '_recline_liquid')): p['when']['half'] = 'upper'
    json.dump(bs, open(D + 'blockstates/healing_pod_recline.json', 'w'), indent=1)
print('done')
