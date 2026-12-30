package com.iafenvoy.iceandfire.render.dragon;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonPresence;
import com.iafenvoy.iceandfire.particle.breath.BreathStreams;
import com.iafenvoy.iceandfire.registry.IafSounds;
import com.iafenvoy.iceandfire.render.misc.Tremor;
import com.iafenvoy.uranus.animation.Animation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Joins a dragon of the world with its {@link DragonMotion}: what it does goes in, sounds and dust come out. */
public final class LivingDragon implements DragonPresence, DragonMotion.Floor, DragonMotion.Sounds {
    private final DragonBaseEntity dragon;
    private final DragonMotion.Body body = new DragonMotion.Body();
    public final DragonMotion motion = new DragonMotion(this.body, this, this);
    /** Has the last word on what the dragon does in this tick; for one that stands in for somebody else. */
    public java.util.function.Consumer<DragonMotion.Body> also;
    private int breathing, hurt;
    /** The mouth in the last frame that was drawn, and when that was. */
    private Vec3 mouth = Vec3.ZERO, ahead = Vec3.ZERO;
    private int seen = -100;

    private LivingDragon(DragonBaseEntity dragon) {
        this.dragon = dragon;
        // whoever comes to one that died long ago does not see it die again
        if (dragon.isModelDead() && dragon.tickCount < 3) dragon.modelDeadProgress = dragon.prevModelDeadProgress = 20;
        this.fill();
        this.motion.settle();
        if (dragon.getAgeInTicks() < 100 && dragon.tickCount < 3 && !dragon.isPassenger() && !dragon.isModelDead()) this.motion.hatch();
    }

    public static LivingDragon make(DragonBaseEntity dragon) {
        return new LivingDragon(dragon);
    }

    public static LivingDragon of(DragonBaseEntity dragon) {
        if (dragon.presence instanceof LivingDragon living) return living;
        LivingDragon living = new LivingDragon(dragon);
        dragon.presence = living;
        return living;
    }

    @Override
    public void tick() {
        this.fill();
        this.motion.tick();
        if (this.motion.shines()) BreathStreams.breathes(this);
        if (this.motion.smokes() && this.dragon.getRandom().nextInt(3) == 0) BreathStreams.fume(this.dragon.dragonType.name(), this.mouth(), this.body.size);
        else if (this.body.sleeping && this.dragon.getRandom().nextInt(70) == 0 && this.seenLately()) BreathStreams.fume(this.dragon.dragonType.name(), this.mouth(), this.body.size);
    }

    private boolean seenLately() {
        return Math.abs(this.dragon.tickCount - this.seen) < 4;
    }

    public DragonBaseEntity dragon() {
        return this.dragon;
    }

    /** Blocks for 16 units of the model: a third of a block for one out of the egg, ten for the oldest. */
    public float size() {
        return this.body.size;
    }

    private void fill() {
        DragonBaseEntity d = this.dragon;
        DragonMotion.Body b = this.body;
        b.x = d.getX();
        b.y = d.getY();
        b.z = d.getZ();
        b.yaw = d.yBodyRot;
        b.lookYaw = d.yHeadRot - d.yBodyRot;
        b.lookPitch = d.getXRot();
        b.pitch = d.getDragonPitch();
        b.size = d.getRenderSize() / 3 * d.getScale();
        b.id = d.getId();
        b.stage = d.getDragonStage();
        b.flying = d.isFlying();
        b.hovering = d.isHovering();
        b.onGround = d.onGround();
        b.shoulder = d.isPassenger() && d.getVehicle() instanceof Player;
        double deep = Math.max(d.getFluidHeight(FluidTags.WATER), d.getFluidHeight(FluidTags.LAVA));
        b.swimming = !b.flying && !b.hovering && !b.shoulder && deep > 0 && (!b.onGround || deep > d.getBbHeight() * 0.8);
        b.sitting = d.isOrderedToSit();
        b.sleeping = d.isSleeping();
        b.gliding = d.isGliding();
        b.tackling = d.isTackling();
        b.ridden = d.getControllingPassenger() != null;
        b.breathing = d.isBreathingFire();
        this.breathing = b.breathing ? this.breathing + 1 : 0;
        b.breathTicks = this.breathing;
        b.dead = d.isModelDead();
        b.hurt = d.hurtTime > this.hurt && !b.dead;
        this.hurt = d.hurtTime;
        b.act = act(d.getAnimation());
        b.actTick = d.getAnimationTick();
        if (this.also != null) this.also.accept(b);
    }

    private static DragonMotion.Act act(Animation a) {
        if (a == null || a == DragonBaseEntity.NO_ANIMATION) return DragonMotion.Act.NONE;
        if (a == DragonBaseEntity.ANIMATION_BITE) return DragonMotion.Act.BITE;
        if (a == DragonBaseEntity.ANIMATION_SHAKEPREY) return DragonMotion.Act.SHAKE;
        if (a == DragonBaseEntity.ANIMATION_TAILWHACK) return DragonMotion.Act.TAIL;
        if (a == DragonBaseEntity.ANIMATION_FIRECHARGE) return DragonMotion.Act.SPIT;
        if (a == DragonBaseEntity.ANIMATION_WINGBLAST) return DragonMotion.Act.BLAST;
        if (a == DragonBaseEntity.ANIMATION_ROAR) return DragonMotion.Act.ROAR;
        if (a == DragonBaseEntity.ANIMATION_EPIC_ROAR) return DragonMotion.Act.EPIC;
        if (a == DragonBaseEntity.ANIMATION_SPEAK) return DragonMotion.Act.SPEAK;
        if (a == DragonBaseEntity.ANIMATION_EAT) return DragonMotion.Act.EAT;
        if (a == DragonBaseEntity.ANIMATION_PET) return DragonMotion.Act.PET;
        return DragonMotion.Act.NONE;
    }

    @Override
    public float sight() {
        return this.motion.sight();
    }

    @Override
    public boolean shutsEyes() {
        return this.motion.shutsEyes();
    }

    // ---------------------------------------------------------------- the mouth

    void drawn(Vec3 mouth, Vec3 ahead) {
        this.mouth = mouth;
        this.ahead = ahead;
        this.seen = this.dragon.tickCount;
    }

    /** Where the mouth is on the screen, or where the server thinks when nobody has looked at the dragon lately. */
    @Override
    public Vec3 mouth() {
        return this.seenLately() ? this.mouth : this.dragon.getHeadPosition();
    }

    /** The way in which the head points. */
    public Vec3 ahead() {
        return this.seenLately() ? this.ahead : this.dragon.getViewVector(1);
    }

    // ---------------------------------------------------------------- floor

    private final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

    @Override
    public double under(double x, double y, double z, double reach) {
        Level level = this.dragon.level();
        int top = (int) Math.floor(y + Math.min(reach * 0.7, 6)), low = (int) Math.floor(y - Math.min(reach, 16));
        boolean open = false;
        for (int at = top + 1; at >= low; at--) {
            BlockState state = level.getBlockState(this.probe.set(x, at, z));
            VoxelShape shape = state.isAir() ? null : state.getCollisionShape(level, this.probe);
            boolean empty = shape == null || shape.isEmpty();
            if (!empty && open) return at + shape.max(Direction.Axis.Y);
            open = empty;
        }
        return Double.NaN;
    }

    // ---------------------------------------------------------------- what is heard and seen of it

    @Override
    public void flap(float strength) {
        DragonBaseEntity d = this.dragon;
        if (d.isSilent()) return;
        float volume = IafCommonConfig.INSTANCE.dragon.flapNoiseDistance.getValue().floatValue() * (0.55F + 0.45F * strength) * (d.getDragonStage() < 3 ? 0.4F + 0.2F * d.getDragonStage() : 1);
        d.level().playLocalSound(d.getX(), d.getY(), d.getZ(), IafSounds.DRAGON_FLIGHT.get(), d.getSoundSource(), volume, d.getVoicePitch() * (0.94F + d.getRandom().nextFloat() * 0.12F), false);
        // close to the ground the air of the wings throws up what lies there
        double floor = this.under(d.getX(), d.getY(), d.getZ(), this.body.size * 1.6);
        if (!Double.isNaN(floor) && d.getY() - floor < this.body.size * 1.5) this.dust(d.getX(), floor, d.getZ(), 1.6F * this.body.size, (int) (3 + this.body.size * 2 * strength), 0.16);
    }

    @Override
    public void step(double x, double y, double z, float weight) {
        if (this.body.size < 1.6F) return;
        this.dust(x, y, z, 0.25F * this.body.size, (int) Math.min(this.body.size * weight * 1.4F + 1, 16), 0.05);
    }

    @Override
    public void blast() {
        double r = Math.toRadians(this.dragon.yBodyRot);
        double way = this.body.size * 1.4;
        this.dust(this.dragon.getX() - Math.sin(r) * way, this.dragon.getY(), this.dragon.getZ() + Math.cos(r) * way, this.body.size * 1.3F, (int) (12 + this.body.size * 4), 0.35);
        this.dragon.level().playLocalSound(this.dragon.getX(), this.dragon.getY(), this.dragon.getZ(), IafSounds.DRAGON_FLIGHT.get(), this.dragon.getSoundSource(), 3, this.dragon.getVoicePitch() * 0.8F, false);
    }

    @Override
    public void crash(float force) {
        DragonBaseEntity d = this.dragon;
        float size = this.body.size;
        this.boom(force, 1);
        this.dust(d.getX(), d.getY(), d.getZ(), 1.7F * size, (int) Math.min(4 + size * 32 * force, 160), 0.22 + 0.16 * force);
        double floor = this.under(d.getX(), d.getY(), d.getZ(), size * 1.5 + 1);
        if (!Double.isNaN(floor)) BreathStreams.earth(d.getX(), floor, d.getZ(), 1.2F * size, this.soil(d.getX(), floor, d.getZ()), (int) (Math.min(5 + size * 12, 80) * Math.min(force, 1)), force);
        Tremor.at(d.position(), force * (0.5F + size * 0.28F), 10 + size * 7);
    }

    @Override
    public void thud(float force) {
        float size = this.body.size;
        this.boom(force * 0.6F, 1.25F);
        Vec3 at = this.mouth();
        this.dust(at.x, this.dragon.getY(), at.z, 0.6F * size, (int) Math.min(6 + size * 5 * force, 30), 0.12);
        Tremor.at(this.dragon.position(), force * (0.2F + size * 0.12F), 8 + size * 5);
    }

    @Override
    public void scuff(float speed) {
        DragonBaseEntity d = this.dragon;
        this.dust(d.getX(), d.getY(), d.getZ(), 1.3F * this.body.size, (int) Math.min(3 + this.body.size * 3 * speed * 4, 24), 0.1 + speed * 0.3);
        if (d.tickCount % 3 == 0) {
            this.earthy(0.5F + 0.12F * this.body.size, true);
        }
    }

    @Override
    public void splash(float force) {
        DragonBaseEntity d = this.dragon;
        float size = this.body.size;
        d.level().playLocalSound(d.getX(), d.getY(), d.getZ(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, d.getSoundSource(), 1 + 0.35F * size * force, 0.55F, false);
        double top = d.getY() + Math.max(d.getFluidHeight(FluidTags.WATER), 0.2);
        for (int i = 0; i < Math.min(30 + size * 40, 240); i++) {
            double a = d.getRandom().nextDouble() * Math.PI * 2, r = size * (0.3 + d.getRandom().nextDouble() * 1.4);
            d.level().addParticle(ParticleTypes.SPLASH, d.getX() + Math.cos(a) * r, top, d.getZ() + Math.sin(a) * r, Math.cos(a) * 0.3 * force, 0.4 * force, Math.sin(a) * 0.3 * force);
            if (i % 5 == 0) d.level().addParticle(ParticleTypes.CLOUD, d.getX() + Math.cos(a) * r, top + 0.1, d.getZ() + Math.sin(a) * r, Math.cos(a) * 0.12, 0.05 + 0.18 * force, Math.sin(a) * 0.12);
        }
    }

    @Override
    public void rest() {
        // of the smallest only bones remain, as always: a bit of dust when that happens
        DragonBaseEntity d = this.dragon;
        if (d.getDeathStage() >= d.getAgeInDays() / 10 && !d.isHatchling()) for (int i = 0; i < 10; i++)
            d.level().addParticle(ParticleTypes.POOF, d.getRandomX(1), d.getY() + 0.1, d.getRandomZ(1), 0, 0.02, 0);
    }

    /** A last bit of its own element on its lips. */
    @Override
    public void expire(float left) {
        if (this.dragon.getRandom().nextFloat() > 0.25F + 0.4F * left) return;
        Vec3 at = this.mouth(), way = this.ahead().scale(0.05 * left).add(0, 0.015, 0);
        ParticleOptions breath = this.dragon.createBreathParticle();
        if (breath != null && !this.dragon.dragonType.name().equals("fire") && !this.dragon.dragonType.name().equals("ice")) this.dragon.level().addParticle(breath, at.x, at.y, at.z, way.x, way.y, way.z);
        else BreathStreams.ember(this.dragon.dragonType.name(), at, way, this.body.size, left);
    }

    /** Deep and short, and the ground of the place in it. */
    private void boom(float force, float pitch) {
        DragonBaseEntity d = this.dragon;
        float size = this.body.size, volume = Math.min((0.5F + 0.3F * size) * (0.4F + force), 4), low = Math.clamp(0.85F - size * 0.05F, 0.5F, 0.85F) * pitch;
        d.level().playLocalSound(d.getX(), d.getY(), d.getZ(), SoundEvents.MACE_SMASH_GROUND_HEAVY, d.getSoundSource(), volume, low, false);
        this.earthy(volume * 0.7F, false);
    }

    /** The sound of the block below, slow and deep: grating, or breaking. */
    private void earthy(float volume, boolean slides) {
        DragonBaseEntity d = this.dragon;
        BlockState state = d.level().getBlockState(BlockPos.containing(d.getX(), d.getY() - 0.1, d.getZ()));
        if (state.isAir()) return;
        BlockSoundSet sounds = state.getSounds(d.level());
        (slides ? sounds.hitSound() : sounds.breakSound()).ifPresent(s -> d.level().playLocalSound(d.getX(), d.getY(), d.getZ(), s.value(), d.getSoundSource(), volume, 0.5F, false));
    }

    /** The colour of the ground, for the dust that comes out of it. */
    private int soil(double x, double floor, double z) {
        BlockPos at = BlockPos.containing(x, floor - 0.05, z);
        MapColor color = this.dragon.level().getBlockState(at).getMapColor(this.dragon.level(), at);
        // under the grass there is earth
        return (color == MapColor.GRASS || color == MapColor.PLANT ? MapColor.DIRT : color).col;
    }

    /** A ring of the ground that is there, thrown outwards. */
    private void dust(double x, double y, double z, float radius, int count, double push) {
        Level level = this.dragon.level();
        for (int i = 0; i < count; i++) {
            double a = level.getRandom().nextDouble() * Math.PI * 2, r = radius * (0.5 + level.getRandom().nextDouble() * 0.6);
            double px = x + Math.cos(a) * r, pz = z + Math.sin(a) * r;
            double floor = this.under(px, y + 0.5, pz, 2.5);
            if (Double.isNaN(floor)) continue;
            BlockState state = level.getBlockState(BlockPos.containing(px, floor - 0.05, pz));
            if (state.isAir()) continue;
            level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), px, floor + 0.1, pz, Math.cos(a) * push * 8, 0.12 + push * 2, Math.sin(a) * push * 8);
            // stones that are thrown up high
            if (push > 0.3 && i % 2 == 0) level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), px, floor + 0.3, pz, Math.cos(a) * push * 3, 0.35 + push * level.getRandom().nextDouble(), Math.sin(a) * push * 3);
            // (these clouds have one size, too big for the small ones)
            if (push > 0.1 && i % 3 == 0 && this.body.size > 1.2F) level.addParticle(ParticleTypes.POOF, px, floor + 0.15, pz, Math.cos(a) * push, 0.02, Math.sin(a) * push);
        }
    }
}
