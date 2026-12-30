package dragonelements.wind;

import com.iafenvoy.iceandfire.particle.DragonParticleType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public class GustParticleType extends DragonParticleType<GustParticleType> {
    public GustParticleType(float scale) {
        super(scale);
    }

    @Override
    public ParticleType<?> getType() {
        return WindElement.PARTICLE.get();
    }

    @Override
    public MapCodec<GustParticleType> codec() {
        return Codec.FLOAT.fieldOf("scale").xmap(GustParticleType::new, GustParticleType::getScale);
    }

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, GustParticleType> streamCodec() {
        return StreamCodec.composite(ByteBufCodecs.FLOAT, GustParticleType::getScale, GustParticleType::new);
    }
}
