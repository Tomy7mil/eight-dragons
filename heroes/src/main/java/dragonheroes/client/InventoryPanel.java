package dragonheroes.client;

import dragonheroes.Config;
import dragonheroes.DragonHeroes;
import dragonheroes.Hero;
import dragonheroes.Stat;
import dragonheroes.Title;
import dragonheroes.Vocation;
import dragonheroes.mixin.client.ContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.ArrayList;
import java.util.List;

/** The hero next to the own inventory: who, how strong, and the ways to the other screens. */
@EventBusSubscriber(modid = DragonHeroes.ID, value = Dist.CLIENT)
public final class InventoryPanel extends AbstractWidget {
    private static final int WIDTH = 112, HEIGHT = 166, ROW = 13;

    private record Way(String name, Runnable open) {
    }

    private final AbstractContainerScreen<?> screen;
    private boolean shown;
    private final List<Way> ways = new ArrayList<>();

    private InventoryPanel(AbstractContainerScreen<?> screen) {
        super(0, 0, WIDTH, HEIGHT, Ui.text("sheet"));
        this.screen = screen;
        this.place();
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (Config.PANEL.get() && Minecraft.getInstance().player != null && (screen.getClass() == InventoryScreen.class || screen instanceof CreativeModeInventoryScreen)) event.addListener(new InventoryPanel((AbstractContainerScreen<?>) screen));
    }

    /** What the panel of a screen covers, so that others leave it free. */
    public static List<Rect2i> area(Screen screen) {
        for (var child : screen.children()) if (child instanceof InventoryPanel panel && panel.shown) return List.of(new Rect2i(panel.getX(), panel.getY(), WIDTH, HEIGHT));
        return List.of();
    }

    /** Left of the inventory, if there is room; it is not when the recipe book is open. */
    private void place() {
        var window = (ContainerScreenAccessor) this.screen;
        int left = window.dragon_heroes$left(), width = window.dragon_heroes$width();
        boolean moved = Math.abs(left - (this.screen.width - width) / 2) > 2;
        this.shown = left >= WIDTH + 6 && !moved;
        this.setX(left - WIDTH - 4);
        this.setY(Math.clamp(window.dragon_heroes$top() + (window.dragon_heroes$height() - HEIGHT) / 2, 2, Math.max(2, this.screen.height - HEIGHT - 2)));
    }

    private int wayWidth() {
        return (WIDTH - 16) / Math.clamp(this.ways.size(), 1, 2);
    }

    private int wayY(int i) {
        int rows = Math.ceilDiv(this.ways.size(), 2);
        return this.getY() + HEIGHT - 9 - (rows - i / 2) * ROW;
    }

    private int way(double mx, double my) {
        if (!this.shown) return -1;
        for (int i = 0; i < this.ways.size(); i++) {
            int x = this.getX() + 8 + i % 2 * this.wayWidth(), y = this.wayY(i);
            if (mx >= x && mx < x + this.wayWidth() - 1 && my >= y && my < y + ROW - 1) return i;
        }
        return -1;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
        this.place();
        if (!this.shown) return;
        LocalPlayer player = Minecraft.getInstance().player;
        Hero hero = Hero.of(player);
        int x = this.getX(), y = this.getY(), in = x + 9, right = x + WIDTH - 9;
        Ui.panel(g, x, y, WIDTH, HEIGHT, false);
        for (int i = 0; i < this.ways.size(); i++) {
            int bx = x + 8 + i % 2 * this.wayWidth(), by = this.wayY(i);
            boolean hover = this.way(g.mouseX(), g.mouseY()) == i;
            Ui.panel(g, bx, by, this.wayWidth() - 1, ROW - 1, hover);
            boolean news = this.ways.get(i).name.equals("path") && ClientHeroes.points() > 0 || this.ways.get(i).name.equals("short") && ClientHeroes.choice();
            g.pose().pushMatrix();
            g.pose().translate(bx + this.wayWidth() / 2F, by + 3.5F);
            float fit = Math.min(0.75F, (this.wayWidth() - 7F) / Minecraft.getInstance().font.width(Ui.text(this.ways.get(i).name)));
            g.pose().scale(fit, fit);
            g.centeredText(Minecraft.getInstance().font, Ui.text(this.ways.get(i).name), 0, 0, news ? 0xFFFFC83C : hover ? 0xFFFFF0C8 : Ui.GOLD);
            g.pose().popMatrix();
            if (news) Ui.dot(g, bx + this.wayWidth() - 6, by + 1);
        }
        if (!hero.born()) {
            Ui.wrapped(g, Ui.text("unborn"), in, y + 40, WIDTH - 18, Ui.PALE);
            return;
        }
        Ui.picture(g, Ui.texture("race/" + hero.look().race().id()), in - 1, y + 8, 22, 22, 0xFFFFFFFF);
        Vocation vocation = Vocation.byId(hero.vocation());
        if (vocation != null) Ui.picture(g, vocation.icon(), right - 21, y + 8, 22, 22, 0xFFFFFFFF);
        Title title = Title.byId(hero.title());
        Ui.smallCentered(g, Ui.text("level"), x + WIDTH / 2F, y + 9, Ui.DIM);
        Ui.title(g, Component.literal(String.valueOf(Stat.level(hero))), x + WIDTH / 2F, y + 16, 1.1F, Ui.GOLD);
        Component what = hero.look().race().title().append(" · ").append(vocation == null ? Component.empty() : vocation.title());
        Ui.smallCentered(g, title == null ? what : title.title(), x + WIDTH / 2F, y + 32, title == null ? Ui.PALE : 0xFFFFFFFF);
        Ui.divider(g, in, y + 39, WIDTH - 18);
        int row = y + 48;
        Stat over = null;
        for (Stat stat : Stat.values()) {
            int i = stat.ordinal(), sx = in + i % 2 * 48, sy = row + i / 2 * 10;
            Ui.picture(g, stat.icon(), sx, sy - 1, 10, 10, 0xFFFFFFFF);
            Ui.small(g, Component.literal(stat.title().getString(3).toUpperCase(java.util.Locale.ROOT)), sx + 12, sy + 1, Ui.PALE);
            Ui.smallRight(g, Component.literal(String.valueOf(stat.of(hero))), sx + 44, sy + 1, 0xFFFFFFFF);
            if (g.mouseX() >= sx && g.mouseX() < sx + 46 && g.mouseY() >= sy - 1 && g.mouseY() < sy + 10) over = stat;
        }
        Ui.divider(g, in, y + 87, WIDTH - 18);
        row = y + 93;
        List<Figures.Line> lines = Figures.of(player, hero, hero);
        for (String name : List.of("health", "mana", "damage", "armor")) {
            Component label = Ui.text(name);
            for (Figures.Line line : lines) if (line.name().equals(label)) {
                Ui.small(g, label, in, row, Ui.DIM);
                Ui.smallRight(g, Component.literal(line.now()), right, row, 0xFFFFFFFF);
                row += 7;
            }
        }
        // runes, golden when they are enough for the next level
        Ui.small(g, Ui.text("runes"), in, y + 121, Ui.DIM);
        Ui.smallRight(g, Component.literal(hero.runes() + " / " + Stat.price(Stat.level(hero))), right, y + 121, hero.runes() >= Stat.price(Stat.level(hero)) ? 0xFFFFD850 : Ui.PALE);
        int at = this.way(g.mouseX(), g.mouseY());
        if (at >= 0 && this.ways.get(at).name.equals("tidy")) g.setTooltipForNextFrame(Minecraft.getInstance().font, Ui.tooltip(Component.translatable("gui.dragon_packs.all"), Component.translatable("gui.dragon_packs.all.desc").withColor(0x9A9082)), g.mouseX(), g.mouseY());
        if (over != null) g.setTooltipForNextFrame(Minecraft.getInstance().font, Ui.tooltip(over.title().withColor(over.color), over.description()), g.mouseX(), g.mouseY());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int way = this.way(event.x(), event.y());
        if (way < 0) return false;
        Ui.click(1.1F);
        this.ways.get(way).open.run();
        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
