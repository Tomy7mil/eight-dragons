package dragonrealms.people;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/** What somebody is like. It comes out of the seed of each person, one of every row at most, and never changes. */
public enum Trait {
    BRAVE, SHY,
    GREEDY, KIND, HONEST,
    GOSSIP, SUSPICIOUS, CURIOUS,
    CHEERFUL, GRUMPY, PIOUS, LAZY;

    private static final Trait[][] ROWS = {{BRAVE, SHY}, {GREEDY, KIND, HONEST}, {GOSSIP, SUSPICIOUS, CURIOUS}, {CHEERFUL, GRUMPY, PIOUS, LAZY}};

    public static Set<Trait> of(Guise who) {
        EnumSet<Trait> all = EnumSet.noneOf(Trait.class);
        for (int row = 0; row < ROWS.length; row++) {
            int d = who.dice(60 + row) % 100;
            // two of every three have something to say about each row
            if (d < 66) all.add(ROWS[row][d % ROWS[row].length]);
        }
        if (who.job().fights) all.remove(SHY);
        return all;
    }

    public MutableComponent title(boolean woman) {
        return Component.translatable("trait.dragon_realms." + this.name().toLowerCase(Locale.ROOT) + (woman ? ".f" : ""));
    }
}
