package dragonrealms.build;

/** Who may be somewhere. */
public enum Access {
    /** streets, squares, shops, taverns, the naves of the temples, and by day the hall of the throne */
    PUBLIC,
    /** where people live and work behind their shops */
    PRIVATE,
    /** palaces, vaults, barracks, prisons, crypts, walls and towers */
    FORBIDDEN;

    public String id() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }
}
