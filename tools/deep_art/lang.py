"""The words of the Echo, in English and in Spanish: python3 lang.py"""
import json, sys
from pathlib import Path
A = Path(__file__).resolve().parents[2] / 'deep/src/main/resources/assets/dragon_deep/lang'; ID = 'dragon_deep'
T = {}
def t(key, en, es): assert key not in T, key; T[key] = (en, es)
def block(n, en, es): t(f'block.{ID}.{n}', en, es)
def thing(n, en, es, about=None): t(f'item.{ID}.{n}', en, es); (t(f'item.{ID}.{n}.about', *about) if about else None)

t(f'itemGroup.{ID}', 'The Echo', 'El Eco'); t(f'dimension.{ID}.echo', 'The Echo', 'El Eco')
for n, en, es in (('lamp_gardens', 'The Sleepless Gardens', 'Jardines en Vela'), ('titan_ossuary', 'Ossuary of the Titans', 'Osario de los Titanes'), ('silent_sea', 'The Silent Sea', 'Mar Callado'), ('hanging_quarter', 'The Hanging Quarter', 'Barrios Colgantes'), ('crystal_desert', 'The Desert of Splinters', 'Desierto de las Astillas')): t(f'biome.{ID}.{n}', en, es)

for n, en, es in (('echo_stone', 'Echo Stone', 'Piedra del Eco'), ('polished_echo_stone', 'Polished Echo Stone', 'Piedra del Eco pulida'), ('echo_bricks', 'Echo Bricks', 'Ladrillos del Eco'), ('echo_brick_stairs', 'Echo Brick Stairs', 'Escaleras de ladrillos del Eco'), ('echo_brick_slab', 'Echo Brick Slab', 'Losa de ladrillos del Eco'),
        ('echo_brick_wall', 'Echo Brick Wall', 'Muro de ladrillos del Eco'), ('echo_tiles', 'Echo Tiles', 'Baldosas del Eco'), ('echo_tile_stairs', 'Echo Tile Stairs', 'Escaleras de baldosas del Eco'), ('echo_tile_slab', 'Echo Tile Slab', 'Losa de baldosas del Eco'), ('echo_pillar', 'Echo Pillar', 'Pilar del Eco'),
        ('chiseled_echo', 'Listening Stone', 'Piedra que escucha'), ('resonant_vein', 'Resonant Vein', 'Veta resonante'), ('echo_soil', 'Deep Soil', 'Tierra honda'), ('murmur_moss', 'Murmuring Moss', 'Musgo de murmullo'), ('titan_dust', 'Titan Dust', 'Polvo de titán'), ('titan_bone', 'Titan Bone', 'Hueso de titán'),
        ('singing_sand', 'Singing Sand', 'Arena cantora'), ('singing_crystal', 'Singing Crystal', 'Cristal cantor'), ('crystal_cluster', 'Crystal Spears', 'Espigas de cristal'), ('crystal_lamp', 'Crystal Lamp', 'Lámpara de cristal'), ('lamp_stem', 'Veilwood Stem', 'Tallo velado'), ('lamp_planks', 'Veilwood Planks', 'Tablones velados'),
        ('lamp_stairs', 'Veilwood Stairs', 'Escaleras veladas'), ('lamp_slab', 'Veilwood Slab', 'Losa velada'), ('lamp_fence', 'Veilwood Fence', 'Valla velada'), ('lamp_fence_gate', 'Veilwood Fence Gate', 'Puerta de valla velada'), ('lamp_door', 'Veilwood Door', 'Puerta velada'), ('lamp_trapdoor', 'Veilwood Trapdoor', 'Trampilla velada'),
        ('teal_cap', 'Mourning Cap', 'Sombrero de luto'), ('rose_cap', 'Livid Cap', 'Sombrero lívido'), ('amber_cap', 'Rust Cap', 'Sombrero de herrumbre'), ('sky_root', 'Dead Root', 'Raíz muerta'), ('hush_leaves', 'Weeping Hair', 'Melena callada'), ('star_crystal', 'Watching Stone', 'Piedra que mira'),
        ('ember_star', 'Window with a Light', 'Ventana con luz'), ('pale_lantern', 'Pale Lantern', 'Farol pálido'), ('lighthouse_lamp', 'Lamp of the Lighthouse', 'Lámpara del faro'), ('frozen_crystal', 'Crystal with Somebody in It', 'Cristal con alguien dentro'), ('light_vine', 'Hair of the Vault', 'Pelo de la bóveda'), ('hush_felt', 'Felt of Silence', 'Fieltro de silencio'), ('hush_carpet', 'Carpet of Silence', 'Alfombra de silencio'), ('murmur_grass', 'Murmuring Grass', 'Hierba de murmullo'), ('lamp_sprout', "Dead Man's Fingers", 'Dedos de muerto'),
        ('pale_reed', 'Pale Reed', 'Junco pálido'), ('hush_bloom', 'Shy Bloom', 'Flor tímida'), ('calm_bell', 'Bell of Calm', 'Campana de calma'), ('echo_shell', 'Shell of Echoes', 'Caracola de ecos'), ('echo_portal', 'Light of the Echo', 'Luz del Eco')): block(n, en, es)

thing('warden_heart', 'Heart of a Warden', 'Corazón de guardián', ('It still beats. Hold it to the frame of reinforced deepslate in the middle of an ancient city.', 'Todavía late. Acércalo al marco de pizarra profunda reforzada que hay en el centro de una ciudad antigua.'))
thing('return_chime', 'Chime of Return', 'Campanilla de vuelta', ('In the Echo, ring it for four seconds without being hit: it takes you back to the light you came through.', 'En el Eco, hazla sonar cuatro segundos sin que te golpeen y te lleva a la luz por la que entraste.'))
thing('resonant_shard', 'Resonant Shard', 'Esquirla resonante', ('Something in it is still sounding. Pure notes are made with it.', 'Algo dentro sigue sonando. Con ella se hacen notas puras.'))
thing('hush_silk', 'Silk of Silence', 'Seda de silencio', ('Skull moths leave it. Woven into felt, it swallows every step.', 'La dejan las polillas calavera. Tejida en fieltro, se traga los pasos.'))
thing('pure_note', 'Pure Note', 'Nota pura', ('The heart of a sound, without the noise. Bells and tuning forks need it.', 'Lo que queda de un sonido cuando le quitas el ruido. Hace falta para campanas y diapasones.'))
thing('tuning_fork', 'Tuning Fork', 'Diapasón', ('At a smithing table, with a pure note, it tunes any weapon or piece of armour. It keeps all that it had.', 'En una mesa de herrería, con una nota pura, afina cualquier arma o pieza de armadura. No pierde nada de lo que tenía.'))
thing('lamp_fruit', 'Candle Fruit', 'Fruto de vela', ('Sweet and warm. Those who live down there like it as well.', 'Dulce y calentito. A quienes viven ahí abajo también les gusta.'))

M = f'message.{ID}.'
t(M + 'portal.no_frame', 'The heart feels nothing here. It looks for a whole frame: the one in the middle of an ancient city.', 'El corazón no nota nada. Busca un marco entero: el del centro de una ciudad antigua.')
t(M + 'portal.open', 'This door is awake already.', 'Esta puerta ya está despierta.')
t(M + 'portal.blocked', 'Something is in the way of the frame: %s. Take it out and try again.', 'Algo estorba en el marco: %s. Quítalo y vuelve a probar.')
t(M + 'arrive', 'Where every sound comes to rest', 'Donde descansa todo lo que ha sonado')
t(f'command.{ID}.nothing', 'Not here, not now: there is no place for it', 'Aquí y ahora no: no hay sitio para eso')
t(M + 'first.dark', 'There is no light here but the one you bring. Hold a torch or a lantern, in either hand, or drink a potion of night vision. The light behind you leads home.', 'Aquí no hay más luz que la que traigas. Lleva una antorcha o un farol en la mano, en cualquiera de las dos, o bebe una poción de visión nocturna. La luz que tienes detrás lleva a casa.')
t(M + 'first.dark.none', 'There is no light here but the one you bring, and you have none. Go back through the light behind you and come again with torches, lanterns or a potion of night vision. A torch shines in either hand.', 'Aquí no hay más luz que la que traigas, y no llevas ninguna. Vuelve por la luz que tienes detrás y regresa con antorchas, faroles o una poción de visión nocturna. Una antorcha alumbra en cualquiera de las dos manos.')
t(M + 'first.dark.again', 'You have no light with you', 'No llevas ninguna luz')
t(M + 'first.rule', 'Down here noise wakes things, and silence protects. The string at the right of the screen shows how loud you are: running, jumping, digging and fighting make it tremble; crouching, moss and felt do not. When something is after you, the flame in your hand trembles.', 'Aquí el ruido despierta cosas y el silencio protege. La cuerda de la derecha enseña cuánto suenas: correr, saltar, picar y pelear la hacen temblar; agacharse, el musgo y el fieltro, no. Si algo te busca, la llama que llevas en la mano tiembla.')
t(M + 'first.umbral', 'This place is the Umbral. Under its bell no noise counts, and the light behind you is the way home. The map (M) remembers it.', 'Este sitio es el Umbral. Bajo su campana ningún ruido cuenta, y la luz que tienes detrás es el camino a casa. El mapa (M) lo recuerda.')
t(M + 'first.chime', 'You carry a Chime of Return: wherever you are down here, it brings you back to this light.', 'Llevas una Campanilla de vuelta: estés donde estés aquí abajo, te trae a esta luz.')
t(M + 'chime.nowhere', 'It does not ring: this is not the Echo.', 'No suena: esto no es el Eco.'); t(M + 'chime.broken', 'The blow has broken its note.', 'El golpe le ha cortado la nota.')
t(M + 'calm_bell', 'No noise counts within %s blocks of this bell.', 'Ningún ruido cuenta a menos de %s bloques de esta campana.')
t(M + 'voice', '"%s"', '«%s»'); t(M + 'voice.of', '%s: "%s"', '%s: «%s»'); t(M + 'still_one.comes', 'It has moved. Not a sound!', 'Se ha movido. ¡No hagas ruido!')
t(M + 'noise.warn', 'The Echo pricks up its ears...', 'El Eco aguza el oído...'); t(M + 'noise.heard', 'Something has heard you!', '¡Algo te ha oído!')
t(M + 'noise.explain', 'You are being loud. Stand still or crouch for a moment and it will be forgotten.', 'Estás haciendo mucho ruido. Quédate en el sitio o agáchate un momento y se olvidará.')
t(M + 'noise.still', 'A whole minute without a sound. The skull moths take you for part of the place, and something in you has healed.', 'Un minuto entero sin hacer ruido. Las polillas calavera te toman por parte del lugar, y algo en ti se ha curado.')
t(M + 'bed', 'You lie down and listen. Too many people have lain awake here before you.', 'Te tumbas y escuchas. Demasiada gente ha pasado aquí la noche en vela antes que tú.')
t(M + 'shells', 'Trapped echoes: %s of %s', 'Ecos atrapados: %s de %s')
for i, (en, es) in enumerate((('«...if you can hear this, there was somebody here. The way back is behind you. It always was.»', '«...si oyes esto, es que aquí hubo alguien. El camino de vuelta está detrás de ti. Siempre lo estuvo.»'),
        ('«Mum, there is a hole in the well that says my name.»', '«Mamá, en el pozo hay un agujero que dice mi nombre.»'),
        ('«Lower! LOWER, I said! ...Well, it was a very ugly bell anyway.»', '«¡Más despacio! ¡Más DESPACIO, he dicho! ...Bueno, la campana era muy fea.»'),
        ('«We built the frame to listen to the dead. Nobody thought that they would be listening too.»', '«Levantamos el marco para escuchar a los muertos. A nadie se le ocurrió que ellos también escucharían.»'),
        ('«Quiet, now. Take off your shoes. If it stops, do not look at it: breathe with it.»', '«Ahora, silencio. Quitaos los zapatos. Si se para, no lo miréis: respirad con él.»'),
        ('«...forty-one, forty-two, forty-three. I do not hide very well, but you count terribly.»', '«...cuarenta y uno, cuarenta y dos, cuarenta y tres. Yo me escondo mal, pero tú cuentas fatal.»'),
        ('«They are not monsters. They are doorkeepers whom nobody ever relieved.»', '«No son monstruos. Son porteros a los que nadie vino a relevar.»'),
        ('«If I have a daughter I will call her Elvira, like the lady of the mill.»', '«Si tengo una hija, la llamaré Elvira, como la del molino.»'),
        ('«Is this north?»', '«¿Esto es el norte?»'),
        ('«She does not hate noise. She is their mother: she counts her children by their steps, and there is always one missing.»', '«No odia el ruido. Es su madre: cuenta a sus hijos por los pasos, y siempre le falta uno.»'),
        ('«Do you hear it? No? Then it is working.»', '«¿Lo oyes? ¿No? Entonces es que funciona.»'))): t(f'shell.{ID}.{i}', en, es)


# ---- creatures
for n, en, es, een, ees in (('listener', 'Listener', 'Oyente', 'Listener Spawn Egg', 'Generar oyente'), ('bone_gnawer', 'Bone Gnawer', 'Roehuesos', 'Bone Gnawer Spawn Egg', 'Generar roehuesos'), ('chorister', 'Chorister', 'Corista', 'Chorister Spawn Egg', 'Generar corista'),
        ('still_one', 'The Still One', 'El Quieto', 'Still One Spawn Egg', 'Generar El Quieto'), ('bell_golem', 'Bell Golem', 'Gólem campanero', 'Bell Golem Spawn Egg', 'Generar gólem campanero'), ('crystal_urchin', 'The Splintered', 'Astillado', 'Splintered Spawn Egg', 'Generar astillado'), ('lamp_moth', 'Skull Moth', 'Polilla calavera', 'Skull Moth Spawn Egg', 'Generar polilla calavera'),
        ('sigh', 'Sigh', 'Suspiro', 'Sigh Spawn Egg', 'Generar suspiro'), ('bell_snail', 'Skull Snail', 'Caracol calavera', 'Skull Snail Spawn Egg', 'Generar caracol calavera'), ('lantern_stag', 'Candle Stag', 'Ciervo de velas', 'Candle Stag Spawn Egg', 'Generar ciervo de velas'), ('hondura', 'Hondura', 'Hondura', 'Hondura Spawn Egg', 'Generar Hondura')):
    t(f'entity.{ID}.{n}', en, es); t(f'item.{ID}.{n}_spawn_egg', een, ees)

# ---- places
for n, en, es in (('titan_skull', 'Skull of a Titan', 'Calavera de titán'), ('hanging_house', 'Hanging House', 'Casa colgante'), ('crystal_organ', 'Crystal Organ', 'Órgano de cristal'), ('silent_lighthouse', 'Silent Lighthouse', 'Faro callado'), ('cradle', 'Cradle of Hondura', 'Cuna de Hondura')): t(f'structure.{ID}.{n}', en, es)
block('organ_crystal', 'Organ Crystal', 'Cristal de órgano'); block('organ_core', 'Ear of the Organ', 'Oído del órgano')
thing('disc_echo', 'Music Disc', 'Disco de música'); t('jukebox_song.dragon_deep.echo', 'What Is Left of a Song', 'Lo que queda de una canción')

# ---- what is said on the way
t(M + 'organ.listen', 'Tune %s of %s. Listen.', 'Melodía %s de %s. Escucha.'); t(M + 'organ.turn', 'Now you.', 'Ahora tú.'); t(M + 'organ.wrong', 'That was not it. It plays the tune once more.', 'Esa no era. Te la toca otra vez.')
t(M + 'organ.right', 'That was it! Now tune %s of %s.', '¡Esa era! Ahora, la melodía %s de %s.'); t(M + 'organ.won', 'The organ opens and gives back what it had kept.', 'El órgano se abre y devuelve lo que guardaba.'); t(M + 'organ.sung', 'It has nothing more to give, but it still likes to play.', 'Ya no le queda nada que dar, pero le sigue gustando tocar.')
t(M + 'snail.hidden', 'It has gone into its skull. Wait, and it will come out.', 'Se ha metido en su calavera. Espera y saldrá.'); t(M + 'snail.bare', 'It has no slime left for today.', 'Hoy ya no le queda baba.')
t(M + 'stag.friend', 'The stag lowers its head: it goes with you now. Get on with your hand; crouch and touch it to make it wait or follow.', 'El ciervo baja la cabeza: ahora va contigo. Súbete con la mano; agachado y con la mano, le pides que espere o que te siga.')
t(M + 'stag.wild', 'It does not trust you yet. Offer it candle fruit, without noise.', 'Aún no se fía de ti. Ofrécele fruto de vela, sin hacer ruido.'); t(M + 'stag.waits', 'It waits here.', 'Se queda esperando.'); t(M + 'stag.follows', 'It follows you.', 'Te sigue.')
t(M + 'hondura.wakes', 'She has heard you', 'Te ha oído'); t(M + 'hondura.hush', 'She holds her breath. Do not make a sound!', 'Contiene la respiración. ¡Que no te oiga!'); t(M + 'hondura.heard', 'She has heard you!', '¡Te ha oído!'); t(M + 'hondura.lost', 'She has lost you: now!', 'Te ha perdido: ¡ahora!')
t(M + 'hondura.phase2', 'Hondura calls her children.', 'Hondura llama a sus hijos.'); t(M + 'hondura.phase3', 'The great bell answers her.', 'La gran campana le contesta.')
t(M + 'hondura.kept', 'Where Hondura slept lies a shell.', 'Donde dormía Hondura ha quedado una caracola.'); t(M + 'hondura.called', 'The heart begins to beat beside the shell...', 'El corazón se pone a latir junto a la caracola...'); t(M + 'hondura.room', 'There is no room for her here.', 'Aquí no cabe.')
for i, (en, es) in enumerate((('«Anselmo! You have left the door of the mill open again!»', '«¡Anselmo! ¡Te has vuelto a dejar abierta la puerta del molino!»'),
        ('«...No, leave it. Do not run. You are always running, as if the hour could go away without you.»', '«...No, déjala. No corras. Siempre vas corriendo, como si la hora pudiera irse sin ti.»'),
        ('(Somebody laughs. A clock goes on ticking.)', '(Alguien se ríe. Un reloj sigue con su tictac.)'),
        ('«Tomorrow you do not wind a single clock. Tomorrow we are going to the river.»', '«Mañana no le das cuerda a ningún reloj. Mañana nos vamos al río.»'),
        ('«What time is it? Nine minutes past four, already?»', '«¿Qué hora es? ¿Las cuatro y nueve, ya?»'),
        ('«Look, look at the light that comes in.»', '«Mira, mira qué luz entra.»'))): t(f'shell.{ID}.kept.{i}', en, es)

# ---- tuned gear
t(f'tooltip.{ID}.tuned', '%s Tuned', '%s Afinado'); t(f'tooltip.{ID}.tuned.weapon', 'Every fourth blow rings: %s%% more, through armour', 'Uno de cada cuatro golpes resuena: un %s %% más, y atraviesa la armadura'); t(f'tooltip.{ID}.tuned.armor', '%s%% less noise. A whole suit softens terrible blows', 'Un %s %% menos de ruido. El conjunto entero amortigua los golpes terribles')
t(f'tooltip.{ID}.tuned.focus', 'Spells %s%% stronger', 'Hechizos un %s %% más fuertes')

# ---- spells
t('spell.dragon_grimoires.deep_cry', 'Cry of the Deep', 'Grito hondo'); t('spell.dragon_grimoires.deep_cry.desc', 'The scream of a warden: straight ahead, through walls and armour.', 'El grito de un warden: en línea recta, a través de paredes y armaduras.')
t('spell.dragon_grimoires.silence', 'Silence', 'Silencio'); t('spell.dragon_grimoires.silence.desc', 'A bubble in which nothing is heard: nobody finds those inside, until one of them strikes.', 'Una burbuja en la que nada suena: nadie encuentra a quienes están dentro, hasta que alguien golpea.')

# ---- for whoever runs the world
C = f'command.{ID}.'
t(C + 'noise', 'Noise: %s of 100. It carries %s blocks.', 'Ruido: %s de 100. Se oye a %s bloques.'); t(C + 'place', 'Built: %s', 'Construido: %s'); t(C + 'none', 'There is none near here.', 'No hay ninguno por aquí.'); t(C + 'gone', 'Through the door.', 'Al otro lado.'); t(C + 'waking', 'It wakes.', 'Despierta.')
for n, en, es, a, b in (('root', 'The Echo', 'El Eco', 'Go through the door below', 'Cruza la puerta de abajo'), ('voices', 'All Ears', 'Oídos para todo', 'Listen to the ten shells of the Echo', 'Escucha las diez caracolas del Eco'), ('hondura', 'Lullaby of the Deep', 'Nana de lo hondo', 'Put Hondura back to sleep', 'Devuelve el sueño a Hondura'), ('organ', 'By Ear', 'De oído', 'Play its three tunes back to a crystal organ', 'Repítele sus tres melodías a un órgano de cristal')): t(f'advancement.{ID}.{n}', en, es); t(f'advancement.{ID}.{n}.desc', a, b)
t(f'advancement.{ID}.tuned', 'In Tune', 'Afinar'); t(f'advancement.{ID}.tuned.desc', 'Put a pure note into your gear', 'Mete una nota pura en algo de lo que llevas')

import importlib.util
spec = importlib.util.spec_from_file_location('deep_sounds', Path(__file__).with_name('sounds.py')); deep_sounds = importlib.util.module_from_spec(spec); spec.loader.exec_module(deep_sounds)
for k, (en, es) in deep_sounds.texts().items(): t(k, en, es)
sys.path.insert(0, str(Path(__file__).resolve().parent)); import fear
for k, (en, es) in fear.texts().items(): t(k, en, es)


def main():
    A.mkdir(parents=True, exist_ok=True)
    for n, k in (('en_us', 0), ('es_es', 1), ('es_mx', 1)): (A / f'{n}.json').write_text(json.dumps({a: b[k] for a, b in T.items()}, ensure_ascii=False, indent=1) + '\n')
    print(len(T), 'texts')


if __name__ == '__main__': main()
