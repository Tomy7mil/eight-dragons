"""Everything on the screens: python3 gui.py [folder for a contact sheet]"""
import sys
from pathlib import Path
import re
sys.path.insert(0, str(Path(__file__).parent))
from glyphs import *
from glyphs_more import CRAFT, WEAPON, TALENT, HIDDEN, trophy

R = Path(__file__).resolve().parents[2] / 'heroes/src/main'
T = R / 'resources/assets/dragon_heroes/textures'
colors = {}
for f in ('Race', 'Vocation', 'Stat', 'Weapon', 'Talent'):
    s = (R / f'java/dragonheroes/{f}.java').read_text()
    for name, c in re.findall(r'(?:^    |\), )([A-Z_]+)\((?:[\d.]+F?, )?0x([0-9A-Fa-f]{6})', s, re.M): colors[f, name.lower()] = int(c, 16)


def save(im, name):
    p = T / name
    p.parent.mkdir(parents=True, exist_ok=True)
    im.save(p)


def nine(size, corner, hover=False, dark=.9, line_=GOLD):
    """A dark board with a double thread of gold; the corners have an ornament."""
    n = size
    y, x = np.mgrid[0:n, 0:n] + .5
    e = np.minimum(np.minimum(x, n - x), np.minimum(y, n - y))
    rng = np.random.default_rng(2)
    base = np.array((22, 18, 17) if not hover else (52, 40, 22), float)
    out = np.zeros((n, n, 4))
    out[..., :3] = base * (1 + (nd.gaussian_filter(rng.random((n, n)), 1.2)[..., None] - .5) * .5)
    out[..., 3] = 255 * dark
    cx, cy = np.minimum(x, n - x), np.minimum(y, n - y)
    gold = np.array((196, 150, 74) if not hover else (250, 214, 128), float)
    lit = np.where(y < n / 2, 1.12, .8)[..., None]
    outer = (e > 2) & (e < 3.6)
    out[outer, :3] = (gold * lit)[outer]
    inner = (e > 6) & (e < 6.9)
    out[inner, :3] = (gold * .45 * lit)[inner]
    d = np.abs(cx - 5) + np.abs(cy - 5)
    k = corner
    for (px, py, r) in ((5, 5, 5),):
        dia = np.abs(cx - px) + np.abs(cy - py) < r
        out[dia, :3] = (gold * lit * 1.1)[dia]
        hole = np.abs(cx - px) + np.abs(cy - py) < r - 2.6
        out[hole, :3] = base * .6
    arc = (np.abs(np.hypot(cx - 3, cy - 3) - k * .62) < .8) & (cx > 6) & (cy > 6)
    out[arc, :3] = (gold * .75 * lit)[arc]
    out[e < 2, 3] *= np.clip(e[e < 2] / 2, 0, 1)
    out[e < 2, :3] = 6
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), 'RGBA')


def divider(w=512, h=18):
    y, x = np.mgrid[0:h, 0:w] + .5
    t = np.abs(x / w * 2 - 1)
    out = np.zeros((h, w, 4))
    out[..., :3] = (214, 168, 88)
    dy = np.abs(y - h / 2)
    a = np.clip(1.6 - dy, 0, 1) * np.clip((1 - t) * 1.6, 0, 1)
    a = np.maximum(a, (np.abs(x - w / 2) + dy < 7) * 1.0)
    hole = np.abs(x - w / 2) + dy < 3
    a = np.maximum(a, np.clip(1.4 - np.abs(np.abs(x - w / 2) - 14 + dy * 1.6), 0, 1) * (dy < 5))
    out[hole, :3] = (40, 26, 14)
    out[..., 3] = a * 255
    out[..., :3] *= np.clip(1.25 - y / h * .6, 0, 1.3)[..., None]
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), 'RGBA')


def background(w=960, h=540):
    """Night with embers: a tree of light far behind."""
    rng = np.random.default_rng(8)
    y, x = np.mgrid[0:h, 0:w]
    u, v = (x / w - .5) * w / h, y / h
    fog = sum(nd.zoom(rng.random((int(h / s) + 3, int(w / s) + 3)), s, order=3)[:h, :w] * k for s, k in ((160, .5), (70, .28), (28, .14), (10, .08)))
    glow = np.exp(-((u / .34) ** 2 + ((v - .42) / .52) ** 2)) * .8
    out = np.zeros((h, w, 3))
    out += np.array((11, 10, 13)) + fog[..., None] * np.array((26, 22, 24)) + (glow * (.45 + fog * .9))[..., None] * np.array((92, 64, 26))
    # the tree
    m = np.zeros((h, w))
    def branch(px, py, a, l, wd, deep):
        n = int(l * h / 2) + 2
        for i in range(n):
            a += rng.normal(0, .035)
            px += math.cos(a) * l / n; py += math.sin(a) * l / n
            X_, Y_ = int((px * h / w + .5) * w), int(py * h)
            r = max(1, int(wd * h * (1 - i / n * .45)))
            if r <= X_ < w - r and r <= Y_ < h - r: m[Y_ - r:Y_ + r, X_ - r:X_ + r] = np.maximum(m[Y_ - r:Y_ + r, X_ - r:X_ + r], .35 + .65 * wd / .02)
        if deep:
            for s in (-1, 1): branch(px, py, a + s * rng.uniform(.28, .62), l * rng.uniform(.66, .84), wd * .62, deep - 1)
            if rng.random() < .5: branch(px, py, a + rng.uniform(-.2, .2), l * .7, wd * .55, deep - 1)
    branch(0, 1.0, -math.pi / 2, .3, .017, 7)
    m = np.clip(m, 0, 1)
    light = nd.gaussian_filter(m, 1.1) * .55 + nd.gaussian_filter(m, 7) * .8 + nd.gaussian_filter(m, 26) * .9
    out += light[..., None] * np.array((150, 108, 46)) * (.35 + .75 * np.exp(-((v - .35) / .5) ** 2))[..., None]
    for _ in range(260):
        ex, ey, r, k = rng.integers(0, w), rng.integers(0, h), rng.uniform(.6, 1.7), rng.uniform(.25, 1)
        y0, x0 = max(0, ey - 5), max(0, ex - 5)
        yy, xx = np.mgrid[y0:min(h, ey + 6), x0:min(w, ex + 6)]
        out[y0:min(h, ey + 6), x0:min(w, ex + 6)] += (np.exp(-((yy - ey) ** 2 + (xx - ex) ** 2) / r ** 2) * k)[..., None] * np.array((210, 150, 70))
    out *= (1.05 - .75 * np.clip(np.hypot(u / (w / h) * 1.9, (v - .5) * 1.7), 0, 1.25) ** 2)[..., None]
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), 'RGB')


def arrow(left):
    g = Glyph().poly((-.55, 0), (.4, -.7), (.18, 0), (.4, .7))
    if not left: g.m = g.m[:, ::-1]
    return compose(g.m, size=32)


def halo(n=128):
    y, x = (np.mgrid[0:n, 0:n] + .5) / n * 2 - 1
    r = np.hypot(x, y)
    out = np.zeros((n, n, 4)); out[..., :3] = 255
    out[..., 3] = np.clip(1 - r, 0, 1) ** 2 * 255
    return Image.fromarray(out.astype(np.uint8), 'RGBA')


def floor_ring(n=256):
    """The circle under the feet of the hero."""
    y, x = (np.mgrid[0:n, 0:n] + .5) / n * 2 - 1
    r, a = np.hypot(x, y), np.arctan2(y, x)
    v = np.clip(1 - np.abs(r - .9) / .02, 0, 1) + np.clip(1 - np.abs(r - .74) / .012, 0, 1) * .8
    v += np.clip(1 - np.abs(r - .82) / .05, 0, 1) * (np.cos(a * 24) > .3) * .7
    s = Glyph().star(0, 0, .72, .5, 8).m[::2, ::2]
    v += (nd.binary_dilation(s, iterations=2) & ~s) * .8
    v += np.clip(1 - np.abs(r - .42) / .012, 0, 1) * .7
    out = np.zeros((n, n, 4)); out[..., :3] = (255, 226, 158); out[..., 3] = np.clip(v, 0, 1) * 255
    return Image.fromarray(out.astype(np.uint8), 'RGBA')


def item(m, tone, size=16, glow=None):
    """Icons for the hand: few pixels, a dark rim."""
    a = np.asarray(compose(m, tone, 64, edge=(24, 14, 10), round_=.16)).astype(float)
    k = 64 // size
    al = a[..., 3:] / 255
    p = np.concatenate([a[..., :3] * al, al], -1).reshape(size, k, size, k, 4).mean((1, 3))
    rgb = p[..., :3] / np.maximum(p[..., 3:], 1e-6)
    lum = rgb.mean(-1, keepdims=True); rgb = lum + (rgb - lum) * 1.15
    return Image.fromarray(np.concatenate([np.clip(np.round(rgb / 12) * 12, 0, 255), (p[..., 3:] > .42) * 255], -1).astype(np.uint8), 'RGBA')


def items():
    out = {}
    for i in range(4):
        s = (.62, .74, .86, .97)[i]
        g = Glyph().disc(0, 0, s, s * .94)
        if i > 1: g.star(0, 0, 1.0, s * .82, 8)
        g.cut(lambda c: c.line((0, -s * .7), (0, s * .7), w=.07).line((-s * .62, -s * .1), (0, s * .25), (s * .62, -s * .1), w=.07).line((-s * .5, -s * .5), (0, -s * .12), (s * .5, -s * .5), w=.06))
        out[f'golden_rune_{i + 1}'] = item(g.m, [tones(0xC89048), GOLD, tones(0xFFCF50), tones(0xFFE9A0)][i], 32)
    frame = Glyph().ring(0, -.22, .58, .13).line((0, .4), (0, .92), w=.11).star(0, -.88, .16, .07, 4).disc(.62, -.22, .13, both=True)
    im = item(frame.m, GOLD, 32)
    glass = Glyph().disc(0, -.22, .47).m
    g = item(glass, tones(0x9AD8F0), 32)
    g.alpha_composite(im)
    out['fate_mirror'] = g
    board, horns = trophy()
    im = item(board.m, tones(0x7A4A2A), 32)
    im.alpha_composite(item(horns.m, tones(0xE8DCC0), 32))
    out['nemesis_trophy'] = im
    return out


def tomb():
    r = np.random.default_rng(12)
    y, x = np.mgrid[0:16, 0:16]
    n = nd.zoom(r.random((6, 6)), 16 / 6, order=1)[:16, :16] * .6 + r.random((16, 16)) * .4
    stone = ramp([(38, 40, 48), (66, 70, 80), (92, 97, 108), (122, 128, 138)], n * .8 + .1 - y / 16 * .12)
    crack = np.abs(x - 11 + np.sin(y * .9) * 1.4) < .5
    stone[crack & (y > 8)] *= .62
    stone[(r.random((16, 16)) > .93) & (y > 9)] = (70, 92, 62)
    trim = ramp([(70, 44, 18), (140, 94, 38), (208, 156, 66), (250, 218, 130)], np.clip(.55 + (r.random((16, 16)) - .5) * .4 - (y % 4 == 3) * .3, 0, 1))
    wax = ramp([(170, 150, 110), (226, 212, 176), (250, 244, 220)], .6 + (r.random((16, 16)) - .5) * .4)
    return {n_: Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGB') for n_, a in (('tomb_stone', stone), ('tomb_trim', trim), ('tomb_wax', wax))}


if __name__ == '__main__':
    sheet = []
    for kind, all_ in (('race', RACE), ('vocation', VOCATION)):
        for n, g in all_.items():
            im = medal(g.m, colors[kind.capitalize(), n]); save(im, f'gui/{kind}/{n}.png'); sheet.append(im)
    for n, g in CRAFT.items():
        im = medal(g.m, colors['Vocation', n], metal_=SILVER); save(im, f'gui/craft/{n}.png'); sheet.append(im)
    for n, g in TALENT.items():
        im = medal(g.m, colors['Talent', n]); save(im, f'gui/talent/{n}.png'); sheet.append(im)
    for n, g in WEAPON.items():
        im = compose(g.m, tones(colors['Weapon', n]), 64); save(im, f'gui/weapon/{n}.png'); sheet.append(im)
    im = compose(HIDDEN.m, [(120, 120, 120), (180, 180, 180), (225, 225, 225), (255, 255, 255), (255, 255, 255)], 32); save(im, 'gui/hidden.png'); sheet.append(im.resize((64, 64), 0))
    save(compose(crescent(Glyph(), -.1, 0, .82, .42, -.12, .72).star(.42, -.3, .26, .09, 4).m, tones(0xF0C878), 64).resize((18, 18), Image.LANCZOS), 'mob_effect/rested.png')
    for n, g in STAT.items():
        im = compose(g.m, tones(colors['Stat', n]), 32, round_=.12); save(im, f'gui/stat/{n}.png'); sheet.append(im.resize((64, 64), 0))
    im = compose(RUNE.m, GOLD, 64, glow=0xFFB040); save(im, 'gui/rune.png'); sheet.append(im)
    save(nine(96, 24), 'gui/panel.png'); save(nine(96, 24, True), 'gui/panel_hover.png'); save(divider(), 'gui/divider.png'); save(background(), 'gui/background.png')
    save(arrow(True), 'gui/arrow_left.png'); save(arrow(False), 'gui/arrow_right.png'); save(halo(), 'gui/halo.png'); save(floor_ring(), 'gui/circle.png')
    for n, im in tomb().items(): save(im, f'block/{n}.png')
    g = Glyph().poly((-.6, .85), (-.6, -.3), (-.42, -.72), (0, -.9), (.42, -.72), (.6, -.3), (.6, .85)).cut(lambda c: c.line((0, -.5), (0, .3), w=.07).line((-.26, -.2), (.26, -.2), w=.07)).line((-.85, .88), (.85, .88), w=.09)
    save(compose(g.m, SILVER, 32), 'gui/tomb.png')
    for n, im in items().items(): save(im, f'item/{n}.png'); sheet.append(im.resize((64, 64), 0))
    if len(sys.argv) > 1:
        out = Image.new('RGB', (12 * 72, 9 * 72), (38, 34, 36))
        for k, im in enumerate(sheet): out.paste(im, (k % 12 * 72 + 4, k // 12 * 72 + 4), im)
        out.save(sys.argv[1] + '/icons.png')
