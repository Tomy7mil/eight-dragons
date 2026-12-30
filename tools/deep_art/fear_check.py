"""Nobody can listen here, so the sounds of fear.py are measured and drawn: called by python3 fear.py check | picture <file.png> <kinds>"""
import sys
import numpy as np
from PIL import Image, ImageDraw
from fear import *  # noqa


def spectrum(x, wide=640, tall=170, lo=30, hi=16000):
    """time to the right, pitch upwards in octaves, 70 dB from black to white"""
    n = 4096; hop = max(1, (len(x) + n) // wide); x = np.r_[np.zeros(n // 2), x, np.zeros(n)]; w = np.hanning(n); rows = np.geomspace(lo, hi, tall + 1); f = np.fft.rfftfreq(n, 1 / R); out = np.zeros((tall, wide)); cut = [np.arange(max(1, int(rows[i] / R * n)), max(int(rows[i] / R * n) + 2, int(rows[i + 1] / R * n) + 1)) for i in range(tall)]
    for c in range(wide):
        s = x[c * hop:c * hop + n]
        if len(s) < n: break
        p = np.abs(np.fft.rfft(s * w)) ** 2; out[:, c] = [p[k].max() for k in cut]
    d = 10 * np.log10(out + 1e-12); d = np.clip((d - d.max() + 70) / 70, 0, 1)[::-1]; return d


def picture(file, kinds):
    rows = []
    for kind in kinds:
        k, _, i = kind.partition('/'); files = [OUT / f'sounds/fear/bed/{k[4:]}.ogg'] if k.startswith('bed.') else [path(k, int(i))] if i else sorted(path(k, 0).parent.glob('*.ogg'))[:4]
        for g in files: x = read(g); rows.append((f'{k} {g.stem}  {x.shape[1] / R:.1f} s', x.mean(0)))
    W, H = 640, 170; cols = 2; im = Image.new('RGB', (cols * (W + 8), (len(rows) + 1) // cols * (H + 60)), (16, 18, 24)); d = ImageDraw.Draw(im)
    for q, (text, x) in enumerate(rows):
        ox, oy = q % cols * (W + 8), q // cols * (H + 60); s = spectrum(x); c = np.stack([np.clip(s * 1.7 - .55, 0, 1), np.clip(s * 1.3 - .1, 0, 1) * .85, np.clip(np.sin(s * 2.4), 0, 1) * .8], -1); im.paste(Image.fromarray((c * 255).astype('uint8')), (ox, oy + 14)); d.text((ox + 4, oy + 1), text, fill=(230, 230, 220))
        for hz in (100, 1000, 10000): y = oy + 14 + H - int(H * np.log(hz / 30) / np.log(16000 / 30)); d.line((ox, y, ox + 6, y), fill=(255, 255, 255)); d.text((ox + 8, y - 5), str(hz), fill=(200, 200, 200))
        k = max(1, len(x) // W); a = np.abs(x[:k * W]).reshape(-1, k).max(1); a = a / a.max() * 18; [d.line((ox + i, oy + 14 + H + 20 - v, ox + i, oy + 14 + H + 20 + v), fill=(120, 200, 200)) for i, v in enumerate(a[:W])]
    im.save(file); print(file, im.size)


def apart(a, b):
    """how far two variants are from each other: the mean difference in dB of their spectra in time, where one of them is loud"""
    m = max(len(a), len(b)); p, q = (np.r_[x, np.zeros(m - len(x))] for x in (a, b)); p, q = (spectrum(x / np.abs(x).max(), 60, 18) * 70 for x in (p, q)); on = np.maximum(p, q) > 35; return float(np.abs(p - q)[on].mean())


def main():
    bad = []; total = 0
    print(f'{"":14}{"n":>3} {"seconds":>12} {"peak dB":>14} {"dB(A) 0.1 s":>14} {"tail -40 dB s":>14} {"middle Hz":>12} {"apart dB":>9} {"KB":>5}')
    for kind, (_, many, level, *_) in KINDS.items():
        xs = [read(path(kind, i))[0] for i in range(many)]; kb = sum(path(kind, i).stat().st_size for i in range(many)) // 1024; total += kb
        peaks = [db(np.abs(x).max()) for x in xs]; louds = [loudest(x) for x in xs]; tails = []; mids = []
        for x in xs:
            w = int(R * .05); e = db(np.sqrt((x[:len(x) // w * w].reshape(-1, w) ** 2).mean(1))); top = int(e.argmax()); after = np.flatnonzero(e > e.max() - 40)[-1]; tails.append((after - top) * .05); p = np.abs(np.fft.rfft(heard(x))) ** 2; mids.append(np.interp(.5, np.cumsum(p) / p.sum(), np.fft.rfftfreq(len(x), 1 / R)))
            if db(np.abs(x).max()) > -1: bad.append(f'{kind}: peak {db(np.abs(x).max()):.1f}')
            if abs(x[0]) > .004 or abs(x[-1]) > .004: bad.append(f'{kind}: begins or ends with a click')
        same = min((apart(xs[i], xs[j]) for i in range(many) for j in range(i)), default=0)
        if same < (2 if kind == 'name' else 3) and kind not in ('heart', 'hand', 'tail.hard', 'tail.soft'): bad.append(f'{kind}: two variants are nearly the same ({same:.1f} dB)')
        r = lambda v, k=1: f'{min(v):.{k}f}..{max(v):.{k}f}'; print(f'{kind:14}{many:3} {r([len(x) / R for x in xs]):>12} {r(peaks):>14} {r(louds):>14} {r(tails):>14} {r(mids, 0):>12} {same:9.1f} {kb:5}')
    import json; N = game(); listed = json.loads((OUT / 'sounds.json').read_text())
    for kind, (level, files, *_) in GAME.items():
        xs = [N.played(f, p) for f, p in files]; v = [q['volume'] for q in listed[f'fear.{kind}']['sounds']]; louds = [N.alone(f, p, False) + db(q) for (f, p), q in zip(files, v)]; r = lambda v, k=1: f'{min(v):.{k}f}..{max(v):.{k}f}'
        under = listed.get(f'fear.under.{kind}'); print(f'{kind:14}{len(files):3} {r([N.seconds(x) / 1 for x in xs]):>12} {"":14} {r(louds):>14} {"":14} {r([N.tone(x)[1] for x in xs], 0):>12} {"the game":>9}{" + ours" if under else ""}')
        if max(louds) > level + .6: bad.append(f'{kind}: louder than {level}')
        if np.mean(louds) < level - 6: bad.append(f'{kind}: {np.mean(louds):.0f} dB(A) instead of {level}')
    for name in BEDS:
        f = OUT / f'sounds/fear/bed/{name}.ogg'; x = read(f); kb = f.stat().st_size // 1024; total += kb; n = x.shape[1]; ring_ = np.concatenate([x[:, -R // 2:], x[:, :R // 2]], 1)
        # where one round goes over into the next, also when that comes a little late: is it louder or quieter there than elsewhere, and are the ends silent
        k = int(R * LAP); w = R // 4; e = db(np.sqrt((x[:, :n // w * w].reshape(2, -1, w) ** 2).mean((0, 2)))); off = []
        for late in (0, .05, .13): j = int(R * late); y = x[:, n - k:].copy(); y[:, j:] += x[:, :k - j]; q = db(np.sqrt((y ** 2).mean())); off.append(q - db(np.sqrt((np.concatenate([x[:, k:2 * k], x[:, n - 2 * k:n - k]], 1) ** 2).mean())))
        ends = max(np.abs(x[:, :20]).max(), np.abs(x[:, -20:]).max()); a = np.sqrt((np.stack([heard(c) for c in x[:, k:n - k]]) ** 2).mean()); both = np.corrcoef(x)[0, 1]; inner = e[LAP * 4:-LAP * 4]
        print(f'bed.{name:10} {n / R:6.2f} s  peak {db(np.abs(x).max()):5.1f}  rms {db(np.sqrt((x ** 2).mean())):5.1f}  dB(A) {db(a):5.1f}  quarter seconds {inner.min():.0f}..{inner.max():.0f}  going over {" ".join(f"{o:+.1f}" for o in off)} dB  ends {ends:.4f}  ears alike {both:.2f}  {kb} KB')
        if ends > .003 or max(np.abs(off)) > 5: bad.append(f'bed.{name}: one hears where it begins again')
    print('all together', total, 'KB'); print('\n'.join(bad) or 'nothing bad'); return bad
