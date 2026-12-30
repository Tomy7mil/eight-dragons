package dragondeep;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/dragon_deep-local.toml */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.DoubleValue NOISE = BUILDER.comment("How much noise everything makes in the Echo: 0 none at all, 1 as it was meant").defineInRange("noise", 1.0, 0, 3);
    public static final ModConfigSpec.IntValue REST = BUILDER.comment("Seconds without listeners after they have come").defineInRange("listenersRest", 200, 30, 3600);
    public static final ModConfigSpec.BooleanValue FIGURES = BUILDER.comment("Whether somebody stands at the border of the fog now and then").define("figures", true);
    public static final ModConfigSpec.DoubleValue EERIENESS = BUILDER.comment("How much one hears in the Echo that is not there: 0 only the air of each land, 1 as it was meant, 2 for those who sleep well").defineInRange("eerieness", 1.0, 0, 2);
    public static final ModConfigSpec.BooleanValue FRIGHTS = BUILDER.comment("Whether, once in a long while, everything falls silent and something happens right beside one").define("frights", true);
    public static final ModConfigSpec.BooleanValue SIGHTS = BUILDER.comment("Whether the dark of the Echo shows things now and then: eyes, tracks, somebody behind a trunk, a light that fails. None of it can hurt").define("sights", true);
    static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
