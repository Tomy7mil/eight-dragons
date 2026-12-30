"""The big ones: pandas, polar bears, llamas with their blankets, camels and the one that the desert dried."""
from wild import *
from wild_cow import INNER, HOOF, low, F
from wild_cat import SNOW, INK, GUM, DNOSE
from wild_horse import chest
R = ramp; BLACK = flat('0c0a0c')

CLAW = solid(R('3a322c 6e6256 a89a86 d8cab2'), base=0.6)


def toes(r, g, mat, x, z, w, n=4, y=0.6, claw=CLAW, d=0.9):
    for i in range(n): dx = (i - (n - 1) / 2) * w / n; r.c(g, mat, (x + dx, y + 0.1, z), (w / n * 0.92, 1.3, d)); r.c(g, claw, (x + dx, y - 0.2, z - d / 2 - 0.25), (w / n * 0.42, 0.5, 0.6))


def drowsy(fur, ball):
    """an eye that somebody has forgotten to open"""
    def m(f):
        rgb, a, g = ball(f); top, _, _ = fur(f); on = f.v < 0.56; line = (f.v >= 0.56) & (f.v < 0.72); rgb = np.where(on[..., None], top, rgb); return np.where(line[..., None], hexc('0a0808'), rgb), a, None
    return m


# ---- pandas
WHITEP = R('6e6a66 a8a49c dad6cc f3f0e8 fefdf9 ffffff'); COCOA = R('24120c 44261a 6c4230 946450 bc9078')


def panda(r, s):
    """round everywhere: a barrel of a body, a wide face between two buttons of ears, patches that make every look a sad one"""
    dark = s['dark']; w = WHITEP if s.get('mild') is None else s['mild']; belt = lambda f: 2.6 - np.abs(f.Z + 8.6 + 0.10 * (f.Y - 14)); B = lambda n=0: coat(w, (belt, dark), seed=3 + n, grain=4); H = lambda n=0: coat(w, seed=23 + n, grain=3); D = lambda n=0: coat(dark, seed=43 + n, grain=3); b = 'body_'; h = 'head'
    r.c(b, B(), (0, 14.2, 0.4), (15.4, 12.2, 24.4)); r.c(b, B(1), (0, 13.8, 1.0), (18.4, 9.2, 19.6)); r.c(b, B(2), (0, 20.7, 0.8), (10.4, 1.3, 18.0)); r.c(b, B(3), (0, 14.4, 12.8), (11.4, 9.0, 1.6)); r.c(b, B(4), (0, 13.8, -12.2), (12.4, 9.4, 1.4)); r.c(b, B(5), (0, 7.7, 1.4), (11.0, 1.4, 16.0)); t = r.bone('tail2', b, (0, 15.6, 13.4), (10, 0, 0)); r.c(t, coat(w, seed=9), (0, 14.6, 14.2), (3.6, 3.6, 1.8))
    r.c(h, H(), (0, 12.9, -15.8), (10.6, 8.8, 7.0)); r.c(h, H(1), (0, 17.6, -15.6), (7.8, 1.0, 5.2)); r.c(h, H(2), (0, 10.2, -20.0), (5.6, 4.2, 2.6)); r.c(h, H(3), (0, 13.0, -19.5), (2.2, 2.6, 0.9)); r.c(h, solid(DNOSE, base=0.45), (0, 12.0, -21.5), (2.4, 1.2, 0.7)); r.c(h, BLACK, (0, 10.7, -21.36), (0.4, 1.6, 0.2)); r.c(h, BLACK, (0, 8.75, -20.0), (3.6, 0.3, 2.6))
    j = r.bone('jaw', h, (0, 9.2, -15.8)); r.c(j, H(4), (0, 7.95, -18.8), (4.4, 1.1, 4.2)); T = solid(GUM, base=0.7); T.skip = not s.get('tongue')
    def show(m, on):
        def g(f): rgb, a, q = m(f); return rgb, a if on else 0 * a, q
        g.skip = not on; return g
    r.tilt(j, show(solid(GUM, base=0.72), s.get('tongue')), (0.5, 8.6, -21.0), (-8, 0, 4), (-0.85, -1.8, -0.2), (1.7, 1.9, 0.45)); r.c(h, show(solid(R('4a7a1c 86b838 bce868 e8ffb0'), base=0.7, ao=0.1), s.get('cold')), (-0.8, 10.6, -21.7), (0.7, 1.9, 0.3))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(h, H(5), (q * 5.0, 11.4, -15.4), (3.2, 6.0, 5.6)); r.lock(h, H(6), (q * 6.0, 11.6, -14.4), (0, 0, q * -10), 3.0, 4.0, 1.0)
        p = r.tilt(h, D(1), (q * 2.9, 13.3, -19.3), (0, 0, q * 26), (-1.55, -2.1, -0.4), (3.1, 3.9, 0.8)); ball = iris(s.get('eye', '1a0c06 3a2010 6e4020 b07a44'), pupil='big', side=q); eye(r, h, (q * 2.75, 13.5, -19.72), (1.6, 1.6), drowsy(D(2), ball) if s.get('lazy') else ball, D(2), q, rim='050505', deep=0.4)
        r.tilt(h, show(H(7), s.get('brow') == 'cross'), (q * 2.6, 15.2, -19.5), (0, 0, q * -20), (-1.8, -0.5, -0.6), (3.6, 1.0, 1.2)); r.tilt(h, show(H(8), s.get('brow') == 'sad'), (q * 2.6, 15.5, -19.4), (0, 0, q * 18), (-1.6, -0.4, -0.5), (3.2, 0.8, 1.0))
        e = r.bone(f'ear{q}', h, (q * 4.4, 17.0, -15.0), (0, q * -12, q * 10)); r.c(e, D(3), (q * 4.8, 18.2, -15.0), (3.8, 2.6, 1.7)); r.c(e, D(4), (q * 4.8, 19.7, -15.0), (2.6, 0.8, 1.5)); r.c(e, coat(dark, seed=9, base=0.35), (q * 4.8, 18.2, -15.9), (2.2, 1.6, 0.2)); x = q * 5.4
        g = f'{side}_front_leg'; r.c(g, D(5), (x, 7.0, -8.9), (6.0, 7.0, 6.2)); r.c(g, D(6), (x, 3.6, -9.0), (6.4, 2.6, 6.6)); r.c(g, D(7), (x, 1.4, -9.4), (6.0, 2.8, 6.8)); toes(r, g, D(7), x, -12.9, 5.6)
        g = f'{side}_hind_leg'; r.c(g, D(8), (x, 6.8, 9.2), (6.0, 6.6, 6.6)); r.c(g, D(9), (x, 3.4, 9.2), (6.4, 2.8, 6.8)); r.c(g, D(10), (x, 1.3, 8.8), (6.0, 2.6, 7.0)); toes(r, g, D(10), x, 5.2, 5.6)


def cub(r, s):
    dark = s['dark']; w = WHITEP; B = lambda n=0: coat(w, (lambda f: 1.9 - np.abs(f.Z + 1.0), dark), seed=3 + n, grain=3); H = lambda n=0: coat(w, seed=23 + n); D = lambda n=0: coat(dark, seed=43 + n); b = 'body'; h = 'head'
    def show(m, on):
        def g(f): rgb, a, q = m(f); return rgb, a if on else 0 * a, q
        g.skip = not on; return g
    r.c(b, B(), (0, 5.6, 2.5), (7.6, 6.2, 10.4)); r.c(b, B(1), (0, 5.4, 2.7), (8.8, 4.6, 8.6)); r.c(b, B(2), (0, 8.9, 2.6), (5.0, 0.7, 7.6)); t = r.bone('tail2', b, (0, 6.4, 7.8), (10, 0, 0)); r.c(t, coat(w, seed=9), (0, 5.8, 8.2), (2.0, 2.0, 1.2))
    r.c(h, H(), (0, 5.4, -5.2), (6.2, 5.4, 4.6)); r.c(h, H(1), (0, 8.3, -5.2), (4.6, 0.6, 3.4)); r.c(h, H(2), (0, 3.9, -7.9), (3.4, 2.5, 1.2)); r.c(h, solid(DNOSE, base=0.45), (0, 4.9, -8.65), (1.4, 0.8, 0.4)); r.c(h, BLACK, (0, 4.15, -8.55), (0.3, 0.8, 0.1)); r.c(h, BLACK, (0, 3.0, -7.8), (2.2, 0.25, 1.2)); j = r.bone('jaw', h, (0, 3.2, -5.6)); r.c(j, H(4), (0, 2.6, -7.1), (2.6, 0.6, 2.0))
    r.tilt(j, show(solid(GUM, base=0.72), s.get('tongue')), (0.3, 2.9, -8.2), (-8, 0, 4), (-0.5, -1.0, -0.15), (1.0, 1.1, 0.3)); r.c(h, show(solid(R('4a7a1c 86b838 bce868 e8ffb0'), base=0.7, ao=0.1), s.get('cold')), (-0.5, 4.1, -8.8), (0.45, 1.2, 0.2))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(h, H(5), (q * 3.0, 4.6, -5.0), (1.8, 3.8, 3.8)); r.tilt(h, D(1), (q * 1.85, 5.9, -7.45), (0, 0, q * 24), (-1.1, -1.4, -0.3), (2.2, 2.7, 0.6)); ball = iris(s.get('eye', '1a0c06 3a2010 6e4020 b07a44'), pupil='big', side=q); eye(r, h, (q * 1.75, 6.05, -7.78), (1.3, 1.35), drowsy(D(2), ball) if s.get('lazy') else ball, D(2), q, rim='050505', deep=0.35)
        r.tilt(h, show(H(7), s.get('brow') == 'cross'), (q * 1.7, 7.4, -7.5), (0, 0, q * -18), (-1.1, -0.3, -0.4), (2.2, 0.6, 0.8)); r.tilt(h, show(H(8), s.get('brow') == 'sad'), (q * 1.7, 7.5, -7.5), (0, 0, q * 18), (-1.0, -0.25, -0.4), (2.0, 0.5, 0.8))
        e = r.bone(f'ear{q}', h, (q * 2.6, 8.0, -5.4), (0, q * -12, q * 12)); r.c(e, D(3), (q * 2.8, 8.8, -5.4), (2.6, 1.9, 1.2)); r.c(e, D(4), (q * 2.8, 9.9, -5.4), (1.7, 0.5, 1.0)); x = q * 2.9
        for g, z in ((f'{side}_front_leg', -1.5), (f'{side}_hind_leg', 6.5)): r.c(g, D(5), (x, 1.9, z), (2.9, 2.4, 2.9)); r.c(g, D(6), (x, 0.8, z - 0.2), (3.1, 1.5, 3.2))


GENES = {'panda': dict(dark=INK), 'panda_brown': dict(dark=COCOA), 'panda_lazy': dict(dark=INK, lazy=True), 'panda_worried': dict(dark=INK, brow='sad'), 'panda_playful': dict(dark=INK, tongue=True), 'panda_weak': dict(dark=INK, cold=True, brow='sad', eye='0c3a5a 2a7aa8 6cc0e0 c4f0fc'), 'panda_aggressive': dict(dark=INK, brow='cross')}


# ---- polar bears
ICEW = R('70727a a6a8a8 d8d6cc f0ede2 fbf9f2 ffffff')


def bear(r, s):
    """a long neck, a small head for so much bear, paws like snow shoes"""
    B = lambda n=0: coat(ICEW, (low(9.6), ICEW, -0.05), seed=3 + n, grain=4, base=0.62); H = lambda n=0: coat(ICEW, seed=23 + n, base=0.64); b = 'body_'; h = 'head'; nose = solid(DNOSE, base=0.4)
    r.c(b, B(), (0, 13.9, 6.0), (12.4, 10.4, 13.2)); r.c(b, B(1), (0, 13.5, 6.2), (14.0, 7.2, 10.8)); r.c(b, B(2), (0, 13.4, -6.4), (11.4, 9.6, 12.2)); r.c(b, B(3), (0, 13.2, -6.6), (12.4, 6.6, 9.6)); r.c(b, B(4), (0, 18.7, -6.6), (6.4, 1.3, 7.4)); r.c(b, B(5), (0, 19.3, 5.6), (7.4, 0.9, 9.6)); r.tilt(b, B(6), (0, 14.4, -11.2), (-8, 0, 0), (-3.9, -3.9, -3.4), (7.8, 7.6, 5.0)); t = r.bone('tail2', b, (0, 16.0, 12.6), (12, 0, 0)); r.c(t, B(7), (0, 15.2, 13.2), (2.8, 2.6, 1.6))
    r.lock(b, B(8), (0, 12.2, -14.0), (0, 0, 0), 5.0, 5.0, 1.2, along='x')
    r.c(h, H(), (0, 14.0, -15.2), (6.6, 6.2, 5.8)); r.c(h, H(1), (0, 17.2, -15.0), (4.6, 0.6, 4.2)); r.c(h, H(2), (0, 12.4, -19.4), (4.2, 3.4, 4.0)); r.tilt(h, H(3), (0, 15.4, -17.4), (17, 0, 0), (-1.2, -1.2, -4.0), (2.4, 1.4, 4.6)); r.c(h, nose, (0, 13.5, -21.7), (2.2, 1.4, 0.9)); r.c(h, BLACK, (0, 10.75, -19.6), (3.2, 0.35, 3.4)); j = r.bone('jaw', h, (0, 11.2, -15.6)); r.c(j, H(4), (0, 10.1, -18.8), (3.2, 1.0, 4.4)); r.c(j, solid(GUM, base=0.65), (0, 10.68, -18.8), (1.9, 0.2, 3.2))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(h, H(5), (q * 2.8, 11.9, -16.0), (1.8, 3.2, 4.4)); r.c(h, solid(R('6a5a4a b0a084 e2d6b8 fbf5e2'), base=0.7), (q * 1.35, 10.55, -20.8), (0.5, 0.8, 0.5)); eye(r, h, (q * 2.25, 14.75, -18.3), (1.4, 1.3), iris('0a0806 1c120c 3a2616 6a4a2c', pupil='big', side=q), H(6), q, lid=0.16, tilt=8, deep=0.4, brow=0.5)
        e = r.bone(f'ear{q}', h, (q * 2.7, 16.6, -14.2), (0, q * -12, q * 14)); r.c(e, H(7), (q * 2.9, 17.4, -14.2), (2.1, 1.7, 1.2)); r.c(e, H(8), (q * 2.9, 18.4, -14.2), (1.3, 0.5, 1.0)); r.c(e, solid(INNER, base=0.4), (q * 2.9, 17.4, -14.86), (1.1, 1.0, 0.15))
        g = f'{side}_front_leg'; x = q * 3.7; r.c(g, B(9), (x, 7.6, -7.0), (4.4, 7.0, 5.8)); r.c(g, B(10), (x, 3.6, -7.2), (4.2, 3.2, 5.4)); r.c(g, B(11), (x, 1.4, -7.8), (4.9, 2.8, 6.6)); toes(r, g, B(11), x, -11.2, 4.6, claw=solid(DNOSE, base=0.5))
        g = f'{side}_hind_leg'; x = q * 4.4; r.c(g, B(12), (x, 8.2, 7.8), (4.8, 7.6, 7.4)); r.c(g, B(13), (x, 3.8, 8.2), (4.2, 3.2, 5.6)); r.c(g, B(14), (x, 1.4, 7.4), (4.8, 2.8, 7.0)); toes(r, g, B(14), x, 3.8, 4.5, claw=solid(DNOSE, base=0.5))
        r.lock(b, B(15), (q * 5.7, 11.6, -4.0), (0, 0, q * -4), 4.6, 5.4, 1.1); r.lock(b, B(16), (q * 6.5, 11.4, 1.6), (0, 0, q * -4), 4.4, 5.0, 1.1)


def bearcub(r, s):
    B = lambda n=0: coat(ICEW, seed=3 + n, base=0.64); H = lambda n=0: coat(ICEW, seed=23 + n, base=0.66); b = 'body'; h = 'head'
    r.c(b, B(), (0, 6.4, 0.2), (6.8, 6.0, 11.0)); r.c(b, B(1), (0, 6.2, 0.4), (7.9, 4.2, 9.0)); r.c(b, B(2), (0, 9.7, 0.2), (4.6, 0.6, 7.6)); r.c(b, B(3), (0, 6.4, -5.6), (5.4, 4.8, 1.0)); t = r.bone('tail2', b, (0, 7.4, 5.8), (10, 0, 0)); r.c(t, B(4), (0, 7.0, 6.2), (1.8, 1.7, 1.0))
    r.c(h, H(), (0, 5.8, -7.8), (5.6, 4.8, 4.0)); r.c(h, H(1), (0, 8.3, -7.8), (4.0, 0.5, 3.0)); r.c(h, H(2), (0, 4.4, -10.4), (3.2, 2.4, 1.8)); r.c(h, solid(DNOSE, base=0.4), (0, 5.3, -11.5), (1.5, 0.9, 0.6)); r.c(h, BLACK, (0, 3.45, -10.4), (2.2, 0.25, 1.6)); j = r.bone('jaw', h, (0, 3.8, -8.2)); r.c(j, H(4), (0, 3.0, -9.9), (2.4, 0.7, 2.4))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(h, H(5), (q * 2.5, 4.9, -8.2), (1.5, 3.0, 3.0)); eye(r, h, (q * 1.75, 6.5, -9.92), (1.25, 1.3), iris('0a0806 1c120c 3a2616 6a4a2c', pupil='big', side=q), H(6), q, lid=0.04, tilt=-4, deep=0.4, brow=0.35)
        e = r.bone(f'ear{q}', h, (q * 2.4, 7.8, -7.6), (0, q * -12, q * 14)); r.c(e, H(7), (q * 2.6, 8.5, -7.6), (1.9, 1.5, 1.0)); r.c(e, H(8), (q * 2.6, 9.4, -7.6), (1.2, 0.4, 0.8)); r.c(e, solid(INNER, base=0.4), (q * 2.6, 8.5, -8.14), (1.0, 0.9, 0.12)); x = q * 2.5
        for g, z in ((f'{side}_front_leg', -4.5), (f'{side}_hind_leg', 4.5)): r.c(g, B(5), (x, 2.4, z), (2.9, 2.6, 2.9)); r.c(g, B(6), (x, 0.8, z - 0.2), (3.1, 1.6, 3.3)); toes(r, g, B(6), x, z - 2.0, 2.9, n=3, y=0.45, claw=solid(DNOSE, base=0.5), d=0.5)


# ---- llamas
def llama(r, s):
    """a proud neck, half closed eyes that have seen better people than you, ears like two bananas"""
    main, face, leg = s['main'], s['face'], s.get('leg', s['face']); W = lambda n=0: coat(main, *s.get('wool', []), seed=3 + n, grain=3.4); H = lambda n=0: coat(face, *s.get('mask', []), seed=23 + n); L = coat(leg, seed=31); b = 'body_'; h = 'head'; hoof = solid(HOOF, base=0.45)
    r.c(b, W(), (0, 17.4, 1.0), (10.8, 9.4, 17.2)); r.c(b, W(1), (0, 22.2, 1.0), (8.2, 0.9, 14.4)); r.c(b, W(2), (0, 16.8, -7.9), (8.4, 7.8, 1.4)); r.c(b, W(3), (0, 17.2, 9.9), (8.6, 7.6, 1.2)); t = r.bone('tail2', b, (0, 20.4, 10.2), (8, 0, 0)); r.lock(t, W(4), (0, 20.2, 10.8), (0, 0, 0), 5.0, 2.8, 1.6, along='x')
    for q, side in ((-1, 'right'), (1, 'left')):
        for i, (z, L_) in enumerate(((-4.9, 7.6), (0.8, 7.0), (6.6, 7.6))): r.lock(b, W(5 + i), (q * 5.5, 18.6, z), (0, 0, q * -2), L_, 5.5, 1.0)
        for g, z in ((f'{side}_front_leg', -5.0), (f'{side}_hind_leg', 6.0)): x = q * 3.4; r.c(g, W(9), (x, 11.6, z), (4.0, 5.2, 4.6)); r.c(g, W(10), (x, 8.4, z), (3.2, 1.6, 3.6)); r.c(g, L, (x, 6.4, z), (2.4, 3.0, 2.6)); r.c(g, L, (x, 3.4, z), (1.9, 3.6, 2.1)); [r.c(g, hoof, (x + i * 0.62, 0.8, z - 0.3), (1.1, 1.6, 2.8)) for i in (1, -1)]
    r.c(h, W(11), (0, 18.8, -8.6), (7.4, 7.4, 6.2)); r.c(h, W(12), (0, 24.0, -8.8), (6.4, 6.4, 5.6)); r.c(h, W(13), (0, 28.2, -9.0), (5.4, 4.6, 5.0)); r.lock(h, W(14), (0, 21.8, -11.6), (-3, 0, 0), 6.0, 4.4, 1.0, along='x'); r.lock(h, W(15), (0, 27.6, -11.2), (-3, 0, 0), 5.0, 3.6, 0.9, along='x')
    r.c(h, H(), (0, 31.0, -9.7), (5.0, 4.2, 5.0)); r.c(h, H(1), (0, 30.2, -13.2), (3.3, 3.2, 3.2)); r.c(h, H(2), (0, 32.0, -12.8), (1.9, 0.8, 3.2)); r.c(h, H(3), (0, 30.3, -15.0), (2.7, 2.2, 0.9)); r.c(h, solid(R('2a1c1a 4c3632 745650 a08078'), base=0.55), (0, 31.0, -15.5), (1.6, 0.8, 0.3)); r.c(h, BLACK, (0, 28.65, -13.6), (2.4, 0.3, 2.8)); r.c(h, W(16), (0, 33.6, -9.4), (4.4, 1.5, 4.0)); r.lock(h, W(17), (0, 33.8, -11.2), (-24, 0, 0), 2.4, 3.0, 0.9, along='x')
    j = r.bone('jaw', h, (0, 29.2, -11.4)); r.c(j, H(4), (0, 28.1, -13.3), (2.4, 0.8, 3.4))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(h, W(18), (q * 2.7, 30.0, -8.2), (1.1, 4.6, 3.4)); r.c(h, BLACK, (q * 0.55, 31.0, -15.66), (0.45, 0.3, 0.1)); eye(r, h, (q * 2.6, 31.7, -11.75), (1.8, 1.5), iris('140a06 2c180c 5a3418 946030', pupil='big', side=q), H(5), q, way='x', lid=0.3, tilt=4, deep=0.6, brow=0.4); r.tilt(h, BLACK, (q * 2.75, 31.95, -11.9), (0, q * 10, q * -20), (-0.1 if q > 0 else -0.3, -0.1, -0.9), (0.4, 0.2, 1.8))
        e = r.bone(f'ear{q}', h, (q * 1.7, 33.4, -8.6), (-4, q * -14, q * 14)); E = coat(face, *s.get('eart', []), seed=61); r.c(e, E, (q * 1.7, 34.3, -8.6), (1.7, 2.0, 1.0)); f = r.bone(f'tip{q}', e, (q * 1.7, 35.2, -8.6), (0, 0, q * -24)); r.c(f, E, (q * 1.7, 36.0, -8.6), (1.4, 1.7, 0.85)); r.c(f, E, (q * 1.7, 37.1, -8.6), (0.8, 0.8, 0.65)); r.c(e, solid(INNER, base=0.5), (q * 1.7, 34.5, -9.14), (0.9, 1.5, 0.15))
    if r.name == 'llama': chest(r, 7.6, 16.4, 2.0)


def cria(r, s):
    main, face, leg = s['main'], s['face'], s.get('leg', s['face']); W = lambda n=0: coat(main, seed=3 + n, grain=3); H = lambda n=0: coat(face, seed=23 + n); L = coat(leg, seed=31); b = 'body'; h = 'head'; hoof = solid(HOOF, base=0.45)
    r.c(b, W(), (0, 10.2, 0.5), (7.0, 5.8, 12.2)); r.c(b, W(1), (0, 13.1, 0.5), (5.2, 0.6, 10.0)); r.c(b, W(2), (0, 10.0, -5.9), (5.6, 4.8, 0.9)); t = r.bone('tail2', b, (0, 12.0, 6.6), (8, 0, 0)); r.lock(t, W(4), (0, 12.0, 7.0), (0, 0, 0), 2.8, 1.8, 1.1, along='x')
    for q, side in ((-1, 'right'), (1, 'left')):
        for i, z in enumerate((-2.8, 3.4)): r.lock(b, W(5 + i), (q * 3.6, 10.8, z), (0, 0, q * -3), 4.2, 5.2, 0.8)
        for g, z in ((f'{side}_front_leg', -3.5), (f'{side}_hind_leg', 4.5)): x = q * 2.3; r.c(g, W(9), (x, 6.4, z), (2.8, 3.2, 3.0)); r.c(g, L, (x, 3.6, z), (1.7, 2.8, 1.8)); r.c(g, L, (x, 1.9, z), (1.5, 1.4, 1.6)); [r.c(g, hoof, (x + i * 0.45, 0.5, z - 0.2), (0.82, 1.0, 2.0)) for i in (1, -1)]
    r.c(h, W(11), (0, 12.4, -5.9), (4.8, 4.6, 4.2)); r.c(h, W(12), (0, 15.6, -6.0), (4.2, 3.6, 3.8)); r.lock(h, W(13), (0, 15.4, -7.8), (0, 0, 0), 4.0, 2.8, 0.7, along='x'); r.c(h, H(), (0, 18.6, -6.1), (4.8, 4.0, 4.0)); r.c(h, H(1), (0, 17.6, -8.9), (2.8, 2.6, 1.8)); r.c(h, H(2), (0, 17.7, -10.0), (2.2, 1.7, 0.7)); r.c(h, solid(R('2a1c1a 4c3632 745650 a08078'), base=0.55), (0, 18.2, -10.4), (1.2, 0.6, 0.2)); r.c(h, BLACK, (0, 16.35, -8.9), (1.9, 0.25, 1.8)); j = r.bone('jaw', h, (0, 16.8, -7.6)); r.c(j, H(4), (0, 15.9, -8.9), (1.9, 0.7, 2.2)); r.c(h, W(16), (0, 21.0, -5.8), (3.8, 1.3, 3.0)); r.lock(h, W(17), (0, 21.2, -7.2), (-24, 0, 0), 1.8, 2.4, 0.7, along='x')
    for q in (1, -1):
        eye(r, h, (q * 2.4, 19.1, -7.55), (1.7, 1.6), iris('140a06 2c180c 5a3418 946030', pupil='big', side=q), H(5), q, way='x', lid=0.14, tilt=4, deep=0.5, brow=0.35); e = r.bone(f'ear{q}', h, (q * 1.5, 20.8, -5.6), (-4, q * -14, q * 16)); E = coat(face, *s.get('eart', []), seed=61); r.c(e, E, (q * 1.5, 21.6, -5.6), (1.5, 1.8, 0.9)); r.c(e, E, (q * 1.45, 22.9, -5.6), (1.0, 1.0, 0.7)); r.c(e, solid(INNER, base=0.5), (q * 1.5, 21.7, -6.08), (0.8, 1.2, 0.12))


LBR = R('2a140a 542c16 824a26 aa6c3c cc9660 e8c296'); LCR = R('6e5a3e a88e66 d8c094 f2e0ba fcf2da fffcf0'); LGR = R('2a2c32 4c5058 747a82 9ca2a8 c4c8cc e6e8ea')
LLAMAS = {'llama_brown': dict(main=LBR, face=LCR, mask=[(lambda f: f.Z + 8.4, LBR)], leg=LCR, eart=[(lambda f: f.y - 35.6, LBR)]), 'llama_creamy': dict(main=LCR, face=LCR, leg=LCR, wool=[(low(12.6), SNOW)]), 'llama_gray': dict(main=LGR, face=INK, leg=INK, wool=[(lambda f: f.Y - 21.0, LGR, -0.14)]), 'llama_white': dict(main=SNOW, face=LCR, mask=[(lambda f: f.Z + 11.6, SNOW)], leg=SNOW)}
# a blanket from the high plains: bands of the dye, a border, tassels and a bell
DYES = dict(white='6c7078 a8acb4 dcdfe4 f4f5f7 ffffff', orange='5a2006 a03e0a e06a14 f89a3a ffc880', magenta='4a0e46 862480 c048b8 e07cd8 f8b8f0', light_blue='0e3a5a 1c6c9c 3aa4dc 78ccf4 c0eaff', yellow='5e4206 a87a0e ecb824 fcd854 fff0a4', lime='22480a 448a14 7cc424 a8e454 daf8a4', pink='6a2440 a84a70 e484a8 f8b0c8 ffdce8', gray='16181c 2c3036 484e56 686e78 949aa4', light_gray='3e4248 6c7078 9a9ea6 bec2c8 e0e2e6', cyan='083c40 107074 1ea0a0 4ccac8 a0ecea', purple='260c48 4a1c84 7a34b8 a464dc d0a0f4', blue='0c1450 1c2c90 3448c8 6478e8 a8b4fa', brown='221006 45240e 6e3e1c 966034 c08e5c', green='122a08 26520e 407c1a 64a432 9cd06a', red='3c0808 781210 b42420 dc4c3c f48c74', black='08080b 121217 1e1f26 2f3038 484a56')


def blanket(r, s):
    c = R(s['dye']); trim = R(s['trim']); gold = solid(R('6a4410 b07c1c ecc048 fff0a0'), base=0.65); b = 'body_'; h = 'head'
    def weave(along):
        def m(f):
            a = getattr(f, along); t = 0.6 + 0.05 * (((f.i + f.j) // 2) % 2); rgb = lit(f, t, c, 0.3); y = f.Y if f.side not in 'ud' else 20 + 0 * f.Y; q = np.abs(a - 1.0)
            rgb = np.where((((q > 4.1) & (q < 4.7)) | ((y < 14.6) & (y > 13.9)))[..., None], lit(f, t + 0.05, trim, 0.3), rgb); d = np.abs(((a - 1.0 + 1.5) % 3.0) - 1.5) + np.abs(y - 17.4); return np.where((((d < 1.35) & (d > 0.7)) & (q < 4) & (f.side not in 'ud'))[..., None], lit(f, t + 0.05, trim, 0.3), rgb), np.full(f.u.shape, 255.0), None
        return m
    r.c(b, weave('Z'), (0, 22.9, 1.0), (13.4, 0.7, 10.4)); T = solid(trim, base=0.6); C = solid(c, base=0.5)
    for q in (1, -1):
        r.c(b, weave('Z'), (q * 6.75, 18.0, 1.0), (0.7, 9.6, 10.4)); [r.c(b, T if i % 2 else C, (q * 6.75, 12.6, 1.0 + (i - 3) * 1.55), (0.6, 1.4, 0.8)) for i in range(7)]
        r.c(h, T, (q * 3.05, 28.8, -9.0), (0.5, 0.8, 5.6)); r.c(h, C, (q * 3.1, 27.6, -10.2), (0.7, 1.9, 0.9))
    # a band around the chest with a bell
    r.c(h, ring(c, 0.9, base=0.6), (0, 19.6, -8.6), (8.2, 2.4, 7.0)) if False else None
    for z in (-12.1,): r.c(h, C, (0, 20.0, z), (8.2, 1.7, 0.6)); r.c(h, T, (0, 20.95, z), (8.3, 0.4, 0.7)); r.c(h, T, (0, 19.05, z), (8.3, 0.4, 0.7)); r.c(h, gold, (0, 18.2, z - 0.3), (1.5, 1.5, 1.3)); r.c(h, gold, (0, 17.3, z - 0.3), (1.9, 0.5, 1.7))
    for q in (1, -1): r.c(h, C, (q * 4.0, 20.0, -8.8), (0.6, 1.7, 6.6)); r.c(h, T, (q * 4.0, 20.95, -8.8), (0.7, 0.4, 6.7)); r.c(h, T, (q * 4.0, 19.05, -8.8), (0.7, 0.4, 6.7)); r.c(h, T, (q * 4.1, 18.0, -11.0), (0.7, 1.7, 0.8))


def small_blanket(r, s):
    c = R(s['dye']); trim = R(s['trim']); b = 'body'; T = solid(trim, base=0.6); C = solid(c, base=0.55, soft=0.04); r.c(b, C, (0, 13.6, 0.4), (8.8, 0.6, 7.4)); h = 'head'
    for q in (1, -1): r.c(b, C, (q * 4.45, 11.0, 0.4), (0.6, 5.6, 7.4)); r.c(b, T, (q * 4.5, 9.0, 0.4), (0.7, 0.6, 7.5)); [r.c(b, T, (q * 4.45, 7.7, 0.4 + (i - 2) * 1.55), (0.5, 1.0, 0.7)) for i in range(5)]; r.c(h, C, (q * 2.65, 13.4, -6.0), (0.5, 1.2, 4.8))
    r.c(h, C, (0, 13.4, -8.4), (5.6, 1.2, 0.5)); r.c(h, solid(R('6a4410 b07c1c ecc048 fff0a0'), base=0.65), (0, 12.4, -8.6), (1.0, 1.0, 0.8))


TRIM = lambda n: DYES['white'] if n not in ('white', 'light_gray', 'yellow') else DYES['red'] if n == 'white' else DYES['blue'] if n == 'yellow' else DYES['black']
RUGS = {f'llama_{n}_carpet': dict(dye=d, trim=TRIM(n)) for n, d in DYES.items()}; RUGS['llama_trader'] = dict(dye=DYES['blue'], trim='6a4410 b07c1c ecc048 fce08c fff6c8')


# ---- camels
CAMEL = R('4a2e14 7c5226 b07c3e d4a462 eec88e fbe6bc'); WOOLC = R('3a220e 64401c 946230 bc8848 deb070 f6d8a4'); DRY = R('1c1612 382e26 5a4c40 7c6c5a a29078 c8b89c'); DRYW = R('100c0a 221b17 3a3029 564a3e 7a6c5a'); LINEN = R('4a3c2a 7c6a4c ab9870 d2c298 ece0bc')


def camel(r, s):
    """a ship: a hump with its own hat of wool, knees like knots, lashes against the sand, a lip that hangs"""
    main, wool = s['main'], s['wool']; dead = s.get('dead', False); B = lambda n=0: coat(main, (low(22.4), main, 0.08), seed=3 + n, grain=4, ao=0.44); W = lambda n=0: coat(wool, seed=43 + n, grain=3); H = lambda n=0: coat(main, *s.get('head', []), seed=23 + n, grain=3); L = coat(main, *s.get('legs', []), seed=31, grain=3); b = 'body'; h = 'head'
    from skeletons import SAND
    bone_ = sunk(charred(SAND, seed=5, base=0.55, rough=0.2)); wrap = coat(LINEN, (stripes('Y', 1.3, 0.16, 5), LINEN, -0.14), seed=8, soft=0.06); void = flat('0c0806')
    def show(m, on=dead):
        def g(f): rgb, a, q = m(f); return rgb, a if on else 0 * a, q
        g.skip = not on; return g
    r.c(b, B(), (0, 25.9, -0.5), (13.0, 10.6, 25.4)); r.c(b, B(1), (0, 25.4, -0.4), (14.8, 7.4, 21.4)); r.c(b, B(2), (0, 31.4, -0.5), (8.6, 1.0, 21.0)); r.c(b, B(3), (0, 25.4, -13.8), (9.6, 8.2, 1.2)); r.c(b, B(4), (0, 26.2, 12.8), (10.0, 8.2, 1.2)); r.c(b, solid(R('3a2c22 5e4a3a 8a705a b09680'), base=0.5), (0, 20.2, -8.6), (4.0, 1.0, 4.0))
    k = 'hump'; r.c(k, B(5), (0, 33.4, -0.5), (8.8, 3.8, 10.6)); r.c(k, W(), (0, 35.6, -0.5), (7.0, 1.8, 8.4)); r.c(k, W(1), (0, 36.7, -0.5), (4.6, 0.8, 5.6))
    t = 'tail'; r.c(t, B(6), (0, 24.8, 13.6), (1.5, 8.6, 1.3)); r.lock(t, W(2), (0, 20.8, 13.6), (0, 0, 0), 5.6, 2.6, 1.8, along='x')
    # the neck hangs down first and then climbs
    r.c(h, B(7), (0, 26.0, -10.6), (6.4, 8.0, 8.4)); r.tilt(h, B(8), (0, 25.6, -15.6), (-10, 0, 0), (-3.0, -3.7, -4.6), (6.0, 7.0, 6.6)); r.limb(h, B(9), (0, 33.6, -21.2), (0, 26.2, -20.0), 5.6, 6.4); r.limb(h, B(10), (0, 40.4, -21.7), (0, 32.6, -21.1), 4.9, 5.6)
    r.lock(h, W(3), (0, 23.4, -15.8), (0, 0, 0), 4.6, 6.0, 3.0, along='z'); r.lock(h, W(4), (0, 25.6, -21.8), (-8, 0, 0), 5.6, 4.0, 1.8, along='x'); r.lock(h, W(5), (0, 31.4, -24.0), (-3, 0, 0), 5.0, 3.0, 1.0, along='x')
    r.c(h, H(), (0, 41.7, -21.6), (5.6, 4.6, 6.0)); r.c(h, W(6), (0, 44.2, -20.9), (4.2, 1.4, 4.2)); r.c(h, H(1), (0, 40.9, -26.4), (4.0, 3.6, 4.6)); r.c(h, H(2), (0, 42.9, -25.8), (2.6, 0.8, 4.2)); r.c(h, H(3), (0, 40.3, -29.4), (3.8, 3.2, 2.2)); r.c(h, H(4), (0, 39.4, -30.6), (3.2, 1.9, 0.8)); r.c(h, BLACK, (0, 39.2, -31.04), (0.25, 0.9, 0.1)); r.c(h, BLACK, (0, 38.6, -28.0), (3.0, 0.35, 4.4))
    j = r.bone('jaw', h, (0, 39.4, -23.4)); r.c(j, H(5), (0, 37.9, -27.0), (2.9, 1.0, 6.4)); r.c(j, H(6), (0, 37.6, -29.8), (2.4, 1.2, 1.4))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(h, H(7), (q * 2.3, 40.6, -23.0), (1.4, 4.0, 4.0)); r.c(h, BLACK, (q * 1.65, 41.0, -30.2), (0.7, 0.45, 0.9)); eye(r, h, (q * 2.9, 42.4, -24.0), (1.9, 1.6), iris(s.get('eye', '1a0e06 3a2210 6e4420 b07c40'), pupil='big', side=q, glow=dead), H(8), q, way='x', lid=0.1, tilt=6, deep=0.6, brow=0.4); r.tilt(h, BLACK, (q * 3.0, 43.1, -24.1), (-6, q * 4, 0), (-0.1 if q > 0 else -0.3, -0.1, -1.0), (0.4, 0.22, 2.0))
        e = r.bone(f'ear{q}', f'{side}_ear', (q * 2.4, 43.4, -19.6), (0, q * -10, q * 24)); r.c(e, H(9), (q * 3.7, 43.4, -19.6), (2.6, 1.4, 1.2)); r.c(e, H(10), (q * 5.2, 43.4, -19.6), (0.9, 0.9, 0.9)); r.c(e, solid(INNER, base=0.45), (q * 3.9, 43.4, -20.22), (1.9, 0.8, 0.12))
        g = f'{side}_front_leg'; x = q * 4.8; r.c(g, B(11), (x, 18.6, -10.4), (4.2, 8.0, 5.2)); r.c(g, L, (x, 13.0, -10.4), (2.9, 4.4, 3.4)); r.c(g, L, (x, 10.4, -10.6), (3.4, 2.6, 3.8)); r.c(g, L, (x, 6.4, -10.4), (2.3, 6.0, 2.6)); r.c(g, L, (x, 2.8, -10.4), (2.8, 1.8, 3.0)); r.c(g, L, (x, 1.1, -11.0), (4.2, 2.2, 5.0)); [r.c(g, solid(HOOF, base=0.55), (x + i * 1.0, 1.0, -13.6), (1.5, 1.4, 0.8)) for i in (1, -1)]
        g = f'{side}_hind_leg'; r.tilt(g, B(12), (x, 24.0, 9.4), (-6, 0, 0), (-2.0, -9.6, -3.0), (4.0, 9.8, 6.4)); r.limb(g, L, (x, 15.6, 8.4), (x, 10.6, 10.6), 2.8, 3.5); r.c(g, L, (x, 10.2, 10.7), (3.1, 2.4, 3.4)); r.limb(g, L, (x, 10.2, 10.8), (x, 2.8, 9.4), 2.2, 2.5); r.c(g, L, (x, 2.8, 9.4), (2.8, 1.8, 3.0)); r.c(g, L, (x, 1.1, 8.9), (4.2, 2.2, 5.0)); [r.c(g, solid(HOOF, base=0.55), (x + i * 1.0, 1.0, 6.3), (1.5, 1.4, 0.8)) for i in (1, -1)]
        # what only the dried one has: ribs, and linen that somebody wound around it long ago
        for i, z in enumerate((-4.6, -2.2, 0.2, 2.6)): r.tilt(b, show(bone_), (q * 7.35, 28.4, z), (3, 0, q * -1), (-0.45, -6.0 + 0.5 * (i % 2), -0.5), (0.9, 6.2 - 0.5 * (i % 2), 1.0))
        r.c(b, show(void), (q * 7.2, 25.6, -1.0), (0.6, 5.0, 9.4)); g = f'{side}_front_leg'; r.tilt(g, show(wrap), (x, 6.6, -10.4), (0, 0, q * 5), (-1.35, -2.4, -1.5), (2.7, 4.6, 3.0))
    r.tilt(h, show(wrap), (0, 35.8, -21.4), (-4, 0, 4), (-2.75, -2.0, -3.1), (5.5, 4.0, 6.2)); r.tilt(h, show(coat(LINEN, seed=9)), (1.6, 33.8, -24.4), (-6, 0, 5), (-0.8, -6.0, -0.15), (1.6, 6.0, 0.35)); r.tilt(h, show(wrap), (0, 43.2, -21.8), (0, 0, -7), (-3.05, -0.9, -3.2), (6.1, 1.8, 6.4))


def camelcalf(r, s):
    main, wool = s['main'], s['wool']; B = lambda n=0: coat(main, seed=3 + n, grain=3.4); W = lambda n=0: coat(wool, seed=43 + n); H = lambda n=0: coat(main, *s.get('khead', []), seed=23 + n); L = coat(main, seed=31); b = 'body'; h = 'head'
    r.c(b, B(), (0, 17.0, 0.0), (7.8, 7.2, 15.0)); r.c(b, B(1), (0, 16.8, 0.2), (8.9, 5.0, 12.6)); r.c(b, W(), (0, 21.2, -0.2), (5.2, 1.6, 6.4)); r.c(b, W(1), (0, 22.4, -0.2), (3.2, 1.0, 4.0)); t = 'tail'; r.c(t, B(2), (0, 15.6, 8.4), (1.1, 5.4, 1.0)); r.lock(t, W(2), (0, 13.4, 8.4), (0, 0, 0), 3.2, 1.8, 1.3, along='x')
    r.c(h, B(3), (0, 16.8, -9.0), (4.6, 5.0, 4.8)); r.c(h, B(4), (0, 16.8, -12.0), (4.4, 4.8, 3.6)); r.c(h, B(5), (0, 21.0, -12.4), (3.9, 6.4, 4.0)); r.lock(h, W(3), (0, 18.0, -13.8), (0, 0, 0), 4.0, 3.0, 1.0, along='x'); r.c(h, H(), (0, 26.0, -12.6), (4.8, 4.2, 4.4)); r.c(h, W(4), (0, 28.4, -12.2), (3.4, 1.2, 3.0)); r.c(h, H(1), (0, 25.0, -15.9), (3.2, 2.8, 2.6)); r.c(h, H(2), (0, 24.7, -17.4), (2.8, 2.2, 0.9)); r.c(h, BLACK, (0, 24.3, -17.9), (0.2, 0.7, 0.1)); r.c(h, BLACK, (0, 23.6, -16.0), (2.2, 0.25, 2.8)); j = r.bone('jaw', h, (0, 24.0, -13.8)); r.c(j, H(5), (0, 23.0, -15.7), (2.2, 0.8, 3.6))
    for q, side in ((-1, 'right'), (1, 'left')):
        r.c(h, BLACK, (q * 1.25, 25.3, -17.5), (0.5, 0.4, 0.6)); eye(r, h, (q * 2.4, 26.7, -14.15), (1.8, 1.7), iris('1a0e06 3a2210 6e4420 b07c40', pupil='big', side=q), H(8), q, way='x', lid=0.12, tilt=4, deep=0.5, brow=0.4); r.tilt(h, BLACK, (q * 2.5, 27.35, -14.3), (0, q * 8, q * -10), (-0.1 if q > 0 else -0.3, -0.1, -0.9), (0.4, 0.2, 1.8))
        e = r.bone(f'ear{q}', f'{side}_ear', (q * 2.2, 27.2, -11.6), (0, q * -10, q * 24)); r.c(e, H(9), (q * 3.4, 27.2, -11.6), (2.4, 1.3, 1.0)); r.c(e, H(10), (q * 4.8, 27.2, -11.6), (0.8, 0.8, 0.7)); r.c(e, solid(INNER, base=0.45), (q * 3.5, 27.2, -12.14), (1.7, 0.7, 0.12)); x = q * 3.0
        for g, z in ((f'{side}_front_leg', -5.5), (f'{side}_hind_leg', 5.5)): r.c(g, B(11), (x, 11.6, z), (2.8, 4.8, 3.6)); r.c(g, L, (x, 8.2, z), (1.9, 2.6, 2.2)); r.c(g, L, (x, 6.6, z - 0.1), (2.3, 1.7, 2.5)); r.c(g, L, (x, 4.0, z), (1.6, 3.8, 1.8)); r.c(g, L, (x, 1.8, z), (1.9, 1.2, 2.1)); r.c(g, L, (x, 0.7, z - 0.4), (2.7, 1.4, 3.2))


CAMELS = {'camel': dict(main=CAMEL, wool=WOOLC, head=[(lambda f: np.where(f.Z < -28.2, 1, -1), R('5a3e24 8e683e c09a68 e4c698 f8e6c4'))]), 'camel_husk': dict(main=DRY, wool=DRYW, dead=True, eye='5a1c04 b4480a f8902a ffd078')}
P_ = lambda n: 'panda_baby' if n == 'panda' else n[6:] + '_panda_baby'
ALL = [F('panda', 'panda#main', panda, GENES), F('panda_baby', 'panda_baby#main', cub, {P_(k): v for k, v in GENES.items()}), F('polar_bear', 'polar_bear#main', bear, {'polarbear': {}}), F('polar_bear_baby', 'polar_bear_baby#main', bearcub, {'polarbear_baby': {}}),
       F('llama', 'llama#main', llama, LLAMAS), F('llama_baby', 'llama_baby#main', cria, {k + '_baby': v for k, v in LLAMAS.items()}), F('llama_decor', 'llama#decor', blanket, RUGS), F('llama_decor_baby', 'llama_baby#decor', small_blanket, {'llama_trader_baby': RUGS['llama_trader']}),
       F('camel', 'camel#main', camel, CAMELS), F('camel_baby', 'camel_baby#main', camelcalf, {'camel_baby': CAMELS['camel']})]
if __name__ == '__main__': [write(a()) for a in ALL]
