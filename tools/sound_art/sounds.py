"""Original little sounds of the pack, made from nothing with numpy: harp strings, mallets, bells, horns, coins and paper.
python3 sounds.py [folder for a contact sheet]  -> heroes/src/main/resources/assets/dragon_heroes/{sounds.json,sounds/ui/*.ogg}"""
import json, subprocess, sys
from pathlib import Path
import numpy as np
from scipy.signal import butter, sosfilt
R = 44100
OUT = Path(__file__).resolve().parents[2] / 'heroes/src/main/resources/assets/dragon_heroes'
rng = np.random.default_rng(1917)
NOTE = {n: i for i, n in enumerate('C C# D D# E F F# G G# A A# B'.split())}
def hz(n): return 440 * 2 ** ((NOTE[n[:-1]] + 12 * (int(n[-1]) - 4) - 9) / 12)
def t(s): return np.arange(int(R * s)) / R
def low(x, f, k=2): return sosfilt(butter(k, f, 'low', fs=R, output='sos'), x)
def high(x, f, k=2): return sosfilt(butter(k, f, 'high', fs=R, output='sos'), x)
def harp(n, s=1.4, soft=.5):
    """A plucked string (Karplus-Strong), with the finger's softness."""
    f = hz(n); p = int(R / f); buf = low(rng.uniform(-1, 1, p * 3), 1200 + 5200 * (1 - soft))[-p:]; buf = buf - buf.mean(); N = int(R * s); y = np.empty(N)
    for i in range(0, N, p):
        k = min(p, N - i); y[i:i + k] = buf[:k]; buf = .996 * (.5 * buf + .5 * np.roll(buf, 1))
    return y / max(1e-6, np.abs(y).max()) * np.minimum(1, t(s) / .002) * np.minimum(1, (s - t(s)) / .08)
def bell(n, s=1.6, bright=.5):
    f, x = hz(n), t(s); return sum(a * np.sin(2 * np.pi * f * r * x) * np.exp(-x * d) for r, a, d in ((1, 1, 2.6), (2.0, .5 * bright + .1, 3.6), (2.76, .42 * bright, 5.5), (5.4, .22 * bright, 9), (.5, .16, 2))) / 1.7 * np.minimum(1, x / .003)
def mallet(n, s=.5): f, x = hz(n), t(s); return (np.sin(2 * np.pi * f * x) * np.exp(-x * 9) + .35 * np.sin(2 * np.pi * f * 3.93 * x) * np.exp(-x * 32)) * np.minimum(1, x / .0015)
def horn(n, s=.8, push=1.):
    f, x = hz(n), t(s); env = np.minimum(1, x / .07) * np.minimum(1, (s - x) / .22) ** 1.3; vib = 1 + .004 * np.sin(2 * np.pi * 5 * x) * np.minimum(1, x / .4)
    ph = 2 * np.pi * np.cumsum(f * vib) / R; y = sum(np.sin(k * ph) / k ** (1.5 - .35 * push * env) for k in range(1, 9)); return low(y, 1900) * env / 2.1
def pad(ns, s=1.6): x = t(s); return low(sum(np.sin(2 * np.pi * hz(n) * (1 + d) * x) for n in ns for d in (-.002, 0, .0023)), 1500) / (3 * len(ns)) * np.sin(np.pi * np.minimum(1, x / s)) ** 1.4
def noise(s, lo, hi): return low(high(rng.normal(0, 1, int(R * s)), lo), hi)
def coin(f=5200, s=.35): x = t(s); return sum(a * np.sin(2 * np.pi * f * r * x) for r, a in ((1, 1), (1.47, .7), (2.09, .4))) * np.exp(-x * 17) / 2
def paper(s=.32): x = t(s); return noise(s, 1600, 7500) * (np.exp(-((x - .07) / .035) ** 2) + .55 * np.exp(-((x - .2) / .05) ** 2)) / 2.4
def drum(f=62, s=.7): x = t(s); return np.sin(2 * np.pi * (f * x + 14 * (1 - np.exp(-x * 26)) / 6)) * np.exp(-x * 6.5) + .1 * noise(s, 200, 1400) * np.exp(-x * 50)
def mix(s, *parts, room=.18):
    y = np.zeros(int(R * s))
    for at, gain, x in parts: i = int(R * at); k = min(len(x), len(y) - i); y[i:i + k] += gain * x[:k]
    wet = np.zeros_like(y)  # a small stone room
    for d, g in ((.029, .5), (.043, .42), (.061, .36), (.083, .28), (.117, .2), (.163, .13), (.211, .08)): i = int(R * d); wet[i:] += g * low(y, 3600)[:-i]
    y = y + room * 2 * wet; y *= np.minimum(1, (s - t(s)) / .12); return y
def notes(play, seq, step, at=0, gain=1., **k): return [(at + i * step, gain, play(n, **k)) for i, n in enumerate(seq)]

def choir(ns, s=2.4, vowel=(500, 1000, 2500), men=False):
    """Several voices that never quite agree, through the shape of a mouth."""
    x = t(s); y = np.zeros(len(x))
    for n in ns:
        for v in range(4):
            f = hz(n) * (1 + .0045 * np.sin(2 * np.pi * (4.6 + .35 * v) * x + v * 1.7 + rng.random()) * np.minimum(1, x / .5) + (v - 1.5) * .0035); ph = 2 * np.pi * np.cumsum(f) / R; y += sum(np.sin(k * ph + v) / k for k in range(1, 14 if men else 10))
    out = low(y, 420) * .5 + sum(g * sosfilt(butter(2, [f * .86, f * 1.16], 'band', fs=R, output='sos'), y) for f, g in zip(vowel, (1, .6, .22)))
    return out / np.abs(out).max() * np.sin(np.pi * np.minimum(1, x / s) ** .72) ** 1.2 + .012 * noise(s, 2000, 6000) * np.sin(np.pi * x / s)
def flute(n, s=.7): f, x = hz(n), t(s); env = np.minimum(1, x / .06) * np.minimum(1, (s - x) / .18); return (np.sin(2 * np.pi * np.cumsum(f * (1 + .005 * np.sin(2 * np.pi * 5.2 * x) * np.minimum(1, x / .3))) / R) + .18 * np.sin(4 * np.pi * f * x) + .1 * noise(s, f * .9, f * 3)) * env / 1.3

SOUNDS = {
    # name: (peak volume, English, Spanish, sound)
    'level': (.34, 'You grow in skill', 'Creces en tu senda', lambda: mix(1.5, *notes(harp, ['D4', 'A4', 'D5'], .085, soft=.7), (0, .35, pad(['D3', 'A3'], 1.3)))),
    'learn': (.36, 'Skill learnt', 'Habilidad aprendida', lambda: mix(.9, (0, .8, mallet('G4')), (.07, .8, mallet('D5')), (.07, .16, bell('D6', .8)))),
    'master': (.5, 'Mastery', 'Maestría', lambda: mix(2.4, *notes(harp, ['D4', 'F#4', 'A4', 'D5', 'F#5'], .08, soft=.4), (.4, .3, bell('D6', 1.8)), (.05, .5, pad(['D3', 'A3', 'F#4'], 2.2)))),
    'page': (.3, 'Page turns', 'Se pasa una página', lambda: mix(.5, (0, 1, paper()), room=.05)),
    'chapter': (.34, 'The Chronicle grows', 'La Crónica crece', lambda: mix(1.4, (0, .8, paper()), (.16, .5, bell('A5', 1.2, .2)), (.27, .35, bell('E5', 1.1, .2)))),
    'step': (.45, 'A step on the path', 'Un paso en el camino', lambda: mix(2.2, *notes(harp, ['G3', 'D4', 'G4', 'B4'], .11, soft=.6), (.36, .5, horn('D4', 1.1, .5)), (.36, .32, horn('G3', 1.2, .4)))),
    'errand': (.42, 'Errand done', 'Encargo cumplido', lambda: mix(1.3, (0, .30, coin(5200)), (.06, .26, coin(6100)), (.13, .2, coin(4800)), *notes(harp, ['A4', 'E5'], .12, .12, soft=.4))),
    'coins': (.34, 'Coins', 'Monedas', lambda: mix(.6, *[(a, g, coin(f)) for a, g, f in ((0, .8, 5100), (.05, .6, 6300), (.085, .7, 4700), (.15, .4, 5800))], room=.06)),
    'cut_purse': (.4, 'Something leaves your pocket', 'Algo sale de tu bolsillo', lambda: mix(.7, (0, .5, noise(.16, 500, 2600) * np.sin(np.pi * t(.16) / .16) ** 2 / 2), (.13, .5, coin(4600)), (.19, .35, coin(5400)), room=.05)),
    'trust_up': (.36, 'They trust you more', 'Confían más en ti', lambda: mix(1.1, *notes(harp, ['F4', 'A4'], .13, soft=.75), (0, .3, pad(['F3', 'C4'], 1)))),
    'trust_down': (.4, 'They trust you less', 'Confían menos en ti', lambda: mix(1.2, *notes(harp, ['E4', 'C4', 'A3'], .13, soft=.85), (0, .35, pad(['A2', 'E3'], 1.1)))),
    'bond': (.36, 'A bond grows', 'Un lazo crece', lambda: mix(2, *[(a, .7, bell(n, 1.3, .3)) for a, n in ((0, 'E5'), (.16, 'G5'), (.32, 'C6'), (.56, 'B5'))], (0, .3, pad(['C4', 'G4'], 1.9)))),
    'ready': (.24, 'Ability ready', 'Habilidad lista', lambda: mix(.7, (0, .6, bell('B5', .6, .1)), (.06, .4, bell('F#6', .6, .1)))),
    'perk': (.44, 'A gift is offered', 'Se te ofrece un don', lambda: mix(2.4, *[(i * .07, .45, bell(n, 1.7, .25)) for i, n in enumerate(['A4', 'C5', 'E5', 'A5', 'C6', 'E6'])], (0, .6, pad(['A2', 'E3', 'A3'], 2.3)))),
    'rune': (.3, 'Runes', 'Runas', lambda: mix(.6, (0, .6, bell('E6', .5, .4)), (.045, .45, bell('A6', .45, .3)), room=.08)),
    'attribute': (.42, 'You grow stronger', 'Te haces más fuerte', lambda: mix(1.7, (0, .7, drum(70, .6)), *notes(harp, ['A3', 'E4', 'A4'], .07, .08, soft=.5), (.1, .5, pad(['A2', 'E3', 'C#4'], 1.5)))),
    'room': (.5, 'Floor cleared', 'Piso superado', lambda: mix(1.9, (0, .55, drum(66, .7)), (0, .6, horn('D4', .34)), (.2, .7, horn('G4', .34)), (.4, .85, horn('B4', 1.1)), (.4, .5, horn('G3', 1.1)))),
    'conquest': (.6, 'Conquest!', '¡Conquista!', lambda: mix(4.4, *[(a, .7, drum(60, .8)) for a in (0, .5, 1, 1.5)], *[(a, .7, horn(n, s)) for a, n, s in ((0, 'D4', .4), (.25, 'D4', .25), (.5, 'G4', .55), (1, 'A4', .5), (1.5, 'B4', .5), (1.98, 'D5', 1.9))], *[(a, .4, horn(n, s, .5)) for a, n, s in ((0, 'G3', .9), (1, 'D3', .5), (1.5, 'E3', .5), (1.98, 'G3', 1.9), (1.98, 'B3', 1.9))], *notes(harp, ['G4', 'B4', 'D5', 'G5'], .07, 1.98, .5))),
    'nemesis': (.6, 'Your nemesis!', '¡Tu némesis!', lambda: mix(3, (0, 1, drum(46, 1)), (.38, .8, drum(46, 1)), (0, .8, horn('D3', 2.4, 1.2)), (.38, .6, horn('G#3', 2.2, 1.2)), (0, .7, pad(['D2', 'G#2', 'A2'], 2.9)))),
    'stealth': (.5, 'Silent blow', 'Golpe silencioso', lambda: mix(.6, (0, .7, noise(.14, 700, 4200) * np.sin(np.pi * t(.14) / .14) ** 3 / 2), (.1, .9, low(drum(88, .3), 500)), room=.04)),
    'whistle': (.2, 'Whistle', 'Silbido', lambda: (lambda x: mix(.75, (0, 1, np.sin(2 * np.pi * np.cumsum(1500 + 700 * np.clip((x - .18) / .12, 0, 1) - 350 * np.clip((x - .42) / .12, 0, 1)) / R) * np.minimum(1, x / .03) * np.minimum(1, (.6 - x) / .08) * (1 - .8 * np.exp(-((x - .2) / .02) ** 2)))))(t(.6))),
    'letter': (.34, 'A letter', 'Una carta', lambda: mix(1.1, (0, .9, paper()), (.24, .9, low(drum(120, .2), 700)), (.34, .3, bell('G5', .7, .2)))),
    'prayer': (.42, 'A prayer is heard', 'Se escucha una oración', lambda: mix(3, (0, .9, choir(['F3', 'C4', 'F4', 'A4'], 2.8)), (.1, .4, bell('F5', 2.4, .25)), (1.1, .22, bell('C6', 1.6, .2)), room=.3)),
    'dark_prayer': (.46, 'Something answers', 'Algo responde', lambda: mix(3, (0, 1, choir(['C2', 'G2', 'C3', 'D#3'], 2.8, (360, 760, 2200), men=True)), (0, .7, drum(44, 1.1)), (.9, .4, drum(44, .9)), room=.32)),
    'old_song': (.4, 'The old ones sing', 'Cantan los Antiguos', lambda: mix(2.8, *[(a, .7, flute(n, s)) for a, n, s in ((0, 'A4', .5), (.38, 'C5', .4), (.68, 'D5', .45), (1.02, 'G4', 1.1))], (0, .5, pad(['D3', 'A3'], 2.6)), *notes(mallet, ['D5', 'A5'], .5, .3, .3), room=.24)),
    'hymn': (.52, 'You rise in your faith', 'Asciendes en tu religión', lambda: mix(4.2, (0, .5, choir(['F3', 'A3', 'C4'], 1.7)), (1, .8, choir(['A#3', 'D4', 'F4'], 1.6)), (1.95, 1, choir(['F3', 'C4', 'F4', 'A4', 'C5'], 2.2)), (0, .35, bell('F4', 2.6, .3)), (1.95, .5, bell('F5', 2.2, .35)), (2.2, .25, bell('A5', 1.8, .3)), room=.34)),
    'dark_hymn': (.55, 'You sink into the Abyss', 'Te hundes en el Abismo', lambda: mix(4.2, (0, .6, choir(['C2', 'G2'], 1.8, (360, 760, 2200), men=True)), (1.1, .9, choir(['C#2', 'G#2', 'C#3'], 1.6, (360, 760, 2200), men=True)), (2, 1, choir(['C2', 'G2', 'C3', 'D#3'], 2.2, (420, 860, 2300), men=True)), *[(a, .8, drum(42, 1.1)) for a in (0, 1.1, 2)], room=.34)),
    'old_hymn': (.48, 'The old ones know your name', 'Los Antiguos saben tu nombre', lambda: mix(4, *[(a, .7, flute(n, s)) for a, n, s in ((0, 'D4', .5), (.4, 'F4', .5), (.8, 'A4', .6), (1.3, 'C5', .5), (1.7, 'D5', 1.8))], (0, .5, choir(['D3', 'A3'], 3.6)), *[(a, .7, drum(58, .7)) for a in (0, .8, 1.7)], *notes(harp, ['D4', 'A4', 'D5'], .09, 1.7), room=.26)),
}
def main():
    d = OUT / 'sounds/ui'; d.mkdir(parents=True, exist_ok=True); js = {}
    for name, (peak, en, es, make) in SOUNDS.items():
        y = make(); y = low(y, 9500); y = y / np.abs(y).max() * peak
        pcm = (np.clip(y, -1, 1) * 32767).astype('<i2').tobytes()
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(R), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '4', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', str(d / f'{name}.ogg')], input=pcm, check=True)
        js[f'ui.{name}'] = {'subtitle': f'subtitles.dragon_heroes.ui.{name}', 'sounds': [f'dragon_heroes:ui/{name}']}
        print(f'{name:11} {len(y) / R:4.1f} s  rms {np.sqrt((y ** 2).mean()):.3f}  {(d / (name + ".ogg")).stat().st_size // 1024} KB')
    (OUT / 'sounds.json').write_text(json.dumps(js, indent=1) + '\n')
def texts(): return {f'subtitles.dragon_heroes.ui.{n}': (en, es) for n, (_, en, es, _) in SOUNDS.items()}
if __name__ == '__main__': main()
