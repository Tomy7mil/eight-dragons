package dragonrealms.people.client;

import com.mojang.blaze3d.platform.InputConstants;
import dragonheroes.Hero;
import dragonrealms.DragonRealms;
import dragonrealms.people.Citizen;
import dragonrealms.people.Parley;
import dragonrealms.people.Window;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A counter: what lies there, what one could sell of what one carries, and what one has just sold and would like to have back. At the left all of it in rows, at the right the one that is chosen,
 * with what can be done with it. The way back and the way out are where they are in the window of a talk.
 */
final class ShopScreen extends Screen {
    private static final int ROW = 19;
    private static boolean runes;
    /** the leaf that is open; it is remembered, for those who go from one counter to the next */
    private static int leaf;

    /** One row of the list: a thing, or words between two parts of it. */
    private record Line(@Nullable Component caption, ItemStack one, int index) {
    }

    @Nullable
    private final TalkScreen back;
    final Citizen who;
    private Window.Shop shop;
    private int left, top, wide, high, scroll;
    /** what is chosen, as it was the last time, and whether one is asked if one means it */
    private ItemStack chosen = ItemStack.EMPTY;
    private int asks;
    /** when it was asked, and the key that is held down */
    private long since;
    private int down;

    ShopScreen(@Nullable TalkScreen back, Citizen who, Window.Shop shop) {
        super(who.getDisplayName());
        this.back = back;
        this.who = who;
        this.shop = shop;
        this.settle(true);
    }

    private static Component text(String key, Object... with) {
        return Component.translatable("shop." + DragonRealms.ID + "." + key, with);
    }

    @Nullable
    TalkScreen talk() {
        return this.back;
    }

    void take(Window.Shop shop) {
        this.shop = shop;
        this.settle(false);
        if (this.width > 0) this.rebuildWidgets();
    }

    /** Only leaves on which there is something. @param first whether the first thing is chosen; not after a deal, or a second click would sell the next one */
    private void settle(boolean first) {
        if (leaf == 0 && this.shop.wares().isEmpty() || leaf > 0 && !this.shop.buys()) leaf = this.shop.buys() ? 1 : 0;
        if (leaf == 2 && this.shop.past().isEmpty()) leaf = 1;
        List<Line> all = this.lines();
        if (all.stream().noneMatch(l -> l.caption == null && same(l.one, this.chosen))) this.chosen = first ? all.stream().filter(l -> l.caption == null).findFirst().map(Line::one).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        this.scroll = Math.clamp(this.scroll, 0, Math.max(0, all.size() - Math.max(1, this.rows())));
        this.asks = 0;
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return !a.isEmpty() && ItemStack.isSameItemSameComponents(a, b);
    }

    // ---- where everything is

    private int listTop() {
        return this.top + 43;
    }

    private int rows() {
        return Math.max(1, (this.high - 43 - 23) / ROW);
    }

    private int listWide() {
        return (this.wide - 16) * 58 / 100;
    }

    private int paneX() {
        return this.left + 8 + this.listWide() + 8;
    }

    private int paneWide() {
        return this.left + this.wide - 8 - this.paneX();
    }

    @Override
    protected void init() {
        this.wide = Math.min(384, this.width - 12);
        this.high = Math.min(226, this.height - 10);
        this.left = (this.width - this.wide) / 2;
        this.top = this.height - this.high - 5;
        this.scroll = Math.clamp(this.scroll, 0, Math.max(0, this.lines().size() - this.rows()));
        String[] names = {"buy", "sell", "undo"};
        boolean[] open = {!this.shop.wares().isEmpty(), this.shop.buys(), this.shop.buys() && !this.shop.past().isEmpty()};
        int w = 66;
        for (int i = 0; i < 3; i++) {
            int to = i;
            if (open[i] || i < 2) this.addRenderableWidget(new Leaf(this.left + 8 + i * (w + 2), this.top + 24, w, 15, text(names[i]), open[i], leaf == i, () -> this.open(to)));
        }
        int foot = this.top + this.high - 16, x0 = this.left + 8, room = this.wide - 16;
        if (this.back != null) this.addRenderableWidget(new Choice.Word(x0, foot, 70, 12, TalkScreen.text("back"), false, this::returns));
        this.addRenderableWidget(new Choice.Word(x0 + room - 70, foot, 70, 12, TalkScreen.text("bye"), true, this::onClose));
        this.deeds();
    }

    private void open(int to) {
        if (leaf == to) return;
        leaf = to;
        this.scroll = 0;
        this.chosen = ItemStack.EMPTY;
        this.settle(true);
        this.rebuildWidgets();
    }

    /** What can be done with the one that is chosen. */
    private void deeds() {
        int x = this.paneX(), w = this.paneWide(), n = 0, h = 17, y = this.top + this.high - 25;
        List<Choice> all = new ArrayList<>();
        if (leaf == 0) {
            Window.Ware ware = this.ware();
            if (ware == null) return;
            Component bar = this.bar(ware);
            all.add(new Deed(x, 0, w, h, text("deed.buy"), bar == null ? this.price(ware) : bar, !runes, bar == null, ++n, () -> this.deal(ware)));
            this.addRenderableWidget(new Leaf(x, y - h - 21, w / 2 - 1, 13, text("emeralds"), true, !runes, () -> this.pays(false)));
            this.addRenderableWidget(new Leaf(x + w / 2 + 1, y - h - 21, w / 2 - 1, 13, text("runes"), true, runes, () -> this.pays(true)));
        } else if (leaf == 1) {
            Window.Offer offer = this.offer();
            if (offer == null || offer.most() <= 0) return;
            if (this.asks > 0) {
                int many = this.asks;
                all.add(new Deed(x, 0, w, h, text("deed.sure"), Component.empty(), false, true, ++n, () -> {
                    // a second click or a key that is held down is no answer
                    if (net.minecraft.util.Util.getMillis() - this.since > 250) this.sell(offer, many);
                }));
                all.add(new Deed(x, 0, w, h, text("deed.no"), Component.empty(), false, true, ++n, () -> this.ask(0)));
            } else {
                int pile = Math.min(Math.min(offer.have(), offer.one().getMaxStackSize()), offer.most());
                all.add(new Deed(x, 0, w, h, text(offer.have() > 1 ? "deed.one" : "sell"), Component.literal(money(offer.each())), true, true, ++n, () -> this.sure(offer, 1)));
                if (pile > 1 && pile < offer.most()) all.add(new Deed(x, 0, w, h, text("deed.pile", pile), Component.literal(money(offer.pile())), true, true, ++n, () -> this.sure(offer, pile)));
                if (offer.most() > 1) all.add(new Deed(x, 0, w, h, text("deed.all", offer.most()), Component.literal(money(offer.all())), true, true, ++n, () -> this.sure(offer, offer.most())));
            }
        } else {
            Window.Past past = this.past();
            if (past == null) return;
            all.add(new Deed(x, 0, w, h, text("deed.undo"), Component.literal(money(past.paid())), true, true, ++n, () -> ClientPacketDistributor.sendToServer(new Window.Undo(this.who.getId(), past.one(), past.count()))));
        }
        // from below, so that the last one is always at the same height
        for (int i = 0; i < all.size(); i++) {
            all.get(i).setY(y - (all.size() - i) * (h + 2));
            this.addRenderableWidget(all.get(i));
        }
    }

    // ---- what is done

    private void pays(boolean in) {
        runes = in;
        this.rebuildWidgets();
    }

    private void deal(Window.Ware ware) {
        ClientPacketDistributor.sendToServer(new Window.Deal(this.who.getId(), this.shop.wares().indexOf(ware), ware.stack(), runes));
    }

    private void ask(int many) {
        this.asks = many;
        this.since = net.minecraft.util.Util.getMillis();
        this.rebuildWidgets();
    }

    private void sure(Window.Offer offer, int many) {
        if (offer.ask()) this.ask(many);
        else this.sell(offer, many);
    }

    private void sell(Window.Offer offer, int many) {
        ClientPacketDistributor.sendToServer(new Window.Sell(this.who.getId(), offer.one(), many));
    }

    /** One step back, to the talk. */
    private void returns() {
        this.minecraft.gui.setScreen(this.back);
        // the purse is not what it was
        ClientPacketDistributor.sendToServer(new Window.Pick(this.who.getId(), Parley.AGAIN));
    }

    /** The arrows go through the list: nothing else has to be lit. */
    @Override
    protected void setInitialFocus() {
    }

    @Override
    public void onClose() {
        ClientPacketDistributor.sendToServer(new Window.Bye(this.who.getId()));
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (this.who.isRemoved() || !this.who.isAlive() || this.minecraft.player.distanceToSqr(this.who) > 80) this.onClose();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int digit = event.key() >= InputConstants.KEY_NUMPAD1 && event.key() <= InputConstants.KEY_NUMPAD9 ? event.key() - InputConstants.KEY_NUMPAD1 : event.key() - InputConstants.KEY_1;
        boolean again = this.down == event.key();
        this.down = event.key();
        if (digit >= 0 && digit < 9) {
            if (again) return true;
            for (var w : this.children()) if (w instanceof Deed d && d.number == digit + 1) {
                Board.click(d.active ? 1.1F : 0.6F);
                if (d.active) d.go();
                return true;
            }
            return true;
        }
        if (event.key() == InputConstants.KEY_BACKSPACE) {
            if (this.back != null) this.returns();
            return true;
        }
        if (event.key() == InputConstants.KEY_LEFT || event.key() == InputConstants.KEY_RIGHT) {
            int to = Math.clamp(leaf + (event.key() == InputConstants.KEY_LEFT ? -1 : 1), 0, 2);
            if (to == 0 && !this.shop.wares().isEmpty() || to == 1 && this.shop.buys() || to == 2 && !this.shop.past().isEmpty()) this.open(to);
            return true;
        }
        if (event.key() == InputConstants.KEY_UP || event.key() == InputConstants.KEY_DOWN) {
            this.step(event.key() == InputConstants.KEY_UP ? -1 : 1);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        this.down = 0;
        return super.keyReleased(event);
    }

    /** The next row, which comes into sight. */
    private void step(int by) {
        List<Line> all = this.lines();
        int at = 0;
        for (int i = 0; i < all.size(); i++) if (all.get(i).caption == null && same(all.get(i).one, this.chosen)) at = i;
        for (int i = at + by; i >= 0 && i < all.size(); i += by) if (all.get(i).caption == null) {
            this.choose(all.get(i).one);
            this.scroll = Math.clamp(this.scroll, Math.max(0, i - this.rows() + 1), i);
            return;
        }
    }

    private void choose(ItemStack one) {
        this.chosen = one;
        this.asks = 0;
        this.rebuildWidgets();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        Line line = this.at(event.x(), event.y());
        if (line == null || line.caption != null) return true;
        Board.click(1.3F);
        this.choose(line.one);
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        this.scroll = Math.clamp(this.scroll - (int) Math.signum(scrollY), 0, Math.max(0, this.lines().size() - this.rows()));
        return true;
    }

    // ---- what there is

    private List<Line> lines() {
        List<Line> all = new ArrayList<>();
        if (leaf == 0) for (int i = 0; i < this.shop.wares().size(); i++) all.add(new Line(null, this.shop.wares().get(i).stack(), i));
        if (leaf == 1) {
            boolean said = false;
            for (int i = 0; i < this.shop.offers().size(); i++) {
                Window.Offer offer = this.shop.offers().get(i);
                if (!offer.wanted() && !said) {
                    all.add(new Line(text(i == 0 ? "nothing" : "unwanted"), ItemStack.EMPTY, -1));
                    said = true;
                }
                all.add(new Line(null, offer.one(), i));
            }
            if (all.isEmpty()) all.add(new Line(text("empty"), ItemStack.EMPTY, -1));
        }
        if (leaf == 2) for (int i = 0; i < this.shop.past().size(); i++) all.add(new Line(null, this.shop.past().get(i).one(), i));
        return all;
    }

    @Nullable
    private Line at(double x, double y) {
        if (x < this.left + 8 || x >= this.left + 8 + this.listWide() || y < this.listTop()) return null;
        int row = (int) ((y - this.listTop()) / ROW);
        List<Line> all = this.lines();
        return row < this.rows() && row + this.scroll < all.size() ? all.get(row + this.scroll) : null;
    }

    private Window.@Nullable Ware ware() {
        return this.shop.wares().stream().filter(w -> same(w.stack(), this.chosen)).findFirst().orElse(null);
    }

    private Window.@Nullable Offer offer() {
        return this.shop.offers().stream().filter(o -> same(o.one(), this.chosen)).findFirst().orElse(null);
    }

    private Window.@Nullable Past past() {
        return this.shop.past().stream().filter(p -> same(p.one(), this.chosen)).findFirst().orElse(null);
    }

    private Component price(Window.Ware ware) {
        return Component.literal(String.valueOf(runes ? ware.price() * this.shop.runes() : ware.price()));
    }

    /** Why it cannot be bought now, or null. */
    @Nullable
    private Component bar(Window.Ware ware) {
        var player = this.minecraft.player;
        if (ware.left() <= 0) return text("gone");
        int have = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.isEmpty()) have += ware.stack().getMaxStackSize();
            else if (ItemStack.isSameItemSameComponents(s, ware.stack())) have += s.getMaxStackSize() - s.getCount();
        }
        if (have < ware.stack().getCount()) return text("full");
        return player.isCreative() || (runes ? Hero.of(player).runes() >= ware.price() * this.shop.runes() : player.getInventory().countItem(Items.EMERALD) >= ware.price()) ? null : text("poor");
    }

    /** Thousandths of an emerald, as short as they can be read. */
    static String money(long sum) {
        if (sum % 1000 == 0) return String.valueOf(sum / 1000);
        char point = net.minecraft.client.Minecraft.getInstance().getLanguageManager().getSelected().startsWith("es") ? ',' : '.';
        if (sum < 100) return "0" + point + String.format("%02d", Math.max(1, sum / 10));
        return sum / 1000 + (sum / 100 % 10 == 0 ? "" : point + String.valueOf(sum / 100 % 10));
    }

    // ---- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fillGradient(0, 0, this.width, this.height, 0x60080606, 0xB0080606);
    }

    private static void emerald(GuiGraphicsExtractor g, float x, float y) {
        Choice.item(g, new ItemStack(Items.EMERALD), x, y, 0.7F);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        Board.sheet(g, this.left, this.top, this.wide, this.high);
        int right = this.left + this.wide - 9;
        float after = this.left + 9 + Board.title(g, this.title, this.left + 9, this.top + 8, 1.05F, Board.GOLD) + 7;
        Board.fitted(g, this.who.calling(), after, this.top + 12, Math.max(20, right - 96 - after), Board.DIM);
        // what one has
        var player = this.minecraft.player;
        Component much = Component.literal(String.valueOf(Hero.of(player).runes()));
        float x = right - this.font.width(much) * Board.SMALL;
        Board.small(g, much, x, this.top + 12, 0xFFFFE9B0);
        Board.image(g, Board.RUNE, Math.round(x) - 11, this.top + 10, 9, 9, 0xFFFFFFFF);
        much = Component.literal(String.valueOf(player.getInventory().countItem(Items.EMERALD)));
        x -= 20 + this.font.width(much) * Board.SMALL;
        Board.small(g, much, x, this.top + 12, 0xFF8AE0A4);
        emerald(g, x - 12, this.top + 9);
        g.fill(this.left + 8, this.top + 40, this.left + this.wide - 8, this.top + 41, 0x38E8C878);
        int mx = g.mouseX(), my = g.mouseY();
        Line over = this.at(mx, my);
        List<Line> all = this.lines();
        for (int i = 0; i < this.rows() && i + this.scroll < all.size(); i++) this.row(g, all.get(i + this.scroll), this.left + 8, this.listTop() + i * ROW, this.listWide() - 4, over != null && over == all.get(i + this.scroll) || over != null && over.caption == null && over.equals(all.get(i + this.scroll)));
        if (all.size() > this.rows()) {
            int long_ = this.rows() * ROW, bar = Math.max(8, long_ * this.rows() / all.size()), at = this.listTop() + (long_ - bar) * this.scroll / (all.size() - this.rows()), bx = this.left + 8 + this.listWide() - 2;
            g.fill(bx, this.listTop(), bx + 1, this.listTop() + long_, 0x30E8C878);
            g.fill(bx, at, bx + 1, at + bar, 0xC0E8C878);
        }
        this.pane(g, mx, my);
        this.foot(g);
        super.extractRenderState(g);
        // only over the picture: beside it one wants to read the list
        if (over != null && over.caption == null && mx < this.left + 30) g.setTooltipForNextFrame(this.font, over.one, mx, my);
    }

    private void foot(GuiGraphicsExtractor g) {
        if (leaf == 0) return;
        Component purse = text("purse", money(this.shop.purse()));
        if (this.shop.change() > 0) purse = Component.empty().append(purse).append("   ·   ").append(text("change", money(this.shop.change())));
        float w = this.font.width(purse) * 0.72F;
        Board.write(g, purse.getVisualOrderText(), this.left + this.wide / 2F - w / 2, this.top + this.high - 13, 0.72F, this.shop.purse() < 1000 ? Board.BAD : Board.DIM);
    }

    private void row(GuiGraphicsExtractor g, Line line, int x, int y, int w, boolean over) {
        if (line.caption != null) {
            Board.fitted(g, line.caption, x + 3, y + 8, w - 8, 0xFFA88C54);
            return;
        }
        boolean on = same(line.one, this.chosen), open = true;
        if (over || on) g.fill(x, y, x + w, y + ROW - 1, on ? 0x34E8C878 : 0x20E8C878);
        if (on) g.fill(x, y, x + 1, y + ROW - 1, 0xC0E8C878);
        Component under = Component.empty(), price = Component.empty();
        boolean small = leaf == 0 && runes;
        int color = Board.PALE;
        if (leaf == 0) {
            Window.Ware ware = this.shop.wares().get(line.index);
            open = ware.left() > 0;
            under = open ? text("left", ware.left()) : text("gone");
            price = this.price(ware);
            color = !open ? Board.OFF : this.bar(ware) == null ? Board.PALE : Board.BAD;
        } else if (leaf == 1) {
            Window.Offer offer = this.shop.offers().get(line.index);
            open = offer.wanted();
            under = !open || offer.most() <= 0 ? offer.why() : offer.have() > 1 ? each(offer) : Component.empty();
            if (open) price = Component.literal(money(offer.most() > 0 ? offer.all() : offer.each()));
            color = offer.most() > 0 ? Board.GOOD : Board.OFF;
        } else {
            Window.Past past = this.shop.past().get(line.index);
            price = Component.literal(money(past.paid()));
        }
        int count = leaf == 0 ? line.one.getCount() : leaf == 1 ? this.shop.offers().get(line.index).have() : this.shop.past().get(line.index).count();
        Choice.item(g, line.one.copyWithCount(1), x + 4, y + 1, 1);
        if (line.one.isBarVisible()) g.itemDecorations(this.font, line.one.copyWithCount(1), x + 4, y + 1);
        float right = x + w - 4;
        if (!price.getString().isEmpty()) {
            if (small) Board.image(g, Board.RUNE, Math.round(right) - 9, y + 5, 9, 9, 0xFFFFFFFF);
            else emerald(g, right - 11, y + 3);
            float n = this.font.width(price) * Board.SMALL;
            Board.small(g, price, right - 13 - n, y + 6, color);
            right -= 18 + n;
        }
        Component name = count > 1 ? Component.empty().append(line.one.getHoverName()).append(Component.literal("  ×" + count).withColor(0x9A9082)) : line.one.getHoverName();
        boolean two = !under.getString().isEmpty();
        Board.fitted(g, name, x + 24, two ? y + 3 : y + 6, right - x - 26, open ? Board.PALE : Board.OFF);
        if (!two) return;
        float scale = Math.min(0.58F, (right - x - 26) / Math.max(1, this.font.width(under)));
        Board.write(g, under.getVisualOrderText(), x + 24, y + 11.5F, scale, open ? Board.DIM : 0xFF7C6F60);
    }

    /** "3 each", or for small things how many go for one emerald. */
    private static Component each(Window.Offer offer) {
        return offer.each() >= 1000 ? text("each", money(offer.each())) : text("many", Math.ceilDiv(1000L, offer.each()));
    }

    /** The one that is chosen. */
    private void pane(GuiGraphicsExtractor g, int mx, int my) {
        int x = this.paneX(), y = this.listTop(), w = this.paneWide();
        g.fill(x - 5, y, x - 4, this.top + this.high - 22, 0x30E8C878);
        if (this.chosen.isEmpty()) {
            Board.fitted(g, text("pick"), x + 1, y + 6, w, Board.DIM);
            return;
        }
        Choice.item(g, this.chosen.copyWithCount(1), x + 1, y + 1, 2);
        int tx = x + 38;
        List<FormattedCharSequence> name = this.font.split(this.chosen.getHoverName(), Math.round((w - 38) / 0.85F));
        for (int i = 0; i < Math.min(3, name.size()); i++) Board.write(g, name.get(i), tx, y + 3 + i * 9, 0.85F, Board.PALE);
        List<Component> said = new ArrayList<>();
        Window.Ware ware = leaf == 0 ? this.ware() : null;
        Window.Offer offer = leaf == 1 ? this.offer() : null;
        Window.Past past = leaf == 2 ? this.past() : null;
        if (ware != null) {
            if (ware.stack().getCount() > 1) said.add(text("lot", ware.stack().getCount()));
            said.add(ware.left() > 0 ? text("left", ware.left()) : text("fresh"));
        }
        if (offer != null) {
            if (this.asks > 0) said.add((this.asks > 1 ? text("sure", this.asks) : text("sure.one")).copy().withColor(0xF0C08A));
            else if (offer.wanted() && offer.have() > 1) said.add(each(offer));
            if (!offer.why().getString().isEmpty()) said.add(offer.why());
            else if (this.asks == 0 && offer.most() < offer.have()) said.add(text("only", offer.most()));
        }
        if (past != null) {
            if (past.count() > 1) said.add(text("lot", past.count()));
            said.add(text("undo.why"));
        }
        float at = y + 38;
        for (Component c : said) for (FormattedCharSequence row : this.font.split(c, Math.round(w / 0.76F))) {
            Board.write(g, row, x + 1, at, 0.76F, Board.DIM);
            at += 8.5F;
        }
        // what it can do, as far as there is room above the buttons
        int low = this.top + this.high - 24;
        for (var c : this.children()) if (c instanceof Choice b && b.getX() >= x) low = Math.min(low, b.getY());
        if (this.asks == 0) {
            at += 3;
            List<FormattedCharSequence> about = new ArrayList<>();
            List<Component> all = getTooltipFromItem(this.minecraft, this.chosen);
            for (Component c : all.subList(Math.min(1, all.size()), all.size())) if (!c.getString().isBlank()) about.addAll(this.font.split(c, Math.round(w / 0.7F)));
            for (FormattedCharSequence row : about) {
                if (at + 8 > low - 3) break;
                Board.write(g, row, x + 1, at, 0.7F, Board.DIM);
                at += 8;
            }
        }
        if (mx >= x && mx < x + 34 && my >= y && my < y + 34) g.setTooltipForNextFrame(this.font, this.chosen, mx, my);
    }

    /** One of the leaves, or of two ways to pay. */
    private static final class Leaf extends Choice {
        private final boolean on;

        Leaf(int x, int y, int w, int h, Component text, boolean open, boolean on, Runnable action) {
            super(x, y, w, h, text, open, action);
            this.on = on;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
            this.ground(g, this.on);
            float scale = Math.min(0.82F, (this.getWidth() - 6F) / Math.max(1, Board.font().width(this.getMessage())));
            Board.write(g, this.getMessage().getVisualOrderText(), this.getX() + (this.getWidth() - Board.font().width(this.getMessage()) * scale) / 2, this.getY() + this.getHeight() / 2F - 4 * scale, scale, !this.active ? DIMMED : this.on || this.lit() ? LIT : Board.PALE);
        }
    }

    /** Something to do, with its number and what it brings or costs. */
    private static final class Deed extends Choice {
        final int number;
        private final Component price;
        private final boolean emeralds;
        private final Runnable run;

        Deed(int x, int y, int w, int h, Component text, Component price, boolean emeralds, boolean open, int number, Runnable run) {
            super(x, y, w, h, text, open, run);
            this.number = number;
            this.price = price;
            this.emeralds = emeralds;
            this.run = run;
        }

        void go() {
            this.run.run();
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
            this.ground(g, false);
            float x = this.getX() + 5, mid = this.getY() + this.getHeight() / 2F, right = this.getX() + this.getWidth() - 5;
            Board.write(g, Component.literal(String.valueOf(this.number)).getVisualOrderText(), x, mid - 3, 0.7F, this.active ? 0xFFA88C54 : 0xFF544C42);
            x += 9;
            if (!this.price.getString().isEmpty()) {
                if (this.active && this.emeralds) emerald(g, right - 11, mid - 6);
                else if (this.active) Board.image(g, Board.RUNE, Math.round(right) - 10, Math.round(mid) - 5, 9, 9, 0xFFFFFFFF);
                if (this.active) right -= 13;
                float n = Board.font().width(this.price) * 0.78F;
                Board.write(g, this.price.getVisualOrderText(), right - n, mid - 3, 0.78F, this.active ? Board.GOOD : Board.BAD);
                right -= n + 5;
            }
            float scale = Math.min(0.85F, (right - x) / Math.max(1, Board.font().width(this.getMessage())));
            Board.write(g, this.getMessage().getVisualOrderText(), x, mid - 4 * scale, scale, this.ink(false));
        }
    }
}
