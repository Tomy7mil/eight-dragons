"""Builds the arcane dragon, child of the dragon of the End, out of the lightning dragon of Ice and Fire: model of all its poses and skins.

The body comes from the lightning dragon (Ice and Fire, LGPL). Horns and spikes are replaced by the long curved horns, the blades of
the back, the sails and the forked tail of its father (tools/legend_art/dragon.py); scales, cracks full of light, stars and runes are
painted here from the position of every texel on the body. The runes have a skin of their own, which the game lights while the dragon uses magic.

usage: arcane.py <iceandfire assets dir> <output assets dir>
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

import skeleton
import tabula as tb
from earth import flat
from water import BODY, STAGE_SHADE, build, cells, cube, hashed, hexa, layout, lum_of, mix, ramp

PALETTES = {  # back, side, belly, sail near the arm, sail at the edge, horns, light, claws
    "midnight": ("13101e", "2c2440", "6a5c88", "160a2c", "6430a4", "4a3f58", "c868ff", "b4a4c0"),
    "starlight": ("6c708e", "b0b6d0", "f4f4fc", "565a86", "c8ccf2", "8c86a8", "a884ff", "f0ecfa"),
    "astral": ("081038", "1b3a88", "8ab2ea", "0a1650", "2a78dc", "4c5a84", "64ecff", "c4d4f0"),
    "nebula": ("34102c", "8a365e", "f2bcb4", "44123e", "ec6a9c", "6e4458", "ffa4ec", "f6dccc"),
}
TIPS = {"midnight": "f4c8ff", "starlight": "e4d4ff", "astral": "d8ffff", "nebula": "ffe4c4"}  # hottest part of the light
EYES = {"midnight": "f0a8ff", "starlight": "9c7cff", "astral": "a4fff4", "nebula": "ffe07c"}
STARS = {"midnight": "ffffff d080ff 8a6cff 60f0e0 ff9af0", "starlight": "ffffff ffffff c0a4ff 8cd0ff ffd0f4", "astral": "ffffff 8cf4ff 9cb4ff d8a8ff fff0b0", "nebula": "ffffff ffc8f0 ffd890 d08cff ff9cb8"}
# blades along the back: segment -> positions along z, height, how much they lean to the tail
BLADES = {"Neck3": ((-5.6, -2.6), 2, 50), "Neck2": ((-3.8, -0.6), 3, 48), "Neck1": ((-2.4,), 3, 46), "BodyUpper": ((0.4,), 3, 46), "BodyLower": ((3.6, 6.4), 3, 48),
          "Tail1": ((3.6,), 3, 50), "Tail2": ((2.2, 5.8), 2, 52), "Tail3": ((2.6, 6.4), 2, 54), "Tail4": ((3.0, 7.0), 2, 56), "Tail5": ((3.4,), 2, 58)}
FLARE = {"roar": 16, "epic": 22, "bite": 12, "blast": 14, "stream": 14, "tackle": -8, "diving": -12, "flying": -8, "flight": -6, "sleep": -10, "dead": -12}
RUNES = [[int(b, 2) for b in g.split()] for g in ("00100 01010 10001 00100 00100 01110 00100", "11111 00001 01110 01000 01010 11111 00100", "10001 01010 00100 11111 00100 01010 10001", "00100 11111 10101 10101 00100 01010 10001",
                                                  "01110 10001 10101 10001 01110 00100 01110", "10101 10101 01110 00100 11111 00100 00100", "00110 01000 11110 01001 01111 00010 01100", "11011 01010 01110 00100 01110 01010 11011")]


def chain(prefix, side, k, at, segments):
    """A horn of several pieces, each one at the end of the last. segments: (width, length, rotation x, rotation y)."""
    m, child = side == "L", None
    for i, (w, n, rx, ry) in reversed(list(enumerate(segments))):
        c = cube(f"{prefix}{'ABCDE'[i]}{side}", [w, w, n], at if i == 0 else [0.0, 0.0, segments[i - 1][1] - 0.45], [-w / 2, -w / 2, 0.0], [rx, ry * k, 0.0], m)
        c["children"], child = [child] if child else [], c
    return child


def additions(pose):
    """New cubes by the name of their parent."""
    flare = next((v for k, v in FLARE.items() if k in pose), 0)
    out = {}
    for seg, (places, h, lean) in BLADES.items():
        for i, z in enumerate(places):
            blade = cube(f"Blade{h}_{seg}{i}", [1, h, 2], [0.0, BODY[seg][1] + 0.7, z], [-0.5, -h, -1.0], [-lean + flare * 0.7, 0.0, 0.0])
            blade["children"] = [cube(f"BladeTip{h}_{seg}{i}", [1, 2, 1], [0.0, -h + 0.3, 0.1], [-0.5, -2.0, -0.5], [-12.0, 0.0, 0.0])]
            out.setdefault(seg, []).append(blade)
    head = out.setdefault("Head", [])
    for side, k in (("R", -1), ("L", 1)):
        m = side == "L"
        head += [# wide apart, so that whoever rides it sees between them
                 chain("Horn", side, k, [1.5 * k, -1.5, -2.2], ((2, 5, 31, 37), (2, 4, -8, -13), (1, 4, -14, -15), (1, 3, -13, -10))),
                 chain("LowHorn", side, k, [1.7 * k, -0.5, -1.3], ((1, 4, 14, 32), (1, 4, 14, -20))),
                 cube("ChinSpike" + side, [1, 1, 3], [1.8 * k, 1.3, -1.8], [-0.5, -0.5, 0.0], [-16.0, 36.0 * k, 0.0], m),
                 # a small sail behind the cheek
                 cube("EarSail" + side, [0, 12, 10], [1.9 * k, 0.4, -1.0], [0.0, -6.0, 0.0], [2.0 + flare * 0.3, (30.0 + flare * 1.3) * k, 12.0 * k], m)]
        for i, (seg, z, y) in enumerate((("Neck3", -3.8, 0.2), ("Neck2", -2.2, -0.6), ("Neck1", -3.0, 0.2))):
            out.setdefault(seg, []).append(cube(f"SideSpike{i}{side}", [1, 1, 3], [(BODY[seg] and (1.3, 1.8, 2.3)[i]) * k, y, z], [-0.5, -0.5, 0.0], [12.0, (38.0 + flare) * k, 0.0], m))
        for i, z in enumerate((0.8, 3.4)):  # shoulders
            out.setdefault("BodyUpper", []).append(cube(f"ShoulderHorn{i}{side}", [1, 1, 5 - i], [2.6 * k, -1.2 + i * 0.4, z], [-0.5, -0.5, 0.0], [26.0 + flare * 0.5, 34.0 * k, 0.0], m))
        out["Leg" + side] = [cube("HeelSpike" + side, [1, 1, 3], [0.0, 0.4, 1.6], [-0.5, -0.5, 0.0], [38.0, 6.0 * k, 0.0], m)]
        out["arm" + side + "2"] = [cube("ElbowSpike" + side, [1, 1, 5], [0.3 * k, -0.4, 0.8], [-0.5, -0.5, 0.0], [52.0, 4.0 * k, 0.0], m)]
        # the tail ends in a fork around a blade, with a sail on each side
        out.setdefault("Club", []).extend([chain("Fork", side, k, [0.8 * k, 0.3, 5.0], ((1, 6, 0, 34), (1, 6, 0, -50))),
                                           cube("TailSail" + side, [11, 0, 15], [0.7 * k, 0.3, -2.0], [0.0 if m else -11.0, 0.0, 0.0], [0.0, 0.0, 9.0 * k], m)])
    out["Club"].append(cube("TailBlade", [1, 2, 9], [0.0, 0.5, 8.2], [-0.5, -1.0, 0.0], [0.0, 0.0, 0.0]))
    out["Jaw"] = [cube("ChinHorn", [1, 1, 3], [0.0, 0.5, -4.2], [-0.5, -0.5, 0.0], [-34.0 - flare * 0.4, 0.0, 0.0])]
    return {k: list(v) for k, v in out.items()}


def nebula(a, b, seed):
    """Clouds: three scales of cell noise, about 0..1."""
    p = np.stack([a, b, a * 0 + seed * 9.7], -1)
    return np.clip(cells(p, 9.0)[0] * 0.55 + cells(p + 31, 4.6)[0] * 0.3 + cells(p + 57, 2.3)[0] * 0.15, 0, 1)


def sky(a, b, t, colors, tip, stars, seed):
    """The skin of a sail: night, clouds that shine more the farther they are from the arm, stars, and lines from star to star. (colour, light 0..1, colour of the light)"""
    mem0, mem1, light = colors
    cloud = nebula(a, b, seed)
    col = ramp([mem0 * 0.8, mem0, mix(mem0, mem1, 0.45), mem1, mix(mem1, light, 0.35)], np.clip(t * 0.72 + (0.52 - cloud) * 0.85, 0, 1))
    ridge = np.abs(cells(np.stack([a, b, a * 0 + seed * 5.1], -1), 7.5)[0] - 0.5)
    wisp = np.clip(1 - ridge / 0.045, 0, 1) * np.clip(t * 1.5 - 0.1, 0, 1)
    col = mix(col, light, wisp * 0.45)
    fa, fb = np.floor(a * 2), np.floor(b * 2)
    r = hashed(fa, fb, a * 0 + seed)
    star = r > 0.982
    pick = np.array(stars)[(hashed(fa, fb, a * 0 + seed + 5) * len(stars)).astype(int) % len(stars)]
    col = np.where(star[..., None], pick, col)
    lit = np.where(star, 0.55 + 0.45 * hashed(fb, fa), 0) + wisp * 0.22
    return col, np.clip(lit, 0, 1), np.where(star[..., None], pick, light)


def rune(u, v, glyph):
    """Whether a point lies on a drawing of 5 x 7."""
    x, y = np.floor(u).astype(int), np.floor(v).astype(int)
    ok = (x >= 0) & (x < 5) & (y >= 0) & (y < 7)
    rows = np.array(glyph)[np.clip(y, 0, 6)]
    return ok & ((rows >> (4 - np.clip(x, 0, 4))) & 1 == 1)


def paint(model, assets, color, stage):
    back, side, belly, mem0, mem1, horn, light, claw = (hexa(c) for c in PALETTES[color])
    tip, white = hexa(TIPS[color]), np.array([255.0] * 3)
    stars = [hexa(c) for c in STARS[color].split()]
    pale = color == "starlight"
    src = assets / "textures/entity/lightningdragon"
    read = lambda n: np.asarray(Image.open(src / f"{n}.png").convert("RGBA")).astype(float)
    base, closed, other, eyes = read(f"electric_{stage}"), read(f"electric_{stage}_sleeping"), read(f"copper_{stage}_sleeping"), read(f"electric_{stage}_eyes")
    eyes = eyes[..., 3] > 25
    shade = 1 + (STAGE_SHADE[stage] - 1) * (0.9 if color != "midnight" else 0.6)
    H, W = base.shape[:2]
    out, glow, runes, spots = (np.zeros((H, W, 4)) for _ in range(4))
    lum = lum_of(closed)
    fixed = (np.abs(closed - other).sum(-1) < 8) & (closed[..., 3] > 25)  # what does not change with the colour
    mouth = fixed & (closed[..., 0] > closed[..., 1] * 1.7)
    bone = fixed & ~mouth & (lum > 105)
    done = np.zeros((H, W), bool)
    for c, face, px, py, pos, n, local in tb.texels(model):
        name = c["name"]
        h, w = pos.shape[:2]
        if py < 0 or px < 0:
            continue
        sl = (slice(py, py + h), slice(px, px + w))
        if done[sl].all():
            continue
        done[sl] = True
        dims, off = c["dimensions"], c["offset"]
        x, y, z = (local[..., i] for i in range(3))
        P = np.stack([np.abs(pos[..., 0]), pos[..., 1], pos[..., 2]], -1)
        noise = hashed(np.floor(P[..., 0] * 2), np.floor(P[..., 1] * 2), np.floor(P[..., 2] * 2))
        alpha, lit, hot, sign, extra = np.full((h, w), 255.0), np.zeros((h, w)), np.broadcast_to(light, (h, w, 3)), np.zeros((h, w)), np.zeros((h, w))
        kind = name[:-1] if name[-1] in "LR" else name
        if "Sail" in kind:
            # a fan of skin between three or four rays
            if kind == "EarSail":
                a, b, L, rays = z, y, 9.6, (-34, -11, 12, 33)
            else:
                a, b, L, rays = z, np.abs(x), 14.4, (12, 27, 42)
            r, ang = np.hypot(a, b), np.degrees(np.arctan2(b, a))
            gaps = [(p, q) for p, q in zip(rays, rays[1:])]
            reach = np.zeros_like(r)
            for p, q in gaps:
                s = np.clip((ang - p) / (q - p), 0, 1)
                reach = np.where((ang >= p) & (ang <= q), L * (1 - 0.20 * np.sin(s * np.pi)), reach)
            ray = np.min([np.abs(ang - p) * np.pi / 180 * r for p in rays], 0) < np.clip(0.055 * r + 0.12, 0, 0.5)
            ray &= r < L - 0.1
            inside = (r < reach) | ray
            t = r / L
            col, lit, hot = sky(a, b, t * 0.9 + 0.3, (mem0, mem1, light), tip, stars, 3 if kind == "EarSail" else 8)
            rim = inside & (r > reach - 0.75) & ~ray
            col = np.where(rim[..., None], mix(col, light, 0.7), col)
            lit = np.where(rim, 0.7, lit)
            bones = ramp([back, mix(horn, back, 0.4), horn, light], t)
            col = np.where(ray[..., None], bones, col)
            lit = np.where(ray, np.clip(t * 6 - 5, 0, 0.8), lit)
            hot = np.where(ray[..., None], tip, hot)
            alpha = np.where(inside, 255, 0)
        elif kind.startswith(("Horn", "LowHorn", "ChinSpike", "ChinHorn", "SideSpike", "ShoulderHorn", "HeelSpike", "ElbowSpike", "Fork", "TailBlade", "Blade")):
            if kind.startswith("BladeTip"):
                t = 0.62 + 0.38 * np.clip(-y / dims[1], 0, 1)
            elif kind.startswith("Blade"):
                t = np.clip(-y / dims[1], 0, 1) * 0.58
            else:
                start, total = {"HornA": (0, 14.6), "HornB": (4.5, 14.6), "HornC": (8, 14.6), "HornD": (11.6, 14.6), "LowHornA": (0, 7.5), "LowHornB": (3.5, 7.5), "ForkA": (0, 11.5), "ForkB": (5.5, 11.5)}.get(kind, (0, dims[2]))
                t = np.clip((z + start) / total, 0, 1)
            ring = ((t * (16 if kind.startswith("Horn") else 9) + (x + y) * 0.12) % 1) < 0.30
            col = ramp([mix(back, horn, 0.35), horn, mix(horn, claw, 0.5), claw], t * 1.35) * np.where(ring, 0.74, 1.0)[..., None] * (0.93 + 0.12 * noise)[..., None]
            shine = np.clip((t - 0.62) / 0.3, 0, 1)
            hot = mix(np.broadcast_to(light * 0.8, col.shape), tip, np.clip((t - 0.72) * 3.6, 0, 1) * (0.9 if kind.startswith("Horn") else 0.35)) * np.where(ring, 0.70, 1.0)[..., None]
            col = mix(col, hot, shine)
            lit = np.where(shine > 0.2, 0.30 + 0.7 * shine, 0)
        else:
            L = lum[sl]
            alpha = closed[sl][..., 3]
            ok = (alpha > 25) & ~fixed[sl]
            mean = L[ok].mean() if ok.any() else 1
            relief = np.clip(L / max(mean, 1), 0.70, 1.30)
            f1, f2 = cells(P * (1, 1, 0.8) + 5, 5.6)
            crack = (f2 - f1 < 0.055) & (nebula(P[..., 1] + P[..., 0], P[..., 2], 2) < (0.44 if not pale else 0.38))
            if name in BODY:
                d = np.clip((y - off[1]) / dims[1], 0, 1)
                d = np.where(face == "top", 0.0, np.where(face == "bottom", 1.0, d))
                s = BODY[name][0] + z
                col = ramp([back, mix(back, side, 0.45), mix(back, side, 0.8), side, mix(side, belly, 0.45), belly], d * 0.88 + 0.08 + (noise - 0.5) * 0.09)
                if face == "bottom" or (d > 0.80).any() and name not in ("Head", "HeadFront", "Jaw"):  # plates under it
                    plate = (face == "bottom") | (d > 0.80)
                    step = (z * 0.62) % 1
                    col = np.where(plate[..., None], mix(side, belly, 0.35 + 0.65 * step) * np.where(step < 0.2, 0.62, 1.0)[..., None], col)
                    crack &= ~plate
                if face not in ("bottom",):  # big scales, one over the other
                    across = y if face in ("east", "west") else x
                    row = np.floor(z * 0.62)
                    q = np.hypot(((z * 0.62) % 1 - 0.12) * 1.05, ((across * 0.60 + (row % 2) * 0.5) % 1 - 0.5) * 1.45)
                    plates = d <= 0.80
                    tone = 0.90 + 0.24 * hashed(row, np.floor(across * 0.60 + (row % 2) * 0.5), row * 0 + 3)
                    col = np.where(plates[..., None], col * tone[..., None] * np.where(q > 0.80, 0.76 if pale else 0.60, np.where(q > 0.60, 1.10 if pale else 1.42, 1.0))[..., None], col)
                    dust = plates & (hashed(np.floor(P[..., 2] * 2), np.floor(P[..., 1] * 2), np.floor(P[..., 0] * 2) + 9) > 0.988)
                    col = np.where(dust[..., None], mix(np.broadcast_to(light, col.shape), white, 0.5), col)
                    lit = np.where(dust, 0.8, lit)
                if name in ("Head", "HeadFront"):
                    crack &= d > 0.3
                    if name == "Head" and face == "top":  # a mark on the forehead
                        hit = (np.abs(np.abs(x) + np.abs(z + 2.6) * 0.62 - 1.0) < 0.26) | (np.hypot(x, (z + 2.6) * 0.8) < 0.36)
                        sign = np.where(hit, 1.0, sign)
                if name in ("Neck1", "Neck2", "BodyUpper", "BodyLower", "Tail1", "Tail2", "Tail3") and face in ("east", "west"):
                    size = 0.5  # one texel for each stroke of the rune
                    where = {"BodyUpper": 1.2, "BodyLower": 0.9, "Neck1": 0.8, "Neck2": 0.6, "Tail1": 0.5, "Tail2": 0.2, "Tail3": -0.3}[name]
                    count = max(1, int(dims[2] // 3.4))
                    for i in range(count):
                        z0 = off[2] + dims[2] * (i + 0.5) / count - 1.25
                        sign = np.where(rune((z - z0) / size, (y - where + 1.0) / size, RUNES[(i * 3 + len(name) + int(name[-1] if name[-1].isdigit() else 4)) % len(RUNES)]), 1.0, sign)
                relief = 1 + (relief - 1) * 0.6
            elif name.startswith("membrane"):
                small = name[-1] == "6"
                have = alpha > 25
                last = np.where(have, y, -99).max(0, keepdims=True) if face in ("west", "east") else y * 0 + dims[1]
                near = np.repeat(last, h, 0) - y
                t = np.clip((y - off[1]) / dims[1], 0, 1)
                col, lit, hot = sky(y, z, t, (mem0, mem1, light), tip, stars, 14)
                rim = have & (near < 1.1) & (not small)
                col = np.where(rim[..., None], mix(col, light, 0.75), col)
                lit = np.where(rim, 0.75, lit)
                extra = np.where((t > 0.35) & have, np.clip(1.1 - np.abs(((t * 3.2 + 0.25 * np.sin(z * 0.7)) % 1) - 0.5) * 7, 0, 1), 0)
                relief = 1 + (relief - 1) * 0.35
                crack = crack & False
                if not small and dims[1] > 28:  # three great runes on the sail
                    for i, y0 in enumerate((0.30, 0.52, 0.74)):
                        sign = np.where(rune((z - off[2] - 6.5) / 1.0, (y - off[1] - dims[1] * y0 + 3.5) / 1.0, RUNES[i * 2 + 1]) & have, 1.0, sign)
            else:
                t = np.clip((y - off[1]) / max(dims[1], 1), 0, 1)
                limb = name.startswith(("arm", "finger"))
                col = ramp([back, mix(back, side, 0.5), side, mix(side, horn, 0.6)], (0.25 if limb else 0.40) + t * 0.4 + (noise - 0.5) * 0.14)
                q = np.hypot((y * 0.66) % 1 - 0.1, ((z * 0.8 + (np.floor(y * 0.66) % 2) * 0.5) % 1 - 0.5) * 1.4)
                edge = 0.88 if name.startswith('finger') else 0.82 if pale else 0.72
                col = col * np.where(q > 0.80, edge, np.where(q > 0.62, 1.12, 1.0))[..., None]
                relief = 1 + (relief - 1) * 0.6
                crack &= not name.startswith(("Toe", "Claw", "finger"))
                if name.startswith(("Thigh", "arm")) and face in ("west", "east") and dims[2] >= 3:
                    for i in range(1 if name.startswith("Thigh") else dims[1] // 5):
                        sign = np.where(rune((z - off[2] - dims[2] / 2 + 1.25) / 0.5, (y - off[1] - 1.4 - i * 4.6) / 0.5, RUNES[(i + len(name) + int(name[-1] == "2") * 3) % len(RUNES)]), 1.0, sign)
                if name.startswith("finger"):
                    lit = np.where(t > 0.9, 0.0, lit)
            col = col * relief[..., None]
            sign = np.where(fixed[sl], 0, sign)
            crack = crack & ~fixed[sl] & (sign == 0)
            around = (f2 - f1 < 0.12) & ~crack & ~fixed[sl] & (nebula(P[..., 1] + P[..., 0], P[..., 2], 2) < 0.42) if not name.startswith("membrane") else crack
            col = np.where(around[..., None], mix(col, light, 0.22), col)
            col = np.where(crack[..., None], mix(np.broadcast_to(light, col.shape), tip, 0.35), col)
            lit = np.where(crack, 1.0, lit)
            hot = np.where(crack[..., None], mix(np.broadcast_to(light, col.shape), tip, 0.35), hot)
            col = np.where(bone[sl][..., None], claw * (0.55 + 0.5 * (L / 220))[..., None] / shade, col)
            col = np.where(mouth[sl][..., None], mix(closed[sl][..., :3], light, 0.35) * 0.8 / shade, col)
            lit = np.where(bone[sl], 0, lit)
        # a rune that sleeps is only a scratch, a bit lighter than the scales
        col = np.where((sign > 0)[..., None], mix(col, light, 0.30 if not pale else 0.42), col)
        col = np.clip(col * shade, 0, 255)
        on = alpha > 25
        lit = np.where(on, lit, 0)
        col = np.where((lit > 0.45)[..., None], mix(col, hot, lit), col)
        out[sl] = np.concatenate([col, alpha[..., None]], -1)
        glow[sl] = np.concatenate([hot, (lit * (170.0 + 17 * (stage - 1)))[..., None]], -1)
        full = (sign > 0) & on
        runes[sl] = np.concatenate([mix(np.broadcast_to(light, (h, w, 3)), tip, 0.45), np.where(full, 255.0, 0)[..., None]], -1)
        spots[sl] = np.concatenate([np.broadcast_to(light, (h, w, 3)), (np.where(on, extra, 0) * 90)[..., None]], -1)
    asleep = out.copy()
    changed = (np.abs(base - closed).sum(-1) > 12) & (base[..., 3] > 25)
    iris = hexa(EYES[color])
    out[changed & (lum_of(base) < 45)] = (8, 4, 14, 255)
    out[eyes] = (*iris, 255)
    eye = np.zeros((H, W, 4))
    eye[eyes] = (*iris, 255)
    return {k: Image.fromarray(v.clip(0, 255).round().astype("uint8"), "RGBA") for k, v in dict(body=out, sleeping=asleep, eyes=eye, glow=glow, male=spots, runes=runes).items()}


def models(assets, poses=None):
    src = assets / "models/tabula/lightningdragon"
    poses = {p.stem.replace("lightningdragon_", ""): tb.load(p) for p in sorted(src.glob("*.tbl")) if poses is None or p.stem.replace("lightningdragon_", "") in poses}
    kw = dict(additions=additions, title="Arcane_Dragon", drop=("spike", "Horn"))
    uv = layout(build(poses["ground"], "ground", **kw), assets, lambda pose: flat(additions(pose)))
    return {k: build(m, k, uv, **kw) for k, m in poses.items()}, uv


def main(assets, target):
    made, uv = models(assets)
    tdir, mdir = target / "textures/entity/arcanedragon", target / "models/tabula/arcanedragon"
    tdir.mkdir(parents=True, exist_ok=True)
    mdir.mkdir(parents=True, exist_ok=True)
    skin = None
    for color in PALETTES:
        for stage in range(1, 6):
            t = paint(made["ground"], assets, color, stage)
            for suffix, k in (("", "body"), ("_sleeping", "sleeping"), ("_eyes", "eyes"), ("_glow", "glow"), ("_runes", "runes")):
                t[k].save(tdir / f"{color}_{stage}{suffix}.png", optimize=True)
            if stage == 3:
                t["male"].save(tdir / f"male_{color}.png", optimize=True)
            skin = skin or t["body"]
    for stage in range(1, 6):
        skeleton.paint("arcane", made["ground"], uv, assets / f"textures/entity/lightningdragon/lightning_skeleton_{stage}.png").save(tdir / f"arcane_skeleton_{stage}.png", optimize=True)
    for k, m in made.items():
        tb.save(m, mdir / f"arcanedragon_{k}.tbl", skin)
    print(len(made), "poses,", len(uv), "new parts")


if __name__ == "__main__":
    main(Path(sys.argv[1]), Path(sys.argv[2]))
