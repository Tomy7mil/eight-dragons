"""How much is left of it, as the game shows it above: two jaws that hold what it still has. When it has lost its skin, only blades and the sun that has gone out. python3 bar.py [picture]"""
import math, sys
from pathlib import Path
import numpy as np
from PIL import Image
OUT = Path(__file__).resolve().parents[2] / 'thevoid/src/main/resources/assets/dragon_void/textures/gui/bar.png'
W, H, X0, X1, Y0, Y1 = 256, 40, 24, 232, 19, 27  # one frame, and where in it the bar runs
h = lambda s: np.array([int(s[i:i + 2], 16) for i in (0, 2, 4)] + [255], float)
NIGHT = [h(c) for c in ('07070b', '13131b', '20202c', '32323f', '4a4a5c', '6a6a80')]; BONE = [h(c) for c in ('3a3630', '6a6458', '9a9280', 'c8c0aa', 'eae4d2')]; RED = [h(c) for c in ('2a0206', '5c060e', '9a0e18', 'd8242a', 'ff6a4c', 'ffd0b0')]
rng = np.random.default_rng(66)


class Pic:
    def __init__(s, w, hh): s.a = np.zeros((hh, w, 4)); s.w, s.h = w, hh
    def px(s, x, y, c):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < s.w and 0 <= y < s.h: s.a[y, x] = c
    def tooth(s, x, y, L, up, wide=2):
        """a point of bone, lit from the left"""
        for i in range(L):
            k = wide * (1 - i / L); yy = y - i if up else y + i
            for dx in range(-math.ceil(k), math.ceil(k) + 1):
                if abs(dx) <= k: s.px(x + dx, yy, BONE[min(4, max(0, 3 - (dx > 0) - (i < 1) + (dx < 0) * 1 - (i == L - 1) * 0))])


def band(p, y0, y1, colours, rough, seed, veins=0.0):
    """a strip of jaw: uneven above and below"""
    r = np.random.default_rng(seed); n = np.convolve(r.normal(0, 1, W + 8), np.ones(5) / 5, 'same')
    for x in range(12, W - 12):
        a, b = y0 + int(round(n[x] * rough)), y1 + int(round(n[(x + 90) % W] * rough))
        for y in range(a, b + 1): c = colours[min(len(colours) - 1, max(1, 3 - (y == b) * 2 + (y == a) * 1 + int(r.integers(0, 4) == 0) - int(r.integers(0, 4) == 0)))]; p.px(x, y, c)
        p.px(x, a - 1, NIGHT[0]); p.px(x, b + 1, NIGHT[0])
    x = 14
    while veins and x < W - 14:
        y = int(r.integers(y0, y1 + 1))
        for _ in range(int(r.integers(3, 9))): p.px(x, y, RED[3 + int(r.integers(0, 2))]); x += 1; y = min(y1, max(y0, y + int(r.integers(-1, 2))))
        x += int(r.integers(5, 16) / veins)


def claw(p, x, sd, dark, nail):
    """three fingers that hold the end of it"""
    for k, (y, bend) in enumerate(((13, 9), (22, 12), (31, 9))):
        for i in range(22):
            t = i / 21; xx = x + sd * (t * 15); yy = y + (23 - y) * t * 0.5 - math.sin(t * math.pi) * bend * 0.34 * (1 if y < 23 else -1 if y > 23 else 0.4); w = 2.4 - 1.5 * t; c = nail if t > 0.62 else dark
            for d in range(-3, 4):
                if abs(d) <= w: p.px(xx, yy + d, c[min(len(c) - 1, max(0, len(c) - 2 - (d > 0) * 2 - (d == 0) * 0))])
            if abs(t - 0.6) < 0.05: [p.px(xx, yy + d, BONE[1]) for d in range(-2, 3)]


def frame_skin():
    p = Pic(W, H)
    # what lies behind the blood
    for y in range(Y0, Y1):
        for x in range(X0, X1): p.a[y, x] = 0
    band(p, 14, 18, NIGHT, 0.6, 3, 1.0); band(p, 27, 31, NIGHT, 0.6, 4, 1.0)
    for i in range(27): x = 28 + i * 7.6; p.tooth(x, 17, (5, 7, 4, 6, 8)[i % 5], False, 1.6); p.tooth(x + 3.8, 28, (6, 4, 7, 5)[i % 4], True, 1.6)
    for sd, x in ((1, 5), (-1, W - 6)): claw(p, x, sd, NIGHT, BONE)
    # its face, and in it the last star
    cx, cy, R = 127.5, 11, 10
    for y in range(0, 24):
        for x in range(114, 142):
            d = math.hypot(x - cx, y - cy); a = math.atan2(y - cy, x - cx)
            if d <= R: p.a[y, x] = h('030306') if d < R - 3 else NIGHT[2 + int((a * 8 / math.tau) % 2 < 1) + int(x < cx)]
            if R - 3.4 < d < R - 2.4: p.a[y, x] = RED[2]
            if d < 1.2: p.a[y, x] = h('ffffff')
            elif d < 2.3: p.a[y, x] = h('6a7090')
    for i in range(12):
        a = math.tau * i / 12
        for k in range(4): p.px(cx + math.cos(a) * (R - 2.6 - k), cy + math.sin(a) * (R - 2.6 - k), BONE[4 - k // 2])
    return p.a


def frame_shadow():
    p = Pic(W, H); r = np.random.default_rng(12)
    for x in range(8, W - 8):
        far = abs(x - 127.5) / 120; t, b = 17 - int(r.integers(0, 2)), 28 + int(r.integers(0, 2))
        for y in range(t, 19): p.px(x, y, NIGHT[1 + int(y == t)])
        for y in range(27, b + 1): p.px(x, y, NIGHT[1])
        p.px(x, 18, RED[2 if far < 0.9 else 1]); p.px(x, 27, RED[2 if far < 0.9 else 1])
    # splinters of black that stand off, longer towards the ends
    for i in range(46):
        x = 12 + i * 5.1; L = int(3 + 6 * abs(x - 127.5) / 120 * abs(math.sin(i * 2.3)) + r.integers(0, 3)); s = -1 if x < 127 else 1
        for k in range(L): p.px(x + s * k * 0.5, 17 - k, NIGHT[3] if k < L - 2 else RED[3]); p.px(x + s * k * 0.5 + 1, 17 - k, NIGHT[1]); p.px(x + s * k * 0.6 + 2, 28 + k * 0.8, NIGHT[2] if k < L - 2 else RED[2])
    for sd, x in ((1, 1), (-1, W - 2)):
        for y0, L in ((14, 24), (23, 30), (32, 24)):
            for i in range(L): t = i / L; [p.px(x + sd * i, y0 + (23 - y0) * t * 0.55 + d, BONE[4 - (d > 0) * 2] if t > 0.3 else NIGHT[3 - (d > 0) * 2]) for d in ((0, 1) if t < 0.75 else (0,))]
    cx, cy, R = 127.5, 14, 11.5
    for y in range(0, 30):
        for x in range(108, 148):
            d = math.hypot(x - cx, y - cy) + 0.9 * math.sin(math.atan2(y - cy, x - cx) * 9 + 1)
            if d <= R - 0.5: p.a[y, x] = h('020103')
            elif d < R + 4: q = (d - R + 0.5) / 4.5; p.a[y, x] = (h('ffe9c8') if q < 0.2 else h('ff9a3a') if q < 0.45 else h('d82a18') if q < 0.75 else h('6a0a0c')) if r.random() > q * 0.55 else p.a[y, x]
    face = ['..kkkkkkk..', '.kwkwwwkwk.', '.kwwwwwwwk.', '.wkkwwwkkw.', '.wkkwwwkkw.', '.wk*wwwk*w.', '.wwkwwwkww.', '.wwkwkwkww.', '.kwwwwwwwk.', '.wkwwwwwkw.', '.wwkkkkkww.', '..wwkwkww..', '...wwwww...']; col = {'w': BONE[3], 'k': h('0a080a'), '*': h('ffffff')}
    for j, row in enumerate(face):
        for i, ch in enumerate(row):
            if ch != '.': p.px(122 + i, 8 + j, col[ch] if not (ch == 'w' and i > 6) else BONE[2])
    return p.a


def fill(colours, seed, w=128, hh=8):
    """what runs in it, the same at both ends"""
    r = np.random.default_rng(seed); x, y = np.meshgrid(np.arange(w), np.arange(hh)); v = sum(np.sin(math.tau * (x * k / w) + y * f + r.uniform(0, 6)) * m for k, f, m in ((2, 0.7, 1), (5, -1.1, 0.7), (9, 1.6, 0.5), (14, -0.6, 0.35)))
    t = np.clip(0.5 + v * 0.17 - (y - 1.5) * 0.075, 0, 0.999); a = np.array(colours)[(t * len(colours)).astype(int)]; a[0] = a[0] * 0.5 + np.array(colours[-1]) * 0.5; a[-1] = a[-1] * 0.6; a[..., 3] = 255; return a


def main():
    a = np.zeros((128, 256, 4)); a[0:H, :W] = frame_skin(); a[H:2 * H, :W] = frame_shadow(); a[80:88, :128] = fill(RED[1:5], 5); a[88:96, :128] = fill([h('1a0208'), h('5c060e'), h('d8242a'), h('ff9a6a'), h('fff0e0')], 8); a[96:104, :128] = fill([h('8a7a74'), h('b8a8a0'), h('dcd0c4'), h('f4ece2')], 9); a[104:112, :128] = fill([h('050508'), h('0a0a10'), h('101018'), h('16161f')], 10)
    # what marks a phase: whole, and passed
    for k, (c, L) in enumerate(((BONE, 13), (NIGHT, 7))):
        p = Pic(9, 16)
        for i in range(L): w = 2.2 * (1 - i / L); [p.px(4 + d, 1 + i, c[3 if d <= 0 else 1]) for d in range(-2, 3) if abs(d) <= w]
        if k == 0: p.px(4, 2, RED[4]); p.px(4, 3, RED[3])
        a[112:128, k * 9:k * 9 + 9] = p.a
    OUT.parent.mkdir(parents=True, exist_ok=True); Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGBA').save(OUT, optimize=True); return a


if __name__ == '__main__':
    a = main()
    if len(sys.argv) > 1:
        im = Image.new('RGBA', (W, 90), (30, 12, 14, 255)); s = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGBA')
        for k, (fr, fi) in enumerate(((0, 80), (40, 88))):
            y = 2 + k * 44; im.paste(s.crop((0, 104, 128, 112)).resize((208, 8), 0), (24, y + 19)); im.paste(s.crop((0, 96, 128, 104)).resize((150, 8), 0), (24, y + 19)); im.paste(s.crop((0, fi, 128, fi + 8)).resize((130, 8), 0), (24, y + 19)); f = s.crop((0, fr, 256, fr + 40)); im.alpha_composite(f, (0, y))
            for j, t in enumerate((.82, .62, .42, .18)): im.alpha_composite(s.crop((0, 112, 9, 128)) if t < 0.62 else s.crop((9, 112, 18, 128)), (int(24 + 208 * t) - 4, y + 15))
        im.resize((W * 5, 450), 0).convert('RGB').save(sys.argv[1])
