package dragonrealms.friends.client;

import com.mojang.blaze3d.platform.InputConstants;
import dragonheroes.client.Press;
import dragonheroes.client.Ui;
import dragonrealms.friends.FriendNet;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * The table between two who trade: one's own things at the left, those of the other one at the right, and the own bag below. A click offers a whole stack or takes it back, the other button
 * one more or one less. Nothing is moved before both have agreed to what lies there now; whoever changes something takes back both words.
 */
final class BarterScreen extends Screen {
    private static final int CELL = 18, SIDE = 4 * CELL, W = 9 * CELL + 16;
    private static final net.minecraft.resources.Identifier SLOT = net.minecraft.resources.Identifier.withDefaultNamespace("container/slot");
    final int id;
    private FriendNet.Table table;
    private int rests, left, top, flash;
    private Press deal;

    BarterScreen(FriendNet.Table table) {
        super(FriendClient.text("barter.title"));
        this.id = table.id();
        this.table = table;
        this.rests = table.rests();
    }

    void take(FriendNet.Table now) {
        // something else lies there: it is shown for a moment
        if (now.edition() != this.table.edition()) this.flash = 14;
        this.table = now;
        this.rests = now.rests();
        this.words();
    }

    void over() {
        this.minecraft.gui.setScreen(null);
    }

    private int high() {
        return 28 + 3 * CELL + 34 + 4 * CELL + 4 + 12;
    }

    @Override
    protected void init() {
        this.left = (this.width - W) / 2;
        this.top = Math.max(4, (this.height - this.high()) / 2);
        int y = this.top + 28 + 3 * CELL + 6;
        this.deal = this.addRenderableWidget(new Press(this.left + 8, y, 9 * CELL / 2 - 2, 17, Component.empty(), () -> ClientPacketDistributor.sendToServer(new FriendNet.Agree(this.id, this.table.iAgree() ? FriendNet.WAIT : this.table.edition()))));
        this.addRenderableWidget(new Press(this.left + 8 + 9 * CELL / 2 + 2, y, 9 * CELL / 2 - 2, 17, FriendClient.text("barter.stop"), this::onClose));
        this.words();
    }

    private void words() {
        if (this.deal == null) return;
        boolean any = !this.table.mine().isEmpty() || !this.table.theirs().isEmpty();
        this.deal.active = any && this.rests <= 0;
        this.deal.setMessage(FriendClient.text(this.table.iAgree() ? "barter.back" : "barter.agree"));
    }

    @Override
    public void tick() {
        if (this.rests > 0) this.rests--;
        if (this.flash > 0) this.flash--;
        this.words();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        ClientPacketDistributor.sendToServer(new FriendNet.Agree(this.id, FriendNet.LEAVE));
        super.onClose();
    }

    // ---- places

    private int bagX(int slot) {
        return this.left + 8 + slot % 9 * CELL;
    }

    /** The belt lies below the bag, as everywhere. */
    private int bagY(int slot) {
        return this.top + 28 + 3 * CELL + 34 + (slot < 9 ? 3 * CELL + 4 : (slot / 9 - 1) * CELL);
    }

    private int offered(int slot) {
        for (FriendNet.Offered o : this.table.mine()) if (o.slot() == slot) return o.count();
        return 0;
    }

    private static boolean in(double x, double y, int x0, int y0) {
        return x >= x0 && x < x0 + CELL && y >= y0 && y < y0 + CELL;
    }

    /** The place of the bag under the pointer, also where what it offers lies on the table; or -1. */
    private int slot(double x, double y) {
        for (int i = 0; i < 36; i++) if (in(x, y, this.bagX(i), this.bagY(i))) return i;
        for (int i = 0; i < this.table.mine().size(); i++) if (in(x, y, this.left + 8 + i % 4 * CELL, this.top + 28 + i / 4 * CELL)) return this.table.mine().get(i).slot();
        return -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (super.mouseClicked(event, twice)) return true;
        int slot = this.slot(event.x(), event.y());
        if (slot < 0) return false;
        ItemStack stack = this.minecraft.player.getInventory().getItem(slot);
        int now = this.offered(slot);
        boolean less = event.y() < this.top + 28 + 3 * CELL, one = event.button() == InputConstants.MOUSE_BUTTON_RIGHT;
        int then = one ? now + (less ? -1 : 1) : now > 0 ? 0 : stack.getCount();
        then = Math.clamp(then, 0, stack.getCount());
        if (then == now) return true;
        Ui.click(then > now ? 1.3F : 0.9F);
        ClientPacketDistributor.sendToServer(new FriendNet.Offer(this.id, slot, then));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.minecraft.options.keyInventory.matches(event)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    // ---- drawing

    private void cell(GuiGraphicsExtractor g, int x, int y, boolean lit) {
        g.blitSprite(GuiPipeline.TEXTURED, SLOT, x, y, CELL, CELL);
        if (lit) g.outline(x, y, CELL, CELL, 0xFFE8C878);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        Ui.panel(g, this.left, this.top, W, this.high(), false);
        Entity other = this.minecraft.level.getEntity(this.table.who());
        int right = this.left + W - 8 - SIDE, y = this.top + 28;
        Ui.fittedLeft(g, FriendClient.text("barter.mine"), this.left + 8, this.top + 9, SIDE, this.table.iAgree() ? Ui.GOOD : Ui.GOLD);
        Ui.fittedLeft(g, other == null ? Component.empty() : other.getDisplayName(), right, this.top + 9, SIDE, this.table.theyAgree() ? Ui.GOOD : Ui.GOLD);
        Ui.fittedLeft(g, FriendClient.text(this.table.iAgree() ? "barter.yes" : "barter.thinks"), this.left + 8, this.top + 18, SIDE, this.table.iAgree() ? Ui.GOOD : Ui.DIM);
        Ui.fittedLeft(g, FriendClient.text(this.table.theyAgree() ? "barter.yes" : "barter.thinks"), right, this.top + 18, SIDE, this.table.theyAgree() ? Ui.GOOD : Ui.DIM);
        ItemStack hover = ItemStack.EMPTY;
        for (int i = 0; i < 12; i++) {
            int x0 = this.left + 8 + i % 4 * CELL, x1 = right + i % 4 * CELL, y0 = y + i / 4 * CELL;
            this.cell(g, x0, y0, this.table.iAgree());
            this.cell(g, x1, y0, this.table.theyAgree() || this.flash > 0 && this.flash % 6 > 2);
            if (i < this.table.mine().size()) {
                FriendNet.Offered o = this.table.mine().get(i);
                ItemStack stack = this.minecraft.player.getInventory().getItem(o.slot()).copyWithCount(o.count());
                this.item(g, stack, x0, y0);
                if (in(g.mouseX(), g.mouseY(), x0, y0)) hover = stack;
            }
            if (i < this.table.theirs().size()) {
                ItemStack stack = this.table.theirs().get(i);
                this.item(g, stack, x1, y0);
                if (in(g.mouseX(), g.mouseY(), x1, y0)) hover = stack;
            }
        }
        Ui.smallCentered(g, Component.literal("⇄"), this.left + W / 2F, y + CELL + 5, Ui.GOLD);
        Component note = this.table.note().getString().isEmpty() ? FriendClient.text("barter.how") : this.table.note();
        Ui.fitted(g, note, this.left + W / 2F, y + 3 * CELL + 25, W - 16, this.table.note().getString().isEmpty() ? Ui.DIM : Ui.BAD);
        for (int i = 0; i < 36; i++) {
            int x0 = this.bagX(i), y0 = this.bagY(i), gone = this.offered(i);
            this.cell(g, x0, y0, gone > 0);
            ItemStack stack = this.minecraft.player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            this.item(g, gone == 0 ? stack : stack.copyWithCount(Math.max(1, stack.getCount() - gone)), x0, y0);
            if (gone >= stack.getCount()) g.fill(x0 + 1, y0 + 1, x0 + CELL - 2, y0 + CELL - 2, 0xA0181008);
            if (in(g.mouseX(), g.mouseY(), x0, y0)) hover = stack;
        }
        super.extractRenderState(g);
        if (!hover.isEmpty()) g.setTooltipForNextFrame(this.font, hover, g.mouseX(), g.mouseY());
    }

    private void item(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
        g.item(stack, x + 1, y + 1);
        g.itemDecorations(this.font, stack, x + 1, y + 1);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fillGradient(0, 0, this.width, this.height, 0x60080604, 0xA0080604);
    }
}
