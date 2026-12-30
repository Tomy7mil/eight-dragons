package dragonbeasts;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.ObjIntConsumer;

/** One special move of a kind of creature: when it fits, how long it is announced, and what happens at every moment of it. */
public final class Trick {
    /** @param after counted from the moment of truth instead of from the beginning; -1 is when it stops turning */
    record Cue(int time, boolean after, Consumer<Doing> action) {
    }

    /** "zombie.grab": also the name of its sound and of its texts */
    public final String name;
    final List<Cue> cues = new ArrayList<>();
    ObjIntConsumer<Doing> always = (_, _) -> {
    };
    /** what is done to whoever it hits, besides the blow */
    BiConsumer<Doing, LivingEntity> hurt = (_, _) -> {
    };
    /** whatever way it ends */
    Consumer<Doing> after = _ -> {
    };
    BiPredicate<Mob, LivingEntity> when = (_, _) -> true;
    double from, to = 3, up = 2.5;
    public int level = 10;
    int weight = 10, rest = 180;
    /** ticks of warning, ticks until all is over, and until when it goes on turning towards its prey */
    public int wind = 20, length = 32;
    int lock = 6;
    /** a good blow while it prepares breaks it off, until this tick */
    int breaks;
    boolean mounted, blind, swims, floats;
    Pose pose = Pose.CROUCH;

    Trick(String name) {
        this.name = name;
    }

    /** From how far, in blocks between the edges of both. */
    Trick range(double from, double to) {
        this.from = from;
        this.to = to;
        return this;
    }

    /** How much higher or lower the prey may stand. */
    Trick up(double up) {
        this.up = up;
        return this;
    }

    /** From this level on. */
    Trick level(int level) {
        this.level = level;
        return this;
    }

    Trick weight(int weight) {
        this.weight = weight;
        return this;
    }

    /** Ticks until the same one can come again. */
    Trick rest(int ticks) {
        this.rest = ticks;
        return this;
    }

    /** @param wind ticks of warning before it happens, never less than 12 @param after ticks that it goes on afterwards */
    Trick time(int wind, int after) {
        this.wind = Math.max(12, wind);
        this.length = this.wind + after;
        return this;
    }

    Trick lock(int tick) {
        this.lock = tick;
        return this;
    }

    Trick pose(Pose pose) {
        this.pose = pose;
        return this;
    }

    /** Somebody who strikes it well while it prepares stops it. */
    Trick breaks() {
        this.breaks = -1;
        return this;
    }

    Trick breaks(int until) {
        this.breaks = until;
        return this;
    }

    int breaksUntil() {
        return this.breaks < 0 ? this.wind : this.breaks;
    }

    /** Also while it rides on something. */
    Trick mounted() {
        this.mounted = true;
        return this;
    }

    /** It need not see its prey. */
    Trick blind() {
        this.blind = true;
        return this;
    }

    /** Also in water. */
    Trick swims() {
        this.swims = true;
        return this;
    }

    /** It flies: neither it nor its prey need ground under their feet. */
    Trick floats() {
        this.floats = true;
        return this;
    }

    Trick when(BiPredicate<Mob, LivingEntity> when) {
        BiPredicate<Mob, LivingEntity> before = this.when;
        this.when = (m, t) -> before.test(m, t) && when.test(m, t);
        return this;
    }

    Trick at(int time, Consumer<Doing> action) {
        this.cues.add(new Cue(time, false, action));
        return this;
    }

    /** When it no longer turns towards its prey: from here on it can be avoided. */
    Trick warn(Consumer<Doing> action) {
        this.cues.add(new Cue(-1, false, action));
        return this;
    }

    /** At the moment that the warning was about. */
    Trick act(Consumer<Doing> action) {
        return this.act(0, action);
    }

    Trick act(int later, Consumer<Doing> action) {
        this.cues.add(new Cue(later, true, action));
        return this;
    }

    /** Every tick while it prepares. */
    Trick winding(ObjIntConsumer<Doing> action) {
        return this.every((d, t) -> {
            if (t < this.wind) action.accept(d, t);
        });
    }

    /** Every tick from this one after the moment of truth, to before the last. */
    Trick during(int first, int last, ObjIntConsumer<Doing> action) {
        return this.every((d, t) -> {
            if (t - this.wind >= first && t - this.wind < last) action.accept(d, t - this.wind);
        });
    }

    private Trick every(ObjIntConsumer<Doing> action) {
        ObjIntConsumer<Doing> before = this.always;
        this.always = (d, t) -> {
            before.accept(d, t);
            action.accept(d, t);
        };
        return this;
    }

    /** For trials: a distance from which it can be done. */
    public double far() {
        return (this.from + this.to) / 2;
    }

    int when(Cue cue) {
        return cue.after ? this.wind + cue.time : cue.time < 0 ? this.lock : cue.time;
    }

    /** When it is over, also when it was broken off. */
    Trick after(Consumer<Doing> after) {
        this.after = after;
        return this;
    }

    Trick hurt(BiConsumer<Doing, LivingEntity> hurt) {
        this.hurt = hurt;
        return this;
    }
}
