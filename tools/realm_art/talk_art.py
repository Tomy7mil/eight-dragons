"""The pictures of the groups in the window of a talk (people/client/TalkScreen): plain white shapes, coloured by the game: python3 talk_art.py [contact sheet]"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image

H = Path(__file__).resolve()
sys.path.insert(0, str(H.parents[1] / 'hero_art'))
import windows
from windows import Sheet

OUT = H.parents[2] / 'realms/src/main/resources/assets/dragon_realms/textures/gui/talk'
OUT.mkdir(parents=True, exist_ok=True)
W, SOFT = np.array((255, 255, 255.)), np.array((255, 255, 255.))
made = {}


def sheet():
    s = Sheet(14, 14)
    return s


def disc(s, x, y, r, a=1.): s.put(np.clip((r - np.hypot(s.x - x, s.y - y)) * windows.K + .5, 0, 1), W, a)
def ring(s, x, y, r, t=1.2, a=1.): s.put(np.clip((t / 2 - np.abs(np.hypot(s.x - x, s.y - y) - r)) * windows.K + .5, 0, 1), W, a)
def path(s, points, t=1.2, close=False, a=1.):
    for p, q in zip(points, points[1:] + (points[:1] if close else [])): s.line(*p, *q, W, t, a)
def hole(s, mask): s.a *= 1 - np.clip(np.asarray(mask, float), 0, 1)
def save(s, name):
    im = Image.fromarray(np.dstack([s.rgb, s.a * 255]).clip(0, 255).astype('uint8'), 'RGBA'); im.save(OUT / f'{name}.png'); made[name] = im


windows.K = 4
# two who speak: a bubble with three dots
s = sheet(); box = [(1.6, 2.2), (12.4, 2.2), (12.4, 9.4), (7, 9.4), (4, 12.4), (4, 9.4), (1.6, 9.4)]; s.shape(box, W, .4); path(s, box, 1.2, True)
for x in (4.4, 7, 9.6): disc(s, x, 5.8, .85)
save(s, 'talk')
# scales
s = sheet(); s.line(7, 1.6, 7, 11.8, W, 1.2); s.line(4, 12.2, 10, 12.2, W, 1.3); s.line(2.2, 3.6, 11.8, 3.6, W, 1.2)
for x in (2.9, 11.1):
    path(s, [(x - 1.9, 8.2), (x, 3.8), (x + 1.9, 8.2)], .8); s.put((np.hypot(s.x - x, s.y - 8) < 2.1) & (s.y > 8), W)
save(s, 'trade')
# a banner on its pole
s = sheet(); s.line(3, 1.4, 3, 12.8, W, 1.3); s.shape([(3.6, 2.2), (12, 2.2), (9.8, 5.2), (12, 8.2), (3.6, 8.2)], W); save(s, 'orders')
# a flame over a candle
s = sheet(); s.shape([(5, 7.4), (9, 7.4), (9, 12.6), (5, 12.6)], W, .75); s.shape([(7, .8), (8.8, 3.6), (8.5, 5.4), (7, 6.4), (5.5, 5.4), (5.2, 3.6)], W); s.line(3.2, 12.6, 10.8, 12.6, W, 1.2); save(s, 'temple')
# a sheet with a list
s = sheet(); box = [(3, 1.6), (9, 1.6), (11.4, 4), (11.4, 12.4), (3, 12.4)]; s.shape(box, W, .35); path(s, box, 1.2, True)
for y in (5.4, 7.6, 9.8): s.line(6.4, y, 9.6, y, W, .9); disc(s, 4.9, y, .65)
save(s, 'help')
# a present with a bow
s = sheet(); s.shape([(2.2, 6.6), (11.8, 6.6), (11.8, 12.6), (2.2, 12.6)], W, .55); s.shape([(1.5, 4.2), (12.5, 4.2), (12.5, 6.6), (1.5, 6.6)], W); s.shape([(6.3, 4.2), (7.7, 4.2), (7.7, 12.6), (6.3, 12.6)], W); ring(s, 5.2, 2.6, 1.3, .9); ring(s, 8.8, 2.6, 1.3, .9); save(s, 'give')
# two hearts, one behind the other
def shape(u, v): return np.clip((1 - (u * u + (v + np.sqrt(np.abs(u)) * .66 - .28) ** 2 * 1.2)) * 4, 0, 1)
def heart(s, x, y, k, a):
    u, v = (s.x - x) / k, (s.y - y) / k
    s.put(shape(u, v), W, a)
s = sheet(); heart(s, 9.4, 5.6, 3.5, .5); hole(s, shape((s.x - 5.6) / 4.9, (s.y - 8.2) / 4.9)); heart(s, 5.6, 8.2, 4, 1); save(s, 'us')
# an open book
s = sheet(); s.shape([(1.4, 3.2), (6.6, 4.2), (6.6, 12), (1.4, 11)], W, .45); s.shape([(12.6, 3.2), (7.4, 4.2), (7.4, 12), (12.6, 11)], W, .45); path(s, [(7, 4.2), (4.4, 3), (1.4, 3), (1.4, 11), (4.4, 11), (7, 12.2), (9.6, 11), (12.6, 11), (12.6, 3), (9.6, 3)], 1.1, True); s.line(7, 4.2, 7, 12, W, 1); save(s, 'learn')
# three dots
s = sheet()
for x in (2.8, 7, 11.2): disc(s, x, 7, 1.45)
save(s, 'more')
if len(sys.argv) > 1:
    im = Image.new('RGB', (len(made) * 70, 140), (22, 17, 15))
    for i, (n, p) in enumerate(made.items()): im.paste((232, 200, 120), (i * 70 + 7, 7), p.split()[3]); q = p.resize((28, 28), Image.LANCZOS); im.paste((232, 200, 120), (i * 70 + 21, 90), q.split()[3])
    im.save(sys.argv[1])
print(len(made), 'pictures')
