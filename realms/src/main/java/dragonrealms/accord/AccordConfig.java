package dragonrealms.accord;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/dragon_realms-accords.toml */
public final class AccordConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue LIVES = BUILDER.comment("Whether places deal with each other: caravans, envoys, friendships, quarrels").define("placesDealWithEachOther", true);
    public static final ModConfigSpec.BooleanValue WARS = BUILDER.comment("Whether two places that cannot stand each other may go to war for some days. Nothing is ever destroyed").define("wars", true);
    public static final ModConfigSpec.IntValue VISITS = BUILDER.comment("How many times a day people come up to a player on their own: to ask, to offer, to warn, to invite... 0 for never").defineInRange("visitsPerDay", 3, 0, 12);
    static final ModConfigSpec SPEC = BUILDER.build();

    private AccordConfig() {
    }
}
