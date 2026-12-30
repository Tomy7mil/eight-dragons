package olympus.boss;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Sounds;
import olympus.Theme;
import olympus.entity.Apparition;
import olympus.entity.Figure;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The one who changes. A salmon, a fly, a falcon, your own face or that of a god: and for everything there is a fair sign. His reflections cast no shadow and hold the
 * knife in the other hand; only what is announced on the floor can hurt; and the serpent over him drips for him as well as for you.
 */
final class Loki extends Boss {
    private static final EntityDimensions BIRD = EntityDimensions.scalable(1.6F, 1.3F), FISH = EntityDimensions.scalable(1.5F, 1.4F), FLY = EntityDimensions.scalable(1, 1);

    /** a god of smoke: who, what he does, when it lands and how far it reaches */
    private record Mask(BossKind who, String move, int blow, double radius) {
    }

    private static final List<Mask> MASKS = List.of(new Mask(BossKind.ZEUS, "clap", 14, 4), new Mask(BossKind.HADES, "sweep", 15, 4.2), new Mask(BossKind.POSEIDON, "nail", 18, 4), new Mask(BossKind.THOR, "cleave", 18, 4), new Mask(BossKind.MINOTAUR, "cleave", 18, 3.8));

    private final List<Figure> mirrors = new ArrayList<>();
    @Nullable
    private Figure serpent, loot;
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    /** how long the line of his dive is */
    private double flown = 16;
    private boolean among, small;
    /** whose blade has lost its edge, until when, and how many blows still buy it back */
    @Nullable
    private Player robbed;
    private long until, drip, looked;
    private int owed;

    Loki(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.LOKI);
    }

    @Override
    protected float[] thresholds() {
        return new float[]{0.66F, 0.33F};
    }

    @Override
    protected EntityDimensions room(String shape) {
        return switch (shape) {
            case "loki_falcon" -> BIRD;
            case "loki_salmon" -> FISH;
            case "loki_fly" -> FLY;
            default -> null;
        };
    }

    @Override
    protected void addAttacks() {
        this.add("stabs").range(0, 3.4).weight(16).pause(8).lock(16).at(1, () -> this.tellCone(3.8, 34, 6)).at(7, () -> this.stab(0.55F, 0.4)).at(8, () -> this.tellCone(3.8, 34, 5)).at(13, () -> this.stab(0.55F, 0.5)).at(14, () -> this.tellCone(4.2, 34, 6)).at(20, () -> this.stab(0.95F, 0.7));
        this.add("knives", "throw").range(3, 26).weight(14).rest(70).lock(5).at(4, () -> {
            for (int i = -this.fan(); i <= this.fan(); i++) this.tellLane(this.position(), this.forward().yRot(i * 0.24F), 20, 0.45, 11);
        }).at(15, () -> {
            this.sound(SoundEvents.TRIDENT_THROW.value(), 1.4F, 1.6F);
            for (int i = -this.fan(); i <= this.fan(); i++) this.knife(this.hand(), this.forward().yRot(i * 0.24F), 0.75F);
        });
        // four of him, and one is he
        this.add("mirrors", "vanish").range(0, 26).weight(14).rest(420).length(128).pause(12).at(9, this::scatter).every(t -> {
            if (!this.among) return;
            int k = (t - 16) % 34;
            if (t < 16 || t > 118) return;
            if (k == 0) {
                this.aimAll();
                this.playAll("throw");
            }
            if (k == 4) this.eachOne((at, d, _) -> this.tellLane(at, d, 20, 0.5, 11));
            if (k == 15) {
                this.sound(SoundEvents.TRIDENT_THROW.value(), 1.4F, 1.6F);
                this.eachOne((at, d, he) -> this.knife(at.add(0, 2.6, 0).add(d), d, he ? 0.9F : 0.4F));
            }
        }).at(126, this::shatter);
        this.add("salmon", "vanish").range(3, 30).weight(11).rest(300).length(126).lock(1).at(9, () -> this.become("loki_salmon", SoundEvents.GENERIC_SPLASH)).every(this::swim).at(124, () -> this.become(null, SoundEvents.GENERIC_SPLASH));
        this.add("falcon", "vanish").range(5, 34).weight(11).rest(300).length(132).lock(1).at(9, () -> {
            this.become("loki_falcon", SoundEvents.PHANTOM_FLAP);
            this.setNoGravity(true);
        }).every(this::soar).at(130, () -> this.become(null, SoundEvents.PHANTOM_FLAP));
        this.add("fly", "vanish").range(4, 34).weight(11).rest(280).length(92).lock(1).at(9, () -> {
            this.become("loki_fly", SoundEvents.BEE_LOOP);
            this.setNoGravity(true);
        }).every(this::buzz);
        this.add("take").range(1, 16).weight(9).rest(560).when(() -> this.robbed == null && this.getTarget() instanceof Player p && !p.getMainHandItem().isEmpty()).at(14, this::take);
        this.add("gods", "snap").range(2, 30).weight(12).rest(260).pause(30).at(12, () -> {
            this.sound(Sounds.SNAP, 3, 1);
            for (int i = 0; i < this.phase(); i++) this.later(i * 30, this::gods);
        });
        this.add("faces", "snap").phase(2).range(3, 26).weight(11).rest(520).when(() -> this.getTarget() instanceof Player).at(12, () -> {
            this.sound(Sounds.SNAP, 3, 1);
            this.say("faces");
            int n = 0;
            for (LivingEntity e : this.foes(this.centre(), this.kind.arena)) if (e instanceof Player p && n < this.phase() + 1) {
                StolenFace.send(this, p, this.somewhere(4, 12), 0.5F);
                n++;
            }
            if (n < 2 && this.getTarget() instanceof Player p) StolenFace.send(this, p, this.somewhere(4, 12), 0.5F);
        });
        // three slices of the floor, and then the other three
        this.add("floor", "snap").phase(3).range(0, 30).weight(13).rest(330).pause(50).at(12, () -> {
            this.sound(Sounds.SNAP, 3, 0.8F);
            double turn = this.random.nextDouble() * Math.PI;
            for (int half = 0; half < 2; half++) for (int i = 0; i < 3; i++) {
                double a = turn + (i * 2 + half) * Math.PI / 3;
                Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                this.later(half * 30, () -> this.slice(d));
            }
        });
    }

    private int fan() {
        return this.phase();
    }

    private Vec3 hand() {
        return this.ahead(1, 2.6, -0.6);
    }

    private void stab(float power, double step) {
        this.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 1.5F);
        this.slide(this.forward(), step);
        this.cone(3.8, 36, power, 0.3, 0.08);
    }

    private void knife(Vec3 at, Vec3 d, float power) {
        this.shoot(Missile.Kind.KNIFE, at, at.add(d).add(0, -0.09, 0), 1.15, power).scale(1).push(0.2);
    }

    private void smoke(Vec3 at) {
        this.fx(FxKind.IMPACT, at.add(0, 2, 0), 2, 16);
    }

    private void become(@Nullable String shape, SoundEvent sound) {
        this.smoke(this.position().add(0, -1, 0));
        this.sound(sound, 2, 1);
        this.shape(shape);
        this.small = shape != null;
        if (shape == null) {
            this.setNoGravity(false);
            Vec3 floor = this.floor(this.position());
            this.teleportTo(floor.x, floor.y, floor.z);
        }
    }

    // ---- reflections

    private interface Each {
        void act(Vec3 at, Vec3 d, boolean he);
    }

    private void eachOne(Each action) {
        action.act(this.position(), this.forward(), true);
        for (Figure mirror : this.mirrors) if (!mirror.isRemoved()) action.act(mirror.position(), Vec3.directionFromRotation(0, mirror.getYRot()), false);
    }

    private void aimAll() {
        LivingEntity target = this.getTarget();
        if (target == null) return;
        this.face(target.position(), 360);
        for (Figure mirror : this.mirrors) if (!mirror.isRemoved()) {
            mirror.look(target.position().subtract(mirror.position()).multiply(1, 0, 1));
        }
    }

    private void playAll(String move) {
        this.play(move);
        for (Figure mirror : this.mirrors) if (!mirror.isRemoved()) mirror.play(move);
    }

    private void scatter() {
        LivingEntity target = this.getTarget();
        this.smoke(this.position());
        if (target == null) return;
        this.sound(Sounds.LOKI_LAUGH, 3, 1);
        int own = this.random.nextInt(4);
        double turn = this.random.nextDouble() * Math.PI;
        this.mirrors.clear();
        for (int i = 0; i < 4; i++) {
            double a = turn + i * Math.PI / 2;
            Vec3 at = this.floor(this.inside(target.position().add(Math.cos(a) * 6.5, 1, Math.sin(a) * 6.5)));
            this.smoke(at);
            if (i == own) this.teleportTo(at.x, at.y, at.z);
            else this.mirrors.add(this.figure("loki~", at, 0).size(this.kind.width, this.kind.height).shadowless().life(140).strikable(_ -> this.strikeMirror(at)));
        }
        this.among = true;
        this.aimAll();
    }

    private void strikeMirror(Vec3 at) {
        this.mirrors.removeIf(m -> {
            if (m.position().distanceToSqr(at) > 0.5) return false;
            m.discard();
            return true;
        });
        this.smoke(at);
        this.soundAt(at, Sounds.GLASS, 2, 1.2F);
    }

    private void shatter() {
        if (!this.among) return;
        this.among = false;
        for (Figure mirror : this.mirrors) if (!mirror.isRemoved()) {
            this.smoke(mirror.position());
            mirror.discard();
        }
        this.mirrors.clear();
        this.sound(Sounds.GLASS, 2, 0.9F);
    }

    /** a place of his arena, so that nobody is called out of it */
    private Vec3 inside(Vec3 at) {
        Vec3 out = at.subtract(this.centre()).multiply(1, 0, 1);
        double most = this.kind.arena * 0.8;
        return out.length() < most ? at : this.centre().add(out.normalize().scale(most)).add(0, 1, 0);
    }

    // ---- shapes

    /** five leaps from pool to pool. Whoever strikes him in the air, or has a rod, has him */
    private void swim(int t) {
        if (t < 12 || t > 121) return;
        int k = (t - 12) % 22;
        if (k == 0) {
            this.from = this.position();
            LivingEntity target = this.getTarget();
            this.to = this.floor(this.inside(target != null && (t - 12) / 22 % 2 == 0 ? target.position() : this.somewhere(3, 14)));
            Payloads.fx(this.server(), FxKind.TELL_CIRCLE, Theme.WATER, this.to, 2.7F, Math.max(2, Math.round(21 / this.tempo())));
            Payloads.fx(this.server(), FxKind.IMPACT, Theme.WATER, this.from, 1.8F, 12);
            this.face(this.to, 360);
        }
        double x = (k + 1) / 22.0;
        Vec3 at = this.from.lerp(this.to, x).add(0, Math.sin(x * Math.PI) * 4.2, 0);
        this.setPos(at);
        if (k != 21) return;
        Payloads.fx(this.server(), FxKind.IMPACT, Theme.WATER, this.to, 2.7F, 16);
        this.sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6F, 0.8F);
        this.circle(Theme.WATER, this.to, 2.7, 0.9F, 0.5, 0.35);
    }

    /** three dives along a line that is shown, with a rain of feathers between them */
    private void soar(int t) {
        if (t < 12) return;
        int k = (t - 12) % 38;
        LivingEntity target = this.getTarget();
        if (k == 0) {
            Vec3 aim = target == null ? this.centre() : target.position(), d = aim.subtract(this.position()).multiply(1, 0, 1);
            d = d.length() < 2 ? this.forward() : d.normalize();
            this.from = this.position();
            this.to = d;
        }
        // climbs behind the line, always over the floor of his cave and under its roof
        if (k < 12) {
            Vec3 high = this.floor(this.position()).add(0, 5.5, 0);
            this.move(MoverType.SELF, new Vec3(0, (high.y - this.getY()) * 0.2, 0));
            if (target != null) this.face(target.position(), 30);
            return;
        }
        if (k == 12) {
            Vec3 aim = target == null ? this.centre() : target.position();
            this.to = aim.subtract(this.position()).multiply(1, 0, 1);
            double far = Math.clamp(this.to.length() + 7, 10, 22);
            this.to = this.to.lengthSqr() < 1 ? this.forward() : this.to.normalize();
            this.from = this.position();
            Vec3 low = this.floor(this.from);
            this.tellLane(low, this.to, far, 1.5, 10);
            this.flown = far;
            this.play("dive");
        }
        if (k < 22) return;
        double x = (k - 21) / 16.0;
        Vec3 floor = this.floor(this.position()), next = this.from.add(this.to.scale(this.flown * x)).add(0, -4.6 * Math.sin(x * Math.PI), 0);
        this.face(this.position().add(this.to), 360);
        this.move(MoverType.SELF, next.subtract(this.position()));
        if (this.getY() < floor.y + 0.3) this.setPos(this.getX(), floor.y + 0.3, this.getZ());
        this.touch(0.5, 1, 0.8, 0.3);
        if (k == 37) {
            this.play(null);
            for (int i = 0; i < 4 + this.phase(); i++) {
                Vec3 spot = this.somewhere(2, 15);
                this.tellCircle(spot, 1, 14);
                this.later(8, () -> this.shoot(Missile.Kind.FEATHER, spot.add(0, 9, 0), spot, 1.2, 0.5F).scale(2));
            }
        }
    }

    /** goes around somebody's ears, and then somebody stands behind them */
    private void buzz(int t) {
        if (t < 12) return;
        LivingEntity target = this.getTarget();
        if (t < 62) {
            if (target == null) return;
            double a = t * 0.33, r = 3.4 - 0.6 * Math.sin(t * 0.2);
            Vec3 at = target.position().add(Math.cos(a) * r, 1.3 + 0.7 * Math.sin(t * 0.27), Math.sin(a) * r);
            this.face(at, 360);
            this.move(MoverType.SELF, at.subtract(this.position()).scale(0.35));
            if (t % 12 == 0) this.sound(Sounds.BUZZ, 1.2F, 1);
            if (t % 25 == 0) {
                this.hit(target, Theme.GUILE, 0.25F, this.position(), 0, 0);
                this.weaken(target, MobEffects.SLOWNESS, 40, 0);
            }
            return;
        }
        if (t == 62) {
            this.to = target == null ? this.position() : this.floor(this.inside(target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(1.4)).add(0, 0.5, 0)));
            this.tellCircle(this.to, 2.8, 18);
        }
        if (t < 78) this.setPos(this.position().lerp(this.to.add(0, 1, 0), 0.15));
        if (t == 78) {
            this.teleportTo(this.to.x, this.to.y, this.to.z);
            this.become(null, SoundEvents.PLAYER_ATTACK_SWEEP);
            if (target != null) this.face(target.position(), 360);
            this.play("sweep");
            this.fx(FxKind.SLASH, this.position().add(0, 1.6, 0), this.forward(), 2.8F, 0, 8);
        }
        if (t == 80) this.circle(this.position(), 2.8, 1.1F, 0.7, 0.3);
    }

    // ---- tricks

    private void take() {
        if (!(this.getTarget() instanceof ServerPlayer player) || player.getMainHandItem().isEmpty() || this.distanceTo(player) > 20) return;
        ItemStack stack = player.getMainHandItem();
        Payloads.fx(this.server(), FxKind.TETHER, Theme.GUILE, player.getBoundingBox().getCenter(), Vec3.ZERO, 1, 0, 14, this.getId());
        this.sound(SoundEvents.ENCHANTMENT_TABLE_USE, 2, 0.6F);
        // the thing itself never leaves the hand of its owner: only its edge does, and what one sees over his palm is a picture
        this.robbed = player;
        this.owed = 3;
        this.until = this.level().getGameTime() + 200;
        this.loot = this.figure("", this.ahead(0.4, 4, 1.4), 0).item(stack).scale(1.2F).shadowless().bright().each(f -> f.setPos(this.ahead(0.4, 3.6 + 0.12 * Math.sin(this.tickCount * 0.12), 1.5)));
        player.sendOverlayMessage(Component.translatable("message.olympus_wrath.loki.takes", stack.getHoverName()));
    }

    private void giveBack() {
        if (this.robbed == null) return;
        if (this.loot != null) {
            Payloads.fx(this.server(), FxKind.TETHER, Theme.GUILE, this.loot.position(), Vec3.ZERO, 1, 0, 14, this.robbed.getId());
            this.loot.discard();
            this.loot = null;
        }
        if (this.robbed instanceof ServerPlayer player && !player.isRemoved()) player.sendOverlayMessage(Component.translatable("message.olympus_wrath.loki.returns"));
        this.sound(SoundEvents.ITEM_PICKUP, 2, 0.8F);
        this.robbed = null;
    }

    /** Two of them, and only the blow of one is real: the one that is announced on the floor. */
    private void gods() {
        LivingEntity target = this.getTarget();
        if (target == null || this.state() != State.FIGHTING) return;
        double turn = this.random.nextDouble() * Math.PI;
        int real = this.random.nextInt(2);
        for (int i = 0; i < 2; i++) {
            Mask mask = MASKS.get(this.random.nextInt(MASKS.size()));
            double a = turn + i * Math.PI;
            Vec3 at = this.floor(this.inside(target.position().add(Math.cos(a) * 3.6, 1, Math.sin(a) * 3.6)));
            Vec3 look = target.position().subtract(at);
            Apparition.call(this.level(), mask.who, mask.move, at, (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90, 1);
            if (i != real) continue;
            Payloads.fx(this.server(), FxKind.TELL_CIRCLE, mask.who.theme, at, (float) mask.radius, mask.blow);
            this.later(mask.blow, () -> {
                Payloads.fx(this.server(), FxKind.IMPACT, mask.who.theme, at, (float) mask.radius, 18);
                this.soundAt(at, SoundEvents.GENERIC_EXPLODE.value(), 1.4F, 0.9F);
                this.circle(mask.who.theme, at, mask.radius, 1, 0.7, 0.35);
            });
        }
    }

    private void slice(Vec3 d) {
        Vec3 centre = this.floor(this.centre());
        double reach = this.kind.arena * 0.85;
        Payloads.fx(this.server(), FxKind.TELL_CONE, this.kind.theme, centre, d, (float) reach, 30, 26, -1);
        this.later(26, () -> {
            for (int i = 1; i < 6; i++) {
                Vec3 at = this.floor(centre.add(d.scale(reach * i / 6)));
                this.fx(FxKind.IMPACT, at, 2.4F, 14);
            }
            this.soundAt(centre.add(d.scale(6)), SoundEvents.FIRECHARGE_USE, 2, 0.6F);
            for (LivingEntity e : this.foes(centre, reach)) {
                Vec3 to = e.position().subtract(centre).multiply(1, 0, 1);
                if (Math.abs(e.getY() - centre.y) > 4 || to.length() > 0.5 && to.normalize().dot(d) < 0.866) continue;
                if (this.hit(e, this.kind.theme, 0.95F, centre, 0.2, 0.35)) e.igniteForSeconds(3);
            }
        });
    }

    // ---- the serpent

    private void watch(ServerLevel level) {
        long now = level.getGameTime();
        if ((this.serpent == null || this.serpent.isRemoved()) && now > this.looked) {
            this.looked = now + 100;
            BlockPos home = this.home();
            for (int y = 9; y < 26; y++) if (!level.getBlockState(home.above(y)).getCollisionShape(level, home.above(y)).isEmpty()) {
                this.serpent = Figure.place(this, "serpent", new Vec3(home.getX() + 0.5, home.getY() + y, home.getZ() + 0.5), this.getYRot()).size(6, 1);
                break;
            }
        }
        if (this.state() != State.FIGHTING || this.getTarget() == null) return;
        if (this.drip == 0) this.drip = now + 160;
        if (now < this.drip) return;
        this.drip = now + 190 - 30L * this.phase();
        Vec3 at = this.floor(this.inside(this.getTarget().position()));
        if (this.serpent != null) this.serpent.play("drip");
        Payloads.fx(level, FxKind.TELL_CIRCLE, Theme.VENOM, at, 2.6F, 34);
        this.later(20, () -> this.shoot(Theme.VENOM, Missile.Kind.GLOB, at.add(0, 7.5, 0), at, 0.35, 0).scale(2));
        this.later(34, () -> {
            Payloads.fx(level, FxKind.IMPACT, Theme.VENOM, at, 2.6F, 18);
            this.soundAt(at, Sounds.HISS, 1.4F, 0.6F);
            for (LivingEntity e : this.foes(at, 2.6)) if (this.hit(e, Theme.VENOM, 0.8F, at, 0.2, 0.1)) this.weaken(e, MobEffects.POISON, 100, 1);
            this.zone(Theme.VENOM, Zone.Kind.VENOM, at, 2.4F, 90, 0.2F);
            // it falls on whoever is there. When it finds him, the earth shakes
            if (this.position().subtract(at).horizontalDistance() > 2.6 + this.getBbWidth() / 2 || this.getY() > at.y + 2 || this.state() != State.FIGHTING) return;
            this.say("venom");
            this.sound(Sounds.LOKI_CRY, 4, 1);
            this.stun(110);
            this.ripple(at, 20, 0.7, 0.6F);
            this.later(16, () -> this.ripple(at, 20, 0.7, 0.6F));
        });
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        this.watch(level);
        if (this.robbed != null && (level.getGameTime() > this.until || this.robbed.isRemoved() || !this.robbed.isAlive())) this.giveBack();
        // a fisherman needs no knife
        if (this.small && this.shape().equals("loki_salmon")) for (ServerPlayer p : level.players()) if (p.fishing != null && p.fishing.getHookedIn() == this) {
            this.caught(140);
            break;
        }
    }

    private void caught(int ticks) {
        this.stopAttack();
        this.say("caught");
        this.stun(ticks);
    }

    @Override
    protected float defend(DamageSource source, float amount) {
        if (this.robbed != null && source.getEntity() == this.robbed) {
            amount *= 0.5F;
            if (--this.owed <= 0) this.giveBack();
        }
        if (this.among && source.getEntity() instanceof LivingEntity) {
            this.shatter();
            this.later(1, () -> this.caught(70));
        } else if (this.small && source.getEntity() instanceof LivingEntity && this.random.nextInt(this.shape().equals("loki_fly") ? 1 : 3) == 0) this.later(1, () -> {
            if (this.small) this.caught(60);
        });
        return amount;
    }

    @Override
    protected void stopAttack() {
        this.shatter();
        if (this.small) this.become(null, Sounds.CLOTH);
        super.stopAttack();
    }

    @Override
    protected boolean floats() {
        return this.small;
    }

    @Override
    protected void onPhase(int phase) {
        super.onPhase(phase);
        this.sound(Sounds.LOKI_LAUGH, 4, 1);
        this.say("phase" + phase);
    }

    @Override
    protected void onReset() {
        this.giveBack();
        this.drip = 0;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide() && this.isDeadOrDying()) {
            this.giveBack();
            this.say("end");
        }
    }

    @Override
    protected float stride() {
        return 6.5F;
    }

    @Override
    public SoundEvent voice() {
        return Sounds.LOKI_LAUGH;
    }

    @Override
    public float pitch() {
        return 1;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_ATTACK_NODAMAGE;
    }
}
