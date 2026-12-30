package dragonrealms.bond;

import dragonrealms.faith.item.Symbol;
import dragonrealms.saga.Arcana;
import dragonrealms.faith.item.Tome;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.fml.ModList;

/** What a thing is good for in the hands of somebody who knows how to fight. */
public final class Arms {
    public static final boolean MAGIC = ModList.get().isLoaded("dragon_grimoires"), RELICS = ModList.get().isLoaded("dragon_relics");

    private Arms() {
    }

    public static String path(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    static boolean shoots(ItemStack stack) {
        return stack.getItem() instanceof ProjectileWeaponItem;
    }

    /** a wand, a staff or a book of spells */
    static boolean magic(ItemStack stack) {
        return MAGIC && Arcana.tool(stack);
    }

    static boolean holy(ItemStack stack) {
        return stack.getItem() instanceof Symbol || stack.getItem() instanceof Tome;
    }

    public static boolean shield(ItemStack stack) {
        return stack.has(DataComponents.BLOCKS_ATTACKS);
    }

    static boolean dagger(ItemStack stack) {
        String path = path(stack);
        return path.contains("dagger") || path.contains("knife") || path.contains("claw");
    }

    /** Whether what is at the side has to wait while this one is in the hands. */
    public static boolean waits(ItemStack weapon) {
        return two(weapon);
    }

    /** takes both hands: whatever is at the side stays there */
    static boolean two(ItemStack stack) {
        dragonrealms.saga.Arm arm = dragonrealms.saga.Arm.of(stack);
        if (arm.two() && !arm.shoots()) return true;
        String path = path(stack);
        return path.contains("greatsword") || path.contains("battleaxe") || path.contains("halberd") || path.contains("warhammer") || path.contains("scythe") || path.contains("quarterstaff") || path.contains("glaive") || path.contains("pike");
    }

    /** One that leaves the other hand free for a second one: no pole, no tool, nothing that is thrown or shot. The same ones as for a player. */
    public static boolean one(ItemStack stack) {
        if (stack.isEmpty() || shield(stack) || two(stack) || damage(stack) <= 0) return false;
        return switch (dragonrealms.saga.Arm.of(stack)) {
            case SWORD, SABER, RAPIER, AXE, MACE, HAMMER, DAGGER -> !stack.is(net.minecraft.tags.ItemTags.PICKAXES);
            default -> false;
        };
    }

    static double damage(ItemStack stack) {
        double[] sum = {0};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE)) sum[0] += modifier.amount();
        });
        return sum[0];
    }

    /** Whether it goes into that place of the gear. */
    public static boolean fits(int slot, ItemStack stack) {
        if (stack.isEmpty()) return true;
        var worn = stack.get(DataComponents.EQUIPPABLE);
        return switch (slot) {
            case Soul.HEAD -> worn != null && worn.slot() == EquipmentSlot.HEAD;
            case Soul.CHEST -> worn != null && worn.slot() == EquipmentSlot.CHEST;
            case Soul.LEGS -> worn != null && worn.slot() == EquipmentSlot.LEGS;
            case Soul.FEET -> worn != null && worn.slot() == EquipmentSlot.FEET;
            case Soul.WEAPON -> !shield(stack) && !shoots(stack) && (damage(stack) > 0 || magic(stack) || holy(stack));
            case Soul.SIDE -> shield(stack) || one(stack) || holy(stack) || magic(stack);
            case Soul.BOW -> shoots(stack) || dragonrealms.saga.Arm.of(stack).thrown();
            default -> true;
        };
    }
}
