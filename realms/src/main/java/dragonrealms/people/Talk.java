package dragonrealms.people;

import dragonrealms.DragonRealms;
import dragonrealms.faith.Clergy;
import dragonrealms.realm.Job;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Supplier;

/**
 * What one can do in the window that opens when speaking with somebody. Any part of the mod adds its own options, once, while the game starts, and says to which {@link Topic} they belong:
 * <pre>{@code
 * Talk.options(Topic.HELP, 40, (player, who) -> who.job() != Job.GUARD || !needsLeave(player, who.realm()) ? List.of() : List.of(
 *         new Talk.Choice(DragonRealms.id("ask_leave"), myText, null, true, () -> grant(player) ? Talk.Answer.say(...) : Talk.Answer.bye(...)).now(84)));
 * }</pre>
 * Conditions and actions run on the server; the answer is shown in the same window, on the page where one was.
 */
public final class Talk {
    /** Those who go with a player, and those who travel, have other things to talk about than the people of a place. */
    public static final String FOLK = "", MATE = "mate", PARTY = "party";

    /**
     * What comes of choosing an option.
     *
     * @param line   what they answer, or null to leave what is written
     * @param stays  whether the window stays open; the options are asked for again
     * @param ask    if they have asked something back: only these can be chosen now
     * @param aside  whether one may leave their question and do what one has come for
     */
    public record Answer(@Nullable Component line, boolean stays, @Nullable List<Choice> ask, boolean aside) {
        public Answer(@Nullable Component line, boolean stays) {
            this(line, stays, null, false);
        }

        public Answer(@Nullable Component line, boolean stays, @Nullable List<Choice> ask) {
            this(line, stays, ask, false);
        }

        /** They want to know something before going on. */
        public static Answer ask(Component line, List<Choice> choices) {
            return new Answer(line, true, choices, false);
        }

        /** They wonder about something: nobody has to answer. */
        public static Answer wonder(Component line, List<Choice> choices) {
            return new Answer(line, true, choices, true);
        }

        public static Answer say(Component line) {
            return new Answer(line, true);
        }

        /** Something unkind that cannot be taken back is asked once more. */
        public static Answer sure(String id, Component question, Component yes, Component no, java.util.function.Supplier<Answer> deed) {
            return ask(question, List.of(new Choice(DragonRealms.id(id + "/yes"), yes, null, true, deed).unkind(), new Choice(DragonRealms.id(id + "/no"), no, null, true, () -> say(Component.empty()))));
        }

        /** The line is said over the head and the window closes. */
        public static Answer bye(@Nullable Component line) {
            return new Answer(line, false);
        }

        /** Closes nothing: the option has opened something else. */
        public static Answer nothing() {
            return new Answer(null, true);
        }
    }

    /**
     * One line of the list, for one player at one moment.
     *
     * @param hint what it costs or gives, or why it cannot be done now, in a few words beside it, or null
     * @param open whether it can be chosen now
     * @param now  how likely it is that one wants just this, 0 to 100: the likeliest ones come first when one begins to speak, and from {@link Parley#WAITS} on their group has a mark
     * @param icon a picture before it, or nothing
     * @param look see {@link Window#DARK} and the others
     */
    public record Choice(Identifier id, Component label, @Nullable Component hint, boolean open, Supplier<Answer> action, int now, ItemStack icon, int look) {
        public Choice(Identifier id, Component label, @Nullable Component hint, boolean open, Supplier<Answer> action) {
            this(id, label, hint, open, action, 0, ItemStack.EMPTY, 0);
        }

        public Choice now(int now) {
            return new Choice(this.id, this.label, this.hint, this.open, this.action, now, this.icon, this.look);
        }

        public Choice icon(ItemStack icon) {
            return new Choice(this.id, this.label, this.hint, this.open, this.action, this.now, icon, this.look);
        }

        public Choice icon(ItemLike icon) {
            return this.icon(new ItemStack(icon));
        }

        private Choice look(int more) {
            return new Choice(this.id, this.label, this.hint, this.open, this.action, this.now, this.icon, this.look | more);
        }

        /** Something unkind, or that cannot be taken back: it is seen, and never lies beside something friendly. */
        public Choice unkind() {
            return this.look(Window.DARK);
        }

        /** It is so already. */
        public Choice on(boolean on) {
            return on ? this.look(Window.ON) : this;
        }

        /** Opens a page. */
        public Choice door() {
            return this.look(Window.DOOR);
        }

        /** One of a board of pictures. */
        public Choice board() {
            return this.look(Window.BOARD);
        }

        boolean dark() {
            return (this.look & Window.DARK) != 0;
        }

        boolean grid() {
            return (this.look & Window.BOARD) != 0;
        }
    }

    /**
     * @param who  with whom: {@link #FOLK}, {@link #MATE} or {@link #PARTY}; nothing for a page inside of a group, which is the same for all of them
     * @param page the group, or the page inside of one
     */
    private record Source(@Nullable String who, String page, int order, BiFunction<ServerPlayer, Citizen, List<Choice>> choices) {
    }

    /** Something that they have to say before being asked. */
    private record Opener(int order, BiFunction<ServerPlayer, Citizen, @Nullable Answer> words) {
    }

    private static final List<Source> SOURCES = new ArrayList<>();
    private static final List<Opener> OPENERS = new ArrayList<>();
    /** the group in which every page inside of one is found */
    private static final Map<String, Topic> HOMES = new HashMap<>();

    private static final Map<UUID, Set<Long>> SPOKEN = new HashMap<>();

    private Talk() {
    }

    static void forget() {
        SPOKEN.clear();
    }

    // ---- what the parts of the mod add

    /**
     * Something for the people of a place, worked out for whoever speaks with somebody.
     *
     * @param order where it goes in its group, small numbers first
     */
    public static void options(Topic topic, int order, BiFunction<ServerPlayer, Citizen, List<Choice>> choices) {
        options(FOLK, topic, order, choices);
    }

    /** The same for others. @param who {@link #FOLK}, {@link #MATE} or {@link #PARTY} */
    public static void options(String who, Topic topic, int order, BiFunction<ServerPlayer, Citizen, List<Choice>> choices) {
        add(new Source(who, topic.id, order, choices));
    }

    /** On a page inside of a group. @param page as given to {@link #menu} */
    public static void options(String page, int order, BiFunction<ServerPlayer, Citizen, List<Choice>> choices) {
        add(new Source(null, page, order, choices));
    }

    private static synchronized void add(Source source) {
        SOURCES.add(source);
        SOURCES.sort(Comparator.comparingInt(Source::order));
    }

    /** One line only. @param now see {@link Choice} */
    public static void option(Topic topic, Identifier id, int order, int now, Component label, BiPredicate<ServerPlayer, Citizen> when, BiFunction<ServerPlayer, Citizen, Answer> action) {
        options(topic, order, one(id, now, label, when, action));
    }

    public static void option(String page, Identifier id, int order, Component label, BiPredicate<ServerPlayer, Citizen> when, BiFunction<ServerPlayer, Citizen, Answer> action) {
        options(page, order, one(id, 0, label, when, action));
    }

    private static BiFunction<ServerPlayer, Citizen, List<Choice>> one(Identifier id, int now, Component label, BiPredicate<ServerPlayer, Citizen> when, BiFunction<ServerPlayer, Citizen, Answer> action) {
        return (player, who) -> when.test(player, who) ? List.of(new Choice(id, label, null, true, () -> action.apply(player, who)).now(now)) : List.of();
    }

    /** One line of a group that opens a page inside of it, if there is anything on it. @param now see {@link Choice} */
    public static void menu(Topic topic, String page, int order, Component label, BiFunction<ServerPlayer, Citizen, Integer> now) {
        menu(FOLK, topic, page, order, label, now);
    }

    public static void menu(String who, Topic topic, String page, int order, Component label, BiFunction<ServerPlayer, Citizen, Integer> now) {
        home(page, topic);
        options(who, topic, order, (player, one) -> {
            int likely = now.apply(player, one);
            return likely < 0 || page(player, one, page).isEmpty() ? List.of() : List.of(door(one, page, label).now(likely));
        });
    }

    /** Says in which group a page is that is opened in some other way. */
    public static synchronized void home(String page, Topic topic) {
        HOMES.put(page, topic);
    }

    @Nullable
    static Topic home(String page) {
        return HOMES.get(page);
    }

    /** A line that opens a page. */
    public static Choice door(Citizen who, String page, Component label) {
        return new Choice(DragonRealms.id("menu/" + page), label, null, true, () -> {
            who.parley.turn(page);
            return Answer.nothing();
        }).door();
    }

    /** What they say first, if they have a reason to: the first one that gives an answer is heard instead of the greeting. */
    public static synchronized void opener(int order, BiFunction<ServerPlayer, Citizen, @Nullable Answer> words) {
        OPENERS.add(new Opener(order, words));
        OPENERS.sort(Comparator.comparingInt(Opener::order));
    }

    // ---- what there is with somebody

    private static List<Choice> page(ServerPlayer player, Citizen who, String page) {
        List<Choice> all = new ArrayList<>();
        String kind = who.page();
        for (Source source : SOURCES) if (source.page.equals(page) && (source.who == null || source.who.equals(kind))) all.addAll(source.choices.apply(player, who));
        return all;
    }

    /** Somebody and a player who speaks with them. */
    private record With(ServerPlayer player, Citizen who) implements Parley.Host {
        @Override
        public List<Choice> page(String page) {
            return Talk.page(this.player, this.who, page);
        }

        @Override
        public String work() {
            return this.who.page().equals(MATE) ? this.who.obeys(this.player) ? "orders" : "trade" : this.who.job() == Job.PRIEST ? "temple" : "trade";
        }

        @Override
        public Component none(Topic topic) {
            return Component.translatable("talk." + DragonRealms.ID + ".none." + topic.id);
        }

        @Override
        public Window.Head head() {
            Component under = Component.empty().append(this.who.calling()).append(" · ").append(this.who.guise().people()).append(" · ").append(Component.translatable("talk." + DragonRealms.ID + ".level", this.who.saga().level()));
            List<Component> lines = new ArrayList<>();
            lines.add(this.feels());
            if (this.who.realm() != null) {
                int regard = Wares.regard(this.player, this.who), step = regard <= -40 ? 0 : regard < -5 ? 1 : regard < 10 ? 2 : regard < 45 ? 3 : 4;
                lines.add(Component.empty().append(this.who.realm().name()).append(" · ").append(Component.translatable("talk." + DragonRealms.ID + ".regard." + step)).withColor(step < 2 ? 0xE87A6A : step > 2 ? 0x8AD87A : 0x9A9082));
            }
            return new Window.Head(under, lines);
        }

        /** How they feel: about the player, if there is something between them, and else about the day. */
        private Component feels() {
            int own = Minds.own(this.player, this.who.soul()), mood = Minds.mood(this.who);
            String how = own <= -12 ? "grudge" : mood > 30 ? "good" : mood < -20 ? "bad" : "";
            return how.isEmpty() ? Component.empty() : Component.translatable("talk." + DragonRealms.ID + ".mood." + how).withColor(how.equals("good") ? 0xA8D8A0 : how.equals("bad") ? 0xD8B090 : 0xE87A6A);
        }
    }

    // ---- the talk

    /** Opens the window. Only one player at a time speaks with somebody. */
    static void open(ServerPlayer player, Citizen who) {
        if (who.visitor != null && who.visitor != player) {
            // two at once would talk past each other; but there is no need to wait only to buy something
            who.getLookControl().setLookAt(player, 30, 30);
            if (Wares.trades(player, who)) Wares.beside(player, who);
            else player.sendOverlayMessage(Component.translatable("talk." + DragonRealms.ID + ".busy.other", Report.name(who), Report.name(who.visitor)).withColor(0xE9E0CE));
            return;
        }
        begin(player, who);
        for (Opener opener : OPENERS) {
            Answer first = opener.words.apply(player, who);
            if (first == null) continue;
            answer(player, who, first, true);
            return;
        }
        send(player, who, Lines.greeting(player, who));
    }

    private static void begin(ServerPlayer player, Citizen who) {
        who.visitor = player;
        who.parley.begin(who.page().equals(MATE) && who.obeys(player) ? Topic.WORK.id : "");
        Voices.murmur(who);
    }

    /** They come up to a player and begin to speak. @return whether the player has time for it */
    public static boolean address(ServerPlayer player, Citizen who, Answer words) {
        if (who.visitor != null || player.containerMenu != player.inventoryMenu || !player.isAlive()) return false;
        begin(player, who);
        answer(player, who, words, true);
        return true;
    }

    private static void answer(ServerPlayer player, Citizen who, Answer answer, boolean first) {
        who.parley.hears(answer, first);
        if (answer.stays) send(player, who, answer.line);
        else {
            shut(who);
            if (answer.line != null) Said.tell(who, answer.line);
        }
    }

    private static void send(ServerPlayer player, Citizen who, @Nullable Component line) {
        dragonrealms.date.Story.show(player, who);
        who.parley.send(player, who.getId(), new With(player, who), line);
    }

    /** A player has chosen something. */
    static void choose(ServerPlayer player, Citizen who, Identifier id) {
        if (who.visitor != player || !who.awake() || player.distanceToSqr(who) > 64) {
            // the window of somebody to whom nobody listens any more has to go
            if (who.visitor == player) shut(who);
            else PacketDistributor.sendToPlayer(player, new Window.Shut(who.getId()));
            return;
        }
        if (who.parley.moves(id)) {
            Wares.leaves(player, who);
            send(player, who, who.parley.dropped(who.getRandom()));
            return;
        }
        Choice choice = who.parley.find(new With(player, who), id);
        if (choice == null) {
            // what was written there is not so any more: the page as it is now
            send(player, who, Component.translatable("talk." + DragonRealms.ID + ".changed"));
            return;
        }
        // for the story: with how many different people one has spoken
        if (!id.getPath().startsWith("menu/") && !(who instanceof dragonrealms.tale.Teller) && SPOKEN.computeIfAbsent(player.getUUID(), _ -> new HashSet<>()).add(who.soul())) dragonheroes.tale.Tales.did(player, "chat", 1);
        answer(player, who, choice.action.get(), false);
    }

    /** Something has come up that cannot wait: the window goes, and they say why. */
    static void breaks(Citizen who, String why) {
        Wares.closes(who);
        if (who.visitor == null) return;
        shut(who);
        Said.tell(who, Said.pick("talk." + DragonRealms.ID + ".breaks." + why, who.getRandom()));
    }

    /** They stop talking, on both sides. */
    public static void shut(Citizen who) {
        ServerPlayer player = who.visitor;
        if (player != null) Wares.leaves(player, who);
        who.visitor = null;
        who.parley.begin("");
        if (player != null && !player.hasDisconnected()) PacketDistributor.sendToPlayer(player, new Window.Shut(who.getId()));
    }

    static {
        Services.register();
        // what the clergy offers is for the faith to say; its tasks lie with the other errands, and to leave it apart from everything kind
        for (Topic topic : new Topic[]{Topic.WORK, Topic.HELP, Topic.MORE}) options(topic, 40, (player, who) -> who.job() != Job.PRIEST ? List.of() : Clergy.options(player, who).stream().filter(o -> topic == (o.id().equals("task") || o.id().equals("deliver") ? Topic.HELP : o.id().equals("leave") ? Topic.MORE : Topic.WORK)).map(o -> {
            Choice c = new Choice(DragonRealms.id("clergy/" + o.id()), o.label(), o.hint(), o.open(), () -> {
                if (o.id().equals("shop")) {
                    shut(who);
                    Clergy.choose(player, who, o.id());
                    return new Answer(null, false);
                }
                return new Answer(Clergy.choose(player, who, o.id()), true);
            }).now(switch (o.id()) {
                case "deliver" -> 95;
                case "confess_emeralds" -> 76;
                case "task" -> 60;
                case "bless" -> 56;
                case "join" -> 48;
                default -> 0;
            });
            if (!o.id().equals("leave")) return c;
            return new Choice(c.id(), c.label(), c.hint(), c.open(), () -> Answer.sure("clergy/leave", Component.translatable("talk." + DragonRealms.ID + ".leave.sure"), Component.translatable("talk." + DragonRealms.ID + ".leave.yes"), Component.translatable("talk." + DragonRealms.ID + ".leave.no"), c.action())).unkind();
        }).toList());
    }
}
