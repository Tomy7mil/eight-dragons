package dragonpacks.client;

import dragonpacks.PackItem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A small grid with what is inside, everything alike together, and the upgrades below it. */
final class PackTooltip implements ClientTooltipComponent {
    private static final int COLUMNS = 9, ROWS = 4, CELL = 15;
    private static final float ITEM = 0.75F, TEXT = 0.5F;
    private final List<ItemStack> things = new ArrayList<>(), upgrades;

    PackTooltip(PackItem.Preview preview) {
        preview.contents().nonEmptyItemCopyStream().forEach(stack -> {
            for (ItemStack there : this.things) if (ItemStack.isSameItemSameComponents(there, stack)) {
                there.grow(stack.getCount());
                return;
            }
            this.things.add(stack);
        });
        this.things.sort((a, b) -> b.getCount() - a.getCount());
        this.upgrades = preview.upgrades().nonEmptyItemCopyStream().toList();
    }

    private int rows() {
        return Math.min(ROWS, (this.things.size() + COLUMNS - 1) / COLUMNS);
    }

    @Override
    public int getHeight(Font font) {
        return this.rows() * CELL + (this.upgrades.isEmpty() ? 0 : CELL + 1) + 3;
    }

    @Override
    public int getWidth(Font font) {
        return CELL * Math.min(COLUMNS, Math.max(this.things.size(), this.upgrades.size()));
    }

    @Override
    public void extractImage(Font font, int x, int y, int w, int h, GuiGraphicsExtractor g) {
        int shown = Math.min(this.things.size(), COLUMNS * ROWS);
        for (int i = 0; i < shown; i++) {
            int left = x + i % COLUMNS * CELL, top = y + i / COLUMNS * CELL;
            cell(g, left, top, 0x30FFE0A0);
            // the last one says how many more there are
            if (i == shown - 1 && this.things.size() > shown) small(g, font, "+" + (this.things.size() - shown + 1), left + 3, top + 5, 0xFFE8D8B0);
            else {
                item(g, this.things.get(i), left, top);
                int count = this.things.get(i).getCount();
                if (count > 1) {
                    String text = count < 1000 ? String.valueOf(count) : String.format(Locale.ROOT, "%.1fk", count / 1000F);
                    small(g, font, text, left + CELL - 1 - (int) (font.width(text) * TEXT), top + CELL - 6, 0xFFFFFFFF);
                }
            }
        }
        int top = y + this.rows() * CELL + 1;
        for (int i = 0; i < this.upgrades.size(); i++) {
            cell(g, x + i * CELL, top, 0x3080C8FF);
            item(g, this.upgrades.get(i), x + i * CELL, top);
        }
    }

    private static void cell(GuiGraphicsExtractor g, int x, int y, int color) {
        g.fill(x, y, x + CELL - 1, y + CELL - 1, color);
    }

    private static void item(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
        g.pose().pushMatrix();
        g.pose().translate(x + 1, y + 1);
        g.pose().scale(ITEM);
        g.item(stack, 0, 0);
        g.pose().popMatrix();
    }

    private static void small(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
        g.nextStratum();
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(TEXT);
        g.text(font, text, 0, 0, color, true);
        g.pose().popMatrix();
    }
}
