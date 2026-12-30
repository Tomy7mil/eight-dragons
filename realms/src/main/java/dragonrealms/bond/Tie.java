package dragonrealms.bond;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What there is between a player and somebody, besides how much they like each other (which dragonrealms.people.Minds knows). */
public final class Tie {
    /** in {@link #past}: was married to the parent of the one who plays now */
    static final String FAMILY = "family";
    public enum Stage {
        NONE, COURTING, ENGAGED, MARRIED, PARTED;

        static final Codec<Stage> CODEC = Soul.byName(values());
    }

    static final Codec<Tie> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("love", 0).forGetter(t -> t.love), Stage.CODEC.optionalFieldOf("stage", Stage.NONE).forGetter(t -> t.stage), Codec.INT.optionalFieldOf("since", 0).forGetter(t -> t.since),
            Codec.STRING.listOf().optionalFieldOf("known", List.of()).forGetter(t -> List.copyOf(t.known)), Codec.STRING.listOf().optionalFieldOf("past", List.of()).forGetter(t -> List.copyOf(t.past)), Codec.INT.optionalFieldOf("gift_day", -1).forGetter(t -> t.giftDay),
            Codec.INT.optionalFieldOf("gifts", 0).forGetter(t -> t.gifts), Codec.INT.optionalFieldOf("letter", 0).forGetter(t -> t.letter), Codec.INT.optionalFieldOf("quarrel", 0).forGetter(t -> t.quarrel), Codec.INT.optionalFieldOf("seen", 0).forGetter(t -> t.seen)).apply(i, Tie::new));

    /** 0 to 100, only grown by courting */
    public int love;
    public Stage stage;
    /** the day when this stage began */
    public int since;
    /** what the player has found out that they like or hate: "+item" and "-item" */
    public final Set<String> known;
    /** what they have done together: "walk", "dinner", "dance", "confessed"... */
    public final Set<String> past;
    /** the last day with a gift, and how many on that day */
    public int giftDay, gifts;
    /** the day of the last letter; until which day they are angry; the last day that they saw each other */
    public int letter, quarrel, seen;

    private Tie(int love, Stage stage, int since, List<String> known, List<String> past, int giftDay, int gifts, int letter, int quarrel, int seen) {
        this.love = love;
        this.stage = stage;
        this.since = since;
        this.known = new HashSet<>(known);
        this.past = new HashSet<>(past);
        this.giftDay = giftDay;
        this.gifts = gifts;
        this.letter = letter;
        this.quarrel = quarrel;
        this.seen = seen;
    }

    Tie() {
        this(0, Stage.NONE, 0, List.of(), List.of(), -1, 0, 0, 0, 0);
    }

    public boolean married() {
        return this.stage == Stage.MARRIED;
    }

    public boolean couple() {
        return this.stage == Stage.COURTING || this.stage == Stage.ENGAGED || this.stage == Stage.MARRIED;
    }
}
