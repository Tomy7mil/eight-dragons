"""Those that the wind carries: the breeze, and the allay."""
from nether_kit import *
from skeletons import ramp

STORM = ramp('141232 2a2a66 4a52a0 7a8cd0 b2c6f0 e8f4ff'); PEARL = ramp('4a4a72 7c80ac b0b8dc dce6f8 ffffff'); AETHER = ramp('8a6a18 e0b83a ffe888 fffbdc'); BRONZE_ = ramp('1c1430 3a2a5a 64508c 9a86bc d0c4e4'); ROD = ramp('1a2a5c 3a62ac 74a8e8 bce4ff ffffff')
ALLAY = ramp('06345a 0a6498 10a0d4 38d0f4 92f0ff ecffff'); ALLAY2 = ramp('0c2a6a 1c4ca0 3a7cd0 7ab4f0 c8e8ff'); GLINT = ramp('1a9cc4 7ae8fc d8ffff ffffff')


def breeze():
    """a small old storm behind a mask of tarnished silver: brows of bronze, a mouth that blows, and three rods that ring when it laughs"""
    r = Fine('breeze', 4); b = r.bone('body', None, (0, 24, 0)); h = r.bone('head', b, (0, 20, 0)); y = 24; cloud = skin(STORM, 951, 0.56, rough=0.3); pale = skin(STORM, 952, 0.78, rough=0.2); mask = metal(PEARL, 953, 0.56, worn=0.24, scratch=0.05); horn_ = metal(BRONZE_, 954, 0.6, scratch=0.05); void = plain('0a0a20'); lit = ember(AETHER, base=0.7)
    def dim(f): rgb, a, _ = tone(f, 0.55 + 0 * f.u, ramp('6a5418 b8942c e8cc6a')); return rgb, a, (lit(f)[0], a)
    r.c(h, cloud, (0, y + 0.2, 0.4), (7.0, 7.4, 6.8)); r.c(h, cloud, (0, y + 3.9, 0.5), (5.2, 0.8, 5.0))
    # the mask: forehead, cheeks, a nose ridge; what blows out of the mouth keeps it open
    r.c(h, mask, (0, y + 2.9, -3.2), (7.6, 2.4, 1.4)); r.c(h, mask, (0, y - 0.2, -3.7), (1.2, 4.2, 1.0)); r.c(h, void, (0, y + 0.7, -3.1), (6.8, 2.2, 0.6)); r.c(h, mask, (0, y - 3.4, -2.8), (4.6, 1.2, 1.8)); r.c(h, void, (0, y - 1.8, -3.0), (5.4, 1.9, 0.6)); r.tilt(h, mask, (0, y + 3.6, -3.8), (0, 0, 45), (-0.8, -0.8, -0.4), (1.6, 1.6, 0.8))
    for s in (1, -1):
        r.c(h, dim, (s * 1.95, y + 0.65, -3.4), (1.9, 1.1, 0.4), tag='eyes'); r.tilt(h, horn_, (s * 0.3, y + 1.6, -3.9), (10, s * -4, s * -15), (0 if s > 0 else -5.6, -0.55, -0.6), (5.6, 1.2, 1.4), name=f'brow{s}'); r.tilt(f'brow{s}', horn_, (s * 5.7, y + 1.6, -3.9), (0, s * 24, s * -22), (0 if s > 0 else -2.6, -0.4, -0.45), (2.6, 0.85, 1.0)); r.tilt(h, mask, (s * 2.9, y - 1.2, -3.3), (0, s * -8, s * 10), (-1.0, -1.7, -0.7), (2.0, 3.2, 1.5)); r.c(h, mask, (s * 3.6, y + 0.6, -1.4), (0.8, 5.4, 2.6)); r.c(h, horn_, (s * 3.9, y + 0.4, 0.9), (0.6, 2.0, 2.0))
        # wisps that stream from its head
        for i, (yy, L, a, c) in enumerate(((3.0, 5.4, -22, 18), (0.4, 4.4, 4, 24), (-2.0, 3.4, 22, 20))):
            k = r.tilt(h, pale if i % 2 else cloud, (s * 2.8, y + yy, 3.0), (a, s * c, 0), (-0.9, -0.8, -0.4), (1.8, 1.6, L * 0.5)); k = r.tilt(k, pale, (s * 2.8, y + yy, 3.0 + L * 0.46), (a * 0.5 - 12, s * -14, 0), (-0.65, -0.55, -0.2), (1.3, 1.1, L * 0.45)); r.tilt(k, pale, (s * 2.8, y + yy, 3.0 + L * 0.86), (-16, s * -16, 0), (-0.35, -0.3, -0.2), (0.7, 0.6, L * 0.4))
    r.tilt(h, cloud, (0, y + 3.4, 2.4), (-34, 0, 0), (-1.4, -0.9, 0), (2.8, 1.8, 3.4), name='plume'); r.tilt('plume', pale, (0, y + 3.4, 5.6), (30, 0, 0), (-0.9, -0.6, 0), (1.8, 1.2, 2.8))
    # inside: a knot of storm with a yellow spark
    e = r.bone('eyes', h, (0, 20, 0)); k = r.bone('knot', b, (0, 12, 0)); [r.tilt(k, cloud if i % 2 else pale, (0, 15.4 - 2.6 * i, 0), (0, 32 * i, 6 * (-1) ** i), (-w / 2, -1.5, -w / 2), (w, 3.0, w)) for i, w in enumerate((3.0, 4.0, 3.2, 2.2, 1.2))]; r.c(k, ember(AETHER, base=0.75), (0, 13.0, -2.0), (1.2, 1.2, 1.2), tag='heart')
    R = r.bone('rods', b, (0, 16, 0))
    def shaft(f): g = grown(f); rgb, a, _ = tone(f, 0.38 + 0.45 * g + 0.12 * (noise(f.p, (0.9, 2, 0.9), 955) - 0.5), ROD); return rgb, a, None
    for n, p, t in (('rod_1', (2.6, 19, 1.5), (-157.5, -60, 180)), ('rod_2', (-2.6, 19, 1.5), (-157.5, 60, 180)), ('rod_3', (0, 19, -3), (22.5, 0, 0))):
        q = r.bone(n, R, p, t); x, yy, z = p; r.box(q, shaft, (x - 0.75, yy - 7.6, z - 0.75), (1.5, 7.4, 1.5)); r.c(q, horn_, (x, yy - 0.6, z), (2.5, 1.2, 2.5)); r.c(q, horn_, (x, yy - 4.0, z), (2.1, 0.8, 2.1)); r.c(q, horn_, (x, yy - 7.2, z), (2.5, 1.0, 2.5)); r.tilt(q, mask, (x, yy, z), (0, 45, 0), (-0.8, -0.2, -0.8), (1.6, 1.3, 1.6)); r.tilt(q, mask, (x, yy - 7.6, z), (0, 45, 0), (-0.8, -1.6, -0.8), (1.6, 1.7, 1.6)); r.c(q, mask, (x, yy - 9.4, z), (0.8, 0.9, 0.8))
    w = r.bone('wind_body', None, (0, 24, 0)); w = r.bone('wind_bottom', w, (0, 0, 0)); w = r.bone('wind_mid', w, (0, 7, 0)); r.bone('wind_top', w, (0, 13, 0))
    return r


def allay():
    """a drop of music with hands: a lantern of a head, a coat with tails of light, wings of dew"""
    r = Fine('allay', 6); blue = skin(ALLAY, 971, 0.62, rough=0.16, ao=0.05); soft = skin(ALLAY, 972, 0.82, rough=0.1, ao=0.03); deep = skin(ALLAY2, 973, 0.46, rough=0.14); gem = ember(GLINT, seed=974, base=0.6, much=0.4); eye = ember(ramp('bff8ff ffffff ffffff'), base=0.8, much=0.1); g = r.bone('root', None, (0, 0.5, 0)); h = r.bone('head', g, (0, 4.49, 0)); y = 4.49
    r.c(h, blue, (0, y + 2.45, 0), (5.0, 4.0, 4.6)); r.c(h, blue, (0, y + 2.4, 0), (4.3, 4.9, 4.1)); r.c(h, blue, (0, y + 2.4, 0), (4.5, 3.9, 5.0)); r.c(h, soft, (0, y + 4.85, 0), (2.8, 0.4, 2.6)); r.c(h, soft, (0, y + 3.95, -2.35), (3.4, 0.8, 0.4))
    for s, side in ((-1, 'right'), (1, 'left')):
        r.c(h, plain('0a3c58'), (s * 1.15, y + 2.1, -2.5), (1.15, 1.75, 0.3)); r.c(h, eye, (s * 1.15, y + 2.1, -2.6), (0.85, 1.45, 0.3), tag='eyes'); r.c(h, soft, (s * 1.95, y + 1.0, -2.42), (0.8, 0.45, 0.3)); r.tilt(h, soft, (s * 1.2, y + 3.4, -2.55), (0, 0, s * 14), (-0.55, -0.14, -0.15), (1.1, 0.28, 0.3))
        # two leaves of light instead of ears, and a tuft that never lies down
        e = r.tilt(h, blue, (s * 2.3, y + 2.6, 0.4), (0, s * 26, s * -20), (0 if s > 0 else -1.7, -0.55, -0.35), (1.7, 1.1, 0.7), name=f'{side}_ear'); r.tilt(e, soft, (s * 3.85, y + 2.6, 0.4), (0, 0, s * -18), (0 if s > 0 else -1.2, -0.3, -0.22), (1.2, 0.6, 0.44))
    r.tilt(h, blue, (0, y + 4.8, 0.2), (-24, 0, 6), (-0.5, -0.2, -0.5), (1.0, 1.4, 1.0), name='tuft'); r.tilt('tuft', soft, (0, y + 6.0, 0.2), (-46, 0, 4), (-0.32, -0.1, -0.32), (0.64, 1.3, 0.64), name='tuft1'); r.tilt('tuft1', gem, (0, y + 7.1, 0.2), (0, 45, 0), (-0.35, 0, -0.35), (0.7, 0.7, 0.7))
    [r.tilt(h, plain('0a3c58'), (s * 0.0, y + 0.85, -2.5), (0, 0, s * -18), (0 if s > 0 else -0.6, -0.12, -0.12), (0.6, 0.24, 0.24)) for s in (1, -1)]
    b = r.bone('body', g, (0, 4.5, 0)); r.c(b, blue, (0, 3.5, 0), (2.9, 2.0, 1.9)); r.c(b, soft, (0, 4.35, 0), (3.3, 0.6, 2.3)); r.c(b, deep, (0, 2.2, 0), (2.5, 1.0, 1.7)); r.tilt(b, gem, (0, 3.4, -1.0), (0, 0, 45), (-0.4, -0.4, -0.2), (0.8, 0.8, 0.4), tag='heart')
    # its coat ends in tails that swim behind it
    for i, (x, z, w, L, a, t) in enumerate(((0, -0.4, 1.5, 2.4, 8, 0), (-0.9, 0.2, 1.2, 2.8, 16, -8), (0.9, 0.2, 1.2, 2.6, 16, 8), (0, 0.7, 1.4, 3.2, 26, 0))):
        def m(f, top=2.2): k = np.clip((top - f.y) / 5, 0, 1); rgb, al, _ = tone(f, 0.42 + 0.5 * k + 0.1 * (noise(f.p, 1.2, 975) - 0.5), ALLAY2, ao=0.03); return rgb, al, None
        k = r.tilt(b, m, (x, 2.2, z), (a, 0, t), (-w / 2, -L * 0.55, -0.35), (w, L * 0.6, 0.7), name=f'tail{i}'); r.tilt(k, m, (x, 2.2 - L * 0.5, z), (a * 0.8, 0, t * 0.6), (-w * 0.32, -L * 0.5, -0.24), (w * 0.64, L * 0.55, 0.48), name=f'tail{i}b')
    for s, side in ((-1, 'right'), (1, 'left')):
        A = r.bone(f'{side}_arm', b, (s * 1.75, 4.0, 0)); x = s * 2.0; r.c(A, soft, (x, 3.9, 0), (1.2, 1.0, 1.4)); r.c(A, blue, (x, 2.7, 0), (0.9, 1.7, 1.1)); r.c(A, deep, (x, 1.9, 0), (1.15, 0.5, 1.35)); r.c(A, soft, (x, 1.2, 0), (0.9, 0.9, 1.1)); r.c(A, soft, (x - s * 0.35, 1.3, -0.65), (0.4, 0.6, 0.5))
        W = r.bone(f'{side}_wing', b, (s * 0.5, 4.5, 0.6))
        def dew(f): d = np.clip((f.z - 0.6) / 7, 0, 1); v = np.abs(f.t - 0.5) < 0.09; v = v | ((np.abs(((f.z * 0.55) % 1) - 0.5) < 0.06) & (f.t > 0.2) & (f.t < 0.8)); rgb = tone(f, 0.45 + 0.4 * d + 0.18 * v, GLINT, ao=0)[0]; return rgb, np.full(d.shape, 150.0) + 60 * v, (rgb, np.full(d.shape, 90.0) + 90 * v)
        for a, L, w in ((20, 7.4, 2.4), (-22, 5.4, 1.8)): k = r.tilt(W, dew, (s * 0.5, 3.6, 0.6), (a, 0, 0), (-0.08, -w / 2, 0), (0.16, w, L * 0.7)); r.tilt(k, dew, (s * 0.5, 3.6, 0.6 + L * 0.66), (0, 0, 0), (-0.06, -w * 0.3, 0), (0.12, w * 0.6, L * 0.32))
    return r


class Wind(Fine):
    """a picture that slides sideways: every box has lines of the picture for itself, and what is painted there closes in itself"""
    def pack(self):
        y = 0
        for b in self.boxes: b['uv'] = (0, y); y += b['size'][1] + b['size'][2]
        self.tex = (128, 128); assert y <= 128, y

    def paint(self):
        self.pack(); k = self.fine; W, H = 128 * k, 128 * k; self._k = k; img = np.zeros((H, W, 4)); turn = np.arange(W) / W * math.tau; c = ramp('4a58a8 8ea6e4 d4e4fc ffffff')
        for n, b in enumerate(self.boxes):
            w, h, d = b['size']; top = (b['uv'][1] + d) * k; rows = h * k
            for j in range(rows):
                # streaks: they thin out and swell again on their way round
                p = np.stack([np.cos(turn) * 9 + 40 * n, 0 * turn + j / k * 2.1, np.sin(turn) * 9], -1); s = noise(p, (3.2, 1.0, 3.2), 961 + n); thin = noise(p, (7, 0.7, 7), 971 + n); on = s > 0.56 - 0.1 * b['opt']['dense']; t = np.clip((s - 0.45) * 2.4 + 0.25 * (thin - 0.5), 0, 0.99) * 3; i = np.floor(t).astype(int).clip(0, 2); f = np.clip(t - i, 0, 1)[:, None]
                img[top + j, :, :3] = c[i] * (1 - f) + c[i + 1] * f; img[top + j, :, 3] = np.where(on, 90 + 130 * np.clip((s - 0.5) * 3, 0, 1), 0)
        self.img, self.glow = img, np.zeros(img.shape); return self.img, self.glow


def breeze_wind():
    """the storm that it sits in: a funnel of streaks, close below and wide above"""
    r = Wind('breeze_wind', 3); no = plain(VOID); b = r.bone('body', None, (0, 24, 0)); h = r.bone('head', b, (0, 20, 0)); r.bone('eyes', h, (0, 20, 0)); R = r.bone('rods', b, (0, 16, 0)); r.bone('rod_1', R, (2.6, 19, 1.5), (-157.5, -60, 180)); r.bone('rod_2', R, (-2.6, 19, 1.5), (-157.5, 60, 180)); r.bone('rod_3', R, (0, 19, -3), (22.5, 0, 0))
    w = r.bone('wind_body', None, (0, 24, 0)); a = r.bone('wind_bottom', w, (0, 0, 0)); m = r.bone('wind_mid', a, (0, 7, 0)); t = r.bone('wind_top', m, (0, 13, 0))
    for bone, y, s, h_, turn, dense in ((a, 0, 3, 4, 0, 1.4), (a, 3, 5, 5, 30, 1.0), (m, 7, 8, 4, 10, 0.9), (m, 10, 11, 4, 38, 0.5), (t, 13, 14, 4, 5, 0.3), (t, 16, 17, 5, 28, 0.0)): r.tilt(bone, no, (0, y, 0), (0, turn, 0), (-s / 2, 0, -s / 2), (s, h_, s), dense=dense)
    return r


ALL = dict(breeze=breeze, allay=allay, breeze_wind=breeze_wind); TAGS = dict(breeze=('eyes', 'heart'), allay=('eyes', 'heart'))
if __name__ == '__main__': run(ALL, sys.argv[1:], TAGS)
