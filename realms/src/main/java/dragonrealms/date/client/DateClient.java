package dragonrealms.date.client;

import dragonheroes.client.Ui;
import dragonrealms.DragonRealms;
import dragonrealms.crime.client.Paths;
import dragonrealms.date.DateNet;
import dragonrealms.date.Tune;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.client.event.RenderHudLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import org.jspecify.annotations.Nullable;

import java.util.Set;

/** The side of an evening that one sees: the panel with what has been agreed to, hearts, and the screens of a table, a gesture and a dance. */
@EventBusSubscriber(modid = DragonRealms.ID, value = Dist.CLIENT)
public final class DateClient {
    static final int PINK = 0xFFF0A8B8, ROSE = 0xFFE86A8A, RED = 0xFFE05A5A;
    private static final boolean MOTION = ModList.get().isLoaded("dragon_motion");
    private static DateNet.Panel panel = DateNet.Panel.NOTHING;
    private static DateNet.@Nullable Hearts hearts;
    /** where the light in the world has led to for this evening already */
    @Nullable
    private static BlockPos led;
    private static int fresh;

    private DateClient() {
    }

    @Mod(value = DragonRealms.ID, dist = Dist.CLIENT)
    public static final class Setup {
        public Setup(IEventBus bus) {
            DateNet.onPanel = p -> {
                if (!p.title().equals(panel.title()) || p.tone() != panel.tone()) fresh = 0;
                panel = p;
            };
            DateNet.onHearts = h -> hearts = h;
            DateNet.onBegin = b -> open(new DateScreen(b));
            DateNet.onLine = l -> {
                if (Minecraft.getInstance().gui.screen() instanceof DateScreen s) s.take(l);
                else if (waits instanceof DateScreen s) s.take(l);
            };
            DateNet.onMoment = m -> open(new MomentScreen(m));
            DateNet.onSteps = s -> open(new DanceScreen(s));
            DateNet.onOver = () -> {
                waits = null;
                if (Minecraft.getInstance().gui.screen() instanceof Evening e) e.over();
                Cine.off();
            };
            if (!MOTION) return;
            DateNet.onPosed = Postures::take;
            Postures.start();
            bus.addListener(RegisterRenderStateModifiersEvent.class, Postures::modifiers);
        }
    }

    /** One of the screens that are only there while something goes on. */
    interface Evening {
        void over();

        /** Whether that one is one of those whom one wants to see. */
        boolean plays(int entity);
    }

    /** What comes as soon as what is open is shut, such as a letter or the chat. */
    @Nullable
    private static Screen waits;

    private static void open(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() == null || mc.gui.screen() instanceof Evening) mc.gui.setScreen(screen);
        else waits = screen;
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("date.dragon_realms." + key, with);
    }

    /** The head turns to somebody, softly. */
    static void look(@Nullable Entity to, float share) {
        Minecraft mc = Minecraft.getInstance();
        if (to == null || mc.player == null) return;
        look(to.getEyePosition(), share);
    }

    static void look(Vec3 at, float share) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 way = at.subtract(mc.player.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z)), pitch = (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
        mc.player.setYRot(mc.player.getYRot() + Mth.wrapDegrees(yaw - mc.player.getYRot()) * share);
        mc.player.setXRot(mc.player.getXRot() + (pitch - mc.player.getXRot()) * share);
    }

    static void note(int tune, int beat) {
        Minecraft mc = Minecraft.getInstance();
        Tune.beat(tune, beat, false, (sound, volume, pitch) -> mc.level.playLocalSound(mc.player.getX(), mc.player.getY() + 1, mc.player.getZ(), sound.value(), SoundSource.RECORDS, volume, pitch, false));
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        if (MOTION) Postures.tick();
        if (waits != null && mc.gui.screen() == null) {
            Screen s = waits;
            waits = null;
            mc.gui.setScreen(s);
        }
        if (Cine.on() && !(mc.gui.screen() instanceof Evening)) Cine.off();
        fresh++;
        // the arrow and the light in the world, once for every evening: whoever puts them out does not want them
        if (panel.tone() > 0 && panel.here() && !panel.title().getString().isEmpty() && !panel.at().equals(led) && !panel.at().closerToCenterThan(mc.player.position(), 7)) {
            led = panel.at();
            double x = led.getX() + 0.5, z = led.getZ() + 0.5;
            if (!Paths.leads(x, z)) Paths.lead(x, led.getY() + 1, z, panel.title());
        }
        if (led != null && (panel.title().getString().isEmpty() || !panel.at().equals(led))) {
            double x = led.getX() + 0.5, z = led.getZ() + 0.5;
            if (Paths.leads(x, z)) Paths.lead(x, led.getY(), z, Component.empty());
            led = null;
        }
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        panel = DateNet.Panel.NOTHING;
        hearts = null;
        led = null;
        waits = null;
        Cine.off();
        if (MOTION) Postures.clear();
    }

    // ---- what is not drawn meanwhile

    private static final Set<Identifier> STAYS = Set.of(VanillaHudLayers.SUBTITLE_OVERLAY);

    @SubscribeEvent
    static void onLayer(RenderHudLayerEvent.Pre event) {
        if (Minecraft.getInstance().gui.screen() instanceof Evening && !STAYS.contains(event.getName())) event.setCanceled(true);
    }

    @SubscribeEvent
    static void onHand(RenderHandEvent event) {
        if (watches()) event.setCanceled(true);
    }

    /** Whether somebody only stands between the eye and those whom one wants to see. */
    public static boolean between(Entity who, double far) {
        return far < (Minecraft.getInstance().gui.screen() instanceof Evening s && !s.plays(who.getId()) ? 3.6 : 0.4);
    }

    /** Something goes on that is more important than one's own hands and the names over the heads. */
    public static boolean watches() {
        return Cine.on() || Minecraft.getInstance().gui.screen() instanceof Evening;
    }

    // ---- hearts

    /** Five hearts, filled as far as it goes. @param value 0 to 100 */
    public static void hearts(GuiGraphicsExtractor g, int x, int y, int value, int color) {
        for (int i = 0; i < 5; i++) Ui.small(g, Component.literal("♥"), x + i * 6, y, 0xFF3A2C28);
        int wide = Math.round(Math.clamp(value, 0, 100) / 100F * 30);
        if (wide <= 0) return;
        g.enableScissor(x, y - 1, x + wide, y + 8);
        for (int i = 0; i < 5; i++) Ui.small(g, Component.literal("♥"), x + i * 6, y, color);
        g.disableScissor();
    }

    /** In the window of a talk: friendship and, if it is spoken of, love; and over the window what is missing for the next step. */
    public static void window(GuiGraphicsExtractor g, int who, int left, int top, int wide) {
        DateNet.Hearts h = hearts;
        if (h == null || h.who() != who) return;
        int x = left + wide - 40;
        hearts(g, x, top + 9, h.friend(), RED);
        if (h.love() < 0) return;
        hearts(g, x, top + 17, h.love(), ROSE);
        Minecraft mc = Minecraft.getInstance();
        Component line = Component.empty().append(h.stage().copy().withColor(0xF0A8B8)).append("  ·  ").append(h.next());
        int room = Math.round(mc.font.width(line) * Ui.SMALL) + 12, x0 = Math.max(left + 4, left + wide - room - 4);
        g.fillGradient(x0, top - 12, left + wide - 4, top - 1, 0xB0200C12, 0xB0180A0E);
        g.fill(x0, top - 12, x0 + 1, top - 1, ROSE);
        Ui.fittedLeft(g, line, x0 + 6, top - 9, left + wide - 10 - x0 - 6, Ui.PALE);
    }

    // ---- the small panel

    @SubscribeEvent
    static void layers(RegisterHudLayersEvent event) {
        event.registerAbove(VanillaHudLayers.HOTBAR, DragonRealms.id("dates"), DateClient::render);
    }

    private static String arrow(Minecraft mc, double x, double z) {
        double angle = Math.toDegrees(Math.atan2(z - mc.player.getZ(), x - mc.player.getX())) - 90 - mc.player.getYRot();
        return new String[]{"⬆", "⬈", "➡", "⬊", "⬇", "⬋", "⬅", "⬉"}[Math.floorMod((int) Math.round(angle / 45), 8)];
    }

    private static final int WIDE = 126;

    private static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gui.hud.isHidden() || panel.title().getString().isEmpty() || mc.gui.screen() instanceof Evening) return;
        // while there is time it says so for a moment and then keeps to one line
        boolean full = panel.tone() > 0 || fresh < 200;
        int x1 = g.guiWidth() - 5, x0 = x1 - WIDE, out = dragonrealms.roam.client.RoamClient.bottom(), y0 = Math.max(out + (out > 56 ? 3 : 0), dragonheroes.client.TaleHud.bottom() + 3), high = full ? 39 : 14;
        // a long letter of the story over it: only the first line, and nothing at all over the abilities
        if (y0 + high > g.guiHeight() - 62) high = 14;
        if (y0 + high > g.guiHeight() - 62) return;
        full = high > 14;
        float glow = panel.tone() == 2 ? 0.88F + 0.12F * Mth.sin(mc.player.tickCount * 0.15F) : 1;
        g.fillGradient(x0, y0, x1, y0 + high, 0x9E1A0C10, 0x6A1A0C10);
        g.fill(x0, y0, x0 + 1, y0 + high, panel.love() ? ROSE : 0xFFB08A48);
        Ui.small(g, Component.literal(panel.love() ? "♥" : "☕"), x0 + 6, y0 + 4, panel.love() ? ROSE : Ui.GOLD);
        double dx = panel.at().getX() + 0.5 - mc.player.getX(), dz = panel.at().getZ() + 0.5 - mc.player.getZ(), far = Math.hypot(dx, dz);
        Component where = !panel.here() || far < 5 ? Component.empty() : Component.literal(arrow(mc, panel.at().getX() + 0.5, panel.at().getZ() + 0.5) + " " + Math.round(far) + " m");
        int side = Math.round(mc.font.width(where) * Ui.SMALL);
        Ui.fittedLeft(g, panel.title(), x0 + 16, y0 + 4, WIDE - 24 - side, panel.love() ? PINK : Ui.GOLD);
        if (side > 0) Ui.smallRight(g, where, x1 - 5, y0 + 4, 0xFFFFE08A);
        if (!full) return;
        Ui.fittedLeft(g, panel.place(), x0 + 7, y0 + 16, WIDE - 14, Ui.PALE);
        Ui.fittedLeft(g, panel.what(), x0 + 7, y0 + 27, WIDE - 14, Ui.mix(0x000000, panel.tone() == 2 ? 0xFFD070 : 0xC8B890, glow) | 0xFF000000);
    }
}
