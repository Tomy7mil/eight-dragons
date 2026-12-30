"""python3 mobs.py <folder for previews> [names]: writes rigs, skins, eggs, loot and tags of the creatures of the Echo."""
import json, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
from life import *
import life
import life_soft
import life_dread
from ground import plant
try: import life_great  # noqa: F401
except ImportError as e: print(e)
OUT = Path(__file__).resolve().parents[2] / 'deep/src/main/resources/assets/dragon_deep'


MC, D, O, L = 'minecraft:', 'dragon_deep:', 'olympus_wrath:', 'dragon_relics:'; DATA = Path(__file__).resolve().parents[2] / 'deep/src/main/resources/data'
# element, egg: shell, marks, emblem; what it leaves: (item, from, to) or (item, chance)
MOBS = {
    'listener': ('ice', '10303e', '2ee0e4', ['#.....#', '##...##', '#.###.#', '.#####.', '..###..', '..#.#..', '...#...'], [(D + 'resonant_shard', 0, 2), (MC + 'bone', 0, 2), (MC + 'echo_shard', 0.09)]),
    'bone_gnawer': ('earth', 'ac9a7c', '4c3034', ['.#...#.', '#.....#', '.#####.', '#######', '.#####.', '#######', '.#####.'], [(MC + 'bone', 1, 4), (D + 'titan_bone', 0, 2), (O + 'obol', 0, 2)]),
    'chorister': ('ice', '1a223c', 'f2ce6c', ['#.#.#.#', '#.#.#.#', '.#####.', '.#...#.', '.#.o.#.', '.#####.', '#######'], [(D + 'resonant_shard', 1, 3), (L + 'relic_dust', 0, 1), (D + 'pure_note', 0.06)]),
    'bell_golem': ('earth', '37456a', 'ce9c3a', ['...#...', '..###..', '.#####.', '.#####.', '#######', '#######', '...#...'], [(MC + 'gold_nugget', 2, 8), (D + 'resonant_shard', 1, 3), (O + 'obol', 0, 3), (D + 'pure_note', 0.09)]),
    'crystal_urchin': ('lightning', '4a2460', 'f8c4fc', ['#..#..#', '.#.#.#.', '..###..', '###o###', '..###..', '.#.#.#.', '#..#..#'], [(MC + 'amethyst_shard', 1, 3), (D + 'resonant_shard', 0, 1)]),
    'lamp_moth': ('wind', 'b8c4d4', 'f8b848', ['##...##', '#######', '.#####.', '..#o#..', '.#####.', '#######', '##...##'], [(D + 'hush_silk', 0, 2)]),
    'bell_snail': ('earth', 'ce9c3a', '6a8290', ['..##...', '.####..', '######.', '######.', '#######', '.######', '#######'], [(MC + 'gold_nugget', 1, 4), (MC + 'slime_ball', 0, 2)]),
    'sigh': ('water', '4c84cc', 'c8ecff', ['..###..', '.#####.', '#######', '#######', '#.#.#.#', '#.#.#.#', '.#.#.#.'], [(D + 'hush_silk', 0, 1), (MC + 'glow_ink_sac', 0, 1)]),
    'lantern_stag': ('plant', '445872', 'ffe08c', ['#.#.#.#', '.##.##.', '..#.#..', '..###..', '..###..', '..###..', '...#...'], [(MC + 'leather', 0, 2), (D + 'lamp_fruit', 0, 2)]),
    'still_one': ('ice', '12161e', 'b0a99f', ['..###..', '.#####.', '.##o##.', '.#####.', '..###..', '.#####.', '#..#..#'], [(D + 'resonant_shard', 2, 5), (D + 'pure_note', 0.5), (L + 'relic_dust', 1, 3)]),
    'hondura': ('ice', '0a1a26', 'a8fff4', ['#..#..#', '##.#.##', '.#####.', '#######', '#.o.o.#', '#######', '.#.#.#.'], [])}


def put(path, data): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(data, indent=1) + '\n')


def data():
    by = {}
    for n, (element, shell, marks, emblem, drops) in MOBS.items():
        by.setdefault(element, []).append(D + n); egg = f'dragon_deep:item/{n}_spawn_egg'; put(OUT / f'items/{n}_spawn_egg.json', {'model': {'type': 'minecraft:model', 'model': egg}}); put(OUT / f'models/item/{n}_spawn_egg.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': egg}})
        if not drops: continue
        some = lambda item, lo, hi: {'type': 'minecraft:item', 'name': item, 'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}, {'type': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}]}
        put(DATA / f'dragon_deep/loot_table/entities/{n}.json', {'type': 'minecraft:entity', 'pools': [{'rolls': 1, 'entries': [some(*q)]} if len(q) == 3 else {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': q[0]}], 'condition': {'type': 'minecraft:all_of', 'terms': [{'type': 'minecraft:killed_by_player'}, {'type': 'minecraft:random_chance', 'chance': q[1]}]}} for q in drops]})
    for e, names in by.items(): put(DATA / f'iceandfire/tags/entity_type/element/{e}.json', {'values': names})
    put(DATA / 'c/tags/entity_type/bosses.json', {'values': [D + 'hondura']})
    put(DATA / 'dragon_heroes/tags/entity_type/no_rim.json', {'values': [D + n for n in MOBS if n != 'hondura']}); put(DATA / 'dragon_heroes/tags/entity_type/no_level.json', {'values': [D + 'still_one']})
    for g in ('firm', 'gods'): put(DATA / f'dragon_heroes/tags/entity_type/{g}.json', {'values': [D + 'hondura']})
    import items; items.D = OUT / 'textures/item'; items.D.mkdir(parents=True, exist_ok=True); items.MOBS = {n: (m[1], m[2], m[3]) for n, m in MOBS.items()}; items.COVER = {}; items.eggs()


def look(r, path, zoom=None, moves=None):
    r.settle(); r.paint(); q = dict(size=(420, 340), zoom=zoom); V = [r.render(y, p, **q) for y, p in ((28, 10), (90, 6), (205, 18))]
    L = [m for m in (moves or r.anims) if m in r.anims and m not in ('idle',)][:9]; w = 210; out = Image.new('RGB', (1260, 340 + 150 * ((len(L) * 3 + 5) // 6)), (74, 82, 96)); [out.paste(im, (420 * i, 0)) for i, im in enumerate(V)]
    lo = [min(b['lo'][k] for b in r.boxes) for k in range(3)]; hi = [max(b['lo'][k] + b['size'][k] for b in r.boxes) for k in range(3)]; z = 0.72 * w / max(hi[k] - lo[k] for k in range(3)); c = [(lo[k] + hi[k]) / 2 for k in range(3)]
    for i, m in enumerate(L):
        T = r.anims[m]['len']
        for k, f in enumerate((0.25, 0.45, 0.7)): out.paste(r.render(40, 10, (w, 150), r.pose(m, T * f), z, c), (((i * 3 + k) % 6) * w, 340 + ((i * 3 + k) // 6) * 150))
    out.save(path)


if __name__ == '__main__':
    data(); out = Path(sys.argv[1]) if len(sys.argv) > 1 else None
    for n in sys.argv[2:] or list(ALL):
        r = plant(ALL[n]()); r.save(OUT, ('flame',) if n == 'lantern_stag' else ()); print(r.name, r.tex, len(r.boxes), 'boxes', len(r.bones), 'bones', ' '.join(f'{k}:{v["len"]}' for k, v in r.anims.items()))
        if out: look(plant(ALL[n]()), out / f'deep_{n}.png')
