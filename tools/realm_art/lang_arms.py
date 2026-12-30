"""Texts of the arms of the guards."""
TEXTS = {}
for f, (en, es) in dict(holy=('Temple Guard', 'de la guardia del Temple'), black=('Black Guard', 'de la guardia negra'), old=('Warden', 'de los guardianes antiguos')).items():
    for k, (a, b) in dict(sword=('Sword', 'Espada'), axe=('Axe', 'Hacha'), spear=('Spear', 'Lanza'), halberd=('Halberd', 'Alabarda')).items(): TEXTS[f'item.dragon_realms.{f}_guard_{k}'] = (f'{en} {a}', f'{b} {es}')
