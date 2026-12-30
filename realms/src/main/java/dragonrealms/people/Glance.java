package dragonrealms.people;

import dragonrealms.DragonRealms;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * A look at somebody from close by: the client asks what they are doing, and the server says it as it is at that moment. Only for the one that is looked at,
 * about once in a second, so that nothing of it is ever sent about all the others.
 */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Glance {
    /** blocks from which on nobody can tell any more */
    private static final double FAR = 14;

    /** Set by the client: what it does with the answer. */
    public static Consumer<Tells> onTells = _ -> {
    };

    private Glance() {
    }

    /** "What is that one doing?" */
    public record Asks(int who) implements CustomPacketPayload {
        public static final Type<Asks> TYPE = new Type<>(DragonRealms.id("glance"));
        static final StreamCodec<ByteBuf, Asks> CODEC = ByteBufCodecs.VAR_INT.map(Asks::new, Asks::who);

        @Override
        public Type<Asks> type() {
            return TYPE;
        }
    }

    /** @param line what they are doing, or nothing if there is nothing to say */
    public record Tells(int who, Optional<Component> line) implements CustomPacketPayload {
        public static final Type<Tells> TYPE = new Type<>(DragonRealms.id("glance_says"));
        static final StreamCodec<RegistryFriendlyByteBuf, Tells> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Tells::who, ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), Tells::line, Tells::new);

        @Override
        public Type<Tells> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("1");
        r.playToClient(Tells.TYPE, Tells.CODEC, (p, _) -> onTells.accept(p));
        r.playToServer(Asks.TYPE, Asks.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) answer(player, p.who);
        });
    }

    static void answer(ServerPlayer player, int id) {
        var who = player.level().getEntity(id);
        if (who == null || who.isInvisible() || who.distanceToSqr(player) > FAR * FAR) return;
        if (who instanceof Citizen citizen) PacketDistributor.sendToPlayer(player, new Tells(id, Optional.ofNullable(Report.now(citizen))));
        else if (who instanceof dragonrealms.bond.Child child) PacketDistributor.sendToPlayer(player, new Tells(id, Optional.ofNullable(dragonrealms.bond.Doings.of(child))));
    }
}
