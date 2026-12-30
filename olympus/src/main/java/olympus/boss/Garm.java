package olympus.boss;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import olympus.Sounds;
import olympus.Theme;
import olympus.entity.Figure;
import olympus.entity.Zone;
import olympus.mob.Guardian;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.HashMap;
import java.util.Map;

/**
 * The hound before the cave of Hel. As long as his chain holds he goes no further than it lets him; at half of his life it breaks. He was put there and
 * forgotten: whoever ever gave bread to the poor finds a loaf in their bag for him, and then he lies down and listens.
 */
final class Garm extends Boss {
    /** how far the chain lets him go, and how far what is left of it reaches when he swings it */
    private static final double TETHER = 14, INNER = 3.4, OUTER = 9;
    private Vec3 prey = Vec3.ZERO, way = Vec3.ZERO;
    private boolean under;
    private long fed;
    /** who hangs on a stake now */
    private final Map<LivingEntity, Figure> bound = new HashMap<>();

    Garm(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.GARM);
    }

    @Override
    protected void addAttacks() {
        this.add("bites").range(0, 4).weight(16).lock(8).at(1, () -> this.tellCone(4.4, 36, 9)).at(10, () -> this.snap(0.75F)).at(11, () -> this.tellCone(4.6, 36, 7)).at(18, () -> this.snap(1.05F));
        this.swing(this.add("claw"), 2, 12, 4, 60, 0.95F, 0.8, 0.25, 0).range(0, 3).weight(8);
        // around him the chain cannot strike
        this.add("whirl").range(0, 10).weight(12).rest(110).lock(3).at(1, () -> {
            this.tellRing(this.position(), INNER, OUTER, 13);
            this.sound(Sounds.CHAIN, 2, 0.8F);
        }).at(13, () -> this.round(0)).at(18, () -> this.round(1)).at(23, () -> this.round(0));
        this.add("lash").range(4, 13).weight(13).rest(120).lock(6).at(2, () -> {
            this.way = this.forward();
            this.tellLane(this.position(), this.way, 14, 1.1, 14);
            this.sound(Sounds.CHAIN, 2, 1.1F);
        }).at(15, () -> {
            Vec3 end = this.floor(this.position().add(this.way.scale(14)));
            Payloads.fx(this.server(), FxKind.CHAIN, Theme.FROST, this.neck(), end.add(0, 0.6, 0), 0.2F, 0, 10, -1);
            this.sound(Sounds.CHAIN, 3, 0.6F);
            for (LivingEntity e : this.foes(this.position().add(this.way.scale(7)), 9)) {
                Vec3 to = e.position().subtract(this.position());
                double along = to.x * this.way.x + to.z * this.way.z;
                if (along < 0 || along > 14 || Math.abs(to.x * this.way.z - to.z * this.way.x) > 1.1 + e.getBbWidth() / 2 || Math.abs(to.y) > 4) continue;
                if (this.hit(e, Theme.FROST, 0.8F, this.position(), -0.01, 0)) this.bind(e);
            }
        });
        this.add("breath").range(1, 12).weight(13).rest(150).lock(9).at(1, () -> {
            this.tellCone(10, 38, 13);
            this.fx(FxKind.CHARGE, this.mouth(), 2, 12);
        }).every(t -> {
            if (t < 14 || t > 50) return;
            if (this.getTarget() != null) this.face(this.getTarget().position(), 1.7F);
            this.breathe(Theme.FROST, this.mouth(), t, 10, 38, 0.34F, e -> {
                e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 80, e.getTicksFrozen() + 60));
                this.weaken(e, MobEffects.SLOWNESS, 40, 1);
            });
            if (t % 14 == 0) this.zone(Zone.Kind.FROST, this.floor(this.ahead(6, 1, 0)), 2, 110, 0.25F);
        });
        this.add("pounce").range(6, 20).weight(11).rest(140).lock(9).at(3, () -> {
            this.prey = this.reach(this.getTarget() == null ? this.ahead(8, 0, 0) : this.getTarget().position());
            this.tellCircle(this.prey, 3.6, 23);
        }).at(12, () -> this.leap(this.prey, 14, 3.2, () -> {
            this.fx(FxKind.IMPACT, this.position(), 3.6F, 20);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.2F, 0.7F);
            this.circle(this.position(), 3.6, 1.15F, 0.7, 0.4);
        }));
        // three long calls, each with its wave; and those who were not fetched either come to them
        this.add("howl").range(0, 26).weight(8).rest(440).pause(20).at(14, () -> {
            this.sound(Sounds.GARM_HOWL, 5, 1);
            this.summon(Guardian.Kind.HEL_DRAUGR, 1 + this.phase(), 4);
            this.lament();
        }).at(28, () -> {
            if (this.phase() > 1) this.lament();
        }).at(42, this::lament);
        // under the ground, and out again where it trembles
        this.add("dig").range(4, 26).weight(12).rest(200).length(112).lock(1).at(3, () -> this.sound(SoundEvents.WARDEN_DIG, 2, 1)).every(this::dig);
        this.add("gale", "howl").phase(2).range(2, 28).weight(11).rest(230).at(8, () -> this.sound(SoundEvents.BREEZE_IDLE_AIR, 3, 0.4F)).every(t -> {
            if (t % 12 != 0 || t < 12 || t > 36) return;
            Vec3 d = this.getTarget() == null ? this.forward() : this.getTarget().position().subtract(this.centre()).multiply(1, 0, 1).normalize();
            if (d.lengthSqr() < 0.5) d = this.forward();
            // what comes out of the cave comes past him on the left, on the right and in the middle
            Vec3 side = new Vec3(d.z, 0, -d.x).scale((t / 12 - 2) * 6.4), from = this.floor(this.centre().add(side).subtract(d.scale(6)).add(0, 1, 0)), to = d;
            this.tellLane(from, d, 30, 2.8, 16);
            this.later(Math.round(16 / this.tempo()), () -> {
                this.wall(Theme.FROST, from, to, 2.8, 0.75, 40, 0.85F);
                this.soundAt(from, SoundEvents.BREEZE_CHARGE, 3, 0.4F);
            });
        });
        // now that nothing holds him: three straight runs
        this.add("hunt", "gallop").phase(2).range(4, 28).weight(14).rest(190).length(96).lock(1).pause(20).every(t -> {
            int k = t % 32;
            if (k < 10 && this.getTarget() != null) this.face(this.getTarget().position(), 16);
            if (k == 10) {
                this.way = this.forward();
                this.tellLane(this.position(), this.way, 17, 1.9, 9);
                this.sound(this.voice(), 1.6F, 0.9F);
            }
            if (k < 19) return;
            boolean wall = this.slide(this.way, 1.15);
            this.touch(0.3, 1.05F, 1.1, 0.4);
            if (k % 5 == 0) this.zone(Zone.Kind.FROST, this.position(), 1.6F, 90, 0.25F);
            if (wall && k < 30) this.slide(this.way, 0);
        });
    }

    private Vec3 neck() {
        return this.ahead(1.4, 2.3, 0);
    }

    /** a place that the chain still lets him go to */
    private Vec3 reach(Vec3 at) {
        if (this.phase() == 1) {
            Vec3 out = at.subtract(this.centre()).multiply(1, 0, 1);
            if (out.length() > TETHER) at = this.centre().add(out.normalize().scale(TETHER)).add(0, 1, 0);
        }
        return this.floor(at);
    }

    private void snap(float power) {
        this.sound(SoundEvents.PHANTOM_BITE, 2, 0.5F);
        this.slash(3.6, 2);
        this.cone(4.6, 38, power, 0.35, 0.1);
        if (power < 1) this.slide(this.forward(), 0.5);
    }

    private void round(int way) {
        this.sound(Sounds.CHAIN, 2, 0.7F);
        this.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.5F);
        this.fx(FxKind.SLASH, this.position().add(0, 1.2, 0), this.forward(), (float) OUTER, way, 8);
        this.fx(FxKind.SLASH, this.position().add(0, 1.2, 0), this.forward().scale(-1), (float) OUTER, way, 8);
        for (LivingEntity e : this.foes(this.position(), OUTER)) if (e.position().subtract(this.position()).horizontalDistance() > INNER && Math.abs(e.getY() - this.getY()) < 3) this.hit(e, Theme.FROST, 0.6F, this.position(), 0.5, 0.2);
    }

    private void lament() {
        this.ripple(this.position(), 15, 0.6, 0.5F);
        Payloads.fx(this.server(), FxKind.ROAR, Theme.FROST, this.mouth(), new Vec3(0, 1, 0), 7, 0, 22, this.getId());
    }

    /** Nails somebody to a stake with a piece of chain: a blow against the stake sets them free, and so does some time. */
    private void bind(LivingEntity who) {
        if (this.bound.containsKey(who)) return;
        Vec3 at = this.floor(who.position());
        this.bound.put(who, this.figure("stake", at, 0).size(0.8F, 0.9F).life(90).strikable(_ -> this.free(who)));
        this.soundAt(at, Sounds.ANVIL, 0.8F, 1.4F);
    }

    private void free(LivingEntity who) {
        Figure stake = this.bound.remove(who);
        if (stake == null || stake.isRemoved()) return;
        this.soundAt(stake.position(), Sounds.CHAIN_BREAK, 1.6F, 1.2F);
        this.fx(FxKind.IMPACT, stake.position().add(0, 0.4, 0), 0.8F, 10);
        stake.discard();
    }

    private void dig(int t) {
        ServerLevel level = this.server();
        LivingEntity target = this.getTarget();
        BlockState ground = this.getBlockStateOn();
        if (t < 18) {
            if (!ground.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), this.getX(), this.getY() + 0.2, this.getZ(), 8, 1.2, 0.2, 1.2, 0.2);
            return;
        }
        if (t == 18) {
            this.under = true;
            this.prey = this.position();
        }
        // a hump that runs towards who he wants
        if (t < 56) {
            if (target != null) {
                Vec3 to = target.position().subtract(this.prey).multiply(1, 0, 1);
                if (to.length() > 0.6) this.prey = this.reach(this.prey.add(to.normalize().scale(Math.min(to.length(), 0.62))).add(0, 0.5, 0));
            }
            if (t % 3 == 0) this.fx(FxKind.BURROW, this.prey, 1.2F, 16);
            if (t % 9 == 0) this.soundAt(this.prey, SoundEvents.WARDEN_DIG, 1, 1.4F);
            return;
        }
        if (t == 56) this.tellCircle(this.prey, 3.5, 20);
        if (t < 76) {
            if (t % 4 == 0) this.fx(FxKind.BURROW, this.prey, 2, 14);
            return;
        }
        if (t == 76) {
            this.teleportTo(this.prey.x, this.prey.y, this.prey.z);
            if (target != null) this.face(target.position(), 360);
            this.play("burst");
            this.sound(SoundEvents.WARDEN_EMERGE, 2, 1.3F);
            this.fx(FxKind.ERUPT, this.prey, 3, 22);
        }
        if (t == 79) {
            this.under = false;
            this.circle(this.position(), 3.5, 1.2F, 0.6, 0.6);
        }
    }

    // ---- his chain

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.phase() == 1 && this.isAlive()) {
            if (this.tickCount % 10 == 0 && !this.under) Payloads.fx(level, FxKind.CHAIN, Theme.FROST, this.centre().add(0, 0.15, 0), Vec3.ZERO, 1, 0, 11, this.getId());
            Vec3 out = this.position().subtract(this.centre()).multiply(1, 0, 1);
            if (out.length() > TETHER + 0.5 && !this.leaping()) {
                Vec3 back = this.centre().add(out.normalize().scale(TETHER));
                this.setPos(back.x, this.getY(), back.z);
            }
        }
        this.bound.entrySet().removeIf(b -> b.getValue().isRemoved() || !b.getKey().isAlive() || b.getKey().level() != level);
        this.bound.forEach((who, stake) -> {
            Vec3 out = who.position().subtract(stake.position());
            if (this.tickCount % 8 == 0) Payloads.fx(level, FxKind.CHAIN, Theme.FROST, stake.position().add(0, 0.6, 0), Vec3.ZERO, 0.3F, 0, 9, who.getId());
            if (out.length() < 2.6) return;
            Vec3 pull = out.normalize().scale(-0.18 * Math.min(3, out.length() - 2));
            who.setDeltaMovement(who.getDeltaMovement().scale(0.4).add(pull.x, 0, pull.z));
            who.syncVelocity = true;
        });
    }

    @Override
    protected void onPhase(int phase) {
        super.onPhase(phase);
        this.sound(Sounds.CHAIN_BREAK, 4, 0.8F);
        this.say("free");
    }

    @Override
    protected void onReset() {
        this.bound.clear();
    }

    // ---- what he is like

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.BREAD) || this.state() != State.FIGHTING || this.under) return super.mobInteract(player, hand);
        if (this.level().isClientSide()) return InteractionResult.SUCCESS;
        if (this.level().getGameTime() < this.fed) return InteractionResult.FAIL;
        this.fed = this.level().getGameTime() + 1200;
        stack.consume(1, player);
        this.sound(Sounds.WHINE, 3, 0.5F);
        this.say("bread");
        this.stun(140);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isInvulnerable() {
        return this.under || super.isInvulnerable();
    }

    @Override
    protected float defend(DamageSource source, float amount) {
        return this.under ? 0 : amount;
    }

    @Override
    protected void stopAttack() {
        this.under = false;
        super.stopAttack();
    }

    @Override
    public Vec3 mouth() {
        return this.ahead(2.5, 2.6, 0);
    }

    @Override
    public SoundEvent voice() {
        return Sounds.GARM_GROWL;
    }

    @Override
    public float pitch() {
        return 1;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Sounds.WHINE;
    }
}
