package dragonrealms.bond;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** A weapon in each hand, by the rules that players have with Dragon Motion: the hands take turns, twice in eight strikes both fall together, the other hand does less and all of it is quicker. */
final class Twin {
    private static final boolean MOTION = ModList.get().isLoaded("dragon_motion");
    /** whose turn each strike is: r the main hand, l the other one, b both. The same as in the module motion, so that what is seen is what happens */
    private static final String TURNS = "rlrlbrlb";
    /** ticks from the first blow of a strike with both to the second one, and how much longer the rest is afterwards */
    static final int SECOND = 3;
    static final double BOTH = 1.5;

    private Twin() {
    }

    static boolean off(int strike) {
        return TURNS.charAt(Math.floorMod(strike, 8)) == 'l';
    }

    static boolean both(int strike) {
        return TURNS.charAt(Math.floorMod(strike, 8)) == 'b';
    }

    /** How much quicker two are than one. */
    static double haste() {
        return 1 + (MOTION ? Rules.speed() : 0.35);
    }

    /** What the other hand does of the blow. */
    static float share() {
        return MOTION ? Rules.share() : 0.65F;
    }

    /** What a weapon adds to the pace of the arm that holds it. */
    static double pace(ItemStack stack) {
        double[] sum = {0};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_SPEED) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) sum[0] += modifier.amount();
        });
        return sum[0];
    }

    private static final class Rules {
        static double speed() {
            return dragonmotion.Settings.DUAL_SPEED.get();
        }

        static float share() {
            return dragonmotion.Settings.OFF_DAMAGE.get().floatValue();
        }
    }
}
