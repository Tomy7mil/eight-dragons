"""Clones the resources of the lightning element (Ice and Fire and SpartanFire) for a new element.

usage: resources.py <element>   (writes to elements/src/main/resources)
"""
import json
import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "elements/src/main/resources"
ELEMENTS = {"water": dict(colors=("abyssal", "turquoise", "coral", "pearl"), lily="tide_lily", blocks="soaked"),
            "plant": dict(colors=("verdant", "blossom", "autumn", "fungal"), lily="bramble_lily", blocks="overgrown"),
            "earth": dict(colors=("terracotta", "granite", "geode", "malachite"), lily="stone_lily", blocks="petrified"),
            "wind": dict(colors=("cirrus", "dusk", "zephyr", "tempest"), lily="breeze_lily", blocks="windswept"),
            "arcane": dict(colors=("midnight", "starlight", "astral", "nebula"), lily="star_lily", blocks="starlit")}
TAMED_ONLY = ("arcane",)  # neither caves nor roosts: its eggs come from the dragon of the End
SKIP = re.compile(r"banner|cooked_rice|(?<!dragon_)roost|bestiary|ponder|classic_weapons|iaf_legacy|gorgon|/lang/|textures/|sounds|dragon_horn|"
                  r"structure|worldgen/biome|dragon_cave_ores|spawn_dragon_skeleton|spartanfire.*weapon_traits|targets|damage_type/|"
                  r"storage_blocks/scales/dragon\.json|biome_modifier|villager_trade|worldgen|ice_dragon|fire_dragon")


def rename(s, e):
    cfg = ELEMENTS[e]
    old = ("electric", "amethyst", "copper", "black")
    s = s.replace("lightning_lily", cfg["lily"]).replace("crackled", cfg["blocks"])
    s = re.sub(r"(?<![a-z])(dragonegg|dragonscales?|armor|dragon_scales|scales)_(electric|amethyst|amythest|copper|black)(?![a-z])",
               lambda m: m[1] + "_" + cfg["colors"][old.index(m[2].replace("amythest", "amethyst"))], s)
    return re.sub(r"(?<![a-z])lightning(?!_rod|_bolt)", e, s)


def clone_tag(data, e):
    """Only the entries that belong to the element: tags of several mods are merged by the game."""
    def new(v):
        i = v["id"] if isinstance(v, dict) else v
        r = rename(i, e)
        return None if r == i else ({**v, "id": r} if isinstance(v, dict) else r)
    vals = [x for x in map(new, data.get("values", [])) if x]
    seen = []
    [seen.append(v) for v in vals if v not in seen]
    return {"values": seen} if seen else None


def main(e):
    cfg = ELEMENTS[e]
    count = 0
    for base in ("iceandfire/src/main/resources", "spartanfire/src/main/resources", "spartanfire/src/generated/resources"):
        base = ROOT / base
        for p in sorted(base.rglob("*.json")):
            rel = str(p.relative_to(base))
            if SKIP.search(rel) or "resourcepacks" in rel or e in TAMED_ONLY and "loot_table/chest" in rel:
                continue
            text = p.read_text("utf8")
            new_rel = rename(rel, e)
            if "/tags/" in rel:
                data = clone_tag(json.loads(text), e)
                if not data or re.search(r"tags/item/(armor|weapons)$", rel):
                    continue
                out = json.dumps(data, indent=2)
            elif new_rel != rel:
                out = rename(text, e)
            else:
                continue
            if "/tags/" in rel:
                d = json.loads(out)
                d["values"] = [v for v in d["values"] if "banner" not in str(v) and "cooked_rice" not in str(v)]
                if not d["values"]:
                    continue
                old = OUT / new_rel  # the elements share tags
                had = json.loads(old.read_text("utf8"))["values"] if old.exists() else []
                d["values"] = had + [v for v in d["values"] if v not in had]
                out = json.dumps(d, indent=2)
            t = OUT / new_rel
            t.parent.mkdir(parents=True, exist_ok=True)
            json.loads(out)
            t.write_text(out, "utf8")
            count += 1
    print(count, "files")


if __name__ == "__main__":
    main(sys.argv[1])
