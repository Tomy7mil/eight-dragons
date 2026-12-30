package dragonrealms.date;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;

import java.util.UUID;

/** What two have agreed to: with whom, for what, where and when. Every player has one at a time at most, and it is kept with the world. */
final class Plan {
    final UUID player;
    final long soul;
    /** tavern, theirs, home (that of the player), wild (a picnic) or sky */
    String place;
    /** the name of the town, or nothing */
    final String town;
    GlobalPos at;
    /** the day and the hour of the clock */
    int day;
    final int hour;
    final boolean love;
    /** the others of the house sit there too */
    final boolean family;
    /** it was not the idea of the player */
    final boolean asked;
    /** it is their day: known when they sit down */
    boolean special;
    /** set, on while they sit there, or cut if something has come between */
    String state;

    Plan(UUID player, long soul, String place, String town, GlobalPos at, int day, int hour, boolean love, boolean family, boolean asked, String state) {
        this.player = player;
        this.soul = soul;
        this.place = place;
        this.town = town;
        this.at = at;
        this.day = day;
        this.hour = hour;
        this.love = love;
        this.family = family;
        this.asked = asked;
        this.state = state;
    }

    static final Codec<Plan> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.STRING_CODEC.fieldOf("player").forGetter(p -> p.player), Codec.LONG.fieldOf("soul").forGetter(p -> p.soul), Codec.STRING.fieldOf("place").forGetter(p -> p.place), Codec.STRING.optionalFieldOf("town", "").forGetter(p -> p.town),
            GlobalPos.CODEC.fieldOf("at").forGetter(p -> p.at), Codec.INT.fieldOf("day").forGetter(p -> p.day), Codec.INT.fieldOf("hour").forGetter(p -> p.hour), Codec.BOOL.optionalFieldOf("love", false).forGetter(p -> p.love), Codec.BOOL.optionalFieldOf("family", false).forGetter(p -> p.family),
            Codec.BOOL.optionalFieldOf("asked", false).forGetter(p -> p.asked), Codec.STRING.optionalFieldOf("state", "set").forGetter(p -> p.state)).apply(i, Plan::new));

    /** In ticks of the clock of the world, which jumps when all sleep. The days of the hearts are others: those count the time that has been played. */
    static long clock(ServerLevel level) {
        return level.getServer().overworld().getDefaultClockTime();
    }

    /** The day of that clock. */
    static int today(ServerLevel level) {
        return (int) Math.floorDiv(clock(level), 24000L);
    }

    long due() {
        return this.day * 24000L + this.hour;
    }
}
