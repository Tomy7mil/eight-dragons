package dragonheroes.tale;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dragonheroes.DragonHeroes;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.fml.ModList;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The story that leads through all the mods, as it is written: chapters, missions and scenes come from story.json (made by tools/hero_art/story.py). */
public final class Story {
    /** One thing that has to be true, and how much of it there has to be. */
    public record Need(String kind, String what, int most) {
        static Need of(String need) {
            int colon = need.indexOf(':');
            String kind = colon < 0 ? need : need.substring(0, colon), what = need.substring(colon + 1);
            int most = 1;
            switch (kind) {
                case "level" -> most = Integer.parseInt(what);
                case "used" -> most = 2;
                case "did" -> {
                    most = Integer.parseInt(what.substring(what.lastIndexOf(':') + 1));
                    what = what.substring(0, what.lastIndexOf(':'));
                }
                case "known", "at" -> {
                    int second = what.indexOf(':');
                    if (Character.isDigit(what.charAt(0))) {
                        most = Integer.parseInt(what.substring(0, second));
                        what = what.substring(second + 1);
                        if (kind.equals("known")) kind = "many";
                    }
                }
                default -> {
                }
            }
            return new Need(kind, what, most);
        }
    }

    /**
     * @param guide  what one is led to: see {@link Finder}
     * @param was    the step of the old way that was the same: whoever did it is not paid again
     * @param own    something that everybody has to do with their own hands: it does not count for the others
     * @param side   along the way, never asked for
     * @param recipe an item: how it is made is shown
     * @param say    who speaks when it begins, and when it is done
     */
    public record Mission(String id, String chapter, String icon, int level, List<Need> needs, List<String> rewards, int runes, String guide, String was, boolean own, boolean side, boolean danger, String recipe, String scene, List<String> say, List<String> done) {
        public String key(String part) {
            return "tale." + DragonHeroes.ID + "." + this.id + "." + part;
        }

        public MutableComponent title() {
            return Component.translatable(this.key("title"));
        }

        /** The one thing that is counted, or null if it is done or not. */
        @Nullable
        public Need counted() {
            return this.needs.size() == 1 && this.needs.getFirst().most > 1 ? this.needs.getFirst() : null;
        }
    }

    /** @param waits a chapter that came late: whoever has begun that one already, and has not finished it, goes on with it first */
    public record Chapter(String id, String icon, List<String> rewards, int lines, String waits, List<Mission> missions) {
        public MutableComponent text(String part) {
            return Component.translatable("tale." + DragonHeroes.ID + ".chapter." + this.id + "." + part);
        }

        public List<Mission> main() {
            return this.missions.stream().filter(m -> !m.side).toList();
        }
    }

    /** @param to the node that follows @param act what choosing it does, or empty */
    public record Choice(String to, String act) {
    }

    /** @param by the name of a count that says which of several texts it is, or empty; with +1 behind it, the first text is for those who have none of it */
    public record Node(String by, List<Choice> choices) {
    }

    /** @param where in which world, or empty for the one with the villages */
    public record Scene(String id, String who, String where, Map<String, Node> nodes) {
    }

    private static final List<Chapter> CHAPTERS = new ArrayList<>();
    private static final Map<String, Mission> MISSIONS = new LinkedHashMap<>();
    private static final Map<String, Scene> SCENES = new LinkedHashMap<>();
    /** kinds of what is counted, and those of them that only count for whoever does them */
    static final Set<String> KINDS = new HashSet<>(), OWN = new HashSet<>();

    static {
        try (var in = new InputStreamReader(Story.class.getResourceAsStream("/assets/dragon_heroes/story.json"), StandardCharsets.UTF_8)) {
            JsonObject all = JsonParser.parseReader(in).getAsJsonObject();
            Map<String, List<Mission>> of = new LinkedHashMap<>();
            for (JsonElement e : all.getAsJsonArray("missions")) {
                JsonObject o = e.getAsJsonObject();
                // what belongs to a mod that is not here
                if (o.has("mod") && !ModList.get().isLoaded(string(o, "mod"))) continue;
                List<Need> needs = java.util.Arrays.stream(string(o, "need").split("&")).map(Need::of).toList();
                Mission m = new Mission(string(o, "id"), string(o, "chapter"), string(o, "icon"), o.get("level").getAsInt(), needs, strings(o, "rewards"), o.get("runes").getAsInt(), string(o, "guide"), string(o, "was"), o.has("own"), o.has("side"), o.has("danger"),
                        string(o, "recipe"), string(o, "scene"), strings(o, "say"), strings(o, "done"));
                MISSIONS.put(m.id, m);
                of.computeIfAbsent(m.chapter, _ -> new ArrayList<>()).add(m);
                for (Need n : needs) if (n.kind.equals("did")) {
                    KINDS.add(n.what);
                    if (m.own) OWN.add(n.what);
                }
            }
            for (JsonElement e : all.getAsJsonArray("chapters")) {
                JsonObject o = e.getAsJsonObject();
                List<Mission> missions = of.get(string(o, "id"));
                if (missions != null && missions.stream().anyMatch(m -> !m.side)) CHAPTERS.add(new Chapter(string(o, "id"), string(o, "icon"), strings(o, "rewards"), o.get("lines").getAsInt(), string(o, "waits"), List.copyOf(missions)));
            }
            for (JsonElement e : all.getAsJsonArray("scenes")) {
                JsonObject o = e.getAsJsonObject();
                Map<String, Node> nodes = new LinkedHashMap<>();
                for (var entry : o.getAsJsonObject("nodes").entrySet()) {
                    JsonObject n = entry.getValue().getAsJsonObject();
                    List<Choice> choices = new ArrayList<>();
                    if (n.has("choices")) for (JsonElement c : n.getAsJsonArray("choices")) choices.add(new Choice(string(c.getAsJsonObject(), "to"), string(c.getAsJsonObject(), "do")));
                    nodes.put(entry.getKey(), new Node(string(n, "by"), List.copyOf(choices)));
                }
                SCENES.put(string(o, "id"), new Scene(string(o, "id"), string(o, "who"), string(o, "where"), nodes));
            }
        } catch (IOException e) {
            throw new IllegalStateException("No story", e);
        }
    }

    private Story() {
    }

    private static String string(JsonObject o, String key) {
        return o.has(key) ? o.get(key).getAsString() : "";
    }

    private static List<String> strings(JsonObject o, String key) {
        List<String> all = new ArrayList<>();
        if (o.has(key)) for (JsonElement e : (JsonArray) o.get(key)) all.add(e.getAsString());
        return List.copyOf(all);
    }

    public static List<Chapter> chapters() {
        return CHAPTERS;
    }

    public static Iterable<Mission> missions() {
        return MISSIONS.values();
    }

    @Nullable
    public static Mission mission(String id) {
        return MISSIONS.get(id);
    }

    @Nullable
    public static Chapter chapter(String id) {
        for (Chapter c : CHAPTERS) if (c.id.equals(id)) return c;
        return null;
    }

    @Nullable
    public static Scene scene(String id) {
        return SCENES.get(id);
    }

    /** What is to be done now: what the player has chosen, or else the first thing of the story that is neither done nor left for later. Null at the end. */
    @Nullable
    public static Mission now(Tale tale) {
        Mission chosen = MISSIONS.get(tale.follow());
        if (chosen != null && !tale.done().contains(chosen.id)) return chosen;
        Mission later = null;
        for (Chapter c : CHAPTERS) for (Mission m : c.missions) {
            if (m.side || tale.done().contains(m.id) || tale.aside().contains(m.id)) continue;
            if (!waits(c, tale)) return m;
            if (later == null) later = m;
        }
        return later;
    }

    private static boolean waits(Chapter c, Tale tale) {
        Chapter other = c.waits.isEmpty() ? null : chapter(c.waits);
        return other != null && !tale.told().contains(c.id) && tale.told().contains(other.id) && other.main().stream().anyMatch(m -> !tale.done().contains(m.id) && !tale.aside().contains(m.id));
    }

    /** Whether the end has been told. */
    public static boolean over(Tale tale) {
        return !CHAPTERS.isEmpty() && tale.done().contains(CHAPTERS.getLast().main().getLast().id);
    }

    /** A text in which {key.name} stands for the key that the player has for it. Only on the client. */
    public static MutableComponent words(String key) {
        String raw = Language.getInstance().getOrDefault(key);
        if (raw.indexOf('{') < 0) return Component.literal(raw);
        MutableComponent all = Component.empty();
        int at = 0;
        for (int open = raw.indexOf('{'); open >= 0; open = raw.indexOf('{', at)) {
            int close = raw.indexOf('}', open);
            if (close < 0) break;
            all.append(raw.substring(at, open)).append(Component.keybind(raw.substring(open + 1, close)).withColor(0xFFE08A));
            at = close + 1;
        }
        return all.append(raw.substring(at));
    }

    public static MutableComponent gui(String key, Object... with) {
        return Component.translatable("gui." + DragonHeroes.ID + ".tale." + key, with);
    }

    /** The name of whoever speaks: c, l, m, a or n. */
    public static MutableComponent speaker(String who) {
        return Component.translatable("tale." + DragonHeroes.ID + ".who." + switch (who) {
            case "c" -> "casilda";
            case "l" -> "lope";
            case "m" -> "margin";
            case "a" -> "anselmo";
            default -> "nobody";
        });
    }

    public static int color(String who) {
        return switch (who) {
            case "c" -> 0xFFE8C878;
            case "l" -> 0xFF9AD88A;
            case "m", "a" -> 0xFF9AC8E8;
            default -> 0xFFB8AE9C;
        };
    }
}
