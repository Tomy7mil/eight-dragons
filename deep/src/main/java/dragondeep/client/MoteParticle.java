package dragondeep.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;

/** Ash that sinks for a long time and never seems to arrive. Seldom one of them still shines. */
public final class MoteParticle extends SingleQuadParticle {
    private final float size, turn;
    private final boolean shines;

    private MoteParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        this.size = 0.035F + this.random.nextFloat() * 0.05F;
        this.turn = this.random.nextFloat() * 6.28F;
        this.lifetime = 90 + this.random.nextInt(110);
        this.gravity = 0;
        this.friction = 0.985F;
        this.hasPhysics = false;
        this.setParticleSpeed(vx + this.random.nextGaussian() * 0.006, vy - 0.006 - this.random.nextFloat() * 0.01, vz + this.random.nextGaussian() * 0.006);
        // what comes up from a depth shines
        this.shines = vy > 0.04 || this.random.nextInt(40) == 0;
        float grey = 0.4F + this.random.nextFloat() * 0.35F;
        if (this.shines) this.setColor(0.5F, 0.82F, 0.8F);
        else this.setColor(grey, grey, grey * 1.03F);
        this.alpha = 0;
        this.quadSize = 0;
    }

    static ParticleProvider<SimpleParticleType> factory(SpriteSet sprites) {
        return (_, level, x, y, z, vx, vy, vz, _) -> new MoteParticle(level, x, y, z, vx, vy, vz, sprites);
    }

    @Override
    public void tick() {
        super.tick();
        this.xd += Math.sin(this.age * 0.05 + this.turn) * 0.0006;
        this.zd += Math.cos(this.age * 0.043 + this.turn) * 0.0006;
        float life = this.age / (float) this.lifetime, in = Math.min(1, life * 6) * Math.min(1, (1 - life) * 4);
        this.alpha = this.shines ? in * (0.6F + 0.4F * (float) Math.sin(this.age * 0.17 + this.turn)) : in * 0.75F;
        this.quadSize = this.size * (0.6F + 0.4F * in);
    }

    @Override
    public int getLightCoords(float partial) {
        return this.shines ? LightCoordsUtil.FULL_BRIGHT : super.getLightCoords(partial);
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }
}
