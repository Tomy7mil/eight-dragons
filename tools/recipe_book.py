"""The recipe book: an advancement for each recipe of a mod, that shows it when the player holds what the recipe is about. The generators of the mods call unlock(); python3 tools/recipe_book.py does them all."""
import json, shutil
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MODS = dict(grimoires='dragon_grimoires', relics='dragon_relics', olympus='olympus_wrath', dungeons='dragon_dungeons', heroes='dragon_heroes', realms='dragon_realms', deep='dragon_deep', aether='dragon_aether', arsenal='dragon_arsenal', thevoid='dragon_void')
# what everybody carries says nothing about a recipe, unless there is nothing else in it
COMMON = {'minecraft:' + n for n in 'leather string stick paper iron_ingot gold_ingot gold_nugget copper_ingot redstone lapis_lazuli glass_pane glass_bottle iron_nugget feather bone wheat quartz stone_bricks campfire'.split()} | {'#minecraft:' + n for n in 'wool planks logs leaves stone_bricks'.split()} | {'dragon_relics:relic_dust', 'minecraft:white_wool', 'minecraft:black_wool', 'minecraft:red_wool'}


def things(recipe):
    """What goes into it, with how many of each."""
    if 'key' in recipe:
        cells = Counter(''.join(recipe['pattern'])); return [(recipe['key'][c], cells[c]) for c in recipe['key']]
    if 'ingredients' in recipe: return [(json.loads(i), n) for i, n in Counter(json.dumps(i) for i in recipe['ingredients']).items()]
    if 'template' in recipe: return [(recipe['template'], 1), (recipe['addition'], 1)]
    return [(recipe['ingredient'], 1)]


def about(recipe):
    """The ingredient that tells the recipe: something of these mods before something of the game, and what is asked for only once before what is asked for many times."""
    def rank(thing):
        what, n = thing; name = what[0] if isinstance(what, list) else what
        return name in COMMON, 'minecraft:' in name, n
    return min(things(recipe), key=rank)[0]


def unlock(mod, main={}):
    """main: recipe -> what shows it, where the rule above is not good enough."""
    ns = MODS[mod]; data = ROOT / f'{mod}/src/main/resources/data/{ns}'; out = data / 'advancement/recipes'; shutil.rmtree(out, ignore_errors=True)
    for f in sorted((data / 'recipe').rglob('*.json')):
        recipe, name = json.loads(f.read_text()), f.relative_to(data / 'recipe').with_suffix('').as_posix()
        if recipe['type'] in ('minecraft:brewing', 'iceandfire:dragonforge') or 'special' in recipe['type']: continue
        what = main.get(name, None) or about(recipe)
        has = {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': what}]}}; known = {'trigger': 'minecraft:recipe_unlocked', 'conditions': {'recipes': f'{ns}:{name}'}}
        when = {'neoforge:conditions': recipe['neoforge:conditions']} if 'neoforge:conditions' in recipe else {}
        p = out / f'{name}.json'; p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(json.dumps({**when, 'parent': 'minecraft:recipes/root', 'criteria': {'has': has, 'has_the_recipe': known}, 'requirements': [['has_the_recipe', 'has']], 'rewards': {'recipes': [f'{ns}:{name}']}}, indent=2) + '\n')


if __name__ == '__main__':
    for m in MODS: unlock(m)
