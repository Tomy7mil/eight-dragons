package dragondeep.noise;

import dragondeep.DragonDeep;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.IntConsumer;

@EventBusSubscriber(modid = DragonDeep.ID)
public final class Payloads {
    /** set by the client: how loud one is, or -1 in other worlds */
    public static IntConsumer loud = _ -> {
    };

    private Payloads() {
    }

    public record Loud(byte level) implements CustomPacketPayload {
        public static final Type<Loud> TYPE = new Type<>(DragonDeep.id("loud"));
        static final StreamCodec<io.netty.buffer.ByteBuf, Loud> CODEC = ByteBufCodecs.BYTE.map(Loud::new, Loud::level);

        @Override
        public Type<Loud> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(Loud.TYPE, Loud.CODEC, (loudness, _) -> loud.accept(loudness.level));
    }
}
