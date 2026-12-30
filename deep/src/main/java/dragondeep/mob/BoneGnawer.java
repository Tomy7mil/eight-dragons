package dragondeep.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.Wrath;
import olympus.net.FxKind;

/** A beetle in plates of bone. From the front nothing much comes through; it runs over everything, and goes below to come up under somebody's feet. */
public class BoneGnawer extends DeepCreature {
    private Vec3 out = Vec3.ZERO;
    private boolean buried;

    public BoneGnawer(EntityType<? extends BoneGnawer> type, Level level) {
        super(type, level, "bone_gnawer", Theme.EARTH, new Voice(SoundEvents.SILVERFISH_AMBIENT, SoundEvents.TURTLE_HURT, SoundEvents.TURTLE_DEATH, 0.45F), false);
        this.act("bite").reach(2.4).aim(9).at(12, () -> this.cut(3, 0.55, 1.1, 0.6, -1));
        this.act("charge").range(4, 15).rest(130).weight(14).aim(15).at(2, () -> this.warnLane(16, 1.3, 16)).at(14, () -> this.playSound(SoundEvents.RAVAGER_ROAR, 1, 1.5F)).during(18, 44, t -> {
            Vec3 f = this.forward();
            this.setDeltaMovement(f.x * 0.55, this.getDeltaMovement().y, f.z * 0.55);
            this.syncVelocity = true;
            this.bump(1.4, 1.3);
            if (t % 4 == 0) this.dust(6);
            // a wall: its head rings, and so does ours
            if (this.horizontalCollision && t > 20) {
                this.interrupt();
                this.still(36);
                this.playSound(SoundEvents.SHIELD_BLOCK.value(), 1.4F, 0.5F);
                this.fx(FxKind.IMPACT, this.position().add(0, 1, 0), 1.6, 14);
            }
        });
        this.act("dive").range(5, 20).rest(260).weight(12).aim(0).at(4, () -> {
            this.playSound(SoundEvents.WARDEN_DIG, 1, 1.3F);
            this.dust(26);
        }).at(25, this::below);
    }

    /** Under the ground: where it comes up is seen before. */
    private void below() {
        LivingEntity prey = this.getTarget();
        this.stopAct();
        if (prey == null) {
            this.rise();
            return;
        }
        Vec3 at = Wrath.floor(this.level(), prey.position());
        if (this.footing(at) == null) at = this.position();
        this.out = at;
        this.setInvisible(true);
        this.buried = true;
        this.still(60);
        this.warnCircle(at, 2.4, 28);
        Vec3 to = at;
        olympus.Tasks.later((ServerLevel) this.level(), 24, () -> {
            this.setInvisible(false);
            this.buried = false;
            if (!this.isAlive()) return;
            this.teleportTo(to.x, to.y, to.z);
            this.rise();
            this.dust(30);
        });
        olympus.Tasks.later((ServerLevel) this.level(), 30, () -> {
            if (!this.isAlive()) return;
            this.playSound(SoundEvents.WARDEN_EMERGE, 1, 1.6F);
            this.fx(FxKind.IMPACT, this.out, 2.4, 16);
            for (LivingEntity e : Wrath.near(this, this.level(), this.out, 2.4, 2.4)) this.hit(e, 1.2, 0.3, 0.75);
        });
    }

    private void dust(int n) {
        BlockState below = this.level().getBlockState(BlockPos.containing(this.position().subtract(0, 0.5, 0)));
        if (this.level() instanceof ServerLevel level && !below.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, below), this.getX(), this.getY() + 0.2, this.getZ(), n, 0.7, 0.2, 0.7, 0.1);
    }

    /** What comes from the front strikes the plates. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (this.buried && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        Vec3 from = source.getSourcePosition();
        if (from != null && !source.is(DamageTypeTags.BYPASSES_ARMOR) && from.subtract(this.position()).multiply(1, 0, 1).normalize().dot(this.forward()) > 0.55 && !this.isStill()) {
            amount *= 0.45F;
            this.playSound(SoundEvents.SHIELD_BLOCK.value(), 0.7F, 1.4F);
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected float tread() {
        return 0.8F;
    }

    @Override
    protected float stride() {
        return 10;
    }
}
