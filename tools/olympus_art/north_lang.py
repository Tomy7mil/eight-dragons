"""What the gods of the North are called and what they say, in English and Spanish. lang.py puts it beside the rest."""

BOSS = dict(garm=('Garm', 'Garm'), loki=('Loki', 'Loki'), thor=('Thor', 'Thor'), odin=('Odin', 'Odín'))
SONG = dict(garm=('Lay of Garm', 'Balada de Garm'), loki=('Lay of Loki', 'Balada de Loki'), thor=('Lay of Thor', 'Balada de Thor'), odin=('Lay of Odin', 'Balada de Odín'))
VERSE = dict(
    garm=('“They gave him a chain and a door, and nobody told him for how long.”', '«Le dieron una cadena y una puerta, y nadie le dijo hasta cuándo.»'),
    loki=('“If he swears it, count your fingers.”', '«Si te lo jura, cuéntate los dedos.»'),
    thor=('“First came the laughter, and behind it the storm.”', '«Primero llegó la risa, y detrás venía la tormenta.»'),
    odin=('“He asked for a night’s shelter, and he already knew how it would end.”', '«Pidió techo para una noche, y ya sabía cómo iba a acabar.»'))
MOB = dict(hel_draugr=('Dead of Hel', 'Muerto de Hel'), einheri=('Einheri', 'Einheri'), odin_wolf=("Odin's Wolf", 'Lobo de Odín'))
PET = dict(hel_draugr='Muerto de Hel petrificado', einheri='Einheri petrificado', odin_wolf='Lobo de Odín petrificado')

BOOK = dict(
    garm=(('The hound at the door of Hel', 'He is chained before the cave where those go who did not die in battle. He has smelt every one of them pass, and none has ever come back to scratch his ears.', 'Gnipahellir, in the valleys of souls of the Aether.',
           'His chain sweeps all around him, but it cannot reach whoever is right beside him. If it nails you to a stake, strike the stake.\n\nWhen he goes under the ground, watch the hump: he comes out where it stops. At half of his life the chain breaks, and then he runs.\n\nWhoever gave bread to the poor finds a loaf for him too: use it on him and he will lie down to listen.'),
          ('El perro a la puerta de Hel', 'Está encadenado ante la cueva adonde van los que no murieron en combate. Ha olido pasar a cada uno de ellos, y ninguno ha vuelto para rascarle las orejas.', 'Gnipahellir, en los valles de ánimas del Éter.',
           'Su cadena barre todo a su alrededor, pero no alcanza a quien está pegado a él. Si te clava a una estaca, golpea la estaca.\n\nCuando se meta bajo tierra, sigue el bulto: sale donde se detiene. A media vida se rompe la cadena, y entonces corre.\n\nQuien dio pan a los pobres encuentra también una hogaza para él: dásela con clic derecho y se echará a escuchar.')),
    loki=(('The one who changes his face', 'He got the gods into every trouble they had, and out of most of them. For the last one they tied him to three stones under the ground, with a serpent above his face. His wife Sigyn holds a bowl over him. When she goes to empty it, the earth shakes.', 'The Cave of Bonds, under dark forests, pale gardens and swamps. Three standing stones mark the way down.',
           'Of four Lokis, only the true one casts a shadow and holds the knife in his right hand. Strike him and the others break.\n\nAs a salmon a fishing rod catches him. As a falcon he dives along the line on the floor. As a fly you hear him before he stands behind you.\n\nOnly the smoke with a mark on the floor hurts. If he takes the edge off your weapon, three blows bring it back. And lead him to where the venom drips: nobody fears it more than he does.'),
          ('El que cambia de cara', 'Metió a los dioses en todos los líos que tuvieron, y los sacó de casi todos. Por el último lo ataron a tres piedras bajo tierra, con una serpiente sobre la cara. Su mujer, Sigyn, sostiene un cuenco sobre él. Cuando va a vaciarlo, tiembla la tierra.', 'La Cueva de las Ataduras, bajo bosques oscuros, jardines pálidos y pantanos. Tres piedras en pie señalan la bajada.',
           'De cuatro Lokis, solo el de verdad da sombra y lleva el cuchillo en la mano derecha. Golpéalo y los demás se rompen.\n\nDe salmón, lo pesca una caña. De halcón, cae por la línea del suelo. De mosca, lo oyes antes de tenerlo detrás.\n\nSolo hace daño el humo que tiene marca en el suelo. Si le quita el filo a tu arma, tres golpes te lo devuelven. Y llévalo adonde gotea el veneno: nadie lo teme más que él.')),
    thor=(('The friend of men', 'Son of Odin and of the Earth. He drives over the clouds behind two goats, eats them for supper, and wakes them in the morning with his hammer. When it thunders, farmers sleep well: he is on their side of the fence.', 'Bilskirnir, on windswept hills, stony shores and taigas. Look for the lightning rods.',
           'The hammer goes out and comes back along the same line. Strike it in the air and it falls: he has to fight with his fists until he picks it up.\n\nEvery row of lightning has a gap. The chariot crosses the yard three times. At the end he takes nine steps, and the last one is the big one.\n\nIf nobody is hit for a while he laughs, because he likes you. That is the moment.'),
          ('El amigo de los hombres', 'Hijo de Odín y de la Tierra. Cruza las nubes en un carro tirado por dos machos cabríos, se los cena, y por la mañana los despierta con el martillo. Cuando truena, los campesinos duermen tranquilos: está de su lado de la valla.', 'Bilskírnir, en colinas ventosas, costas rocosas y taigas. Busca los pararrayos.',
           'El martillo va y vuelve por la misma línea. Dale en el aire y caerá: tendrá que pelear a puñetazos hasta que lo recoja.\n\nEn cada fila de rayos hay un hueco. El carro cruza el patio tres veces. Al final da nueve pasos, y el último es el grande.\n\nSi nadie recibe un golpe en un buen rato, se ríe, porque le caes bien. Ese es el momento.')),
    odin=(('The wanderer', 'He gave an eye for one drink from the well of wisdom, and hung nine nights from a tree to learn to write. He knows how the world ends. He gathers the best for that day, and he wants to see whether you are one of them.', 'Valhalla, on snowy plains and in old taigas, under an ash that can be seen from far away.',
           'Gungnir never misses. Break the sign that floats beside you, or put a stone between him and you.\n\nRead what he writes: over the wave you jump, into the house you go, from the fire you run, between the branches you stand. At the end he writes three, and you have to remember them.\n\nOne raven falls where you will be, the other where you were. Come from the side of the eye he gave: there he does not see the blows.'),
          ('El caminante', 'Dio un ojo por un solo trago del pozo de la sabiduría, y colgó nueve noches de un árbol para aprender a escribir. Sabe cómo acaba el mundo. Reúne a los mejores para ese día, y quiere ver si tú eres de ellos.', 'El Valhalla, en llanuras nevadas y taigas antiguas, bajo un fresno que se ve desde muy lejos.',
           'Gungnir nunca falla. Rompe el signo que flota a tu lado, o pon una piedra entre él y tú.\n\nLee lo que escribe: la ola se salta, en la casa se entra, del fuego se huye, y entre las ramas se espera. Al final escribe tres, y tienes que recordarlos.\n\nUn cuervo cae donde vas a estar, el otro donde estabas. Acércate por el lado del ojo que dio: por ahí no ve venir los golpes.')))

ITEMS = dict(
    edda=('Edda', 'Edda', '“Listen, you who sit by the fire: this is how it was told to me.”', '«Escuchad los que estáis junto al fuego: así me lo contaron a mí.»'),
    hel_rime=('Rime of Hel', 'Escarcha de Hel', 'It does not melt in the hand. The hand gets used to it.', 'No se derrite en la mano. Es la mano la que se acostumbra.'),
    silver_arm_ring=('Silver Arm Ring', 'Brazalete de plata', 'Oaths were sworn on it, and debts were paid with it.', 'Sobre él se juraba, y con él se pagaba.'),
    mjolnir=('Mjölnir', 'Mjölnir', 'The handle came out short. Nobody has complained to its owner.', 'El mango salió corto. Nadie se ha quejado ante su dueño.'),
    gungnir=('Gungnir', 'Gungnir', 'What it is sworn at, it finds.', 'Lo que se le promete, lo encuentra.'),
    gleipnir=('Gleipnir', 'Gleipnir', 'The last links of a chain that held for a very long time.', 'Los últimos eslabones de una cadena que aguantó muchísimo tiempo.'),
    draupnir=('Draupnir', 'Draupnir', 'Gold that weeps silver.', 'Oro que llora plata.'),
    loki_shoes=("Loki's Shoes", 'Zapatos de Loki', 'They have run away from everybody at least once.', 'Han huido de todo el mundo al menos una vez.'))
POWER = dict(
    mjolnir=[('Right click: throw it, and it comes back to your hand', 'Clic derecho: lánzalo, y vuelve a tu mano'), ('Sneak + right click: hallow your people. It heals them, cleans them of ills and protects them', 'Agachado + clic derecho: consagra a los tuyos. Los cura, les quita los males y los protege')],
    gungnir=[('Right click: it goes for whoever you look at and does not miss', 'Clic derecho: va a por quien miras y no falla'), ('Sneak + right click: cast it over a host. Everybody in front is marked and weakened', 'Agachado + clic derecho: lánzala sobre toda una hueste. Los que tengas delante quedan marcados y débiles')],
    gleipnir=[('Right click: chains whoever you look at to their place for 8 s. It only slows bosses down', 'Clic derecho: encadena a su sitio durante 8 s a quien miras. A los jefes solo los frena'), ('Its blows slow down', 'Sus golpes ralentizan')],
    draupnir=[('One of every nine enemies leaves you silver', 'Uno de cada nueve enemigos te deja plata'), ('Every ninth day eight silver arm rings drip from it', 'Cada nueve días gotea ocho brazaletes de plata'), ('Luck, and a little armour', 'Suerte y algo de armadura')],
    loki_shoes=[('You run faster, and also over water', 'Corres más, y también sobre el agua'), ('Badly hurt you leave a reflection that they strike instead of you', 'Si te hieren de gravedad, dejas un reflejo y lo golpean a él')])
STONE = dict(runestone=(('Runestone', 'Runestone'), ('Piedra rúnica', 'de piedra rúnica')))

SAY = dict(
    garm=dict(free=('The chain breaks.', 'La cadena se rompe.'), bread=('He smells the bread, lies down, and listens.', 'Huele el pan, se echa y escucha.')),
    loki=dict(faces=('And now, which of us is it?', '¿Y ahora cuál de nosotros es?'), venom=('The bowl is full!', '¡El cuenco está lleno!'), caught=('All right, all right. You have me.', 'Vale, vale. Me has pillado.'),
              phase2=('You are more fun than my family.', 'Eres más entretenido que mi familia.'), phase3=('Look where you put your feet.', 'Mira dónde pones los pies.'), end=('Well played. Do not tell anybody.', 'Bien jugado. No se lo cuentes a nadie.')),
    thor=dict(laugh=('Ha! Nobody has danced like that since the giants!', '¡Ja! ¡Nadie bailaba así desde los gigantes!'), fists=('Then with these!', '¡Pues con estas!'), back=('It always comes back.', 'Siempre vuelve.'),
              phase2=('One hole tighter!', '¡Un agujero más!'), phase3=('Nine steps. Count them.', 'Nueve pasos. Cuéntalos.'), end=('A good fight! Come and eat with us.', '¡Buena pelea! Ven a cenar con nosotros.')),
    odin=dict(saga=('Remember what I write.', 'Recuerda lo que escribo.'), spoilt=('So you can read.', 'Así que sabes leer.'), phase2=('Come, Sleipnir.', 'Ven, Sleipnir.'), phase3=('Let us see what you remember.', 'Veamos qué recuerdas.'), end=('There will be a place for you at my table.', 'Habrá un sitio para ti en mi mesa.')))

SUBTITLES = {
    'garm.howl': ('Garm howls', 'Garm aúlla'), 'garm.growl': ('Garm growls', 'Garm gruñe'), 'garm.chain': ('A chain rattles', 'Suena una cadena'), 'garm.chain_break': ('A chain breaks', 'Se rompe una cadena'),
    'loki.laugh': ('Loki laughs', 'Loki se ríe'), 'loki.cry': ('Loki cries out', 'Loki grita'), 'loki.snap': ('Fingers snap', 'Chasquido de dedos'), 'loki.buzz': ('A fly buzzes', 'Zumba una mosca'),
    'thor.laugh': ('Thor laughs', 'Thor se ríe'), 'thor.shout': ('Thor shouts', 'Thor grita'), 'thor.hammer': ('A hammer thunders', 'Retumba un martillo'), 'thor.throw': ('A hammer flies', 'Vuela un martillo'), 'thor.goats': ('Goats pull a chariot', 'Unos machos cabríos tiran de un carro'),
    'odin.horn': ('A horn calls', 'Suena un cuerno'), 'odin.raven': ('A raven croaks', 'Grazna un cuervo'), 'odin.rune': ('A sign is written', 'Se escribe un signo'), 'odin.spear': ('A spear strikes', 'Golpea una lanza'), 'odin.throw': ('A spear flies', 'Vuela una lanza')}

ADVANCEMENTS = dict(
    edda=('By the Fire', 'Open the Edda: the gods of the North are in it', 'Junto al fuego', 'Consigue la Edda: en ella están los dioses del Norte'),
    garm=('Bread for the Road', 'Beat Garm', 'Pan para el camino', 'Vence a Garm'), loki=('Which One Was It?', 'Beat Loki', '¿Cuál era?', 'Vence a Loki'), thor=('After the Thunder', 'Beat Thor', 'Después del trueno', 'Vence a Thor'),
    odin=('A Seat in the Hall', 'Beat Odin', 'Un sitio en el salón', 'Vence a Odín'), north_all=('Ragnarök Can Wait', 'Beat Garm, Loki, Thor and Odin', 'El Ragnarök puede esperar', 'Vence a Garm, Loki, Thor y Odín'))


def rest(t, ID):
    for w, lines in SAY.items():
        for k, (en, es) in lines.items(): t(f'say.{ID}.{w}.{k}', en, es)
    for k, (en, es) in SUBTITLES.items(): t(f'subtitles.{ID}.{k}', en, es)
    for k, (en, den, es, des) in ADVANCEMENTS.items(): t(f'advancement.{ID}.{k}', en, es); t(f'advancement.{ID}.{k}.desc', den, des)
    b = lambda k, en, es: t(f'block.{ID}.{k}', en, es)
    b('polished_runestone', 'Polished Runestone', 'Piedra rúnica pulida'); b('polished_runestone_stairs', 'Polished Runestone Stairs', 'Escaleras de piedra rúnica pulida'); b('polished_runestone_slab', 'Polished Runestone Slab', 'Losa de piedra rúnica pulida')
    b('carved_beam', 'Carved Beam', 'Viga tallada'); b('pine_shingles', 'Pine Shingles', 'Tejas de pino'); b('pine_shingle_stairs', 'Pine Shingle Stairs', 'Escaleras de tejas de pino'); b('pine_shingle_slab', 'Pine Shingle Slab', 'Losa de tejas de pino')
    for k, en, es in (('geri', 'Geri', 'Geri'), ('freki', 'Freki', 'Freki')): t(f'entity.{ID}.odin_wolf.{k}', en, es)
    for k, en, es in (('figure', 'Apparition', 'Aparición'), ('lookalike', 'Somebody You Know', 'Alguien que conoces'), ('decoy', 'Reflection', 'Reflejo')): t(f'entity.{ID}.{k}', en, es)
    t(f'message.{ID}.loki.takes', 'Loki has the edge of your %s: three blows bring it back', 'Loki tiene el filo de tu %s: tres golpes te lo devuelven'); t(f'message.{ID}.loki.returns', 'The edge is yours again', 'El filo vuelve a ser tuyo'); t(f'message.{ID}.draupnir', 'Draupnir has dripped eight rings', 'Draupnir ha goteado ocho anillos')
    t(f'book.{ID}.edda.intro', 'Four names from the North, told by the fire on long nights.\n\nEach one waits in their place, somewhere in the world, for somebody worth the trouble. They are not killed: they are shown what you can do.\n\nWhoever does it can call them again: write their lay, lay it on the Altar of the Gods and pay with obols. Touch a medal to read about it.',
      'Cuatro nombres del Norte, contados junto al fuego en las noches largas.\n\nCada uno espera en su sitio, en algún lugar del mundo, a alguien que merezca la pena. No se les mata: se les demuestra lo que uno vale.\n\nQuien lo consigue puede volver a llamarlos: escribe su balada, ponla en el Altar de los dioses y paga con óbolos. Toca una medalla para leer sobre ella.')
    j = lambda k, en, es: t(f'jei.{ID}.{k}', en, es)
    j('arm_ring', 'The warriors of Odin and the chests of the North have them, and Draupnir drips eight every ninth day. Each gives three silver ingots.', 'Los llevan los guerreros de Odín y los hay en los cofres del Norte, y Draupnir gotea ocho cada nueve días. De cada uno salen tres lingotes de plata.')
    j('edda', 'It tells where Garm, Loki, Thor and Odin live, how they fight and how to call them.', 'Cuenta dónde viven Garm, Loki, Thor y Odín, cómo pelean y cómo llamarlos.')
