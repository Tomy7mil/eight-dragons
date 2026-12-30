"""Every texture of an element that is not the dragon or a weapon.

The shapes of the common pieces (eggs, scales, bricks, plates) are those of the ice element of Ice and Fire (LGPL)
with new colours; fins, leaves, lilies, ground, orbs, particles and lights are drawn here.

usage: textures.py <element>
"""
import shutil
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools/dragon_art"))
import arcane
import earth
import plant
import water
import wind
from water import hexa, mix, ramp, hashed, cells

SRC = ROOT / "iceandfire/src/main/resources/assets/iceandfire/textures"
RES = ROOT / "elements/src/main/resources/assets"
OUT = RES / "iceandfire/textures"
E = sys.argv[1]
PALETTES = {"water": water, "plant": plant, "earth": earth, "wind": wind, "arcane": arcane}[E].PALETTES
LOOK = {
    "water": dict(
        steel="0a1c2c 123248 1f546c 3a8494 74bcc0 d0f6ee", trim="4a3418 7a5a26 b48c3c e0bc5e f8e29a fffbe0", stone="0c1c24 16323a 234c52 34686a 4c8884 7ab0a4", orb="06286a 0a50b4 1484e0 5accff e0ffff",
        blood="042a5a 0a4f9a 0c8ac0 2ad0c8 a0fff0", heart="04203c 083c74 0a6ea0 18b4b0 90ffe0", meat="04382a 0c6644 2f9e68 7ed296 dcf8cc", stew="083c74 0c6ea8 1ca8c0 5cdcd0", crystal="06386a 0a6cb4 14a0c0 40e0c8 c4fff0",
        skull=(0.82, 1.0, 1.02), crown="2c4448 5c8086 94b8bc cfe8e4 1c6070", spawn="turquoise", gui="06285a 0a5aa8 1498c8 5ce0d8 f0fffa", cover="soaked", shine="7fc4e0", lily="tide_lily",
        ground={"dirt": "1e1814 2c2420 3c322c 4a4240 566066", "stone": "26323a 34444e 445a64 587480 7a9aa4", "cobblestone": "1e2a32 304048 465a62 5e7680 86a4aa", "gravel": "26282c 3a3e44 505860 6a7680 8ea0a6",
                "dirt_path_top": "2c2a20 40402e 565840 6a7058 889488", "dirt_path_side": "1e1814 2c2420 3c322c 4a4240 566066", "grass_top": "12382c 1c5040 2a6a50 3a8462 5ca884", "grass_side": "1e1814 2c2420 3c322c 4a4240 566066"}),
    "plant": dict(
        steel="10180e 20321c 385630 5c8450 98bc84 e0f0cc", trim="3e2410 6a4220 9c6c34 cc9c54 eccc88 fff4d0", stone="18160e 2a2818 403e26 5a5a38 7c7e54 a8ac80", orb="1a4a06 3c8a0c 86d020 d2ff5c fbffe0",
        blood="1c3a06 3a7a0a 78b81a c4ec4a f8ffc0", heart="1a2a06 345a0c 6a9a1c b8d848 f6ffb0", meat="2a2a10 566420 90a040 c4cc78 f0f0c8", stew="3a5a10 6c9020 a8c43c e4ec84", crystal="1a4a06 3a8a10 70c020 b8f050 f4ffc8",
        skull=(1.0, 1.0, 0.82), crown="3a2814 5e4424 8a6838 b08c50 6a8c2c", spawn="verdant", gui="1a3a08 3e7a10 78b824 c4ec60 fbffe0", cover="overgrown", shine=None, lily="bramble_lily",
        ground={"dirt": "1c140c 2c2014 40301e 54422a 6a5a38", "stone": "2a2e26 3c4236 525a4a 6c7662 94a086", "cobblestone": "24281e 363c2e 4c5642 66725a 8c9a7c", "gravel": "2a2822 403c34 5a564a 767264 9a9888",
                "dirt_path_top": "3a2c18 54421e 6e5a2c 8a7440 a89460", "dirt_path_side": "1c140c 2c2014 40301e 54422a 6a5a38", "grass_top": "1c4a10 2c6a16 42881e 60a82c 8cce48", "grass_side": "1c140c 2c2014 40301e 54422a 6a5a38"}),
    "earth": dict(
        steel="16120f 2c2520 4a4038 746658 a8967e e4d6ba", trim="4a2410 7c4218 b46a24 dc9a3c f6cc78 fff2c4", stone="1c1612 352a22 544436 78644e a08a6c c8b490", orb="4e2408 8e4c12 d8902c f8c860 fff4d0",
        blood="3a1a08 7a3a10 b8641c e89a3c ffd894", heart="2a1408 5c2c10 9a5420 d08c44 ffd89c", meat="3c2014 6e4228 a8744c d4aa7c f4dcb8", stew="4a2810 86501c c08438 ecbc6c", crystal="4a2006 8a4a10 d08a28 f4c058 fff2cc",
        skull=(1.16, 0.98, 0.78), crown="4a3018 8c6638 c29a60 ecd09a 8c6638", spawn="terracotta", gui="3c1c08 80441a c07c30 f0b860 fff0c8", cover="petrified", shine=None, lily="stone_lily",
        ground={"dirt": "2a1e18 42322a 5c4a3e 786454 988470", "stone": "2c2826 443e3a 605850 7e746a a0968a", "cobblestone": "24201e 3c3632 585048 746a60 988c80", "gravel": "2c2824 443e38 605850 7c7268 9e9488",
                "dirt_path_top": "4a3424 6a4e36 8a6a4a a88860 c8aa80", "dirt_path_side": "2a1e18 42322a 5c4a3e 786454 988470", "grass_top": "4a4a34 646448 80805c 9c9c74 bcbc94", "grass_side": "2a1e18 42322a 5c4a3e 786454 988470"}),
    "wind": dict(
        steel="1c2836 3a4e64 6a849a a2b8c8 d6e4ea ffffff", trim="4a3a14 806222 bc9438 e6c464 fae6a0 fffbe4", stone="3a4250 5c6878 8694a2 b0bcc4 d4dcdc f6faf4", orb="0a4a5c 1a8a96 4cd4c8 a4f8e4 f4fffa",
        blood="1c4a5c 3a8ca0 7cd0cc c0f4e4 ffffff", heart="24405c 4a7ca4 8cc0dc ccecf0 ffffff", meat="5c4a60 947c94 ccb0b8 ecd8d4 fffaf0", stew="3a6a7c 6cacb4 a8dcd4 e4faec", crystal="1a5a6c 40a0a8 86dcd0 ccfaec ffffff",
        skull=(1.08, 1.10, 1.08), crown="6a5230 dcb45c 7cbcec f6fbff b8f4ff", spawn="cirrus", gui="1c4a5c 3a8c9c 74ccc8 bcf4e4 ffffff", cover="windswept", shine=None, lily="breeze_lily",
        ground={"dirt": "4a4038 6a5e52 8a7c6c a89a88 c8bca8", "stone": "5c646c 7c868e 9ca6ac bcc6c8 dee6e4", "cobblestone": "525a62 727c84 929ca4 b4bec2 d8e0de", "gravel": "5a5c60 7a7c80 9a9ea0 babebe dadedc",
                "dirt_path_top": "7a6c54 9c8c70 bcac8c d6c8a8 eee4c8", "dirt_path_side": "4a4038 6a5e52 8a7c6c a89a88 c8bca8", "grass_top": "5c9474 7cb48c 9cd0a4 bce6bc e0f8d8", "grass_side": "4a4038 6a5e52 8a7c6c a89a88 c8bca8"}),
    "arcane": dict(
        steel="0c0a18 1c1832 383058 62568a 9c90c4 e4dcfa", trim="2c1650 5a2c9c 9450dc c48cf8 e8c8ff fff4ff", stone="0e0c18 1c1930 302b4a 4a4468 6e6690 a49cc4", orb="2a0a5c 6a1cc4 b45cff e8a8ff fff0ff",
        blood="1c0840 4c1496 8c3ce0 cc84ff f4dcff", heart="180638 40107c 7c2cc8 c070fc f4d0ff", meat="2c1a48 5a3a7c 9068b0 c8a0d8 f4e0f8", stew="341a6c 6638b0 a070e0 dcb8fc", crystal="240a58 5820b0 9c50ec d8a0ff fae8ff",
        skull=(0.90, 0.86, 1.06), crown="2a2238 5c5070 a090b8 c070ff f0d0ff", spawn="midnight", gui="1c0848 4c1c98 8c48dc c890fc fbeeff", cover="starlit", shine=None, lily="star_lily",
        ground={"dirt": "14101e 221c32 342c4a 4c4266 6c608c", "stone": "1c1a30 2c2a48 424064 5e5c88 8a88b4", "cobblestone": "18162a 282642 3c3a5e 58567f 8280aa", "gravel": "1e1c2e 302e46 484662 66647f 908eaa",
                "dirt_path_top": "2a2240 40365e 5c507e 7c70a0 a89cc8", "dirt_path_side": "14101e 221c32 342c4a 4c4266 6c608c", "grass_top": "1c1c48 2c3068 44489a 6468c0 989ce8", "grass_side": "14101e 221c32 342c4a 4c4266 6c608c"}),
}[E]
STEEL, GOLD, STONE = LOOK["steel"], LOOK["trim"], LOOK["stone"]
GOLD_HORN = "1c1832 4a4070 8478ac cabfe8"  # horns of the arcane dragonsteel


def R(s):
    return [hexa(c) for c in s.split()]


def color_ramp(name):
    back, side, belly, mem0, mem1, fin, light, claw = (hexa(c) for c in PALETTES[name])
    return [back * 0.55, back, mix(back, side, 0.6), side, mix(side, belly, 0.5), belly]


def fin_ramp(name):
    back, side, belly, mem0, mem1, fin, light, claw = (hexa(c) for c in PALETTES[name])
    return [fin * 0.35, fin * 0.6, fin * 0.85, fin, mix(fin, np.array([255., 255, 255]), 0.35), mix(fin, np.array([255., 255, 255]), 0.75)]


def load(path):
    return np.asarray(Image.open(SRC / path).convert("RGBA")).astype(float)


def save(a, path, meta=None):
    p = OUT / path if isinstance(path, str) else path
    p.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.clip(a, 0, 255).round().astype("uint8"), "RGBA").save(p, optimize=True)
    if meta and (SRC / (meta + ".mcmeta")).exists():
        shutil.copyfile(SRC / (meta + ".mcmeta"), str(p) + ".mcmeta")


def lum(a):
    return a[..., :3] @ (0.3, 0.59, 0.11)


def sat(a):
    hi, lo = a[..., :3].max(-1), a[..., :3].min(-1)
    return (hi - lo) / np.maximum(hi, 1)


def recolor(a, colors, mask=None, lo=2, hi=98):
    """The same drawing with another ramp, from its darkest to its lightest pixel."""
    a = a.copy()
    m = a[..., 3] > 0
    if mask is not None:
        m &= mask
    if m.any():
        l = lum(a)
        x, y = np.percentile(l[m], (lo, hi))
        a[m, :3] = ramp(colors, (l[m] - x) / max(y - x, 1))
    return a


def grid(h, w):
    return np.mgrid[0:h, 0:w].astype(float)


def eggs_and_scales():
    for c in PALETTES:
        light = hexa(PALETTES[c][6])
        body, fin = color_ramp(c), fin_ramp(c)
        egg = recolor(load("item/dragonegg_blue.png"), body)
        for x, y in ((6, 5), (9, 7), (6, 10), (10, 11), (8, 3), (8, 12)):
            egg[y, x, :3] = light
        save(egg, f"item/dragonegg_{c}.png")
        egg = recolor(load("entity/icedragon/egg_blue.png"), body)
        y, x = grid(*egg.shape[:2])
        dots = (hashed(np.floor(x), np.floor(y)) > 0.93) & (egg[..., 3] > 0)
        egg[dots, :3] = light
        save(egg, f"entity/{E}dragon/egg_{c}.png")
        s = recolor(load("item/scales_blue.png"), body)
        save(s, f"item/scales_{c}.png")
        s = recolor(load("block/dragonscale_blue.png"), body)
        y, x = grid(16, 16)
        s[(hashed(x, y, x * 0 + 3) > 0.965), :3] = light
        save(s, f"block/dragonscale_{c}.png")
        for piece in ("helmet", "chestplate", "leggings", "boots"):
            a = load(f"item/armor_blue_{piece}.png")
            pale = (lum(a) > 175) & (sat(a) < 0.25)
            b = recolor(a, body, ~pale)
            b = np.where(pale[..., None] & (a[..., 3:] > 0), recolor(a, fin[2:], pale), b)
            save(b, f"item/armor_{c}_{piece}.png")


def items():
    for piece in ("helmet", "chestplate", "leggings", "boots"):
        a = recolor(load(f"item/dragonsteel_ice_{piece}.png"), R(STEEL), lo=5, hi=95)
        l = lum(load(f"item/dragonsteel_ice_{piece}.png"))
        solid = a[..., 3] > 0
        up = np.pad(solid, ((1, 0), (0, 0)))[:-1]
        a[solid & ~up & (l > 20), :3] = R(GOLD)[3]
        save(a, f"item/dragonsteel_{E}_{piece}.png")
    save(recolor(load("item/dragonsteel_ice_ingot.png"), R(STEEL)), f"item/dragonsteel_{E}_ingot.png")
    save(recolor(load("block/dragonsteel_ice_block.png"), R(STEEL)[1:5]), f"block/dragonsteel_{E}_block.png")
    for part in ("head", "neck", "body", "tail"):
        save(recolor(load(f"item/dragonarmor_dragonsteel_ice_{part}.png"), R(STEEL)[1:]), f"item/dragonarmor_dragonsteel_{E}_{part}.png")
        a = load(f"entity/dragon_armor/armor_{part}_dragon_steel_ice.png")
        dark = lum(a) < 60
        b = recolor(a, R(STEEL)[1:], ~dark)
        b = np.where(dark[..., None] & (a[..., 3:] > 0), recolor(a, R(GOLD)[:4], dark), b)
        b[..., 3] = a[..., 3]
        save(b, f"entity/dragon_armor/armor_{part}_dragon_steel_{E}.png")
    for a, b, colors in (("ice_dragon_blood", f"{E}_dragon_blood", "blood"), ("ice_dragon_heart", f"{E}_dragon_heart", "heart"), ("ice_dragon_meat", f"{E}_dragon_meat", "meat"), ("frost_stew", f"{E}_stew", "stew"),
                         ("summon_crystal_ice", f"summon_crystal_{E}", "crystal"), ("summon_crystal_ice_active", f"summon_crystal_{E}_active", "crystal")):
        s = load(f"item/{a}.png")
        cool = (s[..., 2] > s[..., 0] * 1.12) & (sat(s) > (0.12 if "blood" not in a else 0.4))
        save(recolor(s, R(LOOK[colors]), cool), f"item/{b}.png", f"item/{a}.png")
    save(skull(), f"item/dragon_skull_{E}.png")
    s = load("item/spawn_egg_ice_dragon.png")
    save(recolor(s, color_ramp(LOOK["spawn"])), f"item/spawn_egg_{E}_dragon.png")


HEAD = """
................
................
................
................
................
....ccccc.......
...ccggghhc.....
..ccigjjgkkhc...
..cckhgljggkhcc.
..chkkhhkkkgkhhf
..chmmmmhhkkhnhf
..cchhhhmmhhhkhf
...cccchhhmmmmmf
.......ccchhhhhf
..........fffff.
................"""
CROWN = {  # what the dragon had on its head: 1 dark .. 4 light, and the colours of LOOK["crown"]
    "water": """
...1......1.....
...21.....21....
1...31..1.21....
.21.31..21.31...
..321.1.31.31...
...3231.32.3....
111.332.........
.23333..........
...22w..........
11233w..........
...13w..........
..12.31.........
.12..2..........
11..12..........
....1...........
................""",
    "plant": """
.1..1...1..1....
..2.2l.1.2l2.1..
l12.31..231.21..
..231.l.3.123...
1..32.21.32.l...
.221331.33......
l..2233332......
.1..22332.......
..112...........
.l..............
................
................
................
................
................
................""",
    "earth": """
................
...11111........
..1344331.......
.134221331......
.1431..1331.....
13421...131.....
1431.11.........
143141..........
.13441..........
..1111..........
................
................
................
................
................
................""",
    "wind": """
..33............
.3443...33......
..34443.3443....
22...443443443..
12222..3444143..
..112222.1431...
....112222.1....
................
................
................
................
................
................
................
................
................""",
    "arcane": """
.....4w.........
...344..........
..333...4w......
.223..344.......
222..333........
1122.22.........
.1122221........
..111221........
................
................
................
................
................
................
................
................""",
}


def skull():
    """The skull of the original dragons with the horns, branches or spines of the new ones."""
    tones = dict(c="464540", f="3a3935", g="84847d", h="9d9c94", i="585752", j="3c3b37", k="aba9a1", l="272624", m="444342", n="2b2927")
    a = np.zeros((16, 16, 4))
    for i, row in enumerate(HEAD.strip().split("\n")):
        for j, ch in enumerate(row):
            if ch in tones:
                a[i, j] = (*(hexa(tones[ch]) * LOOK["skull"]).clip(0, 255), 255)
    crown = R(LOOK["crown"])
    for i, row in enumerate(CROWN[E].strip("\n").split("\n")):
        for j, ch in enumerate(row):
            if ch != ".":
                a[i, j] = (*(crown[int(ch) - 1] if ch.isdigit() else crown[4] if ch in "lw" else hexa("241a12")), 255)
    return a


def blocks():
    for n in ("brick", "brick_grill", "core", "core_disabled", "input", "input_active"):
        a = load(f"block/dragonforge_ice_{n}.png")
        orb = (sat(a) > 0.5) & (a[..., 2] > 120)
        metal = (lum(a) > 120) & (sat(a) < 0.2) & ~orb
        b = recolor(a, R(STONE), ~orb & ~metal)
        if metal.any():
            b = np.where(metal[..., None], recolor(a, R(GOLD)[1:5], metal), b)
        if orb.any():
            b = np.where(orb[..., None], recolor(a, R(LOOK["orb"]), orb), b)
        save(b, f"block/dragonforge_{E}_{n}.png", f"block/dragonforge_ice_{n}.png")
    ground = LOOK["ground"]
    y, x = grid(16, 16)
    for n, colors in ground.items():
        a = recolor(load(f"block/crackled_{n}.png"), R(colors), lo=1, hi=97)
        if n == "grass_side":
            top = y < 3 + np.floor(hashed(x[0:1].repeat(16, 0), x * 0 + 9) * 2.2)
            a = np.where(top[..., None], recolor(load("block/crackled_grass_top.png"), R(ground["grass_top"])), a)
        if LOOK["shine"]:  # wet: small patches that reflect the sky
            k = hashed(np.floor(x / 2), np.floor((y + x) / 3), x * 0 + len(n))
            shine = (k > 0.86) & (hashed(x, y) > 0.35) & (y > (0 if not n.endswith("side") else 3))
            a[shine, :3] = a[shine, :3] * 0.45 + hexa(LOOK["shine"]) * 0.55
        elif E == "earth":  # cracks, layers and splinters of crystal
            f1, f2 = cells(np.stack([x, y, x * 0 + len(n) * 3], -1), 5.4)
            crack = (f2 - f1 < 0.10) & (n != "grass_top")
            a[crack, :3] = R(colors)[0]
            if n.endswith("side") or n == "stone":
                a[(y % 5 == 3) & ~crack, :3] *= 0.84
            bits = hashed(x, y, x * 0 + len(n) + 2) > 0.978
            a[bits, :3] = [hexa("b878f8") if (i + j) % 2 else hexa("f0b050") for i, j in zip(*np.nonzero(bits))] if bits.any() else 0
        elif E == "wind":  # lines that the wind drew, that curl at one end
            q = y + 1.8 * np.sin(x / 16 * 2 * np.pi + len(n)) + 0.5
            line = (np.abs(q % 8 - 4) < 0.55) & (hashed(np.floor(q / 8), np.floor(x / 5), x * 0 + len(n)) > 0.3)
            curl = wind.spiral(x - 10.5, y - 5.5, 3.2) if n in ("stone", "dirt", "grass_top") else line & False
            hit = (line | curl) & ((y > 3) | (not n.endswith("side")))
            a[hit, :3] = mix(a[hit, :3], hexa("ffffff" if n != "grass_top" else "f4fff0"), np.full(int(hit.sum()), 0.6))
        elif E == "arcane":  # the night sky fell on it: clouds and stars, and one or two with four points
            top = not n.endswith("side")
            wisp = np.abs(cells(np.stack([x, y, x * 0 + len(n) * 3], -1), 6.5)[0] - 0.5) < 0.06
            a[wisp & (top | (y > 3)), :3] = mix(a[wisp & (top | (y > 3)), :3], hexa("8450d0"), np.full(int((wisp & (top | (y > 3))).sum()), 0.38))
            r = hashed(x, y, x * 0 + len(n) + 4)
            sky = [hexa(c) for c in arcane.STARS["midnight"].split()]
            for i, j in zip(*np.nonzero((r > 0.968) & (top | (y > 3)))):
                a[i, j, :3] = sky[(i * 3 + j) % len(sky)]
                if r[i, j] > 0.985:
                    for di, dj in ((0, 1), (1, 0), (0, -1), (-1, 0)):
                        a[(i + di) % 16, (j + dj) % 16, :3] = mix(a[(i + di) % 16, (j + dj) % 16, :3], sky[(i * 3 + j) % len(sky)], 0.55)
        else:  # moss and creepers over everything, with some tiny flower
            top = not n.endswith("side")
            k = cells(np.stack([x, y, x * 0 + len(n) * 3], -1), 5.0)[0]
            creeper = np.abs((x + 2.2 * np.sin(y * 0.8 + len(n))) % 8 - 4) < 0.7
            moss = (k < (0.42 if top else 0.3)) | creeper & (y < 13) if n != "grass_top" else k < 0
            tone = hashed(x, y, x * 0 + 5)
            a[moss, :3] = ramp(R("24500e 3a7818 5a9c28 8cc848"), tone)[moss]
            flowers = hashed(x, y, x * 0 + len(n)) > (0.965 if top else 0.985)
            a[flowers, :3] = [hexa("ffd8e8") if (i + j) % 2 else hexa("fff2a0") for i, j in zip(*np.nonzero(flowers))] if flowers.any() else 0
        save(a, f"block/{LOOK['cover']}_{n}.png")
    lily = {"water": """
................
................
......p..p......
..p..pPppPp..p..
..Pp.pPWWPp.pP..
..pPp.WyyW.pPp..
...pPPWyYWPPp...
..ppPPpWWpPPpp..
.pPPp..pp..pPPp.
..pp...gG...pp..
.......gG.......
..gG...gG..gG...
...gGg.gG.gG....
....gGggGgG.....
......gGG.......
.......gG.......""", "plant": """
................
.....pp..pp.....
....pPPppPPp....
..pppPPWWPPppp..
.pPPPpWyyWpPPPp.
.pPPPWyYYyWPPPp.
..ppPWyYYyWPpp..
...pPPWyyWPPp...
..pPPPpWWpPPPp..
..pPPp.gG.pPPp..
...pp..gG..pp...
..t....gG.t.....
...gGt.gGgG.....
....gGggGg..t...
......gGGtgG....
.......gGgG.....""", "earth": """
................
.......W........
......WPp.......
..W...WPp...W...
..Pp..WPp..WP...
..WPp.WPp.WPp...
.o.WPpWPpWPp.o..
..OoWPWPpPpoO...
...OoOWPpoOo....
.oOOOoYYyoOOOo..
...oOoYyyoOo....
.....ogggo......
...ggg.gGggg....
..gG...gG..gG...
....sSsSSsSs....
...sSSsSsSSsS...""", "wind": """
................
.......ww.......
...ww.wWWw.ww...
..wWWwWWWWwWWw..
..wWbWwWWwWbWw..
.w.wbbWyyWbbw.w.
wWwWwbyYYybwWwWw
wWWWWwyYYywWWWWw
.wbWbw.yy.wbWbw.
..ww...gG...ww..
.......gG.......
...g...gG...g...
..gG...gG...Gg..
...gGg.gG.gGg...
.....gGgGGg.....
.......gG.......""", "arcane": """
................
.......wW.......
.......WW.......
....w..PP..w....
....Pw.PP.wP....
.....PPYYPP.....
.wWPPPYyyYPPPWw.
..wWPPYyyYPPWw..
.....PPYYPP.....
....pP.pP.Pp....
....w..gG..w....
.......gG.......
...g...gG..g....
...gGg.gG.gG....
....gGgGGgG.....
......gGG......."""}[E].strip().split("\n")
    pal = {"w": "b4d4ec", "W": "ffffff", "b": "6cacdc", "y": "e8b83c", "Y": "fff0a0", "g": "2c7058", "G": "64b088"} if E == "wind" else {"p": "5a28b0", "P": "9a5cf0", "W": "f8f0ff", "w": "c8a0ff", "y": "fff6c0", "Y": "ffd870", "g": "2c2a68", "G": "5c58b0"} if E == "arcane" else {"p": "8c1c4c", "P": "e85c94", "W": "ffd8e4", "y": "ffd84a", "Y": "e89a1c", "g": "24500e", "G": "58982a", "t": "3a2814"} if E == "plant" else {"p": "7c34c8", "P": "a864ec", "W": "e8ccff", "o": "a8501c", "O": "e89040", "y": "f0b838", "Y": "fff0a8", "g": "4a4a30", "G": "7c7c50", "s": "54483e", "S": "8a7a68"} if E == "earth" else {"p": "2a4fc4", "P": "5a9cf4", "W": "d8f4ff", "y": "ffb06a", "Y": "ff7a8c", "g": "145c50", "G": "2a9478"}
    a = np.zeros((16, 16, 4))
    for i, row in enumerate(lily):
        for j, ch in enumerate(row):
            if ch in pal:
                a[i, j] = (*hexa(pal[ch]), 255)
    save(a, f"block/{LOOK['lily']}.png")
    a = load("gui/dragonforge_ice.png")
    cool = (sat(a) > 0.12) & (a[..., 2] > a[..., 0] * 1.05)
    save(recolor(a, R(LOOK["gui"]), cool), f"gui/dragonforge_{E}.png")


def fin_shape(kind, up, out, h, w):
    """Alpha and depth of the fins of the armour; up from the base, out along the body, both from 0 to 1."""
    ray = np.abs(((out * 1.0 + up * 0.7) * w / 2.6) % 1 - 0.5) > 0.32
    if kind == "crest":
        edge = np.sin(np.clip(out * 0.86 + 0.14, 0, 1) * np.pi) ** 0.6 * (0.8 + 0.2 * ray)
    elif kind == "ear":
        edge = np.clip(1.05 - np.abs(out - 0.45) ** 1.4 * 1.5, 0, 1) * (0.78 + 0.22 * ray)
    else:
        edge = np.sin(np.clip(out * 0.9 + 0.1, 0, 1) * np.pi) ** 0.7 * (0.75 + 0.25 * ray)
    return up < edge, up / np.maximum(edge, 0.1), ray


def paint_leaves(a, fin, light, steel, color):
    """Antlers, leaves and the flower of the plant armours (see PlantArmorModels)."""
    wood = [hexa(c) for c in "2a1c10 4a3420 745434 a88858".split()] if color != "fungal" else [hexa(c) for c in "1c1826 3c3358 6a5c88 a79ab8".split()]
    y, x = grid(8, 8)
    a[32:40, 0:8, :3] = ramp(wood, 0.25 + (7 - y) / 10 + (hashed(x, y, x * 0 + 4) - 0.5) * 0.5)
    a[32:40, 0:8, 3] = 255
    petal0, petal1, heart = (hexa(c) for c in plant.FLOWERS[color]) if not steel else (hexa("9c6c34"), hexa("ffe89c"), hexa("c4ff5c"))

    def put(x0, y0, w, h, draw):
        y, x = grid(h, w)
        inside, col = draw((x + 0.5) / w, (y + 0.5) / h, x, y)
        a[y0:y0 + h, x0:x0 + w] = np.concatenate([col, np.where(inside, 255, 0)[..., None]], -1)

    def sprig(u, v, x, y):
        n = hashed(np.floor(x), np.floor(y), x * 0 + 6)
        r = np.hypot(u - 0.5, v - 0.42) * 2
        stem = (np.abs(u - 0.5) < 0.1) & (v > 0.4)
        col = ramp(fin[1:5], n)
        col[(n > 0.84)] = petal1
        col[stem & (n < 0.84)] = wood[2]
        return (r < 0.95) & (n > 0.22) | stem, col

    def one(tip_down, flip):
        def draw(u, v, x, y):
            t, q = (v, u * 2 - 1) if tip_down else (1 - u if flip else u, v * 2 - 1)
            inside, vein, edge = plant.leaf(t, q, color)
            col = ramp(fin[1:5], t * 0.9 + (hashed(x, y, x * 0 + 2) - 0.5) * 0.2)
            return inside, np.where(vein[..., None], mix(col, light, 0.45), np.where(edge[..., None], col * 0.8, col))
        return draw

    def bloom(u, v, x, y):
        inside, r, gap = plant.bloom(u - 0.5, v - 0.5, 0.5, color)
        return inside, np.where((r < 0.36)[..., None], heart, ramp([petal0, petal1], r * 1.2)) * np.where(gap & (r > 0.36), 0.78, 1)[..., None]
    # a flat box shows its texture twice, mirrored: the first half looks backwards
    for k in (0, 1):
        put(8 + k * 6, 32, 6, 6, sprig)
        put(24 + k * 7, 39, 7, 5, one(False, k == 0))
        put(38 + k * 6, 38, 6, 7, one(True, False)) if not steel else None
        put(24 + k * 6, 52, 6, 11, one(True, False))
        if steel:
            put(8 + k * 6, 38, 6, 6, bloom)
        else:
            put(52 + k * 4, 36, 4, 6, one(True, False))


def paint_rocks(a, fin, light, steel, color):
    """Horns, plates of rock and crystals of the earth armours (see EarthArmorModels)."""
    shard = [c for c in map(hexa, earth.CRYSTALS[color])] if not steel else R("8e4c12 e8a83c fff0c0")
    horn = [mix(hexa(earth.PALETTES[color][7]), hexa(earth.PALETTES[color][0]), k) for k in (0.6, 0.3, 0.0)] if not steel else R("7c4218 dc9a3c fff2c4")
    rock = [f for f in color_ramp(color)[1:5]] if not steel else R(STEEL)[1:5]

    def box(x0, y0, w, h, colors, seed, ring=False, tall=False):
        y, x = grid(h, w)
        n = hashed(x, y, x * 0 + seed)
        t = 0.8 - y / h * 0.6 if tall else 0.62 - y / h * 0.35
        col = ramp(colors, t + (n - 0.5) * 0.3)
        if ring:
            col = col * np.where(x % 2 == 0, 0.66, 1.05)[..., None]
        if tall:
            col[(x + y) % 5 == 0] = colors[-1]
        a[y0:y0 + h, x0:x0 + w] = np.concatenate([col, np.full((h, w, 1), 255.)], -1)

    box(0, 32, 16, 8, horn, 1, ring=True)
    box(0, 40, 14, 6, horn, 2, ring=True)
    box(0, 46, 12, 6, horn, 3, ring=True)
    box(0, 52, 8, 4, horn[1:], 4)
    box(16, 32, 8, 8, shard, 5, tall=True)
    box(24, 32, 4, 5, shard, 6, tall=True)
    for k, (x0, y0, w, h, edge) in enumerate(((28, 32, 24, 8, 6), (28, 40, 20, 7, 5), (16, 40, 10, 7, 3), (16, 53, 10, 4, 1))):
        box(x0, y0, w, h, rock, 7 + k)
        y, x = grid(h, w)
        part = a[y0:y0 + h, x0:x0 + w]
        f1, f2 = cells(np.stack([x, y, x * 0 + k * 9], -1), 4.0)
        part[f2 - f1 < 0.1, :3] = rock[0]
        part[(y == edge) & (hashed(x, y) > 0.2), :3] = light if steel or color in ("geode", "granite") else rock[-1]
    if steel:
        box(16, 48, 8, 4, R(LOOK["orb"])[1:], 12)


def paint_wings(a, fin, light, steel, color=None):
    """Wings, plumes and the crest of the wind armours (see WindArmorModels)."""
    tip = hexa(wind.TIPS[color]) if not steel else R(LOOK["orb"])[2]

    def draw(x0, y0, w, h, feathers, flip):
        """feathers: (u, v of the quill, angle, length, half width); u goes out, v goes up"""
        y, x = grid(h, w)
        u, v = ((w - 1 - x) if flip else x) + 0.5, h - y - 0.5
        part = np.zeros((h, w, 4))
        for u0, v0, angle, length, wide in feathers:
            c, s = np.cos(np.radians(angle)), np.sin(np.radians(angle))
            t, q = ((u - u0) * c + (v - v0) * s) / length, (-(u - u0) * s + (v - v0) * c) / wide
            width = np.clip(t * 4 + 0.45, 0, 1) * np.clip(1 - np.clip((t - 0.6) / 0.42, 0, 1) ** 2, 0, 1)
            m = (t > -0.08) & (t < 1.02) & (np.abs(q) < width)
            col = ramp(fin[1:5], 0.25 + t * 0.75) * np.where(q < -0.45, 0.80, 1.0)[..., None]
            col = np.where((np.abs(q) < 0.22)[..., None] & (t[..., None] < 0.8), col * 0.86, col)
            col = np.where((t > 0.80)[..., None], mix(col, tip, 0.8), col)
            part[m] = np.concatenate([col, np.full((h, w, 1), 255.0)], -1)[m]
        a[y0:y0 + h, x0:x0 + w] = part
    # a flat box shows its texture twice, mirrored: the first half looks backwards
    for k in (0, 1):
        draw(k * 10, 42, 10, 9, ((0, 1.5, 62, 7.6, 1.3), (0, 1.5, 42, 9.4, 1.4), (0, 1.5, 24, 9.8, 1.4), (0, 1.5, 6, 8.6, 1.3)), k == 0)
        draw(20 + k * 6, 38, 6, 14, ((3, 14, -90, 14, 2.9),), k == 0)
        draw(32 + k * 6, 38, 6, 7, ((3, 7, -90, 7, 2.9),), k == 0)
        draw(k * 9, 54, 9, 6, ((0, 0.5, 48, 6.6, 1.2), (0, 0.5, 28, 8.4, 1.3), (0, 0.5, 8, 9, 1.3)), k == 0)
        if not steel:
            draw(44 + k * 4, 36, 4, 6, ((2, 6, -90, 6, 1.9),), k == 0)
    if steel:
        y, x = grid(3, 6)
        a[54:57, 18:24] = np.concatenate([ramp(R(LOOK["orb"])[1:], 0.9 - y / 3 * 0.5 + (x % 2) * 0.1), np.full((3, 6, 1), 255.0)], -1)


def horn_box(a, u, v, w, h, d, t0, t1, colors, light, tip):
    """A piece of a horn: a box of w x h x d whose length runs from t0 (front) to t1 (back) along the whole horn."""
    y, x = grid(d + h, 2 * (w + d))
    z = np.where(y < d, d - 0.5 - y, np.where(x < d, d - 0.5 - x, np.where(x < d + w, 0, np.where(x < 2 * d + w, x - d - w + 0.5, d))))
    t = t0 + (t1 - t0) * z / d
    ring = (t * 14 % 1) < 0.34
    col = ramp(colors, t * 1.3) * np.where(ring, 0.72, 1.0)[..., None] * (0.94 + 0.1 * hashed(x, y))[..., None]
    col = mix(col, mix(np.broadcast_to(light, col.shape), tip, np.clip((t - 0.8) * 5, 0, 1)), np.clip((t - 0.58) / 0.3, 0, 1))
    used = (y >= d) | ((x >= d) & (x < d + 2 * w))
    a[v:v + d + h, u:u + 2 * (w + d)][used] = np.concatenate([col, np.full((*x.shape, 1), 255.0)], -1)[used]


def paint_sails(a, fin, light, steel, color=None):
    """Horns, spikes and sails full of stars of the arcane armours (see ArcaneArmorModels)."""
    p = [hexa(c) for c in arcane.PALETTES[color or "midnight"]]
    tip, stars = hexa(arcane.TIPS[color or "midnight"]), [hexa(c) for c in arcane.STARS[color or "midnight"].split()]
    colors = R(GOLD_HORN) if steel else [mix(p[0], p[5], 0.4), p[5], mix(p[5], p[7], 0.5), p[7]]
    horn_box(a, 0, 32, 2, 2, 5, 0.0, 0.42, colors, p[6], tip)
    horn_box(a, 14, 32, 2, 2, 4, 0.42, 0.72, colors, p[6], tip)
    horn_box(a, 26, 32, 1, 1, 4, 0.72, 1.0, colors, p[6], tip)
    horn_box(a, 36, 32, 1, 1, 3, 0.1, 1.0, colors, p[6], tip)

    def sail(x0, y0, w, h, rays, L, foot, flip, seed):
        """rays: angles from +u to down; foot: (u, v) of the point where they start"""
        y, x = grid(h, w)
        u, v = ((w - 1 - x) if flip else x) + 0.5 - foot[0], y + 0.5 - foot[1]
        r, ang = np.hypot(u, v), np.degrees(np.arctan2(v, u))
        reach = np.zeros_like(r)
        for q, s in zip(rays, rays[1:]):
            k = np.clip((ang - q) / (s - q), 0, 1)
            reach = np.where((ang >= q) & (ang <= s), L * (1 - 0.22 * np.sin(k * np.pi)), reach)
        bone = (np.min([np.abs(ang - q) * np.pi / 180 * r for q in rays], 0) < 0.55) & (r < L)
        inside = (r < reach) | bone
        t = r / L
        col, lit, _ = arcane.sky(u * 1.7 + 40, v * 1.7 + 40, t * 0.9 + 0.35, (p[3], p[4], p[6]), tip, stars, seed)
        col = np.where((inside & (r > reach - 1.1) & ~bone)[..., None], mix(col, p[6], 0.75), col)
        col = np.where(bone[..., None], mix(ramp(colors, 0.2 + t * 0.6), tip, np.clip(t * 4 - 3.1, 0, 0.9)), col)
        a[y0:y0 + h, x0:x0 + w] = np.concatenate([col, np.where(inside, 255, 0)[..., None]], -1)
    # a flat box shows its texture twice, mirrored: the first half looks backwards
    for k in (0, 1):
        sail(k * 8, 47, 8, 9, (-46, -14, 18, 50), 8.8, (0, 4.5), k == 0, 3)
        sail(16 + k * 9, 48, 9, 14, (4, 34, 62, 86), 14.0, (0, 0.5), k == 0, 8)
        if not steel:
            sail(44 + k * 4, 36, 4, 6, (10, 48, 84), 6.0, (0, 0.5), k == 0, 5)
    if steel:
        y, x = grid(3, 6)
        a[32:35, 54:60] = np.concatenate([ramp(R(LOOK["orb"])[1:], 0.95 - y / 3 * 0.5 + (x % 2) * 0.1), np.full((3, 6, 1), 255.0)], -1)


def paint_fins(a, fin, light, steel, color=None):
    def put(x0, y0, w, h, kind, flip, vertical):
        y, x = grid(h, w)
        x = w - 1 - x if flip else x
        out = (x + 0.5) / w
        if vertical:  # attached by the side: grows with z, runs along y
            inside, t, ray = fin_shape(kind, out, (y + 0.5) / h, w, h)
        else:
            inside, t, ray = fin_shape(kind, (h - y - 0.5) / h, out, h, w)
        col = ramp(fin[1:5], t) * np.where(ray, 0.72, 1)[..., None]
        tip = inside & (t > 0.72) & ray
        col[tip] = light
        a[y0:y0 + h, x0:x0 + w] = np.concatenate([col, np.where(inside, 255, 0)[..., None]], -1)
    # a flat box shows its texture twice, mirrored: the first half looks backwards
    for k in (0, 1):
        put(k * 12, 44, 12, 8, "crest", k == 0, False)
        put(24 + k * 7, 39, 7, 7, "ear", k == 0, True)
        put(38 + k * 4, 36, 4, 8, "arm", k == 0, True)
        put(24 + k * 6, 52, 6, 10, "arm", k == 0, True)
        if not steel:
            put(46 + k * 4, 36, 4, 6, "arm", k == 0, True)


def plates(a, x0, y0, w, h, colors, trim, seed):
    y, x = grid(h, w)
    n = hashed(x, y, x * 0 + seed)
    a[y0:y0 + h, x0:x0 + w, :3] = ramp(colors, 0.75 - y / h * 0.45 + (n - 0.5) * 0.18)
    a[y0:y0 + h, x0:x0 + w, 3] = 255
    a[y0 + h - 1, x0:x0 + w, :3] = trim


def armor():
    human, legs = "entity/equipment/humanoid/", "entity/equipment/humanoid_leggings/"
    for c in PALETTES:
        light, fin = hexa(PALETTES[c][6]), fin_ramp(c)
        for folder in (human, legs):
            a = load(folder + "dragon_scales_sapphire.png")
            a[32:] = 0
            pale = (lum(a) > 170) & (sat(a) < 0.3)
            b = recolor(a, color_ramp(c), ~pale)
            b = np.where(pale[..., None] & (a[..., 3:] > 0), recolor(a, fin[2:], pale), b)
            if folder == human:
                {"water": paint_fins, "plant": paint_leaves, "earth": paint_rocks, "wind": paint_wings, "arcane": paint_sails}[E](b, fin, light, False, c)
                body = color_ramp(c)
                plates(b, 36, 46, 24, 7, body[1:5], hexa(PALETTES[c][7]), 1)
                plates(b, 36, 54, 24, 7, body[2:], body[1], 2)
            save(b, folder + f"dragon_scales_{c}.png")
    for folder in (human, legs):
        a = load(folder + "dragonsteel_ice.png")
        keep = a.copy()
        a[32:] = 0
        warm = (a[..., 0] > a[..., 2] * 1.15)
        b = recolor(a, R(STEEL)[1:], ~warm)
        b = np.where(warm[..., None] & (a[..., 3:] > 0), recolor(a, R(GOLD)[:5], warm), b)
        if folder == human:
            if E == "water":
                paint_fins(b, R("06283c 0a4c68 0c86a0 1cc8cc 8cfff0 ffffff"), hexa("d8fff8"), True)
                y, x = grid(8, 4)
                b[46:54, 56:60, :3] = ramp(R(GOLD)[1:], 1 - y / 8)
                b[46:54, 56:60, 3] = 255
            elif E == "wind":
                paint_wings(b, R("4a6478 7c98ac b0c8d6 dceaf0 ffffff ffffff"), None, True)
            elif E == "arcane":
                paint_sails(b, None, None, True)
            elif E == "earth":
                paint_rocks(b, None, R(GOLD)[3], True, None)
            else:
                paint_leaves(b, R("16300a 2c5a12 4c8a20 7cbc3c b8e878 f4ffd0"), hexa("e8ff9c"), True, "verdant")
            if E == "earth":
                save(b, folder + f"dragonsteel_{E}.png")
                continue
            plates(b, 36, 46, 20, 9, R(STEEL)[1:], R(GOLD)[3], 3)
            for x, y in ((38, 52), (43, 52), (48, 52), (53, 52)):
                b[y, x, :3] = R(LOOK["orb"])[3]
        else:
            plates(b, 46, 32, 18, 12, R(STEEL)[1:], R(GOLD)[3], 4)
            y, x = grid(12, 18)
            scale = ((x + np.floor(y / 2) % 2 * 1.5) % 3 < 1) & (y % 2 == 1) & (y > 5)
            b[32:44, 46:64, :3][scale] = R(STEEL)[1]
        save(b, folder + f"dragonsteel_{E}.png")


def water_effects():
    own = RES / "dragon_elements/textures"
    y, x = grid(8, 8)
    r = np.hypot(x - 3.5, y - 3.5)
    for i, rad in enumerate((1.7, 2.6, 3.4, 3.9)):
        n = hashed(x, y, x * 0 + i)
        ring = (r < rad) & ((r > rad - 1.4) | (i < 2) | (n > 0.6 + i * 0.08))
        a = np.concatenate([ramp(R("1a78d0 38b4ec 9ceeff ffffff"), np.clip(1 - r / rad + (n - 0.4) * 0.5 + i * 0.12, 0, 1)), np.where(ring, 235 - i * 25, 0)[..., None]], -1)
        if i == 0:
            a[2, 3] = (255, 255, 255, 255)
        save(a, own / f"particle/dragon_water_{i}.png")
    y, x = grid(32, 64)
    a1, a2 = x / 64 * 2 * np.pi, y / 32 * np.pi
    P = np.stack([np.cos(a1) * np.sin(a2), np.cos(a2), np.sin(a1) * np.sin(a2)], -1) * 5 + 20
    f1, f2 = cells(P, 2.4)
    net = np.clip(1 - (f2 - f1) / 0.14, 0, 1)
    col = ramp(R("0a4aa0 1078d0 20b0e8 70e8f8"), np.clip(1 - f1 * 0.9, 0, 1))
    col = mix(col, hexa("f0ffff"), net * 0.9)
    save(np.concatenate([col, (150 + net * 105)[..., None]], -1), own / "entity/water_orb.png")
    y, x = grid(18, 18)
    a = np.zeros((18, 18, 4))
    for cx, cy, k in ((9, 9.5, 5.0), (4, 4.5, 2.2), (13.8, 4.2, 1.8)):
        d = np.hypot(x - cx, np.where(y > cy, y - cy, (y - cy) * 0.62)) + np.where(y < cy, np.abs(x - cx) * 0.55 * (cy - y) / k, 0)
        m = d < k
        a[m, :3] = ramp(R("0a4aa0 1078d0 20b0e8 a0f4ff"), np.clip(1 - d / k + (cx - x) / k * 0.35, 0, 1))[m]
        a[m, 3] = 255
        a[m & (d > k - 0.9), :3] = hexa("08306c")
    save(a, own / "mob_effect/soaked.png")
    p = RES / "dragon_elements/particles/dragon_water.json"
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text('{"textures": [' + ", ".join(f'"dragon_elements:dragon_water_{i}"' for i in range(4)) + "]}\n")


def plant_effects():
    own = RES / "dragon_elements/textures"
    leaves = ("""
.....gG.
...ggGL.
..gGGLg.
.gGLGGg.
.gLGGg..
gLGGg...
gGgg....
w.......""", """
...gg...
..gGLg..
.gGLGGg.
.gGLGGg.
.gGLGGg.
..gLGg..
...Lg...
....w...""", """
........
..pp.pp.
.pPPpPPp
.pPPPPPp
.pPPPPp.
..pPPp..
...pp...
........""", """
........
........
...y....
..yYy...
...y..y.
........
.y......
........""")
    pal = {"g": "2c6a14", "G": "58a428", "L": "a4dc58", "w": "5a4424", "p": "e06a9c", "P": "ffc4da", "y": "f0d050", "Y": "fffcd0"}
    for i, rows in enumerate(leaves):
        a = np.zeros((8, 8, 4))
        for yy, row in enumerate(rows.strip("\n").split("\n")):
            for xx, ch in enumerate(row):
                if ch in pal:
                    a[yy, xx] = (*hexa(pal[ch]), 255)
        save(a, own / f"particle/dragon_leaf_{i}.png")
    # the seed: a round pod with bright seams, inside a cage of leaves
    y, x = grid(32, 64)
    a1, a2 = x / 64 * 2 * np.pi, y / 32 * np.pi
    P = np.stack([np.cos(a1) * np.sin(a2), np.cos(a2), np.sin(a1) * np.sin(a2)], -1) * 5 + 20
    f1, f2 = cells(P, 2.6)
    seam = (f2 - f1) < 0.12
    col = np.where(seam[..., None], hexa("e8ff7c"), ramp(R("3a2410 5e3c1c 8a5e2c b08444"), np.clip(1 - f1, 0, 1) + (hashed(x, y) - 0.5) * 0.3))
    save(np.concatenate([col, np.full((32, 64, 1), 255.)], -1), own / "entity/seed.png")
    k = (a1 * 5 / np.pi) % 2 - 1
    t = y / 31
    inside, vein, edge = plant.leaf(np.clip(1 - np.abs(t * 2 - 1) * 1.02, 0, 1) * 0.5 + 0.08, k, "verdant")
    col = np.where(vein[..., None], hexa("b4e464"), ramp(R("24560e 4a9020 74bc34"), hashed(x, y) * 0.6 + 0.2))
    save(np.concatenate([col, np.where(inside & (np.abs(k) < 0.92), 255, 0)[..., None]], -1), own / "entity/seed_leaves.png")
    # brambles: bark on the left; a thorn above and a leaf below on the right
    a = np.zeros((32, 32, 4))
    y, x = grid(32, 16)
    n = hashed(x, y, x * 0 + 3)
    ring = np.sin((y + np.sin(x * 0.9) * 1.2) / 16 * 2 * np.pi * 2) > 0.72
    a[:, :16, :3] = ramp(R("20300e 38521a 56782a 7c9c40"), 0.2 + x / 24 + (n - 0.5) * 0.4) * np.where(ring, 0.66, 1)[..., None]
    a[:, :16, 3] = 255
    y, x = grid(16, 8)
    t = 1 - (y + 0.5) / 16
    thorn = np.abs(x - 3.5 - t * 1.5) < 2.9 * (1 - t) ** 0.8
    a[:16, 16:24, :3] = ramp(R("6a2430 b04a4c e8a08c fff0d8"), t + (x - 3.5) * 0.05)
    a[:16, 16:24, 3] = thorn * 255
    y, x = grid(16, 16)
    inside, vein, edge = plant.leaf(1 - (y + 0.5) / 16, (x + 0.5) / 8 - 1, "verdant")
    a[16:, 16:, :3] = np.where(vein[..., None], hexa("a4dc58"), ramp(R("24560e 4a9020 6cb430"), hashed(x, y) * 0.7 + 0.15))
    a[16:, 16:, 3] = inside * 255
    # the renderer reads the leaf from its base, at the bottom, and the thorn too
    save(a, own / "entity/bramble.png")
    y, x = grid(18, 18)
    a = np.zeros((18, 18, 4))
    for phase, tone in ((0, "24500e 4c8a20 98d048"), (np.pi, "3a2410 6e4a22 a87c40")):  # two roots that twist
        c = 8.5 + 4.2 * np.sin(y * 0.42 + phase)
        d = np.abs(x - c)
        m = (d < 1.9) & ((np.cos(y * 0.42 + phase) > -0.2) | (a[..., 3] == 0))
        a[m, :3] = ramp(R(tone), 1 - (x - c + 1.9) / 3.8)[m]
        a[m, 3] = 255
        a[m & (d > 1.2), :3] *= 0.62
    for ty, tx, s in ((3, 1, 1), (9, 16, -1), (14, 1, 1)):
        for k in range(3):
            a[ty, tx + s * k] = (*hexa("e8c8a0" if k else "fff4e0"), 255)
    save(a, own / "mob_effect/rooted.png")
    (RES / "dragon_elements/particles/dragon_leaf.json").write_text('{"textures": [' + ", ".join(f'"dragon_elements:dragon_leaf_{i}"' for i in (0, 1, 0, 1, 2, 3)) + "]}\n")


def earth_effects():
    own = RES / "dragon_elements/textures"
    bits = ("""
........
..LLg...
.LGGGg..
.LGGgg..
.gGggs..
..gss...
........
........""", """
........
........
...Lg...
..LGGg..
..gGgs..
...ss...
........
........""", """
.....W..
....WP..
...WPP..
..WPPp..
..PPp...
.PPp....
.pp.....
........""", """
........
........
...y....
..yYy.y.
...y....
.y......
.....y..
........""")
    pal = {"L": "d8b088", "G": "a87c54", "g": "7c5838", "s": "4c3424", "W": "f8e8ff", "P": "c088ff", "p": "7c3cd0", "y": "c89458", "Y": "f4d49c"}
    for i, rows in enumerate(bits):
        a = np.zeros((8, 8, 4))
        for yy, row in enumerate(rows.strip("\n").split("\n")):
            for xx, ch in enumerate(row):
                if ch in pal:
                    a[yy, xx] = (*hexa(pal[ch]), 255)
        save(a, own / f"particle/dragon_rock_{i}.png")
    # left half: rock with layers; right half: crystal, from the tip above to the foot below
    a = np.zeros((64, 64, 4))
    a[..., 3] = 255
    y, x = grid(64, 32)
    f1, f2 = cells(np.stack([x, y * 0.7, x * 0 + 4], -1), 9.0)
    n = hashed(np.floor(x), np.floor(y))
    layer = hashed(np.floor(y / 5 + 0.5 * np.sin(x / 32 * 2 * np.pi)), x * 0 + 2)
    rock = ramp(R("3a2c26 5c463a 7e6450 a08468 c4a888"), 0.25 + layer * 0.45 + (n - 0.5) * 0.22 + (0.5 - y / 64) * 0.25)
    a[:, :32, :3] = np.where((f2 - f1 < 0.06)[..., None], rock * 0.55, rock)
    side = np.floor(x / 32 * 6)
    glass = ramp(R("3a1478 6c2cc0 a05cf0 cc9cff f4e4ff"), 1 - y / 64 * 0.85 + (hashed(side, side * 0 + 1) - 0.5) * 0.3 + (n - 0.5) * 0.06)
    streak = np.abs((x * 0.8 + y * 0.45) % 17 - 8) < 0.9
    a[:, 32:, :3] = np.where(streak[..., None], hexa("fbf0ff"), glass)
    save(a, own / "entity/rock.png")
    # a broken shield
    y, x = grid(18, 18)
    a = np.zeros((18, 18, 4))
    half = np.where(y < 9, 7.0, 7.0 * np.sqrt(np.clip(1 - ((y - 9) / 8) ** 2, 0, 1)))
    m = (np.abs(x - 8.5) < half) & (y > 0) & (y < 17)
    a[m, :3] = ramp(R("6a3a18 a8642c d89a50 f4cc8c"), 0.9 - x / 22 - y / 40)[m]
    a[m, 3] = 255
    rim = m & (np.abs(x - 8.5) > half - 1.2) | m & (y < 2)
    a[rim, :3] = hexa("5a5048")
    for path in (((8, 1), (10, 4), (7, 7), (10, 10), (8, 13), (9, 17)), ((7, 7), (3, 9), (2, 11)), ((10, 10), (14, 8), (15, 6))):
        for (x0, y0), (x1, y1) in zip(path, path[1:]):
            for k in np.linspace(0, 1, 12):
                xx, yy = int(round(x0 + (x1 - x0) * k)), int(round(y0 + (y1 - y0) * k))
                a[yy, xx] = (*hexa("2a140a"), 255) if m[yy, xx] else a[yy, xx]
                if xx + 1 < 18 and m[yy, xx + 1] and a[yy, xx + 1, 0] > 60:
                    a[yy, xx + 1, :3] = hexa("ffe8b8")
    save(a, own / "mob_effect/fractured.png")
    (RES / "dragon_elements/particles/dragon_rock.json").write_text('{"textures": [' + ", ".join(f'"dragon_elements:dragon_rock_{i}"' for i in (0, 1, 0, 1, 2, 3)) + "]}\n")


def wind_effects():
    own = RES / "dragon_elements/textures"
    # gusts that curl at the end, and a feather
    for i, (turn, size) in enumerate(((0.0, 6.6), (2.1, 5.6), (4.0, 7.2))):
        y, x = grid(16, 16)
        r, a1 = np.hypot(x - 7.5, y - 7.5), np.arctan2(y - 7.5, x - 7.5)
        k = (r / size * 1.5 - (a1 + turn) / (2 * np.pi)) % 1
        m = (r < size) & (np.minimum(k, 1 - k) < 0.17) & (r > 0.6)
        fade = np.clip(1.25 - r / size, 0.25, 1)
        save(np.concatenate([ramp(R("9cd8ec d8f6fa ffffff"), fade), (m * fade * 235)[..., None]], -1), own / f"particle/dragon_gust_{i}.png")
    y, x = grid(16, 16)
    t, v = ((x - 1.5) + (14.5 - y)) / 26, ((x - 1.5) - (14.5 - y)) / 5.2
    inside, shaft, barb = wind.feather(t, v)
    col = np.where((shaft & (t < 0.9))[..., None], hexa("a8bccc"), np.where((t > 0.78)[..., None], hexa("8cc8ec"), ramp(R("d4e4ee ffffff"), 0.6 + (barb % 2) * 0.4)))
    save(np.concatenate([col, np.where((inside | shaft & (t > -0.05) & (t < 0.4)), 255, 0)[..., None]], -1), own / "particle/dragon_gust_3.png")
    # the charge: a ball of wind made of bands
    y, x = grid(32, 64)
    band = (y / 32 * 5 + 0.55 * np.sin(x / 64 * 4 * np.pi) + 0.2 * np.sin(x / 64 * 8 * np.pi + y * 0.4)) % 1
    edge = np.clip(1 - np.abs(band - 0.5) * 3.2, 0, 1)
    save(np.concatenate([ramp(R("3a9cb8 8cdce4 e8fffc ffffff"), edge), (40 + edge * 205)[..., None]], -1), own / "entity/wind_orb.png")
    # the skin of a tornado: strands that go round; both sides fit
    y, x = grid(64, 64)
    a = np.zeros((64, 64, 4))
    for k in range(9):
        slope, phase, wide = 1 if k % 3 else 2, k * 7.1, 1.1 + 1.7 * float(hashed(np.float64(k), np.float64(2)))
        d = np.abs((y - slope * x * 1.0 / 2 * 2 / 2 - phase * 1.0 + 1.5 * np.sin(x / 64 * 2 * np.pi * (1 + k % 2) + k) + 32) % 64 - 32)
        part = np.clip(1 - d / (wide * 1.8), 0, 1) * (0.55 + 0.45 * np.sin(x / 64 * 2 * np.pi + k * 1.7))
        a[..., 3] = np.maximum(a[..., 3], part)
    save(np.concatenate([ramp(R("7cc4d4 c8f0f4 ffffff"), a[..., 3]), (a[..., 3] * 235)[..., None]], -1), own / "entity/tornado.png")
    # a feather that the wind takes away
    y, x = grid(18, 18)
    a = np.zeros((18, 18, 4))
    q = wind.spiral(x - 9.5, y - 8.5, 8.2)
    a[q] = (*hexa("7cd0dc"), 255)
    t, v = ((x - 2) + (15.5 - y)) / 26.5, ((x - 2) - (15.5 - y)) / 6.4
    inside, shaft, barb = wind.feather(t, v)
    a[inside] = np.concatenate([np.where((t > 0.78)[..., None], hexa("4c9ce0"), np.where(shaft[..., None], hexa("9cb4c8"), ramp(R("d0e4f0 ffffff"), 0.5 + (barb % 2) * 0.5))), np.full((18, 18, 1), 255.0)], -1)[inside]
    solid = a[..., 3] > 0
    near = np.zeros_like(solid)
    for dy, dx in ((1, 0), (0, 1), (-1, 0), (0, -1)):
        near |= np.roll(inside, (dy, dx), (0, 1))
    a[near & ~inside] = (*hexa("24485c"), 255)
    save(a, own / "mob_effect/adrift.png")
    (RES / "dragon_elements/particles/dragon_gust.json").write_text('{"textures": [' + ", ".join(f'"dragon_elements:dragon_gust_{i}"' for i in (0, 1, 2, 0, 1, 2, 3)) + "]}\n")


def arcane_effects():
    own = RES / "dragon_elements/textures"
    light, tip, core = hexa("a848f4"), hexa("e8b0ff"), hexa("ffffff")
    # particles: two sparks with four points, a mote and two runes
    y, x = grid(16, 16)
    u, v = np.abs(x - 7.5), np.abs(y - 7.5)
    for i, size in enumerate((7.6, 5.4)):
        s = np.clip(1 - (np.sqrt(u / size) + np.sqrt(v / size)) ** 2 * 0.92, 0, 1) + np.clip(1 - np.hypot(u, v) / 2.6, 0, 1) * 0.6
        save(np.concatenate([ramp([light, tip, core], np.clip(s * 1.3, 0, 1)), np.clip(s * 640, 0, 255)[..., None]], -1), own / f"particle/dragon_star_{i}.png")
    r = np.hypot(x - 7.5, y - 7.5)
    save(np.concatenate([ramp([core, tip, light], r / 5), (np.clip(1 - r / 5.4, 0, 1) ** 1.4 * 235)[..., None]], -1), own / "particle/dragon_star_2.png")
    for i, k in enumerate((0, 3)):
        m = arcane.rune((x - 3) / 2, (y - 1) / 2, arcane.RUNES[k])
        halo = np.zeros((16, 16))
        for dy in (-1, 0, 1):
            for dx in (-1, 0, 1):
                halo = np.maximum(halo, np.roll(m, (dy, dx), (0, 1)) * (0.45 if dy and dx else 0.6))
        save(np.concatenate([np.where(m[..., None], tip, light), np.where(m, 255, halo * 130)[..., None]], -1), own / f"particle/dragon_star_{3 + i}.png")
    # the beam: strands that wind around a white heart; it fits along its length (v). Each colour of dragon has its own light
    y, x = grid(64, 32)
    across = (x - 15.5) / 16
    a = np.exp(-(across / 0.27) ** 4)
    glow = np.exp(-(across / 0.55) ** 2) * 0.75
    strands = np.zeros_like(a)
    for k in range(3):
        way = 0.56 * np.sin(y / 64 * 2 * np.pi * (1 + k % 2) + k * 2.1)
        strands = np.maximum(strands, np.exp(-((across - way) / 0.10) ** 2) * (0.6 + 0.4 * np.cos(y / 64 * 2 * np.pi * (1 + k % 2) + k * 2.1)))
    full = np.clip(a * 1.2 + glow + strands * 0.9, 0, 1) * np.clip((1 - np.abs(across)) * 4, 0, 1)
    heat = np.clip(a * 1.0 + strands * 0.5 + glow * 0.2, 0, 1)
    # the circle of runes in front of the mouth and around a dragon that wards itself
    y, x = grid(64, 64)
    u, v = x - 31.5, y - 31.5
    r, ang = np.hypot(u, v), np.degrees(np.arctan2(v, u)) % 360
    m = (np.abs(r - 30) < 0.9) | (np.abs(r - 20.5) < 0.6) | (np.abs(r - 9) < 0.7)
    for k in range(8):  # one rune in each eighth
        c = np.radians(k * 45 + 22.5)
        p, q = u * np.cos(c) + v * np.sin(c) - 25.2, -u * np.sin(c) + v * np.cos(c)
        m |= arcane.rune(q / 1.1 + 2.5, -p / 1.1 + 3.5, arcane.RUNES[k])
    for turn in (0, 45):  # two squares
        c, s = np.cos(np.radians(turn)), np.sin(np.radians(turn))
        m |= np.abs(np.maximum(np.abs(u * c + v * s), np.abs(-u * s + v * c)) - 14.2) < 0.55
    halo = np.clip(1 - np.abs(r - 25) / 9, 0, 1) * 0.30
    for color in PALETTES:
        lit, hot = hexa(arcane.PALETTES[color][6]), hexa(arcane.TIPS[color])
        deep = lit * 0.72
        save(np.concatenate([ramp([deep, lit, mix(lit, hot, 0.6), hot, core, core], heat), (full * 255)[..., None]], -1), own / f"entity/arcane_beam_{color}.png")
        save(np.concatenate([np.where(m[..., None], ramp([mix(lit, hot, 0.6), core], hashed(np.floor(ang / 15), r * 0) * 0.7), lit), np.where(m, 250, halo * 255 * (r < 31))[..., None]], -1), own / f"entity/arcane_circle_{color}.png")
        save(np.concatenate([ramp([core, hot, lit, deep], r / 28), (np.clip(1 - r / 31, 0, 1) ** 1.5 * 250)[..., None]], -1), own / f"entity/arcane_glow_{color}.png")
    # what falls into a singularity: a disc of bands that get faster and whiter towards its edge
    band = 0.5 + 0.5 * np.sin(r * 1.15 + np.radians(ang) * 2)
    fine = 0.5 + 0.5 * np.sin(r * 2.6 - np.radians(ang) * 3 + 1.3)
    s = np.clip(1 - np.abs(r - 15) / 16, 0, 1) * (0.35 + 0.45 * band + 0.3 * fine)
    inner = np.clip(1 - np.abs(r - 11.5) / 2.2, 0, 1)
    save(np.concatenate([ramp([hexa("30106c"), light, tip, core], np.clip(s * 0.85 + inner * 0.7, 0, 1)), (np.clip(s * 1.25 + inner, 0, 1) * (r > 8.5) * np.clip((31 - r) / 4, 0, 1) * 250)[..., None]], -1), own / "entity/singularity_disc.png")
    # soft light of the singularity, and the skin of the star that the dragon throws
    save(np.concatenate([ramp([tip, light, hexa("6020c8")], r / 28), (np.clip(1 - r / 31, 0, 1) ** 1.8 * 235)[..., None]], -1), own / "entity/arcane_glow.png")
    y, x = grid(32, 64)
    ang = x / 64 * 2 * np.pi
    P = np.stack([np.cos(ang) * 9, y * 0.55, np.sin(ang) * 9], -1)
    f1, f2 = cells(P, 5.0)
    k = np.clip(1 - (f2 - f1) * 3.4, 0, 1)
    save(np.concatenate([ramp([hexa("2c0c78"), light, tip, core], np.clip(k * 0.9 + (0.5 - f1) * 0.5, 0, 1)), (120 + k * 135)[..., None]], -1), own / "entity/arcane_orb.png")
    a = np.zeros((16, 16, 4))
    a[..., 3] = 255
    a[..., :3] = hexa("06020e")
    save(a, own / "entity/singularity_core.png")
    # a shield with a rune, broken in two
    y, x = grid(18, 18)
    half = 7.2 - np.clip((y - 8) / 8.5, 0, 1) ** 1.6 * 7.2
    m = (np.abs(x - 8.5) < half) & (y > 1) & (y < 17)
    a = np.zeros((18, 18, 4))
    a[m, :3] = ramp(R("3a1a80 6c34c8 a468f0 d8b0ff"), 0.95 - x / 24 - y / 34)[m]
    a[m, 3] = 255
    rim = m & (np.abs(x - 8.5) > half - 1.2) | m & (y < 3)
    a[rim, :3] = hexa("e8d8ff")
    crack = [(8, 1), (10, 4), (7, 7), (10, 10), (8, 13), (9, 17)]
    for (x0, y0), (x1, y1) in zip(crack, crack[1:]):
        for k in np.linspace(0, 1, 14):
            xx, yy = int(round(x0 + (x1 - x0) * k)), min(17, int(round(y0 + (y1 - y0) * k)))
            a[yy, xx] = (*hexa("16062c"), 255) if m[yy, xx] else a[yy, xx]
            if xx + 1 < 18 and m[yy, xx + 1] and a[yy, xx + 1, 0] > 40:
                a[yy, xx + 1, :3] = hexa("ff9cf4")
    save(a, own / "mob_effect/unwarded.png")
    (RES / "dragon_elements/particles/dragon_star.json").write_text('{"textures": [' + ", ".join(f'"dragon_elements:dragon_star_{i}"' for i in (0, 1, 2, 0, 1, 3, 2, 4)) + "]}\n")


for job in (eggs_and_scales, items, blocks, armor, globals()[E + "_effects"]):
    job()
print("done")
