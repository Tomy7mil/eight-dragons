package dragongrimoires.spell;

/**
 * How the spell being cast right now differs from the plain one.
 *
 * @param area     multiplies the reach of everything
 * @param duration multiplies how long its effects last
 * @param leech    part of the damage that heals the caster
 * @param index    which of the copies this is
 */
public record How(float area, float duration, float leech, int index, int copies) {
    public static final How PLAIN = new How(1, 1, 0, 0, 1);

    /** place of this copy in the row: 0 in the middle, -1 at its left */
    double place() {
        return this.index - (this.copies - 1) / 2.0;
    }
}
