package com.iafenvoy.iceandfire.item.tool;

import com.iafenvoy.iceandfire.data.TrollType;
import com.iafenvoy.iceandfire.registry.IafTiers;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.function.Consumer;

public class TrollWeaponItem extends Item {
    public final TrollType.ITrollWeapon weapon;

    public TrollWeaponItem(TrollType.ITrollWeapon weapon) {
        // 26.4: the swing state (swingTime/attackAnim) is private now, so the old per-tick swing slowdown in
        // inventoryTick is expressed as a slower (double length) attack swing animation instead.
        super(new Properties().sword(IafTiers.TROLL_WEAPON_TOOL_MATERIAL, 15, -3.5F)
                .component(DataComponents.ATTACK_ANIMATION, new SwingAnimation(SwingAnimation.DEFAULT.type(), SwingAnimation.DEFAULT.duration() * 2)));
        this.weapon = weapon;
    }

    @Override
    public void hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        if (attacker instanceof Player player)
            return;
        super.hurtEnemy(stack, target, attacker);
    }

    public boolean onEntitySwing(LivingEntity LivingEntity, ItemStack stack) {
        return LivingEntity instanceof Player player && player.getAttackStrengthScale(0) < 1 && player.isSwinging();
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull Item.TooltipContext context, @NotNull TooltipDisplay display, @NonNull Consumer<Component> tooltip, @NotNull TooltipFlag type) {
        super.appendHoverText(stack, context, display, tooltip, type);
        tooltip.accept(Component.translatable("item.iceandfire.legendary_weapon.desc").withStyle(ChatFormatting.GRAY));
    }
}
