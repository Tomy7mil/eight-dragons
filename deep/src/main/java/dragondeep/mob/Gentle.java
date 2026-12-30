package dragondeep.mob;

/** One that does no harm. It is no monster, so nobody who fights at the side of a player strikes it, and it is drawn with a {@link Puppet}. */
public interface Gentle {
    Puppet puppet();
}
