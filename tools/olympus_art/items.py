"""Icons of 32 x 32: the gifts are portraits of their own models, the rest is drawn from shapes with light and an outline."""
import math, sys
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage as nd
from rig import OUT, noise, ramp, hexc
from mats import *
import build  # noqa: F401  fills the list of models
from creatures import ALL

D = OUT / 'textures/item'; N = 32; K = 8; ALLNAMES = []
INK = (22, 14, 22)


def save(name, a, frames=None):
    D.mkdir(parents=True, exist_ok=True); Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGBA').save(D / f'{name}.png', optimize=True); ALLNAMES.append(name)
    f = D / f'{name}.png.mcmeta'
    if frames: f.write_text('{"animation": {"frametime": %d, "interpolate": %s}}\n' % frames)
    elif f.exists(): f.unlink()


def outline(a, much=0.32):
    """a dark border in the colour of what it goes around"""
    on = a[..., 3] > 127; out = a.copy(); out[~on] = 0; out[on, 3] = 255; ring = nd.binary_dilation(on, nd.generate_binary_structure(2, 1)) & ~on; w = np.stack([nd.uniform_filter(np.where(on, a[..., c], 0).astype(float), 3) for c in range(3)], -1) / np.maximum(nd.uniform_filter(on.astype(float), 3), 1e-6)[..., None]
    out[ring, :3] = (w * much + np.array(INK) * (0.75 - much))[ring]; out[ring, 3] = 255; return out


def crisp(im, sat=1.25, con=1.2, gain=1.1):
    a = np.asarray(im).astype(float); rgb = a[..., :3]; g = rgb.mean(-1, keepdims=True); rgb = g + (rgb - g) * sat; rgb = (rgb - 105) * con + 105 * gain; return np.dstack([np.clip(rgb, 0, 255), a[..., 3]])


def portrait(rig, yaw, pitch, turn=0, fill=30, pose=None, sat=1.25, con=1.2, gain=1.12, shift=(0, 0), crop=None):
    """a picture of a model, made small"""
    S = N * K * 2; bg = (255, 0, 255); im = np.asarray(rig.render(yaw, pitch, (S, S), pose=pose, bg=bg)).astype(float); on = ~((im[..., 0] > 250) & (im[..., 1] < 5) & (im[..., 2] > 250)); a = np.dstack([im, on * 255.0]).astype(np.uint8); im = Image.fromarray(a, 'RGBA')
    pre = np.asarray(im).astype(float); pre[..., :3] *= pre[..., 3:] / 255; im = Image.fromarray(pre.astype(np.uint8), 'RGBA')
    if turn: im = im.rotate(turn, Image.BICUBIC, expand=True)
    im = im.crop(im.getbbox()); W, H = im.size
    if crop: im = im.crop((int(crop[0] * W), int(crop[1] * H), int(crop[2] * W), int(crop[3] * H))); im = im.crop(im.getbbox()); W, H = im.size
    k = fill / max(W, H); im = im.resize((max(1, round(W * k)), max(1, round(H * k))), Image.BOX); b = np.asarray(im).astype(float); b[..., :3] = b[..., :3] / np.maximum(b[..., 3:] / 255, 0.02); b = crisp(np.clip(b, 0, 255), sat, con, gain); b[..., 3] = np.where(b[..., 3] > 105, 255, 0)
    out = np.zeros((N, N, 4)); h, w = b.shape[:2]; x, y = (N - w) // 2 + shift[0], (N - h) // 2 + shift[1]; out[y:y + h, x:x + w] = b; return outline(out)


# ---- shapes

class Pic:
    def __init__(s): s.a = np.zeros((N, N, 4)); s.r = np.random.default_rng(3)

    def mask(s, draw):
        im = Image.new('L', (N * K, N * K)); draw(ImageDraw.Draw(im)); return np.asarray(im.resize((N, N), Image.BOX)) / 255 > 0.5

    def lay(s, m, colours, base=0.5, light=0.45, rough=0.1, round_=4.0, steps=9, seed=1, t=None):
        """m: where; it swells like a pillow under a light from the upper left"""
        d = nd.distance_transform_edt(m); h = np.sqrt(np.clip(d / round_, 0, 1)); gy, gx = np.gradient(nd.gaussian_filter(h, 0.7)); J, I = np.mgrid[0:N, 0:N]
        v = base + light * (-gx * 0.75 - gy) + rough * (noise(np.stack([I, J, 0 * I], -1).astype(float), 3, seed) - 0.5) - 0.06 * (J / N - 0.5)
        if t is not None: v = v + t
        q = (np.floor(np.clip(v, 0, 0.999) * steps) + 0.5) / steps * (len(colours) - 1); i = np.floor(q).astype(int); k = (q - i)[..., None]; rgb = colours[i] * (1 - k) + colours[np.minimum(i + 1, len(colours) - 1)] * k; s.a[m] = np.dstack([rgb, np.full((N, N), 255.0)])[m]; return s

    def poly(s, pts, *c, **k): return s.lay(s.mask(lambda d: d.polygon([(x * K, y * K) for x, y in pts], fill=255)), *c, **k)

    def oval(s, x, y, rx, ry, *c, **k): return s.lay(s.mask(lambda d: d.ellipse([(x - rx) * K, (y - ry) * K, (x + rx) * K, (y + ry) * K], fill=255)), *c, **k)

    def line(s, pts, w, *c, w1=None, **k):
        def draw(d):
            n = 40
            for i in range(len(pts) - 1):
                for q in range(n + 1): u = (i + q / n) / (len(pts) - 1); x = pts[i][0] + (pts[i + 1][0] - pts[i][0]) * q / n; y = pts[i][1] + (pts[i + 1][1] - pts[i][1]) * q / n; r = (w + ((w1 if w1 is not None else w) - w) * u) / 2; d.ellipse([(x - r) * K, (y - r) * K, (x + r) * K, (y + r) * K], fill=255)
        return s.lay(s.mask(draw), *c, **k)

    def dots(s, pts, colour):
        for x, y in pts: s.a[int(y), int(x)] = (*hexc(colour), 255)
        return s

    def rows(s, x, y, rows, pal):
        for j, r in enumerate(rows):
            for i, ch in enumerate(r):
                if ch in pal and 0 <= y + j < N and 0 <= x + i < N: s.a[y + j, x + i] = (*hexc(pal[ch]), 255)
        return s

    def done(s, name, frames=None): save(name, outline(s.a), frames); return s


def curve(p0, p1, p2, n=14): return [((1 - t) ** 2 * p0[0] + 2 * t * (1 - t) * p1[0] + t * t * p2[0], (1 - t) ** 2 * p0[1] + 2 * t * (1 - t) * p1[1] + t * t * p2[1]) for t in np.linspace(0, 1, n)]


ICHOR = ramp('8a5a08 d89a18 ffd84a fff4a8 ffffff'); OG = ramp('7a4a14 b87c22 e4b040 f8dc80 fff4c0 ffffff'); SOUL = ramp('063c40 0c6a6c 1eaaa0 3fe0d0 a0fff0 f0fffc'); PAPYRUS = ramp('5c3c1c 8a6232 b88c4c dcb878 f0dca8 fcf2d4')


def materials():
    # a coin with the owl of Athens
    p = Pic(); p.oval(16, 16, 11, 11, SILVER, 0.5, 0.5, round_=2.5); p.oval(16, 16, 8.6, 8.6, SILVER, 0.42, -0.25, round_=2); p.rows(11, 10, ['..######..', '.##.##.##.', '.#o.##.o#.', '.##.##.##.', '..##vv##..', '..######..', '..#.##.#..', '..######..', '...#..#...', '..##..##..'], {'#': 'e8f0f6', 'o': '20242e', 'v': '76839a'}); p.done('obol')
    # a broken tablet with letters
    p = Pic(); p.poly([(6, 5), (22, 3), (26, 9), (24, 14), (27, 20), (23, 28), (13, 27), (10, 29), (5, 22), (7, 15)], ramp('3c2a24 6a4c3c 9c7454 c89c70 e4c498 f6e2c0'), 0.56, 0.42, 0.16, round_=2.5)
    p.rows(9, 8, ['####.#..#.###', '.............', '#.##.###.#.##', '.............', '.###.#.##.#..', '.............', '##.#.###.###.', '.............', '.#.##..#.##..'], {'#': '5a3a28'}); p.rows(10, 9, ['####.#..#.###'], {'#': 'f0d8b0'}); p.done('tablet_fragment')
    p = Pic(); c = curve((8, 27), (4, 8), (26, 5)); p.line(c, 9, HORN, 0.48, 0.5, 0.12, w1=1.4)
    for i in range(1, 11): x, y = c[i]; x2, y2 = c[i + 1]; a = math.atan2(y2 - y, x2 - x) + math.pi / 2; r = 4.2 - i * 0.34; p.dots([(x + math.cos(a) * q, y + math.sin(a) * q) for q in np.linspace(-r + 0.6, r - 0.6, 14) if p.a[min(31, int(y + math.sin(a) * q)), min(31, int(x + math.cos(a) * q)), 3] > 0], '624a36' if i % 2 else '8a6a48')
    p.oval(8, 27, 4.4, 2.4, ramp('3a2418 6a4a30 a07850'), 0.4, 0.3); p.done('satyr_horn')
    p = Pic(); p.poly([(5, 20), (12, 5), (20, 8), (17, 14), (25, 12), (27, 21), (18, 27), (9, 27)], BRONZE, 0.52, 0.5, 0.18, round_=3); J, I = np.mgrid[0:N, 0:N]; m = (p.a[..., 3] > 0) & (noise(np.stack([I, J, 0 * I], -1).astype(float), 4, 5) > 0.56); p.lay(m, PATINA, 0.55, 0.3, 0.3, round_=2); p.rows(11, 14, ['#####', '#...#', '#.#.#', '#.###'], {'#': '5a2e14'}); p.done('bronze_shard')
    p = Pic(); c = curve((7, 28), (10, 14), (26, 4)); f = [(9, 24), (5, 17), (9, 9), (18, 4), (28, 3), (27, 10), (21, 18), (13, 24)]; p.poly(f, ramp('4a2c1c 7a4c30 a87448 d0a070 f0d8b0 fff4dc'), 0.55, 0.4, 0.2, round_=5); J, I = np.mgrid[0:N, 0:N]; b = ((I - J * 0.2 + 40) % 5 < 1) & (p.a[..., 3] > 0) & (noise(np.stack([I, J, 0 * I], -1).astype(float), 3, 8) > 0.4); p.a[b, :3] *= 0.75
    tip = (p.a[..., 3] > 0) & (I - J > 14); p.lay(tip, ramp('1c3a44 2c6470 4a98a0 8cd0cc'), 0.5, 0.4); p.line(c, 1.5, ramp('c8b090 f0e4cc ffffff'), 0.6, 0.2, w1=0.8); p.done('harpy_feather')
    # a soul in a drop, that breathes
    fr = []
    for q in range(8):
        w = math.sin(q / 8 * math.tau); p = Pic(); p.poly([(16, 3 + w), (21, 10), (24, 18), (22, 25), (16, 28), (10, 25), (8, 18), (12, 11)], SOUL, 0.38 + 0.05 * w, 0.45, 0.3, seed=q // 2 + 3); p.poly([(16, 12 - w), (20, 18), (19, 24), (13, 24), (12, 18)], SOUL, 0.72 + 0.06 * w, 0.3, 0.1); p.rows(13, 17, ['#...#', '#...#', '.....', '.###.'], {'#': '063c40'}); fr.append(outline(p.a))
    save('shade_essence', np.concatenate(fr), (4, 'true')); fr = []
    for q in range(8):
        w = math.sin(q / 8 * math.tau); p = Pic(); p.poly([(8, 13), (15, 6), (24, 10), (27, 19), (20, 27), (9, 25), (5, 19)], ramp('100a0c 221418 3c2024 5c3430 844e40'), 0.45, 0.5, 0.2, round_=3); J, I = np.mgrid[0:N, 0:N]; m = (p.a[..., 3] > 0) & (np.abs(noise(np.stack([I, J, 0 * I], -1).astype(float), 5, 6) - 0.5) < 0.075); p.lay(m, LAVA, 0.66 + 0.16 * w, 0.1, 0.4); p.oval(16 + w * 0.6, 17, 3.4, 3.4, LAVA, 0.78 + 0.08 * w, 0.3); fr.append(outline(p.a))
    save('empusa_ember', np.concatenate(fr), (4, 'true')); fr = []
    for q in range(8):
        p = Pic(); a0 = q / 8 * math.tau / 8
        for i in range(8): a = a0 + i * math.tau / 8; p.line([(16 + math.cos(a) * 8, 16 + math.sin(a) * 8), (16 + math.cos(a) * 12, 16 + math.sin(a) * 12)], 4.4, BRONZE, 0.5, 0.4, w1=3.4)
        p.oval(16, 16, 9.6, 9.6, BRONZE, 0.52, 0.5, round_=3); p.oval(16, 16, 6.2, 6.2, ramp('28140e 4e2a18 7e4a22'), 0.35, -0.3); p.oval(16, 16, 4.6, 4.6, LAVA, 0.72 + 0.12 * math.sin(q / 8 * math.tau), 0.5, round_=4); fr.append(outline(p.a))
    save('automaton_core', np.concatenate(fr), (3, 'false'))
    p = Pic(); w = ramp('4a3a6a 7a68a0 b0a0d0 dcd0f0 ffffff'); p.oval(16, 17, 10, 9, w, 0.5, 0.5, round_=8)
    for i in range(7): p.line(curve((7 + i * 0.4, 12 + i * 2), (16, 8 + i * 3.4 - 4), (25 - i * 0.3, 14 + i * 1.8)), 0.9, w, 0.78 if i % 2 else 0.4, 0)
    p.line(curve((23, 23), (29, 26), (27, 30)), 1, w, 0.8, 0); p.done('arachne_silk')
    for name, c, glow in (('celestial_bronze_ingot', BRONZE, None), ('olympian_gold_ingot', OG, True)):
        n = 12 if glow else 1; fr = []
        for q in range(n):
            p = Pic(); p.poly([(3, 20), (9, 12), (28, 10), (29, 16), (22, 25), (5, 26)], c, 0.42, 0.35, 0.08, round_=2); p.poly([(8.5, 12.4), (27.5, 10.4), (22, 18), (4, 20)], c, 0.68, 0.12, 0.1, round_=1.5); p.poly([(4, 20.4), (21.6, 18.4), (21.4, 25), (5, 26)], c, 0.46, 0.18, 0.1, round_=1.5); p.poly([(22, 18.2), (28, 10.8), (29, 16), (22, 25)], c, 0.28, 0.1, 0.1)
            p.rows(9, 21, ['#####.#####', '#...#.#...#', '#.#.#.#.#.#'], {'#': '6e3a14' if not glow else 'a86a14'}); p.rows(13, 13, ['..#..', '.###.', '..#..'] if glow else ['.##', '#..', '.##'], {'#': 'fffbe0' if glow else 'fff0c0'})
            if glow:
                J, I = np.mgrid[0:N, 0:N]; s = np.exp(-((I + J * 0.6 - (q * 6 - 8)) / 2.2) ** 2) * (p.a[..., 3] > 0); p.a[..., :3] += s[..., None] * 90
            fr.append(outline(np.clip(p.a, 0, 255)))
        save(name, np.concatenate(fr), (2, 'false') if glow else None)
    # the blood of the gods, in a small bottle of glass
    fr = []
    for q in range(8):
        w = math.sin(q / 8 * math.tau); p = Pic(); g = ramp('3a5a6a 7aa0b0 b8dce4 f0ffff'); p.oval(16, 19, 9, 9, g, 0.4, 0.4, round_=3); p.oval(16, 19.6, 7.4, 7, ICHOR, 0.5, 0.35, 0.4, seed=q + 2); p.poly([(9, 17 + w), (23, 17 - w), (22, 14), (10, 14)], g, 0.55, 0.1); p.poly([(13, 5), (19, 5), (18.6, 12), (13.4, 12)], g, 0.55, 0.3); p.poly([(12.4, 3), (19.6, 3), (19, 7), (13, 7)], LEATHER, 0.55, 0.4); p.poly([(12.6, 9), (19.4, 9), (19.4, 11), (12.6, 11)], GOLD, 0.6, 0.3); p.dots([(11, 15), (11, 16), (12, 14)], 'ffffff'); p.dots([(14 + (q % 4), 22 - q % 5), (18, 24 - (q + 2) % 6)], 'fffbe0'); fr.append(outline(p.a))
    save('ichor', np.concatenate(fr), (4, 'true'))
    # a cup of nectar with two handles
    p = Pic(); p.line(curve((8, 10), (1, 14), (9, 18)), 2, GOLD, 0.5, 0.4); p.line(curve((24, 10), (31, 14), (23, 18)), 2, GOLD, 0.5, 0.4); p.poly([(6, 8), (26, 8), (24, 17), (19, 21), (13, 21), (8, 17)], GOLD, 0.52, 0.5, round_=6); p.oval(16, 8.4, 10, 3, ramp('7a1440 b82a5a e85a7a ffa0a0 ffe0d0'), 0.55, 0.3); p.poly([(14.6, 20), (17.4, 20), (17.8, 26), (14.2, 26)], GOLD, 0.45, 0.4); p.oval(16, 27, 6.4, 2.2, GOLD, 0.52, 0.5); p.rows(9, 13, ['##.##.##.##.##', '#..#..#..#..#.'], {'#': '6e4216'}); p.dots([(12, 7), (13, 7), (19, 9)], 'fff4ec'); p.done('nectar')
    # the clew of Ariadne
    p = Pic(); r = ramp('5a0c14 8e161e c42c2c ec5a40 ffa070'); p.oval(15, 16, 10, 10, r, 0.5, 0.5, round_=9)
    for i in range(6): p.line(curve((6.5 + i, 10 + i * 2.6), (15, 3 + i * 4.6), (24, 9 + i * 2.4)), 0.9, r, 0.72 if i % 2 else 0.3, 0)
    for i in range(4): p.line(curve((8 + i * 2, 24 - i), (14 + i * 3, 18), (17 + i * 2, 7 + i)), 0.8, r, 0.78 if i % 2 else 0.36, 0)
    p.line(curve((22, 23), (30, 23), (28, 29)), 1.3, r, 0.7, 0); p.poly([(26, 27), (31, 27), (31, 31), (26, 31)], GOLD, 0.6, 0.4); p.done('ariadne_thread')


GIFTS = dict(asterion_labrys=('held_labrys', 90, 0, 45), chimera_breath=('held_chimera', 60, 10, 38), medusa_head=('held_medusa', 24, 6, 0), arachne_spindle=('held_spindle', 70, 30, 45), hephaestus_hammer=('held_hammer', 66, 12, 45), cerberus_collar=('held_collar', 24, 26, 0), achilles_spear=('held_achilles', 90, 80, 45),
             ares_sword=('held_ares', 90, 86, 45), poseidon_trident=('held_trident', 90, 86, 45), hades_bident=('held_bident', 90, 86, 45), zeus_bolt=('held_bolt', 90, 0, 50), kronos_harpe=('held_harpe', 90, 0, 60), aegis=('held_aegis', 12, 6, 0), mirror_shield=('held_mirror', 14, 6, 0),
             nemean_pelt=('nemean_pelt', 26, 8, 0), golden_fleece=('golden_fleece', 24, 10, 0), hades_helm=('hades_helm', 26, 10, 0), hermes_sandals=('hermes_sandals', 62, 14, 0), typhon_heart=('typhon_heart', 18, 8, 0))


def fleece():
    p = Pic(); w = ramp('8a5a10 c08a20 e8bc3c fae07c fff8c8 ffffff'); r = np.random.default_rng(4); body_ = [(7, 9), (12, 7), (20, 7), (25, 9), (29, 14), (25, 16), (25, 22), (29, 27), (25, 29), (21, 25), (16, 28), (11, 25), (7, 29), (3, 27), (7, 22), (7, 16), (3, 14)]; p.poly(body_, w, 0.42, 0.4, 0.2, round_=5); on = p.a[..., 3] > 0
    for q in range(46):
        x, y = r.uniform(4, 28), r.uniform(8, 28)
        if on[int(y), int(x)]: p.line(curve((x - 1.6, y + 0.6), (x - 0.4, y - 2.6), (x + 1.8, y + 0.4)), 1, w, 0.86 - 0.012 * y, 0); p.dots([(x, min(31, y + 1.4))], 'b07a18')
    p.oval(16, 7.6, 4, 4.4, w, 0.62, 0.4); p.line(curve((13, 5), (6, 2), (6.4, 9)), 2.4, GOLD, 0.5, 0.45, w1=1.2); p.line(curve((19, 5), (26, 2), (25.6, 9)), 2.4, GOLD, 0.5, 0.45, w1=1.2); p.dots([(14, 7), (18, 7)], '4a2a08'); p.dots([(15, 10), (16, 10), (17, 10)], '8a5a10'); p.done('golden_fleece')


def bolt():
    b = ramp('1c3cb0 3a78f0 7ab8ff c8e8ff ffffff'); fr = []; z = [(28, 1), (15, 11.5), (19.5, 14), (3, 30), (13.6, 19.6), (9, 17)]
    for q in range(6):
        p = Pic(); k = [0, 0.5, 0.2, 0.9, 0.3, 0.6][q]; a = 1.1 + k * 0.4; mid = [(16 + (x - 16) * 1, 16 + (y - 16)) for x, y in z]; p.poly([(28.6, 1), (13, 11.6), (18, 14.4), (2.4, 30.6), (16.6, 20), (11.6, 17.2)], b, 0.5 + 0.12 * k, 0.3, round_=3); p.poly([(27, 3), (15, 12), (20, 14.4), (5, 28.4), (14.6, 19.4), (12.6, 16.8)], b, 0.95, 0)
        p.line([(12.4, 12.6), (19.4, 19.4)], 4, GOLD, 0.55, 0.5); p.line([(14, 14.2), (17.8, 18)], 2, GOLD, 0.8, 0.3); r = np.random.default_rng(q + 5)
        for _ in range(5): x, y = r.uniform(3, 28), r.uniform(3, 28); p.dots([(x, y)], 'c8e8ff') if p.a[int(y), int(x), 3] == 0 and k > 0.25 else None
        fr.append(outline(p.a))
    save('zeus_bolt', np.concatenate(fr), (3, 'false'))


def sandals():
    p = Pic(); f = ramp('6a7288 a8b0c4 dce2ea ffffff'); l = ramp('3c2010 6e4420 a87038 d8a45c f4d090')
    for i, (x, y, ln) in enumerate(((13, 13, 12), (12, 16, 9), (11, 19, 6))): p.line(curve((17 - i, 17 + i * 1.4), (x - 4, y - 4), (17 - ln - i, 3 + i * 5)), 5 - i * 0.6, f, 0.62 - i * 0.05, 0.45, w1=1.4)
    p.poly([(15, 6), (21, 6), (21.6, 20), (28, 23), (29, 27), (13, 27), (14, 20)], ramp('a8683c cc8e58 e8b888'), 0.45, 0.3); p.poly([(12, 25), (29.6, 25), (30, 28.6), (12, 28.6)], l, 0.5, 0.4)
    for y in (8, 12.4, 16.8): p.line([(14.6, y + 1.6), (21.6, y)], 2.4, GOLD, 0.62, 0.4)
    p.line([(20, 20), (27, 25)], 2.2, GOLD, 0.6, 0.4); p.line([(26, 21.6), (23, 26)], 2, GOLD, 0.55, 0.4); p.done('hermes_sandals')


DRAWN = dict(golden_fleece=fleece, zeus_bolt=bolt, hermes_sandals=sandals)


def gifts():
    for name, (rig, yaw, pitch, turn) in GIFTS.items():
        r = ALL[rig]()
        r.paint()
        if rig == 'hermes_sandals': r.boxes = [b for b in r.boxes if 'left' not in b['bone']]
        if name in DRAWN: DRAWN[name](); continue
        thin = name in ('achilles_spear', 'poseidon_trident', 'hades_bident', 'ares_sword', 'zeus_bolt', 'kronos_harpe'); save(name, portrait(r, yaw, pitch, turn if yaw != 90 or pitch < 60 else 45, 31 if thin else 30, con=1.35 if thin else 1.25, gain=1.25 if thin else 1.15, crop=(0.3, 0, 1, 0.7) if thin and name not in ('ares_sword', 'kronos_harpe') else (0, 0, 1, 0.66) if name == 'nemean_pelt' else None))


def bows():
    for name, wood_, edge, gem in (('heracles_bow', ramp('1c0e0a 44260f 6c4420 a07040 d8b070'), ramp('0c2410 1c5a1c 4a9a2a a8e060'), '9cff4a'), ('artemis_bow', ramp('3a4a6a 7088b0 a8c0e0 e0f0ff ffffff'), ramp('8a6a20 d8a840 fbe89a ffffff'), '8adfff')):
        for i, pull in enumerate((0, 3, 5.5, 8)):
            p = Pic(); s = pull * 0.28; c0 = curve((5 + s, 7 - s * 0), (12 - s, 3.2), (20.5, 11.5)); a, b = (4.5 + s, 4.5 + s * 1.2), (27.5 - s * 1.2, 27.5 - s)
            g = (8 + pull * 0.0, 24); str0 = (16 - pull * 0.95 - 0, 16 + pull * 0.95); p.line([a, str0, b], 0.9, ramp('8a8a98 d8d8e4 ffffff'), 0.7, 0)
            if pull or name == 'x': p.line([str0, (24.5 - 0 + 1.5, 6.5 - 1)], 1.3, ramp('3c2010 7a4a24 b88048'), 0.6, 0.2); p.poly([(27.5, 3), (28.5, 8), (23, 3.4)], edge, 0.7, 0.3)
            p.line(curve(a, (14, 2.4 + s), (22.4, 9.4)), 2.2, wood_, 0.5, 0.45, w1=3.6); p.line(curve(b, (29.6 - s, 18), (22.4, 9.4)), 2.2, wood_, 0.45, 0.45, w1=3.6)
            p.line([(20.2, 8), (24, 11.8)], 4.6, edge, 0.5, 0.45); p.oval(a[0], a[1], 1.7, 1.7, edge, 0.6, 0.4); p.oval(b[0], b[1], 1.7, 1.7, edge, 0.55, 0.4); p.dots([(22, 9), (22, 10), (21, 9)], gem)
            for x, y in ((12, 5), (27, 19)): p.oval(x + 0.4, y, 1.4, 1.4, edge, 0.6, 0.4)
            p.done(name if i == 0 else f'{name}_pulling_{i - 1}')


# ---- books: every cover has the colour of its boss and an emblem in relief

EMBLEM = dict(
    minotaur=['#.......#', '##.....##', '.##...##.', '..#####..', '..#o#o#..', '..#####..', '...###...', '...o#o...', '...###...'], nemean_lion=['.#######.', '##.....##', '#.#...#.#', '#..o.o..#', '#...#...#', '#..###..#', '##.#.#.##', '.##...##.', '..#####..'],
    chimera=['..#...#..', '..##.##..', '...###...', '#..#.#..#', '##.###.##', '.#######.', '..#o#o#..', '...###...', '....#....'], medusa=['#.#.#.#.#', '.#######.', '##.###.##', '##o.#.o##', '#..###..#', '##.....##', '.#.###.#.', '..#...#..', '...###...'],
    arachne=['#...#...#', '.#.###.#.', '..#####..', '#########', '..#####..', '###.#.###', '..#####..', '.#.###.#.', '#..#.#..#'], talos=['..#####..', '.##...##.', '.#.o.o.#.', '.##...##.', '..#####..', '#..###..#', '##.###.##', '.#######.', '...#.#...'],
    cerberus=['#.#...#.#', '###...###', '#o#.#.#o#', '.######..', '.#o###o#.', '.#.###.#.', '..#####..', '...o#o...', '....#....'], hydra=['##.###.##', '#o.#o#.o#', '.#..#..#.', '.##.#.##.', '..#.#.#..', '..#####..', '...###...', '..#####..', '.##...##.'],
    scylla=['....#....', '...###...', '...#.#...', '#...#...#', '##.###.##', '.#.###.#.', '.#######.', '##.#.#.##', '#..#.#..#'], achilles=['..#####..', '.#######.', '.#.....#.', '.##.#.##.', '.#..#..#.', '.##.#.##.', '..#.#.#..', '..##.##..', '...#.#...'],
    ares=['....#....', '...###...', '...#.#...', '#..#.#..#', '.#.#.#.#.', '..#####..', '...###...', '..#.#.#..', '.#..#..#.'], poseidon=['#...#...#', '#...#...#', '##.###.##', '.#..#..#.', '.#######.', '....#....', '....#....', '....#....', '...###...'],
    hades=['#.......#', '#.......#', '##.....##', '.#.....#.', '.#######.', '....#....', '...###...', '....#....', '....#....'], zeus=['.....##..', '....##...', '...##....', '..#####..', '....##...', '...##....', '..##.....', '..#......', '.#.......'],
    kronos=['#########', '.#.....#.', '..#ooo#..', '...#o#...', '....#....', '...#.#...', '..#.o.#..', '.#.ooo.#.', '#########'], typhon=['....#....', '#...##..#', '##.###.##', '.#######.', '.##o#o##.', '..#####..', '#..###..#', '##.#.#.##', '.##...##.'], theogony=['#..###..#', '.#.###.#.', '..#####..', '###...###', '###.o.###', '###...###', '..#####..', '.#.###.#.', '#..###..#'])
COVER = dict(minotaur=('6a3418', 'f4c858'), nemean_lion=('a8721e', 'fff0b8'), chimera=('8e2410', 'ffb048'), medusa=('1f5a2c', 'c8f078'), arachne=('32184e', 'd8b8ff'), talos=('7e4a22', '8cc8a8'), cerberus=('1c2438', '7af0e4'), hydra=('14443c', 'a8f060'), scylla=('124a72', '9ae8f0'), achilles=('8a1c28', 'fbe89a'),
             ares=('5c0c14', 'ff8a5a'), poseidon=('0e3c78', '8ad8ff'), hades=('14121e', '3fe0d0'), zeus=('26407e', 'ffe67a'), kronos=('5a4420', 'ffe9a0'), typhon=('2a1418', 'ff7a28'), theogony=('d8d2cc', 'd89a34'))


def books():
    for who, (c, m) in COVER.items():
        rgb = hexc(c); hs = np.array(rgb, float); cov = np.stack([np.clip(hs * k + np.array([10, 0, 22]) * (1 - min(1, k)), 0, 255) for k in (0.42, 0.62, 0.84, 1.08, 1.4, 1.8)]); p = Pic(); g = GOLD if who != 'theogony' else GOLD
        p.poly([(7, 4), (26, 4), (27, 5), (27, 27), (25, 29), (8, 29), (5, 27), (5, 6)], cov, 0.4, 0.3, 0.1, round_=1.5); p.poly([(8, 25.2), (27, 25.2), (27, 28), (8, 28)], PAPYRUS, 0.75, 0.1, 0.2); p.rows(9, 26, ['#################'], {'#': 'b88c4c'}); p.poly([(5, 5), (8, 4), (8, 28), (5, 27)], cov, 0.34, 0.3, round_=1.5); p.poly([(8, 4), (26, 4), (26, 25), (8, 25)], cov, 0.56, 0.3, 0.16, round_=2)
        for x, y in ((9, 5), (23, 5), (9, 22), (23, 22)): p.poly([(x, y), (x + 2.6, y), (x + 2.6, y + 2.6), (x, y + 2.6)], g, 0.62, 0.4, round_=1.4)
        for y in (8, 15, 21): p.poly([(4.6, y), (8, y), (8, y + 1.6), (4.6, y + 1.6)], g, 0.55, 0.3)
        e = EMBLEM[who]; hi = np.array(hexc(m), float); lo = hi * 0.62 + np.array([10, 0, 24]) * 0.4; h = [[ch != '.' for ch in r] for r in e]
        for j, r in enumerate(e):
            for i, ch in enumerate(r):
                x, y = 13 + i, 10 + j
                if ch == '.':
                    if j and h[j - 1][i]: p.a[y, x, :3] *= 0.6
                    continue
                p.a[y, x, :3] = np.clip(hi * 1.15 + 12, 0, 255) if ch == '#' and (j == 0 or not h[j - 1][i]) else hi if ch == '#' else (255, 255, 255) if who != 'theogony' else hexc('b82a22')
                if ch == '#' and j + 1 < len(e) and not h[j + 1][i]: p.a[y, x, :3] = lo
        p.done('theogony' if who == 'theogony' else f'song_of_{who}')


def legs(n, plate, trim, strip, cloth_):
    p = Pic()
    for x in (6, 17): p.poly([(x + 0.4, 14), (x + 9, 14), (x + 8.4, 29), (x + 1, 29)], cloth_, 0.45, 0.4)
    for i in range(7): x = 4 + i * 3.5; p.poly([(x, 8), (x + 3.1, 8), (x + 3.1 + (i - 3) * 0.15, 21), (x + (i - 3) * 0.15, 21)], strip, 0.5 + 0.08 * (i % 2), 0.4, round_=1.6); p.poly([(x + (i - 3) * 0.15, 19), (x + 3.1 + (i - 3) * 0.15, 19), (x + 1.6 + (i - 3) * 0.15, 23)], trim, 0.62, 0.35, round_=1.5)
    p.poly([(3, 4), (29, 4), (28.6, 9.4), (3.4, 9.4)], plate, 0.52, 0.5, round_=2.5); p.oval(16, 7, 3.4, 3.4, trim, 0.62, 0.5); p.dots([(15, 6), (16, 6), (15, 7)], 'fffbe0'); p.done(f'{n}_leggings'); p = Pic()
    for x, k in ((2.4, 0), (16.4, 0.4)):
        p.poly([(x + 3, 5 + k), (x + 11.4, 5 + k), (x + 11, 23), (x + 3.4, 23)], plate, 0.52, 0.5, round_=4); p.poly([(x + 3.4, 20), (x + 11.2, 20), (x + 11.6, 27.4), (x, 27.4), (x + 0.4, 24)], plate, 0.45, 0.4, round_=3); p.poly([(x - 0.2, 26), (x + 11.8, 26), (x + 11.8, 28.6), (x - 0.2, 28.6)], LEATHER, 0.5, 0.35); p.poly([(x + 2.4, 5 + k), (x + 12, 5 + k), (x + 12, 7.6 + k), (x + 2.4, 7.6 + k)], trim, 0.6, 0.4, round_=1.5); p.line([(x + 6, 9), (x + 6, 18)], 1.4, trim, 0.7, 0.2)
    p.done(f'{n}_boots')


MOBS = dict(satyr=('7a4c34', 'e8d6b0', ['##...##', '#.....#', '##...##', '.#####.', '.#o#o#.', '..###..', '...#...']), hoplite=('b0702e', 'e4d4b0', ['.#####.', '#######', '#.....#', '##.#.##', '#..#..#', '##.#.##', '.#...#.']), harpy=('9c6c48', 'f0d2ba', ['#..#..#', '##.#.##', '#######', '#######', '.##.##.', '..#.#..', '.##.##.']), shade=('14141f', '3fe0d0', ['..###..', '.#####.', '.#o#o#.', '.#####.', '.#####.', '#######', '#.#.#.#']),
            empusa=('8e2a1c', 'ff9a3a', ['...#...', '..##.#.', '.####..', '.######', '##oo###', '#oooo##', '.####..']), automaton=('7e4a22', '6cc0a0', ['.#.#.#.', '#######', '.##o##.', '##ooo##', '.##o##.', '#######', '.#.#.#.']), spiderling=('2a1c3a', 'b88cf0', ['#.....#', '.#.#.#.', '..###..', '#######', '..###..', '.#.#.#.', '#.....#']))


def eggs():
    """eggs are painted from the faces of the creatures now, for all our mods in one place: tools/aether_art/eggs.py others write"""


def armour():
    for n in ('celestial_bronze', 'olympian_gold'):
        for piece, key, view, crop in (('helmet', 'h', (30, 10), None), ('chestplate', 'c', (18, 8), None), ): r = ALL[n](); r.paint(); r.boxes = [b for b in r.boxes if b['bone'][0] == key]; save(f'{n}_{piece}', portrait(r, *view, fill=29))
        legs(n, *((BRONZE, GOLD, LEATHER, RED) if n == 'celestial_bronze' else (OG, MARBLE, WHITECLOTH, PURPLE)))


SHOW = dict(minotaur=(28, 8), typhon=(20, 4), hydra=(34, 10), scylla=(22, 6), arachne=(32, 16), nemean_lion=(42, 10), chimera=(42, 10), cerberus=(34, 10))


def trophies():
    from lesser import ALL as A
    import trials, monsters, gods  # noqa
    for w in EMBLEM:
        if w == 'theogony': continue
        r = A[w](); pose = r.pose('idle', 0) if 'idle' in r.anims else None; save(f'{w}_trophy', portrait(r, *SHOW.get(w, (24, 6)), pose=pose, fill=31, con=1.3, gain=1.2))
    for w in ('satyr', 'hoplite', 'harpy', 'shade', 'empusa', 'automaton', 'spiderling'):
        r = A[w](); r.paint(); a = portrait(r, 26, 8, pose=r.pose('attack', 6), con=1.2); g = a[..., :3].mean(-1); on = a[..., 3] > 0; edge = on & ~nd.binary_erosion(on); q = np.clip((g - np.percentile(g[on & ~edge], 5)) / max(20, np.percentile(g[on & ~edge], 95) - np.percentile(g[on & ~edge], 5)), 0, 1); q = np.round(q * 7) / 7; a[..., :3] = np.where(edge[..., None], np.array([44, 40, 46]), np.stack([q * 120 + 96, q * 118 + 92, q * 110 + 94], -1)); save(f'petrified_{w}', a)


def sheet(path, names):
    W = 12; S = Image.new('RGB', (W * 106, (len(names) + W - 1) // W * 106), (120, 122, 130))
    for i, n in enumerate(names): im = Image.open(D / f'{n}.png').convert('RGBA').crop((0, 0, 32, 32)).resize((96, 96), 0); S.paste(im, (i % W * 106 + 5, i // W * 106 + 5), im)
    S.save(path)


if __name__ == '__main__':
    for f in (materials, bows, books, gifts, armour, eggs, trophies):
        if len(sys.argv) < 3 or f.__name__ in sys.argv[2:]: f()
    sheet(sys.argv[1], ALLNAMES)
