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
import olympus.net.Payloads;

import java.util.List;

/** Floats with five spears of ice around it. It throws them one after the other, and then they grow again. */
public class IceWraith extends Creature {
    static final String ICE_SPEAR = DragonDungeons.ID + ":ice_spear";
    private static final List<String> SPEARS = List.of("spear0", "spear1", "spear2", "spear3", "spear4");

    public IceWraith(EntityType<? extends IceWraith> type, Level level) {
        super(type, level, "ice_wraith", Theme.FROST, new Voice(SoundEvents.VEX_AMBIENT, SoundEvents.PLAYER_HURT_FREEZE, SoundEvents.VEX_DEATH, 0.6F), true);
        this.keep = 6.5;
        this.hover = 1.3;
        Act volley = this.act("volley").range(2.5, 18).rest(40).aim(34).calm(26).at(1, () -> this.playSound(Noises.ICE, 1.4F, 0.6F));
        for (int i = 0; i < 5; i++) {
            int n = i;
            volley.at(16 + i * 4, () -> {
                double a = Math.PI * (n - 2) / 5;
                Vec3 from = this.spot(0.2, Math.sin(a) * 1.1, 1.5 + Math.cos(a) * 0.9);
                this.hide(SPEARS.get(n), true);
                Missile.shoot(this, Missile.Kind.ARROW, this.theme, from, this.aim(from).scale(1.05), this.damage(0.6)).skin(ICE_SPEAR).push(0.15).scale(this.getScale()).onHit(e -> FrostKnight.chill(List.of(e)));
                this.playSound(SoundEvents.TRIDENT_THROW.value(), 0.8F, 1.6F);
            });
        }
        volley.at(volley.length - 4, () -> SPEARS.forEach(s -> this.hide(s, false)));
        this.act("breath").range(0, 4.5).rest(90).weight(25).aim(26).at(1, () -> Payloads.fx(this.world(), FxKind.TELL_CONE, this.theme, this.position().add(0, 0.1, 0), this.forward(), 4.6F, 32, 12, -1)).during(12, 30, t -> {
            Vec3 mouth = this.spot(0.45, 0, 1.5), f = this.forward();
            if (t % 2 == 0) Payloads.fx(this.world(), FxKind.BREATH, this.theme, mouth, f.add(0, -0.2, 0).normalize(), 5, 0, 10, this.getId());
            if (t % 3 == 0) this.playSound(Noises.SNOW, 1.2F, 0.6F);
            if (t % 6 == 0) for (LivingEntity e : this.lane(4.8, 1.6)) if (this.hit(e, 0.4, 0.05, 0)) FrostKnight.chill(List.of(e));
        });
    }

    @Override
    public List<String> hideable() {
        return SPEARS;
    }
}
