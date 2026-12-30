package dragondeep.mob;

import dragondeep.block.RingingBlock;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.Wrath;
import olympus.entity.Missile;
import olympus.net.FxKind;

/** It would rather be left alone. When it is not, it rolls, and when it cannot roll it throws its coat at everybody. */
public class CrystalUrchin extends DeepCreature {
    public CrystalUrchin(EntityType<? extends CrystalUrchin> type, Level level) {
        super(type, level, "crystal_urchin", Theme.VOID, new Voice(SoundEvents.AMETHYST_BLOCK_CHIME, sound("hit"), sound("break"), 0.9F), false);
        this.act("bump").reach(1.7).aim(6).at(8, () -> this.cut(2.1, 0.4, 0.8, 0.7, -1));
        this.act("roll").range(3.5, 13).rest(90).weight(16).aim(11).at(1, () -> this.warnLane(18, 1.05, 12)).during(12, 44, t -> {
            Vec3 f = this.forward();
            this.setDeltaMovement(f.x * 0.52, this.getDeltaMovement().y, f.z * 0.52);
            this.syncVelocity = true;
            if (t % 5 == 0) RingingBlock.ring(this.level(), this.blockPosition(), 0.8F);
            if (this.bump(1.15, 1) != null || this.horizontalCollision && t > 16) {
                this.interrupt();
                this.setDeltaMovement(f.scale(-0.35).add(0, 0.3, 0));
                this.syncVelocity = true;
                this.still(12);
            }
        });
        this.act("burst").range(0, 4).rest(170).weight(14).aim(0).at(2, () -> this.warnCircle(this.position(), 3, 16)).at(18, () -> {
            this.playSound(sound("break"), 2, 0.6F);
            this.fx(FxKind.IMPACT, this.position().add(0, 0.6, 0), 2.6, 14);
            for (LivingEntity e : Wrath.near(this, this.level(), this.position(), 3, 2)) this.hit(e, 1, 0.8, 0.25);
            for (int i = 0; i < 10; i++) {
                double a = i * Math.PI / 5;
                Missile.shoot(this, Missile.Kind.FEATHER, this.theme, this.position().add(0, 0.7, 0), new Vec3(Math.cos(a), 0.08, Math.sin(a)).scale(0.85), this.damage(0.45));
            }
        });
    }

    private static net.minecraft.sounds.SoundEvent sound(String what) {
        return net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.withDefaultNamespace("block.amethyst_cluster." + what));
    }

    @Override
    protected float stride() {
        return 11;
    }
}
