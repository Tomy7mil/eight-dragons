package dragonrealms.crime.client;

import dragonheroes.Race;
import dragonheroes.client.Press;
import dragonheroes.client.Ui;
import dragonrealms.DragonRealms;
import dragonrealms.build.Atlas;
import dragonrealms.crime.Errand;
import dragonrealms.crime.Errands;
import dragonrealms.crime.Payloads;
import dragonrealms.map.Ground;
import dragonrealms.map.client.Canvas;
import dragonrealms.map.client.Labels;
import dragonrealms.map.client.MapScreen;
import dragonrealms.map.client.PlanPainter;
import dragonrealms.map.client.Tabs;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Kind;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The board of a place, or its map in the hand: where everything is, what is allowed and what is asked for. */
final class PlanScreen extends Screen implements com.iafenvoy.iceandfire.client.HubPage {
    private enum Tab {
        MAP, ERRANDS, RULES
    }

    /** Something to go to. */
    private record Goal(String kind, int x, int z) {
    }

    /** in the order in which one looks for them */
    private static final List<String> ORDER = List.of("tavern", "temple", "market", "smithy", "food_shop", "cloth_shop", "hunt_shop", "mage_shop", "mage_tower", "town_hall", "university", "arena", "theatre", "baths", "stables", "palace", "barracks", "guardhouse", "prison", "mill", "mine", "lumber", "market_hall", "training_yard", "caravan_yard", "envoys", "hostel", "granary", "warehouse", "keep", "gate");
    private static final int TOP = 48, ROW = 34, SIDE = 134, LINE = 14;
    private final Canvas canvas = new Canvas(0.1, 3);
    @Nullable
    private PlanPainter painter;
    @Nullable
    private Atlas painted;
    private int stamp;
    private boolean placed;
    /** the kind of building under the pointer in the list */
    private String shown = "";
    private static Tab tab = Tab.MAP;

    private Payloads.Plan plan;
    private final Map<String, List<Goal>> goals = new LinkedHashMap<>();
    private int age, left, top, wide, high, first;

    PlanScreen(Payloads.Plan plan) {
        super(Component.literal(plan.name()));
        this.plan = plan;
        tab = plan.board() && (!plan.offers().isEmpty() || !this.mine().isEmpty()) && tab != Tab.RULES ? plan.days() > 0 ? Tab.ERRANDS : tab : Tab.MAP;
        this.read();
    }

    static Component building(String kind) {
        return Component.translatable("building." + DragonRealms.ID + "." + kind);
    }

    private Faith faith() {
        return Faith.values()[this.plan.faith() % Faith.values().length];
    }

    private Kind kind() {
        return Kind.values()[this.plan.kind() % Kind.values().length];
    }

    private Identifier icon(String kind) {
        String name = switch (kind) {
            case "temple" -> "temple_" + this.faith().id();
            case "prison" -> "closed";
            default -> kind;
        };
        return DragonRealms.id("textures/block/way/icon/" + name + ".png");
    }

    private List<Errand> mine() {
        return Errands.of(net.minecraft.client.Minecraft.getInstance().player).active();
    }

    /** News of the same place. */
    void hear(Payloads.Plan now) {
        this.plan = now;
        this.read();
        this.rebuildWidgets();
    }

    private void read() {
        this.goals.clear();
        Atlas atlas = this.plan.atlas().orElse(null);
        if (atlas == null) return;
        if (this.painted == null || !same(this.painted, atlas)) {
            this.painted = atlas;
            var level = net.minecraft.client.Minecraft.getInstance().level;
            // the same green as on the map of the world
            Ground ground = Ground.of(level.getBiome(this.plan.centre().above(4)).unwrapKey().map(k -> k.identifier().getPath()).orElse("plains"));
            this.painter = new PlanPainter(atlas.radius(), atlas.houses().stream().map(h -> new PlanPainter.House(h.x(), h.z(), h.w(), h.d(), h.kind(), h.doorX(), h.doorZ())).toList(), atlas::pixel, ground.water() ? Ground.PLAINS.color : ground.color);
            this.canvas.show(this.painter::paint, ++this.stamp);
        }
        for (String kind : ORDER) {
            List<Goal> all = new ArrayList<>();
            if (kind.equals("market") && !this.kind().small()) all.add(new Goal(kind, 0, 0));
            if (kind.equals("gate") && atlas.gate() != null) all.add(new Goal(kind, atlas.gate().getX(), atlas.gate().getZ()));
            for (Atlas.House h : atlas.houses()) if (h.kind().equals(kind)) all.add(new Goal(kind, h.doorX(), h.doorZ()));
            if (!all.isEmpty()) this.goals.put(kind, all);
        }
    }

    private static boolean same(Atlas a, Atlas b) {
        return a.radius() == b.radius() && a.houses().equals(b.houses()) && java.util.Arrays.equals(a.pixels(), b.pixels());
    }

    @Override
    public void removed() {
        this.canvas.close();
        super.removed();
    }

    // ---- what can be pressed

    @Override
    public String hub() {
        return "map";
    }

    @Override
    protected void init() {
        this.wide = Math.min(this.width - 6, tab == Tab.MAP ? 680 : 470);
        this.high = Math.min(this.height - dragonheroes.client.Hub.HIGH - 4, tab == Tab.MAP ? 420 : 320);
        this.left = (this.width - this.wide) / 2;
        this.top = Math.max(dragonheroes.client.Hub.HIGH + 2, (this.height - this.high) / 2);
        for (Press p : Tabs.make(this.left + 10, this.top + 7, Tabs.PLACE)) this.addRenderableWidget(p);
        int w = Math.min(64, (this.wide - 24) / 3), x = this.left + this.wide - 11 - 3 * (w + 2);
        for (Tab to : Tab.values()) {
            this.addRenderableWidget(new Press(x + to.ordinal() * (w + 2) + 2, this.top + (this.wide > 400 ? 7 : 24), w, 15, LawHud.text("plan.tab." + to.name().toLowerCase(java.util.Locale.ROOT)), () -> {
                tab = to;
                this.first = 0;
                this.rebuildWidgets();
            }).chosen(() -> tab == to));
        }
        if (tab == Tab.MAP) {
            this.canvas.place(this.left + 10, this.top + TOP, this.wide - SIDE - 26, this.high - TOP - 9);
            if (!this.placed && this.painted != null) {
                this.placed = true;
                this.canvas.look(0, 0, this.painted.radius() * 0.98);
            }
            int gx = this.left + this.wide - SIDE - 9, y = this.top + TOP + 11, room = (this.top + this.high - 20 - y) / LINE;
            List<Map.Entry<String, List<Goal>>> all = List.copyOf(this.goals.entrySet());
            this.first = Math.clamp(this.first, 0, Math.max(0, all.size() - room));
            for (int i = this.first; i < Math.min(all.size(), this.first + room); i++) {
                this.addRenderableWidget(this.goal(all.get(i).getKey(), all.get(i).getValue(), gx, y, SIDE, LINE));
                y += LINE;
            }
        } else if (tab == Tab.ERRANDS) {
            int y = this.top + TOP + 10;
            for (Errand e : this.shown()) {
                boolean taken = this.mine().stream().anyMatch(m -> m.id() == e.id()), here = this.plan.board() && e.place().equals(this.plan.centre());
                boolean ready = taken && here && (e.over() || e.things() && this.minecraft.player.getInventory().countItem(e.item()) >= e.need());
                Press press = new Press(this.left + this.wide - 84, y + 5, 70, 16, LawHud.text(ready ? e.things() && e.penance() ? "plan.deliver" : "plan.collect" : taken ? "plan.drop" : "plan.take"), () -> ClientPacketDistributor.sendToServer(new Payloads.Read(e.id())));
                press.active = this.plan.board() && (taken ? ready || !e.over() : Errands.room(this.mine(), e));
                this.addRenderableWidget(press);
                if (taken && !e.over() && !e.where().equals(net.minecraft.core.BlockPos.ZERO)) {
                    double gx = e.where().getX() + 0.5, gz = e.where().getZ() + 0.5;
                    this.addRenderableWidget(new Press(this.left + this.wide - 138, y + 5, 52, 16, Component.translatable("quest." + DragonRealms.ID + ".guide"), () -> {
                        Wayfinder.to(gx, e.where().getY() + 1, gz, e.text(), this.icon(e.kind().equals(Errand.HUNT) ? "hunt_shop" : e.kind().equals(Errand.RESCUE) ? "prison" : "gate"));
                        if (Wayfinder.leads(gx, gz)) this.onClose();
                    }).chosen(() -> Wayfinder.leads(gx, gz)));
                }
                y += ROW;
            }
        }
    }

    /** as many as there is room for, from where the wheel has got to */
    private List<Errand> shown() {
        List<Errand> all = this.rows();
        int room = this.room();
        this.first = Math.clamp(this.first, 0, Math.max(0, all.size() - room));
        return all.subList(this.first, Math.min(all.size(), this.first + room));
    }

    private int room() {
        return Math.max(1, (this.high - TOP - 22) / ROW);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double across, double down) {
        if (tab == Tab.RULES || down == 0) return super.mouseScrolled(x, y, across, down);
        if (tab == Tab.MAP && this.canvas.has(x, y)) {
            this.canvas.zoom(x, y, Math.signum(down));
            return true;
        }
        int before = this.first;
        this.first -= (int) Math.signum(down);
        if (tab == Tab.MAP) this.first = Math.clamp(this.first, 0, Math.max(0, this.goals.size() - (this.high - TOP - 31) / LINE));
        else this.shown();
        if (this.first != before) this.rebuildWidgets();
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (tab != Tab.MAP || !this.canvas.has(event.x(), event.y())) return super.mouseDragged(event, dx, dy);
        this.canvas.drag(dx, dy);
        this.moved |= Math.abs(dx) + Math.abs(dy) > 0.6;
        return true;
    }

    private boolean moved;

    /** What has been taken first, then what is on offer. */
    private List<Errand> rows() {
        List<Errand> all = new ArrayList<>(this.mine());
        all.sort(java.util.Comparator.comparing(e -> !e.place().equals(this.plan.centre())));
        for (Errand e : this.plan.offers()) if (all.stream().noneMatch(m -> m.id() == e.id())) all.add(e);
        return all;
    }

    private Goal nearest(List<Goal> all) {
        double px = this.minecraft.player.getX() - this.plan.centre().getX(), pz = this.minecraft.player.getZ() - this.plan.centre().getZ();
        return all.stream().min(java.util.Comparator.comparingDouble(o -> Math.hypot(o.x - px, o.z - pz))).orElseThrow();
    }

    private void lead(Goal goal) {
        var c = this.plan.centre();
        Wayfinder.to(c.getX() + goal.x + 0.5, c.getY() + 1, c.getZ() + goal.z + 0.5, building(goal.kind), this.icon(goal.kind));
        if (Wayfinder.leads(c.getX() + goal.x + 0.5, c.getZ() + goal.z + 0.5)) this.onClose();
    }

    private Press goal(String kind, List<Goal> all, int x, int y, int w, int step) {
        return new Press(x, y, w, step, building(kind), () -> this.lead(this.nearest(all)), (g, self, hover) -> {
            Goal goal = this.nearest(all);
            boolean led = Wayfinder.leads(this.plan.centre().getX() + goal.x + 0.5, this.plan.centre().getZ() + goal.z + 0.5);
            if (hover) this.shown = kind;
            if (hover || led) g.fill(self.getX(), self.getY(), self.getX() + self.getWidth(), self.getY() + step, led ? 0x50FFC848 : 0x30FFD890);
            int s = Math.min(12, step);
            Ui.picture(g, this.icon(kind), self.getX() + 2, self.getY() + (step - s) / 2, s, s, 0xFFFFFFFF);
            Ui.small(g, all.size() > 1 ? Component.empty().append(building(kind)).append(" ×" + all.size()) : building(kind), self.getX() + 18, self.getY() + step / 2F - 3, PlanPainter.CLOSED.contains(kind) ? 0xFFE8A090 : kind.equals("tavern") ? 0xFFFFE08A : Ui.PALE);
            if (hover) g.setTooltipForNextFrame(this.font, Ui.tooltip(building(kind).copy().withColor(Ui.GOLD & 0xFFFFFF), LawHud.text("plan.what." + kind), LawHud.text("plan.lead").withColor(0x9A9082)), g.mouseX(), g.mouseY());
        });
    }

    // ---- the rest

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        // it is still being drawn
        if (++this.age % 20 == 0 && this.plan.atlas().isEmpty() && this.age < 1200) ClientPacketDistributor.sendToServer(new Payloads.Read(0));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        Ui.panel(g, this.left, this.top, this.wide, this.high, false);
        boolean narrow = this.wide <= 400;
        Component what = LawHud.text("banner", LawHud.text("kind." + this.kind().id()), Race.values()[this.plan.race() % Race.values().length].title(), this.faith().title());
        Ui.title(g, Ui.serif(this.title), this.left + this.wide / 2F, this.top + (narrow ? 38 : 25), narrow ? 0.7F : 1.1F, Ui.GOLD);
        if (!narrow) Ui.smallCentered(g, what, this.left + this.wide / 2F, this.top + 38, Ui.DIM);
        switch (tab) {
            case MAP -> this.map(g);
            case ERRANDS -> this.errands(g);
            case RULES -> this.rules(g);
        }
    }

    private static Identifier art(String name) {
        return DragonRealms.id("textures/gui/map/" + name + ".png");
    }

    /** A sign on its round piece of parchment. */
    private record Badge(Goal goal, float x, float y, boolean shown) {
    }

    private final List<Badge> badges = new ArrayList<>();

    private void map(GuiGraphicsExtractor g) {
        Canvas c = this.canvas;
        int gx = this.left + this.wide - SIDE - 9;
        if (this.painted == null) {
            Ui.smallCentered(g, LawHud.text(this.age > 400 ? "plan.none" : "plan.drawing"), this.left + this.wide / 2F, this.top + this.high / 2F, Ui.DIM);
            return;
        }
        c.draw(g);
        g.enableScissor(c.x(), c.y(), c.x() + c.w(), c.y() + c.h());
        // the signs, those that one looks for first before the others; who has no room is a point until one looks closer
        this.badges.clear();
        for (List<Goal> all : this.goals.values()) for (Goal goal : all) {
            float x = c.px(goal.x + 0.5), y = c.py(goal.z + 0.5);
            boolean free = goal.kind.equals(this.shown);
            if (!free) {
                free = true;
                for (Badge b : this.badges) if (b.shown && Math.hypot(b.x - x, b.y - y) < 12.5) free = false;
            }
            this.badges.add(new Badge(goal, x, y, free));
        }
        Badge over = this.over(g.mouseX(), g.mouseY());
        for (Badge b : this.badges) if (!b.shown) {
            g.pose().pushMatrix();
            g.pose().translate(b.x, b.y);
            g.pose().scale(0.13F, 0.13F);
            Ui.picture(g, art(PlanPainter.CLOSED.contains(b.goal.kind) ? "badge_no" : "badge"), -16, -16, 32, 32, 0xFFFFFFFF);
            g.pose().popMatrix();
        }
        Labels labels = new Labels(c.x() + 6, c.y() + 6, c.x() + c.w() - 6, c.y() + c.h() - 6);
        for (Badge b : this.badges) if (b.shown) labels.block(b.x - 6, b.y - 6, 12, 12);
        for (Badge b : this.badges) if (b.shown) {
            boolean lit = b == over || b.goal.kind.equals(this.shown);
            float n = lit ? 17 : b.goal.kind.equals("tavern") ? 15 : 13.5F;
            g.pose().pushMatrix();
            g.pose().translate(b.x, b.y);
            g.pose().scale(n / 32, n / 32);
            Ui.picture(g, art(lit ? "badge_on" : PlanPainter.CLOSED.contains(b.goal.kind) ? "badge_no" : "badge"), -15, -15, 32, 32, 0xFFFFFFFF);
            Ui.picture(g, this.icon(b.goal.kind), -10, -10, 20, 20, 0xFFFFFFFF);
            g.pose().popMatrix();
        }
        // names when one is close enough
        for (Badge b : this.badges) if (b.shown && (c.scale() < 0.5 || b == over || b.goal.kind.equals(this.shown))) {
            Component name = building(b.goal.kind);
            float[] at = labels.place(b.x, b.y, 13, this.font.width(name) * 0.75F, b == over);
            if (at != null) MapScreen.ink(g, this.font, name, at[0], at[1], 0.75F, PlanPainter.CLOSED.contains(b.goal.kind) ? 0xFF8A1E10 : 0xFF3A2616);
        }
        // where one stands
        var player = this.minecraft.player;
        double px = player.getX() - this.plan.centre().getX(), pz = player.getZ() - this.plan.centre().getZ();
        if (Math.max(Math.abs(px), Math.abs(pz)) < this.painted.radius() + 60) {
            float cx = c.px(px), cy = c.py(pz);
            int r = 9 + Math.round(Mth.sin((this.age + g.partialTicks()) * 0.2F) * 1.5F);
            if (c.on(cx, cy, 8)) Ui.picture(g, Ui.HALO, Math.round(cx) - r, Math.round(cy) - r, 2 * r, 2 * r, 0xB0FF5030);
            MapScreen.arrow(g, c, cx, cy, player.getYRot(), 0xFFE83020, false);
        }
        g.disableScissor();
        c.rim(g);
        Ui.picture(g, art("rose"), c.x() + 7, c.y() + c.h() - 41, 34, 34, 0xE8FFFFFF);
        Ui.small(g, LawHud.text("plan.pick"), gx + 2, this.top + TOP + 1, Ui.DIM);
        Ui.fitted(g, LawHud.text("plan.legend"), gx + SIDE / 2F, this.top + this.high - 16, SIDE, 0xFFE8A090);
        int room = (this.high - TOP - 31) / LINE;
        if (this.goals.size() > room) {
            int y = this.top + TOP + 11, h = room * LINE, len = Math.max(8, h * room / this.goals.size());
            g.fill(gx + SIDE + 1, y, gx + SIDE + 2, y + h, 0x40FFFFFF);
            g.fill(gx + SIDE + 1, y + (h - len) * this.first / (this.goals.size() - room), gx + SIDE + 2, y + (h - len) * this.first / (this.goals.size() - room) + len, Ui.GOLD);
        }
        this.shown = "";
        if (over != null) g.setTooltipForNextFrame(this.font, Ui.tooltip(building(over.goal.kind).copy().withColor(Ui.GOLD & 0xFFFFFF), LawHud.text("plan.what." + over.goal.kind), LawHud.text("plan.lead").withColor(0x9A9082)), g.mouseX(), g.mouseY());
    }

    @Nullable
    private Badge over(double mx, double my) {
        if (!this.canvas.has(mx, my)) return null;
        Badge best = null;
        double far = 8;
        for (Badge b : this.badges) {
            double d = Math.hypot(b.x - mx, b.y - my) + (b.shown ? 0 : 3);
            if (d < far) {
                far = d;
                best = b;
            }
        }
        return best;
    }

    private void errands(GuiGraphicsExtractor g) {
        List<Errand> rows = this.rows();
        int x = this.left + 16, y = this.top + TOP + 10, row = ROW, room = this.wide - 112;
        if (!this.plan.board()) Ui.smallCentered(g, LawHud.text("plan.no_board"), this.width / 2F, this.top + TOP, 0xFFFFE08A);
        else if (this.plan.days() > 0) Ui.smallCentered(g, LawHud.text("plan.wanted", LawHud.days(this.plan.days())), this.width / 2F, this.top + TOP, Ui.BAD);
        else Ui.smallCentered(g, LawHud.text("plan.errands", this.mine().size(), Errands.MOST), this.width / 2F, this.top + TOP, Ui.DIM);
        if (rows.isEmpty() && this.plan.board()) Ui.smallCentered(g, LawHud.text("plan.nothing"), this.width / 2F, y + 20, Ui.DIM);
        // there is more above or below
        int more = rows.size() - this.first - this.shown().size();
        if (this.first > 0) Ui.smallCentered(g, Component.literal("▲"), this.left + this.wide - 7F, this.top + TOP + 12, Ui.GOLD);
        if (more > 0) Ui.smallCentered(g, LawHud.text("plan.more", more), this.width / 2F, this.top + this.high - 13, Ui.GOLD);
        for (Errand e : this.shown()) {
            boolean taken = this.mine().stream().anyMatch(m -> m.id() == e.id()), here = e.place().equals(this.plan.centre());
            g.fill(x - 4, y, this.left + this.wide - 10, y + row - 3, taken ? 0x40C89838 : 0x30000000);
            Component stars = Component.literal("★".repeat(e.tier())).withColor(e.tier() == 1 ? 0xB8D8A0 : e.tier() == 2 ? 0x8AB8F0 : 0xE8A0F0);
            Ui.small(g, Component.empty().append(stars).append(" ").append(e.text()).append(taken && !e.things() ? Component.literal("  " + e.done() + "/" + e.need()).withColor(e.over() ? 0x8AD87A : 0xFFE08A) : Component.empty()), x, y + 3, 0xFFFFFFFF);
            Component pay = e.kind().equals(Errand.LIFT) ? Component.empty() : e.penance() ? this.plan.bounty() > 0 && e.place().equals(this.plan.centre()) ? LawHud.text("plan.pay_debt", e.regard(), Errand.relief(this.plan.bounty())) : LawHud.text("plan.pay_trust", e.regard()) : LawHud.text(e.tier() > 1 ? "plan.pay_more" : "plan.pay", e.emeralds(), e.runes());
            Ui.scaled(g, this.cut(e.kind().equals(Errand.LIFT) ? e.story() : taken && !here ? LawHud.text("plan.elsewhere", e.name(), e.place().getX(), e.place().getZ()) : e.kind().equals(Errand.VISIT) || !e.where().equals(net.minecraft.core.BlockPos.ZERO) && taken ? LawHud.text("plan.at", e.where().getX(), e.where().getZ()) : e.story(), room), x, y + 12, Ui.SMALL, Ui.DIM);
            Ui.small(g, pay, x, y + 21, 0xFF9AE0A8);
            y += row;
        }
    }

    private net.minecraft.util.FormattedCharSequence cut(Component text, int room) {
        return this.font.split(text, Math.round(room / Ui.SMALL)).getFirst();
    }

    private void rules(GuiGraphicsExtractor g) {
        int w = (this.wide - 44) / 2, lx = this.left + 16, rx = lx + w + 12, y = this.top + TOP + 2, at = y;
        String kind = this.kind().id();
        Ui.fitted(g, LawHud.text("rules.may"), lx + w / 2F, at, w, Ui.GOOD);
        at = Ui.wrapped(g, LawHud.text("rules.may." + kind), lx, at + 11, w, Ui.PALE) + 6;
        Ui.fitted(g, LawHud.text("rules.private"), lx + w / 2F, at, w, 0xFFFFC860);
        at = Ui.wrapped(g, LawHud.text("rules.private.text"), lx, at + 11, w, Ui.PALE) + 6;
        Ui.fitted(g, LawHud.text("rules.never"), lx + w / 2F, at, w, Ui.BAD);
        Ui.wrapped(g, LawHud.text("rules.never." + kind), lx, at + 11, w, Ui.PALE);
        at = y;
        Ui.fitted(g, LawHud.text("rules.in"), rx + w / 2F, at, w, Ui.GOLD);
        at = Ui.wrapped(g, LawHud.text("rules.in." + (this.kind().walled() ? this.faith().id() : "open")), rx, at + 11, w, Ui.PALE) + 6;
        Ui.fitted(g, LawHud.text("rules.sleep"), rx + w / 2F, at, w, Ui.GOLD);
        at = Ui.wrapped(g, LawHud.text(this.kind() == Kind.HAMLET ? "rules.sleep.hamlet" : "rules.sleep.text"), rx, at + 11, w, Ui.PALE) + 6;
        Ui.fitted(g, LawHud.text("rules.you"), rx + w / 2F, at, w, Ui.GOLD);
        at += 11;
        at = Ui.wrapped(g, LawHud.text("regard." + LawHud.mood(this.plan.regard())), rx, at, w, this.plan.regard() < -20 ? Ui.BAD : Ui.PALE);
        if (this.plan.days() > 0) at = Ui.wrapped(g, LawHud.text("rules.pardon", LawHud.days(this.plan.days())), rx, at, w, 0xFFFFC860);
        if (this.plan.bounty() > 0) Ui.wrapped(g, LawHud.text("hud.bounty", this.plan.bounty()), rx, at, w, Ui.BAD);
        else if (this.plan.leave() >= 0) Ui.wrapped(g, this.plan.leave() == 0 ? LawHud.text("rules.no_leave") : LawHud.text("hud.leave", this.plan.leave()), rx, at, w, this.plan.leave() == 0 ? 0xFFFFC860 : Ui.GOOD);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        this.moved = false;
        if (super.mouseClicked(event, doubleClick)) return true;
        return tab == Tab.MAP && this.canvas.has(event.x(), event.y());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        // a click, and not the end of pushing the paper about
        Badge b = this.moved || tab != Tab.MAP ? null : this.over(event.x(), event.y());
        if (b != null) {
            Ui.click(1.1F);
            this.lead(b.goal);
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (LawHud.MAP.matches(event) || this.minecraft.options.keyInventory.matches(event)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
