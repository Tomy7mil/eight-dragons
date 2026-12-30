package dragonrealms.bond.client;

import dragonheroes.client.Ui;
import dragonrealms.bond.BondNet;
import dragonrealms.bond.Orders;
import dragonrealms.roam.client.View;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** What has to be known before wood is cut, an area is kept or somebody gets a home: one thing or two to choose, as they were the last time. The key of orders once more, and off they go. */
final class WorkPanel extends Screen {
    private static final int W = 204, ROW = 21;

    /** One line of things to choose from. */
    private record Line(Component name, List<Component> all, int[] now) {
    }

    private final Orders what;
    private final Aim aim;
    private long soul;
    private final List<Line> lines = new ArrayList<>();
    private int age;

    WorkPanel(Orders what, long soul, Aim aim) {
        super(what.title());
        this.what = what;
        this.aim = aim;
        this.soul = soul;
        switch (what) {
            case WOOD -> {
                this.lines.add(numbers("around", Orders.AROUND, View.WOOD.get()));
                Component tree = tree(aim.at());
                if (aim.hit() && tree != null) this.lines.add(new Line(BondClient.text("work.panel.trees"), List.of(BondClient.text("work.panel.trees.all"), BondClient.text("work.panel.trees.this")), new int[]{0}));
            }
            case GUARD -> {
                this.lines.add(numbers("zone", Orders.ZONES, View.ZONE.get()));
                this.shows();
            }
            default -> {
            }
        }
    }

    private static Line numbers(String name, int[] all, int now) {
        int at = 0;
        List<Component> labels = new ArrayList<>();
        for (int i = 0; i < all.length; i++) {
            labels.add(Component.literal(String.valueOf(all[i])));
            if (all[i] == now) at = i;
        }
        return new Line(BondClient.text("work.panel." + name), labels, new int[]{at});
    }

    /** The tree that is pointed at, by its trunk or its leaves; or null. */
    static Component tree(BlockPos at) {
        BlockState state = Minecraft.getInstance().level.getBlockState(at);
        return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) ? state.getBlock().getName() : null;
    }

    /** The place that the area is around. */
    private BlockPos post() {
        BlockPos at = this.aim.at();
        return this.minecraft_().level.getBlockState(at).getCollisionShape(this.minecraft_().level, at).isEmpty() ? at : at.above();
    }

    private Minecraft minecraft_() {
        return Minecraft.getInstance();
    }

    private void shows() {
        ZoneRing.show(this.post(), Orders.ZONES[this.lines.getFirst().now[0]], 12);
    }

    private boolean house() {
        return this.what == Orders.HOUSE;
    }

    /** Whether it is a bed that is looked at. */
    private boolean bed() {
        return this.aim.hit() && this.minecraft_().level.getBlockState(this.aim.at()).getBlock() instanceof BedBlock;
    }

    private int left() {
        return (this.width - W) / 2;
    }

    private int high() {
        return this.house() ? 82 : 52 + this.lines.size() * ROW + 12;
    }

    private int top() {
        // the area is seen on the ground while its size is chosen: the panel leaves the middle free
        return this.what == Orders.GUARD ? Math.min(this.height - this.high() - 4, this.height * 5 / 8) : (this.height - this.high()) / 2;
    }

    @Override
    public void tick() {
        this.age++;
        if (this.what == Orders.GUARD) this.shows();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fill(0, 0, this.width, this.height, this.what == Orders.GUARD ? 0x10080604 : 0x30080604);
    }

    private int size(Line l) {
        return (W - 76) / l.all.size();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        int x = this.left(), y = this.top(), mx = g.mouseX(), my = g.mouseY();
        Slate.plate(g, x, y, W, this.high(), false, false);
        head(g, this.what, this.title, this.soul, x, y, W);
        if (this.house()) {
            Ui.fittedLeft(g, BondClient.text(this.bed() ? "house.panel.bed" : "house.panel.spot"), x + 10, y + 27, W - 20, Slate.TEXT);
            for (int i = 0; i < 2; i++) {
                int by = y + 40 + i * 18;
                Slate.button(g, BondClient.text(i == 0 ? "house.panel.stay" : "house.panel.note"), x + 10, by, W - 20, 16, i == 0, Slate.in(mx, my, x + 10, by, W - 20, 16));
            }
            return;
        }
        for (int r = 0; r < this.lines.size(); r++) {
            Line l = this.lines.get(r);
            int row = y + 26 + r * ROW, w = this.size(l);
            Ui.fittedLeft(g, l.name, x + 10, row + 6, 54, Slate.TEXT);
            for (int i = 0; i < l.all.size(); i++) Slate.button(g, l.all.get(i), x + 68 + i * w, row, w - 2, 17, i == l.now[0], Slate.in(mx, my, x + 68 + i * w, row, w - 2, 17));
        }
        int by = y + this.high() - 34;
        Slate.button(g, BondClient.text(this.what == Orders.GUARD ? "work.panel.keep" : "work.panel.go"), x + 52, by, W - 104, 17, false, Slate.in(mx, my, x + 52, by, W - 104, 17));
        Ui.fitted(g, BondClient.text(this.what == Orders.GUARD ? "work.panel.help.keep" : "work.panel.help", BondClient.ORDERS.getTranslatedKeyMessage()), this.width / 2F, by + 22, W - 24, Slate.FAINT);
    }

    /** What it is about at the left, and who is meant at the right: a click there takes the next one. */
    static void head(GuiGraphicsExtractor g, Orders what, Component title, long soul, int x, int y, int w) {
        g.item(OrderWheel.icon(what), x + 8, y + 4);
        Ui.title(g, title, x + 30 + Minecraft.getInstance().font.width(title) / 2F, y + 9, 1, Ui.GOLD);
        BondNet.Mate m = BondClient.mates().stream().filter(o -> o.soul() == soul).findFirst().orElse(null);
        Component who = m == null ? BondClient.text("all") : Component.literal(m.name());
        int wide = Math.round(Minecraft.getInstance().font.width(who) * Ui.SMALL) + (m == null ? 10 : 26);
        Slate.plate(g, x + w - wide - 7, y + 5, wide, 14, false, Slate.in(g.mouseX(), g.mouseY(), x + w - wide - 7, y + 5, wide, 14));
        if (m != null) BondClient.face(g, m, x + w - wide - 5, y + 6, 12);
        Ui.smallRight(g, who, x + w - 12, y + 9, Slate.TEXT);
    }

    /** Whether the one who is meant has been clicked. @return the next one */
    static long next(long soul, double mx, double my, int x, int y, int w) {
        if (!Slate.in(mx, my, x + w - 76, y + 4, 70, 16)) return soul;
        List<BondNet.Mate> all = BondClient.mates();
        int now = 0;
        for (int i = 0; i < all.size(); i++) if (all.get(i).soul() == soul) now = i + 1;
        now = (now + 1) % (all.size() + 1);
        Ui.click(1.2F);
        return now == 0 ? 0 : all.get(now - 1).soul();
    }

    private void go(boolean stays) {
        int much = 0, high = 0;
        switch (this.what) {
            case WOOD -> {
                View.WOOD.set(much = Orders.AROUND[this.lines.getFirst().now[0]]);
                high = this.lines.size() > 1 && this.lines.get(1).now[0] == 1 ? 1 : 0;
            }
            case GUARD -> View.ZONE.set(much = Orders.ZONES[this.lines.getFirst().now[0]]);
            default -> much = stays ? 1 : 0;
        }
        View.WOOD.save();
        ClientPacketDistributor.sendToServer(new BondNet.Job(this.what.ordinal(), this.soul, this.what == Orders.GUARD ? this.post() : this.aim.at(), this.aim.top(), this.aim.dir().get2DDataValue(), much, high, 0));
        Ui.click(1.3F);
        this.onClose();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int x = this.left(), y = this.top();
        long other = next(this.soul, event.x(), event.y(), x, y, W);
        if (other != this.soul) {
            this.soul = other;
            return true;
        }
        if (this.house()) {
            for (int i = 0; i < 2; i++) if (Slate.in(event.x(), event.y(), x + 10, y + 40 + i * 18, W - 20, 16)) {
                this.go(i == 0);
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }
        if (Slate.in(event.x(), event.y(), x + 52, y + this.high() - 34, W - 104, 17)) {
            this.go(false);
            return true;
        }
        for (int r = 0; r < this.lines.size(); r++) {
            Line l = this.lines.get(r);
            int row = y + 26 + r * ROW, i = (int) Math.floor((event.x() - x - 68) / this.size(l));
            if (event.y() < row || event.y() >= row + 17 || i < 0 || i >= l.all.size()) continue;
            l.now[0] = i;
            Ui.click(1.2F);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (this.lines.isEmpty()) return false;
        // over a line that one, and elsewhere the first
        int r = Math.clamp((int) Math.floor((y - this.top() - 26) / ROW), 0, this.lines.size() - 1);
        Line l = this.lines.get(r);
        int to = Math.clamp(l.now[0] + (int) Math.signum(scrollY), 0, l.all.size() - 1);
        if (to != l.now[0]) Ui.click(1.2F);
        l.now[0] = to;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        // the finger may still be on the key that opened the wheel
        if (key == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || key == com.mojang.blaze3d.platform.InputConstants.KEY_SPACE || this.age > 4 && BondClient.ORDERS.matches(event)) {
            this.go(true);
            return true;
        }
        return super.keyPressed(event);
    }
}
