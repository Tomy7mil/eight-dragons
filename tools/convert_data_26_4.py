#!/usr/bin/env python3
"""Convert Ice and Fire data files (data/**) from the Minecraft 26.1.2 format to 26.4.1.

Idempotent: running it on already-converted files changes nothing.
Worldgen data (worldgen/, structure/, neoforge/biome_modifier/, tags/worldgen/) is NOT touched.

Usage: python3 tools/convert_data_26_4.py [data_root] [--check]
  data_root defaults to iceandfire/src/main/resources/data
  --check   only report which files would change (exit 1 if any)

Format changes (verified against decompiled 26.4.1 codecs + vanilla data, see validate_data_26_4.py):
  loot tables / item modifiers / predicates
    * "conditions": [..]           -> "condition": {..}  (several -> minecraft:all_of {"terms": [..]})
    * condition id key "condition" -> "type"
    * "functions": [..]            -> "modifier": {..} (one) or [..] (several, inline sequence)
    * function id key "function"   -> "type"
    * minecraft:block_state_property {block, properties} -> minecraft:match_block {blocks, state}
    * reference {name}             -> "<name>" (predicate registry reference)
    * value_check                  -> int_value_check (flagged, not used by this mod)
    * number providers: rolls/set_count.count/enchant_with_levels.levels are ContextIntProviders
      (ints, inline constant), bonus_rolls/enchanted_count_increase.count are float providers;
      {"type":"constant","value":x} -> x ; bonus_rolls 0 dropped (default)
    * enchant_with_levels "treasure": true -> "options": "#minecraft:on_random_loot" (pre-1.21 leftover)
    * entity predicates: field form -> sub-predicate map
        type -> minecraft:entity_type, flags -> minecraft:flags, vehicle -> minecraft:vehicle (recursive), ...
        legacy {"on_fire": b} -> {"minecraft:flags": {"is_on_fire": b}}
  advancements
    * trigger "entity"/"player": plain entity predicate or condition list -> single loot condition
      (plain predicate is wrapped in minecraft:entity_properties, entity "this")
    * damage source predicate: legacy is_projectile/is_fire/... -> "tags" [{id: "#minecraft:is_projectile", expected}]
      direct_entity/source_entity converted as entity predicates
    * recipe_unlocked "recipe" -> "recipes"
    * item predicate legacy "tag": t -> "items": "#t", "item": i -> "items": i
    * display.background "ns:textures/x.png" -> "ns:x" (ClientAsset.ResourceTexture id)
  recipes
    * stonecutting top-level "count" -> result.count
    * blasting/smoking: 26.4 divides cookingtime by the furnace speed multiplier (2.0 for blast
      furnace/smoker, data/minecraft/context_float_provider/cooking/*), so cookingtime becomes the
      matching smelting recipe's time (vanilla raw_iron blasting 100 -> 200)
  trade_set "amount" float -> int ; tags: minecraft:entity_type/freeze_immune_entity_types ->
  immune_to_freezing (file rename)
"""
import copy
import json
import os
import sys

WARN = []
CONDITION_TYPES = {
    "inverted", "any_of", "all_of", "random_chance", "random_chance_with_enchanted_bonus",
    "entity_properties", "killed_by_player", "entity_scores", "match_block", "match_tool",
    "table_bonus", "survives_explosion", "damage_source_properties", "location_check",
    "weather_check", "time_check", "int_value_check", "float_value_check",
    "enchantment_active_check", "environment_attribute_check",
    # legacy names (converted)
    "block_state_property", "reference", "value_check",
}
INT_KEYS_BY_FUNCTION = {"set_count": ["count"], "enchant_with_levels": ["levels"]}
FLOAT_KEYS_BY_FUNCTION = {"enchanted_count_increase": ["count"], "set_damage": ["damage"]}
ENTITY_PRED_KEYS = {
    "type": "minecraft:entity_type", "distance": "minecraft:distance", "movement": "minecraft:movement",
    "location": "minecraft:location", "stepping_on": "minecraft:stepping_on",
    "movement_affected_by": "minecraft:movement_affected_by", "effects": "minecraft:effects",
    "nbt": "minecraft:nbt", "flags": "minecraft:flags", "equipment": "minecraft:equipment",
    "periodic_tick": "minecraft:periodic_tick", "vehicle": "minecraft:vehicle",
    "passenger": "minecraft:passenger", "targeted_entity": "minecraft:targeted_entity",
    "team": "minecraft:team", "slots": "minecraft:slots", "components": "minecraft:components",
    "predicates": "minecraft:predicates",
}
RECURSIVE_ENTITY_KEYS = {"minecraft:vehicle", "minecraft:passenger", "minecraft:targeted_entity"}
LEGACY_DAMAGE_FLAGS = {
    "is_projectile": "#minecraft:is_projectile", "is_explosion": "#minecraft:is_explosion",
    "bypasses_armor": "#minecraft:bypasses_armor", "bypasses_invulnerability": "#minecraft:bypasses_invulnerability",
    "bypasses_magic": "#minecraft:bypasses_effects", "is_fire": "#minecraft:is_fire",
    "is_magic": "#minecraft:witch_resistant_to", "is_lightning": "#minecraft:is_lightning",
}

CUR = [""]


def warn(msg):
    WARN.append(f"{CUR[0]}: {msg}")


def short(t):
    return t.split(":", 1)[1] if isinstance(t, str) and t.startswith("minecraft:") else t


def front(d, key, value):
    """Return a new dict with key first."""
    out = {key: value}
    for k, v in d.items():
        if k != key:
            out[k] = v
    return out


# ---------------------------------------------------------------- numbers
def num_int(v, where):
    if isinstance(v, bool):
        return v
    if isinstance(v, float):
        if v.is_integer():
            return int(v)
        warn(f"non-integer {v} in int provider {where}")
        return v
    if isinstance(v, int) or isinstance(v, str):
        return v
    if isinstance(v, dict):
        if "type" not in v and set(v) == {"min", "max"}:  # old untyped fallback = uniform
            v = {"type": "minecraft:uniform", **v}
        t = short(v.get("type"))
        if t == "constant" and set(v) <= {"type", "value"}:
            return num_int(v["value"], where)
        if t == "uniform":
            return {**v, "min": num_int(v["min"], where), "max": num_int(v["max"], where)}
        if t == "binomial":
            return {**v, "n": num_int(v["n"], where), "p": num_float(v["p"], where)}
        warn(f"unhandled int provider {v} at {where}")
    return v


def num_float(v, where):
    if isinstance(v, (int, float)) and not isinstance(v, bool):
        return v
    if isinstance(v, dict):
        if "type" not in v and set(v) == {"min", "max"}:  # old untyped fallback = uniform
            v = {"type": "minecraft:uniform", **v}
        t = short(v.get("type"))
        if t == "constant" and set(v) <= {"type", "value"}:
            return v["value"]
        if t == "uniform":
            return {**v, "min": num_float(v["min"], where), "max": num_float(v["max"], where)}
        warn(f"unhandled float provider {v} at {where}")
    return v


# ---------------------------------------------------------------- predicates
def conv_entity_pred(p):
    if not isinstance(p, dict):
        return p
    out = {}
    for k, v in p.items():
        if k == "on_fire":  # pre-1.13 style "properties": {"on_fire": true}
            out.setdefault("minecraft:flags", {})["is_on_fire"] = v
            continue
        if k == "type_specific" and isinstance(v, dict):
            sub = dict(v)
            t = short(sub.pop("type", None))
            out[f"minecraft:type_specific/{t}"] = sub
            warn(f"type_specific entity predicate converted best-effort ({t})")
            continue
        nk = ENTITY_PRED_KEYS.get(k, k)
        if nk in RECURSIVE_ENTITY_KEYS:
            v = conv_entity_pred(v)
        if nk == k and ":" not in k:
            warn(f"unknown entity predicate key {k}")
        if nk in ("minecraft:location", "minecraft:stepping_on", "minecraft:movement_affected_by",
                  "minecraft:equipment", "minecraft:effects", "minecraft:slots", "minecraft:movement"):
            warn(f"entity sub-predicate {nk} copied unchanged - verify")
        out[nk] = v
    return out


def conv_damage_source(p):
    if not isinstance(p, dict):
        return p
    out = {}
    tags = list(p.get("tags", []))
    for k, v in p.items():
        if k in LEGACY_DAMAGE_FLAGS:
            tags.append({"id": LEGACY_DAMAGE_FLAGS[k], "expected": v})
        elif k in ("direct_entity", "source_entity"):
            out[k] = conv_entity_pred(v)
        elif k == "tags":
            pass
        else:
            out[k] = v
    for t in tags:
        if isinstance(t, dict) and isinstance(t.get("id"), str) and not t["id"].startswith("#"):
            t["id"] = "#" + t["id"]  # TagPredicate id is a HolderSet now
    if tags:
        out["tags"] = tags
    return out


def conv_damage(p):  # DamagePredicate
    if not isinstance(p, dict):
        return p
    out = dict(p)
    if "type" in out:
        out["type"] = conv_damage_source(out["type"])
    if "source_entity" in out:
        out["source_entity"] = conv_entity_pred(out["source_entity"])
    return out


def conv_item_pred(p):
    if not isinstance(p, dict):
        return p
    out = dict(p)
    if "tag" in out:
        t = out.pop("tag")
        out = front(out, "items", "#" + t)
    if "item" in out:
        out = front(out, "items", out.pop("item"))
    return out


def conv_condition(c):
    """Convert one loot condition (dict or string reference)."""
    if isinstance(c, str):
        return c
    if not isinstance(c, dict):
        return c
    c = dict(c)
    if "condition" in c and isinstance(c["condition"], str) and "type" not in c:
        c = front(c, "type", c.pop("condition"))
    t = short(c.get("type"))
    if t == "block_state_property":
        n = {"type": "minecraft:match_block"}
        if "block" in c:
            n["blocks"] = c["block"]
        if "properties" in c:
            n["state"] = c["properties"]
        extra = set(c) - {"type", "block", "properties"}
        if extra:
            warn(f"block_state_property extra keys {extra}")
        return n
    if t == "reference":
        return c["name"]
    if t == "value_check":
        warn("value_check converted to int_value_check - verify")
        c["type"] = "minecraft:int_value_check"
    if t in ("any_of", "all_of"):
        c["terms"] = [conv_condition(x) for x in c.get("terms", [])]
    if t == "inverted":
        c["term"] = conv_condition(c["term"])
    if t == "entity_properties":
        if "properties" in c and "predicate" not in c:
            c["predicate"] = c.pop("properties")
        if "predicate" in c:
            c["predicate"] = conv_entity_pred(c["predicate"])
    if t == "match_tool" and "predicate" in c:
        c["predicate"] = conv_item_pred(c["predicate"])
    if t == "damage_source_properties" and "predicate" in c:
        c["predicate"] = conv_damage_source(c["predicate"])
    if t == "random_chance" and "chance" in c:
        c["chance"] = num_float(c["chance"], "random_chance.chance")
    return c


def merge_conditions(lst):
    lst = [conv_condition(x) for x in lst]
    if len(lst) == 1:
        return lst[0]
    return {"type": "minecraft:all_of", "terms": lst}


def pop_conditions(d):
    """Move legacy "conditions" list into "condition"; convert existing "condition"."""
    if "conditions" in d:
        lst = d.pop("conditions")
        if lst:
            d["condition"] = merge_conditions(lst)
    elif "condition" in d:
        d["condition"] = conv_condition(d["condition"])
    return d


# ---------------------------------------------------------------- loot functions
def conv_function(f):
    if isinstance(f, str):
        return f
    if isinstance(f, list):
        return [conv_function(x) for x in f]
    f = dict(f)
    if "function" in f and "type" not in f:
        f = front(f, "type", f.pop("function"))
    # "condition" inside a function is always a nested condition now
    if "conditions" in f:
        lst = f.pop("conditions")
        if lst:
            f["condition"] = merge_conditions(lst)
    elif "condition" in f:
        f["condition"] = conv_condition(f["condition"])
    t = short(f.get("type"))
    for k in INT_KEYS_BY_FUNCTION.get(t, []):
        if k in f:
            f[k] = num_int(f[k], f"{t}.{k}")
    for k in FLOAT_KEYS_BY_FUNCTION.get(t, []):
        if k in f:
            f[k] = num_float(f[k], f"{t}.{k}")
    if t == "enchant_with_levels" and "treasure" in f:
        tr = f.pop("treasure")
        if tr and "options" not in f:
            f["options"] = "#minecraft:on_random_loot"
    if t == "sequence":
        f["functions"] = [conv_function(x) for x in f.get("functions", [])]
    if t == "filtered":
        warn("filtered function: inner modifiers not converted")
    return f


def conv_modifier_holder(d):
    """legacy "functions": [..] -> "modifier"."""
    if "functions" in d:
        lst = [conv_function(x) for x in d.pop("functions")]
        if lst:
            d["modifier"] = lst[0] if len(lst) == 1 else lst
    elif "modifier" in d:
        d["modifier"] = conv_function(d["modifier"])
    return d


def conv_entry(e):
    e = dict(e)
    order = list(e.keys())
    pop_conditions(e)
    conv_modifier_holder(e)
    if "children" in e:
        e["children"] = [conv_entry(x) for x in e["children"]]
    t = short(e.get("type"))
    if t == "tag" and "name" in e and "items" not in e:
        e["items"] = "#" + e.pop("name")
    if t == "loot_table" and "name" in e and "value" not in e:
        e["value"] = e.pop("name")
    return reorder(e, order)


def reorder(d, old_order):
    """Place converted keys in the slot of their legacy name so diffs stay readable."""
    ren = {"conditions": "condition", "functions": "modifier", "function": "type"}
    out = {}
    for k in old_order:
        nk = ren.get(k, k)
        if nk in d and nk not in out:
            out[nk] = d[nk]
    for k, v in d.items():
        if k not in out:
            out[k] = v
    return out


def conv_pool(p):
    p = dict(p)
    order = list(p.keys())
    pop_conditions(p)
    conv_modifier_holder(p)
    p["entries"] = [conv_entry(x) for x in p.get("entries", [])]
    if "rolls" in p:
        p["rolls"] = num_int(p["rolls"], "rolls")
    if "bonus_rolls" in p:
        br = num_float(p["bonus_rolls"], "bonus_rolls")
        if br == 0:
            del p["bonus_rolls"]
        else:
            p["bonus_rolls"] = br
    return reorder(p, order)


def conv_loot_table(d):
    d = dict(d)
    order = list(d.keys())
    if "pools" in d:
        d["pools"] = [conv_pool(x) for x in d["pools"]]
    conv_modifier_holder(d)
    return reorder(d, order)


# ---------------------------------------------------------------- advancements
def conv_ctx_predicate(v):
    """Old ContextAwarePredicate: list of conditions, or a plain entity predicate (dict)."""
    if isinstance(v, list):
        return merge_conditions(v) if v else None
    if isinstance(v, str):
        return v
    if isinstance(v, dict):
        if short(v.get("type")) in CONDITION_TYPES and ("entity" in v or "terms" in v or "term" in v or short(v["type"]) in ("killed_by_player", "survives_explosion")):
            return conv_condition(v)  # already a condition
        if "condition" in v:
            return conv_condition(v)
        return {"type": "minecraft:entity_properties", "entity": "this", "predicate": conv_entity_pred(v)}
    return v


RECIPE_IDS = set()
RECIPE_ID_FIXES = (("amethyst", "amythest"), ("dragonarmor_dragonsteel_", "dragonarmor_dragon_steel_"))


def fix_recipe_id(rid):
    """26.4 resolves recipe_unlocked "recipes" as a HolderSet: a dangling id breaks the advancement.
    Repair the known upstream typos (only when the corrected id exists)."""
    if not isinstance(rid, str) or not RECIPE_IDS:
        return rid
    full = rid if ":" in rid else "minecraft:" + rid
    if full in RECIPE_IDS or not full.startswith("iceandfire:"):
        return rid
    for a, b in RECIPE_ID_FIXES:
        cand = full.replace(a, b)
        if cand in RECIPE_IDS:
            return cand
    warn(f"recipe {rid} does not exist")
    return rid


def conv_advancement(d):
    d = dict(d)
    rw = d.get("rewards")
    if isinstance(rw, dict) and isinstance(rw.get("recipes"), list):
        rw["recipes"] = [fix_recipe_id(r) for r in rw["recipes"]]
    disp = d.get("display")
    if isinstance(disp, dict):
        bg = disp.get("background")
        if isinstance(bg, str):
            ns, _, path = bg.rpartition(":")
            ns = ns or "minecraft"
            if path.startswith("textures/") and path.endswith(".png"):
                disp["background"] = f"{ns}:{path[len('textures/'):-len('.png')]}"
        icon = disp.get("icon")
        if isinstance(icon, dict) and "item" in icon and "id" not in icon:
            disp["icon"] = front(icon, "id", icon.pop("item"))
    for name, crit in d.get("criteria", {}).items():
        cond = crit.get("conditions")
        if not isinstance(cond, dict):
            continue
        trig = short(crit.get("trigger"))
        for k in ("player", "entity", "parent", "partner", "child", "villager", "zombie", "projectile",
                  "shooter", "source", "bystander", "lightning", "victims"):
            if k in cond:
                if k == "victims":
                    cond[k] = [conv_ctx_predicate(x) for x in cond[k]]
                else:
                    nv = conv_ctx_predicate(cond[k])
                    if nv is None:
                        del cond[k]
                    else:
                        cond[k] = nv
        if "damage" in cond:
            cond["damage"] = conv_damage(cond["damage"])
        if "killing_blow" in cond:
            cond["killing_blow"] = conv_damage_source(cond["killing_blow"])
        if trig == "recipe_unlocked" and "recipe" in cond and "recipes" not in cond:
            cond["recipes"] = cond.pop("recipe")
        if trig == "recipe_unlocked" and "recipes" in cond:
            r = cond["recipes"]
            cond["recipes"] = [fix_recipe_id(x) for x in r] if isinstance(r, list) else fix_recipe_id(r)
        if "items" in cond and isinstance(cond["items"], list):
            cond["items"] = [conv_item_pred(x) for x in cond["items"]]
        if "item" in cond and isinstance(cond["item"], dict):
            cond["item"] = conv_item_pred(cond["item"])
    return d


# ---------------------------------------------------------------- recipes
def conv_recipe(d, path, smelting_times):
    d = dict(d)
    t = short(d.get("type"))
    if t == "stonecutting" and "count" in d:
        c = d.pop("count")
        res = d.get("result")
        if isinstance(res, dict):
            if "count" in res and res["count"] != c:
                warn(f"stonecutting count conflict {c} vs {res['count']}")
            else:
                res["count"] = c
        elif isinstance(res, str):
            d["result"] = {"id": res, "count": c}
    if t in ("blasting", "smoking"):
        key = (json.dumps(d.get("ingredient"), sort_keys=True), json.dumps(d.get("result"), sort_keys=True))
        st = smelting_times.get(key)
        if st is None:
            if d.get("cookingtime", 0) <= 100:
                warn(f"{t} recipe without smelting counterpart; cookingtime left at {d.get('cookingtime')} (26.4 halves it)")
        elif d.get("cookingtime") != st:
            d["cookingtime"] = st
    return d


def collect_smelting_times(root):
    times = {}
    rdir = os.path.join(root, "iceandfire", "recipe")
    for dp, _, fn in os.walk(rdir):
        for f in fn:
            if f.endswith(".json"):
                d = json.load(open(os.path.join(dp, f)))
                if short(d.get("type")) == "smelting":
                    key = (json.dumps(d.get("ingredient"), sort_keys=True), json.dumps(d.get("result"), sort_keys=True))
                    times[key] = d.get("cookingtime", 200)
    return times


# ---------------------------------------------------------------- driver
SKIP_PARTS = ("/worldgen/", "/structure/", "/structures/", "/neoforge/biome_modifier/", "/tags/worldgen/")
TAG_RENAMES = {
    "minecraft/tags/entity_type/freeze_immune_entity_types.json": "minecraft/tags/entity_type/immune_to_freezing.json",
}


def classify(rel):
    parts = rel.split("/")
    if len(parts) < 2:
        return None
    kind = parts[1]
    return kind


def dump(d):
    return json.dumps(d, indent=2, ensure_ascii=False) + "\n"


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    check = "--check" in sys.argv
    root = args[0] if args else os.path.join(os.path.dirname(__file__), "..", "iceandfire/src/main/resources/data")
    root = os.path.normpath(root)
    smelting = collect_smelting_times(root)
    for nsd in os.listdir(root):
        rdir = os.path.join(root, nsd, "recipe")
        for dp, _, fn in os.walk(rdir):
            for f in fn:
                if f.endswith(".json"):
                    RECIPE_IDS.add(f"{nsd}:" + os.path.relpath(os.path.join(dp, f), rdir)[:-5].replace(os.sep, "/"))
    changed = []
    counts = {}
    for old, new in TAG_RENAMES.items():
        op, np_ = os.path.join(root, old), os.path.join(root, new)
        if os.path.exists(op):
            changed.append(f"rename {old} -> {new}")
            if not check:
                if os.path.exists(np_):
                    a = json.load(open(op)); b = json.load(open(np_))
                    b["values"] = b.get("values", []) + [v for v in a.get("values", []) if v not in b.get("values", [])]
                    open(np_, "w").write(dump(b))
                    os.remove(op)
                else:
                    os.rename(op, np_)
    for dp, _, fn in os.walk(root):
        for f in sorted(fn):
            if not f.endswith(".json"):
                continue
            path = os.path.join(dp, f)
            rel = os.path.relpath(path, root).replace(os.sep, "/")
            if any(s in "/" + rel for s in SKIP_PARTS):
                continue
            kind = classify(rel)
            CUR[0] = rel
            raw = open(path, encoding="utf-8").read()
            d = json.loads(raw)
            orig = copy.deepcopy(d)
            if kind == "loot_table":
                nd = conv_loot_table(d)
            elif kind == "advancement":
                nd = conv_advancement(d)
            elif kind == "recipe":
                nd = conv_recipe(d, rel, smelting)
            elif kind == "item_modifier":
                nd = conv_function(d)
            elif kind == "predicate":
                nd = merge_conditions(d) if isinstance(d, list) else conv_condition(d)
            elif kind == "trade_set":
                nd = dict(d)
                if "amount" in nd:
                    nd["amount"] = num_int(nd["amount"], "amount")
            elif kind == "villager_trade":
                nd = dict(d)
                for k in ("max_uses", "xp"):
                    if k in nd:
                        nd[k] = num_int(nd[k], k)
                for k in ("wants", "additional_wants"):
                    if isinstance(nd.get(k), dict) and "count" in nd[k]:
                        nd[k]["count"] = num_int(nd[k]["count"], k + ".count")
                if "merchant_predicate" in nd:
                    nd["merchant_predicate"] = conv_condition(nd["merchant_predicate"])
                if "given_item_modifiers" in nd:
                    lst = [conv_function(x) for x in nd.pop("given_item_modifiers")]
                    if lst:
                        nd["given_item_modifier"] = lst[0] if len(lst) == 1 else lst
            else:
                continue
            if json.dumps(nd) != json.dumps(orig):
                changed.append(rel)
                folder = "/".join(rel.split("/")[:3])
                counts[folder] = counts.get(folder, 0) + 1
                if not check:
                    open(path, "w", encoding="utf-8").write(dump(nd))
    for w in WARN:
        print("WARN", w)
    for k in sorted(counts):
        print(f"{counts[k]:5d} {k}")
    print(f"{len(changed)} file(s) {'would change' if check else 'changed'}")
    if check and changed:
        sys.exit(1)


if __name__ == "__main__":
    main()
