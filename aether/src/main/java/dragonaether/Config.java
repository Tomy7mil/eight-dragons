package dragonaether;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/dragon_aether-local.toml */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue STRAYS = BUILDER.comment("Now and then a zombified cowling comes out of a portal of snow in the Overworld, as those of the Nether do").define("zombifiedCowlingsFromPortals", true);
    static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
