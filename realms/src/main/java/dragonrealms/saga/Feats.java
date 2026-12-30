package dragonrealms.saga;

import dragonrealms.bond.Arms;
import dragonrealms.bond.Dangers;
import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Said;
import dragonrealms.realm.Faith;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * What the knacks of people look like in a fight: charges, sweeps, volleys, circles of healing. One at a time and never without a warning: a shout, a sign on the ground and
 * the time to step aside. The same for neighbours, guards, travellers and companions.
 */
public final class Feats {
    /** a circle that goes on healing for a while */
    private record Circle(Vec3 at, double wide, int until, float much) {
    }

    private final Citizen who;
    private final Map<Knack, Integer> ready = new EnumMap<>(Knack.class);
    private final List<Circle> circles = new ArrayList<>();
    @Nullable
    private Knack now;
    private int since, rank, calm, shots;
    @Nullable
    private LivingEntity target;
    private Vec3 spot = Vec3.ZERO;
    private final java.util.Set<LivingEntity> hit = new java.util.HashSet<>();

    public Feats(Citizen who) {
        this.who = who;
    }

    /** Is in the middle of one of them. */
    public boolean busy() {
        return this.now != null;
    }

    public void stop() {
        if (this.now == null) return;
        this.now = null;
        this.target = null;
        if (this.who.act() == Act.CAST || this.who.act() == Act.SNEAK || this.who.act() == Act.CHEER) this.who.act(Act.IDLE);
    }

    /** Ticks until that one can be done again, 0 if it can. */
    public int left(Knack k) {
        return Math.max(0, this.ready.getOrDefault(k, 0) - this.who.tickCount);
    }

    /** What goes on by itself when the feat is over. */
    public void linger(ServerLevel level) {
        if (this.circles.isEmpty()) return;
        int t = this.who.tickCount;
        this.circles.removeIf(c -> t > c.until);
        for (Circle c : this.circles) {
            if (t % 4 == 0) for (int i = 0; i < 6; i++) {
                double a = (t / 4 * 0.35 + i) * Math.PI / 3;
                level.sendParticles(this.light(), c.at.x + Math.cos(a) * c.wide, c.at.y + 0.15, c.at.z + Math.sin(a) * c.wide, 1, 0.05, 0.1, 0.05, 0.01);
            }
            if (t % 20 != 0) continue;
            for (LivingEntity e : this.friends(level, c.at, c.wide)) {
                if (e.getHealth() >= e.getMaxHealth()) continue;
                e.heal(c.much);
                level.sendParticles(ParticleTypes.HEART, e.getX(), e.getY(1.1), e.getZ(), 1, 0.3, 0.2, 0.3, 0);
            }
        }
    }

    // ---- choosing

    /**
     * Once in every tick of a fight.
     *
     * @param gap  blocks between the one and the other, not counting their own width
     * @param seen whether nothing is between them
     * @return whether this tick belongs to a feat, and nothing else may be done
     */
    public boolean tick(ServerLevel level, LivingEntity target, double gap, boolean seen) {
        if (this.now != null) {
            if (!this.run(level)) {
                // a while for the others, and to get the breath back: the better they are, the less it takes
                this.calm = this.who.tickCount + Math.max(70, 150 - this.who.saga().level()) + this.who.getRandom().nextInt(40);
                this.stop();
            }
            return true;
        }
        int t = this.who.tickCount;
        if (t < this.calm || (t + this.who.getId()) % 5 != 0 || this.who.isUsingItem() && !this.who.getMainHandItem().isEmpty() && this.who.getUsedItemHand() == InteractionHand.MAIN_HAND) return false;
        Saga saga = this.who.saga();
        List<Knack> can = new ArrayList<>();
        for (Knack k : Knack.FEATS) if (saga.rank(k) > 0 && !k.works() && saga.on("knack:" + k.id()) && t >= this.ready.getOrDefault(k, 0) && this.fits(level, k, target, gap, seen)) can.add(k);
        if (can.isEmpty()) return false;
        // not always at the first opportunity
        if (this.who.getRandom().nextInt(3) == 0) {
            this.calm = t + 15;
            return false;
        }
        this.begin(level, can.get(this.who.getRandom().nextInt(can.size())), target);
        return true;
    }

    /** For commands: does it now. */
    public boolean show(ServerLevel level, Knack k, LivingEntity target) {
        this.stop();
        this.begin(level, k, target);
        this.rank = 3;
        return true;
    }

    private Arm arm() {
        return Arm.of(this.who.getMainHandItem());
    }

    private boolean fits(ServerLevel level, Knack k, LivingEntity t, double gap, boolean seen) {
        Citizen w = this.who;
        Arm arm = this.arm();
        boolean near = !arm.far(), flat = Math.abs(t.getY() - w.getY()) < 1.5, spar = w.spars();
        if (!seen && k != Knack.BULWARK && k != Knack.CIRCLE && k != Knack.WARD) return false;
        return switch (k) {
            case CHARGE -> near && flat && gap > 3.5 && gap < 9 && w.onGround();
            case SWEEP -> near && arm != Arm.DAGGER && arm != Arm.FISTS && (this.foes(level, w.position(), 3.4).size() > 1 || spar && gap < 2.2);
            case FLURRY -> near && gap < 2.4 && flat;
            case BASH -> gap < 1.9 && flat && Arms.shield(w.getOffhandItem());
            case TAUNT -> !spar && this.hunters(level).size() > 0;
            case BULWARK -> !spar && this.friends(level, w.position(), 8).stream().filter(e -> share(e) < 0.6F).count() > 0;
            case DOUBLE_SHOT -> arm.shoots() && gap > 5 && gap < 20;
            case POWER_SHOT -> arm.shoots() && gap > 8 && gap < 26;
            case VOLLEY -> !spar && arm.shoots() && gap > 7 && gap < 20 && (this.foes(level, t.position(), 4).size() > 1 || t.getMaxHealth() > 60) && level.canSeeSky(BlockPos.containing(t.position()).above(2));
            case NOVA -> gap < 3 || this.foes(level, w.position(), 3.6).size() > 1;
            case WARD -> !spar && this.weakest(level, 0.6F) != null;
            case STORM -> !spar && Arms.MAGIC && gap > 4 && gap < 17 && (this.foes(level, t.position(), 4).size() > 1 || t.getMaxHealth() > 50);
            case SMITE -> !spar && gap > 2 && gap < 15;
            case BLESSING -> !spar && this.friends(level, w.position(), 8).size() > 1 && !w.hasEffect(MobEffects.STRENGTH);
            case CIRCLE -> !spar && this.friends(level, w.position(), 7).stream().filter(e -> share(e) < 0.7F).count() > (share(w) < 0.45F ? 0 : 1);
            case THROW -> gap > 3 && gap < 11 && !arm.shoots() && !arm.casts();
            case STEP -> near && flat && gap > 2.5 && gap < 9;
            case SMOKE -> !spar && share(w) < 0.4F && gap < 5;
            default -> false;
        };
    }

    /** Ticks until it can be done again. */
    private static int rest(Knack k) {
        return k.rest() * 20;
    }

    /** Ticks of warning. Against a player there is always time to see it coming. */
    private int warning() {
        int ticks = switch (this.now) {
            case CHARGE -> 16;
            case SWEEP, STEP -> 14;
            case FLURRY, BASH, THROW -> 11;
            case DOUBLE_SHOT -> 22;
            case POWER_SHOT -> 34;
            case VOLLEY, STORM, SMITE -> 26;
            case NOVA -> 16;
            case CIRCLE -> 18;
            default -> 8;
        };
        return this.target instanceof Player && this.now != Knack.TAUNT ? ticks + 3 : ticks;
    }

    private void begin(ServerLevel level, Knack k, LivingEntity target) {
        Citizen w = this.who;
        this.now = k;
        this.rank = Math.max(1, w.saga().rank(k));
        this.since = 0;
        this.shots = 0;
        this.target = target;
        this.hit.clear();
        this.ready.put(k, w.tickCount + rest(k) + w.getRandom().nextInt(80));
        w.stopUsingItem();
        w.getNavigation().stop();
        this.spot = target.position();
        Folks.shout(w);
        w.shows("knack:" + k.id());
        if (w.getRandom().nextInt(4) == 0) Said.tell(w, Said.pick("feat.dragon_realms." + k.id(), w.getRandom()));
        int wait = this.warning();
        switch (k) {
            case SWEEP -> this.ring(level, w.position(), 3.2, ParticleTypes.CRIT);
            case VOLLEY -> {
                this.ring(level, this.spot, 3.2, red());
                this.warn(this.spot, 3.6, wait + 12);
                this.sound(SoundEvents.CROSSBOW_LOADING_END.value(), 1.2F, 0.7F);
            }
            case STORM -> {
                Arcana.tempest(level, w, this.spot, 0.25F + 0.12F * this.rank + this.force(), wait);
                this.warn(this.spot, 4.4, wait + 8);
            }
            case SMITE -> {
                this.ring(level, this.spot, 1.8, this.light());
                this.warn(this.spot, 2.2, wait + 4);
                this.sound(SoundEvents.BEACON_POWER_SELECT, 0.8F, w.faith() == Faith.SATANIC ? 0.6F : 1.5F);
            }
            case NOVA -> {
                if (Arms.MAGIC) Arcana.sign(level, w, w.position(), 4, wait + 6, false);
                this.warn(w.position(), 4.2, wait + 4);
            }
            case CIRCLE -> {
                if (Arms.MAGIC) Arcana.sign(level, w, w.position(), 4.5, 110, true);
                this.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 0.7F);
            }
            case POWER_SHOT, DOUBLE_SHOT -> w.startUsingItem(InteractionHand.MAIN_HAND);
            case CHARGE -> this.sound(SoundEvents.ARMOR_EQUIP_IRON.value(), 1, 0.7F);
            case FLURRY, THROW -> this.sound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.9F, 1.4F);
            case STEP -> this.sound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 0.6F, 1.5F);
            default -> {
            }
        }
    }

    /** @return whether it goes on */
    private boolean run(ServerLevel level) {
        Citizen w = this.who;
        LivingEntity t = this.target;
        int wait = this.warning(), at = this.since++ - wait;
        if (t == null || !t.isAlive() || t.level() != level || !w.awake()) return false;
        boolean aims = this.now != Knack.CHARGE || at < -4;
        if (aims) {
            w.getLookControl().setLookAt(t, 40, 40);
            w.setYRot(net.minecraft.util.Mth.approachDegrees(w.getYRot(), w.yawTo(t.position()), 25));
            w.setYBodyRot(w.getYRot());
        }
        if (at < 0) {
            this.warned(level, t, at);
            return true;
        }
        return switch (this.now) {
            case CHARGE -> this.charge(level, t, at);
            case SWEEP -> {
                w.swingForAttack(InteractionHand.MAIN_HAND);
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5;
                    level.sendParticles(ParticleTypes.SWEEP_ATTACK, w.getX() + Math.cos(a) * 2, w.getY(0.55), w.getZ() + Math.sin(a) * 2, 1, 0, 0, 0, 0);
                }
                this.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.7F);
                for (LivingEntity e : this.foes(level, w.position(), 3.4)) if (this.hit(level, e, 0.85F + 0.12F * this.rank)) this.push(e, w.position(), 0.55, 0.2);
                yield false;
            }
            case FLURRY -> {
                if (at % 11 == 0) {
                    w.swingForAttack(InteractionHand.MAIN_HAND);
                    if (w.distanceTo(t) < 3.6 + t.getBbWidth() / 2) this.hit(level, t, 0.5F + 0.08F * this.rank);
                    this.sound(SoundEvents.PLAYER_ATTACK_STRONG, 0.8F, 1.3F);
                } else if (w.distanceTo(t) > 2.4 + t.getBbWidth() / 2) this.press(t, 0.16);
                yield at < 22;
            }
            case BASH -> {
                w.swingForAttack(InteractionHand.OFF_HAND);
                this.sound(SoundEvents.SHIELD_BLOCK.value(), 1.2F, 0.6F);
                if (w.distanceTo(t) < 3.2 + t.getBbWidth() / 2 && this.hit(level, t, 0.4F + 0.05F * this.rank)) {
                    this.push(t, w.position(), 0.9, 0.25);
                    t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 + 10 * this.rank, 2), w);
                    level.sendParticles(ParticleTypes.CRIT, t.getX(), t.getY(0.7), t.getZ(), 12, 0.3, 0.3, 0.3, 0.3);
                }
                yield false;
            }
            case TAUNT -> {
                for (Mob mob : this.hunters(level)) mob.setTarget(w);
                w.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 80 + 40 * this.rank, 0));
                level.sendParticles(ParticleTypes.ANGRY_VILLAGER, w.getX(), w.getY() + 2.1, w.getZ(), 4, 0.4, 0.1, 0.4, 0);
                this.sound(SoundEvents.SHIELD_BLOCK.value(), 1.2F, 0.7F);
                yield false;
            }
            case BULWARK -> {
                for (LivingEntity e : this.friends(level, w.position(), 8)) {
                    e.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 80 + 40 * this.rank, this.rank > 2 ? 1 : 0), w);
                    level.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY(0.5), e.getZ(), 8, 0.4, 0.6, 0.4, 0.03);
                }
                this.ring(level, w.position(), 4, ParticleTypes.END_ROD);
                this.sound(SoundEvents.BEACON_ACTIVATE, 0.8F, 1.4F);
                yield false;
            }
            case DOUBLE_SHOT -> {
                if (at % 6 == 0) {
                    w.loose(level, t, 0.8F + 0.06F * this.rank, 2.6F, 1.6F, null);
                    this.shots++;
                }
                if (this.shots > 1) w.stopUsingItem();
                yield this.shots < 2;
            }
            case POWER_SHOT -> {
                w.stopUsingItem();
                w.loose(level, t, 1.55F + 0.15F * this.rank, 3.4F, 0.6F, ParticleTypes.CRIT);
                this.sound(SoundEvents.CROSSBOW_SHOOT, 1.3F, 0.6F);
                yield false;
            }
            case VOLLEY -> {
                if (at == 0) this.sound(SoundEvents.CROSSBOW_SHOOT, 1.4F, 0.7F);
                if (at % 2 == 0) for (int i = 0; i < this.rank; i++) {
                    double a = w.getRandom().nextDouble() * Math.PI * 2, r = Math.sqrt(w.getRandom().nextDouble()) * 3.1;
                    w.rain(level, this.spot.add(Math.cos(a) * r, 11, Math.sin(a) * r), 0.42F);
                }
                yield at < 16;
            }
            case NOVA -> {
                w.act(Act.IDLE);
                if (Arms.MAGIC) Arcana.nova(level, w, (float) this.blow() * (0.55F + 0.1F * this.rank), 4);
                else for (LivingEntity e : this.foes(level, w.position(), 4)) if (this.hit(level, e, 0.6F)) this.push(e, w.position(), 1, 0.35);
                yield false;
            }
            case WARD -> {
                LivingEntity weak = this.weakest(level, 0.8F);
                w.act(Act.IDLE);
                if (weak != null) {
                    weak.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200 + 60 * this.rank, this.rank - 1), w);
                    if (Arms.MAGIC) Arcana.ward(level, weak, 40);
                    level.playSound(null, weak, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.2F, 1.4F);
                }
                yield false;
            }
            case STORM -> {
                w.act(Act.IDLE);
                yield false;
            }
            case SMITE -> {
                w.act(Act.IDLE);
                for (int i = 0; i < 26; i++) level.sendParticles(this.light(), this.spot.x, this.spot.y + i * 0.3, this.spot.z, 3, 0.25, 0.1, 0.25, 0.01);
                level.playSound(null, this.spot.x, this.spot.y, this.spot.z, w.faith() == Faith.SATANIC ? SoundEvents.SOUL_ESCAPE.value() : SoundEvents.TRIDENT_THUNDER.value(), SoundSource.NEUTRAL, 0.9F, 1.5F);
                for (LivingEntity e : this.foes(level, this.spot, 2)) this.hit(level, e, (1 + 0.15F * this.rank) * (e.is(EntityTypeTags.UNDEAD) ? 1.5F : 1));
                yield false;
            }
            case BLESSING -> {
                w.act(Act.IDLE);
                for (LivingEntity e : this.friends(level, w.position(), 8)) {
                    e.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 120 + 60 * this.rank, 0), w);
                    level.sendParticles(this.light(), e.getX(), e.getY(1.1), e.getZ(), 8, 0.3, 0.4, 0.3, 0.02);
                }
                this.sound(SoundEvents.BEACON_ACTIVATE, 0.7F, 1.7F);
                yield false;
            }
            case CIRCLE -> {
                w.act(Act.IDLE);
                this.circles.add(new Circle(w.position(), 4.5, w.tickCount + 100, (1 + 0.6F * this.rank) * (1 + w.saga().boon(Boon.HEAL))));
                yield false;
            }
            case THROW -> {
                w.swingForAttack(InteractionHand.MAIN_HAND);
                w.hurl(level, t, Arm.KNIFE, 0.55F + 0.1F * this.rank);
                yield false;
            }
            case STEP -> this.step(level, t, at);
            case SMOKE -> {
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, w.getX(), w.getY(0.5), w.getZ(), 50, 1.4, 0.7, 1.4, 0.02);
                this.sound(SoundEvents.FIRECHARGE_USE, 0.8F, 0.6F);
                for (LivingEntity e : this.foes(level, w.position(), 4.5)) {
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30 + 10 * this.rank, 0), w);
                    if (e instanceof Mob mob && mob.getTarget() == w && mob.getMaxHealth() < 150) mob.setTarget(null);
                }
                w.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 1));
                w.heal(w.getMaxHealth() * 0.08F * this.rank);
                yield false;
            }
            default -> false;
        };
    }

    /** What one sees before it happens. */
    private void warned(ServerLevel level, LivingEntity t, int at) {
        Citizen w = this.who;
        switch (this.now) {
            case CHARGE -> {
                // the feet scrape, and the way that it will take lights up
                level.sendParticles(ParticleTypes.CLOUD, w.getX(), w.getY() + 0.1, w.getZ(), 2, 0.2, 0.05, 0.2, 0.01);
                if (at == -4) this.spot = t.position();
                if (at % 4 == 0) {
                    Vec3 way = (at >= -4 ? this.spot : t.position()).subtract(w.position());
                    for (int i = 2; i < 9; i++) {
                        Vec3 p = w.position().add(way.scale(i / 9.0));
                        level.sendParticles(red(), p.x, p.y + 0.15, p.z, 1, 0.1, 0.02, 0.1, 0);
                    }
                }
            }
            case SWEEP -> {
                if (at % 5 == 0) this.ring(level, w.position(), 3.2, ParticleTypes.CRIT);
            }
            case VOLLEY -> {
                if (at % 5 == 0) this.ring(level, this.spot, 3.2, red());
            }
            case SMITE -> {
                w.act(Act.CAST);
                if (at % 4 == 0) this.ring(level, this.spot, 1.8 * (0.4 - at / 40.0), this.light());
            }
            case STORM, NOVA, WARD, BLESSING, CIRCLE -> {
                w.act(Act.CAST);
                if (at % 2 == 0) level.sendParticles(this.now.craft == Craft.FAITH ? this.light() : ParticleTypes.ENCHANT, w.getX(), w.getY(0.9), w.getZ(), 3, 0.4, 0.5, 0.4, 0.02);
            }
            case POWER_SHOT -> {
                Vec3 tip = w.getEyePosition().add(w.getLookAngle());
                if (at % 2 == 0) level.sendParticles(ParticleTypes.CRIT, tip.x, tip.y, tip.z, 2, 0.1, 0.1, 0.1, 0.05);
            }
            case FLURRY, THROW, BASH -> {
                if (at % 3 == 0) level.sendParticles(ParticleTypes.CRIT, w.getX(), w.getY(0.7), w.getZ(), 2, 0.3, 0.2, 0.3, 0.1);
            }
            case STEP -> level.sendParticles(ParticleTypes.SMOKE, w.getX(), w.getY(0.4), w.getZ(), 4, 0.25, 0.4, 0.25, 0.01);
            default -> {
            }
        }
    }

    private boolean charge(ServerLevel level, LivingEntity t, int at) {
        Citizen w = this.who;
        Vec3 way = this.spot.subtract(w.position()).horizontal();
        if (at == 0) {
            this.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.6F);
            w.setYRot(w.yawTo(this.spot));
            this.target = t;
        }
        if (this.who.distanceTo(t) < 1.9 + t.getBbWidth() / 2 && this.hit.add(t)) {
            w.swingForAttack(InteractionHand.MAIN_HAND);
            if (this.hit(level, t, 1.15F + 0.15F * this.rank)) this.push(t, w.position(), 0.8 + 0.1 * this.rank, 0.25);
            level.sendParticles(ParticleTypes.CRIT, t.getX(), t.getY(0.6), t.getZ(), 14, 0.3, 0.3, 0.3, 0.4);
            return false;
        }
        // straight on to where the other one was, and a bit further: whoever steps aside is safe
        if (at > 12 || way.length() < 0.7 && at > 2 || w.horizontalCollision) return false;
        Vec3 go = way.normalize().scale(0.62);
        w.setDeltaMovement(go.x, w.getDeltaMovement().y, go.z);
        w.syncVelocity = true;
        level.sendParticles(ParticleTypes.CLOUD, w.getX(), w.getY() + 0.1, w.getZ(), 2, 0.2, 0.05, 0.2, 0.01);
        return true;
    }

    private boolean step(ServerLevel level, LivingEntity t, int at) {
        Citizen w = this.who;
        if (at == 0) {
            Vec3 back = t.position().subtract(Vec3.directionFromRotation(0, t.getYHeadRot()).scale(1.7 + t.getBbWidth() / 2));
            BlockPos floor = null;
            for (int dy : new int[]{0, 1, -1}) if (floor == null && Folks.stands(level, BlockPos.containing(back).above(dy))) floor = BlockPos.containing(back).above(dy);
            if (floor == null) return false;
            level.sendParticles(ParticleTypes.LARGE_SMOKE, w.getX(), w.getY(0.5), w.getZ(), 18, 0.3, 0.6, 0.3, 0.01);
            w.setPos(back.x, floor.getY(), back.z);
            w.face(w.yawTo(t.position()));
            level.sendParticles(ParticleTypes.LARGE_SMOKE, w.getX(), w.getY(0.5), w.getZ(), 14, 0.3, 0.6, 0.3, 0.01);
            level.playSound(null, w, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.NEUTRAL, 1, 1.4F);
            return true;
        }
        // one more moment for whoever has heard it and turns round
        if (at < 9) return true;
        w.swingForAttack(InteractionHand.MAIN_HAND);
        if (w.distanceTo(t) < 3 + t.getBbWidth() / 2) this.hit(level, t, 1.1F + 0.15F * this.rank);
        return false;
    }

    // ---- what they have in common

    private double blow() {
        return this.who.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
    }

    /** What spells are worth: 1 for a beginner. */
    private float force() {
        return this.who.spellForce();
    }

    private boolean hit(ServerLevel level, LivingEntity e, float times) {
        if (e != this.target && !this.who.foe(e)) return false;
        double blow = this.arm().far() ? Math.max(this.blow(), this.who.might() * 2.4) : this.blow();
        return e.hurtServer(level, level.damageSources().mobAttack(this.who), (float) (blow * times));
    }

    private void push(LivingEntity e, Vec3 from, double far, double up) {
        double firm = 1 - e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        Vec3 away = e.position().subtract(from).horizontal().normalize().scale(far * Math.max(0, firm));
        e.push(away.x, up * Math.max(0, firm), away.z);
        e.syncVelocity = true;
    }

    private void press(LivingEntity t, double fast) {
        Vec3 way = t.position().subtract(this.who.position()).horizontal().normalize().scale(fast);
        this.who.setDeltaMovement(way.x, this.who.getDeltaMovement().y, way.z);
    }

    private static float share(LivingEntity e) {
        return e.getHealth() / Math.max(1, e.getMaxHealth());
    }

    private List<LivingEntity> foes(ServerLevel level, Vec3 at, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, r * 2, 5, r * 2), e -> e != this.who && e.isAlive() && e.position().distanceToSqr(at) < (r + e.getBbWidth() / 2) * (r + e.getBbWidth() / 2) && (e == this.target || this.who.foe(e)));
    }

    /** This one and those on the same side, if they live. */
    private List<LivingEntity> friends(ServerLevel level, Vec3 at, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, r * 2, 6, r * 2), e -> e.isAlive() && !e.isSpectator() && (e == this.who || this.who.sides(e)) && e.position().distanceToSqr(at) < r * r);
    }

    @Nullable
    private LivingEntity weakest(ServerLevel level, float below) {
        LivingEntity worst = null;
        for (LivingEntity e : this.friends(level, this.who.position(), 10)) if (share(e) < below && e.getAbsorptionAmount() <= 0) {
            below = share(e);
            worst = e;
        }
        return worst;
    }

    /** Those who are after somebody else of this side. */
    private List<Mob> hunters(ServerLevel level) {
        return level.getEntitiesOfClass(Mob.class, this.who.getBoundingBox().inflate(9, 4, 9), m -> m.isAlive() && m.getTarget() != null && m.getTarget() != this.who && m.getMaxHealth() < 300 && this.who.sides(m.getTarget()) && this.who.foe(m));
    }

    private void warn(Vec3 at, double r, int ticks) {
        if (this.who.level() instanceof ServerLevel level && !(this.who.sides(this.target))) Dangers.tell(level, at, r, ticks, this.who);
    }

    private void ring(ServerLevel level, Vec3 at, double r, ParticleOptions what) {
        int n = (int) (10 + r * 5);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            level.sendParticles(what, at.x + Math.cos(a) * r, at.y + 0.12, at.z + Math.sin(a) * r, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    private static ParticleOptions red() {
        return new DustParticleOptions(0xE23A2A, 1.1F);
    }

    /** The light of their faith. */
    private ParticleOptions light() {
        return this.who.faith() == Faith.SATANIC ? ParticleTypes.SOUL_FIRE_FLAME : this.who.faith() == Faith.CATHOLIC ? ParticleTypes.END_ROD : ParticleTypes.HAPPY_VILLAGER;
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        this.who.level().playSound(null, this.who, sound, SoundSource.NEUTRAL, volume, pitch);
    }

    static boolean armed(Citizen who) {
        return !who.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty();
    }
}
