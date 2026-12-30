package dragonrealms.roam;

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
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.function.Consumer;

/** What the screen shows of what one does together with others, and what the player says to them. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class RoamNet {
    /** set by the client */
    public static Consumer<Panel> onPanel = _ -> {
    };
    public static Consumer<Near> onNear = _ -> {
    };
    public static Consumer<Question> onQuestion = _ -> {
    };

    private RoamNet() {
    }

    /** What the sentence on the panel is like. */
    public enum Tone {
        CALM, DO, DANGER, ASK, DONE;

        static final StreamCodec<ByteBuf, Tone> CODEC = ByteBufCodecs.BYTE.map(b -> values()[Math.clamp(b, 0, values().length - 1)], t -> (byte) t.ordinal());
    }

    /** The parts of an outing, in the order in which they come. */
    public enum Phase {
        ROAD, WORK, CAMP, SHARE, HOME, ARRIVE, HELP;

        static final StreamCodec<ByteBuf, Phase> CODEC = ByteBufCodecs.BYTE.map(b -> values()[Math.clamp(b, 0, values().length - 1)], t -> (byte) t.ordinal());

        public Component title() {
            return Component.translatable("roam.dragon_realms.phase." + this.name().toLowerCase(java.util.Locale.ROOT));
        }
    }

    /** Something in the world that one can lend a hand with. New ones only at the end. */
    public enum Sort {
        WOOD, ORE, HERB, PREY, SPOT, ENEMY, HURT, FIRE, BED, GUARD, LEADER, HEARD,
        /** the mouth of a gallery: the ore is in there */
        DOOR,
        /** what somebody points at who has good eyes */
        CHEST, DANGER,
        /** over the head of somebody who has been told to stay, or to come along */
        WAIT, FOLLOW;

        static final StreamCodec<ByteBuf, Sort> CODEC = ByteBufCodecs.BYTE.map(b -> values()[Math.clamp(b, 0, values().length - 1)], t -> (byte) t.ordinal());

        public String id() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /**
     * The panel. With no phases there is none.
     *
     * @param purpose what they are out for, by number; -1: they help somebody
     * @param got     of need, of all together; mine of quota: of the one who looks at it. 0 of 0: nothing to count
     * @param points  whether x and z are where to go
     */
    public record Panel(int purpose, Component title, List<Phase> phases, int now, Component state, int got, int need, int mine, int quota, Component what, Tone tone, boolean points, int x, int z) implements CustomPacketPayload {
        public static final Panel NOTHING = new Panel(0, Component.empty(), List.of(), 0, Component.empty(), 0, 0, 0, 0, Component.empty(), Tone.CALM, false, 0, 0);
        public static final Type<Panel> TYPE = new Type<>(DragonRealms.id("roam_panel"));
        static final StreamCodec<RegistryFriendlyByteBuf, Panel> CODEC = StreamCodec.of((b, p) -> {
            b.writeByte(p.purpose);
            ComponentSerialization.STREAM_CODEC.encode(b, p.title);
            b.writeByte(p.phases.size());
            for (Phase phase : p.phases) Phase.CODEC.encode(b, phase);
            b.writeByte(p.now);
            ComponentSerialization.STREAM_CODEC.encode(b, p.state);
            b.writeVarInt(p.got);
            b.writeVarInt(p.need);
            b.writeVarInt(p.mine);
            b.writeVarInt(p.quota);
            ComponentSerialization.STREAM_CODEC.encode(b, p.what);
            Tone.CODEC.encode(b, p.tone);
            b.writeBoolean(p.points);
            b.writeInt(p.x);
            b.writeInt(p.z);
        }, b -> {
            int purpose = b.readByte();
            Component title = ComponentSerialization.STREAM_CODEC.decode(b);
            Phase[] phases = new Phase[Math.clamp(b.readByte(), 0, 8)];
            for (int i = 0; i < phases.length; i++) phases[i] = Phase.CODEC.decode(b);
            return new Panel(purpose, title, List.of(phases), b.readByte(), ComponentSerialization.STREAM_CODEC.decode(b), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), ComponentSerialization.STREAM_CODEC.decode(b), Tone.CODEC.decode(b), b.readBoolean(), b.readInt(), b.readInt());
        });

        @Override
        public Type<Panel> type() {
            return TYPE;
        }
    }

    /** One of those who go along, and what they are at: see {@link dragonrealms.people.Busy}. */
    public record Who(int entity, int busy) {
        static final StreamCodec<ByteBuf, Who> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Who::entity, ByteBufCodecs.VAR_INT, Who::busy, Who::new);
    }

    /** @param entity the creature that it is about, or -1 for the block */
    public record Mark(Sort sort, int entity, BlockPos at) {
        static final StreamCodec<ByteBuf, Mark> CODEC = StreamCodec.composite(Sort.CODEC, Mark::sort, ByteBufCodecs.VAR_INT, Mark::entity, BlockPos.STREAM_CODEC, Mark::at, Mark::new);
    }

    /** What is to be seen in the world. */
    public record Near(List<Who> folk, List<Mark> marks) implements CustomPacketPayload {
        public static final Near NOTHING = new Near(List.of(), List.of());
        public static final Type<Near> TYPE = new Type<>(DragonRealms.id("roam_near"));
        static final StreamCodec<ByteBuf, Near> CODEC = StreamCodec.composite(Who.CODEC.apply(ByteBufCodecs.list(24)), Near::folk, Mark.CODEC.apply(ByteBufCodecs.list(48)), Near::marks, Near::new);

        @Override
        public Type<Near> type() {
            return TYPE;
        }
    }

    public record Option(Component label, Component hint, boolean open) {
        static final StreamCodec<RegistryFriendlyByteBuf, Option> CODEC = StreamCodec.composite(ComponentSerialization.STREAM_CODEC, Option::label, ComponentSerialization.STREAM_CODEC, Option::hint, ByteBufCodecs.BOOL, Option::open, Option::new);
    }

    /** They want to know something, or it is over and somebody says how it went. @param who the one who asks, or -1; ticks: how long they wait; without options there is nothing to answer, and without lines nothing to read */
    public record Question(int id, int who, Component title, List<Component> lines, List<Option> options, int ticks) implements CustomPacketPayload {
        public static final Question NOTHING = new Question(0, -1, Component.empty(), List.of(), List.of(), 0);
        public static final Type<Question> TYPE = new Type<>(DragonRealms.id("roam_question"));
        static final StreamCodec<RegistryFriendlyByteBuf, Question> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Question::id, ByteBufCodecs.VAR_INT, Question::who, ComponentSerialization.STREAM_CODEC, Question::title, ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(12)), Question::lines,
                Option.CODEC.apply(ByteBufCodecs.list(8)), Question::options, ByteBufCodecs.VAR_INT, Question::ticks, Question::new);

        @Override
        public Type<Question> type() {
            return TYPE;
        }
    }

    /** What a player can say to them at any time. New ones only at the end. */
    public enum Word {
        /** what do we do now? */
        NOW,
        /** wait here, or on we go */
        WAIT,
        /** at them! */
        HELP,
        /** what I have got is for all */
        GIVE,
        LEAVE;

        public Component title() {
            return Component.translatable("roam.dragon_realms.word." + this.name().toLowerCase(java.util.Locale.ROOT));
        }

        public Component hint() {
            return Component.translatable("roam.dragon_realms.word." + this.name().toLowerCase(java.util.Locale.ROOT) + ".hint");
        }
    }

    /** @param question the question that is answered, or 0 for one of the {@link Word words}; what: which one; entity: who or what the player looks at, or -1 */
    public record Say(int question, int what, int entity) implements CustomPacketPayload {
        public static final Type<Say> TYPE = new Type<>(DragonRealms.id("roam_say"));
        static final StreamCodec<ByteBuf, Say> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Say::question, ByteBufCodecs.VAR_INT, Say::what, ByteBufCodecs.VAR_INT, Say::entity, Say::new);

        @Override
        public Type<Say> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("2");
        r.playToClient(Panel.TYPE, Panel.CODEC, (p, _) -> onPanel.accept(p));
        r.playToClient(Near.TYPE, Near.CODEC, (p, _) -> onNear.accept(p));
        r.playToClient(Question.TYPE, Question.CODEC, (p, _) -> onQuestion.accept(p));
        r.playToServer(Say.TYPE, Say.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) Fellows.say(player, p);
        });
    }
}
