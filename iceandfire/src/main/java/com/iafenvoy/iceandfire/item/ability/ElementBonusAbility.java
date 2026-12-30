package com.iafenvoy.iceandfire.item.ability;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.element.ElementEvents;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/** Extra damage of the dragon blood weapons against the dragons that their element beats; the neutral element gets less, but against all of them. */
public record ElementBonusAbility(DragonElement element, float bonus) implements PostHitAbility {
    @Override
    public void active(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player && player.getAttackStrengthScale(0) != 1.0F) return;
        if (applies(this.element, target)) target.hurt(IafDamageTypes.bonusDamage(attacker), amount(this.element, this.bonus));
    }

    public static boolean applies(DragonElement element, LivingEntity target) {
        if (!(target instanceof DragonBaseEntity)) return false;
        DragonElement defender = DragonElement.of(target);
        return defender != null && (element.beats(defender) || element.neutral());
    }

    /** The others get all of it against two of seven elements. */
    public static float amount(DragonElement element, float bonus) {
        return element.neutral() ? 3 : bonus;
    }

    public static MutableComponent description(DragonElement element, float bonus) {
        int amount = (int) amount(element, bonus);
        return element.neutral() ? Component.translatable("element.iceandfire.dragon_bonus.any", amount) : Component.translatable("element.iceandfire.dragon_bonus", amount, ElementEvents.join(element.strengths()));
    }

    @Override
    public void addDescription(Consumer<Component> tooltip) {
        tooltip.accept(description(this.element, this.bonus).withStyle(ChatFormatting.GREEN));
    }
}
