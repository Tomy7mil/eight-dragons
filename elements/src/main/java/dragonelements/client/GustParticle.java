package dragonelements.client;

import com.iafenvoy.iceandfire.particle.breath.BreathStreams;
import dragonelements.wind.GustParticleType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Curls of air and some feather: they turn while they fly, their way bends, and they vanish. */
public final class GustParticle extends SingleQuadParticle {
    private final float spin, bend;

    private GustParticle(GustParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
        this.setSprite(sprites.get(this.random));
        this.quadSize *= type.getScale() * (1.3F + this.random.nextFloat() * 1.1F);
        this.lifetime = 14 + this.random.nextInt(14);
        this.gravity = -0.01F;
        this.friction = 0.95F;
        this.hasPhysics = true;
        double spread = 0.13 * Math.sqrt(vx * vx + vy * vy + vz * vz);
        this.setParticleSpeed(vx + this.random.nextGaussian() * spread, vy + this.random.nextGaussian() * spread, vz + this.random.nextGaussian() * spread);
        this.spin = 0.25F + this.random.nextFloat() * 0.35F;
        this.bend = (this.random.nextFloat() - 0.5F) * 0.22F;
        this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
        this.alpha = 0;
    }

    static ParticleProvider<GustParticleType> factory(SpriteSet sprites) {
        return (type, level, x, y, z, vx, vy, vz, random) -> {
            // breaths are sent from far away as well, so the wish for fewer particles is kept here
            if (random.nextFloat() > BreathStreams.plenty()) return null;
            // out of the mouth that is on the screen, and still to the same place
            Vec3 off = BreathStreams.shift(x, y, z, vx, vy, vz);
            return new GustParticle(type, level, x + off.x, y + off.y, z + off.z, vx - off.x, vy - off.y, vz - off.z, sprites);
        };
    }

    @Override
    public void tick() {
        this.oRoll = this.roll;
        this.roll += this.spin;
        double x = this.xd * Math.cos(this.bend) - this.zd * Math.sin(this.bend);
        this.zd = this.xd * Math.sin(this.bend) + this.zd * Math.cos(this.bend);
        this.xd = x;
        super.tick();
        this.alpha = Math.min(this.age / 3F, Math.clamp((this.lifetime - this.age) / 9F, 0F, 1F)) * 0.85F;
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
