package dragondungeons.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;

/** Nothing passes its tower shield from the front, until it strikes. An axe, or many blows, open its guard. */
public class BoneGuard extends Creature {
    private final Act open;
    private float strain;
    private boolean pushed;

    public BoneGuard(EntityType<? extends BoneGuard> type, Level level) {
        super(type, level, "bone_guard", Theme.EARTH, new Voice(SoundEvents.SKELETON_AMBIENT, SoundEvents.SKELETON_HURT, SoundEvents.SKELETON_DEATH, 0.75F), false);
        this.act("attack").reach(2.1).aim(8).at(10, () -> this.cut(2.5, 0.2, 1, 0.45, 2));
        this.act("bash").range(2.4, 6).rest(100).aim(9).at(1, () -> this.warnLane(4.2, 0.6, 10)).at(10, () -> {
            this.pushed = false;
            this.dash(1.05, 0.05);
            this.playSound(SoundEvents.SHIELD_BLOCK.value(), 1, 0.6F);
        }).during(11, 18, _ -> {
            LivingEntity e = this.pushed ? null : this.bump(0.9, 1.1);
            if (e == null) return;
            this.pushed = true;
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1), this);
        });
        this.open = this.act("open").weight(0).calm(4);
    }

    private boolean guards(DamageSource source) {
        Vec3 from = source.getSourcePosition();
        if (from == null || this.act != null && !this.act.name.equals("bash")) return false;
        Vec3 to = from.subtract(this.position()).multiply(1, 0, 1).normalize();
        return to.dot(this.forward()) > 0.35;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (this.isAlive() && this.friendly(source.getEntity() == null ? this : source.getEntity()) || !this.guards(source)) return super.hurtServer(level, source, amount);
        this.playSound(SoundEvents.SHIELD_BLOCK.value(), 1, 0.8F + this.random.nextFloat() * 0.3F);
        this.fx(FxKind.IMPACT, this.spot(0.6, 0, 1.1), 0.5, 8);
        this.strain += amount;
        boolean axe = source.isDirect() && source.getEntity() instanceof LivingEntity e && e.getSecondsToDisableBlocking() > 0;
        if (axe || this.strain > this.getMaxHealth() * 0.6F) {
            this.strain = 0;
            this.playSound(SoundEvents.SHIELD_BREAK.value(), 1, 0.8F);
            this.start(this.open);
        }
        if (source.getEntity() instanceof LivingEntity e && this.getTarget() == null && this.canAttack(e)) this.setTarget(e);
        return false;
    }
}
