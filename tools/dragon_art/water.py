"""Builds the water dragon out of the swimming dragon of Ice and Fire: model of all its poses and skins.

The body comes from the ice dragon (Ice and Fire, LGPL). Horns and spikes are replaced by fins, and the skin
keeps only the relief of the scales: colours, patterns, fins and lights are painted here from the position
of every texel on the body.

usage: water.py <iceandfire assets dir> <output assets dir>
"""
import copy
import sys
from pathlib import Path

import numpy as np
from PIL import Image

import tabula as tb

S = tb.SCALE
PALETTES = {  # back, side, belly, membrane near the arm, membrane at the edge, fins, light, claws
    "abyssal": ("0a1230", "14305e", "4f86a8", "0d1d4a", "1f6f9e", "2a52b8", "4dfff0", "9fb6c8"),
    "turquoise": ("0b4f5c", "12918f", "d8f0c0", "0c5f73", "3fd6b8", "f2b740", "fff27a", "f2ead0"),
    "coral": ("7d1f3d", "d9535a", "ffd9b8", "8f2a56", "ff8f73", "3cc7c4", "8dfff2", "fff0e0"),
    "pearl": ("a9b0d0", "cfd3e6", "fffaf2", "a7a3cf", "f0dcf2", "e6a9c9", "b8f0ff", "e8d9b0"),
}
EYES = {"abyssal": "4dfff0", "turquoise": "ffd23c", "coral": "7dfff0", "pearl": "7fd8ff"}
STAGE_SHADE = {1: 1.28, 2: 1.14, 3: 1.0, 4: 0.9, 5: 0.78}
# length of the back from the head to the tail: segment -> (distance of its local z = 0, top of the segment)
SPINE = {"Neck3": (9.0, -1.6), "Neck2": (14.0, -2.7), "Neck1": (18.5, -2.0), "BodyUpper": (18.8, -1.8), "BodyLower": (25.5, -1.5),
         "Tail1": (31.0, -2.0), "Tail2": (36.8, -1.6), "Tail3": (44.5, -1.3), "Tail4": (53.1, -0.9), "Tail5": (60.7, -0.9)}
BODY = {**SPINE, "Club": (68.2, -0.4), "Head": (3.5, -2.2), "HeadFront": (0.2, -1.5), "Jaw": (0.3, -0.4)}
EARS = {"roar": 30, "epic": 34, "bite": 26, "blast": 22, "stream": 24, "tackle": -10, "swim": -12, "diving": -14, "flying": -8, "sleep": -6, "dead": 12}


def hexa(s):
    return np.array([int(s[i:i + 2], 16) for i in (0, 2, 4)], float)


def mix(a, b, t):
    t = np.clip(np.asarray(t, float), 0, 1)[..., None]
    return a * (1 - t) + b * t


def ramp(colors, t):
    t = np.clip(t, 0, 1) * (len(colors) - 1)
    i = np.minimum(t.astype(int), len(colors) - 2)
    c = np.array(colors)
    return c[i] + (c[i + 1] - c[i]) * (t - i)[..., None]


def hashed(*k):
    x = np.zeros(np.broadcast(*k).shape) + 17.0
    for i, a in enumerate(k):
        x = np.abs(np.sin(x * 12.9898 + a * (78.233 + 31.7 * i)) * 43758.5453) % 1000
    return x % 1


def cells(p, size):
    """Distance to the nearest and second nearest random point (3D cell noise)."""
    q = p / size
    base = np.floor(q)
    d = []
    for i in range(-1, 2):
        for j in range(-1, 2):
            for k in range(-1, 2):
                c = base + (i, j, k)
                pt = c + np.stack([hashed(c[..., 0], c[..., 1], c[..., 2] + 57 * n) for n in (1, 2, 3)], -1)
                d.append(np.linalg.norm(q - pt, axis=-1))
    d = np.sort(np.stack(d), 0)
    return d[0], d[1]


# ---------------------------------------------------------------- model

def cube(name, dims, position, offset, rotation, mirror=False):
    return {"name": name, "dimensions": dims, "position": position, "offset": offset, "rotation": rotation, "scale": [1.0, 1.0, 1.0],
            "txOffset": [0, 0], "txMirror": mirror, "mcScale": 0.0, "opacity": 100.0, "hidden": False, "children": [],
            "identifier": "new_" + name}


def sail(name):
    """(height, start, length) in the space of the segment."""
    return {"Neck3": (6, -7, 8), "Neck2": (6, -5, 7), "Neck1": (5, -5, 6), "BodyLower": (10, 0, 8), "Tail1": (10, 0, 7),
            "Tail2": (8, 0, 9), "Tail3": (6, 0, 10), "Tail4": (5, 0, 9), "Tail5": (5, 0, 9)}.get(name)


def additions(pose):
    """New cubes by the name of their parent."""
    ear = next((v for k, v in EARS.items() if k in pose), 0)
    out = {}
    for seg, (_, top) in SPINE.items():
        if sail(seg):
            h, z, n = sail(seg)
            out.setdefault(seg, []).append(cube("Sail" + seg, [0, h, n], [0.0, top + 0.4, 0.0], [0.0, -h, z], [0.0, 0.0, 0.0]))
    out["Head"] = [cube("CrestFin", [0, 5, 8], [0.0, -2.0, -4.0], [0.0, -5, 0], [8.0, 0.0, 0.0])]
    for side, k in (("R", -1), ("L", 1)):
        m = side == "L"
        out["Head"] += [
            cube("EarFin" + side, [0, 14, 12], [2.3 * k, -0.6, -1.6], [0.0, -8, 0], [6.0, (38.0 + ear) * k, 14.0 * k], m),
            cube("GillFin" + side, [0, 7, 7], [2.3 * k, 1.2, -1.2], [0.0, -2, 0], [-14.0, (30.0 + ear) * k, -22.0 * k], m)]
        out.setdefault("HeadFront", []).append(
            cube("Barbel" + side, [0, 6, 13], [1.9 * k, 0.6, -4.2], [0.0, -2, 0], [-12.0, (26.0 + ear * 0.4) * k, 10.0 * k], m))
        out.setdefault("Jaw", []).append(
            cube("ChinBarbel" + side, [0, 5, 7], [1.2 * k, 0.5, -5.0], [0.0, 0, 0], [-6.0, (12.0 + ear * 0.3) * k, 0.0], m))
        out["Thigh" + side] = [cube("ThighFin" + side, [0, 8, 7], [0.0, 1.0, 1.4], [0.0, -1, 0], [10.0, 14.0 * k, 0.0], m)]
        out["Leg" + side] = [cube("LegFin" + side, [0, 7, 5], [0.0, 0.0, 1.6], [0.0, -1, 0], [14.0, 10.0 * k, 0.0], m)]
        out["arm" + side + "1"] = [cube("ArmFin" + side, [0, 11, 5], [0.0, 0.5, -1.8], [0.0, 0, -5], [0.0, 0.0, 0.0], m)]
        out.setdefault("Club", []).append(
            cube("Fluke" + side, [18, 0, 16], [0.4 * k, 0.6, 0.0], [0.0 if m else -18.0, 0.0, 0.0], [0.0, 0.0, 7.0 * k], m))
    return out


def build(model, pose, uv=None, additions=additions, title="Water_Dragon", drop=("spike", "Horn", "TailFin")):
    m = copy.deepcopy(model)
    add = additions(pose)

    def go(c):
        c["children"] = [k for k in c["children"] if not k["name"].startswith(drop)]
        for k in c["children"]:
            go(k)
        c["children"] += add.get(c["name"], [])
    for c in m["cubes"]:
        go(c)
    if uv:
        for c, _ in tb.walk(m):
            if c["name"] in uv:
                c["txOffset"] = list(uv[c["name"]])
    m["modelName"], m["cubeCount"] = title, sum(1 for _ in tb.walk(m))
    return m


def layout(model, assets, additions=additions):
    """Places the new parts where neither the body nor the dragon armours have texture."""
    names = {c["name"]: c for v in additions("").values() for c in v}
    used = np.zeros((tb.TH, tb.TW), bool)
    for c, _ in tb.walk(model):
        if c["name"] not in names:
            for _, (u, v, w, h), *_ in tb.faces(c):
                used[v:v + h, u:u + w] = True
    for f in (assets / "textures/entity/dragon_armor").glob("*.png"):
        a = np.asarray(Image.open(f).convert("RGBA").resize((tb.TW * 2, tb.TH * 2), 0))[..., 3] > 0
        used |= a.reshape(tb.TH, 2, tb.TW, 2).any((1, 3))
    uv = {}
    for name, c in sorted(names.items(), key=lambda e: -max(e[1]["dimensions"][:2]) * e[1]["dimensions"][2]):
        if name[-1] == "L" and name[:-1] + "R" in uv:
            uv[name] = uv[name[:-1] + "R"]
            continue
        rects = [r for _, r, *_ in tb.faces({**c, "txOffset": [0, 0]})]
        spot = None
        for v in range(-8, tb.TH):
            for u in range(-16, tb.TW):
                if all(u + x >= 0 and v + y >= 0 and u + x + w <= tb.TW and v + y + h <= tb.TH and not used[v + y:v + y + h, u + x:u + x + w].any()
                       for x, y, w, h in rects):
                    spot = (u, v)
                    break
            if spot:
                break
        assert spot, "no room for " + name
        uv[name] = spot
        for x, y, w, h in rects:
            used[spot[1] + y:spot[1] + y + h, spot[0] + x:spot[0] + x + w] = True
    return {k: v if k[-1] == "R" or k[:-1] + "R" not in uv else uv[k[:-1] + "R"] for k, v in uv.items()}


# ---------------------------------------------------------------- skin

def outline(s):
    """Height of the back fin: a mane on the neck, a gap for the saddle and a sail that ends in the tail."""
    neck = 4.8 * np.clip((s - 1.5) / 4, 0, 1) ** 0.7 * np.clip((18.5 - s) / 8, 0, 1) ** 0.8
    back = 9.4 * np.clip((s - 25) / 8, 0, 1) ** 0.75 * np.clip((71 - s) / 38, 0.0, 1) ** 0.9
    return np.maximum(neck, back) + 0.6


def fin(kind, a, b, h, w):
    """Shape of a fin: (alpha, position from the base 0 to the edge 1, on a ray). a, b: units along z and down y."""
    if kind == "ear":  # fan opened from its base
        x, y = a + 0.4, b - 8
        r, t = np.hypot(x, y), np.arctan2(-y, x)  # upwards
        t0, t1, n, R = -0.62, 1.12, 5, 13.2
    elif kind == "gill":
        x, y = a + 0.3, b - 2
        r, t = np.hypot(x, y), np.arctan2(-y, x)
        t0, t1, n, R = -1.1, 0.42, 3, 7.2
    else:
        raise KeyError(kind)
    k = (t - t0) / (t1 - t0) * n
    near = np.abs(k - np.round(k))
    edge = R * (0.80 + 0.20 * (1 - 2 * near) ** 2.2) * (0.72 + 0.28 * np.clip(k / n, 0, 1)) * (0.94 if kind == "ear" else 1)
    ray = (near * (t1 - t0) / n * r < 0.42)
    inside = (k > -0.12) & (k < n + 0.12) & (r < edge)
    return inside, r / R, ray


def paint(model, assets, color, stage, male=False):
    back, side, belly, mem0, mem1, finc, light, claw = (hexa(c) for c in PALETTES[color])
    ice = assets / "textures/entity/icedragon"
    base = np.asarray(Image.open(ice / f"sapphire_{stage}.png").convert("RGBA")).astype(float)
    closed = np.asarray(Image.open(ice / f"sapphire_{stage}_sleeping.png").convert("RGBA")).astype(float)
    eyes = np.asarray(Image.open(ice / f"sapphire_{stage}_eyes.png").convert("RGBA")).astype(float)[..., 3] > 25
    shade = STAGE_SHADE[stage]
    H, W = base.shape[:2]
    out, glow, spots = np.zeros((H, W, 4)), np.zeros((H, W, 4)), np.zeros((H, W, 4))
    lum = closed[..., :3] @ (0.3, 0.5, 0.2)
    top, low = closed[..., :3].max(-1), closed[..., :3].min(-1)
    bone = (low > 0.78 * top) & (top > 185)
    mouth = (closed[..., 0] > closed[..., 2] * 1.1) & ~bone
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
        alpha = np.full((h, w), 255.0)
        lit = np.zeros((h, w))
        extra = np.zeros((h, w))
        kind = name.rstrip("LR")
        if name.startswith("Sail"):
            seg = name[4:]
            s = BODY[seg][0] + z
            up = -y
            edge = outline(s - up * 0.45)
            k = (s - up * 0.75) / 2.3
            near = np.abs(k - np.round(k))
            edge = edge * (0.74 + 0.26 * (1 - 2 * near) ** 2)
            ray = near * 2.3 < 0.36
            t = up / np.maximum(outline(s), 1)
            col = ramp([mix(back, finc, 0.25), finc, mix(finc, mem1, 0.35)], t) * np.where(ray, 0.72, 1.0)[..., None]
            alpha = np.where(up < edge, 255, 0)
            lit = np.where((near * 2.3 < 0.55) & (np.round(k) % 2 == 0) & (up > edge - 1.6) & (up < edge - 0.45) & (edge > 3.0), 1, 0)
        elif kind in ("EarFin", "GillFin"):
            inside, t, ray = fin("ear" if kind == "EarFin" else "gill", z, y - off[1], *dims[1:])
            col = ramp([mix(back, finc, 0.4), finc, mix(finc, mem1, 0.4)], t) * np.where(ray, 0.68, 1.0 + 0.08 * (noise > 0.7))[..., None]
            alpha = np.where(inside, 255, 0)
            _, t2, _ = fin("ear" if kind == "EarFin" else "gill", z, y - off[1], *dims[1:])
            lit = np.where(inside & ray & (t2 > 0.62) & (t2 < 0.72), 1, 0)
        elif kind == "CrestFin":
            up = -y
            edge = 4.6 * np.clip(z / 5, 0, 1) ** 0.8 * np.clip((8.6 - z) / 2.5, 0, 1) ** 0.5
            near = np.abs((z - up * 0.7) / 1.8 - np.round((z - up * 0.7) / 1.8))
            alpha = np.where(up < edge * (0.8 + 0.2 * (1 - 2 * near)), 255, 0)
            col = ramp([mix(back, finc, 0.3), finc], up / 4.5) * np.where(near < 0.2, 0.72, 1.0)[..., None]
        elif kind in ("Barbel", "ChinBarbel"):
            L = dims[2]
            mid = (2 + 1.7 * np.sin(z / L * 4.6)) if kind == "Barbel" else 0.6 + 3.4 * (z / L) ** 1.6
            thick = 0.62 - 0.3 * z / L
            alpha = np.where((np.abs(y - off[1] - mid) < thick) & (z < L - 0.3), 255, 0)
            tip = np.hypot(z - (L - 1.0), y - off[1] - ((2 + 1.7 * np.sin((L - 1) / L * 4.6)) if kind == "Barbel" else 0.6 + 3.4 * ((L - 1) / L) ** 1.6)) < 0.95
            alpha = np.where(tip, 255, alpha)
            lit = np.where(tip, 1, 0)
            col = ramp([side, finc, finc], z / L)
        elif kind in ("ThighFin", "LegFin", "ArmFin"):
            out_ = -z if kind == "ArmFin" else z
            v = (y - off[1]) / dims[1]
            k = (y - off[1] - out_ * 0.8) / 1.9
            near = np.abs(k - np.round(k))
            edge = (dims[2] - 0.2) * np.sin(np.clip(v * 1.02 + 0.08, 0, 1) * np.pi) ** 0.75 * (0.76 + 0.24 * (1 - 2 * near))
            alpha = np.where(out_ < edge, 255, 0)
            col = ramp([side, finc, mix(finc, mem1, 0.4)], out_ / dims[2]) * np.where(near < 0.2, 0.72, 1.0)[..., None]
        elif kind == "Fluke":
            a = np.abs(x) / dims[0]  # from the tail to the tip
            lead = 1.2 + 11.5 * a ** 1.55
            trail = 9.5 + 6.2 * a ** 1.3 - 3.0 * np.exp(-((a * dims[0]) / 2.4) ** 2)
            trail = trail - 0.8 * (np.abs(np.sin(a * 13)) < 0.35)
            alpha = np.where((z > lead) & (z < trail) & (a < 0.985), 255, 0)
            q = (z - lead) / np.maximum(trail - lead, 0.5)
            k = (z - 3 - a * 6) / (1.5 + a * 6) * 2.2 + a * 5
            ray = np.abs(k - np.round(k)) < 0.14
            col = ramp([back, mix(back, finc, 0.5), finc, mix(finc, mem1, 0.4)], q * 0.75 + a * 0.3) * np.where(ray, 0.78, 1.0)[..., None]
            if face == "bottom":
                col = mix(col, belly, 0.35)
            d0, _ = cells(np.stack([np.abs(x), y * 0, z], -1), 3.2)
            lit = np.where((d0 < 0.17) & (q > 0.25) & (q < 0.8) & (a > 0.15), 1, 0)
        else:
            L = lum[sl]
            alpha = closed[sl][..., 3]
            ok = (alpha > 25) & ~bone[sl] & ~mouth[sl]
            mean = L[ok].mean() if ok.any() else 1
            relief = np.clip(L / max(mean, 1), 0.72, 1.32)
            if name in BODY:
                d = np.clip((y - off[1]) / dims[1], 0, 1)
                d = np.where(face == "top", 0.0, np.where(face == "bottom", 1.0, d))
                s = BODY[name][0] + z
                wave = 0.07 * np.sin(s * 1.9) + 0.05 * np.sin(s * 4.3 + 1)
                col = ramp([back, mix(back, side, 0.75), side, mix(side, belly, 0.55), belly], d * 0.92 + wave * (d > 0) + (noise - 0.5) * 0.1)
                if face == "bottom":  # plates of the belly
                    relief = 0.84 + 0.16 * ((z * 1.0) % 1 < 0.5) + (noise - 0.5) * 0.06
                else:
                    f1, f2 = cells(P * (1, 1, 1), 2.6)  # light of the surface on the back
                    net = np.clip(1 - (f2 - f1) / 0.16, 0, 1) * np.clip(1 - d * 1.7, 0, 1)
                    col = mix(col, mix(side, mem1, 0.8), net * 0.55)
                if name not in ("Jaw", "HeadFront") and face in ("west", "east"):  # portholes: a row of lights on the flanks
                    for step, line, rad in ((3.6, 0.47, 0.55), (3.6, 0.3, 0.3)):
                        k = s / step + (0.5 if rad < 0.4 else 0)
                        r = np.hypot((k - np.round(k)) * step, (d - line - 0.05 * np.sin(s * 0.8)) * dims[1])
                        lit = np.maximum(lit, r < rad * (1 if stage > 1 or rad > 0.4 else 0))
                        col = mix(col, back * 0.7, ((r >= rad) & (r < rad + 0.4)) * 0.6)
            elif name.startswith("membrane"):
                t = np.clip((y - off[1]) / dims[1], 0, 1)
                q = np.clip(np.abs(z) / dims[2], 0, 1)
                f1, f2 = cells(np.stack([y * 0, y, z], -1), 4.2)
                col = ramp([mem0, mix(mem0, mem1, 0.35), mem1], t * 0.85 + q * 0.2 + (noise - 0.5) * 0.06)
                col = mix(col, mix(mem1, belly, 0.3), np.clip(1 - (f2 - f1) / 0.1, 0, 1) * 0.35)
                ring = np.abs(f1 - 0.26) < 0.09
                extra = np.where((t > 0.42) & (f1 < 0.17), 1.0, np.where((t > 0.42) & ring, 0.45, 0.0))
            else:
                t = np.clip((y - off[1]) / max(dims[1], 1), 0, 1)
                arm = name.startswith(("arm", "finger"))
                a, b = (mix(back, side, 0.4), side) if arm else (side, mix(back, side, 0.35))
                col = ramp([a, b], t + (noise - 0.5) * 0.15)
                if face == "bottom" or (arm and face == ("east" if c.get("txMirror") else "west")):
                    col = mix(col, belly, 0.18)
                if arm and dims[1] > 10 and face in ("front", "west", "east"):
                    k = y / 4.4
                    r = np.hypot((k - np.round(k)) * 4.4, (z - off[2] - dims[2] / 2) if face != "front" else (x - off[0] - dims[0] / 2))
                    lit = np.maximum(lit, r < (0.36 if name.startswith("arm") else 0.0))
            col = col * relief[..., None]
            col = np.where(bone[sl][..., None], claw * (0.62 + 0.42 * (L / 255))[..., None] / shade, col)
            col = np.where(mouth[sl][..., None], closed[sl][..., :3] * (0.95, 0.75, 0.9) / shade, col)
        col = np.clip(col * shade, 0, 255)
        lit = np.where(alpha > 0, lit, 0)
        col = np.where((lit > 0)[..., None], light, col)
        out[sl] = np.concatenate([col, alpha[..., None]], -1)
        glow[sl] = np.concatenate([np.broadcast_to(light, (h, w, 3)), (lit > 0)[..., None] * (150.0 + 25 * (stage - 1))], -1)
        ex = extra * (alpha > 25)
        spots[sl] = np.concatenate([np.broadcast_to(mix(light, mem1, 0.15), (h, w, 3)), (ex * 215)[..., None]], -1)
    asleep = out.copy()
    changed = (np.abs(base - closed).sum(-1) > 12) & (base[..., 3] > 25)
    iris = hexa(EYES[color])
    out[changed & (lum_of(base) < 45)] = (6, 8, 14, 255)
    out[eyes] = (*iris, 255)
    eye = np.zeros((H, W, 4))
    eye[eyes] = (*iris, 255)
    dead = {k: Image.fromarray(v.round().astype("uint8"), "RGBA") for k, v in dict(body=out, sleeping=asleep, eyes=eye, glow=glow, male=spots).items()}
    return dead


def lum_of(a):
    return a[..., :3] @ (0.3, 0.5, 0.2)


def main(assets, target):
    import skeleton  # it needs this module
    src = assets / "models/tabula/icedragon"
    poses = {p.stem.replace("icedragon_", ""): tb.load(p) for p in sorted(src.glob("*.tbl"))}
    uv = layout(build(poses["ground"], "ground"), assets)
    models = {k: build(m, k, uv) for k, m in poses.items()}
    tdir = target / "textures/entity/waterdragon"
    mdir = target / "models/tabula/waterdragon"
    tdir.mkdir(parents=True, exist_ok=True)
    mdir.mkdir(parents=True, exist_ok=True)
    skin = None
    for color in PALETTES:
        for stage in range(1, 6):
            t = paint(models["ground"], assets, color, stage)
            for suffix, k in (("", "body"), ("_sleeping", "sleeping"), ("_eyes", "eyes"), ("_glow", "glow")):
                t[k].save(tdir / f"{color}_{stage}{suffix}.png", optimize=True)
            if stage == 3:
                t["male"].save(tdir / f"male_{color}.png", optimize=True)
            skin = skin or t["body"]
    for stage in range(1, 6):
        skeleton.paint("water", models["ground"], uv, assets / f"textures/entity/icedragon/ice_skeleton_{stage}.png").save(tdir / f"water_skeleton_{stage}.png", optimize=True)
    for k, m in models.items():
        tb.save(m, mdir / f"waterdragon_{k}.tbl", skin)
    print(len(models), "poses,", len(uv), "new parts")


if __name__ == "__main__":
    main(Path(sys.argv[1]), Path(sys.argv[2]))
