package dragonelements.client;

import dragonelements.arcane.StarParticleType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Sparks that twinkle, motes and small runes: they float, slow down and go out. */
public final class StarParticle extends SingleQuadParticle {
    private final float phase;

    private StarParticle(StarParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
        this.setSprite(sprites.get(this.random));
        this.quadSize *= type.getScale() * (0.8F + this.random.nextFloat() * 0.8F);
        this.lifetime = 12 + this.random.nextInt(16);
        this.gravity = 0;
        this.friction = 0.91F;
        this.hasPhysics = false;
        this.setParticleSpeed(vx, vy, vz);
        this.phase = this.random.nextFloat() * Mth.TWO_PI;
        // from violet to blue and rose, like the stars of its sails
        float hue = this.random.nextFloat();
        this.setColor(hue < 0.35F ? 0.80F : 1, hue < 0.35F ? 0.92F : hue < 0.7F ? 0.86F : 0.96F, 1);
        this.alpha = 0;
    }

    static ParticleProvider<StarParticleType> factory(SpriteSet sprites) {
        return (type, level, x, y, z, vx, vy, vz, random) -> new StarParticle(type, level, x, y, z, vx, vy, vz, sprites);
    }

    @Override
    public void tick() {
        super.tick();
        this.alpha = Math.min(this.age / 2F, Math.clamp((this.lifetime - this.age) / 8F, 0F, 1F)) * (0.75F + 0.25F * Mth.sin(this.age * 1.1F + this.phase));
    }

    /** Small when it passes right in front of the eyes. */
    @Override
    public float getQuadSize(float partial) {
        double distance = Minecraft.getInstance().gameRenderer.mainCamera().position().distanceTo(new Vec3(this.x, this.y, this.z));
        return super.getQuadSize(partial) * (float) Math.clamp(distance / 3, 0.12, 1);
    }

    @Override
    protected int getLightCoords(float partial) {
        return 0xF000F0;
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }
}
