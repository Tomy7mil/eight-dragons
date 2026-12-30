package dragonrealms.friends;

import dragonrealms.DragonRealms;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** What goes to and fro between two players who have something to do with each other. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class FriendNet {
    private FriendNet() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> named(String name) {
        return new CustomPacketPayload.Type<>(DragonRealms.id("friend_" + name));
    }

    /** Somebody asks something. @param who the player who asks, or -1 if they are far away; ticks: how long there is to answer */
    public record Question(int id, int who, String kind, Component line, int ticks) implements CustomPacketPayload {
        public static final Type<Question> TYPE = named("question");
        static final StreamCodec<RegistryFriendlyByteBuf, Question> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Question::id, ByteBufCodecs.INT, Question::who, ByteBufCodecs.STRING_UTF8, Question::kind, ComponentSerialization.STREAM_CODEC, Question::line, ByteBufCodecs.VAR_INT, Question::ticks, Question::new);

        @Override
        public Type<Question> type() {
            return TYPE;
        }
    }

    /** A question needs no answer any more. */
    public record Settled(int id) implements CustomPacketPayload {
        public static final Type<Settled> TYPE = named("settled");
        static final StreamCodec<ByteBuf, Settled> CODEC = ByteBufCodecs.VAR_INT.map(Settled::new, Settled::id);

        @Override
        public Type<Settled> type() {
            return TYPE;
        }
    }

    public record Reply(int id, boolean yes) implements CustomPacketPayload {
        public static final Type<Reply> TYPE = named("reply");
        static final StreamCodec<ByteBuf, Reply> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Reply::id, ByteBufCodecs.BOOL, Reply::yes, Reply::new);

        @Override
        public Type<Reply> type() {
            return TYPE;
        }
    }

    /** Whether this player does not want to be asked anything. */
    public record Quiet(boolean on) implements CustomPacketPayload {
        public static final Type<Quiet> TYPE = named("quiet");
        static final StreamCodec<ByteBuf, Quiet> CODEC = ByteBufCodecs.BOOL.map(Quiet::new, Quiet::on);

        @Override
        public Type<Quiet> type() {
            return TYPE;
        }
    }

    // ---- things that change hands

    /** What of a place of the own bag is offered. */
    public record Offered(int slot, int count) {
        static final StreamCodec<ByteBuf, Offered> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Offered::slot, ByteBufCodecs.VAR_INT, Offered::count, Offered::new);
    }

    /** The table between two who trade. @param edition of what lies there: one agrees to that and to nothing else; rests: ticks before one can agree; note: why it did not come to anything */
    public record Table(int id, int who, int edition, List<Offered> mine, List<ItemStack> theirs, boolean iAgree, boolean theyAgree, int rests, Component note) implements CustomPacketPayload {
        public static final Type<Table> TYPE = named("table");
        static final StreamCodec<RegistryFriendlyByteBuf, Table> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Table::id, ByteBufCodecs.VAR_INT, Table::who, ByteBufCodecs.VAR_INT, Table::edition, Offered.CODEC.apply(ByteBufCodecs.list(Barter.PLACES)), Table::mine,
                ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(Barter.PLACES)), Table::theirs, ByteBufCodecs.BOOL, Table::iAgree, ByteBufCodecs.BOOL, Table::theyAgree, ByteBufCodecs.VAR_INT, Table::rests, ComponentSerialization.STREAM_CODEC, Table::note, Table::new);

        @Override
        public Type<Table> type() {
            return TYPE;
        }
    }

    /** The table is cleared. @param done whether things have changed hands */
    public record Cleared(int id, boolean done) implements CustomPacketPayload {
        public static final Type<Cleared> TYPE = named("cleared");
        static final StreamCodec<ByteBuf, Cleared> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Cleared::id, ByteBufCodecs.BOOL, Cleared::done, Cleared::new);

        @Override
        public Type<Cleared> type() {
            return TYPE;
        }
    }

    /** @param count how many of what lies in that place of the bag are offered from now on, 0 for none */
    public record Offer(int id, int slot, int count) implements CustomPacketPayload {
        public static final Type<Offer> TYPE = named("offer");
        static final StreamCodec<ByteBuf, Offer> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Offer::id, ByteBufCodecs.VAR_INT, Offer::slot, ByteBufCodecs.VAR_INT, Offer::count, Offer::new);

        @Override
        public Type<Offer> type() {
            return TYPE;
        }
    }

    public static final int LEAVE = -1, WAIT = -2;

    /** @param edition what one has seen and agrees to, {@link #WAIT} for not any more, or {@link #LEAVE} to go */
    public record Agree(int id, int edition) implements CustomPacketPayload {
        public static final Type<Agree> TYPE = named("agree");
        static final StreamCodec<ByteBuf, Agree> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Agree::id, ByteBufCodecs.VAR_INT, Agree::edition, Agree::new);

        @Override
        public Type<Agree> type() {
            return TYPE;
        }
    }

    // ---- a duel, a way

    /** How a duel stands. @param who the other one, or -1 when it is over; both shares 0 to 1; ready: ticks until it begins */
    public record Bout(int who, float mine, float theirs, int ready) implements CustomPacketPayload {
        public static final Type<Bout> TYPE = named("bout");
        static final StreamCodec<ByteBuf, Bout> CODEC = StreamCodec.composite(ByteBufCodecs.INT, Bout::who, ByteBufCodecs.FLOAT, Bout::mine, ByteBufCodecs.FLOAT, Bout::theirs, ByteBufCodecs.VAR_INT, Bout::ready, Bout::new);

        @Override
        public Type<Bout> type() {
            return TYPE;
        }
    }

    /** Where somebody is whom one goes to. @param name empty if one does not go to anybody any more */
    public record Lead(int who, String name, BlockPos at) implements CustomPacketPayload {
        public static final Type<Lead> TYPE = named("lead");
        static final StreamCodec<ByteBuf, Lead> CODEC = StreamCodec.composite(ByteBufCodecs.INT, Lead::who, ByteBufCodecs.stringUtf8(64), Lead::name, BlockPos.STREAM_CODEC, Lead::at, Lead::new);

        @Override
        public Type<Lead> type() {
            return TYPE;
        }
    }

    /** Set by the client. */
    public static Consumer<Question> onQuestion = _ -> {
    };
    public static Consumer<Settled> onSettled = _ -> {
    };
    public static Consumer<Table> onTable = _ -> {
    };
    public static Consumer<Cleared> onCleared = _ -> {
    };
    public static Consumer<Bout> onBout = _ -> {
    };
    public static Consumer<Lead> onLead = _ -> {
    };

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("friends1");
        r.playToClient(Question.TYPE, Question.CODEC, (p, _) -> onQuestion.accept(p));
        r.playToClient(Settled.TYPE, Settled.CODEC, (p, _) -> onSettled.accept(p));
        r.playToClient(Table.TYPE, Table.CODEC, (p, _) -> onTable.accept(p));
        r.playToClient(Cleared.TYPE, Cleared.CODEC, (p, _) -> onCleared.accept(p));
        r.playToClient(Bout.TYPE, Bout.CODEC, (p, _) -> onBout.accept(p));
        r.playToClient(Lead.TYPE, Lead.CODEC, (p, _) -> onLead.accept(p));
        r.playToServer(Reply.TYPE, Reply.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) Asks.answer(player, p.id, p.yes);
        });
        r.playToServer(Quiet.TYPE, Quiet.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) Asks.quiet(player, p.on);
        });
        r.playToServer(Offer.TYPE, Offer.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) Barter.offer(player, p.id, p.slot, p.count);
        });
        r.playToServer(Agree.TYPE, Agree.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) Barter.agree(player, p.id, p.edition);
        });
    }

    static void send(ServerPlayer player, CustomPacketPayload what) {
        if (!player.hasDisconnected()) PacketDistributor.sendToPlayer(player, what);
    }
}
