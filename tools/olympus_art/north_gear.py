"""What players take home from the North: as it lies in the hand (the point to the front, the fist at the origin) and as it is worn (see regalia.py for the names of the bones)."""
import math
from north_more import *
from north import feather_, FEATHERS
from regalia import body as wearer, part

SIDE2 = (('right', -1), ('left', 1))


@creature
def held_mjolnir():
    r = Body('held_mjolnir', 1.0); r.bone('root', None, (0, 0, 0)); mjolnir(r, 'root', (0, 0, 0.6), s=0.74); r.near = 18; return r


@creature
def held_mjolnir_out():
    """as others see it: held at the lower end, with a good piece of the handle before the head. A fifth smaller too, but that is done by its grip (see data.py)"""
    r = Body('held_mjolnir_out', 1.0); r.bone('root', None, (0, 0, 0)); mjolnir(r, 'root', (0, 0, 1.6), s=0.74, far=5.0); r.near = 18; return r


@creature
def held_gungnir():
    r = Body('held_gungnir', 1.0); r.bone('root', None, (0, 0, 0)); gungnir(r, 'root', (0, 0, 5), L=64, s=0.56); r.near = 10; return r


@creature
def held_gleipnir():
    """a chain that nobody will ever break again, coiled as one carries a rope: two turns that hang from the fist, and the end that is loose"""
    r = Body('held_gleipnir', 1.0); r.bone('root', None, (0, 0, 0)); st = iron_(ramp('2a3440 44525f 687885 94a4ae c4d0d6 eef4f6'), 0.54, 2); rst = iron_(ramp('1c100c 38211a 5c382a 7e523e a27458 c49a7c'), 0.5, 3)
    for k, (R, y, lean, n) in enumerate(((4.5, -1.9, 5, 12), (5.0, -3.2, -7, 12))):
        turn = r.bone(f'turn{k}', 'root', (0, y, 0), (lean, 0, -lean * 0.6)); m = st
        for i in range(n):
            t = 360 / n * i + 15 * k; long = 2 * math.pi * R / n + 0.75
            if i % 2: r.tilt(turn, m, (0, y, 0), (0, t, 0), (-long / 2, -0.85, -R - 0.3), (long, 1.7, 0.6)); continue
            b = r.bone(f'l{k}{i}', turn, (0, y, 0), (0, t, 0))
            for q in (-0.62, 0.62): r.c(b, m, (0, y, -R + q), (long, 0.62, 0.55))
            for q in (-1, 1): r.c(b, m, (q * (long / 2 - 0.28), y, -R), (0.56, 0.62, 1.5))
    p, y = 'root', -3.4
    for i in range(3):
        p = r.bone(f'end{i}', p, (1.6, y, -4.6), (6 if i else 14, 0, 0)); m = rst if i == 2 else st
        if i % 2: r.c(p, m, (1.6, y - 1.1, -4.6), (0.6, 2.7, 1.7))
        else:
            for q in (-0.62, 0.62): r.c(p, m, (1.6 + q, y - 1.1, -4.6), (0.55, 2.7, 0.62))
            for q in (-1.1, 1.1): r.c(p, m, (1.6, y - 1.1 + q, -4.6), (1.5, 0.56, 0.62))
        y -= 2.0
    r.near = 26; r.middle = (0, -4, 0); return r


@creature
def draupnir():
    """an arm ring of gold, open at the front, with a thin one of silver that is just about to fall from it"""
    r = wearer('draupnir'); r = _as_body(r); b = part(r, 'w', 'right_arm'); gd = smoothm(ramp('5a3a10 a87420 e0a83c fcdc84 fff6d0'), 0.6, 2, 0.12); sv = smoothm(ramp('5a6470 94a0ac c8d2da f0f6fa ffffff'), 0.62, 3)
    def ring(m, y, h, out, gap):
        """four sides around the arm; the front one leaves a gap"""
        w = 4 + 2 * out; r.box(b, m, (-8 - out, y, 2 - 0.1), (w, h, out + 0.1)); r.box(b, m, (-8 - out, y, -2 - out), (out + 0.1, h, w)); r.box(b, m, (-4 - 0.1, y, -2 - out), (out + 0.1, h, w))
        s = (w - gap) / 2; r.box(b, m, (-8 - out, y, -2 - out), (s, h, out + 0.1)); r.box(b, m, (-4 + out - s, y, -2 - out), (s, h, out + 0.1))
    ring(gd, 20.3, 1.3, 0.42, 1.0); ring(sv, 19.5, 0.5, 0.34, 0)
    for q in (-1, 1): r.box(b, gd, (-6 + q * 0.95 - 0.45, 20.1, -2.85), (0.9, 1.7, 0.9))
    return r


def _as_body(r):
    """the bones of a player, painted as finely as the gods"""
    b = Body(r.name, 1.0); b.bones = r.bones; return b


@creature
def loki_shoes():
    r = _as_body(wearer('loki_shoes')); boot = smoothm(ramp('381006 6a2410 a24420 d47438 f4aa68'), 0.5, 6); sole = smoothm(ramp('180c0a 32190f 52301c'), 0.5); lin = smoothm(ramp('4a3422 7a5a38 a88656 d0b484 ecdcb8'), 0.56, 3); gd = smoothm(GILT, 0.6)
    for n, q in SIDE2:
        b = part(r, 'w', f'{n}_leg'); lx = -3.9 if q < 0 else -0.1; r.box(b, boot, (lx, 0, -2), (4, 7.4, 4), 0.42); r.box(b, sole, (lx, -0.35, -2.5), (4, 0.9, 5), 0.5); r.box(b, boot, (lx + 0.4, 0.2, -3.4), (3.2, 1.8, 2.0), 0.3); r.box(b, lin, (lx, 7.0, -2), (4, 1.0, 4), 0.62)
        for i in range(2): r.tilt(b, gd, (lx + 2, 3.0 + 2.2 * i, 0), (0, 0, q * (13 if i else -13)), (-2.1, -0.3, -2.1), (4.2, 0.6, 4.2), 0.44)
        for i in range(2): feather_(r, b, (lx + 2 + q * 2.6, 3.4 + 1.2 * i, 1.6), (-112 - 16 * i, q * 22, 0), 1.8, 5.0 - 0.8 * i, FEATHERS[i], seed=i, t=0.4)
    r.near = 20; return r


if __name__ == '__main__':
    out = sys.argv[1]; im = Image.new('RGB', (400 * 6, 420), (74, 82, 96))
    for i, n in enumerate(('held_mjolnir', 'held_mjolnir_out', 'held_gungnir', 'held_gleipnir', 'draupnir', 'loki_shoes')):
        r = creatures.ALL[n](); r.settle(); r.paint(); print(n, r.tex, len(r.boxes)); c = dict(draupnir=(-6, 18, 0), loki_shoes=(0, 4, 0)).get(n, getattr(r, 'middle', (0, 0, 0))); im.paste(r.render(60 if i < 3 else 30, 16, (400, 420), zoom=dict(draupnir=30, loki_shoes=30).get(n, getattr(r, 'near', 16)), center=c), (400 * i, 0))
    im.save(f'{out}/gear.png')
