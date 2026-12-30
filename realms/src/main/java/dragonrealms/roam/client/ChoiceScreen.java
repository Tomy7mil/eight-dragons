package dragonrealms.roam.client;

import dragonheroes.client.Press;
import dragonheroes.client.Ui;
import dragonrealms.people.client.Portraits;
import dragonrealms.roam.RoamNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** What they ask, with the answers: a click or its number. The world goes on, and nothing before the eyes is covered but the lower part. */
final class ChoiceScreen extends Screen {
    private static final int WIDE = 250;
    final int id;
    private final RoamNet.Question question;
    private int top, head;
    /** the key has been let go since this is open */
    private boolean free;

    ChoiceScreen() {
        super(RoamClient.question().title());
        this.question = RoamClient.question();
        this.id = this.question.id();
    }

    @Override
    protected void init() {
        int x = this.width / 2 - WIDE / 2, options = this.question.options().size(), columns = options > 3 ? 2 : 1, rows = (options + columns - 1) / columns, w = (WIDE - 4 * (columns - 1)) / columns;
        this.head = Math.max(26, this.font.split(this.question.title(), Math.round((WIDE - 60) / Ui.SMALL)).size() * 9 + 6);
        for (Component line : this.question.lines()) this.head += this.font.split(line, Math.round((WIDE - 38) / Ui.SMALL)).size() * 8 + 1;
        this.top = this.height - 34 - rows * 25 - this.head;
        for (int i = 0; i < options; i++) {
            RoamNet.Option option = this.question.options().get(i);
            int n = i;
            Press press = new Press(x + i % columns * (w + 4), this.top + this.head + 4 + i / columns * 25, w, 23, option.label(), () -> this.choose(n), (g, self, hover) -> {
                Ui.panel(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), hover);
                Ui.small(g, Component.literal(String.valueOf(n + 1)), self.getX() + 7, self.getY() + 8, self.active ? Ui.GOLD : 0xFF6A6258);
                boolean hint = !option.hint().getString().isEmpty();
                Ui.fittedLeft(g, option.label(), self.getX() + 16, self.getY() + (hint ? 4 : 8), self.getWidth() - 22, !self.active ? 0xFF8A8074 : hover ? 0xFFFFF0C8 : Ui.PALE);
                if (hint) Ui.fittedLeft(g, option.hint(), self.getX() + 16, self.getY() + 13, self.getWidth() - 22, self.active ? 0xFF9AB4A8 : 0xFF9A7A6A);
            });
            press.active = option.open();
            this.addRenderableWidget(press);
        }
    }

    private void choose(int n) {
        if (n >= this.question.options().size() || !this.question.options().get(n).open()) return;
        ClientPacketDistributor.sendToServer(new RoamNet.Say(this.id, n, -1));
        this.onClose();
    }

    @Override
    public void tick() {
        if (RoamClient.question().id() != this.id) this.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        int x = this.width / 2 - WIDE / 2 - 8;
        g.fillGradient(0, this.top - 40, this.width, this.height, 0x00080604, 0xB0080604);
        g.fillGradient(x, this.top - 4, x + WIDE + 16, this.height - 26, 0xA0140E0A, 0xC0140E0A);
        Ui.divider(g, x + 20, this.top - 9, WIDE - 24);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        int x = this.width / 2 - WIDE / 2;
        boolean face = Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(this.question.who()) instanceof LivingEntity who && who.isAlive();
        if (face) {
            g.fill(x, this.top, x + 24, this.top + 24, 0x90100C0C);
            g.outline(x, this.top, 24, 24, 0xFF6A5230);
            Portraits.head(g, (LivingEntity) Minecraft.getInstance().level.getEntity(this.question.who()), x + 1, this.top + 1, 22);
        }
        int left = x + 32, y = this.top + 2;
        for (var line : this.font.split(this.question.title(), Math.round((WIDE - 60) / Ui.SMALL))) {
            Ui.scaled(g, line, left, y, Ui.SMALL, Ui.GOLD);
            y += 9;
        }
        for (Component text : this.question.lines()) {
            for (var line : this.font.split(text, Math.round((WIDE - 38) / Ui.SMALL))) {
                Ui.scaled(g, line, left, y, Ui.SMALL, Ui.PALE);
                y += 8;
            }
            y++;
        }
        Ui.smallRight(g, Component.literal(RoamClient.seconds() + " s"), x + WIDE, this.top + 2, RoamClient.seconds() < 10 ? Ui.BAD : Ui.DIM);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (!dragonrealms.bond.client.BondClient.isKey(event)) return super.keyReleased(event);
        this.free = true;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int digit = event.key() - com.mojang.blaze3d.platform.InputConstants.KEY_1;
        if (digit >= 0 && digit < this.question.options().size()) {
            this.choose(digit);
            return true;
        }
        if (dragonrealms.bond.client.BondClient.isKey(event)) {
            // the finger may still be on the key that has opened it
            if (this.free) this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
