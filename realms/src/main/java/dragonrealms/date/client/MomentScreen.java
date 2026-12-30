package dragonrealms.date.client;

import com.mojang.blaze3d.platform.InputConstants;
import dragonheroes.client.Ui;
import dragonrealms.date.DateNet;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

/** Two who stand before each other, between the two dark bars of an old picture. */
final class MomentScreen extends Screen implements DateClient.Evening {
    private final DateNet.Moment moment;
    private int age;

    MomentScreen(DateNet.Moment moment) {
        super(Component.empty());
        this.moment = moment;
    }

    @Override
    protected void init() {
        if (this.age == 0) Cine.close(this.minecraft.player.getId(), this.moment.with(), this.moment.kind().equals("propose") ? 2.9 : 2.5);
    }

    @Override
    public boolean plays(int entity) {
        return entity == this.moment.with();
    }

    @Override
    public void over() {
        Cine.off();
        this.minecraft.gui.setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        this.age++;
        var who = this.minecraft.level.getEntity(this.moment.with());
        DateClient.look(who, 0.22F);
        // the other side has never said that it is over
        if (this.age > this.moment.ticks() + 60 || who == null && this.age > 10) this.over();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        float t = this.age + g.partialTicks(), in = Math.min(1, t / 12) * Math.clamp((this.moment.ticks() - t) / 10, 0F, 1F);
        int bar = Math.round(this.height * 0.115F * in);
        g.fill(0, 0, this.width, bar, 0xFF060304);
        g.fill(0, this.height - bar, this.width, this.height, 0xFF060304);
        // the candle is out
        if (this.moment.kind().equals("night")) {
            float dark = Math.clamp((t - 82) / 16, 0F, 1F) * Math.clamp((190 - t) / 14, 0F, 1F);
            if (dark > 0.01F) g.fill(0, 0, this.width, this.height, Math.round(255 * dark) << 24 | 0x050308);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        float t = this.age + g.partialTicks();
        DateNet.Cue now = null;
        int until = this.moment.ticks();
        for (DateNet.Cue c : this.moment.cues()) {
            if (t < c.at()) {
                until = now == null ? until : Math.min(until, c.at());
                break;
            }
            now = c;
        }
        if (now == null) return;
        for (DateNet.Cue c : this.moment.cues()) if (c.at() > now.at()) until = Math.min(until, c.at());
        int alpha = Math.round(255 * Math.clamp((t - now.at()) / 8, 0F, 1F) * Math.clamp((until - t) / 7, 0F, 1F));
        if (alpha < 8) return;
        List<FormattedCharSequence> rows = this.font.split(now.line(), Math.min(340, this.width - 30));
        int y = this.height - Math.round(this.height * 0.115F) - 6 - rows.size() * 11;
        int wide = rows.stream().mapToInt(this.font::width).max().orElse(0);
        g.fillGradient(this.width / 2 - wide / 2 - 10, y - 4, this.width / 2 + wide / 2 + 10, y + rows.size() * 11 + 2, alpha / 3 << 24, alpha / 2 << 24);
        for (FormattedCharSequence row : rows) {
            g.text(this.font, row, this.width / 2 - this.font.width(row) / 2, y, alpha << 24 | 0xF8ECDC);
            y += 11;
        }
        if (this.age > 30) Ui.smallCentered(g, DateClient.text("foot.skip"), this.width / 2F, this.height - 11, 0x909A9082);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) this.onClose();
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        return true;
    }

    @Override
    public void onClose() {
        ClientPacketDistributor.sendToServer(new DateNet.Choose(this.moment.scene(), DateNet.LEAVE));
    }
}
