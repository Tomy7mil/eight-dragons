"""Data and texts: python3 build.py"""
import json, sys
from pathlib import Path
sys.path[:0] = [str(Path(__file__).parent), str(Path(__file__).resolve().parents[1])]
import recipe_book
R = Path(__file__).resolve().parents[2] / 'heroes/src/main/resources'
ID = 'dragon_heroes'
EN, ES = {}, {}


def t(k, en, es): EN[k], ES[k] = en, es


t('hearts.dragon_heroes.level', 'Lv %s', 'Nv %s')


def js(p, o):
    p = R / p; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(o, ensure_ascii=False, indent=2) + '\n')


# name, story, good, bad, gift name, gift
RACES = {
    'human': (('Human', 'Short lives, long ambitions. They learn everything a little faster than those who have centuries.', ['+15 % experience on the Path', '+10 % runes'], ['No other natural gift'], 'Determination', 'Recovers 35 % of your health, wipes away harmful effects and gives Resistance and Strength.'),
              ('Humano', 'Vida corta, ambición larga. Aprenden todo un poco antes que quienes tienen siglos por delante.', ['+15 % de experiencia en la Senda', '+10 % de runas'], ['Ningún otro don natural'], 'Determinación', 'Recupera el 35 % de tu vida, borra los efectos dañinos y da Resistencia y Fuerza.')),
    'elf': (('Elf', 'Born among old trees. Light feet, long arms and an eye that does not miss.', ['+12 % damage with arrows', '+5 % speed', 'Reaches a little further when fighting'], ['−2 hearts'], 'Forest Step', 'You vanish for 6 seconds: invisible, faster, and your enemies lose you.'),
            ('Elfo', 'Nacidos entre árboles viejos. Pies ligeros, brazos largos y un ojo que no falla.', ['+12 % de daño con flechas', '+5 % de velocidad', 'Algo más de alcance al pelear'], ['−2 corazones'], 'Paso del Bosque', 'Desapareces 6 segundos: invisible, más rápido y tus enemigos te pierden.')),
    'dwarf': (('Dwarf', 'Rock, beer and beard. The mountain opens for them.', ['+20 % mining speed', '+2 armour', 'Fire goes out sooner', 'Fits through low tunnels'], ['−6 % speed', 'Shorter arms'], 'Anvil Skin', 'Resistance II for 10 seconds and extra hearts.'),
              ('Enano', 'Roca, cerveza y barba. La montaña se abre a su paso.', ['+20 % de velocidad al picar', '+2 de armadura', 'El fuego se apaga antes', 'Cabe por túneles bajos'], ['−6 % de velocidad', 'Brazos más cortos'], 'Piel de Yunque', 'Resistencia II durante 10 segundos y corazones extra.')),
    'orc': (('Orc', 'They settle arguments quickly.', ['+12 % melee damage', '+2 hearts', 'Hard to push'], ['−20 % spell power', 'Hungry sooner'], 'War Cry', 'Strength II for you, Strength for your companions; enemies nearby get weak and slow.'),
            ('Orco', 'Resuelven las discusiones deprisa.', ['+12 % de daño cuerpo a cuerpo', '+2 corazones', 'Cuesta empujarlos'], ['−20 % de poder de hechizos', 'Más hambre'], 'Grito de Guerra', 'Fuerza II para ti y Fuerza para tus compañeros; los enemigos cercanos quedan débiles y lentos.')),
    'dragonborn': (('Dragonborn', 'Some egg, some oath, some old love. There is dragon in their blood.', ['−40 % damage from fire and dragon breath', '+2 armour', '+5 % melee damage'], ['+20 % damage from ice', 'Hungry sooner'], 'Breath', 'You breathe the element of your scales: fire, ice, lightning, water, venom, earth, wind or souls.'),
                   ('Dracónido', 'Un huevo, un juramento o un viejo amor: llevan dragón en la sangre.', ['−40 % de daño de fuego y aliento de dragón', '+2 de armadura', '+5 % de daño cuerpo a cuerpo'], ['+20 % de daño de hielo', 'Más hambre'], 'Aliento', 'Echas el aliento del elemento de tus escamas: fuego, hielo, rayo, agua, veneno, tierra, viento o almas.')),
    'feline': (('Feline', 'Always land on their feet, never come when called.', ['Jumps higher', '−60 % fall damage', '+4 % speed, and sneaks much faster', 'Creepers run away'], ['−1 heart', 'Swims badly'], 'Pounce', 'You leap where you look and claw everything on the way.'),
               ('Felino', 'Siempre caen de pie y nunca vienen cuando los llamas.', ['Salta más alto', '−60 % de daño por caída', '+4 % de velocidad, y agachado mucho más', 'Los creepers huyen'], ['−1 corazón', 'Mal nadador'], 'Zarpazo', 'Saltas hacia donde miras y arañas todo lo que pillas por el camino.')),
    'lycan': (('Lycan', 'By day, somebody. By night, somebody else.', ['At night: +20 % damage, +10 % speed and higher jumps', '+1 heart', 'Meat heals'], ['By day: −5 % damage', '+35 % damage from silver'], 'Howl', 'For 12 seconds you strike and run faster and heal; you see in the dark and your prey glows.'),
              ('Licántropo', 'De día es alguien. De noche, otro.', ['De noche: +20 % de daño, +10 % de velocidad y saltos más altos', '+1 corazón', 'La carne cura'], ['De día: −5 % de daño', '+35 % de daño de la plata'], 'Aullido', 'Durante 12 segundos golpeas y corres más rápido y te curas; ves en la oscuridad y tus presas brillan.')),
    'tiefling': (('Tiefling', 'An ancestor signed something without reading it.', ['−70 % fire damage', '+10 % spell power', '+20 mana'], ['−15 % healing', '+25 % damage from water'], 'Blood Pact', 'Pays 2 hearts: full mana, Strength and a burst of fire around you.'),
                 ('Tiflin', 'Un antepasado firmó algo sin leerlo.', ['−70 % de daño de fuego', '+10 % de poder de hechizos', '+20 de maná'], ['−15 % de curación', '+25 % de daño de agua'], 'Pacto de Sangre', 'Pagas 2 corazones: maná lleno, Fuerza y un estallido de fuego a tu alrededor.')),
    'triton': (('Triton', 'The sea lent them to the land, and wants them back.', ['Breathes under water', '+70 % swimming speed, and mines there as if on land', 'Heals more in water, −50 % water damage'], ['+25 % fire damage', 'Slower in deserts and the Nether'], 'Tide', 'A wave pushes your enemies away and heals your companions. Stronger in water.'),
               ('Tritón', 'El mar se los prestó a la tierra, y los quiere de vuelta.', ['Respira bajo el agua', '+70 % al nadar, y allí pica como en tierra', 'Se cura más en el agua, −50 % de daño de agua'], ['+25 % de daño de fuego', 'Más lento en desiertos y en el Nether'], 'Marea', 'Una ola empuja a tus enemigos y cura a tus compañeros. En el agua es más fuerte.')),
    'fae': (('Fae', 'Small, bright and offended by iron.', ['+40 mana and it comes back faster', 'Glides: hold jump while falling', 'Tiny: hard to hit'], ['−3 hearts', '−10 % melee damage', '+20 % damage from iron weapons'], 'Fairy Dust', 'You shoot up into the air and float down while you heal.'),
            ('Feérico', 'Pequeños, brillantes y ofendidos por el hierro.', ['+40 de maná y se recupera antes', 'Planea: mantén saltar al caer', 'Diminuto: cuesta darle'], ['−3 corazones', '−10 % de daño cuerpo a cuerpo', '+20 % de daño de armas de hierro'], 'Polvo de Hada', 'Sales disparado hacia arriba y bajas flotando mientras te curas.')),
    'revenant': (('Revenant', 'Died once. Did not like it.', ['The undead leave you alone until you hit them', 'Immune to poison', 'Hungry half as often', 'Long breath, +1 armour'], ['−20 % healing', '+20 % fire damage'], 'Harvest', 'Tears life out of up to 8 enemies around you and gives it to you.'),
                 ('Renacido', 'Murió una vez. No le gustó.', ['Los no muertos te dejan en paz hasta que les pegas', 'Inmune al veneno', 'La mitad de hambre', 'Mucho aire, +1 de armadura'], ['−20 % de curación', '+20 % de daño de fuego'], 'Cosecha', 'Arranca vida a hasta 8 enemigos cercanos y te la da.')),
    'stonekin': (('Stonekin', 'The mountain wanted to know what walking was like.', ['+5 armour', '+2 hearts', 'Almost nothing pushes them'], ['−10 % speed', '−8 % attack speed', 'Sinks like what it is'], 'Tremor', 'You strike the ground: enemies nearby fly up, get hurt and slow down.'),
                 ('Pétreo', 'La montaña quiso saber qué era caminar.', ['+5 de armadura', '+2 corazones', 'Casi nada los empuja'], ['−10 % de velocidad', '−8 % de velocidad de ataque', 'Se hunde como lo que es'], 'Temblor', 'Golpeas el suelo: los enemigos cercanos saltan, reciben daño y quedan lentos.')),
}
VOCATIONS = {
    'warrior': (('Warrior', 'Somebody has to stand in front.', '+5 % melee damage.'), ('Guerrero', 'Alguien tiene que ponerse delante.', '+5 % de daño cuerpo a cuerpo.')),
    'rogue': (('Rogue', 'Nobody saw them come in. Nor go out.', '+8 % speed. Crouching, nobody sees you.'), ('Ladrón', 'Nadie lo vio entrar. Ni salir.', '+8 % de velocidad. Agachado, nadie te ve.')),
    'mage': (('Mage', 'Read the small print of the universe.', 'Mana comes back faster.'), ('Mago', 'Se ha leído la letra pequeña del universo.', 'El maná se recupera antes.')),
    'archer': (('Archer', 'Prefers to argue from afar.', '+8 % damage with arrows.'), ('Arquero', 'Prefiere discutir desde lejos.', '+8 % de daño con flechas.')),
    'smith': (('Smith', 'Talks to metal, and metal answers.', '+1.5 armour and −20 % fire damage.'), ('Herrero', 'Habla con el metal, y el metal contesta.', '+1,5 de armadura y −20 % de daño de fuego.')),
    'miner': (('Miner', 'Knows the world from below.', '+12 % mining speed.'), ('Minero', 'Conoce el mundo por debajo.', '+12 % de velocidad al picar.')),
    'cook': (('Cook', 'An army marches on its stomach.', 'Everything you eat also heals 1 heart.'), ('Cocinero', 'Un ejército marcha con el estómago lleno.', 'Todo lo que comes cura además 1 corazón.')),
    'tamer': (('Tamer', 'Understands beasts better than people.', 'Your beasts and dragons do 10 % more damage and take 10 % less.'), ('Domador', 'Entiende mejor a las bestias que a la gente.', 'Tus bestias y dragones hacen un 10 % más de daño y reciben un 10 % menos.')),
    'wanderer': (('Wanderer', 'Owns nothing, owes nothing.', '+20 % runes, and walks up blocks without jumping. No skill to begin with, and hardly any luggage.'), ('Vagabundo', 'No tiene nada y no debe nada.', '+20 % de runas, y sube bloques sin saltar. Empieza sin habilidad y casi sin equipaje.')),
}
STATS = {
    'vigor': (('Vigor', 'More health.'), ('Vigor', 'Más vida.')),
    'mind': (('Mind', 'More mana, and it comes back faster.'), ('Mente', 'Más maná, y se recupera antes.')),
    'endurance': (('Endurance', 'Armour, firmness and less hunger.'), ('Aguante', 'Armadura, firmeza y menos hambre.')),
    'strength': (('Strength', 'Melee damage and mining.'), ('Fuerza', 'Daño cuerpo a cuerpo y picar.')),
    'dexterity': (('Dexterity', 'You run and strike faster, and your arrows hurt more.'), ('Destreza', 'Corres y golpeas más rápido, y tus flechas hacen más daño.')),
    'intelligence': (('Intelligence', 'Power of all spells.'), ('Inteligencia', 'Poder de todos los hechizos.')),
    'faith': (('Faith', 'Heals you more, magic and breath hurt less, and the undead fear you.'), ('Fe', 'Te curas más, la magia y los alientos duelen menos y los no muertos te temen.')),
    'arcane': (('Arcane', 'Critical hits, luck and more runes.'), ('Arcano', 'Golpes críticos, suerte y más runas.')),
}
TITLES = {
    'newcomer': (('Newcomer', 'Everybody begins somewhere'), ('Recién Llegado', 'Por algo se empieza')),
    'veteran': (('Veteran', 'Reach level 20'), ('Veterano', 'Llega al nivel 20')),
    'rune_lord': (('Lord of Runes', 'Reach level 50'), ('Señor de las Runas', 'Llega al nivel 50')),
    'rune_chosen': (('Chosen of the Runes', 'Reach level 100'), ('Elegido de las Runas', 'Llega al nivel 100')),
    'village_hero': (('Hero of the Village', 'Defend a village from a raid'), ('Héroe de la Aldea', 'Defiende una aldea de una invasión')),
    'end_liberator': (('Liberator of the End', 'Defeat the ender dragon'), ('Libertador del End', 'Derrota al dragón del End')),
    'dragon_slayer': (('Dragon Slayer', 'Kill a dragon'), ('Matadragones', 'Mata un dragón')),
    'egg_keeper': (('Keeper of the Egg', 'Get a dragon egg'), ('Guardián del Huevo', 'Consigue un huevo de dragón')),
    'stone_eyes': (('Eyes of Stone', 'Cut off the head of a gorgon'), ('Ojos de Piedra', 'Corta la cabeza de una gorgona')),
    'sea_terror': (('Terror of the Seas', 'Kill a sea serpent'), ('Terror de los Mares', 'Mata una serpiente marina')),
    'hydra_bane': (('Bane of the Hydra', 'Kill a hydra'), ('Azote de la Hidra', 'Mata una hidra')),
    'climber': (('Climber', 'Win the tenth floor of a dungeon'), ('Escalador', 'Supera el décimo piso de una mazmorra')),
    'tower_lord': (('Lord of the Tower', 'Conquer the Tower of the Colossus'), ('Señor de la Torre', 'Conquista la Torre del Coloso')),
    'grave_walker': (('Walker of Graves', 'Conquer the Forgotten Catacombs'), ('Caminante de Tumbas', 'Conquista las Catacumbas Olvidadas')),
    'void_voice': (('Voice of the Void', 'Conquer the Void Spire'), ('Voz del Vacío', 'Conquista la Aguja del Vacío')),
    'fearless': (('Fearless', 'Take a dungeon to rank three'), ('Sin Miedo', 'Lleva una mazmorra al rango tres')),
    'challenger': (('Challenger of Olympus', 'Defeat a boss of Greek myth'), ('Desafiante del Olimpo', 'Derrota a un jefe de la mitología griega')),
    'labyrinth_child': (('Child of the Labyrinth', 'Defeat the minotaur'), ('Hijo del Laberinto', 'Derrota al minotauro')),
    'god_slayer': (('God Slayer', 'Defeat Zeus'), ('Matadioses', 'Derrota a Zeus')),
    'time_breaker': (('Breaker of Time', 'Defeat Kronos'), ('Rompetiempos', 'Derrota a Cronos')),
    'olympus_legend': (('Legend of Olympus', 'Defeat all of them'), ('Leyenda del Olimpo', 'Derrótalos a todos')),
    'legend_bearer': (('Bearer of Legends', 'Get a legendary relic'), ('Portador de Leyendas', 'Consigue una reliquia legendaria')),
    'collector': (('Collector', 'Wear the full set of an element'), ('Coleccionista', 'Lleva el conjunto completo de un elemento')),
}
import texts_more, texts_brief
TITLES |= texts_more.TITLES
for r, langs in RACES.items():
    for T, (name, story, good, bad, gift, what) in zip((EN, ES), langs):
        k = f'race.{ID}.{r}'
        T[k], T[k + '.desc'], T[k + '.gift'], T[k + '.gift.desc'] = name, story, gift, what
        for i, g in enumerate(good): T[f'{k}.good.{i}'] = g
        for i, g in enumerate(bad): T[f'{k}.bad.{i}'] = g
for v, langs in VOCATIONS.items():
    for T, (name, story, trait) in zip((EN, ES), langs):
        k = f'vocation.{ID}.{v}'
        T[k], T[k + '.desc'], T[k + '.trait'] = name, story, trait
t(f'vocation.{ID}.none', 'none', 'ninguna')
import lang_body
for k, langs in lang_body.TEXTS.items(): t(k, *langs)
for s, langs in STATS.items():
    for T, (name, what) in zip((EN, ES), langs): T[f'stat.{ID}.{s}'], T[f'stat.{ID}.{s}.desc'] = name, what
for s, langs in TITLES.items():
    for T, (name, how) in zip((EN, ES), langs): T[f'title.{ID}.{s}'], T[f'title.{ID}.{s}.hint'] = name, how
SHAPES = Path(__file__).parent / 'shapes.json'   # names of the three shapes of every lineage, {race: [[en, es], ...]}
if SHAPES.exists():
    for r, names in json.loads(SHAPES.read_text()).items():
        for i, (en, es) in enumerate(names): t(f'race.{ID}.{r}.shape.{i}', en, es)

for k, en, es in (
    ('title', 'Who are you?', '¿Quién eres?'), ('title.again', 'Who will you be now?', '¿Quién serás ahora?'), ('step.0', 'Lineage', 'Linaje'), ('step.1', 'Appearance', 'Aspecto'), ('step.2', 'Vocation', 'Vocación'),
    ('next', 'Next', 'Siguiente'), ('back', 'Back', 'Atrás'), ('begin', 'Begin', 'Comenzar'), ('random', 'At random', 'Al azar'), ('gift', 'Gift: %s', 'Don: %s'), ('gift.wait', '%s s', '%s s'),
    ('shape', 'Shape', 'Forma'), ('main', 'Colour', 'Color'), ('accent', 'Detail', 'Detalle'), ('turn', 'Drag to turn', 'Arrastra para girar'), ('skill', 'You already know: %s', 'Ya sabes: %s'), ('trait', 'Trade', 'Oficio'), ('kit', 'You carry', 'Llevas'),
    ('kit.once', 'The luggage is given only once', 'El equipaje solo se da una vez'), ('trade', '+25 % experience in your trade', '+25 % de experiencia en tu oficio'),
    ('sheet', 'Character', 'Personaje'), ('level', 'Level', 'Nivel'), ('runes', 'Runes', 'Runas'), ('needed', 'Needed', 'Necesarias'), ('attributes', 'Attributes', 'Atributos'), ('confirm', 'Level up', 'Subir de nivel'), ('clear', 'Undo', 'Deshacer'),
    ('tab.stats', 'Status', 'Estado'), ('tab.blood', 'Lineage', 'Linaje'), ('tab.titles', 'Titles', 'Títulos'), ('tab.look', 'Appearance', 'Aspecto'), ('save', 'Keep', 'Guardar'),
    ('body', 'Body', 'Cuerpo'), ('attack', 'Attack', 'Ataque'), ('defence', 'Defence', 'Defensa'), ('magic', 'Magic', 'Magia'),
    ('health', 'Health', 'Vida'), ('mana', 'Mana', 'Maná'), ('mana_regen', 'Mana per second', 'Maná por segundo'), ('speed', 'Speed', 'Velocidad'), ('damage', 'Damage', 'Daño'), ('attack_speed', 'Attacks per second', 'Golpes por segundo'), ('arrows', 'Arrows', 'Flechas'),
    ('critical', 'Critical chance', 'Prob. de crítico'), ('armor', 'Armour', 'Armadura'), ('toughness', 'Toughness', 'Dureza'), ('ward', 'Against magic', 'Contra la magia'), ('knockback', 'Firmness', 'Firmeza'), ('healing', 'Healing', 'Curación'), ('spells', 'Spell power', 'Poder de hechizos'), ('luck', 'Luck', 'Suerte'),
    ('mining', 'Mining', 'Al picar'), ('hunger', 'Hunger', 'Hambre'), ('no_title', 'No title', 'Sin título'), ('path', 'Path', 'Senda'), ('pack', 'Backpack', 'Mochila'), ('path.point', 'Path: 1 point to spend', 'Senda: 1 punto por gastar'), ('path.points', 'Path: %s points to spend', 'Senda: %s puntos por gastar'), ('unborn', 'You have not chosen who you are', 'Aún no has elegido quién eres'),
    ('choose', 'Choose', 'Elegir'), ('good', 'Advantages', 'Ventajas'), ('bad', 'Disadvantages', 'Desventajas'), ('max', 'Max.', 'Máx.'), ('per_point', '%s: every point counts, half after 40', '%s: cada punto cuenta, la mitad a partir de 40'), ('mark', '%s m', '%s m'), ('distance', '%s m', '%s m'), ('lv', 'Lv. %s', 'Nv. %s'),
    ('short', 'Sheet', 'Ficha'), ('tidy', 'Tidy', 'Ordenar'), ('hidden', 'Hidden', 'Oculto'), ('no_pack', 'You have no backpack on', 'No llevas ninguna mochila puesta'), ('elsewhere', 'in another world', 'en otro mundo'),
    ('voice.dragon_heroes', 'News', 'Noticias'), ('voice.dragon_skills', 'The Path', 'La Senda'), ('voice.dragon_realms', 'From the realms', 'De los reinos'), ('voice.dragon_deep', 'The Echo', 'El Eco'), ('voice.dragon_aether', 'The Aether', 'El Éter'),
    ('voice.dragon_dungeons', 'Dungeons', 'Mazmorras'), ('voice.dragon_elements', 'Dragons', 'Dragones'), ('voice.dragon_relics', 'Relics', 'Reliquias'), ('voice.deed', 'Progress', 'Progreso'), ('voice.more', '%s and %s more', '%s y %s más'),
    ('hub', 'Pages', 'Páginas'), ('hub.bag', 'Inventory', 'Inventario'), ('hub.pack', 'Backpack', 'Mochila'), ('hub.relics', 'Relics', 'Reliquias'), ('hub.hero', 'Character', 'Personaje'), ('hub.path', 'Path of the Dragon', 'Senda del Dragón'), ('hub.map', 'Map', 'Mapa'), ('hub.chronicle', 'Chronicle', 'Crónica'),
    ('options', 'Settings', 'Ajustes'), ('hub.options', 'Settings', 'Ajustes'), ('yes', 'Yes', 'Sí'), ('no', 'No', 'No'), ('option.quiet', 'Screen', 'Pantalla'), ('option.quiet.on', 'Quiet', 'Tranquila'), ('option.quiet.off', 'Everything', 'Completa'),
    ('option.quiet.tip', 'Quiet: one notice at a time, and only what matters at that moment. Hold %s to see everything.', 'Tranquila: un aviso cada vez y solo lo que importa en ese momento. Mantén %s para verlo todo.'),
    ('option.tale', 'Task of the story', 'Tarea de la historia'), ('option.tale.tip', 'The small card with what the story asks for', 'La tarjeta pequeña con lo que pide la historia'), ('option.tale.0', 'Always', 'Siempre'), ('option.tale.1', 'When it changes', 'Cuando cambia'), ('option.tale.2', 'Never', 'Nunca'),
    ('option.rims', 'Rim of the level', 'Contorno del nivel'), ('option.rims.tip', 'The coloured rim that tells how strong a monster is', 'El contorno de color que dice lo fuerte que es un monstruo'), ('option.rims.always', 'Always', 'Siempre'), ('option.rims.aimed', 'Aimed at', 'Al apuntar'), ('option.rims.never', 'Never', 'Nunca'),
    ('option.party', 'Your friends on screen', 'Tus amigos en pantalla'), ('option.party.tip', 'The life of the other players, at the left', 'La vida de los otros jugadores, a la izquierda'), ('option.counter', 'Runes on screen', 'Runas en pantalla'), ('option.counter.tip', 'The runes you gain, for a moment', 'Las runas que ganas, un momento'),
    ('option.panel', 'Card beside the inventory', 'Ficha junto al inventario'), ('option.panel.tip', 'Your level and attributes, at the left of the inventory', 'Tu nivel y tus atributos, a la izquierda del inventario'), ('option.buttons', 'Tidy buttons', 'Botones de ordenar'), ('option.buttons.tip', 'In the inventory, chests and packs', 'En el inventario, los cofres y las mochilas'),
    ('option.motion', 'Movement, hands and hearts', 'Movimiento, manos y corazones'), ('option.keys', 'Keys', 'Teclas'),
    ('diary', 'Notices', 'Avisos'), ('diary.what', 'All that you have been told, the newest first', 'Todo lo que se te ha dicho, lo último arriba'), ('diary.none', 'Nobody has told you anything yet.', 'Todavía nadie te ha dicho nada.'), ('diary.day', 'Day %s', 'Día %s'),
): t(f'gui.{ID}.{k}', en, es)
for k, en, es in (
    ('born', '%s arrives in this world: %s, %s', '%s llega a este mundo: %s, %s'), ('reborn', '%s is born again: %s, %s', '%s vuelve a nacer: %s, %s'), ('later', 'You can choose your lineage whenever you like with %s', 'Puedes elegir tu linaje cuando quieras con %s'),
    ('lost', 'You left %s runes at %s, %s, %s. Go back for them before you die again.', 'Has dejado %s runas en %s, %s, %s. Vuelve a por ellas antes de morir otra vez.'), ('tomb', 'What you had waits in your grave at %s, %s, %s', 'Lo que llevabas espera en tu tumba: %s, %s, %s'), ('tomb.other', 'The grave of %s. Only its owner can open it', 'La tumba de %s. Solo la abre su dueño'), ('tomb.back', 'You are yourself again: %s things recovered', 'Vuelves a ser tú: %s cosas recuperadas'), ('tomb.full', 'You cannot carry more: %s things still in the grave', 'No puedes llevar más: quedan %s cosas en la tumba'), ('found', 'You recovered %s runes', 'Has recuperado %s runas'), ('title', 'New title: %s', 'Nuevo título: %s'),
): t(f'message.{ID}.{k}', en, es)
t(f'commands.{ID}.done', '%s: %s, %s, level %s, %s runes', '%s: %s, %s, nivel %s, %s runas')
t(f'itemGroup.{ID}', 'Heroes and Runes', 'Héroes y runas')
t(f'key.category.{ID}.category', 'Dragon Heroes', 'Héroes de Dragón')
t(f'key.{ID}.sheet', 'Character', 'Personaje'); t(f'key.{ID}.gift', 'Gift of the lineage', 'Don del linaje')
t(f'item.{ID}.fate_mirror', 'Mirror of Fate', 'Espejo del Destino')
t(f'item.{ID}.fate_mirror.desc', 'Choose lineage and vocation again. The runes of your attributes come back.', 'Elige de nuevo linaje y vocación. Recuperas las runas de tus atributos.')
for i, (en, es) in enumerate((('Faded Golden Rune', 'Runa dorada apagada'), ('Golden Rune', 'Runa dorada'), ('Radiant Golden Rune', 'Runa dorada radiante'), ("Lord's Rune", 'Runa de señor')), 1):
    t(f'item.{ID}.golden_rune_{i}', en, es)
    t(f'item.{ID}.golden_rune_{i}.desc', 'Gives %s runes. Crouch to use all of them.', 'Da %s runas. Agáchate para usarlas todas.')
for k, en, es in (('runes', 'Creatures give runes, more the stronger they are; so does working at a trade. Spend them on your attributes in the character sheet (N). If you die they stay there: go back for them before you die again.',
                   'Las criaturas dan runas, más cuanto más fuertes; trabajar en un oficio también. Gástalas en tus atributos en la ficha de personaje (N). Si mueres se quedan allí: vuelve a por ellas antes de morir otra vez.'),
                  ('mirror', 'Found with the greatest treasures, or crafted.', 'Se encuentra entre los mayores tesoros, o se fabrica.')): t(f'jei.{ID}.{k}', en, es)
for k, en, es in (('root', ('Who are you?', 'Choose your lineage and your vocation'), ('¿Quién eres?', 'Elige tu linaje y tu vocación')),): pass

for k, en, es in texts_more.T + texts_brief.T: t(k, en, es)
for k, all_ in texts_more.MASTERY.items(): js(f'data/{ID}/tags/item/mastery/{k}.json', {'values': [v if v.lstrip('#').startswith('minecraft:') else {'id': v, 'required': False} for v in all_]})
# whoever asks what a boss is hears of those of Olympus too, and they are the ones that harden most (Giants.java)
OLYMPIANS = {'values': [{'id': f'olympus_wrath:{b}', 'required': False} for b in 'minotaur nemean_lion chimera medusa arachne talos cerberus hydra scylla achilles ares poseidon hades zeus kronos typhon garm loki thor odin'.split()]}
js('data/c/tags/entity_type/bosses.json', OLYMPIANS); js(f'data/{ID}/tags/entity_type/firm.json', {**OLYMPIANS, 'values': ['minecraft:ender_dragon', 'minecraft:wither', 'minecraft:warden'] + OLYMPIANS['values']})
t(f'block.{ID}.tombstone', 'Tombstone', 'Tumba')
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'sound_art'))
import sounds
for k, (en, es) in sounds.texts().items(): t(k, en, es)
js(f'assets/{ID}/lang/en_us.json', EN); js(f'assets/{ID}/lang/es_es.json', ES); js(f'assets/{ID}/lang/es_mx.json', ES)
for n in ('fate_mirror', 'nemesis_trophy', *(f'golden_rune_{i}' for i in range(1, 5))):
    js(f'assets/{ID}/items/{n}.json', {'model': {'type': 'minecraft:model', 'model': f'{ID}:item/{n}'}})
    js(f'assets/{ID}/models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{ID}:item/{n}'}})
E = lambda a, b, tex, **faces: {'from': list(a), 'to': list(b), 'faces': {f: {'texture': '#' + faces.get(f, tex)} for f in ('north', 'south', 'east', 'west', 'up', 'down')}}
js(f'assets/{ID}/models/block/tombstone.json', {'parent': 'minecraft:block/block', 'textures': {'stone': f'{ID}:block/tomb_stone', 'trim': f'{ID}:block/tomb_trim', 'wax': f'{ID}:block/tomb_wax', 'particle': f'{ID}:block/tomb_stone'}, 'elements': [
    E((1, 0, 3), (15, 2, 13), 'stone'), E((2, 2, 4), (14, 3, 12), 'trim'), E((3, 3, 6), (13, 13, 10), 'stone'), E((4, 13, 6), (12, 14, 10), 'stone'), E((5.5, 14, 6), (10.5, 15, 10), 'stone'),
    E((2.5, 3, 5.6), (3.5, 12, 10.4), 'trim'), E((12.5, 3, 5.6), (13.5, 12, 10.4), 'trim'), E((2.25, 12, 5.4), (3.75, 13, 10.6), 'stone'), E((12.25, 12, 5.4), (13.75, 13, 10.6), 'stone'),
    E((3, 3, 4.2), (4.2, 5.6, 5.4), 'wax'), E((4.4, 3, 4.4), (5.4, 4.6, 5.4), 'wax'), E((11.6, 3, 4.3), (12.8, 5, 5.5), 'wax')]})
js(f'assets/{ID}/blockstates/tombstone.json', {'variants': {f'facing={d}': {'model': f'{ID}:block/tombstone', 'y': y} for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
js(f'assets/{ID}/font/title.json', {'providers': [{'type': 'ttf', 'file': f'{ID}:title.ttf', 'size': 12.5, 'oversample': 6.0, 'shift': [0.0, 0.5]}, {'type': 'reference', 'id': 'minecraft:default'}]})
js(f'data/{ID}/recipe/fate_mirror.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['GGG', 'GCG', ' R '],
   'key': {'G': 'minecraft:gold_ingot', 'C': 'minecraft:glass_pane', 'R': f'{ID}:golden_rune_3'}, 'result': {'id': f'{ID}:fate_mirror'}})
for i in range(1, 4): js(f'data/{ID}/recipe/golden_rune_{i + 1}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [f'{ID}:golden_rune_{i}'] * 4, 'result': {'id': f'{ID}:golden_rune_{i + 1}'}})
recipe_book.unlock('heroes')
S = lambda text, *c, mirror=0: {'text': text, 'chances': list(c), **({'mirror': mirror} if mirror else {})}
js(f'data/{ID}/loot_modifiers/runes.json', {'type': f'{ID}:runes', 'sources': [
    S('dragon_dungeons:chests/conquest', 1, .8, .5, .3, mirror=.12), S('dragon_dungeons:chests/champion', .8, .5, .3, .08, mirror=.03), S('dragon_dungeons:chests/tier_6', .6, .5, .3, .1), S('dragon_dungeons:chests/tier_5', .6, .4, .2, .05),
    S('dragon_dungeons:chests/tier_4', .6, .35, .1, .02), S('dragon_dungeons:chests/tier_3', .6, .25, .06), S('dragon_dungeons:chests', .5, .15, .02), S('olympus_wrath:bosses', 1, .8, .5, .35, mirror=.1), S('olympus_wrath:chests', .6, .35, .12, .02),
    S('iceandfire:chest', .6, .4, .15, .04, mirror=.02), S('chests/ancient_city', .5, .35, .15, .04, mirror=.03), S('chests/end_city', .5, .4, .2, .05, mirror=.03), S('chests/stronghold', .5, .3, .08), S('chests/woodland', .5, .35, .12, .02, mirror=.02),
    S('chests/bastion', .5, .3, .1, .02), S('chests/nether', .5, .25, .05), S('trial_chambers', .4, .2, .05), S('chests/village', .22, .03), S('chests/', .4, .14, .02)]})
print(len(EN), 'texts')

import chronicle
chronicle.merge()
import story
story.merge()
