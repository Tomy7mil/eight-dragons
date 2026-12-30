"""Weapon and tool icons of an element, drawn with tools/weapon_art. usage: weapons.py <element>"""
import json
import sys
from multiprocessing import Pool
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools/weapon_art"))
import render, shapes

OUT = ROOT / "elements/src/main/resources/assets"


def run(job):
    path, kind, mat = job
    im = render.draw(kind, render.MATERIALS[mat])
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path, optimize=True)
    if im.height > 32:
        Path(str(path) + ".mcmeta").write_text(json.dumps({"animation": {"frametime": render.MATERIALS[mat].time}}))


def main(e):
    jobs = [(OUT / f"spartanfire/textures/item/{e}_{m}_{t}.png", t, f"{e}_{m}") for m in ("dragon_bone", "dragonsteel") for t in shapes.TYPES]
    item = OUT / "iceandfire/textures/item"
    jobs += [(item / f"dragonsteel_{e}_{t}.png", t, f"{e}_dragonsteel") for t in shapes.TOOLS]
    jobs.append((item / f"dragon_sword_{e}.png", "sword", f"{e}_dragon_bone"))
    with Pool(4) as pool:
        pool.map(run, jobs, chunksize=4)
    print(len(jobs), "icons")


if __name__ == "__main__":
    main(sys.argv[1])
