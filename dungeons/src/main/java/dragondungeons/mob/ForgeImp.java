package dragondungeons.mob;

import dragondungeons.DragonDungeons;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.entity.Missile;
import olympus.net.FxKind;

/** Throws its bombs, jumps back, and laughs at whoever they hit. */
public class ForgeImp extends Creature {
    private boolean amused;

    public ForgeImp(EntityType<? extends ForgeImp> type, Level level) {
        super(type, level, "forge_imp", Theme.FIRE, new Voice(SoundEvents.VEX_AMBIENT, SoundEvents.PIGLIN_HURT, SoundEvents.PIGLIN_DEATH, 1.6F), false);
        this.keep = 6;
        this.act("bomb").range(2.6, 15).rest(30).aim(12).at(2, () -> this.playSound(SoundEvents.TNT_PRIMED, 0.8F, 1.4F)).at(13, () -> {
            LivingEntity prey = this.getTarget();
            Vec3 from = this.spot(0.3, -0.3, 1.3), to = prey == null ? from.add(this.forward().scale(5)) : prey.position().add(prey.getDeltaMovement().multiply(6, 0, 6));
            Missile.shoot(this, Missile.Kind.GLOB, this.theme, from, lob(from, to, 0.05, 0.5), this.damage(0.8)).skin(DragonDungeons.ID + ":bomb").blast(2.1, this.damage(1)).push(0.3).onHit(_ -> this.amused = true).onLand(at -> {
                this.fx(FxKind.SHOCKWAVE, at.add(0, 0.05, 0), 2.2, 7);
                this.amused |= prey != null && prey.position().distanceTo(at) < 2.6;
            });
            this.playSound(SoundEvents.WITCH_THROW, 1, 1.3F);
        });
        this.act("attack").reach(1.7).aim(7).calm(4).at(8, () -> this.cut(1.9, 0.1, 1, 0.4, 2)).at(13, () -> {
            this.setDeltaMovement(this.forward().scale(-0.85).add(0, 0.34, 0));
            this.syncVelocity = true;
        });
        this.act("laugh").range(3, 24).rest(60).weight(200).when(() -> this.amused).at(1, () -> this.amused = false).during(4, 32, t -> {
            if (t % 9 == 4) this.playSound(SoundEvents.WITCH_CELEBRATE, 1, 1.9F);
        });
    }
}
