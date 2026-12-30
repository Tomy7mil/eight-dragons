package dragonbeasts;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/** Tells those who see a creature what its body does. @param wind ticks of preparation @param act ticks afterwards */
public record Posture(int entity, int pose, int wind, int act) implements CustomPacketPayload {
    public static final Type<Posture> TYPE = new Type<>(DragonBeasts.id("posture"));
    private static final StreamCodec<ByteBuf, Posture> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Posture::entity, ByteBufCodecs.VAR_INT, Posture::pose, ByteBufCodecs.VAR_INT, Posture::wind, ByteBufCodecs.VAR_INT, Posture::act, Posture::new);

    @Override
    public Type<Posture> type() {
        return TYPE;
    }

    static void send(Mob mob, Pose pose, int wind, int act) {
        PacketDistributor.sendToPlayersTrackingEntity(mob, new Posture(mob.getId(), pose.ordinal(), wind, act));
    }

    /** Set by the client. */
    public static Consumer<Posture> shown = _ -> {
    };

    @EventBusSubscriber(modid = DragonBeasts.ID)
    static final class Register {
        @SubscribeEvent
        static void register(RegisterPayloadHandlersEvent event) {
            event.registrar("1").playToClient(TYPE, CODEC, (posture, _) -> shown.accept(posture));
        }
    }
}
