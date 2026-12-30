package dragonheroes.client;

import dragonheroes.Chimes;
import dragonheroes.Config;
import dragonheroes.Growth;
import dragonheroes.mixin.client.ToastsAccessor;
import dragonheroes.tale.Aim;
import dragonheroes.tale.News;
import dragonheroes.tale.Story;
import dragonheroes.tale.Tale;
import dragonheroes.tale.Tales;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The story on the screen: a small card at the right with what is to be done, on which those of the story also speak, and the moments in which a chapter begins or ends.
 * It waits while a screen is open or something bites, so nobody misses a word for having the hands full.
 */
public final class TaleHud {
    private static final int WIDE = 132, WORDS = 0, DONE = 1, NOTE = 2, OPEN = 3, END = 4, SAY = 5, CALL = 6, VOICE = 7;

    /** @param head what is written first, in the colour, or null @param icon an item @param ticks how long it can be read @param until a mission: once it is done nobody needs to hear this any more */
    private record Card(int kind, @Nullable Component head, int color, String icon, Component text, int ticks, @Nullable SoundEvent sound, String until) {
        Card(int kind, @Nullable Component head, int color, String icon, Component text, int ticks, @Nullable SoundEvent sound) {
            this(kind, head, color, icon, text, ticks, sound, "");
        }
    }

    private static final Deque<Card> QUEUE = new ArrayDeque<>();
    private static final Map<String, ItemStack> ICONS = new HashMap<>();
    @Nullable
    private static Card now;
    private static int age, waits, calm, fresh, lastCount = -1, rest, lastKind;
    private static String lastMission = "";
    private static float top = 36, there;
    /** down to where the corner on the right was taken in the last picture */
    private static int low;
    /** set by whoever has a panel in the same corner: where it ends, or anything up to 56 if it does not show */
    public static java.util.function.IntSupplier above = () -> 0;
    static Aim aim = Aim.NOTHING;
    static News.Page page = new News.Page("", List.of(), List.of());

    private TaleHud() {
    }

    static ItemStack icon(String id) {
        return ICONS.computeIfAbsent(id, Growth::thing);
    }

    static void clear() {
        QUEUE.clear();
        ICONS.clear();
        now = null;
        age = waits = calm = fresh = rest = lastKind = 0;
        lastCount = -1;
        lastMission = "";
        there = 0;
        aim = Aim.NOTHING;
        page = new News.Page("", List.of(), List.of());
    }

    // ---- news

    /** Something that is not of the story. What is urgent goes before everything else. */
    static void say(@Nullable Component head, int color, String icon, Component text, @Nullable SoundEvent sound, boolean urgent) {
        Card card = new Card(urgent ? CALL : SAY, head, color, icon, text, 70 + Math.round(text.getString().length() * 1.5F), sound);
        if (!urgent) {
            QUEUE.add(card);
            return;
        }
        // whoever is speaking begins again afterwards
        if (now != null && now.kind != CALL && !moment(now)) {
            if (now.kind != VOICE && age < now.ticks / 2) QUEUE.addFirst(now);
            now = null;
        }
        List<Card> calls = new java.util.ArrayList<>();
        while (!QUEUE.isEmpty() && QUEUE.peek().kind == CALL) calls.add(QUEUE.poll());
        QUEUE.addFirst(card);
        for (int i = calls.size() - 1; i >= 0; i--) QUEUE.addFirst(calls.get(i));
    }

    /** Somebody speaks who is not before the eyes: only the last word counts, and only for a moment. */
    static void voice(Component name, Component said) {
        QUEUE.removeIf(c -> c.kind == VOICE);
        Card card = new Card(VOICE, name, 0xFFE9DEC4, "minecraft:feather", said, 40 + said.getString().length(), null);
        if (now == null && QUEUE.isEmpty() || now != null && now.kind == VOICE) {
            now = Quiet.here() && !Quiet.fight() ? card : null;
            age = 0;
        }
    }

    /** Nothing is told and nothing waits. */
    static boolean silent() {
        return now == null && QUEUE.isEmpty();
    }

    static boolean speechless() {
        return now == null;
    }

    static void rest(int ticks) {
        rest = Math.min(rest, -ticks);
    }

    /** How long it is quiet before the next one. */
    private static int gap(Card next) {
        if (!Quiet.on() || next.kind == CALL) return 6;
        if (next.kind == WORDS && lastKind == WORDS || next.kind == WORDS && lastKind == DONE) return 14;
        return Quiet.young() ? 130 : 60;
    }

    static void hear(News news) {
        for (News.Bit bit : news.bits()) {
            Story.Mission m = Story.mission(bit.what());
            Story.Chapter c = Story.chapter(bit.what());
            switch (bit.kind()) {
                case News.DONE -> {
                    // nobody has to be told that they have just chosen who they are
                    if (m == null || m.id().equals("birth") && Quiet.on()) break;
                    Component text = bit.n() > 0 ? Component.literal("+").append(Story.gui("runes", bit.n())) : Component.empty();
                    if (!bit.by().isEmpty()) text = Component.empty().append(text).append(bit.n() > 0 ? " · " : "").append(Story.gui("by", bit.by()));
                    QUEUE.add(new Card(DONE, m.title(), Ui.GOOD, m.icon(), text, 64, Chimes.STEP));
                    speak(m, "done", m.done());
                }
                case News.SUM -> {
                    List<String> names = Arrays.stream(bit.what().split(",")).map(Story::mission).filter(java.util.Objects::nonNull).map(x -> x.title().getString()).toList();
                    String some = String.join(", ", names.subList(0, Math.min(5, names.size())));
                    Component text = Component.empty().append(names.size() > 5 ? Story.gui("sum.more", some, names.size() - 5) : Component.literal(some)).append(bit.n() > 0 ? Component.literal("  +").append(Story.gui("runes", bit.n())).withColor(0xFFE08A) : Component.empty());
                    QUEUE.add(new Card(NOTE, bit.by().isEmpty() ? Story.gui("complete") : Story.gui("by", bit.by()), Ui.GOOD, "minecraft:writable_book", text, 170, Chimes.STEP));
                }
                case News.KNOWN -> QUEUE.add(new Card(NOTE, Story.gui("title"), Ui.GOLD, "minecraft:writable_book", Story.gui("recognised", bit.n(), c == null ? "" : c.text("title")), 220, Chimes.PAGE));
                case News.AHEAD -> QUEUE.add(new Card(NOTE, Story.gui("title"), Ui.GOLD, "minecraft:writable_book", Story.gui("catch.news", bit.by(), ClientHeroes.CHRONICLE.getTranslatedKeyMessage()), 200, Chimes.PAGE));
                case News.OFFER -> {
                    Quiet.note(Story.gui("question"), "minecraft:writable_book", Story.gui("offer", ClientHeroes.CHRONICLE.getTranslatedKeyMessage()));
                    QUEUE.add(new Card(NOTE, Story.gui("question"), Ui.GOLD, "minecraft:writable_book", Story.gui("offer", ClientHeroes.CHRONICLE.getTranslatedKeyMessage()), 240, Chimes.PAGE));
                }
                case News.END -> {
                    if (c != null) QUEUE.add(new Card(END, c.text("number"), Ui.GOLD, c.id(), c.text("end"), 120, c == Story.chapters().getLast() ? Chimes.HYMN : Chimes.MASTER));
                }
                case News.OPEN -> {
                    if (c != null) QUEUE.add(new Card(OPEN, c.text("number"), Ui.GOLD, c.id(), c.text("title"), 90 + 36 * c.lines(), Chimes.CHAPTER));
                }
                case News.FRESH -> {
                    if (m != null) speak(m, "say", m.say());
                }
                default -> {
                }
            }
        }
        // whoever is far behind does not have to read a whole book
        while (QUEUE.size() > 14) QUEUE.removeFirst();
    }

    private static void speak(Story.Mission m, String part, List<String> who) {
        for (int i = 0; i < who.size(); i++) {
            Component text = Story.words(m.key(part + "." + i));
            Quiet.note(Story.speaker(who.get(i)), face(who.get(i)), text);
            QUEUE.add(new Card(WORDS, Story.speaker(who.get(i)), Story.color(who.get(i)), face(who.get(i)), text, 50 + Math.round(text.getString().length() * 1.45F), Chimes.PAGE, part.equals("say") && !m.id().equals("birth") ? m.id() : ""));
        }
    }

    private static String face(String who) {
        return switch (who) {
            case "c" -> "minecraft:feather";
            case "l" -> "minecraft:map";
            case "m", "a" -> "minecraft:clock";
            default -> "minecraft:book";
        };
    }

    // ---- time

    static void tick(Minecraft mc, LocalPlayer player) {
        if (mc.isPaused()) return;
        boolean near = false;
        if (player.tickCount % 10 == 0 && now == null && !QUEUE.isEmpty() && moment(QUEUE.peek())) near = !mc.level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(10, 5, 10), e -> e instanceof Enemy && e.isAlive()).isEmpty();
        calm = player.hurtTime > 0 || near || mc.gui.screen() != null || !player.isAlive() || player.isSleeping() ? 0 : calm + 1;
        if (mc.gui.screen() != null || !player.isAlive()) return;
        Tale tale = Tale.of(player);
        Story.Mission m = tale.state() == Tale.ON ? Story.now(tale) : null;
        int count = m == null || m.counted() == null ? 0 : Tales.have(player, m.counted());
        String id = m == null ? "" : m.id();
        if (!id.equals(lastMission) || count != lastCount) {
            fresh = 240;
            // it is told first, and only then written down
            lastMission = id;
            lastCount = count;
        } else if (fresh > 0 && (!Quiet.on() || now == null && QUEUE.isEmpty() && Quiet.here())) fresh--;
        if (now != null && ++age > now.ticks) {
            lastKind = now.kind;
            now = null;
            rest = Math.min(rest, 0);
        }
        if (now == null) rest++;
        if (now == null && !QUEUE.isEmpty() && !(Quiet.on() && Quiet.dread.getAsBoolean())) {
            // one thing after the other, and not a word while one is fighting for one's life
            if (rest < gap(QUEUE.peek()) || !Quiet.here() || Quiet.on() && Quiet.fight() && QUEUE.peek().kind != CALL && ++waits < 900) return;
            // a title waits for a quiet moment, but not for ever
            boolean toasts = !((ToastsAccessor) mc.gui.toastManager()).dragonheroes$visible().isEmpty();
            if (moment(QUEUE.peek()) ? (calm < 25 || toasts) && ++waits < 900 : toasts && ++waits < 160) return;
            now = QUEUE.poll();
            age = waits = 0;
            if (tale.done().contains(now.until)) {
                now = null;
                return;
            }
            if (hidden() && now.kind < OPEN) {
                now = null;
                return;
            }
            if (now.sound != null) mc.getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(now.sound), 1, now.kind == WORDS ? 0.35F : 0.8F));
        }
    }

    private static boolean moment(Card card) {
        return card.kind == OPEN || card.kind == END;
    }

    private static boolean hidden() {
        return Config.TALE.get() == 2;
    }

    /** Shows it or hides it. */
    static void toggle(int to) {
        Config.TALE.set(to);
        Config.SPEC.save();
        fresh = 240;
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() == null) mc.gui.hud.setOverlayMessage(Story.gui(to == 2 ? "hides" : "shows", ClientHeroes.TALE.getTranslatedKeyMessage()).withColor(0xE8C878), false);
    }

    // ---- drawing

    static void render(GuiGraphicsExtractor g, Minecraft mc) {
        LocalPlayer player = mc.player;
        low = 0;
        float partial = mc.isPaused() ? 1 : mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        if (now != null && moment(now)) {
            // it stands still behind a window, and goes on afterwards
            if (mc.gui.screen() == null) title(g, now, age + partial);
            return;
        }
        // below the effects, which have the corner
        boolean bad = false;
        for (var e : player.getActiveEffects()) if (e.showIcon() && !e.getEffect().value().isBeneficial()) bad = true;
        int over = above.getAsInt();
        boolean narrow = over > 56;
        top += ((narrow ? over + 6 : bad ? 56 : 36) - top) * 0.15F;
        Tale tale = Tale.of(player);
        // what has been done is told first, once the hands are free
        if (mc.gui.screen() != null && now == null && !QUEUE.isEmpty()) return;
        boolean words = now != null && (!hidden() || now.kind > END);
        Story.Mission m = tale.state() == Tale.ON ? Story.now(tale) : null;
        boolean shows = words || m != null && !hidden() && (Config.TALE.get() == 0 || Quiet.here() && fresh > 0 && now == null && QUEUE.isEmpty() && !Quiet.fight() || Quiet.asked());
        there = Math.clamp(there + (shows ? 0.12F : -0.12F), 0, 1);
        carded = there > 0.02F && !words && m != null;
        if (there <= 0.02F) return;
        float slide = (1 - there) * (1 - there) * (WIDE + 10);
        g.pose().pushMatrix();
        g.pose().translate(slide, 0);
        int x = g.guiWidth() - 5 - WIDE, y = Math.round(top);
        if (words) {
            // the runes and the abilities have the corner below: rather over the panel of the outing for a moment than over them
            int high = now.text.getString().isEmpty() ? 14 : 14 + 8 * mc.font.split(now.text, Math.round((WIDE - 5) / Ui.SMALL)).size(), low = Math.max(36, g.guiHeight() - 62 - high);
            if (y > low) g.fill(x - 3, low - 3, x + WIDE, low + high, 0xD8140E0A);
            card(g, mc, now, age + partial, x, Math.min(y, low));
        }
        else if (m != null && narrow) {
            // with a question of the outing below it there is no room left: it comes back afterwards
            if (y + 12 <= g.guiHeight() - 62) {
                // the outing is what one does now: only its name
                back(g, x, y, 9, 0xFFB08A48);
                small(g, m.icon(), x - 1, y - 1);
                Ui.fittedLeft(g, m.title(), x + 12, y + 1.5F, WIDE - 16, Ui.GOLD);
            }
        } else if (m != null) mission(g, mc, player, tale, m, x, y);
        g.pose().popMatrix();
    }

    private static void back(GuiGraphicsExtractor g, int x, int y, int h, int color) {
        low = y + h + 2;
        g.fillGradient(x - 3, y - 3, x + WIDE, y + h + 2, 0xB4140E0A, 0x86140E0A);
        g.fill(x + WIDE, y - 3, x + WIDE + 1, y + h + 2, color);
    }

    private static void small(GuiGraphicsExtractor g, String icon, float x, float y) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(0.62F, 0.62F);
        g.fakeItem(icon(icon), 0, 0);
        g.pose().popMatrix();
    }

    private static void card(GuiGraphicsExtractor g, Minecraft mc, Card c, float age, int x, int y) {
        int room = WIDE - 5;
        List<FormattedCharSequence> lines = mc.font.split(c.text, Math.round(room / Ui.SMALL));
        boolean none = c.text.getString().isEmpty();
        back(g, x, y, 12 + (none ? 0 : lines.size() * 8), c.color);
        small(g, c.icon, x - 1, y - 1);
        if (c.head != null) Ui.fittedLeft(g, c.kind == DONE ? Component.literal("✔ ").append(c.head) : c.head, x + 12, y + 1.5F, WIDE - 16, c.color);
        if (none) return;
        // it is written while one looks at it
        int[] left = {c.kind == WORDS ? Math.round(age * 2.2F) : 9999};
        for (int i = 0; i < lines.size() && left[0] > 0; i++) {
            FormattedCharSequence line = lines.get(i);
            FormattedCharSequence part = sink -> line.accept((at, style, code) -> left[0]-- > 0 && sink.accept(at, style, code));
            int before = left[0];
            Ui.scaled(g, part, x, y + 12 + i * 8, Ui.SMALL, c.kind == DONE ? 0xFFFFE08A : Ui.PALE);
            int[] n = {0};
            line.accept((_, _, _) -> {
                n[0]++;
                return true;
            });
            left[0] = before - n[0];
        }
    }

    private static void mission(GuiGraphicsExtractor g, Minecraft mc, LocalPlayer player, Tale tale, Story.Mission m, int x, int y) {
        int room = WIDE - 5;
        Component goal = Story.words(m.key("goal"));
        List<FormattedCharSequence> lines = mc.font.split(goal, Math.round(room / Ui.SMALL));
        int shown = Math.min(3, lines.size());
        Story.Need counted = m.counted();
        Component way = way(player, m);
        // what is not a direction may take two lines
        List<FormattedCharSequence> said = way != null && aim.at().equals(net.minecraft.core.BlockPos.ZERO) ? mc.font.split(way, Math.round(room / Ui.SMALL)) : List.of();
        back(g, x, y, 12 + shown * 8 + (counted != null ? 8 : 0) + (said.isEmpty() ? way != null ? 10 : 0 : 2 + said.size() * 8), fresh > 200 ? 0xFFFFF0C0 : 0xFFB08A48);
        small(g, m.icon(), x - 1, y - 1);
        Ui.fittedLeft(g, m.title(), x + 12, y + 1.5F, WIDE - 16, m.side() ? 0xFF9AD88A : Ui.GOLD);
        int at = y + 12;
        for (int i = 0; i < shown; i++, at += 8) Ui.scaled(g, lines.get(i), x, at, Ui.SMALL, Ui.PALE);
        if (counted != null) {
            int have = Tales.have(player, counted);
            Component n = Component.literal(have + " / " + counted.most());
            Ui.bar(g, x, at + 1, room - 28, 5, have / (float) counted.most(), 0xC89A4A);
            Ui.smallRight(g, n, x + room, at, 0xFFFFE08A);
            at += 8;
        }
        for (int i = 0; i < said.size(); i++) Ui.scaled(g, said.get(i), x, at + 2 + i * 8, Ui.SMALL, Ui.DIM);
        if (way != null && said.isEmpty()) {
            boolean arrow = aim.state() == Aim.FOUND || aim.state() == Aim.COMING && !aim.at().equals(net.minecraft.core.BlockPos.ZERO);
            double dx = aim.at().getX() + 0.5 - player.getX(), dz = aim.at().getZ() + 0.5 - player.getZ();
            arrow &= Math.hypot(dx, dz) > 4;
            if (arrow) {
                g.pose().pushMatrix();
                g.pose().translate(x + 5, at + 5);
                g.pose().rotate((float) (Mth.atan2(dz, dx) - Math.toRadians(player.getYRot() + 180)));
                Ui.picture(g, Ui.RIGHT, -5, -5, 10, 10, 0xFFFFE08A);
                g.pose().popMatrix();
            }
            Ui.fittedLeft(g, way, x + (arrow ? 13 : 0), at + 2, room - (arrow ? 13 : 0), arrow ? 0xFFFFE08A : Ui.DIM);
        }
    }

    /** Down to where the story takes the corner on the right, for whoever has something to show below it; 0 if it is free. */
    public static int bottom() {
        return low;
    }

    /** Where the story leads to now, for the maps, or null. */
    public static net.minecraft.core.@Nullable BlockPos goal(String world) {
        return aim.state() == Aim.FOUND && aim.place().equals(world) ? aim.at() : null;
    }

    /** Where the story leads to while its card is away: the arrow must not go with it. */
    public record Lead(double x, double z, Component what) {
    }

    /** That, if whoever plays wants to be led and it is in this world and not here already; or null. */
    public static @Nullable Lead lead(LocalPlayer player) {
        Tale tale = Tale.of(player);
        Story.Mission m = tale.state() == Tale.ON ? Story.now(tale) : null;
        if (m == null || carded || !dragonheroes.tale.Finder.leads(tale) || !aim.mission().equals(m.id()) || aim.state() != Aim.FOUND && aim.state() != Aim.COMING || aim.at().equals(net.minecraft.core.BlockPos.ZERO)) return null;
        if (!aim.place().isEmpty() && !aim.place().equals(player.level().dimension().identifier().toString())) return null;
        double x = aim.at().getX() + 0.5, z = aim.at().getZ() + 0.5, far = Math.hypot(x - player.getX(), z - player.getZ());
        Component what = far < (aim.name().startsWith("structure.") ? 14 : 5) ? null : way(player, m);
        return what == null ? null : new Lead(x, z, what);
    }

    /** whether the card of the mission, with an arrow of its own, is on the screen */
    private static boolean carded;

    /** Where it leads to, in words, or null if nowhere. */
    @Nullable
    static Component way(LocalPlayer player, Story.Mission m) {
        if (!aim.mission().equals(m.id())) return null;
        return switch (aim.state()) {
            case Aim.LOOKING -> Story.gui("looking");
            case Aim.NOWHERE -> Story.gui("nowhere");
            case Aim.ELSEWHERE -> Story.gui("elsewhere." + aim.name());
            case Aim.BY_DAY -> Story.gui("coming.day");
            case Aim.FOUND, Aim.COMING -> {
                if (aim.at().equals(net.minecraft.core.BlockPos.ZERO)) yield Story.gui("coming");
                double far = Math.hypot(aim.at().getX() + 0.5 - player.getX(), aim.at().getZ() + 0.5 - player.getZ());
                Component where = far < (aim.name().startsWith("structure.") ? 14 : 4) ? Story.gui("here") : Story.gui("far", Math.round(far));
                Component name = name(aim.name());
                yield name == null ? where : Component.empty().append(where).append(" · ").append(name);
            }
            default -> null;
        };
    }

    @Nullable
    static Component name(String name) {
        if (name.isEmpty()) return null;
        // the people of the story: the server does not know in which language they are read
        if (name.startsWith("tale.")) return Component.translatable(name);
        if (!name.startsWith("structure.")) return Component.literal(name);
        if (Language.getInstance().has(name)) return Component.translatable(name);
        // the people have names for the places that the mods did not name
        String people = "people.dragon_realms.place." + name.substring("structure.".length());
        return Language.getInstance().has(people) ? Component.translatable(people) : null;
    }

    /** The name of a chapter across the screen. */
    private static void title(GuiGraphicsExtractor g, Card c, float age) {
        Story.Chapter chapter = Story.chapter(c.icon);
        if (chapter == null) return;
        float show = Math.clamp(Math.min(age / 14, (c.ticks - age) / 16), 0F, 1F);
        int w = g.guiWidth(), h = g.guiHeight(), alpha = Math.round(255 * show);
        if (alpha < 8) return;
        int band = Math.round(h * 0.085F * show);
        g.fill(0, 0, w, band, 0xE0080506);
        g.fillGradient(0, band, w, Math.round(h * 0.46F), Math.round(150 * show) << 24 | 0x080506, 0x00080506);
        boolean end = c.kind == END;
        float y = h * 0.135F;
        // the last one is the end of everything
        boolean last = end && chapter == Story.chapters().getLast();
        Component head = last ? Story.gui("finished") : end ? Component.empty().append(c.head).append(" · ").append(Story.gui("chapter.end")) : c.head;
        Ui.smallCentered(g, head, w / 2F, y, alpha << 24 | 0xC8B890);
        Component name = last ? chapter.main().getLast().title() : chapter.text("title");
        float size = Math.min(2.3F, (w - 40F) / Math.max(1, Minecraft.getInstance().font.width(Ui.serif(name))));
        Ui.title(g, name, w / 2F, y + 10, size, alpha << 24 | Ui.GOLD & 0xFFFFFF);
        Ui.picture(g, Ui.DIVIDER, w / 2 - 80, Math.round(y + 10 + 10 * size), 160, 7, alpha << 24 | 0xFFFFFF);
        y += 21 + 10 * size;
        for (int i = 0; i < (end ? 1 : chapter.lines()); i++) {
            float part = Math.clamp((age - 26 - i * 30) / 14, 0F, 1F) * show;
            int a = Math.round(255 * part);
            if (a > 8) Ui.scaled(g, (end ? chapter.text("end") : chapter.text("line." + i)).getVisualOrderText(), w / 2F - Minecraft.getInstance().font.width(end ? chapter.text("end") : chapter.text("line." + i)) * 0.45F, y + i * 11, 0.9F, a << 24 | 0xF4ECD8);
        }
    }
}
