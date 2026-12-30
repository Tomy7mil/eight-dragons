"""The shape of the Echo: noises, density, what the ground is made of, the five lands and the dimension. Called by data.py; python3 land.py alone writes only this."""
from data import put, D, T, R, ID, d, m, tag

# =========================================================================================== arithmetic of density
def op(k, a, b): return {'type': m(k), 'left': a, 'right': b}
def fold(k, xs): x = xs[0]; [x := op(k, x, y) for y in xs[1:]]; return x
add = lambda *x: fold('add', x); mul = lambda *x: fold('mul', x); sub = lambda a, b: op('sub', a, b); hi = lambda *x: fold('max', x); lo = lambda *x: fold('min', x)
one = lambda k, x: {'type': m(k), 'input': x}
clamp = lambda x, a, b: {'type': m('clamp'), 'input': x, 'min': a, 'max': b}
noise = lambda n, xz=1.0, y=0.0: {'type': m('noise'), 'noise': d(n), 'xz_scale': xz, 'y_scale': y}
flat = lambda x: {'type': m('cache'), 'input': x}
def spline(x, *points): return {'type': m('spline'), 'spline': {'coordinate': x, 'points': [{'location': a, 'value': b, 'derivative': c} for a, b, c in points]}}
Y = {'type': m('gradient'), 'axis': 'y', 'from_coordinate': 0, 'to_coordinate': 256, 'from_value': 0.0, 'to_value': 256.0}
SEA, ROOF = 56, 256


def df(name, what): put(D / f'worldgen/density_function/{name}.json', what); return d(name)


def shape():
    n = lambda name, octave, count=1, **k: put(D / f'worldgen/noise/{name}.json', {'base_octave': octave, 'octave_count': count, **k})
    n('sea', -9, 3); n('warmth', -9, 3); n('growth', -9, 3); n('hills', -7, 4); n('dunes', -6, 2); n('vault', -7, 3); n('teeth', -5, 2); n('pillars', -7, 2); n('rock', -6, 3); n('islands', -6, 2); n('patches', -4, 2)
    sea = df('sea', flat(add(noise('sea', 0.8), -0.08))); warm = df('warmth', flat(noise('warmth', 0.85))); grow = df('growth', flat(noise('growth', 0.85)))
    land = df('land', flat(clamp(mul(add(sea, 0.30), 9.0), 0.0, 1.0)))
    w, c, g, h = (clamp(add(0.5, mul(x, s * 5.0)), 0.0, 1.0) for x, s in ((warm, 1), (warm, -1), (grow, 1), (grow, -1)))
    city = df('city', flat(mul(mul(w, g), land))); desert = df('desert', flat(mul(mul(w, h), land))); bones = df('bones', flat(mul(mul(c, h), land)))
    ground = spline(sea, (-1.1, 30.0, 0.0), (-0.5, 38.0, 0.0), (-0.33, 51.0, 80.0), (-0.24, 61.0, 40.0), (0.0, 68.0, 10.0), (0.5, 75.0, 10.0), (1.1, 82.0, 0.0))
    dune = mul(desert, mul(9.0, sub(1.0, one('abs', mul(noise('dunes', 1.0), 2.2)))))
    isle = mul(sub(1.0, land), mul(74.0, hi(0.0, sub(noise('islands', 1.1), 0.34))))
    floor = df('floor', flat(add(ground, mul(add(mul(land, 9.0), 2.0), noise('hills')), dune, isle, mul(city, -17.0), mul(bones, mul(5.0, noise('dunes', 0.7))))))
    fang = mul(hi(0.0, sub(noise('teeth', 1.0), 0.16)), add(26.0, mul(city, 92.0)))
    vault = df('vault', flat(sub(add(200.0, mul(18.0, noise('vault')), mul(city, -20.0)), fang)))
    trunk = df('trunk', flat(mul(sub(noise('pillars', 1.0), 0.62), 5.5)))
    waist = one('square', mul(sub(Y, 128.0), 0.0125))
    solid = hi(mul(sub(floor, Y), 0.055), mul(sub(Y, vault), 0.045), add(trunk, mul(waist, 0.55)))
    raw = add(clamp(solid, -1.4, 1.4), mul(0.17, noise('rock', 1.0, 1.4)))
    cell = lambda n: {'mode': 'interpolate_linear', 'cell_size': n}
    final = df('final', add(one('squeeze', {'type': m('upscale'), 'input': mul({'type': m('blend_density'), 'input': raw}, 0.9), 'x': cell(4), 'y': cell(8), 'z': cell(4)}), {'type': m('beardifier')}))
    put(D / 'worldgen/noise_settings/echo.json', {'noise': {'min_y': 0, 'height': ROOF}, 'default_fluid': m('water'), 'sea_level': SEA, 'disable_mob_generation': False, 'legacy_random_source': False, 'spawn_target': [], 'material_rule': d('echo'),
        'noise_router': {'chunk_surface_level': 0.0, 'continents': sea, 'depth': 0.0, 'erosion': 0.0, 'ridges': 0.0, 'temperature': warm, 'vegetation': grow, 'final_density': final}})


LANDS = ('lamp_gardens', 'titan_ossuary', 'silent_sea', 'hanging_quarter', 'crystal_desert')


def surface():
    b = lambda n: {'type': m('block'), 'result_state': n if ':' in n else d(n)}; seq = lambda *x: {'type': m('sequence'), 'sequence': list(x)}; when = lambda c, r: {'type': m('condition'), 'if_true': c, 'then_run': r}
    biome = lambda n: {'type': m('biome'), 'biome_is': d(n)}; on, under, roof, dry = m('on_floor'), m('under_floor'), m('under_ceiling'), m('not_underwater'); patch = lambda lo_, hi_=9.0: {'type': m('noise_threshold'), 'noise': d('patches'), 'min_threshold': lo_, 'max_threshold': hi_}
    put(D / 'worldgen/material_rule/echo.json', seq(m('bedrock_floor'), m('bedrock_roof'),
        when(biome('lamp_gardens'), seq(when(on, seq(when(dry, b('murmur_moss')), b('echo_soil'))), when(under, b('echo_soil')), when(m('on_ceiling'), when(patch(0.2), b('sky_root'))))),
        when(biome('titan_ossuary'), seq(when(on, when(patch(0.42), b('titan_bone'))), when(under, b('titan_dust')), when(m('on_ceiling'), when(patch(0.45), b('titan_bone'))))),
        when(biome('silent_sea'), seq(when(on, seq(when(dry, b('murmur_moss')), when(patch(0.3), b('echo_soil')), b('titan_dust'))), when(under, b('echo_soil')))),
        when(biome('hanging_quarter'), seq(when(on, seq(when(patch(0.24), b(m('sculk'))), when(patch(-0.12, 0.05), b('echo_tiles')))), when(m('on_ceiling'), when(patch(0.35), b(m('sculk')))))),
        when(biome('crystal_desert'), seq(when(under, b('singing_sand')), when(m('on_ceiling'), when(patch(0.3), b('singing_crystal'))))),
        b('echo_stone')))


FLIES = ('lamp_moth', 'sigh')
# as dark as it can be: with nothing at all the game would divide by it, and this stays black also with the brightness at its highest
NIGHT = '#010101'


def biomes():
    # fog, water, its fog; how far one sees with eyes for the dark; how much ash floats. The land gives no light at all: the colour of the fog is only the hue of what those see who see in the dark (DeepClient), for all others it is black
    LOOK = {
        'lamp_gardens': ('#040606', '#16282c', '#030506', 78, 0.010), 'titan_ossuary': ('#050606', '#1b2123', '#040505', 82, 0.014), 'silent_sea': ('#040506', '#101c25', '#030405', 92, 0.004),
        'hanging_quarter': ('#050607', '#141a22', '#040506', 118, 0.006), 'crystal_desert': ('#060507', '#1e1826', '#050406', 84, 0.008)}
    LIFE = {
        'lamp_gardens': ([('lantern_stag', 6, 1, 3), ('bell_snail', 9, 1, 2), ('lamp_moth', 14, 2, 4)], [('listener', 5, 1, 1), ('chorister', 2, 1, 1)]),
        'titan_ossuary': ([('bell_snail', 4, 1, 1), ('lamp_moth', 5, 1, 2)], [('bone_gnawer', 12, 1, 3), ('listener', 4, 1, 1)]),
        'silent_sea': ([('sigh', 14, 2, 4), ('lamp_moth', 8, 1, 3), ('lantern_stag', 3, 1, 2)], [('chorister', 6, 1, 1), ('listener', 2, 1, 1)]),
        'hanging_quarter': ([('sigh', 5, 1, 2), ('lamp_moth', 5, 1, 2)], [('chorister', 8, 1, 2), ('bell_golem', 4, 1, 1), ('listener', 6, 1, 2)]),
        'crystal_desert': ([('bell_snail', 5, 1, 2), ('lantern_stag', 3, 1, 2)], [('crystal_urchin', 12, 1, 3), ('bell_golem', 2, 1, 1)])}
    # few and terrible: each one keeps the others away, the more the closer they are, so that about sixteen are spread over a hundred blocks around; those that hunt in packs weigh less, and still come two or three together.
    # All of them in every land, because whoever strays over a border still counts. Guards of places and of dungeons do not.
    COSTS = {d(n): {'energy_budget': b, 'charge': c} for n, c, b in (('listener', 1.0, 0.19), ('chorister', 1.0, 0.19), ('bell_golem', 1.0, 0.19), ('bone_gnawer', 0.55, 0.062), ('crystal_urchin', 0.55, 0.062))}
    spawn = lambda q: [{'type': d(n), 'weight': w, 'count': a if a == b else {'type': m('uniform'), 'min_inclusive': a, 'max_inclusive': b}} for n, w, a, b in q]
    for n in LANDS:
        fog, water, wfog, far, motes = LOOK[n]; peace, war = LIFE[n]
        put(D / f'worldgen/biome/{n}.json', {'has_precipitation': False, 'temperature': 0.6, 'downfall': 0.0, 'carvers': [], 'effects': {'water_color': water},
            'attributes': {'minecraft:visual/fog_color': fog, 'minecraft:visual/ambient_light_color': NIGHT, 'minecraft:visual/water_fog_color': wfog, 'minecraft:visual/fog_start_distance': 16.0 if n == 'hanging_quarter' else 6.0, 'minecraft:visual/fog_end_distance': float(far),
                'minecraft:visual/ambient_particles': {'modifier': 'append', 'argument': [{'particle': {'type': d('mote')}, 'probability': motes}]},
                'minecraft:audio/background_music': {'default': {'sound': d('music.echo'), 'min_delay': 500, 'max_delay': 2200}},
                'minecraft:gameplay/natural_mob_spawns': {'modifier': 'overlay', 'argument': {'spawn_costs': COSTS, 'spawns_by_category': {'creature': spawn([q for q in peace if q[0] not in FLIES]), 'monster': spawn(war), 'ambient': spawn([q for q in peace if q[0] in FLIES])}}}},
            'features': [[], [], [d('rock')], [], [], [], [], [d(n)], [d('vault')], [d(n + '_plants')], []]})
    for f in ('rock', 'vault', *LANDS, *(n + '_plants' for n in LANDS)): put(D / f'worldgen/feature/{f}.json', {'type': d('echo'), 'kind': f}); put(D / f'worldgen/placed_feature/{f}.json', {'feature': d(f), 'placement': []})
    P = lambda a=-1.0, b=1.0: [a, b]
    def at(n, sea, warm, grow): return {'biome': d(n), 'parameters': {'temperature': warm, 'humidity': grow, 'continentalness': sea, 'erosion': [-1.0, 1.0], 'depth': 0.0, 'weirdness': [-1.0, 1.0], 'offset': 0.0}}
    S = [-1.0, -0.27]; L = [-0.27, 1.0]; no, yes = [-1.0, 0.0], [0.0, 1.0]; every = [-1.0, 1.0]
    put(D / 'dimension/echo.json', {'type': d('echo'), 'generator': {'type': m('noise'), 'settings': d('echo'), 'biome_source': {'type': m('multi_noise'), 'biomes': [at('silent_sea', S, every, every), at('lamp_gardens', L, no, yes), at('titan_ossuary', L, no, no), at('hanging_quarter', L, yes, yes), at('crystal_desert', L, yes, no)]}}})
    put(D / 'dimension_type/echo.json', {'ambient_light': 0.0, 'cardinal_light': 'default', 'coordinate_scale': 1.0, 'has_ceiling': True, 'has_ender_dragon_fight': False, 'has_fixed_time': True, 'has_skylight': False, 'height': ROOF, 'logical_height': ROOF, 'min_y': 0, 'infiniburn': '#minecraft:infiniburn_overworld',
        'monster_spawn_block_light_limit': 15, 'monster_spawn_light_level': 15, 'skybox': 'none',
        'attributes': {'minecraft:gameplay/bed_rule': {'can_set_spawn': 'never', 'can_sleep': 'never', 'destroy_on_use': False, 'error_message': {'translate': 'message.dragon_deep.bed'}}, 'minecraft:gameplay/straw_bed_rule': {'can_set_spawn': 'never', 'can_sleep': 'never', 'destroy_on_use': False, 'error_message': {'translate': 'message.dragon_deep.bed'}}, 'minecraft:gameplay/can_start_raid': False, 'minecraft:gameplay/sky_light_level': 4.0,
            'minecraft:visual/ambient_light_color': NIGHT, 'minecraft:visual/sky_light_color': '#000000', 'minecraft:visual/sky_light_factor': 0.0, 'minecraft:visual/fog_start_distance': 6.0, 'minecraft:visual/fog_end_distance': 84.0,
        # no clouds under a vault: shader packs draw their own and only ask how high they are
        # and a sun that is exactly at the horizon, where they give it neither rays nor day
        'minecraft:visual/cloud_height': 100000.0, 'minecraft:visual/sun_angle': 90.0}})
    tag(f'{ID}/tags/worldgen/biome/echo', [d(n) for n in LANDS])


def main(): shape(); surface(); biomes()


if __name__ == '__main__': main()
