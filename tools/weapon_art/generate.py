#!/usr/bin/env python3
"""Redraws the weapon icons of the three mods at 32x32 (run from anywhere; needs pillow, numpy, scipy).

The first run copies the previous textures to resourcepacks/classic_weapons of each mod, which players can enable in
the resource pack screen. Later runs always read colours from that copy, so the script can be repeated safely.
"""
import json, os, re, shutil, sys
from multiprocessing import Pool
import numpy as np
from PIL import Image
import render, shapes
from render import Material, MATERIALS, DARK, BONE

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
MODS = {'spartanfire': 'spartanfire', 'spartanweaponry': 'spartan_weaponry_unofficial', 'iceandfire': 'iceandfire'}
WOOD = '24150c 412917 64422a 8a6238 b0854f d2ab74'
LEATHER = '260e0c 47190f 6d2b1a 933f27 b85d3b d98a5f'


def paths(mod):
    res = f'{ROOT}/{mod}/src/main/resources/'
    return res + f'assets/{MODS[mod]}/textures/item/', res + f'resourcepacks/classic_weapons/assets/{MODS[mod]}/textures/item/'


def classic(mod, name):
    """path of the previous texture, moving it into the classic pack the first time"""
    new, old = paths(mod)
    if not os.path.exists(old + name + '.png'):
        os.makedirs(old, exist_ok=True)
        for e in ('.png', '.png.mcmeta'):
            if os.path.exists(new + name + e): shutil.copyfile(new + name + e, old + name + e)
    return old + name + '.png'


def sampled(path, lo=14):
    """six-step colour ramp taken from the blade half of an existing weapon texture"""
    im = np.array(Image.open(path).convert('RGBA')).astype(float); n = im.shape[1]; k = 32 / n
    px = [im[y, x, :3] for y in range(n) for x in range(n) if im[y, x, 3] > 128 and (x + (n - 1 - y)) / 2 * k > lo]
    px = np.array(sorted(px, key=lambda c: c @ (.3, .59, .11)))
    r = np.array([px[int(q * (len(px) - 1))] for q in (0.02, .22, .45, .68, .88, 1)])
    lum = r @ (.3, .59, .11)
    # keep the hue but guarantee a readable dark-to-light range
    want = np.interp(np.arange(6), [0, 5], [min(lum[0], 46), max(lum[-1], 205)])
    out = [np.clip(c * (w * .55 + l * .45) / max(l, 1), 0, 255) for c, l, w in zip(r, lum, want)]
    return np.array(out)


def metal_material(mat):
    blade = sampled(classic('spartanweaponry', f'{mat}_longsword')) if mat != 'leather' else render.ramp(LEATHER)
    if mat == 'steel': blade = render.ramp('23262b 434a54 687280 929daa c0c8d2 f0f4f8')
    if mat == 'wooden': return Material(render.ramp(WOOD), grip=LEATHER, shaft=WOOD)
    if mat == 'netherite': return Material(blade, grip=DARK, shaft=DARK, guard='2a1c1a 4c3024 7a4d2c b37a35 e0b04f fbe08a', gem='4a1408 8a2f10 c65a1a f0922e ffc65c ffeeb0')
    return Material(blade, grip=LEATHER, shaft=WOOD)


def parse(name):
    for t in sorted(shapes.TYPES + ['club'], key=len, reverse=True):
        if name.endswith('_' + t): return name[:-len(t) - 1], t
    return None, None


def double(path):
    """Scale2x: twice the resolution, same design"""
    a = np.array(Image.open(path).convert('RGBA')); h, w = a.shape[:2]
    p = np.pad(a, ((1, 1), (1, 1), (0, 0)), mode='edge'); out = np.zeros((h * 2, w * 2, 4), 'uint8'); eq = lambda u, v: (u == v).all()
    for y in range(h):
        for x in range(w):
            c, u, d, l, r = p[y + 1, x + 1], p[y, x + 1], p[y + 2, x + 1], p[y + 1, x], p[y + 1, x + 2]
            e = [c, c, c, c]
            if not eq(u, d) and not eq(l, r):
                e = [l if eq(l, u) else c, r if eq(u, r) else c, l if eq(l, d) else c, r if eq(d, r) else c]
            out[2 * y, 2 * x], out[2 * y, 2 * x + 1], out[2 * y + 1, 2 * x], out[2 * y + 1, 2 * x + 1] = e
    return Image.fromarray(out, 'RGBA')


def jobs():
    new, old = paths('spartanfire')
    chitin = {}
    for f in sorted(os.listdir(new)):
        mat, t = parse(f[:-4]) if f.endswith('.png') else (None, None)
        if not t: continue
        src = classic('spartanfire', f[:-4])
        if 'myrmex' in mat:
            m = chitin.setdefault(mat, Material(sampled(classic('spartanfire', mat + '_longsword')), gem='2a4a08 4f8210 86bf22 b8e64a e2ff94 fbffe0' if 'stinger' in mat else None))
        else: m = MATERIALS[mat]
        yield 'spartanfire', f[:-4], t, m
    new, old = paths('spartanweaponry'); mats = {}
    for f in sorted(os.listdir(new)):
        mat, t = parse(f[:-4]) if f.endswith('.png') else (None, None)
        if not t or mat == 'empty': continue
        classic('spartanweaponry', f[:-4])
        if t == 'club': m = Material(WOOD, metal='2a2a30 4a4a55 71717f 9c9cab c8c8d4 f2f2f8' if mat == 'studded' else WOOD, grip=LEATHER)
        else: m = mats.get(mat) or mats.setdefault(mat, metal_material(mat))
        yield 'spartanweaponry', f[:-4], t, m
    I = 'iceandfire'
    silver = Material(sampled(classic(I, 'silver_sword')), grip=LEATHER, shaft=WOOD, gem='0a3a6a 1766b0 3f9ae6 86c8ff cdeaff ffffff')
    for t in shapes.TOOLS:
        yield I, 'silver_' + t, t, silver
        yield I, 'dragon_' + t, t, MATERIALS['dragon_bone']
        for e in ('fire', 'ice', 'lightning'): yield I, f'dragonsteel_{e}_{t}', t, MATERIALS[e + '_dragonsteel']
    for e, m in (('fire', 'flamed'), ('ice', 'iced'), ('lightning', 'lightning')): yield I, 'dragon_sword_' + e, 'sword', MATERIALS[m + '_dragon_bone']
    for a, b in (('', 'standby'), ('_pulling_0', 'pulling_0'), ('_pulling_1', 'pulling_1'), ('_pulling_2', 'pulling_2')): yield I, 'dragonbone_bow' + a, 'longbow_' + b, MATERIALS['dragon_bone']


DOUBLE = {'iceandfire': 'amphithere_macuahuitl cockatrice_scepter dread_knight_sword dread_sword ghost_sword hippogryph_sword stymphalian_bird_dagger tide_trident'.split(),
          'spartanweaponry': 'cestus studded_cestus empty_boomerang empty_javelin empty_throwing_knife empty_tomahawk'.split()}


def run(job):
    mod, name, t, mat = job
    new, _ = paths(mod); classic(mod, name)
    im = render.draw(t, mat); im.save(new + name + '.png', optimize=True)
    meta = new + name + '.png.mcmeta'
    if im.height > 32: json.dump({'animation': {'frametime': mat.time}}, open(meta, 'w'))
    elif os.path.exists(meta): os.remove(meta)


if __name__ == '__main__':
    todo = list(jobs())
    with Pool(4) as pool: pool.map(run, todo, chunksize=8)
    n = 0
    for mod, names in DOUBLE.items():
        for name in names:
            src = classic(mod, name)
            if Image.open(src).width < 32: double(src).save(paths(mod)[0] + name + '.png', optimize=True); n += 1
    for mod in MODS:
        p = f'{ROOT}/{mod}/src/main/resources/resourcepacks/classic_weapons/pack.mcmeta'
        json.dump({'pack': {'description': 'Weapon textures from before the 32x32 redesign', 'min_format': [104, 0], 'max_format': [104, 0]}}, open(p, 'w'), indent=2)
    print('drawn', len(todo), 'doubled', n)
