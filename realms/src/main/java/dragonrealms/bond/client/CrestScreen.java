package dragonrealms.bond.client;

import dragonheroes.client.Press;
import dragonheroes.client.Ui;
import dragonrealms.bond.FamilyNet;
import dragonrealms.bond.Kinship;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/** The name of the family, a sign and its colour. */
final class CrestScreen extends Screen {
    private static final int W = 220, H = 150;
    @Nullable
    private final Screen back;
    private String name;
    private int sign, color;
    private EditBox box;

    CrestScreen(@Nullable Screen back, FamilyNet.Clan now) {
        super(Component.translatable("friend.dragon_realms.crest"));
        this.back = back;
        this.name = now.house();
        this.sign = now.sign();
        this.color = now.color();
    }

    @Override
    protected void init() {
        int x = (this.width - W) / 2, y = (this.height - H) / 2;
        this.box = new EditBox(this.font, x + 54, y + 34, W - 74, 18, this.title);
        this.box.setMaxLength(Kinship.NAME);
        this.box.setValue(this.name);
        this.box.setResponder(s -> this.name = s);
        this.addRenderableWidget(this.box);
        this.setInitialFocus(this.box);
        for (int i = 0; i < Kinship.SIGNS.length; i++) {
            int n = i;
            this.addRenderableWidget(new Press(x + 18 + i % 8 * 23, y + 60 + i / 8 * 19, 21, 17, Component.literal(Kinship.SIGNS[i]), () -> this.sign = n, (g, self, hover) -> {
                Ui.panel(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), hover || this.sign == n);
                Ui.scaled(g, self.getMessage().getVisualOrderText(), self.getX() + 10.5F - this.font.width(self.getMessage()) / 2F, self.getY() + 5, 1, this.sign == n ? 0xFF000000 | Kinship.COLORS[this.color] : Ui.DIM);
            }));
        }
        for (int i = 0; i < Kinship.COLORS.length; i++) {
            int n = i;
            this.addRenderableWidget(new Press(x + 18 + i * 23, y + 100, 21, 12, Component.empty(), () -> this.color = n, (g, self, hover) -> {
                g.fill(self.getX() + 1, self.getY() + 1, self.getX() + 20, self.getY() + 11, 0xFF000000 | Kinship.COLORS[n]);
                g.outline(self.getX(), self.getY(), 21, 12, this.color == n ? 0xFFFFF0C8 : hover ? 0xFFB8A078 : 0xFF3A2C1C);
            }));
        }
        this.addRenderableWidget(new Press(this.width / 2 - 45, y + H - 26, 90, 17, BondClient.text("naming.done"), () -> {
            ClientPacketDistributor.sendToServer(new FamilyNet.House(this.name, this.sign, this.color));
            this.onClose();
        }));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.back);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int x = (this.width - W) / 2, y = (this.height - H) / 2;
        Ui.panel(g, x, y, W, H, false);
        Ui.title(g, this.title, this.width / 2F, y + 9, 1.05F, Ui.GOLD);
        Ui.divider(g, x + 20, y + 22, W - 40);
        Component big = Component.literal(Kinship.SIGNS[this.sign]);
        Ui.scaled(g, big.getVisualOrderText(), x + 34 - this.font.width(big), y + 35, 2, 0xFF000000 | Kinship.COLORS[this.color]);
        super.extractRenderState(g);
    }
}
