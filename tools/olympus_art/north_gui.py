"""The open book of the Edda and the frame of the bars of the gods of the North: the places of gui.py, bound in seal skin and mounted in silver."""
import sys
import gui
from gui import *

SV = ramp('2c343c 56626d 8a98a4 bccad4 e4edf2 ffffff')
gui.COVER = ramp('0c1218 18222c 263440 364957 4c6373 6c8596'); gui.PAPER = ramp('6e6250 9c8f78 c4b8a0 ddd3be ebe3d2 f6f1e6'); gui.G = SV


def lozenges(a, x, y, n, step, hi, lo):
    for k in range(n):
        for q, r in enumerate(('..#..', '.#.#.', '#.o.#', '.#.#.', '..#..')):
            for i, ch in enumerate(r):
                if ch != '.': a[y + q, x + k * step + i] = (*(hi if ch == '#' else lo), 255)


def edda():
    a = gui.book(); W, H = 400, 236
    # a thread through the middle of the line
    a[240:249, 56:112] = 0; lozenges(a, 62, 242, 7, 6, hexc('6c7f8c'), hexc('b8402c')); a[244, 0:60, :3] = hexc('7f919d'); a[245, 0:60, :3] = hexc('c8d4dc'); a[244, 106:164, :3] = hexc('7f919d'); a[245, 106:164, :3] = hexc('c8d4dc')
    # the medal of whom one has beaten: a disc of silver with a raised rim
    a[148:186, 436:474] = 0; j, i = np.mgrid[0:34, 0:34] - 16.5; d = np.hypot(i, j); m = d < 15; v = np.where(d > 11.6, 0.62 + 0.24 * (np.abs(d - 13.2) < 0.7) - 0.22 * (np.abs(d - 11.9) < 0.5) - 0.016 * (i + j), 0.34 + 0.013 * (i + j)); put(a, 438, 150, shade(SV, v), m); ring = nd.binary_dilation(m) & ~m; a[150:184, 438:472][ring] = (*hexc('10181e'), 255)
    # the floor under the image: three still rings of water
    j, i = np.mgrid[0:24, 0:100]; d = np.hypot((i - 49.5) / 50, (j - 11.5) / 12); t = a[188:212, 402:502]; t[..., :3] = (214, 232, 246); t[..., 3] = np.where(d < 1, np.clip(np.clip(1 - d, 0, 1) ** 0.7 * 90 + sum(g * (np.abs(d - r) < 0.03) for r, g in ((0.94, 110), (0.74, 70), (0.52, 45))), 0, 210), 0); return a


TREE = ['..###..', '.#####.', '#######', '.#####.', '...#...', '...#...', '..###..']
RAVEN = ['..##...', '.#o##..', '######.', '..####.', '..#####', '...##.#', '...#.#.']


def bar():
    a = gui.bar(); a[56:78] = 0; H, W, y = 22, 220, 56; jj, ii = np.mgrid[0:H, 0:W]; f = np.zeros((H, W), bool); f[5:8, 13:207] = f[14:17, 13:207] = True; f[5:17, 13:16] = f[5:17, 204:207] = True; f[8:14, 16:204] = False
    v = np.where(np.isin(jj, (5, 14)), 0.82, np.where(np.isin(jj, (7, 16)), 0.24, 0.5)); put(a, 0, y, shade(SV, v), f)
    # a cord runs along it
    for x in range(18, 203, 3): a[y + 6, x, :3] = hexc('2c3842'); a[y + 15, x + 1, :3] = hexc('2c3842')
    for x in (62, 109, 156):
        for q, r in enumerate(('..#..', '.#o#.', '..#..')):
            for k, ch in enumerate(r):
                if ch != '.': a[y + 14 + q, x - 2 + k] = (*hexc('f2f8fc' if ch == '#' else 'd8902c'), 255)
    for pic, cx in ((RAVEN, 13), (TREE, 206)):
        e = np.hypot(ii - cx, jj - 10.5); lx = ii - cx + jj - 10.5; v = np.where(e < 5.8, 0.10 + 0.016 * lx, 0.56 - 0.03 * lx - 0.28 * (np.abs(e - 6.3) < 0.6)); put(a, 0, y, shade(SV, v), e < 8.6); t = a[y:y + H, :W]; core = e < 5.8; t[core, :3] = shade(ramp('121a24 1c2836 2a3a4c 3c5066'), 0.4 + 0.05 * lx)[core]
        for q, r in enumerate(pic):
            for k, ch in enumerate(r):
                if ch != '.': a[y + 7 + q, cx - 3 + k] = (*hexc('eaf2f8' if ch == '#' else 'e8a83c'), 255)
    on = a[y:y + H, :W, 3] > 0; ring = nd.binary_dilation(on) & ~on; ring[8:14, 16:204] = False; a[y:y + H, :W][ring] = (*hexc('0e151b'), 255); return a


if __name__ == '__main__':
    b = save('edda', edda()); h = save('north_bar', bar())
    if len(sys.argv) > 1: S = Image.new('RGB', (1040, 920), (84, 100, 120)); q = b.resize((1024, 512), 0); S.paste(q, (4, 4), q); q = h.resize((768, 384), 0); S.paste(q, (4, 524), q); S.save(sys.argv[1])
