import sys
from sculpts import *
from relics import RELICS
names = [n for n in RELICS if RELICS[n].slot in sys.argv[2].split(',')]
yaw = float(sys.argv[3]) if len(sys.argv) > 3 else 25
b = build({n: RELICS[n].slot for n in names})
ims = [preview(b[n], yaw) for n in names]
c = 10; w, h = ims[0].size
out = Image.new('RGB', (c * w, -(-len(ims) // c) * h))
for k, i in enumerate(ims): out.paste(i, (k % c * w, k // c * h))
out.save(sys.argv[1])
print({n: sum(len(p['quads']) // 8 for p in b[n]) for n in names})
