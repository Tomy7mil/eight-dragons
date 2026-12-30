"""The chapters about dragons in the bestiary: their drawings, from the models themselves, and their texts. usage: bestiary.py [pages]

With "pages" only the texts are written again. What the texts say has been tried on a server (the trials "huevo_*"); whoever changes how an egg
hatches or how a dragon grows changes it here, in the item texts of the eggs (hatch(), below) and in tools/hero_art/chronicle.py.
"""
import json
import re
import sys

from PIL import Image

import figures as fg
import plates as pl
from pages import COLORS, Gap, LEFT, RIGHT, Sheet512, Tight, TROUBLE, item, link, row, spread, words

ROOT = fg.ROOT
DRAGON = ROOT / "elements/src/main/resources/assets/iceandfire"
BOOK = ROOT / "iceandfire/src/main/resources/assets/iceandfire"
LANGS = ("es_es_0", "en_us_0")
KINDS = ("fire", "ice", "lightning", "water", "plant", "earth", "wind", "arcane")
NEW = KINDS[3:]
SKINS = dict(fire=("red", "green", "bronze", "gray"), ice=("blue", "white", "sapphire", "silver"), lightning=("electric", "amethyst", "copper", "black"),
             water=("abyssal", "turquoise", "coral", "pearl"), plant=("verdant", "blossom", "autumn", "fungal"), earth=("terracotta", "granite", "geode", "malachite"),
             wind=("cirrus", "dusk", "zephyr", "tempest"), arcane=("midnight", "starlight", "astral", "nebula"))
LILY = dict(fire="fire_lily", ice="frost_lily", lightning="lightning_lily", water="tide_lily", plant="bramble_lily", earth="stone_lily", wind="breeze_lily", arcane="star_lily")
STEW = {k: ("frost" if k == "ice" else k) + "_stew" for k in KINDS}
NAMES = dict(fire=("Fuego", "Fire"), ice=("Hielo", "Ice"), lightning=("Rayo", "Lightning"), water=("Agua", "Water"), plant=("Planta", "Plant"), earth=("Tierra", "Earth"), wind=("Viento", "Wind"), arcane=("Arcano", "Arcane"))
COLOR_NAMES = dict(abyssal=("Abisal", "Abyssal"), turquoise=("Turquesa", "Turquoise"), coral=("Coral", "Coral"), pearl=("Perla", "Pearl"), verdant=("Frondoso", "Verdant"), blossom=("Florido", "Blossom"), autumn=("Otoñal", "Autumn"), fungal=("Fúngico", "Fungal"),
                   terracotta=("Terracota", "Terracotta"), granite=("Granito", "Granite"), geode=("Geoda", "Geode"), malachite=("Malaquita", "Malachite"), cirrus=("Cirros", "Cirrus"), dusk=("Ocaso", "Dusk"), zephyr=("Céfiro", "Zephyr"), tempest=("Tempestad", "Tempest"),
                   midnight=("Medianoche", "Midnight"), starlight=("Luz estelar", "Starlight"), astral=("Astral", "Astral"), nebula=("Nebulosa", "Nebula"))

SHEETS = {}


def sheet(name):
    return SHEETS.setdefault(name, Sheet512(name))


# ---- the drawings

MAIN = dict(water="turquoise", plant="verdant", earth="terracotta", wind="zephyr", arcane="midnight")
ANGRY = dict(water="abyssal", plant="autumn", earth="granite", wind="tempest", arcane="astral")
YOUNG = dict(fire="red", ice="blue", lightning="electric", water="coral", plant="blossom", earth="malachite", wind="cirrus", arcane="nebula")
BREATH = dict(water=pl.jet, plant=pl.leaves, earth=pl.stones, wind=pl.gale, arcane=pl.beam)


def breathing(kind, color, wide=112, reach=58):
    """The dragon with its mouth open and what comes out of it, in one picture as wide as a column."""
    body, (mx, my) = fg.figure(kind, color, wide, head="attack_stream_breath")
    stream = BREATH[kind](reach, 40)
    top = round(40 * 0.32)  # where the stream begins in its own picture
    up = max(0, top - round(my))
    out = Image.new("RGBA", (round(mx) + reach - 2, max(body.height + up, round(my) + up + 40 - top)))
    out.alpha_composite(stream, (round(mx) - 3, up + round(my) - top))
    out.alpha_composite(body, (0, up))
    return out.crop((0, 0, out.width, out.getbbox()[3]))


def draw():
    egg = lambda c, i: pl.egg(Image.open(DRAGON / f"textures/item/dragonegg_{c}.png"), seed=i)
    for kind in NEW:
        s = sheet(f"drawings_{kind}dragon")
        s.add("big", fg.figure(kind, MAIN[kind], 168, stage=5)[0])
        for c in SKINS[kind]:
            im = fg.figure(kind, c, 150)[0]
            if im.height > 76:
                im = fg.figure(kind, c, int(150 * 76 / im.height))[0]
            s.add(c, im)
        s.add("breath", breathing(kind, ANGRY[kind]))
        s.add("orb", pl.orb(kind)).add("trick", pl.trick(kind))
        for i, c in enumerate(SKINS[kind]):
            s.add("egg_" + c, egg(c, i))
        if kind == "water":
            s.add("nest", pl.pool(egg("coral", 7)))
        else:
            s.add("nest", pl.around(kind))
    s = sheet("drawings_hatchlings")
    for kind in KINDS:
        s.add(kind, fg.figure(kind, YOUNG[kind], 100, stage=1)[0])
    s = sheet("drawings_signs")
    for name, f in (("flame", pl.flame), ("rain", pl.rain), ("sky", pl.sky), ("arrow", pl.arrow)):
        s.add(name, f())
    for s in SHEETS.values():
        s.image.save(BOOK / f"textures/gui/bestiary/{s.name}.png", optimize=True)
    (ROOT / "tools/dragon_art/sheets.json").write_text(json.dumps({s.name: s.at for s in SHEETS.values()}, indent=1) + "\n")


def remember():
    for name, at in json.loads((ROOT / "tools/dragon_art/sheets.json").read_text()).items():
        sheet(name).at = {k: tuple(v) for k, v in at.items()}


# ---- the texts: always (Spanish, English)

def pick(pair, n):
    return pair[n] if isinstance(pair, tuple) and not isinstance(pair, str) else pair


PAGES = {}


def page(name, number, make):
    """@param make takes 0 for Spanish or 1 for English and gives what spread() wants"""
    PAGES[f"{name}_{number}"] = make


TWO = lambda es, en: (es, en)

# where each egg hatches: pictures and two short lines for the first table
TABLE = dict(
    fire=(["minecraft:netherrack", "flame", "minecraft:flint_and_steel"], ("Dentro del fuego. Sobre", "netherrack no se apaga."), ("Inside a fire. On netherrack", "it burns for ever."), ("6 min", "6 min")),
    ice=(["minecraft:water_bucket", "arrow", "minecraft:ice"], ("Dentro del agua. Se hiela", "solo: no rompas el hielo."), ("In water. It freezes by", "itself: do not break the ice."), ("6 min helado", "6 min in ice")),
    lightning=(["rain"], ("Donde le llueva encima, sin", "nada que lo tape."), ("Where the rain falls on it,", "with nothing over it."), ("6 min de lluvia", "6 min of rain")),
    water=(["minecraft:water_bucket"], ("Dentro del agua. Con un solo", "bloque de agua le basta."), ("Under water. One single", "block of water is enough."), ("6 min", "6 min")),
    plant=(["minecraft:moss_block", "minecraft:moss_carpet", "minecraft:azalea", "minecraft:oak_leaves"], ("Sobre musgo, azalea u hojas", "que hayas puesto tú."), ("On moss, on azalea, or on", "leaves that you have placed."), ("6 min", "6 min")),
    earth=(["minecraft:clay", "minecraft:mud", "minecraft:terracotta", "minecraft:calcite", "minecraft:dripstone_block", "minecraft:amethyst_block"], ("Sobre cualquiera de estos", "bloques, o sobre adobe."), ("On any of these blocks,", "or on packed mud."), ("6 min", "6 min")),
    wind=(["minecraft:white_wool,minecraft:light_blue_wool,minecraft:red_wool", "minecraft:hay_block", "sky"], ("Sobre lana o heno, a cielo", "abierto. Las alfombras, no."), ("On wool or hay, under the", "open sky. No carpets."), ("6 min", "6 min")),
    arcane=(["minecraft:enchanting_table", "dragon_grimoires:sorcery_table", "minecraft:amethyst_block"], ("Agachado, en estas mesas,", "o si no, entre 4 amatistas."), ("Sneak: on these tables, or", "with 4 amethysts around it."), ("6 min", "6 min")))


def overview(n):
    art, signs = [], sheet("drawings_signs")
    for i, kind in enumerate(KINDS):
        x, y = (15 if i < 4 else 209), 25 + (i % 4) * 46
        things, es, en, time = TABLE[kind]
        art.append(words(f"§l{NAMES[kind][n]}", x, y, COLORS[kind]))
        art.append(words(pick(time, n), x + 164, y, "6B5636", 1))
        art.append(item(",".join("dragonegg_" + c for c in SKINS[kind]), x - 1.5, y + 11, 24))
        art.append(signs.draw("arrow", x + 24, y + 15))
        for k, thing in enumerate(things):
            px = x + 41 + k * 19
            art.append(signs.draw(thing, px, y + 9 + (4 if thing == "arrow" else 0)) if thing in signs.at else item(thing, px, y + 9))
        if kind == "arcane":
            art.append(words("x4", x + 41 + 3 * 19 - 1, y + 16, "6B5636"))
        art += [words(line, x + 27, y + 27 + 9 * j) for j, line in enumerate((es, en)[n])]
        art.append(link(x - 4, y - 2, 172, 47, kind + "dragonegg"))
    note = ("Contigo cerca. Clic para leer más.", "With you near. Click to read more.")[n]
    art.append(words(note, 291, 13, "8A7A5A", 0.5))
    return [], [], lambda at: art


page("dragoneggs", 0, overview)
page("dragoneggs", 1, lambda n: (
    [Tight(("**Ponerlo**", "**Placing it**")[n]), ("Clic derecho en lo alto del bloque. En una mesa, agachado, o se abre la mesa.", "Right click on top of the block. On a table, sneak, or the table opens.")[n],
     Tight(("**Los seis minutos**", "**The six minutes**")[n]), ("Si el sitio le gusta, el huevo se mece. Si te vas lejos, se apaga el fuego o deja de llover, espera y sigue por donde iba. La habilidad Incubadora acorta la espera.", "In a good place the egg rocks. If you go far away, the fire goes out or the rain stops, it waits and then goes on. The skill Incubator makes it shorter.")[n],
     Tight(("**Recogerlo**", "**Taking it back**")[n]), ("De un golpe vuelve a ser un objeto, pero empieza de cero. Cualquier daño hace lo mismo: solo el de fuego aguanta las llamas.", "One blow makes it an item again, but it starts over. Any harm does the same: only the egg of fire stands flames.")[n]],
    [Tight(("**De dónde salen**", "**Where they come from**")[n]), ("De las madres. Las hembras de 75 días o más, que duermen en las cuevas y no en los nidos, llevan un huevo; alguna vez, dos.", "From the mothers. Females of 75 days or more, who sleep in caves and not in nests, carry an egg, now and then two.")[n],
     ("Sale del cuerpo junto con el corazón, a la mitad. Puede ser de cualquiera de los cuatro colores de su especie.", "It comes out of the body with the heart, halfway through. It may be of any of the four colours of its kind.")[n],
     ("También lo pone una pareja tuya. Los arcanos, los da el dragón del End.", "A pair of yours lays them too. The arcane ones come from the dragon of the End.")[n],
     Tight(("**De quién es la cría**", "**Whose it is**")[n]), ("De quien puso el huevo. Nace mansa, macho o hembra al azar.", "It belongs to whoever placed the egg. It is born tame, male or female by chance.")[n]],
    lambda at: []))
STAGES = (
    ("0-24", ("Muerde, y poco más. Clic con la mano vacía y sube a tu hombro; si te agachas, baja.", "It bites, and little else. Click with an empty hand: it sits on your shoulder until you sneak.")),
    ("25-49", ("Su primer aliento, aún débil. Se deja acariciar.", "Its first breath, still weak. It likes to be stroked.")),
    ("50-74", ("Ya te lleva en el lomo, y ahora también lanza bolas.", "It carries you now, and it throws balls too.")),
    ("75-99", ("Adulto: ya puede tener crías.", "Grown up: it can have young.")),
    ("100-128", ("Lo más grande y fuerte que llegará a ser.", "As large and strong as it will ever be.")))


def growing(n):
    from pages import SIZE, wrap
    art, y = [], 25
    for i, (days, what) in enumerate(STAGES):
        art.append(words(f"§l{i + 1}", LEFT, y, "8A5A22"))
        art.append(words(("§l%s días" if n == 0 else "§l%s days") % days, LEFT + 11, y, "8A5A22"))
        lines = wrap(what[n], 164)
        art += [words(line, LEFT + 11, y + 9.45 * (k + 1)) for k, line in enumerate(lines)]
        y += 9.45 * (len(lines) + 1) + 5
    art.append(words(("Su vida va subiendo de 24 a 500.", "Its health grows from 24 to 500.")[n], LEFT, y + 1, "6B5636"))
    b, m = "minecraft:bone", "minecraft:porkchop,minecraft:beef,minecraft:mutton,minecraft:chicken"

    def meal(at):
        x, y = 246, at["meal"]
        grid = [item((b, m)[(i + j) % 2], x + i * 17, y + j * 17) for i in range(3) for j in range(3)]
        return art + grid + [sheet("drawings_signs").draw("arrow", x + 56, y + 20), item("dragon_meal", x + 76, y + 12, 24)]
    return ([""], [Tight(("**Que crezca**", "**Growing**")[n]), ("Un día suyo son 20 minutos contigo cerca. Cada comida de dragón que le das de la mano le suma un día: con 50 ya te lleva. La habilidad Crianza ayuda.", "A day of its life takes 20 minutes with you near. Each dragon meal out of your hand adds a day: after 50 it carries you. The skill Nursery helps.")[n],
                    Gap("meal", 6), Tight(("**Que coma**", "**Eating**")[n]), ("Carne cruda o asada, de la mano o del suelo; los de hielo y agua, también pescado. Le cura, pero no le hace crecer. Con hambre no enferma: sale a cazar.", "Meat, raw or cooked, from the hand or the ground; those of ice and water eat fish too. It heals them but does not make them grow. Hunger does no harm: they go hunting.")[n]], meal)


page("dragoneggs", 2, growing)

# ---- a chapter for each egg

EGGS = dict(
    fire=dict(colors=("rojos, esmeralda, de bronce y grises", "red, emerald, bronze and gray"),
              feel=(["Estaba caliente, mucho más que el de una gallina. Al dejarlo junto a la hoguera se movió hacia ella.", "Los dragones de fuego crían en el fuego, así que busqué netherrack, que arde sin apagarse nunca, y le prendí llama."],
                    ["It was warm, much warmer than that of a hen. When I left it beside the campfire it moved towards it.", "Dragons of fire are raised in fire, so I looked for netherrack, which burns for ever, and set it alight."]),
              story=(["Lo dejé en medio de las llamas y se puso a mecerse. No se quema.", "A los seis minutos se abrió, y del fuego salió una cría que ya me conocía."],
                     ["I left it in the middle of the flames and it began to rock. It does not burn.", "After six minutes it opened, and out of the fire came a hatchling that already knew me."]),
              facts=([("Dónde", "dentro del fuego. Sobre netherrack no se apaga nunca; sobre madera, enseguida. La lava también vale."), ("Cuánto", "seis minutos con alguien cerca."), ("Se para", "si el fuego se apaga. Al encenderlo, sigue."), ("No le sirven", "la hoguera, el fuego de almas ni el bloque de magma.")],
                     [("Where", "inside a fire. On netherrack it never goes out; on wood it soon does. Lava will do as well."), ("How long", "six minutes with somebody near."), ("It stops", "if the fire goes out. Light it again and it goes on."), ("Does not work", "a campfire, soul fire or a magma block.")])),
    ice=dict(colors=("azules, blancos, de zafiro y de plata", "blue, white, sapphire and silver"),
             feel=(["Estaba helado. El agua del cubo donde lo guardé tenía por la mañana una costra de hielo.", "Los dragones de hielo no crían en la nieve: crían en agua que se hiela. Así que cavé un hoyo y lo llené con un cubo."],
                   ["It was freezing. In the morning, the water of the bucket in which I kept it had a crust of ice.", "Dragons of ice are not raised in snow, but in water that freezes. So I dug a hole and filled it with a bucket."]),
             story=(["Lo metí en el agua y, sin avisar, el agua se hizo hielo con el huevo dentro. No es mala señal: es lo que espera.", "Seis minutos después el hielo se rompió y había una cría en el charco."],
                    ["I put it in the water and, without warning, the water turned to ice with the egg inside. That is no bad sign: it is what it waits for.", "Six minutes later the ice broke, and there was a hatchling in the puddle."]),
             facts=([("Dónde", "en un bloque de agua. El hielo lo pone él, casi siempre en menos de un minuto."), ("Cuánto", "seis minutos desde que se hiela, con alguien cerca."), ("No rompas el hielo:", "el huevo vuelve, pero empieza de cero."), ("No le sirven", "la nieve ni el hielo que ya estaba.")],
                    [("Where", "in one block of water. It makes the ice itself, most times in less than a minute."), ("How long", "six minutes once it is frozen, with somebody near."), ("Do not break the ice:", "the egg comes back, but it starts over."), ("Does not work", "snow, or ice that was there before.")])),
    lightning=dict(colors=("eléctricos, de amatista, de cobre y negros", "electric, amethyst, copper and black"),
                   feel=(["Con el cielo limpio no se movía; con el cielo negro, zumbaba.", "Así que lo puse en medio del campo, sin nada encima, y esperé a que lloviera."],
                         ["It lay still when the sky was clear, and hummed when it was black.", "So I put it in the middle of a field, with nothing over it, and waited for the rain."]),
                   story=(["Con las primeras gotas empezó a agitarse. Escampó, y se quedó quieto; volvió a llover, y siguió.", "Cuando juntó sus seis minutos cayó un rayo sobre él. No hace daño a nadie, y deja una cría."],
                          ["With the first drops it began to stir. The rain stopped, and it lay still; it rained again, and it went on.", "When it had its six minutes, a bolt fell on it. That hurts nobody, and leaves a hatchling."]),
                   facts=([("Dónde", "a cielo abierto y donde llueva. En el desierto no llueve nunca, y la nieve no cuenta."), ("Cuánto", "seis minutos de lluvia, seguidos o no, con alguien cerca."), ("Se para", "cuando escampa, y sigue con la próxima lluvia."), ("No le sirve", "nada que lo tape, ni siquiera un cristal.")],
                          [("Where", "under the open sky, where it rains. In the desert it never does, and snow does not count."), ("How long", "six minutes of rain, all at once or not, with somebody near."), ("It stops", "when the rain does, and goes on with the next one."), ("Does not work", "anything that covers it, not even glass.")])),
    water=dict(colors=("abisales, turquesa, coral y perla", "abyssal, turquoise, coral and pearl"),
               feel=(["Pegando el oído se oye el mar, como en una caracola. Fuera del agua se quedaba triste y seco.", "No hubo que pensar mucho: cavé un hoyo, lo llené y lo dejé en el fondo."],
                     ["With an ear on it one hears the sea, as in a shell. Out of the water it was dull and dry.", "There was not much to think about: I dug a hole, filled it and left the egg at the bottom."]),
               story=(["Se hundió despacio y empezó a mecerse con las burbujas.", "A los seis minutos algo chapoteó en el hoyo, y acabé empapándome yo también."],
                      ["It sank slowly and began to rock with the bubbles.", "After six minutes something splashed in the hole, and I ended up as wet as the egg."]),
               facts=([("Dónde", "dentro del agua. Vale el mar, un río o un hoyo de un solo bloque que llenes con un cubo."), ("Cuánto", "seis minutos con alguien cerca. Ni se hiela ni se ahoga."), ("Se para", "si le quitas el agua."), ("No le sirve", "estar al lado del agua: tiene que estar dentro.")],
                      [("Where", "in water. The sea, a river, or a hole of one single block that you fill with a bucket."), ("How long", "six minutes with somebody near. It neither freezes nor drowns."), ("It stops", "if the water is taken away."), ("Does not work", "to lie beside the water: it has to be in it.")])),
    plant=dict(colors=("frondosos, floridos, otoñales y fúngicos", "verdant, blossom, autumn and fungal"),
               feel=(["Olía a tierra mojada. Lo dejé una noche en la hierba y ni se movió; lo dejé en el musgo, y le salió un brote.", "Quiere lo mismo que un pájaro: una cama blanda y verde. La hierba corriente no lo es."],
                     ["It smelled of wet earth. I left it a night on the grass and it did not move; I left it on moss, and a sprout came out.", "It wants what a bird wants: a soft green bed. Common grass is not one."]),
               story=(["Sobre el musgo se puso a mecerse, y a los seis minutos salió una cría con hojas en la cabeza.", "Con las hojas, cuidado: las de un árbol que has talado se secan, y el huevo acaba en el suelo."],
                      ["On the moss it began to rock, and after six minutes out came a hatchling with leaves on its head.", "Be careful with leaves: those of a tree that you have felled wither, and the egg ends on the ground."]),
               facts=([("Dónde", "sobre musgo, una capa de musgo, una azalea u hojas que hayas puesto tú."), ("Cuánto", "seis minutos con alguien cerca, también bajo techo."), ("Se para", "si el musgo o las hojas faltan."), ("No le sirven", "la hierba, la tierra ni el heno.")],
                      [("Where", "on moss, a moss carpet, an azalea, or leaves that you have placed."), ("How long", "six minutes with somebody near, under a roof too."), ("It stops", "if the moss or the leaves are gone."), ("Does not work", "grass, dirt or hay.")])),
    earth=dict(colors=("de terracota, granito, geoda y malaquita", "terracotta, granite, geode and malachite"),
               feel=(["Pesaba como una piedra, y durante días creí que lo era. Hasta que lo dejé sobre un bloque de arcilla y se acomodó.", "La piedra del camino no le dice nada. Quiere tierra de la buena: barro, arcilla, lo que hay en una geoda."],
                     ["It weighed like a stone, and for days I thought it was one. Until I left it on a block of clay and it made itself comfortable.", "The stone of the road means nothing to it. It wants good earth: mud, clay, what is inside a geode."]),
               story=(["Se meció despacio, como se mueven las montañas.", "Seis minutos más tarde se abrió con el ruido de una piedra al partirse, y asomaron dos cuernos muy pequeños."],
                      ["It rocked slowly, the way that mountains move.", "Six minutes later it opened with the noise of a stone that splits, and two very small horns looked out."]),
               facts=([("Dónde", "sobre barro, adobe, arcilla, terracota de cualquier color, calcita, caliza o amatista."), ("Cuánto", "seis minutos con alguien cerca, también bajo techo."), ("Se para", "si le quitas el bloque de debajo."), ("No le sirven", "la piedra, la tierra, la arena ni la grava.")],
                      [("Where", "on mud, packed mud, clay, terracotta of any colour, calcite, dripstone or amethyst."), ("How long", "six minutes with somebody near, under a roof too."), ("It stops", "if the block under it is taken away."), ("Does not work", "stone, dirt, sand or gravel.")])),
    wind=dict(colors=("de cirros, del ocaso, del céfiro y de tempestad", "cirrus, dusk, zephyr and tempest"),
              feel=(["No pesaba nada. En casa no hacía más que rodar hacia la ventana.", "Lo saqué fuera y se calmó, pero el suelo le parecía duro. Con una bala de heno debajo dejó de quejarse."],
                    ["It weighed nothing. In the house it did nothing but roll towards the window.", "I took it outside and it calmed down, but it found the ground hard. With a hay bale under it, it stopped complaining."]),
              story=(["Se meció con cada racha, y yo temiendo que echara a volar.", "A los seis minutos fue la cría la que lo intentó. Se cayó de la bala y me miró como si la culpa fuera mía."],
                     ["It rocked with every gust, and I was afraid that it would fly away.", "After six minutes it was the hatchling that tried. It fell off the bale and looked at me as if it were my fault."]),
              facts=([("Dónde", "sobre un bloque de lana de cualquier color o una bala de heno, con el cielo encima. Bajo un cristal también vale."), ("Cuánto", "seis minutos con alguien cerca, llueva o no."), ("Se para", "si le pones un techo."), ("No le sirve", "una alfombra: tiene que ser el bloque de lana.")],
                     [("Where", "on a block of wool of any colour or a hay bale, with the sky over it. Under glass it works too."), ("How long", "six minutes with somebody near, rain or not."), ("It stops", "if you put a roof over it."), ("Does not work", "a carpet: it has to be the block of wool.")])),
    arcane=dict(colors=("de medianoche, luz estelar, astral y nebulosa", "midnight, starlight, astral and nebula"),
                feel=(["Zumbaba bajito, y los libros se abrían solos a su paso.", "Lo que le falta a este huevo es magia. La encontré en dos sitios: en una mesa de encantamientos y en el corazón de una geoda."],
                      ["It hummed softly, and books opened by themselves as it went by.", "What this egg lacks is magic. I found some in two places: on an enchanting table and in the heart of a geode."]),
                story=(["Unas estrellas se pusieron a girar a su alrededor: es la señal de que está a gusto. A los seis minutos se abrió.", "En una mesa hay que ponerlo agachado y en lo alto; si no, lo que se abre es la mesa."],
                       ["Some stars began to turn around it: that is the sign that it is comfortable. After six minutes it opened.", "On a table one has to sneak and place it on the top; if not, what opens is the table."]),
                facts=([("Dónde", "sobre una mesa de encantamientos o de hechicería, o con cuatro amatistas alrededor o debajo."), ("Cuánto", "seis minutos con alguien cerca, también bajo techo."), ("Se para", "si le quitas la mesa o una amatista."), ("No le sirven", "tres amatistas ni una estantería.")],
                       [("Where", "on an enchanting table or a sorcery table, or with four amethysts around or under it."), ("How long", "six minutes with somebody near, under a roof too."), ("It stops", "if the table or one amethyst is taken away."), ("Does not work", "three amethysts, or a bookshelf.")])))
WORKS = dict(fire=["minecraft:netherrack", "flame", "minecraft:lava_bucket"], ice=["minecraft:water_bucket"], lightning=["rain"], water=["minecraft:water_bucket"],
             plant=["minecraft:moss_block", "minecraft:pale_moss_block", "minecraft:moss_carpet", "minecraft:azalea", "minecraft:flowering_azalea", "minecraft:oak_leaves,minecraft:birch_leaves,minecraft:cherry_leaves,minecraft:mangrove_leaves"],
             earth=["minecraft:mud", "minecraft:packed_mud", "minecraft:clay", "minecraft:terracotta,minecraft:red_terracotta,minecraft:yellow_terracotta,minecraft:light_blue_terracotta", "minecraft:calcite", "minecraft:dripstone_block", "minecraft:amethyst_block"],
             wind=["minecraft:white_wool,minecraft:orange_wool,minecraft:light_blue_wool,minecraft:lime_wool,minecraft:black_wool", "minecraft:hay_block"],
             arcane=["minecraft:enchanting_table", "dragon_grimoires:sorcery_table", "minecraft:amethyst_block", "minecraft:budding_amethyst", "minecraft:amethyst_cluster", "minecraft:large_amethyst_bud"])
OLD_EGGS = dict(fire=(118, None), ice=(366, None), lightning=(479, None))  # the row of their four eggs in the old sheet
OLD_NEST = dict(fire=(157, 69, 99, 67), ice=(157, 0, 106, 68), lightning=(264, 0, 62, 95))


def mound(blocks, x, y):
    """Three blocks in a corner, seen from above, and one before them: the egg lies in the middle. They are the pictures of the game."""
    k = 32
    return [item(b, x + dx - k / 2, y + dy, k) for b, (dx, dy) in zip(blocks, ((0, 0), (-15, 7.5), (15, 7.5), (0, 15)))]


NEST = dict(plant=["minecraft:moss_block"] * 4, earth=["minecraft:mud", "minecraft:terracotta", "minecraft:amethyst_block", "minecraft:clay"],
            wind=["minecraft:white_wool", "minecraft:hay_block", "minecraft:light_blue_wool", "minecraft:white_wool"])
NEST_EGG = dict(plant="blossom", earth="malachite", wind="cirrus", arcane="nebula")


def nest(kind, y):
    mid = RIGHT + 83
    if kind in OLD_NEST:
        u, v, w, h = OLD_NEST[kind]
        return [f"<image><drawings_2.png {round(mid - w / 2)} {round(y)} {u} {v} {w} {h} 1>"]
    s = sheet(f"drawings_{kind}dragon")
    if kind == "water":
        return [s.draw("nest", mid, y, True)]
    if kind == "arcane":
        return [item("minecraft:enchanting_table", mid - 24, y + 22, 48), s.draw("egg_nebula", mid, y + 1, True), s.draw("nest", mid, y, True)]
    return mound(NEST[kind], mid, y + 14) + [s.draw("egg_" + NEST_EGG[kind], mid, y + 3, True), s.draw("nest", mid, y, True)]


def egg_story(kind):
    e = EGGS[kind]
    who = NAMES[kind][0].lower()

    def found(n):
        if kind == "arcane":
            left = [("Nadie ha visto un nido de dragones arcanos, porque no los hay. El padre de todos ellos es el dragón del End.", "Nobody has seen a nest of arcane dragons, because there is none. The father of them all is the dragon of the End.")[n],
                    Gap("eggs", 4), ("Cada vez que cae, cada uno de los que estaban en su isla recibe un huevo, y también los que murieron en la pelea. Los hay " + e["colors"][0] + ".", "Each time that he falls, everyone who was on his island gets an egg, and so do those who died in the fight. There are " + e["colors"][1] + " ones.")[n]]
        else:
            left = [(f"Vencida la dragona de {who} más vieja que he encontrado, vi lo que había estado guardando: un huevo cubierto de escamas.", f"After beating the oldest mother of {kind} that I have found, I saw what she had been guarding: an egg covered with scales.")[n],
                    Gap("eggs", 4), ("Los hay " + e["colors"][0] + ". Solo las hembras de 75 días o más, las que duermen en cuevas, llevan uno, y sale junto con el corazón.", "There are " + e["colors"][1] + " ones. Only females of 75 days or more, those who sleep in caves, carry one, and it comes out with the heart.")[n]]

        def art(at):
            y = at["eggs"] - 2
            lies = nest(kind, at["nest"] - 1)
            if kind in OLD_EGGS:
                return lies + [f"<image><drawings_0.png {round(LEFT + 14 + i * 38)} {round(y)} {303 + 24 * i} {OLD_EGGS[kind][0]} 24 33 1>" for i in range(4)]
            return lies + [sheet(f"drawings_{kind}dragon").draw("egg_" + c, LEFT + 14 + i * 38, y) for i, c in enumerate(SKINS[kind])]
        return left, e["feel"][n] + [Gap("nest", {"lightning": 10, "arcane": 8, "fire": 8}.get(kind, 7)), e["story"][n][0]], art

    def hatched(n):
        after = ("Lo que come y cómo crece está en «Huevos y crías».", "What it eats and how it grows is told in \"Eggs and Hatchlings\".")[n]
        return ([e["story"][n][1], Gap("young", 8), after], [f"**{a}{'' if a.endswith(':') else ':'}** {b}" for a, b in e["facts"][n]],
                lambda at: [sheet("drawings_hatchlings").draw(kind, LEFT + 83, at["young"] - 2, True), link(LEFT - 2, at["young"] + 74, 168, 22, "dragoneggs"),
                            words(("§lTodo lo que vale", "§lAll that works")[n], RIGHT, 163, COLORS[kind]),
                            *(sheet("drawings_signs").draw(i, RIGHT + 1 + k * 24, 176) if i in ("rain", "flame") else item(i, RIGHT + k * 24, 174, 20) for k, i in enumerate(WORKS[kind]))])
    page(kind + "dragonegg", 0, found)
    page(kind + "dragonegg", 1, hatched)


for kind in KINDS:
    egg_story(kind)

# ---- the new dragons

DRAGONS = dict(
    water=dict(
        intro=("El mar tiene dueño. Pasó bajo mi barca, más largo que ella, y no hizo ni espuma.", "The sea has an owner. It went by under my boat, longer than the boat, and did not even make foam."),
        looks=("Una vela de espinas le recorre el lomo y otra se le abre en la cara, como un abanico.", "A sail of spines runs along its back, and another opens around its face like a fan."),
        home=(["**Dónde vive.** En los océanos sin hielo. Los jóvenes anidan en el fondo, en un corro de coral bajo unas costillas enormes.", "Las madres duermen en lo más hondo, dentro de una gran caja de prismarina cerrada y llena de agua. Tiene ventanas redondas de cristal: se la puede ver antes de entrar.", "Dentro suben columnas de burbujas. Ahí se respira.", "**Cómo es.** Nada mejor que vuela, respira bajo el agua y en ella se le cierran las heridas."],
              ["**Where it lives.** In oceans without ice. The young ones nest on the sea floor, in a ring of coral under some huge ribs.", "The mothers sleep on the deepest bottom, inside a great closed box of prismarine full of water. It has round windows of glass: one can see her before going in.", "Columns of bubbles rise inside. There one can breathe.", "**What it is like.** It swims better than it flies, breathes under water, and there its wounds close."]),
        breath=("**Su aliento** es un chorro a presión. Empuja, apaga el fuego, hace piedra de la lava y deja empapado: al empapado, el hielo y el rayo le hacen un 25 % más.", "**Its breath** is a jet under pressure. It pushes, puts out fire, turns lava into rock and soaks: whoever is soaked takes 25 % more from ice and lightning."),
        orb=("También escupe esferas de agua.", "It also spits balls of water."),
        trick=("**El remolino.** Desde los 50 días abre uno bajo su presa: la arrastra al centro y revienta. Sal nadando de lado.", "**The whirlpool.** From 50 days on it opens one under its prey: it drags in and then bursts. Swim out sideways."),
        flesh=("Su carne deja respirar bajo el agua medio minuto, y también empapa.", "Its flesh lets one breathe under water for half a minute, and also soaks."),
        blood=("empapan y levantan una ola", "soak and raise a wave"), set=("Respiras bajo el agua y nadas más rápido.", "You breathe under water and swim faster."),
        lily=("Su lirio, el de la marea, crece en playas, ríos y pantanos.", "Its lily, that of the tide, grows on beaches, by rivers and in swamps."),
        tomb=("un pozo en el mar, bajo un anillo de arcos", "a well in the sea, under a ring of arches")),
    plant=dict(
        intro=("Creí que era un árbol caído hasta que abrió un ojo. Donde se tumba, crece el bosque.", "I thought that it was a fallen tree, until it opened an eye. Where it lies down, the forest grows."),
        looks=("Lleva ramas en lugar de cuernos, hojas por crin y una flor en la punta de la cola.", "It has branches for horns, leaves for a mane and a flower at the end of its tail."),
        home=(["**Dónde vive.** En junglas y bosques, menos en los de abedules. Los jóvenes anidan entre flores altas como árboles.", "Las madres duermen dentro de un árbol hueco enorme, que asoma sobre todos los demás. Se ve desde muy lejos.", "**Cómo es.** El sol lo cura: de día y a cielo abierto se recupera solo. Si puedes elegir, de noche o bajo su propio árbol."],
              ["**Where it lives.** In jungles and forests, except those of birches. The young ones nest among flowers as tall as trees.", "The mothers sleep inside a huge hollow tree that stands over all the others. One sees it from very far.", "**What it is like.** The sun heals it: by day and under the open sky it recovers by itself. If you can choose, go at night or under its own tree."]),
        breath=("**Su aliento** es un vendaval de hojas y polen. Envenena y enraíza: casi no te deja andar, y el fuego y el hielo te hacen un 25 % más.", "**Its breath** is a gale of leaves and pollen. It poisons and roots: you can hardly walk, and fire and ice hurt you 25 % more."),
        orb=("Sus semillas estallan en zarzas.", "Its seeds burst into thorns."),
        trick=("**Las zarzas.** Desde los 25 días las hace brotar del suelo, en fila hacia ti o en un anillo que se cierra. La tierra se mueve un instante antes: apártate.", "**The thorns.** From 25 days on it makes them grow out of the ground, in a row towards you or in a ring that closes. The earth stirs a moment before: get away."),
        flesh=("Su carne regenera la vida unos segundos, pero también enraíza.", "Its flesh heals for some seconds, but it also roots."),
        blood=("enraízan y hacen brotar zarzas", "root and make thorns grow"), set=("Te curas poco a poco, y ni el veneno ni las raíces te afectan.", "You heal little by little, and neither poison nor roots touch you."),
        lily=("Su lirio, el de zarza, crece en junglas, bosques oscuros y florales y cuevas frondosas.", "Its lily, that of brambles, grows in jungles, dark and flower forests and lush caves."),
        tomb=("un túmulo con un árbol encima", "a mound with a tree on top")),
    earth=dict(
        intro=("La montaña respiraba. Tardé en entender que no era la montaña.", "The mountain was breathing. It took me a while to understand that it was not the mountain."),
        looks=("Cuernos de carnero, placas de roca, gemas en el lomo y una maza de cristal en la cola.", "Horns of a ram, plates of rock, gems on its back and a mace of crystal on its tail."),
        home=(["**Dónde vive.** En las tierras baldías, las cumbres rocosas y las taigas sin nieve. Los jóvenes, en un cráter rodeado de colmillos de roca.", "Las madres duermen en una montaña hueca, con una geoda gigante dentro. En las tierras baldías el monte toma sus franjas de colores.", "**Cómo es.** Bajo techo se cura solo, así que mejor pelear fuera. A media vida se cubre de piedra unos segundos: espera a que se le caiga."],
              ["**Where it lives.** In badlands, stony peaks and taigas without snow. The young ones, in a crater with fangs of rock around it.", "The mothers sleep in a hollow mountain with a giant geode inside. In the badlands it takes their coloured stripes.", "**What it is like.** Under a roof it heals by itself, so it is better to fight outside. At half of its life it covers itself with stone for some seconds: wait until it falls off."]),
        breath=("**Su aliento** es una tormenta de arena y piedras. Frena y agrieta la armadura: así protege menos, y el agua y la planta te hacen un 25 % más.", "**Its breath** is a storm of sand and stones. It slows and cracks armour: it protects less, and water and plant hurt you 25 % more."),
        orb=("Y lanza peñascos enteros.", "And it throws whole boulders."),
        trick=("**Púas y temblores.** Hace salir púas del suelo, y si te acercas pisa fuerte y la tierra ondula a su alrededor. La onda solo hiere a quien la pisa: salta.", "**Spikes and quakes.** It calls spikes out of the ground, and if you come near it stomps and the earth rolls around it. The wave only hurts those who stand on it: jump."),
        flesh=("Su carne te hace duro como una piedra, y casi igual de lento.", "Its flesh makes you as hard as a stone, and almost as slow."),
        blood=("agrietan la armadura y sacuden el suelo", "crack armour and shake the ground"), set=("Picas más rápido, las caídas hacen la mitad y nada agrieta tu armadura.", "You dig faster, falls do half, and nothing cracks your armour."),
        lily=("Su lirio, el de piedra, crece en tierras baldías y cumbres rocosas.", "Its lily, that of stone, grows in badlands and on stony peaks."),
        tomb=("un foso con un edificio dentro", "a pit with a building in it")),
    wind=dict(
        intro=("Primero vi la isla, colgada en el aire. Después vi de quién era.", "First I saw the island that hung in the air. Then I saw whose it was."),
        looks=("Tiene plumas en vez de piel en las alas, una cresta que se eriza y largas cintas en la cola.", "It has feathers instead of skin on its wings, a crest that bristles and long ribbons on its tail."),
        home=(["**Dónde vive.** En prados, cerezales, abedulares y colinas ventosas. Los jóvenes, en un nido de paja y lana, bajo arcos de roca blanca.", "Las madres, en una isla que flota sobre el terreno, con cerezos y nubes. Se sube por una espiral de islotes: lleva algo que frene la caída.", "**Cómo es.** El más rápido de todos en el aire, y mientras vuela se cura. A media vida se envuelve en viento y desvía las flechas unos diez segundos."],
              ["**Where it lives.** In meadows, cherry groves, birch forests and windswept hills. The young ones, in a nest of straw and wool, under arches of white rock.", "The mothers, on an island that floats over the land, with cherry trees and clouds. One climbs up a spiral of small islands: bring something against falls.", "**What it is like.** The fastest of all in the air, and while it flies it heals. At half of its life it wraps itself in wind and turns arrows aside for some ten seconds."]),
        breath=("**Su aliento** es un vendaval que te arrastra y te deja a la deriva: flotas, pegas flojo, y el rayo y la tierra te hacen un 25 % más.", "**Its breath** is a gale that drags you away and leaves you adrift: you float, hit weakly, and lightning and earth hurt you 25 % more."),
        orb=("Sus bolas de tormenta levantan del suelo.", "Its balls of storm lift one off the ground."),
        trick=("**Tornados.** Suelta uno, dos o tres, que van detrás de ti. Y si te acercas, un golpe de alas te manda lejos: no pelees al borde de nada.", "**Tornadoes.** It lets go one, two or three that come after you. And if you come near, one beat of its wings sends you far: do not fight at the edge of anything."),
        flesh=("Su carne da velocidad y te hace caer como una pluma.", "Its flesh gives speed and lets you fall like a feather."),
        blood=("dejan a la deriva y lanzan por los aires", "leave adrift and throw into the air"), set=("Saltas más alto, las caídas no te hacen daño y nada te deja a la deriva.", "You jump higher, falls do not hurt you and nothing leaves you adrift."),
        lily=("Su lirio, el de la brisa, crece en prados, cerezales y colinas ventosas.", "Its lily, that of the breeze, grows in meadows, cherry groves and windswept hills."),
        tomb=("una sala blanca sobre arcos", "a white hall on arches")),
    arcane=dict(
        intro=("Hay un octavo elemento del que casi nadie habla: el arcano, la magia sin mezcla.", "There is an eighth element that hardly anybody speaks about: the arcane, pure magic."),
        looks=("Lleva runas en la piel, y se encienden cuando usa su magia.", "It has runes on its skin, and they light up when it uses its magic."),
        home=(["**Dónde vive.** Salvaje, en ninguna parte. Todos vienen del dragón del End, el padre de la estirpe, y solo se ven los que alguien ha criado.", "**Cómo es.** De noche al raso y en el End se cura solo. A media vida se envuelve en runas que paran la mitad de los golpes.", "**Con un mago.** A quien lo monta le da maná, de 1,8 a 5 por segundo según su edad; a los que están cerca, la mitad. Su aliento crece con el poder arcano del jinete, hasta un 50 % más."],
              ["**Where it lives.** In the wild, nowhere. All of them come from the dragon of the End, the father of the line, and one only sees those that somebody has raised.", "**What it is like.** At night under the open sky, and in the End, it heals by itself. At half of its life it wraps itself in runes that stop half of each blow.", "**With a mage.** It gives mana to its rider, from 1.8 to 5 each second depending on its age, and half of that to those near. Its breath grows with the arcane power of the rider, up to 50 % more."]),
        breath=("**Su aliento** es un rayo recto de luz. Hiere a todo el que cruza, atraviesa la mitad de los encantamientos y rompe la protección de quien toca.", "**Its breath** is a straight beam of light. It hurts everyone in its way, goes through half of the enchantments and breaks the wards of those it touches."),
        orb=("Su esfera se pliega en una singularidad.", "Its charge folds into a singularity."),
        trick=("**Singularidades y estrellas.** Las singularidades arrastran a los enemigos y estallan sin romper un solo bloque; las estrellas los persiguen. Las tuyas no tocan a amigos, vecinos ni ganado.", "**Singularities and stars.** Singularities drag enemies in and burst without breaking a single block; stars chase them. Yours do not touch friends, villagers or cattle."),
        flesh=("Su carne da 60 de maná, visión nocturna y un par de segundos en el aire.", "Its flesh gives 60 mana, night vision and a couple of seconds in the air."),
        blood=("rompen protecciones y abren una singularidad", "break wards and open a singularity"), set=("El maná paga un quinto del daño, los hechizos cuestan un 15 % menos y nada rompe tu protección.", "Mana pays a fifth of the damage, spells cost 15 % less and nothing breaks your wards."),
        lily=("Su lirio, el de las estrellas, crece en las islas del End; se hace también con otro lirio de dragón, amatista y una perla de ender.", "Its lily, that of the stars, grows on the islands of the End; one also makes it of another dragon lily, amethyst and an ender pearl."),
        tomb=("una esfera negra en las islas del End", "a black sphere on the islands of the End")),
)
BEATS = dict(fire=("ice", "plant"), water=("fire", "earth"), ice=("water", "plant"), lightning=("water", "wind"), plant=("earth", "lightning"), earth=("lightning", "wind"), wind=("fire", "ice"), arcane=())
FEARS = {k: tuple(o for o in KINDS if k in BEATS[o]) for k in KINDS}
THE = dict(fire=("al fuego", "fire"), ice=("al hielo", "ice"), lightning=("al rayo", "lightning"), water=("al agua", "water"), plant=("a la planta", "plant"), earth=("a la tierra", "earth"), wind=("al viento", "wind"))


def wheel(kind, n):
    if kind == "arcane":
        return ("**En la rueda** está en el centro: no vence a nadie y nadie lo vence.", "**On the wheel** it stands in the middle: it beats nobody and nobody beats it.")[n]
    a, b = [THE[k][n] for k in BEATS[kind]]
    c, d = [THE[k][n] for k in FEARS[kind]]
    return (f"**Vence** {a} y {b}. **Teme** {c} y {d}.", f"**It beats** {a} and {b}. **It fears** {c} and {d}.")[n]


def spoils(kind, n, y, x=RIGHT):
    """What a body leaves, and what is made of it, as pictures."""
    c = SKINS[kind]
    every = lambda s: ",".join(s % k for k in c)
    return row([every("dragonscales_%s"), "dragonbone", f"{kind}_dragon_blood", f"{kind}_dragon_heart", f"{kind}_dragon_flesh", f"dragon_skull_{kind}", LILY[kind], STEW[kind], f"summoning_crystal_{kind}"], x, y) \
        + row([*(every(f"armor_%s_{p}") for p in ("helmet", "chestplate", "leggings", "boots")), f"dragonbone_sword_{kind}", f"dragonsteel_{kind}_ingot", f"dragonsteel_{kind}_sword", f"dragonforge_{kind}_core", f"dragonforge_{kind}_brick"], x, y + 19)


def dragon(kind):
    d, name = DRAGONS[kind], f"{kind}dragon"
    s = lambda: sheet(f"drawings_{name}")

    def first(n):
        tall = -(-(s().size("big")[1] - 4) // 9.45)
        return [d["intro"][n], Gap("big", int(tall)), d["looks"][n]], d["home"][n], lambda at: [s().draw("big", LEFT + 83, at["big"] - 6, True)]

    def colors(n):
        def art(at):
            out = []
            for i, c in enumerate(SKINS[kind]):
                x, y, tall = (LEFT if i < 2 else RIGHT) + 82, (25 if i < 2 else 33) + (i % 2) * 90, s().size(c)[1]
                out += [s().draw(c, x, y + (78 - tall) / 2, True), words(COLOR_NAMES[c][n], x, y + 79, "6B5636", 0.5)]
            return out
        return [], [("El color no cambia su fuerza. Los machos tienen las alas moteadas.", "All four are equally strong. Males have mottled wings.")[n]], art

    def fights(n):
        tall = int(-(-(s().size("breath")[1] + 2) // 9.45))
        orb = Gap("orb", 3)
        return ([Gap("breath", tall), d["breath"][n], Tight(d["orb"][n]), orb],
                [Gap("trick", 6), d["trick"][n], ("**Antes de cada aliento** se le hincha el pecho un segundo. Es el momento de apartarse.", "**Before every breath** its chest swells for a second. That is the moment to get away.")[n], wheel(kind, n)],
                lambda at: [s().draw("breath", LEFT + 1, at["breath"] - 2), s().draw("orb", LEFT + 83, at["orb"] - 1, True), s().draw("trick", RIGHT + 82, at["trick"] - 2, True)])

    def leaves(n):
        left = [("**Lo que queda.** Un cuerpo da escamas, huesos, carne, un corazón y el cráneo, con la mano vacía. La sangre se saca con frascos, antes de llegar al corazón.", "**What is left.** A body gives scales, bones, flesh, a heart and the skull to an empty hand. The blood is taken with bottles, before one gets to the heart.")[n],
                d["flesh"][n],
                (f"**Con su sangre,** las armas de hueso {d['blood'][0]}.", f"**With its blood,** weapons of bone {d['blood'][1]}.")[n], d["lily"][n]]
        if kind == "arcane":
            left = [("**El padre.** El dragón del End es uno de ellos, el más viejo. Cuando muere cae sobre su isla, y su cuerpo se puede aprovechar como el de cualquiera.", "**The father.** The dragon of the End is one of them, the oldest. When he dies he falls on his island, and his body can be harvested like any other.")[n],
                    ("**A cada uno** de los que lucharon le tocan además un huevo, 12 escamas, 8 frascos de sangre y un corazón.", "**Each one** who fought also gets an egg, 12 scales, 8 bottles of blood and a heart.")[n],
                    d["flesh"][n], d["lily"][n]]
        right = [("**Cuatro piezas** de su armadura dan un 25 % más de daño con su elemento, la mitad del que recibes de él, y además:", "**Four pieces** of its armour give 25 % more damage with its element, half of what you take from it, and also:")[n].replace("además:", "además: " + d["set"][0].lower() if n == 0 else "").replace("and also:", "and also: " + d["set"][1][0].lower() + d["set"][1][1:] if n == 1 else ""),
                 ("**Su forja** pide ladrillos de sus escamas y su propio aliento. Con hierro y su sangre da acero dracónico.", "**Its forge** asks for bricks of its scales and for its own breath. Out of iron and its blood comes dragonsteel.")[n],
                 (f"**Su mausoleo** es {d['tomb'][0]}.", f"**Its mausoleum** is {d['tomb'][1]}.")[n]]
        return left, right, lambda at: spoils(kind, n, 16), 5
    for i, f in enumerate((first, colors, fights, leaves)):
        page(name, i, f)


for kind in NEW:
    dragon(kind)

# ---- one more page for the first three

OLD = dict(
    fire=dict(home=(["**Dónde viven.** En desiertos, playas, costas rocosas y llanuras. Los nidos de los jóvenes están a la vista, sobre un corro de tierra calcinada.", "Las cuevas, no: están muy hondas, donde empieza la pizarra profunda, y por fuera nada las delata. La mitad las guarda un macho, y esos no tienen huevo."],
                    ["**Where they live.** In deserts, on beaches, rocky shores and plains. The nests of the young ones are in plain sight, on a ring of charred earth.", "The caves are not: they lie very deep, where deepslate begins, and nothing gives them away. A male guards half of them, and those have no egg."]),
              flesh=("Su carne prende fuego a quien la come.", "Its flesh sets fire to whoever eats it."), blood=("prenden fuego al enemigo", "set enemies on fire"),
              set=("el fuego no te quema y la lava hace la mitad.", "fire does not burn you and lava does half."), tomb=("un monte negro que humea", "a black mountain that smokes"),
              lily=("Su lirio crece en el desierto.", "Its lily grows in the desert.")),
    ice=dict(home=(["**Dónde viven.** En todo lo helado: llanuras, playas, ríos, taigas, montañas y mares. Los nidos de los jóvenes están a la vista, sobre un corro de tierra helada.", "Las cuevas, no: están muy hondas, donde empieza la pizarra profunda, y por fuera nada las delata. La mitad las guarda un macho, y esos no tienen huevo.", "Come también pescado, y nada bien."],
                   ["**Where they live.** In all that is frozen: plains, beaches, rivers, taigas, mountains and seas. The nests of the young ones are in plain sight, on a ring of frozen earth.", "The caves are not: they lie very deep, where deepslate begins, and nothing gives them away. A male guards half of them, and those have no egg.", "It also eats fish, and swims well."]),
             flesh=("Su carne te deja casi parado.", "Its flesh brings you almost to a halt."), blood=("congelan al enemigo", "freeze enemies"),
             set=("nada te congela ni te frena.", "nothing freezes you or slows you down."), tomb=("el de los Terrores, bajo la nieve", "that of the Dread, under the snow"),
             lily=("Su lirio crece en tierras nevadas.", "Its lily grows in snowy lands.")),
    lightning=dict(home=(["**Dónde viven.** En sabanas, llanuras de girasoles, pantanos y manglares. Los nidos de los jóvenes están a la vista, sobre un corro de tierra agrietada.", "Las cuevas, no: están muy hondas, donde empieza la pizarra profunda, y por fuera nada las delata. La mitad las guarda un macho, y esos no tienen huevo.", "Duermen de día. Si quieres que dos de los tuyos críen, dales de comer de noche."],
                         ["**Where they live.** In savannas, sunflower plains, swamps and mangrove swamps. The nests of the young ones are in plain sight, on a ring of crackled earth.", "The caves are not: they lie very deep, where deepslate begins, and nothing gives them away. A male guards half of them, and those have no egg.", "They sleep by day. If two of yours are to have young, feed them at night."]),
                   flesh=("Su carne da una buena sacudida.", "Its flesh gives a good shock."), blood=("hacen caer un rayo", "call down a bolt"),
                   set=("corres más, y los rayos no te hacen daño.", "you run faster, and bolts do not hurt you."), tomb=("una cúpula de cobre entre obeliscos", "a dome of copper among obelisks"),
                   lily=("Su lirio crece en la sabana.", "Its lily grows in the savanna.")))


def more(kind):
    d = OLD[kind]
    page(f"{kind}dragon", 6 if kind == "lightning" else 5, lambda n: (
        d["home"][n] + [wheel(kind, n)],
        [(f"**Con su sangre,** las armas de hueso {d['blood'][0]}. {d['flesh'][0]} {d['lily'][0]}", f"**With its blood,** weapons of bone {d['blood'][1]}. {d['flesh'][1]} {d['lily'][1]}")[n],
         ("**Cuatro piezas** de su armadura dan un 25 % más de daño con su elemento, la mitad del que recibes de él, y además " + d["set"][0], "**Four pieces** of its armour give 25 % more damage with its element, half of what you take from it, and also " + d["set"][1])[n],
         (f"**Su mausoleo** es {d['tomb'][0]}.", f"**Its mausoleum** is {d['tomb'][1]}.")[n]],
        lambda at: spoils(kind, n, 16), 5))


for kind in KINDS[:3]:
    more(kind)

# ---- the wheel, and what the armours do

SETS = dict(fire=("El fuego no te quema y la lava hace la mitad.", "Fire does not burn you and lava does half."), ice=("Nada te congela ni te frena.", "Nothing freezes you or slows you down."), lightning=("Corres más rápido y los rayos no te hacen daño.", "You run faster and bolts do not hurt you."),
            **{k: DRAGONS[k]["set"] for k in NEW})


def beats(n):
    signs, art = sheet("drawings_signs"), []
    for i, k in enumerate(KINDS[:7]):
        y = 62 + i * 20
        art += [item(f"{k}_dragon_blood", LEFT, y), words("§l" + NAMES[k][n], LEFT + 20, y + 5, COLORS[k]), signs.draw("arrow", LEFT + 72, y + 4)]
        for j, o in enumerate(BEATS[k]):
            art += [item(f"{o}_dragon_blood", LEFT + 92 + j * 36, y)]
    return ([("Cada elemento vence a otros dos, y otros dos lo vencen a él. Es así para dragones, armas, hechizos y criaturas.", "Every element beats two others, and two others beat it. So it is for dragons, weapons, spells and creatures.")[n]],
            [("**Quien vence** hace la mitad más de daño, y saltan chispas. **Quien pierde** hace un tercio menos, y sale humo.", "**The winner** does half as much damage again, and sparks fly. **The loser** does a third less, and there is smoke.")[n],
             ("**Las armas con sangre** de un elemento hacen 8 de daño más a los dragones de los dos que vence.", "**Weapons with the blood** of an element do 8 more damage to dragons of the two that it beats.")[n],
             ("**El arcano** está en el centro: ni vence ni lo vencen. Sus armas hacen 3 de daño más a cualquier dragón.", "**The arcane** stands in the middle: it neither beats nor is beaten. Its weapons do 3 more damage to any dragon.")[n],
             ("**Un consejo.** Mira en qué tierra vive un dragón: ya sabes su elemento, y qué sangre llevar. Entre guarida y guarida hay siempre más de 250 bloques.", "**Some advice.** Look at the land where a dragon lives: that tells you its element, and which blood to bring. Lairs are always more than 250 blocks apart.")[n]], lambda at: art)


def sets(n):
    from pages import wrap
    art = []
    for i, k in enumerate(KINDS):
        x, y = (LEFT if i < 4 else RIGHT), (62 if i < 4 else 52) + (i % 4) * 38
        art += [item(",".join(f"armor_{c}_chestplate" for c in SKINS[k]), x - 1, y, 20), words("§l" + NAMES[k][n], x + 24, y - 1, COLORS[k])]
        art += [words(line, x + 24, y + 8.5 + j * 9) for j, line in enumerate(wrap(SETS[k][n], 150))]
    return ([("Cuatro piezas del mismo elemento dan un 25 % más de daño con él, la mitad del que recibes de él, y una ventaja propia.", "Four pieces of the same element give 25 % more damage with it, half of what you take from it, and an advantage of their own.")[n]],
            [("Valen las escamas de cualquiera de sus colores, el acero dracónico, o unas con otro.", "Scales of any of its colours will do, or dragonsteel, or some of each.")[n]], lambda at: art)


page("elements", 0, beats)
page("elements", 1, sets)

TOMBS = dict(
    ice=(("El más antiguo, bajo la nieve de las tierras heladas. Lo guardan los Terrores.", "The oldest, under the snow of the frozen lands. The Dread guard it.")),
    fire=(("Un monte negro que humea, en desiertos y llanuras. Diablillos de la forja, empusas, cubos de magma y gólems de escoria.", "A black mountain that smokes, in deserts and plains. Forge imps, empusas, magma cubes and slag golems.")),
    lightning=(("Una cúpula de cobre verde entre ocho obeliscos, en sabanas, girasoles y pantanos. Guardias de hueso, observadores y autómatas.", "A dome of green copper among eight obelisks, in savannas, sunflowers and swamps. Bone guards, watchers and automatons.")),
    water=(("Un pozo en el mar, bajo un anillo de arcos. Se baja por la pared, junto a una cascada. Ahogados y guardias abisales.", "A well in the sea, under a ring of arches. One climbs down the wall, by a waterfall. Drowned and abyssal guards.")),
    plant=(("Un túmulo con un árbol encima y una bodega entre las raíces, en junglas y bosques. Espinillos, sátiros e hijas de Aracne.", "A mound with a tree on top and a cellar among its roots, in jungles and forests. Thornlings, satyrs and daughters of Arachne.")),
    earth=(("Un foso, y dentro un edificio con el tejado a ras de suelo, en tierras baldías, cumbres y taigas. Momias y escorpiones.", "A pit with a building in it, its roof level with the ground, in badlands, peaks and taigas. Mummies and scorpions.")),
    wind=(("Una sala blanca sobre arcos: se sube por dentro de una torre. En prados y colinas. Arpías, hoplitas y einherjar.", "A white hall on arches: one goes up inside a tower. In meadows and hills. Harpies, hoplites and einherjar.")),
    arcane=(("Una esfera negra con dos anillos que nadie sujeta, en las islas exteriores del End. Sombras y acechadores del vacío.", "A black sphere with two rings that nobody holds, on the outer islands of the End. Shades and void stalkers.")))


def tombs(kinds):
    def make(n):
        from pages import wrap
        art = []
        for i, k in enumerate(kinds):
            x, y = (LEFT if i < 2 else RIGHT), (26 if i < 2 else 18) + (i % 2) * 92
            art += [item(f"dragonforge_{k}_brick", x, y, 20), words("§l" + NAMES[k][n], x + 25, y + 6, COLORS[k])]
            art += [words(line, x, y + 24 + j * 9.45) for j, line in enumerate(wrap(TOMBS[k][n], 172))]
        return [], [], lambda at: art
    return make


page("mausoleums", 0, lambda n: (
    [("Cada aliento enterró a los suyos a su manera. Hay ocho mausoleos, y en cada uno queda lo que se salvó de una forja de dragón de **su** elemento.", "Each breath buried its own in its own way. There are eight mausoleums, and in each of them lies what was saved of a dragon forge of **its** element.")[n], Gap("key", 3),
     ("**La reja** se abre con la llave del sepulturero, la misma para todos. La llevan, uno de cada diez, el lich de la nieve, los magos renegados, los nigromantes y los chamanes de las raíces.", "**The gate** opens with the Gravemaster's Key, the same for all. One in ten carries it among the liches of the snow, rogue mages, necromancers and root shamans.")[n]],
    [("**Quién la lleva** ronda de noche por esas tierras, tan de vez en cuando como el lich.", "**Those who carry it** walk those lands at night, as seldom as the lich does.")[n],
     ("**Dentro** hay dos pisos, 17 cofres con sangre, corazones y carne de su dragón, y siete ladrillos con una entrada de forja.", "**Inside** there are two floors, 17 chests with blood, hearts and flesh of their dragon, and seven bricks with a forge input.")[n],
     ("**También** hay 13 jaulas de las que salen los guardias, haya luz o no. Rómpelas cuanto antes.", "**There are** also 13 cages out of which the guards come, with light or without it. Break them as soon as you can.")[n],
     ("**Los muros** no se rompen a mano: hay que entrar por la puerta.", "**The walls** cannot be broken by hand: one has to go in through the door.")[n]],
    lambda at: [item("dread_key", LEFT + 70, at["key"] - 4, 28)]))
page("mausoleums", 1, tombs(("fire", "ice", "lightning", "water")))
page("mausoleums", 2, tombs(("plant", "earth", "wind", "arcane")))

# ---- raising them. BestiaryScreen draws the recipes of this chapter: the gaps are where they are

page("tameddragons", 0, lambda n: (
    [("Una cría reconoce a quien puso su huevo. Va por donde quiere, pero no se aleja mucho.", "A hatchling knows who placed its egg. It goes where it wants, but not very far.")[n],
     ("**Comer.** Carne cruda o asada: de la mano, del suelo o la que caza sola. Comer la cura. El hambre no la mata, pero la hace salir a buscar presas.", "**Eating.** Meat, raw or cooked: from the hand, from the ground or what it hunts. Eating heals it. Hunger does not kill it, but makes it go after prey.")[n],
     ("**Caricias.** Con un pincel, a cualquier edad. Desde los 50 días le suelta además alguna escama.", "**Strokes.** With a brush, at any age. From 50 days on it also loosens some scales.")[n]],
    [("Crece sola, un día cada veinte minutos que pasas cerca. Para no esperar media vida preparé comida de dragón, con huesos y carne de cualquier clase.", "It grows by itself, a day for every twenty minutes that you are near. Not to wait half a life I made dragon meal, out of bones and any meat.")[n],
     ("Cada una le suma un día y le cura. La nauseabunda, con patatas venenosas, la deja para siempre con la edad que tiene.", "Each one adds a day and heals. The sickly one, with poisonous potatoes, keeps it for ever at the age it has.")[n]],
    lambda at: []))
page("tameddragons", 1, lambda n: (
    [("**Mirarlo.** Agachado y con la mano vacía se abre su ficha: edad, vida, hambre, sexo y dueño. Ahí mismo se le pone la armadura.", "**Looking at it.** Sneak and click with an empty hand: age, health, hunger, gender and owner. There one also gives it its armour.")[n],
     ("**Mandarlo.** Con un cráneo de dragón y dos palos se hace un bastón de comando. Cada clic cambia la orden: a su aire, quieto o escoltarte.", "**Commanding it.** A dragon skull and two sticks make a command staff. Each click changes the order: wander, stay or escort you.")[n],
     ("Agachado, el bastón marca su hogar: ahí volverá a dormir.", "While sneaking, the staff marks its home: there it will go to sleep.")[n]],
    [("**Montarlo.** Desde los 50 días, clic con la mano vacía. {key.jump} para despegar y subir, {key.dragon_down} para bajar. Agáchate para desmontar.", "**Riding it.** From 50 days on, click with an empty hand. {key.jump} to take off and rise, {key.dragon_down} to go down. Sneak to get off.")[n],
     ("**Atacar.** {key.dragon_strike} muerde o golpea. {key.dragon_fireAttack}, sin soltar, echa su aliento.", "**Attacking.** {key.dragon_strike} bites or strikes. Hold {key.dragon_fireAttack} and it breathes.")[n]],
    lambda at: [], 9))
page("tameddragons", 2, lambda n: (
    [Tight(("Dos adultos del mismo elemento, macho y hembra, crían si les das a los dos el estofado de su lirio.", "Two adults of one element, male and female, have young if both eat the stew of their lily.")[n]), Gap("lilies", 7),
     ("Lleva el lirio, un cuenco y otra cosa: vara de blaze el de fuego, cristales de prismarina el de hielo y fruta chorus los demás.", "It takes the lily, a bowl and one more thing: a blaze rod for fire, prismarine crystals for ice, and chorus fruit for the others.")[n],
     ("Tienes medio minuto entre uno y otro, y han de estar despiertos: los de rayo duermen de día; los demás, de noche.", "You have half a minute between one and the other, and they must be awake: those of lightning sleep by day, the others at night.")[n]],
    [Tight(("Pone un huevo de cualquier color. En su nido no se abre: recógelo y ponlo en su sitio.", "She lays an egg of any colour. It does not hatch in her nest: take it to its place.")[n]), Gap("horn", 8),
     ("**El cuerno de dragón** guarda uno de los tuyos con un clic sobre él. Con otro en el suelo, ahí sale.", "**The dragon horn** keeps one of yours when you click on it. Click on the ground, and there it comes out.")[n]],
    lambda at: [], 6))
page("tameddragons", 3, lambda n: (
    [Tight(("También hay armaduras para ellos: de cobre, plata, hierro, oro, diamante y acero dracónico. Se hacen como las tuyas, pero con bloques.", "There is armour for them too: of copper, silver, iron, gold, diamond and dragonsteel. It is made like yours, but out of blocks.")[n]), Gap("armor", 5 if n == 0 else 6),
     ("**La flauta,** de hierro y hueso de dragón, baja al suelo al que esté volando.", "**The flute,** of iron and dragon bone, brings down one that is flying.")[n],
     ("También sirve con hipogrifos y anfípteros.", "It works with hippogryphs and amphitheres too.")[n]],
    [("**Si muere,** su cuerpo queda ahí y se puede aprovechar. Un cristal de invocación, hecho con sangre de su elemento, lo trae a tu lado desde cualquier parte del mismo mundo: úsalo antes.", "**If it dies,** its body stays and can be harvested. A summoning crystal, made with blood of its element, brings it to you from anywhere in the same world: use it before that.")[n]],
    lambda at: [], 9))

if __name__ == "__main__":
    if "pages" in sys.argv:
        remember()
    else:
        draw()
    for name, make in PAGES.items():
        said = []
        for n, lang in enumerate(LANGS):
            text, used = spread(*make(n)[:3], f"{lang}/{name}", *make(n)[3:])
            if n:
                text = re.sub(r"(\d) %", r"\1%", text)
            (BOOK / f"lang/bestiary/{lang}/{name}.txt").write_text(text, "utf8")
            said.append(f"{used[0]}/{used[1]}")
        print(name, *said)
    if TROUBLE:
        raise SystemExit("\n".join(TROUBLE))
