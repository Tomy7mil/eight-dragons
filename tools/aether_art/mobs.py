"""Writes the bodies, skins and moves of the Solstice and of its hours: python3 mobs.py [names]. All the other creatures are in beings.py: they have a twin in the Nether, and move as that one does."""
import sys
from kit import OUT
import sun

ALL = sun.ALL

if __name__ == '__main__':
    for n in sys.argv[1:] or ALL: r = ALL[n](); r.save(OUT); print(r.name, r.tex, len(r.boxes), 'boxes', len(r.bones), 'bones', ' '.join(f'{k}:{v["len"]}' for k, v in r.anims.items()))
