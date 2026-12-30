package dragonrealms.bond;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.people.Age;
import net.minecraft.core.UUIDUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Where a child comes from and how it is growing up. */
public final class Birth {
    static final Codec<Birth> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("day").forGetter(b -> b.day), UUIDUtil.STRING_CODEC.listOf().optionalFieldOf("parents", List.of()).forGetter(b -> b.parents), Codec.LONG.listOf().optionalFieldOf("kin", List.of()).forGetter(b -> b.kin),
            Codec.STRING.xmap(s -> {
                for (Age a : Age.values()) if (a.id().equals(s)) return a;
                return Age.ADULT;
            }, Age::id).fieldOf("age").forGetter(b -> b.age), Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("lessons", Map.of()).forGetter(b -> b.lessons), Codec.BOOL.optionalFieldOf("adopted", false).forGetter(b -> b.adopted),
            Codec.INT.optionalFieldOf("taught", -1).forGetter(b -> b.taught), Codec.INT.optionalFieldOf("joy", 50).forGetter(b -> b.joy), Codec.INT.optionalFieldOf("told", -1).forGetter(b -> b.told), Codec.BOOL.optionalFieldOf("named", false).forGetter(b -> b.named), Codec.INT.optionalFieldOf("times", 0).forGetter(b -> b.times), Codec.INT.optionalFieldOf("watched", 0).forGetter(b -> b.watched),
            UUIDUtil.STRING_CODEC.optionalFieldOf("nest").forGetter(b -> java.util.Optional.ofNullable(b.nest))).apply(i, Birth::new));

    /** the day of the world on which it was born */
    public int day;
    /** the players who are its parents, and the souls of those who are not players */
    public final List<UUID> parents;
    public final List<Long> kin;
    public Age age;
    /** what it has learnt, by the name of the lesson */
    public final Map<String, Integer> lessons;
    public final boolean adopted;
    /** the last day with a lesson, and with something to tell or to give */
    public int taught, told;
    /** how happy it is, 0 to 100 */
    public int joy;
    /** the parents have chosen a name already */
    public boolean named;
    /** how often it was taught on that last day, and how often it learnt something by watching */
    public int times, watched;
    /** the parent in whose basket it sleeps, see {@link Nest}, or null */
    @org.jspecify.annotations.Nullable
    public UUID nest;

    private Birth(int day, List<UUID> parents, List<Long> kin, Age age, Map<String, Integer> lessons, boolean adopted, int taught, int joy, int told, boolean named, int times, int watched, java.util.Optional<UUID> nest) {
        this.day = day;
        this.parents = new ArrayList<>(parents);
        this.kin = new ArrayList<>(kin);
        this.age = age;
        this.lessons = new HashMap<>(lessons);
        this.adopted = adopted;
        this.taught = taught;
        this.joy = joy;
        this.told = told;
        this.named = named;
        this.times = times;
        this.watched = watched;
        this.nest = nest.orElse(null);
    }

    Birth(int day, List<UUID> parents, List<Long> kin, Age age, boolean adopted) {
        this(day, parents, kin, age, Map.of(), adopted, -1, 60, -1, false, 0, 0, java.util.Optional.empty());
    }

    public boolean grown() {
        return this.age == Age.ADULT;
    }

    public int lesson(String name) {
        return this.lessons.getOrDefault(name, 0);
    }
}
