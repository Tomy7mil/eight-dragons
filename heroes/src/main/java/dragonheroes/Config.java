package dragonheroes;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/dragon_heroes-local.toml */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.DoubleValue RUNES = BUILDER.comment("Runes that creatures and work give: 1 is normal").defineInRange("runes", 1.0, 0, 100);
    public static final ModConfigSpec.BooleanValue LOSE_RUNES = BUILDER.comment("Whether runes stay where one dies, to be picked up again").define("loseRunesOnDeath", true);
    public static final ModConfigSpec.BooleanValue PARTY = BUILDER.comment("On the screen: the health of the other players").define("showCompanions", true);
    public static final ModConfigSpec.BooleanValue COUNTER = BUILDER.comment("On the screen: the runes one has").define("showRunes", true);
    public static final ModConfigSpec.BooleanValue PANEL = BUILDER.comment("The character next to the inventory").define("showPanel", true);
    public static final ModConfigSpec.BooleanValue TOMB = BUILDER.comment("Whether what one has goes into a grave when one dies, instead of lying around").define("tombstone", true);
    public static final ModConfigSpec.BooleanValue TOMB_OWN = BUILDER.comment("Whether only its owner can open a grave").define("tombstoneOnlyForOwner", true);
    public static final ModConfigSpec.BooleanValue GIANTS = BUILDER.comment("Whether bosses and other enormous things harden when they lose health too fast: the stronger the hero, the more it is felt").define("giantsHarden", true);
    public static final ModConfigSpec.BooleanValue STRIKES = BUILDER.comment("Whether every blow of a boss takes at least a small share of one's life, however strong one is").define("bossesAreFelt", true);
    public static final ModConfigSpec.BooleanValue MIGHTIER = BUILDER.comment("Whether the wither, the ender dragon, great beasts and grown wild dragons stand longer and strike harder").define("bossesAreMightier", true);
    public static final ModConfigSpec.BooleanValue LEVELS = BUILDER.comment("Whether common monsters have a level, about that of the heroes who are near").define("monstersHaveLevels", true);
    public static final ModConfigSpec.DoubleValue SHARE = BUILDER.comment("How many of them have one: 0.5 is every other. The rest are as they always were, without level nor rim").defineInRange("monstersWithLevel", 0.5, 0, 1);
    public static final ModConfigSpec.DoubleValue STRENGTH = BUILDER.comment("How much harder each level makes them: 1 is normal, 0 only shows it").defineInRange("monsterLevelStrength", 1.0, 0, 4);
    public static final ModConfigSpec.EnumValue<Rim> RIMS = BUILDER.comment("On the screen: the coloured rim that tells the level of a monster. ALWAYS for all that one sees, AIMED only for the one that one looks at, NEVER").defineEnum("monsterRims", Rim.ALWAYS);
    public static final ModConfigSpec.IntValue TALE = BUILDER.comment("On the screen: the mission of the story. 0 always, 1 when it changes, 2 never").defineInRange("storyOnScreen", 1, 0, 2);
    public static final ModConfigSpec.BooleanValue QUIET = BUILDER.comment("A quiet screen: one notice at a time, and only what matters at that moment. Everything shows while the key of the list of players is held").define("quietScreen", true);
    public static final ModConfigSpec SPEC = BUILDER.build();

    public enum Rim {
        ALWAYS, AIMED, NEVER
    }

    private Config() {
    }
}
