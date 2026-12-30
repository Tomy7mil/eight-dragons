package dragonlegends.fight;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonSittingPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;

/** On its perch, where it fights with teeth, claws, tail and breath as long as {@link DragonFight} wants. */
public final class Ground extends AbstractDragonSittingPhase {
    public Ground(EnderDragon dragon) {
        super(dragon);
    }

    @Override
    public EnderDragonPhase<? extends DragonPhaseInstance> getPhase() {
        return Sky.GROUND;
    }
}
