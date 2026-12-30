package dragondeep.client;

import dragondeep.Content;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * Somebody lies on their back under the skin of the silent sea, face up. One takes it for the bottom, until it turns, very slowly, after whoever walks along the shore. Who leans over it sees only water.
 */
public final class ShapeParticle extends SingleQuadParticle {
    private float yaw, yawBefore;

    private ShapeParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        this.lifetime = 900 + this.random.nextInt(900);
        this.gravity = 0;
        this.friction = 0.96F;
        this.hasPhysics = false;
        this.setParticleSpeed(0, 0, 0);
        this.setColor(0.52F, 0.6F, 0.62F);
        this.alpha = 0;
        this.quadSize = 1.35F + this.random.nextFloat() * 0.35F;
        this.yaw = this.yawBefore = this.random.nextFloat() * Mth.TWO_PI;
    }

    static ParticleProvider<SimpleParticleType> factory(SpriteSet sprites) {
        return (_, level, x, y, z, _, _, _, _) -> new ShapeParticle(level, x, y, z, sprites);
    }

    @Override
    public void tick() {
        super.tick();
        this.yawBefore = this.yaw;
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        double dx = player.getX() - this.x, dz = player.getZ() - this.z, far = Math.sqrt(dx * dx + dz * dz);
        // its head turns towards whoever goes by: a degree or so each tenth of a second
        if (far < 26) {
            float want = (float) Math.atan2(dx, dz), off = Mth.wrapDegrees((want - this.yaw) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
            this.yaw += Math.clamp(off * 0.02F, -0.009F, 0.009F);
        }
        if (far > 9 && far < 30) {
            this.xd += dx / far * 0.0005;
            this.zd += dz / far * 0.0005;
        }
        if (far < 4.5 && this.age < this.lifetime - 70) this.age = this.lifetime - 70;
        if (!water(this.level, this.x + this.xd * 40, this.y, this.z + this.zd * 40)) {
            this.xd *= 0.6;
            this.zd *= 0.6;
        }
        if (this.age > this.lifetime - 70) this.yd = -0.014;
        this.alpha = 0.7F * Math.min(1, this.age / 120F) * Math.min(1, (this.lifetime - this.age) / 70F);
    }

    /** Flat on the water, its face upwards. */
    @Override
    public FacingCameraMode getFacingCameraMode() {
        return (target, _, partial) -> target.rotationYXZ(Mth.lerp(partial, this.yawBefore, this.yaw), -Mth.HALF_PI, 0);
    }

    /** a little paler than the water, however dark it is */
    @Override
    public int getLightCoords(float partial) {
        return LightCoordsUtil.withBlock(super.getLightCoords(partial), 8);
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    private static boolean water(ClientLevel level, double x, double y, double z) {
        return level.getFluidState(BlockPos.containing(x, y, z)).is(FluidTags.WATER);
    }

    /** Puts one there now and then, never where somebody looks from close by. */
    static void look(ClientLevel level, Player player) {
        if (player.tickCount % 60 != 0 || Math.abs(player.getY() - 56) > 26 || level.getRandom().nextInt(3) != 0) return;
        double a = level.getRandom().nextDouble() * Math.PI * 2, r = 11 + level.getRandom().nextDouble() * 13, x = player.getX() + Math.cos(a) * r, z = player.getZ() + Math.sin(a) * r;
        if (!level.getBiome(BlockPos.containing(x, 54, z)).is(dragondeep.world.EchoFeature.SEA)) return;
        // room for a whole body, and enough water below it
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (!water(level, x + i * 1.6, 54.2, z + j * 1.6) || !water(level, x + i * 1.6, 52, z + j * 1.6)) return;
        level.addParticle(Content.SHAPE.get(), x, 54.3, z, 0, 0, 0);
    }
}
