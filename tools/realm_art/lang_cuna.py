"""Texts of small children: the basket that they arrive in, arms and shoulders, and what they are taught. This file comes after lang_bond, and changes some lines of it. Lines are said by men and women alike."""
TEXTS = {}
B = 'bond.dragon_realms.'


def one(key, en, es): TEXTS[B + key] = (en, es)


TEXTS['item.dragon_realms.moses_basket'] = ('Moses Basket', 'Moisés')
one('nest.of', "%s's Moses Basket", 'Moisés de %s')
one('nest.wait', 'Not yet: about %s minutes to go', 'Todavía no: faltan unos %s minutos')
one('nest.danger', 'Not now: something is after you', 'Ahora no: te están atacando')
one('nest.tip.wait', 'Somebody is on the way: about %s minutes', 'Alguien viene de camino: unos %s minutos')
one('nest.tip.use.wait', 'You decide when. Nothing happens by itself', 'Tú decides cuándo. No pasa nada por sí solo')
one('nest.tip.ready', 'Everything is ready', 'Todo está listo')
one('nest.tip.use.ready', 'Use it whenever you want your baby to be born', 'Úsalo cuando quieras que nazca tu bebé')
one('nest.tip.baby', 'Fast asleep', 'Duerme a pierna suelta')
one('nest.tip.use.baby', 'Use it to take it in your arms, or on a cradle', 'Úsalo para cogerlo en brazos, o en una cuna para acostarlo')
one('baby.ready', 'It can be any time now! %s and you have everything ready: use the Moses basket in your inventory whenever you like', '¡Ya puede ser! %s y tú lo tenéis todo listo: usa el moisés de tu inventario cuando quieras')
one('baby.ready.us', 'It can be any time now! Either of you can use the Moses basket in your inventory whenever you like', '¡Ya puede ser! Cualquiera de los dos puede usar el moisés de su inventario cuando quiera')
one('baby.ours.ready', 'whenever you like: use the Moses basket', 'cuando quieras: usa el moisés')
one('baby.news', '%s and you are going to be one more! In about %s minutes of play the Moses basket in your inventory will be ready, and you choose the moment', '¡%s y tú vais a ser uno más! Dentro de unos %s minutos jugando, el moisés de tu inventario estará listo, y el momento lo eliges tú')
one('child.carry', 'Take in your arms', 'Coger en brazos')
one('child.shoulders', 'Up on my shoulders', '¡Aúpa! A mis hombros')
one('child.carry.hint', 'or crouch and right-click on it', 'o agáchate y haz clic derecho sobre él')
one('child.down', 'Put down', 'Dejar en el suelo')
one('child.up', '%s is on your shoulders. To put down: crouch + right-click', '%s va a hombros. Para bajar: agacharse + clic derecho')
one('child.up.baby', '%s is in your arms. To put down: crouch + right-click', '%s va en brazos. Para dejar: agacharse + clic derecho')
one('child.nest', 'Into the Moses basket', 'Al moisés')
one('child.nest.hint', 'it travels in your inventory', 'viaja en tu inventario')
one('child.nest.far', '%s goes into the Moses basket: too far from home to be left alone', '%s va al moisés: está muy lejos de casa para quedarse a solas')
one('child.nest.danger', '%s goes into the Moses basket until this is over', '%s va al moisés hasta que pase el peligro')
one('child.none.learn', 'Still too small to learn. It will be able to as soon as it walks', 'Aún es muy peque para aprender. Podrá en cuanto ande')
one('child.lesson.more', '%s more today', 'hoy le caben %s más')
one('child.future', 'Best at: %s · will be: %s', 'Se le da mejor: %s · De mayor: %s')
one('lesson.rank', 'knows %s', 'sabe %s')
one('lesson.rank.double', 'knows %s · counts double with what you hold', 'sabe %s · con lo que llevas en la mano cuenta doble')
one('lesson.saw', '%s has watched you and learnt something: %s', '%s te ha mirado y ha aprendido algo: %s')
one('lesson.step.4', '%s is getting good at this: %s. If it goes on like that, it will be: %s', 'A %s se le empieza a dar bien: %s. Si sigue así, de mayor será: %s')
one('lesson.step.9', '%s has a real talent: %s. Calling: %s', '%s tiene verdadero talento: %s. Lo suyo es ser: %s')
one('lesson.step.15', '%s was born for this: %s. Nobody doubts it any more: %s', '%s nació para esto: %s. Ya nadie lo duda: %s')
for key, en, es, begin, end in (
        ('sword', 'The sword', 'La espada', ('Like this? And like this?', '¿Así? ¿Y así?'), ('I have won! You let me, I know. But I have won.', '¡He ganado! Me has dejado, ya lo sé. Pero he ganado.')),
        ('bow', 'The bow', 'El arco', ('Do I close one eye or both?', '¿Cierro un ojo o los dos?'), ('I aimed at the tree and hit the tree! Another tree.', '¡Apunté al árbol y le di al árbol! A otro árbol.')),
        ('mining', 'The pickaxe', 'El pico', ('Is there something in there? And in there?', '¿Hay algo ahí dentro? ¿Y ahí?'), ('This stone is for you. It is the prettiest one.', 'Esta piedra es para ti. Es la más bonita.')),
        ('cooking', 'Cooking', 'La cocina', ('Can I taste it now? And now?', '¿Puedo probarlo ya? ¿Y ahora?'), ('It is a soup. Well, it is a kind of soup.', 'Es una sopa. Bueno, es una especie de sopa.')),
        ('trade', 'Trading', 'El comercio', ('One for you, one for me, one for me...', 'Una para ti, una para mí, una para mí...'), ('I have sold you your own hat!', '¡Te he vendido tu propio gorro!')),
        ('stealth', 'Stealth', 'El sigilo', ('Shhh. I am not here.', 'Chist. Yo no estoy aquí.'), ('You did not see me! I was behind the curtain. My feet too.', '¡No me has visto! Estaba detrás de la cortina. Y mis pies también.'))):
    one(f'lesson.{key}', en, es); one(f'lesson.{key}.begin', *begin); one(f'lesson.{key}.end', *end); one(f'lesson.{key}.short', en.replace('The ', '').capitalize() + ' %s', es.split(' ')[-1].capitalize() + ' %s')
