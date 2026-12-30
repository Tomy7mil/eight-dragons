package dragonarsenal;

import com.iafenvoy.iceandfire.element.DragonElement;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A shield. A tower covers more and stands firmer, but it is heavy; a buckler is up at once and rewards who raises it at the last moment; the ward of a mage is full of mana, and pays with it for what
 * it stops.
 *
 * @param grade   what it is made of
 * @param element of the dragon that it was, or null
 */
public record Guard(String id, Kind kind, Grade grade, @Nullable DragonElement element) {
    public enum Kind {
        /** angle: how far to each side it covers; delay: seconds until it is up; stunned: how long an axe takes it away, 1 as the shield of the game */
        TOWER(125, 0.3F, 0.4F), BUCKLER(75, 0, 0.8F), WARD(90, 0.15F, 0.8F);

        public final float angle, delay, stunned;

        Kind(float angle, float delay, float stunned) {
            this.angle = angle;
            this.delay = delay;
            this.stunned = stunned;
        }
    }

    /**
     * From the first one to the last. Gold breaks soon, but nothing is quicker or holds more mana before one gets to dragons.
     * lasts: blows that a tower, a buckler and a ward stand; armor, firm: a tower in the other hand; haste, pace: a buckler, from one blow to the next and on foot;
     * mana, flow, power: a ward, how much there is, how fast it comes back and the strength of the spells of its element; shelter: how much less of the breath and the magic of its element comes
     * through, only by carrying it
     */
    public enum Grade {
        PLAIN(new int[]{0, 0, 260}, 0, 0, 0, 0, 25, 0.08, 0, 0),
        COPPER(new int[]{430, 230, 220}, 1.5, 0.12, 0.03, 0.015, 28, 0.08, 0, 0),
        IRON(new int[]{560, 300, 280}, 2, 0.15, 0.04, 0.02, 32, 0.09, 0, 0),
        GOLD(new int[]{360, 200, 200}, 2, 0.14, 0.055, 0.03, 46, 0.12, 0, 0),
        DIAMOND(new int[]{900, 620, 560}, 2.5, 0.2, 0.05, 0.025, 40, 0.1, 0, 0),
        NETHERITE(new int[]{1100, 780, 700}, 3, 0.25, 0.055, 0.028, 46, 0.11, 0, 0),
        AETHERITE(new int[]{1100, 780, 700}, 3, 0.25, 0.055, 0.028, 46, 0.11, 0, 0),
        SCALE(new int[]{1250, 860, 780}, 3.5, 0.27, 0.065, 0.032, 54, 0.13, 0.06, 0.15F),
        DRAGONSTEEL(new int[]{2300, 1700, 1500}, 5, 0.35, 0.09, 0.04, 80, 0.18, 0.10, 0.25F);

        final int[] lasts;
        final double armor, firm, haste, pace, mana, flow, power;
        public final float shelter;

        Grade(int[] lasts, double armor, double firm, double haste, double pace, double mana, double flow, double power, float shelter) {
            this.lasts = lasts;
            this.armor = armor;
            this.firm = firm;
            this.haste = haste;
            this.pace = pace;
            this.mana = mana;
            this.flow = flow;
            this.power = power;
            this.shelter = shelter;
        }

        String id() {
            return this.name().toLowerCase(Locale.ROOT);
        }

        /** how willingly it takes an enchantment */
        int spirit() {
            return switch (this) {
                case GOLD -> 22;
                case NETHERITE, AETHERITE, SCALE -> 14;
                case DRAGONSTEEL -> 18;
                default -> 10;
            };
        }

        /** Falls into lava and lies there. */
        public boolean fireproof() {
            return this == NETHERITE || this == AETHERITE;
        }
    }

    public static final List<Guard> ALL = new ArrayList<>();
    static final double BURDEN = -0.05;

    static {
        ALL.add(new Guard("apprentice_ward", Kind.WARD, Grade.PLAIN, null));
        for (Grade grade : Grade.values()) {
            if (grade == Grade.PLAIN) continue;
            boolean dragon = grade.shelter > 0;
            for (Kind kind : Kind.values()) {
                String name = "_" + kind.name().toLowerCase(Locale.ROOT);
                if (!dragon) ALL.add(new Guard(grade.id() + name, kind, grade, null));
                else for (DragonElement e : DragonElement.values()) ALL.add(new Guard(e.id() + "_" + grade.id() + name, kind, grade, e));
            }
        }
    }

    public int durability() {
        return this.grade.lasts[this.kind.ordinal()];
    }
}
