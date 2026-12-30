"""Paints what is left of the new parts on the bones of a dead dragon, and so on its skull: the horns and plates of
earth, the branches of plant, the spines that held the fins of water, the horns and bare quills of wind, and the horns, blades and
rays of the sails of arcane."""
import numpy as np
from PIL import Image

import tabula as tb
from water import hashed, hexa, mix, ramp

TINT = {"water": (1.0, 1.0, 1.0), "plant": (1.0, 1.02, 0.84), "earth": (1.16, 1.0, 0.80), "wind": (1.10, 1.10, 1.06), "arcane": (0.92, 0.88, 1.04)}
BONE = {"water": "3c4a4c 6c7e7e 9cb0ac c8d8d0", "plant": "2e2214 54402a 7c6444 a48c64", "earth": "4a3624 84664a b8987a e0c8a4", "wind": "6a5230 a8874a dcbc78 f8ecc8", "arcane": "3a3048 6e6084 a898bc dcd0e8"}


def rays(u, v, spines, base):
    """Spines out of (0, 0): (inside, distance along the nearest one 0..1). spines: (angle, length)."""
    inside, along = np.zeros(u.shape, bool), np.zeros(u.shape)
    for angle, length in spines:
        a = np.radians(angle)
        t = u * np.cos(a) + v * np.sin(a)
        d = np.abs(-u * np.sin(a) + v * np.cos(a) + 0.10 * length * np.sin(np.clip(t / length, 0, 1) * np.pi))
        hit = (t > -0.6) & (t < length) & (d < base * (1 - 0.62 * t / length))
        inside |= hit
        along = np.where(hit, t / length, along)
    return inside, along


def part(element, kind, face, local, dims, off, bone):
    """(colour, alpha) of one face of a new part, or None if nothing is left of it."""
    x, y, z = (local[..., i] for i in range(3))
    noise = hashed(np.floor(x * 2), np.floor(y * 2), np.floor(z * 2))
    full = np.full(x.shape, 255.0)
    if element == "water":
        v = y - off[1]
        if kind == "EarFin":
            inside, t = rays(z, v - 8, ((-64, 8.2), (-40, 11.5), (-16, 11.8), (10, 11.6), (38, 9)), 0.78)
            web = hashed(np.floor(z * 1.5), np.floor(v * 1.5)) > 0.35
            skin = (np.hypot(z, v - 8) < 4.2) & web
        elif kind == "GillFin":
            inside, t = rays(z, v - 2, ((-14, 6.8), (16, 6.8), (48, 6)), 0.62)
            skin = (np.hypot(z, v - 2) < 2.4) & (noise > 0.4)
        elif kind == "CrestFin":
            inside, t = np.zeros(z.shape, bool), np.zeros(z.shape)
            for k, tall in enumerate((2.6, 4.0, 4.9, 4.4)):
                a, b = rays(z - 0.8 - k * 1.8, y, ((-62, tall * 1.1),), 0.62)
                inside, t = inside | a, np.where(a, b, t)
            skin = (-y < 1.0) & (z > 0.6)
        elif kind.startswith("Sail"):
            step = np.floor(z / 2.2)
            inside, t = np.zeros(z.shape, bool), np.zeros(z.shape)
            for k in range(int(step.min()) - 1, int(step.max()) + 1):
                a, b = rays(z - k * 2.2 - 0.4, y, ((-66, dims[1] * 0.98),), 0.55)
                inside, t = inside | a, np.where(a, b, t)
            skin = np.zeros(z.shape, bool)
        else:
            return None
        col = np.where(inside[..., None], ramp(bone, 0.95 - t * 0.55 + (noise - 0.5) * 0.25), mix(hexa("1c3a40"), hexa("3c6a6c"), 0.5) * (0.8 + 0.4 * noise)[..., None])
        return col, np.where(inside | skin, 255, 0)
    if element == "plant":
        if kind.startswith("Antler"):
            along = z + {"A": 0, "B": 7, "C": 4, "D": 12, "E": 2}[kind[-1]]
            bark = (np.sin(along * 2.2 + x * 3) > 0.55) | (hashed(np.floor(along), np.floor(x * 2), np.floor(y * 2)) > 0.8)
            col = ramp(bone, 0.45 + along / 34 + (noise - 0.5) * 0.2) * np.where(bark, 0.7, 1.0)[..., None]
            moss = (face == "top") & (noise > 0.6) & (along < 10)
            return np.where(moss[..., None], hexa("5a7030"), col), full
        if kind.startswith("Spr"):  # bare twigs with a last dry leaf
            u, v = y if kind.startswith("Sprig") else x, z + 1.5
            twig = (np.abs(u) < 0.36) & (v < 5.2) | (np.abs(np.abs(u) - (v - 1.2) * 0.85) < 0.42) & (v > 1.0) & (v < 4.4)
            dry = (hashed(np.floor(u) + 7, np.floor(v), u * 0 + ord(kind[-1])) > 0.86) & (np.hypot(u, v - 3) < 2.8) & (v > 1.5)
            return np.where(dry[..., None], ramp([hexa("5a4418"), hexa("8a7a30")], noise), ramp(bone, 0.55 + (noise - 0.5) * 0.3)), np.where(twig | dry, 255, 0)
        if kind == "BrowHeart":
            return ramp(bone, 0.3 + noise * 0.4), full
        return None
    if element == "wind":
        if kind.startswith("Horn"):
            along = z + {"A": 0, "B": 4.8, "C": 9.6}[kind[-1]]
            return ramp(bone, 0.3 + along / 20 + (noise - 0.5) * 0.15) * np.where((along * 0.8) % 1.6 < 0.4, 0.7, 1.0)[..., None], full
        if kind.startswith(("Whisker", "Beard")):
            return None
        # what is left of a feather: the quill and a few barbs
        t, v = z / dims[2], (y if dims[0] == 0 else x) / (max(dims[0], dims[1]) / 2)
        k = np.floor(t * dims[2] / 1.1 - np.abs(v) * 1.2)
        barb = (hashed(k, np.sign(v)) > 0.55) & (np.abs(v) < 0.75 * np.sin(np.clip(t * 1.05, 0, 1) * np.pi) ** 0.5) & ((t * dims[2] / 1.1 - np.abs(v) * 1.2) % 1 < 0.5) & (t > 0.15)
        quill = (np.abs(v) < 0.16) & (t < 0.96)
        return np.where(quill[..., None], ramp(bone, 0.95 - t * 0.3), mix(hexa("8a9098"), hexa("d8dce0"), noise)), np.where(quill | barb, 255, 0)
    if element == "arcane":
        if "Sail" in kind:  # rays of the sail, and rags of skin near them
            a, b, L, at = (z, y, 9.6, (-34, -11, 12, 33)) if kind == "EarSail" else (z, np.abs(x), 14.4, (12, 27, 42))
            inside, t = rays(a, b, [(k, L * 0.96) for k in at], 0.62)
            rag = (np.hypot(a, b) < L * 0.45) & (hashed(np.floor(a * 1.3), np.floor(b * 1.3)) > 0.62) & (np.degrees(np.arctan2(b, a)) > at[0]) & (np.degrees(np.arctan2(b, a)) < at[-1])
            return np.where(inside[..., None], ramp(bone, 0.85 - t * 0.5 + (noise - 0.5) * 0.2), hexa("241a38") * (0.8 + 0.5 * noise)[..., None]), np.where(inside | rag, 255, 0)
        t = np.clip(-y / max(dims[1], 1), 0, 1) if kind.startswith("Blade") else np.clip((z + {"HornA": 0, "HornB": 4.5, "HornC": 8, "HornD": 11.6}.get(kind, 0)) / (14.6 if kind.startswith("Horn") else max(dims[2], 1)), 0, 1)
        ring = ((t * (16 if kind.startswith("Horn") else 9)) % 1) < 0.3
        # a last bit of light is left in the tips
        return mix(ramp(bone, 0.25 + t * 0.6 + (noise - 0.5) * 0.15) * np.where(ring, 0.74, 1.0)[..., None], hexa("9a5cd0"), np.clip((t - 0.86) * 4, 0, 0.55)), full
    if kind.startswith("Ram"):
        along = z + {"A": 0, "B": 3.4, "C": 6.8, "D": 10.2, "E": 13.6}[kind[-1]]
        wave = (along * 0.95 + 0.25 * np.sin(x * 2)) % 1
        return ramp(bone, 0.5 + along / 34 + (noise - 0.5) * 0.12) * np.where(wave < 0.26, 0.55, np.where(wave > 0.72, 1.12, 1.0))[..., None], full
    if "Shard" in kind or kind == "MaceEnd":
        t = np.clip((off[1] + dims[1] - y) / max(dims[1], 1), 0, 1) * (0.2 if kind.startswith("T") else 0.85) + (0.8 if kind.startswith("T") else 0)
        return ramp(bone, 0.25 + t * 0.7 + (noise - 0.5) * 0.15), full
    if kind.startswith(("Plate", "Peak", "Mace", "CheekRock")):
        chip = hashed(np.floor(x), np.floor(y), np.floor(z))
        return ramp(bone, 0.25 + chip * 0.35) * np.where(noise > 0.85, 0.7, 1.0)[..., None], full
    return None


def paint(element, model, uv, source):
    """The skeleton skin of the original dragon with the new parts."""
    a = np.asarray(Image.open(source).convert("RGBA")).astype(float)
    a[..., :3] *= TINT[element]
    bone = [hexa(c) for c in BONE[element].split()]
    for c, face, px, py, pos, n, local in tb.texels(model):
        if c["name"] not in uv or px < 0 or py < 0:
            continue
        name = c["name"]
        kind = name[:-1] if name[-1] in "LR" else name
        made = part(element, kind, face, local, c["dimensions"], c["offset"], bone)
        h, w = pos.shape[:2]
        a[py:py + h, px:px + w] = 0 if made is None else np.concatenate([made[0] * 0.82, made[1][..., None]], -1)
    return Image.fromarray(a.clip(0, 255).round().astype("uint8"), "RGBA")
