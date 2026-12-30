"""Texts of the maps (package map)."""
TEXTS = {}
M = 'map.dragon_realms.'
for k, en, es in (
    ('title', 'Map', 'Mapa'), ('tab.world', 'World', 'Mundo'), ('tab.realms', 'Realms', 'Reinos'), ('tab.place', 'This place', 'Este lugar'), ('tab.place.none', 'Only in villages and cities', 'Solo en aldeas y ciudades'),
    ('in.overworld', 'World', 'Mundo'), ('in.nether', 'Nether', 'Nether'), ('in.end', 'The End', 'El End'),
    ('sites', 'Places', 'Sitios'), ('marks', 'Marks', 'Marcas'), ('here', 'Where I am', 'Dónde estoy'), ('mark', 'Mark', 'Marcar'), ('mark.tip', 'Or right click on the map', 'O clic derecho en el mapa'), ('edit', 'Change', 'Cambiar'),
    ('echoes', 'Above', 'Lo de arriba'), ('echoes.tip', 'Shows under which place of the world you are', 'Enseña debajo de qué lugar del mundo estás'),
    ('echo', '%s, right above', '%s, justo encima'), ('hearsay', '%s · only by hearsay', '%s · solo de oídas'), ('found', 'Found by you', 'Lo habéis encontrado'), ('sight', 'Something strange', 'Algo extraño'),
    ('gate.down', 'Portal to the Nether', 'Portal al Nether'), ('gate.up', 'Portal to the world', 'Portal al mundo'), ('gate.to', 'Comes out at %s, %s', 'Sale en %s, %s'), ('gate.would', 'Should come out near %s, %s', 'Debería salir cerca de %s, %s'), ('gate.near', 'close to %s', 'cerca de %s'),
    ('gate.echo.down', 'Portal to the Echo', 'Portal al Eco'), ('gate.echo.up', 'Umbral: portal to the world', 'Umbral: portal al mundo'), ('gate.aether.down', 'Door of ice: portal to the Aether', 'Puerta de hielo: portal al Éter'), ('gate.aether.up', 'Door of ice: portal to the world', 'Puerta de hielo: portal al mundo'), ('gate.never', 'Nobody has gone through yet', 'Aún no lo ha cruzado nadie'),
    ('tomb', 'Grave of %s', 'Tumba de %s'), ('tomb.mine', 'Your grave', 'Tu tumba'), ('tomb.about', 'What was carried is still there', 'Lo que llevaba sigue ahí'), ('bed', 'Your bed', 'Tu cama'), ('bed.about', 'Here you wake up', 'Aquí despiertas'),
    ('errand', 'Errand from %s', 'Encargo de %s'), ('story', 'The story', 'La historia'), ('story.about', 'Where it leads now', 'Adonde lleva ahora'),
    ('pin', 'Mark', 'Marca'), ('pin.mine', 'Only you see it', 'Solo la ves tú'), ('pin.shared', 'Everybody sees it', 'La veis todos'), ('pin.of', 'Marked by %s', 'La puso %s'),
    ('new', 'New mark', 'Marca nueva'), ('change', 'Change the mark', 'Cambiar la marca'), ('name', 'Name', 'Nombre'), ('name.hint', 'Name...', 'Nombre...'), ('shared', 'Everybody sees it', 'La vemos todos'), ('private', 'Only I see it', 'Solo la veo yo'),
    ('save', 'Save', 'Guardar'), ('cancel', 'Leave it', 'Dejarlo'), ('delete', 'Take it off', 'Quitar la marca'), ('editor.tip', 'Click on the map to put it somewhere else.', 'Haz clic en el mapa para ponerla en otro sitio.'),
    ('blank', 'Nobody has been here yet. The map draws itself as you walk.', 'Aquí no ha estado nadie todavía. El mapa se dibuja solo según andáis.'), ('marks.none', 'No marks yet. Right click on the map, or Shift+M where you stand.', 'Aún no hay marcas. Clic derecho en el mapa, o Mayús+M donde estés.'),
    ('sites.none', 'Nothing found yet. What you find is written here by itself.', 'Aún no hay nada. Lo que encontréis se apunta aquí solo.'), ('blocks', '%s blocks', '%s bloques'), ('very_close', 'right here', 'aquí mismo'), ('elsewhere', '%s (%s)', '%s (%s)'),
    ('all', 'All places', 'Todos los lugares'),
    ('sight.village_plains', 'Village', 'Aldea'), ('sight.village_desert', 'Desert village', 'Aldea del desierto'), ('sight.village_savanna', 'Savanna village', 'Aldea de la sabana'), ('sight.village_snowy', 'Snowy village', 'Aldea nevada'), ('sight.village_taiga', 'Taiga village', 'Aldea de la taiga'),
    ('sight.pillager_outpost', 'Pillager outpost', 'Puesto de saqueadores'), ('sight.mansion', 'Woodland mansion', 'Mansión del bosque'), ('sight.monument', 'Ocean monument', 'Monumento oceánico'), ('sight.stronghold', 'Stronghold', 'Fortaleza del End'), ('sight.ancient_city', 'Ancient city', 'Ciudad antigua'),
    ('sight.trial_chambers', 'Trial chambers', 'Cámaras de desafío'), ('sight.desert_pyramid', 'Desert pyramid', 'Pirámide del desierto'), ('sight.jungle_pyramid', 'Jungle temple', 'Templo de la jungla'), ('sight.mage_tower', "Mage's tower", 'Torre de mago'), ('sight.igloo', 'Igloo', 'Iglú'), ('sight.swamp_hut', "Witch's hut", 'Cabaña de bruja'),
    ('sight.fortress', 'Nether fortress', 'Fortaleza del Nether'), ('sight.bastion_remnant', 'Bastion', 'Bastión en ruinas'), ('sight.end_city', 'End city', 'Ciudad del End'),
): TEXTS[M + k] = (en, es)
TEXTS['law.dragon_realms.plan.far.portal'] = ('%s · its spot on this side: %s m', '%s · a este lado cae a %s m')
