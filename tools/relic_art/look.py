import sys
from PIL import Image
from textures import *
def paste(d, s, cols, bg=(70, 70, 90)):
    n = list(d); o = Image.new('RGB', (cols * s, -(-len(n) // cols) * s), bg)
    for k, i in enumerate(n):
        im = d[i]; f = min(s / im.width, s / im.height); im = im.resize((int(im.width * f), int(im.height * f)), 0); o.paste(im, (k % cols * s, k // cols * s), im)
    return o
p = sys.argv[1]
paste(capes(), 240, 4).save(p + '_capes.png'); paste(effects(), 130, 9).save(p + '_fx.png'); paste(screens(), 330, 3, (110, 120, 90)).save(p + '_gui.png')
