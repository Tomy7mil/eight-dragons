"""Draws dragons in motion without the game: compiles the same classes that move them there and paints contact sheets.

usage: studio.py <family> <out.png> <view yaw,pitch,zoom> <columns> "<scene> <size> <tick,tick...> [value]" ...
"""
import os
import re
import subprocess
import sys
import tempfile
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
import stripes  # noqa: E402
import tabula as tb  # noqa: E402

ROOT = Path(os.environ.get("STUDIO_ROOT", HERE.parents[2]))  # another copy of the repository can lend its models
JAVA = Path(os.environ.get("JAVA_HOME", "/usr/lib/jvm/java-25-openjdk-amd64")) / "bin"
CORE = HERE.parents[2] / "iceandfire/src/main/java/com/iafenvoy/iceandfire/render/dragon"
SKIN = {"fire": "red", "ice": "blue", "lightning": "electric", "water": "tidal", "plant": "verdant", "earth": "granite", "wind": "cirrus"}


def assets(family):
    for m in ("iceandfire", "elements"):
        d = ROOT / m / "src/main/resources/assets/iceandfire"
        if (d / f"models/tabula/{family}dragon").is_dir():
            return d
    raise SystemExit("no such dragon: " + family)


def skin(family, stage=4):
    d = assets(family) / f"textures/entity/{family}dragon"
    f = d / f"{SKIN.get(family)}_{stage}.png"
    if not f.exists():
        f = sorted(p for p in d.glob(f"*_{stage}.png") if "skeleton" not in p.name)[0]
    return Image.open(f).convert("RGBA").resize((512, 256), 0)


def frames(family, jobs):
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        lines = []
        for f in sorted((assets(family) / f"models/tabula/{family}dragon").glob("*.tbl")):
            lines.append(f.stem.split("_", 1)[1])
            for c, _ in tb.walk(tb.load(f)):
                lines.append("\t".join([c["name"], *(str(v) for v in c["position"] + c["rotation"])]))
        (tmp / "poses").write_text("\n".join(lines))
        (tmp / "jobs").write_text("\n".join(jobs))
        core = [str(CORE / n) for n in ("Ease.java", "Rig.java", "DragonMotion.java", "Posture.java")]
        quiet = {k: v for k, v in os.environ.items() if k not in ("JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS")}
        subprocess.run([JAVA / "javac", "-nowarn", "-d", tmp, *core, HERE / "com/iafenvoy/iceandfire/render/dragon/Studio.java"], check=True, env=quiet)
        subprocess.run([JAVA / "java", *(["-Dcheck=true"] if os.environ.get("CHECK") else []), "-cp", tmp, "com.iafenvoy.iceandfire.render.dragon.Studio", tmp / "poses", tmp / "jobs", tmp / "out"], check=True, env=quiet)
        out = []
        for line in (tmp / "out").read_text().splitlines():
            w = re.split(r"[\t ]", line)
            if w[0] == "frame":
                out.append({"name": w[1], "b": {}, "e": {}})
            elif w[0] in "be":
                out[-1][w[0]][w[1]] = [float(v) for v in w[2:5]]
            else:
                out[-1][w[0]] = [float(v) for v in w[1:]]
        return out


GLOW = {}


def lit(family, model, light):
    """The skin with the stripes on it as bright as they are now."""
    over = np.asarray(stripes.paint(tb.load(assets(family) / f"models/tabula/{family}dragon/{family}dragon_ground.tbl"), family)).astype(float)
    base = np.asarray(skin(family)).astype(float).copy()
    mark = np.zeros_like(base)
    for c, face, px, py, pos, n, local in tb.texels(model):
        if c["name"] in stripes.START:
            d = stripes.START[c["name"]] - local[..., 2] if c["name"] != "BodyLower" else 7 - local[..., 2]
            k = np.interp(np.clip(d / stripes.END, 0, 1), np.linspace(0, 1, len(light)), light)[..., None].clip(0, 1)
            h, w = d.shape
            o = over[py:py + h, px:px + w]
            a = o[..., 3:] / 255 * k
            b = base[py:py + h, px:px + w]
            mark[py:py + h, px:px + w, :3] = b[..., :3] * (1 - a) + o[..., :3] * a
            mark[py:py + h, px:px + w, 3] = np.where(a[..., 0] > 0.12, 255, 0)
    GLOW["over"] = Image.fromarray(mark.astype("uint8"))
    return Image.fromarray(base.astype("uint8"))


def draw(args):
    GLOW.clear()
    family, f, view, follow = args
    yaw, pitch, zoom = view
    model = tb.load(assets(family) / f"models/tabula/{family}dragon/{family}dragon_ground.tbl")
    grow = {"BodyUpper": f["swell"][0], "Neck1": f["swell"][1], "Neck2": f["swell"][2], "Neck3": f["swell"][3]}
    for c, _ in tb.walk(model):
        if c["name"] in f["b"]:
            c["rotation"] = f["b"][c["name"]]
        elif c["name"] in f["e"]:
            c["rotation"] = [a + b for a, b in zip(c["rotation"], f["e"][c["name"]])]
    model["cubes"][0]["position"] = f["body"]
    heading, tip, x, y, z, unit = f["root"]

    def placed(m):
        up = np.array([0, 24.0, 0])

        def go(c, R, t):
            t2 = t + R @ np.array(c["position"], float)
            R2 = R @ tb.rot(*c["rotation"])
            s = grow.get(c["name"], 1)
            yield c, R2 * np.array([s, s, 1 + (s - 1) * 0.3]), t2
            for k in c["children"]:
                yield from go(k, R2, t2)
        base = tb.rot(0, heading - follow, 0) @ tb.rot(tip, 0, 0)
        for c in m["cubes"]:
            yield from go(c, base, up - base @ up)
    tb_placed, tb.placed = tb.placed, placed
    try:
        size = 330
        if os.environ.get("BARE"):  # without the skin of the wings, to see the legs
            for c, _ in tb.walk(model):
                if "membrane" in c["name"] or "finger" in c["name"]:
                    c["dimensions"] = [0, 0, 0]
        glow = lit(family, model, f["light"]) if max(f["light"]) > 0 else None
        img = tb.render(model, skin(family) if glow is None else glow, yaw=yaw, pitch=pitch, size=size, zoom=zoom, center=(0, 10, 4), glow=GLOW.get("over"))
    finally:
        tb.placed = tb_placed
    d = ImageDraw.Draw(img)
    V = tb.rot(pitch, 0, 0) @ tb.rot(0, yaw, 0)
    mid = V @ np.array([0, 10, 4.0])
    # marks on the floor, every 16 units of the world, to see whether feet slide
    a = np.radians(180 - follow)
    ground = y / unit
    if ground < 60:
        for gx in range(-64, 65, 16):
            for gz in range(-64, 65, 16):
                wx, wz = gx - (x / unit) % 16, gz - (z / unit) % 16
                m = np.array([-(wx * np.cos(a) - wz * np.sin(a)), 24 + ground, wx * np.sin(a) + wz * np.cos(a)])
                q = (V @ m - mid)[:2] * zoom + size / 2
                d.point([tuple(q), (q[0] + 1, q[1])], fill=(20, 40, 20))
    d.text((4, 4 + int(os.environ.get("CUT", "0,0").split(",")[0])), f["name"], fill=(0, 0, 0))
    return img


def sheet(family, out, view, columns, jobs):
    fs = frames(family, jobs)
    if os.environ.get("CHECK"):
        return
    with ProcessPoolExecutor(3) as ex:
        cut = [int(v) for v in os.environ.get("CUT", "0,330").split(",")]
        ims = list(ex.map(draw, [(family, f, view, 0 if f["name"].startswith(("spin", "tail", "turn")) else f["root"][0]) for f in fs]))
        ims = [i.crop((0, cut[0], 330, cut[1])) for i in ims]
    w, h = ims[0].size
    s = Image.new("RGB", (w * columns, h * ((len(ims) + columns - 1) // columns)))
    for i, im in enumerate(ims):
        s.paste(im, (w * (i % columns), h * (i // columns)))
    s.save(out)


if __name__ == "__main__":
    sheet(sys.argv[1], sys.argv[2], [float(v) for v in sys.argv[3].split(",")], int(sys.argv[4]), sys.argv[5:])
