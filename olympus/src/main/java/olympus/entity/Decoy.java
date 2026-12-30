package olympus.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import olympus.Sounds;
import olympus.boss.Boss;

/** What the shoes of Loki leave behind when it gets serious: whoever was after their owner is after this for a while. */
public final class Decoy extends Lookalike {
    private final ServerPlayer owner;
    private int life = 120, blows = 4;

    private Decoy(ServerPlayer owner) {
        super(owner);
        this.owner = owner;
    }

    public static void leave(ServerPlayer owner) {
        ServerLevel level = owner.level();
        Decoy decoy = new Decoy(owner);
        decoy.snapTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), 0);
        decoy.setYHeadRot(owner.getYHeadRot());
        level.addFreshEntity(decoy);
        decoy.smoke();
        level.playSound(null, owner.blockPosition(), Sounds.LOKI_LAUGH, SoundSource.PLAYERS, 0.7F, 1.4F);
        owner.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false, true));
        owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 1, false, false, true));
        decoy.call();
    }

    private void call() {
        for (Mob mob : this.level().getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(16), m -> m.getTarget() == this.owner && !(m instanceof Boss))) mob.setTarget(this);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() || this.isRemoved()) return;
        if (--this.life <= 0 || !this.owner.isAlive()) this.vanish();
        else if (this.life % 10 == 0) this.call();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!(source.getEntity() instanceof LivingEntity by) || by == this.owner || this.isRemoved()) return false;
        if (--this.blows <= 0) this.vanish();
        return false;
    }
}
