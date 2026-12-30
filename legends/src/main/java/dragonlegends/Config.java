package dragonlegends;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue FIGHTS = BUILDER.comment("Whether the ender dragon, the wither and the warden have phases and announced blows of their own, besides what they always did").define("legendsFight", true);
    public static final ModConfigSpec.DoubleValue ENDURANCE = BUILDER.comment("How much more health they have: 1 is that of this mod, lower is less").defineInRange("legendsEndurance", 1.0, 0.2, 5);
    public static final ModConfigSpec.DoubleValue STRENGTH = BUILDER.comment("How hard those blows are: 1 is normal").defineInRange("legendsStrength", 1.0, 0.1, 4);
    public static final ModConfigSpec.BooleanValue LOOKS = BUILDER.comment("On the screen: the new bodies of the ender dragon, the wither and the warden. Needs a restart of the game").define("legendsLook", true);
    public static final ModConfigSpec.BooleanValue BODIES = BUILDER.comment("On the screen: creatures of the game with a body sculpted anew. Needs F3+T or a restart").define("newBodies", true);
    static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
