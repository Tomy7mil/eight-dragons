"""Blocks of the halls of the North, 32 x 32: rune stone in all its cuts, carved beams, shingles."""
import sys
from scipy import ndimage as nd
from blocks import *
import blocks as _b

SLATE = ramp('14181e 232930 343c45 4a545e 65707a 87929a b0b9bc'); TIMBER = ramp('1e120a 382213 57371f 7a5232 9c7048 be9668'); PINE = ramp('241a14 40302a 5e4a3e 7e6656 a08a74'); RUST = ramp('5a2018 8a3626 b85a3c dc8c62')


def main():
    global N
    family('runestone', SLATE, 811, 0.46, vein=0.14); I_, J_ = I, J
    # bricks are long and low, as one breaks slate
    t, v = body(851, 0.47, 0.1, 0.14); r = np.random.default_rng(8); y = 0
    for h in (7, 9, 7, 9):
        x = r.integers(-9, 0)
        while x < N:
            w = r.integers(9, 17); a, b = max(0, x), min(N, x + w); t[y:y + h, a:b] += r.uniform(-0.08, 0.08); t[y, a:b] += 0.12; t[y + h - 1, a:b] -= 0.3; t[y:y + h, b - 1] -= 0.26 if b < N or True else 0; x += w
        y += h
    save('runestone_bricks', shade(t - v, SLATE)); save('cracked_runestone_bricks', shade(crack(t.copy(), 31, 4) - v, SLATE))
    for k, share in enumerate((0.40, 0.24, 0.32)): save('mossy_runestone_bricks' + (f'_{k}' if k else ''), grow(shade(t - v, SLATE), 871 + k * 7, share))
    # floor: flagstones of different size
    t, v = body(891, 0.46, 0.08, 0.12); r = np.random.default_rng(5)
    for x0, y0, x1, y1 in ((0, 0, 18, 13), (18, 0, 32, 20), (0, 13, 10, 32), (10, 13, 18, 24), (10, 24, 24, 32), (18, 20, 32, 24), (24, 24, 32, 32)): t[y0:y1, x0:x1] += r.uniform(-0.07, 0.07); bevel(t, x0, y0, x1, y1, 0.1, 0.3)
    save('runestone_tiles', shade(t - v, SLATE))
    # frieze: a band of three threads that go over and under each other, painted red as they did
    t, v = body(911, 0.44, 0.06, 0.08); t[0] += 0.1; t[3] -= 0.18; t[4] += 0.1; t[27] -= 0.16; t[28] += 0.1; t[31] -= 0.26; rgb = shade(t - v, SLATE); u = (I_ + 0.5) / 16 * np.pi
    for k in range(3):
        y = 15.5 + 6.2 * np.sin(u + k * 2 * np.pi / 3); z = np.cos(u + k * 2 * np.pi / 3); on = np.abs(J_ - y) < 1.7; under = (np.abs(J_ - y) < 2.7) & ~on; rgb = np.where((under & (z > -0.2))[..., None], shade(t - 0.24, SLATE), rgb); rgb = np.where(on[..., None], shade(0.5 + 0.2 * z - 0.12 * (J_ - y), RUST), rgb)
    save('runestone_frieze', rgb)
    # a pillar that is carved from top to bottom
    t, v = body(931, 0.46, 0.06, 0.08); w = np.abs(I_ - 15.5) / 15.5; t = t - 0.22 * w ** 3; rgb = shade(t - v, SLATE); u = (J_ + 0.5) / 16 * np.pi
    # one stem that winds upwards, with a leaf in every bend
    x = 15.5 + 4.4 * np.sin(u); on = np.abs(I_ - x) < 1.3
    for c, q in ((8, -1), (24, 1)): lx, ly = 15.5 - q * -4.6 * -1, c; on |= (np.abs(I_ - (15.5 + q * 1.6)) / 4.4 + np.abs(J_ - ly + q * 0.35 * (I_ - lx)) / 2.6) < 1
    ring = nd.binary_dilation(on) & ~on; rgb = np.where(on[..., None], shade(0.66 - 0.02 * (I_ - 15.5) + 0 * t, SLATE), np.where(ring[..., None], shade(t - 0.2, SLATE), rgb))
    save('runestone_column', rgb)
    # beams: the grain goes along, and a dragon's back is carved into one side
    t = 0.5 + 0.3 * (TILE(2.2, 951) - 0.5) + 0.18 * (np.sin((J_ + 3 * TILE(7, 952)) * 1.1) * 0.5) - 0.2 * (J_ % 16 == 15) + 0.1 * (J_ % 16 == 0); save('carved_beam_end', shade(np.where(np.hypot(I_ - 15.5, J_ - 15.5) % 5 < 1.2, 0.36, 0.52) + 0.14 * (TILE(3, 953) - 0.5) - 0.2 * (np.maximum(np.abs(I_ - 15.5), np.abs(J_ - 15.5)) > 14.5), TIMBER))
    rgb = shade(t, TIMBER); y = 15.5 + 5 * np.sin((I_ + 0.5) / 16 * np.pi); on = np.abs(J_ - y) < 2.4; rgb = np.where((np.abs(J_ - y) < 3.6)[..., None], shade(t - 0.24, TIMBER), rgb); sc = ((I_ + J_) % 4 < 1); rgb = np.where(on[..., None], shade(0.62 - 0.05 * (J_ - y) - 0.14 * sc, TIMBER), rgb)
    for y0 in (0, 29): rgb[y0:y0 + 3] = shade(0.36 + 0.16 * (np.arange(3)[:, None] == 0) + 0 * t[:3], TIMBER)
    save('carved_beam', rgb)
    # shingles of pine, as on the back of a fish
    t = 0.48 + 0.24 * (TILE(2.4, 971) - 0.5); r = np.random.default_rng(9)
    for row in range(4):
        for k in range(-1, 4):
            x = I_ - (k * 8 + (row % 2) * 4) - 3.5; q = J_ - row * 8; m = (np.abs(x) < 4) & (q >= 0) & (q < 8 + 0 * x); t = np.where(m, t + r.uniform(-0.08, 0.08), t); t = np.where(m & (np.abs(x) > 3.3), t - 0.22, t); t = np.where(m & (q > 6.8 - 0.09 * x ** 2), t - 0.3, t); t = np.where(m & (q < 1), t - 0.16, t)
    save('pine_shingles', shade(t, PINE))
    if len(sys.argv) > 1:
        names = ['runestone', 'polished_runestone', 'runestone_bricks', 'cracked_runestone_bricks', 'mossy_runestone_bricks', 'runestone_tiles', 'runestone_frieze', 'runestone_column', 'carved_beam', 'carved_beam_end', 'pine_shingles', 'runestone_moulding']; S = Image.new('RGB', (6 * 200, 2 * 200), (60, 66, 80))
        for i, n in enumerate(names): im = Image.open(D / f'{n}.png').convert('RGB'); q = Image.new('RGB', (64, 64)); [q.paste(im, (a * 32, b * 32)) for a in (0, 1) for b in (0, 1)]; S.paste(q.resize((192, 192), 0), (i % 6 * 200 + 4, i // 6 * 200 + 4))
        S.save(sys.argv[1])


if __name__ == '__main__': main()
