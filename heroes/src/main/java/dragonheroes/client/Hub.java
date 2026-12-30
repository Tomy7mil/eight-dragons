package dragonheroes.client;

import com.iafenvoy.iceandfire.client.HubPage;
import dragonheroes.DragonHeroes;
import dragonheroes.Hero;
import dragonheroes.mixin.client.ContainerScreenAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;
import top.theillusivec4.curios.client.screen.CuriosScreen;
import top.theillusivec4.curios.common.network.client.CPacketOpenCurios;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** The bar at the top of all great screens: the bag, the pack, the relics, the hero, the path, the map and the Chronicle are one book with seven pages, and the last sign leads to what one can choose. */
@EventBusSubscriber(modid = DragonHeroes.ID, value = Dist.CLIENT)
public final class Hub extends AbstractWidget {
    /** what the bar takes at the top */
    public static final int HIGH = 19;
    private static final int CELL = 20, ICON = 14;

    /** @param key what opens it, or null @param there whether there is something to be opened @param waits whether something waits there */
    private record Way(String id, Supplier<@Nullable KeyMapping> key, BooleanSupplier there, BooleanSupplier waits, Runnable open) {
    }

    private static final List<Way> WAYS = new ArrayList<>();
    private static final BooleanSupplier NO = () -> false, BORN = () -> Hero.of(Minecraft.getInstance().player).born();

    /** The page that others add: the key and how it is opened. */
    public static void map(KeyMapping key, Runnable open) {
        WAYS.add(new Way("map", () -> key, BORN, NO, open));
    }

    private static List<Way> ways() {
        if (WAYS.stream().noneMatch(w -> w.id.equals("bag"))) {
            Minecraft mc = Minecraft.getInstance();
            WAYS.add(0, new Way("bag", () -> mc.options.keyInventory, () -> true, NO, () -> mc.gui.setScreen(new InventoryScreen(mc.player))));
            if (ClientHeroes.PACKS) WAYS.add(1, new Way("pack", () -> key("key.dragon_packs.open"), PackLink::worn, NO, PackLink::open));
            WAYS.add(ClientHeroes.PACKS ? 2 : 1, new Way("relics", () -> key("key.curios.open.desc"), () -> true, NO, () -> ClientPacketDistributor.sendToServer(new CPacketOpenCurios(ItemStack.EMPTY))));
            int at = ClientHeroes.PACKS ? 3 : 2;
            WAYS.add(at++, new Way("hero", () -> ClientHeroes.SHEET, () -> true, () -> BORN.getAsBoolean() && ClientHeroes.choice(), ClientHeroes::openSheet));
            if (ClientHeroes.PATH) WAYS.add(at, new Way("path", () -> key("key.dragon_skills.open"), BORN, () -> ClientHeroes.points() > 0, ClientHeroes::openPath));
            WAYS.add(new Way("chronicle", () -> ClientHeroes.CHRONICLE, BORN, NO, () -> mc.gui.setScreen(new ChronicleScreen(null))));
            WAYS.add(new Way("options", () -> null, () -> true, NO, () -> mc.gui.setScreen(new Options())));
        }
        return WAYS;
    }

    @Nullable
    private static KeyMapping key(String name) {
        for (KeyMapping key : Minecraft.getInstance().options.keyMappings) if (key.getName().equals(name)) return key;
        return null;
    }

    /** Which page a screen is, or null if it is none. */
    @Nullable
    private static String page(Screen screen) {
        if (screen instanceof HubPage page) return page.hub();
        if (screen.getClass() == InventoryScreen.class || screen instanceof CreativeModeInventoryScreen) return "bag";
        return screen instanceof CuriosScreen ? "relics" : null;
    }

    /** Whether that is one of the seven pages. */
    public static boolean is(Screen screen) {
        return page(screen) != null;
    }

    private final Screen screen;
    private final String now;
    private boolean upright;

    private Hub(Screen screen, String now) {
        super(0, 0, CELL, CELL, Ui.text("hub"));
        this.screen = screen;
        this.now = now;
        this.place();
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (Minecraft.getInstance().player == null || !ModList.get().isLoaded("curios")) return;
        String page = page(event.getScreen());
        // the many tabs of the creative inventory have their arrows where the bar would go, unless the window is large
        if (event.getScreen() instanceof CreativeModeInventoryScreen all && all.getTopPos() < 78) return;
        if (page != null) event.addListener(new Hub(event.getScreen(), page));
    }

    /** The keys of the other pages lead there from every one of them. */
    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Post event) {
        String page = page(event.getScreen());
        if (page == null || Minecraft.getInstance().player == null || event.getScreen().getFocused() instanceof EditBox) return;
        if (event.getScreen() instanceof CreativeModeInventoryScreen) return;
        for (Way way : ways()) {
            KeyMapping key = way.key.get();
            if (way.id.equals(page) || way.id.equals("bag") || key == null || !key.matches(event.getKeyEvent()) || !way.there.getAsBoolean()) continue;
            go(way);
            event.setCanceled(true);
            return;
        }
    }

    private static void go(Way way) {
        LocalPlayer player = Minecraft.getInstance().player;
        // whatever was open is closed on the other side, without letting go of the mouse
        player.connection.send(new ServerboundContainerClosePacket(player.containerMenu.containerId));
        player.containerMenu = player.inventoryMenu;
        Ui.click(1.1F);
        way.open.run();
    }

    /** In the middle at the top; beside a window that needs all the room there is. */
    private void place() {
        int n = ways().size(), long_ = n * CELL + 4;
        this.upright = false;
        int middle = this.screen.width / 2;
        if (this.screen instanceof AbstractContainerScreen<?> window) {
            var at = (ContainerScreenAccessor) window;
            this.upright = at.dragon_heroes$top() < HIGH;
            middle = at.dragon_heroes$left() + at.dragon_heroes$width() / 2;
            if (this.upright) this.setPosition(Math.min(at.dragon_heroes$left() + at.dragon_heroes$width() + 1, this.screen.width - CELL), Math.max(1, (this.screen.height - long_) / 2));
        }
        if (!this.upright) this.setPosition(Math.clamp(middle - long_ / 2, 1, Math.max(1, this.screen.width - long_ - 1)), 1);
        this.setWidth(this.upright ? HIGH - 1 : long_);
        this.setHeight(this.upright ? long_ : HIGH - 1);
    }

    /** What the bar covers beside a window, so that others leave it free. */
    public static List<Rect2i> area(Screen screen) {
        for (var child : screen.children()) if (child instanceof Hub hub) return List.of(new Rect2i(hub.getX(), hub.getY(), hub.getWidth(), hub.getHeight()));
        return List.of();
    }

    private int at(double x, double y) {
        if (x < this.getX() || y < this.getY() || x >= this.getX() + this.getWidth() || y >= this.getY() + this.getHeight()) return -1;
        int i = (int) ((this.upright ? y - this.getY() : x - this.getX()) - 2) / CELL;
        return i >= 0 && i < ways().size() ? i : -1;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
        this.place();
        g.nextStratum();
        Ui.panel(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), false);
        int over = this.at(g.mouseX(), g.mouseY());
        List<Way> ways = ways();
        for (int i = 0; i < ways.size(); i++) {
            Way way = ways.get(i);
            int x = this.getX() + (this.upright ? 0 : 2 + i * CELL), y = this.getY() + (this.upright ? 2 + i * CELL : 0), w = this.upright ? HIGH - 1 : CELL, h = this.upright ? CELL : HIGH - 1;
            boolean here = way.id.equals(this.now), there = way.there.getAsBoolean();
            if (here) g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0x58FFC860);
            else if (over == i && there) g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0x30FFD890);
            Ui.picture(g, Ui.texture("hub/" + way.id), x + (w - ICON) / 2, y + (h - ICON) / 2, ICON, ICON, here ? 0xFFFFF0C8 : !there ? 0x60A09080 : over == i ? 0xFFFFE8B0 : 0xFFD8B878);
            if (way.waits.getAsBoolean() && !here) Ui.dot(g, x + w - 7, y + 2);
        }
        if (over < 0) return;
        Way way = ways.get(over);
        KeyMapping key = way.key.get();
        Component name = Ui.text("hub." + way.id).withColor(0xE8C878);
        if (key != null && !key.isUnbound()) name = Component.empty().append(name).append(Component.literal("  " + key.getTranslatedKeyMessage().getString()).withColor(0x9A9082));
        g.setTooltipForNextFrame(Minecraft.getInstance().font, way.there.getAsBoolean() ? Ui.tooltip(name) : Ui.tooltip(name, Ui.text(way.id.equals("pack") ? "no_pack" : "unborn").withColor(0x9A9082)), g.mouseX(), this.upright ? g.mouseY() : Math.max(g.mouseY(), this.getY() + HIGH + 14));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int i = this.at(event.x(), event.y());
        if (i < 0) return false;
        Way way = ways().get(i);
        if (!way.id.equals(this.now) && way.there.getAsBoolean()) go(way);
        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
