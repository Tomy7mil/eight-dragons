package dragondungeons.mob;

import dragondungeons.DragonDungeons;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.Wrath;
import olympus.entity.Missile;
import olympus.net.FxKind;

/** Small and never alone. Swells when it is close, or when it is hurt, and bursts in thorns. */
public class Thornling extends Creature implements Summoned {
    private boolean burst;

    public Thornling(EntityType<? extends Thornling> type, Level level) {
        super(type, level, "thornling", Theme.VENOM, new Voice(SoundEvents.SILVERFISH_AMBIENT, Noises.BUSH, SoundEvents.SILVERFISH_DEATH, 1.3F), false);
        this.act("attack").reach(1.2).aim(7).calm(12).at(7, () -> this.cut(1.4, 0.2, 1, 0.1, -1));
        this.act("burst").reach(2).weight(3).aim(4).at(1, this::warn).at(20, this::burst);
        this.act("burst").reach(2.6).weight(60).aim(4).when(() -> this.getHealth() < this.getMaxHealth() * 0.6F).at(1, this::warn).at(20, this::burst);
    }

    private void warn() {
        this.warnCircle(this.position(), 2.3 * this.getScale(), 20);
        this.playSound(SoundEvents.CREEPER_PRIMED, 0.8F, 1.6F);
    }

    private void burst() {
        double r = 2.3 * this.getScale();
        Vec3 at = this.position().add(0, 0.4, 0);
        this.fx(FxKind.IMPACT, at, r, 16);
        this.playSound(Noises.BUSH, 2, 0.5F);
        for (LivingEntity e : Wrath.near(this, this.level(), this.position(), r, 1.8)) this.hit(e, 2.2, 0.5, 0.25);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            Missile.shoot(this, Missile.Kind.ARROW, this.theme, at, new Vec3(Math.cos(a) * 0.7, 0.16, Math.sin(a) * 0.7), this.damage(0.7)).skin(DragonDungeons.ID + ":thorn").push(0.1);
        }
        this.burst = true;
        this.kill(this.world());
    }

    @Override
    protected void tickDeath() {
        // its thorns belong to somebody who has to be there while they fly
        if (this.burst && this.deathTime == 0) this.setInvisible(true);
        super.tickDeath();
    }
}
