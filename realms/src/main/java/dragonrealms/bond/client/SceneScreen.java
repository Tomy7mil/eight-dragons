package dragonrealms.bond.client;

import dragonheroes.client.Ui;
import dragonrealms.bond.BondNet;
import dragonrealms.people.client.Portraits;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;

/** A moment that is told and not shown: the lights go down, a few lines appear one after another, and the lights come back. */
final class SceneScreen extends Screen {
    private static final int LINE = 46, IN = 20;
    private final BondNet.Scene scene;
    private int age, leaving = -1;

    SceneScreen(BondNet.Scene scene) {
        super(scene.title());
        this.scene = scene;
    }

    private int color() {
        return switch (this.scene.kind()) {
            case "love", "ring", "wedding", "dance" -> 0xF0A8B8;
            case "child", "grow" -> 0xF8D8A8;
            default -> 0xE8C878;
        };
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        this.age++;
        if (this.leaving >= 0 && ++this.leaving > 14) this.onClose();
        else if (this.leaving < 0 && this.age > IN + this.scene.lines().size() * LINE + 160) this.leaving = 0;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        float t = this.age + g.partialTicks(), dark = Math.min(1, t / IN) * (this.leaving < 0 ? 1 : Math.max(0, 1 - (this.leaving + g.partialTicks()) / 14));
        g.fill(0, 0, this.width, this.height, Math.round(dark * 0xF4) << 24 | 0x070405);
        if (dark < 0.5F) return;
        // a soft light in the middle, and sparks that rise
        int glow = Math.round((dark - 0.5F) * 2 * (52 + 10 * (float) Math.sin(t * 0.05))), r = this.height / 2;
        Ui.picture(g, Ui.HALO, this.width / 2 - r, this.height / 2 - r - 20, r * 2, r * 2, glow << 24 | this.color());
        for (int i = 0; i < 26; i++) {
            float s = (t * (0.0022F + i % 5 * 0.0005F) + i * 0.137F) % 1, x = this.width * ((i * 0.618F) % 1) + (float) Math.sin(t * 0.02 + i) * 9;
            int a = Math.round(120 * dark * (float) Math.sin(s * Math.PI));
            int size = 3 + i % 4;
            Ui.picture(g, Ui.HALO, Math.round(x), Math.round(this.height * (1 - s)), size, size, a << 24 | this.color());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        float t = this.age + g.partialTicks(), out = this.leaving < 0 ? 1 : Math.max(0, 1 - (this.leaving + g.partialTicks()) / 8);
        int middle = this.width / 2, y = this.height / 2 - 62;
        int alpha = Math.round(255 * out * Math.clamp((t - IN * 0.6F) / 16, 0F, 1F));
        if (alpha < 8) return;
        if (this.minecraft.level != null && this.scene.who() >= 0 && this.minecraft.level.getEntity(this.scene.who()) instanceof LivingEntity who && who instanceof dragonrealms.people.Seen && alpha > 200) {
            Portraits.bust(g, who, middle - 32, y - 12, middle + 32, y + 48, 52, false);
            y += 56;
        } else y += 24;
        g.nextStratum();
        Ui.title(g, this.title, middle, y, 1.5F, alpha << 24 | this.color());
        Ui.picture(g, Ui.DIVIDER, middle - 70, y + 17, 140, 7, alpha << 24 | 0xFFFFFF);
        y += 32;
        for (int i = 0; i < this.scene.lines().size(); i++) {
            int a = Math.round(255 * out * Math.clamp((t - IN - i * LINE) / 22, 0F, 1F));
            if (a < 8) break;
            for (FormattedCharSequence row : this.font.split(this.scene.lines().get(i), 280)) {
                g.text(this.font, row, middle - this.font.width(row) / 2, y, a << 24 | 0xF2E8D8);
                y += 11;
            }
            y += 5;
        }
        if (t > IN + this.scene.lines().size() * LINE) Ui.smallCentered(g, BondClient.text("scene.on"), middle, this.height - 16, Math.round(150 * out * (0.7F + 0.3F * (float) Math.sin(t * 0.12))) << 24 | 0x9A9082);
    }

    /** The first press brings all the lines at once, the second one ends it. */
    private void on() {
        int all = IN + this.scene.lines().size() * LINE;
        if (this.age < IN) return;
        if (this.age < all) this.age = all;
        else if (this.leaving < 0) this.leaving = 0;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        this.on();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        this.on();
        return true;
    }

    @Override
    public Component getNarrationMessage() {
        var all = Component.empty().append(this.title);
        for (Component line : this.scene.lines()) all.append(". ").append(line);
        return all;
    }

    @Override
    public void onClose() {
        super.onClose();
        BondClient.next();
    }
}
