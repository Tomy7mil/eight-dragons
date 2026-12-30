package olympus;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.List;

/** Sounds of the game that have no constant of their own, and those of the gods of the North, which are made by tools/olympus_art/north_sounds.py. */
@EventBusSubscriber(modid = Olympus.ID)
public final class Sounds {
    private static final List<SoundEvent> OWN = new ArrayList<>();

    public static final SoundEvent HISS = of("entity.cat.hiss"), STONE_BREAK = of("block.deepslate.break"), STONE_PLACE = of("block.stone.place"), SLIME = of("block.slime_block.break"), GLASS = of("block.glass.break"),
            LYRE = of("block.note_block.harp"), BELL = of("block.bell.use"), HOWL = of("entity.wolf.growl"), WHINE = of("entity.wolf.whine"), COPPER = of("block.copper.break"), POT = of("block.decorated_pot.shatter"), CLOTH = of("block.wool.place"), ANVIL = of("block.anvil.place");

    public static final SoundEvent GARM_HOWL = own("garm.howl"), GARM_GROWL = own("garm.growl"), CHAIN = own("garm.chain"), CHAIN_BREAK = own("garm.chain_break"),
            LOKI_LAUGH = own("loki.laugh"), LOKI_CRY = own("loki.cry"), SNAP = own("loki.snap"), BUZZ = own("loki.buzz"),
            THOR_LAUGH = own("thor.laugh"), THOR_SHOUT = own("thor.shout"), HAMMER = own("thor.hammer"), HAMMER_THROW = own("thor.throw"), GOATS = own("thor.goats"),
            HORN = own("odin.horn"), RAVEN = own("odin.raven"), RUNE = own("odin.rune"), SPEAR_RING = own("odin.spear"), SPEAR_THROW = own("odin.throw"),
            // the instruments of their music
            FIDDLE = own("north.fiddle"), LUR = own("north.lur"), DRUM = own("north.drum"), NORTH_LYRE = own("north.lyre");

    private Sounds() {
    }

    private static SoundEvent of(String name) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(name));
    }

    private static SoundEvent own(String name) {
        SoundEvent sound = SoundEvent.createVariableRangeEvent(Olympus.id(name));
        OWN.add(sound);
        return sound;
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.SOUND_EVENT, helper -> OWN.forEach(sound -> helper.register(sound.location(), sound)));
    }
}
