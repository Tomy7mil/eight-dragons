#!/usr/bin/env python3
"""Draws every texture of the skill tree mod. Run from anywhere: python3 tools/skill_art/generate.py [preview.png]"""
import math, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage as ndi

OUT = Path(__file__).resolve().parents[2] / 'skills/src/main/resources/assets/dragon_skills/textures'
TAU = math.tau
ramp = lambda s: [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in s.split()]

# dark to light
F = ramp('3a0a08 7a1a0a c43a0c f2741a ffb640 fff0a8')  # fire
I = ramp('0e2c5c 1f5fa0 3f9ad8 7fcbf2 c0ecff ffffff')  # ice
B = ramp('260a58 5420a8 8a46e0 b583ff dcc4ff ffffff')  # bolt, magic
W = ramp('04205c 0a4cac 1a86e4 42c8f0 a0f4ec ffffff')  # water
P = ramp('0c2a0a 1c5a14 3a9424 74c83c b8ec78 f4ffd0')  # plant
E = ramp('241812 46301f 74523a a27a56 d0a878 f6dcb0')  # earth, wood, leather
G = ramp('3d2410 7a4c1c b67c2c e2b04c f8dc88 fff8d0')  # gold
S = ramp('20242e 4a5264 78839a a8b4c8 d4deea ffffff')  # steel
N = ramp('4c4437 776d59 a1967c c6bb9e e2d9bf f8f3e2')  # bone
R = ramp('3c0612 7c1020 b8242e e84a44 ff8c78 ffd4c4')  # blood, meat
K = ramp('4c1040 86246c c0489c ec74c0 ffb0dc ffe8f6')  # pink
T = ramp('0a2c24 145844 22886a 45c090 90ecc0 e4fff0')  # shadow green
D = ramp('0e0a14 1e1828 342c44 504664 746a8c a49cbc')  # night
C = ramp('1c1a20 3a363e 5c5862 847e88 aca6ae d8d4d8')  # stone


def save(img, path):
    p = OUT / path; p.parent.mkdir(parents=True, exist_ok=True)
    (img if isinstance(img, Image.Image) else Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), 'RGBA')).save(p, optimize=True)


# ---------------------------------------------------------------- icons: 16x16, shapes with a dark outline drawn around them

class Icon:
    def __init__(self):
        self.img = Image.new('RGBA', (16, 16)); self.d = ImageDraw.Draw(self.img)

    def l(self, c, *xy, w=1): self.d.line(xy, fill=c, width=w); return self
    def p(self, c, *xy): self.d.polygon(xy, fill=c); return self
    def r(self, c, x0, y0, x1, y1): self.d.rectangle((x0, y0, x1, y1), fill=c); return self
    def e(self, c, x0, y0, x1, y1): self.d.ellipse((x0, y0, x1, y1), fill=c); return self
    def o(self, c, x0, y0, x1, y1): self.d.ellipse((x0, y0, x1, y1), outline=c); return self
    def a(self, c, x0, y0, x1, y1, s, t): self.d.arc((x0, y0, x1, y1), s, t, fill=c); return self
    def x(self, c, *xy): self.d.point(xy, fill=c); return self
    def cut(self, *xy): self.d.point(xy, fill=(0, 0, 0, 0)); return self

    def rows(self, colors, x, y, *rows):
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch in colors: self.d.point((x + i, y + j), fill=colors[ch])
        return self

    def done(self, dark=(16, 10, 24)):
        a = np.array(self.img); on = a[..., 3] > 0
        rim = ndi.binary_dilation(on, structure=ndi.generate_binary_structure(2, 1)) & ~on
        a[rim] = dark + (255,)
        return Image.fromarray(a, 'RGBA')


def shades(r): return {str(i): r[i] for i in range(6)}


def sword(i, m=S, h=G):
    for k in range(8): i.x(m[4], (5 + k, 10 - k)).x(m[2], (6 + k, 10 - k)).x(m[5] if k > 4 else m[3], (5 + k, 9 - k))
    i.l(h[3], 3, 8, 7, 12).l(h[1], 4, 12, 2, 14, w=1).x(h[4], (4, 11), (3, 12)).x(h[4], (2, 14), (3, 13))

def dagger(i, x=0, y=0, m=S, h=E):
    for k in range(6): i.x(m[5], (6 + k + x, 9 - k + y)).x(m[3], (7 + k + x, 9 - k + y))
    i.l(G[3], 4 + x, 8 + y, 7 + x, 11 + y).l(h[3], 5 + x, 10 + y, 3 + x, 12 + y)

def axe(i, m=S):
    i.l(E[3], 3, 13, 11, 5).l(E[2], 4, 13, 12, 5)
    i.p(m[3], 7, 4, 10, 1, 14, 5, 11, 9).l(m[5], 7, 4, 10, 1).l(m[4], 8, 5, 11, 2).l(m[2], 12, 8, 14, 5)

def pick(i, m=S):
    i.l(E[3], 3, 13, 11, 5).l(E[2], 4, 13, 12, 5)
    i.l(m[4], 4, 2, 9, 3).l(m[3], 9, 3, 13, 7).l(m[3], 13, 7, 13, 12).l(m[5], 5, 2, 9, 2).l(m[4], 9, 2, 13, 6).l(m[5], 14, 7, 14, 11)

def hammer(i, m=S):
    i.l(E[3], 2, 13, 9, 6).l(E[2], 3, 13, 10, 6)
    i.p(m[3], 5, 5, 9, 1, 14, 6, 10, 10).l(m[5], 5, 5, 9, 1).l(m[4], 6, 6, 10, 2).l(m[2], 11, 9, 14, 6).l(m[1], 10, 10, 13, 7)

def shield(i, m=S, e=G):
    i.p(m[3], 3, 2, 12, 2, 12, 8, 8, 13, 7, 13, 3, 8).p(m[4], 4, 3, 7, 3, 7, 12, 4, 8).l(e[3], 3, 2, 12, 2).l(e[4], 7, 3, 7, 11).l(e[3], 8, 3, 8, 11)

def heart(i, m=R, x=0, y=0):
    i.rows(shades(m), 2 + x, 3 + y, ' 333 333 ', '345333332', '354333332', '343333322', ' 3333322 ', '  33322  ', '   322   ', '    2    ')

def drop(i, m=W, x=0, y=0):
    i.rows(shades(m), 4 + x, 2 + y, '   3   ', '   3   ', '  343  ', '  433  ', ' 34332 ', ' 43332 ', '3533322', '3533322', '3433222', ' 33222 ', '  222  ')

def flame(i, m=F, x=0, y=0):
    i.rows(shades(m), 3 + x, 1 + y, '    2    ', '    32   ', '   233   ', '   333 2 ', ' 2 34332 ', '233443332', '334454433', '344555443', '344555443', '234555432', ' 2344432 ', '  23332  ')

def bolt(i, m=B, x=0, y=0):
    i.p(m[3], 9 + x, 1 + y, 4 + x, 8 + y, 7 + x, 8 + y, 5 + x, 14 + y, 11 + x, 6 + y, 8 + x, 6 + y, 11 + x, 1 + y).l(m[5], 9 + x, 2 + y, 6 + x, 7 + y).l(m[4], 9 + x, 7 + y, 6 + x, 12 + y)

def snow(i, m=I, x=0, y=0):
    for a, b, c, d in ((7, 2, 7, 13), (2, 7, 13, 7), (4, 4, 11, 11), (4, 11, 11, 4)): i.l(m[4], a + x, b + y, c + x, d + y)
    i.x(m[5], *((a + x, b + y) for a, b in ((7, 7), (6, 3), (8, 3), (6, 12), (8, 12), (3, 6), (3, 8), (12, 6), (12, 8))))

def leaf(i, m=P, x=0, y=0):
    i.p(m[3], 3 + x, 12 + y, 3 + x, 6 + y, 7 + x, 2 + y, 13 + x, 2 + y, 12 + x, 8 + y, 9 + x, 12 + y).p(m[2], 3 + x, 12 + y, 13 + x, 2 + y, 12 + x, 8 + y, 9 + x, 12 + y).l(m[5], 2 + x, 13 + y, 11 + x, 4 + y).l(m[4], 4 + x, 6 + y, 8 + x, 3 + y)

def eye(i, m=G, pupil=D):
    i.p(N[5], 1, 8, 5, 4, 10, 4, 14, 8, 10, 12, 5, 12).e(m[3], 4, 4, 11, 12).e(m[4], 5, 5, 9, 10).r(pupil[0], 7, 5, 8, 11).x(m[5], (6, 6), (6, 7)).l(D[3], 2, 6, 5, 3).l(D[3], 5, 3, 10, 3).l(D[3], 10, 3, 13, 6)

def boot(i, m=E, x=0, y=0):
    i.rows(shades(m), 3 + x, 2 + y, '45444  ', '34333  ', '34333  ', '34333  ', '34333  ', '343333 ', '34333333 ', '343333333', '333333332', '222222222', '111111111')

def wing(i, m=S, x=0, y=0):
    i.p(m[4], 1 + x, 3 + y, 7 + x, 2 + y, 12 + x, 5 + y, 14 + x, 9 + y, 9 + x, 8 + y).p(m[3], 3 + x, 6 + y, 9 + x, 6 + y, 13 + x, 11 + y, 8 + x, 10 + y).p(m[2], 5 + x, 9 + y, 9 + x, 9 + y, 11 + x, 13 + y, 7 + x, 12 + y).l(m[5], 1 + x, 3 + y, 7 + x, 2 + y)

def arrow(i, m=S, f=N, x=0, y=0):
    i.l(E[4], 4 + x, 11 + y, 11 + x, 4 + y).p(m[4], 10 + x, 2 + y, 13 + x, 2 + y, 13 + x, 5 + y).x(m[5], (13 + x, 2 + y)).l(f[4], 2 + x, 10 + y, 4 + x, 8 + y).l(f[4], 5 + x, 13 + y, 7 + x, 11 + y).l(f[3], 2 + x, 11 + y, 4 + x, 13 + y).l(f[5], 3 + x, 10 + y, 5 + x, 12 + y)

def bow(i, m=E):
    i.a(m[3], -3, 1, 11, 14, -85, 85).a(m[4], -4, 1, 10, 14, -85, 85).l(N[4], 4, 1, 4, 14).x(G[4], (10, 7), (11, 7), (10, 8), (11, 8))

def ingot(i, m=G, x=0, y=0):
    i.p(m[3], 1 + x, 9 + y, 4 + x, 5 + y, 14 + x, 5 + y, 12 + x, 9 + y).p(m[2], 1 + x, 9 + y, 12 + x, 9 + y, 12 + x, 12 + y, 1 + x, 12 + y).p(m[1], 12 + x, 9 + y, 14 + x, 5 + y, 14 + x, 8 + y, 12 + x, 12 + y).l(m[5], 4 + x, 5 + y, 13 + x, 5 + y).l(m[4], 2 + x, 8 + y, 4 + x, 6 + y).l(m[3], 2 + x, 10 + y, 11 + x, 10 + y)

def anvil(i, m=S):
    i.p(m[3], 1, 4, 14, 4, 14, 6, 11, 8, 4, 8).r(m[2], 6, 8, 9, 10).p(m[3], 3, 13, 5, 10, 10, 10, 12, 13).l(m[5], 1, 4, 14, 4).l(m[1], 3, 13, 12, 13).l(m[4], 5, 10, 10, 10)

def oven(i, hot=F):
    i.r(C[2], 2, 1, 13, 14).l(C[4], 2, 1, 13, 1).l(C[3], 2, 2, 2, 14).r(C[1], 4, 4, 11, 5).r(D[0], 4, 8, 11, 13).p(hot[3], 4, 13, 5, 9, 7, 11, 8, 8, 10, 11, 11, 10, 11, 13).p(hot[5], 6, 13, 8, 10, 9, 13)

def meat(i, m=R, x=0, y=0):
    i.e(m[2], 3 + x, 2 + y, 12 + x, 10 + y).e(m[3], 4 + x, 2 + y, 11 + x, 8 + y).l(m[4], 5 + x, 4 + y, 8 + x, 3 + y).l(N[4], 5 + x, 10 + y, 3 + x, 12 + y, w=2).x(N[5], (2 + x, 11 + y), (3 + x, 13 + y), (2 + x, 12 + y))

def bowl(i, m=F, x=0, y=0):
    i.e(m[2], 1 + x, 5 + y, 14 + x, 10 + y).e(m[3], 2 + x, 6 + y, 13 + x, 9 + y).p(E[3], 1 + x, 8 + y, 14 + x, 8 + y, 11 + x, 13 + y, 4 + x, 13 + y).l(E[4], 1 + x, 8 + y, 14 + x, 8 + y).l(E[2], 4 + x, 13 + y, 11 + x, 13 + y)

def wheat(i, m=G):
    i.l(P[3], 7, 14, 7, 7)
    for y in (2, 4, 6, 8): i.l(m[4], 7, y + 2, 5, y).l(m[3], 8, y + 2, 10, y).x(m[5], (5, y), (6, y + 1)).x(m[2], (9, y + 2))
    i.l(m[4], 7, 1, 7, 9).l(P[2], 8, 10, 8, 14).l(P[4], 6, 12, 4, 10).l(P[2], 9, 12, 11, 10)

def fish(i, m=I):
    i.e(m[2], 3, 4, 13, 11).e(m[3], 4, 4, 12, 9).p(m[2], 4, 7, 1, 3, 1, 12).l(m[4], 6, 5, 10, 5).x(D[0], (11, 6)).x(N[5], (10, 6)).l(m[1], 9, 6, 9, 9).x(m[3], (2, 5), (2, 6))

def egg(i, m=K, x=0, y=0):
    i.e(m[2], 3 + x, 1 + y, 12 + x, 14 + y).e(m[3], 3 + x, 1 + y, 11 + x, 13 + y).e(m[4], 5 + x, 3 + y, 8 + x, 7 + y).x(m[5], (6 + x, 4 + y)).x(m[1], *((a + x, b + y) for a, b in ((9, 5), (10, 6), (6, 9), (7, 10), (9, 10), (10, 9), (8, 12), (5, 10))))

def head(i, m=K, x=0, y=0, e=G):
    """Dragon head looking to the right."""
    i.p(m[3], 3 + x, 6 + y, 6 + x, 4 + y, 9 + x, 5 + y, 14 + x, 8 + y, 14 + x, 10 + y, 9 + x, 10 + y, 6 + x, 13 + y, 2 + x, 13 + y, 3 + x, 9 + y)
    i.l(m[4], 6 + x, 4 + y, 13 + x, 8 + y).l(N[4], 5 + x, 4 + y, 1 + x, 1 + y).l(N[3], 7 + x, 4 + y, 4 + x, 1 + y).x(e[5], (8 + x, 7 + y)).x(e[3], (9 + x, 7 + y)).l(m[1], 9 + x, 10 + y, 13 + x, 10 + y).l(m[2], 10 + x, 11 + y, 12 + x, 12 + y).x(m[1], (13 + x, 8 + y)).l(m[2], 3 + x, 9 + y, 3 + x, 12 + y).x(N[5], (12 + x, 11 + y))

def scale(i, m=K, x=0, y=0):
    i.p(m[3], 7 + x, 1 + y, 12 + x, 5 + y, 11 + x, 10 + y, 7 + x, 14 + y, 3 + x, 10 + y, 2 + x, 5 + y).p(m[4], 7 + x, 1 + y, 7 + x, 10 + y, 3 + x, 9 + y, 2 + x, 5 + y).l(m[5], 7 + x, 2 + y, 3 + x, 5 + y).l(m[1], 7 + x, 4 + y, 7 + x, 13 + y).l(m[2], 12 + x, 5 + y, 11 + x, 10 + y)

def gem(i, m=W, x=0, y=0):
    i.p(m[3], 4 + x, 3 + y, 11 + x, 3 + y, 14 + x, 6 + y, 7 + x, 13 + y, 1 + x, 6 + y).p(m[4], 4 + x, 3 + y, 7 + x, 6 + y, 1 + x, 6 + y).p(m[5], 5 + x, 3 + y, 10 + x, 3 + y, 7 + x, 6 + y).p(m[2], 7 + x, 7 + y, 14 + x, 6 + y, 7 + x, 13 + y).l(m[1], 2 + x, 6 + y, 13 + x, 6 + y)

def ore(i, m=W):
    i.r(C[2], 2, 2, 13, 13).x(C[3], (3, 3), (4, 3), (9, 3), (12, 6), (3, 10), (7, 12), (11, 12), (5, 7)).x(C[1], (6, 3), (2, 7), (10, 8), (4, 12), (13, 10), (8, 6)).l(C[4], 2, 2, 13, 2)
    for x, y in ((4, 5), (9, 4), (6, 9), (10, 9)): i.r(m[3], x, y, x + 1, y + 1).x(m[5], (x, y)).x(m[1], (x + 2, y + 1))

def book(i, m=B):
    i.r(m[2], 2, 2, 12, 13).r(m[1], 2, 2, 3, 13).l(m[4], 4, 2, 12, 2).r(N[4], 4, 12, 13, 13).l(G[4], 12, 3, 12, 11).e(G[3], 6, 5, 10, 9).x(m[5], (8, 7))

def star(i, m=G, x=7, y=7, r=5):
    i.p(m[3], *sum(([x + round((r if k % 2 == 0 else r * 0.42) * math.sin(k * TAU / 8)), y - round((r if k % 2 == 0 else r * 0.42) * math.cos(k * TAU / 8))] for k in range(8)), [])).l(m[5], x, y - r + 1, x, y + 1).l(m[4], x - r + 1, y, x + 1, y)

def plus(i, m=P, x=11, y=11): i.r(m[4], x, y - 2, x + 1, y + 3).r(m[4], x - 2, y, x + 3, y + 1).x(m[5], (x, y - 2), (x - 2, y))

def up(i, m=G, x=11, y=9): i.p(m[4], x, y - 1, x + 3, y + 2, x - 3, y + 2).r(m[3], x - 1, y + 3, x + 1, y + 5).x(m[5], (x, y - 1))

def lines(i, m=N): i.l(m[4], 1, 4, 4, 4).l(m[3], 1, 7, 3, 7).l(m[4], 1, 10, 4, 10)

def clock(i, m=G, x=8, y=8): i.e(m[2], x, y, x + 6, y + 6).e(N[5], x + 1, y + 1, x + 5, y + 5).l(D[1], x + 3, y + 3, x + 3, y + 2).x(D[1], (x + 4, y + 3))

def hand(i, m=E, x=0, y=0): i.rows(shades(m), 3 + x, 2 + y, '  4 4 4  ', '  4 4 4 4', '  4 4 4 4', '  4343434', '4 4333333', '444333332', ' 43333332', '  3333332', '  333332 ', '   33322 ', '   3332  ')


V = ramp('4a3a24 8a6c44 c2a272 e4cca0 f6e8cc fffaf0')  # ivory, people

def coin(i, m=G, x=0, y=0, r=4): i.e(m[2], x, y, x + 2 * r, y + 2 * r).e(m[3], x, y, x + 2 * r - 1, y + 2 * r - 1).o(m[4], x + 1, y + 1, x + 2 * r - 1, y + 2 * r - 1).l(m[5], x + r, y + 2, x + r, y + 2 * r - 2).x(m[5], (x + 2, y + 2))

def crown(i, m=G, x=0, y=0, e=R):
    i.p(m[3], 2 + x, 4 + y, 5 + x, 8 + y, 7 + x, 2 + y, 8 + x, 2 + y, 10 + x, 8 + y, 13 + x, 4 + y, 12 + x, 12 + y, 3 + x, 12 + y).l(m[5], 2 + x, 4 + y, 4 + x, 8 + y).l(m[5], 7 + x, 2 + y, 6 + x, 7 + y).l(m[1], 3 + x, 12 + y, 12 + x, 12 + y).l(m[4], 3 + x, 10 + y, 12 + x, 10 + y)
    i.x(e[3], (7 + x, 9 + y), (8 + x, 9 + y)).x(e[4], (4 + x, 9 + y), (11 + x, 9 + y)).x(m[5], (2 + x, 3 + y), (13 + x, 3 + y), (7 + x, 1 + y), (8 + x, 1 + y))

def person(i, m=V, x=0, y=0): i.e(m[4], x + 1, y, x + 5, y + 4).x(m[5], (x + 2, y + 1)).p(m[3], x, y + 10, x, y + 7, x + 2, y + 5, x + 4, y + 5, x + 6, y + 7, x + 6, y + 10).l(m[4], x + 1, y + 7, x + 1, y + 9)

def bubble(i, m=V, x=0, y=0, w=11, h=7): i.r(m[4], x + 1, y, x + w - 1, y + h).r(m[4], x, y + 1, x + w, y + h - 1).p(m[4], x + 2, y + h, x + 5, y + h, x + 2, y + h + 3).l(m[5], x + 1, y, x + w - 1, y).l(m[3], x + 1, y + h, x + w - 1, y + h)

def scroll(i, m=N): i.r(m[4], 4, 2, 11, 13).r(m[3], 3, 1, 12, 3).r(m[3], 3, 12, 12, 14).l(m[5], 3, 1, 12, 1).l(m[2], 3, 14, 12, 14).l(m[1], 6, 6, 9, 6).l(m[1], 6, 8, 9, 8).l(m[1], 6, 10, 8, 10)

def bottle(i, m=K, x=0, y=0): i.r(S[4], 6 + x, 1 + y, 9 + x, 5 + y).r(E[3], 6 + x, 0 + y, 9 + x, 1 + y).e(S[4], 3 + x, 5 + y, 12 + x, 14 + y).e(m[3], 4 + x, 7 + y, 11 + x, 13 + y).l(m[5], 5 + x, 8 + y, 9 + x, 8 + y).x(S[5], (5 + x, 7 + y), (5 + x, 9 + y), (7 + x, 3 + y))

def moon(i, m=G, x=0, y=0): i.e(m[3], 2 + x, 2 + y, 12 + x, 12 + y).e((0, 0, 0, 0), 5 + x, 1 + y, 14 + x, 10 + y).x(m[5], (3 + x, 5 + y), (3 + x, 6 + y), (4 + x, 4 + y))


# ---------------------------------------------------------------- shapes of the ways

def paw(i, m=K, x=0, y=0): i.e(m[3], 5 + x, 7 + y, 11 + x, 13 + y).e(m[4], 6 + x, 7 + y, 9 + x, 10 + y).e(m[3], 1 + x, 4 + y, 4 + x, 8 + y).e(m[3], 12 + x, 4 + y, 15 + x, 8 + y).e(m[3], 4 + x, 1 + y, 7 + x, 5 + y).e(m[3], 9 + x, 1 + y, 12 + x, 5 + y).x(m[5], (2 + x, 5 + y), (5 + x, 2 + y), (10 + x, 2 + y), (13 + x, 5 + y))

def brick(i, m=C, x=0, y=0, w=11, h=11):
    i.r(m[2], x, y, x + w, y + h).l(m[4], x, y, x + w, y)
    for k in range(y + 3, y + h, 4): i.l(m[1], x, k, x + w, k).x(m[1], *((a, b) for b in range(max(y, k - 3), k) for a in (x + (3 if (k - y) // 4 % 2 else 8),)))

def person_big(i, m=T, x=0, y=0): i.e(m[3], 5 + x, 1 + y, 10 + x, 6 + y).x(m[5], (6 + x, 2 + y)).p(m[3], 3 + x, 14 + y, 4 + x, 9 + y, 6 + x, 7 + y, 9 + x, 7 + y, 11 + x, 9 + y, 12 + x, 14 + y).l(m[4], 5 + x, 9 + y, 4 + x, 13 + y)

def hood(i, m=T, e=R): i.p(m[1], 7, 1, 11, 4, 13, 14, 2, 14, 4, 4).p(m[2], 7, 1, 5, 5, 4, 13, 2, 14, 4, 4).p(D[0], 6, 5, 9, 5, 10, 8, 7, 10, 5, 8).x(e[4], (6, 7), (9, 7))

def chest(i, m=E, x=0, y=0): i.r(m[2], 2 + x, 6 + y, 13 + x, 13 + y).r(m[3], 2 + x, 3 + y, 13 + x, 7 + y).l(m[4], 2 + x, 3 + y, 13 + x, 3 + y).l(m[1], 2 + x, 7 + y, 13 + x, 7 + y).r(G[3], 7 + x, 6 + y, 8 + x, 9 + y).x(G[5], (7 + x, 6 + y)).l(G[2], 4 + x, 3 + y, 4 + x, 13 + y).l(G[2], 11 + x, 3 + y, 11 + x, 13 + y)

def helmet(i, m=S, x=0, y=0): i.p(m[3], 3 + x, 13 + y, 3 + x, 6 + y, 6 + x, 2 + y, 10 + x, 2 + y, 13 + x, 6 + y, 13 + x, 13 + y, 10 + x, 13 + y, 10 + x, 9 + y, 6 + x, 9 + y, 6 + x, 13 + y).l(m[5], 4 + x, 6 + y, 6 + x, 3 + y).l(m[2], 12 + x, 6 + y, 12 + x, 12 + y).l(D[0], 5 + x, 8 + y, 11 + x, 8 + y).l(m[4], 8 + x, 2 + y, 8 + x, 6 + y)

def plate(i, m=S, x=0, y=0): i.p(m[3], 1 + x, 3 + y, 5 + x, 2 + y, 10 + x, 2 + y, 14 + x, 3 + y, 13 + x, 7 + y, 11 + x, 7 + y, 11 + x, 13 + y, 4 + x, 13 + y, 4 + x, 7 + y, 2 + x, 7 + y).p(m[4], 4 + x, 4 + y, 7 + x, 5 + y, 7 + x, 12 + y, 5 + x, 12 + y).l(m[5], 2 + x, 3 + y, 5 + x, 2 + y).p(D[1], 6 + x, 2 + y, 9 + x, 2 + y, 7 + x, 4 + y).l(m[1], 4 + x, 10 + y, 11 + x, 10 + y)

def dots(i, c, *xy): i.x(c, *xy)

def spikes(i, m=S): i.p(m[4], 1, 8, 5, 6, 5, 10).p(m[4], 8, 1, 6, 5, 10, 5).p(m[3], 15, 8, 11, 6, 11, 10).p(m[3], 8, 15, 6, 11, 10, 11)

def sheep(i, x=0, y=0): i.e(N[4], 2 + x, 4 + y, 11 + x, 11 + y).e(N[5], 3 + x, 4 + y, 8 + x, 8 + y).r(D[2], 10 + x, 5 + y, 13 + x, 9 + y).x(N[5], (12 + x, 6 + y)).l(D[2], 4 + x, 12 + y, 4 + x, 13 + y).l(D[2], 9 + x, 12 + y, 9 + x, 13 + y)

def horse(i, m=E, x=0, y=0): i.p(m[3], 3 + x, 14 + y, 4 + x, 8 + y, 6 + x, 4 + y, 8 + x, 1 + y, 9 + x, 3 + y, 12 + x, 5 + y, 14 + x, 9 + y, 12 + x, 11 + y, 9 + x, 9 + y, 9 + x, 14 + y).l(m[1], 7 + x, 2 + y, 4 + x, 8 + y).l(m[1], 4 + x, 8 + y, 3 + x, 13 + y).l(m[4], 9 + x, 4 + y, 13 + x, 8 + y).x(D[0], (10 + x, 6 + y))

def bee(i, x=0, y=0): i.e(G[3], 3 + x, 6 + y, 12 + x, 12 + y).e(G[4], 4 + x, 6 + y, 9 + x, 9 + y).l(D[0], 6 + x, 6 + y, 6 + x, 12 + y).l(D[0], 9 + x, 6 + y, 9 + x, 12 + y).x(D[0], (12 + x, 8 + y)).e(I[4], 5 + x, 1 + y, 8 + x, 6 + y).e(I[5], 8 + x, 1 + y, 11 + x, 6 + y)

def hoe(i, m=S): i.l(E[3], 3, 14, 10, 4).l(E[2], 4, 14, 11, 4).l(m[4], 5, 2, 13, 4, w=1).l(m[3], 5, 3, 12, 5).l(m[5], 5, 2, 9, 2)

def shovel(i, m=S): i.l(E[3], 3, 13, 9, 7).l(E[2], 4, 13, 10, 7).p(m[3], 8, 5, 11, 2, 14, 2, 14, 5, 11, 8).l(m[5], 9, 4, 12, 2).l(m[2], 12, 7, 14, 5)

def spiral(i, m=B): i.a(m[4], 2, 2, 13, 13, 0, 270).a(m[3], 4, 4, 11, 11, 180, 90).a(m[5], 6, 6, 9, 9, 0, 300)

def skull(i, m=N, x=0, y=0): i.e(m[4], 3 + x, 2 + y, 12 + x, 10 + y).r(m[4], 5 + x, 9 + y, 10 + x, 13 + y).r(D[0], 5 + x, 6 + y, 6 + x, 8 + y).r(D[0], 9 + x, 6 + y, 10 + x, 8 + y).x(D[0], (7 + x, 10 + y), (8 + x, 10 + y), (6 + x, 13 + y), (8 + x, 13 + y)).l(m[5], 5 + x, 3 + y, 8 + x, 3 + y)

def tree(i, x=0, y=0): i.r(E[2], 7 + x, 10 + y, 8 + x, 14 + y).p(P[2], 7 + x, 1 + y, 13 + x, 11 + y, 2 + x, 11 + y).p(P[3], 7 + x, 1 + y, 7 + x, 10 + y, 2 + x, 11 + y).l(P[4], 7 + x, 2 + y, 4 + x, 8 + y)

def crossbow(i): i.l(E[3], 3, 13, 11, 5, w=2).a(S[3], 3, 1, 15, 13, 200, 70).l(N[4], 4, 5, 11, 12).l(S[5], 12, 4, 14, 2)

def mushroom(i, m=R, x=0, y=0): i.p(m[3], 1 + x, 8 + y, 3 + x, 4 + y, 7 + x, 2 + y, 11 + x, 4 + y, 13 + x, 8 + y).l(m[4], 3 + x, 4 + y, 7 + x, 2 + y).r(N[4], 5 + x, 9 + y, 9 + x, 13 + y).l(N[5], 5 + x, 9 + y, 5 + x, 13 + y).x(N[5], (4 + x, 6 + y), (8 + x, 4 + y), (10 + x, 7 + y), (7 + x, 7 + y))

def door(i, m=E, x=0, y=0): i.r(m[2], 4 + x, 1 + y, 11 + x, 14 + y).l(m[4], 4 + x, 1 + y, 11 + x, 1 + y).r(m[3], 5 + x, 3 + y, 7 + x, 7 + y).r(m[3], 8 + x + 1, 3 + y, 10 + x, 7 + y).x(G[4], (10 + x, 9 + y))

def bread(i, x=0, y=0): i.p(G[2], 1 + x, 11 + y, 2 + x, 7 + y, 9 + x, 3 + y, 13 + x, 4 + y, 13 + x, 7 + y, 5 + x, 12 + y).p(G[3], 2 + x, 9 + y, 3 + x, 7 + y, 9 + x, 4 + y, 12 + x, 5 + y, 5 + x, 10 + y).l(G[5], 5 + x, 7 + y, 6 + x, 9 + y).l(G[5], 8 + x, 5 + y, 9 + x, 7 + y)

def small_crown(i, m=G, x=0, y=0, e=R): i.rows(shades(m), x, y, '4  5  4', '44 5 43', '5444443', '4444433', '3333332').x(e[4], (x + 3, y + 3))

def small_paw(i, m=E, x=0, y=0): i.rows(shades(m), x, y, '  4 4  ', '4 4 4 4', '4     4', '  444  ', ' 44433 ', ' 43333 ', '  3 3  ')


def two(a, b, *more):
    """The first one behind; every one has its outline."""
    i = Icon(); a(i); base = i.done()
    for d in (b,) + more:
        j = Icon(); d(j); base.alpha_composite(j.done())
    return base


def one(draw, *args):
    i = Icon(); draw(i, *args); return i.done()


ICONS = {
    # mage
    'mana_well': lambda: one(drop, B),
    'mana_flow': lambda: two(lambda i: i.a(B[4], 1, 1, 14, 14, 200, 340).a(B[3], 1, 1, 14, 14, 20, 160).p(B[4], 11, 2, 15, 3, 13, 7).p(B[3], 4, 13, 0, 12, 2, 8), lambda i: i.rows(shades(W), 5, 4, '  4  ', '  4  ', ' 443 ', ' 533 ', '45332', '45332', ' 322 ')),
    'frugal': lambda: two(lambda i: drop(i, B, -2, -1), lambda i: i.r(P[4], 8, 11, 14, 12).x(P[5], (8, 11))),
    'ember_storm': lambda: two(lambda i: flame(i, F, -2, 1), lambda i: bolt(i, B, 3, 0)),
    'frost_tide': lambda: two(lambda i: snow(i, I, -1, -1), lambda i: drop(i, W, 4, 3)),
    'root_gale': lambda: two(lambda i: i.a(S[5], 5, 0, 13, 8, 180, 60).l(S[5], 1, 8, 12, 8).a(S[4], 8, 8, 14, 14, 270, 120).l(S[4], 3, 10, 9, 10), lambda i: leaf(i, P, -2, 3)),
    'mana_shield': lambda: one(shield, B, B),
    'quick_mind': lambda: two(lambda i: book(i, B), lambda i: clock(i)),
    'resonance': lambda: two(lambda i: i.o(B[4], 1, 1, 14, 14).o(B[2], 2, 2, 13, 13), lambda i: star(i, G)),
    'archmage': lambda: two(lambda i: book(i, R), lambda i: head(i, G, 1, 2, R)),
    # warrior
    'brute': lambda: one(sword),
    'tough_skin': lambda: one(shield, E, S),
    'vitality': lambda: two(lambda i: heart(i, R, 0, 0), lambda i: plus(i)),
    'giant_arms': lambda: one(hammer),
    'iron_guard': lambda: one(shield, S, R),
    'lifesteal': lambda: two(sword, lambda i: i.rows(shades(R), 9, 8, '  4  ', '  3  ', ' 433 ', '45332', '43322', ' 222 ')),
    'execution': lambda: one(axe, R),
    'fury': lambda: two(lambda i: flame(i, R), lambda i: sword(i)),
    'dragon_slayer': lambda: two(lambda i: head(i, R, 0, 0), lambda i: i.l(S[5], 14, 1, 5, 10).l(S[3], 14, 2, 6, 10).l(G[3], 3, 8, 7, 12).l(G[2], 4, 11, 2, 13)),
    'last_stand': lambda: two(lambda i: flame(i, G, 0, 0), lambda i: heart(i, R, 1, 4)),
    # smith
    'temper': lambda: two(lambda i: i.l(W[3], 2, 13, 13, 13).l(W[4], 3, 11, 5, 11).l(W[4], 9, 11, 12, 11), sword),
    'friendly_anvil': lambda: one(anvil),
    'fitted_armor': lambda: one(lambda i: i.p(S[3], 1, 3, 5, 2, 10, 2, 14, 3, 13, 7, 11, 7, 11, 13, 4, 13, 4, 7, 2, 7).p(S[4], 4, 4, 7, 5, 7, 12, 5, 12).l(S[5], 2, 3, 5, 2).p(D[1], 6, 2, 9, 2, 7, 4).l(G[3], 4, 10, 11, 10)),
    'double_pour': lambda: two(lambda i: ingot(i, G, 0, -3), lambda i: ingot(i, F, 0, 2)),
    'dragon_bellows': lambda: two(lambda i: flame(i, F, 3, 0), lambda i: i.p(E[3], 0, 5, 7, 2, 10, 8, 7, 14, 0, 11).p(E[4], 1, 6, 6, 4, 8, 7, 1, 8).l(E[1], 1, 8, 9, 8).l(G[3], 10, 8, 12, 8)),
    'forge_skin': lambda: two(lambda i: flame(i, F, 0, 0), lambda i: hand(i, E, 2, 3)),
    'upkeep': lambda: two(hammer, lambda i: plus(i, P, 11, 11)),
    'dragon_edge': lambda: one(sword, N, R),
    'sister_scales': lambda: two(lambda i: scale(i, W, 2, -1), lambda i: scale(i, F, -1, 1)),
    'legend': lambda: two(anvil, lambda i: star(i, G, 7, 5, 5)),
    # miner
    'miner_arm': lambda: one(pick),
    'rich_vein': lambda: one(ore, G),
    'rock_body': lambda: one(lambda i: i.p(C[3], 4, 2, 10, 1, 14, 6, 13, 12, 7, 14, 2, 11, 1, 6).p(C[4], 4, 2, 10, 1, 8, 6, 2, 7).p(C[2], 8, 6, 14, 6, 13, 12, 7, 14).l(C[5], 4, 2, 9, 1).l(C[1], 8, 6, 7, 13)),
    'gem_hunter': lambda: one(gem, W),
    'cave_eyes': lambda: one(eye, T),
    'long_arm': lambda: two(lambda i: i.l(E[3], 1, 14, 6, 9, w=2), lambda i: hand(i, E, 3, 0)),
    'pick_rhythm': lambda: two(pick, lambda i: clock(i, F, 1, 1)),
    'whole_vein': lambda: two(lambda i: i.p(C[2], 1, 1, 8, 1, 8, 8, 1, 8).r(I[3], 3, 3, 4, 4).x(I[5], (3, 3)).r(I[3], 6, 6, 7, 7), lambda i: i.r(C[2], 5, 5, 14, 14).l(C[4], 5, 5, 14, 5).r(I[3], 7, 7, 8, 8).x(I[5], (7, 7)).r(I[3], 11, 9, 12, 10).x(I[5], (11, 9)).r(I[3], 8, 11, 9, 12).x(I[5], (8, 11))),
    'lair_looter': lambda: one(lambda i: i.p(G[2], 0, 14, 4, 9, 11, 8, 15, 14).e(G[3], 2, 9, 7, 13).e(G[3], 8, 9, 13, 13).e(G[4], 5, 5, 10, 10).o(G[2], 5, 5, 10, 10).x(G[5], (7, 6), (4, 10), (10, 10)).l(G[1], 0, 14, 15, 14).x(R[4], (12, 11), (3, 13))),
    'ore_sense': lambda: two(lambda i: ore(i, G), lambda i: i.p(N[5], 2, 8, 5, 5, 10, 5, 13, 8, 10, 11, 5, 11).e(W[3], 5, 5, 10, 11).r(D[0], 7, 6, 8, 10).x(W[5], (6, 6))),
    # cook
    'lively_stove': lambda: one(oven),
    'stacked_wood': lambda: two(lambda i: i.r(E[2], 4, 3, 14, 7).l(E[3], 4, 3, 14, 3).e(E[4], 2, 3, 6, 7).x(E[2], (4, 5)), lambda i: i.r(E[2], 3, 9, 13, 13).l(E[3], 3, 9, 13, 9).e(E[4], 1, 9, 5, 13).x(E[2], (3, 11))),
    'hearty_eater': lambda: one(meat, E),
    'extra_portion': lambda: two(lambda i: meat(i, E, 0, 0), lambda i: plus(i, G)),
    'generous_garden': lambda: one(wheat),
    'good_line': lambda: one(fish),
    'home_cooking': lambda: two(lambda i: bowl(i, G, 0, 1), lambda i: i.l(N[5], 5, 4, 5, 3).l(N[4], 6, 2, 6, 1).l(N[5], 9, 4, 9, 3).l(N[4], 10, 2, 10, 1)),
    'dragon_stew': lambda: two(lambda i: meat(i, R), lambda i: i.p(F[4], 10, 8, 13, 10, 12, 13, 10, 15, 8, 13, 7, 10).l(F[2], 10, 9, 10, 14)),
    'feast': lambda: two(lambda i: bowl(i, R, 0, 1), lambda i: meat(i, E, 2, -1)),
    'dragon_chef': lambda: two(lambda i: head(i, F, 0, 3), lambda i: i.e(N[5], 1, 0, 6, 5).e(N[5], 5, 0, 10, 5).r(N[4], 3, 4, 8, 6).l(N[3], 3, 6, 8, 6)),
    # tamer
    'bond': lambda: two(lambda i: head(i, K, 1, 1), lambda i: i.rows(shades(R), 0, 9, '43 33', '45333', '33332', ' 332 ', '  2  ')),
    'thick_scales': lambda: one(scale, K),
    'nursery': lambda: two(lambda i: head(i, K, -1, 3), lambda i: up(i, P, 11, 1)),
    'full_belly': lambda: two(lambda i: meat(i, R), lambda i: i.rows(shades(K), 8, 8, '4 4 4 ', '444443', '443333', ' 3332 ', '  32  ')),
    'life_tie': lambda: two(lambda i: heart(i, K, -1, -1), lambda i: heart(i, R, 4, 4)),
    'incubator': lambda: two(lambda i: flame(i, F, 0, 2), lambda i: i.e(K[2], 4, 4, 10, 13).e(K[3], 4, 4, 9, 12).e(K[4], 5, 5, 7, 8).x(K[1], (8, 8), (6, 10), (9, 10))),
    'dragon_rider': lambda: one(lambda i: i.p(E[3], 2, 4, 5, 6, 10, 6, 14, 3, 13, 9, 10, 9, 8, 11, 5, 9, 2, 9).l(E[5], 2, 4, 5, 6).l(E[4], 5, 6, 10, 6).l(E[4], 10, 6, 14, 3).l(S[4], 7, 10, 7, 12).o(S[4], 5, 11, 9, 14)),
    'fierce_breath': lambda: two(lambda i: i.p(F[2], 6, 8, 15, 2, 14, 8, 15, 14).p(F[4], 7, 8, 13, 5, 12, 8, 13, 11).l(F[5], 8, 8, 12, 8), lambda i: head(i, K, -5, 0)),
    'dragon_gifts': lambda: one(lambda i: i.r(K[3], 2, 6, 13, 13).l(K[4], 2, 6, 13, 6).r(G[3], 7, 6, 8, 13).r(K[2], 2, 12, 13, 13).r(G[3], 7, 12, 8, 13).o(G[4], 3, 1, 7, 5).o(G[4], 8, 1, 12, 5).x(G[5], (7, 6))),
    'dragon_soul': lambda: two(lambda i: i.e(K[1], 1, 1, 14, 14).o(K[4], 1, 1, 14, 14), lambda i: head(i, G, 0, 0, W)),
    # archer
    'steady_hand': lambda: one(bow),
    'quick_draw': lambda: two(bow, lambda i: i.l(E[4], 3, 8, 12, 8).p(S[4], 12, 6, 14, 8, 12, 10).l(R[3], 1, 7, 4, 7).l(R[4], 1, 9, 4, 9)),
    'arrow_keeper': lambda: two(lambda i: arrow(i, S, W), lambda i: i.a(P[4], 7, 7, 14, 14, 300, 200).p(P[4], 6, 10, 10, 10, 8, 13)),
    'hawk_eye': lambda: one(eye, G),
    'swift_arrow': lambda: two(lambda i: i.l(N[4], 1, 5, 5, 1).l(N[3], 9, 14, 13, 10).l(N[4], 1, 9, 3, 7), lambda i: arrow(i, W, W)),
    'hunter_step': lambda: two(lambda i: lines(i, G), lambda i: boot(i, E, 1, 1)),
    'long_shot': lambda: two(lambda i: i.e(N[4], 1, 1, 14, 14).e(R[3], 3, 3, 12, 12).e(N[5], 5, 5, 10, 10).e(R[3], 7, 7, 8, 8), lambda i: i.l(E[4], 8, 8, 13, 3).x(G[5], (14, 1), (14, 2), (13, 1), (15, 3), (12, 2))),
    'sky_hunter': lambda: two(lambda i: wing(i, K, 0, -1), lambda i: arrow(i, S, G, -1, 2)),
    'hunter_mark': lambda: one(lambda i: i.o(G[4], 2, 2, 13, 13).o(G[3], 3, 3, 12, 12).l(G[5], 7, 0, 7, 4).l(G[5], 8, 0, 8, 4).l(G[5], 7, 11, 7, 15).l(G[5], 8, 11, 8, 15).l(G[5], 0, 7, 4, 7).l(G[5], 0, 8, 4, 8).l(G[5], 11, 7, 15, 7).l(G[5], 11, 8, 15, 8).r(R[4], 7, 7, 8, 8)),
    'dragon_arrow': lambda: two(lambda i: flame(i, W, 2, 0), lambda i: arrow(i, G, F)),
    # rogue
    'light_feet': lambda: two(lambda i: boot(i, E, 1, 2), lambda i: i.p(S[5], 0, 2, 6, 4, 6, 7, 3, 7).l(S[3], 1, 4, 5, 6)),
    'quick_hands': lambda: two(lambda i: dagger(i, 2, 2, T), lambda i: dagger(i, -2, -1)),
    'cat_leap': lambda: two(lambda i: boot(i, T, -1, 0), lambda i: up(i, G, 12, 2)),
    'double_jump': lambda: two(lambda i: i.p(T[3], 7, 8, 13, 13, 7, 11, 2, 13).l(T[4], 2, 12, 7, 8), lambda i: i.p(T[4], 7, 2, 13, 7, 7, 5, 2, 7).l(T[5], 2, 6, 7, 2)),
    'shadow': lambda: one(lambda i: i.p(D[3], 7, 1, 11, 4, 13, 13, 2, 13, 4, 4).p(D[4], 7, 1, 5, 5, 4, 12, 2, 13, 4, 4).p(D[0], 6, 4, 9, 4, 10, 8, 7, 10, 5, 8).x(T[5], (6, 6), (9, 6))),
    'thrown_edge': lambda: two(lambda i: i.l(N[3], 1, 9, 4, 6).l(N[3], 6, 14, 9, 11), lambda i: dagger(i, 1, -1, S, T)),
    'backstab': lambda: two(lambda i: i.p(D[4], 2, 14, 3, 7, 6, 5, 4, 2, 7, 0, 10, 2, 8, 5, 11, 7, 12, 14), lambda i: i.l(S[5], 15, 4, 9, 9).l(S[3], 15, 5, 9, 10).l(R[4], 7, 10, 8, 12).x(R[3], (7, 13), (6, 11))),
    'evasion': lambda: two(lambda i: i.e(D[3], 1, 1, 5, 5).p(D[3], 1, 14, 2, 7, 5, 7, 6, 14), lambda i: i.e(T[3], 8, 1, 12, 5).p(T[3], 7, 14, 8, 7, 12, 7, 13, 14).x(T[5], (9, 2)).l(T[4], 8, 8, 8, 13)),
    'deep_pockets': lambda: one(lambda i: i.e(E[2], 1, 5, 14, 14).e(E[3], 2, 5, 12, 13).p(E[3], 5, 6, 3, 2, 12, 2, 10, 6).l(G[3], 5, 5, 10, 5).l(E[4], 4, 2, 11, 2).e(G[3], 5, 8, 9, 12).x(G[5], (6, 9))),
    'shadow_master': lambda: two(lambda i: i.e(D[2], 1, 1, 14, 14).e(D[1], 2, 2, 13, 13).x(N[5], (4, 3), (11, 5)), lambda i: i.p(T[1], 7, 3, 11, 6, 12, 13, 3, 13, 4, 6).p(D[0], 6, 6, 9, 6, 10, 9, 5, 9).x(T[5], (6, 7), (9, 7)).l(S[5], 13, 3, 10, 9).l(G[3], 9, 9, 11, 11)),
    # added later: two more for each path, and people
    'scholar': lambda: two(lambda i: book(i, P), lambda i: star(i, P, 10, 10, 4)),
    'overflow': lambda: two(lambda i: i.p(B[2], 2, 5, 13, 5, 11, 14, 4, 14).l(B[4], 2, 5, 13, 5).p(G[3], 2, 6, 3, 13, 5, 14, 4, 6).p(G[2], 11, 6, 12, 6, 11, 14, 10, 14), lambda i: drop(i, B, 0, -2)),
    'first_blood': lambda: two(sword, lambda i: star(i, R, 11, 11, 4)),
    'shield_wall': lambda: two(lambda i: i.p(S[2], 1, 3, 7, 3, 7, 9, 4, 13, 1, 9), lambda i: i.p(S[3], 5, 2, 14, 2, 14, 8, 10, 14, 5, 8).p(S[4], 6, 3, 9, 3, 9, 12, 6, 8).l(R[3], 10, 4, 10, 11).l(R[3], 7, 6, 13, 6)),
    'fine_work': lambda: two(lambda i: hammer(i, S), lambda i: i.x(B[5], (3, 3), (12, 12), (2, 7)).l(B[4], 3, 1, 3, 5).l(B[4], 1, 3, 5, 3).l(B[4], 12, 10, 12, 14).l(B[4], 10, 12, 14, 12)),
    'salvage': lambda: two(lambda i: i.p(S[3], 2, 13, 6, 9, 5, 8, 8, 6, 7, 10, 4, 14).p(S[4], 10, 7, 9, 5, 14, 1, 13, 5), lambda i: ingot(i, S, 1, 2)),
    'deep_strength': lambda: two(lambda i: i.p(C[2], 0, 14, 0, 5, 4, 8, 7, 4, 11, 8, 15, 5, 15, 14).l(C[4], 4, 8, 7, 4), lambda i: hand(i, E, 1, 3)),
    'lucky_strike': lambda: two(pick, lambda i: star(i, G, 4, 10, 4)),
    'good_drink': lambda: one(bottle, K),
    'full_heart': lambda: two(lambda i: bowl(i, G, 0, 2), lambda i: heart(i, R, 0, -3)),
    'pack_leader': lambda: one(lambda i: i.e(K[3], 5, 7, 11, 13).e(K[4], 6, 7, 9, 10).e(K[3], 1, 4, 4, 8).e(K[3], 12, 4, 15, 8).e(K[3], 4, 1, 7, 5).e(K[3], 9, 1, 12, 5).x(K[5], (2, 5), (5, 2), (10, 2), (13, 5))),
    'swift_saddle': lambda: two(lambda i: i.l(N[4], 0, 5, 4, 5).l(N[3], 0, 8, 3, 8).l(N[4], 0, 11, 4, 11), lambda i: i.p(E[3], 4, 4, 6, 6, 11, 6, 15, 3, 14, 9, 11, 9, 9, 11, 6, 9, 4, 9).l(E[5], 4, 4, 6, 6).l(E[4], 6, 6, 11, 6).l(E[4], 11, 6, 15, 3).l(S[4], 8, 10, 8, 12).o(S[4], 6, 11, 10, 14)),
    'twin_arrow': lambda: two(lambda i: arrow(i, S, R, 1, 1), lambda i: arrow(i, S, W, -2, -1)),
    'patient_hunter': lambda: two(bow, lambda i: clock(i, P, 0, 8)),
    'light_fingers': lambda: two(lambda i: i.e(E[2], 5, 6, 15, 15).e(E[3], 6, 6, 13, 13).l(G[3], 7, 6, 12, 6), lambda i: hand(i, T, -3, -2)),
    'poisoned_edge': lambda: two(lambda i: dagger(i, 1, -1), lambda i: drop(i, P, -3, 3)),
    'haggler': lambda: two(lambda i: coin(i, G, 1, 5, 4), lambda i: i.l(R[4], 14, 1, 14, 9).l(R[4], 13, 1, 13, 9).p(R[4], 10, 8, 15, 8, 13, 13).x(R[5], (13, 1), (13, 3))),
    'silver_tongue': lambda: two(lambda i: bubble(i, V, 1, 2, 12, 8), lambda i: i.rows(shades(R), 5, 4, ' 4 4 ', '45443', '44433', ' 443 ', '  3  ')),
    'good_seller': lambda: two(lambda i: coin(i, G, 0, 7, 3), lambda i: coin(i, G, 4, 3, 4), lambda i: up(i, P, 12, 2)),
    'leader': lambda: one(lambda i: i.l(E[3], 3, 1, 3, 15).l(E[4], 2, 1, 2, 15).p(R[3], 4, 2, 14, 3, 11, 6, 14, 10, 4, 9).l(R[5], 4, 2, 13, 3).l(R[2], 4, 9, 13, 10).p(G[4], 7, 4, 9, 6, 7, 8, 5, 6).x(G[5], (2, 0), (3, 0))),
    'good_company': lambda: two(lambda i: person(i, W, 0, 3), lambda i: person(i, R, 9, 3), lambda i: person(i, V, 4, 5)),
    'errand_runner': lambda: two(lambda i: scroll(i), lambda i: i.e(R[3], 9, 9, 14, 14).e(R[4], 10, 9, 13, 12).x(R[5], (11, 10))),
    'guest': lambda: two(lambda i: moon(i, G, 1, -1), lambda i: i.r(E[2], 1, 10, 14, 13).r(R[3], 6, 8, 14, 11).r(N[5], 2, 8, 6, 10).l(R[4], 6, 8, 14, 8).l(E[3], 1, 7, 1, 15).l(E[3], 14, 10, 14, 15)),
    'storyteller': lambda: two(lambda i: book(i, V), lambda i: i.p(W[3], 15, 0, 9, 4, 6, 11, 8, 11, 13, 6).l(W[5], 14, 1, 7, 10).l(N[4], 6, 11, 5, 13)),
    'inspire': lambda: one(lambda i: i.p(G[3], 1, 7, 4, 6, 12, 2, 13, 2, 13, 12, 12, 12, 4, 9, 1, 9).p(G[4], 4, 6, 12, 2, 12, 6, 4, 7).l(G[5], 13, 2, 13, 12).r(E[3], 3, 10, 5, 13).l(V[5], 15, 4, 15, 4).x(V[5], (15, 7), (15, 10), (14, 0), (14, 14))),
    'crownless': lambda: one(crown),
    'good_name': lambda: two(lambda i: scroll(i, V), lambda i: i.l(P[3], 5, 9, 8, 12, w=2).l(P[4], 8, 12, 14, 4, w=2).x(P[5], (14, 4), (13, 5))),
    'good_star': lambda: two(lambda i: i.x(G[3], (2, 3), (13, 12), (3, 12)).x(V[5], (13, 2)), lambda i: star(i, V, 7, 7, 7)),
}

# ==== the ways: for every branch six to the left, six to the right, the bridge and what is beyond the trunk
WAYS = {
    # mage
    'meditation': lambda: two(lambda i: i.o(B[3], 1, 1, 14, 14).x(B[5], (7, 1), (8, 1)), lambda i: i.e(W[4], 6, 2, 9, 5).p(W[3], 5, 11, 6, 7, 9, 7, 10, 11).l(W[3], 3, 12, 12, 12).l(W[4], 4, 11, 6, 8).l(W[4], 11, 11, 9, 8)),
    'pain_teaches': lambda: two(lambda i: i.p(R[3], 1, 1, 6, 4, 9, 1, 9, 6, 14, 6, 10, 9, 13, 14, 8, 11, 4, 14, 5, 9, 1, 7, 5, 6), lambda i: drop(i, B, 1, 1)),
    'rune_cloak': lambda: one(lambda i: i.p(B[2], 5, 2, 10, 2, 14, 14, 8, 12, 1, 14).p(B[3], 5, 2, 7, 3, 5, 12, 1, 14).l(B[5], 5, 2, 10, 2).x(G[4], (7, 5), (7, 6), (6, 7), (8, 7), (10, 9), (10, 10), (9, 11), (4, 10), (4, 11), (5, 10))),
    'mana_thirst': lambda: two(sword, lambda i: drop(i, B, 3, 3)),
    'relic_tongue': lambda: two(lambda i: i.o(G[3], 2, 5, 11, 14).o(G[4], 3, 6, 10, 13).p(B[3], 6, 1, 9, 4, 6, 7, 3, 4).x(B[5], (5, 3), (6, 2)), lambda i: i.a(B[5], 8, 3, 13, 9, 280, 80).a(B[4], 9, 1, 15, 11, 285, 75)),
    'time_weaver': lambda: two(lambda i: spiral(i, B), lambda i: i.p(G[4], 4, 2, 11, 2, 8, 7, 11, 13, 4, 13, 7, 7).p(N[5], 5, 3, 10, 3, 7, 6).p(G[2], 5, 12, 10, 12, 8, 9).l(G[5], 4, 2, 11, 2)),
    'element_brand': lambda: two(lambda i: flame(i, F, -3, 1), lambda i: snow(i, I, 2, -2), lambda i: leaf(i, P, 4, 4)),
    'reaction': lambda: two(lambda i: i.p(F[3], 1, 3, 7, 7, 1, 12).p(F[4], 1, 5, 5, 7, 1, 10), lambda i: i.p(W[3], 14, 3, 8, 7, 14, 12).p(W[4], 14, 5, 10, 7, 14, 10), lambda i: star(i, V, 7, 7, 4)),
    'spell_chain': lambda: one(lambda i: i.o(B[4], 1, 8, 7, 14).o(B[3], 2, 9, 6, 13).o(B[5], 5, 4, 11, 10).o(B[4], 6, 5, 10, 9).o(K[4], 9, 0, 15, 6).o(K[3], 10, 1, 14, 5)),
    'wild_spark': lambda: two(lambda i: i.l(B[3], 2, 2, 5, 5).l(B[3], 13, 13, 10, 10).l(B[3], 13, 2, 10, 5).l(B[3], 2, 13, 5, 10), lambda i: bolt(i, K, 0, 0)),
    'mage_blood': lambda: two(lambda i: heart(i, B, 0, 0), lambda i: star(i, G, 7, 7, 3)),
    'cataclysm': lambda: two(lambda i: i.p(B[2], 7, 0, 9, 4, 14, 2, 12, 7, 15, 10, 11, 11, 10, 15, 7, 12, 3, 14, 4, 10, 0, 8, 4, 6, 2, 2, 6, 4).p(B[4], 7, 3, 9, 6, 12, 5, 10, 8, 11, 11, 8, 10, 5, 12, 5, 9, 3, 7, 6, 6), lambda i: skull(i, N, 0, 1)),
    'spellblade': lambda: two(lambda i: i.a(B[4], 0, 0, 15, 15, 120, 330).a(B[3], 1, 1, 14, 14, 130, 320), lambda i: sword(i, B, G)),
    'arcane_echo': lambda: two(lambda i: star(i, B, 5, 9, 5), lambda i: star(i, K, 10, 5, 5)),
    # warrior
    'bloodlust': lambda: two(lambda i: heart(i, D, 0, 0), lambda i: i.rows(shades(R), 2, 7, '333333332', ' 4333332 ', '  33322  ', '   322   ', '    2    ')),
    'cleave': lambda: two(lambda i: i.a(N[5], 0, 1, 14, 15, 180, 330).a(N[4], 1, 2, 13, 14, 185, 325).a(N[3], 2, 3, 12, 13, 190, 320), lambda i: axe(i, S)),
    'battle_rhythm': lambda: two(lambda i: i.e(E[2], 2, 5, 13, 14).r(R[3], 2, 7, 13, 11).e(N[4], 2, 4, 13, 9).l(G[4], 4, 10, 6, 12).l(G[4], 9, 10, 11, 12), lambda i: i.l(E[4], 1, 1, 6, 6).e(N[5], 5, 5, 7, 7).l(E[4], 14, 1, 9, 6).e(N[5], 8, 5, 10, 7)),
    'second_wind': lambda: two(lambda i: i.a(I[4], 5, 0, 13, 8, 180, 60).l(I[4], 1, 8, 12, 8).a(I[3], 8, 8, 14, 14, 270, 120).l(I[3], 3, 11, 9, 11), lambda i: heart(i, R, -1, 0)),
    'godslayer': lambda: two(lambda i: crown(i, G, 0, 2, B), lambda i: i.l(S[5], 14, 0, 5, 9).l(S[3], 14, 1, 6, 9).l(R[3], 3, 7, 8, 12).l(R[2], 4, 10, 1, 13)),
    'earthshaker': lambda: two(lambda i: i.p(E[3], 0, 14, 1, 9, 6, 11, 7, 14).p(E[3], 15, 14, 14, 9, 9, 11, 8, 14).p(E[4], 1, 9, 6, 11, 3, 11).p(F[4], 6, 14, 7, 11, 9, 14), lambda i: i.l(E[3], 7, 0, 7, 6).r(S[3], 3, 4, 11, 9).l(S[5], 3, 4, 11, 4).l(S[1], 3, 9, 11, 9)),
    'rooted': lambda: two(lambda i: boot(i, S, 0, 0), lambda i: i.l(E[2], 3, 12, 1, 15).l(E[3], 6, 13, 6, 15).l(E[2], 10, 13, 12, 15)),
    'guardian': lambda: two(lambda i: person(i, W, 0, 5), lambda i: person(i, P, 9, 5), lambda i: shield(i, S, G)),
    'counter': lambda: two(lambda i: i.a(R[4], 1, 1, 14, 14, 160, 20).p(R[4], 11, 7, 15, 7, 13, 11), lambda i: sword(i)),
    'unbowed': lambda: two(lambda i: i.o(P[2], 1, 1, 14, 14).l(P[2], 3, 3, 12, 12), lambda i: helmet(i, S, 0, 0)),
    'seal_breaker': lambda: two(lambda i: i.e(B[1], 1, 1, 14, 14).o(B[4], 1, 1, 14, 14).o(B[3], 4, 4, 11, 11), lambda i: i.l(G[5], 7, 0, 5, 5).l(G[4], 5, 5, 9, 8).l(G[5], 9, 8, 6, 15)),
    'bastion': lambda: one(lambda i: i.r(C[3], 2, 4, 13, 14).r(C[3], 1, 1, 4, 5).r(C[3], 6, 1, 9, 5).r(C[3], 11, 1, 14, 5).l(C[5], 1, 1, 4, 1).l(C[5], 6, 1, 9, 1).l(C[5], 11, 1, 14, 1).r(D[0], 6, 9, 9, 14).l(C[1], 2, 7, 13, 7).x(R[4], (7, 3), (8, 3)).l(C[2], 12, 8, 12, 14)),
    'field_repair': lambda: two(lambda i: sword(i, S, R), lambda i: hammer(i, C)),
    'colossus': lambda: one(lambda i: i.e(C[4], 5, 0, 10, 5).p(C[3], 1, 14, 2, 7, 5, 5, 10, 5, 13, 7, 14, 14, 10, 14, 10, 10, 5, 10, 5, 14).p(C[4], 1, 13, 2, 7, 5, 5, 6, 9, 4, 13).x(F[4], (6, 2), (9, 2)).l(C[1], 7, 6, 8, 9)),
    # smith
    'whetstone': lambda: two(lambda i: i.p(C[2], 1, 10, 4, 7, 14, 7, 12, 10).r(C[1], 1, 10, 12, 13).l(C[4], 4, 7, 14, 7), lambda i: i.l(S[5], 3, 9, 11, 1).l(S[3], 4, 9, 12, 1).x(G[5], (12, 5), (14, 3), (14, 6), (13, 1)).l(E[3], 0, 12, 2, 10)),
    'spiked_plates': lambda: two(lambda i: spikes(i, S), lambda i: i.e(S[2], 4, 4, 11, 11).e(S[4], 5, 5, 8, 8)),
    'full_plate': lambda: two(lambda i: plate(i, S, 0, 3), lambda i: i.p(G[3], 5, 6, 5, 2, 7, 0, 8, 0, 10, 2, 10, 6).l(D[0], 6, 4, 9, 4).l(G[5], 6, 2, 7, 1)),
    'good_patch': lambda: two(lambda i: shield(i, S, S), lambda i: i.r(E[3], 6, 6, 13, 12).l(E[4], 6, 6, 13, 6).x(N[5], (7, 7), (12, 7), (7, 11), (12, 11))),
    'no_grudge': lambda: two(anvil, lambda i: heart(i, P, 3, 3)),
    'dragon_shell': lambda: two(lambda i: plate(i, F, 0, 0), lambda i: i.p(G[3], 11, 5, 15, 8, 14, 12, 11, 15, 8, 12, 7, 8).p(G[4], 11, 5, 11, 13, 8, 12, 7, 8).l(G[1], 11, 7, 11, 14)),
    'thrifty_smith': lambda: two(lambda i: ingot(i, S, 0, 2), lambda i: i.a(P[4], 2, 0, 12, 10, 180, 70).p(P[4], 9, 7, 14, 6, 12, 11)),
    'forge_child': lambda: two(lambda i: flame(i, F, 0, 0), lambda i: person(i, V, 4, 5)),
    'fire_lessons': lambda: two(lambda i: book(i, F), lambda i: flame(i, F, 3, 4)),
    'keen_tools': lambda: two(lambda i: pick(i, I), lambda i: i.x(V[5], (3, 6), (1, 8), (3, 10), (5, 8)).l(V[5], 3, 7, 3, 9).l(V[5], 2, 8, 4, 8)),
    'wise_wheel': lambda: two(lambda i: i.e(C[2], 1, 1, 12, 12).e(C[3], 2, 2, 10, 10).e(C[1], 5, 5, 8, 8).l(E[3], 2, 14, 5, 10).l(E[3], 11, 14, 8, 10), lambda i: star(i, P, 11, 11, 4)),
    'awakened_steel': lambda: two(lambda i: i.p(F[2], 13, 0, 15, 5, 11, 9, 13, 13, 8, 11, 4, 14, 4, 9, 1, 5, 6, 4), lambda i: sword(i, N, R)),
    'hot_pick': lambda: one(lambda i: pick(i, F)),
    'living_steel': lambda: two(lambda i: i.a(P[4], 0, 0, 15, 15, 100, 260).a(P[3], 0, 0, 15, 15, 280, 80), lambda i: i.p(S[3], 4, 4, 8, 2, 12, 4, 11, 10, 8, 13, 5, 10).p(S[4], 4, 4, 8, 2, 8, 12, 5, 10).l(P[4], 8, 5, 8, 10).l(P[4], 6, 7, 10, 7)),
    # miner
    'geologist': lambda: two(lambda i: ore(i, W), lambda i: i.o(N[4], 5, 5, 12, 12).e(I[4], 6, 6, 11, 11).x(I[5], (7, 7), (8, 7), (7, 8)).l(E[3], 12, 12, 14, 14, w=2)),
    'crystal_hand': lambda: one(lambda i: i.p(B[3], 7, 0, 10, 4, 9, 13, 5, 13, 4, 4).p(B[4], 7, 0, 7, 12, 5, 13, 4, 4).p(B[2], 11, 6, 14, 8, 12, 14, 9, 13).p(B[4], 1, 7, 4, 8, 5, 14, 2, 13).l(B[5], 7, 1, 5, 4).l(C[2], 1, 14, 14, 14)),
    'hard_breaker': lambda: two(lambda i: i.r(D[1], 3, 3, 14, 14).l(D[4], 3, 3, 14, 3).l(B[3], 6, 6, 9, 9).l(B[2], 9, 9, 8, 13).l(B[3], 9, 9, 13, 8).x(B[4], (5, 11), (12, 5)), lambda i: i.l(E[3], 0, 9, 5, 4).p(S[3], 3, 3, 6, 0, 9, 3, 6, 6).l(S[5], 3, 3, 6, 0)),
    'sifter': lambda: one(lambda i: i.e(E[2], 1, 1, 14, 7).e(G[3], 2, 2, 13, 6).l(E[4], 1, 4, 14, 4).l(E[2], 4, 2, 4, 6).l(E[2], 7, 2, 7, 6).l(E[2], 10, 2, 10, 6).x(G[4], (4, 9), (7, 10), (10, 9), (6, 12), (9, 13), (12, 11), (3, 12)).x(W[4], (8, 11))),
    'pick_care': lambda: two(pick, lambda i: heart(i, R, 4, 5)),
    'growing_vein': lambda: two(lambda i: ore(i, G), lambda i: up(i, P, 11, 8)),
    'mine_lungs': lambda: two(lambda i: i.p(K[2], 6, 3, 6, 12, 2, 13, 1, 9, 4, 4).p(K[3], 5, 4, 5, 11, 2, 12, 2, 9).p(K[2], 9, 3, 9, 12, 13, 13, 14, 9, 11, 4).p(K[3], 10, 4, 12, 9, 10, 10).l(N[4], 7, 0, 7, 5).l(N[4], 8, 0, 8, 5), lambda i: i.o(W[5], 10, 9, 14, 13)),
    'mountain_goat': lambda: two(lambda i: i.p(C[3], 0, 14, 0, 11, 4, 11, 4, 8, 8, 8, 8, 5, 12, 5, 12, 2, 15, 2, 15, 14).l(C[5], 0, 11, 4, 11).l(C[5], 4, 8, 8, 8).l(C[5], 8, 5, 12, 5).l(C[5], 12, 2, 15, 2), lambda i: boot(i, E, -3, -2)),
    'sapper': lambda: one(shovel),
    'bat_ears': lambda: one(lambda i: i.p(D[3], 7, 5, 8, 5, 10, 7, 15, 3, 14, 11, 11, 9, 8, 13, 7, 13, 4, 9, 1, 11, 0, 3, 5, 7).p(D[4], 7, 6, 5, 8, 1, 5, 1, 9, 4, 8, 7, 12).p(D[4], 5, 5, 6, 2, 7, 5).p(D[4], 8, 5, 9, 2, 10, 5).x(R[4], (6, 7), (9, 7))),
    'dark_dweller': lambda: two(lambda i: i.r(D[0], 1, 1, 14, 14).p(D[2], 1, 1, 6, 1, 3, 5, 1, 7).p(D[2], 14, 14, 9, 14, 12, 10, 14, 9), lambda i: i.p(T[5], 2, 6, 6, 8, 2, 9).p(T[5], 13, 6, 9, 8, 13, 9).l(T[3], 4, 12, 11, 12)),
    'tunnel_king': lambda: two(lambda i: i.r(C[2], 1, 3, 14, 14).l(C[4], 1, 3, 14, 3).e(D[0], 3, 6, 12, 14).r(D[0], 3, 10, 12, 14).l(E[3], 3, 9, 3, 14).l(E[3], 12, 9, 12, 14).l(E[4], 3, 8, 12, 8), lambda i: small_crown(i, G, 4, 1)),
    'forager': lambda: two(lambda i: mushroom(i, R, -1, 0), lambda i: mushroom(i, E, 5, 5)),
    'mother_lode': lambda: two(lambda i: i.p(C[2], 7, 0, 15, 6, 13, 14, 2, 14, 0, 6).p(C[3], 7, 0, 7, 6, 2, 13, 0, 6), lambda i: gem(i, G, 0, 1), lambda i: i.x(V[5], (3, 2), (13, 3), (12, 12))),
    # cook
    'green_thumb': lambda: two(lambda i: i.rows(shades(E), 1, 5, '    44   ', '   444   ', '   443   ', ' 4 443   ', '444433333', '444333332', '434333332', '433333332', ' 33333322'), lambda i: i.p(P[4], 6, 5, 9, 1, 14, 1, 13, 5, 10, 7).p(P[3], 6, 5, 14, 1, 13, 5, 10, 7).l(P[5], 6, 6, 12, 2)),
    'resow': lambda: two(lambda i: i.p(E[2], 0, 14, 2, 10, 13, 10, 15, 14).l(E[4], 2, 10, 13, 10).x(E[1], (4, 12), (8, 13), (11, 12)), lambda i: i.l(P[3], 7, 10, 7, 4).p(P[4], 7, 6, 3, 5, 2, 2, 6, 3).p(P[3], 8, 5, 12, 4, 13, 1, 9, 2).x(P[5], (3, 3), (12, 2))),
    'bee_friend': lambda: one(bee),
    'patient_angler': lambda: two(lambda i: i.l(E[3], 1, 14, 10, 2).l(E[4], 2, 13, 10, 3).l(N[5], 11, 2, 13, 9).a(S[4], 10, 8, 14, 13, 0, 200), lambda i: clock(i, W, 0, 1)),
    'compost': lambda: two(lambda i: i.p(E[2], 2, 5, 13, 5, 12, 14, 3, 14).l(E[4], 2, 5, 13, 5).l(E[1], 6, 6, 6, 13).l(E[1], 10, 6, 10, 13), lambda i: i.l(N[5], 4, 6, 9, 1, w=2).x(N[5], (3, 5), (5, 7), (8, 0), (11, 2))),
    'great_harvest': lambda: two(lambda i: i.l(G[3], 3, 14, 3, 6).l(G[4], 2, 4, 3, 9).l(G[4], 5, 4, 4, 9).l(G[3], 12, 14, 12, 6).l(G[4], 11, 4, 12, 9).l(G[4], 14, 4, 13, 9), lambda i: hoe(i, S)),
    'spices': lambda: two(lambda i: i.p(R[3], 3, 2, 7, 4, 8, 9, 5, 13, 3, 14, 5, 9).l(R[5], 4, 4, 6, 7).l(P[3], 3, 2, 2, 0), lambda i: i.p(E[3], 8, 7, 14, 7, 13, 13, 9, 13).r(S[4], 8, 4, 14, 7).x(D[1], (10, 5), (12, 5)).l(E[5], 9, 9, 9, 12)),
    'iron_stomach': lambda: one(lambda i: i.p(S[3], 5, 1, 8, 1, 8, 4, 12, 5, 14, 9, 11, 14, 5, 14, 2, 11, 3, 9, 6, 10, 7, 8, 5, 5).p(S[4], 5, 1, 6, 1, 7, 5, 9, 7, 8, 11, 6, 12, 3, 10, 7, 9).l(S[5], 9, 5, 12, 7).x(S[1], (10, 12), (12, 10), (7, 13))),
    'leftovers': lambda: two(lambda i: i.e(N[3], 0, 8, 15, 15).e(N[4], 1, 8, 14, 13).e(N[5], 4, 9, 11, 12), lambda i: i.p(G[2], 4, 10, 4, 5, 6, 3, 9, 4, 9, 6, 11, 7, 11, 10).p(G[4], 5, 9, 5, 6, 7, 4, 8, 6, 10, 8, 10, 9)),
    'reviving_swig': lambda: two(lambda i: bottle(i, R), lambda i: heart(i, R, 4, 4)),
    'slow_fire': lambda: two(lambda i: i.p(D[2], 1, 4, 14, 4, 12, 10, 3, 10).l(C[4], 1, 4, 14, 4).l(C[3], 0, 5, 15, 5).x(N[5], (5, 2), (8, 1), (11, 2)), lambda i: i.p(F[3], 4, 14, 5, 11, 7, 13, 8, 10, 10, 13, 11, 11, 12, 14).p(F[5], 6, 14, 8, 12, 10, 14)),
    'hero_feast': lambda: two(lambda i: bowl(i, G, 0, 2), lambda i: heart(i, G, 0, -3)),
    'treats': lambda: two(lambda i: i.l(N[5], 3, 12, 12, 3, w=3).e(N[4], 1, 10, 4, 14).e(N[5], 3, 12, 6, 15).e(N[4], 10, 0, 13, 4).e(N[5], 12, 2, 15, 5), lambda i: heart(i, K, 5, -3)),
    'shared_table': lambda: two(lambda i: i.r(E[3], 0, 8, 15, 10).l(E[4], 0, 8, 15, 8).r(E[2], 2, 11, 3, 14).r(E[2], 12, 11, 13, 14), lambda i: i.e(N[4], 5, 5, 10, 8).p(R[3], 6, 5, 7, 2, 9, 5).p(G[3], 1, 7, 2, 4, 4, 4, 4, 7).l(G[5], 1, 4, 4, 4).p(G[3], 11, 7, 11, 4, 13, 4, 14, 7).l(G[5], 11, 4, 14, 4)),
    # tamer
    'big_litter': lambda: two(lambda i: egg(i, N, -3, 0), lambda i: egg(i, K, 3, 1)),
    'strong_blood': lambda: two(lambda i: heart(i, R, 0, 0), lambda i: small_paw(i, N, 3, 3)),
    'grateful_flock': lambda: one(lambda i: sheep(i, 0, 0)),
    'hardy_beasts': lambda: two(lambda i: shield(i, E, S), lambda i: small_paw(i, N, 4, 3)),
    'sure_hooves': lambda: one(lambda i: i.a(S[4], 2, 1, 13, 14, 150, 30).a(S[3], 3, 2, 12, 13, 150, 30).a(S[5], 1, 0, 14, 15, 180, 300).a(S[2], 4, 3, 11, 12, 150, 30).x(D[0], (3, 6), (12, 6), (4, 11), (11, 11), (7, 2), (8, 2)).l(G[4], 2, 13, 5, 13).l(G[4], 10, 13, 13, 13)),
    'alpha': lambda: two(lambda i: i.p(C[3], 2, 4, 5, 6, 10, 6, 13, 4, 14, 9, 11, 12, 9, 15, 6, 15, 4, 12, 1, 9).p(C[4], 2, 4, 5, 6, 7, 6, 7, 14, 4, 12, 1, 9).x(F[4], (4, 9), (5, 9), (10, 9), (11, 9)).r(D[0], 6, 13, 9, 14), lambda i: small_crown(i, G, 4, 0)),
    'sky_ace': lambda: two(lambda i: wing(i, K, -1, -1), lambda i: wing(i, G, 1, 4)),
    'dragon_tongue': lambda: two(lambda i: head(i, K, -2, 2), lambda i: bubble(i, V, 7, 0, 7, 5)),
    'scale_shield': lambda: two(lambda i: shield(i, K, G), lambda i: i.p(W[3], 7, 4, 10, 6, 7, 10, 4, 6).p(W[4], 7, 4, 7, 9, 4, 6).x(W[5], (6, 5))),
    'rider_leap': lambda: two(lambda i: i.p(N[5], 1, 6, 3, 2, 7, 0, 8, 0, 12, 2, 14, 6, 11, 5, 8, 6, 7, 6, 4, 5).l(N[3], 2, 6, 7, 11).l(N[3], 13, 6, 8, 11).p(K[3], 4, 5, 5, 1, 7, 0, 7, 6).p(K[3], 11, 5, 10, 1, 8, 0, 8, 6), lambda i: person(i, T, 4, 7)),
    'royal_fodder': lambda: two(lambda i: meat(i, R, 0, 2), lambda i: small_crown(i, G, 5, 0, K)),
    'lineage_gift': lambda: two(lambda i: i.o(G[3], 0, 0, 15, 15).o(G[4], 1, 1, 14, 14), lambda i: drop(i, R, -1, 0), lambda i: i.p(G[4], 9, 5, 12, 5, 15, 8, 15, 10, 11, 10, 9, 12, 7, 12).x(D[0], (12, 7)).l(N[5], 9, 4, 7, 2)),
    'horse_archer': lambda: two(lambda i: horse(i, E, -2, 0), lambda i: i.a(G[3], 6, 1, 14, 14, -80, 80).l(N[5], 11, 1, 11, 14).l(E[4], 6, 8, 14, 8).x(S[5], (15, 8), (14, 7), (14, 9))),
    'heed_call': lambda: two(lambda i: i.p(N[4], 1, 4, 5, 4, 9, 8, 14, 9, 14, 13, 8, 12, 3, 8).l(N[5], 1, 4, 5, 4).l(N[5], 5, 4, 9, 8).l(G[3], 5, 5, 3, 7).l(G[3], 10, 9, 9, 12), lambda i: i.a(K[4], 8, 1, 14, 7, 220, 50).a(K[3], 6, 3, 11, 8, 240, 40)),
    # archer
    'fletcher': lambda: two(lambda i: arrow(i, S, R, 2, 2), lambda i: arrow(i, S, P, 0, 0), lambda i: arrow(i, S, W, -2, -2)),
    'camouflage': lambda: two(lambda i: hood(i, P, G), lambda i: leaf(i, P, -4, 7), lambda i: leaf(i, P, 7, 7)),
    'forest_feet': lambda: two(lambda i: tree(i, -3, -1), lambda i: boot(i, E, 3, 3)),
    'pinning_shot': lambda: two(lambda i: boot(i, E, 1, 2), lambda i: i.l(E[4], 13, 1, 7, 8).x(S[5], (6, 9), (7, 9), (6, 8)).l(R[4], 13, 0, 15, 2).l(R[3], 11, 1, 13, 3)),
    'giant_hunter': lambda: two(lambda i: i.e(C[4], 4, 0, 11, 6).p(C[3], 0, 14, 2, 8, 5, 6, 10, 6, 13, 8, 15, 14).x(F[4], (6, 3), (9, 3)), lambda i: arrow(i, S, R, 0, 1)),
    'wild_hunt': lambda: two(lambda i: i.p(N[4], 6, 8, 5, 5, 2, 4, 1, 1, 3, 3, 4, 0, 6, 4, 9, 4, 11, 0, 12, 3, 14, 1, 13, 4, 10, 5, 9, 8).e(E[3], 5, 6, 10, 14).x(D[0], (6, 9), (9, 9)).x(R[4], (7, 13), (8, 13)), lambda i: i.l(G[4], 0, 9, 3, 9).l(G[4], 12, 9, 15, 9).l(G[4], 0, 12, 3, 12).l(G[4], 12, 12, 15, 12)),
    'head_shot': lambda: two(lambda i: skull(i, N, 0, 1), lambda i: i.l(E[4], 15, 0, 9, 6).x(S[5], (8, 7)).l(R[4], 13, 0, 15, 2)),
    'piercing_tip': lambda: two(lambda i: plate(i, C, 1, 1), lambda i: i.l(E[4], 0, 14, 8, 6).p(S[5], 8, 3, 13, 1, 11, 6).p(S[4], 9, 4, 13, 1, 11, 6)),
    'crossbowman': lambda: one(crossbow),
    'ricochet': lambda: two(lambda i: brick(i, C, 0, 10, 15, 4), lambda i: i.l(G[4], 1, 1, 7, 8).l(G[5], 7, 8, 13, 2).p(S[4], 11, 1, 15, 0, 14, 4).x(F[5], (6, 9), (8, 9), (7, 7))),
    'cold_blood': lambda: two(lambda i: drop(i, R, -1, 0), lambda i: snow(i, I, 2, 2)),
    'one_arrow': lambda: two(lambda i: i.o(G[3], 1, 1, 14, 14), lambda i: arrow(i, G, V, 0, 0)),
    'shadow_shot': lambda: two(lambda i: moon(i, D, 0, 0), lambda i: arrow(i, T, D, 0, 1)),
    'arrow_storm': lambda: one(lambda i: [i.l(E[4], x, y, x - 3, y + 5).x(S[5], (x - 4, y + 6), (x - 4, y + 7)).x(R[4], (x, y), (x + 1, y)) for x, y in ((5, 0), (9, 2), (13, 0), (7, 7), (12, 7))]),
    # rogue
    'dash': lambda: two(lambda i: i.l(T[3], 0, 3, 6, 3).l(T[4], 0, 7, 4, 7).l(T[3], 0, 11, 5, 11).l(T[5], 1, 14, 6, 14), lambda i: person(i, T, 6, 1)),
    'wall_jump': lambda: two(lambda i: brick(i, C, 0, 0, 4, 15), lambda i: person(i, T, 8, 1), lambda i: i.l(T[5], 5, 13, 8, 11).l(T[4], 5, 10, 7, 9)),
    'two_blades': lambda: two(sword, lambda i: [i.x(S[4], (10 - k, 10 - k)).x(S[2], (9 - k, 10 - k)).x(S[5], (10 - k, 9 - k)) for k in range(8)] and i.l(T[3], 12, 8, 8, 12).l(T[1], 11, 12, 13, 14)),
    'momentum': lambda: two(lambda i: lines(i, T), lambda i: dagger(i, 2, 0, S, T)),
    'slippery': lambda: two(lambda i: i.p(W[3], 1, 12, 5, 9, 11, 10, 14, 12, 10, 14, 4, 14).l(W[5], 4, 11, 8, 11), lambda i: boot(i, T, 0, -2)),
    'swoop': lambda: one(lambda i: i.p(E[3], 0, 1, 6, 4, 8, 8, 9, 4, 15, 1, 13, 7, 10, 9, 10, 12, 8, 15, 6, 12, 6, 9, 2, 7).p(E[4], 0, 1, 6, 4, 7, 9, 2, 6).p(E[4], 15, 1, 9, 4, 9, 7, 13, 5).p(G[4], 7, 12, 9, 12, 8, 15).x(D[0], (7, 11), (9, 11)).l(N[5], 8, 6, 8, 9)),
    'cat_paws': lambda: two(lambda i: paw(i, T, 0, 0), lambda i: i.l(N[5], 0, 13, 3, 13).l(N[4], 12, 13, 15, 13)),
    'venom_lore': lambda: two(lambda i: bottle(i, P), lambda i: i.p(N[5], 7, 8, 8, 8, 10, 10, 9, 12, 6, 12, 5, 10).x(D[0], (6, 10), (9, 10))),
    'treasure_nose': lambda: two(lambda i: chest(i, E, 0, 1), lambda i: i.p(T[4], 1, 4, 4, 1, 10, 1, 13, 4, 10, 7, 4, 7).e(T[1], 5, 1, 9, 6).x(T[5], (6, 3))),
    'cutpurse': lambda: two(lambda i: i.e(E[2], 1, 4, 11, 14).e(E[3], 2, 4, 9, 12).l(G[3], 4, 4, 8, 4).e(P[3], 4, 7, 7, 11), lambda i: i.l(S[5], 15, 1, 9, 7).l(S[3], 15, 2, 10, 7).l(T[3], 7, 6, 10, 9)),
    'night_walker': lambda: two(lambda i: moon(i, G, 1, -1), lambda i: boot(i, D, 0, 3)),
    'assassin': lambda: two(lambda i: hood(i, D, R), lambda i: i.l(S[5], 14, 5, 8, 11).l(S[3], 14, 6, 9, 11).l(G[3], 6, 10, 9, 13).l(E[3], 6, 13, 4, 15)),
    'angel_face': lambda: two(lambda i: i.o(G[4], 4, 0, 11, 3), lambda i: i.e(V[4], 3, 4, 12, 13).x(D[1], (6, 8), (9, 8)).l(R[3], 6, 11, 9, 11).x(K[4], (5, 10), (10, 10)).l(V[5], 5, 5, 8, 5)),
    'smoke_escape': lambda: two(lambda i: i.e(C[4], 0, 6, 7, 13).e(C[5], 5, 2, 13, 10).e(C[3], 8, 7, 15, 14).e(C[4], 3, 9, 11, 15), lambda i: i.x(D[0], (6, 6), (7, 6), (10, 6), (11, 6), (7, 7), (10, 7)).l(D[0], 7, 10, 10, 10)),
    # charisma
    'free_gift': lambda: two(lambda i: coin(i, G, 0, 6, 4), lambda i: plus(i, P, 11, 5)),
    'wise_trader': lambda: two(lambda i: book(i, V), lambda i: coin(i, G, 7, 7, 3)),
    'endless_stock': lambda: one(lambda i: i.r(E[2], 1, 1, 14, 14).r(E[1], 2, 2, 13, 6).r(E[1], 2, 8, 13, 13).l(E[4], 1, 7, 14, 7).l(E[4], 1, 1, 14, 1).r(R[3], 3, 4, 4, 6).r(W[3], 6, 3, 8, 6).r(P[3], 10, 4, 12, 6).r(G[3], 3, 10, 6, 13).r(B[3], 8, 11, 9, 13).r(F[3], 11, 9, 12, 13)),
    'road_walker': lambda: two(lambda i: i.p(P[2], 0, 6, 15, 6, 15, 15, 0, 15).p(G[4], 7, 6, 9, 6, 13, 15, 3, 15).p(G[3], 8, 6, 9, 6, 13, 15, 8, 15), lambda i: i.e(F[4], 5, 0, 11, 6).e(F[5], 6, 1, 9, 4)),
    'among_people': lambda: two(lambda i: door(i, E, -3, 0), lambda i: person(i, W, 5, 4), lambda i: person(i, K, 9, 5)),
    'merchant_prince': lambda: two(lambda i: coin(i, G, 3, 6, 4), lambda i: small_crown(i, V, 4, 1, P)),
    'focus_fire': lambda: two(lambda i: i.o(R[3], 2, 2, 13, 13).o(R[4], 5, 5, 10, 10), lambda i: i.p(G[4], 0, 0, 6, 4, 4, 6).p(G[4], 15, 0, 9, 4, 11, 6).p(G[4], 0, 15, 4, 9, 6, 11).p(G[4], 15, 15, 9, 11, 11, 9)),
    'field_medic': lambda: two(lambda i: hand(i, V, -2, 1), lambda i: i.r(R[3], 9, 2, 14, 7).r(N[5], 11, 3, 12, 6).r(N[5], 10, 4, 13, 5)),
    'presence': lambda: two(lambda i: i.p(G[3], 7, 0, 9, 3, 13, 2, 12, 6, 15, 8, 12, 10, 13, 14, 9, 12, 7, 15, 6, 12, 2, 14, 3, 10, 0, 8, 3, 6, 2, 2, 6, 3), lambda i: person_big(i, V, 0, 0)),
    'good_friend': lambda: two(lambda i: person(i, W, 1, 4), lambda i: person(i, F, 8, 4), lambda i: i.rows(shades(R), 5, 0, '43 33', '45333', '33332', ' 332 ', '  2  ')),
    'band_heart': lambda: two(lambda i: i.l(E[3], 3, 0, 3, 15).p(R[2], 4, 1, 14, 2, 12, 6, 14, 10, 4, 9), lambda i: heart(i, V, 2, 1)),
    'protector': lambda: two(lambda i: shield(i, V, G), lambda i: i.r(R[3], 6, 4, 8, 10).r(R[3], 4, 6, 10, 8).x(R[5], (6, 4), (4, 6))),
    'kind_magic': lambda: two(lambda i: hand(i, V, 0, 3), lambda i: star(i, B, 7, 4, 4)),
    'living_legend': lambda: two(lambda i: i.a(G[3], 0, 0, 15, 15, 100, 260).a(G[3], 0, 0, 15, 15, 280, 80).x(G[4], (1, 4), (0, 7), (1, 10), (3, 13), (14, 4), (15, 7), (14, 10), (12, 13)), lambda i: person_big(i, G, 0, 0), lambda i: i.rows(shades(R), 5, 8, '43 33', '45333', '33332', ' 332 ', '  2  ')),
}
ICONS.update(WAYS)

BRANCH = {'mage': lambda: one(star, B, 7, 7, 6), 'warrior': lambda: one(sword), 'smith': lambda: one(anvil), 'miner': lambda: one(pick), 'cook': lambda: one(oven), 'tamer': lambda: one(head, K), 'archer': lambda: one(bow),
          'rogue': lambda: one(dagger, 1, 0, S, T), 'charisma': lambda: one(crown, V)}


# ---------------------------------------------------------------- big pieces

def grid(n, m=None):
    y, x = np.mgrid[0:n, 0:m or n] + 0.5
    return x, y

def tint(value, colors):
    """0..1 through a list of colours."""
    v = np.clip(value, 0, 1) * (len(colors) - 1); k = np.minimum(v.astype(int), len(colors) - 2); c = np.array(colors, float)
    return c[k] + (c[k + 1] - c[k]) * (v - k)[..., None]

def noise(seed, h, w, s):
    n = ndi.gaussian_filter(np.random.default_rng(seed).random((h, w)), s, mode='wrap'); return (n - n.min()) / np.ptp(n)

def rgba(rgb, alpha): return np.dstack([rgb, np.clip(alpha, 0, 1) * 255])


def sky():
    n = 256
    cloud = noise(5, n, n, 26) * 0.6 + noise(6, n, n, 11) * 0.28 + noise(7, n, n, 4) * 0.12
    other = noise(8, n, n, 30) * 0.7 + noise(9, n, n, 9) * 0.3
    # painted: few tones, with a little dither between them
    dither = (np.indices((n, n)).sum(0) % 2) * 0.03
    v = np.floor((cloud + dither) * 9) / 9
    rgb = tint(v, [(9, 7, 18), (15, 11, 30), (24, 17, 46), (37, 25, 66), (52, 34, 84)])
    glow = np.clip((np.floor((other + dither) * 9) / 9 - 0.6) * 1.7, 0, 1)[..., None]
    rgb = rgb * (1 - glow * 0.4) + np.array([24, 52, 84]) * glow * 0.4
    q = np.random.default_rng(12)
    for k in range(230):
        x, y = q.integers(0, n, 2); b = q.random() ** 2.5
        c = np.array([(255, 236, 200), (200, 220, 255), (232, 208, 255)][q.integers(3)], float)
        rgb[y, x] += (c - rgb[y, x]) * (0.25 + 0.7 * b)
        if b > 0.55:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)): rgb[(y + dy) % n, (x + dx) % n] += (c - rgb[(y + dy) % n, (x + dx) % n]) * 0.4 * b
        if b > 0.9:
            for dx, dy in ((2, 0), (-2, 0), (0, 2), (0, -2)): rgb[(y + dy) % n, (x + dx) % n] += (c - rgb[(y + dy) % n, (x + dx) % n]) * 0.25
    save(rgba(rgb, np.ones((n, n))), 'gui/sky.png')


def ring():
    """The great wheel behind the tree: runes, spikes and two dragons that bite each other's tail."""
    n = 512; k = 2; img = Image.new('L', (n * k, n * k)); d = ImageDraw.Draw(img); c = n * k / 2
    def circle(r, w, v=255): d.ellipse((c - r * k, c - r * k, c + r * k, c + r * k), outline=v, width=w * k)
    at = lambda a, r: (c + math.cos(a) * r * k, c + math.sin(a) * r * k)
    for r, w in ((250, 2), (240, 1), (206, 1), (200, 2), (96, 1), (90, 1)): circle(r, w)
    for t in range(48):
        a = t * TAU / 48; d.line([*at(a, 240), *at(a, 246 if t % 6 else 234)], fill=255, width=k)
    q = np.random.default_rng(4)
    for t in range(40):  # runes
        a = (t + 0.5) * TAU / 40; u = np.array([math.cos(a), math.sin(a)]); s = np.array([-u[1], u[0]]); pts = [(-3, -6), (3, -6), (-3, 0), (3, 0), (-3, 6), (3, 6), (0, -3), (0, 3)]
        for _ in range(4):
            p, r = (pts[j] for j in q.choice(8, 2, replace=False)); f = lambda e: tuple(np.array([c, c]) + (u * (223 + e[1]) + s * e[0] * 1.2) * k)
            d.line([*f(p), *f(r)], fill=255, width=2 * k)
    for t in range(9):  # rays between the paths
        a = (t + 0.5) * TAU / 9
        d.polygon([at(a - 0.035, 98), at(a, 196), at(a + 0.035, 98)], outline=170)
        d.polygon([at(a - 0.05, 200), at(a, 178), at(a + 0.05, 200), at(a, 208)], fill=230)
    for half in (0, math.pi):  # dragons, along the circle
        body = [(half + s * 2.75, 148 + 9 * math.sin(s * 5)) for s in np.linspace(0.02, 1, 90)]
        for j, (a, r) in enumerate(body):
            w = 1.5 + 9 * math.sin(math.pi * min(1, j / 90 * 0.62 + 0.03)); x, y = at(a, r); d.ellipse((x - w * k, y - w * k, x + w * k, y + w * k), fill=200)
            if j % 5 == 0 and 8 < j < 86: d.polygon([at(a - 0.02, r + w), at(a + 0.028, r + w), at(a - 0.03, r + w + 9)], fill=255)
        a, r = body[-1]
        f = lambda da, dr: at(a + da, r + dr)
        d.polygon([f(-0.05, -11), f(-0.05, 11), f(0.06, 14), f(0.13, 6), f(0.27, 5), f(0.29, -1), f(0.15, -4), f(0.25, -9), f(0.12, -12)], fill=235)
        for dr in (13, 7): d.polygon([f(0.0, dr), f(0.05, dr), f(-0.17, dr + 14)], fill=255)
        d.ellipse((*(np.array(f(0.09, 6)) - 3 * k), *(np.array(f(0.09, 6)) + 3 * k)), fill=0)
        for base in (0.38, 0.62):  # legs and wing
            a, r = body[int(90 * base)]; d.polygon([f(-0.05, -8), f(0.05, -8), f(0.07, -24), f(0.03, -20), f(0.0, -27), f(-0.01, -19)], fill=220)
        a, r = body[42]; d.polygon([f(-0.06, 8), f(0.1, 8), f(-0.1, 44), f(-0.16, 28), f(-0.27, 38), f(-0.24, 20), f(-0.36, 18)], outline=255, fill=120)
    a = np.array(img.resize((n, n), Image.LANCZOS)).astype(float) / 255
    save(rgba(np.ones((n, n, 3)) * (196, 172, 255), a * 0.62), 'gui/ring.png')


def metal(shape, r, thick, colors, light=-2.3):
    """A band of metal that follows a distance field, lit from above."""
    d = shape - r; band = np.abs(d) < thick / 2
    gy, gx = np.gradient(ndi.gaussian_filter(np.clip(d, -thick, thick), 0.6)); g = np.hypot(gx, gy) + 1e-6
    side = np.where(d < 0, -1, 1) * np.abs(d) / (thick / 2)
    lit = 0.5 + 0.5 * (gx / g * math.cos(light) + gy / g * math.sin(light)) * side * 0.95
    return band, tint(np.floor(lit * 6) / 6, colors)


LOOKS = {'locked': (D[1:5] + [C[3]], (22, 18, 32), None), 'reached': (S[0:5], (30, 26, 48), None), 'ready': (S[1:6], (44, 36, 72), (220, 214, 255)), 'learnt': (G[0:6], (70, 40, 26), (255, 214, 110))}

def frame(size, spikes, look):
    metalic, inside, shine = LOOKS[look]; big = size
    x, y = grid(big); c = big / 2; dx, dy = x - c, y - c; dist = np.hypot(dx, dy); a = np.arctan2(dy, dx)
    r = 10.5 if size == 32 else 16
    img = np.zeros((big, big, 4))
    if spikes:  # eight claws around the last skills, and horns above
        petal = r + 2 + 5.6 * np.abs(np.cos(a * 4)) ** 4
        on = dist < petal; img[on] = (*metalic[2], 255); edge = on & ~ndi.binary_erosion(on); img[edge] = (*metalic[0], 255)
        light = on & ~edge & (dx + dy < 0); img[light] = (*metalic[3], 255)
    disc = dist < r + 0.4
    img[disc] = (*inside, 255)
    depth = np.clip(1 - dist / r, 0, 1); img[disc, :3] += (np.floor(depth * 4) / 4 * 16)[disc][:, None] * (1, 0.9, 1.3)
    band, col = metal(dist, r, 3.6 if size == 32 else 4.6, metalic)
    img[band] = np.dstack([col, np.full((big, big), 255)])[band]
    outer = (dist < r + (2.6 if size == 32 else 3.2)) & ~(img[..., 3] > 0); img[outer] = (14, 9, 20, 255)
    inner = np.abs(dist - (r - (2.2 if size == 32 else 2.8))) < 0.5; img[inner] = (14, 9, 20, 255)
    if not spikes:  # four rivets
        for k in range(4):
            t = TAU / 8 + k * TAU / 4; on = np.hypot(dx - math.cos(t) * r, dy - math.sin(t) * r) < 1.8; img[on] = (*metalic[-1], 255)
    if shine:
        top = band & (np.abs(a + 2.2) < 0.28); img[top] = (*shine, 255)
    save(img, f"gui/{'capstone' if spikes else 'node'}_{look}.png")


def dragon_eye(n, r, horn=True):
    """The emblem: a dragon's eye in a golden ring."""
    x, y = grid(n); c = n / 2; dx, dy = x - c, y - c; dist = np.hypot(dx, dy); a = np.arctan2(dy, dx)
    img = np.zeros((n, n, 4))
    petal = r + r * 0.22 * np.abs(np.cos(a * 4)) ** 7
    on = dist < petal; img[on] = (*G[2], 255); img[on & (dx + dy < 0)] = (*G[3], 255); img[on & ~ndi.binary_erosion(on, iterations=max(1, n // 40))] = (*G[0], 255)
    band, col = metal(dist, r * 0.84, r * 0.26, G); img[band] = np.dstack([col, np.full((n, n), 255)])[band]
    hole = dist < r * 0.71; img[hole] = (18, 11, 26, 255)
    ey = np.abs(dy) / (r * 0.52); lid = ey < np.sqrt(np.clip(1 - (np.abs(dx) / (r * 0.7)) ** 1.6, 0, 1)); lid &= hole
    iris = np.clip(dist / (r * 0.6), 0, 1); flame = tint(np.floor((1 - iris + 0.13 * np.sin(a * 11)) * 6) / 6, F[1:])
    img[lid] = np.dstack([flame, np.full((n, n), 255)])[lid]
    slit = lid & (np.abs(dx) < r * 0.13 * np.clip(1 - np.abs(dy) / (r * 0.5), 0, 1) + n / 90); img[slit] = (14, 6, 12, 255)
    spark = np.hypot(dx + r * 0.22, dy + r * 0.2) < r * 0.1; img[spark & lid] = (255, 250, 220, 255)
    return img


def pieces():
    x, y = grid(64); r = np.hypot(x - 32, y - 32) / 32
    save(rgba(np.full((64, 64, 3), 255.0), np.clip(1 - r, 0, 1) ** 1.9), 'gui/glow.png')
    x, y = grid(96); dx, dy = x - 48, y - 48; r = np.hypot(dx, dy) / 48; a = np.arctan2(dy, dx)
    save(rgba(np.full((96, 96, 3), 255.0), np.exp(-((r - 0.72) / 0.05) ** 2) + np.clip(1 - np.abs(r - 0.78) / 0.2, 0, 1) * np.abs(np.cos(a * 6)) ** 14 * 0.9), 'gui/burst.png')
    # ranks: a golden gem, and the empty place of one
    gems = Image.new('RGBA', (32, 16))
    for k, (rim, dark, mid, light, spark) in enumerate(((G[0], G[2], G[3], G[4], (255, 255, 240)), (D[0], (30, 24, 40), (52, 44, 68), (70, 60, 90), (84, 74, 106)))):
        q = ImageDraw.Draw(gems); x0 = k * 16
        for r, c in ((7, (10, 6, 16)), (6, rim), (5, dark), (4, mid)): q.polygon(((x0 + 7.5, 7.5 - r), (x0 + 7.5 + r, 7.5), (x0 + 7.5, 7.5 + r), (x0 + 7.5 - r, 7.5)), fill=(*c, 255))
        q.polygon(((x0 + 7, 3), (x0 + 7, 7), (x0 + 3, 7)), fill=(*light, 255)); q.point((x0 + 6, 5), fill=(*spark, 255)); q.point((x0 + 5, 6), fill=(*spark, 255))
    save(gems, 'gui/pip.png')
    # links: learnt, open and closed, 32x8 each
    link = np.zeros((24, 32, 4)); link[..., :3] = 255
    for row, (core, side) in enumerate(((255, 150), (190, 60), (150, 0))):
        o = row * 8; link[o + 3:o + 5, :, 3] = core; link[o + 2, :, 3] = link[o + 5, :, 3] = side
    link[0:8, :, :3] *= 0.86; link[2:6, 4:12, :3] = 255; link[1, 6:10, 3] = link[6, 6:10, 3] = 170
    link[11:13, 0:32, 3] = 120; link[10:14, 4:10, 3] = 255
    link[18:22, :, 3] = 0; link[19:21, :, 3] = 150; link[19:21, 0:6, 3] = link[19:21, 16:22, 3] = 235
    save(link, 'gui/link.png')
    save(dragon_eye(76, 32), 'gui/hub.png'); save(dragon_eye(32, 13), 'gui/emblem.png')
    # panel: leather with a golden edge, corners with a rivet
    n = 48; x, y = grid(n); d = np.minimum(np.minimum(x, n - x), np.minimum(y, n - y)); p = np.zeros((n, n, 4)); p[..., 3] = 238
    p[..., :3] = tint(np.floor((noise(21, n, n, 1.1) * 0.5 + 0.2) * 5) / 5, [(20, 14, 30), (32, 23, 46), (44, 32, 60)])
    lit = (x + y) < n
    for lo, hi, col, dark in ((0, 1, (12, 8, 16), (12, 8, 16)), (1, 2, G[3], G[1]), (2, 3, G[2], G[1]), (3, 4, (12, 8, 16), (12, 8, 16))):
        on = (d > lo) & (d < hi); p[on & lit] = (*col, 255); p[on & ~lit] = (*dark, 255)
    for cx in (4, n - 5):
        for cy in (4, n - 5):
            for i in range(-3, 4):
                for j in range(-3, 4):
                    h = math.hypot(i, j)
                    if h < 3.6 and 0 <= cx + i < n and 0 <= cy + j < n: p[cy + j, cx + i] = (12, 8, 16, 255) if h > 2.6 else (*(G[4] if i + j < -1 else G[3] if i + j < 2 else G[1]), 255)
    save(p, 'gui/panel.png')
    # bar 32x7 and its flowing fill 64x3
    b = np.zeros((7, 32, 4)); b[0:7, 1:31] = b[1:6, 0:32] = (*D[0], 255); b[1, 1:31] = (*G[3], 255); b[5, 1:31] = (*G[1], 255); b[2:5, 1] = b[2:5, 30] = (*G[2], 255); b[2:5, 2:30] = (26, 18, 36, 255); b[2, 2:30] = (16, 10, 22, 255)
    save(b, 'gui/bar.png')
    u = np.arange(64) / 63; f = np.zeros((3, 64, 4)); f[..., 3] = 255
    for j, k in enumerate((1.12, 0.92, 0.7)): f[j, :, :3] = tint(u, [B[2], K[2], F[3], G[4]]) * k
    save(f, 'gui/bar_fill.png')


def effect():
    # 18x18 for the status effect
    for icon, name in (('dragon_chef', 'dragon_banquet'), ('wild_hunt', 'wild_hunt')): img = Image.new('RGBA', (18, 18)); img.alpha_composite(ICONS[icon](), (1, 1)); save(img, f'mob_effect/{name}.png')


def main():
    icons = {k: f() for k, f in ICONS.items()}
    for k, img in icons.items(): save(img, f'gui/skill/{k}.png')
    for k, f in BRANCH.items(): save(f(), f'gui/branch_{k}.png')
    sky(); ring(); pieces(); effect()
    for look in LOOKS: frame(32, False, look); frame(48, True, look)
    if len(sys.argv) > 1:
        sheet = Image.new('RGBA', (16 * 5 * 10 + 60, 26 * 90), (44, 36, 60, 255))
        for n, img in enumerate([*icons.values(), *(f() for f in BRANCH.values())]): sheet.alpha_composite(img.resize((72, 72), 0), (n % 10 * 84 + 6, n // 10 * 88 + 6))
        sheet.save(sys.argv[1])


main()
