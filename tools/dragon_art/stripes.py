"""Paints the stripes that light up on the belly, chest, throat and jaws of a dragon that draws breath.

They lie between the plates of the belly and climb the flanks as arrows that point to the head; every element draws its
own line. One texture per element: the game decides how bright every place is, from the belly to the mouth.

usage: stripes.py <repository>
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

import tabula as tb

# colour of the heart of the line, of the line, and of the glow around it
LOOKS = {
    "fire": ("fff6c8", "ff8c1c", "d02c04"),
    "ice": ("f6ffff", "7ce4ff", "2580e0"),
    "lightning": ("ffffff", "a9b4ff", "5b36f2"),
    "water": ("eafffa", "2fe0dc", "0f6cc0"),
    "plant": ("faffc4", "96ec38", "2b8c22"),
    "earth": ("fff0bc", "f2b04c", "94501c"),
    "wind": ("ffffff", "bff8ea", "4fbfb4"),
    "arcane": ("f4c8ff", "c868ff", "6430a4"),
}
# where a piece begins on the way from the hips to the mouth, and the end that looks to the tail
START = {"BodyLower": 7.0, "BodyUpper": 13.7, "Neck1": 11.9, "Neck2": 16.6, "Neck3": 21.0, "Head": 26.5, "HeadFront": 30.3, "Jaw": 29.8}
END = 35.5


def noise(x, seed):
    x = np.asarray(x, float)
    i = np.floor(x)
    f = x - i
    f = f * f * (3 - 2 * f)

    def h(n):
        v = np.sin((n + seed * 17.13) * 127.1) * 43758.5453
        return v - np.floor(v)
    return h(i) * (1 - f) + h(i + 1) * f


def bend(kind, h, d, k):
    """How far the line of an element leaves the straight arrow, at the height h (0 belly, 1 back) of stripe k."""
    if kind == "fire":
        return (noise(h * 5.5, k) - 0.5) * 1.5 + (noise(h * 13, k + 40) - 0.5) * 0.6
    if kind == "lightning":
        z = h * 4.2 + 0.3
        return (np.abs(z - np.floor(z) - 0.5) - 0.25) * 2.6 * (1 - 2 * (np.floor(z) % 2)) * 0.8
    if kind == "water":
        return np.sin(h * 9 + k * 0.9) * 0.55
    if kind == "plant":
        return np.sin(h * 5 + k) * 0.45 + (noise(h * 7, k) - 0.5) * 0.5
    if kind == "earth":
        return (np.floor(noise(h * 6, k) * 3) - 1) * 0.6
    if kind == "wind":
        return -np.sin(h * 3.6) * 1.1
    if kind == "arcane":
        return np.sin(h * 3.1) * 0.5
    return np.zeros_like(h)


def light(kind, d, h, side, belly, lower):
    """Brightness at the distance d from the hips; h from the belly up, side the distance from the middle of the belly."""
    period = 2.8 if kind != "earth" else 3.2
    slant = 2.4 if kind != "wind" else 3.4
    out = np.zeros_like(d)
    up = np.where(belly, 0, h)
    way = d - np.where(belly, -np.abs(side) * 0.45, slant * h)  # arrows: the higher, the further back
    way = d + np.where(belly, np.abs(side) * 0.42 - 0.9, slant * h - 0.9 + 0.9)
    base = np.round(way / period)
    for k in (base - 1, base, base + 1):
        length = 0.55 + 0.3 * noise(k * 1.7, 3) if not lower else 0.42
        reach = np.clip(1 - up / length, 0, 1)
        off = np.abs(way - k * period - np.where(belly, 0, bend(kind, h, d, k)))
        width = 0.3 + 0.36 * reach ** 0.6
        line = np.clip(1 - off / (width * 1.6), 0, 1) * np.where(reach > 0, 0.35 + 0.65 * reach ** 0.5, 0)
        out = np.maximum(out, line)
    if kind == "ice":  # needles that leave the lines
        n = np.abs(((way * 1.0) % period) - period / 2) / period
        out = np.maximum(out, np.where((np.abs(h * 6 - np.round(h * 6)) < 0.14) & (h < 0.45) & (n < 0.32) & ~belly, 0.45, 0))
    if kind == "plant":  # and leaves
        out = np.maximum(out, np.where((noise(d * 2.1, 5) > 0.72) & (noise(h * 9 + d, 9) > 0.66) & (h < 0.55), 0.5, 0))
    # the seam along the middle of the belly joins them all
    out = np.maximum(out, np.where(belly, np.clip(1 - np.abs(side) / 0.75, 0, 1) * 0.95, 0))
    return out


def paint(model, kind):
    a = np.zeros((tb.TH * tb.SCALE, tb.TW * tb.SCALE, 4), np.uint8)
    core, mid, dark = (np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], float) for c in LOOKS[kind])
    for c, face, px, py, pos, n, local in tb.texels(model):
        name = c["name"]
        chest = name == "BodyUpper" and face == "front"
        if name not in START or face in ("top", "back") or face == "front" and not chest:
            continue
        oy, dy = c["offset"][1], c["dimensions"][1]
        d = START[name] - local[..., 2] if name != "BodyLower" else 7.0 - local[..., 2]
        h = np.clip((oy + dy - local[..., 1]) / dy, 0, 1)
        belly = np.full(d.shape, face == "bottom" or chest)
        if chest:  # what shows of the breast under the neck
            d = d + h * 4.5
        lower = name in ("Jaw", "HeadFront", "Head")
        if name == "HeadFront" and face == "bottom":
            continue
        v = light(kind, d, h, local[..., 0], belly, lower)
        if name in ("Head", "HeadFront"):
            v = v * (h < 0.5)
        if name == "BodyLower":  # it begins softly behind the ribs
            v = v * np.clip((d - 0.5) / 4, 0, 1)
        col = np.where(v[..., None] > 0.62, core + (mid - core) * np.clip((1 - v[..., None]) / 0.38, 0, 1),
                       mid + (dark - mid) * np.clip((0.62 - v[..., None]) / 0.4, 0, 1))
        alpha = np.where(v > 0.14, 110 + 145 * np.clip((v - 0.14) / 0.36, 0, 1), 0)
        # and the skin between the lines is lit from within, most of all below
        glow = np.where(belly, 1, np.clip(1 - h * 1.5, 0, 1)) * (0.35 if lower else 1) * (np.clip((d - 0.5) / 4, 0, 1) if name == "BodyLower" else 1)
        between = (alpha == 0) & (glow > 0.1)
        col = np.where(between[..., None], dark, col)
        alpha = np.where(between, 40 + 78 * glow, alpha)
        hh, ww = d.shape
        a[py:py + hh, px:px + ww, :3] = col.clip(0, 255)
        a[py:py + hh, px:px + ww, 3] = alpha
    return Image.fromarray(a)


def main(root):
    for kind in LOOKS:
        for project in ("iceandfire", "elements"):
            home = Path(root) / project / "src/main/resources/assets/iceandfire"
            model = home / f"models/tabula/{kind}dragon/{kind}dragon_ground.tbl"
            if model.exists():
                paint(tb.load(model), kind).save(home / f"textures/entity/{kind}dragon/breath_stripes.png", optimize=True)


if __name__ == "__main__":
    main(sys.argv[1])
