package dragonelements.arcane;

import com.iafenvoy.iceandfire.particle.DragonParticleType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Sparks, motes and runes of arcane light. */
public class StarParticleType extends DragonParticleType<StarParticleType> {
    public StarParticleType(float scale) {
        super(scale);
    }

    @Override
    public ParticleType<?> getType() {
        return ArcaneElement.PARTICLE.get();
    }

    @Override
    public MapCodec<StarParticleType> codec() {
        return Codec.FLOAT.fieldOf("scale").xmap(StarParticleType::new, StarParticleType::getScale);
    }

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, StarParticleType> streamCodec() {
        return StreamCodec.composite(ByteBufCodecs.FLOAT, StarParticleType::getScale, StarParticleType::new);
    }
}
