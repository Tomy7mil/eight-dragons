"""Writes models, loot, recipes, tags and the shape of the land of the Echo: python3 data.py
What looks like something of the game is made from the game's own files (fences, doors, stairs), which are read from the jar that the build leaves in spartanweaponry/build."""
import json, re, sys, zipfile
from pathlib import Path
R = Path(__file__).resolve().parents[2]; ID = 'dragon_deep'; A = R / f'deep/src/main/resources/assets/{ID}'; D = R / f'deep/src/main/resources/data/{ID}'; T = R / 'deep/src/main/resources/data'
MC = zipfile.Path(next((R / 'spartanweaponry/build/moddev/artifacts').glob('minecraft-patched-*-merged.jar')))
sys.path.insert(0, str(Path(__file__).resolve().parents[1])); import recipe_book
d = lambda n: f'{ID}:{n}'; m = lambda n: f'minecraft:{n}'


def put(path, what): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(what, indent=1, ensure_ascii=False) + '\n')
def model(name, parent, **tex): put(A / f'models/block/{name}.json', {'parent': parent, 'textures': {k: v if isinstance(v, dict) else d(f'block/{v}') for k, v in tex.items()}})
def state(name, variants): put(A / f'blockstates/{name}.json', {'variants': variants})
def item(name, at=None): put(A / f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': d(at or f'block/{name}')}})
def flat(name, tex=None): put(A / f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': d(tex or f'item/{name}')}}); item(name, f'item/{name}')
def cube(name, tex=None): model(name, 'minecraft:block/cube_all', all=tex or name); state(name, {'': {'model': d(f'block/{name}')}}); item(name)
def column(name): model(name, 'minecraft:block/cube_column', side=name, end=name + '_top'); model(name + '_horizontal', 'minecraft:block/cube_column_horizontal', side=name, end=name + '_top'); state(name, {'axis=x': {'model': d(f'block/{name}_horizontal'), 'x': 90, 'y': 90}, 'axis=y': {'model': d(f'block/{name}')}, 'axis=z': {'model': d(f'block/{name}_horizontal'), 'x': 90}}); item(name)


def like(new, old, texture, whole=None):
    """the files of a block of the game, with other names and another picture; whole: the full block that it is made of"""
    old_tex = [m(f'block/{t}') for t in texture]
    def turn(s):
        for i, t in enumerate(old_tex): s = s.replace(f'"{t}"', f'"@{i}"')
        s = s.replace(m(f'block/{old}'), d(f'block/{new}'))
        for i, t in enumerate(texture.values()): s = s.replace(f'"@{i}"', f'"{d("block/" + t)}"')
        return s
    s = (MC / f'assets/minecraft/blockstates/{old}.json').read_text(); names = set(re.findall(rf'minecraft:block/({old}[a-z_]*)', s)); b = json.loads(turn(s)); s = json.dumps(b)
    if whole: s = s.replace(m('block/' + whole[0]) + '"', d('block/' + whole[1]) + '"')
    put(A / f'blockstates/{new}.json', json.loads(s)); inv = MC / f'assets/minecraft/models/block/{old}_inventory.json'
    for n in names | ({old + '_inventory'} if inv.exists() else set()):
        f = MC / f'assets/minecraft/models/block/{n}.json'
        if f.exists(): put(A / f'models/block/{n.replace(old, new, 1)}.json', json.loads(turn(f.read_text())))
    item(new, f'block/{new}_inventory' if inv.exists() else f'block/{new}_bottom' if 'trapdoor' in new else None)


# =========================================================================================== blocks
SOLID = ['echo_stone', 'polished_echo_stone', 'echo_bricks', 'echo_tiles', 'chiseled_echo', 'resonant_vein', 'echo_soil', 'titan_dust', 'singing_sand', 'lamp_planks', 'teal_cap', 'rose_cap', 'amber_cap', 'hush_felt']
PLANTS = ['murmur_grass', 'lamp_sprout', 'pale_reed']


def blocks():
    for n in SOLID: cube(n)
    # lights that can go out
    for n in ('star_crystal', 'crystal_lamp'):
        for q in ('', '_shut'): model(n + q, 'minecraft:block/cube_all', all=n + q)
        state(n, {'lit=true': {'model': d(f'block/{n}')}, 'lit=false': {'model': d(f'block/{n}_shut')}}); item(n)
    for q in ('', '_low', '_who', '_who_low', '_shut', '_shut_low'): model('ember_star' + q, 'minecraft:block/cube_bottom_top', side='ember_star' + q, top='polished_echo_stone', bottom='polished_echo_stone')
    # what shines in them does not ask how dark it is around
    def shining(name, base, light, sides, **skin):
        full = {f: {'texture': '#' + ('s' if f in 'north south west east'.split() else 'e'), 'cullface': f} for f in ('north', 'south', 'west', 'east', 'up', 'down')}
        put(A / f'models/block/{name}.json', {'parent': 'minecraft:block/block', 'textures': {'particle': d('block/' + skin['s']), 's': d('block/' + skin['s']), 'e': d('block/' + skin['e']), 'l': d('block/' + light)}, 'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': full}, {'from': [-0.02] * 3, 'to': [16.02] * 3, 'light_emission': 13, 'shade': False, 'faces': {f: {'uv': [0, 0, 16, 16], 'texture': '#l', 'cullface': f} for f in sides}}]})
    around = ('north', 'south', 'west', 'east')
    for q in ('', '_low', '_who', '_who_low'): shining('ember_star' + q, None, f"ember_star{q.replace('_who_low', '_who_low')}_light", around, s='ember_star' + q, e='polished_echo_stone')
    shining('star_crystal', None, 'star_crystal_light', (*around, 'up', 'down'), s='star_crystal', e='star_crystal')
    state('ember_star', {f'lit={l},who={w},low={o}': {'model': d('block/ember_star' + ('_shut' if l == 'false' else '_who' if w == 'true' else '') + ('_low' if o == 'true' else ''))} for l in ('true', 'false') for w in ('true', 'false') for o in ('true', 'false')}); item('ember_star')
    for q in ('', '_low'): model('frozen_crystal' + q, 'minecraft:block/cube_column', side='frozen_crystal' + q, end='singing_crystal')
    state('frozen_crystal', {'low=false': {'model': d('block/frozen_crystal')}, 'low=true': {'model': d('block/frozen_crystal_low')}}); item('frozen_crystal'); cube('lighthouse_lamp')
    for q in ('', '_shut'): model('pale_lantern' + q, 'minecraft:block/template_lantern', lantern='pale_lantern' + q); model('pale_lantern_hanging' + q, 'minecraft:block/template_hanging_lantern', lantern='pale_lantern' + q)
    state('pale_lantern', {f'hanging={h},lit={l}': {'model': d('block/pale_lantern' + ('_hanging' if h == 'true' else '') + ('_shut' if l == 'false' else ''))} for h in ('true', 'false') for l in ('true', 'false')}); flat('pale_lantern', 'item/pale_lantern'); state('glimmer', {'': {'model': 'minecraft:block/air'}})
    for n in ('echo_pillar', 'lamp_stem', 'sky_root', 'titan_bone'): column(n)
    model('murmur_moss', 'minecraft:block/cube_bottom_top', top='murmur_moss_top', side='murmur_moss_side', bottom='echo_soil'); state('murmur_moss', {'': [{'model': d('block/murmur_moss'), **({'y': y} if y else {})} for y in (0, 90, 180, 270)]}); item('murmur_moss')
    model('singing_crystal', 'minecraft:block/cube_all', all={'force_translucent': True, 'sprite': d('block/singing_crystal')}); state('singing_crystal', {'': {'model': d('block/singing_crystal')}}); item('singing_crystal')
    model('hush_leaves', 'minecraft:block/leaves', all='hush_leaves'); state('hush_leaves', {'': {'model': d('block/hush_leaves')}}); item('hush_leaves')
    model('hush_carpet', 'minecraft:block/carpet', wool='hush_felt'); state('hush_carpet', {'': {'model': d('block/hush_carpet')}}); item('hush_carpet')
    for n in PLANTS: model(n, 'minecraft:block/cross', cross=n); state(n, {'': {'model': d(f'block/{n}')}}); flat(n, f'block/{n}')
    for q in ('open', 'shut'): model(f'hush_bloom_{q}', 'minecraft:block/cross', cross=f'hush_bloom_{q}')
    state('hush_bloom', {'open=true': {'model': d('block/hush_bloom_open')}, 'open=false': {'model': d('block/hush_bloom_shut')}}); flat('hush_bloom', 'block/hush_bloom_open')
    for q in ('light_vine', 'light_vine_tip_shut'): model(q, 'minecraft:block/cross', cross=q)
    # the bead that is alive is seen from afar: it hangs where one can climb
    blade = lambda a, b, u, v: {'from': a, 'to': b, 'shade': False, 'light_emission': 13, 'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45, 'rescale': True}, 'faces': {f: {'uv': [0, 0, 16, 16], 'texture': '#cross'} for f in (u, v)}}
    put(A / 'models/block/light_vine_tip.json', {'ambientocclusion': False, 'textures': {'particle': d('block/light_vine_tip'), 'cross': d('block/light_vine_tip')}, 'elements': [blade([0.8, 0, 8], [15.2, 16, 8], 'north', 'south'), blade([8, 0, 0.8], [8, 16, 15.2], 'west', 'east')]})
    state('light_vine', {'tip=true,lit=true': {'model': d('block/light_vine_tip')}, 'tip=true,lit=false': {'model': d('block/light_vine_tip_shut')}, 'tip=false': {'model': d('block/light_vine')}}); flat('light_vine', 'block/light_vine_tip')
    model('crystal_cluster', 'minecraft:block/cross', cross='crystal_cluster'); s = json.loads((MC / 'assets/minecraft/blockstates/amethyst_cluster.json').read_text().replace('minecraft:block/amethyst_cluster', d('block/crystal_cluster'))); put(A / 'blockstates/crystal_cluster.json', s); flat('crystal_cluster', 'block/crystal_cluster')
    B = {'stone_bricks': 'echo_bricks'}; like('echo_brick_stairs', 'stone_brick_stairs', B); like('echo_brick_slab', 'stone_brick_slab', B, ('stone_bricks', 'echo_bricks')); like('echo_brick_wall', 'stone_brick_wall', B)
    B = {'stone_bricks': 'echo_tiles'}; like('echo_tile_stairs', 'stone_brick_stairs', B); like('echo_tile_slab', 'stone_brick_slab', B, ('stone_bricks', 'echo_tiles'))
    B = {'warped_planks': 'lamp_planks'}; like('lamp_stairs', 'warped_stairs', B); like('lamp_slab', 'warped_slab', B, ('warped_planks', 'lamp_planks')); like('lamp_fence', 'warped_fence', B); like('lamp_fence_gate', 'warped_fence_gate', B)
    like('lamp_door', 'warped_door', {'warped_door_bottom': 'lamp_door_bottom', 'warped_door_top': 'lamp_door_top'}); like('lamp_trapdoor', 'warped_trapdoor', {'warped_trapdoor': 'lamp_trapdoor'}); flat('lamp_door')
    # the light in the frame: sixteen parts of one picture
    v = {}
    for u in range(4):
        for w in range(4):
            for ax, lo, hi, f, b in (('x', [0, 0, 6], [16, 16, 10], 'south', 'north'), ('z', [6, 0, 0], [10, 16, 16], 'west', 'east')):
                uv = [u * 4, w * 4, u * 4 + 4, w * 4 + 4]; back = [uv[2], uv[1], uv[0], uv[3]]
                put(A / f'models/block/echo_portal_{ax}_{u}_{w}.json', {'textures': {'particle': d('block/echo_portal'), 'p': d('block/echo_portal')}, 'elements': [{'from': lo, 'to': hi, 'shade': False, 'light_emission': 12, 'faces': {f: {'uv': uv, 'texture': '#p'}, b: {'uv': back, 'texture': '#p'}}}]})
                v[f'axis={ax},u={u},v={w}'] = {'model': d(f'block/echo_portal_{ax}_{u}_{w}')}
    state('echo_portal', v)
    # a bell on its foot, and a shell
    def cuboid(a, b, tex='#a', **uv): return {'from': a, 'to': b, 'faces': {f: {'texture': tex, **({'uv': uv[f]} if f in uv else {})} for f in ('north', 'south', 'east', 'west', 'up', 'down')}}
    put(A / 'models/block/calm_bell.json', {'parent': 'minecraft:block/block', 'textures': {'particle': d('block/calm_bell'), 'a': d('block/calm_bell'), 'b': d('block/echo_tiles'), 'g': d('block/calm_light')}, 'elements': [cuboid([3, 0, 3], [13, 2, 13], '#b'), cuboid([4, 3, 4], [12, 5, 12]), cuboid([5, 5, 5], [11, 11, 11]), cuboid([6, 11, 6], [10, 13, 10]), cuboid([7, 13, 7], [9, 15, 9], '#b'), {**cuboid([7, 2, 7], [9, 4, 9], '#g'), 'light_emission': 15},
        cuboid([3, 2, 7], [4, 15, 9], '#b'), cuboid([12, 2, 7], [13, 15, 9], '#b'), cuboid([3, 15, 7], [13, 16, 9], '#b')]}); state('calm_bell', {'': {'model': d('block/calm_bell')}}); item('calm_bell')
    put(A / 'models/block/echo_shell.json', {'parent': 'minecraft:block/block', 'textures': {'particle': d('block/echo_shell'), 'a': d('block/echo_shell'), 'i': d('block/echo_shell_inside')}, 'elements': [cuboid([3, 0, 5], [13, 6, 13]), cuboid([4, 6, 6], [12, 8, 13]), cuboid([6, 3, 11], [11, 9, 14]), cuboid([11, 0, 8], [14, 4, 12]), cuboid([4, 0, 3], [12, 1, 5]), {**cuboid([4, 1, 4.8], [12, 5, 5.2], '#i'), 'light_emission': 11}, cuboid([3, 0, 3], [4, 5, 5]), cuboid([12, 0, 3], [13, 5, 5])]})
    # the organ: a prism on its foot, and the ear in the middle
    for k in range(5):
        for lit in ('', '_lit'):
            t_ = f'organ_crystal_{k}{lit}'; glow = 15 if lit else 6; crystal = lambda a, b: {**cuboid(a, b), 'light_emission': glow}
            put(A / f'models/block/{t_}.json', {'parent': 'minecraft:block/block', 'textures': {'particle': d('block/' + t_), 'a': d('block/' + t_), 'b': d('block/echo_tiles')}, 'elements': [cuboid([1, 0, 1], [15, 3, 15], '#b'), crystal([4, 3, 4], [12, 15, 12]), crystal([5.5, 15, 5.5], [10.5, 16, 10.5]), crystal([2, 3, 6], [4, 9, 10]), crystal([12, 3, 6], [14, 11, 10]), crystal([6, 3, 2], [10, 10, 4]), crystal([6, 3, 12], [10, 7, 14])]})
    state('organ_crystal', {f'lit={str(q).lower()},note={k}': {'model': d(f'block/organ_crystal_{k}' + ('_lit' if q else ''))} for k in range(5) for q in (False, True)}); model('organ_core', 'minecraft:block/cube_bottom_top', top='organ_core_top', side='organ_core_side', bottom='echo_tiles'); state('organ_core', {'': {'model': d('block/organ_core')}})
    item('echo_shell'); item('organ_core'); item('organ_crystal', 'block/organ_crystal_0')
    from collections import OrderedDict
    state('echo_shell', OrderedDict((f'voice={k}', {'model': d('block/echo_shell'), 'y': (k % 4) * 90}) for k in range(12)))
    for n in ('warden_heart', 'return_chime', 'resonant_shard', 'hush_silk', 'pure_note', 'tuning_fork', 'lamp_fruit', 'disc_echo'): flat(n)
    put(D / 'jukebox_song/echo.json', {'sound_event': d('music_disc.echo'), 'description': {'translate': 'jukebox_song.dragon_deep.echo'}, 'length_in_seconds': 111.6, 'comparator_output': 11})
    put(A / 'particles/mote.json', {'textures': [d(f'mote_{k}') for k in range(3)]}); put(A / 'particles/shape.json', {'textures': [d(f'shape_{k}') for k in range(3)]})
    put(A / 'particles/eyes.json', {'textures': [d(f'eyes_{k}_{f}') for k in range(3) for f in range(4)]}); put(A / 'particles/track.json', {'textures': [d('track_0'), d('track_1')]})
    # lights that have been blown out, which only the eyes of the players see
    model('dead_torch', 'minecraft:block/template_torch', torch='dead_torch'); model('dead_wall_torch', 'minecraft:block/template_torch_wall', torch='dead_torch'); state('dead_torch', {'': {'model': d('block/dead_torch')}})
    state('dead_wall_torch', {f'facing={f}': {'model': d('block/dead_wall_torch'), **({'y': y} if y else {})} for f, y in (('east', 0), ('south', 90), ('west', 180), ('north', 270))}); state('dead_lantern', {f'hanging={h}': {'model': d('block/pale_lantern' + ('_hanging' if h == 'true' else '') + '_shut')} for h in ('true', 'false')})


# =========================================================================================== loot, tags, recipes
def loot():
    out = lambda n, pools: put(D / f'loot_table/blocks/{n}.json', {'type': 'minecraft:block', 'pools': pools}); alive = {'type': 'minecraft:survives_explosion'}; silk = 'minecraft:tool/can_silk_touch'
    one = lambda n: [{'rolls': 1, 'condition': alive, 'entries': [{'type': 'minecraft:item', 'name': d(n)}]}]
    for n in [*SOLID, 'star_crystal', 'ember_star', 'crystal_lamp', 'pale_lantern', 'lighthouse_lamp', 'echo_pillar', 'lamp_stem', 'sky_root', 'titan_bone', 'echo_brick_stairs', 'echo_brick_wall', 'echo_tile_stairs', 'lamp_stairs', 'lamp_fence', 'lamp_fence_gate', 'lamp_trapdoor', 'hush_carpet', 'calm_bell', 'hush_bloom', 'light_vine', 'pale_reed']: out(n, one(n))
    for n in ('echo_brick_slab', 'echo_tile_slab', 'lamp_slab'): out(n, [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': d(n), 'modifier': [{'type': 'minecraft:set_count', 'count': 2, 'condition': {'type': 'minecraft:match_block', 'blocks': d(n), 'state': {'type': 'double'}}}, {'type': 'minecraft:explosion_decay'}]}]}])
    out('lamp_door', [{'rolls': 1, 'condition': alive, 'entries': [{'type': 'minecraft:item', 'name': d('lamp_door'), 'condition': {'type': 'minecraft:match_block', 'blocks': d('lamp_door'), 'state': {'half': 'lower'}}}]}])
    def ore(n, what, lo, hi): out(n, [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [{'type': 'minecraft:item', 'name': d(n), 'condition': silk}, {'type': 'minecraft:item', 'name': what, 'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}, {'type': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'}, {'type': 'minecraft:explosion_decay'}]}]}]}])
    ore('resonant_vein', d('resonant_shard'), 1, 2); ore('singing_crystal', m('amethyst_shard'), 1, 2); ore('frozen_crystal', m('amethyst_shard'), 1, 3); ore('crystal_cluster', m('amethyst_shard'), 2, 4)
    out('murmur_moss', [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [{'type': 'minecraft:item', 'name': d('murmur_moss'), 'condition': silk}, {'type': 'minecraft:item', 'name': d('echo_soil'), 'condition': alive}]}]}])
    chance = lambda n, what, c: out(n, [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [{'type': 'minecraft:item', 'name': d(n), 'condition': silk}, {'type': 'minecraft:item', 'name': what, 'condition': {'type': 'minecraft:random_chance', 'chance': c}}]}]}])
    chance('murmur_grass', d('hush_silk'), 0.06); chance('lamp_sprout', d('lamp_fruit'), 0.45); chance('hush_leaves', d('lamp_fruit'), 0.04)


def give(name, *more, w=1, n=1, **about):
    """something in a chest: how likely it is (w), how many (n), and what is written on it"""
    f = [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': n[0], 'max': n[1]} if isinstance(n, tuple) else n}] if n != 1 else []
    if about: f.append({'type': 'minecraft:set_components', 'components': {k.replace('__', ':'): v for k, v in about.items()}})
    return {'type': 'minecraft:item', 'name': name if ':' in name else d(name), **({'weight': w} if w != 1 else {}), **({'modifier': [*f, *more]} if f or more else {})}


def scroll(spell, level, *runes, w=1): return give('dragon_grimoires:spell_scroll', w=w, dragon_grimoires__inscription={'spell': spell, 'level': level, 'runes': list(runes)})


def chests():
    pool = lambda rolls, *what, chance=None: {'rolls': {'type': 'minecraft:uniform', 'min': rolls[0], 'max': rolls[1]} if isinstance(rolls, tuple) else rolls, **({'condition': {'type': 'minecraft:random_chance', 'chance': chance}} if chance else {}), 'entries': list(what)}
    out = lambda n, *pools, kind='chest': put(D / f'loot_table/{n}.json', {'type': f'minecraft:{kind}', 'pools': list(pools)}); relic = lambda n, w=1: give('dragon_relics:' + n, w=w); disc = give('disc_echo'); book = give(m('book'), {'type': 'minecraft:enchant_with_levels', 'levels': {'type': 'minecraft:uniform', 'min': 22, 'max': 36}}, w=3)
    base = (give('resonant_shard', w=9, n=(1, 4)), give('hush_silk', w=6, n=(1, 4)), give(m('echo_shard'), w=5, n=(1, 3)), give(m('amethyst_shard'), w=6, n=(2, 7)), give(m('gold_ingot'), w=6, n=(2, 6)))
    out('chests/titan_skull', pool((4, 6), *base, give(m('diamond'), w=5, n=(1, 3)), give('titan_bone', w=6, n=(4, 10)), give(m('experience_bottle'), w=4, n=(2, 6)), book), pool(1, give('pure_note'), chance=0.6), pool(1, relic('resonant_heart'), relic('moss_slippers'), chance=0.22), pool(1, scroll('deep_cry', 2, 'mighty'), scroll('silence', 2, 'lasting'), chance=0.25))
    out('chests/hanging_house', pool((3, 5), *base, give(m('candle'), w=6, n=(1, 4)), give('lamp_fruit', w=8, n=(2, 6)), give('hush_carpet', w=5, n=(3, 8)), give(m('emerald'), w=5, n=(1, 5)), give(m('writable_book'), w=2), give(m('clock'), w=2), give(m('golden_apple'), w=2), book), pool(1, give('pure_note'), chance=0.25), pool(1, relic('moss_slippers'), chance=0.12), pool(1, scroll('silence', 1), chance=0.12), pool(1, disc, chance=0.05))
    out('chests/lighthouse', pool((4, 6), *base, give(m('spyglass'), w=3), give(m('ender_pearl'), w=5, n=(2, 5)), give('crystal_lamp', w=5, n=(1, 4)), give(m('heart_of_the_sea'), w=1), book), pool(1, give('pure_note', n=(1, 2))), pool(1, disc, chance=0.6), pool(1, relic('moss_slippers'), chance=0.35), pool(1, scroll('silence', 3, 'lasting', 'vast'), chance=0.45))
    out('chests/organ', pool((2, 3), give(m('diamond'), w=4, n=(1, 3)), give(m('amethyst_shard'), w=4, n=(4, 9)), give('singing_crystal', w=4, n=(3, 8)), give(m('experience_bottle'), w=3, n=(3, 8)), book), pool(1, give('pure_note', n=(1, 2))), pool(1, give('tuning_fork')), pool(1, relic('resonant_heart'), chance=0.3), pool(1, scroll('deep_cry', 3, 'mighty'), scroll('silence', 3, 'vast'), chance=0.4))
    out('bosses/hondura', pool(1, relic('deep_voice')), pool(1, give('pure_note', n=(3, 5))), pool(1, give('resonant_shard', n=(8, 16))), pool(1, give(m('echo_shard'), n=(4, 9))), pool((2, 3), give(m('diamond_block'), w=3, n=(1, 2)), give(m('ancient_debris'), w=3, n=(1, 3)), give('calm_bell', w=3), give(m('enchanted_golden_apple'), w=2), book), pool(1, scroll('deep_cry', 4, 'mighty', 'echo'), scroll('silence', 4, 'lasting', 'vast')), pool(1, relic('resonant_heart'), chance=0.5), pool(1, disc, chance=0.35), kind='entity')


def structures():
    """Where the places of the Echo are, and how far from each other."""
    land = ('lamp_gardens', 'titan_ossuary', 'crystal_desert')
    P = {'titan_skull': (('titan_ossuary',), 13, 5, 771204117), 'hanging_house': (('hanging_quarter',), 6, 2, 229417753), 'crystal_organ': (('crystal_desert',), 15, 6, 640811291), 'silent_lighthouse': (('silent_sea',), 14, 6, 118830642), 'cradle': (land, 40, 18, 903317725)}
    for n, (where, far, near, salt) in P.items():
        tag(f'{ID}/tags/worldgen/biome/has_structure/{n}', [d(b) for b in where]); quiet = {'bounding_box': 'piece', 'spawns': []}
        put(D / f'worldgen/structure/{n}.json', {'type': d('place'), 'place': n, 'biomes': '#' + d('has_structure/' + n), 'spawn_overrides': {k: quiet for k in ('monster', 'creature')} if n in ('cradle', 'silent_lighthouse') else {}, 'step': 'surface_structures', 'terrain_adaptation': 'none'})
        apart = {'titan_skull': 'dragon_deep:cradle', 'crystal_organ': 'dragon_deep:cradle', 'cradle': 'dragon_dungeons:echo'}.get(n)
        put(D / f'worldgen/structure_set/{n}.json', {'structures': [{'structure': d(n), 'weight': 1}], 'placement': {'type': 'minecraft:random_spread', 'spacing': far, 'separation': near, 'salt': salt, **({'exclusion_zone': {'other_set': apart, 'chunk_count': 7}} if apart else {})}})
    tag(f'{ID}/tags/worldgen/structure/places', [d(n) for n in P])


def tag(path, values, replace=False): put(T / f'{path}.json', {**({'replace': True} if replace else {}), 'values': values})


def tags():
    pick = ['echo_stone', 'polished_echo_stone', 'echo_bricks', 'echo_tiles', 'echo_brick_stairs', 'echo_tile_stairs', 'echo_brick_slab', 'echo_tile_slab', 'echo_brick_wall', 'echo_pillar', 'chiseled_echo', 'resonant_vein', 'titan_bone', 'singing_crystal', 'crystal_lamp', 'crystal_cluster', 'star_crystal', 'ember_star', 'calm_bell', 'pale_lantern', 'lighthouse_lamp', 'frozen_crystal']
    b = 'minecraft/tags/block/'; wood = ['lamp_stem', 'lamp_planks', 'lamp_stairs', 'lamp_slab', 'lamp_fence', 'lamp_fence_gate', 'lamp_door', 'lamp_trapdoor', 'sky_root']
    tag(b + 'mineable/pickaxe', [d(x) for x in pick]); tag(b + 'mineable/axe', [d(x) for x in wood]); tag(b + 'mineable/shovel', [d(x) for x in ('echo_soil', 'murmur_moss', 'titan_dust', 'singing_sand')]); tag(b + 'mineable/hoe', [d(x) for x in ('teal_cap', 'rose_cap', 'amber_cap', 'hush_leaves', 'hush_felt')])
    tag(b + 'needs_iron_tool', [d('resonant_vein')]); tag(b + 'walls', [d('echo_brick_wall')]); tag(b + 'leaves', [d('hush_leaves')]); tag(b + 'climbable', [d('light_vine')]); tag(b + 'dampens_vibrations', [d('hush_felt'), d('hush_carpet'), d('murmur_moss')]); tag(b + 'occludes_vibration_signals', [d('hush_felt')])
    for k, w in (('stairs', ['echo_brick_stairs', 'echo_tile_stairs']), ('slabs', ['echo_brick_slab', 'echo_tile_slab']), ('wooden_stairs', ['lamp_stairs']), ('wooden_slabs', ['lamp_slab']), ('wooden_fences', ['lamp_fence']), ('fence_gates', ['lamp_fence_gate']), ('wooden_doors', ['lamp_door']), ('wooden_trapdoors', ['lamp_trapdoor']), ('planks', ['lamp_planks']), ('logs', ['lamp_stem', 'sky_root'])): tag(b + k, [d(x) for x in w]); (tag('minecraft/tags/item/' + k, [d(x) for x in w]))
    tag('minecraft/tags/item/walls', [d('echo_brick_wall')]); tag('minecraft/tags/item/logs', [d('lamp_stem'), d('sky_root')]); tag('minecraft/tags/item/leaves', [d('hush_leaves')]); tag('c/tags/item/foods/fruit', [d('lamp_fruit')]); tag('minecraft/tags/item/stone_crafting_materials', [d('echo_stone')]); tag('minecraft/tags/item/stone_tool_materials', [d('echo_stone')])


ARMS = 'battle_hammers battleaxes boomerangs daggers flanged_maces glaives greatswords halberds heavy_crossbows javelins katanas lances longbows longswords parrying_daggers pikes quarterstaves rapiers sabers scythes spears throwing_knives tomahawks warhammers'.split()


def tunable():
    """What a tuning fork fits: all that wears out, the arms of Spartan Weaponry, and the wands and books of mages. The recipe looks once more whether it is gear."""
    maybe = lambda n: {'id': n, 'required': False}; S = ('apprentice', 'fire', 'ice', 'lightning', 'water', 'plant', 'earth', 'wind', 'arcane')
    tag(f'{ID}/tags/item/tunable', ['#minecraft:enchantable/durability', *[maybe('#spartan_weaponry_unofficial:' + a) for a in ARMS], *[maybe(f'dragon_grimoires:{s}_wand') for s in S], *[maybe(f'dragon_grimoires:{s}_grimoire') for s in ('novice', 'draconic', *S[1:])], *[maybe(f'dragon_grimoires:{c}_codex') for c in ('leather', 'gilded', 'dragonbone', 'dragonsteel', 'celestial', 'eternal')]])


def recipes():
    def shaped(name, pattern, key, count=1, out=None, cat='building'): put(D / f'recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': cat, 'pattern': pattern, 'key': key, 'result': {'id': out or d(name), **({'count': count} if count > 1 else {})}})
    def shapeless(name, what, count=1, out=None, cat='misc'): put(D / f'recipe/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': cat, 'ingredients': what, 'result': {'id': out or d(name), **({'count': count} if count > 1 else {})}})
    def cut(out, src, n=1): put(D / f'recipe/{out}_from_{src}_cutting.json', {'type': 'minecraft:stonecutting', 'ingredient': d(src), 'result': {'id': d(out), **({'count': n} if n > 1 else {})}})
    S = lambda x: {'#': d(x)}; shaped('polished_echo_stone', ['##', '##'], S('echo_stone'), 4); shaped('echo_bricks', ['##', '##'], S('polished_echo_stone'), 4); shaped('echo_tiles', ['##', '##'], S('echo_bricks'), 4); shaped('echo_pillar', ['#', '#'], S('polished_echo_stone'), 2)
    for a, b in (('echo_brick', 'echo_bricks'), ('echo_tile', 'echo_tiles'), ('lamp', 'lamp_planks')): shaped(f'{a}_stairs', ['#  ', '## ', '###'], S(b), 4); shaped(f'{a}_slab', ['###'], S(b), 6)
    shaped('echo_brick_wall', ['###', '###'], S('echo_bricks'), 6); shaped('chiseled_echo', ['#', 'x', '#'], {'#': d('echo_brick_slab'), 'x': d('resonant_shard')}, 2)
    for o, n in (('polished_echo_stone', 1), ('echo_bricks', 1), ('echo_tiles', 1), ('echo_pillar', 1), ('echo_brick_stairs', 1), ('echo_brick_slab', 2), ('echo_brick_wall', 1), ('echo_tile_stairs', 1), ('echo_tile_slab', 2)): cut(o, 'echo_stone', n)
    shapeless('lamp_planks', [d('lamp_stem')], 4, cat='building'); shaped('lamp_fence', ['W#W', 'W#W'], {'#': m('stick'), 'W': d('lamp_planks')}, 3, cat='misc'); shaped('lamp_fence_gate', ['#W#', '#W#'], {'#': m('stick'), 'W': d('lamp_planks')}, cat='redstone'); shaped('lamp_door', ['##', '##', '##'], S('lamp_planks'), 3, cat='redstone'); shaped('lamp_trapdoor', ['###', '###'], S('lamp_planks'), 2, cat='redstone')
    shaped('hush_felt', ['##', '##'], S('hush_silk'), 2); shaped('hush_carpet', ['##'], S('hush_felt'), 3); shaped('crystal_lamp', [' s ', 'scs', ' s '], {'s': d('resonant_shard'), 'c': d('singing_crystal')}, 2)
    shaped('pure_note', ['sas', 'ada', 'sas'], {'s': d('resonant_shard'), 'a': m('amethyst_shard'), 'd': m('diamond')}, cat='misc'); shaped('tuning_fork', ['i i', ' n ', ' i '], {'i': m('iron_ingot'), 'n': d('pure_note')}, 2, cat='equipment')
    shaped('calm_bell', ['ggg', 'gng', 'fnf'], {'g': m('gold_ingot'), 'n': d('pure_note'), 'f': d('hush_felt')}, cat='misc'); shapeless('return_chime', [d('pure_note'), m('bell'), m('string')], cat='equipment')
    for x, y in (('teal', 'cyan'), ('rose', 'pink'), ('amber', 'yellow')): shapeless(f'{y}_dye_from_{x}_cap', [d(f'{x}_cap')], 2, m(f'{y}_dye'))
    # deeds: given by the code, for the titles of the heroes; the first one opens a page of its own among those of the mod
    deed = lambda n, icon, parent, frame='goal', loud=True, xp=0: put(D / f'advancement/{n}.json', {'parent': parent if ':' in parent else d(parent), 'display': {'icon': {'id': d(icon)}, 'title': {'translate': f'advancement.dragon_deep.{n}'}, 'description': {'translate': f'advancement.dragon_deep.{n}.desc'}, 'frame': frame, **({} if loud else {'show_toast': False, 'announce_to_chat': False})}, 'criteria': {'done': {'trigger': 'minecraft:impossible'}}, 'requirements': [['done']], **({'rewards': {'experience': xp}} if xp else {})})
    deed('root', 'warden_heart', 'iceandfire:iceandfire/root', 'task', False); deed('voices', 'echo_shell', 'root', xp=200); deed('hondura', 'resonant_shard', 'root', 'challenge', xp=500); deed('organ', 'singing_crystal', 'root', xp=100)
    # something that is tuned has been carried: the story asks for it
    put(D / 'advancement/tuned.json', {'parent': d('root'), 'display': {'icon': {'id': d('tuning_fork')}, 'title': {'translate': 'advancement.dragon_deep.tuned'}, 'description': {'translate': 'advancement.dragon_deep.tuned.desc'}}, 'criteria': {'tuned': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'components': {d('tuned'): 1}}]}}}})
    put(D / 'recipe/tuning.json', {'type': d('tune'), 'template': d('tuning_fork'), 'base': '#' + d('tunable'), 'addition': d('pure_note')})
    recipe_book.unlock('deep')


if __name__ == '__main__':
    import land
    blocks(); loot(); chests(); structures(); tags(); tunable(); recipes(); land.main(); print('data written')
