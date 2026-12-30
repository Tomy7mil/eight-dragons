package dragonlegends.fight;

import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** The warden: everything that it does shakes the ground, and after its great blows it has to get its breath back, with its heart in the open. */
final class WardenFight extends Legend {
    private final Warden warden;
    private final ServerBossEvent bar;
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    private int tired;

    WardenFight(Warden warden) {
        super(warden, Theme.WATER, 19);
        this.warden = warden;
        this.bar = new ServerBossEvent(Mth.createInsecureUUID(this.random), warden.getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_12);
        this.bar.setDarkenScreen(true);
        this.fill();
    }

    @Override
    protected double endurance() {
        return 2.5;
    }

    @Override
    protected float[] thresholds() {
        return new float[]{0.6F, 0.25F};
    }

    @Override
    @Nullable
    protected LivingEntity prey() {
        LivingEntity t = this.warden.getTarget();
        return t != null && this.canHit(t) ? t : null;
    }

    @Override
    protected boolean ready() {
        return !this.warden.hasPose(net.minecraft.world.entity.Pose.EMERGING) && !this.warden.hasPose(net.minecraft.world.entity.Pose.DIGGING) && !this.warden.hasPose(net.minecraft.world.entity.Pose.ROARING) && !this.warden.hasPose(net.minecraft.world.entity.Pose.SNIFFING);
    }

    @Override
    protected void always() {
        boolean fights = this.prey() != null || this.warden.getHealth() < this.warden.getMaxHealth() - 1;
        this.bar.setProgress(Math.clamp(this.warden.getHealth() / this.warden.getMaxHealth(), 0F, 1F));
        for (ServerPlayer p : List.copyOf(this.bar.getPlayers())) if (!fights || p.level() != this.warden.level() || p.distanceToSqr(this.warden) > 60 * 60) this.bar.removePlayer(p);
        if (fights && this.warden.tickCount % 10 == 0) for (ServerPlayer p : this.level().players()) if (p.distanceToSqr(this.warden) < 48 * 48) this.bar.addPlayer(p);
        if (this.now != null) this.hold();
    }

    private void hold() {
        this.warden.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        this.warden.getNavigation().stop();
        if (this.now == null || this.now.pose != Pose.LEAP) this.warden.setDeltaMovement(0, Math.min(0, this.warden.getDeltaMovement().y), 0);
    }

    @Override
    protected void still() {
        this.hold();
    }

    /** The voice and the arms of the game's own creature. */
    private void swing() {
        this.level().broadcastEntityEvent(this.warden, (byte) 4);
    }

    private void fill() {
        this.add("slam", Pose.SLAM, 40).range(0, 8).weight(15).rest(50).pause(12).lock(8).at(1, () -> this.tellCircle(this.ahead(3), 4.4, 17)).at(18, () -> {
            Vec3 at = this.ahead(3);
            this.sound(SoundEvents.WARDEN_ATTACK_IMPACT, 6, 0.6F);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 2, 0.6F);
            this.fx(FxKind.IMPACT, at, 4, 18);
            this.circle(at, 4.4, 1.35F, 0.9, 0.55);
            this.ripple(at, this.phase > 1 ? 18 : 12, 0.75, 0.7F);
        });
        // sculk that bursts out of the floor in lines; there is room between them
        this.add("spikes", Pose.SPIKES, 46).range(3, 26).weight(13).rest(90).pause(12).lock(10).at(1, () -> this.fan(ways -> this.tellLane(this.warden.position(), ways, 22, 1.5, 16))).at(17, () -> {
            this.sound(SoundEvents.SCULK_CATALYST_BLOOM, 5, 0.5F);
            this.sound(SoundEvents.WARDEN_ATTACK_IMPACT, 4, 0.8F);
            this.fan(ways -> {
                this.wall(this.warden.position().add(ways), ways, 1.6, 1.05, 21, 0.95F);
                for (int i = 1; i < 8; i += 2) {
                    Vec3 at = this.floor(this.warden.position().add(ways.scale(i * 2.8)).add(0, 1, 0));
                    this.later(i * 3, () -> this.fx(FxKind.PILLAR, at, 1.2F, 16));
                }
            });
        });
        this.add("leap", Pose.LEAP, 46).range(8, 28).weight(13).rest(130).pause(14).lock(5).at(3, () -> {
            LivingEntity prey = this.prey();
            this.from = this.warden.position();
            this.to = prey == null ? this.from : this.floor(prey.position().add(prey.getKnownMovement().multiply(6, 0, 6)));
            this.tellCircle(this.to, 5, 25);
            this.sound(SoundEvents.WARDEN_ANGRY, 5, 0.8F);
        }).every(t -> {
            if (t < 12 || t > 28) return;
            double x = (t - 12) / 16.0;
            Vec3 at = this.from.lerp(this.to, x).add(0, 6 * 4 * x * (1 - x) * 0.7, 0);
            this.warden.setDeltaMovement(Vec3.ZERO);
            this.warden.setPos(at);
            this.warden.fallDistance = 0;
        }).at(28, () -> {
            this.warden.setPos(this.to);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 4, 0.5F);
            this.sound(SoundEvents.WARDEN_ATTACK_IMPACT, 6, 0.5F);
            this.fx(FxKind.IMPACT, this.to, 5, 20);
            this.fx(FxKind.RUBBLE, this.to, 4, 20);
            this.circle(this.to, 5, 1.4F, 1.1, 0.6);
            this.ripple(this.to, 16, 0.8, 0.7F);
        });
        // three cries, each one along a line that hums before
        this.add("chorus", Pose.SHRIEK, 84).range(4, 34).weight(12).rest(200).pause(10).lock(0).every(t -> {
            if (t > 60 || t % 20 != 2) return;
            LivingEntity prey = this.prey();
            Vec3 d = prey == null ? this.forward() : flat(prey.position().subtract(this.warden.position())), at = this.warden.position();
            this.face(at.add(d), 90);
            this.tellLane(at, d, 30, 1.7, 17);
            this.sound(SoundEvents.WARDEN_SONIC_CHARGE, 4, 1.3F);
            this.later(Math.round(17 / this.tempo()), () -> {
                if (!this.warden.isAlive()) return;
                this.level().broadcastEntityEvent(this.warden, (byte) 62);
                this.sound(SoundEvents.WARDEN_SONIC_BOOM, 5, 1.1F);
                Payloads.fx(this.level(), FxKind.BEAM, this.theme, at.add(0, 1.9, 0).add(d), at.add(0, 1.4, 0).add(d.scale(30)), 1.6F, 0, 9, -1);
                this.lane(at, d, 30, 1.7, 0.95F, 0.9, 0.3);
            });
        });
        this.add("hands", Pose.ROAR, 76).phase(2).range(0, 34).weight(11).rest(240).pause(10).lock(0).at(2, () -> {
            this.sound(SoundEvents.WARDEN_ROAR, 5, 0.8F);
            Warden.applyDarknessAround(this.level(), this.warden.position(), this.warden, 30);
        }).every(t -> {
            if (t < 16 || t > 66 || t % 10 != 0) return;
            for (LivingEntity e : this.foes(this.warden.position(), 34)) if (e instanceof ServerPlayer || this.random.nextInt(3) == 0) this.fall(FxKind.HANDS, this.floor(e.position()), 2.4, 20, 0.85F, x -> x.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1), this.warden));
        });
        // it draws everything in, and then it lets go
        this.add("breath", Pose.SHRIEK, 74).phase(2).range(0, 22).weight(11).rest(320).pause(8).lock(0).at(1, () -> {
            this.sound(SoundEvents.WARDEN_SNIFF, 6, 0.5F);
            this.tellCircle(this.warden.position(), 7, 46);
        }).every(t -> {
            if (t > 42 || t % 2 != 0) return;
            for (LivingEntity e : this.foes(this.warden.position(), 22)) {
                Vec3 in = flat(this.warden.position().subtract(e.position()));
                e.setDeltaMovement(e.getDeltaMovement().add(in.scale(0.085)));
                e.syncVelocity = true;
            }
        }).at(47, () -> {
            this.sound(SoundEvents.WARDEN_SONIC_BOOM, 7, 0.6F);
            this.level().broadcastEntityEvent(this.warden, (byte) 62);
            this.fx(FxKind.ERUPT, this.warden.position(), 7, 22);
            this.circle(this.warden.position(), 7, 1.6F, 1.6, 0.7);
            this.ripple(this.warden.position(), 24, 0.95, 0.8F);
        });
    }

    private Vec3 ahead(double d) {
        return this.floor(this.warden.position().add(this.forward().scale(d)).add(0, 0.5, 0));
    }

    private void fan(java.util.function.Consumer<Vec3> each) {
        int n = this.phase > 1 ? 2 : 1;
        for (int i = -n; i <= n; i++) each.accept(turn(this.forward(), i * 27));
    }

    /** After three great things it pants. */
    @Override
    protected void stop() {
        boolean did = this.now != null;
        super.stop();
        if (!did || ++this.tired < 3 + (this.phase > 2 ? 1 : 0)) return;
        this.tired = 0;
        this.stun = 64;
        this.show(Pose.PANT, 64);
        this.sound(SoundEvents.WARDEN_TENDRIL_CLICKS, 5, 0.5F);
    }

    @Override
    protected void begin(Feat next) {
        super.begin(next);
        if (next.pose == Pose.SLAM || next.pose == Pose.SPIKES) this.later(Math.round(12 / this.tempo()), this::swing);
    }

    @Override
    protected void onPhase(int phase) {
        this.tired = 0;
        this.stun = 0;
        this.immune = true;
        this.calm = 50;
        this.show(Pose.ROAR, 46);
        this.sound(SoundEvents.WARDEN_ROAR, 8, 0.7F);
        this.fx(FxKind.ROAR, this.warden.position().add(0, 2.4, 0), 7, 24);
        this.later(40, () -> {
            this.immune = false;
            this.ripple(this.warden.position(), 26, 0.85, 0.8F);
            this.show(Pose.NONE, 0);
        });
    }

    @Override
    protected void end() {
        super.end();
        this.bar.removeAllPlayers();
    }
}
