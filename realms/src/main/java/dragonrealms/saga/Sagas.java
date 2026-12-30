package dragonrealms.saga;

import com.mojang.serialization.Codec;
import dragonrealms.DragonRealms;
import dragonrealms.bond.Companion;
import dragonrealms.bond.Soul;
import dragonrealms.people.Citizen;
import dragonrealms.people.Guise;
import dragonrealms.people.Minds;
import dragonrealms.realm.Livelihood;
import dragonrealms.realm.Realm;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The lives of everybody, one list for the whole world. Only those who are no longer as their seed made them are kept; the rest are worked out whenever somebody asks,
 * and so is what the days have taught them: nobody ever goes through all of them.
 */
public final class Sagas extends SavedData {
    private static final Codec<Sagas> CODEC = Saga.CODEC.listOf().xmap(Sagas::new, s -> List.copyOf(s.kept.values()));
    private static final SavedDataType<Sagas> TYPE = new SavedDataType<>(DragonRealms.id("sagas"), Sagas::new, CODEC, null);
    private static final int SEEN = 768;

    private final Map<Long, Saga> kept = new HashMap<>();
    /** the last ones who were asked for and are not worth keeping yet */
    private final Map<Long, Saga> seen = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Saga> eldest) {
            return this.size() > SEEN;
        }
    };
    /** today, as the clock of the world says; and when it was looked at */
    private int day;
    private int looked = -1;

    private Sagas() {
    }

    private Sagas(List<Saga> all) {
        for (Saga s : all) this.kept.put(s.soul, s);
    }

    public static Sagas of(MinecraftServer server) {
        Sagas all = server.overworld().getDataStorage().computeIfAbsent(TYPE);
        if (all.looked != server.getTickCount()) {
            all.looked = server.getTickCount();
            all.day = Minds.day(server.overworld());
        }
        return all;
    }

    int day() {
        return this.day;
    }

    /** Never null. To look at only: whatever changes it is in here. */
    public Saga of(long soul, Guise guise) {
        return this.of(soul, guise, null);
    }

    /** @param realm where they live, if it is known: it shows in what they have learnt */
    public Saga of(long soul, Guise guise, @Nullable Realm realm) {
        Saga s = this.kept.get(soul);
        if (s != null) {
            s.guise = guise;
            if (s.living == null && realm != null) s.living = Livelihood.of(realm);
            if (s.day != this.day) {
                s.pass(this.day);
                this.setDirty();
            }
            return s;
        }
        s = this.seen.get(soul);
        if (s == null || s.living == null && realm != null) {
            s = Saga.born(soul, guise, realm == null ? null : Livelihood.of(realm));
            s.day = Math.max(0, this.day - Saga.DAYS);
            this.seen.put(soul, s);
        }
        s.guise = guise;
        if (s.day != this.day) s.pass(this.day);
        return s;
    }

    public static Saga of(Citizen who) {
        if (!(who.level() instanceof ServerLevel level)) return Saga.born(who.soul(), who.guise(), null);
        if (who instanceof Companion mate && mate.bond() != null) return of(level.getServer(), mate.bond());
        return of(level.getServer()).of(who.soul(), who.guise(), who.realm());
    }

    /** The same for somebody who goes with a player or walks the roads. What they had learnt before there were sagas is taken over the first time. */
    public static Saga of(MinecraftServer server, Soul soul) {
        Sagas all = of(server);
        if (!soul.told) {
            soul.told = true;
            if (soul.level > 1 || soul.xp > 0) all.raise(soul.id, soul.guise, soul.level, Math.clamp(soul.xp / (10F + soul.level * 6), 0, 0.99F));
        }
        return all.of(soul.id, soul.guise, soul.realm);
    }

    private Saga keep(long soul, Guise guise) {
        Saga s = this.of(soul, guise);
        if (!s.own) {
            s.own = true;
            this.seen.remove(soul);
            this.kept.put(soul, s);
        }
        this.setDirty();
        return s;
    }

    /** They are at least of that level: for those who had one before there were sagas, and for who gives their best beside a hero. @param share how far to the next one */
    public void raise(long soul, Guise guise, int level, float share) {
        Saga s = this.keep(soul, guise);
        if (s.level > level || s.level == level && s.progress() >= share) return;
        int from = s.level;
        s.level = Math.clamp(level, 1, Saga.MOST);
        s.xp = Saga.need(s.level) * share;
        s.settle(from, Saga.trade(guise), Saga.second(guise));
        if (s.free) s.choose();
    }

    /** For commands: exactly that level, with everything chosen again. */
    public void set(long soul, Guise guise, int level) {
        Saga s = this.keep(soul, guise);
        s.level = Math.clamp(level, 1, Saga.MOST);
        s.xp = 0;
        s.learnt.clear();
        s.unlearn();
        s.settle(1, Saga.trade(guise), Saga.second(guise));
        if (s.free) s.choose();
    }

    /** Somebody has done something that teaches: 20 is a small thing, 60 a good one, 150 a great one. @return whether they have reached a new level */
    public boolean earn(long soul, Guise guise, Craft craft, float xp) {
        if (xp <= 0 || soul == 0) return false;
        Saga s = this.keep(soul, guise);
        s.today += xp;
        return s.gain(craft, xp * (1 + s.boon(Boon.LEARN)) * (s.level > s.ceiling() + 4 ? 0.35F : 1));
    }

    public static boolean earn(Citizen who, Craft craft, float xp) {
        if (!(who.level() instanceof ServerLevel level) || who.soul() == 0 || who.guise().age().child()) return false;
        boolean up = who instanceof Companion mate && mate.bond() != null ? earn(level.getServer(), mate.bond(), craft, xp) : of(level.getServer()).earn(who.soul(), who.guise(), craft, xp);
        if (up) who.grown();
        return up;
    }

    /** The small things of every day: they only count for those of whom something is kept already. For the rest it is in what the days teach anyway. */
    public static void practise(Citizen who, Craft craft, float xp) {
        if (who.level() instanceof ServerLevel && who.saga().own) earn(who, craft, xp);
    }

    public static boolean earn(MinecraftServer server, Soul soul, Craft craft, float xp) {
        of(server, soul);
        return of(server).earn(soul.id, soul.guise, craft, xp);
    }

    /** They have something better, or it has worn out. */
    public void equip(long soul, Guise guise, int place, ItemStack stack) {
        this.equip(soul, guise, place, stack, false);
    }

    /** @param gift from a player: whoever finds them dead gets it back */
    public void equip(long soul, Guise guise, int place, ItemStack stack, boolean gift) {
        Saga s = this.keep(soul, guise);
        s.gear.set(place, stack.copy());
        s.gifts = gift && !stack.isEmpty() ? s.gifts | 1 << place : s.gifts & ~(1 << place);
    }

    /** One more rank of a knack, chosen by a player. @return whether it was possible */
    boolean learn(long soul, Guise guise, Knack knack) {
        Saga s = this.keep(soul, guise);
        if (s.points() < 1 || !s.open(knack)) return false;
        s.learn(knack);
        return true;
    }

    /** Whether they choose by themselves from now on. */
    void free(long soul, Guise guise, boolean on) {
        Saga s = this.keep(soul, guise);
        s.free = on;
        if (on) s.choose();
    }

    /** The craft that they are to go for, or null for whatever suits them. They choose by themselves within it. */
    void way(long soul, Guise guise, @Nullable Craft way) {
        Saga s = this.keep(soul, guise);
        s.way = way;
        s.free = true;
        s.choose();
    }

    /** Whether they do that from now on. */
    void allow(long soul, Guise guise, String what, boolean on) {
        Saga s = this.keep(soul, guise);
        if (on) s.off.remove(what);
        else if (s.off.size() < 64) s.off.add(what);
    }

    /** All points back, to choose again. */
    void unlearn(long soul, Guise guise) {
        Saga s = this.keep(soul, guise);
        s.unlearn();
        // with a way to go they go it at once; by hand it is for the player to say
        if (s.free) s.choose();
    }

    /** Nothing is left of somebody who has died: whoever comes to live there is somebody else. */
    public void forget(long soul) {
        this.seen.remove(soul);
        if (this.kept.remove(soul) != null) this.setDirty();
    }

    /** What players have given to somebody, to be found with them. */
    public static List<ItemStack> presents(Citizen who) {
        if (!(who.level() instanceof ServerLevel level)) return List.of();
        Saga s = of(level.getServer()).kept.get(who.soul());
        if (s == null || s.gifts == 0) return List.of();
        List<ItemStack> all = new java.util.ArrayList<>();
        for (int i = 0; i < Saga.GEAR; i++) if (s.gift(i)) all.add(s.gear.get(i).copy());
        return all;
    }
}
