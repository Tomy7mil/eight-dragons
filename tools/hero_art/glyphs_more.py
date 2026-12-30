"""The shapes of what every trade can do, of the kinds of weapon and of the talents."""
from relief import *
from glyphs import G, STAT, VOCATION, RACE, RUNE, crescent, sword

pi = math.pi
CRAFT, WEAPON, TALENT = {}, {}, {}


def heart(g, x=0, y=0, s=1): return g.poly(*[(x + a * s, y + b * s) for a, b in ((0, .85), (-.78, .02), (-.8, -.42), (-.42, -.72), (0, -.4), (.42, -.72), (.8, -.42), (.78, .02))], smooth=True)
def drop(g, x=0, y=0, s=1): return g.poly(*[(x + a * s, y + b * s) for a, b in ((0, -.95), (.44, -.12), (.56, .36), (.28, .8), (-.28, .8), (-.56, .36), (-.44, -.12))], smooth=True)
def flame(g, x=0, y=0, s=1): return g.poly(*[(x + a * s, y + b * s) for a, b in ((.05, -1), (.18, -.55), (.52, -.2), (.6, .3), (.36, .8), (0, .92), (-.38, .78), (-.58, .3), (-.42, -.1), (-.24, .08), (-.2, -.4))], smooth=True)
def shield(g, x=0, y=0, s=1): return g.poly(*[(x + a * s, y + b * s) for a, b in ((0, -.92), (.7, -.68), (.66, .1), (.4, .6), (0, .94), (-.4, .6), (-.66, .1), (-.7, -.68))])
def arrow(g, x0, y0, x1, y1, s=1):
    a = math.atan2(y1 - y0, x1 - x0); c, d = math.cos(a), math.sin(a)
    at = lambda u, v: (x1 + (u * c - v * d) * s, y1 + (u * d + v * c) * s)
    b = lambda u, v: (x0 + (u * c - v * d) * s, y0 + (u * d + v * c) * s)
    return g.line((x0, y0), (x1, y1), w=.035 * s).poly(at(.1, 0), at(-.24, -.14), at(-.16, 0), at(-.24, .14)).poly(b(-.08, -.13), b(.14, -.13), b(.26, 0), b(.14, .13), b(-.08, .13), b(.04, 0))
def eye(g, y=0, s=1): return g.poly(*[(a * s, y + b * s) for a, b in ((-.94, 0), (-.5, -.42), (0, -.56), (.5, -.42), (.94, 0), (.5, .42), (0, .56), (-.5, .42))], smooth=True)
def boot(g, x=0, y=0, s=1): return g.poly(*[(x + a * s, y + b * s) for a, b in ((-.34, -.85), (.16, -.85), (.14, .1), (.62, .34), (.72, .62), (-.4, .62), (-.42, .1))]).poly(*[(x + a * s, y + b * s) for a, b in ((-.42, .68), (.74, .68), (.74, .82), (-.42, .82))])
def skull(g, x=0, y=0, s=1):
    return g.disc(x, y - .18 * s, .62 * s, .6 * s).poly(*[(x + a * s, y + b * s) for a, b in ((-.36, .2), (.36, .2), (.32, .8), (-.32, .8))]).cut(
        lambda c: c.disc(x + .27 * s, y - .1 * s, .19 * s, .21 * s).disc(x - .27 * s, y - .1 * s, .19 * s, .21 * s).poly((x - .08 * s, y + .28 * s), (x + .08 * s, y + .28 * s), (x, y + .1 * s)).line((x, y + .56 * s), (x, y + .85 * s), w=.03 * s).line((x + .14 * s, y + .56 * s), (x + .14 * s, y + .85 * s), w=.03 * s).line((x - .14 * s, y + .56 * s), (x - .14 * s, y + .85 * s), w=.03 * s))
def pick(g, s=1): return g.line((-.62 * s, .9 * s), (.24 * s, -.3 * s), w=.07 * s).line((-.46 * s, -.62 * s), (.2 * s, -.62 * s), (.62 * s, -.2 * s), (.72 * s, .46 * s), w=.05 * s, to=.05 * s).line((-.2 * s, -.66 * s), (.24 * s, -.56 * s), (.6 * s, -.12 * s), w=.11 * s)
def hammer(g): return g.line((-.55, .92), (.18, -.2), w=.075).poly((-.28, -.5), (.08, -.92), (.86, -.24), (.5, .18))
def axe(g): return g.line((-.5, .95), (.3, -.75), w=.07).poly((.02, -.42), (.3, -.95), (.92, -.6), (.94, -.02), (.62, .34), (.4, -.02), smooth=True)
def wing(g, side=1):
    for i, (l, a) in enumerate(((.95, -.95), (.9, -.6), (.8, -.25), (.62, .12))): g.poly((0, .1 * i), (side * math.cos(a) * l * .5, math.sin(a) * l * .5 - .12), (side * math.cos(a) * l, math.sin(a) * l), (side * math.cos(a) * l * .55, math.sin(a) * l * .55 + .14), smooth=True)
    return g


# ---- what every trade does
CRAFT['warrior'] = sword(G().line((-.95, .1), (-.6, .1), w=.05).line((-.95, .42), (-.7, .42), w=.05).line((-.8, -.24), (-.42, -.24), w=.05))
CRAFT['rogue'] = G().poly((-.75, .92), (-.7, .05), (-.42, -.4), (0, -.92), (.42, -.4), (.7, .05), (.75, .92), (.3, .72), (0, .92), (-.3, .72)).cut(lambda c: c.poly((-.4, .12), (-.3, -.24), (0, -.5), (.3, -.24), (.4, .12), (0, .34))).line((.1, .02), (.3, -.1), w=.06, to=.02, both=True)
CRAFT['mage'] = G().star(0, 0, .5, .2, 8)
for i in range(8):
    a = i * pi / 4 + pi / 8
    CRAFT['mage'].line((math.sin(a) * .56, -math.cos(a) * .56), (math.sin(a) * .95, -math.cos(a) * .95), w=.07, to=.015)
CRAFT['mage'].ring(0, 0, .62, .035)
CRAFT['archer'] = arrow(arrow(arrow(G(), -.55, -.85, -.55, .45, .9), 0, -.95, 0, .72, 1), .55, -.85, .55, .45, .9).line((-.9, .9), (.9, .9), w=.05)
CRAFT['smith'] = flame(G(), 0, -.12, .8).gap(lambda c: c.poly((-.74, .4), (.5, .4), (.8, .3), (.5, .62), (.24, .66), (.3, .92), (-.34, .92), (-.28, .66), (-.6, .58)), .04)
CRAFT['miner'] = pick(G()).gap(lambda c: c.star(-.5, .02, .3, .1, 4).star(.42, .62, .3, .1, 4).star(-.62, -.62, .22, .07, 4), .02)
CRAFT['cook'] = G().poly((-.7, .02), (.7, .02), (.56, .66), (.3, .86), (-.3, .86), (-.56, .66)).line((-.84, -.04), (.84, -.04), w=.065)
for x in (-.36, .06, .46): flame(CRAFT['cook'], x, -.55, .34)
CRAFT['tamer'] = G().poly((-.62, -.95), (-.26, -.52), (0, -.6), (.26, -.52), (.62, -.95), (.66, -.2), (.5, .3), (.18, .85), (0, .95), (-.18, .85), (-.5, .3), (-.66, -.2)).cut(lambda c: c.poly((.12, .02), (.46, -.18), (.4, .1), both=True).poly((-.1, .56), (.1, .56), (0, .7)).line((0, -.45), (0, .1), w=.022))
CRAFT['wanderer'] = wing(wing(G().line((0, -.5), (0, .92), w=.06).disc(0, -.68, .16)), -1)

# ---- weapons
WEAPON['sword'] = sword(G(), 1, .1)
WEAPON['axe'] = axe(G())
WEAPON['spear'] = G().line((-.78, .85), (.42, -.44), w=.055).poly((.28, -.5), (.88, -.95), (.52, -.26), (.4, -.3)).line((.18, -.44), (.46, -.16), w=.05)
WEAPON['hammer'] = hammer(G())
WEAPON['dagger'] = G().poly((.8, -.88), (.62, -.3), (.02, .3), (-.28, .02), (.28, -.6)).line((-.42, -.1), (.12, .44), w=.06).line((-.2, .18), (-.66, .64), w=.075).disc(-.72, .72, .12)
WEAPON['bow'] = VOCATION['archer']
WEAPON['staff'] = G().line((-.6, .92), (.24, -.3), w=.065).ring(.44, -.52, .32, .05).star(.44, -.52, .24, .09, 4).star(-.4, -.4, .2, .06, 4)
WEAPON['fist'] = G().poly((-.6, -.42), (.5, -.52), (.66, -.3), (.62, .22), (.36, .44), (.36, .9), (-.4, .9), (-.42, .4), (-.66, .1)).cut(lambda c: c.line((-.28, -.48), (-.26, -.04), w=.025).line((.02, -.5), (.04, -.06), w=.025).line((.32, -.5), (.33, -.08), w=.025).line((-.62, .06), (.3, -.02), (.34, .2), w=.025))

# ---- talents
T_ = TALENT
T_['giant_blood'] = heart(G()).cut(lambda c: c.line((-.42, .06), (-.12, .06), (.02, -.24), (.16, .34), (.28, .06), (.5, .06), w=.035))
T_['feather'] = STAT['dexterity']
T_['long_road'] = boot(G(), .05, 0, .82).line((-.95, -.5), (-.55, -.5), w=.05).line((-.98, -.1), (-.62, -.1), w=.05).line((-.95, .3), (-.6, .3), w=.05)
T_['berserk'] = flame(G()).cut(lambda c: heart(c, 0, .28, .38))
T_['glass'] = G().poly((-.5, -.8), (.5, -.8), (.92, -.3), (0, .92), (-.92, -.3)).cut(lambda c: c.line((-.9, -.3), (.9, -.3), w=.028).line((-.5, -.78), (-.26, -.3), (0, .88), w=.024).line((.5, -.78), (.26, -.3), (0, .88), w=.024).line((-.26, -.3), (0, -.78), (.26, -.3), w=.024))
T_['bulwark'] = shield(G()).cut(lambda c: c.ring(0, -.04, .34, .04).line((0, -.6), (0, -.38), w=.035).line((0, .3), (0, .62), w=.035).line((-.52, -.04), (-.34, -.04), w=.035, both=True))
T_['feast_of_war'] = sword(drop(G(), .5, .5, .42), 1)
T_['phoenix'] = wing(wing(flame(G(), 0, .42, .5).disc(0, -.42, .17).poly((0, -.95), (.1, -.62), (-.1, -.62)), 1), -1)
T_['treasure_nose'] = G().poly((-.8, -.1), (-.7, -.56), (.7, -.56), (.8, -.1)).poly((-.8, 0), (.8, 0), (.74, .74), (-.74, .74)).cut(lambda c: c.poly((-.16, -.16), (.16, -.16), (.16, .26), (0, .38), (-.16, .26))).disc(0, .06, .08)
T_['rune_eater'] = RUNE
T_['keen_mind'] = G().poly((-.92, -.62), (-.1, -.5), (-.1, .72), (-.92, .6), both=True).cut(lambda c: c.line((-.74, -.28), (-.28, -.2), w=.03, both=True).line((-.74, 0), (-.28, .08), w=.03, both=True).line((-.74, .28), (-.28, .36), w=.03, both=True))
T_['eagle'] = eye(G(), .1, .95).cut(lambda c: c.disc(0, .1, .34)).disc(0, .1, .2).poly((-.95, -.3), (0, -.78), (.95, -.3), (0, -.56))
T_['duelist'] = VOCATION['warrior']
T_['crowd_breaker'] = G().star(0, 0, .95, .36, 7).cut(lambda c: c.disc(0, 0, .22)).star(0, 0, .16, .08, 4)
T_['healer'] = G().poly((-.24, -.8), (.24, -.8), (.24, -.24), (.8, -.24), (.8, .24), (.24, .24), (.24, .8), (-.24, .8), (-.24, .24), (-.8, .24), (-.8, -.24), (-.24, -.24)).cut(lambda c: heart(c, 0, .02, .26))
T_['salamander'] = G().line((.1, -.62), (.34, -.2), (-.2, .14), (.2, .56), (-.1, .95), w=.15, to=.02).disc(.02, -.72, .2, .22).line((.24, -.3), (.62, -.5), w=.05).line((.1, -.1), (-.4, -.26), w=.05).line((.06, .3), (.5, .2), w=.05).line((.06, .44), (-.42, .56), w=.05)
T_['winter_born'] = G()
for i in range(3):
    a = i * pi / 3
    c_, s_ = math.sin(a), math.cos(a)
    T_['winter_born'].line((-c_ * .92, -s_ * .92), (c_ * .92, s_ * .92), w=.05)
    for k in (1, -1):
        for b in (.5, -.5): T_['winter_born'].line((c_ * .5 * k, s_ * .5 * k), (c_ * .5 * k + math.sin(a + b) * .32 * k, s_ * .5 * k + math.cos(a + b) * .32 * k), w=.04)
T_['night_child'] = crescent(G(), -.1, 0, .82, .42, -.12, .72).star(.42, -.3, .26, .09, 4).star(.62, .3, .16, .05, 4)
T_['sun_child'] = STAT['faith']
T_['sea_legs'] = G().line((-.95, -.3), (-.5, -.5), (0, -.3), (.5, -.1), (.95, -.3), w=.08).line((-.95, .1), (-.5, -.1), (0, .1), (.5, .3), (.95, .1), w=.08).line((-.95, .5), (-.5, .3), (0, .5), (.5, .7), (.95, .5), w=.08)
T_['hunter_rush'] = arrow(G(), -.75, .55, .7, -.6, 1.3).line((-.9, -.1), (-.45, -.44), w=.05).line((-.2, .85), (.3, .48), w=.05)
T_['mana_font'] = drop(G(), 0, -.12, .78).line((-.9, .6), (-.45, .82), (0, .9), (.45, .82), (.9, .6), w=.06)
T_['arcane_word'] = G().ring(0, 0, .84, .05).star(0, 0, .74, .34, 7).cut(lambda c: c.disc(0, 0, .2)).disc(0, 0, .1)
T_['rooted'] = G().line((0, -.9), (0, .1), w=.14).line((0, .05), (-.3, .4), (-.82, .55), w=.1, to=.02, both=True).line((0, .05), (-.1, .5), (-.4, .92), w=.1, to=.02, both=True).line((0, .1), (0, .95), w=.1, to=.02).line((0, -.4), (-.5, -.8), w=.07, to=.03, both=True)
T_['quick_wrist'] = WEAPON['dagger']
T_['long_arm'] = G().line((-.9, .7), (-.1, .1), w=.15).poly((-.16, .06), (.1, -.34), (.42, -.52), (.66, -.3), (.4, .06), (.1, .24)).line((.36, -.42), (.86, -.72), w=.06).line((.48, -.34), (.94, -.5), w=.06).line((.52, -.22), (.92, -.24), w=.06)
T_['dragon_bane'] = RACE['dragonborn']
T_['grave_bane'] = skull(G(), 0, 0, .95)
T_['camel'] = G().disc(-.02, .28, .62, .58).poly((-.24, -.2), (.2, -.2), (.16, -.6), (-.2, -.6)).line((-.3, -.62), (.26, -.62), w=.07).cut(lambda c: c.line((-.42, .1), (-.42, .4), (-.24, .6), w=.05)).line((.5, -.02), (.84, -.4), w=.045)
T_['hourglass'] = G().poly((-.56, -.8), (.56, -.8), (.08, 0), (.56, .8), (-.56, .8), (-.08, 0)).line((-.7, -.86), (.7, -.86), w=.07).line((-.7, .86), (.7, .86), w=.07).cut(lambda c: c.poly((-.34, -.62), (.34, -.62), (.2, -.36), (-.2, -.36)).poly((0, .1), (.14, .4), (-.14, .4)))
T_['soft_step'] = VOCATION['tamer']
T_['thorns'] = G().line((-.85, .7), (-.3, .3), (.1, -.2), (.7, -.8), w=.09)
for x, y, a in ((-.5, .46, -2.3), (-.5, .46, .8), (-.02, -.02, -2.5), (-.02, -.02, .6), (.4, -.5, -2.4), (.4, -.5, .7)): T_['thorns'].poly((x + math.cos(a) * .5, y + math.sin(a) * .5), (x + math.cos(a + 1.57) * .11, y + math.sin(a + 1.57) * .11), (x - math.cos(a + 1.57) * .11, y - math.sin(a + 1.57) * .11))

HIDDEN = G().line((-.85, -.1), (-.45, .3), (0, .42), (.45, .3), (.85, -.1), w=.085).line((-.52, .32), (-.72, .66), w=.06, both=True).line((0, .46), (0, .84), w=.06).line((-.24, .42), (-.34, .78), w=.055, both=True)


def trophy():
    """A horned skull on a board, for the hand."""
    board = shield(G(), 0, .02, .98)
    horns = skull(G(), 0, .16, .62).line((.34, -.18), (.72, -.3), (.8, -.86), w=.12, to=.02, both=True)
    return board, horns
