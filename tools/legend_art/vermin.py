"""Small things that bite: the silverfish, all plates and feelers, and the endermite, a louse that fell off the night."""
from night import *
from enderman import NIGHT, SHINE, THORN

SILVER = ramp('23262c 474d57 76808c a8b2bc d6dde2 ffffff'); UNDER = ramp('1a1614 38302c 5c504a 86786e b0a296'); BEAD = ramp('050508 0e0e14 1e1e28 3c3c4c')


def plate(colours, seed=1, base=0.6):
    """polished: dark in front where it goes under the next one, bright on its back edge"""
    def m(f):
        w = f.v if f.side in 'u' else 0.5 + 0 * f.v; t = base + (0.34 * (0.5 - w) if f.side == 'u' else 0.26 * (f.t - 0.5)) + 0.08 * (noise(f.p, 1.6, seed) - 0.5); t = np.where(f.side == 'u' and True, np.where((f.j < 1), t + 0.18, t), t) + 0.1 * (np.abs(f.u - 0.5) < 0.06) * (f.side == 'u'); return tone(f, t, colours, ao=0.06)
    return m


def silverfish():
    r = Fine('silverfish', 5); soft = skin(UNDER, 3, base=0.45); feel = skin(UNDER, 5, base=0.75)
    seg = ((-3.5, 2, 3.4, 2.0, 2.2), (-1.5, 3, 4.8, 2.9, 2.4), (1, 4, 6.0, 3.8, 3.2), (4, 3, 5.0, 3.3, 3.2), (7, 2, 3.8, 2.6, 3.2), (9.5, 1, 2.8, 1.9, 2.4), (11.5, 1, 1.8, 1.4, 2.0))
    for i, (z, py, w, h, L) in enumerate(seg):
        n = f'segment{i}'; r.bone(n, None, (0, py, z)); P = lambda b=0.0: plate(SILVER, 10 + i, 0.62 + b); r.c(n, soft, (0, 0.35 + h * 0.3, z), (w * 0.72, h * 0.6, L * 0.96))
        if i:
            # a plate that covers the front of the next one, bent over the sides
            r.c(n, P(), (0, h - 0.35, z + 0.25), (w * 0.72, 0.7, L + 0.7))
            for s in (1, -1): r.tilt(n, P(-0.06), (s * w * 0.34, h - 0.1, z + 0.25), (0, 0, s * 38), (0 if s > 0 else -w * 0.36, -0.65, -(L + 0.5) / 2), (w * 0.36, 0.6, L + 0.5)); r.tilt(n, P(-0.12), (s * w * 0.5, h * 0.66, z + 0.2), (0, 0, s * 66), (0 if s > 0 else -h * 0.42, -0.5, -(L + 0.2) / 2), (h * 0.42, 0.5, L + 0.2))
            if i in (1, 2, 3, 4):
                for s in (1, -1): q = r.tilt(n, feel, (s * w * 0.36, h * 0.36, z), (0, s * (18 - 14 * i), s * 24), (0 if s > 0 else -1.7, -0.2, -0.22), (1.7, 0.4, 0.44)); r.tilt(q, feel, (s * (w * 0.36 + 1.6), h * 0.36, z), (0, 0, s * 34), (0 if s > 0 else -1.2, -0.15, -0.17), (1.2, 0.3, 0.34))
    # head: beads for eyes, pincers, and feelers longer than the rest of it seems to need
    n = 'segment0'; r.c(n, plate(SILVER, 20, 0.66), (0, 1.75, -3.6), (3.2, 0.9, 2.4)); r.c(n, plate(SILVER, 21, 0.56), (0, 1.3, -4.6), (2.4, 0.9, 0.9))
    for s in (1, -1):
        r.c(n, orb2(), (s * 1.35, 1.6, -4.45), (0.8, 0.8, 0.8), tag=None); r.tilt(n, skin(ramp('1a100c 3c241a 6e4630 a87850'), 23, base=0.6), (s * 0.7, 0.7, -4.8), (0, s * 22, 0), (-0.25, -0.25, -1.1), (0.5, 0.5, 1.3))
        a = r.tilt(n, feel, (s * 0.8, 2.0, -4.6), (24, s * -26, 0), (-0.13, -0.13, -3.0), (0.26, 0.26, 3.0), name=f'feeler{s}'); r.tilt(a, feel, (s * 0.8, 2.0, -7.5), (-22, s * -24, 0), (-0.1, -0.1, -2.8), (0.2, 0.2, 2.8), name=f'tip{s}')
    # three tails
    n = 'segment6'
    for s, L in ((0, 5.4), (1, 4.2), (-1, 4.2)): a = r.tilt(n, feel, (s * 0.4, 0.8, 12.2), (6, s * 30, 0), (-0.16, -0.16, 0), (0.32, 0.32, L * 0.55)); r.tilt(a, feel, (s * 0.4, 0.8, 12.2 + L * 0.5), (-10, s * -8, 0), (-0.11, -0.11, 0), (0.22, 0.22, L * 0.55))
    # bristles between the plates; they turn with them
    for n, y, z, w, L in (('layer0', 4, 1, 5.4, 2.6), ('layer1', 2.7, 7, 3.6, 1.8), ('layer2', 3, -1.5, 4.4, 2.0)):
        r.bone(n, None, (0, {'layer0': 8, 'layer1': 4, 'layer2': 5}[n], z)); [r.tilt(n, spike(SILVER, None, axis=1, rings=0.8), (x * w / 5.4, y - 0.12 * x * x * 0.7, z + 0.9), (-50, 0, x * 17), (-0.22, 0, -0.16), (0.44, L * (1 - 0.06 * abs(x)), 0.32)) for x in (-2.4, -1.2, 0, 1.2, 2.4)]
    return r


def orb2():
    def m(f): t = 0.2 + 0.5 * (1 - f.v); rgb, a, _ = tone(f, t, BEAD, ao=0); return np.where(((f.u < 0.45) & (f.v < 0.4))[..., None], 235.0, rgb), a, None
    return m


def pupil(m):
    def g(f):
        rgb, a, (q, w) = m(f); on = (np.abs(f.u - 0.42) * f.size[0] < 0.26) & (np.abs(f.v - 0.5) * f.size[1] < 0.3) & (f.side == 'n'); rgb = np.where(on[..., None], np.array(hexc('12021c'), float), rgb); return rgb, a, (rgb, w)
    return g


def endermite():
    r = Fine('endermite', 6); soft = ember(SHINE, seed=5, scale=1.0, base=0.2, much=0.5); leg = skin(NIGHT, 7, base=0.75); eye = pupil(ember(ramp('4a0a6a 9a1cd0 e040ff f59cff ffe0ff'), scale=0.8, base=0.62, much=0.4))
    seg = ((-3.5, 3, 4.0, 2.8, 2.0), (0, 4, 6.2, 4.0, 5.0), (3, 3, 4.0, 3.0, 1.6), (4, 2, 2.2, 2.0, 1.6))
    for i, (z, py, w, h, L) in enumerate(seg):
        n = f'segment{i}'; r.bone(n, None, (0, py, z)); parts = ((z - 1.65, 1.9), (z, 1.9), (z + 1.65, 1.8)) if i == 1 else ((z, L),); r.c(n, soft, (0, h * 0.44, z), (w * 0.82, h * 0.74, L * 0.96), tag='heart')
        for k, (q, d) in enumerate(parts):
            g = 1 + 0.06 * (i == 1 and k == 1); P = lambda b=0.0: plate(NIGHT, 30 + i * 3 + k, 0.7 + b); r.c(n, P(), (0, h * g - 0.35, q + 0.1), (w * 0.62 * g, 0.75, d + 0.1))
            for s in (1, -1): r.tilt(n, P(-0.04), (s * w * 0.30 * g, h * g - 0.05, q + 0.1), (0, 0, s * 40), (0 if s > 0 else -w * 0.34, -0.7, -d / 2), (w * 0.34, 0.65, d)); r.tilt(n, P(-0.14), (s * w * 0.52 * g, h * 0.62, q + 0.1), (0, 0, s * 78), (0 if s > 0 else -h * 0.5, -0.5, -d / 2), (h * 0.5, 0.5, d))
            if i in (1, 2): [r.tilt(n, leg, (s * w * 0.42, 0.9, q), (0, s * (6 - 8 * k), s * 30), (0 if s > 0 else -1.5, -0.2, -0.22), (1.5, 0.4, 0.44)) for s in (1, -1)]
    for z, x, L, a in ((-1.6, 0, 2.0, 46), (0.2, 0.9, 1.7, 40), (0.4, -0.9, 1.5, 40), (2.0, 0, 1.6, 34)): r.tilt('segment1', spike(THORN, SHINE[1:], axis=2, lo=z, length=L, glow=0.95, rings=0.8), (x, 3.9, z), (a, x * 16, 0), (-0.32, -0.32, -0.2), (0.64, 0.64, L))
    # one eye, and it does not blink; pincers under it
    n = 'segment0'; r.c(n, plate(NIGHT, 50, 0.78), (0, 2.75, -4.2), (3.2, 0.6, 1.2)); r.c(n, void, (0, 1.7, -4.35), (2.8, 1.5, 0.5)); r.c(n, eye, (0, 1.7, -4.5), (2.0, 1.0, 0.5), tag='eyes'); r.c(n, plate(NIGHT, 51, 0.6), (0, 0.75, -4.2), (2.6, 0.6, 1.0))
    for s in (1, -1): q = r.tilt(n, leg, (s * 1.2, 0.8, -4.4), (0, s * -24, 0), (-0.25, -0.25, -1.1), (0.5, 0.5, 1.3)); r.tilt(q, leg, (s * 1.2, 0.8, -5.4), (0, s * 58, 0), (-0.18, -0.2, -0.9), (0.36, 0.4, 1.0)); r.c(n, plate(NIGHT, 52, 0.66), (s * 1.75, 1.7, -4.0), (0.7, 2.0, 1.2))
    for s in (1, -1): r.tilt('segment3', leg, (s * 0.5, 1.2, 4.6), (10, s * 24, 0), (-0.14, -0.14, 0), (0.28, 0.28, 1.6))
    return r


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] != '-': contact([(silverfish(), dict(center=(0, 2, 4), zoom=15, yaw=36, pitch=-28, back=214, bpitch=-34, face=(30, (0, 2, -3)), fyaw=22)), (endermite(), dict(center=(0, 2, 0), zoom=30, yaw=34, pitch=-22, back=208, bpitch=-30, face=(38, (0, 2, -3)), fyaw=16))], sys.argv[1], size=(400, 300))
    else: store(silverfish()); store(endermite())
