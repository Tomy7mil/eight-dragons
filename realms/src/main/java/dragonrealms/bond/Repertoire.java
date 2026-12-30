package dragonrealms.bond;

import dragonrealms.people.Act;
import dragonrealms.people.Folks;
import dragonrealms.realm.Faith;
import dragonrealms.saga.Arcana;
import dragonrealms.saga.Gift;
import dragonrealms.saga.Knack;
import dragonrealms.saga.Saga;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.animal.wolf.WolfVariants;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What somebody at the side of a player can do besides the feats of their tree ({@link dragonrealms.saga.Feats}): the {@link Gift} of their trade, what they wear if it has to be used, and the
 * strokes of a master at work. One at a time, always with a sign before it, never on anybody but enemies, and only what the player has not told them to leave.
 */
public final class Repertoire {
    /** what everybody at the side of a player knows without having learnt it */
    public static final String ROLL = "own:roll", LEAP = "own:leap";
    private static final String FLEETING = "dragon_heroes.fleeting";

    /** marked by a hunter: until when, and how much more it takes */
    private record Marked(long until, float more) {
    }

    private static final Map<LivingEntity, Marked> MARKS = new java.util.WeakHashMap<>();

    private final Companion who;
    private final Map<String, Integer> ready = new HashMap<>();
    @Nullable
    private Gift now;
    /** the relic that is about to be used */
    @Nullable
    private String relic;
    private int since, rank, calm, ember;
    private float heat;
    @Nullable
    private LivingEntity target;
    private Vec3 spot = Vec3.ZERO;
    private final Set<LivingEntity> hit = new HashSet<>();

    Repertoire(Companion who) {
        this.who = who;
    }

    static void clear() {
        MARKS.clear();
    }

    private Saga saga() {
        return this.who.saga();
    }

    /** Ticks until it can be done again. */
    public int left(String what) {
        return Math.max(0, this.ready.getOrDefault(what, 0) - this.who.tickCount);
    }

    public boolean busy() {
        return this.now != null || this.relic != null;
    }

    void stop() {
        if (!this.busy()) return;
        this.now = null;
        this.relic = null;
        this.target = null;
        if (this.who.act() == Act.CAST || this.who.act() == Act.CHEER) this.who.act(Act.IDLE);
    }

    private boolean may(String what) {
        return this.left(what) == 0 && this.saga().on(what);
    }

    private void done(String what, int seconds) {
        this.ready.put(what, this.who.tickCount + seconds * 20 + this.who.getRandom().nextInt(60));
        this.who.shows(what);
    }

    // ---- in a fight

    /** @return whether this tick belongs to it, and nothing else may be done */
    boolean tick(ServerLevel level, LivingEntity target, double gap, boolean seen) {
        int t = this.who.tickCount;
        if (this.now != null) {
            if (!this.run(level)) this.end();
            return true;
        }
        if (this.relic != null) {
            this.who.act(Act.CAST);
            if (this.target != null) this.who.lookAt(this.target, 60, 60);
            if (t % 2 == 0) level.sendParticles(ParticleTypes.ENCHANT, this.who.getX(), this.who.getY(0.8), this.who.getZ(), 3, 0.4, 0.4, 0.4, 0.02);
            if (++this.since < 9) return true;
            if (this.target != null && this.target.isAlive()) this.who.lookAt(this.target, 180, 90);
            if (Worn.use(this.who, this.relic)) this.who.shows("relic:" + this.relic);
            this.end();
            return true;
        }
        if (t < this.calm || (t + this.who.getId()) % 7 != 0 || this.who.isUsingItem() && this.who.getUsedItemHand() == InteractionHand.MAIN_HAND) return false;
        Gift gift = Gift.of(this.who.guise().job());
        int rank = Gift.rank(this.saga().level());
        if (rank > 0 && this.may("gift:" + gift.id()) && this.fits(level, gift, target, gap, seen)) {
            this.begin(level, gift, rank, target);
            return true;
        }
        String worn = Arms.RELICS ? Worn.fits(this, level, target, gap, seen) : null;
        if (worn == null) return false;
        this.relic = worn;
        this.target = target;
        this.since = 0;
        this.who.stopUsingItem();
        this.who.getNavigation().stop();
        return true;
    }

    private void end() {
        // a while for the others, and to get the breath back
        this.calm = this.who.tickCount + 90 + this.who.getRandom().nextInt(50);
        this.stop();
    }

    private boolean fits(ServerLevel level, Gift gift, LivingEntity t, double gap, boolean seen) {
        Companion w = this.who;
        boolean flat = Math.abs(t.getY() - w.getY()) < 1.5;
        return switch (gift) {
            case SLAM -> seen && flat && gap > 2.2 && gap < 7.5 && w.onGround() && !w.isInWater() && Ground.floor(level, t.position(), 1) != null && Ground.clear(level, w, t.position()) && !dragonrealms.saga.Arm.of(w.getMainHandItem()).far();
            case BANNER -> this.friends(level, 8).size() > 1 && (t.getMaxHealth() > 60 || this.foes(level, w.position(), 10).size() > 1);
            case MARK -> seen && gap < 24 && t.getMaxHealth() > 24 && !marked(t);
            case SURGE -> gap < 3.5 || this.foes(level, w.position(), 4).size() > 1;
            case PRAYER -> this.weak(level, 10, 0.55F);
            case EMBER -> gap < 5 && t.getMaxHealth() > 24;
            case ROCKFALL -> seen && gap > 2 && gap < 13 && (t.getMaxHealth() > 30 || this.foes(level, t.position(), 3).size() > 1);
            case FEAST -> this.weak(level, 9, 0.6F);
            case WOLVES -> w.lead() != null && gap < 18 && t.getMaxHealth() > 15;
            case SHADOWS -> seen && flat && gap > 1 && gap < 9;
            case WIND -> share(w) < 0.5F || this.weak(level, 7, 0.4F);
        };
    }

    private void begin(ServerLevel level, Gift gift, int rank, @Nullable LivingEntity target) {
        Companion w = this.who;
        this.now = gift;
        this.rank = rank;
        this.target = target;
        this.since = 0;
        this.hit.clear();
        this.spot = target == null ? w.position() : target.position();
        this.done("gift:" + gift.id(), gift.rest);
        w.stopUsingItem();
        w.getNavigation().stop();
        Folks.shout(w);
        switch (gift) {
            case SLAM -> {
                this.ring(level, this.spot, 2.8, RED);
                Dangers.tell(level, this.spot, 3.2, 22, w);
                this.sound(SoundEvents.ARMOR_EQUIP_IRON.value(), 1, 0.7F);
            }
            case ROCKFALL -> {
                this.ring(level, this.spot, 2.6, RED);
                Dangers.tell(level, this.spot, 3, 26, w);
                this.sound(SoundEvents.POINTED_DRIPSTONE_LAND, 1.3F, 0.6F);
            }
            case SURGE -> {
                if (Arms.MAGIC) Arcana.sign(level, w, w.position(), 4.4, 44, false);
                Dangers.tell(level, w.position(), 4.4, 40, w);
            }
            case WOLVES -> level.playSound(null, w, dragonheroes.Chimes.WHISTLE, SoundSource.NEUTRAL, 0.9F, 1);
            case BANNER -> this.sound(SoundEvents.RAID_HORN.value(), 0.25F, 1.2F);
            case SHADOWS -> this.sound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 0.6F, 1.5F);
            default -> {
            }
        }
    }

    /** @return whether it goes on */
    private boolean run(ServerLevel level) {
        Companion w = this.who;
        LivingEntity t = this.target;
        int wait = switch (this.now) {
            case SLAM -> 12;
            case ROCKFALL -> 22;
            case SURGE -> 16;
            case SHADOWS, MARK -> 9;
            default -> 14;
        }, at = this.since++ - wait;
        if (!w.awake()) return false;
        if (t != null && t.isAlive() && (this.now != Gift.SLAM || at < 0)) {
            w.getLookControl().setLookAt(t, 40, 40);
            w.turn(t.position(), 25);
        }
        if (at < 0) {
            if (this.now != Gift.SLAM && this.now != Gift.SHADOWS) w.act(this.now == Gift.BANNER || this.now == Gift.FEAST ? Act.CHEER : Act.CAST);
            if (at % 5 == 0) switch (this.now) {
                case SLAM -> this.ring(level, this.spot, 2.8, RED);
                case ROCKFALL -> {
                    this.ring(level, this.spot, 2.6, RED);
                    level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.STONE.defaultBlockState()), this.spot.x, this.spot.y + 5, this.spot.z, 6, 1.3, 0.2, 1.3, 0);
                }
                case MARK, SHADOWS -> level.sendParticles(ParticleTypes.CRIT, w.getX(), w.getY(0.7), w.getZ(), 3, 0.3, 0.2, 0.3, 0.1);
                default -> level.sendParticles(this.light(), w.getX(), w.getY(0.9), w.getZ(), 4, 0.4, 0.5, 0.4, 0.02);
            }
            return true;
        }
        boolean on = switch (this.now) {
            case SLAM -> this.slam(level, at);
            case SURGE -> this.surge(level, at);
            case SHADOWS -> this.shadows(level, at);
            default -> {
                this.once(level, t);
                yield false;
            }
        };
        if (!on) w.act(Act.IDLE);
        return on;
    }

    /** What is over in a moment. */
    private void once(ServerLevel level, @Nullable LivingEntity t) {
        Companion w = this.who;
        int r = this.rank;
        switch (this.now) {
            case BANNER -> {
                for (LivingEntity e : this.friends(level, 9)) {
                    e.addEffect(new MobEffectInstance(MobEffects.STRENGTH, (5 + r) * 20, 0, false, false, true), w);
                    e.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, (5 + r) * 20, 0, false, false, true), w);
                    level.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY(0.5), e.getZ(), 6, 0.4, 0.6, 0.4, 0.03);
                }
                this.ring(level, w.position(), 4, ParticleTypes.END_ROD);
            }
            case MARK -> {
                if (t == null || !t.isAlive()) return;
                float more = (0.08F + 0.02F * r) * (Reflex.boss(t) ? 0.5F : 1);
                MARKS.put(t, new Marked(level.getGameTime() + 160 + 20 * r, more));
                t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160 + 20 * r, 0, false, false), w);
                this.ring(level, t.position(), t.getBbWidth() / 2 + 0.6, RED);
                this.sound(SoundEvents.SPYGLASS_USE, 1.2F, 0.8F);
            }
            case PRAYER -> {
                for (LivingEntity e : this.friends(level, 10)) {
                    e.heal(e.getMaxHealth() * (0.12F + 0.02F * r));
                    this.cleanse(e);
                    level.sendParticles(ParticleTypes.HEART, e.getX(), e.getY(1.1), e.getZ(), 3, 0.3, 0.2, 0.3, 0);
                }
                this.ring(level, w.position(), 5, this.light());
                this.sound(SoundEvents.BEACON_ACTIVATE, 0.7F, 1.7F);
            }
            case EMBER -> {
                this.ember = w.tickCount + 160 + 20 * r;
                this.heat = 0.12F + 0.02F * r;
                for (LivingEntity e : this.friends(level, 6)) mend(e, 0.01F + 0.005F * r);
                level.sendParticles(ParticleTypes.LAVA, w.getX(), w.getY(0.7), w.getZ(), 8, 0.3, 0.3, 0.3, 0);
                this.sound(SoundEvents.FIRECHARGE_USE, 0.8F, 0.7F);
            }
            case ROCKFALL -> {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()), this.spot.x, this.spot.y + 0.6, this.spot.z, 70, 1.4, 0.5, 1.4, 0.15);
                level.playSound(null, this.spot.x, this.spot.y, this.spot.z, SoundEvents.MACE_SMASH_GROUND, SoundSource.NEUTRAL, 1, 0.7F);
                for (LivingEntity e : this.foes(level, this.spot, 2.8)) if (this.strike(level, e, 0.8F + 0.1F * r)) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1), w);
            }
            case FEAST -> this.feast(level);
            case WOLVES -> {
                ServerPlayer lead = w.lead();
                if (lead != null) for (int i = 0, n = r >= 4 ? 3 : 2; i < n; i++) wolf(level, lead, w, i * Math.PI * 2 / n, t);
            }
            case WIND -> {
                w.heal(w.getMaxHealth() * (0.2F + 0.03F * r));
                for (LivingEntity e : this.friends(level, 8)) {
                    this.cleanse(e);
                    e.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 0, false, false, true), w);
                    level.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY(0.3), e.getZ(), 6, 0.3, 0.2, 0.3, 0.03);
                }
                this.sound(SoundEvents.BREEZE_JUMP, 0.8F, 1.3F);
            }
            default -> {
            }
        }
    }

    private void feast(ServerLevel level) {
        for (LivingEntity e : this.friends(level, 9)) {
            e.heal(e.getMaxHealth() * (0.1F + 0.02F * this.rank));
            if (e.getAbsorptionAmount() <= 0) e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 0, false, false, true), this.who);
            if (e instanceof ServerPlayer player) player.getFoodData().eat(3 + this.rank, 0.4F);
            level.sendParticles(ParticleTypes.HEART, e.getX(), e.getY(1.1), e.getZ(), 3, 0.3, 0.2, 0.3, 0);
        }
        this.sound(SoundEvents.PLAYER_BURP, 0.5F, 1);
        this.sound(SoundEvents.CAMPFIRE_CRACKLE, 1.2F, 1);
    }

    private void cleanse(LivingEntity e) {
        for (var bad : List.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.SLOWNESS, MobEffects.WEAKNESS, MobEffects.BLINDNESS)) e.removeEffect(bad);
    }

    /** Up, and down on them with everything. */
    private boolean slam(ServerLevel level, int at) {
        Companion w = this.who;
        if (at == 0) {
            Vec3 way = this.spot.subtract(w.position()).horizontal();
            double far = Math.max(0, way.length() - 0.8);
            Vec3 go = way.normalize().scale(Math.min(0.62, far / 11));
            w.setOnGround(false);
            w.setDeltaMovement(go.x, 0.5, go.z);
            w.syncVelocity = true;
            this.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 0.6F);
            return true;
        }
        if (at < 4 || !w.onGround() && at < 22) {
            // the air does not slow down who has jumped with a purpose
            Vec3 way = this.spot.subtract(w.position()).horizontal(), v = w.getDeltaMovement();
            if (way.length() > 0.8) w.setDeltaMovement(way.normalize().x * Math.min(0.5, way.length() / 6), v.y, way.normalize().z * Math.min(0.5, way.length() / 6));
            w.resetFallDistance();
            return true;
        }
        w.swingForAttack(InteractionHand.MAIN_HAND);
        BlockState floor = level.getBlockState(w.blockPosition().below());
        if (!floor.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), w.getX(), w.getY() + 0.2, w.getZ(), 40, 1.3, 0.1, 1.3, 0.1);
        level.playSound(null, w, SoundEvents.MACE_SMASH_GROUND, SoundSource.NEUTRAL, 0.9F, 0.9F);
        for (LivingEntity e : this.foes(level, w.position(), 3)) if (this.strike(level, e, 0.7F + 0.1F * this.rank)) {
            Vec3 away = e.position().subtract(w.position()).horizontal().normalize().scale(0.4 * Math.max(0, 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)));
            e.push(away.x, 0.15, away.z);
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 + 6 * this.rank, 1), w);
        }
        return false;
    }

    private boolean surge(ServerLevel level, int at) {
        if (at % 12 != 0) return at < 24;
        float much = (0.3F + 0.04F * this.rank) * (float) Math.max(this.who.getAttributeValue(Attributes.ATTACK_DAMAGE), this.who.might() * 2);
        if (Arms.MAGIC) Arcana.nova(level, this.who, much, 4.4);
        else for (LivingEntity e : this.foes(level, this.who.position(), 4.4)) e.hurtServer(level, level.damageSources().indirectMagic(this.who, this.who), much);
        if (at == 0 && this.who.getAbsorptionAmount() <= 0) this.who.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, this.rank / 3, false, false, true));
        return at < 24;
    }

    private boolean shadows(ServerLevel level, int at) {
        Companion w = this.who;
        if (at != 0 && at != 10) return at < 10;
        LivingEntity t = at == 0 ? this.target : this.foes(level, w.position(), 7).stream().filter(e -> !this.hit.contains(e) && w.hasLineOfSight(e)).findFirst().orElse(this.target);
        if (t == null || !t.isAlive()) return false;
        Vec3 behind = Ground.floor(level, t.position().subtract(Vec3.directionFromRotation(0, t.getYRot()).scale(1.3 + t.getBbWidth() / 2)), 1);
        if (behind == null || !w.hasLineOfSight(t)) return at < 10;
        level.sendParticles(ParticleTypes.LARGE_SMOKE, w.getX(), w.getY(0.5), w.getZ(), 14, 0.3, 0.6, 0.3, 0.01);
        w.snapTo(behind.x, behind.y, behind.z, w.yawTo(t.position()), 0);
        w.needsSync = true;
        w.stride.stop();
        level.playSound(null, w, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.NEUTRAL, 0.8F, 1.4F);
        w.swingForAttack(InteractionHand.MAIN_HAND);
        this.strike(level, t, 0.9F + 0.1F * this.rank);
        return at < 10;
    }

    /** Friends of the road, for a while. They belong to the player: whom these two leave alone they leave alone, too. */
    private static void wolf(ServerLevel level, ServerPlayer lead, Companion who, double angle, @Nullable LivingEntity foe) {
        Wolf wolf = EntityTypes.WOLF.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (wolf == null) return;
        Vec3 at = Ground.floor(level, who.position().add(Math.cos(angle) * 1.8, 0, Math.sin(angle) * 1.8), 2);
        if (at == null) at = who.position();
        int level_ = who.saga().level();
        wolf.snapTo(at.x, at.y, at.z, who.getYRot(), 0);
        wolf.tame(lead);
        wolf.setOrderedToSit(false);
        level.registryAccess().lookupOrThrow(Registries.WOLF_VARIANT).get(WolfVariants.SNOWY).ifPresent(v -> wolf.setComponent(DataComponents.WOLF_VARIANT, v));
        wolf.setCustomName(Component.translatable("entity.dragon_heroes.spirit_wolf"));
        wolf.getAttribute(Attributes.MAX_HEALTH).setBaseValue(16 + level_ * 0.5);
        wolf.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(3 + level_ * 0.09);
        wolf.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.38);
        wolf.setHealth(wolf.getMaxHealth());
        // Heroes of Dragon lets them go again
        wolf.getPersistentData().putLong(FLEETING, level.getGameTime() + 400);
        wolf.addEffect(new MobEffectInstance(MobEffects.GLOWING, 420, 0, false, false));
        level.addFreshEntity(wolf);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, wolf.getX(), wolf.getY(0.5), wolf.getZ(), 14, 0.3, 0.4, 0.3, 0.04);
        if (foe != null && foe.isAlive() && who.battle.foe(foe)) wolf.setTarget(foe);
    }

    // ---- what goes on afterwards

    /** What the glowing metal and the mark make of a blow. */
    float power(LivingEntity target) {
        return this.who.tickCount < this.ember ? 1 + this.heat : 1;
    }

    /** A blow of theirs has done something. */
    void struck(ServerLevel level, LivingEntity target) {
        if (this.who.tickCount >= this.ember) return;
        target.igniteForSeconds(3);
        level.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY(0.6), target.getZ(), 6, 0.2, 0.3, 0.2, 0.02);
    }

    private static boolean marked(LivingEntity target) {
        Marked mark = MARKS.get(target);
        return mark != null && mark.until > target.level().getGameTime();
    }

    /** How much more somebody takes who is marked, from a player or from those who go with one. */
    static float marked(LivingEntity target, net.minecraft.world.entity.@Nullable Entity by) {
        if (MARKS.isEmpty() || !(by instanceof ServerPlayer || by instanceof Companion c && !c.wild()) || !marked(target)) return 1;
        return 1 + MARKS.get(target).more;
    }

    // ---- in peace

    /** Every second while there is nobody to fight. */
    void rest(ServerLevel level, @Nullable ServerPlayer lead) {
        if (lead == null || this.who.wild() || lead.distanceToSqr(this.who) > 100) return;
        this.stop();
        Saga saga = this.saga();
        int rank = Gift.rank(saga.level());
        if (rank > 0 && Gift.of(this.who.guise().job()) == Gift.FEAST && this.may("gift:feast") && (lead.getFoodData().getFoodLevel() <= 10 || share(lead) < 0.4F)) {
            this.rank = rank;
            this.done("gift:feast", Gift.FEAST.rest);
            this.who.swingForAttack(InteractionHand.MAIN_HAND);
            this.feast(level);
            return;
        }
        int mender = saga.rank(Knack.MENDER);
        if (mender > 0 && this.may("knack:mender")) {
            boolean any = false;
            for (LivingEntity e : this.friends(level, 8)) any |= mend(e, 0.02F * mender);
            if (!any) {
                this.ready.put("knack:mender", this.who.tickCount + 200);
                return;
            }
            this.done("knack:mender", Knack.MENDER.rest());
            this.who.swingForAttack(InteractionHand.MAIN_HAND);
            this.sound(SoundEvents.SMITHING_TABLE_USE, 0.5F, 1.2F);
        }
    }

    /** The one thing that they wear or hold that is worn the most gets better by some share of the whole. */
    private static boolean mend(LivingEntity e, float share) {
        ItemStack worst = ItemStack.EMPTY;
        float most = 0.02F;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = e.getItemBySlot(slot);
            if (!stack.isDamageableItem() || e.isUsingItem() && e.getUseItem() == stack) continue;
            float worn = stack.getDamageValue() / (float) stack.getMaxDamage();
            if (worn <= most) continue;
            most = worn;
            worst = stack;
        }
        if (worst.isEmpty()) return false;
        worst.setDamageValue(Math.max(0, worst.getDamageValue() - Math.max(1, Math.round(worst.getMaxDamage() * share))));
        return true;
    }

    // ---- at work

    /** The whole vein at one stroke, for a master of the pick. To be called when an ore has just come out. @return what else has come out, for those who count */
    int seam(ServerLevel level, BlockPos at, BlockState ore) {
        int rank = this.saga().rank(Knack.SEAM);
        if (rank == 0 || this.who.wild() || !ore.is(Tags.BlockItems.ORES.block()) || !this.may("knack:seam")) return 0;
        int most = 6 + 6 * rank, got = 0;
        Deque<BlockPos> next = new ArrayDeque<>(List.of(at));
        Set<BlockPos> seen = new HashSet<>(List.of(at));
        List<BlockPos> vein = new ArrayList<>();
        while (!next.isEmpty() && vein.size() < most) for (BlockPos p : BlockPos.betweenClosed(next.peek().offset(-1, -1, -1), next.poll().offset(1, 1, 1))) {
            if (!seen.add(p.immutable()) || !level.getBlockState(p).is(ore.getBlock()) || !Rock.mine(level, p, level.getBlockState(p)) || !this.who.may(level, p)) continue;
            // nobody lets the lava in for a lump of coal
            if (wet(level, p)) continue;
            vein.add(p.immutable());
            next.add(p.immutable());
            if (vein.size() >= most) break;
        }
        if (vein.isEmpty()) return 0;
        for (BlockPos p : vein) {
            this.who.chores.drop(level, p);
            got++;
        }
        this.done("knack:seam", Knack.SEAM.rest());
        return got;
    }

    private static boolean wet(ServerLevel level, BlockPos at) {
        for (var d : net.minecraft.core.Direction.values()) {
            BlockState side = level.getBlockState(at.relative(d));
            if (Rock.wet(side) || d == net.minecraft.core.Direction.UP && side.getBlock() instanceof net.minecraft.world.level.block.FallingBlock) return true;
        }
        return false;
    }

    /** Whether a tree falls at this stroke. */
    boolean timber() {
        if (this.saga().rank(Knack.TIMBER) == 0 || this.who.wild() || !this.may("knack:timber")) return false;
        this.done("knack:timber", Knack.TIMBER.rest() + 45 - 15 * this.saga().rank(Knack.TIMBER));
        this.sound(SoundEvents.PLAYER_ATTACK_CRIT, 0.9F, 0.7F);
        return true;
    }

    /** How often what has just been harvested is there: once as a rule, more for a master now and then. */
    int plenty(BlockState state) {
        int rank = this.saga().rank(Knack.PLENTY);
        if (rank == 0 || this.who.wild() || !(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state) || !this.may("knack:plenty")) return 1;
        this.done("knack:plenty", Knack.PLENTY.rest());
        if (this.who.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.who.getX(), this.who.getY(1), this.who.getZ(), 8, 0.5, 0.3, 0.5, 0);
        return 1 + rank;
    }

    // ---- what they have in common

    private static final ParticleOptions RED = new DustParticleOptions(0xE23A2A, 1.1F);

    private static float share(LivingEntity e) {
        return e.getHealth() / Math.max(1, e.getMaxHealth());
    }

    private boolean strike(ServerLevel level, LivingEntity e, float times) {
        if (!this.who.foe(e) || !this.hit.add(e) && this.now != Gift.SHADOWS) return false;
        double blow = Math.max(this.who.getAttributeValue(Attributes.ATTACK_DAMAGE), dragonrealms.saga.Arm.of(this.who.getMainHandItem()).far() ? this.who.might() * 2 : 0);
        return e.hurtServer(level, level.damageSources().mobAttack(this.who), (float) (blow * times));
    }

    List<LivingEntity> foes(ServerLevel level, Vec3 at, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, r * 2, 5, r * 2), e -> e != this.who && e.isAlive() && e.position().subtract(at).horizontalDistance() < r + e.getBbWidth() / 2 && this.who.foe(e));
    }

    /** This one and those on the same side: no beasts that only stand around, but every player and everybody who goes with one. */
    private List<LivingEntity> friends(ServerLevel level, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, this.who.getBoundingBox().inflate(r, 4, r), e -> e.isAlive() && !e.isSpectator() && (e == this.who || this.who.sides(e)) && !(e instanceof Companion c && c.down()) && e.distanceToSqr(this.who) < r * r);
    }

    private boolean weak(ServerLevel level, double r, float below) {
        for (LivingEntity e : this.friends(level, r)) if (share(e) < below) return true;
        return false;
    }

    private ParticleOptions light() {
        return this.who.faith() == Faith.SATANIC ? ParticleTypes.SOUL_FIRE_FLAME : this.who.guise().job() == dragonrealms.realm.Job.PRIEST ? ParticleTypes.END_ROD : ParticleTypes.HAPPY_VILLAGER;
    }

    private void ring(ServerLevel level, Vec3 at, double r, ParticleOptions what) {
        int n = (int) (10 + r * 5);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            level.sendParticles(what, at.x + Math.cos(a) * r, at.y + 0.12, at.z + Math.sin(a) * r, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        this.who.level().playSound(null, this.who, sound, SoundSource.NEUTRAL, volume, pitch);
    }

    // ---- what they wear and use. Only loaded with Dragon Relics

    /** Those of what they wear that have to be used, by name. */
    static List<String> worn(Companion who) {
        return Arms.RELICS ? Worn.all(who) : List.of();
    }

    /** Ticks until a relic can be used again. */
    int rests(String relic) {
        return Arms.RELICS ? Worn.left(this.who, relic) : 0;
    }

    static int wait(Companion who, String relic) {
        return Arms.RELICS ? Worn.wait(who, relic) : 0;
    }

    static int grade(Companion who, String relic) {
        return Arms.RELICS ? Worn.grade(who, relic) : 1;
    }

    private static final class Worn {
        static List<String> all(Companion who) {
            return dragonrelics.Worn.of(who).actives().stream().map(r -> r.id).toList();
        }

        static int left(Companion who, String id) {
            var relic = dragonrelics.Relic.get(id);
            return relic == null ? 0 : dragonrelics.Cooldowns.left(who, relic);
        }

        static int wait(Companion who, String id) {
            var relic = dragonrelics.Relic.get(id);
            return relic == null ? 0 : Math.round(dragonrelics.Cooldowns.seconds(who, relic, Math.max(1, relic.worn(who))));
        }

        static int grade(Companion who, String id) {
            var relic = dragonrelics.Relic.get(id);
            return relic == null ? 1 : Math.max(1, relic.worn(who));
        }

        static boolean use(Companion who, String id) {
            var relic = dragonrelics.Relic.get(id);
            return relic != null && dragonrelics.effect.Actives.use((LivingEntity) who, relic);
        }

        /** The first one that is good for this moment. */
        @Nullable
        static String fits(Repertoire r, ServerLevel level, LivingEntity t, double gap, boolean seen) {
            var actives = dragonrelics.Worn.of(r.who).actives();
            if (actives.isEmpty()) return null;
            Companion w = r.who;
            boolean flat = Math.abs(t.getY() - w.getY()) < 2.5, big = t.getMaxHealth() >= 60;
            for (var relic : actives) {
                if (!r.saga().on("relic:" + relic.id) || !dragonrelics.Cooldowns.ready(w, relic)) continue;
                boolean good = switch (relic.id) {
                    case "fire_belt" -> seen && gap < 6.5;
                    case "ice_belt", "earth_belt", "wind_belt" -> r.foes(level, w.position(), 5.5).size() > 1 || big && gap < 4.5;
                    case "water_belt" -> r.weak(level, 6, 0.6F) || r.foes(level, w.position(), 6).size() > 2;
                    case "plant_belt" -> r.weak(level, 5, 0.6F);
                    case "lightning_belt" -> seen && flat && gap > 4 && gap < 8 && Ground.clear(level, w, t.position());
                    case "gorgon_medallion" -> seen && gap < 10 && (big || r.foes(level, t.position(), 4).size() > 1);
                    case "siren_tear" -> r.foes(level, w.position(), 11).size() > 2;
                    case "hook_bracelet" -> seen && gap > 5 && gap < 14 && !big && t instanceof net.minecraft.world.entity.monster.RangedAttackMob;
                    case "hourglass", "shadow_cape" -> share(w) < 0.35F;
                    case "blood_vial" -> share(w) > 0.7F && big && gap < 6;
                    case "dragon_mantle" -> r.foes(level, w.position(), 9).size() > 2 || r.weak(level, 12, 0.5F);
                    case "dread_crown" -> t.getMaxHealth() >= 30 && gap < 9;
                    case "ram_horns" -> seen && flat && gap > 2 && gap < 6 && w.onGround() && Ground.clear(level, w, t.position());
                    case "rain_gloves" -> seen && gap > 4 && gap < 26 && (big || r.foes(level, t.position(), 4).size() > 1);
                    case "wind_anklets" -> seen && flat && gap > 6 && gap < 14 && w.onGround() && Ground.clear(level, w, t.position()) && !w.battle.style().far();
                    case "deep_voice" -> seen && gap < 13 && (big || r.foes(level, t.position(), 4).size() > 1);
                    default -> false;
                };
                if (good) return relic.id;
            }
            return null;
        }
    }

}
