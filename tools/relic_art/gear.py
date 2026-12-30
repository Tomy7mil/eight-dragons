"""Tempered gear: its texts, the frames of its tooltips and what it is made from. Used by generate.py"""
from PIL import Image
G = 'dragon_relics.'
VEINS = {  # what it gives with its number, and how a thing is called after it
    'sharp': ("%s más de daño", "%s more damage", "del Filo Cruel", "of the Keen Edge"), 'swift': ("%s más de velocidad de ataque", "%s faster attacks", "de la Ráfaga", "of the Flurry"), 'long': ("%s bloques más de alcance", "%s blocks more reach", "del Largo Brazo", "of the Long Arm"),
    'cruel': ("%s de golpe crítico", "%s critical chance", "del Verdugo", "of the Executioner"), 'brutal': ("Los críticos duelen un %s más", "Criticals hurt %s more", "de la Saña", "of Savagery"), 'vampire': ("Roba un %s de la vida que quitas", "Steals %s of the life you take", "del Vampiro", "of the Vampire"),
    'hangman': ("%s más de daño a quien está malherido", "%s more damage to the badly wounded", "del Remate", "of the Last Blow"), 'giants': ("%s más de daño a los más grandes que tú", "%s more damage to those far tougher than you", "del Matagigantes", "of the Giant Slayer"), 'dragons': ("%s más de daño a los dragones", "%s more damage to dragons", "del Matadragones", "of the Dragon Slayer"),
    'graves': ("%s más de daño a los no muertos", "%s more damage to the undead", "del Sepulturero", "of the Gravedigger"), 'bleeding': ("%s de hacer sangrar", "%s chance to cause bleeding", "de la Herida Abierta", "of Open Wounds"), 'stagger': ("%s de aturdir", "%s chance to stagger", "del Mazazo", "of Staggering"),
    'fire': ("%s de daño de fuego", "%s fire damage", "de las Brasas", "of Embers"), 'ice': ("%s de daño de hielo", "%s ice damage", "de la Escarcha", "of Frost"), 'lightning': ("%s de daño de rayo", "%s lightning damage", "de la Tormenta", "of the Storm"), 'water': ("%s de daño de agua", "%s water damage", "de la Marea", "of the Tide"),
    'plant': ("%s de daño de planta", "%s plant damage", "de la Zarza", "of the Bramble"), 'earth': ("%s de daño de tierra", "%s earth damage", "de la Montaña", "of the Mountain"), 'wind': ("%s de daño de viento", "%s wind damage", "del Vendaval", "of the Gale"),
    'tension': ("%s más de daño a distancia", "%s more ranged damage", "del Halcón", "of the Falcon"), 'twin': ("%s de disparar dos flechas", "%s chance of a second arrow", "de las Gemelas", "of the Twins"), 'souls': ("%s más de experiencia", "%s more experience", "del Aprendiz", "of the Apprentice"), 'luck': ("+%s de suerte", "+%s luck", "del Trébol", "of the Clover"),
    'vitality': ("+%s de vida", "+%s health", "del Oso", "of the Bear"), 'ward': ("+%s de armadura", "+%s armour", "del Baluarte", "of the Bastion"), 'tough': ("+%s de dureza", "+%s toughness", "del Yunque", "of the Anvil"), 'fleet': ("%s más de velocidad", "%s more speed", "del Ciervo", "of the Stag"), 'dodge': ("%s de esquivar golpes", "%s chance to dodge blows", "del Gato", "of the Cat"),
    'thorns': ("Devuelve un %s del daño", "Returns %s of the damage", "del Erizo", "of the Hedgehog"), 'elements': ("%s menos de daño de los elementos", "%s less damage from the elements", "de los Siete Vientos", "of the Seven Winds"), 'mending': ("Cura %s de vida cada 10 s fuera de combate", "Heals %s health every 10 s out of combat", "del Manantial", "of the Spring"),
    'steady': ("%s más firme ante los empujones", "%s steadier against knockback", "del Roble", "of the Oak"), 'light': ("%s bloques más de caída sin daño", "%s blocks more of safe fall", "de la Pluma", "of the Feather"), 'mana': ("+%s de maná", "+%s mana", "del Hechicero", "of the Sorcerer"), 'flow': ("+%s de maná por segundo", "+%s mana per second", "del Río Azul", "of the Blue River"),
    'arcana': ("%s más de fuerza en los hechizos", "%s stronger spells", "del Archimago", "of the Archmage"), 'haste': ("%s menos de espera entre hechizos", "%s shorter spell cooldowns", "del Presto", "of the Swift Word"), 'digging': ("%s más rápido al picar", "%s faster digging", "del Topo", "of the Mole"), 'bounty': ("%s de doble cosecha o mineral", "%s chance of a double yield", "de la Abundancia", "of Plenty"),
    'keeping': ("%s de no gastarse", "%s chance not to wear", "de la Eternidad", "of Eternity"),
}
LEGENDS = {
    'storm': ("Voz de la tormenta", "Cada cinco golpes, un rayo salta entre los enemigos cercanos.", "Voice of the Storm", "Every fifth blow, lightning leaps among nearby foes."), 'echo': ("Eco del acero", "Cada golpe se repite solo un instante después, con un tercio de su fuerza.", "Echo of Steel", "Every blow repeats itself a moment later, with a third of its strength."),
    'reaper': ("Segador", "Al matar recuperas vida y corres más durante unos segundos.", "Reaper", "Killing gives you life back and speed for a few seconds."), 'meteor': ("Caída del cielo", "Si golpeas mientras caes, un meteoro cae contigo.", "Fall of the Sky", "Strike while falling, and a meteor falls with you."),
    'vortex': ("Remolino", "Cada ocho segundos, un golpe arrastra hacia ti a los enemigos cercanos.", "Maelstrom", "Every eight seconds, a blow drags nearby foes in."), 'judge': ("Juicio final", "Los enemigos comunes casi muertos caen al instante. Los poderosos sufren mucho más cuando les queda poca vida.", "Final Judgement", "Common foes near death fall at once. The mighty suffer far more when little life is left."),
    'winter': ("Invierno eterno", "Cada cuatro golpes, el hielo brota del suelo y congela a tu rival.", "Endless Winter", "Every fourth blow, ice bursts from the floor and freezes your rival."), 'crescent': ("Media luna", "Cada tres golpes, una onda cortante sale hacia delante y atraviesa a todos.", "Crescent", "Every third blow, a cutting wave flies forward through everybody."),
    'rain': ("Lluvia de flechas", "Cada cinco flechas acertadas, llueven más sobre el blanco.", "Rain of Arrows", "Every fifth arrow that hits calls down more on the target."), 'comet': ("Estela de cometa", "Algunas flechas estallan al dar en el blanco.", "Comet Trail", "Some arrows burst on their target."),
    'phoenix': ("Corazón de fénix", "Una vez cada quince minutos, la muerte te devuelve envuelto en llamas.", "Phoenix Heart", "Once every fifteen minutes, death gives you back wrapped in flames."), 'bulwark': ("Muralla viva", "Si te quedas quieto tres segundos, un escudo de luz absorbe daño por ti.", "Living Wall", "Stand still for three seconds and a shield of light soaks up damage for you."),
    'bramble': ("Corona de zarzas", "Cuando te hieren, brotan espinas a tu alrededor.", "Crown of Brambles", "When you are hurt, thorns burst out around you."), 'smoke': ("Humo y espejos", "Malherido, desapareces en una nube de humo durante cinco segundos.", "Smoke and Mirrors", "Badly wounded, you vanish in a cloud of smoke for five seconds."),
    'titan': ("Sangre de titán", "Tres corazones más, y casi nada puede empujarte.", "Titan Blood", "Three more hearts, and hardly anything can push you."), 'midas': ("Mano de Midas", "A veces sale oro donde no lo había.", "Hand of Midas", "Now and then gold comes out where there was none."),
    'lode': ("Veta madre", "Al picar un mineral caen también los de al lado. Agáchate para evitarlo.", "Mother Lode", "Mining an ore brings its neighbours down too. Sneak to avoid it."), 'well': ("Pozo sin fondo", "Cada enemigo que cae te devuelve maná.", "Bottomless Well", "Every foe that falls gives you mana back."),
}
HOUSES = {
    'wolf': ("Casa del Lobo", "un 5 % más de velocidad", "un 15 % más de daño si hay aliados cerca", "House of the Wolf", "5 % more speed", "15 % more damage with friends near"), 'phoenix': ("Casa del Fénix", "un 35 % menos de daño de fuego", "a media vida, quien te toca arde", "House of the Phoenix", "35 % less fire damage", "below half health, whoever touches you burns"),
    'colossus': ("Casa del Coloso", "dos corazones más", "un 12 % menos de daño", "House of the Colossus", "two more hearts", "12 % less damage"), 'shadow': ("Casa de la Sombra", "agachado te mueves más rápido", "un 30 % más de daño por la espalda", "House of the Shadow", "you sneak faster", "30 % more damage from behind"),
    'arcane': ("Casa Arcana", "25 más de maná", "hechizos un 15 % más fuertes", "Arcane House", "25 more mana", "15 % stronger spells"), 'harvest': ("Casa de la Cosecha", "más suerte", "un 50 % más de experiencia", "House of the Harvest", "more luck", "50 % more experience"),
}
NAMES = {
    'weapon': ("Colmillo del Alba|Susurro de Viuda|Última Palabra|Hambre Antigua|Promesa Rota|Lengua de Dragón|Sed de Invierno|Pena Capital|Hija del Trueno|Rompejuramentos|Medianoche|Sonrisa del Lobo|Ceniza y Hueso|El Buen Consejo|Marea Roja|Perdición de Reyes|Espina del Mundo|Alarido|La Paciente|Corazón de Hierro|Ojo por Ojo|Aullido Lejano|Sin Regreso|Luna Partida|La Deuda|Tajo Silencioso|Bruma de Sangre|Verdugo de Gigantes|Canción de Cuna|Mala Hierba|Cicatriz|La Reina Muda|Cuervo Negro|Fin de la Fiesta|Rayo Cautivo|Puño de Dios|Lágrima Afilada|Testamento|Diente de Sierpe|Primera Sangre",
               "Dawnfang|Widow's Whisper|Last Word|Ancient Hunger|Broken Promise|Dragontongue|Winterthirst|Capital Sorrow|Daughter of Thunder|Oathbreaker|Midnight|Wolf's Smile|Ash and Bone|Good Advice|Red Tide|Bane of Kings|Thorn of the World|Shriek|The Patient One|Ironheart|Eye for an Eye|Distant Howl|No Return|Split Moon|The Debt|Silent Cut|Bloodmist|Giantsbane|Lullaby|Bad Weed|Scar|The Mute Queen|Black Raven|End of the Feast|Captive Lightning|Fist of God|Sharpened Tear|Testament|Serpent's Tooth|First Blood"),
    'bow': ("Mirada de Halcón|Cuerda de Arpía|Adiós Lejano|Viento del Norte|Mensajera|Aguja de Estrellas|Silbo de Muerte|La Cazadora|Sombra Larga|Cometa|Punto Final|Vuelo de Cuervos|Rama de Tejo|Horizonte|Ojo de Tormenta|Carta sin Remite",
            "Hawk's Gaze|Harpystring|Distant Farewell|North Wind|The Messenger|Star Needle|Whistling Death|The Huntress|Long Shadow|Comet|Full Stop|Flight of Ravens|Yew Bough|Horizon|Eye of the Storm|Unsigned Letter"),
    'armor': ("Piel de Coloso|Abrazo del Oso|Segunda Piel|Escama Madre|Voto de Silencio|Refugio|Guardia Eterna|Costillas de Dragón|Paso de Gigante|Manto de Ceniza|La Terca|Piedra Angular|Orgullo del León|Noche Cerrada|Sepulcro|Corteza Vieja|Invierno en Casa|Cáscara de Titán|Promesa de Acero|La Viuda|Último Muro|Aurora|Guardián Dormido|Coraza del Mártir|Sueño de Herrero|Caparazón|Pecado y Penitencia|Hueso Duro|Sangre Fría|Marea Quieta|Vigía|La Heredera|Peso del Mundo|Fe Ciega|Raíz Honda|Trueno Manso",
              "Colossus Hide|Bear's Embrace|Second Skin|Mother Scale|Vow of Silence|Refuge|Eternal Watch|Dragon Ribs|Giant's Stride|Mantle of Ash|The Stubborn|Cornerstone|Lion's Pride|Dead of Night|Sepulchre|Old Bark|Winter at Home|Titan Shell|Promise of Steel|The Widow|Last Wall|Aurora|Sleeping Guardian|Martyr's Cuirass|Smith's Dream|Carapace|Sin and Penance|Hard Bone|Cold Blood|Still Tide|The Lookout|The Heiress|Weight of the World|Blind Faith|Deep Root|Tame Thunder"),
    'tool': ("Pan de Cada Día|Muerdepiedra|El Jornalero|Amigo Fiel|Corazón de la Mina|Garra de Topo|Buena Cosecha|Manos de Abuelo|Sin Descanso|Rompemontes|Honradez|Pico de Oro|La Obrera|Tierra Prometida",
             "Daily Bread|Stonebiter|The Day Labourer|Faithful Friend|Heart of the Mine|Mole Claw|Good Harvest|Grandfather's Hands|No Rest|Hillbreaker|Honesty|Golden Tongue|The Worker|Promised Land"),
    'shield': ("Puerta Cerrada|La Muralla|No Pasarán|Espejo de Medusa|Cara de Pocos Amigos|Escudo del Rey Viejo|Última Defensa|Sol de Bronce|Frente de Carnero|El Paciente|Luna Llena|Hogar",
               "Closed Door|The Rampart|They Shall Not Pass|Medusa's Mirror|Unfriendly Face|The Old King's Shield|Last Defence|Bronze Sun|Ram's Brow|The Patient One|Full Moon|Home"),
    'focus': ("Voz de los Muertos|Verbo Primero|Llave del Cielo|Tinta de Estrellas|El Que Susurra|Sueño Lúcido|Séptimo Sello|Pluma del Destino|Mente Abierta|Lámpara Interior|Palabra Prohibida|Vara del Ocaso|Memoria del Agua|Fuego Escrito",
              "Voice of the Dead|First Word|Key to the Sky|Star Ink|The Whisperer|Lucid Dream|Seventh Seal|Quill of Fate|Open Mind|Inner Lamp|Forbidden Word|Rod of Dusk|Memory of Water|Written Fire"),
}
OTHER = {
    'gear.dragon_relics.named': ("%s %s", "%s %s"), 'tooltip.dragon_relics.house': ("%s (%s/%s)", "%s (%s/%s)"),
    'gui.dragon_relics.empty': ("Pon aquí una reliquia, un arma, una armadura o una herramienta para mejorarla, cambiar lo que tiene o romperla.", "Place a relic, a weapon, armour or a tool here to improve it, change what it has or break it."),
    'gui.dragon_relics.temper': ("Templar", "Temper"), 'gui.dragon_relics.temper.title': ("Dar un temple mejor", "Give it a better temper"), 'gui.dragon_relics.temper.desc': ("Conserva lo que ya tiene y gana una propiedad más.", "It keeps what it has and gains one more property."),
    'gui.dragon_relics.reroll.gear': ("Sus propiedades salen de nuevo al azar. El poder legendario se queda.", "Its properties are rolled again. The legendary power stays."), 'gui.dragon_relics.break.gear': ("Pierdes el objeto a cambio de polvo.", "You lose the item in exchange for dust."),
    'gui.dragon_relics.no_temper': ("Todavía no está templado", "It has no temper yet"), 'gui.dragon_relics.next_temper': ("→ %s, %s propiedades", "→ %s, %s properties"),
    'jei.dragon_relics.temper': ("También templa armas, arcos, armaduras, escudos, herramientas, varitas y grimorios: de nada a común, raro, épico y legendario. Cada paso añade una propiedad; el último, un poder único.", "It also tempers weapons, bows, armour, shields, tools, wands and grimoires: from nothing to common, rare, epic and legendary. Every step adds a property; the last one, a unique power."),
    'advancement.dragon_relics.tempered': ("Buen temple", "Good Temper"), 'advancement.dragon_relics.tempered.desc': ("Templa un arma, una armadura o una herramienta en el altar de reliquias", "Temper a weapon, armour or a tool at the relic altar"),
    'advancement.dragon_relics.legendary_gear': ("Con nombre propio", "A Name of Its Own"), 'advancement.dragon_relics.legendary_gear.desc': ("Lleva un arma o una armadura hasta el temple legendario", "Bring a weapon or armour to a legendary temper"),
}


def texts():
    out = dict(OTHER)
    for k, (es, en, of_es, of_en) in VEINS.items(): out[f'vein.{G}{k}'], out[f'vein.{G}{k}.of'] = (es, en), (of_es, of_en)
    for k, (t_es, d_es, t_en, d_en) in LEGENDS.items(): out[f'legend.{G}{k}'], out[f'legend.{G}{k}.desc'] = (t_es, t_en), (d_es, d_en)
    for k, v in HOUSES.items(): out[f'house.{G}{k}'], out[f'house.{G}{k}.2'], out[f'house.{G}{k}.4'] = (v[0], v[3]), (v[1], v[4]), (v[2], v[5])
    for k, (es, en) in NAMES.items():
        es, en = es.split('|'), en.split('|')
        assert len(es) == len(en), k
        for i, pair in enumerate(zip(es, en)): out[f'gear.{G}name.{k}.{i}'] = pair
    return out


ARMS = 'dagger parrying_dagger longsword katana saber rapier greatsword battle_hammer warhammer spear halberd pike lance battleaxe flanged_mace glaive quarterstaff scythe'.split()
SW, I, SF = 'spartan_weaponry_unofficial:', 'iceandfire:', 'spartanfire:'
suit = lambda p: [f'{p}_{x}' for x in ('helmet', 'chestplate', 'leggings', 'boots')]
tools = lambda p: [f'{p}_{x}' for x in ('sword', 'axe', 'pickaxe', 'shovel', 'hoe')]
POOLS = {
    'low': suit('minecraft:iron') + suit('minecraft:chainmail') + suit('minecraft:iron') + tools('minecraft:iron') + ['minecraft:bow', 'minecraft:crossbow', 'minecraft:shield'] + [f'{SW}{m}_{a}' for m in ('iron', 'bronze') for a in ARMS] + [SW + 'longbow_iron_strengthened', SW + 'heavy_crossbow_iron_strengthened'],
    'middle': suit(I + 'armor_silver_metal') + tools(I + 'silver') + [f'{SW}silver_{a}' for a in ARMS] + suit('minecraft:diamond') + ['minecraft:diamond_sword', 'minecraft:diamond_axe', 'minecraft:diamond_pickaxe', 'minecraft:bow', 'minecraft:shield', SW + 'longbow_silver_strengthened', SW + 'heavy_crossbow_silver_strengthened'],
    'high': suit('minecraft:diamond') + tools('minecraft:diamond') + [f'{SW}diamond_{a}' for a in ARMS] + [f'{SF}dragon_bone_{a}' for a in ARMS] + [I + x for x in ('dragonbone_sword', 'dragonbone_axe', 'dragonbone_pickaxe', 'dragonbone_bow')] + [SW + 'longbow_diamond_strengthened', SW + 'heavy_crossbow_diamond_strengthened', 'minecraft:trident', 'minecraft:mace'],
}
# common, rare, epic and legendary for each piece of gear that a chest has
PLACES = [('chests/conquest', (.1, .4, .35, .12)), ('chests/champion', (.2, .4, .2, .05)), ('dragon_dungeons:chests/tier_6', (.25, .35, .18, .04)), ('dragon_dungeons:chests/tier_5', (.25, .32, .14, .03)), ('dragon_dungeons:chests/tier_4', (.3, .28, .1, .02)), ('dragon_dungeons:', (.35, .2, .06, .01)),
          ('olympus_wrath:chests/north_gods', (.1, .4, .35, .12)), ('olympus_wrath:chests/gods', (.1, .4, .35, .12)), ('olympus_wrath:', (.25, .35, .16, .04)), ('dragon_deep:chests/', (.2, .36, .18, .05)), ('female_cave', (.15, .4, .28, .08)), ('male_cave', (.2, .38, .2, .05)), ('dragon_roost', (.3, .25, .1, .02)), ('mausoleum', (.2, .36, .2, .05)), ('hydra_cave', (.25, .3, .14, .03)), ('cyclops_cave', (.25, .3, .14, .03)),
          ('chests/vault', (.15, .4, .25, .06)), ('chests/royal', (.1, .4, .3, .08)), ('chests/smugglers', (.3, .28, .1, .02)), ('chests/thieves', (.25, .32, .14, .03)), ('chests/crypt', (.25, .32, .14, .03)), ('chests/ruins', (.3, .28, .1, .02)), ('chests/bandits', (.35, .2, .06, .01)), ('chests/watchtower', (.3, .16, .04, .005)), ('chests/shop_smith', (.25, .1, .02, .002)), ('chests/barracks', (.25, .1, .02, .002)),
          ('end_city', (.2, .36, .22, .06)), ('ancient_city', (.15, .4, .25, .07)), ('bastion_treasure', (.2, .36, .2, .05)), ('woodland_mansion', (.25, .34, .16, .04)), ('stronghold', (.3, .28, .1, .02)), ('reward_ominous', (.2, .36, .2, .05)), ('trial_chambers', (.3, .24, .08, .015)), ('buried_treasure', (.25, .32, .15, .04)),
          ('village', (.18, .05, .01, .001)), (':chests/', (.3, .18, .05, .008)), (':chest/', (.3, .18, .05, .008))]


def frames():
    """Frames for the tooltips, one for each tier: 100 x 100 with a border of 10, the inside is stretched."""
    out = {}
    for tier, (edge, dark, back, jewel) in dict(common=((0x9A, 0xA8, 0xBA), (0x4C, 0x56, 0x66), (0x12, 0x14, 0x1C), None), rare=((0x5A, 0xB4, 0xFF), (0x1E, 0x4C, 0x88), (0x0A, 0x12, 0x20), None), epic=((0xC7, 0x7D, 0xFF), (0x5A, 0x28, 0x90), (0x14, 0x0A, 0x1E), (0xF0, 0xD8, 0xFF)),
                                                legendary=((0xFF, 0xC2, 0x4C), (0x9A, 0x58, 0x10), (0x1C, 0x11, 0x06), (0xFF, 0xF4, 0xC0))).items():
        bg, fr = Image.new('RGBA', (100, 100)), Image.new('RGBA', (100, 100))
        for y in range(8, 92):
            for x in range(8, 92):
                if (x in (8, 91)) and (y in (8, 91)): continue
                bg.putpixel((x, y), (*[min(255, int(c * (1.35 - .5 * y / 100))) for c in back], 0xF4))
        for i in range(9, 91):
            shade = lambda k: tuple(int(a + (b - a) * k) for a, b in zip(edge, dark))
            k = (i - 9) / 82
            fr.putpixel((9, i), (*shade(k), 255)); fr.putpixel((90, i), (*shade(k), 255)); fr.putpixel((i, 9), (*edge, 255)); fr.putpixel((i, 90), (*dark, 255))
        if jewel:  # ornaments at the corners stay whole: they are inside the border of ten
            for cx, sx in ((9, 1), (90, -1)):
                for cy, sy in ((9, 1), (90, -1)):
                    c = edge if cy < 50 else tuple((a + b) // 2 for a, b in zip(edge, dark))
                    for dx, dy, col in ((-1, 0, c), (0, -1, c), (-1, -1, jewel), (-2, 0, dark), (0, -2, dark), (-2, -1, c), (-1, -2, c), (0, 0, jewel), (-3, 0, dark), (0, -3, dark)): fr.putpixel((cx + dx * sx, cy + dy * sy), (*col, 255))
                    if tier == 'legendary':
                        for dx, dy, col in ((-3, -1, c), (-1, -3, c), (-4, 0, c), (0, -4, c), (-2, -2, jewel), (-5, 0, dark), (0, -5, dark), (-3, -3, c)): fr.putpixel((cx + dx * sx, cy + dy * sy), (*col, 255))
        out[f'{tier}_background'], out[f'{tier}_frame'] = bg, fr
    return out


META = {'gui': {'scaling': {'type': 'nine_slice', 'width': 100, 'height': 100, 'border': 10, 'stretch_inner': True}}}
