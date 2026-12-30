package dragonrealms.crime;

import dragonrealms.DragonRealms;
import dragonrealms.build.Atlas;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@EventBusSubscriber(modid = DragonRealms.ID)
public final class Payloads {
    /** filled in by the client */
    public static Consumer<Status> onStatus = _ -> {
    };
    public static Consumer<Halt> onHalt = _ -> {
    };

    public static Consumer<Journal> onJournal = _ -> {
    };
    public static Consumer<Plan> onPlan = _ -> {
    };
    public static Consumer<Progress> onProgress = _ -> {
    };
    public static Consumer<Mark> onMark = _ -> {
    };
    public static Consumer<Chance> onChance = _ -> {
    };
    /** a silent blow has been struck: for whoever draws how */
    public static Consumer<Stabbed> onStab = _ -> {
    };

    private Payloads() {
    }

    /**
     * How a player stands with the place they are in.
     *
     * @param name      empty if there is no place
     * @param eyes      how many see the player
     * @param left      ticks until somebody tells, out of given
     * @param wanted    ticks that they still look for the player
     * @param leave     hours of leave left
     * @param witnesses entities to be silenced
     * @param building  what the player is in, as in {@link dragonrealms.build.Zone}
     * @param access    whether they may, as in {@link dragonrealms.build.Access}
     * @param days      until they forgive, if nothing more happens; 0 if there is nothing to forgive
     * @param pass      hours left of being suffered in the streets
     */
    public record Status(String name, int kind, int faith, int race, int eyes, int left, int given, int bounty, int regard, int wanted, boolean stranger, int leave, List<Integer> witnesses, String building, int access, int days, int pass) implements CustomPacketPayload {
        public static final Status NOWHERE = new Status("", 0, 0, 0, 0, 0, 0, 0, 0, 0, false, 0, List.of(), "", 0, 0, 0);
        public static final Type<Status> TYPE = new Type<>(DragonRealms.id("status"));
        static final StreamCodec<ByteBuf, Status> CODEC = new StreamCodec<>() {
            @Override
            public Status decode(ByteBuf in) {
                return new Status(ByteBufCodecs.stringUtf8(128).decode(in), in.readByte(), in.readByte(), in.readByte(), in.readShort(), in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readBoolean(), in.readInt(),
                        ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(256)).decode(in), ByteBufCodecs.stringUtf8(64).decode(in), in.readByte(), in.readByte(), in.readShort());
            }

            @Override
            public void encode(ByteBuf out, Status s) {
                ByteBufCodecs.stringUtf8(128).encode(out, s.name);
                out.writeByte(s.kind).writeByte(s.faith).writeByte(s.race).writeShort(s.eyes).writeInt(s.left).writeInt(s.given).writeInt(s.bounty).writeInt(s.regard).writeInt(s.wanted).writeBoolean(s.stranger).writeInt(s.leave);
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(256)).encode(out, s.witnesses.size() > 256 ? s.witnesses.subList(0, 256) : s.witnesses);
                ByteBufCodecs.stringUtf8(64).encode(out, s.building);
                out.writeByte(s.access).writeByte(s.days).writeShort(s.pass);
            }
        };

        @Override
        public Type<Status> type() {
            return TYPE;
        }
    }

    /** A guard has caught somebody with a price on their head. */
    public record Halt(String name, int bounty, int runes, boolean affords) implements CustomPacketPayload {
        public static final Type<Halt> TYPE = new Type<>(DragonRealms.id("halt"));
        static final StreamCodec<ByteBuf, Halt> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(128), Halt::name, ByteBufCodecs.VAR_INT, Halt::bounty, ByteBufCodecs.VAR_INT, Halt::runes, ByteBufCodecs.BOOL, Halt::affords, Halt::new);

        @Override
        public Type<Halt> type() {
            return TYPE;
        }
    }

    public record Answer(int choice) implements CustomPacketPayload {
        public static final int PAY = 0, JAIL = 1, RESIST = 2, WORK = 3, AGAIN = 4;
        public static final Type<Answer> TYPE = new Type<>(DragonRealms.id("answer"));
        static final StreamCodec<ByteBuf, Answer> CODEC = ByteBufCodecs.VAR_INT.map(Answer::new, Answer::choice);

        @Override
        public Type<Answer> type() {
            return TYPE;
        }
    }

    /** The sheet of the hero is open and wants to know how they are thought of. */
    public record Ask() implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(DragonRealms.id("ask_journal"));
        static final StreamCodec<ByteBuf, Ask> CODEC = StreamCodec.unit(new Ask());

        @Override
        public Type<Ask> type() {
            return TYPE;
        }
    }

    /** A place in the journal of a player. */
    public record Note(String name, int kind, int faith, int regard, int bounty, int days, int x, int z) {
        static final StreamCodec<ByteBuf, Note> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(128), Note::name, ByteBufCodecs.VAR_INT, Note::kind, ByteBufCodecs.VAR_INT, Note::faith, ByteBufCodecs.VAR_INT, Note::regard,
                ByteBufCodecs.VAR_INT, Note::bounty, ByteBufCodecs.VAR_INT, Note::days, ByteBufCodecs.VAR_INT, Note::x, ByteBufCodecs.VAR_INT, Note::z, Note::new);
    }

    public record Journal(List<Note> places) implements CustomPacketPayload {
        public static final Type<Journal> TYPE = new Type<>(DragonRealms.id("journal"));
        static final StreamCodec<ByteBuf, Journal> CODEC = Note.CODEC.apply(ByteBufCodecs.list(64)).map(Journal::new, Journal::places);

        @Override
        public Type<Journal> type() {
            return TYPE;
        }
    }

    /**
     * The map of a place and what hangs on its board.
     *
     * @param board  whether the player stands at one: only there errands are taken and paid
     * @param leave  hours of leave left, or -1 if none is needed
     * @param days   until they forgive, or 0
     * @param atlas  empty while it is being drawn
     */
    public record Plan(boolean board, String name, int kind, int faith, int race, BlockPos centre, int regard, int bounty, int leave, int days, Optional<Atlas> atlas, List<Errand> offers) implements CustomPacketPayload {
        public static final Type<Plan> TYPE = new Type<>(DragonRealms.id("plan"));
        static final StreamCodec<ByteBuf, Plan> CODEC = StreamCodec.of((out, p) -> {
            out.writeBoolean(p.board);
            ByteBufCodecs.stringUtf8(128).encode(out, p.name);
            out.writeByte(p.kind).writeByte(p.faith).writeByte(p.race);
            BlockPos.STREAM_CODEC.encode(out, p.centre);
            out.writeInt(p.regard).writeInt(p.bounty).writeInt(p.leave).writeByte(p.days);
            ByteBufCodecs.optional(Atlas.STREAM_CODEC).encode(out, p.atlas);
            Errand.STREAM_CODEC.apply(ByteBufCodecs.list(16)).encode(out, p.offers);
        }, in -> new Plan(in.readBoolean(), ByteBufCodecs.stringUtf8(128).decode(in), in.readByte(), in.readByte(), in.readByte(), BlockPos.STREAM_CODEC.decode(in), in.readInt(), in.readInt(), in.readInt(), in.readByte(),
                ByteBufCodecs.optional(Atlas.STREAM_CODEC).decode(in), Errand.STREAM_CODEC.apply(ByteBufCodecs.list(16)).decode(in)));

        @Override
        public Type<Plan> type() {
            return TYPE;
        }
    }

    /** Wants the map of where they are, or an errand of the board before them if the number is not zero. */
    public record Read(long errand) implements CustomPacketPayload {
        public static final Type<Read> TYPE = new Type<>(DragonRealms.id("read_board"));
        static final StreamCodec<ByteBuf, Read> CODEC = ByteBufCodecs.LONG.map(Read::new, Read::errand);

        @Override
        public Type<Read> type() {
            return TYPE;
        }
    }

    /** One more of what an errand asks for. */
    public record Progress(Errand errand) implements CustomPacketPayload {
        public static final Type<Progress> TYPE = new Type<>(DragonRealms.id("progress"));
        static final StreamCodec<ByteBuf, Progress> CODEC = Errand.STREAM_CODEC.map(Progress::new, Progress::errand);

        @Override
        public Type<Progress> type() {
            return TYPE;
        }
    }

    /** What a silent blow would take now from the one before the player, in percent; 0 if it would be no silent blow. */
    public record Chance(int who, int percent) implements CustomPacketPayload {
        public static final Chance NONE = new Chance(0, 0);
        public static final Type<Chance> TYPE = new Type<>(DragonRealms.id("chance"));
        static final StreamCodec<ByteBuf, Chance> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Chance::who, ByteBufCodecs.VAR_INT, Chance::percent, Chance::new);

        @Override
        public Type<Chance> type() {
            return TYPE;
        }
    }

    /** Somebody to be kept an eye on for so many ticks: a thief who runs. */
    public record Mark(int who, int ticks) implements CustomPacketPayload {
        public static final Type<Mark> TYPE = new Type<>(DragonRealms.id("mark"));
        static final StreamCodec<ByteBuf, Mark> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Mark::who, ByteBufCodecs.VAR_INT, Mark::ticks, Mark::new);

        @Override
        public Type<Mark> type() {
            return TYPE;
        }
    }

    public record Stabbed(int by, int victim) implements CustomPacketPayload {
        public static final Type<Stabbed> TYPE = new Type<>(DragonRealms.id("stabbed"));
        static final StreamCodec<ByteBuf, Stabbed> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Stabbed::by, ByteBufCodecs.VAR_INT, Stabbed::victim, Stabbed::new);

        @Override
        public Type<Stabbed> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("law3");
        registrar.playToClient(Status.TYPE, Status.CODEC, (status, _) -> onStatus.accept(status));
        registrar.playToClient(Halt.TYPE, Halt.CODEC, (halt, _) -> onHalt.accept(halt));
        registrar.playToClient(Journal.TYPE, Journal.CODEC, (journal, _) -> onJournal.accept(journal));
        registrar.playToClient(Plan.TYPE, Plan.CODEC, (plan, _) -> onPlan.accept(plan));
        registrar.playToClient(Progress.TYPE, Progress.CODEC, (progress, _) -> onProgress.accept(progress));
        registrar.playToClient(Chance.TYPE, Chance.CODEC, (chance, _) -> onChance.accept(chance));
        registrar.playToClient(Mark.TYPE, Mark.CODEC, (mark, _) -> onMark.accept(mark));
        registrar.playToClient(Stabbed.TYPE, Stabbed.CODEC, (stab, _) -> onStab.accept(stab));
        registrar.playToServer(Read.TYPE, Read.CODEC, (read, context) -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            Boards.read(player, read.errand);
            if (read.errand == 0 && dragonrealms.realm.Realms.of(player.level()).at(player.position()) != null) dragonheroes.tale.Tales.did(player, "plan", 1);
        });
        registrar.playToServer(Ask.TYPE, Ask.CODEC, (_, context) -> {
            if (context.player() instanceof ServerPlayer player) Law.journal(player);
        });
        registrar.playToServer(Answer.TYPE, Answer.CODEC, (answer, context) -> {
            if (context.player() instanceof ServerPlayer player) Law.answer(player, answer.choice);
        });
    }
}
