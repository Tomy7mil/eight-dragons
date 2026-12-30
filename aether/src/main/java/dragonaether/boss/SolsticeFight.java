package dragonaether.boss;

import dragonaether.Content;
import dragonaether.block.LiquidAether;
import dragonaether.effect.Colds;
import dragonaether.mob.Creatures;
import dragonaether.mob.HoarSkeleton;
import dragonlegends.fight.Feat;
import dragonlegends.fight.Legend;
import dragonlegends.fight.Pose;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import olympus.Theme;
import olympus.entity.Missile;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * How the Solstice fights, by the rules of a clock. It drives hours into the ground, and they are the only shelter from its light. The shadow of its hand goes round the field: one walks ahead of it, or jumps over it.
 * It rings a bell three times, and after the third stroke nobody may move. After the light and after the shadow it is tired for a moment, and hangs low.
 */
final class SolsticeFight extends Legend {
    private static final double SIGHT = 40, SHADOW = 21;
    /** the hand of the clock turns so many degrees in a tick */
    private static final double TURN = 2.7;
    private final Solstice it;
    private final Set<Integer> swept = new HashSet<>(), lit = new HashSet<>();
    private final Map<UUID, Vec3> stood = new HashMap<>();
    private final Set<UUID> moved = new HashSet<>();
    private double hand;
    private Vec3 where = Vec3.ZERO;

    SolsticeFight(Solstice it) {
        super(it, Theme.TIME, 14);
        this.it = it;
        this.fill();
    }

    @Override
    protected double endurance() {
        return 3.6;
    }

    @Override
    protected float[] thresholds() {
        return new float[]{0.5F, 0.25F};
    }

    @Override
    protected boolean ready() {
        return this.it.state() == Solstice.State.AWAKE;
    }

    @Override
    protected @Nullable LivingEntity prey() {
        return this.it.getTarget();
    }

    @Override
    protected void end() {
        super.end();
        this.immune = false;
        if (this.it.level() instanceof net.minecraft.server.level.ServerLevel) this.shelters(60).forEach(Hour::crumble);
    }

    boolean occupied() {
        return this.now != null || this.stun > 0 || this.immune;
    }

    /** Whether it stays where it is. */
    boolean stays() {
        return this.stun > 0 || this.immune || this.now != null && !this.now.name.equals("hail");
    }

    double keeps() {
        return this.phase > 1 ? 6 : 7.5;
    }

    /** How high it floats: over everybody when it lifts the light, nearly on the floor when it is tired. */
    double rises() {
        return this.stun > 0 ? 0.1 : this.now != null && this.now.name.equals("light") ? 3.4 : 0.9;
    }

    Vec3 ground(Vec3 at) {
        return this.floor(at);
    }

    @Override
    protected void still() {
    }

    @Override
    protected void show(Pose pose, int length) {
        this.it.tempo(this.tempo());
        if (pose == Pose.STUNNED) this.it.play("daze");
        else if (pose == Pose.NONE) {
            if (this.now == null) this.it.play(null);
        } else if (this.now != null) this.it.play(this.now.name);
    }

    /** Nobody lands in the white sea by a blow of its: where that is behind somebody, they are only lifted off their feet. */
    @Override
    protected void blow(LivingEntity target, Vec3 away, double push, double up) {
        Vec3 way = away.multiply(1, 0, 1).normalize();
        for (double d = 1.5; d <= 2 + push * 7; d += 1.5) if (this.wet(target.position().add(way.scale(d)))) {
            super.blow(target, away, push * 0.12, Math.min(up, 0.25));
            return;
        }
        super.blow(target, away, push, up);
    }

    private boolean wet(Vec3 at) {
        for (int y = 1; y > -14; y--) {
            BlockPos p = BlockPos.containing(at.add(0, y, 0));
            if (this.level().getFluidState(p).is(LiquidAether.TAG)) return true;
            if (this.level().getBlockState(p).isSolidRender()) return false;
        }
        return false;
    }

    private Feat feat(String name) {
        return this.add(name, Pose.CAST, Math.round(this.it.rig.move(name).length));
    }

    private List<Hour> shelters(double far) {
        return this.level().getEntitiesOfClass(Hour.class, this.it.getBoundingBox().inflate(far), Hour::isAlive);
    }

    private void drive(Vec3 at) {
        List<Hour> all = this.shelters(60);
        // never more than five, and never two in one place
        if (all.stream().anyMatch(h -> h.position().distanceTo(at) < 2)) return;
        if (all.size() >= 5) all.stream().max(java.util.Comparator.comparingInt(h -> h.tickCount)).ifPresent(Hour::crumble);
        Hour.drive(this.level(), at, this.random.nextInt(4) * 45);
    }

    /** One of its hours is lost: it comes down not far from it, and stays there. */
    void loses(int hour) {
        this.sound(Content.SOLSTICE_BELL.get(), 5, 1.3F);
        Vec3 at = this.around(this.it.position(), 5, 11);
        this.fall(FxKind.IMPACT, at, 2.2, 24, 0.8F, null);
        this.later(20, () -> this.drive(at));
        for (ServerPlayer p : this.players(60)) p.sendOverlayMessage(Component.translatable("message.dragon_aether.solstice.hours", hour).withStyle(ChatFormatting.GOLD));
    }

    private void tell(String what, ChatFormatting colour) {
        for (ServerPlayer p : this.players(50)) p.sendOverlayMessage(Component.translatable("message.dragon_aether.solstice." + what).withStyle(colour));
    }

    private void fill() {
        // an hour into the ground, where somebody stands: 18
        this.feat("strike").range(0, 13).weight(15).rest(30).pause(12).lock(11).at(1, () -> {
            LivingEntity prey = this.prey();
            this.where = this.floor(prey == null ? this.it.position().add(this.forward().scale(5)) : prey.position());
            Vec3 way = this.where.subtract(this.it.position()).multiply(1, 0, 1);
            if (way.length() > 11) this.where = this.floor(this.it.position().add(way.normalize().scale(11)));
            this.tellCircle(this.where, 3.4, 17);
            this.sound(Content.SOLSTICE_TICK.get(), 4, 0.8F);
        }).at(18, () -> {
            this.sound(Content.SOLSTICE_BELL.get(), 5, 0.6F);
            this.fx(FxKind.IMPACT, this.where, 3.4F, 18);
            this.circle(this.where, 3.4, 1.1F, 0.8, 0.45);
            this.drive(this.where);
            if (this.phase > 1) this.ripple(this.where, 15, 0.55, 0.7F);
        });
        // splinters: 14, 20, 26
        this.feat("hail").range(5, 45).weight(13).rest(50).pause(12).lock(27).at(2, () -> this.fx(FxKind.GATHER, this.hand(), 1.6F, 12)).at(14, this::splinters).at(20, this::splinters).at(26, this::splinters);
        // the light, from 26 to 60. There is always something to stand behind
        this.feat("light").range(0, 45).weight(12).rest(420).pause(10).lock(0).at(1, () -> {
            this.lit.clear();
            this.tell("light", ChatFormatting.YELLOW);
            this.sound(Content.SOLSTICE_LIGHT.get(), 7, 1);
            this.fx(FxKind.GATHER, this.hand().add(0, 3, 0), 3, 26);
            for (ServerPlayer p : this.players(SIGHT)) {
                if (this.shelters(SIGHT).stream().anyMatch(h -> h.distanceTo(p) < 11)) continue;
                Vec3 at = this.around(p.position(), 3, 6);
                this.fx(FxKind.TELL_CIRCLE, at, 1.4F, 10);
                this.later(8, () -> this.drive(at));
            }
        }).every(t -> {
            if (t < 26 || t > 60) return;
            Vec3 sun = this.sun();
            if (t % 2 == 0) this.level().sendParticles(Content.DAWN_MOTE.get(), sun.x, sun.y, sun.z, 14, 0.5, 0.5, 0.5, 0.15);
            if (t % 6 != 2) return;
            this.fx(FxKind.IMPACT, sun, 3.2F, 9);
            for (LivingEntity e : this.foes(this.it.position(), SIGHT)) if (!this.sheltered(sun, e)) this.hit(e, 0.42F, sun, 0, 0);
        }).at(61, () -> this.shelters(SIGHT).stream().filter(h -> this.lit.contains(h.getId())).forEach(Hour::bear)).at(74, () -> this.stun(56));
        // the shadow of the hand, from 30 to 110
        this.feat("sweep").range(0, 30).weight(12).rest(360).pause(10).lock(20).at(2, () -> {
            this.swept.clear();
            this.tell("shadow", ChatFormatting.AQUA);
            this.sound(Content.SOLSTICE_VOICE.get(), 5, 0.8F);
            Vec3 f = this.forward();
            // it begins where nobody is, behind its back
            this.hand = Math.toDegrees(Math.atan2(f.x, f.z)) + 180;
            this.tellLane(this.floor(this.it.position()), way(this.hand), SHADOW, 1, 26);
        }).every(t -> {
            if (t < 30 || t > 110) return;
            this.hand += TURN;
            if (t % 9 == 0) this.sound(Content.SOLSTICE_TICK.get(), 5, 1 + (t % 18 == 0 ? 0.2F : 0));
            Vec3 middle = this.floor(this.it.position());
            for (int k = 0; k < (this.phase > 2 ? 2 : 1); k++) {
                Vec3 d = way(this.hand + 180 * k);
                if (t % 2 == 0) Payloads.fx(this.level(), FxKind.TELL_LANE, Theme.VOID, middle, d, (float) SHADOW, 0.7F, 4, -1);
                for (double r = 2; r < SHADOW; r += 2.5) if ((t + (int) r) % 3 == 0) this.level().sendParticles(Content.DUSK_MOTE.get(), middle.x + d.x * r, middle.y + 0.3, middle.z + d.z * r, 1, 0.1, 0.1, 0.1, 0);
                for (LivingEntity e : this.foes(middle, SHADOW)) {
                    Vec3 to = e.position().subtract(middle);
                    double along = to.x * d.x + to.z * d.z, side = Math.abs(to.x * d.z - to.z * d.x);
                    // over it one can jump; and behind an hour it is only the shadow of the hour
                    if (along < 1.2 || side > 0.6 + e.getBbWidth() / 2 || Math.abs(to.y) > 5 || !e.onGround() && e.getY() - this.floor(e.position()).y > 0.35 || !this.swept.add(e.getId())) continue;
                    if (this.hit(e, 1.05F, middle, 0, 0)) this.blow(e, d.yRot((float) (Math.PI / 2)), 0.9, 0.4);
                    int id = e.getId();
                    this.later(24, () -> this.swept.remove(id));
                }
            }
        }).at(122, () -> this.stun(56));
        // the bell: 12, 32, 52. From 58 to 82 whoever moves is struck
        this.feat("toll").range(0, 45).weight(11).rest(480).pause(14).lock(0).at(1, () -> this.tell("bell", ChatFormatting.LIGHT_PURPLE)).at(12, () -> this.ring(0.9F)).at(32, () -> this.ring(0.9F)).at(52, () -> {
            this.ring(0.6F);
            this.tell("still", ChatFormatting.RED);
            this.moved.clear();
            this.stood.clear();
        }).every(t -> {
            if (t < 58 || t > 82) return;
            for (ServerPlayer p : this.players(46)) {
                Vec3 was = this.stood.putIfAbsent(p.getUUID(), p.position());
                if (t == 58) this.level().sendParticles(p, Content.ANIMA.get(), true, true, p.getX(), p.getY() + 1, p.getZ(), 20, 0.5, 0.8, 0.5, 0.01);
                if (was == null || p.position().subtract(was).horizontalDistance() < 0.45 || !this.moved.add(p.getUUID())) continue;
                this.fall(FxKind.PILLAR, this.floor(p.position()), 2.4, 16, 1.35F, e -> Colds.chill(e, 60, 1));
                this.sound(p.position(), Content.CHILL.get(), 2, 0.7F);
            }
        });
    }

    /** A bell that one sees as well as hears. */
    private void ring(float pitch) {
        this.sound(Content.SOLSTICE_BELL.get(), 8, pitch);
        this.fx(FxKind.ROAR, this.it.position().add(0, 3.4, 0), this.forward(), 9, 0, 18);
    }

    private static Vec3 way(double degrees) {
        return new Vec3(Math.sin(Math.toRadians(degrees)), 0, Math.cos(Math.toRadians(degrees)));
    }

    private Vec3 hand() {
        Vec3 f = this.forward();
        return this.it.position().add(f.scale(1.2)).add(-f.z * -0.9, 3.6, f.x * -0.9);
    }

    /** From where the light comes. */
    private Vec3 sun() {
        return this.it.position().add(0, 6.2, 0);
    }

    /** Behind stone, or behind one of the hours, nothing happens to anybody. */
    private boolean sheltered(Vec3 sun, LivingEntity e) {
        Vec3 heart = e.position().add(0, e.getBbHeight() * 0.6, 0);
        if (this.level().clip(new ClipContext(sun, heart, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).getType() != HitResult.Type.MISS) return true;
        for (Hour h : this.shelters(SIGHT)) {
            AABB box = h.getBoundingBox().inflate(0.35, 0.3, 0.35);
            if (!box.contains(heart) && box.clip(sun, heart).isEmpty()) continue;
            this.lit.add(h.getId());
            return true;
        }
        return false;
    }

    private void splinters() {
        LivingEntity prey = this.prey();
        if (prey == null) return;
        Vec3 from = this.hand();
        this.sound(dragonaether.Voices.named("entity.solstice.shoot"), 4, 1);
        int n = this.phase > 1 ? 2 : 1;
        for (int i = -n; i <= n; i++) this.shoot(Missile.Kind.FEATHER, from, from.add(turn(prey.getBoundingBox().getCenter().subtract(from), i * 11)), 1.05, 0.5F).push(0.1).scale(1.4F).onHit(e -> Colds.chill(e, 40, 0));
    }

    private void dead() {
        int n = Math.min(3, 1 + this.players(48).size());
        for (int i = 0; i < n; i++) {
            Vec3 at = this.around(this.it.position(), 6, 13);
            // no mark of the gods: their own circle, and a light that gathers over it
            this.tellCircle(at, 1.6, 26);
            this.fx(FxKind.GATHER, at.add(0, 1.1, 0), 1.6F, 28);
            this.later(26, () -> {
                HoarSkeleton one = Creatures.HOAR_SKELETON.get().create(this.level(), EntitySpawnReason.MOB_SUMMONED);
                if (one == null || !this.it.isAlive()) return;
                one.snapTo(at.x, at.y, at.z, this.random.nextFloat() * 360, 0);
                one.finalizeSpawn(this.level(), this.level().getCurrentDifficultyAt(one.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
                one.addTag("dragon_aether.called");
                one.setTarget(this.prey());
                this.level().addFreshEntity(one);
            });
        }
    }

    @Override
    protected void onPhase(int phase) {
        this.stun = 0;
        this.immune = true;
        this.calm = 76;
        this.it.tempo(1);
        this.it.play("turn");
        this.sound(Content.SOLSTICE_VOICE.get(), 8, phase == 2 ? 0.7F : 0.55F);
        this.tell("phase" + phase, phase == 2 ? ChatFormatting.BLUE : ChatFormatting.DARK_AQUA);
        this.later(24, () -> this.it.night(true));
        this.later(46, () -> {
            this.fx(FxKind.ERUPT, this.floor(this.it.position()), 6, 26);
            this.ripple(this.floor(this.it.position()), 24, 0.6, 0.9F);
            this.dead();
        });
        this.later(72, () -> {
            this.immune = false;
            this.it.tempo(this.tempo());
            this.it.play(null);
            this.level().sendParticles(ParticleTypes.SNOWFLAKE, this.it.getX(), this.it.getY() + 3, this.it.getZ(), 80, 2, 2, 2, 0.1);
        });
    }
}
