"""What the bestiary shows around its dragons: breaths, balls, their own tricks and their eggs, drawn pixel by pixel with a dark line around."""
import math
import random

import numpy as np
from PIL import Image

INK = (14, 10, 12)


def hexes(*names):
    return [tuple(int(n[i:i + 2], 16) for i in (0, 2, 4)) for n in names]


# from the darkest to the lightest
WATER = hexes("0b2f6b", "1557a8", "1f86d6", "4bb7f2", "a5e4fb", "f2fdff")
LEAF = hexes("1d3a10", "2f6416", "4d9420", "7bc236", "b9e36a", "f3f7c4")
PETAL = hexes("8c2f5e", "d9578f", "f79cc3", "ffd9ea")
ROCK = hexes("2b1d14", "4e3725", "7a5a3c", "a98357", "d6b588", "f3e2c0")
GUST = hexes("41707e", "5f9fae", "8fcbd3", "bfe9ea", "e2fbf8", "ffffff")
STAR = hexes("2a0f55", "5a24a8", "9246ea", "c98bff", "efd4ff", "ffffff")


class Sheet:
    """A picture of its own size where 0 is nothing; a line of ink goes around what is on it at the end."""

    def __init__(self, w, h):
        self.a = np.zeros((h, w, 4), "uint8")

    def dot(self, x, y, c, alpha=255):
        x, y = int(math.floor(x)), int(math.floor(y))
        if 0 <= y < self.a.shape[0] and 0 <= x < self.a.shape[1]:
            self.a[y, x] = (*c, alpha)

    def rows(self, art, colors, x, y, flip=False):
        for j, row in enumerate(art):
            for i, k in enumerate(row[::-1] if flip else row):
                if k in colors:
                    self.dot(x + i, y + j, colors[k])

    def image(self, ink=INK, corners=False):
        on = self.a[..., 3] > 0
        rim = np.zeros_like(on)
        for dy, dx in ((0, 1), (1, 0), (0, -1), (-1, 0)) + (((1, 1), (1, -1), (-1, 1), (-1, -1)) if corners else ()):
            m = np.zeros_like(on)
            h, w = on.shape
            m[max(dy, 0):h + min(dy, 0), max(dx, 0):w + min(dx, 0)] = on[max(-dy, 0):h + min(-dy, 0), max(-dx, 0):w + min(-dx, 0)]
            rim |= m
        out = self.a.copy()
        if ink is not None:
            out[rim & ~on] = (*ink, 255)
        return Image.fromarray(out, "RGBA")


def wobble(seed):
    r = random.Random(seed)
    waves = [(r.uniform(0.05, 0.12), r.uniform(0, 9), 1.0), (r.uniform(0.16, 0.3), r.uniform(0, 9), 0.6), (r.uniform(0.5, 0.8), r.uniform(0, 9), 0.35)]
    return lambda t: sum(k * math.sin(t * f + p) for f, p, k in waves)


def flow(w, h, colors, seed, fall=0.0, start=1.5, end=None, tip=0.75):
    """A stream from the middle of the left side, wider and wider, with a torn end; bright in its core."""
    s, r = Sheet(w, h), random.Random(seed)
    up, down, inner = wobble(seed + 1), wobble(seed + 2), wobble(seed + 3)
    end = end or h * 0.30
    mid = h * 0.32
    for x in range(1, w - 1):
        t = x / w
        y0 = mid + fall * h * t ** 1.8
        half = start + (end - start) * min(1, t / tip) ** 0.8
        fade = max(0, (t - tip) / (1 - tip))
        a, b = half + up(x) * (0.6 + 1.6 * t), half + down(x) * (0.6 + 1.6 * t)
        for y in range(int(y0 - a) - 1, int(y0 + b) + 2):
            v = (y - y0) / (a if y < y0 else b) if (a if y < y0 else b) > 0 else 2
            if abs(v) > 1 or fade and (math.sin(y * 1.7 + seed) * 0.5 + 0.5) * 0.75 + r.random() * 0.12 < fade:
                continue
            core = 1 - abs(v) + 0.16 * inner(x * 0.6 + y * 1.9) - 0.25 * fade
            s.dot(x, y, colors[int(np.clip(core * len(colors) * 0.98, 0, len(colors) - 1))])
    return s, lambda t: mid + fall * h * t ** 1.8


def jet(w, h):
    s, way = flow(w, h, WATER[1:], 5, fall=0.22, start=1.6, end=h * 0.22)
    r = random.Random(9)
    for _ in range(26):  # drops that fly off
        t = r.uniform(0.35, 1)
        x, y = t * w, way(t) + r.choice((-1, 1)) * (h * 0.2 * t + r.uniform(2, 7))
        for d in range(r.choice((1, 2, 2))):
            s.dot(x + d, y, WATER[r.choice((3, 4))])
            s.dot(x + d, y + 1, WATER[2])
    return s.image((8, 28, 74))


LEAVES = (("01.", "123", ".34"), (".12", "123", "23."), ("012", ".34"), ("3.", "21", ".2"), ("0123",), ("12", "34"))


def leaves(w, h):
    """Leaves, petals and pollen in a wind that carries them."""
    s, r = Sheet(w, h), random.Random(3)
    way = lambda t: h * 0.32 + 0.24 * h * t ** 1.7
    for k in range(5):  # the wind itself
        off, wave = (k - 2) / 2, r.uniform(0, 6)
        for x in range(2, w - r.randrange(4, 16)):
            t = x / w
            y = way(t) + off * (1.5 + h * 0.24 * t) + math.sin(t * 9 + wave) * 1.6
            if (x + k * 5) % 17 < 12:
                s.dot(x, y, LEAF[4 if k % 2 else 3])
    for i in range(46):
        t = (i + 1) / 47
        x, y = 3 + t * (w - 9), way(t) + r.uniform(-1, 1) * (1 + h * 0.27 * t)
        art, colors = r.choice(LEAVES), PETAL if i % 5 == 3 else LEAF
        s.rows(art, {str(j): colors[min(j + (0 if colors is PETAL else 1), len(colors) - 1)] for j in range(5)}, x, y, r.random() < 0.5)
    for _ in range(24):
        t = r.uniform(0.2, 1)
        s.dot(t * w, way(t) + r.uniform(-1, 1) * h * 0.32 * t, hexes("f0d040")[0])
    return s.image((20, 40, 10))


def stone(s, x, y, size, seed, colors=ROCK):
    """A stone with edges, lit from above at the left."""
    r = random.Random(seed)
    n = r.randrange(5, 8)
    edge = [(math.tau * i / n + r.uniform(-0.3, 0.3), size * r.uniform(0.78, 1.08)) for i in range(n)]

    def reach(a):
        best = 1e9
        for i in range(n):
            (a0, r0), (a1, r1) = edge[i], edge[(i + 1) % n]
            p, q = (math.cos(a0) * r0, math.sin(a0) * r0), (math.cos(a1) * r1, math.sin(a1) * r1)
            nx, ny = q[1] - p[1], p[0] - q[0]
            k = nx * math.cos(a) + ny * math.sin(a)
            d = nx * p[0] + ny * p[1]
            if d < 0:
                k, d = -k, -d
            if k > 1e-6:
                best = min(best, d / k)
        return best
    for j in range(int(y - size * 1.2), int(y + size * 1.2) + 1):
        for i in range(int(x - size * 1.2), int(x + size * 1.2) + 1):
            dx, dy = i + 0.5 - x, j + 0.5 - y
            d, a = math.hypot(dx, dy), math.atan2(dy, dx)
            if d > reach(a):
                continue
            face = math.sin(math.floor(a / math.tau * n + 0.3) * 2.1 + seed)
            light = 0.55 - 0.42 * (dx * 0.5 + dy) / size + 0.12 * face
            s.dot(i, j, colors[int(np.clip(light * len(colors), 0, len(colors) - 1))])


def stones(w, h):
    s, r = Sheet(w, h), random.Random(12)
    way = lambda t: h * 0.32 + 0.24 * h * t ** 1.7
    for k in range(7):
        off, wave = (k - 3) / 3, r.uniform(0, 6)
        for x in range(2, w - r.randrange(3, 20)):
            t = x / w
            if (x * 7 + k * 11) % 23 < 15:
                s.dot(x, way(t) + off * (1.2 + h * 0.25 * t) + math.sin(t * 7 + wave), ROCK[4 if k % 2 else 3])
    for i in range(22):
        t = 0.06 + 0.92 * i / 22
        stone(s, 2 + t * (w - 8), way(t) + r.uniform(-1, 1) * (0.5 + h * 0.23 * t), r.uniform(1.4, 1.8 + 3.0 * t), i + 4)
    return s.image((30, 20, 12))


def curl(s, x, y, size, colors, turns=1.6, way=1, start=0.0):
    for i in range(int(size * 14)):
        t = i / (size * 14)
        a, d = start + way * t * math.tau * turns, size * (1 - t) ** 0.8
        s.dot(x + math.cos(a) * d, y + math.sin(a) * d * 0.8, colors[int(t * (len(colors) - 1))])


def gale(w, h):
    s, r = Sheet(w, h), random.Random(21)
    way = lambda t: h * 0.32 + 0.20 * h * t ** 1.7
    for k in range(9):
        off, wave, stop = (k - 4) / 4, r.uniform(0, 6), w - r.randrange(4, 26)
        for x in range(2 + abs(k - 4) * 3, stop):
            t = x / w
            y = way(t) + off * (1.4 + h * 0.27 * t) + math.sin(t * 8 + wave) * (0.5 + 1.6 * t)
            c = GUST[2 + (k * 2 + x // 9) % 4]
            s.dot(x, y, c)
            if k % 2 == 0:
                s.dot(x, y + 1, GUST[1 + (k + x // 11) % 2])
        t = stop / w
        curl(s, stop - 1, way(t) + off * (1.4 + h * 0.27 * t) - 2.5 + math.sin(t * 8 + wave) * (0.5 + 1.6 * t), 3.2, GUST[1:5], way=-1, start=math.pi / 2)
    return s.image((44, 84, 96))


def beam(w, h):
    """Straight, with rings that run along it."""
    s, y0 = Sheet(w, h), h * 0.32
    for x in range(1, w - 6):
        half = 1.2 + 1.7 * min(1, x / 14) + 0.4 * math.sin(x * 0.5)
        for y in range(int(y0 - half - 2), int(y0 + half + 3)):
            d = abs(y + 0.5 - y0) / half
            if d < 1.45:
                s.dot(x, y, STAR[5] if d < 0.45 else STAR[4] if d < 0.8 else STAR[3] if d < 1.1 else STAR[2])
    for n, cx in enumerate(range(12, w - 10, 15)):
        big = 4.5 + n * 1.0
        for i in range(60):
            a = math.tau * i / 60
            if math.cos(a) > -0.2 or i % 2:
                s.dot(cx + math.cos(a) * big * 0.32, y0 + math.sin(a) * big, STAR[3 if math.cos(a) > 0 else 2])
    r = random.Random(2)
    x0 = w - 7
    for i in range(10):
        a = math.tau * i / 10 + 0.2
        for d in range(1, 6 if i % 2 else 4):
            s.dot(x0 + math.cos(a) * d, y0 + math.sin(a) * d * 1.2, STAR[5 if d < 3 else 4 if d < 5 else 3])
    for _ in range(18):
        sparkle(s, r.uniform(8, w - 4), y0 + r.choice((-1, 1)) * r.uniform(5, h * 0.3), r.choice((0, 0, 1)))
    return s.image((36, 12, 74))


def sparkle(s, x, y, size, colors=STAR):
    s.dot(x, y, colors[5])
    for d in range(1, size + 1):
        for dx, dy in ((d, 0), (-d, 0), (0, d), (0, -d)):
            s.dot(x + dx, y + dy, colors[4 if d < size else 3])


def ball(s, x, y, size, colors, grain=0.0, seed=1):
    r = random.Random(seed)
    for j in range(int(y - size), int(y + size) + 1):
        for i in range(int(x - size), int(x + size) + 1):
            dx, dy = (i + 0.5 - x) / size, (j + 0.5 - y) / size
            if dx * dx + dy * dy > 1:
                continue
            light = 0.62 - 0.38 * (dx * 0.7 + dy) - 0.25 * (dx * dx + dy * dy) + r.uniform(-grain, grain)
            s.dot(i, j, colors[int(np.clip(light * len(colors), 0, len(colors) - 1))])


def orb(kind):
    """What each one throws: water, a seed, a rock, a ball of storm, a star."""
    s = Sheet(30, 30)
    if kind == "water":
        ball(s, 15, 15, 9, WATER[1:])
        for x, y in ((11, 10), (12, 10), (11, 11), (19, 19), (17, 21), (14, 18)):
            s.dot(x, y, WATER[5])
        for x, y in ((3, 12), (2, 18), (5, 22), (4, 7), (1, 14)):
            s.dot(x, y, WATER[3])
            s.dot(x + 1, y, WATER[4])
        return s.image((8, 28, 74))
    if kind == "plant":
        for a in range(0, 360, 45):
            for d in range(7, 13):
                s.dot(15 + math.cos(math.radians(a)) * d, 15 + math.sin(math.radians(a)) * d, LEAF[1 if d > 10 else 2])
        ball(s, 15, 15, 7.5, hexes("4a2a10", "744417", "9c6a28", "c9964a", "ecc888"), 0.08)
        for i in range(12):
            s.dot(9.5 + i, 14 + math.sin(i * 0.8) * 1.5, LEAF[3])
        s.rows(("01.", "123", ".34"), {str(j): LEAF[j + 1] for j in range(5)}, 1, 7)
        s.rows((".12", "123", "23."), {str(j): LEAF[j + 1] for j in range(5)}, 2, 20)
        return s.image((20, 30, 10))
    if kind == "earth":
        stone(s, 16, 15, 11, 5)
        for x, y, z in ((3, 8, 1.8), (4, 20, 2.2), (2, 14, 1.3)):
            stone(s, x, y, z, int(x * 3))
        for i in range(8):
            s.dot(11 + i, 12 + abs(4 - i) * 0.8, ROCK[0])
        return s.image((30, 20, 12))
    if kind == "wind":
        for k in range(3):
            curl(s, 15, 15, 12 - k * 1.2, GUST[1:], 2.4, 1, k * 2.1)
        ball(s, 15, 15, 5, GUST[1:])
        return s.image((44, 84, 96))
    for a in range(0, 360, 6):
        s.dot(15 + math.cos(math.radians(a)) * 13, 15 + math.sin(math.radians(a)) * 4.5, STAR[3])
    ball(s, 15, 15, 7, STAR[1:])
    for d in range(1, 13):
        for dx, dy in ((d, 0), (-d, 0), (0, d), (0, -d)):
            if d < 7 or d % 2:
                s.dot(15 + dx, 15 + dy, STAR[5 if d < 7 else 4])
    return s.image((36, 12, 74))


# ---- the trick of each one

def trick(kind, w=72, h=52):
    s, r = Sheet(w, h), random.Random(17)
    if kind == "water":  # a whirlpool that drags in
        for k in range(4):
            for i in range(230):
                t = i / 230
                a, d = k * math.pi / 2 + t * 4.4, 1.5 + t * (w * 0.46)
                x, y = w / 2 + math.cos(a) * d, h * 0.56 + math.sin(a) * d * 0.44
                c = WATER[min(5, 1 + int((1 - t) * 2.5) + k % 2 + (1 if math.sin(a) < 0 else 0))]
                for wide in range(1 + int(t * 3)):
                    s.dot(x, y + wide, c)
        for _ in range(16):
            a = r.uniform(0, math.tau)
            s.dot(w / 2 + math.cos(a) * r.uniform(4, 30), h * 0.5 + math.sin(a) * r.uniform(2, 13), WATER[5])
        return s.image((8, 28, 74))
    if kind in ("plant", "earth"):  # thorns or spikes that come out of the ground, smaller towards the edge
        colors = LEAF if kind == "plant" else ROCK
        for k, (x, tall, lean) in enumerate(((10, 17, -0.25), (62, 15, 0.3), (20, 27, -0.16), (52, 25, 0.2), (30, 36, -0.06), (42, 40, 0.07), (36, 22, 0.0))):
            wide = 2.2 + tall * (0.10 if kind == "plant" else 0.16)
            for j in range(tall):
                t = j / tall
                half = wide * (1 - t) ** (0.8 if kind == "plant" else 1.0) + 0.3
                cx = x + lean * j + (math.sin(j * 0.35 + k) * 1.6 if kind == "plant" else 0)
                for i in range(int(cx - half), int(cx + half) + 1):
                    v = (i - cx) / (half + 0.01)
                    s.dot(i, h - 7 - j, colors[int(np.clip((0.62 - 0.4 * v + (0.12 if (j + k) % 6 == 0 else 0)) * 5, 0, 5))])
                if kind == "plant" and j % 6 == 3 and t < 0.85:  # thorns on the thorns
                    side = 1 if (j // 6) % 2 else -1
                    for d in range(1, 4):
                        s.dot(cx + side * (half + d - 0.5), h - 7 - j - d * 0.6, LEAF[4 if d < 3 else 5])
        for i in range(4, w - 4):
            top = h - 7 - int(1.5 + 1.5 * math.sin(i * 0.5) + r.random())
            for y in range(top, h - 3):
                s.dot(i, y, hexes("3a2817", "5b4024", "77552f")[r.randrange(3)] if kind == "plant" and y > top else (LEAF[2] if kind == "plant" else ROCK[1 + r.randrange(2)]))
        return s.image((20, 24, 10) if kind == "plant" else (30, 20, 12))
    if kind == "wind":  # a tornado
        for y in range(3, h - 4):
            t = 1 - (y - 3) / (h - 7)
            cx, half = w / 2 + math.sin(t * 5) * 4 - 2 + t * 4, 2 + t ** 1.4 * w * 0.34
            for i in range(int(cx - half), int(cx + half) + 1):
                v = (i - cx) / half
                band = math.sin(y * 1.1 + v * 2.2)
                s.dot(i, y, GUST[int(np.clip(2.4 + band * 1.7 - abs(v) * 1.2 - v * 0.6, 0, 5))])
        for k in range(5):
            y = 6 + k * 9
            t = 1 - (y - 3) / (h - 7)
            curl(s, w / 2 + (1 if k % 2 else -1) * (t ** 1.4 * w * 0.34 + 5), y, 3.4, GUST[1:5], way=1 if k % 2 else -1)
        return s.image((44, 84, 96))
    # arcane: a singularity with everything that falls into it
    for k in range(3):
        for i in range(260):
            t = i / 260
            a, d = k * math.tau / 3 + t * 5.2, 9 + t * (w * 0.38)
            for wide in range(1 + int((1 - t) * 2)):
                s.dot(w / 2 + math.cos(a) * d, h / 2 + math.sin(a) * d * 0.5 + wide, STAR[int(np.clip(4.4 - t * 3.6, 0, 5))])
    ball(s, w / 2, h / 2, 9, hexes("05020c", "05020c", "0a0418", "160a30"))
    for i in range(80):
        a = math.tau * i / 80
        s.dot(w / 2 + math.cos(a) * 9.6, h / 2 + math.sin(a) * 9.6, STAR[5 if math.sin(a) < 0.2 else 4])
    for _ in range(12):
        sparkle(s, r.uniform(4, w - 4), r.uniform(3, h - 3), r.choice((0, 1)))
    return s.image((36, 12, 74))


# ---- eggs

def shades(item):
    """Five colours of an egg, from its own picture, and that of its spots."""
    a = np.asarray(item.convert("RGBA")).astype(float)
    on = a[a[..., 3] > 0][:, :3]
    lum = on @ np.array([0.3, 0.59, 0.11])
    spread = on.max(1) - on.min(1)
    order = on[np.argsort(lum)]
    body = [order[int(len(order) * q)] for q in (0.22, 0.42, 0.58, 0.74, 0.9)]
    bright = on[np.argmax(spread + lum * 0.6)]
    return [tuple(int(v) for v in c) for c in body], tuple(int(v) for v in bright)


def egg(item, w=22, h=31, seed=1, spots=True):
    """An egg covered with scales, as large as those of the old drawings."""
    body, spot = shades(item)
    s, r = Sheet(w + 2, h + 2), random.Random(seed)
    cx = (w + 2) / 2
    for y in range(h):
        v = (y + 0.5) / h
        half = w / 2 * (1 - ((0.62 - v) / 0.62) ** 2) ** 0.62 if v < 0.62 else w / 2 * (1 - ((v - 0.62) / 0.40) ** 2) ** 0.5
        for x in range(w + 2):
            u = (x + 0.5 - cx) / max(half, 0.1)
            if abs(u) > 1:
                continue
            row = y // 3
            seam = y % 3 == 2 and (x + row * 2) % 4 != 1 or y % 3 == 1 and (x + row * 2) % 4 == 3
            light = 0.72 - 0.40 * u * 0.6 - 0.55 * (v - 0.42) - 0.30 * u * u - (0.13 if seam else 0)
            if (u + 0.35) ** 2 * 3 + (v - 0.24) ** 2 * 30 < 0.35:
                light += 0.25
            s.dot(x, y + 1, body[int(np.clip(light * 5, 0, 4))])
    if spots:
        for _ in range(w * h // 38):
            x, y = r.randrange(3, w - 1), r.randrange(5, h - 2)
            if s.a[y, x, 3]:
                s.dot(x, y, spot)
    return s.image(tuple(int(c * 0.3) for c in body[0]))


# ---- small pictures for tables, and where an egg lies

def flame(w=14, h=16):
    s = Sheet(w, h)
    fire = hexes("8f1d08", "d8410c", "f7850f", "fdc52b", "fff3a0")
    for y in range(1, h - 1):
        t = y / (h - 2)
        half = (w / 2 - 1) * (math.sin(min(1, t * 1.05) * math.pi * 0.62)) ** 1.2
        cx = w / 2 + math.sin(t * 5 + 1) * 1.4 * (1 - t)
        for x in range(int(cx - half), int(cx + half) + 1):
            v = abs(x + 0.5 - cx) / max(half, 0.6)
            s.dot(x, y, fire[int(np.clip((1 - v) * 3.4 + t * 1.6, 0, 4))])
    return s.image((70, 14, 4))


def rain(w=18, h=17):
    s = Sheet(w, h)
    grey = hexes("4b5563", "6b7686", "8f9aa9", "b9c2cd", "dfe5ea")
    for cx, cy, r in ((6, 6, 4), (10, 4.5, 4), (13, 7, 3.4), (9, 7.5, 3.6)):
        for y in range(int(cy - r), int(cy + r) + 1):
            for x in range(int(cx - r), int(cx + r) + 1):
                if (x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2 <= r * r:
                    s.dot(x, y, grey[int(np.clip(4.2 - (y - 1) * 0.42, 0, 4))])
    for x, y in ((4, 12), (8, 13), (12, 12), (15, 13)):
        for d in range(3):
            s.dot(x - d // 2, y + d, WATER[2 + (d == 0)])
    return s.image((38, 44, 54))


def sky(w=16, h=16):
    """The sun: nothing over it."""
    s = Sheet(w, h)
    ball(s, 8, 8, 4, hexes("d98a10", "f0ab1c", "fbd03c", "fde98a"))
    for a in range(0, 360, 45):
        for d in (6, 7):
            s.dot(8 + math.cos(math.radians(a)) * d - 0.3, 8 + math.sin(math.radians(a)) * d - 0.3, (240, 171, 28))
    return s.image((94, 54, 6))


def arrow(w=14, h=9, color=(122, 90, 50)):
    s = Sheet(w, h)
    for x in range(1, w - 4):
        s.dot(x, 4, color)
        s.dot(x, 3, color)
    for d in range(5):
        for y in range(4 - d, 4 + d):
            s.dot(w - 2 - d, y, color)
    return s.image(None)


def pool(one, w=104, h=66):
    """An egg in a hole full of water, with a rim of stones, seen from above."""
    s, r = Sheet(w, h), random.Random(8)
    for y in range(h):
        for x in range(w):
            u, v = (x + 0.5) / w * 2 - 1, (y + 0.5) / h * 2 - 1
            d = abs(u) ** 5 + abs(v) ** 5
            if d <= 0.55:
                wave = math.sin(x * 0.22 + math.sin(y * 0.35) * 2.2) + math.sin(y * 0.5 + x * 0.05)
                s.dot(x, y, WATER[3 if wave > 1.1 else 2 if wave > -0.4 else 1])
    n = 26
    for i in range(n):  # one stone beside another
        a = math.tau * i / n
        c, d = math.cos(a), math.sin(a)
        k = (abs(c) ** 5 + abs(d) ** 5) ** -0.2
        stone(s, w / 2 + c * k * (w / 2 - 7), h / 2 + d * k * (h / 2 - 7), r.uniform(5.4, 6.6), i, ROCK_GREY)
    out = s.image((24, 26, 30))
    e = np.asarray(one).astype(float).copy()
    for y in range(e.shape[0]):  # the water over it
        k = 0.18 + 0.30 * y / e.shape[0]
        e[y, :, :3] = e[y, :, :3] * (1 - k) + np.array(WATER[2]) * k
    e = Image.fromarray(e.astype("uint8"), "RGBA")
    out.alpha_composite(e, (w // 2 - e.width // 2, h // 2 - e.height // 2))
    top = Sheet(w, h)
    for _ in range(15):
        x, y = w / 2 + r.uniform(-20, 20), r.uniform(12, h - 14)
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)) if r.random() < 0.4 else ((0, 0),):
            top.dot(x + dx, y + dy, WATER[5 if dx + dy == 0 else 4])
    out.alpha_composite(top.image(None))
    return out


ROCK_GREY = hexes("34373b", "55585c", "74777c", "8d9096", "a9acb1", "c2c5c9")


def around(kind, w=110, h=66):
    """What moves around an egg that is where it wants to be: petals, dust, wind or stars."""
    s, r = Sheet(w, h), random.Random(4)
    for i in range(16 if kind != "wind" else 5):
        a = r.uniform(0, math.tau)
        x, y = w / 2 + math.cos(a) * r.uniform(w * 0.30, w * 0.46), h / 2 + math.sin(a) * r.uniform(h * 0.25, h * 0.45)
        if kind == "plant":
            s.rows(r.choice(LEAVES), {str(j): (PETAL if i % 3 == 0 else LEAF)[min(j + 1, 3)] for j in range(5)}, x, y, i % 2 == 0)
        elif kind == "earth":
            if i % 2:
                stone(s, x, y, r.uniform(1.2, 2.6), i)
            else:
                sparkle(s, x, y, 1, hexes("4a2a80", "7a4fc0", "a57be0", "c9a8f2", "e8d8fb", "ffffff"))
        elif kind == "arcane":
            sparkle(s, x, y, r.choice((0, 1, 1, 2)))
    if kind == "wind":
        for k in range(5):
            y, x0, way = 8 + k * 12, 4 if k % 2 else w * 0.62, 1 if k % 2 else -1
            for i in range(int(w * 0.30)):
                s.dot(x0 + i, y + math.sin(i * 0.25 + k) * 1.6, GUST[2 + (i // 6) % 3])
            curl(s, x0 + (w * 0.30 if k % 2 else 0), y - 3, 4, GUST[1:5], way=-way, start=math.pi / 2)
    ink = dict(plant=(24, 44, 12), earth=(30, 20, 12), wind=(44, 84, 96), arcane=(36, 12, 74))
    return s.image(ink[kind])


if __name__ == "__main__":
    import sys
    from pathlib import Path
    ITEMS = Path(__file__).resolve().parents[2] / "elements/src/main/resources/assets/iceandfire/textures/item"
    out = Image.new("RGBA", (420, 400), (214, 200, 170, 255))
    for i, f in enumerate((jet, leaves, stones, gale, beam)):
        out.alpha_composite(f(72, 46), (4, 4 + i * 52))
    for i, k in enumerate(("water", "plant", "earth", "wind", "arcane")):
        out.alpha_composite(orb(k), (84, 4 + i * 52))
        out.alpha_composite(trick(k), (124, 4 + i * 52))
    for i, c in enumerate("abyssal turquoise coral pearl verdant blossom autumn fungal terracotta granite geode malachite cirrus dusk zephyr tempest midnight starlight astral nebula".split()):
        out.alpha_composite(egg(Image.open(ITEMS / f"dragonegg_{c}.png"), seed=i), (210 + i % 4 * 30, 4 + i // 4 * 38))
    e = egg(Image.open(ITEMS / "dragonegg_turquoise.png"))
    out.alpha_composite(pool(e), (4, 270))
    for i, k in enumerate(("plant", "earth", "wind", "arcane")):
        out.alpha_composite(around(k), (112 + i % 2 * 112, 264 + i // 2 * 68))
    for i, f in enumerate((flame, rain, sky, arrow)):
        out.alpha_composite(f(), (4 + i * 22, 345))
    out.resize((1260, 1200), 0).convert("RGB").save(sys.argv[1])
