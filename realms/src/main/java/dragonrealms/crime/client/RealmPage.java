package dragonrealms.crime.client;

import dragonheroes.client.HeroScreen;
import dragonheroes.client.Ui;
import dragonrealms.crime.Payloads;
import dragonrealms.faith.Devotion;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Kind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

/** In the sheet of the hero: what they believe in, and what every place that they know thinks of them. */
final class RealmPage implements HeroScreen.Page {
    private static List<Payloads.Note> places = List.of();

    static void start() {
        Payloads.onJournal = journal -> places = journal.places();
        HeroScreen.page(LawHud.text("page"), new RealmPage());
    }

    @Override
    public void open() {
        ClientPacketDistributor.sendToServer(new Payloads.Ask());
    }

    /** where the button is, in the right column */
    private int[] button = {0, 0, 0, 0};

    @Override
    public boolean click(double x, double y, int which) {
        if (x < this.button[0] || y < this.button[1] || x >= this.button[0] + this.button[2] || y >= this.button[1] + this.button[3]) return false;
        Ui.click(1.1F);
        dragonrealms.accord.client.ChartClient.open(Minecraft.getInstance().gui.screen());
        return true;
    }

    @Override
    public void draw(GuiGraphicsExtractor g, int lx, int rx, int w, int y, int bottom) {
        Devotion mine = Devotion.of(Minecraft.getInstance().player);
        Faith faith = mine.faith();
        int at = y;
        Ui.fitted(g, LawHud.text("page.faith"), lx + w / 2F, at, w, Ui.GOLD);
        at += 12;
        Ui.divider(g, lx, at, w);
        at += 9;
        if (faith == null) Ui.wrapped(g, LawHud.text("page.none"), lx, at, w, Ui.DIM);
        else {
            Ui.fitted(g, mine.title().withColor(0xFF000000 | Ui.mix(faith.color, 0xFFFFFF, 0.2F)), lx + w / 2F, at, w, 0xFFFFFFFF);
            at += 11;
            Ui.smallCentered(g, faith.title(), lx + w / 2F, at, Ui.DIM);
            at += 10;
            float share = mine.next() < 0 ? 1 : (mine.points() - mine.from()) / (float) Math.max(1, mine.next() - mine.from());
            Ui.bar(g, lx + 4, at, w - 8, 5, share, 0xFF000000 | faith.color);
            at += 9;
            Ui.smallCentered(g, mine.next() < 0 ? LawHud.text("page.top") : LawHud.text("page.points", mine.points(), mine.next()), lx + w / 2F, at, Ui.PALE);
            at += 12;
            for (int i = 1; i <= mine.rank() && at < bottom - 20; i++) at = Ui.wrapped(g, Component.literal("▲ ").append(Devotion.perk(faith, i)), lx, at, w, Ui.GOOD) + 2;
            if (mine.pact() && at < bottom - 10) at = Ui.wrapped(g, LawHud.text("page.pact"), lx, at, w, Ui.BAD) + 2;
            if (!mine.task().none() && at < bottom - 10) Ui.wrapped(g, LawHud.text("page.task", mine.task().text()), lx, at + 2, w, 0xFFFFE08A);
        }
        at = y;
        Ui.fitted(g, LawHud.text("page.places"), rx + w / 2F, at, w, Ui.GOLD);
        at += 12;
        Ui.divider(g, rx, at, w);
        at += 9;
        if (places.isEmpty()) Ui.wrapped(g, LawHud.text("page.nowhere"), rx, at, w, Ui.DIM);
        // all of them on one sheet of paper
        boolean over = g.mouseX() >= rx && g.mouseX() < rx + w && g.mouseY() >= bottom - 15 && g.mouseY() < bottom;
        this.button = new int[]{rx, bottom - 15, w, 15};
        Ui.panel(g, rx, bottom - 15, w, 15, over);
        Ui.fitted(g, LawHud.text("page.chart"), rx + w / 2F, bottom - 10, w - 8, over ? 0xFFFFF0C8 : Ui.GOLD);
        bottom -= 16;
        for (Payloads.Note place : places) {
            if (at > bottom - 26) break;
            Faith theirs = Faith.values()[place.faith() % Faith.values().length];
            Ui.small(g, Component.literal(place.name()), rx, at, 0xFF000000 | Ui.mix(theirs.color, 0xFFFFFF, 0.35F));
            Ui.small(g, LawHud.text("kind." + Kind.values()[place.kind() % Kind.values().length].id()), rx, at + 8, Ui.DIM);
            Ui.small(g, Component.literal(place.x() + ", " + place.z()), rx, at + 16, Ui.DIM);
            // from hated to loved, with nothing in the middle
            int left = rx + 50, half = (w - 52) / 2, middle = left + half, to = Math.round(half * Math.min(1, Math.abs(place.regard()) / 100F)), by = at + 18;
            g.fill(left, by, rx + w - 2, by + 2, 0xFF2A241C);
            g.fill(place.regard() < 0 ? middle - to : middle, by, place.regard() < 0 ? middle : middle + to, by + 2, place.regard() < 0 ? Ui.BAD : Ui.GOOD);
            g.fill(middle, by - 1, middle + 1, by + 3, Ui.GOLD);
            if (place.days() > 0) Ui.smallRight(g, LawHud.text("page.pardon", LawHud.days(place.days())), rx + w, at, 0xFFC8B890);
            if (place.bounty() > 0) Ui.smallRight(g, LawHud.text("page.bounty", place.bounty()), rx + w, at + 8, Ui.BAD);
            else Ui.smallRight(g, LawHud.text("regard." + LawHud.mood(place.regard())), rx + w, at + 8, Ui.PALE);
            at += 29;
        }
    }
}
