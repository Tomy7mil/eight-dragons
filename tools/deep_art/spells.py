"""The pictures of the two spells that are only found in the Echo, in the hand of those of Dragon Grimoires: python3 spells.py"""
import math, sys
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools/magic_art'))
import generate as g
g.OUT = ROOT / 'deep/src/main/resources/assets/dragon_grimoires/textures'
arc = lambda x, y, r, a, b, n=24: [(x + r * math.cos(a + (b - a) * i / n), y + r * math.sin(a + (b - a) * i / n)) for i in range(n + 1)]
DEEP = g.ramp('04202c 0a4858 1488a0 40d8d0 b0fff0 ffffff')


def main():
    # an open mouth, and the rings that come out of it
    g.icon('deep_cry', 'arcane', [dict(lines=[(arc(6, 16, r, -0.75, 0.75), w) for r, w in ((13, 2.2), (18.5, 2.6), (24, 3))], ramp=DEEP), dict(polys=[[(1, 5), (9, 7), (13, 12), (6, 14.4), (6, 17.6), (13, 20), (9, 25), (1, 27)]]), dict(polys=[[(8, 8), (10.6, 10.4), (8.6, 14)], [(8, 24), (10.6, 21.6), (8.6, 18)]], ramp=g.BONE)])
    # a bell under glass, that does not ring
    g.icon('silence', 'arcane', [dict(lines=[(arc(16, 18, 13, math.pi, 2 * math.pi), 2), ([(3, 18), (3, 27)], 2), ([(29, 18), (29, 27)], 2), ([(2, 28), (30, 28)], 2.6)], ramp=DEEP), dict(polys=[[(13, 11), (19, 11), (20.6, 18), (23.6, 23), (8.4, 23), (11.4, 18)]], dots=[(16, 10.4, 2)], ramp=g.GOLD), dict(dots=[(16, 24.8, 1.9)], lines=[([(8, 9), (24, 26)], 1.6)])])


if __name__ == '__main__': main()
