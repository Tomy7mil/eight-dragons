package olympus.boss;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.entity.Lookalike;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

/** Loki with the face of one of you: he walks, he strikes, and one good blow leaves nothing of him but smoke. */
final class StolenFace extends Lookalike {
    private final Loki owner;
    private final float power;
    private int life = 220, swing = -1, rest = 20;

    private StolenFace(Loki owner, Player face, float power) {
        super(face);
        this.owner = owner;
        this.power = power;
    }

    static void send(Loki owner, Player face, Vec3 at, float power) {
        StolenFace copy = new StolenFace(owner, face, power);
        copy.snapTo(at.x, at.y, at.z, face.getYRot(), 0);
        owner.level().addFreshEntity(copy);
        copy.smoke();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level) || this.isRemoved()) return;
        if (--this.life <= 0 || !this.owner.isAlive() || this.owner.state() != Boss.State.FIGHTING) {
            this.vanish();
            return;
        }
        // whoever looks well sees embers in his steps
        if (this.tickCount % 9 == 0) Payloads.fx(level, FxKind.HEAL, Theme.GUILE, this.position(), Vec3.ZERO, 0.5F, 0, 8, this.getId());
        LivingEntity prey = this.nearest();
        if (prey == null) return;
        Vec3 to = prey.position().subtract(this.position()).multiply(1, 0, 1);
        if (this.swing < 0) {
            float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
            this.setYRot(yaw);
            this.setYHeadRot(yaw);
            this.yBodyRot = yaw;
            if (this.rest > 0) this.rest--;
            if (to.length() > 2) {
                Vec3 step = to.normalize().scale(0.23);
                this.setDeltaMovement(step.x, this.getDeltaMovement().y, step.z);
                this.move(MoverType.SELF, new Vec3(step.x, 0, step.z));
            } else if (this.rest == 0) {
                this.swing = 0;
                this.owner.tellCircle(this.ahead(), 1.9, 13);
            }
            return;
        }
        if (++this.swing == 10) this.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        if (this.swing == 13) this.owner.circle(this.ahead(), 1.9, this.power, 0.4, 0.15);
        if (this.swing > 20) {
            this.swing = -1;
            this.rest = 16;
        }
    }

    private Vec3 ahead() {
        return this.position().add(Vec3.directionFromRotation(0, this.getYRot()).scale(1.3));
    }

    @Nullable
    private LivingEntity nearest() {
        LivingEntity best = null;
        for (LivingEntity e : this.owner.foes(this.position(), 24)) if (best == null || e.distanceToSqr(this) < best.distanceToSqr(this)) best = e;
        return best;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.getEntity() instanceof LivingEntity by && by != this.owner && !(by instanceof StolenFace)) this.vanish();
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
