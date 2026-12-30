"""north_all.py [names]: writes the models of the North, or those that are named. The others of olympus are written by build.py."""
import sys
import creatures
import north, north_more  # noqa: E402,F401
try: import north_gear  # noqa: F401
except ImportError: pass
NAMES = [n for n, f in creatures.ALL.items() if f.__module__.startswith('north')]

if __name__ == '__main__':
    for n in sys.argv[1:] or NAMES: r = creatures.ALL[n](); r.save(); print(r.name, r.tex, len(r.boxes), 'boxes', len(r.bones), 'bones')
