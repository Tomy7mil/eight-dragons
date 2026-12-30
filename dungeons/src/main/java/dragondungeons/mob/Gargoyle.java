package dragondungeons.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.Wrath;
import olympus.net.FxKind;

/** One more statue, until somebody walks by. Then it flies, and falls on its prey with all its weight. */
public class Gargoyle extends Creature {
    private static final double NEAR = 6.5;
    private boolean awake, down;
    private Vec3 mark = Vec3.ZERO;

    public Gargoyle(EntityType<? extends Gargoyle> type, Level level) {
        super(type, level, "gargoyle", Theme.WIND, new Voice(SoundEvents.PHANTOM_AMBIENT, Noises.STONE, Noises.STONE, 0.6F), true);
        this.hover = 0.6;
        this.act("attack").reach(2).aim(8).at(9, () -> this.cut(2.4, 0.1, 1, 0.5, 2));
        this.act("dive").range(2.5, 16).rest(90).weight(16).aim(20).during(2, 14, _ -> this.setDeltaMovement(this.getDeltaMovement().multiply(0.7, 0, 0.7).add(0, this.roof() ? 0 : 0.24, 0))).at(14, () -> {
            LivingEntity prey = this.getTarget();
            this.down = false;
            this.mark = Wrath.floor(this.level(), prey == null ? this.position() : prey.position());
            this.warnCircle(this.mark, 2.4 * this.getScale(), 12);
            this.playSound(SoundEvents.PHANTOM_SWOOP, 2, 0.6F);
        }).during(20, 36, _ -> {
            if (this.down) {
                this.setDeltaMovement(0, -0.1, 0);
                return;
            }
            Vec3 to = this.mark.subtract(this.position());
            this.setDeltaMovement(to.normalize().scale(Math.min(1.15, to.length())));
            this.syncVelocity = true;
            if (to.length() > 1.3 && !this.onGround()) return;
            this.down = true;
            double r = 2.4 * this.getScale();
            this.fx(FxKind.SHOCKWAVE, this.position(), r + 0.6, 8);
            this.playSound(SoundEvents.MACE_SMASH_GROUND, 1, 0.8F);
            for (LivingEntity e : Wrath.near(this, this.level(), this.position(), r, 1.6)) this.hit(e, 1.4, 0.8, 0.4);
        });
        if (!level.isClientSide()) this.perch();
    }

    private boolean roof() {
        return !this.level().noCollision(this, this.getBoundingBox().move(0, 0.8, 0));
    }

    private void perch() {
        this.play("perch");
        this.still(Integer.MAX_VALUE);
    }

    private void wake() {
        this.awake = true;
        this.play("wake");
        this.still(Math.round(this.rig.move("wake").length));
        this.playSound(Noises.STONE, 2, 0.5F);
        this.fx(FxKind.IMPACT, this.position().add(0, 0.8, 0), 1.2, 14);
        for (Gargoyle g : this.level().getEntitiesOfClass(Gargoyle.class, this.getBoundingBox().inflate(5), g -> !g.awake)) if (g.awakes()) g.wake();
    }

    /** Not all of them at the same time. */
    private boolean awakes() {
        return this.random.nextInt(3) == 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.awake || !(this.level() instanceof ServerLevel level)) return;
        this.setDeltaMovement(0, this.onGround() ? 0 : -0.4, 0);
        this.setYRot(this.yHeadRot);
        Player near = this.tickCount % 5 == 0 ? level.getNearestPlayer(this, NEAR) : null;
        if (near == null || near.isCreative() || near.isSpectator() || !this.hasLineOfSight(near)) return;
        this.setTarget(near);
        this.wake();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!this.awake) {
            if (source.getEntity() instanceof LivingEntity) this.wake();
            amount *= 0.25F;
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public boolean isPushable() {
        return !"perch".equals(this.playing());
    }

    @Override
    public boolean isInvisibleTo(Player player) {
        return super.isInvisibleTo(player) || "perch".equals(this.playing());
    }

    @Override
    protected void doPush(Entity entity) {
        if (this.awake) super.doPush(entity);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("awake", this.awake);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.awake = input.getBooleanOr("awake", false);
        if (!this.awake) return;
        this.play(null);
        this.still(0);
    }
}
