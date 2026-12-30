package dragonpacks;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/dragon_packs-local.toml */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.DoubleValue CHEST_CHANCE = BUILDER.comment("How often chests hold packs and upgrades: 1 is normal, 0 never, 2 twice as often").defineInRange("chestChance", 1.0, 0, 20);
    public static final ModConfigSpec.DoubleValue MAGNET_RANGE = BUILDER.comment("Blocks from which the magnet pulls drops").defineInRange("magnetRange", 6.0, 1, 24);
    public static final ModConfigSpec.IntValue VOID_RESCUE = BUILDER.comment("Seconds until the void pack can pull its owner out of the void again").defineInRange("voidRescueSeconds", 600, 0, 86400);
    public static final ModConfigSpec.BooleanValue TRASH = BUILDER.comment("A bin at the right of every inventory; the last thing in it can be taken out again").define("bin", true);
    public static final ModConfigSpec.BooleanValue CHEST_BUTTONS = BUILDER.comment("Buttons to tidy up in chests, barrels and shulker boxes").define("chestButtons", true);
    public static final ModConfigSpec.IntValue CHEST_RANGE = BUILDER.comment("Blocks around the player in which chests are tidied together").defineInRange("chestRange", 8, 2, 24);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
