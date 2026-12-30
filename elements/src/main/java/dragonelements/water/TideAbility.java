package dragonelements.water;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.item.ability.ElementBonusAbility;
import com.iafenvoy.iceandfire.item.ability.PostHitAbility;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/** Water swords and tools: soak, and a full-strength hit raises a wave that sweeps whoever is near. */
public record TideAbility(boolean blood, int duration, float damage, double radius) implements PostHitAbility {
    private static final ElementBonusAbility BONUS = new ElementBonusAbility(DragonElement.WATER, 8.0F);

    @Override
    public void active(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (this.blood) BONUS.active(stack, target, attacker);
        Tide.soak(target, attacker, this.duration);
        if (!(attacker instanceof Player player) || player.getAttackStrengthScale(0) > 0.9F)
            Tide.wave(target, attacker, this.duration, this.damage, this.radius);
    }

    @Override
    public void addDescription(Consumer<Component> tooltip) {
        if (this.blood) {
            tooltip.accept(Component.translatable("item.iceandfire.legendary_weapon.desc").withStyle(ChatFormatting.GRAY));
            BONUS.addDescription(tooltip);
        }
        tooltip.accept(Component.translatable("ability.dragon_elements.tide").withStyle(ChatFormatting.BLUE));
    }
}
