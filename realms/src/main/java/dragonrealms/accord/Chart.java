package dragonrealms.accord;

import dragonrealms.DragonRealms;
import dragonrealms.accord.Fortunes.Fortune;
import dragonrealms.accord.Fortunes.Journey;
import dragonrealms.build.Crowns;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The places that a player knows or has heard of, how they are, and how they stand with each other. */
public record Chart(List<Spot> spots, List<Line> lines, List<Way> ways) implements CustomPacketPayload {
    /**
     * @param met    whether somebody has been there; or else it is only hearsay
     * @param stock  of the two things that it needs, 0 to 100
     * @param side   place in the list of the enemy against whom this player fights for it, or -1
     */
    public record Spot(String name, int kind, int race, int faith, int x, int y, int z, boolean met, boolean loved, int regard, int bounty, int makes, List<Integer> needs, List<Integer> stock, int wealth, int side) {
        static final StreamCodec<ByteBuf, Spot> CODEC = StreamCodec.of((buf, s) -> {
            ByteBufCodecs.stringUtf8(96).encode(buf, s.name);
            buf.writeByte(s.kind).writeByte(s.race).writeByte(s.faith).writeInt(s.x).writeInt(s.y).writeInt(s.z).writeBoolean(s.met).writeBoolean(s.loved).writeByte(s.regard).writeInt(s.bounty).writeByte(s.makes);
            for (int i = 0; i < 2; i++) buf.writeByte(s.needs.get(i)).writeByte(s.stock.get(i));
            buf.writeByte(s.wealth).writeByte(s.side);
        }, buf -> {
            String name = ByteBufCodecs.stringUtf8(96).decode(buf);
            int kind = buf.readByte(), race = buf.readByte(), faith = buf.readByte(), x = buf.readInt(), y = buf.readInt(), z = buf.readInt();
            boolean met = buf.readBoolean(), loved = buf.readBoolean();
            int regard = buf.readByte(), bounty = buf.readInt(), makes = buf.readByte(), n0 = buf.readByte(), s0 = buf.readByte(), n1 = buf.readByte(), s1 = buf.readByte();
            return new Spot(name, kind, race, faith, x, y, z, met, loved, regard, bounty, makes, List.of(n0, n1), List.of(s0, s1), buf.readByte(), buf.readByte());
        });
    }

    /** @param days ago */
    public record Told(int reason, int days, String who) {
        static final StreamCodec<ByteBuf, Told> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Told::reason, ByteBufCodecs.VAR_INT, Told::days, ByteBufCodecs.stringUtf8(32), Told::who, Told::new);
    }

    /** What there is between two of the list. @param left days until a war or a truce is over, and who is winning: more than 0 is the first one */
    public record Line(int a, int b, int value, int state, int left, int score, List<Told> told) {
        static final StreamCodec<ByteBuf, Line> CODEC = StreamCodec.of((buf, l) -> {
            buf.writeByte(l.a).writeByte(l.b).writeByte(l.value).writeByte(l.state).writeByte(l.left).writeByte(l.score);
            Told.CODEC.apply(ByteBufCodecs.list(8)).encode(buf, l.told);
        }, buf -> new Line(buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(), Told.CODEC.apply(ByteBufCodecs.list(8)).decode(buf)));
    }

    /** Somebody on the road. */
    public record Way(int from, int to, int purpose) {
        static final StreamCodec<ByteBuf, Way> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Way::from, ByteBufCodecs.VAR_INT, Way::to, ByteBufCodecs.VAR_INT, Way::purpose, Way::new);
    }

    public static final Type<Chart> TYPE = new Type<>(DragonRealms.id("chart"));
    static final StreamCodec<ByteBuf, Chart> CODEC = StreamCodec.composite(Spot.CODEC.apply(ByteBufCodecs.list(64)), Chart::spots, Line.CODEC.apply(ByteBufCodecs.list(512)), Chart::lines, Way.CODEC.apply(ByteBufCodecs.list(64)), Chart::ways, Chart::new);

    @Override
    public Type<Chart> type() {
        return TYPE;
    }

    /** Somebody wants to have a look at it. */
    public record Ask() implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(DragonRealms.id("chart_ask"));
        static final StreamCodec<ByteBuf, Ask> CODEC = StreamCodec.unit(new Ask());

        @Override
        public Type<Ask> type() {
            return TYPE;
        }
    }

    /** The same with what has come out since: only for whoever is still looking at it. */
    public record More(Chart chart) implements CustomPacketPayload {
        public static final Type<More> TYPE = new Type<>(DragonRealms.id("chart_more"));
        static final StreamCodec<ByteBuf, More> CODEC = Chart.CODEC.map(More::new, More::chart);

        @Override
        public Type<More> type() {
            return TYPE;
        }
    }

    /** Set by the client. */
    public static Consumer<Chart> onChart = _ -> {
    }, onMore = _ -> {
    };

    @EventBusSubscriber(modid = DragonRealms.ID)
    static final class Net {
        @SubscribeEvent
        static void register(RegisterPayloadHandlersEvent event) {
            var r = event.registrar("accord2");
            r.playToClient(TYPE, CODEC, (chart, _) -> onChart.accept(chart));
            r.playToClient(More.TYPE, More.CODEC, (more, _) -> onMore.accept(more.chart));
            r.playToServer(Ask.TYPE, Ask.CODEC, (_, context) -> {
                if (context.player() instanceof ServerPlayer player) {
                    dragonheroes.Chronicle.learn(player, "accords");
                    PacketDistributor.sendToPlayer(player, draw(player));
                    // what the signs speak of may still have to be worked out
                    ServerLevel world = player.level().getServer().overworld();
                    if (Realms.of(world).all().stream().anyMatch(place -> Crowns.closest(world, place.centre()) == null)) Crowns.after(world, () -> {
                        if (!player.hasDisconnected()) PacketDistributor.sendToPlayer(player, new Chart.More(draw(player)));
                    });
                }
            });
        }
    }

    /** What this player would draw: where they have been, and what is told there of the neighbours. */
    static Chart draw(ServerPlayer player) {
        // also for somebody who is in another world: that is where people live
        ServerLevel level = player.level().getServer().overworld();
        Fortunes all = Fortunes.of(level);
        Accords accords = Accords.of(level);
        Realms realms = Realms.of(level);
        for (Realm r : realms.all()) {
            all.meet(r, true);
            var crown = Crowns.closest(level, r.centre());
            if (crown != null) Fortunes.tell(level, Courts.signposts(crown, r));
        }
        List<Fortune> known = new ArrayList<>();
        for (Fortune f : all.places()) if (f.met && known.size() < 60) known.add(f);
        for (Fortune f : List.copyOf(known)) for (Fortune n : all.close(f)) if (!known.contains(n) && known.size() < 60) known.add(n);
        for (Realm r : all.heard()) if (known.size() < 64 && known.stream().noneMatch(k -> k.realm.centre().equals(r.centre()))) known.add(all.at(r.centre()) instanceof Fortune f ? f : new Fortune(r));
        List<Spot> spots = new ArrayList<>();
        int day = Heralds.day(level);
        for (Fortune f : known) {
            Realm r = f.realm;
            var standing = f.met ? realms.standing(r, player) : Realms.Standing.STRANGER;
            int side = -1;
            for (int i = 0; i < known.size() && side < 0; i++) {
                var war = accords.war(r, known.get(i).realm);
                Boolean mine = war == null ? null : war.sides.get(player.getUUID());
                if (mine != null && mine == Accords.first(r, known.get(i).realm)) side = i;
            }
            spots.add(new Spot(r.name(), r.kind().ordinal(), r.race().ordinal(), r.faith().ordinal(), r.centre().getX(), r.centre().getY(), r.centre().getZ(), f.met, f.loved, standing.regard(), standing.bounty(), f.makes.ordinal(),
                    List.of(f.needs[0].ordinal(), f.needs[1].ordinal()), List.of(f.stock[0], f.stock[1]), f.wealth, side));
        }
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < known.size(); i++) for (int j = i + 1; j < known.size(); j++) {
            Fortune a = known.get(i), b = known.get(j);
            if (!all.close(a).contains(b) && !all.close(b).contains(a) || !a.met && !b.met) continue;
            var war = accords.war(a.realm, b.realm);
            var state = accords.state(a.realm, b.realm);
            int left = war != null ? Math.clamp((long) war.until - day, 0, 99) : state == Accords.State.TRUCE ? Math.clamp(accords.truce(a.realm, b.realm) - day, 0, 99) : 0;
            lines.add(new Line(i, j, accords.between(a.realm, b.realm), state.ordinal(), left, war == null ? 0 : Accords.first(a.realm, b.realm) ? war.score : -war.score,
                    accords.causes(a.realm, b.realm).stream().map(c -> new Told(c.reason().ordinal(), Math.max(0, day - c.day()), c.reason().personal() ? c.who() : "")).toList()));
        }
        List<Way> ways = new ArrayList<>();
        for (Journey j : all.journeys) {
            int a = known.indexOf(all.at(j.from)), b = known.indexOf(all.at(j.to));
            if (a >= 0 && b >= 0) ways.add(new Way(a, b, j.purpose.ordinal()));
        }
        return new Chart(spots, lines, ways);
    }
}
