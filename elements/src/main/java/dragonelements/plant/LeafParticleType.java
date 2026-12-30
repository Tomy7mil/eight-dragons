package dragonelements.plant;

import com.iafenvoy.iceandfire.particle.DragonParticleType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public class LeafParticleType extends DragonParticleType<LeafParticleType> {
    public LeafParticleType(float scale) {
        super(scale);
    }

    @Override
    public ParticleType<?> getType() {
        return PlantElement.PARTICLE.get();
    }

    @Override
    public MapCodec<LeafParticleType> codec() {
        return Codec.FLOAT.fieldOf("scale").xmap(LeafParticleType::new, LeafParticleType::getScale);
    }

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, LeafParticleType> streamCodec() {
        return StreamCodec.composite(ByteBufCodecs.FLOAT, LeafParticleType::getScale, LeafParticleType::new);
    }
}
