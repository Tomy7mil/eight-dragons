package dragonheroes.client;

import dragonheroes.Config;
import dragonheroes.Hero;
import dragonheroes.Stat;
import dragonheroes.tale.Aim;
import dragonheroes.tale.Finder;
import dragonheroes.tale.News;
import dragonheroes.tale.Story;
import dragonheroes.tale.Tale;
import dragonheroes.tale.Tales;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The first bookmark of the Chronicle: the chapters of the story at the left, and what has been told of each thing at the right. */
final class TalePage {
    private static final int ROW = 13, LIST = 122;
    private static String chapter = "", shown = "", asked = "?";
    private static int scroll, down;
    private final Runnable again;
    private int left, top, wide, high, deep;
    private Tale tale = Tale.NONE;

    private record Row(Story.@Nullable Chapter chapter, Story.@Nullable Mission mission) {
    }

    TalePage(Runnable again) {
        this.again = again;
    }

    private static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    static void act(String what, String id) {
        ClientPacketDistributor.sendToServer(new News.Act(what, id));
    }

    /** Opened anew: at what there is to do. */
    static void open() {
        chapter = shown = "";
        asked = "?";
        scroll = down = 0;
        act("book", "");
    }

    private boolean on() {
        return this.tale.state() == Tale.ON;
    }

    /** A chapter that has been reached. */
    private boolean told(Story.Chapter c) {
        return this.tale.told().contains(c.id()) || c.main().stream().anyMatch(m -> this.tale.done().contains(m.id()));
    }

    private Story.@Nullable Mission page() {
        return Story.mission(shown);
    }

    private List<Row> rows() {
        List<Row> all = new ArrayList<>();
        for (Story.Chapter c : Story.chapters()) {
            all.add(new Row(c, null));
            if (c.id().equals(chapter) && this.told(c)) {
                for (Story.Mission m : c.main()) all.add(new Row(null, m));
                for (Story.Mission m : c.missions()) if (m.side()) all.add(new Row(null, m));
            }
        }
        return all;
    }

    private int fits() {
        return (this.high - 52 - 17 - (TaleHud.page.mates().isEmpty() ? 0 : 16)) / ROW;
    }

    void init(int left, int top, int wide, int high, Consumer<Press> add) {
        this.left = left;
        this.top = top;
        this.wide = wide;
        this.high = high;
        this.tale = Tale.of(player());
        if (!this.on()) {
            int x = this.pageX() + this.pageW() / 2 - 66;
            add.accept(new Press(x, top + high - 40, 132, 18, Story.gui(this.tale.state() == Tale.RESTS ? "resume" : "start"), () -> act("start", "")));
            return;
        }
        Story.Mission now = Story.now(this.tale);
        if (chapter.isEmpty()) {
            chapter = now == null ? Story.chapters().getLast().id() : now.chapter();
            shown = now == null ? "" : now.id();
            int at = this.rows().indexOf(new Row(null, now)), fit = this.fits();
            scroll = Math.max(0, at - fit + 3);
        }
        if (!asked.equals(shown)) {
            asked = shown;
            act("page", shown);
        }
        List<Row> rows = this.rows();
        int fit = this.fits();
        scroll = Math.clamp(scroll, 0, Math.max(0, rows.size() - fit));
        for (int i = scroll; i < Math.min(rows.size(), scroll + fit); i++) {
            Row row = rows.get(i);
            int y = top + 38 + (i - scroll) * ROW;
            if (row.chapter != null) this.chapter(row.chapter, y, add);
            else this.mission(row.mission, now, y, add);
        }
        int y = top + 38 + fit * ROW + 3;
        if (!TaleHud.page.mates().isEmpty()) {
            News.Mate mate = TaleHud.page.mates().getFirst();
            add.accept(new Press(left + 38, y, LIST, 14, Story.gui("catch", mate.name()), () -> act("catch", mate.id().toString())).tip(Story.gui("catch.tip")));
            y += 16;
        }
        int each = (LIST - 4) / 3, mode = Config.TALE.get();
        add.accept(this.tool(left + 38, y, each, "minecraft:lead", this.tale.together(), () -> act("together", ""), Story.gui(this.tale.together() ? "together.on" : "together.off"), Story.gui("together.tip")));
        add.accept(this.tool(left + 40 + each, y, each, "minecraft:ender_eye", mode == 0, () -> {
            TaleHud.toggle((Config.TALE.get() + 1) % 3);
            this.again.run();
        }, Story.gui("screen." + mode), Story.gui("screen.tip", ClientHeroes.TALE.getTranslatedKeyMessage())));
        add.accept(this.tool(left + 42 + 2 * each, y, each, "minecraft:red_bed", false, () -> act("rest", ""), Story.gui("stop"), Story.gui("rest.text")));
        Story.Mission page = this.page();
        if (page == null || this.tale.done().contains(page.id())) return;
        // what can be done with it
        List<Press> tools = new ArrayList<>();
        boolean current = page == now;
        if (current && (!page.guide().isEmpty())) {
            boolean leads = Finder.leads(this.tale);
            tools.add(new Press(0, 0, 0, 15, Story.gui(leads ? "lead.stop" : "lead"), () -> act("lead", "")));
            if (leads && page.guide().contains(":") && !page.guide().startsWith("realm")) tools.add(new Press(0, 0, 0, 15, Story.gui("lead.other"), () -> act("other", "")));
        }
        if (!current && this.reached(page)) tools.add(new Press(0, 0, 0, 15, Story.gui("follow"), () -> act("follow", page.id())));
        if (current && !this.tale.follow().isEmpty()) tools.add(new Press(0, 0, 0, 15, Story.gui("back"), () -> act("follow", "")));
        else if (current && !page.side()) tools.add(new Press(0, 0, 0, 15, Story.gui("later"), () -> act("later", page.id())));
        int w = Math.min(84, (this.pageW() - 3 * (tools.size() - 1)) / Math.max(1, tools.size()));
        for (int i = 0; i < tools.size(); i++) {
            Press p = tools.get(i);
            p.setX(this.pageX() + i * (w + 3));
            p.setY(top + high - 27);
            p.setWidth(w);
            add.accept(p);
        }
    }

    private boolean reached(Story.Mission m) {
        Story.Chapter c = Story.chapter(m.chapter());
        return c != null && this.told(c);
    }

    private Press tool(int x, int y, int w, String icon, boolean lit, Runnable action, Component name, Component tip) {
        return new Press(x, y, w, 15, name, action, (g, self, hover) -> {
            Ui.panel(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), hover || lit);
            g.pose().pushMatrix();
            g.pose().translate(self.getX() + self.getWidth() / 2F - 5, self.getY() + 2.5F);
            g.pose().scale(0.62F, 0.62F);
            g.fakeItem(TaleHud.icon(icon), 0, 0);
            g.pose().popMatrix();
        }).tip(name.copy().withColor(Ui.GOLD & 0xFFFFFF), tip);
    }

    private void chapter(Story.Chapter c, int y, Consumer<Press> add) {
        boolean told = this.told(c), open = c.id().equals(chapter), ended = c.main().stream().allMatch(m -> this.tale.done().contains(m.id()));
        Component name = told ? Component.empty().append(c.text("short")).append(" · ").append(c.text("title")) : Component.empty().append(c.text("short")).append(" · ").append("· · ·");
        add.accept(new Press(this.left + 38, y, LIST, ROW, name, () -> {
            if (!told) return;
            boolean same = c.id().equals(chapter) && shown.isEmpty();
            chapter = same ? "·" : c.id();
            shown = "";
            down = 0;
            this.again.run();
        }, (g, self, hover) -> {
            if (told && (hover || open && shown.isEmpty())) g.fill(self.getX(), self.getY(), self.getX() + LIST, self.getY() + ROW, open && shown.isEmpty() ? 0x50FFC848 : 0x28FFD890);
            Ui.fittedLeft(g, name, self.getX() + 2, self.getY() + 4, LIST - 16, !told ? 0xFF6A6258 : Ui.GOLD);
            if (ended) Ui.smallRight(g, Component.literal("✔"), self.getX() + LIST - 3, self.getY() + 4, Ui.GOOD);
        }));
    }

    private void mission(Story.Mission m, Story.@Nullable Mission now, int y, Consumer<Press> add) {
        boolean done = this.tale.done().contains(m.id()), aside = this.tale.aside().contains(m.id()), on = m.id().equals(shown);
        add.accept(new Press(this.left + 38, y, LIST, ROW, m.title(), () -> {
            shown = m.id();
            down = 0;
            this.again.run();
        }, (g, self, hover) -> {
            if (on || hover) g.fill(self.getX(), self.getY(), self.getX() + LIST, self.getY() + ROW, on ? 0x50FFC848 : 0x28FFD890);
            g.pose().pushMatrix();
            g.pose().translate(self.getX() + 6, self.getY() + 1.5F);
            g.pose().scale(0.62F, 0.62F);
            g.fakeItem(TaleHud.icon(m.icon()), 0, 0);
            g.pose().popMatrix();
            Ui.fittedLeft(g, m.title(), self.getX() + 19, self.getY() + 4, LIST - 32, m == now ? 0xFFFFE08A : m.side() ? 0xFF9AC890 : done ? Ui.PALE : 0xFFB8AE9C);
            Ui.smallRight(g, Component.literal(done ? "✔" : m == now ? "◀" : aside ? "…" : ""), self.getX() + LIST - 3, self.getY() + 4, done ? Ui.GOOD : 0xFFFFE08A);
        }));
    }

    boolean scrolled(double x, double y, double by) {
        if (x > this.pageX() - 6) {
            int to = Math.clamp(down - (int) Math.signum(by) * 16, 0, Math.max(0, this.deep));
            boolean moved = to != down;
            down = to;
            return moved;
        }
        int to = Math.clamp(scroll - (int) Math.signum(by) * 2, 0, Math.max(0, this.rows().size() - this.fits()));
        if (to == scroll) return false;
        scroll = to;
        this.again.run();
        return true;
    }

    boolean changed() {
        return !Tale.of(player()).equals(this.tale);
    }

    private int pageX() {
        return this.left + 38 + LIST + 12;
    }

    private int pageW() {
        return this.left + this.wide - 15 - this.pageX();
    }

    // ---- drawing

    void draw(GuiGraphicsExtractor g) {
        int done = (int) this.tale.done().stream().filter(d -> Story.mission(d) != null && !Story.mission(d).side()).count(), all = Story.chapters().stream().mapToInt(c -> c.main().size()).sum();
        Ui.title(g, Story.gui("title"), this.left + 38 + LIST / 2F, this.top + 12, 1.1F, Ui.GOLD);
        Ui.smallCentered(g, Ui.text("chronicle.count", done, all), this.left + 38 + LIST / 2F, this.top + 27, Ui.DIM);
        int x = this.pageX(), w = this.pageW(), y = this.top + 14;
        if (!this.on()) {
            Ui.title(g, Story.gui("question"), x + w / 2F, y, 1.25F, Ui.GOLD);
            Ui.divider(g, x, y + 14, w);
            y = Ui.wrapped(g, Story.gui(this.tale.state() == Tale.RESTS ? "rest.text" : "offer.text"), x, y + 27, w, Ui.PALE);
            Ui.picture(g, Ui.HALO, x + w / 2 - 34, y + 4, 68, 68, 0x50FFB850);
            g.pose().pushMatrix();
            g.pose().translate(x + w / 2F - 20, y + 18);
            g.pose().scale(2.5F, 2.5F);
            g.fakeItem(TaleHud.icon("minecraft:writable_book"), 0, 0);
            g.pose().popMatrix();
            return;
        }
        int rows = this.fits(), size = this.rows().size();
        if (size > rows) {
            int bx = this.left + 38 + LIST + 3, by = this.top + 38, h = rows * ROW;
            g.fill(bx, by, bx + 2, by + h, 0xFF2A241C);
            g.fill(bx, by + h * scroll / size, bx + 2, by + h * (scroll + rows) / size, 0xFFB08A48);
        }
        Story.Mission m = this.page();
        Story.Chapter c = Story.chapter(chapter);
        int bottom = this.top + this.high - 31, from = this.top + 38;
        Component title = m != null ? m.title() : c != null ? c.text("title") : Story.gui("question");
        Ui.title(g, title, x + w / 2F, y, Math.min(1.25F, (w - 4F) / Math.max(1, Minecraft.getInstance().font.width(Ui.serif(title)))), Ui.GOLD);
        Ui.divider(g, x, y + 14, w);
        g.enableScissor(x - 2, from, x + w + 4, bottom);
        int end = m != null ? this.mission(g, m, x, from - down, w) : c != null ? this.chapter(g, c, x, from - down, w) : from;
        g.disableScissor();
        this.deep = Math.max(0, end + down - bottom);
        if (down > this.deep) down = this.deep;
        if (this.deep > 0) {
            int h = bottom - from, size2 = h + this.deep;
            g.fill(x + w + 5, from, x + w + 6, bottom, 0xFF2A241C);
            g.fill(x + w + 5, from + h * down / size2, x + w + 6, from + h * (down + h) / size2, 0xFFB08A48);
        }
    }

    private int chapter(GuiGraphicsExtractor g, Story.Chapter c, int x, int y, int w) {
        Ui.small(g, c.text("number"), x, y, Ui.DIM);
        y += 11;
        for (int i = 0; i < c.lines(); i++) y = Ui.wrapped(g, c.text("line." + i), x, y, w, Ui.PALE);
        y += 6;
        boolean ended = this.tale.told().contains("end." + c.id()), past = ended || Story.now(this.tale) == null || c != Story.chapter(Story.now(this.tale).chapter()) && Story.chapters().indexOf(c) < Story.chapters().indexOf(Story.chapter(Story.now(this.tale).chapter()));
        if (past) {
            Ui.small(g, Story.gui("told"), x, y, Ui.GOLD);
            y = Ui.wrapped(g, c.text("recap"), x, y + 10, w, Ui.PALE) + 6;
        }
        if (c == Story.chapters().getLast() && Story.over(this.tale)) y = Ui.wrapped(g, Story.gui("finished.text"), x, y, w, 0xFFFFE08A) + 6;
        if (!ended && !c.rewards().isEmpty()) y = this.rewards(g, 0, c.rewards(), x, y);
        return y;
    }

    private int says(GuiGraphicsExtractor g, Story.Mission m, String part, List<String> who, int x, int y, int w) {
        for (int i = 0; i < who.size(); i++) {
            MutableComponent line = Component.empty().append(Story.speaker(who.get(i)).append(": ").withColor(Story.color(who.get(i)) & 0xFFFFFF)).append(Story.words(m.key(part + "." + i)));
            y = Ui.wrapped(g, line, x, y, w, Ui.PALE) + 3;
        }
        return y;
    }

    private int mission(GuiGraphicsExtractor g, Story.Mission m, int x, int y, int w) {
        LocalPlayer player = player();
        boolean done = this.tale.done().contains(m.id()), current = m == Story.now(this.tale);
        y = this.says(g, m, "say", m.say(), x, y, w) + 2;
        if (done) {
            Ui.small(g, Component.literal("✔ ").append(Story.words(m.key("goal"))), x, y, Ui.GOOD);
            return this.says(g, m, "done", m.done(), x, y + 12, w);
        }
        Ui.small(g, Story.gui("goal"), x, y, Ui.GOLD);
        y = Ui.wrapped(g, Story.words(m.key("goal")), x, y + 9, w, 0xFFFFF0C8) + 2;
        Story.Need counted = m.counted();
        if (counted != null) {
            int have = Tales.have(player, counted);
            Ui.bar(g, x, y + 1, 90, 6, have / (float) counted.most(), 0xC89A4A);
            Ui.small(g, Component.literal(have + " / " + counted.most()), x + 95, y + 1, 0xFFFFE08A);
            y += 11;
        }
        Component way = current ? TaleHud.way(player, m) : null;
        if (way != null) {
            boolean arrow = (TaleHud.aim.state() == Aim.FOUND || TaleHud.aim.state() == Aim.COMING) && !TaleHud.aim.at().equals(net.minecraft.core.BlockPos.ZERO);
            Ui.fittedLeft(g, arrow ? Component.literal(ClientHeroes.arrow(player, TaleHud.aim.at().getX() + 0.5, TaleHud.aim.at().getZ() + 0.5) + " ").append(way) : way, x, y, w, arrow ? 0xFFFFE08A : Ui.DIM);
            y += 11;
        }
        Ui.small(g, Story.gui("how"), x, y + 1, Ui.GOLD);
        y = Ui.wrapped(g, Story.words(m.key("how")), x, y + 10, w, Ui.PALE) + 3;
        if (TaleHud.page.mission().equals(m.id()) && TaleHud.page.recipe().size() > 1) y = this.recipe(g, TaleHud.page.recipe(), x, y);
        int level = Stat.level(Hero.of(player));
        if (m.level() > 1) {
            boolean low = level + 4 < m.level();
            y = Ui.wrapped(g, low ? Story.gui("level.low", m.level(), level) : Story.gui("level", m.level()), x, y, w, low ? 0xFFF0A860 : Ui.DIM);
        }
        if (m.danger()) y = Ui.wrapped(g, Story.gui("danger"), x, y, w, 0xFFE8886A);
        return this.rewards(g, m.runes(), m.rewards(), x, y + 3);
    }

    /** What goes in, an arrow, and what comes out. */
    private int recipe(GuiGraphicsExtractor g, List<ItemStack> all, int x, int y) {
        for (int i = 0; i < all.size(); i++) {
            ItemStack s = all.get(i);
            if (i == all.size() - 1) {
                Ui.picture(g, Ui.RIGHT, x + 2, y + 4, 9, 9, 0xFFFFE08A);
                x += 14;
            }
            this.thing(g, s, x, y);
            x += 19;
        }
        return y + 21;
    }

    private void thing(GuiGraphicsExtractor g, ItemStack s, int x, int y) {
        g.fill(x, y, x + 17, y + 17, 0x50000000);
        g.fakeItem(s, x, y);
        g.itemDecorations(Minecraft.getInstance().font, s, x, y);
        if (g.mouseX() >= x && g.mouseX() < x + 17 && g.mouseY() >= Math.max(y, this.top + 38) && g.mouseY() < Math.min(y + 17, this.top + this.high - 31)) g.setTooltipForNextFrame(Minecraft.getInstance().font, Ui.tooltip(s.getHoverName()), g.mouseX(), g.mouseY());
    }

    private int rewards(GuiGraphicsExtractor g, int runes, List<String> things, int x, int y) {
        Ui.small(g, Story.gui("reward"), x, y, Ui.GOLD);
        y += 9;
        if (runes > 0) {
            Ui.picture(g, Ui.RUNE, x, y + 2, 12, 12, 0xFFFFFFFF);
            Component n = Component.literal(String.valueOf(runes));
            Ui.small(g, n, x + 14, y + 6, 0xFFFFE9B0);
            x += 20 + Math.round(Minecraft.getInstance().font.width(n) * Ui.SMALL);
        }
        for (String t : things) {
            ItemStack s = TaleHud.icon(t.equals("@scroll") ? "dragon_grimoires:blank_scroll" : t);
            if (s.isEmpty()) continue;
            this.thing(g, s, x, y);
            x += 19;
        }
        return y + 20;
    }
}
