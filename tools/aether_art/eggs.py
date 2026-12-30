"""Spawn eggs as the game draws them: an egg that has the face and the colours of the creature, and what stands out from its head stands out from the egg. They are painted from the bodies themselves, seen from the front
and brought down to sixteen by sixteen: python3 eggs.py [show <picture>]. The creatures of our other mods get theirs here too, out of the bodies that are kept in their files."""
import json, sys
from pathlib import Path
import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parents[2] / 'aether/src/main/resources/assets/dragon_aether/textures/item'
WIDE = [0, 4, 6, 8, 8, 10, 10, 12, 12, 12, 12, 12, 10, 8, 0, 0]   # of each row
BACK = (74, 82, 96); K = 30


def shape():
    m = np.zeros((16, 16), bool)
    for y, w in enumerate(WIDE): m[y + 1 if y < 15 else y, 8 - w // 2:8 + w // 2] = w > 0
    return m


EGG = shape()


def only(r, *roots, but=()):
    """leaves of a body what hangs from some bones, and nothing of others"""
    def under(b, names):
        while b is not None:
            if b in names: return True
            b = r.bones[b]['parent']
        return False
    r.settle(); r.paint(); r.boxes = [b for b in r.boxes if (not roots or under(b['bone'], roots)) and not under(b['bone'], but)]; return r


def seen(r, center, width, yaw=0, pitch=0, pose=None, at=(8, 9.2)):
    """the creature from the front, a colour for every one of the 256 places and how much of it is covered. width: how many units of the model go from one side of the egg to the other"""
    if not hasattr(r, 'img'): r.settle(); r.paint()
    zoom = 12 * K / width; center = (center[0] + (8 - at[0]) * width / 12, center[1] + (at[1] - 8) * width / 12, center[2]); im = np.asarray(r.render(yaw, pitch, (16 * K, 16 * K), pose, zoom, center).convert('RGB')).astype(float); on = (np.abs(im - BACK).sum(-1) > 3)
    c = np.zeros((16, 16, 3)); much = np.zeros((16, 16))
    for y in range(16):
        for x in range(16):
            q, o = im[y * K:y * K + K, x * K:x * K + K].reshape(-1, 3), on[y * K:y * K + K, x * K:x * K + K].ravel(); much[y, x] = o.mean()
            if o.any():
                # the colour that covers most of the place, not a mixture of all
                p = q[o]; keys, n = np.unique((p // 24).astype(int), axis=0, return_counts=True); k = keys[n.argmax()]; c[y, x] = p[((p // 24).astype(int) == k).all(1)].mean(0)
    return c, much


def egg(r, center, width, base=None, out=0.45, gain=1.0, **view):
    """base: the colour of the egg where the creature leaves it bare; out: how much of a place has to be covered to stand out"""
    c, much = seen(r, center, width, **view); c = 255 * (c / 255) ** (1 / gain); y, x = np.mgrid[0:16, 0:16] + 0.5; bare = np.array(base, float) if base is not None else np.median(c[EGG & (much > 0.6)], 0); a = np.zeros((16, 16, 4))
    # light from above on the left, as on all eggs
    n = np.stack([(x - 8) / 6.4, (y - 8.6) / 7.6], -1); z = np.sqrt(np.clip(1 - (n ** 2).sum(-1), 0, 1)); light = np.clip(0.62 + 0.62 * (-0.45 * n[..., 0] - 0.6 * n[..., 1] + 0.66 * z), 0.5, 1.35); light = np.round(light * 8) / 8
    edge = EGG & ~(np.roll(EGG, 1, 0) & np.roll(EGG, -1, 0) & np.roll(EGG, 1, 1) & np.roll(EGG, -1, 1)); col = np.where((much > 0.5)[..., None], c, bare)
    a[..., :3] = np.where(EGG[..., None], np.clip(col * light[..., None] * np.where(edge, 0.62, 1.12)[..., None], 0, 255), c); a[..., 3] = np.where(EGG | (much > out), 255, 0)
    # what stands out has a darker side as well, and nothing hangs in the air
    lone = (a[..., 3] > 0) & ~EGG; near = np.zeros_like(lone); near[1:] |= a[:-1, :, 3] > 0; near[:-1] |= a[1:, :, 3] > 0; near[:, 1:] |= a[:, :-1, 3] > 0; near[:, :-1] |= a[:, 1:, 3] > 0; a[lone & ~near] = 0
    return a


def kept(folder, name):
    """a body out of the files of a mod, as it is in the game"""
    sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'olympus_art')); from rig import Rig
    q = json.loads((folder / f'rigs/{name}.json').read_text()); r = Rig.__new__(Rig); r.name = name; r.tex = tuple(q['tex']); r.boxes = []; r.bones = {}; r.anims = {}
    for b in q['bones']:
        base = r.bones[b['p']]['p'] if 'p' in b else (0, 24, 0); p = (base[0] + b['o'][0], base[1] - b['o'][1], base[2] + b['o'][2]); r.bones[b['n']] = dict(parent=b.get('p'), p=p, r=tuple(b.get('r', (0, 0, 0))))
        for u, v, x, y, z, w, h, d, gx, gy, gz in b.get('c', []): r.boxes.append(dict(bone=b['n'], lo=(x + p[0], p[1] - y - h, z + p[2]), size=(w, h, d), g=(gx, gy, gz), uv=(u, v)))
    r.img = np.asarray(Image.open(folder / f'textures/entity/{name}.png').convert('RGBA')).astype(float); f = folder / f'textures/entity/{name}_glow.png'; r.glow = np.asarray(Image.open(f).convert('RGBA')).astype(float) if f.exists() else np.zeros_like(r.img); r.settle = r.paint = lambda: None
    # skins that are finer than one point a unit
    k = r.img.shape[1] // r.tex[0]; plain = r._regions; r._regions = lambda b: {s: tuple(int(q * k) for q in reg) for s, reg in plain(b).items()}; return r


def face(r, *roots, wide=1.25, up=0.0, but=(), more=(), **k):
    """the head from the front, whatever its size: found by its own boxes, not by what grows out of it"""
    roots = roots or tuple(b for b in ('head', 'skull', 'chief_head') if b in r.bones)[:1] or ('body',); m = r._matrices({}); pts = []
    for b in r.boxes:
        if b['bone'] not in roots: continue
        p = r.bones[b['bone']]['p']; lo = np.array(b['lo']) - p; hi = lo + b['size']; pts += [(m[b['bone']] @ np.array([x, -y, z, 1]))[:3] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])]
    pts = np.array(pts); lo, hi = np.percentile(pts, 8, 0), np.percentile(pts, 92, 0); w = max(hi[0] - lo[0], (hi[1] - lo[1]) * 12 / 14); c = (lo + hi) / 2
    return egg(only(r, *roots, *more, but=but), (c[0], -c[1] + 24 * 0 + up * w, c[2]), w * wide, **k)


def save(a, path): path.parent.mkdir(parents=True, exist_ok=True); Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGBA').save(path, optimize=True)


def all_():
    import beings as b, sun
    head = lambda n, center, width, *roots, but=(), **k: (n, lambda: egg(only(b.ALL[n](), *(roots or ('head',)), but=but), center, width, **k))
    return dict([head('cowling', (0, 28.4, 0), 10.5, gain=1.7), head('cowling_brute', (0, 28.4, 0), 10.5, gain=1.7), head('zombified_cowling', (0, 28.4, 0), 10.5, gain=1.35), head('aurochs', (0, 17.4, -20), 17, 'head', gain=1.6), head('zombified_aurochs', (0, 17.4, -20), 17, 'head', gain=1.25), head('ice_blaze', (0, 25.2, 0), 9.4), head('hoar_skeleton', (0, 28.6, 0), 10), head('ice_slime', (0, 4, 0), 9.5, 'cube0', 'cube1', 'cube2', 'cube3', 'cube4', 'cube5', 'cube6', 'cube7'),
                 head('snowstrider', (0, 22.5, 0), 17, 'body', but=('left_bottom_bristle', 'right_bottom_bristle'), gain=1.25), head('skyray', (0, 6.5, 0), 16, 'body', but=('calm', 'tail0'), gain=1.15), ('solstice', lambda: egg(only(sun.solstice(), 'head', 'dial'), (0, 82, 0), 17, gain=1.1))])


ROOT = Path(__file__).resolve().parents[2]
# mod -> (its files, those who are framed by themselves, those who need help)
OTHERS = {'dungeons': ('dragon_dungeons', 'abyssal_guard bone_guard forge_imp frost_knight gargoyle ghoul ice_wraith living_armor mimic necromancer rogue_mage root_shaman royal_mummy scorpion slag_golem thornling void_stalker watcher', {'mimic': (('box', 'lid'), {}), 'root_shaman': (('mask',), dict(wide=1.1, more=('head',)))}),
          'deep': ('dragon_deep', 'bell_golem bell_snail bone_gnawer chorister crystal_urchin hondura lamp_moth lantern_stag listener sigh still_one', {'bell_golem': (('face',), dict(more=('head',))), 'bone_gnawer': ((), dict(wide=1.6)), 'hondura': ((), dict(wide=1.45))}),
          'olympus': ('olympus_wrath', 'achilles arachne ares automaton cerberus chimera einheri empusa garm hades harpy hel_draugr hoplite hydra kronos loki medusa minotaur nemean_lion odin odin_wolf poseidon satyr scylla shade spiderling talos thor typhon zeus', {'hydra': ((), dict(pitch=28, wide=1.4))}),
          'realms': ('dragon_realms', 'crusader grand_master hell_knight herald imp warden', {'grand_master': ((), dict(wide=1.3, out=1.1)), 'warden': ((), dict(wide=1.3, out=1.1))})}


def others(mod):
    ns, names, help_ = OTHERS[mod]; folder = ROOT / f'{mod}/src/main/resources/assets/{ns}'
    return {n: (folder / f'textures/item/{n}_spawn_egg.png', lambda n=n: face(kept(folder, n), *help_.get(n, ((), {}))[0], **help_.get(n, ((), {}))[1])) for n in names.split()}


def sheet(done, path, w=6, s=160):
    out = Image.new('RGB', (w * (s + 10), ((len(done) + w - 1) // w) * (s + 10)), BACK)
    for i, (n, a) in enumerate(done): im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGBA').resize((s, s), 0); out.paste(im, (i % w * (s + 10) + 5, i // w * (s + 10) + 5), im)
    out.save(path)


if __name__ == '__main__':
    what = sys.argv[1:]
    if what[:1] == ['show']: sheet([(n, f()) for n, f in all_().items()], what[1])
    elif what[:1] == ['others']:
        for mod in what[2:] or OTHERS:
            done = [(n, p, f()) for n, (p, f) in others(mod).items()]
            if what[1] == 'write': [save(a, p) for _, p, a in done]
            else: sheet([(n, a) for n, _, a in done], what[1].replace('%', mod), 10, 96)
    else: [save(f(), OUT / f'{n}_spawn_egg.png') for n, f in all_().items()]
