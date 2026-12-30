"""What people are doing, in words: over the head of whom one looks at, under the name in the window, and as an answer to "What are you doing?". {key: (english, spanish)}
Nothing here is made up while it is shown: every line belongs to something that they are really at (people/Report.java). No word says whether it is a man or a woman."""
TEXTS = {}
K = 'doing.dragon_realms.'


def aim(key, es, en):
    """es: to go and do it | that they do it | that I do it | that I have done it. en: to do it | doing it"""
    to, they, me, done = [x.strip() for x in es.split('|')]
    do, doing = [x.strip() for x in en.split('|')]
    TEXTS[K + key + '.to'] = (do, to)
    TEXTS[K + key + '.they'] = (doing[0].upper() + doing[1:], they)
    TEXTS[K + key + '.me'] = ('I am ' + doing, me)
    TEXTS[K + key + '.done'] = ('I was ' + doing, done)
    # that I am going to do it: "acostarme", not "acostarse"
    first = to.split(' ')[0]
    TEXTS[K + key + '.mine'] = (do, first[:-2] + 'me' + to[len(first):] if first.endswith('rse') else to)


def two(key, es, en):
    """That they do it | that I do it."""
    (they, me), (e1, e2) = [x.strip() for x in es.split('|')], [x.strip() for x in en.split('|')]
    TEXTS[K + key + '.they'], TEXTS[K + key + '.me'] = (e1, they), (e2, me)


def one(key, en, es): TEXTS[K + key] = (en, es)


one('goes', 'On the way to %s', 'Va a %s')
one('runs', 'Running to %s', 'Corre a %s')
one('goes.me', 'I am on my way to %s', 'Voy a %s')
one('now', '%s.', '%s.')
one('before', 'Before that %s.', 'Antes %s.')
one('next', 'Next I will go to %s.', 'Luego iré a %s.')
two('busy', 'Anda en sus cosas | Ando en mis cosas', 'Busy with something | I am busy with my own things')
two('thinks', 'Hace un alto entre una cosa y otra | Nada, un alto entre una cosa y otra', 'Between one thing and the next | Nothing, just between one thing and the next')
for k, (en, es) in {'noon': ('noon', 'el mediodía'), 'dusk': ('dusk', 'el atardecer'), 'night': ('nightfall', 'la noche'), 'dawn': ('dawn', 'el amanecer')}.items(): one('until.' + k, en, es)

# ---- the day
aim('sleep', 'acostarse | Duerme | Duermo | he dormido', 'go to bed | sleeping')
aim('corner', 'buscar un rincón donde dormir | Dormita en un rincón | Dormito en un rincón | he dormitado en un rincón', 'look for a corner to sleep in | dozing in a corner')
aim('eat', 'comer a la taberna | Come en la taberna | Como en la taberna | he comido en la taberna', 'eat at the tavern | eating at the tavern')
aim('drink', 'tomar algo a la taberna | Toma algo en la taberna | Tomo algo en la taberna | he tomado algo en la taberna', 'have a drink at the tavern | having a drink at the tavern')
aim('eat.out', 'comer algo al aire libre | Come algo al aire libre | Como algo al aire libre | he comido algo al aire libre', 'have a bite in the open air | having a bite in the open air')
aim('drink.out', 'tomar algo al aire libre | Toma algo al aire libre | Tomo algo al aire libre | he tomado algo al aire libre', 'have a drink in the open air | having a drink in the open air')
aim('sweep.out', 'barrer la calle | Barre la calle | Barro la calle | he barrido la calle', 'sweep the street | sweeping the street')
aim('bar.out', 'atender el puesto | Atiende su puesto | Atiendo el puesto | he atendido el puesto', 'tend the stall | tending the stall')
aim('tavern', 'pasar un rato en la taberna | Pasa un rato en la taberna | Paso un rato en la taberna | he estado en la taberna', 'spend a while at the tavern | spending a while at the tavern')
aim('pray', 'rezar al templo | Reza en el templo | Rezo en el templo | he rezado en el templo', 'pray at the temple | praying at the temple')
aim('service', 'escuchar el oficio al templo | Asiste al oficio del templo | Asisto al oficio | he asistido al oficio', 'attend the service at the temple | attending the service at the temple')
aim('mourn', 'despedirse de quien ha muerto | Se despide de quien ha muerto | Me despido de quien ha muerto | me he despedido de quien ha muerto', 'say goodbye to the dead | saying goodbye to the dead')
aim('stroll', 'dar una vuelta | Da una vuelta | Doy una vuelta | he dado una vuelta', 'take a stroll | taking a stroll')
aim('around', 'dar una vuelta por aquí | Mira lo que hay por aquí | Miro lo que hay por aquí | he dado una vuelta por aquí', 'have a look around | having a look around')
aim('bench', 'sentarse en un banco | Se sienta a ver pasar a la gente | Veo pasar a la gente | me he sentado a ver pasar a la gente', 'sit on a bench | watching people go by')
aim('rest', 'descansar las piernas | Descansa un rato las piernas | Descanso un rato las piernas | he descansado un rato', 'rest a while | having a rest')
aim('home', 'casa | Está en casa | Estoy en casa | he estado en casa', 'be at home | at home')
aim('rain', 'casa, que llueve | Espera en casa a que escampe | Espero en casa a que escampe | he esperado en casa a que escampara', 'get home out of the rain | waiting at home for the rain to stop')
aim('shelter', 'la taberna, que llueve | Espera en la taberna a que escampe | Espero en la taberna a que escampe | he esperado en la taberna a que escampara', 'get out of the rain, to the tavern | waiting in the tavern for the rain to stop')
aim('danger', 'encerrarse en casa: hay peligro | Se queda en casa hasta que pase el peligro | Me quedo en casa hasta que pase el peligro | me he encerrado en casa hasta que ha pasado el peligro', 'lock the door at home: there is danger | staying at home until the danger is over')
aim('feast', 'la fiesta de la plaza | Brinda en la fiesta | Brindo en la fiesta | he estado en la fiesta', 'join the feast in the square | drinking to the feast')
aim('dance', 'bailar | Baila al son de la música | Bailo un poco | he bailado un poco', 'dance | dancing to the music')
aim('music', 'oír la música | Escucha la música | Escucho la música | he escuchado la música', 'hear the music | listening to the music')
aim('lute', 'tocar a la plaza | Toca el laúd | Toco el laúd | he tocado el laúd', 'play in the square | playing the lute')
aim('dice', 'jugar a los dados | Juega a los dados | Juego a los dados | he jugado a los dados', 'play dice | playing dice')
aim('read', 'leer un rato a la plaza | Lee un rato | Leo un rato | he leído un rato', 'read for a while in the square | reading for a while')
aim('fights', 'ver la pelea | Mira cómo pelean | Miro cómo pelean | he visto pelear a esos dos', 'watch the fight | watching the fight')
aim('story', 'contar una historia a la plaza | Cuenta una historia | Cuento una historia | he contado una historia', 'tell a story in the square | telling a story')
aim('ears', 'escuchar la historia de %s | Escucha la historia de %s | Escucho la historia de %s | he escuchado una historia de %s', 'hear the story of %s | listening to the story of %s')

# ---- with others
aim('talk', 'charlar con %s | Charla con %s | Charlo con %s | he charlado con %s', 'have a chat with %s | chatting with %s')
aim('pair', 'pasar un rato con %s | Pasa un rato con %s | Paso un rato con %s | he estado un rato con %s', 'spend some time with %s | spending some time with %s')
aim('quarrel', 'cantarle las cuarenta a %s | Discute con %s | Discuto con %s, y con razón | he discutido con %s', 'have it out with %s | quarrelling with %s')
aim('settle', 'poner paz | Pone paz entre dos que discuten | Pongo paz entre esos dos | he puesto paz entre dos que discutían', 'make peace | making peace between two who quarrel')
aim('visit', 'ver a %s | Visita a %s | Visito a %s | he visitado a %s', 'see %s | visiting %s')
aim('help', 'echar una mano a %s | Echa una mano a %s | Le echo una mano a %s | le he echado una mano a %s', 'give %s a hand | giving %s a hand')
aim('give', 'llevarle pan a %s | Le da pan a %s | Le doy pan a %s | le he dado pan a %s', 'take some bread to %s | giving bread to %s')
aim('shop', 'comprar al puesto de %s | Compra en el puesto de %s | Compro en el puesto de %s | he comprado en el puesto de %s', "buy something from %s | buying something from %s")
aim('kids', 'jugar con los peques | Juega con los peques | Juego con los peques | he jugado con los peques', 'play with the little ones | playing with the little ones')
aim('seek', 'buscar a %s, que ya es hora de cenar | Ha venido a buscar a %s | He venido a buscar a %s | he ido a buscar a %s', 'fetch %s: it is time for supper | fetching %s for supper')
aim('homeward', 'casa con %s | Ha llegado a casa con %s | He llegado a casa con %s | he acompañado a %s a casa', 'go home with %s | getting home with %s')
aim('waits', 'esperar a %s | Espera a %s | Espero a %s | he esperado a %s', 'wait for %s | waiting for %s')
aim('walk', 'dar un paseo con %s | Acompaña a %s | Acompaño a %s | he acompañado a %s', 'walk with %s | walking with %s')

# ---- work
aim('pause', 'hacer una pausa | Hace una pausa en el trabajo | Hago una pausa | he hecho una pausa', 'take a break | taking a break from work')
aim('work.farmer', 'trabajar la tierra | Cava la tierra | Cavo la tierra | he cavado la tierra', 'work the land | digging the earth')
aim('water', 'regar los surcos | Riega los surcos | Riego los surcos | he regado los surcos', 'water the furrows | watering the furrows')
aim('crops', 'mirar cómo van los brotes | Mira cómo van los brotes | Miro cómo van los brotes | he mirado cómo van los brotes', 'see how the crops are coming along | checking how the crops are coming along')
aim('work.smith', 'trabajar en la fragua | Golpea el hierro en la fragua | Golpeo el hierro en la fragua | he trabajado en la fragua', 'work at the forge | hammering iron at the forge')
aim('work.miner', 'picar piedra | Pica piedra | Pico piedra | he picado piedra', 'break stone | breaking stone')
aim('work.cook', 'los fogones | Prepara el guiso | Preparo el guiso | he preparado el guiso', 'get back to the stove | making the stew')
aim('bar', 'atender la barra | Atiende la barra | Atiendo la barra | he atendido la barra', 'tend the bar | tending the bar')
aim('sweep.tavern', 'barrer la taberna | Barre la taberna | Barro la taberna | he barrido la taberna', 'sweep the tavern | sweeping the tavern')
aim('work.merchant', 'atender el puesto | Espera clientela en su puesto | Espero clientela | he estado en el puesto', 'get back to the stall | waiting for customers at the stall')
aim('accounts', 'repasar las cuentas | Repasa las cuentas | Repaso las cuentas | he repasado las cuentas', 'go over the accounts | going over the accounts')
aim('count', 'contar la caja | Cuenta la caja | Cuento la caja | he contado la caja', 'count the money | counting the money')
aim('hail', 'llamar a la clientela | Llama a quien pasa por su puesto | Llamo a quien pasa | he llamado a la clientela', 'call out to customers | calling out to whoever passes by')
aim('work.mage', 'estudiar | Estudia sus libros | Estudio mis libros | he estudiado', 'study | studying old books')
aim('spell', 'practicar un conjuro | Practica un conjuro | Practico un conjuro | he practicado un conjuro', 'practise a spell | practising a spell')
aim('work.tamer', 'ver a los animales | Cuida de los animales | Cuido de los animales | he cuidado de los animales', 'see to the animals | looking after the animals')
aim('sweep.stable', 'limpiar el establo | Limpia el establo | Limpio el establo | he limpiado el establo', 'clean the stable | cleaning the stable')
aim('feed', 'dar de comer a los animales | Da de comer a los animales | Doy de comer a los animales | he dado de comer a los animales', 'feed the animals | feeding the animals')
aim('work.hunter', 'tallar flechas | Talla una flecha | Tallo una flecha | he tallado flechas', 'carve arrows | carving an arrow')
aim('mend', 'arreglar una pared | Arregla una pared | Arreglo una pared | he arreglado una pared', 'mend a wall | mending a wall')
aim('work.priest', 'cuidar del templo | Cuida del templo | Cuido del templo | he cuidado del templo', 'see to the temple | looking after the temple')
aim('preach', 'dar el sermón | Habla a los fieles | Hablo a los fieles | he dado el sermón', 'give the sermon | speaking to the faithful')
aim('scripture', 'leer al templo | Lee en el templo | Leo en el templo | he leído en el templo', 'read at the temple | reading at the temple')
aim('sweep.temple', 'barrer el templo | Barre el templo | Barro el templo | he barrido el templo', 'sweep the temple | sweeping the temple')
aim('work.lord', 'atender los asuntos del lugar | Piensa en los asuntos del lugar | Pienso en los asuntos del lugar | he atendido los asuntos del lugar', 'see to the affairs of the place | thinking about the affairs of the place')
aim('papers', 'leer unos papeles | Lee unos papeles | Leo unos papeles | he leído unos papeles', 'read some papers | reading some papers')
aim('letter', 'escribir una carta | Escribe una carta | Escribo una carta | he escrito una carta', 'write a letter | writing a letter')
aim('work.beggar', 'pedir limosna | Pide limosna | Pido limosna | he pedido limosna', 'beg at the usual corner | begging')
aim('work.guard', 'hacer guardia | Hace guardia | Hago guardia | he hecho guardia', 'stand guard | standing guard')
aim('work.knight', 'hacer guardia | Hace guardia | Hago guardia | he hecho guardia', 'stand guard | standing guard')
aim('duty', 'hacer la guardia | Hace la guardia | Hago la guardia | he hecho la guardia', 'stand guard | standing guard')
aim('post', 'hacer guardia hasta %s | De guardia hasta %s | Hago guardia hasta %s | he hecho guardia', 'take up guard until %s | on guard until %s')
aim('round', 'hacer la ronda | Hace la ronda | Hago la ronda | he hecho la ronda', 'do the rounds | doing the rounds')
aim('door', 'cerrar una puerta que ha quedado abierta | Cierra una puerta que había quedado abierta | Cierro una puerta que había quedado abierta | he cerrado una puerta que había quedado abierta', 'shut a door that was left open | shutting a door that was left open')
aim('drill', 'la instrucción, con %s | Hace la instrucción con %s | Hago la instrucción con %s | he hecho la instrucción con %s', 'drill with %s | drilling with %s')
aim('drills', 'dirigir la instrucción | Dirige la instrucción | Dirijo la instrucción | he dirigido la instrucción', 'lead the drill | leading the drill')
aim('spar', 'practicar con %s | Practica con %s | Practico con %s | he practicado con %s', 'practise with %s | practising with %s')
aim('teach', 'enseñarle algo a %s | Enseña el oficio a %s | Le enseño el oficio a %s | le he enseñado algo a %s', 'teach %s something | teaching %s the trade')
aim('learn', 'aprender con %s | Aprende de %s | Aprendo de %s | he aprendido algo de %s', 'learn from %s | learning from %s')
aim('forge', 'hacerle un arma a %s | Hace un arma para %s | Hago un arma para %s | he hecho un arma para %s', 'make a weapon for %s | making a weapon for %s')
aim('forge.waits', 'recoger un arma en la fragua de %s | Espera el arma que le hace %s | Espero el arma que me hace %s | he recogido el arma que me ha hecho %s', 'pick up a weapon from %s | waiting for a weapon from %s')
aim('bewitch', 'encantar el arma de %s | Encanta el arma de %s | Encanto el arma de %s | he encantado el arma de %s', 'enchant the weapon of %s | enchanting the weapon of %s')
aim('bewitch.waits', 'pedirle un encantamiento a %s | Espera a que %s le encante el arma | Espero a que %s me encante el arma | he ido a que %s me encantara el arma', 'ask %s for an enchantment | waiting for %s to enchant a weapon')

# ---- from hand to hand: %1$s is the thing
aim('pack', 'preparar %1$s para %2$s | Prepara %1$s para %2$s | Preparo %1$s para %2$s | he preparado %1$s para %2$s', 'get %1$s ready for %2$s | getting %1$s ready for %2$s')
aim('load.place', 'llevar %1$s %2$s | Lleva %1$s %2$s | Llevo %1$s %2$s | he llevado %1$s %2$s', 'take %1$s %2$s | taking %1$s %2$s')
aim('load.person', 'llevarle %1$s a %2$s | Le lleva %1$s a %2$s | Le llevo %1$s a %2$s | le he llevado %1$s a %2$s', 'take %1$s to %2$s | taking %1$s to %2$s')
aim('load.dinner', 'llevarle la comida a %s | Le lleva la comida a %s | Le llevo la comida a %s | le he llevado la comida a %s', 'take %s something to eat | taking %s something to eat')
for k, en, es in (('grain', 'grain', 'grano'), ('hay', 'hay', 'heno'), ('greens', 'vegetables', 'verdura'), ('iron', 'iron ore', 'hierro'), ('stone', 'stone', 'piedra'), ('crystals', 'crystals', 'cristales'), ('arrows', 'arrowheads', 'puntas de flecha'),
                  ('tools', 'tools', 'herramientas'), ('picks', 'sharpened picks', 'picos afilados'), ('game', 'game', 'carne'), ('hides', 'hides', 'pieles'), ('stew', 'hot stew', 'guiso caliente'), ('bread', 'bread', 'pan'), ('spices', 'spices', 'especias'),
                  ('paper', 'paper and ink', 'papel y tinta'), ('order', 'an order', 'un encargo'), ('eggs', 'eggs and milk', 'huevos y leche'), ('wool', 'wool', 'lana'), ('candles', 'candles', 'velas'), ('potions', 'potions', 'pociones'), ('blankets', 'blankets', 'mantas'), ('dinner', 'something to eat', 'la comida')):
    TEXTS['load.dragon_realms.' + k] = (en, es)
for k, en, es in (('cook', 'to the tavern', 'a la taberna'), ('smith', 'to the forge', 'a la fragua'), ('guard', 'to the guard', 'a la guardia'), ('farmer', 'to the fields', 'a la huerta'), ('merchant', 'to the market', 'al mercado'), ('mage', 'to the mage', 'a la casa de la magia'),
                  ('priest', 'to the temple', 'al templo'), ('lord', 'to the manor', 'a la casa grande'), ('tamer', 'to the stable', 'al establo'), ('miner', 'to the mine', 'a la mina'), ('hunter', 'to the hunters', 'a la casa de caza'), ('beggar', 'to the corner', 'a la esquina'), ('knight', 'to the knights', 'a la orden')):
    TEXTS['load.dragon_realms.to.' + k] = (en, es)

# ---- what comes in between
aim('fire', 'apagar el fuego | Apaga el fuego | ¡Apago el fuego | he apagado un fuego', 'put out the fire | putting out the fire')
TEXTS[K + 'fire.me'] = ('I am putting out the fire', 'Apago el fuego')
aim('wounded', 'descansar | Tiene heridas y no puede seguir | Tengo heridas y no puedo seguir | he estado descansando de una herida', 'rest | hurt, and cannot go on')
aim('aid', 'curar a %s | Cura las heridas de %s | Le curo las heridas a %s | le he curado las heridas a %s', 'help %s, who is hurt | seeing to the wounds of %s')
aim('jail', 'llevar a %s a la celda | Lleva a %s a la celda | Llevo a %s a la celda | he llevado a %s a la celda', 'take %s to the cells | taking %s to the cells')
aim('prisoner', 'la celda | Va a la celda | Me llevan a la celda | he estado en la celda', 'go to the cells | being taken to the cells')
aim('yields', 'rendirse | Se ha rendido | Me he rendido | me he rendido', 'yield | sitting out the war: has yielded')
aim('stunned', 'levantarse | No se tiene en pie | Todo me da vueltas | me he llevado un golpe', 'get up | dazed')
aim('fight', 'pelear con %s | Pelea contra %s | Peleo contra %s | he peleado contra %s', 'fight %s | fighting %s')
aim('fight.beast', 'pelear | En plena pelea (%s) | Peleo, ¿no lo ves? (%s) | he estado peleando (%s)', 'fight (%s) | in the middle of a fight (%s)')
aim('chase', 'detener a %s | Persigue a %s | Persigo a %s | he perseguido a %s', 'stop %s | chasing %s')
aim('search', 'registrar la zona | Registra la zona: ha pasado algo | Registro la zona | he registrado la zona', 'search the area | searching the area: something has happened')
aim('tell', 'avisar a la guardia | Corre a avisar a la guardia | Tengo que avisar a la guardia | he avisado a la guardia', 'tell the guard | running to tell the guard')
aim('fright', 'buscar ayuda | Busca ayuda: ha visto algo horrible | He visto algo horrible | he visto algo horrible', 'get help | looking for help: has seen something terrible')
aim('flee', 'ponerse a salvo de %s | Huye de %s | Huyo de %s | he huido de %s', 'get away from %s | running away from %s')
aim('flee.beast', 'ponerse a salvo | Huye del peligro (%s) | Huyo (%s) | he salido corriendo (%s)', 'get away (%s) | running from danger (%s)')
aim('evening', 'pasar un rato en compañía | Disfruta de la compañía | Disfruto de la compañía | he pasado un buen rato en compañía', 'spend some time in company | enjoying the company')
aim('call', 'hablar con %s | Quiere hablar con %s | Quiero hablar con %s | he hablado con %s', 'speak with %s | wanting a word with %s')
TEXTS[K + 'call.they'] = ('Wants a word with %s', 'Quiere hablar con %s'); TEXTS[K + 'call.me'] = ('I want a word with %s', 'Quiero hablar con %s')
aim('sly', 'dar una vuelta | Anda con demasiado cuidado | ¿Yo? Nada. ¿Por qué? | he dado una vuelta', 'take a stroll | being a little too careful')
TEXTS[K + 'sly.me'] = ('Me? Nothing. Why', '¿Yo? Nada, nada')

# ---- those who do not live here
aim('road', 'seguir su camino | Sigue su camino | Sigo mi camino | he hecho camino', 'follow the road | on the road')
aim('leaves', 'salir de viaje | Sale de viaje | Salgo de viaje | he estado de viaje', 'set out on a journey | setting out on a journey')
aim('caravan', 'llevar la caravana | Lleva la caravana | Llevo la caravana | he llevado la caravana', 'lead the caravan | leading the caravan')
aim('pilgrim', 'seguir la peregrinación | Va de peregrinación | Voy de peregrinación | he peregrinado', 'go on with the pilgrimage | on a pilgrimage')
aim('envoy', 'llevar un recado | Trae un recado de otro lugar | Traigo un recado de otro lugar | he traído un recado', 'carry a message | bringing a message from elsewhere')
aim('sells', 'vender | Vende género de otro lugar | Vendo género de otro lugar | he vendido', 'sell | selling goods from elsewhere')
aim('visits', 'estar de paso | Está de paso | Estoy de paso | he estado de paso', 'pass through | passing through')
for k, es, en in (('hunt', ('Sale de caza con los suyos', 'Está de caza'), ('Off hunting with the others', 'Hunting')), ('wood', ('Va a por leña con los suyos', 'Corta leña'), ('Off to get wood with the others', 'Cutting wood')), ('mine', ('Va a la mina con los suyos', 'Busca mineral'), ('Off to the mine with the others', 'Looking for ore')),
                  ('gather', ('Va a por hierbas', 'Recoge hierbas'), ('Off to pick herbs', 'Picking herbs')), ('delve', ('Va camino de unas ruinas', 'Husmea entre ruinas'), ('On the way to some ruins', 'Poking about in the ruins')), ('explore', ('Va a ver mundo', 'Explora estos parajes'), ('Off to see the world', 'Exploring these parts')),
                  ('trade', ('Lleva género a otro lugar', 'Comercia'), ('Taking goods to another place', 'Trading')), ('envoy', ('Lleva un mensaje a otro lugar', 'Entrega un mensaje'), ('Taking a message to another place', 'Delivering a message')), ('war', ('Marcha a la guerra', 'Está en guerra'), ('Marching to war', 'At war')),
                  ('wander', ('Sigue el camino, a ver adónde lleva', 'Mira qué hay por aquí'), ('Following the road wherever it leads', 'Looking at what there is around here'))):
    one(f'band.{k}.go', en[0], es[0]); one(f'band.{k}.at', en[1], es[1])
one('band.camp', 'Camping with the others', 'Acampa con los suyos'); one('band.back', 'On the way back with the others', 'Vuelve ya con los suyos'); one('band.me', '«%s». That is about it.', 'Ya lo ves: %s.')

# ---- companions
for k, es, en in (('down', 'Necesita que le ayuden a levantarse | No puedo levantarme', 'Needs a hand to get up | I cannot get up'), ('home', 'Está en casa | Estoy en casa, tan a gusto', 'At home | I am at home, and glad of it'), ('follow', 'Va con %s | Voy contigo', 'Goes with %s | I am with you'), ('lost', 'Busca por dónde pasar | Busco por dónde pasar', 'Looking for a way through | I am looking for a way through'),
                  ('wait', 'Espera aquí a %s | Espero, como me has dicho', 'Waiting here for %s | I am waiting, as you told me'), ('read', 'Lee mientras tanto | Leo mientras tanto', 'Reading meanwhile | I am reading meanwhile'), ('carve', 'Talla un palo mientras tanto | Tallo un palo, por hacer algo', 'Carving a stick meanwhile | I am carving a stick to pass the time'),
                  ('eat', 'Come algo | Como algo', 'Eating something | I am eating something'), ('sweep', 'Barre la casa | Barro un poco', 'Sweeping the house | I am sweeping a little'), ('cook', 'Cocina | Cocino algo', 'Cooking | I am cooking something'), ('rest', 'Descansa un momento | Descanso un momento', 'Resting for a moment | I am resting for a moment'),
                  ('crouch', 'Mira algo en el suelo | Miro esto de aquí', 'Looking at something on the ground | I am looking at this here'), ('look', 'Mira los alrededores | Miro los alrededores', 'Looking around | I am looking around')): two('mate.' + k, es, en)
for k, es, en in (('walk', 'Camina | Camino', 'Walking | I am walking'), ('follow', 'Va con %s | Voy contigo', 'Goes with %s | I am with you'), ('wait', 'Espera aquí a %s | Espero, como me has dicho', 'Waiting here for %s | I am waiting, as you told me'), ('rest', 'Descansa | Descanso', 'Resting | I am resting'),
                  ('fell', 'Tala un árbol | Talo un árbol', 'Felling a tree | I am felling a tree'), ('plant', 'Replanta lo que ha cortado | Replanto lo que he cortado', 'Planting where the tree was | I am planting where the tree was'), ('mine', 'Saca mineral | Saco mineral', 'Mining ore | I am mining ore'), ('dig', 'Cava | Cavo', 'Digging | I am digging'),
                  ('close', 'Tapa la galería | Tapo la galería', 'Closing the tunnel | I am closing the tunnel'), ('hunt', 'Caza | Cazo algo para la cena', 'Hunting | I am hunting something for supper'), ('pick', 'Recoge plantas | Recojo plantas', 'Picking plants | I am picking plants'), ('fish', 'Pesca | Pesco', 'Fishing | I am fishing'),
                  ('look', 'Mira los alrededores | Miro los alrededores', 'Looking around | I am looking around'), ('watch', 'Vigila | Vigilo', 'Keeping watch | I am keeping watch'), ('build', 'Pone tierra para poder pasar | Pongo tierra para poder pasar', 'Building a way across | I am building a way across'), ('eat', 'Come | Como', 'Eating | I am eating'),
                  ('fire', 'Enciende el fuego | Enciendo el fuego', 'Seeing to the fire | I am seeing to the fire'), ('sleep', 'Duerme | Duermo', 'Sleeping | I am sleeping'), ('fight', 'Pelea | Peleo', 'Fighting | I am fighting'), ('flee', 'Huye | Huyo', 'Running away | I am running away'), ('fallen', 'Necesita ayuda | Necesito ayuda', 'Needs help | I need help'),
                  ('wounded', 'Tiene heridas feas | Tengo heridas feas', 'Badly hurt | I am badly hurt'), ('aid', 'Cura a alguien | Curo a alguien', 'Helping somebody who is hurt | I am helping somebody who is hurt'), ('swim', 'Nada hacia la orilla | Nado', 'Swimming | I am swimming'), ('fetch', 'Va a por algo | Voy a por algo', 'Fetching something | I am fetching something'),
                  ('cook', 'Cocina | Cocino', 'Cooking | I am cooking'), ('crops', 'Cosecha | Cosecho', 'Bringing in the crops | I am bringing in the crops'), ('talk', 'Habla | Hablo', 'Talking | I am talking'), ('guard', 'Guarda este sitio | Guardo este sitio', 'Guarding this place | I am guarding this place'), ('lead', 'Va al frente | Voy al frente', 'Leading the way | I am leading the way'),
                  ('strike', 'Desmonta el campamento | Desmonto el campamento', 'Striking camp | I am striking camp'), ('lost', 'Busca por dónde pasar | Busco por dónde pasar', 'Looking for a way through | I am looking for a way through'), ('quarry', 'Saca piedra | Saco piedra', 'Quarrying stone | I am quarrying stone'), ('tunnel', 'Abre un túnel | Abro un túnel', 'Digging a tunnel | I am digging a tunnel')): two('busy.' + k, es, en)

# ---- the window
T = 'talk.dragon_realms.'


def many(key, *lines):
    for i, (en, es) in enumerate(lines): TEXTS[f'{key}.{i}'] = (en, es)


TEXTS[T + 'doing'] = ('What are you doing?', '¿Qué haces?')
TEXTS[T + 'walk'] = ('Will you walk with me for a while?', '¿Me acompañas un rato?')
TEXTS[T + 'walk.on'] = ('Shall we go on?', '¿Seguimos?')
TEXTS[T + 'walk.hint'] = ('around here', 'por aquí')
TEXTS[T + 'walk.wait'] = ('Wait here for me', 'Espérame aquí')
TEXTS[T + 'walk.thanks'] = ('Thank you, I can go on alone', 'Gracias, sigo por mi cuenta')
for k, en, es in (('guard', 'on guard', 'está de guardia'), ('lord', 'cannot leave', 'no puede irse'), ('service', 'has to be at the temple', 'le toca el templo'), ('danger', 'too dangerous now', 'ahora hay peligro'), ('busy', 'in the middle of something', 'tiene algo entre manos'), ('hurt', 'is hurt', 'tiene heridas')): TEXTS[T + 'walk.tied.' + k] = (en, es)
many(T + 'walk.yes', ('Gladly. My legs were asking for it.', 'Encantada mi sombra y yo también. Vamos.'), ('Come on, then. But not far.', 'Venga, vamos. Pero cerquita.'), ('All right. The work will not run away.', 'Va. El trabajo no se va a escapar.'))
TEXTS[T + 'walk.yes.0'] = ('Gladly. My legs were asking for it.', 'Con mucho gusto. Las piernas me lo pedían.')
many(T + 'walk.waits', ('Here I am. Do not be long.', 'Aquí me quedo. No tardes.'), ('I will wait, but not until winter.', 'Te espero, pero no hasta el invierno.'))
many(T + 'walk.bye', ('It was nice. Until next time.', 'Ha estado bien. Hasta otra.'), ('Back to my things, then.', 'Pues vuelvo a lo mío.'), ('Whenever you like, you know where I am.', 'Cuando quieras, ya sabes dónde estoy.'))
TEXTS[T + 'changed'] = ('Wait, that is not so any more.', 'Espera, que eso ya no es así.')
for k, en, es in (('other', '%s is speaking with %s', '%s está hablando con %s'), ('fight', '%s is in a fight', '%s está peleando'), ('spar', '%s is practising: wait a moment', '%s está practicando: espera un momento'), ('fear', '%s is too frightened to stop', '%s no se para: tiene miedo'), ('stunned', '%s is dazed', '%s no se tiene en pie')): TEXTS[T + 'busy.' + k] = (en, es)
many(T + 'breaks.fight', ('Later! I have work to do.', '¡Luego seguimos!'), ('Get back!', '¡Apártate, que ahora no puedo!'))
many(T + 'breaks.fear', ('Not now, not now!', '¡Ahora no, ahora no!'), ('We have to get out of here!', '¡Hay que salir de aquí!'))

P = 'people.dragon_realms.'
many(P + 'load', ('Here it is, as I promised.', 'Aquí lo tienes, como te dije.'), ('Careful, it is heavy.', 'Cuidado, que pesa.'), ('Where do I put this?', '¿Dónde te lo dejo?'), ('I have brought you what you asked for.', 'Te traigo lo que pediste.'))
many(P + 'load.thanks', ('Just in time!', '¡Justo a tiempo!'), ('Put it there. Thank you.', 'Déjalo ahí. Gracias.'), ('What would I do without you?', '¿Qué haría yo sin ti?'), ('I will pay you on market day.', 'Te lo pago el día de mercado.'))
many(P + 'seek', ('Shall we go home? It is getting dark.', '¿Nos vamos a casa? Que anochece.'), ('There you are! Supper is getting cold.', '¡Aquí estás! Que se enfría la cena.'), ('I have come to fetch you.', 'Vengo a buscarte.'))
many(P + 'seek.yes', ('Let us go. It has been a long day.', 'Vamos, que ha sido un día largo.'), ('Is it so late already?', '¿Ya es tan tarde?'), ('Let us go, let us go.', 'Vamos, vamos.'))

# ---- a word to a player who comes by: %1$s is their name
S = P + 'see.'
many(S + 'dream', ('%1$s! You have no idea how my life has changed. Well, you do.', '¡%1$s! No sabes cómo me ha cambiado la vida. Bueno, tú sí.'), ('There goes %1$s. Without you I would still be dreaming.', 'Mira, %1$s. Si no fuera por ti, seguiría soñando.'))
many(S + 'helped', ('%1$s! I have not forgotten what you did for me.', '¡%1$s! No se me olvida lo que hiciste por mí.'), ('Whenever you need something, %1$s, just say so.', 'Cuando te haga falta algo, %1$s, me lo dices.'))
many(S + 'gift', ('Look, %1$s: I still have what you gave me.', 'Oye, %1$s: me encantó lo que me diste.'), ('What a present that was, %1$s!', '¡Vaya regalo me hiciste, %1$s!'))
many(S + 'debt', ('Remember the %1$s emeralds? I do.', '¿Te acuerdas de las %1$s esmeraldas? Yo sí.'), ('About that money... no hurry. Well, a little.', 'Oye, lo del dinero... No corre prisa. Bueno, un poco.'))
many(S + 'away', ('%1$s! How long has it been?', '¡%1$s! ¡Cuánto tiempo!'), ('We thought that a dragon had eaten you, %1$s.', 'Ya creíamos que se te había comido un dragón, %1$s.'), ('Look who has come back!', '¡Mira quién ha vuelto!'))
many(S + 'mate', ('%1$s! They told me that you were seeing the world.', '¡%1$s! Me dijeron que andabas viendo mundo.'), ('%1$s! Are you eating well out there?', '¡%1$s! ¿Comes bien por ahí?'), ('Look at you, %1$s! That road suits you.', '¡Qué bien te sienta el camino, %1$s!'))
many(S + 'neighbour', ('So we are neighbours now, %1$s. Whatever you need.', 'Así que ahora somos del mismo barrio, %1$s. Lo que necesites.'), ('Good to see that house with somebody in it.', 'Da gusto ver esa casa con gente dentro.'))
many(S + 'aim', ('Hey! Point that somewhere else!', '¡Eh! ¡Apunta a otro lado!'), ('What are you doing? Put that down!', '¿Qué haces? ¡Baja eso!'), ('All right, all right! I have nothing!', '¡Vale, vale! ¡Que no llevo nada!'))
many(S + 'aim.guard', ('Put the weapon down. I will not say it twice.', 'Baja el arma. No lo digo dos veces.'), ('Weapons are for outside the walls.', 'Las armas, fuera del pueblo.'))

# ---- what neighbours talk about: %1$s is the one who listens. One says it, the other one answers
B = 'banter.dragon_realms.'


def matter(key, says, so):
    many(B + key, *says)
    many(B + key + '.so', *so)


matter('news', [('Have you heard, %1$s? %2$s', '¿Te has enterado, %1$s? %2$s'), ('I have just been told: %2$s', 'Me lo acaban de contar: %2$s')], [('You do not say!', '¡No me digas!'), ('I knew it. I said so yesterday.', 'Lo sabía. Lo dije ayer mismo.'), ('And we, here, as if nothing had happened.', 'Y nosotros aquí, tan tranquilos.'), ('Who told you that?', '¿Y eso quién te lo ha dicho?')])
matter('war', [('With %2$s like this, I do not sleep a wink.', 'Con lo de %2$s no pego ojo.'), ('Do you think that those of %2$s will come tonight?', '¿Tú crees que los de %2$s vendrán esta noche?')], [('The guard is awake. Try to rest.', 'La guardia está despierta. Intenta descansar.'), ('If they come, lock the door and do not open to anybody.', 'Si vienen, cierra la puerta y no abras a nadie.'), ('It will be over soon. It always is.', 'Pasará pronto. Siempre pasa.')])
matter('lack', [('What we lack most now, %1$s: %2$s.', 'Lo que más falta ahora, %1$s: %2$s.'), ('Prices are through the roof, and one thing above all: %2$s.', 'Los precios, por las nubes. Sobre todo una cosa: %2$s.')], [('We shall have to tighten our belts.', 'Habrá que apretarse el cinturón.'), ('If only a caravan came...', 'A ver si llega una caravana...'), ('I have put a little aside. Do not tell anybody.', 'Yo tengo un poco guardado. No lo digas por ahí.')])
matter('plenty', [('The place is doing well this year, %1$s.', 'Este año va bien la cosa, %1$s.'), ('There is something of everything on the stalls.', 'Hay de todo en los puestos.')], [('Do not say it aloud, it brings bad luck.', 'No lo digas muy alto, que trae mala suerte.'), ('We have earned it.', 'Bien que nos lo hemos ganado.')])
matter('feast', [('Are you coming to the square tonight, %1$s?', '¿Te pasas hoy por la plaza, %1$s?'), ('There is music today. I already hear my feet.', 'Hoy hay música. Ya me bailan los pies.')], [('I would not miss it.', 'No me lo pierdo.'), ('If you dance, I dance.', 'Si bailas tú, bailo yo.'), ('Only for a while. That is what I said last time.', 'Un ratito nada más. Eso dije la última vez.')])
matter('market', [('Have you been to the stalls yet?', '¿Has ido ya a los puestos?'), ('Market day, and I without a coin.', 'Día de mercado y yo sin una moneda.')], [('I am going now, before the good things are gone.', 'Voy ahora, antes de que se lleven lo bueno.'), ('I have only looked. For now.', 'Solo he mirado. De momento.')])
matter('rain', [('What weather, %1$s!', '¡Menudo tiempo, %1$s!'), ('It will rain all day, my knee says so.', 'Va a estar así todo el día. Me lo dice la rodilla.')], [('The fields will be grateful.', 'El campo lo agradece.'), ('And I with the washing out.', 'Y yo con la ropa tendida.')])
matter('hurt', [('%1$s, that wound looks bad.', '%1$s, esa herida tiene mala pinta.'), ('Who did that to you, %1$s?', '¿Quién te ha hecho eso, %1$s?')], [('It is nothing. It only hurts when I laugh.', 'No es nada. Solo duele si me río.'), ('I will go and have it seen to.', 'Iré a que me lo miren.')])
matter('did', [('And you, %1$s, where have you been?', '¿Y tú, %1$s? ¿Qué has hecho hoy?'), ('You look tired, %1$s.', 'Qué cara de cansancio, %1$s.')], [('Well, look: a bit of everything, and none of it finished.', 'Pues mira: de todo un poco y nada acabado.'), ('The usual. And tomorrow, the same.', 'Lo de siempre. Y mañana, más.'), ('What I could. The day has few hours.', 'Lo que he podido. El día tiene pocas horas.')])
matter('dream.near', [('It is nearly there, %1$s! I can see it in your face.', '¡Ya casi lo tienes, %1$s! Se te nota en la cara.')], [('Hush, do not jinx it.', 'Calla, no lo gafes.'), ('When it happens, the first round is on me.', 'Cuando pase, invito yo.')])
matter('dream.far', [('Still with that dream of yours, %1$s?', '¿Sigues con ese sueño tuyo, %1$s?')], [('It is the only thing that gets me up in the morning.', 'Es lo único que me levanta por las mañanas.'), ('Slowly. But I am still at it.', 'Poco a poco. Pero sigo.')])
matter('player.good', [('See that one? %2$s. One of the good ones.', '¿Ves a quien está ahí? Es %2$s. De fiar.'), ('Whatever they say, %2$s has always been good to me.', 'Digan lo que digan, %2$s conmigo se ha portado.')], [('If you say so, I believe it.', 'Si tú lo dices, me lo creo.'), ('Then I will say hello.', 'Pues habrá que saludar.')])
matter('player.bad', [('Do not look now. It is %2$s.', 'No mires ahora. Es %2$s.'), ('Careful with what you say. %2$s is listening.', 'Cuidado con lo que dices, que %2$s está escuchando.')], [('I had noticed. I keep my purse close.', 'Ya me he dado cuenta. La bolsa, bien agarrada.'), ('What a nerve to come back here.', 'Hay que tener cara para volver por aquí.')])
matter('player.new', [('Who is that? I have never seen that face.', '¿Quién será? Esa cara no me suena.'), ('Somebody new. With those boots, from far away.', 'Gente nueva. Con esas botas, viene de lejos.')], [('Ask, if you dare.', 'Pregúntale, si te atreves.'), ('As long as they pay and do not break anything...', 'Mientras pague y no rompa nada...')])
matter('player.hurt', [('%2$s is in a bad way. Somebody should do something.', '%2$s está fatal. Alguien debería hacer algo.')], [('Call the priest, quick.', 'Avisa al templo, corre.'), ('Something out there did that.', 'Eso se lo ha hecho algo de ahí fuera.')])
matter('gone', [('No news of %2$s yet.', 'Sigo sin noticias de %2$s.'), ('The house is very quiet without %2$s.', 'La casa está muy callada sin %2$s.')], [('Back any day now, you will see.', 'Volverá cualquier día, ya verás.'), ('Come and have supper with us.', 'Vente a cenar con nosotros.')])
many(P + 'cry', ('Guard! Here, quick!', '¡Guardia! ¡Aquí, corre!'), ('Help! There is something here!', '¡Socorro! ¡Aquí hay algo!'), ('To me, the guard!', '¡A mí la guardia!'))
TEXTS['bond.dragon_realms.love.compliment.done'] = ('said already today', 'hoy ya se lo has dicho')
for k, en, es in (('sleep', 'Sleeping', 'Duerme'), ('arms', 'Carried in your arms', 'Va en brazos'), ('baby', 'Looking at everything', 'Lo mira todo'), ('walk', 'Walking with you', 'Va contigo de paseo'), ('play', 'Playing', 'Juega'), ('read', 'Looking at a book', 'Mira un cuento'), ('crouch', 'Found something on the ground', 'Ha encontrado algo en el suelo'),
                  ('carve', 'Carving a stick', 'Talla un palo'), ('lean', 'Thinking about their own things', 'Piensa en sus cosas'), ('look', 'Watching what you do', 'Mira lo que haces'), ('eat', 'Eating', 'Come'), ('about', 'Pottering about', 'Anda por ahí')): one('kid.' + k, en, es)
one('band.wait', 'Waiting for the others', 'Espera a los demás')

# ---- the first words of somebody who was in the middle of something
G = P + 'greet.at.'
many(G + 'hurt', ('Speak softly. Even my hair hurts.', 'Habla bajito, que me duele hasta el pelo.'), ('If you see the priest, send them here.', 'Si ves a alguien del templo, dile que venga.'))
many(G + 'load', ('Quickly, please: this is heavy.', 'Dime, pero rápido, que esto pesa.'), ('Mind the way! Yes, what is it?', '¡Cuidado, que voy cargando! ¿Sí?'))
many(G + 'bed', ('I was on my way to bed. What is it?', 'Me iba ya a la cama. ¿Qué pasa?'), ('With one eye shut already... Tell me.', 'Con un ojo cerrado ya... Dime.'))
many(G + 'rain', ('Speak fast, I am getting soaked.', 'Habla deprisa, que me estoy calando.'), ('And we could not talk under a roof?', '¿Y esto no lo podíamos hablar bajo techo?'))
many(G + 'hurry', ('Not much time! Tell me.', '¡Tengo prisa! Dime.'), ('Walking and talking, if you do not mind... All right, I will stop.', 'Me pillas corriendo. Venga, dime.'))
many(G + 'eat', ('Mmf... Sorry. Tell me.', 'Mmm... Perdona. Dime.'), ('Will you have some? No? More for me.', '¿Gustas? ¿No? Pues más para mí.'))
many(G + 'drink', ('Sit down, the mug is still half full.', 'Siéntate, que aún queda media jarra.'), ('Your health! What brings you here?', '¡A tu salud! ¿Qué te trae por aquí?'))
many(G + 'dice', ('Wait, I am on a streak. All right, tell me.', 'Espera, que llevo buena racha. Venga, dime.'), ('If I lose now, it is your fault.', 'Si pierdo ahora, será culpa tuya.'))
many(G + 'lute', ('Any requests? Only happy ones.', '¿Alguna petición? Solo alegres.'), ('Did you like it? The end is still missing.', '¿Te gustaba? Aún falta el final.'))
many(G + 'read', ('One moment, let me finish the line... There. Tell me.', 'Un momento, que acabo la línea... Ya. Dime.'), ('You have made me lose the page.', 'Me has hecho perder la página.'))
many(G + 'pray', ('Shh. Softly, we are in the temple.', 'Chist. Bajito, que estamos en el templo.'), ('Tell me. The gods can wait a moment.', 'Dime. El cielo puede esperar un momento.'))
many(G + 'talk', ('Excuse us a moment. Tell me.', 'Perdona, que nos has pillado hablando. Dime.'), ('Look who is here. We were just talking.', 'Mira quién viene. Estábamos de charla.'))
many(G + 'work', ('Tell me, I can listen while I rest my arms.', 'Dime, y así descanso los brazos.'), ('There is always work left. What do you need?', 'Trabajo no falta. ¿Qué necesitas?'))
aim('posted', 'esperar a alguien | Espera a alguien | Espero a alguien | he esperado a alguien', 'wait for somebody | waiting for somebody')
