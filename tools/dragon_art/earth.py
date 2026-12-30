"""Builds the earth dragon out of the walking dragon of Ice and Fire: model of all its poses and skins.

The body comes from the fire dragon (Ice and Fire, LGPL). Horns and spikes are replaced by the curled horns of a ram,
plates of rock and crystals along the back, and a mace of stone on the tail; the skin keeps only the relief of the
scales, and strata, gold veins, glowing cracks and rings of malachite are painted here from the position of every
texel on the body.

usage: earth.py <iceandfire assets dir> <output assets dir>
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

import skeleton
import tabula as tb
from water import BODY, STAGE_SHADE, build, cells, cube, hashed, hexa, layout, lum_of, mix, ramp

PALETTES = {  # back, side, belly, membrane near the arm, membrane at the edge, rock of the plates, light, claws
    "terracotta": ("4a2016", "a8552c", "ecc48e", "6a2a18", "e0883c", "8a4526", "ffc04a", "e2cda8"),
    "granite": ("34343c", "74747c", "c9c4ba", "3c3a44", "a09a96", "585860", "ffd45a", "d8d2c4"),
    "geode": ("15141f", "343044", "7f7596", "24163e", "7a44c0", "2a2838", "c77dff", "a79cc0"),
    "malachite": ("0a2e24", "15705a", "a4d8b0", "0a4034", "2fae80", "12503e", "8dffc0", "cfc79a"),
}
CRYSTALS = {  # foot, body, tip
    "terracotta": ("8a3c10", "f29a2a", "fff0a8"), "granite": ("7a5a1c", "e8bc48", "fff6d0"),
    "geode": ("4a1c86", "a65cf0", "f6dcff"), "malachite": ("0c5a48", "34d08c", "d8ffe6"),
}
EYES = {"terracotta": "ffb02e", "granite": "ffd84a", "geode": "d08aff", "malachite": "7dffb4"}
# plates in pairs along the back: segment -> positions along z, height of the plate
PLATES = {"Neck3": ((-5.4, -2.4), 2), "Neck2": ((-3.4, -0.6), 3), "Neck1": ((-2.8,), 4), "BodyLower": ((2.0, 5.2), 5), "Tail1": ((2.2, 5.2), 4),
          "Tail2": ((2.0, 5.4), 4), "Tail3": ((2.0, 5.4), 3), "Tail4": ((2.0, 5.6), 2), "Tail5": ((2.4,), 2)}
# crystals between them: segment -> (z, length, width)
SHARDS = {"Neck2": ((-1.8, 4, 1),), "Neck1": ((-1.0, 6, 2),), "BodyLower": ((0.6, 8, 2), (3.8, 9, 2), (6.6, 6, 2)), "Tail1": ((3.8, 7, 2),), "Tail2": ((3.8, 5, 1),), "Tail3": ((3.8, 4, 1),), "Tail5": ((4.8, 3, 1),)}
FLARE = {"roar": 14, "epic": 18, "bite": 8, "blast": 8, "stream": 10, "tackle": -6, "diving": -8, "flying": -4, "sleep": -8, "dead": -10}


def shard(name, length, width, position, rotation, mirror=False):
    """A crystal that grows towards -y: a body and a thinner tip."""
    c = cube(name, [width, length, width], position, [-width / 2, -length, -width / 2], rotation, mirror)
    thin = 1 if width > 1 else 0
    if thin:
        c["children"] = [cube("T" + name, [1, 2, 1], [0.0, -length, 0.0], [-0.5, -1.7, -0.5], [0.0, 45.0, 0.0], mirror)]
    return c


def additions(pose):
    """New cubes by the name of their parent."""
    flare = next((v for k, v in FLARE.items() if k in pose), 0)
    out = {}
    for seg, (places, size) in PLATES.items():
        top = BODY[seg][1]
        for i, z in enumerate(places):
            for side, k in (("R", -1), ("L", 1)):
                plate = cube(f"Plate{seg}{i}{side}", [1, size, 3], [0.75 * k, top + 0.7, z], [-0.5, -size, -1.5], [-30.0 + flare, 14.0 * k, (30.0 + flare * 0.6) * k], side == "L")
                if size > 2:
                    plate["children"] = [cube(f"Peak{seg}{i}{side}", [1, 2, 2], [0.0, -size, 0.6], [-0.5, -1.6, -1.0], [-16.0, 0.0, 0.0], side == "L")]
                out.setdefault(seg, []).append(plate)
    for seg, places in SHARDS.items():
        for i, (z, length, width) in enumerate(places):
            out.setdefault(seg, []).append(shard(f"Shard{seg}{i}", length, width, [0.0, BODY[seg][1] + 0.9, z], [-34.0 + flare, 0.0, (9.0 if i % 2 else -9.0)]))
    head = out.setdefault("Head", [])
    for side, k in (("R", -1), ("L", 1)):
        m = side == "L"
        # the horn of a ram: back, down, to the front and up again
        horn = None
        for name, dims, turn, away in reversed((("A", [3, 3, 5], 40.0, 48.0), ("B", [3, 3, 4], -52.0, -8.0), ("C", [2, 3, 4], -56.0, -14.0), ("D", [2, 2, 4], -58.0, -14.0), ("E", [1, 1, 3], -50.0, 10.0))):
            part = cube("Ram" + name + side, dims, [0.0, 0.0, 3.4], [-dims[0] / 2, -dims[1] / 2, 0.0], [turn, away * k, 0.0], m)
            if horn:
                part["children"] = [horn]
            horn = part
        horn["position"] = [1.5 * k, -1.3, -2.2]
        head += [horn, cube("CheekRock" + side, [1, 2, 4], [1.9 * k, 1.0, -1.4], [-0.5, -1.0, 0.0], [-14.0, (30.0 + flare) * k, 0.0], m),
                 shard("BrowShard" + side, 3, 1, [0.9 * k, -1.7, -3.0], [-38.0, 0.0, 22.0 * k], m)]
        out["arm" + side + "1"] = [cube("PauldronA" + side, [3, 1, 5], [0.6 * k, 0.2, -0.2], [-1.5, -0.5, -2.5], [6.0, 0.0, 34.0 * k], m),
                                   cube("PauldronB" + side, [3, 1, 4], [1.3 * k, 1.6, -0.2], [-1.5, -0.5, -2.0], [4.0, 0.0, 58.0 * k], m),
                                   shard("ShoulderShardA" + side, 6, 2, [0.7 * k, 0.2, 0.6], [-30.0, 0.0, 34.0 * k], m),
                                   shard("ShoulderShardB" + side, 4, 1, [1.4 * k, 0.6, -1.4], [12.0, 0.0, 52.0 * k], m)]
        out["Thigh" + side] = [cube("ThighRock" + side, [1, 4, 4], [1.6 * k, 2.0, 0.0], [-0.5, -2.0, -2.0], [0.0, 0.0, -6.0 * k], m)]
    head.append(shard("NoseShard", 3, 1, [0.0, -1.9, -5.4], [28.0, 0.0, 0.0]))
    out["Neck1"] += [cube("Gorget", [3, 1, 4], [0.0, 3.6, -3.0], [-1.5, -0.5, -2.0], [-8.0, 0.0, 0.0])]
    # the tail ends in a mace
    out["Club"] = [cube("MaceA", [6, 6, 6], [0.0, 0.7, 7.0], [-3.0, -3.0, -1.0], [0.0, 0.0, 0.0]),
                   cube("MaceB", [5, 5, 5], [0.0, 0.7, 7.6], [-2.5, -2.5, -1.0], [0.0, 0.0, 45.0])]
    for i in range(6):
        out["Club"].append(shard(f"MaceShard{i}", 4, 1 if i % 2 else 2, [0.0, 0.7, 8.6 if i % 2 else 9.6], [0.0, 0.0, 60.0 * i + 15]))
        out["Club"][-1]["offset"][1] = -4.0 - 2.6
        for tip in out["Club"][-1]["children"]:
            tip["position"][1] -= 2.6
    out["Club"].append(shard("MaceEnd", 5, 2, [0.0, 0.7, 11.0], [-90.0, 0.0, 0.0]))
    return {k: list(v) for k, v in out.items()}


def rock(P, d, color, noise, colors, stage):
    """The skin of a body: (colour, light) from the position; d from the back 0 to the belly 1."""
    back, side, belly, light = colors
    f1, f2 = cells(P, 2.6)
    crack = f2 - f1
    lit = np.zeros(noise.shape)
    if color == "terracotta":  # layers, as in the mesas
        h = P[..., 1] * 1.25 + 0.7 * np.sin(P[..., 2] * 0.35) + 0.5 * np.sin(P[..., 0] * 0.9)
        band = hashed(np.floor(h), 0 * h + 3)
        tones = np.array([back, mix(back, side, 0.45), side, side * 1.12, mix(side, belly, 0.55), belly * 1.02, mix(back, side, 0.7), hexa("b23a22")])
        col = mix(tones[(band * 8).astype(int)], ramp([back, side, mix(side, belly, 0.6), belly], d), 0.42)
        col = np.where((crack < 0.10)[..., None], col * 0.72, col)
    elif color == "granite":  # grains, and veins of gold
        grain = hashed(np.floor(P[..., 0] * 2), np.floor(P[..., 1] * 2), np.floor(P[..., 2] * 2) + 9)
        col = ramp([back, mix(back, side, 0.7), side, belly], d)
        col = col * np.where(grain > 0.82, 1.28, np.where(grain < 0.2, 0.74, 1.0))[..., None]
        g1, g2 = cells(P + 40, 5.4)
        vein = (g2 - g1 < 0.045) & (d < 0.85) & (grain > 0.12)
        col = np.where(vein[..., None], ramp([hexa("8a5a14"), hexa("f0b838"), hexa("fff0a0")], grain), col)
        lit = np.where(vein & (grain > 0.72), 0.5, 0)
        col = np.where(((crack < 0.09) & ~vein)[..., None], col * 0.7, col)
    elif color == "geode":  # dark plates that let the light of the inside through
        col = ramp([back, side, mix(side, belly, 0.5), belly], d) * (0.86 + 0.3 * noise)[..., None]
        g1, g2 = cells(P + 60, 5.6)  # only the seams between the big plates are open
        crack = g2 - g1
        open_ = (crack < 0.032 + 0.008 * stage) & (d < 0.93) & (noise > 0.08)
        near = (crack < 0.13 + 0.01 * stage) & ~open_
        col = np.where((f2 - f1 < 0.09)[..., None], col * 0.6, col)
        col = np.where(near[..., None], mix(col, light, 0.24), col)
        col = np.where(open_[..., None], light, col)
        lit = np.where(open_, 1, 0)
    else:  # rings of malachite
        g1, g2 = cells(P + 7, 6.0)
        ring = (g1 * 6.5 + 0.25 * np.sin(P[..., 2] + P[..., 1])) % 1
        base = ramp([back, side, mix(side, belly, 0.5), belly], d)
        col = np.where((ring < 0.22)[..., None], base * 0.62, np.where((ring > 0.72)[..., None], mix(base, light, 0.34), base))
        col = np.where((g2 - g1 < 0.05)[..., None], back * 0.8, col)
    return col, lit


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


def paint(model, assets, color, stage):
    back, side, belly, mem0, mem1, plate, light, claw = (hexa(c) for c in PALETTES[color])
    crystal = [hexa(c) for c in CRYSTALS[color]]
    crystal.insert(2, mix(crystal[1], crystal[2], 0.5))
    bright = color == "geode"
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
        kind = name.rstrip("LR")
        if kind.startswith(("Plate", "Peak", "CheekRock", "Pauldron", "ThighRock", "Gorget", "Mace")) and "Shard" not in kind and kind != "MaceEnd":
            chip = hashed(np.floor(x), np.floor(y), np.floor(z), x * 0 + len(kind))
            col, l = rock(np.stack([x, y * 1.0, z], -1) + len(kind) * 5, np.clip(0.3 + chip * 0.25, 0, 1), color, noise, (plate * 0.7, plate, mix(plate, belly, 0.5), light), stage)
            u, v = (x - off[0], z - off[2]) if face in ("top", "bottom") else (x - off[0], y - off[1]) if face in ("front", "back") else (z - off[2], y - off[1])
            du, dv = (dims[0], dims[2]) if face in ("top", "bottom") else (dims[0], dims[1]) if face in ("front", "back") else (dims[2], dims[1])
            rim = (u < 0.5) | (v < 0.5)
            low = (u > du - 0.5) | (v > dv - 0.5)
            col = col * np.where(rim & (chip > 0.18), 1.28, np.where(low, 0.72, 1.0))[..., None]
            if face in ("left", "right") and kind.startswith(("Plate", "Peak")):  # broken edges
                alpha = np.where((v < 0.5) & (chip > 0.6) & kind.startswith("Peak"), 0, 255)
            lit = l
            extra = np.where(rim, 0.7, 0)
        elif "Shard" in kind or kind == "MaceEnd":
            tip = kind.startswith("T")
            t = np.clip(((off[1] + dims[1]) - y) / max(dims[1], 1), 0, 1)
            t = t * 0.2 + 0.8 if tip else t * 0.85
            facet = {"left": 0.0, "front": 0.10, "right": -0.12, "back": -0.05, "top": 0.2}.get(face, 0)
            shine = np.abs(((x + z) + y * 0.8 + len(kind)) % 3.1 - 1.5) < 0.28
            col = ramp(crystal, t + facet + (noise - 0.5) * 0.14)
            col = np.where(shine[..., None], mix(col, crystal[-1], 0.65), col)
            lit = np.where((t > 0.35) & (bright | shine), 1.0 if bright else 0.7, 0)
            extra = np.where(shine, 1, 0)
        elif kind.startswith("Ram"):
            along = z + {"A": 0, "B": 3.4, "C": 6.8, "D": 10.2, "E": 13.6}[kind[-1]]
            wave = (along * 0.95 + 0.25 * np.sin(x * 2)) % 1
            col = ramp([mix(claw, back, 0.55), mix(claw, back, 0.25), claw, mix(claw, belly, 0.3)], along / 17)
            col = col * np.where(wave < 0.26, 0.62, np.where(wave > 0.72, 1.14, 1.0))[..., None] * (0.92 + 0.16 * noise)[..., None]
            if color == "granite":
                col = np.where((wave < 0.26)[..., None], hexa("c89434"), col)
            if bright:
                lit = np.where(wave < 0.26, 0.8, 0)
                col = np.where((lit > 0)[..., None], light, col)
        else:
            L = lum[sl]
            alpha = closed[sl][..., 3]
            ok = (alpha > 25) & ~fixed[sl]
            mean = L[ok].mean() if ok.any() else 1
            relief = np.clip(L / max(mean, 1), 0.68, 1.32)
            if name in BODY:
                d = np.clip((y - off[1]) / dims[1], 0, 1)
                d = np.where(face == "top", 0.0, np.where(face == "bottom", 1.0, d))
                if face == "bottom":  # flat stones on the belly
                    col = belly * (0.84 + 0.2 * (z % 1 > 0.3))[..., None] * (0.93 + noise * 0.12)[..., None]
                    relief = np.clip(relief, 0.85, 1.1)
                else:
                    col, lit = rock(P + (17 if name in ("Head", "HeadFront", "Jaw") else 0), d * 0.95 + (noise - 0.5) * 0.1, color, noise, (back, side, belly, light), stage)
                    relief = np.where(lit > 0, 1, relief)
            elif name.startswith("membrane"):
                # a slice of agate: bands that follow the edge, thicker nerves along the finger
                t = np.clip((y - off[1]) / dims[1], 0, 1)
                q = np.clip(np.abs(z) / dims[2], 0, 1)
                f1, f2 = cells(np.stack([y * 0, y, z], -1), 5.0)
                k = t * 0.85 + q * 0.25 + 0.05 * np.sin(z * 0.9) + 0.04 * np.sin(y * 0.8 + z * 0.4) + f1 * 0.07
                band = (k * 7) % 1
                tone = hashed(np.floor(k * 7), k * 0 + 5)
                col = ramp([mem0, mix(mem0, mem1, 0.5), mem1, mix(mem1, light, 0.3)], k * 0.8 + (tone - 0.5) * 0.75)
                line = band < 0.13
                col = np.where(line[..., None], mix(col, light, 0.5) if color != "terracotta" else mix(col, back, 0.4), col)
                nerve = np.abs(z - 0.45 * (y - off[1]) * dims[2] / dims[1]) < 0.5
                col = np.where(nerve[..., None], plate * 1.1, col)
                lit = np.where(line & ~nerve & bright & (k > 0.3), 0.75, 0)
                extra = np.where((t > 0.4) & (band > 0.13) & (band < 0.4), 0.8, 0)
                relief = np.clip(relief, 0.88, 1.12)
            else:
                t = np.clip((y - off[1]) / max(dims[1], 1), 0, 1)
                limb = name.startswith(("arm", "finger"))
                col, lit = rock(P, np.clip((0.16 if limb else 0.34) + t * 0.2 + (noise - 0.5) * 0.12, 0, 1), color, noise, (back, side, belly, light), stage)
                relief = np.where(lit > 0, 1, relief)
            col = col * relief[..., None]
            col = np.where(bone[sl][..., None], claw * (0.62 + 0.45 * (L / 220))[..., None] / shade, col)
            col = np.where(mouth[sl][..., None], closed[sl][..., :3] * (0.9, 0.75, 0.7) / shade, col)
        col = np.clip(col * shade, 0, 255)
        lit = np.where(alpha > 0, lit, 0)
        shine = light
        col = np.where((lit > 0.9)[..., None] & (color == "geode") & ("Shard" not in name), shine, col)
        out[sl] = np.concatenate([col, alpha[..., None]], -1)
        power = (150.0 + 25 * (stage - 1)) if bright else 90.0
        glow[sl] = np.concatenate([np.broadcast_to(shine, (h, w, 3)) if "Shard" not in name else col, lit[..., None] * power], -1)
        ex = extra * (alpha > 25)
        spots[sl] = np.concatenate([np.broadcast_to(mix(light, crystal[-1], 0.4), (h, w, 3)), (ex * 200)[..., None]], -1)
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
    kw = dict(additions=additions, title="Earth_Dragon", drop=("spike", "Horn"))
    uv = layout(build(poses["ground"], "ground", **kw), assets, lambda pose: flat(additions(pose)))
    return {k: build(m, k, uv, **kw) for k, m in poses.items()}, uv


def main(assets, target):
    made, uv = models(assets)
    tdir, mdir = target / "textures/entity/earthdragon", target / "models/tabula/earthdragon"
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
        skeleton.paint("earth", made["ground"], uv, assets / f"textures/entity/firedragon/fire_skeleton_{stage}.png").save(tdir / f"earth_skeleton_{stage}.png", optimize=True)
    for k, m in made.items():
        tb.save(m, mdir / f"earthdragon_{k}.tbl", skin)
    print(len(made), "poses,", len(uv), "new parts")


if __name__ == "__main__":
    main(Path(sys.argv[1]), Path(sys.argv[2]))
