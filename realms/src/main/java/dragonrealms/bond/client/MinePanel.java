package dragonrealms.bond.client;

import dragonheroes.client.Ui;
import dragonrealms.DragonRealms;
import dragonrealms.bond.BondNet;
import dragonrealms.bond.Minerals;
import dragonrealms.bond.Orders;
import dragonrealms.roam.client.View;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Before the first blow of the pick: which way (that of the eyes, unless one wants another), how far, how high and wide, and which minerals they take out of the walls. */
final class MinePanel extends Screen {
    private static final int W = 236, ROW = 19, CELL = 19, PER = 8;
    private static final String[] WAYS = {"flat", "down", "up", "steps_down", "steps_up"};

    private final Aim aim;
    private long soul;
    private int way, long_, high, wide, age;
    private Direction dir;
    private final List<Minerals.Kind> all = Minerals.in(Minecraft.getInstance().level);
    private final Set<String> off;
    private boolean stone;

    MinePanel(long soul, Aim aim) {
        super(Orders.MINE.title());
        this.soul = soul;
        this.aim = aim;
        this.way = aim.way();
        this.dir = aim.dir();
        this.off = new HashSet<>(List.of(View.ORES_OFF.get().split(",")));
        this.off.remove("");
        this.stone = View.KEEP.get();
        this.kept();
        this.high = at(Orders.HIGH, View.HIGH.get());
        int many = (int) Math.max(1, soul != 0 ? 1 : BondClient.mates().stream().filter(m -> m.here() && m.state() < BondNet.APART).count());
        this.wide = View.WIDE.get() <= 0 ? Math.min(many, Orders.WIDE.length) - 1 : at(Orders.WIDE, View.WIDE.get());
    }

    private static int at(int[] all, int value) {
        for (int i = 0; i < all.length; i++) if (all[i] == value) return i;
        return 0;
    }

    /** As long as the last time, for this way. */
    private void kept() {
        this.long_ = at(this.lengths(), this.way == 0 ? View.LONG.get() : this.sinks() ? View.DEEP.get() : View.RISE.get());
    }

    private boolean sinks() {
        return this.way == 1 || this.way == 3;
    }

    private boolean round() {
        return this.way == 1 || this.way == 2;
    }

    private int[] lengths() {
        return this.way == 0 ? Orders.LONG : Orders.DEEP;
    }

    private Component length(int i) {
        int n = this.lengths()[i];
        if (n > 0) return Component.literal(String.valueOf(n));
        return BondClient.text(!this.sinks() ? "mine.out" : this.minecraft_().level.dimension() == Level.OVERWORLD ? "mine.diamonds" : this.minecraft_().level.dimension() == Level.NETHER ? "mine.debris" : "mine.bottom");
    }

    private Minecraft minecraft_() {
        return Minecraft.getInstance();
    }

    // ---- where everything is

    private int rows() {
        return this.round() ? 1 : 2;
    }

    private int lines() {
        return (this.all.size() + PER - 1) / PER;
    }

    private int high() {
        return 24 + 20 + this.rows() * ROW + 4 + Math.max(this.lines() * CELL, 36) + 32;
    }

    private int left() {
        return (this.width - W) / 2;
    }

    private int top() {
        return Math.max(2, (this.height - this.high()) / 2);
    }

    private int ores() {
        return this.top() + 24 + 20 + this.rows() * ROW + 3;
    }

    @Override
    public void tick() {
        this.age++;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fill(0, 0, this.width, this.height, 0x30080604);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        int x = this.left(), y = this.top(), mx = g.mouseX(), my = g.mouseY();
        Slate.plate(g, x, y, W, this.high(), false, false);
        WorkPanel.head(g, Orders.MINE, this.title, this.soul, x, y, W);
        // which way
        int row = y + 23;
        for (int i = 0; i < WAYS.length; i++) {
            int bx = x + 9 + i * 21;
            boolean on = i == this.way, hover = Slate.in(mx, my, bx, row, 19, 18);
            Slate.plate(g, bx, row, 19, 18, on, hover);
            Ui.picture(g, DragonRealms.id("textures/gui/orders/" + WAYS[i] + ".png"), bx + 2, row + 1, 15, 15, on ? 0xFFFFE8A8 : hover ? 0xFFE8DCC4 : 0xFFA89C88);
            if (hover) g.setTooltipForNextFrame(this.font, Ui.tooltip(BondClient.text("mine." + WAYS[i]).withColor(0xE8C878), BondClient.text("mine." + WAYS[i] + ".hint")), mx, my);
        }
        Component words = BondClient.text("mine." + WAYS[this.way]);
        if (this.round()) Ui.fittedLeft(g, words, x + 118, row + 6, W - 128, Slate.LIT);
        else {
            Ui.fittedLeft(g, words, x + 118, row + 1, W - 128, Slate.LIT);
            boolean hover = this.turns(mx, my);
            Ui.fittedLeft(g, Component.literal("⟳ ").append(BondClient.text("mine.to." + this.dir.getName())), x + 118, row + 10, W - 128, hover ? Slate.LIT : 0xFFD8B878);
            if (hover) g.setTooltipForNextFrame(this.font, Ui.tooltip(BondClient.text("mine.turn")), mx, my);
        }
        // how far, how high and how wide
        row += 22;
        Ui.fittedLeft(g, BondClient.text(this.way == 0 ? "work.panel.long" : this.sinks() ? "mine.deep" : "mine.rise"), x + 9, row + 5, 40, Slate.TEXT);
        int[] all = this.lengths();
        for (int i = 0; i < all.length; i++) Slate.button(g, this.length(i), this.lengthX(i), row, this.lengthW(i), 16, i == this.long_, Slate.in(mx, my, this.lengthX(i), row, this.lengthW(i), 16));
        if (!this.round()) {
            row += ROW;
            Ui.fittedLeft(g, BondClient.text("work.panel.high"), x + 9, row + 5, 30, Slate.TEXT);
            Ui.fittedLeft(g, BondClient.text("mine.wide"), x + 125, row + 5, 30, Slate.TEXT);
            for (int i = 0; i < 4; i++) {
                Slate.button(g, Component.literal(String.valueOf(Orders.HIGH[i])), x + 40 + i * 19, row, 17, 16, i == this.high, Slate.in(mx, my, x + 40 + i * 19, row, 17, 16));
                Slate.button(g, Component.literal(String.valueOf(Orders.WIDE[i])), x + 153 + i * 19, row, 17, 16, i == this.wide, Slate.in(mx, my, x + 153 + i * 19, row, 17, 16));
            }
        }
        // what they take out of the walls
        int oy = this.ores();
        for (int i = 0; i < this.all.size(); i++) {
            Minerals.Kind k = this.all.get(i);
            int bx = x + 9 + i % PER * CELL, by = oy + i / PER * CELL;
            boolean on = !this.off.contains(k.id()), hover = Slate.in(mx, my, bx, by, 18, 18);
            Slate.plate(g, bx, by, 18, 18, false, on || hover);
            g.item(k.icon(), bx + 1, by + 1);
            if (hover) g.setTooltipForNextFrame(this.font, Ui.tooltip(k.name().copy().withColor(0xE8C878), BondClient.text(on ? "mine.taken" : "mine.left")), mx, my);
        }
        g.nextStratum();
        for (int i = 0; i < this.all.size(); i++) if (this.off.contains(this.all.get(i).id())) {
            int bx = x + 9 + i % PER * CELL, by = oy + i / PER * CELL;
            g.fill(bx + 1, by + 1, bx + 17, by + 17, Slate.in(mx, my, bx, by, 18, 18) ? 0x70140F0C : 0xA8140F0C);
        }
        int sx = this.sideX(), sw = x + W - 9 - sx;
        boolean every = this.all.stream().noneMatch(k -> this.off.contains(k.id()));
        Slate.button(g, BondClient.text(every ? "mine.none" : "mine.all"), sx, oy, sw, 17, false, Slate.in(mx, my, sx, oy, sw, 17));
        Slate.button(g, BondClient.text("mine.stone"), sx, oy + CELL, sw, 17, this.stone, Slate.in(mx, my, sx, oy + CELL, sw, 17));
        if (Slate.in(mx, my, sx, oy + CELL, sw, 17)) g.setTooltipForNextFrame(this.font, Ui.tooltip(BondClient.text(this.stone ? "mine.stone.on" : "mine.stone.off")), mx, my);
        int by = y + this.high() - 28;
        Slate.button(g, BondClient.text("work.panel.go"), x + 62, by, W - 124, 16, false, Slate.in(mx, my, x + 62, by, W - 124, 16));
        Ui.fitted(g, BondClient.text("work.panel.help", BondClient.ORDERS.getTranslatedKeyMessage()), this.width / 2F, by + 19, W - 24, Slate.FAINT);
    }

    private int sideX() {
        return this.left() + 9 + PER * CELL + 4;
    }

    /** The last one of them is a word and wider. */
    private int lengthW(int i) {
        int[] all = this.lengths();
        boolean word = all[all.length - 1] == 0;
        return !word ? 33 : i == all.length - 1 ? 66 : 26;
    }

    private int lengthX(int i) {
        int x = this.left() + 50;
        for (int k = 0; k < i; k++) x += this.lengthW(k) + 2;
        return x;
    }

    private boolean turns(double mx, double my) {
        return !this.round() && Slate.in(mx, my, this.left() + 114, this.top() + 22, W - 122, 20);
    }

    // ---- hands

    private void go() {
        int much = this.lengths()[this.long_];
        (this.way == 0 ? View.LONG : this.sinks() ? View.DEEP : View.RISE).set(much);
        if (!this.round()) {
            View.HIGH.set(Orders.HIGH[this.high]);
            View.WIDE.set(Orders.WIDE[this.wide]);
        }
        View.ORES_OFF.set(String.join(",", this.off));
        View.KEEP.set(this.stone);
        View.WOOD.save();
        List<String> wanted = new ArrayList<>();
        for (Minerals.Kind k : Minerals.all()) if (!this.off.contains(k.id())) wanted.add(k.id());
        ClientPacketDistributor.sendToServer(new BondNet.Mine(this.soul, this.aim.at(), this.aim.top(), this.way, this.dir.get2DDataValue(), much, Orders.HIGH[this.high], Orders.WIDE[this.wide], wanted, this.stone));
        Ui.click(1.3F);
        this.onClose();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int x = this.left(), y = this.top(), row = y + 23;
        long other = WorkPanel.next(this.soul, mx, my, x, y, W);
        if (other != this.soul) {
            this.soul = other;
            return true;
        }
        for (int i = 0; i < WAYS.length; i++) if (Slate.in(mx, my, x + 9 + i * 21, row, 19, 18)) {
            this.way = i;
            this.kept();
            return this.clicked();
        }
        if (this.turns(mx, my)) {
            this.dir = event.button() == 1 ? this.dir.getCounterClockWise() : this.dir.getClockWise();
            return this.clicked();
        }
        row += 22;
        for (int i = 0; i < this.lengths().length; i++) if (Slate.in(mx, my, this.lengthX(i), row, this.lengthW(i), 16)) {
            this.long_ = i;
            return this.clicked();
        }
        row += ROW;
        if (!this.round()) for (int i = 0; i < 4; i++) {
            if (Slate.in(mx, my, x + 40 + i * 19, row, 17, 16)) {
                this.high = i;
                return this.clicked();
            }
            if (Slate.in(mx, my, x + 153 + i * 19, row, 17, 16)) {
                this.wide = i;
                return this.clicked();
            }
        }
        int oy = this.ores(), sx = this.sideX(), sw = x + W - 9 - sx;
        for (int i = 0; i < this.all.size(); i++) if (Slate.in(mx, my, x + 9 + i % PER * CELL, oy + i / PER * CELL, 18, 18)) {
            String id = this.all.get(i).id();
            if (!this.off.remove(id)) this.off.add(id);
            return this.clicked();
        }
        if (Slate.in(mx, my, sx, oy, sw, 17)) {
            boolean every = this.all.stream().noneMatch(k -> this.off.contains(k.id()));
            this.off.clear();
            if (every) for (Minerals.Kind k : this.all) this.off.add(k.id());
            return this.clicked();
        }
        if (Slate.in(mx, my, sx, oy + CELL, sw, 17)) {
            this.stone = !this.stone;
            return this.clicked();
        }
        if (Slate.in(mx, my, x + 62, y + this.high() - 28, W - 124, 16)) {
            this.go();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private boolean clicked() {
        Ui.click(1.2F);
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int step = (int) Math.signum(scrollY);
        if (y < this.top() + 43) {
            this.way = Math.floorMod(this.way - step, WAYS.length);
            this.kept();
        } else if (y < this.top() + 24 + 20 + ROW || this.round()) this.long_ = Math.clamp(this.long_ + step, 0, this.lengths().length - 1);
        else if (y < this.ores()) {
            if (x < this.left() + 120) this.high = Math.clamp(this.high + step, 0, 3);
            else this.wide = Math.clamp(this.wide + step, 0, 3);
        } else return false;
        return this.clicked();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        // the finger may still be on the key that opened the wheel
        if (key == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || key == com.mojang.blaze3d.platform.InputConstants.KEY_SPACE || this.age > 4 && BondClient.ORDERS.matches(event)) {
            this.go();
            return true;
        }
        return super.keyPressed(event);
    }
}
