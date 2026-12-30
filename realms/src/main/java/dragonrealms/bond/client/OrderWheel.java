package dragonrealms.bond.client;

import dragonheroes.client.Ui;
import dragonrealms.bond.BondNet;
import dragonrealms.bond.Orders;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;
import java.util.Map;

/** Hold the key, point at one of six orders and let go. A short press: everybody here, with me. */
public final class OrderWheel extends Screen {
    private static final List<Orders> ALL = Orders.WHEEL;
    private static final Map<Orders, ItemStack> ICONS = Map.of(Orders.FOLLOW, new ItemStack(Items.LEATHER_BOOTS), Orders.WAIT, new ItemStack(Items.CLOCK), Orders.GUARD, new ItemStack(Items.SHIELD), Orders.WOOD, new ItemStack(Items.IRON_AXE), Orders.MINE, new ItemStack(Items.IRON_PICKAXE), Orders.HOUSE, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("red_bed"))));
    /** half of the width and of the height of the ring, and the size of a card, in the smallest window */
    private static final int RX = 100, RY = 51, W = 92, H = 26;
    /** the one that listens: 0 for all of them. It is remembered until the next time */
    private static long chosen;

    private final Aim aim = Aim.now();
    private int age, hovered = -1, pointer;

    OrderWheel() {
        super(BondClient.text("orders"));
        if (BondClient.mates().stream().noneMatch(m -> m.soul() == chosen)) chosen = 0;
    }

    /** The same as if it had been chosen in the wheel, from any other window. @param soul one of them, or 0 for all */
    public static void ask(Orders what, long soul) {
        // a window of somebody is closed as if one had done it oneself: the server has to know
        Screen open = Minecraft.getInstance().gui.screen();
        if (open != null) open.onClose();
        ask(what, soul, Aim.now());
    }

    private static void ask(Orders what, long soul, Aim aim) {
        Minecraft mc = Minecraft.getInstance();
        if (what == Orders.MINE) mc.gui.setScreen(new MinePanel(soul, aim));
        else if (what.asks()) mc.gui.setScreen(new WorkPanel(what, soul, aim));
        else {
            ClientPacketDistributor.sendToServer(new BondNet.Order(what.ordinal(), soul, aim.id(), aim.at()));
            if (mc.gui.screen() != null) mc.gui.setScreen(null);
        }
    }

    static ItemStack icon(Orders what) {
        return ICONS.getOrDefault(what, ItemStack.EMPTY);
    }

    @Override
    public void tick() {
        this.age++;
        // let go before the wheel was there to notice
        if (!BondClient.held() && !this.stays) {
            if (this.hovered < 0 && this.age >= 7 && this.low()) this.stays = true;
            else this.release();
        }
    }

    /** The pointer is down at the names. */
    private boolean low() {
        return this.pointer > this.names() - 2;
    }

    private void release() {
        if (this.hovered >= 0) ask(ALL.get(this.hovered), chosen, this.aim);
        else {
            if (this.age < 7) this.send(Orders.CALL);
            this.onClose();
        }
    }

    private void send(Orders order) {
        ClientPacketDistributor.sendToServer(new BondNet.Order(order.ordinal(), chosen, this.aim.id(), this.aim.at()));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fill(0, 0, this.width, this.height, 0x38080604);
    }

    // ---- the ring

    /** under the ring: the names and the button; and below that the bar with the things at hand, if there is room for all of it */
    private static final int BELOW = 40, BAR = 22;

    private int free() {
        return this.height - BELOW - (this.height >= 230 ? BAR : 0);
    }

    /** a little larger where there is room for it */
    private float grow() {
        float high = RY + H / 2F;
        return Math.clamp(Math.min(this.width / 330F, Math.min((this.free() - this.height / 2F + 14) / high, (this.height / 2F - 16) / high)), 1, 1.45F);
    }

    /** Almost in the middle of the window, where the pointer is: higher only if there is no room below. */
    private int middle() {
        return Math.min(this.height / 2 - 14, this.free() - Math.round((RY + H / 2F) * this.grow()));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        float open = Math.min(1, (this.age + g.partialTicks()) / 4), s = this.grow();
        open = 1 - (1 - open) * (1 - open);
        int cx = this.width / 2, cy = this.middle(), n = ALL.size();
        double mx = (g.mouseX() - cx) / (RX * s), my = (g.mouseY() - cy) / (RY * s), far = Math.sqrt(mx * mx + my * my);
        this.pointer = g.mouseY();
        boolean below = g.mouseY() > cy + (RY + H / 2F) * s + 2;
        this.hovered = far < 0.46 || below ? -1 : Math.floorMod((int) Math.round((Math.atan2(my, mx) + Math.PI / 2) / Mth.TWO_PI * n), n);
        for (int i = 0; i < n; i++) {
            double a = i * Mth.TWO_PI / n - Math.PI / 2;
            boolean on = i == this.hovered;
            g.pose().pushMatrix();
            g.pose().translate(cx + (float) (Math.cos(a) * RX * s * open), cy + (float) (Math.sin(a) * RY * s * open));
            g.pose().scale(s * (on ? 1.05F : 1), s * (on ? 1.05F : 1));
            Slate.plate(g, -W / 2, -H / 2, W, H, on, false);
            g.item(icon(ALL.get(i)), -W / 2 + 5, -8);
            Component word = ALL.get(i).title();
            float room = W - 29, size = Math.min(1, room / this.font.width(word));
            Ui.scaled(g, word.getVisualOrderText(), -W / 2F + 25, -4 * size, size, on ? Slate.LIT : Slate.TEXT);
            g.pose().popMatrix();
        }
        // in the middle: one line that says what the one that is pointed at does
        Component line = this.hovered >= 0 ? ALL.get(this.hovered).hint() : BondClient.text("orders.point", BondClient.key());
        var rows = this.font.split(line, Math.round(94 / Ui.SMALL));
        int y = cy - Math.round(rows.size() * 4 * s), broad = 0;
        for (var row : rows) broad = Math.max(broad, Math.round(this.font.width(row) * Ui.SMALL * s));
        // something dark behind it, to be read before snow as well
        int bx = cx - broad / 2 - 5, by = y - 4, bh = Math.round(rows.size() * 8 * s) + 6;
        g.fill(bx + 1, by, bx + broad + 9, by + bh, 0x9C100C0A);
        g.fill(bx, by + 1, bx + 1, by + bh - 1, 0x9C100C0A);
        g.fill(bx + broad + 9, by + 1, bx + broad + 10, by + bh - 1, 0x9C100C0A);
        for (var row : rows) {
            Ui.scaled(g, row, cx - this.font.width(row) * Ui.SMALL * s / 2, y, Ui.SMALL * s, this.hovered >= 0 ? Slate.TEXT : Slate.FAINT);
            y += Math.round(8 * s);
        }
        this.names(g, cx);
    }

    // ---- who listens

    private int names() {
        return Math.round(this.middle() + (RY + H / 2F) * this.grow()) + 4;
    }

    private int each() {
        int n = BondClient.mates().size() + (dragonrealms.roam.client.RoamClient.out() ? 2 : 1);
        return Math.clamp((this.width - 8) / n - 3, 30, 60);
    }

    private int left() {
        int n = BondClient.mates().size() + (dragonrealms.roam.client.RoamClient.out() ? 2 : 1);
        return this.width / 2 - (n * (this.each() + 3) - 3) / 2;
    }

    private void names(GuiGraphicsExtractor g, int cx) {
        List<BondNet.Mate> mates = BondClient.mates();
        boolean out = dragonrealms.roam.client.RoamClient.out();
        int w = this.each(), x = this.left(), y = this.names();
        for (int i = 0; i <= mates.size(); i++) {
            BondNet.Mate m = i == 0 ? null : mates.get(i - 1);
            boolean on = m == null ? chosen == 0 : m.soul() == chosen, hover = Slate.in(g.mouseX(), g.mouseY(), x, y, w, 17);
            Slate.plate(g, x, y, w, 17, on, hover);
            if (m != null) BondClient.face(g, m, x + 3, y + 2, 13);
            Ui.fitted(g, m == null ? BondClient.text("all") : Component.literal(m.name()), x + (m == null ? w / 2F : (w + 16) / 2F), y + 5.5F, m == null ? w - 6 : w - 22, on ? Slate.LIT : Slate.TEXT);
            x += w + 3;
        }
        if (out) Slate.button(g, Component.translatable("roam.dragon_realms.wheel.party"), x, y, w, 17, false, Slate.in(g.mouseX(), g.mouseY(), x, y, w, 17));
        int ew = this.trip();
        Slate.button(g, BondClient.text("orders.trip"), cx - ew / 2, y + 20, ew, 13, false, Slate.in(g.mouseX(), g.mouseY(), cx - ew / 2, y + 20, ew, 13));
    }

    private int trip() {
        return Math.round(this.font.width(BondClient.text("orders.trip")) * Ui.SMALL) + 18;
    }

    private boolean pickName(double mx, double my) {
        List<BondNet.Mate> mates = BondClient.mates();
        int w = this.each(), x = this.left(), y = this.names(), ew = this.trip();
        for (int i = 0; i <= mates.size(); i++, x += w + 3) if (Slate.in(mx, my, x, y, w, 17)) {
            chosen = i == 0 ? 0 : mates.get(i - 1).soul();
            Ui.click(1.2F);
            return true;
        }
        if (dragonrealms.roam.client.RoamClient.out() && Slate.in(mx, my, x, y, w, 17)) {
            this.minecraft.gui.setScreen(new dragonrealms.roam.client.PartyWheel());
            return true;
        }
        if (!Slate.in(mx, my, this.width / 2 - ew / 2, y + 20, ew, 13)) return false;
        Ui.click(1.2F);
        this.onClose();
        ExpeditionScreen.open(chosen);
        return true;
    }

    // ---- hands

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (!BondClient.ORDERS.matches(event)) return super.keyReleased(event);
        // over the names below the finger may let go: they are clicked
        if (this.hovered < 0 && this.age >= 7 && this.low()) {
            this.stays = true;
            return true;
        }
        this.release();
        return true;
    }

    /** the key is up, and the wheel is still there to click in */
    private boolean stays;

    @Override
    public boolean keyPressed(KeyEvent event) {
        int digit = event.key() - com.mojang.blaze3d.platform.InputConstants.KEY_1;
        if (digit >= 0 && digit <= BondClient.mates().size()) {
            chosen = digit == 0 ? 0 : BondClient.mates().get(digit - 1).soul();
            return true;
        }
        if (this.stays && BondClient.ORDERS.matches(event)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        List<BondNet.Mate> mates = BondClient.mates();
        int now = 0;
        for (int i = 0; i < mates.size(); i++) if (mates.get(i).soul() == chosen) now = i + 1;
        now = Math.floorMod(now - (int) Math.signum(scrollY), mates.size() + 1);
        chosen = now == 0 ? 0 : mates.get(now - 1).soul();
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.pickName(event.x(), event.y())) return true;
        if (this.hovered >= 0) ask(ALL.get(this.hovered), chosen, this.aim);
        else if (this.stays) this.onClose();
        return true;
    }
}
