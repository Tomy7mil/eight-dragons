package dragonrealms.bond;

import dragonrealms.DragonRealms;
import dragonrealms.saga.Craft;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** What goes to and fro about expeditions, and about what has been brought from them. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class TripNet {
    /** the crafts that matter out there, in the order in which they are sent */
    static final Craft[] CRAFTS = {Craft.WOOD, Craft.MINING, Craft.LAND};

    private TripNet() {
    }

    /**
     * One of the band, as far as it matters for an expedition.
     *
     * @param skills  how good they are at each of {@link #CRAFTS}, and what their knacks add to it; tools: what they have for each {@link Harvest.Tool}
     * @param house   whether they have a home of their own to bring it to
     * @param why     why they cannot go now, or empty
     * @param what    what they are away for, or empty; much: how much of it; left: seconds until they are back
     */
    public record Hand(long soul, int level, List<Integer> skills, List<Float> knacks, List<Integer> tools, int armour, int food, boolean house, String why, String what, int much, int left) {
        static final StreamCodec<ByteBuf, Hand> CODEC = StreamCodec.of((b, h) -> {
            b.writeLong(h.soul);
            b.writeByte(h.level);
            for (int v : h.skills) b.writeByte(v);
            for (float v : h.knacks) b.writeFloat(v);
            for (int v : h.tools) b.writeByte(v);
            b.writeShort(h.armour);
            b.writeShort(Math.min(30000, h.food));
            b.writeBoolean(h.house);
            ByteBufCodecs.STRING_UTF8.encode(b, h.why);
            ByteBufCodecs.STRING_UTF8.encode(b, h.what);
            b.writeInt(h.much);
            b.writeInt(h.left);
        }, b -> {
            long soul = b.readLong();
            int level = b.readByte();
            List<Integer> skills = new ArrayList<>(), tools = new ArrayList<>();
            List<Float> knacks = new ArrayList<>();
            for (int i = 0; i < CRAFTS.length; i++) skills.add((int) b.readByte());
            for (int i = 0; i < CRAFTS.length; i++) knacks.add(b.readFloat());
            for (int i = 0; i < Harvest.Tool.values().length; i++) tools.add((int) b.readByte());
            return new Hand(soul, level, skills, knacks, tools, b.readShort(), b.readShort(), b.readBoolean(), ByteBufCodecs.STRING_UTF8.decode(b), ByteBufCodecs.STRING_UTF8.decode(b), b.readInt(), b.readInt());
        });

        /** The same as the server reckons with. */
        public Harvest.Worker worker(Harvest.Good good) {
            int i = java.util.Arrays.asList(CRAFTS).indexOf(good.craft());
            return new Harvest.Worker(this.soul, this.level, i < 0 ? 0 : this.skills.get(i), i < 0 ? 0 : this.knacks.get(i), this.tools.get(good.tool().ordinal()), this.armour);
        }
    }

    /** Opens the screen, or tells it what has changed. @param chosen who has been asked, or 0; shut: groups of which nobody knows anything yet; tired: how far the places nearby are picked clean */
    public record Offer(long chosen, List<Hand> hands, List<String> shut, Map<String, Float> tired) implements CustomPacketPayload {
        public static final Type<Offer> TYPE = new Type<>(DragonRealms.id("trip_offer"));
        static final StreamCodec<ByteBuf, Offer> CODEC = StreamCodec.composite(ByteBufCodecs.LONG, Offer::chosen, Hand.CODEC.apply(ByteBufCodecs.list(16)), Offer::hands, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(16)), Offer::shut,
                ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.FLOAT), m -> new HashMap<>(m.tired), Offer::new);

        @Override
        public Type<Offer> type() {
            return TYPE;
        }
    }

    /** The screen wants to be opened. */
    public record Open(long soul) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(DragonRealms.id("trip_open"));
        static final StreamCodec<ByteBuf, Open> CODEC = ByteBufCodecs.LONG.map(Open::new, Open::soul);

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    public record Go(String what, int much, List<Long> who, boolean home) implements CustomPacketPayload {
        public static final Type<Go> TYPE = new Type<>(DragonRealms.id("trip_go"));
        static final StreamCodec<ByteBuf, Go> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(128), Go::what, ByteBufCodecs.VAR_INT, Go::much, ByteBufCodecs.LONG.apply(ByteBufCodecs.list(16)), Go::who, ByteBufCodecs.BOOL, Go::home, Go::new);

        @Override
        public Type<Go> type() {
            return TYPE;
        }
    }

    /** What came of it. @param why empty if they are on their way */
    public record Went(String why, int minutes) implements CustomPacketPayload {
        public static final Type<Went> TYPE = new Type<>(DragonRealms.id("trip_went"));
        static final StreamCodec<ByteBuf, Went> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Went::why, ByteBufCodecs.VAR_INT, Went::minutes, Went::new);

        @Override
        public Type<Went> type() {
            return TYPE;
        }
    }

    /** Come back! @param soul one of them, or 0 for all */
    public record Recall(long soul) implements CustomPacketPayload {
        public static final Type<Recall> TYPE = new Type<>(DragonRealms.id("trip_recall"));
        static final StreamCodec<ByteBuf, Recall> CODEC = ByteBufCodecs.LONG.map(Recall::new, Recall::soul);

        @Override
        public Type<Recall> type() {
            return TYPE;
        }
    }

    /** What somebody carries for the player. @param all one of each thing, and how many there are; spare: whether some of it did not fit in the pack; house: whether there is a home to take it to */
    public record Haul(int who, List<ItemStack> all, List<Integer> counts, int spare, boolean house) implements CustomPacketPayload {
        public static final Type<Haul> TYPE = new Type<>(DragonRealms.id("trip_haul"));
        static final StreamCodec<RegistryFriendlyByteBuf, Haul> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Haul::who, ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(64)), Haul::all, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(64)), Haul::counts,
                ByteBufCodecs.VAR_INT, Haul::spare, ByteBufCodecs.BOOL, Haul::house, Haul::new);

        @Override
        public Type<Haul> type() {
            return TYPE;
        }
    }

    /** One button for all of it. @param home into the chests of their house instead of the hands of the player */
    public record Take(int who, boolean home) implements CustomPacketPayload {
        public static final Type<Take> TYPE = new Type<>(DragonRealms.id("trip_take"));
        static final StreamCodec<ByteBuf, Take> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Take::who, ByteBufCodecs.BOOL, Take::home, Take::new);

        @Override
        public Type<Take> type() {
            return TYPE;
        }
    }

    /** set by the client */
    public static Consumer<Offer> onOffer = _ -> {
    };
    public static Consumer<Went> onWent = _ -> {
    };
    public static Consumer<Haul> onHaul = _ -> {
    };

    static void haul(ServerPlayer player, Companion body) {
        Soul soul = body.bond();
        if (soul == null) return;
        Expeditions.check(soul);
        List<ItemStack> all = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        soul.brought.forEach((item, n) -> {
            if (all.size() >= 64) return;
            all.add(new ItemStack(item));
            counts.add(n);
        });
        PacketDistributor.sendToPlayer(player, new Haul(body.getId(), all, counts, soul.haul.stream().mapToInt(ItemStack::getCount).sum(), soul.house != null));
    }

    private static void take(ServerPlayer player, Take ask) {
        if (!(player.level().getEntity(ask.who) instanceof Companion body) || body.bond() == null || body.down() || !body.obeys(player) || body.distanceToSqr(player) > 100) return;
        if (ask.home) Expeditions.store(player.level().getServer(), body.bond());
        else Expeditions.take(player, body.bond());
        haul(player, body);
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("trips1");
        r.playToClient(Offer.TYPE, Offer.CODEC, (p, _) -> onOffer.accept(p));
        r.playToClient(Went.TYPE, Went.CODEC, (p, _) -> onWent.accept(p));
        r.playToClient(Haul.TYPE, Haul.CODEC, (p, _) -> onHaul.accept(p));
        r.playToServer(Open.TYPE, Open.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) Expeditions.open(player, p.soul);
        });
        r.playToServer(Go.TYPE, Go.CODEC, (p, c) -> {
            if (!(c.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) return;
            Expeditions.Answer answer = Expeditions.send(player, p.what, p.much, p.who, p.home);
            PacketDistributor.sendToPlayer(player, new Went(answer.why() == null ? "" : answer.why(), answer.minutes()));
            if (answer.why() != null) Expeditions.open(player, 0);
        });
        r.playToServer(Recall.TYPE, Recall.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player && Expeditions.recall(player, p.soul)) Expeditions.open(player, 0);
        });
        r.playToServer(Take.TYPE, Take.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) take(player, p);
        });
    }
}
