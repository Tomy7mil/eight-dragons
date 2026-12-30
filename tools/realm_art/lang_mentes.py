"""What people say who think almost like players: in a fight, to a gesture, to the chat, about what there is around. {key: (english, spanish)}
Whoever speaks may be a man or a woman, and so may the player: no word here says which."""
TEXTS = {}
K = 'mind.dragon_realms.'


def many(key, *lines):
    """A list: one of them is said, the same one never twice in a row."""
    for i, (en, es) in enumerate(lines): TEXTS[f'{K}{key}.{i}'] = (en, es)


def one(key, en, es): TEXTS[K + key] = (en, es)


def talk(scene, *talks):
    """Two talk, in turns. %1$s is the name of the one who listens, %2$s that of the player."""
    for i, lines in enumerate(talks):
        for j, (en, es) in enumerate(lines): TEXTS[f'{K}talk.{scene}.{i}.{j}'] = (en, es)


# ---- the hands
many('hands.climb', ("Hang on, I'll build my way up.", "Espera, que subo poniendo tierra."), ("Some dirt and up I go. Classic.", "Un poco de tierra y para arriba. Un clásico."), ("Who put a wall here?", "¿Y quién ha puesto aquí una pared?"), ("Coming, coming! By the scenic route.", "¡Voy, voy! Por el camino bonito."))
many('hands.bridge', ("Don't look down, don't look down...", "No mires abajo, no mires abajo..."), ("A bridge and we're there.", "Un puentecito y listo."), ("Wait for me, I'm not made for jumping that!", "¡Esperad, que eso no lo salto!"), ("Dirt bridge. I'll take it back afterwards.", "Puente de tierra. Luego lo recojo."))
many('hands.drop', ("Down I go! Bucket ready!", "¡Allá voy! ¡Cubo preparado!"), ("I've done this a hundred times. Nearly all went well.", "He hecho esto cien veces. Casi todas bien."), ("Gangway!", "¡Paso!"))
many('hands.bucket', ("Did you see that? Tell me you saw that.", "¿Has visto eso? Dime que lo has visto."), ("Water never fails.", "El cubo de agua no falla nunca."), ("My heart nearly stopped.", "Casi se me para el corazón."), ("And not a scratch!", "¡Y ni un rasguño!"))

many('boat', ("There's no room in yours. I've got my own!", "En la tuya no quepo. ¡Llevo la mía!"), ("Out of the way, captain coming through!", "¡Paso, que voy!"), ("Row, row... why do I always row?", "Rema, rema... ¿Por qué siempre remo yo?"))

# ---- in a fight
many('fight.one', ("This one's mine!", "¡A por él!"), ("Here we go!", "¡Vamos allá!"), ("You from that side, me from this one!", "¡Tú por ahí y yo por aquí!"), ("Got your back!", "¡Te cubro la espalda!"), ("Let's go!", "¡Dale, dale!"))
many('fight.mine', ("%s: I'll take it!", "¡%s para mí!"), ("I'm on the %s, you take the other one!", "¡Yo con el de aquí, tú con el otro! (%s)"), ("%s on me. Leave it!", "%s viene a por mí. ¡Déjamelo!"), ("The %s first!", "¡Primero este! %s, ven aquí."))
many('fight.archer', ("%s with a bow! Don't stand still!", "¡%s con arco! ¡No te quedes en el sitio!"), ("I'm going for the one that shoots!", "¡Voy a por el que dispara!"), ("Behind something, they're shooting!", "¡A cubierto, que disparan!"), ("Zigzag, zigzag!", "¡En zigzag, en zigzag!"))
many('fight.creeper', ("Creeper! Back, back!", "¡Creeper! ¡Atrás, atrás!"), ("Not near the green one!", "¡Al verde ni acercarse!"), ("I'll hit it and run. You just run.", "Yo le doy y corro. Tú solo corre."))
many('fight.many', ("There are %s of them! Backs together!", "¡Son %s! ¡Espalda con espalda!"), ("%s! This is getting crowded!", "¡%s! ¡Aquí ya no cabe nadie más!"), ("Don't let them get around us, there are %s!", "¡Que no nos rodeen, que son %s!"))
many('fight.high', ("Up there! %s!", "¡Ahí arriba! ¡%s!"), ("%s in the air!", "¡%s por el aire!"))
many('fight.lead', ("%s, behind me!", "¡%s, detrás de mí!"), ("Out of there, %s! I'll hold it!", "¡Sal de ahí, %s! ¡Yo aguanto!"), ("Drink something, %s, I'll keep it busy!", "¡Bebe algo, %s, que yo lo entretengo!"))
# only for a boss
many('fight.boss', ("It's about to fall! Finish it!", "¡Que cae! ¡Remátalo tú!"), ("This one is yours, you've earned it!", "¡Este es tuyo, que te lo has ganado!"), ("Go on, bring the giant down!", "¡Venga, túmbalo tú!"))
many('fight.eat', ("One second, I need a bite!", "¡Un segundo, que como algo!"), ("Cover me, I'm eating!", "¡Cubridme, que estoy comiendo!"), ("Bread first, then the hitting.", "Primero el pan y luego los palos."))
many('fight.cover', ("Cover me, I'm low!", "¡Cúbreme, que voy fatal!"), ("I'm backing off a moment, hold on!", "¡Me aparto un momento, aguanta!"), ("One more like that and I'm down. Back in a second!", "Otra así y no lo cuento. ¡Ahora vuelvo!"))
many('fight.back', ("Back a bit... ouch.", "Un pasito atrás... ay."), ("That hurt. Let me breathe.", "Eso ha dolido. Dejadme respirar."), ("I'm off for a moment!", "¡Me retiro un momento!"))
many('dragon.fire', ("A fire dragon! Water and wind hurt it, and don't stand in front of the mouth!", "¡Es de fuego! ¡Le hacen daño el agua y el viento, y no te pongas delante de la boca!"), ("That one roasts you. Spread out, and at its flank!", "¡Ese te asa! ¡Separados y por los costados!"))
many('dragon.ice', ("An ice dragon! Fire and wind, and keep moving or it freezes you!", "¡Es de hielo! ¡Fuego y viento, y no pares o te congela!"), ("Cold breath. Don't get in line with it!", "¡Ese congela! ¡No te pongas en línea con él!"))
many('dragon.lightning', ("Lightning! Plant and earth weapons are good against it!", "¡Es de rayo! ¡Planta y tierra le van de miedo!"), ("Not together, it jumps from one to the other!", "¡No vayáis juntos, que el rayo salta!"))
many('dragon.water', ("A water dragon! Ice and lightning!", "¡Es de agua! ¡Hielo y rayo contra él!"), ("Out of the water, it's at home there!", "¡Fuera del agua, que ahí está en su casa!"))
many('dragon.plant', ("A plant dragon! Fire and ice!", "¡Es de planta! ¡Fuego y hielo!"), ("Don't let it root you to the spot!", "¡Que no te enraíce! ¡Muévete!"))
many('dragon.earth', ("An earth dragon! Water and plant!", "¡Es de tierra! ¡Agua y planta!"), ("When it stamps, jump!", "¡Cuando pisotee, salta!"))
many('dragon.wind', ("A wind dragon! Lightning and earth!", "¡Es de viento! ¡Rayo y tierra!"), ("Not near the edge, it blows you off!", "¡Lejos del borde, que te tira!"))

# ---- without words
many('greet.mate', ("Hey, hey!", "¡Ey, ey!"), ("Hello, hello!", "¡Hola, hola!"), ("Ha! I do that one better.", "¡Ja! A mí me sale mejor."), ("At your orders! Or not.", "¡A la orden! O no."))
many('greet.bob', ("Good day to you!", "¡Buenas!"), ("Well, what manners! Hello!", "¡Anda, qué saludo! ¡Hola!"), ("Is that how they greet where you come from? I like it.", "¿Así saludáis en tu tierra? Me gusta."), ("Ha ha, hello, hello.", "Jajaja, hola, hola."))
many('greet.wave', ("Hello there!", "¡Hola, hola!"), ("Hey! Over here!", "¡Ey! ¡Aquí!"), ("Good day!", "¡Buen día!"))
many('greet.cold', ("Hmph.", "Hum."), ("To you I say nothing.", "A ti ni agua."), ("Save it.", "Ahórratelo."))
many('hop', ("Woohoo!", "¡Yuju!"), ("Bet you can't get higher than me!", "¡A que no saltas más que yo!"), ("What are we celebrating?", "¿Qué celebramos?"), ("One, two, three!", "¡Una, dos y tres!"))
many('hop.dull', ("You'll make me dizzy.", "Me estás mareando."), ("I'm tired just looking at you.", "Me canso solo de verte."), ("My knees are not what they were.", "Mis rodillas ya no están para eso."))
many('nod.yes', ("Yes. Yes, yes.", "Sí. Sí, sí."), ("We agree, then.", "Pues estamos de acuerdo."), ("Exactly.", "Eso digo yo."))
many('nod.no', ("No? All right, no.", "¿No? Pues no."), ("I didn't say anything!", "¡Si no he dicho nada!"), ("What did I do now?", "¿Y ahora qué he hecho?"))

# ---- time to spare
many('idle.lean', ("Don't mind me, I'm holding up the wall.", "Tú sigue, que yo sujeto la pared."), ("Call me when we leave.", "Avisa cuando nos vayamos."), ("I'll be here.", "Aquí estoy, ¿eh?"))
many('idle.sit', ("Ahh. My feet.", "Aaay. Mis pies."), ("I'm sitting down a moment.", "Me siento un ratito."), ("Take your time, really.", "Tú tranqui, no hay prisa."), ("Here one is well.", "Aquí se está de maravilla."))
many('idle.flower', ("What a pretty one.", "Qué bonita es esta."), ("Does this one have a name?", "¿Y esta cómo se llama?"), ("It smells of my grandmother's garden.", "Huele al patio de mi abuela."))
many('idle.pet', ("Who's a good one? You are!", "¿Quién es una cosita buena? ¡Tú!"), ("Can we keep it?", "¿Nos lo quedamos?"), ("Look, it likes me!", "¡Mira, le caigo bien!"))
many('idle.drill', ("One, two, and turn.", "Uno, dos, y giro."), ("Can't let the arm go rusty.", "Que no se me oxide el brazo."), ("Like this. No, like this.", "Así. No, así."))
many('idle.read', ("Where was I...", "¿Por dónde iba...?"), ("This chapter is good.", "Este capítulo está bien."), ("Don't tell me how it ends.", "No me cuentes el final."))
many('idle.carve', ("It's going to be a horse. Or a sheep.", "Va a ser un caballo. O una oveja."), ("Almost a spoon.", "Ya es casi una cuchara."))
many('idle.count', ("...eleven, twelve... I've lost count.", "...once, doce... Ya me he perdido."), ("There's one missing. There's always one missing.", "Falta una. Siempre falta una."))
many('idle.pray', ("A moment.", "Un momentito."), ("For all of us.", "Por todos nosotros."))
many('idle.dance', ("Tra la la...", "Tra-la-la..."), ("Come on, nobody is looking!", "¡Venga, que no mira nadie!"))
many('idle.view', ("Nice place for a house.", "Buen sitio para una casa."), ("Look how far one can see from here.", "Mira hasta dónde se ve desde aquí."), ("And to think there are people who never leave home.", "Y pensar que hay gente que no sale de casa."))
many('idle.stroll', ("Let's see what there is over here.", "A ver qué hay por aquí."), ("I'm stretching my legs.", "Estiro un poco las piernas."))
many('idle.hop', ("I'm bored, can you tell?", "Me aburro, ¿se nota?"), ("Are we going or not?", "¿Nos vamos o qué?"), ("If I stand still I fall asleep.", "Es que si paro, me duermo."))
many('idle.snack', ("Just a bite.", "Un bocadito y ya."), ("Do you want some? Too late.", "¿Quieres? Tarde."))

# ---- one hand washes the other
many('give.food', ("You've got nothing left to eat. Here: %s.", "No te queda comida. Toma: %s."), ("Catch! %s. And chew.", "¡Ahí va! %s. Y mastica."), ("Half of mine is yours: %s.", "La mitad de lo mío es tuyo: %s."), ("Eat something, you're pale. %s.", "Come algo, que estás en los huesos. %s."))
many('give.food.none', ("I'm hungry too, and I've got nothing left.", "Yo también tengo hambre, y no me queda nada."), ("The bag is empty. Shall we hunt something?", "La mochila está vacía. ¿Cazamos algo?"), ("Not a crumb. We should have bought bread.", "Ni una miga. Teníamos que haber comprado pan."))
many('give.arrows', ("You're out of arrows. Take these.", "Te has quedado sin flechas. Toma unas."), ("A bow without arrows is a stick. Catch!", "Un arco sin flechas es un palo. ¡Ahí van!"))
many('give.torches', ("You can't see a thing without torches. Take some.", "Sin antorchas no se ve ni torta. Toma."), ("Here, light. I'd like to see where I step.", "Toma, luz. Que me gusta ver dónde piso."))
many('give.tool', ("Did it break? Take mine: %s.", "¿Se te ha roto? Toma lo mío: %s."), ("%s, second hand, but it works.", "%s de segunda mano, pero va."))
many('give.dug', ("There you are!", "¡Aquí tienes!"), ("Fresh out of the rock.", "Recién sacado de la roca."), ("Told you. Easy.", "Lo que yo decía: chupado."))
many('give.potion', ("Drink this. Down in one.", "Bébete esto. De un trago."), ("My last one, so make it count.", "Es de lo último que llevo, aprovéchala."))
many('give.potion.none', ("I haven't got a single potion left.", "No me queda ni una poción."), ("No potions. A bandage and patience.", "Pociones, nada. Una venda y paciencia."))
many('ask.food', ("Have you got anything to eat to spare? Throw it over.", "¿Te sobra algo de comer? Tíramelo."), ("I'm all in. Any food?", "Estoy sin fuerzas. ¿Tienes algo de comida?"))
many('caught', ("%s! Thanks, I'll keep it for you.", "¡%s! Gracias, te lo guardo."), ("In the bag it goes.", "A la mochila va."), ("Got it! Good hands, eh?", "¡Pillado! Qué reflejos, ¿eh?"), ("For me? Well, thanks.", "¿Para mí? Pues gracias."))
many('caught.full', ("I haven't got room for anything else!", "¡No me cabe nada más!"), ("The bag is about to burst.", "La mochila está a reventar."))
many('caught.gear', ("%s! Now we're talking!", "¡%s! ¡Esto ya es otra cosa!"), ("Is it really for me? How does it look?", "¿De verdad es para mí? ¿Qué tal me queda?"), ("%s... I'm not giving this back.", "%s... Esto no te lo devuelvo."))
many('caught.food', ("Just what I needed.", "Justo lo que me hacía falta."), ("You've saved my life. Well, my belly.", "Me has salvado la vida. Bueno, la tripa."))
many('caught.back', ("And you keep my old one: %s.", "Y tú quédate con lo viejo: %s."))

# ---- what they notice
many('see.armour', ("Look at that! What an armour!", "¡Pero bueno! ¡Menuda armadura!"), ("Now you look like somebody important.", "Ahora sí que pareces alguien importante."), ("Turn around, let me see. Very nice.", "Date la vuelta, a ver. Muy bien, muy bien."))
many('see.bare', ("Are you going out like that? Without armour?", "¿Vas a salir así? ¿Sin armadura?"), ("Put something on, a skeleton will make a sieve of you.", "Ponte algo, que un esqueleto te hace más agujeros que a un colador."))
many('see.weapon', ("%s? Can I hold it? Just a moment.", "¿%s? ¿Me lo dejas? Solo un momento."), ("With that in your hand I walk behind you, gladly.", "Con eso en la mano, yo voy detrás tan a gusto."), ("%s... Where does one get such a thing?", "%s... ¿Y eso de dónde sale?"))
many('see.level', ("So much experience! Spend it on something good.", "¡Cuánta experiencia llevas! Gástala en algo bueno."), ("Time to visit an enchanting table.", "Yo que tú buscaba una mesa de encantamientos."))
many('see.worn', ("That's about to break: %s.", "Eso está a punto de romperse: %s."), ("Mend it before it leaves you stranded. %s.", "Arréglalo antes de que te deje a medias. %s."))
many('see.done', ("«%s»! That deserves a feast!", "¡«%s»! ¡Eso hay que celebrarlo!"), ("Well done! «%s», no less.", "¡Enhorabuena! «%s», ahí es nada."), ("«%s»? I'm still waiting for mine.", "¿«%s»? Yo todavía estoy en ello."))
many('see.broke', ("There goes the %s.", "Adiós, %s. Fuiste útil."), ("It has done its duty. We'll make another.", "Ha cumplido. Hacemos otro y listo."))
many('see.fell', ("That was quite a thud!", "¡Menudo porrazo!"), ("Did the ground come up or did you go down?", "¿Ha subido el suelo o has bajado tú?"), ("The stairs were over there.", "Las escaleras estaban por el otro lado."))
many('see.burnt', ("Into the water, quick!", "¡Al agua, corre!"), ("It smells of roast in here...", "Aquí huele a barbacoa..."))
many('see.ore', ("%s! No! Really?", "¡%s! ¡No me digas!"), ("There, there, there! What a find!", "¡Ahí, ahí, ahí! ¡Menudo hallazgo!"), ("Careful, look around it for more.", "Cuidado, mira alrededor, que habrá más."))
many('see.ore.greedy', ("%s! Halves, eh? Halves!", "¡%s! A medias, ¿eh? ¡A medias!"), ("One for you, one for me, one for me...", "Uno para ti, uno para mí, uno para mí..."))
many('see.builds', ("What is it going to be?", "¿Y esto qué va a ser?"), ("Leave me a room with a window.", "Déjame un cuarto con ventana, ¿eh?"), ("A bit more to the left. No, nothing, carry on.", "Un poco más a la izquierda. Nada, nada, tú sigue."))
many('see.built', ("It's coming along really well.", "Te está quedando muy bien."), ("And I thought it was going to be a henhouse. I take it back.", "Y yo que pensaba que era un gallinero. Lo retiro."), ("I'd live here.", "Yo aquí me quedaba a vivir."))
many('see.slew', ("%s: one less. What a blow!", "%s menos. ¡Vaya golpe!"), ("Remind me never to argue with you.", "Recuérdame que no discuta contigo."), ("Did you leave any for me?", "¿Me has dejado alguno?"))
many('shows.flower', ("For me? You'll make me blush.", "¿Para mí? Que me pongo como un tomate."), ("What a pretty one!", "¡Qué bonita!"))
many('shows.egg', ("Is that... a dragon's egg? Where is the mother?", "¿Eso es... un huevo de dragón? ¿Y la madre dónde está?"), ("Don't drop it. Don't even breathe near it.", "Que no se te caiga. Ni respires cerca."))
many('shows.treasure', ("Put that away, somebody might see it!", "¡Guarda eso, que nos van a ver!"), ("It shines so much that it hurts.", "Brilla tanto que duele."))
many('shows.awful', ("You eat that. I'd rather fast.", "Eso te lo comes tú. Yo prefiero ayunar."), ("How long has that been in your bag?", "¿Cuánto lleva eso en la mochila?"))
many('shows.food', ("That looks good.", "Eso tiene buena pinta."), ("Is it for sharing or just for showing off?", "¿Es para compartir o solo para dar envidia?"))
many('shows.food.hungry', ("Throw it over, I'm starving!", "¡Tíramelo, que tengo un hambre que no veo!"), ("If you don't want it... I do.", "Si no lo quieres... yo sí."))
many('shows.better', ("%s... better than mine. Will you give it to me?", "%s... Mejor que lo que llevo. ¿Me lo das?"), ("If you throw me that, I'll put it on right now.", "Si me lo tiras, me lo pongo ahora mismo."))
many('shows.gear', ("Not bad. Mine is better, but not bad.", "No está mal. Lo mío es mejor, pero no está mal."), ("Well kept. It shows.", "Bien cuidado. Se nota."))
many('shows.map', ("And where are we? Ah, you've got it upside down.", "¿Y nosotros dónde estamos? Ah, que lo tienes del revés."))

# ---- good eyes
many('ping.ore', ("%s! There!", "¡%s! ¡Ahí!"), ("Look over there: %s.", "Mira ahí: %s."), ("I see something... %s!", "Veo algo... ¡%s!"), ("Don't walk past that. %s.", "No te lo saltes. %s."))
many('ping.treasure', ("%s! Tell me I'm not dreaming!", "¡%s! ¡Dime que no estoy soñando!"), ("Stop! Nobody move! %s!", "¡Quietos! ¡Que nadie se mueva! ¡%s!"), ("%s, there, there!", "¡%s, ahí, ahí!"))
many('ping.chest', ("A chest! You open it, in case it bites.", "¡Un cofre! Ábrelo tú, por si muerde."), ("There's a chest over there!", "¡Ahí hay un cofre!"), ("Nobody has opened that one yet!", "¡Ese no lo ha abierto nadie todavía!"))
many('ping.spawner', ("A spawner! They come out of there!", "¡Un generador! ¡Salen de ahí!"), ("Careful, that thing breathes monsters!", "¡Ojo, que eso escupe monstruos!"))
many('ping.lava', ("Lava! Stop!", "¡Lava! ¡Para!"), ("Watch out, lava ahead!", "¡Cuidado, lava ahí delante!"), ("Not that way, it burns!", "¡Por ahí no, que quema!"))
many('ping.hole', ("Mind the hole!", "¡Cuidado con el agujero!"), ("It goes down a long way there!", "¡Que ahí hay una buena caída!"), ("Look at the ground!", "¡Mira al suelo!"))
many('wonder.pet', ("%s has a face of having done something.", "%s tiene cara de haber hecho algo."), ("How well brought up %s is.", "Qué bien se porta %s."))
many('wonder.animal', ("Staring at each other like that, you look related.", "Os miráis tan fijo que parecéis familia."), ("Are you going to eat it or give it a name?", "¿Te lo vas a comer o le vas a poner nombre?"))
many('wonder.portal', ("I'm not going through that first.", "Yo por ahí no paso delante."), ("It hums. I don't like things that hum.", "Zumba. No me gustan las cosas que zumban."))
many('wonder.enchant', ("Can you read those letters?", "¿Tú entiendes esas letras?"), ("One day I'll learn that.", "Algún día aprenderé eso."))
many('wonder.bed', ("Don't look at me like that, bed.", "No me mires así, cama."), ("Five minutes. Only five.", "Cinco minutitos. Solo cinco."))
many('wonder.books', ("So many books, and none about how to cook a potato.", "Tanto libro y ninguno de cocina."))
many('wonder.bees', ("Don't touch it. Seriously.", "No lo toques. En serio."), ("Honey, yes. Bees, no.", "Miel, sí. Abejas, no."))
many('wonder.music', ("Do you know anything cheerful?", "¿Te sabes algo alegre?"))
many('wonder.egg', ("Has it moved? I think it has moved.", "¿Se ha movido? Yo creo que se ha movido."), ("If it hatches, you change the nappies.", "Si nace, los pañales los cambias tú."))
many('wonder.lava', ("Pretty from afar.", "Bonita, pero de lejos."), ("If something falls in there, we don't go after it.", "Si se cae algo ahí, no volvemos a por ello."))
many('wonder.anvil', ("Mind your toes with that.", "Cuidado con los pies, que eso pesa."))
many('wonder.crying', ("That stone is crying. I don't ask why.", "Esa piedra llora. Yo no pregunto."))
many('wonder.fire', ("One could look at a fire for hours.", "Un fuego se puede mirar durante horas."))
many('wonder.sign', ("What does it say? I left my eyes at home.", "¿Qué pone? Desde aquí no lo leo."))

# ---- ideas
one('ask.how', "nod or shake your head, or write «yes» or «no»", "di que sí o que no con la cabeza, o escribe «sí» o «no»")
one('ask.yes', "You nod.", "Dices que sí.")
one('ask.no', "You shake your head.", "Dices que no.")
many('ask.late', ("Well, another time.", "Bueno, otro día será."), ("I'll take that as a no.", "Lo tomaré como un no."), ("Hello? Never mind.", "¿Hola? Nada, nada."))
many('no.ok', ("All right.", "Vale, vale."), ("As you like.", "Como quieras."), ("I only said it for the sake of saying it.", "Lo decía por decir."), ("No problem.", "Sin problema."))
many('idea.dig', ("Shall I dig it out?", "¿Lo pico yo?"), ("I'll get it out in no time. Yes?", "Eso lo saco yo en un momento. ¿Sí?"), ("Leave it to me?", "¿Me lo dejas a mí?"))
many('idea.camp', ("It's getting dark. Shall we camp here?", "Se hace de noche. ¿Acampamos aquí?"), ("My feet say that's enough for today. Shall I light a fire?", "Mis pies dicen que ya vale por hoy. ¿Enciendo un fuego?"), ("Good place to spend the night, isn't it?", "Buen sitio para pasar la noche, ¿no?"))
many('idea.cook', ("There's a fire and I've got raw meat. Shall I cook?", "Hay fuego y llevo carne cruda. ¿Cocino?"), ("Shall I roast something? I'm a good cook. More or less.", "¿Aso algo? Se me da bien. Más o menos."))
many('idea.wood', ("We're short of wood. Shall I fell that tree?", "Vamos cortos de madera. ¿Corto ese árbol?"), ("That tree is asking for it. Shall I?", "Ese árbol lo está pidiendo. ¿Voy?"))
many('idea.race', ("A race to that flag? On three!", "¿Una carrera hasta la bandera? ¡A la de tres!"), ("I bet I get there before you. Want to see?", "A que llego yo antes hasta allí. ¿Lo vemos?"), ("Last one there cooks tonight. Deal?", "El último hace hoy la cena. ¿Hecho?"))
many('idea.trip', ("Listen, I've heard of something worth the walk.", "Oye, me han hablado de algo que merece el paseo."), ("I've been thinking about where we could go.", "He estado pensando adónde podríamos ir."))
many('race.no', ("Are you scared? Kidding, kidding.", "¿Miedo? Que es broma, que es broma."), ("You know you would lose.", "Es que sabes que pierdes."))
many('race.yes', ("Done! To the flag!", "¡Hecho! ¡Hasta la bandera!"), ("You'll eat my dust!", "¡Vas a tragar polvo!"))
many('race.where', ("Here? There's no room to run.", "¿Aquí? Si no hay sitio para correr."))
one('race.go', "GO!", "¡YA!")
one('race.you', "You have won the race against %s!", "¡Has ganado la carrera a %s!")
one('race.me', "%s got there first.", "%s ha llegado antes.")
many('race.start', ("See you there!", "¡Nos vemos allí!"), ("Eat my dust!", "¡Adiós, tortuga!"), ("Ruuun!", "¡Correee!"))
many('race.ahead', ("Can't you go any faster?", "¿No corres más?"), ("I can't hear you, are you still there?", "No te oigo, ¿sigues ahí?"))
many('race.behind', ("Hey, no pushing!", "¡Eh, sin empujar!"), ("I've got a stone in my boot!", "¡Que llevo una piedra en la bota!"), ("Wait, that's cheating!", "¡Espera, eso es trampa!"))
many('race.lost', ("I let you win.", "Te he dejado ganar."), ("Again! That didn't count!", "¡Otra vez! ¡Esa no valía!"), ("Not bad... for today.", "No está mal... por hoy."), ("How you run! Who's chasing you?", "¡Cómo corres! ¿Quién te persigue?"))
many('race.won', ("Champion! Champion!", "¡Toma ya!"), ("Did you stop to pick flowers?", "¿Te has parado a coger flores?"), ("Dinner is on you!", "¡La cena la pagas tú!"))
many('race.off', ("And the race?", "¿Y la carrera?"), ("Well, let's call it a draw.", "Pues lo dejamos en empate."))
many('camp.lit', ("There. A fire makes any place a home.", "Ya está. Con un fuego, cualquier sitio es casa."), ("Come close, it warms.", "Arrímate, que calienta."), ("If you sleep, I'll keep watch.", "Si duermes, yo vigilo."))
many('camp.over', ("Good morning. I'll put the fire out.", "Buenos días. Apago el fuego y nos vamos."), ("Nobody has eaten us. Good night, then.", "No nos ha comido nadie. Una buena noche."))
many('camp.none', ("There's no good spot for a fire here.", "Aquí no hay buen sitio para un fuego."))

# ---- do you remember?
many('recall.slain', ("Here it was! %1$s. My legs are still shaking.", "¡Fue aquí! %1$s. Aún me tiemblan las piernas."), ("Do you remember the %1$s? It was right here.", "¿Te acuerdas? %1$s, justo aquí."))
many('recall.camp', ("We slept here, do you remember?", "Aquí acampamos, ¿te acuerdas?"), ("Our fire was here. And your snoring.", "Aquí hicimos fuego. Y aquí roncaste."))
many('recall.race', ("I won here. Or was it you?", "Aquí gané yo. ¿O fuiste tú?"), ("This is where the flag was. Rematch?", "Aquí estaba la bandera. ¿Revancha?"))

# ---- they read the chat
many('hear.order', ("on my way", "voy"), ("coming", "vooy"), ("ok", "vale"), ("done", "hecho"), ("got it", "oído"), ("right away", "ahora mismo"))
many('hear.yes', ("Yes?", "¿Sí?"), ("Tell me.", "Dime."), ("What?", "¿Qué pasa?"), ("I'm listening.", "Te escucho."))
many('hear.what', ("No idea, to be honest.", "Ni idea, la verdad."), ("Good question.", "Buena pregunta."), ("You're asking me?", "¿Y me lo preguntas a mí?"), ("I'd say yes. Or no.", "Yo diría que sí. O que no."))
many('hear.hello.mate', ("hello %s!", "¡hola, %s!"), ("Hi! Here I am.", "¡Buenas! Aquí ando."), ("Heeey", "Holaaa"), ("Hello, %s. All well?", "Hola, %s. ¿Todo bien?"))
many('hear.hello', ("Hello! A good day to you.", "¡Hola! Buenos días."), ("Good day!", "¡Muy buenas!"), ("Hello, hello.", "Hola, hola."), ("Good day. What brings you here?", "Buenas. ¿Qué te trae por aquí?"))
many('hear.hello.night', ("Good evening.", "Buenas noches."), ("Hello. Late to be out, isn't it?", "Hola. ¿No es tarde para andar por ahí?"), ("Good evening. You gave me a start!", "Buenas noches. ¡Qué susto!"))
many('hear.cold', ("I've got nothing to say to you.", "Contigo no tengo nada que hablar."), ("Hmph. You again.", "Hum. Otra vez tú."), ("Go and talk to somebody else.", "Vete a hablar con otro."))
many('hear.name', ("%s, at your service.", "%s, para servirte."), ("My name is %s. And yours?", "Me llamo %s. ¿Y tú?"))
many('hear.name.mate', ("%s! Have you hit your head?", "¡%s! ¿Te has dado un golpe en la cabeza?"), ("%s. Still. Since this morning.", "%s. Igual que esta mañana."))
many('hear.thanks', ("You're welcome!", "¡De nada!"), ("That's what we're here for.", "Para eso estamos."), ("Don't mention it.", "No hay de qué."), ("You'd do the same.", "Tú harías lo mismo."))
many('hear.sorry', ("It's nothing.", "No pasa nada."), ("Forgotten.", "Olvidado."), ("It happens to everybody.", "Nos pasa a todos."))
many('hear.bye', ("Goodbye! Take care.", "¡Hasta luego! Cuídate."), ("Go in peace.", "Ve con cuidado."), ("See you around.", "Nos vemos por aquí."))
many('hear.bye.mate', ("Goodbye? Don't leave me here, eh?", "¿Cómo que adiós? A mí no me dejes aquí."), ("See you later.", "Hasta luego."), ("Rest. I'll look after things.", "Descansa. Yo me quedo al cargo."))
many('hear.night', ("Good night. Mind the creepers.", "Buenas noches. Y cierra la puerta, que entran creepers."), ("Good night! Dream of dragons. Small ones.", "¡Buenas noches! Sueña con dragones. Pequeños."), ("Sleep well.", "Que descanses."))
many('hear.how.well', ("Very well! And you?", "¡Muy bien! ¿Y tú?"), ("I can't complain. Well, I can, but I won't.", "No me quejo. Bueno, sí, pero hoy no."), ("Fine. Hungry, but fine.", "Bien. Con hambre, pero bien."), ("In great shape!", "¡De maravilla!"))
many('hear.how.bad', ("So so.", "Regular."), ("I've had better days.", "He tenido días mejores."), ("Don't ask.", "No preguntes."))
many('hear.how.hurt', ("Everything hurts. Even my hair.", "Me duele todo. Hasta el pelo."), ("Badly. Got a potion?", "Fatal. ¿Tienes una poción?"), ("Alive, which is something.", "En pie, que ya es algo."))
many('hear.vitals', ("%s hearts out of %s.", "%s corazones de %s."), ("I've got %s of %s left.", "Me quedan %s de %s."))
many('hear.praise', ("You're too kind!", "¡Qué va, qué va! Bueno, un poco sí."), ("I know.", "Ya lo sé."), ("We make a good team.", "Hacemos buen equipo."), ("Say it again, louder.", "Repítelo más alto."))
many('hear.laugh', ("Ha ha ha!", "¡Jajajaja!"), ("I don't know what we're laughing at, but ha ha!", "No sé de qué nos reímos, pero ¡jajaja!"), ("What? What did I do?", "¿Qué? ¿Qué he hecho?"))
many('hear.joke', ("What does a creeper say at a party? Nothing, it leaves with a bang.", "¿Qué hace un creeper en una fiesta? Romper el hielo. Y la casa."), ("Why do skeletons not fight each other? They haven't got the guts.", "¿Por qué los esqueletos no se pelean? Porque no tienen agallas."), ("I knew one about a dragon, but it's too hot for you.", "Me sé uno de dragones, pero es que quema."), ("A zombie walks into an inn: 'Have you got anything fresh?' 'Only the waiter.'", "Entra un zombi en una taberna: «¿Tienen algo fresco?» «Solo el camarero.»"), ("What's a miner's favourite music? Rock.", "¿Qué música le gusta a un minero? El rock."), ("An enderman and I had a staring contest. I'm still running.", "Hice un concurso de miradas con un enderman. Todavía estoy corriendo."))
many('hear.love', ("I'm fond of you too, silly.", "Y yo a ti te tengo mucho cariño, anda."), ("Ah... don't say such things all of a sudden.", "Ay... No me digas esas cosas así, de golpe."), ("How much have you drunk?", "¿Tú cuánto has bebido?"))
many('hear.love.pair', ("And I love you.", "Y yo a ti."), ("Say it again.", "Dímelo otra vez."), ("And I you. More.", "Y yo a ti. Más."))
many('hear.hour.dawn', ("The sun is just coming up.", "Está amaneciendo."), ("Too early for questions.", "Demasiado pronto para preguntas."))
many('hear.hour.morning', ("Mid-morning. There's time for everything.", "Media mañana. Da tiempo a todo."), ("Still morning.", "Por la mañana todavía."))
many('hear.hour.noon', ("Noon. Time to eat, I say.", "Mediodía. Hora de comer, digo yo."))
many('hear.hour.evening', ("Afternoon. The sun is on its way down.", "Por la tarde. El sol ya va bajando."), ("Late enough to think about where we sleep.", "Hora de ir pensando dónde dormimos."))
many('hear.hour.dusk', ("It's getting dark. Let's not hang about.", "Está anocheciendo. No nos entretengamos."))
many('hear.hour.night', ("The hour of the zombies.", "La hora de los zombis."), ("Late. Very late.", "Tarde. Muy tarde."))
many('hear.where', ("In %s.", "En %s."), ("This is %s. Isn't it on your map?", "Esto es %s. ¿No sale en tu mapa?"))
many('hear.where.wild', ("%1$s, around %2$s, %3$s. More or less.", "%1$s, por %2$s, %3$s. Más o menos."), ("In the middle of nowhere: %1$s (%2$s, %3$s).", "En mitad de la nada: %1$s (%2$s, %3$s)."))
many('hear.bag', ("I've got %s.", "Llevo %s."))
many('hear.bag.more', ("I've got %s... and odds and ends.", "Llevo %s... y cuatro trastos más."))
many('hear.bag.none', ("Crumbs and hope.", "Migas y esperanza."), ("Nothing. You could give me something.", "Nada. Ya podías darme algo."))
many('hear.dance', ("Now you'll see!", "¡Ahora verás!"), ("Music, maestro!", "¡Música, maestro!"), ("Mind your feet!", "¡Cuidado con los pies!"))
many('hear.sit', ("Gladly.", "Con mucho gusto."), ("You don't have to tell me twice.", "No me lo digas dos veces."))
many('hear.plan', ("We could look for a cave. Or for a tavern.", "Podríamos buscar una cueva. O una taberna."), ("You lead, I complain. That's the plan.", "Tú decides y yo me quejo. Ese es el plan."), ("I'd get some better gear first.", "Yo primero conseguía mejor equipo."), ("Whatever you say, but with dinner.", "Lo que digas, pero con cena."))
many('hear.help.none', ("With what? I don't see anybody.", "¿Con qué? No veo a nadie."), ("I'm here! Who do I hit?", "¡Aquí estoy! ¿A quién le doy?"))
many('hear.attack.none', ("Who? Look at it and tell me.", "¿A quién? Míralo y dímelo."), ("There's nobody to hit here.", "Aquí no hay a quién pegar."))
many('hear.light.on', ("I'm already on it.", "Ya voy poniendo antorchas."))
many('hear.tired', ("Let me get my breath back first, I can barely stand.", "Déjame recuperar el aliento, que no me tengo en pie."), ("With these wounds? Give me a moment, or something to eat.", "¿Con estas heridas? Dame un momento, o algo de comer."))
many('hear.with', ("I'm with %s. Ask them to lend me to you.", "Yo voy con %s. Dile que me preste."), ("Gladly, if %s tells me to.", "Con gusto, si %s me lo dice."), ("%s gives the orders here. Well, mostly.", "Aquí manda %s. Bueno, casi siempre."))
many('hear.stranger', ("Are you talking to me?", "¿Me hablas a mí?"), ("I've got enough with my own things.", "Bastante tengo yo con lo mío."), ("You'd better ask the guard.", "Mejor pregúntale a la guardia."))

# ---- two who talk about what there is
talk('day',
     [("%1$s, what would you do with a hundred emeralds?", "%1$s, ¿qué harías tú con cien esmeraldas?"), ("Spend them.", "Gastármelas."), ("On what?", "¿En qué?"), ("By the time I decided, they'd be gone.", "Para cuando lo pensara, ya no quedarían.")],
     [("Do you think %2$s knows where we're going?", "¿Tú crees que %2$s sabe adónde vamos?"), ("Not a clue. But what style!", "Ni idea. ¡Pero con qué estilo!")],
     [("%1$s, have you counted how many cows we've passed?", "%1$s, ¿has contado cuántas vacas llevamos?"), ("I stopped at the ones that looked back.", "Paré cuando empezaron a mirarme ellas.")],
     [("If you could fly, where would you go?", "Si pudieras volar, ¿adónde irías?"), ("Over my neighbour's house. With a bucket.", "Encima de la casa de mi vecino. Con un cubo."), ("You're awful.", "Qué malas ideas tienes."), ("You haven't met him.", "Es que no lo conoces.")],
     [("%1$s, are your boots new?", "%1$s, ¿esas botas son nuevas?"), ("New to me.", "Para mí, sí."), ("I won't ask.", "No pregunto.")],
     [("I'd build a tower here.", "Yo aquí haría una torre."), ("You'd always build a tower.", "Tú harías una torre en todas partes."), ("Because one sees more from a tower.", "Porque desde una torre se ve más.")],
     [("Have you ever ridden a dragon?", "¿Tú has montado alguna vez en dragón?"), ("Once. In a dream. I fell off.", "Una vez. En sueños. Me caí.")],
     [("%1$s, a riddle: what is always ahead and never arrives?", "%1$s, una adivinanza: ¿qué está siempre delante y nunca llega?"), ("%2$s, when it's time to eat.", "%2$s, cuando toca cenar."), ("I was going to say tomorrow, but yours is better.", "Iba a decir «mañana», pero la tuya es mejor.")])
talk('night',
     [("Did you hear that?", "¿Has oído eso?"), ("What?", "¿El qué?"), ("Exactly. It's too quiet.", "Exacto. Demasiado silencio.")],
     [("%1$s, count the stars, it calms one.", "%1$s, cuenta estrellas, que relaja."), ("One, two... that one has moved.", "Una, dos... Esa se ha movido."), ("Walk faster.", "Anda más deprisa.")],
     [("The moon is square again.", "La luna está cuadrada otra vez."), ("It's always square.", "Siempre está cuadrada."), ("And doesn't it worry you?", "¿Y no te preocupa?")],
     [("I was told zombies don't bite if you don't move.", "Dicen que si no te mueves, los zombis no te muerden."), ("Who told you?", "¿Quién lo dice?"), ("Now that you ask... somebody with one arm.", "Ahora que lo pienso... uno con un solo brazo.")],
     [("If something comes, you take the left.", "Si viene algo, tú el de la izquierda."), ("And if only one comes?", "¿Y si solo hay uno?"), ("Then it was on the left.", "Pues ese era el de la izquierda.")])
talk('rain',
     [("What weather!", "¡Vaya día!"), ("It's good for the fields.", "Es bueno para el campo."), ("I'm not a field.", "Yo no soy un campo.")],
     [("%1$s, you're soaked.", "%1$s, vas chorreando."), ("Really? I hadn't noticed.", "¿No me digas? No me había dado cuenta.")],
     [("My boots are full of water.", "Tengo las botas llenas de agua."), ("Keep it, in case we get thirsty.", "Guárdala, por si luego hay sed.")],
     [("At home there would be soup now.", "En casa ahora habría sopa."), ("Don't talk about soup.", "No me hables de sopa."), ("With noodles.", "Con fideos."), ("I said stop!", "¡Que te calles!")])
talk('cave',
     [("It echoes in here.", "Aquí hay eco."), ("Echo, echo...", "Eco, eco..."), ("Sh! You'll wake something.", "¡Chist! Que despiertas a algo.")],
     [("How deep are we?", "¿A qué profundidad estamos?"), ("Enough for me not to like it.", "La suficiente para que no me guste.")],
     [("%1$s, you go first.", "%1$s, tú primero."), ("Why me?", "¿Por qué yo?"), ("Because I said it before you.", "Porque lo he dicho antes.")],
     [("I smell iron.", "Huelo a hierro."), ("Iron doesn't smell.", "El hierro no huele."), ("Then it's you.", "Pues entonces eres tú.")],
     [("They say you should never dig straight down.", "Dicen que nunca hay que picar justo debajo."), ("Who says so?", "¿Quién lo dice?"), ("Those who are still here.", "Los que siguen vivos.")])
talk('nether',
     [("It's warm here.", "Hace calor aquí."), ("Really? What gave it away?", "¿Sí? ¿En qué lo has notado?")],
     [("Don't lose sight of the portal.", "No pierdas de vista el portal."), ("What portal?", "¿Qué portal?"), ("%1$s, that isn't funny.", "%1$s, no tiene gracia.")],
     [("Do you think it ever rains here?", "¿Tú crees que aquí llueve alguna vez?"), ("Yes. Ghasts.", "Sí. Ghasts.")],
     [("I left bread in the bag this morning.", "Esta mañana metí pan en la mochila."), ("And?", "¿Y?"), ("Now it's toast.", "Ahora son tostadas.")])
talk('end', [("There's no sun, no moon, no anything.", "No hay ni sol, ni luna, ni nada."), ("And they all stare.", "Y todos te miran."), ("Look at the ground, %1$s. At the ground.", "Mira al suelo, %1$s. Al suelo.")])
talk('snow',
     [("I can't feel my nose.", "No me noto la nariz."), ("It's still there. Red, but there.", "Ahí sigue. Roja, pero sigue.")],
     [("A snowball fight?", "¿Una guerra de bolas de nieve?"), ("With you? You put stones in them.", "¿Contigo? Si les pones piedras dentro."), ("Once. It was once.", "Una vez. Fue una vez.")],
     [("How beautiful, all white.", "Qué bonito, todo blanco."), ("You say that because it's me who carries the blankets.", "Dices eso porque las mantas las llevo yo.")])
talk('desert',
     [("I've got sand where there shouldn't be any.", "Tengo arena hasta en las pestañas."), ("Think of the sea.", "Piensa en el mar."), ("The sea has sand too!", "¡El mar también tiene arena!")],
     [("Is that water over there?", "¿Eso de allí es agua?"), ("It's a cactus.", "Es un cactus."), ("A cactus with water.", "Un cactus con agua.")],
     [("%1$s, don't sit there.", "%1$s, no te sientes ahí."), ("Why not?", "¿Por qué?"), ("Cactus.", "Cactus."), ("Thank you.", "Gracias.")])
talk('forest',
     [("Which way is north?", "¿Dónde está el norte?"), ("Where the moss is.", "Donde hay musgo."), ("There's moss everywhere.", "Hay musgo por todas partes."), ("Then everything is north.", "Pues todo es norte.")],
     [("It smells good here.", "Qué bien huele aquí."), ("It's not me.", "Yo no he sido.")],
     [("I could live in a tree.", "Yo viviría en un árbol."), ("You wouldn't last until the first wind.", "No aguantabas ni el primer viento.")],
     [("Mushrooms! Can one eat these?", "¡Setas! ¿Estas se comen?"), ("All of them can be eaten. Some only once.", "Todas se comen. Algunas, solo una vez.")])
talk('sea',
     [("Can you swim, %1$s?", "¿Sabes nadar, %1$s?"), ("I know how not to sink.", "Sé no hundirme."), ("That's half of it.", "Eso ya es la mitad.")],
     [("I'd like a boat of my own.", "Me gustaría tener mi propio barco."), ("And what would you call it?", "¿Y cómo lo llamarías?"), ("«I Told You So».", "«Ya Te Lo Dije».")],
     [("The horizon is very straight.", "Qué recto es el horizonte."), ("Somebody must have built it.", "Alguien lo habrá construido.")])
talk('village',
     [("I could stay in a place like this.", "En un sitio así me quedaba yo."), ("Two days. Then you'd be bored.", "Dos días. Luego te aburres."), ("Three.", "Tres.")],
     [("Do they sell cakes here?", "¿Aquí venden pasteles?"), ("We've come for supplies.", "Venimos a por provisiones."), ("A cake is provisions.", "Un pastel es una provisión.")],
     [("Say hello, they're looking at us.", "Saluda, que nos miran."), ("They're looking at %2$s.", "Miran a %2$s."), ("As always.", "Como siempre.")])
talk('city',
     [("So many people!", "¡Cuánta gente!"), ("Hold on to your purse.", "Agárrate la bolsa."), ("It's empty.", "Si está vacía."), ("They don't know that.", "Eso ellos no lo saben.")],
     [("Have you seen the height of that wall?", "¿Has visto qué altura tiene la muralla?"), ("I've seen the price of the bread.", "Lo que he visto es el precio del pan.")],
     [("The guard is looking at me strangely.", "Ese guardia me mira raro."), ("He looks at everybody like that. Smile.", "Mira así a todo el mundo. Sonríe."), ("Now he's looking worse.", "Ahora me mira peor.")])
talk('hurt',
     [("%2$s doesn't look well.", "%2$s no tiene buena cara."), ("Have you got bandages?", "¿Llevas vendas?"), ("I've got bread.", "Llevo pan."), ("Bread will do.", "Pues pan.")],
     [("Tell %2$s to rest, you're the serious one.", "Dile a %2$s que descanse, que a ti te hace caso."), ("Me? Since when?", "¿A mí? ¿Desde cuándo?")])
talk('won',
     [("Did you see my last blow?", "¿Has visto mi último golpe?"), ("I had my eyes closed.", "Tenía los ojos cerrados."), ("In the middle of a fight?", "¿En plena pelea?"), ("It works for me.", "A mí me funciona.")],
     [("That was close.", "Por los pelos."), ("That was nothing.", "Eso no ha sido nada."), ("Your knees are knocking.", "Te castañetean las rodillas."), ("It's the cold.", "Es el frío.")],
     [("How many did you get, %1$s?", "¿Cuántos te has cargado, %1$s?"), ("I don't count.", "Yo no llevo la cuenta."), ("So fewer than me.", "O sea, menos que yo.")])

# ---- neighbours, when somebody is there to hear them
talk('folk',
     [("%1$s, have you seen the price of the bread?", "%1$s, ¿has visto a cómo está el pan?"), ("I've seen the size of it.", "Lo que he visto es lo que ha encogido."), ("Any day now they'll sell us the crumbs.", "Cualquier día nos venden las migas.")],
     [("My roof is leaking again.", "Me ha vuelto a salir una gotera."), ("Put a bucket under it.", "Pon un cubo."), ("The bucket leaks too.", "El cubo también gotea.")],
     [("I dreamt that I could fly.", "He soñado que volaba."), ("And then?", "¿Y luego?"), ("Then I woke up beside the bed.", "Luego me he despertado al lado de la cama.")],
     [("How is your back, %1$s?", "¿Qué tal la espalda, %1$s?"), ("It's still behind.", "Ahí detrás sigue.")],
     [("They say a dragon has been seen.", "Dicen que han visto un dragón."), ("They always say that.", "Eso lo dicen siempre."), ("This time my cousin says it.", "Esta vez lo dice mi primo."), ("Then it was a hen.", "Entonces era una gallina.")],
     [("Will you lend me the ladder?", "¿Me dejas la escalera?"), ("The one I lent you in spring?", "¿La que te dejé en primavera?"), ("Ah. So I've got it.", "Ah. Entonces la tengo yo.")],
     [("I'm going to bed early today.", "Hoy me acuesto pronto."), ("You said that yesterday.", "Eso dijiste ayer."), ("And I meant it.", "Y lo decía de verdad.")],
     [("Who is that one over there?", "¿Quién es la persona de ahí?"), ("%2$s, I think. Don't stare.", "%2$s, creo. No mires tanto."), ("I'm not staring. I'm observing.", "No miro. Observo.")],
     [("The neighbour's cock crows at midnight.", "El gallo del vecino canta a medianoche."), ("Tell him.", "Díselo."), ("I've told the cock. It doesn't listen.", "Se lo he dicho al gallo. No hace caso.")],
     [("Have you locked the door?", "¿Has cerrado la puerta?"), ("Three times.", "Tres veces."), ("And the window?", "¿Y la ventana?"), ("...I'll be right back.", "...Ahora vuelvo.")])
talk('folk.rain',
     [("It's raining cats and dogs!", "¡Está cayendo la mundial!"), ("My bones told me yesterday.", "Me lo dijeron ayer los huesos."), ("They could have told me too.", "Podían haberme avisado a mí también.")],
     [("And I with the washing out!", "¡Y yo con la ropa tendida!"), ("Well, that way it gets rinsed.", "Bueno, así se aclara.")])
talk('folk.night',
     [("I don't like being out so late.", "No me gusta andar por ahí tan tarde."), ("Then why are you out?", "¿Y por qué andas?"), ("To see why the others are.", "Para ver por qué andan los demás.")],
     [("Did you hear a noise?", "¿Has oído un ruido?"), ("It was my stomach.", "Ha sido mi tripa.")])
talk('folk.stranger',
     [("Look, %2$s has come.", "Mira, ha venido %2$s."), ("Straighten your shirt.", "Ponte bien la camisa."), ("What for?", "¿Para qué?"), ("In case they write a book about it.", "Por si luego escriben un libro.")],
     [("What does %2$s carry on the belt?", "¿Qué lleva %2$s en el cinto?"), ("Something that cost more than your house.", "Algo que cuesta más que tu casa.")],
     [("They say %2$s talks to dragons.", "Dicen que %2$s habla con los dragones."), ("And do they answer?", "¿Y contestan?"), ("With fire, I suppose.", "Con fuego, digo yo.")])

# ---- one alone with the player
many('alone.day', ("If you need anything, I'm right here.", "Si necesitas algo, aquí ando."), ("It's a good day for doing nothing.", "Hace un día estupendo para no hacer nada."), ("I've been humming the same song since yesterday.", "Llevo desde ayer con la misma canción en la cabeza."), ("One of these days I'll build myself a house. With a cellar.", "Un día de estos me hago una casa. Con bodega."), ("Do you ever stop?", "¿Tú no paras nunca?"))
many('alone.night', ("I don't like the dark. I'm only saying it.", "La oscuridad no me hace gracia. Lo digo y ya."), ("Stay close, eh?", "No te alejes mucho, ¿eh?"), ("With a bed we'd skip all this.", "Con una cama nos ahorrábamos todo esto."))
many('alone.rain', ("Let's look for a roof, my ideas are getting wet.", "Busquemos un techo, que se me mojan las ideas."), ("The rain doesn't bother me. The cold afterwards does.", "La lluvia no me molesta. El frío de después, sí."))
many('alone.cave', ("I'll put my foot where you put yours.", "Yo piso donde pises tú."), ("Remember the way back? I don't.", "¿Te acuerdas de por dónde se vuelve? Yo no."), ("There must be something good down here.", "Aquí abajo tiene que haber algo bueno."))
many('alone.nether', ("I don't like it here. Let's take what we want and go.", "Este sitio no me gusta. Cogemos lo que sea y nos vamos."), ("Don't touch the gold in front of the pigs.", "Que no te vean los piglins tocando el oro."))
many('alone.snow', ("If I stop talking, I've frozen.", "Si dejo de hablar, es que me he congelado."), ("Who had the idea of coming here?", "¿De quién ha sido la idea de venir aquí?"))
many('alone.desert', ("I'd give a sword for some shade.", "Cambio una espada por una sombra."), ("Drink water. I'll say it again in a while.", "Bebe agua. Luego te lo repito."))
many('alone.forest', ("It's good to walk under trees.", "Da gusto andar bajo los árboles."), ("I heard a branch. It was me.", "He oído una rama. He sido yo."))
many('alone.sea', ("Smell that. Salt.", "Huele. A sal."), ("There's treasure at the bottom, you'll see.", "Ahí abajo hay tesoros, ya verás."))
many('alone.village', ("Shall we see what they sell?", "¿Miramos a ver qué venden?"), ("I'd kill for a bed with sheets.", "Lo que daría yo por una cama con sábanas."))
many('alone.city', ("Don't get lost, there are streets for everybody here.", "No te pierdas, que aquí hay calles para todos."), ("Do we go in anywhere, or do we only walk?", "¿Entramos en algún sitio o solo paseamos?"))
many('alone.hurt', ("Sit down a moment. Seriously.", "Siéntate un momento. En serio."), ("You don't have to do everything today.", "Que no hay que hacerlo todo hoy."))
many('alone.won', ("We make a good team, eh?", "Hacemos buen equipo, ¿eh?"), ("My arm is numb.", "Se me ha dormido el brazo."))
