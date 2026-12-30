package dragonrealms.roam.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/dragon_realms-view.toml: what each player wants to see of an outing. The wheel of the key Y changes it too. */
public final class View {
    public enum Size {
        /** everything */
        FULL,
        /** what they are at, and what there is to do */
        SMALL, OFF
    }

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.EnumValue<Size> PANEL = BUILDER.comment("The panel of an outing with travellers: FULL, SMALL or OFF").defineEnum("outingPanel", Size.FULL);
    public static final ModConfigSpec.BooleanValue MARKS = BUILDER.comment("Signs in the world over what one can lend a hand with: trees, ore, prey, enemies, the fire").define("outingMarks", true);
    public static final ModConfigSpec.BooleanValue TAGS = BUILDER.comment("Over the heads of those who go along: what they are at").define("whatTheyDo", true);
    public static final ModConfigSpec.BooleanValue QUIET = BUILDER.comment("Do not disturb: other players cannot ask anything of you, such as a trade, a duel or an embrace").define("doNotDisturb", false);
    /** the one line about it has been read */
    public static final ModConfigSpec.BooleanValue MET = BUILDER.comment("Set by itself: how to do things with another player has been explained").define("explainedPlayers", false);
    /** what has been asked of the band the last time, so that it is there already the next time */
    public static final ModConfigSpec.IntValue WOOD = BUILDER.comment("Orders, as they were chosen the last time: wood, blocks around").defineInRange("work.wood", 20, 1, 40),
            STONE = BUILDER.comment("stacks of stone, 0 until they are stopped").defineInRange("work.stone", 1, 0, 16), LONG = BUILDER.comment("length of a tunnel").defineInRange("work.tunnelLength", 20, 1, 60),
            DEEP = BUILDER.comment("how far down they dig, 0 to where the diamonds are").defineInRange("work.mineDown", 20, 0, 200), RISE = BUILDER.comment("how far up, 0 until they are out").defineInRange("work.mineUp", 0, 0, 200),
            ZONE = BUILDER.comment("blocks around the place that they defend").defineInRange("work.zone", 16, 4, 32),
            HIGH = BUILDER.comment("height of a tunnel").defineInRange("work.tunnelHeight", 3, 1, 5), WIDE = BUILDER.comment("companions side by side in a tunnel, 0 for all of them").defineInRange("work.tunnelWidth", 0, 0, 16);

    /** the minerals that have been switched off, by name; and whether plain stone is kept */
    public static final ModConfigSpec.ConfigValue<String> ORES_OFF = BUILDER.comment("minerals that they leave in the wall, with commas between them").define("work.oresLeft", "");
    public static final ModConfigSpec.BooleanValue KEEP = BUILDER.comment("whether they keep plain stone when they dig").define("work.keepStone", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private View() {
    }
}
