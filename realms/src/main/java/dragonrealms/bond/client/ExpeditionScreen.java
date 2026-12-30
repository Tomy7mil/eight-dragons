package dragonrealms.bond.client;

import dragonheroes.client.Press;
import dragonheroes.client.Ui;
import dragonrealms.bond.BondNet;
import dragonrealms.bond.Harvest;
import dragonrealms.bond.TripNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** What to bring, how much of it, who goes, and above all how long it takes: everything is seen before anybody leaves. */
public final class ExpeditionScreen extends Screen {
    private static final int LINE = 0xFF6A5230, WELL = 0xFF17130F, CELL = 20;
    /** what was asked for the last time, to be there again */
    @Nullable
    private static String last;
    private static final Map<String, Integer> MUCH = new HashMap<>();
    private static boolean home;
    private static final Map<String, ItemStack> ICONS = new HashMap<>();

    private TripNet.Offer offer;
    private final Set<Long> going = new LinkedHashSet<>();
    private final List<Object> rows = new ArrayList<>();
    private Harvest.@Nullable Good chosen;
    private int much, x0, y0, wide, high, age, down;
    private EditBox search;
    private Press go, back;
    @Nullable
    private Component said;
    private int sayUntil;
    /** when the offer came: what is counted down goes on from there */
    private long came;

    private ExpeditionScreen(TripNet.Offer offer) {
        super(text("title"));
        this.take(offer);
        List<BondNet.Mate> here = BondClient.mates();
        for (TripNet.Hand h : offer.hands()) if (h.why().isEmpty() && (offer.chosen() == 0 || h.soul() == offer.chosen()) && here.stream().anyMatch(m -> m.soul() == h.soul())) this.going.add(h.soul());
        // one alone, if nobody in particular has been asked: the others stay with the player
        if (offer.chosen() == 0 && this.going.size() > 1) this.going.retainAll(Set.of(this.going.iterator().next()));
    }

    static void start() {
        TripNet.onOffer = o -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.gui.screen() instanceof ExpeditionScreen open) open.take(o);
            else mc.gui.setScreen(new ExpeditionScreen(o));
        };
        TripNet.onWent = w -> {
            Minecraft mc = Minecraft.getInstance();
            if (!(mc.gui.screen() instanceof ExpeditionScreen open)) return;
            if (w.why().isEmpty()) open.onClose();
            else open.say(text("not." + w.why()));
        };
    }

    /** Opens it. @param soul one of them, or 0 for all */
    public static void open(long soul) {
        ClientPacketDistributor.sendToServer(new TripNet.Open(soul));
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("trip.dragon_realms." + key, with);
    }

    private void take(TripNet.Offer offer) {
        this.offer = offer;
        this.came = System.currentTimeMillis();
        this.going.removeIf(id -> offer.hands().stream().noneMatch(h -> h.soul() == id && h.why().isEmpty()));
        this.pick(this.chosen != null ? this.chosen : last == null ? null : Harvest.of(last));
        this.sort();
    }

    private boolean open(Harvest.Good good) {
        return !this.offer.shut().contains(good.group().name());
    }

    private void pick(Harvest.@Nullable Good good) {
        if (good == null || !this.open(good)) good = Harvest.all().getFirst();
        this.chosen = good;
        last = good.id();
        int[] all = good.amounts();
        int want = MUCH.getOrDefault(good.id(), all[Math.min(2, all.length - 1)]);
        this.much = all[0];
        for (int n : all) if (n <= want) this.much = n;
    }

    // ---- the list

    private static String plain(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    /** Titles of groups and rows of up to so many things. */
    private void sort() {
        this.rows.clear();
        String want = this.search == null ? "" : plain(this.search.getValue().trim());
        int across = this.across();
        for (Harvest.Group group : Harvest.Group.values()) {
            if (this.offer.shut().contains(group.name())) continue;
            List<Harvest.Good> all = new ArrayList<>();
            for (Harvest.Good good : Harvest.all()) if (good.group() == group && (want.isEmpty() || plain(icon(good).getHoverName().getString()).contains(want) || plain(group.title().getString()).contains(want))) all.add(good);
            if (all.isEmpty()) continue;
            this.rows.add(group);
            for (int i = 0; i < all.size(); i += across) this.rows.add(List.copyOf(all.subList(i, Math.min(all.size(), i + across))));
        }
        this.down = Math.clamp(this.down, 0, this.most());
    }

    private static ItemStack icon(Harvest.Good good) {
        return ICONS.computeIfAbsent(good.id(), _ -> new ItemStack(good.item()));
    }

    private int listWide() {
        return this.wide - 158;
    }

    private int across() {
        return Math.max(6, (this.listWide() - 5) / CELL);
    }

    private static int tall(Object row) {
        return row instanceof Harvest.Group ? 13 : CELL;
    }

    private int listTop() {
        return this.y0 + 38;
    }

    private int listHigh() {
        return this.high - 38 - 9;
    }

    private int whole() {
        return this.rows.stream().mapToInt(ExpeditionScreen::tall).sum();
    }

    private int most() {
        return Math.max(0, this.whole() - this.listHigh());
    }

    private Harvest.@Nullable Good at(double mx, double my) {
        int x = this.x0 + 9, y = this.listTop() - this.down;
        if (my < this.listTop() || my >= this.listTop() + this.listHigh()) return null;
        for (Object row : this.rows) {
            if (row instanceof List<?> goods && my >= y && my < y + CELL) {
                int i = (int) Math.floor((mx - x) / CELL);
                return i >= 0 && i < goods.size() ? (Harvest.Good) goods.get(i) : null;
            }
            y += tall(row);
        }
        return null;
    }

    // ---- where everything is

    @Override
    protected void init() {
        this.wide = Math.min(384, this.width - 8);
        this.high = Math.min(228, this.height - 8);
        this.x0 = (this.width - this.wide) / 2;
        this.y0 = (this.height - this.high) / 2;
        String was = this.search == null ? "" : this.search.getValue();
        this.search = new EditBox(this.font, this.x0 + 13, this.y0 + 24, this.listWide() - 14, 10, text("search"));
        this.search.setBordered(false);
        this.search.setTextColor(0xFFE9E0CE);
        this.search.setMaxLength(24);
        this.search.setValue(was);
        this.search.setResponder(_ -> this.sort());
        this.addRenderableWidget(this.search);
        int rx = this.x0 + this.wide - 146, by = this.y0 + this.high - 24;
        this.go = this.addRenderableWidget(new Press(rx, by, 90, 17, text("go"), this::send));
        this.addRenderableWidget(new Press(rx + 93, by, 44, 17, text("shut"), this::onClose));
        this.back = this.addRenderableWidget(new Press(rx, by, 90, 17, text("recall"), this::send));
        this.back.setVisible(false);
        this.sort();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        this.age++;
        // the band goes on with its life meanwhile
        if (this.age % 40 == 0) open(0);
        this.go.active = this.can() == null;
        this.go.setMessage(text(this.going.size() == 1 ? "go.one" : "go"));
    }

    private void say(Component what) {
        this.said = what;
        this.sayUntil = this.age + 90;
    }

    // ---- how long

    private List<TripNet.Hand> hands() {
        return this.offer.hands().stream().filter(h -> this.going.contains(h.soul())).toList();
    }

    private double minutes(int much, boolean fed) {
        Harvest.Good good = this.chosen;
        return good == null ? 0 : Harvest.minutes(good, much, this.hands().stream().map(h -> h.worker(good)).toList(), this.offer.tired().getOrDefault(good.id(), 0F), fed);
    }

    private boolean fed(int much) {
        int need = Harvest.food(this.minutes(much, false));
        return this.hands().stream().allMatch(h -> h.food() >= need);
    }

    /** Why they cannot go like this, or null. */
    @Nullable
    private Component can() {
        if (this.chosen == null) return text("not.what");
        if (this.going.isEmpty()) return text("not.nobody");
        return this.minutes(this.much, this.fed(this.much)) > Harvest.MOST ? text("not.long") : null;
    }

    private void send() {
        Component not = this.can();
        if (not != null || this.chosen == null) {
            if (not != null) this.say(not);
            return;
        }
        MUCH.put(this.chosen.id(), this.much);
        ClientPacketDistributor.sendToServer(new TripNet.Go(this.chosen.id(), this.much, List.copyOf(this.going), home && this.hands().stream().anyMatch(TripNet.Hand::house)));
    }

    // ---- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fill(0, 0, this.width, this.height, 0x70080604);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int mx = g.mouseX(), my = g.mouseY();
        Ui.panel(g, this.x0, this.y0, this.wide, this.high, false);
        Ui.title(g, this.title, this.x0 + 9 + this.listWide() / 2F, this.y0 + 8, 1.05F, Ui.GOLD);
        // to look for something
        g.fill(this.x0 + 9, this.y0 + 21, this.x0 + 9 + this.listWide(), this.y0 + 35, WELL);
        g.outline(this.x0 + 9, this.y0 + 21, this.listWide(), 14, this.search.isFocused() ? 0xFFB08A48 : LINE);
        if (this.search.getValue().isEmpty() && !this.search.isFocused()) Ui.small(g, text("search"), this.x0 + 14, this.y0 + 25, Ui.DIM);
        Harvest.Good over = this.at(mx, my);
        this.list(g, over);
        this.side(g, mx, my);
        super.extractRenderState(g);
        if (over != null) {
            List<Component> lines = new ArrayList<>(List.of(icon(over).getHoverName().copy().withColor(0xE8C878)));
            float tired = this.offer.tired().getOrDefault(over.id(), 0F);
            if (tired >= 0.05F) lines.add(text("tired", Math.round(tired * 100)).withColor(0xE8B070));
            g.setTooltipForNextFrame(this.font, Ui.tooltip(lines.toArray(Component[]::new)), mx, my);
        }
    }

    private void list(GuiGraphicsExtractor g, Harvest.@Nullable Good over) {
        int x = this.x0 + 9, top = this.listTop(), y = top - this.down;
        g.enableScissor(x, top, x + this.listWide(), top + this.listHigh());
        for (Object row : this.rows) {
            if (y + tall(row) > top && y < top + this.listHigh()) {
                if (row instanceof Harvest.Group group) Ui.small(g, group.title(), x + 1, y + 5, 0xFFC8B078);
                else if (row instanceof List<?> goods) for (int i = 0; i < goods.size(); i++) {
                    Harvest.Good good = (Harvest.Good) goods.get(i);
                    int cx = x + i * CELL;
                    boolean on = good == this.chosen;
                    g.fill(cx, y, cx + CELL - 2, y + CELL - 2, on ? 0xFF5A4018 : good == over ? 0xFF3A2C1A : WELL);
                    g.outline(cx, y, CELL - 2, CELL - 2, on ? 0xFFF0C860 : good == over ? 0xFFB08A48 : 0xFF4A3A24);
                    g.fakeItem(icon(good), cx + 1, y + 1);
                }
            }
            y += tall(row);
        }
        g.disableScissor();
        if (this.rows.isEmpty()) Ui.wrapped(g, text("nothing"), x + 4, top + 8, this.listWide() - 8, Ui.DIM);
        if (this.most() > 0) {
            int all = this.listHigh(), bar = all * all / this.whole(), at = top + (all - bar) * this.down / this.most();
            g.fill(x + this.listWide() - 2, at, x + this.listWide() - 1, at + bar, 0xFFB08A48);
        }
    }

    private int rx() {
        return this.x0 + this.wide - 146;
    }

    private int facesTop() {
        return this.y0 + 68;
    }

    /** What has been chosen, how much of it, who goes, and how long it takes. */
    private void side(GuiGraphicsExtractor g, int mx, int my) {
        int x = this.rx(), y = this.y0 + 8;
        Harvest.Good good = this.chosen;
        if (good == null) return;
        g.fill(x - 6, y, x - 5, this.y0 + this.high - 10, 0x406A5230);
        g.fakeItem(icon(good), x, y);
        Ui.fittedLeft(g, icon(good).getHoverName(), x + 20, y + 5, 116, Ui.GOLD);
        // how much
        int[] all = good.amounts();
        int w = 137 / all.length;
        for (int i = 0; i < all.length; i++) {
            int cx = x + i * w;
            boolean on = all[i] == this.much, over = mx >= cx && mx < cx + w - 2 && my >= y + 21 && my < y + 35, far = !this.going.isEmpty() && this.minutes(all[i], this.fed(all[i])) > Harvest.MOST;
            g.fill(cx, y + 21, cx + w - 2, y + 35, on ? 0xFF5A4018 : WELL);
            g.outline(cx, y + 21, w - 2, 14, on ? 0xFFF0C860 : over ? 0xFFB08A48 : 0xFF4A3A24);
            Ui.fitted(g, Component.literal(String.valueOf(all[i])), cx + (w - 2) / 2F, y + 25, w - 6, far ? 0xFF7A6A58 : on ? 0xFFFFF4D0 : Ui.PALE);
            if (over && far) g.setTooltipForNextFrame(this.font, Ui.tooltip(text("not.long")), mx, my);
        }
        // who
        Ui.small(g, text("who"), x, this.facesTop() - 11, Ui.DIM);
        List<TripNet.Hand> hands = this.offer.hands();
        for (int i = 0; i < hands.size(); i++) this.face(g, hands.get(i), x + i % 2 * 69, this.facesTop() + i / 2 * 23, mx, my);
        if (hands.isEmpty()) Ui.wrapped(g, text("not.nobody"), x, this.facesTop(), 137, Ui.DIM);
        // and how long: large and clear
        int ty = this.facesTop() + Math.max(1, (hands.size() + 1) / 2) * 23 + 4;
        g.fill(x, ty - 2, x + 137, ty - 1, 0x406A5230);
        Component not = this.can();
        if (this.going.isEmpty()) {
            Ui.wrapped(g, text("pick"), x, ty + 6, 137, Ui.DIM);
            return;
        }
        boolean fed = this.fed(this.much);
        double minutes = this.minutes(this.much, fed);
        Component time = not != null ? text("not.long") : this.going.size() > 1 ? text("time.many", Math.round(Math.ceil(minutes))) : text("time", Math.round(Math.ceil(minutes)));
        float wide = this.font.width(Ui.serif(time)), size = Math.min(1.15F, 137 / wide);
        Ui.scaled(g, Ui.serif(time).getVisualOrderText(), x, ty + 5, size, not != null ? Ui.BAD : 0xFFFFE9A8);
        int line = ty + 19;
        List<Harvest.Worker> workers = this.hands().stream().map(h -> h.worker(good)).toList();
        float risk = Harvest.risk(good, workers);
        int danger = Harvest.danger(risk);
        line = Ui.wrapped(g, text("danger." + danger), x, line, 137, new int[]{0xFF8AD87A, 0xFFC8D07A, 0xFFE8B060, 0xFFE87A5A}[danger]) + 2;
        line = Ui.wrapped(g, this.hint(good, workers, fed, minutes), x, line, 137, 0xFFB0A088);
        if (this.hands().stream().anyMatch(TripNet.Hand::house)) {
            int hy = this.y0 + this.high - 37;
            boolean over = mx >= x && mx < x + 137 && my >= hy && my < hy + 10;
            PackScreen.sw(g, x, hy, home, over);
            Ui.fittedLeft(g, text("home.switch"), x + 21, hy + 1, 116, over ? 0xFFFFF0C8 : Ui.PALE);
        }
        if (this.said != null && this.age < this.sayUntil) {
            int sy = this.y0 + this.high - 48;
            g.fill(x - 2, sy - 2, x + 139, sy + 9, 0xE0201410);
            Ui.fittedLeft(g, this.said, x, sy, 137, Ui.BAD);
        }
    }

    /** The one thing that would help most. */
    private Component hint(Harvest.Good good, List<Harvest.Worker> workers, boolean fed, double minutes) {
        float tired = this.offer.tired().getOrDefault(good.id(), 0F);
        if (tired >= 0.25F) return text("hint.tired");
        if (good.tool() != Harvest.Tool.NONE && good.tool() != Harvest.Tool.ROD && workers.stream().anyMatch(w -> w.tool() < 3)) return text("hint.tool." + good.tool().name().toLowerCase(Locale.ROOT));
        if (!fed) return text("hint.food", Harvest.food(minutes));
        if (workers.stream().allMatch(w -> w.skill() < 12)) return text("hint.craft." + good.craft().id());
        return workers.size() == 1 && this.offer.hands().size() > 1 ? text("hint.more") : text("hint.level");
    }

    private void face(GuiGraphicsExtractor g, TripNet.Hand h, int x, int y, int mx, int my) {
        BondNet.Mate m = BondClient.everybody().stream().filter(o -> o.soul() == h.soul()).findFirst().orElse(null);
        if (m == null) return;
        boolean on = this.going.contains(h.soul()), away = !h.what().isEmpty(), can = h.why().isEmpty(), over = mx >= x && mx < x + 67 && my >= y && my < y + 21;
        g.fill(x, y, x + 67, y + 21, on ? 0x605A4018 : 0x50100C0C);
        g.outline(x, y, 67, 21, on ? 0xFFF0C860 : over && (can || away) ? 0xFFB08A48 : 0xFF4A3A24);
        BondClient.face(g, m, x + 3, y + 3, 15);
        Ui.fittedLeft(g, Component.literal(m.name()), x + 21, y + 4, 44, can || away ? Ui.PALE : 0xFF7A7264);
        int left = Math.max(0, h.left() - (int) ((System.currentTimeMillis() - this.came) / 1000));
        Component under = away ? Component.literal(BondClient.clock(left)) : can ? Ui.text("lv", h.level()) : text("no." + h.why());
        Ui.fittedLeft(g, under, x + 21, y + 12, 44, away ? 0xFF9AC8E8 : can ? Ui.DIM : 0xFFB07A6A);
        if (!over) return;
        List<Component> lines = new ArrayList<>(List.of(Component.literal(m.name()).withColor(0xE8C878)));
        if (away) {
            Harvest.Good good = Harvest.of(h.what());
            if (good != null) lines.add(text("away", h.much(), icon(good).getHoverName(), BondClient.clock(left)));
            lines.add(text("away.recall").withColor(0x9A9082));
        } else if (!can) lines.add(text("not." + h.why()));
        else if (this.chosen != null) {
            Harvest.Worker w = h.worker(this.chosen);
            lines.add(text("worker", this.chosen.craft().title(), w.skill()));
            if (this.chosen.tool() != Harvest.Tool.NONE) lines.add(text("tool." + Math.min(2, w.tool() < 2 ? 0 : w.tool() < 4 ? 1 : 2)).withColor(0x9A9082));
        }
        g.setTooltipForNextFrame(this.font, Ui.tooltip(lines.toArray(Component[]::new)), mx, my);
    }

    // ---- hands

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        double mx = event.x(), my = event.y();
        Harvest.Good good = this.at(mx, my);
        if (good != null) {
            Ui.click(1.2F);
            this.pick(good);
            return true;
        }
        int x = this.rx(), y = this.y0 + 29;
        if (this.chosen != null && my >= y && my < y + 14 && mx >= x) {
            int[] all = this.chosen.amounts();
            int i = (int) ((mx - x) / (137 / all.length));
            if (i < all.length) {
                Ui.click(1.2F);
                this.much = all[i];
                MUCH.put(this.chosen.id(), this.much);
                return true;
            }
        }
        for (int i = 0; i < this.offer.hands().size(); i++) {
            int fx = x + i % 2 * 69, fy = this.facesTop() + i / 2 * 23;
            if (mx < fx || mx >= fx + 67 || my < fy || my >= fy + 21) continue;
            TripNet.Hand h = this.offer.hands().get(i);
            if (!h.what().isEmpty()) {
                Ui.click(0.9F);
                ClientPacketDistributor.sendToServer(new TripNet.Recall(h.soul()));
            } else if (h.why().isEmpty()) {
                Ui.click(this.going.contains(h.soul()) ? 0.9F : 1.3F);
                if (!this.going.remove(h.soul())) this.going.add(h.soul());
            } else this.say(text("not." + h.why()));
            return true;
        }
        int hy = this.y0 + this.high - 37;
        if (mx >= x && mx < x + 137 && my >= hy && my < hy + 10 && this.hands().stream().anyMatch(TripNet.Hand::house)) {
            home = !home;
            Ui.click(home ? 1.3F : 0.9F);
            return true;
        }
        return super.mouseClicked(event, twice);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        this.down = Math.clamp(this.down - (int) Math.signum(scrollY) * CELL, 0, this.most());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN && this.can() == null) {
            this.send();
            return true;
        }
        return super.keyPressed(event);
    }
}
