"""What the Aether sounds like: python3 noises.py            writes sounds.json
                                 python3 noises.py check [names]   measures them beside their twins
It is the twin of the Nether, and so are its voices: each sound is the game's OWN, named in the list and never copied into our files, lower than that of its twin, and most of them with a second voice of
the game under it (cattle under the cowlings, the stray under the hoar skeletons, breaking ice under what breaks). dragonaether.client.Layers plays the two together. How loud each one is is not guessed: the files of the
game that lie on this machine are measured, and the pair is made as loud as the twin, as the ear weighs it (dB(A), the loudest tenth of a second, the mean of all variants)."""
import functools, json, subprocess, sys
from pathlib import Path
import numpy as np
HERE = Path(__file__).resolve(); ID = 'dragon_aether'; OUT = HERE.parents[2] / f'aether/src/main/resources/assets/{ID}'; R = 44100
GAME = Path.home() / '.gradle/caches/neoformruntime/assets'

# ---------------------------------------------------------------------------------------------------- what there is
# name: (twin, [(event of the game, pitch, weight)...] or [(event, pitch)], [(what lies under it, pitch, dB below it)...], English, Spanish)
X = {}
def e(name, twin, over, *under, en=None, es=None, **more): X[name] = dict(twin=twin, over=[over] if isinstance(over, tuple) else over, under=under, text=(en, es) if en else None, **more)
def kin(name, twin, pitch, table, **words):
    """a creature: for each occasion of its twin the same occasion, lower, and what lies under it"""
    for what, under in table.items(): en, es = words.get(what, (None, None)); e(f'entity.{name}.{what}', f'entity.{twin}.{what}', (f'entity.{twin}.{what}', pitch), *under, en=en, es=es)


STEP = ('Footsteps', 'Pasos')
kin('cowling', 'piglin', .82, {'ambient': [('entity.cow_moody.ambient', .74, -5)], 'angry': [('entity.ravager.attack', .92, -5)], 'celebrate': [('entity.cow_moody.ambient', .95, -5)], 'jealous': [('entity.cow.hurt', .78, -7)], 'admiring_item': [('entity.cow_moody.ambient', .84, -7)], 'retreat': [('entity.cow.hurt', .92, -5)], 'hurt': [('entity.cow_moody.hurt', .84, -4)], 'death': [('entity.cow_moody.death', .76, -3)],
    'step': [('entity.cow.step', .9, -3)], 'converted_to_zombified': [('entity.cow_moody.death', .66, -5)]}, ambient=('Cowling grunts', 'Gruñe un cowling'), angry=('Cowling grunts angrily', 'Gruñe un cowling enfadado'), celebrate=('Cowling celebrates', 'Un cowling lo celebra'), jealous=('Cowling grunts enviously', 'Gruñe un cowling envidioso'), admiring_item=('Cowling admires item', 'Un cowling admira algo'),
    retreat=('Cowling retreats', 'Se retira un cowling'), hurt=('Cowling hurts', 'Un cowling recibe daño'), death=('Cowling dies', 'Muere un cowling'), step=STEP, converted_to_zombified=('Cowling turns into a zombified one', 'Un cowling se zombifica'))
kin('cowling_brute', 'piglin_brute', .8, {'ambient': [('entity.ravager.ambient', .8, -5)], 'angry': [('entity.ravager.roar', .86, -5)], 'hurt': [('entity.ravager.hurt', .86, -5)], 'death': [('entity.ravager.death', .82, -4)], 'step': [('entity.cow.step', .8, -3)], 'converted_to_zombified': [('entity.ravager.stunned', .72, -5)]},
    ambient=('Cowling brute grunts', 'Gruñe un cowling bruto'), angry=('Cowling brute grunts angrily', 'Gruñe un cowling bruto enfadado'), hurt=('Cowling brute hurts', 'Un cowling bruto recibe daño'), death=('Cowling brute dies', 'Muere un cowling bruto'), step=STEP, converted_to_zombified=('Cowling brute turns into a zombified one', 'Un cowling bruto se zombifica'))
kin('zombified_cowling', 'zombified_piglin', .82, {'ambient': [('entity.cow_moody.ambient', .64, -5)], 'angry': [('entity.ravager.stunned', .68, -4)], 'hurt': [('entity.cow_moody.hurt', .66, -4)], 'death': [('entity.ravager.stunned', .62, -4)]},
    ambient=('Zombified cowling grunts', 'Gruñe un cowling zombificado'), angry=('Zombified cowling grunts angrily', 'Gruñe un cowling zombificado enfadado'), hurt=('Zombified cowling hurts', 'Un cowling zombificado recibe daño'), death=('Zombified cowling dies', 'Muere un cowling zombificado'))
kin('aurochs', 'hoglin', .8, {'ambient': [('entity.cow.ambient', .64, -4)], 'angry': [('entity.ravager.ambient', .76, -4)], 'attack': [('entity.ravager.attack', .8, -2)], 'hurt': [('entity.cow.hurt', .66, -4)], 'death': [('entity.cow_moody.death', .64, -3)], 'retreat': [('entity.cow.ambient', .8, -5)], 'step': [('entity.cow.step', .7, -3)], 'converted_to_zombified': [('entity.ravager.death', .66, -5)]},
    ambient=('Aurochs growls', 'Gruñe un uro'), angry=('Aurochs growls angrily', 'Gruñe un uro enfadado'), attack=('Aurochs attacks', 'Ataca un uro'), hurt=('Aurochs hurts', 'Un uro recibe daño'), death=('Aurochs dies', 'Muere un uro'), retreat=('Aurochs retreats', 'Se retira un uro'), step=STEP, converted_to_zombified=('Aurochs turns into a zombified one', 'Un uro se zombifica'))
kin('zombified_aurochs', 'zoglin', .8, {'ambient': [('entity.cow.ambient', .62, -5)], 'angry': [('entity.ravager.stunned', .64, -4)], 'attack': [('entity.ravager.attack', .7, -2)], 'hurt': [('entity.cow_moody.hurt', .64, -4)], 'death': [('entity.ravager.death', .64, -4)], 'step': [('entity.cow.step', .66, -4)]},
    ambient=('Zombified aurochs growls', 'Gruñe un uro zombificado'), angry=('Zombified aurochs growls angrily', 'Gruñe un uro zombificado enfadado'), attack=('Zombified aurochs attacks', 'Ataca un uro zombificado'), hurt=('Zombified aurochs hurts', 'Un uro zombificado recibe daño'), death=('Zombified aurochs dies', 'Muere un uro zombificado'), step=STEP)
kin('ice_blaze', 'blaze', .74, {'ambient': [('entity.breeze.idle_air', .66, -1)], 'burn': [('block.ice_crystal.hit', .8, -4)], 'hurt': [('block.ice.break', .8, -1)], 'death': [('entity.breeze.death', .72, -1), ('block.glass.break', .66, -7)], 'shoot': [('entity.breeze.shoot', .84, -1)]},
    ambient=('Ice blaze breathes', 'Respira un blaze de hielo'), burn=('Ice blaze crackles', 'Crepita un blaze de hielo'), hurt=('Ice blaze hurts', 'Un blaze de hielo recibe daño'), death=('Ice blaze dies', 'Muere un blaze de hielo'), shoot=('Ice blaze shoots', 'Dispara un blaze de hielo'))
kin('hoar_skeleton', 'wither_skeleton', .78, {'ambient': [('entity.stray.ambient', .76, 1)], 'hurt': [('entity.stray.hurt', .78, -1)], 'death': [('entity.stray.death', .74, -2)], 'step': [('entity.stray.step', .8, -1)]},
    ambient=('Hoar skeleton rattles', 'Traquetea un esqueleto níveo'), hurt=('Hoar skeleton hurts', 'Un esqueleto níveo recibe daño'), death=('Hoar skeleton dies', 'Muere un esqueleto níveo'), step=STEP)
kin('skyray', 'ghast', .74, {'ambient': [('entity.elder_guardian.ambient', .8, -4)], 'hurt': [('entity.phantom.hurt', .7, -5)], 'death': [('entity.phantom.death', .66, -4)], 'warn': [('entity.breeze.inhale', .76, -4)], 'shoot': [('entity.breeze.shoot', .76, -2)], 'scream': [('entity.phantom.hurt', .66, -6)]},
    ambient=('Skyray cries', 'Llora un celaje'), hurt=('Skyray hurts', 'Un celaje recibe daño'), death=('Skyray dies', 'Muere un celaje'), warn=('Skyray draws breath', 'Un celaje toma aire'), shoot=('Skyray shoots', 'Dispara un celaje'), scream=('Skyray screams', 'Chilla un celaje'))
kin('ice_slime', 'magma_cube', .74, {'hurt': [('block.packed_ice.break', .8, -1)], 'hurt_small': [('block.packed_ice.hit', 1, -1)], 'death': [('block.ice.break', .72, -1)], 'death_small': [('block.ice.break', .95, -4)], 'jump': [('block.packed_ice.step', .7, -2)], 'squish': [('block.packed_ice.hit', .72, 0)], 'squish_small': [('block.packed_ice.hit', .95, -1)]},
    hurt=('Ice slime hurts', 'Un slime de hielo recibe daño'), hurt_small=('Ice slime hurts', 'Un slime de hielo recibe daño'), death=('Ice slime dies', 'Muere un slime de hielo'), death_small=('Ice slime dies', 'Muere un slime de hielo'), jump=('Ice slime squishes', 'Se aplasta un slime de hielo'), squish=('Ice slime squishes', 'Se aplasta un slime de hielo'), squish_small=('Ice slime squishes', 'Se aplasta un slime de hielo'))
kin('snowstrider', 'strider', .68, {'ambient': [('entity.camel_husk.ambient', .84, -3)], 'happy': [('entity.camel_husk.ambient', .95, -5)], 'retreat': [('entity.camel_husk.hurt', .78, -4)], 'hurt': [('entity.camel_husk.hurt', .84, -4)], 'death': [('entity.camel_husk.death', .76, -4)], 'eat': [('entity.camel_husk.eat', .84, -5)], 'step': [('block.powder_snow.step', .8, -4)], 'step_lava': [('block.powder_snow.step', .66, -4)]},
    ambient=('Snowstrider rasps', 'Carraspea un nevagante'), happy=('Snowstrider rasps', 'Carraspea un nevagante'), retreat=('Snowstrider retreats', 'Se retira un nevagante'), hurt=('Snowstrider hurts', 'Un nevagante recibe daño'), death=('Snowstrider dies', 'Muere un nevagante'), eat=('Snowstrider eats', 'Come un nevagante'), step=STEP, step_lava=STEP)
kin('solstice', 'wither', .72, {'ambient': [('entity.elder_guardian.curse', .7, -5)], 'hurt': [('block.glass.break', .56, -2)], 'death': [('block.bell.resonate', .62, -1)], 'shoot': [('entity.breeze.shoot', .7, -1)], 'spawn': [('entity.elder_guardian.curse', .64, 0)], 'break_block': [('block.packed_ice.break', .62, -4)]},
    ambient=('Solstice angers', 'Se enfurece el Solsticio'), hurt=('Solstice hurts', 'El Solsticio recibe daño'), death=('Solstice dies', 'Muere el Solsticio'), shoot=('Solstice attacks', 'Ataca el Solsticio'), spawn=('Solstice released', 'Se ha liberado el Solsticio'), break_block=('Solstice attacks', 'Ataca el Solsticio'))
# what only the Solstice does. They announce its blows, so they have to be clear; the twin is the one of the wither's sounds that is as loud
# (the fight plays them at 0.55 to 1.3 of their height, and the game goes no lower than 0.5: so they are not lowered much here)
e('entity.solstice.voice', 'entity.wither.ambient', ('entity.wither.ambient', .84), ('entity.elder_guardian.curse', .84, -1), en='Solstice roars', es='Ruge el Solsticio')
e('entity.solstice.call', 'entity.wither.spawn', ('entity.wither.spawn', .78), ('entity.elder_guardian.curse', .64, 0), en='Solstice released', es='Se ha liberado el Solsticio')
e('entity.solstice.bell', 'block.anvil.land', ('block.anvil.land', .84), ('block.bell.resonate', .84, -3), ('block.bell.use', .84, -6), en='A great bell tolls', es='Dobla una gran campana')
e('entity.solstice.tick', 'block.iron_trapdoor.close', ('block.iron_trapdoor.close', .84), ('block.heavy_core.place', .8, -3), en='A clock strikes', es='Golpea un reloj')
e('entity.solstice.light', 'block.end_portal.spawn', ('block.end_portal.spawn', .76), ('block.respawn_anchor.charge', .7, -4), en='The light gathers', es='Se junta la luz')

e('portal.hum', 'block.portal.ambient', ('block.portal.ambient', .8), ('entity.breeze.idle_ground', .62, -5), en='Portal whooshes', es='Zumba un portal')
e('portal.open', 'block.portal.trigger', ('block.portal.trigger', .72), ('block.respawn_anchor.charge', .66, -5), en='A portal wakes', es='Despierta un portal')
e('portal.cross', 'block.portal.travel', ('block.portal.travel', .8), loud=-12, en='Portal noise fades', es='Se atenúa el ruido de un portal')
e('item.ice_lighter', 'item.flintandsteel.use', ('item.flintandsteel.use', .84), ('block.ice.hit', .9, -5), en='Ice lighter clicks', es='Chasquea un mechero de hielo')
e('block.white_fire', 'block.fire.ambient', ('block.fire.ambient', .76), ('block.powder_snow.step', .7, -6), en='Fire crackles', es='Crepita el fuego')
e('block.liquid_aether', 'block.lava.ambient', ('block.lava.ambient', .74), ('block.ice.hit', .6, -9), en='Liquid Aether pops', es='Burbujea el éter líquido')
e('block.liquid_aether.pop', 'block.lava.pop', ('block.lava.pop', .8), ('block.ice.hit', .8, -5), en='Liquid Aether pops', es='Burbujea el éter líquido')
e('effect.chill', 'entity.generic.burn', ('entity.player.hurt_freeze', .8), ('entity.generic.burn', .62, -5), en='Something freezes', es='Algo se congela')
e('block.daystar', 'block.beacon.ambient', ('block.beacon.ambient', .74), en='Daystar hums', es='Zumba un lucero')
e('block.daystar.activate', 'block.beacon.activate', ('block.beacon.activate', .76), en='Daystar activates', es='Se activa un lucero')
e('block.daystar.deactivate', 'block.beacon.deactivate', ('block.beacon.deactivate', .76), en='Daystar deactivates', es='Se desactiva un lucero')
e('block.daystar.power_select', 'block.beacon.power_select', ('block.beacon.power_select', .76), en='Daystar power selected', es='Poder del lucero seleccionado')
for what, en, es in (('charge', 'Aether anchor is charged', 'Se carga un nexo del éter'), ('deplete', 'Aether anchor depletes', 'Se agota un nexo del éter'), ('set_spawn', 'Aether anchor sets spawn', 'Un nexo del éter fija la reaparición'), ('ambient', 'Aether anchor whooshes', 'Zumba un nexo del éter')): e(f'block.aether_anchor.{what}', f'block.respawn_anchor.{what}', (f'block.respawn_anchor.{what}', .8), en=en, es=es)
e('item.bucket.fill_liquid_aether', 'item.bucket.fill_lava', ('item.bucket.fill_lava', .8), ('item.bucket.fill_powder_snow', .8, -4), en='Bucket fills', es='Se llena un cubo')
e('item.bucket.empty_liquid_aether', 'item.bucket.empty_lava', ('item.bucket.empty_lava', .8), ('item.bucket.empty_powder_snow', .8, -4), en='Bucket empties', es='Se vacía un cubo')
# the iron that hangs from the neck of a cowling; the piglins have none, and it is quieter than a step
e('entity.cowling.bell', 'entity.piglin.step', ('block.chain.step', .62), en=None)

# the five lands: the air of their twins, lower, with a cold wind under it that the Nether does not have
LANDS = {'aether_wastes': 'nether_wastes', 'dawn_forest': 'crimson_forest', 'dusk_forest': 'warped_forest', 'anima_valley': 'soul_sand_valley', 'ice_deltas': 'basalt_deltas'}
for n, o in LANDS.items():
    e(f'ambience.{n}.loop', f'ambient.{o}.loop', (f'ambient.{o}.loop', .78), ('item.elytra.flying', .5, -6), whole=True)
    e(f'ambience.{n}.additions', f'ambient.{o}.additions', (f'ambient.{o}.additions', .78))
    e(f'ambience.{n}.mood', f'ambient.{o}.mood', (f'ambient.{o}.mood', .76))
    if o != 'warped_forest': e(f'music.{n}', f'music.nether.{o}', (f'music.nether.{o}', .84), same=True)
# names that stood in the worlds before: they go on, with the sounds of the wastes
e('ambience.aether', 'ambient.nether_wastes.loop', ('ambient.nether_wastes.loop', .78), ('item.elytra.flying', .5, -6), whole=True); e('ambience.gust', 'ambient.nether_wastes.additions', ('ambient.nether_wastes.additions', .78)); e('ambience.voices', 'ambient.nether_wastes.mood', ('ambient.nether_wastes.mood', .76)); e('music.aether', 'music.nether.nether_wastes', ('music.nether.nether_wastes', .84), same=True)
# the wither has no music; the darkest piece of the Nether stands in for it
SO_BELOW = 'music/game/nether/soulsand_valley/so_below'
e('music.solstice', 'music.nether.soul_sand_valley', ('file:' + SO_BELOW, .8), same=True, stream=True, volume=.5); e('music_disc.aether', 'music_disc.pigstep', ('music_disc.pigstep', .84), same=True)


# ---------------------------------------------------------------------------------------------------- the files of the game, only measured
@functools.cache
def index(): return json.loads(next((GAME / 'indexes').glob('*.json')).read_text())['objects']
def stored(name): h = index()[name]['hash']; return GAME / 'objects' / h[:2] / h
@functools.cache
def listed(): return json.loads(stored('minecraft/sounds.json').read_text())
@functools.cache
def wav(f): return np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', str(stored(f'minecraft/sounds/{f}.ogg')), '-ar', str(R), '-ac', '1', '-f', 'f32le', '-'], capture_output=True).stdout, '<f4').astype(float)
def bare(s): return s.replace('minecraft:', '')
def files(event, v=1., p=1.):
    """every file of an event with its volume, pitch and weight, through events that point to events"""
    if event.startswith('file:'): return [(event[5:], v, p, 1)]
    out = []
    for s in listed()[event]['sounds']:
        s = {'name': s} if isinstance(s, str) else s; a = (bare(s['name']), v * s.get('volume', 1), p * s.get('pitch', 1)); out += files(*a) if s.get('type') == 'event' else [(*a, s.get('weight', 1))]
    return out
@functools.cache
def played(f, p):
    """as the device of sound plays it: faster or slower, and higher or lower with it"""
    x = wav(f); return x if abs(p - 1) < 1e-6 else np.interp(np.arange(0, len(x) - 1, p), np.arange(len(x)), x)
def db(x): return 20 * np.log10(np.maximum(1e-9, x))
def gain(d): return 10 ** (d / 20)
def heard(x):
    n = 1 << int(np.ceil(np.log2(len(x) + 1))); q = np.fft.rfftfreq(n, 1 / R) ** 2; a = 12194 ** 2 * q * q / ((q + 20.6 ** 2) * np.sqrt((q + 107.7 ** 2) * (q + 737.9 ** 2)) * (q + 12194 ** 2)) * 1.2589; return np.fft.irfft(np.fft.rfft(x, n) * a, n)[:len(x)]
def loud(x, whole=False):
    if whole: return db(np.sqrt((heard(x) ** 2).mean()))
    w = np.cumsum(np.r_[0, heard(np.r_[x, np.zeros(R // 10)]) ** 2]); k = R // 10; return db(np.sqrt(max(0, (w[k:] - w[:-k]).max()) / k))
def tone(x):
    p = np.abs(np.fft.rfft(heard(x), 1 << int(np.ceil(np.log2(len(x)))))) ** 2; f = np.linspace(0, R / 2, len(p)); c = np.cumsum(p) / p.sum(); return [float(np.interp(q, c, f)) for q in (.1, .5, .9)]
def seconds(x): n = R // 50; s = np.sqrt(np.add.reduceat(x ** 2, np.arange(0, len(x), n)) / n); on = np.flatnonzero(s > s.max() * .03); return (on[-1] - on[0] + 1) / 50
def draw(event, p=1., v=1.):
    """all that may be heard: (sound, how often)"""
    return [(played(f, round(q * p, 4)) * min(1, a * v), w) for f, a, q, w in files(event)]
@functools.cache
def alone(f, p, whole): return float(loud(played(f, p), whole))
def level_of(event, p=1., whole=False): q = files(event); return mean([alone(f, round(h * p, 4), whole) + db(min(1, a)) for f, a, h, _ in q], [w for *_, w in q], True)
def mean(values, weights, power=False): v, w = np.array(values, float), np.array(weights, float); return float(10 * np.log10((10 ** (v / 10) * w).sum() / w.sum())) if power else float((v * w).sum() / w.sum())
def level(sounds, whole=False): return mean([loud(x, whole) for x, _ in sounds], [w for _, w in sounds], True)
def add(*xs): y = np.zeros(max(map(len, xs))); [y.__iadd__(np.r_[x, np.zeros(len(y) - len(x))]) for x in xs]; return y


def pairs(x, over=1., under=()):
    """what is heard in the game: every first voice, each with one of the second ones"""
    a = [s for ev, p in x['over'] for s in draw(ev, p, over)]; b = [draw(ev, p, g) for (ev, p, _), g in zip(x['under'], under)]
    if x['twin'].endswith('additions'): a = sorted(a, key=lambda q: -q[1])[:8]
    return [(add(s, *(u[(i * 5 + k) % len(u)][0] for k, u in enumerate(b))), w) for i, (s, w) in enumerate(a)]
def weigh(x):
    """how loud each voice has to be so that both together are as loud as the twin"""
    if x.get('same'): return x.get('volume', 1.), []
    whole = x.get('whole', False); want = level_of(x['twin'], 1., whole) + x.get('loud', 0); a = level_of(*x['over'][0], whole); beneath = [a + r - level_of(ev, p, whole) for ev, p, r in x['under']]
    # over 1 a sound is no louder, it is only heard from further away than its twin: nothing goes over it
    most = lambda ev: 1 / max(q[1] for q in files(ev)); top, tops = most(x['over'][0][0]), [most(ev) for ev, _, _ in x['under']]
    if not beneath: return min(top, gain(want - a)), []
    under = [gain(b) for b in beneath]; full = lambda o, u: level(pairs(x, o, u), whole)
    over = gain(want - full(1., under)); got = [min(t, over * u) for t, u in zip(tops, under)]; o = min(over, top)
    if o < over or any(g < over * u for g, u in zip(got, under)):
        # one of them is at its limit: the other one may give a little more, but not so much that it becomes the first voice
        for _ in range(3): miss = want - full(o, got); o = min(top, o * gain(miss)); got = [min(t, g * gain(miss), o * u * 1.5) for t, g, u in zip(tops, got, under)]
    return o, got


# ---------------------------------------------------------------------------------------------------- the list
def one(event, pitch, volume, x):
    file = event.startswith('file:'); return {'name': f'minecraft:{event[5:] if file else event}', **({} if file else {'type': 'event'}), 'pitch': pitch, **({} if abs(volume - 1) < .005 else {'volume': round(volume, 3)}), **({'stream': True} if x.get('stream') else {})}
def write():
    from multiprocessing import Pool
    named(); js = {}
    with Pool(3) as pool: weights = pool.map(weigh, X.values(), 1)
    for (name, x), (over, under) in zip(X.items(), weights):
        js[name] = {**({'subtitle': f'subtitles.{ID}.{name}'} if x['text'] else {}), 'sounds': [one(ev, p, over, x) for ev, p in x['over']]}
        for k, ((ev, p, _), v) in enumerate(zip(x['under'], under)): js[('layer.', 'layer2.')[k] + name] = {'sounds': [one(ev, p, v, x)]}
    (OUT / 'sounds.json').write_text(json.dumps(js, indent=1) + '\n'); return js
def named():
    """every name of the list has to be known to the game"""
    import re; java = ''.join((HERE.parents[2] / f'aether/src/main/java/dragonaether/{f}.java').read_text() for f in ('Content', 'Voices')); lost = [n for n in X if f'"{n}"' not in java]; assert not lost, f'not in Voices.java: {lost}'
def texts(): return {f'subtitles.{ID}.{n}': x['text'] for n, x in X.items() if x['text']}


def beside(name):
    x = X[name]; js = json.loads((OUT / 'sounds.json').read_text()); vol = lambda n: js[n]['sounds'][0].get('volume', 1.); w = x.get('whole', False); a = [(played(f, q) * min(1, v), k) for f, v, q, k in files(x['twin'])]; a = sorted(a, key=lambda q: -q[1])[:8] if x['twin'].endswith('additions') else a; b = pairs(x, vol(name), [vol(('layer.', 'layer2.')[k] + name) for k in range(len(x['under']))]); out = []
    for q in (a, b): k = [j for _, j in q]; out.append((level(q, w), mean([seconds(s) for s, _ in q], k), [float(np.exp(mean([np.log(tone(s)[i]) for s, _ in q], k))) for i in range(3)]))
    return name, out, float(max(np.abs(s).max() for s, _ in b)), x.get('loud', 0)
def check(only=()):
    """as it is written in the list, beside the twin"""
    from multiprocessing import Pool
    names = [n for n, x in X.items() if not x.get('same') and (not only or any(o in n for o in only))]; bad = []; print(f'{"":42}{"dB(A) twin":>11}{"ours":>7}{"":>7}{"seconds twin":>13}{"ours":>6}{"Hz (10, 50, 90 %) twin":>25}{"ours":>21}')
    with Pool(3) as pool:
        for name, ((la, ta, fa), (lb, tb, fb)), top, meant in pool.imap(beside, names, 1):
            off = lb - la - meant; note = ('' if abs(off) < 1.5 else ' <- loudness') + ('' if top < 1.7 else f' <- peak {db(top):+.1f} dB'); bad += [name + note] if note else []; print(f'{name:42}{la:11.1f}{lb:7.1f}{off:+7.1f}{ta:13.1f}{tb:6.1f}{fa[0]:11.0f}{fa[1]:7.0f}{fa[2]:7.0f}{fb[0]:9.0f}{fb[1]:6.0f}{fb[2]:6.0f}{note}', flush=True)
    print('\n'.join(bad) or 'nothing bad')


if __name__ == '__main__':
    if sys.argv[1:2] == ['check']: check(sys.argv[2:])
    else: print(len(write()), 'sounds')
