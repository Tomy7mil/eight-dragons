package dragondeep.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A foot has been set down in the ash. Two kinds: one's own boot, and a long bare foot that is nobody's. */
public final class TrackParticle extends SingleQuadParticle {
    private static SpriteSet sprites;
    private final float yaw;

    public TrackParticle(ClientLevel level, Vec3 at, float yaw, boolean right, boolean bare, int life) {
        super(level, at.x, at.y + 0.015 + level.getRandom().nextDouble() * 0.01, at.z, sprites.get(bare ? 0 : 1, 1));
        this.lifetime = life;
        this.gravity = 0;
        this.hasPhysics = false;
        this.setParticleSpeed(0, 0, 0);
        this.setColor(0.72F, 0.74F, 0.73F);
        this.quadSize = bare ? 0.36F : 0.2F;
        this.yaw = yaw;
        this.uvFlip = right ? UvFlip.HORIZONTAL : UvFlip.NONE;
        this.alpha = 0;
    }

    static ParticleProvider<SimpleParticleType> factory(SpriteSet set) {
        sprites = set;
        return (_, level, x, y, z, _, _, _, _) -> new TrackParticle(level, new Vec3(x, y, z), 0, false, true, 600);
    }

    @Override
    public void tick() {
        super.tick();
        this.alpha = 0.62F * Math.min(1, this.age / 5F) * Math.min(1, (this.lifetime - this.age) / 80F);
        // on what is not there any more there is no track
        if (this.age % 20 == 0 && this.level.getBlockState(BlockPos.containing(this.x, this.y - 0.1, this.z)).isAir()) this.remove();
    }

    @Override
    public FacingCameraMode getFacingCameraMode() {
        return (target, _, _) -> target.rotationYXZ(Mth.PI - this.yaw * Mth.DEG_TO_RAD, -Mth.HALF_PI, 0);
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }
}
