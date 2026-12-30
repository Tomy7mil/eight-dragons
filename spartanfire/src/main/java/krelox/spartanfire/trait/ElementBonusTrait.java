package krelox.spartanfire.trait;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.item.ability.ElementBonusAbility;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;

/** Extra damage against the dragons that the element of the weapon beats. */
public class ElementBonusTrait extends SpartanFireMeleeTrait {
    private static final float BONUS = 8.0F;
    private final DragonElement element;

    public ElementBonusTrait(DragonElement element) {
        super("element_bonus", TraitQuality.POSITIVE);
        this.element = element;
    }

    @Override
    public void onHitEntity(
            WeaponMaterial material,
            ItemStack stack,
            LivingEntity target,
            LivingEntity attacker,
            Entity projectile) {
        if (ElementBonusAbility.applies(element, target) && !isWeakAttack(attacker, projectile)) {
            target.hurt(IafDamageTypes.bonusDamage(attacker), ElementBonusAbility.amount(element, BONUS));
        }
    }

    @Override
    protected void addTooltipDescription(ItemStack stack, List<Component> tooltip) {
        tooltip.add(tooltipIndent().append(ElementBonusAbility.description(element, BONUS).withStyle(DESCRIPTION_FORMAT)));
    }
}
