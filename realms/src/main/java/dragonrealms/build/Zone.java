package dragonrealms.build;

/**
 * What a point of a village or a city belongs to.
 *
 * @param building what stands there, as in {@code building.dragon_realms.<id>} of the language files, or nothing in the open
 */
public record Zone(Access access, String building) {
    /** nobody minds */
    public static final Zone OPEN = new Zone(Access.PUBLIC, "");
}
