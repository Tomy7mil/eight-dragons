"""The wither: burnt bone, a crown, real ribs, and a soul that burns behind them. Bones and places are those of the game's own; twice as big in the world."""
import math
from sculpt import *

ASH = ramp('060608 111116 1f2026 32343c 4b4e58 6e727c a4a8b0'); SOUL = ramp('06384a 0c7c94 30d0dc a0fbf4 f4ffff'); SHROUD = ramp('050508 0c0c12 171822 262836 3a3c50'); HORN = ramp('0c0b10 1e1c24 36333e 565260 848090 b8b4c2')


def face(r, bone, c, s, jaw=True, small=False):
    """a skull around c: brow, cheeks, sockets with a light inside, teeth. s: half of its width"""
    x0, y0, z0 = c; bone_ = charred(ASH, (SOUL, 5, 0.03, 0.34, 7)); k = s / 4; soul = ember(SOUL, scale=1.2, base=0.72, much=0.4); void = plainm('050507')
    r.c(bone, bone_, (x0, y0 + 1.2 * k, z0 + 0.4 * k), (8 * k, 5.6 * k, 7.2 * k)); r.c(bone, bone_, (x0, y0 - 1.9 * k, z0 + 0.9 * k), (6.6 * k, 1.6 * k, 5.4 * k)); r.c(bone, void, (x0, y0 - 0.9 * k, z0 - 2.6 * k), (6.4 * k, 1.8 * k, 1.2 * k))
    [r.tilt(bone, bone_, (x0 + q * 0.2 * k, y0 + 0.75 * k, z0 - 3.4 * k), (16, 0, q * -17), (0 if q > 0 else -4.6 * k, -0.5 * k, -1.1 * k), (4.6 * k, 1.5 * k, 2.2 * k)) for q in (1, -1)]; r.c(bone, bone_, (x0, y0 - 0.9 * k, z0 - 3.35 * k), (1.5 * k, 2.6 * k, 1 * k))
    for q in (1, -1):
        r.c(bone, bone_, (x0 + q * 3.3 * k, y0 - 1.0 * k, z0 - 2.4 * k), (1.7 * k, 3 * k, 3 * k)); r.c(bone, soul, (x0 + q * 1.9 * k, y0 - 0.35 * k, z0 - 3.2 * k), (1.7 * k, 1.15 * k, 0.5 * k), tag='eyes')
    r.c(bone, bone_, (x0, y0 - 2.2 * k, z0 - 2.9 * k), (5 * k, 1 * k, 1.6 * k))
    for i in range(6): h = (1.15 + 0.75 * (i in (1, 4))) * k; r.box(bone, ivory(dark=0.2), (x0 + (i - 2.5) * 0.84 * k - 0.29 * k, y0 - 2.5 * k - h, z0 - 3.7 * k), (0.58 * k, h, 0.6 * k))
    if jaw:
        j = r.bone(f'{bone}_jaw', bone, (x0, y0 - 2.4 * k, z0 + 1.6 * k)); r.c(j, bone_, (x0, y0 - 4.9 * k, z0 - 1.2 * k), (5.6 * k, 1.3 * k, 5 * k)); r.c(j, plainm('050507'), (x0, y0 - 3.7 * k, z0 - 0.6 * k), (4.6 * k, 1.3 * k, 3.4 * k)); r.tilt(j, bone_, (x0, y0 - 5.2 * k, z0 - 3.4 * k), (20, 0, 0), (-1 * k, -1.2 * k, -0.4 * k), (2 * k, 1.4 * k, 1 * k))
        for q in (1, -1): r.c(j, bone_, (x0 + q * 2.9 * k, y0 - 3.4 * k, z0 + 0.6 * k), (1 * k, 3.4 * k, 2 * k))
        for i in range(5): h = (0.9 + 0.5 * (i in (0, 4))) * k; r.box(j, ivory(dark=0.24), (x0 + (i - 2) * 0.95 * k - 0.27 * k, y0 - 4.3 * k, z0 - 3.55 * k), (0.54 * k, h, 0.5 * k))


def plainm(c):
    def m(f): return np.zeros(f.u.shape + (3,)) + hexc(c), np.full(f.u.shape, 255.0), None
    return m


def wither():
    r = Fine('wither', 4); bone = charred(ASH, (SOUL, 6, 0.03, 0.3, 3)); plain = charred(ASH); soul = ember(SOUL, scale=1.4, base=0.62, much=0.6)
    def horn(lo, L, ax=2, glow=0.85): return spike(HORN, SOUL[1:], axis=ax, lo=lo, length=L, glow=glow, rings=1.1)
    r.bone('shoulders', None, (0, 24, 0)); r.c('shoulders', bone, (0, 18.6, 1), (19, 2.6, 2.8)); r.c('shoulders', bone, (0, 19.6, 1), (6.5, 2.2, 3.4)); r.c('shoulders', bone, (0, 21, 0.6), (2.2, 3, 2.2))
    for s in (1, -1):
        r.c('shoulders', bone, (s * 9.4, 18.4, 1), (3.4, 3.8, 4)); r.tilt('shoulders', bone, (s * 5.6, 20, -0.4), (0, 0, s * 12), (-3.4, -0.5, -0.6), (6.8, 1, 1.2))
        for a, L, z in ((56, 6.4, 1.8), (34, 5, 0.4), (80, 5, 3)): r.horn('shoulders', horn(z, L), (s * 9.6, 19.6, z), [(a, s * 24, 0), (-16, 0, 0)], [L * 0.6, L * 0.5], [1.5, 0.95], f'pauldron{s}{a}')
        # what is left of a cloak
        for i, (x, w, L) in enumerate(((8.4, 4.6, 15), (4.6, 4, 12))): n = r.tilt('shoulders', rag(SHROUD, 60 + i + (s > 0) * 5), (s * x, 17.6, 2.7), (-9 - 4 * i, 0, s * -4), (-w / 2, -L, 0), (w, L, 0), name=f'rag{"l" if s > 0 else "r"}{i}')
    # spine and four pairs of ribs around a fire
    P = (-2, 17.1, -0.5); r.bone('ribcage', None, P, (11.7, 0, 0))
    for i in range(5):
        y = 17.1 - 1 - i * 2.05; r.c('ribcage', bone, (-0.5, y, 1.4), (2.5, 1.6, 2.5)); r.c('ribcage', plain, (-0.5, y - 0.95, 1.4), (1.7, 0.6, 1.7)); r.tilt('ribcage', horn(1.4, 3.4, glow=0.5), (-0.5, y, 2.4), (22, 0, 0), (-0.45, -0.45, 0), (0.9, 0.9, 3.2))
    for i in range(4):
        y = 15.6 - i * 2.1; w = 5.4 - 0.5 * i
        for s in (1, -1):
            a = r.tilt('ribcage', plain, (-0.5 + s * 0.9, y, 1.2), (0, s * 14, s * -9), (0 if s > 0 else -w, -0.55, -0.6), (w, 1.1, 1.2)); ex = -0.5 + s * (0.9 + w); b = r.tilt(a, plain, (ex, y, 1), (0, 0, s * -10), (-0.55, -0.5, -4.6 + 0.4 * i), (1.1, 1, 5.2 - 0.4 * i)); r.tilt(b, plain, (ex, y, -3.4 + 0.4 * i), (0, s * 50, 0), (-0.45, -0.45, -2.2), (0.9, 0.9, 2.4))
    r.c('ribcage', soul, (-0.5, 12.6, -1.6), (2.6, 3.4, 2.4), tag='heart'); r.c('ribcage', soul, (-0.5, 14.6, -1.5), (1.4, 1.4, 1.4), tag='heart')
    c, s_ = math.cos(0.20420352), math.sin(0.20420352); T = (-2, 17.1 - c * 10, -0.5 + s_ * 10); r.bone('tail', None, T, (47.7, 0, 0))
    for i in range(4): k = 1 - 0.17 * i; y = T[1] - 0.9 - i * 1.75; r.c('tail', bone, (-0.5, y, T[2] + 1.5), (2.5 * k, 1.5, 2.5 * k)); r.tilt('tail', horn(T[2] + 2, 2.4, glow=0.5), (-0.5, y, T[2] + 2.3), (24, 0, 0), (-0.35, -0.35, 0), (0.7, 0.7, 2.2 * k))
    r.tilt('tail', horn(T[1] - 12, 5, 1), (-0.5, T[1] - 7.2, T[2] + 1.5), (0, 0, 0), (-0.5, -4, -0.5), (1, 4.2, 1))
    # heads: the one in the middle wears a crown
    r.bone('center_head', None, (0, 24, 0)); face(r, 'center_head', (0, 24, 0), 4)
    for a, x, z, L, w in ((0, 0, -2.6, 4.6, 1.3), (1, 2.7, -2, 4, 1.15), (-1, -2.7, -2, 4, 1.15), (2, 3.7, 0.8, 5.8, 1.4), (-2, -3.7, 0.8, 5.8, 1.4)):
        r.horn('center_head', horn(z, L), (x, 27.4, z), [(74 - 10 * abs(a), a * 11, 0), (-16, a * -5, 0)], [L * 0.6, L * 0.55], [w, w * 0.62], f'crown{a}')
    for n, x, s in (('right_head', -8, -1), ('left_head', 10, 1)):
        r.bone(n, None, (x, 20, 0)); face(r, n, (x - 1, 21, -1), 3); r.horn(n, horn(0, 6), (x - 1 + s * 2.6, 23.4, 0), [(34, s * 42, 0), (16, s * -30, 0), (14, s * -20, 0)], [3, 2.8, 2.6], [1.5, 1.15, 0.7], f'{n}_big'); r.horn(n, horn(0, 3), (x - 1 - s * 2.4, 23.2, 0), [(48, -s * 24, 0)], [2.8], [1], f'{n}_low')
    return r


def rag(colours, seed):
    """a torn cloth that hangs"""
    def m(f):
        a = f.x; t = 0.45 + 0.25 * np.sin(a * 2.6 + 3 * noise(f.p, (3, 9, 3), seed)) + 0.2 * (noise(f.p, (0.7, 3, 0.7), seed + 1) - 0.5) + 0.2 * (f.t - 0.5); rgb = tone(f, t, colours, ao=0)[0]; end = f.size[1] - 5.5 * noise(np.stack([a, 0 * a, 0 * a], -1), 0.9, seed + 2); d = f.v * f.size[1]
        hole = noise(f.p, 1.5, seed + 3) + 0.35 * f.v > 0.98; return rgb, np.where((d < end) & ~hole, 255.0, 0), None
    return m


if __name__ == '__main__':
    import sys
    r = wither(); r.save(tags=('heart', 'eyes')); print(r.tex, len(r.boxes), 'boxes')
    if len(sys.argv) > 1:
        r = wither(); r.settle(); r.paint(); q = dict(size=(560, 620)); V = [r.render(28, 8, **q, zoom=17, center=(0, 16, 1)), r.render(205, 12, **q, zoom=17, center=(0, 16, 1)), r.render(12, 4, (560, 620), None, 42, (0, 24, 0))]
        out = Image.new('RGB', (1680, 620)); [out.paste(im, (560 * i, 0)) for i, im in enumerate(V)]; out.save(sys.argv[1])
