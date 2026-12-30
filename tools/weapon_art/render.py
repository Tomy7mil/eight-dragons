"""Turns the silhouettes of shapes.py into shaded, outlined and (for elemental materials) animated 32x32 pixel art."""
import math, zlib
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage as ndi
import shapes

N, SS = 32, 8
hexc = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
ramp = lambda s: np.array([hexc(c) for c in s.split()], float)

DARK = ramp('16131b 2a2633 443e50 625a70 877e96 b0a8bc')       # wither bone handles
STRING = hexc('d9d4c8')
YY, XX = np.mgrid[0:N, 0:N]
S = (XX + (31 - YY)) / 2.0      # along the weapon
D = ((31 - YY) - XX) / 2.0      # sideways, + = lit side


class Material:
    def __init__(self, blade, metal=None, grip=DARK, shaft=None, guard=None, gem=None, effect=None, frames=1, time=3, detail=None):
        self.blade = ramp(blade) if isinstance(blade, str) else blade
        pick = lambda v, d: d if v is None else ramp(v) if isinstance(v, str) else v
        self.metal = pick(metal, self.blade); self.grip = pick(grip, DARK); self.shaft = pick(shaft, self.grip)
        self.guard = pick(guard, self.metal); self.gem = pick(gem, self.metal)
        self.effect, self.frames, self.time, self.detail = effect, frames, time, detail

    def of(self, part):
        return {'blade': self.blade, 'metal': self.metal, 'grip': self.grip, 'shaft': self.shaft, 'guard': self.guard, 'gem': self.gem}[part]


BONE = '4c4437 776d59 a1967c c6bb9e e2d9bf f8f3e2'
BONEMETAL = '2b2730 453f4b 66606c 8f8893 bcb5bd e6e1e4'
MATERIALS = {
    'dragon_bone': Material(BONE, BONEMETAL, guard=BONE, gem='3a0d10 6b151a a3242a d8494a f58a7c ffd0c0', detail='bone'),
    'flamed_dragon_bone': Material('6e0f08 a81e08 e04a0a ff8a14 ffc832 fff3a8', '2a1a1c 4a2a28 744038 a5604a d6915f f7cf92', guard='3a1410 6a2214 a33a18 d9661f f79a3a ffd98a',
                                   gem='7a1206 c42a08 ff6a10 ffb52a ffe978 ffffff', effect='fire', frames=8, time=3),
    'iced_dragon_bone': Material('1c4a86 2c7cc0 4fb2e6 8bdcf8 c8f4ff ffffff', '1c2436 32425f 536a8f 7f9cc0 b3cce4 e8f6ff', guard='21406e 37699f 5a99c9 8cc6e6 c0e8f8 ffffff',
                                 gem='0d3f8c 1c74d0 43b0ff 93dcff d8f6ff ffffff', effect='ice', frames=16, time=2),
    'lightning_dragon_bone': Material('3c0c7a 6a1cc4 a044f2 cf8dff efd4ff ffffff', '1f1830 382b54 5a4684 8a72b8 bea8e2 eee2ff', guard='2c1758 4c2a92 7747cc a87cf0 d4b8ff ffffff',
                                      gem='5a0fb0 8f2cf0 c66bff e6b0ff f8e6ff ffffff', effect='lightning', frames=10, time=2),
    'fire_dragonsteel': Material('120e11 241c20 3c3034 5c4b4f 877175 c4b0b0', '1c1719 372d30 5b4c4f 8a7677 bda7a5 ece0da', guard='241a1a 4a2f2a 7d4a37 b87048 e6a468 ffdca4',
                                 gem='5c0a06 a31a08 ee4a0c ff9428 ffd566 fff6c8', effect='ember', frames=12, time=3),
    'ice_dragonsteel': Material('16202f 2a3c54 4a6786 7ba0c0 b4d3e8 f2fbff', '1c2531 384a5e 627c94 94b0c6 c6dcea f8fdff', guard='1d2c42 33506f 5a83a6 8eb8d4 c2e2f2 ffffff',
                                gem='0a4a94 1484d8 3cc0ff 94e6ff daf8ff ffffff', effect='frost', frames=16, time=2),
    'lightning_dragonsteel': Material('100b1e 211840 3b2c70 5f4aae 9080e0 d4ccff', '1e1826 3a3048 5f5272 8c7ca2 bcaed0 ece4f8', guard='3a2320 6b4236 a06a50 d39a74 f4c8a0 ffeeda',
                                      gem='4a0a9c 7d22e6 b05cff dca6ff f6e4ff ffffff', effect='arc', frames=12, time=2),
    'water_dragon_bone': Material('062a5a 0c5a9c 1690c8 3ecbe0 9cf2ec ffffff', '14283a 22465c 3a7288 64a4b2 a0d4d6 e4fbf6', guard='0c3a50 146478 2a9aa0 5cccc0 a8f0dc ffffff',
                                  gem='06386a 0a6cb4 1cb0e0 6ae8f0 c4fff8 ffffff', effect='water', frames=12, time=2),
    'water_dragonsteel': Material('0a1c2c 123248 1f546c 3a8494 74bcc0 d0f6ee', '102430 1e4250 387080 62a0a8 a0d0d0 e8fffa', guard='4a3418 7a5a26 b48c3c e0bc5e f8e29a fffbe0',
                                  gem='043c5c 0684a4 14ccd0 6cfae0 ccfff0 ffffff', effect='current', frames=16, time=2),
    'plant_dragon_bone': Material('16320e 2a5a18 459028 7cc83e bdf070 f6ffd0', '2a1c10 4a3420 745434 a07c50 c8a878 eedcb4', guard='2c1e10 4e3a1e 7a5e30 a88848 d2b878 f4e8bc',
                                  gem='7a1040 b82a68 f060a0 ffa0c8 ffd8e8 ffffff', effect='bloom', frames=16, time=3),
    'plant_dragonsteel': Material('10180e 20321c 385630 5c8450 98bc84 e0f0cc', '1c1a12 38341f 5c5836 8c8656 bcb888 ecead0', guard='3e2410 6a4220 9c6c34 cc9c54 eccc88 fff4d0',
                                  gem='2a5a08 58a010 98e030 d4ff6a f4ffc0 ffffff', effect='sap', frames=16, time=3),
    'earth_dragon_bone': Material('3a1a10 6e3418 a8582a d98a44 f2c080 fff0d0', '2a201c 4c3c34 78624e a68c6c d0b892 f2e4c4', guard='241c20 443840 6a5a60 968488 c0b0b0 ece0dc',
                                  gem='3a1470 6c2cc0 a45cf0 cc98ff eed4ff ffffff', effect='geode', frames=16, time=3),
    'earth_dragonsteel': Material('16120f 2c2520 4a4038 746658 a8967e e4d6ba', '1a1614 342c28 564a40 867664 b8a68a eadcc0', guard='4a2410 7c4218 b46a24 dc9a3c f6cc78 fff2c4',
                                  gem='4e2408 8e4c12 d08a2c f2bc58 ffe4a4 fffbe6', effect='lode', frames=16, time=3),
    'wind_dragon_bone': Material('4a6c8c 7ca0bc b4d2e0 dceef2 f8fefc ffffff', '3a3426 6a5c3c a08c5c ccb684 ecdcb0 fffaea', guard='5a4414 8c6c24 c49c3c ecc864 fce8a4 fffce8',
                                 gem='0c5460 1c94a0 4cd4cc a0f6e4 e0fff8 ffffff', effect='gale', frames=16, time=2),
    'wind_dragonsteel': Material('1c2836 3a4e64 6a849a a2b8c8 d6e4ea ffffff', '222c38 445262 72828e a4b0b6 d2dada fafcf8', guard='4a3a14 806222 bc9438 e6c464 fae6a0 fffbe4',
                                 gem='0a4a5c 1a8a96 4cd4c8 a4f8e4 e4fff8 ffffff', effect='breeze', frames=16, time=2),
    'arcane_dragon_bone': Material('1a0c3c 3a1c84 6c3cd0 a87cf4 dcc0ff ffffff', '1c1630 342a54 584a84 8878b8 bcaee0 ece4ff', guard='241650 42309a 6a58d8 a094fc d0ccff ffffff',
                                   gem='5a0c9c 9c30e8 d878ff f4b8ff ffe6ff ffffff', effect='nova', frames=16, time=3),
    'arcane_dragonsteel': Material('0c0a18 1c1832 383058 62568a 9c90c4 e4dcfa', '141022 28223e 463e64 706694 a69cc8 e2dcf6', guard='2c1650 5a2c9c 9450dc c48cf8 e8c8ff fff4ff',
                                   gem='3a0a80 7424d8 b45cff dca0ff f6e0ff ffffff', effect='starlit', frames=16, time=3),
}


POLES = {'spear', 'halberd', 'pike', 'glaive', 'scythe', 'javelin', 'quarterstaff'}


def noise(seed, shape=(N, N), scale=3.0, frames=1):
    """looping value noise: frames x h x w"""
    r = np.random.default_rng(seed); h, w = shape
    base = r.random((frames, h, w))
    out = ndi.gaussian_filter(base, (frames / 8.0, scale / 2, scale / 2), mode='wrap')
    return (out - out.min()) / (np.ptp(out) + 1e-9)


def rasterise(items):
    """-> part name per pixel, shade 0..1 per pixel, blade mask"""
    H = N * SS
    owner = np.full((H, H), -1); shade = np.zeros((H, H))
    gy, gx = np.mgrid[0:H, 0:H]
    for i, (part, pts) in enumerate(items):
        im = Image.new('1', (H, H)); ImageDraw.Draw(im).polygon([(x * SS, y * SS) for x, y in pts], fill=1)
        m = np.array(im)
        if not m.any(): continue
        dist = ndi.distance_transform_edt(np.pad(m, 1))[1:-1, 1:-1]
        cap = {'blade': 4.2, 'guard': 1.5, 'metal': 1.7, 'gem': 1.4}.get(part, 1.2) * SS
        height = np.minimum(dist, cap); height = ndi.gaussian_filter(height, SS * 0.35)
        ny, nx = np.gradient(height)
        light = (nx + ny) * 0.72                         # light from the upper left
        s = np.clip(0.52 + light * 0.46, 0, 1)
        if part == 'blade':                                      # polished edge, darker towards the spine
            rim = np.clip(1 - dist / (1.3 * SS), 0, 1)
            s = np.clip(s + rim * 0.16 - np.clip(dist / (6 * SS), 0, .5) * 0.22, 0, 1)
        owner[m] = i; shade[m] = s[m]
    parts = np.full((N, N), '', object); val = np.zeros((N, N)); idx = np.full((N, N), -1)
    for y in range(N):
        for x in range(N):
            o = owner[y * SS:(y + 1) * SS, x * SS:(x + 1) * SS]
            if (o >= 0).mean() < 0.46: continue
            ids, c = np.unique(o[o >= 0], return_counts=True)
            # thin details win ties against big surfaces
            weight = [n * (1.35 if items[k][0] in ('gem', 'guard', 'metal') else 1) for k, n in zip(ids, c)]
            k = ids[int(np.argmax(weight))]
            parts[y, x] = items[k][0]; idx[y, x] = k
            val[y, x] = shade[y * SS:(y + 1) * SS, x * SS:(x + 1) * SS][o == k].mean()
    return parts, val, idx


def base_image(name, mat):
    items = shapes.get(name)
    parts, val, idx = rasterise(items)
    solid = parts != ''
    pad = np.pad(solid, 1)
    low = ~(pad[2:, 1:-1] & pad[1:-1, 2:])         # nothing below or to the right: shadow side
    high = ~(pad[:-2, 1:-1] & pad[1:-1, :-2])
    img = np.zeros((N, N, 3)); level = np.zeros((N, N))
    pidx = np.pad(idx, 1, constant_values=-1)
    seam = ((pidx[2:, 1:-1] != idx) & pad[2:, 1:-1]) | ((pidx[1:-1, 2:] != idx) & pad[1:-1, 2:])
    seed = zlib.crc32(name.encode())
    rough = noise(seed, scale=2.2)[0]
    for y in range(N):
        for x in range(N):
            p = parts[y, x]
            if not p: continue
            if p == 'string': img[y, x] = STRING; level[y, x] = 4; continue
            if p == 'arrow': img[y, x] = [(94, 70, 48), (139, 106, 72)][int(S[y, x]) % 2]; level[y, x] = 2; continue
            r = mat.of(p); v = val[y, x]
            lv = 1 + v * 3.6
            if p in ('grip', 'shaft'):
                lv = 1 + v * 2.6
                if p == 'grip' and int(math.floor((S[y, x] + D[y, x] * 0.5) / 1.5)) % 2: lv -= 1   # wrapped leather
                if p == 'shaft':
                    lv += (rough[y, x] - 0.5) * 1.0
                    if name in POLES and int(S[y, x] + 0.5) % 7 == 3: lv += 1.4   # polished rings
            if p == 'blade':
                if mat.detail == 'bone': lv += (rough[y, x] - 0.55) * 1.8
                if high[y, x] and not low[y, x]: lv = 5
            if p == 'gem': lv = 1.4 + v * 3.4
            if low[y, x]: lv = min(lv, 0.4 if not high[y, x] else 1.4)
            elif high[y, x] and p != 'blade': lv = max(lv, 2.6) if v > .5 else min(lv, 1)
            elif seam[y, x] and p != 'gem': lv -= 0.9
            lv = int(np.clip(round(lv), 0, 5)); level[y, x] = lv; img[y, x] = r[lv]
    return parts, solid, img, level, val


def draw(name, mat):
    """-> RGBA image, one 32x32 frame below another"""
    parts, solid, img, level, val = base_image(name, mat)
    blade = parts == 'blade'
    seed = zlib.crc32((name + str(mat.effect)).encode()); rng = np.random.default_rng(seed)
    F = mat.frames if mat.effect else 1
    frames = []
    sm = ndi.distance_transform_edt(blade)
    out_d, (iy, ix) = ndi.distance_transform_edt(~blade, return_indices=True)
    free = ~solid
    if mat.effect == 'fire':
        n1 = noise(seed, scale=2.4, frames=F); n2 = noise(seed + 1, scale=2.3, frames=F)
    if mat.effect == 'ice':
        # static crystals growing out of the blade
        cry = []
        edge = np.argwhere(free & (out_d <= 1.01))
        for y, x in edge[rng.permutation(len(edge))]:
            if all(abs(y - a) + abs(x - b) > 4 for a, b, *_ in cry): cry.append((y, x, y - iy[y, x], x - ix[y, x]))
            if len(cry) >= 8: break
    if mat.effect in ('ember', 'frost', 'arc', 'current', 'sap', 'lode', 'breeze', 'starlit'):
        # one vein along the middle of the blade, slightly wandering
        ridge = blade & (sm >= ndi.maximum_filter(sm, 3) - 0.01) & (sm > 1.0)
        vein = ridge & (noise(seed, scale=1.6)[0] > 0.2)
        if vein.sum() < 7: vein = blade & (sm >= max(1.0, sm.max() - 1.2)) & (level > 0)
    if mat.effect in ('water', 'current'):
        if mat.effect == 'water': n1 = noise(seed, scale=3.0)
        spots = np.argwhere(free & (out_d > 1.4) & (out_d < 3.2) if mat.effect == 'water' else blade & (level > 1))
        drops = [(*spots[i], rng.integers(F)) for i in rng.permutation(len(spots))[:7]]
    if mat.effect in ('bloom', 'sap'):
        # leaves that grow out of the edge, away from the blade, and the places of the flowers
        sprouts, want = [], 9 if mat.effect == 'bloom' else 5
        edge = np.argwhere(free & (out_d <= 1.01) & blade[iy, ix])
        for y, x in edge[rng.permutation(len(edge))]:
            if len(sprouts) >= want: break
            if all(abs(y - a) + abs(x - b) > 3 for a, b, *_ in sprouts): sprouts.append((y, x, int(np.sign(y - iy[y, x])), int(np.sign(x - ix[y, x])), rng.integers(F)))
        spots = np.argwhere(blade & (level > 1) & (sm > 1.2))
        buds = []
        for y, x in spots[rng.permutation(len(spots))]:
            if all(abs(y - a) + abs(x - b) > 9 for a, b, _ in buds): buds.append((y, x, rng.integers(F)))
            if len(buds) >= 3: break
        around = np.argwhere(free & (out_d > 1.4) & (out_d < 4))
        petals = [(*around[i], rng.integers(F)) for i in rng.permutation(len(around))[:4]]
    if mat.effect in ('gale', 'breeze'):
        # feathers tied to the hilt or to the back of the blade, and gusts that come off the edge and curl
        root = np.argwhere(free & (out_d <= 1.01) & blade[iy, ix])
        order = sorted(range(len(root)), key=lambda i: S[tuple(root[i])])
        plumes = [root[i] for i in order[:1] + order[len(order) // 3:len(order) // 3 + 1]] if mat.effect == 'gale' and len(root) else []
        curls = []
        far = np.argwhere(free & (out_d > 1.2) & (out_d < 3.4) & blade[iy, ix])
        for y, x in far[rng.permutation(len(far))]:
            if len(curls) >= (4 if mat.effect == 'gale' else 3): break
            if all(abs(y - a) + abs(x - b) > 7 for a, b, _ in curls): curls.append((y, x, int(rng.integers(F))))
    if mat.effect in ('nova', 'starlit'):
        # stars that are lit one after another in the blade and around it, and small ones that go round the head of the weapon
        inner = np.argwhere(blade & (sm > 0.9)); order = rng.permutation(len(inner)); sparks = []
        for i in order:
            if len(sparks) >= (9 if mat.effect == 'nova' else 5): break
            if all(abs(inner[i][0] - a) + abs(inner[i][1] - b) > 3 for a, b, _ in sparks): sparks.append((*inner[i], int(rng.integers(F))))
        far = np.argwhere(free & (out_d > 1.2) & (out_d < 3.6) & blade[iy, ix]); twinkle = []
        for y, x in far[rng.permutation(len(far))]:
            if len(twinkle) >= (5 if mat.effect == 'nova' else 3): break
            if all(abs(y - a) + abs(x - b) > 6 for a, b, _ in twinkle): twinkle.append((y, x, int(rng.integers(F))))
    if mat.effect in ('geode', 'lode'):
        # crystals that stand out of the edge, and pebbles that float around the weapon
        edge, shards = np.argwhere(free & (out_d <= 1.01) & blade[iy, ix]), []
        for y, x in edge[rng.permutation(len(edge))]:
            if len(shards) >= (2 if mat.effect == 'geode' else 3): break
            if all(abs(y - a) + abs(x - b) > 4 for a, b, *_ in shards): shards.append((y, x, int(np.sign(y - iy[y, x])), int(np.sign(x - ix[y, x])), rng.integers(1, 4), rng.integers(F)))
        around = np.argwhere(free & (out_d > 2) & (out_d < 4.4))
        pebbles = [(*around[i], rng.integers(F)) for i in rng.permutation(len(around))[:6]]
    pos = S if name not in ('boomerang', 'scythe', 'pickaxe', 'hoe') and 'bow' not in name else (XX - YY + 31) / 2.0
    for f in range(F):
        t = f / F; im = np.zeros((N, N, 4)); im[..., :3] = img; im[..., 3] = solid * 255
        def put(m, c): im[m, :3] = c; im[m, 3] = 255
        b = mat.blade
        if mat.effect == 'fire':
            heat = level + (n1[f] - 0.5) * 3.2
            for lv in range(6): put(blade & (np.clip(np.round(heat), 1, 5) == lv), b[lv])
            # tongues lick straight up from whatever blade pixel is below them
            fire_h = np.full((N, N), 99)
            for x in range(N):
                last = None
                for y in range(N - 1, -1, -1):
                    if blade[y, x]: last = y
                    elif solid[y, x]: last = None
                    elif last is not None: fire_h[y, x] = last - y
            wob = np.array([[n2[f][min(N - 1, y + 6), x] for x in range(N)] for y in range(N)])
            slim = min(1.0, sm.max() / 4.2) ** 1.5                         # small flames on thin blades
            tall = 0.4 + 0.5 * slim + 6.4 * slim * np.clip((wob - 0.36) / 0.44, 0, 1) ** 1.3
            tong = free & (fire_h <= tall)
            put(tong, b[1]); put(tong & (fire_h <= tall * 0.68), b[2]); put(tong & (fire_h <= tall * 0.36), b[3])
            put(free & ~tong & (out_d <= 1.0) & (n1[f] > (.46 if slim > .7 else .66)), b[1])
            spark = free & ~tong & (out_d > 1.5) & (out_d < 5) & (n1[(f + F // 2) % F] > .93)
            put(spark, b[3])
        elif mat.effect == 'ice':
            for y, x, dy, dx in cry:
                put_ = lambda yy, xx, c: (0 <= yy < N and 0 <= xx < N and not solid[yy, xx]) and im.__setitem__((yy, xx), (*c, 255))
                put_(y, x, b[2]); put_(y + int(np.sign(dy)), x + int(np.sign(dx)), b[4] if dy <= 0 else b[1])
            c = -6 + 46 * min(1, t * 1.7)
            band = np.abs(pos - c + D * 0.35)
            put(blade & (band < 1.1), b[5]); put(blade & (band >= 1.1) & (band < 2.1) & (level < 5) & (level > 0), b[4])
        elif mat.effect == 'water':
            flow = np.sin(2 * math.pi * (pos / 9.0 - t) + (n1[0] - 0.5) * 5 + D * 0.5)
            body = np.clip(np.round(level * 0.75 + 0.7 + flow * 1.25), 1, 4)
            for lv in range(1, 5): put(blade & (level > 0) & (body == lv), b[lv])
            put(blade & (level > 0) & (flow > 0.93), b[5])
            crest = free & (out_d <= 1.0) & (flow > 0.35)
            put(crest, b[3]); put(crest & (flow > 0.8), b[5])
            if sm.max() > 2.4: put(free & (out_d > 1.0) & (out_d <= 1.5) & (flow > 0.85), b[4])
            for y, x, start in drops:
                k = (f + start) % F
                yy = y + (k * k) // 14
                if k < 8 and yy < N and free[yy, x]: im[yy, x] = (*b[4 if k < 3 else 3], 255)
        elif mat.effect == 'bloom':
            wind = np.abs(D - 1.5 * np.sin(pos * 0.62)) if sm.max() > 1.6 else np.full((N, N), 9.0)
            glint = 0.5 + 0.5 * np.cos(2 * math.pi * (pos / 15.0 - t))
            put(blade & (level > 0) & (glint > 0.93), b[4])
            put(blade & (level > 0) & (wind < 0.55), mat.guard[2]); put(blade & (level > 1) & (wind < 0.55) & ((pos.astype(int) % 5) == 0), mat.guard[4])
        elif mat.effect == 'geode':  # layers of rock, with a light that runs along them
            layer = (pos * 0.8 + 0.7 * np.sin(D * 1.1) + 40).astype(int)
            put(blade & (level > 1) & (layer % 5 == 0), b[1]); put(blade & (level > 0) & (layer % 5 == 2), b[4]); put(blade & (level > 1) & (layer % 11 == 3), (170, 58, 34))
            glint = 0.5 + 0.5 * np.cos(2 * math.pi * (pos / 20.0 - t))
            put(blade & (level > 1) & (glint > 0.95), b[5])
        elif mat.effect == 'gale':  # barbs of a feather, and gusts that run along them
            barb = (pos * 1.0 - np.abs(D - D[blade].mean() if blade.any() else D) * 0.9 + 60)
            put(blade & (level > 1) & (np.floor(barb).astype(int) % 3 == 0), b[2]); put(blade & (level > 0) & (sm >= 1.9) & (np.abs(D - D[blade].mean()) < 0.6), mat.guard[3])
            gust = (barb - t * 24) % 24
            put(blade & (level > 0) & (gust < 1.5), mat.gem[3]); put(blade & (level > 0) & (gust >= 1.5) & (gust < 2.6), b[5])
        elif mat.effect == 'nova':  # clouds of a night sky that drift along the blade
            cloud = np.sin(pos * 0.55 - t * 2 * math.pi) + np.sin(D * 1.3 + pos * 0.23 + 1.7) + 0.6 * np.sin(pos * 0.21 + t * 2 * math.pi)
            put(blade & (level > 1) & (cloud > 1.1), mat.gem[2]); put(blade & (level > 1) & (cloud > 0.55) & (cloud <= 1.1), b[3]); put(blade & (level > 0) & (cloud < -1.2), b[1])
        elif mat.effect == 'lightning':
            hum = blade & (level >= 1) & (level <= 4) & (((pos * 1.0 - f * 31 / F) % 10.3) < 1.6)
            put(hum, b[5])
            if f % 5 != 4:
                zig = np.random.default_rng(seed + f // 2)
                pts = np.argwhere(free & (out_d >= 1) & (out_d < 2.9))
                if len(pts):
                    for _ in range(3):
                        y, x = pts[zig.integers(len(pts))]
                        for k in range(zig.integers(3, 6)):
                            if 0 <= y < N and 0 <= x < N and not solid[y, x]: im[y, x] = (*(b[4] if k % 2 else b[3]), 255)
                            y += zig.choice([-1, -1, 0, 1]); x += zig.choice([1, 1, 0, -1])
        elif mat.effect in ('ember', 'frost', 'arc', 'current', 'sap', 'lode', 'breeze', 'starlit'):
            g = mat.gem
            wave = 0.5 + 0.5 * np.cos(2 * math.pi * (pos / 16.0 - t))
            lv = np.round(1 + wave * 3.6).astype(int)
            for k in range(6): put(vein & (lv == k), g[k])
            gem = parts == 'gem'; puls = int(round(1.2 * math.cos(2 * math.pi * t)))
            for k in range(6): put(gem & (np.clip(level + puls, 1, 5) == k), g[k])
            if mat.effect == 'frost':
                c = -8 + 60 * t; band = np.abs(pos - c + D * 0.35); put(blade & ~vein & (band < 0.9) & (level > 0), mat.blade[5])
            if mat.effect == 'current':       # bubbles going up the blade
                for y, x, start in drops:
                    k = (f + start) % F
                    yy, xx = y - k // 3, x + k // 3
                    if k < 9 and 0 <= yy < N and 0 <= xx < N and (blade[yy, xx] or free[yy, xx]): im[yy, xx] = (*g[5 if k % 3 else 4], 255)
            if mat.effect == 'arc' and f % 4 == 0:
                zig = np.random.default_rng(seed + f); pts = np.argwhere(free & (out_d < 1.6))
                if len(pts):
                    y, x = pts[zig.integers(len(pts))]
                    for k in range(4):
                        if 0 <= y < N and 0 <= x < N and not solid[y, x]: im[y, x] = (*g[3 + k % 2], 255)
                        y += zig.choice([-1, 0, 1]); x += zig.choice([1, 0, -1])
        if mat.effect in ('bloom', 'sap'):
            leafy = mat.blade if mat.effect == 'bloom' else mat.gem
            dot = lambda yy, xx, c, over=False: 0 <= yy < N and 0 <= xx < N and (over or not solid[yy, xx]) and im.__setitem__((yy, xx), (*c, 255))
            for y, x, dy, dx, start in sprouts:
                k = 0.5 + 0.5 * math.sin(2 * math.pi * (t + start / F))
                dot(y, x, leafy[1])
                if mat.effect == 'bloom' or k > 0.35:
                    sway = 1 if k > 0.6 else 0
                    dot(y + dy, x + (dx or sway), leafy[2]); dot(y + (dy or -sway), x + dx, leafy[3])
                if mat.effect == 'bloom' and k > 0.45: dot(y + dy * 2 - (1 if not dy else 0), x + dx * 2 + (1 if not dx else 0), leafy[4])
            if mat.effect == 'bloom':
                for y, x, start in buds:  # flowers that open and close
                    k = 0.5 + 0.5 * math.sin(2 * math.pi * (t + start / F))
                    g = mat.gem
                    for a, c in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                        dot(y + a, x + c, g[3 if k > 0.4 else 2], True)
                    if k > 0.75 and sm.max() > 2.4:
                        for a, c in ((-1, -1), (1, 1), (1, -1), (-1, 1)): dot(y + a, x + c, g[2], True)
                    dot(y, x, (255, 226, 92), True)
            for y, x, start in petals:  # petals or seeds in the air
                k = (f + start) % F
                if k < 11: dot(y + k // 3, x + int(round(1.4 * math.sin(k * 0.8))), (mat.gem[3] if mat.effect == 'bloom' else mat.gem[2]) if k % 4 else mat.gem[4])
        if mat.effect in ('gale', 'breeze'):
            dot = lambda yy, xx, c: 0 <= yy < N and 0 <= xx < N and not solid[yy, xx] and im.__setitem__((yy, xx), (*c, 255))
            for i, (y, x) in enumerate(plumes):  # they flutter
                out = (int(np.sign(y - iy[y, x])), int(np.sign(x - ix[y, x])))
                for k in range(5):
                    bend = int(round(0.9 * math.sin(2 * math.pi * t + k * 0.7 + i * 2) * k / 4))
                    yy, xx = y + out[0] * k + (k + bend if not out[0] else 0), x + out[1] * k - (k + bend if not out[1] else 0)
                    dot(yy, xx, mat.gem[2] if k == 4 else b[4]); dot(yy + 1, xx, b[2 if k else 1])
            path = ((0, 0), (0, 1), (-1, 2), (-2, 2), (-3, 1), (-3, 0), (-2, -1), (-1, 0))
            for y, x, start in curls:  # a line that draws a curl and fades from its tail
                k = (f + start) % F
                for i, (dy, dx) in enumerate(path):
                    if k - 5 < i <= k: dot(y + dy - k // 5, x + dx + k // 5, mat.gem[4 if i > k - 2 else 3 if i > k - 4 else 2])
        if mat.effect in ('nova', 'starlit'):
            for y, x, start in sparks:
                k = (f + start) % F
                if k < 6: im[y, x] = (*mat.gem[5 if k in (2, 3) else 4], 255)
                if k in (2, 3):
                    for dy, dx in ((0, 1), (1, 0), (0, -1), (-1, 0)):
                        if 0 <= y + dy < N and 0 <= x + dx < N and blade[y + dy, x + dx]: im[y + dy, x + dx] = (*mat.gem[3], 255)
            for y, x, start in twinkle:
                k = (f + start) % F
                cells = ((0, 0),) if k in (1, 5) else ((0, 0), (0, 1), (1, 0), (0, -1), (-1, 0)) if 2 <= k <= 4 else ()
                for dy, dx in cells:
                    if 0 <= y + dy < N and 0 <= x + dx < N and not solid[y + dy, x + dx]: im[y + dy, x + dx] = (*mat.gem[5 if not (dy or dx) else 3 if k == 3 else 2], 255)
        if mat.effect in ('geode', 'lode'):
            g = mat.gem
            for y, x, dy, dx, long, start in shards:
                shine = 0.5 + 0.5 * math.cos(2 * math.pi * (t + start / F))
                if not dy: dy = -1 if long > 1 else 0
                for k in range(long + 1):
                    yy, xx = y + dy * k, x + (dx or 1) * k
                    if 0 <= yy < N and 0 <= xx < N and not solid[yy, xx]: im[yy, xx] = (*g[min(2 + (k * 2) // (long + 1) + (shine > 0.7), 5)], 255)
                if mat.effect == 'geode' and 0 <= y - dy < N and 0 <= x - dx < N and blade[y - dy, x - dx]: im[y - dy, x - dx, :3] = g[1]
            for y, x, start in pebbles:
                yy = y + int(round(1.2 * math.sin(2 * math.pi * (t + start / F))))
                if 0 <= yy < N and not solid[yy, x] and im[yy, x, 3] == 0: im[yy, x] = (*(b[2] if start % 2 else b[3]), 255)
        frames.append(im)
    return Image.fromarray(np.clip(np.concatenate(frames), 0, 255).astype('uint8'), 'RGBA')


def sheet(names, mats, path, zoom=3, frame=0):
    W = Image.new('RGBA', (len(names) * (N * zoom + 6), len(mats) * (N * zoom + 6)), (139, 139, 139, 255))
    for r, m in enumerate(mats):
        for c, n in enumerate(names):
            im = draw(n, m); k = im.height // N
            im = im.crop((0, (frame % k) * N, N, (frame % k) * N + N)).resize((N * zoom,) * 2, 0)
            W.paste(im, (c * (N * zoom + 6) + 3, r * (N * zoom + 6) + 3), im)
    W.save(path)
