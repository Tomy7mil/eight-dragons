package dragonrelics.client;

import dragonrelics.Cooldowns;
import dragonrelics.DragonRelics;
import dragonrelics.Relic;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.util.List;

/** Hold the key, point at a relic and let go: it is used right away and stays chosen for the other key. A click only chooses it. */
public class RelicWheel extends Screen {
    private static final Identifier WHEEL = DragonRelics.id("textures/gui/wheel.png");
    private final List<Relic> relics;
    private int hovered = -1, age;

    public RelicWheel(List<Relic> relics) {
        super(Component.translatable("key." + DragonRelics.ID + ".wheel"));
        this.relics = relics;
    }

    @Override
    public void tick() {
        this.age++;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fill(0, 0, this.width, this.height, 0x50080414);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        float partial = this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false), open = Fx.out((this.age + partial) / 5);
        int cx = this.width / 2, cy = this.height / 2, n = this.relics.size();
        double mx = g.mouseX() - cx, my = g.mouseY() - cy;
        this.hovered = mx * mx + my * my < 16 * 16 ? -1 : Math.floorMod((int) Math.round((Math.atan2(my, mx) + Math.PI / 2) / Mth.TWO_PI * n), n);
        int half = Math.round(94 * open);
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().rotate((this.age + partial) * -0.005F);
        g.blit(WHEEL, -half, -half, half, half, 0, 1, 0, 1);
        g.pose().popMatrix();
        Relic current = ClientRelics.selected(this.relics);
        for (int i = 0; i < n; i++) {
            Relic relic = this.relics.get(i);
            double a = i * Mth.TWO_PI / n - Math.PI / 2;
            int size = i == this.hovered ? 38 : 30, x = cx + (int) Math.round(Math.cos(a) * 70 * open), y = cy + (int) Math.round(Math.sin(a) * 70 * open);
            ClientRelics.slot(g, this.minecraft, relic, x - size / 2, y - size / 2, size, partial, i == this.hovered || relic == current);
        }
        Relic shown = this.hovered >= 0 ? this.relics.get(this.hovered) : current;
        if (shown == null) return;
        int y = cy - 18;
        for (var line : this.font.split(shown.ability(), 92)) {
            g.centeredText(this.font, line, cx, y, 0xFF000000 | shown.tier.color);
            y += 10;
        }
        int left = Cooldowns.left(this.minecraft.player, shown);
        g.centeredText(this.font, left > 0 ? Component.translatable("tooltip." + DragonRelics.ID + ".wait", Mth.ceil(left / 20F)) : Component.translatable("tooltip." + DragonRelics.ID + ".ready"), cx, y + 3, left > 0 ? 0xFFB0A8C0 : 0xFF9CF08A);
    }

    private void choose(boolean use) {
        if (this.hovered >= 0) {
            Relic relic = this.relics.get(this.hovered);
            ClientRelics.selected = relic.id;
            if (use) ClientRelics.use(this.minecraft.player, relic);
        }
        this.onClose();
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (!ClientRelics.WHEEL.matches(event)) return super.keyReleased(event);
        this.choose(true);
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        this.choose(false);
        return true;
    }
}
