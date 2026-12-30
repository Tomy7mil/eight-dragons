package dragondungeons.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import olympus.Theme;
import olympus.Wrath;
import olympus.net.FxKind;

/** A chest like the others, until somebody opens it. Then it has teeth. */
public class Mimic extends Creature {
    private boolean awake, landed;

    public Mimic(EntityType<? extends Mimic> type, Level level) {
        super(type, level, "mimic", Theme.EARTH, new Voice(SoundEvents.CHEST_LOCKED, Noises.WOOD, SoundEvents.CHEST_CLOSE, 0.7F), false);
        this.act("attack").reach(1.6).aim(9).at(11, () -> {
            this.cut(2.1, 0.2, 1, 0.3, -1);
            this.playSound(SoundEvents.CHEST_CLOSE, 1.4F, 0.6F);
        });
        Lash.on(this, this.act("tongue").range(2.6, 6).rest(80).weight(18), 6.5, 0.5, 11, 25);
        this.act("jump").range(2, 7).rest(90).aim(9).when(this::onGround).at(9, () -> {
            this.landed = false;
            this.pounce(0.75, 0.62);
            this.playSound(SoundEvents.CHEST_OPEN, 1.4F, 0.6F);
        }).during(12, 32, _ -> {
            if (this.landed || !this.onGround()) return;
            this.landed = true;
            double r = 2.2 * this.getScale();
            this.fx(FxKind.SHOCKWAVE, this.position(), r + 0.4, 7);
            this.playSound(SoundEvents.MACE_SMASH_GROUND, 0.8F, 1);
            for (LivingEntity e : Wrath.near(this, this.level(), this.position(), r, 1.3)) this.hit(e, 1.1, 0.6, 0.35);
        });
        if (!level.isClientSide()) this.close();
    }

    private void close() {
        this.play("closed");
        this.still(Integer.MAX_VALUE);
    }

    private void open(LivingEntity by) {
        this.awake = true;
        this.play("open");
        this.still(Math.round(this.rig.move("open").length));
        this.setTarget(by);
        this.playSound(SoundEvents.CHEST_OPEN, 1.4F, 0.5F);
        this.playSound(SoundEvents.RAVAGER_ROAR, 0.8F, 1.6F);
        if (by.distanceTo(this) < 3 && Wrath.canHit(this, by)) this.hit(by, 0.6, 0.7, 0.3);
    }

    public boolean disguised() {
        return "closed".equals(this.playing());
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.disguised() || player.isSpectator()) return super.mobInteract(player, hand);
        if (!this.level().isClientSide()) this.open(player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!this.awake && source.getEntity() instanceof LivingEntity by && !this.friendly(by)) this.open(by);
        return super.hurtServer(level, source, amount);
    }

    /** It stands like a block: neither turns nor lets itself be moved. */
    @Override
    public void tick() {
        super.tick();
        if (!this.disguised()) return;
        this.setDeltaMovement(0, this.onGround() ? 0 : -0.3, 0);
        float square = Math.round(this.getYRot() / 90) * 90;
        this.setYRot(square);
        this.yBodyRot = this.yBodyRotO = this.yHeadRot = this.yHeadRotO = square;
        this.setXRot(0);
    }

    @Override
    public boolean isPushable() {
        return !this.disguised() && super.isPushable();
    }

    @Override
    protected void doPush(Entity entity) {
        if (this.awake) super.doPush(entity);
    }

    @Override
    public boolean isInvisibleTo(Player player) {
        return super.isInvisibleTo(player) || this.disguised();
    }

    @Override
    public void playAmbientSound() {
        if (this.awake) super.playAmbientSound();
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
