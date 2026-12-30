package dragonrealms.bond.client;

import dragonheroes.client.HeroScreen;
import dragonheroes.client.Ui;
import dragonrealms.bond.FamilyNet;
import dragonrealms.bond.Kinship;
import dragonrealms.friends.client.FriendClient;
import dragonrealms.people.Guise;
import dragonrealms.people.client.Portraits;
import dragonrealms.roam.client.View;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The tree of the family in the sheet of the hero, who stands in the middle: players at the left; at the right whom one shares a life with, and the children under both. */
public final class FamilyPage implements HeroScreen.Page {
    private static final int ROW = 25;
    private static final UUID NOBODY = new UUID(0, 0);

    private record Spot(int x, int y, int w, int h, Runnable action) {
    }

    static FamilyNet.Clan clan = new FamilyNet.Clan(List.of(), "", 0, 0, false);
    private final List<Spot> spots = new ArrayList<>();
    /** of the left and of the right side */
    private final int[] down = new int[2], most = new int[2];
    private boolean left;
    /** whom one is about to leave: it wants a second click */
    @Nullable
    private UUID sure;

    static void start() {
        FamilyNet.onClan = c -> clan = c;
        HeroScreen.page(text("page"), new FamilyPage());
        dragonheroes.client.ClientHeroes.sign = FamilyPage::sign;
    }

    static void clear() {
        clan = new FamilyNet.Clan(List.of(), "", 0, 0, false);
    }

    private static Component sign(FamilyNet.@Nullable Member m) {
        return m == null || m.what() == FamilyNet.SPOUSE || m.what() == FamilyNet.CHILD ? Component.empty() : Component.literal(Kinship.SIGNS[clan.sign()] + " ").withColor(Kinship.COLORS[clan.color()]);
    }

    /** The crest before the name of a player who is family; for all others nothing. */
    static Component sign(UUID player) {
        return sign(clan.all().stream().filter(m -> m.id().equals(player)).findFirst().orElse(null));
    }

    /** The same by the name, for the map. */
    public static Component sign(String player) {
        return sign(clan.all().stream().filter(m -> m.name().equals(player)).findFirst().orElse(null));
    }

    private static Component text(String key, Object... with) {
        return Component.translatable("friend.dragon_realms." + key, with);
    }

    static void send(int what, UUID who) {
        ClientPacketDistributor.sendToServer(new FamilyNet.Do(what, who));
    }

    @Override
    public void open() {
        this.down[0] = this.down[1] = 0;
        this.sure = null;
        send(FamilyNet.LOOK, NOBODY);
    }

    @Override
    public void draw(GuiGraphicsExtractor g, int lx, int rx, int w, int y, int bottom) {
        this.spots.clear();
        this.left = g.mouseX() < rx - 6;
        List<FamilyNet.Member> players = clan.all().stream().filter(m -> m.what() == FamilyNet.SIBLING || m.what() == FamilyNet.KIN || m.what() == FamilyNet.FAR).toList();
        List<FamilyNet.Member> home = new ArrayList<>(clan.all().stream().filter(m -> m.what() == FamilyNet.PARTNER || m.what() == FamilyNet.SPOUSE).toList());
        int elders = home.size();
        home.addAll(clan.all().stream().filter(m -> m.what() == FamilyNet.CHILD).toList());
        // the name of the family over the left side
        Component house = clan.house().isEmpty() ? text("page.title") : Component.empty().append(Component.literal(Kinship.SIGNS[clan.sign()] + "  ").withColor(Kinship.COLORS[clan.color()])).append(clan.house());
        int at = this.title(g, house, lx, y, w), foot = bottom - 40;
        if (clan.all().isEmpty()) Ui.wrapped(g, text("page.none", Minecraft.getInstance().options.keyShift.getTranslatedKeyMessage(), Minecraft.getInstance().options.keyUse.getTranslatedKeyMessage()), lx, at, w, Ui.DIM);
        else if (players.isEmpty()) Ui.wrapped(g, text("page.siblingless"), lx, at, w, Ui.DIM);
        this.list(g, players, 0, lx, at, w, foot, 99);
        this.settings(g, lx, foot + 2, w);
        at = this.title(g, text("page.home"), rx, y, w);
        if (home.isEmpty()) Ui.wrapped(g, text("page.childless"), rx, at, w, Ui.DIM);
        this.list(g, home, 1, rx, at, w, bottom, elders);
    }

    private int title(GuiGraphicsExtractor g, Component text, int x, int y, int w) {
        Ui.fitted(g, text, x + w / 2F, y, w, Ui.GOLD);
        Ui.divider(g, x, y + 10, w);
        return y + 20;
    }

    /** @param elders how many of them are no children: the others hang below them on a branch */
    private void list(GuiGraphicsExtractor g, List<FamilyNet.Member> all, int side, int x, int y, int w, int bottom, int elders) {
        int rows = Math.max(1, (bottom - y + 4) / ROW);
        this.most[side] = Math.max(0, all.size() - rows);
        this.down[side] = Math.clamp(this.down[side], 0, this.most[side]);
        for (int i = 0; i < Math.min(rows, all.size() - this.down[side]); i++) {
            int n = this.down[side] + i, at = y + i * ROW, in = n >= elders ? 12 : 0;
            if (in > 0) {
                boolean last = n == all.size() - 1;
                g.fill(x + 5, at - 4, x + 6, last ? at + 11 : at + ROW - 4, 0xFF6A5230);
                g.fill(x + 5, at + 10, x + 11, at + 11, 0xFF6A5230);
            }
            this.row(g, all.get(n), x + in, at, w - in);
        }
        if (this.most[side] > 0) Ui.smallRight(g, Component.literal(this.down[side] + 1 + "-" + Math.min(all.size(), this.down[side] + rows) + " / " + all.size()), x + w, y - 18, Ui.DIM);
    }

    private void row(GuiGraphicsExtractor g, FamilyNet.Member m, int x, int y, int w) {
        Minecraft mc = Minecraft.getInstance();
        boolean player = m.what() == FamilyNet.PARTNER || m.what() == FamilyNet.SIBLING || m.what() == FamilyNet.KIN || m.what() == FamilyNet.FAR, dim = player && !m.here();
        g.fill(x, y, x + 20, y + 20, 0x90100C0C);
        g.outline(x, y, 20, 20, m.what() == FamilyNet.FAR ? 0xFF4A3A26 : 0xFF6A5230);
        var races = dragonheroes.Race.values();
        if (m.entity() >= 0 && mc.level.getEntity(m.entity()) instanceof LivingEntity e && e.isAlive()) {
            if (e instanceof Player) FriendClient.bust(g, e, x + 1, y + 1, x + 19, y + 19, 25.5F, 1.67F);
            else Portraits.head(g, e, x + 1, y + 1, 18);
        } else if (!player) Ui.picture(g, Ui.texture("race/" + Guise.unpack(m.guise(), m.id().getLeastSignificantBits()).race().id()), x + 2, y + 2, 16, 16, 0xFFC8B8A0);
        else if (m.guise() >= 0 && m.guise() < races.length) Ui.picture(g, Ui.texture("race/" + races[m.guise()].id()), x + 2, y + 2, 16, 16, 0xFFC8B8A0);
        else Ui.scaled(g, Component.literal(Kinship.SIGNS[clan.sign()]).getVisualOrderText(), x + 6, y + 6, 1, 0xFF807468);
        boolean sure = m.id().equals(this.sure);
        Ui.fittedLeft(g, Component.literal(m.name()), x + 24, y + 2, w - 24 - (player ? 14 : 0), dim ? Ui.DIM : Ui.PALE);
        if (sure) Ui.fittedLeft(g, text("page.sure"), x + 24, y + 11, w - 24 - 36, 0xFFE8A878);
        else Ui.fittedLeft(g, m.line(), x + 24, y + 11, w - 24 - (player && m.here() && !m.fallen() ? 36 : 0), 0xFF8AA8C8);
        if (!player || m.what() == FamilyNet.FAR) return;
        if (sure) this.button(g, text("page.yes"), x + w - 32, y + 10, 32, () -> {
            this.sure = null;
            send(FamilyNet.LEAVE, m.id());
        });
        else if (m.here() && !m.fallen()) this.button(g, BondClient.text("page.call"), x + w - 32, y + 10, 32, () -> send(FamilyNet.CALL, m.id()));
        this.button(g, Component.literal("×"), x + w - 10, y - 1, 10, () -> this.sure = sure ? null : m.id());
    }

    private void button(GuiGraphicsExtractor g, Component text, int x, int y, int w, Runnable action) {
        boolean over = g.mouseX() >= x && g.mouseX() < x + w && g.mouseY() >= y && g.mouseY() < y + 11;
        Ui.panel(g, x, y, w, 11, over);
        Ui.fitted(g, text, x + w / 2F, y + 3, w - 3, over ? 0xFFFFF0C8 : Ui.GOLD);
        this.spots.add(new Spot(x, y, w, 11, action));
    }

    /** What one wants to be so. */
    private void settings(GuiGraphicsExtractor g, int x, int y, int w) {
        if (!clan.all().isEmpty()) {
            this.button(g, text("page.name"), x, y, w, () -> Minecraft.getInstance().gui.setScreen(new CrestScreen(Minecraft.getInstance().gui.screen(), clan)));
            this.button(g, text(clan.shut() ? "page.home.shut" : "page.home.open"), x, y + 13, w, () -> send(clan.shut() ? FamilyNet.OPEN : FamilyNet.SHUT, NOBODY));
        }
        this.button(g, text(View.QUIET.get() ? "page.quiet.on" : "page.quiet.off"), x, y + 26, w, () -> {
            View.QUIET.set(!View.QUIET.get());
            View.SPEC.save();
        });
    }

    @Override
    public boolean click(double x, double y, int button) {
        for (Spot s : List.copyOf(this.spots)) if (x >= s.x && x < s.x + s.w && y >= s.y && y < s.y + s.h) {
            Ui.click(1.2F);
            s.action.run();
            return true;
        }
        this.sure = null;
        return false;
    }

    @Override
    public boolean scroll(double amount) {
        int side = this.left ? 0 : 1;
        this.down[side] = Math.clamp(this.down[side] - (int) Math.signum(amount), 0, this.most[side]);
        return true;
    }
}
