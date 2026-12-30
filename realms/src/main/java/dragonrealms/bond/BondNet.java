package dragonrealms.bond;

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
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** What goes to and fro about the band. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class BondNet {
    /** what somebody of the band is up to */
    public static final int FOLLOWS = 0, WAITS = 1, GUARDS = 2, FIGHTS = 3, WORKS = 4, APART = 5, FALLEN = 6, HURT = 7,
            /** on an expedition: left says for how long */
            AWAY = 8;

    /** set by the client */
    public static Consumer<Frames> onFrames = _ -> {
    };

    private BondNet() {
    }

    /** One of those who go with the player. @param entity the body if it is near, or -1; left: seconds until they are carried home, or well again, or back from an expedition; what: the thing that they are away for, or empty; flags: temper and habits; busy: see {@link dragonrealms.people.Busy}, and how many things they have got with it */
    public record Mate(long soul, int entity, String name, int guise, float health, float most, int level, int state, int left, boolean here, int x, int z, int style, int flags, int busy, int got, String what) {
        public int stance() {
            return this.flags & 3;
        }

        /** a blade in each hand */
        public boolean twin() {
            return (this.flags & 16) != 0;
        }

        public boolean lights() {
            return (this.flags & 4) != 0;
        }

        public boolean picks() {
            return (this.flags & 8) != 0;
        }

        static final StreamCodec<ByteBuf, Mate> CODEC = StreamCodec.of((b, m) -> {
            b.writeLong(m.soul);
            b.writeInt(m.entity);
            ByteBufCodecs.STRING_UTF8.encode(b, m.name);
            b.writeInt(m.guise);
            b.writeFloat(m.health);
            b.writeFloat(m.most);
            b.writeByte(m.level);
            b.writeByte(m.state);
            b.writeInt(m.left);
            b.writeBoolean(m.here);
            b.writeInt(m.x);
            b.writeInt(m.z);
            b.writeByte(m.style);
            b.writeByte(m.flags);
            b.writeByte(m.busy);
            b.writeInt(m.got);
            ByteBufCodecs.STRING_UTF8.encode(b, m.what);
        }, b -> new Mate(b.readLong(), b.readInt(), ByteBufCodecs.STRING_UTF8.decode(b), b.readInt(), b.readFloat(), b.readFloat(), b.readByte(), b.readByte(), b.readInt(), b.readBoolean(), b.readInt(), b.readInt(), b.readByte(), b.readByte(), b.readByte(), b.readInt(), ByteBufCodecs.STRING_UTF8.decode(b)));
    }

    /** A moment told with the lights down. @param kind what it is about; who: whose face goes with it, or -1 */
    public record Scene(String kind, Component title, List<Component> lines, int who) implements CustomPacketPayload {
        public static final Type<Scene> TYPE = new Type<>(DragonRealms.id("bond_scene"));
        static final StreamCodec<RegistryFriendlyByteBuf, Scene> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Scene::kind, ComponentSerialization.STREAM_CODEC, Scene::title, ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(12)), Scene::lines, ByteBufCodecs.VAR_INT, Scene::who, Scene::new);

        @Override
        public Type<Scene> type() {
            return TYPE;
        }
    }

    /** A question that wants a yes or a no. */
    public record Ask(int id, String kind, Component line) implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(DragonRealms.id("bond_ask"));
        static final StreamCodec<RegistryFriendlyByteBuf, Ask> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Ask::id, ByteBufCodecs.STRING_UTF8, Ask::kind, ComponentSerialization.STREAM_CODEC, Ask::line, Ask::new);

        @Override
        public Type<Ask> type() {
            return TYPE;
        }
    }

    public record Reply(int id, boolean yes) implements CustomPacketPayload {
        public static final Type<Reply> TYPE = new Type<>(DragonRealms.id("bond_reply"));
        static final StreamCodec<ByteBuf, Reply> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Reply::id, ByteBufCodecs.BOOL, Reply::yes, Reply::new);

        @Override
        public Type<Reply> type() {
            return TYPE;
        }
    }

    /** Asks for a name. */
    public record Naming(long soul, String now, boolean woman) implements CustomPacketPayload {
        public static final Type<Naming> TYPE = new Type<>(DragonRealms.id("bond_naming"));
        static final StreamCodec<ByteBuf, Naming> CODEC = StreamCodec.composite(ByteBufCodecs.LONG, Naming::soul, ByteBufCodecs.STRING_UTF8, Naming::now, ByteBufCodecs.BOOL, Naming::woman, Naming::new);

        @Override
        public Type<Naming> type() {
            return TYPE;
        }
    }

    public record Named(long soul, String name) implements CustomPacketPayload {
        public static final Type<Named> TYPE = new Type<>(DragonRealms.id("bond_named"));
        static final StreamCodec<ByteBuf, Named> CODEC = StreamCodec.composite(ByteBufCodecs.LONG, Named::soul, ByteBufCodecs.stringUtf8(64), Named::name, Named::new);

        @Override
        public Type<Named> type() {
            return TYPE;
        }
    }

    /** Somebody in the page of the sheet. @param what 0 of the band, 1 of the family, 2 a friend; hearts: 0 to 5; call: whether they can be sent for; love: 0 to 100, or -1 if it is not spoken of; next: what is missing for the next step; idea: something that they would like */
    public record Person(long soul, int entity, int guise, String name, int what, int hearts, Component line, Component where, boolean call, int love, Component next, Component idea) {
        static final StreamCodec<RegistryFriendlyByteBuf, Person> CODEC = StreamCodec.of((b, p) -> {
            b.writeLong(p.soul);
            b.writeInt(p.entity);
            b.writeInt(p.guise);
            ByteBufCodecs.STRING_UTF8.encode(b, p.name);
            b.writeByte(p.what);
            b.writeByte(p.hearts);
            ComponentSerialization.STREAM_CODEC.encode(b, p.line);
            ComponentSerialization.STREAM_CODEC.encode(b, p.where);
            b.writeBoolean(p.call);
            b.writeByte(p.love);
            ComponentSerialization.STREAM_CODEC.encode(b, p.next);
            ComponentSerialization.STREAM_CODEC.encode(b, p.idea);
        }, b -> new Person(b.readLong(), b.readInt(), b.readInt(), ByteBufCodecs.STRING_UTF8.decode(b), b.readByte(), b.readByte(), ComponentSerialization.STREAM_CODEC.decode(b), ComponentSerialization.STREAM_CODEC.decode(b), b.readBoolean(), b.readByte(), ComponentSerialization.STREAM_CODEC.decode(b), ComponentSerialization.STREAM_CODEC.decode(b)));
    }

    /** Everybody who matters to the player. @param room how many may go along */
    public record Everybody(List<Person> people, int room) implements CustomPacketPayload {
        public static final Type<Everybody> TYPE = new Type<>(DragonRealms.id("bond_everybody"));
        static final StreamCodec<RegistryFriendlyByteBuf, Everybody> CODEC = StreamCodec.composite(Person.CODEC.apply(ByteBufCodecs.list(96)), Everybody::people, ByteBufCodecs.VAR_INT, Everybody::room, Everybody::new);

        @Override
        public Type<Everybody> type() {
            return TYPE;
        }
    }

    /** Opens the page, or sends for somebody. */
    public record Send(long soul) implements CustomPacketPayload {
        public static final Type<Send> TYPE = new Type<>(DragonRealms.id("bond_send"));
        static final StreamCodec<ByteBuf, Send> CODEC = ByteBufCodecs.LONG.map(Send::new, Send::soul);

        @Override
        public Type<Send> type() {
            return TYPE;
        }
    }

    /**
     * An order has been understood: by whom, and what it is about.
     *
     * @param order  see {@link Orders}
     * @param entity the creature that was pointed at, or -1
     * @param much   how wide the area is that they keep
     */
    public record Heard(List<Integer> who, int order, int entity, BlockPos at, int much) implements CustomPacketPayload {
        public static final Type<Heard> TYPE = new Type<>(DragonRealms.id("bond_heard"));
        static final StreamCodec<ByteBuf, Heard> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(16)), Heard::who, ByteBufCodecs.VAR_INT, Heard::order, ByteBufCodecs.VAR_INT, Heard::entity, BlockPos.STREAM_CODEC, Heard::at, ByteBufCodecs.VAR_INT, Heard::much, Heard::new);

        @Override
        public Type<Heard> type() {
            return TYPE;
        }
    }

    public static Consumer<Heard> onHeard = _ -> {
    };

    /** Somebody points at something. @param who the one who does; sort: which sign, see {@link dragonrealms.roam.RoamNet.Sort}; entity: the creature that it is about, or -1; ticks: how long the sign stays */
    public record Ping(int who, int sort, int entity, BlockPos at, int ticks) implements CustomPacketPayload {
        public static final Type<Ping> TYPE = new Type<>(DragonRealms.id("bond_ping"));
        static final StreamCodec<ByteBuf, Ping> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Ping::who, ByteBufCodecs.VAR_INT, Ping::sort, ByteBufCodecs.VAR_INT, Ping::entity, BlockPos.STREAM_CODEC, Ping::at, ByteBufCodecs.VAR_INT, Ping::ticks, Ping::new);

        @Override
        public Type<Ping> type() {
            return TYPE;
        }
    }

    public static Consumer<Ping> onPing = _ -> {
    };

    /** In a hardcore world: there is a child who can go on. */
    public record Hope(String name) implements CustomPacketPayload {
        public static final Type<Hope> TYPE = new Type<>(DragonRealms.id("bond_hope"));
        static final StreamCodec<ByteBuf, Hope> CODEC = ByteBufCodecs.STRING_UTF8.map(Hope::new, Hope::name);

        @Override
        public Type<Hope> type() {
            return TYPE;
        }
    }

    public static Consumer<Hope> onHope = _ -> {
    };
    public static Consumer<Everybody> onEverybody = _ -> {
    };
    public static Consumer<Naming> onNaming = _ -> {
    };

    public static Consumer<Scene> onScene = _ -> {
    };
    public static Consumer<Ask> onAsk = _ -> {
    };

    /** by player: what they will see when nobody is after them any more */
    private static final java.util.Map<java.util.UUID, java.util.ArrayDeque<Scene>> LATER = new java.util.HashMap<>();

    static void scene(ServerPlayer player, String kind, Component title, List<Component> lines, int who) {
        Scene scene = new Scene(kind, title, lines, who);
        // a picture over the whole screen in the middle of a fight could be the end of it
        if (LATER.containsKey(player.getUUID()) || Nest.danger(player)) LATER.computeIfAbsent(player.getUUID(), _ -> new java.util.ArrayDeque<>()).add(scene);
        else PacketDistributor.sendToPlayer(player, scene);
    }

    static void calm(ServerPlayer player) {
        var all = LATER.get(player.getUUID());
        if (all == null || Nest.danger(player)) return;
        if (all.peek() instanceof Scene next) PacketDistributor.sendToPlayer(player, next);
        all.poll();
        if (all.isEmpty()) LATER.remove(player.getUUID());
    }

    public record Frames(List<Mate> mates) implements CustomPacketPayload {
        public static final Type<Frames> TYPE = new Type<>(DragonRealms.id("bond_frames"));
        static final StreamCodec<ByteBuf, Frames> CODEC = Mate.CODEC.apply(ByteBufCodecs.list(16)).map(Frames::new, Frames::mates);

        @Override
        public Type<Frames> type() {
            return TYPE;
        }
    }

    /** What the player asks for. @param soul one of them, or 0 for all; entity: the creature pointed at, or -1; at: the block pointed at */
    public record Order(int what, long soul, int entity, BlockPos at) implements CustomPacketPayload {
        public static final Type<Order> TYPE = new Type<>(DragonRealms.id("bond_order"));
        static final StreamCodec<ByteBuf, Order> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Order::what, ByteBufCodecs.LONG, Order::soul, ByteBufCodecs.VAR_INT, Order::entity, BlockPos.STREAM_CODEC, Order::at, Order::new);

        @Override
        public Type<Order> type() {
            return TYPE;
        }
    }

    /**
     * The pick.
     *
     * @param at     the block pointed at; top: on its upper side
     * @param way    see {@link Dig.Way}; dir: where the player looks, see {@link net.minecraft.core.Direction#from2DDataValue}
     * @param much   blocks, or 0 for as far as it makes sense: the layer of diamonds, or out to the sky
     * @param wide   lines side by side, or 0 for one for each of them
     * @param wanted the minerals that are taken out of the walls, see {@link Minerals}; stone: plain stone is kept as well
     */
    public record Mine(long soul, BlockPos at, boolean top, int way, int dir, int much, int high, int wide, List<String> wanted, boolean stone) implements CustomPacketPayload {
        public static final Type<Mine> TYPE = new Type<>(DragonRealms.id("bond_mine"));
        static final StreamCodec<ByteBuf, Mine> CODEC = StreamCodec.of((b, m) -> {
            b.writeLong(m.soul);
            BlockPos.STREAM_CODEC.encode(b, m.at);
            b.writeBoolean(m.top);
            b.writeByte(m.way);
            b.writeByte(m.dir);
            b.writeShort(m.much);
            b.writeByte(m.high);
            b.writeByte(m.wide);
            IDS.encode(b, m.wanted);
            b.writeBoolean(m.stone);
        }, b -> new Mine(b.readLong(), BlockPos.STREAM_CODEC.decode(b), b.readBoolean(), b.readByte(), b.readByte(), b.readShort(), b.readByte(), b.readByte(), IDS.decode(b), b.readBoolean()));

        @Override
        public Type<Mine> type() {
            return TYPE;
        }
    }

    private static final StreamCodec<ByteBuf, List<String>> IDS = ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(64));

    /**
     * Work that wants to be chosen: wood, an area to keep (much is how wide), or a home (much is 1 to live there, 0 only to know it).
     *
     * @param soul one of them, or 0 for all
     * @param at   the block pointed at; top: on its upper side
     * @param dir  where the player looks, see {@link net.minecraft.core.Direction#from2DDataValue}
     * @param much blocks around, stacks of stone (0 without end), or blocks of length; high and wide are for tunnels, 0 wide is one line for each of them. For wood high is 1 if only trees of the kind pointed at are meant
     */
    public record Job(int what, long soul, BlockPos at, boolean top, int dir, int much, int high, int wide) implements CustomPacketPayload {
        public static final Type<Job> TYPE = new Type<>(DragonRealms.id("bond_job"));
        static final StreamCodec<ByteBuf, Job> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Job::what, ByteBufCodecs.LONG, Job::soul, BlockPos.STREAM_CODEC, Job::at, ByteBufCodecs.BOOL, Job::top, ByteBufCodecs.VAR_INT, Job::dir,
                ByteBufCodecs.VAR_INT, Job::much, ByteBufCodecs.VAR_INT, Job::high, ByteBufCodecs.VAR_INT, Job::wide, Job::new);

        @Override
        public Type<Job> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("bonds4");
        r.playToClient(Hope.TYPE, Hope.CODEC, (p, _) -> onHope.accept(p));
        r.playToClient(Heard.TYPE, Heard.CODEC, (p, _) -> onHeard.accept(p));
        r.playToClient(Ping.TYPE, Ping.CODEC, (p, _) -> onPing.accept(p));
        r.playToClient(Everybody.TYPE, Everybody.CODEC, (p, _) -> onEverybody.accept(p));
        r.playToServer(Send.TYPE, Send.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) Census.answer(player, p.soul);
        });
        r.playToClient(Naming.TYPE, Naming.CODEC, (p, _) -> onNaming.accept(p));
        r.playToServer(Named.TYPE, Named.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) Nursery.name(player, p.soul, p.name);
        });
        r.playToClient(Scene.TYPE, Scene.CODEC, (p, _) -> onScene.accept(p));
        r.playToClient(Ask.TYPE, Ask.CODEC, (p, _) -> onAsk.accept(p));
        r.playToServer(Reply.TYPE, Reply.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) Vows.answer(player, p.id, p.yes);
        });
        r.playToClient(Frames.TYPE, Frames.CODEC, (p, _) -> onFrames.accept(p));
        r.playToServer(Order.TYPE, Order.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) Orders.take(player, p);
        });
        r.playToServer(Mine.TYPE, Mine.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) Orders.mine(player, p);
        });
        r.playToServer(Job.TYPE, Job.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) Orders.work(player, p);
        });
    }
}
