package dragonpacks.client;

import com.mojang.blaze3d.platform.InputConstants;
import dragonpacks.Config;
import dragonpacks.DragonPacks;
import dragonpacks.Trash;
import dragonpacks.network.Payloads;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The bin of {@link Trash}: a small board at the right of every window, at the height of the hotbar. */
@EventBusSubscriber(modid = DragonPacks.ID, value = Dist.CLIENT)
public final class TrashTab {
    private static final Identifier PICTURE = DragonPacks.id("textures/gui/trash.png");
    private static final int WIDE = 26, HIGH = 24, IN_X = 5, IN_Y = 4;
    private static ItemStack bin = ItemStack.EMPTY;
    /** where the button went down: on the bin, or with nothing at the mouse, and then what hangs there now has been dragged */
    private static boolean here, empty;

    private TrashTab() {
    }

    public static void bin(ItemStack stack) {
        bin = stack;
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen && place(screen) != null) event.addListener(new Tab(screen));
    }

    /** Where it hangs in this window, or null if it has none: without a hotbar in it, or without room beside it. */
    @Nullable
    public static Rect2i place(AbstractContainerScreen<?> screen) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!Config.TRASH.get() || player == null || player.isSpectator() || screen instanceof CreativeModeInventoryScreen) return null;
        Slot last = null;
        for (Slot slot : screen.getMenu().slots) if (slot.container == player.getInventory() && slot.getContainerSlot() == 8 && slot.isActive()) last = slot;
        if (last == null || last.x < 0 || last.y < 0) return null;
        int x = screen.getLeftPos() + screen.getImageWidth() - 2, y = screen.getTopPos() + last.y - IN_Y;
        // so many effects that they reach down to here: under the corner instead
        if (screen instanceof InventoryScreen && player.getActiveEffects().size() > 4 && screen.width - x >= 36) {
            x -= WIDE;
            y = screen.getTopPos() + screen.getImageHeight() - 2;
        }
        return x + WIDE > screen.width || y + HIGH > screen.height ? null : new Rect2i(x, y, WIDE, HIGH);
    }

    private static boolean over(AbstractContainerScreen<?> screen, double x, double y) {
        Rect2i at = place(screen);
        return at != null && at.contains((int) x, (int) y);
    }

    /** Only the picture: the clicks are taken before the window sees them. */
    private static final class Tab extends AbstractWidget {
        private final AbstractContainerScreen<?> screen;

        Tab(AbstractContainerScreen<?> screen) {
            super(0, 0, 0, 0, text(""));
            this.screen = screen;
            this.active = false;
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
            Rect2i at = place(this.screen);
            if (at == null) return;
            boolean over = at.contains(g.mouseX(), g.mouseY()), holds = !this.screen.getMenu().getCarried().isEmpty();
            g.blit(GuiPipeline.TEXTURED, PICTURE, at.getX(), at.getY(), 0, 0, WIDE, HIGH, 64, 32);
            int x = at.getX() + IN_X, y = at.getY() + IN_Y;
            if (bin.isEmpty() || over && holds) g.blit(GuiPipeline.TEXTURED, PICTURE, x, y, over ? 42 : 26, 0, 16, 16, 64, 32);
            else {
                g.item(bin, x, y);
                g.itemDecorations(Minecraft.getInstance().font, bin, x, y);
                // half gone already
                g.nextStratum();
                g.fill(x, y, x + 16, y + 16, over ? 0x40FFECC8 : 0x90201816);
            }
            if (!over || holds) return;
            List<Component> lines = new ArrayList<>();
            lines.add(text(""));
            if (bin.isEmpty()) {
                lines.add(text(".desc").withStyle(ChatFormatting.GRAY));
                lines.add(text(".desc2").withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(bin.getHoverName().copy().append(bin.getCount() > 1 ? " ×" + bin.getCount() : ""));
                lines.add(text(".back").withStyle(ChatFormatting.GRAY));
                lines.add(text(".back2").withStyle(ChatFormatting.GRAY));
            }
            g.setComponentTooltipForNextFrame(Minecraft.getInstance().font, lines, g.mouseX(), g.mouseY());
        }
    }

    private static net.minecraft.network.chat.MutableComponent text(String key) {
        return Component.translatable("gui." + DragonPacks.ID + ".trash" + key);
    }

    private static void send(AbstractContainerScreen<?> screen, int what) {
        ClientPacketDistributor.sendToServer(new Payloads.Throw(screen.getMenu().containerId, what));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(what == Trash.BACK ? SoundEvents.BUNDLE_REMOVE_ONE : SoundEvents.BUNDLE_INSERT), 0.8F, 0.6F));
    }

    // the window itself would take a click beside it for throwing things on the floor

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPress(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        boolean holds = !screen.getMenu().getCarried().isEmpty();
        here = over(screen, event.getMouseX(), event.getMouseY());
        empty = !holds;
        if (!here) return;
        event.setCanceled(true);
        var button = event.getMouseButtonEvent();
        if (holds && (button.isLeftMouse() || button.isRightMouse())) send(screen, button.isLeftMouse() ? Trash.ALL : Trash.ONE);
        else if (!holds && !bin.isEmpty() && button.isLeftMouse()) send(screen, Trash.BACK);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRelease(ScreenEvent.MouseButtonReleased.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        boolean was = here;
        here = false;
        if (was) event.setCanceled(true);
        else if (empty && event.getMouseButtonEvent().isLeftMouse() && over(screen, event.getMouseX(), event.getMouseY()) && !screen.getMenu().getCarried().isEmpty()) {
            // taken in one place and let go over the bin
            event.setCanceled(true);
            send(screen, Trash.ALL);
        }
        empty = false;
    }

    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (event.getKey() != InputConstants.KEY_DELETE || !(event.getScreen() instanceof AbstractContainerScreen<?> screen) || screen.getFocused() instanceof EditBox || place(screen) == null) return;
        Slot slot = screen.getRawHoveredSlot();
        LocalPlayer player = Minecraft.getInstance().player;
        if (slot == null || !slot.hasItem() || !screen.getMenu().getCarried().isEmpty() || !Trash.own(player, screen.getMenu(), slot) || !slot.mayPickup(player)) return;
        event.setCanceled(true);
        send(screen, slot.index);
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        bin = ItemStack.EMPTY;
    }
}
