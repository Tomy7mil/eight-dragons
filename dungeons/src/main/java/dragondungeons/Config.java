package dragondungeons;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/dragon_dungeons-local.toml */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.DoubleValue RED_MOON = BUILDER.comment("How likely the moon is to rise red on a night, once six nights have gone by since the last one: 0 never, 1 always").defineInRange("redMoon", 0.12, 0, 1);
    static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
