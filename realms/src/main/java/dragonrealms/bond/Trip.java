package dragonrealms.bond;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/**
 * What one of the band is away for. The clock is the one of the world: it goes on while anybody plays in it, whoever that is.
 *
 * @param what  the thing that they bring, by its name; see {@link Harvest}
 * @param much  how much of it this one will bring, if all goes well
 * @param left  when they said goodbye; back: when they are back; asked: when they would have been back if nobody had called them
 * @param with  those who went together, this one among them
 * @param luck  from 0 to 1, drawn when they left: what happens on the way does not change when the world is opened again
 * @param risk  how likely it was that something would happen
 * @param home  they take it to their own house
 * @param gone  out of sight: before that they are still on their way out
 */
public record Trip(String what, int much, long left, long back, List<Long> with, float luck, float risk, boolean home, boolean gone) {
    static final Codec<Trip> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("what").forGetter(Trip::what), Codec.INT.fieldOf("much").forGetter(Trip::much), Codec.LONG.fieldOf("left").forGetter(Trip::left), Codec.LONG.fieldOf("back").forGetter(Trip::back),
            Codec.LONG.listOf().optionalFieldOf("with", List.of()).forGetter(Trip::with), Codec.FLOAT.optionalFieldOf("luck", 1F).forGetter(Trip::luck), Codec.FLOAT.optionalFieldOf("risk", 0F).forGetter(Trip::risk), Codec.BOOL.optionalFieldOf("home", false).forGetter(Trip::home),
            Codec.BOOL.optionalFieldOf("gone", true).forGetter(Trip::gone)).apply(i, Trip::new));

    Trip outOfSight() {
        return new Trip(this.what, this.much, this.left, this.back, this.with, this.luck, this.risk, this.home, true);
    }

    /** Called back before they were done. */
    Trip cut(int much, long back) {
        return new Trip(this.what, much, this.left, back, this.with, this.luck, this.risk, this.home, this.gone);
    }

    /** The clock of the world has been set back, as after a crash: it still takes as long as it takes. */
    Trip since(long now) {
        return new Trip(this.what, this.much, now, now + this.back - this.left, this.with, this.luck, this.risk, this.home, this.gone);
    }

    /** Something went wrong on the way. */
    boolean unlucky() {
        return this.luck < this.risk;
    }
}
