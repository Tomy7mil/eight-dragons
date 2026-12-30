package dragonrealms.faith.mob;

import dragonrealms.faith.rig.Rig;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

/** One thing that somebody can do in a fight: when it fits, its move, and what happens at every moment of it. */
public final class Act {
    private record Cue(int time, Runnable action) {
    }

    final String name;
    int length;
    private final List<Cue> cues = new ArrayList<>();
    private IntConsumer always = _ -> {
    };
    double from, to = 3;
    /** its reach grows with the creature */
    boolean grows = true, walks;
    /** it follows its prey with its body until this tick */
    int aim;
    int rest, weight = 10, calm = 16;
    BooleanSupplier when = () -> true;
    long ready;

    Act(String name, Rig.Move move) {
        this.name = name;
        this.length = Math.round(move.length);
        this.aim = this.length / 3;
    }

    /** It takes this long, whatever its move says. */
    Act lasts(int ticks) {
        this.length = ticks;
        this.aim = ticks / 3;
        return this;
    }

    /** For blows: up to how many blocks from the prey, for a creature of normal size. */
    Act reach(double to) {
        this.to = to;
        return this;
    }

    /** For what flies or runs: between how many blocks. */
    Act range(double from, double to) {
        this.from = from;
        this.to = to;
        this.grows = false;
        return this;
    }

    Act rest(int ticks) {
        this.rest = ticks;
        return this;
    }

    Act weight(int weight) {
        this.weight = weight;
        return this;
    }

    /** Ticks until it does the next thing. */
    Act calm(int ticks) {
        this.calm = ticks;
        return this;
    }

    Act aim(int tick) {
        this.aim = tick;
        return this;
    }

    /** It goes on walking meanwhile. */
    Act walks() {
        this.walks = true;
        return this;
    }

    Act when(BooleanSupplier when) {
        this.when = when;
        return this;
    }

    Act at(int time, Runnable action) {
        this.cues.add(new Cue(time, action));
        return this;
    }

    /** Every tick, from the first to before the last. */
    Act during(int first, int last, IntConsumer action) {
        IntConsumer before = this.always;
        this.always = t -> {
            before.accept(t);
            if (t >= first && t < last) action.accept(t);
        };
        return this;
    }

    boolean fits(double distance, float scale, long now) {
        double k = this.grows ? scale : 1;
        return now >= this.ready && distance >= this.from * k && distance <= this.to * k && this.when.getAsBoolean();
    }

    void tick(int time) {
        this.always.accept(time);
        for (Cue cue : this.cues) if (cue.time == time) cue.action.run();
    }
}
