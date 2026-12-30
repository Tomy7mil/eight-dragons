package olympus.boss;

import olympus.rig.Rig;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

/** One attack: when it can be chosen, its move, and what happens at every moment of it. */
public final class Attack {
    private record Cue(float time, Runnable action) {
    }

    public final String name;
    final Rig.Move move;
    private final List<Cue> cues = new ArrayList<>();
    IntConsumer always = t -> {
    };
    /** the boss turns towards its target until this tick */
    float lock;
    float length;
    double from = 0, to = 8;
    int rest = 60, phase = 1, until = 9, weight = 10, pause = 14;
    BooleanSupplier when = () -> true;
    /** the tick of the game when it can be used again */
    long ready;

    Attack(String name, Rig.Move move) {
        this.name = name;
        this.move = move;
        this.length = move.length;
        this.lock = 8;
    }

    /** Distance to the target, in blocks from the edge of the boss. */
    public Attack range(double from, double to) {
        this.from = from;
        this.to = to;
        return this;
    }

    /** Ticks before it can come again. */
    public Attack rest(int ticks) {
        this.rest = ticks;
        return this;
    }

    public Attack weight(int weight) {
        this.weight = weight;
        return this;
    }

    /** Ticks of calm after it, less in later phases. */
    public Attack pause(int ticks) {
        this.pause = ticks;
        return this;
    }

    public Attack phase(int from) {
        this.phase = from;
        return this;
    }

    public Attack phases(int from, int until) {
        this.phase = from;
        this.until = until;
        return this;
    }

    public Attack when(BooleanSupplier when) {
        this.when = when;
        return this;
    }

    public Attack lock(float tick) {
        this.lock = tick;
        return this;
    }

    /** Another length than that of its move: for moves that go on until something happens. */
    public Attack length(float ticks) {
        this.length = ticks;
        return this;
    }

    public Attack at(float time, Runnable action) {
        this.cues.add(new Cue(time, action));
        return this;
    }

    public Attack every(IntConsumer action) {
        this.always = action;
        return this;
    }

    void run(float from, float to) {
        for (Cue cue : this.cues) if (cue.time >= from && cue.time < to) cue.action.run();
        for (int t = (int) Math.ceil(from); t < to; t++) this.always.accept(t);
    }
}
