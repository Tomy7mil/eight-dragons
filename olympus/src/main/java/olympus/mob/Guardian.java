package olympus.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;
import olympus.Sounds;
import olympus.Theme;
import olympus.Wrath;
import olympus.boss.Boss;
import olympus.entity.Missile;
import olympus.net.FxKind;
import olympus.net.Payloads;
import olympus.rig.RigMob;

import java.util.EnumSet;
import java.util.Locale;

/** The lesser creatures that keep the temples and the lairs. */
public class Guardian extends RigMob {
    public enum Kind {
        SATYR(Theme.EARTH, 30, 5, 2, 0.31, 0.7F, 2, 0x7A4C34, 0xE8D6B0, 9, 2.4F, false),
        HOPLITE(Theme.GOLD, 34, 6, 6, 0.26, 0.7F, 2, 0xE4D4B0, 0xB0702E, 9, 3.4F, false),
        HARPY(Theme.WIND, 24, 5, 0, 0.30, 0.8F, 1.7F, 0x9C6C48, 0xF0D2BA, 7, 2.2F, true),
        SHADE(Theme.SOUL, 26, 5, 0, 0.24, 0.7F, 2, 0x14141F, 0x3FE0D0, 8, 2.4F, true),
        EMPUSA(Theme.FIRE, 38, 6, 3, 0.30, 0.7F, 2, 0xF0D2BA, 0xFF6A18, 9, 2.4F, false),
        AUTOMATON(Theme.FIRE, 74, 10, 12, 0.21, 1.3F, 2.9F, 0xB0702E, 0x55A088, 14, 3, false),
        SPIDERLING(Theme.WEB, 16, 4, 0, 0.34, 1, 0.8F, 0x1A1824, 0xB88CF0, 5, 1.8F, false),
        // of the North: the ones who died in their beds, the ones who fell in battle, and the wolves of their lord
        HEL_DRAUGR(Theme.FROST, 40, 6, 7, 0.22, 0.75F, 2.1F, 0x4C6E80, 0x7E523E, 9, 2.8F, false), EINHERI(Theme.GOLD, 44, 7, 9, 0.28, 0.75F, 2.1F, 0xB83C26, 0xE4C274, 9, 2.8F, false), ODIN_WOLF(Theme.WISDOM, 60, 8, 4, 0.36, 1.2F, 1.7F, 0x4A505A, 0xFFC84A, 10, 2.4F, false);

        public final Theme theme;
        final float health, damage, armor, reach;
        final double speed;
        public final float width, height;
        public final int color, spots;
        /** tick of its move when the blow lands */
        final int blow;
        public final boolean flies;
        public DeferredHolder<EntityType<?>, EntityType<Guardian>> type;

        Kind(Theme theme, float health, float damage, float armor, double speed, float width, float height, int color, int spots, int blow, float reach, boolean flies) {
            this.theme = theme;
            this.health = health;
            this.damage = damage;
            this.armor = armor;
            this.speed = speed;
            this.width = width;
            this.height = height;
            this.color = color;
            this.spots = spots;
            this.blow = blow;
            this.reach = reach;
            this.flies = flies;
        }

        public String id() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    public final Kind kind;
    private int special;
    private boolean serving;

    public Guardian(EntityType<? extends Guardian> type, Level level, Kind kind) {
        super(type, level, kind.id());
        this.kind = kind;
        this.xpReward = kind == Kind.AUTOMATON ? 20 : kind == Kind.SPIDERLING ? 3 : 9;
        this.special = 60 + this.random.nextInt(60);
        this.setHealth(this.getMaxHealth());
        if (kind.flies) {
            this.moveControl = new FlyingMoveControl<>(this, 20, true);
            this.navigation = new FlyingPathNavigation(this, level);
            this.setNoGravity(true);
        }
    }

    /** Called by a boss: gives nothing when it dies and is forgotten when the world closes. */
    public void serve() {
        this.xpReward = 0;
        this.serving = true;
        this.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(48);
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return !this.serving && super.shouldDropLoot(level);
    }

    @Override
    public boolean shouldBeSaved() {
        return !this.serving && super.shouldBeSaved();
    }

    public static AttributeSupplier.Builder attributes(Kind kind) {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, kind.health).add(Attributes.ATTACK_DAMAGE, kind.damage).add(Attributes.ARMOR, kind.armor).add(Attributes.MOVEMENT_SPEED, kind.speed)
                .add(Attributes.FLYING_SPEED, 0.6).add(Attributes.FOLLOW_RANGE, 28).add(Attributes.KNOCKBACK_RESISTANCE, kind == Kind.AUTOMATON ? 1 : 0.1);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new Fight());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, Guardian.class, Boss.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Comes near, lifts its arm, and strikes a moment later; sometimes it does what only its kind can do. */
    private final class Fight extends Goal {
        private int swing = -1, rest, path;
        private boolean tricking;

        Fight() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return Guardian.this.getTarget() != null && Guardian.this.getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            this.swing = -1;
            Guardian.this.getNavigation().stop();
        }

        @Override
        public void tick() {
            Guardian me = Guardian.this;
            LivingEntity target = me.getTarget();
            if (target == null || !(me.level() instanceof ServerLevel level)) return;
            me.getLookControl().setLookAt(target, 30, 30);
            double far = Math.max(0, me.distanceTo(target) - target.getBbWidth() / 2);
            if (this.rest > 0) this.rest--;
            if (me.special > 0) me.special--;
            if (this.swing >= 0) {
                if (!me.kind.flies) me.getNavigation().stop();
                this.swing++;
                if (this.swing == me.kind.blow) {
                    if (this.tricking) me.trick(level, target);
                    else me.blow(level);
                }
                if (this.swing > me.kind.blow + 9) {
                    this.swing = -1;
                    this.rest = 14 + me.random.nextInt(14);
                }
                return;
            }
            boolean trick = me.special <= 0 && me.canTrick(far) && me.hasLineOfSight(target);
            if (this.rest == 0 && (trick || far < me.kind.reach)) {
                this.swing = 0;
                this.tricking = trick;
                if (trick) me.special = 110 + me.random.nextInt(80);
                me.play(trick ? "trick" : "attack");
                me.playSound(me.getAmbientSound(), 1, 1.2F);
                return;
            }
            if (--this.path <= 0) {
                this.path = 6;
                double up = me.kind == Kind.HARPY ? this.rest > 0 || me.special < 30 ? 4 : 0.8 : me.kind == Kind.SHADE ? 0.4 : 0;
                if (far > me.kind.reach * 0.7 || up > 1) me.getNavigation().moveTo(target.getX(), target.getY() + up, target.getZ(), 1.1);
                else me.getNavigation().stop();
            }
        }
    }

    private void blow(ServerLevel level) {
        Vec3 f = Vec3.directionFromRotation(0, this.yHeadRot);
        for (LivingEntity e : Wrath.near(this, level, this.position(), this.kind.reach + 0.6, this.getBbHeight() + 1)) {
            Vec3 to = e.position().subtract(this.position()).multiply(1, 0, 1);
            if (to.lengthSqr() > 0.6 && to.normalize().dot(f) < 0.3) continue;
            if (!Wrath.hit(this.kind.theme, this, this, e, (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE), 0.45, 0.2)) continue;
            switch (this.kind) {
                case SHADE -> e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80), this);
                case EMPUSA -> e.igniteForSeconds(3);
                case SPIDERLING -> e.addEffect(new MobEffectInstance(MobEffects.POISON, 60), this);
                case HEL_DRAUGR -> e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1), this);
                default -> {
                }
            }
        }
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, this.kind == Kind.AUTOMATON ? 0.6F : 1.1F);
    }

    private boolean canTrick(double far) {
        return switch (this.kind) {
            case SATYR, SPIDERLING, ODIN_WOLF -> far > 3 && far < 9 && this.onGround();
            case HOPLITE, EINHERI, HEL_DRAUGR -> far > 6 && far < 18;
            case HARPY -> far > 4 && far < 18;
            case SHADE, EMPUSA -> far > 4 && far < 16;
            case AUTOMATON -> far < 6;
        };
    }

    private void trick(ServerLevel level, LivingEntity target) {
        float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        Vec3 from = this.position().add(0, this.getBbHeight() * 0.7, 0), to = target.getBoundingBox().getCenter();
        Vec3 d = to.subtract(from).normalize();
        switch (this.kind) {
            // butts with its horns, or jumps at the neck
            case SATYR, SPIDERLING, ODIN_WOLF -> {
                Vec3 flat = to.subtract(from).multiply(1, 0, 1);
                this.setDeltaMovement(flat.normalize().scale(Math.min(1.25, 0.25 + flat.length() * 0.13)).add(0, 0.42, 0));
                this.syncVelocity = true;
                this.leaping = 16;
            }
            case HOPLITE -> Missile.shoot(this, Missile.Kind.SPEAR, this.kind.theme, from, d.add(0, 0.04, 0).scale(1.25), damage).stick(60);
            // an axe that turns in the air
            case EINHERI, HEL_DRAUGR -> Missile.shoot(this, Missile.Kind.AXE, this.kind.theme, from, d.add(0, 0.05, 0).scale(1.05), damage).skin("north_axe").scale(1);
            case HARPY -> {
                for (int i = -1; i <= 1; i++) Missile.shoot(this, Missile.Kind.FEATHER, this.kind.theme, from, d.yRot(i * 0.16F).scale(0.95), damage * 0.7F);
            }
            case SHADE -> Missile.shoot(this, Missile.Kind.SKULL, this.kind.theme, from, d.scale(0.42), damage).seek(target, 0.09).scale(0.8F);
            // vanishes in a flame and comes out behind
            case EMPUSA -> {
                Payloads.fx(level, FxKind.IMPACT, this.kind.theme, this.position().add(0, 1, 0), 1.2F, 12);
                Vec3 behind = Wrath.floor(level, target.position().subtract(Vec3.directionFromRotation(0, target.getYRot()).scale(2)));
                if (level.noCollision(this, this.getDimensions(this.getPose()).makeBoundingBox(behind))) this.teleportTo(behind.x, behind.y, behind.z);
                Payloads.fx(level, FxKind.IMPACT, this.kind.theme, this.position().add(0, 1, 0), 1.6F, 14);
                this.playSound(SoundEvents.FIRECHARGE_USE, 1, 0.9F);
                for (LivingEntity e : Wrath.near(this, level, this.position(), 2.6, 3)) if (Wrath.hit(this.kind.theme, this, this, e, damage * 0.8F, 0.3, 0.2)) e.igniteForSeconds(4);
            }
            case AUTOMATON -> {
                Vec3 at = this.position().add(Vec3.directionFromRotation(0, this.yBodyRot).scale(1.4));
                Payloads.fx(level, FxKind.SHOCKWAVE, this.kind.theme, at, 5, 8);
                this.playSound(SoundEvents.ANVIL_LAND, 1, 0.5F);
                for (LivingEntity e : Wrath.near(this, level, at, 5, 1.2)) if (e.onGround()) Wrath.hit(this.kind.theme, this, this, e, damage, 0.6, 0.55);
            }
        }
    }

    private int leaping;

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.leaping > 0 && --this.leaping > 0) for (LivingEntity e : Wrath.near(this, level, this.position(), this.getBbWidth() * 0.5 + 0.5, this.getBbHeight())) {
            Wrath.hit(this.kind.theme, this, this, e, (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.2F, 0.8, 0.35);
            this.leaping = 0;
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.getEntity() instanceof RigMob || this.kind.flies && source.is(DamageTypeTags.IS_FALL)) return false;
        // the shield of the hoplite covers its front while it is not striking
        if ((this.kind == Kind.HOPLITE || this.kind == Kind.EINHERI || this.kind == Kind.HEL_DRAUGR) && source.getSourcePosition() != null && !"attack".equals(this.playing())) {
            Vec3 to = source.getSourcePosition().subtract(this.position()).multiply(1, 0, 1).normalize();
            if (to.dot(Vec3.directionFromRotation(0, this.yBodyRot)) > 0.45) {
                this.playSound(SoundEvents.SHIELD_BLOCK.value(), 0.8F, 1.1F);
                if (source.is(DamageTypeTags.IS_PROJECTILE)) return false;
                amount *= 0.5F;
            }
        }
        if (this.kind == Kind.AUTOMATON && source.is(DamageTypeTags.IS_PROJECTILE)) amount *= 0.4F;
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected void tickDeath() {
        if (this.deathTime == 0 && !this.level().isClientSide()) this.play("death");
        this.deathTime++;
        if (this.deathTime < 24 || !(this.level() instanceof ServerLevel level) || this.isRemoved()) return;
        Payloads.fx(level, FxKind.IMPACT, this.kind.theme, this.position().add(0, 0.5, 0), 1.2F, 14);
        this.remove(RemovalReason.KILLED);
    }

    @Override
    public boolean causeFallDamage(double distance, float factor, DamageSource source) {
        return !this.kind.flies && super.causeFallDamage(distance, factor, source);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return switch (this.kind) {
            case SATYR -> SoundEvents.GOAT_AMBIENT;
            case HOPLITE -> SoundEvents.SKELETON_AMBIENT;
            case HARPY -> SoundEvents.PHANTOM_AMBIENT;
            case SHADE -> SoundEvents.VEX_AMBIENT;
            case EMPUSA -> SoundEvents.WITCH_AMBIENT;
            case AUTOMATON -> SoundEvents.IRON_GOLEM_REPAIR;
            case SPIDERLING -> SoundEvents.SPIDER_AMBIENT;
            case HEL_DRAUGR -> SoundEvents.STRAY_AMBIENT;
            case EINHERI -> SoundEvents.VINDICATOR_AMBIENT;
            case ODIN_WOLF -> Sounds.HOWL;
        };
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (this.kind == Kind.AUTOMATON ? 0.5F : this.kind == Kind.SATYR ? 0.8F : 1);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return switch (this.kind) {
            case SATYR -> SoundEvents.GOAT_HURT;
            case HOPLITE -> SoundEvents.SKELETON_HURT;
            case HARPY -> SoundEvents.PHANTOM_HURT;
            case SHADE -> SoundEvents.VEX_HURT;
            case EMPUSA -> SoundEvents.WITCH_HURT;
            case AUTOMATON -> SoundEvents.IRON_GOLEM_HURT;
            case SPIDERLING -> SoundEvents.SPIDER_HURT;
            case HEL_DRAUGR -> SoundEvents.STRAY_HURT;
            case EINHERI -> SoundEvents.VINDICATOR_HURT;
            case ODIN_WOLF -> Sounds.WHINE;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (this.kind) {
            case SATYR -> SoundEvents.GOAT_DEATH;
            case HOPLITE -> SoundEvents.SKELETON_DEATH;
            case HARPY -> SoundEvents.PHANTOM_DEATH;
            case SHADE -> SoundEvents.VEX_DEATH;
            case EMPUSA -> SoundEvents.WITCH_DEATH;
            case AUTOMATON -> SoundEvents.IRON_GOLEM_DEATH;
            case SPIDERLING -> SoundEvents.SPIDER_DEATH;
            case HEL_DRAUGR -> SoundEvents.STRAY_DEATH;
            case EINHERI -> SoundEvents.VINDICATOR_DEATH;
            case ODIN_WOLF -> Sounds.WHINE;
        };
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (this.kind == Kind.AUTOMATON) this.playSound(SoundEvents.IRON_GOLEM_STEP, 1, 0.7F);
        else super.playStepSound(pos, state);
    }
}
