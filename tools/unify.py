"""Joins what the generators of every mod write on their own into one world: one tree of advancements that starts at Ice and Fire. Run it after them."""
import json
from pathlib import Path
R = Path(__file__).resolve().parents[1]
TRUNK = 'iceandfire:iceandfire/root'
BRANCHES = ['dungeons/src/main/resources/data/dragon_dungeons/advancement/root.json', 'relics/src/main/resources/data/dragon_relics/advancement/root.json', 'packs/src/main/resources/data/dragon_packs/advancement/root.json',
            'olympus/src/main/resources/data/olympus_wrath/advancement/root.json', 'realms/src/main/resources/data/dragon_realms/advancement/faith/root.json']
for b in BRANCHES:
    p = R / b
    d = json.loads(p.read_text())
    d['display'].pop('background', None)
    p.write_text(json.dumps({'parent': TRUNK} | d, indent=2) + '\n')
# Spartan Weaponry does not know Ice and Fire: the mod that joins both says it
d = json.loads((R / 'spartanweaponry/src/generated/resources/data/spartan_weaponry_unofficial/advancement/root.json').read_text())
d['display'].pop('background', None)
p = R / 'spartanfire/src/main/resources/data/spartan_weaponry_unofficial/advancement/root.json'
p.parent.mkdir(parents=True, exist_ok=True)
p.write_text(json.dumps({'parent': TRUNK} | d, indent=2) + '\n')
print(len(BRANCHES) + 1, 'branches on one tree')
