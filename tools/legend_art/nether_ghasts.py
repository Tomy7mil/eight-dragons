"""Ghasts: great soft bells that weep, and the one that somebody has consoled."""
from nether_kit import *
from skeletons import SOUL

GHAST = ramp('46434e 7f7b88 b9b5bf e4e0e4 f7f4f3 ffffff'); SMOKE = ramp('1a181e 34313a 58545e 7e7a84 a4a0aa'); JOY = ramp('7c6a6c b6a5a0 e2d4ca f7ede4 fef9f3 ffffff'); BLUSH = ramp('9a5450 c87a70 e8a294 f6c6b8 fde2d6'); TEAR = ramp('3c7a94 78bcd2 bce6f0 f0feff')
PLACES = [(-3.75, -5), (1.25, -5), (6.25, -5), (-6.25, 0), (-1.25, 0), (3.75, 0), (-3.75, 5), (1.25, 5), (6.25, 5)]


def tentacle(r, i, parent, at, L, w, mat, end, curl=1.0):
    """four joints that grow thinner, with a sucker's lip at the end; each one bends on its own"""
    x, y, z = at; n = r.bone(f'tentacle{i}', parent, at); p = y + 0.6; cut = (0.3, 0.27, 0.24, 0.24); ws = (1.0, 0.82, 0.64, 0.46)
    for k in range(4):
        if k: n = r.bone(f'tentacle{i}_{k}', n, (x, p, z), ((-9, -13, -17)[k - 1] * curl, 0, (3, -5, 4)[k - 1] * (1 if i % 2 else -1)))
        r.box(n, mat if k < 3 else end, (x - w * ws[k] / 2, p - L * cut[k] - 0.15, z - w * ws[k] / 2), (w * ws[k], L * cut[k] + 0.3, w * ws[k]))
        if k < 3: r.c(n, mat, (x, p - 0.5, z), (w * ws[k] + 0.45, 0.7, w * ws[k] + 0.45))
        p -= L * cut[k]


def frill(r, b, mat, y0, n=4, half=7.2, long=3.2, seed=0):
    """the border of the bell: scallops that overlap"""
    for q in range(4):
        side = r.bone(f'{b}_side{q}', b, (0, y0, 0), (0, 90 * q, 0))
        for i in range(n):
            x = (i - (n - 1) / 2) * 2 * half / n; L = long * (0.8 + 0.4 * ((i * 7 + q * 3 + seed) % 5) / 4); r.tilt(side, mat, (x, y0, -half), (-16 - 3 * (i % 2), 0, 0), (-half / n - 0.25, -L, -0.55), (2 * half / n + 0.5, L + 0.8, 1.1)); r.tilt(side, mat, (x, y0 - L * 0.95, -half + 0.28 * L), (-26, 0, 0), (-half / n + 0.6, -0.9, -0.45), (2 * half / n - 1.2, 1.2, 0.9))


def ghast():
    """a face carved by its own tears. While it sleeps its eyes are shut; when it hates it opens them, and its mouth is an oven"""
    r = Fine('ghast', 4); pale = skin(GHAST, 401, 0.74, rough=0.2); shade = skin(GHAST, 402, 0.5, rough=0.14); old = skin(SMOKE, 403, 0.42); void = plain('08060a'); tusk = ivory(404, dark=0.02); track = skin(SMOKE, 405, 0.5, rough=0.24)
    b = r.bone('body', None, (0, 6.4, 0)); y = 6.4
    # the bell
    r.c(b, pale, (0, y + 0.8, 0.5), (15.2, 13.2, 14.6)); r.c(b, pale, (0, y + 7.7, 0.4), (12.8, 1.2, 12.6)); r.c(b, pale, (0, y + 0.4, 0.4), (16.0, 8.6, 11.6)); r.c(b, pale, (0, y + 0.6, 2.4), (12.4, 9.0, 12.2)); r.c(b, old, (0, y - 5.9, 0.2), (13.4, 1.6, 13.2)); r.c(b, plain('0c0a10'), (0, y - 6.9, 0.2), (12.2, 1.0, 12.2))
    frill(r, b, shade, y - 5.4)
    # ridges along the back of the bell
    for i, (yy, z, a, w) in enumerate(((7.6, -1.0, 80, 3.0), (7.8, 2.6, 62, 3.6), (6.6, 6.2, 34, 4.0), (3.6, 7.9, 14, 4.0), (0.4, 8.3, 6, 3.6), (-2.6, 8.2, 2, 3.0))): r.tilt(b, shade, (0, y + yy, z), (a, 0, 0), (-w / 2, -1.6, -0.2), (w, 3.4, 1.2)); i > 1 and r.tilt(b, old, (0, y + yy, z), (a - 24, 0, 0), (-0.5, -0.4, 0.6), (1.0, 2.6, 1.2))
    # the face stands out: brow, sunken sockets, cheekbones, lips
    r.c(b, pale, (0, y + 5.6, -7.0), (13.4, 3.2, 1.8)); r.c(b, shade, (0, y + 2.2, -6.9), (12.0, 4.0, 0.8)); r.c(b, pale, (0, y + 1.9, -7.3), (2.4, 5.6, 1.4)); r.c(b, pale, (0, y - 1.2, -7.3), (3.2, 1.4, 1.7))
    calm, fury = r.bone('calm', b, (0, y, -7)), r.bone('fury', b, (0, y, -7))
    for s in (1, -1):
        r.tilt(b, pale, (s * 3.9, y + 4.5, -7.9), (10, 0, s * 13), (-3.3, -0.8, -0.8), (6.6, 1.8, 1.8)); r.c(b, void, (s * 3.9, y + 2.2, -7.25), (4.6, 2.6, 0.5))
        r.tilt(b, pale, (s * 4.6, y - 0.4, -7.2), (0, 0, s * -10), (-2.7, -1.1, -0.8), (5.6, 2.2, 1.7)); r.c(b, pale, (s * 5.6, y - 3.0, -6.9), (3.4, 4.0, 1.4))
        # tears have cut their way down to the chin
        r.tilt(b, track, (s * 3.3, y + 0.8, -8.15), (0, 0, s * 4), (-0.55, -5.4, -0.2), (1.1, 5.4, 0.5)); r.tilt(b, track, (s * 5.0, y + 0.8, -8.05), (0, 0, s * 6), (-0.35, -3.4, -0.2), (0.7, 3.4, 0.5)); r.c(b, ember(TEAR, base=0.7), (s * 3.62, y - 4.6, -8.35), (0.9, 1.2, 0.5))
        # shut: heavy lids with a dark line under them
        r.tilt(calm, pale, (s * 3.9, y + 2.7, -7.6), (6, 0, s * 5), (-2.3, -1.5, -0.45), (4.6, 2.6, 0.9)); r.tilt(calm, old, (s * 3.9, y + 1.1, -7.75), (0, 0, s * 5), (-2.3, -0.35, -0.4), (4.6, 0.6, 0.8))
        # open: fire, and a slit in it
        r.c(fury, ember(ramp('5a0408 a80c10 e8281c ff7a4a'), base=0.5), (s * 3.8, y + 2.1, -7.4), (3.2, 2.0, 0.5)); r.c(fury, ember(ramp('ff7a4a ffc890 fff4d8'), base=0.8), (s * 3.5, y + 2.1, -7.55), (1.2, 1.2, 0.5))
    # the mouth, shut and open
    r.c(b, void, (0, y - 4.0, -7.1), (6.0, 3.4, 0.6)); r.tilt(calm, pale, (0, y - 3.0, -7.4), (6, 0, 0), (-3.1, -0.9, -0.8), (6.2, 1.8, 1.5)); r.tilt(calm, pale, (0, y - 5.0, -7.3), (-6, 0, 0), (-2.8, -0.8, -0.8), (5.6, 1.8, 1.6)); r.c(calm, old, (0, y - 4.0, -7.7), (5.2, 0.5, 0.9)); [r.tilt(calm, old, (s * 2.6, y - 4.0, -7.75), (0, 0, s * 38), (0 if s > 0 else -1.3, -0.25, -0.4), (1.3, 0.5, 0.8)) for s in (1, -1)]
    r.c(fury, heat(FIRE, 0.5, 0.95, 410, rough=0.5), (0, y - 4.6, -7.2), (5.0, 4.6, 0.6)); r.c(fury, void, (0, y - 4.4, -6.9), (7.2, 6.6, 0.7)); r.tilt(fury, pale, (0, y - 1.7, -7.7), (-8, 0, 0), (-3.7, -0.6, -0.7), (7.4, 1.4, 1.5)); [r.tilt(fury, pale, (s * 3.7, y - 4.4, -7.6), (0, 0, s * 4), (-0.7, -3.1, -0.6), (1.4, 6.0, 1.4)) for s in (1, -1)]
    j = r.bone('jaw', fury, (0, y - 6.6, -4.5)); r.c(j, pale, (0, y - 7.5, -6.6), (7.0, 1.8, 3.4)); teeth(r, fury, tusk, 0, y - 2.1, -8.1, 5, 0.8, 1.25, 1.3, pick=lambda i: 1.4 if i in (0, 4) else 0.8); teeth(r, j, tusk, 0, y - 6.8, -8.1, 4, 0.8, 1.4, 1.2, down=False, pick=lambda i: 1.4 if i in (0, 3) else 0.8)
    for i, ((x, z), L) in enumerate(zip(PLACES, (11, 16, 12, 14, 14.5, 13, 15, 12, 15))): tentacle(r, i, None, (x, -0.6, z), L, 2.3 if i % 2 else 2.0, pale, old)
    return r


def happy(name, baby=False):
    """it has been given water and a name: round, warm, and pleased with everybody"""
    r = Fine(name, 4 if not baby else 3); pale = skin(JOY, 421, 0.8, rough=0.1); warm = skin(JOY, 422, 0.62, rough=0.1); pink = skin(BLUSH, 423, 0.62, rough=0.08); line = skin(ramp('3a2a30 5a4448 7a6062'), 424, 0.4); void = plain('2a1c24'); b = r.bone('body', None, (0, 8, 0)); y = 8
    r.c(b, pale, (0, y - 0.6, 0), (15.9, 12.0, 15.9)); r.c(b, pale, (0, y + 6.4, 0), (14.6, 2.2, 14.6)); r.c(b, pale, (0, y + 7.6, 0), (12.0, 0.7, 12.0)); r.c(b, warm, (0, y - 7.5, 0), (13.4, 1.0, 13.2)); r.c(b, plain('4a3438'), (0, y - 7.9, 0), (11.8, 0.8, 11.8))
    frill(r, b, warm, y - 6.6, half=7.1, long=2.4 if not baby else 2.0, seed=2)
    k = 1.0 if not baby else 1.25; ey = y + (1.6 if not baby else 0.6)
    for s in (1, -1):
        # eyes that smile: a bow of a lid over a dark, wet eye
        x = s * 4.0; r.c(b, void, (x, ey, -7.95), (2.8 * k, 2.7 * k, 0.5)); r.c(b, plain('fffaf0'), (x + 0.65 * k, ey + 0.65 * k, -8.1), (0.95 * k, 0.95 * k, 0.4)); r.c(b, plain('7a5a62'), (x - 0.5 * k, ey - 0.85 * k, -8.1), (1.1 * k, 0.5 * k, 0.4)); r.tilt(b, warm, (x, ey + 1.75 * k, -7.9), (8, 0, s * 9), (-1.9 * k, -0.45, -0.5), (3.8 * k, 1.0, 1.1)); r.tilt(b, line, (x + s * 1.75 * k, ey + 1.0 * k, -7.95), (0, 0, s * -50), (-0.25, -0.3, -0.25), (0.5, 1.3, 0.5))
        r.c(b, pink, (s * 5.7, ey - 3.0 * k, -7.75), (2.6 * k, 1.5 * k, 0.7)); r.tilt(b, warm, (s * 3.9, ey + 3.9, -7.8), (0, 0, s * 12), (-1.3, -0.35, -0.3), (2.6, 0.7, 0.7))
        r.tilt(b, line, (s * 1.5, y - 3.8, -8.0), (0, 0, s * -36), (0 if s > 0 else -1.7, -0.35, -0.3), (1.7, 0.7, 0.6))
    r.c(b, line, (0, y - 3.7, -8.0), (3.4, 0.7, 0.6)); r.c(b, plain('a85a58'), (0, y - 4.3, -7.95), (2.4, 0.9, 0.5)); r.c(b, warm, (0, y - 5.0, -7.95), (3.0, 0.6, 0.8))
    # rings of growth on its sides, as shells have them
    for s in (1, -1):
        for i in range(3): r.c(b, warm, (s * 7.95, y - 3.6 + i * 1.7, 1.8 - 0.9 * i), (0.5, 0.6, 5.4 - 1.2 * i))
    if baby:
        r.bone('inner_body', b, (0, 0, 0)); r.tilt(b, pale, (0.6, y + 7.5, 0), (0, 0, -14), (-0.6, -0.4, -0.6), (1.2, 2.6, 1.2)); r.tilt(b, warm, (1.3, y + 9.6, 0), (0, 0, -62), (-0.45, -0.3, -0.45), (0.9, 2.0, 0.9))
    for i, ((x, z), L) in enumerate(zip(PLACES, (6.6, 8.6, 5.6, 6.6, 6.0, 8.4, 9.2, 9.4, 6.6) if not baby else (4.4, 5.6, 4.0, 4.6, 4.2, 5.4, 5.8, 6.0, 4.6))): tentacle(r, i, b, (x, 1.0, z), L, 2.4, pale, pink, curl=0.6)
    return r


def happy_ghast(): return happy('happy_ghast')
def happy_ghast_baby(): return happy('happy_ghast_baby', baby=True)


SHUT = {'fury': dict(s=(0, 0, 0))}; OPEN = {'calm': dict(s=(0, 0, 0))}; POSE = dict(ghast=SHUT, furious=OPEN)
def furious(): return ghast()


ALL = dict(ghast=ghast, happy_ghast=happy_ghast, happy_ghast_baby=happy_ghast_baby); TAGS = {}
if __name__ == '__main__': run(ALL, sys.argv[1:], TAGS)
