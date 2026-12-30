package dragongrimoires.item;

import com.iafenvoy.iceandfire.element.DragonArmorSet;
import com.iafenvoy.iceandfire.element.DragonElement;
import dragongrimoires.DragonGrimoires;
import dragongrimoires.ModContent;
import dragongrimoires.SpellEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** What the four pieces of arcane dragon armour do for a mage: mana pays for part of the damage, and spells are cheaper. */
@EventBusSubscriber(modid = DragonGrimoires.ID)
public final class ArcaneArmor {
    /** part of the damage that mana pays for, its price for each point of damage, and what spells cost */
    public static final float TAKEN = 0.20F, PRICE = 3, SPELLS = 0.85F;

    private ArcaneArmor() {
    }

    @SubscribeEvent
    public static void onCast(SpellEvent.Prepare event) {
        if (DragonArmorSet.worn(event.caster()) == DragonElement.ARCANE) event.mana *= SPELLS;
    }

    /** After the armour and everything else, before the shields of skills and relics. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || DragonArmorSet.worn(player) != DragonElement.ARCANE) return;
        float mana = player.getData(ModContent.MANA), taken = Math.min(event.getNewDamage() * TAKEN, mana / PRICE);
        if (taken < 0.05F) return;
        player.setData(ModContent.MANA, mana - taken * PRICE);
        event.setNewDamage(event.getNewDamage() - taken);
        player.level().sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY(0.6), player.getZ(), 12, 0.4, 0.5, 0.4, 0.4);
    }
}
