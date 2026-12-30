"""Names of the creatures: key: (english, spanish)."""
NAMES = dict(
    bone_guard=('Bone Guard', 'Guardia de hueso'), ghoul=('Ghoul', 'Necrófago'), necromancer=('Necromancer', 'Nigromante'),
    frost_knight=('Frost Knight', 'Caballero de escarcha'), ice_wraith=('Ice Wraith', 'Espectro de hielo'),
    thornling=('Thornling', 'Espinillo'), root_shaman=('Root Shaman', 'Chamán de las raíces'),
    royal_mummy=('Royal Mummy', 'Momia real'), scorpion=('Tomb Scorpion', 'Escorpión de las tumbas'),
    slag_golem=('Slag Golem', 'Gólem de escoria'), forge_imp=('Forge Imp', 'Diablillo de la forja'),
    void_stalker=('Void Stalker', 'Acechador del vacío'), watcher=('Watcher', 'Observador'),
    abyssal_guard=('Abyssal Guard', 'Guardia abisal'),
    living_armor=('Living Armor', 'Armadura viviente'), gargoyle=('Gargoyle', 'Gárgola'), rogue_mage=('Rogue Mage', 'Mago renegado'), mimic=('Mimic', 'Mímico'),
)
TEXTS = {f'entity.dragon_dungeons.{k}': v for k, v in NAMES.items()} | {f'item.dragon_dungeons.{k}_spawn_egg': (f'{en} Spawn Egg', f'Generar {es[0].lower() + es[1:]}') for k, (en, es) in NAMES.items()} | {'entity.dragon_dungeons.sprout': ('Sprout', 'Brote')}
