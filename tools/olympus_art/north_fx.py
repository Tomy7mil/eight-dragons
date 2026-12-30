"""The pictures that the effects of the North use: the signs side by side, and the links of a chain."""
import sys
import numpy as np
from PIL import Image, ImageFilter
from rig import OUT, noise, ramp
import north_kit as K

D = OUT / 'textures/effect'
ORDER = ('wave', 'house', 'fire', 'tree', 'spear', 'eye', 'feather')      # as in olympus/Sign.java


def signs(size=64):
    out = np.zeros((size, size * len(ORDER), 4))
    for i, n in enumerate(ORDER):
        g = np.array([[255 if c == '#' else 0 for c in r] for r in K.SIGNS[n]], np.uint8); q = size - 14; im = Image.new('L', (size, size)); im.paste(Image.fromarray(g).resize((q // 11 * 11, q // 11 * 11), 0), ((size - q // 11 * 11) // 2,) * 2); soft = np.asarray(im.filter(ImageFilter.GaussianBlur(3))).astype(float); hard = np.asarray(im).astype(float)
        out[:, i * size:(i + 1) * size, :3] = 255; out[:, i * size:(i + 1) * size, 3] = np.clip(np.maximum(hard, soft * 0.55), 0, 255)
    return out


def chain(w=16):
    """one link seen from the front and half of the ones that go through it, so that the picture can be repeated along its length"""
    c = ramp('2a2220 4e403a 766256 a08a7a c8b4a2'); a = np.zeros((w * 2, w, 4)); J, I = np.mgrid[0:w * 2, 0:w]; x = I - (w - 1) / 2; y = J - (w - 0.5)
    d = np.hypot(np.maximum(0, np.abs(x) - 1.5), np.maximum(0, np.abs(y) - 7.0)); ring = (d > 2.6) & (d < 5.6); t = 0.55 - 0.05 * x + 0.12 * (d < 3.6); bar = (np.abs(x) < 1.6) & ((np.abs(y) > 8.4)); t = np.where(bar, 0.5 - 0.1 * x, t); on = ring | bar; q = np.clip(t, 0, 0.99) * (len(c) - 1); i = q.astype(int); rgb = c[i] * (1 - (q - i)[..., None]) + c[np.minimum(i + 1, len(c) - 1)] * (q - i)[..., None]
    a[..., :3] = rgb; a[..., 3] = np.where(on, 255, 0); return a


def band():
    """the border of the marks on the floor: lozenges and drops between two lines, where the Greeks have their key"""
    k = ['.' * 16, '#' * 16, '.' * 16, '........#.......', '.......#.#......', '......#...#.....', '.....#.###.#....', '#...#..###..#...', '.....#.###.#....', '......#...#.....', '.......#.#......', '........#.......', '.' * 16, '#' * 16, '#' * 16, '.' * 16]
    a = np.full((32, 32, 4), 255.0); a[..., 3] = np.kron(np.array([[c == '#' for c in r] for r in k]), np.ones((2, 2))) * 255; return a


def filling(n=64):
    """what fills a mark on the floor: still rings and a little dust. The slanted lines of the Greeks would curl into a wheel here"""
    j, i = np.mgrid[0:n, 0:n]; dust = noise(np.stack([i / n, j / n, 0 * i], -1), 0.12, 5); a = np.full((n, n, 4), 255.0); a[..., 3] = np.clip(0.44 + 0.22 * ((j % 16) < 2) + 0.26 * (dust - 0.5), 0, 1) * 255; return a


def seal(n=256):
    """three still rings, as of a drop that has fallen into a well, and nine drops around it. No rays and no wheel: that must never be taken for something else"""
    j, i = np.mgrid[0:n, 0:n] + 0.5; x, y = i / n * 2 - 1, j / n * 2 - 1; r = np.hypot(x, y); on = np.zeros((n, n))
    for q, w, s in ((0.965, 0.014, 1.0), (0.915, 0.007, 0.8), (0.60, 0.010, 0.9), (0.34, 0.009, 0.75), (0.12, 0.010, 0.7)): on = np.maximum(on, s * np.clip(1.6 - np.abs(r - q) / w, 0, 1))
    for k in range(9): t = np.pi * 2 * k / 9; d = np.hypot(x - 0.765 * np.cos(t), y - 0.765 * np.sin(t)); on = np.maximum(on, np.clip((0.062 - d) / 0.012, 0, 1)); on = np.maximum(on, 0.7 * np.clip(1.6 - np.abs(d - 0.098) / 0.007, 0, 1))
    a = np.full((n, n, 4), 255.0); a[..., 3] = on * 255; return a


if __name__ == '__main__':
    for n, a in (('signs', signs()), ('chain', chain()), ('north_band', band()), ('north_floor', filling()), ('north_sigil', seal())): Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGBA').save(D / f'{n}.png', optimize=True)
    if len(sys.argv) > 1:
        s = Image.open(D / 'signs.png'); im = Image.new('RGB', (s.width * 2, 330), (44, 50, 66)); s2 = s.resize((s.width * 2, 128), 0); im.paste(s2, (0, 0), s2); c = Image.open(D / 'chain.png').resize((96, 192), 0); im.paste(c, (10, 134), c); im.save(sys.argv[1])
