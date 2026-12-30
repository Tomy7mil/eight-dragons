package dragonelements.arcane;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import dragonelements.GroundBurstEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What the arcane weapons do: they break the wards, open a singularity and give mana to whoever strikes. */
final class Rift {
    private Rift() {
    }

    /**
     * Whether something that catches everybody around may touch this one. Wild dragons do not care; players and their dragons only want
     * their enemies: monsters, whoever fights against them and the one that they are after. Friends, their creatures, villagers and cattle stay out of it.
     */
    static boolean catches(@Nullable LivingEntity owner, LivingEntity target) {
        if (!GroundBurstEntity.canHurt(owner, target)) return false;
        LivingEntity master = owner instanceof DragonBaseEntity dragon ? dragon.getRidingPlayer() != null ? dragon.getRidingPlayer() : dragon.isTame() ? dragon.getOwner() : null : owner instanceof Player ? owner : null;
        boolean wild = owner == null || !(owner instanceof Player) && !(owner instanceof DragonBaseEntity dragon && dragon.isTame());
        if (wild) return true;
        if (master != null && target.isAlliedTo(master)) return false;
        if (owner instanceof Mob mob && mob.getTarget() == target || master != null && fights(master, target)) return true;
        if (target instanceof Player || target instanceof OwnableEntity pet && pet.getOwner() instanceof Player) return false;
        return target instanceof Enemy || target instanceof Mob mob && (mob.getTarget() == owner || mob.getTarget() instanceof Player);
    }

    private static boolean fights(LivingEntity one, LivingEntity other) {
        return one.getLastHurtMob() == other || other.getLastHurtMob() == one || other instanceof Mob mob && mob.getTarget() == one;
    }

    static void unward(LivingEntity target, LivingEntity attacker, int duration) {
        target.addEffect(new MobEffectInstance(ArcaneElement.UNWARDED, duration), attacker);
    }

    static void strike(LivingEntity target, LivingEntity attacker, float damage, float size, float mana) {
        if (!(target.level() instanceof ServerLevel level)) return;
        Mana.gain(attacker, mana);
        // at its feet: whoever fights close to it has to see the enemy, not the singularity
        Vec3 at = target.position().add(0, 0.35, 0);
        // one is enough while it lasts: fast weapons do not open ten of them
        if (level.getEntitiesOfClass(SingularityEntity.class, target.getBoundingBox().inflate(3), h -> h.belongsTo(attacker)).isEmpty())
            ArcaneElement.singularity(level, attacker, at, size, damage, 18);
    }
}
