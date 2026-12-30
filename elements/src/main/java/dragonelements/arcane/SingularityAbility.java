package dragonelements.arcane;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.item.ability.ElementBonusAbility;
import com.iafenvoy.iceandfire.item.ability.PostHitAbility;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/** Arcane swords and tools: they break the wards of the enemy, and a full-strength hit opens a singularity and gives mana. */
public record SingularityAbility(boolean blood, int duration, float damage, float size, float mana) implements PostHitAbility {
    private static final ElementBonusAbility BONUS = new ElementBonusAbility(DragonElement.ARCANE, 8.0F);

    @Override
    public void active(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (this.blood) BONUS.active(stack, target, attacker);
        Rift.unward(target, attacker, this.duration);
        if (!(attacker instanceof Player player) || player.getAttackStrengthScale(0) > 0.9F) Rift.strike(target, attacker, this.damage, this.size, this.mana);
    }

    @Override
    public void addDescription(Consumer<Component> tooltip) {
        if (this.blood) {
            tooltip.accept(Component.translatable("item.iceandfire.legendary_weapon.desc").withStyle(ChatFormatting.GRAY));
            BONUS.addDescription(tooltip);
        }
        tooltip.accept(Component.translatable("ability.dragon_elements.singularity").withStyle(ChatFormatting.WHITE));
    }
}
