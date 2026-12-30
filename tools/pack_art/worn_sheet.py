"""python3 worn_sheet.py out.png name,name [yaws] : packs from several sides, to look at them"""
import sys
from multiprocessing import Pool
from PIL import Image
import sculpts
from model import preview

ACCENT = dict(satchel=(0x9A, 0x4A, 0x2A), adventurer_pack=(0x3F, 0x6E, 0x4A), explorer_pack=(0x2F, 0x5D, 0x8C), titan_pack=(255, 0x7A, 0x1E))


def one(a):
    n, yaws, size = a
    parts = sculpts.build([n])[n]
    print(n, sum(len(p['quads']) // 8 for p in parts), flush=True)
    return [preview(parts, y, color=ACCENT.get(n, (200, 80, 40)), size=size, zoom=size / 24, jaw=.5) for y in yaws]


if __name__ == '__main__':
    names = list(sculpts.ALL) if sys.argv[2] == 'all' else sys.argv[2].split(',')
    yaws = [float(y) for y in (sys.argv[3] if len(sys.argv) > 3 else '180,215,145,30').split(',')]
    size = int(sys.argv[4]) if len(sys.argv) > 4 else 300
    with Pool(4) as pool: rows = pool.map(one, [(n, yaws, size) for n in names])
    ims = [i for r in rows for i in r]; w, h = ims[0].size
    c = len(yaws) if len(names) < 4 else len(yaws) * (3 if len(yaws) < 3 else 2)
    out = Image.new('RGB', (c * w, -(-len(ims) // c) * h))
    for k, i in enumerate(ims): out.paste(i, (k % c * w, k // c * h))
    out.save(sys.argv[1])
