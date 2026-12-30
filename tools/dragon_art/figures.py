"""Dragons as they are drawn in the bestiary: the real models from the side, brought down to the few pixels and the dark line of the old drawings."""
from pathlib import Path

import numpy as np
from PIL import Image

import tabula as tb

ROOT = Path(__file__).resolve().parents[2]
FINE = 6  # samples for every pixel, in each direction
INK = (14, 10, 12)


def assets(kind):
    for m in ("elements", "iceandfire"):
        d = ROOT / m / "src/main/resources/assets/iceandfire"
        if (d / f"models/tabula/{kind}dragon").is_dir():
            return d
    raise SystemExit("no such dragon: " + kind)


def skin(kind, color, stage, runes=False):
    """The skin and what shines on it (which gets no shadow)."""
    d = assets(kind) / f"textures/entity/{kind}dragon"
    open_ = lambda n: Image.open(d / n).convert("RGBA")
    base = open_(f"{color}_{stage}.png")
    shine = Image.new("RGBA", base.size)
    if runes and (d / f"{color}_{stage}_glow.png").exists():
        shine.alpha_composite(open_(f"{color}_{stage}_glow.png"))
    return base, shine, open_(f"{color}_{stage}_eyes.png")


def pose(kind, body, head=None, legs="flying", change=None):
    """The model with its wings and spine as in one of its poses, and the head and the legs as in others."""
    get = lambda n: tb.load(assets(kind) / f"models/tabula/{kind}dragon/{kind}dragon_{n}.tbl")
    model = get(body)
    for other, names in ((head, ("Neck", "Head", "Jaw")), (legs, ("Thigh", "Leg", "Toe"))):
        if not other:
            continue
        turn = {c["name"]: c["rotation"] for c, _ in tb.walk(get(other))}
        for c, _ in tb.walk(model):
            if c["name"].startswith(names) and "Plume" not in c["name"]:
                c["rotation"] = list(turn.get(c["name"], c["rotation"]))
    for name, by in (change or {}).items():
        for c, _ in tb.walk(model):
            if c["name"] == name:
                c["rotation"] = [a + b for a, b in zip(c["rotation"], by)]
    return model


def far(name):
    """What is on the other side of it is not drawn, as in the old plates: one wing, one leg."""
    return name in ("armR1", "ThighR")


def side(model, base, shine, eyes, wide, turn=-90, tilt=0, both=False):
    """Colour, depth and part of every fine sample, looked at from the side with the head to the right; where the mouth is, too."""
    tex, lit, eye = np.asarray(base).astype(float), np.asarray(shine).astype(float), np.asarray(eyes).astype(float)
    kx, ky = tex.shape[1] / tb.TW, tex.shape[0] / tb.TH
    V = tb.rot(tilt, 0, 0) @ tb.rot(0, turn, 0)
    quads, hidden, mouth, skins = [], set(), None, set()

    def go(c, R, t, off):
        off = off or not both and far(c["name"])
        if off:
            hidden.add(id(c))
        for k in c["children"]:
            go(k, None, None, off)
    for c in model["cubes"]:
        go(c, None, None, False)
    for i, (c, R, t) in enumerate(tb.placed(model)):
        if id(c) in hidden or c.get("hidden"):
            continue
        if c["name"].startswith("membrane"):
            skins.add(i)
        if c["name"] == "HeadFront":
            mouth = (R @ np.array([0, 1.2, -5.0]) + t) @ V.T
        for name, (u, v, w, h), o, du, dv in tb.faces(c):
            p = np.array([o, o + du * w, o + dv * h]) @ R.T + t
            quads.append((p @ V.T, (u, v, w, h), V @ (R @ np.cross(du, dv)), i))
    every = np.concatenate([np.vstack([q[0], q[0][1] + q[0][2] - q[0][0]]) for q in quads])
    lo, hi = every.min(0), every.max(0)
    zoom = wide * FINE / (hi[0] - lo[0])
    W, H = wide * FINE, int(np.ceil((hi[1] - lo[1]) * zoom / FINE)) * FINE
    img, deep, part, look = np.zeros((H, W, 3)), np.full((H, W), 1e9), np.full((H, W), -1), np.zeros((H, W))
    for p, (u, v, w, h), n, i in quads:
        s = (p[:, :2] - lo[:2]) * zoom
        A = np.array([s[1] - s[0], s[2] - s[0]]).T
        if abs(np.linalg.det(A)) < 1e-6:
            continue
        x0, y0 = np.maximum(np.floor(np.minimum(s.min(0), s[1] + s[2] - s[0])).astype(int), 0)
        x1, y1 = np.minimum(np.ceil(np.maximum(s.max(0), s[1] + s[2] - s[0])).astype(int), (W, H))
        if x0 >= x1 or y0 >= y1:
            continue
        gx, gy = np.meshgrid(np.arange(x0, x1) + 0.5, np.arange(y0, y1) + 0.5)
        ab = np.linalg.inv(A) @ np.array([gx.ravel() - s[0, 0], gy.ravel() - s[0, 1]])
        a, b = ab[0].reshape(gx.shape), ab[1].reshape(gx.shape)
        z = p[0, 2] + a * (p[1, 2] - p[0, 2]) + b * (p[2, 2] - p[0, 2])
        ok = (a >= 0) & (a < 1) & (b >= 0) & (b < 1) & (z < deep[y0:y1, x0:x1] - 1e-3)
        tx, ty = np.clip(((u + a * w) * kx).astype(int), 0, tex.shape[1] - 1), np.clip(((v + b * h) * ky).astype(int), 0, tex.shape[0] - 1)
        col, glow, sees = tex[ty, tx], lit[ty, tx], eye[ty, tx]
        ok &= col[..., 3] > 25
        n = n / (np.linalg.norm(n) or 1)
        light = 0.84 + 0.10 * abs(n[2]) - 0.20 * n[1]  # from above and a little from the front
        k = glow[..., 3:] / 255
        rgb = np.clip(col[..., :3] * light, 0, 255) * (1 - k) + glow[..., :3] * k
        seen = sees[..., 3] > 60
        rgb[seen] = sees[seen][:, :3]
        img[y0:y1, x0:x1][ok], deep[y0:y1, x0:x1][ok], part[y0:y1, x0:x1][ok], look[y0:y1, x0:x1][ok] = rgb[ok], z[ok], i, seen[ok]
    return img, deep, part, np.isin(part, list(skins)), look, (None if mouth is None else ((mouth[0] - lo[0]) * zoom / FINE, (mouth[1] - lo[1]) * zoom / FINE)), zoom / FINE


def down(img, deep, part, skins, look, near=1.6, colors=30, bright=1.0, rich=1.2):
    """The few pixels: in each one what fills most of it, a dark line where something stands before something else, and few colours."""
    H, W = part.shape[0] // FINE, part.shape[1] // FINE
    cell = lambda a: a.reshape(H, FINE, W, FINE, *a.shape[2:]).swapaxes(1, 2).reshape(H, W, FINE * FINE, *a.shape[2:])
    c, d, p, web, sees = cell(img), cell(deep), cell(part), cell(skins).mean(-1) > 0.5, cell(look) > 0
    on = p >= 0
    full = on.mean(-1) > 0.42
    for _ in range(3):  # the thin ends of a ribbon: a few loose dots say nothing
        p1 = np.pad(full, 1)
        full &= sum(np.roll(p1, (dy, dx), (0, 1)).astype(int) for dy in (-1, 0, 1) for dx in (-1, 0, 1) if dy or dx)[1:-1, 1:-1] > 1
    out, z = np.zeros((H, W, 3)), np.full((H, W), 1e9)
    for y, x in zip(*np.nonzero(full)):
        front = d[y, x] <= np.median(d[y, x][on[y, x]]) + 0.8
        use = on[y, x] & front
        out[y, x], z[y, x] = c[y, x][use].mean(0), d[y, x][use].mean()
    grey = out.mean(-1, keepdims=True)
    out = np.clip((grey + (out - grey) * rich) * bright, 0, 255)
    rgb = Image.fromarray(out.astype("uint8")).quantize(colors, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE).convert("RGB")
    out = np.asarray(rgb).astype(float)
    pad, bones = np.pad(z, 1, constant_values=1e9), np.pad(full & ~web, 1)
    line, thin = np.zeros((H, W), bool), np.zeros((H, W), bool)
    for dy, dx in ((0, 1), (1, 0), (0, -1), (-1, 0)):
        other = pad[1 + dy:H + 1 + dy, 1 + dx:W + 1 + dx]
        line |= full & (other < z - near)
        if dy:  # under and over the bones of a wing
            thin |= full & web & bones[1 + dy:H + 1 + dy, 1 + dx:W + 1 + dx]
    out[thin] = out[thin] * 0.45
    out[line] = out[line] * 0.30
    share = sees.mean(-1)
    if share.max() > 0.05:  # an eye is smaller than a pixel: it gets one all the same, and a dark one before it
        y, x = np.unravel_index(share.argmax(), share.shape)
        seen = c[y, x][sees[y, x]].mean(0)
        out[y, x] = np.clip(seen * 255 / max(seen.max(), 1), 0, 255)
        for dx in (-1, 1):
            if share[y, x + dx] < 0.4:
                out[y, x + dx] = out[y, x + dx] * 0.3
    big = np.zeros((H + 2, W + 2, 4))
    big[1:-1, 1:-1] = np.where(full[..., None], np.concatenate([out, np.full((H, W, 1), 255.0)], -1), 0)
    f = np.pad(full, 1)
    rim = np.zeros_like(f)
    for dy, dx in ((0, 1), (1, 0), (0, -1), (-1, 0)):
        rim |= np.roll(f, (dy, dx), (0, 1))
    big[rim & ~f] = (*INK, 255)
    return Image.fromarray(big.astype("uint8"), "RGBA")


def figure(kind, color, wide, body="flight5", head=None, legs="wing_blast3", stage=4, change=None, runes=False, both=False, turn=-90, tilt=0, **look):
    """@return the picture and where its mouth is in it"""
    img, deep, part, skins, eyes, mouth, zoom = side(pose(kind, body, head, legs, change), *skin(kind, color, stage, runes), wide, turn, tilt, both)
    return down(img, deep, part, skins, eyes, **look), (mouth[0] + 1, mouth[1] + 1)


if __name__ == "__main__":
    import sys
    paper = (214, 200, 170, 255)
    shown = [figure(k, c, 184)[0] for k, c in (a.split(":") for a in sys.argv[2:])]
    sheet = Image.new("RGBA", (400, sum(s.height + 6 for s in shown) // 2 + 60), paper)
    x = y = 0
    for i, s in enumerate(shown):
        sheet.alpha_composite(s, (4 + 200 * (i % 2), y))
        if i % 2:
            y += max(s.height, shown[i - 1].height) + 4
    old = Image.open(ROOT / "iceandfire/src/main/resources/assets/iceandfire/textures/gui/bestiary/drawings_firedragon.png").convert("RGBA").crop((0, 0, 380, 80))
    sheet = sheet.crop((0, 0, 400, y + 90))
    sheet.alpha_composite(old, (0, y + 4))
    sheet.resize((sheet.width * 3, sheet.height * 3), 0).convert("RGB").save(sys.argv[1])
