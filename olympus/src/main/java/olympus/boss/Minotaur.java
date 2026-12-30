package olympus.boss;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.entity.Missile;
import olympus.Sounds;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.List;

/** Asterion, the prisoner of the labyrinth. He runs without looking: whoever makes him hit a wall has him at their mercy. */
final class Minotaur extends Boss {
    private Vec3 run = Vec3.ZERO;
    private Missile axe;

    Minotaur(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.MINOTAUR);
    }

    @Override
    protected void addAttacks() {
        this.swing(this.add("cleave"), 2, 18, 5.5, 32, 1.3F, 0.7, 0.35, 2).range(0, 4.5).weight(12).lock(12).at(18, () -> {
            Vec3 at = this.ahead(4.4, 0, 0);
            this.fx(FxKind.IMPACT, at, 3, 22);
            this.sound(SoundEvents.ANVIL_LAND, 1, 0.5F);
            if (this.phase() > 1) this.ripple(at, 9, 0.75, 0.6F);
        });
        this.swing(this.add("sweep"), 2, 15, 5, 80, 1, 0.9, 0.25, 0).range(0, 4).weight(12);
        this.swing(this.add("backhand"), 2, 15, 5, 80, 1, 0.9, 0.25, 1).range(0, 4).weight(9);
        this.add("gore").range(0, 3).weight(8).rest(120).at(2, () -> this.tellCone(3.6, 45, 12)).at(14, () -> {
            this.sound(SoundEvents.GOAT_HORN_BREAK, 2, 0.6F);
            this.cone(3.6, 50, 1.1F, 0.3, 1.05);
        });
        this.add("stomp").range(0, 9).weight(8).rest(130).at(1, () -> this.tellCircle(this.position(), 3, 15)).at(16, () -> {
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.4F, 0.7F);
            this.circle(this.position(), 3, 0.9F, 0.7, 0.5);
            this.ripple(this.position(), 13, 0.7, 0.8F);
            if (this.phase() > 1) this.later(14, () -> this.ripple(this.position(), 13, 0.7, 0.8F));
        });
        this.add("throw").range(5, 20).weight(10).rest(140).at(3, () -> this.tellLane(this.position(), this.forward(), 17, 1.1, 11)).lock(9).at(14, () -> {
            this.sound(SoundEvents.TRIDENT_THROW.value(), 2, 0.6F);
            Vec3 from = this.ahead(1.6, 1.4, 0);
            this.hide("weapon", true);
            this.axe = this.shoot(Missile.Kind.AXE, from, from.add(this.forward()), 0.95, 1).returning(20).scale(1.7F).push(0.7);
        });
        this.add("charge", "charge").range(5, 26).weight(14).rest(170).length(110).lock(24).pause(24).at(0, () -> {
            this.play("scrape");
            this.sound(SoundEvents.RAVAGER_AMBIENT, 2, 0.6F);
        }).at(6, () -> this.tellLane(this.position(), this.forward(), 20, 1.4, 18)).at(24, () -> {
            this.run = this.forward();
            this.play("charge");
            this.sound(SoundEvents.RAVAGER_ROAR, 3, 0.9F);
        }).every(t -> {
            if (t <= 24) return;
            if (t % 6 == 0) this.fx(FxKind.IMPACT, this.position(), 1.1F, 10);
            this.touch(0.4, 1.5F, 1.3, 0.5);
            if (this.slide(this.run, 0.62 + 0.08 * this.phase())) {
                Payloads.fx(this.server(), FxKind.IMPACT, this.kind.theme, this.ahead(1.8, 2, 0), 4, 26);
                this.sound(SoundEvents.GENERIC_EXPLODE.value(), 2, 0.6F);
                this.stun(this.phase() > 1 ? 70 : 90);
            } else if (t > 24 + 40) this.stopAttack();
        });
        this.add("rubble", "call").phase(2).range(0, 30).weight(9).rest(220).at(2, () -> this.fx(FxKind.CHARGE, this.ahead(0, 4.5, 0), 2.5F, 18)).at(20, () -> {
            this.roar();
            for (int i = 0; i < 9; i++) {
                LivingEntity target = this.getTarget();
                Vec3 at = i % 3 == 0 && target != null ? this.floor(target.position()) : this.somewhere(1, this.kind.arena * 0.75);
                this.later(i * 4, () -> this.rubble(at));
            }
        });
    }

    private void rubble(Vec3 at) {
        this.tellCircle(at, 2.2, 24 * this.tempo());
        this.fx(FxKind.RUBBLE, at, 1.5F, 24);
        this.later(24, () -> {
            this.fx(FxKind.IMPACT, at, 2.4F, 18);
            this.soundAt(at, Sounds.STONE_BREAK, 2, 0.6F);
            this.circle(at, 2.2, 0.9F, 0.4, 0.3);
        });
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.isHidden("weapon") && (this.axe == null || this.axe.isRemoved())) this.hide("weapon", false);
    }

    @Override
    public List<String> hideable() {
        return List.of("weapon");
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.RAVAGER_ROAR;
    }
}
