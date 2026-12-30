package dragonvoid;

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
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.function.Consumer;

/** What the server tells a client: words in red, how dark it is, that somebody is being taken, and the end. */
@EventBusSubscriber(modid = DragonVoid.ID)
public final class Net {
    /** set by the client */
    public static Consumer<Words> words = _ -> {
    };
    public static Consumer<Gloom> gloom = _ -> {
    };
    public static Consumer<Taken> taken = _ -> {
    };
    public static Consumer<Finale> finale = _ -> {
    };

    private Net() {
    }

    /** Lines that are written over the sight, one after the other. @param ticks for each of them */
    public record Words(int ticks, List<String> lines) implements CustomPacketPayload {
        public static final Type<Words> TYPE = new Type<>(DragonVoid.id("words"));
        static final StreamCodec<ByteBuf, Words> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Words::ticks, ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(8)), Words::lines, Words::new);

        public static Words of(int ticks, String... lines) {
            return new Words(ticks, List.of(lines));
        }

        @Override
        public Type<Words> type() {
            return TYPE;
        }
    }

    /** 1 as it is there, 2 darker, 3 while the dark comes in, 4 red */
    public record Gloom(int level) implements CustomPacketPayload {
        public static final Type<Gloom> TYPE = new Type<>(DragonVoid.id("gloom"));
        static final StreamCodec<ByteBuf, Gloom> CODEC = ByteBufCodecs.VAR_INT.map(Gloom::new, Gloom::level);

        @Override
        public Type<Gloom> type() {
            return TYPE;
        }
    }

    /** @param ticks until nothing is seen any more */
    public record Taken(int ticks) implements CustomPacketPayload {
        public static final Type<Taken> TYPE = new Type<>(DragonVoid.id("taken"));
        static final StreamCodec<ByteBuf, Taken> CODEC = ByteBufCodecs.VAR_INT.map(Taken::new, Taken::ticks);

        @Override
        public Type<Taken> type() {
            return TYPE;
        }
    }

    /** What is to be told at the end. */
    public record Finale(int days, List<Component> heroes, List<Component> friends, List<Component> family, List<Integer> numbers) implements CustomPacketPayload {
        public static final Type<Finale> TYPE = new Type<>(DragonVoid.id("finale"));
        private static final StreamCodec<RegistryFriendlyByteBuf, List<Component>> NAMES = ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(64));
        static final StreamCodec<RegistryFriendlyByteBuf, Finale> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Finale::days, NAMES, Finale::heroes, NAMES, Finale::friends, NAMES, Finale::family,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(16)), Finale::numbers, Finale::new);

        @Override
        public Type<Finale> type() {
            return TYPE;
        }
    }

    /** The client has seen it all. */
    public record Seen() implements CustomPacketPayload {
        public static final Type<Seen> TYPE = new Type<>(DragonVoid.id("seen"));
        static final StreamCodec<ByteBuf, Seen> CODEC = StreamCodec.unit(new Seen());

        @Override
        public Type<Seen> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var all = event.registrar("1");
        all.playToClient(Words.TYPE, Words.CODEC, (p, _) -> words.accept(p));
        all.playToClient(Gloom.TYPE, Gloom.CODEC, (p, _) -> gloom.accept(p));
        all.playToClient(Taken.TYPE, Taken.CODEC, (p, _) -> taken.accept(p));
        all.playToClient(Finale.TYPE, Finale.CODEC, (p, _) -> finale.accept(p));
        all.playToServer(Seen.TYPE, Seen.CODEC, (_, context) -> {
            if (context.player() instanceof ServerPlayer player) Hall.seen(player);
        });
    }
}
