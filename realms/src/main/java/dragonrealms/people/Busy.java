package dragonrealms.people;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** What somebody who goes with a player is at, in one or two words: over the head and in the frames. New ones only at the end. */
public enum Busy {
    /** nothing that has to be said */
    NOTHING, WALK, FOLLOW, WAIT, REST, FELL, PLANT, MINE, DIG, CLOSE, HUNT, PICK, FISH, LOOK, WATCH, BUILD, EAT, FIRE, SLEEP, FIGHT, FLEE, FALLEN, WOUNDED, AID, SWIM, FETCH, COOK, CROPS, TALK, GUARD, LEAD, STRIKE, LOST, QUARRY, TUNNEL;

    private static final Busy[] ALL = values();

    public static Busy of(int i) {
        return i < 0 || i >= ALL.length ? NOTHING : ALL[i];
    }

    public MutableComponent title() {
        return Component.translatable("busy.dragon_realms." + this.name().toLowerCase(java.util.Locale.ROOT));
    }

    /** Whether it is only how somebody passes the time: that can be seen, and need not be read. */
    public boolean idle() {
        return switch (this) {
            case NOTHING, WALK, FOLLOW, REST, EAT, FIRE, SLEEP, LOOK, TALK -> true;
            default -> false;
        };
    }

    /** the colour of the word */
    public int color() {
        return switch (this) {
            case FIGHT, FLEE -> 0xFFA070;
            case FALLEN, WOUNDED, LOST -> 0xFF7A66;
            case AID -> 0xA8E8C8;
            case REST, EAT, FIRE, SLEEP, WAIT, COOK -> 0xE8C878;
            case SWIM -> 0x9AC8F0;
            default -> 0xE9E0CE;
        };
    }
}
