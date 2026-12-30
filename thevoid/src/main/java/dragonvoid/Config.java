package dragonvoid;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue COMES = BUILDER.comment("The Void comes by itself, three minutes after the last of Zeus, Odin and Hondura has fallen. If not, only the shard leads to it").define("comesByItself", true);
    public static final ModConfigSpec.BooleanValue DEADLY = BUILDER.comment("Who falls in the Void dies for good. If not, they are thrown back to where they were, with everything they carry, also in hardcore worlds").define("deadly", false);
    public static final ModConfigSpec.DoubleValue ENDURANCE = BUILDER.comment("How much it stands").defineInRange("endurance", 1, 0.1, 10);
    static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
