"""Voices and texts of the creatures (project beasts): python3 lang.py
Every trick has a sound for its warning and one (.act) for the moment it happens, made of sounds of the game at another pitch; and the sounds of every creature get more variety.
Reads the list of sounds of the game itself from the cache of Gradle, and says so when a trick of the code has no sound or a sound does not exist."""
import json, re, sys
from pathlib import Path
R = Path(__file__).resolve().parents[2] / 'beasts/src/main'
A = R / 'resources/assets'
ID = 'dragon_beasts'
CACHE = Path.home() / '.gradle/caches/neoformruntime/assets'
index = json.loads(max((CACHE / 'indexes').glob('*.json'), key=lambda p: p.stat().st_mtime).read_text())['objects']
def asset(name): h = index[name]['hash']; return CACHE / 'objects' / h[:2] / h
GAME = json.loads(asset('minecraft/sounds.json').read_text())

# trick | English | Spanish | warning | act.   A sound: event of the game (entity. may be left out):pitch:volume
TRICKS = '''
zombie.grab | Zombie reaches out | Zombi abre los brazos | zombie.ambient:.7 zombie.ambient:.62 | zombie.attack_wooden_door:.7:.35 player.attack.knockback:.6
zombie.horde | Zombie calls the others | Zombi llama a los suyos | zombie.death:.55 husk.ambient:.6 | zombie.hurt:.6
husk.sand | Husk scoops up sand | Disecado coge arena | husk.ambient:.75 | block.sand.break:.6 block.sand.break:.75
husk.devil | Sand swirls | Se levanta una tolvanera | block.sand.step:.5 husk.ambient:.65 | block.sand.break:.5 breeze.whirl:.6:.6
drowned.wave | Drowned gathers water | Ahogado reúne agua | drowned.ambient_water:.8 drowned.ambient:.75 | generic.splash:.6 player.splash.high_speed:.6:.7
drowned.hook | Drowned throws a rope of water | Ahogado lanza una soga de agua | drowned.ambient:.65 | fishing_bobber.throw:.6 fishing_bobber.splash:.5:.6
zombie_villager.fury | Zombie Villager loses its mind | Aldeano zombi enloquece | zombie_villager.hurt:.7 zombie_villager.ambient:1.2 | player.attack.sweep:.8
zombie_villager.grab | Zombie Villager reaches out | Aldeano zombi abre los brazos | zombie_villager.ambient:.7 | player.attack.knockback:.6
zombified_piglin.spin | Zombified Piglin swings back | Piglin zombificado coge impulso | zombified_piglin.angry:.8 | player.attack.sweep:.6 player.attack.sweep:.7
zombified_piglin.grudge | Zombified Piglin calls for revenge | Piglin zombificado clama venganza | zombified_piglin.angry:.6 | zombified_piglin.hurt:.7
frostbite.breath | Frostbite breathes in | Escarchado toma aire | frostbite.ambient:.75 | block.powder_snow.break:.6 player.hurt_freeze:.7:.6
frostbite.hail | Ice gathers overhead | Se junta hielo en lo alto | frostbite.ambient:.65 | block.glass.break:.6:.7 ice_ball.break:.6
giant.stomp | Giant lifts a foot | Zombi gigante levanta un pie | zombie.ambient:.5 | generic.explode:.6:.7
skeleton.heavy | Skeleton draws hard | Esqueleto tensa el arco al máximo | item.crossbow.loading_middle:.6 item.crossbow.loading_start:.6 | skeleton.shoot:.6
skeleton.away | Skeleton leaps back | Esqueleto salta hacia atrás | skeleton.step:.8 skeleton.ambient:1.2 | skeleton.step:.7
stray.frost | Stray aims at the sky | Errante apunta al cielo | stray.ambient:.75 | block.powder_snow.break:.7 block.glass.break:.8:.5
stray.away | Stray leaps back | Errante salta hacia atrás | stray.step:.8 | stray.step:.7
bogged.spores | Bogged aims at the sky | Ciénago apunta al cielo | bogged.ambient:.75 | block.fungus.break:.6 block.wart_block.break:.7
bogged.away | Bogged leaps back | Ciénago salta hacia atrás | bogged.step:.8 | bogged.step:.7
parched.fan | Parched takes a handful of arrows | Momificado coge un puñado de flechas | parched.ambient:.8 | skeleton.shoot:.75
parched.away | Parched leaps back | Momificado salta hacia atrás | parched.step:.8 | parched.step:.7
wither_skeleton.reap | Wither Skeleton swings back | Esqueleto del Wither echa atrás la hoja | wither_skeleton.ambient:.7 | player.attack.sweep:.55 player.attack.sweep:.65
wither_skeleton.rush | Wither Skeleton lowers its blade | Esqueleto del Wither baja la hoja | wither_skeleton.hurt:.6 | wither_skeleton.step:.7 item.trident.riptide_1:.6:.4
spider.web | Spider spins | Araña teje | spider.ambient:.75 | block.cobweb.place:.7 block.cobweb.break:.7
spider.pounce | Spider crouches | Araña se agazapa | spider.ambient:.62 | spider.hurt:1.2
cave_spider.venom | Cave Spider gathers venom | Araña de cueva prepara veneno | spider.ambient:1.35 | llama.spit:.8
cave_spider.pounce | Cave Spider crouches | Araña de cueva se agazapa | spider.ambient:1.2 | spider.hurt:1.5
silverfish.dig | Silverfish digs in | Lepisma escarba | silverfish.step:.7 silverfish.ambient:.7 | block.gravel.break:.8
endermite.blink | Endermite flickers | Endermite parpadea | endermite.ambient:.7 | enderman.teleport:1.7:.6
creeper.feint | Creeper backs off | Creeper retrocede | creeper.primed:1.5:.5 | cat.hiss:.7:.6
creeper.leap | Creeper gathers itself | Creeper se encoge para saltar | creeper.hurt:.6 | creeper.primed:.7:.7
enderman.swap | Enderman wants your place | Enderman quiere tu sitio | enderman.stare:.8:.6 enderman.scream:.6:.6 | enderman.teleport:.7
enderman.arms | Enderman stretches its arms | Enderman estira los brazos | enderman.scream:.75:.7 | player.attack.sweep:.6
shulker.slam | Shulker tightens its shell | Shulker aprieta el caparazón | shulker.close:.6 | shulker.close:.5 block.anvil.land:.6:.35
shulker.lift | The ground hums | El suelo zumba | shulker.ambient:.6 | shulker_bullet.hit:.6
vindicator.leap | Vindicator raises the axe | Vindicador alza el hacha | vindicator.ambient:.8 | vindicator.hurt:.8
vindicator.charge | Vindicator is going to charge | Vindicador va a cargar | vindicator.celebrate:.8 | vindicator.ambient:1.2
pillager.bolt | Pillager takes aim | Saqueador apunta con calma | item.crossbow.loading_middle:.7 | item.crossbow.shoot:.7
pillager.rocket | Pillager lights a rocket | Saqueador enciende un cohete | item.flintandsteel.use:.8 tnt.primed:1.4:.5 | firework_rocket.blast:.8
evoker.jaws | Evoker calls the jaws | Evocador llama a las fauces | evoker.prepare_attack:.85 | evoker_fangs.attack:.8:.8
evoker.souls | Souls gather around the Evoker | Se juntan almas junto al evocador | evoker.prepare_summon:1.2 | particle.soul_escape:.7 evoker.cast_spell:.7
vex.dive | Vex picks its line | Vex toma impulso | vex.ambient:.7 | vex.charge:.9
ravager.charge | Ravager scrapes the ground | Devastador escarba | ravager.ambient:.75 | ravager.roar:1.1:.8
ravager.stomp | Ravager rears up | Devastador se alza | ravager.attack:.65 | generic.explode:.8:.5
witch.brew | Witch shakes a flask | Bruja agita un frasco | witch.ambient:.8 witch.drink:.7 | block.brewing_stand.brew:.7
witch.hex | Witch mutters a curse | Bruja murmura una maldición | witch.celebrate:.6 witch.ambient:.65 | illusioner.prepare_blindness:.8
illusioner.fan | Illusioner takes a handful of arrows | Ilusionista coge un puñado de flechas | illusioner.prepare_mirror:1.2 | skeleton.shoot:.8
illusioner.away | Illusioner leaps back | Ilusionista salta hacia atrás | illusioner.mirror_move:1.2 | illusioner.mirror_move:.9
blaze.breath | Blaze breathes in | Blaze aspira | blaze.ambient:.7 | blaze.shoot:.7
blaze.pillar | The ground burns | Arde el suelo | blaze.burn:.6 | blaze.shoot:.5 item.firecharge.use:.6
ghast.tears | Ghast weeps fire | Ghast llora fuego | ghast.warn:.7:.7 | ghast.shoot:.7:.7
ghast.wail | Ghast draws breath to scream | Ghast toma aire para chillar | ghast.ambient:.6 | ghast.scream:.7
slime.press | Slime flattens | Slime se aplasta | slime.squish:.6 | slime.jump:.7
slime.glue | Slime swells | Slime se hincha | slime.squish:1.3 | slime.attack:.8
magma_cube.splash | Magma Cube flattens | Cubo de magma se aplasta | magma_cube.squish:.6 | magma_cube.jump:.7
sulfur_cube.cloud | Sulfur Cube swells | Cubo de azufre se hincha | sulfur_cube.squish:.6 | puffer_fish.blow_out:.6
piglin.dust | Piglin grabs gold dust | Piglin coge polvo de oro | piglin.admiring_item:.8 | block.sand.break:.9 block.amethyst_block.chime:1.2:.6
piglin.combo | Piglin gets carried away | Piglin se envalentona | piglin.angry:1.1 | player.attack.sweep:.9
piglin.bolt | Piglin takes aim | Piglin apunta con calma | item.crossbow.loading_middle:.7 | item.crossbow.shoot:.7
piglin_brute.crush | Piglin Brute raises the axe | Piglin bruto alza el hacha | piglin_brute.angry:.8 | player.attack.crit:.6 item.mace.smash_ground:.8:.7
piglin_brute.charge | Piglin Brute is going to charge | Piglin bruto va a cargar | piglin_brute.angry:.65 | piglin_brute.ambient:.8
hoglin.gore | Hoglin scrapes the ground | Hoglin escarba | hoglin.angry:.8 | hoglin.attack:.8
hoglin.stomp | Hoglin rears up | Hoglin se alza | hoglin.angry:.65 | item.mace.smash_ground:.7:.8
zoglin.rampage | Zoglin goes wild | Zoglin se desboca | zoglin.angry:.75 | zoglin.attack:.8
zoglin.stomp | Zoglin rears up | Zoglin se alza | zoglin.angry:.62 | item.mace.smash_ground:.7:.8
guardian.spikes | Guardian swells | Guardián se hincha | guardian.ambient:.7 | puffer_fish.blow_up:.7
guardian.jet | Guardian takes in water | Guardián toma agua | guardian.ambient:1.3 | dolphin.splash:.7
elder_guardian.vortex | The water turns | El agua gira | elder_guardian.ambient:.7 block.bubble_column.whirlpool_ambient:.8 | elder_guardian.hurt:.6
elder_guardian.spikes | Elder Guardian swells | Guardián anciano se hincha | elder_guardian.ambient:.6 | puffer_fish.blow_up:.5
zombie_nautilus.spiral | Zombie Nautilus turns | Nautilo zombi se enrosca | zombie_nautilus.dash_ready:.8 | zombie_nautilus.dash:.8
nautilus.spiral | Nautilus turns | Nautilo se enrosca | nautilus.dash_ready:.9 | nautilus.dash:.9
dolphin.tail | Dolphin turns | Delfín se revuelve | dolphin.attack:.8 | dolphin.splash:.8
axolotl.whirl | Axolotl turns | Ajolote se revuelve | axolotl.attack:.9 | axolotl.splash:1
pufferfish.burst | Pufferfish swells | Pez globo se hincha | puffer_fish.blow_up:.8 | puffer_fish.sting:.8
wolf.ankle | Wolf crouches | Lobo se agazapa | wolf.growl:.8 | wolf.growl:1.3:.8
wolf.pack | Wolf howls | Lobo aúlla | wolf.whine:.55 | wolf_angry.growl:.9
fox.pounce | Fox crouches | Zorro se agazapa | fox.aggro:.9 | fox.bite:.9
ocelot.pounce | Ocelot crouches | Ocelote se agazapa | cat.hiss:.8:.8 | cat.hiss:1.2:.7
cat.pounce | Cat crouches | Gato se agazapa | cat.hiss:1:.6 | cat.hiss:1.3:.5
rabbit.throat | Rabbit looks at your throat | Conejo te mira el cuello | rabbit.attack:.6 | rabbit.attack:.9
polar_bear.maul | Polar Bear stands up | Oso polar se levanta | polar_bear.warning:.85 | player.attack.sweep:.6
polar_bear.roar | Polar Bear roars | Oso polar ruge | polar_bear.warning:.65 | polar_bear.warning:.55
panda.roll | Panda curls up | Panda se hace un ovillo | panda.aggressive_ambient:.85 | panda.step:.6 panda.aggressive_ambient:1.1
llama.eyes | Llama gathers spit | Llama prepara un escupitajo | llama.angry:.8 | llama.spit:.8
trader_llama.eyes | Llama gathers spit | Llama prepara un escupitajo | llama.angry:.8 | llama.spit:.8
goat.butt | Goat lowers its head | Cabra baja la cabeza | goat.prepare_ram:.8 | goat.step:.8 goat.long_jump:.8
bee.dive | Bee picks its line | Abeja toma impulso | bee.loop_aggressive:1.3:.6 | bee.sting:1:.5
iron_golem.quake | Iron Golem raises its arms | Gólem de hierro alza los brazos | iron_golem.repair:.5:.8 | item.mace.smash_ground_heavy:.7:.8
iron_golem.swat | Iron Golem swings back | Gólem de hierro coge impulso | iron_golem.step:.6 iron_golem.repair:.6:.7 | iron_golem.attack:.7
snow_golem.ball | Snow Golem rolls a big one | Gólem de nieve hace una bola enorme | block.snow.step:.6 snow_golem.ambient:.7 | block.snow.break:.6
creaking.roots | Something moves under the ground | Algo se mueve bajo tierra | creaking.twitch:.7 block.roots.step:.5 | block.mangrove_roots.break:.6 block.roots.break:.6
creaking.swipe | Creaking leans back | Crepitante se echa atrás | creaking.sway:.8 | creaking.attack:.8
camel_husk.trample | Camel Husk is going to charge | Camello disecado va a cargar | camel_husk.dash_ready:.8 | camel_husk.dash:.8
zombie_horse.trample | Zombie Horse is going to charge | Caballo zombi va a cargar | zombie_horse.angry:.7 | zombie_horse.hurt:.8
phantom.dive | Phantom folds its wings | Fantasma pliega las alas | phantom.ambient:.7 | phantom.swoop:.8
phantom.gust | Phantom spreads its wings | Fantasma abre las alas | phantom.flap:.6 | phantom.flap:.5 item.elytra.flying:1.4:.3
breeze.twister | Breeze spins | Breeze gira | breeze.whirl:.8 | breeze.wind_burst:.8
breeze.gale | Breeze breathes in | Breeze aspira | breeze.inhale:.8 | breeze.shoot:.7
'''
BROKEN = ('A move is broken', 'Un ataque se interrumpe', 'item.shield.block:1.3:.6 player.attack.crit:.8')

def layer(word):
    name, *more = word.split(':')
    pitch, volume = (list(map(float, more)) + [1, 1][len(more):])[:2]
    full = name if name in GAME else 'entity.' + name
    if full not in GAME: sys.exit('the game has no sound ' + name)
    return {'name': 'minecraft:' + full, 'type': 'event', 'pitch': pitch, 'volume': volume}

sounds, en, es = {}, {}, {}
def sound(name, layers, a=None, b=None):
    sounds[name] = {'sounds': [layer(w) for w in layers.split()]}
    if a:
        key = f'subtitles.{ID}.{name}'
        sounds[name]['subtitle'] = key
        en[key], es[key] = a, b

for line in TRICKS.strip().split('\n'):
    name, a, b, tell, act = (x.strip() for x in line.split('|'))
    sound(name, tell, a, b)
    sound(name + '.act', act)
sound('broken', BROKEN[2], *BROKEN[:2])

# the code and this table know the same tricks
code = set()
for f in (R / 'java/dragonbeasts').glob('*.java'): code |= set(re.findall(r'"([a-z_]+\.[a-z_]+)"', f.read_text()))
code = {c for c in code if not c.startswith('dragon_')}
mine = {n for n in sounds if not n.endswith('.act') and n != 'broken'}
if code != mine: sys.exit(f'without sound: {sorted(code - mine)}; without trick: {sorted(mine - code)}')

# ---- more variety for what every creature already says. Each file of the game once more, a little deeper or higher than it was;
# the game itself adds a fifth up or down to every voice, so this stays small
NOT = {'ender_dragon', 'dragon_fireball', 'wither', 'wither_skull', 'warden', 'player', 'villager', 'wandering_trader', 'armor_stand', 'arrow', 'boat', 'cushion', 'egg', 'ender_eye', 'ender_pearl', 'experience_bottle', 'experience_orb', 'firework_rocket', 'fishing_bobber',
       'generic', 'glow_item_frame', 'item_frame', 'ice_ball', 'item', 'lightning_bolt', 'lingering_potion', 'splash_potion', 'minecart', 'painting', 'snowball', 'tnt', 'wind_charge', 'hostile', 'shulker_bullet', 'evoker_fangs', 'parrot', 'copper_golem_become_statue'}
KINDS = ('ambient', 'hurt', 'death', 'step', 'angry', 'growl', 'idle', 'idle_air', 'idle_ground', 'idle_water', 'ambient_water', 'ambient_land', 'hurt_land', 'hurt_water', 'death_water', 'death_land', 'attack', 'whine', 'pant', 'breathe', 'purr', 'eat', 'squish', 'jump', 'aggressive_ambient', 'worried_ambient', 'flap', 'loop')
# somebody else who sounds like a relative of it: event, whose, pitch, volume
KIN = [('zombie.ambient', 'husk.ambient', .82, .8), ('husk.ambient', 'zombie.ambient', .72, .8), ('drowned.ambient', 'zombie.ambient', .68, .6), ('skeleton.ambient', 'stray.ambient', 1.15, .7), ('stray.ambient', 'skeleton.ambient', .82, .8), ('bogged.ambient', 'skeleton.ambient', .75, .7),
       ('wither_skeleton.ambient', 'skeleton.ambient', .6, .7), ('spider.ambient', 'silverfish.ambient', .5, .5), ('enderman.ambient', 'enderman.stare', .55, .25), ('cow.ambient', 'cow_moody.ambient', .9, .9), ('cow_moody.ambient', 'cow.ambient', .85, .9), ('pig.ambient', 'pig_mini.ambient', .8, .8),
       ('horse.ambient', 'horse.breathe', .9, .8), ('donkey.ambient', 'horse.breathe', .8, .8), ('mule.ambient', 'horse.breathe', .85, .8), ('hoglin.ambient', 'pig_big.ambient', .6, .7), ('zoglin.ambient', 'hoglin.ambient', .75, .8), ('ravager.ambient', 'polar_bear.ambient', .55, .8), ('ghast.ambient', 'ghastling.ambient', .5, .6),
       ('blaze.ambient', 'blaze.burn', .7, .6), ('witch.ambient', 'witch.celebrate', .85, .7), ('wolf.ambient', 'wolf.pant', .9, .7), ('fox.ambient', 'fox.sniff', .9, .8), ('goat.ambient', 'goat.eat', .9, .6), ('camel.ambient', 'camel.eat', .85, .6), ('polar_bear.ambient', 'panda.worried_ambient', .6, .5)]
more, n = {}, 0
for event, what in GAME.items():
    p = event.split('.')
    if p[0] != 'entity' or p[1] in NOT or p[-1] not in KINDS: continue
    out = []
    for i, s in enumerate(what['sounds']):
        s = dict(s) if isinstance(s, dict) else {'name': s}
        if s.get('type') == 'event': continue
        s['pitch'] = round(s.get('pitch', 1) * (.89 if i % 2 == 0 or s.get('pitch', 1) > 1.6 else 1.09), 3)
        if p[-1] == 'step': s['volume'] = round(s.get('volume', 1) * .9, 3)
        out.append(s)
    if out: more[event] = {'replace': False, 'sounds': out}
for event, whose, pitch, volume in KIN:
    event, whose = 'entity.' + event, 'entity.' + whose
    assert event in GAME and whose in GAME, (event, whose)
    for s in GAME[whose]['sounds'][:2]:
        s = dict(s) if isinstance(s, dict) else {'name': s}
        s |= {'pitch': round(s.get('pitch', 1) * pitch, 3), 'volume': round(s.get('volume', 1) * volume, 3)}
        more.setdefault(event, {'replace': False, 'sounds': []})['sounds'].append(s)
for what in more.values():
    for s in what['sounds']:
        assert 'minecraft/sounds/' + s['name'].removeprefix('minecraft:') + '.ogg' in index, s
        assert .3 <= s['pitch'] <= 2 and s.get('volume', 1) <= 1.5, s
        n += 1

NAME = {f'{ID}.configuration.title': ('Tricks of creatures', 'Mañas de las criaturas'), f'{ID}.configuration.tricks': ('Tricks', 'Mañas'), f'{ID}.configuration.trickStrength': ('How hard they strike', 'Fuerza de las mañas'), f'{ID}.configuration.trickFrequency': ('How often they come', 'Frecuencia de las mañas'),
        f'{ID}.configuration.tricksFromLevel': ('From this level of monster on', 'Desde qué nivel de monstruo'), f'{ID}.configuration.livelyVoices': ('Livelier voices', 'Voces con más vida')}
for k, (a, b) in NAME.items(): en[k], es[k] = a, b

def write(path, what):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(what, ensure_ascii=False, indent=1) + '\n')
write(A / ID / 'sounds.json', sounds)
write(A / 'minecraft/sounds.json', more)
for lang, texts in (('en_us', en), ('es_es', es), ('es_mx', es)): write(A / ID / f'lang/{lang}.json', dict(sorted(texts.items())))
print(len(mine), 'tricks,', len(sounds), 'sounds,', len(more), 'events of the game with', n, 'more variations,', len(en), 'texts')
