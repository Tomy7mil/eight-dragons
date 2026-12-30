package dragonelements.water;

import com.iafenvoy.iceandfire.particle.DragonParticleType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public class WaterParticleType extends DragonParticleType<WaterParticleType> {
    public WaterParticleType(float scale) {
        super(scale);
    }

    @Override
    public ParticleType<?> getType() {
        return WaterElement.PARTICLE.get();
    }

    @Override
    public MapCodec<WaterParticleType> codec() {
        return Codec.FLOAT.fieldOf("scale").xmap(WaterParticleType::new, WaterParticleType::getScale);
    }

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, WaterParticleType> streamCodec() {
        return StreamCodec.composite(ByteBufCodecs.FLOAT, WaterParticleType::getScale, WaterParticleType::new);
    }
}
