package dragonelements.client;

import com.iafenvoy.iceandfire.particle.breath.BreathStreams;
import dragonelements.earth.RockParticleType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Pebbles, dust and splinters of crystal: they fly with the breath, tumble, fall fast and bounce a little. */
public final class RockParticle extends SingleQuadParticle {
    private float spin;

    private RockParticle(RockParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
        this.setSprite(sprites.get(this.random));
        this.quadSize *= type.getScale() * (0.9F + this.random.nextFloat() * 0.8F);
        this.lifetime = 18 + this.random.nextInt(16);
        this.gravity = 0.75F;
        this.friction = 0.96F;
        this.hasPhysics = true;
        double spread = 0.16 * Math.sqrt(vx * vx + vy * vy + vz * vz);
        this.setParticleSpeed(vx + this.random.nextGaussian() * spread, vy + this.random.nextGaussian() * spread, vz + this.random.nextGaussian() * spread);
        this.spin = (this.random.nextFloat() - 0.5F) * 0.7F;
        this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
        float shade = 0.75F + this.random.nextFloat() * 0.25F;
        this.setColor(shade, shade, shade);
    }

    static ParticleProvider<RockParticleType> factory(SpriteSet sprites) {
        return (type, level, x, y, z, vx, vy, vz, random) -> {
            // breaths are sent from far away as well, so the wish for fewer particles is kept here
            if (random.nextFloat() > BreathStreams.plenty()) return null;
            // out of the mouth that is on the screen, and still to the same place
            Vec3 off = BreathStreams.shift(x, y, z, vx, vy, vz);
            return new RockParticle(type, level, x + off.x, y + off.y, z + off.z, vx - off.x, vy - off.y, vz - off.z, sprites);
        };
    }

    @Override
    public void tick() {
        this.oRoll = this.roll;
        this.roll += this.spin;
        double falling = this.yd;
        super.tick();
        if (this.onGround && falling < -0.15) {
            this.yd = -falling * 0.35;
            this.spin *= 0.5F;
        } else if (this.onGround) this.spin = 0;
        this.alpha = Math.clamp((this.lifetime - this.age) / 8F, 0F, 1F);
    }

    /** Small when it passes right in front of the eyes, so that a breath does not cover the whole screen. */
    @Override
    public float getQuadSize(float partial) {
        double distance = Minecraft.getInstance().gameRenderer.mainCamera().position().distanceTo(new Vec3(this.x, this.y, this.z));
        return super.getQuadSize(partial) * (float) Math.clamp(distance / 3, 0.12, 1);
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }
}
