"""What is said of The Void, and what it says itself. The red words are short: they have to be read while one is afraid."""
ID = 'dragon_void'
T = {
    'dimension.dragon_void.void': ('The Void', 'El Vacío'), 'biome.dragon_void.nothing': ('Nothing', 'Nada'), 'entity.dragon_void.the_void': ('The Void', 'The Void'), 'entity.dragon_void.husk': ('What it wore', 'Lo que llevaba puesto'), 'entity.dragon_void.crawler': ('Lost Hand', 'Mano perdida'), 'entity.dragon_void.shade': ('Somebody it has eaten', 'Alguien a quien se comió'),
    'itemGroup.dragon_void': ('The Void', 'The Void'), 'block.dragon_void.void_stone': ('Void Stone', 'Piedra del Vacío'), 'block.dragon_void.void_vein': ('Cracked Void Stone', 'Piedra del Vacío agrietada'), 'block.dragon_void.last_lamp': ('Last Lamp', 'Última lámpara'),
    'item.dragon_void.void_shard': ('Splinter of the Last Lock', 'Esquirla del último cerrojo'), 'item.dragon_void.last_star': ('Last Star', 'Última estrella'),
    'tooltip.dragon_void.shard.0': ('It is warm, and it beats', 'Está caliente, y late'), 'tooltip.dragon_void.shard.1': ('Hold right click: it takes you to The Void, with everybody within 16 blocks', 'Mantén clic derecho: te lleva ante The Void, con quien esté a menos de 16 bloques'), 'tooltip.dragon_void.shard.2': ('In there it brings you back', 'Allí dentro, te trae de vuelta'),
    'tooltip.dragon_void.star.0': ('Worn as a charm: a blow that would kill you leaves you with half your life', 'Puesta como amuleto: un golpe que te mataría te deja con media vida'), 'tooltip.dragon_void.star.1': ('It throws back whatever is near, and rests for twenty minutes', 'Aparta a los monstruos que tengas cerca, y descansa veinte minutos'), 'tooltip.dragon_void.star.2': ('It was at the bottom of its face, and it did not go out', 'Estaba en el fondo de su cara, y no se apagó'),
    'message.dragon_void.bed': ('Here nobody sleeps', 'Aquí no se duerme'),
    'message.dragon_void.omen': ('Zeus, Odin and Hondura were not your enemies: they were three locks. In three minutes something will come for you. Eat, heal and repair. Whoever is within %s blocks of you goes too.', 'Zeus, Odín y Hondura no eran tus enemigos: eran tres cerrojos. En tres minutos algo vendrá a por ti. Come, cúrate y repara. Quien esté a menos de %s bloques de ti irá también.'),
    'message.dragon_void.old': ('Zeus, Odin and Hondura were not your enemies: they were three locks. What they held back is waiting. Hold the splinter in your hand when you are ready.', 'Zeus, Odín y Hondura no eran tus enemigos: eran tres cerrojos. Lo que guardaban te está esperando. Usa la esquirla cuando estés listo.'),
    'message.dragon_void.left.120': ('Two minutes', 'Quedan dos minutos'), 'message.dragon_void.left.60': ('One minute', 'Queda un minuto'), 'message.dragon_void.beside': ('Something comes for %s. Step away if you do not want to go too', 'Algo viene a por %s. Aléjate si no quieres ir también'), 'message.dragon_void.waits': ('It waits until you are calm and healed', 'Espera a que estés a salvo y con vida'),
    'message.dragon_void.shard.hold': ('Hold it...', 'Mantenla...'), 'message.dragon_void.shard.back': ('Hold it to go back...', 'Mantenla para volver...'), 'message.dragon_void.shard.fight': ('Not in the middle of a fight, nor half dead', 'En mitad de una pelea no, ni medio muerto'),
    'message.dragon_void.fell': ('It has thrown you out, with everything you carry. The splinter leads there again, whenever you want.', 'Te ha echado, con todo lo que llevas. La esquirla te lleva otra vez, cuando quieras.'), 'message.dragon_void.edge': ('Down there is nothing', 'Ahí abajo no hay nada'), 'message.dragon_void.place': ('Nothing stays here: it will come back to you', 'Aquí nada se queda: volverá a ti'), 'message.dragon_void.star': ('The last star does not go out', 'La última estrella no se apaga'),
    'advancements.dragon_void.root.title': ('Three broken locks', 'Tres cerrojos rotos'), 'advancements.dragon_void.root.description': ('Come where nothing was before the first block', 'Llega a lo que había antes del primer bloque'), 'advancements.dragon_void.end.title': ('And the world went on', 'Y el mundo siguió'), 'advancements.dragon_void.end.description': ('Close The Void', 'Cierra The Void'),
}
# in red, over the sight
WORDS = {
    'omen0': ('WHAT HAVE YOU DONE', 'QUÉ HAS HECHO'), 'omen1': ('IT SEES YOU', 'TE ESTÁ VIENDO'), 'omen2': ('NOBODY IS AT THE DOOR', 'YA NO HAY NADIE EN LA PUERTA'),
    'wake0': ('THEY WERE NOT YOUR ENEMIES', 'NO ERAN TUS ENEMIGOS'), 'wake1': ('THEY WERE THE LOCK', 'ERAN EL CERROJO'), 'wake2': ('AND YOU HAVE OPENED', 'Y TÚ HAS ABIERTO'), 'name': ('THE VOID', 'THE VOID'), 'again': ('AGAIN', 'OTRA VEZ TÚ'),
    'phase2': ('I REMEMBER THEM ALL', 'YO LOS RECUERDO A TODOS'), 'phase3': ('DO NOT LOOK BEHIND YOU', 'NO MIRES ATRÁS'), 'phase5': ('EVERYTHING COMES BACK TO ME', 'TODO VUELVE A MÍ'), 'skin0': ('IT IS TOO TIGHT IN HERE', 'AQUÍ DENTRO NO QUEPO'),
    'skin1': ('THAT WAS ONLY THE SKIN', 'ESO SOLO ERA LA PIEL'), 'skin2': ('THIS IS ME', 'ESTE SOY YO'), 'tide': ('ONE LIGHT IS LEFT', 'QUEDA UNA LUZ'), 'pull': ('COME', 'VEN'), 'fell': ('NOT YET', 'TODAVÍA NO'),
    'falls0': ('NO', 'NO'), 'falls1': ('WHO WILL REMEMBER ME', 'QUIÉN SE ACORDARÁ DE MÍ'), 'falls2': ('YOU', 'TÚ'),
}
# the end
FINALE = {
    '0': ('The Void has closed.', 'El Vacío se ha cerrado.'), '1': ('Not with a lock this time.', 'Esta vez, sin cerrojo.'), '2': ('With somebody who came back.', 'Con alguien que volvió.'),
    '3': ('The worlds that it carried are lit again, very far up.', 'Los mundos que llevaba dentro vuelven a brillar, muy arriba.'), '4': ('If you look closely tonight, one of them has a light in the window.', 'Si te fijas bien esta noche, uno tiene luz en la ventana.'),
    'heroes': ('They went in', 'Entraron'), 'friends': ('They walked beside them', 'Caminaron a su lado'), 'family': ('They waited at home', 'Esperaban en casa'), 'numbers': ('What was left behind', 'Lo que quedó atrás'),
    'n0': ('%s days', '%s días'), 'n1': ('%s monsters', '%s monstruos'), 'n2': ('%s dragons', '%s dragones'), 'n3': ('%s gods and kings', '%s dioses y reyes'), 'n4': ('%s blocks on foot', '%s bloques a pie'), 'n5': ('%s deaths', '%s muertes'), 'n6': ('%s times "not yet"', '%s veces «todavía no»'),
    'one0': ('%s day', '%s día'), 'one1': ('%s monster', '%s monstruo'), 'one2': ('%s dragon', '%s dragón'), 'one3': ('%s god or king', '%s dios o rey'), 'one4': ('%s block on foot', '%s bloque a pie'), 'one5': ('%s death', '%s muerte'), 'one6': ('Once "not yet"', '%s vez «todavía no»'),
    'last0': ('And the world went on.', 'Y el mundo siguió.'), 'fin': ('THE END', 'FIN'), 'thanks': ('Eight Dragons', 'Eight Dragons'), 'skip': ('Hold Esc to skip', 'Mantén Esc para saltar'),
}


def all_():
    q = {**T, **{f'words.{ID}.{k}': v for k, v in WORDS.items()}, **{f'finale.{ID}.{k}': v for k, v in FINALE.items()}}
    return {k: v[0] for k, v in q.items()}, {k: v[1] for k, v in q.items()}
