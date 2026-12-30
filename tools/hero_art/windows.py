"""One look for all windows: a dark board with a thread of gold, as the sheet and the Chronicle have it. Everything is drawn here from nothing; windows.json only says where the slots of the game are.
python3 windows.py [folder for a contact sheet]"""
import json
import sys
from pathlib import Path
import numpy as np
from PIL import Image
from scipy import ndimage as nd

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / 'heroes/src/main/resources/assets/minecraft/textures/gui'
K = 2  # pixels for each unit of the screen
BASE, SLOT, DEEP = np.array((25, 21, 20.)), np.array((62, 54, 50.)), np.array((11, 9, 11.))
GOLD, PALE, DIM = np.array((196, 150, 74.)), np.array((250, 214, 128.)), np.array((118, 92, 54.))
RED = np.array((196, 74, 54.))
made = {}


class Sheet:
    """w and h in units of the screen."""
    def __init__(self, w, h, tw=None, th=None):
        self.w, self.h = w, h
        n, m = (th or h) * K, (tw or w) * K
        self.y, self.x = (np.mgrid[0:n, 0:m] + .5) / K
        self.rgb, self.a = np.zeros((n, m, 3)), np.zeros((n, m))
        self.grain = nd.gaussian_filter(np.random.default_rng(4).random((n, m)), 1.4); self.grain = (self.grain - self.grain.mean()) / self.grain.std()

    def put(self, mask, color, a=1.):
        m = np.clip(np.asarray(mask, float), 0, 1) * a
        old = self.a; new = m + old * (1 - m); k = np.where(new > 0, m / np.maximum(new, 1e-6), 0)[..., None]
        self.rgb = self.rgb * (1 - k) + np.asarray(color, float) * k; self.a = new

    def box(self, x, y, w, h):
        return (self.x >= x) & (self.x < x + w) & (self.y >= y) & (self.y < y + h)

    def edge(self, x, y, w, h):
        """How far inside the box, less than 0 outside."""
        return np.minimum(np.minimum(self.x - x, x + w - self.x), np.minimum(self.y - y, y + h - self.y))

    def line(self, x0, y0, x1, y1, color, thick=1., a=1.):
        dx, dy = x1 - x0, y1 - y0; t = np.clip(((self.x - x0) * dx + (self.y - y0) * dy) / max(dx * dx + dy * dy, 1e-6), 0, 1)
        self.put(np.clip((thick / 2 - np.hypot(self.x - x0 - t * dx, self.y - y0 - t * dy)) * K + .5, 0, 1), color, a)

    def shape(self, points, color, a=1., rim=None):
        m = self.inside(points)
        self.put(m, color, a)
        if rim is not None: self.put(m & ~nd.binary_erosion(m), rim, a)

    def inside(self, points):
        m = np.zeros(self.a.shape, bool); n = len(points)
        for i in range(n):
            (x0, y0), (x1, y1) = points[i], points[(i + 1) % n]
            if y0 == y1: continue
            m ^= ((self.y >= min(y0, y1)) & (self.y < max(y0, y1))) & (self.x < x0 + (self.y - y0) * (x1 - x0) / (y1 - y0))
        return m

    # ---- parts

    def frame(self, x, y, w, h, fill=BASE, gold=GOLD, a=.97, corners=True, second=True):
        e = self.edge(x, y, w, h); r = np.minimum(self.x - x, x + w - self.x) + np.minimum(self.y - y, y + h - self.y)  # corners a little cut
        inside = (e > 0) & (r > 1.6)
        self.put(inside, fill * (1 + self.grain[..., None] * .05), a)
        self.put(inside & ((e < .6) | (r < 2.3)), (6, 5, 6))
        lit = np.where(self.y < y + h / 2, 1.1, .82)[..., None]
        self.put(inside & (e > 1.4) & (e < 2.1), gold * lit)
        if second: self.put(inside & (e > 3.4) & (e < 3.9), gold * lit * .42)
        if corners:
            cx, cy = np.minimum(self.x - x, x + w - self.x), np.minimum(self.y - y, y + h - self.y); d = np.abs(cx - 2.6) + np.abs(cy - 2.6)
            self.put((d < 2.6) & inside, gold * lit); self.put((d < 1.1) & inside, fill * .5)

    def sunk(self, x, y, w, h, fill=SLOT, rim=True):
        """Where something lies: x, y, w, h of what is inside."""
        if rim:
            self.put(self.box(x - 1, y - 1, w + 2, h + 2), DIM * .72)
            self.put(self.box(x - .5, y - .5, w + 1, h + 1), (9, 7, 8))
            self.put(self.box(x, y, w + .5, h + .5), DIM * .5)
        f = np.clip((self.y - y) / max(h, 1), 0, 1)[..., None]
        self.put(self.box(x, y, w, h), fill * (.86 + .24 * f) * (1 + self.grain[..., None] * .03))

    def pit(self, x, y, w, h, glow=True):
        self.sunk(x, y, w, h, DEEP)
        if glow:
            g = np.exp(-(((self.x - x - w / 2) / (w * .5)) ** 2 + ((self.y - y - h * .62) / (h * .55)) ** 2) * 1.4); self.put(self.box(x, y, w, h), GOLD, g * .2)

    def arrow(self, x, y, w=22, h=15, color=DIM, a=.9, full=True):
        m = y + h / 2; head = w - h / 2 - .5; p = [(x, m - 1.5), (x + head, m - 1.5), (x + head, y), (x + w, m), (x + head, y + h), (x + head, m + 1.5), (x, m + 1.5)]
        self.shape(p, color * (1 if full else .45), a, color)

    def plus(self, x, y, s=13, color=DIM):
        c = s / 2; self.put(self.box(x, y + c - 1.5, s, 3) | self.box(x + c - 1.5, y, 3, s), color, .9)

    def flame(self, x, y, color=DIM, inner=None, s=14):
        k = s / 14
        def at(points, f=1.): return [(x + (7 + (a - 7) * f) * k, y + (14 + (b - 14) * f) * k) for a, b in points]
        body = [(6.6, 0), (8.6, 2.6), (9.4, 5.4), (10.6, 4.2), (12.2, 7.4), (12.4, 10.2), (11, 12.8), (8.8, 14), (5.2, 14), (3, 12.8), (1.6, 10.2), (1.9, 7), (3.2, 5), (4, 6.8), (5.6, 4.6)]
        self.shape(at(body), color)
        if inner is not None: self.shape(at(body, .56), inner)

    def hammer(self, x, y, color=GOLD):
        for c, g in (((8, 6, 7), 2.2), (color, 0)):
            self.line(x + 3, y + 22, x + 15, y + 9, np.asarray(c, float) * (.8 if g == 0 else 1), 2.6 + g)
            self.shape([(x + 10 - g / 2, y + 3 - g / 2), (x + 15, y - 1 - g / 2), (x + 23 + g / 2, y + 7), (x + 18, y + 12 + g / 2)], c)

    def image(self):
        out = np.zeros((*self.a.shape, 4)); out[..., :3] = np.clip(self.rgb, 0, 255); out[..., 3] = np.clip(self.a * 255, 0, 255)
        return Image.fromarray(np.round(out).astype(np.uint8), 'RGBA')


def save(sheet, name, scaling=None):
    p = OUT / (name + '.png'); p.parent.mkdir(parents=True, exist_ok=True); im = sheet.image() if isinstance(sheet, Sheet) else sheet
    im.save(p, optimize=True); made[name] = im
    meta = p.parent / (p.name + '.mcmeta')
    if scaling: meta.write_text(json.dumps({'gui': {'scaling': scaling}}, indent=2) + '\n')
    elif meta.exists(): meta.unlink()


def nine(w, h, border, stretch=False):
    s = dict(type='nine_slice', width=w, height=h, border=border)
    if stretch: s['stretch_inner'] = True
    return s


# ---- the windows

def windows():
    for name, what in json.loads((Path(__file__).parent / 'windows.json').read_text()).items():
        base = Path(name).stem; wide = 512 if base == 'villager' else 256; s = Sheet(256, 256, wide, 256); x, y, w, h = what['window']; s.frame(x, y, w, h)
        for r in what['dark']: s.pit(*r)
        for a, b, c, d in what['slots']:
            if base == 'crafter' and c == 14: a, b, c, d = a - 1, b - 1, 16, 16
            if base == 'brewing_stand' and c == 17: c = 16
            if base == 'villager' and c == 88: s.pit(a, b, c, d, False); continue
            s.sunk(a, b, c, d, SLOT * .7 if c not in (16, 24) else SLOT)
        if base in ('furnace', 'blast_furnace', 'smoker'): s.arrow(80, 35, full=False); s.flame(56, 36, DIM * .8)
        if base == 'crafting_table': s.arrow(90, 35)
        if base == 'inventory': s.arrow(135, 29, 16, 13)
        if base == 'anvil': s.hammer(16, 9); s.plus(53, 48); s.arrow(102, 48)
        if base == 'smithing': s.hammer(5, 8); s.arrow(68, 48)
        if base == 'grindstone':
            s.arrow(95, 34)
            for a in (30, 73): s.frame(a, 25, 10, 44, SLOT * .8, DIM, corners=False, second=False)
            s.put(((np.abs(np.hypot(s.x - 57, s.y - 38) - 24) < 1)) & (s.y > 12) & (s.y < 62), DIM, .6)
            for a in (19, 40): s.sunk(49, a, 16, 16)
        if base == 'cartography_table': s.plus(16, 35); s.arrow(37, 34, 24, 15); s.pit(67, 13, 66, 66, False)
        if base == 'brewing_stand':
            for x0, y0, x1, y1 in ((34, 25, 47, 25), (47, 25, 47, 46), (47, 46, 60, 46), (87, 35, 87, 57), (72, 46, 102, 46), (64, 46, 64, 50), (110, 46, 110, 50), (102, 46, 110, 46)): s.line(x0, y0, x1, y1, DIM * .8, 1.4)
            s.sunk(60, 44, 18, 4, DEEP)
            for a, b in ((79, 17), (56, 51), (79, 58), (102, 51)): s.sunk(a, b, 16, 16)
            s.shape([(99, 17), (104, 17), (104, 38), (107, 38), (101.5, 44), (96, 38), (99, 38)], DIM * .5)
        if base == 'crafter': s.frame(129, 30, 26, 26, SLOT * .8, DIM, corners=False, second=False); s.arrow(93, 36, 30, 14)
        if base == 'enchanting_table':
            s.sunk(60, 14, 108, 57, DEEP)
            s.shape([(12, 22), (33, 18), (33, 37), (12, 41)], SLOT * .6, 1, DIM); s.shape([(33, 18), (54, 22), (54, 41), (33, 37)], SLOT * .6, 1, DIM)
        if base in ('horse', 'nautilus'): s.sunk(80, 18, 88, 52, SLOT * .55)
        if base == 'loom':
            s.sunk(60, 13, 56, 56, DEEP); s.sunk(141, 8, 20, 40, DEEP)
            for a in (8, 51): s.frame(a, 14, 4, 54, SLOT * .8, DIM, corners=False, second=False)
            for b in range(20, 66, 4): s.line(12, b, 51, b, DIM * .5, .5, .5)
            for a, b, c, d in what['slots']:
                if b < 70 and c == 16: s.sunk(a, b, 16, 16)
        if base == 'stonecutter': s.sunk(52, 15, 64, 54, DEEP)
        if base == 'villager': s.arrow(186, 37); s.sunk(94, 18, 6, 140, DEEP)
        if base == 'beacon':
            s.pit(8, 8, 104, 90); s.pit(116, 8, 106, 90)
            for a, b in ((27, 33), (27, 58), (27, 84), (167, 35)): s.shape([(a - 9, b + 5), (a, b - 6), (a + 9, b + 5)], (54, 120, 84), 1, (110, 214, 150)); s.shape([(a - 2, b - 4), (a, b - 7), (a + 2, b - 4)], PALE)
        if base == 'tab_inventory': s.line(175, 114, 186, 125, RED, 1.8); s.line(186, 114, 175, 125, RED, 1.8)
        if base == 'recipe_book':
            s.pit(8, 8, 132, 151, False)
            s.put(np.abs(np.hypot(s.x - 15, s.y - 17) - 3) < .7, DIM); s.line(17.2, 19.2, 20, 22, DIM, 1.6)
        save(s, name[:-4])


# ---- the pieces that lie on them

def board(w, h, fill, gold, a=1., deep=False):
    s = Sheet(w, h); e = s.edge(0, 0, w, h); f = (s.y / h)[..., None]
    s.put(e > 0, fill * ((.82 + .3 * f) if deep else (1.2 - .34 * f)) * (1 + s.grain[..., None] * .03), a); s.put((e > 0) & (e < .5), (6, 5, 6)); s.put((e >= .5) & (e < 1), gold * np.where(s.y < h / 2, 1.05, .8)[..., None])
    return s


def pieces():
    on, off, hot = GOLD * .62, DIM * .45, PALE
    for suffix, fill, gold in (('', BASE * 1.35, on), ('_highlighted', np.array((66, 50, 28.)), hot), ('_disabled', BASE * .9, off)): save(board(200, 20, fill, gold), 'sprites/widget/button' + suffix, nine(200, 20, 3))
    for suffix, gold in (('', on * .8), ('_highlighted', hot)):
        save(board(200, 20, DEEP, gold, deep=True), 'sprites/widget/text_field' + suffix, nine(200, 20, 1)); save(board(200, 20, DEEP * 1.4, gold, deep=True), 'sprites/widget/slider' + suffix, nine(200, 20, 1))
        s = board(8, 20, np.array((92, 70, 38.)) * (1.25 if suffix else 1), hot if suffix else GOLD); s.line(4, 6, 4, 14, DEEP, .8, .7); save(s, 'sprites/widget/slider_handle' + suffix, nine(8, 20, dict(left=2, top=2, right=2, bottom=3)))
        s = board(20, 20, DEEP, gold, deep=True); save(s, 'sprites/widget/checkbox' + suffix)
        s = board(20, 20, DEEP, gold, deep=True); s.line(5, 10.5, 8.5, 14.5, PALE, 2); s.line(8.5, 14.5, 15, 5.5, PALE, 2); save(s, 'sprites/widget/checkbox_selected' + suffix)
        for sel, fill in (('', BASE * .8), ('_selected', BASE * 1.5)):
            s = Sheet(130, 24); e = np.minimum(np.minimum(s.x, 130 - s.x), s.y); s.put(e > 0, fill * (1.2 - .3 * (s.y / 24))[..., None]); s.put((e > 0) & (e < .5), (6, 5, 6)); s.put((e >= .5) & (e < 1), (hot if suffix or sel else on * .7)); save(s, f'sprites/widget/tab{sel}{suffix}', nine(130, 24, dict(left=2, top=2, right=2, bottom=0)))
    save(board(6, 32, np.array((126, 96, 52.)), GOLD), 'sprites/widget/scroller', nine(6, 32, 1)); save(board(6, 32, DEEP, DEEP, deep=True), 'sprites/widget/scroller_background', nine(6, 32, 1))
    # what one is told at the mouse
    s = Sheet(100, 100); e = s.edge(0, 0, 100, 100); s.put(e > 5.5, BASE * .82, .96); save(s, 'sprites/tooltip/background', nine(100, 100, 9))
    s = Sheet(100, 100); e = s.edge(0, 0, 100, 100); s.put((e > 5.5) & (e < 6), (6, 5, 6)); s.put((e > 6.4) & (e < 7), GOLD * np.where(s.y < 50, 1, .7)[..., None]); cx, cy = np.minimum(s.x, 100 - s.x), np.minimum(s.y, 100 - s.y); s.put(np.abs(cx - 7) + np.abs(cy - 7) < 1.6, PALE); save(s, 'sprites/tooltip/frame', nine(100, 100, 10, True))
    for name in ('advancement', 'recipe', 'system', 'tutorial', 'now_playing'):
        s = Sheet(160, 32); s.frame(0, 0, 160, 32); save(s, 'sprites/toast/' + name, nine(160, 32, 6) if name in ('system', 'now_playing') else None)
    s = Sheet(236, 34); s.frame(0, 0, 236, 34); save(s, 'sprites/popup/background', nine(236, 34, 6))
    # friends and other players
    for n in ('social_interactions/background', 'friends/background', 'friends/background_dark'):
        s = Sheet(236, 34); s.frame(0, 0, 236, 34); save(s, 'sprites/' + n, nine(236, 34, 8))
    s = Sheet(16, 16); s.put(s.box(0, 0, 16, 16), DEEP * 1.5); save(s, 'sprites/friends/background_light')
    s = Sheet(160, 32); s.frame(0, 0, 160, 32); save(s, 'sprites/friends/toast_background', nine(160, 32, 6))
    for n, fill, gold in (('', BASE * 1.35, on), ('_highlighted', np.array((66, 50, 28.)), hot), ('_selected', np.array((92, 68, 34.)), PALE), ('_focused', np.array((92, 68, 34.)), hot)): save(board(200, 20, fill, gold), 'sprites/friends/tab' + n, nine(200, 20, 3))
    for n, fill, gold in (('', BASE * 1.35, on), ('_highlighted', np.array((66, 50, 28.)), hot), ('_disabled', BASE * .9, off)):
        for shut in ('locked', 'unlocked'):
            s = board(20, 20, fill, gold); c = PALE if not n else gold; up = 0 if shut == 'locked' else -1.5
            s.line(7.5, 10 + up, 7.5, 6.5 + up, c, 1.4); s.line(7.5, 6 + up, 12.5, 6 + up, c, 1.4); s.line(12.5, (10 if shut == 'locked' else 8) + up, 12.5, 6.5 + up, c, 1.4); s.put(s.box(5.5, 9.5, 9, 6.5), c); s.put(s.box(9.4, 11.5, 1.2, 2.6), DEEP); save(s, f'sprites/widget/{shut}_button{n}')
    # slots
    s = Sheet(18, 18); s.sunk(1, 1, 16, 16); save(s, 'sprites/container/slot')
    for w, h, n in ((110, 16, ''), (110, 16, '_disabled')): save(board(w, h, DEEP if not n else BASE, on if not n else off, deep=True), 'sprites/container/anvil/text_field' + n)
    for name in ('creative_inventory', 'loom', 'stonecutter', 'villager'):
        w, h = (6, 27) if name == 'villager' else (12, 15)
        for n, fill, gold in (('', np.array((110, 84, 46.)), PALE), ('_disabled', BASE * 1.4, off)):
            s = board(w, h, fill, gold)
            for i in (-2, 0, 2): s.line(3, h / 2 + i, w - 3, h / 2 + i, DEEP, .6, .7)
            save(s, f'sprites/container/{name}/scroller{n}')
    for name, w, h, states in (('stonecutter/recipe', 16, 18, ('', '_highlighted', '_selected')), ('loom/pattern', 14, 14, ('', '_highlighted', '_selected')), ('beacon/button', 22, 22, ('', '_highlighted', '_selected', '_disabled'))):
        for n in states: save(board(w, h, {'': BASE * 1.6, '_highlighted': np.array((74, 56, 32.)), '_selected': np.array((104, 78, 40.)), '_disabled': BASE * .8}[n], {'': on * .7, '_highlighted': hot, '_selected': PALE, '_disabled': off}[n]), 'sprites/container/' + name + n)
    for n in ('', '_highlighted', '_disabled'):
        # a strip of old paper, for the letters on it are dark
        s = Sheet(108, 19); e = s.edge(0, 0, 108, 19); paper = {'': np.array((178, 152, 106.)), '_highlighted': np.array((214, 188, 132.)), '_disabled': np.array((84, 72, 54.))}[n]
        s.put(e > 0, paper * (1 + s.grain[..., None] * .05) * np.clip(.84 + e * .03, 0, 1)[..., None]); s.put((e > 0) & (e < .5), (10, 8, 8)); s.put((e >= .5) & (e < 1), hot if n == '_highlighted' else on); s.put(s.box(19, 1, .5, 17), (70, 52, 30), .7); save(s, 'sprites/container/enchanting_table/enchantment_slot' + n)
    for n, gold in (('', on), ('_ambient', np.array((92, 170, 190.)))): save(board(32, 32, BASE, gold), 'sprites/container/inventory/effect_background' + n, nine(32, 32, 4))
    for name in ('furnace', 'blast_furnace', 'smoker'):
        s = Sheet(24, 16); s.arrow(1, 1, 22, 15, PALE, 1); save(s, f'sprites/container/{name}/burn_progress')
        s = Sheet(14, 14); hues = dict(furnace=((240, 128, 32), (255, 226, 120)), blast_furnace=((74, 160, 236), (206, 240, 255)), smoker=((232, 106, 40), (255, 206, 110)))[name]; s.flame(0, 0, hues[0], hues[1]); save(s, f'sprites/container/{name}/lit_progress')
    # tabs of the creative inventory
    for top in ('top', 'bottom'):
        for sel in ('selected', 'unselected'):
            for i in range(1, 8):
                s = Sheet(26, 32); t = s.y if top == 'top' else 32 - s.y; begin = 0 if sel == 'selected' else 2; end = 32 if sel == 'selected' else 29; e = np.minimum(np.minimum(s.x, 26 - s.x), t - begin); m = (e > 0) & (t < end)
                s.put(m, BASE * (1.0 if sel == 'selected' else .62), .97); s.put(m & (e < .6), (6, 5, 6)); s.put(m & (e > 1.4) & (e < 2.1), GOLD if sel == 'selected' else DIM * .7); save(s, f'sprites/container/creative_inventory/tab_{top}_{sel}_{i}')
    # the book of recipes
    for n, gold, w in (('', on, 35), ('_selected', PALE, 35)):
        s = Sheet(35, 27); e = np.minimum(np.minimum(s.y, 27 - s.y), s.x); s.put(e > 0, BASE * (1.0 if n else .62), .97); s.put((e > 0) & (e < .6), (6, 5, 6)); s.put((e > 1.4) & (e < 2.1), GOLD if n else DIM * .7); save(s, 'sprites/recipe_book/tab' + n)
    for n, fill, gold in (('', BASE * 1.5, on), ('_highlighted', np.array((74, 56, 32.)), hot)):
        s = board(20, 18, fill, gold); s.shape([(4, 5), (9.6, 4), (9.6, 13), (4, 14)], np.array((214, 188, 132.)), 1, (90, 66, 36)); s.shape([(10.4, 4), (16, 5), (16, 14), (10.4, 13)], np.array((226, 202, 148.)), 1, (90, 66, 36)); save(s, 'sprites/recipe_book/button' + n)
        for kind in ('', 'furnace_'):
            for state in ('enabled', 'disabled'):
                s = board(26, 16, fill, gold); lit = state == 'enabled'; s.sunk(3, 3, 9, 9, SLOT)
                if kind: s.flame(4, 3.5, (240, 128, 32) if lit else DIM, None, 8)
                else: s.put(s.box(5, 5, 5, 5), GOLD if lit else DIM)
                s.line(15, 8.5, 18, 11.5, (120, 214, 110) if lit else DIM, 1.6); s.line(18, 11.5, 23, 4.5, (120, 214, 110) if lit else DIM, 1.6); save(s, f'sprites/recipe_book/{kind}filter_{state}{n}')
        for way, d in (('forward', 1), ('backward', -1)):
            s = Sheet(12, 17); c = PALE if n else GOLD; s.shape([(6 - 4 * d, 2), (6 + 4 * d, 8.5), (6 - 4 * d, 15)], c, 1, DEEP); save(s, f'sprites/recipe_book/page_{way}{n}')
    for n, gold in (('craftable', on), ('uncraftable', RED * .7)):
        for many in ('', 'many_'):
            s = Sheet(25, 25)
            if many: s.sunk(4, 4, 20, 20, SLOT * .7)
            s.sunk(1, 1, 22 if many else 23, 22 if many else 23, SLOT if n == 'craftable' else np.array((62, 30, 28.))); save(s, f'sprites/recipe_book/slot_{many}{n}')
    s = Sheet(32, 32); s.frame(0, 0, 32, 32, corners=False, second=False); save(s, 'sprites/recipe_book/overlay_recipe', nine(32, 32, 4))
    for kind in ('crafting', 'furnace'):
        for n in ('', '_disabled'):
            for h in ('', '_highlighted'): save(board(24, 24, SLOT if not n else np.array((62, 30, 28.)), hot if h else on if not n else RED * .7), f'sprites/recipe_book/{kind}_overlay{n}{h}')


def hotbar():
    s = Sheet(182, 22); e = s.edge(0, 0, 182, 22); s.put(e > 0, BASE, .82); s.put((e > 0) & (e < .5), (6, 5, 6), .9); s.put((e > .5) & (e < 1), GOLD * .7, .95)
    for i in range(9):
        x = 3 + i * 20; s.put(s.box(x - .5, 2.5, 17, 17), DIM * .5, .8); s.put(s.box(x, 3, 16, 16), SLOT * .8, .62)
    save(s, 'sprites/hud/hotbar')
    s = Sheet(24, 23); e = s.edge(0, 0, 24, 23.4); s.put((e > 0) & (e < 2.6), (8, 6, 7)); s.put((e > .5) & (e < 2), PALE * np.where(s.y < 12, 1, .78)[..., None]); cx, cy = np.minimum(s.x, 24 - s.x), np.minimum(s.y, 23.4 - s.y); s.put((np.abs(cx - 1.6) + np.abs(cy - 1.6) < 2.4), PALE); save(s, 'sprites/hud/hotbar_selection')
    for side, x0 in (('left', 0), ('right', 7)):
        s = Sheet(29, 24); e = s.edge(x0, 1, 22, 22); s.put(e > 0, BASE, .82); s.put((e > 0) & (e < .5), (6, 5, 6), .9); s.put((e > .5) & (e < 1), GOLD * .7, .95); s.put(s.box(x0 + 2.5, 3.5, 17, 17), DIM * .5, .8); s.put(s.box(x0 + 3, 4, 16, 16), SLOT * .8, .62); save(s, 'sprites/hud/hotbar_offhand_' + side)


# ---- the windows of the other mods: what is grey becomes dark, what has colours keeps them

def others():
    at = np.array((0, 55, 85, 139, 170, 198, 230, 255.)); to = np.array(((6, 5, 6), (16, 13, 12), (30, 25, 23), SLOT, (84, 70, 52), BASE, (70, 56, 36), GOLD * .5))
    done = []
    for f in sorted([*ROOT.glob('*/src/main/resources/assets/iceandfire/textures/gui/*.png'), *ROOT.glob('spartanweaponry/src/main/resources/assets/*/textures/gui/quiver_*.png')]):
        a = np.asarray(Image.open(f).convert('RGBA')).astype(float); rgb, al = a[..., :3], a[..., 3] > 0
        window = al & (rgb == 198).all(-1)
        if window.sum() < 3000 or a.shape[0] > 256: continue  # nothing of the old look, or done before
        lab, n = nd.label(al); box = nd.find_objects(lab)[max(range(n), key=lambda i: (lab == i + 1).sum())]
        grey = (np.ptp(rgb, -1) < 9) & al; l = rgb.mean(-1); new = rgb.copy()
        for c in range(3): new[..., c][grey] = np.interp(l, at, to[:, c])[grey]
        s = Sheet(256, 256); s.rgb = new.repeat(2, 0).repeat(2, 1); s.a = (a[..., 3] / 255).repeat(2, 0).repeat(2, 1)
        flat, m = nd.label((rgb == 139).all(-1) & al)
        for i, r in enumerate(nd.find_objects(flat)):
            h, w = r[0].stop - r[0].start, r[1].stop - r[1].start
            if (h, w) in ((16, 16), (24, 24)) and (flat[r] == i + 1).all(): s.sunk(r[1].start, r[0].start, w, h)
        x, y, w, h = box[1].start, box[0].start, box[1].stop - box[1].start, box[0].stop - box[0].start
        column = al[y + 3:, x + w - 8]; h = min(h, 3 + (len(column) if column.all() else int(np.argmin(column))))  # pieces for later lie below the window
        if (window[box].sum() > 4000 and 'quiver' not in f.name):
            e = s.edge(x, y, w, h); lit = np.where(s.y < y + h / 2, 1.1, .82)[..., None]
            s.put((e > 0) & (e < 3.9), BASE); s.put((e > 0) & (e < .6), (6, 5, 6)); s.put((e > 1.4) & (e < 2.1), GOLD * lit); s.put((e > 3.4) & (e < 3.9), GOLD * lit * .42)
            cx, cy = np.minimum(s.x - x, x + w - s.x), np.minimum(s.y - y, y + h - s.y); d = np.abs(cx - 2.6) + np.abs(cy - 2.6); s.put((d < 2.6) & (e > 0), GOLD * lit); s.put((d < 1.1) & (e > 0), BASE * .5)
        s.image().save(f, optimize=True); made['container/' + f.stem] = s.image(); done.append(f.stem)
    print('other mods:', ', '.join(done))


def deeds():
    """The screen of progress."""
    s = Sheet(256, 256); s.frame(0, 0, 252, 140); inner = s.box(9, 18, 234, 113); s.put(s.box(7.8, 16.8, 236.4, 115.4) & ~inner, DIM * .8); s.put(s.box(8.4, 17.4, 235.2, 114.2) & ~inner, (6, 5, 6)); s.a[inner] = 0; s.rgb[inner] = 0; save(s, 'advancements/window')
    for side in ('above', 'below', 'left', 'right'):
        for place in (('left', 'middle', 'right') if side in ('above', 'below') else ('top', 'middle', 'bottom')):
            for sel in ('', '_selected'):
                w, h = (28, 32) if side in ('above', 'below') else (32, 28); s = Sheet(w, h); far = 0 if sel else 2; x0, y0, x1, y1 = dict(above=(0, far, 28, 40), below=(0, -8, 28, 32 - far), left=(far, 0, 40, 28), right=(-8, 0, 32 - far, 28))[side]
                e = s.edge(x0, y0, x1 - x0, y1 - y0); stop = {'above': s.y < (32 if sel else 29), 'below': s.y > (0 if sel else 3), 'left': s.x < (32 if sel else 29), 'right': s.x > (0 if sel else 3)}[side]
                m = (e > 0) & stop; s.put(m, BASE * (1. if sel else .62), .97); s.put(m & (e < .6), (6, 5, 6)); s.put(m & (e > 1.4) & (e < 2.1), GOLD if sel else DIM * .7); save(s, f'sprites/advancements/tab_{side}_{place}{sel}')
    for n, fill, gold in (('obtained', np.array((112, 82, 38.)), PALE), ('unobtained', BASE * 1.3, DIM)):
        s = Sheet(26, 26); e = s.edge(1, 1, 24, 24); s.put(e > 0, fill * (1.15 - .3 * (s.y / 26))[..., None]); s.put((e > 0) & (e < .6), (6, 5, 6)); s.put((e > 1.2) & (e < 2), gold); save(s, 'sprites/advancements/task_frame_' + n)
        s = Sheet(26, 26); d = 12.6 - np.hypot(s.x - 13, s.y - 13); s.put(d > 0, fill * (1.15 - .3 * (s.y / 26))[..., None]); s.put((d > 0) & (d < .7), (6, 5, 6)); s.put((d > 1.2) & (d < 2.1), gold); save(s, 'sprites/advancements/goal_frame_' + n)
        s = Sheet(26, 26); a = np.arctan2(s.y - 13, s.x - 13); d = 11.4 + 1.5 * np.abs(np.cos(a * 4)) - np.hypot(s.x - 13, s.y - 13); s.put(d > 0, fill * (1.15 - .3 * (s.y / 26))[..., None]); s.put((d > 0) & (d < .7), (6, 5, 6)); s.put((d > 1.2) & (d < 2.1), gold); save(s, 'sprites/advancements/challenge_frame_' + n)
        save(board(200, 26, np.array((92, 68, 34.)) if n == 'obtained' else BASE * 1.6, GOLD if n == 'obtained' else DIM * .8), 'sprites/advancements/box_' + n, nine(200, 26, 10))
    save(board(200, 26, BASE, GOLD * .7), 'sprites/advancements/title_box', nine(200, 26, 10))


# ---- the seven pages of the bar at the top (dragonheroes.client.Hub), white: the screen gives them their gold

def hub():
    global OUT, K
    old = OUT, K; OUT, K = ROOT / 'heroes/src/main/resources/assets/dragon_heroes/textures/gui', 4; white, soft = np.array((255, 255, 255.)), np.array((168, 164, 158.))
    def ring(s, x, y, r, t=1.2, c=white): s.put(np.clip((t / 2 - np.abs(np.hypot(s.x - x, s.y - y) - r)) * K + .5, 0, 1), c)
    def disc(s, x, y, r, c=white): s.put(np.clip((r - np.hypot(s.x - x, s.y - y)) * K + .5, 0, 1), c)
    def path(s, points, t=1.2, c=white, close=False):
        for a, b in zip(points, points[1:] + (points[:1] if close else [])): s.line(*a, *b, c, t)
    s = Sheet(14, 14); s.shape([(2, 4.5), (12, 4.5), (12, 12), (2, 12)], soft, .45); path(s, [(2, 4.6), (3, 2.4), (11, 2.4), (12, 4.6), (12, 12), (2, 12)], close=True); s.line(2, 6.8, 12, 6.8, white, 1); s.put(s.box(6, 5.6, 2, 2.6), white); save(s, 'hub/bag')
    s = Sheet(14, 14); s.shape([(3.4, 3.6), (10.6, 3.6), (11, 12.4), (3, 12.4)], soft, .45); path(s, [(5, 3), (5, 1.4), (9, 1.4), (9, 3)], 1); path(s, [(4.4, 3), (9.6, 3), (11, 4.8), (11, 12.4), (3, 12.4), (3, 4.8)], close=True); path(s, [(5, 8.2), (9, 8.2), (9, 10.8), (5, 10.8)], 1, close=True); s.line(5, 5.4, 9, 5.4, white, 1); save(s, 'hub/pack')
    s = Sheet(14, 14); ring(s, 7, 8.8, 3.8, 1.3); s.shape([(7, .8), (9.8, 3), (7, 6), (4.2, 3)], white); s.shape([(7, 2), (8.4, 3), (7, 4.6), (5.6, 3)], soft); save(s, 'hub/relics')
    s = Sheet(14, 14); disc(s, 7, 4, 2.6); s.shape([(2, 12.8), (2.6, 9.6), (4.6, 7.8), (9.4, 7.8), (11.4, 9.6), (12, 12.8)], white); s.line(7, 8.6, 7, 12.8, soft, .8); save(s, 'hub/hero')
    s = Sheet(14, 14); path(s, [(7, 12), (7, 7.4), (3, 4.6)], 1); path(s, [(7, 7.4), (11, 4.6)], 1); path(s, [(7, 7.4), (7, 2.6)], 1)
    for x, y, r in ((7, 11.9, 1.7), (3, 4.4, 1.6), (11, 4.4, 1.6), (7, 2, 1.6)): disc(s, x, y, r)
    disc(s, 7, 7.6, 1.2); save(s, 'hub/path')
    s = Sheet(14, 14)
    for k, x in enumerate((1.4, 5.1, 8.9)): d = (0, 1.3)[k % 2]; e = (1.3, 0)[k % 2]; s.shape([(x, 2 + d), (x + 3.75, 2 + e), (x + 3.75, 11 + e), (x, 11 + d)], (soft, white, soft)[k], .6 if k != 1 else .35)
    path(s, [(1.4, 2), (5.1, 3.3), (8.9, 2), (12.6, 3.3), (12.6, 12.3), (8.9, 11), (5.1, 12.3), (1.4, 11)], 1.1, close=True); path(s, [(3, 8.6), (5, 6.6), (7.4, 8), (9.6, 5.4)], 1); disc(s, 10.2, 5, 1.1); save(s, 'hub/map')
    s = Sheet(14, 14); s.shape([(1.4, 3), (6.6, 4), (6.6, 12), (1.4, 11)], soft, .45); s.shape([(12.6, 3), (7.4, 4), (7.4, 12), (12.6, 11)], soft, .45); path(s, [(7, 4), (4.4, 2.8), (1.4, 2.8), (1.4, 11), (4.4, 11), (7, 12.2), (9.6, 11), (12.6, 11), (12.6, 2.8), (9.6, 2.8)], 1.1, close=True); s.line(7, 4, 7, 12, white, 1)
    for y in (5.4, 7.2, 9): s.line(3, y, 5.2, y + .4, white, .7); s.line(8.8, y + .4, 11, y, white, .7)
    save(s, 'hub/chronicle')
    s = Sheet(14, 14); a = np.arctan2(s.y - 7, s.x - 7); r = np.hypot(s.x - 7, s.y - 7); tooth = np.clip(np.cos(a * 8) * 3 + .5, 0, 1); d = 4.3 + 1.7 * tooth - r; s.put(np.clip(d * K + .5, 0, 1), white); hole = np.clip((2 - r) * K + .5, 0, 1); s.a *= 1 - hole; save(s, 'hub/options')
    OUT, K = old


def path_panel():
    """The frame of the tree of skills, 48x48 with borders of 8."""
    global OUT, K
    old = OUT, K; OUT, K = ROOT / 'skills/src/main/resources/assets/dragon_skills/textures/gui', 2; s = Sheet(48, 48); s.frame(0, 0, 48, 48); save(s, 'panel'); OUT, K = old


def warm():
    """The altar of the relics and the table of the sorcerers: their violet wood becomes the dark board of all others; paper, gold and stars stay as they are."""
    import colorsys
    for f in (ROOT / 'relics/src/main/resources/assets/dragon_relics/textures/gui/altar.png', ROOT / 'grimoires/src/main/resources/assets/dragon_grimoires/textures/gui/sorcery_table.png'):
        a = np.asarray(Image.open(f).convert('RGBA')).astype(float); rgb = a[..., :3]; big, small = rgb.max(-1), rgb.min(-1); r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
        lines = (b > r + 12) & (r >= g - 4) & (big >= 90) & (big < 190) & (f.stem == 'altar') & (np.arange(a.shape[0])[:, None] > a.shape[0] * .32); rgb[lines] = (rgb.mean(-1)[..., None] * np.array((1.15, .9, .56)))[lines]
        violet = (b >= r) & (r >= g - 4) & (big < 150) & (big - small > 5)
        if lines.sum() > 200: a[..., :3] = rgb; Image.fromarray(np.round(np.clip(a, 0, 255)).astype(np.uint8), 'RGBA').save(f, optimize=True)
        if violet.sum() < 2000: continue
        l = rgb.mean(-1); tint = np.array((1.1, .97, .9)); rgb[violet] = (np.clip(l * .82 + 3, 0, 255)[..., None] * tint)[violet]; a[..., :3] = rgb
        Image.fromarray(np.round(np.clip(a, 0, 255)).astype(np.uint8), 'RGBA').save(f, optimize=True); print('warm:', f.stem)
    f = ROOT / 'relics/src/main/resources/assets/dragon_relics/textures/gui/altar_buttons.png'; a = np.asarray(Image.open(f).convert('RGBA')).astype(float); rgb = a[..., :3]; cold = (rgb[..., 2] > rgb[..., 0] + 4) & (a[..., 3] > 0)
    if cold.sum() > 50:
        l = rgb.mean(-1); rgb[cold] = (l[..., None] * (np.array((1.0, .9, .8)) * .62 + np.array((.55, .28, 0)) * np.clip((l - 70) / 70, 0, 1)[..., None]))[cold]; a[..., :3] = rgb
        Image.fromarray(np.round(np.clip(a, 0, 255)).astype(np.uint8), 'RGBA').save(f, optimize=True); print('warm: altar_buttons')


def curios(jar):
    """The column of the relics beside the inventory, from the picture of Curios (LGPL): its greys become ours."""
    import io, zipfile
    a = np.asarray(Image.open(io.BytesIO(zipfile.ZipFile(jar).read('assets/curios/textures/gui/curios/inventory.png'))).convert('RGBA')).astype(float); rgb = a[..., :3]; grey = (np.ptp(rgb, -1) < 12) & (a[..., 3] > 0); l = rgb.mean(-1)
    at = np.array((0, 55, 85, 139, 170, 198, 230, 255.)); to = np.array(((6, 5, 6), (16, 13, 12), (52, 41, 26), SLOT, (84, 70, 52), BASE, (104, 81, 46), DIM))
    for c in range(3): rgb[..., c][grey] = np.interp(l, at, to[:, c])[grey]
    p = ROOT / 'heroes/src/main/resources/assets/curios/textures/gui/curios/inventory.png'; p.parent.mkdir(parents=True, exist_ok=True); Image.fromarray(np.round(np.clip(a, 0, 255)).astype(np.uint8), 'RGBA').save(p, optimize=True)


def jei():
    """The list of all things at the side of the windows."""
    global OUT
    old = OUT; OUT = ROOT / 'heroes/src/main/resources/assets/jei/textures/gui'; on, hot = GOLD * .62, PALE
    def nine_(w, h, l, r, t, b): return nine(w, h, dict(left=l, right=r, top=t, bottom=b))
    for name, fill, gold in (('enabled', BASE * 1.5, on), ('highlight', np.array((70, 53, 30.)), hot), ('disabled', BASE * .9, DIM * .45), ('pressed', np.array((92, 70, 38.)), GOLD), ('pressed_highlight', np.array((110, 84, 46.)), hot)): save(board(20, 20, fill, gold), f'sprites/button_{name}_v2', nine_(20, 20, 6, 6, 6, 6))
    for name in ('gui_background_v2', 'recipe_preview_background_v2', 'interactive_ingredient_tooltip_background'): s = Sheet(64, 64); s.frame(0, 0, 64, 64); save(s, 'sprites/' + name, nine_(64, 64, 16, 16, 16, 16))
    for name in ('ingredient_list_background_v2', 'bookmark_list_background_v2', 'single_recipe_background_v2'): s = Sheet(64, 64); s.frame(0, 0, 64, 64, BASE * 1.1, DIM, .9, False, False); save(s, 'sprites/' + name, nine_(64, 64, 16, 16, 16, 16))
    for name in ('ingredient_list_slot_background_v2', 'bookmark_list_slot_background_v2', 'recipe_catalyst_slot_background_v2'): s = Sheet(18, 18); s.sunk(1, 1, 16, 16); save(s, 'sprites/' + name, nine_(18, 18, 4, 4, 4, 4))
    s = Sheet(18, 18); s.sunk(1, 1, 16, 16); save(s, 'sprites/slot'); s = Sheet(26, 26); s.sunk(1, 1, 24, 24); save(s, 'sprites/output_slot')
    for name in ('catalyst_tab_v2', 'recipe_options_tab_v2'): s = Sheet(28, 28); s.frame(0, 0, 28, 28, corners=False, second=False); save(s, 'sprites/' + name, nine_(28, 28, 8, 9, 8, 8))
    for name, fill, gold in (('tab_selected', BASE, GOLD), ('tab_unselected', BASE * .62, DIM * .7)): s = Sheet(24, 24); s.frame(0, 0, 24, 26, fill, gold, corners=False, second=False); save(s, 'sprites/' + name)
    s = Sheet(22, 16); s.arrow(0, .5, 22, 15, DIM); save(s, 'sprites/recipe_arrow'); s = Sheet(22, 16); s.arrow(0, .5, 22, 15, PALE, 1); save(s, 'sprites/recipe_arrow_filled'); s = Sheet(13, 13); s.plus(0, 0); save(s, 'sprites/recipe_plus_sign')
    save(board(20, 20, DEEP, on, deep=True), 'sprites/search_background_v2', nine_(20, 20, 6, 6, 6, 6)); save(board(14, 50, DEEP, on * .7, deep=True), 'sprites/scrollbar_background_v2', nine_(14, 50, 6, 6, 6, 6)); save(board(12, 15, np.array((110, 84, 46.)), PALE), 'sprites/scrollbar_marker_v2', nine_(12, 15, 2, 2, 2, 1))
    s = Sheet(14, 14); s.flame(0, 0, DIM * .8); save(s, 'sprites/icons/flame_empty'); s = Sheet(14, 14); s.flame(0, 0, (240, 128, 32), (255, 226, 120)); save(s, 'sprites/icons/flame')
    for name, d in (('next', 1), ('previous', -1)): s = Sheet(9, 7); s.shape([(4.5 - 2.6 * d, 0), (4.5 + 2.8 * d, 3.5), (4.5 - 2.6 * d, 7)], PALE); save(s, f'sprites/icons/arrow_{name}_v2')
    OUT = old


if __name__ == '__main__':
    windows(); pieces(); hotbar(); others(); deeds(); hub(); path_panel(); jei(); warm(); print(len(made), 'pictures')
    if len(sys.argv) > 1:
        big = [n for n in made if n.startswith(('container', 'recipe'))]; im = Image.new('RGB', (6 * 380, -(-len(big) // 6) * 350), (70, 96, 70))
        for i, n in enumerate(big): a = made[n].crop((0, 0, min(made[n].width, 560), 450)); a = a.resize((a.width * 2 // 3, a.height * 2 // 3), Image.LANCZOS); im.paste(a, (i % 6 * 380, i // 6 * 350), a)
        im.save(sys.argv[1] + '/windows.png'); small = [n for n in made if n.startswith('sprites')]; im = Image.new('RGB', (1500, 900), (70, 96, 70)); x = y = row = 0
        for n in small:
            a = made[n]
            if x + a.width > 1500: x, y, row = 0, y + row + 6, 0
            im.paste(a, (x, y), a); x += a.width + 6; row = max(row, a.height)
        im.save(sys.argv[1] + '/pieces.png')
