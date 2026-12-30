"""Texts of the shared part."""
ID = 'dragon_realms'
TEXTS = {f'itemGroup.{ID}': ('Realms', 'Reinos')}
for k, en, es in (('farmer', 'Farmer', 'Granjero'), ('cook', 'Innkeeper', 'Tabernero'), ('merchant', 'Merchant', 'Mercader'), ('smith', 'Smith', 'Herrero'), ('miner', 'Miner', 'Minero'), ('mage', 'Mage', 'Mago'), ('tamer', 'Tamer', 'Domador'),
                  ('hunter', 'Hunter', 'Cazador'), ('priest', 'Priest', 'Sacerdote'), ('lord', 'Lord', 'Señor'), ('beggar', 'Beggar', 'Mendigo'), ('guard', 'Guard', 'Guardia'), ('knight', 'Knight', 'Caballero')): TEXTS[f'job.{ID}.{k}'] = (en, es)
for k, en, es in (('catholic', 'Catholic Church', 'Iglesia católica'), ('satanic', 'Satanic Cult', 'Culto satánico'), ('old', 'Old faith', 'Fe antigua')): TEXTS[f'faith.{ID}.{k}'] = (en, es)
