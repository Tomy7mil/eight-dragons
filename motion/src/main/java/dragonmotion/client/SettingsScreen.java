package dragonmotion.client;

import dragonmotion.DragonMotion;
import dragonmotion.Settings;
import dragonmotion.anim.WeaponKind;
import dragonmotion.combat.Kinds;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;
import com.mojang.blaze3d.platform.InputConstants;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Every part of the mod can be switched off or made weaker, with the player beside it to see the change at once. */
@EventBusSubscriber(modid = DragonMotion.ID, value = Dist.CLIENT)
public final class SettingsScreen extends Screen {
    private static final KeyMapping.Category CATEGORY = com.iafenvoy.iceandfire.registry.IafKeyMappings.CATEGORY;
    private static final KeyMapping OPEN = new KeyMapping("key." + DragonMotion.ID + ".open", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), CATEGORY);
    private static final int WIDTH = 142, ROW = 22, MIRROR = 100;

    @Nullable
    private final Screen parent;
    private int left, top;

    private SettingsScreen(@Nullable Screen parent) {
        super(text("title"));
        this.parent = parent;
    }

    /** From another screen, to which it goes back. */
    public static void open(@Nullable Screen parent) {
        Minecraft.getInstance().gui.setScreen(new SettingsScreen(parent));
    }

    public static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, Settings.CLIENT);
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new SettingsScreen(parent));
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (OPEN.consumeClick()) if (mc.gui.screen() == null) mc.gui.setScreen(new SettingsScreen(null));
    }

    private static Component text(String key, Object... values) {
        return Component.translatable("gui." + DragonMotion.ID + "." + key, values);
    }

    @Override
    protected void init() {
        boolean mirror = this.minecraft.player != null;
        List<ModConfigSpec.BooleanValue> toggles = List.of(Settings.BODY, Settings.HANDS, Settings.COMBAT, Settings.STANCE, Settings.GESTURES, Settings.TRAILS, Settings.HELD_LIGHTS, Settings.FLAMES, Settings.GLOW);
        List<ModConfigSpec.IntValue> strengths = List.of(Settings.WALK, Settings.IDLE, Settings.SWAY, Settings.KICK, Settings.TRAIL, Settings.HEART_SIZE);
        this.left = (this.width - 2 * WIDTH - 6 - (mirror ? MIRROR + 8 : 0)) / 2;
        this.top = Math.max(26, (this.height - 9 * ROW - 24) / 2);
        for (int i = 0; i < toggles.size(); i++) {
            ModConfigSpec.BooleanValue value = toggles.get(i);
            Button button = Button.builder(label(value), b -> {
                value.set(!value.get());
                b.setMessage(label(value));
            }).bounds(this.left, this.top + i * ROW, WIDTH, 20).build();
            button.setTooltip(Tooltip.create(text(name(value) + ".tip")));
            this.addRenderableWidget(button);
        }
        int x = this.left + WIDTH + 6;
        for (int i = 0; i < strengths.size(); i++) {
            Strength slider = new Strength(x, this.top + i * ROW, strengths.get(i));
            slider.setTooltip(Tooltip.create(text(name(strengths.get(i)) + ".tip")));
            this.addRenderableWidget(slider);
        }
        this.addRenderableWidget(Button.builder(hearts(), b -> {
            Settings.HEARTS.set(Settings.When.values()[(Settings.HEARTS.get().ordinal() + 1) % Settings.When.values().length]);
            b.setMessage(hearts());
        }).bounds(x, this.top + 6 * ROW, WIDTH, 20).tooltip(Tooltip.create(text("hearts.tip"))).build());
        this.addRenderableWidget(Button.builder(text("reset"), b -> {
            Settings.HEARTS.set(Settings.HEARTS.getDefault());
            for (ModConfigSpec.BooleanValue value : toggles) value.set(value.getDefault());
            for (ModConfigSpec.IntValue value : strengths) value.set(value.getDefault());
            this.rebuildWidgets();
        }).bounds(x, this.top + 7 * ROW, WIDTH, 20).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).bounds(x, this.top + 8 * ROW, WIDTH, 20).build());
        if (mirror) this.addRenderableWidget(Button.builder(text("strike"), b -> this.strike()).bounds(x + WIDTH + 8, this.top + 8 * ROW, MIRROR, 20).tooltip(Tooltip.create(text("strike.tip"))).build());
    }

    /** Goes through the chain of what is held, only for the mirror. */
    private void strike() {
        Motion motion = Motion.of(this.minecraft.player);
        boolean dual = Kinds.dual(this.minecraft.player);
        int step = motion.nextStep();
        motion.strike(step, dual && WeaponKind.turn(step, true) == step, dual, this.minecraft.player.getCurrentItemAttackStrengthDelay(), Motion.SOMEBODY);
    }

    private static String name(ModConfigSpec.ConfigValue<?> value) {
        return value.getPath().getLast();
    }

    private static Component label(ModConfigSpec.BooleanValue value) {
        return CommonComponents.optionNameValue(text(name(value)), value.get() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    private static Component hearts() {
        return CommonComponents.optionNameValue(text("hearts"), text("hearts." + Settings.HEARTS.get().name().toLowerCase(java.util.Locale.ROOT)));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        graphics.centeredText(this.font, this.title, this.width / 2, this.top - 16, -1);
        if (this.minecraft.player == null) return;
        int x = this.left + 2 * WIDTH + 14, bottom = this.top + 8 * ROW - 4;
        graphics.fill(x, this.top, x + MIRROR, bottom, 0x70000000);
        EntityPortraitWidget.extractEntityInInventoryFollowsMouse(graphics, x, this.top, x + MIRROR, bottom, 58, 0.0625F, this.minecraft.player);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        Settings.CLIENT.save();
        this.minecraft.gui.setScreen(this.parent);
    }

    private static final class Strength extends AbstractSliderButton {
        private final ModConfigSpec.IntValue setting;

        Strength(int x, int y, ModConfigSpec.IntValue setting) {
            super(x, y, WIDTH, 20, Component.empty(), setting.get() / 200.0);
            this.setting = setting;
            this.updateMessage();
        }

        private int percent() {
            return (int) Math.round(this.value * 20) * 10;
        }

        @Override
        protected void updateMessage() {
            this.setMessage(CommonComponents.optionNameValue(text(name(this.setting)), this.percent() == 0 ? CommonComponents.OPTION_OFF : Component.literal(this.percent() + " %")));
        }

        @Override
        protected void applyValue() {
            this.setting.set(this.percent());
        }
    }
}
