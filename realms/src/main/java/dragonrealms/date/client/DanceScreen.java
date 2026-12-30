package dragonrealms.date.client;

import com.mojang.blaze3d.platform.InputConstants;
import dragonheroes.client.Ui;
import dragonrealms.date.DateNet;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Steps that come from the right in time with the music, and have to be made when they are in the ring. */
final class DanceScreen extends Screen implements DateClient.Evening {
    /** ticks around the beat that still count, and those that are just right */
    private static final float GOOD = 5.2F, JUST = 2.6F;
    private static final String[] SIGNS = {"⬆", "➡", "⬇", "⬅"};
    private static final int[] COLORS = {0xF0C060, 0xF07A98, 0x8AB8F0, 0x9AD88A};

    private final DateNet.Steps steps;
    private final int[] at, grade;
    private int age, beat, next, streak, last = -100, lastGrade;

    DanceScreen(DateNet.Steps steps) {
        super(DateClient.text("dance"));
        this.steps = steps;
        int n = steps.steps().size();
        this.at = new int[n];
        this.grade = new int[n];
        int t = steps.first();
        for (int i = 0; i < n; i++) {
            this.at[i] = t;
            this.grade[i] = -1;
            t += steps.beats().get(i);
        }
        Cine.around(steps.middle());
    }

    @Override
    public boolean plays(int entity) {
        return entity == this.steps.with();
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
        while (this.beat < this.at.length && this.age >= this.at[this.beat]) DateClient.note(this.steps.tune(), this.beat++);
        // gone past
        while (this.next < this.at.length && this.age > this.at[this.next] + GOOD) this.made(0);
        DateClient.look(this.minecraft.level.getEntity(this.steps.with()), 0.35F);
        if (this.at.length > 0 && this.age > this.at[this.at.length - 1] + 120) this.over();
    }

    private void made(int how) {
        this.grade[this.next++] = how;
        this.streak = how > 0 ? this.streak + 1 : 0;
        this.last = this.age;
        this.lastGrade = how;
        ClientPacketDistributor.sendToServer(new DateNet.Stepped(this.steps.scene(), how));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            ClientPacketDistributor.sendToServer(new DateNet.Choose(this.steps.scene(), DateNet.LEAVE));
            return true;
        }
        var o = this.minecraft.options;
        int step = o.keyUp.matches(event) || event.key() == InputConstants.KEY_UP ? 0 : o.keyRight.matches(event) || event.key() == InputConstants.KEY_RIGHT ? 1 : o.keyDown.matches(event) || event.key() == InputConstants.KEY_DOWN ? 2 : o.keyLeft.matches(event) || event.key() == InputConstants.KEY_LEFT ? 3 : -1;
        if (step < 0 || this.next >= this.at.length) return true;
        float off = Math.abs(this.age + this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false) - this.at[this.next]);
        // long before its time nothing happens yet
        if (off > 9) return true;
        this.made(this.steps.steps().get(this.next) != step || off > GOOD ? 0 : off <= JUST ? 2 : 1);
        return true;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fillGradient(0, this.height - 84, this.width, this.height, 0, 0xB0080406);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        float t = this.age + g.partialTicks();
        int half = Math.min(150, this.width / 2 - 16), x0 = this.width / 2 - half, ring = x0 + 44, y = this.height - 40;
        Ui.panel(g, x0, y - 15, half * 2, 30, false);
        g.nextStratum();
        float pulse = 0;
        for (int i = 0; i < this.at.length; i++) pulse = Math.max(pulse, 1 - Math.abs(t - this.at[i]) / 5);
        Ui.picture(g, Ui.HALO, ring - 17, y - 17, 34, 34, Math.round(60 + 120 * Math.max(0, pulse)) << 24 | 0xF0A0B0);
        g.outline(ring - 10, y - 10, 20, 20, this.age - this.last < 6 ? 0xFF000000 | (this.lastGrade == 2 ? 0xFFF0A0 : this.lastGrade == 1 ? 0x9AD88A : 0xE06A5A) : 0xFFE8C878);
        g.enableScissor(x0 + 6, y - 14, x0 + half * 2 - 6, y + 14);
        for (int i = 0; i < this.at.length; i++) {
            float x = ring + (this.at[i] - t) * 2.6F;
            if (x < x0 - 10 || x > x0 + half * 2 + 10) continue;
            int step = this.steps.steps().get(i);
            boolean gone = this.grade[i] >= 0;
            int a = gone ? Math.round(255 * Math.clamp(1 - (t - this.at[i]) / 8, 0F, 1F)) : 255;
            if (a < 10) continue;
            int color = gone ? this.grade[i] == 2 ? 0xFFF0A0 : this.grade[i] == 1 ? 0x9AD88A : 0x6A4A44 : COLORS[step];
            float s = 2.1F + (i == this.next ? 0.25F * Math.max(0, pulse) : 0) + (gone && this.grade[i] > 0 ? (t - this.at[i]) * 0.05F : 0);
            Component sign = Component.literal(SIGNS[step]);
            Ui.scaled(g, sign.getVisualOrderText(), x - this.font.width(sign) * s / 2, y - 4 * s, s, a << 24 | color);
        }
        g.disableScissor();
        if (this.age - this.last < 16 && this.next > 0) Ui.fitted(g, DateClient.text("step." + this.lastGrade), ring, y - 29 - (this.age - this.last) * 0.4F, 90, 0xFF000000 | (this.lastGrade == 2 ? 0xFFF0A0 : this.lastGrade == 1 ? 0x9AD88A : 0xE08A7A));
        if (this.streak >= 4) Ui.smallRight(g, DateClient.text("streak", this.streak), x0 + half * 2 - 4, y - 25, DateClient.PINK);
        float fade = Math.clamp((this.steps.first() + 20 - t) / 14, 0F, 1F);
        if (fade > 0.05F) {
            var o = this.minecraft.options;
            Ui.fitted(g, DateClient.text("dance.how", o.keyUp.getTranslatedKeyMessage(), o.keyLeft.getTranslatedKeyMessage(), o.keyDown.getTranslatedKeyMessage(), o.keyRight.getTranslatedKeyMessage()), this.width / 2F, y - 44, this.width - 20, Math.round(255 * fade) << 24 | 0xF8ECDC);
        }
        Ui.smallCentered(g, DateClient.text("foot.stop"), this.width / 2F, this.height - 14, 0xFF9A9082);
    }

    @Override
    public void onClose() {
        ClientPacketDistributor.sendToServer(new DateNet.Choose(this.steps.scene(), DateNet.LEAVE));
    }
}
