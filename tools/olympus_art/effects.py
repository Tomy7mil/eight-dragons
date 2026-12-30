"""Textures of the effects: light, warnings with a meander on the floor, trails, water, webs, cracks. White ones take their colour in the game."""
import math, sys
import numpy as np
from PIL import Image
from rig import OUT, noise, ramp
from mats import KEY

D = OUT / 'textures/effect'; ss = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(np.clip((x - a) / (b - a), 0, 1))


def grid(w, h=None):
    h = h or w; j, i = np.mgrid[0:h, 0:w] + 0.5; return (i / w * 2 - 1), (j / h * 2 - 1)


def n2(x, y, s, seed=0): return noise(np.stack([x, y, 0 * x], -1), s, seed)


def save(name, a, rgb=None):
    a = np.clip(a, 0, 1); rgb = np.ones(a.shape + (3,)) * 255 if rgb is None else np.clip(rgb, 0, 255); D.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.dstack([rgb, a * 255]).astype(np.uint8), 'RGBA').save(D / f'{name}.png', optimize=True)


def main():
    x, y = grid(64); r = np.hypot(x, y); save('glow', np.clip(1 - r, 0, 1) ** 2.2)
    x, y = grid(32, 8); save('beam', np.clip(1 - np.abs(x), 0, 1) ** 1.6)
    x, y = grid(128); r = np.hypot(x, y); save('ring', np.exp(-((r - 0.88) / 0.045) ** 2) + 0.35 * np.exp(-((r - 0.78) / 0.12) ** 2) * (r < 0.9))
    x, y = grid(32); r = np.hypot(x, y); save('puff', ss(1, 0.35, r + 0.55 * (n2(x, y, 0.35, 3) - 0.5)) * (0.75 + 0.5 * (n2(x, y, 0.22, 4) - 0.5)))
    # a tongue of flame seen from any side: licks around a hot middle
    a = np.arctan2(y, x); f = ss(1, 0.25, r * (1 + 0.28 * np.sin(a * 5 + 2.2 * r * 3)) + 0.4 * (n2(x, y, 0.3, 8) - 0.5)); save('flame', np.floor(f * 6 + 0.3) / 6)
    # meander, repeats along u; v = 1 is the outer border
    W, H = 32, 32; b = np.zeros((H, W)); k = ['................', '################', '................', '.############...', '.#..........#...', '.#..######..#...', '.#..#....#..#...', '.#..#.####..#...', '.#..#.......#...', '.#..#########.##', '.#..............', '##..............', '................', '################', '################', '................']
    k = np.array([[c == '#' for c in q] for q in k]); b = np.kron(k, np.ones((2, 2))); save('band', b[:, :] * 1.0)
    # what fills a warning: slanted lines and dust
    j, i = np.mgrid[0:64, 0:64]; p = n2(i / 64, j / 64, 0.12, 5); line = (((i + j) % 16) < 3) * 1.0; save('floor', 0.42 + 0.3 * line + 0.3 * (p - 0.5))
    # trail of a weapon: u from tail to head, v from the inner side to the edge
    j, i = np.mgrid[0:32, 0:128]; u, v = i / 127, j / 31; streak = noise(np.stack([u * 3, v * 14, 0 * u], -1), 1, 7); save('slash', u ** 1.5 * (0.25 + 0.75 * v ** 1.6) * (0.55 + 0.6 * streak) * ss(1.02, 0.9, v) + (v > 0.86) * u ** 2 * 0.7)
    # cracks that come from the middle, with branches
    img = np.zeros((128, 128)); rng = np.random.default_rng(5)
    def crack(px, py, an, l, w, dep=0):
        for q in range(int(l)):
            an += rng.normal() * 0.22; px += math.cos(an); py += math.sin(an); ww = w * (1 - q / l) + 0.35
            yy, xx = np.mgrid[0:128, 0:128]; img[:] = np.maximum(img, np.clip(ww + 0.6 - np.hypot(xx - px, yy - py), 0, 1))
            if dep < 2 and rng.random() < 0.05: crack(px, py, an + rng.choice([-1, 1]) * rng.uniform(0.5, 1), l * 0.4, ww * 0.7, dep + 1)
    for q in range(9): crack(64, 64, q * math.tau / 9 + rng.uniform(-0.2, 0.2), rng.uniform(44, 60), 2.4)
    save('cracks', img)
    # spider web
    x, y = grid(128); r = np.hypot(x, y); a = np.arctan2(y, x); sp = np.abs(((a / math.tau * 14) % 1) - 0.5) * 2; rad = r * (1 + 0.1 * (sp - 1) ** 2); w = np.clip(1 - np.abs(sp - 1) * r * 14, 0, 1)
    for q in range(1, 9): w = np.maximum(w, np.clip(1.2 - np.abs(rad - q / 8.6 + 0.012 * math.sin(q * 5)) * 46, 0, 1) * 0.9)
    save('web', w * (r < 0.97))
    # the sun of the gods: sixteen rays inside a meander
    x, y = grid(256); r = np.hypot(x, y); a = np.arctan2(y, x); ray = np.abs(((a / math.tau * 16) % 1) - 0.5) * 2; big = (np.round(a / math.tau * 16) % 2 == 0); s = np.zeros_like(r)
    s = np.maximum(s, ss(0.02, -0.02, r - 0.2)); s = np.maximum(s, ss(0.03, -0.03, np.abs(ray - 0) - (0.62 - r) * 2.1) * (r > 0.235) * (r < 0.62)); s = np.maximum(s, np.exp(-((r - 0.665) / 0.009) ** 2)); s = np.maximum(s, np.exp(-((r - 0.96) / 0.012) ** 2)); s = np.maximum(s, np.exp(-((r - 0.925) / 0.005) ** 2))
    kk = np.array([[c == '#' for c in q] for q in ['########.', '#......#.', '#.####.#.', '#.#..#.#.', '#.#.##.#.', '#.#....#.', '#.######.', '#........', '#########']]); v = (r - 0.70) / (0.90 - 0.70); on = (v > 0) & (v < 1); ci = ((a / math.tau * 28 * 9) % 9).astype(int); cj = np.clip(((1 - v) * 9).astype(int), 0, 8); s = np.maximum(s, on * kk[cj, ci] * 0.95); save('sigil', s)
    # water: foam over blue, repeats both ways
    j, i = np.mgrid[0:64, 0:64]; u, v = i / 64 * math.tau, j / 64 * math.tau; q = np.stack([np.cos(u) * 2, np.sin(u) * 2, np.cos(v) * 2], -1); q2 = np.stack([np.sin(v) * 2, np.cos(u) * 1.3, np.sin(u) * 1.3], -1); m = noise(q, 0.8, 1) * 0.5 + noise(q2, 0.7, 2) * 0.5; foam = np.exp(-((m - 0.5) / 0.035) ** 2)
    save('water', 0.62 + 0.38 * foam, np.stack([150 + 105 * foam + 40 * m, 180 + 75 * foam + 30 * m, 205 + 50 * foam + 20 * m], -1))
    # wind: thin threads
    j, i = np.mgrid[0:64, 0:64]; u = i / 64 * math.tau; t = 0
    for q in range(7): t = np.maximum(t, np.exp(-((j - 6 - q * 8 - 3 * np.sin(u + q * 2)) / 1.1) ** 2) * (0.5 + 0.5 * np.sin(u * (1 + q % 2) + q * 1.7)))
    save('wind', t)
    # a lost soul: a face with a long veil
    x, y = grid(48); r = np.hypot(x * 1.35, y + 0.35); body = np.maximum(ss(0.62, 0.42, r), ss(0.45 - 0.3 * (y + 0.2), 0.2 - 0.3 * (y + 0.2), np.abs(x + 0.12 * np.sin(y * 6))) * (y > -0.3) * ss(1, 0.1, y)); eyes = ss(0.17, 0.1, np.hypot((np.abs(x) - 0.2) * 1.2, (y + 0.42) * 0.8)); mouth = ss(0.16, 0.09, np.hypot(x * 1.5, (y + 0.06) * 0.7)); save('soul', body * (1 - 0.92 * np.maximum(eyes, mouth)))
    # solid ones
    j, i = np.mgrid[0:32, 0:32]; u, v = i / 32 * math.tau, j / 32 * math.tau
    def solid(name, cols, seed, sc=0.8, k=0.7):
        q = np.stack([np.cos(u) * 2, np.sin(u) * 2 + np.cos(v) * 2, np.sin(v) * 2], -1); m = noise(q, sc, seed) * 0.6 + noise(q, sc * 0.4, seed + 1) * 0.4; c = ramp(cols); t = np.clip((m - 0.5) * k * 1.6 + 0.5, 0, 0.99) * len(c); save(name, np.ones(m.shape), c[t.astype(int)])
    solid('rock', '2a2430 453c46 655a5e 87796e a89a86', 3); solid('marble', '96909a bcb6b8 d8d2cc ece6dc faf6ec', 5, 1.2); solid('gold', '6e4216 a86a20 d89a34 f4c858 fbe89a', 8, 1.6); solid('lava', '3a0a06 8a1c08 e04a0c ff8a1e ffd65a', 9, 0.9); solid('snake', '1c3a14 2f5c1c 4c8426 78ac38 b4d45c', 10, 0.5); solid('bronze', '4e2a18 7e4a22 b0702e d89a48 f2c678', 12, 1.6); solid('tentacle', '1a1640 2c2668 46409a 6a68c4 9c9ee6', 13, 0.9)
    # a feather and a leaf of laurel
    x, y = grid(32); w = 0.34 * np.sqrt(np.clip(1 - y ** 2, 0, 1)) * (1 - 0.25 * y); on = np.abs(x + 0.15 * y ** 2) < w; sh = 200 + 55 * (((np.abs(x) * 9 + y * 9) % 1) > 0.4) - 60 * (np.abs(x + 0.15 * y ** 2) < 0.06); save('feather', on * 1.0, np.dstack([sh, sh * 0.97, sh * 0.88]))


if __name__ == '__main__':
    main(); fs = sorted(D.glob('*.png')); out = Image.new('RGB', (6 * 140, (len(fs) + 5) // 6 * 140), (40, 44, 60))
    for i, f in enumerate(fs): im = Image.open(f).convert('RGBA'); im = im.resize((128, max(16, 128 * im.height // im.width)), 0); out.paste(im, (i % 6 * 140, i // 6 * 140), im)
    out.save(sys.argv[1])
