package com.iafenvoy.iceandfire.screen.gui;

import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.gui.GuiPipeline;
import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.entity.HippogryphEntity;
import com.iafenvoy.iceandfire.screen.menu.HippogryphMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class HippogryphScreen extends AbstractContainerScreen<HippogryphMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "textures/gui/hippogryph.png");

    public HippogryphScreen(HippogryphMenu handler, Inventory playerInv, Component name) {
        super(handler, playerInv, name);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        context.text(this.font, this.menu.getHippogryph().getDisplayName().getString(), 8, 6, 0xFF404040, false);
        context.text(this.font, this.playerInventoryTitle, 8, this.imageHeight - 96 + 2, 0xFF404040, false);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float tickDelta = context.partialTicks();
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        context.blit(GuiPipeline.TEXTURED, TEXTURE, i, j, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
        HippogryphEntity hippo = this.menu.getHippogryph();
        if (hippo.isChested())
            context.blit(GuiPipeline.TEXTURED, TEXTURE, i + 79, j + 17, 0, this.imageHeight, 5 * 18, 54, 256, 256);
        EntityPortraitWidget.extractEntityInInventoryFollowsMouse(context, i + 26, j + 18, i + 77, j + 69, 17, 0.25F, hippo);
    }
}
