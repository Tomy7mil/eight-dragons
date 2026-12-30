"""How a double page of the bestiary is put together: words that are broken where the page ends, and pictures in the room that they leave."""
import re

from PIL import Image

# widths of the letters of the game, with the space after them; what is not here is 6 wide
NARROW = {**dict.fromkeys("!',.:;i|¡·", 2), **dict.fromkeys("`lí’", 3), **dict.fromkeys(' "()*I[]t{}Í', 4), **dict.fromkeys("<>fk“”°ºª", 5), **dict.fromkeys("@~«»–≈", 7), **dict.fromkeys("½…→←", 8), "—": 9}
SIZE = 0.945  # of the letters on the page
WIDE = 175  # of a line, in their own pixels
LEFT, RIGHT = 14.2, 207.9  # where the lines begin
INK = "303030"
TROUBLE = []  # what does not fit
COLORS = dict(fire="A0301C", ice="2A7396", lightning="6A3FB0", water="1F55A8", plant="3A741C", earth="8A5A22", wind="3F7583", arcane="7A2FB0")


def width(s, bold=False):
    w, i, b = 0, 0, bold
    while i < len(s):
        if s[i] == "§":
            b = {"l": True, "r": False}.get(s[i + 1], b)
            i += 2
            continue
        w += NARROW.get(s[i], 6) + b
        i += 1
    return w


def wrap(text, wide=WIDE):
    """Lines of a paragraph; **so** is bold, also over the end of a line. {key.x} counts as a word of four letters."""
    out, line, bold, w = [], "", False, 0
    for word in re.sub(r"(\d) %", r"\1~%", text).split(" "):
        shown, b, i = "", bold, 0
        while i < len(word):
            if word.startswith("**", i):
                b = not b
                shown += "§l" if b else "§r"
                i += 2
            else:
                shown += word[i]
                i += 1
        size = width("mmmm" if "{key." in shown else shown, bold)
        if line and w + 4 + bold + size > wide:
            out.append(line)
            line, w = ("§l" if bold else "") + shown, size
        else:
            line, w = (line + " " + shown, w + 4 + bold + size) if line else (("§l" if bold else "") + shown, size)
        bold = b
    out.append(line)
    return [l.replace("~", " ") for l in out]


class Gap:
    """Free lines for a picture; {name} is where they begin."""

    def __init__(self, name, lines):
        self.name, self.lines = name, lines


class Tight(str):
    """A paragraph without a free line after it."""


def spread(left, right, art, where="", first=0):
    """@param art takes where the gaps are, in pixels of the book, and gives the lines for the pictures. @param first free lines at the top of the right page"""
    at, columns = {}, []
    for parts, high, top in ((left, 20, 24.1), ([Gap("top", first)] * bool(first) + list(right), 21, 14.65)):
        lines = []
        for part in parts:
            if isinstance(part, Gap):
                at[part.name] = top + len(lines) * 9.45
                lines += [""] * part.lines
            else:
                lines += wrap(part) + ([] if isinstance(part, Tight) else [""])
        while lines and not lines[-1]:
            lines.pop()
        if len(lines) > high:
            TROUBLE.append(f"{where}: {len(lines)} lines where {high} fit: ... {lines[high:]}")
        columns.append(lines)
    a, b = columns
    used = len(a), len(b)
    return "\n".join(list(art(at)) + a + ([""] * (20 - len(a)) + b if b else [])) + "\n", used


# ---- pictures

class Sheet512:
    """Puts drawings side by side on a sheet for the game."""

    def __init__(self, name):
        self.name, self.image, self.x, self.y, self.row, self.at = name, Image.new("RGBA", (512, 512)), 0, 0, 0, {}

    def add(self, key, im):
        if self.x + im.width > 512:
            self.x, self.y, self.row = 0, self.y + self.row + 1, 0
        if self.y + im.height > 512:
            raise SystemExit(f"{self.name} is full at {key}")
        self.image.paste(im, (self.x, self.y))
        self.at[key] = (self.x, self.y, im.width, im.height)
        self.x, self.row = self.x + im.width + 1, max(self.row, im.height)
        return self

    def draw(self, key, x, y, middle=False):
        u, v, w, h = self.at[key]
        return f"<image><{self.name}.png {round(x - (w / 2 if middle else 0))} {round(y)} {u} {v} {w} {h} 1>"

    def size(self, key):
        return self.at[key][2:]


def item(ids, x, y, size=16):
    """One thing, or several that take turns, as large as wanted; without a name before the colon it is one of Ice and Fire."""
    ids = ",".join(i if ":" in i else "iceandfire:" + i for i in ids.split(","))
    k = size / 16
    return f"<item><{ids} 0 {round(x / k)} {round(y / k)} {k / 2:g}>"


def row(ids, x, y, step=18, size=16):
    return [item(i, x + n * step, y, size) for n, i in enumerate(ids)]


def words(text, x, y, color=INK, at=0, size=SIZE):
    a, b = x - width(text) * size * at, x + width(text) * size * (1 - at)
    if not (a >= 12 and b <= 181 or a >= 204 and b <= 377):
        TROUBLE.append(f"runs out of its page: {text} from {a:.0f} to {b:.0f}")
    return f"<text><{x:g} {y:g} {size:g} {color} {at:g} {text}>"


def link(x, y, w, h, chapter):
    return f"<link><{x:g} {y:g} {w:g} {h:g} {chapter}>"
