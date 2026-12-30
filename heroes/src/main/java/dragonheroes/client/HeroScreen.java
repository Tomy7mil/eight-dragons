package dragonheroes.client;

import dragonheroes.Content;
import dragonheroes.DragonHeroes;
import dragonheroes.Gifts;
import dragonheroes.Hero;
import dragonheroes.Look;
import dragonheroes.Payloads;
import dragonheroes.Stat;
import dragonheroes.Title;
import dragonheroes.Vocation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/** The sheet of the hero: attributes to buy with runes, what they do, lineage, titles and looks. */
public class HeroScreen extends Screen implements com.iafenvoy.iceandfire.client.HubPage {
    private enum Tab {
        STATS, BLOOD, TITLES, LOOK
    }

    /** What other mods show at both sides of the figure, each in a tab of its own. */
    public interface Page {
        /** @param lx left column, @param rx right column, both w wide, from y down to bottom */
        void draw(GuiGraphicsExtractor g, int lx, int rx, int w, int y, int bottom);

        /** when it is opened: a good moment to ask the server */
        default void open() {
        }

        /** a press of the mouse anywhere on the sheet that no button took. @return whether it was for this page */
        default boolean click(double x, double y, int button) {
            return false;
        }

        /** the wheel, up is more than 0. @return whether it was for this page */
        default boolean scroll(double amount) {
            return false;
        }
    }

    private record Extra(Component name, Page page) {
    }

    private static final int LEFT = 142, RIGHT = 142;
    private static final List<Extra> EXTRAS = new java.util.ArrayList<>();
    private static Tab tab = Tab.STATS;
    @Nullable
    private static Extra extra;

    /** One more tab, added while the game starts. */
    public static void page(Component name, Page page) {
        EXTRAS.add(new Extra(name, page));
    }

    @Nullable
    private final Screen back;
    private final int[] more = new int[Stat.values().length];
    private Hero hero = Hero.UNBORN;
    private Look look = Look.NONE;
    private float turn = -20, spin;
    private int age, flash, scroll;
    private boolean turning;
    private final java.util.Map<Press, Title> titles = new java.util.HashMap<>();

    public HeroScreen(@Nullable Screen back) {
        super(Ui.text("sheet"));
        this.back = back;
    }

    @Override
    protected void init() {
        this.hero = Hero.of(this.minecraft.player);
        this.look = tab == Tab.LOOK && this.look.race() == this.hero.look().race() && this.look != Look.NONE ? this.look : this.hero.look();
        this.titles.clear();
        Tab[] tabs = Tab.values();
        int n = tabs.length + EXTRAS.size(), w = Math.min(66, (this.width - 6) / n - 1), x0 = this.width / 2 - (w + 1) * n / 2;
        for (int i = 0; i < tabs.length; i++) {
            Tab to = tabs[i];
            this.addRenderableWidget(new Press(x0 + i * (w + 1), 21, w, 15, Ui.text("tab." + to.name().toLowerCase(java.util.Locale.ROOT)), () -> {
                tab = to;
                extra = null;
                this.look = this.hero.look();
                this.scroll = 0;
                this.rebuildWidgets();
            }).chosen(() -> extra == null && tab == to));
        }
        for (int i = 0; i < EXTRAS.size(); i++) {
            Extra to = EXTRAS.get(i);
            this.addRenderableWidget(new Press(x0 + (tabs.length + i) * (w + 1), 21, w, 15, to.name, () -> {
                extra = to;
                tab = Tab.BLOOD;
                this.look = this.hero.look();
                to.page.open();
                this.rebuildWidgets();
            }).chosen(() -> extra == to).waits(() -> to.page instanceof Pages.TalentPage && ClientHeroes.choice()));
        }
        switch (tab) {
            case STATS -> {
                for (Stat stat : Stat.values()) {
                    int sy = this.rowY(stat.ordinal());
                    this.addRenderableWidget(this.arrow(stat, LEFT - 43, sy, true));
                    this.addRenderableWidget(this.arrow(stat, LEFT - 10, sy, false));
                }
                Press buy = new Press(16, this.height - 27, 76, 17, Ui.text("confirm"), this::buy), clear = new Press(94, this.height - 27, LEFT - 93, 17, Ui.text("clear"), () -> Arrays.fill(this.more, 0));
                this.addRenderableWidget(buy);
                this.addRenderableWidget(clear);
            }
            case TITLES -> {
                List<String> had = this.minecraft.player.getData(Content.TITLES);
                int rows = this.rows(), x = this.width - RIGHT - 1, i = 0;
                this.addRenderableWidget(new Press(17, this.height - 27, LEFT - 16, 17, Ui.text("no_title"), () -> ClientPacketDistributor.sendToServer(new Payloads.Wear(""))).chosen(() -> this.hero.title().isEmpty()));
                for (Title title : Title.values()) {
                    int at = i++ - this.scroll;
                    if (at < 0 || at >= rows * 2) continue;
                    boolean known = had.contains(title.id());
                    Press press = new Press(at < rows ? 16 : x, 51 + at % rows * 18, LEFT - 14, 17, known ? title.title() : title.hint().copy().withColor(0x7A7064), () -> ClientPacketDistributor.sendToServer(new Payloads.Wear(title.id())));
                    press.chosen(() -> this.hero.title().equals(title.id()));
                    press.active = known;
                    this.titles.put(press, title);
                    this.addRenderableWidget(press);
                }
            }
            case LOOK -> {
                Picker.widgets(17, 53, () -> this.look, l -> this.look = l, List.of()).forEach(this::addRenderableWidget);
                this.addRenderableWidget(new Press(this.width - RIGHT + 14, this.height - 27, 100, 17, Ui.text("save"), () -> ClientPacketDistributor.sendToServer(new Payloads.Restyle(this.look))));
            }
            default -> {
            }
        }
    }

    private int rows() {
        return Math.max(4, (this.height - 87) / 18);
    }

    private int rowY(int i) {
        return 97 + i * Math.min(16, (this.height - 131) / 8);
    }

    private Press arrow(Stat stat, int x, int y, boolean less) {
        int i = stat.ordinal();
        return new Press(x, y - 2, 11, 11, Component.empty(), () -> {
            int n = this.minecraft.hasShiftDown() ? 5 : 1;
            for (int k = 0; k < n; k++) {
                if (less && this.more[i] > 0) this.more[i]--;
                else if (!less && stat.of(this.hero) + this.more[i] < Stat.MOST && this.cost(1) <= this.purse()) this.more[i]++;
            }
        }, (g, self, hover) -> {
            boolean can = less ? this.more[i] > 0 : stat.of(this.hero) + this.more[i] < Stat.MOST && this.cost(1) <= this.purse();
            Ui.picture(g, less ? Ui.LEFT : Ui.RIGHT, self.getX(), self.getY(), 11, 11, can ? hover ? 0xFFFFFFFF : 0xFFD8D0C0 : 0x50808080);
        });
    }

    private int purse() {
        return this.minecraft.player.isCreative() ? Integer.MAX_VALUE : this.hero.runes();
    }

    private int bought() {
        return Arrays.stream(this.more).sum();
    }

    /** @param extra points on top of those already marked */
    private int cost(int extra) {
        int level = Stat.level(this.hero), cost = 0;
        for (int i = 0; i < this.bought() + extra; i++) cost += Stat.price(level++);
        return cost;
    }

    private void buy() {
        if (this.bought() == 0) return;
        ClientPacketDistributor.sendToServer(new Payloads.Buy(Arrays.stream(this.more).boxed().toList()));
    }

    private Hero then() {
        Hero then = this.hero;
        for (int i = 0; i < this.more.length; i++) if (this.more[i] > 0) then = then.with(i, then.bought(i) + this.more[i]);
        return then;
    }

    @Override
    public String hub() {
        return "hero";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.back);
    }

    @Override
    public void tick() {
        this.age++;
        if (this.flash > 0) this.flash--;
        this.turn += this.spin;
        this.spin *= 0.82F;
        Hero now = Hero.of(this.minecraft.player);
        if (now == this.hero) return;
        if (Stat.level(now) > Stat.level(this.hero)) {
            Arrays.fill(this.more, 0);
            this.flash = 20;
        }
        this.hero = now;
    }

    // ---- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        Ui.background(g, this.width, this.height);
        int h = this.height - 49;
        Ui.panel(g, 8, 40, LEFT + 2, h, false);
        Ui.panel(g, this.width - RIGHT - 9, 40, RIGHT, h, false);
        int middle = this.width / 2;
        Ui.picture(g, Ui.HALO, middle - 85, this.height - 215, 170, 190, 0x50FFB850);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int middle = this.width / 2, floor = this.height - 26;
        float time = this.age + g.partialTicks();
        g.pose().pushMatrix();
        g.pose().translate(middle, floor);
        g.pose().scale(1, 0.26F);
        g.pose().rotate(time * 0.006F);
        int r = 56 + this.flash;
        Ui.picture(g, Ui.CIRCLE, -r, -r, 2 * r, 2 * r, 0xC0FFFFFF);
        g.pose().popMatrix();
        Ui.hero(g, LEFT + 10, 60, this.width - RIGHT - 9, this.height - 4, Math.min((floor - 92) / 2.15F, 70), this.turn + this.spin * g.partialTicks(), 0, this.look);
        g.nextStratum();
        this.header(g, middle);
        if (extra != null) extra.page.draw(g, 17, this.width - RIGHT, LEFT - 16, 51, this.height - 20);
        else switch (tab) {
            case STATS -> this.drawStats(g);
            case BLOOD -> this.drawBlood(g);
            case LOOK -> {
                Picker.labels(g, 17, 53);
                CreationScreen.describe(g, this.hero.look().race(), this.width - RIGHT, 51, RIGHT - 18);
            }
            case TITLES -> {
            }
        }
        super.extractRenderState(g);
        for (var t : this.titles.entrySet()) if (t.getKey().isMouseOver(g.mouseX(), g.mouseY())) {
            java.util.List<Component> lines = new java.util.ArrayList<>(List.of(t.getValue().title(), t.getValue().hint().copy().withColor(0x9A9082)));
            lines.addAll(Pages.boosts(t.getValue().boosts));
            g.setTooltipForNextFrame(this.font, Ui.tooltip(lines.toArray(Component[]::new)), g.mouseX(), g.mouseY());
        }
    }

    /** Name, title and what one is. */
    private void header(GuiGraphicsExtractor g, int middle) {
        Ui.title(g, this.minecraft.player.getName(), middle, 41, 1.15F, Ui.GOLD);
        Title title = Title.byId(this.hero.title());
        int y = 56;
        if (title != null) {
            Ui.smallCentered(g, title.title(), middle, y, 0xFFFFFFFF);
            y += 9;
        }
        Vocation vocation = Vocation.byId(this.hero.vocation());
        Component what = this.hero.look().race().title().withColor(Ui.mix(this.hero.look().race().color, 0xFFFFFF, 0.25F)).append(Component.literal("  ·  ").withColor(0x9A9082))
                .append(vocation == null ? Component.empty() : vocation.title().withColor(Ui.mix(vocation.color, 0xFFFFFF, 0.25F)));
        Ui.smallCentered(g, what, middle, y, 0xFFFFFFFF);
    }

    private void drawStats(GuiGraphicsExtractor g) {
        int x = 17, right = LEFT + 1, level = Stat.level(this.hero), plus = this.bought();
        // what is held and what it takes
        this.pair(g, Ui.text("level"), String.valueOf(level), plus > 0 ? String.valueOf(level + plus) : null, x, right, 51, Ui.GOLD);
        int purse = this.hero.runes(), cost = plus > 0 ? this.cost(0) : Stat.price(level);
        Ui.picture(g, Ui.RUNE, x - 1, 61, 11, 11, 0xFFFFFFFF);
        Ui.small(g, Ui.text("runes"), x + 12, 63, Ui.PALE);
        Ui.smallRight(g, Component.literal(String.valueOf(purse)), right, 63, 0xFFFFE08A);
        Ui.small(g, Ui.text("needed"), x + 12, 73, Ui.DIM);
        Ui.smallRight(g, Component.literal(String.valueOf(cost)), right, 73, cost <= this.purse() ? Ui.PALE : Ui.BAD);
        Ui.divider(g, x, 83, LEFT - 16);
        Stat over = null;
        for (Stat stat : Stat.values()) {
            int i = stat.ordinal(), y = this.rowY(i), now = stat.of(this.hero);
            boolean hover = g.mouseX() >= x - 4 && g.mouseX() < LEFT - 45 && g.mouseY() >= y - 3 && g.mouseY() < y + 11;
            if (hover) over = stat;
            if (hover || this.more[i] > 0) g.fill(x - 4, y - 3, right + 4, y + 11, 0x30FFD890);
            Ui.picture(g, stat.icon(), x - 1, y - 2, 11, 11, 0xFFFFFFFF);
            Ui.small(g, stat.title(), x + 13, y + 1, Ui.PALE);
            Ui.smallCentered(g, Component.literal(String.valueOf(now + this.more[i])), LEFT - 21, y + 1, this.more[i] > 0 ? Ui.BLUE : 0xFFFFFFFF);
        }
        // what comes of it
        int rx = this.width - RIGHT, rr = this.width - 18;
        float at = 50;
        List<Figures.Line> lines = Figures.of(this.minecraft.player, this.hero, this.then());
        float step = Math.clamp((this.height - 78F) / (lines.size() + 3.6F), 6.4F, 10);
        for (String group : List.of("body", "attack", "defence")) {
            Ui.small(g, Ui.text(group), rx, Math.round(at), Ui.GOLD);
            g.horizontalLine(rx + 2 + Math.round(this.font.width(Ui.text(group)) * Ui.SMALL), rr, Math.round(at) + 3, 0xFF4A3A24);
            at += step + 0.6F;
            for (Figures.Line line : lines) if (line.group().equals(group)) {
                this.pair(g, line.name(), line.now(), line.changes() ? line.after() : null, rx + 4, rr, Math.round(at), Ui.PALE);
                at += step;
            }
            at += 2;
        }
        if (ClientHeroes.PATH && ClientHeroes.points() > 0) Ui.wrapped(g, Ui.text(ClientHeroes.points() == 1 ? "path.point" : "path.points", ClientHeroes.points()), rx, Math.min(Math.round(at) + 1, this.height - 24), RIGHT - 16, 0xFFFFC83C);
        if (over != null) g.setTooltipForNextFrame(this.font, Ui.tooltip(over.title().withColor(over.color), over.description(), over.each().copy().withColor(0x8AD87A), Ui.text("per_point", over.title()).withColor(0x9A9082)), g.mouseX(), g.mouseY());
    }

    private void pair(GuiGraphicsExtractor g, Component name, String now, @Nullable String after, int x, int right, int y, int color) {
        Ui.small(g, name, x, y, color);
        Ui.smallRight(g, after == null ? Component.literal(now) : Component.literal(now + " → ").withColor(0x9A9082).append(Component.literal(after).withColor(0x7AB8FF)), right, y, 0xFFFFFFFF);
    }

    private void drawBlood(GuiGraphicsExtractor g) {
        CreationScreen.describe(g, this.hero.look().race(), 17, 51, LEFT - 16);
        Vocation vocation = Vocation.byId(this.hero.vocation());
        int x = this.width - RIGHT, w = RIGHT - 18, y = 51;
        if (vocation != null) {
            String key = "vocation." + DragonHeroes.ID + "." + vocation.id();
            Ui.title(g, vocation.title(), x + w / 2F, y - 1, 1, 0xFF000000 | Ui.mix(vocation.color, 0xFFFFFF, 0.3F));
            Ui.divider(g, x, y + 12, w);
            int size = 44;
            Ui.picture(g, vocation.icon(), x + (w - size) / 2, y + 22, size, size, 0xFFFFFFFF);
            y = Ui.wrapped(g, Component.translatable(key + ".desc"), x, y + 72, w, Ui.DIM) + 3;
            y = Ui.wrapped(g, Component.literal("▲ ").append(Component.translatable(key + ".trait")), x, y, w, Ui.GOOD);
            if (vocation.skill != null && ClientHeroes.PATH) y = Ui.wrapped(g, Component.literal("▲ ").append(Ui.text("trade")), x, y, w, Ui.GOOD);
        }
        y += 6;
        Ui.wrapped(g, Ui.text("gift", Component.empty().append(ClientHeroes.GIFT.getTranslatedKeyMessage()).append(" · ").append(Ui.text("gift.wait", Gifts.wait(this.hero.look().race())))), x, y, w, Ui.GOLD);
    }

    // ---- mouse and keys

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        if (extra != null && extra.page.click(event.x(), event.y(), event.button())) return true;
        this.turning = event.x() > LEFT + 10 && event.x() < this.width - RIGHT - 9;
        return this.turning;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!this.turning) return super.mouseDragged(event, dx, dy);
        this.turn -= (float) dx * 1.6F;
        this.spin = Math.clamp((float) -dx * 0.8F, -14F, 14F);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.turning = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (extra != null) return extra.page.scroll(scrollY) || super.mouseScrolled(x, y, scrollX, scrollY);
        if (tab != Tab.TITLES) return super.mouseScrolled(x, y, scrollX, scrollY);
        int most = Math.max(0, Title.values().length - this.rows() * 2);
        this.scroll = Math.clamp(this.scroll - (int) Math.signum(scrollY), 0, most);
        this.rebuildWidgets();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (ClientHeroes.SHEET.matches(event) || this.minecraft.options.keyInventory.matches(event)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
