package dragongrimoires.client;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.spell.Inscription;
import dragongrimoires.table.SorceryMenu;
import dragongrimoires.table.SorceryMenu.Action;
import dragongrimoires.table.SorceryMenu.Offer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** The table seen from above: what lies on it at the left, and the open grimoire with its pages. */
public class SorceryScreen extends AbstractContainerScreen<SorceryMenu> {
    private static final Identifier BACKGROUND = DragonGrimoires.id("textures/gui/sorcery_table.png");
    private static final int COLUMNS = 6, ROWS = 4, CELL = 23, SHOWN = COLUMNS * ROWS, BOOK_X = 52, BOOK_Y = 24, GAP = 18;
    private final Map<Action, Button> buttons = new EnumMap<>(Action.class);
    private int spread, age;

    public SorceryScreen(SorceryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 230, 238);
        this.titleLabelX = 38;
        this.inventoryLabelY = 1000;
    }

    private static MutableComponent text(String key, Object... values) {
        return Component.translatable("gui." + DragonGrimoires.ID + "." + key, values);
    }

    @Override
    protected void init() {
        super.init();
        for (Action action : Action.values()) {
            Button button = Button.builder(text(action.name().toLowerCase(Locale.ROOT)), b -> this.press(action.ordinal())).bounds(this.leftPos + 8 + action.ordinal() * 54, this.topPos + 129, 52, 16).build();
            this.buttons.put(action, this.addRenderableWidget(button));
        }
    }

    private void press(int button) {
        if (this.menu.clickMenuButton(this.minecraft.player, button)) this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.age++;
        this.buttons.forEach((action, button) -> {
            Offer offer = this.menu.offer(action);
            button.active = offer != null && this.menu.affords(this.minecraft.player, offer);
            MutableComponent tip = text(action.name().toLowerCase(Locale.ROOT) + ".desc");
            if (offer != null) tip.append("\n").append(text("price", offer.ink(), offer.levels()).withStyle(button.active ? ChatFormatting.GREEN : ChatFormatting.RED));
            button.setTooltip(Tooltip.create(tip));
        });
        if (this.spread * SHOWN >= Math.max(1, this.menu.pages().size())) this.spread = 0;
    }

    /** the page under the mouse, or -1 */
    private int cell(double x, double y) {
        x -= this.leftPos + BOOK_X;
        y -= this.topPos + BOOK_Y;
        // the spine leaves a gap in the middle
        if (x > COLUMNS / 2 * CELL) x -= GAP;
        int column = (int) Math.floor(x / CELL), row = (int) Math.floor(y / CELL), index = this.spread * SHOWN + row * COLUMNS + column;
        return column < 0 || column >= COLUMNS || row < 0 || row >= ROWS || index >= this.menu.pages().size() ? -1 : index;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int cell = this.cell(event.x(), event.y());
        if (cell >= 0) {
            this.press(SorceryMenu.PAGE + cell);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        int spreads = (this.menu.pages().size() + SHOWN - 1) / SHOWN;
        if (spreads > 1) this.spread = Math.floorMod(this.spread - (int) Math.signum(vertical), spreads);
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        g.blit(GuiPipeline.TEXTURED, BACKGROUND, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
        List<Inscription> pages = this.menu.pages();
        int over = this.cell(g.mouseX(), g.mouseY()), x0 = this.leftPos + BOOK_X, y0 = this.topPos + BOOK_Y;
        if (pages.isEmpty()) {
            for (int side = 0; side < 2; side++) {
                int y = y0 + 22;
                for (var line : this.font.split(text(side == 0 ? "empty" : "empty2"), 64)) {
                    g.text(this.font, line, x0 + 2 + side * 87, y, 0xFF7A5A3A, false);
                    y += 10;
                }
            }
        }
        for (int i = this.spread * SHOWN; i < Math.min(pages.size(), (this.spread + 1) * SHOWN); i++) {
            int column = i % SHOWN % COLUMNS, x = x0 + column * CELL + (column >= COLUMNS / 2 ? GAP : 0), y = y0 + i % SHOWN / COLUMNS * CELL;
            Inscription page = pages.get(i);
            boolean written = i < this.menu.written(), chosen = i == this.menu.page();
            if (page == null) {
                g.outline(x + 1, y + 1, 20, 20, 0x60886644);
                g.fill(x + 10, y + 8, x + 12, y + 14, 0x40886644);
                g.fill(x + 8, y + 10, x + 14, y + 12, 0x40886644);
                continue;
            }
            int color = chosen ? 0xFFFFE060 : i == over ? 0xFFFFFFFF : written ? 0xFF000000 | page.spell().school.color : 0xFF8A6A48;
            g.fill(x + 1, y + 1, x + 21, y + 21, color);
            g.blit(page.spell().icon(), x + 2, y + 2, x + 20, y + 20, 0, 1, 0, 1);
            if (!written) g.fill(x + 2, y + 2, x + 20, y + 20, 0x50D8C090);
            for (int k = 0; k < page.runes().size(); k++) g.fill(x + 3 + k * 4, y + 17, x + 6 + k * 4, y + 20, 0xFF000000 | page.runes().get(k).color);
            if (page.level() > 1) g.text(this.font, String.valueOf(page.level()), x + 15, y + 2, 0xFFFFFFFF);
        }
        if (pages.size() > SHOWN) g.text(this.font, this.spread + 1 + "/" + (pages.size() + SHOWN - 1) / SHOWN, this.leftPos + 198, this.topPos + 6, 0xFFE8D8B0);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        int over = this.cell(g.mouseX(), g.mouseY());
        List<Inscription> pages = this.menu.pages();
        if (over >= 0 && this.menu.getCarried().isEmpty()) {
            List<Component> lines = new ArrayList<>();
            Inscription page = pages.get(over);
            if (page == null) lines.add(text("free").withStyle(ChatFormatting.GRAY));
            else {
                lines.add(page.title());
                for (var line : page.runes()) lines.add(Component.literal(" ◆ ").withColor(line.color).append(line.title()));
                lines.add(Component.translatable("tooltip." + DragonGrimoires.ID + ".numbers", page.mana(), String.format(Locale.ROOT, "%.1f", page.cooldown() / 20F), Math.round(page.strength() * 100)).withStyle(ChatFormatting.BLUE));
                if (over >= this.menu.written()) lines.add(text("printed").withStyle(ChatFormatting.DARK_GRAY));
            }
            g.setTooltipForNextFrame(this.font, lines, Optional.empty(), g.mouseX(), g.mouseY());
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
        g.text(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFE8D8B0);
    }
}
