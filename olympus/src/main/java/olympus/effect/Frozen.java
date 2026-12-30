package olympus.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import olympus.Content;
import olympus.Olympus;

/** Turned to stone, or caught in a moment that does not pass: cannot move, strike or use anything. Stone is at least hard. */
@EventBusSubscriber(modid = Olympus.ID)
public final class Frozen extends MobEffect {
    public Frozen(int color, String name, boolean stone) {
        super(MobEffectCategory.HARMFUL, color);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, Olympus.id(name), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.FLYING_SPEED, Olympus.id(name), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.JUMP_STRENGTH, Olympus.id(name), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, Olympus.id(name), 1, AttributeModifier.Operation.ADD_VALUE);
        if (stone) this.addAttributeModifier(Attributes.ARMOR, Olympus.id(name), 10, AttributeModifier.Operation.ADD_VALUE);
    }

    public static boolean is(LivingEntity entity) {
        return entity.hasEffect(Content.PETRIFIED) || entity.hasEffect(Content.TIMELESS);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (is(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (is(event.getEntity())) event.setCanceled(true);
    }
}
