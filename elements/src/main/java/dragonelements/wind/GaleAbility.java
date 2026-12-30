package dragonelements.wind;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.item.ability.PostHitAbility;
import com.iafenvoy.iceandfire.item.ability.ElementBonusAbility;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/** Wind swords and tools: the enemy loses its footing, and a full-strength hit throws it up in a whirlwind and makes the owner light. */
public record GaleAbility(boolean blood, int duration, float damage, float size) implements PostHitAbility {
    private static final ElementBonusAbility BONUS = new ElementBonusAbility(DragonElement.WIND, 8.0F);

    @Override
    public void active(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (this.blood) BONUS.active(stack, target, attacker);
        Gale.loosen(target, attacker, this.duration);
        if (!(attacker instanceof Player player) || player.getAttackStrengthScale(0) > 0.9F)
            Gale.strike(target, attacker, this.duration, this.damage, this.size);
    }

    @Override
    public void addDescription(Consumer<Component> tooltip) {
        if (this.blood) {
            tooltip.accept(Component.translatable("item.iceandfire.legendary_weapon.desc").withStyle(ChatFormatting.GRAY));
            BONUS.addDescription(tooltip);
        }
        tooltip.accept(Component.translatable("ability.dragon_elements.gale").withStyle(ChatFormatting.WHITE));
    }
}
