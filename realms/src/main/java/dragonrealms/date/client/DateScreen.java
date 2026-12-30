package dragonrealms.date.client;

import com.mojang.blaze3d.platform.InputConstants;
import dragonheroes.client.Ui;
import dragonrealms.date.DateNet;
import dragonrealms.people.Seen;
import dragonrealms.people.Trait;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

/** At the table, on the grass or under the stars: what is said, what one can answer, and how the evening goes. The world goes on behind it. */
final class DateScreen extends Screen implements DateClient.Evening {
    private static final int BLANKET = 2, SKY = 3, STANDING = 4;

    private final DateNet.Begin begin;
    private final boolean ground;
    private DateNet.Line line = new DateNet.Line(0, -1, Component.empty(), Component.empty(), List.of(), 40, 0, 0, Component.empty(), 0);
    private int age, read, since, shown = 40, flash, cuts;
    private boolean leaving, over;
    private int chosen = -1;

    DateScreen(DateNet.Begin begin) {
        super(DateClient.text("title"));
        this.begin = begin;
        this.ground = begin.sort() == BLANKET || begin.sort() == SKY;
        this.wide();
    }

    @Override
    public boolean plays(int entity) {
        return this.begin.cast().contains(entity);
    }

    private int who() {
        return this.begin.cast().get(1);
    }

    private void wide() {
        if (this.begin.sort() == STANDING) Cine.close(this.begin.cast().getFirst(), this.who(), 2.6);
        else if (this.begin.sort() == SKY) Cine.faces(this.begin.middle(), this.begin.yaw());
        else Cine.wide(this.begin.middle(), this.begin.yaw(), this.ground);
    }

    void take(DateNet.Line line) {
        boolean asks = !line.answers().isEmpty(), scene = line.speaker() < 0;
        this.line = line;
        this.read = 0;
        this.since = 0;
        this.chosen = -1;
        this.leaving = false;
        if (line.change() != 0) this.flash = 40;
        this.cuts++;
        int me = this.begin.cast().getFirst();
        if (scene) {
            if (this.begin.sort() == SKY) Cine.sky(this.begin.middle(), this.begin.yaw());
            else Cine.wide(this.begin.middle(), this.begin.yaw(), this.ground);
        } else if (this.begin.sort() == SKY || this.begin.sort() == STANDING) this.wide();
        else if (line.speaker() == me) Cine.face(this.who(), me, this.begin.yaw(), this.ground, true);
        else if (this.begin.cast().size() > 2 && !this.ground && (asks || this.cuts % 2 != 0)) Cine.portrait(line.speaker(), this.cuts % 4 < 2 ? 16 : -16);
        else if (this.begin.cast().size() <= 2 && (asks || this.cuts % 3 != 0)) Cine.face(me, line.speaker(), this.begin.yaw(), this.ground, this.cuts % 2 == 0);
        else this.wide();
    }

    @Override
    public void over() {
        this.over = true;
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
        this.since++;
        this.read += 2;
        if (this.flash > 0) this.flash--;
        this.shown += Integer.signum(this.line.mood() - this.shown);
        Entity who = this.minecraft.level.getEntity(this.line.speaker() >= 0 && this.line.speaker() != this.begin.cast().getFirst() ? this.line.speaker() : this.who());
        if (this.begin.sort() == SKY && this.line.answers().isEmpty()) {
            var look = net.minecraft.world.phys.Vec3.directionFromRotation(-22, this.begin.yaw());
            DateClient.look(this.minecraft.player.getEyePosition().add(look.scale(10)), 0.1F);
        } else if (who != null) DateClient.look(who.getEyePosition().add(0, this.ground ? -0.4 : -0.1, 0), 0.18F);
    }

    private boolean mine() {
        return this.line.turn().getString().isEmpty();
    }

    private void say(int answer) {
        if (this.leaving) {
            if (answer == 0) this.leaving = false;
            else if (answer == 1) ClientPacketDistributor.sendToServer(new DateNet.Choose(this.begin.scene(), DateNet.LEAVE));
            return;
        }
        if (this.line.answers().isEmpty()) {
            if (this.read < this.line.line().getString().length()) this.read = 10000;
            else ClientPacketDistributor.sendToServer(new DateNet.Choose(this.begin.scene(), DateNet.ON));
            return;
        }
        if (!this.mine() || answer < 0 || answer >= this.line.answers().size() || this.chosen >= 0 || this.since < 5) return;
        this.chosen = answer;
        Ui.click(1.2F);
        ClientPacketDistributor.sendToServer(new DateNet.Choose(this.begin.scene(), answer));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == InputConstants.KEY_ESCAPE) {
            // nobody runs away from there
            this.leaving = !this.leaving && this.begin.sort() != STANDING;
            return true;
        }
        if (this.minecraft.options.keyTogglePerspective.matches(event)) {
            Cine.own = !Cine.own;
            return true;
        }
        if (key >= InputConstants.KEY_1 && key <= InputConstants.KEY_1 + 5) {
            this.say(key - InputConstants.KEY_1);
            return true;
        }
        if (key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN) {
            if (this.line.answers().isEmpty() && !this.leaving) this.say(-1);
            return true;
        }
        return false;
    }

    // ---- the drawing

    private int rows, top, left, wide;

    private List<Component> answers() {
        return this.leaving ? List.of(DateClient.text("stay"), DateClient.text("getup")) : this.line.answers();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        int row = this.row(event.x(), event.y());
        if (row >= 0) this.say(row);
        else if (this.line.answers().isEmpty() && !this.leaving) this.say(-1);
        return true;
    }

    private int row(double x, double y) {
        if (this.rows <= 0 || x < this.left + 8 || x > this.left + this.wide - 8 || y < this.top) return -1;
        int row = (int) ((y - this.top) / 15);
        return row < this.rows ? row : -1;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        float in = Math.min(1, (this.age + g.partialTicks()) / 16);
        g.fillGradient(0, this.height * 5 / 9, this.width, this.height, 0, Math.round(0xC4 * in) << 24 | 0x080406);
        if (this.age < 14) g.fill(0, 0, this.width, this.height, Math.round(255 * (1 - (this.age + g.partialTicks()) / 14)) << 24);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        if (this.over || this.minecraft.level == null) return;
        this.parts(g);
        this.wide = Math.min(372, this.width - 12);
        this.left = (this.width - this.wide) / 2;
        List<Component> answers = this.answers();
        if (!this.leaving && this.line.line().getString().isEmpty()) return;
        boolean scene = this.line.speaker() < 0;
        List<FormattedCharSequence> words = this.font.split(this.leaving ? DateClient.text("leave.sure") : this.line.line(), this.wide - 20);
        boolean said = !this.line.said().getString().isEmpty() && !this.leaving;
        int high = 12 + (scene && !this.leaving ? 0 : 13) + (said ? 10 : 0) + words.size() * 10 + (answers.isEmpty() ? 0 : 6 + answers.size() * 15) + 6, y = this.height - high - 14;
        Ui.panel(g, this.left, y, this.wide, high, false);
        g.nextStratum();
        int x = this.left + 10;
        y += 8;
        if (!scene || this.leaving) {
            Entity who = this.minecraft.level.getEntity(this.leaving ? this.who() : this.line.speaker());
            if (who != null) {
                Ui.title(g, who.getDisplayName(), x + this.font.width(who.getDisplayName()) * 0.53F, y, 1, this.begin.love() ? DateClient.PINK : Ui.GOLD);
                if (who instanceof Seen seen && who.getId() == this.who()) {
                    MutableComponent like = Component.empty();
                    int n = 0;
                    for (Trait t : Trait.of(seen.guise())) like.append(n++ == 0 ? "" : " · ").append(t.title(seen.guise().woman()));
                    Ui.fittedLeft(g, like, x + this.font.width(who.getDisplayName()) * 1.06F + 8, y + 2, this.wide - 130 - this.font.width(who.getDisplayName()), Ui.DIM);
                }
            }
            this.gauge(g, this.left + this.wide - 10, y);
            y += 13;
        }
        if (said) {
            Ui.fittedLeft(g, DateClient.text("you", this.line.said()), x, y, this.wide - 20, 0xFFB8A890);
            y += 10;
        }
        int[] left = {this.leaving ? 10000 : this.read};
        for (FormattedCharSequence row : words) {
            int[] letters = {left[0]};
            FormattedCharSequence part = sink -> row.accept((i, style, code) -> letters[0]-- > 0 && sink.accept(i, style, code));
            g.text(this.font, part, scene && !this.leaving ? this.width / 2 - this.font.width(row) / 2 : x, y, scene && !this.leaving ? 0xFFE8D8C0 : Ui.PALE);
            int[] n = {0};
            row.accept((_, _, _) -> {
                n[0]++;
                return true;
            });
            left[0] = Math.max(0, left[0] - n[0]);
            y += 10;
        }
        this.rows = 0;
        if (!answers.isEmpty()) {
            y += 5;
            this.top = y;
            this.rows = answers.size();
            int over = this.row(g.mouseX(), g.mouseY());
            boolean open = this.leaving || this.mine();
            for (int i = 0; i < answers.size(); i++) {
                boolean on = open && over == i && this.chosen < 0 || this.chosen == i;
                g.fill(this.left + 8, y, this.left + this.wide - 8, y + 14, on ? 0xA0502A34 : 0x70201418);
                g.fill(this.left + 8, y, this.left + 9, y + 14, on ? DateClient.ROSE : 0xFF6A5230);
                Ui.small(g, Component.literal(String.valueOf(i + 1)), this.left + 14, y + 4, open ? Ui.GOLD : Ui.DIM);
                Ui.fittedLeft(g, answers.get(i), this.left + 25, y + 4, this.wide - 42, !open || this.chosen >= 0 && this.chosen != i ? 0xFF8A8078 : on ? 0xFFFFF0D8 : Ui.PALE);
                y += 15;
            }
        }
        Component foot = !this.leaving && !this.mine() ? DateClient.text("turn", this.line.turn()) : this.line.answers().isEmpty() && !this.leaving ? DateClient.text("foot.on", this.minecraft.options.keyTogglePerspective.getTranslatedKeyMessage()) : DateClient.text("foot", this.minecraft.options.keyTogglePerspective.getTranslatedKeyMessage());
        if (this.begin.sort() == STANDING) foot = answers.isEmpty() ? DateClient.text("foot.click") : DateClient.text("foot.three");
        Ui.smallCentered(g, foot, this.width / 2F, this.height - 10, 0xFF9A9082);
    }

    /** How the evening goes: a line of hearts that fills. */
    private void gauge(GuiGraphicsExtractor g, int right, int y) {
        int w = 62, x = right - w;
        int color = this.shown >= 75 ? 0xF07A98 : this.shown >= 45 ? 0xE8A860 : 0x8A8078;
        Ui.bar(g, x, y + 2, w, 5, this.shown / 100F, color);
        if (this.flash > 0) {
            float up = (40 - this.flash) / 40F;
            boolean good = this.line.change() > 0;
            Ui.smallRight(g, Component.literal(good ? this.line.change() >= 14 ? "♥♥" : "♥" : "…"), right + 2, y - 6 - up * 7, Math.round(255 * Math.min(1, this.flash / 14F)) << 24 | (good ? 0xF07A98 : 0x9A9082));
        }
    }

    /** The parts of the evening, with a light on the present one. */
    private void parts(GuiGraphicsExtractor g) {
        List<Component> parts = this.begin.parts();
        int n = parts.size(), step = 58, x = this.width / 2 - step * (n - 1) / 2, y = 11, now = Math.clamp(this.line.part(), 0, n - 1);
        g.fillGradient(0, 0, this.width, 26, 0x90080406, 0x00080406);
        g.fill(x, y, x + step * (n - 1), y + 1, 0xC06A5230);
        g.fill(x, y, x + step * now, y + 1, 0xFFE8C878);
        for (int i = 0; i < n; i++) {
            int cx = x + step * i, r = i == now ? 2 : 1;
            if (i == now) Ui.picture(g, Ui.HALO, cx - 8, y - 8, 17, 17, 0x90F0A0A8);
            g.fill(cx - r, y - r, cx + r + 1, y + r + 1, i == now ? 0xFFFFF0C8 : i < now ? 0xFFE8C878 : 0xFF7A6644);
            Ui.smallCentered(g, parts.get(i), cx + 0.5F, y + 6, i == now ? Ui.GOLD : 0xFF9A9082);
        }
    }

    @Override
    public Component getNarrationMessage() {
        return Component.empty().append(this.line.line());
    }

    @Override
    public void onClose() {
        this.leaving = true;
    }
}
