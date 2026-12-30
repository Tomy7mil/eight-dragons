"""Makes all animals and villagers: python3 wild_all.py [names of files without wild_]. Slow (some minutes)."""
import importlib, sys
from wild import write

GLOWS = dict(skeleton_horse=('eyes', 'heart'), skeleton_horse_baby=('eyes', 'heart'), wandering_trader=('heart',))
if __name__ == '__main__':
    for n in sys.argv[1:] or 'wolf cat horse cow farm small big air water odd people gear'.split():
        m = importlib.import_module('wild_' + n)
        for make in m.ALL + getattr(m, 'WEAR', []): r = make(); write(r, GLOWS.get(next(iter(r.values())).name, ()))
