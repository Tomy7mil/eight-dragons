"""The sounds that frighten in the Echo: the voices of the game itself, lower and slower and only named here (GAME, AIR), and what is calculated here (KINDS, BEDS): rooms, a heart, whispered syllables, the air. python3 fear.py [kinds or kind/number ...]
Nothing is recorded or taken from elsewhere. Bodies of wood, bone, stone, iron and ice are banks of resonances; they are set ringing by friction (which sticks and slips) and by blows; the rooms are long tails
of noise that die away in each band of frequency in a time of its own. What has a place in the world is mono, the beds of the lands are stereo and closed in a ring, so that they have no seam.
  python3 fear.py            all sounds, sounds.json          python3 fear.py json      only sounds.json
  python3 fear.py check      measures of what is there        python3 fear.py picture <file.png> <kinds>   spectra to look at"""
import json, subprocess, sys, zlib
from pathlib import Path
import numpy as np
from scipy.signal import butter, fftconvolve, lfilter, sosfilt, sosfiltfilt
R = 44100
LAP = 5   # seconds, as in dragondeep.client.fear.Bed
OUT = Path(__file__).resolve().parents[2] / 'deep/src/main/resources/assets/dragon_deep'


# ---- small things

def dice(*what): return np.random.default_rng(zlib.crc32(repr(what).encode()))
def t(s): return np.arange(int(R * s)) / R
def db(x): return 20 * np.log10(np.maximum(1e-9, x))
def gain(d): return 10 ** (d / 20)
def low(x, f, k=2): return sosfilt(butter(k, min(f, R * .49), 'low', fs=R, output='sos'), x)
def high(x, f, k=2): return sosfilt(butter(k, f, 'high', fs=R, output='sos'), x)
def band(x, lo, hi, k=2): return low(high(x, lo, k), hi, k)
def put(y, at, x, g=1.):
    i = int(R * at); k = min(len(x), len(y) - i)
    if k > 0: y[i:i + k] += g * x[:k]
def curve(r, s, step, lo, hi, smooth=True):
    """something that wanders between two values, a new one every step seconds"""
    n = int(R * s); k = max(2, int(np.ceil(s / step)) + 2); p = r.uniform(lo, hi, k); x = np.arange(n) / R / step
    if not smooth: return np.interp(x, np.arange(k), p)
    i = np.minimum(x.astype(int), k - 2); u = x - i; u = u * u * (3 - 2 * u); return p[i] * (1 - u) + p[i + 1] * u
def swell(s, up, down, hard=1.5):
    x = t(s); return np.clip(x / max(up, 1e-4), 0, 1) ** hard * np.clip((s - x) / max(down, 1e-4), 0, 1) ** hard


# ---- bodies

def ring(x, f, long, g=1.):
    """one resonance: long is the time in which it falls by 60 dB"""
    if f > R * .46: return np.zeros(len(x))
    q = 10 ** (-3 / (long * R)); w = 2 * np.pi * f / R; return lfilter([g * np.sin(w)], [1, -2 * q * np.cos(w), q * q], x)
def body(x, modes): return sum(ring(x, f, l, g) for f, l, g in modes)
def beam(r, f0, long, n=5, extra=8, top=3200, loose=.05):
    """a bar of something: the overtones of a bar that is held at both ends, and some that belong to nobody"""
    m = [(f0 * q * r.uniform(1 - loose, 1 + loose), long / (1 + i * .9), .9 ** i) for i, q in enumerate((1, 2.756, 5.404, 8.933, 13.34)[:n])]
    return m + [(f, long * r.uniform(.12, .5) * (f0 / f) ** .35, r.uniform(.15, .6)) for f in np.exp(r.uniform(np.log(f0 * 1.5), np.log(top), extra))]
def slips(r, rate, power, rough=.25, wild=.5):
    """friction: something sticks and slips, so many times a second"""
    n = len(rate); ph = np.cumsum(rate) / R; k = np.arange(1, int(ph[-1])); at = np.searchsorted(ph, k + r.uniform(-rough, rough, len(k))); at = at[(at > 0) & (at < n - 1)]
    y = np.zeros(n); np.add.at(y, at, power[at] * np.exp(r.normal(0, wild, len(at)))); return y
def grains(r, n, density, power, wild=.8):
    """many small blows, so many a second (a number or a curve)"""
    hit = r.random(n) < np.broadcast_to(density, n) / R; y = np.zeros(n); k = int(hit.sum()); y[hit] = np.exp(r.normal(0, wild, k)) * r.choice([-1, 1], k); return y * power
def hiss(r, n): return r.normal(0, 1, n)


# ---- rooms

_rooms = {}
def room(name, ear=0):
    """the answer of a room to one clap, for one ear or the other. Seconds of the tail for each octave from 60 Hz to 16 kHz"""
    if (name, ear) in _rooms: return _rooms[name, ear]
    tails, first, build, early, seed = {
        'vault': ((6.4, 6.2, 5.6, 4.8, 3.6, 2.3, 1.2, .5, .3), .055, .09, 16, 1),      # the Echo: hundreds of steps across
        'far': ((6.8, 6.4, 5.2, 3.8, 2.4, 1.2, .5, .25, .2), .16, .3, 10, 2),          # the same, heard from its other end
        'hall': ((2.6, 2.6, 2.3, 2.0, 1.6, 1.2, .8, .4, .2), .018, .03, 14, 3),
        'corridor': ((2.2, 2.0, 1.9, 1.7, 1.3, .8, .4, .2, .2), .03, .015, 26, 4),
        'wall': ((.34, .3, .24, .16, .1, .06, .04, .03, .02), .002, .003, 8, 5),       # a hollow in the stone
        'skin': ((.12, .12, .1, .09, .08, .07, .06, .05, .04), .001, .002, 6, 6),      # right beside one's head
    }[name]
    r = dice('room', name, seed + 100 * ear); n = int(R * max(tails) * 1.15); x = np.arange(n) / R; F = np.fft.rfft(r.normal(0, 1, n)); f = np.fft.rfftfreq(n, 1 / R); y = np.zeros(n)
    for i, s in enumerate(tails):
        c = 60 * 2 ** i; mask = np.exp(-(np.log2(np.maximum(f, 1) / c) / .6) ** 2)
        if i == 0: mask[f < c] = 1
        y += np.fft.irfft(F * mask, n) * 10 ** (-3 * x / s)
    y *= 1 - np.exp(-x / build); y = np.concatenate([np.zeros(int(R * first)), y]); y = high(y, 35)
    y /= np.sqrt((y ** 2).sum())
    span = .3 if name in ('vault', 'far') else .012 if name in ('wall', 'skin') else .11
    for k in range(early):
        at = first + span * r.random() ** 1.4; a = .3 * (1 - .7 * (at - first) / span) * r.choice([-1, 1]); click = np.zeros(400); click[0] = 1; put(y, at, low(click, r.uniform(900, 5000), 1), a)
    _rooms[name, ear] = y / np.sqrt((y ** 2).sum()); return _rooms[name, ear]
def inside(x, name, wet=.5, dry=1., more=None):
    """a sound in a room, with the whole of its tail"""
    h = room(name); y = fftconvolve(x, h) * wet; y[:len(x)] += dry * x; return y if more is None else y[:len(x) + int(R * more)]
def away(x, far):
    """what the air takes from a sound on its way (far: 0 beside, 1 at the other end of the vault)"""
    return low(x, 14000 * .06 ** far, 1) if far > 0 else x


# ---- one sound after the other; r are the dice of the variant, i its number

def creak_bone(r, i):
    s = r.uniform(.9, 2.1); x = t(s); f0 = r.uniform(360, 720); rate = np.exp(curve(r, s, .22, np.log(5), np.log((26, 44, 18, 60, 34, 22)[i % 6]))); env = np.clip(curve(r, s, .16, -.35, 1.1), 0, 1) * swell(s, .05, .3, .7)
    modes = [(f0 * q * r.uniform(.97, 1.03), l, g) for q, l, g in ((1, .075, 1), (1.98, .05, .7), (3.05, .034, .5), (4.4, .022, .4), (6.1, .016, .3))] + [(r.uniform(130, 210), .06, .5)]
    y = body(slips(r, rate, env, .45, .8), modes); y /= np.abs(y).max(); snap = body(np.r_[1, .4, -.6, np.zeros(R // 3)], [(f * r.uniform(.9, 1.1), l, 1) for f, l in ((f0 * .6, .05), (f0 * 1.7, .035), (2700, .016), (4300, .01))])
    out = np.zeros(len(y) + R // 2); out[:len(y)] = y
    for _ in range(r.integers(1, 3)): put(out, r.uniform(.5, .95) * s, snap / np.abs(snap).max(), r.uniform(.4, .9))
    return inside(away(out, .2), 'vault', .22)
def creak_root(r, i):
    """something living and damp that bends: the great fungi and what hangs from the vault"""
    s = r.uniform(1.6, 3.4); env = np.clip(curve(r, s, .45, -.2, 1), 0, 1) ** 1.2 * swell(s, .25, .5, .8); rate = np.exp(curve(r, s, .4, np.log(7), np.log(r.uniform(28, 64))))
    e = low(slips(r, rate, env, .4, .7), 2600, 1); f0 = r.uniform(62, 120); a, b = (body(e, [(f0 * k * q * r.uniform(.95, 1.05), .05 / q ** .5, 1 / q ** .7) for q in (1, 1.7, 2.6, 4.1, 6.3, 9.2)]) for k in (1, r.uniform(1.25, 1.6))); m = curve(r, s, .5, 0, 1)
    wet = band(hiss(r, len(env)), 350, 1900) * low(grains(r, len(env), 26, env), 60, 1); y = a * m + b * (1 - m); y = y / np.abs(y).max() + .16 * wet / np.abs(wet).max(); return inside(away(y, .25), 'vault', .22)
def drop(r, i):
    y = np.zeros(int(R * 2.6)); at = .01
    for k in range(int(r.choice([1, 1, 2, 3]))):
        f = r.uniform(620, 2100); x = t(.16); one = np.sin(2 * np.pi * np.cumsum(f * (1 + r.uniform(1, 5) * x)) / R) * np.exp(-x * r.uniform(34, 70)) * np.minimum(1, x / .0008); tick = band(hiss(r, 260) * np.exp(-np.arange(260) / 40), 1500, 9000); put(y, at, tick / np.abs(tick).max(), .25); put(y, at + r.uniform(.006, .02), one, r.uniform(.6, 1)); at += r.uniform(.14, .9)
    return inside(away(y, .1), 'vault', .75)
def bell(r, i):
    """a drowned bell: soft at the beginning, without its bright notes, and the water moves it"""
    s = 6.5; x = t(s); f = (73.4, 82.4, 98, 110, 65.4, 87.3)[i % 6]; sway = 1 + .0045 * np.cumsum(low(hiss(r, len(x)), .8, 1)) / 900; sway = 1 + np.clip(sway - 1, -.02, .02); y = np.zeros(len(x))
    for q, a, d in ((1, .7, .5), (2.0, 1, .8), (2.4, .75, 1.0), (3.0, .5, 1.4), (4.02, .4, 1.9), (5.35, .2, 2.8), (6.8, .12, 4)):
        for split in (-1, 1): y += a * np.sin(2 * np.pi * np.cumsum(f * q * (1 + split * .0016 * r.uniform(.6, 1.5)) * sway) / R + r.random() * 6) * np.exp(-x * d)
    y *= np.minimum(1, x / .035) ** .8 * (1 + .18 * np.sin(2 * np.pi * r.uniform(.5, .9) * x)); y = low(y, 720, 1); y /= np.abs(y).max()
    for _ in range(r.integers(2, 7)):
        g = r.uniform(240, 700); b = t(.2); put(y, r.uniform(.3, 5), np.sin(2 * np.pi * np.cumsum(g * (1 + 2.4 * b)) / R) * np.exp(-b * 26) * np.minimum(1, b / .004), r.uniform(.02, .07))
    return inside(y, 'far', .7)
def tract(x, forms, wide=.16): return sum(g * sosfilt(butter(1, [f * (1 - wide), f * (1 + wide)], 'band', fs=R, output='sos'), x) for f, g in forms)
def puffs(r, i):
    """the air around a flame that struggles, below the fire of the game: soft low puffs, faster and faster. The client lets both of them falter, and cuts them off when the light goes out"""
    s = 2.5; n = int(R * s); rate = np.linspace(6, r.uniform(12, 17), n) * curve(r, s, .16, .7, 1.35); beat = np.clip(np.sin(2 * np.pi * np.cumsum(rate) / R) * .7 + curve(r, s, .09, -.2, .9), 0, None) ** 1.3
    y = low(band(hiss(r, n), 70, 420, 1) * beat, 700, 2) + .12 * low(band(hiss(r, n), 300, 1500, 1) * beat ** 2, 1800, 2); return y / np.abs(y).max() * swell(s, .02, .2)
def heart(r, i):
    """so far below that one feels it more than one hears it"""
    y = np.zeros(int(R * 1.1)); flesh = np.zeros(len(y))
    for at, g, f in ((.02, 1, 43), (.02 + r.uniform(.24, .29), .72, 50)):
        x = t(.5); ph = 2 * np.pi * np.cumsum(f * (1 + .6 * np.exp(-x * 30))) / R; put(y, at, np.sin(ph) * np.exp(-x * 11) * np.minimum(1, x / .012), g)
        # small loudspeakers have nothing at 50 Hz: the valve itself, between 120 and 200, tells them that something beats
        put(flesh, at, (np.sin(3 * ph) + .8 * np.sin(4 * ph + 1) + .35 * np.sin(5 * ph + 2)) * np.exp(-x * 17) * np.minimum(1, x / .01) + .5 * band(hiss(r, len(x)), 110, 260) * np.exp(-x * 24), g)
    y = np.tanh(y * 2.2) + .75 * flesh / np.abs(flesh).max(); return low(inside(low(y, 420, 1), 'vault', .08), 520, 1)
VOWEL = {'a': ((860, 1), (1420, .7), (2650, .3)), 'e': ((560, 1), (1950, .6), (2700, .35)), 'i': ((390, .9), (2350, .7), (3100, .5)), 'o': ((600, 1), (1020, .8), (2500, .2)), 'u': ((420, 1), (850, .6), (2350, .14))}
def syllable(r, onset, vowel, s=.24, small=1.):
    """one syllable that nobody has said, only breathed"""
    m = int(R * s); n = hiss(r, m); v = [(f * small, g) for f, g in VOWEL[vowel]]; locus = [(f * (.8 if onset == 'm' else 1.12) * small, g) for f, g in VOWEL['e' if onset in 'st' else 'u']]; u = np.clip(t(s)[:m] / .07, 0, 1); y = (tract(n, locus) * (1 - u) + tract(n, v) * u); e = swell(s, .035, s * .6, .9)[:m]; y = y * e / np.abs(y * e).max(); lead = {'': .02, 's': .1, 't': .035, 'm': .07}[onset]; out = np.zeros(m + int(R * lead))
    if onset == 's': c = band(hiss(r, int(R * .12)), 3800, 8200) * swell(.12, .04, .05); put(out, 0, c / np.abs(c).max(), .45)
    if onset == 't': c = band(hiss(r, int(R * .03)), 1800, 6000) * np.exp(-t(.03) * 160); put(out, 0, c / np.abs(c).max(), .6)
    if onset == 'm': c = tract(hiss(r, int(R * .09)), [(260, 1), (1100, .2)]) * swell(.09, .03, .03); put(out, 0, c / np.abs(c).max(), .4)
    put(out, lead - .012, y); return out
NAMES = [(o, v) for o in ('', 's', 't', 'm') for v in 'aeiou']
def name(r, i): o, v = NAMES[i]; y = syllable(r, o, v, .25, .92); return inside(inside(np.r_[y, np.zeros(R // 8)], 'skin', .3), 'hall', .13, more=1.1)
HUM = ((146.8, 155.6, 220), (130.8, 185, 196), (110, 164.8, 174.6), (123.5, 130.8, 185))
def _hum(r, i, s):
    x = t(s); y = np.zeros(len(x))
    for f0 in HUM[i % 4]:
        for v in range(4):
            glide = 1 + curve(r, s, 2.6, -.012, .012); f = f0 * glide * (1 + (v - 1.5) * .0028) * (1 + .004 * np.sin(2 * np.pi * r.uniform(4.2, 5.4) * x + r.random() * 6)); ph = 2 * np.pi * np.cumsum(f) / R + r.random() * 6; a = curve(r, s, 1.7, .4, 1)
            y += a * sum(np.sin(k * ph) * g for k, g in ((1, 1), (2, .5), (3, .16), (4, .1), (5, .05), (6, .03), (8, .03), (10, .02)))
    y = y / np.abs(y).max() + .015 * band(hiss(r, len(x)), 300, 1800); return low(y, 1900, 1)
def choir(r, i):
    s = 13.; y = _hum(dice('hum', i), i, s) * swell(s, 2.5, 3, 1.4); return inside(y, 'vault', .8, .45, more=2.5)
def choir_end(r, i):
    """what is left in the vault when they fall silent at one stroke"""
    s = 4.; y = _hum(dice('hum', i), i, s) * np.minimum(1, t(s) / .8); y[-300:] *= np.linspace(1, 0, 300); w = fftconvolve(y, room('vault'))[len(y) - 200:len(y) + int(R * 3.6)]; w[:900] *= np.linspace(0, 1, 900) ** 2; return w
def _foot(r, soft):
    y = np.zeros(int(R * .4))
    for at, g in ((0, 1), (r.uniform(.07, .12), .5)):
        n = band(hiss(r, int(R * .09)), 90, 700 if soft else 1900, 1) * np.exp(-t(.09) * (38 if soft else 62)); th = np.sin(2 * np.pi * r.uniform(58, 84) * t(.12)) * np.exp(-t(.12) * 34); put(y, at, n / np.abs(n).max(), g); put(y, at, th, .7 * g)
    return y
def _answer(y, r, name='vault'): h = fftconvolve(y, room(name)); h[:int(R * .03)] *= np.linspace(0, 1, int(R * .03)); return h
def tail_hard(r, i): return _answer(_foot(r, False), r)
def tail_soft(r, i): return low(_answer(_foot(r, True), r), 900, 1)
def tail_wet(r, i): y = drop(r, 0)[:int(R * .7)] * .5; y[:int(R * .4)] += band(hiss(r, int(R * .4)), 300, 2400) * swell(.4, .03, .35) * .3; return _answer(y, r)
# ---- the beds: everything goes round in a ring, so that the end is the beginning

class Bed:
    def __init__(self, name, s): self.r = dice('bed', name); self.s = s; self.n = int(R * s); self.f = np.fft.rfftfreq(self.n, 1 / R); self.dry = np.zeros((2, self.n)); self.wet = np.zeros((2, self.n)); self.x = np.arange(self.n) / R
    def turn(self, times, phase=None): return 2 * np.pi * (np.round(times) * self.x / self.s + (self.r.random() if phase is None else phase))
    def wave(self, period, lo=0., hi=1., power=1.):
        """swells about every so many seconds, never twice the same"""
        k = self.s / period; y = sum(a * np.sin(self.turn(max(1, k * q))) for a, q in ((1, 1), (.6, .61), (.45, 1.43))) / 2.05; return lo + (hi - lo) * np.clip(.5 + .5 * y, 0, 1) ** power
    def air(self, tilt=1., marks=(), seed=0):
        """noise with a colour: marks are (Hz, octaves wide, dB); one line for each ear"""
        shape = np.zeros(len(self.f)) if marks else 1 / np.maximum(self.f, 25) ** (tilt / 2) * (self.f > 22) / (1 + (self.f / 340) ** 2.4)      # the air of so great a hollow has no hiss
        for c, w, g in marks: shape = shape + gain(g) * np.exp(-(np.log2(np.maximum(self.f, 1) / c) / w) ** 2)
        both = np.stack([np.fft.irfft(np.fft.rfft(self.r.normal(0, 1, self.n)) * shape, self.n) for _ in range(2)]); mid = both.mean(0); both = .75 * both + .35 * mid; return both / np.sqrt((both ** 2).mean())
    def add(self, y, g, wet=0.): y = np.broadcast_to(y, (2, self.n)); self.dry += gain(g) * y; self.wet += wet * gain(g) * y
    def event(self, at, one, g, side=0., wet=1., dry=1.):
        """something small somewhere: side from -1 left to 1 right"""
        i = (int(R * at) + np.arange(len(one))) % self.n
        for ear, s in ((0, -side), (1, side)): a = np.sqrt((1 + s) / 2); np.add.at(self.dry[ear], i, one * a * gain(g) * dry); np.add.at(self.wet[ear], i, one * a * gain(g) * wet)
    def done(self, name='vault', wet=.6):
        out = []
        for ear in range(2): h = room(name, ear)[:self.n]; out.append(self.dry[ear] + wet * np.fft.irfft(np.fft.rfft(self.wet[ear]) * np.fft.rfft(np.r_[h, np.zeros(self.n - len(h))]), self.n))
        F = np.fft.rfft(np.stack(out), axis=1); F[:, self.f < 24] = 0; return np.fft.irfft(F, self.n, axis=1)
def unit(x): return x / np.abs(x).max()


def bed_gardens():
    b = Bed('gardens', 58); r = b.r; b.add(b.air(1.6) * b.wave(17, .45, 1), -4); b.add(b.air(0, [(210, .8, 0), (520, .5, -7)]) * b.wave(11, .1, 1, 1.6), -15, .5)
    b.add(np.sin(b.turn(41.2 * b.s)) * b.wave(9.5, .15, 1, 2) + .7 * np.sin(b.turn(61.9 * b.s)) * b.wave(14, 0, 1, 2), -9)
    rustle = b.air(0, [(2600, .7, 0), (5200, .5, -5)]) * b.wave(7.3, 0, 1, 5); b.add(rustle, -29, .4)                                  # roots that hang like hair
    for _ in range(90): k = r.integers(120, 420); b.event(r.uniform(0, b.s), unit(band(hiss(r, k) * np.exp(-np.arange(k) / (k / 6)), 1800, 9000)), r.uniform(-36, -24), r.uniform(-1, 1), .8)   # ash that falls
    for k in range(9): b.event(r.uniform(0, b.s), unit(low(creak_root(dice('bedroot', k), k), 700)), r.uniform(-20, -13), r.uniform(-.9, .9), .5, .6)
    return b.done('vault', .5)
def bed_ossuary():
    b = Bed('ossuary', 61); r = b.r; b.add(b.air(1.4) * b.wave(13, .3, 1), -7)
    for f, p in ((176, 9), (233, 13.7), (311, 8.1), (415, 17), (466, 12)):                                                               # wind that blows over hollow bones
        F = 0; tone = np.stack([np.fft.irfft(np.fft.rfft(r.normal(0, 1, b.n)) * np.exp(-((b.f - f) / (f * .012)) ** 2), b.n) for _ in range(2)]); b.add(tone / np.sqrt((tone ** 2).mean()) * b.wave(p, 0, 1, 3), -15 - (f - 176) / 50, .8)
    b.add(b.air(0, [(900, .9, 0)]) * b.wave(8, 0, 1, 3), -26, .3)
    for k in range(26): f0 = r.uniform(420, 1300); one = body(np.r_[1, np.zeros(R // 6)], [(f0, .04, 1), (f0 * 2.1, .025, .6), (f0 * 3.3, .015, .4)]); b.event(r.uniform(0, b.s), unit(one), r.uniform(-24, -13), r.uniform(-1, 1), 1, .5)
    for k in range(6): m = int(R * 2.2); one = band(grains(r, m, 420, swell(2.2, .5, 1.4)[:m]), 1500, 7000); b.event(r.uniform(0, b.s), unit(one), r.uniform(-30, -23), r.uniform(-1, 1), .5)   # dust that trickles
    return b.done('vault', .55)
def bed_sea():
    b = Bed('sea', 63); r = b.r; b.add(b.air(2.2) * b.wave(12, .25, 1, 1.4), -4); b.add(b.air(0, [(75, .6, 0), (140, .5, -5)]) * b.wave(15.7, .05, 1, 2), -9)
    b.add(b.air(0, [(420, .5, 0), (900, .4, -8)]) * b.wave(6.3, 0, 1, 7), -27, .7)
    for _ in range(70): f = np.exp(r.uniform(np.log(180), np.log(900))); x = t(.25); b.event(r.uniform(0, b.s), np.sin(2 * np.pi * np.cumsum(f * (1 + 1.6 * x)) / R) * np.exp(-x * r.uniform(16, 40)) * np.minimum(1, x / .004), r.uniform(-28, -17), r.uniform(-1, 1), 1)
    for k in range(3): b.event((k + r.uniform(.1, .7)) * b.s / 3, unit(low(bell(dice('bedbell', k), (0, 3, 5)[k]), 420)), -17, r.uniform(-.8, .8), .5, .5)
    return b.done('far', .6)
def bed_quarter():
    b = Bed('quarter', 59); r = b.r; b.add(b.air(1.5) * b.wave(16, .4, 1), -6); shaft = b.air(0, [(62, .07, 0), (93, .06, -3), (124, .05, -7), (187, .05, -12)]); b.add(shaft * b.wave(10.3, .1, 1, 1.6), -7)
    b.add(b.air(0, [(1150, .45, 0), (1900, .3, -6)]) * b.wave(8.8, 0, 1, 4), -28, .3)                                                    # a draught under a door
    for k in range(11): at = k * b.s / 11; w = 1.7; m = int(R * w); rate = np.linspace(22, 48, m) if k % 2 else np.linspace(44, 20, m); one = body(slips(r, rate, swell(w, .7, .8), .3, .5), [(f, .06, 1) for f in (460, 980, 1650)]); b.event(at + r.uniform(-.15, .15), unit(one), r.uniform(-23, -17), (.7, -.55)[k % 2], .7, .6)   # a lamp that swings on its chain
    for _ in range(8): one = body(np.r_[np.hanning(300), np.zeros(R)], [(r.uniform(48, 66), .3, 1), (r.uniform(90, 130), .2, .5)]); b.event(r.uniform(0, b.s), unit(one), r.uniform(-14, -8), r.uniform(-1, 1), 1, .4)            # steps of nobody, floors above
    return b.done('vault', .5)
def bed_desert():
    b = Bed('desert', 57); r = b.r; b.add(b.air(1.3) * b.wave(12, .3, 1), -8); b.add(b.air(0, [(3400, .6, 0), (6200, .4, -4)]) * b.wave(9.4, .05, 1, 3), -33)
    for f, p in ((78, 13), (81.5, 19), (104, 23), (156, 17)): b.add(np.sin(b.turn(f * b.s) + 1.5 * np.sin(b.turn(b.s / 6.1))) * b.wave(p, 0, 1, 2.4), -11 - (f > 100) * 7)                                              # dunes that hum, as real ones do
    for f in (2093, 2637, 3322, 3951, 4699, 5588): b.add(np.stack([np.sin(b.turn((f + d) * b.s)) for d in r.uniform(-.7, .7, 2)]) * b.wave(r.uniform(9, 21), 0, 1, 6), -34 - (f - 2000) / 500, .6)                      # crystals at the edge of hearing
    for _ in range(13): f = r.uniform(1500, 4200); x = t(2.4); b.event(r.uniform(0, b.s), sum(a * np.sin(2 * np.pi * f * q * x) * np.exp(-x * d) for q, a, d in ((1, 1, 2.4), (2.32, .4, 4), (4.25, .2, 8))) * np.minimum(1, x / .003), r.uniform(-36, -28), r.uniform(-1, 1), 1, .4)
    return b.done('vault', .6)
def bed_cradle():
    b = Bed('cradle', 55); r = b.r; k = 5; ph = b.turn(k, 0); breathe = np.clip(np.sin(ph), 0, 1) ** 1.3 + .75 * np.clip(-np.sin(ph + .5), 0, 1) ** 1.6; b.add(b.air(2) * b.wave(14, .5, 1), -5)
    b.add(b.air(0, [(150, .7, 0), (330, .5, -6), (760, .4, -15)]) * breathe, -9, .4); b.add(b.air(0, [(38, .3, 0), (55, .25, -4)]) * (.5 + .5 * np.sin(b.turn(b.s / 1.375)) ** 2), -7)
    for k in range(7): b.event(r.uniform(0, b.s), unit(low(creak_root(dice('sinew', k), k), 480)), r.uniform(-15, -9), r.uniform(-.8, .8), .5, .7)
    for k in range(5): b.event(r.uniform(0, b.s), unit(low(creak_bone(dice('rib', k), k), 900)), r.uniform(-20, -14), r.uniform(-.8, .8), .5, .6)
    return b.done('vault', .5)
def bed_haven():
    """under the bell: a warm chord, hardly there, and the small sounds of lamps. The only bed without a room around it"""
    b = Bed('haven', 44); r = b.r; b.add(b.air(1.6) * b.wave(15, .5, 1), -20)
    for f, g, p in ((73.4, -4, 14), (110, -3, 11), (146.8, -8, 17), (185, -14, 9), (220, -13, 13), (293.7, -20, 8)):
        for d in (-.12, .11): b.add(np.stack([np.sin(b.turn((f + d * e) * b.s)) for e in (1, -1)]) * b.wave(p, .45, 1), g - 12, .1)
    for _ in range(60): k = r.integers(60, 200); b.event(r.uniform(0, b.s), unit(band(hiss(r, k) * np.exp(-np.arange(k) / (k / 7)), 900, 6000)), r.uniform(-44, -34), r.uniform(-1, 1), .1)
    return b.done('hall', .3)
def bed_dread():
    """lies under everything and grows with the fear: tones that rub against each other, and one thin one far above"""
    b = Bed('dread', 47); r = b.r
    for f, g, p in ((48.9, 0, 9), (51.9, -1, 11), (73.4, -5, 7.9), (77.8, -6, 13), (110, -12, 15), (116.5, -12, 8.7), (164.8, -19, 12), (174.6, -20, 10)): b.add(np.stack([np.sin(b.turn((f + d) * b.s) + .8 * np.sin(b.turn(b.s / 7))) for d in r.uniform(-.25, .25, 2)]) * b.wave(p, .35, 1), g - 9, .3)
    for f, g in ((1318, -41), (1396, -42), (1975, -47)): b.add(np.stack([np.sin(b.turn((f + d) * b.s)) for d in (-.5, .6)]) * b.wave(13, .1, 1, 2), g, 1)
    b.add(b.air(0, [(300, .8, 0)]) * b.wave(6, .2, 1, 2), -29, 1); return b.done('vault', .5)


# ---- what there is: kind: (maker, how many, loudest tenth of a second in dB(A), English, Spanish)

KINDS = {
    'heart': (heart, 4, -24, 'A heart, far below', 'Un corazón, muy abajo'),
    'name': (name, 20, -25, 'Somebody almost says your name', 'Alguien casi dice tu nombre'),
    'choir.end': (choir_end, 4, -25, 'They have fallen silent', 'Se han callado'),
    # the room around a sound, and what lies under another one
    'tail.hard': (tail_hard, 5, -26, None, None), 'tail.soft': (tail_soft, 5, -28, None, None), 'tail.wet': (tail_wet, 4, -28, None, None), 'water': (bell, 6, -26, None, None), 'hum': (choir, 4, -29, None, None), 'puffs': (puffs, 6, -34, None, None),
}

# what the game has itself, lower and slower, and better than anything that is calculated. The files are named in the list and measured here, never copied: each of them is made as loud as its kind says, but no louder than it is
FOX = 'mob/fox/screech'; G = lambda name, numbers, *pitches: [(f'{name}{n}', p) for p in pitches for n in ((numbers,) if isinstance(numbers, str) else range(1, numbers + 1) if isinstance(numbers, int) else numbers)]
# nothing here is as loud as a real warning (noise.heard, still_one.near, hand): those stay above
GAME = {
    # name: (loudest tenth of a second in dB(A), [(file, pitch)...], (what of ours lies under it, dB below it) or None, English, Spanish)
    'creak.wood': (-25, G('ambient/nether/warped_forest/creak', 5, .66, .82) + G('mob/creaking/creaking_idle', (2, 4, 5), .62), None, 'Something creaks', 'Algo cruje'),
    'creak.bone': (-23, G('block/bone_block/break', 5, .55) + G('mob/skeleton/say', 3, .6) + G('mob/turtle/egg/egg_crack', (1, 2, 3), .56), ('tail.hard', -9), 'Bones settle', 'Se asientan unos huesos'),
    'creak.root': (-23, G('mob/creaking/creaking_sway', 4, .5) + G('block/mangrove_roots/step', 6, .55) + G('block/big_dripleaf/tilt_down', 3, .55) + G('mob/creaking/creaking_twitch', '', .62), ('tail.soft', -9), 'Something bends and creaks', 'Algo se dobla y cruje'),
    'crack.ice': (-33, G('block/ice/ambient', (1, 2, 3, 4, 5, 7, 8, 11, 22), .78), None, 'Ice groans, far away', 'Gime el hielo a lo lejos'),
    'stone': (-26, G('block/deepslate/break', 4, .5) + G('mob/sniffer/longdig', 2, .6) + G('dig/stone', 4, .52), ('tail.hard', -8), 'Stone shifts', 'Se mueve la piedra'),
    'chain': (-25, G('block/chain/break', 4, .62) + G('block/chain/step', 6, .6), ('tail.hard', -9), 'Chains stir', 'Se agitan unas cadenas'),
    'drop': (-38, G('block/pointed_dripstone/drip_water_cauldron', 8, .8, .64), ('tail.wet', 1), 'A drop falls', 'Cae una gota'),
    'door': (-23, G('block/iron_door/close', 4, .56) + G('random/door_close', '', .52) + G('block/chest/close', 3, .52), ('tail.hard', -4), 'A door closes, far away', 'Se cierra una puerta a lo lejos'),
    'knock': (-23, G('mob/zombie/wood', 4, .5), ('tail.hard', -7), 'Knocking inside the wall', 'Golpes dentro de la pared'), 'knock.near': (-22, G('mob/zombie/wood', 4, .56), ('tail.hard', -11), 'Knocking, nearer', 'Golpes, más cerca'),
    'scratch': (-29, G('item/brush/brushing_generic', 4, .55) + G('item/brush/brushing_gravel', 4, .5), None, 'Something scratches overhead', 'Algo araña el techo'),
    'drag': (-22, G('mob/sniffer/longdig', 2, .5, .57), None, 'Something heavy is dragged', 'Arrastran algo pesado'),
    'bell': (-24, G('block/bell/bell_use', ('01', '02'), .5, .56), ('water', -2), 'A bell under the water', 'Una campana bajo el agua'),
    # one breath out and no more: whoever really listens breathes on and on (still_one.near), and what hunts sniffs; those are warnings. The bell golem has the other bell of the game for itself
    'breath': (-27, G('random/breath', '', .54, .6, .66) + G('mob/panda/nosebreath', 3, .56, .64), None, 'Somebody breathes', 'Alguien respira'),
    'murmur': (-28, G('ambient/nether/warped_forest/help', 2, .84) + G('ambient/nether/warped_forest/here', 3, .8) + G('ambient/nether/soulsand_valley/with', (1,), .84) + G('ambient/nether/soulsand_valley/voices', (1, 2, 3, 5), .84), None, 'Whispers', 'Susurros'),
    'hand': (-17, G('mob/ravager/step', 5, .76), None, 'Something walks on its hands', 'Algo anda con las manos'),
    'scream': (-24, G(FOX, 4, .5) + G('mob/goat/scream', (1, 5, 7), .5), ('tail.hard', -5), 'Something screams, far away', 'Algo grita, muy lejos'),
    'blow': (-25, G('mob/zombie/wood', 4, .5), ('tail.hard', -12), 'A blow beside your head', 'Un golpe junto a tu cabeza'),
    'near': (-25, G('random/breath', '', .68) + G('mob/turtle/egg/egg_crack', (4, 5), .66) + G('mob/creaking/creaking_twitch', '', .72) + G('mob/panda/nosebreath', (2, 3), .68) + G('mob/creaking/creaking_sway', (2, 3), .62), None, 'Something, right beside you', 'Algo, justo a tu lado'),
    # the choir: four pieces, each with four voices of ours under it
    **{f'choir.{i}': (-24, [(f, q)], ('hum', -5), 'Voices hum', 'Tararean unas voces') for i, (f, q) in enumerate((('ambient/nether/soulsand_valley/mood1', .72), ('ambient/nether/soulsand_valley/mood3', .66), ('ambient/nether/crimson_forest/mood4', .72), ('ambient/nether/soulsand_valley/mood4', .7)))},
    # what goes with the scenes of the dark (Dread, Sights): close and small
    'eyes': (-36, G('block/hanging_roots/step', 6, .6) + G('block/leaf_litter/step', 4, .6), None, 'Something stirs', 'Algo se mueve'),
    'eyes.shut': (-34, G('block/leaf_litter/step', 6, .76) + G('block/hanging_roots/step', (1, 4, 5), .8), None, 'Something hides', 'Algo se esconde'),
    'track': (-34, G('mob/frog/step', 4, .56, .64), None, 'Bare feet', 'Unos pies descalzos'),
    'peek': (-27, G('mob/creaking/creaking_sway', (1, 4), .52) + G('mob/creaking/creaking_unfreeze', 3, .55) + G('block/mangrove_roots/step', (1, 2, 6), .5), None, 'Somebody shifts their weight', 'Alguien cambia de postura'),
    'turn': (-28, G('item/armor/equip_leather', 6, .74, .84) + G('step/cloth', 4, .8), None, 'Clothes rustle, all at once', 'Roce de ropa, todos a la vez'),
    'gutter': (-36, [('fire/fire', p) for p in (.72, .8, .88)], ('puffs', 0), 'The flame struggles', 'La llama lucha por no apagarse'),
    'gutter.out': (-38, G('block/candle/extinguish', 3, .7), None, 'Your light goes out', 'Se apaga tu luz'),
    'gutter.back': (-37, G('fire/ignite', '', .58, .66), None, 'Your light comes back', 'Vuelve tu luz'),
    'snuff': (-38, G('block/candle/extinguish', 3, .78, .9), None, 'A light is blown out', 'Soplan una luz'),
}
# the air of the Nether, half as fast, lies under the air of the lands: (file, pitch, dB below ours). It goes round by itself
AIR = {'gardens': ('ambient/nether/warped_forest/ambience', .5, -1), 'ossuary': ('ambient/nether/soulsand_valley/ambience', .5, -1), 'sea': ('ambient/underwater/underwater_ambience', .56, 1), 'quarter': ('ambient/nether/basalt_deltas/ambience', .5, -1), 'desert': ('ambient/nether/nether_wastes/ambience', .5, -1), 'cradle': ('ambient/nether/crimson_forest/ambience', .5, -1)}
# lines without a sound of their own: the sound is that of the block or of the voice
LINES = {'creak.above': ('Something creaks overhead', 'Algo cruje arriba'), 'stone.above': ('Stone shifts overhead', 'Se mueve la piedra arriba'), 'step.late': ('Your steps, a moment later', 'Tus pasos, un momento después'), 'step.more': ('One step too many', 'Un paso de más'), 'step.strange': ('Steps that are not yours', 'Pasos que no son tuyos'), 'voice': ('A voice you know, where nobody is', 'Una voz conocida, donde no hay nadie')}
# from how far away something is heard, in blocks; 16 is the custom of the game
FAR = {'creak.wood': 48, 'creak.bone': 48, 'creak.root': 48, 'crack.ice': 80, 'stone': 48, 'chain': 48, 'drop': 40, 'door': 64, 'knock': 48, 'knock.near': 32, 'scratch': 32, 'drag': 48, 'bell': 64, 'heart': 48, 'choir': 48, 'choir.end': 48, 'scream': 64, 'tail.hard': 32, 'tail.soft': 32, 'tail.wet': 32, 'eyes': 40, 'eyes.shut': 40, 'peek': 24, 'snuff': 48, 'hand': 20}
# the settings of the Echo, as the screen of the loader shows them (Mods > The Echo > Config)
SETTINGS = {
    'title': ('The Echo', 'El Eco'),
    'section.dragon.deep.local.toml': ('Settings of the Echo', 'Ajustes del Eco'), 'section.dragon.deep.local.toml.title': ('Settings of the Echo', 'Ajustes del Eco'),
    'noise': ('Noise that you make', 'Ruido que haces'), 'noise.tooltip': ('How much noise everything makes in the Echo. 0: none at all. 1: as it was meant. The world of whoever opened the game counts.', 'Cuánto ruido hace todo en el Eco. 0: ninguno. 1: lo normal. Cuenta el ajuste de quien abre el mundo.'),
    'listenersRest': ('Rest between listeners', 'Descanso entre oyentes'), 'listenersRest.tooltip': ('Seconds in which nobody comes after listeners have come.', 'Segundos en los que no viene nadie después de haber venido los oyentes.'),
    'figures': ('Figures in the fog', 'Figuras en la niebla'), 'figures.tooltip': ('Whether somebody stands at the border of the fog now and then.', 'Si de vez en cuando hay alguien quieto en el borde de la niebla.'),
    'sights': ('What the dark shows', 'Lo que enseña la oscuridad'), 'sights.tooltip': ('Eyes far off, tracks beside yours, somebody behind a trunk, a light that fails: now and then, and none of it can hurt. The world of whoever opened the game counts.', 'Ojos a lo lejos, huellas junto a las tuyas, alguien detrás de un tronco, una luz que falla: de vez en cuando, y nada de eso hace daño. Cuenta el ajuste de quien abre el mundo.'),
    'eerieness': ('Eerie sounds', 'Sonidos inquietantes'), 'eerieness.tooltip': ('Creaks, extra steps, whispers. 0: only the air of each land. 1: as it was meant. 2: for those who sleep well. Only for you.', 'Crujidos, pasos de más, susurros. 0: solo el aire de cada tierra. 1: lo normal. 2: para quien duerme bien. Solo para ti.'),
    'frights': ('Frights', 'Sustos'), 'frights.tooltip': ('Whether, once in a long while, everything falls silent and something happens right beside you. Never in a fight, at an edge or when you are hurt. Only for you.', 'Si muy de vez en cuando todo se calla y pasa algo justo a tu lado. Nunca en una pelea, en un borde ni cuando estás herido. Solo para ti.'),
}
# (maker, dB(A) over all); beds have no line of their own, as those of the game have none
BEDS = {'gardens': (bed_gardens, -43), 'ossuary': (bed_ossuary, -43), 'sea': (bed_sea, -45), 'quarter': (bed_quarter, -43), 'desert': (bed_desert, -43), 'cradle': (bed_cradle, -42), 'haven': (bed_haven, -50), 'dread': (bed_dread, -42)}


# ---- measures and files

def heard(x):
    """as the ear weighs it (curve A)"""
    n = len(x); f = np.fft.rfftfreq(n, 1 / R); q = f ** 2; a = 12194 ** 2 * q * q / ((q + 20.6 ** 2) * np.sqrt((q + 107.7 ** 2) * (q + 737.9 ** 2)) * (q + 12194 ** 2)) * 1.2589; return np.fft.irfft(np.fft.rfft(x) * a, n)
def loudest(x, win=.1):
    w = heard(np.r_[x, np.zeros(R // 10)]) ** 2; k = int(R * win); c = np.cumsum(np.r_[0, w]); return db(np.sqrt(np.maximum(0, (c[k:] - c[:-k]).max() / k)))
def trim(x, under=46):
    """without what nobody hears any more, before and after; the ends are soft"""
    e = np.sqrt(np.maximum(0, sosfiltfilt(butter(1, 40, 'low', fs=R, output='sos'), x ** 2))); on = np.flatnonzero(e > e.max() * gain(-under)); x = x[max(0, on[0] - 200):on[-1] + 1].copy(); a, z = min(120, len(x) // 8), min(int(R * .25), len(x) // 4); x[:a] *= np.linspace(0, 1, a); x[-z:] *= np.cos(np.linspace(0, np.pi / 2, z)) ** 2; return x
def firm(x, level, most=-3.):
    """brings it to a loudness; what would go over the top is bent, not cut"""
    x = x * gain(level - loudest(x)); top = gain(most); p = np.abs(x).max()
    if p > top: k = top * .7; big = np.abs(x) > k; x = np.where(big, np.sign(x) * (k + (top - k) * np.tanh((np.abs(x) - k) / (top - k))), x)
    return x
def lapped(x, pure=False):
    """a ring as a file: it goes round once and LAP seconds further, comes softly and goes softly. The game lets the next round begin LAP seconds before the last one ends, so that there is no seam at all"""
    k = int(R * LAP); y = np.concatenate([x, x[:, :k]], 1); f = np.linspace(0, 1, k) ** (1 if pure else .5);   # two equal tones add up otherwise than two winds
    y[:, :k] *= f; y[:, -k:] *= f[::-1]; return y
def write(file, x, q):
    x = np.atleast_2d(x); file.parent.mkdir(parents=True, exist_ok=True); r = dice('grain', file.name); pcm = np.clip(np.round(x.T * 32767 + (r.random(x.T.shape) - r.random(x.T.shape)) * .5), -32767, 32767).astype('<i2').tobytes()
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(R), '-ac', str(len(x)), '-i', '-', '-c:a', 'libvorbis', '-q:a', str(q), '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', str(file)], input=pcm, check=True)
def read(file):
    ch = int(subprocess.run(['ffprobe', '-v', 'error', '-show_entries', 'stream=channels', '-of', 'csv=p=0', str(file)], capture_output=True, text=True).stdout); return np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', str(file), '-f', 'f32le', '-'], capture_output=True).stdout, '<f4').reshape(-1, ch).T.astype(float)
def path(kind, i): return OUT / 'sounds/fear' / kind.replace('.', '_') / f'{i}.ogg'


def make(only=()):
    for kind, (f, many, level, *_) in KINDS.items():
        if only and kind not in only and not any(o.startswith(kind + '/') for o in only): continue
        lens = []
        for i in range(many):
            if only and kind not in only and f'{kind}/{i}' not in only: continue
            x = firm(trim(f(dice(kind, i), i), 34 if kind == 'heart' else 46), level); write(path(kind, i), x, 2 if level > -22 else 1); lens.append(f'{len(x) / R:.1f}')
        print(f'{kind:12} {" ".join(lens)} s', flush=True)
    for name, (f, level) in BEDS.items():
        if only and 'bed.' + name not in only: continue
        x = f(); a = np.sqrt((np.stack([heard(c) for c in x]) ** 2).mean()); x = x * min(gain(level - db(a)), gain(-29) / np.sqrt((x ** 2).mean()) if name != 'dread' else 9); p = np.abs(x).max(); write(OUT / f'sounds/fear/bed/{name}.ogg', lapped(x, name in ('dread', 'haven')), 1); print(f'bed.{name:9} {x.shape[1] / R:.0f} s, peak {db(p):.1f} dB', flush=True)


# ---- sounds.json and the words

def game():
    """the instruments that measure the files of the game: tools/aether_art/noises.py"""
    import importlib.util; spec = importlib.util.spec_from_file_location('noises', Path(__file__).resolve().parents[1] / 'aether_art/noises.py'); m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m); return m
def events():
    out = {}; N = game(); reach = lambda kind: {'attenuation_distance': FAR[k]} if (k := next((q for q in (kind, kind.rsplit('.', 1)[0]) if q in FAR), None)) else {}
    def one(kind, i, **more): return {'name': f'dragon_deep:{path(kind, i).relative_to(OUT / "sounds").with_suffix("")}', **reach(kind), **more}
    line = lambda kind, en: {'subtitle': f'subtitles.dragon_deep.fear.{kind}'} if en else {}
    for kind, (_, many, _, en, _) in KINDS.items():
        if kind in ('water', 'hum', 'puffs'): continue
        if kind == 'name': out |= {f'fear.name.{o or "h"}{v}': {**line(kind, en), 'sounds': [one(kind, i, preload=True)]} for i, (o, v) in enumerate(NAMES)}
        elif kind == 'choir.end': out |= {f'fear.{kind}.{i}': {**line(kind, en), 'sounds': [one(kind, i)]} for i in range(many)}
        else: out[f'fear.{kind}'] = {**line(kind, en), 'sounds': [one(kind, i) for i in range(many)]}
    for kind, (level, files, under, en, _) in GAME.items():
        loud = [N.alone(f, p, False) for f, p in files]; base = 'choir' if kind.startswith('choir.') else kind
        out[f'fear.{kind}'] = {**line(base, en), 'sounds': [{'name': f'minecraft:{f}', 'pitch': p, 'volume': round(min(1, gain(level - q)), 3), **reach(kind)} for (f, p), q in zip(files, loud)]}
        if under:
            have = min(level, float(np.mean([min(level, q) for q in loud]))); own, less = under; pick = [int(kind[-1])] if own == 'hum' else range(KINDS[own][1]); out[f'fear.under.{kind}'] = {'sounds': [one(own, i) | reach(kind) | {'volume': round(min(1, gain(have + less - KINDS[own][2])), 3)} for i in pick]}
    for n in BEDS: out[f'fear.bed.{n}'] = {'sounds': [{'name': f'dragon_deep:fear/bed/{n}', 'stream': True}]}
    for n, (f, p, less) in AIR.items(): out[f'fear.bed.under.{n}'] = {'sounds': [{'name': f'minecraft:{f}', 'pitch': p, 'stream': True, 'volume': round(min(1, gain(BEDS[n][1] + less - N.alone(f, p, True))), 3)}]}
    return out
def texts(): return {f'subtitles.dragon_deep.fear.{k}': v for k, v in ({k: v[3:5] for k, v in KINDS.items() if v[3]} | {('choir' if k.startswith('choir.') else k): v[3:5] for k, v in GAME.items()} | LINES).items()} | {f'dragon_deep.configuration.{k}': v for k, v in SETTINGS.items()}
def wire():
    """puts the sounds of this file into sounds.json and leaves the others as they are; sounds.py calls it at its end"""
    f = OUT / 'sounds.json'; f.write_text(json.dumps({k: v for k, v in json.loads(f.read_text()).items() if not k.startswith('fear.')} | events(), indent=1) + '\n')


if __name__ == '__main__':
    if sys.argv[1:2] == ['json']: wire()
    elif sys.argv[1:2] == ['check']: import fear_check; fear_check.main()
    elif sys.argv[1:2] == ['picture']: import fear_check; fear_check.picture(sys.argv[2], sys.argv[3:])
    else: make(sys.argv[1:]); wire()
