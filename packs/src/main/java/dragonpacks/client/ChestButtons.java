package dragonpacks.client;

import dragonpacks.Config;
import dragonpacks.DragonPacks;
import dragonpacks.PackItem;
import dragonpacks.Packs;
import dragonpacks.menu.PackMenu;
import dragonpacks.network.Payloads;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** The small buttons of all windows that hold things: order over the slots, and between them and the bag two arrows that move everything at once. */
@EventBusSubscriber(modid = DragonPacks.ID, value = Dist.CLIENT)
public final class ChestButtons extends AbstractWidget {
    private static final Identifier BUTTONS = DragonPacks.id("textures/gui/buttons.png");
    private static final int SIZE = 14;

    /** What a button does: its picture, its text and how many lines more there are. */
    private enum Kind {
        SORT(0, 0, "sort", 1), NEAR(0, 28, "chests", 3), OWN(0, 0, "own", 1), PACKS(0, 28, "all", 1), IN(14, 28, "in", 2), OUT(28, 28, "out", 1);

        final int u, v, lines;
        final String key;

        Kind(int u, int v, String key, int lines) {
            this.u = u;
            this.v = v;
            this.key = key;
            this.lines = lines;
        }

        CustomPacketPayload what() {
            return switch (this) {
                case SORT -> new Payloads.TidyChests(false);
                case NEAR -> new Payloads.TidyChests(true);
                case OWN -> new Payloads.TidyOwn();
                case PACKS -> new Payloads.TidyAll();
                case IN -> new Payloads.Move(true, Minecraft.getInstance().hasShiftDown());
                case OUT -> new Payloads.Move(false, false);
            };
        }
    }

    private final AbstractContainerScreen<?> screen;
    private final Kind kind;
    /** from the right edge of the window, and from its top */
    private final int right, down;

    private ChestButtons(AbstractContainerScreen<?> screen, Kind kind, int right, int down) {
        super(0, 0, SIZE, SIZE, Component.translatable("gui." + DragonPacks.ID + "." + kind.key));
        this.screen = screen;
        this.kind = kind;
        this.right = right;
        this.down = down;
        this.place();
    }

    /** Where the bag begins in a window: the arrows lie on the strip above it. */
    private static int bag(AbstractContainerScreen<?> screen) {
        for (var slot : screen.getMenu().slots) if (slot.container == Minecraft.getInstance().player.getInventory() && slot.getContainerSlot() == 9) return slot.y;
        return screen.getImageHeight() - 82;
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!Config.CHEST_BUTTONS.get() || player == null || player.isSpectator() || !(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        if (screen.getClass() == InventoryScreen.class || screen instanceof top.theillusivec4.curios.client.screen.CuriosScreen) {
            event.addListener(new ChestButtons(screen, Kind.OWN, 7, 64));
            if (packs(player)) event.addListener(new ChestButtons(screen, Kind.PACKS, 7 + SIZE + 2, 64));
        }
        boolean chest = screen instanceof ContainerScreen, box = screen instanceof ShulkerBoxScreen;
        if (chest) event.addListener(new ChestButtons(screen, Kind.NEAR, 7, 2));
        if (chest || box) event.addListener(new ChestButtons(screen, Kind.SORT, 7 + (box ? 0 : SIZE + 2), 2));
        if (chest || box || screen instanceof HopperScreen || screen instanceof DispenserScreen || screen instanceof PackScreen) {
            int y = bag(screen) - SIZE + (screen instanceof PackScreen ? 0 : -1), x = screen instanceof PackScreen ? screen.getImageWidth() - PackMenu.LEFT - 162 : 7;
            event.addListener(new ChestButtons(screen, Kind.OUT, x, y));
            event.addListener(new ChestButtons(screen, Kind.IN, x + SIZE + 1, y));
        }
    }

    private static boolean packs(LocalPlayer player) {
        if (!Packs.worn(player).isEmpty()) return true;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) if (player.getInventory().getItem(i).getItem() instanceof PackItem) return true;
        return false;
    }

    private void place() {
        this.setX(this.screen.getLeftPos() + this.screen.getImageWidth() - this.right - SIZE);
        this.setY(this.screen.getTopPos() + this.down);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
        this.place();
        boolean over = this.isMouseOver(g.mouseX(), g.mouseY());
        g.blit(GuiPipeline.TEXTURED, BUTTONS, this.getX(), this.getY(), this.kind.u, this.kind.v + (over ? SIZE : 0), SIZE, SIZE, 64, 64);
        if (!over) return;
        List<Component> lines = new ArrayList<>(List.of(this.getMessage()));
        for (int i = 1; i <= this.kind.lines; i++) lines.add(Component.translatable("gui." + DragonPacks.ID + "." + this.kind.key + ".desc" + (i == 1 ? "" : i)).withStyle(ChatFormatting.GRAY));
        g.setComponentTooltipForNextFrame(Minecraft.getInstance().font, lines, g.mouseX(), g.mouseY());
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        ClientPacketDistributor.sendToServer(this.kind.what());
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
