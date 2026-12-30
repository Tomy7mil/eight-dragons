package dragonrealms.people.client;

import dragonrealms.DragonRealms;
import dragonrealms.people.Window;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** What can be clicked in the window of a talk: quiet fields without a rim, which only light up under the pointer. */
abstract class Choice extends AbstractWidget {
    static final int LIT = 0xFFFFF0C8, UNKIND = 0xFFE0A494, DIMMED = 0xFF6E665C;
    private final Runnable action;

    Choice(int x, int y, int w, int h, Component text, boolean open, Runnable action) {
        super(x, y, w, h, text);
        this.active = open;
        this.action = action;
    }

    /** The picture of a group. */
    static Identifier picture(String name) {
        return DragonRealms.id("textures/gui/talk/" + name + ".png");
    }

    boolean lit() {
        return this.active && this.isHighlighted();
    }

    void ground(GuiGraphicsExtractor g, boolean on) {
        int x = this.getX(), y = this.getY(), r = x + this.getWidth(), b = y + this.getHeight();
        g.fill(x, y, r, b, this.lit() ? 0x3CE8C878 : on ? 0x2CE8C878 : this.active ? 0x50000000 : 0x28000000);
        if (this.lit() || on) g.fill(x, b - 1, r, b, on ? 0xC0E8C878 : 0x70E8C878);
    }

    /** Whether the keys may begin with it. */
    boolean kind() {
        return false;
    }

    int ink(boolean dark) {
        return !this.active ? DIMMED : dark ? this.lit() ? 0xFFFFC4B4 : UNKIND : this.lit() ? LIT : Board.PALE;
    }

    static void item(GuiGraphicsExtractor g, ItemStack stack, float x, float y, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.fakeItem(stack, 0, 0);
        g.pose().popMatrix();
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        this.action.run();
    }

    @Override
    public void playDownSound(SoundManager sounds) {
        Board.click(1.1F);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }

    /** One line: its number, what it says, and small beside it what it costs or why it cannot be. */
    static final class Row extends Choice {
        private final Window.Button b;
        private final Component number;

        Row(int x, int y, int w, int h, Window.Button b, Component number, Runnable action) {
            super(x, y, w, h, b.label(), b.open(), action);
            this.b = b;
            this.number = number;
        }

        @Override
        boolean kind() {
            return this.active && (this.b.look() & Window.DARK) == 0;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
            this.ground(g, (this.b.look() & Window.ON) != 0);
            float x = this.getX() + 5, mid = this.getY() + this.getHeight() / 2F, right = this.getX() + this.getWidth() - 5;
            Board.write(g, this.number.getVisualOrderText(), x, mid - 3, 0.7F, this.active ? 0xFFA88C54 : 0xFF544C42);
            x += 9;
            if (!this.b.icon().isEmpty()) {
                item(g, this.b.icon(), x - 1, mid - 6.5F, 0.8F);
                x += 15;
            }
            if ((this.b.look() & Window.DOOR) != 0) {
                Board.write(g, Component.literal("›").getVisualOrderText(), right - 5, mid - 5, 1, this.lit() ? LIT : 0xFFA88C54);
                right -= 10;
            }
            float want = Board.font().width(this.b.label()) * 0.85F, all = right - x;
            int ink = this.ink((this.b.look() & Window.DARK) != 0), dim = this.active ? Board.DIM : 0xFF8A7C6A;
            if (this.b.hint().isPresent()) {
                Component hint = this.b.hint().get();
                float side = Board.font().width(hint);
                if (want + 6 + side * 0.62F > all) {
                    // not both in one row: the words, and the reason under them
                    float scale = Math.min(0.85F, all / Math.max(1, Board.font().width(this.b.label()))), small = Math.min(0.6F, all / Math.max(1, side));
                    Board.write(g, this.b.label().getVisualOrderText(), x, mid - 1.5F - 6.5F * scale, scale, ink);
                    Board.write(g, hint.getVisualOrderText(), x, mid + 2.5F, small, dim);
                    return;
                }
                float scale = Math.min(0.7F, (all - want - 6) / Math.max(1, side));
                Board.write(g, hint.getVisualOrderText(), right - side * scale, mid - 4 * scale, scale, dim);
            }
            float scale = Math.min(0.85F, all / Math.max(1, Board.font().width(this.b.label())));
            Board.write(g, this.b.label().getVisualOrderText(), x, mid - 4 * scale, scale, ink);
        }
    }

    /** One of the few large ones with which one begins. */
    static final class Card extends Choice {
        private final Window.Button b;
        private final Component number;
        private final String picture;

        /** @param picture of its group, if it has none of its own */
        Card(int x, int y, int w, int h, Window.Button b, Component number, String picture, Runnable action) {
            super(x, y, w, h, b.label(), b.open(), action);
            this.b = b;
            this.number = number;
            this.picture = picture;
        }

        @Override
        boolean kind() {
            return this.active && (this.b.look() & Window.DARK) == 0;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
            this.ground(g, false);
            int x = this.getX(), y = this.getY(), w = this.getWidth();
            Board.write(g, this.number.getVisualOrderText(), x + 5, y + 5, 0.7F, 0xFFA88C54);
            if (!this.b.icon().isEmpty()) item(g, this.b.icon(), x + w / 2F - 8, y + 6, 1);
            else if (!this.picture.isEmpty()) Board.image(g, picture(this.picture), x + w / 2 - 7, y + 7, 14, 14, this.lit() ? LIT : Board.GOLD);
            List<FormattedCharSequence> rows = Board.font().split(this.b.label(), Math.round((w - 10) / 0.88F));
            int n = Math.min(2, rows.size());
            float at = y + (this.b.hint().isPresent() ? n > 1 ? 25 : 28 : n > 1 ? 28 : 33);
            for (int i = 0; i < n; i++, at += 9) Board.write(g, rows.get(i), x + (w - Board.font().width(rows.get(i)) * 0.88F) / 2, at, 0.88F, this.ink((this.b.look() & Window.DARK) != 0));
            if (this.b.hint().isEmpty()) return;
            // in two rows if it is long, rather than too small to be read
            List<FormattedCharSequence> under = Board.font().split(this.b.hint().get(), Math.round((w - 8) / 0.7F));
            int m = Math.min(2, under.size());
            for (int i = 0; i < m; i++) Board.write(g, under.get(i), x + (w - Board.font().width(under.get(i)) * 0.7F) / 2, y + this.getHeight() - 11 - (m - 1 - i) * 7.5F + (m > 1 ? 2 : 0), 0.7F, Board.DIM);
        }
    }

    /** One of a board of pictures: the orders. */
    static final class Cell extends Choice {
        private final Window.Button b;
        private final Component number;

        Cell(int x, int y, int w, int h, Window.Button b, Component number, Runnable action) {
            super(x, y, w, h, b.label(), b.open(), action);
            this.b = b;
            this.number = number;
        }

        @Override
        boolean kind() {
            return this.active && (this.b.look() & Window.DARK) == 0;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
            this.ground(g, (this.b.look() & Window.ON) != 0);
            int x = this.getX(), y = this.getY(), w = this.getWidth(), h = this.getHeight();
            Board.write(g, this.number.getVisualOrderText(), x + 3, y + 3, 0.6F, 0xFFA88C54);
            item(g, this.b.icon(), x + 9, y + h / 2F - 8, 1);
            List<FormattedCharSequence> rows = Board.font().split(this.b.label(), Math.round((w - 31) / 0.8F));
            int n = Math.min(2, rows.size());
            float at = y + h / 2F - n * 4;
            for (int i = 0; i < n; i++, at += 8.5F) Board.write(g, rows.get(i), x + 28, at, 0.8F, this.ink(false));
            if (this.b.hint().isPresent() && this.isHovered()) g.setTooltipForNextFrame(Board.font(), Board.font().split(this.b.hint().get(), 190), g.mouseX(), g.mouseY());
        }
    }

    /** A group: a picture and a word, always in the same place. */
    static final class Door extends Choice {
        private final Window.Tab tab;
        private final boolean here;

        Door(int x, int y, int w, int h, Window.Tab tab, boolean here, Runnable action) {
            super(x, y, w, h, TalkScreen.text("topic." + tab.name()), tab.open(), action);
            this.tab = tab;
            this.here = here;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
            int x = this.getX(), y = this.getY(), w = this.getWidth();
            this.ground(g, this.here);
            int ink = !this.active ? 0xFF575047 : this.here || this.lit() ? LIT : 0xFFC9B07C;
            Board.image(g, picture(this.tab.name()), x + w / 2 - 6, y + 3, 12, 12, ink);
            float scale = Math.min(0.7F, (w - 4F) / Math.max(1, Board.font().width(this.getMessage())));
            Board.write(g, this.getMessage().getVisualOrderText(), x + (w - Board.font().width(this.getMessage()) * scale) / 2, y + 17, scale, !this.active ? 0xFF6A6258 : this.here || this.lit() ? LIT : Board.PALE);
            if (this.tab.waits()) dragonheroes.client.Ui.dot(g, x + w / 2 + 7, y + 3);
            if (this.tab.why().isPresent() && this.isHovered()) g.setTooltipForNextFrame(Board.font(), Board.font().split(this.tab.why().get(), 170), g.mouseX(), g.mouseY());
        }
    }

    /** Only a word: the way back, the way out, the next part of a list. */
    static final class Word extends Choice {
        private final boolean right;

        Word(int x, int y, int w, int h, Component text, boolean right, Runnable action) {
            super(x, y, w, h, text, true, action);
            this.right = right;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
            if (this.lit()) this.ground(g, false);
            float wide = Board.font().width(this.getMessage()) * 0.85F;
            Board.write(g, this.getMessage().getVisualOrderText(), this.right ? this.getX() + this.getWidth() - 5 - wide : this.getX() + 5, this.getY() + 3, 0.85F, this.lit() ? LIT : 0xFFC9B07C);
        }
    }
}
