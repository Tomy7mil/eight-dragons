"""Contact sheet of the icons, to look at them: python3 sheet.py out.png [scale]"""
import sys
from PIL import Image, ImageDraw
from icons import ICONS, draw


def sheet(names, scale=4, columns=12, background=(139, 139, 139)):
    cell = 32 * scale + 8
    out = Image.new('RGB', (columns * cell, -(-len(names) // columns) * (cell + 12)), background)
    d = ImageDraw.Draw(out)
    for k, n in enumerate(names):
        x, y = k % columns * cell + 4, k // columns * (cell + 12) + 4
        im = draw(n, 0).resize((32 * scale, 32 * scale), 0)
        out.paste(im, (x, y), im)
        d.text((x, y + 32 * scale), n[:20], fill=(20, 20, 20))
    return out


if __name__ == '__main__': sheet(sys.argv[3].split(',') if len(sys.argv) > 3 else list(ICONS), int(sys.argv[2]) if len(sys.argv) > 2 else 4).save(sys.argv[1])
