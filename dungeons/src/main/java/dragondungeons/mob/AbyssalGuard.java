package dragondungeons.mob;

import dragondungeons.DragonDungeons;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.Wrath;
import olympus.entity.Missile;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Fights in the air as well as under water, with a trident that comes back. */
public class AbyssalGuard extends Creature {
    private final Set<Integer> wet = new HashSet<>();
    private Vec3 from = Vec3.ZERO, way = Vec3.ZERO;

    public AbyssalGuard(EntityType<? extends AbyssalGuard> type, Level level) {
        super(type, level, "abyssal_guard", Theme.WATER, new Voice(SoundEvents.DROWNED_AMBIENT, SoundEvents.DROWNED_HURT, SoundEvents.DROWNED_DEATH, 0.75F), false);
        this.setPathfindingMalus(PathType.WATER, 0);
        this.act("attack").reach(2.6).aim(9).at(11, () -> {
            for (LivingEntity e : this.lane(3.3 * this.getScale(), 0.5)) this.hit(e, 1, 0.5, 0.1);
            this.playSound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.6F, 1.6F);
        });
        this.act("tide").range(2.5, 10).rest(130).aim(14).at(2, () -> this.warnLane(11, 1.5, 17)).at(18, () -> {
            this.wet.clear();
            this.from = this.position();
            this.way = this.forward();
            Payloads.fx(this.world(), FxKind.WAVE, this.theme, this.from.add(this.way), this.way, 1.5F, 0.55F, 19, -1);
            this.playSound(SoundEvents.GENERIC_SPLASH, 1.6F, 0.6F);
        }).during(18, 37, t -> {
            Vec3 at = this.from.add(this.way.scale(1 + (t - 18) * 0.55));
            for (LivingEntity e : Wrath.near(this, this.level(), at, 1.7, 2)) if (this.wet.add(e.getId()) && this.hit(e, 0.8, 0, 0)) Wrath.push(e, this.way, 1.2, 0.35);
        });
        this.act("throw").range(5, 15).rest(110).aim(13).at(13, () -> {
            Vec3 at = this.spot(0.5, -0.5, 1.7);
            Missile.shoot(this, Missile.Kind.TRIDENT, this.theme, at, this.aim(at).scale(1.15), this.damage(0.9)).skin(DragonDungeons.ID + ":coral_trident").scale(this.getScale()).returning(14).push(0.3);
            this.hide("weapon", true);
            this.playSound(SoundEvents.TRIDENT_THROW.value(), 1, 0.8F);
        }).at(38, () -> this.hide("weapon", false));
    }

    @Override
    public List<String> hideable() {
        return List.of("weapon");
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new AmphibiousPathNavigation(this, level);
    }

    @Override
    protected boolean swims() {
        return true;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    /** Under water it swims straight to its prey, up and down too. */
    @Override
    protected void travelInWater(Vec3 input, double gravity, boolean falls, double oldY) {
        LivingEntity prey = this.getTarget();
        if (!this.isUnderWater() || prey == null || !prey.isInWater()) {
            super.travelInWater(input, gravity, falls, oldY);
            return;
        }
        Vec3 to = prey.position().subtract(this.position());
        if (this.act == null && to.length() > 2) this.setDeltaMovement(this.getDeltaMovement().add(to.normalize().scale(0.1 * this.getAttributeValue(Attributes.MOVEMENT_SPEED))));
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
    }
}
