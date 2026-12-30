"""Data files: damage, tags, loot, recipes, advancements, models of blocks and items, worlds."""
import shield_grip
import json, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parents[1])); import recipe_book

RES = Path(__file__).resolve().parents[2] / 'olympus/src/main/resources'; ID = 'olympus_wrath'


def put(path, obj, root='data'):
    f = RES / root / path; f.parent.mkdir(parents=True, exist_ok=True); f.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + '\n')


ELEMENTS = {'fire': ['chimera', 'talos', 'ares', 'empusa', 'automaton', 'loki'], 'water': ['scylla', 'poseidon'], 'ice': ['cerberus', 'hades', 'shade', 'garm', 'hel_draugr'], 'lightning': ['zeus', 'thor'], 'plant': ['medusa', 'arachne', 'hydra', 'spiderling'], 'earth': ['minotaur', 'nemean_lion', 'kronos', 'satyr'], 'wind': ['typhon', 'harpy']}


def damage():
    for e in [*ELEMENTS, 'divine']:
        put(f'{ID}/damage_type/{e}_wrath.json', {'message_id': f'{ID}.{e}', 'exhaustion': 0.1, 'scaling': 'when_caused_by_living_non_player', **({'effects': 'burning'} if e == 'fire' else {'effects': 'freezing'} if e == 'ice' else {})})
        if e != 'divine': put(f'iceandfire/tags/damage_type/element/{e}.json', {'values': [f'{ID}:{e}_wrath']})
    put('minecraft/tags/damage_type/no_knockback.json', {'values': [f'{ID}:{e}_wrath' for e in [*ELEMENTS, 'divine']]})
    for e, who in ELEMENTS.items(): put(f'iceandfire/tags/entity_type/element/{e}.json', {'values': [{'id': f'{ID}:{w}', 'required': False} for w in who]})


# ---- who is who

MOBS = ['satyr', 'hoplite', 'harpy', 'shade', 'empusa', 'automaton', 'spiderling', 'hel_draugr', 'einheri', 'odin_wolf']
TIER = dict(minotaur=1, nemean_lion=1, chimera=1, medusa=1, arachne=1, talos=1, cerberus=1, hydra=2, scylla=2, achilles=2, ares=3, poseidon=3, hades=3, zeus=3, kronos=3, typhon=3, garm=1, loki=3, thor=3, odin=3)
NORTH = ['garm', 'loki', 'thor', 'odin']
GIFTS = dict(minotaur=['asterion_labrys'], nemean_lion=['nemean_pelt'], chimera=['chimera_breath'], medusa=['medusa_head'], arachne=['arachne_spindle'], talos=['hephaestus_hammer'], cerberus=['cerberus_collar'], hydra=['heracles_bow'], scylla=['golden_fleece'], achilles=['achilles_spear'], ares=['ares_sword'], poseidon=['poseidon_trident'],
             hades=['hades_bident', 'hades_helm'], zeus=['zeus_bolt', 'hermes_sandals'], kronos=['kronos_harpe'], typhon=['typhon_heart'], garm=['gleipnir'], loki=['loki_shoes'], thor=['mjolnir'], odin=['gungnir', 'draupnir'])
WORN = dict(nemean_pelt='back', golden_fleece='charm', hades_helm='head', hermes_sandals='feet', typhon_heart='necklace', draupnir='ring', loki_shoes='feet')
HELD = ['asterion_labrys', 'chimera_breath', 'medusa_head', 'arachne_spindle', 'hephaestus_hammer', 'cerberus_collar', 'achilles_spear', 'ares_sword', 'poseidon_trident', 'hades_bident', 'zeus_bolt', 'kronos_harpe', 'mjolnir', 'gungnir', 'gleipnir']
RIG = dict(asterion_labrys='labrys', chimera_breath='chimera', medusa_head='medusa', arachne_spindle='spindle', hephaestus_hammer='hammer', cerberus_collar='collar', achilles_spear='achilles', ares_sword='ares', poseidon_trident='trident', hades_bident='bident', zeus_bolt='bolt', kronos_harpe='harpe', aegis='aegis', mirror_shield='mirror', mjolnir='mjolnir', gungnir='gungnir', gleipnir='gleipnir')
SLOTS = dict(ring=2, necklace=1, bracelet=2, belt=1, charm=1, back=1, head=1, hands=1, feet=1)
O, IF, MC = f'{ID}:', 'iceandfire:', 'minecraft:'
# what is woven into every song, over and under the book
# what each song asks for besides the clay and the book: something of the boss for the monsters and the heroes, a heart for the gods, and for the titans what they went to war for
SONGS = dict(minotaur=O + 'satyr_horn', nemean_lion=MC + 'gold_ingot', chimera=O + 'empusa_ember', medusa=MC + 'ender_eye', arachne=O + 'arachne_silk', talos=O + 'automaton_core', cerberus=O + 'shade_essence', hydra=IF + 'hydra_fang', scylla=IF + 'sea_serpent_fang', achilles=O + 'celestial_bronze_ingot',
             ares=IF + 'fire_dragon_heart', poseidon=MC + 'heart_of_the_sea', hades=IF + 'ice_dragon_heart', zeus=IF + 'lightning_dragon_heart', kronos=O + 'ichor', typhon=MC + 'nether_star',
             # rime of the dead for the hound; the heart of a serpent; the tusks of those whom Thor fights all his life; an eye for an eye
             garm=O + 'hel_rime', loki=IF + 'hydra_heart', thor=IF + 'troll_tusk', odin=IF + 'cyclops_eye')


def blocks():
    out = []
    for s in ('marble', 'stygian_marble', 'runestone'): out += [s, f'polished_{s}', f'{s}_bricks', f'cracked_{s}_bricks', f'mossy_{s}_bricks', f'{s}_tiles', f'{s}_frieze']
    return out + ['painted_frieze', 'marble_mosaic', 'roof_tiles', 'celestial_bronze_block', 'bronze_plates', 'bronze_frieze', 'bronze_grate', 'pine_shingles']


CUTS = [(f'{f}{s}{t}', f'{f}{s}{o}', w) for s in ('marble', 'stygian_marble', 'runestone') for f, t, o, w in (('polished_', '', '', False), ('', '_bricks', '_brick', True), ('', '_tiles', '_tile', False))] + [('roof_tiles', 'roof_tile', False), ('bronze_plates', 'bronze_plate', False), ('pine_shingles', 'pine_shingle', False)]
ROUND = ['marble_column', 'stygian_marble_column', 'runestone_column']


# ---- models

def tex(n): return f'{ID}:block/{n}'


def model(n, obj): put(f'{ID}/models/{n}.json', obj, 'assets')


def state(n, obj): put(f'{ID}/blockstates/{n}.json', obj, 'assets')


def item(n, m=None): put(f'{ID}/items/{n}.json', m if isinstance(m, dict) else {'model': {'type': 'minecraft:model', 'model': m or f'{ID}:item/{n}'}}, 'assets')


def flat(n, t=None, parent='minecraft:item/generated', **kw): model(f'item/{n}', {'parent': parent, 'textures': {'layer0': t or f'{ID}:item/{n}'}, **kw})


def box(lo, hi, faces, cull=(), rot=None, shade=True, uv=None):
    """faces: texture name for all, or {side: name}; the image goes with the place of the box, as in a full block"""
    x0, y0, z0 = lo; x1, y1, z1 = hi; U = dict(north=(16 - x1, 16 - y1, 16 - x0, 16 - y0), south=(x0, 16 - y1, x1, 16 - y0), west=(z0, 16 - y1, z1, 16 - y0), east=(16 - z1, 16 - y1, 16 - z0, 16 - y0), up=(x0, z0, x1, z1), down=(x0, 16 - z1, x1, 16 - z0)); out = {}
    for side, u in U.items():
        t = faces if isinstance(faces, str) else faces.get(side, faces.get('all'))
        if t: u = [max(0, min(16, q)) for q in (uv or {}).get(side, u)]; out[side] = {'uv': u, 'texture': '#' + t, **({'cullface': side} if side in cull else {})}
    return {'from': lo, 'to': hi, 'faces': out, **({'rotation': rot} if rot else {}), **({} if shade else {'shade': False, 'light_emission': 15})}


def cross(t, lo=0, hi=16, y0=0, y1=16):
    out = []
    for a in (45, -45): out.append({'from': [lo, y0, 8], 'to': [hi, y1, 8], 'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': a, 'rescale': False}, 'shade': False, 'light_emission': 15, 'faces': {s: {'uv': [0, 0, 16, 16], 'texture': '#' + t} for s in ('north', 'south')}})
    return out


def block_models():
    for n in blocks():
        if 'frieze' in n: top = 'bronze_plates' if 'bronze' in n else 'polished_stygian_marble' if 'stygian' in n else 'polished_runestone' if 'runestone' in n else 'polished_marble'; model(f'block/{n}', {'parent': 'minecraft:block/cube_column', 'textures': {'side': tex(n), 'end': tex(top)}})
        elif n == 'bronze_grate': model(f'block/{n}', {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex(n)}, 'render_type': 'minecraft:cutout'})
        else:
            for k in ('', '_1', '_2') if 'mossy' in n else ('',): model(f'block/{n}{k}', {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex(n + k)}})
        state(n, {'variants': {'': [{'model': tex(n + k)} for k in ('', '_1', '_2')] if 'mossy' in n else [{'model': tex(n)}, {'model': tex(n), 'y': 180}] if n in ('marble', 'stygian_marble', 'runestone') else {'model': tex(n)}}}); item(n, tex(n))
    for full, one, wall in CUTS:
        t = {'bottom': tex(full), 'top': tex(full), 'side': tex(full)}
        for suffix, parent in (('_stairs', 'stairs'), ('_stairs_inner', 'inner_stairs'), ('_stairs_outer', 'outer_stairs'), ('_slab', 'slab'), ('_slab_top', 'slab_top')): model(f'block/{one}{suffix}', {'parent': f'minecraft:block/{parent}', 'textures': t})
        v = {}
        for f, y in (('east', 0), ('south', 90), ('west', 180), ('north', 270)):
            for half in ('bottom', 'top'):
                for shape in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                    kind = shape.split('_')[0]; r = y
                    if half == 'bottom' and shape.endswith('left'): r -= 90
                    if half == 'top' and shape.endswith('right'): r += 90
                    r %= 360; m = {'model': tex(one + '_stairs' + ('' if kind == 'straight' else '_' + kind))}
                    if half == 'top': m['x'] = 180
                    if r: m['y'] = r
                    if 'x' in m or r: m['uvlock'] = True
                    v[f'facing={f},half={half},shape={shape}'] = m
        state(f'{one}_stairs', {'variants': v}); state(f'{one}_slab', {'variants': {'type=bottom': {'model': tex(one + '_slab')}, 'type=top': {'model': tex(one + '_slab_top')}, 'type=double': {'model': tex(full)}}}); item(f'{one}_stairs', tex(one + '_stairs')); item(f'{one}_slab', tex(one + '_slab'))
        if wall:
            w = {'wall': tex(full)}
            for suffix, parent in (('_post', 'template_wall_post'), ('_side', 'template_wall_side'), ('_side_tall', 'template_wall_side_tall'), ('_inventory', 'wall_inventory')): model(f'block/{one}_wall{suffix}', {'parent': f'minecraft:block/{parent}', 'textures': w})
            parts = [{'when': {'up': 'true'}, 'apply': {'model': tex(one + '_wall_post')}}]
            for side, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
                for h, m in (('low', '_side'), ('tall', '_side_tall')): parts.append({'when': {side: h}, 'apply': {'model': tex(one + '_wall' + m), 'uvlock': True, **({'y': y} if y else {})}})
            state(f'{one}_wall', {'multipart': parts}); item(f'{one}_wall', tex(one + '_wall_inventory'))
    # beams that are carved along one side, as a log lies
    model('block/carved_beam', {'parent': 'minecraft:block/cube_column', 'textures': {'side': tex('carved_beam'), 'end': tex('carved_beam_end')}}); model('block/carved_beam_horizontal', {'parent': 'minecraft:block/cube_column_horizontal', 'textures': {'side': tex('carved_beam'), 'end': tex('carved_beam_end')}})
    state('carved_beam', {'variants': {'axis=y': {'model': tex('carved_beam')}, 'axis=z': {'model': tex('carved_beam_horizontal'), 'x': 90}, 'axis=x': {'model': tex('carved_beam_horizontal'), 'x': 90, 'y': 90}}}); item('carved_beam', tex('carved_beam'))
    # columns: an octagon of flutes, and a base and a capital of steps
    for n in ROUND:
        s = n[:-7]; T = {'side': tex(n), 'mould': tex(s + '_moulding'), 'top': tex('polished_' + s), 'particle': tex(s), 'gold': tex('gold_trim')}; side = {'all': 'side', 'up': 'top', 'down': 'top'}; mould = {'all': 'mould', 'up': 'top', 'down': 'top'}
        shaft = [box([2, 0, 4], [14, 16, 12], side), box([4, 0, 2], [12, 16, 14], side), box([2.9, 0, 2.9], [13.1, 16, 13.1], side)]; ud = ('up', 'down')
        base = [box([0, 0, 0], [16, 2, 16], mould, ('down', 'north', 'south', 'east', 'west')), box([1, 2, 1], [15, 4, 15], mould), box([1.6, 4, 1.6], [14.4, 5, 14.4], {'all': 'gold', 'up': 'top'})]
        cap = [box([1.6, 10.4, 1.6], [14.4, 11.4, 14.4], {'all': 'gold', 'up': 'top', 'down': 'top'}), box([1, 11.4, 1], [15, 13.6, 15], mould), box([0, 13.6, 0], [16, 16, 16], mould, ('up', 'north', 'south', 'east', 'west'))]
        for x in (-0.2, 13.2):    # the volutes of the Ionians
            for z in (-0.4, 14.4): cap.append(box([x, 10, z], [x + 3, 13.6, z + 2], {'all': 'mould'}))
        for part, el in (('shaft', shaft), ('base', shaft + base), ('capital', shaft + cap), ('whole', shaft + base + cap)): model(f'block/{n}_{part}', {'parent': 'minecraft:block/block', 'textures': T, 'elements': el})
        state(n, {'variants': {f'part={p}': {'model': tex(f'{n}_{p}')} for p in ('shaft', 'base', 'capital', 'whole')}}); item(n, tex(n + '_whole'))
    for n, fire, coals in (('greek_brazier', 'greek_fire', 'greek_coals'), ('soul_brazier', 'soul_flame', 'soul_coals')):
        b = {'all': 'bronze'}; el = [box([3, 0, 3], [13, 1.4, 13], b), box([4.4, 1.4, 4.4], [11.6, 2.4, 11.6], 'gold'), box([6.6, 2.4, 6.6], [9.4, 7.4, 9.4], b), box([6, 4.4, 6], [10, 5.6, 10], 'gold'), box([3.4, 7.4, 3.4], [12.6, 9, 12.6], b), box([2, 9, 2], [14, 11, 14], b)]
        for lo, hi in (([1, 11, 1], [15, 13, 2.4]), ([1, 11, 13.6], [15, 13, 15]), ([1, 11, 2.4], [2.4, 13, 13.6]), ([13.6, 11, 2.4], [15, 13, 13.6])): el.append(box(lo, hi, 'gold'))
        el.append(box([2.4, 11, 2.4], [13.6, 12, 13.6], {'up': 'coals'}, shade=False))
        for x, z in ((0.4, 7), (14.2, 7), (7, 0.4), (7, 14.2)): el.append(box([x, 9.4, z], [x + (1.4 if x != 7 else 2), 12.4, z + (1.4 if z != 7 else 2)], 'gold'))
        for a in (0, 1): el += [{**c, 'from': [c['from'][0], 10.5, c['from'][2]], 'to': [c['to'][0], 26 - a * 0, c['to'][2]]} for c in cross('fire', 0.5, 15.5)][a:a + 1]
        model(f'block/{n}', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {'bronze': tex('bronze_plates'), 'gold': tex('gold_trim'), 'coals': tex(coals), 'fire': tex(fire), 'particle': tex('bronze_plates')}, 'elements': el, 'display': SMALL}); state(n, {'variants': {'': {'model': tex(n)}}}); item(n, tex(n))
    # amphorae
    for q, (R, H, neck) in enumerate(((4.9, 9.8, 1.8), (4.0, 11, 1.5), (5.6, 8.6, 2.5))):
        c = 8; el = []
        def W(r, y0, y1):    # round: three boxes of which only the corners can be seen
            for a, b in ((1, 0.5), (0.5, 1), (0.82, 0.82)): el.append(box([c - r * a, y0, c - r * b], [c + r * a, y1, c + r * b], {'all': 'pot', 'up': 'top', 'down': 'top'}, uv={s: (8 - 8 * q, 16 - y1, 8 + 8 * q, 16 - y0) for s, q in (('north', a), ('south', a), ('east', b), ('west', b))}))
        for r, y0, y1 in ((R * 0.45, 0, 1), (R * 0.68, 1, 2.6), (R * 0.88, 2.6, 4.4), (R, 4.4, H - 1.4), (R * 0.84, H - 1.4, H - 0.2), (R * 0.6, H - 0.2, H + 0.8), (neck, H + 0.8, 14.4), (neck + 0.8, 14.4, 15.6)): W(r, y0, y1)
        for s in (-1, 1): a, b = c + s * neck, c + s * (neck + 2); el += [box([min(a, b), 12.2, 7.4], [max(a, b), 13.2, 8.6], 'gold'), box([min(b, b - s), H, 7.4], [max(b, b - s), 12.4, 8.6], 'gold')]
        model(f'block/amphora_{q}', {'parent': 'minecraft:block/block', 'textures': {'pot': tex(f'amphora_{q}'), 'top': tex('amphora_top'), 'gold': tex('amphora_top'), 'particle': tex(f'amphora_{q}')}, 'elements': el, 'display': SMALL})
    # the urns of the North: broad shoulders, a short neck and a lid of skin
    for q, (R, H) in ((3, (5.2, 9.0)), (4, (4.2, 11.4))):
        c = 8; el = []
        def W(r, y0, y1):
            for a, b in ((1, 0.5), (0.5, 1), (0.82, 0.82)): el.append(box([c - r * a, y0, c - r * b], [c + r * a, y1, c + r * b], {'all': 'pot', 'up': 'top', 'down': 'top'}, uv={s: (8 - 8 * q_, 16 - y1, 8 + 8 * q_, 16 - y0) for s, q_ in (('north', a), ('south', a), ('east', b), ('west', b))}))
        for r, y0, y1 in ((R * 0.6, 0, 1), (R * 0.82, 1, 2.6), (R, 2.6, H - 2), (R * 0.86, H - 2, H - 0.6), (R * 0.62, H - 0.6, H + 1.2), (R * 0.74, H + 1.2, H + 2.4)): W(r, y0, y1)
        model(f'block/amphora_{q}', {'parent': 'minecraft:block/block', 'textures': {'pot': tex(f'amphora_{q}'), 'top': tex('urn_top'), 'particle': tex(f'amphora_{q}')}, 'elements': el, 'display': SMALL})
    state('amphora', {'variants': {f'full={f},shape={q}': [{'model': tex(f'amphora_{q}'), 'y': y} for y in (0, 90)] for f in ('false', 'true') for q in range(5)}}); item('amphora', tex('amphora_0'))
    # the altar
    el = [box([0, 0, 0], [16, 2, 16], {'all': 'mould', 'up': 'marble'}, ('down', 'north', 'south', 'east', 'west')), box([1, 2, 1], [15, 4, 15], {'all': 'mould', 'up': 'marble'}), box([2.4, 4, 2.4], [13.6, 12, 13.6], 'side', uv={s: (0, 2, 16, 13.4) for s in ('north', 'south', 'east', 'west')}), box([1.2, 12, 1.2], [14.8, 13, 14.8], 'gold'), box([0, 13, 0], [16, 16, 16], {'all': 'mould', 'up': 'top', 'down': 'marble'}, ('up', 'north', 'south', 'east', 'west'))]
    for x in (1, 13):
        for z in (1, 13): el.append(box([x, 4, z], [x + 2, 12, z + 2], 'column'))
    for x in (0, 13.4):
        for z in (0, 13.4): el.append(box([x - 0.2, 15, z - 0.2], [x + 2.8, 17.6, z + 2.8], 'gold')); el.append(box([x + 0.6, 17.6, z + 0.6], [x + 2, 18.8, z + 2], 'gold'))
    model('block/altar_of_the_gods', {'parent': 'minecraft:block/block', 'textures': {'mould': tex('marble_moulding'), 'marble': tex('polished_marble'), 'side': tex('altar_side'), 'top': tex('altar_top'), 'gold': tex('gold_trim'), 'column': tex('marble_column'), 'particle': tex('polished_marble')}, 'elements': el}); state('altar_of_the_gods', {'variants': {'': {'model': tex('altar_of_the_gods')}}}); item('altar_of_the_gods', tex('altar_of_the_gods'))
    # pedestals of trophies, and the plinth of what Medusa saw
    el = [box([1, 0, 1], [15, 2, 15], {'all': 'mould', 'up': 'marble'}, ('down',)), box([2, 2, 2], [14, 3, 14], 'gold'), box([3, 3, 3], [13, 7.4, 13], 'side', uv={s: (3, 5, 13, 9.4) for s in ('north', 'south', 'east', 'west')}), box([2, 7.4, 2], [14, 8.4, 14], 'gold'), box([1.4, 8.4, 1.4], [14.6, 10, 14.6], {'all': 'mould', 'up': 'marble'})]
    model('block/pedestal', {'parent': 'minecraft:block/block', 'textures': {'mould': tex('marble_moulding'), 'marble': tex('polished_marble'), 'side': tex('marble_frieze'), 'gold': tex('gold_trim'), 'particle': tex('polished_marble')}, 'elements': el}); model('block/plinth', {'parent': 'minecraft:block/block', 'textures': {'mould': tex('marble_moulding'), 'particle': tex('marble')}, 'elements': [box([2, 0, 2], [14, 2, 14], 'mould', ('down',))]})
    model('block/north_pedestal', {'parent': tex('pedestal'), 'textures': {'mould': tex('runestone_moulding'), 'marble': tex('polished_runestone'), 'side': tex('runestone_frieze'), 'particle': tex('polished_runestone')}})
    for n in [f'{b}_trophy' for b in TIER] + [f'petrified_{m}' for m in MOBS]: state(n, {'variants': {'': {'model': tex('north_pedestal' if n[:-7] in NORTH else 'pedestal' if 'trophy' in n else 'plinth')}}}); flat(n); item(n)


SMALL = {'gui': {'rotation': [30, 225, 0], 'translation': [0, -1.4, 0], 'scale': [0.62, 0.62, 0.62]}, 'ground': {'translation': [0, 3, 0], 'scale': [0.4, 0.4, 0.4]}, 'fixed': {'scale': [0.6, 0.6, 0.6]}, 'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.42, 0.42, 0.42]}, 'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [0.44, 0.44, 0.44]}}
# how each weapon lies in the hand: third person and first person, as (turn, place, size)
GRIP = dict(out=(([12, 0, 0], [0, 1.4, -1], 0.69), ([-24, 6, 6], [1.2, 1.6, 0], 0.72)), default=(([12, 0, 0], [0, 1.4, -1], 0.86), ([-24, 6, 6], [1.2, 1.6, 0], 0.72)), long=(([8, 0, 0], [0, 1, -1], 0.92), ([-24, 6, 6], [1.2, -0.6, 0], 0.66)), hang=(([0, 0, 0], [0, 0, 0], 0.74), ([-90, 0, -14], [0.6, 7.4, -1], 0.62)), shield=(([0, 0, -72], [1.6, 0, 1], 0.82), ([-90, 0, 6], [1.6, 1.2, 1], 0.44)), block=(([76, 180, 172], [0, 1.4, 1], 0.82), ([-90, 0, 0], [-3.4, 3, -1], 0.52)))
AWAY = dict(mjolnir='hammer', gungnir='gungnir')
# what looks better a little smaller and further out for those who see it from outside
OUT = dict(mjolnir=('mjolnir_out', 'out'))
HOLD = dict(gungnir='long', gleipnir='hang', achilles_spear='long', poseidon_trident='long', hades_bident='long', medusa_head='hang', cerberus_collar='hang')


def grip(n):
    (r3, t3, s3), (r1, t1, s1) = GRIP[n]; m = lambda r: [r[0], -r[1], -r[2]]
    return {'thirdperson_righthand': {'rotation': r3, 'translation': t3, 'scale': [s3] * 3}, 'thirdperson_lefthand': {'rotation': r3, 'translation': t3, 'scale': [s3] * 3}, 'firstperson_righthand': {'rotation': r1, 'translation': t1, 'scale': [s1] * 3}, 'firstperson_lefthand': {'rotation': r1, 'translation': t1, 'scale': [s1] * 3}}


def item_models():
    for n in ['theogony', 'edda', 'hel_rime', 'silver_arm_ring', *(f'song_of_{b}' for b in TIER), 'obol', 'tablet_fragment', 'satyr_horn', 'bronze_shard', 'harpy_feather', 'shade_essence', 'empusa_ember', 'automaton_core', 'arachne_silk', 'celestial_bronze_ingot', 'ichor', 'olympian_gold_ingot', 'nectar', 'ariadne_thread', *WORN, *(f'{m}_spawn_egg' for m in [*MOBS, *TIER]),
              *(f'{s}_{p}' for s in ('celestial_bronze', 'olympian_gold') for p in ('helmet', 'chestplate', 'leggings', 'boots'))]: flat(n); item(n)
    for g in GRIP: model(f'item/grip_{g}', {'textures': {'particle': tex('gold_trim')}, 'display': grip(g)})
    # the round shields of the heroes are held as the one of the game
    for g, how in zip(('shield', 'block'), shield_grip.grips(0.9, 0.86, 1.5).values()): model(f'item/grip_{g}', {'textures': {'particle': tex('gold_trim')}, 'display': how})
    HANDS = ['thirdperson_righthand', 'thirdperson_lefthand', 'firstperson_righthand', 'firstperson_lefthand']
    held = lambda n, g, rig=None: {'type': 'minecraft:special', 'base': f'{ID}:item/grip_{g}', 'model': {'type': f'{ID}:held', 'rig': f'held_{rig or RIG[n]}'}}
    # while the hammer or the spear is in the air, the hand is empty
    thrown = lambda n, m: {'type': 'minecraft:condition', 'property': f'{ID}:thrown', 'missile': AWAY[n], 'on_true': {'type': 'minecraft:empty'}, 'on_false': m} if n in AWAY else m
    for n in HELD: flat(n); item(n, {'model': {'type': 'minecraft:select', 'property': 'minecraft:display_context', 'cases': [{'when': HANDS, 'model': thrown(n, held(n, HOLD.get(n, 'default')))}] if n not in OUT else [{'when': HANDS[:2], 'model': thrown(n, held(n, OUT[n][1], OUT[n][0]))}, {'when': HANDS[2:], 'model': thrown(n, held(n, HOLD.get(n, 'default')))}], 'fallback': {'type': 'minecraft:model', 'model': f'{ID}:item/{n}'}}})
    for n in ('aegis', 'mirror_shield'): flat(n); item(n, {'model': {'type': 'minecraft:select', 'property': 'minecraft:display_context', 'cases': [{'when': HANDS, 'model': {'type': 'minecraft:condition', 'property': 'minecraft:using_item', 'on_true': held(n, 'block'), 'on_false': held(n, 'shield')}}], 'fallback': {'type': 'minecraft:model', 'model': f'{ID}:item/{n}'}}})
    for n in ('heracles_bow', 'artemis_bow'):
        for m in [n] + [f'{n}_pulling_{i}' for i in range(3)]: flat(m, parent='minecraft:item/bow')
        M = lambda m: {'type': 'minecraft:model', 'model': f'{ID}:item/{m}'}
        item(n, {'model': {'type': 'minecraft:condition', 'property': 'minecraft:using_item', 'on_false': M(n), 'on_true': {'type': 'minecraft:range_dispatch', 'property': 'minecraft:use_duration', 'scale': 0.05, 'entries': [{'threshold': 0.65, 'model': M(f'{n}_pulling_1')}, {'threshold': 0.9, 'model': M(f'{n}_pulling_2')}], 'fallback': M(f'{n}_pulling_0')}}})
    for n in ('celestial_bronze', 'olympian_gold'): put(f'{ID}/equipment/{n}.json', {'layers': {k: [{'texture': f'{ID}:{n}'}] for k in ('humanoid', 'humanoid_leggings')}}, 'assets')


# ---- loot

def give(n, lo=1, hi=None, weight=1, loot=0):
    e = {'type': 'minecraft:item', 'name': n, 'weight': weight}; m = []
    if hi: m.append({'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}})
    elif lo > 1: m.append({'type': 'minecraft:set_count', 'count': lo})
    if loot: m.append({'type': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': loot}})
    if m: e['modifier'] = m
    return e


def pool(entries, rolls=1, cond=None): return {'rolls': rolls if not isinstance(rolls, tuple) else {'type': 'minecraft:uniform', 'min': rolls[0], 'max': rolls[1]}, 'entries': entries, **({'condition': cond} if cond else {})}


def table(n, kind, *pools): put(f'{ID}/loot_table/{n}.json', {'type': f'minecraft:{kind}', 'pools': list(pools)})


def chance(p): return {'type': 'minecraft:random_chance', 'chance': p}


def nothing(w): return {'type': 'minecraft:empty', 'weight': w}


THEMED = dict(minotaur='satyr_horn', nemean_lion='satyr_horn', chimera='empusa_ember', medusa='harpy_feather', arachne='arachne_silk', talos='automaton_core', cerberus='shade_essence', hydra='shade_essence', scylla='harpy_feather', achilles='bronze_shard', ares='empusa_ember', poseidon='harpy_feather', hades='shade_essence', zeus='harpy_feather', kronos='automaton_core', typhon='empusa_ember', garm='hel_rime', loki='hel_rime', thor='silver_arm_ring', odin='silver_arm_ring')
SCALES = dict(minotaur='bronze', nemean_lion='bronze', chimera='red', medusa='green', arachne='amethyst', talos='bronze', cerberus='black', hydra='green', scylla='blue', achilles='bronze', ares='red', poseidon='sapphire', hades='black', zeus='electric', kronos='gray', typhon='red', garm='gray', loki='bronze', thor='electric', odin='silver')


def loot():
    for b, t in TIER.items():
        pools = [pool([give(O + g)]) for g in GIFTS[b]] + [pool([give(O + b + '_trophy')]), pool([give(O + 'obol', 6 + 6 * t, 12 + 10 * t)]), pool([give(O + THEMED[b], 3, 6 + t)]), pool([give(O + 'tablet_fragment', 1 + t, 3 + t)]), pool([give(O + 'celestial_bronze_ingot', 2 + t, 4 + 3 * t)]), pool([give(f'{IF}dragonscales_{SCALES[b]}', 4 * t, 8 * t, 2), give(IF + 'dragonbone', 3 * t, 6 * t, 2), give(MC + 'diamond', 2 * t, 4 * t, 2)], t)]
        if t > 1: pools.append(pool([give(O + 'ichor')] if t == 2 else [give(O + 'ichor', 4, 8)]))
        if t == 3: pools.append(pool([give(MC + 'enchanted_golden_apple'), give(MC + 'netherite_ingot', 2, 3, 2), give(MC + 'nether_star', weight=1), give(O + 'nectar', 3, 5, 2)], 2))
        if b == 'minotaur': pools.append(pool([give(O + 'ariadne_thread')]))
        table(f'bosses/{b}', 'entity', *pools)
    LOW = lambda p, k: {'type': 'minecraft:all_of', 'terms': [{'type': 'minecraft:killed_by_player'}, {'type': 'minecraft:random_chance_with_enchanted_bonus', 'enchantment': 'minecraft:looting', 'unenchanted_chance': p, 'enchanted_chance': {'type': 'minecraft:linear', 'base': p + k, 'per_level_above_first': k}}]}
    for m, own in dict(satyr=[give(O + 'satyr_horn', 0, 2, loot=1)], hoplite=[give(O + 'bronze_shard', 1, 2, loot=1)], harpy=[give(O + 'harpy_feather', 1, 2, loot=1)], shade=[give(O + 'shade_essence', 0, 2, loot=1)], empusa=[give(O + 'empusa_ember', 1, 2, loot=1)], automaton=[give(O + 'bronze_shard', 3, 5, loot=2)], spiderling=[give(O + 'arachne_silk', 0, 2, loot=1)], hel_draugr=[give(O + 'hel_rime', 1, 2, loot=1)], einheri=[nothing(3), give(O + 'silver_arm_ring')], odin_wolf=[nothing(1)]).items():
        pools = [pool(own), pool([give(O + 'obol', 0, 2, loot=1)]), pool([give(O + 'tablet_fragment')], cond=LOW(0.07 if m != 'automaton' else 0.25, 0.03))]
        if m == 'automaton': pools.append(pool([give(O + 'automaton_core')], cond=LOW(0.6, 0.1)))
        if m == 'hoplite': pools.append(pool([give(O + 'mirror_shield')], cond=LOW(0.015, 0.01)))
        if m == 'satyr': pools.append(pool([give(O + 'nectar')], cond=LOW(0.04, 0.02)))
        table(f'entities/{m}', 'entity', *pools)
    alive = {'type': 'minecraft:survives_explosion'}
    names = [n for n in blocks()] + ROUND + ['greek_brazier', 'soul_brazier', 'altar_of_the_gods'] + [f'{b}_trophy' for b in TIER] + [f'petrified_{m}' for m in MOBS]
    for f, one, wall in CUTS: names += [f'{one}_stairs'] + ([f'{one}_wall'] if wall else []); table(f'blocks/{one}_slab', 'block', {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{O}{one}_slab', 'modifier': [{'type': 'minecraft:set_count', 'count': 2, 'condition': {'type': 'minecraft:match_block', 'blocks': f'{O}{one}_slab', 'state': {'type': 'double'}}}]}], 'condition': alive})
    names.append('carved_beam')
    for n in names: table(f'blocks/{n}', 'block', pool([give(O + n)], cond=alive))
    # what somebody left in an amphora, or the amphora itself
    full = {'type': 'minecraft:match_block', 'blocks': O + 'amphora', 'state': {'full': 'true'}}
    table('blocks/amphora', 'block', pool([give(O + 'amphora')], cond={'type': 'minecraft:inverted', 'term': full}), pool([give(O + 'obol', 1, 3, 14), give(O + 'tablet_fragment', weight=6), give(MC + 'gold_nugget', 2, 7, 8), give(MC + 'emerald', 1, 2, 5), give(O + 'bronze_shard', 1, 2, 6), give(MC + 'arrow', 3, 8, 5), give(MC + 'golden_carrot', 1, 3, 4), give(O + 'nectar', weight=2), give(IF + 'silver_nugget', 2, 6, 5), give(MC + 'honey_bottle', weight=4)], cond=full))
    gear = lambda t: [nothing(30 - 8 * t), give(O + 'celestial_bronze_ingot', 1, 1 + t, 8), give(IF + 'silver_ingot', 2, 5, 8), give(MC + 'golden_apple', 1, 2, 5), give(MC + 'diamond', 1, 1 + t, 4), give(IF + 'manuscript', 1, 3, 6), give(MC + 'gold_ingot', 2, 6, 8), give(MC + 'ender_pearl', 1, 3, 4), give(O + 'nectar', 1, 2, 5)]
    enchant = {'type': 'minecraft:item', 'name': 'minecraft:book', 'weight': 1, 'modifier': [{'type': 'minecraft:enchant_with_levels', 'levels': {'type': 'minecraft:uniform', 'min': 20, 'max': 35}, 'options': '#minecraft:on_random_loot'}]}
    table('chests/shrine', 'chest', pool([give(O + 'obol', 2, 5)]), pool([give(O + 'tablet_fragment', 1, 2)]), pool(gear(1), (3, 5)), pool([nothing(3), enchant]), pool([nothing(5), give(O + 'theogony')]))
    table('chests/north_shrine', 'chest', pool([give(O + 'obol', 2, 5)]), pool([give(O + 'tablet_fragment', 1, 2)]), pool(gear(1), (3, 5)), pool([nothing(3), enchant]), pool([nothing(4), give(O + 'edda')]), pool([nothing(3), give(O + 'silver_arm_ring', 1, 2), give(O + 'hel_rime', 1, 3)]))
    for t, n in ((1, 'north_heroes'), (3, 'north_gods')):
        table(f'chests/{n}', 'chest', pool([give(O + 'obol', 3 + 2 * t, 7 + 4 * t)]), pool([give(O + 'tablet_fragment', t, 2 + t)]), pool(gear(t), (4, 5 + t)), pool([nothing(3 - t) if t < 3 else enchant, enchant]), pool([nothing(3), give(O + 'edda')]), pool([give(O + 'silver_arm_ring', 1, 1 + t), give(O + 'hel_rime', 2, 3 + t)]), *([pool([nothing(2), give(O + 'ichor', weight=t - 1), give(MC + 'netherite_scrap', 1, 2, 1)])] if t > 1 else []))
    for t, n in ((1, 'heroes'), (2, 'monsters'), (3, 'gods')):
        table(f'chests/{n}', 'chest', pool([give(O + 'obol', 3 + 2 * t, 7 + 4 * t)]), pool([give(O + 'tablet_fragment', t, 2 + t)]), pool(gear(t), (4, 5 + t)), pool([nothing(3 - t) if t < 3 else enchant, enchant]), pool([nothing(3), give(O + 'theogony'), give(O + 'mirror_shield', weight=1)]), *([pool([nothing(2), give(O + 'ichor', weight=t - 1), give(MC + 'netherite_scrap', 1, 2, 1)])] if t > 1 else []))
    # scrolls and relics of the other mods, only if they are there
    TIERS = ['common', 'rare', 'epic', 'legendary']
    for mod, what in (('dragon_grimoires', 'scrolls'), ('dragon_relics', 'relics')):
        def add(n, target, tier, p): put(f'{ID}/loot_modifiers/{what}_{n}.json', {'neoforge:conditions': [{'type': 'neoforge:mod_loaded', 'modid': mod}], 'type': 'neoforge:add_table', 'condition': {'type': 'minecraft:all_of', 'terms': [{'type': 'neoforge:loot_table_id', 'loot_table_id': target}, chance(p)]}, 'table': f'{mod}:{what}/{TIERS[tier]}'})
        for b, t in TIER.items():
            add(b, f'{O}bosses/{b}', t, 1.0)
            if t == 3: add(b + '_more', f'{O}bosses/{b}', 2, 1.0)
        for n, tier, p in (('shrine', 0, 0.35), ('heroes', 1, 0.5), ('monsters', 2, 0.4), ('gods', 2, 0.6), ('north_shrine', 0, 0.35), ('north_heroes', 1, 0.5), ('north_gods', 2, 0.6)): add('in_' + n, f'{O}chests/{n}', tier, p)


# ---- recipes

def shaped(n, pattern, key, count=1, cat='misc', result=None): put(f'{ID}/recipe/{n}.json', {'type': 'minecraft:crafting_shaped', 'category': cat, 'pattern': pattern, 'key': key, 'result': {'id': result or O + n, **({'count': count} if count > 1 else {})}})


def loose(n, items, count=1, result=None): put(f'{ID}/recipe/{n}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': items, 'result': {'id': result or O + n, **({'count': count} if count > 1 else {})}})


def cut(n, of, count=1): put(f'{ID}/recipe/{n}_from_{of.split(":")[-1]}_stonecutting.json', {'type': 'minecraft:stonecutting', 'ingredient': of, 'result': {'id': O + n, 'count': count}})


def recipes():
    B, G, I, F = O + 'celestial_bronze_ingot', O + 'olympian_gold_ingot', O + 'ichor', O + 'tablet_fragment'
    for b, own in SONGS.items(): shaped(f'song_of_{b}', ['FAF', ' B ', 'FAF'], {'F': F, 'A': own, 'B': MC + 'book'}, cat='equipment')
    loose('theogony', [MC + 'book', F]); loose('edda', [MC + 'book', F, MC + 'feather']); loose('silver_ingots_from_arm_ring', [O + 'silver_arm_ring'], 3, IF + 'silver_ingot')
    shaped('runestone', ['CD', 'DC'], {'C': MC + 'cobbled_deepslate', 'D': MC + 'stone'}, 4, 'building'); shaped('carved_beam', ['LL', 'LL'], {'L': MC + 'stripped_spruce_log'}, 4, 'building'); shaped('pine_shingles', ['SS', 'SS'], {'S': MC + 'spruce_slab'}, 4, 'building')
    loose('celestial_bronze_ingot', [O + 'bronze_shard'] * 2 + [MC + 'copper_ingot'] * 2); shaped('olympian_gold_ingot', [' G ', 'GIG', ' G '], {'G': MC + 'gold_ingot', 'I': I}, 2)
    shaped('altar_of_the_gods', ['BOB', 'PPP', 'PPP'], {'B': B, 'O': O + 'obol', 'P': O + 'polished_marble'}); loose('nectar', [MC + 'honey_bottle', IF + 'ambrosia'], 2); shaped('ariadne_thread', [' R ', 'RSR', ' R '], {'S': O + 'arachne_silk', 'R': MC + 'red_wool'}, cat='equipment')
    for n, body, front in (('mirror_shield', B, '#c:ingots/silver'), ('aegis', G, O + 'medusa_head')): shaped(n, ['BFB', 'BBB', ' B '], {'B': body, 'F': front}, cat='equipment')    # made like any other shield
    shaped('artemis_bow', [' GS', 'G S', ' GS'], {'G': G, 'S': O + 'arachne_silk'}, cat='equipment')
    for s, m in (('celestial_bronze', B), ('olympian_gold', G)):
        for p, rows in dict(helmet=['XXX', 'X X'], chestplate=['X X', 'XXX', 'XXX'], leggings=['XXX', 'X X', 'X X'], boots=['X X', 'X X']).items():
            key = {'X': m}
            if s == 'olympian_gold':    # the gold is laid over the bronze of a hero
                rows = ['XXX', 'XPX', 'XXX'] if p in ('chestplate', 'leggings') else ['XXX', 'XPX']; key = {'X': m, 'P': f'{O}celestial_bronze_{p}'}
            shaped(f'{s}_{p}', rows, key, cat='equipment')
    shaped('marble', ['CQ', 'QC'], {'C': MC + 'calcite', 'Q': MC + 'quartz'}, 4, 'building'); shaped('stygian_marble', ['MMM', 'MSM', 'MMM'], {'M': O + 'marble', 'S': O + 'shade_essence'}, 8, 'building')
    for s in ('marble', 'stygian_marble', 'runestone'):
        stone = O + s; shaped(f'polished_{s}', ['XX', 'XX'], {'X': stone}, 4, 'building'); shaped(f'{s}_bricks', ['XX', 'XX'], {'X': f'{O}polished_{s}'}, 4, 'building'); shaped(f'{s}_tiles', ['XX', 'XX'], {'X': f'{O}{s}_bricks'}, 4, 'building'); shaped(f'{s}_column', ['X', 'X', 'X'], {'X': f'{O}polished_{s}'}, 3, 'building'); shaped(f'{s}_frieze', ['XXX', 'GGG', 'XXX'], {'X': f'{O}polished_{s}', 'G': MC + 'gold_nugget'}, 6, 'building')
        put(f'{ID}/recipe/cracked_{s}_bricks.json', {'type': 'minecraft:smelting', 'category': 'blocks', 'ingredient': f'{O}{s}_bricks', 'result': {'id': f'{O}cracked_{s}_bricks'}, 'experience': 0.1, 'cookingtime': 200}); loose(f'mossy_{s}_bricks', [f'{O}{s}_bricks', MC + 'moss_block'])
        for n in (f'polished_{s}', f'{s}_bricks', f'{s}_tiles', f'{s}_column'): cut(n, stone)
    shaped('painted_frieze', ['XXX', 'BRB', 'XXX'], {'X': O + 'polished_marble', 'B': MC + 'blue_dye', 'R': MC + 'red_dye'}, 6, 'building'); shaped('marble_mosaic', ['TBT', 'BGB', 'TBT'], {'T': O + 'marble_tiles', 'B': MC + 'lapis_lazuli', 'G': MC + 'gold_nugget'}, 5, 'building'); shaped('roof_tiles', ['XX', 'XX'], {'X': MC + 'terracotta'}, 4, 'building')
    shaped('celestial_bronze_block', ['XXX', 'XXX', 'XXX'], {'X': B}, cat='building'); put(f'{ID}/recipe/celestial_bronze_ingot_from_block.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [O + 'celestial_bronze_block'], 'result': {'id': B, 'count': 9}}); shaped('bronze_plates', ['XX', 'XX'], {'X': O + 'bronze_shard'}, 4, 'building'); shaped('bronze_frieze', ['XXX', 'GGG', 'XXX'], {'X': O + 'bronze_plates', 'G': MC + 'gold_nugget'}, 6, 'building'); shaped('bronze_grate', ['X X', ' X ', 'X X'], {'X': O + 'bronze_plates'}, 5, 'building')
    for n, c in (('greek_brazier', MC + 'coal'), ('soul_brazier', O + 'shade_essence')): shaped(n, ['PCP', ' P ', 'PPP'], {'P': O + 'bronze_plates', 'C': c})
    shaped('amphora', ['X X', 'X X', ' X '], {'X': MC + 'brick'})
    for f, one, wall in CUTS:
        shaped(f'{one}_stairs', ['X  ', 'XX ', 'XXX'], {'X': O + f}, 4, 'building'); shaped(f'{one}_slab', ['XXX'], {'X': O + f}, 6, 'building'); cut(f'{one}_stairs', O + f); cut(f'{one}_slab', O + f, 2)
        if wall: shaped(f'{one}_wall', ['XXX', 'XXX'], {'X': O + f}, 6, 'building'); cut(f'{one}_wall', O + f)
    recipe_book.unlock('olympus', {'edda': F, 'altar_of_the_gods': O + 'obol', 'mirror_shield': B, 'celestial_bronze_ingot': O + 'bronze_shard'} | {f'song_of_{b}': F for b in SONGS})


# ---- tags and slots

def tags():
    solid = blocks() + ROUND + ['greek_brazier', 'soul_brazier', 'altar_of_the_gods'] + [f'{o}_{k}' for _, o, w in CUTS for k in ('stairs', 'slab') + (('wall',) if w else ())]; T = lambda path, v: put(path, {'values': v})
    T('minecraft/tags/block/mineable/pickaxe.json', [O + n for n in [q for q in solid if not q.startswith('pine_shingle')] + [f'{b}_trophy' for b in TIER] + [f'petrified_{m}' for m in MOBS]]); T('minecraft/tags/block/walls.json', [f'{O}{o}_wall' for _, o, w in CUTS if w]); T('minecraft/tags/item/walls.json', [f'{O}{o}_wall' for _, o, w in CUTS if w]); T('minecraft/tags/block/needs_iron_tool.json', [O + n for n in ('celestial_bronze_block', 'altar_of_the_gods')]); T('minecraft/tags/block/beacon_base_blocks.json', [O + 'celestial_bronze_block'])
    for k in ('stairs', 'slabs'):
        for w in ('block', 'item'): T(f'minecraft/tags/{w}/{k}.json', [f'{O}{o}_{k.rstrip("s") if k == "slabs" else k}' for _, o, _ in CUTS])
    # veins, lakes and geodes of the land around leave the halls of the North alone
    T('minecraft/tags/block/features_cannot_replace.json', [O + n for n in solid if 'runestone' in n or 'pine_shingle' in n] + [O + 'carved_beam'])
    T('minecraft/tags/block/mineable/axe.json', [O + n for n in ('carved_beam', 'pine_shingles', 'pine_shingle_stairs', 'pine_shingle_slab')])
    T(f'{ID}/tags/item/repairs_celestial_bronze.json', [O + 'celestial_bronze_ingot']); T(f'{ID}/tags/item/repairs_olympian.json', [O + 'olympian_gold_ingot']); T('c/tags/item/ingots.json', [O + 'celestial_bronze_ingot', O + 'olympian_gold_ingot'])
    for slot in dict.fromkeys(WORN.values()): T(f'curios/tags/item/{slot}.json', [O + g for g, w in WORN.items() if w == slot])
    for slot, n in SLOTS.items(): put(f'{ID}/curios/slots/{slot}.json', {'size': n, 'operation': 'SET'})
    put(f'{ID}/curios/entities/player.json', {'entities': ['minecraft:player'], 'slots': list(SLOTS)}); arms = [f'{O}{s}_%s' for s in ('celestial_bronze', 'olympian_gold')]
    for p, k in (('helmet', 'head'), ('chestplate', 'chest'), ('leggings', 'leg'), ('boots', 'foot')): T(f'minecraft/tags/item/{k}_armor.json', [a % p for a in arms])
    swords = [O + n for n in ('ares_sword', 'kronos_harpe', 'zeus_bolt', 'achilles_spear', 'poseidon_trident', 'hades_bident', 'arachne_spindle', 'gungnir')]; T('minecraft/tags/item/swords.json', swords); T('minecraft/tags/item/axes.json', [O + 'asterion_labrys']); T('minecraft/tags/item/enchantable/weapon.json', [O + 'hephaestus_hammer', O + 'mjolnir']); T('minecraft/tags/item/enchantable/durability.json', [O + n for n in (*HELD, 'aegis', 'mirror_shield')]); T('minecraft/tags/item/enchantable/bow.json', [O + 'heracles_bow', O + 'artemis_bow'])
    el = dict(fire=['chimera_breath', 'hephaestus_hammer', 'ares_sword', 'typhon_heart'], water=['poseidon_trident'], ice=['hades_bident', 'cerberus_collar', 'gleipnir'], lightning=['zeus_bolt', 'mjolnir'], plant=['medusa_head', 'arachne_spindle'], earth=['asterion_labrys', 'kronos_harpe'])
    for e, v in el.items(): T(f'iceandfire/tags/item/element/{e}.json', [{'id': O + n, 'required': False} for n in v])


# ---- advancements

def advancements():
    def adv(n, icon, crit, parent='root', frame='task', xp=0, **disp): put(f'{ID}/advancement/{n}.json', {**({'parent': f'{ID}:{parent}'} if n != 'root' else {}), 'criteria': crit, 'display': {'icon': {'id': O + icon}, 'title': {'translate': f'advancement.{ID}.{n}'}, 'description': {'translate': f'advancement.{ID}.{n}.desc'}, 'frame': frame, **disp}, 'requirements': [list(crit)], **({'rewards': {'experience': xp}} if xp else {})})
    have = lambda *n: {'has': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': [O + x for x in n] if len(n) > 1 else O + n[0]}]}}}; beat = lambda b: {'beaten': {'trigger': f'{ID}:defeated', 'conditions': {'boss': b}}}; many = lambda c: {'beaten': {'trigger': f'{ID}:defeated', 'conditions': {'count': c}}}
    adv('root', 'theogony', have('obol', 'tablet_fragment', 'theogony', 'bronze_shard', 'satyr_horn', 'harpy_feather', 'shade_essence', 'empusa_ember', 'arachne_silk', 'automaton_core'), background=f'{ID}:block/marble_mosaic', show_toast=False, announce_to_chat=False)
    adv('theogony', 'theogony', have('theogony')); adv('altar', 'altar_of_the_gods', have('altar_of_the_gods'), 'theogony'); adv('first', 'minotaur_trophy', many(1), 'altar', 'goal', 50); up = dict(nemean_lion='first', minotaur='first', chimera='nemean_lion', medusa='minotaur', arachne='medusa', talos='chimera', cerberus='first', hydra='chimera', scylla='talos', achilles='cerberus', ares='achilles', poseidon='scylla', hades='cerberus', zeus='poseidon', kronos='zeus', typhon='kronos', garm='edda', thor='garm', loki='garm', odin='thor')
    adv('edda', 'edda', have('edda')); adv('north_all', 'gungnir', {'beaten': {'trigger': f'{ID}:defeated', 'conditions': {'count': 4, 'north': True}}}, 'odin', 'challenge', 2000)
    for b, t in TIER.items(): adv(b, f'{b}_trophy', beat(b), up[b], ['task', 'goal', 'challenge'][t - 1], [100, 250, 600][t - 1])
    adv('heroes', 'celestial_bronze_helmet', many(7), 'first', 'goal', 300); adv('all', 'zeus_bolt', many(16), 'typhon', 'challenge', 3000); adv('bronze', 'celestial_bronze_chestplate', {p: {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{O}celestial_bronze_{p}'}]}} for p in ('helmet', 'chestplate', 'leggings', 'boots')}, 'altar'); adv('gold', 'olympian_gold_chestplate', {p: {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{O}olympian_gold_{p}'}]}} for p in ('helmet', 'chestplate', 'leggings', 'boots')}, 'bronze', 'challenge', 500)
    adv('aegis', 'aegis', have('aegis'), 'medusa', 'goal', 200); adv('thread', 'ariadne_thread', have('ariadne_thread'), 'minotaur')
    for n in ('bronze', 'gold'):    # all four pieces, one after another
        f = RES / f'data/{ID}/advancement/{n}.json'; a = json.loads(f.read_text()); a['requirements'] = [[k] for k in a['criteria']]; put(f'{ID}/advancement/{n}.json', a)


LAIRS = dict(   # biomes, and how the land comes to meet the building
    greek_shrine=('#minecraft:is_forest #minecraft:is_savanna #minecraft:is_hill #minecraft:is_beach plains sunflower_plains meadow cherry_grove', 'beard_thin'), labyrinth=('plains sunflower_plains #minecraft:is_forest', 'beard_thin'), nemean_cave=('#minecraft:is_savanna windswept_hills windswept_forest', 'beard_thin'),
    chimera_crag=('#minecraft:is_badlands desert', 'beard_thin'), gorgon_temple=('#minecraft:is_savanna sunflower_plains', 'beard_thin'), weavers_hall=('dark_forest pale_garden old_growth_spruce_taiga old_growth_pine_taiga', 'beard_thin'), bronze_foundry=('#minecraft:is_beach stony_shore', 'beard_thin'), underworld_gate=('nether_wastes crimson_forest warped_forest basalt_deltas', 'none'),
    lernaean_swamp=('swamp', 'none'), strait_of_messina=('ocean warm_ocean lukewarm_ocean cold_ocean', 'none'), walls_of_troy=('plains meadow birch_forest old_growth_birch_forest flower_forest', 'beard_thin'), amphitheatre_of_ares=('#minecraft:is_badlands #minecraft:is_savanna desert', 'beard_thin'), sunken_temple=('#minecraft:is_deep_ocean', 'none'),
    palace_of_hades=('soul_sand_valley', 'none'), mount_olympus=('meadow cherry_grove grove jagged_peaks frozen_peaks stony_peaks snowy_slopes windswept_hills', 'none'), tartarus=('end_highlands end_midlands', 'none'), mount_etna=('#minecraft:is_badlands #minecraft:is_savanna windswept_gravelly_hills', 'beard_thin'),
    # of the North. Garm alone lives in the Aether, and only where that world is installed
    north_shrine=('snowy_plains snowy_taiga taiga old_growth_pine_taiga old_growth_spruce_taiga windswept_hills windswept_forest dark_forest grove', 'beard_thin'), gnipahellir=('?#dragon_aether:has_structure/garm', 'none'),
    cave_of_bonds=('dark_forest pale_garden swamp mangrove_swamp', 'none'), bilskirnir=('windswept_hills windswept_forest windswept_gravelly_hills stony_shore taiga', 'beard_thin'), valhalla=('snowy_plains snowy_taiga old_growth_pine_taiga old_growth_spruce_taiga ice_spikes', 'beard_thin'))
SETS = dict(   # spacing, separation and which ones share it
    shrines=(20, 8, dict(greek_shrine=1)), trials=(24, 10, dict(labyrinth=3, nemean_cave=3, chimera_crag=3, gorgon_temple=3, weavers_hall=3, bronze_foundry=4, lernaean_swamp=4, walls_of_troy=2)), seas=(28, 11, dict(strait_of_messina=2, sunken_temple=2)),
    thrones=(38, 15, dict(amphitheatre_of_ares=2, mount_olympus=3, mount_etna=2)), underworld=(24, 9, dict(underworld_gate=3, palace_of_hades=3)), abyss=(30, 12, dict(tartarus=1)),
    # each of the North has a grid of its own, so wide that he is met about as often as his twin: snow covers more land than mountains do
    north_shrines=(24, 10, dict(north_shrine=1)), north_thrones=(52, 20, dict(valhalla=1)), north_storms=(27, 11, dict(bilskirnir=1)), north_depths=(27, 11, dict(cave_of_bonds=1)), north_gate=(20, 8, dict(gnipahellir=1)))


# those in the rock are built last of all: nobody digs through their floor afterwards. Those under the sky come before the trees, or else half trees would hang in them
NORTH_HALLS = ('gnipahellir', 'cave_of_bonds')


def worldgen():
    for n, (biomes, land) in LAIRS.items():
        put(f'{ID}/tags/worldgen/biome/has_structure/{n}.json', {'values': [{'id': b[1:], 'required': False} if b[0] == '?' else b if ':' in b else MC + b for b in biomes.split()]})
        put(f'{ID}/worldgen/structure/{n}.json', {'type': f'{ID}:lair', 'lair': n, 'biomes': f'#{ID}:has_structure/{n}', 'spawn_overrides': {}, 'step': 'top_layer_modification' if n in ('underworld_gate', 'palace_of_hades', *NORTH_HALLS) else 'surface_structures', **({'terrain_adaptation': land} if land != 'none' else {})})
    for i, (n, (space, apart, who)) in enumerate(SETS.items()): put(f'{ID}/worldgen/structure_set/{n}.json', {'placement': {'type': 'minecraft:random_spread', 'salt': 70411237 + i * 9173, 'spacing': space, 'separation': apart, **({'exclusion_zone': {'other_set': O + 'trials', 'chunk_count': 7}} if n in ('shrines', 'thrones', 'seas') else {})}, 'structures': [{'structure': O + s, 'weight': w} for s, w in who.items()]})


if __name__ == '__main__':
    for f in (damage, block_models, item_models, loot, recipes, tags, advancements, worldgen): f()
