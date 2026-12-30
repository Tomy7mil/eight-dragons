import icons_a
try:
    import icons_b
except ImportError: icons_b = None
from shapes import Item

ICONS = {n: getattr(m, n) for m in (icons_a, icons_b) if m for n in vars(m) if callable(getattr(m, n)) and getattr(getattr(m, n), '__code__', None) and getattr(m, n).__code__.co_varnames[:2] == ('i', 'f') and getattr(m, n).__module__ == m.__name__}


def draw(name, f):
    i = Item()
    ICONS[name](i, f)
    return i.image()
