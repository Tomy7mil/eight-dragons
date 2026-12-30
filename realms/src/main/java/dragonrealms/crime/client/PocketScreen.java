package dragonrealms.crime.client;

import dragonheroes.client.Ui;
import dragonrealms.crime.Pockets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** What there is in the pockets of somebody who does not know that one looks. */
public final class PocketScreen extends AbstractContainerScreen<Pockets.Menu> {
    PocketScreen(Pockets.Menu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 146);
        this.inventoryLabelY = 51;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        Ui.panel(g, this.leftPos, this.topPos, this.imageWidth, this.imageHeight, false);
        for (Slot slot : this.menu.slots) {
            int x = this.leftPos + slot.x - 1, y = this.topPos + slot.y - 1;
            boolean pocket = slot.index < Pockets.SLOTS;
            g.fill(x, y, x + 18, y + 18, pocket ? 0xFF8A6A34 : 0xFF3A3228);
            g.fill(x + 1, y + 1, x + 17, y + 17, pocket ? 0xFF241A12 : 0xFF17130F);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
        Ui.fitted(g, this.title, this.imageWidth / 2F, 9, this.imageWidth - 20, Ui.GOLD);
        Ui.small(g, this.playerInventoryTitle, 9, this.inventoryLabelY, Ui.DIM);
    }
}
