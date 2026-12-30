"""The open book of the Theogony, the frame of the boss bars and what a cursed player sees."""
import math, sys
import numpy as np
from PIL import Image
from scipy import ndimage as nd
from rig import OUT, noise, ramp, hexc
from mats import *
from items import EMBLEM

KEY = ['#######.', '#.....#.', '#.###.#.', '#.#...#.', '#.#####.', '#.......', '########']


def shade(c, v):
    q = np.clip(v, 0, 1) * (len(c) - 1); i = np.floor(q).astype(int); k = (q - i)[..., None]; return c[i] * (1 - k) + c[np.minimum(i + 1, len(c) - 1)] * k


def field(w, h, s, seed): J, I = np.mgrid[0:h, 0:w]; return noise(np.stack([I, J, 0 * I], -1).astype(float), s, seed)


def put(a, x, y, rgb, m=None, alpha=255):
    h, w = rgb.shape[:2]; m = np.ones((h, w), bool) if m is None else m; t = a[y:y + h, x:x + w]; t[m] = np.dstack([rgb, np.full((h, w), float(alpha))])[m]


def key(a, x, y, n, hi, lo, vertical=False):
    k = np.array([[c == '#' for c in r] for r in KEY]); 
    for i in range(n):
        for j in range(7):
            for q in range(8):
                if k[j, q]:
                    X, Y = (x + j, y + i * 8 + q) if vertical else (x + i * 8 + q, y + j)
                    a[Y, X] = (*hi, 255); 
                    if a[min(Y + 1, a.shape[0] - 1), X, 3] and not (j < 6 and k[j + 1, q]) and not vertical: a[Y + 1, X, :3] = lo


PAPER = ramp('7a5a34 a8854f cfae74 e6cd98 f2e2b8 f9efd2'); COVER = ramp('1a0c08 34160c 54240f 763818 965024 b46c34'); G = GOLD


def book():
    a = np.zeros((256, 512, 4)); W, H = 400, 236; J, I = np.mgrid[0:H, 0:W]; r = np.minimum(np.minimum(I, W - 1 - I), np.minimum(J, H - 1 - J))
    corner = (np.minimum(I, W - 1 - I) + np.minimum(J, H - 1 - J)) >= 4; v = 0.5 + 0.22 * (field(W, H, 7, 3) - 0.5) + 0.12 * (field(W, H, 2, 5) - 0.5); v = np.where(r < 2, v + 0.18, v); v = np.where(J > H - 4, v - 0.22, v); put(a, 0, 0, shade(COVER, v), corner)
    line = (r == 4) & corner; a[:H, :W][line] = (*G[3], 255); a[:H, :W][(r == 5)] = (*G[1], 255)
    # the leaves
    for x0, x1, side in ((9, 200, -1), (200, 391, 1)):
        w, h = x1 - x0, H - 18; j, i = np.mgrid[0:h, 0:w]; d = (w - 1 - i if side < 0 else i); e = w - 1 - d; bend = 0.62 + 0.24 * np.clip(d / 26, 0, 1) - 0.1 * np.exp(-((d - 40) / 24.) ** 2) * 0 + 0.05 * np.sin(np.clip(d / w, 0, 1) * math.pi)
        v = bend + 0.13 * (field(w, h, 14, 7 + side) - 0.5) + 0.07 * (field(w, h, 2.2, 11 + side) - 0.5); edge = np.minimum(np.minimum(j, h - 1 - j), e); v -= 0.16 * np.exp(-edge / 7.) * (0.6 + 0.8 * field(w, h, 5, 21)); stain = np.clip(field(w, h, 22, 31 + side) - 0.66, 0, 1) * 0.5; put(a, x0, 9, shade(PAPER, v - stain))
        for k in range(3): c = x0 + k if side < 0 else x1 - 1 - k; a[9:9 + h, c, :3] *= (0.72, 1.0, 0.84)[k]
        for k in range(3): a[9 + h - 1 - k, x0:x1, :3] *= (0.7, 0.96, 0.82)[k]
    a[9:H - 9, 199:201, :3] *= 0.5; a[9:H - 9, 198, :3] *= 0.8; a[9:H - 9, 201, :3] *= 0.8
    # corners of gold, with a palm in relief
    for fx in (0, 1):
        for fy in (0, 1):
            n = 20; j, i = np.mgrid[0:n, 0:n]; m = (i + j < 21) & ((i < 6) | (j < 6) | (i + j < 13)); d = nd.distance_transform_edt(np.pad(m, 1))[1:-1, 1:-1]; q = np.sqrt(np.clip(d / 3, 0, 1)); gy, gx = np.gradient(q); v = 0.55 + 0.5 * (-gx * (1 if not fx else -1) * 0.8 - gy * (1 if not fy else -1)); v = np.where((np.abs(i - j) < 1) & (i + j < 13) & (i > 1), 0.95, v); rgb = shade(G, v)
            if fx: rgb = rgb[:, ::-1]; m = m[:, ::-1]
            if fy: rgb = rgb[::-1]; m = m[::-1]
            dark = nd.binary_dilation(m, iterations=1) & ~m; put(a, (W - n) if fx else 0, (H - n) if fy else 0, rgb, m); t = a[(H - n) if fy else 0:, (W - n) if fx else 0:][:n, :n]; t[dark & (t[..., 3] > 0), :3] *= 0.55
    # a line with a key in the middle
    y = 240; a[y + 4, 0:164] = (*hexc('b0854a'), 255); a[y + 5, 0:164] = (*hexc('e8cf9c'), 160)
    for s in range(20): a[y + 3:y + 7, s, 3] = a[y + 3:y + 7, s, 3] * s / 20; a[y + 3:y + 7, 163 - s, 3] = a[y + 3:y + 7, 163 - s, 3] * s / 20
    a[y:y + 9, 60:104] = 0; key(a, 62, y + 1, 5, hexc('9a6a2c'), hexc('e8cf9c'))
    for x in (56, 107): a[y + 3:y + 6, x:x + 3] = (*hexc('8e2a1c'), 255); a[y + 3, x, :3] = hexc('c8604a')
    # ribbons
    for t, (c, e) in enumerate(((('3a0c10', '6c161c', '9a2a2a', 'c04a3c', 'dc7a5c'), 'scroll'), (('0e2440', '1a4070', '2c62a0', '4c8ac4', '8ab8dc'), 'sword'), (('2c1440', '4c2470', '6e3c9c', '9660c0', 'c094dc'), 'flame'))):
        ribbon(a, 402, 28 + t * 28, 34, np.array([hexc(x) for x in c], float), e, 1)
    ribbon(a, 438, 28, 28, np.array([hexc(x) for x in ('5a3a0c', '8a6018', 'b88c2c', 'd8b450', 'f0dc94')], float), 'home', -1)
    # arrows to turn the leaves
    for sx, x in ((-1, 402), (1, 428)):
        for hot, y in ((0, 112), (1, 130)):
            j, i = np.mgrid[0:16, 0:24]; i = i if sx > 0 else 23 - i; m = ((i >= 2) & (i < 14) & (np.abs(j - 7.5) < 2.6)) | ((i >= 12) & (i < 22) & (np.abs(j - 7.5) < (22 - i) * 0.72)); v = 0.5 + 0.14 * (7.5 - j) / 4 + 0.22 * hot; put(a, x, y, shade(G, v), m); ring = nd.binary_dilation(m) & ~m; a[y:y + 16, x:x + 24][ring] = (*hexc('4a2a10'), 255)
    # medals
    for x, c in ((402, ramp('3a342e 5c544a 847a6c a89c8a c8bea8')), (438, G)):
        j, i = np.mgrid[0:34, 0:34] - 16.5; d = np.hypot(i, j); m = d < 15; v = 0.6 - 0.018 * (i + j) - 0.25 * (np.abs(d - 13.4) < 0.7) + 0.14 * (d > 13.6); v = np.where(d < 12.6, 0.3 + 0.013 * (i + j) + 0.05 * (field(34, 34, 3, 4) - 0.5), v); put(a, x, 150, shade(c, v), m); ring = nd.binary_dilation(m) & ~m; a[150:184, x:x + 34][ring] = (*hexc('2c1a10'), 255)
        if c is G:   # laurel leaves around it
            for s in (-1, 1):
                for k in range(8):
                    q = math.radians(100 - k * 21); px, py = 16.5 + s * math.cos(q) * 14.2, 16.5 + math.sin(q) * 14.2
                    for t, col in ((0, '2c5a1c'), (1, '4e8a2a'), (2, '7ab83c'), (3, 'b0dc68')): X, Y = int(px + s * t * 0.7), int(py - t * 0.9); a[150 + min(33, max(0, Y)), x + min(33, max(0, X))] = (*hexc(col), 255); a[150 + min(33, max(0, Y + 1)), x + min(33, max(0, X))] = (*hexc('2c5a1c'), 255) if t == 0 else (*hexc(col), 255)
    j, i = np.mgrid[0:34, 0:34] - 16.5; m = np.hypot(i, j) < 12.8; put(a, 474, 150, np.broadcast_to(np.array(hexc('20160e'), float), (34, 34, 3)), m, 118)
    # the floor under the image: a round mosaic of light
    j, i = np.mgrid[0:24, 0:100]; d = np.hypot((i - 49.5) / 50, (j - 11.5) / 12); an = np.arctan2((j - 11.5) / 12, (i - 49.5) / 50); al = np.clip(1 - d, 0, 1) ** 0.7 * 90 + 120 * (np.abs(d - 0.92) < 0.045) + 90 * (np.abs(d - 0.7) < 0.03) + 70 * ((np.abs(d - 0.81) < 0.08) & (np.sin(an * 24) > 0)); t = a[188:212, 402:502]; t[..., :3] = 255; t[..., 3] = np.where(d < 1, np.clip(al, 0, 210), 0)
    # slot and arrow of a recipe
    j, i = np.mgrid[0:18, 0:18]; v = np.where((i == 0) | (j == 0), 0.12, np.where((i == 17) | (j == 17), 0.95, 0.42)); put(a, 402, 214, shade(PAPER, v))
    j, i = np.mgrid[0:14, 0:24]; m = ((i < 14) & (np.abs(j - 6.5) < 2)) | ((i >= 14) & (np.abs(j - 6.5) < (23 - i) * 0.75)); put(a, 422, 216, np.broadcast_to(np.array(hexc('8a6844'), float), (14, 24, 3)), m); return a


ICON = dict(scroll=['.######.', '#o####o#', '.#....#.', '.#.##.#.', '.#....#.', '.#.##.#.', '#o####o#', '.######.'], sword=['......##', '.....##.', '....##..', '#..##...', '.###....', '..##....', '.#..#...', '#.......'], flame=['...#....', '...##...', '.#.###..', '.######.', '##o##o##', '##oooo##', '.##oo##.', '..####..'], home=['...##...', '..####..', '.######.', '########', '.#.##.#.', '.#.##.#.', '.#.##.#.', '########'])


def ribbon(a, x, y, w, c, icon, side):
    j, i = np.mgrid[0:26, 0:w]; e = i if side > 0 else w - 1 - i; m = (j >= 1) & (j < 25) & (e < w - 1 - np.maximum(0, 5 - np.abs(j - 12.5)) * 0.9); v = 0.52 + 0.2 * np.cos((j - 5) / 26 * math.pi * 1.2) + 0.1 * (field(w, 26, 2.4, 5) - 0.5) - 0.3 * np.exp(-e / 4.); put(a, x, y, shade(c, v), m); t = a[y:y + 26, x:x + w]; t[m & ((j == 3) | (j == 22)), :3] = hexc('e4b84c'); edge = m & ~nd.binary_erosion(m); t[edge, :3] = c[0] * 0.7
    ox = 13 if side > 0 else 8
    for q, r in enumerate(ICON[icon]):
        for k, ch in enumerate(r):
            if ch != '.': t[9 + q, ox + k, :3] = hexc('fff0c0') if ch == '#' else hexc('c88a2c'); 
            if ch != '.' and q < 7 and ICON[icon][q + 1][k] == '.': t[10 + q, ox + k, :3] = c[0]


def bar():
    a = np.zeros((128, 256, 4)); W, H = 220, 22; j, i = np.mgrid[0:H, 0:W]
    m = (i >= 14) & (i < 206) & (j >= 6) & (j < 16); put(a, 0, 0, np.broadcast_to(np.array(hexc('140c10'), float), (H, W, 3)), m, 225)
    j, i = np.mgrid[0:6, 0:188]; f = 0.74 + 0.22 * (field(188, 6, 2.6, 4) - 0.5) + np.array([0.1, 0.16, 0.06, -0.04, -0.16, -0.3])[j]; put(a, 0, 32, np.repeat(np.clip(f, 0, 1)[..., None], 3, -1) * 255)
    g = np.clip(field(188, 6, 5, 8) * 1.7 - 0.75, 0, 1) * 0.8 + 0.55 * (j == 0) + 0.18 * (j == 1); t = a[40:46, 0:188]; t[..., :3] = 255; t[..., 3] = np.clip(g, 0, 1) * 170
    # frame of gold with keys, broken every quarter by a small stud, and a laurel at each end
    f = np.zeros((H, W), bool); f[5:8, 13:207] = f[14:17, 13:207] = True; f[5:17, 13:16] = f[5:17, 204:207] = True; f[8:14, 16:204] = False; d = nd.distance_transform_edt(f); v = np.where(np.isin(np.mgrid[0:H, 0:W][0], (5, 14)), 0.85, np.where(np.isin(np.mgrid[0:H, 0:W][0], (7, 16)), 0.28, 0.56)); y = 56; put(a, 0, y, shade(GOLD, v), f)
    for x in range(18, 204, 6): a[y + 6, x:x + 2, :3] = hexc('5a3210'); a[y + 15, x + 3:x + 5, :3] = hexc('5a3210')
    for x in (62, 109, 156):
        for q, r in enumerate(('.###.', '#ooo#', '.###.')):
            for k, ch in enumerate(r):
                if ch != '.': a[y + 13 + q + 1, x - 2 + k] = (*hexc('fbe89a' if ch == '#' else 'c22a2a'), 255)
    for s, cx in ((-1, 13), (1, 206)):
        n = 13; jj, ii = np.mgrid[0:H, 0:W]; e = np.hypot(ii - cx, jj - 10.5); mm = e < 8.4; v = 0.58 - 0.035 * (ii - cx + jj - 10.5) - 0.3 * (np.abs(e - 6.2) < 0.6); v = np.where(e < 5.6, 0.2 + 0.03 * (ii - cx + jj - 10.5), v); put(a, 0, y, shade(GOLD, v), mm)
        for q, r in enumerate(['...#...', '#..#..#', '##.#.##', '.#####.', '..###..', '...#...', '..###..'] if s < 0 else ['...#...', '..###..', '.#####.', '#######', '.##o##.', '.##o##.', '#######']):
            for k, ch in enumerate(r):
                if ch != '.': a[y + 7 + q, cx - 3 + k] = (*hexc('ffe9a0' if ch == '#' else '7a1414'), 255)
        for k in range(6):
            t = k / 5; px, py = cx + s * (8.5 + t * 3.4), 17 - t * 13
            for u, col in enumerate(('2c5a1c', '5a9a30', 'a4d860')): X, Y = int(px + s * u * 0.9), int(py - u * 0.8); a[y + max(0, Y), min(W - 1, max(0, X))] = (*hexc(col), 255)
    on = a[y:y + H, :W, 3] > 0; ring = nd.binary_dilation(on) & ~on; ring[8:14, 16:204] = False; a[y:y + H, :W][ring] = (*hexc('1c0e0a'), 255); return a


def curse(kind):
    n = 256; j, i = np.mgrid[0:n, 0:n]; u, w = (i - 127.5) / 127.5, (j - 127.5) / 127.5; d = np.clip((np.abs(u) ** 2.6 + np.abs(w) ** 2.6) ** (1 / 2.6), 0, 2); a = np.zeros((n, n, 4))
    if kind == 'petrified':
        cell = np.random.default_rng(5).uniform(0, n, (90, 2)); dd = np.sort(np.hypot(i[..., None] - cell[:, 0], j[..., None] - cell[:, 1]), -1); crack = np.clip(1 - (dd[..., 1] - dd[..., 0]) / 2.4, 0, 1); v = 0.42 + 0.3 * (field(n, n, 9, 2) - 0.5) + 0.25 * (field(n, n, 2.5, 6) - 0.5); rgb = shade(ramp('2a2a30 54545c 82828a b0b0b2 d8d6d0'), v); rgb *= (1 - 0.65 * crack)[..., None]; g = np.clip((d + 0.5 * (field(n, n, 24, 9) - 0.5) - 0.42) / 0.5, 0, 1); a[..., :3] = rgb; a[..., 3] = 255 * np.clip(g * 0.96 + crack * np.clip((d - 0.12) * 1.6, 0, 0.7) + 0.16, 0, 1)
    else:
        q = np.arctan2(w, u); r = np.hypot(u, w); ticks = ((np.abs(((q / math.tau * 12) + 0.5) % 1 - 0.5) < 0.035) & (r > 0.62) & (r < 0.82)) | ((np.abs(((q / math.tau * 60) + 0.5) % 1 - 0.5) < 0.09) & (r > 0.74) & (r < 0.82)); ring = (np.abs(r - 0.85) < 0.01) | (np.abs(r - 0.58) < 0.006); g = np.clip((r - 0.35) / 0.9, 0, 1) ** 1.4; a[..., :3] = shade(ramp('3a2408 8a5a14 e0a838 ffe49a'), 0.25 + 0.5 * field(n, n, 20, 5)); a[..., 3] = 200 * g + 18; m = ticks | ring; a[m, :3] = hexc('fff2c0'); a[m, 3] = 150
    return a


def save(name, a): f = OUT / f'textures/gui/{name}.png'; f.parent.mkdir(parents=True, exist_ok=True); Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGBA').save(f, optimize=True); return Image.open(f)


if __name__ == '__main__':
    b = save('theogony', book()); h = save('boss_bar', bar()); p = save('petrified', curse('petrified')); t = save('timeless', curse('timeless'))
    S = Image.new('RGB', (1040, 1050), (84, 100, 120)); q = b.resize((1024, 512), 0); S.paste(q, (4, 4), q); q = h.resize((768, 384), 0); S.paste(q, (4, 524), q)
    for k, im in enumerate((p, t)): S.paste(im.resize((230, 230)), (780, 524 + k * 240), im.resize((230, 230)))
    S.save(sys.argv[1])
