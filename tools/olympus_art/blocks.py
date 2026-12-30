"""Textures of the blocks, 32 x 32: marble white and black, bronze, painted friezes, roof tiles, fire, amphorae, the altar."""
import math, sys
import numpy as np
from PIL import Image
from rig import OUT, noise, ramp, hexc
from mats import MARBLE, GOLD, BRONZE, PATINA, LAVA, KEY, smooth

N = 32; D = OUT / 'textures/block'; J, I = np.mgrid[0:N, 0:N]
STYX = ramp('07070d 101019 1a1a27 272838 383a4e 50546c 7c84a0'); SOULS = ramp('063c40 0c6a6c 1eaaa0 3fe0d0 a0fff0 f0fffc'); CLAY = ramp('3c120c 64200f 8e3418 b44e24 d06c36 e89458 f8c08c'); MOSS = ramp('1c3014 2e4a1c 466a24 648c30 88ac44'); BLUES = ramp('081a44 0e2f70 1a4c9c 2f72c4 62a2e4')
TILE = lambda s, seed: noise(np.stack([np.cos(I / N * math.tau) * N / math.tau, np.sin(I / N * math.tau) * N / math.tau, J * 1.0], -1), s, seed) * (1 - J / N) + noise(np.stack([np.cos(I / N * math.tau) * N / math.tau, np.sin(I / N * math.tau) * N / math.tau, J * 1.0 - N], -1), s, seed) * (J / N)


def shade(t, colours, steps=12):
    q = (np.floor(np.clip(t, 0, 0.999) * steps) + 0.5) / steps * (len(colours) - 1); i = np.floor(q).astype(int); k = (q - i)[..., None]
    return colours[i] * (1 - k) + colours[np.minimum(i + 1, len(colours) - 1)] * k


def save(name, rgb, a=None, frames=None):
    rgb = np.clip(rgb, 0, 255); a = np.full(rgb.shape[:2], 255.0) if a is None else a; D.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.dstack([rgb, a]).astype(np.uint8), 'RGBA').save(D / f'{name}.png', optimize=True)
    if frames: (D / f'{name}.png.mcmeta').write_text('{"animation": {"frametime": %d, "interpolate": %s}}\n' % frames)


def body(seed, base=0.66, vein=0.3, rough=0.12):
    """the stone itself, with veins that wander over it"""
    a, b = TILE(9, seed), TILE(5, seed + 1); v = np.exp(-((a + 0.35 * (b - 0.5) - 0.5) / 0.018) ** 2) * smooth(0.35, 0.6, TILE(12, seed + 4)) + 0.45 * np.exp(-((TILE(7, seed + 2) + 0.3 * (b - 0.5) - 0.5) / 0.014) ** 2)
    return base + rough * (TILE(6, seed + 3) - 0.5) + rough * 0.5 * (TILE(1.6, seed + 5) - 0.5), np.clip(v, 0, 1) * vein


def bevel(t, x0, y0, x1, y1, hi=0.1, lo=0.17):
    """one stone set in the wall: light at the top and the left, dark at the bottom and the right"""
    t[y0, x0:x1] += hi; t[y0:y1, x0] += hi * 0.6; t[y1 - 1, x0:x1] -= lo; t[y0:y1, x1 - 1] -= lo * 0.7


def bricks(t, h=8, w=16, seed=3, joint=0.34):
    r = np.random.default_rng(seed)
    for row in range(N // h):
        off = (row % 2) * w // 2
        for k in range(-1, N // w + 1):
            x0, x1 = k * w + off, (k + 1) * w + off; d = r.uniform(-0.07, 0.07) if k >= 0 else None
            if k == -1: d = 0 if not off else np.random.default_rng(seed + row * 7).uniform(-0.07, 0.07)
            if off and k == N // w - 1: d = np.random.default_rng(seed + row * 7).uniform(-0.07, 0.07)
            a, b = max(0, x0), min(N, x1)
            if a >= b: continue
            y0, y1 = row * h, (row + 1) * h; t[y0:y1, a:b] += d; t[y0, a:b] += 0.1; t[y1 - 1, a:b] -= joint
            if x0 >= 0: t[y0:y1 - 1, x0] += 0.05
            if x1 <= N: t[y0:y1, x1 - 1] -= joint
    return t


def crack(t, seed, n=3, much=0.4):
    r = np.random.default_rng(seed)
    for _ in range(n):
        x, y, a = r.uniform(0, N), r.uniform(0, N), r.uniform(0, math.tau)
        for q in range(r.integers(12, 22)):
            a += r.normal() * 0.5; x += math.cos(a); y += math.sin(a); i, j = int(x) % N, int(y) % N; t[j, i] -= much; t[(j + 1) % N, i] += 0.08
    return t


def grow(rgb, seed, much=0.5, down=0.25):
    m = 0.6 * TILE(6, seed) + 0.4 * TILE(2.2, seed + 1) + down * (J / N - 0.5) + 0.12 * ((J % 8) == 7); on = m > 1 - much; t = 0.5 + 0.9 * (TILE(1.5, seed + 2) - 0.5) + 0.25 * (m - 0.6)
    edge = on & ~np.roll(on, 1, 0); return np.where(on[..., None], shade(t + 0.2 * edge, MOSS, 6), rgb)


def key(size=1):
    """the meander, 16 wide"""
    k = ['################', '................', '.#############..', '.#...........#..', '.#..#######..#..', '.#..#.....#..#..', '.#..#..#..#..#..', '.#..#..####..#..', '.#..#........#..', '.#..##########..', '.#..............', '##.............#', '................', '################']
    return np.array([[c == '#' for c in q] for q in k])


KEY16 = ['#.######', '#.#....#', '#.#.##.#', '#.#.#..#', '#.#.####', '#.#.....', '#.######', '........']


def meander(t_ground, ground, line, y0=8, light=0.62):
    """a band of keys, eight pixels each at double size"""
    k = np.kron(np.array([[c == '#' for c in q] for q in KEY16]), np.ones((2, 2))) > 0; k = np.tile(k, (1, 2)); rgb = shade(t_ground, ground); H = k.shape[0]; on = np.zeros((N, N), bool); on[y0:y0 + H] = k
    up = on & ~np.roll(on, 1, 0); low = ~on & np.roll(on, 1, 0); t = light + 0.2 * up - 0.1 * (on & ~np.roll(on, -1, 0)) + 0.14 * (TILE(4, 60) - 0.5); rgb = np.where(on[..., None], shade(t, line, 9), np.where(low[..., None], rgb * 0.72, rgb)); return rgb


def family(name, colours, seed, base, glow=None, vein=0.3, sign=-1):
    """raw, polished, bricks (whole, cracked, mossy), tiles, frieze, shaft of the columns"""
    def skin(t, v):
        rgb = shade(t + (sign * v if glow is None else 0), colours)
        if glow is not None: rgb = np.where((v > 0.12)[..., None], shade(np.clip(v / 0.34, 0, 0.99), glow, 6), rgb)
        return rgb
    t, v = body(seed, base, vein); save(name, skin(t, v)); p = 'polished_' + name
    t, v = body(seed + 20, base + 0.03, vein * 0.8, 0.07); bevel(t, 0, 0, N, N, 0.12, 0.2); t[1:3, 1:-1] += 0.03; save(p, skin(t, v))
    t, v = body(seed + 40, base, vein * 0.6, 0.1); bricks(t, seed=seed); save(name + '_bricks', skin(t, v)); c = crack(t.copy(), seed + 5); save('cracked_' + name + '_bricks', skin(c, v)); 
    for k, share in enumerate((0.42, 0.24, 0.32)): save('mossy_' + name + '_bricks' + (f'_{k}' if k else ''), grow(skin(t, v), seed + 60 + k * 7, share))
    # floor: slabs set on a corner, light and dark
    t, v = body(seed + 80, base, vein * 0.5, 0.08); q = ((I + J) % N < N // 2) ^ ((I - J) % N < N // 2); line = (((I + J) % (N // 2)) == 0) | (((I - J) % (N // 2)) == 0); t = t - 0.2 * q * (1 if glow is None else 0.55); t = t - 0.16 * line + 0.06 * np.roll(line, 1, 0); save(name + '_tiles', skin(t, v))
    # frieze
    t, v = body(seed + 100, base, vein * 0.5, 0.07); t[:3] += 0.06; t[3] -= 0.2; t[4] += 0.08; t[27] -= 0.16; t[28] += 0.08; t[31] -= 0.24; t[0] += 0.06; t[6:26] -= 0.1 if glow is None else 0.04; save(name + '_frieze', meander(t, colours, GOLD if glow is None else SOULS, 8))
    # shaft: flutes go round, so they are thin at the borders
    t, v = body(seed + 120, base, vein * 0.4, 0.07); u = (I + 0.5) / N * 2 - 1; ang = np.arcsin(np.clip(u, -1, 1)); f = np.abs(np.sin(ang * 6.5)); t = t + 0.12 - 0.3 * (1 - f) ** 1.5 - 0.22 * np.abs(u) ** 3 + 0.05 * (f > 0.9); save(name + '_column', skin(t, v * 0.6))
    # mouldings of base and capital, seen from the side and from above
    t, v = body(seed + 140, base + 0.02, vein * 0.4, 0.06); b = J % 8; t = t + np.select([b == 0, b == 1, b >= 6, b == 5], [0.14, 0.06, -0.2, -0.08], 0); save(name + '_moulding', skin(t, v * 0.5))


def bronze():
    def metal(seed, base=0.5, patina=0.4):
        t = base + 0.2 * (TILE(5, seed) - 0.5) + 0.12 * (TILE(1.5, seed + 1) - 0.5); m = smooth(1 - patina, 1.15 - patina, TILE(6, seed + 2) + 0.2 * (TILE(1.7, seed + 3) - 0.5)); return t, m
    paint = lambda t, m: shade(t, BRONZE) * (1 - m[..., None]) + shade(t + 0.05, PATINA) * m[..., None]
    t, m = metal(200, 0.58, 0.18); bevel(t, 0, 0, N, N, 0.16, 0.25); bevel(t, 5, 5, 27, 27, -0.16, -0.16); t += 0.12 * np.exp(-((I + J - 22) / 5.0) ** 2); save('celestial_bronze_block', paint(t, m * 0.5))
    t, m = metal(210, 0.5, 0.45)
    for y0 in (0, 16):
        for x0 in (0, 16):
            bevel(t, x0, y0, x0 + 16, y0 + 16, 0.12, 0.26)
            for q, w in ((2, 2), (12, 2), (2, 12), (12, 12)): t[y0 + q:y0 + q + 2, x0 + w:x0 + w + 2] += 0.2; t[y0 + q + 2, x0 + w:x0 + w + 2] -= 0.2
    save('bronze_plates', paint(t, m))
    t, m = metal(220, 0.42, 0.4); t[:4] += 0.12; t[4] -= 0.2; t[27] -= 0.12; t[28:] += 0.08; t[31] -= 0.25; k = meander(t, BRONZE, GOLD, 8); save('bronze_frieze', np.where((m[..., None] > 0.5) & (np.abs(k - shade(t, BRONZE)).sum(-1, keepdims=True) < 30), shade(t + 0.05, PATINA), k))
    # grate with holes, for the floor of the foundry
    t, m = metal(230, 0.52, 0.35); h = ((I % 8 > 1) & (I % 8 < 7)) & ((J % 8 > 1) & (J % 8 < 7)); t = t + 0.12 * (J % 8 == 0) - 0.2 * (J % 8 == 1) + 0.08 * (I % 8 == 0); save('bronze_grate', paint(t, m), np.where(h, 0.0, 255.0))


def painted():
    """triglyphs and metopes in the red and the blue that the temples had"""
    t, v = body(300, 0.66, 0.2, 0.07); rgb = shade(t - v, MARBLE); tri = (I >= 2) & (I < 14); t2 = 0.62 + 0.16 * (TILE(3, 301) - 0.5); g = ((I - 2) % 4 == 3) | ((I - 2) % 4 == 0); b = shade(t2 - 0.22 * g + 0.06 * ((I - 2) % 4 == 1), BLUES, 8); r = shade(0.58 + 0.16 * (TILE(3, 302) - 0.5) - 0.1 * (J < 8), ramp('3c0a0c 6c1212 9a2018 c43a24 e06a40'), 8)
    rgb = np.where((tri & (J > 5) & (J < 27))[..., None], b, np.where(((J > 5) & (J < 27))[..., None], r, rgb)); rgb = np.where((((I == 1) | (I == 14)) & (J > 5) & (J < 27))[..., None], shade(t - 0.05, MARBLE), rgb)
    ro = np.array([[c == '#' for c in q] for q in ['....##....', '..#.##.#..', '.########.', '..##..##..', '###....###', '###....###', '..##..##..', '.########.', '..#.##.#..', '....##....']]); rgb[11:21, 19:29][ro] = shade(np.full((10, 10), 0.66) + 0.1 * (np.arange(10)[:, None] < 4), GOLD, 9)[ro]
    for y, d in ((0, 0.12), (4, -0.2), (5, -0.32), (27, -0.25), (28, 0.1), (31, -0.25)): rgb[y] = shade(t[y] + d, MARBLE)
    rgb[2] = shade(0.6 + 0 * t[2], GOLD); save('painted_frieze', rgb)
    # roof: rows of round tiles over flat ones
    t = 0.5 + 0.18 * (TILE(4, 310) - 0.5) + 0.1 * (TILE(1.4, 311) - 0.5); w = I % 8; row = J % 16; t = t + np.select([w == 0, w == 1, w == 2, w == 3, w == 4], [-0.22, 0.06, 0.2, 0.12, -0.02], -0.12) + np.select([row == 0, row == 15, row == 14], [0.14, -0.34, -0.14], 0); r = np.random.default_rng(4)
    for y in range(2):
        for x in range(4): t[y * 16:y * 16 + 16, x * 8:x * 8 + 8] += r.uniform(-0.08, 0.08)
    save('roof_tiles', shade(t, CLAY, 10))
    # a mosaic for the middle of the floors
    x, y = I - 15.5, J - 15.5; d = np.hypot(x, y); a = np.arctan2(y, x); t, v = body(320, 0.68, 0.1, 0.12); rgb = shade(t, MARBLE); ray = np.abs(((a / math.tau * 8) % 1) - 0.5) * 2; star = (ray < (13 - d) / 9) & (d < 13); ring = (np.abs(d - 14) < 0.8)
    rgb = np.where(((d < 15) & ~star)[..., None], shade(0.5 + 0 * d + 0.2 * (TILE(1.6, 321) - 0.5), BLUES, 7), rgb); rgb = np.where(star[..., None], shade(0.62 + 0.18 * (np.sin(a * 8) > 0) - 0.1 + 0.15 * (TILE(1.6, 322) - 0.5), GOLD, 8), rgb); rgb = np.where(ring[..., None], shade(0.7 + 0 * d, GOLD), rgb); rgb = np.where((d < 3.2)[..., None], shade(0.5 + 0 * d, CLAY), rgb); rgb *= np.where(((I % 4 == 0) | (J % 4 == 0)), 0.88, 1)[..., None]; save('marble_mosaic', rgb)


def fire(name, colours, seed):
    """sixteen frames of a flame that climbs"""
    n = 16; out = np.zeros((N * n, N, 3)); al = np.zeros((N * n, N))
    for f in range(n):
        z = f / n * math.tau; p = np.stack([I * 1.0, J + f / n * 64.0, 0 * I + 3 * math.sin(z)], -1); p2 = np.stack([I * 1.0, J + f / n * 64.0 - 64, 0 * I + 3 * math.sin(z)], -1); k = f / n; q = noise(p, (5, 9, 5), seed) * (1 - k) + noise(p2, (5, 9, 5), seed) * k; h = 1 - J / N; u = np.abs((I + 0.5) / N * 2 - 1 + 0.25 * math.sin(z) * h * np.sin(h * 5 + z))
        t = 1.25 - u * 1.25 - h * 1.05 + (q - 0.5) * 1.3; on = t > 0.12; out[f * N:(f + 1) * N] = shade(0.15 + t * 0.85, colours, 6); al[f * N:(f + 1) * N] = np.where(on, 255, 0)
    save(name, out, al, (2, 'false'))


def coals(name, colours, seed):
    t = 0.35 + 0.9 * (TILE(4, seed) - 0.5) + 0.5 * (TILE(1.7, seed + 1) - 0.5); n = 8; out = np.concatenate([shade(np.where(t > 0.4, t + 0.25 + 0.18 * np.sin(f / n * math.tau + TILE(6, seed + 2) * 12), t * 0.4), np.concatenate([ramp('120c0e 221618'), colours]), 9) for f in range(n)]); save(name, out, None, (4, 'true'))


def pots():
    """black figures on clay and the other way round, for the three shapes of the amphora"""
    men = [['...##.......#...', '...##.......#...', '..####.....#....', '.#.##.##..#.....', '#..##...##......', '...##..#.#......', '..####...##.....', '..#..#.....#....', '.#....#.........', '.#.....#........'], ['....##..........', '...####....##...', '...###..#.####..', '....##.#..##.#..', '..#####....##...', '.#.###....####..', '...###...##.##..', '..##.##..#...#..', '..#...#..#...#..', '.##..##.##..##..'], ['..........##....', '#........####.#.', '.#......######..', '..##############', '..#############.', '...###########..', '...##.##..#.##..', '..##...#..#..##.', '..#....#..#...#.', '.##...##.##..##.']]
    for q, m in enumerate(men):
        dark = q == 1; t = 0.62 + 0.14 * (TILE(5, 400 + q) - 0.5) + 0.06 * (TILE(1.5, 410 + q) - 0.5) - 0.18 * np.abs((I % 32) / 15.5 - 1) ** 2; A, B = (CLAY, ramp('140a08 2a1410 40201a 5a3024')); g = shade(t, A, 9); k = shade(t * 0.8, B, 6); rgb = k.copy() if dark else g.copy(); paint = g if dark else k; on = np.zeros((N, N), bool)
        on[1:3] = True; on[5] = True; on[24] = True; on[29:31] = True; on[25:28] = (I[25:28] + J[25:28]) % 4 < 2; mm = np.array([[c == '#' for c in r] for r in m]); on[11:21, 0:16] |= mm; on[11:21, 16:32] |= mm; tongue = (J >= 6) & (J < 9) & (I % 4 < 2); on |= tongue
        save(f'amphora_{q}', np.where(on[..., None], paint, rgb))
    t = 0.5 + 0.2 * (TILE(4, 420) - 0.5) - 0.3 * (np.hypot(I - 15.5, J - 15.5) < 10); save('amphora_top', shade(t, CLAY, 8))


def altar():
    t, v = body(500, 0.66, 0.25, 0.08); t[:4] += 0.06; t[4] -= 0.2; t[27] -= 0.2; t[28:] += 0.05; t[31] -= 0.2; t[0] += 0.08; rgb = shade(t - v, MARBLE); x = (I % 32) - 15.5; y = J - 15.5; d = np.hypot(x, y); a = np.arctan2(y, x)
    ray = np.abs(((a / math.tau * 12) % 1) - 0.5) * 2; sun = (d < 4) | ((ray < (10 - d) / 5) & (d > 5) & (d < 10)); rgb = np.where(sun[..., None], shade(0.64 - 0.02 * y, GOLD, 9), np.where((np.roll(sun, 1, 0))[..., None], rgb * 0.7, rgb)); save('altar_side', rgb)
    t, v = body(510, 0.7, 0.2, 0.06); d = np.maximum(np.abs(I - 15.5), np.abs(J - 15.5)); r = np.hypot(I - 15.5, J - 15.5); a = np.arctan2(J - 15.5, I - 15.5); rgb = shade(t - v, MARBLE); g = ((np.abs(r - 13) < 0.9) | (np.abs(r - 9) < 0.6) | ((np.abs(((a / math.tau * 16) % 1) - 0.5) < 0.12) & (r > 9) & (r < 13)) | (d > 14.6)); rgb = np.where(g[..., None], shade(0.66 + 0.1 * (I + J < 31) + 0 * r, GOLD, 9), rgb); rgb = np.where((r < 5)[..., None], shade(0.2 + 0.3 * (TILE(3, 511)), GOLD, 6), rgb); save('altar_top', rgb)
    t = 0.56 + 0.12 * (TILE(4, 520) - 0.5) + 0.22 * (J % 16 == 0) - 0.3 * (J % 16 == 15) + 0.1 * (I % 8 == 0) - 0.12 * (I % 8 == 7); save('gold_trim', shade(t, GOLD, 9))


def main():
    family('marble', MARBLE, 11, 0.70, vein=0.34); family('stygian_marble', STYX, 611, 0.42, glow=SOULS, vein=0.34); bronze(); painted(); fire('greek_fire', ramp('0a5a2a 14a040 5ce05a c8ff8a ffffe0'), 71); fire('soul_flame', SOULS, 72); coals('greek_coals', ramp('1a8a3a 6ce85a e8ffa8'), 73); coals('soul_coals', SOULS[1:], 74); pots(); altar()
    if len(sys.argv) > 1:
        ps = [p for p in sorted(D.glob('*.png'))]; W = 8; S = Image.new('RGB', (W * 200, (len(ps) + W - 1) // W * 210), (60, 66, 80))
        for i, p in enumerate(ps): im = Image.open(p).convert('RGBA'); im = im.crop((0, 0, 32, 32)); t = Image.new('RGBA', (64, 64)); [t.paste(im, (a * 32, b * 32)) for a in (0, 1) for b in (0, 1)]; t = t.resize((192, 192), 0); S.paste(t, (i % W * 200 + 4, i // W * 210 + 4), t)
        S.save(sys.argv[1])


if __name__ == '__main__': main()
