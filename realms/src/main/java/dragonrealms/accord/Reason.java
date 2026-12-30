package dragonrealms.accord;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/** Why two places get on better or worse than before. New ones only at the end: saves count them. */
public enum Reason {
    TRADE(4), GIFT(8), AID(12), FEAST(6), WEDDING(14), HUNT(7), SPOKEN(9), TREATY(18),
    BORDER(-9), INSULT(-8), THIEVES(-8), TOLL(-6), FAITH(-10), CRUSADE(-14), STRAYED(-5), RAID(-12), WAR(-15), SLAIN(-6), SMUGGLED(-4),
    TRUCE(10), PRISONERS(8);

    public final int weight;

    Reason(int weight) {
        this.weight = weight;
    }

    /** As it is told. @param who a player who had to do with it, or nothing */
    public MutableComponent text(String who) {
        String key = "accord.dragon_realms.reason." + this.name().toLowerCase(Locale.ROOT);
        return who.isEmpty() ? Component.translatable(key) : Component.translatable(key + ".by", who);
    }

    /** whether a player may have a part in it */
    boolean personal() {
        return this == GIFT || this == AID || this == SPOKEN || this == TREATY || this == SLAIN || this == SMUGGLED || this == TRADE;
    }

    static Reason of(int i) {
        return values()[Math.floorMod(i, values().length)];
    }
}
