"""Looks at things made of blocks without the game: rays through a grid. Every block is eight small cubes, so that steps, slabs and thin things can be seen too.
A scene is a dict (x, y, z) -> name of a block, or name with a shape: 'aether_brick_slab[type=bottom]', 'x_stairs[facing=north,half=bottom]'."""
import json, math, re
from functools import lru_cache
from pathlib import Path
import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parents[2]; OURS = HERE / 'aether/src/main/resources/assets/dragon_aether'; VAN = Path('work/eter/van/assets/minecraft')
THIN = {'white_fire', 'dawn_grass', 'dusk_grass', 'dusk_blades', 'dawn_sprout', 'dusk_sprout', 'dawn_fringe', 'dawn_fringe_plant', 'dusk_spiral', 'dusk_spiral_plant', 'frost_wart', 'aether_torch', 'aether_lantern', 'iron_chain'}
CLEAR = {'aether_portal': 0.72, 'ice': 0.5, 'blue_stained_glass': 0.4}
GLOWS = {'starstone', 'dawn_fanal', 'dusk_fanal', 'liquid_aether', 'aether_portal', 'white_fire', 'glowstone', 'lava', 'daystar', 'aether_lantern', 'aether_torch', 'nether_portal'}


def base(name): return re.sub(r'\[.*', '', name).split(':')[-1]


@lru_cache(None)
def picture(name):
    """the first frame, sixteen pixels wide: one of ours, dyed as the game will do it, or one of the game's"""
    import dyes
    ours = f'{dyes.ID}:block/{name}'
    if ours in dyes.twins(): a = dyes.picture(ours)
    else:
        p = next((r / f'textures/block/{name}.png' for r in (OURS, VAN) if (r / f'textures/block/{name}.png').exists()), None)
        if p is None: return None
        a = np.asarray(Image.open(p).convert('RGBA'))
    w = a.shape[1]; a = a[:min(w, a.shape[0])]; return a.astype(np.float32) if a.shape == (16, 16, 4) else np.asarray(Image.fromarray(a, 'RGBA').resize((16, 16), 0)).astype(np.float32)


ROOT = Path(__file__).resolve().parents[2]
def tex(root, name): return picture(name)


FULL = {'aether_brick': 'aether_bricks', 'azure_aether_brick': 'azure_aether_bricks', 'polished_whitestone_brick': 'polished_whitestone_bricks', 'dawn': 'dawn_planks', 'dusk': 'dusk_planks', 'liquid_aether': 'liquid_aether_still', 'frost_wart': 'frost_wart_stage2', 'nether_brick': 'nether_bricks', 'white_fire': 'white_fire_0', 'dawn_hyphae': 'dawn_stem', 'dusk_hyphae': 'dusk_stem', 'dawn_door': 'dawn_door_bottom', 'dusk_door': 'dusk_door_bottom', 'snow_block': 'snow', 'sky_basalt': 'sky_basalt_block', 'smooth_sky_basalt': 'sky_basalt_block_bottom', 'chest': 'oak_planks', 'spawner': 'spawner', 'aether_anchor': 'aether_anchor'}


@lru_cache(None)
def faces(name):
    """top, bottom, side"""
    n = base(name); full = re.sub(r'_(stairs|slab|wall|fence|fence_gate|button|pressure_plate)$', '', n); full = FULL.get(full, full); g = lambda *q: next((t for t in map(picture, q) if t is not None), None)
    side = g(full + '_side', full, full + '_side0', full + '_bottom', full + '_top'); top = g(full + '_top', full, full + '_side'); bottom = g(full + '_bottom', 'aetherrack' if 'nylium' in full else full + '_top', full, full + '_side')
    if side is None and 'iceandfire' in name: q = ROOT / f'iceandfire/src/main/resources/assets/iceandfire/textures/block/{n}.png'; side = np.asarray(Image.open(q).convert('RGBA').resize((16, 16), 0)).astype(np.float32) if q.exists() else None
    if side is None: side = np.zeros((16, 16, 4), np.float32); side[...] = (255, 0, 255, 255)
    f = np.stack([top if top is not None else side, bottom if bottom is not None else side, side]); q = re.search(r'axis=([xz])', name)
    return f if not q else np.stack([side, side, side])


def small(name):
    """which of the eight small cubes are there: [y][z][x]"""
    n = base(name); a = np.ones((2, 2, 2), bool); p = dict(q.split('=') for q in re.findall(r'[a-z_]+=[a-z0-9_]+', name))
    if n.endswith('_slab') or n.endswith('carpet'):
        if p.get('type', 'bottom') != 'double': a[0 if p.get('type') == 'top' else 1] = False
    elif n.endswith('_stairs'):
        f = p.get('facing', 'north'); hi = np.zeros((2, 2), bool)
        if f == 'north': hi[0] = True
        elif f == 'south': hi[1] = True
        elif f == 'west': hi[:, 0] = True
        else: hi[:, 1] = True
        a[1 if p.get('half', 'bottom') == 'bottom' else 0] = hi
    elif n.endswith('_pressure_plate') or n.endswith('_button'): a[:] = False
    return a


class Scene:
    def __init__(self, blocks):
        """blocks: {(x, y, z): name}"""
        P = np.array(list(blocks)); self.lo = P.min(0) - 1; hi = P.max(0) + 2; self.size = (hi - self.lo) * 2; names = sorted(set(blocks.values())); self.names = names; idx = {n: i + 1 for i, n in enumerate(names)}; g = np.zeros(self.size, np.int32)
        shapes = {n: small(n).transpose(2, 0, 1) for n in names}
        for (x, y, z), n in blocks.items(): i, j, k = (np.array((x, y, z)) - self.lo) * 2; g[i:i + 2, j:j + 2, k:k + 2] = np.where(shapes[n], idx[n], 0)
        self.grid = g; self.tex = np.stack([np.zeros((3, 16, 16, 4), np.float32)] + [faces(n) for n in names]); self.thin = np.array([False] + [base(n) in THIN for n in names]); self.clear = np.array([0.0] + [CLEAR.get(base(n), 1.0) for n in names]); self.glow = np.array([False] + [base(n) in GLOWS for n in names]); self.fence = np.array([False] + [base(n).endswith(('_wall', '_fence')) or base(n) == 'iron_chain' for n in names])
        # soft shade: how much is around each small cube
        from scipy.ndimage import uniform_filter, gaussian_filter
        solid = (g > 0) & ~self.thin[g] & (self.clear[g] == 1); self.shut = uniform_filter(solid.astype(np.float32), 5); self.lit = gaussian_filter(self.glow[g].astype(np.float32), 5) * 60

    def draw(self, eye, at, size=(900, 600), fov=60, sky=((214, 230, 248), (170, 196, 230)), fog=None, light=0.62, warm=(1, 1, 1), up=(0, 1, 0), ortho=None, plain=None):
        """eye and at in blocks; fog: how far one sees, in blocks"""
        W, H = size; eye = np.array(eye, float); f = np.array(at, float) - eye; f /= np.linalg.norm(f); r = np.cross(f, up); r /= np.linalg.norm(r); u = np.cross(r, f); yy, xx = np.mgrid[0:H, 0:W]; sx, sy = (xx + 0.5 - W / 2) / (H / 2), -(yy + 0.5 - H / 2) / (H / 2)
        if ortho: d = np.broadcast_to(f, (H, W, 3)).reshape(-1, 3).copy(); o = (eye + (sx[..., None] * r + sy[..., None] * u) * ortho).reshape(-1, 3)
        else: k = math.tan(math.radians(fov / 2)); d = (f + sx[..., None] * k * r + sy[..., None] * k * u).reshape(-1, 3); d /= np.linalg.norm(d, axis=1, keepdims=True); o = np.broadcast_to(eye, d.shape).copy()
        o = (o - self.lo) * 2; d = np.where(np.abs(d) < 1e-7, 1e-7, d); n = len(d); inv = 1 / d; S = np.array(self.size); t0 = (0 - o) * inv; t1 = (S - o) * inv; tn = np.maximum(np.minimum(t0, t1).max(1), 0) + 1e-4; tf = np.maximum(t0, t1).min(1); live = np.nonzero(tn < tf)[0]
        s = np.linspace(0, 1, H)[:, None, None]; bg = (np.array(sky[0]) * s + np.array(sky[1]) * (1 - s)); bg = np.broadcast_to(bg, (H, W, 3)).reshape(-1, 3); col = np.zeros((n, 3)); left = np.ones(n); far = np.full(n, 1e9)
        p = o + d * tn[:, None]; c = np.clip(np.floor(p).astype(int), 0, S - 1); step = np.sign(d).astype(int); nxt = (c + (step > 0) - o) * inv; dt = np.abs(inv); axis = np.argmin(np.abs((np.minimum(t0, t1)) - tn[:, None] + 1e-4), 1); t = tn.copy()
        for _ in range(int(S.sum()) + 4):
            if not len(live): break
            cl = c[live]; g = self.grid[cl[:, 0], cl[:, 1], cl[:, 2]]; hit = np.nonzero(g)[0]
            if len(hit):
                i = live[hit]; q = g[hit]; thin = self.thin[q]; ax = axis[i]; pos = o[i] + d[i] * t[i][:, None]; bl = (pos / 2) % 1; side = np.where(ax == 1, np.where(d[i][:, 1] < 0, 0, 1), 2)
                uu = np.where(ax == 0, bl[:, 2], bl[:, 0]); vv = np.where(ax == 1, bl[:, 2], 1 - bl[:, 1])
                if thin.any():
                    # two crossed pictures in the middle of the block
                    b0 = np.floor(cl[hit] / 2) * 2 + 1; best = np.full(len(i), 1e9); U = np.zeros(len(i)); V = np.zeros(len(i))
                    for sg in (1, -1):
                        nn = np.array([1, 0, sg]) / math.sqrt(2); den = d[i] @ nn; tt = ((b0 - o[i]) @ nn) / np.where(np.abs(den) < 1e-6, 1e-6, den); w = o[i] + d[i] * tt[:, None] - b0; a = w[:, 0] * 0.5 + 0.5; b = 0.5 - w[:, 1] * 0.5; ok = (a >= 0) & (a < 1) & (b >= 0) & (b < 1) & (tt > 0) & (np.abs(w[:, 2]) <= 1); al = self.tex[q, 2, np.clip((b * 16).astype(int), 0, 15), np.clip((a * 16).astype(int), 0, 15), 3] > 100; ok &= al & (tt < best); best = np.where(ok, tt, best); U = np.where(ok, a, U); V = np.where(ok, b, V)
                    uu = np.where(thin, U, uu); vv = np.where(thin, V, vv); side = np.where(thin, 2, side); miss = thin & (best > 1e8)
                else: miss = np.zeros(len(i), bool)
                fen = self.fence[q]
                if fen.any():
                    b0 = np.floor(cl[hit] / 2) * 2 + 1; rel = pos - b0; b2 = d[i][:, [0, 2]]; r2 = rel[:, [0, 2]]; A = (b2 ** 2).sum(1); tm = -(r2 * b2).sum(1) / np.maximum(A, 1e-9); near = np.linalg.norm(r2 + b2 * tm[:, None], axis=1); miss |= fen & (near > 0.42)
                px = self.tex[q, side, np.clip((vv * 16).astype(int), 0, 15), np.clip((uu * 16).astype(int), 0, 15)]; ok = ~miss & (px[:, 3] > 60); out = cl[hit].copy(); out[np.arange(len(i)), ax] -= step[i, ax]; out = np.clip(out, 0, S - 1); sh = self.shut[out[:, 0], out[:, 1], out[:, 2]]; li = self.lit[out[:, 0], out[:, 1], out[:, 2]]
                k = np.array([1.0, 0.62, 0.8])[side] * np.where((side == 2) & (ax == 0), 0.86, 1) * (light + (1 - light) * np.clip(1.25 - 1.7 * sh, 0, 1)) + np.clip(li, 0, 0.12); k = np.where(self.glow[q], 1.05, k)[:, None]; rgb = np.clip(px[:, :3] * k * np.where(self.glow[q][:, None], 1, np.array(warm)), 0, 255)
                if fog: ff = np.exp(-(t[i] / 2 / fog) ** 1.6)[:, None]; rgb = rgb * ff + bg[i] * (1 - ff)
                a = np.where(ok, self.clear[q], 0); col[i] += rgb * (left[i] * a)[:, None]; left[i] *= 1 - a
            live = live[left[live] > 0.02]
            if not len(live): break
            ax = np.argmin(nxt[live], 1); t[live] = nxt[live, ax]; c[live, ax] += step[live, ax]; nxt[live, ax] += dt[live, ax]; axis[live] = ax; ok = (c[live, ax] >= 0) & (c[live, ax] < S[ax]); live = live[ok]
        col += bg * left[:, None]; return Image.fromarray(np.clip(col, 0, 255).reshape(H, W, 3).astype(np.uint8))


def load(path):
    """what test/show.sh writes: x y z block; marks begin with #"""
    b, marks = {}, []
    for line in open(path):
        q = line.rstrip('\n').split(' ', 4 if line[0] == '#' else 3)
        if line[0] == '#': marks.append((int(q[1]), int(q[2]), int(q[3]), q[4]))
        else: b[int(q[0]), int(q[1]), int(q[2])] = q[3]
    return b, marks
