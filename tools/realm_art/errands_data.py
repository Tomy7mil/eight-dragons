"""Which creatures count for the errands of the boards: python3 errands_data.py"""
import json
from pathlib import Path
OUT = Path(__file__).resolve().parents[2] / 'realms/src/main/resources/data/dragon_realms/tags/entity_type/errand'
M, I, E, O, D = 'minecraft:', 'iceandfire:', 'iceandfire:', 'olympus_wrath:', 'dragon_dungeons:'
GROUPS = {
    'undead': [M + x for x in 'zombie zombie_villager husk drowned skeleton stray bogged parched phantom wither_skeleton zombified_piglin'.split()] + [D + 'bone_guard', D + 'ghoul', D + 'necromancer', D + 'royal_mummy', I + 'ghost', I + 'dread_thrall', I + 'dread_ghoul', O + 'hoplite', O + 'shade', O + 'hel_draugr'],
    'vermin': [M + x for x in 'spider cave_spider silverfish endermite slime'.split()] + [D + 'scorpion', O + 'spiderling'],
    'bandits': [M + x for x in 'pillager vindicator evoker illusioner witch ravager'.split()] + [D + 'rogue_mage', O + 'satyr'],
    'fiends': [M + x for x in 'creeper enderman blaze magma_cube ghast vex'.split()] + ['dragon_realms:imp', D + 'forge_imp', D + 'gargoyle', O + 'empusa'],
    'trolls': [I + 'troll'], 'cyclopes': [I + 'cyclops'], 'dread': [I + x for x in 'dread_thrall dread_ghoul dread_beast dread_scuttler dread_lich dread_knight'.split()],
    'beasts': [I + x for x in 'cockatrice deathworm stymphalian_bird amphithere hippogryph siren sea_serpent gorgon'.split()],
    'myths': [O + x for x in 'satyr hoplite harpy shade empusa automaton spiderling hel_draugr einheri odin_wolf'.split()],
    'dungeon': [D + x for x in 'bone_guard ghoul necromancer frost_knight ice_wraith thornling root_shaman royal_mummy scorpion slag_golem forge_imp void_stalker watcher abyssal_guard living_armor gargoyle rogue_mage mimic'.split()],
    'hydra': [I + 'hydra', O + 'hydra'],
    'titans': [O + x for x in 'minotaur nemean_lion chimera medusa arachne talos cerberus hydra scylla achilles ares poseidon hades zeus kronos typhon garm loki thor odin'.split()]}
GROUPS['aether'] = ['dragon_aether:' + x for x in 'ice_blaze ice_slime hoar_skeleton skyray cowling_brute zombified_cowling'.split()]
GROUPS['echo'] = ['dragon_deep:' + x for x in 'listener bone_gnawer chorister bell_golem crystal_urchin'.split()]
GROUPS['roads'] = [x for k in ('undead', 'vermin', 'bandits', 'fiends') for x in GROUPS[k]]
ALL = 'fire ice lightning water plant earth wind'.split()
for e in ALL: GROUPS[e + '_dragons'] = [f'{I}{e}_dragon']
GROUPS['dragons'] = [f'{I}{e}_dragon' for e in ALL]
OUT.mkdir(parents=True, exist_ok=True)
for name, ids in GROUPS.items(): (OUT / f'{name}.json').write_text(json.dumps({'values': [{'id': i, 'required': False} for i in ids]}, indent=2) + '\n')
print(len(GROUPS), 'groups')
