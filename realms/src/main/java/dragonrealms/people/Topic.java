package dragonrealms.people;

import org.jspecify.annotations.Nullable;

/** The groups of the window, the same ones in the same places for everybody. What belongs to one of them is found there, whoever it is that one speaks with. */
public enum Topic {
    /** how somebody is, what they know and what they have to tell */
    TALK,
    /** what they do for others: a shop, a temple; or the orders, for those who go with a player */
    WORK,
    /** errands, favours, debts and whatever is open between them, the place and the player */
    HELP,
    GIVE,
    /** the two of them: to go together, to meet, to love */
    US,
    /** what they can teach, and what one can teach them */
    LEARN,
    /** what is unkind, or cannot be taken back: apart from everything else */
    MORE;

    /** its name as a page */
    public final String id = this.name().toLowerCase(java.util.Locale.ROOT);

    /** The group of that name, or null if it is a page inside of one. */
    @Nullable
    public static Topic of(String page) {
        for (Topic t : values()) if (t.id.equals(page)) return t;
        return null;
    }
}
