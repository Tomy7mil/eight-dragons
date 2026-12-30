package dragonrealms.map;

import dragonrealms.DragonRealms;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jspecify.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/** What goes to and fro for the map of the world. Whoever looks at it asks once a second; only what is new is sent. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class MapNet {
    private static final StreamCodec<ByteBuf, String> WORLD = ByteBufCodecs.stringUtf8(128);
    /** sheets for one question, and how large one may be */
    static final int AT_ONCE = 12, LARGEST = 20000;

    /** @param edition of what the client has already, 0 for nothing @param pins the same of the marks */
    public record Look(String world, int edition, int pins) implements CustomPacketPayload {
        public static final Type<Look> TYPE = new Type<>(DragonRealms.id("map_look"));
        static final StreamCodec<ByteBuf, Look> CODEC = StreamCodec.composite(WORLD, Look::world, ByteBufCodecs.VAR_INT, Look::edition, ByteBufCodecs.VAR_INT, Look::pins, Look::new);

        @Override
        public Type<Look> type() {
            return TYPE;
        }
    }

    /** Somebody who lies there. */
    public record Stone(BlockPos at, String name, boolean mine) {
        static final StreamCodec<ByteBuf, Stone> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Stone::at, ByteBufCodecs.stringUtf8(64), Stone::name, ByteBufCodecs.BOOL, Stone::mine, Stone::new);
    }

    private static final StreamCodec<ByteBuf, Survey.Sight> SIGHT = StreamCodec.composite(ByteBufCodecs.stringUtf8(128), Survey.Sight::what, BlockPos.STREAM_CODEC, Survey.Sight::at, Survey.Sight::new);
    private static final StreamCodec<ByteBuf, Survey.Gate> GATE = StreamCodec.composite(BlockPos.STREAM_CODEC, Survey.Gate::at, ByteBufCodecs.optional(BlockPos.STREAM_CODEC), Survey.Gate::to, ByteBufCodecs.stringUtf8(32), Survey.Gate::kind, Survey.Gate::new);

    /** @param editions of every part that is known: x and z of the part packed, and how often it has changed @param worlds of which there is a map */
    public record Overview(String world, int edition, int pins, List<Long> parts, List<Integer> editions, List<Survey.Sight> sights, List<Survey.Gate> gates, List<Pins.Pin> marks, List<Stone> stones, Optional<BlockPos> bed, List<String> worlds) implements CustomPacketPayload {
        public static final Type<Overview> TYPE = new Type<>(DragonRealms.id("map_overview"));
        static final StreamCodec<ByteBuf, Overview> CODEC = StreamCodec.of((buf, o) -> {
            WORLD.encode(buf, o.world);
            buf.writeInt(o.edition).writeInt(o.pins);
            ByteBufCodecs.LONG.apply(ByteBufCodecs.list()).encode(buf, o.parts);
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).encode(buf, o.editions);
            SIGHT.apply(ByteBufCodecs.list()).encode(buf, o.sights);
            GATE.apply(ByteBufCodecs.list()).encode(buf, o.gates);
            Pins.Pin.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, o.marks);
            Stone.CODEC.apply(ByteBufCodecs.list()).encode(buf, o.stones);
            ByteBufCodecs.optional(BlockPos.STREAM_CODEC).encode(buf, o.bed);
            WORLD.apply(ByteBufCodecs.list()).encode(buf, o.worlds);
        }, buf -> new Overview(WORLD.decode(buf), buf.readInt(), buf.readInt(), ByteBufCodecs.LONG.apply(ByteBufCodecs.list()).decode(buf), ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).decode(buf), SIGHT.apply(ByteBufCodecs.list()).decode(buf),
                GATE.apply(ByteBufCodecs.list()).decode(buf), Pins.Pin.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf), Stone.CODEC.apply(ByteBufCodecs.list()).decode(buf), ByteBufCodecs.optional(BlockPos.STREAM_CODEC).decode(buf), WORLD.apply(ByteBufCodecs.list()).decode(buf)));

        @Override
        public Type<Overview> type() {
            return TYPE;
        }
    }

    public record Want(String world, List<Long> parts) implements CustomPacketPayload {
        public static final Type<Want> TYPE = new Type<>(DragonRealms.id("map_want"));
        static final StreamCodec<ByteBuf, Want> CODEC = StreamCodec.composite(WORLD, Want::world, ByteBufCodecs.LONG.apply(ByteBufCodecs.list(AT_ONCE)), Want::parts, Want::new);

        @Override
        public Type<Want> type() {
            return TYPE;
        }
    }

    /** One sheet, pressed: the land and what has been seen of it. */
    public record Part(String world, long part, int edition, byte[] pressed) implements CustomPacketPayload {
        public static final Type<Part> TYPE = new Type<>(DragonRealms.id("map_part"));
        static final StreamCodec<ByteBuf, Part> CODEC = StreamCodec.composite(WORLD, Part::world, ByteBufCodecs.LONG, Part::part, ByteBufCodecs.VAR_INT, Part::edition, ByteBufCodecs.byteArray(LARGEST), Part::pressed, Part::new);

        @Override
        public Type<Part> type() {
            return TYPE;
        }

        /** @return the land and the bits of what has been seen, or null if it is damaged */
        public byte @Nullable [] land() {
            byte[] out = new byte[Surveyor.CELLS * Surveyor.CELLS * 2 + 128];
            Inflater inflater = new Inflater();
            try {
                inflater.setInput(this.pressed);
                int n = 0;
                while (n < out.length) {
                    int more = inflater.inflate(out, n, out.length - n);
                    if (more <= 0) return null;
                    n += more;
                }
                return out;
            } catch (DataFormatException e) {
                return null;
            } finally {
                inflater.end();
            }
        }
    }

    /** Another player. */
    public record Mate(String name, String world, double x, double z, float turn) {
        static final StreamCodec<ByteBuf, Mate> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(48), Mate::name, WORLD, Mate::world, ByteBufCodecs.DOUBLE, Mate::x, ByteBufCodecs.DOUBLE, Mate::z, ByteBufCodecs.FLOAT, Mate::turn, Mate::new);
    }

    public record Folk(List<Mate> all) implements CustomPacketPayload {
        public static final Type<Folk> TYPE = new Type<>(DragonRealms.id("map_folk"));
        static final StreamCodec<ByteBuf, Folk> CODEC = Mate.CODEC.apply(ByteBufCodecs.list(64)).map(Folk::new, Folk::all);

        @Override
        public Type<Folk> type() {
            return TYPE;
        }
    }

    /** A mark is made or changed. */
    public record Put(Pins.Pin pin) implements CustomPacketPayload {
        public static final Type<Put> TYPE = new Type<>(DragonRealms.id("map_put"));
        static final StreamCodec<ByteBuf, Put> CODEC = Pins.Pin.STREAM_CODEC.map(Put::new, Put::pin);

        @Override
        public Type<Put> type() {
            return TYPE;
        }
    }

    public record Drop(int id) implements CustomPacketPayload {
        public static final Type<Drop> TYPE = new Type<>(DragonRealms.id("map_drop"));
        static final StreamCodec<ByteBuf, Drop> CODEC = ByteBufCodecs.VAR_INT.map(Drop::new, Drop::id);

        @Override
        public Type<Drop> type() {
            return TYPE;
        }
    }

    /** Set by the client. */
    public static Consumer<Overview> onOverview = _ -> {
    };
    public static Consumer<Part> onPart = _ -> {
    };
    public static Consumer<Folk> onFolk = _ -> {
    };

    private MapNet() {
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("map1");
        r.playToClient(Overview.TYPE, Overview.CODEC, (o, _) -> onOverview.accept(o));
        r.playToClient(Part.TYPE, Part.CODEC, (p, _) -> onPart.accept(p));
        r.playToClient(Folk.TYPE, Folk.CODEC, (f, _) -> onFolk.accept(f));
        r.playToServer(Look.TYPE, Look.CODEC, (look, context) -> {
            if (context.player() instanceof ServerPlayer player) look(player, look);
        });
        r.playToServer(Want.TYPE, Want.CODEC, (want, context) -> {
            if (context.player() instanceof ServerPlayer player) want(player, want);
        });
        r.playToServer(Put.TYPE, Put.CODEC, (put, context) -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            Pins.of(player.level().getServer()).put(player, put.pin);
            dragonheroes.Chronicle.learn(player, "worldmap");
            look(player, new Look(put.pin.world(), 0, 0));
        });
        r.playToServer(Drop.TYPE, Drop.CODEC, (drop, context) -> {
            if (context.player() instanceof ServerPlayer player) Pins.of(player.level().getServer()).drop(player, drop.id);
        });
    }

    @Nullable
    private static ServerLevel level(MinecraftServer server, String world) {
        Identifier id = Identifier.tryParse(world);
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    private static String name(ServerLevel level) {
        return level.dimension().identifier().toString();
    }

    private static void look(ServerPlayer player, Look look) {
        MinecraftServer server = player.level().getServer();
        ServerLevel level = level(server, look.world);
        if (level == null) return;
        PacketDistributor.sendToPlayer(player, new Folk(server.getPlayerList().getPlayers().stream().filter(p -> p != player && !p.isSpectator()).limit(64).map(p -> new Mate(p.getGameProfile().name(), name(p.level()), p.getX(), p.getZ(), p.getYRot())).toList()));
        Survey survey = Survey.of(level);
        Pins pins = Pins.of(server);
        if (survey.edition() == look.edition && pins.edition == look.pins) return;
        List<Long> parts = new ArrayList<>(survey.regions());
        List<Integer> editions = parts.stream().map(survey::edition).toList();
        var home = player.getRespawnConfig();
        Optional<BlockPos> bed = home == null || !home.respawnData().dimension().equals(level.dimension()) ? Optional.empty() : Optional.of(home.respawnData().pos());
        List<String> worlds = new ArrayList<>();
        for (ServerLevel l : server.getAllLevels()) if (l == level || l == player.level() || !Survey.of(l).blank()) worlds.add(name(l));
        PacketDistributor.sendToPlayer(player, new Overview(look.world, survey.edition(), pins.edition, parts, editions, List.copyOf(survey.sights()), List.copyOf(survey.gates()), pins.seenBy(player),
                dragonheroes.tomb.Tombs.stones(level).stream().map(s -> new Stone(s.pos(), s.name(), s.owner().equals(player.getUUID()))).toList(), bed, worlds));
    }

    private static void want(ServerPlayer player, Want want) {
        ServerLevel level = level(player.level().getServer(), want.world);
        if (level == null) return;
        Survey survey = Survey.of(level);
        for (long part : want.parts) {
            // nobody is told what nobody has seen
            if (survey.seen(part) == null) continue;
            survey.land(level, part, land -> {
                long[] seen = survey.seen(part);
                if (player.hasDisconnected() || seen == null) return;
                byte[] all = java.util.Arrays.copyOf(land, land.length + 128);
                for (int i = 0; i < 16; i++) for (int b = 0; b < 8; b++) all[land.length + i * 8 + b] = (byte) (seen[i] >>> b * 8);
                PacketDistributor.sendToPlayer(player, new Part(want.world, part, survey.edition(part), press(hide(all, seen, land.length))));
            });
        }
    }

    /** Takes out what has not been seen, or a curious client could look at it. */
    private static byte[] hide(byte[] all, long[] seen, int land) {
        int n = Surveyor.CELLS;
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
            boolean near = false;
            // one chunk more, for the lines of the coast
            for (int a = -1; a <= 1 && !near; a++) for (int b = -1; b <= 1 && !near; b++) {
                int x = Math.clamp((i >> 1) + a, 0, 31), z = Math.clamp((j >> 1) + b, 0, 31), bit = x * 32 + z;
                near = (seen[bit >> 6] >>> (bit & 63) & 1) != 0;
            }
            if (!near) all[i * n + j] = all[land / 2 + i * n + j] = 0;
        }
        return all;
    }

    private static byte[] press(byte[] all) {
        Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        try {
            deflater.setInput(all);
            deflater.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream(2048);
            byte[] some = new byte[4096];
            while (!deflater.finished()) out.write(some, 0, deflater.deflate(some));
            return out.toByteArray();
        } finally {
            deflater.end();
        }
    }
}
