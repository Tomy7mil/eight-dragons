package dragonrealms.saga;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.people.Guise;
import dragonrealms.people.Trait;
import dragonrealms.realm.Livelihood;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What one person has made of their life: level, crafts, knacks and what they own to work and fight with. It belongs to the soul and not to the body:
 * the same for a neighbour in the square, an adventurer in the woods and a companion of a player.
 */
public final class Saga {
    public static final int MOST = 60;
    /** places of the gear, the same as those of the companions: see {@link dragonrealms.bond.Soul} */
    public static final int GEAR = 7;
    /** days that are made up for at once when somebody has not been heard of for long */
    static final int DAYS = 40;

    public final long soul;
    int level = 1;
    float xp;
    /** what they have learnt of each craft, for ever growing */
    final Map<Craft, Float> learnt = new EnumMap<>(Craft.class);
    /** ranks by the name of the knack */
    final Map<String, Integer> knacks = new java.util.TreeMap<>();
    /** what they have got from others or made better: the rest is whatever their level can afford */
    final List<ItemStack> gear = new ArrayList<>();
    /** places of the gear that hold a present of a player, one bit each */
    int gifts;
    /** the last day that has been made up for, and what they have learnt since by doing things */
    int day = -1;
    float today;
    /** whether they choose their knacks by themselves: a player may do it for a companion */
    boolean free = true;
    /** no longer what the seed says of everybody: only these are kept */
    boolean own;
    /** what a player has asked them not to do, by its name: "knack:charge", "gift:feast", "relic:fire_belt", "own:roll" */
    final Set<String> off = new java.util.TreeSet<>();
    /** the craft that a player wants them to go for, or null for whatever suits them */
    @Nullable
    Craft way;

    // ---- worked out, not kept
    Guise guise = Guise.NOBODY;
    @Nullable
    Livelihood living;
    private final float[] boons = new float[Boon.values().length];
    private boolean counted;
    private final ItemStack[] usual = new ItemStack[GEAR];
    private int usualFor = -1;

    Saga(long soul) {
        this.soul = soul;
        for (int i = 0; i < GEAR; i++) this.gear.add(ItemStack.EMPTY);
    }

    public Guise guise() {
        return this.guise;
    }

    public int level() {
        return this.level;
    }

    /** from 0 to 1, how far to the next level */
    public float progress() {
        return this.level >= MOST ? 1 : Math.clamp(this.xp / need(this.level), 0, 1);
    }

    public static float need(int level) {
        return 20 + level * 9;
    }

    public float learnt(Craft craft) {
        return this.learnt.getOrDefault(craft, 0F);
    }

    /** How good they are at one craft, on the scale of the levels. */
    public int skill(Craft craft) {
        float left = this.learnt(craft);
        int level = 0;
        while (level < MOST && left >= need(level + 1) * 0.8F) left -= need(++level) * 0.8F;
        return level;
    }

    /** The craft that they know best. */
    public Craft calling() {
        Craft best = Craft.ROAD;
        for (Craft c : Craft.values()) if (this.learnt(c) > this.learnt(best)) best = c;
        return best;
    }

    /** How they fight if they must: the best of what they know, or what goes with their work. */
    public Craft arms() {
        Craft best = null;
        for (Craft c : Craft.values()) if (c.fights && this.learnt(c) > 0 && (best == null || this.learnt(c) > this.learnt(best))) best = c;
        Craft calling = this.calling();
        return best == null || this.learnt(best) < this.learnt(calling) * 0.25F ? calling : best;
    }

    public int rank(String knack) {
        return this.knacks.getOrDefault(knack, 0);
    }

    public int rank(Knack knack) {
        return this.rank(knack.id());
    }

    /** Points spent in a craft. */
    public int spent(Craft craft) {
        int n = 0;
        for (Knack k : Knack.values()) if (k.craft == craft) n += this.rank(k);
        return n;
    }

    /** Points that nobody has spent yet. One for each level. */
    public int points() {
        int n = this.level;
        for (Knack k : Knack.values()) n -= this.rank(k);
        return Math.max(0, n);
    }

    /** Whether one more rank of it can be learnt now, if there were a point. */
    public boolean open(Knack k) {
        if (this.rank(k) >= k.ranks) return false;
        if (k.crown() && this.spent(k.craft) < Knack.DEEP) return false;
        if (k.needs.isEmpty()) return true;
        for (Knack need : k.needs) if (this.rank(need) > 0) return true;
        return false;
    }

    /** Whether they may do that: they do, unless a player has asked them not to. */
    public boolean on(String what) {
        return this.off.isEmpty() || !this.off.contains(what);
    }

    @Nullable
    public Craft way() {
        return this.way;
    }

    /** What they would learn with the next point, or null if there is nothing left. Only a guess: what they do until then counts too. */
    @Nullable
    public Knack next() {
        return this.pick((this.level + 1) * 7 + 1);
    }

    /** They choose their knacks by themselves. */
    public boolean free() {
        return this.free;
    }

    void learn(Knack k) {
        this.knacks.merge(k.id(), 1, Integer::sum);
        this.counted = false;
    }

    void unlearn() {
        this.knacks.clear();
        this.counted = false;
    }

    /** What they fight or work with: a present or something better than usual, or else what somebody of their level, trade and lineage has. Not to be changed: {@link Sagas#equip}. */
    public ItemStack gear(int place) {
        ItemStack own = this.gear.get(place);
        return own.isEmpty() ? this.usual(place) : own;
    }

    /** What nobody has given to them. */
    ItemStack usual(int place) {
        int now = this.level * 64 + this.arms().ordinal();
        if (this.usualFor != now) {
            java.util.Arrays.fill(this.usual, null);
            this.usualFor = now;
        }
        if (this.usual[place] == null) this.usual[place] = Outfit.usual(this, place);
        return this.usual[place];
    }

    /** Whether they have got something of their own there. */
    public boolean owns(int place) {
        return !this.gear.get(place).isEmpty();
    }

    /** Whether a player has given them what they have there. */
    public boolean gift(int place) {
        return (this.gifts >> place & 1) != 0 && !this.gear.get(place).isEmpty();
    }

    /** All that the knacks give of one kind. */
    public float boon(Boon boon) {
        if (!this.counted) {
            this.counted = true;
            java.util.Arrays.fill(this.boons, 0);
            for (Knack knack : Knack.values()) if (knack.boon != null) this.boons[knack.boon.ordinal()] += this.rank(knack) * knack.each;
        }
        return this.boons[boon.ordinal()];
    }

    /** How one speaks of somebody of this level: beginner, seasoned, veteran, master, legend. */
    public MutableComponent title() {
        return title(this.level, this.guise.woman());
    }

    public static MutableComponent title(int level, boolean woman) {
        return Component.translatable("saga.dragon_realms.rank." + (level < 6 ? 0 : level < 14 ? 1 : level < 24 ? 2 : level < 35 ? 3 : level < 48 ? 4 : 5) + (woman ? ".f" : ""));
    }

    // ---- learning

    /** Not everybody can become a legend: from here on it takes them eight times as long. */
    public int ceiling() {
        int d = this.guise.dice(124) % 100;
        return Math.min(MOST, 14 + d * d * 46 / 9801 + (this.guise.job().fights ? 6 : 0));
    }

    /** @return whether they have reached a new level */
    boolean gain(Craft craft, float much) {
        this.learnt.merge(craft, much, Float::sum);
        if (this.level >= MOST) return false;
        this.xp += much;
        boolean up = false;
        while (this.level < MOST && this.xp >= need(this.level)) {
            this.xp -= need(this.level++);
            up = true;
        }
        if (up && this.free) this.choose();
        return up;
    }

    /** What the days since the last time have taught them: their trade, what they like to do, and now and then a fight. */
    boolean pass(int now) {
        if (this.day < 0 || now < this.day) {
            this.day = now;
            return false;
        }
        if (now == this.day) return false;
        int days = Math.min(DAYS, now - this.day);
        this.day = now;
        Craft main = trade(this.guise), second = second(this.guise);
        boolean up = false;
        for (int i = 0; i < days; i++) {
            // the less, the more they have done before the eyes of others
            float much = Math.max(0, (this.guise.job().fights ? 19 : 14) - this.today) * (this.level >= this.ceiling() ? 0.12F : 1);
            this.today = 0;
            if (much > 0) up |= this.gain((this.guise.dice(300 + i % 7) & 3) == 0 ? second : main, much);
        }
        return up;
    }

    /** What their trade teaches. */
    static Craft trade(Guise guise) {
        return switch (guise.job()) {
            case FARMER, COOK, TAMER -> Craft.LAND;
            case MERCHANT, LORD -> Craft.TRADE;
            case SMITH -> Craft.FORGE;
            case MINER -> Craft.MINING;
            case MAGE -> Craft.MAGIC;
            case HUNTER -> guise.dice(120) % 5 == 0 ? Craft.WOOD : Craft.BOW;
            case PRIEST -> Craft.FAITH;
            case BEGGAR -> Craft.SHADOW;
            case GUARD -> guise.dice(121) % 3 == 0 ? Craft.SHIELD : Craft.BLADE;
            case KNIGHT -> Craft.SHIELD;
        };
    }

    /** What they do besides: whatever they are like by nature. */
    static Craft second(Guise guise) {
        Craft main = trade(guise);
        if (guise.job().fights) return new Craft[]{Craft.SHIELD, Craft.BOW, Craft.BLADE, Craft.ROAD, Craft.FAITH}[guise.dice(122) % 5] == main ? Craft.BLADE : new Craft[]{Craft.SHIELD, Craft.BOW, Craft.BLADE, Craft.ROAD, Craft.FAITH}[guise.dice(122) % 5];
        Set<Trait> traits = Trait.of(guise);
        if (guise.dice(123) % 3 > 0) {
            if (traits.contains(Trait.BRAVE) && main != Craft.BLADE) return Craft.BLADE;
            if (traits.contains(Trait.PIOUS) && main != Craft.FAITH) return Craft.FAITH;
            if (traits.contains(Trait.GREEDY) && main != Craft.TRADE) return Craft.TRADE;
            if (traits.contains(Trait.CURIOUS) && main != Craft.MAGIC) return guise.dice(125) % 3 == 0 ? Craft.MAGIC : Craft.ROAD;
            if (traits.contains(Trait.SUSPICIOUS) && main != Craft.SHADOW) return Craft.SHADOW;
            if (traits.contains(Trait.SHY) && main != Craft.BOW) return Craft.BOW;
        }
        Craft any = Craft.values()[guise.dice(122) % Craft.values().length];
        return any == main ? Craft.ROAD : any;
    }

    /** Spends what there is to spend: on what they do most and what suits them, always in the same way for the same person. */
    void choose() {
        for (int left = this.points(); left > 0; left--) {
            Knack best = this.pick(this.level * 7 + left);
            if (best == null) return;
            this.learn(best);
        }
    }

    @Nullable
    private Knack pick(int turn) {
        Set<Trait> traits = Trait.of(this.guise);
        float most = 0, all = 1;
        for (Craft c : Craft.values()) all = Math.max(all, this.learnt(c));
        Knack best = null;
        for (Knack k : Knack.values()) {
            if (!this.open(k)) continue;
            float known = this.learnt(k.craft) / all;
            // work and war of the same life help each other: somebody who fights has little use for a better price
            float v = (0.04F + known) / (1 + 0.45F * this.rank(k)) * liking(k, traits) * (0.7F + this.guise.dice(200 + turn * 31 + k.ordinal()) % 60 / 100F);
            // whom a player has asked for something goes for it, whatever they have done before
            if (this.way == k.craft) v = v * 3 + 2 / (1 + 0.2F * this.rank(k));
            if (v > most) {
                most = v;
                best = k;
            }
        }
        return best;
    }

    private static float liking(Knack k, Set<Trait> traits) {
        float v = k.feat() ? 1.35F : 1;
        for (Trait t : traits) v *= switch (t) {
            case BRAVE -> k == Knack.CHARGE || k == Knack.TAUNT || k == Knack.BOLD || k == Knack.SWEEP ? 1.6F : k == Knack.SMOKE ? 0.4F : 1;
            case SHY -> k.boon == Boon.EVADE || k == Knack.SMOKE || k == Knack.WARD ? 1.6F : k == Knack.CHARGE || k == Knack.TAUNT ? 0.4F : 1;
            case GREEDY -> k.boon == Boon.PRICE || k.boon == Boon.YIELD ? 1.6F : 1;
            case KIND -> k.boon == Boon.HEAL || k == Knack.WARD || k == Knack.BLESSING || k == Knack.CIRCLE || k == Knack.BULWARK ? 1.7F : k == Knack.POISONER ? 0.3F : 1;
            case HONEST -> k == Knack.POISONER || k == Knack.STEP ? 0.4F : k.boon == Boon.MAKE || k.boon == Boon.BLOCK ? 1.3F : 1;
            case GOSSIP -> k.boon == Boon.CHARM || k == Knack.CONTACTS ? 1.5F : 1;
            case SUSPICIOUS -> k.boon == Boon.STEALTH || k.boon == Boon.CRIT ? 1.4F : 1;
            case CURIOUS -> k.boon == Boon.LEARN || k == Knack.NOVA || k == Knack.WAYFARER ? 1.5F : 1;
            case CHEERFUL -> k.boon == Boon.CHARM || k.boon == Boon.LEAD ? 1.5F : 1;
            case GRUMPY -> k == Knack.FLURRY || k == Knack.SMITE || k == Knack.BASH ? 1.4F : 1;
            case PIOUS -> k.craft == Craft.FAITH ? 1.5F : 1;
            case LAZY -> k.boon == Boon.MEND || k.boon == Boon.CARRY ? 1.4F : 1;
        };
        return v;
    }

    // ---- keeping

    private record More(int day, boolean free, int gifts, List<String> off, String way) {
        static final Codec<More> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("day", -1).forGetter(More::day), Codec.BOOL.optionalFieldOf("free", true).forGetter(More::free), Codec.INT.optionalFieldOf("gifts", 0).forGetter(More::gifts),
                Codec.STRING.listOf().optionalFieldOf("off", List.of()).forGetter(More::off), Codec.STRING.optionalFieldOf("way", "").forGetter(More::way)).apply(i, More::new));
    }

    static final Codec<Saga> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("soul").forGetter(s -> s.soul), Codec.INT.optionalFieldOf("level", 1).forGetter(s -> s.level), Codec.FLOAT.optionalFieldOf("xp", 0F).forGetter(s -> s.xp),
            Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("learnt", Map.of()).forGetter(s -> {
                Map<String, Float> all = new java.util.TreeMap<>();
                s.learnt.forEach((c, v) -> all.put(c.id(), v));
                return all;
            }), Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("knacks", Map.of()).forGetter(s -> s.knacks), ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("gear", List.of()).forGetter(s -> s.gear.stream().allMatch(ItemStack::isEmpty) ? List.of() : s.gear),
            More.CODEC.optionalFieldOf("more", new More(-1, true, 0, List.of(), "")).forGetter(s -> new More(s.day, s.free, s.gifts, List.copyOf(s.off), s.way == null ? "" : s.way.id()))).apply(i, (soul, level, xp, learnt, knacks, gear, more) -> {
        Saga s = new Saga(soul);
        s.level = Math.clamp(level, 1, MOST);
        s.xp = xp;
        learnt.forEach((c, v) -> s.learnt.put(Craft.byId(c), v));
        // what does not exist any more gives its points back
        knacks.forEach((k, r) -> {
            Knack knack = Knack.byId(k);
            if (knack != null) s.knacks.put(k, Math.clamp(r, 0, knack.ranks));
        });
        for (int k = 0; k < Math.min(GEAR, gear.size()); k++) s.gear.set(k, gear.get(k));
        s.day = more.day;
        s.free = more.free;
        s.gifts = more.gifts;
        s.off.addAll(more.off);
        s.way = more.way.isEmpty() ? null : Craft.byId(more.way);
        s.own = true;
        return s;
    }));

    /** The level that is usual for a trade in such a place: what the strength of guards is measured by. */
    public static int common(Guise guise) {
        return guise.job().fights ? 10 + Math.max(0, guise.kind().rank()) * 2 : 1;
    }

    /** What the seed says of somebody whom nobody has met yet: the same for the same person every time. */
    static Saga born(long soul, Guise guise, @Nullable Livelihood living) {
        Saga s = new Saga(soul);
        s.guise = guise;
        s.living = living;
        int d = guise.dice(120) % 100, base = guise.job().fights ? common(guise) - 2 : 1 + Math.max(0, guise.kind().rank());
        s.level = Math.clamp(base + (d * d * d) / (guise.job().fights ? 42000 : 48000), 1, Math.min(38, s.ceiling()));
        Craft main = trade(guise), second = second(guise);
        s.settle(1, main, second);
        // where everybody lives from it, one knows something about it
        Craft local = living == null ? null : local(living);
        if (local != null && local != main) s.learnt.merge(local, 20F + s.level * 4, Float::sum);
        s.choose();
        return s;
    }

    /** Has learnt what somebody of this level knows, from that level on. */
    void settle(int from, Craft main, Craft second) {
        for (int l = from; l < this.level; l++) this.learnt.merge(l % 4 == 0 ? second : main, need(l), Float::sum);
        if (this.learnt.isEmpty()) this.learnt.put(main, 5F);
    }

    static Craft local(Livelihood living) {
        return switch (living) {
            case FARMING, HERDING -> Craft.LAND;
            case LUMBER -> Craft.WOOD;
            case MINING -> Craft.MINING;
            case CRAFT -> Craft.FORGE;
            case TRADE -> Craft.TRADE;
            case HUNTING -> Craft.BOW;
            case HOLY -> Craft.FAITH;
            case ARMS -> Craft.BLADE;
            case ARCANE -> Craft.MAGIC;
        };
    }
}
