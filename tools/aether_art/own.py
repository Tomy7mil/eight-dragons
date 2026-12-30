"""The few pictures of the Aether that have no twin in the Nether: the tablet that tells how to call the Solstice, sparks in the air, the sign on the map. python3 own.py [sheet.png]"""
import sys
from px import *

ROOT = Path(__file__).resolve().parents[2]
TABLET = '''
................
..0000000000000.
..0344444444430.
..0444444444420.
..0444a4a4a4420.
..0444444444420.
..0444bbbbb4420.
..044444b444420.
..0444444444420.
..0444444444420.
..0411441144120.
..0444444444420.
..0411141111420.
..0332222222210.
..0000000000000.
................'''

def particles():
    y, x = np.mgrid[0:8, 0:8]; d = np.hypot(x - 3.5, y - 3.5)
    for k in range(3):
        a = np.zeros((8, 8, 4)); a[..., :3] = 255; a[..., 3] = np.clip(1.15 - d / (2.2 + 0.5 * k), 0, 1) ** 1.5 * 255; save(a, f'particle/mote_{k}')
    for k, rows in enumerate((['........', '...#....', '.#.#.#..', '..###...', '.#####..', '..###...', '.#.#.#..', '...#....'], ['........', '........', '...#....', '..#.#...', '.#.#.#..', '..#.#...', '...#....', '........'], ['........', '........', '...#....', '..###...', '...#....', '........', '........', '........'])): a = np.zeros((8, 8, 4)); on = np.array([[c == '#' for c in r] for r in rows]); a[on] = (255, 255, 255, 255); save(a, f'particle/flake_{k}')
    Y, X = np.mgrid[0:32, 0:32]
    for k in range(3): n = soft(300 + k, 4, 32); r = np.hypot(X - 15.5, Y - 15.5) / 15; a = np.zeros((32, 32, 4)); a[..., :3] = 255; a[..., 3] = np.round(np.clip((1 - r ** 1.6) * (0.55 + 0.3 * n), 0, 1) * 9) / 9 * 120; save(a, f'particle/mist_{k}')
    for k, (h, w) in enumerate(((6, 3), (5, 3), (4, 2), (2, 2))):
        a = np.zeros((8, 8, 4))
        for j in range(h): q = max(1, round(w * (1 - (j / h) ** 1.6 * 0.7))); a[7 - j, 4 - (q + 1) // 2:4 - (q + 1) // 2 + q] = (*WHITEF[min(3, 3 - j * 3 // h)], 255)
        save(a, f'particle/white_flame_{k}')


def palettes():
    """eight colours from light to dark for the trims of armour"""
    for n, c in {'aetherite': 'a9bbe0 7a90c2 5f73aa 4e6096 394374 2b2c55 211d3c 120f20', 'aetherite_darker': '4e6096 435186 394374 31355f 2b2c55 252346 1c1833 100d1c', 'sky_basalt': '6c6c78 55555f 42424c 36363f 2d2d35 22222a 1b1b21 0e0e12'}.items():
        f = OUT / f'palettes/trim/{n}.png'; f.parent.mkdir(parents=True, exist_ok=True); Image.fromarray(np.array([[[int(h[i:i + 2], 16) for i in (0, 2, 4)] + [255] for h in c.split()]], np.uint8), 'RGBA').save(f, optimize=True)


def run(args):
    palettes()
    save(art(TABLET, {**{str(i): tuple(c) for i, c in enumerate(BRICK[:5])}, 'a': '7a48cc', 'b': '1d2f6a'}), 'item/solstice_tablet'); particles(); print(len(SHEET), 'pictures')
    if len(args) > 1: sheet(args[1])


if __name__ == '__main__': run(sys.argv)
