"""Pictures of the clothes on somebody, side by side: python3 look.py <picture> <names of suits>"""
import sys, tempfile
from concurrent.futures import ProcessPoolExecutor
from kit import *
import suits


NEAR = '-near' in sys.argv


def one(n):
    r = suits.SUITS[n](); r.settle(); try_on(r); p = Path(tempfile.mkdtemp()) / 'a.png'
    if NEAR: r.sheet(p, views=((0, -4), (35, -14), (-60, -8)), size=(420, 420), zoom=24, center=(0, 27.5, 0))
    else: r.sheet(p, views=((28, -6), (205, -6)), size=(300, 480), zoom=11.2, center=(0, 17.6, 0))
    return p


if __name__ == '__main__':
    with ProcessPoolExecutor(4) as pool: ims = [Image.open(p).convert('RGB') for p in pool.map(one, [a for a in sys.argv[2:] if a[0] != '-'])]
    per = 2 if NEAR else 4; W, H = ims[0].size; out = Image.new('RGB', (W * min(per, len(ims)), H * -(-len(ims) // per)), (40, 40, 44))
    for i, im in enumerate(ims): out.paste(im, (i % per * W, i // per * H))
    out.save(sys.argv[1]); print(out.size)
