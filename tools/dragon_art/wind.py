"""Builds the wind dragon out of the lightning dragon of Ice and Fire: model of all its poses and skins.

The slender body comes from the lightning dragon (Ice and Fire, LGPL). Horns and spikes are replaced by swept horns, a
crest and a mane of plumes, long whiskers and a fan of tail feathers; the skin keeps only the relief of the scales, and
down, clouds, lines of wind and the feathers of the wings are painted here from the position of every texel on the body.

usage: wind.py <iceandfire assets dir> <output assets dir>
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

import skeleton
import tabula as tb
from earth import flat
from water import BODY, STAGE_SHADE, build, cells, cube, hashed, hexa, layout, lum_of, mix, ramp

PALETTES = {  # back, side, belly, feathers near the arm, feathers at the edge, plumes, light, claws
    "cirrus": ("5f93c8", "cfe0f0", "fffdf6", "f2f8ff", "4f8fd0", "f6fbff", "8fe4ff", "e6bf62"),
    "dusk": ("4a2f74", "c4648c", "ffdcae", "5a3686", "ff9c6c", "ffb27c", "ffe48c", "f0d6b0"),
    "zephyr": ("2f8f7c", "9fdcbc", "f8ffe8", "e2fbe4", "2fa088", "dcffe6", "8affd8", "dcb060"),
    "tempest": ("1d2334", "48536a", "b4c0d2", "2a3247", "aebdd4", "dbe6f4", "c4f0ff", "a8b2c4"),
}
TIPS = {"cirrus": "2f6cb8", "dusk": "6a2f86", "zephyr": "12685c", "tempest": "f6fbff"}  # last bit of the big feathers
EYES = {"cirrus": "2f9cff", "dusk": "ffd84a", "zephyr": "ffcf3c", "tempest": "8fe8ff"}
# plumes in pairs along the back: segment -> positions along z, length, how much they stand
PLUMES = {"Neck3": ((-6.2, -3.6, -1.0), 7, 24), "Neck2": ((-4.0, -1.2), 9, 22), "Neck1": ((-3.0,), 10, 18), "BodyLower": ((2.6, 5.4), 8, 13),
          "Tail1": ((3.0,), 8, 13), "Tail2": ((2.0, 5.6), 7, 13), "Tail3": ((3.4, 7.4), 6, 13), "Tail4": ((3.0, 6.6), 6, 14), "Tail5": ((2.4, 5.6), 6, 16)}
FLARE = {"roar": 26, "epic": 32, "bite": 18, "blast": 18, "stream": 20, "tackle": -10, "diving": -14, "flying": -8, "flight": -6, "sleep": -12, "dead": -14}


def plume(name, length, width, position, rotation, mirror=False):
    """A feather that grows towards +z, standing on its edge."""
    return cube(name, [0, width, length], position, [0.0, -width / 2, 0.0], rotation, mirror)


def additions(pose):
    """New cubes by the name of their parent."""
    flare = next((v for k, v in FLARE.items() if k in pose), 0)
    out = {}
    for seg, (places, size, stand) in PLUMES.items():
        for i, z in enumerate(places):
            for side, k in (("R", -1), ("L", 1)):
                out.setdefault(seg, []).append(plume(f"Plume{size}_{seg}{i}{side}", size, 4, [0.5 * k, BODY[seg][1] + 0.5, z],
                                                     [stand + flare * 0.6, (15.0 + flare * 0.4) * k, 24.0 * k], side == "L"))
    head = out.setdefault("Head", [])
    for side, k in (("R", -1), ("L", 1)):
        m = side == "L"
        # a long horn that goes back and curves up at the end, like a crescent
        end = cube("HornC" + side, [1, 1, 5], [0.0, 0.0, 4.6], [-0.5, -0.5, 0.0], [26.0, -8.0 * k, 0.0], m)
        half = cube("HornB" + side, [1, 1, 5], [0.0, 0.0, 4.6], [-0.5, -0.5, 0.0], [22.0, -10.0 * k, 0.0], m)
        horn = cube("HornA" + side, [1, 2, 5], [1.2 * k, -1.7, -2.6], [-0.5, -1.0, 0.0], [-4.0, 24.0 * k, 0.0], m)
        half["children"], horn["children"] = [end], [half]
        head += [horn,
                 plume("CrestA" + side, 13, 5, [0.7 * k, -2.0, -2.4], [30.0 + flare, 10.0 * k, 16.0 * k], m),
                 plume("CrestB" + side, 11, 4, [1.7 * k, -1.2, -1.6], [10.0 + flare * 0.5, (26.0 + flare * 0.7) * k, 30.0 * k], m),
                 plume("CrestC" + side, 9, 4, [1.9 * k, 0.4, -1.4], [-12.0 - flare * 0.3, (32.0 + flare * 0.8) * k, 0.0], m)]
        out.setdefault("HeadFront", []).append(cube("Whisker" + side, [0, 6, 17], [1.5 * k, 0.4, -4.6], [0.0, -3, 0], [-6.0, (24.0 + flare * 0.4) * k, 14.0 * k], m))
        out["Thigh" + side] = [plume("ThighPlumeA" + side, 9, 5, [1.0 * k, 0.6, 1.0], [-42.0, 12.0 * k, 0.0], m), plume("ThighPlumeB" + side, 8, 4, [0.6 * k, 3.0, 1.0], [-34.0, 6.0 * k, 0.0], m)]
        out["Leg" + side] = [plume("LegPlume" + side, 6, 3, [0.0, 1.4, 1.4], [-30.0, 8.0 * k, 0.0], m)]
        out["arm" + side + "1"] = [plume("ShoulderPlumeA" + side, 9, 5, [0.9 * k, 0.6, 0.4], [-16.0, 26.0 * k, 0.0], m), plume("ShoulderPlumeB" + side, 8, 4, [0.9 * k, 3.4, 0.4], [-20.0, 18.0 * k, 0.0], m)]
    head.append(plume("CrestTop", 12, 5, [0.0, -2.2, -3.2], [38.0 + flare, 0.0, 0.0]))
    out["Jaw"] = [plume("Beard", 7, 4, [0.0, 0.6, -3.4], [-34.0 - flare * 0.4, 0.0, 0.0])]
    # the tail ends in a fan, with two long streamers
    fan = out["Club"] = [cube("FanMid", [5, 0, 17], [0.0, -0.1, 4.0], [-2.5, 0.0, 0.0], [4.0, 0.0, 0.0])]
    for side, k in (("R", -1), ("L", 1)):
        m = side == "L"
        fan += [cube("FanA" + side, [5, 0, 16], [0.5 * k, 0.0, 4.0], [-2.5, 0.0, 0.0], [3.0, 17.0 * k, 5.0 * k], m),
                cube("FanB" + side, [5, 0, 14], [0.8 * k, 0.1, 3.4], [-2.5, 0.0, 0.0], [2.0, 35.0 * k, 10.0 * k], m),
                cube("FanC" + side, [4, 0, 11], [1.0 * k, 0.2, 2.6], [-2.0, 0.0, 0.0], [1.0, 54.0 * k, 15.0 * k], m),
                cube("Streamer" + side, [4, 0, 27], [0.7 * k, -0.3, 3.0], [-2.0, 0.0, 0.0], [9.0, 8.0 * k, 0.0], m)]
    return {k: list(v) for k, v in out.items()}


def feather(t, v, long=False):
    """(inside, shaft, barb) of a feather; t from the quill 0 to the tip 1, v across from -1 to 1."""
    wide = np.clip(t * 3.2 + 0.12, 0, 1) ** 0.7 * np.clip(1 - np.clip((t - 0.42) / 0.58, 0, 1) ** 1.9, 0, 1) ** 0.8
    if long:  # a bare shaft with an eye at the end, like those of a peacock
        wide = np.where(t < 0.62, 0.34 + 0.10 * np.sin(t * 40), np.sqrt(np.clip(1 - ((t - 0.81) / 0.19) ** 2, 0, 1)))
    barb = np.floor((t * 14 - np.abs(v) * 2.0))
    torn = (hashed(barb, np.sign(v)) > 0.90) & (np.abs(v) > 0.45) & (t > 0.25)
    return (np.abs(v) < wide) & ~torn & (t < 1), np.abs(v) < (0.14 if not long else 0.2), barb


def tint(t, v, colors, tip, barb):
    col = ramp(colors, np.clip(t * 0.9 + 0.05, 0, 1)) * np.where(barb % 2 == 0, 1.0, 0.92)[..., None]
    return np.where(((t > 0.80) & (t < 0.97))[..., None], mix(col, tip, 0.72), col)


def spiral(u, v, size):
    """A line that turns towards its centre."""
    r, a = np.hypot(u, v), np.arctan2(v, u)
    turn = (r / size * 2.0 - a / (2 * np.pi)) % 1
    return (r < size) & (np.minimum(turn, 1 - turn) < 0.17) & (r > size * 0.08)


def paint(model, assets, color, stage):
    back, side, belly, mem0, mem1, down, light, claw = (hexa(c) for c in PALETTES[color])
    tip = hexa(TIPS[color])
    src = assets / "textures/entity/lightningdragon"
    read = lambda n: np.asarray(Image.open(src / f"{n}.png").convert("RGBA")).astype(float)
    base, closed, other, eyes = read(f"electric_{stage}"), read(f"electric_{stage}_sleeping"), read(f"copper_{stage}_sleeping"), read(f"electric_{stage}_eyes")
    eyes = eyes[..., 3] > 25
    shade = 1 + (STAGE_SHADE[stage] - 1) * (0.55 if color != "tempest" else 1)
    H, W = base.shape[:2]
    out, glow, spots = np.zeros((H, W, 4)), np.zeros((H, W, 4)), np.zeros((H, W, 4))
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
        alpha, lit, extra = np.full((h, w), 255.0), np.zeros((h, w)), np.zeros((h, w))
        kind = name[:-1] if name[-1] in "LR" else name
        if "Plume" in kind or kind.startswith("Crest") or kind == "Beard":
            t, v = z / dims[2], y / (dims[1] / 2)
            inside, shaft, barb = feather(t, v)
            col = tint(t, v, [mix(side, down, 0.5), down, mix(down, light, 0.25)], tip, barb)
            col = np.where((shaft & (t < 0.85))[..., None], mix(col, back, 0.35), col)
            alpha = np.where(inside, 255, 0)
            lit = np.where(inside & kind.startswith("Crest") & (t > 0.72) & (t < 0.80), 0.9, 0)
            extra = np.where(inside & (t > 0.8), 0.9, 0)
        elif kind.startswith(("Fan", "Streamer")):
            t, v = z / dims[2], x / (dims[0] / 2)
            long = kind == "Streamer"
            inside, shaft, barb = feather(t, v, long)
            col = tint(t, v, [mix(side, down, 0.4), down, mem1 if not long else down], tip, barb)
            col = np.where((shaft & (t < 0.9))[..., None], mix(col, back, 0.4), col)
            alpha = np.where(inside, 255, 0)
            r = np.hypot((t - (0.82 if long else 0.86)) * dims[2], v * dims[0] / 2)
            eye = r < (1.25 if long else 0.85)
            col = np.where(eye[..., None], np.where((r < 0.55)[..., None], tip * 0.7, light), col)
            lit = np.where(inside & eye & (r >= 0.55), 1, 0)
        elif kind.startswith("Whisker"):
            L = dims[2]
            mid = 2.1 * np.sin(z / L * 5.4) * (0.35 + z / L * 0.65)
            thick = 0.66 - 0.36 * z / L
            alpha = np.where((np.abs(y - mid) < thick) & (z < L - 0.4), 255, 0)
            col = ramp([side, down, light], z / L)
            lit = np.where((alpha > 0) & (z > L * 0.72), 0.9, 0)
        elif kind.startswith("Horn"):
            along = z + {"A": 0, "B": 4.8, "C": 9.6}[kind[-1]]
            col = ramp([mix(claw, back, 0.55), claw, mix(claw, np.array([255.0] * 3), 0.55)], along / 14.5)
            groove = np.abs((along * 0.8 + (x + y) * 0.5) % 1.6 - 0.8) < 0.24
            col = col * np.where(groove, 0.72, 1.0)[..., None] * (0.95 + 0.1 * noise)[..., None]
        else:
            L = lum[sl]
            alpha = closed[sl][..., 3]
            ok = (alpha > 25) & ~fixed[sl]
            mean = L[ok].mean() if ok.any() else 1
            relief = np.clip(L / max(mean, 1), 0.74, 1.24)
            if name in BODY:
                d = np.clip((y - off[1]) / dims[1], 0, 1)
                d = np.where(face == "top", 0.0, np.where(face == "bottom", 1.0, d))
                s = BODY[name][0] + z
                f1, _ = cells(P + 11, 5.2)
                g1, _ = cells(P * (1.0, 1.6, 0.6) + 31, 3.1)
                cloud = f1 * 0.65 + g1 * 0.35 - 0.42
                col = ramp([back, mix(back, side, 0.55), side, mix(side, belly, 0.6), belly], d * 0.86 + 0.05 - cloud * 0.55 * (d < 0.95) + (noise - 0.5) * 0.05)
                if face == "bottom":
                    col = belly * (0.88 + 0.14 * ((z * 0.8) % 1 > 0.35))[..., None]
                    relief = np.clip(relief, 0.9, 1.08)
                else:  # down: small rounded feathers in rows
                    row = np.floor(z * 0.75)
                    q = np.hypot((z * 0.75) % 1, ((y if face in ("left", "right", "west", "east") else x) * 0.8 + (row % 2) * 0.5) % 1 - 0.5)
                    col = col * np.where(q > 0.86, 0.80, np.where(q > 0.72, 1.07, 1.0))[..., None]
                    relief = 1 + (relief - 1) * 0.55
                    if name in ("Head", "HeadFront") and face in ("west", "east"):  # pale cheeks and a mark from the eye to the neck
                        cheek = d > 0.52 + 0.12 * np.sin(s * 1.6)
                        col = np.where(cheek[..., None], mix(col, belly, 0.6), col)
                        hit = (name == "Head") & (np.abs(d - 0.42 + (z - off[2]) * 0.05) * dims[1] < 0.34) & (z > off[2] + dims[2] * 0.45)
                        col, lit = np.where(hit[..., None], light, col), np.where(hit, 1, lit)
                    if face in ("west", "east") and name not in ("Head", "HeadFront", "Jaw", "Club"):  # lines of wind that run along the flanks
                        for line, amp, freq, phase in ((0.42, 0.13, 0.42, 0.0), (0.64, 0.10, 0.55, 2.0))[:1 if name.startswith('Neck') else 2]:
                            gap = np.sin(s * 0.31 + phase * 3) > -0.45
                            near = np.abs(d - line - amp * np.sin(s * freq + phase)) * dims[1]
                            hit = (near < 0.27) & gap
                            col = np.where(((near < 0.8) & gap & ~hit)[..., None], mix(col, back, 0.32), col)
                            col = np.where(hit[..., None], light, col)
                            lit = np.maximum(lit, np.where(hit, 1, 0))
            elif name.startswith("membrane"):
                small = name[-1] == "6"
                depth = z - z.min()
                have = alpha > 25
                # the feathers follow the fingers; each one ends a bit before the edge of the old skin
                wide = 2.55
                k = np.floor(z / wide + 0.5 * (y / dims[1]))
                v = (z / wide + 0.5 * (y / dims[1])) % 1 * 2 - 1
                last = np.where(have, y, -99).max(0, keepdims=True) if face in ("west", "east") else y * 0 + dims[1]
                last = np.repeat(last, h, 0)
                reach = hashed(k, k * 0 + 3)
                end = last - 0.4 - 2.7 * np.abs(v) ** 2.2 - 1.5 * reach
                t = np.clip((y - off[1]) / dims[1], 0, 1)
                near = end - y
                white = np.clip((5.5 - near) / 2.2, 0, 1)
                col = ramp([mem0, mix(mem0, mem1, 0.3), mix(mem0, mem1, 0.75), mem1], t * 1.05 + (reach - 0.5) * 0.25)
                col = mix(col, tip, white * 0.85)
                if not small:
                    alpha = np.where(have & (y < end), alpha, 0)
                shaft = np.abs(v) < 0.13
                barbs = (np.floor((y - np.abs(v) * 1.6) * 1.3) % 2) * 0.05
                col = col * (1.03 - barbs - 0.20 * (np.abs(v) > 0.84))[..., None]
                col = np.where(shaft[..., None], mix(col, belly if color != "tempest" else light, 0.6), col)
                # two rows of short feathers over them
                for row, (at, w2, tone) in enumerate(((0.52, 1.9, 0.14), (0.27, 1.5, 0.30))):
                    q = ((z + row) / w2) % 1 * 2 - 1
                    rim = at * dims[1] - 1.7 * np.abs(q) ** 2.2 - 0.8 * hashed(np.floor((z + row) / w2), k * 0 + row) + off[1]
                    over = y < rim
                    c2 = mix(mix(mem0, mem1, tone * 0.5), side if row else mem0, 0.55) * np.where((rim - y < 0.75), 0.80, 1.02)[..., None]
                    c2 = np.where((np.abs(q) < 0.16)[..., None], mix(c2, belly, 0.35), c2)
                    col = np.where(over[..., None], c2, col)
                    white = np.where(over, 0, white)
                lit = np.where(shaft & (near < 6.4) & (near > 4.9) & (t > 0.55) & (alpha > 0), 0.8, 0)
                extra = np.where((t > 0.55) & (near > 5.5) & (near < 9.5) & (np.abs(v) > 0.2), 0.8, 0)
                relief = np.ones_like(L)
            else:
                t = np.clip((y - off[1]) / max(dims[1], 1), 0, 1)
                limb = name.startswith(("arm", "finger"))
                col = ramp([mix(back, side, 0.25), side, mix(side, belly, 0.4)], (0.15 if limb else 0.35) + t * 0.4 + (noise - 0.5) * 0.12)
                q = np.hypot((y * 0.7) % 1, (z * 0.8 + (np.floor(y * 0.7) % 2) * 0.5) % 1 - 0.5)
                col = col * np.where(q > 0.86, 0.82, 1.0)[..., None]
                relief = 1 + (relief - 1) * 0.6
                if name.startswith("Thigh") and face in ("west", "east"):
                    hit = spiral(z - off[2] - dims[2] / 2, y - off[1] - 2.6, 1.9)
                    col, lit = np.where(hit[..., None], light, col), np.where(hit, 1, 0)
            col = col * relief[..., None]
            col = np.where(bone[sl][..., None], claw * (0.62 + 0.45 * (L / 220))[..., None] / shade, col)
            col = np.where(mouth[sl][..., None], closed[sl][..., :3] * (0.95, 0.8, 0.85) / shade, col)
        col = np.clip(col * shade, 0, 255)
        lit = np.where(alpha > 0, lit, 0)
        col = np.where((lit > 0.95)[..., None], light, col)
        out[sl] = np.concatenate([col, alpha[..., None]], -1)
        glow[sl] = np.concatenate([np.broadcast_to(light, (h, w, 3)), lit[..., None] * (120.0 + 22 * (stage - 1))], -1)
        ex = extra * (alpha > 25)
        spots[sl] = np.concatenate([np.broadcast_to(mix(light, tip, 0.25), (h, w, 3)), (ex * 190)[..., None]], -1)
    asleep = out.copy()
    changed = (np.abs(base - closed).sum(-1) > 12) & (base[..., 3] > 25)
    iris = hexa(EYES[color])
    out[changed & (lum_of(base) < 45)] = (10, 12, 20, 255)
    out[eyes] = (*iris, 255)
    eye = np.zeros((H, W, 4))
    eye[eyes] = (*iris, 255)
    return {k: Image.fromarray(v.clip(0, 255).round().astype("uint8"), "RGBA") for k, v in dict(body=out, sleeping=asleep, eyes=eye, glow=glow, male=spots).items()}


def models(assets):
    src = assets / "models/tabula/lightningdragon"
    poses = {p.stem.replace("lightningdragon_", ""): tb.load(p) for p in sorted(src.glob("*.tbl"))}
    kw = dict(additions=additions, title="Wind_Dragon", drop=("spike", "Horn"))
    uv = layout(build(poses["ground"], "ground", **kw), assets, lambda pose: flat(additions(pose)))
    return {k: build(m, k, uv, **kw) for k, m in poses.items()}, uv


def main(assets, target):
    made, uv = models(assets)
    tdir, mdir = target / "textures/entity/winddragon", target / "models/tabula/winddragon"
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
        skeleton.paint("wind", made["ground"], uv, assets / f"textures/entity/lightningdragon/lightning_skeleton_{stage}.png").save(tdir / f"wind_skeleton_{stage}.png", optimize=True)
    for k, m in made.items():
        tb.save(m, mdir / f"winddragon_{k}.tbl", skin)
    print(len(made), "poses,", len(uv), "new parts")


if __name__ == "__main__":
    main(Path(sys.argv[1]), Path(sys.argv[2]))
