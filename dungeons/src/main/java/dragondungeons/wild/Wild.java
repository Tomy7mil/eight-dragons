package dragondungeons.wild;

import dragondungeons.DragonDungeons;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Small things that both treasure and the red moon need. */
final class Wild {
    private Wild() {
    }

    static void award(ServerPlayer player, String name) {
        var advancement = player.level().getServer().getAdvancements().get(DragonDungeons.id(name));
        if (advancement == null) return;
        var progress = player.getAdvancements().getOrStartProgress(advancement);
        if (!progress.isDone()) for (String criterion : progress.getRemainingCriteria()) player.getAdvancements().award(advancement, criterion);
    }

    static void strengthen(Mob mob, double health, double damage) {
        more(mob, Attributes.MAX_HEALTH, health);
        more(mob, Attributes.ATTACK_DAMAGE, damage);
        mob.setHealth(mob.getMaxHealth());
    }

    private static void more(Mob mob, Holder<Attribute> attribute, double share) {
        AttributeInstance a = mob.getAttribute(attribute);
        if (a != null && share > 0) a.addOrReplacePermanentModifier(new AttributeModifier(DragonDungeons.id("wild"), share, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }
}
