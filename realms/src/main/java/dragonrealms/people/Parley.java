package dragonrealms.people;

import dragonrealms.DragonRealms;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Where two are in a conversation, and what the window shows because of it. The same for the people of a place, for companions, for children and between two players: a first page with
 * what one most likely wants, the {@link Topic groups} that are always in the same place, and whatever one of them has asked and waits to hear.
 */
public final class Parley {
    /** Not an option: the window is back from somewhere else and wants to know what there is now. */
    public static final Identifier AGAIN = DragonRealms.id("again");
    public static final Identifier BACK = DragonRealms.id("back");
    private static final String TOPIC = "topic/";
    /** how many are on the first page, larger than the rest; and from which weight on something waits for an answer, which is seen on its group */
    private static final int FIRST = 3;
    public static final int WAITS = 90;

    /** A body that somebody speaks with through the window. */
    public interface Speaker {
        /** The player has chosen something. */
        void picks(ServerPlayer player, Identifier id);

        /** The player has shut the window. */
        void leaves(ServerPlayer player);
    }

    /** Whoever one speaks with, as one player finds them. */
    public interface Host {
        /** What there is on a page: that of a {@link Topic}, or one inside of it. */
        List<Choice> page(String page);

        /** What the second group is called with them: trade, orders, temple... */
        default String work() {
            return "trade";
        }

        /** Why there is nothing in a group, in a few words. */
        Component none(Topic topic);

        /** Under and beside the name. */
        Window.Head head();
    }

    /** the pages that are open, the outermost first; none is the first page */
    private final List<String> path = new ArrayList<>();
    /** where one begins with this one: nothing for the first page, or the orders of a companion */
    private String base = "";
    @Nullable
    private List<Choice> asked;
    /** it is their question: one answers it or goes, but there is no way around it */
    private boolean held;

    /** a question has just been left without an answer */
    private boolean dropped;
    /** it was they who wondered, and not the window that made sure */
    private boolean theirs;

    /** Everything from the beginning. */
    public void begin(String base) {
        this.base = base;
        this.path.clear();
        if (!base.isEmpty()) this.path.add(base);
        this.asked = null;
        this.held = false;
    }

    /** Goes on with a page inside of the one that is open, or back to it. */
    public void turn(String page) {
        int at = this.path.indexOf(page);
        if (at >= 0) while (this.path.size() > at + 1) this.path.removeLast();
        else {
            if (Topic.of(page) != null) this.path.clear();
            else if (this.path.isEmpty() && Talk.home(page) instanceof Topic t) this.path.add(t.id);
            this.path.add(page);
        }
    }

    public String page() {
        return this.path.isEmpty() ? "" : this.path.getLast();
    }

    /** What they say or ask next. @param first whether they were the ones who began */
    public void hears(Answer answer, boolean first) {
        this.held = answer.ask() != null && (first && !answer.aside() || this.held);
        this.asked = answer.ask();
        this.theirs = answer.aside();
    }

    /** One step back: out of a question, or out of a page. */
    private void back() {
        if (this.asked != null && !this.held) this.asked = null;
        else if (this.asked == null && this.returns()) {
            this.path.removeLast();
            if (this.path.isEmpty() && !this.base.isEmpty()) this.path.add(this.base);
        }
    }

    private boolean returns() {
        return this.asked != null ? !this.held : this.path.size() > 1 || !this.path.isEmpty() && !this.path.getFirst().equals(this.base);
    }

    /** What they say when a question of theirs has just been left without an answer, nothing if it was not theirs, or null if there was none. */
    @Nullable
    public Component dropped(net.minecraft.util.RandomSource random) {
        return !this.dropped ? null : !this.theirs ? Component.empty() : Component.translatable("talk." + DragonRealms.ID + ".dropped." + random.nextInt(3));
    }

    /** A click on something that is no option but a way through the window. @return whether it was one */
    public boolean moves(Identifier id) {
        this.dropped = false;
        if (id.equals(AGAIN)) return true;
        if (id.equals(BACK)) {
            this.dropped = this.asked != null && !this.held;
            this.back();
            return true;
        }
        Topic topic = id.getPath().startsWith(TOPIC) ? Topic.of(id.getPath().substring(TOPIC.length())) : null;
        if (topic == null) return false;
        if (this.held) return true;
        this.asked = null;
        this.path.clear();
        this.path.add(topic.id);
        return true;
    }

    /** The option of that name among those that are on the window, or null. */
    @Nullable
    public Choice find(Host host, Identifier id) {
        for (Choice c : this.asked != null ? this.asked : this.path.isEmpty() ? first(all(host)) : host.page(this.page())) if (c.id().equals(id) && c.open()) return c;
        return null;
    }

    private static List<List<Choice>> all(Host host) {
        List<List<Choice>> all = new ArrayList<>();
        for (Topic t : Topic.values()) all.add(host.page(t.id));
        return all;
    }

    /** What one most likely wants with them now. */
    private static List<Choice> first(List<List<Choice>> all) {
        return all.stream().flatMap(List::stream).filter(c -> c.now() > 0 && c.open()).sorted(Comparator.comparingInt(c -> -c.now())).limit(FIRST).toList();
    }

    /** The first ones, with the picture of their group. */
    private static List<Window.Button> cards(List<List<Choice>> all) {
        return first(all).stream().map(c -> {
            Window.Button b = button(c);
            for (Topic t : Topic.values()) if (all.get(t.ordinal()).contains(c)) return new Window.Button(b.id(), b.label(), b.hint(), b.open(), b.look() | t.ordinal() + 1 << 8, b.icon());
            return b;
        }).toList();
    }

    private static Window.Button button(Choice c) {
        return new Window.Button(c.id(), c.label(), Optional.ofNullable(c.hint()), c.open(), c.look(), c.icon());
    }

    /** What the window shows now. */
    public Window.Sheet sheet(Host host) {
        if (this.asked != null) {
            // what is unkind comes last, whoever has written it down in which order
            List<Choice> sorted = this.asked.stream().sorted(Comparator.comparing(Choice::dark)).toList();
            return new Window.Sheet(Window.ASK, this.returns(), -1, List.of(), sorted.stream().map(Parley::button).toList());
        }
        List<List<Choice>> all = all(host);
        // a page that has become empty, such as when all has been said about it
        while (this.path.size() > 1 && host.page(this.page()).isEmpty()) this.path.removeLast();
        Topic open = this.path.isEmpty() ? null : Topic.of(this.path.getFirst());
        List<Window.Tab> tabs = new ArrayList<>();
        for (Topic t : Topic.values()) {
            List<Choice> in = all.get(t.ordinal());
            tabs.add(new Window.Tab(t.id, t == Topic.WORK ? host.work() : t.id, !in.isEmpty(), in.stream().anyMatch(c -> c.open() && c.now() >= WAITS), in.isEmpty() ? Optional.of(host.none(t)) : Optional.empty()));
        }
        if (this.path.isEmpty()) return new Window.Sheet(Window.CARDS, false, -1, tabs, cards(all));
        // the last thing has been given away, all has been said: one stays there and reads why there is no more
        if (open != null && this.path.size() == 1 && all.get(open.ordinal()).isEmpty()) return new Window.Sheet(Window.LIST, this.returns(), open.ordinal(), tabs, List.of(new Window.Button(DragonRealms.id("none"), host.none(open), Optional.empty(), false, 0, ItemStack.EMPTY)));
        List<Choice> on = this.path.size() == 1 && open != null ? all.get(open.ordinal()) : host.page(this.page());
        return new Window.Sheet(!on.isEmpty() && on.stream().allMatch(Choice::grid) ? Window.GRID : Window.LIST, this.returns(), open == null ? -1 : open.ordinal(), tabs, on.stream().map(Parley::button).toList());
    }

    /** Everything that is on the window, to the player. */
    public void send(ServerPlayer player, int who, Host host, @Nullable Component line) {
        PacketDistributor.sendToPlayer(player, new Window(who, Optional.ofNullable(line), this.sheet(host), host.head()));
    }
}
