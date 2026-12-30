"""What the creatures of the Nether, the raiders, the guardians and the golems have in common: paints and small parts, on top of sculpt.py and of the skeletons."""
import math, sys
from sculpt import *
from skeletons import plain, cloth, HIDE, LINEN

VOID = '060507'
GOLD = ramp('3a1404 742e06 b05a08 de8a12 fab22a ffd45c ffeda8'); BRASS = ramp('1a0a06 38180a 6a3410 9c5a18 cc8a2c f0be5c fff0b8'); IRON = ramp('121318 24272f 3c414c 5c6470 868f9a b6bec6 e8eef2'); BLACKSTONE = ramp('08080b 141318 25232b 3a3741 544f5c 77717e')
HOOF = ramp('0e0a0c 201a1e 38303a 564c56 7c707a'); FIRE = ramp('6a1204 b4300a f0700e ffb42c ffe678 fffbe2'); TUSK = ramp('4a3826 846a48 bea678 e4d2a4 f8eecb fffbe8')


def grown(f, axis=1): return (f.p[..., axis] - f.lo[axis]) / max(f.size[axis], 1e-6)


def heat(colours, t0=0.9, t1=0.3, seed=7, axis=1, rough=0.22, shine=1.0):
    """fire: t0 at the low end of a box, t1 at the high one"""
    def m(f):
        k = np.clip(grown(f, axis), 0, 1); t = np.clip(t0 + (t1 - t0) * k + rough * (noise(f.p, (1.3, 2.6, 1.3), seed) - 0.5), 0, 0.99); q = (np.floor(t * 12) + 0.5) / 12 * (len(colours) - 1); i = np.floor(q).astype(int); w = (q - i)[..., None]; rgb = colours[i] * (1 - w) + colours[np.minimum(i + 1, len(colours) - 1)] * w
        a = np.full(t.shape, 255.0); return rgb, a, (rgb, a * shine)
    return m


def metal(colours, seed=5, base=0.5, worn=0.2, scratch=0.16):
    """forged by hand: soft dents, bright edges where it is worn, dark corners"""
    def m(f):
        e = f.edge / f.k; t = base + 0.16 * (noise(f.p, 2.4, seed) - 0.5) + 0.1 * (noise(f.p, (0.7, 4, 0.7), seed + 1) - 0.5) + 0.2 * (0.5 - (2 * f.u - 1) ** 2) * (f.side not in 'ud'); t = t + worn * (e < 0.3) * (noise(f.p, 1.8, seed + 2) > 0.42) - scratch * (np.abs(noise(f.p, 3.1, seed + 3) - 0.5) < 0.018); return tone(f, t, colours, ao=0.04)
    return m


def skin(colours, seed=5, base=0.5, rough=0.16, fold=0.0, spots=0.0, ao=0.09):
    """living skin: soft light, few folds, no hair; spots: darker patches"""
    def m(f):
        t = base + rough * (noise(f.p, 3.4, seed) - 0.5) + 0.07 * (noise(f.p, 0.8, seed + 1) - 0.5) + 0.12 * (0.5 - (2 * f.u - 1) ** 2) * (f.side not in 'ud')
        if fold: t = t - fold * (np.abs(((f.y + 0.7 * noise(f.p, 3, seed + 2)) / 1.7) % 1 - 0.5) < 0.09)
        if spots: t = t - spots * smooth(0.6, 0.7, noise(f.p, 2.7, seed + 4))
        return tone(f, t, colours, ao=ao)
    return m


def leather(seed=70, base=0.5, colours=HIDE): return charred(colours, seed=seed, base=base, rough=0.2)


def studs(r, bone, mat, a, b, n, size=0.5):
    for i in range(n): k = i / max(1, n - 1); r.c(bone, mat, tuple(a[j] + (b[j] - a[j]) * k for j in range(3)), (size, size, size))


def teeth(r, bone, mat, x0, y, z, n, w, gap, long, down=True, pick=lambda i: 1.0, deep=0.55):
    """a row of teeth from side to side around x0"""
    for i in range(n): L = long * pick(i); r.box(bone, mat, (x0 + (i - (n - 1) / 2) * gap - w / 2, y - L if down else y, z), (w, L, deep))


def flame(r, bone, at, lengths, widths, turns, colours=FIRE, seed=7, name=None, tag=None, hot=0.92, cold=0.18):
    """a tongue of fire of several pieces, hot below and dark at its end; it grows upwards"""
    parent, p = bone, np.array(at, float); out = []; n = len(lengths); k = [hot + (cold - hot) * i / n for i in range(n + 1)]
    for i, (L, w, t) in enumerate(zip(lengths, widths, turns)):
        b = r.bone(f'{name or bone + "_flame"}{i}', parent, tuple(p), t); r.box(b, heat(colours, k[i], k[i + 1], seed + i), (p[0] - w / 2, p[1] - (0.3 if i else 0), p[2] - w / 2), (w, L + (0.3 if i else 0), w), tag=tag); parent = b; p = p + (0, L, 0); out.append(b)
    return out


def hoop(r, bone, mat, c, radius, h, thick, n=8, gaps=(), turn=0.0, lean=0.0):
    """a ring of straight pieces around something; gaps: the pieces that are lost; lean: how far they stand out below"""
    side = 2 * radius * math.tan(math.pi / n)
    for i in range(n):
        if i in gaps: continue
        r.tilt(bone, mat, c, (0, 360 / n * i + turn, 0), (-side / 2 - thick * 0.2, -h / 2, -radius - thick / 2), (side + thick * 0.4, h, thick)) if not lean else r.tilt(r.bone(f'{bone}_h{r._n}', bone, c, (0, 360 / n * i + turn, 0)), mat, (c[0], c[1], c[2] - radius), (lean, 0, 0), (-side / 2 - thick * 0.2, -h / 2, -thick / 2), (side + thick * 0.4, h, thick))


def coloured(r, tags=()):
    """only another picture for a body that exists already"""
    r.save(tags=tags); (LEGENDS / f'rigs/{r.name}.json').unlink()


def run(makers, argv, out_tags):
    """python file.py            makes the files of the game
       python file.py <name>...  only these"""
    for n, f in makers.items():
        if argv and n not in argv: continue
        r = f(); body = getattr(r, 'body_of', None); (coloured if body else Fine.save)(r, tags=out_tags.get(n, out_tags.get(body, ())))
        dark = LEGENDS / f'textures/entity/{r.name}_glow.png'
        if dark.exists() and not np.asarray(Image.open(dark).convert('RGBA'))[..., 3].any(): dark.unlink()   # nothing is left to shine but what has a picture of its own
        print(n, r.tex, len(r.boxes))
