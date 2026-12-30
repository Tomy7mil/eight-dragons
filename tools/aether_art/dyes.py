"""The colours of the twins: everything in the Aether that has a twin in the Nether is the game's own drawing in other colours. The pictures are made when the game loads, from those that the player has
(dragonaether.client.Dye does what dye() does here); this file only writes the tables of colours. python3 dyes.py [sheet.png]

A dye is a list of materials, nearly always one. A material is a scale from dark to light: the brightness of a pixel says which colour it gets, so what was darker stays darker and the shading of the drawing is kept.
A second material is only for what is another thing in the picture (the grains in an ore, a flame, the steel of a lighter); it says which pixels are its own by hue, by how strong and how bright their colour is
(0 to 1), or by where they are in a tile (x0, y0, x1, y1 of sixteen). The last material takes all the rest. A material without a scale stays as it is. check() looks after all this and is run whenever the tables are written."""
import json, sys
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]; ASSETS = ROOT / 'aether/src/main/resources/assets'; ID = 'dragon_aether'
GAME = Path('work/eter/van/assets'); SPARTAN = ROOT / 'spartanweaponry/src/main/resources/assets'


def of(scale=None, hue=None, sat=None, val=None, box=None, tint=False):
    """scale: 'brightness:colour ...', or only colours, which are then laid from the darkest to the brightest pixel that they are for. tint: lies mixed with the main material, so it takes over the light of that one and brings only its colour"""
    return {k: v for k, v in dict(hue=hue, sat=sat, val=val, box=box, scale=scale, tint=tint or None).items() if v is not None}


C = '15:120f20 33:211d3c 50:2b2c55 70:394374 90:4e6096 115:7a90c2 138:7d93c5 170:a9bbe0 215:d4dff4 250:f2f7ff'   # aetherite, chosen by the owner up to 138; the light arms of Spartan Weaponry need the rest
ROCK = '38:9fb0c8 45:b9c6d8 52:cdd7e4 62:dde4ee 75:eaf0f7 92:f7fafd'; BRICK = '5c6c92 7f8fb2 9fadca bcc7dc d8e0ec'; SLATE = '5a6a86 7383a0 94a3bb b4c0d2 d3dce8 eef2f7'
BASALT = '120:0e0e12 165:1b1b21 200:2d2d35 225:42424c 250:6c6c78'; BASALTS = '200:141418 222:22222a 234:2f2f38 244:3d3d47 254:55555f'; CRYSTALS = '88:0e0e12 130:1a1a20 168:26262e 203:3a3a44 230:5c5c68'
FLINT = '23508f 4a80c4 7eb4ea aedafa daf2ff ffffff'; ICE = '5a92cc 78b0e0 98caf0 b8e0fa d8f2ff f6fdff'; COLUMN = '6ea6da 8cc0ea aad6f6 caeafd ecf9ff'; CYAN = '1e86b8 4cc4ec a4ecff f0feff'; STAR = '3f6cc0 6a9ce4 9cc8fa d0ecff ffffff'
DAWN = '7c2a50 a84468 d0667a ee947e fcc08a'; DUSK = '241c5c 38308a 5148b8 7266dc 9c92f4'; WART = '24508c 3a7cc0 64b0e4 a4dcfa'; DAWNB = 'b49aa8 cbb6be ddccce ece0dc'; DUSKB = '8a92c0 a2aad2 bac2e2 d6dcf0'; DAWNW = '6e3a48 8c4e58 aa666a c68478 dca68c'; DUSKW = '1e2250 2c3470 3e4a92 5464b0 7084cc'
GLIM = 'd85a3c f28a4c ffbc68 ffe29c fff8dc'; SNOW = 'b4c6e0 cad9ec dfe9f5 f1f6fc ffffff'; TEARS = '6470e0 8a80f4 b09cff'; ANIMA = '7f8a9e 99a4b6 b0bac8 c7cfd9 dbe1e6 f1f3f3'; ANIMAS = '6c7a90 8592a6 9ca8b8 b2bcc6 c6ced2'; MILK = '7fb2ec a2ccf6 c4e2fc e2f3ff ffffff'; WFIRE = '4c98f0 8cc8ff cceaff ffffff'
SILVER = '343a44 69727e a2abb8 d3d9e1 ffffff'; STEEL = '3c4866 5c6c8c 8494b0 b4c2d6'
red = dict(hue=(340, 16), sat=(0.44, 1)); crimson = dict(hue=(340, 16), sat=(0.72, 1)); glow = dict(hue=(10, 28), sat=(0.55, 1), val=(0.9, 1)); tears = dict(sat=(0.9, 1), val=(0.4, 1)); iron = dict(hue=(200, 250), sat=(0, 0.6), val=(0, 0.6))

DYES = {
    'rock': [of(ROCK)], 'brick': [of(BRICK)], 'azure': [of('1d2f6a 2a4590 3a5fb4 5580d0 7ba4e6')], 'slate': [of(SLATE)], 'silvered': [of('2a3244 5c6a80 e4edf7 ffffff', hue=(12, 62), sat=(0.82, 1)), of(SLATE)],
    'aetherite': [of(C)], 'template': [of('4a2f9c 7450d8 a684f8', hue=(170, 200), sat=(0.4, 1)), of(ROCK)], 'ice_flint': [of(FLINT)], 'ice_lighter': [of(box=(0, 0, 8, 9)), of(box=(0, 9, 7, 11)), of(FLINT)],
    'basalt': [of(BASALT)], 'basalt_blocks': [of(BASALTS)], 'basalt_ore': [of(CRYSTALS, sat=(0, 0.45)), of(ROCK)], 'silver_ore': [of(SILVER, hue=(16, 64), sat=(0.25, 1)), of(ROCK)],
    'dawn_floor': [of('a84468 d0667a ee947e fcc08a', tint=True, **crimson), of('c06a74 d8868a eaa49a f6c2a8')], 'dusk_floor': [of('4a40b0 6a5ed8 8c82f0 b4aefc', tint=True, sat=(0.6, 1)), of('5a56a8 7a76c4 9a98dc bcbcf0')], 'dawn_side': [of('a84468 d0667a ee947e fcc08a', **crimson), of(ROCK)], 'dusk_side': [of(DUSK, hue=(150, 200)), of(ROCK)],
    'dawn_stem': [of('b04468 e0607c ff8c94', tint=True, hue=(350, 12), sat=(0.7, 1)), of('745468 8a687a 9e7c8a b4949c caaeb0')], 'dusk_stem': [of('5a4cd0 7a6cf0 a69cff', tint=True, hue=(150, 185)), of('444874 565b8a 686ea0 7a81b4 8c94c6')], 'dawn_stem_top': [of('b04468 e0607c ff8c94', tint=True, hue=(350, 12), sat=(0.7, 1)), of(DAWNW)], 'dusk_stem_top': [of(DUSKW)], 'dawn_wood': [of(DAWNW)], 'dusk_wood': [of(DUSKW)], 'dawn_board': [of(**iron), of(sat=(0, 0.12)), of(DAWNW)], 'dusk_board': [of(**iron), of(sat=(0, 0.12)), of(DUSKW)],
    'dawn': [of(DAWN)], 'dusk': [of(DUSK)], 'dawn_crown': [of('bc5872 d87478 ee9680 fcbc8c ffd8a4')], 'dusk_crown': [of('38308a 4c44ae 6a5ed4 9088f0 b4b0fc')], 'wart': [of(WART)], 'dawn_light': [of(GLIM)], 'dusk_light': [of(STAR)],
    'dawn_sprout': [of('ffb04c fff4c8', **glow), of('8c7082 b89eaa e8d8d8', hue=(20, 26), sat=(0.25, 0.45)), of(ROCK, hue=(355, 5), sat=(0.44, 0.7)), of(DAWN)], 'dusk_sprout': [of('86bcf4 f4fbff', **glow), of(DUSK, hue=(150, 210)), of('646c9c a0a8d0 e0e4f6')],
    'anima': [of(ANIMA)], 'anima_soil': [of(ANIMAS)], 'column': [of(COLUMN)], 'rod': [of(ICE)], 'rime': [of(CYAN, hue=(18, 40), sat=(0.55, 1), val=(0.7, 1)), of(ICE)], 'star': [of(STAR)], 'weeping': [of(TEARS, **tears), of(SNOW)],
    'anchor': [of('6a9ce4 a4d4ff e4f6ff ffffff', hue=(15, 60)), of('ffffff', sat=(0, 0.02), val=(0.98, 1)), of(TEARS, **tears), of(SNOW)], 'anchor_light': [of('5c94e8 8cbcf8 bcdcff ecf8ff', sat=(0.6, 1), val=(0.4, 1)), of(SNOW)],
    'white_fire': [of(WFIRE)], 'torch': [of(WFIRE, hue=(170, 190), sat=(0.3, 1)), of('ffffff', sat=(0, 0.02), val=(0.98, 1)), of()], 'lantern': [of(WFIRE, hue=(170, 210), val=(0.55, 1)), of('ffffff', val=(0.95, 1)), of(STEEL)], 'liquid': [of(MILK)], 'portal': [of('86aef0 b0d0fa d8eaff ffffff')],
    'daystar': [of('6c64d0 a0a4f4 d4e0ff fff4cc ffffff')], 'skull': [of('0a1020 4c5870 8b98ac b9c4d2 dde4ec f6f9fb')], 'bone': [of('3c4a6a 7c8ca8 b4c2d6 dce6f0 f8fbff')], 'grip': [of('2a4a8c 4a7cc8 8cc0f4', hue=(5, 25), sat=(0.5, 1)), of('5c6c8c 8c9cb8 b8c6d8 dce6f0 f8fbff')],
    'charge': [of(CYAN, hue=(15, 45), sat=(0.8, 1)), of('2c3050 4a5078 7079a0 98a2c0 c0c8dc')], 'cream': [of('2c5cae 4c86d4 7eb4ee b4dcfc ecf8ff')], 'tear': [of('5a5cc0 8c94e4 c0ccfa eef2ff')], 'solstice': [of('f0d070 fff4b0', hue=(50, 70), sat=(0.3, 1)), of('5a5cc0 7a88dc a0bcf4 c8e2ff ecf8ff')],
    'bucket': [of(MILK, sat=(0.2, 1)), of()], 'on_a_stick': [of('d0ecff ffffff', hue=(18, 28), sat=(0.55, 1), val=(0.95, 1)), of(DUSK, hue=(155, 205), sat=(0.25, 1)), of()], 'disc': [of('ffe9a0 ffffff', hue=(35, 60), sat=(0.3, 1), val=(0.6, 1)), of('10183a 24387c 3f5cb4 7c9cec')]}

B = {}   # block pictures: ours -> (the game's, dye)
def twin(dye, **names): B.update({k: (v, dye) for k, v in names.items()})
twin('rock', aetherrack='netherrack'); twin('brick', aether_bricks='nether_bricks', cracked_aether_bricks='cracked_nether_bricks', chiseled_aether_bricks='chiseled_nether_bricks'); twin('azure', azure_aether_bricks='red_nether_bricks')
twin('slate', whitestone='blackstone', whitestone_top='blackstone_top', polished_whitestone='polished_blackstone', polished_whitestone_bricks='polished_blackstone_bricks', cracked_polished_whitestone_bricks='cracked_polished_blackstone_bricks', chiseled_polished_whitestone='chiseled_polished_blackstone'); twin('silvered', silvered_whitestone='gilded_blackstone')
for new, old in (('dawn', 'crimson'), ('dusk', 'warped')):
    twin(f'{new}_floor', **{f'{new}_nylium': f'{old}_nylium'}); twin(f'{new}_side', **{f'{new}_nylium_side': f'{old}_nylium_side'}); twin(f'{new}_stem', **{f'{new}_stem': f'{old}_stem'}); twin(f'{new}_stem_top', **{f'{new}_stem_top': f'{old}_stem_top'}); twin(f'{new}_sprout', **{f'{new}_sprout': f'{old}_fungus'})
    twin(f'{new}_wood', **{f'stripped_{new}_stem': f'stripped_{old}_stem', f'stripped_{new}_stem_top': f'stripped_{old}_stem_top', f'{new}_planks': f'{old}_planks', f'{new}_door_top': f'{old}_door_top', f'{new}_door_bottom': f'{old}_door_bottom', f'{new}_trapdoor': f'{old}_trapdoor', f'{new}_sign': f'{old}_sign', f'{new}_shelf': f'{old}_shelf'}); twin(f'{new}_board', **{f'{new}_hanging_sign': f'{old}_hanging_sign'}); twin(new, **{f'{new}_grass': f'{old}_roots'})
twin('dawn_crown', dawn_frond='nether_wart_block'); twin('dusk_crown', dusk_frond='warped_wart_block'); twin('dawn', dawn_fringe='weeping_vines', dawn_fringe_plant='weeping_vines_plant'); twin('dusk', dusk_blades='nether_sprouts', dusk_spiral='twisting_vines', dusk_spiral_plant='twisting_vines_plant')
twin('dawn_light', dawn_fanal='shroomlight'); twin('dusk_light', dusk_fanal='shroomlight'); twin('wart', frost_wart_block='nether_wart_block', frost_wart_stage0='nether_wart_stage0', frost_wart_stage1='nether_wart_stage1', frost_wart_stage2='nether_wart_stage2')
twin('anima', anima_sand='soul_sand'); twin('anima_soil', anima_soil='soul_soil'); twin('column', ice_column_side='basalt_side', ice_column_top='basalt_top', polished_ice_column_side='polished_basalt_side', polished_ice_column_top='polished_basalt_top'); twin('rime', rime_block='magma'); twin('star', starstone='glowstone'); twin('weeping', weeping_snow='crying_obsidian')
twin('basalt_ore', sky_basalt_ore='nether_quartz_ore'); twin('silver_ore', aether_silver_ore='nether_gold_ore'); twin('aetherite', celestial_debris_side='ancient_debris_side', celestial_debris_top='ancient_debris_top'); twin('aetherite', aetherite_block='netherite_block')
twin('basalt_blocks', sky_basalt_block_side='quartz_block_side', sky_basalt_block_top='quartz_block_top', sky_basalt_block_bottom='quartz_block_bottom', chiseled_sky_basalt='chiseled_quartz_block', chiseled_sky_basalt_top='chiseled_quartz_block_top', sky_basalt_bricks='quartz_bricks', sky_basalt_pillar_side='quartz_pillar_side', sky_basalt_pillar_top='quartz_pillar_top')
twin('anchor', aether_anchor_bottom='respawn_anchor_bottom', **{f'aether_anchor_side{i}': f'respawn_anchor_side{i}' for i in range(5)}); twin('anchor', aether_anchor_top_off='respawn_anchor_top_off'); twin('anchor_light', aether_anchor_top='respawn_anchor_top')
twin('white_fire', white_fire_0='soul_fire_0', white_fire_1='soul_fire_1'); twin('torch', aether_torch='soul_torch'); twin('lantern', aether_lantern='soul_lantern'); twin('liquid', liquid_aether_still='lava_still', liquid_aether_flow='lava_flow'); twin('portal', aether_portal='nether_portal'); twin('daystar', daystar='beacon')
# the stone of the doors, and what it is made of
DYES.update(eternal=[of('8db2dc aecbe9 cde1f4 e6f1fb fbfdff')], shard=[of('4f8ac8 7fb4e4 aed6f6 d8efff f8fdff')]); twin('eternal', eternal_ice='obsidian')
I = {}
def carried(dye, **names): I.update({k: (v, dye) for k, v in names.items()})
GEAR = 'helmet chestplate leggings boots sword pickaxe axe shovel hoe spear nautilus_armor'.split()
carried('shard', ice_shard='prismarine_shard')
carried('ice_flint', ice_flint='flint'); carried('ice_lighter', ice_lighter='flint_and_steel'); carried('charge', frost_charge='fire_charge'); carried('brick', aether_brick='nether_brick'); carried('basalt', sky_basalt='quartz'); carried('star', starstone_dust='glowstone_dust'); carried('cream', rime_cream='magma_cream'); carried('rod', ice_blaze_rod='blaze_rod', ice_blaze_powder='blaze_powder')
carried('dusk', dusk_blades='nether_sprouts'); carried('tear', skyray_tear='ghast_tear'); carried('solstice', solstice_star='nether_star'); carried('aetherite', aetherite_scrap='netherite_scrap'); carried('aetherite', aetherite_ingot='netherite_ingot', **{f'aetherite_{g}': f'netherite_{g}' for g in GEAR}); carried('aetherite', aetherite_horse_armor='netherite_horse_armor', aetherite_spear_in_hand='netherite_spear_in_hand'); carried('template', aetherite_upgrade_smithing_template='netherite_upgrade_smithing_template')
carried('bucket', liquid_aether_bucket='lava_bucket'); carried('on_a_stick', dusk_bud_on_a_stick='warped_fungus_on_a_stick'); carried('wart', frost_wart='nether_wart'); carried('disc', disc_aether='music_disc_pigstep'); carried('dawn_wood', dawn_door='crimson_door', dawn_sign='crimson_sign'); carried('dawn_board', dawn_hanging_sign='crimson_hanging_sign'); carried('dusk_wood', dusk_door='warped_door', dusk_sign='warped_sign'); carried('dusk_board', dusk_hanging_sign='warped_hanging_sign'); carried('lantern', aether_lantern='soul_lantern')
SPARTANS = sorted(p.stem[len('netherite_'):] for p in (SPARTAN / 'spartan_weaponry_unofficial/textures/item').glob('netherite_*.png') if not any(q in p.stem for q in ('arrow', 'bolt')))
WORN = {f'entity/equipment/{k}/aetherite': (f'entity/equipment/{k}/netherite', 'aetherite') for k in ('humanoid', 'humanoid_leggings', 'humanoid_baby', 'horse_body', 'nautilus_body') if (GAME / f'minecraft/textures/entity/equipment/{k}/netherite.png').exists()}
# the boards on which one writes are no sprites either, nor is the skin of the skull
WORN['entity/hoar_skull'] = ('entity/skeleton/wither_skeleton', 'skull')
WORN.update({f'gui/{k}/{new}': (f'gui/{k}/{old}', f'{new}_board') for k in ('signs', 'hanging_signs') for new, old in (('dawn', 'crimson'), ('dusk', 'warped'))})


def source(name):
    space, path = name.split(':') if ':' in name else ('minecraft', name)
    for root in (GAME, SPARTAN, *(ROOT / f'{m}/src/main/resources/assets' for m in ('iceandfire', 'spartanfire'))):
        p = root / space / f'textures/{path}.png'
        if p.exists(): return p
    raise FileNotFoundError(name)


def twins():
    """ours -> (the game's, dye, part of the picture or None)"""
    out = {f'{ID}:block/{k}': (f'minecraft:block/{v}', d, None) for k, (v, d) in B.items()}; out.update({f'{ID}:item/{k}': (f'minecraft:item/{v}', d, None) for k, (v, d) in I.items()}); out.update({f'spartanfire:item/aetherite_{k}': (f'spartan_weaponry_unofficial:item/netherite_{k}', 'aetherite', None) for k in SPARTANS})
    out[f'{ID}:item/hoar_bone'] = ('iceandfire:item/witherbone', 'bone', None); out.update({f'{ID}:item/hoar_bone_{k}': (f'spartanfire:item/witherbone_{k}', 'grip', None) for k in ('handle', 'pole')}); return out


def light_of(rgb): return (rgb[..., 0] * 299 + rgb[..., 1] * 587 + rgb[..., 2] * 114) / 1000
def colour(h): return np.array([int(h[j:j + 2], 16) for j in (0, 2, 4)], float)


def which(px, rules):
    """the number of the material of each pixel, and its brightness from 0 to 255"""
    h, w = px.shape[:2]; c = px[..., :3].astype(int); r, g, b = c[..., 0], c[..., 1], c[..., 2]; hi, lo = c.max(-1), c.min(-1); d = np.maximum(hi - lo, 1); sat = np.where(hi > 0, (hi - lo) / np.maximum(hi, 1), 0); val = hi / 255
    hue = np.where(hi == lo, 0, np.where(hi == r, ((g - b) / d) % 6, np.where(hi == g, (b - r) / d + 2, (r - g) / d + 4))) * 60; yy, xx = np.mgrid[0:h, 0:w]; k = w / 16; tx, ty = xx / k, (yy / k) % 16; out = np.full((h, w), -1)
    for i, q in reversed(list(enumerate(rules))):
        on = px[..., 3] > 0
        if 'hue' in q: a, z = q['hue']; on &= ((hue >= a) & (hue <= z)) if a <= z else ((hue >= a) | (hue <= z))
        for key, v in (('sat', sat), ('val', val)):
            if key in q: on &= (v >= q[key][0]) & (v <= q[key][1])
        if 'box' in q: x0, y0, x1, y1 = q['box']; on &= (tx >= x0) & (tx < x1) & (ty >= y0) & (ty < y1)
        out[on] = i
    return out, light_of(c)


def dye(px, rules):
    n, light = which(px, rules); out = px.astype(float).copy()
    for i, q in enumerate(rules):
        on = n == i
        if 'stops' not in q or not on.any(): continue
        at = np.array([s[0] for s in q['stops']], float); col = np.stack([colour(s[1]) for s in q['stops']])
        for k in range(3): out[on, k] = np.round(np.interp(light[on], at, col[:, k]))
    return out.astype(np.uint8)


def pixels(name, part=None): a = np.asarray(Image.open(source(name)).convert('RGBA')); return a if part is None else a[part[1]:part[1] + part[3], part[0]:part[0] + part[2]]


def everything(): return {**{k: (v, d, p) for k, (v, d, p) in twins().items()}, **{f'{ID}:{k}': (v, d, None) for k, (v, d) in WORN.items()}}


def fitted(col, light):
    """the same colour as bright as it is told, mixed with white or darkened"""
    l = float(light_of(col)); return col * (light / l) if light <= l else col + (255 - col) * ((light - l) / max(1e-6, 255 - l))


READY = False
def ready():
    """lays the scales between the darkest and the brightest pixel of all pictures of a dye, so that blocks of one kind fit next to one another"""
    global READY
    if READY: return
    seen = {}
    for name, (src, d, part) in everything().items():
        px = pixels(src, part); n, light = which(px, DYES[d])
        for i in range(len(DYES[d])):
            on = n == i
            if on.any(): a = seen.setdefault((d, i), [999, -1]); a[0] = min(a[0], float(light[on].min())); a[1] = max(a[1], float(light[on].max()))
    for d, rules in DYES.items():
        for i, q in list(enumerate(rules))[::-1]:
            if 'scale' not in q: continue
            s = q['scale'].split(); lo, hi = seen.get((d, i), (0, 255)); at = [float(c.split(':')[0]) for c in s] if ':' in s[0] else [lo + (hi - lo) * k / max(1, len(s) - 1) for k in range(len(s))]; col = [colour(c.split(':')[-1]) for c in s]
            if q.get('tint'):
                # it is lit as the main material would be
                base = rules[-1]['stops']; x = [b[0] for b in base]; y = [float(light_of(colour(b[1]))) for b in base]
                if at[-1] > x[-1]: x, y = x + [255], y + [max(y[-1], 250)]
                if at[0] < x[0]: x, y = [0] + x, [y[0] * 0.6] + y
                fine = sorted({*at, *[b for b in x if at[0] < b < at[-1]]}); col = [fitted(np.array([np.interp(p, at, [c[k] for c in col]) for k in range(3)]), float(np.interp(p, x, y))) for p in fine]; at = fine
            q['stops'] = [[round(p, 1), ''.join('%02x' % int(np.clip(round(v), 0, 255)) for v in c)] for p, c in zip(at, col)]
    READY = True


def check():
    """What was darker stays darker, inside of each material and in all that are mixed; nothing of the old colour is left by accident; and the drawing has about as much contrast as before."""
    bad = []
    for d, rules in DYES.items():
        for q in rules:
            l = [float(light_of(colour(s[1]))) for s in q.get('stops', [])]
            if any(b <= a for a, b in zip(l, l[1:])): bad.append(f'{d}: a scale does not go from dark to light')
        if any(k in rules[-1] for k in ('hue', 'sat', 'val', 'box')): bad.append(f'{d}: nobody takes the rest')
    for name, (src, d, part) in everything().items():
        px = pixels(src, part); rules = DYES[d]; n, light = which(px, rules); new = light_of(dye(px, rules).astype(float)); groups = [[i] for i, q in enumerate(rules) if 'stops' in q and not q.get('tint')]
        mixed = [i for i, q in enumerate(rules) if q.get('tint')]; groups = [g + mixed if g == [len(rules) - 1] else g for g in groups]
        for g in groups:
            on = np.isin(n, g)
            if not on.any(): continue
            o = np.argsort(light[on], kind='stable'); a, b = light[on][o], new[on][o]; fall = np.maximum.accumulate(b) - b
            if fall.max() > 1.6: k = int(fall.argmax()); bad.append(f'{name}: the order of light is broken by {fall.max():.0f} at brightness {a[k]:.0f}')
            if a[-1] - a[0] > 25 and (b[-1] - b[0]) < 0.45 * (a[-1] - a[0]): bad.append(f'{name}: {b[-1] - b[0]:.0f} of contrast are left of {a[-1] - a[0]:.0f}')
        if (n[px[..., 3] > 0] < 0).any(): bad.append(f'{name}: pixels without a material')
    return bad


def picture(name):
    """what the game will make of it"""
    ready(); src, d, part = everything()[name]; return dye(pixels(src, part), DYES[d])


def write():
    ready(); bad = check(); [print('BAD', b) for b in bad]
    if bad: sys.exit(1)
    put = lambda p, q: (p.parent.mkdir(parents=True, exist_ok=True), p.write_text(json.dumps(q, indent=1) + '\n')); t = twins(); keep = lambda q: {k: v for k, v in q.items() if k not in ('scale', 'tint')}
    put(ASSETS / ID / 'dyes.json', {'dyes': {d: [keep(q) for q in rules] for d, rules in DYES.items()}, 'worn': {f'{ID}:textures/{k}.png': [f'minecraft:textures/{v}.png', d] for k, (v, d) in sorted(WORN.items())}})
    for atlas, key in (('blocks', 'block/'), ('items', 'item/')):
        here = {k: v for k, v in t.items() if k.split(':')[1].startswith(key)}; put(ASSETS / f'minecraft/atlases/{atlas}.json', {'sources': [{'type': f'{ID}:dyed', 'pictures': {k: {'of': src, 'dye': d, **({'part': list(part)} if part else {})} for k, (src, d, part) in sorted(here.items())}}]})
    print(len(t), 'twins,', len(DYES), 'dyes, the order of light is kept in all of them')


def tile(px, k):
    im = Image.fromarray(px, 'RGBA'); w = im.width; im = im.crop((0, 0, w, min(w, im.height))); q = k / max(im.size); return im.resize((max(1, round(im.width * q)), max(1, round(im.height * q))), 0)


def sheet(path):
    """each twin beside its original"""
    from PIL import ImageDraw, ImageFont
    f = lambda s: ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', s); items = [f'{ID}:item/{k}' for k in I]; blocks = [f'{ID}:block/{k}' for k in B if k not in ('aether_torch',)]; arms = [f'spartanfire:item/aetherite_{k}' for k in SPARTANS if not any(q in k for q in ('pulling', 'loaded'))]; t = twins(); K = 62; W = 12; cell = 2 * K + 14; rows = lambda n: (n + W - 1) // W
    parts = [('Objetos (a la izquierda el del juego, a la derecha el del Éter)', items), ('Bloques', blocks), ('Armas espartanas', arms)]; H = sum(40 + rows(len(n)) * (K + 12) for _, n in parts) + 40 + 2 * 150; out = Image.new('RGBA', (W * cell + 16, H), (74, 82, 96, 255)); D = ImageDraw.Draw(out); y = 8
    for title, names in parts:
        D.text((10, y), title, font=f(19), fill=(244, 247, 252)); y += 30
        for i, n in enumerate(names):
            x0, y0 = 10 + (i % W) * cell, y + i // W * (K + 12); src, d, part = t[n]
            for j, px in enumerate((pixels(src, part), picture(n))): im = tile(px, K); out.alpha_composite(im, (x0 + j * (K + 3), y0))
        y += rows(len(names)) * (K + 12) + 10
    D.text((10, y), 'Armadura puesta (las telas de las que sale)', font=f(19), fill=(244, 247, 252)); y += 30
    for i, (k, (v, d)) in enumerate(WORN.items()):
        for j, px in enumerate((pixels(v), picture(f'{ID}:{k}'))): im = Image.fromarray(px, 'RGBA'); q = 128 / max(im.width, im.height * 2 if im.height < im.width else im.height); im = im.resize((round(im.width * q), round(im.height * q)), 0); out.alpha_composite(im, (10 + (i * 2 + j) * 136, y))
    out.convert('RGB').save(path)


if __name__ == '__main__':
    write()
    if len(sys.argv) > 1: sheet(sys.argv[1])
