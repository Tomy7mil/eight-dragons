"""Draws the blocks, plants and items of the Echo: python3 blocks.py [sheet.png]
Everything is made from soft noise that repeats at the edges, a few ramps of colour and light from above; 32 pixels to a block."""
import json, math, sys
from pathlib import Path
import numpy as np
from PIL import Image
from scipy import ndimage as nd

OUT = Path(__file__).resolve().parents[2] / 'deep/src/main/resources/assets/dragon_deep/textures'
N = 32
hexc = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
ramp = lambda s: np.array([hexc(c) for c in s.split()], float)
# nothing here has ever seen the sun: night blue, black, the grey of old bone and the pale of dead skin; light is small and cold
STONE = ramp('0c1118 161e28 222c39 313e4d 465564 66747e'); GLOW = ramp('082228 10464e 2a8486 86cfc8 e4f6ee'); MOSS = ramp('0a0f11 121a1c 1c292a 2a3c3a 415652 6c867c'); SOIL = ramp('0a090c 131117 1c1a21 28252d 38343e')
DUST = ramp('0f0f12 19191d 26262b 36363c 4c4c52 6a6a70'); BONE = ramp('2e2a24 4c463a 6e6655 928a76 b4ab96 d4ccb8'); SAND = ramp('221f2a 352f40 4b4456 645c70 82798c a49cac'); CRYSTAL = ramp('242130 403a52 665e7c 938aa8 c0b9ce ece8f2')
STEM = ramp('1a1b20 2e2f35 484a50 686a6e 8a8b8c acaca8'); WOOD = ramp('14171b 22272d 333a41 4a5259 66706f 8a9290'); TEAL = ramp('040609 0a0e12 12181e 1d252c 2d3740 48545c'); ROSE = ramp('342f30 524a4a 736968 958a84 b4a9a0 d2c8bc'); AMBER = ramp('170a0c 2a1214 421e20 5c2e2e 7c4644 a47068')
ROOT = ramp('0c0f12 171c20 272e33 3c454a 586266 808a8a'); FELT = ramp('0d0f16 161a23 212632 2f3542 434a58'); GOLD = ramp('1c150c 38291a 5c482a 866e40 b09a68 d8cca0'); LEAF = ramp('12161a 21272b 394145 586264 808886 acb2ac')


def rng(seed): return np.random.default_rng(seed)


def soft(seed, scale, n=N, m=None):
    """noise that repeats, from about -1 to 1"""
    f = nd.gaussian_filter(rng(seed).random((n, m or n)), scale, mode='wrap'); return (f - f.mean()) / (f.std() * 2 + 1e-9)


def shade(t, colours, steps=None):
    t = np.clip(t, 0, 0.9999)
    if steps: t = (np.floor(t * steps) + 0.5) / steps
    v = t * (len(colours) - 1); i = v.astype(int); k = (v - i)[..., None]; rgb = colours[i] * (1 - k) + colours[np.minimum(i + 1, len(colours) - 1)] * k
    return np.dstack([rgb, np.full(t.shape, 255.0)])


def cells(seed, k, n=N, m=None):
    """far from the edge of each cell (0 at the edge), which cell, and far from its middle; repeats"""
    m = m or n; r = rng(seed); p = r.random((k, 2)) * (n, m); y, x = np.mgrid[0:n, 0:m]; d = []
    for q in p: dy, dx = np.abs(y + 0.5 - q[0]), np.abs(x + 0.5 - q[1]); d.append(np.hypot(np.minimum(dy, n - dy), np.minimum(dx, m - dx)))
    d = np.stack(d); o = np.sort(d, 0); return o[1] - o[0], d.argmin(0), o[0]


def save(a, name, frames=None, time=2, blend=True):
    p = OUT / f'{name}.png'; p.parent.mkdir(parents=True, exist_ok=True); im = np.concatenate(frames) if frames else a
    Image.fromarray(np.clip(im, 0, 255).astype(np.uint8), 'RGBA').save(p, optimize=True); m = p.with_suffix('.png.mcmeta')
    if frames: m.write_text(json.dumps({'animation': {'frametime': time, 'interpolate': blend}}) + '\n')
    elif m.exists(): m.unlink()
    SHEET.append((name, im[:im.shape[1]] if frames else im)); return a


SHEET = []


def bricks(rows, seed, jitter=0.12, gap=1):
    """height of a wall of bricks: rows of (height, [widths], shift)"""
    t = np.zeros((N, N)); edge = np.full((N, N), 9.0); y = 0; r = rng(seed)
    for h, ws, shift in rows:
        x = shift
        for w in ws:
            v = r.normal(0, jitter)
            for j in range(h):
                for i in range(w):
                    e = min(j, h - 1 - j, i, w - 1 - i); q = (y + j) % N, (x + i) % N; edge[q] = e; lit = 0.13 * (j == gap) - 0.12 * (j == h - 1) + 0.06 * (i == gap) - 0.07 * (i == w - 1); t[q] = v + lit if e >= 0 else 0
                    if j < gap or i < gap: t[q] = -0.34
            x += w
        y += h
    return t


def stone(seed, base=0.42, much=0.2):
    f = soft(seed, 4) * 0.5 + soft(seed + 1, 1.6) * 0.5 + soft(seed + 2, 0.7) * 0.35; lay = np.sin((np.mgrid[0:N, 0:N][0] + soft(seed + 3, 5) * 5) * math.tau / 16) * 0.35; return base + much * (f + lay)


def veins(seed, k=5, wide=0.8):
    e, _, _ = cells(seed, k); return np.clip(1 - e / wide, 0, 1)


def terrain():
    s = stone(3); save(shade(s, STONE, 14), 'block/echo_stone')
    a = shade(0.48 + 0.1 * (soft(9, 5) + soft(10, 1.2) * 0.4), STONE, 16); e = np.minimum.reduce([*np.mgrid[0:N, 0:N], N - 1 - np.mgrid[0:N, 0:N][0], N - 1 - np.mgrid[0:N, 0:N][1]]); y, x = np.mgrid[0:N, 0:N]
    a[..., :3] *= (1 + 0.34 * ((y == 0) | (x == 0)) - 0.34 * ((y == N - 1) | (x == N - 1)) + 0.0 * e)[..., None]; save(a, 'block/polished_echo_stone')
    b = bricks([(8, [16, 16], 0), (8, [16, 16], 8), (8, [16, 16], 0), (8, [16, 16], 8)], 21); save(shade(0.46 + b + 0.09 * soft(22, 1.4), STONE, 16), 'block/echo_bricks')
    b = bricks([(8, [8] * 4, 0), (8, [8] * 4, 4), (8, [8] * 4, 0), (8, [8] * 4, 4)], 25, 0.09); save(shade(0.4 + b + 0.07 * soft(26, 1.2), STONE, 16), 'block/echo_tiles')
    # a pillar with flutes, and its rings from above
    f = 0.42 + 0.2 * np.cos(x * math.tau / 8) + 0.08 * soft(31, 1.6); f[(y < 3) | (y > 28)] = 0.62 + 0.05 * soft(32, 1)[(y < 3) | (y > 28)]; f[(y == 3) | (y == 28)] = 0.12; f[(y == 0)] += 0.16; save(shade(f, STONE, 16), 'block/echo_pillar')
    r = np.maximum(np.abs(x - 15.5), np.abs(y - 15.5)); save(shade(0.44 + 0.16 * (r < 14) - 0.3 * (np.abs(r - 13.5) < 1) - 0.24 * (np.abs(r - 7.5) < 1) + 0.08 * soft(33, 1.4), STONE, 16), 'block/echo_pillar_top')
    # carved: an ear of rings that shines
    a = shade(0.4 + 0.08 * soft(35, 1.4) - 0.2 * (e == 1), STONE, 16); d = np.hypot(x - 15.5, y - 17.5); on = np.zeros((N, N), bool)
    for q in (3.5, 7.5, 11.5): on |= (np.abs(d - q) < 0.75) & (y < 21)
    on |= (np.abs(x - 15.5) < 1) & (y > 17) & (y < 27); a[nd.binary_dilation(on) & ~on, :3] *= 0.45; a[on] = shade(0.55 + 0.3 * soft(36, 3) + 0.2 * (d < 5), GLOW)[on]; save(a, 'block/chiseled_echo')
    # veins of what still sounds
    a = shade(s, STONE, 14); c, i, m = cells(41, 7); on = (m < 3.1) & (soft(42, 0.7) > -0.9); a[nd.binary_dilation(on) & ~on, :3] *= 0.5; a[on] = shade(0.95 - m / 5 + 0.12 * soft(43, 0.7), GLOW, 9)[on]; save(a, 'block/resonant_vein')
    # ground
    so = 0.45 + 0.22 * (soft(51, 1.8) + 0.6 * soft(52, 0.7)); save(shade(so, SOIL, 12), 'block/echo_soil')
    def moss(seed): return 0.4 + 0.2 * (soft(seed, 2.2) + 0.8 * soft(seed + 1, 0.8))
    top = shade(moss(55), MOSS, 14); h = (soft(57, 0.5) > 1.25); top[h] = (*hexc('7c948c'), 255); save(top, 'block/murmur_moss_top')
    side = shade(so, SOIL, 12); hang = 9 + (soft(58, 1.1, N)[0] * 5).round(); m2 = shade(moss(59) + 0.12, MOSS, 14); on = y < hang[None, :]; side[on] = m2[on]; low = y == hang[None, :]; side[low, :3] *= 0.55; dots = on & (soft(60, 0.5) > 1.1); side[dots & (soft(60, 0.5) > 1.4)] = (*hexc('6c867c'), 255); save(side, 'block/murmur_moss_side')
    d = 0.56 + 0.13 * soft(61, 5) + 0.12 * soft(62, 0.8) + 0.08 * np.sin((y + 3 * soft(63, 4)) * math.tau / 8); save(shade(d, DUST, 14), 'block/titan_dust')
    g = 0.6 + 0.2 * nd.gaussian_filter1d(soft(65, 0.8), 5, axis=0, mode='wrap') * 1.6 + 0.08 * soft(66, 1); g -= 0.4 * veins(67, 4, 0.55) * (soft(68, 3) > 0); save(shade(g, BONE, 14), 'block/titan_bone')
    r = np.hypot(x - 15.5, y - 15.5); t = 0.58 + 0.14 * np.sin(r * 1.1 + soft(69, 3)) - 0.32 * (r > 14.6) + 0.1 * soft(70, 1); hole = r < 6 + soft(71, 2); t[hole] = 0.18 + 0.12 * soft(72, 0.8)[hole]; save(shade(t, BONE, 14), 'block/titan_bone_top')
    d = 0.58 + 0.1 * np.sin((y * 1.0 + x * 0.25 + 3 * soft(75, 5)) * math.tau / 8) + 0.13 * soft(76, 0.7) + 0.06 * soft(77, 4); a = shade(d, SAND, 14); a[soft(78, 0.45) > 1.35] = (*hexc('a49cac'), 255); save(a, 'block/singing_sand')


def crystals():
    y, x = np.mgrid[0:N, 0:N]
    def facets(seed, k, base=0.5):
        e, i, m = cells(seed, k); r = rng(seed + 5).random(k) * 0.42 + base - 0.2; t = r[i] + 0.1 * (x - y) / N; return t + 0.34 * np.clip(1 - e / 1.1, 0, 1), e
    t, e = facets(81, 9); a = shade(t, CRYSTAL, 18); a[..., 3] = 176 + 70 * np.clip(1 - e / 1.6, 0, 1); save(a, 'block/singing_crystal')
    fr = []
    for k in range(8):
        t, e = facets(83, 7, 0.62); d = np.hypot(x - 15.5, y - 15.5); b = shade(t + 0.34 * np.exp(-(d / 9) ** 2) * (1 + 0.3 * math.sin(k * math.tau / 8)), CRYSTAL, 18); fr.append(b)
    save(None, 'block/crystal_lamp', fr, 5); save(shade(facets(83, 7, 0.62)[0] * 0.42, CRYSTAL, 18), 'block/crystal_lamp_shut')
    # somebody in the crystal: the same facets, and a shape a little darker than they are
    y, x = np.mgrid[0:N, 0:N]; base_, _ = facets(83, 7, 0.5)
    for q in ('', '_low'):
        b = (np.hypot((x - 15.5) / 4.2, (y - 11) / 5.6) < 1) | (np.abs(x - 15.5) < 1.9) & (y > 14) | (np.abs(x - 15.5) < np.minimum(8.4, (y - 17) * 2.6)) & (y > 17) if not q else (np.abs(x - 15.5) < 7.4 - 0.11 * y) & ~((np.abs(x - 15.5) < 0.9) & (y > 13))
        near_ = nd.gaussian_filter(b.astype(float), 1.3); a = shade(base_ * (1 - 0.72 * near_), CRYSTAL, 18); save(a, f'block/frozen_crystal{q}')
    lens = 0.5 + 0.3 * np.cos((x - 15.5) * math.tau / 11) * np.cos((y - 15.5) * math.tau / 11); a = shade(lens, GLOW, 12); fr_ = (x % 16 < 2) | (y % 16 < 2) | (x > 29) | (y > 29); a[fr_] = shade(0.4 + 0.1 * soft(97, 1), STONE, 10)[fr_]; save(a, 'block/lighthouse_lamp')
    ry, rx = np.mgrid[0:32, 0:128]; a = np.zeros((32, 128, 4)); a[..., :3] = 255; a[..., 3] = 255 * np.exp(-((ry - 15.5) / 6.5) ** 2) * np.clip(1 - rx / 126, 0, 1) ** 1.4 * np.clip(rx / 5, 0, 1); save(a, 'block/ray')
    # what shines in the vault and under the caps: a dull skin with one small cold light in it, and the same after it has shut
    d = np.hypot(x - 15.5, (y - 15.5) * 1.15); skin = 0.34 + 0.16 * soft(91, 3) + 0.08 * soft(92, 1) - 0.18 * np.clip(1 - np.abs(d - 9.5) / 1.6, 0, 1) - 0.1 * np.clip(1 - np.abs(d - 13) / 1.2, 0, 1); fr = []
    for k in range(12):
        a = shade(skin, STEM, 12); w = 7.2 + 0.7 * math.sin(k * math.tau / 12); on = d < w; a[on] = shade(0.98 - 0.62 * (d / w) ** 1.6 + 0.06 * soft(93, 1), GLOW, 14)[on]; fr.append(a)
    save(None, 'block/star_crystal', fr, 7); a = fr[0].copy(); a[d >= 7.2] = 0; save(a, 'block/star_crystal_light'); a = shade(skin, STEM, 12); a[d < 8] = shade(0.16 + 0.12 * (d / 8), STEM, 12)[d < 8]; a[np.abs(y - 15.5 - 2.4 * np.cos((x - 15.5) / 6.5)) * (d < 8) + 9 * (d >= 8) < 0.8] = (*hexc('07090c'), 255); save(a, 'block/star_crystal_shut')
    # windows: a dim room behind four panes, and in some of them somebody
    fx, fy = (x < 4) | (x > 27), (y < 3) | (y > 28); cross = (np.abs(x - 15.5) < 1.2) | (np.abs(y - 15.5) < 1.2); fr_ = shade(0.42 + 0.1 * soft(95, 1.4), STONE, 14)
    def pane(seed, lit, who=None):
        t = (0.52 + 0.1 * soft(seed, 4) + 0.1 * (y / 32)) if lit else 0.1 + 0.05 * soft(seed, 3) + 0.1 * ((x + y) % 32 < 3); a = shade(t, ramp('1c1710 3a2e1c 5e4c2e 84704a a8946a') if lit else STONE, 12)
        if who is not None:
            b = ((np.hypot((x - 15.5) / 4.6, (y - 13) / 6.4) < 1) | (np.abs(x - 15.5) < 2.2) & (y > 17) | (np.abs(x - 15.5) < np.minimum(9, (y - 21) * 2.4)) & (y > 21)) if who == 'top' else (np.abs(x - 15.5) < 9 - y * 0.05) & (y < 33); a[b] = shade(0.12 + 0.03 * soft(97, 2), STONE, 10)[b]
        a[cross] = fr_[cross]; a[fx | fy] = fr_[fx | fy]; edge = ((x == 4) | (x == 27) | (y == 3) | (y == 28)) & ~(fx | fy); a[edge, :3] *= 0.5; return a
    def only(a):
        a = a.copy(); a[cross | fx | fy] = 0; return a
    for q in ('', '_low'): save(only(pane(95, True)), f'block/ember_star{q}_light'); w_ = pane(95, True, 'low' if q else 'top'); k_ = w_[..., 0] < 46; w_ = only(w_); w_[k_] = 0; save(w_, f'block/ember_star_who{q}_light')
    for q in ('', '_low'): save(pane(95, True), f'block/ember_star{q}'); save(pane(95, True, 'low' if q else 'top'), f'block/ember_star_who{q}'); save(pane(95, False), f'block/ember_star_shut{q}')
    # a cluster: five spears
    a = np.zeros((N, N, 4)); r = rng(99)
    for cx, h, w, lean in ((15.5, 27, 3.2, 0), (9.5, 18, 2.6, -0.2), (22, 20, 2.7, 0.18), (5, 10, 2, -0.3), (27, 11, 2, 0.32)):
        for j in range(h):
            yy = N - 1 - j; half = w * (1 if j < h * 0.62 else (h - j) / (h * 0.38)); mid = cx + lean * j
            for i in range(N):
                dx = i - mid
                if abs(dx) <= half: a[yy, i] = (*shade(np.array([[0.42 + 0.3 * j / h + 0.2 * (dx < -half * 0.2) - 0.14 * (dx > half * 0.45) + 0.2 * (abs(dx) > half - 0.9) * (dx < 0)]]), CRYSTAL)[0, 0, :3], 255)
    save(a, 'block/crystal_cluster')


def lamp_wood():
    y, x = np.mgrid[0:N, 0:N]; g = nd.gaussian_filter1d(soft(101, 0.9), 6, axis=0, mode='wrap') * 1.6; t = 0.46 + 0.24 * g + 0.06 * soft(102, 1); a = shade(t, STEM, 14)
    pores = np.zeros((N, N), bool)
    for cy, cx in ((5, 7), (13, 20), (21, 4), (27, 26), (18, 13), (3, 28)): pores |= (np.hypot((y - cy) * 0.7, x - cx) < 1.7)
    a[nd.binary_dilation(pores) & ~pores, :3] *= 0.6; a[pores] = (*hexc('08090c'), 255); save(a, 'block/lamp_stem')
    r = np.hypot(x - 15.5, y - 15.5); t = 0.6 + 0.16 * np.sin(r * 1.5 + 1.2 * soft(103, 3)) - 0.36 * (r > 14.2) + 0.1 * (r < 3); save(shade(t, STEM, 14), 'block/lamp_stem_top')
    def plank(seed, vertical=False):
        t = np.zeros((N, N)); q = rng(seed)
        for k in range(4):
            v = q.normal(0, 0.05); g = nd.gaussian_filter1d(soft(seed + k, 0.8), 5, axis=1, mode='wrap') * 1.5; t[k * 8:(k + 1) * 8] = 0.5 + v + 0.14 * g[k * 8:(k + 1) * 8]; t[k * 8] += 0.12; t[k * 8 + 7] = 0.12; j = int(q.integers(0, 32)); t[k * 8:k * 8 + 7, j] = 0.16
        return t
    p = plank(110); save(shade(p, WOOD, 16), 'block/lamp_planks')
    # door: an arch with a round window of light
    d = shade(np.vstack([plank(115), plank(120)]).T[:, :].T.repeat(1, 0) if False else np.vstack([np.rot90(plank(115)), np.rot90(plank(120))]), WOOD, 16); yy, xx = np.mgrid[0:64, 0:N]; fr = (xx < 3) | (xx > 28) | (yy < 3) | (yy > 60) | (np.abs(yy - 34) < 2); d[fr] = shade(0.34 + 0.08 * soft(121, 1, 64, 32) + 0.16 * ((xx == 0) | (yy == 0)), WOOD, 16)[fr]
    c = np.hypot(xx - 15.5, yy - 17); d[(c < 10) & (c >= 8.2), :3] *= 0.45; g = c < 8.2; d[g] = shade(0.5 + 0.3 * np.cos(np.arctan2(yy - 17, xx - 15.5) * 6) * (c / 8) + 0.3 * (c < 3), TEAL)[g]; k = np.hypot(xx - 25, yy - 40) < 1.8; d[k] = shade(np.full((64, 32), 0.7), GOLD)[k]
    save(d[:32], 'block/lamp_door_top'); save(d[32:], 'block/lamp_door_bottom'); im = np.zeros((64, 64, 4)); im[:, 16:48] = d; save(im, 'item/lamp_door')
    t = shade(plank(125), WOOD, 16); c = np.maximum(np.abs(x - 15.5), np.abs(y - 15.5)); t[c > 13] = shade(0.36 + 0.06 * soft(126, 1), WOOD, 16)[c > 13]
    for cy in (10.5, 20.5):
        for cx in (10.5, 20.5): q = np.maximum(np.abs(x - cx), np.abs(y - cy)); t[q < 3.6] = 0; t[(q >= 3.6) & (q < 4.6), :3] *= 0.6
    save(t, 'block/lamp_trapdoor')
    for name, col, seed, vein, base in (('teal_cap', TEAL, 131, '5c7c84', 0.42), ('rose_cap', ROSE, 135, '5a5a78', 0.62), ('amber_cap', AMBER, 139, '20080c', 0.5)):
        fold = np.abs(np.sin((x + 3.2 * soft(seed + 4, 4)) * math.tau / 16)); t = base + 0.1 * soft(seed + 1, 4) + 0.05 * soft(seed + 2, 1) + 0.16 * (fold - 0.6) - 0.12 * (fold < 0.16); a = shade(t, col, 12); e, _, _ = cells(seed, 5); on = (e < 0.7) & (soft(seed + 6, 3) > -0.1); k = np.clip(1 - e / 0.7, 0, 1)[on][:, None] * 0.7; a[on, :3] = a[on, :3] * (1 - k) + np.array(hexc(vein)) * k; save(a, f'block/{name}')
    g = nd.gaussian_filter1d(soft(141, 1), 6, axis=0, mode='wrap') * 1.6; t = 0.42 + 0.22 * g; a = shade(t, ROOT, 14); e = veins(143, 4, 0.9) * (soft(144, 2) > -0.3); a[e > 0.3] = shade(0.2 + 0.2 * e, ROOT)[e > 0.3]; save(a, 'block/sky_root')
    r = np.hypot(x - 15.5, y - 15.5); t = 0.5 + 0.2 * np.sin(r * 1.2 + 2 * soft(145, 3)); a = shade(t, ROOT, 14); a[r < 3.5] = shade(np.full((N, N), 0.08), ROOT)[r < 3.5]; save(a, 'block/sky_root_top')
    # leaves: strands of hair
    a = np.zeros((N, N, 4)); q = rng(151); line_ = np.stack([np.roll(nd.gaussian_filter1d(q.random(N), 1.0, mode='wrap'), 0) for _ in range(1)])[0]; line_ = (line_ - line_.mean()) / line_.std()
    for i_ in range(N):
        wob = np.round(1.6 * np.sin((np.arange(N) + 5 * i_) * math.tau / 32) + 0.8 * np.sin((np.arange(N) + 11 * i_) * math.tau / 16)).astype(int); top_ = q.integers(0, 32); gap_ = q.integers(6, 15)
        for j_ in range(N):
            if (j_ - top_) % 32 < gap_ and i_ % 3: continue
            a[j_, (i_ + wob[j_]) % N] = (*shade(np.array([[0.4 + 0.13 * line_[i_] + 0.1 * math.sin((j_ - top_) * math.tau / 32)]]), LEAF, 12)[0, 0, :3], 255)
    save(a, 'block/hush_leaves')


def blade(a, x0, y0, x1, y1, w0, w1, col, seed=0, curve=0.0, t0=0.2, t1=0.9):
    """a stroke that gets thinner, from its root to its tip"""
    n = 90; H, W = a.shape[:2]
    for k in range(n + 1):
        s = k / n; cx = x0 + (x1 - x0) * s + curve * math.sin(s * math.pi); cy = y0 + (y1 - y0) * s; w = w0 + (w1 - w0) * s
        for i in range(max(0, int(cx - w - 1)), min(W, int(cx + w + 2))):
            j = int(round(cy))
            if 0 <= j < H and abs(i - cx) <= w: a[j, i] = (*shade(np.array([[t0 + (t1 - t0) * s + 0.14 * ((i - cx) < 0) - 0.1 * ((i - cx) > w * 0.4)]]), col)[0, 0, :3], 255)


def disc(a, cx, cy, rx, ry, col, base=0.6, much=0.3):
    y, x = np.mgrid[0:a.shape[0], 0:a.shape[1]]; d = np.hypot((x - cx) / rx, (y - cy) / ry); on = d <= 1; a[on] = shade(base + much * (0.6 - d - 0.5 * (y - cy) / ry * 0.5), col, 12)[on]


def plants():
    r = rng(201); a = np.zeros((N, N, 4))
    for k in range(13): x0 = 3 + k * 2.1 + r.normal(0, 0.8); blade(a, x0, 31, x0 + r.normal(0, 4), 31 - r.uniform(9, 22), 1.1, 0.3, MOSS, curve=r.normal(0, 1.5), t0=0.15, t1=0.85)
    for k in range(3): x0 = r.uniform(5, 27); blade(a, x0, 31, x0 + r.normal(0, 3), 31 - r.uniform(16, 24), 0.8, 0.3, LEAF, curve=r.normal(0, 2), t0=0.2, t1=0.9)
    save(a, 'block/murmur_grass')
    # the shy flower: open, and shut
    for name, op in (('hush_bloom_open', True), ('hush_bloom_shut', False)):
        a = np.zeros((N, N, 4)); blade(a, 16, 31, 15.5, 12, 1.0, 0.8, MOSS, curve=1.2, t0=0.2, t1=0.7); blade(a, 16, 28, 8, 20, 1.6, 0.3, MOSS, t0=0.3); blade(a, 16, 26, 24, 19, 1.5, 0.3, MOSS, t0=0.3)
        if op:
            for dx, dy in ((-9, -5), (9, -5), (-6, -9), (6, -9), (0, -11), (-10, 0), (10, 0)): blade(a, 15.5, 13, 15.5 + dx, 13 + dy, 2.3, 0.4, ramp('14161e 262a36 444a5c 767e92 b4bcc8'), t0=0.15, t1=0.95)
            disc(a, 15.5, 12, 3, 2.6, GLOW, 0.8)
        else: disc(a, 15.5, 11, 3.4, 5.4, ramp('101218 1c2028 2c323e 464e5c'), 0.5); blade(a, 15.5, 15, 15.5, 6, 0.5, 0.3, ramp('08090c 12141a'))
        save(a, f'block/{name}')
    a = np.zeros((N, N, 4))
    # dead man's fingers: they come out of the ground, a little bent, with pale nails
    for x0, x1, h, w in ((9, 6.5, 13, 2.0), (13, 12, 20, 2.2), (17, 17.6, 23, 2.3), (21, 22.6, 19, 2.1), (25, 28, 10, 1.9)):
        blade(a, x0, 31, x0 + (x1 - x0) * 0.4, 31 - h * 0.55, w + 0.3, w, STEM, t0=0.08, t1=0.5); blade(a, x0 + (x1 - x0) * 0.4, 31 - h * 0.55, x1, 31 - h, w + 0.2, w - 0.5, STEM, t0=0.45, t1=0.78); disc(a, x0 + (x1 - x0) * 0.4, 31 - h * 0.55, w + 0.5, 1.2, STEM, 0.34, 0.2); disc(a, x1, 31 - h + 1.6, max(1.1, w - 1.0), 1.6, ROSE, 0.85, 0.2)
    save(a, 'block/lamp_sprout'); a = np.zeros((N, N, 4)); r = rng(215)
    for k in range(8): x0 = 5 + k * 3.1 + r.normal(0, 0.6); h = r.uniform(18, 29); blade(a, x0, 31, x0 + r.normal(0, 2), 31 - h, 0.8, 0.5, LEAF, t0=0.2, t1=0.9); q = 31 - h; [a.__setitem__((int(q + j), int(np.clip(x0 + (j < 3) * 0.4, 0, 31))), (*hexc('6a726e' if j < 2 else 'a0dcd0'), 255)) for j in range(6) if 0 <= q + j < 32]
    save(a, 'block/pale_reed')
    for name, end, bead in (('light_vine', 40, None), ('light_vine_tip', 24, True), ('light_vine_tip_shut', 24, False)):
        a = np.zeros((N, N, 4)); r = rng(221)
        for k in range(9):
            x0 = 7.5 + k * 2 + r.normal(0, 0.4); ph = r.uniform(0, math.tau); long = 40 if end > 32 else end - abs(k - 4) * 2.6 + r.uniform(-4, 5); c = 0.32 + 0.4 * r.random()
            for j_ in range(int(min(N, long))): a[j_, int(round(x0 + 1.3 * math.sin(j_ * math.tau / 32 + ph))) % N] = (*shade(np.array([[c - 0.1 * (j_ > long - 4)]]), LEAF)[0, 0, :3], 255)
        if bead is not None: a[18:27, 15:17] = (*hexc('394145'), 255); disc(a, 15.5, 28, 2.4, 3, GLOW if bead else STEM, 0.85 if bead else 0.3, 0.3)
        save(a, f'block/{name}')


def lantern():
    """in the order of the game's own lantern: sides at the top, lid below, chain to the right"""
    metal = ramp('0c1013 1c2328 303a42 4c5962 74838a')
    for name, lit in (('pale_lantern', True), ('pale_lantern_shut', False)):
        a = np.zeros((N, N, 4)); y, x = np.mgrid[0:N, 0:N]; t = 0.5 + 0.12 * soft(601, 1); m2 = shade(t, metal, 10)
        def put(x0, y0, x1, y1): on = (x >= x0 * 2) & (x < x1 * 2) & (y >= y0 * 2) & (y < y1 * 2); a[on] = m2[on]; return on
        side = put(0, 2, 6, 9); put(1, 0, 5, 2); put(0, 9, 6, 15); g = (x >= 2) & (x < 10) & (y >= 6) & (y < 16) & (np.abs(x - 5.5) > 0.9); r = np.hypot((x - 5.5) / 4.6, (y - 11.5) / 6)
        a[g] = shade(np.clip(1.0 - 0.7 * r, 0, 1), GLOW, 10)[g] if lit else shade(0.1 + 0.1 * (y - 6) / 10, metal, 10)[g]; b = side & ~g; a[b & ((x < 1) | (y < 5)), :3] *= 1.25; a[b & ((x > 10) | (y > 16)), :3] *= 0.6
        for x0, y0, x1, y1 in ((11, 1, 14, 5), (11, 6, 14, 12)):
            on = (x >= x0 * 2) & (x < x1 * 2) & (y >= y0 * 2) & (y < y1 * 2); k = on & (((y // 4) % 2 == 0) & ((x == x0 * 2 + 1) | (x == x1 * 2 - 2)) | ((y // 4) % 2 == 1) & (np.abs(x - (x0 + x1) + 0.5) < 1)); a[k] = m2[k]
        save(a, f'block/{name}')
        if lit:
            a = np.zeros((N, N, 4)); body = (np.abs(x - 15.5) < 7) & (y > 10) & (y < 28); lid = (np.abs(x - 15.5) < 4.6) & (y > 6) & (y < 11); a[body | lid] = m2[body | lid]; g = (np.abs(x - 15.5) < 5) & (y > 13) & (y < 26) & (np.abs(x - 15.5) > 0.9); a[g] = shade(np.clip(1 - 0.75 * np.hypot((x - 15.5) / 6, (y - 19.5) / 8), 0, 1), GLOW, 10)[g]; ring = (np.abs(np.hypot(x - 15.5, y - 4) - 3) < 0.9); a[ring] = m2[ring]; save(a, 'item/pale_lantern')


def quiet():
    y, x = np.mgrid[0:N, 0:N]; t = 0.5 + 0.12 * soft(231, 0.6) + 0.1 * soft(232, 3) + 0.05 * np.sin((x + y) * math.tau / 4); a = shade(t, FELT, 12); seam = (x % 16 == 0) | (y % 16 == 0); a[seam, :3] *= 0.72; st = seam & ((x + y) % 4 < 2); a[st] = (*hexc('4a5468'), 255); save(a, 'block/hush_felt')
    # bell of calm: metal of the body, felt of its foot
    b = 0.5 + 0.18 * np.cos((x - 11) * math.tau / 40) + 0.06 * soft(235, 1); b[(y % 16) == 3] = 0.85; b[(y % 16) == 4] = 0.2; a = shade(b, GOLD, 14); r = np.zeros((N, N), bool)
    for q in (0, 1): r |= np.abs(np.hypot((x % 16) - 7.5, (y % 16) - 10) - 3 + q * 1.8) < 0.5
    a[r] = (*hexc('ffdc94'), 255); save(a, 'block/calm_bell'); save(shade(0.62 + 0.2 * soft(236, 3), ramp('8a4a10 d88a2c ffc868 fff0c0'), 10), 'block/calm_light')
    s = 0.62 + 0.16 * np.sin((np.hypot(x - 22, y - 26) - np.arctan2(y - 26, x - 22) * 2.5) * 1.3) + 0.06 * soft(238, 1); a = shade(s, ramp('3a363a 68605e 968c84 bcb2a6 dcd4c8'), 14); save(a, 'block/echo_shell')
    a = shade(0.35 + 0.3 * np.exp(-(np.hypot(x - 15.5, y - 15.5) / 9) ** 2) + 0.05 * soft(239, 1), GLOW, 12); save(a, 'block/echo_shell_inside')


def portal():
    """dark water full of slow light: 128 pixels wide, so that it goes on over four blocks, and it comes back to where it was"""
    M = 128; F = 24; y, x = np.mgrid[0:M, 0:M] / M * math.tau; fr = []; cols = ramp('01040c 031226 06304a 0c6a7c 34d0c4 d8fff4'); r = rng(301); st = r.random((90, 4))
    for k in range(F):
        p = k / F * math.tau; u = x + 0.5 * np.sin(2 * y + p) + 0.3 * np.sin(3 * x - y + 2); v = y + 0.5 * np.cos(2 * x - p) + 0.25 * np.sin(2 * y + 3 * x + p)
        w = np.sin(2 * u + np.cos(3 * v + p)) + np.sin(3 * v - 2 * np.cos(u - p)) * 0.8 + 0.5 * np.sin(5 * u + 2 * v + p); w = w / 2.3; line = np.exp(-(w / 0.11) ** 2); t = 0.14 + 0.1 * w + 0.36 * line + 0.18 * np.exp(-((w - 0.5) / 0.08) ** 2)
        a = shade(t, cols, 26); a[..., 3] = 196 + 50 * np.clip(line, 0, 1)
        for sy, sx, ph, big in st:
            b = 0.5 + 0.5 * math.sin(p + ph * math.tau); cy, cx = int(sy * M), int((sx * M))
            if b < 0.25: continue
            for dy, dx, s in ((0, 0, 1), (0, 1, 0.4), (0, -1, 0.4), (1, 0, 0.4), (-1, 0, 0.4)) if big > 0.75 else ((0, 0, 0.9),): q = (cy + dy) % M, (cx + dx) % M; a[q][:3] = a[q][:3] * (1 - b * s) + np.array(hexc('d8fff8')) * b * s; a[q][3] = max(a[q][3], 200 + 55 * b * s)
        fr.append(a)
    save(None, 'block/echo_portal', fr, 3)


HUES = ('1c1028 40285c 74529a b49cc8 ece2f4', '0c1628 20385c 4a6e98 94b0c8 e2ecf2', '0a1c1a 1c423c 447c70 8cb4a8 deeee8', '241a0c 50401e 8c7440 c0ac7c f0e8d0', '280c14 58202e 8e4a58 c0929a f0e0e2')


def organ():
    """The five keys of a crystal organ, asleep and lit, and the ear in the middle."""
    y, x = np.mgrid[0:N, 0:N]
    for k, h in enumerate(HUES):
        c = ramp(h); col = np.abs(x - 15.5) / 16; lines = ((x + 4) % 8 == 0); t = 0.34 + 0.24 * (1 - col) + 0.1 * soft(500 + k, 3) + 0.2 * (y < 3) - 0.16 * lines + 0.1 * (((x - y * 0.6) // 5) % 2)
        save(shade(t, c, 14), f'block/organ_crystal_{k}'); save(shade(t * 0.5 + 0.5 + 0.12 * (1 - col), c, 14), f'block/organ_crystal_{k}_lit')
    d = np.hypot(x - 15.5, y - 15.5); a = np.arctan2(y - 15.5, x - 15.5); base = shade(stone(521, 0.36), STONE, 14); fr = []
    spiral = (np.abs(((d / 4.2 - a / math.tau) % 1) - 0.5) < 0.2) & (d < 13) & (d > 1.5); ring_ = (d > 13.6) & (d < 15)
    for k in range(8):
        b = base.copy(); b[nd.binary_dilation(spiral, iterations=1) & ~spiral, :3] *= 0.5; w = 0.62 + 0.3 * np.sin(d * 0.6 - k * math.tau / 8); b[spiral] = shade(w, GLOW, 12)[spiral]; b[ring_] = shade(0.6 + 0.1 * soft(523, 1), GOLD, 10)[ring_]; fr.append(b)
    save(None, 'block/organ_core_top', fr, 4); b = shade(0.42 + 0.1 * soft(531, 2) + 0.12 * (y < 2) - 0.12 * (y > 29), STONE, 14); band = (y > 8) & (y < 13); b[band] = shade(0.55 + 0.1 * soft(533, 1) - 0.08 * (y - 10), GOLD, 10)[band]
    g = (y > 17) & (y < 28) & (np.abs((x % 8) - 3.5) < 1.6); b[g] = shade(0.6 + (22 - y) * 0.03, GLOW, 10)[g]; save(b, 'block/organ_core_side')


def particle():
    # somebody who lies on their back under the water: a long body, a face without anything in it, hair that drifts. Seen from above
    for k in range(3):
        M = 64; a = np.zeros((M, M, 4)); y, x = np.mgrid[0:M, 0:M].astype(float); r = rng(700 + k); bend = 1.8 * np.sin(y / 15 + k * 1.7); cx = 31.5 + bend; v = np.zeros((M, M))
        head = np.hypot((x - cx) / 4.1, (y - 13) / 5.4); v = np.maximum(v, 0.95 * np.clip((1.12 - head) / 0.3, 0, 1)); neck = np.clip((2.0 - np.abs(x - cx)) / 1.2, 0, 1) * (y > 16) * (y < 23) * 0.6; v = np.maximum(v, neck)
        w = np.interp(y, [20, 23, 29, 38, 44, 60], [2.5, 7.2, 5.6, 4.2, 4.8, 1.6]); body = np.clip((w - np.abs(x - cx)) / 2.0, 0, 1) * (y > 20) * np.clip((61 - y) / 16, 0, 1); v = np.maximum(v, 0.72 * body); split = np.exp(-((x - cx) / 0.9) ** 2) * (y > 44); v = v * (1 - 0.6 * split)
        for sd in (-1, 1):
            out = np.interp(y, [22, 32, 44, 50], [6.8, 9.2 + 1.5 * k, 11.5 + 2 * k, 12 + 2 * k]); v = np.maximum(v, 0.6 * np.clip((1.9 - np.abs(x - cx - sd * out)) / 1.4, 0, 1) * (y > 22) * np.clip((50 - y) / 5, 0, 1))
        hair = np.zeros((M, M))
        for q in range(16):
            an = -math.pi / 2 + (q - 7.5) * 0.2 + r.normal(0, 0.07); L = r.uniform(9, 17); ph = r.uniform(0, 6)
            for s_ in np.linspace(0, 1, 60): px = 31.5 + 1.8 * math.sin(13 / 15 + k * 1.7) + math.cos(an) * (3.4 + L * s_) + 1.6 * math.sin(ph + s_ * 5) * s_; py = 13 + math.sin(an) * (4 + L * s_ * 0.72); hair[int(np.clip(py, 0, M - 1)), int(np.clip(px, 0, M - 1))] = max(hair[int(np.clip(py, 0, M - 1)), int(np.clip(px, 0, M - 1))], 0.5 * (1 - 0.7 * s_))
        v = nd.gaussian_filter(np.maximum(v, 0), 0.9); hair = nd.gaussian_filter(hair, 0.7) * (head > 1); tone_ = 0.86 + 0.14 * np.clip(1 - head, 0, 1) - 0.12 * np.exp(-(np.hypot((x - cx) / 1.6, (y - 16.4) / 0.9)) ** 2); a[..., 0] = 255 * tone_; a[..., 1] = 255 * tone_; a[..., 2] = 255 * tone_; dark_ = hair > v; a[dark_, :3] = (92, 104, 112); a[..., 3] = 235 * np.clip(np.maximum(v, hair), 0, 1); save(a, f'particle/shape_{k}')
    for k in range(3):
        a = np.zeros((8, 8, 4)); y, x = np.mgrid[0:8, 0:8]; d = np.hypot(x - 3.5, y - 3.5); a[..., :3] = 255; a[..., 3] = np.clip(1.15 - d / (2.4 + 0.5 * k), 0, 1) ** 1.6 * 255; save(a, f'particle/mote_{k}')


def night():
    """what the dark shows: eyes in four steps from open to shut (three kinds of them), a long bare foot and a boot in the ash, and torches that have been blown out"""
    M = 32; y, x = np.mgrid[0:M, 0:M] + 0.5
    # how far apart, how wide, how high, how much they slant, how much one is lower than the other
    for k, (gap, wide, high, slant, off) in enumerate(((7.0, 3.1, 2.5, 0.0, 0.0), (8.4, 3.9, 1.6, -0.16, 0.0), (6.2, 2.5, 3.0, 0.0, 1.5))):
        for f, lid in enumerate((1.0, 0.6, 0.28, 0.12)):
            a = np.zeros((M, M, 4)); a[..., :3] = 255
            for sd in (-1, 1):
                dx = (x - 16 - sd * gap) * sd; dy = y - 16 - (off if sd > 0 else 0) + dx * slant; d = np.hypot(dx / wide, dy / (high * lid)); on = np.clip((1.12 - d) / 0.34, 0, 1); glow = 0.2 * np.exp(-(np.hypot(dx / wide, dy / high) / 1.5) ** 2) * lid
                pupil = np.clip(1.5 - np.hypot(dx * 1.5, dy * 0.62), 0, 1) * (lid > 0.4); a[..., 3] = np.maximum(a[..., 3], 255 * np.maximum(on * (1 - 0.94 * pupil), glow * (on < 0.05)))
            save(a, f'particle/eyes_{k}_{f}')
    # the tip is up; it steps ahead. A left foot, much too long, with toes that spread
    a = np.zeros((M, M, 4)); a[..., :3] = 255; v = np.zeros((M, M))
    def blot(cx, cy, rx, ry, s=1.0): return s * np.clip((1.15 - np.hypot((x - cx) / rx, (y - cy) / ry)) / 0.4, 0, 1)
    for q in ((16.8, 27.6, 2.4, 3.0, 1.0), (18.0, 21.0, 1.7, 5.6, 0.8), (16.6, 13.6, 3.5, 4.0, 0.95), (17.6, 17, 2.4, 4, 0.8)): v = np.maximum(v, blot(*q))
    for i, (tx, ty, ln) in enumerate(((19.6, 7.0, 2.5), (17.2, 5.6, 2.5), (15.2, 6.2, 2.3), (13.4, 7.6, 2.0), (12.0, 9.6, 1.6))):
        v = np.maximum(v, blot(tx, ty, 1.35 if i == 0 else 0.95, ln, 0.9)); v = np.maximum(v, blot(tx - (i - 1.5) * 0.12, ty - ln - 0.6, 0.6, 1.1, 0.75))
    a[..., 3] = 255 * v * (0.82 + 0.18 * np.clip(soft(811, 0.8, M), -1, 1)); save(a, 'particle/track_0')
    a = np.zeros((M, M, 4)); a[..., :3] = 255; v = np.maximum(blot(16, 11, 5.4, 8.4), blot(16, 25, 4.6, 4.4)); v *= 1 - 0.6 * ((np.floor(y / 2.6) % 2 == 0) & (np.abs(y - 19.5) > 2)); v *= 1 - 0.8 * (np.abs(y - 19.8) < 1.4)
    a[..., 3] = 255 * v; save(a, 'particle/track_1')
    # a torch: a stick, and a head that has burnt out
    a = np.zeros((16, 16, 4)); r = rng(821)
    for j in range(6, 16):
        for i in (7, 8): c = np.array(hexc('6a4f2e' if i == 7 else '4f3a22')) if j > 8 else np.array(hexc('2b2624' if j > 6 else '3a3634')); a[j, i] = (*(c * (0.92 + 0.12 * r.random())), 255)
    save(a, 'block/dead_torch')


def sheet(path):
    k = 4; W = 12; items = [(n, a if a is not None else None) for n, a in SHEET]; H = (len(items) + W - 1) // W; out = Image.new('RGBA', (W * (N * k + 6), H * (N * k + 6)), (60, 66, 78, 255))
    for i, (n, a) in enumerate(items): im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGBA').resize((N * k, N * k), 0); out.alpha_composite(im, ((i % W) * (N * k + 6), i // W * (N * k + 6)))
    out.save(path)


def run(args):
    terrain(); crystals(); lamp_wood(); plants(); lantern(); quiet(); organ(); portal(); particle(); night()
    import carried; carried.main()
    print(len(SHEET), 'pictures')
    if len(args) > 1: sheet(args[1])


if __name__ == '__main__':
    import blocks; blocks.run(sys.argv)
