package dragonrealms.people;

import dragonrealms.DragonRealms;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * What goes to and fro while speaking with somebody: with the people of a place, a companion, a child or another player.
 *
 * @param line what they say, if it is something new
 */
public record Window(int who, Optional<Component> line, Sheet sheet, Head head) implements CustomPacketPayload {
    /** How the options lie: rows, the few large ones of the first page, a board of pictures, or the answers to a question. */
    public static final int LIST = 0, CARDS = 1, GRID = 2, ASK = 3;
    /** What an option looks like: unkind, the one that is so now, one that opens a page, one of a board. */
    public static final int DARK = 1, ON = 2, DOOR = 4, BOARD = 8;

    public record Button(Identifier id, Component label, Optional<Component> hint, boolean open, int look, ItemStack icon) {
        static final StreamCodec<RegistryFriendlyByteBuf, Button> CODEC = StreamCodec.composite(Identifier.STREAM_CODEC, Button::id, ComponentSerialization.STREAM_CODEC, Button::label, ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), Button::hint, ByteBufCodecs.BOOL, Button::open,
                ByteBufCodecs.VAR_INT, Button::look, ItemStack.OPTIONAL_STREAM_CODEC, Button::icon, Button::new);
    }

    /** One of the groups. @param name of its picture and its word; waits: something in it wants an answer; why: there is nothing in it, and this is the reason */
    public record Tab(String topic, String name, boolean open, boolean waits, Optional<Component> why) {
        static final StreamCodec<RegistryFriendlyByteBuf, Tab> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Tab::topic, ByteBufCodecs.stringUtf8(32), Tab::name, ByteBufCodecs.BOOL, Tab::open, ByteBufCodecs.BOOL, Tab::waits, ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), Tab::why, Tab::new);
    }

    /** What lies under the words. @param back whether one can go a step back; tab: the group that is open, or -1 */
    public record Sheet(int layout, boolean back, int tab, List<Tab> tabs, List<Button> buttons) {
        static final StreamCodec<RegistryFriendlyByteBuf, Sheet> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Sheet::layout, ByteBufCodecs.BOOL, Sheet::back, ByteBufCodecs.INT, Sheet::tab, Tab.CODEC.apply(ByteBufCodecs.list(8)), Sheet::tabs, Button.CODEC.apply(ByteBufCodecs.list(64)), Sheet::buttons, Sheet::new);
    }

    /** Who it is. @param under trade, blood and level, beside the name; lines: how they feel and what the place thinks of the player; joy: of a child, 0 to 100, or -1; lessons: what a child has learnt */
    public record Head(Component under, List<Component> lines, int joy, List<Integer> lessons) {
        static final StreamCodec<RegistryFriendlyByteBuf, Head> CODEC = StreamCodec.composite(ComponentSerialization.STREAM_CODEC, Head::under, ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(4)), Head::lines, ByteBufCodecs.INT, Head::joy, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(16)), Head::lessons, Head::new);

        public Head(Component under, List<Component> lines) {
            this(under, lines, -1, List.of());
        }
    }

    /** One thing of a shop. @param price in emeralds; left: how many times more today */
    public record Ware(ItemStack stack, int price, int left) {
        static final StreamCodec<RegistryFriendlyByteBuf, Ware> CODEC = StreamCodec.composite(ItemStack.STREAM_CODEC, Ware::stack, ByteBufCodecs.VAR_INT, Ware::price, ByteBufCodecs.VAR_INT, Ware::left, Ware::new);
    }

    /**
     * Something that the player carries and could sell. All sums are thousandths of an emerald.
     *
     * @param have how many there are, most: how many of them they can pay for today
     * @param each for one, pile: for one stack of it, all: for as many as they can pay for
     * @param ask  whether it is worth a second thought
     * @param why  what is in the way, or nothing
     */
    public record Offer(ItemStack one, int have, int most, long each, long pile, long all, boolean ask, Component why) {
        static final StreamCodec<RegistryFriendlyByteBuf, Offer> CODEC = StreamCodec.composite(ItemStack.STREAM_CODEC, Offer::one, ByteBufCodecs.VAR_INT, Offer::have, ByteBufCodecs.VAR_INT, Offer::most, ByteBufCodecs.VAR_LONG, Offer::each, ByteBufCodecs.VAR_LONG, Offer::pile, ByteBufCodecs.VAR_LONG, Offer::all,
                ByteBufCodecs.BOOL, Offer::ask, ComponentSerialization.STREAM_CODEC, Offer::why, Offer::new);

        /** Whether they take such things, even if there is no money for it now. */
        public boolean wanted() {
            return this.each > 0;
        }
    }

    /** Something that they have bought from the player and would give back for that. */
    public record Past(ItemStack one, int count, long paid) {
        static final StreamCodec<RegistryFriendlyByteBuf, Past> CODEC = StreamCodec.composite(ItemStack.STREAM_CODEC, Past::one, ByteBufCodecs.VAR_INT, Past::count, ByteBufCodecs.VAR_LONG, Past::paid, Past::new);
    }

    public static final Type<Window> TYPE = new Type<>(DragonRealms.id("window"));
    static final StreamCodec<RegistryFriendlyByteBuf, Window> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Window::who, ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), Window::line, Sheet.CODEC, Window::sheet, Head.CODEC, Window::head, Window::new);

    @Override
    public Type<Window> type() {
        return TYPE;
    }

    /** The other side has left. */
    public record Shut(int who) implements CustomPacketPayload {
        public static final Type<Shut> TYPE = new Type<>(DragonRealms.id("window_shut"));
        static final StreamCodec<ByteBuf, Shut> CODEC = ByteBufCodecs.VAR_INT.map(Shut::new, Shut::who);

        @Override
        public Type<Shut> type() {
            return TYPE;
        }
    }

    public record Pick(int who, Identifier option) implements CustomPacketPayload {
        public static final Type<Pick> TYPE = new Type<>(DragonRealms.id("window_pick"));
        static final StreamCodec<ByteBuf, Pick> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Pick::who, Identifier.STREAM_CODEC, Pick::option, Pick::new);

        @Override
        public Type<Pick> type() {
            return TYPE;
        }
    }

    /** A counter as it is now. @param runes how many runes an emerald is worth; buys: whether they take anything from the player; purse: what they have left to spend today; change: what the player is still owed for small things */
    public record Shop(int who, List<Ware> wares, int runes, boolean buys, List<Offer> offers, List<Past> past, long purse, long change) implements CustomPacketPayload {
        public static final Type<Shop> TYPE = new Type<>(DragonRealms.id("shop"));
        static final StreamCodec<RegistryFriendlyByteBuf, Shop> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Shop::who, Ware.CODEC.apply(ByteBufCodecs.list(128)), Shop::wares, ByteBufCodecs.VAR_INT, Shop::runes, ByteBufCodecs.BOOL, Shop::buys, Offer.CODEC.apply(ByteBufCodecs.list(128)), Shop::offers,
                Past.CODEC.apply(ByteBufCodecs.list(32)), Shop::past, ByteBufCodecs.VAR_LONG, Shop::purse, ByteBufCodecs.VAR_LONG, Shop::change, Shop::new);

        @Override
        public Type<Shop> type() {
            return TYPE;
        }
    }

    /** @param ware place in the list; with the stack, so that a list that has changed meanwhile does no harm */
    public record Deal(int who, int ware, ItemStack stack, boolean runes) implements CustomPacketPayload {
        public static final Type<Deal> TYPE = new Type<>(DragonRealms.id("deal"));
        static final StreamCodec<RegistryFriendlyByteBuf, Deal> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Deal::who, ByteBufCodecs.VAR_INT, Deal::ware, ItemStack.STREAM_CODEC, Deal::stack, ByteBufCodecs.BOOL, Deal::runes, Deal::new);

        @Override
        public Type<Deal> type() {
            return TYPE;
        }
    }

    /** Something that the player carries goes over the counter. */
    public record Sell(int who, ItemStack one, int count) implements CustomPacketPayload {
        public static final Type<Sell> TYPE = new Type<>(DragonRealms.id("sell"));
        static final StreamCodec<RegistryFriendlyByteBuf, Sell> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Sell::who, ItemStack.STREAM_CODEC, Sell::one, ByteBufCodecs.VAR_INT, Sell::count, Sell::new);

        @Override
        public Type<Sell> type() {
            return TYPE;
        }
    }

    /** And back again, if it was a mistake. */
    public record Undo(int who, ItemStack one, int count) implements CustomPacketPayload {
        public static final Type<Undo> TYPE = new Type<>(DragonRealms.id("undo"));
        static final StreamCodec<RegistryFriendlyByteBuf, Undo> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Undo::who, ItemStack.STREAM_CODEC, Undo::one, ByteBufCodecs.VAR_INT, Undo::count, Undo::new);

        @Override
        public Type<Undo> type() {
            return TYPE;
        }
    }

    /** Set by the client: what it does with each of them. */
    public static final class Client {
        public static Consumer<Window> window = _ -> {
        };
        public static Consumer<Shut> shut = _ -> {
        };
        public static Consumer<Shop> shop = _ -> {
        };
        public static Consumer<Said> said = _ -> {
        };

        private Client() {
        }
    }

    @EventBusSubscriber(modid = DragonRealms.ID)
    static final class Net {
        /** Who stands at the counter. */
        private static void with(net.minecraft.world.entity.player.Player player, int id, java.util.function.BiConsumer<ServerPlayer, Citizen> what) {
            if (player instanceof ServerPlayer p && p.level().getEntity(id) instanceof Citizen who && who.shoppers.contains(p) && who.awake() && p.isAlive() && p.distanceToSqr(who) < 100) what.accept(p, who);
        }

        /** Somebody of the people or a child, or another player. */
        private static void speaks(net.minecraft.world.entity.player.Player player, int id, java.util.function.BiConsumer<Parley.Speaker, ServerPlayer> who, java.util.function.BiConsumer<ServerPlayer, ServerPlayer> friend) {
            if (!(player instanceof ServerPlayer p)) return;
            var entity = p.level().getEntity(id);
            if (entity instanceof Parley.Speaker s) who.accept(s, p);
            else if (entity instanceof ServerPlayer other) friend.accept(p, other);
        }

        @SubscribeEvent
        static void register(RegisterPayloadHandlersEvent event) {
            var r = event.registrar("1");
            r.playToClient(Window.TYPE, Window.CODEC, (p, _) -> Client.window.accept(p));
            r.playToClient(Shut.TYPE, Shut.CODEC, (p, _) -> Client.shut.accept(p));
            r.playToClient(Shop.TYPE, Shop.CODEC, (p, _) -> Client.shop.accept(p));
            r.playToClient(Said.TYPE, Said.CODEC, (p, _) -> Client.said.accept(p));
            r.playToServer(Pick.TYPE, Pick.CODEC, (p, c) -> speaks(c.player(), p.who, (who, player) -> who.picks(player, p.option), (player, other) -> dragonrealms.friends.Friends.picks(player, other, p.option)));
            r.playToServer(Deal.TYPE, Deal.CODEC, (p, c) -> with(c.player(), p.who, (player, who) -> Wares.deal(player, who, p.ware, p.stack, p.runes)));
            r.playToServer(Sell.TYPE, Sell.CODEC, (p, c) -> with(c.player(), p.who, (player, who) -> Till.sell(player, who, p.one, p.count)));
            r.playToServer(Undo.TYPE, Undo.CODEC, (p, c) -> with(c.player(), p.who, (player, who) -> Till.back(player, who, p.one, p.count)));
            // closing the window on either side is the same thing; the name of the packet differs so that both ways have their own
            r.playToServer(Bye.TYPE, Bye.CODEC, (p, c) -> speaks(c.player(), p.who, Parley.Speaker::leaves, (player, _) -> dragonrealms.friends.Friends.leaves(player)));
        }
    }

    public record Bye(int who) implements CustomPacketPayload {
        public static final Type<Bye> TYPE = new Type<>(DragonRealms.id("window_bye"));
        static final StreamCodec<ByteBuf, Bye> CODEC = ByteBufCodecs.VAR_INT.map(Bye::new, Bye::who);

        @Override
        public Type<Bye> type() {
            return TYPE;
        }
    }
}
