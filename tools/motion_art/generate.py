"""Draws the effects of Dragon Motion: what a blade leaves in the air, the flame of a held torch and its halo."""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parents[2] / "motion/src/main/resources/assets/dragon_motion/textures/effect"
rng = np.random.default_rng(7)


def save(name, alpha, white):
    """White at the core, so that the colour given by the weapon stays in the soft part."""
    a = np.clip(alpha, 0, 1)
    w = np.clip(white, 0, 1)
    img = np.stack([np.full_like(a, 1.0)] * 3 + [a], -1)
    img[..., :3] = 0.72 + 0.28 * w[..., None]
    Image.fromarray((img * 255).astype(np.uint8), "RGBA").save(OUT / f"{name}.png")


def smooth(n, rows, reach):
    """Streaks along the way: noise that only changes across it."""
    line = rng.random(rows)
    kernel = np.hanning(reach)
    line = np.convolve(np.concatenate([line, line, line]), kernel / kernel.sum(), "same")[rows:2 * rows]
    line = (line - line.min()) / (np.ptp(line) + 1e-6)
    return np.repeat(line[:, None], n, 1)


def arc():
    w, h = 256, 64
    u = np.linspace(0, 1, w)[None, :]
    v = np.linspace(0, 1, h)[:, None]  # 0 at the point of the blade
    edge = np.exp(-((v - 0.07) / 0.05) ** 2)
    body = np.clip(1 - v, 0, 1) ** 1.25 * np.clip(v / 0.05, 0, 1)
    streaks = 0.45 + 0.55 * smooth(w, h, 5)
    head = np.clip((1 - u) / 0.015, 0, 1)
    tail = u ** 1.3
    alpha = (0.9 * body * streaks + 0.85 * edge * (0.35 + 0.65 * u)) * tail * head
    # the tail frays: thin streaks last longer than the rest
    fray = np.clip((u - 0.55 * smooth(w, h, 3)) / 0.25, 0, 1)
    save("trail_arc", alpha * fray * 1.5, 0.35 + edge * u ** 2)


def line():
    w, h = 128, 32
    u = np.linspace(0, 1, w)[None, :]
    v = np.abs(np.linspace(-1, 1, h)[:, None])
    width = np.clip(np.minimum((1 - u) / 0.22, 1), 0, 1) ** 0.7 * (0.25 + 0.75 * u ** 0.8)
    r = v / np.maximum(width, 1e-3)
    alpha = np.exp(-(r * 1.7) ** 2) * u ** 1.8 * np.clip((1 - u) / 0.03, 0, 1) * (0.7 + 0.3 * smooth(w, h, 3))
    save("trail_line", alpha, np.exp(-(r * 3.4) ** 2) * u)


def flame():
    """Eight pictures of a small pixel flame, white at the heart."""
    n, frames = 16, 8
    sheet = np.zeros((n * frames, n))
    core = np.zeros_like(sheet)
    for f in range(frames):
        t = f / frames * 2 * np.pi
        for y in range(n):
            up = (n - 1 - y) / (n - 1)
            middle = n / 2 - 0.5 + np.sin(t + up * 4.2) * 1.5 * up + np.sin(2 * t + up * 7) * 0.7 * up
            half = (3.1 * (1 - up) ** 0.75 + 0.5) * np.clip(up / 0.12 + 0.55, 0, 1) * (1 if up < 0.86 + 0.12 * np.sin(t * 2 + 1) else 0)
            for x in range(n):
                d = abs(x - middle) / max(half, 0.01)
                if d <= 1:
                    level = 1 - 0.75 * d - 0.5 * up
                    sheet[f * n + y, x] = np.ceil(np.clip(0.45 + 0.6 * level, 0, 1) * 5) / 5
                    core[f * n + y, x] = np.clip(1.5 * level, 0, 1)
    save("flame", sheet, core)


def halo():
    n = 64
    g = np.linspace(-1, 1, n)
    r = np.hypot(g[None, :], g[:, None])
    save("halo", np.clip(1 - r, 0, 1) ** 2.4 * 0.6, np.clip(1 - r * 3, 0, 1))


HEART = [".##..##.", "########", "########", "########", ".######.", "..####..", "...##..."]


def hearts():
    """A row for each kind: empty, full, half, and the light that a lost one leaves, whole and half. Ten pixels each."""
    kinds = {"red": "5c0614 a80f22 e0263a ff6a6a ffd0c8", "fire": "6a1404 c23a08 f4761a ffb63c fff2b0", "ice": "0c3a66 2a7cc0 5cb8f0 a4e4ff ffffff", "lightning": "2e1060 6630b8 9c62ec cfa4ff fbeeff",
             "water": "06285c 0c56a8 1c8cdc 52c8f4 d0faff", "plant": "123c0c 2a7a1c 52b42c 98e04c eeffb4", "earth": "3a2410 7a4c22 b47c38 e4b45c fff0c0", "wind": "2c5c60 5ca4a0 94d8cc ccf6ea ffffff", "arcane": "240a4c 5a1ea8 a044ec dc9cff fff0ff"}
    sheet = np.zeros((128, 64, 4), np.uint8)
    inside = {(x + 1, y + 1) for y, line in enumerate(HEART) for x, c in enumerate(line) if c == "#"}
    edge = {(x + a, y + b) for x, y in inside for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))} - inside
    for row, colors in enumerate(kinds.values()):
        c = [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for h in colors.split()]
        for column in range(5):
            for x, y in edge if column == 0 else ():
                sheet[row * 10 + y, x] = tuple(v // 5 for v in c[0][:3]) + (235,)
            for x, y in inside:
                half = x > 4
                if column == 0: k = tuple(v // 3 + 14 for v in c[0][:3]) + (210,) if y > 2 else tuple(v // 4 + 8 for v in c[0][:3]) + (210,)
                elif column in (3, 4): k = (255, 255, 255, 235)
                else: k = c[4] if (x, y) == (2, 2) else c[3] if y <= 2 and x in (2, 3, 6) or (x, y) == (2, 3) else c[1] if x + y >= 11 or y >= 6 else c[2]
                if (column == 2 and half) or (column == 4 and not half): continue
                sheet[row * 10 + y, column * 10 + x] = k
    gui = OUT.parent / "gui"
    gui.mkdir(exist_ok=True)
    Image.fromarray(sheet, "RGBA").save(gui / "hearts.png")


OUT.mkdir(parents=True, exist_ok=True)
arc()
line()
flame()
halo()
hearts()


def hand():
    """A small blade for the side of the crosshair: which hand strikes next. Drawn for the right one."""
    rows = ["......#",
            ".....##",
            "....##.",
            "#..##..",
            ".###...",
            ".##....",
            "#..#..."]
    a = np.array([[c == "#" for c in r] for r in rows])
    folder = OUT.parent / "gui/sprites"
    folder.mkdir(parents=True, exist_ok=True)
    for name, m in {"hand_right": a, "hand_left": a[:, ::-1]}.items():
        img = np.zeros(m.shape + (4,), np.uint8)
        img[m] = 255
        Image.fromarray(img, "RGBA").save(folder / f"{name}.png")


hand()
