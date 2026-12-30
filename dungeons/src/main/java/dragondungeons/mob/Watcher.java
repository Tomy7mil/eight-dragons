package dragondungeons.mob;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.Wrath;
import olympus.net.FxKind;
import olympus.net.Payloads;

/** An eye that flies. A thin line shows what it looks at; when it stops following, the ray is about to come. */
public class Watcher extends Creature {
    private static final double FAR = 20;
    private Vec3 look = Vec3.ZERO;

    public Watcher(EntityType<? extends Watcher> type, Level level) {
        super(type, level, "watcher", Theme.VOID, new Voice(SoundEvents.GUARDIAN_AMBIENT, SoundEvents.GUARDIAN_HURT, SoundEvents.GUARDIAN_DEATH, 0.8F), true);
        this.keep = 8;
        this.hover = 1.4;
        this.act("beam").range(2.5, 18).rest(50).aim(28).during(4, 38, t -> {
            if (t < 28 || this.look == Vec3.ZERO) this.look = this.aim(this.pupil());
            if (t % 2 == 0) this.ray(t < 28 ? 0.018F : 0.045F, 3);
            if (t % 6 == 0) this.playSound(SoundEvents.NOTE_BLOCK_BIT.value(), 0.5F, 0.6F + t * 0.035F);
        }).at(38, () -> {
            this.ray(0.24F * this.getScale(), 11);
            this.playSound(SoundEvents.WARDEN_SONIC_BOOM, 0.7F, 1.6F);
        }).during(38, 46, t -> {
            if (t % 4 == 2) this.burn();
        });
        this.act("pulse").reach(2.4).rest(100).weight(40).at(1, () -> this.warnCircle(Wrath.floor(this.level(), this.position()), 3.4 * this.getScale(), 13)).at(13, () -> {
            this.fx(FxKind.IMPACT, this.pupil(), 2.4 * this.getScale(), 14);
            this.playSound(SoundEvents.ENDER_EYE_DEATH, 2, 0.5F);
            for (LivingEntity e : Wrath.near(this, this.level(), this.position().subtract(0, 1.5, 0), 3.4 * this.getScale(), 4)) if (this.hit(e, 0.6, 1.2, 0.3)) e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40), this);
        });
    }

    private Vec3 pupil() {
        return this.position().add(0, this.getBbHeight() * 0.5, 0).add(this.look.scale(this.getBbWidth() * 0.45));
    }

    private Vec3 end() {
        Vec3 from = this.pupil();
        return this.level().clip(new ClipContext(from, from.add(this.look.scale(FAR)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
    }

    private void ray(float width, int life) {
        Payloads.fx(this.world(), FxKind.BEAM, this.theme, this.pupil(), this.end(), width, 0, life, this.getId());
    }

    private void burn() {
        Vec3 from = this.pupil(), to = this.end();
        for (LivingEntity e : Wrath.near(this, this.level(), this.position().subtract(0, 6, 0), FAR, 14))
            if (e.getBoundingBox().inflate(0.25).clip(from, to).isPresent()) this.hit(e, 1, 0.3, 0.05);
    }

    /** The eye goes on looking while it does anything. */
    @Override
    public float gaze() {
        return 1;
    }
}
