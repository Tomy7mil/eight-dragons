"""mobs.py <folder for the previews> [names]: writes the creatures that are named, or all: rigs, textures, eggs, loot and tags.
The boxes, the materials and the moves are those of tools/olympus_art."""
import json, math, sys
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2]; sys.path[:0] = [str(ROOT / 'tools/olympus_art'), str(Path(__file__).resolve().parent)]
import numpy as np
import rig
rig.OUT = ROOT / 'dungeons/src/main/resources/assets/dragon_dungeons'
import items
from creatures import ALL
from rig import hexc
ALL.clear()
import mobs_chest, mobs_crypt, mobs_wild, mobs_deep, mobs_tower, mobs_props  # noqa: E402,F401  they fill the list

ID = 'dragon_dungeons'; DATA = ROOT / 'dungeons/src/main/resources/data'; O = 'olympus_wrath:'; MC = 'minecraft:'
# element, (shell, marks) of the egg and its emblem, loot: (item, from, to) or (item, chance)
MOBS = {
    'bone_guard': ('earth', '6e5a44', 'f0e4c4', ['#######', '#.....#', '#.#.#.#', '#..#..#', '#.###.#', '.#...#.', '..###..'], [(MC + 'bone', 0, 2), (O + 'obol', 0, 1)]),
    'ghoul': ('plant', '5e6a5a', 'c8d8a0', ['#.....#', '##...##', '#######', '#o###o#', '#######', '.#.#.#.', '.#.#.#.'], [(MC + 'rotten_flesh', 0, 2), (MC + 'bone', 0, 1)]),
    'necromancer': ('ice', '1c1830', '3fe0d0', ['..###..', '.#####.', '#oo#oo#', '#######', '.##.##.', '.#####.', '..#.#..'], [(O + 'shade_essence', 0, 1), (MC + 'bone', 1, 3), (O + 'obol', 0, 2)]),
    'frost_knight': ('ice', '3a5a86', 'dff6ff', ['#..#..#', '.#.#.#.', '..###..', '###o###', '..###..', '.#.#.#.', '#..#..#'], [(MC + 'packed_ice', 1, 2), (MC + 'iron_nugget', 2, 6), (O + 'obol', 0, 2)]),
    'ice_wraith': ('ice', '7ab8e0', 'ffffff', ['...#...', '..###..', '..#o#..', '.#####.', '..###..', '...#...', '...#...'], [(MC + 'blue_ice', 0, 1), (MC + 'snowball', 1, 4)]),
    'thornling': ('plant', '3e6a28', 'e84a6a', ['#..#..#', '.#.#.#.', '..###..', '##ooo##', '..###..', '.#.#.#.', '#..#..#'], [(MC + 'stick', 0, 1), (MC + 'sweet_berries', 0, 1)]),
    'root_shaman': ('plant', '4a3420', '9ae04a', ['#.....#', '##...##', '.#####.', '.#o#o#.', '.#####.', '.##.##.', '..###..'], [(MC + 'hanging_roots', 0, 2), (MC + 'glow_berries', 0, 2), (O + 'obol', 0, 1)]),
    'royal_mummy': ('earth', 'c8b080', '2a62c8', ['.#####.', '#######', '##o#o##', '#.###.#', '#.#.#.#', '#..#..#', '...#...'], [(MC + 'paper', 0, 2), (MC + 'gold_nugget', 1, 5), (O + 'obol', 0, 2)]),
    'scorpion': ('earth', '8a5424', 'ffd070', ['..###..', '.#...#.', '.....#.', '..####.', '.#####.', '#.#.#.#', '#.....#'], [(MC + 'spider_eye', 0, 1), (MC + 'string', 0, 1), (MC + 'gold_nugget', 0, 2)]),
    'slag_golem': ('fire', '2a2426', 'ff8a1e', ['##...##', '#######', '.#o#o#.', '.#####.', '##ooo##', '.#####.', '.##.##.'], [(MC + 'magma_cream', 0, 2), (MC + 'iron_nugget', 2, 7), (O + 'obol', 0, 2)]),
    'forge_imp': ('fire', '9a2e1c', 'ffd040', ['...##..', '..#....', '..###..', '.#####.', '#######', '.#####.', '..###..'], [(MC + 'gunpowder', 0, 2), (MC + 'coal', 0, 1)]),
    'void_stalker': ('lightning', '120a1e', 'b05cff', ['#..#..#', '#..#..#', '.#.#.#.', '.##o##.', '..###..', '..#.#..', '.#...#.'], [(MC + 'ender_pearl', 0, 1), (O + 'obol', 0, 1)]),
    'watcher': ('lightning', '4a2a6a', 'f4e4ff', ['.......', '..###..', '.##o##.', '##ooo##', '.##o##.', '..###..', '.......'], [(MC + 'amethyst_shard', 0, 2), (O + 'obol', 0, 1)]),
    'abyssal_guard': ('water', '0e4a62', 'ff9a7a', ['#..#..#', '#..#..#', '#..#..#', '#######', '...#...', '...#...', '...#...'], [(MC + 'prismarine_shard', 0, 2), (MC + 'prismarine_crystals', 0, 1), (O + 'obol', 0, 1)]),
    'living_armor': ('lightning', '56606e', 'a8d8ff', ['.#####.', '#######', '#.o.o.#', '###.###', '#.#.#.#', '#.#.#.#', '.##.##.'], [(MC + 'iron_ingot', 0, 2), (MC + 'iron_nugget', 2, 6), (O + 'obol', 0, 2)]),
    'gargoyle': ('wind', '6a6e76', 'd8dce4', ['#.....#', '##...##', '###.###', '#######', '#.###.#', '..#.#..', '.#...#.'], [(MC + 'flint', 0, 2), (O + 'harpy_feather', 0, 1), (O + 'obol', 0, 1)]),
    'rogue_mage': ('lightning', '1e4a5a', 'ffb84a', ['...#...', '..##...', '..###..', '.#####.', '#######', '..o.o..', '...#...'], [(MC + 'lapis_lazuli', 0, 3), (MC + 'glowstone_dust', 0, 2), (O + 'obol', 0, 2)]),
    'mimic': ('earth', '7a4c24', 'f4f0e0', ['.#####.', '#######', '#.#.#.#', '.......', '.#.#.#.', '###o###', '#######'], [(O + 'obol', 2, 6), (MC + 'gold_ingot', 0, 2), (MC + 'emerald', 1, 3), (MC + 'diamond', 0, 1), (MC + 'golden_carrot', 0, 3)]),
}
SHARD = dict(thornling=0, ghoul=0.05, frost_knight=0.35, slag_golem=0.35, living_armor=0.35, necromancer=0.25, mimic=1)


def write(path, data): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(data, indent=2) + '\n')


def loot(name, drops):
    def entry(item, lo, hi):
        return {'type': 'minecraft:item', 'name': item, 'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}, {'type': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}]}
    pools = [{'rolls': 1, 'entries': [entry(*d)]} for d in drops]; chance = SHARD.get(name, 0.14)
    if chance: pools.append({'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{ID}:dungeon_shard'}], 'condition': {'type': 'minecraft:all_of', 'terms': [{'type': 'minecraft:killed_by_player'}, {'type': 'minecraft:random_chance_with_enchanted_bonus', 'enchantment': 'minecraft:looting', 'unenchanted_chance': chance, 'enchanted_chance': {'type': 'minecraft:linear', 'base': min(1, chance + 0.03), 'per_level_above_first': 0.03}}]}})
    write(DATA / f'{ID}/loot_table/entities/{name}.json', {'type': 'minecraft:entity', 'pools': pools})


def data():
    by = {}
    for n, (element, shell, marks, emblem, drops) in MOBS.items():
        by.setdefault(element, []).append(f'{ID}:{n}'); loot(n, drops); egg = f'{ID}:item/{n}_spawn_egg'
        write(rig.OUT / f'items/{n}_spawn_egg.json', {'model': {'type': 'minecraft:model', 'model': egg}}); write(rig.OUT / f'models/item/{n}_spawn_egg.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': egg}})
    for e, names in by.items(): write(DATA / f'iceandfire/tags/entity_type/element/{e}.json', {'values': names})


def eggs():
    items.D = rig.OUT / 'textures/item'; items.D.mkdir(parents=True, exist_ok=True); items.MOBS = {n: (m[1], m[2], m[3]) for n, m in MOBS.items()}; items.COVER = {}; items.eggs()


if __name__ == '__main__':
    out = sys.argv[1]; data(); eggs()
    for n in sys.argv[2:] or list(ALL):
        r = ALL[n](); r.save(); r.sheet(f'{out}/dungeons_{r.name}.png'); print(r.name, r.tex, len(r.boxes), 'boxes', len(r.bones), 'bones', ' '.join(r.anims))
