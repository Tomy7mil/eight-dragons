package dragonelements.earth;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.item.ability.PostHitAbility;
import com.iafenvoy.iceandfire.item.ability.ElementBonusAbility;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/** Earth swords and tools: cracks, and a full-strength hit sends a wave through the ground and hardens the owner. */
public record QuakeAbility(boolean blood, int duration, float damage, float radius) implements PostHitAbility {
    private static final ElementBonusAbility BONUS = new ElementBonusAbility(DragonElement.EARTH, 8.0F);

    @Override
    public void active(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (this.blood) BONUS.active(stack, target, attacker);
        Quake.crack(target, attacker, this.duration);
        if (!(attacker instanceof Player player) || player.getAttackStrengthScale(0) > 0.9F)
            Quake.strike(target, attacker, this.duration, this.damage, this.radius);
    }

    @Override
    public void addDescription(Consumer<Component> tooltip) {
        if (this.blood) {
            tooltip.accept(Component.translatable("item.iceandfire.legendary_weapon.desc").withStyle(ChatFormatting.GRAY));
            BONUS.addDescription(tooltip);
        }
        tooltip.accept(Component.translatable("ability.dragon_elements.quake").withStyle(ChatFormatting.GOLD));
    }
}
