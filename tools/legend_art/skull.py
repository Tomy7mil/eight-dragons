"""What the wither spits: a small burnt skull with horns, and the light of a soul in its eyes."""
from wither import *


def skull():
    r = Fine('wither_skull', 4)
    def horn(lo, L): return spike(HORN, SOUL[1:], axis=2, lo=lo, length=L, glow=0.85, rings=1.1)
    r.bone('root', None, (0, 0, 0)); face(r, 'root', (0, 0, 0), 4)
    for s in (1, -1): r.horn('root', horn(0, 6), (s * 3.4, 2.6, 0.6), [(28, s * 30, 0), (18, s * -16, 0), (14, s * -10, 0)], [3, 2.8, 2.6], [1.6, 1.2, 0.8], f'horn{s}')
    r.c('root', ember(SOUL, scale=1.4, base=0.62, much=0.6), (0, 0.4, 3.4), (4, 3, 2.4))
    return r


if __name__ == '__main__': r = skull(); r.save(); print(r.tex, len(r.boxes)); r._k = r.fine; r.render(34, 14, (420, 420), zoom=16, center=(0, 0, 0)).save('work/v24/skull.png')
