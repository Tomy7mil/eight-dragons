package dragonrealms.saga;

import dragonrealms.realm.Job;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/**
 * The one great thing that goes with a trade, as players have one with theirs: nobody has to learn it, it is there from the fifth level on and grows with the years.
 * What each of them does is in {@link dragonrealms.bond.Repertoire}.
 */
public enum Gift {
    /** a leap that ends with a blow on the ground */
    SLAM(14),
    /** strength and a firm stand for everybody around */
    BANNER(45),
    /** whom all of them go for */
    MARK(25),
    /** three waves of magic, one after the other */
    SURGE(30),
    PRAYER(40),
    /** the metal glows: blows that burn, and gear that is mended */
    EMBER(40),
    ROCKFALL(25), FEAST(90), WOLVES(75),
    /** behind one, and at once behind another */
    SHADOWS(18),
    WIND(45);

    /** the level from which on they have it */
    public static final int FROM = 5;
    private static final int[] GROWS = {10, 20, 35, 50};

    /** seconds until it can be done again */
    public final int rest;

    Gift(int rest) {
        this.rest = rest;
    }

    public static Gift of(Job job) {
        return switch (job) {
            case GUARD -> SLAM;
            case KNIGHT, LORD -> BANNER;
            case HUNTER -> MARK;
            case MAGE -> SURGE;
            case PRIEST -> PRAYER;
            case SMITH -> EMBER;
            case MINER -> ROCKFALL;
            case FARMER, COOK -> FEAST;
            case TAMER -> WOLVES;
            case BEGGAR -> SHADOWS;
            case MERCHANT -> WIND;
        };
    }

    /** From 1 to 5, or 0 for beginners. */
    public static int rank(int level) {
        if (level < FROM) return 0;
        int n = 1;
        for (int at : GROWS) if (level >= at) n++;
        return n;
    }

    /** The level at which it gets better the next time, or 0 if it does not any more. */
    public static int next(int level) {
        if (level < FROM) return FROM;
        for (int at : GROWS) if (level < at) return at;
        return 0;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static Gift byId(String id) {
        for (Gift g : values()) if (g.id().equals(id)) return g;
        return null;
    }

    public MutableComponent title() {
        return Component.translatable("gift.dragon_realms." + this.id());
    }

    /** One plain sentence, with its number. */
    public MutableComponent describe(int rank) {
        return Component.translatable("gift.dragon_realms." + this.id() + ".what", this.figure(Math.max(1, rank)));
    }

    /** The number of the sentence: see {@link dragonrealms.bond.Repertoire} for what it is one of. */
    private String figure(int r) {
        return String.valueOf(switch (this) {
            case SLAM -> 70 + 10 * r;
            case BANNER -> 5 + r;
            case MARK -> 8 + 2 * r;
            case SURGE -> 30 + 4 * r;
            case PRAYER -> 12 + 2 * r;
            case EMBER -> 12 + 2 * r;
            case ROCKFALL -> 80 + 10 * r;
            case FEAST -> 10 + 2 * r;
            case WOLVES -> r >= 4 ? 3 : 2;
            case SHADOWS -> 90 + 10 * r;
            case WIND -> 20 + 3 * r;
        });
    }
}
