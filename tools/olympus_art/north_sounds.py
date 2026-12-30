"""Sounds of the gods of the North, made from nothing with numpy: throats, chains, hammers, a horn of bronze and three instruments for their fights.
python3 north_sounds.py  -> olympus/src/main/resources/assets/olympus_wrath/{sounds.json,sounds/north/*.ogg}"""
import json, subprocess, sys
from pathlib import Path
import numpy as np
from scipy.signal import fftconvolve, lfilter
ROOT = Path(__file__).resolve().parents[2]; sys.path.insert(0, str(ROOT / 'tools/sound_art'))
from sounds import R, hz, t, low, high, harp, bell, noise
OUT = ROOT / 'olympus/src/main/resources/assets/olympus_wrath'
rng = np.random.default_rng(809)
AH, EH, OH, UH, EE = (730, 1150, 2500, 3400), (560, 1700, 2500, 3500), (480, 860, 2400, 3300), (330, 760, 2250, 3200), (320, 2100, 2800, 3500)


def curve(s, *pts): x = t(s); return np.interp(x, [p[0] * s for p in pts], [p[1] for p in pts])
def soft(k, n): w = np.hanning(n); return np.convolve(np.pad(k, n // 2, 'edge'), w / w.sum(), 'same')[n // 2:-(n // 2) or None][:len(k)]
def res(x, f, bw): r = np.exp(-np.pi * bw / R); c = -2 * r * np.cos(2 * np.pi * f / R); return lfilter([1 + c + r * r], [1, c, r * r], x)


def room(y, s=1.2, wet=0.25, dark=2600):
    """the hall in which it happens"""
    n = int(R * s); tail = low(rng.normal(0, 1, n), dark) * np.exp(-np.arange(n) / R * 5.2 / s); tail /= np.sqrt((tail ** 2).sum()); return np.concatenate([y, np.zeros(n)]) + wet * np.concatenate([fftconvolve(y, tail)[:len(y) + n], np.zeros(max(0, 1))])[:len(y) + n]


def throat(f0, env, mouth, size=1.0, rough=0.03, breath=0.06, tilt=900):
    """A voice: pulses of the cords, shaped by the mouth. f0 and env are curves; mouth is one vowel or a list of (where, vowel)."""
    n = len(f0); jit = soft(rng.normal(0, 1, n), 400) * 9 * rough; ph = np.cumsum(f0 * (1 + jit)) / R; saw = ph % 1; src = np.where(saw < 0.62, np.sin(np.pi * saw / 0.62) ** 2 * (0.4 + saw), 0); src = np.diff(src, prepend=0) * 14; src *= 1 + 6 * rough * soft(rng.normal(0, 1, n), 900) * 12
    src = low(src, tilt * 3, 1) + breath * rng.normal(0, 1, n) * (0.3 + (saw < 0.6)); src *= env; way = mouth if isinstance(mouth, list) else [(0, mouth), (1, mouth)]; N = 1024; y = np.zeros(n + 2 * N); w = np.hanning(N)
    for a in range(0, n, N // 2):
        k = a / n; V = [np.interp(k, [q[0] for q in way], [q[1][i] for q in way]) / size for i in range(4)]; part = np.zeros(N); seg = src[a:a + N]; part[:len(seg)] = seg; part = np.concatenate([part * w, np.zeros(N)])
        y[a:a + 2 * N][:2 * N] += sum(g * res(part, f, bw / size ** 0.5)[:len(y[a:a + 2 * N])] for f, bw, g in zip(V, (90, 110, 170, 260), (1, 0.62, 0.24, 0.1)))
    return y[:n]


def mix(s, *parts):
    y = np.zeros(int(R * s))
    for at, gain, x in parts: i = int(R * at); k = min(len(x), len(y) - i); y[i:i + k] += gain * x[:k] if k > 0 else 0
    return y


def ring(s, f, parts, decay): x = t(s); return sum(a * np.sin(2 * np.pi * f * r * x + r) * np.exp(-x * d * decay) for r, a, d in parts) * np.minimum(1, x / 0.0012)
IRON = ((1, 1, 3), (1.53, 0.7, 4), (2.31, 0.6, 5), (3.17, 0.5, 7), (4.42, 0.35, 10), (6.1, 0.2, 16))
def link(f): return ring(0.22, f, IRON, 7) + 0.25 * noise(0.22, 2500, 9000) * np.exp(-t(0.22) * 90)
def links(s, n, lo=1500, hi=3400): return mix(s, *[(rng.uniform(0, s - 0.24) ** 1.0, rng.uniform(0.35, 1), link(rng.uniform(lo, hi))) for _ in range(n)])
def thud(s, f=62, d=7): x = t(s); return np.sin(2 * np.pi * f * (x + 0.05 * (1 - np.exp(-x * 26)))) * np.exp(-x * d) + 0.4 * low(rng.normal(0, 1, len(x)), 320) * np.exp(-x * d * 1.6) * 3
def rumble(s): return low(rng.normal(0, 1, int(R * s)), 130, 3) * soft(np.abs(rng.normal(0, 1, int(R * s))), 9000) * 9 * np.exp(-t(s) * 1.7)
def whoosh(s, lo, hi, turns=0):
    x = t(s); y = np.zeros(len(x)); src = rng.normal(0, 1, len(x)); N = 2048; w = np.hanning(N)
    for a in range(0, len(x), N // 2): k = a / len(x); f = lo + (hi - lo) * np.sin(np.pi * k); seg = np.zeros(N); q = src[a:a + N]; seg[:len(q)] = q; z = res(seg * w, f, f * 0.55); m = min(N, len(y) - a); y[a:a + m] += z[:m]
    return y * np.sin(np.pi * x / s) ** 1.2 * (1 if not turns else 0.45 + 0.55 * np.sin(np.pi * turns * x) ** 2)
def bow(n, s, bite=0.5):
    f, x = hz(n), t(s); ph = np.cumsum(f * (1 + 0.004 * np.sin(2 * np.pi * 5.2 * x) * np.minimum(1, x / 0.3) + 0.0015 * soft(rng.normal(0, 1, len(x)), 500) * 10)) / R; y = 2 * (ph % 1) - 1; y = low(y, 5200) + 0.10 * noise(s, 900, 5000); y = 0.5 * y + res(y, 420, 120) + 0.8 * res(y, 980, 190) + 0.5 * res(y, 2300, 420); return y * np.minimum(1, x / 0.05) * np.minimum(1, (s - x) / 0.16) * (1 - 0.35 * np.minimum(1, x / s))
def lur(n, s, push=1.0):
    f, x = hz(n), t(s); env = np.minimum(1, x / 0.16) * np.minimum(1, (s - x) / 0.35) * (0.8 + 0.2 * np.sin(np.pi * x / s)); ph = 2 * np.pi * np.cumsum(f * (1 - 0.03 * np.exp(-x * 16)) * (1 + 0.003 * np.sin(2 * np.pi * 4.3 * x))) / R; y = sum(np.sin(k * ph) * np.exp(-k * (0.42 - 0.2 * push * env)) for k in range(1, 15)); return (y + 0.05 * noise(s, 300, 1800)) * env
def ha(f, s, vowel=AH, size=1.12, up=1.06):
    x = t(s); env = np.minimum(1, np.maximum(0, x - 0.035) / 0.025) * np.exp(-np.maximum(0, x - 0.07) * (3.4 / s)) * np.minimum(1, (s - x) / 0.05); h = noise(s, 500, 3000) * np.exp(-((x - 0.03) / 0.028) ** 2) * 0.35; return throat(f * curve(s, (0, up), (0.3, 1.04), (1, 0.86)), env, vowel, size, 0.05, 0.09) + 0.4 * h


def howl():
    s = 3.1; f = curve(s, (0, 150), (0.16, 330), (0.3, 372), (0.62, 360), (0.8, 300), (1, 175)); f = soft(f, 6000) * (1 + 0.012 * np.sin(2 * np.pi * 4.6 * t(s)) * curve(s, (0, 0), (0.4, 1), (1, 1))); env = soft(curve(s, (0, 0), (0.1, 0.5), (0.3, 1), (0.7, 0.85), (1, 0)), 4000); a = throat(f, env, [(0, UH), (0.3, OH), (0.7, OH), (1, UH)], 1.35, 0.035, 0.08); b = throat(f * 0.5, env, OH, 1.5, 0.06, 0.03); return room(a + 0.4 * b, 1.8, 0.5, 2000)
def growl(): s = 1.0; x = t(s); env = soft(curve(s, (0, 0), (0.12, 1), (0.6, 0.8), (1, 0)), 3000) * (0.55 + 0.45 * np.sin(2 * np.pi * 27 * x + 2 * np.sin(2 * np.pi * 3 * x))); return throat(curve(s, (0, 74), (0.4, 88), (1, 62)), env, [(0, OH), (0.5, AH), (1, UH)], 1.5, 0.11, 0.12)
def snap_(): s = 0.7; x = t(0.12); c = noise(0.12, 1100, 5200) * np.exp(-x * 70) * np.minimum(1, x / 0.0006) + 0.7 * res(np.eye(1, len(x))[0] * 60, 1750, 240); return room(mix(s, (0, 1, c), *[(0.05 + i * 0.035, 0.07, bell(n, 0.5, 0.8)) for i, n in enumerate(('B6', 'G6', 'D6', 'A#5'))]), 0.5, 0.18, 5000)
def buzz(): s = 1.1; x = t(s); f = 196 * (1 + 0.07 * np.sin(2 * np.pi * 2.3 * x) + 0.03 * np.sin(2 * np.pi * 7 * x)); ph = np.cumsum(f) / R; y = (2 * (ph % 1) - 1) * (0.7 + 0.3 * np.sin(2 * np.pi * 31 * x)); return high(low(y, 3800), 260) * np.sin(np.pi * x / s) ** 0.8
def cry(): s = 1.5; f = soft(curve(s, (0, 210), (0.14, 330), (0.4, 318), (1, 165)), 2500); env = soft(curve(s, (0, 0), (0.05, 1), (0.5, 0.9), (1, 0)), 1500); return room(mix(2.2, (0, 1, throat(f, env, [(0, EH), (0.2, AH), (1, OH)], 1.0, 0.09, 0.1)), (0.05, 0.9, rumble(2.1))), 1.4, 0.4, 2400)
def loki(): return room(mix(1.35, *[(i * 0.155 + 0.02 * (i > 3), 1 - 0.13 * i, ha(196 - 11 * i, 0.16, EH, 0.98)) for i in range(6)]), 0.9, 0.22, 3400)
def thor(): return room(mix(2.2, *[(at, g, ha(f, d, AH, 1.2)) for at, g, f, d in ((0, 0.8, 128, 0.24), (0.25, 1, 142, 0.26), (0.51, 1, 136, 0.26), (0.78, 0.9, 126, 0.27), (1.07, 0.8, 116, 0.30), (1.40, 0.75, 106, 0.55))]), 1.2, 0.25, 2600)
def shout(): s = 0.75; return room(throat(soft(curve(s, (0, 128), (0.2, 196), (0.55, 178), (1, 112)), 2000), soft(curve(s, (0, 0), (0.06, 1), (0.6, 0.85), (1, 0)), 900), [(0, OH), (0.3, AH), (1, AH)], 1.2, 0.08, 0.1), 0.9, 0.22, 2800)
def hammer(): return room(mix(2.0, (0, 0.8, ring(1.6, 392, IRON, 0.8)), (0, 1.1, thud(0.9, 58, 5)), (0.05, 1.3, rumble(1.9)), (0, 0.4, noise(0.1, 1500, 9000) * np.exp(-t(0.1) * 60))), 1.0, 0.2, 2400)
def throw(): return mix(1.0, (0, 1, whoosh(0.95, 320, 1150, 11)), (0, 0.15, ring(0.5, 610, IRON, 3)))
def goats():
    def bleat(f, s): x = t(s); return throat(f * (1 + 0.05 * np.sin(2 * np.pi * 9.5 * x)), np.sin(np.pi * x / s) ** 0.6 * (0.6 + 0.4 * np.sin(2 * np.pi * 9.5 * x)), EH, 0.85, 0.05, 0.08)
    clop = lambda f: (res(np.eye(1, 4000)[0] * 80, f, 160) + 0.5 * res(np.eye(1, 4000)[0] * 80, f * 2.3, 300)); x = t(2.2); wheel = low(high(rng.normal(0, 1, len(x)), 60), 420) * (0.6 + 0.4 * np.sin(2 * np.pi * 7 * x)) * np.sin(np.pi * x / 2.2) ** 0.5
    return room(mix(2.3, (0, 0.5, wheel), (0.12, 0.8, bleat(330, 0.7)), (1.0, 0.7, bleat(392, 0.6)), *[(0.08 + i * 0.13 + 0.03 * (i % 2), 0.3, clop(620 + 90 * (i % 4))) for i in range(15)]), 0.8, 0.18, 2600)
def horn_(): return room(mix(2.7, (0, 0.9, lur('A2', 1.3)), (0.95, 1, lur('E3', 1.75, 1.2)), (0.95, 0.35, lur('A2', 1.75))), 2.0, 0.45, 1900)
def raven():
    def krok(f, s): x = t(s); return throat(f * curve(s, (0, 0.9), (0.3, 1.1), (1, 0.8)), np.sin(np.pi * x / s) ** 0.5 * (0.45 + 0.55 * np.sign(np.sin(2 * np.pi * 62 * x)) * 0.5 + 0.27), (900, 1500, 2700, 3900), 0.95, 0.12, 0.3, 1500)
    return room(low(mix(0.95, (0, 0.9, krok(330, 0.3)), (0.4, 1, krok(300, 0.4))), 6000), 0.8, 0.2, 3000)
def rune(): x = t(0.4); scratch = noise(0.4, 1800, 5200) * (np.exp(-((x - 0.06) / 0.03) ** 2) + np.exp(-((x - 0.2) / 0.03) ** 2) + 0.7 * np.exp(-((x - 0.31) / 0.02) ** 2)); return room(mix(1.4, (0, 0.22, scratch), (0.02, 0.7, harp('D3', 1.3, 0.3)), (0.18, 0.6, harp('A3', 1.2, 0.3)), (0.32, 0.55, bell('D5', 1.0, 0.25))), 1.4, 0.35, 3200)
def spear(): return room(mix(1.7, (0, 0.8, ring(1.6, 740, ((1, 1, 1.6), (2.02, 0.5, 2.4), (2.98, 0.42, 3), (4.1, 0.25, 5), (5.7, 0.15, 8)), 1.4)), (0, 0.9, thud(0.5, 74, 11)), (0, 0.3, noise(0.08, 2500, 9000) * np.exp(-t(0.08) * 70))), 1.3, 0.3, 4200)
def spearthrow(): x = t(0.8); return mix(0.85, (0, 1, whoosh(0.8, 500, 2400)), (0, 0.08, np.sin(2 * np.pi * np.cumsum(curve(0.8, (0, 700), (0.5, 1500), (1, 900))) / R) * np.sin(np.pi * x / 0.8) ** 2))
def drum(): x = t(0.8); return mix(0.8, (0, 1, np.sin(2 * np.pi * (72 * x + 1.6 * (1 - np.exp(-x * 34)))) * np.exp(-x * 7)), (0, 0.55, res(np.eye(1, len(x))[0] * 90, 176, 20)), (0, 0.22, noise(0.12, 300, 2600) * np.exp(-t(0.12) * 50)))

# name: (loudness, how often it is made with other dice, maker)
ALL = {'garm.howl': (.62, 2, howl), 'garm.growl': (.6, 2, growl), 'garm.chain': (.5, 3, lambda: links(0.85, 15)), 'garm.chain_break': (.7, 1, lambda: room(mix(1.4, (0, 1, ring(0.9, 520, IRON, 1.6)), (0, 0.8, thud(0.4, 90, 12)), (0.12, 0.6, links(1.2, 16))), 0.9, 0.22, 4000)),
       'loki.laugh': (.55, 2, loki), 'loki.cry': (.65, 1, cry), 'loki.snap': (.6, 1, snap_), 'loki.buzz': (.4, 1, buzz), 'thor.laugh': (.68, 2, thor), 'thor.shout': (.62, 2, shout), 'thor.hammer': (.72, 1, hammer), 'thor.throw': (.55, 1, throw), 'thor.goats': (.6, 1, goats),
       'odin.horn': (.62, 1, horn_), 'odin.raven': (.55, 2, raven), 'odin.rune': (.55, 1, rune), 'odin.spear': (.62, 1, spear), 'odin.throw': (.55, 1, spearthrow),
       'north.fiddle': (.5, 1, lambda: bow('F#4', 0.62)), 'north.lur': (.55, 1, lambda: room(lur('F#3', 1.5), 0.8, 0.25, 1900)), 'north.drum': (.75, 1, drum), 'north.lyre': (.55, 1, lambda: harp('F#4', 1.2, 0.35))}


def main():
    d = OUT / 'sounds/north'; d.mkdir(parents=True, exist_ok=True); js = {}
    for name, (peak, times, make) in ALL.items():
        files = []
        for i in range(times):
            y = make(); y = high(low(np.nan_to_num(y), 11000), 28); last = np.nonzero(np.abs(y) > np.abs(y).max() * 0.004)[0][-1]; y = y[:last + 1]; y[-400:] *= np.linspace(1, 0, 400); y = np.tanh(1.3 * y / np.abs(y).max()) / np.tanh(1.3) * peak
            f = name.replace('.', '_') + (f'_{i + 1}' if times > 1 else ''); files.append(f'olympus_wrath:north/{f}'); pcm = (np.clip(y, -1, 1) * 32767).astype('<i2').tobytes()
            subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(R), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '3', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', str(d / f'{f}.ogg')], input=pcm, check=True)
            print(f'{f:18} {len(y) / R:4.1f} s  rms {np.sqrt((y ** 2).mean()):.3f}  {(d / (f + ".ogg")).stat().st_size // 1024} KB')
        js[name] = {**({'subtitle': f'subtitles.olympus_wrath.{name}'} if not name.startswith('north') else {}), 'sounds': files}
    (OUT / 'sounds.json').write_text(json.dumps(js, indent=2) + '\n')


if __name__ == '__main__': main()
