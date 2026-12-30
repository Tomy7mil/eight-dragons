package com.iafenvoy.uranus.network.payload;

import com.iafenvoy.uranus.Uranus;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

public record AnimationPayload(int entityID, int index) implements CustomPacketPayload {
    public static final Type<AnimationPayload> ID = new Type<>(Identifier.fromNamespaceAndPath(Uranus.MOD_ID, "animation"));
    public static final StreamCodec<ByteBuf, AnimationPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AnimationPayload::entityID,
            ByteBufCodecs.VAR_INT, AnimationPayload::index,
            AnimationPayload::new);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
