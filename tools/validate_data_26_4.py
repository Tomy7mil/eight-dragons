#!/usr/bin/env python3
"""Structural validator for Ice and Fire data files against the Minecraft 26.4.1 formats.

It mirrors the 26.4.1 codecs (LootTable/LootPool/LootPoolEntries/LootItemFunctions/LootItemCondition,
ContextInt/FloatProviders, EntityPredicate sub-predicate map, Advancement + used criteria triggers,
recipe serializers, TradeSet/VillagerTrade) closely enough to catch legacy (<= 26.1) syntax, and it
checks that referenced ids/tags exist.

Usage:
  python3 tools/validate_data_26_4.py [data_root] [--mc-new DIR] [--self-test]
    data_root  defaults to iceandfire/src/main/resources/data
    --mc-new   directory with the decompiled 26.4.1 sources + vanilla data (net/, data/, assets/);
               when given, registries (condition/function/trigger/recipe types, sub-predicates, item
               ids, vanilla tags) are read from it, otherwise id/tag existence checks are skipped.
    --extra-data DIR  another data/ root whose tags count as existing (e.g. the extracted NeoForge
               sources jar, for c: tags); repeatable
    --self-test also validate vanilla 26.4.1 loot tables/advancements/recipes from --mc-new
               (must pass) to prove the validator accepts the real format.
Exit code 1 if errors were found.
"""
import json
import os
import re
import sys

ERR = []
WARN = []
CUR = [""]


def err(msg):
    ERR.append(f"{CUR[0]}: {msg}")


def warn(msg):
    WARN.append(f"{CUR[0]}: {msg}")


def ns(i):
    return i if ":" in i else "minecraft:" + i


# ------------------------------------------------------------------ registries
class Reg:
    conditions = set()
    functions = set()
    entries = set()
    int_providers = set()
    float_providers = set()
    sub_predicates = set()
    triggers = set()
    recipes = set()
    items = None  # set of known item ids, None = skip
    entities = None
    tags = None  # dict kind -> set of tag ids
    recipe_ids = None
    have_mc = False


def scan_registers(path, rx=r'register\((?:registry, )?"([a-z0-9_/]+)"'):
    try:
        src = open(path, encoding="utf-8").read()
    except FileNotFoundError:
        return set()
    return {"minecraft:" + m for m in re.findall(rx, src)}


def load_registries(mc, data_root, extra_data=()):
    j = os.path.join
    loot = j(mc, "net/minecraft/world/level/storage/loot")
    Reg.conditions = scan_registers(j(loot, "predicates/LootItemConditionTypes.java"))
    Reg.functions = scan_registers(j(loot, "functions/LootItemFunctions.java"))
    Reg.entries = scan_registers(j(loot, "entries/LootPoolEntries.java"))
    Reg.int_providers = scan_registers(j(loot, "providers/number/ints/ContextIntProviderTypes.java"))
    Reg.float_providers = scan_registers(j(loot, "providers/number/floats/ContextFloatProviderTypes.java"))
    Reg.sub_predicates = scan_registers(j(mc, "net/minecraft/advancements/predicates/entity/EntitySubPredicates.java"))
    Reg.triggers = scan_registers(j(mc, "net/minecraft/advancements/triggers/CriteriaTriggers.java"), r'register\("([a-z0-9_/]+)"')
    Reg.recipes = scan_registers(j(mc, "net/minecraft/world/item/crafting/RecipeSerializers.java"))
    Reg.items = {"minecraft:" + f[:-5] for f in os.listdir(j(mc, "assets/minecraft/items"))}
    Reg.entities = scan_registers(j(mc, "net/minecraft/world/entity/EntityTypeIds.java"), r'create\("([a-z0-9_]+)"\)')
    Reg.tags = {}
    for root in (j(mc, "data"), data_root, *extra_data):
        for nsd in os.listdir(root):
            tdir = j(root, nsd, "tags")
            for dp, _, fn in os.walk(tdir):
                for f in fn:
                    if f.endswith(".json"):
                        rel = os.path.relpath(j(dp, f), tdir)[:-5].replace(os.sep, "/")
                        kind, _, path = rel.partition("/")
                        if kind == "worldgen":
                            k2, _, path = path.partition("/")
                            kind = "worldgen/" + k2
                        Reg.tags.setdefault(kind, set()).add(f"{nsd}:{path}")
    Reg.have_mc = True


def add_mod_ids(res_root):
    """iceandfire items/entities from assets + java sources."""
    j = os.path.join
    items_dir = j(res_root, "assets/iceandfire/items")
    if Reg.items is not None and os.path.isdir(items_dir):
        Reg.items |= {"iceandfire:" + f[:-5] for f in os.listdir(items_dir) if f.endswith(".json")}
    ent_java = j(res_root, "../java/com/iafenvoy/iceandfire/registry/IafEntities.java")
    if Reg.entities is not None and os.path.exists(ent_java):
        Reg.entities |= {"iceandfire:" + m for m in re.findall(r'\(\s*"([a-z0-9_]+)"', open(ent_java).read())}
    Reg.functions |= {"iceandfire:dragon_loot", "iceandfire:sea_serpent_loot"}
    Reg.recipes |= {"iceandfire:dragonforge"}


def check_item(i, where):
    if Reg.items is None or not isinstance(i, str):
        return
    if i.startswith("#"):
        check_tag("item", i[1:], where)
    elif ns(i).split(":")[0] in ("minecraft", "iceandfire") and ns(i) not in Reg.items:
        err(f"unknown item {i} ({where})")


def check_tag(kind, t, where):
    if Reg.tags is None:
        return
    t = ns(t)
    if t.split(":")[0] in ("minecraft", "iceandfire", "c") and t not in Reg.tags.get(kind, set()):
        err(f"unknown {kind} tag #{t} ({where})")


def check_items_holderset(v, where):
    if isinstance(v, list):
        for x in v:
            check_item(x, where)
    else:
        check_item(v, where)


def check_entity_ids(v, where):
    if Reg.entities is None:
        return
    vals = v if isinstance(v, list) else [v]
    for x in vals:
        if not isinstance(x, str):
            err(f"bad entity type value {x!r} ({where})")
        elif x.startswith("#"):
            check_tag("entity_type", x[1:], where)
        elif ns(x).split(":")[0] in ("minecraft", "iceandfire") and ns(x) not in Reg.entities:
            err(f"unknown entity type {x} ({where})")


# ------------------------------------------------------------------ helpers
def keys_ok(d, allowed, where, ignore=("__comment",)):
    extra = (set(d) - set(allowed) - set(ignore)) - {"neoforge:conditions"}
    if extra:
        err(f"unexpected keys {sorted(extra)} in {where}")


def typed(d, registry, where):
    if not isinstance(d, dict):
        err(f"{where}: expected object, got {type(d).__name__}")
        return None
    t = d.get("type")
    if not isinstance(t, str):
        err(f"{where}: missing 'type' (legacy keys: {sorted(set(d) & {'condition', 'function'})})")
        return None
    if Reg.have_mc and ns(t) not in registry:
        err(f"{where}: unknown type {t}")
    return ns(t).split(":", 1)[1] if ns(t).startswith("minecraft:") else ns(t)


def int_provider(v, where):
    if isinstance(v, bool):
        err(f"{where}: bool is not a number")
    elif isinstance(v, int):
        return
    elif isinstance(v, float):
        err(f"{where}: float {v} where an int provider is required")
    elif isinstance(v, str):
        return  # registry reference
    elif isinstance(v, dict):
        t = typed(v, Reg.int_providers, where)
        if t == "uniform":
            keys_ok(v, ("type", "min", "max"), where)
            int_provider(v.get("min"), where + ".min")
            int_provider(v.get("max"), where + ".max")
        elif t == "binomial":
            int_provider(v.get("n"), where + ".n")
            float_provider(v.get("p"), where + ".p")
        elif t == "constant":
            int_provider(v.get("value"), where + ".value")
    else:
        err(f"{where}: bad int provider {v!r}")


def float_provider(v, where):
    if isinstance(v, bool):
        err(f"{where}: bool is not a number")
    elif isinstance(v, (int, float, str)):
        return
    elif isinstance(v, dict):
        t = typed(v, Reg.float_providers, where)
        if t == "uniform":
            keys_ok(v, ("type", "min", "max"), where)
            float_provider(v.get("min"), where + ".min")
            float_provider(v.get("max"), where + ".max")
    else:
        err(f"{where}: bad float provider {v!r}")


# ------------------------------------------------------------------ predicates
def entity_predicate(p, where):
    if not isinstance(p, dict):
        err(f"{where}: entity predicate must be an object")
        return
    for k, v in p.items():
        if Reg.have_mc and ns(k) not in Reg.sub_predicates:
            err(f"{where}: unknown entity sub-predicate '{k}' (legacy field-style predicate?)")
            continue
        sk = ns(k)
        if sk == "minecraft:entity_type":
            check_entity_ids(v, where)
        elif sk in ("minecraft:vehicle", "minecraft:passenger", "minecraft:targeted_entity"):
            entity_predicate(v, f"{where}.{k}")
        elif sk == "minecraft:flags":
            keys_ok(v, ("is_on_ground", "is_on_fire", "is_sneaking", "is_sprinting", "is_swimming",
                        "is_flying", "is_baby", "is_in_water", "is_fall_flying"), f"{where}.flags")


def item_predicate(p, where):
    if not isinstance(p, dict):
        err(f"{where}: item predicate must be an object")
        return
    keys_ok(p, ("items", "count", "components", "predicates"), where)
    if "items" in p:
        check_items_holderset(p["items"], where)


def damage_source(p, where):
    keys_ok(p, ("tags", "direct_entity", "source_entity", "is_direct"), where)
    for t in p.get("tags", []):
        keys_ok(t, ("id", "expected"), where + ".tags")
        if not isinstance(t.get("id"), str):
            err(f"{where}: tag predicate without id")
        elif t["id"].startswith("#"):
            check_tag("damage_type", t["id"][1:], where)
    for k in ("direct_entity", "source_entity"):
        if k in p:
            entity_predicate(p[k], f"{where}.{k}")


def condition(c, where):
    if isinstance(c, str):
        return  # reference to data/<ns>/predicate/
    if isinstance(c, list):
        err(f"{where}: condition must be a single object (use minecraft:all_of)")
        return
    t = typed(c, Reg.conditions, where)
    if t is None:
        return
    w = f"{where}<{t}>"
    if t in ("any_of", "all_of"):
        keys_ok(c, ("type", "terms"), w)
        terms = c.get("terms")
        for i, x in enumerate(terms if isinstance(terms, list) else [terms]):
            condition(x, f"{w}.terms[{i}]")
    elif t == "inverted":
        condition(c.get("term"), w + ".term")
    elif t == "entity_properties":
        keys_ok(c, ("type", "entity", "predicate"), w)
        if c.get("entity") not in ("this", "attacker", "direct_attacker", "attacking_player", "target_entity", "interacting_entity"):
            err(f"{w}: bad entity target {c.get('entity')}")
        if "predicate" in c:
            entity_predicate(c["predicate"], w + ".predicate")
    elif t == "match_tool":
        keys_ok(c, ("type", "predicate"), w)
        if "predicate" in c:
            item_predicate(c["predicate"], w + ".predicate")
    elif t == "match_block":
        keys_ok(c, ("type", "blocks", "state", "nbt", "components", "predicates"), w)
    elif t in ("survives_explosion", "killed_by_player"):
        keys_ok(c, ("type",), w)
    elif t == "random_chance_with_enchanted_bonus":
        keys_ok(c, ("type", "unenchanted_chance", "enchanted_chance", "enchantment"), w)
    elif t == "random_chance":
        keys_ok(c, ("type", "chance"), w)
        float_provider(c.get("chance"), w + ".chance")
    elif t == "damage_source_properties":
        if "predicate" in c:
            damage_source(c["predicate"], w + ".predicate")


# ------------------------------------------------------------------ loot
FUNC_KEYS = {
    "set_count": ("count", "add"),
    "enchant_with_levels": ("levels", "options", "include_additional_cost_component"),
    "enchant_randomly": ("options", "only_compatible", "include_additional_cost_component"),
    "enchanted_count_increase": ("enchantment", "count", "limit"),
    "apply_bonus": ("enchantment", "formula", "parameters"),
    "explosion_decay": (),
    "furnace_smelt": ("use_input_count",),
    "dragon_loot": (),
    "sea_serpent_loot": (),
}


def modifier(m, where):
    if isinstance(m, str):
        return  # item_modifier reference
    if isinstance(m, list):
        for i, x in enumerate(m):
            if isinstance(x, str):
                continue
            modifier(x, f"{where}[{i}]")
        return
    t = typed(m, Reg.functions, where)
    if t is None:
        return
    w = f"{where}<{t}>"
    if "conditions" in m:
        err(f"{w}: legacy 'conditions' list")
    if "condition" in m:
        condition(m["condition"], w + ".condition")
    if t in FUNC_KEYS:
        keys_ok(m, ("type", "condition") + FUNC_KEYS[t], w)
    if t == "set_count":
        int_provider(m.get("count"), w + ".count")
    elif t == "enchant_with_levels":
        int_provider(m.get("levels"), w + ".levels")
    elif t == "enchanted_count_increase":
        float_provider(m.get("count"), w + ".count")
    elif t == "sequence":
        modifier(m.get("functions", []), w + ".functions")


def entry(e, where):
    t = typed(e, Reg.entries, where)
    if t is None:
        return
    w = f"{where}<{t}>"
    common = ("type", "condition", "modifier")
    if t in ("item", "empty", "dynamic", "slots"):
        keys_ok(e, common + ("weight", "quality", "name", "slot_source"), w)
        for k in ("weight", "quality"):
            if k in e and not isinstance(e[k], int):
                err(f"{w}: {k} must be int")
        if t == "item":
            check_item(e.get("name"), w)
    elif t in ("tag", "loot_table"):
        keys_ok(e, common + ("weight", "quality", "expand", "items", "value"), w)
    elif t in ("alternatives", "sequence", "group"):
        keys_ok(e, common + ("children",), w)
        for i, x in enumerate(e.get("children", [])):
            entry(x, f"{w}.children[{i}]")
    if "condition" in e:
        condition(e["condition"], w + ".condition")
    if "modifier" in e:
        modifier(e["modifier"], w + ".modifier")


def loot_table(d):
    keys_ok(d, ("type", "random_sequence", "pools", "modifier", "neoforge:conditions"), "table")
    for i, p in enumerate(d.get("pools", [])):
        w = f"pools[{i}]"
        keys_ok(p, ("entries", "condition", "modifier", "rolls", "bonus_rolls", "name", "neoforge:conditions"), w)
        if "rolls" not in p:
            err(f"{w}: missing rolls")
        else:
            int_provider(p["rolls"], w + ".rolls")
        if "bonus_rolls" in p:
            float_provider(p["bonus_rolls"], w + ".bonus_rolls")
        if "condition" in p:
            condition(p["condition"], w + ".condition")
        if "modifier" in p:
            modifier(p["modifier"], w + ".modifier")
        for k, e in enumerate(p.get("entries", [])):
            entry(e, f"{w}.entries[{k}]")
    if "modifier" in d:
        modifier(d["modifier"], "table.modifier")


# ------------------------------------------------------------------ advancements
TRIGGER_KEYS = {
    "inventory_changed": ("player", "slots", "items"),
    "recipe_unlocked": ("player", "recipes"),
    "player_killed_entity": ("player", "entity", "killing_blow"),
    "tame_animal": ("player", "entity"),
    "player_hurt_entity": ("player", "damage", "entity"),
    "tick": ("player",),
}


def advancement(d, recipe_ids):
    keys_ok(d, ("parent", "display", "rewards", "criteria", "requirements", "sends_telemetry_event"), "advancement")
    disp = d.get("display")
    if disp:
        keys_ok(disp, ("icon", "title", "description", "background", "frame", "show_toast", "announce_to_chat", "hidden"), "display")
        icon = disp.get("icon")
        if not isinstance(icon, dict) or "id" not in icon:
            err("display.icon must be an item stack template with 'id'")
        else:
            check_item(icon["id"], "display.icon")
        bg = disp.get("background")
        if isinstance(bg, str) and (bg.endswith(".png") or "textures/" in bg):
            err(f"display.background must be a texture id without textures/ and .png: {bg}")
    crit = d.get("criteria")
    if not crit:
        err("criteria cannot be empty")
        return
    for name, c in crit.items():
        w = f"criteria.{name}"
        keys_ok(c, ("trigger", "conditions"), w)
        trig = ns(c.get("trigger", ""))
        if Reg.have_mc and trig.startswith("minecraft:") and trig not in Reg.triggers:
            err(f"{w}: unknown trigger {trig}")
        t = trig.split(":", 1)[1]
        cond = c.get("conditions", {})
        if t in TRIGGER_KEYS:
            keys_ok(cond, TRIGGER_KEYS[t], w + ".conditions")
        for k in ("player", "entity"):
            if k in cond:
                condition(cond[k], f"{w}.{k}")
        if t == "inventory_changed":
            for i, it in enumerate(cond.get("items", [])):
                item_predicate(it, f"{w}.items[{i}]")
        if t == "recipe_unlocked":
            r = cond.get("recipes")
            if r is None:
                err(f"{w}: recipe_unlocked needs 'recipes'")
            elif recipe_ids is not None:
                for rid in (r if isinstance(r, list) else [r]):
                    if ns(rid).startswith("iceandfire:") and ns(rid) not in recipe_ids:
                        err(f"{w}: unknown recipe {rid}")
        if t == "player_hurt_entity" and "damage" in cond:
            dm = cond["damage"]
            keys_ok(dm, ("dealt", "taken", "source_entity", "blocked", "type"), w + ".damage")
            if "type" in dm:
                damage_source(dm["type"], w + ".damage.type")
        if t == "player_killed_entity" and "killing_blow" in cond:
            damage_source(cond["killing_blow"], w + ".killing_blow")
    req = d.get("requirements")
    if req is not None:
        for group in req:
            for n in group:
                if n not in crit:
                    err(f"requirements references unknown criterion {n}")
    rw = d.get("rewards", {})
    if recipe_ids is not None:
        for rid in rw.get("recipes", []):
            if ns(rid).startswith("iceandfire:") and ns(rid) not in recipe_ids:
                err(f"rewards: unknown recipe {rid}")


# ------------------------------------------------------------------ recipes
def ingredient(v, where):
    if isinstance(v, str):
        check_item(v, where)
    elif isinstance(v, list):
        if not v:
            err(f"{where}: empty ingredient")
        for x in v:
            if not isinstance(x, str):
                err(f"{where}: ingredient list entries must be item ids")
            elif x.startswith("#"):
                err(f"{where}: tags are not allowed inside an ingredient list")
            else:
                check_item(x, where)
    elif isinstance(v, dict) and ("type" in v or "neoforge:ingredient_type" in v):
        pass  # neoforge custom ingredient
    else:
        err(f"{where}: bad ingredient {v!r} (legacy {{item:..}}/{{tag:..}} objects are not accepted)")


def result(v, where):
    if not isinstance(v, dict) or "id" not in v:
        err(f"{where}: result must be {{id, count?, components?}}")
        return
    keys_ok(v, ("id", "count", "components"), where)
    check_item(v["id"], where)


def recipe(d):
    t = ns(d.get("type", ""))
    if Reg.have_mc and t.split(":")[0] in ("minecraft", "iceandfire") and t not in Reg.recipes:
        err(f"unknown recipe type {t}")
    s = t.split(":", 1)[1]
    common = ("type", "neoforge:conditions", "show_notification", "category", "group")
    if t == "minecraft:crafting_shaped":
        keys_ok(d, common + ("key", "pattern", "result"), "recipe")
        pat = d.get("pattern", [])
        if not pat or len({len(r) for r in pat}) != 1:
            err("pattern rows must be non-empty and equal width")
        used = set("".join(pat)) - {" "}
        for k, v in d.get("key", {}).items():
            if len(k) != 1 or k == " ":
                err(f"bad key symbol {k!r}")
            ingredient(v, f"key.{k}")
        if used - set(d.get("key", {})):
            err(f"pattern symbols without key: {used - set(d.get('key', {}))}")
        result(d.get("result"), "result")
    elif t == "minecraft:crafting_shapeless":
        keys_ok(d, common + ("ingredients", "result"), "recipe")
        ings = d.get("ingredients", [])
        if not 1 <= len(ings) <= 9:
            err("shapeless needs 1..9 ingredients")
        for i, v in enumerate(ings):
            ingredient(v, f"ingredients[{i}]")
        result(d.get("result"), "result")
    elif s in ("smelting", "blasting", "smoking", "campfire_cooking"):
        keys_ok(d, common + ("ingredient", "result", "experience", "cookingtime"), "recipe")
        if not isinstance(d.get("cookingtime"), int):
            err("cookingtime is required (int) in 26.4")
        ingredient(d.get("ingredient"), "ingredient")
        result(d.get("result"), "result")
        if s in ("blasting", "smoking") and isinstance(d.get("cookingtime"), int) and d["cookingtime"] < 200:
            warn(f"{s} cookingtime {d['cookingtime']} is halved by the 2x speed multiplier in 26.4")
    elif s == "stonecutting":
        keys_ok(d, common + ("ingredient", "result"), "recipe")
        ingredient(d.get("ingredient"), "ingredient")
        result(d.get("result"), "result")
    elif s == "smithing_transform":
        keys_ok(d, common + ("template", "base", "addition", "result"), "recipe")
        for k in ("template", "base", "addition"):
            if k in d:
                ingredient(d[k], k)
        result(d.get("result"), "result")


# ------------------------------------------------------------------ trades
def trade_set(d):
    keys_ok(d, ("trades", "amount", "random_sequence", "allow_duplicates"), "trade_set")
    int_provider(d.get("amount"), "amount")


def villager_trade(d):
    keys_ok(d, ("wants", "additional_wants", "gives", "max_uses", "xp", "reputation_discount",
                "merchant_predicate", "given_item_modifier", "double_trade_price_enchantments"), "villager_trade")
    for k in ("wants", "additional_wants"):
        if k in d:
            keys_ok(d[k], ("id", "count", "components"), k)
            check_item(d[k].get("id"), k)
            if "count" in d[k]:
                int_provider(d[k]["count"], k + ".count")
    result(d.get("gives"), "gives")
    for k in ("max_uses", "xp"):
        if k in d:
            int_provider(d[k], k)
    if "reputation_discount" in d:
        float_provider(d["reputation_discount"], "reputation_discount")
    if "merchant_predicate" in d:
        condition(d["merchant_predicate"], "merchant_predicate")
    if "given_item_modifier" in d:
        modifier(d["given_item_modifier"], "given_item_modifier")


# ------------------------------------------------------------------ tags
def tag_file(d, kind):
    keys_ok(d, ("values", "replace", "remove"), "tag")
    for v in d.get("values", []):
        vid = v["id"] if isinstance(v, dict) else v
        if isinstance(v, dict) and v.get("required") is False:
            continue
        if isinstance(vid, str) and vid.startswith("#"):
            check_tag(kind, vid[1:], "values")
        elif kind == "item":
            check_item(vid, "values")
        elif kind == "entity_type":
            check_entity_ids(vid, "values")


# ------------------------------------------------------------------ driver
SKIP_PARTS = ("/worldgen/", "/structure/", "/structures/", "/neoforge/biome_modifier/", "/tags/worldgen/")


def validate_tree(root, recipe_ids, only=None):
    counts = {}
    for dp, _, fn in os.walk(root):
        for f in sorted(fn):
            if not f.endswith(".json"):
                continue
            path = os.path.join(dp, f)
            rel = os.path.relpath(path, root).replace(os.sep, "/")
            if any(s in "/" + rel for s in SKIP_PARTS):
                continue
            parts = rel.split("/")
            kind = parts[1] if len(parts) > 1 else ""
            if only and kind not in only:
                continue
            CUR[0] = rel
            try:
                d = json.load(open(path, encoding="utf-8"))
            except ValueError as e:
                err(f"invalid JSON: {e}")
                continue
            n0 = len(ERR)
            if kind == "loot_table":
                loot_table(d)
            elif kind == "advancement":
                advancement(d, recipe_ids)
            elif kind == "recipe":
                recipe(d)
            elif kind == "predicate":
                condition(d, "predicate")
            elif kind == "item_modifier":
                modifier(d, "item_modifier")
            elif kind == "trade_set":
                trade_set(d)
            elif kind == "villager_trade":
                villager_trade(d)
            elif kind == "tags":
                tkind = parts[2]
                tag_file(d, tkind)
            else:
                kind = "other(json ok)"
            c = counts.setdefault(kind, [0, 0])
            c[0] += 1
            c[1] += len(ERR) > n0
    return counts


def main():
    argv = sys.argv[1:]
    mc = None
    extra = []
    while "--extra-data" in argv:
        i = argv.index("--extra-data")
        extra.append(argv[i + 1])
        del argv[i:i + 2]
    if "--mc-new" in argv:
        i = argv.index("--mc-new")
        mc = argv[i + 1]
        del argv[i:i + 2]
    self_test = "--self-test" in argv
    argv = [a for a in argv if not a.startswith("--")]
    here = os.path.dirname(os.path.abspath(__file__))
    root = os.path.normpath(argv[0] if argv else os.path.join(here, "..", "iceandfire/src/main/resources/data"))
    if mc:
        load_registries(mc, root, extra)
        add_mod_ids(os.path.dirname(root))
    recipe_ids = set()
    for nsd in os.listdir(root):
        rdir = os.path.join(root, nsd, "recipe")
        for dp, _, fn in os.walk(rdir):
            for f in fn:
                if f.endswith(".json"):
                    recipe_ids.add(f"{nsd}:" + os.path.relpath(os.path.join(dp, f), rdir)[:-5].replace(os.sep, "/"))
    if self_test:
        if not mc:
            sys.exit("--self-test needs --mc-new")
        saved_items = Reg.items
        counts = validate_tree(os.path.join(mc, "data"), None, only={"loot_table", "advancement", "recipe", "predicate", "trade_set", "villager_trade"})
        print("self-test on vanilla 26.4.1:", {k: f"{v[0]} files, {v[1]} with errors" for k, v in counts.items()})
        Reg.items = saved_items
    counts = validate_tree(root, recipe_ids)
    for w in WARN:
        print("WARN ", w)
    for e in ERR:
        print("ERROR", e)
    for k, v in sorted(counts.items()):
        print(f"{k:20s} {v[0]:5d} files, {v[1]} with errors")
    print(f"{len(ERR)} error(s), {len(WARN)} warning(s)")
    sys.exit(1 if ERR else 0)


if __name__ == "__main__":
    main()
