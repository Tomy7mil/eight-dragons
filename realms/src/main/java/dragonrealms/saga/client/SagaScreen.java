package dragonrealms.saga.client;

import dragonheroes.Growth;
import dragonheroes.client.Press;
import dragonheroes.client.Ui;
import dragonrealms.DragonRealms;
import dragonrealms.bond.Soul;
import dragonrealms.people.Citizen;
import dragonrealms.people.client.Portraits;
import dragonrealms.saga.Craft;
import dragonrealms.saga.Knack;
import dragonrealms.saga.Saga;
import dragonrealms.saga.SagaNet;
import dragonrealms.saga.SagaNet.Sheet;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The life of somebody: who they are, what they carry, what they are good at and what they have learnt. For a companion it is also where a player chooses. */
public final class SagaScreen extends Screen {
    private static final int LEFT = 126, NODE = 26, GAP = 6;
    private static final int[][] PLACES = {{0, 0}, {0, 1}, {0, 2}, {0, 3}, {1, 0}, {1, 1}, {1, 2}, {1, 3}};
    private static final Map<Object, String> ICONS = new HashMap<>();
    private static final Map<Object, ItemStack> STACKS = new HashMap<>();
    /** the page that was open the last time, null for the story */
    @Nullable
    private static Craft page;

    static {
        String s = "spartan_weaponry_unofficial:";
        Object[] all = {Craft.BLADE, "iron_sword", Craft.SHIELD, "shield", Craft.BOW, "bow", Craft.MAGIC, "enchanted_book", Craft.FAITH, "candle", Craft.SHADOW, s + "iron_dagger|leather_boots", Craft.MINING, "iron_pickaxe", Craft.WOOD, "iron_axe", Craft.LAND, "wheat", Craft.FORGE, "anvil", Craft.TRADE, "emerald", Craft.ROAD, "compass",
                Knack.SWORDPLAY, "iron_sword", Knack.HARDY, "cooked_beef", Knack.CHARGE, "goat_horn", Knack.KEEN, "flint", Knack.BOLD, "blaze_powder", Knack.SWEEP, s + "iron_greatsword|diamond_sword", Knack.FLURRY, s + "iron_rapier|golden_sword",
                Knack.WALL, "shield", Knack.PLATED, "iron_chestplate", Knack.BASH, s + "iron_battle_hammer|iron_block", Knack.STEADFAST, "bricks", Knack.TAUNT, "bell", Knack.BULWARK, "totem_of_undying",
                Knack.MARKSMAN, "bow", Knack.FLEET, "feather", Knack.DOUBLE_SHOT, "arrow", Knack.EAGLE, "spyglass", Knack.POWER_SHOT, "spectral_arrow", Knack.VOLLEY, s + "medium_arrow_quiver|crossbow",
                Knack.ARCANE, "enchanted_book", Knack.FOCUS, "amethyst_shard", Knack.NOVA, "wind_charge", Knack.ADEPT, "dragon_grimoires:arcane_grimoire|book", Knack.WARD, "heart_of_the_sea", Knack.STORM, "nether_star",
                Knack.MENDING, "glistering_melon_slice", Knack.GRACE, "ghast_tear", Knack.SMITE, "blaze_rod", Knack.ZEAL, "candle", Knack.BLESSING, "glowstone_dust", Knack.CIRCLE, "enchanted_golden_apple",
                Knack.QUIET, "leather_boots", Knack.NIMBLE, "rabbit_foot", Knack.THROW, s + "throwing_knife_iron|snowball", Knack.POISONER, "fermented_spider_eye", Knack.STEP, "ender_pearl", Knack.SMOKE, "gunpowder",
                Knack.DIGGER, "iron_pickaxe", Knack.STOUT, "iron_ingot", Knack.VEIN, "raw_gold", Knack.DEEPBORN, "deepslate", Knack.GEMS, "diamond", Knack.SEAM, "raw_iron_block",
                Knack.FELLER, "iron_axe", Knack.AXEHAND, "diamond_axe", Knack.CARPENTER, "crafting_table", Knack.WOODSMAN, "oak_sapling", Knack.TIMBER, "oak_log",
                Knack.HARVEST, "wheat", Knack.HEARTY, "bread", Knack.HUSBANDRY, "lead", Knack.HERBS, "sweet_berries", Knack.LARDER, "barrel", Knack.PLENTY, "hay_block",
                Knack.SMITHING, "anvil", Knack.HAMMERARM, "dragon_realms:smith_hammer", Knack.ARMOURER, "chainmail_chestplate", Knack.GRINDSTONE, "grindstone", Knack.MASTERWORK, "netherite_ingot", Knack.MENDER, "smithing_table",
                Knack.HAGGLER, "emerald", Knack.TONGUE, "writable_book", Knack.PURSE, "bundle", Knack.CONTACTS, "paper", Knack.MAGNATE, "gold_block",
                Knack.WAYFARER, "compass", Knack.MULE, "chest", Knack.CAPTAIN, "white_banner", Knack.CAMPER, "campfire", Knack.VETERAN, "clock"};
        for (int i = 0; i < all.length; i += 2) ICONS.put(all[i], (String) all[i + 1]);
    }

    private final Citizen who;
    private Sheet sheet;
    @Nullable
    private final Screen back;
    private int x0, y0, wide, high, age;
    @Nullable
    private Knack chosen;
    private final Map<Knack, Integer> burst = new EnumMap<>(Knack.class);

    private SagaScreen(Citizen who, Sheet sheet, @Nullable Screen back) {
        super(who.getDisplayName());
        this.who = who;
        this.sheet = sheet;
        this.back = back;
        if (page != null && sheet.crafts().get(page.ordinal()) < 0) page = null;
    }

    /** From the server: opens it, or shows what has changed. */
    public static void take(Sheet sheet) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(sheet.who()) instanceof Citizen who)) return;
        if (mc.gui.screen() instanceof SagaScreen open && open.who == who) {
            for (Knack k : Knack.values()) if (sheet.rank(k) > open.sheet.rank(k)) open.burst.put(k, 0);
            open.sheet = sheet;
            open.rebuildWidgets();
        } else mc.gui.setScreen(new SagaScreen(who, sheet, mc.gui.screen()));
    }

    /** What comes up again when this one closes. */
    @Nullable
    public Screen back() {
        return this.back;
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("gui.dragon_realms.saga." + key, with);
    }

    public static ItemStack icon(Object of) {
        return STACKS.computeIfAbsent(of, o -> Growth.thing(ICONS.getOrDefault(o, "stick")));
    }

    private static Identifier texture(String name) {
        return DragonRealms.id("textures/gui/saga/" + name + ".png");
    }

    // ---- where everything is

    @Override
    protected void init() {
        this.wide = Math.min(420, this.width - 10);
        this.high = Math.min(232, this.height - 8);
        this.x0 = (this.width - this.wide) / 2;
        this.y0 = (this.height - this.high) / 2;
        int x = this.x0 + LEFT + GAP, y = this.y0, w = this.wide - LEFT - GAP;
        this.addRenderableWidget(new Press(x, y, 66, 16, text("story"), () -> this.turn(null)).chosen(() -> page == null));
        // a tile for each craft
        int tile = (w - 66 - 4) / 12;
        for (Craft c : Craft.values()) {
            int skill = this.sheet.crafts().get(c.ordinal());
            this.addRenderableWidget(new Press(x + 70 + c.ordinal() * tile, y - 1, tile, 18, c.title(), () -> this.turn(c), (g, self, hover) -> {
                boolean on = page == c;
                if (on || hover) Ui.panel(g, self.getX(), self.getY(), self.getWidth(), 18, true);
                g.pose().pushMatrix();
                g.pose().translate(self.getX() + self.getWidth() / 2F, self.getY() + 9);
                float size = on || hover ? 0.85F : 0.72F;
                g.pose().scale(size, size);
                g.fakeItem(icon(c), -8, -8);
                g.pose().popMatrix();
                if (skill <= 0 && !on) g.fill(self.getX() + 1, self.getY() + 1, self.getX() + self.getWidth() - 1, self.getY() + 17, 0x90100C0C);
                if (hover) g.setTooltipForNextFrame(this.font, Ui.tooltip(c.title().withColor(c.color), skill < 0 ? text("unknown") : text("craft.level", skill)), g.mouseX(), g.mouseY() + 26);
            }));
        }
        int foot = this.y0 + this.high - 16;
        this.addRenderableWidget(new Press(this.x0 + this.wide - 44, foot, 44, 16, text("back"), this::onClose));
    }

    private void turn(@Nullable Craft to) {
        page = to;
        this.chosen = null;
    }

    private void ask(int what, int knack) {
        ClientPacketDistributor.sendToServer(new SagaNet.Ask(this.sheet.who(), what, knack));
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
        this.burst.replaceAll((_, t) -> t + 1);
        this.burst.values().removeIf(t -> t > 14);
        if (this.who.isRemoved() || !this.who.isAlive()) this.minecraft.gui.setScreen(null);
        // what they do meanwhile shows
        else if (this.age % 60 == 0) this.ask(SagaNet.SHOW, 0);
    }

    // ---- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fillGradient(0, 0, this.width, this.height, 0xC0100A08, 0xD8080506);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        this.person(g);
        int x = this.x0 + LEFT + GAP, y = this.y0 + 20, w = this.wide - LEFT - GAP, h = this.high - 20 - 19;
        Ui.panel(g, x, y, w, h, false);
        if (page == null) this.story(g, x, y, w, h);
        else this.tree(g, page, x, y, w, h);
        // how they choose is said in one place only: the page of their window
        if (this.sheet.yours()) Ui.fittedLeft(g, text(this.sheet.free() ? "free.hint" : "chosen.hint"), x + 2, this.y0 + this.high - 11, w - 54, Ui.DIM);
        super.extractRenderState(g);
    }

    /** Who it is, what they carry and how strong they are. */
    private void person(GuiGraphicsExtractor g) {
        int x = this.x0, y = this.y0;
        Ui.panel(g, x, y, LEFT, this.high, false);
        float mid = x + LEFT / 2F;
        Component name = Component.literal(this.who.getDisplayName().getString());
        Ui.title(g, name, mid, y + 7, Math.min(1, 104F / Math.max(1, this.font.width(Ui.serif(name)))), Ui.GOLD);
        Ui.fitted(g, Component.empty().append(this.who.guise().title()).append(" · ").append(this.who.guise().people()), mid, y + 18, LEFT - 14, Ui.PALE);
        int px = x + 29, py = y + 27, ph = 92;
        g.fill(px, py, px + 68, py + ph, 0xFF17130F);
        g.fillGradient(px + 1, py + ph / 2, px + 67, py + ph - 1, 0x00000000, 0x603A2414);
        g.outline(px - 1, py - 1, 70, ph + 2, 0xFF6A5230);
        Portraits.whole(g, this.who, px, py + 2, px + 68, py + ph - 3, -18 + (g.mouseX() - px - 34) * -0.1F);
        for (int i = 0; i < Saga.GEAR; i++) {
            int sx = PLACES[i][0] == 0 ? x + 7 : x + LEFT - 25, sy = py + 1 + PLACES[i][1] * 23;
            ItemStack stack = this.sheet.gear().get(i);
            g.fill(sx, sy, sx + 18, sy + 18, 0xFF8A6A34);
            g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF241A12);
            if (stack.isEmpty()) {
                if (this.sheet.trust() < 1 && i != Soul.WEAPON) Ui.smallCentered(g, Component.literal("?"), sx + 9, sy + 6, 0xFF6A5A48);
                continue;
            }
            g.fakeItem(stack, sx + 1, sy + 1);
            g.itemDecorations(this.font, stack, sx + 1, sy + 1);
            if (g.mouseX() >= sx && g.mouseX() < sx + 18 && g.mouseY() >= sy && g.mouseY() < sy + 18) g.setTooltipForNextFrame(this.font, stack, g.mouseX(), g.mouseY());
        }
        int by = py + ph + 6;
        Ui.small(g, text("level", this.sheet.level()), x + 9, by, Ui.GOLD);
        Ui.smallRight(g, Saga.title(this.sheet.level(), this.who.woman()), x + LEFT - 9, by, Ui.PALE);
        Ui.bar(g, x + 9, by + 8, LEFT - 18, 6, this.sheet.level() >= Saga.MOST ? 1 : this.sheet.progress(), 0xE8B84A);
        String[] keys = {"health", "blow", "armor"};
        float[] body = {this.sheet.body().get(0), this.sheet.body().get(1), this.sheet.body().get(2), this.sheet.body().get(3)};
        String[] values = {Math.round(body[0]) + " / " + Math.round(body[1]), String.valueOf(Math.round(body[2] * 10) / 10F), String.valueOf(Math.round(body[3]))};
        for (int i = 0; i < 3; i++) {
            Ui.small(g, text(keys[i]), x + 9, by + 19 + i * 10, Ui.DIM);
            Ui.smallRight(g, Component.literal(values[i]), x + LEFT - 9, by + 19 + i * 10, Ui.PALE);
        }
        int ny = by + 52;
        if (this.sheet.yours() && this.sheet.points() > 0) {
            int a = Math.round(200 + 55 * Mth.sin(this.age * 0.2F));
            Ui.wrapped(g, text(this.sheet.points() == 1 ? "point" : "points", this.sheet.points()), x + 9, ny, LEFT - 18, a << 24 | 0xFFD86A);
        } else if (this.sheet.trust() < 3) Ui.wrapped(g, text("trust." + this.sheet.trust()), x + 9, ny, LEFT - 18, Ui.DIM);
    }

    private void story(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        int ty = y + 9;
        for (Component line : this.sheet.story()) ty = Ui.wrapped(g, line, x + 11, ty, w - 22, Ui.PALE) + 3;
        Ui.divider(g, x + 10, ty, w - 20);
        ty += 11;
        List<Craft> known = new ArrayList<>(List.of(Craft.values()));
        known.removeIf(c -> this.sheet.crafts().get(c.ordinal()) <= 0);
        known.sort(Comparator.comparingInt(c -> -this.sheet.crafts().get(c.ordinal())));
        int half = (w - 26) / 2, i = 0, rows = Math.max(1, (y + h - 6 - ty) / 16);
        for (Craft c : known) {
            if (i >= rows * 2) break;
            int cx = x + 11 + i % 2 * (half + 4), cy = ty + i / 2 * 16, skill = this.sheet.crafts().get(c.ordinal());
            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().scale(0.7F, 0.7F);
            g.fakeItem(icon(c), 0, 0);
            g.pose().popMatrix();
            Ui.fittedLeft(g, c.title(), cx + 14, cy, half - 30, 0xFF000000 | c.color);
            Ui.smallRight(g, Component.literal(String.valueOf(skill)), cx + half - 2, cy, Ui.PALE);
            Ui.bar(g, cx + 14, cy + 7, half - 16, 4, skill / (float) Saga.MOST, c.color);
            i++;
        }
    }

    // ---- the tree

    private int nodeX(Knack k, int x) {
        return x + 24 + k.column * 31;
    }

    private int nodeY(Knack k, int y, int h) {
        int rows = 1;
        for (Knack o : Knack.values()) if (o.craft == k.craft) rows = Math.max(rows, o.row + 1);
        int step = Math.min(44, (h - 44) / Math.max(1, rows - 1));
        return y + h - 24 - k.row * step - (h - 44 - step * (rows - 1)) / 2;
    }

    @Nullable
    private Knack at(double mx, double my) {
        if (page == null) return null;
        int x = this.x0 + LEFT + GAP, y = this.y0 + 20, h = this.high - 39;
        for (Knack k : Knack.values()) if (k.craft == page && Math.hypot(mx - this.nodeX(k, x), my - this.nodeY(k, y, h)) < NODE / 2.0) return k;
        return null;
    }

    private void tree(GuiGraphicsExtractor g, Craft craft, int x, int y, int w, int h) {
        int tree = 176;
        g.blit(GuiPipeline.TEXTURED, texture("light"), x + 6, y + 4, 0, 0, tree, h - 8, 1, 1, 1, 1, 0x30000000 | craft.color);
        Knack over = this.at(g.mouseX(), g.mouseY());
        if (over != null) this.chosen = over;
        for (Knack k : Knack.values()) if (k.craft == craft) for (Knack need : k.needs) {
            boolean known = this.sheet.rank(k) > 0 && this.sheet.rank(need) > 0, open = this.sheet.rank(need) > 0;
            line(g, this.nodeX(need, x), this.nodeY(need, y, h), this.nodeX(k, x), this.nodeY(k, y, h), known ? 0xFFFFC85A : open ? 0xFF8A7A5A : 0xFF3E3632);
        }
        for (Knack k : Knack.values()) if (k.craft == craft) this.node(g, k, this.nodeX(k, x), this.nodeY(k, y, h), k == over);
        // what it is, at the side
        int dx = x + tree + 4, dw = w - tree - 14, dy = y + 9;
        g.fill(dx - 5, y + 8, dx - 4, y + h - 8, 0x60C89A4A);
        int skill = this.sheet.crafts().get(craft.ordinal());
        Knack k = this.chosen != null && this.chosen.craft == craft ? this.chosen : null;
        if (k == null) {
            Ui.fittedLeft(g, craft.title(), dx, dy, dw, 0xFF000000 | craft.color);
            dy = Ui.wrapped(g, skill < 0 ? text("unknown") : text("craft.level", skill), dx, dy + 10, dw, Ui.PALE) + 4;
            dy = Ui.wrapped(g, Component.translatable("craft.dragon_realms." + craft.id() + ".learns"), dx, dy, dw, Ui.DIM) + 6;
            if (this.sheet.yours()) Ui.wrapped(g, text("how"), dx, dy, dw, Ui.DIM);
            return;
        }
        int rank = this.sheet.rank(k);
        if (rank < 0) {
            Ui.fittedLeft(g, text("secret"), dx, dy, dw, Ui.DIM);
            Ui.wrapped(g, text("secret.what"), dx, dy + 10, dw, Ui.DIM);
            return;
        }
        dy = Ui.wrapped(g, k.title(), dx, dy, dw, 0xFF000000 | craft.color);
        Ui.small(g, text(k.feat() ? "feat" : "passive", rank, k.ranks), dx, dy + 1, k.feat() ? 0xFFFFB46A : Ui.DIM);
        dy += 13;
        if (rank > 0) dy = Ui.wrapped(g, k.describe(rank), dx, dy, dw, Ui.PALE) + 4;
        if (rank < k.ranks) {
            if (rank > 0) dy = Ui.wrapped(g, text("next"), dx, dy, dw, Ui.GOOD);
            dy = Ui.wrapped(g, k.describe(rank + 1), dx, dy, dw, rank > 0 ? Ui.DIM : Ui.PALE) + 4;
        }
        if (!this.sheet.yours() || rank >= k.ranks) return;
        if (this.sheet.open(k)) Ui.wrapped(g, this.sheet.points() > 0 ? text("click") : text("wait"), dx, dy, dw, this.sheet.points() > 0 ? Ui.GOOD : Ui.DIM);
        else if (k.crown() && this.sheet.spent(craft) < Knack.DEEP) Ui.wrapped(g, text("deep", Knack.DEEP, this.sheet.spent(craft)), dx, dy, dw, Ui.BAD);
        else {
            MutableComponent names = Component.empty();
            for (Knack need : k.needs) names.append(names.getSiblings().isEmpty() ? Component.empty() : text("or")).append(need.title());
            Ui.wrapped(g, text("needs", names), dx, dy, dw, Ui.BAD);
        }
    }

    private static void line(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x0, y0);
        g.pose().rotate((float) Math.atan2(y1 - y0, x1 - x0));
        int length = Math.round((float) Math.hypot(x1 - x0, y1 - y0));
        g.fill(0, -2, length, 2, 0xC0100A08);
        g.fill(0, -1, length, 1, color);
        g.pose().popMatrix();
    }

    private void node(GuiGraphicsExtractor g, Knack k, int x, int y, boolean over) {
        int rank = this.sheet.rank(k);
        boolean can = this.sheet.yours() && this.sheet.points() > 0 && this.sheet.open(k);
        String kind = k.crown() ? "crown" : k.feat() ? "feat" : "knack", state = rank > 0 ? "known" : rank == 0 && this.sheet.open(k) ? "open" : "shut";
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        float size = (over ? 1.14F : 1) * (k.crown() ? 1.18F : 1);
        g.pose().scale(size, size);
        if (can) {
            int r = Math.round(17 + 2 * Mth.sin(this.age * 0.2F));
            Ui.picture(g, texture("light"), -r, -r, 2 * r, 2 * r, 0xB0000000 | k.craft.color);
        }
        Ui.picture(g, texture(kind + "_" + state), -NODE / 2, -NODE / 2, NODE, NODE, 0xFFFFFFFF);
        if (rank < 0) Ui.scaled(g, Component.literal("?").getVisualOrderText(), -2.5F, -4, 1, 0xFF6A5E54);
        else {
            g.pose().pushMatrix();
            g.pose().scale(0.82F, 0.82F);
            g.fakeItem(icon(k), -8, -8);
            g.pose().popMatrix();
            if (rank == 0) {
                g.nextStratum();
                Ui.picture(g, texture("light"), -11, -11, 22, 22, this.sheet.open(k) ? 0x70100A08 : 0xD0100A08);
            }
            for (int i = 0; i < k.ranks; i++) g.blit(GuiPipeline.TEXTURED, texture("gem"), i * 5 - k.ranks * 5 / 2, NODE / 2 - 3, i < rank ? 0 : 8, 0, 5, 5, 8, 8, 16, 8);
        }
        Integer since = this.burst.get(k);
        if (since != null) {
            int r = 14 + since * 2, a = 220 - since * 15;
            Ui.picture(g, texture("light"), -r, -r, 2 * r, 2 * r, Math.max(0, a) << 24 | 0xFFE9A8);
        }
        g.pose().popMatrix();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        Knack k = this.at(event.x(), event.y());
        if (k != null && this.sheet.yours() && event.isLeftMouse()) {
            if (this.sheet.points() > 0 && this.sheet.open(k)) this.ask(SagaNet.LEARN, k.ordinal());
            else Ui.click(0.7F);
            return true;
        }
        return super.mouseClicked(event, twice);
    }
}
