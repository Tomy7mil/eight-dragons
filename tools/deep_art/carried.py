"""Pictures of the things that are carried, 32 pixels: called by blocks.py"""
from blocks import *
import blocks as B
# what is carried is seen in the light of the inventory
GLOW = ramp('083048 0c6078 20a8b0 6ff0e0 e8fff8'); GOLD = ramp('3a2410 6c4818 a87a28 dcb04c f8dc84 fffbd8'); AMBER = ramp('5c2c08 945010 d08420 f8b848 ffe08c fffbe0'); ROSE = ramp('3a1c34 6a3c5c 9c6c8c c8a4b8 ece0e8'); LEAF = ramp('1c2a34 3c505c 6c8890 a4bcbc d4e4e0 f4fcf8')


def outline(a, dark=0.24):
    on = a[..., 3] > 0; ring = nd.binary_dilation(on) & ~on; w = np.stack([nd.maximum_filter(np.where(on, a[..., c], 0), 3) for c in range(3)], -1); a[ring, :3] = w[ring] * dark + (4, 6, 14); a[ring, 3] = 255; return a


def heart():
    y, x = np.mgrid[0:N, 0:N]; cx, cy = (x - 15.5) / 11.5, (17 - y) / 11.0; f = (cx ** 2 + cy ** 2 - 0.62) ** 3 - cx ** 2 * cy ** 3 * 1.5; on = f < 0; fr = []; col = ramp('020c14 06222e 0a3c4c 126474 2a9ca0'); v = nd.gaussian_filter(rng(401).random((N, N)), 1.4); v = (v - v.mean()) / v.std()
    for k in range(8):
        a = np.zeros((N, N, 4)); beat = max(0, math.sin(k * math.tau / 8)) ** 2 + 0.5 * max(0, math.sin(k * math.tau / 8 - 1.2)) ** 2; a[on] = shade(0.42 + 0.14 * v - 0.18 * np.hypot(cx + 0.3, cy - 0.4), col, 14)[on]; ln = on & (np.abs(v) < 0.16 + 0.1 * beat); a[ln] = shade(np.full((N, N), 0.55 + 0.4 * beat), GLOW)[ln]
        B.blade(a, 12, 8, 9, 2, 2.0, 1.2, col, t0=0.6, t1=0.9); B.blade(a, 17, 8, 18, 1, 2.2, 1.3, col, t0=0.6, t1=0.9); B.blade(a, 21, 9, 25, 4, 1.7, 0.9, col, t0=0.6, t1=0.9); fr.append(outline(a))
    save(None, 'item/warden_heart', fr, 3)


def main():
    heart()
    a = np.zeros((N, N, 4)); B.blade(a, 8, 5, 14, 12, 1.0, 1.0, ramp('3a4a6a 7a92b4 c8dcf0')); y, x = np.mgrid[0:N, 0:N]    # a small bell on a ribbon
    w = np.where(y < 12, 0, np.where(y < 15, 4, 4 + ((y - 14) / 10) ** 2 * 5)); on = (y >= 12) & (y <= 25) & (np.abs(x - 17) <= w); a[on] = shade(0.55 - 0.045 * (x - 14) + 0.2 * (y == 24), GOLD, 12)[on]; disc(a, 17, 27, 2.2, 2, GLOW, 0.8); disc(a, 17, 10.5, 2.4, 2, GOLD, 0.7); save(outline(a), 'item/return_chime')
    a = np.zeros((N, N, 4)); B.blade(a, 8, 27, 24, 4, 4.4, 0.6, GLOW, t0=0.15, t1=0.95); B.blade(a, 14, 27, 26, 14, 2.6, 0.4, GLOW, t0=0.1, t1=0.7); B.blade(a, 7, 25, 7, 13, 2.2, 0.4, GLOW, t0=0.2, t1=0.8); save(outline(a), 'item/resonant_shard')
    a = np.zeros((N, N, 4)); d = np.hypot(x - 15.5, y - 16); q = (d < 11) & (np.abs(((np.arctan2(y - 16, x - 15.5) * 3 + d * 0.9) % 2) - 1) < 0.75); a[d < 11.5] = shade(0.45 + 0.08 * soft(411, 1), LEAF, 10)[d < 11.5]; a[q] = shade(0.72 - d / 40, LEAF, 10)[q]; B.blade(a, 22, 22, 30, 29, 0.7, 0.5, LEAF, t0=0.8, t1=0.9); save(outline(a), 'item/hush_silk')
    a = np.zeros((N, N, 4)); disc(a, 10.5, 24, 5.2, 4.2, AMBER, 0.75, 0.4); B.blade(a, 15, 24, 15, 5, 1.0, 1.0, AMBER, t0=0.6, t1=0.95); B.blade(a, 15, 5, 24, 12, 1.8, 0.5, AMBER, t0=0.95, t1=0.6); [a.__setitem__((yy, xx), (*hexc('ffffff'), 255)) for yy, xx in ((21, 9), (22, 8), (9, 15), (13, 15))]; save(outline(a, 0.34), 'item/pure_note')
    a = np.zeros((N, N, 4)); m = ramp('2c3848 5a6e84 94aabc d0e0e8 ffffff')
    for k in (0, 1): B.blade(a, 15 + k * 5 + 2, 14 - k * 1, 22 + k * 5, 3 + k * 4, 1.3, 1.2, m, t0=0.5, t1=0.95)
    B.blade(a, 14, 17, 22, 14, 1.6, 1.6, m, t0=0.5, t1=0.7); B.blade(a, 6, 28, 17, 15, 1.7, 1.5, m, t0=0.25, t1=0.6); disc(a, 6, 28, 2.6, 2.6, GOLD, 0.7); save(outline(a), 'item/tuning_fork')
    a = np.zeros((N, N, 4)); disc(a, 16, 19, 9, 9.6, AMBER, 0.62, 0.4); disc(a, 13, 15.5, 2.4, 2.8, ramp('ffe08c fffbe0 ffffff'), 0.8); B.blade(a, 16, 10, 18, 4, 1.2, 0.8, MOSS, t0=0.4, t1=0.7); B.blade(a, 17, 7, 25, 5, 2.0, 0.4, MOSS, t0=0.5, t1=0.9); [disc(a, cx, cy, 1.3, 1.2, TEAL, 0.8) for cx, cy in ((20, 22), (15, 25), (22, 17))]; save(outline(a), 'item/lamp_fruit')
    # a disc of crystal with a groove that never ends
    a = np.zeros((N, N, 4)); d = np.hypot((x - 15.5) / 13, (y - 17) / 10.5); on = d < 1; c = ramp('08202c 0e4654 1a8088 54d4c8 c8fff0'); a[on] = shade(0.36 + 0.16 * np.sin(d * 34) + 0.28 * np.exp(-((np.arctan2(y - 17, x - 15.5) + 2.2) / 0.35) ** 2) + 0.22 * np.exp(-((np.arctan2(y - 17, x - 15.5) - 0.9) / 0.3) ** 2), c, 12)[on]
    q = d < 0.36; a[q] = shade(0.7 - 0.3 * (y - 15) / 6, ROSE, 10)[q]; q = d < 0.1; a[q] = (14, 18, 34, 255); save(outline(a), 'item/disc_echo')
