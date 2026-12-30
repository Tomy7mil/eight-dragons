package dragonheroes.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.BooleanSupplier;

/** A button in the style of these screens: framed with a text, or drawn by whoever makes it. */
public class Press extends AbstractWidget {
    public interface Drawing {
        void draw(GuiGraphicsExtractor g, Press self, boolean hover);
    }

    private final Runnable action;
    private final Drawing drawing;
    /** lit as the chosen one of several */
    BooleanSupplier chosen = () -> false;

    public Press(int x, int y, int w, int h, Component text, Runnable action, Drawing drawing) {
        super(x, y, w, h, text);
        this.action = action;
        this.drawing = drawing;
    }

    public Press(int x, int y, int w, int h, Component text, Runnable action) {
        this(x, y, w, h, text, action, (g, self, hover) -> {
            boolean on = self.chosen.getAsBoolean();
            Ui.panel(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), self.active && (hover || on));
            Ui.fitted(g, self.getMessage(), self.getX() + self.getWidth() / 2F, self.getY() + self.getHeight() / 2F - 3, self.getWidth() - 10, !self.active ? 0xFF6A6258 : hover || on ? 0xFFFFF0C8 : Ui.GOLD);
        });
    }

    private List<net.minecraft.util.FormattedCharSequence> tip = List.of();
    private BooleanSupplier waits = () -> false;

    /** A small dot in its corner while something waits behind it. */
    public Press waits(BooleanSupplier waits) {
        this.waits = waits;
        return this;
    }

    /** What is said while the pointer is on it. */
    public Press tip(Component... lines) {
        this.tip = Ui.tooltip(lines);
        return this;
    }

    public Press chosen(BooleanSupplier chosen) {
        this.chosen = chosen;
        return this;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
        this.drawing.draw(g, this, this.active && this.isHighlighted());
        if (this.waits.getAsBoolean()) Ui.dot(g, this.getX() + this.getWidth() - 7, this.getY() + 2);
        if (!this.tip.isEmpty() && this.isHovered()) g.setTooltipForNextFrame(net.minecraft.client.Minecraft.getInstance().font, this.tip, g.mouseX(), g.mouseY());
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        this.action.run();
    }

    @Override
    public void playDownSound(SoundManager sounds) {
        Ui.click(1.1F);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
