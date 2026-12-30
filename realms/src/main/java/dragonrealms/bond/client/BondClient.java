package dragonrealms.bond.client;

import com.iafenvoy.iceandfire.registry.IafKeyMappings;
import com.mojang.blaze3d.platform.InputConstants;
import dragonheroes.client.ClientHeroes;
import dragonheroes.client.Marks;
import dragonheroes.client.Ui;
import dragonrealms.DragonRealms;
import dragonrealms.bond.BondContent;
import dragonrealms.bond.BondNet;
import dragonrealms.bond.Child;
import dragonrealms.people.Guise;
import dragonrealms.people.client.PeopleClient;
import dragonrealms.people.client.Portraits;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

import java.util.List;

/** The band on the screen: a frame for each one, the key of orders, and a sign over whoever needs help. */
@EventBusSubscriber(modid = DragonRealms.ID, value = Dist.CLIENT)
public final class BondClient {
    static final KeyMapping ORDERS = new KeyMapping("key." + DragonRealms.ID + ".orders", InputConstants.Type.KEYBOARD, InputConstants.KEY_Y, IafKeyMappings.CATEGORY);
    private static final Identifier CRY = DragonRealms.id("textures/gui/law/cry.png");
    static final int[] STATES = {0xFF9A9082, 0xFFC8B890, 0xFF9AC8F0, 0xFFFF8A60, 0xFFA8D890, 0xFF9A9082, 0xFFFF5040, 0xFFC87A6A, 0xFFB8C8D8};
    private static List<BondNet.Mate> mates = List.of();

    private BondClient() {
    }

    @Mod(value = DragonRealms.ID, dist = Dist.CLIENT)
    public static final class Setup {
        public Setup(IEventBus bus) {
            var renderers = DependentDeferredRegister.createEntityRenderers(DragonRealms.ID);
            renderers.registerRenderer(BondContent.COMPANION, PeopleClient::people);
            renderers.registerRenderer(BondContent.CHILD, PeopleClient::people);
            renderers.register(bus);
            var screens = DependentDeferredRegister.createMenuScreens(DragonRealms.ID);
            screens.registerScreen(BondContent.PACK, PackScreen::new);
            screens.register(bus);
            BondNet.onFrames = frames -> {
                mates = frames.mates();
                java.util.Map<Integer, dragonrealms.people.Busy> all = new java.util.HashMap<>();
                if (dragonrealms.roam.client.View.TAGS.get()) for (BondNet.Mate m : mates) if (m.entity() >= 0) all.put(m.entity(), dragonrealms.people.Busy.of(m.busy()));
                dragonrealms.people.client.Tags.set(2, all, false);
            };
            BondNet.onHeard = BondClient::heard;
            BondNet.onPing = ping -> {
                var sorts = dragonrealms.roam.RoamNet.Sort.values();
                if (ping.sort() < 0 || ping.sort() >= sorts.length) return;
                dragonrealms.roam.client.Signs.flash(sorts[ping.sort()], ping.entity(), ping.at(), Math.clamp(ping.ticks(), 10, 900));
                dragonheroes.client.Ui.click(sorts[ping.sort()] == dragonrealms.roam.RoamNet.Sort.DANGER ? 0.7F : 1.6F);
            };
            BondNet.onScene = scene -> show(() -> new SceneScreen(scene));
            BondNet.onAsk = ask -> show(() -> new AskScreen(ask));
            BondNet.onNaming = naming -> {
                if (dragonrealms.people.client.PeopleClient.talks()) Minecraft.getInstance().gui.setScreen(null);
                show(() -> new NamingScreen(naming));
            };
            BondNet.onHope = hope -> heir = hope.name();
            BondPage.start();
            PackScreen.start();
            ExpeditionScreen.start();
            FamilyPage.start();
        }
    }

    /** An order has been understood: a sign over each of them, and one where it is to be done. */
    private static void heard(BondNet.Heard heard) {
        dragonrealms.bond.Orders what = heard.order() < 0 || heard.order() >= dragonrealms.bond.Orders.values().length ? dragonrealms.bond.Orders.CALL : dragonrealms.bond.Orders.values()[heard.order()];
        var sort = switch (what) {
            case WOOD -> dragonrealms.roam.RoamNet.Sort.WOOD;
            case ORE, STONE, TUNNEL, MINE -> dragonrealms.roam.RoamNet.Sort.ORE;
            case CROPS -> dragonrealms.roam.RoamNet.Sort.HERB;
            case COOK -> dragonrealms.roam.RoamNet.Sort.FIRE;
            case GUARD -> dragonrealms.roam.RoamNet.Sort.GUARD;
            case ATTACK -> dragonrealms.roam.RoamNet.Sort.ENEMY;
            default -> null;
        };
        // over each of them: what it is that they have understood
        var over = switch (what) {
            case WAIT -> dragonrealms.roam.RoamNet.Sort.WAIT;
            case FOLLOW, CALL -> dragonrealms.roam.RoamNet.Sort.FOLLOW;
            case HOUSE, HOME -> dragonrealms.roam.RoamNet.Sort.BED;
            default -> sort == null || what == dragonrealms.bond.Orders.ATTACK ? dragonrealms.roam.RoamNet.Sort.HEARD : sort;
        };
        for (int who : heard.who()) dragonrealms.roam.client.Signs.flash(over, who, net.minecraft.core.BlockPos.ZERO);
        if (what == dragonrealms.bond.Orders.GUARD && heard.much() > 0) ZoneRing.show(heard.at(), heard.much(), 120);
        if (sort != null) dragonrealms.roam.client.Signs.flash(sort, what == dragonrealms.bond.Orders.ATTACK ? heard.entity() : -1, heard.at());
        Minecraft mc = Minecraft.getInstance();
        MutableComponent names = Component.empty();
        List<BondNet.Mate> all = mates.stream().filter(m -> heard.who().contains(m.entity())).toList();
        for (int i = 0; i < all.size(); i++) names.append(i == 0 ? "" : i == all.size() - 1 ? " " + text("and").getString() + " " : ", ").append(all.get(i).name());
        if (!all.isEmpty() && what != dragonrealms.bond.Orders.CALL) mc.gui.hud.setOverlayMessage(names.append(": ").append(what.title()).withColor(0xA8E8A0), false);
        dragonheroes.client.Ui.click(1.35F);
    }

    /** who can go on for a player that has died in a hardcore world */
    private static String heir = "";

    @SubscribeEvent
    static void onScreen(net.neoforged.neoforge.client.event.ScreenEvent.Render.Post event) {
        if (heir.isEmpty() || !(event.getScreen() instanceof net.minecraft.client.gui.screens.DeathScreen screen)) return;
        event.getGuiGraphics().centeredText(Minecraft.getInstance().font, text("heir.hint", heir), screen.width / 2, screen.height / 4 + 57, 0xFFF8D8A8);
    }

    /** Scenes and questions wait for each other, and for whatever else is open. */
    private static final java.util.ArrayDeque<java.util.function.Supplier<net.minecraft.client.gui.screens.Screen>> WAITING = new java.util.ArrayDeque<>();

    private static void show(java.util.function.Supplier<net.minecraft.client.gui.screens.Screen> screen) {
        WAITING.add(screen);
        next();
    }

    static void next() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() == null && mc.player != null && !WAITING.isEmpty()) mc.gui.setScreen(WAITING.poll().get());
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("bond.dragon_realms." + key, with);
    }

    /** Whether the finger is on the key of orders. */
    public static boolean held() {
        var key = ORDERS.getKey();
        return key.getType() != InputConstants.Type.KEYBOARD || InputConstants.isKeyDown(key.getValue());
    }

    /** Nobody of one's own goes along. */
    public static boolean alone() {
        return mates.isEmpty();
    }

    public static boolean isKey(net.minecraft.client.input.KeyEvent event) {
        return ORDERS.matches(event);
    }

    public static Component key() {
        return ORDERS.getTranslatedKeyMessage();
    }

    public static void wheel() {
        Minecraft.getInstance().gui.setScreen(new OrderWheel());
    }

    /** Those who are here and can be asked for something. */
    static List<BondNet.Mate> mates() {
        return mates.stream().filter(m -> m.state() != BondNet.AWAY).toList();
    }

    /** All of them, those on an expedition too. */
    static List<BondNet.Mate> everybody() {
        return mates;
    }

    @SubscribeEvent
    static void keys(RegisterKeyMappingsEvent event) {
        event.register(ORDERS);
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        mates = List.of();
        WAITING.clear();
        FamilyPage.clear();
        PackScreen.clear();
        DOLLS.clear();
        heir = "";
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        next();
        while (ORDERS.consumeClick()) {
            if (mc.gui.screen() != null || mc.player == null || mc.player.isSpectator()) continue;
            // another player waits for an answer
            if (dragonrealms.friends.client.FriendClient.answers()) continue;
            // whoever goes along with a party speaks to them with the same key
            if (dragonrealms.roam.client.RoamClient.opens(mates.isEmpty())) continue;
            if (mates.isEmpty()) mc.gui.hud.setOverlayMessage(text("nobody"), false);
            // nobody is here to listen: then what is left to say is "come back"
            else if (mates().isEmpty()) ExpeditionScreen.open(0);
            else mc.gui.setScreen(new OrderWheel());
        }
    }

    // ---- frames

    @SubscribeEvent
    static void layers(RegisterHudLayersEvent event) {
        event.registerAbove(VanillaHudLayers.HOTBAR, DragonRealms.id("bonds"), BondClient::render);
    }

    private static String arrow(Minecraft mc, double x, double z) {
        double angle = Math.toDegrees(Math.atan2(z - mc.player.getZ(), x - mc.player.getX())) - 90 - mc.player.getYRot();
        return new String[]{"⬆", "⬈", "➡", "⬊", "⬇", "⬋", "⬅", "⬉"}[Math.floorMod((int) Math.round(angle / 45), 8)];
    }

    static void face(GuiGraphicsExtractor g, BondNet.Mate mate, int x, int y, int size) {
        Minecraft mc = Minecraft.getInstance();
        Entity body = mate.entity() < 0 ? null : mc.level.getEntity(mate.entity());
        if (body instanceof LivingEntity who && who.isAlive()) Portraits.head(g, who, x, y, size);
        else if (doll(mate.soul(), mate.guise()) instanceof LivingEntity doll) Portraits.head(g, doll, x, y, size);
        else Ui.picture(g, Ui.texture("race/" + Guise.unpack(mate.guise(), mate.soul()).race().id()), x + 1, y + 1, size - 2, size - 2, mate.state() >= BondNet.APART ? 0xFF807468 : 0xFFFFFFFF);
    }

    /** a face for those who are somewhere else: nobody else sees these, and they do nothing */
    private static final java.util.Map<Long, dragonrealms.bond.Companion> DOLLS = new java.util.HashMap<>();

    static dragonrealms.bond.@org.jspecify.annotations.Nullable Companion doll(long soul, int guise) {
        var level = Minecraft.getInstance().level;
        dragonrealms.bond.Companion doll = DOLLS.get(soul);
        if (doll != null && doll.level() == level) return doll;
        doll = new dragonrealms.bond.Companion(BondContent.COMPANION.get(), level);
        // a number that nothing in the world has
        doll.setId(-9000 - DOLLS.size());
        doll.become(Guise.unpack(guise, soul));
        DOLLS.put(soul, doll);
        return doll;
    }

    private static int bottom;

    /** Where the last of them ends: what is at the left as well begins below. */
    public static int bottom() {
        return bottom;
    }

    /** All of them, always with their level and a thin line for how they are. What they are at only if it is not just walking along. */
    private static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        int x = 6, y = bottom = ClientHeroes.partyBottom();
        if (mc.player == null || mc.gui.hud.isHidden() || mates.isEmpty()) return;
        for (BondNet.Mate m : mates) {
            if (m.state() == BondNet.AWAY) {
                away(g, m, x, y);
                y += 22;
                continue;
            }
            boolean bad = m.state() == BondNet.FALLEN;
            g.fill(x, y, x + 13, y + 13, bad && mc.player.tickCount % 16 < 8 ? 0xC0A02818 : 0x78100C0C);
            face(g, m, x + 1, y + 1, 11);
            int end = (int) Ui.who(g, Component.literal(m.name()), m.level(), x + 17, y + 1, m.state() >= BondNet.APART ? 0xFF9A9082 : 0xFFF4ECD8);
            Entity body = m.entity() < 0 ? null : mc.level.getEntity(m.entity());
            float health = body instanceof LivingEntity l ? l.getHealth() : m.health(), most = body instanceof LivingEntity l ? l.getMaxHealth() : m.most();
            // far away, and not seen since the world was opened: nobody knows
            if (most > 0 && m.state() != BondNet.HURT) {
                float share = Math.clamp(health / most, 0, 1);
                g.fill(x + 15, y + 10, x + 65, y + 12, 0x90100C0C);
                if (share > 0) g.fill(x + 15, y + 10, x + 15 + Math.max(1, Math.round(50 * share)), y + 12, bad || share < 0.3F ? 0xFFE0402C : share < 0.6F ? 0xFFE0A040 : 0xFF6CB85A);
            }
            dragonrealms.people.Busy busy = dragonrealms.people.Busy.of(m.busy());
            boolean says = m.state() != BondNet.HURT && m.state() != BondNet.FALLEN && m.state() != BondNet.APART && !busy.idle();
            MutableComponent state = m.state() == BondNet.HURT ? text("state." + m.state(), m.left() / 60, String.format(java.util.Locale.ROOT, "%02d", m.left() % 60)) : m.state() == BondNet.FALLEN ? text("state." + m.state(), m.left()) : says ? busy.title() : text("state." + m.state());
            if (says && m.got() > 0) state.append(" · " + m.got());
            // what they do this very moment, by its name, for a second or two: beside the row, so that nothing below it jumps
            Component flash = Skilled.now(m.entity());
            if (flash != null) Ui.small(g, flash, end + 5, y + 2, 0xFFFFD88A);
            double dx = m.x() - mc.player.getX(), dz = m.z() - mc.player.getZ(), far = Math.hypot(dx, dz);
            if (m.state() != BondNet.HURT) {
                if (!m.here()) state = text("elsewhere");
                else if (far > 14) state = Component.literal(arrow(mc, m.x(), m.z()) + " " + Math.round(far) + " m  ").append(state);
            }
            if (m.state() == BondNet.FOLLOWS && far <= 14 && !says && m.here()) y += 16;
            else {
                Ui.small(g, state, x + 17, y + (m.state() == BondNet.HURT ? 10 : 14), STATES[m.state()]);
                y += m.state() == BondNet.HURT ? 18 : 22;
            }
        }
        bottom = y;
    }

    /** On an expedition: for what, and how long still. No life, as nobody knows how they are. */
    private static void away(GuiGraphicsExtractor g, BondNet.Mate m, int x, int y) {
        g.fill(x, y, x + 13, y + 13, 0x78100C0C);
        face(g, m, x + 1, y + 1, 11);
        Ui.who(g, Component.literal(m.name()), m.level(), x + 17, y + 1, 0xFFB8AE9C);
        int at = x + 17;
        dragonrealms.bond.Harvest.Good good = dragonrealms.bond.Harvest.of(m.what());
        if (good != null) {
            g.pose().pushMatrix();
            g.pose().translate(at - 1, y + 10);
            g.pose().scale(0.55F, 0.55F);
            g.fakeItem(new net.minecraft.world.item.ItemStack(good.item()), 0, 0);
            g.pose().popMatrix();
            at += 10;
        }
        Ui.small(g, m.left() > 0 ? text("state.away", clock(m.left())) : text("state.away.back"), at, y + 12, STATES[BondNet.AWAY]);
    }

    /** 7:32 */
    static String clock(int seconds) {
        return seconds / 60 + ":" + String.format(java.util.Locale.ROOT, "%02d", seconds % 60);
    }

    /** Over those on the floor, also behind walls. */
    @SubscribeEvent
    static void onGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        for (BondNet.Mate m : mates) {
            if (m.state() != BondNet.FALLEN || m.entity() < 0) continue;
            Entity e = mc.level.getEntity(m.entity());
            if (e == null) continue;
            var camera = event.getLevelRenderState().cameraRenderState;
            float partial = mc.isPaused() ? 1 : mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), time = mc.player.tickCount + partial;
            Vec3 at = e.getPosition(partial).add(0, 1.7 + Math.abs(Mth.sin(time * 0.2F)) * 0.15, 0).subtract(camera.pos);
            Marks.sprite(event.getPoseStack(), event.getSubmitNodeCollector(), camera.orientation, CRY, at, 0.36F * Math.max(1, (float) at.length() / 12), 0xFFFFFFFF);
        }
    }
}
