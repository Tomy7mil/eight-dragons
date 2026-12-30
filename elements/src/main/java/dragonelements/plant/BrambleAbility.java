package dragonelements.plant;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.item.ability.ElementBonusAbility;
import com.iafenvoy.iceandfire.item.ability.PostHitAbility;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/** Plant swords and tools: roots, and a full-strength hit makes thorns grow around the enemy and heals the owner. */
public record BrambleAbility(boolean blood, int duration, float damage, int thorns, float heal) implements PostHitAbility {
    private static final ElementBonusAbility BONUS = new ElementBonusAbility(DragonElement.PLANT, 8.0F);

    @Override
    public void active(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (this.blood) BONUS.active(stack, target, attacker);
        Bramble.hold(target, attacker, this.duration);
        if (!(attacker instanceof Player player) || player.getAttackStrengthScale(0) > 0.9F)
            Bramble.burst(target, attacker, this.duration, this.damage, this.thorns, this.heal);
    }

    @Override
    public void addDescription(Consumer<Component> tooltip) {
        if (this.blood) {
            tooltip.accept(Component.translatable("item.iceandfire.legendary_weapon.desc").withStyle(ChatFormatting.GRAY));
            BONUS.addDescription(tooltip);
        }
        tooltip.accept(Component.translatable("ability.dragon_elements.bramble").withStyle(ChatFormatting.GREEN));
    }
}
