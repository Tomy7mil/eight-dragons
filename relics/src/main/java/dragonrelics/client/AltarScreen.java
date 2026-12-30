package dragonrelics.client;

import dragonrelics.Affix;
import dragonrelics.DragonRelics;
import dragonrelics.Relic;
import dragonrelics.RelicItem;
import dragonrelics.Tier;
import dragonrelics.altar.AltarMenu;
import dragonrelics.gear.Gear;
import dragonrelics.gear.Temper;
import dragonrelics.gear.Vein;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** The relic lies on the left over a turning circle; on the right stands what it is, what it would become and the three things that can be done. */
public class AltarScreen extends AbstractContainerScreen<AltarMenu> {
    private static final Identifier BACKGROUND = DragonRelics.id("textures/gui/altar.png"), CIRCLE = DragonRelics.id("textures/gui/altar_circle.png"), BUTTONS = DragonRelics.id("textures/gui/altar_buttons.png");
    private static final String[] ACTIONS = {"upgrade", "reroll", "break"};
    private static final int PANEL = 100, BUTTON_Y = 97, BUTTON_WIDTH = 37, BUTTON_HEIGHT = 18;
    private int age, sure;

    public AltarScreen(AltarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 222, 210);
        this.titleLabelX = 10;
        this.titleLabelY = 6;
        this.inventoryLabelX = 30;
        this.inventoryLabelY = 116;
    }

    @Override
    protected void containerTick() {
        this.age++;
        if (this.sure > 0) this.sure--;
    }

    private int buttonX(int i) {
        return this.leftPos + PANEL - 1 + i * (BUTTON_WIDTH + 1);
    }

    private int hovered(double x, double y) {
        for (int i = 0; i < 3; i++) if (x >= this.buttonX(i) && x < this.buttonX(i) + BUTTON_WIDTH && y >= this.topPos + BUTTON_Y && y < this.topPos + BUTTON_Y + BUTTON_HEIGHT) return i;
        return -1;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        g.blit(GuiPipeline.TEXTURED, BACKGROUND, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
        float time = this.age + this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        ItemStack stack = this.menu.relic();
        int color = stack.getItem() instanceof RelicItem item ? item.relic.tier.color : Gear.of(stack) instanceof Temper t ? t.tier().color : 0x9A7A48;
        for (int i = 0; i < 2; i++) {
            int half = i == 0 ? 34 : 23;
            g.pose().pushMatrix();
            g.pose().translate(this.leftPos + 52, this.topPos + 53);
            g.pose().rotate(time * (i == 0 ? 0.012F : -0.02F));
            g.blit(GuiPipeline.TEXTURED, CIRCLE, -half, -half, 0, 0, half * 2, half * 2, 64, 64, 64, 64, (stack.isEmpty() ? 0x70000000 : 0xF0000000) | color);
            g.pose().popMatrix();
        }
        // the panel of the middle says what is missing with an empty shape of it
        if (this.menu.getSlot(AltarMenu.OFFERING).getItem().isEmpty() && this.wantedOffering(stack) > 0) {
            ItemStack wanted = this.offering(this.wantedOffering(stack));
            g.item(wanted, this.leftPos + 71, this.topPos + 90);
            g.fill(this.leftPos + 71, this.topPos + 90, this.leftPos + 87, this.topPos + 106, 0xA01E1814);
        }
        int over = this.hovered(g.mouseX(), g.mouseY());
        for (int i = 0; i < 3; i++) {
            boolean can = this.menu.can(this.minecraft.player, i);
            int state = !can ? 2 : i == over ? 1 : 0;
            g.blit(GuiPipeline.TEXTURED, BUTTONS, this.buttonX(i), this.topPos + BUTTON_Y, 0, state * BUTTON_HEIGHT, BUTTON_WIDTH, BUTTON_HEIGHT, 64, 64);
            Component label = Component.translatable("gui." + DragonRelics.ID + "." + (i == AltarMenu.BREAK && this.sure > 0 ? "sure" : i == AltarMenu.UPGRADE && Gear.flags(stack) != 0 ? "temper" : ACTIONS[i]));
            g.centeredText(this.font, label, this.buttonX(i) + BUTTON_WIDTH / 2 + 1, this.topPos + BUTTON_Y + 5, !can ? 0xFF857866 : i == AltarMenu.BREAK && this.sure > 0 ? 0xFFFF7A6A : 0xFFFFF0D0);
        }
    }

    /** Level of what has to be offered for the next step of what lies on the altar, 0 for nothing. */
    private int wantedOffering(ItemStack stack) {
        if (Gear.flags(stack) != 0) return Gear.next(stack) instanceof Tier next ? Gear.offering(next) : 0;
        return stack.getItem() instanceof RelicItem && RelicItem.level(stack) < Relic.MAX_LEVEL ? RelicItem.level(stack) + 1 : 0;
    }

    /** One of the things that can be offered, another each second. */
    private ItemStack offering(int level) {
        List<ItemStack> all = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(AltarMenu.offering(level)).forEach(i -> all.add(new ItemStack(i)));
        return all.isEmpty() ? ItemStack.EMPTY : all.get(this.age / 20 % all.size());
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
        g.text(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFF0DCA8);
        g.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFFE0C896);
        ItemStack stack = this.menu.relic();
        if (Gear.flags(stack) != 0) {
            this.gear(g, stack);
            return;
        }
        if (!(stack.getItem() instanceof RelicItem item)) {
            int y = 24;
            for (var line : this.font.split(Component.translatable("gui." + DragonRelics.ID + ".empty"), 108)) {
                g.text(this.font, line, PANEL + 3, y, 0xFFA89880);
                y += 10;
            }
            return;
        }
        Relic relic = item.relic;
        int level = RelicItem.level(stack), y = 20;
        var name = this.font.split(stack.getHoverName(), 110);
        for (int i = 0; i < Math.min(2, name.size()); i++, y += 9) g.text(this.font, name.get(i), PANEL + 3, y, 0xFF000000 | relic.tier.color);
        y += 2;
        y = this.number(g, relic, relic.a, level, y, 1);
        y = this.number(g, relic, relic.b, level, y, 2);
        for (Affix affix : this.menu.affixes()) {
            if (y > 84) break;
            for (var line : this.font.split(affix.text(level), 112)) {
                g.text(this.font, line, PANEL + 3, y, 0xFFFFFFFF);
                y += 9;
            }
        }
    }

    /** What a weapon or a piece of armour has, and what the next temper would add. */
    private void gear(GuiGraphicsExtractor g, ItemStack stack) {
        Temper temper = Gear.of(stack);
        int y = 19;
        var name = this.font.split(stack.getHoverName(), 112);
        for (int i = 0; i < Math.min(2, name.size()); i++, y += 9) g.text(this.font, name.get(i), PANEL + 3, y, 0xFF000000 | (temper == null ? 0xE8E0F4 : temper.tier().color));
        y++;
        if (temper != null) {
            g.text(this.font, temper.tier().title(), PANEL + 3, y, 0xFFFFFFFF);
            y += 10;
            for (Vein vein : temper.veins()) {
                var lines = this.font.split(vein.text(temper.strength()), 109);
                if (y + lines.size() * 9 > 96) break;
                for (var line : lines) {
                    g.text(this.font, line, PANEL + 3, y, 0xFFFFFFFF);
                    y += 9;
                }
            }
        }
        if (Gear.next(stack) instanceof Tier next && y <= 76) for (var line : this.font.split(Component.translatable("gui." + DragonRelics.ID + ".next_temper", next.title(), next.ordinal() + 1), 112)) {
            if (y > 87) break;
            g.text(this.font, line, PANEL + 3, y, 0xFF8CF07A);
            y += 9;
        }
    }

    /** A number of the ability now, and after the next upgrade. */
    private int number(GuiGraphicsExtractor g, Relic relic, Relic.Value value, int level, int y, int which) {
        if (value.base() == 0) return y;
        Component text = Component.translatable("gui." + DragonRelics.ID + ".number_" + which, value.text(level)).withStyle(ChatFormatting.GRAY);
        g.text(this.font, text, PANEL + 3, y, 0xFFD8CCB4);
        if (level < Relic.MAX_LEVEL && value.step() != 0) g.text(this.font, "→ " + value.text(level + 1), PANEL + 7 + this.font.width(text), y, 0xFF8CF07A);
        return y + 9;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        int over = this.hovered(g.mouseX(), g.mouseY());
        if (over >= 0 && Gear.flags(this.menu.relic()) != 0) this.gearPrices(g, over);
        if (over < 0 || !(this.menu.relic().getItem() instanceof RelicItem item)) return;
        int level = RelicItem.level(this.menu.relic());
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("gui." + DragonRelics.ID + "." + ACTIONS[over] + ".title").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("gui." + DragonRelics.ID + "." + ACTIONS[over] + ".desc").withStyle(ChatFormatting.GRAY));
        boolean creative = this.minecraft.player.isCreative();
        if (over == AltarMenu.UPGRADE) {
            if (level >= Relic.MAX_LEVEL) lines.add(Component.translatable("gui." + DragonRelics.ID + ".max").withStyle(ChatFormatting.AQUA));
            else {
                this.price(lines, AltarMenu.upgradeCost(item.relic, level), AltarMenu.levels(level + 1), creative);
                lines.add(Component.literal("• ").append(Component.translatable("gui." + DragonRelics.ID + ".offering." + (level + 1))).withStyle(this.menu.getSlot(AltarMenu.OFFERING).getItem().is(AltarMenu.offering(level + 1)) ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
        } else if (over == AltarMenu.REROLL) this.price(lines, AltarMenu.rerollCost(item.relic), AltarMenu.REROLL_LEVELS, creative);
        else lines.add(Component.translatable("gui." + DragonRelics.ID + ".yields", RelicItem.salvage(this.menu.relic(), item.relic.tier)).withStyle(ChatFormatting.LIGHT_PURPLE));
        g.setComponentTooltipForNextFrame(this.font, lines, g.mouseX(), g.mouseY());
    }

    private void gearPrices(GuiGraphicsExtractor g, int over) {
        ItemStack stack = this.menu.relic();
        String key = "gui." + DragonRelics.ID + ".";
        List<Component> lines = new ArrayList<>();
        boolean creative = this.minecraft.player.isCreative();
        Temper temper = Gear.of(stack);
        lines.add(Component.translatable(key + (over == AltarMenu.UPGRADE ? "temper" : ACTIONS[over]) + ".title").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable(key + (over == AltarMenu.UPGRADE ? "temper.desc" : over == AltarMenu.REROLL ? "reroll.gear" : "break.gear")).withStyle(ChatFormatting.GRAY));
        if (over == AltarMenu.UPGRADE) {
            if (Gear.next(stack) instanceof Tier next) {
                this.price(lines, Gear.dust(next), Gear.levels(next), creative);
                int offering = Gear.offering(next);
                if (offering > 0) lines.add(Component.literal("• ").append(Component.translatable(key + "offering." + offering)).withStyle(this.menu.getSlot(AltarMenu.OFFERING).getItem().is(AltarMenu.offering(offering)) ? ChatFormatting.GREEN : ChatFormatting.RED));
            } else lines.add(Component.translatable(key + "max").withStyle(ChatFormatting.AQUA));
        } else if (temper == null) lines.add(Component.translatable(key + "no_temper").withStyle(ChatFormatting.RED));
        else if (over == AltarMenu.REROLL) this.price(lines, Gear.rerollDust(temper), AltarMenu.REROLL_LEVELS, creative);
        else lines.add(Component.translatable(key + "yields", Gear.salvage(temper)).withStyle(ChatFormatting.LIGHT_PURPLE));
        g.setComponentTooltipForNextFrame(this.font, lines, g.mouseX(), g.mouseY());
    }

    private void price(List<Component> lines, int dust, int levels, boolean creative) {
        lines.add(Component.literal("• ").append(Component.translatable("gui." + DragonRelics.ID + ".dust", dust)).withStyle(this.menu.dust(this.minecraft.player) >= dust ? ChatFormatting.GREEN : ChatFormatting.RED));
        lines.add(Component.literal("• ").append(Component.translatable("gui." + DragonRelics.ID + ".levels", levels)).withStyle(creative || this.minecraft.player.experienceLevel >= levels ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int action = this.hovered(event.x(), event.y());
        if (action < 0) return super.mouseClicked(event, doubleClick);
        if (!this.menu.can(this.minecraft.player, action)) return true;
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
        // what is valuable needs a second click
        ItemStack stack = this.menu.relic();
        if (action == AltarMenu.BREAK && this.sure == 0 && (Gear.flags(stack) != 0 || stack.getItem() instanceof RelicItem item && (item.relic.tier.ordinal() >= Tier.EPIC.ordinal() || RelicItem.level(stack) > 1))) {
            this.sure = 60;
            return true;
        }
        this.sure = 0;
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, action);
        return true;
    }
}
