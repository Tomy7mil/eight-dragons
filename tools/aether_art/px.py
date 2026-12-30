"""Small tools for blocks and items: few exact tones for each thing, patterns that go on over the edges of a block, light from above on the left. 16 pixels to a block, as the Nether has them."""
import json, math
from pathlib import Path
import numpy as np
from PIL import Image
from scipy import ndimage as nd

OUT = Path(__file__).resolve().parents[2] / 'aether/src/main/resources/assets/dragon_aether/textures'
N = 16
hexc = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
tones = lambda s: np.array([hexc(c) for c in s.split()], float)

# ---- the colours of this world
RACK = tones('9fadc8 b2bfd6 bcc8dc cad4e4 dde4ee ebf0f6 fbfdff'); BRICK = tones('6f7fa3 8796b8 a3b0cc bcc7dc d3dbe9 e6ebf3'); AZURE = tones('1d2f6a 2a4590 3a5fb4 5580d0 7ba4e6 aacdf6')
SLATE = tones('5a6a86 6e7f9b 8494ae 9caac0 b4c0d2 cfd8e4 e9eef4'); NIGHT = tones('0d1226 161d3a 212b52 30406e 45598c 6680b4 9cc0e6'); CYAN = tones('0c4a74 1e86b8 4cc4ec a4ecff f0feff')
SILVER = tones('3c465a 65728a 919db4 bcc6d6 e2e8f0 ffffff'); DEBRIS = tones('2c3050 424870 5c6490 7a80ac a09cc8 c8bce6'); AETHERITE = tones('0f1124 1f2340 323960 485284 6672aa 93a2d2 c9d6f4'); VIOLET = tones('2a1258 4a2490 7a48cc ac7cf0 dcc0ff')
DAWN = tones('8c2f56 b4486a d86c7c f0967e fcc08a ffe4b0'); DAWNW = tones('6e3a48 8c4e58 aa666a c68478 dca68c ecc8a6'); DAWNB = tones('b49aa8 cbb6be ddccce ece0dc f8f0ea'); DUSK = tones('241c5c 38308a 5148b8 7266dc 9c92f4 ccc6ff'); DUSKW = tones('1e2250 2c3470 3e4a92 5464b0 7084cc 98acea'); DUSKB = tones('8a92c0 a2aad2 bac2e2 d0d6ee e4e8f8')
GLIM = tones('d85a3c f28a4c ffbc68 ffe29c fff8dc'); STAR = tones('3f6cc0 6a9ce4 9cc8fa d0ecff ffffff'); ICE = tones('5a92cc 78b0e0 98caf0 b8e0fa d8f2ff f6fdff'); ANIMA = tones('7f8b98 98a4ae b0bab8 c8cec4 dee0d0 f2f0de'); ANIMAS = tones('6c7a90 8592a6 9ca8b8 b2bcc6 c6ced2'); SNOW = tones('c4d4ea d6e2f2 e6eef8 f3f7fc ffffff')
WART = tones('24508c 3a7cc0 64b0e4 a4dcfa e8faff'); WHITEF = tones('5aa4f0 9cd0ff d4f0ff ffffff')

SHEET = []


def rng(seed): return np.random.default_rng(seed)


def soft(seed, scale, n=N, m=None):
    """noise that repeats, about -1 to 1"""
    f = nd.gaussian_filter(rng(seed).random((n, m or n)), scale, mode='wrap'); return (f - f.mean()) / (f.std() * 2 + 1e-9)


def grid(n=N, m=None): return np.mgrid[0:n, 0:m or n]


def flat(i, colours): i = np.clip(np.round(i).astype(int), 0, len(colours) - 1); return np.dstack([colours[i], np.full(i.shape, 255.0)])


def pal(t, colours):
    """0 to 1 to the exact tones"""
    return flat(np.floor(np.clip(t, 0, 0.9999) * len(colours)), colours)


def ranked(t, share):
    """gives each tone its share of the pixels, the darkest first: so two pictures have the same feel"""
    o = np.argsort(np.argsort(t.ravel() + 1e-6 * np.arange(t.size))).reshape(t.shape) / t.size; c = np.cumsum(np.array(share, float) / sum(share)); return np.searchsorted(c, o, side='right')


def cells(seed, k, n=N, m=None, pts=None):
    """far from the edge of each cell, which cell, far from its middle, and the way to its middle; repeats"""
    m = m or n; p = np.array(pts, float) if pts is not None else rng(seed).random((k, 2)) * (n, m); y, x = grid(n, m); d = []; vec = []
    for q in p:
        dy, dx = (y + 0.5 - q[0] + n / 2) % n - n / 2, (x + 0.5 - q[1] + m / 2) % m - m / 2; d.append(np.hypot(dy, dx)); vec.append((dy, dx))
    d = np.stack(d); i = d.argmin(0); o = np.sort(d, 0); vy = np.stack([v[0] for v in vec]); vx = np.stack([v[1] for v in vec]); return o[1] - o[0], i, o[0], np.take_along_axis(vy, i[None], 0)[0], np.take_along_axis(vx, i[None], 0)[0]


def save(a, name, frames=None, time=2, blend=False, order=None):
    p = OUT / f'{name}.png'; p.parent.mkdir(parents=True, exist_ok=True); im = np.concatenate(frames) if frames else a
    Image.fromarray(np.clip(im, 0, 255).astype(np.uint8), 'RGBA').save(p, optimize=True); m = p.with_suffix('.png.mcmeta')
    if frames: m.write_text(json.dumps({'animation': {'frametime': time, **({'interpolate': True} if blend else {}), **({'frames': order} if order else {})}}) + '\n')
    elif m.exists(): m.unlink()
    SHEET.append((name, frames[0] if frames else im)); return a


def art(rows, key, size=None):
    """pixel art by hand: rows with one letter for each pixel; key: letter -> colour"""
    rows = rows.strip('\n').split('\n') if isinstance(rows, str) else rows; h = len(rows); w = max(len(r) for r in rows); a = np.zeros((h, w, 4))
    for j, r in enumerate(rows):
        for i, ch in enumerate(r):
            if ch in ' .': continue
            c = key[ch]; a[j, i] = (*(hexc(c) if isinstance(c, str) else c), 255)
    return a


def over(a, b):
    """b on top of a"""
    k = b[..., 3:] / 255; out = a.copy(); out[..., :3] = a[..., :3] * (1 - k) + b[..., :3] * k; out[..., 3] = np.maximum(a[..., 3], b[..., 3]); return out


def sheet(path, k=6, W=12):
    n = 16 * k; H = (len(SHEET) + W - 1) // W; out = Image.new('RGBA', (W * (n + 8), H * (n + 8)), (60, 66, 78, 255))
    for i, (name, a) in enumerate(SHEET):
        im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGBA'); q = n / max(im.size); im = im.resize((int(im.width * q), int(im.height * q)), 0); out.alpha_composite(im, ((i % W) * (n + 8), i // W * (n + 8)))
    out.save(path)
