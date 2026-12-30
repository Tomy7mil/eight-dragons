package dragonheroes.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.iafenvoy.iceandfire.client.Calm;
import dragonheroes.Config;
import dragonheroes.Content;
import dragonheroes.DragonHeroes;
import dragonheroes.Gifts;
import dragonheroes.Hero;
import dragonheroes.Payloads;
import dragonheroes.Race;
import dragonheroes.Runes;
import dragonheroes.Shadows;
import dragonheroes.Stat;
import dragonheroes.Title;
import dragonheroes.Vocation;
import dragonheroes.Traits;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

/** Keys, the first screen when it is time for it, and what is on the screen while playing: gift, runes and companions. */
@EventBusSubscriber(modid = DragonHeroes.ID, value = Dist.CLIENT)
public final class ClientHeroes {
    private static final KeyMapping.Category CATEGORY = com.iafenvoy.iceandfire.registry.IafKeyMappings.CATEGORY;
    static final KeyMapping SHEET = new KeyMapping("key." + DragonHeroes.ID + ".sheet", InputConstants.Type.KEYBOARD, InputConstants.KEY_N, CATEGORY);
    static final KeyMapping CHRONICLE = new KeyMapping("key." + DragonHeroes.ID + ".chronicle", InputConstants.Type.KEYBOARD, InputConstants.KEY_O, CATEGORY);
    /** The same key as the Chronicle, with shift. */
    static final KeyMapping TALE = new KeyMapping("key." + DragonHeroes.ID + ".tale", net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME, net.neoforged.neoforge.client.settings.KeyModifier.SHIFT, InputConstants.Type.KEYBOARD, InputConstants.KEY_O, CATEGORY);
    static final KeyMapping GIFT = new KeyMapping("key." + DragonHeroes.ID + ".gift", InputConstants.Type.KEYBOARD, InputConstants.KEY_C, CATEGORY);
    /** The ability of the trade. The key belongs to the breath of a dragon while one rides. */
    static final KeyMapping CRAFT = new KeyMapping("key." + DragonHeroes.ID + ".craft", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, CATEGORY);
    static final boolean PATH = ModList.get().isLoaded("dragon_skills"), PACKS = ModList.get().isLoaded("dragon_packs");
    /** the mana of Dragon Grimoires is in that corner */
    private static final boolean MAGIC = ModList.get().isLoaded("dragon_grimoires");
    private static final int NEWS = 60;
    private static final Identifier TOMB = Ui.texture("tomb");

    /** the first screen was closed without choosing: it does not come back by itself */
    static boolean later;
    private static boolean reborn;
    private static int since, news, gained, lastRunes = -1, readyFlash;
    private static float shown;
    private static boolean wasReady = true, craftWasReady = true;
    private static int craftFlash;
    /** the body that was here in the last tick: a new one starts with nothing until its data come in, and that is no news */
    @org.jspecify.annotations.Nullable
    private static LocalPlayer body;
    private static int strange;
    private static List<Payloads.Member> party = List.of();
    private static final Calm.Slide EMBLEMS = new Calm.Slide(), PURSE = new Calm.Slide();

    private ClientHeroes() {
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(SHEET);
        event.register(GIFT);
        event.register(CHRONICLE);
        event.register(TALE);
        event.register(CRAFT);
        CRAFT.setKeyConflictContext(Seat.ON_FOOT);
        com.iafenvoy.iceandfire.registry.IafKeyMappings.DRAGON_BREATH.setKeyConflictContext(Seat.RIDING);
        Quiet.link();
        Payloads.onNews = Quiet::news;
        Payloads.onSense = sense -> {
            if (PATH) PathLink.sense(sense.radius(), sense.ticks());
        };
        Payloads.onLearned = news -> {
            var entry = dragonheroes.Chronicle.entry(news.entry());
            if (entry != null) Quiet.learned(entry);
        };
        Payloads.onTale = TaleHud::hear;
        Payloads.onAim = aim -> TaleHud.aim = aim;
        Payloads.onPage = page -> {
            TaleHud.page = page;
            if (Minecraft.getInstance().gui.screen() instanceof ChronicleScreen open) open.again();
        };
        Payloads.onParty = p -> party = p.members();
        Payloads.onGained = Marks::fly;
        if (net.neoforged.fml.ModList.get().isLoaded("dragon_motion")) HeartsLink.link();
    }

    /** One key for two things that never happen at once. */
    private enum Seat implements net.neoforged.neoforge.client.settings.IKeyConflictContext {
        ON_FOOT, RIDING;

        @Override
        public boolean isActive() {
            Minecraft mc = Minecraft.getInstance();
            return mc.gui.screen() == null && mc.player != null && mc.player.isPassenger() == (this == RIDING);
        }

        @Override
        public boolean conflicts(net.neoforged.neoforge.client.settings.IKeyConflictContext other) {
            return other == this || other == net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME;
        }
    }

    /** Fast feet do not pull the picture apart: what the hero gained in speed does not count for the field of view, sprinting and potions do. */
    @SubscribeEvent
    public static void onFov(net.neoforged.neoforge.client.event.ComputeFovModifierEvent event) {
        var speed = event.getPlayer().getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        float walk = event.getPlayer().getAbilities().getWalkingSpeed();
        if (speed == null || walk == 0 || event.getFovScale() == 0) return;
        double base = 1, total = 1, more = 0, ownBase = 0, ownTotal = 1;
        for (var m : speed.getModifiers()) {
            boolean own = m.id().getNamespace().startsWith("dragon_");
            switch (m.operation()) {
                case ADD_VALUE -> more += m.amount();
                case ADD_MULTIPLIED_BASE -> {
                    base += m.amount();
                    if (own) ownBase += m.amount();
                }
                case ADD_MULTIPLIED_TOTAL -> {
                    total *= 1 + m.amount();
                    if (own) ownTotal *= 1 + m.amount();
                }
            }
        }
        double now = (speed.getBaseValue() + more) * base * total, without = (speed.getBaseValue() + more) * (base - ownBase) * total / ownTotal;
        if (now <= 0 || Math.abs(now - without) < 1.0E-4) return;
        float ratio = (float) ((without / walk + 1) / (now / walk + 1));
        event.setNewFovModifier(Mth.lerp(event.getFovScale(), 1, event.getFovModifier() * ratio));
    }

    @SubscribeEvent
    public static void registerLayers(RegisterHudLayersEvent event) {
        event.registerAbove(VanillaHudLayers.HOTBAR, DragonHeroes.id("hero"), ClientHeroes::render);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        later = false;
        since = 0;
        lastRunes = -1;
        party = List.of();
        Marks.clear();
        TaleHud.clear();
        Quiet.clear();
    }

    static void openPath() {
        PathLink.open();
    }

    /** Whether a talent waits to be chosen: told on the screens, never over the game. */
    static boolean choice() {
        return !Minecraft.getInstance().player.getData(Content.TALENTS).offer().isEmpty();
    }

    static int points() {
        return PATH ? dragonheroes.SkillLink.points(Minecraft.getInstance().player) : 0;
    }

    static void openPack() {
        PackLink.open();
    }

    /** Order in all the packs. */
    static void tidy() {
        PackLink.tidy();
    }

    static void openSheet() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean choosing = !Hero.of(mc.player).born() || mc.player.getData(Content.REBIRTH);
        mc.gui.setScreen(choosing ? new CreationScreen() : new HeroScreen(mc.gui.screen()));
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        Hero hero = Hero.of(player);
        boolean rebirth = player.getData(Content.REBIRTH);
        if (rebirth && !reborn) later = false;
        reborn = rebirth;
        if (mc.gui.screen() == null && !player.isSpectator() && player.isAlive()) {
            // a moment for the world to come in first
            if (++since > 10 && !later && (!hero.born() || rebirth)) {
                since = 0;
                mc.gui.setScreen(new CreationScreen());
                return;
            }
        }
        while (SHEET.consumeClick()) if (mc.gui.screen() == null) openSheet();
        while (CHRONICLE.consumeClick()) if (mc.gui.screen() == null && hero.born()) mc.gui.setScreen(new ChronicleScreen(null));
        while (TALE.consumeClick()) if (mc.gui.screen() == null) TaleHud.toggle(Config.TALE.get() == 2 ? 0 : 2);
        Quiet.tick(mc, player);
        if (hero.born()) TaleHud.tick(mc, player);
        while (CRAFT.consumeClick()) if (mc.gui.screen() == null && hero.born() && !player.isPassenger()) ClientPacketDistributor.sendToServer(new Payloads.Craft());
        while (GIFT.consumeClick()) if (mc.gui.screen() == null && hero.born() && Gifts.ready(player)) ClientPacketDistributor.sendToServer(new Payloads.Gift());
        if (hero.born() && hero.look().race() == Race.FAE) glide(mc, player);
        Marks.tick();
        if (player != body) {
            body = player;
            strange = 20;
        }
        if (strange > 0 || !hero.born()) {
            if (strange > 0) strange--;
            lastRunes = -1;
            shown = hero.runes();
            news = gained = readyFlash = craftFlash = 0;
            wasReady = Gifts.ready(player);
            craftWasReady = dragonheroes.Crafts.ready(player);
            return;
        }
        // the counter runs after the real number
        if (lastRunes >= 0 && hero.runes() != lastRunes) {
            gained = news > 0 ? gained + hero.runes() - lastRunes : hero.runes() - lastRunes;
            news = NEWS;
        } else if (news > 0) news--;
        lastRunes = hero.runes();
        shown += (hero.runes() - shown) * 0.2F;
        if (Math.abs(hero.runes() - shown) < 1) shown = hero.runes();
        boolean ready = Gifts.ready(player);
        if (ready && !wasReady) readyFlash = 12;
        else if (readyFlash > 0) readyFlash--;
        wasReady = ready;
        boolean craft = dragonheroes.Crafts.ready(player);
        if (craft && !craftWasReady) {
            craftFlash = 12;
            mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(dragonheroes.Chimes.READY), 1, 0.5F));
        } else if (craftFlash > 0) craftFlash--;
        craftWasReady = craft;
    }

    /** The small folk come down slowly while jump is held. */
    private static void glide(Minecraft mc, LocalPlayer player) {
        Vec3 speed = player.getDeltaMovement();
        if (mc.options.keyJump.isDown() && mc.gui.screen() == null && !player.onGround() && speed.y < -0.1 && !player.isFallFlying() && !player.getAbilities().flying && !player.isInLiquid())
            player.setDeltaMovement(speed.x * 1.02, Math.max(speed.y * 0.75, -0.16), speed.z * 1.02);
    }

    /** Who is hidden is not drawn at all for the others. */
    @SubscribeEvent
    public static void onDraw(net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre<?> event) {
        Integer id = event.getRenderState().getRenderData(HIDDEN);
        if (id != null) event.setCanceled(true);
    }

    private static final net.minecraft.util.context.ContextKey<Integer> HIDDEN = new net.minecraft.util.context.ContextKey<>(DragonHeroes.id("hidden"));

    @SubscribeEvent
    public static void onState(net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier() {
            @Override
            public <T extends net.minecraft.world.entity.Avatar & net.minecraft.client.entity.ClientAvatarEntity> void accept(T avatar, net.minecraft.client.renderer.entity.state.AvatarRenderState state) {
                if (avatar instanceof Player player && player != Minecraft.getInstance().player && Shadows.hidden(player)) state.setRenderData(HIDDEN, 1);
            }
        });
    }

    @SubscribeEvent
    public static void onName(RenderNameTagEvent.CanRender event) {
        if (!(event.getEntity() instanceof Player player) || event.getContent() == null) return;
        Hero hero = Hero.of(player);
        Title title = Title.byId(hero.title());
        if (hero.born() && title != null) event.setContent(Component.empty().append(title.title()).append("  ").append(event.getContent()));
    }

    // ---- on the screen

    private static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gui.hud.isHidden()) return;
        if (Config.PARTY.get()) companions(g, mc);
        Hero hero = Hero.of(mc.player);
        if (!hero.born() || mc.player.isSpectator()) return;
        TaleHud.render(g, mc);
        int right = g.guiWidth() - 6, y = g.guiHeight() - (MAGIC ? 60 : 30);
        // the emblems come with the first blow and stay while one of them has to rest
        long time = mc.level.getGameTime();
        float there = EMBLEMS.to(Quiet.here() && (Quiet.fight() || readyFlash > 0 || craftFlash > 0 || mc.player.getData(Content.GIFT).ready() > time || mc.player.getData(Content.CRAFT).ready() > time));
        if (there > 0.01F) {
            g.pose().pushMatrix();
            g.pose().translate(0, (1 - there) * (MAGIC ? 66 : 36));
            icon(g, mc, Ui.texture("race/" + hero.look().race().id()), mc.player.getData(Content.GIFT).ready(), mc.player.getData(Content.GIFT).length(), readyFlash, GIFT, right - 24, y);
            Vocation vocation = Vocation.byId(hero.vocation());
            if (vocation != null) icon(g, mc, Pages.craft(vocation), mc.player.getData(Content.CRAFT).ready(), mc.player.getData(Content.CRAFT).length(), craftFlash, CRAFT, right - 51, y);
            g.pose().popMatrix();
        }
        float purse = PURSE.to(news > 0 && Quiet.here());
        if (Config.COUNTER.get() && purse > 0.01F) {
            g.pose().pushMatrix();
            // where the emblems would be, if they are not there
            g.pose().translate((1 - there) * 53, (1 - purse) * (MAGIC ? 66 : 36));
            Component runes = Component.literal(String.valueOf(Math.round(shown)));
            int w = mc.font.width(runes), x = right - 57 - w;
            g.fillGradient(x - 20, y + 8, right - 54, y + 21, 0x60100C0C, 0x90100C0C);
            Ui.picture(g, Ui.RUNE, x - 17, y + 7, 14, 14, 0xFFFFFFFF);
            g.text(mc.font, runes, x, y + 11, 0xFFFFE9B0);
            if (news > 0 && gained != 0) {
                int alpha = Math.min(255, news * 16);
                Component more = Component.literal((gained > 0 ? "+" : "") + gained);
                if (alpha > 8) Ui.smallRight(g, more, right - 57, y - (NEWS - news) * 0.06F, alpha << 24 | (gained > 0 ? 0xFFD870 : 0xE87A6A));
            }
            g.pose().popMatrix();
        }
        Runes.Mark mark = mc.player.getData(Content.MARK);
        boolean guided = mark.in(mc.level);
        if (guided) guide(g, mc, mark, Ui.RUNE, right, y - 12);
        // the closest grave, unless the runes lie next to it
        var tomb = mc.player.getData(Content.TOMBS).stream().filter(t -> t.in(mc.level)).min(java.util.Comparator.comparingDouble(t -> t.pos().distToCenterSqr(mc.player.position())))
                .filter(t -> !guided || t.pos().distSqr(mark.pos()) > 100);
        tomb.ifPresent(t -> guide(g, mc, t, TOMB, right, y - (guided ? 23 : 12)));
        if (Shadows.hidden(mc.player)) hidden(g, mc);
    }

    /** An emblem that is dark until what it stands for is ready. */
    private static void icon(GuiGraphicsExtractor g, Minecraft mc, Identifier icon, long ready, int length, int flash, KeyMapping key, int x, int y) {
        float left = Math.max(0, ready - mc.level.getGameTime() - g.partialTicks());
        // in the saddle the key belongs to the mount
        if (left <= 0 && key == CRAFT && mc.player.isPassenger()) {
            Ui.picture(g, icon, x, y, 24, 24, 0xB0706860);
            return;
        }
        if (left <= 0) {
            if (flash > 0) Ui.picture(g, Ui.HALO, x - 10, y - 10, 44, 44, flash * 20 << 24 | 0xFFE090);
            Ui.picture(g, icon, x, y, 24, 24, 0xFFFFFFFF);
            int w = Math.round(mc.font.width(key.getTranslatedKeyMessage()) * Ui.SMALL) / 2 + 2;
            g.fill(x + 12 - w, y + 18, x + 12 + w, y + 26, 0xB0100C0C);
            Ui.smallCentered(g, key.getTranslatedKeyMessage(), x + 12.4F, y + 19.2F, 0xFFFFF0C8);
            return;
        }
        Ui.picture(g, icon, x, y, 24, 24, 0xFF584E48);
        // comes back from below
        int full = Math.round(24 * (1 - Math.clamp(left / Math.max(1, length), 0F, 1F)));
        g.enableScissor(x, y + 24 - full, x + 24, y + 24);
        Ui.picture(g, icon, x, y, 24, 24, 0xFFB0A494);
        g.disableScissor();
        g.centeredText(mc.font, String.valueOf(Mth.ceil(left / 20)), x + 12, y + 8, 0xFFFFFFFF);
    }

    /** Nobody sees the hero: a closed eye below the cross, and the light goes back to the middle. */
    private static void hidden(GuiGraphicsExtractor g, Minecraft mc) {
        int w = g.guiWidth(), h = g.guiHeight(), dark = 0x900A1410;
        g.fillGradient(0, 0, w, h / 5, dark, 0x000A1410);
        g.fillGradient(0, h - h / 5, w, h, 0x000A1410, dark);
        float breath = 0.75F + 0.25F * Mth.sin((mc.player.tickCount + g.partialTicks()) * 0.12F);
        Ui.picture(g, Ui.texture("hidden"), w / 2 - 9, h / 2 + 8, 18, 18, Math.round(breath * 235) << 24 | 0xA8F0C8);
        Ui.smallCentered(g, Ui.text("hidden"), w / 2F, h / 2F + 26, 0xC0A8E8C8);
    }

    static String arrow(LocalPlayer player, double x, double z) {
        double angle = Math.toDegrees(Math.atan2(z - player.getZ(), x - player.getX())) - 90 - player.getYRot();
        return new String[]{"⬆", "⬈", "➡", "⬊", "⬇", "⬋", "⬅", "⬉"}[Math.floorMod((int) Math.round(angle / 45), 8)];
    }

    /** Where the lost runes are. */
    private static void guide(GuiGraphicsExtractor g, Minecraft mc, Runes.Mark mark, Identifier icon, int right, int y) {
        double distance = Math.sqrt(mark.pos().distToCenterSqr(mc.player.position()));
        Component text = Component.literal(arrow(mc.player, mark.pos().getX() + 0.5, mark.pos().getZ() + 0.5) + " ").append(Ui.text("mark", Math.round(distance))).append("  " + mark.runes());
        Ui.smallRight(g, text, right, y, 0xFFE8B860);
        Ui.picture(g, icon, right - Math.round(mc.font.width(text) * Ui.SMALL) - 12, y - 2, 10, 10, icon == Ui.RUNE ? 0xFFE8B070 : 0xFFFFFFFF);
    }

    /** Set by who knows of families among players: a small sign before the name of somebody, or nothing. */
    public static java.util.function.Function<java.util.UUID, Component> sign = _ -> Component.empty();

    /** Where the frames of the other players end: more of that kind can hang below. */
    public static int partyBottom() {
        return 30 + (Config.PARTY.get() ? party.size() * 21 : 0);
    }

    /** The others, on the left: who they are, their level and how they are, always. How far away they are only if they are not close by. */
    private static void companions(GuiGraphicsExtractor g, Minecraft mc) {
        int x = 6, y = 30;
        for (Payloads.Member member : party) {
            Player near = mc.level.getPlayerByUUID(member.id());
            Hero hero = near == null ? Hero.UNBORN : Hero.of(near);
            float health = near == null ? member.health() : near.getHealth(), most = near == null ? member.most() : near.getMaxHealth();
            boolean here = mc.level.dimension().identifier().toString().equals(member.place());
            Ui.picture(g, Ui.texture(hero.born() ? "race/" + hero.look().race().id() : "rune"), x, y, 16, 16, health <= 0 ? 0xFF605850 : 0xFFFFFFFF);
            Component name = Component.empty().append(sign.apply(member.id())).append(member.name());
            float after = Ui.who(g, name, member.level(), x + 20, y, health <= 0 ? 0xFF9A9082 : 0xFFF4ECD8) + 4;
            Component where = !here ? Ui.text("elsewhere") : Component.literal(arrow(mc.player, member.x(), member.z()) + " ").append(Ui.text("distance", Math.round(Math.hypot(member.x() - mc.player.getX(), member.z() - mc.player.getZ()))));
            if (Quiet.shows(!here || Math.hypot(member.x() - mc.player.getX(), member.z() - mc.player.getZ()) > 32)) Ui.small(g, where, after, y, 0xFF9A9082);
            Ui.life(g, x + 18, y + 7, 66, health, most, health / Math.max(1, most) < 0.3F ? 0xE03A2A : 0xC8463C);
            y += 21;
        }
    }
}
