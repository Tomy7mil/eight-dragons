package dragonrealms.people;

import dragonrealms.accord.Accords;
import dragonrealms.accord.Courts;
import dragonrealms.accord.Fortunes;
import dragonrealms.realm.Realm;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What two neighbours have to say to each other: what has happened here, what there is too little of, who is away, how the other one is. One of them says it and the other one
 * answers it. Everything they speak of is so; and nobody within earshot hears the same matter twice in a day.
 */
final class Banter {
    private static final String KEY = "banter.dragon_realms.";

    /** @param with what goes into both lines: the first is always the name of the one who listens */
    private record Matter(String what, int weight, String once, Object... with) {
    }

    /** by player: what they have overheard today, and until when somebody is speaking */
    private static final Map<UUID, Map<String, Integer>> HEARD = new HashMap<>();
    private static final Map<UUID, Long> SPEAKS = new HashMap<>();

    private Banter() {
    }

    static void clear() {
        HEARD.clear();
        SPEAKS.clear();
    }

    /** @return whether they have begun to speak of something */
    static boolean about(ServerLevel level, Citizen one, Citizen two, ServerPlayer near) {
        long now = level.getGameTime(), until = SPEAKS.getOrDefault(near.getUUID(), 0L);
        if (one.town == null || now < until && until - now < 2000) return false;
        int day = Minds.day(level);
        Map<String, Integer> heard = HEARD.computeIfAbsent(near.getUUID(), _ -> new HashMap<>());
        heard.values().removeIf(d -> d != day);
        Matter best = null;
        double most = 0;
        for (Matter m : matters(level, one, two, near)) {
            if (heard.containsKey(m.once)) continue;
            double value = m.weight + one.getRandom().nextFloat() * 30;
            if (value > most) {
                most = value;
                best = m;
            }
        }
        if (best == null) return false;
        heard.put(best.once, day);
        SPEAKS.put(near.getUUID(), now + 340);
        Matter matter = best;
        Said.tell(one, Said.pick(KEY + matter.what, one.getRandom(), matter.with));
        dragonrealms.bond.Shows.after(66, () -> {
            if (!two.isAlive() || two.isRemoved() || !one.isAlive() || two.distanceToSqr(one) > 40 || two.fear.on() || two.fight.on() || two.visitor != null) return;
            Object[] with = matter.with.clone();
            with[0] = Report.name(one);
            Said.tell(two, Said.pick(KEY + matter.what + ".so", two.getRandom(), with));
            Voices.murmur(two);
        });
        return true;
    }

    private static List<Matter> matters(ServerLevel level, Citizen one, Citizen two, ServerPlayer near) {
        List<Matter> all = new ArrayList<>();
        Town town = one.town;
        Component you = Report.name(two), player = Component.literal(near.getGameProfile().name());
        Tidings.News news = one.mind.latest();
        if (news != null && level.getGameTime() - news.time() < 48000) {
            String sort = news.sort().name().toLowerCase(java.util.Locale.ROOT);
            // the first line is the news itself, which has its own texts
            all.add(new Matter("news", 70, "news:" + news.id(), you, news.line(one.getRandom())));
        }
        Realm enemy = Courts.coming(level, town.realm);
        if (enemy != null) all.add(new Matter("war", 80, "war", you, Tales.name(enemy)));
        else for (Realm r : Fortunes.neighbours(level, town.realm)) if (Accords.of(level).state(town.realm, r) == Accords.State.WAR) {
            all.add(new Matter("war", 60, "war", you, Tales.name(r)));
            break;
        }
        var fortune = town.fortune();
        if (fortune.stock(fortune.want()) < 30) all.add(new Matter("lack", 46, "lack", you, fortune.want().goods()));
        else if (fortune.step() >= 3) all.add(new Matter("plenty", 24, "plenty", you));
        if (town.feasts()) all.add(new Matter("feast", 50, "feast", you));
        else if (town.market()) all.add(new Matter("market", 40, "market", you));
        if (town.wet()) all.add(new Matter("rain", 40, "rain", you));
        if (two.getHealth() < two.getMaxHealth() * 0.7F) all.add(new Matter("hurt", 78, "hurt:" + two.soul(), you));
        Report.Aim did = two.routine.before();
        if (did != null) all.add(new Matter("did", 34, "did:" + two.soul(), you, did.me()));
        Dream dream = Kin.friends(one, two) ? Dreams.of(level, two) : null;
        if (dream != null) all.add(new Matter("dream." + (Dreams.progress(level, two) > 60 ? "near" : "far"), 42, "dream:" + two.soul(), you));
        // what they think of the one who stands there and listens
        int like = Minds.own(near, one.soul());
        if (like >= 25) all.add(new Matter("player.good", 48, "player", you, player));
        else if (like <= -15) all.add(new Matter("player.bad", 60, "player", you, player));
        else if (Minds.known(near, one.soul()) == null && Minds.known(near, two.soul()) == null) all.add(new Matter("player.new", 38, "player", you, player));
        if (near.getHealth() < near.getMaxHealth() * 0.4F) all.add(new Matter("player.hurt", 74, "player.hurt", you, player));
        long spouse = Minds.spouse(one);
        if (spouse != 0 && spouse != two.soul() && town.guise(spouse) instanceof Guise g && Fates.away(level, spouse)) all.add(new Matter("gone", 64, "gone:" + spouse, you, Component.literal(g.name().split(" ")[0])));
        return all;
    }
}
