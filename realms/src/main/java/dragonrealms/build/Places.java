package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Kind;
import net.minecraft.core.BlockPos;

/** From what a place is to its drawing. */
final class Places {
    /** how deep and how high they are drawn, from the height of the square */
    static final int DOWN = 30;

    /** how far around a place its ground may still be shaped, so that it comes to the hills without a cut */
    static int reach(Kind kind) {
        return kind.radius + switch (kind) {
            case HAMLET -> 14;
            case TOWN -> 22;
            case CITY -> 18;
            case KINGDOM -> 16;
            case BIG_HAMLET, INN -> 16;
        };
    }

    static int up(Kind kind) {
        return kind.walled() ? 90 : 60;
    }

    /** the first bits of the seeds of all places since version 19 */
    private static final long MARK = 0xD19A5L << 44;
    /** and since version 20, when no two of them were to be alike any more: see {@link Design} */
    static final long FRESH = 0xD20A5L << 44;

    /** the seed of something small and new: it says for ever with which drawings it was made; that of a village or a city comes from {@link Design} */
    static long stamp(long random) {
        return MARK | random & (1L << 44) - 1;
    }

    /** Whether a place was made in version 19 or later. What was there before must always come out as it was. */
    static boolean modern(long seed) {
        return (seed & ~((1L << 44) - 1)) == MARK || fresh(seed);
    }

    /** Whether a place was made in version 20 or later. */
    static boolean fresh(long seed) {
        return seed >>> 44 == FRESH >>> 44;
    }

    private Places() {
    }

    static Site draw(Kind kind, Race race, Faith faith, long seed, int sea, Land.Ground ground, BlockPos centre) {
        return draw(kind, race, faith, seed, sea, ground, centre, false);
    }

    /** @param grown the place has prospered since it was made: see {@link Growth} */
    static Site draw(Kind kind, Race race, Faith faith, long seed, int sea, Land.Ground ground, BlockPos centre, boolean grown) {
        Style style = fresh(seed) ? Style.suit(race, faith, kind, Design.of(seed), seed) : kind == Kind.CITY || kind == Kind.KINGDOM && race == Race.HUMAN ? faith == Faith.SATANIC ? Style.SATANIC : Style.CATHOLIC : Style.OF.get(race).get((int) Math.floorMod(seed >> 9, (long) Style.OF.get(race).size()));
        Site site = new Site(kind, race, faith, style, seed, DOWN, up(kind), sea - centre.getY(), ground, centre.getX(), centre.getY(), centre.getZ());
        site.grown = grown;
        if (site.design != null && kind.walled()) Burg.draw(site);
        else if (site.design != null && race != Race.TRITON) Settlement.draw(site);
        else switch (kind) {
            case HAMLET -> Hamlets.draw(site);
            case BIG_HAMLET -> Villages.draw(site);
            case INN -> Inns.draw(site);
            case CITY -> Cities.draw(site);
            case KINGDOM -> Capital.draw(site);
            default -> Towns.draw(site);
        }
        if (site.design != null) site.later();
        site.plan.join();
        return site;
    }
}
