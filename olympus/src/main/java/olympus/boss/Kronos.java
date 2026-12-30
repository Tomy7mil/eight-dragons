package olympus.boss;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Content;
import olympus.Theme;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The titan who ate his children. He stops the hours, sends them back, and lets them fall all at once. */
final class Kronos extends Boss {
    private static final int MEMORY = 70, REACH = 9;
    private final Map<Integer, Deque<Vec3>> past = new HashMap<>();
    private Missile scythe;

    Kronos(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.KRONOS);
    }

    @Override
    protected float[] thresholds() {
        return new float[]{0.66F, 0.33F};
    }

    @Override
    protected void addAttacks() {
        this.swing(this.add("cleave"), 2, 18, 7.4, 30, 1.3F, 0.6, 0.3, 2).range(0, 6).weight(12).lock(12).when(this::armed).at(18, () -> {
            Vec3 at = this.floor(this.ahead(6, 1, 0));
            this.fx(FxKind.IMPACT, at, 3, 20);
            this.sound(SoundEvents.ANVIL_LAND, 1.4F, 0.4F);
            this.zone(Zone.Kind.SAND, at, 3, 120, 0.25F);
        });
        this.swing(this.add("sweep"), 2, 15, 7.4, 90, 1, 1, 0.3, 0).range(0, 6).weight(12).when(this::armed);
        this.swing(this.add("backhand"), 2, 15, 7.4, 90, 1, 1, 0.3, 1).range(0, 6).weight(10).when(this::armed);
        this.add("throw").range(6, 30).weight(12).rest(130).when(this::armed).lock(12).at(2, () -> this.tellLane(this.position(), this.forward(), 24, 1.5, 12)).at(14, () -> {
            this.sound(SoundEvents.TRIDENT_THROW.value(), 2, 0.4F);
            this.hide("weapon", true);
            Vec3 from = this.ahead(1, 2, 0);
            this.scythe = this.shoot(Missile.Kind.SICKLE, from, from.add(this.forward()), 1, 1.2F).scale(2.6F).returning(24).push(0.8);
        });
        // whoever is near when he closes his hand stays in that moment, and the blades that hang in the air fall when it ends
        this.add("stop").range(0, 24).weight(13).rest(420).lock(26).pause(20).at(1, () -> {
            this.sound(SoundEvents.BELL_RESONATE, 5, 0.5F);
            this.tellCircle(this.position(), REACH, 25);
        }).at(26, () -> {
            this.sound(SoundEvents.BEACON_DEACTIVATE, 4, 0.4F);
            this.fx(FxKind.TIME_STOP, this.position(), REACH, Math.round(60 / this.tempo()));
            for (LivingEntity e : this.foes(this.position(), REACH)) {
                e.addEffect(new MobEffectInstance(Content.TIMELESS, 44, 0), this);
                Vec3 middle = e.getBoundingBox().getCenter();
                for (int i = 0; i < 3 + this.phase(); i++) {
                    double a = i * Math.PI * 2 / (3 + this.phase());
                    Vec3 from = middle.add(Math.cos(a) * 5, 1.4, Math.sin(a) * 5);
                    this.later(26 + i * 6, () -> this.shoot(Missile.Kind.SICKLE, from, e.getBoundingBox().getCenter(), 0.7, 0.45F).push(0.1));
                }
            }
        }).at(86, () -> this.sound(SoundEvents.BEACON_ACTIVATE, 3, 0.7F));
        this.add("clock", "call").range(0, 26).weight(12).rest(320).at(20, () -> {
            this.sound(SoundEvents.BELL_BLOCK, 5, 0.4F);
            this.zone(Zone.Kind.CLOCK, this.floor(this.centre()), this.kind.arena * 0.62F, 230, 0.6F);
        });
        this.add("sands", "stomp").range(0, 24).weight(10).rest(160).at(1, () -> this.tellCircle(this.position(), 4, 15)).at(16, () -> {
            this.fx(FxKind.IMPACT, this.position(), 4, 22);
            this.circle(this.position(), 4, 1, 0.8, 0.45);
            this.ripple(this.position(), 16, 0.65, 0.7F);
            for (int i = 0; i < 4 + this.phase(); i++) this.zone(Zone.Kind.SAND, i == 0 && this.getTarget() != null ? this.floor(this.getTarget().position()) : this.somewhere(3, 18), 3, 180, 0.25F);
        });
        this.add("ageing", "cast").range(5, 32).weight(11).rest(110).every(t -> {
            if (t < 10 || t > 32 || t % (this.phase() > 1 ? 4 : 6) != 0 || this.getTarget() == null) return;
            this.sound(SoundEvents.BELL_BLOCK, 1, 1.6F);
            Vec3 from = this.ahead(1.6, 4.4, 1.4);
            this.shoot(Missile.Kind.ORB, from, from.add(this.forward().yRot((float) this.random.nextGaussian() * 0.7F)).add(0, 0.3, 0), 0.5, 0.6F).seek(this.getTarget(), 0.075).scale(1.4F).onHit(e -> {
                this.weaken(e, MobEffects.WEAKNESS, 120, 1);
                this.weaken(e, MobEffects.SLOWNESS, 60, 1);
                this.weaken(e, MobEffects.MINING_FATIGUE, 200, 1);
            });
        });
        // everybody returns to where they were, and that place is no longer safe
        this.add("rewind", "call").phase(2).range(0, 34).weight(11).rest(300).at(4, () -> this.sound(SoundEvents.BELL_RESONATE, 5, 0.8F)).at(20, () -> {
            for (LivingEntity e : this.foes(this.centre(), this.kind.arena + 6)) {
                Deque<Vec3> steps = this.past.get(e.getId());
                if (steps == null || steps.isEmpty()) continue;
                Vec3 then = steps.peekLast(), now = e.position();
                Payloads.fx(this.server(), FxKind.BEAM, Theme.TIME, now.add(0, 1, 0), then.add(0, 1, 0), 0.25F, 0, 14, -1);
                e.teleportTo(then.x, then.y, then.z);
                this.fx(FxKind.HEAL, then, 1.4F, 20);
                this.fall(Theme.TIME, FxKind.PILLAR, this.floor(then), 2.4, 20, 1, q -> {
                });
            }
            this.sound(SoundEvents.PORTAL_TRAVEL, 0.6F, 1.8F);
        });
    }

    private boolean armed() {
        return !this.isHidden("weapon");
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!this.armed() && (this.scythe == null || this.scythe.isRemoved())) this.hide("weapon", false);
        if (this.state() != State.FIGHTING) return;
        for (LivingEntity e : this.foes(this.centre(), this.kind.arena + 6)) {
            Deque<Vec3> steps = this.past.computeIfAbsent(e.getId(), _ -> new ArrayDeque<>());
            if (e.onGround()) steps.addFirst(e.position());
            while (steps.size() > MEMORY) steps.removeLast();
        }
    }

    @Override
    protected void onReset() {
        this.past.clear();
    }

    @Override
    public List<String> hideable() {
        return List.of("weapon");
    }

    @Override
    protected float stride() {
        return 5;
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.WARDEN_ROAR;
    }

    @Override
    public float pitch() {
        return 0.6F;
    }
}
