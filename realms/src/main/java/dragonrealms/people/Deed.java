package dragonrealms.people;

/**
 * What a player has done to somebody, or before their eyes, and how much it weighs in what that person thinks of them.
 * The place in this list is what is saved: new ones go to the end.
 */
public enum Deed {
    TALKED(1), GIFT(6), FED(4), HELPED(10), SAVED(30), JOKE(3), ERRAND(6), TRAVELLED(3),
    ROBBED(-25), HURT(-30), KILLED_FRIEND(-55), THREAT(-12), BLACKMAIL(-30), BROKE_WORD(-15), DENOUNCED(-45),
    KEPT_SECRET(12), PAID(2), INSULT(-6), DEFENDED(12), FORGIVEN(8), COMPANY(2), DREAM(26);

    public final int points;

    Deed(int points) {
        this.points = points;
    }

    /** Whether this is something that people tell each other. */
    boolean told() {
        return this.points >= 10 || this.points <= -10 && this != BLACKMAIL;
    }
}
