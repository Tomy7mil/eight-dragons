"""What has a twin in the Nether gets its files from it as well: how a block is put together, what it drops, how it is made, in which tags it is. They are read from the jar of the game that the build leaves behind, and written with our names. Called by data.py."""
import json, re, shutil, zipfile
from pathlib import Path
import dyes

ROOT = Path(__file__).resolve().parents[2]; ID = 'dragon_aether'; RES = ROOT / 'aether/src/main/resources'; A = RES / f'assets/{ID}'; T = RES / 'data'; D = T / ID
JAR = zipfile.Path(next((ROOT / 'spartanweaponry/build/moddev/artifacts').glob('minecraft-patched-*-merged.jar'))); NAMES = JAR.root.namelist()
d = lambda n: f'{ID}:{n}'; m = lambda n: f'minecraft:{n}'; I = 'iceandfire:'
SPARTAN = 'spartan_weaponry_unofficial'


def put(path, what): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(what, indent=1, ensure_ascii=False) + '\n')
def read(path): f = JAR / path; return f.read_text() if f.exists() else None


# =========================================================================================== who is whose twin
def shapes(new, old, *kinds): return {f'{new}_{k}': f'{old}_{k}' for k in kinds}


BLOCKS = {'aetherrack': 'netherrack', 'aether_bricks': 'nether_bricks', 'cracked_aether_bricks': 'cracked_nether_bricks', 'chiseled_aether_bricks': 'chiseled_nether_bricks', 'azure_aether_bricks': 'red_nether_bricks', **shapes('aether_brick', 'nether_brick', 'stairs', 'slab', 'wall', 'fence'), **shapes('azure_aether_brick', 'red_nether_brick', 'stairs', 'slab', 'wall'),
    'whitestone': 'blackstone', **shapes('whitestone', 'blackstone', 'stairs', 'slab', 'wall'), 'silvered_whitestone': 'gilded_blackstone', 'polished_whitestone': 'polished_blackstone', **shapes('polished_whitestone', 'polished_blackstone', 'stairs', 'slab', 'wall', 'pressure_plate', 'button', 'bricks'), 'cracked_polished_whitestone_bricks': 'cracked_polished_blackstone_bricks', 'chiseled_polished_whitestone': 'chiseled_polished_blackstone', **shapes('polished_whitestone_brick', 'polished_blackstone_brick', 'stairs', 'slab', 'wall'),
    'sky_basalt_block': 'quartz_block', 'smooth_sky_basalt': 'smooth_quartz', 'chiseled_sky_basalt': 'chiseled_quartz_block', **shapes('sky_basalt', 'quartz', 'bricks', 'pillar', 'stairs', 'slab'), **shapes('smooth_sky_basalt', 'smooth_quartz', 'stairs', 'slab'), 'sky_basalt_ore': 'nether_quartz_ore', 'aether_silver_ore': 'nether_gold_ore', 'celestial_debris': 'ancient_debris', 'aetherite_block': 'netherite_block',
    'anima_sand': 'soul_sand', 'anima_soil': 'soul_soil', 'ice_column': 'basalt', 'polished_ice_column': 'polished_basalt', 'rime_block': 'magma_block', 'starstone': 'glowstone', 'weeping_snow': 'crying_obsidian', 'aether_anchor': 'respawn_anchor',
    **{f'{a}{n}_{k}': f'{a}{o}_{k}' for n, o in (('dawn', 'crimson'), ('dusk', 'warped')) for a, ks in (('', ('nylium', 'stem', 'hyphae', 'planks', 'stairs', 'slab', 'fence', 'fence_gate', 'door', 'trapdoor', 'pressure_plate', 'button', 'sign', 'wall_sign', 'hanging_sign', 'wall_hanging_sign', 'shelf')), ('stripped_', ('stem', 'hyphae'))) for k in ks},
    **{f'{n}_{k}': f'{o}_{q}' for n, o in (('dawn', 'crimson'), ('dusk', 'warped')) for k, q in (('sprout', 'fungus'), ('grass', 'roots'))}, 'dusk_blades': 'nether_sprouts', 'dawn_fringe': 'weeping_vines', 'dawn_fringe_plant': 'weeping_vines_plant', 'dusk_spiral': 'twisting_vines', 'dusk_spiral_plant': 'twisting_vines_plant',
    'frost_wart': 'nether_wart', 'frost_wart_block': 'nether_wart_block', 'dawn_frond': 'nether_wart_block', 'dusk_frond': 'warped_wart_block', 'dawn_fanal': 'shroomlight', 'dusk_fanal': 'shroomlight',
    'white_fire': 'soul_fire', 'aether_torch': 'soul_torch', 'aether_wall_torch': 'soul_wall_torch', 'aether_lantern': 'soul_lantern', 'daystar': 'beacon', 'aether_portal': 'nether_portal'}
BLOCKS['eternal_ice'] = 'obsidian'
# what the Nether does not have: stairs, slabs and a wall of the rock itself. They are put together like others
MORE = {'aetherrack_stairs': ('nether_brick_stairs', 'nether_bricks', 'aetherrack'), 'aetherrack_slab': ('nether_brick_slab', 'nether_bricks', 'aetherrack'), 'aetherrack_wall': ('nether_brick_wall', 'nether_bricks', 'aetherrack')}
ITEMS = {k: v for k, (v, _) in dyes.I.items() if not k.endswith("_in_hand")}
NO_ITEM = {*(f'{n}_wall{k}_sign' for n in ('dawn', 'dusk') for k in ('', '_hanging')), 'white_fire', 'aether_portal', 'dawn_fringe_plant', 'dusk_spiral_plant', 'aether_wall_torch'}
# twins that are something of Ice and Fire, or that have none here
ELSE = {'minecraft:gold_ingot': I + 'silver_ingot', 'minecraft:gold_nugget': I + 'silver_nugget', 'minecraft:gold_block': I + 'silver_block', 'minecraft:golden_apple': m('golden_apple')}


def ids():
    out = {m(o): d(n) for n, o in reversed(list({**BLOCKS, **ITEMS}.items())) if o}; out.pop(m('music_disc_pigstep'), None); out.update({f'{SPARTAN}:{o}': f'spartanfire:{n}' for n, o in SPARTAN_NAMES.items()}); return out


SPARTAN_NAMES = {}
for f in sorted((ROOT / 'spartanweaponry/src/main/resources/assets' / SPARTAN / 'items').glob('*netherite*.json')):
    if not f.stem.endswith(('arrow', 'bolt')): SPARTAN_NAMES['aetherite_' + re.sub('_?netherite_?|_?strengthened', '', f.stem)] = f.stem


def pictures(own={}):
    """old picture -> new one; own: what this block has instead, where one old picture became several"""
    out = {}
    for new, (old, _, part) in dyes.twins().items():
        if part is None: out.setdefault(old, new)
    return {**out, **own}


# =========================================================================================== how they look
def swap(text, table):
    """every whole name in quotation marks that is in the table"""
    return re.sub(r'"(#?)([a-z0-9_.-]+:[a-z0-9_./-]+)"', lambda q: f'"{q[1]}{table.get(q[2], q[2])}"', text)


def source(name):
    """the text of a model, of the game or of Spartan Weaponry"""
    ns, path = name.split(':')
    if ns == 'minecraft': s = read(f'assets/minecraft/models/{path}.json'); return s and re.sub(r'"((?:block|item)/[a-z0-9_/]+)"', r'"minecraft:\1"', s)
    for base in ('main', 'generated'):
        f = ROOT / f'spartanweaponry/src/{base}/resources/assets/{ns}/models/{path}.json'
        if f.exists(): return f.read_text(encoding='utf-8-sig')
    return None


def model(ref, rename, table, home, folder):
    """copies a model that shows something of ours, and gives its new name; otherwise the old one"""
    s = source(ref)
    if s is None: return ref
    q = json.loads(s); q.pop('overrides', None); parent = model(q['parent'], rename, table, home, folder) if ':' in q.get('parent', '') and q['parent'].split(':')[0] in ('minecraft', SPARTAN) else q.get('parent')
    done = json.loads(swap(json.dumps({k: v for k, v in q.items() if k != 'parent'}), table))
    if parent == q.get('parent') and done == {k: v for k, v in q.items() if k != 'parent'}: return ref
    new = rename(ref.split(':')[1]); put(folder(new), {**({'parent': parent} if parent else {}), **done}); return home(new)


def models(text, rename, table, home=lambda n: d(n), folder=lambda n: A / f'models/{n}.json'):
    """the text of a state or of an item, with our models in it"""
    return swap(text, {ref: model(ref, rename, table, home, folder) for ref in set(re.findall(r'"((?:minecraft|' + SPARTAN + r'):(?:block|item)/[a-z0-9_/]+)"', text))})


def look():
    for n in ('blockstates', 'models', 'items'): shutil.rmtree(A / n, ignore_errors=True)
    def one(new, old, own, state=True, thing=True, words=None):
        words = words or [(old, new)]; table = pictures(own)
        def rename(path):
            folder, name = path.split('/', 1)
            for o, n in words:
                if o in name: return f'{folder}/{name.replace(o, n, 1)}'
            return f'{folder}/{new}_{name}'
        if state: put(A / f'blockstates/{new}.json', json.loads(models(read(f'assets/minecraft/blockstates/{old}.json'), rename, table)))
        if thing: put(A / f'items/{new}.json', json.loads(models(read(f'assets/minecraft/items/{old}.json'), rename, table)))
    b = lambda n: d('block/' + n); v = lambda n: m('block/' + n)
    own = {'dawn_frond': {v('nether_wart_block'): b('dawn_frond')}, 'frost_wart_block': {v('nether_wart_block'): b('frost_wart_block')}, 'dawn_fanal': {v('shroomlight'): b('dawn_fanal')}, 'dusk_fanal': {v('shroomlight'): b('dusk_fanal')}, 'daystar': {v('glass'): v('light_blue_stained_glass'), v('obsidian'): v('packed_ice')}}
    for new, old in BLOCKS.items(): one(new, old, own.get(new, {}), thing=new not in NO_ITEM)
    for new, (old, was, now) in MORE.items(): one(new, old, {v(was): b(now)}, words=[(old, new)])
    for new, old in ITEMS.items():
        if old and new not in BLOCKS: one(new, old, {}, state=False)
    # the slabs name the whole block that they become; it is ours too
    for f in (A / 'blockstates').glob('*_slab.json'):
        s = f.read_text(); base = next(n for n in (f.stem[:-5], f.stem[:-5] + 's', f.stem[:-5] + '_planks', f.stem[:-5] + '_block') if (A / f'blockstates/{n}.json').exists()); ref = json.loads((A / f'blockstates/{base}.json').read_text())['variants']; ref = next(iter(ref.values())); ref = (ref[0] if isinstance(ref, list) else ref)['model']
        q = json.loads(s); q['variants']['type=double'] = {'model': ref}; put(f, q)
    sp = RES / 'assets/spartanfire'; shutil.rmtree(sp / 'items', ignore_errors=True); shutil.rmtree(sp / 'models', ignore_errors=True); table = pictures()
    for new, old in SPARTAN_NAMES.items():
        text = (ROOT / f'spartanweaponry/src/main/resources/assets/{SPARTAN}/items/{old}.json').read_text(encoding='utf-8-sig')
        put(sp / f'items/{new}.json', json.loads(models(text, lambda p, new=new: 'item/' + (new + q[1] if (q := re.search('(_(?:blocking|throwing|firing|loaded|pulling_[0-9]))$', p)) else new), table, lambda n: 'spartanfire:' + n, lambda n: sp / f'models/{n}.json')))
    # everything that is named has to be there
    bad = []
    for f in [*A.glob('blockstates/*.json'), *A.glob('models/**/*.json'), *A.glob('items/*.json'), *sp.glob('models/**/*.json'), *sp.glob('items/*.json')]:
        for ref in re.findall(r'"((?:dragon_aether|spartanfire):[a-z0-9_/]+)"', f.read_text()):
            ns, p = ref.split(':'); base = A if ns == ID else sp
            if not (base / f'models/{p}.json').exists() and ref not in dyes.twins() and not (base / f'textures/{p}.png').exists() and not ref.endswith(('/aetherite', ':sky_basalt', ':aetherite')): bad.append(f'{f.name}: {ref}')
        left = [x for x in re.findall(r'"(?:minecraft|' + SPARTAN + r'):((?:block|item)/[a-z0-9_/]+)"', f.read_text()) if re.search('nether|crimson|warped|soul_|quartz|blackstone(?!$)', x) and 'trim' not in x]
        if left: bad.append(f'{f.name}: still {left[:3]}')
    return bad


# =========================================================================================== what they drop and how they are made
def drops():
    shutil.rmtree(D / 'loot_table/blocks', ignore_errors=True); table = {**ids(), **ELSE}
    for new, old in {**BLOCKS, **{n: q[0] for n, q in MORE.items()}}.items():
        s = read(f'data/minecraft/loot_table/blocks/{old}.json')
        if s is None: continue
        mine = {**table, m(old): d(new), m('blocks/' + old): d('blocks/' + new)}
        if new in ('dawn_frond', 'frost_wart_block', 'dawn_fanal', 'dusk_fanal'): mine[m(old)] = d(new)
        q = json.loads(swap(s, mine)); q.pop('random_sequence', None); put(D / f'loot_table/blocks/{new}.json', q)


def made():
    """All recipes whose result is a twin; and those of the game in which basalt does what quartz does, and starstone what glowstone does."""
    shutil.rmtree(D / 'recipe', ignore_errors=True); table = {**ids(), **ELSE, m('soul_fire_base_blocks'): d('white_fire_base'), m('crimson_stems'): d('dawn_stems'), m('warped_stems'): d('dusk_stems'), m('netherite_tool_materials'): d('aetherite_materials'), m('flint'): d('ice_flint'), m('obsidian'): m('blue_ice')}
    back = {v: k for k, v in table.items()}; count = 0; skipped = []; other = {d('frost_wart_block'), d('dawn_frond')}
    alike = {m('quartz'): d('sky_basalt'), m('quartz_block'): d('sky_basalt_block'), m('glowstone'): d('starstone'), m('glowstone_dust'): d('starstone_dust')}
    for path in sorted(n for n in NAMES if n.startswith('data/minecraft/recipe/') and n.endswith('.json') and '/brewing/' not in n):
        s = read(path); r = json.loads(s); name = path.split('/')[-1][:-5]; res = r.get('result'); res = res if isinstance(res, str) else (res or {}).get('id')
        if res is None or 'special' in r['type']: continue
        if res in table and res not in ELSE and table[res].split(':')[1] in {**BLOCKS, **ITEMS}:
            q = json.loads(swap(s, table)); text = json.dumps(q)
            if 'dawn_frond' in text: q = json.loads(text.replace('dawn_frond', 'frost_wart_block'))
            new = name
            for o, n in sorted(((k.split(':')[1], v.split(':')[1]) for k, v in table.items() if v.startswith(ID)), key=lambda e: -len(e[0])):
                if re.search(rf'(^|_from_|_){re.escape(o)}($|_)', new): new = re.sub(rf'(^|_from_|_){re.escape(o)}($|_)', lambda k: k[1] + '\0' + n.replace('_', '\1') + '\0' + k[2], new, count=1)
            put(D / ('recipe/' + new.replace('\0', '').replace('\1', '_') + '.json'), q); count += 1
        elif any(f'"{a}"' in s for a in alike) and res not in alike:
            q = swap(s, alike)
            # where both are asked for in the same recipe, it stays as it is
            if q != s: put(D / f'recipe/{name}_from_{"starstone" if "starstone" in q else "sky_basalt"}.json', json.loads(q)); count += 1
    for base in ('main', 'generated'):
        for f in sorted((ROOT / f'spartanweaponry/src/{base}/resources/data/{SPARTAN}/recipe').glob('*netherite*.json')):
            if re.search('arrow|bolt', f.stem): continue
            q = json.loads(swap(f.read_text(encoding='utf-8-sig'), {**ids(), 'c:ingots/netherite': 'c:ingots/aetherite', m('netherite_upgrade_smithing_template'): d('aetherite_upgrade_smithing_template')})); put(D / f"recipe/spartan/{q['result']['id'].split(':')[1]}.json", q); count += 1
    return count


# =========================================================================================== tags
SKIP = {'block': 'piglin_repellents guarded_by_piglins hoglin_repellents soul_fire_base_blocks infiniburn_nether infiniburn_overworld infiniburn_end nether_portal_frame crimson_stems warped_stems base_stone_nether wither_summon_base_blocks strider_warm_blocks gold_ores portals fire supports_crimson_fungus supports_warped_fungus supports_crimson_roots supports_warped_roots supports_nether_sprouts supports_nether_wart nylium triggers_ambient_dried_ghast_block_sounds'.split(),
    'item': 'piglin_loved piglin_repellents piglin_safe_armor piglin_food soul_fire_base_blocks crimson_stems warped_stems non_flammable_wood gold_ores netherite_tool_materials repairs_netherite_armor strider_food strider_tempt_items hoglin_food trim_materials beacon_payment_items skulls'.split()}


def tag(path, values, replace=False): put(T / f'{path}.json', {**({'replace': True} if replace else {}), 'values': values})


def tags():
    """What a twin of the game is in, we are in; except where the Nether itself is meant."""
    mine = {'block': BLOCKS, 'item': {**{k: v for k, v in BLOCKS.items() if k not in NO_ITEM}, **{k: v for k, v in ITEMS.items() if v}}}; out = {}
    for ns in ('minecraft', 'c'):
        for kind in ('block', 'item'):
            inside = {}
            for path in (n for n in NAMES if n.startswith(f'data/{ns}/tags/{kind}/') and n.endswith('.json')): inside[path[len(f'data/{ns}/tags/{kind}/'):-5]] = [v if isinstance(v, str) else v['id'] for v in json.loads(read(path))['values']]
            for t, values in inside.items():
                if t in SKIP[kind] or ns == 'c' and re.search('netherite|quartz|gold|glowstone|obsidian|netherrack|nether_star|nether_wart|blaze|hidden|ore_rates|dusts|gems|ores|soul|flint', t): continue
                here = [d(n) for n, o in mine[kind].items() if m(o) in values] + [d(n) for n, q in MORE.items() if m(q[0]) in values]
                if here: out[f'{ns}/tags/{kind}/{t}'] = sorted(set(here))
    # the arms of Spartan Weaponry, and how one strikes with them
    for f in sorted((ROOT / f'spartanweaponry/src/generated/resources/data/{SPARTAN}/tags/item').glob('*.json')):
        values = json.loads(f.read_text(encoding='utf-8-sig'))['values']; here = [f'spartanfire:{n}' for n, o in SPARTAN_NAMES.items() if f'{SPARTAN}:{o}' in values]
        if here and f.stem != 'netherite_weapons': out[f'{SPARTAN}/tags/item/{f.stem}'] = here
    for n, o in SPARTAN_NAMES.items():
        f = ROOT / f'spartanweaponry/src/main/resources/data/{SPARTAN}/weapon_attributes/{o}.json'
        if f.exists(): put(T / f'spartanfire/weapon_attributes/{n}.json', json.loads(f.read_text(encoding='utf-8-sig')))
    return out
