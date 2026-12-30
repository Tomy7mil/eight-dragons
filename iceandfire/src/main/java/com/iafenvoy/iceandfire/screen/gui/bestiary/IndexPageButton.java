package com.iafenvoy.iceandfire.screen.gui.bestiary;

import com.iafenvoy.iceandfire.IceAndFire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

public class IndexPageButton extends Button {
    private final Supplier<ItemStack> icon;
    /** whether the chapter has been found; until then its name is only a faint trace on the page */
    private final boolean known;

    public IndexPageButton(int x, int y, Component buttonText, OnPress butn, Supplier<ItemStack> icon, boolean known) {
        super(x, y, 160, 32, buttonText, butn, DEFAULT_NARRATION);
        this.width = 160;
        this.height = 32;
        this.icon = icon;
        this.known = known;
    }

    @Override
    protected void extractContents(@NotNull GuiGraphicsExtractor pGuiGraphics) {
        if (!this.active) return;
        Font font = Minecraft.getInstance().font;
        int name = font.width(this.getMessage()), left = this.getX() + 9, middle = this.getY() + (this.height - 8) / 2;
        // the name in the middle of what the picture leaves, smaller if it is long
        float scale = Math.min(1, 124F / name);
        if (this.known) {
            pGuiGraphics.blit(GuiPipeline.TEXTURED, Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "textures/gui/bestiary/widgets.png"), this.getX(), this.getY(), 0, this.isHighlighted() ? 32 : 0, this.width, this.height, 256, 256);
            pGuiGraphics.item(this.icon.get(), left, this.getY() + 8);
        } else if (this.isHovered()) pGuiGraphics.setTooltipForNextFrame(font, font.split(Component.translatable("bestiary.not_found"), 170), pGuiGraphics.mouseX(), pGuiGraphics.mouseY());
        pGuiGraphics.pose().pushMatrix();
        pGuiGraphics.pose().translate(left + 18 + (126 - name * scale) / 2, middle + 4 * (1 - scale));
        pGuiGraphics.pose().scale(scale, scale);
        pGuiGraphics.text(font, this.getMessage(), 0, 0, !this.known ? 0x70705A3C : this.isHighlighted() ? 0xFF8A3A14 : 0xFF4A3420, false);
        pGuiGraphics.pose().popMatrix();
    }
}
