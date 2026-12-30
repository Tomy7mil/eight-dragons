"""python3 parts.py [race ...]            writes the parts to the resources of dragon_heroes
python3 parts.py look out.png race [yaw,yaw] [armor] [skin]   only draws a sheet: three shapes, several palettes"""
import json, os, sys
from concurrent.futures import ProcessPoolExecutor
from PIL import Image
from parts_lib import ROOT, preview, races
import parts_kin, parts_wild, parts_deep

ALL = {**parts_kin.SETS, **parts_wild.SETS, **parts_deep.SETS}
OUT = os.path.join(ROOT, 'resources', 'assets', 'dragon_heroes')


def write(name):
    race, shape = name.rsplit('_', 1)
    data, img = ALL[race][int(shape)]().build()
    os.makedirs(os.path.join(OUT, 'parts'), exist_ok=True)
    os.makedirs(os.path.join(OUT, 'textures', 'body'), exist_ok=True)
    json.dump(data, open(os.path.join(OUT, 'parts', name + '.json'), 'w'), separators=(',', ':'))
    img.save(os.path.join(OUT, 'textures', 'body', name + '.png'), optimize=True)
    return name, len(data['joints']), sum(len(j['quads']) // 11 for j in data['joints']), data['size']


def shot(job):
    race, shape, main, accent, more = job
    data, img = ALL[race][shape]().build()
    m, a, _ = races()[race]
    return preview(data, img, m[main], a[accent], **more), sum(len(j['quads']) // 11 for j in data['joints'])


if __name__ == '__main__':
    with ProcessPoolExecutor(4) as pool:
        if sys.argv[1:2] == ['look']:
            out, names, yaws = sys.argv[2], sys.argv[3].split(','), [float(y) for y in (sys.argv[4] if len(sys.argv) > 4 else '25,205').split(',')]
            armor = sys.argv[5] if len(sys.argv) > 5 and sys.argv[5] != '-' else None
            skins = sys.argv[6].split(',') if len(sys.argv) > 6 else ['steve', 'alex', 'zuri']
            only = [int(s) for s in sys.argv[7].split(',')] if len(sys.argv) > 7 else [0, 1, 2]
            zoom = float(sys.argv[8]) if len(sys.argv) > 8 else 11
            jobs = [(r, s, *((0, 0) if os.environ.get('FIRST') else ((s * 3 + k) % 8, (s * 2 + k) % 6)), dict(yaw=y, armor=armor, skin=skins[s % len(skins)], slim=skins[s % len(skins)] != 'steve', zoom=zoom, centre=(0, 9 if zoom < 16 else 1 if zoom < 18 else -4), size=(330, 500) if zoom < 16 else (420, 460)))
                    for k, r in enumerate(names) for s in only for y in yaws]
            ims = list(pool.map(shot, jobs))
            w, h = ims[0][0].size
            cols = len(yaws) * len(only)
            sheet = Image.new('RGB', (w * cols, h * len(names)))
            for i, (im, _) in enumerate(ims): sheet.paste(im, (i % cols * w, i // cols * h))
            sheet.save(out)
            print([n for _, n in ims[::len(yaws)]])
        else:
            for line in pool.map(write, [f'{r}_{s}' for r in (sys.argv[1:] or ALL) for s in range(3)]): print(*line)
