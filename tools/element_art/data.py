"""Texts, tags and world generation of the elements (what resources.py cannot copy). usage: data.py"""
import json
import re
from pathlib import Path

from resources import ROOT, OUT, TAMED_ONLY, rename
from sounds import SAID
import tombs

IAF, SF = ROOT / "iceandfire/src/main/resources", ROOT / "spartanfire/src"
ELEMENTS = {
    "water": dict(
        names=("Water", "Agua"), colors={"abyssal": ("Abyssal", "abisal"), "turquoise": ("Turquoise", "turquesa"), "coral": ("Coral", "coral"), "pearl": ("Pearl", "perla")},
        lily=("Tide Lily", "lirio de la marea"), cover=("Soaked", r"empapad\1"), of="de agua",
        sword=("Soaks targets and raises a wave", "Empapa al enemigo y levanta una ola"),
        deaths=(("%s was swept away by a dragon", "%s was swept away by %s", "La corriente de un dragón se llevó a %s", "%s fue arrastrado por la corriente de %s"),
                ("%s was crushed by the water of a dragon", "%s was crushed by the water of %s", "%s fue aplastado por el agua de un dragón", "%s fue aplastado por el agua de %s"),
                ("%s sank before a dragon", "%s sank before %s", "%s se hundió ante un dragón", "%s se hundió ante %s")),
        trait="tide", traits=(("Tide %s", "Marea %s"),
                              ("Soaks foes for 6 seconds and raises a wave that sweeps those nearby", "Empapa 6 segundos y levanta una ola que barre a los de alrededor"),
                              ("Soaks foes for 10 seconds and raises a great wave that sweeps those nearby", "Empapa 10 segundos y levanta una gran ola que barre a los de alrededor")),
        own={"effect.dragon_elements.soaked": ("Soaked", "Empapado"), "ability.dragon_elements.tide": ("Soaks targets, and a full strike raises a wave", "Empapa al enemigo, y un golpe cargado levanta una ola"),
             "entity.dragon_elements.water_dragon_charge": ("Water Dragon Charge", "Esfera de dragón de agua")},
        cave=["minecraft:deep_ocean", "minecraft:deep_lukewarm_ocean", "minecraft:deep_cold_ocean"],
        roost=["minecraft:ocean", "minecraft:lukewarm_ocean", "minecraft:cold_ocean", "minecraft:warm_ocean", "minecraft:deep_ocean", "minecraft:deep_lukewarm_ocean", "minecraft:deep_cold_ocean"], grows=["#minecraft:is_beach", "#minecraft:is_river", "minecraft:swamp", "minecraft:mangrove_swamp"],
        tags={"minecraft/tags/entity_type/can_breathe_under_water": ["iceandfire:water_dragon"]}),
    "plant": dict(
        names=("Plant", "Planta"), colors={"verdant": ("Verdant", "frondoso"), "blossom": ("Blossom", "florido"), "autumn": ("Autumn", "otoñal"), "fungal": ("Fungal", "fúngico")},
        lily=("Bramble Lily", "lirio de zarza"), cover=("Overgrown", r"cubiert\1 de maleza"), of="de planta",
        sword=("Roots targets and makes thorns grow", "Enraíza al enemigo y hace brotar zarzas"),
        deaths=(("%s was torn by the thorns of a dragon", "%s was torn by the thorns of %s", "Las espinas de un dragón desgarraron a %s", "%s fue desgarrado por las espinas de %s"),
                ("%s now feeds the garden of a dragon", "%s now feeds the garden of %s", "%s ahora abona el jardín de un dragón", "%s ahora abona el jardín de %s"),
                ("%s was buried in leaves by a dragon", "%s was buried in leaves by %s", "%s fue sepultado en hojas por un dragón", "%s fue sepultado en hojas por %s")),
        trait="bramble", traits=(("Bramble %s", "Zarza %s"),
                                 ("Roots foes for 3 seconds, grows thorns around them and heals half a heart", "Enraíza 3 segundos, hace brotar zarzas alrededor y te cura medio corazón"),
                                 ("Roots foes for 5 seconds, grows a thicket of thorns around them and heals a heart", "Enraíza 5 segundos, hace brotar un zarzal alrededor y te cura un corazón")),
        own={"effect.dragon_elements.rooted": ("Rooted", "Enraizado"), "ability.dragon_elements.bramble": ("Roots targets; a full strike grows thorns around them and heals you", "Enraíza al enemigo; un golpe cargado hace brotar zarzas a su alrededor y te cura"),
             "entity.dragon_elements.plant_dragon_charge": ("Plant Dragon Seed", "Semilla de dragón de planta"), "entity.dragon_elements.bramble": ("Bramble", "Zarza")},
        cave=["minecraft:jungle", "minecraft:sparse_jungle", "minecraft:bamboo_jungle", "minecraft:forest", "minecraft:flower_forest", "minecraft:dappled_forest", "minecraft:dark_forest", "minecraft:pale_garden"],
        roost=[], grows=["#minecraft:is_jungle", "minecraft:dark_forest", "minecraft:flower_forest", "minecraft:lush_caves"],
        tags={"dragon_elements/tags/block/plant_dragon_nest": ["#minecraft:leaves", "minecraft:moss_block", "minecraft:moss_carpet", "minecraft:pale_moss_block", "minecraft:azalea", "minecraft:flowering_azalea",
                                                               *(f"iceandfire:overgrown_{b}" for b in ("dirt", "grass", "stone", "cobblestone", "gravel", "dirt_path"))]}),
    "earth": dict(
        names=("Earth", "Tierra"), colors={"terracotta": ("Terracotta", "de terracota"), "granite": ("Granite", "de granito"), "geode": ("Geode", "de geoda"), "malachite": ("Malachite", "de malaquita")},
        lily=("Stone Lily", "lirio de piedra"), cover=("Petrified", r"petrificad\1"), of="de tierra",
        sword=("Cracks armor and shakes the ground", "Agrieta la armadura y hace temblar el suelo"),
        deaths=(("%s was buried under the rocks of a dragon", "%s was buried under the rocks of %s", "%s quedó sepultado bajo las rocas de un dragón", "%s quedó sepultado bajo las rocas de %s"),
                ("%s was ground to dust by a dragon", "%s was ground to dust by %s", "Un dragón hizo polvo a %s", "%s fue hecho polvo por %s"),
                ("%s felt the earth tremble before a dragon", "%s felt the earth tremble before %s", "%s sintió temblar la tierra ante un dragón", "%s sintió temblar la tierra ante %s")),
        trait="quake", traits=(("Quake %s", "Terremoto %s"),
                               ("Cracks the armor of foes for 6 seconds and shakes the ground around them; you harden for 3 seconds", "Agrieta la armadura 6 segundos y sacude el suelo alrededor; tú te endureces 3 segundos"),
                               ("Cracks the armor of foes for 10 seconds and shakes the ground far around them; you harden for 3 seconds", "Agrieta la armadura 10 segundos y sacude mucho suelo alrededor; tú te endureces 3 segundos")),
        own={"effect.dragon_elements.fractured": ("Fractured", "Fracturado"), "ability.dragon_elements.quake": ("Cracks armor; a full strike shakes the ground and hardens you", "Agrieta la armadura; un golpe cargado sacude el suelo y te endurece"),
             "entity.dragon_elements.earth_dragon_charge": ("Earth Dragon Boulder", "Roca de dragón de tierra"), "entity.dragon_elements.stone_spike": ("Stone Spike", "Púa de piedra"), "entity.dragon_elements.quake": ("Quake", "Terremoto")},
        cave=["#minecraft:is_badlands", "minecraft:stony_peaks", "minecraft:taiga", "minecraft:old_growth_pine_taiga", "minecraft:old_growth_spruce_taiga"],
        roost=[], grows=["#minecraft:is_badlands", "minecraft:stony_peaks"],
        tags={"dragon_elements/tags/block/earth_dragon_nest": ["minecraft:clay", "minecraft:mud", "minecraft:packed_mud", "#minecraft:terracotta", "minecraft:amethyst_block", "minecraft:budding_amethyst", "minecraft:dripstone_block", "minecraft:calcite",
                                                               *(f"iceandfire:petrified_{b}" for b in ("dirt", "grass", "stone", "cobblestone", "gravel", "dirt_path"))]}),
    "wind": dict(
        names=("Wind", "Viento"), colors={"cirrus": ("Cirrus", "de cirros"), "dusk": ("Dusk", "del ocaso"), "zephyr": ("Zephyr", "del céfiro"), "tempest": ("Tempest", "de tempestad")},
        lily=("Breeze Lily", "lirio de la brisa"), cover=("Windswept", r"barrid\1 por el viento"), of="de viento",
        sword=("Lifts targets off their feet and raises a whirlwind", "Levanta al enemigo del suelo y forma un torbellino"),
        deaths=(("%s was blown away by a dragon", "%s was blown away by %s", "El vendaval de un dragón se llevó a %s", "%s salió volando por culpa de %s"),
                ("%s was torn apart by the tornado of a dragon", "%s was torn apart by the tornado of %s", "%s fue destrozado por el tornado de un dragón", "%s fue destrozado por el tornado de %s"),
                ("%s lost against the wind of a dragon", "%s lost against the wind of %s", "%s no pudo contra el viento de un dragón", "%s no pudo contra el viento de %s")),
        trait="gale", traits=(("Gale %s", "Vendaval %s"),
                              ("Sets foes adrift for 5 seconds and throws them up in a whirlwind; you run faster for 3 seconds", "Deja a la deriva 5 segundos y lanza al aire en un torbellino; tú corres más 3 segundos"),
                              ("Sets foes adrift for 8 seconds and throws them up in a big whirlwind; you run faster for 3 seconds", "Deja a la deriva 8 segundos y lanza al aire en un gran torbellino; tú corres más 3 segundos")),
        own={"effect.dragon_elements.adrift": ("Adrift", "A la deriva"), "ability.dragon_elements.gale": ("Sets targets adrift; a full strike throws them up in a whirlwind and makes you faster", "Deja al enemigo a la deriva; un golpe cargado lo lanza al aire en un torbellino y te da velocidad"),
             "entity.dragon_elements.wind_dragon_charge": ("Wind Dragon Storm Ball", "Bola de tormenta de dragón de viento"), "entity.dragon_elements.tornado": ("Tornado", "Tornado")},
        cave=["minecraft:meadow", "minecraft:cherry_grove", "minecraft:birch_forest", "minecraft:old_growth_birch_forest", "minecraft:windswept_hills", "minecraft:windswept_gravelly_hills", "minecraft:windswept_forest"],
        roost=[], grows=["minecraft:meadow", "minecraft:cherry_grove", "minecraft:windswept_hills", "minecraft:windswept_gravelly_hills", "minecraft:windswept_forest"],
        tags={"dragon_elements/tags/block/wind_dragon_nest": ["#minecraft:wool", "minecraft:hay_block", "minecraft:calcite", *(f"iceandfire:windswept_{b}" for b in ("dirt", "grass", "stone", "cobblestone", "gravel", "dirt_path"))]}),
    "arcane": dict(
        names=("Arcane", "Arcano"), colors={"midnight": ("Midnight", "de medianoche"), "starlight": ("Starlight", "de luz estelar"), "astral": ("Astral", "astral"), "nebula": ("Nebula", "de nebulosa")},
        lily=("Star Lily", "lirio de las estrellas"), cover=("Starlit", r"estrellad\1"), of="arcano", forge="Forja arcana",
        sword=("Opens a small singularity that drags foes in", "Abre una pequeña singularidad que arrastra a los enemigos"),
        deaths=(("%s was unmade by the light of a dragon", "%s was unmade by the light of %s", "La luz de un dragón deshizo a %s", "%s fue deshecho por la luz de %s"),
                ("%s fell into the singularity of a dragon", "%s fell into the singularity of %s", "%s cayó en la singularidad de un dragón", "%s cayó en la singularidad de %s"),
                ("%s became stardust before a dragon", "%s became stardust before %s", "%s se convirtió en polvo de estrellas ante un dragón", "%s se convirtió en polvo de estrellas ante %s")),
        trait="singularity", traits=(("Singularity %s", "Singularidad %s"),
                                     ("Breaks the magic protection of foes for 5 seconds and drags those nearby into a singularity that bursts; gives you 4 mana", "Rompe la protección mágica 5 segundos y abre una singularidad que arrastra a los de alrededor y estalla; te da 4 de maná"),
                                     ("Breaks the magic protection of foes for 8 seconds and drags those nearby into a great singularity that bursts; gives you 7 mana", "Rompe la protección mágica 8 segundos y abre una gran singularidad que arrastra a los de alrededor y estalla; te da 7 de maná")),
        own={"effect.dragon_elements.unwarded": ("Broken Wards", "Protección rota"),
             "ability.dragon_elements.singularity": ("Breaks magic protection; a full strike opens a singularity that drags foes in, and gives you mana", "Rompe la protección mágica; un golpe cargado abre una singularidad que arrastra a los enemigos y te da maná"),
             "entity.dragon_elements.arcane_dragon_charge": ("Arcane Dragon Star", "Astro de dragón arcano"), "entity.dragon_elements.singularity": ("Singularity", "Singularidad"), "entity.dragon_elements.arcane_star": ("Arcane Star", "Estrella arcana"),
             **{f"subtitles.dragon_elements.{k}": v for k, v in SAID.items()},
             "message.dragon_elements.gift": ("The light of the dragon of the End goes out, and something warm is left in your hands: the egg of an arcane dragon.", "La luz del dragón del End se apaga y algo tibio te queda entre las manos: un huevo de dragón arcano."),
             "message.dragon_elements.gift.fallen": ("You fell, but the dragon fell too: here is your arcane dragon egg.", "Tú caíste, pero el dragón también: aquí tienes tu huevo de dragón arcano."),
             "message.dragon_elements.gift.waits": ("The dragon has fallen. Your arcane dragon egg waits for you: it will be yours as soon as you walk the world again.", "El dragón ha caído. Tu huevo de dragón arcano te espera: será tuyo en cuanto vuelvas a pisar el mundo."),
             "message.dragon_elements.gift.hatch": ("It hatches on an enchanting table or a sorcery table (sneak to place it), or among four blocks of amethyst.", "Se abre sobre una mesa de encantamientos o de hechicería (ponlo agachado), o entre cuatro bloques de amatista.")},
        more={"arcane_dragon_blood": ("The dragon of the End leaves some to everybody who fought it. It can also be taken with a glass bottle from the body of a grown arcane dragon.", "El dragón del End le deja un poco a cada uno de los que lucharon contra él. También se saca con un frasco vacío del cuerpo de un dragón arcano crecido."),
              **{f"dragonscales_{k}": ("The dragon of the End leaves some to everybody who fought it.", "El dragón del End les deja unas cuantas a todos los que lucharon contra él.") for k in ("midnight", "starlight", "astral", "nebula")}},
        cave=[], roost=[], grows=["minecraft:end_highlands", "minecraft:end_midlands"],
        tags={"dragon_elements/tags/block/arcane_dragon_nest": ["minecraft:enchanting_table", {"id": "dragon_grimoires:sorcery_table", "required": False}],
              "dragon_elements/tags/block/arcane_dragon_crystals": ["minecraft:amethyst_block", "minecraft:budding_amethyst", "minecraft:amethyst_cluster", "minecraft:large_amethyst_bud"],
              "dragon_elements/tags/block/star_lily_ground": ["minecraft:end_stone", "minecraft:amethyst_block", *(f"iceandfire:starlit_{b}" for b in ("dirt", "grass"))]}),
}
# Every dragon has its own biomes, about as many as any other.
OLD_BIOMES = {
    "fire": ["desert", "beach", "stony_shore", "plains"],
    "ice": ["snowy_plains", "ice_spikes", "snowy_taiga", "snowy_beach", "frozen_river", "grove", "snowy_slopes", "frozen_peaks", "jagged_peaks", "frozen_ocean", "deep_frozen_ocean"],
    "lightning": ["#is_savanna", "sunflower_plains", "swamp", "mangrove_swamp"],
}


def write(path, data):
    p = OUT / path
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", "utf8")


# JEI: where the eggs hatch
EGGS = {"water": ("Place it under water. It takes six minutes with somebody near.", "Colócalo dentro del agua. Tarda seis minutos con alguien cerca."),
        "plant": ("Place it on moss, azalea or leaves that you have placed. It takes six minutes with somebody near.", "Colócalo sobre musgo, azalea u hojas que hayas puesto tú. Tarda seis minutos con alguien cerca."),
        "earth": ("Place it on mud, packed mud, clay, terracotta, calcite, dripstone or amethyst. It takes six minutes with somebody near.", "Colócalo sobre barro, adobe, arcilla, terracota, calcita, caliza o amatista. Tarda seis minutos con alguien cerca."),
        "wind": ("Place it on a block of wool or a hay bale, under the open sky. It takes six minutes with somebody near.", "Colócalo sobre un bloque de lana o una bala de heno, a cielo abierto. Tarda seis minutos con alguien cerca."),
        "arcane": ("Sneak and place it on an enchanting table or a sorcery table, or place it among four blocks of amethyst. It takes six minutes with somebody near.", "Colócalo agachado sobre una mesa de encantamientos o de hechicería, o entre cuatro bloques de amatista. Tarda seis minutos con alguien cerca.")}
INFO = {"{0}_dragon_blood": "fire_dragon_blood", "{0}_stew": "fire_stew", "dragon_skull_{0}": "dragon_skull_fire"}


def cloned(lang, words, e):
    out = {}
    for k, v in lang.items():
        n = rename(k, e)
        if n == k or re.search("banner|bestiary|config|ponder|cooked_rice|lightningdragon|hurt1|pattern|jei_desc|armor_copper|element.iceandfire|dragonegg.hatch", k):
            continue
        for a, b in words:
            v = re.sub(a, b, v)
        out[n] = v
    return out


def texts():
    files = {}

    def put(space, en, es):
        files.setdefault((space, "en_us"), {}).update(en)
        files.setdefault((space, "es_es"), {}).update(es)
    source = {n: [json.loads(p.read_text("utf8")) for p in ps] for n, ps in {
        "iceandfire": (IAF / "assets/iceandfire/lang/en_us.json", IAF / "assets/iceandfire/lang/es_es.json"),
        "spartanfire": (SF / "generated/resources/assets/spartanfire/lang/en_us.json", SF / "main/resources/assets/spartanfire/lang/es_es.json")}.items()}
    for name, c in ELEMENTS.items():
        of, colors, lily = c["of"], c["colors"], c["lily"]
        words = [("Lightning Lily", lily[0]), ("Lightning", c["names"][0]), ("Crackled", c["cover"][0])]
        words += list(zip(("Electric", "Amethyst", "Copper", "Black"), (v[0] for v in colors.values())))
        e = cloned(source["iceandfire"][0], words, name)
        s = cloned(source["iceandfire"][1], [(r"[Ll]irio del rayo", lily[1]), ("^lirio", "Lirio"), ("Tierrra", "Tierra"), (r"agrietad(\w+)", c["cover"][1]), ("dragón eléctrico", "dragón " + of), ("Dragón eléctrico", "Dragón " + of),
                                             ("dracónico eléctrico", "dracónico " + of), ("Espada relampagueante de hueso de dragón", "Espada de hueso de dragón " + of)], name)
        for color, (en, es) in colors.items():
            for p in ("helmet", "chestplate", "leggings", "boots"):
                e[f"item.iceandfire.armor_{color}_{p}"] = f"{en} Dragon Scale {p.capitalize()}"
            s[f"item.iceandfire.dragonegg_{color}"] = f"Huevo de dragón {es}"
            s[f"item.iceandfire.dragonscales_{color}"] = f"Escamas de dragón {es}"
            for p, n in {"helmet": "Casco", "chestplate": "Peto", "leggings": "Grebas", "boots": "Botas"}.items():
                s[f"item.iceandfire.armor_{color}_{p}"] = f"{n} de escamas de dragón {es}"
            e[f"dragon.{color}"], s[f"dragon.{color}"] = en, es.removeprefix("de ").capitalize()
        for p, n in {"": "Armadura", "_head": "Casco", "_neck": "Gorguera", "_body": "Coraza", "_tail": "Cola"}.items():
            s[f"item.iceandfire.dragonarmor_dragon_steel_{name}{p}"] = f"{n} de acero dracónico {of} para dragón"
        e[f"dragon.{name}"], s[f"dragon.{name}"] = c["names"]
        for d in (e, s):
            d.pop(f"element.iceandfire.{name}", None)  # Ice and Fire already names all the elements
        k = f"dragon_sword_{name}.hurt2"
        e[k], s[k] = c["sword"]
        k = f"container.dragonforge_{name}"
        e[k], s[k] = f"{c['names'][0]} Dragonforge", f"Forja de dragón {of}"
        s[f"emi.category.iceandfire.{name}_forge"] = s[f"jei.iceandfire.dragon_forge_{name}"] = c.get("forge", f"Forja {of}")  # short, it has to fit in the recipe window
        e[f"jei.iceandfire.egg.{name}"], s[f"jei.iceandfire.egg.{name}"] = EGGS[name]
        for item, like in INFO.items():
            for d, lang in zip((e, s), source["iceandfire"]):
                d[f"item.iceandfire.{item.format(name)}.jei_desc"] = lang[f"item.iceandfire.{like}.jei_desc"]
        for item, (en, es) in c.get("more", {}).items():
            e[f"item.iceandfire.{item}.jei_desc"], s[f"item.iceandfire.{item}.jei_desc"] = en, es
        for i, death in enumerate(c["deaths"]):
            k = f"death.attack.dragon_{name}."
            e[f"{k}{i}"], e[f"{k}attacker_{i}"], s[f"{k}{i}"], s[f"{k}attacker_{i}"] = death
        put("iceandfire", e, s)
        e, s = cloned(source["spartanfire"][0], words, name), cloned(source["spartanfire"][1], [("eléctrico", of)], name)
        t = "tooltip.spartanfire.trait." + c["trait"]
        for k, v in zip((t, t + "_1.desc", t + "_2.desc"), c["traits"]):
            e[k], s[k] = v
        put("spartanfire", e, s)
        put("dragon_elements", {k: v[0] for k, v in c["own"].items()}, {k: v[1] for k, v in c["own"].items()})
    for space, (e, s) in zip(("iceandfire", "dragon_elements"), tombs.texts()):
        put(space, e, s)
    for (space, lang), data in files.items():
        for l in (lang,) if lang == "en_us" else ("es_es", "es_mx"):
            write(f"assets/{space}/lang/{l}.json", data)


def tag(path, *values):
    p = OUT / f"data/{path}.json"
    old = json.loads(p.read_text())["values"] if p.exists() else []
    write(f"data/{path}.json", {"values": old + [v for v in values if v not in old]})


def tags():
    for e, c in ELEMENTS.items():
        d = f"dragon_elements:dragon_{e}"
        write(f"data/dragon_elements/damage_type/dragon_{e}.json", {"exhaustion": 0.1, "message_id": f"dragon_{e}", "scaling": "when_caused_by_living_non_player"})
        for t in (f"iceandfire/tags/damage_type/element/{e}", "iceandfire/tags/damage_type/dragon_breath", "minecraft/tags/damage_type/always_hurts_ender_dragons"):
            tag(t, d)
        tag(f"iceandfire/tags/entity_type/element/{e}", f"iceandfire:{e}_dragon")
        tag(f"iceandfire/tags/item/armor/{e}", *(f"iceandfire:dragonsteel_{e}_{part}" for part in ("helmet", "chestplate", "leggings", "boots")))
        traits = "spartanfire/tags/spartan_weaponry_unofficial/weapon_traits/materials/"
        tag(traits + f"{e}_dragon_bone", f"spartanfire:{e}_bonus", f"spartanfire:{c['trait']}_1")
        tag(traits + f"{e}_dragonsteel", f"spartanfire:{c['trait']}_2")
        for den in () if e in TAMED_ONLY else ("cave", "roost"):
            write(f"data/iceandfire/tags/worldgen/biome/structure_gen/{e}_{den}.json", {"values": c[den] or c["cave"]})
            tag(f"iceandfire/tags/worldgen/structure/dragon_{den}", f"iceandfire:{e}_dragon_{den}")
        tag(f"dragon_elements/tags/worldgen/biome/has_{rename('lightning_lily', e)}", *c["grows"])
        for path, values in c["tags"].items():
            tag(path, *values)


def world():
    tag("minecraft/tags/block/mineable/pickaxe", *tombs.STONES)
    base = "data/dragon_elements/"
    for e, biomes in OLD_BIOMES.items():
        for den in ("cave", "roost"):
            write(f"data/iceandfire/tags/worldgen/biome/structure_gen/{e}_{den}.json", {"replace": True, "values": [("#minecraft:" + b[1:]) if b[0] == "#" else "minecraft:" + b for b in biomes]})
    for den in ("cave", "roost"):  # one grid for all: in each place comes out the dragon of its biome
        data = json.loads((IAF / f"data/iceandfire/worldgen/structure_set/dragon_{den}.json").read_text())
        data["structures"] += [{"structure": f"iceandfire:{e}_dragon_{den}", "weight": 1} for e in ELEMENTS if e not in TAMED_ONLY]
        write(f"data/iceandfire/worldgen/structure_set/dragon_{den}.json", data)
    for e in ELEMENTS:
        lily = rename("lightning_lily", e)
        for den in () if e in TAMED_ONLY else ("cave", "roost"):
            write(f"data/iceandfire/worldgen/structure/{e}_dragon_{den}.json", {"type": f"dragon_elements:{e}_dragon_{den}", "biomes": f"#iceandfire:structure_gen/{e}_{den}", "spawn_overrides": {}, "step": "surface_structures"})
        for kind in ("feature", "placed_feature"):
            text = (IAF / f"data/iceandfire/worldgen/{kind}/lightning_lily.json").read_text()
            write(base + f"worldgen/{kind}/{lily}.json", json.loads(text.replace('"feature": "iceandfire:lightning_lily"', f'"feature": "dragon_elements:{lily}"').replace("iceandfire:lightning_lily", "iceandfire:" + lily)))
        write(base + f"neoforge/biome_modifier/{lily}.json", {"type": "neoforge:add_features", "biomes": f"#dragon_elements:has_{lily}", "features": "dragon_elements:" + lily, "step": "vegetal_decoration"})
    # it grows in the End, and who has never been there can make it out of any other dragon lily
    write("data/iceandfire/recipe/star_lily.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [
        [f"iceandfire:{rename('lightning_lily', e)}" for e in ELEMENTS if e != "arcane"] + ["iceandfire:fire_lily", "iceandfire:frost_lily", "iceandfire:lightning_lily"], "minecraft:amethyst_shard", "minecraft:ender_pearl"], "result": {"id": "iceandfire:star_lily", "count": 1}})


texts()
tags()
world()
