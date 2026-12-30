package dragonelements.client;

import com.iafenvoy.iceandfire.particle.breath.BreathStreams;
import net.minecraft.world.phys.Vec3;
import dragonelements.water.WaterParticleType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;

/** Drops of the water of the dragon: they fly, slow down, open into foam and fall. */
public final class WaterParticle extends SingleQuadParticle {
    private final SpriteSet sprites;
    private final float size;

    private WaterParticle(WaterParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        this.size = this.quadSize * type.getScale() * (0.8F + this.random.nextFloat() * 0.7F);
        this.quadSize = this.size;
        this.lifetime = 14 + this.random.nextInt(12);
        this.gravity = 0.5F;
        this.friction = 0.93F;
        this.hasPhysics = true;
        double spread = 0.12 * Math.sqrt(vx * vx + vy * vy + vz * vz);
        this.setParticleSpeed(vx + this.random.nextGaussian() * spread, vy + this.random.nextGaussian() * spread, vz + this.random.nextGaussian() * spread);
        float shade = 0.82F + this.random.nextFloat() * 0.18F;
        this.setColor(shade, shade, 1F);
        this.setSpriteFromAge(sprites);
    }

    static ParticleProvider<WaterParticleType> factory(SpriteSet sprites) {
        return (type, level, x, y, z, vx, vy, vz, random) -> {
            // breaths are sent from far away as well, so the wish for fewer particles is kept here
            if (random.nextFloat() > BreathStreams.plenty()) return null;
            // out of the mouth that is on the screen, and still to the same place
            Vec3 off = BreathStreams.shift(x, y, z, vx, vy, vz);
            return new WaterParticle(type, level, x + off.x, y + off.y, z + off.z, vx - off.x, vy - off.y, vz - off.z, sprites);
        };
    }

    @Override
    public void tick() {
        super.tick();
        float life = this.age / (float) this.lifetime;
        this.quadSize = this.size * (1 + life * 1.3F);
        this.alpha = 1 - life * life;
        this.setSpriteFromAge(this.sprites);
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }
}
