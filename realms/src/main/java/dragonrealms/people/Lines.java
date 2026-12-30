package dragonrealms.people;

import dragonheroes.Hero;
import dragonheroes.Race;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** What they have to say. */
final class Lines {
    private static final String KEY = "people.dragon_realms.";

    private Lines() {
    }

    static Component greeting(ServerPlayer player, Citizen who) {
        var dice = who.getRandom();
        int regard = Wares.regard(player, who), hour = Routine.hour(player.level());
        Hero hero = Hero.of(player);
        Race race = hero.born() ? hero.look().race() : Race.HUMAN;
        List<Component> all = new ArrayList<>();
        Component own = memory(player, who);
        if (own != null) return own;
        if (regard <= -30) return Said.pick(KEY + (who.job().fights ? "greet.enemy_guard" : "greet.enemy"), dice);
        // whoever has been stopped in the middle of something says so
        String at = moment(who);
        if (at != null && dice.nextInt(5) < 3) return Said.pick(KEY + "greet.at." + at, dice);
        if (regard >= 40) all.add(Said.pick(KEY + "greet.friend", dice));
        all.add(Said.pick(KEY + "greet." + who.job().id(), dice));
        all.add(Said.pick(KEY + "greet." + who.job().id(), dice));
        all.add(Said.pick(KEY + "greet.race." + who.race().id(), dice));
        all.add(Said.pick(KEY + "greet.faith." + who.faith().id(), dice));
        all.add(Said.pick(KEY + "greet." + (hour < 5000 || hour > 23000 ? "morning" : hour < 12000 ? "day" : "night"), dice));
        if (hero.born()) all.add(race == who.race() ? Component.translatable(KEY + "greet.kin", race.title()) : Component.translatable(KEY + "greet.stranger." + dice.nextInt(Math.max(1, Said.count(KEY + "greet.stranger"))), race.title()));
        return all.get(dice.nextInt(all.size()));
    }

    /** What they were at when somebody spoke to them, if it is something that shows; or null. */
    @org.jspecify.annotations.Nullable
    private static String moment(Citizen who) {
        Routine.Errand e = who.routine.errand();
        if (who.getHealth() < who.getMaxHealth() * 0.5F) return "hurt";
        if (e == null) return null;
        if (!e.load.isEmpty() && e.arrived < 0) return "load";
        if (e.bed != null) return "bed";
        if (who.town != null && who.town.wet() && ((ServerLevel) who.level()).canSeeSky(who.blockPosition().above())) return "rain";
        if (e.arrived < 0) return e.speed > 1.1 ? "hurry" : null;
        return switch (e.act) {
            case EAT -> "eat";
            case DRINK -> "drink";
            case DICE -> "dice";
            case LUTE -> "lute";
            case READ, WRITE -> "read";
            case PRAY -> "pray";
            case TALK, LISTEN -> e.partner != null || e.trades != null ? "talk" : null;
            case HAMMER, MINE, HOE, SWEEP, STIR, CARVE -> who.getRandom().nextBoolean() ? "work" : null;
            default -> null;
        };
    }

    /** What there is between the two, if there is something. */
    @org.jspecify.annotations.Nullable
    private static Component memory(ServerPlayer player, Citizen who) {
        Minds.Bond bond = Minds.known(player, who.soul());
        var dice = who.getRandom();
        String name = player.getGameProfile().name();
        int armour = player.getArmorValue(), gear = bond == null ? 0 : bond.gear;
        if (gear != armour) Minds.bond(player, who.soul()).gear = Math.max(1, armour);
        if (bond == null) return null;
        if (bond.deeds.containsKey(Deed.KILLED_FRIEND)) return Said.pick(KEY + "greet.killed", dice);
        if (bond.deeds.containsKey(Deed.BLACKMAIL) && bond.liking < 0) return Said.pick(KEY + "greet.blackmail", dice);
        if (bond.deeds.containsKey(Deed.ROBBED) && bond.liking < 0) return Said.pick(KEY + "greet.robbed", dice);
        if (bond.deeds.containsKey(Deed.HURT) && bond.liking < 0) return Said.pick(KEY + "greet.hurt", dice);
        if (bond.debt > 0 && Minds.day(player.level()) > bond.by) return Said.pick(KEY + "greet.debt", dice);
        if (dice.nextInt(4) == 0) {
            Component recall = Chat.recall(player, who);
            if (recall != null) return recall;
        }
        if (dice.nextInt(3) == 0) return null;
        List<Component> all = new ArrayList<>();
        java.util.Map<Integer, String> did = new java.util.HashMap<>();
        for (Deed deed : new Deed[]{Deed.DREAM, Deed.SAVED, Deed.HELPED, Deed.DEFENDED, Deed.GIFT, Deed.JOKE, Deed.KEPT_SECRET}) {
            int days = Minds.since(player, who, deed);
            // thanked once for each time, and not at every hello
            if (days < 0 || days > 12 || Minds.told(player, who, "did:" + deed + ":" + bond.deeds.get(deed))) continue;
            did.put(all.size(), "did:" + deed + ":" + bond.deeds.get(deed));
            String key = KEY + "greet.did." + deed.name().toLowerCase(java.util.Locale.ROOT);
            all.add(Component.translatable(key, Component.translatable(KEY + (days == 0 ? "ago.today" : days == 1 ? "ago.yesterday" : "ago.days"), days), name));
        }
        if (gear > 0 && armour > gear + 4) all.add(Said.pick(KEY + "see.gear", dice));
        Tidings.News feat = Tidings.of(player.level()).feat(player.level(), player.getUUID());
        if (feat != null && dice.nextInt(2) == 0) all.add(Component.translatable(KEY + "see.feat." + dice.nextInt(Math.max(1, Said.count(KEY + "see.feat"))), name, feat.what()));
        if (bond.liking >= 40) all.add(Component.translatable(KEY + "greet.close." + dice.nextInt(Math.max(1, Said.count(KEY + "greet.close"))), name));
        if (all.isEmpty()) return null;
        int one = did.isEmpty() ? dice.nextInt(all.size()) : did.keySet().iterator().next();
        if (did.containsKey(one)) Minds.tell(player, who, did.get(one));
        return all.get(one);
    }

    static Component rumour(ServerPlayer player, Citizen who) {
        Component hint = who.getRandom().nextInt(3) == 0 ? Hints.any(player, who) : null;
        return hint != null ? hint : Said.pick(KEY + "rumour." + who.job().id(), who.getRandom());
    }
}
