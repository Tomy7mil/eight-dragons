package dragonrealms.roam.client;

import dragonheroes.client.Ui;
import dragonrealms.DragonRealms;
import dragonrealms.people.Busy;
import dragonrealms.people.client.PeopleClient;
import dragonrealms.people.client.Tags;
import dragonrealms.roam.RoamContent;
import dragonrealms.roam.RoamNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Travellers on the screen: their bodies, the panel of an outing, and what they ask. The signs in the world are in {@link Signs}. */
@EventBusSubscriber(modid = DragonRealms.ID, value = Dist.CLIENT)
public final class RoamClient {
    private static final int WIDE = 126, TOP = 56;
    private static RoamNet.Panel panel = RoamNet.Panel.NOTHING;
    private static RoamNet.Question question = RoamNet.Question.NOTHING;
    private static RoamNet.Near near = RoamNet.Near.NOTHING;
    /** ticks since something on the panel has changed, since the question came, and since the count of one's own went up */
    private static int still, asked, scored = 100;
    private static int bottom = TOP;

    private RoamClient() {
    }

    /** What can be chosen about it, on the page with all choices. */
    private static void choices() {
        dragonheroes.client.Options.add(dragonheroes.client.Options.choice(text("option.panel"), text("option.panel.tip"), View.PANEL, View.Size.values(), s -> text("option.panel." + s.name().toLowerCase(java.util.Locale.ROOT)), View.SPEC::save));
        dragonheroes.client.Options.add(dragonheroes.client.Options.toggle(text("option.marks"), text("option.marks.tip"), View.MARKS, View.SPEC::save));
        dragonheroes.client.Options.add(dragonheroes.client.Options.toggle(text("option.tags"), text("option.tags.tip"), View.TAGS, View.SPEC::save));
    }

    @Mod(value = DragonRealms.ID, dist = Dist.CLIENT)
    public static final class Setup {
        public Setup(IEventBus bus, ModContainer container) {
            container.registerConfig(ModConfig.Type.LOCAL, View.SPEC, "dragon_realms-view.toml");
            var renderers = net.neoforged.neoforge.client.registries.DependentDeferredRegister.createEntityRenderers(DragonRealms.ID);
            renderers.registerRenderer(RoamContent.WANDERER, PeopleClient::people);
            renderers.register(bus);
            choices();
            RoamNet.onPanel = now -> {
                if (now.now() != panel.now() || now.tone() != panel.tone() || !key(now.what()).equals(key(panel.what()))) still = 0;
                if (now.mine() > panel.mine()) scored = 0;
                panel = now;
            };
            RoamNet.onQuestion = now -> {
                question = now;
                asked = 0;
                still = 0;
                if (Minecraft.getInstance().gui.screen() instanceof ChoiceScreen open && open.id != now.id()) Minecraft.getInstance().gui.setScreen(null);
            };
            RoamNet.onNear = now -> {
                near = now;
                tag();
            };
        }
    }

    /** What a sentence is about, whatever number is in it. */
    private static String key(Component text) {
        return text.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t ? t.getKey() : text.getString();
    }

    static void tag() {
        Map<Integer, Busy> all = new HashMap<>();
        if (View.TAGS.get()) for (RoamNet.Who who : near.folk()) all.put(who.entity(), Busy.of(who.busy()));
        Tags.set(1, all, true);
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        panel = RoamNet.Panel.NOTHING;
        question = RoamNet.Question.NOTHING;
        near = RoamNet.Near.NOTHING;
        bottom = TOP;
        Tags.clear();
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().isPaused()) return;
        still++;
        scored++;
        // in a fight nobody waits for an answer
        if (question.id() != 0 && panel.tone() != RoamNet.Tone.DANGER && ++asked > question.ticks()) question = RoamNet.Question.NOTHING;
    }

    /** Whether the player goes along with somebody now. */
    public static boolean out() {
        return !panel.phases().isEmpty() && panel.purpose() >= 0;
    }

    static RoamNet.Near near() {
        return near;
    }

    static RoamNet.Panel panel() {
        return panel;
    }

    static RoamNet.Question question() {
        return question;
    }

    static int seconds() {
        return Math.max(0, (question.ticks() - asked) / 20);
    }

    /** Where the panel ends, so that others can put something under it: 56 when there is none. */
    public static int bottom() {
        return bottom;
    }

    /** The key of orders. @return whether it was for the party and not for one's own companions */
    public static boolean opens(boolean alone) {
        if (!out()) return false;
        if (!question.options().isEmpty() && panel.tone() != RoamNet.Tone.DANGER) {
            Minecraft.getInstance().gui.setScreen(new ChoiceScreen());
            return true;
        }
        if (!alone && !PartyWheel.last) return false;
        Minecraft.getInstance().gui.setScreen(new PartyWheel());
        return true;
    }

    static Component text(String key, Object... with) {
        return Component.translatable("roam.dragon_realms." + key, with);
    }

    static Identifier sign(String name) {
        return DragonRealms.id("textures/gui/roam/" + name + ".png");
    }

    // ---- the panel

    @SubscribeEvent
    static void layers(RegisterHudLayersEvent event) {
        event.registerAbove(VanillaHudLayers.HOTBAR, DragonRealms.id("roam"), RoamClient::render);
    }

    static String arrow(Minecraft mc, double x, double z) {
        double angle = Math.toDegrees(Math.atan2(z - mc.player.getZ(), x - mc.player.getX())) - 90 - mc.player.getYRot();
        return new String[]{"⬆", "⬈", "➡", "⬊", "⬇", "⬋", "⬅", "⬉"}[Math.floorMod((int) Math.round(angle / 45), 8)];
    }

    private static final String[] ICONS = {"prey", "wood", "ore", "herb", "spot", "spot", "leader", "leader", "enemy", "spot"};

    private static int color(RoamNet.Tone tone) {
        return switch (tone) {
            case DO -> 0xF8E6B0;
            case DANGER -> 0xFF9A80;
            case ASK -> 0xA8D8F8;
            case DONE -> 0xA8E8A0;
            case CALM -> 0xD8CDB8;
        };
    }

    private static int with(int color, float alpha) {
        return Math.clamp(Math.round(alpha * 255), 5, 255) << 24 | color & 0xFFFFFF;
    }

    private static int lines(GuiGraphicsExtractor g, Component text, int x, int y, int wide, int most, int color) {
        List<FormattedCharSequence> all = Minecraft.getInstance().font.split(text, Math.round(wide / Ui.SMALL));
        for (int i = 0; i < Math.min(most, all.size()); i++) {
            Ui.scaled(g, all.get(i), x, y, Ui.SMALL, color);
            y += 8;
        }
        return y;
    }

    private static int count(Component text, int wide, int most) {
        return Math.min(most, Minecraft.getInstance().font.split(text, Math.round(wide / Ui.SMALL)).size());
    }

    private static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        bottom = TOP;
        if (mc.player == null || mc.gui.hud.isHidden()) return;
        boolean asks = question.id() != 0 && panel.tone() != RoamNet.Tone.DANGER && (!question.options().isEmpty() || !question.lines().isEmpty());
        View.Size size = View.PANEL.get();
        if (panel.phases().isEmpty() && !asks) return;
        // whoever wants to see nothing still hears a question and a danger
        if (size == View.Size.OFF && !asks && panel.tone() != RoamNet.Tone.DANGER) return;
        if (mc.gui.screen() instanceof ChoiceScreen) return;
        int x1 = g.guiWidth() - 5, x0 = x1 - WIDE, y = TOP;
        // how it went takes the place of the panel: there is nothing else to do then
        boolean ends = asks && !question.lines().isEmpty() && panel.tone() != RoamNet.Tone.DANGER;
        if (!ends && !panel.phases().isEmpty() && (size != View.Size.OFF || panel.tone() == RoamNet.Tone.DANGER)) y = panel(g, mc, x0, x1, y, size == View.Size.FULL && dragonheroes.client.Quiet.shows(still < 200));
        if (asks) y = card(g, mc, x0, x1, y > TOP ? y + 3 : y);
        bottom = y + 2;
    }

    private static int panel(GuiGraphicsExtractor g, Minecraft mc, int x0, int x1, int y0, boolean full) {
        boolean danger = panel.tone() == RoamNet.Tone.DANGER;
        // quiet when nothing happens
        float awake = still < 120 ? 1 : Math.max(0.78F, 1 - (still - 120) / 90F);
        int inner = WIDE - 14, x = x0 + 7, y = y0 + 5;
        // where it is, if it is not before the nose
        Component task = task(mc);
        Component what = task == null ? panel.what() : Component.empty().append(panel.what()).append(" ").append(task);
        int words = count(what, inner, 4), high = 5 + (full ? 11 : 0) + (full && !danger ? 15 : 0) + 9 + (panel.need() > 0 && !danger ? 8 + (panel.quota() > 0 ? 9 : 0) : 0) + 3 + words * 8 + 3;
        int back = danger ? 0x2A0E0A : 0x140E0A;
        g.fillGradient(x0, y0, x1, y0 + high, with(back, 0.62F * awake), with(back, 0.42F * awake));
        g.fill(x0, y0, x0 + 1, y0 + high, with(danger ? 0xE05A3A : 0xB08A48, 0.9F * awake));
        if (full) {
            int icon = panel.purpose() < 0 ? 0 : Math.min(panel.purpose(), ICONS.length - 1);
            Ui.picture(g, sign(panel.purpose() < 0 ? "hurt" : ICONS[icon]), x - 2, y - 2, 11, 11, with(0xFFFFFF, awake));
            Component where = panel.points() ? Component.literal(arrow(mc, panel.x() + 0.5, panel.z() + 0.5) + " " + Math.round(Math.hypot(panel.x() + 0.5 - mc.player.getX(), panel.z() + 0.5 - mc.player.getZ())) + " m") : Component.empty();
            int side = Math.round(mc.font.width(where) * Ui.SMALL);
            Ui.fittedLeft(g, panel.title(), x + 12, y, inner - 14 - side, with(0xE8C878, awake));
            if (side > 0) Ui.smallRight(g, where, x1 - 6, y, with(0xFFE08A, awake));
            y += 11;
            if (!danger) {
                phases(g, x, y, inner, awake);
                y += 15;
            }
        }
        // what they are at, and how far
        if (panel.need() > 0 && !danger) Ui.smallRight(g, Component.literal(panel.got() + " / " + panel.need()), x1 - 6, y, with(0xF4ECD8, awake));
        Ui.fittedLeft(g, panel.state(), x, y, inner - (panel.need() > 0 && !danger ? 30 : 0), with(danger ? 0xFFB098 : 0xF4ECD8, awake));
        y += 9;
        if (panel.need() > 0 && !danger) {
            Ui.bar(g, x, y, inner, 5, Math.clamp(panel.got() / (float) panel.need(), 0, 1), 0xC89A4A);
            y += 8;
            if (panel.quota() > 0) {
                boolean done = panel.mine() >= panel.quota();
                float flash = Math.max(0, 1 - scored / 14F);
                int tint = done ? 0x9AE08A : 0xC8D8A0;
                Ui.small(g, text(done ? "panel.mine.done" : "panel.mine", panel.mine(), panel.quota()), x, y, with(flash > 0 ? 0xFFFFFF : tint, Math.max(awake, flash)));
                // one notch for each thing
                int notches = Math.min(panel.quota(), 12), w = 4, right = x1 - 6 - notches * (w + 1);
                for (int i = 0; i < notches; i++) {
                    boolean on = panel.mine() * notches >= (i + 1) * panel.quota();
                    g.fill(right + i * (w + 1), y + 1, right + i * (w + 1) + w, y + 5, with(on ? flash > 0 && panel.mine() - 1 == i ? 0xFFFFFF : 0x7AC86A : 0x4A4238, on ? Math.max(awake, flash) : 0.8F * awake));
                }
                y += 9;
            }
        }
        y += 1;
        g.fill(x, y, x1 - 6, y + 1, with(0x8A6E3A, 0.35F * awake));
        y += 3;
        lines(g, what, x, y, inner, 4, with(color(panel.tone()), Math.max(awake, 0.85F)));
        return y0 + high;
    }

    /** The way to the closest sign that has to do with the sentence, or null. */
    @org.jspecify.annotations.Nullable
    private static Component task(Minecraft mc) {
        if (panel.tone() != RoamNet.Tone.DO && panel.tone() != RoamNet.Tone.DANGER) return null;
        double best = 1.0E9, x = 0, z = 0;
        for (RoamNet.Mark m : near.marks()) {
            if (m.sort() == RoamNet.Sort.LEADER) continue;
            var e = m.entity() < 0 ? null : mc.level.getEntity(m.entity());
            if (m.entity() >= 0 && e == null) continue;
            double tx = e != null ? e.getX() : m.at().getX() + 0.5, tz = e != null ? e.getZ() : m.at().getZ() + 0.5, far = Math.hypot(tx - mc.player.getX(), tz - mc.player.getZ());
            if (far < best) {
                best = far;
                x = tx;
                z = tz;
            }
        }
        return best > 1.0E8 || best < 7 ? null : Component.literal(arrow(mc, x, z) + "\u00a0" + Math.round(best) + "\u00a0m").withColor(0xFFE08A);
    }

    /** A line with a knot for each part of it; the present one shines and has its name under it. */
    private static void phases(GuiGraphicsExtractor g, int x, int y, int wide, float awake) {
        int n = panel.phases().size(), step = n < 2 ? 0 : (wide - 12) / (n - 1), cy = y + 3;
        g.fill(x + 6, cy, x + 6 + step * (n - 1), cy + 1, with(0x6A5230, 0.8F * awake));
        g.fill(x + 6, cy, x + 6 + step * panel.now(), cy + 1, with(0xE8C878, awake));
        for (int i = 0; i < n; i++) {
            int cx = x + 6 + step * i;
            boolean on = i == panel.now(), over = i < panel.now();
            if (on) Ui.picture(g, Ui.HALO, cx - 7, cy - 7, 15, 15, with(0xFFD878, 0.55F * awake));
            int r = on ? 2 : 1;
            g.fill(cx - r, cy - r, cx + r + 1, cy + r + 1, with(on ? 0xFFF0C8 : over ? 0xE8C878 : 0x7A6644, awake));
        }
        Component name = panel.phases().get(Math.clamp(panel.now(), 0, n - 1)).title();
        float half = Minecraft.getInstance().font.width(name) * Ui.SMALL / 2, cx = Math.clamp(x + 6 + step * panel.now(), x + half, x + wide - half);
        Ui.smallCentered(g, name, cx, y + 7, with(0xE8C878, awake));
    }

    /** A question, or how it went. */
    private static int card(GuiGraphicsExtractor g, Minecraft mc, int x0, int x1, int y0) {
        int inner = WIDE - 14, x = x0 + 7, high = 5 + count(question.title(), inner, 4) * 8 + 3;
        for (Component line : question.lines()) high += count(line, inner, 3) * 8 + 1;
        boolean open = !question.options().isEmpty();
        high += open ? 13 : 3;
        float in = Math.min(1, asked / 8F), out = open ? 1 : Math.clamp((question.ticks() - asked) / 20F, 0, 1), a = in * out;
        x0 += Math.round((1 - in) * 20);
        g.fillGradient(x0, y0, x1, y0 + high, with(0x101820, 0.78F * a), with(0x101820, 0.6F * a));
        g.fill(x0, y0, x0 + 1, y0 + high, with(open ? 0x8AC8F0 : 0x9AE08A, 0.9F * a));
        int y = lines(g, question.title(), x, y0 + 5, inner, 4, with(0xE8C878, a)) + 1;
        for (Component line : question.lines()) y = lines(g, line, x, y, inner, 3, with(0xE9E0CE, a)) + 1;
        if (open) {
            boolean blink = asked < 100 && asked % 20 < 10;
            MutableComponent key = Component.empty().append(Component.literal("[").append(dragonrealms.bond.client.BondClient.key()).append("] ").withColor(0xFFF0C8)).append(text(question.lines().isEmpty() ? "panel.answer" : "panel.choose"));
            Ui.fittedLeft(g, key, x, y + 2, inner - 18, with(blink ? 0xFFFFFF : 0xA8D8F8, a));
            Ui.smallRight(g, Component.literal(seconds() + " s"), x1 - 6, y + 2, with(seconds() < 10 ? 0xFF9A80 : 0x9A9082, a));
        }
        return y0 + high;
    }
}
