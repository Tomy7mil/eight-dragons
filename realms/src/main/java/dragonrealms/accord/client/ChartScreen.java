package dragonrealms.accord.client;

import dragonheroes.Race;
import dragonheroes.client.Press;
import dragonheroes.client.Ui;
import dragonrealms.DragonRealms;
import dragonrealms.accord.Accords;
import dragonrealms.accord.Chart;
import dragonrealms.accord.Reason;
import dragonrealms.crime.client.Paths;
import dragonrealms.map.client.Canvas;
import dragonrealms.map.client.Labels;
import dragonrealms.map.client.MapData;
import dragonrealms.map.client.MapScreen;
import dragonrealms.map.client.Tabs;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Livelihood;
import dragonrealms.roam.Purpose;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** The chart of the realms: where they are, who gets on with whom, and what each one lives from and is waiting for. */
public final class ChartScreen extends Screen implements com.iafenvoy.iceandfire.client.HubPage {
    private static final int TOP = 26, SIDE = 168, INK = 0xFF3A2616;
    private static String chosen = "";
    @Nullable
    private final Screen back;
    private Chart chart;
    private int left, top, wide, high, size, age, scroll, most;
    private final Canvas canvas = new Canvas(0.8, 60);
    /** all places in a list, or what there is to say of the chosen one */
    private boolean all;

    public ChartScreen(Chart chart, @Nullable Screen back) {
        super(text("chart"));
        this.chart = chart;
        this.back = back;
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("accord." + DragonRealms.ID + "." + key, with);
    }

    private static Identifier art(String name) {
        return DragonRealms.id("textures/gui/accord/" + name + ".png");
    }

    void hear(Chart chart) {
        if (chart.spots().stream().filter(s -> s.kind() == Kind.KINGDOM.ordinal()).count() != this.chart.spots().stream().filter(s -> s.kind() == Kind.KINGDOM.ordinal()).count()) this.measured = false;
        this.chart = chart;
        this.rebuildWidgets();
    }

    @Override
    public String hub() {
        return "map";
    }

    @Override
    protected void init() {
        this.wide = Math.min(this.width - 6, 680);
        this.high = Math.min(this.height - dragonheroes.client.Hub.HIGH - 4, 420);
        this.left = (this.width - this.wide) / 2;
        this.top = Math.max(dragonheroes.client.Hub.HIGH + 2, (this.height - this.high) / 2);
        this.size = this.wide - 24 - SIDE;
        this.canvas.place(this.left + 10, this.top + TOP, this.size, this.high());
        if (this.spot(chosen) < 0) {
            int near = this.nearest(this.mx(), this.mz());
            chosen = near < 0 ? "" : key(this.chart.spots().get(near));
        }
        if (!this.measured) this.measure();
        for (Press p : Tabs.make(this.left + 10, this.top + 7, Tabs.REALMS)) this.addRenderableWidget(p);
        this.addRenderableWidget(new Press(this.left + this.wide - 10 - SIDE, this.top + 7, SIDE, 15, Tabs.text("all"), () -> {
            this.all = !this.all;
            this.scroll = 0;
            this.rebuildWidgets();
        }).chosen(() -> this.all));
        int i = this.spot(chosen);
        if (i >= 0 && !this.all) {
            Chart.Spot s = this.chart.spots().get(i);
            this.addRenderableWidget(new Press(this.left + this.wide - 72, this.top + this.high - 25, 62, 15, Component.translatable("quest." + DragonRealms.ID + ".guide"), () -> {
                Paths.lead(s.x() + 0.5, s.y() + 1, s.z() + 0.5, Component.literal(s.name()));
                if (Paths.leads(s.x() + 0.5, s.z() + 0.5)) this.minecraft.gui.setScreen(null);
            }).chosen(() -> Paths.leads(s.x() + 0.5, s.z() + 0.5)));
        }
    }

    /** two places may have the same name */
    private static String key(Chart.Spot s) {
        return s.x() + " " + s.z();
    }

    private int spot(String key) {
        for (int i = 0; i < this.chart.spots().size(); i++) if (key(this.chart.spots().get(i)).equals(key)) return i;
        return -1;
    }

    private int nearest(double x, double z) {
        int best = -1;
        double far = Double.MAX_VALUE;
        for (int i = 0; i < this.chart.spots().size(); i++) {
            Chart.Spot s = this.chart.spots().get(i);
            double d = Math.hypot(s.x() - x, s.z() - z);
            if (d < far) {
                far = d;
                best = i;
            }
        }
        return best;
    }

    /** So that the chosen one is on the paper with all that it has to do with. The wheel and the hand do the rest. */
    private void measure() {
        int at = this.spot(chosen);
        if (at < 0) return;
        Chart.Spot mine = this.chart.spots().get(at);
        double x0 = mine.x(), z0 = mine.z(), x1 = x0, z1 = z0;
        for (Chart.Line l : this.chart.lines()) if (l.a() == at || l.b() == at) {
            Chart.Spot s = this.chart.spots().get(l.a() == at ? l.b() : l.a());
            x0 = Math.min(x0, s.x());
            x1 = Math.max(x1, s.x());
            z0 = Math.min(z0, s.z());
            z1 = Math.max(z1, s.z());
        }
        // the next capital, to which all signs point, is on it too
        Chart.Spot crown = this.chart.spots().stream().filter(s -> s.kind() == Kind.KINGDOM.ordinal()).min(Comparator.comparingDouble(s -> Math.hypot(s.x() - mine.x(), s.z() - mine.z()))).orElse(null);
        if (crown != null) {
            x0 = Math.min(x0, crown.x());
            x1 = Math.max(x1, crown.x());
            z0 = Math.min(z0, crown.z());
            z1 = Math.max(z1, crown.z());
        }
        this.canvas.look((x0 + x1) / 2, (z0 + z1) / 2, 0);
        this.canvas.scale(Math.max(Math.max(700, x1 - x0) / (this.size * 0.76), Math.max(500, z1 - z0) / (this.high() * 0.7)));
        this.measured = true;
    }

    private boolean measured;

    private boolean paper(double x, double y) {
        return this.canvas.has(x, y);
    }

    /** Whether something there is on the paper and not on its burnt edge. */
    private boolean on(float x, float y) {
        return this.canvas.on(x, y, 11);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!this.paper(event.x(), event.y())) return super.mouseDragged(event, dx, dy);
        this.canvas.drag(dx, dy);
        return true;
    }

    private int wide(Chart.Spot s) {
        Kind kind = Kind.values()[s.kind() % Kind.values().length];
        int n = kind == Kind.KINGDOM ? 30 : kind == Kind.CITY ? 26 : kind == Kind.TOWN ? 24 : 20;
        // from far away there would be nothing but houses
        return Math.round(n * (this.canvas.scale() < 5 ? 1 : this.canvas.scale() < 9 ? 0.85F : this.canvas.scale() < 16 ? 0.7F : 0.6F));
    }

    /** by place: where its name is written, or null: whose name does not fit goes without until one looks closer */
    private float[][] names = {};

    private void names() {
        int many = this.chart.spots().size(), mine = this.spot(chosen);
        this.names = new float[many][];
        Labels labels = new Labels(this.left + 16, this.top + TOP + 6, this.left + 4 + this.size, this.top + TOP + this.high() - 6);
        List<Integer> order = new ArrayList<>();
        labels.block(this.left + 16, this.top + TOP + this.high() - 48, 42, 42);
        // what is written at the rim keeps its place
        for (int i = 0; i < many; i++) if (this.rim(i, mine) instanceof float[] at) labels.block(at[0] - 2, at[1] - 2, at[2] + 4, 11);
        for (int i = 0; i < many; i++) {
            Chart.Spot s = this.chart.spots().get(i);
            if (!this.on(this.px(s.x()), this.py(s.z()))) continue;
            float n = wide(s) * 0.7F;
            labels.block(this.px(s.x()) - n / 2, this.py(s.z()) - n / 2, n, n);
            order.add(i);
        }
        // the chosen one first, then the large ones and those that are really known
        order.sort(Comparator.comparingInt(i -> i == mine ? 0 : this.chart.spots().get(i).kind() == Kind.KINGDOM.ordinal() ? 1 : this.chart.spots().get(i).met() ? 2 : 3));
        for (int i : order) {
            Chart.Spot s = this.chart.spots().get(i);
            this.names[i] = labels.place(this.px(s.x()), this.py(s.z()), wide(s) * 0.86F, this.font.width(s.name()) * 0.75F, i == mine);
        }
    }

    private float px(double x) {
        return this.canvas.px(x);
    }

    private float py(double z) {
        return this.canvas.py(z);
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
        String world = "minecraft:overworld";
        if (this.age++ % 40 == 0) MapData.look(world);
        if (this.age % 4 == 0) MapData.want(world, this.canvas.cx, this.canvas.cz, Math.hypot(this.size, this.high()) / 2 * this.canvas.scale() + 800, this.age);
    }

    private int over(double mx, double my) {
        if (!this.paper(mx, my)) return -1;
        int best = -1;
        double far = 13;
        for (int i = 0; i < this.chart.spots().size(); i++) {
            Chart.Spot s = this.chart.spots().get(i);
            double d = Math.hypot(this.px(s.x()) - mx, this.py(s.z()) - my);
            if (d < far && this.on(this.px(s.x()), this.py(s.z()))) {
                far = d;
                best = i;
            }
        }
        return best;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        int i = this.over(event.x(), event.y());
        if (i >= 0) {
            chosen = key(this.chart.spots().get(i));
            this.scroll = 0;
            Ui.click(1.2F);
            this.rebuildWidgets();
            return true;
        }
        int row = this.row(event.x(), event.y());
        if (row >= 0) {
            Chart.Spot s = this.chart.spots().get(row);
            chosen = key(s);
            this.all = false;
            this.scroll = 0;
            this.canvas.look(s.x(), s.z(), 0);
            Ui.click(1.2F);
            this.rebuildWidgets();
            return true;
        }
        return super.mouseClicked(event, twice);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if (dragonrealms.crime.client.MapKey.is(event) || this.minecraft.options.keyInventory.matches(event)) {
            this.minecraft.gui.setScreen(null);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double across, double down) {
        if (this.paper(x, y) && down != 0) {
            this.canvas.zoom(x, y, Math.signum(down));
            return true;
        }
        this.scroll = Math.clamp(this.scroll - (int) Math.signum(down), 0, Math.max(0, this.most));
        return true;
    }

    // ---- drawing

    /** Ink on paper throws no shadow. */
    private void ink(GuiGraphicsExtractor g, Component text, float x, float y, float scale, int color) {
        MapScreen.ink(g, this.font, text, x, y, scale, color);
    }

    @Override
    public void removed() {
        this.canvas.close();
        super.removed();
    }

    private int high() {
        return this.high - TOP - 9;
    }

    /** Large places that are not on what one sees of the paper: their name at the rim, on the side where they are. */
    private void beyond(GuiGraphicsExtractor g, int at) {
        for (int i = 0; i < this.chart.spots().size(); i++) {
            float[] to = this.rim(i, at);
            if (to == null) continue;
            Chart.Spot s = this.chart.spots().get(i);
            MapScreen.arrow(g, this.canvas, this.px(s.x()), this.py(s.z()), 0, 0xFFC8902C, false);
            this.ink(g, Component.literal(s.name()), to[0], to[1], 0.75F, i == at ? 0xFF8A1E10 : INK);
        }
    }

    /** Where the name of a large place is written that is not on the paper, and how wide it is; or null. */
    private float @Nullable [] rim(int i, int at) {
        Chart.Spot s = this.chart.spots().get(i);
        float x = this.px(s.x()), y = this.py(s.z());
        if (i != at && s.kind() != Kind.KINGDOM.ordinal() || this.canvas.on(x, y, 6)) return null;
        float w = this.font.width(s.name()) * 0.75F, x0 = this.left + 10, y0 = this.top + TOP, cx = Math.clamp(x, x0 + 14, x0 + this.size - 14), cy = Math.clamp(y, y0 + 14, y0 + this.high() - 14);
        return new float[]{Math.clamp(cx - w / 2, x0 + 18, x0 + this.size - 18 - w), cy > y0 + this.high() / 2F ? cy - 13 : cy + 7, w};
    }

    // ---- all of them, one under the other

    private static final int ROW = 17;

    private List<Integer> near() {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < this.chart.spots().size(); i++) order.add(i);
        double x = this.mx(), z = this.mz();
        order.sort(Comparator.comparingDouble(i -> Math.hypot(this.chart.spots().get(i).x() - x, this.chart.spots().get(i).z() - z)));
        return order;
    }

    private int row(double mx, double my) {
        int x = this.left + 10 + this.size + 8, y = this.top + TOP + 2;
        if (!this.all && this.spot(chosen) >= 0 || mx < x || mx > x + SIDE || my < y) return -1;
        int i = this.scroll + (int) ((my - y) / ROW);
        List<Integer> order = this.near();
        return i < order.size() && y + (i - this.scroll + 1) * ROW <= this.top + this.high - 9 ? order.get(i) : -1;
    }

    private void list(GuiGraphicsExtractor g, int x, int y, int w) {
        List<Integer> order = this.near();
        int over = this.row(g.mouseX(), g.mouseY()), shown = 0;
        y += 2;
        for (int k = this.scroll; k < order.size() && y + (shown + 1) * ROW <= this.top + this.high - 9; k++, shown++) {
            Chart.Spot s = this.chart.spots().get(order.get(k));
            int at = y + shown * ROW;
            if (order.get(k) == over) g.fill(x - 2, at, x + w, at + ROW - 1, 0x30FFD890);
            Ui.picture(g, MapScreen.house(s.kind()), x, at + 1, 14, 14, s.met() ? 0xFFFFFFFF : 0xA0FFFFFF);
            Ui.fittedLeft(g, Component.literal(s.name()), x + 18, at + 1, w - 20, s.met() ? Ui.PALE : 0xFFB8AE98);
            Component where = Component.empty().append(Component.translatable("law." + DragonRealms.ID + ".kind." + Kind.values()[s.kind() % Kind.values().length].id())).append(" · ").append(this.where(s));
            Ui.scaled(g, where.getVisualOrderText(), x + 18, at + 9, Math.min(0.62F, (w - 20F) / this.font.width(where)), Ui.DIM);
        }
        this.most = Math.max(0, order.size() - shown);
        if (this.most > 0) {
            int h = this.top + this.high - 9 - y, len = Math.max(8, h * shown / order.size());
            g.fill(x + w + 2, y, x + w + 3, y + h, 0x40FFFFFF);
            g.fill(x + w + 2, y + (h - len) * this.scroll / this.most, x + w + 3, y + (h - len) * this.scroll / this.most + len, Ui.GOLD);
        }
    }

    /** Where one is in the world of the living: a step in the Nether is eight of them. */
    private double mx() {
        return this.minecraft.player.getX() * (MapData.here().equals("minecraft:the_nether") ? 8 : 1);
    }

    private double mz() {
        return this.minecraft.player.getZ() * (MapData.here().equals("minecraft:the_nether") ? 8 : 1);
    }

    /** "To the north, some 400 paces away" */
    private Component where(Chart.Spot s) {
        double dx = s.x() - this.mx(), dz = s.z() - this.mz(), far = Math.hypot(dx, dz);
        return far < 40 ? text("chart.here") : Component.translatable("people.dragon_realms.hint.where", Component.translatable("people.dragon_realms.hint.side." + Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dx, -dz)) / 45), 8)), Math.round(far / 10) * 10);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        Ui.panel(g, this.left, this.top, this.wide, this.high, false);
        int x = this.left + 10, y = this.top + TOP;
        String world = "minecraft:overworld";
        List<float[]> clear = new ArrayList<>();
        for (Chart.Spot s : this.chart.spots()) clear.add(new float[]{s.x(), s.z(), wide(s) + 5});
        this.canvas.show(MapData.land(world, clear), MapData.stamp(world) * 31 + clear.size());
        this.canvas.draw(g);
        this.names();
        g.enableScissor(x, y, x + this.size, y + this.high());
        if (this.chart.spots().isEmpty()) {
            Ui.wrapped(g, text("chart.empty"), x + 20, y + this.high() / 2 - 10, this.size - 40, INK);
            g.disableScissor();
            this.canvas.rim(g);
            return;
        }
        int at = this.spot(chosen);
        for (Chart.Line line : this.chart.lines()) this.line(g, line, at);
        for (Chart.Way way : this.chart.ways()) this.way(g, way);
        for (int i = 0; i < this.chart.spots().size(); i++) if (i != at) this.place(g, i, false);
        if (at >= 0) this.place(g, at, true);
        this.player(g);
        g.disableScissor();
        this.canvas.rim(g);
        this.beyond(g, at);
        Ui.picture(g, DragonRealms.id("textures/gui/map/rose.png"), x + 7, y + this.high() - 47, 40, 40, 0xE8FFFFFF);
        int hover = this.over(g.mouseX(), g.mouseY());
        if (hover >= 0) {
            Chart.Spot s = this.chart.spots().get(hover);
            g.setTooltipForNextFrame(this.font, Ui.tooltip(Component.literal(s.name()).withColor(Ui.GOLD & 0xFFFFFF), Component.translatable("law." + DragonRealms.ID + ".kind." + Kind.values()[s.kind() % Kind.values().length].id()), this.where(s)), g.mouseX(), g.mouseY());
        }
        if (this.all || at < 0) this.list(g, x + this.size + 8, y, SIDE - 2);
        else this.about(g, at, x + this.size + 8, y + 1, SIDE - 4);
    }

    /** From one to another, straight, in short strokes if there is something wrong with it. */
    private void stroke(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float w, int color, int dash, int gap) {
        float len = (float) Math.hypot(x1 - x0, y1 - y0);
        g.pose().pushMatrix();
        g.pose().translate(x0, y0);
        g.pose().rotate((float) Math.atan2(y1 - y0, x1 - x0));
        // finer than a point of the screen
        g.pose().scale(0.5F, 0.5F);
        int n = Math.round(len * 2), h = Math.max(1, Math.round(w * 2));
        for (int i = 0; i < n; i += dash + gap) g.fill(i, -h / 2, Math.min(n, i + dash), -h / 2 + h, color);
        g.pose().popMatrix();
    }

    private void line(GuiGraphicsExtractor g, Chart.Line line, int at) {
        Chart.Spot a = this.chart.spots().get(line.a()), b = this.chart.spots().get(line.b());
        Accords.State state = Accords.State.values()[line.state()];
        boolean mine = line.a() == at || line.b() == at;
        float x0 = this.px(a.x()), y0 = this.py(a.z()), x1 = this.px(b.x()), y1 = this.py(b.z());
        boolean whole = this.on(x0, y0) && this.on(x1, y1);
        if (!whole) {
            float[] cut = this.cut(x0, y0, x1, y1);
            if (cut == null) return;
            x0 = cut[0];
            y0 = cut[1];
            x1 = cut[2];
            y1 = cut[3];
        }
        int alpha = mine ? 0xFF000000 : 0x90000000;
        int dark = switch (state) {
            case ALLY -> 0x2F7A3C;
            case FRIEND -> 0x5E8F3E;
            case NEUTRAL -> 0x7A6244;
            case RIVAL -> 0xC0701E;
            case WAR -> 0xB02418;
            case TRUCE -> 0x3C6A9C;
        };
        switch (state) {
            case ALLY -> this.stroke(g, x0, y0, x1, y1, 1.5F, alpha | dark, 9999, 0);
            case FRIEND -> this.stroke(g, x0, y0, x1, y1, 1, alpha | dark, 9999, 0);
            case NEUTRAL -> {
                if (mine) this.stroke(g, x0, y0, x1, y1, 0.5F, 0x90000000 | dark, 3, 5);
            }
            case RIVAL -> this.stroke(g, x0, y0, x1, y1, 1, alpha | dark, 10, 6);
            case WAR -> this.stroke(g, x0, y0, x1, y1, 2, 0xFF000000 | dark, 14, 5);
            case TRUCE -> this.stroke(g, x0, y0, x1, y1, 1, alpha | dark, 5, 5);
        }
        if (state != Accords.State.WAR && state != Accords.State.TRUCE || !whole) return;
        int s = state == Accords.State.WAR ? 15 + Math.round(Mth.sin((this.age + g.partialTicks()) * 0.15F)) : 12;
        Ui.picture(g, art(state == Accords.State.WAR ? "swords" : "dove"), Math.round((x0 + x1) / 2 - s / 2F), Math.round((y0 + y1) / 2 - s / 2F), s, s, 0xFFFFFFFF);
    }

    /** The part of a line that is on the paper, or null. */
    private float @Nullable [] cut(float x0, float y0, float x1, float y1) {
        float a = 0, b = 1, dx = x1 - x0, dy = y1 - y0;
        float[][] sides = {{-dx, x0 - (this.left + 10)}, {dx, this.left + 10 + this.size - x0}, {-dy, y0 - (this.top + TOP)}, {dy, this.top + TOP + this.high() - y0}};
        for (float[] s : sides) {
            if (s[0] == 0) {
                if (s[1] < 0) return null;
                continue;
            }
            float t = s[1] / s[0];
            if (s[0] < 0) a = Math.max(a, t);
            else b = Math.min(b, t);
        }
        return a >= b ? null : new float[]{x0 + dx * a, y0 + dy * a, x0 + dx * b, y0 + dy * b};
    }

    /** Somebody on the road, who goes on while one looks. */
    private void way(GuiGraphicsExtractor g, Chart.Way way) {
        Chart.Spot a = this.chart.spots().get(way.from()), b = this.chart.spots().get(way.to());
        float t = 0.2F + 0.6F * (((this.age + g.partialTicks()) % 260) / 260F);
        float x = Mth.lerp(t, this.px(a.x()), this.px(b.x())), y = Mth.lerp(t, this.py(a.z()), this.py(b.z()));
        if (!this.on(x, y)) return;
        boolean war = Purpose.values()[way.purpose()] == Purpose.WAR;
        Ui.picture(g, art(war ? "swords" : "cart"), Math.round(x - 5), Math.round(y - 5), 10, 10, 0xE0FFFFFF);
    }

    private void place(GuiGraphicsExtractor g, int i, boolean at) {
        Chart.Spot s = this.chart.spots().get(i);
        Kind kind = Kind.values()[s.kind() % Kind.values().length];
        if (!this.on(this.px(s.x()), this.py(s.z()))) return;
        int x = Math.round(this.px(s.x())), y = Math.round(this.py(s.z())), n = wide(s);
        if (at) {
            int r = n / 2 + 4;
            Ui.picture(g, art("ring"), x - r, y - r, 2 * r, 2 * r, 0xFFFFFFFF);
        }
        Ui.picture(g, art(kind.id()), x - n / 2, y - n / 2, n, n, s.met() ? 0xFFFFFFFF : 0x78FFFFFF);
        Component name = Component.literal(s.name());
        if (this.names[i] != null) this.ink(g, name, this.names[i][0], this.names[i][1], 0.75F, at ? 0xFF8A1E10 : s.met() ? INK : 0xFF6A5236);
        if (s.loved()) this.ink(g, Component.literal("♥"), x + n / 2F - 3, y - n / 2F, 0.75F, 0xFFB02418);
    }

    private void player(GuiGraphicsExtractor g) {
        var player = this.minecraft.player;
        MapScreen.arrow(g, this.canvas, this.px(this.mx()), this.py(this.mz()), player.getYRot(), 0xFFE83020, !MapData.here().equals("minecraft:overworld"));
    }

    private static ItemStack thing(Livelihood of) {
        return new ItemStack(switch (of) {
            case FARMING -> Items.BREAD;
            case HERDING -> Items.LEATHER;
            case LUMBER -> Items.OAK_LOG;
            case MINING -> Items.IRON_INGOT;
            case CRAFT -> Items.BRICK;
            case TRADE -> Items.EMERALD;
            case HUNTING -> Items.ARROW;
            case HOLY -> Items.CANDLE;
            case ARMS -> Items.IRON_SWORD;
            case ARCANE -> Items.AMETHYST_SHARD;
        });
    }

    private void item(GuiGraphicsExtractor g, Livelihood of, int x, int y) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(0.625F, 0.625F);
        g.item(thing(of), 0, 0);
        g.pose().popMatrix();
    }

    static int step(int wealth) {
        return wealth < 22 ? 0 : wealth < 38 ? 1 : wealth < 62 ? 2 : wealth < 80 ? 3 : 4;
    }

    /** All about the chosen one. */
    private void about(GuiGraphicsExtractor g, int i, int x, int y, int w) {
        Chart.Spot s = this.chart.spots().get(i);
        Faith faith = Faith.values()[s.faith() % Faith.values().length];
        Kind kind = Kind.values()[s.kind() % Kind.values().length];
        Component name = Ui.serif(Component.literal(s.name()));
        float big = Math.min(1.1F, w / (float) this.font.width(name));
        Ui.scaled(g, name.getVisualOrderText(), x, y, big, 0xFF000000 | Ui.mix(faith.color, 0xFFFFFF, 0.35F));
        y += 11;
        Ui.fittedLeft(g, Component.translatable("law." + DragonRealms.ID + ".banner", Component.translatable("law." + DragonRealms.ID + ".kind." + kind.id()), Race.values()[s.race() % Race.values().length].title(), faith.title()), x, y, w, Ui.DIM);
        y += 8;
        Ui.fittedLeft(g, this.where(s), x, y, w, 0xFFC8B890);
        y += 9;
        Ui.divider(g, x, y, w);
        y += 9;
        int bar = x + 74, room = w - 74;
        Livelihood makes = Livelihood.values()[s.makes() % Livelihood.values().length];
        Ui.small(g, text("chart.lives"), x, y + 2, Ui.DIM);
        this.item(g, makes, bar - 1, y - 1);
        Ui.fittedLeft(g, makes.title(), bar + 12, y + 2, room - 12, Ui.PALE);
        y += 11;
        if (s.met()) {
            int step = step(s.wealth());
            Ui.small(g, text("wealth." + step), x, y + 1, step < 2 ? Ui.BAD : step > 2 ? Ui.GOOD : Ui.PALE);
            Ui.bar(g, bar, y + 1, room, 5, s.wealth() / 100F, step < 2 ? 0xC04A38 : step > 2 ? 0x6CB860 : 0xD0A850);
            y += 11;
            for (int k = 0; k < 2; k++) {
                Livelihood need = Livelihood.values()[s.needs().get(k) % Livelihood.values().length];
                int stock = s.stock().get(k);
                this.item(g, need, x, y - 2);
                Ui.fittedLeft(g, need.goods(), x + 12, y + 1, bar - x - 14, stock < 20 ? Ui.BAD : stock < 38 ? 0xFFE8B070 : Ui.DIM);
                Ui.bar(g, bar, y + 1, room, 5, stock / 100F, stock < 20 ? 0xC04A38 : stock < 38 ? 0xD08A40 : 0x8AA060);
                y += 11;
            }
            Ui.small(g, text("chart.you"), x, y + 1, Ui.DIM);
            int half = room / 2, middle = bar + half, to = Math.round(half * Math.min(1, Math.abs(s.regard()) / 100F));
            g.fill(bar, y + 3, bar + room, y + 5, 0xFF2A241C);
            g.fill(s.regard() < 0 ? middle - to : middle, y + 3, s.regard() < 0 ? middle : middle + to, y + 5, s.regard() < 0 ? Ui.BAD : Ui.GOOD);
            g.fill(middle, y + 1, middle + 1, y + 7, Ui.GOLD);
            y += 10;
            if (s.side() >= 0) y = Ui.wrapped(g, text("chart.side", this.chart.spots().get(s.side()).name()), x, y, w, 0xFFFFB060) + 1;
        } else y = Ui.wrapped(g, text("chart.hearsay"), x, y + 1, w, 0xFFC8B890) + 2;
        Ui.fitted(g, text("chart.neighbours"), x + w / 2F, y + 1, w, Ui.GOLD);
        y += 10;
        List<Chart.Line> mine = new ArrayList<>(this.chart.lines().stream().filter(l -> l.a() == i || l.b() == i).toList());
        mine.sort(Comparator.comparingInt((Chart.Line l) -> l.state() == Accords.State.WAR.ordinal() ? -200 : l.state() == Accords.State.TRUCE.ordinal() ? -150 : -Math.abs(l.value())));
        int bottom = this.top + this.high - 27, shown = 0;
        this.most = 0;
        if (mine.isEmpty()) Ui.wrapped(g, text("chart.alone"), x, y, w, Ui.DIM);
        for (int k = this.scroll; k < mine.size(); k++) {
            Chart.Line line = mine.get(k);
            Chart.Spot other = this.chart.spots().get(line.a() == i ? line.b() : line.a());
            Accords.State state = Accords.State.values()[line.state()];
            Component why = this.why(line, state, line.a() == i);
            int lines = Math.max(1, this.font.split(why, Math.round((w - 6) / Ui.SMALL)).size());
            if (y + 9 + lines * 8 > bottom + (shown == 0 ? 20 : 0)) {
                this.most = this.scroll + 1;
                Ui.small(g, text("chart.more", mine.size() - k), x, this.top + this.high - 19, Ui.GOLD);
                break;
            }
            g.fill(x - 1, y, x + 1, y + 7 + lines * 8, 0xFF000000 | state.color);
            Component is = state.title();
            float right = this.font.width(is) * Ui.SMALL;
            Ui.fittedLeft(g, Component.literal(other.name()), x + 4, y, w - right - 8, other.met() ? Ui.PALE : 0xFFB8AE98);
            Ui.smallRight(g, is, x + w, y, 0xFF000000 | state.color);
            Ui.wrapped(g, why, x + 4, y + 8, w - 6, Ui.DIM);
            y += 10 + lines * 8;
            shown++;
        }
        if (this.scroll > 0 && this.most == 0) this.most = this.scroll;
    }

    private static Component days(int many) {
        return many <= 1 ? text("day") : text("days", many);
    }

    private Component why(Chart.Line line, Accords.State state, boolean first) {
        if (state == Accords.State.WAR) {
            int score = first ? line.score() : -line.score();
            return text("chart.war." + (score > 0 ? "wins" : score < 0 ? "loses" : "even"), days(line.left()));
        }
        if (state == Accords.State.TRUCE) return text("chart.truce", days(line.left()));
        for (Chart.Told t : line.told()) {
            Reason reason = Reason.values()[t.reason() % Reason.values().length];
            if (reason.weight > 0 != line.value() >= 0) continue;
            return Component.empty().append(reason.text(t.who())).append(" · ").append(t.days() == 0 ? text("today") : t.days() == 1 ? text("yesterday") : text("ago", t.days()));
        }
        return text("chart.old." + state.name().toLowerCase(Locale.ROOT));
    }
}
