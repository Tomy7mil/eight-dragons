package dragonrealms.saga;

import dragonrealms.DragonRealms;
import dragonrealms.bond.Companion;
import dragonrealms.bond.Soul;
import dragonrealms.crime.Law;
import dragonrealms.people.Citizen;
import dragonrealms.people.Wares;
import dragonheroes.Chimes;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The sheet of somebody, and what a player may change in it. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class SagaNet {
    /** what a player asks for */
    public static final int LEARN = 0, FREE = 1, FORGET = 2, SHOW = 3;

    private SagaNet() {
    }

    /**
     * What one player is told about somebody.
     *
     * @param trust  how much the player knows of them, 0 to 3
     * @param yours  whether the player may choose for them, and whether they choose by themselves
     * @param crafts how good they are at each, -1 for what the player does not know
     * @param knacks ranks of each knack in their order, -1 for what the player does not know
     * @param body   health now and at most, blow, armour
     */
    public record Sheet(int who, int level, float progress, int points, int trust, boolean yours, boolean free, int forget, List<Integer> crafts, List<Integer> knacks, List<ItemStack> gear, List<Float> body, List<Component> story) implements CustomPacketPayload {
        public static final Type<Sheet> TYPE = new Type<>(DragonRealms.id("saga_sheet"));
        static final StreamCodec<RegistryFriendlyByteBuf, Sheet> CODEC = StreamCodec.of((b, s) -> {
            b.writeVarInt(s.who);
            b.writeVarInt(s.level);
            b.writeFloat(s.progress);
            b.writeVarInt(s.points);
            b.writeByte(s.trust);
            b.writeBoolean(s.yours);
            b.writeBoolean(s.free);
            b.writeVarInt(s.forget);
            for (int v : s.crafts) b.writeByte(v);
            for (int v : s.knacks) b.writeByte(v);
            for (ItemStack stack : s.gear) ItemStack.OPTIONAL_STREAM_CODEC.encode(b, stack);
            for (float v : s.body) b.writeFloat(v);
            b.writeVarInt(s.story.size());
            for (Component line : s.story) ComponentSerialization.STREAM_CODEC.encode(b, line);
        }, b -> {
            int who = b.readVarInt(), level = b.readVarInt();
            float progress = b.readFloat();
            int points = b.readVarInt(), trust = b.readByte();
            boolean yours = b.readBoolean(), free = b.readBoolean();
            int forget = b.readVarInt();
            List<Integer> crafts = new ArrayList<>(), knacks = new ArrayList<>();
            for (int i = 0; i < Craft.values().length; i++) crafts.add((int) b.readByte());
            for (int i = 0; i < Knack.values().length; i++) knacks.add((int) b.readByte());
            List<ItemStack> gear = new ArrayList<>();
            for (int i = 0; i < Saga.GEAR; i++) gear.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(b));
            List<Float> body = new ArrayList<>();
            for (int i = 0; i < 4; i++) body.add(b.readFloat());
            List<Component> story = new ArrayList<>();
            for (int i = b.readVarInt(); i > 0; i--) story.add(ComponentSerialization.STREAM_CODEC.decode(b));
            return new Sheet(who, level, progress, points, trust, yours, free, forget, crafts, knacks, gear, body, story);
        });

        @Override
        public Type<Sheet> type() {
            return TYPE;
        }

        public int rank(Knack k) {
            return this.knacks.get(k.ordinal());
        }

        public int spent(Craft c) {
            int n = 0;
            for (Knack k : Knack.values()) if (k.craft == c) n += Math.max(0, this.rank(k));
            return n;
        }

        /** The same rule as {@link Saga#open}. */
        public boolean open(Knack k) {
            if (this.rank(k) >= k.ranks || k.crown() && this.spent(k.craft) < Knack.DEEP) return false;
            if (k.needs.isEmpty()) return true;
            for (Knack need : k.needs) if (this.rank(need) > 0) return true;
            return false;
        }
    }

    /** Somebody of the band has just done one of the things that they can do. */
    public record Used(int who, String what) implements CustomPacketPayload {
        public static final Type<Used> TYPE = new Type<>(DragonRealms.id("saga_used"));
        static final StreamCodec<ByteBuf, Used> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Used::who, ByteBufCodecs.STRING_UTF8, Used::what, Used::new);

        @Override
        public Type<Used> type() {
            return TYPE;
        }
    }

    public static Consumer<Used> onUsed = _ -> {
    };

    /**
     * One thing that they can do, or will be able to do.
     *
     * @param id   what it is: see {@link Saga#on}
     * @param rank how good they are at it; most: how good one can be; 0 for what they do not have yet
     * @param rest seconds from one time to the next, 0 for what they do whenever it fits; left: until it can be done again
     * @param on   whether they may
     * @param from the level at which it comes, or gets better, or 0
     */
    public record Skill(String id, int rank, int most, int rest, int left, boolean on, int from) {
        static final StreamCodec<ByteBuf, Skill> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Skill::id, ByteBufCodecs.VAR_INT, Skill::rank, ByteBufCodecs.VAR_INT, Skill::most, ByteBufCodecs.VAR_INT, Skill::rest, ByteBufCodecs.VAR_INT, Skill::left, ByteBufCodecs.BOOL, Skill::on, ByteBufCodecs.VAR_INT, Skill::from, Skill::new);
    }

    /**
     * All that somebody of the band can do, for the page of their window.
     *
     * @param way  number of the craft that they go for, -1 for whatever suits them, -2 if the player chooses by hand
     * @param next number of the knack that comes next, or -1; points: how many are still to be spent
     */
    public record Skills(int who, int level, float progress, int points, int way, int next, int forget, List<Skill> all) implements CustomPacketPayload {
        public static final Type<Skills> TYPE = new Type<>(DragonRealms.id("saga_skills"));
        static final StreamCodec<ByteBuf, Skills> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Skills::who, ByteBufCodecs.VAR_INT, Skills::level, ByteBufCodecs.FLOAT, Skills::progress, ByteBufCodecs.VAR_INT, Skills::points, ByteBufCodecs.INT, Skills::way, ByteBufCodecs.INT, Skills::next,
                ByteBufCodecs.VAR_INT, Skills::forget, Skill.CODEC.apply(ByteBufCodecs.list(128)), Skills::all, Skills::new);

        @Override
        public Type<Skills> type() {
            return TYPE;
        }
    }

    public static Consumer<Skills> onSkills = _ -> {
    };

    /** Looks at the page, or changes something in it. @param what empty only to look; "way:<craft>", "way:" for whatever suits them, "hand" to choose by hand, "forget", or the name of one of the things that they can do, to switch it */
    public record Set(int who, String what) implements CustomPacketPayload {
        public static final Type<Set> TYPE = new Type<>(DragonRealms.id("saga_set"));
        static final StreamCodec<ByteBuf, Set> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Set::who, ByteBufCodecs.stringUtf8(64), Set::what, Set::new);

        @Override
        public Type<Set> type() {
            return TYPE;
        }
    }

    private static void set(ServerPlayer player, Set ask) {
        if (!(player.level().getEntity(ask.who) instanceof Companion mate) || mate.bond() == null || !mate.obeys(player) || mate.distanceToSqr(player) > 20 * 20) return;
        Soul soul = mate.bond();
        Sagas all = Sagas.of(player.level().getServer());
        Saga s = mate.saga();
        String what = ask.what;
        if (what.startsWith("way:")) {
            String craft = what.substring(4);
            all.way(soul.id, soul.guise, craft.isEmpty() ? null : Craft.byId(craft));
        } else if (what.equals("hand")) {
            if (s.free()) all.free(soul.id, soul.guise, false);
        } else if (what.equals("forget")) {
            if (!Law.affords(player, forget(s)) || !Wares.pay(player, forget(s))) return;
            all.unlearn(soul.id, soul.guise);
            Chimes.tell(player, Chimes.PAGE);
        } else if (!what.isEmpty() && mate.skills().stream().anyMatch(k -> k.id().equals(what))) all.allow(soul.id, soul.guise, what, !s.on(what));
        if (!what.isEmpty()) mate.strengthen();
        skills(player, mate);
    }

    /** Sends the page. */
    public static void skills(ServerPlayer player, Companion mate) {
        Saga s = mate.saga();
        Knack next = s.free() ? s.next() : null;
        PacketDistributor.sendToPlayer(player, new Skills(mate.getId(), s.level(), s.progress(), s.points(), !s.free() ? -2 : s.way() == null ? -1 : s.way().ordinal(), next == null ? -1 : next.ordinal(), forget(s), mate.skills()));
    }

    public record Ask(int who, int what, int knack) implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(DragonRealms.id("saga_ask"));
        static final StreamCodec<ByteBuf, Ask> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Ask::who, ByteBufCodecs.VAR_INT, Ask::what, ByteBufCodecs.VAR_INT, Ask::knack, Ask::new);

        @Override
        public Type<Ask> type() {
            return TYPE;
        }
    }

    /** set by the client */
    public static Consumer<Sheet> onSheet = _ -> {
    };

    static void show(ServerPlayer player, Citizen who) {
        Saga s = who.saga();
        int trust = Mentor.trust(player, who);
        Soul soul = who.bond();
        boolean yours = who instanceof Companion mate && mate.obeys(player);
        List<Integer> crafts = new ArrayList<>(), knacks = new ArrayList<>();
        for (Craft c : Craft.values()) crafts.add(trust >= 1 || c == s.calling() ? s.skill(c) : -1);
        // of a friend one knows what they can do; feats can be seen by everybody who knows them
        for (Knack k : Knack.values()) knacks.add(trust >= 2 || trust == 1 && k.feat() ? s.rank(k) : -1);
        List<ItemStack> gear = new ArrayList<>();
        for (int i = 0; i < Saga.GEAR; i++) gear.add(soul != null ? soul.gear.getItem(i).copy() : trust >= 1 || i == Soul.WEAPON ? s.gear(i).copy() : ItemStack.EMPTY);
        PacketDistributor.sendToPlayer(player, new Sheet(who.getId(), s.level(), s.progress(), trust >= 2 ? s.points() : 0, trust, yours, s.free(), forget(s), crafts, knacks, gear,
                List.of(who.getHealth(), who.getMaxHealth(), (float) blow(who), (float) who.getAttributeValue(Attributes.ARMOR)), Mentor.story(player, who, trust, soul)));
    }

    /** What a blow with their weapon would do, also if it is not in the hand now. */
    private static double blow(Citizen who) {
        return who instanceof Companion ? who.getAttributeValue(Attributes.ATTACK_DAMAGE) : dragonrealms.people.Folks.blow(who);
    }

    /** Emeralds for choosing everything again. */
    static int forget(Saga s) {
        return 4 + s.level() / 3;
    }

    private static void answer(ServerPlayer player, Ask ask) {
        if (!(player.level().getEntity(ask.who) instanceof Citizen who) || !who.isAlive() || who.distanceToSqr(player) > 20 * 20 || who.guise().age().child()) return;
        if (ask.what != SHOW) {
            if (!(who instanceof Companion mate) || !mate.obeys(player) || mate.bond() == null) return;
            Soul soul = mate.bond();
            Sagas all = Sagas.of(player.level().getServer());
            Saga s = who.saga();
            switch (ask.what) {
                case LEARN -> {
                    if (ask.knack < 0 || ask.knack >= Knack.values().length || !all.learn(soul.id, soul.guise, Knack.values()[ask.knack])) return;
                    Chimes.tell(player, Knack.values()[ask.knack].crown() ? Chimes.MASTER : Chimes.LEARN);
                }
                case FREE -> all.free(soul.id, soul.guise, !s.free());
                case FORGET -> {
                    if (!Law.affords(player, forget(s)) || !Wares.pay(player, forget(s))) return;
                    all.unlearn(soul.id, soul.guise);
                    Chimes.tell(player, Chimes.PAGE);
                }
                default -> {
                    return;
                }
            }
            mate.strengthen();
        }
        show(player, who);
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("saga2");
        r.playToClient(Sheet.TYPE, Sheet.CODEC, (p, _) -> onSheet.accept(p));
        r.playToClient(Used.TYPE, Used.CODEC, (p, _) -> onUsed.accept(p));
        r.playToClient(Skills.TYPE, Skills.CODEC, (p, _) -> onSkills.accept(p));
        r.playToServer(Set.TYPE, Set.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) set(player, p);
        });
        r.playToServer(Ask.TYPE, Ask.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) answer(player, p);
        });
    }
}
