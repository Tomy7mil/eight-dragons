package dragonheroes.client;

import dragonheroes.Chimes;
import dragonheroes.Chronicle;
import dragonheroes.Config;
import dragonheroes.DragonHeroes;
import dragonheroes.Hero;
import dragonheroes.Payloads;
import dragonheroes.mixin.client.AdvancementToastAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ToastAddEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * One voice at a time. Whatever any of the mods wants to say, be it a line of the chat, a slip that slides into the corner or a title, comes through here.
 * What is urgent is told at once, the rest waits for a quiet moment, trifles are told together, and all of it can be read again in the Chronicle.
 * It also knows when the small things on the screen are worth looking at; with the key of the list of players all of them show.
 */
@EventBusSubscriber(modid = DragonHeroes.ID, value = Dist.CLIENT)
public final class Quiet {
    /** what has been told, the newest first */
    record Said(long day, @Nullable Component head, String icon, Component text) {
    }

    /** something good to know that is only told when it is of use */
    private record Tip(Component head, String icon, Component text, BooleanSupplier when, int since) {
    }

    private static final int MOST = 120, TRIFLES_EVERY = 1800;
    private static final Deque<Said> DIARY = new ArrayDeque<>();
    private static final List<Component> TRIFLES = new ArrayList<>();
    private static final List<Tip> TIPS = new ArrayList<>();
    /** answers to commands stay where they have been written */
    private static final Set<String> ANSWERS = Set.of("message.dragon_realms.no_realms", "message.dragon_dungeons.no_dungeon", "message.dragon_realms.signs", "message.dragon_realms.no_signs", "message.dragon_realms.building", "message.dragon_dungeons.built");
    /** what does not have to be said at all: it can be seen, or it has just been chosen */
    private static final Set<String> SEEN = Set.of("message.dragon_realms.spawn", "message.dragon_realms.begin", "message.dragon_heroes.born", "message.dragon_heroes.reborn");
    /** what cannot wait */
    private static final List<String> URGENT = List.of("news.fell", "news.dead", "news.lost", "news.carried", ".accused", "fray.", ".crusade.", ".side.", "nemesis.", "dragon_heroes.lost", "dragon_heroes.tomb", "red_moon", ".failed", "smuggle.found", "noise.");

    /** ticks since the hero has come into this world, since the last fight, since anything was told, since the last trifles */
    private static int lives = -1, fight = 10000, idle, trifles = TRIFLES_EVERY;
    private static boolean born, asked, made;
    private static double walked;
    @Nullable
    private static Vec3 last;

    private Quiet() {
    }

    /** The small things of the other mods ask here as well. */
    static void link() {
        com.iafenvoy.iceandfire.client.Calm.all = () -> !on() || asked;
        com.iafenvoy.iceandfire.client.Calm.fight = Quiet::fight;
    }

    // ---- what others ask

    public static boolean on() {
        return Config.QUIET.get();
    }

    /** The key of the list of players is held: everything shows. */
    public static boolean asked() {
        return asked;
    }

    /** Whether something small on the screen shows now. */
    public static boolean shows(boolean matters) {
        return matters || asked || !on();
    }

    /** Somewhere where nobody should speak but the place itself: everything else waits until one is out of it again. */
    public static BooleanSupplier dread = () -> false;

    /** Blows have fallen a moment ago. */
    public static boolean fight() {
        return fight < 160 || dread.getAsBoolean();
    }

    /** The hero is in this world, and has had a moment to look around. */
    public static boolean here() {
        LocalPlayer player = Minecraft.getInstance().player;
        return lives > 60 && player != null && player.tickCount > 60;
    }

    /** The first minutes of a new life: even less than usual. */
    static boolean young() {
        return lives < 20 * 60 * 6;
    }

    /** Nothing is being told: a title may come. */
    public static boolean free() {
        return here() && TaleHud.silent();
    }

    /** Nothing is being told right now, though something may wait. */
    public static boolean pause() {
        return here() && TaleHud.speechless();
    }

    /** Nobody else speaks for so many ticks. */
    public static void hold(int ticks) {
        TaleHud.rest(ticks);
    }

    /** Something that others show in their own way, to be read again. */
    public static void note(@Nullable Component head, String icon, Component text) {
        if (text.getString().isBlank()) return;
        DIARY.addFirst(new Said(Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getOverworldClockTime() / 24000 + 1, head, icon, text));
        while (DIARY.size() > MOST) DIARY.removeLast();
    }

    static List<Said> diary() {
        return List.copyOf(DIARY);
    }

    // ---- what is said

    /** The words that a component begins with. */
    private static String key(Component c) {
        if (c.getContents() instanceof TranslatableContents t) return t.getKey();
        for (Component part : c.getSiblings()) {
            String key = key(part);
            if (!key.isEmpty()) return key;
        }
        return "";
    }

    private static boolean ours(String key) {
        return !key.startsWith("command") && !ANSWERS.contains(key) && (key.contains(".dragon_") || key.contains(".olympus"));
    }

    private static boolean own(Component name) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && name.getString().equals(player.getDisplayName().getString()) || player != null && name.getString().contains(player.getGameProfile().name());
    }

    private static boolean own(Component line, int at) {
        return line.getContents() instanceof TranslatableContents t && t.getArgs().length > at && t.getArgs()[at] instanceof Component name && own(name);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onChat(ClientChatReceivedEvent.System event) {
        if (!on() || event.isCanceled()) return;
        Component line = event.getMessage();
        String key = key(line);
        if (event.isOverlay()) {
            // nobody can read it while choosing who they are
            if (lives < 0 && ours(key)) event.setCanceled(true);
            return;
        }
        if (key.startsWith("chat.type.advancement.")) {
            if (own(line, 0)) event.setCanceled(true);
        } else if (key.startsWith("multiplayer.player.joined")) {
            if (own(line, 0)) event.setCanceled(true);
        } else if (key.equals("chat.type.text")) {
            voice(line);
            event.setCanceled(true);
        } else if (ours(key)) {
            event.setCanceled(true);
            if (SEEN.contains(key)) {
                if (!own(line, 0) && key.startsWith("message.dragon_heroes")) hear(key, line);
            } else hear(key, line);
        }
    }

    private static final java.util.Map<String, String> ICONS = java.util.Map.of("dragon_skills", "minecraft:ender_eye", "dragon_realms", "minecraft:writable_book", "dragon_heroes", "minecraft:writable_book", "dragon_deep", "minecraft:echo_shard", "dragon_aether", "minecraft:snowball",
            "dragon_dungeons", "minecraft:trial_key", "dragon_elements", "minecraft:dragon_egg", "dragon_relics", "minecraft:amethyst_shard");

    private static String owner(String key) {
        int from = key.indexOf(".dragon_") + 1, to = from < 1 ? -1 : key.indexOf('.', from);
        return to < 0 ? "dragon_heroes" : key.substring(from, to);
    }

    private static final List<String> DISTANT = List.of(".caravan.", ".now.friend", ".now.neutral", ".now.ally", ".now.rival", ".truce.over", ".band.turns", ".dragon_realms.far");

    private static void hear(String key, Component line) {
        String owner = owner(key), icon = ICONS.getOrDefault(owner, "minecraft:writable_book");
        Component head = Ui.text("voice." + (Language.getInstance().has("gui.dragon_heroes.voice." + owner) ? owner : "dragon_heroes"));
        note(head, icon, line);
        // the dealings of others that ask nothing of anybody are for who wants to read them
        if (DISTANT.stream().anyMatch(key::contains)) return;
        BooleanSupplier when = switch (key) {
            // the tree when there is something to spend, the ability in the first fight, the map after some wandering, the leave when one goes
            case "message.dragon_skills.welcome" -> () -> lives > 20 * 150 && ClientHeroes.points() > 0;
            case "message.dragon_heroes.craft" -> () -> fight < 40;
            case "message.dragon_realms.begin.map" -> () -> walked > 60;
            case "message.dragon_realms.begin.leave" -> () -> walked > 160;
            default -> null;
        };
        if (when != null) {
            TIPS.add(new Tip(head, icon, line, when, lives));
            return;
        }
        boolean urgent = URGENT.stream().anyMatch(key::contains);
        TaleHud.say(head, urgent ? 0xFFFFA070 : Ui.GOLD, icon, line, urgent ? Chimes.STEP : Chimes.PAGE, urgent);
    }

    /** Somebody speaks. Who sees them reads it over their head; otherwise it is told here. */
    private static void voice(Component line) {
        if (!(line.getContents() instanceof TranslatableContents t) || t.getArgs().length < 2 || !(t.getArgs()[0] instanceof Component name)) return;
        Component said = t.getArgs()[1] instanceof Component c ? c : Component.literal(String.valueOf(t.getArgs()[1]));
        note(name, "minecraft:feather", said);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        String who = name.getString();
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getLookAngle();
        boolean seen = !mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(16), e -> {
            if (e == mc.player || !e.getName().getString().contains(who)) return false;
            Vec3 to = e.getEyePosition().subtract(eye);
            return to.lengthSqr() < 1 || to.normalize().dot(look) > 0.55 && mc.player.hasLineOfSight(e);
        }).isEmpty();
        if (!seen) TaleHud.voice(name, said);
    }

    // ---- what slides into the corner

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onToast(ToastAddEvent event) {
        if (!on() || event.isCanceled()) return;
        Toast toast = event.getToast();
        // the game teaches its keys only to those who have never played it, and nobody ever needed to hear of new recipes
        if (toast instanceof RecipeToast || toast instanceof TutorialToast || toast instanceof SystemToast s && s.getToken() == SystemToast.SystemToastId.UNSECURE_SERVER_WARNING) event.setCanceled(true);
        else if (toast instanceof AdvancementToast deed) {
            event.setCanceled(true);
            ((AdvancementToastAccessor) deed).dragonheroes$advancement().value().display().ifPresent(d -> {
                String icon = BuiltInRegistries.ITEM.getKey(d.icon().item().value()).toString();
                note(Ui.text("voice.deed"), icon, d.title());
                if (d.type() == net.minecraft.advancements.AdvancementType.TASK) TRIFLES.add(d.title());
                else TaleHud.say(d.title(), Ui.GOLD, icon, d.description(), Chimes.STEP, false);
            });
        }
    }

    /** Something new in the Chronicle. */
    static void learned(Chronicle.Entry entry) {
        if (!on()) {
            Minecraft.getInstance().gui.toastManager().addToast(new ChronicleToast(entry));
            return;
        }
        note(Ui.text("chronicle.new"), entry.icon(), entry.title());
        TRIFLES.add(entry.title());
    }

    /** A talent, a quest that is paid, a weapon that is mastered. */
    static void news(Payloads.News news) {
        if (!on()) {
            Minecraft.getInstance().gui.toastManager().addToast(new NewsToast(news));
            return;
        }
        Component head = Ui.text("head." + news.kind());
        note(head, news.icon(), news.text());
        TaleHud.say(head, Ui.GOLD, news.icon(), news.text(), SoundEvent.createVariableRangeEvent(Identifier.parse(news.sound())), false);
    }

    // ---- time

    static void clear() {
        DIARY.clear();
        TRIFLES.clear();
        TIPS.clear();
        lives = -1;
        born = made = asked = false;
        fight = 10000;
        idle = 0;
        trifles = TRIFLES_EVERY;
        walked = 0;
        last = null;
    }

    static void tick(Minecraft mc, LocalPlayer player) {
        asked = mc.options.keyPlayerList.isDown() && mc.gui.screen() == null;
        if (mc.gui.screen() instanceof CreationScreen) made = true;
        if (mc.isPaused()) return;
        boolean now = Hero.of(player).born();
        // whoever has been here before is not new
        if (!now) lives = -1;
        else if (!born) {
            lives = made ? 0 : 20 * 60 * 30;
            // first only the world
            if (made) TaleHud.rest(160);
        }
        else if (mc.gui.screen() == null) lives++;
        born = now;
        fight = player.hurtTime > 0 && player.getLastDamageSource() != null && player.getLastDamageSource().getEntity() != null ? 0 : fight + 1;
        if (last != null && last.distanceToSqr(player.position()) < 9) walked += last.distanceTo(player.position());
        last = player.position();
        if (!on() || !here()) return;
        idle = TaleHud.silent() ? idle + 1 : 0;
        trifles++;
        if (idle < 100 || fight() || mc.gui.screen() != null) return;
        for (Iterator<Tip> it = TIPS.iterator(); it.hasNext(); ) {
            Tip tip = it.next();
            if (!tip.when.getAsBoolean()) continue;
            it.remove();
            TaleHud.say(tip.head, Ui.GOLD, tip.icon, tip.text, Chimes.PAGE, false);
            return;
        }
        if (!TRIFLES.isEmpty() && trifles > TRIFLES_EVERY && idle > 200 && !young()) {
            trifles = 0;
            int n = Math.min(3, TRIFLES.size());
            Component all = Component.literal(String.join(", ", TRIFLES.subList(0, n).stream().map(Component::getString).toList()));
            if (TRIFLES.size() > n) all = Ui.text("voice.more", all, TRIFLES.size() - n);
            TaleHud.say(Ui.text("chronicle.new"), Ui.GOLD, "minecraft:writable_book", all, null, false);
            TRIFLES.clear();
        }
    }

    /** A blow of one's own. */
    @SubscribeEvent
    public static void onBlow(net.neoforged.neoforge.event.entity.player.AttackEntityEvent event) {
        if (event.getEntity() == Minecraft.getInstance().player && event.getTarget() instanceof LivingEntity e && e.isAlive()) fight = 0;
    }
}
