package dragonrelics;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/dragon_relics-local.toml */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.DoubleValue CHEST_CHANCE = BUILDER.comment("How often chests hold a relic: 1 is normal, 0 never, 2 twice as often").defineInRange("chestChance", 1.0, 0, 20);
    public static final ModConfigSpec.DoubleValue CREATURE_CHANCE = BUILDER.comment("The same for creatures and bosses").defineInRange("creatureChance", 1.0, 0, 20);
    public static final ModConfigSpec.DoubleValue COOLDOWN = BUILDER.comment("How long relics take to be ready again: 1 is normal, 0.5 half as long").defineInRange("cooldown", 1.0, 0.05, 10);
    public static final ModConfigSpec.DoubleValue UPGRADE_COST = BUILDER.comment("Dust that the relic altar asks for: 1 is normal").defineInRange("upgradeCost", 1.0, 0, 10);
    static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
