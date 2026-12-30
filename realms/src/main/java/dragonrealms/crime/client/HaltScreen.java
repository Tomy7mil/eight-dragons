package dragonrealms.crime.client;

import dragonheroes.client.Press;
import dragonheroes.client.Ui;
import dragonrealms.crime.Payloads;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** A guard wants to know what it is going to be: the purse, the cell or the sword. */
public final class HaltScreen extends Screen {
    private static final int W = 230, H = 153;
    private final Payloads.Halt halt;
    private boolean answered;

    HaltScreen(Payloads.Halt halt) {
        super(LawHud.text("halt"));
        this.halt = halt;
    }

    @Override
    protected void init() {
        int x = (this.width - W) / 2 + 14, y = (this.height - H) / 2 + 58;
        Press pay = new Press(x, y, W - 28, 18, LawHud.text("halt.pay", this.halt.bounty(), this.halt.runes()), () -> this.answer(Payloads.Answer.PAY));
        pay.active = this.halt.affords();
        this.addRenderableWidget(pay);
        this.addRenderableWidget(new Press(x, y + 21, W - 28, 18, LawHud.text("halt.work"), () -> this.answer(Payloads.Answer.WORK)));
        this.addRenderableWidget(new Press(x, y + 42, W - 28, 18, LawHud.text("halt.jail"), () -> this.answer(Payloads.Answer.JAIL)));
        this.addRenderableWidget(new Press(x, y + 63, W - 28, 18, LawHud.text("halt.resist"), () -> this.answer(Payloads.Answer.RESIST)));
    }

    private void answer(int choice) {
        if (this.answered) return;
        this.answered = true;
        ClientPacketDistributor.sendToServer(new Payloads.Answer(choice));
        this.onClose();
    }

    @Override
    public void removed() {
        super.removed();
        // something else has opened over it, and that is no answer
        if (!this.answered && this.minecraft.player != null && this.minecraft.player.isAlive()) ClientPacketDistributor.sendToServer(new Payloads.Answer(Payloads.Answer.AGAIN));
        this.answered = true;
    }

    /** It is over, without an answer. */
    void over() {
        this.answered = true;
        this.onClose();
    }

    /** One key too many must not cost a life: to resist there is a button. */
    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        int x = (this.width - W) / 2, y = (this.height - H) / 2;
        Ui.panel(g, x, y, W, H, false);
        Ui.title(g, Ui.serif(this.title), this.width / 2F, y + 11, 1.4F, Ui.GOLD);
        Ui.divider(g, x + 12, y + 28, W - 24);
        Ui.wrapped(g, LawHud.text("halt.text", this.halt.name(), this.halt.bounty()), x + 16, y + 36, W - 32, Ui.PALE);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
