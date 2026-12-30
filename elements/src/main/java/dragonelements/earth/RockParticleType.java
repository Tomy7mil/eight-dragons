package dragonelements.earth;

import com.iafenvoy.iceandfire.particle.DragonParticleType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public class RockParticleType extends DragonParticleType<RockParticleType> {
    public RockParticleType(float scale) {
        super(scale);
    }

    @Override
    public ParticleType<?> getType() {
        return EarthElement.PARTICLE.get();
    }

    @Override
    public MapCodec<RockParticleType> codec() {
        return Codec.FLOAT.fieldOf("scale").xmap(RockParticleType::new, RockParticleType::getScale);
    }

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, RockParticleType> streamCodec() {
        return StreamCodec.composite(ByteBufCodecs.FLOAT, RockParticleType::getScale, RockParticleType::new);
    }
}
