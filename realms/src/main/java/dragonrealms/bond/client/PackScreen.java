package dragonrealms.bond.client;

import dragonheroes.client.Press;
import dragonheroes.client.Ui;
import dragonrealms.bond.BondNet;
import dragonrealms.bond.Charms;
import dragonrealms.bond.Companion;
import dragonrealms.bond.Orders;
import dragonrealms.bond.PackMenu;
import dragonrealms.bond.Soul;
import dragonrealms.bond.TripNet;
import dragonrealms.people.client.Portraits;
import dragonrealms.saga.Craft;
import dragonrealms.saga.Knack;
import dragonrealms.saga.SagaNet;
import dragonrealms.saga.client.SagaScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The window of a companion, in three pages: what they wear and carry, what they can do, and what they are asked to do. */
public final class PackScreen extends AbstractContainerScreen<PackMenu> {
    private enum Page {
        THINGS, SKILLS, ORDERS
    }

    private static final String[] PLACES = {"head", "chest", "legs", "feet", "weapon", "side", "bow"};
    private static final int LINE = 0xFF6A5230, WELL = 0xFF17130F, ROW = 27;
    /** the page that was open the last time */
    private static Page page = Page.THINGS;
    private static long left;
    private static SagaNet.@Nullable Skills skills;
    private static TripNet.@Nullable Haul haul;

    private final List<Press> things = new ArrayList<>(), abilities = new ArrayList<>(), orders = new ArrayList<>();
    private int age, down;

    PackScreen(PackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, PackMenu.WIDE, PackMenu.HIGH);
        // from one to the next the page stays, but later on it opens where one expects it
        if (net.minecraft.util.Util.getMillis() - left > 20000) page = Page.THINGS;
    }

    static void start() {
        SagaNet.onSkills = s -> skills = s;
        SagaNet.onUsed = Skilled::used;
        TripNet.onHaul = h -> haul = h;
    }

    @Override
    public void removed() {
        super.removed();
        left = net.minecraft.util.Util.getMillis();
    }

    static void clear() {
        skills = null;
        haul = null;
        Skilled.clear();
    }

    private static MutableComponent text(String key, Object... with) {
        return BondClient.text("pack." + key, with);
    }

    @Nullable
    private Companion body() {
        return this.minecraft.level != null && this.minecraft.level.getEntity(this.menu.who) instanceof Companion c ? c : null;
    }

    private BondNet.@Nullable Mate mate() {
        for (BondNet.Mate m : BondClient.mates()) if (m.entity() == this.menu.who) return m;
        return null;
    }

    private SagaNet.@Nullable Skills skills() {
        return skills != null && skills.who() == this.menu.who ? skills : null;
    }

    private TripNet.@Nullable Haul haul() {
        return haul != null && haul.who() == this.menu.who ? haul : null;
    }

    private void set(String what) {
        ClientPacketDistributor.sendToServer(new SagaNet.Set(this.menu.who, what));
    }

    // ---- the pages

    @Override
    protected void init() {
        super.init();
        this.things.clear();
        this.abilities.clear();
        this.orders.clear();
        int x = this.leftPos, y = this.topPos;
        for (Page p : Page.values()) {
            this.addRenderableWidget(new Press(x + 7 + p.ordinal() * 61, y + 6, 60, 15, text("page." + p.name().toLowerCase(java.util.Locale.ROOT)), () -> this.turn(p)).chosen(() -> page == p));
        }
        this.initThings(x, y);
        this.initSkills(x, y);
        this.initOrders(x, y);
        this.turn(page);
    }

    private void turn(Page to) {
        page = to;
        this.menu.things = to == Page.THINGS;
        this.down = 0;
        for (Press p : this.things) p.setVisible(to == Page.THINGS);
        for (Press p : this.abilities) p.setVisible(to == Page.SKILLS);
        for (Press p : this.orders) p.setVisible(to == Page.ORDERS);
        if (to == Page.SKILLS) this.set("");
    }

    private Press add(List<Press> to, Press press) {
        to.add(press);
        this.addRenderableWidget(press);
        return press;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.age++;
        // what rests gets ready while one looks at it
        if (page == Page.SKILLS && this.age % 20 == 0) this.set("");
        Companion body = this.body();
        TripNet.Haul haul = this.haul();
        for (Press p : this.things) p.setVisible(page == Page.THINGS && (p != this.home || haul != null && haul.house() && !haul.all().isEmpty()));
        if (this.hand != null) this.hand.setVisible(page == Page.SKILLS && this.skills() != null);
        if (body == null && this.age > 20) this.onClose();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        Ui.panel(g, this.leftPos, this.topPos, this.imageWidth, this.imageHeight, false);
        switch (page) {
            case THINGS -> this.drawThings(g);
            case SKILLS -> this.drawSkills(g);
            case ORDERS -> this.drawOrders(g);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
        Companion body = this.body();
        if (body == null) return;
        // who it is, at the right of the tabs
        MutableComponent who = Component.empty().append(body.guise().title());
        BondNet.Mate m = this.mate();
        if (m != null) who.append(" · ").append(Ui.text("lv", m.level()));
        Component name = Ui.serif(this.title);
        float wide = this.font.width(name) * 0.85F;
        Ui.scaled(g, name.getVisualOrderText(), PackMenu.WIDE - 10 - Math.min(wide, 118), 7, 0.85F * Math.min(1, 118 / Math.max(1, wide)), Ui.GOLD);
        Ui.smallRight(g, who, PackMenu.WIDE - 10, 16, Ui.DIM);
    }

    // ---- things

    @Nullable
    private Press home;

    private void initThings(int x, int y) {
        this.add(this.things, new Press(x + 237, y + 95, 72, 15, text("take"), () -> ClientPacketDistributor.sendToServer(new TripNet.Take(this.menu.who, false)))).tip(text("take").withColor(0xE8C878), text("take.hint"));
        this.home = this.add(this.things, new Press(x + 162, y + 95, 72, 15, text("store"), () -> ClientPacketDistributor.sendToServer(new TripNet.Take(this.menu.who, true)))).tip(text("store").withColor(0xE8C878), text("store.hint"));
        this.home.setVisible(false);
    }

    /** A thin line and something dark: no thick rims. */
    private static void well(GuiGraphicsExtractor g, int x, int y, boolean own) {
        g.fill(x, y, x + 18, y + 18, own ? LINE : 0xFF3A3228);
        g.fill(x + 1, y + 1, x + 17, y + 17, WELL);
    }

    private void drawThings(GuiGraphicsExtractor g) {
        int x = this.leftPos, y = this.topPos;
        int[] f = PackMenu.FIGURE;
        g.fill(x + f[0], y + f[1], x + f[0] + f[2], y + f[1] + f[3], WELL);
        g.fillGradient(x + f[0], y + f[1] + f[3] / 2, x + f[0] + f[2], y + f[1] + f[3], 0x00000000, 0x503A2414);
        g.outline(x + f[0] - 1, y + f[1] - 1, f[2] + 2, f[3] + 2, LINE);
        ItemStack carried = this.menu.getCarried();
        for (Slot slot : this.menu.slots) {
            int sx = x + slot.x, sy = y + slot.y;
            well(g, sx - 1, sy - 1, slot.index < PackMenu.OWN);
            if (slot.index >= PackMenu.PACK || slot.hasItem()) continue;
            // where the thing in the hand would go
            if (!carried.isEmpty() && slot.mayPlace(carried)) g.outline(sx - 1, sy - 1, 18, 18, 0xFFD8B060);
            this.empty(g, slot.index, sx, sy);
        }
        Slot weapon = this.menu.slots.get(Soul.WEAPON), side = this.menu.slots.get(Soul.SIDE);
        Companion body = this.body();
        if (body != null) Portraits.armed(g, body, x + f[0], y + f[1], x + f[0] + f[2], y + f[1] + f[3], -18 + (g.mouseX() - x - f[0] - f[2] / 2F) * -0.14F);
        // both hands are on the shaft: what is at the side waits there
        if (side.hasItem() && weapon.hasItem() && dragonrealms.bond.Arms.waits(weapon.getItem())) {
            g.nextStratum();
            g.fill(x + side.x, y + side.y, x + side.x + 16, y + side.y + 16, 0xA0100C0C);
        }
        this.numbers(g, body, x + 10, y + 130);
        Ui.small(g, text("theirs"), x + 147, y + 28, Ui.DIM);
        Ui.small(g, text("yours"), x + 147, y + 115, Ui.DIM);
        TripNet.Haul haul = this.haul();
        if (haul == null || haul.all().isEmpty()) return;
        // what has come from the expedition
        int bx = x + 147, room = haul.house() ? 14 : 88;
        if (!haul.house()) Ui.small(g, text("brought"), bx, y + 93, 0xFFD8C890);
        MutableComponent line = Component.empty();
        for (int i = 0; i < haul.all().size(); i++) line.append(i == 0 ? "" : ", ").append(String.valueOf(haul.counts().get(i))).append(" × ").append(haul.all().get(i).getHoverName());
        if (!haul.house()) Ui.fittedLeft(g, line, bx, y + 102, room, Ui.PALE);
        if (haul.spare() > 0) Ui.smallRight(g, text("spare", haul.spare()), x + 309, y + 115, 0xFFE8B070);
        if (g.mouseX() >= bx && g.mouseX() < x + 309 && g.mouseY() >= y + 92 && g.mouseY() < y + 95) g.setTooltipForNextFrame(this.font, Ui.tooltip(line), g.mouseX(), g.mouseY());
    }

    private static final String[] NUMBERS = {"health", "blow", "armor"};

    /** Life, blow and armour, and how they fight. */
    private void numbers(GuiGraphicsExtractor g, @Nullable Companion body, int x, int y) {
        BondNet.Mate m = this.mate();
        if (body == null) return;
        g.fill(x, y - 4, x + 129, y - 3, 0x406A5230);
        String[] values = {Math.round(body.getHealth()) + " / " + Math.round(body.getMaxHealth()), number(body.getAttributeValue(Attributes.ATTACK_DAMAGE)), String.valueOf(Math.round(body.getAttributeValue(Attributes.ARMOR)))};
        for (int i = 0; i < 3; i++) {
            Ui.small(g, text(NUMBERS[i]), x, y + i * 10, Ui.DIM);
            Ui.smallRight(g, Component.literal(values[i]), x + 129, y + i * 10, Ui.PALE);
        }
        if (m == null) return;
        Ui.small(g, text("style"), x, y + 30, Ui.DIM);
        Ui.smallRight(g, m.twin() ? text("twin") : BondClient.text("style." + m.style()), x + 129, y + 30, Ui.BLUE);
        Slot side = this.menu.slots.get(Soul.SIDE), weapon = this.menu.slots.get(Soul.WEAPON);
        Component hint = side.hasItem() && weapon.hasItem() && dragonrealms.bond.Arms.waits(weapon.getItem()) ? text("hint.two") : weapon.hasItem() && !side.hasItem() && dragonrealms.bond.Arms.one(weapon.getItem()) ? text("hint.side") : null;
        if (hint != null) Ui.wrapped(g, hint, x, y + 43, 129, 0xFFB0A088);
    }

    private static String number(double v) {
        return String.valueOf(Math.round(v * 10) / 10F);
    }

    private static Identifier sprite(String name) {
        return Identifier.withDefaultNamespace("container/slot/" + name);
    }

    /** The outline of what belongs there. */
    private void empty(GuiGraphicsExtractor g, int i, int x, int y) {
        if (i >= PackMenu.WORN) {
            g.blit(GuiPipeline.TEXTURED, Identifier.fromNamespaceAndPath("curios", "textures/slot/empty_" + Charms.PLACES[i - PackMenu.WORN].slot + "_slot.png"), x, y, 0, 0, 16, 16, 16, 16, 0xB0FFFFFF);
            return;
        }
        if (i == Soul.SIDE) {
            // a shield or a second blade: both of them, half as large
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            g.pose().scale(0.62F, 0.62F);
            g.blitSprite(GuiPipeline.TEXTURED, sprite("shield"), 0, 9, 16, 16);
            g.blitSprite(GuiPipeline.TEXTURED, sprite("sword"), 10, 0, 16, 16);
            g.pose().popMatrix();
            return;
        }
        g.blitSprite(GuiPipeline.TEXTURED, sprite(switch (i) {
            case Soul.HEAD -> "helmet";
            case Soul.CHEST -> "chestplate";
            case Soul.LEGS -> "leggings";
            case Soul.FEET -> "boots";
            case Soul.WEAPON -> "sword";
            default -> "spear";
        }), x, y, 16, 16);
    }

    private Component place(int i) {
        return i < PackMenu.WORN ? BondClient.text("place." + PLACES[i]) : Charms.PLACES[i - PackMenu.WORN].title();
    }

    // ---- what they can do

    @Nullable
    private Press hand;

    private int listTop() {
        return this.topPos + 27;
    }

    private static final int LIST = 193, ROWS = 6;

    private void initSkills(int x, int y) {
        int rx = x + 209;
        for (Craft c : Craft.values()) {
            int i = c.ordinal();
            this.add(this.abilities, new Press(rx + i % 6 * 16, y + 104 + i / 6 * 16, 16, 16, c.title(), () -> this.set("way:" + c.id()), (g, self, hover) -> {
                SagaNet.Skills s = this.skills();
                boolean on = s != null && s.way() == c.ordinal();
                if (on || hover) {
                    g.fill(self.getX(), self.getY(), self.getX() + 16, self.getY() + 16, on ? 0x80C89A4A : 0x40C89A4A);
                    g.outline(self.getX(), self.getY(), 16, 16, on ? 0xFFE8C878 : LINE);
                }
                g.pose().pushMatrix();
                g.pose().translate(self.getX() + 8, self.getY() + 8);
                g.pose().scale(0.75F, 0.75F);
                g.fakeItem(SagaScreen.icon(c), -8, -8);
                g.pose().popMatrix();
                if (hover) g.setTooltipForNextFrame(this.font, Ui.tooltip(c.title().withColor(c.color), text("way.hint", c.title())), g.mouseX(), g.mouseY());
            }));
        }
        this.add(this.abilities, new Press(rx, y + 138, 48, 14, text("way.any"), () -> this.set("way:"))).chosen(() -> this.skills() != null && this.skills().way() == -1).tip(text("way.any").withColor(0xE8C878), text("way.any.hint"));
        this.hand = this.add(this.abilities, new Press(rx + 49, y + 138, 48, 14, text("way.hand"), () -> this.set("hand"))).chosen(() -> this.skills() != null && this.skills().way() == -2).tip(text("way.hand").withColor(0xE8C878), text("way.hand.hint"));
        this.add(this.abilities, new Press(rx, y + 168, 97, 14, text("tree"), () -> ClientPacketDistributor.sendToServer(new SagaNet.Ask(this.menu.who, SagaNet.SHOW, 0)))).tip(text("tree").withColor(0xE8C878), text("tree.hint")).waits(() -> this.skills() != null && this.skills().way() == -2 && this.skills().points() > 0);
        this.add(this.abilities, new Press(rx, y + 184, 97, 14, text("forget"), () -> this.set("forget"), (g, self, hover) -> {
            SagaNet.Skills s = this.skills();
            int cost = s == null ? 0 : s.forget();
            boolean can = this.minecraft.player.isCreative() || this.minecraft.player.getInventory().countItem(Items.EMERALD) >= cost;
            Ui.panel(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), hover && can);
            Ui.fitted(g, text("forget.cost", cost), self.getX() + 48, self.getY() + 4, 88, !can ? 0xFF6A6258 : hover ? 0xFFFFF0C8 : Ui.GOLD);
            if (hover) g.setTooltipForNextFrame(this.font, Ui.tooltip(text("forget").withColor(0xE8C878), text("forget.hint", cost)), g.mouseX(), g.mouseY());
        }));
    }

    private int most() {
        SagaNet.Skills s = this.skills();
        return s == null ? 0 : Math.max(0, s.all().size() - ROWS);
    }

    private void drawSkills(GuiGraphicsExtractor g) {
        int x = this.leftPos + 8, y = this.listTop();
        SagaNet.Skills s = this.skills();
        if (s == null) return;
        this.down = Math.clamp(this.down, 0, this.most());
        for (int i = 0; i < ROWS && i + this.down < s.all().size(); i++) this.skill(g, s.all().get(i + this.down), x, y + i * (ROW + 1));
        if (this.most() > 0) {
            int all = ROWS * (ROW + 1) - 1, bar = all * ROWS / s.all().size(), at = y + (all - bar) * this.down / this.most();
            g.fill(x + LIST + 1, y, x + LIST + 2, y + all, 0x306A5230);
            g.fill(x + LIST + 1, at, x + LIST + 2, at + bar, 0xFFB08A48);
        }
        // the next one, and when
        int rx = this.leftPos + 209, ry = y;
        g.fill(rx - 6, y, rx - 5, y + 170, 0x406A5230);
        boolean top = s.level() >= dragonrealms.saga.Saga.MOST;
        Ui.small(g, text("next"), rx, ry, Ui.DIM);
        Ui.smallRight(g, top ? text("next.top") : text("next.level", s.level() + 1), rx + 97, ry, Ui.PALE);
        g.fill(rx, ry + 9, rx + 97, ry + 11, 0x90100C0C);
        g.fill(rx, ry + 9, rx + Math.round(97 * (top ? 1 : s.progress())), ry + 11, 0xFFD8A848);
        int line = ry + 15;
        if (s.points() > 0 && s.way() == -2) line = Ui.wrapped(g, text(s.points() == 1 ? "point" : "points", s.points()), rx, line + 2, 97, 0xFFFFD86A);
        else if (s.way() == -2) line = Ui.wrapped(g, text("next.hand"), rx, line + 2, 97, Ui.DIM);
        else if (s.next() >= 0 && s.next() < Knack.values().length) {
            Knack k = Knack.values()[s.next()];
            g.pose().pushMatrix();
            g.pose().translate(rx, line);
            g.pose().scale(0.75F, 0.75F);
            g.fakeItem(SagaScreen.icon(k), 0, 0);
            g.pose().popMatrix();
            Ui.fittedLeft(g, k.title(), rx + 15, line + 3, 82, 0xFF000000 | k.craft.color);
            if (g.mouseX() >= rx && g.mouseX() < rx + 97 && g.mouseY() >= line && g.mouseY() < line + 12) g.setTooltipForNextFrame(this.font, Ui.tooltip(k.title().withColor(k.craft.color), k.describe(1)), g.mouseX(), g.mouseY());
            line += 14;
        }
        for (SagaNet.Skill k : s.all()) if (k.from() > 0 && k.id().startsWith("gift:")) Ui.wrapped(g, text(k.rank() == 0 ? "gift.from" : "gift.grows", Skilled.title(k.id()), k.from()), rx, line + 2, 97, Ui.DIM);
        Ui.small(g, text("way"), rx, this.topPos + 94, Ui.DIM);
    }

    private void skill(GuiGraphicsExtractor g, SagaNet.Skill k, int x, int y) {
        boolean has = k.rank() > 0, over = g.mouseX() >= x && g.mouseX() < x + LIST && g.mouseY() >= y && g.mouseY() < y + ROW;
        g.fill(x, y, x + LIST, y + ROW, over ? 0x30C89A4A : 0x28000000);
        g.fakeItem(Skilled.icon(k.id()), x + 4, y + 5);
        if (!has || !k.on()) {
            g.nextStratum();
            g.fill(x + 3, y + 4, x + 21, y + 22, 0xA0100C0C);
        }
        Component name = Skilled.title(k.id()), what = Skilled.what(k);
        int color = !has ? Ui.DIM : k.on() ? Ui.GOLD : 0xFF9A8A68;
        Ui.fittedLeft(g, name, x + 25, y + 3, 92, color);
        // how often, or how long still
        Component when = !has ? text("from", k.from()) : k.left() > 0 && k.on() ? text("ready", k.left()) : k.rest() > 0 ? text("every", k.rest()) : text("always");
        Ui.smallRight(g, when, x + LIST - 24, y + 3, has && k.left() > 0 && k.on() ? 0xFFB0A088 : 0xFF8AA8C8);
        List<net.minecraft.util.FormattedCharSequence> lines = this.font.split(what, Math.round((LIST - 47) / Ui.SMALL));
        for (int i = 0; i < Math.min(2, lines.size()); i++) Ui.scaled(g, lines.get(i), x + 25, y + 11 + i * 7.5F, Ui.SMALL, k.on() && has ? 0xFFC8BCA4 : 0xFF7A7264);
        // there is more of it: the pointer shows all
        if (lines.size() > 2) Ui.small(g, Component.literal("…"), x + 26 + this.font.width(lines.get(1)) * Ui.SMALL, y + 18.5F, 0xFFC8BCA4);
        if (has) sw(g, x + LIST - 20, y + 9, k.on(), this.over(g.mouseX(), g.mouseY(), x + LIST - 22, y));
        if (over && lines.size() > 2 || over && g.mouseX() < x + LIST - 24) {
            List<Component> all = new ArrayList<>(List.of(name.copy().withColor(0xE8C878), what));
            if (has && k.most() > 1) all.add(text("rank", k.rank(), k.most()).withColor(0x9A9082));
            g.setTooltipForNextFrame(this.font, Ui.tooltip(all.toArray(Component[]::new)), g.mouseX(), g.mouseY());
        }
    }

    private boolean over(double mx, double my, int x, int y) {
        return mx >= x && mx < x + 22 && my >= y && my < y + ROW;
    }

    /** On or off: a small bar with a knob. */
    static void sw(GuiGraphicsExtractor g, int x, int y, boolean on, boolean over) {
        g.fill(x, y, x + 16, y + 8, on ? 0xFF5A7A3A : 0xFF3A3228);
        g.outline(x, y, 16, 8, over ? 0xFFE8C878 : LINE);
        int k = on ? x + 9 : x + 1;
        g.fill(k, y + 1, k + 6, y + 7, on ? 0xFFD8F0B0 : 0xFF8A8070);
    }

    // ---- what they are asked to do

    /** By name, as the helpers of this window may bring new ones. */
    private static Orders order(String name, Orders other) {
        for (Orders o : Orders.values()) if (o.name().equals(name)) return o;
        return other;
    }

    private static final Orders[] SIX = {Orders.FOLLOW, Orders.WAIT, Orders.GUARD, Orders.WOOD, order("MINE", Orders.ORE), order("HOUSE", Orders.HOME)};
    private static final net.minecraft.world.item.Item[] ICONS = {Items.LEATHER_BOOTS, Items.CLOCK, Items.SHIELD, Items.IRON_AXE, Items.IRON_PICKAXE, Items.OAK_DOOR};

    private void initOrders(int x, int y) {
        for (int i = 0; i < SIX.length; i++) {
            Orders o = SIX[i];
            ItemStack icon = new ItemStack(ICONS[i]);
            this.add(this.orders, new Press(x + 9 + i % 2 * 88, y + 40 + i / 2 * 33, 84, 29, o.title(), () -> {
                BondNet.Mate m = this.mate();
                if (m == null) return;
                this.onClose();
                OrderWheel.ask(o, m.soul());
            }, (g, self, hover) -> {
                BondNet.Mate m = this.mate();
                boolean on = m != null && (o == Orders.FOLLOW && m.state() == BondNet.FOLLOWS || o == Orders.WAIT && m.state() == BondNet.WAITS || o == Orders.GUARD && m.state() == BondNet.GUARDS);
                Ui.panel(g, self.getX(), self.getY(), 84, 29, hover || on);
                g.fakeItem(icon, self.getX() + 7, self.getY() + 6);
                var lines = this.font.split(o.title(), Math.round(52 / Ui.SMALL));
                for (int l = 0; l < Math.min(2, lines.size()); l++) Ui.scaled(g, lines.get(l), self.getX() + 27, self.getY() + (lines.size() > 1 ? 7 : 11) + l * 8, Ui.SMALL, hover || on ? 0xFFFFF0C8 : Ui.GOLD);
                if (hover) g.setTooltipForNextFrame(this.font, Ui.tooltip(o.title().withColor(0xE8C878), o.hint()), g.mouseX(), g.mouseY());
            }));
        }
        this.add(this.orders, new Press(x + 9, y + 146, 172, 22, text("trip"), () -> {
            BondNet.Mate m = this.mate();
            if (m == null) return;
            this.onClose();
            ExpeditionScreen.open(m.soul());
        }, (g, self, hover) -> {
            Ui.panel(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), hover);
            g.fakeItem(new ItemStack(Items.COMPASS), self.getX() + 48, self.getY() + 3);
            Ui.small(g, self.getMessage(), self.getX() + 70, self.getY() + 8, hover ? 0xFFFFF0C8 : Ui.GOLD);
            if (hover) g.setTooltipForNextFrame(this.font, Ui.tooltip(text("trip").withColor(0xE8C878), text("trip.hint")), g.mouseX(), g.mouseY());
        }));
        int rx = x + 197;
        for (int i = 0; i < 3; i++) {
            int stance = i;
            this.add(this.orders, new Press(rx, y + 40 + i * 21, 110, 19, BondClient.text("stance." + i), () -> this.stance(stance), (g, self, hover) -> {
                BondNet.Mate m = this.mate();
                boolean on = m != null && m.stance() == stance;
                Ui.panel(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), hover || on);
                g.fill(self.getX() + 8, self.getY() + 7, self.getX() + 13, self.getY() + 12, LINE);
                g.fill(self.getX() + 9, self.getY() + 8, self.getX() + 12, self.getY() + 11, on ? 0xFFF0D070 : WELL);
                Ui.fittedLeft(g, self.getMessage(), self.getX() + 19, self.getY() + 6, 84, on || hover ? 0xFFFFF0C8 : Ui.PALE);
                if (hover) g.setTooltipForNextFrame(this.font, Ui.tooltip(BondClient.text("stance." + stance).withColor(0xE8C878), text("stance." + stance)), g.mouseX(), g.mouseY());
            }));
        }
        for (Orders o : new Orders[]{Orders.LIGHT, Orders.PICK}) this.add(this.orders, new Press(rx, y + (o == Orders.LIGHT ? 118 : 139), 110, 19, text(o == Orders.LIGHT ? "light" : "pick"), () -> this.ask(o), (g, self, hover) -> {
            BondNet.Mate m = this.mate();
            boolean on = m != null && (o == Orders.LIGHT ? m.lights() : m.picks());
            Ui.panel(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), hover);
            Ui.fittedLeft(g, self.getMessage(), self.getX() + 8, self.getY() + 6, 74, hover ? 0xFFFFF0C8 : Ui.PALE);
            sw(g, self.getX() + 87, self.getY() + 5, on, hover);
            if (hover) g.setTooltipForNextFrame(this.font, Ui.tooltip(text(o == Orders.LIGHT ? "light" : "pick").withColor(0xE8C878), o.hint()), g.mouseX(), g.mouseY());
        }));
    }

    private void ask(Orders what) {
        BondNet.Mate m = this.mate();
        if (m != null) ClientPacketDistributor.sendToServer(new BondNet.Order(what.ordinal(), m.soul(), -1, BlockPos.containing(this.minecraft.player.position())));
    }

    /** The order goes from one to the next: as often as it takes. */
    private void stance(int to) {
        BondNet.Mate m = this.mate();
        if (m == null) return;
        for (int i = 0, n = Math.floorMod(to - m.stance(), 3); i < n; i++) this.ask(Orders.STANCE);
    }

    private void drawOrders(GuiGraphicsExtractor g) {
        int x = this.leftPos, y = this.topPos;
        Ui.small(g, text("orders", this.title), x + 10, y + 29, Ui.DIM);
        Ui.small(g, text("fights"), x + 198, y + 29, Ui.DIM);
        Ui.small(g, text("habits"), x + 198, y + 107, Ui.DIM);
        g.fill(x + 189, y + 30, x + 190, y + 192, 0x406A5230);
        Ui.wrapped(g, text("orders.help", BondClient.key()), x + 10, y + 176, 172, Ui.DIM);
    }

    // ---- hands

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        SagaNet.Skills s = this.skills();
        if (page == Page.SKILLS && s != null && event.isLeftMouse()) for (int i = 0; i < ROWS && i + this.down < s.all().size(); i++) {
            SagaNet.Skill k = s.all().get(i + this.down);
            if (k.rank() == 0 || !this.over(event.x(), event.y(), this.leftPos + 8 + LIST - 22, this.listTop() + i * (ROW + 1))) continue;
            Ui.click(k.on() ? 0.9F : 1.3F);
            this.set(k.id());
            return true;
        }
        // the slots of a window are one big field now, and it lies over all that is drawn between them: buttons come first
        for (var child : List.copyOf(this.children())) if (child instanceof Press press && press.isMouseOver(event.x(), event.y())) return press.mouseClicked(event, twice) || super.mouseClicked(event, twice);
        return super.mouseClicked(event, twice);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (page == Page.SKILLS) {
            this.down = Math.clamp(this.down - (int) Math.signum(scrollY), 0, this.most());
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        if (page != Page.THINGS) return;
        Slot over = this.getRawHoveredSlot();
        if (over == null) return;
        ItemStack carried = this.menu.getCarried();
        Companion body = this.body();
        Component who = body == null ? this.title : Component.literal(body.getName().getString().split(" ")[0]);
        if (over.index < PackMenu.PACK && !over.hasItem()) {
            Component no = carried.isEmpty() ? null : over.mayPlace(carried) ? null : over.index >= PackMenu.WORN ? this.refuses(over, carried) : null;
            g.setTooltipForNextFrame(this.font, no == null ? Ui.tooltip(this.place(over.index)) : Ui.tooltip(this.place(over.index), Component.empty().append(no).withColor(0xE88A7A)), g.mouseX(), g.mouseY());
            return;
        }
        // before it is tried: this one is not for them
        if (over.index < PackMenu.PACK || !over.hasItem() || !carried.isEmpty()) return;
        Component why = Charms.why(over.getItem());
        if (why == null) return;
        List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
        for (Component line : getTooltipFromItem(this.minecraft, over.getItem())) lines.add(line.getVisualOrderText());
        lines.addAll(Ui.tooltip(text("not", who, why).withColor(0xE88A7A)));
        g.setTooltipForNextFrame(this.font, lines, g.mouseX(), g.mouseY());
    }

    /** Why it does not go into that place. */
    @Nullable
    private Component refuses(Slot over, ItemStack stack) {
        Component why = Charms.why(stack);
        if (why != null) return why;
        for (int i = PackMenu.WORN; i < PackMenu.PACK; i++) if (this.menu.slots.get(i).getItem().is(stack.getItem())) return Component.translatable("bond.dragon_realms.charm.no.same");
        return null;
    }

}
