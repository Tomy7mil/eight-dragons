package dragonpacks.client;

import dragonpacks.DragonPacks;
import dragonpacks.Pack;
import dragonpacks.UpgradeItem;
import dragonpacks.menu.PackMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The open pack: every kind is made of its own material. The upgrades are pockets on its left side. */
public class PackScreen extends AbstractContainerScreen<PackMenu> implements com.iafenvoy.iceandfire.client.HubPage {
    private static final Identifier BUTTONS = DragonPacks.id("textures/gui/buttons.png");
    private static final Identifier BENCH = DragonPacks.id("textures/gui/bench.png");
    private static final int BUTTON = 14, BUTTON_Y = 5, LAMP = 7;
    private final Identifier background, dyed;
    private final Pack pack;

    public PackScreen(PackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 220, PackMenu.inventoryY(menu.pack) + 86);
        this.pack = menu.pack;
        this.background = DragonPacks.id("textures/gui/" + this.pack.id() + ".png");
        this.dyed = this.pack.dye() == 0 ? null : DragonPacks.id("textures/gui/" + this.pack.id() + "_dye.png");
        this.titleLabelX = PackMenu.LEFT + 1;
        this.titleLabelY = 9;
        this.inventoryLabelX = PackMenu.LEFT + 1;
        this.inventoryLabelY = PackMenu.inventoryY(this.pack) - 11;
    }

    @Override
    public String hub() {
        return "pack";
    }

    @Override
    protected void init() {
        super.init();
        // room for the bin at the right and for the bench at the left
        this.leftPos = Math.max(0, Math.min(this.leftPos, this.width - this.imageWidth - 24));
        if (this.leftPos < 2 - PackMenu.BENCH_X) this.leftPos = Math.max(this.leftPos, Math.min(this.width - this.imageWidth, 2 - PackMenu.BENCH_X));
    }

    @Override
    protected boolean hasClickedOutside(double x, double y) {
        return super.hasClickedOutside(x, y) && !(this.menu.crafts() && within(x, y, this.leftPos + PackMenu.BENCH_X, this.topPos + PackMenu.BENCH_Y, PackMenu.BENCH_W, PackMenu.BENCH_H));
    }

    /** What the bench covers at the left of the window, if there is one. */
    public List<net.minecraft.client.renderer.Rect2i> bench() {
        return this.menu.crafts() ? List.of(new net.minecraft.client.renderer.Rect2i(this.leftPos + PackMenu.BENCH_X, this.topPos + PackMenu.BENCH_Y, PackMenu.BENCH_W, PackMenu.BENCH_H)) : List.of();
    }

    private int buttonX(int i) {
        return this.leftPos + PackMenu.LEFT + 162 - (3 - i) * (BUTTON + 2) + 2;
    }

    private int lampX() {
        return this.leftPos + PackMenu.POCKET_X + 5;
    }

    private int lampY(int i) {
        return this.topPos + PackMenu.POCKET_Y + i * PackMenu.POCKET + 17;
    }

    private static boolean within(double x, double y, int left, int top, int w, int h) {
        return x >= left && x < left + w && y >= top && y < top + h;
    }

    /** What the mouse is on, as the menu knows its buttons; -1 for nothing. */
    private int hovered(double x, double y) {
        for (int i = 0; i < 3; i++) if (within(x, y, this.buttonX(i), this.topPos + BUTTON_Y, BUTTON, BUTTON)) return i;
        for (int i = 0; i < this.pack.upgrades(); i++) if (this.usable(i) != null && within(x, y, this.lampX() - 3, this.lampY(i) - 1, LAMP + 6, LAMP + 2)) return PackMenu.SWITCH + i;
        return -1;
    }

    /** The upgrade of a pocket if a click on its lamp does something. */
    private UpgradeItem usable(int i) {
        return this.menu.upgrade(i).getItem() instanceof UpgradeItem item && item.upgrade.switchable ? item : null;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        g.blit(GuiPipeline.TEXTURED, this.background, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
        if (this.dyed != null) g.blit(GuiPipeline.TEXTURED, this.dyed, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 256, 0xFF000000 | this.menu.color);
        if (this.menu.crafts()) g.blit(GuiPipeline.TEXTURED, BENCH, this.leftPos + PackMenu.BENCH_X, this.topPos + PackMenu.BENCH_Y, 0, 0, PackMenu.BENCH_W, PackMenu.BENCH_H, 128, 128);
        int over = this.hovered(g.mouseX(), g.mouseY());
        for (int i = 0; i < 3; i++) g.blit(GuiPipeline.TEXTURED, BUTTONS, this.buttonX(i), this.topPos + BUTTON_Y, i == PackMenu.ALL ? 0 : i * BUTTON, (i == PackMenu.ALL ? 2 * BUTTON : 0) + (over == i ? BUTTON : 0), BUTTON, BUTTON, 64, 64);
        for (int i = 0; i < this.pack.upgrades(); i++) {
            UpgradeItem item = this.usable(i);
            if (item == null) continue;
            int kind = UpgradeItem.on(this.menu.upgrade(i)) ? 0 : 1;
            g.blit(GuiPipeline.TEXTURED, BUTTONS, this.lampX(), this.lampY(i), 28 + kind * LAMP, over == PackMenu.SWITCH + i ? LAMP : 0, LAMP, LAMP, 64, 64);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
        // the eyes of the mimic are in the way
        int room = this.pack == Pack.MIMIC ? 70 : 110;
        // long names get smaller instead of running under the buttons; only absurd ones are cut
        String name = this.font.plainSubstrByWidth(this.title.getString(), (int) (room / 0.55F));
        float size = Math.min(1, room / (float) Math.max(1, this.font.width(name)));
        g.pose().pushMatrix();
        g.pose().translate(this.titleLabelX, this.titleLabelY + 4 * (1 - size));
        g.pose().scale(size);
        g.text(this.font, name, 0, 0, 0xFFFFECC4, true);
        g.pose().popMatrix();
        if (this.menu.crafts()) {
            Component bench = Component.translatable("container.crafting");
            float fit = Math.min(1, (PackMenu.BENCH_W - 14F) / this.font.width(bench));
            g.pose().pushMatrix();
            g.pose().translate(PackMenu.BENCH_X + PackMenu.BENCH_W / 2F, PackMenu.BENCH_Y + 8 + 4 * (1 - fit));
            g.pose().scale(fit);
            g.centeredText(this.font, bench, 0, 0, 0xFFE8C878);
            g.pose().popMatrix();
        }
        g.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFFE8D4B0, true);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        int over = this.hovered(g.mouseX(), g.mouseY());
        if (over < 0) return;
        String key = "gui." + DragonPacks.ID + ".";
        if (over < PackMenu.SWITCH) {
            String name = over == PackMenu.SORT ? "sort" : over == PackMenu.STORE ? "store" : "all";
            g.setComponentTooltipForNextFrame(this.font, List.of(Component.translatable(key + name), Component.translatable(key + name + ".desc").withStyle(ChatFormatting.GRAY)), g.mouseX(), g.mouseY());
            return;
        }
        ItemStack stack = this.menu.upgrade(over - PackMenu.SWITCH);
        boolean on = UpgradeItem.on(stack);
        Component does = Component.translatable(key + (on ? "turn_off" : "turn_on")).withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED);
        g.setComponentTooltipForNextFrame(this.font, List.of(stack.getHoverName(), does), g.mouseX(), g.mouseY());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int button = this.hovered(event.x(), event.y());
        if (button < 0) return super.mouseClicked(event, doubleClick);
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
        return true;
    }

    /** The key that opens it closes it as well. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!PackKeys.OPEN.matches(event)) return super.keyPressed(event);
        this.onClose();
        return true;
    }
}
