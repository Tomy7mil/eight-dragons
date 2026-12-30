"""The pictures of the law: eyes and the cry of a witness. python3 law.py"""
import sys
from pathlib import Path
H = Path(__file__).resolve().parent
sys.path.insert(0, str(H.parent / 'hero_art'))
from gui import *
from relief import *
OUT = H.parents[1] / 'realms/src/main/resources/assets/dragon_realms/textures/gui/law'
OUT.mkdir(parents=True, exist_ok=True)
almond = lambda g: g.poly((-.95, 0), (-.5, -.44), (0, -.58), (.5, -.44), (.95, 0), (.5, .44), (0, .58), (-.5, .44), smooth=True)
ring = lambda g: almond(g).cut(lambda c: c.poly((-.76, 0), (-.42, -.32), (0, -.43), (.42, -.32), (.76, 0), (.42, .32), (0, .43), (-.42, .32), smooth=True))
opened = ring(Glyph()).disc(0, 0, .27).cut(lambda c: c.disc(-.08, -.09, .08))
shut = Glyph().line((-.92, -.1), (-.5, .22), (0, .34), (.5, .22), (.92, -.1), w=.075)
for x, y, dx, dy in ((-.62, .16, -.16, .26), (-.24, .32, -.07, .3), (.24, .32, .07, .3), (.62, .16, .16, .26)): shut.line((x, y), (x + dx, y + dy), w=.05)
alert = almond(Glyph()).cut(lambda c: c.disc(0, 0, .36)).poly((0, -.33), (.1, 0), (0, .33), (-.1, 0))
for a in (-.55, 0, .55): alert.line((a, -.66 + abs(a) * .3), (a * 1.35, -.95 + abs(a) * .3), w=.055, to=.02)
cry = Glyph().poly((-.2, -.92), (.2, -.92), (.11, .3), (-.11, .3)).disc(0, .66, .19)
BLOOD = [(70, 8, 8), (150, 24, 18), (226, 66, 44), (255, 176, 140)]
for name, glyph, metal in (('eye_open', opened, GOLD), ('eye_shut', shut, SILVER), ('eye_alert', alert, BLOOD), ('cry', cry, BLOOD)): compose(glyph.m, metal, 32).save(OUT / f'{name}.png')
# a dagger that strikes: the silent blow
T = lambda *p: [(.73 * (x - y), .73 * (x + y)) for x, y in p]
dagger = Glyph().poly(*T((-.19, -.18), (.19, -.18), (.15, .75), (0, 1.1), (-.15, .75))).line(*T((-.44, -.24), (.44, -.24)), w=.1).line(*T((0, -.3), (0, -.8)), w=.105).disc(*T((0, -.92))[0], .15)
for name, metal in (('blow', SILVER), ('blow_kill', BLOOD)): compose(dagger.m, metal, 32).save(OUT / f'{name}.png')
# a purse on a string: a thief who runs
purse = Glyph().poly((-.3, -.3), (.3, -.3), (.62, .28), (.42, .8), (-.42, .8), (-.62, .28), smooth=True).poly((-.36, -.72), (.36, -.72), (.2, -.36), (-.2, -.36)).line((-.3, -.31), (.3, -.31), w=.09)
compose(purse.m, GOLD, 32).save(OUT / 'purse.png')
