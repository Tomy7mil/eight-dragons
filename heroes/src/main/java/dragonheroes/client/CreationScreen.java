package dragonheroes.client;

import dragonheroes.Content;
import dragonheroes.DragonHeroes;
import dragonheroes.Growth;
import dragonheroes.Hero;
import dragonheroes.Look;
import dragonheroes.Payloads;
import dragonheroes.Race;
import dragonheroes.Stat;
import dragonheroes.Vocation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

/** Who one is going to be: lineage, appearance and vocation, with the hero in the middle. */
public class CreationScreen extends Screen {
    private static final int LEFT = 122, RIGHT = 146;
    /** what was being chosen, if the screen is closed before the end */
    private static Look look = new Look(Race.HUMAN, 0, 0, 0);
    private static Vocation vocation = Vocation.WARRIOR;
    private static int step;

    private final boolean again;
    private float turn = -22, spin, round;
    private int age;
    private boolean turning;

    public CreationScreen() {
        super(Ui.text("title"));
        Hero hero = Hero.of(net.minecraft.client.Minecraft.getInstance().player);
        this.again = hero.born();
        if (this.again) {
            look = hero.look();
            Vocation before = Vocation.byId(hero.vocation());
            if (before != null) vocation = before;
            step = 0;
        }
    }

    // ---- what is on it

    @Override
    protected void init() {
        int top = this.top(), bottom = this.height - 24;
        for (int i = 0; i < 3; i++) {
            int to = i;
            this.addRenderableWidget(new Press(this.width / 2 - 117 + i * 79, 24, 76, 15, Ui.text("step." + i), () -> this.go(to)).chosen(() -> step == to));
        }
        int x = 9;
        switch (step) {
            case 0 -> {
                for (Race race : Race.values()) {
                    int i = race.ordinal(), size = this.cell(4);
                    this.addRenderableWidget(new Press(x + i % 3 * (LEFT / 3), top + i / 3 * size, LEFT / 3, size, race.title(), () -> this.race(race), (g, self, hover) -> this.medal(g, self, hover, "race/" + race.id())).chosen(() -> look.race() == race));
                }
            }
            case 1 -> Picker.widgets(x + 3, top, () -> look, l -> look = l, List.of()).forEach(this::addRenderableWidget);
            default -> {
                for (Vocation v : Vocation.values()) {
                    int i = v.ordinal(), size = this.cell(3);
                    this.addRenderableWidget(new Press(x + i % 3 * (LEFT / 3), top + i / 3 * size, LEFT / 3, size, v.title(), () -> vocation = v, (g, self, hover) -> this.medal(g, self, hover, "vocation/" + v.id())).chosen(() -> vocation == v));
                }
            }
        }
        int middle = LEFT + 9 + (this.width - LEFT - RIGHT - 18) / 2;
        if (step > 0) this.addRenderableWidget(new Press(middle - 66, bottom, 64, 17, Ui.text("back"), () -> this.go(step - 1)));
        this.addRenderableWidget(new Press(step > 0 ? middle + 2 : middle - 35, bottom, step > 0 ? 64 : 70, 17, Ui.text(step == 2 ? "begin" : "next"), () -> {
            if (step < 2) this.go(step + 1);
            else this.finish();
        }));
    }

    private int top() {
        return 46;
    }

    private int cell(int rows) {
        return Math.min(46, (this.height - this.top() - 8) / rows);
    }

    private void go(int to) {
        step = to;
        this.rebuildWidgets();
    }

    private void race(Race race) {
        if (look.race() == race) return;
        look = new Look(race, 0, 0, 0).withFigure(look.figure());
        // once around, and facing front again
        this.round = 360 + Math.floorMod(Math.round(-22 - this.turn), 360) - (Math.floorMod(Math.round(-22 - this.turn), 360) > 180 ? 360 : 0);
        this.spin = 0;
    }

    private void finish() {
        ClientPacketDistributor.sendToServer(new Payloads.Choose(look, vocation.ordinal()));
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(dragonheroes.Chimes.CHAPTER), 1, 0.5F));
        this.minecraft.gui.setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public void onClose() {
        super.onClose();
        if (this.minecraft.player != null) this.minecraft.player.sendSystemMessage(Component.translatable("message." + DragonHeroes.ID + ".later", Component.keybind("key." + DragonHeroes.ID + ".sheet")));
        ClientHeroes.later = true;
    }

    @Override
    public void tick() {
        this.age++;
        float step = this.round * 0.16F;
        this.round -= step;
        this.turn += this.spin + step;
        this.spin *= 0.82F;
    }

    // ---- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        Ui.background(g, this.width, this.height);
    }

    private void medal(GuiGraphicsExtractor g, Press self, boolean hover, String texture) {
        boolean on = self.chosen.getAsBoolean();
        int size = Math.min(self.getHeight() - 9, 34) + (hover || on ? 2 : 0), x = self.getX() + (self.getWidth() - size) / 2, y = self.getY() + (self.getHeight() - 8 - size) / 2;
        if (on) Ui.picture(g, Ui.HALO, x - 12, y - 12, size + 24, size + 24, 0xB0FFC860);
        Ui.picture(g, Ui.texture(texture), x, y, size, size, on || hover ? 0xFFFFFFFF : 0xFFB8B0A8);
        Ui.smallCentered(g, self.getMessage(), self.getX() + self.getWidth() / 2F, self.getY() + self.getHeight() - 8, on ? 0xFFFFF0C8 : hover ? Ui.GOLD : Ui.DIM);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        float time = this.age + g.partialTicks();
        Ui.title(g, Ui.text(this.again ? "title.again" : "title"), this.width / 2F, 7, 1.1F, Ui.GOLD);
        int x0 = LEFT + 9, x1 = this.width - RIGHT - 9, middle = (x0 + x1) / 2, floor = this.height - 48;
        Ui.picture(g, Ui.HALO, middle - 85, floor - 150, 170, 180, 0x50FFB850);
        this.ring(g, middle, floor, time);
        float size = (floor - this.top() - 8) / 2.35F;
        Ui.hero(g, x0, this.top() - 10, x1, this.height - 24, Math.min(size, 74), this.turn + g.partialTicks() * (this.spin + this.round * 0.16F), 0, look);
        g.nextStratum();
        Ui.smallCentered(g, Ui.text("turn"), middle, this.height - 33, 0x90C8B898);
        int x = this.width - RIGHT - 9;
        Ui.panel(g, x, this.top() - 3, RIGHT, this.height - this.top() - 5, false);
        if (step == 1) Picker.labels(g, 12, this.top());
        if (step == 2) this.describe(g, x + 9, this.top() + 6, RIGHT - 18);
        else describe(g, look.race(), x + 9, this.top() + 6, RIGHT - 18);
        super.extractRenderState(g);
    }

    /** The circle under the feet, seen from the side. */
    private void ring(GuiGraphicsExtractor g, int x, int y, float time) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1, 0.26F);
        g.pose().rotate(time * 0.006F);
        Ui.picture(g, Ui.CIRCLE, -62, -62, 124, 124, 0xC0FFFFFF);
        g.pose().popMatrix();
    }

    static int describe(GuiGraphicsExtractor g, Race race, int x, int y, int w) {
        String key = "race." + DragonHeroes.ID + "." + race.id();
        Ui.title(g, race.title(), x + w / 2F, y - 1, 1, 0xFF000000 | Ui.mix(race.color, 0xFFFFFF, 0.3F));
        Ui.divider(g, x, y + 12, w);
        y = Ui.wrapped(g, Component.translatable(key + ".desc"), x, y + 20, w, Ui.DIM) + 3;
        for (Component line : Ui.list(key + ".good")) y = Ui.wrapped(g, Component.literal("▲ ").append(line), x, y, w, Ui.GOOD);
        for (Component line : Ui.list(key + ".bad")) y = Ui.wrapped(g, Component.literal("▼ ").append(line), x, y, w, Ui.BAD);
        y += 3;
        y = Ui.wrapped(g, Ui.text("gift", Component.translatable(key + ".gift")), x, y, w, Ui.GOLD);
        return Ui.wrapped(g, Component.translatable(key + ".gift.desc"), x, y, w, Ui.PALE);
    }

    private void describe(GuiGraphicsExtractor g, int x, int y, int w) {
        String key = "vocation." + DragonHeroes.ID + "." + vocation.id();
        Ui.title(g, vocation.title(), x + w / 2F, y - 1, 1, 0xFF000000 | Ui.mix(vocation.color, 0xFFFFFF, 0.3F));
        Ui.divider(g, x, y + 12, w);
        y = Ui.wrapped(g, Component.translatable(key + ".desc"), x, y + 20, w, Ui.DIM) + 3;
        // the ability of the trade: its picture, its name, and all of it under the mouse
        Component ability = Component.translatable("craft." + DragonHeroes.ID + "." + vocation.id());
        Ui.picture(g, Pages.craft(vocation), x - 1, y - 1, 16, 16, 0xFFFFFFFF);
        Ui.small(g, Ui.text("craft.named", ClientHeroes.CRAFT.getTranslatedKeyMessage()), x + 18, y, Ui.DIM);
        Ui.small(g, ability, x + 18, y + 8, Ui.GOLD);
        if (g.mouseX() >= x && g.mouseX() < x + w && g.mouseY() >= y - 1 && g.mouseY() < y + 16)
            g.setTooltipForNextFrame(this.font, Ui.tooltip(ability.copy().withColor(vocation.color), Component.translatable("craft." + DragonHeroes.ID + "." + vocation.id() + ".desc"), Component.translatable("craft." + DragonHeroes.ID + "." + vocation.id() + ".passive").withColor(0x8AD87A)), g.mouseX(), g.mouseY());
        y += 19;
        y = Ui.wrapped(g, Component.literal("▲ ").append(Component.translatable(key + ".trait")), x, y, w, Ui.GOOD);
        String skill = "skill.dragon_skills." + vocation.skill;
        if (vocation.skill != null && Language.getInstance().has(skill)) {
            y = Ui.wrapped(g, Component.literal("▲ ").append(Ui.text("skill", Component.translatable(skill))), x, y, w, Ui.GOOD);
            y = Ui.wrapped(g, Component.literal("▲ ").append(Ui.text("trade")), x, y, w, Ui.GOOD);
        }
        y += 4;
        for (Stat stat : Stat.values()) {
            int i = stat.ordinal(), sx = x + i % 2 * (w / 2), sy = y + i / 2 * 11, points = vocation.start[i];
            Ui.picture(g, stat.icon(), sx, sy - 1, 9, 9, 0xFFFFFFFF);
            float name = this.font.width(stat.title()) * Ui.SMALL, room = w / 2F - 30;
            Ui.scaled(g, stat.title().getVisualOrderText(), sx + 11, sy + 1, Ui.SMALL * Math.min(1, room / name), Ui.PALE);
            Ui.smallRight(g, Component.literal(String.valueOf(points)), sx + w / 2F - 5, sy + 1, points > Stat.START ? Ui.GOOD : points < Stat.START ? Ui.BAD : Ui.PALE);
        }
        y += 49;
        if (this.minecraft.player.getData(Content.HERO).born()) return;
        Ui.small(g, Ui.text("kit"), x, y, Ui.GOLD);
        int i = 0;
        for (String thing : vocation.kit) {
            ItemStack stack = Growth.thing(thing);
            int sx = x + i++ * 19, sy = y + 9;
            g.fakeItem(stack, sx, sy);
            g.itemDecorations(this.font, stack, sx, sy);
            if (g.mouseX() >= sx && g.mouseX() < sx + 17 && g.mouseY() >= sy && g.mouseY() < sy + 17) g.setTooltipForNextFrame(this.font, stack, g.mouseX(), g.mouseY());
        }
    }

    // ---- the mouse turns the hero

    private boolean overHero(double x, double y) {
        return x > LEFT + 9 && x < this.width - RIGHT - 9 && y > this.top() && y < this.height - 26;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        this.turning = this.overHero(event.x(), event.y());
        return this.turning;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!this.turning) return super.mouseDragged(event, dx, dy);
        this.round = 0;
        this.turn -= (float) dx * 1.6F;
        this.spin = Math.clamp((float) -dx * 0.8F, -14F, 14F);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.turning = false;
        return super.mouseReleased(event);
    }
}
