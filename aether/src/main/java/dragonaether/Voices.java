package dragonaether;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * The voices of the Aether. Every sound that a creature of the Nether can make has one here, under the name of its twin and for the same occasion: entity.piglin.jealous is entity.cowling.jealous. So nobody has to
 * say who sounds like what: whoever is about to say something as its twin would asks {@link #of}. What they sound like is written in tools/aether_art/noises.py, which also looks whether a name is missing here.
 */
public final class Voices {
    private static final Map<String, String> TWINS = Map.ofEntries(Map.entry("piglin", "cowling"), Map.entry("piglin_brute", "cowling_brute"), Map.entry("zombified_piglin", "zombified_cowling"), Map.entry("hoglin", "aurochs"), Map.entry("zoglin", "zombified_aurochs"), Map.entry("blaze", "ice_blaze"),
            Map.entry("ghast", "skyray"), Map.entry("wither_skeleton", "hoar_skeleton"), Map.entry("magma_cube", "ice_slime"), Map.entry("strider", "snowstrider"), Map.entry("wither", "solstice"));
    /** those that have no name of their own in {@link Content} */
    private static final String[] MORE = {
            "entity.cowling.jealous", "entity.cowling.retreat", "entity.cowling.step", "entity.cowling.converted_to_zombified",
            "entity.cowling_brute.ambient", "entity.cowling_brute.angry", "entity.cowling_brute.hurt", "entity.cowling_brute.death", "entity.cowling_brute.step", "entity.cowling_brute.converted_to_zombified",
            "entity.zombified_cowling.ambient", "entity.zombified_cowling.angry", "entity.zombified_cowling.hurt", "entity.zombified_cowling.death",
            "entity.aurochs.attack", "entity.aurochs.retreat", "entity.aurochs.step", "entity.aurochs.converted_to_zombified",
            "entity.zombified_aurochs.ambient", "entity.zombified_aurochs.angry", "entity.zombified_aurochs.attack", "entity.zombified_aurochs.hurt", "entity.zombified_aurochs.death", "entity.zombified_aurochs.step",
            "entity.ice_blaze.burn",
            "entity.hoar_skeleton.step",
            "entity.skyray.shoot", "entity.skyray.scream",
            "entity.ice_slime.hurt_small", "entity.ice_slime.death", "entity.ice_slime.death_small", "entity.ice_slime.squish", "entity.ice_slime.squish_small",
            "entity.snowstrider.retreat", "entity.snowstrider.death", "entity.snowstrider.eat", "entity.snowstrider.step", "entity.snowstrider.step_lava",
            "entity.solstice.ambient", "entity.solstice.shoot", "entity.solstice.spawn", "entity.solstice.break_block",
            "block.daystar.activate", "block.daystar.deactivate", "block.daystar.power_select",
            "block.aether_anchor.charge", "block.aether_anchor.deplete", "block.aether_anchor.set_spawn", "block.aether_anchor.ambient",
            "item.bucket.fill_liquid_aether", "item.bucket.empty_liquid_aether",
            "ambience.aether_wastes.loop", "ambience.aether_wastes.additions", "ambience.aether_wastes.mood", "ambience.dawn_forest.loop", "ambience.dawn_forest.additions", "ambience.dawn_forest.mood", "ambience.dusk_forest.loop", "ambience.dusk_forest.additions", "ambience.dusk_forest.mood", "ambience.anima_valley.loop", "ambience.anima_valley.additions", "ambience.anima_valley.mood", "ambience.ice_deltas.loop", "ambience.ice_deltas.additions", "ambience.ice_deltas.mood",
            "music.aether_wastes", "music.dawn_forest", "music.anima_valley", "music.ice_deltas"
    };
    private static final Map<SoundEvent, SoundEvent> KNOWN = new IdentityHashMap<>();

    static {
        for (String name : MORE) Content.sound(name);
    }

    private Voices() {
    }

    static void init() {
    }

    /** What a creature of the Aether says where its twin would say this; or the same, if that is not the sound of a twin. Neither loudness nor height have to be changed: they are right as they are. */
    public static synchronized SoundEvent of(SoundEvent said) {
        return KNOWN.computeIfAbsent(said, s -> {
            Identifier id = s.location();
            String[] parts = id.getPath().split("\\.", 3);
            if (!id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) || parts.length < 3 || !parts[0].equals("entity") || !TWINS.containsKey(parts[1])) return s;
            return BuiltInRegistries.SOUND_EVENT.getOptional(DragonAether.id("entity." + TWINS.get(parts[1]) + "." + parts[2])).orElse(s);
        });
    }

    /** A sound of ours by its name. */
    public static SoundEvent named(String name) {
        return BuiltInRegistries.SOUND_EVENT.get(DragonAether.id(name)).map(Holder::value).orElseThrow(() -> new IllegalArgumentException(name));
    }
}
