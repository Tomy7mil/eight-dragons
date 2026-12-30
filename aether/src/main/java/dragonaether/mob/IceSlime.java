package dragonaether.mob;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** The twin of the magma cube, slab by slab: it leaps the higher the bigger it is, and in liquid aether it is at home. */
public class IceSlime extends MagmaCube {
    public IceSlime(EntityType<? extends IceSlime> type, Level level) {
        super(type, level);
    }

    @Override
    protected ParticleOptions getParticleType() {
        return ParticleTypes.SNOWFLAKE;
    }

    @Override
    protected void jumpInLiquid(List<Holder<Fluid>> fluids) {
        Vec3 way = this.getDeltaMovement();
        this.setDeltaMovement(way.x, 0.22F + this.getSize() * 0.05F, way.z);
        this.needsSync = true;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        super.playSound(Kin.voice(sound), volume, pitch);
    }
}
