"""What is heard where nothing is, made from nothing: python3 sounds.py [names]. Original; the voices of the creature are those of the game, far too low."""
import json, subprocess, sys
from pathlib import Path
sys.path[:0] = [str(Path(__file__).resolve().parents[1] / 'sound_art')]
import numpy as np
from sounds import R, hz, t, low, high, harp, bell, pad, drum, choir, flute, horn  # noqa
OUT = Path(__file__).resolve().parents[2] / 'thevoid/src/main/resources/assets/dragon_void'
rng = np.random.default_rng(1013)


def place(s, *parts):
    y = np.zeros(int(R * s))
    for at, gain, x in parts:
        i = int(R * at)
        if i < len(y): k = min(len(x), len(y) - i); y[i:i + k] += gain * x[:k]
    return y


def hall(y, s=3.0, wet=.6):
    n = int(R * s); h = rng.normal(0, 1, n) * np.exp(-np.arange(n) / R * 6.4 / s); h = low(high(h, 90), 2800); h /= np.sqrt((h ** 2).sum()); m = len(y) + n; F = 1 << int(np.ceil(np.log2(m))); return y + wet * np.fft.irfft(np.fft.rfft(y, F) * np.fft.rfft(h, F), F)[:len(y)]


def ends(y, a=.02, b=.4): n = len(y); x = np.arange(n) / R; return y * np.minimum(1, x / a) * np.minimum(1, (n / R - x) / b)
def loop(make, s, over=3.0): n, k = int(R * s), int(R * over); y = make(s + over); y = np.pad(y, (0, max(0, n + k - len(y)))); out = y[:n].copy(); f = np.sqrt(np.linspace(0, 1, k)); out[:k] = out[:k] * f + y[n:n + k] * np.sqrt(1 - np.linspace(0, 1, k)); return out
def glide(f): return np.cumsum(f) / R
def saw(f): p = glide(f); return 2 * (p % 1) - 1
def noise(s, lo, hi, seed): return low(high(np.random.default_rng(seed).normal(0, 1, int(R * s)), lo), hi)
def sub(s, f, wob=.5): x = t(s); return np.sin(2 * np.pi * f * x) + .6 * np.sin(2 * np.pi * (f + wob) * x) + .3 * np.sin(2 * np.pi * f * 2.02 * x)
def crush(y, bits=4, hold=22): k = 2 ** bits; q = np.repeat(y[::hold], hold)[:len(y)]; return np.round(q * k) / k


def cluster(s, f, spread=.06, n=7, seed=1, dark=900):
    """many voices that do not agree"""
    r = np.random.default_rng(seed); x = t(s); y = np.zeros(len(x))
    for i in range(n): d = f * (1 + r.uniform(-spread, spread)); y += saw(d * (1 + .006 * np.sin(2 * np.pi * r.uniform(.1, .5) * x + r.uniform(0, 6))))
    return low(y / n, dark)


def moan(s, f0, f1, seed=1):
    """a throat as wide as a well"""
    x = t(s); f = f0 * (f1 / f0) ** (x / s) * (1 + .05 * np.sin(2 * np.pi * 5.1 * x) * np.linspace(0, 1, len(x))); y = saw(f) * .6 + saw(f * 1.012) * .5 + .8 * noise(s, 60, 700, seed) * (.6 + .4 * np.sin(2 * np.pi * 23 * x)); return sum(low(high(y, a * .8), a * 1.3) * g for a, g in ((210, 1), (520, .8), (1300, .35))) + .5 * low(y, 120)


def omen(): return hall(place(8, (0, .9, ends(sub(7.6, 36.7, .37), 2.4, 2.6)), (.4, .5, ends(cluster(6.4, 73.4, .05, 8, 3, 420), 3, 2)), (2.2, .42, ends(cluster(4.6, 77.8, .02, 5, 5, 700), 2.6, 1.6)), (.8, .5, ends(noise(5.2, 200, 2600, 9), 4.9, .12)), (6.0, 1.3, drum(34, 1.6))), 3.4, .8)
def heart(): return place(1.1, (0, 1, drum(44, .4)), (.24, .72, drum(39, .5)))
def take(): x = t(2.6); up = 60 * (24 ** (x / 2.6)); return place(3.6, (0, .5, ends(low(saw(up) + saw(up * 1.06), 2600), .5, .02)), (0, .7, ends(noise(2.6, 300, 5200, 4), 2.5, .01)), (0, .5, ends(moan(2.6, 90, 420, 8), 1.6, .02)), (2.62, 1.6, drum(30, .95)))
def words(): return place(.9, (0, .8, crush(noise(.09, 200, 5000, 3), 3, 9)), (.12, .5, crush(noise(.05, 600, 7000, 5), 2, 14)), (.0, .9, drum(48, .5)), (.2, .5, crush(ends(cluster(.34, 110, .2, 5, 9, 3000), .01, .1), 3, 18)), (.6, .4, crush(noise(.06, 400, 6000, 7), 2, 20)))
def stare(): x = t(5); return hall(ends((np.sign(np.sin(2 * np.pi * 55 * x)) * .3 + np.sin(2 * np.pi * 110.5 * x) * .4 + noise(5, 900, 6000, 12) * .35 * (.5 + .5 * np.sin(2 * np.pi * 31 * x))) * np.clip(x / 1.3, 0, 1) ** 2 * (1 + .3 * np.sin(2 * np.pi * 7 * x)), .4, .7), 1.6, .35)
def tide(): return hall(place(6, (0, .9, bell('D2', 5, .4)), (0, .7, bell('G#1', 5, .3)), (0, .8, drum(32, 1.6)), (.4, .8, ends(noise(4.5, 60, 900, 21), 4.3, .05)), (1.4, .6, ends(cluster(3.4, 58, .08, 9, 6, 900), 3.2, .05)), (4.9, 1.8, drum(27, 1))), 3, .6)
def pull(): x = t(7); return hall(ends(noise(7, 90, 1500, 31) * (.6 + .4 * np.sin(2 * np.pi * (6 + x) * x)) + .7 * moan(7, 70, 44, 14) + .6 * sub(7, 31, 1.2), 1.4, .5), 1.8, .4)
def death(): return hall(place(9.4, (0, 1.2, ends(moan(4.6, 130, 48, 3), .03, 1.2)), (.6, .8, ends(moan(4.4, 170, 60, 7), .4, 1.2)), (3, .7, ends(cluster(3.9, 49, .1, 9, 4, 1500), 2, .04)), (2.6, 1, ends(noise(4.4, 120, 4200, 41), 4.2, .03)), (7.05, 1.8, drum(25, 1.8)), (8.0, .22, bell('D6', 1.4, .3))), 2.6, .5)
def drone(s): x = t(s); return hall(.5 * sub(s, 41.2, .21) + .4 * cluster(s, 82.4, .03, 7, 17, 300) * (.6 + .4 * np.sin(2 * np.pi * .047 * x)) + .2 * noise(s, 80, 400, 23) * (.5 + .5 * np.sin(2 * np.pi * .071 * x + 2)) + place(s, *((a, .16, ends(moan(3.2, 60, 47, int(a)), 1.2, 1.4)) for a in (9.5, 27))), 3.4, .5)


def strings(note, d, dark=1500, bite=.008, off=1.006):
    """many bows at once, close to the bridge"""
    f = hz(note); n = int(R * d); x = np.arange(n) / R; y = sum(saw(np.full(n, f * k)) for k in (1, off, 1 / off, 2.003)) / 4 + .12 * noise(d, 1500, 6000, int(f)); return ends(high(low(y, dark), 90), bite, min(.09, d / 3))
def taiko(f, s, hard=.5): x = t(s); return drum(f, s) + hard * ends(noise(s, 120, 1900, int(f * 7)), .001, s * .9) * np.exp(-x * 26)
def shriek(note, d, up=1.5): x = t(d); f = hz(note) * (1 + (up - 1) * (x / d) ** 2) * (1 + .012 * np.sin(2 * np.pi * 6.7 * x)); return ends(high(low(saw(f) + saw(f * 1.031) + saw(f * .982), 5200), 500), d * .6, .04)
def box(note, d=1.8): f = hz(note) * 1.011; x = t(d); return sum(a * np.sin(2 * np.pi * f * k * x * (1 + .0016 * np.sin(2 * np.pi * 3.1 * x))) * np.exp(-x * q) for k, a, q in ((1, 1, 3.2), (3.01, .34, 6), (5.9, .16, 11))) * np.minimum(1, x / .002)
def both(*q): n = max(map(len, q)); return sum(np.pad(x, (0, n - len(x))) for x in q)
def warm(y, k=2.2): y = y / np.abs(y).max(); return np.tanh(y * k) / np.tanh(k)


# what was sung over the dead eight hundred years ago; it belongs to nobody
DIES = [('F', 1), ('E', 1), ('F', 1), ('D', 1), ('E', 1), ('C', 1), ('D', 1), ('D', 1), ('F', 1), ('F', 1), ('G', 1), ('F', 1), ('E', 1), ('D', 1), ('C', 1), ('E', 1), ('F', 1), ('E', 1), ('D', 2)]
def under(n): return {'F': 'A#', 'E': 'A', 'D': 'F', 'C': 'E', 'G': 'C'}[n]


def battle(s):
    """a heart and low bows that do not stop; over them the old song for the dead, first from a broken music box, then from many throats"""
    beat = 60 / 96; parts = []; n = int(s / beat); line = ['D2', 'D2', 'D#2', 'D2', 'F2', 'D2', 'C#2', 'D#2']
    for i in range(n):
        a = i * beat; part = (i // 32) % 4; bar = i // 8; full = part in (1, 2)
        parts += [(a, .8, drum(41, .36)), (a + beat * .27, .5, drum(37, .3))]
        for k in range(2): parts.append((a + k * beat / 2, (.34 if full else .24) + .1 * (k == 0), strings(line[(i * 2 + k) % 8], beat * .44, 1250 + 500 * full)))
        if full and i % 2: parts.append((a + beat / 2, .16, strings('D3', beat * .3, 2600)))
        if i % 8 == 0: parts += [(a, 1.1, hall(taiko(32, 1.3), 1.6, .5)), (a, .3, bell('D3', 4, .3)), (a, .34, pad(['D2', 'A2'], beat * 8.4))]
        if full and i % 4 == 2: parts.append((a, .8, taiko(48, .5)))
        if full and i % 8 in (6, 7): parts += [(a, .7, taiko(56, .3)), (a + beat * .5, .8, taiko(50, .35))]
        if i % 32 == 28: parts += [(a, .36, shriek('D5', beat * 3.9)), (a, .4, ends(noise(beat * 3.9, 300, 5200, i), beat * 3.7, .05))]
        if part == 3 and i % 16 == 4: parts.append((a, .5, ends(moan(beat * 7, 62, 48, i), .6, 1.4)))
    for turn in range(int(s / (beat * 128)) + 1):
        for part, step, make in ((0, 1.5, lambda q, d: both(.5 * box(q + '5', 2.0), .16 * box(q + '6', 1.4))), (1, 1.5, lambda q, d: choir([q + '3', under(q) + '3', q + '4'], d * 1.12, (520, 900, 2500))), (2, 1.5, lambda q, d: both(.8 * choir([q + '3', under(q) + '3', q + '4'], d * 1.12, (640, 1100, 2600)), .5 * horn(q + '3', d * 1.05))), (3, 1.5, lambda q, d: .36 * box(q + '5', 2.4))):
            at = (turn * 128 + part * 32 + 1) * beat
            for q, d in DIES:
                if at < s - .5: x = make(q, d * step * beat); parts.append((at, .62 if part in (1, 2) else .5, x))
                at += d * step * beat
    return warm(hall(place(s, *parts), 2.2, .3), 1.9)


def hunt(s):
    """without its skin it is quicker: an organ, bows that saw, and everybody sings at once"""
    beat = 60 / 144; parts = []; n = int(s / beat); line = ['D3', 'D3', 'D#3', 'D3', 'F3', 'D3', 'D#3', 'C#3']
    root = ['D', 'D', 'A#', 'A', 'D', 'G', 'D#', 'A']
    for i in range(n):
        a = i * beat; bar = i // 4; part = (i // 32) % 4; r = root[bar % 8]; low_ = r + ('1' if r in ('A#', 'A', 'G') else '2'); calm = part == 2
        for k in range(4): parts.append((a + k * beat / 4, (.15 if calm else .26) + .08 * (k == 0), strings(line[(i * 4 + k) % 8], beat * .24, 2100 if not calm else 1100, .004)))
        parts.append((a, .5, strings(low_, beat * .9, 900)))
        if not calm:
            if i % 4 == 0: parts.append((a, 1.2, taiko(36, .8)))
            if i % 4 in (1, 3): parts.append((a + beat * .5, .8, taiko(46, .4)))
            if i % 4 == 2: parts += [(a, 1, taiko(40, .6)), (a, .2, ends(noise(.18, 900, 7000, i), .001, .16))]
            if i % 16 >= 14: parts += [(a + k * beat / 4, .5 + .1 * k, taiko(60 - 3 * k, .2)) for k in range(4)]
        elif i % 4 == 0: parts += [(a, .9, drum(38, .5)), (a + beat * .5, .6, drum(34, .4))]
        if i % 16 == 0: parts += [(a, .42, bell('D3', 5, .4)), (a, .3, bell('D#2', 5, .4))]
        if i % 4 == 0: q = [r + '2', r + '3', {'D': 'A', 'A#': 'F', 'A': 'E', 'G': 'D', 'D#': 'A#'}[r] + '3']; parts.append((a, .34, ends(low(sum(saw(np.full(int(R * beat * 4.05), hz(v) * k)) for v in q for k in (1, 2.005)) / 6, 1700), .02, .08)))
        if i % 32 == 27: parts += [(a, .5, shriek('A5', beat * 4.8, 1.8)), (a, .4, ends(moan(beat * 5, 90, 260, i), 1.4, .05))]
    for turn in range(int(s / (beat * 128)) + 1):
        for part in range(4):
            at = (turn * 128 + part * 32) * beat; step = 1.5
            for q, d in DIES:
                L = d * step * beat
                if at < s - .5: parts.append((at, .8 if part != 2 else .5, both(.7 * choir([q + '4', under(q) + '3', q + '3'], L * .92, (700, 1180, 2700)), .5 * horn(q + '3', L * .9)) if part != 2 else both(.5 * box(q + '5', 1.8), .7 * choir([q + '3'], L, (420, 700, 2300)))))
                at += L
    return warm(hall(place(s, *parts), 1.7, .24), 2.2)


def dawn(s):
    """what comes after: a harp, a flute, and a world that is still there"""
    parts = []; step = 4.4; ch = [['D3', 'A3', 'D4', 'F#4'], ['B2', 'F#3', 'D4', 'F#4'], ['G2', 'D3', 'B3', 'D4'], ['A2', 'E3', 'C#4', 'E4'], ['F#2', 'C#3', 'A3', 'C#4'], ['G2', 'D3', 'B3', 'G4'], ['E2', 'B2', 'G3', 'E4'], ['A2', 'E3', 'A3', 'C#4']]
    tune = [(0, 'A4', 2), (2.2, 'F#4', 1), (3.3, 'G4', 1), (4.4, 'B4', 2.8), (7.7, 'A4', 1), (8.8, 'G4', 2), (11, 'D4', 2), (13.2, 'E4', 3.6), (17.6, 'A4', 2), (19.8, 'C#5', 2), (22, 'D5', 3), (25.3, 'B4', 1), (26.4, 'G4', 2), (28.6, 'B4', 1.6), (30.8, 'A4', 4)]
    n = int(s / step)
    for i in range(n):
        c = ch[i % 8]; a = i * step; end = i >= n - 1; parts.append((a, .5, pad(c if not end else ch[0], step + 2.5)))
        if not end:
            for k, q in enumerate((0, 1, 2, 3, 2, 1, 3, 2)): parts.append((a + k * step / 8, .3, harp(c[q][:-1] + str(int(c[q][-1]) + 1), 2.4, .7)))
        if i >= 8: parts.append((a, .2, choir(c[1:], step + .6, (520, 1040, 2500))))
    for k in range(2):
        for a, note, d in tune:
            b = 8.8 + k * 35.2 + a
            if b < s - 7: parts.append((b, .36, flute(note, d)))
    return ends(hall(place(s, *parts), 2.8, .45), 1.5, 5)


X = {'omen': (.7, omen), 'heart': (.8, heart), 'take': (.75, take), 'words': (.42, words), 'stare': (.45, stare), 'tide': (.8, tide), 'pull': (.7, pull), 'death': (.85, death), 'drone': (.4, lambda: loop(drone, 40), 'm'), 'music/void': (.9, lambda: loop(battle, 128 * 60 / 96, .6), 'm'), 'music/shadow': (.92, lambda: loop(hunt, 128 * 60 / 144 * 2, .4), 'm'), 'music/dawn': (.5, lambda: dawn(88), 'm')}
W = 'mob/warden/'; GAME = {
    'rise': [(f'{W}emerge', .5)], 'scream': [(f'mob/ghast/scream{i}', .5) for i in range(1, 6)] + [(f'{W}roar_{i}', .5) for i in range(1, 6)], 'groan': [(f'{W}agitated_{i}', .5) for i in range(1, 7)] + [('mob/enderdragon/growl1', .5), ('mob/enderdragon/growl3', .5)],
    'laugh': [(f'entity/witch/ambient{i}', .42) for i in (1, 3, 5)] + [('entity/witch/celebrate', .4)], 'tear': [(f'mob/slime/big{i}', .3) for i in (1, 2)] + [(f'mob/creaking/creaking_attack{i}', .4) for i in (1, 2, 3)], 'skitter': [(f'mob/warden/tendril_clicks_{i}', .8) for i in (1, 2, 3, 4)] + [(f'mob/spider/say{i}', .5) for i in (1, 3)], 'howl': [(f'mob/endermen/scream{i}', .36) for i in (1, 2, 3, 4)] + [(f'block/sculk_shrieker/shriek{i}', .42) for i in (1, 2)],
    'strike': [(f'{W}attack_impact_{i}', .55) for i in (1, 2)] + [('random/explode2', .5)], 'whisper': [('ambient/nether/soulsand_valley/whisper%d' % i, .6) for i in range(1, 9)]}
SAY = {'laugh': ('It laughs', 'Se ríe'), 'tear': ('Something tears', 'Algo se desgarra'), 'skitter': ('Fingers on stone', 'Dedos sobre la piedra'), 'howl': ('The shadow screams', 'La sombra grita'), 'omen': ('Something has seen you', 'Algo te ha visto'), 'heart': ('A heart that is not yours', 'Un corazón que no es el tuyo'), 'take': ('It takes you', 'Se te lleva'), 'stare': ('It looks', 'Te mira'), 'tide': ('The dark comes in', 'Sube la oscuridad'), 'pull': ('It draws everything in', 'Lo atrae todo'), 'death': ('It ends', 'Se acaba'), 'rise': ('It comes up', 'Sale del suelo'), 'scream': ('It screams', 'Grita'), 'groan': ('It groans', 'Gime'), 'strike': ('It strikes', 'Golpea'), 'whisper': ('Those whom it has eaten', 'Los que se comió')}


def main(only=()):
    for name, (peak, make, *kind) in X.items():
        if only and name not in only: continue
        y = low(make(), 9000 if not kind else 7600); y = y / np.abs(y).max() * peak; f = OUT / f'sounds/{name}.ogg'; f.parent.mkdir(parents=True, exist_ok=True); pcm = (np.clip(y, -1, 1) * 32767).astype('<i2').tobytes()
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(R), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '3' if kind else '4', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', str(f)], input=pcm, check=True); print(name, round(len(y) / R, 1), 's', f.stat().st_size // 1024, 'KB', flush=True)
    wire()


def wire():
    js = {}
    for n, v in X.items(): e = n.replace('/', '.'); js[e] = {**({'subtitle': f'subtitles.dragon_void.{e}'} if e in SAY else {}), 'sounds': [{'name': f'dragon_void:{n}', **({'stream': True} if len(v) > 2 else {})}]}
    for n, files in GAME.items(): js[n] = {'subtitle': f'subtitles.dragon_void.{n}', 'sounds': [{'name': f'minecraft:{f}', 'pitch': p} for f, p in files]}
    OUT.mkdir(parents=True, exist_ok=True); (OUT / 'sounds.json').write_text(json.dumps(js, indent=1) + '\n')


if __name__ == '__main__': wire() if sys.argv[1:] == ['json'] else main(sys.argv[1:])
