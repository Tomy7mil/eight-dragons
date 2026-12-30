package dragonrealms.people;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/dragon_realms-people.toml */
public final class PeopleConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue VILLAGERS = BUILDER.comment("Whether the villagers of the game look like people. Only how they are drawn; children and trades stay as they are").define("villagersLookLikePeople", true);
    public static final ModConfigSpec.BooleanValue FEASTS = BUILDER.comment("Whether villages and cities have feasts now and then, with music and dance in the square").define("feasts", true);
    public static final ModConfigSpec.BooleanValue THIEVES = BUILDER.comment("Whether some of the people steal from others, and now and then from players").define("thieves", true);
    public static final ModConfigSpec.BooleanValue EVENTS = BUILDER.comment("Whether things happen now and then on the roads and in the villages: caravans, ambushes, wounded travellers, attacks by night, fires...").define("events", true);
    public static final ModConfigSpec.IntValue EVENT_MINUTES = BUILDER.comment("Minutes between two of them, more or less").defineInRange("eventMinutes", 18, 3, 600);
    public static final ModConfigSpec.BooleanValue CAMPS = BUILDER.comment("Whether bandits live in the camps of the woods").define("camps", true);
    static final ModConfigSpec SPEC = BUILDER.build();

    private PeopleConfig() {
    }
}
