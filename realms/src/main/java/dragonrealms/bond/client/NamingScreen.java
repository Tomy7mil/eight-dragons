package dragonrealms.bond.client;

import dragonheroes.client.Press;
import dragonheroes.client.Ui;
import dragonrealms.bond.BondNet;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** What the little one will be called. */
final class NamingScreen extends Screen {
    private static final int W = 220, H = 96;
    private final BondNet.Naming naming;
    private EditBox box;
    private boolean sent;

    NamingScreen(BondNet.Naming naming) {
        super(BondClient.text(naming.woman() ? "naming.girl" : "naming.boy"));
        this.naming = naming;
    }

    @Override
    protected void init() {
        int x = (this.width - W) / 2, y = (this.height - H) / 2;
        String now = this.box == null ? this.naming.now() : this.box.getValue();
        this.box = new EditBox(this.font, x + 30, y + 40, W - 60, 18, this.title);
        this.box.setMaxLength(20);
        this.box.setValue(now);
        this.addRenderableWidget(this.box);
        this.setInitialFocus(this.box);
        this.addRenderableWidget(new Press(this.width / 2 - 45, y + H - 26, 90, 17, BondClient.text("naming.done"), this::onClose));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        if (!this.sent) {
            this.sent = true;
            ClientPacketDistributor.sendToServer(new BondNet.Named(this.naming.soul(), this.box.getValue().isBlank() ? this.naming.now() : this.box.getValue()));
        }
        super.onClose();
        BondClient.next();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int x = (this.width - W) / 2, y = (this.height - H) / 2;
        Ui.panel(g, x, y, W, H, false);
        Ui.title(g, this.title, this.width / 2F, y + 10, 1.05F, Ui.GOLD);
        Ui.divider(g, x + 20, y + 24, W - 40);
        super.extractRenderState(g);
    }
}
