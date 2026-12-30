"""The shape of the Aether: halls over one another as in the Nether, but higher and wider, what they are made of, the five lands, what grows and lives there, and where the buildings stand. Called by data.py."""
from twin import put, tag, D, T, ID, d, m

ROOF, SEA = 160, 32
LANDS = ('aether_wastes', 'dawn_forest', 'dusk_forest', 'anima_valley', 'ice_deltas')
op = lambda k, a, b: {'type': m(k), 'left': a, 'right': b}
ramp = lambda y0, v0, y1, v1: {'type': m('gradient'), 'axis': 'y', 'from_coordinate': y0, 'from_value': v0, 'to_coordinate': y1, 'to_value': v1}
lerp = lambda t, a, b: {'type': m('lerp'), 'alpha': t, 'first': a, 'second': b}


def shape():
    n = lambda name, octave, count=1, **k: put(D / f'worldgen/noise/{name}.json', {'base_octave': octave, 'octave_count': count, **k})
    n('warmth', -7, 2); n('growth', -7, 2); n('ground', -4); n('drifts', -5, 3); n('shore', -6, 3); n('bare', -3, 3); n('wart', -3, 3)
    put(D / 'worldgen/density_function/halls.json', {'type': m('old_blended_noise'), 'smear_scale_multiplier': 8.0, 'xz_factor': 104.0, 'xz_scale': 0.25, 'y_factor': 68.0, 'y_scale': 0.375})
    cell = lambda k: {'cell_size': k, 'mode': 'interpolate_linear'}; flat = lambda name: {'type': m('noise'), 'noise': d(name), 'xz_scale': 0.23, 'y_scale': 0.0}
    halls = lerp(ramp(-8, 0.0, 24, 1.0), 2.5, lerp(ramp(ROOF - 24, 1.0, ROOF, 0.0), 0.9375, d('halls')))
    final = op('add', {'type': m('squeeze'), 'input': {'type': m('upscale'), 'input': op('mul', {'type': m('blend_density'), 'input': halls}, 0.64), 'x': cell(4), 'y': cell(8), 'z': cell(4)}}, {'type': m('beardifier')})
    put(D / 'worldgen/noise_settings/aether.json', {'noise': {'min_y': 0, 'height': ROOF}, 'default_fluid': d('liquid_aether'), 'sea_level': SEA, 'disable_mob_generation': False, 'legacy_random_source': False, 'spawn_target': [], 'material_rule': d('aether'),
        'noise_router': {'chunk_surface_level': 0.0, 'continents': 0.0, 'depth': 0.0, 'erosion': 0.0, 'ridges': 0.0, 'temperature': flat('warmth'), 'vegetation': flat('growth'), 'final_density': final}})


def surface():
    b = lambda n: {'type': m('block'), 'result_state': n if ':' in n else d(n)}; seq = lambda *x: {'type': m('sequence'), 'sequence': list(x)}; when = lambda c, r: {'type': m('condition'), 'if_true': c, 'then_run': r}; no = lambda c: {'type': m('not'), 'invert': c}
    biome = lambda n: {'type': m('biome'), 'biome_is': d(n)}; patch = lambda noise, lo, hi=9.0: {'type': m('noise_threshold'), 'noise': d(noise), 'min_threshold': lo, 'max_threshold': hi}
    above = lambda y, depth=False: {'type': m('y_above'), 'add_stone_depth': depth, 'anchor': {'absolute': y}, 'surface_depth_multiplier': 0}; floor, under, vault = m('on_floor'), m('under_floor'), m('under_ceiling')
    shore = lambda r: when(above(30, True), when(no(above(35, True)), r))
    grove = lambda n, frond: when(biome(n + '_forest'), when(floor, when(no(patch('bare', 0.54)), when(above(31), seq(when(patch('wart', 1.17), b(frond)), b(n + '_nylium'))))))
    put(D / 'worldgen/material_rule/aether.json', seq(m('bedrock_floor'), m('bedrock_roof'), when({'type': m('y_above'), 'add_stone_depth': False, 'anchor': {'below_top': 5}, 'surface_depth_multiplier': 0}, b('aetherrack')),
        when(biome('ice_deltas'), seq(when(vault, b('ice_column')), when(under, seq(when(patch('drifts', 0.35), shore(b(m('snow_block')))), when(patch('ground', 0.0), b('ice_column')), b('whitestone'))))),
        when(biome('anima_valley'), seq(when(vault, seq(when(patch('ground', 0.0), b('anima_sand')), b('anima_soil'))), when(under, seq(when(patch('ground', 0.0), b('anima_sand')), b('anima_soil'))))),
        grove('dawn', 'dawn_frond'), grove('dusk', 'dusk_frond'),
        when(biome('aether_wastes'), seq(when(under, when(patch('shore', 0.1), shore(b('anima_sand')))), when(floor, when(patch('drifts', 0.52), when(above(35), b(m('snow_block'))))))),
        b('aetherrack')))


# what stands in each land besides the ores, by step of the making of the world; the order has to be the same everywhere
ALL = {4: ['delta', 'small_columns', 'large_columns', 'spires', 'wings'], 7: ['spring_open', 'white_fire', 'starstone', 'icicles', 'snow', 'rime', 'spring_closed', 'spring_closed_double', 'anima_pockets', 'whitestone_pockets', 'silver', 'silver_deltas', 'sky_basalt', 'sky_basalt_deltas', 'debris_large', 'debris_small'], 9: ['dawn_trees', 'dusk_trees', 'dawn_plants', 'dusk_plants']}
COMMON = ['spring_open', 'white_fire', 'starstone', 'icicles', 'snow', 'rime', 'debris_large', 'debris_small', 'whitestone_pockets', 'anima_pockets']
GROWS = {'aether_wastes': ['spring_closed', 'silver', 'sky_basalt'], 'dawn_forest': ['spring_closed', 'silver', 'sky_basalt', 'dawn_trees', 'dawn_plants'], 'dusk_forest': ['spring_closed', 'silver', 'sky_basalt', 'dusk_trees', 'dusk_plants'], 'anima_valley': ['wings', 'spring_closed', 'silver', 'sky_basalt'], 'ice_deltas': ['delta', 'small_columns', 'large_columns', 'spires', 'spring_closed_double', 'silver_deltas', 'sky_basalt_deltas']}


def features():
    f = lambda n, what: put(D / f'worldgen/feature/{n}.json', what); square, here = {'type': m('in_square')}, {'type': m('biome')}
    def place(n, *how, of=None): put(D / f'worldgen/placed_feature/{n}.json', {'feature': d(of or n), 'placement': list(how)})
    times = lambda k: {'type': m('count'), 'count': k}; height = lambda lo, hi, kind='uniform': {'type': m('height_range'), 'height': {'type': m(kind), 'min_inclusive': lo, 'max_inclusive': hi}}; edge = lambda k: height({'above_bottom': k}, {'below_top': k}); y = lambda a, b: height({'absolute': a}, {'absolute': b})
    ore = lambda n, state, size, on='aetherrack': f(n, {'type': m('ore'), 'discard_chance_on_air_exposure': 0.0, 'size': size, 'targets': [{'state': d(state), 'target': {'predicate_type': m('block_match'), 'block': d(on)}}]})
    ore('sky_basalt', 'sky_basalt_ore', 14); place('sky_basalt', times(20), square, edge(10), here); place('sky_basalt_deltas', times(38), square, edge(10), here, of='sky_basalt')
    ore('silver', 'aether_silver_ore', 10); place('silver', times(13), square, edge(10), here); place('silver_deltas', times(24), square, edge(10), here, of='silver')
    ore('rime', 'rime_block', 33); place('rime', times(4), square, y(27, 36), here); ore('whitestone_pockets', 'whitestone', 33); place('whitestone_pockets', times(2), square, y(5, 31), here); ore('anima_pockets', 'anima_sand', 12); place('anima_pockets', times(6), square, y(0, 31), here)
    for n, size, how in (('debris_large', 3, height({'absolute': 8}, {'absolute': 24}, 'trapezoid')), ('debris_small', 2, edge(8))):
        f(n, {'type': m('scattered_ore'), 'discard_chance_on_air_exposure': 1.0, 'size': size, 'targets': [{'state': d('celestial_debris'), 'target': {'predicate_type': m('tag_match'), 'tag': d('base_stone')}}]}); place(n, square, how, here)
    liquid = {'id': d('liquid_aether'), 'properties': {'level': '8', 'source': 'true'}}
    f('spring_closed', {'type': m('spring_feature'), 'hole_count': 0, 'requires_block_below': False, 'rock_count': 5, 'state': liquid, 'valid_blocks': d('aetherrack')}); place('spring_closed', times(14), square, edge(10), here); place('spring_closed_double', times(28), square, edge(10), here, of='spring_closed')
    f('spring_open', {'type': m('spring_feature'), 'hole_count': 1, 'requires_block_below': False, 'rock_count': 4, 'state': liquid, 'valid_blocks': [d('aetherrack')]}); place('spring_open', times(6), square, edge(4), here)
    f('delta', {'type': m('delta_feature'), 'contents': d('liquid_aether'), 'rim': d('rime_block'), 'size': {'type': m('uniform'), 'min_inclusive': 3, 'max_inclusive': 7}, 'rim_size': {'type': m('uniform'), 'min_inclusive': 0, 'max_inclusive': 2}})
    layer = lambda k: {'type': m('count_on_every_layer'), 'count': k}; place('delta', layer(34), here)
    air = {'type': m('any_of'), 'predicates': [{'type': m('matching_block_tag'), 'tag': m('air')}, {'type': m('all_of'), 'predicates': [{'type': m('matching_blocks'), 'blocks': d('liquid_aether')}, {'type': m('height_range'), 'min_inclusive': {'above_bottom': 0}, 'max_inclusive': {'relative_to_sea_level': 0}}]}]}
    def columns(n, lo, hi, reach, count, wide):
        f(n, {'type': m('stepped_column_cluster'), 'block': {'id': d('ice_column'), 'properties': {'axis': 'y'}}, 'can_replace': air, 'cannot_place_on': '#' + d('no_columns_on'), 'cluster_reach': reach, 'column_count': count, 'column_reach': wide if isinstance(wide, int) else {'type': m('uniform'), 'min_inclusive': wide[0], 'max_inclusive': wide[1]}, 'continue_through': {'type': m('matching_blocks'), 'blocks': d('ice_column')}, 'height': {'type': m('uniform'), 'min_inclusive': lo, 'max_inclusive': hi}})
    columns('small_columns', 1, 4, 5, 50, 1); place('small_columns', layer(4), here); columns('large_columns', 5, 10, 8, 15, (2, 3)); place('large_columns', layer(2), here)
    for kind in ('starstone', 'icicles', 'snow', 'white_fire', 'dawn_trees', 'dusk_trees', 'dawn_plants', 'dusk_plants', 'wings', 'spires'): f(kind, {'type': d('aether'), 'kind': kind}); place(kind)


# fog, the light that comes from everywhere, what floats and how much of it, the voice of the land
LOOK = {'aether_wastes': ('#dde8f6', '#8f9bb2', 'rising_snow', 0.012), 'dawn_forest': ('#f2cfc4', '#a08a8c', 'dawn_mote', 0.012), 'dusk_forest': ('#a9a6dc', '#70709c', 'dusk_mote', 0.012), 'anima_valley': ('#c4d3e6', '#8793a8', 'anima', 0.006), 'ice_deltas': ('#b8d6f0', '#7c94b0', 'cold_mist', 0.02)}
RIDE = ('snowstrider', 60, 1, 2)
# who comes, how often and how many at once: as in the land of the Nether that is the twin of this one
LIFE = {'aether_wastes': [('zombified_cowling', 100, 4, 4), ('ice_slime', 2, 4, 4), (m('enderman'), 1, 4, 4), ('cowling', 15, 4, 4), ('skyray', 50, 4, 4)], 'dawn_forest': [('zombified_cowling', 1, 2, 4), ('aurochs', 9, 3, 4), ('cowling', 5, 3, 4)], 'dusk_forest': [(m('enderman'), 1, 4, 4)],
    'anima_valley': [(m('stray'), 20, 5, 5), (m('enderman'), 1, 4, 4), ('skyray', 50, 4, 4)], 'ice_deltas': [('ice_slime', 100, 2, 5), ('skyray', 40, 1, 1)]}


def biomes():
    group = lambda a, b: a if a == b else {'type': m('uniform'), 'min_inclusive': a, 'max_inclusive': b}; spawn = lambda q: [{'type': n if ':' in n else d(n), 'weight': w, 'count': group(a, b)} for n, w, a, b in q]
    costs = {'anima_valley': {m('stray'): {'charge': 0.7, 'energy_budget': 0.15}, m('enderman'): {'charge': 0.7, 'energy_budget': 0.15}, d('snowstrider'): {'charge': 0.7, 'energy_budget': 0.15}, d('skyray'): {'charge': 0.7, 'energy_budget': 0.15}}, 'dusk_forest': {m('enderman'): {'charge': 1.0, 'energy_budget': 0.12}}}
    for n in LANDS:
        fog, light, floats, often = LOOK[n]; mine = COMMON + GROWS[n]; steps = [[] for _ in range(11)]
        for k, every in ALL.items(): steps[k] = [d(q) for q in every if q in mine]
        lost = [q for q in mine if not any(q in e for e in ALL.values())]; assert not lost, lost
        put(D / f'worldgen/biome/{n}.json', {'has_precipitation': False, 'temperature': 0.2, 'downfall': 0.0, 'carvers': [], 'effects': {'water_color': '#8fb8ec'},
            'attributes': {'minecraft:visual/fog_color': fog, 'minecraft:visual/ambient_light_color': light, 'minecraft:visual/water_fog_color': '#7fa6dc', 'minecraft:visual/ambient_particles': {'modifier': 'append', 'argument': [{'particle': {'type': d(floats)}, 'probability': often}]},
                # as often as in the lands of the Nether; the twin of the warped forest has no music either
                'minecraft:audio/ambient_sounds': {'loop': d(f'ambience.{n}.loop'), 'additions': {'sound': d(f'ambience.{n}.additions'), 'tick_chance': 0.0111}, 'mood': {'sound': d(f'ambience.{n}.mood'), 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.0}},
                'minecraft:audio/background_music': {'default': {'sound': d(f'music.{n}'), 'min_delay': 12000, 'max_delay': 24000}} if n != 'dusk_forest' else {},
                'minecraft:gameplay/natural_mob_spawns': {'modifier': 'overlay', 'argument': {'spawn_costs': costs.get(n, {}), 'spawns_by_category': {'creature': spawn([RIDE]), 'monster': spawn(LIFE[n])}}}},
            'features': steps})
    P = lambda warm, grow, offset=0.0: {'temperature': warm, 'humidity': grow, 'continentalness': 0.0, 'erosion': 0.0, 'depth': 0.0, 'weirdness': 0.0, 'offset': offset}
    where = {'aether_wastes': P(0.0, 0.0), 'anima_valley': P(0.0, -0.5), 'dawn_forest': P(0.42, 0.0), 'dusk_forest': P(0.0, 0.48, 0.3), 'ice_deltas': P(-0.5, 0.0, 0.17)}
    put(D / 'dimension/aether.json', {'type': d('aether'), 'generator': {'type': m('noise'), 'settings': d('aether'), 'biome_source': {'type': m('multi_noise'), 'biomes': [{'biome': d(k), 'parameters': v} for k, v in where.items()]}}})
    bed = {'can_set_spawn': 'never', 'can_sleep': 'never', 'destroy_on_use': False, 'error_message': {'translate': 'message.dragon_aether.bed'}}
    put(D / 'dimension_type/aether.json', {'ambient_light': 0.32, 'cardinal_light': 'nether', 'coordinate_scale': 8.0, 'has_ceiling': True, 'has_ender_dragon_fight': False, 'has_fixed_time': True, 'has_skylight': False, 'height': 256, 'logical_height': ROOF, 'min_y': 0, 'infiniburn': '#' + d('infiniburn'), 'monster_spawn_block_light_limit': 15, 'monster_spawn_light_level': 7, 'skybox': 'none',
        'attributes': {'minecraft:gameplay/bed_rule': bed, 'minecraft:gameplay/straw_bed_rule': bed, 'minecraft:gameplay/can_start_raid': False, 'minecraft:gameplay/respawn_anchor_works': True, 'minecraft:gameplay/sky_light_level': 4.0, 'minecraft:gameplay/snow_golem_melts': False, 'minecraft:gameplay/piglins_zombify': False,
            'minecraft:visual/ambient_light_color': '#8f9bb2', 'minecraft:visual/sky_light_color': '#cfe2ff', 'minecraft:visual/sky_light_factor': 0.0, 'minecraft:visual/fog_start_distance': 18.0, 'minecraft:visual/fog_end_distance': 176.0, 'minecraft:visual/cloud_height': 100000.0}})
    tag(f'{ID}/tags/worldgen/biome/is_aether', [d(n) for n in LANDS])
    # strays come elsewhere only under the open sky
    tag('minecraft/tags/worldgen/biome/spawns_cold_variants_underground', [d(n) for n in LANDS])


# ruined portals: in the lands and in the ways in which those of the Nether lie about (lie, how often there is air around it, weight), and what the land has made of them
RUINS = {'': ('standard', 'plain', [('underground', 1.0, 1), ('standing', 0.0, 1)]), '_desert': ('desert', 'desert', [('buried', 0.0, 1)]), '_jungle': ('jungle', 'jungle', [('standing', 0.0, 1)]), '_swamp': ('swamp', 'swamp', [('sunken', 0.0, 1)]),
         '_mountain': ('mountain', 'mountain', [('mountain', 1.0, 1), ('standing', 0.0, 1)]), '_ocean': ('ocean', 'ocean', [('sunken', 0.0, 1)]), '_aether': (None, 'aether', [('aether', 0.5, 1)])}


def buildings():
    where = lambda n, biomes: tag(f'{ID}/tags/worldgen/biome/has_structure/{n}', biomes); here = [d(n) for n in LANDS]
    where('fortress', here); where('bastion', [b for b in here if 'deltas' not in b]); where('observatory', [b for b in here if 'forest' not in b]); [where('ruined_portal' + k, ['#' + m('has_structure/ruined_portal_' + v[0])] if v[0] else here) for k, v in RUINS.items()]; where('garm', [d('anima_valley')])
    group = lambda a, b: a if a == b else {'type': m('uniform'), 'min_inclusive': a, 'max_inclusive': b}; spawns = [('ice_blaze', 10, 2, 3), ('zombified_cowling', 5, 4, 4), ('hoar_skeleton', 8, 5, 5), (m('stray'), 2, 5, 5), ('ice_slime', 3, 4, 4)]
    guard = {'monster': {'bounding_box': 'piece', 'spawns': [{'type': n if ':' in n else d(n), 'weight': w, 'count': group(a, b)} for n, w, a, b in spawns]}}; quiet = {'monster': {'bounding_box': 'piece', 'spawns': []}}
    for n, over in (('fortress', guard), ('bastion', quiet), ('observatory', quiet)): put(D / f'worldgen/structure/{n}.json', {'type': d('place'), 'place': n, 'biomes': '#' + d('has_structure/' + n), 'spawn_overrides': over, 'step': 'surface_structures', 'terrain_adaptation': 'none'})
    spread = lambda far, near, salt, **k: {'type': m('random_spread'), 'spacing': far, 'separation': near, 'salt': salt, **k}
    put(D / 'worldgen/structure_set/complexes.json', {'structures': [{'structure': d('fortress'), 'weight': 2}, {'structure': d('bastion'), 'weight': 3}], 'placement': spread(27, 9, 560213877)})
    put(D / 'worldgen/structure_set/observatory.json', {'structures': [{'structure': d('observatory'), 'weight': 1}], 'placement': spread(30, 12, 318840265, exclusion_zone={'other_set': d('complexes'), 'chunk_count': 7})})
    for k, (_, dress, ways) in RUINS.items(): put(D / f'worldgen/structure/ruined_portal{k}.json', {'type': d('ruin'), 'dress': dress, 'ways': [{'lie': a, 'hollow': b, 'weight': c} for a, b, c in ways], 'biomes': '#' + d('has_structure/ruined_portal' + k), 'spawn_overrides': {}, 'step': 'surface_structures', 'terrain_adaptation': 'none'})
    put(D / 'worldgen/structure_set/ruined_portal.json', {'structures': [{'structure': d('ruined_portal' + k), 'weight': 1} for k in RUINS], 'placement': spread(40, 15, 747120934)})
    tag(f'{ID}/tags/worldgen/structure/places', [d(n) for n in ('fortress', 'bastion', 'observatory')])


def main():
    import shutil
    shutil.rmtree(D / 'worldgen', ignore_errors=True); shutil.rmtree(T / ID / 'tags/worldgen', ignore_errors=True); shape(); surface(); features(); biomes(); buildings()


if __name__ == '__main__': main()
