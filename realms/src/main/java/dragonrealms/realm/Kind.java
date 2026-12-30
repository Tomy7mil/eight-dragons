package dragonrealms.realm;

/** How big a place is. New ones only at the end: saves and packets count them. @see Realm */
public enum Kind {
    /** 8 to 14 houses of one lineage, in its own style */
    HAMLET(48),
    /** a great village: 30 houses or more, market, tavern, temple; everybody may come in */
    TOWN(96),
    /** a city behind walls: one needs leave to come in, and the gates close at night */
    CITY(112),
    /** the capital of a king or a queen: two rings of walls, a castle, whole quarters, and farms around it. Its law is that of a city */
    KINGDOM(200),
    /** a hamlet that has grown: 20 to 30 houses of one lineage, with a tavern and trades */
    BIG_HAMLET(72),
    /** an inn where two roads cross, with a stable and a handful of people */
    INN(36);

    /** how far from the centre it reaches at most, in blocks */
    public final int radius;

    Kind(int radius) {
        this.radius = radius;
    }

    public String id() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** One needs leave to come in, there is a guard at the gate, and the gate closes at night. */
    public boolean walled() {
        return this == CITY || this == KINGDOM;
    }

    /** A place in the country, of one lineage. */
    public boolean small() {
        return this == HAMLET || this == BIG_HAMLET || this == INN;
    }

    /** the greater one takes the ground of the lesser one */
    public int rank() {
        return switch (this) {
            case INN -> -1;
            case HAMLET -> 0;
            case BIG_HAMLET -> 1;
            case TOWN -> 2;
            case CITY -> 3;
            case KINGDOM -> 4;
        };
    }
}
