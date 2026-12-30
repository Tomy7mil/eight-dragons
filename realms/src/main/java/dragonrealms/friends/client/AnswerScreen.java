package dragonrealms.friends.client;

import com.mojang.blaze3d.platform.InputConstants;
import dragonheroes.client.Press;
import dragonheroes.client.Ui;
import dragonrealms.bond.client.BondClient;
import dragonrealms.friends.FriendNet;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/** What another player asks, with a yes and a no; the world goes on behind it, and it goes away when the time is over. Closing it is no answer. */
final class AnswerScreen extends Screen {
    private static final int WIDE = 250;
    private final FriendNet.Question question;
    private List<FormattedCharSequence> rows = List.of();
    private int top;
    private boolean free;

    AnswerScreen() {
        super(FriendClient.question().line());
        this.question = FriendClient.question();
    }

    @Override
    protected void init() {
        this.rows = this.font.split(this.question.line(), WIDE - 48);
        int x = this.width / 2 - WIDE / 2, head = Math.max(26, this.rows.size() * 10 + 6);
        this.top = this.height - 66 - head;
        this.addRenderableWidget(new Press(x, this.top + head + 4, WIDE / 2 - 2, 20, FriendClient.text("yes"), () -> this.say(true)));
        this.addRenderableWidget(new Press(x + WIDE / 2 + 2, this.top + head + 4, WIDE / 2 - 2, 20, FriendClient.text("no.button"), () -> this.say(false)));
    }

    private void say(boolean yes) {
        FriendClient.say(yes);
        this.onClose();
    }

    @Override
    public void tick() {
        if (FriendClient.question() == null || FriendClient.question().id() != this.question.id()) this.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        int x = this.width / 2 - WIDE / 2 - 8;
        g.fillGradient(0, this.top - 40, this.width, this.height, 0x00080604, 0xB0080604);
        g.fillGradient(x, this.top - 4, x + WIDE + 16, this.height - 32, 0xA0140E0A, 0xC0140E0A);
        Ui.divider(g, x + 20, this.top - 9, WIDE - 24);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        int x = this.width / 2 - WIDE / 2, y = this.top + 3;
        if (this.question.who() >= 0 && this.minecraft.level.getEntity(this.question.who()) instanceof LivingEntity who && who.isAlive()) {
            g.fill(x, this.top, x + 24, this.top + 24, 0x90100C0C);
            g.outline(x, this.top, 24, 24, 0xFF6A5230);
            FriendClient.bust(g, who, x + 1, this.top + 1, x + 23, this.top + 23, 31, 1.67F);
        }
        for (FormattedCharSequence row : this.rows) {
            g.text(this.font, row, x + 32, y, Ui.PALE);
            y += 10;
        }
        Ui.smallRight(g, Component.literal(FriendClient.seconds() + " s"), x + WIDE, this.top + 2, FriendClient.seconds() < 10 ? Ui.BAD : Ui.DIM);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (!BondClient.isKey(event)) return super.keyReleased(event);
        this.free = true;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_1 || event.key() == InputConstants.KEY_2) {
            this.say(event.key() == InputConstants.KEY_1);
            return true;
        }
        if (BondClient.isKey(event)) {
            if (this.free) this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
