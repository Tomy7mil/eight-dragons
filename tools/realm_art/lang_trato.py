"""Texts of the window in which one speaks with somebody, and of the counter: the groups, why something cannot be, buying and selling. What people say themselves is in the other parts."""
ID = 'dragon_realms'
TEXTS = {}


def t(prefix, *rows):
    for k, en, es in rows: TEXTS[f'{prefix}.{ID}.{k}'] = (en, es)


# the groups: one word each, the same everywhere
t('talk', ('topic.talk', 'Talk', 'Hablar'), ('topic.trade', 'Trade', 'Comerciar'), ('topic.orders', 'Orders', 'Órdenes'), ('topic.temple', 'Temple', 'Templo'), ('topic.help', 'Errands', 'Encargos'), ('topic.give', 'Give', 'Regalar'), ('topic.us', 'You and me', 'Tú y yo'),
  ('topic.learn', 'Learn', 'Aprender'), ('topic.more', 'More', 'Más'))
# why there is nothing in one of them
t('talk', ('none.talk', 'Does not feel like talking', 'No tiene ganas de hablar'), ('none.work', 'Neither buys nor sells', 'Ni compra ni vende'), ('none.help', 'Needs nothing from you now', 'Ahora no necesita nada de ti'), ('none.give', 'Takes no presents', 'No acepta regalos'),
  ('none.us', 'You hardly know each other', 'Apenas os conocéis'), ('none.learn', 'Has nothing to teach you', 'No tiene nada que enseñarte'), ('none.more', 'There is nothing else', 'No hay nada más'),
  ('busy.asleep', '%s is asleep', '%s está durmiendo'), ('busy.you', 'Not in the middle of a fight', 'En plena pelea, no'), ('busy.foe', '%s wants nothing to do with you', '%s no quiere saber nada de ti'),
  ('level', 'Lv. %s', 'Nv. %s'), ('mood.good', 'in a good mood', 'de buen humor'), ('mood.bad', 'in a bad mood', 'de mal humor'), ('mood.grudge', 'bears you a grudge', 'te guarda rencor'),
  ('keys', 'Numbers: choose  ·  Arrows: groups  ·  Esc: leave', 'Números: elegir  ·  Flechas: grupos  ·  Esc: salir'), ('keys.ask', 'Numbers: choose  ·  Esc: leave', 'Números: elegir  ·  Esc: salir'),
  ('chat.threat.sure', 'Threaten %s for the purse? Whoever sees it calls the guards.', '¿Amenazar a %s para que te dé la bolsa? Quien lo vea avisará a la guardia.'), ('chat.threat.do', 'Threaten them', 'Amenazar'), ('chat.threat.not', 'Better not', 'Mejor no'),
  ('leave.sure', 'Leave your faith? You lose your rank and all that you have earned, and for three days no temple takes you in.', '¿Dejar tu fe? Pierdes el rango y todo lo ganado, y en tres días no te acogerá ningún templo.'), ('leave.yes', 'Leave it', 'Dejarla'), ('leave.no', 'Stay', 'Quedarme'),
  ('dropped.0', 'As you like.', 'Como quieras.'), ('dropped.1', 'Another day, then.', 'Otro día, entonces.'), ('dropped.2', 'All right. What was it?', 'Está bien. ¿Qué querías?'),
  ('trade.works', 'Sell for the works', 'Vender para las obras'), ('trade.night', 'no questions asked', 'sin preguntas'), ('bed.later', 'after dark', 'cuando anochezca'), ('tomorrow', 'not again today', 'hoy ya no'), ('haggle.won', 'you pay less today', 'hoy pagas menos'))
t('bond', ('pack.hint', 'what they carry', 'lo que lleva'), ('expedition', 'Expedition', 'Expedición'), ('expedition.hint', 'Sent away to bring what you ask for, and back after a while', 'Se va a por lo que le pidas y vuelve al cabo de un rato'),
  ('gift.none', 'You have nothing on your belt', 'No llevas nada en la barra'), ('gift.full', 'enough for today', 'por hoy ya basta'), ('gift.sure', 'Give away %s? There is no way back.', '¿Regalar %s? No hay vuelta atrás.'), ('gift.yes', 'Yes, it is for you', 'Sí, es para ti'),
  ('gift.no', 'I will keep it', 'Mejor me lo quedo'), ('love.flower.done', 'you gave one today', 'hoy ya le diste una'), ('child.hug', 'A hug', 'Un abrazo'), ('child.toy', 'to play with', 'para jugar'), ('child.none.give', 'You have neither sweets nor toys on your belt', 'No llevas dulces ni juguetes en la barra'),
  ('child.none.learn', 'Still too small for lessons', 'Aún no tiene edad de aprender'), ('child.none.grown', 'That is for grown-ups', 'Eso es cosa de mayores'))
t('dream', ('menu', 'Their dream', 'Su sueño'), ('where', 'You can help: Errands › Their dream', 'Puedes echarle una mano: Encargos › Su sueño'))
t('friend', ('none.talk', 'Nothing to say now', 'Ahora no hay nada que decir'), ('none.work', 'Not now', 'Ahora no'), ('none.help', 'Nothing to do now', 'Ahora no hay nada que hacer'), ('none.give', 'You have nothing on your belt', 'No llevas nada en la barra'), ('none.us', 'Not now', 'Ahora no'),
  ('none.learn', 'Not now', 'Ahora no'), ('none.more', 'There is nothing else', 'No hay nada más'), ('none.sits', 'Not while you sit together', 'Ahora que estáis a la mesa, no'))

# ---- the counter
t('shop', ('buy', 'Buy', 'Comprar'), ('sell', 'Sell', 'Vender'), ('undo', 'Get back', 'Recuperar'), ('lot', 'Lot of %s', 'Lote de %s'), ('full', 'You have no room for it', 'No te cabe'), ('nothing', 'You carry nothing that they want', 'No llevas nada que le interese'),
  ('unwanted', 'Does not want', 'No le interesa'), ('empty', 'You carry nothing to sell', 'No llevas nada que vender'), ('deed.buy', 'Buy', 'Comprar'), ('deed.one', 'Sell 1', 'Vender 1'), ('deed.pile', 'Sell %s', 'Vender %s'), ('deed.all', 'Sell all (%s)', 'Vender todo (%s)'),
  ('deed.sure', 'Yes, sell it', 'Sí, venderlo'), ('deed.no', 'No, I will keep it', 'No, me lo quedo'), ('deed.undo', 'Get it back', 'Recuperarlo'), ('sure.one', 'This is not just anything. Do you really want to sell it?', 'Esto no es algo cualquiera. ¿Seguro que quieres venderlo?'), ('sure', 'This is not just anything. Do you really want to sell %s?', 'Esto no es algo cualquiera. ¿Seguro que quieres vender %s?'),
  ('each', '%s emeralds each', '%s esmeraldas cada uno'), ('many', '%s for one emerald', '%s por una esmeralda'), ('only', 'Can only pay for %s today', 'Hoy solo puede pagar %s'), ('purse', 'Can still spend %s today', 'Hoy le quedan %s esmeraldas'),
  ('change', 'Change due to you: %s', 'Cambio pendiente: %s'), ('undo.why', 'You get it back for what you were paid, until tomorrow.', 'Te lo devuelve por lo que te pagó, hasta mañana.'), ('why.rest', 'It is worth more, but this is all that is left today', 'Vale más, pero es todo lo que le queda hoy'), ('why.broke', 'Has not enough money left today', 'Hoy no le llega el dinero'),
  ('why.keepsake', 'It is a keepsake: not for sale', 'Es un recuerdo: no se vende'), ('why.nobody', 'Nobody would know what to do with it', 'Nadie sabría qué hacer con esto'), ('why.full', 'There is something inside: empty it first', 'Tiene algo dentro: vacíalo antes'),
  ('why.priceless', 'Nobody could pay what it is worth', 'No hay quien pague lo que vale'),
  ('who.smith', 'They buy this at the smithy', 'Esto lo compran en la herrería'), ('who.miner', 'Miners buy this', 'Esto lo compran en la mina'), ('who.cook', 'They buy this at the tavern', 'Esto lo compran en la taberna'), ('who.farmer', 'Those of the fields buy this', 'Esto lo compran en el campo'),
  ('who.mage', 'Those of magic buy this', 'Esto interesa a quien hace magia'), ('who.hunter', 'Those who hunt buy this', 'Esto lo compra quien caza'), ('who.tamer', 'Those who raise beasts buy this', 'Esto lo compra quien cría animales'), ('who.priest', 'They buy this at the temple', 'Esto lo compran en el templo'),
  ('who.lord', 'Whoever rules buys this, for the works', 'Esto lo compra quien gobierna, para las obras'), ('who.merchant', 'They buy this at the market', 'Esto lo compran en el mercado'))
