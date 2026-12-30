package dragonaether.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;

/** All that floats in the air of the Aether: each kind has its way, its colour and its time. */
public final class Speck extends SingleQuadParticle {
    enum Way {
        /** snow that falls upwards */
        UP(0.05F, 0.05F, 150, 120, 0xF4FAFF),
        DAWN(0.035F, 0.05F, 90, 110, 0xFFC890), DUSK(0.035F, 0.05F, 90, 110, 0xA9A0FF),
        /** a small pale light that rises out of the sand */
        ANIMA(0.05F, 0.05F, 80, 70, 0xDDF6E8), FLAME(0.11F, 0.05F, 14, 12, 0xFFFFFF), MIST(0.35F, 0.4F, 60, 60, 0xE4F2FF), WHIRL(0.05F, 0.06F, 30, 24, 0xD8ECFF);

        final float size, more;
        final int life, longer;
        final float r, g, b;

        Way(float size, float more, int life, int longer, int colour) {
            this.size = size;
            this.more = more;
            this.life = life;
            this.longer = longer;
            this.r = (colour >> 16 & 255) / 255F;
            this.g = (colour >> 8 & 255) / 255F;
            this.b = (colour & 255) / 255F;
        }
    }

    private final Way way;
    private final float size, turn;
    private final double x0, z0;

    private Speck(ClientLevel level, Way way, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        this.way = way;
        this.size = way.size + this.random.nextFloat() * way.more;
        this.turn = this.random.nextFloat() * 6.28F;
        this.lifetime = way.life + this.random.nextInt(way.longer);
        this.gravity = 0;
        this.friction = way == Way.FLAME ? 0.96F : 0.985F;
        this.hasPhysics = way == Way.UP;
        this.x0 = x;
        this.z0 = z;
        double wild = way == Way.FLAME ? 0 : 0.006;
        double lift = switch (way) {
            case UP -> 0.022 + this.random.nextFloat() * 0.03;
            case ANIMA -> 0.012;
            case MIST -> 0.004;
            default -> 0;
        };
        this.setParticleSpeed(vx + this.random.nextGaussian() * wild, vy + lift, vz + this.random.nextGaussian() * wild);
        this.setColor(way.r, way.g, way.b);
        this.alpha = 0;
        this.quadSize = 0;
    }

    static ParticleResources.SpriteParticleRegistration<SimpleParticleType> of(Way way) {
        return sprites -> (ParticleProvider<SimpleParticleType>) (_, level, x, y, z, vx, vy, vz, _) -> new Speck(level, way, x, y, z, vx, vy, vz, sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float life = this.age / (float) this.lifetime, in = Math.min(1, life * 6) * Math.min(1, (1 - life) * 4);
        switch (this.way) {
            case WHIRL -> {
                // it is drawn round the middle of the door, closer and closer
                double dx = this.x - this.x0, dz = this.z - this.z0;
                this.xd += Math.cos(this.age * 0.4 + this.turn) * 0.006 - dx * 0.01;
                this.zd += Math.sin(this.age * 0.4 + this.turn) * 0.006 - dz * 0.01;
            }
            case FLAME -> {
            }
            default -> {
                this.xd += Math.sin(this.age * 0.05 + this.turn) * 0.0006;
                this.zd += Math.cos(this.age * 0.043 + this.turn) * 0.0006;
            }
        }
        this.alpha = this.way == Way.FLAME ? 1 : in * (this.way == Way.MIST ? 0.28F : 0.65F + 0.35F * (float) Math.sin(this.age * 0.17 + this.turn));
        this.quadSize = this.size * (this.way == Way.FLAME ? 1 - life * life * 0.5F : this.way == Way.MIST ? 0.6F + life : 0.6F + 0.4F * in);
    }

    @Override
    public int getLightCoords(float partial) {
        return this.way == Way.UP || this.way == Way.MIST ? super.getLightCoords(partial) : LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected Layer getLayer() {
        return this.way == Way.FLAME ? Layer.OPAQUE : Layer.TRANSLUCENT;
    }
}
