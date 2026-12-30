package dragonelements.client;

import com.iafenvoy.iceandfire.particle.breath.BreathStreams;
import dragonelements.plant.LeafParticleType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Leaves, petals and pollen: they fly with the breath, whirl, and fall swinging from side to side. */
public final class LeafParticle extends SingleQuadParticle {
    private final float spin, swing;
    private final double turn;

    private LeafParticle(LeafParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
        this.setSprite(sprites.get(this.random));
        this.quadSize *= type.getScale() * (0.9F + this.random.nextFloat() * 0.8F);
        this.lifetime = 24 + this.random.nextInt(20);
        this.gravity = 0.06F;
        this.friction = 0.93F;
        this.hasPhysics = true;
        double spread = 0.2 * Math.sqrt(vx * vx + vy * vy + vz * vz);
        this.setParticleSpeed(vx + this.random.nextGaussian() * spread, vy + this.random.nextGaussian() * spread, vz + this.random.nextGaussian() * spread);
        this.spin = (this.random.nextFloat() - 0.5F) * 0.7F;
        this.swing = 0.006F + this.random.nextFloat() * 0.012F;
        this.turn = this.random.nextFloat() * Mth.TWO_PI;
        this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
        float shade = 0.75F + this.random.nextFloat() * 0.25F;
        this.setColor(shade, shade, shade);
    }

    static ParticleProvider<LeafParticleType> factory(SpriteSet sprites) {
        return (type, level, x, y, z, vx, vy, vz, random) -> {
            // breaths are sent from far away as well, so the wish for fewer particles is kept here
            if (random.nextFloat() > BreathStreams.plenty()) return null;
            // out of the mouth that is on the screen, and still to the same place
            Vec3 off = BreathStreams.shift(x, y, z, vx, vy, vz);
            return new LeafParticle(type, level, x + off.x, y + off.y, z + off.z, vx - off.x, vy - off.y, vz - off.z, sprites);
        };
    }

    @Override
    public void tick() {
        this.oRoll = this.roll;
        if (!this.onGround) {
            this.roll += this.spin * (1 - 0.6F * this.age / this.lifetime);
            this.xd += Math.cos(this.turn + this.age * 0.25) * this.swing;
            this.zd += Math.sin(this.turn + this.age * 0.25) * this.swing;
        }
        super.tick();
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
