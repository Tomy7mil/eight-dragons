package dragonbeasts;

import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** What a creature remembers of its own fight. It is never saved. */
public final class Mood {
    /** Every creature of the game carries one, once it has been in a fight: see the mixin. */
    public interface Bearer {
        @Nullable
        Mood dragonBeasts$mood();

        void dragonBeasts$mood(Mood mood);
    }

    @Nullable
    Doing doing;
    /** when it saw its prey last, when it can do something again, when it growled last */
    long seen = Long.MIN_VALUE / 2, ready, growled = Long.MIN_VALUE / 2;
    final Map<Trick, Long> rests = new HashMap<>();

    /** Somebody of its kind has called: it waits no longer. */
    static void rouse(net.minecraft.world.entity.Mob mob) {
        Mood mood = of(mob);
        mood.ready = Math.min(mood.ready, mob.level().getGameTime() + 14 + mob.getRandom().nextInt(10));
    }

    /** For trials: it does nothing by itself for a while. */
    public static void quiet(net.minecraft.world.entity.Mob mob) {
        of(mob).ready = mob.level().getGameTime() + 400;
    }

    static Mood of(Object mob) {
        Bearer bearer = (Bearer) mob;
        Mood mood = bearer.dragonBeasts$mood();
        if (mood == null) bearer.dragonBeasts$mood(mood = new Mood());
        return mood;
    }
}
