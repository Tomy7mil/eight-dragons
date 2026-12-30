package dragonbeasts;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/dragon_beasts-local.toml */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue TRICKS = BUILDER.comment("Whether creatures have special moves of their own").define("tricks", true);
    public static final ModConfigSpec.DoubleValue STRENGTH = BUILDER.comment("How hard these moves strike: 1 is normal").defineInRange("trickStrength", 1.0, 0, 3);
    public static final ModConfigSpec.DoubleValue OFTEN = BUILDER.comment("How often they come: 1 is normal, 2 twice as often").defineInRange("trickFrequency", 1.0, 0.1, 4);
    public static final ModConfigSpec.IntValue FIRST = BUILDER.comment("Creatures below this level do nothing special").defineInRange("tricksFromLevel", 5, 0, 100);
    public static final ModConfigSpec.BooleanValue VOICES = BUILDER.comment("Whether the voice of a creature follows its level, and whether creatures answer each other and growl when they see somebody").define("livelyVoices", true);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
