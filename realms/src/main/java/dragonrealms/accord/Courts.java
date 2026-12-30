package dragonrealms.accord;

import dragonheroes.Chimes;
import dragonrealms.DragonRealms;
import dragonrealms.accord.Fortunes.Fortune;
import dragonrealms.accord.Fortunes.Journey;
import dragonrealms.build.Crowns;
import dragonrealms.build.Homes;
import dragonrealms.build.Neighbours;
import dragonrealms.crime.Law;
import dragonrealms.people.Arrivals;
import dragonrealms.people.Tidings;
import dragonrealms.realm.Livelihood;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import dragonrealms.roam.Parties;
import dragonrealms.roam.Purpose;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

/** What goes on between places: worked out once a day with a handful of numbers, whether somebody is there to see it or not. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Courts {
    private record Found(ServerLevel level, BlockPos by, List<Realm> places) {
    }

    /** days that are made up for after a long time away */
    private static final int BACK = 5;
    private static final int JOURNEYS = 8;
    private static final Queue<Found> FOUND = new ConcurrentLinkedQueue<>();
    /** somebody is looking for the neighbours of a place */
    private static boolean asking;

    private Courts() {
    }

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        Affairs.register(bus);
        ModLoadingContext.get().getActiveContainer().registerConfig(ModConfig.Type.LOCAL, AccordConfig.SPEC, "dragon_realms-accords.toml");
        Parties.outcome = Courts::outcome;
        Parties.welcome = Skirmishes::arrive;
        Links.leave = (level, from, purpose, souls) -> Parties.leave(level, from, purpose, souls) >= 0;
        Links.prosper = dragonrealms.build.Growth::prosper;
    }

    @SubscribeEvent
    static void onStop(ServerStoppedEvent event) {
        FOUND.clear();
        asking = false;
        Skirmishes.clear();
        Affairs.clear();
    }

    @SubscribeEvent
    static void onTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD && AccordConfig.LIVES.get()) dragonrealms.Safely.run("Accords", () -> tick(level));
    }

    private static void tick(ServerLevel level) {
        long time = level.getGameTime();
        if (time % 20 != 5) return;
        Skirmishes.tick(level);
        Fortunes all = Fortunes.of(level);
        for (Found found = FOUND.poll(); found != null; found = FOUND.poll()) if (found.level == level) {
            asking = false;
            Fortune by = all.at(found.by);
            if (by != null) by.asked = true;
            for (Realm realm : found.places) all.meet(realm, false);
            all.setDirty();
        }
        if (!all.journeys.isEmpty()) for (Journey j : List.copyOf(all.journeys)) if (time >= j.due) arrive(level, all, j, reaches(level, all, j), j.many);
        if (time % 100 != 45) return;
        look(level, all);
        int today = Heralds.day(level);
        if (all.day > today) {
            // the clock of this world has been turned back
            for (Fortune f : all.places()) {
                f.sent = Math.min(f.sent, today);
                f.raided = Math.min(f.raided, today);
            }
            Accords.of(level).rewind(all.day - today);
            all.setDirty();
        }
        if (all.day < 0 || all.day > today) all.day = today;
        for (int day = Math.max(all.day + 1, today - BACK); day <= today; day++) {
            all.day = day;
            all.setDirty();
            day(level, all, day);
        }
    }

    /** What the signs of a place point to: the closest capital, or in the capital itself its villages. */
    static List<Realm> signposts(Crowns.Near crown, Realm here) {
        return crown.capital() == null ? List.of() : crown.capital().centre().equals(here.centre()) ? crown.villages() : List.of(crown.capital());
    }

    /** New places, and whether what they had heard of is really there. */
    private static void look(ServerLevel level, Fortunes all) {
        for (Realm realm : Realms.of(level).all()) {
            Fortune f = all.meet(realm, true);
            if (f == null || f.asked || asking) continue;
            asking = true;
            BlockPos centre = realm.centre();
            Neighbours.around(level, centre, 2000, Fortunes.CLOSE, places -> FOUND.add(new Found(level, centre, places)));
        }
        for (Fortune f : List.copyOf(all.places())) if (f.met && level.getGameTime() % 1200 < 100) {
            var crown = Crowns.closest(level, f.realm.centre());
            if (crown != null) Fortunes.tell(level, signposts(crown, f.realm));
            if (crown != null && crown.capital() != null && Math.sqrt(crown.capital().centre().distSqr(f.realm.centre())) < Fortunes.REACH) all.meet(crown.capital(), false);
        }
        for (ServerPlayer player : level.players()) {
            for (Fortune f : List.copyOf(all.places())) if (!f.met && f.realm.centre().closerToCenterThan(new net.minecraft.world.phys.Vec3(player.getX(), f.realm.centre().getY(), player.getZ()), 30) && Realms.of(level).at(player.position()) == null && level.isLoaded(f.realm.centre()) && player.tickCount > 600) all.forget(f.realm.centre());
            // where somebody lives
            for (Fortune f : all.places()) if (!f.loved && f.met && (player.getRespawnConfig() != null && f.realm.contains(net.minecraft.world.phys.Vec3.atCenterOf(player.getRespawnConfig().respawnData().pos())) || Homes.of(level, player.getUUID()).stream().anyMatch(h -> h.realm().centre().equals(f.realm.centre())))) {
                f.loved = true;
                all.setDirty();
            }
        }
    }

    // ---- a day

    static void day(ServerLevel level, Fortunes all, int day) {
        Accords accords = Accords.of(level);
        RandomSource dice = level.getRandom();
        Set<Set<Fortune>> pairs = new LinkedHashSet<>();
        for (Fortune f : all.places()) for (Fortune n : all.close(f)) pairs.add(Set.of(f, n));
        for (Set<Fortune> pair : pairs) {
            var it = pair.iterator();
            Fortune a = it.next(), b = it.next();
            if (accords.age(a.realm, b.realm, day)) Heralds.tell(level, Heralds.text("truce.over", Heralds.name(a.realm), Heralds.name(b.realm)), 0xC8D8E8, null, a.realm, b.realm);
            if (accords.war(a.realm, b.realm) != null) Wars.day(level, all, a, b, day);
            else if (dice.nextInt(9) == 0) happens(level, all, a, b, day);
        }
        for (Fortune f : all.places()) {
            // what has not been brought is used up, and everybody finds a bit by themselves
            boolean war = accords.enemy(f.realm, all.places().stream().map(p -> p.realm).toList()) != null;
            for (int i = 0; i < 2; i++) f.stock[i] = Math.clamp(f.stock[i] + (f.stock[i] > 34 ? -4 - dice.nextInt(4) : dice.nextInt(5) - (war ? 4 : 1)), 0, 100);
            int goes = 34 + (f.stock[0] + f.stock[1]) / 4 + (int) all.close(f).stream().filter(n -> accords.between(f.realm, n.realm) >= Accords.FRIENDS).count() * 4 - (war ? 22 : 0);
            if (f.wealth != goes) f.richer(Integer.signum(goes - f.wealth) * (1 + dice.nextInt(2)));
            // who has something to spare finishes what was half built, also where nobody is there to see it
            if (f.step() > 2) Links.prosper.accept(level, f.realm);
            if (!war) trade(level, all, accords, f, day);
        }
    }

    /** Sends something to who needs it. */
    private static void trade(ServerLevel level, Fortunes all, Accords accords, Fortune f, int day) {
        if (day - f.sent < 2 || all.journeys.size() >= JOURNEYS || level.getRandom().nextInt(5) > 2) return;
        Fortune best = null;
        int most = 18;
        for (Fortune n : all.close(f)) {
            Accords.State state = accords.state(f.realm, n.realm);
            if (state == Accords.State.WAR || state == Accords.State.RIVAL) continue;
            int value = (n.stock(f.makes) == 50 ? 12 : (100 - n.stock(f.makes)) * 2 / 3) + (f.stock(n.makes) == 50 ? 4 : (100 - f.stock(n.makes)) / 3) + accords.between(f.realm, n.realm) / 5 - (int) (Fortunes.far(f, n) / 90) + level.getRandom().nextInt(16);
            if (value > most) {
                most = value;
                best = n;
            }
        }
        if (best == null) return;
        f.sent = day;
        send(level, f, best, Purpose.TRADE, 3, "");
        Heralds.tell(level, Heralds.text("caravan.leaves", Heralds.name(best.realm), f.makes.goods()), 0xD8C8A0, null, f.realm);
    }

    /** One of the things that make neighbours. */
    static void happens(ServerLevel level, Fortunes all, Fortune a, Fortune b, int day) {
        Accords accords = Accords.of(level);
        int v = accords.between(a.realm, b.realm);
        RandomSource dice = level.getRandom();
        List<Reason> fit = new ArrayList<>();
        Fortune poor = a.wealth <= b.wealth ? a : b, rich = poor == a ? b : a;
        if (v > -20) fit.addAll(List.of(Reason.FEAST, Reason.HUNT));
        if (v > 15) fit.addAll(List.of(Reason.GIFT, Reason.FEAST));
        if (v > 5 && poor.wealth < 34) fit.addAll(List.of(Reason.AID, Reason.AID));
        if (v > 35 && !a.realm.faith().hates(b.realm.faith())) fit.add(Reason.WEDDING);
        if (v < 30) fit.addAll(List.of(Reason.BORDER, Reason.TOLL));
        if (v < 5) fit.addAll(List.of(Reason.INSULT, Reason.THIEVES, Reason.BORDER));
        if (a.realm.faith().hates(b.realm.faith())) fit.addAll(List.of(Reason.FAITH, Reason.FAITH));
        Reason why = fit.get(dice.nextInt(fit.size()));
        if (why == Reason.AID) {
            send(level, rich, poor, Purpose.ENVOY, 3, "aid");
            return;
        }
        happened(level, all, a, b, why, "", day);
    }

    /** Remembers it, and tells what has become of the two if it is something else than before. */
    static void happened(ServerLevel level, Fortunes all, Fortune a, Fortune b, Reason why, String who, int day) {
        Accords accords = Accords.of(level);
        Accords.State before = accords.state(a.realm, b.realm);
        accords.happen(a.realm, b.realm, why, who, day);
        if (why.weight < 0 && accords.between(a.realm, b.realm) <= -48 && level.getRandom().nextInt(3) == 0 && Wars.ripe(all, accords, a, b, day)) {
            Wars.begin(level, a, b, why, day);
            return;
        }
        if (why == Reason.WEDDING) Arrivals.feast(level, a.realm);
        Accords.State now = accords.state(a.realm, b.realm);
        if (now == before || now == Accords.State.WAR || now == Accords.State.TRUCE) return;
        boolean better = now.ordinal() < before.ordinal();
        Heralds.news(level, better ? Tidings.Sort.ACCORD : Tidings.Sort.QUARREL, a.realm, b.realm, "", null);
        Heralds.tell(level, Heralds.text("now." + now.name().toLowerCase(java.util.Locale.ROOT), Heralds.name(a.realm), Heralds.name(b.realm), why.text(who)), now.color, null, a.realm, b.realm);
    }

    // ---- on the way

    static void send(ServerLevel level, Fortune from, Fortune to, Purpose purpose, int many, String what) {
        Fortunes all = Fortunes.of(level);
        int party = Parties.send(level, from.realm, to.realm, purpose, many);
        long now = level.getGameTime();
        // some three steps a second; and nobody waits for more than three days
        all.journeys.add(new Journey(party, from.realm.centre(), to.realm.centre(), purpose, many, now + (party >= 0 ? 72000 : 2400 + (long) (Fortunes.far(from, to) * 6)), what));
        all.setDirty();
    }

    private static boolean reaches(ServerLevel level, Fortunes all, Journey j) {
        double far = Math.sqrt(j.from.distSqr(j.to));
        return level.getRandom().nextFloat() > 0.1F + far / 20000F;
    }

    /** Those who were really out in the world have got there, or not. */
    private static void outcome(ServerLevel level, Realm from, Realm to, Purpose purpose, boolean arrived, int left) {
        Fortunes all = Fortunes.of(level);
        for (Journey j : all.journeys) if (j.party >= 0 && j.purpose == purpose && j.from.equals(from.centre()) && j.to.equals(to.centre())) {
            arrive(level, all, j, arrived, left);
            return;
        }
    }

    static void arrive(ServerLevel level, Fortunes all, Journey j, boolean arrived, int left) {
        if (!all.journeys.remove(j)) return;
        all.setDirty();
        Fortune from = all.at(j.from), to = all.at(j.to);
        if (from == null || to == null) return;
        int day = Heralds.day(level);
        if (!arrived) {
            from.richer(-2);
            if (j.purpose == Purpose.WAR) {
                Heralds.tell(level, Heralds.text("band.turns"), 0xC8D8E8, null, from.realm, to.realm);
                return;
            }
            Heralds.news(level, Tidings.Sort.STRAYED, from.realm, to.realm, "", null);
            Heralds.tell(level, Heralds.text("caravan.lost", Heralds.name(to.realm)), 0xF0A070, null, from.realm);
            Heralds.tell(level, Heralds.text("caravan.missed", Heralds.name(from.realm)), 0xF0A070, null, to.realm);
            if (Accords.of(level).between(from.realm, to.realm) < 10) Accords.of(level).happen(from.realm, to.realm, Reason.STRAYED, "", day);
            return;
        }
        switch (j.purpose) {
            case WAR -> {
                if (!Skirmishes.taken(from.realm, to.realm)) Wars.arrived(level, from, to, left);
            }
            case ENVOY -> {
                Reason why = j.what.equals("aid") ? Reason.AID : Reason.GIFT;
                if (why == Reason.AID) {
                    to.add(to.want(), 28);
                    to.richer(5);
                }
                happened(level, all, from, to, why, "", day);
                Arrivals.envoy(level, from.realm, to.realm, why == Reason.AID);
                Heralds.tell(level, Heralds.text(why == Reason.AID ? "envoy.aid" : "envoy.gift", Heralds.name(from.realm)), 0xC8E8B0, null, to.realm);
            }
            default -> {
                boolean tribute = j.what.equals("tribute");
                to.add(from.makes, 30);
                to.richer(tribute ? 4 : 2);
                if (!tribute) {
                    from.add(to.makes, 16);
                    from.richer(3);
                    happened(level, all, from, to, Reason.TRADE, "", day);
                }
                Heralds.news(level, Tidings.Sort.CARAVAN, from.realm, to.realm, "", null);
                Arrivals.caravan(level, from.realm, to.realm);
                Heralds.tell(level, Heralds.text(tribute ? "caravan.tribute" : "caravan.comes", Heralds.name(from.realm), from.makes.goods()), 0xFFE08A, Chimes.COINS, to.realm);
            }
        }
    }

    // ---- what others tell

    /** A place has been attacked. @param saved whether it was driven back */
    public static void raided(ServerLevel level, Realm realm, boolean saved) {
        Fortunes all = Fortunes.of(level);
        Fortune f = all.meet(realm, true);
        if (f == null) return;
        f.richer(saved ? 1 : -5);
        if (!saved) f.raided = Heralds.day(level);
        all.setDirty();
    }

    /** The soldiers of one faith have marched against a place: whoever has that faith near there is blamed for it. */
    public static void marched(ServerLevel level, Realm on, boolean driven) {
        Fortunes all = Fortunes.of(level);
        Fortune f = all.meet(on, true);
        if (f == null) return;
        f.richer(driven ? 2 : -4);
        all.close(f).stream().filter(n -> n.realm.faith().hates(on.faith())).findFirst().ifPresent(n -> happened(level, all, f, n, Reason.CRUSADE, "", Heralds.day(level)));
    }

    /** Some of those who lost everything look for shelter next door. */
    static void flee(ServerLevel level, Realm from) {
        Fortunes all = Fortunes.of(level);
        Fortune f = all.at(from.centre());
        if (f == null) return;
        Accords accords = Accords.of(level);
        for (Fortune n : all.close(f)) if (accords.war(f.realm, n.realm) == null && accords.between(f.realm, n.realm) > -20) {
            Arrivals.refugees(level, from, n.realm);
            return;
        }
    }

    /** A player has brought what a place was missing. @param by how much of it, 0 to 100 */
    static void aid(ServerPlayer player, Realm realm, Livelihood what, int by) {
        Fortunes all = Fortunes.of(player.level());
        Fortune f = all.meet(realm, true);
        if (f == null) return;
        f.add(what, by);
        f.richer(Math.max(1, by / 12));
        all.setDirty();
    }

    /** What a place thinks of a player its friends think a little too, and its enemies the other way round. Called by the law. */
    private static boolean echo;

    public static void echoes(ServerPlayer player, Realm realm, int more) {
        if (echo || Math.abs(more) < 5) return;
        ServerLevel level = player.level();
        if (level.dimension() != Level.OVERWORLD) return;
        Fortunes all = Fortunes.of(level);
        Fortune f = all.at(realm.centre());
        if (f == null) return;
        echo = true;
        try {
            Accords accords = Accords.of(level);
            for (Fortune n : all.close(f)) {
                if (!n.met) continue;
                int part = switch (accords.state(realm, n.realm)) {
                    case ALLY -> more / 3;
                    case FRIEND -> more / 5;
                    case WAR -> more > 0 ? -more / 4 : -more / 6;
                    default -> 0;
                };
                if (part != 0) Law.regard(player, n.realm, part, 60);
            }
        } finally {
            echo = false;
        }
    }

    /** The place whose band is on its way to this one, or null. */
    @Nullable
    public static Realm coming(ServerLevel level, Realm to) {
        Fortunes all = Fortunes.of(level);
        for (Journey j : all.journeys) if (j.purpose == Purpose.WAR && j.to.equals(to.centre())) {
            Fortune f = all.at(j.from);
            if (f != null) return f.realm;
        }
        return null;
    }

    @Nullable
    static Fortune fortune(ServerLevel level, Realm realm) {
        return Fortunes.of(level).at(realm.centre());
    }
}
