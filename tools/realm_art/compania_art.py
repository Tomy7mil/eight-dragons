"""Signs of the outings with travellers: medals over what one can lend a hand with, and the soft frame around it. python3 compania_art.py"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image

H = Path(__file__).resolve().parent
sys.path.insert(0, str(H.parent / 'hero_art'))
from relief import *            # noqa
from relief import medal        # noqa
from glyphs_more import *       # noqa
import relief

OUT = H.parent.parent / 'realms/src/main/resources/assets/dragon_realms/textures/gui/roam'
OUT.mkdir(parents=True, exist_ok=True)
G = next(v for v in vars(relief).values() if isinstance(v, type) and hasattr(v, 'poly') and hasattr(v, 'disc'))


def g(): return G()


def leaf(a):
    return a.poly((0, -.95), (.5, -.35), (.52, .2), (0, .62), (-.52, .2), (-.5, -.35), smooth=True).gap(lambda c: c.line((0, -.6), (0, .6), w=.05)).line((0, .5), (0, .98), w=.06)


def paw(a):
    a.poly((0, -.05), (.42, .3), (.4, .72), (0, .62), (-.4, .72), (-.42, .3), smooth=True)
    for x, y in ((-.62, -.05), (-.24, -.5), (.24, -.5), (.62, -.05)): a.disc(x, y, .17, .24)
    return a


def bed(a):
    return a.line((-.85, -.55), (-.85, .7), w=.08).line((.85, .05), (.85, .7), w=.08).poly((-.8, .1), (.8, .1), (.8, .42), (-.8, .42)).disc(-.5, -.08, .24, .16)


def swords(a):
    for s in (1, -1): a.line((-.75 * s, .75), (.7 * s, -.8), w=.09, to=.03).line((-.78 * s, .3), (-.3 * s, .78), w=.07)
    return a


def flag(a):
    return a.line((-.45, -.9), (-.45, .95), w=.07).poly((-.4, -.85), (.75, -.6), (.3, -.28), (.75, .05), (-.4, .1))


def chest(a):
    a.poly((-.82, -.1), (.82, -.1), (.82, .72), (-.82, .72)).poly((-.82, -.2), (-.7, -.62), (.7, -.62), (.82, -.2))
    return a.gap(lambda c: c.poly((-.17, -.24), (.17, -.24), (.17, .22), (-.17, .22))).poly((-.1, -.16), (.1, -.16), (.1, .13), (-.1, .13))


def danger(a):
    return a.poly((-.19, -.92), (.19, -.92), (.1, .32), (-.1, .32)).disc(0, .68, .18, .18)


def tick(a):
    return a.line((-.6, .08), (-.18, .52), w=.14).line((-.18, .52), (.66, -.5), w=.14)


def glass(a):
    a.line((-.6, -.86), (.6, -.86), w=.09).line((-.6, .86), (.6, .86), w=.09)
    return a.poly((-.46, -.74), (.46, -.74), (.07, 0), (.46, .74), (-.46, .74), (-.07, 0)).gap(lambda c: c.poly((-.24, -.56), (.24, -.56), (0, -.16)))


def steps(a):
    for x, y in ((-.36, .3), (.36, -.32)): a.disc(x, y - .24, .2, .3).disc(x, y + .3, .15, .15)
    return a


SIGNS = {
    'wood': (axe, (0x8A, 0x5A, 0x2A)), 'ore': (pick, (0x2A, 0x6A, 0x8A)), 'herb': (leaf, (0x3A, 0x7A, 0x3A)), 'prey': (paw, (0x7A, 0x4A, 0x2E)),
    'spot': (eye, (0x5A, 0x4A, 0x9A)), 'enemy': (swords, (0xD8, 0x2E, 0x22)), 'hurt': (heart, (0xD0, 0x44, 0x58)), 'fire': (flame, (0xA8, 0x5A, 0x1E)),
    'bed': (bed, (0x3A, 0x4A, 0x8A)), 'guard': (shield, (0x4A, 0x6A, 0x6A)), 'leader': (flag, (0x9A, 0x7A, 0x2A)), 'heard': (tick, (0x2E, 0x7A, 0x4A)),
    'chest': (chest, (0x6A, 0x4A, 0x9A)), 'danger': (danger, (0xC8, 0x4A, 0x1E)),
    'wait': (glass, (0x7A, 0x6A, 0x4A)), 'follow': (steps, (0x3A, 0x72, 0x56)),
}


def frame(n=64):
    """The edge of a block, lit from inside and gone in the middle."""
    y, x = np.mgrid[0:n, 0:n]
    d = np.minimum.reduce([x, y, n - 1 - x, n - 1 - y]) / (n / 2)
    a = np.exp(-d * 5.5) * .9 + (d < .04) * .35 + .07
    out = np.zeros((n, n, 4), np.uint8)
    out[..., :3] = 255
    out[..., 3] = np.clip(a * 255, 0, 255)
    return Image.fromarray(out)


if __name__ == '__main__':
    sheet = Image.new('RGBA', (70 * 7, 210), (90, 120, 90, 255))
    for i, (name, (draw, color)) in enumerate(SIGNS.items()):
        a = g()
        draw(a)
        im = medal(a.m, color)
        im.save(OUT / f'{name}.png')
        sheet.alpha_composite(im.convert('RGBA'), (i % 7 * 70 + 3, i // 7 * 70 + 3))
    frame().save(OUT / 'frame.png')
    if len(sys.argv) > 1: sheet.save(sys.argv[1])
