package com.iafenvoy.iceandfire.particle;

import com.iafenvoy.iceandfire.particle.breath.BreathStreams;
import net.minecraft.world.phys.Vec3;
import com.iafenvoy.uranus.object.VecUtil;
import com.iafenvoy.uranus.util.RandomHelper;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class DragonFlameParticle extends SingleQuadParticle {
    protected DragonFlameParticle(DragonFlameParticleType parameters, ClientLevel world, double x, double y, double z, double velocityX, double velocityY, double velocityZ, TextureAtlasSprite sprite) {
        super(world, x, y, z, sprite);
        float size = parameters.getScale();
        this.quadSize *= (float) RandomHelper.nextDouble(size, size * 2);
        this.lifetime = 30;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.setParticleSpeed(RandomHelper.randomize(velocityX, 0.5), RandomHelper.randomize(velocityY, 0.5), RandomHelper.randomize(velocityZ, 0.5));
    }

    public static ParticleProvider<DragonFlameParticleType> factory(SpriteSet spriteProvider) {
        return (parameters, world, x, y, z, velocityX, velocityY, velocityZ, random) -> {
            if (BreathStreams.feed(BreathStreams.Kind.FIRE, x, y, z, velocityX, velocityY, velocityZ)) return null;
            if (velocityX * velocityX + velocityY * velocityY + velocityZ * velocityZ < 0.01) {
                BreathStreams.trail(BreathStreams.Kind.FIRE, new Vec3(x, y, z), parameters.getScale());
                return null;
            }
            BreathStreams.loose(BreathStreams.Kind.FIRE, new Vec3(x, y, z), new Vec3(velocityX, velocityY, velocityZ), parameters.getScale());
            return null;
        };
    }

    @Override
    public int getLightCoords(float partialTick) {
        return 15728880;
    }

    @SuppressWarnings("deprecation")
    @Override
    public void tick() {
        super.tick();
        BlockState state = this.level.getBlockState(VecUtil.createBlockPos(this.x, this.y, this.z));
        if (state.isSolid())
            this.remove();
    }

    @Override
    public @NotNull Layer getLayer() {
        return Layer.TRANSLUCENT;
    }
}
