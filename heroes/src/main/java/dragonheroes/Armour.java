package dragonheroes;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * The game stops counting at 30 points of armour. Here they go on: up to there everything is as it always was, and from there on what still gets through is divided by how many times 30 it is.
 * With 45 a blow takes a third less than with 30, with 60 half. It never comes to nothing, and what a blow of a boss takes at least ({@link Giants}) stays what it is.
 * Only heroes and who follows them have it: nobody else gets harder by this.
 */
public final class Armour {
    /** where the game used to stop */
    public static final float GAME = 30, GAME_TOUGHNESS = 20;
    /** the new end: none that anybody will ever see */
    public static final double MOST = 1024;

    private Armour() {
    }

    public static boolean counts(LivingEntity who) {
        return who instanceof Player || Allies.owner(who) != null;
    }

    /** @return the share of a blow that the points beyond 30 let through */
    public static float beyond(LivingEntity victim, DamageSource source, float armour) {
        if (armour <= GAME) return 1;
        float worth = 1;
        // what breaches armour breaches this part of it too
        ItemStack weapon = source.getWeaponItem();
        if (weapon != null && victim.level() instanceof ServerLevel level) worth = Math.clamp(EnchantmentHelper.modifyArmorEffectiveness(level, weapon, victim, source, 1), 0, 1);
        return 1 - (1 - GAME / armour) * worth;
    }
}
