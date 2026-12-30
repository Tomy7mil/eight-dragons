"""Builds the plant dragon out of the walking dragon of Ice and Fire: model of all its poses and skins.

The body comes from the fire dragon (Ice and Fire, LGPL). Horns and spikes are replaced by antlers of wood, leaves
along the back, flowers, hanging moss and vines; the skin keeps only the relief of the scales, and bark, moss,
leaves and flowers are painted here from the position of every texel on the body.

usage: plant.py <iceandfire assets dir> <output assets dir>
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

import skeleton
import tabula as tb
from water import BODY, STAGE_SHADE, build, cells, cube, hashed, hexa, layout, lum_of, mix, ramp

PALETTES = {  # back (bark), side, belly, membrane near the arm, membrane at the edge, leaves, light, claws
    "verdant": ("2b2414", "3f5a22", "b9b472", "24521c", "6fae34", "4f9a2c", "f6ff8a", "c9b98a"),
    "blossom": ("3a2230", "7a4a5c", "f2d3d0", "8a2f5e", "f49ac0", "f58cb8", "fff0c0", "ead8c8"),
    "autumn": ("33190f", "7c3a16", "e6b56a", "8c2412", "f0932a", "e8641c", "ffe27a", "d8b88a"),
    "fungal": ("1c1826", "3c3358", "a79ab8", "2c1c50", "7a4cc0", "8e4fd0", "5cffd2", "b8b0c4"),
}
FLOWERS = {  # petal at the base, petal, heart
    "verdant": ("d8c84a", "fffbe8", "f2a51e"), "blossom": ("c02a6a", "ffd0e2", "ffd84a"),
    "autumn": ("a01c10", "ffb52e", "5c2a10"), "fungal": ("123c4a", "49e0c8", "e8fff6"),
}
EYES = {"verdant": "ffd23c", "blossom": "ff5fa8", "autumn": "ffc23c", "fungal": "5cffd2"}
# leaves on the back: segment -> positions along z, and size
LEAVES = {"Neck3": ((-5.5, -2.5), 5), "Neck2": ((-3.5, -0.8), 6), "Neck1": ((-2.8,), 7), "BodyLower": ((2.0, 5.0), 9), "Tail1": ((2.2, 5.0), 8),
          "Tail2": ((2.0, 5.2), 7), "Tail3": ((1.8, 5.0, 8.0), 6), "Tail4": ((2.0, 5.2, 7.8), 5), "Tail5": ((2.0, 5.0), 5)}
FLARE = {"roar": 22, "epic": 26, "bite": 14, "blast": 14, "stream": 16, "tackle": -8, "diving": -10, "flying": -6, "sleep": -12, "dead": -14}


def additions(pose):
    """New cubes by the name of their parent."""
    flare = next((v for k, v in FLARE.items() if k in pose), 0)
    out = {}
    for seg, (places, size) in LEAVES.items():
        top = BODY[seg][1]
        for i, z in enumerate(places):
            for side, k in (("R", -1), ("L", 1)):
                out.setdefault(seg, []).append(cube(f"Leaf{size}_{seg}{i}{side}", [0, size, 5], [0.55 * k, top + 0.5, z], [0.0, -size, -2.5],
                                                    [-38.0 + flare * 0.5, 10.0 * k, (26.0 + flare * 0.6) * k], side == "L"))
    head = out.setdefault("Head", [])
    for side, k in (("R", -1), ("L", 1)):
        m = side == "L"
        # antler: a trunk that goes up and back, two branches and their leaves
        trunk = cube("AntlerA" + side, [1, 2, 7], [1.35 * k, -1.7, -2.2], [-0.5, -1.0, 0.0], [34.0, 26.0 * k, 0.0], m)
        high = cube("AntlerB" + side, [1, 1, 7], [0.0, -0.3, 6.4], [-0.5, -0.5, 0.0], [26.0, -20.0 * k, 0.0], m)
        fork = cube("AntlerC" + side, [1, 1, 5], [0.0, -0.6, 3.6], [-0.5, -0.5, 0.0], [48.0, 34.0 * k, 0.0], m)
        twig = cube("AntlerD" + side, [1, 1, 4], [0.0, -0.2, 3.4], [-0.5, -0.5, 0.0], [44.0, 24.0 * k, 0.0], m)
        low = cube("AntlerE" + side, [1, 1, 4], [0.6 * k, 0.2, 1.6], [-0.5, -0.5, 0.0], [-14.0, 40.0 * k, 0.0], m)
        for branch, z, name in ((high, 6.2, "F"), (fork, 4.6, "G"), (twig, 3.4, "H"), (low, 3.6, "I")):
            branch["children"] = [cube(f"Sprig{name}{side}", [0, 6, 6], [0.0, 0.0, z], [0.0, -3.0, -1.5], [0.0, 0.0, 28.0 * k], m),
                                  cube(f"Spray{name}{side}", [6, 0, 6], [0.0, 0.0, z], [-3.0, 0.0, -1.5], [0.0, 0.0, 28.0 * k], m)]
        high["children"].append(twig)
        trunk["children"] = [high, fork, low]
        head += [trunk, cube("EarLeaf" + side, [0, 5, 9], [2.1 * k, -0.4, -1.4], [0.0, -2.5, 0.0], [8.0, (46.0 + flare) * k, 12.0 * k], m),
                 cube("CheekLeaf" + side, [0, 4, 6], [2.1 * k, 1.2, -1.6], [0.0, -2.0, 0.0], [-18.0, (34.0 + flare) * k, -16.0 * k], m)]
        out["Thigh" + side] = [cube("ThighVine" + side, [0, 9, 5], [1.62 * k, 0.8, 0.0], [0.0, 0.0, -2.5], [0.0, 0.0, -5.0 * k], m)]
        out["arm" + side + "1"] = [cube("ArmVine" + side, [0, 9, 5], [0.0, 2.6, 1.9], [0.0, 0.0, 0.0], [0.0, 0.0, 0.0], m),
                                   cube("ShoulderBloom" + side, [7, 0, 7], [1.4 * k, 0.4, -0.6], [-3.5, 0.0, -3.5], [18.0, 0.0, 78.0 * k], m)]
    head.append(cube("BrowBloom", [6, 0, 6], [0.0, -3.1, -1.9], [-3.0, 0.0, -3.0], [-14.0, 0.0, 0.0]))
    head.append(cube("BrowHeart", [2, 1, 2], [0.0, -3.2, -1.9], [-1.0, -0.7, -1.0], [-14.0, 0.0, 0.0]))
    out["Jaw"] = [cube("Beard", [0, 6, 6], [0.0, 0.6, 0.0], [0.0, 0.0, -5.6], [4.0, 0.0, 0.0])]
    out["Neck1"] += [cube("NeckMoss", [0, 5, 6], [0.0, 3.6, 0.0], [0.0, 0.0, -5.0], [0.0, 0.0, 0.0])]
    # the tail ends in a great flower
    out["Club"] = [cube("TailBloomA", [15, 15, 0], [0.0, 0.7, 7.4], [-7.5, -7.5, 0.0], [0.0, 0.0, 0.0]),
                   cube("TailBloomB", [11, 11, 0], [0.0, 0.7, 8.6], [-5.5, -5.5, 0.0], [0.0, 0.0, 36.0]),
                   cube("TailHeart", [3, 3, 3], [0.0, 0.7, 7.6], [-1.5, -1.5, 0.0], [0.0, 0.0, 45.0])]
    return {k: list(v) for k, v in out.items()}


# ---------------------------------------------------------------- shapes

def flat(add):
    """The new cubes without their children, for the layout."""
    out = {}
    for parent, cubes in add.items():
        todo = list(cubes)
        while todo:
            c = todo.pop()
            todo += c["children"]
            out.setdefault(parent, []).append(c)
    return out


def leaf(t, w, color):
    """t from the stem 0 to the tip 1, w across -1..1: (inside, on a vein, near the edge)."""
    if color == "autumn":  # lobes of maple
        half = 0.95 * np.sin(np.clip(t * 1.02, 0, 1) * np.pi) ** 0.55 * (0.62 + 0.38 * np.abs(np.cos(t * 8.6)))
        vein = np.abs((np.abs(w) - (t * 4 % 1.33) * 0.9)) < 0.13
    elif color == "fungal":  # shelf mushroom
        half = 0.98 * np.clip(1.06 - (2 * t - 1) ** 4, 0, 1) ** 0.5
        vein = np.abs((w * 3.1) % 1 - 0.5) < 0.16
    elif color == "blossom":  # round petal with a notch
        half = np.minimum(0.96 * np.clip(t * 1.9, 0, 1) ** 0.7, 1) * np.where((t > 0.88) & (np.abs(w) < 0.22), 0, 1) * np.where(t > 0.9, 0.72, 1)
        vein = np.abs(np.abs(w) - 0.5 * t) < 0.09
    else:
        half = 0.94 * np.sin(np.clip(t * 0.98 + 0.02, 0, 1) ** 0.8 * np.pi) ** 0.8
        vein = np.abs(((np.abs(w) * 0.55 + (1 - t)) * 5.2) % 1 - 0.5) < 0.12
    middle = np.abs(w) < 0.16
    return (np.abs(w) < half) | (middle & (t < 0.3)), vein | (middle & (t < 0.9)), np.abs(w) > half - 0.3


def bloom(x, z, radius, color, petals=5, turn=0.0):
    """(inside, distance 0..1, edge of a petal) of a flower seen from above."""
    r, a = np.hypot(x, z) / radius, np.arctan2(z, x) + turn
    if color == "fungal":
        petals = 9
    k = np.cos(a * petals)
    size = 0.70 + 0.28 * np.abs(np.cos(a * petals / 2)) ** (0.6 if color != "autumn" else 1.6)
    if color == "fungal":
        size = 0.93 + 0.05 * k
    if color == "blossom":
        size = size - 0.10 * (np.abs(np.cos(a * petals / 2)) > 0.985)
    return r < size, r, np.abs(np.cos(a * petals / 2)) < 0.24


def paint(model, assets, color, stage):
    back, side, belly, mem0, mem1, leaves, light, claw = (hexa(c) for c in PALETTES[color])
    petal0, petal1, heart = (hexa(c) for c in FLOWERS[color])
    fire = assets / "textures/entity/firedragon"
    base, closed, eyes = (np.asarray(Image.open(fire / f"gray_{stage}{s}.png").convert("RGBA")).astype(float) for s in ("", "_sleeping", "_eyes"))
    red = np.asarray(Image.open(fire / f"red_{stage}_sleeping.png").convert("RGBA")).astype(float)
    green = np.asarray(Image.open(fire / f"green_{stage}_sleeping.png").convert("RGBA")).astype(float)
    eyes = eyes[..., 3] > 25
    shade = STAGE_SHADE[stage]
    H, W = base.shape[:2]
    out, glow, spots = np.zeros((H, W, 4)), np.zeros((H, W, 4)), np.zeros((H, W, 4))
    lum = lum_of(closed)
    fixed = (np.abs(red - green).sum(-1) < 8) & (np.abs(red - closed).sum(-1) < 30) & (closed[..., 3] > 25)  # what does not change with the colour
    mouth = fixed & (red[..., 0] > red[..., 1] * 2.2)
    bone = fixed & ~mouth
    done = np.zeros((H, W), bool)
    old = min(stage / 4, 1)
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
        alpha, lit, extra = np.full((h, w), 255.0), np.zeros((h, w)), np.zeros((h, w))
        dark = mix(back, leaves, 0.45)
        pale = mix(leaves, light, 0.45)
        kind = name.rstrip("LR")
        if kind.startswith("Leaf") or kind in ("EarLeaf", "CheekLeaf"):
            if kind.startswith("Leaf"):
                t, q, seed = -y / dims[1], z / (dims[2] / 2), float(sum(map(ord, kind)) % 9)
            else:
                t, q, seed = z / dims[2], (y - off[1] - dims[1] / 2) / (dims[1] / 2), 3.0
            inside, vein, edge = leaf(t, q, color)
            hue = {"autumn": [mix(leaves, back, 0.35), leaves, mix(leaves, light, 0.5)][int(seed) % 3] if stage > 1 else leaves}.get(color, leaves)
            col = ramp([mix(back, hue, 0.35), hue, mix(hue, light, 0.28)], t * 0.95 + (noise - 0.5) * 0.12)
            col = np.where(vein[..., None], mix(col, light if color == "fungal" else pale, 0.55 if color == "fungal" else 0.4), col)
            col = np.where((edge & ~vein)[..., None], col * 0.82, col)
            alpha = np.where(inside, 255, 0)
            if color == "fungal":
                lit = np.where(inside & (t > 0.86), 1, 0)
            extra = np.where(inside & edge, 0.8, 0)
        elif kind.startswith("Antler"):
            along = z + {"A": 0, "B": 7, "C": 4, "D": 12, "E": 2}[kind[-1]]
            bark = (np.sin(along * 2.2 + x * 3) > 0.55) | (hashed(np.floor(along * 1.0), np.floor(x * 2), np.floor(y * 2)) > 0.8)
            wood = ramp([mix(back, belly, 0.18), mix(back, belly, 0.42), mix(back, belly, 0.55)], along / 15)
            col = wood * np.where(bark, 0.72, 1.0)[..., None]
            moss = (face == "top") & (noise > 0.45) & (along < 11)
            col = np.where(moss[..., None], leaves * 0.8, col)
        elif kind.startswith(("Sprig", "Spray")):
            u = (y if kind.startswith("Sprig") else x)
            v = z + 1.5
            r = np.hypot(u, v - 3)
            clump = hashed(np.floor(u * 1.0) + 7, np.floor(v * 1.0), u * 0 + ord(kind[-1]))
            twig = (np.abs(u) < 0.3) & (v < 4) | (np.abs(np.abs(u) - (v - 1.5) * 0.8) < 0.3) & (v > 1.4) & (v < 4.6)
            inside = (r < 2.95) & (clump > 0.30 + 0.08 * (r > 2.2)) | twig
            col = ramp([mix(back, leaves, 0.6), leaves, pale], clump * 1.15 - 0.25 + (noise - 0.5) * 0.3)
            flower = (clump > 0.86) & (r < 2.7)
            col = np.where(flower[..., None], petal1, col)
            col = np.where((twig & ~flower)[..., None], mix(back, belly, 0.3), col)
            alpha = np.where(inside, 255, 0)
            lit = np.where(flower & (color == "fungal"), 1, 0)
            extra = np.where(flower, 1, 0)
        elif kind in ("BrowBloom", "ShoulderBloom", "TailBloomA", "TailBloomB"):
            u, v = (x, z) if dims[1] == 0 else (x, y)
            inside, r, gap = bloom(u, v, dims[0] / 2, color, turn=0.9 if kind == "TailBloomB" else 0.0)
            col = ramp([heart, mix(petal0, petal1, 0.2), mix(petal0, petal1, 0.7), petal1], r * 1.25)
            col = np.where(gap[..., None] & (r > 0.25)[..., None], col * 0.74, col)
            if face in ("bottom", "front"):
                col = mix(col, leaves * 0.7, np.clip(1 - r, 0, 1) * 0.6)
            alpha = np.where(inside, 255, 0)
            lit = np.where(inside & (color == "fungal") & (r > 0.72), 1, 0) + np.where(inside & (r < 0.2), 1, 0)
        elif kind in ("BrowHeart", "TailHeart"):
            col = np.where((hashed(np.floor(x * 2), np.floor(y * 2), np.floor(z * 2)) > 0.55)[..., None], heart, heart * 0.72)
            lit = np.where(hashed(np.floor(x * 2) + 5, np.floor(y * 2), np.floor(z * 2)) > 0.6, 1, 0)
        elif kind in ("Beard", "NeckMoss", "ThighVine", "ArmVine"):
            a, b = z - off[2], y - off[1]
            strand = np.floor(a * 1.0 + 0.25 * np.sin(b * 1.3))
            long = dims[1] * (0.35 + 0.62 * hashed(strand, strand * 0 + ord(kind[0]), strand * 0 + 2))
            if kind == "Beard":
                long *= np.clip(1.15 - np.abs(a / dims[2] - 0.45) * 1.3, 0.2, 1)
            gap = hashed(strand, strand * 0 + ord(kind[1]), strand * 0 + 8) < (0.15 if kind == "Beard" else 0.36)
            node = hashed(strand, np.floor(b), strand * 0 + 4) > 0.45
            thin = (a * 1.0 + 0.25 * np.sin(b * 1.3)) % 1 < np.where(node, 1.0, 0.5)
            col = ramp([mix(back, leaves, 0.55), leaves * 0.85, pale], b / dims[1] + (noise - 0.5) * 0.4)
            tip = (long - b < 1.0) & (long > dims[1] * 0.6) & (kind != "Beard")
            col = np.where(tip[..., None], petal1, col)
            alpha = np.where((b < long) & ~gap & thin, 255, 0)
            lit = np.where(tip & (color == "fungal"), 1, 0)
        else:
            L = lum[sl]
            alpha = closed[sl][..., 3]
            ok = (alpha > 25) & ~fixed[sl]
            mean = L[ok].mean() if ok.any() else 1
            relief = np.clip(L / max(mean, 1), 0.7, 1.3)
            f1, f2 = cells(P, 2.2)
            if name in BODY:
                d = np.clip((y - off[1]) / dims[1], 0, 1)
                d = np.where(face == "top", 0.0, np.where(face == "bottom", 1.0, d))
                s = BODY[name][0] + z
                around = d * dims[1] + (np.abs(x) if face == "top" else 0)
                # bark: long cracks along the body
                crack = np.abs(np.sin(around * 2.4 + 0.8 * np.sin(s * 0.7) + 1.1 * np.sin(s * 0.31 + 2)))
                ring = hashed(np.floor(s / 1.6), np.floor(around * 1.2))
                col = ramp([back, mix(back, side, 0.6), side, mix(side, belly, 0.6), belly], d * 0.95 + (noise - 0.5) * 0.12)
                if face == "bottom":
                    relief = 0.84 + 0.16 * (z % 1 < 0.5) + (noise - 0.5) * 0.08
                else:
                    col = col * np.where((crack < 0.24) & (ring > 0.25), 0.66, 1.0)[..., None]
                    # moss that covers the back in patches, more with the years
                    m1, _ = cells(P + 31, 3.4)
                    moss = (m1 < 0.40 + 0.22 * old - d * 0.55) & (noise > 0.12)
                    tuft = ramp([leaves * 0.55, leaves * 0.85, mix(leaves, light, 0.25)], noise)
                    col = np.where(moss[..., None], tuft, col)
                    relief = np.where(moss, 1, relief)
                    if name not in ("Jaw", "HeadFront", "Head"):  # small flowers in the moss
                        g1, _ = cells(P + 11, 3.0)
                        tiny = (g1 < 0.13) & (d < 0.6)
                        rim = (g1 < 0.25) & (d < 0.6)
                        col = np.where(rim[..., None], petal1, col)
                        col = np.where(tiny[..., None], heart, col)
                        lit = np.where(tiny & (stage > 1), 1, 0)
                        relief = np.where(rim, 1, relief)
            elif name.startswith("membrane"):
                # a leaf: thick nerve along the finger and side nerves that open towards the edge
                t = np.clip((y - off[1]) / dims[1], 0, 1)
                q = np.clip(np.abs(z) / dims[2], 0, 1)
                main = np.abs(z - 0.45 * (y - off[1]) * dims[2] / dims[1]) < 0.55
                k = ((y - off[1]) * 0.30 - np.abs(z - 0.45 * (y - off[1]) * dims[2] / dims[1]) * 0.42)
                vein = np.abs(k - np.round(k)) < 0.075
                f1, f2 = cells(np.stack([y * 0, y, z], -1), 3.0)
                net = (f2 - f1) < 0.07
                col = ramp([mem0, mix(mem0, mem1, 0.4), mix(mem0, mem1, 0.75), mem1], t * 0.8 + q * 0.3 + (noise - 0.5) * 0.1)
                col = np.where(net[..., None], col * 0.88, col)
                col = np.where((vein | main)[..., None], mix(col, pale, 0.55), col)
                blot = (f1 < 0.2) & (t > 0.35)
                col = np.where(blot[..., None], mix(col, mem0, 0.5) if color != "fungal" else mix(col, light, 0.45), col)
                extra = np.where((t > 0.4) & (f1 < 0.2), 1.0, np.where((t > 0.4) & (f1 < 0.3), 0.6, 0))
                relief = np.clip(relief, 0.86, 1.14)
            else:
                t = np.clip((y - off[1]) / max(dims[1], 1), 0, 1)
                limb = name.startswith(("arm", "finger"))
                a, b = (mix(back, side, 0.45), mix(back, side, 0.8)) if limb else (side, mix(back, side, 0.35))
                col = ramp([a, b], t + (noise - 0.5) * 0.2)
                crack = np.abs(np.sin((x + z) * 2.9 + 0.7 * np.sin(y * 0.6)))
                col = col * np.where((crack < 0.26) & (hashed(np.floor(y / 1.7), np.floor((x + z) * 1.2)) > 0.3), 0.7, 1.0)[..., None]
                m1, _ = cells(P + 31, 3.0)
                moss = (m1 < 0.26 + 0.14 * old) & (noise > 0.2) & (t < 0.7) & (face != "bottom")
                col = np.where(moss[..., None], ramp([leaves * 0.55, leaves * 0.9], noise), col)
                relief = np.where(moss, 1, relief)
            col = col * relief[..., None]
            col = np.where(bone[sl][..., None], claw * (0.62 + 0.45 * (L / 220))[..., None] / shade, col)
            col = np.where(mouth[sl][..., None], closed[sl][..., :3] * (0.95, 0.8, 0.7) / shade, col)
        col = np.clip(col * shade, 0, 255)
        lit = np.where(alpha > 0, lit, 0)
        shine = light if color == "fungal" else mix(light, heart, 0.35)
        col = np.where((lit > 0)[..., None], shine, col)
        out[sl] = np.concatenate([col, alpha[..., None]], -1)
        power = (150.0 + 25 * (stage - 1)) if color == "fungal" else 70.0
        glow[sl] = np.concatenate([np.broadcast_to(shine, (h, w, 3)), (lit > 0)[..., None] * power], -1)
        ex = extra * (alpha > 25)
        spots[sl] = np.concatenate([np.broadcast_to(mix(light, petal1, 0.4), (h, w, 3)), (ex * 200)[..., None]], -1)
    asleep = out.copy()
    changed = (np.abs(base - closed).sum(-1) > 12) & (base[..., 3] > 25)
    iris = hexa(EYES[color])
    out[changed & (lum_of(base) < 45)] = (12, 10, 6, 255)
    out[eyes] = (*iris, 255)
    eye = np.zeros((H, W, 4))
    eye[eyes] = (*iris, 255)
    return {k: Image.fromarray(v.round().astype("uint8"), "RGBA") for k, v in dict(body=out, sleeping=asleep, eyes=eye, glow=glow, male=spots).items()}


def models(assets):
    src = assets / "models/tabula/firedragon"
    poses = {p.stem.replace("firedragon_", ""): tb.load(p) for p in sorted(src.glob("*.tbl"))}
    kw = dict(additions=additions, title="Plant_Dragon", drop=("spike", "Horn"))
    uv = layout(build(poses["ground"], "ground", **kw), assets, lambda pose: flat(additions(pose)))
    return {k: build(m, k, uv, **kw) for k, m in poses.items()}, uv


def main(assets, target):
    made, uv = models(assets)
    tdir, mdir = target / "textures/entity/plantdragon", target / "models/tabula/plantdragon"
    tdir.mkdir(parents=True, exist_ok=True)
    mdir.mkdir(parents=True, exist_ok=True)
    skin = None
    for color in PALETTES:
        for stage in range(1, 6):
            t = paint(made["ground"], assets, color, stage)
            for suffix, k in (("", "body"), ("_sleeping", "sleeping"), ("_eyes", "eyes"), ("_glow", "glow")):
                t[k].save(tdir / f"{color}_{stage}{suffix}.png", optimize=True)
            if stage == 3:
                t["male"].save(tdir / f"male_{color}.png", optimize=True)
            skin = skin or t["body"]
    for stage in range(1, 6):
        skeleton.paint("plant", made["ground"], uv, assets / f"textures/entity/firedragon/fire_skeleton_{stage}.png").save(tdir / f"plant_skeleton_{stage}.png", optimize=True)
    for k, m in made.items():
        tb.save(m, mdir / f"plantdragon_{k}.tbl", skin)
    print(len(made), "poses,", len(uv), "new parts")


if __name__ == "__main__":
    main(Path(sys.argv[1]), Path(sys.argv[2]))
