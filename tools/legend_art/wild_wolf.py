"""Wolves of all lands, their whelps, their collars and their armour."""
from wild import *

GREY = ramp('22232c 41434e 676a76 9194a0 b9bcc4 dcdee0 f6f6f2'); CREAM = ramp('5a5252 938a86 c6beb8 e6e0d8 f7f4ee fffefb'); COALB = ramp('08080c 14141a 23232b 36363f 50505a 74747e'); NOSE = ramp('0a0a0e 16161c 2a2a32 4c4c56 9a9aa6')
GUM = ramp('3a1418 6e2a30 a8505a d8848a f0b4b4'); FANG = ramp('6a5a4a b0a084 e2d6b8 fbf5e2'); EARIN = ramp('5a4640 8a6e64 b8988a dcc4b6')


def felt(colours, *marks, seed=1, base=0.6, soft=0.05, jag=0.34, ao=0.34, rim=0.03):
    """short hair without relief: flat areas with a clean stepped border, two spots to a unit as calm as the pictures of the game"""
    m0 = coat(colours, *marks, seed=seed, base=base, soft=soft, jag=jag, grain=2.2, ao=ao, rim=rim)
    def m(f):
        W = f.W; f.W = (np.floor(W * 2 + 1e-4) + 0.5) / 2; f.X, f.Y, f.Z = f.W[..., 0], f.W[..., 1], f.W[..., 2]; f.A = np.abs(f.X)
        try: return m0(f)
        finally: f.W = W; f.X, f.Y, f.Z = W[..., 0], W[..., 1], W[..., 2]; f.A = np.abs(f.X)
    m.coat = True; m.skip = False; return m


def wolf(r, s):
    """the wolf of the game, block by block, with a chin that opens, ears of two steps, a neck for the collar and hind legs that fold when it sits (bones shin, foot and paw; Sitting.java)"""
    main, light, dark = s['main'], s['light'], s['dark']; up = s.get('up', (dark, 0.04)); bright = (light, 0.1)
    body = s.get('body') or [(lambda f: 8.3 - f.Y, *bright), (lambda f: f.Y - 11.9 + 0.5 * (f.Z > 0), *up)]
    mz = s.get('muzzle'); top = 11.5 if mz else 9.55
    head = [(lambda f: np.where(f.Z < -8.95, top - f.Y, -1), *(mz or bright)), (lambda f: np.where(f.Z < -8.95, -1, np.where(f.A > 2.4, 9.6, 8.6) - f.Y), *bright), (lambda f: np.where(f.Z > -8.9, f.Y - 12.3, -1 if mz else np.minimum(f.Y - 9.9, 0.8 - f.A)), *up), *s.get('face', ())]
    leg = s.get('leg') or [(lambda f: 5.2 - f.Y, *bright)]; tail = s.get('tail') or [(lambda f: 5.6 - f.y, dark, 0.04), (lambda f: f.z - 8.6, *up)]; ears = s.get('ears', dark)
    B = lambda n=0: felt(main, *body, seed=3 + n); H = lambda n=0: felt(main, *head, seed=23 + n); L = felt(main, *leg, seed=31); J = felt(main, *s.get('leg', ()), seed=31); T = felt(main, *tail, seed=41); E = felt(main, (lambda f: f.Y - 13.9, ears), seed=61); h = 'real_head'; black = flat('0c0a0e')
    # ---- the head
    r.c(h, H(), (0, 10.6, -6.9), (6.0, 5.8, 4.2)); r.c(h, H(1), (0, 13.6, -6.8), (4.6, 0.5, 3.4)); r.c(h, H(2), (0, 9.15, -10.5), (3.0, 2.1, 3.6)); r.c(h, H(3), (0, 10.4, -9.9), (2.0, 0.6, 2.4)); r.c(h, solid(NOSE, base=0.4), (0, 9.85, -12.35), (1.6, 1.1, 0.7))
    r.c(h, black, (0, 8.05, -10.4), (2.4, 0.3, 3.3))
    for q in (1, -1):
        r.c(h, H(5), (q * 3.0, 9.4, -6.0), (0.7, 3.4, 2.2)); eye(r, h, (q * 1.75, 11.15, -9.03), (1.5, 1.4), iris(s['eye'], side=q, white='e4e2dc', glow=s.get('glow', False)), H(7), q, lid=0.1, tilt=2, deep=0.3, brow=0.4)
        e = r.bone(f'ear{q}', h, (q * 1.95, 13.4, -6.3), (0, q * -8, q * 5)); r.c(e, E, (q * 1.95, 14.3, -6.3), (2.1, 2.0, 1.0)); r.c(e, E, (q * 2.05, 15.7, -6.3), (1.2, 1.0, 0.9)); r.c(e, solid(EARIN, base=0.5), (q * 1.95, 14.2, -6.82), (1.1, 1.7, 0.12))
        r.c(h, solid(FANG), (q * 1.1, 7.95, -11.8), (0.45, 0.7, 0.45))
    j = r.bone('jaw', h, (0, 8.1, -8.7)); r.c(j, H(11), (0, 7.55, -10.3), (2.5, 0.9, 3.2)); r.c(j, solid(GUM, base=0.62), (0, 8.02, -10.4), (1.5, 0.12, 2.4))
    # ---- mane, neck and trunk
    u = 'upper_body_'; r.c(u, B(), (0, 10.3, -2.2), (7.6, 6.8, 5.2)); r.c(u, B(1), (0, 13.85, -2.0), (5.4, 0.5, 4.2)); r.c(u, B(2), (0, 10.2, -5.4), (5.9, 5.8, 1.8)); r.c(u, B(3), (0, 8.3, -5.6), (3.8, 3.0, 2.2)); r.c(u, B(4), (0, 6.7, -2.4), (5.0, 0.7, 3.6))
    b = 'body_'; r.c(b, B(13), (0, 10.2, 4.2), (5.8, 5.6, 8.8)); r.c(b, B(14), (0, 13.1, 4.2), (3.6, 0.4, 7.2))
    # ---- the collar, which only its own picture shows
    n = r.tilt(u, BAND, (0, 10.2, -5.35), (0, 0, 0), (-3.35, -3.4, -0.55), (6.7, 6.8, 1.1), over='collar'); r.c(n, LEATHER, (0, 6.3, -6.1), (1.3, 1.4, 0.4), over='collar')
    for q, side in ((-1, 'right'), (1, 'left')):
        x = q * 1.6; g = f'{side}_front_leg'; r.c(g, L, (q * 1.75, 6.6, -4.0), (2.3, 4.0, 2.6)); r.c(g, L, (x, 2.9, -4.0), (1.9, 3.8, 1.9)); r.c(g, L, (x, 0.65, -4.35), (2.2, 1.3, 2.7))
        g = f'{side}_hind_leg'; x = q * 1.75; r.c(g, J, (q * 2.0, 7.2, 6.6), (2.3, 4.8, 3.6)); g = r.bone(f'{side}_shin', g, (x, 5.2, 6.1)); r.limb(g, L, (x, 5.4, 6.0), (x, 2.9, 7.7), 1.9, 2.1, over=0.2)
        g = r.bone(f'{side}_foot', g, (x, 2.9, 7.7)); r.c(g, L, (x, 1.95, 7.5), (1.7, 2.6, 1.7)); g = r.bone(f'{side}_paw', g, (x, 0.9, 7.3)); r.c(g, L, (x, 0.65, 6.75), (2.2, 1.3, 2.9))
    t = 'real_tail'; r.c(t, T, (0, 10.9, 8), (1.8, 2.6, 1.8)); r.c(t, T, (0, 8.4, 8), (2.6, 3.0, 2.6)); t2 = r.bone('tail2', t, (0, 7.2, 8), (-6, 0, 0)); r.c(t2, T, (0, 5.7, 8), (2.3, 2.8, 2.3)); r.c(t2, T, (0, 3.9, 8), (1.4, 1.2, 1.4))


def whelp(r, s):
    """the whelp of the game: a big round head, short legs, ears that stand by now"""
    main, light, dark = s['main'], s['light'], s['dark']; up = s.get('up', (dark, 0.04)); bright = (light, 0.1)
    body = s.get('pup') or [(lambda f: 4.1 - f.Y, *bright), (lambda f: f.Y - 6.3, *up)]; mz = s.get('muzzle')
    head = [(lambda f: np.where(f.Z < -7.06, 7 - f.Y, -1), *(mz or bright)), (lambda f: 5.0 - f.Y, *bright), (lambda f: np.where(f.Z > -7.1, f.Y - 8.2, -1), *up), *s.get('pupface', ())]
    B = lambda n=0: felt(main, *body, seed=3 + n); H = lambda n=0: felt(main, *head, seed=23 + n); L = felt(main, *(s.get('leg') and [(lambda f: 1.2 - f.Y, s['feet'])] or [(lambda f: 2.2 - f.Y, *bright)]), seed=31); E = felt(main, (lambda f: f.Y - 10.4, s.get('ears', dark)), seed=61); black = flat('0c0a0e'); h = 'head'
    r.c(h, H(), (0, 6.6, -4.5), (6.0, 5.0, 5.0)); r.c(h, H(1), (0, 9.25, -4.5), (4.6, 0.4, 3.8)); r.c(h, H(2), (0, 5.4, -7.9), (3.0, 1.9, 2.0)); r.c(h, solid(NOSE, base=0.4), (0, 6.1, -8.95), (1.4, 0.9, 0.5))
    for q in (1, -1):
        eye(r, h, (q * 1.75, 6.95, -7.03), (1.5, 1.6), iris(s['eye'], pupil='big', side=q, glow=s.get('glow', False)), H(7), q, deep=0.3)
        e = f'{"left" if q > 0 else "right"}_ear'; r.c(e, E, (q * 2.0, 10.1, -4.5), (2.0, 1.7, 1.0)); r.c(e, E, (q * 2.1, 11.2, -4.5), (1.1, 0.7, 0.9)); r.c(e, solid(EARIN, base=0.5), (q * 2.0, 10.0, -5.02), (1.0, 1.4, 0.12))
    j = r.bone('jaw', h, (0, 4.6, -6.9)); r.c(j, H(11), (0, 4.2, -7.7), (2.4, 0.6, 1.7)); r.c(j, solid(GUM, base=0.62), (0, 4.5, -7.7), (1.3, 0.1, 1.2))
    b = 'body'; r.c(b, B(), (0, 5.1, -1.9), (6.0, 4.2, 4.2)); r.c(b, B(1), (0, 5.0, 2.1), (5.4, 3.9, 4.0)); r.c(b, B(4), (0, 7.05, 0), (3.6, 0.4, 6.4)); r.c(b, B(2), (0, 4.6, -4.1), (3.8, 2.4, 0.8))
    n = r.tilt(b, BAND, (0, 5.0, -3.75), (0, 0, 0), (-3.3, -2.4, -0.45), (6.6, 4.8, 0.9), over='collar'); r.c(n, LEATHER, (0, 3.2, -4.7), (1.1, 1.1, 0.4), over='collar')
    for q, side in ((-1, 'right'), (1, 'left')):
        for g, z in ((f'{side}_hind_leg', 3), (f'{side}_front_leg', -3)): x = q * 1.6; r.c(g, L, (x, 2.3, z), (2.0, 2.6, 2.0)); r.c(g, L, (x, 0.6, z - 0.3), (2.2, 1.2, 2.6))
    # the tail of a whelp hangs from a bone that the game turns upside down
    t = 'tail_r1'; T = felt(main, (lambda f: f.y - 9.9, dark), seed=41); r.c(t, T, (0, 6.6, 3), (1.6, 2.4, 1.6)); r.c(t, T, (0, 8.9, 3), (2.2, 2.8, 2.2)); r.c(t, T, (0, 10.7, 3), (1.3, 1.0, 1.3))


AMBER = '6a3a08 b87414 e8a828 f8d868'; SOFT = '3a2010 6a3e1c 9a6230 c08a50'; RAGE = '8a0c08 d82414 ff5a2a ffb060'; LEATHER = solid(ramp('8c8c8c b8b8b8 dcdcdc ffffff'), base=0.8, ao=0.3); BAND = ring(ramp('5a5a5a 8c8c8c b8b8b8 dcdcdc ffffff'), base=0.55)
R = ramp; WHITE = R('5c6070 9aa0ae ccd0d8 e8eaee f8f9fa ffffff')


def _spots(size, much, seed):
    """patches that lie anywhere, the same on every part of the body"""
    return lambda f: (noise(f.W, size, seed) - much) * 9


FOOT = lambda c, y=2.3: [(lambda f: y - f.Y, c)]
CD = R('140e0e 251a1a 3a2a2a 543e3c 74584f'); SD = R('120e0c 221a16 382c24 524236 70604e'); BLUE = R('0c0c12 171720 252530 383846 52525f'); GR = R('4a4a50 7c7c82 a8a8ac cfcfd2 ececee ffffff')

BREEDS = {
    '': dict(main=R('56545a 807d82 a5a1a3 c2bebd dad6d3 f0edea'), light=R('66605c 968e88 c2bab2 ddd6ce eeeae4 fcfaf6'), dark=R('46444a 6a676c 8c888b aaa6a7 c8c4c4'), up=(R('46444a 6a676c 8c888b aaa6a7 c8c4c4'), 0.08)),
    'ashen': dict(main=R('24242e 3f3e4a 5d5c68 7f7e88 a2a1a9 c8c6cc'), light=R('5c645e 8c9690 b8c1bb d8dfd9 ecf1ed fcfefc'), dark=R('1a1a22 2d2c36 454450 62616c 85848e')),
    'black': dict(main=R('0a0a0e 15151b 22222a 32323c 45454f 62626c'), light=R('121217 1f1f26 2d2d36 3e3e48 54545f 70707a'), dark=R('060608 0e0e12 18181e 25252d 383842')),
    'chestnut': dict(main=R('34241f 5a4038 806056 a07e70 c09e8e dec2b2'), light=R('5c463c 8a6c5e b4937f d2b4a0 e8d2c2 f8ece2'), dark=R('2a1c18 46322c 664a42 866658 a88674'), muzzle=(CD, 0), leg=FOOT(CD), feet=CD),
    'rusty': dict(main=R('30120a 5a2614 84401e a85c2a cc8040 e8aa6c'), light=R('5e4a40 93786a c4a692 e0c8b4 f2e4d6 fefaf4'), dark=R('1c0c08 341812 4e281c 6c3c28 905840'), leg=[(lambda f: 1.6 - f.Y, R('5e4a40 93786a c4a692 e0c8b4 f2e4d6 fefaf4'), 0.1), (lambda f: f.Y - 5.0, R('1c0c08 341812 4e281c 6c3c28 905840'))], feet=R('5e4a40 93786a c4a692 e0c8b4 f2e4d6 fefaf4')),
    'snowy': dict(main=R('767c7c a0a7a6 c4cac8 dde1df eef1ef ffffff'), light=R('80878a acb4b4 d0d7d5 e8ecea f6f8f7 ffffff'), dark=R('5a5e6a 80848e a2a6ae c0c4c9 dadde0'), up=(R('6e7476 989e9e bcc2c0 d6dad8 eaedeb'), 0.06), leg=FOOT(R('5a5e6a 80848e a2a6ae c0c4c9 dadde0'), 1.3), feet=R('5a5e6a 80848e a2a6ae c0c4c9 dadde0')),
    'spotted': dict(main=R('3c1e0a 703a10 a05a1a c47a2c e0a052 f4c88c'), light=GR, dark=BLUE, muzzle=(BLUE, 0), up=(BLUE, 0), leg=FOOT(GR, 1.4), feet=GR, face=[(lambda f: np.where(f.Z < -8.9, -1, 0.6 - f.X) * 1.0, BLUE)], pupface=[(lambda f: 0.6 - f.X, BLUE)],
                    body=[(_spots(3.2, 0.44, 5), BLUE), (_spots(2.6, 0.66, 9), GR, 0)], pup=[(_spots(2.4, 0.44, 5), BLUE), (_spots(2.0, 0.66, 9), GR, 0)]),
    'striped': dict(main=R('38301e 5e5236 86764e a8966a c8b88c e6dab8'), light=R('5c5238 8c8058 b8aa7e d6caa2 ece4c6 fcf8e8'), dark=SD, muzzle=(SD, 0), up=(R('2c2416 4a3e28 6c5e3e 8c7c56 ae9e76'), 0), leg=FOOT(SD), feet=SD,
                    body=[(lambda f: 7.9 - f.Y, R('5c5238 8c8058 b8aa7e d6caa2 ece4c6 fcf8e8'), 0.06), (lambda f: np.where(np.floor(f.Z / 1.5) % 2 > 0, f.Y - 9.6 - 1.4 * (np.floor(f.Z / 1.5) % 4 > 1), -1), SD)], pup=[(lambda f: np.where(np.floor(f.Z / 1.0) % 2 > 0, f.Y - 5.3, -1), SD)]),
    'woods': dict(main=R('2a1a10 46301c 6a4628 8a5e38 a87a4e c69a6c'), light=R('665a4c 8c8070 b2a898 d0c8bc e8e2da fbf8f2'), dark=R('120e0a 1e180f 2c2416 3c3220 52462e'))}


def skins(baby=False):
    out = {}; b = '_baby' if baby else ''
    for n, s in BREEDS.items():
        for mood, e in (('', AMBER), ('_tame', SOFT), ('_angry', RAGE)): out[f'wolf{"_" + n if n else ""}{mood}{b}'] = dict(s, eye=e, glow=mood == '_angry')
    out[f'wolf_collar{b}'] = dict(BREEDS[''], eye=SOFT, wear='collar'); return out


ALL = [lambda **k: family('wolf', 'wolf#main', wolf, skins(), **k), lambda **k: family('wolf_baby', 'wolf_baby#main', whelp, skins(True), **k)]
if __name__ == '__main__': [write(a()) for a in ALL]
