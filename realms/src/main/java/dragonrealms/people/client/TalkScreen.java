package dragonrealms.people.client;

import com.mojang.blaze3d.platform.InputConstants;
import dragonrealms.DragonRealms;
import dragonrealms.bond.Child;
import dragonrealms.bond.Orders;
import dragonrealms.bond.client.ExpeditionScreen;
import dragonrealms.bond.client.OrderWheel;
import dragonrealms.friends.client.FriendClient;
import dragonrealms.people.Age;
import dragonrealms.people.Citizen;
import dragonrealms.people.Parley;
import dragonrealms.people.Window;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

/**
 * Speaking with somebody: their face, what they say, and what one can answer. The same window for the people of a place, companions, children and other players, and always as large:
 * above who it is, in the middle what there is to choose, below the groups, and at the very bottom the ways back and out. Nothing of it moves while one reads.
 */
public final class TalkScreen extends Screen {
    private static final int FACE = 60, MIDDLE = 57, TABS = 26, HIGH = 184;
    private static final int[] LESSONS = {0xE88A5A, 0x9A86FF, 0xA9BCD8, 0xF8E8A8, 0x7AC87A, 0xE8C24A, 0x58BCE4, 0xE89A70, 0xF2D27A, 0x6CD0A0};
    private static final String[] TAUGHT = {"sword", "magic", "craft", "faith", "nature", "bow", "mining", "cooking", "trade", "stealth"};

    final LivingEntity who;
    private Window window;
    private Component line = Component.empty();
    /** letters that can be read already */
    private int read;
    private int left, top, wide;
    /** which part of a long list is seen */
    private int part;
    /** the group that has been asked for and is not there yet: whoever presses the arrow twice goes on by two */
    private int wanted = -1;
    /** when a question came up, and the key that is held down: nobody answers what they have not read */
    private long since;
    private int down;

    TalkScreen(LivingEntity who, Window window) {
        super(who.getDisplayName());
        this.who = who;
        this.take(window);
    }

    static Component text(String key, Object... with) {
        return Component.translatable("talk." + DragonRealms.ID + "." + key, with);
    }

    /** News from the other side. */
    void take(Window window) {
        // another page begins at its top
        if (this.window == null || window.sheet().layout() != this.window.sheet().layout() || window.sheet().tab() != this.window.sheet().tab() || !ids(window).equals(ids(this.window))) this.part = 0;
        if (window.sheet().layout() == Window.ASK && (this.window == null || !ids(window).equals(ids(this.window)))) this.since = net.minecraft.util.Util.getMillis();
        this.window = window;
        this.wanted = -1;
        window.line().ifPresent(line -> {
            this.line = line;
            this.read = 0;
        });
        if (this.width > 0) this.rebuildWidgets();
    }

    private static List<Identifier> ids(Window window) {
        return window.sheet().buttons().stream().map(Window.Button::id).toList();
    }

    // ---- where everything is

    private int many() {
        return switch (this.window.sheet().layout()) {
            case Window.CARDS -> 3;
            case Window.GRID -> 8;
            case Window.ASK -> this.window.sheet().buttons().size() <= 4 ? 4 : 8;
            default -> 6;
        };
    }

    private int parts() {
        return Math.max(1, (this.window.sheet().buttons().size() + this.many() - 1) / this.many());
    }

    private List<Window.Button> seen() {
        List<Window.Button> all = this.window.sheet().buttons();
        int from = Math.min(this.part * this.many(), all.size());
        return all.subList(from, Math.min(all.size(), from + this.many()));
    }

    @Override
    protected void init() {
        Window.Sheet sheet = this.window.sheet();
        this.wide = Math.min(384, this.width - 12);
        this.left = (this.width - this.wide) / 2;
        this.top = this.height - HIGH - 5;
        this.part = Math.clamp(this.part, 0, this.parts() - 1);
        int x0 = this.left + 8, room = this.wide - 16, y = this.top + 74;
        List<Window.Button> seen = this.seen();
        for (int i = 0; i < seen.size(); i++) {
            Window.Button b = seen.get(i);
            Component number = Component.literal(String.valueOf(i + 1));
            switch (sheet.layout()) {
                case Window.CARDS -> {
                    int w = (room - 6) / 3;
                    this.addRenderableWidget(new Choice.Card(x0 + i * (w + 3), y, w, MIDDLE, b, number, b.look() >> 8 > 0 && b.look() >> 8 <= sheet.tabs().size() ? sheet.tabs().get((b.look() >> 8) - 1).name() : "", () -> this.pick(b)));
                }
                case Window.GRID -> {
                    int w = (room - 9) / 4, h = (MIDDLE - 3) / 2;
                    this.addRenderableWidget(new Choice.Cell(x0 + i % 4 * (w + 3), y + i / 4 * (h + 3), w, h, b, number, () -> this.pick(b)));
                }
                case Window.ASK -> {
                    boolean one = this.many() == 4;
                    int w = one ? room : (room - 3) / 2, h = 20;
                    this.addRenderableWidget(new Choice.Row(one ? x0 : x0 + i % 2 * (w + 3), y + (one ? i : i / 2) * (h + 2), w, h, b, number, () -> this.pick(b)));
                }
                default -> {
                    int w = (room - 3) / 2, h = 18;
                    this.addRenderableWidget(new Choice.Row(x0 + i % 2 * (w + 3), y + i / 2 * (h + 1), w, h, b, number, () -> this.pick(b)));
                }
            }
        }
        y += MIDDLE + 5;
        int n = sheet.tabs().size();
        for (int i = 0; i < n; i++) {
            Window.Tab tab = sheet.tabs().get(i);
            int a = x0 + room * i / n, b = x0 + room * (i + 1) / n;
            this.addRenderableWidget(new Choice.Door(a, y, b - a - 1, TABS, tab, i == sheet.tab(), () -> this.send(DragonRealms.id("topic/" + tab.topic()))));
        }
        y += TABS + 5;
        if (sheet.back()) this.addRenderableWidget(new Choice.Word(x0, y, 70, 12, text("back"), false, () -> this.send(Parley.BACK)));
        this.addRenderableWidget(new Choice.Word(x0 + room - 70, y, 70, 12, text("bye"), true, this::onClose));
        if (this.parts() > 1) {
            int cx = this.left + this.wide / 2;
            this.addRenderableWidget(new Choice.Word(cx - 44, y, 24, 12, Component.literal("‹"), false, () -> this.turn(-1)));
            this.addRenderableWidget(new Choice.Word(cx + 20, y, 24, 12, Component.literal("›"), true, () -> this.turn(1)));
        }
    }

    // ---- what is chosen

    private void send(Identifier id) {
        ClientPacketDistributor.sendToServer(new Window.Pick(this.who.getId(), id));
    }

    private void pick(Window.Button b) {
        if (this.window.sheet().layout() == Window.ASK && net.minecraft.util.Util.getMillis() - this.since < 250) return;
        String path = b.id().getPath();
        if (!path.startsWith("order/") || !(this.who instanceof Citizen mate)) {
            this.send(b.id());
            return;
        }
        // the orders are those of the wheel: it knows what has to be asked first
        long soul = mate.soul();
        this.onClose();
        String what = path.substring(6);
        if (what.equals("expedition")) ExpeditionScreen.open(soul);
        else OrderWheel.ask(Orders.valueOf(what.toUpperCase(java.util.Locale.ROOT)), soul);
    }

    private void turn(int by) {
        int n = this.parts(), before = this.part;
        this.part = Math.floorMod(this.part + by, n);
        if (this.part != before) this.rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double across, double down) {
        if (down == 0 || this.parts() < 2) return super.mouseScrolled(x, y, across, down);
        int to = Math.clamp(this.part - (int) Math.signum(down), 0, this.parts() - 1);
        if (to != this.part) this.turn(to - this.part);
        return true;
    }

    /** The first click on what they say shows all of it. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (super.mouseClicked(event, twice)) return true;
        if (event.y() < this.top + 74 && event.y() > this.top) this.read = 100000;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int digit = event.key() >= InputConstants.KEY_NUMPAD1 && event.key() <= InputConstants.KEY_NUMPAD9 ? event.key() - InputConstants.KEY_NUMPAD1 : event.key() - InputConstants.KEY_1;
        List<Window.Button> seen = this.seen();
        boolean again = this.down == event.key();
        this.down = event.key();
        if (digit >= 0 && digit < 9) {
            if (again) return true;
            if (digit < seen.size() && seen.get(digit).open()) {
                Board.click(1.1F);
                this.pick(seen.get(digit));
            } else Board.click(0.6F);
            return true;
        }
        if (event.key() == InputConstants.KEY_BACKSPACE) {
            if (this.window.sheet().back()) {
                Board.click(1.1F);
                this.send(Parley.BACK);
            }
            return true;
        }
        if (event.key() == InputConstants.KEY_LEFT || event.key() == InputConstants.KEY_RIGHT) {
            this.next(event.key() == InputConstants.KEY_LEFT ? -1 : 1);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        this.down = 0;
        return super.keyReleased(event);
    }

    /** With the keys one begins at the first thing, but never at something unkind, and no question is answered beforehand. */
    @Override
    protected void setInitialFocus() {
        if (this.window.sheet().layout() == Window.ASK) return;
        for (var w : this.children()) if (w instanceof Choice c && c.kind()) {
            this.setInitialFocus(c);
            return;
        }
    }

    /** The next group in which there is something. */
    private void next(int by) {
        List<Window.Tab> tabs = this.window.sheet().tabs();
        int at = this.wanted >= 0 ? this.wanted : this.window.sheet().tab();
        if (at < 0 && by < 0) at = tabs.size();
        for (int i = 0; i < tabs.size(); i++) {
            at = Math.floorMod(at + by, tabs.size());
            if (!tabs.get(at).open()) continue;
            Board.click(1.1F);
            this.wanted = at;
            this.send(DragonRealms.id("topic/" + tabs.get(at).topic()));
            return;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        ClientPacketDistributor.sendToServer(new Window.Bye(this.who.getId()));
        super.onClose();
    }

    @Override
    public void tick() {
        if (this.who.isRemoved() || !this.who.isAlive() || this.minecraft.player.distanceToSqr(this.who) > 80) this.onClose();
        this.read += 2;
    }

    // ---- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fillGradient(0, this.height / 3, this.width, this.height, 0x00000000, 0xA0080606);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        Board.sheet(g, this.left, this.top, this.wide, HIGH);
        int px = this.left + 8, py = this.top + 8, x = px + FACE + 8, end = this.left + this.wide - 9, room = end - x;
        g.fillGradient(px, py, px + FACE, py + FACE, 0x60403020, 0x60181210);
        boolean speaks = this.read < this.line.getString().length();
        if (this.who instanceof net.minecraft.world.entity.player.Player) FriendClient.bust(g, this.who, px + 1, py + 1, px + FACE - 1, py + FACE - 1, 50, 1.52F);
        else Portraits.bust(g, this.who, px + 1, py + 1, px + FACE - 1, py + FACE - 1, this.who instanceof Child c && c.age() == Age.BABY ? 62 : 51, speaks);
        g.nextStratum();
        Window.Head head = this.window.head();
        boolean hearts = this.who instanceof Citizen;
        float name = Math.min(1.05F, (room - (hearts ? 60 : 20)) / Math.max(1, Board.titleWidth(this.title, 1)));
        float after = x + Board.title(g, this.title, x, this.top + 8 + (1.05F - name) * 4, name, Board.GOLD) + 7;
        Board.fitted(g, head.under(), after, this.top + 12, Math.max(20, end - (hearts ? 36 : 0) - after), Board.DIM);
        int y = this.top + 22;
        if (head.joy() >= 0) this.child(g, head, x, y);
        else {
            // what they were at when one began to speak with them, and still are; and how they feel
            Component doing = Looks.of(this.who), first = head.lines().isEmpty() ? Component.empty() : head.lines().getFirst();
            Component line = Component.empty().append(doing == null ? Component.empty() : doing.copy().withColor(0xD8CBAE)).append(doing == null || first.getString().isEmpty() ? Component.empty() : Component.literal("  ·  ").withColor(0x9A9082)).append(first);
            Board.fitted(g, line, x, y, room - 4, Board.PALE);
            if (head.lines().size() > 1) Board.fitted(g, head.lines().get(1), x, y + 8, room - 4, Board.DIM);
        }
        if (hearts) dragonrealms.date.client.DateClient.window(g, this.who.getId(), this.left, this.top, this.wide);
        g.fill(x, this.top + 39, end, this.top + 40, 0x38E8C878);
        this.words(g, x, this.top + 44, room);
        super.extractRenderState(g);
        int foot = this.top + 74 + MIDDLE + 5 + TABS + 5 + 3;
        Component keys = this.parts() > 1 ? Component.literal(this.part + 1 + " / " + this.parts()) : text(this.window.sheet().tabs().isEmpty() ? "keys.ask" : "keys");
        Board.write(g, keys.getVisualOrderText(), this.left + this.wide / 2F - this.font.width(keys) * 0.7F / 2, foot, 0.7F, this.parts() > 1 ? Board.DIM : 0xFF5E564C);
    }

    /** What they say, letter by letter; smaller if it is much, so that the window need not grow. */
    private void words(GuiGraphicsExtractor g, int x, int y, int room) {
        float scale = 1;
        List<FormattedCharSequence> rows = this.font.split(this.line, room);
        for (float s : new float[]{0.88F, 0.76F, 0.66F, 0.58F}) {
            if (rows.size() * 10 * scale <= 31) break;
            scale = s;
            rows = this.font.split(this.line, Math.round(room / s));
        }
        int rest = this.read;
        for (FormattedCharSequence row : rows) {
            int[] letters = {rest}, n = {0};
            FormattedCharSequence part = sink -> row.accept((i, style, code) -> letters[0]-- > 0 && sink.accept(i, style, code));
            Board.write(g, part, x, y, scale, Board.PALE);
            row.accept((_, _, _) -> {
                n[0]++;
                return true;
            });
            rest -= n[0];
            y += Math.round(10 * scale);
            if (rest <= 0) break;
        }
    }

    /** How a child feels, and what it has learnt. */
    private void child(GuiGraphicsExtractor g, Window.Head head, int x, int y) {
        Component joy = Component.translatable("bond.dragon_realms.joy");
        Board.small(g, joy, x, y, Board.DIM);
        int bar = Math.round(x + this.font.width(joy) * Board.SMALL + 5), full = Math.round(58 * head.joy() / 100F);
        g.fill(bar, y + 1, bar + 58, y + 4, 0x90000000);
        g.fill(bar, y + 1, bar + full, y + 4, 0xFFF0B050);
        int at = x;
        // what it knows best first, as much of it as there is room for
        List<Integer> best = java.util.stream.IntStream.range(0, Math.min(TAUGHT.length, head.lessons().size())).boxed().filter(i -> head.lessons().get(i) > 0).sorted(java.util.Comparator.comparingInt(i -> -head.lessons().get(i))).limit(4).toList();
        for (int i : best) {
            Component lesson = Component.translatable("bond.dragon_realms.lesson." + TAUGHT[i] + ".short", head.lessons().get(i));
            Board.small(g, lesson, at, y + 8, 0xFF000000 | LESSONS[i]);
            at += Math.round(this.font.width(lesson) * Board.SMALL) + 8;
        }
    }
}
