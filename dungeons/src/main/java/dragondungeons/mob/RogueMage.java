package dragondungeons.mob;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Tasks;
import olympus.Theme;
import olympus.Wrath;
import olympus.entity.Missile;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Learnt three schools and was thrown out of all of them. The colour of its circle says what is coming. */
public class RogueMage extends Creature {
    public RogueMage(EntityType<? extends RogueMage> type, Level level) {
        super(type, level, "rogue_mage", Theme.THUNDER, new Voice(SoundEvents.ILLUSIONER_AMBIENT, SoundEvents.ILLUSIONER_HURT, SoundEvents.ILLUSIONER_DEATH, 0.9F), false);
        this.keep = 8;
        this.act("fire").range(2, 18).rest(50).aim(15).at(1, () -> this.circle(Theme.FIRE, 14)).at(15, () -> {
            Vec3 from = this.hand();
            Missile.shoot(this, Missile.Kind.FIREBALL, Theme.FIRE, from, this.aim(from).scale(0.8), this.damage(1)).blast(2, this.damage(0.7)).onHit(e -> e.igniteForSeconds(3));
            this.playSound(SoundEvents.BLAZE_SHOOT, 1, 0.8F);
        });
        Act ice = this.act("ice").range(2, 18).rest(60).aim(28).at(1, () -> this.circle(Theme.FROST, 14));
        for (int i = 0; i < 3; i++) ice.at(15 + i * 5, () -> {
            Vec3 from = this.hand();
            Missile.shoot(this, Missile.Kind.ARROW, Theme.FROST, from, this.aim(from).scale(1.1), this.damage(0.6)).skin(IceWraith.ICE_SPEAR).push(0.1).onHit(e -> FrostKnight.chill(List.of(e)));
            this.playSound(SoundEvents.TRIDENT_THROW.value(), 0.8F, 1.7F);
        });
        Act storm = this.act("storm").range(2, 18).rest(120).at(1, () -> this.circle(Theme.THUNDER, 20));
        for (int i = 0; i < 3; i++) storm.at(10 + i * 8, this::strike);
        this.act("step").reach(3.4).rest(80).weight(60).when(() -> this.away() != null).at(1, () -> this.circle(Theme.VOID, 8)).at(8, () -> {
            Vec3 to = this.away();
            if (to == null) return;
            Payloads.fx(this.world(), FxKind.IMPACT, Theme.VOID, this.position().add(0, 1, 0), 1.2F, 12);
            this.teleportTo(to.x, to.y, to.z);
            Payloads.fx(this.world(), FxKind.IMPACT, Theme.VOID, to.add(0, 1, 0), 1.2F, 12);
            this.playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 1, 1.2F);
        });
    }

    private Vec3 hand() {
        return this.spot(0.85, 0.3, 1.45);
    }

    private void circle(Theme theme, int life) {
        Payloads.fx(this.world(), FxKind.CHARGE, theme, this.hand(), Vec3.ZERO, 0.6F, 0, life, -1);
        this.playSound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 0.8F, 1.3F);
    }

    private void strike() {
        LivingEntity prey = this.getTarget();
        if (prey == null) return;
        Vec3 at = Wrath.floor(this.level(), prey.position());
        Payloads.fx(this.world(), FxKind.TELL_CIRCLE, Theme.THUNDER, at, 1.5F, 17);
        Tasks.later(this.world(), 17, () -> {
            if (!this.isAlive()) return;
            Payloads.fx(this.world(), FxKind.STRIKE, Theme.THUNDER, at, 1.5F, 12);
            this.level().playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_THUNDER.value(), this.getSoundSource(), 1, 1.3F);
            for (LivingEntity e : Wrath.near(this, this.level(), at, 1.5, 3)) Wrath.hit(Theme.THUNDER, this, this, e, this.damage(0.9), 0, 0.15);
        });
    }

    /** Some place further from its prey that it sees from where it is. */
    @Nullable
    private Vec3 away() {
        LivingEntity prey = this.getTarget();
        if (prey == null) return null;
        Vec3 out = this.position().subtract(prey.position()).multiply(1, 0, 1).normalize(), best = null;
        for (int i = 0; i < 12; i++) {
            Vec3 at = this.footing(this.position().add(out.yRot(i * (float) Math.PI / 6).scale(6)));
            if (at != null && (best == null || at.distanceToSqr(prey.position()) > best.distanceToSqr(prey.position()))) best = at;
        }
        return best != null && best.distanceTo(prey.position()) > this.distanceTo(prey) + 1.5 ? best : null;
    }
}
