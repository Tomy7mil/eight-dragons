package dragonordeal;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** One life for everybody. Lives only on the server: whoever plays does not need it, and so its words are plain text and not translations. */
@Mod(Ordeal.ID)
public final class Ordeal {
    public static final String ID = "dragon_ordeal";
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    static final ModConfigSpec.IntValue SECONDS = BUILDER.comment("Segundos entre la muerte y el mundo nuevo").defineInRange("segundos", 15, 3, 120);
    static final ModConfigSpec.BooleanValue VOID = BUILDER.comment("Si caer ante el jefe final tambien acaba con el mundo. Si no, solo te echa de alli").define("elFinalMata", true);

    public Ordeal(ModContainer container) {
        container.registerConfig(ModConfig.Type.LOCAL, BUILDER.build(), "dragon_ordeal.toml");
    }
}
