"""Texts of the places of version 20: new buildings, and what is said about them."""
ID = 'dragon_realms'
BUILDINGS = {'training_yard': ('Training yard', 'Patio de armas'), 'caravan_yard': ('Caravan yard', 'Patio de caravanas'), 'market_hall': ('Market hall', 'Lonja'), 'envoys': ('House of envoys', 'Casa de embajadores'),
             'granary': ('Granary', 'Granero'), 'warehouse': ('Warehouse', 'Almacén'), 'hostel': ('Pilgrims\' hostel', 'Hospedería'), 'keep': ('Keep', 'Torreón'), 'watchtower': ('Watchtower', 'Atalaya'),
             'sheepfold': ('Sheepfold', 'Redil'), 'orchard': ('Orchard', 'Huerto de frutales'), 'vineyard': ('Vineyard', 'Viña'), 'charcoal': ('Charcoal burners', 'Carboneras'), 'smelter': ('Smelter', 'Fundición'),
             'pottery': ('Pottery', 'Alfar'), 'dyers': ('Dyers', 'Tintes'), 'smokehouse': ('Smokehouse', 'Ahumadero'), 'washhouse': ('Wash house', 'Lavadero'), 'dovecote': ('Dovecote', 'Palomar'),
             'herb_garden': ('Herb garden', 'Jardín de hierbas'), 'ruin': ('Ruin', 'Ruina'), 'works': ('Building site', 'Casa en obras')}
TEXTS = {f'building.{ID}.{k}': v for k, v in BUILDINGS.items()}
TEXTS[f'message.{ID}.grows'] = ('%s prospers: what was being built is finished', '%s prospera: han terminado lo que tenían en obras')
