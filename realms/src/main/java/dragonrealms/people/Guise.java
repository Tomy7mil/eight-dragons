package dragonrealms.people;

import dragonheroes.Look;
import dragonheroes.Mix;
import dragonheroes.Race;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Names;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jspecify.annotations.Nullable;

import java.util.Random;

/**
 * All that tells one person from another, in one number and a seed: the game of everybody makes the same face, clothes and name out of it.
 *
 * @param livery colours of the guards of the place, the same for all of them
 * @param other  the second lineage of a chimera; the same as the first one for everybody else
 */
public record Guise(Job job, Race race, Faith faith, Kind kind, boolean woman, int shape, int main, int accent, int livery, long seed, Race other, Age age) {
    public static final Guise NOBODY = new Guise(Job.FARMER, Race.HUMAN, Faith.OLD, Kind.HAMLET, false, 0, 0, 0, 0, 0);

    /** A grown one of pure blood. */
    public Guise(Job job, Race race, Faith faith, Kind kind, boolean woman, int shape, int main, int accent, int livery, long seed) {
        this(job, race, faith, kind, woman, shape, main, accent, livery, seed, race, Age.ADULT);
    }

    /** Somebody new. */
    public static Guise born(Job job, Race race, Faith faith, Kind kind, long realm, long seed) {
        Random dice = new Random(seed * 0x9E3779B97F4A7C15L + 77);
        return new Guise(job, race, faith, kind, dice.nextFloat() < (job.fights ? 0.3F : 0.5F), dice.nextInt(Race.SHAPES), dice.nextInt(race.mains.length), dice.nextInt(race.accents.length), new Random(realm).nextInt(16), seed);
    }

    /**
     * Everything but the seed. The highest seven bits hold the third bit of the kind, the age and how far the second lineage is from the first one:
     * all of them 0 for those who were packed before there were children.
     */
    public int pack() {
        int races = Race.values().length, more = this.kind.ordinal() >> 2 | (this.age.ordinal() + Age.values().length * Math.floorMod(this.other.ordinal() - this.race.ordinal(), races)) << 1;
        return this.job.ordinal() | this.race.ordinal() << 4 | this.faith.ordinal() << 8 | (this.kind.ordinal() & 3) << 10 | (this.woman ? 1 : 0) << 12 | this.shape << 13 | this.main << 15 | this.accent << 18 | this.livery << 21 | more << 25;
    }

    public static Guise unpack(int p, long seed) {
        int races = Race.values().length, ages = Age.values().length, more = p >>> 25, race = (p >> 4 & 15) % races, kind = p >> 10 & 3 | (more & 1) << 2;
        return new Guise(Job.values()[(p & 15) % Job.values().length], Race.values()[race], Faith.values()[(p >> 8 & 3) % Faith.values().length], Kind.values()[Math.min(kind, Kind.values().length - 1)], (p >> 12 & 1) != 0,
                p >> 13 & 3, p >> 15 & 7, p >> 18 & 7, p >> 21 & 15, seed, Race.values()[(race + (more >> 1) / ages) % races], Age.values()[(more >> 1) % ages]);
    }

    // ---- the same one, but

    public Guise aged(Age age) {
        return new Guise(this.job, this.race, this.faith, this.kind, this.woman, this.shape, this.main, this.accent, this.livery, this.seed, this.other, age);
    }

    public Guise mixed(Race other) {
        return new Guise(this.job, this.race, this.faith, this.kind, this.woman, this.shape, this.main, this.accent, this.livery, this.seed, other, this.age);
    }

    public Guise dressed(Job job) {
        return new Guise(job, this.race, this.faith, this.kind, this.woman, this.shape, this.main, this.accent, this.livery, this.seed, this.other, this.age);
    }

    public Guise with(int shape, int main, int accent) {
        return new Guise(this.job, this.race, this.faith, this.kind, this.woman, shape, main, accent, this.livery, this.seed, this.other, this.age);
    }

    /** The blood; that of a chimera with the seed that says which trait comes from whom. */
    public Mix blood() {
        return new Mix(this.race, this.other, this.seed);
    }

    /**
     * The child of two people, who takes after them. Players say who they are with their {@link Look}: see {@link #of}.
     *
     * @param job the clothes: those of children are plain ones, whatever it says
     */
    public static Guise child(Guise mother, Guise father, Mix blood, boolean woman, Job job, Age age) {
        // colours and shapes of the parent of that lineage, if there is one
        Guise like = mother.race == blood.a() ? mother : father.race == blood.a() ? father : null;
        Random dice = new Random(blood.seed() * 0x9E3779B97F4A7C15L + 99);
        Race race = blood.a();
        int shape = like != null && dice.nextInt(3) > 0 ? like.shape : dice.nextInt(Race.SHAPES), main = like != null && dice.nextInt(5) > 0 ? like.main : dice.nextInt(race.mains.length),
                accent = like != null && dice.nextInt(3) > 0 ? like.accent : dice.nextInt(race.accents.length);
        return new Guise(job, race, mother.faith, mother.kind, woman, shape, main, accent, mother.livery, blood.seed(), blood.b(), age);
    }

    /** A player seen as one of the people, to have children who take after them. */
    public static Guise of(Look look, boolean woman, Faith faith, long seed) {
        return new Guise(Job.HUNTER, look.race(), faith, Kind.TOWN, woman, look.shape(), look.main(), look.accent(), 0, seed, look.blood().b(), Age.ADULT);
    }

    public String name() {
        return Names.person(this.race, this.woman, this.seed);
    }

    /** Trade and lineage as they are said of a man or of a woman. */
    public MutableComponent title() {
        return this.woman ? Component.translatable("job.dragon_realms." + this.job.id() + ".f") : this.job.title();
    }

    public MutableComponent people() {
        if (this.race != this.other) return this.blood().title();
        return this.woman ? Component.translatable("people.dragon_realms.race." + this.race.id() + ".f") : this.race.title();
    }

    /** What the lineage adds to the body, or null if it does not show: most humans, and the women of the dwarves, who have no beards. */
    @Nullable
    public Look look() {
        if (this.race != this.other) return new Look(this.race, this.shape, this.main, this.accent, this.blood(), 0);
        if (this.race == Race.HUMAN && (this.age.child() || this.dice(5) % 4 != 0) || this.race == Race.DWARF && (this.woman || this.age.child())) return null;
        return new Look(this.race, this.shape, this.main, this.accent);
    }

    /** A number of this person that never changes, another one for every question. */
    public int dice(int question) {
        long h = (this.seed ^ question * 0x9E3779B97F4A7C15L) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return (int) (h >>> 33);
    }

    /** Taller or shorter than the rest of the lineage, but never too tall for a door. */
    public float height() {
        // girls and boys grow alike
        float race = this.race == this.other ? this.race.scale : (this.race.scale + this.other.scale) / 2;
        if (this.age.child()) return Math.min(1.05F, race * (0.98F + this.dice(1) % 100 / 100F * 0.05F)) * this.age.height;
        return Math.min(1.07F, race * (this.woman ? 0.955F : 1) * (0.97F + this.dice(1) % 100 / 100F * 0.07F));
    }
}
