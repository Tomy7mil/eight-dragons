package dragonvoid.mob;

import dragonvoid.Content;
import dragonvoid.DragonVoid;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.rig.RigMob;

/** What The Void wore. Nobody is in it any more; it holds for a moment out of habit, and then it falls in on itself and stays where it is until everything is over. */
public class Husk extends RigMob {
    public Husk(EntityType<? extends Husk> type, Level level) {
        super(type, level, DragonVoid.ID + ":the_void");
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 100);
    }

    static void leave(TheVoid it) {
        if (!(it.level() instanceof ServerLevel level)) return;
        Husk one = Content.HUSK.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (one == null) return;
        one.snapTo(it.getX(), it.getY(), it.getZ(), it.getYRot(), 0);
        one.yBodyRot = it.yBodyRot;
        one.setYHeadRot(it.yBodyRot);
        one.play("husk");
        level.addFreshEntity(one);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public int shimmer() {
        return 11;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.tickCount > 100 && this.tickCount % 20 == 0 && level.getEntitiesOfClass(TheVoid.class, this.getBoundingBox().inflate(120)).isEmpty()) this.discard();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public void travel(Vec3 way) {
        this.setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean isInvulnerable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }
}
