package dragonlegends.fight;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** In the air, but {@link DragonFight} says where: for dives, for its flights with the breath, and while the eclipse lasts. */
public final class Sky extends AbstractDragonPhaseInstance {
    public static final EnderDragonPhase<Sky> SKY = EnderDragonPhase.create(Sky.class, "LegendSky");
    public static final EnderDragonPhase<Ground> GROUND = EnderDragonPhase.create(Ground.class, "LegendGround");

    public Sky(EnderDragon dragon) {
        super(dragon);
    }

    public static void touch() {
    }

    @Override
    public @Nullable Vec3 getFlyTargetLocation() {
        return null;
    }

    @Override
    public EnderDragonPhase<? extends DragonPhaseInstance> getPhase() {
        return SKY;
    }
}
