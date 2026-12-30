package dragondungeons.mob;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.Wrath;
import olympus.entity.Missile;
import olympus.net.FxKind;

import java.util.ArrayList;
import java.util.List;

/** Keeps away behind the ghouls that it brings out of the floor. */
public class Necromancer extends Creature {
    private final List<Vec3> graves = new ArrayList<>();

    public Necromancer(EntityType<? extends Necromancer> type, Level level) {
        super(type, level, "necromancer", Theme.SOUL, new Voice(SoundEvents.EVOKER_AMBIENT, SoundEvents.EVOKER_HURT, SoundEvents.EVOKER_DEATH, 0.7F), false);
        this.keep = 8.5;
        this.act("bolt").range(2.5, 20).rest(24).aim(14).at(4, () -> this.fx(FxKind.CHARGE, this.staff(), 0.5, 11)).at(14, () -> {
            Vec3 from = this.staff(), d = this.aim(from);
            for (int i = -1; i <= 1; i++) Missile.shoot(this, Missile.Kind.SKULL, this.theme, from, d.yRot(i * 0.32F).add(0, 0.05, 0).scale(0.5), this.damage(0.7)).seek(this.getTarget(), 0.06).scale(0.7F);
            this.playSound(SoundEvents.SOUL_ESCAPE.value(), 2, 0.8F);
        });
        this.act("raise").range(0, 24).rest(260).weight(30).when(() -> this.servants(Ghoul.class) < 2).at(3, () -> {
            this.graves.clear();
            for (int i = 0; i < 6 && this.graves.size() < 2; i++) {
                Vec3 at = this.footing(this.position().add(Vec3.directionFromRotation(0, this.random.nextFloat() * 360).scale(2.4)));
                if (at != null) this.graves.add(at);
            }
            this.graves.forEach(at -> this.warnCircle(at, 1.2, 26));
            this.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.2F, 0.7F);
        }).at(26, () -> this.graves.forEach(at -> {
            this.fx(FxKind.IMPACT, at, 1.2, 14);
            this.call(Creatures.GHOUL.get(), at);
        }));
        this.act("nova").reach(3).rest(110).weight(40).at(1, () -> this.warnCircle(this.position(), 3.6 * this.getScale(), 13)).at(13, () -> {
            this.fx(FxKind.SHOCKWAVE, this.position(), 3.8 * this.getScale(), 9);
            this.playSound(SoundEvents.SOUL_ESCAPE.value(), 2, 0.5F);
            for (LivingEntity e : Wrath.near(this, this.level(), this.position(), 3.6 * this.getScale(), 2.5)) this.hit(e, 0.8, 1.3, 0.35);
        });
    }

    private Vec3 staff() {
        return this.spot(0.7, -0.4, 2.1);
    }
}
