package dragondeep.mob;

import dragondeep.Content;
import dragondeep.noise.Noise;
import dragonlegends.fight.Feat;
import dragonlegends.fight.Legend;
import dragonlegends.fight.Pose;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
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
 * How Hondura fights. In all phases her hands and her weight; from the second one on her chest opens and the bell in it speaks; in the third the vault comes down. Every now and then she holds
 * still and listens: whoever is silent as long as she does so is not there for her, and if nobody makes a sound she bends down to look for them, with her heart open.
 */
final class HonduraFight extends Legend {
    private final Hondura her;
    private final Set<UUID> loud = new HashSet<>();
    private final Map<UUID, Vec3> stood = new HashMap<>();
    /** how loud each one was a moment ago: what was heard before she held her breath does not count */
    private final Map<UUID, Float> was = new HashMap<>();
    private Vec3 run = Vec3.ZERO;
    private int tired;

    HonduraFight(Hondura her) {
        super(her, Theme.SOUL, 20);
        this.her = her;
        this.fill();
    }

    @Override
    protected double endurance() {
        return 4.8;
    }

    @Override
    protected float[] thresholds() {
        return new float[]{0.68F, 0.34F};
    }

    @Override
    protected boolean ready() {
        return this.her.state() == Hondura.State.AWAKE;
    }

    @Override
    protected @Nullable LivingEntity prey() {
        return this.her.getTarget();
    }

    boolean occupied() {
        return this.now != null || this.stun > 0 || this.immune;
    }

    void reset() {
        this.phase = 1;
        this.stun = this.tired = 0;
        this.immune = false;
        this.calm = 30;
    }

    @Override
    protected void end() {
        super.end();
        this.loud.clear();
        this.immune = false;
    }

    /** Her poses are the moves of her own rig: the names of the feats say which. */
    @Override
    protected void show(Pose pose, int length) {
        this.her.tempo(this.tempo());
        if (pose == Pose.STUNNED) this.her.play("stun");
        else if (pose == Pose.NONE) {
            if (this.now == null) this.her.play(null);
        } else this.her.play(this.now == null ? "phase" : this.now.name.equals("swipe") && this.random.nextBoolean() ? "swipe2" : this.now.name);
    }

    private Feat feat(String name) {
        return this.add(name, Pose.CAST, Math.round(this.her.rig.move(name).length));
    }

    void cry() {
        this.sound(SoundEvents.WARDEN_ROAR, 9, 0.5F);
        Payloads.fx(this.level(), FxKind.ROAR, this.theme, this.head(), this.forward(), 14, 0, 26, this.her.getId());
        for (LivingEntity e : this.foes(this.her.position(), 10)) this.blow(e, e.position().subtract(this.her.position()), 1.1, 0.3);
    }

    private Vec3 head() {
        return this.her.position().add(this.forward().scale(5)).add(0, 7.2, 0);
    }

    private Vec3 heart() {
        return this.her.position().add(this.forward().scale(2)).add(0, 5.6, 0);
    }

    /** What is left of a blow. */
    @net.neoforged.fml.common.EventBusSubscriber(modid = dragondeep.DragonDeep.ID)
    static final class Skin {
        @net.neoforged.bus.api.SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
        static void onHurt(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
            if (event.getEntity() instanceof Hondura her && her.fight != null && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setNewDamage(her.fight.hurt(event.getNewDamage()));
        }
    }

    private void fill() {
        this.feat("swipe").range(0, 9.5).weight(14).rest(26).pause(12).lock(12).at(2, () -> this.tellCone(this.forward(), 11, 62, 16)).at(18, () -> {
            this.sound(SoundEvents.WARDEN_ATTACK_IMPACT, 5, 0.7F);
            Payloads.fx(this.level(), FxKind.SLASH, this.theme, this.her.position().add(0, 3, 0), this.forward(), 11, this.random.nextInt(2), 9, this.her.getId());
            this.cone(this.forward(), 11, 62, 1.1F, 1.2, 0.35);
        });
        this.feat("slam").range(0, 12.5).weight(13).rest(110).pause(16).lock(18).at(3, () -> this.tellCircle(this.ahead(6.5), 7, 23)).at(26, () -> {
            Vec3 at = this.ahead(6.5);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 5, 0.5F);
            this.fx(FxKind.IMPACT, at, 7, 22);
            this.fx(FxKind.RUBBLE, at, 6, 24);
            this.circle(at, 7, 1.45F, 1, 0.6);
            this.ripple(at, 26, 0.72, 0.75F);
            if (this.phase > 1) this.later(16, () -> this.ripple(at, 22, 0.6, 0.6F));
        });
        this.feat("charge").range(9, 34).weight(12).rest(200).pause(18).lock(14).at(3, () -> {
            this.run = this.forward();
            this.tellLane(this.her.position(), this.forward(), 30, 3.4, 16);
            this.sound(SoundEvents.WARDEN_ANGRY, 6, 0.5F);
        }).at(15, () -> this.run = this.forward()).every(t -> {
            if (t < 18 || t > 48) return;
            this.her.setDeltaMovement(this.run.x * 0.78, this.her.getDeltaMovement().y, this.run.z * 0.78);
            this.her.syncVelocity = true;
            if (t % 5 == 0) this.sound(SoundEvents.WARDEN_STEP, 6, 0.6F);
            if (t % 3 == 0) for (LivingEntity e : this.foes(this.her.position().add(this.run.scale(1.8)), 3.2)) if (this.hit(e, 1.2F, this.her.position(), 0, 0)) this.blow(e, this.run, 1.5, 0.5);
            // the wall of her own cradle: she runs her head against it
            if (this.her.horizontalCollision && t > 24) {
                this.cry(at -> this.fall(FxKind.RUBBLE, at, 2.6, 24, 0.8F, null), 5);
                this.stun(70);
            }
        });
        // the bell in her chest: a hum along a line, and then all the noise that she has kept
        this.feat("boom").phase(2).range(4, 40).weight(13).rest(170).pause(18).lock(24).at(4, () -> this.fx(FxKind.CHARGE, this.heart(), 4, 28)).at(14, () -> {
            this.tellLane(this.her.position(), this.forward(), 40, 3, 20);
            this.sound(SoundEvents.WARDEN_SONIC_CHARGE, 7, 0.7F);
        }).at(34, () -> {
            Vec3 d = this.forward(), at = this.her.position();
            this.sound(SoundEvents.WARDEN_SONIC_BOOM, 9, 0.5F);
            this.sound(Content.CALM_BELL_RING.get(), 8, 0.4F);
            Payloads.fx(this.level(), FxKind.BEAM, this.theme, this.heart(), this.heart().add(d.scale(40)).subtract(0, 2, 0), 3, 0, 13, -1);
            this.lane(at, d, 40, 3, 1.5F, 1.6, 0.4);
        }).every(t -> {
            if (this.phase < 3 || t != 40 && t != 46) return;
            Vec3 d = turn(this.forward(), t == 40 ? 38 : -38);
            this.wall(this.her.position().add(d.scale(3)), d, 2.2, 1, 26, 0.9F);
        });
        this.feat("scream").phase(2).range(0, 40).weight(11).rest(280).pause(16).lock(0).at(20, () -> {
            this.cry();
        }).every(t -> {
            if (t < 22 || t > 52 || t % (this.phase > 2 ? 4 : 6) != 0) return;
            // what hangs from the vault: under those who fight, and here and there
            List<LivingEntity> foes = this.foes(this.her.position(), 36);
            Vec3 at = foes.isEmpty() || this.random.nextInt(3) == 0 ? this.around(this.her.position(), 5, 24) : this.floor(foes.get(this.random.nextInt(foes.size())).position().add(this.random.nextGaussian(), 1, this.random.nextGaussian()));
            this.fall(FxKind.STRIKE, at, 2.4, 26, 0.95F, null);
        });
        this.feat("call").phase(2).range(0, 40).weight(9).rest(620).pause(14).lock(0).when(() -> this.children() < 2).at(22, () -> {
            this.sound(Content.CALM_BELL_RING.get(), 8, 0.6F);
            int n = Math.min(3, 1 + this.players(48).size());
            for (int i = 0; i < n; i++) {
                Vec3 at = this.around(this.her.position(), 9, 18);
                this.fx(FxKind.SUMMON, at, 1.6F, 30);
                this.later(26, () -> {
                    Listener one = Creatures.LISTENER.get().create(this.level(), EntitySpawnReason.MOB_SUMMONED);
                    if (one == null || !this.her.isAlive()) return;
                    one.snapTo(at.x, at.y, at.z, this.random.nextFloat() * 360, 0);
                    one.addTag("dragon_deep.child");
                    one.setPersistenceRequired();
                    one.setTarget(this.prey());
                    this.level().addFreshEntity(one);
                    one.rise();
                });
            }
        });
        // she listens: from 20 to 80 nobody should make a sound
        this.feat("hush").range(0, 40).weight(10).rest(700).pause(8).lock(0).at(1, () -> {
            this.loud.clear();
            this.sound(SoundEvents.WARDEN_SNIFF, 7, 0.4F);
            for (ServerPlayer p : this.players(44)) {
                dragondeep.Learnt.title(p, Component.empty(), Component.translatable("message.dragon_deep.hondura.hush").withStyle(ChatFormatting.AQUA));
            }
        }).at(26, () -> {
            this.stood.clear();
            this.was.clear();
            for (ServerPlayer p : this.players(44)) {
                this.stood.put(p.getUUID(), p.position());
                this.was.put(p.getUUID(), Noise.of(p));
            }
        }).every(t -> {
            if (t % 14 == 0) this.sound(SoundEvents.WARDEN_HEARTBEAT, 6, 0.5F);
            if (t < 28 || t > 80 || t % 4 != 0) return;
            for (ServerPlayer p : this.players(44)) {
                Vec3 was = this.stood.getOrDefault(p.getUUID(), p.position());
                this.stood.put(p.getUUID(), p.position());
                // who walks upright, strikes or shouts; to crouch away slowly is allowed
                float noise = Noise.of(p), before = this.was.getOrDefault(p.getUUID(), noise);
                this.was.put(p.getUUID(), noise);
                boolean heard = noise > before + 1 || p.isSwinging() || p.position().distanceTo(was) > (p.isShiftKeyDown() ? 0.7 : 0.35);
                if (!heard || !this.loud.add(p.getUUID())) continue;
                p.sendOverlayMessage(Component.translatable("message.dragon_deep.hondura.heard").withStyle(ChatFormatting.RED));
                this.sound(SoundEvents.WARDEN_TENDRIL_CLICKS, 6, 0.6F);
                this.fall(FxKind.PILLAR, this.floor(p.position()), 3, 26, 1.35F, null);
            }
        }).at(84, () -> {
            boolean here = !this.players(44).isEmpty();
            if (!here || !this.loud.isEmpty()) return;
            for (ServerPlayer p : this.players(44)) {
                p.sendOverlayMessage(Component.translatable("message.dragon_deep.hondura.lost").withStyle(ChatFormatting.AQUA));
            }
            this.stun(130);
        });
    }

    private void cry(java.util.function.Consumer<Vec3> each, int n) {
        this.sound(SoundEvents.GENERIC_EXPLODE.value(), 5, 0.4F);
        for (int i = 0; i < n; i++) each.accept(this.around(this.her.position(), 2, 12));
    }

    private int children() {
        return this.level().getEntitiesOfClass(Listener.class, this.her.getBoundingBox().inflate(50), l -> l.isAlive() && l.entityTags().contains("dragon_deep.child")).size();
    }

    private Vec3 ahead(double d) {
        return this.floor(this.her.position().add(this.forward().scale(d)).add(0, 0.5, 0));
    }

    /** After some great things she bows her head for a moment. */
    @Override
    protected void stop() {
        Feat did = this.now;
        super.stop();
        if (did == null || did.name.equals("swipe") || ++this.tired < 4) return;
        this.tired = 0;
        this.stun(76);
        this.sound(SoundEvents.WARDEN_TENDRIL_CLICKS, 6, 0.4F);
    }

    @Override
    protected void onPhase(int phase) {
        this.tired = this.stun = 0;
        this.immune = true;
        this.calm = 80;
        this.her.tempo(1);
        this.her.play("phase");
        for (ServerPlayer p : this.players(60)) p.sendOverlayMessage(Component.translatable("message.dragon_deep.hondura.phase" + phase).withStyle(ChatFormatting.AQUA));
        this.later(40, () -> {
            this.cry();
            this.fx(FxKind.ERUPT, this.her.position(), 7, 26);
            this.ripple(this.her.position(), 30, 0.8, 0.8F);
        });
        this.later(74, () -> {
            this.immune = false;
            this.her.tempo(this.tempo());
            this.her.play(null);
        });
    }
}
