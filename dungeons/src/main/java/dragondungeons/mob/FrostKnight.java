package dragondungeons.mob;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.List;

/** Slow and heavy. Whoever its axe touches gets slow as well, and the ice runs over the floor where it falls. */
public class FrostKnight extends Creature {
    public FrostKnight(EntityType<? extends FrostKnight> type, Level level) {
        super(type, level, "frost_knight", Theme.FROST, new Voice(SoundEvents.STRAY_AMBIENT, SoundEvents.PLAYER_HURT_FREEZE, SoundEvents.STRAY_DEATH, 0.55F), false);
        this.act("cleave").reach(2.8).aim(13).at(2, () -> Payloads.fx(this.world(), FxKind.TELL_CONE, this.theme, this.position(), this.forward(), 3.7F * this.getScale(), 34, 16, -1)).at(18, () -> {
            chill(this.cut(3.7, 0.75, 1.25, 0.5, 2));
            Vec3 at = this.spot(2.6, 0, 0);
            Sprout.grow(this, Sprout.Kind.ICE, at, this.getScale() * 0.8F, 0);
            this.fx(FxKind.IMPACT, at, 1.6 * this.getScale(), 14);
        });
        this.act("sweep").reach(2.6).aim(9).at(15, () -> chill(this.cut(3.1, -0.15, 0.9, 1, 0)));
        this.act("rift").range(3.5, 12).rest(130).aim(15).at(2, () -> this.warnLane(11, 0.8, 20)).at(21, () -> {
            Vec3 from = this.position(), f = this.forward();
            this.fx(FxKind.SHOCKWAVE, this.spot(1.4, 0, 0), 2.4, 8);
            this.playSound(Noises.GLASS, 1.6F, 0.5F);
            for (int i = 0; i < 6; i++) Sprout.grow(this, Sprout.Kind.ICE, from.add(f.scale(2.2 + i * 1.7)), 0.8F + i * 0.06F, i * 2);
        });
    }

    static void chill(List<LivingEntity> hurt) {
        for (LivingEntity e : hurt) {
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 70, 1));
            e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze(), e.getTicksFrozen() + 80));
        }
    }
}
