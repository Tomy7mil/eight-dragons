"""What the guards of every faith carry, all with the same strength: sword, spear and halberd (and an axe for the sturdy folk), and the lute of the taverns.
python3 faith_arms.py <folder for the previews>"""
from faith_gear import *
from gear import spear

A, I = ASSETS, 'dragon_realms:'
flat = lambda n: {'type': 'minecraft:model', 'model': f'{I}item/{n}'}
def w(path, data): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(data, indent=2) + '\n')

BLACK = ramp('0c0a0e 1c181e 322c34 4e4650 726872 a09498 d4c8c4'); BRASS = ramp('2a1a0c 5a3a18 8c6226 b88a3a dcb45c f4dc94'); ASHWOOD = wood(ramp('2a1c10 4a3420 6e5030 947044 b8925e')); DARKWOOD = wood(ramp('0e0a0c 1e161a 34262a 4c3a3c 685254'))
LOOKS = {
    # blade, fittings, shaft, cloth, grip
    'holy': (metal(STEEL, 0.62, hammered=0.05), metal(GILT, 0.5), wood(ramp('2a1610 4c2c1c 74482c 9c6a40 c49460')), cloth(CRIMSON, 0.5, trim=GILT), wood(LEATHER)),
    'black': (metal(BLACK, 0.62, hammered=0.06), rust, DARKWOOD, cloth(ramp('0c0608 1e0c10 3a1218 5c1a20 80282c a84840'), 0.5), wood(NIGHT)),
    'old': (metal(BRASS, 0.6, hammered=0.08), wood(MOSS), ASHWOOD, cloth(MOSS, 0.5), wood(OLDWOOD)),
}


def axe(r, at, s, blade, trim, shaft, two=False):
    x, y, z = at; r.bone('weapon', 'root', at); q = lambda m, c0, sz: r.box('weapon', m, (x + c0[0] * s, y + c0[1] * s, z + c0[2] * s), tuple(v * s for v in sz))
    q(shaft, (-0.8, -0.8, -20), (1.6, 1.6, 27)); q(trim, (-1.1, -1.1, 5.5), (2.2, 2.2, 2.2)); q(trim, (-1.2, -1.6, -20.6), (2.4, 3.2, 6))
    for sd in (1, -1) if two else (1,):
        for h0, h, l in ((1.4, 2.2, 5), (3.6, 2, 7.4), (5.6, 1.4, 9.6), (6.8, 0.8, 11)): q(blade, (-0.6 + 0.08 * h0, h0 if sd > 0 else -h0 - h, -17.6 - l / 2), (1.2 - 0.16 * h0, h, l))
    if not two: q(blade, (-0.7, -4.4, -19), (1.4, 3, 2.6))


ARMS = {}
for faith, (blade, trim, shaft, rag, grip) in LOOKS.items():
    def sword(n=f'held_{faith}_guard_sword', a=(blade, trim, grip), f=faith):
        r = hand(n); longsword(r, 'root', (0, 0, 2), 0.7, L=27 if f != 'black' else 28, w=3.6 if f != 'old' else 4.2, guard=9 if f != 'old' else 6.4, blade=a[0], hilt=a[1], grip=a[2]); return r
    def lance(n=f'held_{faith}_guard_spear', a=(blade, trim, shaft, rag)):
        r = hand(n); spear(r, 'root', (0, 0, 4), 0.78, L=54, tip=a[0], shaft=a[2], tassel=a[3]); return r
    def pole(n=f'held_{faith}_guard_halberd', a=(blade, trim, shaft, rag)):
        r = hand(n); halberd(r, 'root', (0, 0, 6), 0.72, L=58, blade=a[0], shaft=a[2], trim=a[1]); r.box('weapon', a[3], (-0.25, -6.4, 6 - 28 * 0.72), (0.5, 5.4, 3.4)); return r
    def chop(n=f'held_{faith}_guard_axe', a=(blade, trim, shaft), f=faith):
        r = hand(n); axe(r, (0, 0, 3), 0.78, *a, two=f == 'black'); return r
    ARMS |= {f'{faith}_guard_sword': (sword, 'sword'), f'{faith}_guard_spear': (lance, 'pole'), f'{faith}_guard_halberd': (pole, 'pole'), f'{faith}_guard_axe': (chop, 'sword')}


def lute():
    """its body where the right hand strums, the neck ahead"""
    r = hand('held_lute'); top = wood(ramp('5a3a18 8c6230 b88a4c dcb878 f0d8a4')); back = wood(ramp('3a1c10 5e301a 844a28 a86a3c')); dark = wood(ramp('140c0a 2a1a14 40281c 584030')); string = plain('f0e4c8')
    # flat to the front (its face looks up along y), round behind
    for x0, wd, z0, l in ((-3, 6, -4.6, 9), (-4.2, 8.4, -3.2, 6.6), (-2, 4, -6.6, 12)):
        r.box('root', top, (x0, 0.9, z0), (wd, 0.7, l)); r.box('root', back, (x0 + 0.3, -0.6, z0 + 0.3), (wd - 0.6, 1.5, l - 0.6))
    r.box('root', back, (-2.6, -1.9, -3), (5.2, 1.4, 5.6)); r.box('root', dark, (-1.3, 1.5, -2.2), (2.6, 0.25, 2.6)); r.box('root', dark, (-1.9, 1.5, 2.6), (3.8, 0.6, 0.8))
    r.box('root', dark, (-0.8, 0.9, -17), (1.6, 0.9, 11)); r.tilt('root', dark, (0, 1, -17), (34, 0, 0), (-1, -0.5, -4.4), (2, 0.9, 4.6))
    for i in range(3): r.box('root', top, (-1.9, -0.6 - i * 0.7, -18.4 - i), (3.8, 0.5, 0.5))
    for x in (-0.55, 0, 0.55): r.box('root', string, (x - 0.08, 1.85, -17), (0.16, 0.12, 20))
    return r


ARMS['lute'] = (lute, 'lute')


def main(out):
    items.D = ASSETS / 'textures/item'
    for n, (make, grip_) in ARMS.items():
        r = make(); r.save(); r.sheet(f'{out}/arm_{n}.png', views=((35, -8), (90, 0)), size=(300, 380)); print(n, r.tex, len(r.boxes))
        items.save(n, items.portrait(make(), 90 if n != 'lute' else 0, 0 if n != 'lute' else -88, 45))
        held = {'type': 'minecraft:special', 'base': f'{I}item/{"faith_" + grip_ if grip_ != "lute" else "grip_lute"}', 'model': {'type': f'{I}held', 'rig': f'held_{n}'}}
        w(A / f'models/item/{n}.json', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'{I}item/{n}'}})
        w(A / f'items/{n}.json', {'model': {'type': 'minecraft:select', 'property': 'minecraft:display_context', 'cases': [{'when': ['thirdperson_righthand', 'thirdperson_lefthand', 'firstperson_righthand', 'firstperson_lefthand'], 'model': held}], 'fallback': flat(n)}})
    t = {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.86, 0.86, 0.86]}
    w(A / 'models/item/grip_lute.json', {'textures': {'particle': 'minecraft:item/stick'}, 'display': {f'{p}_{h}': t for p in ('thirdperson', 'firstperson') for h in ('righthand', 'lefthand')}})


if __name__ == '__main__': main(sys.argv[1])
