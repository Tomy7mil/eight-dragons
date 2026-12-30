"""What the Echo sounds like, made from nothing with the instruments of tools/sound_art: python3 sounds.py [names]
Original music and noises; the long pieces go through a wide room that answers every note two and three times."""
import json, subprocess, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'sound_art'))
import numpy as np
from sounds import R, hz, t, low, high, harp, bell, mallet, horn, pad, noise, drum, choir, flute  # noqa
OUT = Path(__file__).resolve().parents[2] / 'deep/src/main/resources/assets/dragon_deep'
rng = np.random.default_rng(411)


def place(s, *parts):
    y = np.zeros(int(R * s))
    for at, gain, x in parts:
        i = int(R * at)
        if i >= len(y): continue
        k = min(len(x), len(y) - i); y[i:i + k] += gain * x[:k]
    return y


def answer(y, gap=.62, much=.46, times=5, dark=2600):
    """a valley that repeats what is said to it, each time further away"""
    out = y.copy(); w = y
    for i in range(1, times + 1):
        w = low(w, dark * .82 ** i) * much; k = int(R * gap * i)
        if k >= len(y): break
        out[k:] += w[:-k]
    return out


def hall(y, s=2.6, wet=.5):
    """a very large room: noise that dies away"""
    n = int(R * s); h = rng.normal(0, 1, n) * np.exp(-np.arange(n) / R * 3.2 / s * 2.1); h = low(high(h, 140), 3400); h /= np.sqrt((h ** 2).sum()); m = len(y) + n; F = 1 << int(np.ceil(np.log2(m))); w = np.fft.irfft(np.fft.rfft(y, F) * np.fft.rfft(h, F), F)[:len(y)]; return y + wet * w


def ends(y, a=.02, b=.4): n = len(y); x = np.arange(n) / R; return y * np.minimum(1, x / a) * np.minimum(1, (n / R - x) / b)
def loop(make, s, over=3.0):
    """goes on for ever: its end is folded over its beginning"""
    y = make(s + over); n, k = int(R * s), int(R * over); out = y[:n].copy(); f = np.sqrt(np.linspace(0, 1, k)); out[:k] = out[:k] * f + y[n:n + k] * np.sqrt(1 - np.linspace(0, 1, k)); return out
def wind(s, lo, hi, slow=.13, seed=1):
    r = np.random.default_rng(seed); x = t(s); n = low(high(r.normal(0, 1, len(x)), lo), hi); return n * (.55 + .45 * np.sin(2 * np.pi * slow * x + r.random() * 6) * np.sin(2 * np.pi * slow * .37 * x + 1))
def beat(f=46, s=.5): return drum(f, s) * .9
def glass(f, s=1.6): x = t(s); return sum(a * np.sin(2 * np.pi * f * r * x) * np.exp(-x * d) for r, a, d in ((1, 1, 3), (2.32, .5, 5), (4.25, .32, 9), (6.63, .16, 14))) * np.minimum(1, x / .001)
def slide(f0, f1, s): x = t(s); f = f0 * (f1 / f0) ** (x / s); return np.sin(2 * np.pi * np.cumsum(f) / R)


def whisper(seed, s=2.4):
    """somebody talks, too far away to be understood"""
    r = np.random.default_rng(seed); x = t(s); y = np.zeros(len(x)); at = .1
    while at < s - .4:
        d = r.uniform(.07, .19); v = r.uniform(420, 900), r.uniform(1100, 2400); n = high(r.normal(0, 1, int(R * d)), 300); seg = sum(low(high(n, f * .8), f * 1.25) for f in v) * np.hanning(int(R * d)); i = int(R * at); y[i:i + len(seg)] += seg * r.uniform(.5, 1); at += d + r.choice([.02, .04, .05, .22])
    return hall(answer(y, .34, .5, 4), 1.8, .8)


def theme(s, voice=True):
    """El Eco: slow chords over a floor of wind, a tune that the valley sings back"""
    chords = [['D3', 'A3', 'E4', 'F4'], ['A#2', 'F3', 'D4', 'A4'], ['F3', 'C4', 'G4', 'A4'], ['C3', 'G3', 'E4', 'D4'], ['G2', 'D3', 'A#3', 'F4'], ['D3', 'A3', 'C4', 'E4'], ['A#2', 'F3', 'C4', 'D4'], ['A2', 'E3', 'B3', 'C#4']]
    parts = []; step = 6.2; n = int(s / step) + 1; tune = [(0, 'A4'), (1.55, 'F4'), (2.3, 'E4'), (3.1, 'D4'), (6.2, 'D5'), (7.75, 'C5'), (8.5, 'A4'), (12.4, 'C5'), (13.2, 'A4'), (14, 'G4'), (15.5, 'A4'), (18.6, 'G4'), (20.1, 'E4'), (24.8, 'D4'), (26.3, 'F4'), (27.9, 'A#4'), (31, 'A4'), (32.5, 'G4'), (33.3, 'E4'), (37.2, 'F4'), (38.7, 'D4'), (40.3, 'C4'), (43.4, 'C#4'), (46.5, 'E4')]
    for i in range(n):
        c = chords[i % 8]; at = i * step; parts.append((at, .9, pad(c, step + 2.4))); parts.append((at, .34, low(pad([c[0][:-1] + str(int(c[0][-1]) - 1)], step + 1.5), 300)))
        if i % 2 and i > 1: parts.append((at + .4, .16, choir(c[1:3], step, (420, 860, 2300))))
        for k, q in enumerate((2, 3, 1, 3)):
            if i > 0: parts.append((at + .775 + k * 1.55, .1 + .03 * (k == 1), harp(c[q][:-1] + str(int(c[q][-1]) + 1), 2.2, .75)))
    dry = place(s, *parts); sung = []
    for k in range(int(s / 49.6) + 1):
        for at, note in tune:
            a = 12.4 + k * 49.6 + at
            if a < s - 6: sung.append((a, .42, bell(note[:-1] + str(int(note[-1]) + (k % 2)), 3.4, .16) if k % 2 == 0 else flute(note, 1.5) * .8))
    return hall(dry + answer(place(s, *sung), .775, .5, 6) + .5 * wind(s, 90, 420, .05, 7) * .05, 3.4, .55)


def hondura(s):
    """drums like steps, low voices, and a bell that counts"""
    b = .5; parts = []; line = ['D2', 'D2', 'F2', 'D2', 'A#1', 'A#1', 'C2', 'C#2']; n = int(s / b)
    for i in range(n):
        bar, q = i // 8, i % 8; part = (bar // 4) % 4
        if q in (0, 3, 6) or part > 0 and q in (5,): parts.append((i * b, .95 if q == 0 else .6, drum(48 if q == 0 else 62, .8)))
        if part > 1 and q % 2: parts.append((i * b, .1, noise(.09, 2500, 8000) * np.exp(-t(.09) * 40)))
        if q % 2 == 0: parts.append((i * b, .34, low(horn(line[bar % 8], .55, 1.1), 700)))
        if q == 0: parts.append((i * b, .5, choir([line[bar % 8][:-1] + '3', {'D2': 'A3', 'F2': 'C4', 'A#1': 'F3', 'C2': 'G3', 'C#2': 'E3'}[line[bar % 8]]], b * 8 + .3, (360, 760, 2200), men=True)))
        if q == 0 and bar % 4 == 0: parts.append((i * b, .4, bell('D3', 5, .5)))
        if part in (1, 3) and q in (0, 2, 3, 6): parts.append((i * b, .26, horn({0: 'D4', 2: 'F4', 3: 'E4', 6: 'A3'}[q] if bar % 2 == 0 else {0: 'A#3', 2: 'D4', 3: 'C4', 6: 'A3'}[q], .8 if q != 6 else 1, .8)))
        if part == 2 and q % 2 == 0: parts.append((i * b, .2, harp(['D4', 'F4', 'A4', 'G4'][(q // 2 + bar) % 4], 1.2, .3)))
    return hall(place(s, *parts), 2, .35)


X = {
    # name: (peak, English, Spanish, how it is made, kind); kind m: a long piece that is read while it plays
    'whisper/0': (.34, 'An echo speaks', 'Habla un eco', lambda: ends(whisper(3))), 'whisper/1': (.34, None, None, lambda: ends(whisper(9, 2.8))), 'whisper/2': (.34, None, None, lambda: ends(whisper(21, 2.1))),
    'crystal/ring': (.42, 'Crystal rings', 'Suena un cristal', lambda: ends(hall(glass(hz('A5'), 1.7), 1.2, .3), .001, .5)), 'chime': (.4, 'A chime', 'Tintinea', lambda: ends(hall(place(1.7, (0, 1, bell('A4', 1.7, .3)), (0, .35, bell('E5', 1.4, .2))), 1.4, .3), .002, .5)),
    'calm_bell': (.6, 'A bell of calm', 'Campana de calma', lambda: ends(hall(place(5, (0, 1, bell('D4', 4.6, .3)), (0, .5, bell('A3', 4.6, .2)), (0, .16, glass(hz('D6'), 2))), 2.8, .4), .002, 1.4)),
    'music/echo': (.42, None, None, lambda: ends(theme(111.6), 2.5, 7), 'm'), 'music/hondura': (.5, None, None, lambda: loop(hondura, 64, 1.0), 'm'),
}
# what the game has itself, only named here: (loudest tenth of a second in dB(A), [(file, pitch)...], English, Spanish). Gates, and the real warnings: they are its own voices for the same thing, and no scene of fear.py uses their files
GAME = {
    'portal.hum': (-30, [('portal/portal', .56)], 'The light of the Echo hums', 'La luz del Eco zumba'),
    'portal.open': (-21, [('portal/trigger', .56)], 'A door wakes up', 'Una puerta despierta'),
    'portal.cross': (-25, [('block/conduit/activate', .56)], 'You go through', 'Cruzas'),
    'noise.heard': (-16, [(f'block/sculk_shrieker/shriek{i}', .84) for i in range(1, 6)], 'Something has heard you!', '¡Algo te ha oído!'),
    'noise.hush': (-21, [(f'mob/warden/nearby_closer_{i}', .9) for i in (1, 2, 3)], 'The Echo listens', 'El Eco escucha'),
    'light.out': (-25, [('random/fizz', .62), ('random/fizz', .7), ('random/fizz', .56)], 'A light goes out', 'Se apaga una luz'),
    'still_one.near': (-20, [(f'mob/warden/listening_angry_{i}', .66) for i in range(1, 6)], 'Somebody listens, very close', 'Alguien escucha, muy cerca'),
}
EVENTS = {'whisper': [f'whisper/{i}' for i in range(3)], 'crystal.ring': ['crystal/ring'], 'chime': ['chime'], 'calm_bell': ['calm_bell'], 
    'music.echo': ['music/echo'], 'music.hondura': ['music/hondura'], 'music_disc.echo': ['music/echo']}


def texts(): return {f'subtitles.dragon_deep.{e}': (X[f[0]][1], X[f[0]][2]) for e, f in EVENTS.items() if X[f[0]][1]} | {f'subtitles.dragon_deep.{e}': (en, es) for e, (_, _, en, es) in GAME.items()}


def main(only=()):
    for name, (peak, en, es, make, *kind) in X.items():
        if only and name not in only: continue
        y = low(make(), 9500 if not kind else 7600); y = y / np.abs(y).max() * peak; f = OUT / f'sounds/{name}.ogg'; f.parent.mkdir(parents=True, exist_ok=True); pcm = (np.clip(y, -1, 1) * 32767).astype('<i2').tobytes()
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(R), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '3' if kind else '4', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', str(f)], input=pcm, check=True); print(f'{name:18} {len(y) / R:5.1f} s  rms {np.sqrt((y ** 2).mean()):.3f}  {f.stat().st_size // 1024} KB')
    wire()


def wire():
    js = {}
    for e, files in EVENTS.items():
        js[e] = {**({'subtitle': f'subtitles.dragon_deep.{e}'} if X[files[0]][1] else {}), 'sounds': [{'name': f'dragon_deep:{f}', **({'stream': True} if len(X[f]) > 4 else {})} for f in files]}
    sys.path.insert(0, str(Path(__file__).resolve().parent)); import fear; N = fear.game()
    for e, (level, files, *_) in GAME.items():
        js[e] = {'subtitle': f'subtitles.dragon_deep.{e}', 'sounds': [{'name': f'minecraft:{f}', 'pitch': p, 'volume': round(min(1, float(N.gain(level - N.alone(f, p, False)))), 3)} for f, p in files]}
    (OUT / 'sounds.json').write_text(json.dumps(js, indent=1) + '\n'); fear.wire()   # the frightening ones


if __name__ == '__main__': wire() if sys.argv[1:] == ['json'] else main(sys.argv[1:])
