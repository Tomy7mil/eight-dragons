package dragonrealms.bond.client;

import dragonheroes.client.Press;
import dragonheroes.client.Ui;
import dragonrealms.bond.BondNet;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Another player has a question. */
final class AskScreen extends Screen {
    private static final int W = 240;
    private final BondNet.Ask ask;
    private boolean answered;
    private int high;

    AskScreen(BondNet.Ask ask) {
        super(BondClient.text("ask." + ask.kind()));
        this.ask = ask;
    }

    @Override
    protected void init() {
        this.high = 72 + this.font.split(this.ask.line(), W - 30).size() * 10;
        int x = (this.width - W) / 2, y = (this.height - this.high) / 2;
        this.addRenderableWidget(new Press(x + 14, y + this.high - 26, 100, 18, BondClient.text("ask.yes"), () -> this.say(true)));
        this.addRenderableWidget(new Press(x + W - 114, y + this.high - 26, 100, 18, BondClient.text("ask.no"), () -> this.say(false)));
    }

    private void say(boolean yes) {
        this.answered = true;
        ClientPacketDistributor.sendToServer(new BondNet.Reply(this.ask.id(), yes));
        super.onClose();
        BondClient.next();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (!this.answered) this.say(false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int x = (this.width - W) / 2, y = (this.height - this.high) / 2;
        Ui.panel(g, x, y, W, this.high, false);
        Ui.title(g, this.title, this.width / 2F, y + 10, 1.1F, Ui.GOLD);
        Ui.divider(g, x + 20, y + 24, W - 40);
        int row = y + 36;
        for (var line : this.font.split(this.ask.line(), W - 30)) {
            g.text(this.font, line, this.width / 2 - this.font.width(line) / 2, row, Ui.PALE);
            row += 10;
        }
        super.extractRenderState(g);
    }
}
