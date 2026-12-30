"""Everything that is read, as (Spanish, English)."""
from sculpts import ELEMENTS

NAMES = dict(fire=("fuego", "Fire"), ice=("hielo", "Ice"), lightning=("rayo", "Lightning"), water=("agua", "Water"), plant=("planta", "Plant"), earth=("tierra", "Earth"), wind=("viento", "Wind"), arcane=("dragón arcano", "Arcane"))
SCALES = dict(
    fire=("Todavía está tibia. En invierno se agradece.", "It is still warm. In winter one is glad of it."),
    ice=("Lo que guardas en ella no se estropea nunca.", "Whatever is kept in it never goes bad."),
    lightning=("Te pone los pelos de punta, literalmente.", "It makes your hair stand on end, literally."),
    water=("Huele a mar aunque estés en el desierto.", "It smells of the sea, even in the desert."),
    plant=("Riégala de vez en cuando.", "Water it now and then."),
    earth=("Pesa menos de lo que parece. Un poco menos.", "It weighs less than it seems. A little less."),
    wind=("Casi tira de ti hacia arriba.", "It almost pulls you upwards."),
    arcane=("De noche, si la abres, se ven estrellas al fondo.", "Open it at night and there are stars at the bottom."))

# name, lore
PACKS = dict(
    satchel=(("Zurrón de viajero", "Cuero, un buen nudo y ganas de ver mundo."), ("Traveller's Satchel", "Leather, a good knot and a wish to see the world.")),
    adventurer_pack=(("Mochila de aventurero", "Con petate y cuerda: media aventura ya está resuelta."), ("Adventurer's Pack", "With a bedroll and a rope, half of the adventure is solved.")),
    explorer_pack=(("Mochila de explorador", "Los mapas dicen adónde ir. El farol, por dónde volver."), ("Explorer's Pack", "The maps tell where to go. The lantern, how to come back.")),
    **{'dragon_pack_' + e: ((f"Mochila de escamas de {NAMES[e][0]}", SCALES[e][0]), (f"{NAMES[e][1]} Scale Pack", SCALES[e][1])) for e in ELEMENTS},
    titan_pack=(("Mochila de los titanes", "Atlas sostuvo el cielo. Tú, seis filas de cosas que no piensas tirar."), ("Pack of the Titans", "Atlas held up the sky. You hold six rows of things that you will never throw away.")),
    mimic_pack=(("Mochila mímica", "Le caes bien. De momento."), ("Mimic Pack", "It likes you. So far.")),
    dwarven_pack=(("Arcón de espalda enano", "Un enano lo llevó tres días sin quejarse. Al cuarto, tampoco."), ("Dwarven Chest-Pack", "A dwarf carried it for three days without a complaint. On the fourth, neither.")),
    herbalist_basket=(("Cesto de herborista", "Dentro siempre es primavera."), ("Herbalist's Basket", "Inside of it, it is always spring.")),
    quiver_pack=(("Mochila carcaj", "Quien la cosió sabía contar flechas, no enemigos."), ("Quiver Pack", "Whoever sewed it knew how to count arrows, not enemies.")),
    alchemist_rack=(("Estantería de alquimista", "No corras. O corre, pero con cuidado."), ("Alchemist's Rack", "Do not run. Or run, but carefully.")),
    void_pack=(("Mochila del vacío", "Si la miras mucho rato, te pregunta qué buscas."), ("Void Pack", "Look at it for long enough and it asks what you are looking for.")))

# name of the trait, what it does
TRAITS = dict(
    mimic_pack=(("Muerde", "Cuando te pegan cuerpo a cuerpo, la mochila le da un bocado a quien lo hizo: 5 de daño."), ("It Bites", "When you are hit up close, the pack takes a bite out of whoever did it: 5 damage.")),
    dwarven_pack=(("Firme como la roca", "Te empujan un 40 % menos y llevas 3 puntos más de armadura."), ("Firm as Rock", "You are pushed back 40% less and have 3 more points of armor.")),
    herbalist_basket=(("Mano verde", "Las cosechas maduras dan más y se replantan solas. Lo que recoges del campo va directo al cesto."), ("Green Hand", "Ripe crops give more and plant themselves again. What you gather in the fields goes straight into the basket.")),
    quiver_pack=(("Siempre una más", "Si te quedas sin flechas, la mochila te pasa las que lleva dentro. Tus proyectiles hacen un 10 % más de daño."), ("Always One More", "When you run out of arrows, the pack hands you those that are inside. Your projectiles deal 10% more damage.")),
    alchemist_rack=(("A mano", "Con su tecla bebes la poción que más falta te hace, sin cartuchera. Las buenas te duran la mitad más."), ("Close at Hand", "Its key drinks the potion that you need most, no belt needed. Good ones last half as long again.")),
    void_pack=(("El vacío te devuelve", "Si caes al vacío, te saca de él y te deja en el último suelo firme. Luego descansa diez minutos."), ("The Void Gives You Back", "If you fall into the void, it pulls you out and sets you on the last firm ground. Then it rests for ten minutes.")))

# name, what it does
UPGRADES = dict(
    magnet=(("Imán de bolsillo", "Atrae los objetos del suelo a tu alrededor. Agachado descansa."), ("Pocket Magnet", "Pulls the items on the ground around you. It rests while you sneak.")),
    collector=(("Bolsillo clasificador", "Lo que recoges va a la mochila si ya hay algo igual dentro, o si no te cabe nada más encima."), ("Sorting Pocket", "What you pick up goes into the pack if there is more of the same inside, or if you cannot carry anything else.")),
    feeder=(("Bolsa de comida", "Come de la mochila por ti cuando tienes hambre, sin desperdiciar nada."), ("Feeding Pouch", "Eats out of the pack for you when you are hungry, without wasting anything.")),
    potion_belt=(("Cartuchera de pociones", "Con una tecla bebes de la mochila la poción que más falta te hace."), ("Potion Belt", "A key drinks the potion that you need most out of the pack.")),
    torch_keeper=(("Portaantorchas", "Las antorchas que llevas en la mano se rellenan con las de la mochila."), ("Torch Keeper", "The torches in your hand are refilled with those of the pack.")),
    workbench=(("Mesa de trabajo plegable", "Abre una mesa de trabajo desde la mochila."), ("Folding Workbench", "Opens a crafting table out of the pack.")),
    fire_lining=(("Forro ignífugo", "La mochila no arde ni en la lava."), ("Fireproof Lining", "The pack does not burn, not even in lava.")),
    soul_charm=(("Amuleto de alma", "Si mueres con la mochila puesta, se queda contigo con todo lo que lleva."), ("Soul Charm", "If you die with the pack on your back, it stays with you and so does all that is inside.")))

OTHER = {
    'itemGroup.dragon_packs': ("Mochilas", "Packs"), 'curios.identifier.backpack': ("Mochila", "Backpack"), 'curios.modifiers.backpack': ("Al llevarla a la espalda:", "When worn on the back:"),
    'key.category.dragon_packs.category': ("Mochilas", "Packs"), 'key.dragon_packs.open': ("Abrir la mochila", "Open the pack"), 'key.dragon_packs.drink': ("Beber una poción de la mochila", "Drink a potion out of the pack"),
    'tooltip.dragon_packs.slots': ("%s de %s huecos · %s de %s mejoras", "%s of %s slots · %s of %s upgrades"), 'tooltip.dragon_packs.fireproof': ("No arde ni en la lava", "Does not burn, not even in lava"),
    'tooltip.dragon_packs.dyeable': ("El cuero se puede teñir", "The leather can be dyed"), 'tooltip.dragon_packs.use': ("[%s] Abrir la que llevas puesta", "[%s] Open the one that you wear"),
    'tooltip.dragon_packs.hidden': ("Nadie te la ve puesta: pulsa el cuadradito de la esquina de su ranura", "Nobody sees it on you: click the small square in the corner of its slot"),
    'tooltip.dragon_packs.wear': ("Agáchate y úsala para ponértela", "Sneak and use to put it on"),
    'tooltip.dragon_packs.on': ("Funcionando", "Turned on"), 'tooltip.dragon_packs.off': ("En pausa", "Turned off"), 'tooltip.dragon_packs.upgrade': ("Mejora: va en los bolsillos laterales de una mochila", "Upgrade: goes into the side pockets of a pack"),
    'gui.dragon_packs.sort': ("Ordenar", "Sort"), 'gui.dragon_packs.sort.desc': ("Junta lo igual y pone orden", "Joins what is alike and tidies up"), 'gui.dragon_packs.store': ("Guardar lo repetido", "Store what is there already"),
    'gui.dragon_packs.own': ("Ordenar el inventario", "Tidy the inventory"), 'gui.dragon_packs.own.desc': ("Junta lo igual y pone orden; la barra rápida no se toca", "Joins what is alike and tidies up; the hotbar is left alone"),
    'gui.dragon_packs.trash': ("Basura", "Bin"), 'gui.dragon_packs.trash.desc': ("Suelta aquí lo que no quieras. Clic derecho: solo uno", "Drop here what you do not want. Right click: only one"),
    'gui.dragon_packs.trash.desc2': ("Con Supr se tira lo que tengas bajo el ratón", "Delete throws away what is under the mouse"), 'gui.dragon_packs.trash.back': ("Clic con la mano vacía para recuperarlo", "Click with an empty hand to get it back"),
    'gui.dragon_packs.trash.back2': ("Desaparece cuando tiras otra cosa", "It is gone as soon as you throw away something else"),
    'gui.dragon_packs.in': ("Depositar todo", "Put everything in"), 'gui.dragon_packs.in.desc': ("Mete aquí todo lo que llevas; la barra rápida no se toca", "Puts in all that you carry; the hotbar is left alone"), 'gui.dragon_packs.in.desc2': ("Con Mayús, la barra rápida también", "With Shift, the hotbar as well"),
    'gui.dragon_packs.out': ("Recoger todo", "Take everything"), 'gui.dragon_packs.out.desc': ("Saca todo lo que quepa en tu inventario", "Takes out all that fits into your inventory"),
    'gui.dragon_packs.all': ("Ordenar todas las mochilas", "Tidy all packs"), 'gui.dragon_packs.all.desc': ("Junta en una sola mochila lo que tengas repartido entre varias, mete lo repetido del inventario y ordena todo; la barra rápida no se toca", "Brings together what is scattered over several packs, stores what the inventory has of the same and tidies everything; the hotbar is left alone"),
    'gui.dragon_packs.chests': ("Ordenar los cofres cercanos", "Tidy the chests around"), 'gui.dragon_packs.chests.desc': ("Reparte todo por categorías: cada cofre, lo suyo", "Shares everything out by kind: each chest gets its own"),
    'gui.dragon_packs.chests.desc2': ("Un cofre llamado «Comida», «Armas», «Minerales»… guarda justo eso", "A chest named \"Food\", \"Weapons\", \"Minerals\"... keeps just that"),
    'gui.dragon_packs.chests.desc3': ("Con cualquier otro nombre, no se toca", "With any other name it is left alone"),
    'message.dragon_packs.not_yours': ("No es tuyo: si lo quieres, cógelo a mano", "It is not yours: if you want it, take it by hand"),
    'message.dragon_packs.chests': ("Todo en orden: %s cofres", "All tidy: %s chests"), 'message.dragon_packs.chests.none': ("No hay cofres tuyos que ordenar por aquí", "There are no chests of yours to tidy around here"),
    'message.dragon_packs.tidy': ("Todo en orden: %s mochilas", "All tidy: %s packs"),
    'gui.dragon_packs.store.desc': ("Mete lo que ya hay dentro de la mochila; la barra rápida no se toca", "Puts in whatever the pack has already; the hotbar is left alone"),
    'gui.dragon_packs.turn_off': ("Funcionando: pulsa para pausar", "On: click to turn it off"), 'gui.dragon_packs.turn_on': ("En pausa: pulsa para reanudar", "Off: click to turn it on"), 'gui.dragon_packs.craft': ("Pulsa para fabricar", "Click to craft"),
    'message.dragon_packs.none': ("No llevas ninguna mochila a la espalda", "You wear no pack on your back"), 'message.dragon_packs.no_belt': ("La mochila necesita una cartuchera de pociones", "The pack needs a potion belt"),
    'message.dragon_packs.no_potion': ("No hay ninguna poción que te ayude ahora", "There is no potion that would help you now"), 'message.dragon_packs.drunk': ("Has bebido: %s", "You drank: %s"),
    'message.dragon_packs.rescued': ("El vacío te ha devuelto", "The void gave you back"),
    'jei.dragon_packs.pack': ("Tiene %s huecos y %s bolsillos para mejoras. Se lleva a la espalda, en su propio hueco de Curios, o se abre desde la mano.", "It has %s slots and %s pockets for upgrades. It is worn on the back, in a Curios slot of its own, or opened from the hand."),
    'jei.dragon_packs.satchel': ("Se fabrica. También aparece en aldeas, minas y mazmorras, con lo que dejó su dueño.", "It is crafted. It can also be found in villages, mineshafts and dungeons, with what its owner left behind."),
    'jei.dragon_packs.crafted': ("Se fabrica alrededor de la mochila anterior, que conserva lo que lleva dentro, sus mejoras y su nombre. Todas se hacen igual: en las esquinas, aquello de lo que está hecha; en los lados, la marca de su rango.", "It is crafted around the previous pack and keeps what is inside, its upgrades and its name. All of them are made alike: what the pack is made of in the corners, and the mark of its rank on the sides."),
    'jei.dragon_packs.dragon': ("Se fabrica alrededor de una mochila de explorador, que conserva lo que lleva dentro: en las esquinas, escamas de ese dragón; en los lados, hueso de dragón. A veces hay una en su guarida.", "It is crafted around an explorer's pack, which keeps what is inside: scales of that dragon in the corners, dragon bone on the sides. Sometimes there is one in its lair."),
    'jei.dragon_packs.mimic_pack': ("No se fabrica. Vive en las mazmorras, y a veces la suelta un mímico.", "It cannot be crafted. It lives in dungeons, and sometimes a mimic drops it."),
    'jei.dragon_packs.dwarven_pack': ("No se fabrica. Búscalo en minas abandonadas, bastiones y forjas.", "It cannot be crafted. Look for it in abandoned mineshafts, bastions and forges."),
    'jei.dragon_packs.herbalist_basket': ("No se fabrica. Búscalo en aldeas, en templos de la jungla y entre raíces.", "It cannot be crafted. Look for it in villages, jungle temples and among roots."),
    'jei.dragon_packs.quiver_pack': ("No se fabrica. La llevan los saqueadores, y a veces los flecheros de las aldeas.", "It cannot be crafted. Pillagers have it, and sometimes the fletchers of villages."),
    'jei.dragon_packs.alchemist_rack': ("No se fabrica. Búscala en iglús, mansiones y torres de magos.", "It cannot be crafted. Look for it in igloos, mansions and towers of mages."),
    'jei.dragon_packs.void_pack': ("No se fabrica. Búscala en las ciudades del End, en las ciudades antiguas y en las mazmorras del vacío.", "It cannot be crafted. Look for it in End cities, ancient cities and dungeons of the void."),
    'jei.dragon_packs.upgrade': ("Va en los bolsillos laterales de una mochila, una de cada clase. Solo hace efecto con la mochila puesta. Se hace envolviendo en cuero lo que hace el trabajo.", "It goes into the side pockets of a pack, one of each kind. It only works while the pack is worn. It is made by wrapping the thing that does the work in leather."),
}
GOALS = dict(root=(("Mochilas", "Hay sitio para todo"), ("Packs", "There is room for everything")), satchel=(("En marcha", "Consigue un zurrón de viajero"), ("On the Road", "Get a traveller's satchel")), explorer=(("Con mapa y farol", "Consigue una mochila de explorador"), ("With Map and Lantern", "Get an explorer's pack")),
             dragon=(("Piel de dragón", "Lleva tus cosas entre las escamas de un dragón"), ("Dragon Skin", "Carry your things between the scales of a dragon")), titan=(("El peso del mundo", "Consigue la mochila de los titanes"), ("The Weight of the World", "Get the pack of the titans")),
             upgrade=(("Bolsillos con truco", "Consigue una mejora para tu mochila"), ("Clever Pockets", "Get an upgrade for your pack")), soul=(("Ni muerto la suelto", "Consigue un amuleto de alma"), ("Over My Dead Body", "Get a soul charm")),
             special=(("Con carácter propio", "Encuentra una mochila que no se puede fabricar"), ("A Mind of Its Own", "Find a pack that cannot be crafted")), collection=(("Coleccionista de espaldas", "Consigue las seis mochilas que no se pueden fabricar"), ("Back Collector", "Get all six packs that cannot be crafted")))
