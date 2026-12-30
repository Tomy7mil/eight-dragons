package org.xiyu.spartanweaponryunofficial.api.trait;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.xiyu.spartanweaponryunofficial.api.IWeaponTraitContainer;

import java.util.List;

public class TwoHandedWeaponTrait extends MeleeCallbackWeaponTrait {
    public TwoHandedWeaponTrait(String typeIn, String modIdIn) {
        super(typeIn, modIdIn, TraitQuality.NEGATIVE);
        this.isMelee = true;
    }

    @Override
    protected void addTooltipDescription(ItemStack stack, List<Component> tooltip) {
        tooltip.add(tooltipIndent().append(Component.translatable(String.format("tooltip.%s.trait.%s.desc", this.modId, this.type), Math.round(this.magnitude * 100.0f)).withStyle(WeaponTrait.DESCRIPTION_FORMAT)));
    }

    /** @return true if the stack is a weapon that needs both hands (the off hand is then disabled, see TwoHandedEvents) */
    public static boolean isTwoHanded(ItemStack stack) {
        return stack.getItem() instanceof IWeaponTraitContainer<?> weapon
                && weapon.getAllWeaponTraits().stream().anyMatch(TwoHandedWeaponTrait.class::isInstance);
    }
}
