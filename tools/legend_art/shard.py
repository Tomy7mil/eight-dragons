"""A crystal of the eclipse: a splinter of night that floats over the floor, with smaller ones around it."""
from sculpt import *

VOID = ramp('12041f 34106a 7a2ce0 c67cff f6e2ff'); ROCK = ramp('0a0810 1a1626 2e2840 4a4262 6e6690')


def shard():
    r = Fine('shard', 3); core = ember(VOID, scale=3, base=0.55, much=0.6); rock = hide(ROCK, 3, 2.6)
    r.bone('root', None, (0, 0, 0)); r.c('root', rock, (0, 1, 0), (12, 2, 12)); r.c('root', rock, (0, 2.6, 0), (8, 1.6, 8))
    r.bone('body', 'root', (0, 20, 0)); r.tilt('body', core, (0, 20, 0), (0, 45, 0), (-4, -7, -4), (8, 16, 8)); r.tilt('body', core, (0, 28.5, 0), (0, 0, 0), (-2.6, 0, -2.6), (5.2, 6, 5.2)); r.tilt('body', core, (0, 13.4, 0), (0, 0, 0), (-2.6, -5, -2.6), (5.2, 5.4, 5.2)); r.c('body', core, (0, 36, 0), (2.4, 4, 2.4)); r.c('body', core, (0, 7, 0), (2.2, 3, 2.2))
    r.bone('ring', 'root', (0, 20, 0))
    for i in range(6):
        a = math.tau * i / 6; r.tilt('ring', core if i % 2 else rock, (math.cos(a) * 11, 20 + 2 * (i % 3 - 1), math.sin(a) * 11), (18 * (i % 2), -math.degrees(a), 24), (-1.2, -3, -1.2), (2.4, 6, 2.4))
    r.anim('idle', 160, {'ring': [(0, (0, 0, 0), 'l'), (160, (0, 360, 0), 'l')], 'body.p': '0 0,0,0 s/40 0,1.6,0 s/80 0,0,0 s/120 0,1.6,0 s/160 0,0,0 s'}, loop=True)
    return r


if __name__ == '__main__': r = shard(); r.save(); print(r.tex, len(r.boxes))
