package dragonrealms.bond.client;

import dragonheroes.client.HeroScreen;
import dragonheroes.client.Ui;
import dragonrealms.bond.BondNet;
import dragonrealms.people.Guise;
import dragonrealms.people.client.Portraits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** In the sheet of the hero: the band and the family on the left, friends on the right; and where all of them are. */
final class BondPage implements HeroScreen.Page {
    private static final int ROW = 26;

    private record Bell(int x, int y, int w, int h, long soul) {
    }

    private static BondNet.Everybody all = new BondNet.Everybody(List.of(), 2);
    private final List<Bell> bells = new ArrayList<>();
    /** of the family and of the friends */
    private final int[] down = new int[2], most = new int[2];
    private boolean left;

    static void start() {
        BondNet.onEverybody = e -> all = e;
        HeroScreen.page(BondClient.text("page"), new BondPage());
    }

    @Override
    public void open() {
        this.down[0] = this.down[1] = 0;
        ClientPacketDistributor.sendToServer(new BondNet.Send(0));
    }

    @Override
    public void draw(GuiGraphicsExtractor g, int lx, int rx, int w, int y, int bottom) {
        this.bells.clear();
        this.left = g.mouseX() < rx - 6;
        List<BondNet.Person> band = all.people().stream().filter(p -> p.what() == 0).toList(), family = all.people().stream().filter(p -> p.what() == 1).toList(), friends = all.people().stream().filter(p -> p.what() == 2).toList();
        int at = this.title(g, BondClient.text("page.band", band.size(), all.room()), lx, y, w);
        if (band.isEmpty()) at = Ui.wrapped(g, BondClient.text("page.nobody"), lx, at, w, Ui.DIM) + 4;
        for (BondNet.Person p : band) {
            this.row(g, p, lx, at, w);
            at += ROW;
        }
        if (!family.isEmpty()) {
            at = this.title(g, BondClient.text("page.family"), lx, at + 1, w);
            this.list(g, family, 0, lx, at, w, bottom);
        }
        at = this.title(g, BondClient.text("page.friends"), rx, y, w);
        if (friends.isEmpty()) Ui.wrapped(g, BondClient.text("page.friendless"), rx, at, w, Ui.DIM);
        this.list(g, friends, 1, rx, at, w, bottom);
    }

    /** As many as there is room for, from the one that the wheel has brought to the top. */
    private void list(GuiGraphicsExtractor g, List<BondNet.Person> people, int side, int x, int y, int w, int bottom) {
        int rows = Math.max(1, (bottom - y + 6) / ROW);
        this.most[side] = Math.max(0, people.size() - rows);
        this.down[side] = Math.clamp(this.down[side], 0, this.most[side]);
        for (int i = 0; i < Math.min(people.size() - this.down[side], rows); i++) this.row(g, people.get(this.down[side] + i), x, y + i * ROW, w);
        if (this.most[side] > 0) Ui.smallRight(g, Component.literal(this.down[side] + 1 + "-" + Math.min(people.size(), this.down[side] + rows) + " / " + people.size()), x + w, y - 18, Ui.DIM);
    }

    private int title(GuiGraphicsExtractor g, Component text, int x, int y, int w) {
        Ui.fitted(g, text, x + w / 2F, y, w, Ui.GOLD);
        Ui.divider(g, x, y + 10, w);
        return y + 20;
    }

    private void row(GuiGraphicsExtractor g, BondNet.Person p, int x, int y, int w) {
        Minecraft mc = Minecraft.getInstance();
        g.fill(x, y, x + 20, y + 20, 0x90100C0C);
        g.outline(x, y, 20, 20, 0xFF6A5230);
        if (p.entity() >= 0 && mc.level.getEntity(p.entity()) instanceof LivingEntity e && e.isAlive()) Portraits.head(g, e, x + 1, y + 1, 18);
        else if (BondClient.everybody().stream().anyMatch(m -> m.soul() == p.soul()) && BondClient.doll(p.soul(), p.guise()) instanceof LivingEntity doll) Portraits.head(g, doll, x + 1, y + 1, 18);
        else Ui.picture(g, Ui.texture("race/" + Guise.unpack(p.guise(), p.soul()).race().id()), x + 2, y + 2, 16, 16, 0xFFC8B8A0);
        Ui.small(g, Component.literal(p.name()), x + 24, y, Ui.PALE);
        for (int i = 0; i < 5; i++) Ui.small(g, Component.literal("♥"), x + w - 30 + i * 6, y, i < p.hearts() ? 0xFFE05A5A : 0xFF3A2C28);
        if (p.love() >= 0) dragonrealms.date.client.DateClient.hearts(g, x + w - 30, y + 7, p.love(), 0xFFE86A8A);
        if (!p.idea().getString().isEmpty() && g.mouseX() >= x && g.mouseX() < x + w && g.mouseY() >= y && g.mouseY() < y + (p.call() ? 12 : 22)) {
            List<Component> lines = new ArrayList<>(List.of(Component.literal(p.name()).withColor(0xE8C878)));
            if (p.love() >= 0) lines.add(p.next().copy().withColor(0xF0A8B8));
            lines.add(p.idea().copy().withColor(0xC8B890));
            g.setTooltipForNextFrame(Ui.tooltip(lines.toArray(Component[]::new)), g.mouseX(), g.mouseY());
        }
        int bell = p.call() ? 34 : 0;
        Component line = p.line(), where = p.where();
        Ui.scaled(g, net.minecraft.locale.Language.getInstance().getVisualOrder(mc.font.substrByWidth(line, Math.round((w - 24 - (p.love() >= 0 ? 34 : 0)) / Ui.SMALL))), x + 24, y + 8, Ui.SMALL, Ui.DIM);
        Ui.scaled(g, net.minecraft.locale.Language.getInstance().getVisualOrder(mc.font.substrByWidth(where, Math.round((w - 24 - bell) / Ui.SMALL))), x + 24, y + 16, Ui.SMALL, 0xFF8AA8C8);
        if (bell == 0) return;
        int bx = x + w - 32, by = y + 13;
        boolean over = g.mouseX() >= bx && g.mouseX() < bx + 32 && g.mouseY() >= by && g.mouseY() < by + 11;
        Ui.panel(g, bx, by, 32, 11, over);
        Ui.fitted(g, BondClient.text("page.call"), bx + 16, by + 3, 28, over ? 0xFFFFF0C8 : Ui.GOLD);
        this.bells.add(new Bell(bx, by, 32, 11, p.soul()));
    }

    @Override
    public boolean click(double x, double y, int button) {
        for (Bell b : this.bells) if (x >= b.x && x < b.x + b.w && y >= b.y && y < b.y + b.h) {
            Ui.click(1.2F);
            ClientPacketDistributor.sendToServer(new BondNet.Send(b.soul));
            return true;
        }
        return false;
    }

    @Override
    public boolean scroll(double amount) {
        int side = this.left ? 0 : 1;
        this.down[side] = Math.clamp(this.down[side] - (int) Math.signum(amount), 0, this.most[side]);
        return true;
    }
}
