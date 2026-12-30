"""Data of the faiths: how the things are held, recipes, what falls and what is found, damages, tags, advancements. python3 faith_data.py"""
import json, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parents[1])); import recipe_book
ROOT = Path(__file__).resolve().parents[2]; A = ROOT / 'realms/src/main/resources/assets/dragon_realms'; D = ROOT / 'realms/src/main/resources/data'; ID = 'dragon_realms'; I = ID + ':'; M = 'minecraft:'


def w(path, data): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(data, indent=2) + '\n')


# ---- how things look in the hand and in the slots
flat = lambda n: {'type': 'minecraft:model', 'model': f'{I}item/{n}'}
def item(n): w(A / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{I}item/{n}'}}); w(A / f'items/{n}.json', {'model': flat(n)})
def held(n, grip): w(A / f'models/item/{n}.json', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'{I}item/{n}'}}); w(A / f'items/{n}.json', {'model': {'type': 'minecraft:select', 'property': 'minecraft:display_context', 'cases': [{'when': ['thirdperson_righthand', 'thirdperson_lefthand', 'firstperson_righthand', 'firstperson_lefthand'], 'model': {'type': 'minecraft:special', 'base': f'{I}item/faith_{grip}', 'model': {'type': f'{I}held', 'rig': f'held_{n}'}}}], 'fallback': flat(n)}})
def grip(n, third, first): t = lambda q: dict(rotation=q[0], translation=q[1], scale=[q[2]] * 3); w(A / f'models/item/faith_{n}.json', {'textures': {'particle': 'minecraft:item/iron_sword'}, 'display': {f'thirdperson_{h}': t(third) for h in ('righthand', 'lefthand')} | {f'firstperson_{h}': t(first) for h in ('righthand', 'lefthand')}})


SUITS = dict(templar=['helmet', 'chestplate', 'leggings', 'boots'], infernal=['helmet', 'chestplate', 'leggings', 'boots'], priest=['helmet', 'chestplate'], cultist=['helmet', 'chestplate'], druid=['helmet', 'chestplate'])
KNIGHTS = ['crusader', 'grand_master', 'hell_knight', 'herald', 'warden', 'imp']
grip('sword', ([12, 0, 0], [0, 1.4, -1], 0.86), ([-24, 6, 6], [1.2, 1.6, 0], 0.72)); grip('pole', ([12, 0, 0], [0, 1.4, -1], 0.92), ([-24, 6, 6], [1.2, 0.6, 1], 0.66)); grip('book', ([-6, 0, 0], [0, 0.4, 0.4], 0.62), ([-14, -28, 4], [0.6, 3.4, -1], 0.62))
for n, g in (('holy_longsword', 'sword'), ('hell_sword', 'sword'), ('holy_halberd', 'pole'), ('hell_scythe', 'pole'), ('prayer_book', 'book'), ('black_grimoire', 'book'), ('book_of_songs', 'book')): held(n, g)
for n in ['rosary', 'inverted_pendant', 'old_talisman', 'holy_water', 'crusader_seal', 'infernal_seal', 'cursed_doll'] + [f'{s}_{p}' for s, q in SUITS.items() for p in q] + [f'{k}_spawn_egg' for k in KNIGHTS]: item(n)
for s in SUITS: w(A / f'equipment/suit_{s}.json', {'layers': {k: [{'texture': f'{I}suit_{s}'}] for k in ('humanoid', 'humanoid_leggings')}})


# ---- recipes
def shaped(n, pattern, key, out=None, count=1, cat='misc'): w(D / f'{ID}/recipe/faith/{n}.json', {'type': 'minecraft:crafting_shaped', 'category': cat, 'pattern': pattern, 'key': key, 'result': {'id': I + (out or n), 'count': count}})
def shapeless(n, ing, out=None, count=1): w(D / f'{ID}/recipe/faith/{n}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ing, 'result': {'id': I + (out or n), 'count': count}})


G, N, B, S = M + 'gold_ingot', M + 'gold_nugget', M + 'iron_block', M + 'iron_ingot'; NI = M + 'netherite_scrap'; P = dict(helmet=['ABA', 'C C'], chestplate=['C C', 'ABA', 'BAB'], leggings=['ABA', 'C C', 'A A'], boots=['C C', 'A A'])
for s, seal, plate, trim in (('templar', 'crusader_seal', S, G), ('infernal', 'infernal_seal', M + 'blackstone', NI)):
    for p, pat in P.items(): keys = {'A': I + seal, 'B': plate if s == 'templar' else M + 'magma_cream', 'C': trim if s == 'templar' else S}; shaped(f'{s}_{p}', pat, {k: v for k, v in keys.items() if k in ''.join(pat)}, cat='equipment')
shaped('holy_longsword', [' S ', 'WSW', ' G '], {'S': S, 'W': I + 'crusader_seal', 'G': G}, cat='equipment'); shaped('holy_halberd', ['SSW', 'SI ', ' I '], {'S': S, 'W': I + 'crusader_seal', 'I': M + 'stick'}, cat='equipment')
shaped('hell_sword', [' S ', 'WSW', ' B '], {'S': S, 'W': I + 'infernal_seal', 'B': M + 'blaze_rod'}, cat='equipment'); shaped('hell_scythe', ['WSS', ' BS', 'B  '], {'S': S, 'W': I + 'infernal_seal', 'B': M + 'blaze_rod'}, cat='equipment')
for n, own in (('prayer_book', G), ('black_grimoire', M + 'bone'), ('book_of_songs', '#minecraft:saplings')): shapeless(n, [M + 'book', own])    # a book, and what each faith holds dear
shaped('rosary', ['KKK', 'K K', ' G '], {'K': M + 'string', 'G': G}); shaped('inverted_pendant', ['KKK', 'K K', ' G '], {'K': M + 'string', 'G': M + 'coal_block'}); shaped('old_talisman', ['KKK', 'K K', 'FGF'], {'K': M + 'string', 'G': M + 'mossy_cobblestone', 'F': M + 'feather'})
shapeless('cursed_doll', [M + 'wheat'] * 3 + [I + 'infernal_seal'], count=2)
shaped('priest_helmet', ['WGW', 'W W'], {'W': '#minecraft:wool', 'G': G}, cat='equipment'); shaped('priest_chestplate', ['W W', 'WRW', 'WGW'], {'W': M + 'white_wool', 'R': M + 'red_wool', 'G': G}, cat='equipment'); shaped('cultist_helmet', ['WBW', 'W W'], {'W': M + 'black_wool', 'B': M + 'bone'}, cat='equipment'); shaped('cultist_chestplate', ['W W', 'WRW', 'WBW'], {'W': M + 'black_wool', 'R': M + 'red_wool', 'B': M + 'bone'}, cat='equipment')
shaped('druid_helmet', ['LSL', 'L L'], {'L': '#minecraft:leaves', 'S': M + 'stick'}, cat='equipment'); shaped('druid_chestplate', ['W W', 'WLW', 'WLW'], {'W': M + 'leather', 'L': '#minecraft:leaves'}, cat='equipment')
Q, K, T = M + 'quartz_block', M + 'polished_blackstone', M + 'mossy_cobblestone'; C = M + 'candle'; R = '#minecraft:planks'
for n, pat, key in (('holy_altar', ['GWG', 'QQQ', 'QQQ'], dict(Q=Q, G=G, W=M + 'white_wool')), ('holy_font', ['QBQ', ' Q ', 'QQQ'], dict(Q=Q, B=M + 'water_bucket')), ('confessional', ['RRR', 'RWR', 'RDR'], dict(R=R, W=M + 'purple_wool', D='#minecraft:wooden_doors')), ('church_bell', ['RRR', 'RBR', 'Q Q'], dict(R=R, B=M + 'bell', Q=Q)),
                    ('holy_seal', ['QRQ', 'GQG', 'QRQ'], dict(Q=Q, G=G, R=M + 'red_dye')), ('pulpit', ['WLW', ' R ', 'RRR'], dict(R=R, L=M + 'lectern', W=C)), ('holy_brazier', ['GFG', ' G ', ' Q '], dict(G=G, F=M + 'campfire', Q=Q)), ('angel_statue', ['FQF', 'QQQ', ' Q '], dict(Q=Q, F=M + 'feather')), ('candelabra', ['CCC', 'GGG', ' G '], dict(C=C, G=G)), ('crucifix', [' L ', 'LLL', ' Q '], dict(L='#minecraft:logs', Q=Q)),
                    ('black_altar', ['CSC', 'KKK', 'KKK'], dict(C=C, S=M + 'bone_block', K=K)), ('ember_font', ['KLK', ' K ', 'KKK'], dict(K=K, L=M + 'lava_bucket')), ('pact_stele', [' B ', 'KPK', 'KKK'], dict(B=M + 'bone', P=M + 'paper', K=K)), ('black_bell', ['SSS', 'SBS', 'K K'], dict(S=S, B=M + 'bell', K=K)), ('pentagram', ['RKR', 'KFK', 'RKR'], dict(R=M + 'redstone', K=K, F=M + 'magma_cream')), ('bone_pulpit', ['BLB', ' K ', 'KKK'], dict(B=M + 'bone', L=M + 'lectern', K=K)),
                    ('black_brazier', ['SFS', ' S ', ' K '], dict(S=S, F=M + 'soul_campfire', K=K)), ('demon_statue', ['BKB', 'KKK', ' K '], dict(B=M + 'bone', K=K)), ('black_candelabra', ['CCC', 'SSS', ' S '], dict(C=C, S=S)), ('black_star', ['SRS', 'RSR', ' K '], dict(S=S, R=M + 'redstone', K=K)),
                    ('shrine_altar', ['TTT', 'T T'], dict(T=T)), ('shrine_font', ['TBT', 'TTT'], dict(T=T, B=M + 'water_bucket')), ('shrine_stele', ['T', 'P', 'T'], dict(T=T, P=M + 'paper')), ('shrine_chimes', ['LLL', 'LBL', 'T T'], dict(L='#minecraft:logs', B=M + 'bell', T=T)), ('shrine_circle', [' T ', 'TGT', ' T '], dict(T=T, G=M + 'glowstone_dust')), ('shrine_brazier', ['TFT', ' T '], dict(T=T, F=M + 'campfire')), ('shrine_totem', ['F', 'L', 'L'], dict(L='#minecraft:logs', F=M + 'feather'))): shaped(n, pat, key, cat='building')
g = M + 'glass_pane'
for n, a, b in (('cross', 'red', 'blue'), ('rose', 'magenta', 'cyan'), ('lily', 'white', 'blue'), ('ember', 'orange', 'black'), ('eye', 'purple', 'red'), ('leaf', 'green', 'lime')): shaped(f'stained_glass_{n}', ['GAG', 'GBG', 'GAG'], dict(G=g, A=f'{M}{a}_dye', B=f'{M}{b}_dye'), count=8, cat='building')
recipe_book.unlock('realms')


# ---- what they leave
def e(n, lo=1, hi=1, loot=True):
    m = [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    if loot: m.append({'type': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}})
    return {'type': 'minecraft:item', 'name': n, 'modifier': m}
chance = lambda c: {'type': 'minecraft:all_of', 'terms': [{'type': 'minecraft:killed_by_player'}, {'type': 'minecraft:random_chance_with_enchanted_bonus', 'enchantment': 'minecraft:looting', 'unenchanted_chance': c, 'enchanted_chance': {'type': 'minecraft:linear', 'base': c + 0.02, 'per_level_above_first': 0.02}}]}
pick = lambda names: [{'type': 'minecraft:item', 'name': I + n, 'weight': k} for n, k in names]
def mob(n, always, rare=(), c=0.1): w(D / f'{ID}/loot_table/entities/{n}.json', {'type': 'minecraft:entity', 'pools': [{'rolls': 1, 'entries': [a]} for a in always] + ([{'rolls': 1, 'entries': pick(rare), 'condition': chance(c)}] if rare else [])})
HOLY = [('holy_longsword', 3), ('holy_halberd', 3)] + [(f'templar_{p}', 2) for p in SUITS['templar']] + [('rosary', 3), ('prayer_book', 3)]; HELL = [('hell_sword', 3), ('hell_scythe', 3)] + [(f'infernal_{p}', 2) for p in SUITS['infernal']] + [('inverted_pendant', 3), ('black_grimoire', 3)]
mob('crusader', [e(I + 'crusader_seal', 1, 2), e(I + 'holy_water', 0, 2), e(M + 'iron_nugget', 2, 8)], HOLY, 0.1); mob('grand_master', [e(I + 'crusader_seal', 5, 8), e(I + 'holy_water', 2, 5), e(M + 'gold_ingot', 3, 7), e(M + 'emerald', 4, 9)], HOLY, 1)
mob('hell_knight', [e(I + 'infernal_seal', 1, 2), e(M + 'bone', 0, 2), e(M + 'iron_nugget', 2, 8)], HELL, 0.1); mob('herald', [e(I + 'infernal_seal', 5, 8), e(M + 'blaze_powder', 2, 6), e(M + 'gold_ingot', 3, 7), e(M + 'emerald', 4, 9)], HELL, 1)
mob('warden', [e(M + 'honeycomb', 1, 2), e(M + 'emerald', 0, 2), e(M + 'leather', 0, 2)], [('old_talisman', 2), ('book_of_songs', 2), ('druid_helmet', 1), ('druid_chestplate', 1)], 0.15); mob('imp', [e(M + 'gunpowder', 0, 1), e(M + 'coal', 0, 1)])
# for the chests of the temples: a table of each faith, that others can call
for f, names, seal in (('catholic', HOLY, 'crusader_seal'), ('satanic', HELL, 'infernal_seal'), ('old', [('old_talisman', 2), ('book_of_songs', 2), ('druid_helmet', 1), ('druid_chestplate', 1)], None)):
    small = [{'type': 'minecraft:item', 'name': I + 'holy_water', 'weight': 6, 'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 3}}]}] if f == 'catholic' else [{'type': 'minecraft:item', 'name': I + 'cursed_doll', 'weight': 6}] if f == 'satanic' else [{'type': 'minecraft:item', 'name': M + 'honeycomb', 'weight': 6}]
    if seal: small.append({'type': 'minecraft:item', 'name': I + seal, 'weight': 6, 'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 3}}]})
    w(D / f'{ID}/loot_table/faith/{f}.json', {'type': 'minecraft:chest', 'pools': [{'rolls': {'type': 'minecraft:uniform', 'min': 1, 'max': 2}, 'entries': small + pick(names)}]})

# ---- damages and tags
for n in ('holy', 'hellfire', 'wild'): w(D / f'{ID}/damage_type/{n}.json', {'message_id': f'{ID}.{n}', 'exhaustion': 0.1, 'scaling': 'never', **({'effects': 'burning'} if n == 'hellfire' else {})})
tag = lambda p, *v: w(D / p, {'values': list(v)})
tag('minecraft/tags/damage_type/is_fire.json', I + 'hellfire'); tag(f'{ID}/tags/entity_type/demons.json', I + 'hell_knight', I + 'herald', I + 'imp', M + 'blaze', M + 'wither_skeleton', M + 'ghast', M + 'magma_cube', M + 'vex', M + 'wither', {'id': 'dragon_dungeons:forge_imp', 'required': False}, {'id': 'dragon_dungeons:gargoyle', 'required': False}, {'id': 'olympus_wrath:empusa', 'required': False})
tag(f'{ID}/tags/item/repairs_templar.json', I + 'crusader_seal'); tag(f'{ID}/tags/item/repairs_infernal.json', I + 'infernal_seal'); tag(f'{ID}/tags/item/repairs_vestments.json', '#minecraft:wool', M + 'leather')
tag('curios/tags/item/necklace.json', I + 'rosary', I + 'inverted_pendant', I + 'old_talisman'); w(D / f'{ID}/curios/entities/player.json', {'entities': ['minecraft:player'], 'slots': ['necklace']})
tag('minecraft/tags/item/swords.json', *(I + n for n in ('holy_longsword', 'holy_halberd', 'hell_sword', 'hell_scythe') + tuple(f'{f}_guard_{k}' for f in ('holy', 'black', 'old') for k in ('sword', 'halberd'))))
for k in ('axe', 'spear'): tag(f'minecraft/tags/item/{k}s.json', *(f'{I}{f}_guard_{k}' for f in ('holy', 'black', 'old')))
for t, p in (('head', 'helmet'), ('chest', 'chestplate'), ('leg', 'leggings'), ('foot', 'boots')): tag(f'minecraft/tags/item/{t}_armor.json', *(f'{I}{s}_{p}' for s, q in SUITS.items() if p in q))

# ---- advancements
def adv(n, icon, parent=None, frame='task', xp=0, hidden=False):
    w(D / f'{ID}/advancement/faith/{n}.json', {'criteria': {'done': {'trigger': 'minecraft:impossible'}}, 'display': {'icon': {'id': icon}, 'title': {'translate': f'advancement.{ID}.faith.{n}'}, 'description': {'translate': f'advancement.{ID}.faith.{n}.desc'}, 'frame': frame, **({'background': f'{ID}:block/faith/holy_altar'} if False else {}), **({'hidden': True} if hidden else {})}, 'requirements': [['done']], **({'parent': parent} if parent else {}), **({'rewards': {'experience': xp}} if xp else {})})
root = f'{I}faith/root'; w(D / f'{ID}/advancement/faith/root.json', {'criteria': {'done': {'trigger': 'minecraft:tick'}}, 'display': {'icon': {'id': I + 'candelabra'}, 'title': {'translate': f'advancement.{ID}.faith.root'}, 'description': {'translate': f'advancement.{ID}.faith.root.desc'}, 'background': 'minecraft:block/chiseled_quartz_block', 'show_toast': False, 'announce_to_chat': False}, 'requirements': [['done']]})
adv('join_catholic', I + 'rosary', root); adv('join_satanic', I + 'inverted_pendant', root); adv('join_old', I + 'old_talisman', root); adv('service', I + 'church_bell', root); adv('absolved', I + 'confessional', root); adv('pact', I + 'pact_stele', root, 'goal'); adv('rank_three', I + 'crusader_seal', root, 'goal', 150); adv('rank_five', I + 'templar_helmet', f'{I}faith/rank_three', 'challenge', 600); adv('crusade', M + 'goat_horn', root, 'goal', 200)
