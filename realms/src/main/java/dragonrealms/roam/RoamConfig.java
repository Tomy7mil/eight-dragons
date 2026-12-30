package dragonrealms.roam;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/dragon_realms-roam.toml */
public final class RoamConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ON = BUILDER.comment("Whether people go out into the world: expeditions of the places, and adventurers who belong nowhere").define("travellers", true);
    public static final ModConfigSpec.IntValue PARTIES = BUILDER.comment("How many parties there are around each player, more or less (within some 300 blocks). 0 leaves only those that the places send to each other").defineInRange("partiesNearPlayers", 4, 0, 10);
    public static final ModConfigSpec.IntValue BODIES = BUILDER.comment("How many people of these parties can be seen at the same time around all players together").defineInRange("mostPeople", 14, 2, 60);
    public static final ModConfigSpec.IntValue ROVERS = BUILDER.comment("How many adventurers without a home the world remembers. They are always the same ones, until they die").defineInRange("adventurers", 24, 0, 120);
    public static final ModConfigSpec.BooleanValue PLACES = BUILDER.comment("Whether people of the villages and cities leave home on expeditions; their houses are empty meanwhile").define("expeditionsFromPlaces", true);
    public static final ModConfigSpec.IntValue OUTLAWS = BUILDER.comment("How many of every 100 bands of adventurers live from robbing others. They always cry out first, and are never much stronger than the player").defineInRange("robbersPercent", 14, 0, 100);
    public static final ModConfigSpec.BooleanValue HOSTILE = BUILDER.comment("Whether people met on the road may attack a player at all: robbers, enemies, and those who have been wronged. They always warn before").define("hostileStrangers", true);
    public static final ModConfigSpec.BooleanValue TOUCH = BUILDER.comment("Whether they fell trees, dig for ore and put up camps. Never near anything that a player has built or placed, nor in villages and ruins. The game rule for mobs that change the world counts too").define("changeTheWorld", true);

    static final ModConfigSpec SPEC = BUILDER.build();

    private RoamConfig() {
    }
}
