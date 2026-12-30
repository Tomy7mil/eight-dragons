# Ice and Fire CE — port a Minecraft 26.4.1 (NeoForge)

Port **no oficial** de [Ice and Fire: Community Edition](https://github.com/IAFEnvoy/IceAndFire-CE) a Minecraft 26.4.1 con NeoForge, con contenido nuevo.
No está afiliado ni respaldado por IAFEnvoy, el equipo de Ice and Fire CE ni Alexthe666. No reportes bugs de este port a ellos.

## Estructura

| Carpeta | Qué es | Origen (commit importado) |
|---|---|---|
| `iceandfire/` | El mod Ice and Fire CE | IAFEnvoy/IceAndFire-CE `master` @ `991b30c` (v2.2.3, MC 26.1.2) |
| `uranus/` | Librería de modelos y animaciones | IAFEnvoy/Uranus `master` @ `7f52114` (v3.0, MC 26.1.2) |
| `jupiter/` | Librería de configuración | IAFEnvoy/Jupiter `main` @ `1d4dfc2` (v2.4.3) |
| `spartanweaponry/` | Spartan Weaponry (katanas, alabardas, lanzas...) | Oculifelis/SpartanWeaponryUnofficial-26.1.2 @ `03d8f81` |
| `spartanfire/` | Armas de Spartan con materiales de Ice and Fire | Mai-xiyu/spartanfire-neoforge-1.21.1 @ `21dec78` |
| `elements/` | Dragon Elements: dragones, cuevas, nidos y equipo de elementos nuevos (agua, planta, tierra, viento y arcano) | Propio; los dragones reutilizan los esqueletos y animaciones de Ice and Fire |
| `grimoires/` | Grimorios de Dragón: magia de los siete elementos y arcana | Propio, escrito desde cero |
| `skills/` | Senda del Dragón: árbol de habilidades | Propio, escrito desde cero |
| `heroes/` | Héroes de Dragón: linajes, vocaciones, atributos, runas y ficha de personaje | Propio, escrito desde cero. La letra de los títulos es Liberation Serif (OFL) |
| `realms/` | Reinos de Dragón: aldeas, ciudades, su gente, su fe y su ley | Propio, escrito desde cero |
| `arsenal/` | Arsenal: armaduras ligeras, de arquero, de hechicero y de archimago, y escudos | Propio, escrito desde cero |
| `packs/` | Mochilas de Dragón: mochilas que se llevan a la espalda | Propio, escrito desde cero |
| `dungeons/` | Mazmorras de Dragón: nueve mazmorras por pisos y sus criaturas | Propio, escrito desde cero |
| `deep/` | El Eco: el mundo que hay detrás del portal del warden | Propio, escrito desde cero; su música también, y sus sonidos son en parte propios y en parte los del juego, nombrados y no copiados |
| `aether/` | El Éter: el gemelo blanco y helado del Nether, detrás de una puerta de hielo eterno | Propio, escrito desde cero; suena con las voces y la música del Nether del propio juego, más graves, nombradas y no copiadas |
| `olympus/` | La ira del Olimpo: dieciséis jefes de la mitología griega y cuatro del Norte | Propio, escrito desde cero |
| `relics/` | Dragon Relics: 99 reliquias que se llevan puestas | Propio, escrito desde cero |
| `motion/` | Dragon Motion: animaciones, dos armas y manos visibles | Propio, escrito desde cero |
| `thevoid/` | The Void: el final del juego y su mundo | Propio, escrito desde cero; su música y casi todos sus sonidos también, y las voces de la criatura son del juego, nombradas y no copiadas |
| `beasts/` | Bestias: mañas y voces de todas las criaturas del juego original | Propio, escrito desde cero |

Todos forman un mismo mundo, **Eight Dragons**, y se reparten en un solo archivo (ver [Instalar](#instalar)).

El primer commit contiene el código original sin cambios, para que se vea con claridad qué se ha modificado en el port.

## La Crónica

`O` (o el botón de la ficha) abre la Crónica, el libro que une todos los mods: una historia común y una guía de todo lo que hay.

- **La historia**: el modo historia, que lleva por todos los mods (ver abajo). Es el primer marcador.
- **El mundo**: los siete alientos, el sueño de los dioses, los sellos, los doce linajes, las dos iglesias, la rueda de elementos y las runas.
- **Dragones, criaturas y Olimpo**: cada uno con su figura en movimiento, dónde vive, su elemento y qué teme. El texto se abre al vencerlo.
- **Mazmorras y reinos**: se abren al conquistarlas o al pisarlos. **Artes y oficios** explica cómo se usa cada cosa y con qué tecla.
- Los progresos de todos los mods están en un solo árbol, y sus teclas en una sola categoría de Controles.
- `/heroe chronicle <jugadores>` (operadores) la abre entera.

### La historia: «¿Quién rompe los sellos?»

Alguien rompe los sellos de los doce primeros reyes, y **Casilda**, una vieja cronista, escribe en un libro gemelo del tuyo para que lo averigües. Por el camino están **Lope Sinmapa**, que vende mapas y no sabe leerlos, y un señor muy educado que pregunta la hora. Un prólogo, diez capítulos y un final: 65 misiones cortas y 14 más por el camino, que enseñan cada mod usándolo.

| Capítulo | Por dónde pasa | Nivel |
|---|---|---|
| Prólogo · Tinta fresca | Linaje, la Crónica y Casilda | 1 |
| I · Migas de luz | Runas, don y habilidad, la Senda, los no muertos | 1-3 |
| II · Humo tras la colina | Plano, cama, vecinos, encargos, Lope, un acompañante | 3-6 |
| III · Lo que cabe a la espalda | Mochila, ordenar, armas de Spartan, dos armas o puños, arrojar, la primera casa de un linaje | 5-8 |
| IV · La primera página | Tinta, grimorio, hechizos, mesa de hechicería | 8-10 |
| V · El primer sello | Un piso, una reliquia, un temple, un mapa del tesoro, una mazmorra entera | 10-20 |
| VI · El papel vence a la lanza | Mapa de los reinos, asuntos de un lugar, un altar, el secreto de Casilda | 15-20 |
| VII · Siete alientos | Criaturas, la rueda, el primer dragón, armas de hueso, un huevo a elegir, dragón propio, los dragones nuevos, acero | 18-40 |
| VIII · Los que duermen | Teogonía, jefes del Olimpo, Torre del Coloso, Zeus | 25-60 |
| IX · Lo que queda dicho | Un warden, la puerta de las ciudades antiguas, el Eco, sus voces y quien las guarda | 50-60 |
| X · Las doce en punto | Un pedernal de hielo, la puerta de hielo eterno, los cowlings, los que hacen guardia y el Solsticio | 50-65 |
| Final · Las cuatro y diez | Cronos, Tifón y la vuelta a casa | 60-70 |
| XI · Lo que había antes | Odín, los tres cerrojos y The Void | 65-75 |

- **Empieza sola** en un mundo nuevo. En uno de antes se ofrece una vez: `O`, primer marcador, «Empezar la historia». Lo que ya habías hecho (también en «Tu camino») cuenta, con un solo resumen y sin pagarse otra vez, y sigues en el capítulo que te toca.
- **En pantalla**, a la derecha: la misión, qué hacer, cuánto llevas y una flecha con la distancia. Ahí mismo hablan los personajes, dos o tres frases cada vez. `Mayús+O` la oculta y la muestra; en la página se puede elegir que solo salga cuando cambia.
- **En la Crónica**: los capítulos, todo lo que se ha contado, cómo se hace cada cosa (con la receta del juego), nivel recomendado, avisos de peligro y recompensa.
- **«Guíame»** busca de verdad el sitio que toca (pueblo, taberna, tablón, templo, mazmorra sin conquistar, nido, guarida...), también en mundos viejos, sin frenar el juego. «Otro sitio» busca el siguiente.
- **Nada obliga.** Todo cuenta en cualquier orden y desde el primer día. «Dejar para luego» aparta una misión y sigue; «Hacer esta ahora» la retoma. Nada tiene límite de tiempo, y se puede «Descansar de la historia».
- **Quien ya la había terminado** encuentra abiertos los capítulos IX, X y XI. Quien estaba en el final lo acaba primero, y los nuevos vienen después.
- **Los personajes** vienen a ti: Casilda, en un pueblo; Lope, de día y en el campo; el del reloj, cuando estás en calma al aire libre. No se les puede hacer daño ni perder. Si pierdes el huevo que te da Lope, a los cinco días tiene otro.
- **En compañía** (se quita en la página): lo que consigue una persona cuenta para todas, estén donde estén; si no, solo lo que pasa a menos de 64 bloques. Lo que se aprende con las manos (ficha, don, Senda, dormir, plano, mochila, grimorio, hechizos, huevo y dragón) lo hace cada cual, sin frenar a nadie. Quien va por detrás se pone al día con un botón, con la mitad de las runas.
- **Para probar** (operadores): `/heroe historia <jugadores> info|start|rest|reset|old`, `do <misión>` la cumple, `to <misión>` salta hasta ella y `show <capítulo>` enseña su título. `old` hace como si el mundo fuera de antes.

## Rueda de elementos

Las ventajas valen para armas, hechizos, dragones y las criaturas de todos los mods, y salen en la descripción de los objetos.

| Elemento | Gana a |
|---|---|
| Fuego | Hielo, Planta |
| Agua | Fuego, Tierra |
| Hielo | Agua, Planta |
| Rayo | Agua, Viento |
| Planta | Tierra, Rayo |
| Tierra | Rayo, Viento |
| Viento | Fuego, Hielo |
| Arcano | A nadie, y nadie le gana: está en el centro de la rueda |

Las armas con sangre de un elemento hacen 8 de daño más a los dragones de los dos que vence; las arcanas, 3 más a cualquier dragón.

### Conjuntos de armadura de dragón

Las cuatro piezas del mismo elemento (escamas de cualquiera de sus colores, acero dracónico o mezcladas) dan un 25 % más de daño con sus armas y hechizos, la mitad de daño recibido de ese elemento y una ventaja propia:

| Elemento | Ventaja |
|---|---|
| Fuego | El fuego no te quema y la lava hace la mitad |
| Hielo | Nada te congela ni te ralentiza |
| Rayo | Corres más rápido y los rayos no te hacen daño |
| Agua | Respiras bajo el agua y nadas más rápido |
| Planta | Te curas poco a poco; ni el veneno ni las raíces te afectan |
| Tierra | Picas más rápido, las caídas hacen la mitad y tu armadura no se agrieta |
| Viento | Saltas más alto, las caídas no te hacen daño y nada te deja a la deriva |
| Arcano | El maná paga una quinta parte del daño que recibes (3 de maná por punto), los hechizos cuestan un 15 % menos y nada rompe tu protección |

## Dragon Elements

- **Dragón de agua**: cuatro colores (abisal, coral, perla y turquesa). Nada, lanza chorros y orbes de agua y crea remolinos. Dentro del agua el chorro avisa con el pecho y las rayas, y hace el mismo daño que en tierra. Sus huevos eclosionan dentro del agua.
- **Cueva de agua**: una gran cámara cerrada en el fondo del océano con la dragona madre dormida sobre su tesoro. Solo aparece en zonas sin explorar. `/locate structure iceandfire:water_dragon_cave` la encuentra.
- **Dragón de planta**: cuatro colores (florido, frondoso, fúngico y otoñal). Su aliento enraíza y envenena, dispara semillas que estallan en zarzas y hace brotar espinas del suelo. El sol lo cura. Sus huevos eclosionan sobre musgo, azalea u hojas que hayas puesto tú.
- **Cueva de planta**: un árbol hueco colosal en la jungla con la dragona madre dormida en el centro. Solo aparece en zonas sin explorar. `/locate structure iceandfire:plant_dragon_cave` la encuentra.
- **Dragón de tierra**: cuatro colores (geoda, granito, malaquita y terracota). Escupe rocas que agrietan la armadura, lanza un peñasco, hace brotar púas del suelo y provoca temblores que solo hieren a quien pisa el suelo. Sus huevos eclosionan sobre barro, adobe, arcilla, terracota, calcita, caliza o amatista.
- **Cueva de tierra**: una montaña hueca con una geoda gigante dentro, donde duerme la dragona madre. En las mesetas toma sus franjas de colores. `/locate structure iceandfire:earth_dragon_cave` la encuentra.
- **Dragón de viento**: cuatro colores (cirro, crepúsculo, céfiro y tempestad). Es el más rápido volando, suelta tornados que levantan a sus presas, las barre con un golpe de alas y, a media vida, levanta un muro de viento que desvía las flechas. Sus huevos eclosionan sobre lana o heno, a cielo abierto.
- **Cueva de viento**: una isla que flota sobre el terreno, con cerezos y nubes, a la que se sube por una espiral de islotes. La dragona madre duerme dentro. `/locate structure iceandfire:wind_dragon_cave` la encuentra.
- **Dragón arcano**: el octavo elemento. El dragón del End es uno de ellos, el padre de todos. Cuatro colores: medianoche, luz estelar, astral y nebulosa. No hay ninguno salvaje.
  - **De dónde sale**: cada vez que cae el dragón del End, cada jugador que estaba en la isla recibe un huevo de color al azar, 12 escamas de ese color (medio conjunto), 8 frascos de sangre y un corazón. Los que cayeron en ese combate también: al reaparecer, o en cuanto vuelvan a pisar el mundo si es extremo. Si no hay sitio en el inventario, queda todo flotando a sus pies y solo su dueño puede cogerlo. El huevo de dragón del propio juego sigue saliendo aparte.
  - **Eclosión**: sobre una mesa de encantamientos o de hechicería (hay que ponerlo agachado, o se abre la mesa), o con cuatro bloques de amatista alrededor. Las estrellas que rodean al huevo indican que está bien puesto. Tarda lo mismo que los demás.
  - **Aliento**: un rayo recto de luz que también hiere, con tres quintas partes del daño, a quien se cruza. Atraviesa la mitad de la protección de los encantamientos. Su esfera se pliega en una singularidad que arrastra a los enemigos y estalla sin romper bloques. Las singularidades de un jugador o de su dragón no tocan a amigos, compañeros, aldeanos ni ganado.
  - **Sin jinete** abre singularidades bajo sus presas y lanza estrellas que las persiguen. A media vida se envuelve en runas que paran la mitad de los golpes. Se cura de noche al raso y en el End. Sus runas se encienden cuando usa magia.
  - **Su aliento**: un haz de luz del color del dragón, con anillos que corren por él. Montado, con la `R` pulsada un segundo o más, desde la etapa 2. Iris trae la `R` y la `K` para recargar y apagar los shaders: el pack se las cambia a `Alt+R` y `Alt+K` para que no estorben al aliento, a la habilidad del oficio ni a la Senda (`dragonheroes/client/FreeKeys.java`).
  - **Dragón y mago**: quien lo monta gana entre 1,8 y 5 de maná por segundo según su etapa, y cualquiera a menos de 12 bloques, la mitad. Su aliento crece con el poder arcano del jinete, hasta un 50 % más.
  - **Lirio de las estrellas**: crece en las islas del End; también se fabrica con otro lirio de dragón, un fragmento de amatista y una perla de ender. Sirve para el estofado con el que crían dos dragones arcanos.
- **Nidos**: agua, planta, tierra y viento tienen también nidos pequeños (`iceandfire:<elemento>_dragon_roost`) con un dragón joven, como los de fuego, hielo y rayo.
- **Equipo**: escamas, hueso con sangre y acero de dragón de cada elemento, con las mismas recetas que los demás elementos, incluidas las armas de Spartan.
- **Efecto Enraizado**: casi no deja andar ni saltar y aumenta el daño recibido de fuego y hielo. Los golpes a plena fuerza hacen brotar zarzas alrededor del enemigo y curan un poco.
- **Efecto Agrietado**: quita armadura y aumenta el daño recibido de agua y planta. Los golpes a plena fuerza sacuden el suelo alrededor del enemigo y endurecen a quien golpea.
- **Efecto A la deriva**: el enemigo flota, pega más flojo y más despacio y recibe más daño de rayo y tierra. Los golpes a plena fuerza lo lanzan al aire en un torbellino y dan velocidad a quien golpea.
- **Efecto Protección rota**: los encantamientos paran la mitad de la magia y los hechizos hacen un 15 % más de daño. Los golpes a plena fuerza con armas arcanas abren una singularidad pequeña y dan maná (4 con sangre, 7 con acero).
- **Efecto Empapado**: frena, impide arder y aumenta el daño recibido de hielo y rayo. Los golpes a plena fuerza levantan una ola que alcanza a los enemigos cercanos.

### Dragones que viven

Todos los dragones, de cualquier elemento y edad, se mueven con el mismo cuerpo nuevo. No hay que activar nada y sirve para los que ya tienes. Las reglas de combate no cambian.

- **Pies en el suelo**: cada pata busca el bloque que tiene debajo y se queda donde pisa. Al girar o andar da pasos, en las cuestas inclina el cuerpo y, cuanto más corre, más galopa. Los grandes van despacio y pesan; las crías, deprisa.
- **Vuelo**: bate las alas para subir, acelerar o quedarse quieto, y planea cuando ya lleva velocidad. Baja el ala abierta, la sube plegada, se inclina en las curvas según lo rápido que vaya y pliega las alas al caer en picado. Despega agachándose y saltando, y aterriza frenando con las alas y las patas por delante.
- **El cuerpo entero**: el cuello acompaña a la cabeza, la cola llega tarde y descansa en el suelo, y crines, hojas, plumas y aletas se erizan al rugir.
- **En calma** mira a los lados, bosteza, se estira, se sacude, se acicala, recoloca las alas, olisquea o escarba. Duerme enroscado, a veces sueña, y se despereza al despertar. Las crías saltan sobre presas imaginarias y se persiguen la cola; al salir del huevo se tambalean y se sacuden.
- **Caricias**: clic derecho con un pincel, a cualquier edad. A uno de segunda etapa (25 a 49 días), también con la mano vacía. Si le das de comer en la mano, lo verás masticar y tragar.
- **Antes de cada aliento** se le hincha el pecho, echa el cuello atrás y unas rayas del color de su elemento suben desde el vientre hasta la boca. Dura un segundo, el mismo que ya tardaba en salir: es el aviso para apartarse. Ahora avisa siempre, también si encadena alientos.
- **Alientos de fuego, hielo y rayo**: lenguas de fuego con corazón blanco, brasas y humo; niebla con astillas, copos, dos hilos de luz y escarcha y cristales que crecen en el suelo; y rayos que se bifurcan, corren por la tierra y dejan resplandor. Todos echan su luz alrededor. Sus bolas estallan de verdad. Salen siempre de la boca, igual que los otros alientos, y se ven desde tan lejos como el propio dragón. Si montas en primera persona, el chorro es más fino para que veas a qué apuntas. Con «Partículas: reducidas» o «mínimas» se dibujan menos.
- **Así mueren**: si lo derribas en pleno vuelo, el aire le levanta las alas, una se le pliega antes que la otra y cae en espiral, de cabeza, con las patas y la cola detrás. A veces da un último aletazo que ya no lo sostiene. Los jóvenes dan vueltas; los viejos caen como un árbol. Al chocar levanta tierra, resbala y el cuello es lo último que golpea. En el agua se hunde despacio. De pie se tambalea, intenta levantarse una vez más y se desploma: segundo y medio las crías, unos cuatro segundos los más viejos. Suelta un último aliento de su elemento, las rayas del pecho brillan por última vez y se le apagan los ojos. Dormido o sentado, simplemente se deja ir. Cerca del golpe la imagen tiembla un poco; se quita con «Efectos de distorsión», en Accesibilidad. No rompe bloques ni hace daño al caer, y el botín se recoge como siempre. Las crías de menos de 5 días, que no dejan nada que recoger, se tumban y desaparecen a los tres segundos.

### El bestiario: huevos, crías y los ocho dragones

El bestiario de Ice and Fire cuenta ya todo lo nuevo. Se hace con tres manuscritos, y estos capítulos están abiertos en todos, también en los de mundos viejos: la introducción, **Huevos y crías**, los huevos de cada elemento y los dragones domesticados. Los demás (un capítulo por dragón, la rueda, los mausoleos...) se buscan como siempre: bestiario y tres manuscritos en su atril. En el índice, junto a cada huevo, el dragón que falta se ve con la tinta desvaída.

| Huevo | Dónde ponerlo | Cuánto tarda | Qué lo para |
|---|---|---|---|
| Fuego | Dentro del fuego; sobre netherrack no se apaga. En lava también vale | 6 minutos | Que se apague |
| Hielo | Dentro de un bloque de agua, que se hiela sola en menos de un minuto o dos | 6 minutos desde que se hiela | Romper el hielo: empieza de cero |
| Rayo | Donde le llueva encima, sin nada que lo tape (ni cristal) | 6 minutos de lluvia, seguidos o no | Que escampe |
| Agua | Dentro del agua; con un bloque basta | 6 minutos | Quitarle el agua |
| Planta | Sobre musgo, capa de musgo, azalea u hojas puestas a mano (las de un árbol talado se secan) | 6 minutos | Quitarle el bloque |
| Tierra | Sobre barro, adobe, arcilla, terracota de cualquier color, calcita, caliza o amatista | 6 minutos | Quitarle el bloque |
| Viento | Sobre un bloque de lana o una bala de heno, con el cielo encima (el cristal no molesta; una alfombra no vale) | 6 minutos | Un techo |
| Arcano | Agachado, sobre una mesa de encantamientos o de hechicería; o con cuatro amatistas alrededor o debajo | 6 minutos | Quitarle la mesa o una amatista |

- **Solo cuenta con alguien cerca**: lejos, el huevo espera y luego sigue por donde iba. De un golpe se recoge, pero empieza de cero. La habilidad Incubadora de la Senda acorta la espera, también la de los huevos metidos en hielo, y Crianza, la niñez.
- **De dónde salen**: del cuerpo de una hembra de 75 días o más (las de las cuevas), junto con el corazón; de una pareja tuya, y los arcanos, del dragón del End. La cría es de quien puso el huevo.
- **Crecer**: un día cada 20 minutos contigo cerca, o uno por cada comida de dragón. Se sube al hombro hasta los 24 días (en 26.4 no podía: el juego no deja que nada vaya sobre un jugador), te lleva desde los 50 y tiene crías desde los 75. La carne lo cura, pero no lo hace crecer.
- **Una pareja** cría con el estofado de su lirio, despierta: los de rayo duermen de día. El huevo es del dueño de la madre, y el nido ya no se come cofres ni nada construido.
- **Un cuerpo**: llenar todos los frascos ya no hace perder el corazón ni el huevo.
- Con Mayús, la ficha de cada huevo dice su elemento, dónde se abre y cuánto tarda; JEI y la Crónica dicen lo mismo.
- En el libro, la rueda del ratón pasa las páginas, cada dibujo dice su nombre y la tabla de huevos lleva a cada capítulo.

### Dónde vive cada dragón

Las siete clases siguen la misma regla: tiran un dado y ninguna guarida sale a menos de 320 bloques de otra (270 si es un nido). Las frecuencias están ajustadas para que haya más o menos las mismas de cada elemento. Solo aparecen en zonas sin explorar.

| Elemento | Biomas |
|---|---|
| Fuego | Desierto, playa, costa rocosa y llanura |
| Hielo | Llanuras, playas, ríos, taigas y océanos helados, púas de hielo y montañas nevadas |
| Rayo | Sabanas, llanura de girasoles, pantano y manglar |
| Agua | Océanos sin hielo (las cuevas, en los profundos) |
| Planta | Junglas y bosques (menos los de abedules) |
| Tierra | Mesetas, picos rocosos y taigas sin nieve |
| Viento | Praderas, arboledas de cerezos, bosques de abedules y colinas ventosas |

### Los mausoleos

Cada elemento enterró a los suyos a su manera. El del hielo era el único; ahora hay ocho, y en cada uno queda lo que se salvó de una forja de dragón de **su** elemento.

| Elemento | Cómo es | Dónde | Quién lo guarda |
|---|---|---|---|
| Hielo | El de siempre | Tierras nevadas | Los Terrores |
| Fuego | Un monte negro que humea, con un pozo de lava tras un cristal | Desierto y llanura | Diablillos de la forja, empusas, cubos de magma, armaduras vivientes, gólems de escoria y un mago renegado |
| Rayo | Una cúpula de cobre verde entre ocho obeliscos | Sabanas, llanura de girasoles, pantano y manglar | Guardias de hueso, observadores, gárgolas, armaduras vivientes, autómatas y un mago renegado |
| Agua | Un pozo en el mar, bajo un anillo de arcos: se baja por la pared, junto a una cascada | Océanos sin hielo | Ahogados (la mitad, con tridente), muertos de Hel, guardias abisales y un nigromante |
| Planta | Un túmulo con un árbol encima y una bodega entre sus raíces | Junglas y bosques (menos los de abedules) | Espinillos, esqueletos de ciénaga, sátiros, hijas de Aracne, gárgolas, armaduras vivientes y un chamán de las raíces |
| Tierra | Un foso, y dentro un edificio de una sola pieza con el tejado a ras de suelo | Mesetas, picos rocosos y taigas sin nieve | Zombis momificados, escorpiones, momias reales, gárgolas, armaduras vivientes y un nigromante |
| Viento | Una sala blanca sobre arcos, a la que se sube por dentro de una torre | Praderas, arboledas de cerezos, bosques de abedules y colinas ventosas | Arpías, hoplitas, gárgolas, einherjar, armaduras vivientes y un mago renegado |
| Arcano | Una esfera negra con dos anillos que nadie sujeta | Islas exteriores del End | Sombras, acechadores del vacío, observadores, armaduras vivientes y magos renegados |

- **Dentro**, en los ocho: dos pisos, siete ladrillos y una entrada de forja de su elemento, 17 cofres y 13 jaulas de las que salen los guardias, haya luz o no. En los cofres hay sangre, corazón y carne de su dragón, y ladrillos de sus muros.
- **La reja** se abre con la *llave del sepulturero*, la misma para todos. La sueltan, una de cada diez veces, el lich de la nieve, los magos renegados, los nigromantes y los chamanes de las raíces. Estos tres también rondan de noche por esas tierras, tan de vez en cuando como el lich. A mano, los muros no se rompen.
- **Buscarlos**: `/locate structure iceandfire:mausoleum_fire` (y `_lightning`, `_water`, `_plant`, `_earth`, `_wind`, `_arcane`). Salen en el mapa como el del hielo. En mundos que ya existen, solo en zonas sin explorar.

## Grimorios de Dragón

Mod de magia propio que usa los materiales de Ice and Fire. Todo el código y las texturas son originales.

- **Grimorios**: se llevan puestos en su ranura de Curios (clic derecho para equipar o intercambiar). Cada uno trae sus hechizos; el dracónico trae los 28 clásicos y ocho páginas en blanco.
- **Hechizos**: 64, ocho de cada elemento, contando el arcano, que es neutral. Gastan maná y tienen tiempo de recarga.
- **Pergaminos**: cada hechizo tiene el suyo. Salen en cofres de todo el mundo, en las guaridas (los de su elemento), en monstruos fuertes y en las torres de hechicero. Los raros, épicos y legendarios traen hasta nivel V y runas. Agachado y con clic derecho se lanzan una sola vez.
- **Runas**: Gemelos (el hechizo sale dos veces), Trillizos (tres), Fuerza, Persistencia, Amplitud, Rapidez, Ahorro, Presteza, Eco (se repite) y Sangre (cura).
- **Mesa de hechicería**: graba pergaminos en el grimorio, fusiona dos del mismo hechizo (suben de nivel y juntan sus runas), arranca o copia páginas, engasta gemas y tiñe códices. Cuesta tinta arcana y niveles.
- **Códices**: seis grimorios personalizables. Cada uno se fabrica con el anterior y conserva sus páginas, gemas y color.

| Códice | Maná | Daño | Páginas | Gemas |
|---|---|---|---|---|
| De cuero | 40 | | 3 | 1 |
| Dorado | 100 | | 5 | 1 |
| De hueso de dragón | 180 | +5 % | 7 | 2 |
| De acero de dragón | 280 | +10 % | 9 | 3 |
| Celestial | 420 | +20 % | 12 | 4 |
| Eterno | 650 | +35 % | 16 | 5 |

- **Gemas**: una por elemento; engastada en la tapa da un 12 % más de daño con sus hechizos.
- **Torre de hechicero**: cuatro pisos con cofres de pergaminos, una bruja, un ilusionista y una mesa de hechicería arriba. `/locate structure dragon_grimoires:mage_tower` la encuentra.
- **Varitas**: un 35 % más de poder para los hechizos de su elemento.
- **Magia arcana y dragones**: la escuela arcana cuenta como el elemento de los dragones arcanos: su varita, su grimorio y sus hechizos se suman a su armadura de dragón. El grimorio, las túnicas y las gemas arcanas (dos por frasco) se pueden fabricar también con las escamas, la sangre y el corazón que deja el dragón del End.
- **Túnicas**: aprendiz, hechicero, elemento y archimago, con más maná, más regeneración y más poder en cada escalón. Los números están en [Arsenal](#arsenal).
- **Conjunto de mago**: cuatro túnicas de un elemento dan 100 de maná más, un 20 % más de daño con sus hechizos y efectos que duran un 50 % más. Las cuatro de archimago dan 180 de maná, un 30 % y además sus hechizos cuestan un 15 % menos. Cuatro prendas de hechicero o mejores, aunque sean de elementos distintos, dan 80 de maná y un 8 % más con todos los hechizos. Cualquier otra combinación de cuatro prendas de mago, 50 de maná.
- **Grimorio y varita del mismo elemento**: un 25 % más de daño con sus hechizos.
- **Controles**: mantener `Z` abre la rueda de hechizos (con muchos hechizos, primero se elige el elemento), `V` lanza el elegido y el clic derecho con la varita también. Se cambian en Opciones > Controles.
- **Comandos** (operadores): `/grimoires cast <hechizo> [nivel] [runas]` y `/grimoires mana`.

### Recetas de los grimorios

**Grimorios**: arriba lo que les da poder, un libro en medio y alrededor la cubierta. **Códices**: el anterior en el centro, tinta encima y debajo, y alrededor aquello de lo que están hechos; los dos últimos piden un tesoro en vez de la tinta de abajo. **Varitas**: en diagonal, lo que brilla, la vara y el mango. **Mesa de hechicería**: como la de encantamientos, con amatista en vez de diamante.

| Qué | Con qué |
|---|---|
| Tinta arcana (×4) | Frasco de cristal, saco de tinta o saco de tinta luminosa, fragmento de amatista |
| Pergamino en blanco (×3) | 3 × papel, hilo |
| Mesa de hechicería | 2 × fragmento de amatista, libro, 4 × obsidiana |
| Grimorio de novicio | Fragmento de amatista, 3 × cuero, libro |
| Varita de aprendiz | Fragmento de amatista, 2 × palo |
| Gema de un elemento | 4 × fragmento de amatista, sangre de ese dragón |
| Gema arcana | 4 × fragmento de amatista, perla de ender |
| Grimorio de un elemento | Corazón de ese dragón, 3 × escamas suyas, grimorio de novicio |
| Grimorio arcano | Gema arcana, 3 × fragmento resonante, grimorio de novicio |
| Grimorio dracónico | Los siete grimorios de los elementos, estrella del Nether |
| Varita de un elemento | Su gema, varita de aprendiz, hueso de dragón |
| Varita arcana | Gema arcana, varita de aprendiz, fragmento resonante |
| Códice de cuero | 6 × cuero, 2 × tinta arcana, libro |
| Códice dorado | 6 × lingote de oro, 2 × tinta arcana, códice de cuero |
| Códice de hueso de dragón | 6 × hueso de dragón, 2 × tinta arcana, códice dorado |
| Códice de acero de dragón | 6 × lingote de acero de dragón (cualquiera), 2 × tinta arcana, códice de hueso de dragón |
| Códice celestial | 6 × fragmento resonante, tinta arcana, códice de acero de dragón, estrella del Nether |
| Códice eterno | 6 × lingote de netherita, tinta arcana, códice celestial, grimorio dracónico |
| Sombrero de aprendiz | 6 × lana, lapislázuli |
| Túnica de aprendiz | 7 × lana, lapislázuli |
| Pantalones de aprendiz | 6 × lana, lapislázuli |
| Botas de aprendiz | 2 × lana, 2 × lapislázuli |
| Túnicas de un elemento | Escamas de ese dragón y, en las juntas, lana. Ver [Arsenal](#arsenal) |
| Conjunto arcano | Fruta chorus horneada y, en las juntas, gema arcana; o como los demás, con escamas arcanas |

## Arsenal

Cuatro maneras de vestirse, de todos los materiales. Ninguna gasta la armadura anterior: se fabrican de una vez, con las formas de siempre del casco, el peto, los pantalones y las botas. Solo la netherita y la aetherita van sobre la de diamante, en la mesa de herrería, como las del juego.

| Estilo | De qué hay | Qué da |
|---|---|---|
| Pesada | La del juego y la de Ice and Fire | La que más protege |
| Ligera | Cuero, cobre, hierro, oro, diamante, netherita, aetherita, escamas y acero dracónico | Andar y golpear más rápido |
| De arquero | Los mismos materiales | Flechas más fuertes y tensar más rápido |
| De mago | Aprendiz, hechicero, elemento y archimago | Maná |

Conjuntos completos. «Pasa» es lo que queda de un golpe de 12:

| Material | Armadura (ligera y arquero) | Ligera: andar / golpear | Arquero: flechas / tensar |
|---|---|---|---|
| Cuero | 6 | +5 % / +6 % | +6 % / +8 % |
| Cobre | 8 | +5 % / +7 % | +8 % / +8 % |
| Hierro | 12 (pasa 9,1) | +6 % / +8 % | +10 % / +10 % |
| Oro | 9 | +8 % / +14 % | +8 % / +18 % |
| Diamante | 16 (pasa 6,2) | +8 % / +12 % | +14 % / +14 % |
| Netherita y aetherita | 17 | +9 % / +14 % | +16 % / +16 % |
| Escamas, ocho elementos | 19 (pasa 4,5) | +10 % / +16 % | +18 % / +18 % |
| Acero dracónico, ocho elementos | 25 (pasa 2,4) | +12 % / +20 % | +22 % / +22 % |

| Para comparar | Armadura | Pasa | Maná |
|---|---|---|---|
| Hierro | 15 | 7,7 | |
| Diamante | 20 | 3,8 | |
| Escamas de dragón | 26 | 2,4 | |
| Acero dracónico | 34 | 2,1 | |
| Hechicero | 14 | 7,6 | +180 |
| Túnica de elemento | 19 | 4,5 | +240 |
| Archimago | 23 | 2,4 | +400 |

Con golpes más fuertes la pesada se separa: solo ella tiene 24 de dureza.

- **Conjunto ligero** (cuatro piezas ligeras, de cualquier material): cada golpe seguido acelera el siguiente un 3 %, hasta un 15 %, y las caídas hacen un 30 % menos de daño.
- **Conjunto de arquero** (cuatro piezas de arquero): se anda a buen paso con el arco tensado, y una de cada cinco flechas vuelve a la mochila.
- **Las de escamas y acero dracónico** cuentan para el conjunto de su dragón, también mezcladas con las pesadas.
- **Recetas.** La forma es la de siempre, y en las juntas (cuello, hombros, rodillas y tobillos: dos huecos en cada pieza) va otra cosa:

| Armadura | Material | En las juntas |
|---|---|---|
| Ligera de cuero, cobre, hierro, oro o diamante | Ese material | Cuero seco |
| Ligera de escamas | Escamas de ese dragón | Cuero seco con sus escamas |
| Ligera de acero dracónico | Lingotes de su acero dracónico | Cuero seco con su aliento |
| De arquero | Lo mismo que la ligera | El mismo cuero, con plumas |
| Ligera o de arquero de netherita o aetherita | La de diamante, en la mesa de herrería | Su plantilla y un lingote |
| Hechicero | Diamantes | Lana |
| Túnica de elemento | Escamas de ese dragón (o, la arcana, fruta chorus horneada) | Lana (o gema arcana) |
| Archimago | Lingotes de su acero dracónico | Su gema |

| Pieza | Forma (M material, J junta) |
|---|---|
| Cabeza | `MMM` / `J J` |
| Pecho | `J J` / `MMM` / `MMM` |
| Piernas | `MMM` / `J J` / `M M` |
| Pies | `J J` / `M M` |

- **Cueros.** *Cuero seco*: cuero en la hoguera, el horno o el ahumador. *Con escamas*: cuero seco y una escama de ese dragón. *Con aliento*: cuero seco y un frasco de sangre en la forja de dragón, con el dragón soplando, igual que el acero dracónico. *Con plumas*: cualquiera de ellos y una pluma.

### Escudos

Tres clases, en nueve materiales. En la otra mano dan esto, de cobre a acero dracónico:

| Escudo | Cobre | Hierro | Oro | Diamante | Netherita y aetherita | Escamas | Acero dracónico |
|---|---|---|---|---|---|---|---|
| De torre: armadura / firmeza (y un 5 % más lento) | 1,5 / 12 % | 2 / 15 % | 2 / 14 % | 2,5 / 20 % | 3 / 25 % | 3,5 / 27 % | 5 / 35 % |
| Rodela: al golpear / al andar | 3 / 1,5 % | 4 / 2 % | 5,5 / 3 % | 5 / 2,5 % | 5,5 / 2,8 % | 6,5 / 3,2 % | 9 / 4 % |
| Guarda de mago: maná / regeneración | 28 / 8 % | 32 / 9 % | 46 / 12 % | 40 / 10 % | 46 / 11 % | 54 / 13 % | 80 / 18 % |

La guarda de aprendiz da 25 de maná. Las de dragón suman un 6 o un 10 % a la magia de su elemento. El oro se rompe pronto, pero es ligero y guarda mucho maná.

| Escudo | Al levantarlo |
|---|---|
| De torre | Cubre también los lados, y un hacha lo quita menos tiempo. Tarda un instante en subir |
| Rodela | Sube al momento. Justo antes del golpe (0,4 s) aturde al enemigo, no se gasta y da un 25 % más de velocidad de ataque. Cubre menos por los lados |
| Guarda de mago | Lo que para se paga con maná, 2 por punto, y mientras quede no se gasta. Con la varita en la mano se levanta agachándose |

Se fabrican de una vez, sin gastar otro escudo; los de netherita y aetherita, en la mesa de herrería sobre el de diamante, como en el juego original:

| Escudo | Forma | Qué lleva |
|---|---|---|
| De torre | `MWM` / `MMM` / ` M ` | M: cobre, hierro, oro, diamante, escamas o acero dracónico. W: tablones |
| Rodela | ` M ` / `MJM` / ` M ` | J: cuero seco, con escamas o con aliento |
| Guarda de aprendiz | ` S ` / `SAS` / `LSL` | Palos, amatista y lapislázuli |
| Guarda de mago | ` M ` / `MGM` / `GMG` | G: amatista, o gemas de su elemento |

Los de dragón los hay en los ocho elementos, y quitan un 15 o un 25 % del daño del suyo solo con llevarlos en la mano.

**Quién los usa.** Los ladrones van de ligera y los arqueros, de arquero, del cuero al acero dracónico según su nivel; los magos, de aprendiz a archimago; los escuderos llevan escudo de torre y los espadachines, rodela. La herrería vende la ligera de hierro, los cazadores la de arquero y el cuero seco, y los monstruos dejan alguna.

El arte sale de `tools/arsenal_art` (`metals.py`, `suits.py`, `shields.py`, `icons.py`, `icons16.py` (los iconos de las ligeras y las de arquero, a partir de los de Ice and Fire), `badges.py`, `hides.py`, `data.py`).

## Senda del Dragón

Árbol de habilidades con 234 habilidades en nueve ramas. Se abre con `K` (se cambia en Opciones > Controles).

| Rama | El tronco | Camino izquierdo | Camino derecho |
|---|---|---|---|
| Mago | Más maná, hechizos más baratos, rápidos y fuertes | **El tejedor**: vive del maná. Meditar, sacar maná de los golpes, reliquias más rápidas y hechizos gratis | **El cataclismo**: enfrenta los elementos. Marcas, reacciones, hechizos encadenados y muertos que estallan |
| Guerrero | Daño, vida, armadura, armas a dos manos y un escudo que devuelve los golpes | **El berserker**: pega más cuanto peor está. Tajos a varios, segundo aliento y golpes que sacuden el suelo | **El centinela**: no se mueve. Protege a los suyos, contraataca y aguanta rodeado |
| Herrero | Equipo que dura más, piezas templadas o encantadas, yunque barato y forja de dragón | **El armero**: armas afiladas, placas con púas, buenos remiendos y coraza de dragón | **El fundidor**: ahorra metal, se cura junto al fuego y despierta el acero de dragón |
| Minero | Picar rápido, vetas enteras, más menas y botín de guaridas | **El prospector**: criba, cristales, obsidiana y vetas que crecen | **El espeleólogo**: sube bloques sin saltar, oye a los monstruos y abre túneles de una vez |
| Cocinero | Hornos, comida, bebida, huerto, pesca y carne de dragón | **El hortelano**: cultivos que crecen antes, se replantan solos y se recogen de golpe con la azada | **El tabernero**: especias, sobras, tragos que curan y banquetes para toda la banda |
| Domador | Dragones, mascotas y monturas más fuertes, crianza y huevos | **El pastor**: gemelos, bestias más sanas y presas que os curan a todos | **El jinete**: pelear volando, pasar inadvertido ante dragones salvajes y recibir el don del tuyo |
| Arquero | Tensado, críticos, marcas, flechas gemelas y de dragón | **El montaraz**: camuflaje, pies de monte, cazar gigantes y no gastar flechas | **El tirador**: a la cabeza, a través de la armadura, de rebote y con una sola flecha |
| Ladrón | Velocidad, doble salto, evasión, puñaladas, veneno y bolsillos | **El acróbata**: dash con su propia tecla, saltos de pared, dos filos y caídas de halcón | **El asesino**: pasos que no se oyen, olfato para los cofres y golpe de gracia |
| Trato | Mejores precios, más confianza, encargos mejor pagados y más compañeros | **El mercader**: propinas, estanterías que no se vacían y compras que corren por cuenta de la casa | **El capitán**: todos a por el mismo, manos que curan, respeto y nadie se queda atrás |

- **Dash** (`X`, rama de Ladrón, tres rangos): sales disparado 4, 5 o 6 bloques hacia donde te mueves, y una vez también en el aire. Los golpes y las flechas que lleguen en ese instante (0,4 segundos) fallan; explosiones, lava, fuego y caídas no. Se recarga en 5, 4 o 3 segundos, con una línea fina bajo la mira mientras tanto. En el suelo se para al borde de un precipicio y delante de la lava; quien quiera saltar, que salte antes. Ocupa el sitio de «Voltereta»: quien la tuviera aprendida tiene el dash con los mismos rangos. `X` es también bajar con el dragón, pero solo cuando vas montado.
- **Puentes**: entre cada dos ramas hay una habilidad que se alcanza desde las dos y deja pasar de una a otra sin empezar por el centro.
- **La cima**: más allá de la última del tronco, una habilidad única por rama (8 puntos). Eco arcano, Coloso, Acero vivo, Filón madre, Mesa para todos, A mi llamada, Tormenta de flechas, Bomba de humo y Leyenda viva, que salva de la muerte a un aliado cada 5 minutos.
- **Puntos**: uno por nivel, hasta 1286, que es lo que cuesta el árbol entero. Cada nivel pide más que el anterior: 20 de experiencia el primero, 114 el 100, 444 el 400, 1154 el 900 y 1837 el último.
- **Sin avisos**: subir de nivel no suena ni saca carteles, y un talento por elegir tampoco. Un punto dorado en los botones `Senda` y `Ficha` del inventario dice que hay algo por gastar.
- **De qué se aprende**: de casi todo. Matar, picar, cocinar, forjar, lanzar hechizos, cosechar, pescar, domar y criar; y también comerciar, cobrar encargos, hablar con la gente, explorar, cabalgar, robar, parar golpes, romper sellos de mazmorra, dormir, escribir la Crónica y cumplir gestas. Al pasar el ratón por una rama pone qué enseña y cuánto. Repetir lo mismo sin parar da cada vez menos.
- **Encontrar algo**: arriba a la derecha hay un buscador (nombre o texto, sin acentos) y el botón `Puedo aprender`, que deja encendido solo lo que puedes comprar ya. `Intro` salta de una a otra. Junto a cada rama, un punto dorado si tiene algo a tu alcance.
- **Rangos**: en el tronco, hasta seis; los tres primeros dan lo que pone y del cuarto en adelante, tres cuartas partes cada uno. En los caminos, tres como mucho, y cada uno dice su número.
- **Últimas habilidades** del tronco y de los dos caminos: tres rangos de 5 puntos cada uno, y piden 15 gastados en esa rama.
- **Con medida**: lo que dan en combate los caminos se suma, y entre todos no pasa de un 25 % más de daño y un 12 % menos de daño recibido. Dan más cosas que hacer, no números sin fin.
- **Olvidar todo**: devuelve los puntos a cambio de niveles de experiencia, 30 como mucho.
- **Mundos de antes**: al entrar por primera vez, la experiencia que ya se había ganado se cuenta otra vez con los precios de ahora. Si lo aprendido no cabe en el nivel nuevo, se devuelven todos los puntos para repartirlos de nuevo, y un mensaje lo dice.
- **Comandos** (operadores): `/senda points|xp <jugadores> <n>`, `/senda level <jugadores> <nivel>` (si lo aprendido no cabe, devuelve todos los puntos), `/senda reset <jugadores>` y `/senda unlock <jugadores> <habilidad|rama|all> [rango]`.

## Héroes de Dragón

Al entrar por primera vez en un mundo eliges quién eres: linaje, aspecto y vocación.

**Linajes.** Cada uno añade rasgos 3D sobre tu skin (tres formas, ocho colores y seis detalles, que se cambian cuando quieras), tiene ventajas y desventajas y un don que se usa con la tecla `C`.

| Linaje | Lo bueno | Lo malo | Don |
|---|---|---|---|
| Humano | +15 % de experiencia en la Senda, +10 % de runas | Nada más | Determinación: cura y quita efectos dañinos |
| Elfo | Flechas +12 %, velocidad +5 %, algo más de alcance | −2 corazones | Paso del Bosque: invisible 6 segundos |
| Enano | Pica +20 %, +2 de armadura, pequeño | Más lento, brazos cortos | Piel de Yunque: Resistencia II |
| Orco | Daño +12 %, +2 corazones | Hechizos −20 %, más hambre | Grito de Guerra: fuerza al grupo, debilita enemigos |
| Dracónido | Fuego y alientos −40 %, +2 de armadura | Hielo +20 %, más hambre | Aliento del elemento de sus escamas |
| Felino | Salta más, cae mejor, sigiloso, asusta a los creepers | −1 corazón, mal nadador | Zarpazo |
| Licántropo | De noche +20 % de daño y más rápido | De día −5 %, la plata le hace +35 % | Aullido |
| Tiflin | Fuego −70 %, hechizos +10 %, +20 de maná | Curación −15 %, agua +25 % | Pacto de Sangre: vida por maná |
| Tritón | Respira y pica bajo el agua, nada +70 % | Fuego +25 %, lento en sitios secos | Marea |
| Feérico | +40 de maná, planea, diminuto | −3 corazones, daño −10 %, hierro +20 % | Polvo de Hada |
| Renacido | Los no muertos lo ignoran, inmune al veneno, poca hambre | Curación −20 %, fuego +20 % | Cosecha: roba vida |
| Pétreo | +5 de armadura, +2 corazones, firme | Más lento, se hunde | Temblor |

**Vocaciones.** Guerrero, Ladrón, Mago, Arquero, Herrero, Minero, Cocinero, Domador y Vagabundo. Cada una reparte de otra forma los atributos iniciales, da un rasgo propio, un equipo de salida, +25 % de experiencia en su oficio y la primera habilidad de su camino de la Senda ya aprendida. Además tiene **una habilidad propia con la tecla `R`** y una ventaja que está siempre. Crece en los niveles 10, 20, 35, 50 y 70, y desde el 20 se elige uno de sus dos caminos (cambiar de idea cuesta 300 runas).

| Vocación | Habilidad (`R`) | Siempre | Caminos |
|---|---|---|---|
| Guerrero | Carga: embistes, apartas y acabas con un gran tajo | Hasta +25 % de daño cuanto más herido | Rompesuelos: llega más lejos y aturde · Estandarte: Fuerza y Resistencia al grupo |
| Ladrón | Paso sombrío: sales por la espalda de quien miras | Agachado no se te ve; golpe de sombra ×2,5 | Humo: ciega a los que dejas atrás · Dos sombras: un segundo paso |
| Mago | Estallido arcano: hiere, aparta y da corazones de más | Uno de cada cinco hechizos no cuesta maná | Égida: el triple de corazones y Resistencia II · Tormenta: tres oleadas |
| Arquero | Lluvia de flechas, hasta a 40 bloques | +30 % a quien aún no está herido | De fuego · Presa marcada: brilla y recibe +20 % |
| Herrero | Metal al rojo: +25 % de daño, fuego y el equipo se repara un 15 % | Hachas y martillos aturden una de cada cinco veces; una de cada cinco piezas sale templada | Forja ambulante: repara un 40 %, y el equipo de los demás · Escoria: −20 % de daño recibido y quema a quien te pega |
| Minero | Galería: un túnel de 3×3 y las menas a la vista | Bajo tierra, Prisa minera y +10 % de daño | Derrumbe: rocas encima de los de delante · Zahorí: ves menas 30 segundos |
| Cocinero | Festín: alimenta, cura y da corazones al grupo; aceite hirviendo al resto | Come el doble de rápido y cada bocado cura | Banquete: cura más, con Fuerza y Velocidad · Aceite: el doble de daño, y frena |
| Domador | Dos lobos espirituales 25 segundos; cura y fortalece a tus bestias | Bestias +10 % de daño, −10 % recibido, y os curan sus presas | Gran manada: cuatro lobos · Una misma sangre: cura el doble, con Fuerza II |
| Vagabundo | Segundo aliento: te cura, limpia venenos y da velocidad | Sube bloques sin saltar y +20 % de runas | Hoguera: cura a los tuyos · Viento de cola: más lejos y más rápido |

**Runas y atributos.** Las criaturas dan runas, más cuanto más fuertes; los compañeros cercanos se llevan una parte, y trabajar en un oficio también da. Con ellas se suben ocho atributos. Al morir, las runas se quedan en ese sitio: vuelve a por ellas antes de morir otra vez.

| Atributo | Cada punto da (la mitad a partir de 40) |
|---|---|
| Vigor | +0,5 de vida |
| Mente | +4 de maná y +0,08 por segundo |
| Aguante | +0,2 de armadura, +0,05 de dureza, 1 % de firmeza y 1,5 % menos de hambre |
| Fuerza | +1,5 % de daño y +1 % al picar |
| Destreza | +0,9 % de velocidad, +1 % de velocidad de ataque y +1,5 % con flechas |
| Inteligencia | +1,5 % de poder de los hechizos |
| Fe | −0,8 % de daño de hechizos, +1,5 % de curación y +1 % contra no muertos |
| Arcano | +0,06 de suerte, +0,6 % de crítico y +1,5 % de runas |

**Niveles de los monstruos.** Más o menos uno de cada dos monstruos corrientes tiene un nivel; los demás son normales, sin nivel ni contorno, y como mucho conocen su primera maña (`monstersWithLevel` en `config/dragon_heroes-local.toml` cambia cuántos: 0.5 es la mitad). El nivel se saca al azar alrededor del de los héroes que haya cerca (más o menos entre la mitad y vez y media), con algo más lejos del punto de aparición, bajo tierra, en el Nether y en el End. Lo dicen un contorno fino de color, de un píxel y por fuera del cuerpo, solo si se le ve, y el número delante de sus corazones: blanco, verde desde el 10, azul desde el 20, morado desde el 35, naranja desde el 50 y rojo desde el 70. Con el nivel aguantan más frente a jugadores y compañeros, pegan más y dejan más runas, experiencia y mejor equipo; para guardias, gólems y demás criaturas son los de siempre. Los primeros niveles apenas pesan. Los jefes, los dragones y las grandes bestias no tienen.

| Dos personajes reales, en difícil, quietos y sin curarse | Antes | A su nivel |
|---|---|---|
| Matar un zombi | 0–0,5 s | 2–3 s |
| Lo que quita un golpe | 1–2 % de la vida | 8–15 % |
| Cinco monstruos a la vez, herrero de nivel 55 | acaba con el 100 % | acaba con el 27–36 % |

**Jefes.** Desde la versión 23, los del Olimpo tienen un 25 % más de vida y de daño, son algo más rápidos, más aún cuando les queda poca vida, y cuentan también a los compañeros y animales que lleves. Dos jugadores de nivel 52 y 55 con cuatro compañeros de nivel 25, apartándose de la mitad de los ataques:

| Jefe | Versión 22 | Versión 23 |
|---|---|---|
| Cerbero | 70 s | 91 s |
| Hidra | 64 s | 91 s |
| Zeus | 94 s | 134 s |
| Tifón | 141 s | 205 s |

El wither, el dragón del End, el guardián anciano, las grandes bestias de Ice and Fire y los dragones salvajes ya crecidos aguantan un 45 % más y pegan un 30 % más. Los dragones domados siguen igual.

**Equilibrio.** Medido con la versión 22, antes de esa subida. Segundos que aguanta cada jefe contra un guerrero solo. Los números salen de una prueba dentro del juego con un héroe automático que no muere ni se aparta: el primero, golpeando sin parar y siempre con salto; el segundo, golpeando el 60 % del tiempo. Una pelea de verdad dura más. Entre paréntesis, lo mismo sin que los grandes se endurezcan.

| Jefe | Diamante, nivel 25 | Acero de dragón y temple épico, nivel 60 | Todo al máximo y legendario |
|---|---|---|---|
| Minotauro (320 de vida) | 77–95 s (9–16) | 45–51 s (3–5) | 35–41 s (3–5) |
| Hidra (620) | 96–167 s (18–31) | 48–52 s (3–5) | 35–40 s (3–5) |
| Zeus (1150) | 135 s (52) | 90 s (11) | 81 s (10) |
| Cronos (1300) | — | — | 146 s |
| Tifón (1500) | 200 s (61) | 162 s (12) | 153 s (10) |

En los tres últimos el número es el del segundo guerrero, el que golpea el 60 % del tiempo.

**Los grandes se endurecen.** Un jefe del Olimpo se cubre cuando le llueven los golpes: cuanto más deprisa le quitas vida, menos le hace cada golpe, y también se cura menos. Da igual que sea con espada, arco, hechizos o dragones; los compañeros cuentan aparte, como otro jugador, y con dos de nivel 20 le quitas alrededor de un 30 % más. Ser más fuerte siempre ayuda (diez veces más daño es un 60 % más de rapidez), pero ningún equipo acaba con uno en diez segundos. Los golpes de los demás cuentan la mitad, así que ir con amigos sigue mereciendo la pena: entre dos se tarda, más o menos, una cuarta parte menos. Dragones y demás criaturas enormes se endurecen cuatro veces menos. Si les saltan chispas, es que están cubiertos. Se quita con `giantsHarden = false` en `dragon_heroes-local.toml`.

**Los dioses se miden contigo.** Zeus, Ares, Poseidón y Hades, y sobre todo Cronos y Tifón, que son los más fuertes, pelean más en serio cuanto más nivel tiene quien viene, desde el 20 hasta el 130. Con todo al máximo, entre armadura, habilidades y reliquias se paraba el 99 % de los golpes de Tifón; ahora un golpe de jefe quita siempre una parte de la vida, por mucha armadura que lleves: un golpe corriente de Tifón, del 10 % al 25 % antes de escudos de maná y reliquias, y nunca más del 42 % por esta regla. A quien llega justo le quitan lo de siempre. Lo que se esquiva o se para no hace nada. Desde la versión 24 miran también el equipo: cada pieza de acero de dragón cuenta (el arma un 40 % y cada pieza de armadura un 15 %; el hueso y las escamas, un tercio de eso), así que contra quien va entero de acero de dragón aguantan mucho más que contra quien va de diamante. Medido con los dos personajes reales y cuatro compañeros, esquivando la mitad de los golpes: de acero de dragón templado, Tifón 416 s, Cronos 385, Poseidón 382, Zeus 345–376 y Hades 305; con su equipo de diamante, Zeus 167. El wither, 395 y 182; el dragón del End, 502 y 324. Quien va cuerpo a cuerpo sin comer ni curarse puede caer. Se quita con `bossesAreFelt = false`.

- **Talentos**: uno cada diez niveles, a elegir entre tres de los 32 que hay, y doce como mucho. Fénix, Duelista, Matagigantes, Camino largo...
- **Maestría de armas**: ocho clases (espadas, hachas, lanzas, martillos, dagas, arcos, magia y puños) que suben con el uso hasta el nivel 20, a +1 % de daño por nivel. Desde el 5, uno de cada diecisiete golpes hace la mitad más; desde el 10, cada cuarto golpe seguido es un remate propio de esa arma, y desde el 15 los remates son la mitad más fuertes.
- **Bestiario**: la Crónica (`O`) cuenta lo que abates. En cuatro grados, cada criatura recibe hasta un 16 % más de tu daño, te hace hasta un 8 % menos y suelta más botín.
- **Némesis**: el monstruo que mata a un jugador gana nombre, vida y fuerza, y aguarda donde venció. La ficha dice dónde. Quien lo abate reparte runas y se lleva un trofeo con su nombre.
- **Gestas**: tres al día y una a la semana, que dan runas, experiencia de la Senda y runas doradas.
- **Descanso**: dormir la noche entera da diez minutos de +15 % de experiencia y runas; en una posada, casi diecisiete minutos de +25 %.
- **Ficha de personaje** (`N`, o el botón del inventario): atributos con el efecto de cada punto antes de gastarlo, linaje, títulos y aspecto. En «Aspecto», el botón «Figura» cambia la forma del cuerpo bajo tu skin; de serie se queda como está. Las armaduras, túnicas y reliquias siguen esa figura: en las mujeres, también en las de los pueblos, el peto se estrecha en la cintura y las mangas se ajustan a los brazos finos. Tapan lo mismo que las demás, y los brillos, adornos y tintes caen en su sitio.
- **Panel en el inventario**: nivel, atributos, vida, maná, daño, armadura y runas, junto a tus objetos.
- **Compañeros**: arriba a la izquierda, la vida de los demás jugadores, su linaje y hacia dónde están.
- **Títulos**: 41, por matar dragones, conquistar mazmorras, vencer a los dioses, acabar con némesis o cumplir gestas. Se ven sobre la cabeza y cada uno da una pequeña ventaja.
- **Espejo del Destino**: para volver a elegir linaje y vocación; devuelve las runas gastadas. Se fabrica o se encuentra.
- **Runas doradas**: cuatro tamaños, en los cofres.
- **Configuración** (`dragon_heroes-local.toml`): cantidad de runas, si se pierden al morir y qué se ve en pantalla.
- **Comandos** (operadores): `/heroe race|vocation|stat|runes|rebirth|ready|reset|craft|mastery|talent|gesta|chronicle|historia`.

### Una sola voz y una pantalla tranquila

Todo lo que un mod quiera decir (líneas de chat, avisos que entran por la esquina, títulos) pasa por `heroes/.../client/Quiet.java`, que lo cuenta **de una cosa en una cosa**:

- **Lo urgente** (alguien de los tuyos cae, te acusan, una guerra, una némesis) sale en el acto y pasa delante. **Lo demás** espera a un momento de calma: ni en combate, ni con una ventana abierta. **Lo pequeño** (entradas de la Crónica, progresos) se junta en una sola tarjeta, como mucho cada minuto y medio.
- **Los consejos** salen cuando sirven: la habilidad del oficio en la primera pelea, la Senda cuando hay un punto que gastar, el plano tras pasear un rato.
- **Al empezar una partida** no hay nada en pantalla mientras eliges personaje. Después, primero el mundo a solas, luego el nombre del lugar, luego la historia, con silencios en medio. Durante los primeros minutos nadie se te acerca a contarte nada.
- Las recetas nuevas y el aviso de chat sin verificar no salen nunca.
- Quien habla y está a la vista se lee sobre su cabeza; si no lo ves, en la tarjeta.
- **Avisos**, el último marcador de la Crónica, guarda los 120 últimos.

En pantalla **solo se ve lo que importa en ese momento**: los emblemas del don y del oficio, las reliquias y el maná entran con el primer golpe y se van; las runas, cuando ganas; el lugar, al llegar o si algo va mal; de tus amigos se ven siempre la vida, con su número, y el nivel; de los compañeros, la cara, el nombre, el nivel y una línea fina con la vida. La flecha de «Guíame» (mapas e historia) va arriba en el centro. **Con Tab pulsado se ve todo.** En Ajustes se puede volver a la pantalla completa.

### Una sola pantalla con siete páginas

Inventario (`E`), mochila (`B`), reliquias, personaje (`N`), Senda (`K`), mapa (`M`) y Crónica (`O`) llevan arriba la misma barra: se pasa de una a otra con un clic o con su tecla, sin cerrar nada. El último icono son los **Ajustes** de todos los mods. Otros mods añaden los suyos con `Options.add`, y su página con `HubPage`.

Todas las ventanas (las del juego, las de cada mod y las de JEI) comparten el tablero oscuro con hilo de oro. Las dibuja desde cero `tools/hero_art/windows.py`; de las del juego solo se toman las medidas de los huecos (`windows.json`). La columna de reliquias es la de Curios (LGPL) con otros colores. Quien ponga un paquete de texturas propio verá las suyas.

### Textos cortos, y el resto con Shift

Todo objeto dice en pocas líneas lo que es: rareza, nombre de su don legendario, elemento, conjuntos, encantamientos seguidos en una o dos líneas, y daño o armadura. **Con Shift** sale todo lo demás: mejoras del temple, qué hace el don, propiedades del arma, bonificaciones de los conjuntos y una frase por cada encantamiento, también los del propio juego. Un peto legendario pasa de 26 líneas a 9. El texto largo se ensancha antes que salirse de la pantalla. Buscar en JEI o en el inventario creativo sigue encontrando el texto entero (`dragonheroes/client/Brief.java`).

### Armadura sin tope

El juego deja de contar en 30 puntos de armadura y 20 de dureza. Aquí no: hasta 30 todo es como siempre, y de ahí en adelante lo que aún os llega se divide entre las veces que tenéis 30. Con 45 recibís un tercio menos de daño que con 30, y con 60 la mitad. Vale para jugadores y para quien los sigue; los enemigos no se endurecen, y lo mínimo que quita un golpe de un jefe tampoco cambia (`dragonheroes/Armour.java`).

### Receta del Espejo del Destino

| Qué | Con qué |
|---|---|
| Espejo del Destino | 5 × lingote de oro, panel de cristal, runa dorada radiante |
| Runas doradas | 4 iguales hacen una del rango siguiente |

### Botín común

`tools/loot/treasure.py` escribe qué puede haber en cada cofre del mundo, sea del mod que sea: tinta arcana, pergaminos en blanco, polvo de reliquia, armas, materiales de dragón, óbolos, objetos de fe, mapas... Cada tipo de lugar tiene sus probabilidades, y los cofres de otros mods reciben un poco de todo.

### Sonidos propios

`tools/sound_art/sounds.py` crea con numpy los 22 sonidos cortos del pack (`dragonheroes.Chimes`): subir de senda, habilidad nueva, encargo cumplido, confianza que sube o baja, piso superado... Son unos 10 dB más suaves que el del logro de Minecraft.

### Tumba

Al morir, todo lo que caería al suelo (inventario, armadura, reliquias, grimorio y mochila) y la experiencia entera quedan en una tumba con tu nombre y el emblema de tu raza. No se rompe, ni arde, ni la vuela una explosión; si algo la quitara, vuelve a aparecer con todo cuando su dueño se acerca. Solo la abre su dueño, y una flecha en pantalla te guía. Al abrirla cada cosa vuelve a su hueco; lo que no quepa espera dentro. Si caes al vacío, la tumba aparece en el último suelo que pisaste. Se puede desactivar en `dragon_heroes-local.toml` (`tombstone`, `tombstoneOnlyForOwner`).

### Sigilo del ladrón

Con la vocación de ladrón, agacharse medio segundo te vuelve invisible del todo, armadura incluida: los monstruos te pierden y los demás jugadores no te ven. Atacar o recibir un golpe te descubre durante tres segundos. El golpe desde las sombras hace 2,5 veces más daño (1,5 contra enemigos de 100 de vida o más).

## Reinos de Dragón

Aldeas de las doce razas, grandes villas y ciudades amuralladas, con gente que trabaja, reza, comercia, duerme… y se acuerda de quién le robó. Al llegar a un sitio aparece su nombre, y el ojo de la izquierda dice si alguien te ve.

**Lugares**

| Tipo | Quién vive | Qué tiene |
|---|---|---|
| Aldea | Una de las doce razas, 9-19 personas | Casas a su manera: humanos con entramado de madera, elfos entre árboles, enanos dentro de la montaña, orcos en un campamento, felinos de adobe, tritones bajo cúpulas en el mar, hadas en setas... |
| Aldea grande | Una de once razas (todas menos los tritones), unas 45 personas | De 25 a 35 edificios a la manera de su raza alrededor de una plaza, con taberna, herrería, templo, tiendas y guardia |
| Villa | Humanos, elfos, enanos, tiflin, licántropos, dracónidos o felinos, unas 70 personas | Unos 50 edificios: calles, mercado, taberna, herrería, templo, granjas y casas amuebladas |
| Ciudad amurallada | Unas 100 personas, católica o satánica | Murallas con torres, rastrillo, catedral o templo negro, palacio con cámara del tesoro, cuartel, celdas, barrios ricos y pobres |
| Capital de un reino | 180 personas con su rey y su reina: humanos católicos o satánicos, elfos, enanos, orcos o felinos | Unos 230 edificios tras una muralla con tres puertas: castillo en alto con salón del trono y cámara del tesoro, catedral, templo negro o gran santuario, universidad, arena, teatro, baños, cuatro tabernas y barrios ricos y pobres. Fuera, campos, molinos y hasta tres aldeas suyas unidas por caminos |
| Venta del cruce | Unas 11 personas de paso | Taberna con camas, establo y herrería u horno donde se cruzan dos caminos |

**No hay dos sitios iguales**

Cada sitio nuevo tiene su propio plano, que sale del terreno, de quién vive allí, de qué vive, de su riqueza y de su edad.

| Trazado | Cómo es |
|---|---|
| Encrucijada | Crecido alrededor de un cruce, con callejas que se bifurcan |
| Camino | Una calle larga que sigue el terreno, con casas a los dos lados |
| Prado | Casas en torno a un prado común |
| Terrazas | Escalones con muros y escaleras en una ladera |
| Orilla | Paseo junto al agua, con embarcaderos y barcas |
| Damero | Manzanas trazadas a cordel, de un sitio fundado de una vez |
| Dos barrios | Dos núcleos que crecieron hasta juntarse |
| Fuerte | Un fuerte pequeño y el arrabal a sus pies |
| Santuario | Anillos alrededor de un lugar sagrado |
| Claros | Corros de casas en un bosque, unidos por senderos |
| Hondonada | En el fondo de un hoyo del terreno |
| Peñón | Calles en espiral en torno a una altura |
| Canales | Un canal con puentes y barcas |

- **De qué vive**: del campo, del ganado, de la mina, del bosque, de la pesca, de la caza, de la artesanía, del comercio, de las armas, de la fe o de la magia. Cada cual tiene sus obras: molinos y graneros, rediles, escombreras y fundición, aserradero y carboneras, embarcaderos y ahumadero, tintes y alfar, lonja y almacenes, patio de armas, hospedería, torres de magos.
- **Casas por piezas**: planta en L, en T, con patio, en hilera, con soportales o en torre; tejados a dos aguas, a cuatro, escalonados, de mansarda o planos; porches, balcones, buhardillas, hiedra, chimeneas y jardines. Los materiales dependen de la tierra (nieve, desierto, pantano, montaña…) y del linaje. Dos vecinas nunca son iguales, tampoco por dentro.
- **Algo que recordar**: un roble enorme, las costillas de un dragón, un obelisco, una espada clavada, un reloj de sol, un barco varado, un círculo de piedras…
- **Ciudades y capitales**: la muralla sigue el trazado, con puertas donde llegan los caminos. El palacio puede estar en lo alto de una peña, junto al agua o pegado a la muralla, y cada barrio tiene su carácter.
- **Sitios que crecen**: algunos tienen casas en obras, con sus andamios. Si al sitio le va bien, las terminan delante de ti, bloque a bloque, y llega gente nueva a vivir en ellas. Lo que haya tocado un jugador se queda como está.
- Los sitios que ya existían en tu mundo no cambian: los nuevos trazados salen solo en zonas sin explorar.
- Para probar (operadores): `/reino family <trazado>` elige el trazado del siguiente `/reino build <tipo> <raza> [fe]`, `/reino grow` hace prosperar el sitio donde estás y `/reino check` lo recorre y dice si algo no está al alcance.

Las ciudades tienen tres entradas para ladrones: la hiedra de la muralla, la alcantarilla y el túnel de los contrabandistas. `/locate structure dragon_realms:<hamlet_raza|big_hamlet_raza|town_raza|city_catholic|city_satanic|kingdom|inn_raza>` las encuentra. Solo salen en zonas sin explorar.

**Dónde empieza un mundo nuevo**

- Los mundos nuevos empiezan en la plaza de la aldea, villa o ciudad más cercana que tenga sitio. Cada jugador entra ya con algo de confianza y diez días de permiso para pasar por la puerta. Vale también en modo extremo y en servidores.
- Sin cama propia, se reaparece en la taberna o el templo de ese lugar; fuera, si allí te buscan.
- Los mundos que ya tenías no cambian. `/reino spawn` (operadores) lleva el inicio al lugar conocido más cercano.

**Capitales.** Hay pocas, a unos dos mil bloques unas de otras: la gente habla de la más cercana, y en los postes de la plaza una flecha da su nombre, su dirección y a cuántos bloques está. La ley es la de una ciudad amurallada, y de día se puede ver el salón del trono.

**Casas en venta.** En aldeas grandes, villas, ciudades y capitales hay casas amuebladas y vacías (1, 2, 3 y 5). Se compran con clic derecho en el cartel «Se vende» de la puerta.

**Por los caminos.** Humilladeros, atalayas, ermitas en ruinas con una cripta, puentes de portazgo, campamentos de bandidos y la primera casa de cada uno de los doce linajes, con un libro que cuenta quién la levantó y qué selló.

**Orientarse**

- **Carteles**: sobre la puerta de cada sitio público (el de la taberna, más grande y con luz), postes con flechas en los cruces, el nombre y las normas a la entrada, y «Prohibido el paso» donde no se puede entrar.
- **Plano**: `M` dentro de una aldea, villa o ciudad abre su plano, dibujado desde arriba. Arrastra y usa la rueda para acercarte; al acercarte salen los nombres. Pulsa un sitio y una luz y una flecha te llevan hasta él.
- **Tablón de anuncios**: en la plaza y junto a la puerta. Tiene el plano, las normas y los **encargos**.
- **Encargos**: seis al día en cada lugar, ajustados a tu nivel: monstruos, dragones de un elemento, jefes del Olimpo, mazmorras enteras, provisiones o cartas. Uno de ellos es siempre especial: **escoltar** a alguien, **rescatar** a quien tienen los bandidos, **averiguar quién robó** preguntando a los vecinos, un paquete **contra reloj**, **montar guardia** de noche o cazar una bestia con nombre propio. Y hay cuatro **historias** de tres pasos, con una arqueta épica al final. Se llevan hasta tres a la vez, «Guíame» te enseña el camino y se cobran en el tablón. Si sois varios, cuentan para todos los que estén cerca.
- **Dónde se puede estar**: debajo del nombre del lugar sale el edificio y si es público, privado o prohibido. En un sitio prohibido (estancias del palacio, cuartel, prisión, cripta, murallas) el guardia que te vea te da diez segundos para salir. Con mucho aprecio, o un rango alto en su fe, puedes entrar.
- En los lugares creados con versiones anteriores todo esto aparece solo al acercarte. `/reino signs` (operadores) vuelve a poner los carteles que falten.

**Gente**

Personas adultas con cara, ropa, nombre y oficio: granjero, tabernero, mercader, herrero, minero, mago, domador, cazador, sacerdote, señor, mendigo, guardia y caballero. Trabajan, pasean, comen en la taberna, van al templo y duermen en su cama. Clic derecho para hablar: cuentan rumores de mazmorras y jefes cercanos, comercian, reparan, alquilan cama. Los aldeanos normales también se ven como personas (se puede desactivar).

**Hablar con cualquiera**

La ventana es la misma para todo el mundo: vecinos, viajeros, tu compañía, tu pareja, los peques y otros jugadores. Abajo hay siete grupos que nunca cambian de sitio:

| Grupo | Qué hay dentro |
|---|---|
| **Hablar** | Cómo le va, qué hace, qué se cuenta, de qué lugar es y con qué sueña |
| **Comerciar** | Comprar y vender, regatear, reparar, dormir. Con tu compañía es **Órdenes**, y con un sacerdote, **Templo** |
| **Encargos** | Lo que necesita de ti, los asuntos del lugar, su sueño y hacer las paces |
| **Regalar** | Lo que llevas en la barra, y qué le gusta |
| **Tú y yo** | Que se venga contigo, quedar, bromas, cariño, pareja y familia |
| **Aprender** | Su ficha, lecciones y combates amistosos |
| **Más** | Despedirse, separarse y lo desagradable, bien lejos de lo demás |

- **Lo más probable, primero.** Al abrir salen tres tarjetas grandes con lo que seguramente buscas de esa persona: la tienda si es tendera, su encargo si tiene uno. Con tu compañía salen directamente las órdenes.
- **Te quedas donde estabas.** Tras una respuesta sigues en el mismo sitio. «Volver» está siempre abajo a la izquierda y da un paso atrás; «Adiós» o `Esc` cierran. También vale el teclado: números para elegir, flechas para cambiar de grupo.
- **Nada que no haga nada.** Lo que ahora no se puede sale en gris con el motivo al lado, y un grupo vacío también. Un punto en un grupo quiere decir que ahí te espera algo. Antes de regalar algo valioso, amenazar, dejar tu fe o separaros, pregunta otra vez.
- **De un vistazo**: retrato, nombre, oficio, nivel, qué hace, su ánimo y los corazones.
- **Clic derecho siempre habla**, lleves lo que lleves en la mano, y no gasta nada (agachado, a alguien de tu compañía, abre sus cosas; por detrás de alguien del pueblo, sus bolsillos). Si alguien no puede atenderte (duerme, pelea, huye, está con otra persona), lo lees sobre la barra de objetos.

**Comprar y vender**

- **Se vende casi todo.** Cada oficio compra lo suyo, también de otros mods: la herrería, metales, armas y armaduras; la taberna, comida; el campo, cosechas, semillas, lana, cuero y madera; la mina, minerales, gemas, piedra y faroles; el templo, cosas sagradas, libros y telas; quien hace magia, pociones, libros y cristales; quien gobierna, bloques para las obras. Mercaderes y ambulantes compran un poco de todo, más barato.
- **La hoja «Vender»** enseña lo que llevas encima y en la mochila puesta, con el precio de una unidad, de un montón y de todo. Debajo, en gris, lo que no le interesa y a quién podría interesarle. Lo que llevas puesto o en la otra mano no sale. Lo encantado, lo que tiene nombre y lo valioso se pregunta dos veces.
- **«Recuperar»** devuelve lo último que vendiste (diez ventas, hasta el final del día siguiente) por lo mismo que te pagaron.
- **El precio** sale de lo que cuesta de verdad hacer o comprar cada cosa, y sube si te aprecian o regateas bien. Vender mucho de lo mismo en un día lo baja; a los pocos días se ha olvidado. Nadie paga más de lo que cuesta conseguirlo.
- **Cada cual tiene su bolsa**: abajo pone cuánto le queda hoy. En villas y ciudades ricas hay más, y se llena de un día para otro. Lo que no llega a una esmeralda se guarda como **cambio pendiente** y vale en cualquier tienda.
- **No se venden** recuerdos, trofeos de jefes ni cosas de la historia. Dos jugadores pueden estar en el mismo mostrador a la vez.
- De noche, el mendigo compra lo que no preguntas de dónde salió.

**Mentes**

- **Carácter, necesidades y ánimo.** Cada persona es valiente o tímida, agarrada u honrada, cotilla o desconfiada, alegre o gruñona... y hace lo que echa en falta: comprar, comer, charlar, rezar, tocar el laúd, jugar a los dados, arreglar un muro o visitar a alguien. Hay parejas, familias, amistades y gente que no se traga.
- **Memoria.** Se acuerdan de ti: si ayudaste, regalaste, robaste, pegaste o mataste a alguien querido, y de cuándo. Las noticias corren de boca en boca, no las sabe todo el mundo a la vez, y son ciertas: también cuentan tus hazañas.
- **Conversación.** Cuentan cómo les va, qué piensan de los demás y las novedades; ríen tus chistes o no. A veces preguntan ellos, y tu respuesta les gusta o no según cómo sean; con «Volver» lo dejas para otro día. El porcentaje al lado de una opción sale de tus atributos, tus armas y su carácter.
- **Reacciones.** Hacen cadena de cubos si algo arde, corren bajo techo si llueve, cuidan a los heridos, te dan pan si vas malherido, comentan tu armadura nueva, tu título, tu fe o tu dragón, y se apartan si llevas sangre en la hoja.
- **Calendario.** Mercado cada cinco días (precios más bajos), fiesta con música y baile cada once, torneo cada nueve en villas y ciudades (tres rondas, se apunta uno con un guardia; nadie muere) y entierros.
- **Guardias.** Pelean en grupo: tres atacan por delante y por los lados y el resto espera tras el escudo, los arqueros buscan hueco, los heridos se retiran a beber y piden ayuda con un silbato, y si te pierden registran la zona.

**Ladrones entre la gente**

- Unos pocos vecinos roban: en cofres, puestos, camas... y a ti (una bolsa o un puñado de algo corriente, nunca lo que llevas puesto, en la mano o encantado). Oirás el corte: persíguelo y tócalo o golpéalo para recuperarlo.
- **Si pillas a uno** (lo ves, encuentras el botín en sus bolsillos o te lo sopla alguien), habla con él: llamar a la guardia (recompensa y aprecio), callarte gratis (te deberá un favor) o ponerle precio a tu silencio: dinero, algo suyo, una parte cada tres días, lo que sabe (entradas secretas, turnos, el tesoro, a quién robar), un favor (robar para ti, abrirte la puerta de noche, llevarse a los guardias), que se vaya del pueblo o que te acompañe tres días. Pueden aceptar, regatear, mentir, huir de noche, denunciarte antes o citarte en una trampa.
- **El gremio.** Bajo las ciudades y capitales nuevas, por la alcantarilla. Se entra por oficio, por un favor o pagando. Hay trabajos de robo, alguien que compra de todo y cuatro rangos con ventajas.

**En los caminos**

Cada veinte minutos, más o menos, puede pasar algo cerca de ti, sin repetirse: caravanas, vendedores de rarezas, peregrinos, bardos, asaltos, viajeros heridos, el recaudador, un carro ardiendo o un ataque nocturno de bandidos, monstruos o lobos que puedes ayudar a rechazar. En los campamentos del bosque viven de cuatro a seis bandidos armados; si caen todos, queda vacío doce días. Dos jugadores con el mismo encargo lo hacen juntos si van juntos, y cobran los dos. `dragon_realms-people.toml` lo ajusta o lo apaga (`events`, `eventMinutes`, `thieves`, `feasts`, `camps`).

**Religiones**

- **Iglesia católica** (catedral, cruzados y su Gran Maestre), **Culto satánico** (templo negro, caballeros infernales y el Heraldo del Abismo) y **fe antigua**, con un dios para cada raza y sus guardianes. Las dos primeras no se soportan.
- **Contrapartes**: los guerreros del mismo rango tienen la misma vida, daño y armadura en todas las fes: guardias 80, caballeros 165 y comandantes 520. Cambian sus poderes: los cruzados rezan y se protegen, los infernales encadenan, queman y beben sangre. En duelos simulados el resultado queda entre 40 y 60 %.
- **Defensa**: guardias y caballeros se enfrentan a los dragones salvajes que atacan su ciudad, y la gente huye de ellos.
- **Unirse**: pídeselo a un sacerdote o pon su símbolo (rosario, colgante invertido o talismán) en su altar. Cinco rangos, cada uno con su ventaja y su título. Se sube rezando a sus horas, con limosnas, encargos y oficios, y venciendo a los enemigos de la fe. Desde el tercer rango, los soldados de la otra te atacan.
- **Oficios**: misa al atardecer, misa negra a medianoche y canto a los antiguos al alba. A veces una fe marcha contra un lugar de la otra.
- **Confesión y pacto**: un sacerdote católico perdona tu deuda por la mitad. El Culto ofrece un pacto: +25 % de daño y 4 corazones menos hasta que se rompa.
- **Equipo**: conjuntos de cruzado e infernal con modelo propio, cuatro armas con poder, agua bendita y un muñeco maldito.
- **Libros sagrados**: mantén clic derecho hasta acabar de leer (si lo sueltas antes, no pasa nada). El de oraciones cura a los de alrededor y quita fuego, veneno y marchitamiento; el Grimorio negro abre un pentagrama donde miras, o llama a unos diablillos si te agachas; el Cancionero antiguo hace estallar el círculo de tu dios. Junto a un altar de su fe tienen la mitad más de efecto y descansan la mitad.
- **Tregua para quien empieza**: ni cruzadas, ni emboscadas, ni bandas o lobos de noche mientras alguien de cerca lleve menos de dos días de juego (seis, si aún no llega al nivel 8).
- **Configuración**: `dragon_realms-faith.toml` (oficios y cruzadas).

**La ley**

- **Robar.** Los cofres de las casas, tiendas y cámaras tienen dueño. Si nadie te ve sacar algo, no pasa nada.
- **Carterista.** Agáchate detrás de alguien (o junto a quien duerme) y clic derecho: ves sus bolsillos. Cada cosa que coges puede notarse; la vocación de ladrón, la Destreza y estar oculto ayudan, y lo valioso se nota más.
- **Testigos.** Quien te ve grita y corre a por los guardias. Una exclamación roja lo señala y tienes 20 segundos (12 si es un guardia) para callarlo. Si no queda ninguno, nadie lo sabe. Si llega a contarlo, le ponen precio a tu cabeza y vienen los guerreros; con un precio alto, también un caballero de su fe.
- **Muerte silenciosa.** Agachado, por la espalda y sin que te vea, un golpe mata de una vez a aldeanos, guardias corrientes y monstruos comunes. A los soldados con la armadura de su iglesia y a los caballeros les quita el 60 % de la vida, a los monstruos de élite la mitad, y a comandantes y jefes el 25 % (con un máximo); la vocación de ladrón quita más. Una daga junto a la mira dice cuándo se puede: roja si mata, o con el porcentaje. Con arco, algo más de la mitad.
- **Cuerpos.** Los muertos quedan ahí. Quien los encuentra da la alarma y los guardias registran la zona. Clic derecho para echarte uno al hombro (vas más lento, y que no te vean); otro clic lo deja, o lo esconde para siempre en heno, un barril, hojas o agua.
- **En busca y captura.** Si desapareces 45 segundos te pierden la pista, pero el precio queda. El siguiente guardia que te reconozca te da el alto: pagar (esmeraldas o runas), prisión o pelear. También se paga hablando con un guardia, o confesándose a mitad de precio.
- **Ciudades amuralladas.** Hace falta permiso: se pide a un guardia, cuesta un peaje y vale dos días. Al anochecer baja el rastrillo. Dentro sin permiso eres un intruso: de día te avisan primero; de noche, no. Si el permiso se te acaba dentro, tienes dos minutos para salir.
- **Fama.** Cada lugar te aprecia o te odia: baja con los delitos y sube comerciando, con donativos, encargos y matando monstruos en sus tierras. Cambia los precios y las puertas que se abren. La ficha del héroe (`N`, pestaña «Reinos») lo muestra junto a tu fe.
- **Perdón.** Nada es para siempre: si no das guerra, la mala fama se cura sola (de 4 a 9 puntos al día) y la deuda se va olvidando, estés donde estés. La pantalla, el tablón y la ficha dicen cuántos días faltan. Para acortarlo: en «Encargos», «Hacer las paces con este lugar» con un guardia, un sacerdote o quien mande (pedir perdón, donativos, regalos, pagar el doble o una **carta de recomendación** de otro lugar que te aprecie), salvar a un vecino, o los **trabajos de penitencia** del cartel de fuera de la puerta, que también pueden leer los forajidos.
- **Siempre se puede entrar.** Aunque te odien, seas de la fe contraria o sea de noche: visita vigilada de día, con un guardia al lado y solo a calles, tiendas y taberna; portillo de noche, pagando; y si te dan el alto sin dinero, un día de tregua a cambio de trabajo.

### Vecinos: acuerdos, caravanas y guerras cortas

Cada aldea, villa, ciudad y reino conoce a los lugares que tiene cerca, también a los que aún no has pisado, y trata con ellos aunque no haya nadie delante.

- **Mapa de los reinos.** `M` y la pestaña «Reinos», o en la ficha del héroe (`N`, pestaña «Reinos»). Va sobre el mismo papel que el mapa del mundo. Salen los lugares donde alguien ha estado, sus vecinos y la capital que nombran los carteles, por lejos que esté: si no cabe, su nombre queda en el borde. «Todos los lugares» los da en lista, con rumbo y distancia. Pulsa un lugar para ver de qué vive, cómo le va, qué le falta, qué piensa de ti y cómo se lleva con cada vecino y por qué. Los que solo conoces de oídas salen más claros, y «Guíame» te lleva hasta ellos.
- **Cómo se llevan.** Aliados, amigos, vecinos, rivales, en guerra o en tregua. Cambia despacio y siempre por algo: comercio, fiestas, bodas, ayuda en un mal año, mojones movidos, peajes, ovejas robadas, cruzadas... y lo que hagas tú. Pregunta a cualquiera: «Este lugar y sus vecinos».
- **Vivir de algo.** Cada lugar da una cosa (comida, hierro, madera, armas, amatista...) y le faltan otras dos. Si no llegan, los estantes se vacían, los precios suben hasta un 35 % y la gente está de peor humor; si sobran, bajan un 14 %. Y lo que falta te lo pagan hasta un 40 % más caro.
- **Caravanas, emisarios y refugiados.** Van de un sitio a otro, y a veces no llegan. Si estás cuando entran, se quedan en la plaza hasta la noche: el mercader vende género de su tierra más barato, y todos cuentan cómo están las cosas en casa.
- **Guerras.** Pocas y cortas: de cuatro a seis días, y nunca se rompe nada. Las bandas se ven las caras ante la puerta, con cuerno y campana; quien no puede más se rinde y se sienta, y nadie te toca si no te metes. Luego hay tregua: un tributo, un cambio de prisioneros, el mercado abierto o una boda. Donde vives tú, el sitio puede perder una pelea, pero no la guerra.
- **Qué puedes hacer.** Habla con quien manda («Asuntos del lugar»): traer lo que falta, acompañar una caravana, luchar con ellos (los otros no te dejarán entrar hasta que haya tregua) o **poner paz**: convence a uno, llévale al otro el tratado firmado y convéncelo también. En guerra, algún mercader tiene además un paquete que no debería ver nadie. A quien se rinde se le puede vendar la herida, y se sabrá en su pueblo. Los amigos de un lugar te aprecian un poco por lo que haces por él, y sus enemigos al revés.
- **Configuración**: `dragon_realms-accords.toml` (`placesDealWithEachOther`, `wars`, `visitsPerDay`).

### La gente: sueños, historias y visitas

- **Sueños.** Cada persona tiene uno: una buena espada, abrir una tienda, ver el mar, aprender un oficio, encontrar a su familia, casarse, una expedición, mandar la guardia, escribir un libro, ver un dragón de cerca, tocar en la plaza, una medicina o la paz. Pregúntale («Háblame de ti» → «¿Con qué sueñas?»), y verás qué hace falta. Avanzan solos, poco a poco; contigo, mucho antes. Cuando se cumplen les cambia la vida de verdad: otro oficio y su tienda, una boda con fiesta, capitán o capitana de la guardia, un viaje del que vuelven con un regalo... y no olvidan quién ayudó.
- **Hablar.** Su vida, su familia, el trabajo, el lugar y cómo empezó, los vecinos, quién manda, qué piensan de ti, un consejo o un favor (pan, unas monedas que hay que devolver, que hablen bien de ti). No repiten lo que ya te han contado, y se acuerdan de lo que les respondiste.
- **Vienen a buscarte.** Hasta tres veces al día alguien se acerca con la mano en alto: para pedirte algo, ofrecer trabajo, avisar de un ladrón o de una banda, invitarte a comer, darte un regalo, presentarte a alguien, contarte su sueño o irse contigo. Clic derecho para escuchar; si no, se marchan. «Ahora no» vale para medio día.
- **Al equipo.** En «Tú y yo» sale «Ven conmigo» con la confianza que hay y la que falta, y qué hacer para llegar. Las amistades se unen gratis; quien es valiente o curioso, antes; y quien te debe un sueño o la vida, casi enseguida.
- **Entre ellos.** Se echan una mano en el trabajo, cuentan historias por la tarde con gente alrededor (quédate hasta el final), discuten y alguien pone paz, dan pan a quien no tiene, riegan los campos, cierran las puertas que quedaron abiertas de noche, y quedan para salir a cazar o a por leña a la mañana siguiente. Si llega una banda, quien no pelea se mete en casa.

#### Qué está haciendo cada cual

- **Se lee.** Al mirar a alguien de cerca, debajo de su nombre sale una línea pequeña con lo que hace en ese momento: «Le lleva la comida a Bran», «De guardia hasta el mediodía», «Va a barrer la taberna», «Espera en casa a que escampe», «Huye del peligro (Zombi)». No es un adorno: sale de lo que mueve sus piernas. Solo de quien miras, nunca de los demás. La misma línea está bajo su nombre en la ventana de hablar. También vale para los niños. Los corazones sobre la cabeza de la gente solo salen si están heridos o son enemigos.
- **«¿Qué haces?»** Se lo puedes preguntar a cualquiera, también a tus compañeros: te dice qué hace, qué ha hecho antes y qué le toca después.
- **Se necesitan unos a otros.** El minero lleva hierro a la fragua, el campo da grano a la taberna, la cocina manda guiso caliente a la guardia y pan a quien pide, y el templo le da mantas. Lo preparan, lo cargan en brazos por la calle y lo entregan. A mediodía, quien vive con alguien que no puede dejar el trabajo le lleva la comida, y al atardecer va a buscarle para volver a casa.
- **Terminan lo que empiezan.** No sueltan una cosa a medias porque cambie la hora, y si alguien les para a charlar por el camino, luego siguen con lo suyo. Comen si tienen hambre, van al templo si lo echan de menos, se sientan cuando llevan mucho rato de pie. En la taberna hay dos turnos.
- **Se dejan pasar.** En una puerta o un callejón, uno se aparta y espera. Rodean carteles, vallas y estatuas, y suben con las manos un escalón de dos bloques si no hay otra salida.
- **Contigo.** Mientras hablas con alguien, se queda y te mira; si pasa algo grave, corta y dice por qué. Si ya habla con otra persona, pelea o tiene miedo, lo lees sobre la barra de objetos. A quien ya te conoce un poco puedes pedirle **«¿Me acompañas un rato?»** y **«Espérame aquí»**; si no puede (guardia, templo, heridas), lo pone al lado.
- **Se acuerdan una vez.** Lo que hiciste por alguien, o contra alguien, te lo dice cuando te vuelve a ver, no cada vez que pasas. Si apuntas a una persona con un arco, levanta las manos, te regaña o sale corriendo; la guardia te dice que lo bajes.
- **Entre ellos** hablan de lo que pasa de verdad: lo que falta en el lugar, la guerra del vecino, la fiesta de hoy, quién está de viaje, lo que piensan de ti. Uno lo dice y el otro contesta.
- **Si aparece un monstruo**, quien se asusta llama a la guardia, y van los guardias más cercanos; si no hay casi nadie en pie, se levantan los que duermen al lado.

### Por el mundo: cuadrillas y aventureros

La gente ya no está solo en los pueblos: sale al mundo como si jugara. Son personas de verdad, con su nombre, su nivel y su equipo, y siguen con lo suyo también donde nadie las ve.

- **Quiénes son.** Cuadrillas de una a cinco personas. Unas salen de los sitios que conoces (mientras están fuera, su casa está vacía, y al volver cuentan cómo les fue); otras son **aventureros** sin casa, siempre los mismos: si vuelves a cruzarte con ellos, se acuerdan de ti.
- **Qué hacen.** Talan árboles enteros y los replantan, bajan a cuevas o pican una galería con antorchas y la tapan al irse, cazan, pescan, recogen hierbas, husmean en ruinas (sin tocar los cofres) y pelean juntos contra los monstruos. Al anochecer montan un campamento con tienda, camas y hoguera, cenan, cuentan historias y uno hace guardia; por la mañana lo recogen todo. Si uno cae, los demás lo levantan; si la cosa se pone fea, huyen.
- **Lo tuyo es sagrado.** Solo tocan lo que es del campo, nunca a menos de 24 bloques de algo que hayas puesto o de algo hecho a mano, ni en pueblos o ruinas. Tampoco cogen lo que se te caiga. Respetan la regla `mob_griefing`.
- **Cuando te ven** lo comentan entre ellos y deciden según cómo sean, lo que recuerden de ti, tu fama, si llevas sangre en la hoja, la hora... Pueden saludar y seguir, acercarse a charlar, compartir comida, avisarte de una mazmorra o proponerte algo; vigilarte de lejos; decirte que esa mina es suya; o darte el **alto**: «¿Quién eres?». Puedes decir la verdad, ofrecer comida, preguntar, comerciar, inventarte algo, amenazar o irte. El porcentaje sale de tus atributos y de su carácter.
- **Asaltantes y enemigos.** Siempre gritan antes, y hay tiempo para pagar, convencer, asustar o alejarte. Su fuerza se ajusta a la tuya, ningún golpe quita más de un cuarto de la vida y, si te dejan muy malherido, paran una vez y te dan a elegir. El primer golpe que les das por error solo es un aviso. Lo que hagas en el camino se sabe en su pueblo si alguien vuelve para contarlo.
- **Ir juntos.** «¿Puedo ir con vosotros?» (o acepta cuando te lo pidan). Quien vaya contigo entra también. A las **caravanas** y enviados entre sitios se les puede escoltar por esmeraldas. Cómo funciona una salida, justo debajo.
- **Que vengan contigo.** A quien te aprecia, o ha pasado algo contigo, puedes pedirle que se venga de compañero; al resto, pagando el día.
- **Piden ayuda.** A veces llevan a alguien malherido, les falta uno o les ronda una bestia con nombre. Si no ayudas, se apañan; si ayudas, no lo olvidan.
- **Configuración**: `dragon_realms-roam.toml` (si los hay, cuántos, si pueden atacar, si tocan el mundo). Operadores: `/reino roam list|near|look|new|stage|meet|plea|send|join|cost|clear`.

#### Una salida con ellos, de principio a fin

Siempre se ve qué están haciendo y qué puedes hacer tú.

- **Al empezar**, quien va al frente te cuenta a por qué vais, cuánto hace falta, qué parte es tuya y qué te llevas. Si vais a por leña o mineral y no llevas herramienta, te presta una.
- **El panel** (a la derecha, bajo los efectos de las pociones) dice en qué fase estáis (camino, faena, acampada, reparto, vuelta), qué hacen, cuánto lleváis entre todos y cuánto es tuyo, y en **una frase, qué puedes hacer ahora**: «Tala el árbol señalado», «Guarda la entrada mientras cavan», «¡Cubre a Inés! Zombi ×2», «Acércate al fuego». Se apaga un poco cuando no pasa nada, y en una pelea se queda solo con lo urgente.
- **Señales en el mundo**, solo para quien va con ellos y solo de cerca: tu árbol o tu veta con los cantos iluminados, tu presa, las plantas buenas, el mirador al que subir, el enemigo que ataca a alguien, quien está malherido, el fuego y tu jergón. **Sobre la cabeza** de cada cual, su nombre y qué hace: «Inés · tala», «Tomé · toma aliento», «Bran · cura».
- **Tu parte** es de verdad: 8 troncos, 4 piezas de mineral, 5 de caza, 6 puñados de plantas o 2 miradores. El resto la respeta y trabaja sin prisa. Si cortas los troncos que alcanzas, lo de arriba cae solo y se replanta. En las galerías ellos abren camino y la veta la picas tú. Desde los miradores ves algo que merece la pena (un nido, una mazmorra, un lugar). Cuenta al momento también lo que consigan tus compañeros. Si pasas un buen rato sin hacer nada, lo acaban ellos.
- **Preguntan.** Alguna vez hay que decidir: por lo llano o por la espesura, plantarse o seguir aunque algo os haya oído, compartir la cena, qué hacer con un zurrón perdido. Cada respuesta cambia algo, y a cada persona le parece mejor una u otra. Basta con que responda una persona del grupo. Si nadie contesta, deciden ellos.
- **Os cuidáis.** Levanta a quien caiga (clic derecho mantenido) y da comida o una poción a quien sangre (clic derecho con ella en la mano): se nota y lo recuerdan. Si te quedas atrás, paran, te llaman y vienen a buscarte.
- **Al final** se reparte: más para quien ha cumplido, aún más si pusiste lo tuyo en la bolsa común, y menos para quien solo ha mirado. Un resumen dice qué habéis sacado, qué has hecho tú, qué te llevas y a quién le caes mejor. Y eliges: otra vuelta, algo distinto, acampar, acompañarles a su pueblo, invitar a alguien a venirse contigo o despedirte.
- **La tecla `Y`** les habla. Una pulsación corta pregunta «¿Qué hacemos ahora?»; si la mantienes, sale la rueda: esperadme, ¡ayudadme!, esto para todos, me despido, y qué quieres ver (panel entero, pequeño u oculto; señales; qué hace cada cual). Si te han preguntado algo, `Y` abre las respuestas. Con compañeros propios, las casillas de abajo cambian entre ellos y la cuadrilla.
- **Entre dos jugadores** cada cual tiene su parte, sus señales y su resumen. Si alguien sale un momento de la partida, le esperan cinco minutos.
- **Configuración** de lo que se ve: `dragon_realms-view.toml`.

#### La gente nada

Vecinos, guardias, viajeros, compañeros, niños, bandidos y caballeros flotan con la cabeza fuera, nadan a crol hacia donde van, salen por la orilla (también si es un bloque más alta que el agua) y no se ahogan. Tus compañeros te siguen a nado, y bucean contigo mientras les queda aire. Quien viaja cruza los ríos y rodea los lagos. En su día a día prefieren dar un rodeo antes que mojarse. Quien tiene sangre de tritón está en el agua como en casa: nada mucho más deprisa y no necesita subir a respirar.

### Lazos: compañeros, amor y familia

La gente de los pueblos se acuerda de cada jugador, y con el tiempo puede ser algo más que gente. Todo sale en la ficha del héroe (`N`), pestaña «Lazos»: quién hay, dónde está y un botón para llamarle.

- **Amistad.** Sube hablando, con regalos (cada persona tiene sus gustos: pregúntale), con favores y peleando a su lado. Cuatro grados: de vista, amistad, gran amistad y de por vida. Bajan los precios (6, 13 y 22 %), te cuentan secretos, puedes descansar en su casa una vez al día y te llegan cartas y regalos.
- **Compañeros.** Quien te aprecia te sigue gratis; el resto, por un jornal. Van dos a la vez, y hasta cuatro con la habilidad de liderazgo de la Senda. Caminan, corren, nadan, saltan, suben escaleras, van en barca, abren y cierran puertas y, si te alejas mucho, aparecen cerca de ti, también entre dimensiones.
- **En combate** cada oficio pelea a su manera: espada, escudo, arco, magia, curación o sigilo. Esquivan creepers y ataques anunciados, beben pociones, te curan y no te hacen daño a ti ni a la gente del lugar. Suben de nivel contigo (ver «Oficios y saberes»). Si caen, tienes un minuto para levantarlos (mantén clic derecho); si no, pasan diez minutos en cama.
- **Seis órdenes.** Mantén `Y`, señala una y suelta: **Seguirme, Esperar, Defender la zona, Talar, Picar, Asignar hogar**. En el centro pone qué hace cada una, y debajo eliges a quién va (todos o una persona; también con la rueda del ratón o los números) y está el botón «Expedición…». Un toque corto de `Y` es solo «todos aquí, conmigo». Quien te ha oído asiente y enseña un momento el dibujo de la orden sobre la cabeza. Atacar, recoger, cosechar y cocinar se piden por el chat, y a menudo lo hacen sin que se lo digas. Clic derecho para hablar, ver su equipo y su mochila.
- **Seguirme y Esperar** se cumplen al momento, también en plena faena o pelea. Quien espera no se aleja más de dos pasos: ni por curiosear, ni por algo tirado en el suelo, ni persiguiendo a un monstruo (si tiene arco, dispara desde su sitio).
- **Defender la zona.** El sitio que miras, o donde estás, con 8, 16 o 24 bloques a la redonda; una línea fina en el suelo la enseña mientras eliges y unos segundos después. La mitad hace la ronda por el borde y el resto vigila desde un buen sitio, y cada minuto se turnan. Luchan contra lo que amenace a personas, animales o cultivos, no persiguen a nadie fuera (salvo a quien les dispara desde allí), recogen lo que cae y vuelven a su sitio después de pelear, si te vas lejos o si cierras el mundo.
- **Talar.** Todos los árboles a 10, 20 o 40 bloques, o solo los del tipo que miras: enteros, uno para cada cual, y replantan. Dejan los de tierra de un pueblo o de unas ruinas.
- **Picar.** Cavan hacia donde miras: recto en las cuatro direcciones, hacia abajo, hacia arriba y, si miras en diagonal, en escalera. Un panel pequeño enseña la dirección con una flecha (se puede cambiar), cuánto (hacia abajo también «hasta los diamantes», altura −54; hacia arriba, «hasta salir»), el alto y el ancho, y **qué minerales** sacan: una cuadrícula con todos los del juego y de los mods, más «Piedra también». Recuerda lo último que elegiste.
  - Lo elegido que asoma en paredes, suelo y techo, o a un bloque de distancia, sale con su veta entera. Lo demás se queda en la pared; si estorba, lo pican y lo guardan. De piedra solo se quedan un montón para tapar huecos.
  - **Recto hacia abajo o arriba** hacen escalones alrededor de un pilar: dentro nadie puede caer más de un bloque (por la boca, tres), y bajas y subes andando. Donde se abre una cueva ponen suelo y barandilla; tapan agua, lava y arena; paran ante un lago de lava, la piedra madre o el vacío, y nunca cavan bajo los pies de nadie.
  - Se reparten la faena: cada cual su línea, o uno delante, otro ayudándole por encima y el resto a por las vetas. Van poniendo antorchas si llevan.
  - No tocan nada que alguien haya construido o puesto, ni pueblos, ruinas, cofres o jaulas, y paran tres bloques antes (uno, si es tu propia casa). La piedra, la tierra y los troncos tal cual que pusieras antes de la versión 27 no los distinguen de los del monte.
  - **Hace falta un pico**, y se gasta como el tuyo (nunca hasta romperse). Sin pico se hacen uno con tres piedras o tres lingotes y dos palos; mineros y herreros traen el suyo. Si con el suyo no sale algo de lo que pides (diamantes con un pico de piedra), lo dicen antes de empezar. Al acabar te llega un mensaje con lo que traen.
- **Asignar hogar.** La cama que miras, o el sitio, pasa a ser de esa persona: «Que se quede a vivir» (va andando, y si está lejos tarda lo que tarda el camino; duerme en su cama, cosecha, guarda la cosecha en el cofre, da una vuelta y defiende la casa) o «Solo apuntarlo». Con varias personas se reparten las camas de alrededor. Al despedirte de quien tiene casa, se va allí con sus cosas. En «Lazos» puedes llamar también a quien vive en su casa.
- **Dejan sitio.** De paseo van a los lados y por detrás, a tres bloques o más de ti y entre ellos; en un pasillo, en fila. Si paras, cada cual busca un sitio alrededor, nunca delante de tus ojos ni en una puerta, y si picas, construyes, abres un cofre o pescas se apartan más. Si vas hacia alguien, se quita de en medio.
- **No suben detrás de ti.** Si subes por una columna, una escalera o un andamio, cruzas un puente de un bloque o bajas por un hoyo, se quedan donde están, repartidos y mirándote, y vienen cuando vuelves a tener sitio alrededor. Si solo hay sitio para dos, vienen dos. También en el Nether, en el End y al cruzar un portal.
- **Lealtad.** A cada compañero hay algo que le quita el sueño. Si le ayudas, aprende una capacidad que no tiene nadie más.
- **Amor.** En la ventana de hablar hay dos filas de corazones: los rojos son amistad y los rosas, amor (salen cuando puede haber algo). Encima se lee lo que falta para el siguiente paso, y en «Lazos» (`N`), al pasar el ratón, también una idea de lo que le gustaría. «Tú y yo» reúne lo demás: preguntar cómo va lo vuestro, quedar, piropos, flores, abrazo, beso en la mejilla, ir de la mano (camina sin correr) y, cuando toca, declararse o pedir matrimonio con un **anillo de compromiso**. Cada persona quiere a su manera, según su carácter: hay a quien le ganan las palabras, los regalos, el tiempo a solas, los abrazos, bailar o los hechos; eso cuenta un 60 % más.
- **Citas.** Con «Quedar para algo» se queda a cenar en la taberna (4 esmeraldas) o en tu casa, a merendar en el campo (lleva dos cosas de comer), a ver la puesta de sol o las estrellas, o a bailar. Se cena al anochecer: un panel dice dónde, a qué hora y por dónde se va, y puedes aplazarlo o avisar de que no vas. Al llegar, la mesa está puesta; acércate a tu silla y os sentáis. Se charla por turnos con tres respuestas (`1` `2` `3`): lo que gusta depende de su carácter, que se lee junto a su nombre, y se habla de su oficio, su linaje y lo que habéis vivido. Hay plato fuerte, postre, brindis y despedida. `F5` cambia de vista y `Esc` levanta de la mesa. Una buena velada da cariño, a veces un recuerdo (una flor seca), y luego la mencionan.
- **Baile.** Marca cada paso (`W` `A` `S` `D` o las flechas) cuando llega al aro, al compás de la música.
- **También invitan.** Quien te aprecia se acerca y te invita, a la taberna o a cenar a su casa con su familia y sus peques; quien te quiere escribe cartas, deja regalos y corre a abrazarte cuando vuelves. Puedes decir que sí, dejarlo para mañana o excusarte. Si no vas, te espera casi tres minutos, y después tendrás que disculparte. En las mesas de amigos puede sentarse también el otro jugador, y contestáis por turnos.
- **La pareja.** Cada doce días es vuestro aniversario: una cena o unas flores ese día valen más. Si sales con otra persona, puede enterarse y pedirte explicaciones. La boda la celebra un sacerdote de cualquier fe (12 esmeraldas), con vuestros votos, un beso y el primer baile. Las alianzas curan poco a poco cuando estáis cerca. Lo de dos jugadores está en «Con otros jugadores».
- **Nada se queda a medias.** Un golpe, un monstruo, irse del mundo o un cierre inesperado terminan la escena, y la mesa, que es solo un dibujo, desaparece sin tocar nada de lo que hay. Mientras dura, el resto de tu compañía se aparta.
- **Hogar.** Donde pones el bloque de **hogar** vive tu familia: duerme en las camas de alrededor, cocina, barre y te recibe. En villas y ciudades hay casas amuebladas en venta (cartel en la puerta) para quien tenga 20 de aprecio.
- **Descendencia.** Con quien tengas una relación, en «Tú y yo» está «¿Y si tenemos un bebé?». Hace falta un hogar y una **cuna** vacía, y si faltan te echa una mano. De noche y en casa, una escena corta que termina cuando se apaga la vela; la noticia llega esa noche o, como tarde, a la tercera. Después, unos cuarenta minutos jugando de espera, con antojos y sus ratos. Mientras, llevas en el inventario un **moisés** que dice cuánto falta. Cuando está listo no pasa nada por sí solo: el bebé nace cuando lo usas, donde quieras y si nadie te ataca. En los templos se puede adoptar, a solas o entre dos: allí espera siempre alguien con nombre y manías, y hace falta una cama o una cuna libre en casa. Heredan el linaje de uno de los dos o, una de cada tres veces, son **quimeras** de ambos. Crecen en cinco edades (dos días de juego cada una, de 20 minutos aunque duermas), juegan, preguntan, dibujan y aprenden. Nada ni nadie puede hacerles daño. De mayores trabajan de lo que les enseñaste y pueden ir contigo.
- **En brazos y a hombros.** Agáchate y haz clic derecho sobre un bebé para cogerlo en brazos, o sobre uno pequeño o mediano para subirlo a hombros (también está en su ventana). Va contigo a donde vayas, y en primera persona no tapa nada: al bebé lo ves si miras hacia abajo. Para bajarlo, agáchate y haz clic derecho en el suelo o en la cuna. Si os atacan, el bebé pasa solo al moisés y los demás vuelven a casa.
- **El moisés** también sirve para viajar: «Al moisés» en su ventana, y el bebé duerme en tu inventario hasta que lo uses. No se puede tirar ni perder: si desaparece, vuelve.
- **Enseñar.** Desde que andan, en «Aprender»: tres lecciones al día de diez oficios (espada, arco, magia, un oficio, fe, naturaleza, pico, cocina, comercio y sigilo). Con la cosa en la mano, la lección cuenta doble. Si van contigo de la mano o a hombros, aprenden también de lo que te ven hacer. Su ventana dice qué se les da mejor y qué serán de mayores: guardia, cazador, mago, herrero, sacerdote, domador, minero, cocinero o mercader, con el nivel y la práctica que les diste.
- **Las escenas a pantalla completa** (nacimientos, cumpleaños) esperan a que acabe la pelea.
- **Herencia.** En un mundo extremo, si mueres y tienes descendencia adulta, elige observar el mundo: se te ofrecerá seguir con su vida, con su linaje, su equipo, la mitad de tus atributos y la mitad de tus runas.
- **Configuración**: `dragon_realms-bonds.toml` (cuántos compañeros, si mueren para siempre, minutos en cama, si charlan, días por edad, hijos y herencia).

### Lo que lleva, lo que sabe hacer y lo que trae tu compañía

Clic derecho sobre alguien de tu compañía con `Mayús`, o hablando, con «Equipo». La ventana tiene tres páginas, y todo lo que se ve tiene su explicación al pasar el ratón.

**Equipo.** Su figura en el centro, sus cosas alrededor y su mochila de 27 huecos al lado. Con `Mayús` y clic cada cosa va a su sitio.

- **Dos armas.** En el hueco de la segunda mano caben un escudo, un grimorio u otra arma de una mano. Con dos pegan por turnos con una y otra, y a veces con las dos, con las mismas reglas que tú. Hacen alrededor de un 27 % más de daño con dos espadas iguales, pero sin escudo reciben más. Si lleva escudo y segunda arma en la mochila, elige según el momento: el escudo contra arqueros, jefes, varios a la vez o con poca vida; la segunda arma contra uno solo.
- **Amuletos como los tuyos.** Los mismos huecos que un jugador: cabeza, collar, capa, talismán, dos brazaletes, dos anillos, guantes, cinturón y pies. Valen sus atributos, sus efectos al pegar, sus habilidades y los conjuntos, y se ven puestos. Veintidós no le sirven (lo que funciona con maná, lo que pide un dragón propio, trepar o saltar en el aire...): el hueco los rechaza y dice por qué. Lo que llevaba en el hueco único de antes pasa solo a su sitio nuevo; si no le vale, a la mochila, y si está llena, a sus pies.

**Habilidades.** Lo que sabe hacer, con qué fuerza y cada cuánto, y un interruptor para cada cosa. A la derecha, qué aprende después y a qué nivel, y la única pregunta que hay que contestar: **qué quieres que aprenda sobre todo**. Elige uno de los doce oficios, «A su aire» o «A mano» (cada punto lo gastas tú en su árbol).

| Oficio | Su habilidad (desde el nivel 5; mejora al 10, 20, 35 y 50) |
|---|---|
| Guardia | Rompesuelos: salta y golpea el suelo alrededor |
| Caballero, gobernante | Estandarte: fuerza y resistencia para los que estáis cerca |
| Cazador | Presa marcada: brilla y recibe más daño de todos |
| Mago | Estallido arcano: tres ondas que apartan a quien tiene cerca |
| Sacerdote | Plegaria: os cura y limpia venenos |
| Herrero | Metal al rojo: su arma quema, y vuestro equipo se repara un poco |
| Minero | Derrumbe: rocas que caen sobre un sitio. No rompe nada |
| Granjero, cocinero | Festín: cura, quita el hambre y da corazones de más |
| Domador | Lobos espirituales durante veinte segundos |
| Mercader | Segundo aliento: se cura y os hace correr más |
| Mendigo | Dos sombras: sale por detrás de uno y luego de otro |

Todas se anuncian antes, y ninguna hace daño a jugadores, compañeros, gente de los pueblos ni animales con dueño. Cuando usa una se lee un segundo en su fila, a la izquierda, y sobre su cabeza.

**Órdenes.** Las de la rueda (`Y`), solo para esa persona, cómo pelea, y si pone antorchas o recoge cosas.

**Expediciones.** Desde la rueda, desde su ventana o hablando. Eliges qué, cuánto y quién va, y **antes de mandarlos ves cuánto tardarán**, qué lo haría más corto y si hay peligro.

- **Qué se puede pedir**: madera, piedra y tierra, minerales, comida, caza y cosas del mar; las del Nether y el Éter, cuando alguien del mundo ya haya estado allí. Nada fabricado, ni de jefes, ni de dragones.
- **Cuánto tardan**, en minutos de juego (una persona sola con herramientas de piedra o de diamante, y tres con diamante; con su guardia de nivel 20 y comida):

| | Una persona, piedra | Una persona, diamante | Tres, diamante |
|---|---|---|---|
| 64 troncos de roble | 12 | 9 | 5 |
| 64 de roca | 8 | 6 | 4 |
| 32 de hierro en bruto | 22 | 16 | 8 |
| 8 diamantes | 49 | 34 | 15 |
| 32 de trigo | 8 | 6 | 4 |
| 16 de cuarzo | 9 | 8 | 6 |
| 16 de cuero | 13 | 11 | 6 |

- **Quien entiende del oficio tarda menos**, y al nivel 40 algo menos todavía. Se llevan comida de su mochila, su herramienta se gasta (nunca se rompe) y pedir muchas veces lo mismo lo hace más lento, porque cerca ya queda poco; en un par de días de juego se recupera.
- **Peligro.** Nadie muere ni pierde su equipo. Lo peor es volver con heridas y con menos de lo pedido.
- **Mientras están fuera** se ve en su fila el tiempo que falta. No ocupan sitio en tus órdenes, y el reloj sigue aunque no estés, si otra persona juega. Pulsando su cara en «Expedición» o «Llamar» en «Lazos», vuelven en medio minuto con lo que lleven.
- **Al volver** llegan andando, lo dicen con una frase y lo llevan en la mochila: «Coger todo» lo pasa a la tuya. Lo que no cabe se lo quedan hasta que haya sitio. Si tienen hogar asignado, pueden dejarlo en los cofres de su casa, y así lo hacen si no estás; si no, te esperan.
- **El mundo no cambia**: no cortan árboles ni pican piedra de verdad cerca de ti.

### Con otros jugadores

**Agáchate y haz clic derecho con la mano vacía** mirando a otro jugador, y se abre la misma ventana que con la gente. En plena pelea no se abre, ni con algo en la mano. Lo que solo te toca a ti (saludar, aplaudir, señalar) sale en el momento; **para lo que toca a la otra persona hace falta su sí**: le llega una tarjeta pequeña a la derecha, la abre con `Y` y tiene dos botones y medio minuto. Si no contesta, se va sola. Si dice que no, no se le puede volver a pedir lo mismo hasta pasados diez minutos, y a la tercera negativa, nada. En «Familia» (`N`) y en la página de opciones está **No molestar**: nadie puede pedirte nada.

- **Juntos**: un abrazo, chocar los cinco, ir de la mano, sentarse al lado, bailar (los dos marcáis los pasos), comer (pone la comida quien invita) y salir de excursión: el juego busca un sitio con vistas, pone una manta y os lleva hasta allí. Mientras estáis sentados se puede brindar. Agacharse levanta. Un buen rato juntos deja descansado una vez al día.
- **Regalar**: lo que lleves en la barra, sin tirarlo al suelo. Si no le cabe, se queda contigo.
- **Intercambiar cosas** (en «Comerciar»): cada cual ofrece hasta doce montones y ve lo del otro. Hay que estar de acuerdo los dos con lo que hay en la mesa en ese momento; si alguien cambia algo, se vuelve a preguntar. Nada sale de tu bolsa hasta entonces y todo cambia de manos a la vez, así que no se pierde ni se duplica nada aunque alguien cierre, muera, se desconecte o no tenga sitio.
- **Duelo amistoso** (en «Aprender»): los golpes cuentan lo que harían de verdad, con armas y armaduras, contra una fuerza prestada que se ve arriba en dos barras. La vida no se toca, y las armas y armaduras no se gastan. Tampoco hacen daño el fuego, la lava, las caídas o el vacío mientras dura y cinco segundos después, y si se mete un monstruo, se acaba: **en modo extremo no se puede morir en un duelo**.
- **Curar las heridas** a quien está por debajo del 60 % de vida (tres segundos sin moverse, cada dos minutos), **«Ven conmigo»** (se ve dónde está quien guía, también tras las paredes) y **enseñarle tus marcas del mapa**, y dejar de hacerlo.

**Ser familia.** En la misma ventana, en «Tú y yo». Tenéis que decir que sí los dos y cada cual puede dejarlo cuando quiera, también si el otro no está, sin perder nada: ni cosas, ni casa, ni peques.

- **Hermandad**: con quien quieras y cuantas quieras.
- **Pareja**: una sola casa. Hace falta un anillo de compromiso y luego una boda pequeña en un templo, con alianzas, invitados y fuegos. Entre jugadores no hay besos ni escenas de amor. Quien ya está con alguien de un pueblo no puede tener además pareja entre los jugadores, pero sí hermandad.
- **Lo que da**: la casa de uno es la del otro (camas, cofres, casas compradas en los pueblos), y se puede cerrar; un nombre y un emblema de familia, que salen en el mapa y junto a su vida en pantalla; un corazón más y un 5 % más de experiencia cuando estáis cerca; «Llamar» desde cualquier parte; y tu compañía y tus peques les tratan como de casa. Regalos y curas entre familia no preguntan.
- **Peques de los dos**: en el templo, «Que tenga dos». Y dicen que una cuna que piden dos no está vacía mucho tiempo: cada cual lo pide haciendo clic en la cuna, aunque sea en días distintos, y desde la mañana siguiente cualquiera de los dos puede usar el moisés de su inventario: nace alguien que se parece a ambos. Obedecen a los dos, crecen como los demás y siguen siendo de los dos si os separáis. Cualquiera de los dos puede cogerlo en brazos. A uno que ya tienes puede cuidarle también tu familia: en su ventana.
- **La página «Familia»** de la ficha (`N`) enseña el árbol entero: jugadores, tu pareja, también si es de un pueblo, y los peques.
- **En modo extremo**, quien cae sigue siendo de la familia; los peques y la casa quedan con quien vive.

### Casi como jugadores

Quienes van contigo, y en buena parte también quienes viajan por los caminos y los vecinos, se comportan como si alguien los llevara.

- **Leen el chat.** Escribe como a cualquiera: «espera aquí», «vamos», «ataca», «coge madera», «coge roca», «haz un túnel de 40 y 3 de alto», «pica hacia abajo hasta los diamantes», «escalera hacia arriba» (mirando la roca: «pica»), «defiende esto», «vive aquí», «parad», «cocina», «¿tienes comida?», «cúrame», «¿qué llevas?», «¿dónde estamos?», «¿qué haces?», «¿qué tal?», «cuéntame un chiste», «una carrera», «me aburro», «gracias»... Contestan en el chat y lo hacen. Con su nombre delante («Inés, espera») solo va para esa persona, y se entienden las erratas. Los vecinos que miras o tienes al lado también responden a un saludo. Vale en español y en inglés.
- **Gestos.** Agáchate dos veces seguidas y se agachan contigo; salta y saltan; dale al aire mirando a alguien y te saluda con la mano. Si miras algo un rato, miran hacia allí. Si te preguntan, **di que sí o que no con la cabeza** (arriba y abajo, o a los lados) o escribe «sí» o «no».
- **Tienen vista.** Señalan la mena que asoma, el cofre que nadie ha abierto o el generador, con una marca que ves a través de las paredes, y se ofrecen a picarla: si dices que sí, te lanzan lo que saquen. Gritan si vas derecho a la lava o a un buen agujero. Solo cuentan lo que de verdad pueden ver.
- **Se cuidan y te cuidan.** Si te quedas sin comida, sin flechas o sin antorchas, te lanzan de lo suyo; si se te rompe una herramienta y llevan otra, te la dan. **Tírales algo mirándolos** y lo cogen: si es mejor que lo que llevan, se lo ponen y te devuelven lo viejo. Se fijan en tu armadura nueva, en tus logros, en lo que construyes y en los porrazos.
- **Tienen ideas.** Una carrera hasta una bandera, un fuego para pasar la noche (lo apagan al amanecer), cortar un árbol si vais cortos de madera, asar la carne o ir a un sitio del que han oído hablar. Y si vuelves días después a donde pasó algo, se acuerdan.
- **No se quedan plantados.** Si paras, cada cual hace lo suyo según cómo sea: se apoya en una pared, se sienta, lee, talla un palo, practica con la espada, acaricia a un animal, mira una flor o curiosea. Hablan entre ellos de lo que hay alrededor (la lluvia, la cueva, la pelea de antes) y no repiten la misma frase una y otra vez.
- **Encuentran el camino.** Abren trampillas, corren a saltos para alcanzarte y, donde no hay paso, ponen tierra: suben con ella de un hoyo o por encima de un muro y hacen un puente sobre un barranco o la lava. Luego la recogen. Si caen de muy alto, vacían un cubo de agua. Si no caben en tu barca, sacan la suya. Todo eso solo en el campo: nunca a menos de 24 bloques de algo hecho a mano, ni en pueblos o ruinas, y respetando `mob_griefing`.
- **No se quedan atrás.** Si te alejas más de 30 bloques, o no encuentran el camino, aparecen cerca de ti, siempre que haya sitio (ver «Lazos»). En el Nether y el End lo hacen a los 26 bloques o si llevan tres segundos sin poder alcanzarte, siempre en suelo firme y ancho. Si caen a la lava o al vacío, salen al momento, al último sitio donde pisaban firme. Si te vas de una pelea en la que tú no estás, la dejan y van contigo. Al cruzar un portal llegan contigo en unos segundos. Solo se quedan si les has dicho que esperen.
- **Pelean bien.** Pegan y se apartan, no se dejan rodear, esquivan las flechas o las paran con el escudo, golpean cayendo, se retiran un momento a comer, cubren a quien va mal y se reparten los enemigos de viva voz. Ante un dragón dicen de qué elemento es, qué le hace daño y se quitan de delante de la boca. **A los monstruos los matan sin esperar a nadie**, y a tu lado no se pierde ningún golpe, ni suyo ni tuyo. Solo a los **jefes** les pegan más flojo y te dejan el golpe final si estás encima.
- **Configuración**: `dragon_realms-bonds.toml` (`companionsUseBlocks`, `companionsPointAtThings`, `peopleReadTheChat`, `companionsTalk`). Operadores: `/reino band try race|camp|idea|talk|eyes`.

### Oficios y saberes: la vida de cada persona

Cada habitante tiene su propia vida: nivel del 1 al 60, doce oficios, un árbol de 70 saberes y sus propias armas. Al mirar a alguien se lee su nivel junto a su oficio.

- **Los doce oficios.** Seis de armas (Acero, Escudo, Arco, Magia, Fe y Sombra) y seis de trabajo (Minería, Madera, Campo, Forja, Comercio y Camino). Suben con lo que cada uno hace, también los días en que nadie mira. No todos tienen madera de leyenda: cada persona tiene un techo a partir del cual avanza mucho más despacio.
- **Saberes.** Un punto por nivel. Cada cual elige según su oficio y su carácter: quien es valiente carga, quien es amable cura. 48 cuentan siempre, 4 se ven trabajando (la veta entera, el árbol de un hachazo, la cosecha doble y reparar lo que lleváis) y 18 en la pelea: carga, barrido, ráfaga, golpe de escudo, provocación, baluarte, doble disparo, flecha certera, lluvia de flechas, onda, égida, tempestad, castigo, bendición, círculo de curación, cuchillo, paso de sombra y humo. **Todas avisan antes**: un grito, un círculo en el suelo o el camino marcado, y da tiempo a apartarse.
- **Armas.** Estoques, sables, catanas, espadas largas y mandobles, hachas, mazas, martillos, dagas, lanzas, picas, alabardas, gujas, guadañas, bastones, arcos largos, ballestas, jabalinas, cuchillos y varitas. Depende del oficio, el linaje, el nivel y de lo que vive el lugar. El material mejora con el nivel: cobre, hierro, acero, diamante, netherita, hueso de dragón y, solo los mejores, acero dracónico. Cada arma se maneja a su manera: las largas guardan la distancia, las mazas aturden, las dagas valen más por la espalda y las grandes dan a varios.
- **Vecinos con agallas.** Quien se atreve, según su nivel y su carácter, planta cara a un monstruo o a quien le pega, con lo que tenga a mano.
- **Se mejoran entre ellos.** Verás a guardias y cazadores entrenar con armas de madera, a un veterano dirigir la instrucción, a maestros enseñar a aprendices, al herrero hacer un arma mejor para quien la necesita y al mago encantarla.

**Lo que puedes hacer tú**, hablando con alguien, en «Aprender»:

| Opción | Qué hace |
|---|---|
| Ver su ficha | Retrato, nivel, oficios, armas, árbol e historia. De un desconocido se sabe poco; de una amistad, todo |
| Pedir una lección | De quien tenga nivel 14 o más en su oficio: experiencia de la Senda por unas esmeraldas, o gratis si te aprecia. Dos al día, y una por persona |
| Un combate amistoso | Gana quien toque cinco veces al otro. Nadie pierde vida, así que vale también en modo extremo |
| Enseñarle lo que sabes | Le das experiencia del oficio de tu vocación y te lo agradece. Tres personas al día |
| Regalarle un arma o una armadura | En «Regalar», si la llevas en la barra. Si es mejor que lo suyo, la usa de verdad |

**Compañeros.** Su nivel es el mismo que tenían como vecinos, y también tienen su árbol: en su ventana, en «Habilidades», dices hacia dónde van o eliges tú cada punto, y por unas esmeraldas olvidan todo para empezar de nuevo. Quien va por detrás de ti aprende más deprisa. Los de mundos anteriores conservan su nivel y sus cosas.

`/reino saga` (operadores) enseña los datos de quien tienes delante; con `level <n>`, `earn <n>`, `spar`, `lesson`, `drill`, `smith` o `enchant` se prueba lo demás.

### Mapas

`M` abre el libro de mapas, con tres pestañas: **Mundo**, **Reinos** y **Este lugar** (dentro de un sitio con gente se abre por esta).

- **Se dibuja solo** según andáis, a pluma y aguada: costas, ríos, bosques, montañas, nieve, desiertos. Lo que nadie ha visto es papel en blanco. Todos los jugadores dibujan sobre el mismo mapa. En mundos de versiones anteriores aparece ya lo que estaba explorado.
- **Se apunta solo** lo que se encuentra al entrar o pasar al lado: guaridas y nidos (con el color de su elemento), mazmorras, templos, torres, ruinas, campamentos, ventas; además los portales encendidos, las tumbas con cosas dentro, tu cama, los encargos, la historia y los demás jugadores.
- **Marcas propias**: clic derecho en el mapa, o `Mayús+M` donde estés. Nombre, 16 dibujos, 8 colores, para todos o solo para ti. «Cambiar» las mueve o las quita.
- **«Guíame»** lleva a cualquier sitio con una flecha y una luz, también lejos de los pueblos.
- **Nether**: tiene su propio mapa. Cada portal dice adónde sale (o dónde debería salir si nadie lo ha cruzado). «Lo de arriba» enseña debajo de qué lugar del mundo estás, y «Guíame» convierte la distancia entre los dos mundos (1 paso allí son 8 aquí). El End también tiene mapa.
- El terreno se calcula con el clima del generador, sin cargar ni crear trozos de mundo. No salen construcciones de jugadores.

### Recetas de los reinos

Un libro de fe es un libro con lo que cada una aprecia: oro la Iglesia, hueso el Culto y un brote los Antiguos. Sus muebles son de cuarzo, de piedra negra pulida y de adoquín musgoso.

| Qué | Con qué |
|---|---|
| Hogar | 6 × ladrillos de piedra, 2 × tablones, hoguera |
| Cuna | 4 × palo, 2 × tablones, lana |
| Anillo de compromiso | Diamante, 3 × lingote de hierro |
| Ramo de flores | 3 × flor, papel |
| Pelota de trapo | Lana, hilo |
| Osito de tela | 3 × lana, hilo |
| Caballito de madera | 4 × tablones, 2 × palo |
| Libro de oraciones | Libro, lingote de oro |
| Grimorio negro | Libro, hueso |
| Cancionero antiguo | Libro, brote de árbol |
| Rosario | 5 × hilo, lingote de oro |
| Colgante invertido | 5 × hilo, bloque de carbón |
| Talismán de los Antiguos | 5 × hilo, roca musgosa, 2 × pluma |
| Muñeco maldito (×2) | 3 × trigo, sello infernal |
| Espada del Juicio | 2 × lingote de hierro, 2 × sello cruzado, lingote de oro |
| Alabarda del Voto | 3 × lingote de hierro, sello cruzado, 2 × palo |
| Espada de Ascuas | 2 × lingote de hierro, 2 × sello infernal, vara de blaze |
| Guadaña del Abismo | 3 × lingote de hierro, sello infernal, 2 × vara de blaze |

<details><summary>Hábitos, armaduras y muebles de los templos</summary>

| Qué | Con qué |
|---|---|
| Túnica de cultista | 6 × lana negra, lana roja, hueso |
| Capucha del macho cabrío | 4 × lana negra, hueso |
| Manto de druida | 6 × cuero, 2 × hojas |
| Corona de astas | 4 × hojas, palo |
| Grebas infernales | 2 × sello infernal, 2 × lingote de hierro |
| Coraza infernal | 3 × sello infernal, 3 × crema de magma, 2 × lingote de hierro |
| Yelmo astado infernal | 2 × sello infernal, crema de magma, 2 × lingote de hierro |
| Quijotes infernales | 4 × sello infernal, crema de magma, 2 × lingote de hierro |
| Casulla | 6 × lana blanca, lana roja, lingote de oro |
| Mitra | 4 × lana, lingote de oro |
| Grebas de cruzado | 2 × sello cruzado, 2 × lingote de oro |
| Sobreveste de cruzado | 3 × sello cruzado, 3 × lingote de hierro, 2 × lingote de oro |
| Yelmo de cruzado | 2 × sello cruzado, lingote de hierro, 2 × lingote de oro |
| Quijotes de cruzado | 4 × sello cruzado, lingote de hierro, 2 × lingote de oro |
| Estatua de ángel | 5 × cuarzo, 2 × pluma |
| Altar negro | 2 × vela, bloque de huesos, 6 × piedra negra pulida |
| Campana negra | 5 × lingote de hierro, campana, 2 × piedra negra pulida |
| Brasero de fuego negro | 3 × lingote de hierro, hoguera de almas, piedra negra pulida |
| Candelabro negro | 3 × vela, 4 × lingote de hierro |
| Estrella del Abismo | 3 × lingote de hierro, 3 × polvo de redstone, piedra negra pulida |
| Púlpito de huesos | 2 × hueso, atril, 4 × piedra negra pulida |
| Candelabro dorado | 3 × vela, 4 × lingote de oro |
| Campana de iglesia | 5 × tablones, campana, 2 × cuarzo |
| Confesionario | 7 × tablones, lana morada, puerta de madera |
| Crucifijo | 4 × tronco, cuarzo |
| Estatua de demonio | 2 × hueso, 5 × piedra negra pulida |
| Pila de ascuas | 6 × piedra negra pulida, cubo con lava |
| Altar | 6 × cuarzo, 2 × lingote de oro, lana blanca |
| Brasero dorado | 3 × lingote de oro, hoguera, cuarzo |
| Pila de agua bendita | 6 × cuarzo, cubo con agua |
| Rosetón de mármol con cruz | 5 × cuarzo, 2 × lingote de oro, 2 × tinte rojo |
| Estela del pacto | Hueso, papel, 5 × piedra negra pulida |
| Pentagrama | 4 × polvo de redstone, 4 × piedra negra pulida, crema de magma |
| Púlpito | 4 × tablones, atril, 2 × vela |
| Altar de los Antiguos | 5 × roca musgosa |
| Fuego del santuario | 3 × roca musgosa, hoguera |
| Campanas de viento | 5 × tronco, campana, 2 × roca musgosa |
| Círculo rúnico | 4 × roca musgosa, polvo de piedra luminosa |
| Manantial sagrado | 5 × roca musgosa, cubo con agua |
| Piedra rúnica | 2 × roca musgosa, papel |
| Tótem | 2 × tronco, pluma |
| Vidriera de la cruz (×8) | 6 × panel de cristal, 2 × tinte rojo, tinte azul |
| Vidriera de ascuas (×8) | 6 × panel de cristal, 2 × tinte naranja, tinte negro |
| Vidriera del ojo (×8) | 6 × panel de cristal, 2 × tinte morado, tinte rojo |
| Vidriera de la hoja (×8) | 6 × panel de cristal, 2 × tinte verde, tinte verde lima |
| Vidriera de la azucena (×8) | 6 × panel de cristal, 2 × tinte blanco, tinte azul |
| Vidriera del rosetón (×8) | 6 × panel de cristal, 2 × tinte magenta, tinte cian |

</details>

## Mochilas de Dragón

Se llevan en su propia ranura de Curios («Mochila»), se ven a la espalda y cada una tiene su pantalla. `B` abre la mochila puesta y `U` bebe una poción de ella (con cartuchera o estantería). Entre paréntesis, los huecos y los bolsillos de mejora. Quien se pone una mochila se la ve siempre; para esconderla, pulsa sin nada en el cursor el cuadradito de la esquina de su ranura.

Cada una se fabrica alrededor de la anterior y conserva lo que lleva, sus mejoras, su tinte y su nombre:
- **Zurrón de viajero** (18/1), **Mochila de aventurero** (27/2) y **Mochila de explorador** (36/3). Se tiñen.
- **Mochila de escamas de dragón** (45/3): ocho aspectos, uno por elemento. No arde.
- **Mochila de los titanes** (54/4): acero dracónico con runas del color del elemento. No arde.

Estas solo se encuentran en cofres y mazmorras:
- **Mochila mímica** (36/2): muerde a quien te pega cuerpo a cuerpo.
- **Arcón de espalda enano** (45/3): 40 % menos de empuje y 3 de armadura. No arde.
- **Cesto de herborista** (27/2): las cosechas maduras dan más, se replantan solas y van directas al cesto.
- **Mochila carcaj** (36/2): te pasa flechas cuando se te acaban y tus proyectiles hacen un 10 % más de daño.
- **Estantería de alquimista** (36/2): las pociones buenas duran la mitad más.
- **Mochila del vacío** (54/3): si caes al vacío te devuelve al último suelo firme, una vez cada diez minutos. No arde.

Con la **mesa de trabajo plegable** entre las mejoras, la mesa de crafteo aparece **a la izquierda de la mochila**, en la misma ventana. JEI coloca ahí las recetas con un clic, también con lo que hay dentro de la mochila. Lo que se quede en la mesa vuelve al inventario al cerrar.

Entre la mochila y el inventario hay dos flechas: **depositar todo** (con Mayús, la barra rápida también) y **recoger todo**. El inventario tiene su propio botón de **ordenar**, y otro para ordenar todas las mochilas.

**Basura.** Abajo a la derecha de cualquier inventario, cofre o mochila cuelga una papelera: suelta ahí lo que no quieras (clic izquierdo, todo; clic derecho, uno; también arrastrando), o pulsa `Supr` con el ratón encima. Lo último que has tirado se queda dentro y se recupera con un clic con la mano vacía; desaparece cuando tiras otra cosa distinta o sales del mundo. Se quita con `bin` en `dragon_packs-local.toml`.

El tercer botón de la mochila (y el segundo del inventario) ordena **todas las mochilas a la vez**: junta en una sola lo que tengas repartido entre varias, mete lo repetido del inventario, lleva las flechas al carcaj, las pociones a la estantería y las plantas a la cesta, y no toca la barra rápida. Primero planea todo el reparto y cuenta; si no cuadra objeto por objeto, no toca nada.

**En los cofres** (también barriles, dobles y cajas de shulker) están las dos flechas de depositar y recoger todo, igual que en tolvas y dispensadores, y dos botones arriba a la derecha:
- **Ordenar**: junta lo igual y ordena el cofre abierto.
- **Ordenar los cofres cercanos** (a 8 bloques): reparte todo por categorías, con las que ocupan más en su propio cofre: armas, armaduras, herramientas, magia, minerales, comida, plantas, madera, bloques, redstone y varios. Un cofre renombrado como una categoría guarda justo eso; con cualquier otro nombre no se toca. Tampoco los de la gente de los pueblos, los cerrados con llave ni los que nadie ha abierto. Se ajusta en `dragon_packs-local.toml`.

Mejoras (una de cada clase): **imán**, **bolsillo clasificador** (lo que recoges va con lo igual), **bolsa de comida** (comes solo al tener hambre), **cartuchera de pociones**, **portaantorchas**, **mesa de trabajo plegable**, **forro ignífugo** y **amuleto de alma** (al morir conservas la mochila y todo lo que lleva).

No se pueden meter mochilas ni cajas de shulker dentro de una mochila.

### Recetas de las mochilas

**Mochilas**: la anterior en el centro, en las esquinas aquello de lo que está hecha (cuero, escamas, caparazón) y en los lados la marca de su rango (hilo, hierro, diamante, hueso de dragón, acero de dragón). **Mejoras**: cuatro de cuero en cruz alrededor de lo que hace el trabajo.

| Qué | Con qué |
|---|---|
| Zurrón de viajero | 4 × cuero, 4 × hilo, cofre |
| Mochila de aventurero | 4 × cuero, 4 × lingote de hierro, zurrón de viajero |
| Mochila de explorador | 4 × cuero, 4 × diamante, mochila de aventurero |
| Mochila de escamas de dragón | 4 × escamas de ese dragón, 4 × hueso de dragón, mochila de explorador |
| Mochila de los titanes | 4 × caparazón de shulker, 4 × lingote de acero de dragón (cualquiera), mochila de escamas (cualquiera) |
| Imán de bolsillo | 4 × cuero, brújula |
| Bolsillo clasificador | 4 × cuero, tolva |
| Bolsa de comida | 4 × cuero, zanahoria dorada |
| Cartuchera de pociones | 4 × cuero, frasco de cristal |
| Portaantorchas | 4 × cuero, antorcha |
| Mesa de trabajo plegable | 4 × cuero, mesa de trabajo |
| Forro ignífugo | 4 × cuero, crema de magma |
| Amuleto de alma | 2 × cuero, 2 × corazón de dragón (cualquiera), tótem de inmortalidad |

## Mazmorras de Dragón

Nueve mazmorras por pisos repartidas por el mundo. Cada piso es más difícil que el anterior, y entre uno y otro se sube o se baja por una rampa que rodea la sala.

| Mazmorra | Pisos | Dónde aparece |
|---|---|---|
| Torre del Coloso | 20 hacia arriba | Bosques, taigas y llanuras |
| Catacumbas Olvidadas | 12 hacia abajo | Llanuras, bosques y pantanos |
| Bastión Helado | 8 hacia arriba | Zonas nevadas |
| Madriguera de Raíces | 8 hacia abajo, bajo un árbol gigante | Junglas y bosques viejos |
| Pirámide Sepultada | 8 hacia abajo | Desiertos |
| Forja de Ceniza | 8 hacia abajo, dentro de un volcán | Badlands y sabanas |
| Santuario Abisal | 8 hacia abajo, en el mar | Océanos |
| Aguja del Vacío | 12 hacia arriba | Islas exteriores del End |
| Campanario Hundido | 10 hacia arriba | El Eco |

- **El sello**: al entrar en un piso se cierran las puertas. Hay cuatro pruebas: derrotar las oleadas, resistir un tiempo, romper cuatro cristales oscuros o vencer a un campeón (cada cinco pisos). Si todos mueren o se van, el piso vuelve a empezar.
- **Pisos de descanso** después de cada campeón: curan, no hay enemigos y tienen una piedra de paso.
- **Cofre de recompensa**: aparece al superar el piso y da a cada jugador su propio botín, mejor cuanto más avanzas. Incluye reliquias y pergaminos.
- **Élites**: enemigos con un rasgo especial (de la furia, de hierro, del viento, de sangre, de pólvora o de escarcha), más frecuentes en los pisos altos.
- **Trampas**: pinchos y fuego en el suelo, con un clic de aviso.
- **Piedra de paso**: en la entrada te lleva al último piso superado; en los descansos, de vuelta a la entrada.
- **Llave de mazmorra**: en el último sello de una mazmorra conquistada, la reinicia en el rango siguiente, con enemigos más fuertes y mejor botín.
- **Fragmentos de mazmorra**: con ellos se hacen llaves, cuerdas de escape y arquetas raras, épicas y legendarias.
- **Brújula de mazmorras**: agachado se elige la mazmorra, y al usarla señala la más cercana.
- **No se puede picar ni poner bloques** en un piso hasta superarlo.
- **18 criaturas nuevas** (no son jefes), cada una con su huevo:
  - Cripta: Guardia de hueso (su escudo para los golpes de frente), Necrófago y Nigromante, que saca necrófagos del suelo.
  - Hielo: Caballero de escarcha y Espectro de hielo.
  - Raíces: Espinillo, que revienta en espinas, y Chamán de las raíces, que cura a los demás.
  - Arena: Momia real y Escorpión de las tumbas.
  - Forja: Gólem de escoria y Diablillo de la forja.
  - Vacío y abismo: Acechador del vacío, Observador y Guardia abisal.
  - Torre: Armadura viviente (se vuelve a montar una vez), Gárgola, Mago renegado y Mímico, que parece un cofre de recompensa.
- **Comandos** (operadores): `/mazmorra build <nombre>`, `/mazmorra goto <piso>`, `/mazmorra win`, `/mazmorra reset` y `/mazmorra rank <1-10>`.

### Recetas de las mazmorras

| Qué | Con qué |
|---|---|
| Arqueta rara | 8 × fragmento de mazmorra, cofre |
| Arqueta épica | 6 × fragmento de mazmorra, 2 × arqueta rara, diamante |
| Arqueta legendaria | 6 × fragmento de mazmorra, 2 × arqueta épica, lingote de netherita |
| Llave de mazmorra | 2 × fragmento de mazmorra, diamante, 2 × lingote de oro |
| Brújula de mazmorras | 4 × ladrillos de piedra, brújula |
| Cuerda de escape (×2) | Fragmento de mazmorra, 4 × hilo |
| Trampa de pinchos (×2) | 3 × lingote de hierro, 5 × ladrillos de piedra, polvo de redstone |
| Trampa de fuego (×2) | 3 × lingote de hierro, 5 × piedra negra pulida, polvo de blaze |

### Mapas del tesoro y luna de sangre

- **Mapas del tesoro** (de marinero, de capitán y de rey): salen en cofres, naufragios y tabernas. Al usarlos se convierten en un mapa de una zona cercana con una cruz. El cofre está tres bloques bajo la cruz, y al abrirlo aparece quien lo vigilaba.
- **Luna de sangre**: a partir del sexto día, algunas noches (como mucho una de cada seis) la luna sale roja. No se puede dormir, salen más monstruos y más fuertes, y dan el doble de experiencia. Con ocho vencidos y vivo al amanecer hay premio. `redMoon` en `dragon_dungeons-local.toml` cambia lo frecuente que es; `/mazmorra luna si|no` la llama o la termina.

## El Eco

Detrás del marco de las ciudades antiguas hay otro mundo: el sitio donde acaba todo lo que se ha oído alguna vez.

### El portal del warden

1. **Vence a un warden.** Al caer deja un **corazón de guardián** para cada jugador que haya peleado.
2. **Úsalo en el marco** de pizarra profunda reforzada del centro de una ciudad antigua. El sculk corre por la piedra, el corazón late cada vez más deprisa y en unos diez segundos el marco se llena de luz.
3. **Cruza.** Sales en el **Umbral**, un patio con una campana bajo la que ningún ruido cuenta, y con la luz de vuelta a tu espalda.

- Sirven las ciudades de cualquier mundo, también las de antes. Los marcos pueden mirar a cualquier lado, medir otra cosa o tener trozos rotos: se arreglan solos. Si algo estorba dentro, el juego dice qué es.
- Una vez abierto **se queda abierto, para todo el mundo**. Pasan contigo tus acompañantes, tus dragones y animales domados (si no les has dicho que esperen) y lo que montes.
- **Siempre se puede volver**: la primera vez recibes una **Campanilla de vuelta** que te lleva al Umbral si la haces sonar cuatro segundos sin que te golpeen, y el mapa (`M`) apunta la puerta a los dos lados. El Umbral se construye en suelo firme, lejos de cualquier edificio.

### La oscuridad

El Eco no tiene luz propia. Sin nada que alumbre se ve el paso siguiente y poco más, y subir el brillo o poner un shader no lo cambia.

- **Lleva luz**: una antorcha, un farol o cualquier bloque que brille alumbra en cualquiera de las dos manos, y también a quien va contigo. Tus acompañantes sacan la suya.
- **O visión nocturna**: con la poción se ve todo, hasta donde llega la niebla.
- **Lo que dejes puesto se queda encendido**, y a su lado no sale ningún bicho del suelo. Casi todos los faroles de ahí abajo están apagados: acércale una antorcha o un mechero a uno y ya no se apaga.
- **Si la llama tiembla**, algo te está buscando. Cuanto más cerca, más tiembla.
- **Donde acaba el suelo sube ceniza clara**, para que veas el borde a tiempo.
- La primera vez que llegas, el juego te lo explica. Si vienes sin ninguna luz, la de vuelta la tienes justo detrás.
- Las zonas del Eco que ya habías visitado se oscurecen igual que las nuevas. Lo que hayas construido o encendido tú no cambia.

### Ruido y silencio

Lo que vive en el Eco no ve: escucha. A la derecha de la pantalla, encima del don y la habilidad, hay una **cuerda** que tiembla con el ruido que haces.

- **Suena**: correr, saltar, picar, poner bloques, abrir puertas, pelear. **No suena**: agacharse, el musgo, la lana y el fieltro de silencio.
- Las pocas luces que quedan encendidas en el Eco se apagan si haces ruido o si pasa algo que caza, y vuelven cuando callas. Las tuyas no.
- Cuando la cuerda va a zumbar avisa. Si zumba, algo viene a mirar, siempre desde lejos y sin aparecer encima de nadie. Si te quedas en el sitio un momento, se olvida de ti.
- **Un minuto entero sin hacer ruido** te cura y te esconde.
- Las **campanas de calma** (se fabrican) hacen que en 24 bloques no cuente ningún ruido. En las mazmorras tampoco cuenta.

### Cinco tierras

| Tierra | Qué hay |
|---|---|
| Jardines en Vela | Sombreros negros y lívidos altos como torres, pelo que cuelga, dedos de muerto entre la hierba, un musgo que se traga los pasos |
| Osario de los Titanes | Polvo negro, costillas como puertas, calaveras que miran al camino |
| Mar Callado | Agua negra sin olas, algo pálido debajo, campanas hundidas, faros cuya luz gira sola |
| Barrios Colgantes | Una ciudad que cuelga de la bóveda; en algunas ventanas hay alguien, hasta que te acercas |
| Desierto de las Astillas | Arena que suena, cristales en los que parece que hay alguien, órganos que piden que repitas su melodía |

El **Umbral** se ve desde lejos por sus faroles. Las demás luces que quedan señalan algo: al pie de la escala de cada casa colgante hay una, arriba sus ventanas siguen encendidas, y los faros giran.

**Sitios**: calaveras de titán, casas colgantes, faros callados, órganos de cristal, la **cuna de Hondura** y una mazmorra entera, el **Campanario Hundido** (10 pisos). En las **caracolas** se oyen diez voces.

### Quién vive ahí

- **Tranquilas**: polilla calavera (deja seda a quien no la asusta), suspiro, caracol calavera (su baba amortigua las caídas) y **ciervo de velas**, la única luz cálida de ahí abajo: con tres frutos de vela y sin ruido se hace amigo tuyo, se monta sin silla y casi no suena. Agachado y con la mano, espera o te sigue.
- **Peligrosas**: oyente (cuelga bajo los sombreros y se despliega), roehuesos, corista (a veces habla con la voz de quien te acompaña), gólem campanero y astillado. Todas avisan antes de golpear. Mientras cazan se les ve algo aunque no lleves luz, y al ir a golpear se les ve mejor.
- **El Quieto** está de pie donde deja de verse y desaparece si te acercas. Nunca empieza: solo viene si haces muchísimo ruido, se le ve y se le oye un buen rato antes, y basta con callar unos segundos para que se vaya. Quita como mucho la mitad de la vida que tenías y nunca los dos últimos corazones.
- **Hondura**, la madre de los guardianes: tres fases, ataques anunciados con luz en el suelo, y un botín para cada persona. Vuelve si dejas un corazón de guardián junto a la caracola de su cuna.

### Lo que se ve, lo que se oye, y si da demasiado miedo

Muy de vez en cuando la oscuridad enseña algo: unos ojos lejos que se cierran si los miras, huellas que no son tuyas junto a las tuyas, alguien detrás de un tronco, tus antorchas apagándose una a una, tus acompañantes callados mirando al mismo sitio, o tu propia luz, que falla. **Nada de eso hace daño**, no te quita ninguna luz de verdad, y no pasa si hay un peligro real cerca, si estás herido, junto a un borde o en casa.

El Eco también se oye. Cada tierra tiene su propio aire, y entre medias hay crujidos, pasos que vuelven tarde, a veces uno de más, y cosas peores. Lo que suena de verdad a peligro siempre se oye por encima. En Mods > El Eco > Config se ajusta cuánto (de 0 a 2) y si quieres sustos.

Ahí mismo, o en `config/dragon_deep-local.toml`: `eerieness` (0 a 2) regula los ruidos y cada cuánto se asoma El Quieto (con 0 no viene nunca), `frights` los sustos, `sights` quita lo que se ve en la oscuridad, `figures` quita solo a El Quieto, y `noise` baja o anula el ruido que haces.

### Lo que se trae de vuelta

- **Notas puras**: en una mesa de herrería, con un **diapasón**, afinan lo que ya llevas (hasta tres notas en cada cosa) y no se pierde nada: ni encantamientos, ni temple, ni nombre.

| Qué | Con 1, 2 y 3 notas |
|---|---|
| Armas, arcos y escudos | Uno de cada cuatro golpes resuena: 16, 23 y 30 % más, atraviesa la armadura y alcanza a los de alrededor |
| Armadura | 4,5 % menos de ruido por nota; con las cuatro piezas afinadas, un golpe terrible al minuto se queda en dos tercios |
| Varitas y grimorios | Hechizos un 3 % más fuertes por nota |

- **Tres reliquias** que solo salen aquí: Zapatillas de musgo, Corazón resonante y Voz de Hondura.
- **Dos hechizos** que solo salen aquí: *Grito hondo* (en línea recta, a través de paredes y armaduras) y *Silencio* (una burbuja en la que nadie os encuentra).
- **Para construir**: piedra, ladrillos y baldosas del Eco, madera velada con todas sus piezas, sombreros de luto, lívidos y de herrumbre, hueso de titán, cristal cantor, ventanas con luz, faroles pálidos, pelo de la bóveda, fieltro y alfombra de silencio. Un disco de música.

### Recetas del Eco

| Qué | Con qué |
|---|---|
| Nota pura | Diamante, 4 × esquirla resonante, 4 × fragmento de amatista (en cruz) |
| Diapasón (×2) | 3 × lingote de hierro, nota pura |
| Campana de calma | 5 × lingote de oro, nota pura, 2 × fieltro de silencio |
| Campanilla de vuelta | Nota pura, campana, hilo |
| Fieltro de silencio (×2) | 4 × seda de silencio |
| Alfombra de silencio (×3) | 2 × fieltro de silencio |
| Lámpara de cristal (×2) | 4 × esquirla resonante, cristal cantor |

- **Comandos** (operadores): `/eco ir` va y vuelve por la puerta más cercana, `/eco puerta` despierta sin corazón el marco que miras, `/eco lugar <sitio>` lo construye delante de ti, `/eco ruido` y `/eco hondura`.
- En `dragon_deep-local.toml` se puede apagar o suavizar el ruido.

## El Éter

El Nether puesto en blanco: quien conoce uno encuentra en el otro cada una de sus piezas, vuelta hielo y luz. Su sol se paró un día y se heló, y desde entonces siempre es mediodía.

### La puerta de hielo

1. **Pedernal de hielo**: sale al picar hielo, hielo compacto, hielo azul o bloques de nieve (uno de cada diez, más con Fortuna y nunca con Toque de seda). También se fabrica con pedernal y hielo compacto.
2. **Mechero de hielo**: un lingote de hierro y un pedernal de hielo.
3. **Fragmentos de hielo**: el hielo, el hielo compacto y el hielo azul, al romperse, sueltan de uno a cuatro (con Fortuna sale más veces cuatro, nunca más; con Toque de seda, el bloque entero).
4. **Hielo eterno**: nueve fragmentos, un bloque. Es el gemelo de la obsidiana: aguanta explosiones y solo se pica con un pico de diamante.
5. **El marco**: de hielo eterno, de cuatro por cinco o mayor. Sin las esquinas son diez bloques: noventa fragmentos, unos 36 bloques de hielo rotos.

- Un paso allí son **ocho** en la superficie, como en el Nether. Cada puerta lleva a la más cercana del otro lado; si no hay ninguna, se abre una en suelo firme. Pasan contigo tus acompañantes, tus dragones y animales domados y lo que montes, y el mapa (`M`) apunta la puerta a los dos lados.
- Las puertas de nieve que ya estaban encendidas en vuestros mundos siguen abiertas, pero de nieve ya no se enciende ninguna nueva. Lleva siempre un mechero de hielo.
- Las camas no explotan: solo que allí no hay quien duerma. El **nexo del Éter** (nieve llorosa y estelita) guarda tu sitio.

### Cinco tierras

| Tierra | Su gemela | Qué hay |
|---|---|---|
| Desiertos del Éter | Desiertos del Nether | Salas blancas, carámbanos enormes y nieve que cae hacia arriba |
| Bosque del alba | Bosque carmesí | Copas anchas de rosa y ámbar que se tumban unas sobre otras; uros |
| Bosque del ocaso | Bosque distorsionado | Árboles como husos, índigo y violeta |
| Valle de ánimas | Valle de almas | Arena que se enciende al pisarla, alas de hueso como casas |
| Deltas de hielo | Deltas de basalto | Columnas de seis lados que casi se tocan |

El **mar blanco** es éter líquido: brilla, humea y mata igual que la lava. Lo que cae en él flota y no se pierde.

### Quién vive ahí

- **Cowlings**, la gente vaca. Por un **lingote de plata** (la de Ice and Fire) te dan algo a cambio. A quien lleva una pieza de armadura de plata lo dejan en paz, y se enfadan con quien pica plata o abre sus cofres delante de ellos. Cazan uros, bailan cuando cae uno y no soportan el fuego normal (los piglins, el de almas). Fuera del Éter se convierten en zombis. Hay cowlings pequeños, como hay piglins pequeños: no pelean, y se les puede matar. Los **brutos** guardan el tesoro y la plata les da igual.
- **Uro**: el hoglin de aquí, con la misma fuerza. Se cría con brotes de alba y no soporta los de ocaso.
- **Blaze de hielo** (tres disparos, y la escarcha sigue después), **slime de hielo**, **esqueleto níveo** (su espada da Letargo) y **celaje**, una mortaja con alas a la que se le puede devolver el granizo de un golpe.
- **Nevagante**: un pájaro que quería llegar al cielo, y llegó. Con una silla y una caña con brote de ocaso te lleva por el mar blanco.

Cada criatura es la gemela de una del Nether: la misma vida, la misma fuerza, el mismo ritmo y los mismos movimientos, los mismos sitios y las mismas veces, y deja lo mismo en su propia materia. Mueren igual que ellas.

**La escarcha se queda encima como el fuego**: 8 segundos si pisas fuego blanco, 15 si caes al éter líquido, 5 si te da un disparo, con el mismo daño y hasta que se acaba o la apagas (agua, lluvia, cualquier fuego normal). La Resistencia al frío te libra de ella; Protección contra el fuego y la ropa de abrigo la acortan.

- **Hueso níveo**: lo sueltan los esqueletos níveos y sirve para todo lo que se hace con hueso de wither. Con cuerda, cuero o lana salen el **mango** y el **asta de hueso níveo**, igual que los oscuros; cualquier arma que pida un mango o un asta de hueso acepta los dos (etiquetas `spartanfire:bone_handles` y `spartanfire:bone_poles`).
- **Cráneo níveo**: igual que el de wither, en el suelo, en la pared, en la cabeza, sobre un bloque musical, con un dispensador, en estandartes y en fuegos artificiales.
- **Carga gélida**: con clic derecho al aire se lanza, y los dispensadores la disparan. Estalla como el disparo de un celaje, hiela y deja fuego blanco, pero no rompe bloques.

### El Solsticio

El jefe de este mundo es un reloj de sol que se quedó mirando al sol el día en que se pararon los dos. **Se le llama en cualquier sitio, igual que al Wither**: una T de cuatro bloques de arena (o tierra) de ánimas y tres cráneos níveos encima; el último cráneo se pone al final, a mano o con un dispensador. No rompe bloques. El dibujo sale al mirar el cráneo o la tablilla, y en el suelo de los observatorios.

```
☠ ☠ ☠
■ ■ ■
  ■
```

- Su vida son las **siete horas** de luz que lleva en abanico sobre el arco. Se apagan de un lado al otro, como pasa el día, y cada una que pierde cae al suelo y se queda ahí.
- **La luz**: solo te libras detrás de una hora caída o de una pared.
- **La sombra** de su aguja barre el campo: ve por delante, o sáltala.
- **La campana**: a la tercera, no te muevas.
- A media vida gira la cabeza, el arco se pliega, queda una luna y empieza la **noche larga**.

Cada persona que haya peleado recibe una **estrella del Solsticio**, con la que se hace el **lucero**: va sobre una pirámide como la del faro y da, de uno en uno, abrigo contra el frío, pies ligeros, manos rápidas, amparo o la fuerza del alba, también a acompañantes y dragones domados.

### Sitios

**Fortaleza del Éter** (puentes, blazes de hielo, verruga de escarcha y, en lo alto de la torre, una tablilla), **bastión cowling** (en su tesoro siempre hay una mejora de aetherita), **Observatorio del Solsticio** (una esfera de aros gigante que enseña la figura del jefe) y, en la superficie, bajo tierra, bajo el agua y en el propio Éter, **portales en ruinas**.

Los portales en ruinas son tan frecuentes como los del Nether y tienen quince estilos: doce pequeños (un marco solo, escalones, columnas, uno caído, un arco, un foso, un muro, una torre, una capilla, uno partido, un puente y un corro de piedras) y tres gigantes, uno de cada veinte. Están en pie, medio enterrados, hundidos en el mar, en cuevas o en montañas, comidos por la selva, el pantano o la arena. Les falta parte del marco; lo que queda es hielo eterno de verdad, con plata y un cofre.

### Lo que se trae de vuelta

- **Aetherita**: cuatro fragmentos y cuatro lingotes de **plata**. Tan fuerte como la netherita y por debajo del acero de dragón. Sus golpes enfrían, y su armadura enfría a quien te golpea. Armadura, herramientas y las 24 armas espartanas.
- **Basalto**: negro, con las mismas recetas que el cuarzo: bloques, ladrillos, pilares, comparadores, observadores y sensores de luz.
- **Dos pociones**: Resistencia al frío (crema de escarcha; con ella no hace daño ni el mar blanco) y Filo de escarcha (polvo de blaze de hielo).
- **Para construir**: aetherrack, ladrillos del Éter, piedra blanca, dos maderas enteras, columnas de hielo, estelita, fuego blanco, antorchas y faroles.

Los objetos y bloques que tienen gemelo en el Nether son **los mismos dibujos del juego en otros colores**. Se tiñen al arrancar, a partir de las texturas que ya tienes, así que también siguen a tu paquete de recursos.

- **Comandos** (operadores): `/eter ir` cruza al otro lado y `/eter lugar <sitio>` lo construye delante de ti (los portales en ruinas empiezan por `ruina_`).

## La ira del Olimpo

Dieciséis jefes de la mitología griega duermen en sus guaridas por todo el mundo, el Nether y el End. Cada uno tiene modelo, fases, ataques que se ven venir, guarida, trofeo y un arma o reliquia con poder propio.

| Jefe | Vida | Guarida y dónde aparece | Regalo |
|---|---|---|---|
| Asterión, el Minotauro | 320 | Laberinto de Cnosos: llanuras y bosques | Labrys de Asterión |
| León de Nemea | 300 | Cueva de Nemea: sabanas y colinas ventosas | Piel de Nemea |
| Quimera | 380 | Risco de la Quimera: badlands y desiertos | Aliento de la Quimera |
| Medusa | 340 | Templo de la Gorgona: sabanas y llanuras de girasoles | Cabeza de Medusa |
| Aracne | 340 | Salón de la Tejedora: bosques oscuros | Huso de Aracne |
| Talos | 420 | Fundición de Talos: playas y costas rocosas | Martillo de Hefesto |
| Cerbero | 440 | Puerta del Inframundo: Nether | Collar de Cerbero |
| Aquiles | 520 | Murallas de Troya: llanuras, prados y abedules | Lanza de Aquiles |
| Escila | 600 | Estrecho de Mesina: océanos | Vellocino de oro |
| Hidra de Lerna | 620 | Ciénaga de Lerna: pantanos | Arco de Heracles |
| Ares | 900 | Anfiteatro de Ares: badlands y sabanas | Espada de Ares |
| Poseidón | 1000 | Templo Hundido: océano profundo | Tridente de Poseidón |
| Hades | 1000 | Palacio de Hades: valle de arena de almas | Bidente y Yelmo de Hades |
| Zeus | 1150 | Monte Olimpo, flotando sobre las montañas | Rayo de Zeus y Sandalias de Hermes |
| Cronos | 1300 | El Tártaro: islas exteriores del End | Harpe de Cronos |
| Tifón | 1500 | Monte Etna: badlands y sabanas | Corazón de Tifón |

- **Empieza** con la **Teogonía** (libro y fragmento de canto). Dice dónde vive cada jefe, cómo pelea y cómo llamarlo.
- **Encuéntralos** explorando o con `/locate structure olympus_wrath:<guarida>`. Las guaridas solo aparecen en zonas del mundo sin explorar.
- **Invócalos** con su canto o himno en el **Altar de los dioses** (6, 12 o 24 óbolos; el libro se devuelve).
- **Rompe las ánforas**: guardan óbolos, fragmentos y bronce antiguo.
- **En compañía**: cada jugador que esté cerca al despertarlo le da un 40 % más de vida, y cada uno recibe su propio botín.
- **Armas**: clic derecho usa el poder; algunas tienen otro agachado (Rayo de Zeus, Tridente de Poseidón, Bidente de Hades).
- **Reliquias (Curios)**: Piel de Nemea, Vellocino de oro, Yelmo de Hades, Sandalias de Hermes (doble salto) y Corazón de Tifón.
- **Armaduras**: bronce celestial (defensa) y oro olímpico (rayos y una segunda oportunidad).
- **Con los demás mods**, los jefes también sueltan pergaminos y reliquias y dan experiencia de senda.
- **Comandos** (operadores): `/olimpo summon <jefe>` y `/olimpo defeated <jugador>`.

### Los dioses del Norte

Garm, Loki, Thor y Odín. Están hechos como los griegos: cuerpo, fases, avisos, guarida, trofeo, tesoro y música propios. Cada uno pelea al nivel de su gemelo, y ninguno hace falta para llegar a otro.

| Jefe | Vida | Guarida y dónde aparece | Regalo |
|---|---|---|---|
| Garm (como Cerbero) | 440 | Gnipahellir: valles de ánimas del Éter | Gleipnir, la cadena |
| Loki (como Hades) | 1350 | Cueva de las Ataduras: bajo bosques oscuros, jardines pálidos, pantanos y manglares. Tres piedras en pie señalan la bajada | Zapatos de Loki |
| Thor (como Poseidón) | 1350 | Bilskírnir: colinas ventosas, costas rocosas y taigas | Mjölnir |
| Odín (como Zeus) | 1600 | Valhalla: llanuras nevadas, picos de hielo y taigas antiguas, bajo un fresno que se ve de lejos | Gungnir y Draupnir |

- **La Edda** (libro, fragmento de canto y pluma) dice dónde vive cada uno, cómo pelea y cómo llamarlo. Sus baladas se leen en el Altar de los dioses, como los cantos griegos.
- **Garm** no pasa de donde llega su cadena, hasta que la rompe. Si te clava a una estaca, golpéala. Con un trozo de pan se echa a escuchar.
- **Loki** deja reflejos (solo el de verdad da sombra), se vuelve salmón, halcón o mosca, y te quita un rato el filo del arma, nunca el arma. El veneno de la serpiente también le cae a él.
- **Thor** lanza un martillo que va y vuelve por la misma línea; si le das en el aire, cae, y pelea a puñetazos hasta recogerlo. Si nadie recibe un golpe, se ríe, y ese es el momento.
- **Odín** escribe signos que hay que leer: la ola se salta, en la casa se entra, del fuego se huye y entre las ramas se espera. Gungnir no falla: se rompe el signo que flota a tu lado o se pone una piedra en medio.
- **Mjölnir** se lanza y vuelve; agachado cura y protege a los tuyos. **Gungnir** va a por quien miras; agachado marca y debilita a los que tengas delante. **Gleipnir** encadena a una criatura a su sitio. **Draupnir** hace que uno de cada nueve enemigos deje plata, y cada nueve días gotea ocho brazaletes. Los **Zapatos de Loki** corren sobre el agua y, si te hieren de gravedad, dejan un reflejo que distrae.
- **Pequeños santuarios del Norte** (barcos de piedras, círculos y casas de vigas) guardan óbolos, fragmentos y a veces la Edda.

| Balada | Además del libro y los fragmentos |
|---|---|
| Balada de Garm | 2 × escarcha de Hel |
| Balada de Loki | 2 × corazón de hidra |
| Balada de Thor | 2 × colmillo de trol |
| Balada de Odín | 2 × ojo de cíclope |

| Qué | Con qué |
|---|---|
| Edda | Libro, fragmento de canto, pluma |
| 3 × lingote de plata | Brazalete de plata |
| Piedra rúnica (×4) | 2 × roca de pizarra profunda, 2 × piedra |
| Viga tallada (×4) | 4 × tronco de abeto sin corteza |
| Tejas de pino (×4) | 4 × losa de abeto |

### Recetas del Olimpo

**Cantos e himnos**: un libro, cuatro fragmentos de canto y dos cosas que hablen de aquel a quien llaman; los dioses piden un corazón. Los bloques de mármol y de bronce están en el libro de recetas y en JEI.

| Canto | Además del libro y los fragmentos |
|---|---|
| Canto del Minotauro | 2 × cuerno de sátiro |
| Canto del León de Nemea | 2 × lingote de oro |
| Canto de la Quimera | 2 × ascua de empusa |
| Canto de Medusa | 2 × ojo de ender |
| Canto de Aracne | 2 × seda de Aracne |
| Canto de Talos | 2 × núcleo de autómata |
| Canto de Cerbero | 2 × esencia de sombra |
| Canto de la Hidra | 2 × colmillo de hidra |
| Canto de Escila | 2 × colmillo de serpiente marina |
| Canto de Aquiles | 2 × lingote de bronce celestial |
| Himno a Ares | 2 × corazón de dragón de fuego |
| Himno a Poseidón | 2 × corazón del mar |
| Himno a Hades | 2 × corazón de dragón de hielo |
| Himno a Zeus | 2 × corazón de dragón eléctrico |
| Himno a Cronos | 2 × icor |
| Canto de Tifón | 2 × estrella del Nether |

| Qué | Con qué |
|---|---|
| Teogonía | Libro, fragmento de canto |
| Altar de los dioses | 2 × lingote de bronce celestial, óbolo, 6 × mármol pulido |
| Lingote de bronce celestial | 2 × esquirla de bronce antiguo, 2 × lingote de cobre |
| Lingote de oro olímpico (×2) | 4 × lingote de oro, icor |
| Néctar (×2) | Frasco con miel, ambrosía |
| Hilo de Ariadna | Seda de Aracne, 4 × lana roja |
| Escudo espejo | 6 × lingote de bronce celestial, lingote de plata |
| Égida | 6 × lingote de oro olímpico, cabeza de Medusa |
| Arco de Artemisa | 3 × lingote de oro olímpico, 3 × seda de Aracne |
| Armadura de bronce celestial | Lingotes de bronce celestial, como cualquier armadura |
| Armadura de oro olímpico | La pieza de bronce celestial rodeada de oro olímpico |

## The Void

El final del juego. Zeus, Odín y Hondura no eran enemigos: eran los tres cerrojos de la misma puerta. Cuando un héroe ha visto caer a los tres, lo que había antes del primer bloque viene a por él. Está en `thevoid/`.

- **El aviso.** Letras rojas rotas, y tres minutos para comer, curarse y reparar. Pasado ese tiempo se lleva al héroe y a quien esté a menos de 16 bloques, con sus compañeros. Nunca en mitad de una pelea, ni con menos del 60 % de la vida: espera. Un bebé en brazos vuelve a su moisés, y un niño a hombros, a casa.
- **Quien ya los había vencido** no se lleva el susto: recibe la **Esquirla del último cerrojo** y elige la hora (mantener clic derecho). La esquirla también sirve para volver a entrar, y para salir.
- **El sitio.** Un suelo de piedra negra agrietada en mitad de nada, las tres puertas rotas con una lámpara delante de cada una, y alrededor lo que queda de los mundos que se ha comido. Nada se puede romper, y lo que se coloca se deshace a los cinco segundos y vuelve a su dueño.
- **Quien cae no muere**, tampoco en un mundo extremo: The Void lo echa a donde estaba con todo lo que lleva. Por el borde tampoco se muere: cuesta un 20 % de la vida. Se cambia con `deadly = true` en `config/dragon_void-local.toml`; con `comesByItself = false` no viene solo.

| Fase | Qué hace |
|---|---|
| 1 | **A quien se le pega**: encadena una mano, la otra y las dos desde arriba, tres puñetazos andando, muerde dos veces, y si alguien se le pone detrás gira sobre sí mismo con los dos brazos. **A quien le dispara de lejos**: se lanza por el suelo hasta treinta bloques, un brazo se le estira y arrastra a quien pilla, tira trozos de mundos donde uno va a estar, saca garras bajo los pies y **mira**: el rayo le sale de la boca y sigue a la persona. Cerca se corre más de lo que él gira; lejos solo salvan las puertas |
| 2, al 82 % | La piel se le empieza a romper. Suelta las sombras de quienes se comió (Zeus, Odín y Hondura, cada una con su ataque), mete los brazos en el suelo y salen **manos perdidas**, que andan sobre los dedos y saltan, caza por debajo del suelo (se ve el rastro), sale debajo de alguien y le cae encima, y grita |
| 3, al 62 % | Piel llena de grietas. El giro va y vuelve. Llama a la **oscuridad**: queda una lámpara encendida, y quien no está a su lado lo paga. Si no pilla a nadie, se le cae la cabeza al suelo cinco segundos |
| 4, al 42 % | **Se arranca la piel**, y de dentro sale una sombra: seis brazos, una cara que sonríe, un ojo en el pecho y un sol apagado detrás. La piel vacía se queda en el suelo, el cielo se pone rojo y cambian la música y la barra. Además de lo anterior (ahora tira agujas), corta en cruz, se deshace y aparece detrás de alguien, clava las púas en seis líneas, se ríe y vienen copias suyas desde el borde, y abre el ojo del pecho: dos rayos que dan vueltas |
| 5, al 18 % | Se cae el borde del mundo, lo atrae todo hacia la boca, los rayos son tres y aparece por la espalda varias veces seguidas |

- **Lo que se ve es lo que pega.** Los barridos y el giro dan cuando la mano pasa por donde está uno, ni antes ni después; las manos van bajas y se pueden saltar. Todo lo demás se marca en el suelo antes de caer.
- **Lo que se ve se puede golpear.** Cabeza, pecho, falda, brazos, antebrazos y manos son partes de su cuerpo (`VoidPart`) que van con cada hueso: espadas, flechas y hechizos cuentan en cualquiera. El tronco es macizo: nadie lo atraviesa. Cuando de verdad no se le puede herir (al despertar, bajo el suelo, dos segundos al cambiar de fase y mientras se arranca la piel), el golpe suena hueco y suelta humo negro. No se queja con cada golpe.
- **Barra propia** (`VoidBar`): dos mandíbulas que sujetan la sangre, con un colmillo por cada fase que queda. Tiembla con los golpes, se apaga cuando no se le puede herir y brilla cuando agacha la cabeza.
- **Música**: el *Dies irae* medieval, primero con una caja de música desafinada y luego con coro y tambores; la sombra tiene el suyo, más rápido. Mientras se arranca la piel no suena nada. Quien tiene la música del juego a cero la oye con el volumen de las criaturas hostiles.
- **No deja a nadie tranquilo.** Cada pocos segundos cambia de presa, también a quien se queda lejos. Después de siete ataques agacha la cabeza tres segundos y medio, y entonces recibe la mitad más.

- **Al ganar**: la **Última estrella** (amuleto: un golpe que mataría deja con media vida y aparta a los monstruos; descansa 20 minutos), acero dracónico, polvo de reliquias, el título «Quien cerró la puerta» y la escena final, con los nombres de quienes entraron, de la compañía y de la familia, y lo que quedó atrás. Mientras se lee, nada puede dañar a nadie. Al volver es de día.
- **En la historia** es el capítulo XI, «Lo que había antes».
- **Para probar** (operadores): `/vacio ir`, `/vacio presagio`, `/vacio ataque <nombre o fase>`, `/vacio palabras <cuáles>`, `/vacio final`.
- `tools/void_art/`: `body.py`, `motions.py` y `limbs.py` (cuerpo y movimientos: se dice dónde está cada mano en bloques y el brazo sale solo), `shadow.py` (la sombra, las manos perdidas y las agujas), `bar.py` (la barra), `build.py` (sombras, piedras, objetos y datos), `sounds.py` (sonidos y música), `words.py` (textos).

**Medido** con héroes automáticos que lo tienen todo al máximo, en difícil. Contra Zeus y Odín se apartan de la mitad de los golpes; contra The Void, además, esquivan siete de cada diez de los que les darían, como alguien que se lo sabe:

| | Zeus | Odín | The Void |
|---|---|---|---|
| Uno solo, de armadura pesada | 4 min 56 s; baja hasta el 45 % de la vida | | 6 min 42 s; 34 % |
| Uno solo, de ligera | 4 min 08 s; 62 % | | 5 min 55 s; 53 % |
| Uno solo, arquero | 4 min 01 s; 1 % (antes moría) | | 4 min 57 s; 54 % |
| Uno solo, mago | 4 min 27 s; 13 % (antes 6 min 36 s) | | 5 min 41 s; 30 % |
| Uno de pesada con cuatro compañeros de nivel 60 (ligera, arquero, mago y sacerdote) | 3 min 57 s; 65 % | 4 min 02 s; 57 % | 5 min 15 s; 30 % |

Uno solo que no esquive muere contra The Void en minuto y medio, pelee de cerca o de lejos: cada golpe quita entre un 14 y un 25 % de la vida con la mejor armadura. Con la mitad de los golpes esquivados, un arquero acababa con un 7 % de vida (medido con algo menos de daño que ahora).

Contra todo lo enorme, cada atacante tiene ahora su medio segundo de espera entre golpe y golpe; antes era uno para todos, y los golpes de quien pegaba menos se perdían.

## Las tres leyendas y los cuerpos nuevos

Proyecto `legends` (id `dragon_legends`). El dragón del End, el wither y el warden tienen cuerpo, pelea y resistencia nuevos. No sustituye a las criaturas del juego: la pelea va al lado, así que todo lo demás (logros, mapas, otros mods) las sigue reconociendo.

- **Dragón del End.** Es un dragón arcano: el mismo cuerpo, la misma piel (medianoche) y las mismas runas que los demás, algo más vivas con cada fase. Cada ataque es un gesto de ese cuerpo que da justo cuando lo avisa el suelo. Al morir cae a la isla y ahí se queda: se le quitan escamas, carne, huesos, sangre (con frascos), el corazón y al final el cráneo, como a cualquier dragón, además de lo que ya regalaba a cada jugador. Vuela con peso: se inclina según la curva y la velocidad, planea cuando no necesita batir las alas y las pliega al caer. Aterriza en el suelo de la isla, con cada pata sobre el bloque que tiene debajo, y camina hacia quien busca. En el suelo no rompe bloques. En el aire: estrellas, picado y aliento por una línea que se ve antes. En el suelo: mordisco, zarpas, cola, alas, pisotón, llamarada, rayo (segunda fase) y vacío (tercera). A dos tercios y a un tercio de su vida se esconde en un eclipse que alimentan cuatro cristales: si se rompen a tiempo cae aturdido.
- **Wither.** Andanadas, embestida, tumbas, nova, ejército, rayo y marchitamiento, en tres fases.
- **Warden.** Golpe, púas, salto, coro, manos y aliento; después del aliento jadea con el pecho abierto y recibe la mitad más. Tiene barra de jefe.
- **Aguante.** Más vida base, un 40 % más por cada otro jugador y un 12 % por compañero, y se cubren cuando les llueven golpes como los demás grandes. Los dioses miran también el equipo: contra alguien vestido de acero de dragón resisten mucho más que contra alguien de hierro.
- **Todas las criaturas del juego, rediseñadas a mano.** Los cinco esqueletos se parecen al wither: calavera con luz en las cuencas, mandíbula que se mueve, costillas y manos. Con la versión 25 llegan las demás, una a una: zombis con historia (el ahogado es un marinero enredado en su red; el congelado, un montañero con un brazo en el hielo), creeper al que se le enciende la pólvora por dentro, enderman que abre la boca al enfadarse, arañas, bruja, fantasma, slimes con cosas dentro, blaze, breeze, ghast, piglins, hoglins, saqueadores, gólems, guardianes, shulker, y todos los animales con sus razas y sus crías.
- **Encaja con lo de siempre.** Cada cuerpo tiene los mismos huesos que el del juego, así que andan, apuntan, montan, llevan armadura, silla, collar, lana teñida o un bloque en las manos igual que antes. Su tamaño para los golpes no cambia, y no afecta a cómo pelean. Se quita con `newBodies` en `config/dragon_legends-local.toml`.
- **Ligeras.** Cada caja del cuerpo sabe cuándo no se la ve: en las luces solo se dibujan las que brillan, y de lejos se saltan las que medirían menos de dos píxeles.
- **Ajustes** en `config/dragon_legends-*.toml`: `legendsFight`, `legendsEndurance`, `legendsStrength`, `legendsLook`, `newBodies`.
- **Pruebas** (operador): `/legend <ataque>`, `/legend move`, `/legend land`, `/legend phase`, `/legend testing`, `/legend tell`.
- **Con Iris**: sus teclas R, K e I chocan con las de aquí; la primera vez se quedan sin asignar.
- **Con Sodium** (lo pide Iris) cada caja de los cuerpos rediseñados dibuja sus propias caras (`client/Box`): Sodium se pone en el sitio del dibujo del juego y calcula la textura con los datos del constructor, que ahí son de relleno. Todas las criaturas se han visto con shader y sin él, una junto a otra.
- **El lobo** es de bloques lisos, sin relieve de pelo, y tiene rodillas: `WildLife.sit` lo sienta con las ancas en el suelo, también al cachorro y a su armadura.
- **Reliquias puestas**: `client/Under` mide la armadura de verdad (modelo y textura) a la altura de cada reliquia, y `client/Snug` la deja justo encima, con menos grosor. Donde la manga no llega, se ajusta a la piel o al guante. Antes se agrandaban por el guante y otra vez por la armadura.
- **Figuras y brazos doblados con shader**: Iris perdía la cuenta de las caras cuando Sodium escribía cajas enteras en medio, y salían triángulos negros. Lo corrige `motion` (`mixin/BufferBuilderMixin`); sin esos dos mods no hace nada.
- **Lo que se ve a través de la roca, con shader** (menas, cofres, dragones): el juego borra la profundidad antes de pintarlo, e Iris no le deja, así que quedaba detrás de la piedra. Con un shader puesto lo dibuja `iceandfire` (`render/misc/Through`), sin mirar la profundidad y con luz propia; sin él, el juego, como siempre.
- **Con un shader** (Iris y Complementary, probado): el Éter se ve blanco y el Eco oscuro, sin nubes prestadas; los avisos del suelo antes de un golpe llevan un fondo oscuro y cubren más, para que se vean también a pleno sol sobre piedra clara.
- Las volutas de los efectos propios no se dibujan en primera persona, porque nacen delante de los ojos. Los demás sí las ven.
- Los acompañantes no atacan a piglins, cowlings ni a sus muertos mientras no vayan a por nadie del grupo (etiqueta `dragon_realms:left_alone`).
- **Herramientas**: `tools/legend_art` (esculturas), una por criatura: `dragon.py`, `wither.py`, `warden.py`, `skeletons.py`, `skull.py`, `shard.py`. `client/Remade` pone cada cuerpo en el sitio del que trae el juego.

## Dragon Relics

99 reliquias que se llevan en las ranuras de Curios (anillos, collares, brazaletes, cinturones, amuletos, capas, coronas, guantes y botas) y que **se ven puestas**, también en primera persona.

- **Teclas**: `H` usa la reliquia activa y `J` abre la rueda para elegir otra. La recarga se ve abajo a la izquierda y no se pierde al salir del mundo.
- **Rarezas**: común, rara, épica y legendaria. Cada reliquia trae bonificaciones al azar.
- **Siete conjuntos de elemento** (anillo, collar, brazalete y cinturón): Brasa eterna, Invierno sin fin, Ira del cielo, Marea antigua, Bosque primigenio, Raíz de la montaña y Alas del ciclón. Con 2 piezas, 10 % más de daño contra los elementos débiles; con 3, 20 % menos de daño de esos elementos y del propio; con 4, un espíritu aliado que ataca solo y 15 % más de magia de ese elemento.
- **Dónde salen**: cofres de mazmorras, templos, fortalezas, ciudades antiguas y guaridas de dragón; dragones, gorgona, hidra, cíclope, sirena, serpiente marina, Warden y más. Muchas se fabrican, pero las mejores hay que encontrarlas (JEI dice dónde).
- **Altar de reliquias**: sube reliquias hasta el nivel V con polvo, experiencia y una ofrenda (oro o plata → diamante, esmeralda o zafiro → escamas de dragón → corazón de dragón), cambia sus bonificaciones o las rompe en polvo (las que has hecho tú devuelven poco más del que llevan dentro).
- **Con los otros mods**: más maná, hechizos más baratos y ecos de hechizo (Grimorios); los elementos de los dragones; se suma al doble salto de la Senda; armas a dos manos (Spartan Weaponry); y sigue los codos y rodillas de Dragon Motion.
- **Comandos** (operadores): `/reliquias give`, `/reliquias level` y `/reliquias cooldowns`. En la configuración se cambian la frecuencia en cofres y criaturas, las recargas y el coste del altar.

### Recetas de las reliquias

Todas las que se llevan en el mismo sitio se hacen con el mismo dibujo: un cuerpo (oro, cuero, plumas, escamas...) y una sola cosa que le da el poder. Las épicas piden además dos pizcas de polvo de reliquia y las legendarias, cuatro. El polvo sale de romper reliquias en el altar, y lo venden los clérigos y los vendedores ambulantes.

<details><summary>Todas las reliquias que se fabrican</summary>

| Qué | Con qué |
|---|---|
| Altar de reliquias | 2 × lingote de oro, hueso de dragón, 6 × pizarra profunda pulida |
| Anillo de un elemento | 3 × lingote de oro, sangre de ese dragón |
| Brazalete de un elemento | 5 × escamas de ese dragón, su sangre |
| Colgante de un elemento | 5 × lingote de oro, corazón de ese dragón, 2 × polvo de reliquia |
| Cinturón de un elemento | 5 × escamas de ese dragón, lingote de su acero, 2 × polvo de reliquia |
| Anillo de sangre | 3 × hueso de Wither, sangre de dragón (cualquiera) |
| Anillo imán | 3 × lingote de hierro, magnetita |
| Sello de la codicia | 3 × bloque de oro, bloque de esmeralda |
| Anillo de la estrella | 3 × lingote de plata, polvillo mágico |
| Sello gemelo | 3 × lingote de acero de dragón (cualquiera), diamante, 2 × polvo de reliquia |
| Sello del titán | 3 × bloque de cobre, colmillo de trol |
| Anillo del halcón | 3 × lingote de plata, garra de hipogrifo |
| Anillo del jinete | 3 × hueso de dragón, corazón de dragón (cualquiera), 2 × polvo de reliquia |
| Collar de colmillos | 5 × hilo, colmillo de trol |
| Collar de la hidra | 5 × lingote de oro, corazón de hidra, 2 × polvo de reliquia |
| Lágrima de sirena | 5 × lingote de oro, lágrima de sirena, 2 × polvo de reliquia |
| Brújula del tesoro | 5 × lingote de oro, brújula |
| Colgante del escudo arcano | 5 × lingote de oro, zafiro |
| Brazalete de espinas | 5 × arbusto muerto, cactus |
| Brazalete del berserker | 5 × cuero, colmillo de trol, 2 × polvo de reliquia |
| Brazal del arquero | 5 × cuero, pluma de anfíptero, 2 × polvo de reliquia |
| Brazalete del herrero | 5 × lingote de oro, yunque |
| Brazalete del garfio | 5 × cadena de hierro, gancho de cuerda, 2 × polvo de reliquia |
| Brazalete rúnico | 5 × lingote de acero de dragón (cualquiera), bloque de amatista, 2 × polvo de reliquia |
| Cinturón del alquimista | 5 × cuero, soporte para pociones |
| Cinturón del gigante | 5 × cuero de trol (cualquiera), ojo de cíclope |
| Cinturón de herramientas | 5 × cuero, pico de hierro |
| Cinturón de la serpiente marina | 5 × escamas de serpiente marina, colmillo de serpiente marina, 2 × polvo de reliquia |
| Cinturón del banquete | 5 × cuero, tarta |
| Corazón de dragón vivo | 4 × corazón de dragón (cualquiera), estrella del Nether, 4 × polvo de reliquia |
| Farol de almas | 4 × ectoplasma, farol de almas, 2 × polvo de reliquia |
| Lámpara de la pixie | 4 × polvillo mágico, tarro |
| Ojo de dragón | 4 × escamas de dragón (cualquiera), ojo de ender |
| Silbato de hueso de dragón | 4 × hueso de dragón, flauta de hueso de dragón |
| Dado de la suerte | 4 × bloque de huesos, bloque de oro |
| Espejo de Perseo | 4 × panel de cristal, ojo de cocatriz, 2 × polvo de reliquia |
| Capa de anfíptero | 5 × pluma de anfíptero, cráneo de anfíptero, 2 × polvo de reliquia |
| Capa de hipogrifo | 7 × pluma, garra de hipogrifo |
| Manto del señor dragón | 4 × escamas de dragón (cualquiera), corazón de dragón (cualquiera), 4 × polvo de reliquia |
| Capa de la tejedora | 7 × telaraña, ojo de araña |
| Pellejo de trol | 7 × cuero de trol (cualquiera), colmillo de trol |
| Capa del Estínfalo | 5 × pluma de ave del Estínfalo, lingote de cobre, 2 × polvo de reliquia |
| Corona de los dragones | 4 × lingote de acero de dragón (cualquiera), cráneo de dragón (cualquiera), 4 × polvo de reliquia |
| Casco del minero | 4 × lingote de oro, farol |
| Corona de laurel | 4 × hojas, casco de oro |
| Cuernos de carnero | 4 × cuero, cuerno de cabra, 2 × polvo de reliquia |
| Ojo del cíclope | 4 × cuero, ojo de cíclope, 2 × polvo de reliquia |
| Guantes de la forja | 4 × cuero, alto horno |
| Guantes del duelista | 4 × lana roja, diamante |
| Guantes del jardinero | 4 × cuero, bloque de huesos |
| Puños de piedra | 4 × piedra, obsidiana |
| Garras de dragón | 4 × escamas de dragón (cualquiera), lingote de acero de dragón (cualquiera), 4 × polvo de reliquia |
| Botas de zancudo | 6 × cuero, aleta de hipocampo |
| Botas de siete leguas | 6 × cuero, garra de hipogrifo, 2 × polvo de reliquia |
| Botas de escarcha | 6 × cuero, hielo azul |
| Sandalias del sátiro | 6 × cuero, bola de slime |
| Botas silenciosas | 6 × lana, sculk |

</details>

### Equipo templado

Cualquier arma, arco, armadura, escudo, herramienta, varita o grimorio del pack puede tener un **temple**, que se nota en su nombre, su color y el marco de su descripción:

| Temple | Propiedades | Además |
|---|---|---|
| Común | 1 | |
| Raro | 2 | |
| Épico | 3 | Nombre propio; las armaduras son de una de seis casas |
| Legendario | 4 | Un poder único |

Hay 40 propiedades (robar vida, críticos, daño de un elemento, esquivar, espinas, doble cosecha...), 18 poderes legendarios y 6 casas de armeros que dan ventaja con dos y con cuatro piezas, aunque sean de materiales distintos. Aparece en cofres y lo sueltan los monstruos, mejor cuanto más fuertes. También se consigue en el **altar de reliquias**: templa lo que pongas encima, cambia sus propiedades o lo deshace en polvo de reliquia. El temple se conserva al mejorar el objeto en la mesa de herrería. Lo que hay en el suelo brilla según su rareza.

`/reliquias temple <common|rare|epic|legendary> [poder]` templa lo que llevas en la mano (operadores).

**Lo que mejora no empieza de cero.** Un arma, armadura, varita o libro que se convierte en otro mejor en la mesa de trabajo (un arma de hueso con sangre de dragón, un escudo con escamas...) conserva el temple con sus vetas, los encantamientos, el nombre, quién lo forjó y lo gastado que está. Si se juntan varios, cuenta el mejor. Un arco que se gasta para hacer una ballesta es solo material.

## Bestias

Las criaturas de siempre pelean a su manera. Todas las que luchan, y algunas que solo se defienden, tienen una maña propia; las más importantes, dos. El módulo es `beasts` y no cambia texturas ni modelos: de eso se encarga `legends`. El dragón del End, el wither y el warden van aparte.

- **Avisan siempre.** Con el cuerpo, con un ruido que tiene subtítulo y, si golpean una zona, con una marca en el suelo. Entre el aviso y el golpe hay al menos 0,6 segundos, y casi siempre cerca de uno. Lo que se ve marcado es lo que golpea.
- **Se pueden evitar.** Sal de la marca o levanta el escudo (las maldiciones y el chillido del ghast lo atraviesan). Las que en la tabla llevan ✂ se cortan con un buen golpe, de al menos un 4 % de su vida: la criatura se tambalea y tarda más en volver a intentarlo.
- **Con el nivel.** Por debajo del 5 no hacen nada especial, entre el 5 y el 9 muy de vez en cuando, desde el 10 usan la primera y desde el 35 la segunda, y cada vez más a menudo. Quien no tiene nivel (lobos, gólems, cabras) se guía por el tuyo.
- **Con medida.** Como mucho dos preparan algo a la vez contra la misma persona (tres desde el nivel 35), y nunca empiezan juntas. Un acierto vale entre 1,3 y 2 golpes normales de esa criatura, o menos si además empuja, ralentiza, ciega o envenena.
- **Medido.** Cinco monstruos contra los dos personajes de verdad, y contra uno de nivel 26 con diamante: quien se queda quieto pierde entre un 5 % y un 45 % más de vida que sin mañas; quien se aparta cuando avisan pierde lo mismo que antes o algo menos. A quien empieza (nivel 4) casi no le tocan, y compañeros y gólems ganan los mismos combates.
- **Sin trampas.** No rompen ni ponen bloques, no roban nada y nadie sale despedido hacia un abismo o hacia la lava: si no hay suelo firme detrás, el empujón se queda en nada. El salto del creeper acaba en su explosión de siempre, con la mecha de siempre.
- **También las tuyas.** Tus lobos, tus gatos y los gólems usan sus mañas contra lo que atacan, sin tocarte a ti ni a los tuyos. Tus compañeros entienden las marcas y se apartan.

| Criatura | Desde el nivel 10 | Desde el nivel 35 | Cómo evitarlas |
|---|---|---|---|
| Zombi | **Abrazo**: agarra y muerde dos veces ✂ | **Horda**: grita y los suyos corren más ✂ | Da un paso atrás cuando abra los brazos; si te coge, pégale |
| Disecado | **Puñado de arena**: ciega | **Tolvanera**: embiste envuelto en arena | De lado |
| Ahogado | **Ola**: golpea y empuja | **Soga de agua**: tira de ti | De lado |
| Aldeano zombi | **Arrebato**: tres golpes seguidos ✂ | **Abrazo** ✂ | De lado, o pégale antes |
| Piglin zombificado | **Molinete**: a todo su alrededor | **Venganza**: llama a los suyos ✂ | Aléjate tres pasos |
| Escarchado | **Aliento helado** | **Pedrisco** donde estabas | De lado; sal del círculo |
| Esqueleto | **Tiro cargado**: rodilla en tierra, el doble de daño | **Paso atrás** con flecha al vuelo | Sal de la línea; no te le pegues de frente |
| Errante | **Flecha de escarcha** que cae del cielo | Paso atrás | Sal del círculo |
| Ciénago | **Lluvia de esporas**: deja una nube de veneno | Paso atrás | Sal del círculo y no vuelvas a entrar |
| Momificado | **Abanico** de cinco flechas | Paso atrás | De lado, o detrás de algo |
| Esqueleto del Wither | **Siega**: tajo ancho que marchita | **Carrera** con la hoja baja | Atrás; de lado |
| Araña | **Hilo**: te atrapa y tira de ti ✂ | **Salto** | Sal de la línea; sal del círculo |
| Araña de cueva | **Escupitajo** de veneno | **Salto** venenoso | Igual |
| Creeper | **Finta**: se escabulle y vuelve más deprisa | **Salto con mecha**: cae cerca y entonces se enciende | Aléjate más de seis bloques y se apaga |
| Lepisma, endermite | **Bajo tierra** y **parpadeo**: salen a tus pies | | Sal del círculo |
| Enderman | **Cambio de sitio** ✂ | **Brazos largos**: te acerca de un zarpazo | Escóndete o pégale; de lado |
| Shulker | **Portazo**: empuja a su alrededor | **Suelo que sube**: te eleva un momento | Aléjate; sal del círculo |
| Vindicador | **Hachazo en salto** | **Carga** | Sal del círculo; de lado |
| Saqueador | **Virote cargado** | **Cohete** | Sal de la línea; sal del círculo |
| Evocador | **Corro de fauces** | **Empujón de almas** | Sal del círculo |
| Vex | **Picado** | | De lado |
| Devastador | **Embestida** | **Pisotón** | De lado; aléjate |
| Bruja | **Frasco que hierve**: deja una nube | **Maldición**: debilidad y lentitud ✂ | Sal del círculo; ponte a cubierto o pégale |
| Ilusionista | **Abanico** de flechas | Paso atrás | De lado |
| Blaze | **Bocanada** de fuego | **Columna** bajo tus pies | De lado; sal del círculo |
| Ghast | **Lágrimas de fuego** en tres sitios | **Chillido**: mareo y lentitud ✂ | Entre los círculos; a cubierto, o un flechazo |
| Slime, cubo de magma | **Plancha**: salta y aplasta | | Sal del círculo |
| Slime | **Pegote**: ralentiza (también los pequeños) | | De lado |
| Cubo de azufre | **Nube de azufre**, solo si le pegas | | Aléjate |
| Piglin | **Polvo de oro** a los ojos | **Tres tajos** ✂; con ballesta, **virote cargado** | De lado |
| Piglin bruto | **Mazazo** | **Carga** | De lado |
| Hoglin | **Cornada** que levanta | **Pisotón** | De lado; aléjate |
| Zoglin | **Desbocado**: tres embestidas seguidas | **Pisotón** | De lado, tres veces |
| Guardián | **Púas** | **Chorro** que empuja | Aléjate; de lado |
| Guardián anciano | **Remolino** que atrae, y luego púas | **Púas** | Nada hacia fuera |
| Nautilo, nautilo zombi | **Barrena** | | De lado |
| Delfín, ajolote | **Coletazo** | | Aléjate |
| Pez globo | **Se hincha** y pincha, si le pegas | | Aléjate |
| Lobo | **Al tobillo**: ralentiza | **Cerco** (desde el 20): uno aúlla y los demás te rodean ✂ | Sal del círculo; pega al que aúlla |
| Zorro, ocelote, gato, conejo asesino | **Salto** | | Sal del círculo |
| Oso polar | **Zarpazo** de pie | **Rugido**: lentitud y debilidad ✂ | Atrás; pégale o aléjate |
| Panda | **Voltereta** | | De lado |
| Llama | **A los ojos**: ciega | | De lado |
| Cabra | **Topetazo**, si le pegas | | De lado |
| Abeja | **Picado** | | De lado |
| Gólem de hierro | **Palmada sísmica** | **Manotazo** (desde el 20) | Aléjate |
| Gólem de nieve | **Bola enorme** que hiela | | Sal del círculo |
| Crepitante | **Raíces** bajo tus pies, aunque lo mires | **Zarpazo** | Sal del círculo |
| Camello disecado, caballo zombi | **Atropello**, si alguien los monta | | De lado |
| Fantasma | **Picado** | **Vendaval** que empuja | De lado; aléjate |
| Breeze | **Tornado** que te levanta | **Ráfaga** | Aléjate; de lado |

**Voces.** Cada criatura tiene más variedad en lo que ya decía: 451 sonidos del juego llevan otras versiones de sus propios archivos, algo más graves o más agudas, y algunas toman prestado algo de una pariente. La voz y los pasos bajan de tono con el nivel y con el tamaño: un zombi del 60 suena más hondo que uno del 5. Un monstruo gruñe por lo bajo cuando te descubre (como mucho una vez por minuto, y nunca varios a la vez), y los animales tranquilos se contestan entre ellos. Nada suena más fuerte que antes. El dragón del End, el wither, el warden y la gente quedan como estaban.

**Ajustes**, en `config/dragon_beasts-local.toml`: `tricks` (sí o no), `trickStrength` (fuerza), `trickFrequency` (frecuencia), `tricksFromLevel` (desde qué nivel) y `livelyVoices` (voces). En un servidor manda el del servidor. Quien tenga permisos puede ver cualquier maña con `/bestias` y su nombre, por ejemplo `/bestias zombie.grab`: aparece una criatura de nivel 40 que se la hace. En modo creativo no funciona, porque ahí nadie ataca.

Los sonidos y textos salen de `tools/beast_art/lang.py`, que también comprueba que cada maña del código tenga los suyos.

## Dragon Motion

Animaciones, combate y manos. No hay que fabricar nada: funciona desde el principio.

- **Tu personaje se mueve de verdad**: rodillas y codos que se doblan, respiración, gestos al estar quieto, y animaciones propias para andar, correr, saltar, caer, agacharse, escalar, nadar, gatear, montar y volar con élitros.
- **Combos para cada arma**: espadas, hachas, mazas, tridentes, herramientas, puños y las armas de Spartan Weaponry encadenan golpes distintos, con estela del color de su elemento.
- **Guardia**: tras golpear a alguien, los puños o el arma quedan en alto. Sin enemigos cerca se relajan solos en dos o tres segundos, y al instante si usas un objeto o cambias de mano. Picar un bloque o una planta no pone en guardia.
- **Dos armas a la vez**: pon un arma de una mano en cada mano y golpea con clic izquierdo. Las manos se turnan siempre, golpees despacio o deprisa: si haces clic antes de tiempo, el golpe espera su turno. Dos de cada ocho golpes son de las dos hojas a la vez, y dan las dos. Cada arma gasta su uso y pone su daño, sus encantamientos, su elemento y sus rasgos. La segunda mano hace el 65 % del daño y el ritmo es un 35 % más rápido: en total, un 30-35 % más de daño que con una espada, a cambio de no llevar escudo. Bajo la mira, dos hojitas dicen con qué mano toca dar. Las armas a dos manos siguen ocupando las dos.
- **En primera persona** el puño sujeta la empuñadura y la punta se inclina un poco hacia dentro: el centro de la pantalla queda libre con una y con dos, también en pantallas anchas, y solo lo cruzan al golpear.
- **Manos visibles en primera persona**: antorchas en el puño, faroles que cuelgan y se balancean, y los dos brazos al correr, nadar, escalar o lanzar hechizos.
- **Cada cosa, bien cogida**: las armas por la empuñadura, los libros sagrados ante el pecho y abiertos con las dos manos al leer, los escudos derechos al cubrirse y las astas largas a un lado de la mira, en primera y en tercera persona.
- **Luz en la mano**: antorchas, faroles y piedra luminosa alumbran al llevarlos o al tirarlos al suelo.
- **Corazones de las criaturas**: cada animal, monstruo y dragón lleva su vida encima de la cabeza; los dragones y las criaturas elementales, del color de su elemento. Con más de 40 puntos de vida, los diez corazones son el total y el número sale arriba. Los jefes no los llevan porque tienen su barra. En los ajustes se elige siempre, al pelear o nunca, y el tamaño.
- **Ajustes**: Mods → Dragon Motion → Configuración, o asigna la tecla «Ajustes de las animaciones» en Controles.
- Las reglas de las dos armas (activarlas, daño y velocidad) están en `config/dragon_motion-synced.toml`.

## Servidores

`tools/server` hace la carpeta para poner en casa dos servidores con una sola dirección: Eight Dragons en extremo y Cobbleverse.

- **`ordeal/`** (Eight Dragons: Ordeal) va solo en el servidor. Cuando muere un jugador, sale quién y cómo, corren 15 segundos y el mundo se acaba. Apunta el intento, el tiempo y el récord en `reto/reto.json` y los enseña con Tab, en la lista de servidores y con `/reto`. `/reto perdonar` para la cuenta y revive al muerto; `/reto nuevo` pide otro mundo. Quien termina la historia gana el mundo, que ya no se borra.
- **`tools/server/src`** (`anfitrion.jar`) abre los servidores, empieza un mundo nuevo en su propia carpeta (`intento-001`, `intento-002`...) y pone a alguien en la puerta: por lo primero que dice cada Minecraft sabe su versión y lo lleva a su servidor. A quien llega mientras se crea el mundo lo tiene esperando, y así todos vuelven a entrar solos.
- `bash tools/server/build.sh` y después `python3 tools/server/folder.py <eight_dragons.jar> <carpeta con Curios y JEI> <salida>`.

## Créditos

- **Ice and Fire** original: Alexthe666 / AlexModGuy y TheBv.
- **Ice and Fire: Community Edition**, **Uranus** y **Jupiter**: IAFEnvoy y colaboradores de CE.
- Las notas del port no oficial a 26.3 (Ashtonite365) se usaron como referencia de cambios de API.
- **Spartan Weaponry**: ObliviousSpartan (autor original), xwerffx (ideas y arte), Mai-xiyu (port a NeoForge 1.21.1) y Oculifelis (port a 26.1.2).
- **Curios**: TheIllusiveC4 (LGPL-3.0). `heroes/.../assets/curios/textures/gui/curios/inventory.png` es su dibujo con nuestros colores, bajo la misma licencia.
- **Spartan Weaponry: Ice and Fire**: KreloX, con texturas de ChoglixVT; port a 1.21.1 de Mai-xiyu.

## Licencia

Spartan Weaponry usa **Apache 2.0** y Spartan Weaponry: Ice and Fire usa **MIT** (ver `LICENSE` en cada carpeta).

Grimorios de Dragón, Dragon Elements, Senda del Dragón, Dragon Motion, Dragon Relics, La ira del Olimpo, Mazmorras de Dragón, El Eco, El Éter, Héroes de Dragón, Mochilas de Dragón, Reinos de Dragón, Leyendas y Bestias se publican bajo la **GNU LGPL-3.0 o posterior**.

Ice and Fire CE, Uranus y Jupiter están bajo la **GNU LGPL-3.0**. Este port es una versión modificada y se distribuye bajo la misma licencia (ver `LICENSE` en cada carpeta). El archivo único lleva todas las licencias y los créditos en su carpeta `licencias/` (los pone `tools/bundle/bundle.py`). Cualquier jar publicado debe incluir los archivos de licencia, enlazar a este código fuente y marcarse como modificado y no oficial.

## Estado

- Compila en Minecraft 26.4.1 con NeoForge 26.4.1.4-beta (Uranus, Jupiter e Ice and Fire).
- Un servidor dedicado arranca, carga todos los datos y genera el mundo sin errores del mod.
- El cliente arranca con todos los mods, entra en un mundo y dibuja las armas, el inventario y los dragones.
- Las armas de Spartan con materiales de Ice and Fire aplican sus efectos (fuego, hielo, rayo) en combate.
- Las armas y los arcos de myrmex del complemento no se pueden fabricar: Ice and Fire CE no tiene myrmex. Están ocultos en el modo creativo.
- **Pestañas del creativo.** Van seguidas por temas: dragones, armería, magia, reliquias, mochilas, héroes, reinos, mazmorras, Olimpo, Éter y Eco. Dentro de cada una, cada clase de cosa tiene su sitio y los elementos van siempre en el mismo orden: fuego, hielo, rayo, agua, planta, tierra, viento y arcano. Lo ordena `TabOrder` (en `iceandfire/`): una cosa nueva solo tiene que llamarse como las de su clase para caer en su sitio, y lo que no encaja en ninguno queda al final, a la vista.
- JEI (26.4.1-32.5.0.18, necesita también MezzConfig): forjas de dragón de los 8 elementos, eclosión de huevos, aceites y flechas y virotes con poción. Es opcional.
- Integraciones desactivadas hasta que tengan versión 26.4: Jade, EMI, Ponder, ProjectE, Ars Nouveau. Curios sí (18.0.0-beta.2+26.4).
- Todas las armas, arcos, tridentes, armaduras y túnicas de todos los mods se pueden encantar en la mesa y en el yunque, y reparar con su material.
- Las armas a dos manos se empuñan con las dos, también la guadaña: la mano secundaria queda bloqueada y el personaje las sujeta y golpea con ambos brazos. Si llevas un escudo, cuelga de la espalda mientras tanto (salvo que lleves una mochila puesta). Llevar algo en la otra mano ya no resta daño.
- Los arcos, ballestas y armas arrojadizas aplican los efectos de su material, y las criaturas congeladas se ven dentro de un bloque de hielo.
- Todas las armas y herramientas están redibujadas a 32x32, con animaciones en las elementales. Las texturas anteriores siguen disponibles como paquetes de recursos opcionales ("texturas clásicas de armas").

## Compilar

Necesitas JDK 25.

```bash
./build-all.sh
```

Genera un jar por proyecto en `<proyecto>/build/libs`: `uranus/build/libs/uranus-3.0.jar`, `jupiter/build/libs/jupiter-2.4.3-26.4.1.jar` e `iceandfire/build/libs/iceandfire-2.2.3.jar`.

El orden importa, porque unos se compilan contra los jars de otros. Si compilas uno a uno, `motion` va antes que `relics`, `olympus`, `heroes` y `realms`: lo que se lleva puesto (los regalos de los dioses, por ejemplo) sigue la rodilla y el codo que `motion` da al cuerpo. En el juego siguen siendo independientes.

## Instalar

Con NeoForge 26.4.1.4-beta instalado, copia a la carpeta `mods` el archivo `eight_dragons-26.4.1-<versión>.jar` y [Curios 18.0.0-beta.2+26.4](https://maven.theillusivec4.top/top/theillusivec4/curios/curios-neoforge/).

`python3 tools/bundle/bundle.py <versión> <carpeta>` crea ese archivo con todos los mods dentro, después de compilarlos. Dentro van los mismos mods con sus mismos nombres, así que los mundos y ajustes de antes siguen valiendo. **Quita de `mods` los jars sueltos** de versiones anteriores: no pueden estar las dos cosas. Los jars sueltos también funcionan por separado.

Haz copia de seguridad de tus mundos: es una versión beta no oficial.

## Herramientas del port

- `tools/unify.py`: une los progresos de todos los mods en un árbol. `tools/hero_art/chronicle.py` escribe la Crónica y `story.py`, la historia (sus misiones, escenas y textos; con un archivo detrás, también la tabla).
- `tools/gui_extract_codemod.py`: adapta las pantallas a la API de interfaz de 26.4.
- `tools/convert_data_26_4.py` y `tools/validate_data_26_4.py`: convierten y validan los datos (botín, logros, recetas) al formato de 26.4.
- `tools/weapon_art/generate.py`: dibuja todas las texturas de armas (siluetas en `shapes.py`, paletas y animaciones en `render.py`). Necesita Pillow, NumPy y SciPy.
- `tools/deep_art/`: todo lo del Eco. `blocks.py` dibuja los bloques, `mobs.py` esculpe y anima las criaturas (`ground.py` les pone los pies en el suelo), `sounds.py` compone los sonidos y la música, `data.py` (con `land.py`) escribe el terreno, los sitios, el botín y las recetas, `spells.py` los dibujos de los hechizos y `lang.py` los textos.
- `tools/aether_art/`: todo lo del Éter. `dyes.py` tiene las tablas de colores con las que el juego tiñe sus propios dibujos (y comprueba que ninguna sombra cambie de sitio), `own.py` los pocos dibujos propios, `beings.py` esculpe las criaturas sobre los huesos de sus gemelas (con las herramientas de `legend_art`), `sun.py` el Solsticio (`mobs.py` lo guarda), `eggs.py` saca los huevos generadores de las caras de las criaturas, `noises.py` compone los sonidos y la música, `data.py` (con `twin.py` y `land.py`) escribe los datos y `lang.py` los textos. `view.py` enseña los edificios sin abrir el juego.
- `tools/recipe_book.py`: hace que cada receta de los mods propios aparezca en el libro de recetas al llevar encima su ingrediente principal. Lo llaman los generadores de datos.
- `tools/magic_art/generate.py`: dibuja todas las texturas de Grimorios de Dragón. `tools/magic_art/data.py` crea sus modelos, recetas, etiquetas y textos.
- `tools/element_art/`: dibuja las texturas y crea los modelos, recetas, etiquetas y textos de los elementos nuevos. `tools/dragon_art/water.py`, `plant.py` y `earth.py` hacen el modelo y la piel de cada dragón, y `skeleton.py` lo que queda de sus cuernos, ramas y aletas en el esqueleto y el cráneo.
- `tools/dragon_art/bestiary.py`: escribe los capítulos de dragones del bestiario en español e inglés y dibuja sus láminas con los propios modelos (`figures.py` los pone de perfil en pocos píxeles, `plates.py` pinta alientos, trucos, huevos y nidos, y `pages.py` reparte el texto y avisa si algo se sale de la página).
- `tools/dragon_art/studio/studio.py`: dibuja a los dragones en movimiento sin abrir el juego, con las mismas clases que los mueven dentro. Con `CHECK=1` busca pies que resbalan y saltos bruscos. `stripes.py` pinta las rayas del aliento de cada elemento y `breath_art.py`, las llamas, la escarcha y las chispas.
