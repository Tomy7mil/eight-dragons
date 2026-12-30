package dragonrealms.bond;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/dragon_realms-bonds.toml */
public final class BondConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.IntValue BAND = BUILDER.comment("How many companions may go with a player at first").defineInRange("companions", 2, 0, 8);
    public static final ModConfigSpec.BooleanValue MORTAL = BUILDER.comment("Whether companions who fall and are not helped in time die for good. Otherwise they wake up at home, badly hurt").define("companionsDieForGood", false);
    public static final ModConfigSpec.IntValue WOUNDS = BUILDER.comment("Minutes that a companion who has fallen needs to get well").defineInRange("minutesToHeal", 10, 0, 240);
    public static final ModConfigSpec.BooleanValue CHATTER = BUILDER.comment("Whether companions comment on what they see and talk with each other").define("companionsTalk", true);
    public static final ModConfigSpec.BooleanValue HANDS = BUILDER.comment("Whether companions put some earth under their feet to get out of a hole or over a gap, and empty a bucket when they fall. Only in the wild, and they always take it back").define("companionsUseBlocks", true);
    public static final ModConfigSpec.BooleanValue PINGS = BUILDER.comment("Whether companions point at ore, chests and dangers that they see").define("companionsPointAtThings", true);
    public static final ModConfigSpec.BooleanValue HEARS = BUILDER.comment("Whether people read the chat: wait here, follow me, have you got any food, thank you...").define("peopleReadTheChat", true);
    public static final ModConfigSpec.IntValue AGE = BUILDER.comment("Days of the game, of 20 minutes, that a child takes for each of its ages: baby, small, child and teenager").defineInRange("daysForEachAge", 2, 1, 60);
    public static final ModConfigSpec.IntValue WAITS = BUILDER.comment("Days of the game between the wish for a child and its birth").defineInRange("daysOfWaiting", 2, 1, 30);
    public static final ModConfigSpec.BooleanValue CHILDREN = BUILDER.comment("Whether couples can have children, or adopt them").define("children", true);
    public static final ModConfigSpec.BooleanValue HEIRS = BUILDER.comment("In a hardcore world: whether who dies may go on as a grown child").define("heirs", true);
    static final ModConfigSpec SPEC = BUILDER.build();

    private BondConfig() {
    }
}
