"""Writes everything of the arsenal that is not code: pictures, models, recipes, tags and names. python3 data.py [no pictures]"""
import json, shutil
from kit import *
import suits, shields, icons, hides, badges, metals, recipe_book
from concurrent.futures import ProcessPoolExecutor
import items as pics
from shield_grip import grips
R = ROOT / 'arsenal/src/main/resources'; D = DATA / ID; M = 'minecraft:'; G = 'dragon_grimoires:'; I = 'iceandfire:'; d = lambda n: f'{ID}:{n}'
PIECES = ('helmet', 'chestplate', 'leggings', 'boots'); ROBES = ('hat', 'robe', 'leggings', 'boots'); KINDS = ('tower', 'buckler', 'ward')
en, es, tags = {}, {}, {}
def w(p, o): p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(o, indent=1, ensure_ascii=False) + '\n')
def t(k, a, b): en[k], es[k] = a, b
def tag(p, *v): tags.setdefault(p, []).extend(v)
def shaped(name, pattern, key): w(D / f'recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': pattern, 'key': key, 'result': {'id': d(name)}})
def shapeless(name, *what): w(D / f'recipe/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'equipment', 'ingredients': list(what), 'result': {'id': d(name)}})


SLOT = dict(zip(PIECES, ('head_armor', 'chest_armor', 'leg_armor', 'foot_armor'))); scale = lambda e: f'#{G}{e}_dragon_scales'; ingot = lambda e: f'{I}dragonsteel_{e}_ingot'; blood = lambda e: f'{I}{e}_dragon_blood'
EL = dict(fire=('Fire', 'de fuego'), ice=('Ice', 'de hielo'), lightning=('Lightning', 'de rayo'), water=('Water', 'de agua'), plant=('Plant', 'de planta'), earth=('Earth', 'de tierra'), wind=('Wind', 'de viento'), arcane=('Arcane', 'arcano'))


def suit(piece, what, joint):
    """The four shapes of the game, with something else where the body bends: neck, shoulders, knees and ankles."""
    return {'helmet': ['MMM', 'J J'], 'chestplate': ['J J', 'MMM', 'MMM'], 'leggings': ['MMM', 'J J', 'M M'], 'boots': ['J J', 'M M']}[piece], {'M': what, 'J': joint}


DRIED = d('dried_leather'); scaled = lambda e: d(f'{e}_scaled_leather'); breathed = lambda e: d(f'{e}_breath_leather'); FEATHERED = d('feathered_leather'); plumed = lambda e, k: d(f'{e}_feathered_{k}_leather')


def leathers():
    """Leather is dried over a fire; a dragon gives it scales, or its breath in the forge."""
    book = {}
    for kind, how, time in (('smelting', '', 200), ('smoking', '_from_smoking', 200), ('campfire_cooking', '_from_campfire_cooking', 600)):
        w(D / f'recipe/dried_leather{how}.json', {'type': f'minecraft:{kind}', 'cookingtime': time, 'experience': 0.1, 'ingredient': M + 'leather', 'result': {'id': DRIED}}); book[f'dried_leather{how}'] = M + 'leather'
    t(f'item.{ID}.dried_leather', 'Dried Leather', 'Cuero seco')
    for e, (a, b) in EL.items():
        of = 'arcanas' if e == 'arcane' else b; w(D / f'recipe/{e}_scaled_leather.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [DRIED, scale(e)], 'result': {'id': scaled(e)}}); book[f'{e}_scaled_leather'] = scale(e)
        w(D / f'recipe/dragonforge/{e}_breath_leather.json', {'type': 'iceandfire:dragonforge', 'dragonType': e, 'cookTime': 1000, 'input': DRIED, 'blood': blood(e), 'result': {'id': breathed(e)}})
        t(f'item.{ID}.{e}_scaled_leather', f'Dried Leather with {a} Scales', f'Cuero seco con escamas {of}'); t(f'item.{ID}.{e}_breath_leather', f'Dried Leather with {a} Breath', f'Cuero seco con aliento {b}')
    plume = lambda name, plain_: (w(D / f'recipe/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [plain_, '#c:feathers'], 'result': {'id': d(name)}}), book.update({name: plain_}))
    plume('feathered_leather', DRIED); t(f'item.{ID}.feathered_leather', 'Feathered Dried Leather', 'Cuero seco con plumas')
    for e, (a, b) in EL.items():
        of = 'arcanas' if e == 'arcane' else b; plume(f'{e}_feathered_scaled_leather', scaled(e)); plume(f'{e}_feathered_breath_leather', breathed(e))
        t(f'item.{ID}.{e}_feathered_scaled_leather', f'Feathered Dried Leather with {a} Scales', f'Cuero seco con plumas y escamas {of}'); t(f'item.{ID}.{e}_feathered_breath_leather', f'Feathered Dried Leather with {a} Breath', f'Cuero seco con plumas y aliento {b}')
    for n in hides.names(): w(ASSETS / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': d(f'item/{n}')}}); w(ASSETS / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': d(f'item/{n}')}})
    return book


GEAR = {  # what the armour of each material is made of, and what it is called
    'leather': (M + 'leather', 'Leather', 'de cuero'), 'copper': (M + 'copper_ingot', 'Copper', 'de cobre'), 'iron': (M + 'iron_ingot', 'Iron', 'de hierro'), 'gold': (M + 'gold_ingot', 'Golden', 'de oro'), 'diamond': (M + 'diamond', 'Diamond', 'de diamante'),
    'netherite': (None, 'Netherite', 'de netherita'), 'aetherite': (None, 'Aetherite', 'de aetherita')}
LIGHT = {k: {'iron': 'scout', 'diamond': 'shade'}.get(k, f'{k}_light') for k in GEAR}; BOW = {k: f'{k}_archer' for k in GEAR}; AETHER = 'dragon_aether:'
HOOD = (('Hood', 'Coat', 'Trousers', 'Boots'), ('Capucha', 'Casaca', 'Pantalones', 'Botas'))


def smithing(name, base, metal):
    """as the game does it with its own: the diamond one, a template and an ingot"""
    own = metal == 'aetherite'; add = '#' + AETHER + 'aetherite_materials' if own else '#minecraft:netherite_tool_materials'
    w(D / f'recipe/{name}_smithing.json', {**({'neoforge:conditions': [{'type': 'neoforge:mod_loaded', 'modid': 'dragon_aether'}]} if own else {}), 'type': 'minecraft:smithing_transform', 'addition': add, 'base': base, 'result': {'id': d(name)}, 'template': (AETHER if own else M) + f'{metal}_upgrade_smithing_template'})


def clothes():
    """None of them asks for the one before: they are made at one go, like those of the game. Only netherite and aetherite go over diamond, as they do there."""
    book = {}
    def every_piece(s, what, joint, shows=None):
        for p in PIECES: shaped(f'{s}_{p}', *suit(p, what, joint)); book[f'{s}_{p}'] = shows or what
    for line, joint in ((LIGHT, DRIED), (BOW, FEATHERED)):
        for k, s in line.items():
            what = GEAR[k][0]
            if what: every_piece(s, what, joint, joint); tag(f'{ID}/tags/item/repairs/{s}', what, joint)
            else:
                for p in PIECES: smithing(f'{s}_{p}', d(f"{line['diamond']}_{p}"), k); book[f'{s}_{p}_smithing'] = ('#' + AETHER + 'aetherite_materials') if k == 'aetherite' else '#minecraft:netherite_tool_materials'
                tag(f'{ID}/tags/item/repairs/{s}', {'id': AETHER + 'aetherite_ingot', 'required': False} if k == 'aetherite' else M + 'netherite_ingot')
    every_piece('sorcerer', M + 'diamond', '#minecraft:wool'); tag(f'{ID}/tags/item/repairs/sorcerer', '#minecraft:wool')
    for e in ELEMENTS:
        every_piece(f'{e}_hide', scale(e), scaled(e), scaled(e)); every_piece(f'{e}_mail', ingot(e), breathed(e), breathed(e)); every_piece(f'{e}_archer_hide', scale(e), plumed(e, 'scaled'), plumed(e, 'scaled')); every_piece(f'{e}_archer_mail', ingot(e), plumed(e, 'breath'), plumed(e, 'breath')); every_piece(f'{e}_archmage', ingot(e), f'{G}{e}_gem')
        for k, q in (('hide', (scale(e), scaled(e))), ('mail', (ingot(e), breathed(e))), ('archer_hide', (scale(e), scaled(e))), ('archer_mail', (ingot(e), breathed(e))), ('archmage', (ingot(e),))): tag(f'{ID}/tags/item/repairs/{e}_{k}', *q)
        for p in PIECES: tag(f'iceandfire/tags/item/armor/{e}', *(d(f'{e}_{k}_{p}') for k in ('hide', 'mail', 'archer_hide', 'archer_mail')))
    looks = {**{s: f'suit_light_{k}' for k, s in LIGHT.items()}, **{s: f'suit_archer_{k}' for k, s in BOW.items()}, 'sorcerer': 'suit_sorcerer', **{f'{e}_{k}': f'suit_{k}_{e}' for k in ('hide', 'mail', 'archer_hide', 'archer_mail', 'archmage') for e in ELEMENTS}}
    for s, look in looks.items():
        w(ASSETS / f'equipment/{look}.json', {'layers': {k: [{'texture': d(look)}] for k in ('humanoid', 'humanoid_leggings')}})
        for p in PIECES: n = f'{s}_{p}'; w(ASSETS / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': d(f'item/{n}')}}); w(ASSETS / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': d(f'item/{n}')}}); tag(f'minecraft/tags/item/{SLOT[p]}', d(n))
    call = lambda s, x, y: [t(f'item.{ID}.{s}_{p}', a, b) for p, a, b in zip(PIECES, x, y)]
    for k, (_, a, b) in GEAR.items():
        call(LIGHT[k], [f'Light {a} {n}' for n in ('Helmet', 'Chestplate', 'Leggings', 'Boots')], [f'{n} {b}' for n in ('Casco ligero', 'Peto ligero', 'Pantalones ligeros', 'Botas ligeras')])
        call(BOW[k], [f"{a} Archer's {n}" for n in HOOD[0]], [f'{n} de arquero {b}' for n in HOOD[1]])
    call('sorcerer', [f'Sorcerer {n}' for n in ('Hood', 'Robe', 'Trousers', 'Boots')], [f'{n} de hechicero' for n in ('Capucha', 'Túnica', 'Pantalones', 'Botas')])
    for e, (a, b) in EL.items():
        for k, x, y in (('hide', 'Dragonscale', 'escamas de dragón'), ('mail', 'Dragonsteel', 'acero dracónico')): call(f'{e}_{k}', [f'Light {a} {x} {n}' for n in ('Helmet', 'Chestplate', 'Leggings', 'Boots')], [f'{n} de {y} {b}' for n in ('Casco ligero', 'Peto ligero', 'Pantalones ligeros', 'Botas ligeras')])
        call(f'{e}_archer_hide', [f"{a} Dragonscale Archer's {n}" for n in HOOD[0]], [f'{n} de arquero de escamas de dragón {b}' for n in HOOD[1]]); call(f'{e}_archer_mail', [f"{a} Dragonsteel Archer's {n}" for n in HOOD[0]], [f'{n} de arquero de acero dracónico {b}' for n in HOOD[1]])
        call(f'{e}_archmage', [f'{a} Archmage {n}' for n in ('Hat', 'Robe', 'Trousers', 'Boots')], [f'{n} de archimago {b}' for n in ('Sombrero', 'Túnica', 'Pantalones', 'Botas')])
    return book


def hold_them():
    for k, third, first, lower in (('tower', 1.0, 0.92, 1.5), ('buckler', 1.0, 0.95, 1.0), ('ward', 0.95, 0.9, 1.5)):
        for pose, how in grips(third, first, lower).items(): w(ASSETS / f'models/item/grip_{k}_{pose}.json', {'textures': {'particle': 'minecraft:block/iron_block'}, 'display': how})


def guards():
    book = {}; hands = [f'{q}person_{h}hand' for q in ('third', 'first') for h in ('right', 'left')]
    # each kind has its shape, and what is in the middle of it says which: wood for a tower, leather for a buckler, gems for a ward
    TOWER = lambda what: (['MWM', 'MMM', ' M '], {'M': what, 'W': '#minecraft:planks'}); BUCKLER = lambda what, grip: ([' M ', 'MGM', ' M '], {'M': what, 'G': grip}); WARD = lambda what, gem: ([' M ', 'MGM', 'GMG'], {'M': what, 'G': gem})
    shaped('apprentice_ward', [' S ', 'SAS', 'LSL'], {'S': M + 'stick', 'A': M + 'amethyst_shard', 'L': M + 'lapis_lazuli'})
    book.update(apprentice_ward=M + 'amethyst_shard')
    tag(f'{ID}/tags/item/repairs/apprentice_ward', M + 'amethyst_shard')
    for m, (what, a, b) in GEAR.items():
        if m == 'leather': continue
        for k, x, y in (('tower', 'Tower Shield', 'Escudo de torre'), ('buckler', 'Buckler', 'Rodela'), ('ward', "Mage's Ward", 'Guarda de mago')):
            n = f'{m}_{k}'; t(f'item.{ID}.{n}', f'{a} {x}', f'{y} {b}')
            if what is None: smithing(n, d(f'diamond_{k}'), m); tag(f'{ID}/tags/item/repairs/{n}', {'id': AETHER + 'aetherite_ingot', 'required': False} if m == 'aetherite' else M + 'netherite_ingot'); continue
            shaped(n, *(TOWER(what) if k == 'tower' else BUCKLER(what, DRIED) if k == 'buckler' else WARD(what, M + 'amethyst_shard'))); book[n] = DRIED if k == 'buckler' else what; tag(f'{ID}/tags/item/repairs/{n}', what)
    for e in ELEMENTS:
        for k in KINDS:
            for n, what, grip in (('scale', scale(e), scaled(e)), ('dragonsteel', ingot(e), breathed(e))): shaped(f'{e}_{n}_{k}', *(TOWER(what) if k == 'tower' else BUCKLER(what, grip) if k == 'buckler' else WARD(what, f'{G}{e}_gem'))); book[f'{e}_{n}_{k}'] = what
            tag(f'{ID}/tags/item/repairs/{e}_scale_{k}', scale(e)); tag(f'{ID}/tags/item/repairs/{e}_dragonsteel_{k}', ingot(e))
    for n in shields.every():
        k = n.split('_')[-1]; held = lambda grip: {'type': 'minecraft:special', 'base': d(f'item/grip_{k}_{grip}'), 'model': {'type': 'olympus_wrath:held', 'rig': d(f'shield_{n}')}}
        w(ASSETS / f'items/{n}.json', {'model': {'type': 'minecraft:select', 'property': 'minecraft:display_context', 'cases': [{'when': hands, 'model': {'type': 'minecraft:condition', 'property': 'minecraft:using_item', 'on_true': held('block'), 'on_false': held('hold')}}], 'fallback': {'type': 'minecraft:model', 'model': d(f'item/{n}')}}})
        w(ASSETS / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': d(f'item/{n}')}}); tag('minecraft/tags/item/enchantable/durability', d(n)); tag('c/tags/item/tools/shield', d(n))
    t(f'item.{ID}.apprentice_ward', "Apprentice's Ward", 'Guarda de aprendiz')
    for e, (a, b) in EL.items():
        for k, x, y in (('tower', 'Tower Shield', 'Escudo de torre'), ('buckler', 'Buckler', 'Rodela'), ('ward', "Mage's Ward", 'Guarda de mago')): t(f'item.{ID}.{e}_scale_{k}', f'{a} Dragonscale {x}', f'{y} de escamas de dragón {b}'); t(f'item.{ID}.{e}_dragonsteel_{k}', f'{a} Dragonsteel {x}', f'{y} de acero dracónico {b}')
    return book


def found():
    """what monsters leave: a few of these beside the weapons and the plate"""
    G_ = 'dragon_relics/tags/item/gear/'; tag(G_ + 'low', *(d(f'{s}_{p}') for s in ('leather_light', 'copper_light', 'scout', 'gold_light', 'leather_archer', 'copper_archer', 'iron_archer', 'gold_archer') for p in PIECES[::2] + PIECES[1::2]), *(d(f'{m}_{k}') for m in ('copper', 'iron', 'gold') for k in KINDS), d('apprentice_ward')); tag(G_ + 'middle', *(d(f'{s}_{p}') for s in ('shade', 'sorcerer', 'diamond_archer') for p in PIECES), *(d(f'diamond_{k}') for k in KINDS))
    for i, e in enumerate(ELEMENTS): tag(G_ + 'high', d(f'{e}_hide_{PIECES[i % 4]}'), d(f'{e}_archer_hide_{PIECES[(i + 2) % 4]}'), d(f'{e}_scale_{KINDS[i % 3]}'))


def words():
    t(f'itemGroup.{ID}', 'Light, Archers and Shields', 'Ligeras, arqueros y escudos'); T = f'tooltip.{ID}.'
    t(T + 'light', 'Light: +%s%% walking, +%s%% striking', 'Ligera: +%s %% al andar y +%s %% al golpear'); t(T + 'set', 'Light outfit (%s/%s)', 'Conjunto ligero (%s/%s)')
    t(T + 'set.rhythm', 'Each blow in a row makes the next one %s%% faster, up to %s%%', 'Cada golpe seguido acelera el siguiente un %s %%, hasta un %s %%'); t(T + 'set.fall', '%s%% less damage from falls', 'Las caídas hacen un %s %% menos de daño')
    t(T + 'archer', 'Archer: +%s%% arrow damage, +%s%% drawing', 'De arquero: +%s %% de daño con flechas y +%s %% al tensar'); t(T + 'archer_set', "Archer's outfit (%s/%s)", 'Conjunto de arquero (%s/%s)')
    t(T + 'archer_set.stride', 'You walk at a good pace while you draw', 'Andas a buen paso mientras tensas'); t(T + 'archer_set.spared', 'One of every %s arrows comes back to you', 'Una de cada %s flechas vuelve a ti')
    t(f'attribute.name.{ID}.arrow_damage', 'Arrow Damage', 'Daño de las flechas'); t(f'attribute.name.{ID}.draw_speed', 'Drawing Speed', 'Velocidad al tensar')
    t(T + 'tower', 'Tower: more protection, slower steps', 'De torre: más protección, paso más lento'); t(T + 'buckler', 'Buckler: quick to strike and to parry', 'Rodela: rápida para golpear y para parar'); t(T + 'ward', 'Ward: mana, and shelter for who casts', 'Guarda: maná y abrigo para quien conjura')
    t(T + 'tower.more', 'Covers the sides too, and an axe takes it away for less time', 'También cubre los lados, y un hacha te la quita menos tiempo')
    t(T + 'buckler.more', 'Raise it right before the blow: it dazes your foe, does not wear out and you strike %s%% faster for a moment', 'Levántala justo antes del golpe: aturde al enemigo, no se gasta y golpeas un %s %% más rápido un momento')
    t(T + 'ward.more', 'What it stops is paid with mana (%s for each point), and while there is some it does not wear out', 'Lo que para se paga con maná (%s por punto), y mientras te quede no se gasta')
    t(T + 'ward.wand', 'With a wand in the other hand, crouch to raise it', 'Con la varita en la otra mano, agáchate para levantarla')
    t(T + 'shelter', 'Just carrying it: %s%% less damage of %s', 'Solo con llevarlo en la mano: un %s %% menos de daño de %s')
    for n in tags:
        if n.startswith(f'{ID}/tags/item/repairs/'): q = n.split('/')[-1]; t(f'tag.item.{ID}.repairs.{q}', 'Repairs ' + q.replace('_', ' '), 'Repara: ' + q.replace('_', ' '))


def draw(n):
    r = suits.SUITS[n](); r.save(); src = ASSETS / f'textures/entity/{n}.png'
    for k in ('humanoid', 'humanoid_leggings'): p = ASSETS / f'textures/entity/equipment/{k}/{n}.png'; p.parent.mkdir(parents=True, exist_ok=True); shutil.copy(src, p)
    src.unlink(); (ASSETS / f'textures/entity/{n}_glow.png').unlink(missing_ok=True)


def pictures():
    for q in ('textures', 'rigs'): shutil.rmtree(ASSETS / q, ignore_errors=True)
    with ProcessPoolExecutor(4) as pool: list(pool.map(draw, suits.SUITS))
    small = badges.every(); small = {**{LIGHT[k]: small.pop(f'light_{k}') for k in GEAR}, **{BOW[k]: small.pop(f'archer_{k}') for k in GEAR}, **small}
    for n, ims in {**icons.every(), **small}.items():
        for p, im in zip(PIECES, ims): icons.save(im, f'{n}_{p}')
    for n, im in hides.all_hides().items(): icons.save(im, n)
    pics.D = ASSETS / 'textures/item'
    for n, f in shields.every().items():
        r = f(f'shield_{n}'); r.settle(); pics.save(n, pics.portrait(r, 24, 10, fill=30 if 'tower' in n or 'ward' in n else 26)); r = f(f'shield_{n}')
        r.save()


if __name__ == '__main__':
    for q in ('items', 'models', 'equipment', 'lang'): shutil.rmtree(ASSETS / q, ignore_errors=True)
    shutil.rmtree(DATA, ignore_errors=True)
    if len(sys.argv) < 2: pictures()
    book = {**leathers(), **clothes(), **guards()}; hold_them(); found(); words()
    for p, v in tags.items(): w(DATA / f'{p}.json', {'values': v})
    for l, q in (('en_us', en), ('es_es', es), ('es_mx', es)): w(ASSETS / f'lang/{l}.json', q)
    recipe_book.unlock('arsenal', book); print(sum(1 for _ in R.rglob('*.json')), 'json files,', sum(1 for _ in R.rglob('*.png')), 'pictures')
