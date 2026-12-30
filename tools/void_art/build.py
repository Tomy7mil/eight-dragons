"""Everything of The Void that is not code: its body, the shades of whom it has eaten, stones, things, words and the empty world. python3 build.py [data]   (sounds.py makes the sounds)"""
import json, shutil, sys
from pathlib import Path
import numpy as np
from PIL import Image
sys.path.insert(0, str(Path(__file__).resolve().parent))
ROOT = Path(__file__).resolve().parents[2]; RES = ROOT / 'thevoid/src/main/resources'; ID = 'dragon_void'; A = RES / f'assets/{ID}'; D = RES / f'data/{ID}'
def w(p, o): p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(o, indent=1, ensure_ascii=False) + '\n')
def pic(a, p): p.parent.mkdir(parents=True, exist_ok=True); Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGBA').save(p, optimize=True)
hexc = lambda h: np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)


# ---------------------------------------------------------------- bodies
def body():
    import body as b
    r = b.the_void(); r.save(A)
    # its rags swing after it
    f = A / 'rigs/the_void.json'; f.write_text(json.dumps({**json.loads(f.read_text()), 'hang': r.hang}, separators=(',', ':')))
    for k in range(3): b.shard(k).save(A)
    # the same body in a skin that tears: only the pictures
    for k in (2, 3): b.the_void(False, k).save(A); (A / f'rigs/the_void_{k}.json').unlink()
    import shadow, bar
    r = shadow.the_shadow(); r.save(A); f = A / 'rigs/the_shadow.json'; f.write_text(json.dumps({**json.loads(f.read_text()), 'hang': r.hang}, separators=(',', ':')))
    shadow.crawler().save(A); shadow.needle().save(A); bar.main()


def shades():
    """the same bodies that they had, black, with a red light in what was bright"""
    for name, mod, src in (('zeus', 'olympus_wrath', 'olympus'), ('odin', 'olympus_wrath', 'olympus'), ('hondura', 'dragon_deep', 'deep')):
        q = ROOT / f'{src}/src/main/resources/assets/{mod}'; rig = json.loads((q / f'rigs/{name}.json').read_text()); im = np.array(Image.open(q / f'textures/entity/{name}.png').convert('RGBA'), float)
        l = im[..., :3] @ (0.3, 0.59, 0.11) / 255; l = np.clip((l - 0.05) / 0.9, 0, 1); dark = np.stack([10 + 62 * l ** 1.3, 9 + 50 * l ** 1.4, 14 + 66 * l ** 1.3], -1); out = np.dstack([dark, im[..., 3]]); pic(out, A / f'textures/entity/shade_{name}.png')
        g = q / f'textures/entity/{name}_glow.png'
        if g.exists():
            gl = np.array(Image.open(g).convert('RGBA'), float); v = gl[..., :3].max(-1) / 255; pic(np.dstack([190 + 65 * v, 24 + 70 * v ** 2, 20 + 50 * v ** 2, gl[..., 3]]), A / f'textures/entity/shade_{name}_glow.png')
        rig['glow'] = g.exists(); keep = {'zeus': 'clap', 'odin': 'throw', 'hondura': 'slam'}[name]
        rig['anims'] = {k: v for k, v in rig['anims'].items() if k in ('idle', 'walk', keep)}; p = A / f'rigs/shade_{name}.json'; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(rig, separators=(',', ':')))


# ---------------------------------------------------------------- stones and things
def grid(n=16): return np.mgrid[0:n, 0:n]
def wrapped(seed, scale, n=16):
    """noise that goes on at the border"""
    r = np.random.default_rng(seed); k = n // scale; g = r.random((k, k)); y, x = grid(n) / scale; y0, x0 = np.floor(y).astype(int), np.floor(x).astype(int); fy, fx = y - y0, x - x0; fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx); q = lambda a, b: g[(y0 + a) % k, (x0 + b) % k]
    return (q(0, 0) * (1 - fx) + q(0, 1) * fx) * (1 - fy) + (q(1, 0) * (1 - fx) + q(1, 1) * fx) * fy


def ramp(t, cols): c = np.array([hexc(h) for h in cols.split()]); i = np.clip((t * len(c)).astype(int), 0, len(c) - 1); return c[i]


def stones():
    base = 0.55 * wrapped(3, 8) + 0.3 * wrapped(4, 4) + 0.15 * wrapped(5, 2); stone = ramp(np.clip((base - 0.25) * 1.7, 0, 0.99), '0e0e14 15151e 1e1e29 292937 373748'); y, x = grid()
    # a cold edge here and there, as on something that has been polished by nobody
    lit = (np.abs(wrapped(9, 8) - 0.5) < 0.035); stone = np.where(lit[..., None], hexc('30303f'), stone); pic(np.dstack([stone, np.full((16, 16), 255.0)]), A / 'textures/block/void_stone.png')
    path = [(0, 3), (1, 3), (2, 4), (3, 4), (3, 5), (4, 6), (5, 6), (6, 7), (7, 7), (7, 8), (8, 9), (9, 9), (10, 10), (11, 10), (12, 11), (13, 11), (14, 12), (15, 12), (7, 6), (8, 5), (9, 4), (10, 4), (11, 3), (12, 2), (13, 2), (14, 1), (15, 0), (5, 7), (4, 8), (4, 9), (3, 10), (2, 11), (2, 12), (1, 13), (0, 14)]
    frames = []; glow = np.zeros((16, 16))
    for i, j in path: glow[j, i] = 1
    near = np.zeros((16, 16))
    for dj, di in ((0, 1), (1, 0), (0, -1), (-1, 0)): near = np.maximum(near, np.roll(glow, (dj, di), (0, 1)))
    for k in range(8):
        beat = 0.62 + 0.38 * np.sin(2 * np.pi * k / 8); a = stone.copy(); a = np.where((near > 0)[..., None], hexc('3a0a10') * (0.7 + 0.5 * beat), a); a = np.where((glow > 0)[..., None], hexc('8c1018') * (1 - beat) + hexc('ff4a3c') * beat, a); frames.append(np.dstack([a, np.full((16, 16), 255.0)]))
    pic(np.vstack(frames), A / 'textures/block/void_vein.png'); w(A / 'textures/block/void_vein.png.mcmeta', {'animation': {'frametime': 5, 'interpolate': True}})
    # the lamp: a cage of iron around a light that has nearly gone out
    for on in (0, 1):
        a = np.zeros((16, 16, 4)); a[..., 3] = 255; y, x = grid(); d = np.hypot(x - 7.5, y - 7.5); g = np.clip(1.25 - d / 7.5, 0, 1); a[..., :3] = ramp(np.clip(g * (1 if on else 0.55), 0, 0.99), 'c8ccd8 dfe4f2 eef2ff ffffff ffffff' if on else '14141c 1e1e2a 34343f 5a5a68 8c8c9c')
        bars = (x % 5 == 0) | (y % 5 == 0) | (x == 15) | (y == 15); edge = (x == 0) | (y == 0) | (x == 15) | (y == 15); a[..., :3] = np.where(bars[..., None], ramp(np.clip(0.3 + 0.5 * wrapped(12, 4), 0, 0.99), '1c1c22 2a2a32 3a3a44 4c4c58'), a[..., :3]); a[..., :3] = np.where((edge & ((x + y) % 5 == 0))[..., None], hexc('8a8a98'), a[..., :3]); pic(a, A / f'textures/block/last_lamp{"_on" if on else ""}.png')
    for n in ('void_stone', 'void_vein'): w(A / f'blockstates/{n}.json', {'variants': {'': [{'model': f'{ID}:block/{n}', **({'y': r} if r else {})} for r in (0, 90, 180, 270)]}}); w(A / f'models/block/{n}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{ID}:block/{n}'}})
    w(A / 'blockstates/last_lamp.json', {'variants': {'lit=false': {'model': f'{ID}:block/last_lamp'}, 'lit=true': {'model': f'{ID}:block/last_lamp_on'}}})
    for q in ('', '_on'):
        tex = {'l': f'{ID}:block/last_lamp{q}', 's': f'{ID}:block/void_stone', 'particle': f'{ID}:block/void_stone'}; f = lambda t, uv=None: {k: {'texture': t, **({'uv': uv} if uv else {})} for k in ('north', 'south', 'east', 'west', 'up', 'down')}
        w(A / f'models/block/last_lamp{q}.json', {'parent': 'minecraft:block/block', 'textures': tex, 'elements': [{'from': [2, 0, 2], 'to': [14, 2, 14], 'faces': f('#s')}, {'from': [4, 2, 4], 'to': [12, 12, 12], 'faces': f('#l', [0, 0, 16, 16])}, {'from': [3, 12, 3], 'to': [13, 14, 13], 'faces': f('#s')}, {'from': [6, 14, 6], 'to': [10, 16, 10], 'faces': f('#s')}]})


def things():
    # a splinter of black iron with something red that runs through it
    rows = ['................', '...........#a...', '..........#ab#..', '.........#abb#..', '........#abrc#..', '.......#abrc#...', '......#abrrc#...', '.....##brcc#....', '....#abrRc#.....', '...#abrRrc#.....', '..#abbrrc#......', '..#abrcc#.......', '..#bccc#........', '...####.........', '................', '................']
    pal = {'#': '07070b', 'a': '6a6a80', 'b': '34343f', 'c': '1c1c26', 'r': 'b01822', 'R': 'ff5a48'}; a = np.zeros((16, 16, 4))
    for j, r in enumerate(rows):
        for i, c in enumerate(r):
            if c != '.': a[j, i] = (*hexc(pal[c]), 255)
    pic(a, A / 'textures/item/void_shard.png')
    # a small white star in a claw of night
    y, x = grid(); cx, cy = 7.5, 7.0; dx, dy = np.abs(x - cx), np.abs(y - cy); d = np.hypot(dx, dy); a = np.zeros((16, 16, 4)); ray = ((dx < 1) & (dy < 6.6)) | ((dy < 1) & (dx < 6.6)); core = d < 3; diag = (np.abs(dx - dy) < 0.6) & (d < 4.6)
    def put(m, h): a[m] = (*hexc(h), 255)
    put(diag, '8fa4e0'); put(ray, 'b8c8f8'); put(ray & (d < 5), 'dfe8ff'); put(core, 'f4f7ff'); put(d < 1.9, 'ffffff')
    claw = [(3, 10), (3, 11), (4, 12), (5, 13), (6, 14), (7, 14), (8, 14), (9, 14), (10, 13), (11, 12), (12, 11), (12, 10), (2, 9), (13, 9), (2, 8), (13, 8), (7, 13), (8, 13), (7, 15), (8, 15), (6, 13), (9, 13)]
    for i, j in claw: a[j, i] = (*hexc('16161f' if (i + j) % 2 else '2c2c3a'), 255)
    for i, j in ((3, 9), (12, 9), (4, 11), (11, 11)): a[j, i] = (*hexc('5a5a70'), 255)
    pic(a, A / 'textures/item/last_star.png')
    for n in ('void_shard', 'last_star'): w(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': f'{ID}:item/{n}'}}); w(A / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{ID}:item/{n}'}})


# ---------------------------------------------------------------- the world and what is said of it
def data():
    dark = {'can_set_spawn': 'never', 'can_sleep': 'never', 'destroy_on_use': False, 'error_message': {'translate': 'message.dragon_void.bed'}}
    w(D / 'dimension_type/void.json', {'ambient_light': 0.0, 'cardinal_light': 'default', 'coordinate_scale': 1.0, 'has_ceiling': False, 'has_ender_dragon_fight': False, 'has_fixed_time': True, 'has_skylight': False, 'height': 256, 'logical_height': 256, 'min_y': 0, 'infiniburn': '#minecraft:infiniburn_overworld', 'monster_spawn_block_light_limit': 0, 'monster_spawn_light_level': 0, 'skybox': 'none', 'attributes': {
        'minecraft:gameplay/bed_rule': dark, 'minecraft:gameplay/straw_bed_rule': dark, 'minecraft:gameplay/can_start_raid': False, 'minecraft:gameplay/sky_light_level': 0.0, 'minecraft:visual/ambient_light_color': '#3c3c4a', 'minecraft:visual/sky_light_color': '#000000', 'minecraft:visual/sky_light_factor': 0.0, 'minecraft:visual/fog_start_distance': 14.0, 'minecraft:visual/fog_end_distance': 118.0, 'minecraft:visual/cloud_height': 100000.0}})
    w(D / 'dimension/void.json', {'type': f'{ID}:void', 'generator': {'type': 'minecraft:flat', 'settings': {'structure_overrides': [], 'layers': [], 'lakes': False, 'features': False, 'biome': f'{ID}:nothing'}}})
    w(D / 'worldgen/biome/nothing.json', {'has_precipitation': False, 'temperature': 0.5, 'downfall': 0.0, 'carvers': [], 'features': [], 'effects': {'water_color': '#0a0a12'}, 'attributes': {'minecraft:visual/fog_color': '#040407', 'minecraft:visual/sky_color': '#000000', 'minecraft:visual/water_fog_color': '#020204', 'minecraft:audio/ambient_sounds': {'loop': f'{ID}:drone'}}})
    me = [f'{ID}:the_void']
    for p, v in {'c/tags/entity_type/bosses': me, 'dragon_heroes/tags/entity_type/firm': me, 'dragon_heroes/tags/entity_type/titans': me, 'curios/tags/item/charm': [f'{ID}:last_star'], 'dragon_heroes/tags/entity_type/no_level': [f'{ID}:shade', f'{ID}:husk', f'{ID}:crawler'], 'dragon_heroes/tags/entity_type/no_rim': [f'{ID}:shade', f'{ID}:husk', f'{ID}:crawler', f'{ID}:the_void'], 'dragon_motion/tags/entity_type/quiet_hearts': [f'{ID}:shade', f'{ID}:the_void']}.items(): w(RES / f'data/{p}.json', {'values': v})
    adv = lambda icon, name, parent=None, frame='task', hidden=False: {**({'parent': parent} if parent else {}), 'display': {'icon': {'id': icon}, 'title': {'translate': f'advancements.{ID}.{name}.title'}, 'description': {'translate': f'advancements.{ID}.{name}.description'}, 'frame': frame, 'hidden': hidden, **({} if parent else {'background': f'{ID}:block/void_stone'})}, 'criteria': {'done': {'trigger': 'minecraft:impossible'}}}
    w(D / 'advancement/root.json', adv(f'{ID}:void_shard', 'root', hidden=True)); w(D / 'advancement/end.json', adv(f'{ID}:last_star', 'end', f'{ID}:root', 'challenge', True))
    import words; en, es = words.all_()
    said = {e: v for e, v in SAY().items()}
    for e, (a, b) in said.items(): en[f'subtitles.{ID}.{e}'] = a; es[f'subtitles.{ID}.{e}'] = b
    for l, q in (('en_us', en), ('es_es', es), ('es_mx', es)): w(A / f'lang/{l}.json', q)
    print(len(en), 'texts')


def SAY():
    import re, ast
    s = Path(__file__).with_name('sounds.py').read_text(); m = re.search(r'^SAY = (\{.*\})$', s, re.M); return ast.literal_eval(m.group(1))


if __name__ == '__main__':
    if len(sys.argv) < 2: body(); shades(); stones(); things()
    data()
