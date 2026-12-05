"""Exports the Dec 2026 outfits (character textures) and story people (NPC looks) from sp_chars.py."""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
import sp_chars as S
sys.path.insert(0, '/home/claude/xeno-warriors-mod/tools/xw/female'); import slim
RES = S.RES
CH, NPC = RES + 'textures/entity/character/', RES + 'textures/entity/npc/'
OUTFITS = ['max_gov', 'kyle_gov', 'zane_s3', 'technica_s2kyle', 'technica_gov', 'stevie_s3', 'garry_s3', 'lexy_s3', 'lexy_s3fused']
GIRLS = {'technica_s2kyle', 'technica_gov', 'lexy_s3', 'lexy_s3fused', 'lovery', 'moon_goddess', 'hannah'}
PEOPLE = ['kyle_clone', 'tree_demon', 'lovery', 'moon_goddess', 'hannah', 'barry']
which = sys.argv[1:]
for key in OUTFITS:
    if which and key not in which: continue
    mj, fit, atlas, skin = S.export(key, RES + f'models/detail/{key}.json')
    skin.save(CH + key + '.png'); atlas.save(CH + key + '_details.png')
    if key in GIRLS: slim.convert(CH + key + '.png')
    print('outfit', key, len(fit.cubes))
for key in PEOPLE:
    if which and key not in which: continue
    mj, fit, atlas, skin = S.export(key, RES + f'models/detail/npc/{key}.json')
    skin.save(NPC + key + '.png'); atlas.save(NPC + key + '_details.png')
    S.face(S.CHARS[key]).save(NPC + key + '_face.png')
    if key in GIRLS: slim.convert(NPC + key + '.png')
    print('npc', key, len(fit.cubes))
