"""Texts of the villages and cities."""
ID = 'dragon_realms'
RACES = {'human': ('Human', 'humana'), 'elf': ('Elven', 'elfa'), 'dwarf': ('Dwarven', 'enana'), 'orc': ('Orc', 'orca'), 'dragonborn': ('Dragonborn', 'dracónida'), 'feline': ('Feline', 'felina'), 'lycan': ('Lycan', 'licántropa'), 'tiefling': ('Tiefling', 'tiefling'), 'triton': ('Triton', 'tritona'), 'fae': ('Fae', 'feérica'), 'revenant': ('Revenant', 'de resucitados'), 'stonekin': ('Stonekin', 'de los pétreos')}
TEXTS = {f'block.{ID}.portcullis': ('Portcullis', 'Rastrillo'),
         f'message.{ID}.building': ('%s: %s buildings and %s people (drawn in %s ms)', '%s: %s edificios y %s habitantes (dibujado en %s ms)'),
         f'message.{ID}.no_realms': ('No village or city is known here', 'Aquí no se conoce ninguna aldea ni ciudad'),
         f'structure.{ID}.city_catholic': ('Catholic city', 'Ciudad católica'), f'structure.{ID}.city_satanic': ('Satanic city', 'Ciudad satánica')}
for k, (en, es) in RACES.items():
    TEXTS[f'structure.{ID}.hamlet_{k}'] = (f'{en} hamlet', f'Aldea {es}')
    TEXTS[f'structure.{ID}.town_{k}'] = (f'{en} town', f'Villa {es}')
for k, en, es in (('tavern', 'Tavern', 'Taberna'), ('smith', 'Smithy', 'Herrería'), ('food', 'Bakery', 'Horno'), ('mage', 'Magic', 'Magia'), ('cloth', 'Weaver', 'Tejidos'), ('hunt', 'Hunters', 'Caza'), ('guard', 'Guard', 'Guardia'), ('prison', 'Prison', 'Prisión'), ('barracks', 'Barracks', 'Cuartel'), ('harbour', 'Harbour', 'Puerto'), ('town_hall', 'Town hall', 'Concejo')):
    TEXTS[f'sign.{ID}.{k}'] = (en, es)
# what the buildings are called: on signs, on the map and when somebody comes in
BUILDINGS = {'house': ('House', 'Casa'), 'tavern': ('Tavern', 'Taberna'), 'smithy': ('Smithy', 'Herrería'), 'food_shop': ('Bakery', 'Horno'), 'cloth_shop': ('Weaver', 'Tejidos'), 'hunt_shop': ('Hunter', 'Cazador'), 'mage_shop': ('Potions', 'Pociones'), 'mage_tower': ('Mage', 'Mago'), 'temple': ('Temple', 'Templo'),
             'town_hall': ('Town hall', 'Concejo'), 'palace': ('Palace', 'Palacio'), 'guardhouse': ('Guard', 'Guardia'), 'barracks': ('Barracks', 'Cuartel'), 'prison': ('Prison', 'Prisión'), 'vault': ('Vault', 'Cámara del tesoro'), 'crypt': ('Crypt', 'Cripta'), 'cloister': ('Cloister', 'Claustro'), 'mill': ('Mill', 'Molino'),
             'stables': ('Stables', 'Establos'), 'mine': ('Mine', 'Mina'), 'lumber': ('Sawmill', 'Aserradero'), 'gate': ('Gate', 'Puerta'), 'wall': ('City wall', 'Muralla'), 'tower': ('Tower', 'Torre'), 'market': ('Market', 'Mercado')}
for k, v in BUILDINGS.items():
    TEXTS[f'building.{ID}.{k}'] = v
for k, v in {'public': ('Open to all', 'Abierto a todos'), 'private': ('Private', 'Privado'), 'forbidden': ('No entry', 'Prohibido el paso')}.items():
    TEXTS[f'access.{ID}.{k}'] = v
TEXTS |= {f'structure.{ID}.city_old': ('Walled city', 'Ciudad amurallada'),
          f'block.{ID}.notice_board': ('Notice Board', 'Tablón de anuncios'), f'block.{ID}.city_board': ('City Board', 'Cartel de la ciudad'), f'block.{ID}.signpost': ('Signpost', 'Poste indicador'), f'block.{ID}.trade_sign': ('Shop Sign', 'Letrero de oficio'),
          f'block.{ID}.tavern_sign': ('Tavern Sign', 'Letrero de la taberna'), f'block.{ID}.door_plate': ('Door Plate', 'Placa'),
          f'message.{ID}.signs': ('The signs of %s are being put up again', 'Se vuelven a poner los carteles de %s'), f'message.{ID}.no_signs': ('Nobody knows yet how %s was built: come close and try again', 'Aún no se sabe cómo se construyó %s: acércate e inténtalo otra vez'),
          f'way.{ID}.notice': ('NOTICES', 'TABLÓN DE ANUNCIOS'), f'way.{ID}.beds': ('Beds for travellers', 'Camas para dormir'),
          f'way.{ID}.tavern': ('Tavern (beds)', 'Taberna (dormir)'), f'way.{ID}.mage_tower': ('Mage', 'Mago'),
          f'way.{ID}.private': ('Private', 'Privado'), f'way.{ID}.forbidden': ('No|entry', 'Prohibido|el paso'),
          f'way.{ID}.city_out.1': ('Leave needed: talk to the guard', 'Se entra con permiso: habla con la guardia'),
          f'way.{ID}.city_out.2': ('Gate open from dawn to dusk', 'Puerta abierta del alba al anochecer'),
          f'way.{ID}.city_out.3': ('Thieves end in the cells', 'Quien robe acabará en el calabozo'),
          f'way.{ID}.city_in.1': ('No entry: palace, barracks, crypt and walls', 'Prohibido: palacio, cuartel, cripta y murallas'),
          f'way.{ID}.city_in.2': ('Open: tavern, shops, temple and market', 'Abierto: taberna, tiendas, templo y mercado'),
          f'way.{ID}.city_in.3': ('The gate closes at dusk', 'La puerta se cierra al anochecer'),
          f'way.{ID}.open.1': ('Travellers are welcome', 'Los viajeros son bienvenidos'),
          f'way.{ID}.open.2': ('Homes are private: please knock elsewhere', 'Las casas son privadas: no entres sin permiso')}
TEXTS[f'way.{ID}.open.2'] = ('Homes are private', 'Las casas son privadas')
for k, en, es in (('north', 'North road', 'Camino del norte'), ('south', 'South road', 'Camino del sur'), ('east', 'East road', 'Camino del este'), ('west', 'West road', 'Camino del oeste')):
    TEXTS[f'way.{ID}.road_{k}'] = (en, es)
TEXTS |= {f'message.{ID}.begin': ('You wake up in %s. People here know your face and mean you well.', 'Despiertas en %s. Aquí te conocen de vista y te aprecian.'),
          f'message.{ID}.begin.leave': ('You have leave to come and go through the gate for %s days.', 'Tienes permiso para entrar y salir por la puerta durante %s días.'),
          f'message.{ID}.begin.map': ('Press %s to see the map of the place. The signposts lead to the tavern, where there are beds, to the temple and to the market.', 'Pulsa %s para ver el plano del lugar. Los postes te llevan a la taberna, donde hay camas, al templo y al mercado.'),
          f'message.{ID}.begin.say.1': ('Good to see you up! Make yourself at home.', '¡Qué bien verte en pie! Estás en tu casa.'),
          f'message.{ID}.begin.say.2': ('You must be the new neighbour. Welcome!', 'Debes de ser la nueva vecindad. ¡Bienvenida sea tu llegada!'),
          f'message.{ID}.begin.say.3': ('If you are looking for work, have a look at the notice board.', 'Si buscas trabajo, echa un ojo al tablón de anuncios.'),
          f'message.{ID}.begin.say.4': ('Do not go far at night: the roads are not safe.', 'No te alejes de noche: los caminos no son seguros.'),
          f'message.{ID}.spawn': ('From now on this world begins in %s', 'Desde ahora este mundo empieza en %s'),
          f'message.{ID}.no_spawn': ('%s cannot be the beginning of the world: nobody knows how it was built', '%s no puede ser el inicio del mundo: no se sabe cómo se construyó')}
TEXTS[f'message.{ID}.begin.say.2'] = ('A new face! Welcome, there is always room for one more.', '¡Una cara nueva! Te damos la bienvenida, siempre hay sitio para alguien más.')
for k, (en, es) in RACES.items():
    TEXTS[f'structure.{ID}.big_hamlet_{k}'] = (f'Great {en.lower()} hamlet', f'Gran aldea {es}')
TEXTS |= {f'law.{ID}.kind.big_hamlet': ('Great village', 'Aldea grande'), f'law.{ID}.kind.kingdom': ('Capital of the kingdom', 'Capital del reino'),
          f'people.{ID}.hint.realm.big_hamlet': ('%s has grown a lot: a great village of lineage %s, with a tavern and a market. %3$s.', '%s ha crecido mucho: es una aldea grande de linaje %s, con taberna y mercado. %3$s.'),
          f'people.{ID}.hint.realm.kingdom': ('You have seen nothing until you see %s, where the crown of lineage %s sits. %3$s.', 'No has visto nada hasta que veas %s, donde reina la corona de linaje %s. %3$s.')}
TEXTS |= {f'structure.{ID}.kingdom': ('Capital of a kingdom', 'Capital de un reino'), f'building.{ID}.university': ('University', 'Universidad'), f'building.{ID}.arena': ('Arena', 'Arena'), f'building.{ID}.theatre': ('Theatre', 'Teatro'), f'building.{ID}.baths': ('Baths', 'Baños')}
TEXTS |= {f'way.{ID}.sale': ('For sale', 'Se vende'), f'way.{ID}.home': ('Home of', 'Casa de'), f'building.{ID}.home': ('House for sale', 'Casa en venta')}
TEXTS[f'way.{ID}.realm'] = ('%s, %s blocks', '%s, a %s bloques')
# ---- small things of the wild
for k, en, es in (('wayside_shrine', 'Wayside shrine', 'Humilladero'), ('watchtower', 'Watchtower', 'Atalaya'), ('ruined_chapel', 'Ruined chapel', 'Ermita en ruinas'), ('bandit_camp', 'Bandit camp', 'Campamento de bandidos'), ('toll_bridge', 'Old toll bridge', 'Puente del portazgo')):
    TEXTS[f'structure.{ID}.{k}'] = (en, es)
for k, (en, es) in RACES.items():
    TEXTS[f'structure.{ID}.ruin_{k}'] = (f'First {en.lower()} house', f'Primera casa {es}')
    TEXTS[f'structure.{ID}.inn_{k}'] = ('Crossroads inn', 'Venta del cruce')
TEXTS |= {f'law.{ID}.kind.inn': ('Crossroads inn', 'Venta del cruce'), f'people.{ID}.hint.realm.inn': ('If the night catches you on the road, ask for a bed at %s. %3$s.', 'Si te pilla la noche de camino, pide cama en %s. %3$s.')}
# what can be read on the lecterns: title and pages
TALES = {
    'chapel': (('Register of the hermitage', 'Libro de la ermita'),
               ('Year of the long frost. The bell has fallen through the floor of the tower. Nobody was hurt. We shall ring a pot until spring.', 'Año de la helada larga. La campana ha atravesado el suelo de la torre. No hubo heridos. Hasta la primavera tocaremos con una olla.'),
               ('Under the nave there are older stones than ours. The mason says that they are of the time of the first seals, and that one should not dig further.', 'Bajo la nave hay piedras más viejas que las nuestras. El cantero dice que son del tiempo de los primeros sellos y que no conviene cavar más.'),
               ('I am the last one. I leave the candles lit and the door open. Whoever comes in from the rain owes us nothing.', 'Soy la última persona que queda. Dejo las velas encendidas y la puerta abierta. Quien entre huyendo de la lluvia no nos debe nada.')),
    'bridge': (('Accounts of the toll', 'Cuentas del portazgo'),
               ('On foot, one coin. With a cart, three. Dragonborn who offer to fly over it: nothing, but they take their shoes off all the same.', 'A pie, una moneda. Con carro, tres. Dracónidos que presumen de cruzar volando: nada, pero que se limpien las botas igual.'),
               ('Since the capital made its own road, nobody comes by. I have paid myself the last toll and I am going to the city. The box stays: I could not lift it.', 'Desde que la capital abrió su camino, por aquí no pasa nadie. Me he cobrado a mí el último portazgo y me voy a la ciudad. La caja se queda: no pude con ella.')),
    'ruin_human': (('The first hearth', 'El primer hogar'),
                   ('We had no breath of our own, nor horns, nor long lives. We had hands, and we lent them to each other. That is how the first village was built.', 'No teníamos aliento propio, ni cuernos, ni vidas largas. Teníamos manos y nos las prestamos. Así se levantó la primera aldea.'),
                   ('Queen Aldara closed the crypt below the hill with the first seal. She went in with twelve and came out with a key. She never told what she had seen.', 'La reina Aldara cerró con el primer sello la cripta del cerro. Entró con doce y salió con una llave. Nunca contó lo que vio.')),
    'ruin_elf': (('Song of the roots', 'Canto de las raíces'),
                 ('When the breath of the plants sighed, the forest stood up. We were asleep in its branches, and it has never put us down.', 'Cuando suspiró el aliento de las plantas, el bosque se puso en pie. Dormíamos en sus ramas y nunca nos ha dejado caer.'),
                 ('Ilvaran sang for nine days before the roots that drank blood, until they closed over the wound. If they open again, sing the same.', 'Ilvaran cantó nueve días ante las raíces que bebían sangre, hasta que se cerraron sobre la herida. Si vuelven a abrirse, cantad lo mismo.')),
    'ruin_dwarf': (('Measures of the forge', 'Medidas de la fragua'),
                   ('Depth: as far as the heat allows, and one step more. The breath of fire does not burn whoever greets it first.', 'Hondura: hasta donde deje el calor y un paso más. El aliento del fuego no quema a quien lo saluda primero.'),
                   ('King Durgan shut the Forge with his own hammer on the inner side. We hear him knock once a year. We knock back.', 'El rey Durgan cerró la Forja con su propio martillo, por dentro. Una vez al año lo oímos golpear. Nosotros respondemos.')),
    'ruin_orc': (('Tally of tusks', 'Cuenta de colmillos'),
                 ('The titans wanted soldiers and made fun of us when we said no. The first chief, Grumsha, broke the tooth of one of them. It is the lintel of this house.', 'Los titanes querían soldados y se rieron cuando dijimos que no. Grumsha, primera jefa, le partió un diente a uno. Es el dintel de esta casa.'),
                 ('A tent can be moved. A promise cannot. We promised to watch the tower, and we have moved the tents around it ever since.', 'Una tienda se mueve. Una promesa, no. Prometimos vigilar la torre y desde entonces movemos las tiendas a su alrededor.')),
    'ruin_dragonborn': (('Scales and names', 'Escamas y nombres'),
                        ('We are not children of dragons. One of them lay down to die by our fire, and gave each of us a scale so as not to be alone.', 'No somos hijos de dragones. Uno se echó a morir junto a nuestro fuego y nos dio una escama a cada cual para no irse en soledad.'),
                        ('Vharox, the first king, kept his in the volcano. When the ash rises, he asks whether we still remember his name. Say it aloud.', 'Vharox, el primer rey, guardó la suya en el volcán. Cuando sube la ceniza, pregunta si aún recordamos su nombre. Decidlo en voz alta.')),
    'ruin_feline': (('Under the sand', 'Bajo la arena'),
                    ('The wind buried three of our cities. We built the fourth one with flat roofs, so as to sweep it every morning.', 'El viento enterró tres ciudades nuestras. La cuarta la hicimos con techos planos, para barrerla cada mañana.'),
                    ('Queen Neferi went down to the tomb of sand and left a guard that does not sleep. Do not answer her if she speaks to you with your own voice.', 'La reina Neferi bajó a la tumba de arena y dejó una guardia que no duerme. No le respondáis si os habla con vuestra propia voz.')),
    'ruin_lycan': (('Three moons', 'Tres lunas'),
                   ('The first moon we ran away from it. The second one we ran after it. The third one we understood that we ran with it.', 'La primera luna huimos de ella. La segunda corrimos tras ella. La tercera entendimos que corríamos con ella.'),
                   ('Old Skarn bit the ice where something was breathing, and it has not breathed since. His teeth are still there. Nobody has gone to fetch them.', 'El viejo Skarn mordió el hielo donde algo respiraba, y no ha vuelto a respirar. Allí siguen sus dientes. Nadie ha ido a por ellos.')),
    'ruin_tiefling': (('What the Abyss whispers', 'Lo que susurra el Abismo'),
                      ('They say that we came out of the Abyss. We only lived beside it, when nobody else wanted that land. One ends up with the look of the neighbours.', 'Dicen que salimos del Abismo. Solo vivíamos al lado, cuando nadie más quiso esa tierra. Al final te pareces a los vecinos.'),
                      ('Lady Mirzela sealed it with her shadow. That is why she cast none. If you see one that belongs to nobody, bow.', 'Doña Mirzela lo selló con su sombra. Por eso no tenía. Si veis una sin dueño, saludadla.')),
    'ruin_triton': (('Tide table', 'Tabla de mareas'),
                    ('High water: come in. Low water: come out. When the sea goes too far away, run: it is taking a breath.', 'Marea alta: se entra. Marea baja: se sale. Cuando el mar se retire demasiado, corred: está tomando aliento.'),
                    ('King Nereon asked the breath of water for a grave without stones. We put these ones here so that he may find the shore.', 'El rey Nereón le pidió al aliento del agua una tumba sin piedras. Pusimos estas aquí para que encuentre la orilla.')),
    'ruin_fae': (('Rules of the dance', 'Reglas del baile'),
                 ('One: do not step out of the ring. Two: do not give your name. Three: if the music stops, go on dancing.', 'Una: no salgas del corro. Dos: no des tu nombre. Tres: si la música calla, sigue bailando.'),
                 ('Titania the Small tied the wind to a flower for a whole war. When it withered, the war was over. We still plant them, just in case.', 'Titania la Menuda ató el viento a una flor mientras duró la guerra. Cuando se marchitó, la guerra había acabado. Seguimos plantándolas, por si acaso.')),
    'ruin_revenant': (('Diary of the second life', 'Diario de la segunda vida'),
                      ('Day one. I have got up. It was raining into the grave and there was work to do.', 'Día uno. Me he levantado. Llovía dentro de la tumba y había faena.'),
                      ('Mortien was the first one who came back, and he came back to hold a door from the inside. We take turns. It is not a bad job, there is no hurry.', 'Mortien fue el primero en volver, y volvió para sujetar una puerta desde dentro. Nos turnamos. No es mal oficio: no hay prisa.')),
    'ruin_stonekin': (('Written slowly', 'Escrito despacio'),
                      ('We were hill. The breath of earth asked who wanted to walk. Some of us are still thinking about it.', 'Éramos colina. El aliento de la tierra preguntó quién quería andar. Algunos todavía lo están pensando.'),
                      ('Great Basalt sat down on the gap where the Void came in. If he stands up one day, do not ask him to move: ask him how he is.', 'El Gran Basalto se sentó sobre la grieta por la que entraba el Vacío. Si un día se levanta, no le pidáis que se aparte: preguntadle cómo está.')),
}
for k, (title, *pages) in TALES.items():
    TEXTS[f'tale.{ID}.{k}'] = title
    for i, page in enumerate(pages): TEXTS[f'tale.{ID}.{k}.{i + 1}'] = page
for k, en, es in (('university', 'The library is open to all: books, maps and mages.', 'La biblioteca está abierta a todos: libros, mapas y magos.'), ('arena', 'Seats for the whole city around the sand where the best ones train.', 'Gradas para toda la ciudad en torno a la arena donde entrenan los mejores.'),
                  ('theatre', 'A stage under the sky. Sit where you like.', 'Un escenario al aire libre. Siéntate donde quieras.'), ('baths', 'Warm water under a great dome.', 'Agua caliente bajo una gran cúpula.')):
    TEXTS[f'law.{ID}.plan.what.{k}'] = (en, es)
TEXTS[f'building.{ID}.court'] = ('Palace', 'Palacio')
