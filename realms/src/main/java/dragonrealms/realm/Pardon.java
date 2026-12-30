package dragonrealms.realm;

import dragonrealms.realm.Realms.Standing;

/** How a place forgives: every day a little, faster the longer one has behaved, whether one is there or not. */
public final class Pardon {
    /** at or under this they do not let anybody in who has not made up for it */
    public static final int HATED = -30;
    private static final int DAY = 24000;

    private Pardon() {
    }

    /** One more day without trouble. @param calm days since the last crime */
    private static Standing day(Standing s, long calm) {
        int regard = s.regard() < 0 ? Math.min(0, s.regard() + (calm <= 1 ? 4 : calm <= 3 ? 6 : 9)) : s.regard();
        int bounty = s.bounty() > 0 ? Math.max(0, s.bounty() - Math.max(6, s.bounty() / 5)) : 0;
        return new Standing(regard, bounty, s.leave(), s.crime(), s.since() + DAY, s.pass());
    }

    /** As it is now, with all the days that have gone by. */
    static Standing now(Standing s, long time) {
        if (s.regard() >= 0 && s.bounty() == 0) return s;
        // from before places could forgive, or of a clock that has been turned back
        if (s.since() == 0 || s.since() > time) return new Standing(s.regard(), s.bounty(), s.leave(), Math.max(1, time - 2 * DAY), Math.max(1, time), s.pass());
        while (time - s.since() >= DAY && (s.regard() < 0 || s.bounty() > 0)) s = day(s, (s.since() + DAY - s.crime()) / DAY);
        return s;
    }

    /** Whether they would open the gate as to anybody else. */
    public static boolean welcome(Standing s) {
        return s.bounty() == 0 && s.regard() > HATED;
    }

    /** Days until {@link #welcome} if nothing more happens; 0 if it is so already. */
    public static int days(Standing s, long time) {
        s = now(s, time);
        int n = 0;
        while (!welcome(s) && n < 99) {
            s = day(s, (s.since() + DAY - s.crime()) / DAY);
            n++;
        }
        return n;
    }
}
