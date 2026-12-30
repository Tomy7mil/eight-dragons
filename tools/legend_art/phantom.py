"""The phantom: what comes to those who do not sleep. A skate of the night sky: a mask of bone with far too many teeth, wings of torn dusk, and ribs, because one mostly sees it from below."""
from night import *

DUSK = ramp('080d22 121d44 21346e 3a549c 6684c4 a4bae6'); MEMBRANE = ramp('0a1030 162354 26397e 4058a8 6c86cc'); PALE_ = ramp('28304a 56628a 8c9abc bcc8dc e2e9f0 fbfdff'); GHOST = ramp('0a4a20 1ca848 5cf47e c6ffd0 f8fff8')


def web(colours, seed, x0, z0, sign, fingers=None, edge=None, sag=2.2, torn=1.2, base=0.42):
    """skin between fingers. fingers: [(angle from the arm to the back, length)]; or edge: the depth at the two ends of a straight piece (near, far, width)"""
    def m(f):
        a, b = (f.x - x0) * sign, f.z - z0; r = np.hypot(a, b); q = np.stack([a, 0 * a, b], -1)
        if fingers:
            ang = np.degrees(np.arctan2(b, a)); A = np.array([k[0] for k in fingers], float); L = np.array([k[1] for k in fingers], float); o = np.argsort(A); A, L = A[o], L[o]; i = np.clip(np.searchsorted(A, ang) - 1, 0, len(A) - 2); u = np.clip((ang - A[i]) / (A[i + 1] - A[i]), 0, 1); R = L[i] * (1 - u) + L[i + 1] * u - sag * 4 * u * (1 - u); d = R - r; near = np.minimum(u, 1 - u) * (A[i + 1] - A[i]) / 57.3 * r; ok = (ang >= A[0] - 2) & (ang <= A[-1] + 1); s = ang * 0.12
        else: n0, n1, w = edge; u = np.clip(a / w, 0, 1); d = n0 * (1 - u) + n1 * u - sag * 4 * u * (1 - u) - b; near = 1.5 + 0 * a; ok = a > -3.5; s = a * 0.5
        rag = torn * noise(np.stack([s * 6, 0 * s, 0 * s], -1), 0.8, seed) ** 1.5; t = base + 0.2 * smooth(1.6, 0, near) - 0.12 * smooth(0, 3, near) + 0.12 * (noise(q, 3, seed + 1) - 0.5) - 0.2 * smooth(2.6, 0, d - rag); t = t + 0.13 * (np.abs(noise(q, 2.6, seed + 2) - 0.5) < 0.035)
        hole = (noise(q, 1.7, seed + 3) > 0.79) & (d < 5) & (near > 0.6); rgb, _, _ = tone(f, t, colours, 16, ao=0); return rgb, np.where(ok & (d > rag) & ~hole, 255.0, 0), None
    return m


def leafy(colours, seed, x0, z0, length, width):
    """the end of the tail: a pointed leaf of skin"""
    def m(f):
        a, b = np.abs(f.x - x0), (f.z - z0) / length; w = width * np.sin(np.clip(b, 0, 1) ** 0.6 * math.pi) * (0.85 + 0.3 * noise(np.stack([b * length, np.sign(f.x - x0), 0 * a], -1), 0.7, seed)); t = 0.5 - 0.22 * (a > w - 0.6) + 0.1 * ((b * 6 - a * 0.5) % 1 < 0.2); rgb, _, _ = tone(f, t, colours, ao=0); return rgb, np.where((a < w) & (b > 0) & (b < 1), 255.0, 0), None
    return m


def phantom():
    r = Fine('phantom', 4); hide_ = skin(DUSK, 3, base=0.5, soft=0.14); deep = skin(DUSK, 5, base=0.22); bone = charred(PALE_, seed=7, base=0.6, rough=0.18); needle = skin(PALE_, 9, base=0.85); eye = ember(GHOST, scale=0.9, base=0.66, much=0.4); X = -0.5; b = 'body'
    r.bone(b, None, (0, 24, 0), (-5.73, 0, 0))
    # ---- back: hide over a row of thorns; belly: a cage of ribs
    r.c(b, hide_, (X, 25.3, -3.5), (5.2, 1.6, 9.4)); r.c(b, hide_, (X, 26.0, -4.0), (3.2, 1.0, 7.6)); r.c(b, deep, (X, 24.2, -3.6), (3.6, 1.8, 8.2)); r.c(b, bone, (X, 22.9, -3.4), (0.9, 0.7, 7.6))
    for i, z in enumerate((-7.0, -5.2, -3.4, -1.6)):
        for s in (1, -1): q = r.tilt(b, bone, (X + s * 0.3, 23.0, z), (0, s * -10, s * -24), (0 if s > 0 else -2.6 + 0.2 * i, -0.33, -0.4), (2.6 - 0.2 * i, 0.66, 0.8)); r.tilt(q, bone, (X + s * (2.7 - 0.2 * i), 23.0, z), (0, 0, s * -58), (0 if s > 0 else -1.5, -0.3, -0.36), (1.5, 0.6, 0.72))
    for i, (z, L) in enumerate(((-6.6, 1.5), (-4.6, 1.9), (-2.6, 1.7), (-0.6, 1.3))): r.tilt(b, bone, (X, 26.3, z), (52, 0, 0), (-0.32, -0.3, -0.35), (0.64, L, 0.7))
    # ---- head: a mask, eyes that have no lids, a jaw that never closes
    h = 'head'; r.bone(h, b, (0, 23, -7), (11.46, 0, 0)); r.c(h, bone, (X, 24.4, -9.2), (6.4, 2.4, 4.6)); r.c(h, bone, (X, 25.7, -8.8), (4.6, 0.6, 3.8)); r.c(h, bone, (X, 23.9, -12.0), (4.2, 1.5, 2.6)); r.c(h, bone, (X, 24.7, -12.3), (2.0, 0.5, 2.4)); r.c(h, deep, (X, 23.0, -9.6), (4.6, 1.2, 5.6)); r.c(h, void, (X, 23.0, -12.0), (3.4, 0.6, 2.2))
    for s in (1, -1):
        r.tilt(h, bone, (X + s * 0.6, 25.5, -11.2), (10, s * -14, s * -12), (0 if s > 0 else -3.4, -0.4, -0.7), (3.4, 0.9, 1.6)); r.c(h, void, (X + s * 2.25, 24.55, -11.35), (1.9, 1.5, 0.5)); r.c(h, void, (X + s * 3.2, 24.55, -10.4), (0.4, 1.5, 1.9)); r.c(h, eye, (X + s * 2.35, 24.55, -11.55), (1.2, 0.95, 0.5), tag='eyes'); r.c(h, eye, (X + s * 3.35, 24.55, -10.7), (0.4, 0.9, 1.1), tag='eyes')
        r.box(h, void, (X + s * 0.6 - 0.25, 24.0, -13.4), (0.5, 0.45, 0.4)); [r.box(h, needle, (X + s * x - 0.2, 23.3 - L, z), (0.4, L, 0.4)) for x, z, L in ((0.4, -13.2, 0.9), (1.2, -13.2, 1.5), (1.9, -12.6, 1.1), (1.95, -11.7, 1.4), (1.95, -10.9, 0.8))]
        r.tilt(h, hide_, (X + s * 3.0, 24.9, -7.6), (0, s * 34, s * 10), (0 if s > 0 else -3.4, -0.3, -0.7), (3.4, 0.6, 1.4)); r.tilt(h, cloth(MEMBRANE, 20 + s, base=0.6), (X + s * 3.0, 24.9, -7.4), (0, s * 34, s * 10), (0 if s > 0 else -3.0, 0, 0), (3.0, 0, 2.2))
    j = r.bone('jaw', h, (X, 23.0, -7.6), (20, 0, 0)); r.c(j, bone, (X, 22.3, -10.2), (3.8, 0.8, 5.6)); r.c(j, bone, (X, 22.2, -12.8), (2.4, 0.8, 0.8)); [r.c(j, bone, (X + s * 1.9, 22.8, -8.2), (0.7, 1.2, 1.6)) for s in (1, -1)]; [r.box(j, needle, (X + x - 0.2, 22.6, z), (0.4, L, 0.4)) for x, z, L in ((-0.9, -13.0, 1.3), (0.9, -13.0, 1.3), (0, -13.1, 0.7), (-1.7, -12.0, 0.9), (1.7, -12.0, 0.9), (-1.7, -10.8, 1.2), (1.7, -10.8, 1.2))]
    # ---- wings: an arm along the front, fingers, and a skin that the wind has torn
    for s, side, x0 in ((1, 'left', 2.0), (-1, 'right', -3.0)):
        w, t = f'{side}_wing_base', f'{side}_wing_tip'; x1 = x0 + s * 6; r.bone(w, b, (x0, 26, -8), (0, 0, s * 5.73)); r.bone(t, w, (x1, 26, -8), (0, 0, s * 5.73)); F = (92, 66, 42, 20); LEN = (11.8, 12.4, 13.4, 15.0)
        r.c(w, hide_, (x0 + s * 2.6, 25.3, -7.2), (6.4, 1.7, 2.0)); r.c(w, bone, (x0 + s * 6.0, 25.3, -7.4), (1.7, 1.5, 1.9)); r.box(w, web(MEMBRANE, 31, x0, -7.2, s, edge=(8.0, 11.4, 6.0), sag=1.0), (x0 - 1 if s > 0 else x0 - 6, 25.2, -7.0), (7, 0, 12)); r.tilt(w, bone, (x0 + s * 6.0, 25.6, -8.2), (18, s * -20, 0), (-0.35, -0.35, -2.4), (0.7, 0.7, 2.6))
        r.box(t, web(MEMBRANE, 33, x1 + s * 0.4, -7.2, s, fingers=list(zip(F + (0,), LEN + (17.4,)))), (x1 - 1 if s > 0 else x1 - 17, 25.45, -7.4), (18, 0, 13))
        r.c(t, hide_, (x1 + s * 3.2, 25.5, -7.5), (6.6, 1.1, 1.3)); r.c(t, bone, (x1 + s * 9.6, 25.5, -7.4), (7.0, 0.7, 0.8)); r.c(t, bone, (x1 + s * 6.4, 25.5, -7.5), (1.1, 1.2, 1.4)); r.tilt(t, bone, (x1 + s * 13.0, 25.5, -7.4), (0, s * -16, 0), (0 if s > 0 else -4.0, -0.25, -0.3), (4.0, 0.5, 0.6))
        for a, L in zip(F, LEN): r.tilt(t, bone, (x1 + s * 0.4, 25.5, -7.2), (0, -a if s > 0 else a, 0), (0 if s > 0 else -L, -0.26, -0.26), (L, 0.52, 0.52))
    # ---- a tail of bare bones that ends in a leaf
    q = 'tail_base'; r.bone(q, b, (0, 26, 1)); r.c(q, hide_, (X, 25.0, 1.8), (3.0, 1.6, 2.4))
    for i in range(4): k = 1 - 0.12 * i; r.c(q, bone, (X, 25.0, 3.0 + i * 1.25), (1.5 * k, 1.1 * k, 0.95)); r.tilt(q, bone, (X, 25.4, 3.0 + i * 1.25), (40, 0, 0), (-0.22, 0, -0.25), (0.44, 1.2, 0.5)); r.c(q, bone, (X, 25.0, 3.1 + i * 1.25), (3.2 - 0.6 * i, 0.4, 0.5))
    q2 = 'tail_tip'; r.bone(q2, q, (0, 25.5, 7))
    for i in range(5): k = 0.9 - 0.1 * i; r.c(q2, bone, (X, 25.0, 7.9 + i * 1.2), (1.2 * k, 0.9 * k, 0.9))
    r.box(q2, leafy(MEMBRANE, 37, X, 9.0, 9.0, 3.2), (X - 4, 25.0, 9.0), (8, 0, 9)); [r.tilt(q2, bone, (X, 25.0, 10.6 + i * 1.6), (0, s * 52, 0), (-0.18, -0.2, 0), (0.36, 0.4, 2.6 - 0.5 * i)) for s in (1, -1) for i in range(3)]
    return r


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] != '-': contact([(phantom(), dict(center=(0, 24, 0), zoom=8, yaw=30, pitch=-24, back=200, bpitch=-40, face=(27, (0, 24, -9)), fyaw=24)), (phantom(), dict(center=(0, 24, 0), zoom=8, yaw=20, pitch=34, back=0, bpitch=0, face=(20, (0, 24, -6)), fyaw=84))], sys.argv[1], size=(400, 300))
    else: store(phantom())
