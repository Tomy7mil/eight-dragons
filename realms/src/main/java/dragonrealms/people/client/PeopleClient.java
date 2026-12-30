package dragonrealms.people.client;

import com.google.common.collect.MapMaker;
import dragonrealms.DragonRealms;
import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Guise;
import dragonrealms.people.People;
import dragonrealms.people.PeopleConfig;
import dragonrealms.people.Said;
import dragonrealms.people.Seen;
import dragonrealms.people.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/** Renderers, and what the client remembers of people: what they do since when, and what they are saying. */
@EventBusSubscriber(modid = DragonRealms.ID, value = Dist.CLIENT)
public final class PeopleClient {
    static final ModelLayerLocation WIDE = new ModelLayerLocation(DragonRealms.id("person"), "main"), SLIM = new ModelLayerLocation(DragonRealms.id("person_slim"), "main");

    /** What somebody does, and did before. */
    static final class Doing {
        Act now = Act.IDLE, before = Act.IDLE;
        int since = -100, until;
        @Nullable
        Component line;

        void change(Act to, int tick) {
            this.before = this.now;
            this.now = to;
            this.since = tick;
        }
    }

    /** Apart, so that it is only loaded with Dragon Motion. */
    private static final class Stab {
        static void link() {
            dragonmotion.client.Hearts.neighbour = mob -> mob instanceof Citizen c && !c.outlaw() && !c.isAggressive() || mob instanceof dragonrealms.bond.Child;
        }

        static void play(dragonrealms.crime.Payloads.Stabbed stab) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.level.getEntity(stab.by()) instanceof net.minecraft.world.entity.Avatar who) dragonmotion.client.Combat.silent(who);
        }
    }

    private static final Map<LivingEntity, Doing> DOING = new MapMaker().weakKeys().makeMap();

    private PeopleClient() {
    }

    /** What only a client registers. */
    @Mod(value = DragonRealms.ID, dist = Dist.CLIENT)
    public static final class Setup {
        public Setup(IEventBus bus) {
            var renderers = DependentDeferredRegister.createEntityRenderers(DragonRealms.ID);
            renderers.registerRenderer(People.CITIZEN, PersonRenderer<Citizen>::new);
            renderers.registerRenderer(People.BODY, BodyRenderer::new);
            renderers.register(bus);
            Window.Client.said = PeopleClient::said;
            Window.Client.window = PeopleClient::window;
            Window.Client.shop = PeopleClient::shop;
            if (net.neoforged.fml.ModList.get().isLoaded("dragon_motion")) {
                dragonrealms.crime.Payloads.onStab = Stab::play;
                Stab.link();
            }
            Window.Client.shut = shut -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.gui.screen() instanceof TalkScreen talk && talk.who.getId() == shut.who() || mc.gui.screen() instanceof ShopScreen shop && shop.who.getId() == shut.who()) mc.gui.setScreen(null);
            };
        }
    }

    /** Who draws an entity of another part that is {@link Seen}: people of its own kind, and children. */
    public static <T extends Mob & Seen> EntityRenderer<T, ?> people(EntityRendererProvider.Context context) {
        return new PersonRenderer<>(context);
    }

    static Doing doing(LivingEntity who) {
        return DOING.computeIfAbsent(who, _ -> {
            Doing doing = new Doing();
            if (who instanceof Seen seen) doing.now = doing.before = seen.act();
            return doing;
        });
    }

    @Nullable
    static Component line(LivingEntity who) {
        Doing doing = doing(who);
        if (doing.line != null && who.tickCount > doing.until) doing.line = null;
        return doing.line;
    }

    static float left(LivingEntity who, float partial) {
        return doing(who).until - who.tickCount - partial;
    }

    private static void said(Said said) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(said.who()) instanceof LivingEntity who)) return;
        Doing doing = doing(who);
        doing.line = said.line();
        doing.until = who.tickCount + 50 + Math.min(110, said.line().getString().length() * 2);
    }

    // ---- villagers

    private record Known(Object trade, Object land, Recipe recipe) {
    }

    private static final Map<Mob, Known> VILLAGERS = new MapMaker().weakKeys().makeMap();
    @Nullable
    private static PersonRenderer<Mob> villagers;

    /** Clothes by trade and land; the trader who wanders has his own. */
    static Recipe villager(Mob who) {
        Object trade = "trader", land = "";
        if (who instanceof Villager villager) {
            trade = villager.getVillagerData().profession();
            land = villager.getVillagerData().type();
        }
        Known known = VILLAGERS.get(who);
        if (known == null || known.trade != trade || known.land != land) {
            String t = trade instanceof Holder<?> h ? name(h) : "trader", l = land instanceof Holder<?> h ? name(h) : "plains";
            VILLAGERS.put(who, known = new Known(trade, land, Wardrobe.villager(t, l, who.getUUID().getLeastSignificantBits())));
        }
        return known.recipe;
    }

    private record Worn(Guise guise, Recipe recipe) {
    }

    private static final Map<LivingEntity, Worn> WORN = new MapMaker().weakKeys().makeMap();

    /** For who is no citizen, but one of the people all the same. */
    static Recipe recipe(LivingEntity who, Guise guise) {
        Worn worn = WORN.get(who);
        if (worn == null || !worn.guise.equals(guise)) WORN.put(who, worn = new Worn(guise, Wardrobe.of(guise)));
        return worn.recipe;
    }

    private static String name(Holder<?> holder) {
        return holder.unwrapKey().map(k -> k.identifier().getPath()).orElse("none");
    }

    /** Who draws this entity, if it is one of the villagers of the game and they are to look like people. */
    @Nullable
    public static EntityRenderer<?, ?> renderer(Entity entity) {
        return villagers != null && (entity instanceof Villager v && !v.isBaby() || entity instanceof WanderingTrader) && PeopleConfig.VILLAGERS.get() ? villagers : null;
    }

    @Nullable
    public static EntityRenderer<?, ?> renderer(EntityRenderState state) {
        return state instanceof PersonState person ? person.by : null;
    }

    @SubscribeEvent
    static void more(EntityRenderersEvent.AddLayers event) {
        villagers = new PersonRenderer<>(event.getContext());
    }

    private static void window(Window window) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(window.who()) instanceof LivingEntity who)) return;
        if (mc.gui.screen() instanceof TalkScreen talk && talk.who == who) talk.take(window);
        else if (mc.gui.screen() instanceof ShopScreen shop && shop.who == who && shop.talk() != null) shop.talk().take(window);
        else if (mc.gui.screen() instanceof dragonrealms.saga.client.SagaScreen sheet && sheet.back() instanceof TalkScreen talk && talk.who == who) talk.take(window);
        else if (busy(mc.gui.screen())) net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Window.Bye(window.who()));
        else mc.gui.setScreen(new TalkScreen(who, window));
    }

    /** Whether the player speaks with somebody. */
    public static boolean talks() {
        return Minecraft.getInstance().gui.screen() instanceof TalkScreen;
    }

    /** Whether the player is at something else, like the chat, a chest or a map, which nobody who comes over may shut. */
    private static boolean busy(net.minecraft.client.gui.screens.@org.jspecify.annotations.Nullable Screen screen) {
        if (screen == null) return false;
        String from = screen.getClass().getPackageName();
        return !from.startsWith("dragonrealms.people") && !from.startsWith("dragonrealms.bond") && !from.startsWith("dragonrealms.saga");
    }

    private static void shop(Window.Shop shop) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(shop.who()) instanceof Citizen who)) return;
        if (mc.gui.screen() instanceof ShopScreen screen && screen.who == who) screen.take(shop);
        else if (mc.gui.screen() instanceof TalkScreen talk && talk.who == who) mc.gui.setScreen(new ShopScreen(talk, who, shop));
        else if (mc.gui.screen() == null) mc.gui.setScreen(new ShopScreen(null, who, shop));
        else net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Window.Bye(shop.who()));
    }

    @SubscribeEvent
    static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(WIDE, () -> PersonModel.layer(false));
        event.registerLayerDefinition(SLIM, () -> PersonModel.layer(true));
    }

    @SubscribeEvent
    static void reload(AddClientReloadListenersEvent event) {
        event.addListener(DragonRealms.id("people"), (ResourceManagerReloadListener) _ -> Skins.forget());
    }
}
