"""Reads and writes the dragon .tbl models, maps every texel to its place on the body and draws previews."""
import io
import json
import math
import zipfile

import numpy as np
from PIL import Image

TW, TH, SCALE = 256, 128, 2  # model UV units and texture pixels per unit


def load(path):
    with zipfile.ZipFile(path) as z:
        return json.loads(z.read("model.json"))


def save(model, path, texture):
    buf = io.BytesIO()
    texture.save(buf, "PNG")
    with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as z:
        for name, data in (("model.json", json.dumps(model, separators=(",", ":"))), ("texture.png", buf.getvalue())):
            z.writestr(zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0)), data, zipfile.ZIP_DEFLATED)


def walk(model):
    """Yields (cube, parent) depth first."""
    def go(c, parent):
        yield c, parent
        for k in c["children"]:
            yield from go(k, c)
    for c in model["cubes"]:
        yield from go(c, None)


def rot(rx, ry, rz):
    rx, ry, rz = (math.radians(a) for a in (rx, ry, rz))
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    x = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    y = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    z = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return z @ y @ x


def placed(model):
    """Yields (cube, R, t): the transform of every cube to model space (y points down, the head to -z)."""
    def go(c, R, t):
        t2 = t + R @ np.array(c["position"], float)
        R2 = R @ rot(*c["rotation"])
        yield c, R2, t2
        for k in c["children"]:
            yield from go(k, R2, t2)
    for c in model["cubes"]:
        yield from go(c, np.eye(3), np.zeros(3))


def faces(c):
    """(name, (u0, v0, w, h), origin, du, dv) of the faces of a cube, in cube space per UV unit."""
    dx, dy, dz = c["dimensions"]
    ox, oy, oz = c["offset"]
    u, v = c["txOffset"]
    X, Y, Z = np.eye(3)
    o = np.array([ox, oy, oz], float)
    out = []
    mir = c.get("txMirror")
    west, east = (o + Z * dz, -Z, Y), (o + X * dx, Z, Y)
    if mir:
        west, east = east, west
        west, east = (west[0] + Z * dz, -Z, Y), (east[0] - Z * dz, Z, Y)
    fx = (lambda p: (p + X * dx, -X)) if mir else (lambda p: (p, X))
    if dy and dz:
        out.append(("west", (u, v + dz, dz, dy), *west))
        out.append(("east", (u + dz + dx, v + dz, dz, dy), *east))
    if dx and dz:
        p, d = fx(o + Z * dz)
        out.append(("top", (u + dz, v, dx, dz), p, d, -Z))
        p, d = fx(o + Z * dz + Y * dy)
        out.append(("bottom", (u + dz + dx, v, dx, dz), p, d, -Z))
    if dx and dy:
        p, d = fx(o)
        out.append(("front", (u + dz, v + dz, dx, dy), p, d, Y))
        p, d = fx(o + Z * dz)
        out.append(("back", (u + dz + dx + dz, v + dz, dx, dy), p + d * dx, -d, Y))
    return out


def texels(model):
    """Yields (cube, face, px, py, position[h, w, 3], normal, local[h, w, 2]) with one entry per texture pixel."""
    for c, R, t in placed(model):
        for name, (u, v, w, h), o, du, dv in faces(c):
            a = (np.arange(w * SCALE) + 0.5) / SCALE
            b = (np.arange(h * SCALE) + 0.5) / SCALE
            local = o + a[None, :, None] * du + b[:, None, None] * dv
            pos = local @ R.T + t
            n = R @ np.cross(du, dv)
            yield c, name, int(u * SCALE), int(v * SCALE), pos, n, local


def render(model, texture, yaw=35, pitch=15, size=900, zoom=None, glow=None, bg=(120, 150, 170), center=None):
    """Orthographic preview with the light of Minecraft."""
    tex = np.asarray(texture.convert("RGBA")).astype(float)
    glw = np.asarray(glow.convert("RGBA")).astype(float) if glow else None
    V = rot(pitch, 0, 0) @ rot(0, yaw, 0)
    quads = []
    for c, R, t in placed(model):
        for name, (u, v, w, h), o, du, dv in faces(c):
            p = np.array([o, o + du * w, o + dv * h]) @ R.T + t
            quads.append((p @ V.T, (u, v, w, h), R @ np.cross(du, dv)))
    allp = np.concatenate([q[0] for q in quads])
    lo, hi = allp.min(0), allp.max(0)
    zoom = zoom or 0.94 * size / max(hi[0] - lo[0], hi[1] - lo[1])
    mid = (lo + hi) / 2 if center is None else V @ np.array(center, float)
    img = np.zeros((size, size, 3)) + bg
    zb = np.full((size, size), 1e9)
    L1, L2 = np.array([0.2, -1, -0.7]), np.array([-0.2, -1, 0.7])
    L1, L2 = L1 / np.linalg.norm(L1), L2 / np.linalg.norm(L2)
    for p, (u, v, w, h), n in quads:
        s = (p[:, :2] - mid[:2]) * zoom + size / 2
        A = np.array([s[1] - s[0], s[2] - s[0]]).T
        if abs(np.linalg.det(A)) < 1e-6:
            continue
        x0, y0 = np.floor(np.minimum(s.min(0), s[1] + s[2] - s[0])).astype(int)
        x1, y1 = np.ceil(np.maximum(s.max(0), s[1] + s[2] - s[0])).astype(int)
        x0, y0, x1, y1 = max(x0, 0), max(y0, 0), min(x1, size), min(y1, size)
        if x0 >= x1 or y0 >= y1:
            continue
        gx, gy = np.meshgrid(np.arange(x0, x1) + 0.5, np.arange(y0, y1) + 0.5)
        ab = np.linalg.inv(A) @ np.array([gx.ravel() - s[0, 0], gy.ravel() - s[0, 1]])
        a, b = ab[0].reshape(gx.shape), ab[1].reshape(gx.shape)
        ok = (a >= 0) & (a < 1) & (b >= 0) & (b < 1)
        z = p[0, 2] + a * (p[1, 2] - p[0, 2]) + b * (p[2, 2] - p[0, 2])
        ok &= z < zb[y0:y1, x0:x1] - 1e-3
        tx = np.clip((u * SCALE + a * w * SCALE).astype(int), 0, tex.shape[1] - 1)
        ty = np.clip((v * SCALE + b * h * SCALE).astype(int), 0, tex.shape[0] - 1)
        col = tex[ty, tx]
        ok &= col[..., 3] > 25
        n = n / (np.linalg.norm(n) or 1)
        light = min(1, 0.4 + 0.6 * (max(0, abs(n @ L1) if w * h and 0 else n @ L1) + max(0, n @ L2)))
        rgb = col[..., :3] * light
        if glw is not None:
            g = glw[ty, tx]
            rgb = np.where(g[..., 3:] > 25, g[..., :3], rgb)
        img[y0:y1, x0:x1][ok] = rgb[ok]
        zb[y0:y1, x0:x1][ok] = z[ok]
    return Image.fromarray(img.clip(0, 255).astype("uint8"))
