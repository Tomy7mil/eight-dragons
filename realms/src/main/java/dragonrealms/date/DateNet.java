package dragonrealms.date;

import dragonrealms.DragonRealms;
import dragonrealms.people.Act;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.function.Consumer;

/** What goes between both sides during an evening. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class DateNet {
    private DateNet() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> named(String name) {
        return new CustomPacketPayload.Type<>(DragonRealms.id("date_" + name));
    }

    private static final StreamCodec<ByteBuf, Vec3> POINT = StreamCodec.of((b, v) -> {
        b.writeDouble(v.x);
        b.writeDouble(v.y);
        b.writeDouble(v.z);
    }, b -> new Vec3(b.readDouble(), b.readDouble(), b.readDouble()));

    /** A player does something with the whole body. @param ticks how long, 0 for not any more; lift: how much higher than the feet of the player the floor is, in blocks; yaw: where the body looks, or NaN; hold: what is seen in the hand instead of what is there */
    public record Posed(int who, int act, int ticks, float lift, float yaw, ItemStack hold) implements CustomPacketPayload {
        public static final Type<Posed> TYPE = named("posed");
        static final StreamCodec<RegistryFriendlyByteBuf, Posed> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Posed::who, ByteBufCodecs.VAR_INT, Posed::act, ByteBufCodecs.VAR_INT, Posed::ticks, ByteBufCodecs.FLOAT, Posed::lift, ByteBufCodecs.FLOAT, Posed::yaw, ItemStack.OPTIONAL_STREAM_CODEC, Posed::hold, Posed::new);

        @Override
        public Type<Posed> type() {
            return TYPE;
        }
    }

    /** An evening begins. @param cast who sits there, the player who gets this first, then the one it is about; middle: of the table; yaw: from the player to the other one; sort: see {@link Venue.Sort}; parts: the names of its parts */
    public record Begin(int scene, List<Integer> cast, Vec3 middle, float yaw, int sort, boolean love, List<Component> parts) implements CustomPacketPayload {
        public static final Type<Begin> TYPE = named("begin");
        static final StreamCodec<RegistryFriendlyByteBuf, Begin> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Begin::scene, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(12)), Begin::cast, POINT, Begin::middle, ByteBufCodecs.FLOAT, Begin::yaw, ByteBufCodecs.VAR_INT, Begin::sort, ByteBufCodecs.BOOL, Begin::love,
                ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(8)), Begin::parts, Begin::new);

        @Override
        public Type<Begin> type() {
            return TYPE;
        }
    }

    /** Somebody says something. @param speaker who, or -1 for what happens; said: what the player has just said, or nothing; mood: how good the evening is, 0 to 100, and what the last words did to it; part: of the evening; turn: whose turn it is to answer, or nothing for the player who gets this */
    public record Line(int scene, int speaker, Component line, Component said, List<Component> answers, int mood, int change, int part, Component turn, int ticks) implements CustomPacketPayload {
        public static final Type<Line> TYPE = named("line");
        static final StreamCodec<RegistryFriendlyByteBuf, Line> CODEC = StreamCodec.of((b, l) -> {
            b.writeVarInt(l.scene);
            b.writeVarInt(l.speaker + 1);
            ComponentSerialization.STREAM_CODEC.encode(b, l.line);
            ComponentSerialization.STREAM_CODEC.encode(b, l.said);
            ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.<RegistryFriendlyByteBuf, Component>list(6)).encode(b, l.answers);
            b.writeByte(l.mood);
            b.writeByte(l.change);
            b.writeByte(l.part);
            ComponentSerialization.STREAM_CODEC.encode(b, l.turn);
            b.writeVarInt(l.ticks);
        }, b -> new Line(b.readVarInt(), b.readVarInt() - 1, ComponentSerialization.STREAM_CODEC.decode(b), ComponentSerialization.STREAM_CODEC.decode(b), ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.<RegistryFriendlyByteBuf, Component>list(6)).decode(b), b.readByte(), b.readByte(), b.readByte(), ComponentSerialization.STREAM_CODEC.decode(b), b.readVarInt()));

        @Override
        public Type<Line> type() {
            return TYPE;
        }
    }

    public static final int LEAVE = -1, ON = -2;

    /** @param answer which one, {@link #LEAVE} to get up or {@link #ON} to hear what comes next */
    public record Choose(int scene, int answer) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = named("choose");
        static final StreamCodec<ByteBuf, Choose> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Choose::scene, ByteBufCodecs.VAR_INT, Choose::answer, Choose::new);

        @Override
        public Type<Choose> type() {
            return TYPE;
        }
    }

    /** It is over: whatever screen of an evening is open goes. */
    public record Over() implements CustomPacketPayload {
        public static final Type<Over> TYPE = named("over");
        static final StreamCodec<ByteBuf, Over> CODEC = StreamCodec.unit(new Over());

        @Override
        public Type<Over> type() {
            return TYPE;
        }
    }

    public record Cue(int at, Component line) {
        static final StreamCodec<RegistryFriendlyByteBuf, Cue> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Cue::at, ComponentSerialization.STREAM_CODEC, Cue::line, Cue::new);
    }

    /** Two bodies, seen from the side as in a play: an embrace, a kiss on the cheek, a question on one knee. */
    public record Moment(int scene, String kind, int with, int ticks, List<Cue> cues) implements CustomPacketPayload {
        public static final Type<Moment> TYPE = named("moment");
        static final StreamCodec<RegistryFriendlyByteBuf, Moment> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Moment::scene, ByteBufCodecs.STRING_UTF8, Moment::kind, ByteBufCodecs.VAR_INT, Moment::with, ByteBufCodecs.VAR_INT, Moment::ticks, Cue.CODEC.apply(ByteBufCodecs.list(12)), Moment::cues, Moment::new);

        @Override
        public Type<Moment> type() {
            return TYPE;
        }
    }

    /** A dance begins. @param first ticks until the first step; beats: ticks between a step and the next one, for each; steps: 0 ahead, 1 to the right, 2 back, 3 to the left; tune: which one is played */
    public record Steps(int scene, int with, Vec3 middle, int first, List<Integer> beats, List<Integer> steps, int tune) implements CustomPacketPayload {
        public static final Type<Steps> TYPE = named("steps");
        static final StreamCodec<RegistryFriendlyByteBuf, Steps> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Steps::scene, ByteBufCodecs.VAR_INT, Steps::with, POINT, Steps::middle, ByteBufCodecs.VAR_INT, Steps::first, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(64)), Steps::beats, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(64)), Steps::steps, ByteBufCodecs.VAR_INT, Steps::tune, Steps::new);

        @Override
        public Type<Steps> type() {
            return TYPE;
        }
    }

    /** One step has been made. @param grade 0 missed, 1 good, 2 just in time */
    public record Stepped(int scene, int grade) implements CustomPacketPayload {
        public static final Type<Stepped> TYPE = named("stepped");
        static final StreamCodec<ByteBuf, Stepped> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Stepped::scene, ByteBufCodecs.VAR_INT, Stepped::grade, Stepped::new);

        @Override
        public Type<Stepped> type() {
            return TYPE;
        }
    }

    /** The small panel with what one has agreed to. @param tone 0 it is still early, 1 on the way, 2 they wait; at: where it is, or nowhere while the title is empty */
    public record Panel(Component title, Component what, Component place, BlockPos at, boolean here, int tone, boolean love) implements CustomPacketPayload {
        public static final Panel NOTHING = new Panel(Component.empty(), Component.empty(), Component.empty(), BlockPos.ZERO, false, 0, false);
        public static final Type<Panel> TYPE = named("panel");
        static final StreamCodec<RegistryFriendlyByteBuf, Panel> CODEC = StreamCodec.composite(ComponentSerialization.STREAM_CODEC, Panel::title, ComponentSerialization.STREAM_CODEC, Panel::what, ComponentSerialization.STREAM_CODEC, Panel::place, BlockPos.STREAM_CODEC, Panel::at, ByteBufCodecs.BOOL, Panel::here, ByteBufCodecs.VAR_INT, Panel::tone, ByteBufCodecs.BOOL, Panel::love, Panel::new);

        @Override
        public Type<Panel> type() {
            return TYPE;
        }
    }

    /** What there is between the player and somebody, for the window of a talk. @param friend 0 to 100; love: the same, or -1 if it is not spoken of */
    public record Hearts(int who, int friend, int love, Component stage, Component next) implements CustomPacketPayload {
        public static final Type<Hearts> TYPE = named("hearts");
        static final StreamCodec<RegistryFriendlyByteBuf, Hearts> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Hearts::who, ByteBufCodecs.VAR_INT, Hearts::friend, ByteBufCodecs.VAR_INT, Hearts::love, ComponentSerialization.STREAM_CODEC, Hearts::stage, ComponentSerialization.STREAM_CODEC, Hearts::next, Hearts::new);

        @Override
        public Type<Hearts> type() {
            return TYPE;
        }
    }

    public static Consumer<Posed> onPosed = _ -> {
    };
    public static Consumer<Begin> onBegin = _ -> {
    };
    public static Consumer<Line> onLine = _ -> {
    };
    public static Runnable onOver = () -> {
    };
    public static Consumer<Moment> onMoment = _ -> {
    };
    public static Consumer<Steps> onSteps = _ -> {
    };
    public static Consumer<Panel> onPanel = _ -> {
    };
    public static Consumer<Hearts> onHearts = _ -> {
    };

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("dates1");
        r.playToClient(Posed.TYPE, Posed.CODEC, (p, _) -> onPosed.accept(p));
        r.playToClient(Begin.TYPE, Begin.CODEC, (p, _) -> onBegin.accept(p));
        r.playToClient(Line.TYPE, Line.CODEC, (p, _) -> onLine.accept(p));
        r.playToClient(Over.TYPE, Over.CODEC, (_, _) -> onOver.run());
        r.playToClient(Moment.TYPE, Moment.CODEC, (p, _) -> onMoment.accept(p));
        r.playToClient(Steps.TYPE, Steps.CODEC, (p, _) -> onSteps.accept(p));
        r.playToClient(Panel.TYPE, Panel.CODEC, (p, _) -> onPanel.accept(p));
        r.playToClient(Hearts.TYPE, Hearts.CODEC, (p, _) -> onHearts.accept(p));
        r.playToServer(Choose.TYPE, Choose.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) Dates.choose(player, p.scene, p.answer);
        });
        r.playToServer(Stepped.TYPE, Stepped.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) Dates.stepped(player, p.scene, p.grade);
        });
    }

    static void send(ServerPlayer player, CustomPacketPayload what) {
        if (!player.hasDisconnected()) PacketDistributor.sendToPlayer(player, what);
    }

    /** The body of a player does something, for everybody who sees it. */
    static void pose(ServerPlayer player, Act act, int ticks, float lift, float yaw, ItemStack hold) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new Posed(player.getId(), act.ordinal(), ticks, lift, yaw, hold));
    }

    static void pose(ServerPlayer player, Act act, int ticks) {
        pose(player, act, ticks, 0, Float.NaN, ItemStack.EMPTY);
    }

    static void still(ServerPlayer player) {
        pose(player, Act.IDLE, 0);
    }
}
