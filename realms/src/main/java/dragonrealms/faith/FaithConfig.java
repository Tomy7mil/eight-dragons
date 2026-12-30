package dragonrealms.faith;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/dragon_realms-faith.toml */
public final class FaithConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue CRUSADES = BUILDER.comment("Whether a band of one faith attacks a place of the other one now and then, when players are near").define("crusades", true);
    public static final ModConfigSpec.IntValue CRUSADE_DAYS = BUILDER.comment("How many days go by between them, more or less").defineInRange("crusadeEveryDays", 6, 1, 1000);
    public static final ModConfigSpec.BooleanValue SERVICES = BUILDER.comment("Whether there is mass at sunset and black mass at midnight").define("services", true);
    static final ModConfigSpec SPEC = BUILDER.build();

    private FaithConfig() {
    }
}
