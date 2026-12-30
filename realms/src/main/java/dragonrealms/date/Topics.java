package dragonrealms.date;

import dragonrealms.bond.Dear;
import dragonrealms.bond.Soul;
import dragonrealms.bond.Tie;
import dragonrealms.people.Deed;
import dragonrealms.people.Minds;
import dragonrealms.people.Trait;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * What people talk about over a meal: out of their trade, their blood, their temper, and out of what they have lived with the player. Every question has three
 * answers, each in a tone of its own; and what one likes to hear, the other one cannot stand. The words are in tools/realm_art/lang_date.py.
 */
final class Topics {
    enum Tone {WARM, FUN, FRANK, BOLD, DEEP, PRAISE, MODEST}

    /** @param who "" for the one it is about, "kid" or "mate" for others at the table */
    record Topic(String id, Set<String> when, Tone[] tones, int weight, String who) {
        Component ask(Object... with) {
            return Story.text("t." + this.id + ".ask", with);
        }

        Component answer(int i, Object... with) {
            return Story.text("t." + this.id + "." + i, with);
        }

        Component reply(Object... with) {
            return Story.text("t." + this.id + ".r", with);
        }
    }

    private static final List<Topic> ALL = new ArrayList<>();
    /** of the last evenings of each player with each one: not the same again so soon */
    private static final Map<String, List<String>> LAST = new HashMap<>();

    static void forget() {
        LAST.clear();
    }

    private static void add(String id, String when, String tones, int weight) {
        String[] t = tones.split(" ");
        Set<String> all = new HashSet<>(List.of(when.isEmpty() ? new String[0] : when.split(" ")));
        String who = all.remove("kid") ? "kid" : all.remove("mate") ? "mate" : "";
        ALL.add(new Topic(id, all, new Tone[]{Tone.valueOf(t[0]), Tone.valueOf(t[1]), Tone.valueOf(t[2])}, weight, who));
    }

    static {
        // anybody
        add("road", "", "FRANK FUN DEEP", 2);
        add("fear", "", "FRANK BOLD FUN", 2);
        add("small", "", "FUN WARM BOLD", 2);
        add("treasure", "", "WARM BOLD FRANK", 2);
        add("food", "table", "PRAISE FRANK FUN", 2);
        add("home", "", "DEEP WARM FRANK", 2);
        add("hush", "", "MODEST FUN WARM", 2);
        add("sorrow", "deep", "FRANK DEEP MODEST", 2);
        add("tale", "", "BOLD MODEST FUN", 2);
        add("luck", "", "DEEP BOLD FUN", 1);
        // out of their trade
        for (String[] t : new String[][]{{"farmer", "MODEST PRAISE FUN"}, {"cook", "PRAISE FRANK WARM"}, {"merchant", "FRANK PRAISE FUN"}, {"smith", "PRAISE DEEP BOLD"}, {"miner", "DEEP WARM FUN"}, {"mage", "DEEP FUN FRANK"}, {"tamer", "WARM BOLD FUN"}, {"hunter", "MODEST BOLD DEEP"},
                {"priest", "DEEP FRANK MODEST"}, {"lord", "FRANK PRAISE WARM"}, {"beggar", "WARM DEEP FRANK"}, {"guard", "PRAISE FUN WARM"}, {"knight", "BOLD DEEP WARM"}}) add("job_" + t[0], "job:" + t[0], t[1], 5);
        // out of their blood
        for (String[] t : new String[][]{{"human", "WARM FUN DEEP"}, {"elf", "DEEP FUN WARM"}, {"dwarf", "BOLD FRANK PRAISE"}, {"orc", "BOLD WARM FUN"}, {"dragonborn", "FRANK BOLD PRAISE"}, {"feline", "FUN WARM MODEST"}, {"lycan", "WARM BOLD MODEST"}, {"tiefling", "FRANK WARM FUN"},
                {"triton", "DEEP FUN FRANK"}, {"fae", "FUN DEEP MODEST"}, {"revenant", "WARM FRANK DEEP"}, {"stonekin", "MODEST FUN DEEP"}}) add("race_" + t[0], "race:" + t[0], t[1], 5);
        // out of their temper
        add("is_brave", "is:brave", "BOLD FRANK WARM", 4);
        add("is_shy", "is:shy", "MODEST WARM FUN", 5);
        add("is_greedy", "is:greedy", "FUN FRANK PRAISE", 4);
        add("is_gossip", "is:gossip", "FUN MODEST FRANK", 4);
        add("is_curious", "is:curious", "BOLD DEEP FRANK", 4);
        add("is_cheerful", "is:cheerful", "FUN WARM MODEST", 4);
        add("is_grumpy", "is:grumpy", "FRANK FUN MODEST", 4);
        add("is_pious", "is:pious", "DEEP MODEST FRANK", 4);
        // what has been
        add("saved", "deed:saved", "MODEST WARM BOLD", 9);
        add("gifted", "mem:gift", "WARM FUN MODEST", 6);
        add("slain", "mem:slain", "MODEST BOLD FUN", 8);
        add("again", "past:supper", "WARM FUN FRANK", 6);
        add("waited", "past:stood", "FRANK WARM MODEST", 9);
        add("danced", "past:dance", "FUN WARM FRANK", 6);
        add("robbed", "deed:robbed", "FRANK WARM MODEST", 8);
        // for two
        add("first", "love deep", "WARM FUN FRANK", 6);
        add("late", "love deep", "BOLD MODEST WARM", 5);
        add("why", "love deep", "FRANK PRAISE DEEP", 5);
        add("danger", "love couple deep", "FRANK WARM BOLD", 6);
        add("old", "love couple deep", "WARM FUN DEEP", 6);
        add("habits", "love couple", "FUN FRANK WARM", 6);
        add("house", "love couple deep", "WARM BOLD FRANK", 5);
        // under the sky
        add("stars", "sky night", "DEEP FUN WARM", 9);
        add("sunset", "sky dusk", "DEEP WARM FRANK", 9);
        add("wind", "sky", "MODEST WARM FUN", 7);
        add("picnic", "blanket", "FUN WARM PRAISE", 8);
        add("ants", "blanket", "FUN BOLD WARM", 7);
        add("far", "open", "BOLD DEEP WARM", 5);
        // a family at the table
        add("kid_smell", "kid", "FUN FRANK WARM", 9);
        add("kid_dragon", "kid", "BOLD FUN MODEST", 9);
        add("kid_marry", "kid", "FUN FRANK WARM", 8);
        add("kid_greens", "kid", "WARM FUN FRANK", 8);
        add("mate_snores", "mate", "FUN MODEST WARM", 8);
        add("mate_met", "mate", "WARM FUN DEEP", 8);
    }

    static List<Topic> all() {
        return ALL;
    }

    /** What is so tonight: see the conditions of the topics. */
    static Set<String> facts(ServerPlayer player, Soul soul, boolean love, Venue venue, int hour, boolean kids, boolean mate) {
        Set<String> f = new HashSet<>();
        Tie tie = Dear.tie(player, soul.id);
        f.add("job:" + soul.guise.job().id());
        f.add("race:" + soul.guise.race().id());
        for (Trait t : soul.traits()) f.add("is:" + t.name().toLowerCase(java.util.Locale.ROOT));
        for (String m : soul.memories) f.add("mem:" + m.split(":")[0]);
        for (String p : tie.past) f.add("past:" + p.split(":")[0]);
        for (Deed d : new Deed[]{Deed.SAVED, Deed.ROBBED}) if (Minds.since(player, soul.id, d) >= 0) f.add("deed:" + d.name().toLowerCase(java.util.Locale.ROOT));
        if (love) f.add("love");
        if (love && tie.couple()) f.add("couple");
        switch (venue.sort) {
            case SKY -> f.add("sky");
            case BLANKET -> f.add("blanket");
            default -> f.add("table");
        }
        if (venue.ground()) f.add("open");
        f.add(hour > 13300 && hour < 22700 ? "night" : hour > 11000 ? "dusk" : "day");
        if (kids) f.add("kids");
        if (mate) f.add("mates");
        f.add("deep");
        return f;
    }

    /** So many for one evening, the light ones first. */
    static List<Topic> choose(ServerPlayer player, Soul soul, Set<String> facts, int many, Random dice) {
        String key = player.getUUID() + "/" + soul.id;
        List<String> last = LAST.computeIfAbsent(key, _ -> new ArrayList<>());
        Map<Topic, Double> worth = new HashMap<>();
        for (Topic t : ALL) {
            if (!facts.containsAll(t.when) || t.who.equals("kid") && !facts.contains("kids") || t.who.equals("mate") && !facts.contains("mates")) continue;
            // a table for friends is no place for that, and with children at it there is enough to laugh about
            worth.put(t, Math.pow(dice.nextDouble(), 1.0 / t.weight) - (last.contains(t.id) ? 1 : 0));
        }
        List<Topic> best = new ArrayList<>(worth.keySet());
        best.sort(java.util.Comparator.comparingDouble(t -> -worth.get(t)));
        List<Topic> out = new ArrayList<>(best.subList(0, Math.min(many, best.size())));
        Collections.shuffle(out, dice);
        out.sort(java.util.Comparator.comparingInt(t -> t.when.contains("deep") ? 1 : 0));
        for (Topic t : out) last.add(t.id);
        while (last.size() > 14) last.removeFirst();
        return out;
    }

    // ---- what they like to hear

    private static final Map<Trait, int[]> LIKES = new HashMap<>();

    static {
        // WARM FUN FRANK BOLD DEEP PRAISE MODEST
        LIKES.put(Trait.BRAVE, new int[]{0, 1, 1, 2, 0, 0, -1});
        LIKES.put(Trait.SHY, new int[]{1, 0, 0, -2, 1, -1, 2});
        LIKES.put(Trait.GREEDY, new int[]{0, 1, 0, 1, -1, 2, -1});
        LIKES.put(Trait.KIND, new int[]{2, 0, 0, -1, 1, 0, 1});
        LIKES.put(Trait.HONEST, new int[]{0, 0, 2, 0, 1, -2, 1});
        LIKES.put(Trait.GOSSIP, new int[]{0, 2, 1, 1, -1, 1, -2});
        LIKES.put(Trait.SUSPICIOUS, new int[]{0, -1, 2, 0, 0, -2, 1});
        LIKES.put(Trait.CURIOUS, new int[]{0, 0, 1, 1, 2, -1, 0});
        LIKES.put(Trait.CHEERFUL, new int[]{1, 2, 0, 0, -1, 1, 0});
        LIKES.put(Trait.GRUMPY, new int[]{0, -1, 2, 0, 0, -2, 1});
        LIKES.put(Trait.PIOUS, new int[]{1, -1, 0, -1, 2, 0, 1});
        LIKES.put(Trait.LAZY, new int[]{1, 1, 0, -2, 0, 1, 0});
    }

    /** Children laugh about other things than grown people. */
    static int childish(Tone tone) {
        return switch (tone) {
            case FUN, BOLD -> 4;
            case WARM, PRAISE -> 2;
            case FRANK -> 0;
            default -> -1;
        };
    }

    /** From -4, better not said, to 4. */
    static int taste(Soul soul, Tone tone) {
        int sum = 0;
        for (Trait t : soul.traits()) sum += LIKES.get(t)[tone.ordinal()];
        // who has no temper to speak of likes what is kind
        return sum + (tone == Tone.WARM ? 1 : 0);
    }
}
