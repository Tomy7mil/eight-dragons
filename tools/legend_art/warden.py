"""The warden: a giant that the sculk has grown over. No eyes, antlers that listen, and behind its ribs the souls that it has kept. Bones and places are those of the game's own."""
import math
from sculpt import *

DEEP = ramp('030c12 071a24 0c2c3a 15444f 215f68 3a8a8a 7cc8c0'); BONE = ramp('2a2c2a 565a50 8c907c bcbda0 e0dfc4 f8f6e2'); GLOW = ramp('064a5c 0a8fa4 2ee0e4 a8fff4 ffffff'); CLAW = ramp('0c1418 1e2c30 3c5054 6c8480 a8bcb0 e0ead8')


def warden():
    r = Fine('warden', 2); hide_ = flesh(DEEP, veins=(GLOW, 8, 0.03, 0.44, 9), spots=(GLOW, 3.6, 0.4)); bare = flesh(DEEP, seed=61); dark = flesh(ramp('02080c 04141a 08222a 0e343c 164a50'), seed=63, base=0.36); bone = charred(BONE, seed=71, base=0.52, rough=0.24); soul = ember(GLOW, scale=2, base=0.6, much=0.7)
    def horn(lo, L, ax=2, glow=0.8): return spike(BONE, GLOW[1:], axis=ax, lo=lo, length=L, glow=glow, rings=1.9)
    r.bone('bone', None, (0, 0, 0)); r.bone('body', 'bone', (0, 21, 0))
    # a chest that is broader than its waist, open in front
    r.c('body', hide_, (0, 28.5, 2.6), (19, 13, 10)); r.c('body', hide_, (0, 20.5, 2), (15, 8, 8.4)); r.c('body', bare, (0, 15, 1.8), (17, 5.4, 9.4)); r.c('body', dark, (0, 25, -1.8), (14, 17, 2.4)); r.c('body', soul, (0, 25.4, -2.9), (9, 12.5, 1.2), tag='heart')
    for s in (1, -1):
        r.c('body', bare, (s * 8.6, 31.6, 1.6), (6, 7.4, 10.6)); r.c('body', bone, (s * 5.6, 33.4, -3.6), (8.6, 1.8, 2)); r.c('body', bare, (s * 8.4, 19, 0), (3, 8, 7.6))
    # sculk on its back: humps, and bones like those of a shrieker
    r.c('body', flesh(DEEP, spots=(GLOW, 3, 0.5), seed=67), (0, 32, 8.4), (13, 9, 4.6)); r.c('body', flesh(DEEP, spots=(GLOW, 3, 0.46), seed=68), (0, 24, 7.4), (9, 9, 4))
    for x, y, z, up, side, L, w in ((3.4, 35.4, 7.6, 58, 14, 9, 2.6), (-3.4, 35.4, 7.6, 58, -14, 9, 2.6), (6.6, 32.6, 8, 38, 34, 7.4, 2.2), (-6.6, 32.6, 8, 38, -34, 7.4, 2.2), (0, 31, 10, 40, 0, 8, 2.4), (2.6, 26, 9, 30, 20, 6, 2), (-2.6, 26, 9, 30, -20, 6, 2)):
        r.horn('body', horn(z, L * 1.1), (x, y, z), [(up, side, 0), (-20, 0, 0)], [L * 0.62, L * 0.5], [w, w * 0.6], f'back{x}{y}')
    # ribs, one half on each side, that open when it cries
    for n, s in (('right_ribcage', -1), ('left_ribcage', 1)):
        r.bone(n, 'body', (s * 7, 23, -4))
        for i in range(5):
            y = 31.4 - i * 3.2; w = 6.6 - 0.35 * i + 0.5 * (i == 1); r.tilt(n, bone, (s * 7.6, y, -3.8), (0, s * -5, s * (4 + 2 * i)), (-w if s > 0 else 0, -0.8, -1.3), (w, 1.7, 1.7)); r.c(n, bone, (s * 7.9, y + 0.1, -2.4), (1.8, 1.9, 4))
    # ---- head: blind, with a wide mouth
    r.bone('head', 'body', (0, 34, 0)); r.c('head', hide_, (0, 43.4, 0.4), (16, 12, 10.4)); r.c('head', bare, (0, 49.2, 0.8), (12.6, 2.6, 8.6)); r.c('head', bare, (0, 35.8, 0.8), (13, 4, 8.4)); r.c('head', dark, (0, 38.2, -4.3), (12.6, 3.4, 1.8))
    r.tilt('head', bare, (0, 46.6, -4.4), (14, 0, 0), (-7.4, -1.6, -1.4), (14.8, 3.6, 3)); r.c('head', soul, (0, 38, -4.4), (9.6, 1.5, 1), tag='heart')
    for i in range(7): x = (i - 3) * 1.85; L = (1.7, 2.6, 1.9, 1.5, 1.9, 2.6, 1.7)[i]; r.box('head', bone, (x - 0.62, 40 - L, -5.7), (1.24, L, 1.2)); r.box('head', bone, (x + 0.3 - 0.55, 36.3, -5.5), (1.1, L * 0.72, 1.1)) if i < 6 else None
    r.c('head', bare, (0, 35.6, -4.2), (13.4, 2.4, 3))
    for s in (1, -1): r.c('head', bone, (s * 8.1, 39, -1.6), (1.8, 6, 5)); r.c('head', flesh(DEEP, spots=(GLOW, 2.6, 0.5), seed=81), (s * 7.4, 47.4, 1), (3.4, 4, 6))
    # antlers that hear; what beats in them is their own light
    for n, s in (('right_tendril', -1), ('left_tendril', 1)):
        r.bone(n, 'head', (s * 8, 46, 0)); H = lambda a: spike(BONE, GLOW[1:], axis=0, lo=s * abs(a), length=s * 9, glow=0.9, rings=2.2); G = ember(GLOW, scale=1.6, base=0.66)
        def twig(parent, at, turn, L, w, tip=True):
            q = r.tilt(parent, H(at[0]), at, (0, 0, turn), (0 if s > 0 else -L, -w / 2, -w / 2), (L, w, w)); end = (at[0] + s * L, at[1], at[2])
            if tip: r.c(q, G, (end[0], end[1], end[2]), (w * 1.35, w * 1.35, w * 1.35), tag='tendrils')
            return q, end
        a, e = twig(n, (s * 7.4, 46, 0.4), s * -24, 7, 3, False); b, e2 = twig(a, e, s * -26, 6, 2.4, False); twig(b, e2, s * -22, 5, 1.8); twig(a, (e[0] - s * 1.6, e[1], e[2]), s * 34, 6, 1.7); twig(b, (e2[0] - s * 3, e2[1], e2[2]), s * 30, 5, 1.5); twig(a, (s * 10, 46, 0.4), s * -72, 5, 1.6)
    # ---- arms like trees, hands with claws
    for n, s in (('right_arm', -1), ('left_arm', 1)):
        x = s * 13; r.bone(n, 'body', (x, 34, 1)); r.c(n, hide_, (x, 30.6, 1), (9, 9, 9.4)); r.c(n, bare, (x, 22, 1), (7, 10, 7.4)); r.c(n, hide_, (x, 13.4, 1), (8.4, 9.6, 8.6)); r.c(n, bare, (x, 8.4, 0.8), (8.8, 3, 8.8))
        for up, side, z, L in ((62, 20, 2, 7), (42, 44, -0.6, 6)): r.horn(n, horn(z, L), (x + s * 2.4, 34, z), [(up, s * side, 0), (-18, 0, 0)], [L * 0.62, L * 0.5], [2.4, 1.4], f'{n}_{up}')
        r.tilt(n, bone, (x + s * 3.8, 12, 3.8), (-150, s * 14, 0), (-1, -1, -1), (2, 2, 8))
        for i in range(3): q = r.tilt(n, bare, (x + (i - 1) * 2.9, 7.4, -2), (-8, (1 - i) * 7, 0), (-1.2, -4, -1.2), (2.4, 4.6, 2.4)); r.tilt(q, spike(CLAW, GLOW[1:], axis=1, lo=4, length=-6, glow=0.5), (x + (i - 1) * 2.9, 3.8, -2), (22, 0, 0), (-0.8, -4.6, -0.8), (1.6, 5, 1.6))
        q = r.tilt(n, bare, (x - s * 3.9, 9, 2.4), (6, 0, s * -24), (-1.1, -4, -1.1), (2.2, 4.4, 2.2)); r.tilt(q, spike(CLAW, None, axis=1), (x - s * 3.9, 5.2, 2.4), (10, 0, s * 14), (-0.7, -3.4, -0.7), (1.4, 3.8, 1.4))
    for n, s in (('right_leg', -1), ('left_leg', 1)):
        x = s * 5.9; r.bone(n, 'bone', (x, 13, 0)); r.c(n, bare, (x, 9, 0), (7, 9, 7.4)); r.c(n, hide_, (x, 3.4, -0.2), (7.6, 6.6, 8.2)); r.c(n, bone, (x, 9, -3.9), (4.4, 5, 1.2))
        for i in range(3): r.tilt(n, spike(CLAW, None), (x + (i - 1) * 2.4, 1.1, -3.6), (6, (1 - i) * 10, 0), (-0.9, -0.95, -3), (1.8, 1.9, 3.4))
    return r


if __name__ == '__main__':
    import sys
    r = warden(); r.save(tags=('heart', 'tendrils')); print(r.tex, len(r.boxes), 'boxes')
    if len(sys.argv) > 1:
        r = warden(); r.settle(); r.paint(); q = dict(size=(560, 620)); V = [r.render(28, 8, **q, zoom=10, center=(0, 30, 0)), r.render(210, 14, **q, zoom=10, center=(0, 30, 0)), r.render(14, 2, (560, 620), None, 21, (0, 40, 0))]
        out = Image.new('RGB', (1680, 620)); [out.paste(im, (560 * i, 0)) for i, im in enumerate(V)]; out.save(sys.argv[1])
