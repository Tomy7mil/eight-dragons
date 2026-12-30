package dragongrimoires.client;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.ModContent;
import dragongrimoires.School;
import dragongrimoires.item.GrimoireItem;
import dragongrimoires.network.Payloads;
import dragongrimoires.spell.Inscription;
import dragongrimoires.spell.Rune;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Hold the key, point at a spell, let go. */
public class SpellWheel extends Screen {
    private static final Identifier WHEEL = DragonGrimoires.id("textures/gui/wheel.png"), SLOT = DragonGrimoires.id("textures/gui/spell_slot.png");
    private final List<Inscription> spells;
    /** more spells than these are shown by elements */
    private static final int CROWDED = 14;
    private int hovered = -1, age;
    private School element;

    public SpellWheel() {
        super(Component.translatable("key." + DragonGrimoires.ID + ".wheel"));
        this.spells = GrimoireItem.knownSpells(net.minecraft.client.Minecraft.getInstance().player);
    }

    @Override
    public void tick() {
        this.age++;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fill(0, 0, this.width, this.height, 0x50000010);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        float partial = this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float open = Fx.easeOut((this.age + partial) / 5);
        int cx = this.width / 2, cy = this.height / 2;
        if (this.spells.isEmpty()) return;
        if (this.spells.size() > CROWDED) this.elements(g, cx, cy, partial, open);
        else this.circle(g, cx, cy, partial, open);
    }

    private void sigil(GuiGraphicsExtractor g, int cx, int cy, float partial, int half) {
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().rotate((this.age + partial) * 0.006F);
        g.blit(WHEEL, -half, -half, half, half, 0, 1, 0, 1);
        g.pose().popMatrix();
    }

    private static void slot(GuiGraphicsExtractor g, Inscription spell, int x, int y, boolean over, boolean chosen, float partial) {
        int size = over ? 26 : 20, frame = size / 2 + 5;
        if (over || chosen) g.fill(x - frame - 1, y - frame - 1, x + frame + 1, y + frame + 1, (over ? 0xC0000000 : 0x60000000) | spell.spell().school.color);
        g.blit(SLOT, x - frame, y - frame, x + frame, y + frame, 0, 1, 0, 1);
        MagicHud.icon(g, spell, x - size / 2, y - size / 2, size, partial);
    }

    /** All the spells around, and what they do in the middle. */
    private void circle(GuiGraphicsExtractor g, int cx, int cy, float partial, float open) {
        double mx = g.mouseX() - cx, my = g.mouseY() - cy;
        int n = this.spells.size();
        this.hovered = mx * mx + my * my < 18 * 18 ? -1 : Math.floorMod((int) Math.round((Math.atan2(my, mx) + Math.PI / 2) / Mth.TWO_PI * n), n);
        this.sigil(g, cx, cy, partial, Math.round(96 * open));
        Inscription current = MagicHud.selected(this.spells);
        for (int i = 0; i < n; i++) {
            double a = i * Mth.TWO_PI / n - Math.PI / 2;
            int r = Math.round(74 * open);
            slot(g, this.spells.get(i), cx + (int) Math.round(Math.cos(a) * r), cy + (int) Math.round(Math.sin(a) * r), i == this.hovered, this.spells.get(i) == current, partial);
        }
        Inscription shown = this.hovered >= 0 ? this.spells.get(this.hovered) : current;
        if (shown != null) this.describe(g, shown, cx, cy - 22, 100, true);
    }

    /** A thick grimoire: the elements in the middle, and around them the spells of the one pointed at. */
    private void elements(GuiGraphicsExtractor g, int cx, int cy, float partial, float open) {
        double mx = g.mouseX() - cx, my = g.mouseY() - cy, far = Math.sqrt(mx * mx + my * my), angle = Math.atan2(my, mx);
        List<School> schools = this.spells.stream().map(s -> s.spell().school).distinct().sorted().toList();
        Inscription current = MagicHud.selected(this.spells);
        if (this.element == null) this.element = current == null ? schools.getFirst() : current.spell().school;
        int n = schools.size();
        if (far > 14 && far < 56) this.element = schools.get(Math.floorMod((int) Math.round((angle + Math.PI / 2) / Mth.TWO_PI * n), n));
        this.sigil(g, cx, cy, partial, Math.round(112 * open));
        for (int i = 0; i < n; i++) {
            School school = schools.get(i);
            double a = i * Mth.TWO_PI / n - Math.PI / 2;
            int x = cx + (int) Math.round(Math.cos(a) * 38 * open), y = cy + (int) Math.round(Math.sin(a) * 38 * open), half = school == this.element ? 14 : 11;
            if (school == this.element) g.fill(x - half, y - half, x + half, y + half, 0xB0000000 | school.color);
            g.blit(SLOT, x - half, y - half, x + half, y + half, 0, 1, 0, 1);
            g.item(new ItemStack(ModContent.GEM_ITEMS.get(school).get()), x - 8, y - 8);
        }
        // the spells open like a fan on the side of their element
        List<Inscription> fan = this.spells.stream().filter(s -> s.spell().school == this.element).toList();
        double middle = schools.indexOf(this.element) * Mth.TWO_PI / n - Math.PI / 2, step = Math.min(0.34, Mth.TWO_PI / fan.size());
        double turn = Math.IEEEremainder(angle - middle, Mth.TWO_PI);
        int over = far < 56 ? -1 : (int) Math.clamp(Math.round(turn / step + (fan.size() - 1) / 2.0), 0L, fan.size() - 1L);
        this.hovered = over < 0 ? -1 : this.spells.indexOf(fan.get(over));
        for (int i = 0; i < fan.size(); i++) {
            double a = middle + (i - (fan.size() - 1) / 2.0) * step;
            slot(g, fan.get(i), cx + (int) Math.round(Math.cos(a) * 88 * open), cy + (int) Math.round(Math.sin(a) * 88 * open), i == over, fan.get(i) == current, partial);
        }
        Inscription shown = over >= 0 ? fan.get(over) : current;
        if (shown != null) this.describe(g, shown, 8, cy - 40, cx - 128, false);
    }

    private void describe(GuiGraphicsExtractor g, Inscription spell, int x, int y, int wide, boolean centered) {
        List<FormattedCharSequence> lines = new ArrayList<>(this.font.split(spell.title(), wide));
        List<Integer> colors = new ArrayList<>(java.util.Collections.nCopies(lines.size(), 0xFFFFFFFF));
        for (Component part : centered ? List.of(spell.spell().description()) : Stream.concat(Stream.of(spell.spell().description()), spell.runes().stream().map(Rune::title)).toList())
            for (var line : this.font.split(part, wide)) {
                lines.add(line);
                colors.add(0xFFD8D8E4);
            }
        lines.add(Component.translatable("tooltip." + DragonGrimoires.ID + ".cost", spell.mana()).getVisualOrderText());
        colors.add(0xFF7FC4FF);
        if (!centered) g.fill(x - 4, y - 4, x + wide + 4, y + lines.size() * 11 + 3, 0xA0100818);
        for (int i = 0; i < lines.size(); i++) {
            if (centered) g.centeredText(this.font, lines.get(i), x, y + i * 11, colors.get(i));
            else g.text(this.font, lines.get(i), x, y + i * 11, colors.get(i));
        }
    }

    private void choose() {
        if (this.hovered >= 0) {
            ClientMagic.selected = this.spells.get(this.hovered).id();
            ClientPacketDistributor.sendToServer(new Payloads.Select(ClientMagic.selected));
        }
        this.onClose();
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (MagicHud.WHEEL.matches(event)) {
            this.choose();
            return true;
        }
        return super.keyReleased(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        this.choose();
        return true;
    }
}
