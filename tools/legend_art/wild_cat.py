"""Cats of all kinds and the ocelot, with their kittens."""
from wild import *
R = ramp

NOSE = R('5a2a30 9a525a d88890 f4b8b8'); DNOSE = R('0a0a0e 1c1a20 38343c 5c5660'); INNER = R('4a3434 8a6460 c49a90 e8c8bc'); GUM = R('3a1418 6e2a30 a8505a d8848a f0b4b4'); LEATHER = solid(R('8c8c8c b8b8b8 dcdcdc ffffff'), base=0.8, ao=0.3); BAND = ring(R('5a5a5a 8c8c8c b8b8b8 dcdcdc ffffff'), 0.5, base=0.6)


def cat(r, s):
    main = s['main']; body, head, legs, tail = s.get('body', []), s.get('head', []), s.get('legs', []), s.get('tail', []); fluffy = s.get('fluffy', False); h = 'head'; black = flat('0c0a0e')
    B = lambda n=0, **k: coat(main, *body, seed=3 + n, jag=0.6, **k); H = lambda n=0, **k: coat(main, *head, seed=23 + n, jag=0.45, **k); L = coat(main, *legs, seed=31, jag=0.6); T = lambda n=0, **k: coat(main, *tail, seed=41 + n, jag=0.5, **k); F = lambda n=0, **k: coat(main, *body, seed=51 + n, skip=not fluffy, **k)
    # ---- a round head: cheeks, two pads for the whiskers, a small nose, large eyes
    r.c(h, H(), (0, 9.2, -9.2), (4.7, 3.9, 4.2)); r.c(h, H(1), (0, 11.2, -9.2), (3.4, 0.5, 3.0)); r.c(h, H(2), (0, 9.4, -11.4), (0.95, 2.4, 0.8)); r.c(h, solid(s.get('nose', NOSE), base=0.6), (0, 8.75, -12.42), (0.75, 0.55, 0.4)); r.c(h, H(3), (0, 8.0, -11.3), (2.0, 1.4, 1.0))
    for q in (1, -1):
        r.c(h, H(4), (q * 0.62, 8.0, -11.95), (1.2, 1.05, 0.9)); r.c(h, H(5), (q * 1.85, 8.15, -10.4), (1.5, 1.7, 2.0)); r.tilt(h, whiskers(), (q * 1.1, 8.1, -12.0), (0, q * -24, 0), (0 if q > 0 else -2.6, -0.9, 0), (2.6, 1.7, 0))
        eye(r, h, (q * 1.32, 9.55, -11.42), (1.35, 1.2), iris(s['eye'] if q > 0 else s.get('eye2', s['eye']), pupil=s.get('pupil', 'round'), side=q), H(6), q, lid=0.1, tilt=6, deep=0.4, brow=0.45)
        r.lock(h, coat(main, *head, seed=71, skip=not fluffy), (q * 2.25, 9.3, -9.5), (0, q * -10, q * -18), 2.8, 2.6, 0.7)
        e = r.bone(f'ear{q}', h, (q * 1.55, 11.0, -8.7), (-2, q * -12, q * 8)); E = coat(main, *s.get('ears', head), seed=61, soft=0.04, jag=0.3)
        for i, (w, d) in enumerate(((2.0, 0.85), (1.5, 0.7), (0.95, 0.55), (0.45, 0.45))): r.c(e, E, (q * 1.55, 11.2 + i * 0.55, -8.7 + 0.04 * i), (w, 0.65, d))
        r.c(e, solid(INNER, base=0.55), (q * 1.5, 11.55, -9.1), (1.0, 1.1, 0.2))
    j = r.bone('jaw', h, (0, 7.6, -10.6)); r.c(j, H(7), (0, 7.25, -11.55), (1.5, 0.6, 1.5)); r.c(j, solid(GUM, base=0.6), (0, 7.5, -11.6), (0.9, 0.22, 1.1))
    # ---- a long supple trunk with shoulder blades
    b = 'body_'; r.c(b, B(), (0, 7.3, -4.9), (3.7, 4.5, 4.2)); r.c(b, B(1), (0, 7.3, -0.6), (3.3, 4.1, 6.0)); r.c(b, B(2), (0, 7.4, 4.4), (3.8, 4.5, 4.6)); r.c(b, B(3), (0, 7.8, 7.1), (2.5, 2.8, 1.2)); r.tilt(b, B(4), (0, 8.2, -6.4), (-16, 0, 0), (-1.5, -1.7, -2.2), (3.0, 3.4, 3.0)); r.c(b, B(5), (0, 5.35, 0.6), (2.4, 0.9, 5.6)); r.c(b, B(6), (0, 6.2, -7.0), (2.4, 2.6, 1.0))
    r.lock(b, F(0), (0, 8.3, -7.2), (3, 0, 0), 4.4, 2.6, 1.1, along='x'); r.lock(b, F(1), (0, 9.7, -6.6), (6, 0, 0), 3.8, 3.0, 0.7, 's', 'x', ((1.0, 0.7), (0.6, 0.3))); r.c(b, F(4), (0, 9.75, 2.0), (2.2, 0.5, 6.0))
    for q in (1, -1): r.tilt(b, B(7), (q * 1.15, 9.5, -4.6), (4, 0, q * 10), (-0.6, -0.5, -1.4), (1.2, 0.85, 2.8)); r.lock(b, F(6), (q * 1.35, 8.4, -7.0), (3, 0, q * -9), 3.4, 1.6, 0.9, along='x'); r.lock(b, F(2), (q * 1.85, 9.1, -5.0), (0, 0, q * -9), 4.6, 3.4, 0.8); r.lock(b, F(3), (q * 1.8, 9.0, 0.0), (0, 0, q * -6), 4.2, 3.6, 0.7); r.lock(b, F(5), (q * 1.9, 9.0, 4.4), (0, 0, q * -6), 4.6, 3.8, 0.8)
    n = r.tilt(b, BAND, (0, 8.1, -7.0), (-20, 0, 0), (-2.05, -2.2, -0.35), (4.1, 4.4, 0.8), over='collar'); r.c(n, LEATHER, (0, 5.8, -7.5), (0.9, 1.0, 0.5), over='collar')
    for q, side in ((-1, 'right'), (1, 'left')):
        g = f'{side}_front_leg'; x = q * 1.2; r.tilt(g, L, (q * 1.55, 9.3, -4.3), (5, 0, 0), (-0.75, -4.0, -1.2), (1.5, 4.2, 2.4)); r.c(g, L, (x, 3.4, -4.3), (1.2, 5.0, 1.3)); r.c(g, L, (x, 0.45, -4.6), (1.5, 0.95, 1.9)); [r.c(g, L, (x + i * 0.48, 0.38, -5.6 + 0.1 * abs(i)), (0.44, 0.7, 0.5)) for i in (-1, 0, 1)]
        g = f'{side}_hind_leg'; r.tilt(g, L, (q * 1.6, 8.6, 5.7), (-14, 0, 0), (-0.8, -4.8, -1.8), (1.6, 5.0, 3.5)); r.limb(g, L, (q * 1.35, 4.3, 4.9), (q * 1.3, 2.7, 7.2), 1.25, 1.5); r.limb(g, L, (q * 1.3, 3.0, 7.4), (x, 0.8, 6.9), 1.05, 1.1); r.c(g, L, (x, 0.45, 6.3), (1.5, 0.95, 2.1)); [r.c(g, L, (x + i * 0.48, 0.38, 5.2 + 0.1 * abs(i)), (0.44, 0.7, 0.5)) for i in (-1, 0, 1)]
    # ---- a tail in four pieces, each thinner than the one before
    r.c('tail1', T(), (0, 7.0, 8.5), (1.35, 4.4, 1.35)); r.c('tail1', T(1), (0, 3.0, 8.5), (1.25, 4.4, 1.25)); r.c('tail1', T(2, skip=not fluffy), (0, 3.4, 8.5), (2.0, 5.6, 2.0))
    r.c('tail2', T(3), (0, 2.0, 14.5), (1.2, 4.2, 1.2)); r.c('tail2', T(4), (0, -1.8, 14.5), (1.05, 4.2, 1.05)); r.c('tail2', T(5, skip=not fluffy), (0, 1.0, 14.5), (2.3, 5.4, 2.3)); r.c('tail2', T(5, skip=not fluffy), (0, -2.6, 14.5), (1.7, 2.0, 1.7))


def kitten(r, s):
    """a ball with eyes"""
    main = s['main']; body, head, legs, tail = s.get('kbody', s.get('body', [])), s.get('khead', s.get('head', [])), s.get('klegs', []), s.get('ktail', s.get('tail', [])); fluffy = s.get('fluffy', False); h = 'head'
    # what is written for the head of a cat is read at the place where the kitten has the same thing
    def moved(marks, dy, dz):
        def at(fn):
            def d(f):
                class G: pass
                g = G(); g.__dict__.update(f.__dict__); g.Y = f.Y + dy; g.Z = f.Z + dz; g.W = f.W + (0, dy, dz); return fn(g)
            return d
        return [(at(m[0]), *m[1:]) for m in marks]
    head = moved(head, 4.0, -5.6); ears = moved(s['ears'], 4.0, -5.6) if 'ears' in s else head; body = moved(body, 3.6, -0.5)
    B = lambda n=0, **k: coat(main, *body, seed=3 + n, jag=0.5, **k); H = lambda n=0, **k: coat(main, *head, seed=23 + n, jag=0.4, **k); L = coat(main, *legs, seed=31, jag=0.3); T = lambda n=0, **k: coat(main, *tail, seed=41 + n, jag=0.4, **k)
    r.c(h, H(), (0, 5.2, -3.9), (4.8, 4.0, 3.8)); r.c(h, H(1), (0, 7.25, -3.9), (3.6, 0.45, 2.8)); r.c(h, H(2), (0, 5.2, -5.85), (0.8, 1.8, 0.5)); r.c(h, solid(s.get('nose', NOSE), base=0.6), (0, 4.55, -6.72), (0.65, 0.45, 0.3)); r.c(h, H(3), (0, 3.95, -5.9), (2.2, 1.1, 0.9))
    for q in (1, -1):
        r.c(h, H(4), (q * 0.55, 4.0, -6.3), (1.05, 0.85, 0.6)); r.c(h, H(5), (q * 1.8, 3.95, -5.2), (1.4, 1.3, 1.2)); r.tilt(h, whiskers(), (q * 0.9, 4.05, -6.3), (0, q * -24, 0), (0 if q > 0 else -2.0, -0.8, 0), (2.0, 1.6, 0))
        eye(r, h, (q * 1.35, 5.45, -5.98), (1.5, 1.5), iris(s['eye'] if q > 0 else s.get('eye2', s['eye']), pupil='big', side=q), H(6), q, lid=0.06, tilt=-5, deep=0.4, brow=0.4)
        e = r.bone(f'ear{q}', h, (q * 1.5, 7.0, -3.4), (-2, q * -12, q * 10)); E = coat(main, *ears, seed=61, soft=0.04, jag=0.3)
        for i, (w, d) in enumerate(((1.9, 0.8), (1.4, 0.65), (0.85, 0.5), (0.4, 0.4))): r.c(e, E, (q * 1.5, 7.2 + i * 0.5, -3.4), (w, 0.6, d))
        r.c(e, solid(INNER, base=0.55), (q * 1.45, 7.5, -3.78), (0.95, 1.0, 0.2)); r.lock(h, coat(main, *head, seed=71, skip=not fluffy), (q * 2.3, 5.4, -4.2), (0, 0, q * -16), 2.3, 2.4, 0.6)
    j = r.bone('jaw', h, (0, 3.6, -5.3)); r.c(j, H(7), (0, 3.3, -5.9), (1.3, 0.45, 1.0))
    b = 'body'; r.c(b, B(), (0, 3.6, -1.2), (3.6, 3.0, 3.6)); r.c(b, B(1), (0, 3.5, 2.1), (3.9, 3.1, 3.6)); r.lock(b, B(2), (0, 4.2, -2.95), (0, 0, 0), 2.6, 2.2, 0.7, along='x'); r.c(b, B(3), (0, 2.05, 0.6), (2.8, 0.7, 5.2))
    n = r.tilt(b, BAND, (0, 3.8, -2.5), (-14, 0, 0), (-2.1, -1.8, -0.35), (4.2, 3.6, 0.7), over='collar'); r.c(n, LEATHER, (0, 1.95, -2.95), (0.8, 0.9, 0.4), over='collar')
    for q, side in ((-1, 'right'), (1, 'left')):
        for g, z in ((f'{side}_front_leg', -1.7), (f'{side}_hind_leg', 2.5)): x = q * 1.05; r.c(g, L, (x, 1.5, z), (1.3, 2.0, 1.5)); r.c(g, L, (x, 0.4, z - 0.3), (1.5, 0.85, 1.9)); [r.c(g, L, (x + i * 0.46, 0.33, z - 1.3 + 0.08 * abs(i)), (0.42, 0.62, 0.4)) for i in (-1, 0, 1)]
    r.c('tail1', T(), (0, 4.8, 5.2), (1.3, 1.3, 3.2)); r.c('tail1', T(1), (0, 4.8, 7.8), (1.05, 1.05, 2.6)); r.c('tail1', T(2, skip=not fluffy), (0, 4.8, 6.8), (1.8, 1.8, 3.4))


# ---- kinds
SNOW = R('6a6e7c a2a8b2 d2d6da eeeff0 fbfbfa ffffff'); INK = R('060609 0e0e13 191920 282830 3c3c46 5a5a66'); ORANGE = R('4a1c08 8a3c10 c8661c ec9434 fcc068 ffe0a4'); RUST = R('3a1206 6e2a0c a44812 cc6a20 e8943c'); BLUEG = R('2a2e38 464c58 666e7c 8a929e aeb4bc d0d4d8'); SLATE = R('16181e 262a32 3c424c 565e6a 767e8a'); FAWN = R('5e4630 94744e c8a478 e8cca0 f8e6c6 fffaec'); BROWN = R('2a1a10 4e3420 7a5636 a47e54 cca87c e8d0a8'); UMBER = R('0e0806 1e120c 342016 4e3222 6e4a34'); CREAM = R('5e5448 988a78 c8baa4 e8dcc8 f8f0e2 fffdf6'); SEAL = R('100a0a 201614 382824 523e38 725a50'); TAN = R('4e3812 85621e bc9034 e0b850 f6da84 fff2bc')
bib = lambda f: np.where(f.Z < -6.0, 7.8 - f.Y, 5.6 - f.Y)                      # breast and belly
face = lambda f: np.minimum(8.7 - f.Y + 1.9 * (f.A < 0.55), 1.7 - f.A * 0.8 + 1.2 * (f.Y < 8)) - 3 * (f.Z > -9.4)      # muzzle and a blaze between the eyes
paws = lambda f: 1.7 - f.Y; socks = lambda f: 3.4 - f.Y; tip = lambda f: np.minimum(-2.2 - f.y, f.z - 14)
brow = lambda f: np.where((f.Z > -11.7) & (f.Y > 10.1), np.cos(f.X * math.tau / 1.45) - 0.25, -1.0)      # the lines on the forehead of a tabby
cheek = lambda f: np.where((f.A > 1.9) & (f.Y < 9.6), np.cos((f.Y - 0.25 * f.Z) * math.tau / 1.5) - 0.35, -1.0)
rings = lambda f: np.cos(f.y * math.tau / 2.1) - 0.15


def tabby(main, dark, light, bibbed=False):
    return dict(main=main, body=[(bib, light, 0.1), (stripes('Z', 2.3, 0.62, 3, only=lambda f: f.Y - 6.0), dark), (lambda f: np.where(f.Y > 9.2, 0.75 - f.A, -1), dark)], head=[(brow, dark), (cheek, dark), (face, light, 0.1)], legs=[(stripes('Y', 1.9, 0.5, 5), dark), (socks if bibbed else paws, light, 0.1)], tail=[(rings, dark)], ears=[],
                kbody=[(lambda f: 5.7 - f.Y, light, 0.1), (stripes('Z', 1.9, 0.55, 3), dark)], klegs=[(lambda f: 0.9 - f.Y, light, 0.1), (stripes('Y', 1.2, 0.3, 5), dark)], ktail=[(lambda f: np.cos(f.z * math.tau / 1.7) - 0.2, dark)])


CALICO = [(lambda f: spots(3.6, 0.52, 3)(f) - 4 * (f.Y < 6.2), ORANGE), (lambda f: spots(3.4, 0.56, 14)(f) - 4 * (f.Y < 6.8), INK, 0.06)]
KINDS = {
    'tabby': dict(tabby(BROWN, UMBER, CREAM), eye='4a4a08 8a9010 c8d028 eef078'),
    'all_black': dict(main=INK, eye='7a4404 c88410 f4c030 ffee90', nose=DNOSE),
    'black': dict(main=INK, body=[(bib, SNOW)], head=[(face, SNOW)], legs=[(socks, SNOW)], tail=[(tip, SNOW)], klegs=[(lambda f: 1.1 - f.Y, SNOW)], ktail=[(lambda f: f.z - 8.0, SNOW)], ears=[], eye='0c4a14 1e8a28 58c840 b0f080'),
    'british_shorthair': dict(main=BLUEG, eye='7a3a04 c06a10 f0a030 ffd878', nose=R('2c2c36 4a4a56 70707c 9a9aa4')),
    'calico': dict(main=SNOW, body=CALICO, head=[(lambda f: np.minimum(f.X - 0.5, f.Y - 8.7), ORANGE), (lambda f: np.minimum(-f.X - 0.6, f.Y - 8.9), INK, 0.06)], ears=[(lambda f: f.X, ORANGE), (lambda f: -f.X, INK, 0.06)], legs=[(lambda f: spots(3, 0.6, 3)(f) - 4 * (f.Y < 3), ORANGE)], tail=[(lambda f: 12 - f.y - 30 * (f.z > 13), ORANGE), (lambda f: f.z - 13.5 - 6 * (f.y < -1), INK, 0.06)], ktail=[(lambda f: f.z - 6, ORANGE)], eye='0a5a50 18a08c 50dcc0 b0fae8', eye2='4a6a08 86aa18 c4dc44 ecf698'),
    'jellie': dict(main=SNOW, body=[(lambda f: f.Y - 7.6 + 1.2 * np.sin(f.Z * 0.7) + 2 * (noise(f.W, 2.6, 8) - 0.5), SLATE, 0.05)], head=[(lambda f: np.minimum(f.Y - 9.0, f.A - 0.45 - 0.5 * (f.Y > 10.4)), SLATE, 0.05)], ears=[(lambda f: 1 + 0 * f.X, SLATE, 0.05)], tail=[(rings, SLATE, 0.05)], ktail=[(lambda f: np.cos(f.z * math.tau / 1.7) - 0.2, SLATE, 0.05)], eye='3a5a30 6a9a50 a8cc80 dcf0b8'),
    'persian': dict(main=FAWN, fluffy=True, body=[(bib, CREAM, 0.1)], head=[(lambda f: 8.6 - f.Y + 0.5 * (f.Z < -11.6), CREAM, 0.1), (lambda f: np.where((f.A < 0.5) & (f.Y > 9), 0.4, -1), BROWN)], ears=[(lambda f: f.Y - 11.9, BROWN)], tail=[(tip, CREAM, 0.1)], eye='0c3a7a 1c74c4 5cb4f0 b4e4ff'),
    'ragdoll': dict(main=CREAM, fluffy=True, body=[(lambda f: f.Y - 9.3, BROWN, 0.08), (bib, SNOW)], head=[(lambda f: np.minimum(f.A - 0.7, f.Y - 8.3) - 1.2 * (f.Z > -8.4), BROWN, 0.08)], ears=[(lambda f: 1 + 0 * f.X, BROWN)], legs=[(lambda f: 4.6 - f.Y, BROWN, 0.1), (paws, SNOW)], tail=[(lambda f: 1 + 0 * f.X, BROWN, 0.05)], klegs=[(lambda f: 1.6 - f.Y, BROWN, 0.1), (lambda f: 0.8 - f.Y, SNOW)], eye='143a86 2a6cc8 6cacf0 c0e2ff'),
    'red': dict(tabby(ORANGE, RUST, SNOW, True), eye='1a5a10 389428 80cc48 ccf49c'),
    'siamese': dict(main=CREAM, body=[(lambda f: f.Y - 9.6, SEAL, 0.25)], head=[(lambda f: 1.95 - np.hypot(f.X * 0.9, (f.Y - 8.9) * 1.0) - 5 * (f.Z > -10.8), SEAL)], ears=[(lambda f: 1 + 0 * f.X, SEAL)], legs=[(lambda f: 4.4 - f.Y, SEAL)], tail=[(lambda f: 1 + 0 * f.X, SEAL)], klegs=[(lambda f: 1.4 - f.Y, SEAL)], nose=DNOSE, eye='0c3c9a 1c74e0 58b8ff b8ecff'),
    'white': dict(main=SNOW, eye='0c4a7a 1c8ac4 68ccf0 c4f4ff', eye2='6a5a08 b49c18 ecd44c fff4a0')}
_in, _ring = rosettes(1.9, 7, only=lambda f: f.Y - 5.4)
OCELOT = dict(main=TAN, body=[(bib, CREAM, 0.12), (_in, R('4a3010 7e561c b07c30 d09c48 e8bc6c')), (_ring, UMBER), (lambda f: np.where(f.Y > 9.3, np.minimum(0.9 - f.A, f.A - 0.25), -1), UMBER)], head=[(face, CREAM, 0.12), (brow, UMBER), (cheek, UMBER)], ears=[(lambda f: f.Y - 11.3, UMBER)], legs=[(spots(1.25, 0.64, 4), UMBER), (paws, CREAM, 0.05)], tail=[(rings, UMBER)], pupil='slit', eye='1a4a0c 3a8a1c 88c838 daf488',
              kbody=[(lambda f: 5.7 - f.Y, CREAM, 0.12), (rosettes(1.5, 7)[1], UMBER)], klegs=[(spots(1.0, 0.62, 4), UMBER)], ktail=[(lambda f: np.cos(f.z * math.tau / 1.7) - 0.2, UMBER)])


def skins(b=''):
    return {**{f'cat_{n}{b}': s for n, s in KINDS.items()}, f'cat_collar{b}': dict(KINDS['tabby'], wear='collar')}


ALL = [lambda **k: family('cat', 'cat#main', cat, skins(), **k), lambda **k: family('cat_baby', 'cat_baby#main', kitten, skins('_baby'), **k), lambda **k: family('ocelot', 'ocelot#main', cat, {'ocelot': OCELOT}, **k), lambda **k: family('ocelot_baby', 'ocelot_baby#main', kitten, {'ocelot_baby': OCELOT}, **k)]
if __name__ == '__main__': [write(a()) for a in ALL]
