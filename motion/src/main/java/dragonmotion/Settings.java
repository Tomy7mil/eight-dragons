package dragonmotion;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client: what is animated and how much. Server: the rules of fighting with two weapons, which every world has and every player gets. */
public final class Settings {
    public enum When {
        ALWAYS, FIGHTING, NEVER
    }

    private static final ModConfigSpec.Builder CLIENT_BUILDER = new ModConfigSpec.Builder(), RULES_BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue BODY = toggle("body"), HANDS = toggle("hands"), COMBAT = toggle("combat"), STANCE = toggle("stance"), GESTURES = toggle("gestures"),
            TRAILS = toggle("trails"), HELD_LIGHTS = toggle("held_lights"), FLAMES = toggle("flames"), GLOW = toggle("glow");
    /** Percentages. */
    public static final ModConfigSpec.IntValue WALK = strength("walk", 100), IDLE = strength("idle", 100), SWAY = strength("sway", 100), KICK = strength("kick", 60), TRAIL = strength("trail", 100), HEART_SIZE = strength("heart_size", 100);
    /** Hearts above the creatures. */
    public static final ModConfigSpec.EnumValue<When> HEARTS = CLIENT_BUILDER.defineEnum("hearts", When.ALWAYS);

    public static final ModConfigSpec.BooleanValue DUAL = RULES_BUILDER.define("dual_wield", true);
    public static final ModConfigSpec.DoubleValue OFF_DAMAGE = RULES_BUILDER.comment("Damage of the weapon in the other hand").defineInRange("off_hand_damage", 0.65, 0, 1),
            DUAL_SPEED = RULES_BUILDER.comment("Extra attack speed while a weapon is held in each hand").defineInRange("dual_speed", 0.35, 0, 1);

    public static final ModConfigSpec CLIENT = CLIENT_BUILDER.build(), RULES = RULES_BUILDER.build();

    private Settings() {
    }

    private static ModConfigSpec.BooleanValue toggle(String name) {
        return CLIENT_BUILDER.define(name, true);
    }

    private static ModConfigSpec.IntValue strength(String name, int normal) {
        return CLIENT_BUILDER.defineInRange(name, normal, 0, 200);
    }

    public static float of(ModConfigSpec.IntValue value) {
        return value.get() / 100F;
    }
}
