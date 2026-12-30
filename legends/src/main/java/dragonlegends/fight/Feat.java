package dragonlegends.fight;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

/** One thing that a legend can do: when it fits, how it stands meanwhile, and what happens at every moment of it. */
public final class Feat {
    private record Cue(float time, Runnable action) {
    }

    public final String name;
    final Pose pose;
    final int length;
    private final List<Cue> cues = new ArrayList<>();
    private IntConsumer always = _ -> {
    };
    double from, to = 12;
    int rest = 60, phase = 1, weight = 10, pause = 14, lock = 8;
    BooleanSupplier when = () -> true;
    long ready;

    Feat(String name, Pose pose, int length) {
        this.name = name;
        this.pose = pose;
        this.length = length;
    }

    /** Distance to its prey, from its middle. */
    public Feat range(double from, double to) {
        this.from = from;
        this.to = to;
        return this;
    }

    public Feat rest(int ticks) {
        this.rest = ticks;
        return this;
    }

    public Feat weight(int weight) {
        this.weight = weight;
        return this;
    }

    /** Ticks of calm after it. */
    public Feat pause(int ticks) {
        this.pause = ticks;
        return this;
    }

    public Feat phase(int from) {
        this.phase = from;
        return this;
    }

    public Feat when(BooleanSupplier when) {
        this.when = when;
        return this;
    }

    /** It turns to its prey until this tick. */
    public Feat lock(int tick) {
        this.lock = tick;
        return this;
    }

    public Feat at(float time, Runnable action) {
        this.cues.add(new Cue(time, action));
        return this;
    }

    public Feat every(IntConsumer action) {
        this.always = action;
        return this;
    }

    void run(float from, float to) {
        for (Cue cue : this.cues) if (cue.time >= from && cue.time < to) cue.action.run();
        for (int t = (int) Math.ceil(from); t < to; t++) this.always.accept(t);
    }
}
