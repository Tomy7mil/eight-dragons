package dragonrealms.crime.client;

import com.iafenvoy.iceandfire.registry.IafKeyMappings;
import com.mojang.blaze3d.platform.InputConstants;
import dragonheroes.Race;
import dragonheroes.client.Marks;
import dragonheroes.client.Ui;
import dragonrealms.DragonRealms;
import dragonrealms.build.Access;
import dragonrealms.crime.Errand;
import dragonrealms.crime.Payloads.Status;
import dragonrealms.crime.Payloads;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Kind;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/** Where one is, who sees it, and how long there is to do something about it. */
@EventBusSubscriber(modid = DragonRealms.ID, value = Dist.CLIENT)
public final class LawHud {
    private static final int BANNER = 90, RED = 0xFFFF6048, AMBER = 0xFFFFC860, CALM = 0xFFA8E8C8;
    private static final Identifier SHUT = texture("eye_shut"), OPEN = texture("eye_open"), ALERT = texture("eye_alert"), CRY = texture("cry"), PURSE = texture("purse"), BLOW = texture("blow"), BLOW_KILL = texture("blow_kill");
    static final KeyMapping MAP = new KeyMapping("key." + DragonRealms.ID + ".map", InputConstants.Type.KEYBOARD, InputConstants.KEY_M, IafKeyMappings.CATEGORY);
    @Nullable
    private static Errand news;
    private static int newsLeft;
    private static Status status = Status.NOWHERE;
    private static String last = "";
    /** what a silent blow would take now, and how much of its sign shows */
    private static int blow;
    private static boolean blows;
    private static float shown;
    /** those who run with a purse, by entity: until which tick they are pointed out */
    private static final java.util.Map<Integer, Integer> MARKED = new java.util.HashMap<>();
    private static int left, wanted, banner, quiet, awaits, looks;
    private static final com.iafenvoy.iceandfire.client.Calm.Slide CORNER = new com.iafenvoy.iceandfire.client.Calm.Slide();

    private LawHud() {
    }

    /** where one is, or nothing */
    static String place() {
        return status.name();
    }

    static Identifier texture(String name) {
        return DragonRealms.id("textures/gui/law/" + name + ".png");
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("law." + DragonRealms.ID + "." + key, with);
    }

    /** "in 3 days" */
    static MutableComponent days(int days) {
        return text(days == 1 ? "day" : "days", days);
    }

    /** An event of the start of the game that is fired on the client only. */
    @SubscribeEvent
    public static void start(RegisterKeyMappingsEvent event) {
        event.register(MAP);
        dragonheroes.client.Hub.map(MAP, () -> {
            if (status.name().isEmpty()) Minecraft.getInstance().gui.setScreen(new dragonrealms.map.client.MapScreen());
            else ClientPacketDistributor.sendToServer(new Payloads.Read(0));
        });
        Payloads.onStatus = LawHud::hear;
        Payloads.onPlan = plan -> {
            if (Minecraft.getInstance().gui.screen() instanceof PlanScreen open) open.hear(plan);
            else if (Minecraft.getInstance().gui.screen() == null || dragonheroes.client.Hub.is(Minecraft.getInstance().gui.screen()))
                Minecraft.getInstance().gui.setScreen(new PlanScreen(plan));
        };
        Payloads.onProgress = progress -> {
            news = progress.errand();
            newsLeft = 120;
        };
        Payloads.onMark = mark -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) MARKED.put(mark.who(), mc.player.tickCount + mark.ticks());
        };
        Payloads.onChance = now -> {
            if (now.percent() > 0) blow = now.percent();
            blows = now.percent() > 0;
        };
        Payloads.onHalt = halt -> {
            if (!halt.name().isEmpty()) Minecraft.getInstance().gui.setScreen(new HaltScreen(halt));
            else if (Minecraft.getInstance().gui.screen() instanceof HaltScreen open) open.over();
        };
    }

    private static void hear(Status now) {
        if (!now.name().isEmpty() && !now.name().equals(last) && (quiet == 0 || last.isEmpty())) awaits = 400;
        // what has changed is worth a look: the place, or a house where one may not be
        if (!now.name().equals(status.name()) || !now.building().equals(status.building()) && now.access() != Access.PUBLIC.ordinal() || (now.pass() > 0) != (status.pass() > 0) || (now.leave() > 0) != (status.leave() > 0)) looks = 110;
        if (!now.name().isEmpty()) last = now.name();
        status = now;
        left = now.left();
        wanted = now.wanted();
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        status = Status.NOWHERE;
        last = "";
        left = wanted = banner = quiet = awaits = looks = 0;
        blows = false;
        MARKED.clear();
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().isPaused()) return;
        if (newsLeft > 0) newsLeft--;
        while (MAP.consumeClick()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.gui.screen() != null) continue;
            // with the shift key: a mark where one stands
            if (mc.hasShiftDown()) mc.gui.setScreen(new dragonrealms.map.client.MapScreen().markHere());
            else if (status.name().isEmpty()) mc.gui.setScreen(new dragonrealms.map.client.MapScreen());
            else ClientPacketDistributor.sendToServer(new Payloads.Read(0));
        }
        if (left > 0) left--;
        if (wanted > 0) wanted--;
        if (banner > 0) banner--;
        if (looks > 0 && dragonheroes.client.Quiet.here()) looks--;
        // the name of the place waits its turn
        if (awaits > 0 && !status.name().isEmpty() && (dragonheroes.client.Quiet.pause() || --awaits == 0 && dragonheroes.client.Quiet.here())) {
            awaits = 0;
            banner = BANNER;
            dragonheroes.client.Quiet.hold(BANNER + 30);
        }
        // coming back after a while is worth another look at the name
        if (!status.name().isEmpty()) quiet = 1200;
        else if (quiet > 0 && --quiet == 0) last = "";
    }

    @SubscribeEvent
    public static void registerLayers(RegisterHudLayersEvent event) {
        event.registerAbove(VanillaHudLayers.HOTBAR, DragonRealms.id("law"), LawHud::render);
    }

    private static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gui.hud.isHidden()) return;
        if (newsLeft > 0 && news != null) news(g, newsLeft);
        blow(g);
        if (!mc.player.isSpectator()) Wayfinder.render(g);
        if (status.name().isEmpty() && banner == 0) return;
        if (banner > 0) banner(g, banner - mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        if (status.name().isEmpty() || mc.player.isSpectator()) return;
        boolean known = !status.witnesses().isEmpty(), hunted = wanted > 0, night = status.stranger();
        int x = 6, y = place(g);
        boolean shut = !status.building().isEmpty() && status.access() == Access.FORBIDDEN.ordinal();
        float there = CORNER.to(dragonheroes.client.Quiet.here() && (looks > 0 || known || hunted || night || shut || status.bounty() > 0 || mc.player.isCrouching()));
        if (there <= 0.01F) return;
        g.pose().pushMatrix();
        g.pose().translate((there - 1) * 150, 0);
        Identifier eye = known || hunted ? ALERT : status.eyes() > 0 ? OPEN : SHUT;
        boolean flash = (known || hunted) && mc.player.tickCount % 16 < 6;
        Ui.picture(g, eye, x, y, 22, 22, flash ? 0xFFFFFFFF : known || hunted ? 0xFFF0D0C8 : status.eyes() > 0 && (night || mc.player.isCrouching()) ? AMBER : 0xD0FFFFFF);
        Ui.small(g, Component.literal(status.name()), x + 26, y + 4, Ui.GOLD);
        MutableComponent line = hunted ? text("hud.wanted", status.bounty()) : known ? text("hud.known") : status.bounty() > 0 ? text("hud.bounty", status.bounty()) : night ? text(status.eyes() > 0 ? "hud.stranger_seen" : "hud.stranger")
                : mc.player.isCrouching() ? status.eyes() > 0 ? text("hud.seen", status.eyes()) : text("hud.unseen") : status.pass() > 0 ? text("hud.pass", status.pass()) : status.leave() > 0 ? text("hud.leave", status.leave()) : text("regard." + mood(status.regard()));
        int color = hunted || known ? RED : status.bounty() > 0 || night ? AMBER : mc.player.isCrouching() ? status.eyes() > 0 ? AMBER : CALM : Ui.DIM;
        Ui.small(g, line, x + 26, y + 13, color);
        int below = y + 22;
        if (status.days() > 0 && !hunted && !known) {
            Ui.small(g, text("hud.pardon", days(status.days())), x + 26, below, 0xFFC8B890);
            below += 9;
        }
        if (!status.building().isEmpty()) {
            boolean never = status.access() == Access.FORBIDDEN.ordinal();
            Ui.small(g, text("zone." + Access.values()[status.access() % Access.values().length].id(), PlanScreen.building(status.building())), x + 26, below, never ? RED : status.access() == Access.PRIVATE.ordinal() ? AMBER : CALM);
            below += 9;
        }
        g.pose().popMatrix();
        if (known) {
            int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2 + 40;
            Ui.smallCentered(g, text(status.witnesses().size() == 1 ? "hud.silence" : "hud.silence_many", status.witnesses().size(), Mth.ceil(left / 20F)), cx, cy, 0xFFFFD0C0);
            Ui.bar(g, cx - 45, cy + 9, 90, 5, left / (float) Math.max(1, status.given()), RED);
        }
    }

    /** A small dagger beside the crosshair: red if the blow kills, or else with what it takes. */
    private static void blow(GuiGraphicsExtractor g) {
        shown = Math.clamp(shown + (blows ? 0.2F : -0.25F), 0, 1);
        if (shown <= 0.05F) return;
        int alpha = Math.round(shown * 255), x = g.guiWidth() / 2, y = g.guiHeight() / 2, size = 14;
        boolean kills = blow >= 100;
        Ui.picture(g, kills ? BLOW_KILL : BLOW, x + 8, y - 15, size, size, alpha << 24 | 0xFFFFFF);
        if (!kills) Ui.small(g, Component.literal("−" + blow + " %"), x + 23, y - 10, alpha << 24 | (blow >= 40 ? 0xFFC860 : 0xD8D8E0));
    }

    private static void news(GuiGraphicsExtractor g, int left) {
        int alpha = Math.min(255, left * 12), x = g.guiWidth() / 2, y = Wayfinder.leads() ? 36 : 22;
        if (alpha < 8) return;
        Ui.smallCentered(g, Component.empty().append(news.text()).append("  " + news.done() + "/" + news.need()), x, y, alpha << 24 | (news.over() ? 0x8AD87A : 0xFFE08A));
        if (news.over()) Ui.smallCentered(g, text("errand.over", news.name()), x, y + 9, alpha << 24 | 0xE9E0CE);
    }

    static String mood(int regard) {
        return regard <= -60 ? "enemy" : regard <= -20 ? "bad" : regard < 20 ? "stranger" : regard < 50 ? "known" : regard < 80 ? "friend" : "hero";
    }

    /** At the left in the middle, or below the companions if there are many. */
    private static int place(GuiGraphicsExtractor g) {
        return Math.max(g.guiHeight() / 2 - 11, dragonrealms.bond.client.BondClient.bottom() + 4);
    }

    private static void banner(GuiGraphicsExtractor g, float left) {
        float show = Math.clamp(Math.min((BANNER - left) / 12, left / 20), 0F, 1F);
        int alpha = Math.round(255 * show);
        if (alpha < 8) return;
        int x = g.guiWidth() / 2, y = 44;
        Ui.title(g, Ui.serif(Component.literal(last)), x, y, 1.9F, alpha << 24 | Ui.GOLD & 0xFFFFFF);
        Faith faith = Faith.values()[status.faith() % Faith.values().length];
        Component what = text("banner", text("kind." + Kind.values()[status.kind() % Kind.values().length].id()), Race.values()[status.race() % Race.values().length].title(), faith.title());
        Ui.smallCentered(g, what, x, y + 24, alpha << 24 | 0xE9E0CE);
    }

    /** Those that have to be silenced, also behind walls. */
    @SubscribeEvent
    public static void onGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || status.witnesses().isEmpty() && MARKED.isEmpty()) return;
        var camera = event.getLevelRenderState().cameraRenderState;
        float partial = mc.isPaused() ? 1 : mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), time = mc.player.tickCount + partial;
        MARKED.values().removeIf(until -> until < mc.player.tickCount);
        for (int id : MARKED.keySet()) {
            Entity e = mc.level.getEntity(id);
            if (e == null || !e.isAlive()) continue;
            Vec3 at = e.getPosition(partial).add(0, e.getBbHeight() + 0.7 + Math.abs(Mth.sin(time * 0.2F)) * 0.1, 0).subtract(camera.pos);
            Marks.sprite(event.getPoseStack(), event.getSubmitNodeCollector(), camera.orientation, PURSE, at, 0.3F * Math.max(1, (float) at.length() / 12), 0xFFFFFFFF);
        }
        for (int id : status.witnesses()) {
            Entity e = mc.level.getEntity(id);
            if (e == null || !e.isAlive()) continue;
            Vec3 at = e.getPosition(partial).add(0, e.getBbHeight() + 0.75 + Math.abs(Mth.sin(time * 0.25F)) * 0.12, 0).subtract(camera.pos);
            Marks.sprite(event.getPoseStack(), event.getSubmitNodeCollector(), camera.orientation, CRY, at, 0.34F * Math.max(1, (float) at.length() / 12), 0xFFFFFFFF);
        }
    }
}
