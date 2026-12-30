package dragonrealms.people;

import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * What goes on in the head of somebody: what they are like, what they miss, how they feel and what they have heard. Nothing here is counted every
 * tick: a need is how long ago it was last seen to.
 */
final class Mind {
    /** What everybody misses after a while. @param lasts ticks until it is all one thinks of */
    enum Need {
        FOOD(13000), COMPANY(8000), FAITH(22000), FUN(14000), GOODS(17000),
        /** legs that have stood all day, and something that a neighbour is waiting for */
        REST(9000), HAND(8000);

        final int lasts;

        Need(int lasts) {
            this.lasts = lasts;
        }
    }

    private final Citizen who;
    private Set<Trait> traits;
    private long of;
    /** what has happened to them lately, which fades */
    private float touched;
    private long touchedAt;
    private final long[] met = new long[Need.values().length];
    private final Set<Integer> heard = new HashSet<>();
    /** the day on which they have last gone to fetch the one with whom they live */
    long sought = Long.MIN_VALUE;

    Mind(Citizen who) {
        this.who = who;
    }

    Set<Trait> traits() {
        if (this.traits == null || this.of != this.who.soul()) {
            this.of = this.who.soul();
            this.traits = Trait.of(this.who.guise());
            long now = this.who.level().getGameTime();
            for (Need need : Need.values()) this.met[need.ordinal()] = now - this.who.guise().dice(80 + need.ordinal()) % need.lasts;
        }
        return this.traits;
    }

    boolean is(Trait trait) {
        return this.traits().contains(trait);
    }

    // ---- needs

    /** From 0, just seen to, to 100, cannot think of anything else. */
    float need(Need need) {
        this.traits();
        float often = switch (need) {
            case COMPANY -> this.is(Trait.GOSSIP) || this.is(Trait.CHEERFUL) ? 1.5F : this.is(Trait.SHY) || this.is(Trait.GRUMPY) ? 0.6F : 1;
            case FAITH -> this.is(Trait.PIOUS) ? 2 : 1;
            case FUN -> this.is(Trait.LAZY) || this.is(Trait.CHEERFUL) ? 1.5F : 1;
            case GOODS -> this.is(Trait.GREEDY) ? 0.6F : 1;
            case REST -> this.is(Trait.LAZY) ? 1.6F : this.who.job() == Job.MINER || this.who.job() == Job.SMITH || this.who.job() == Job.FARMER ? 1.2F : 0.8F;
            case HAND -> this.is(Trait.LAZY) ? 0.6F : this.is(Trait.KIND) ? 1.3F : 1;
            case FOOD -> 1;
        };
        return Math.clamp((this.who.level().getGameTime() - this.met[need.ordinal()]) * 100F / need.lasts * often, 0, 100);
    }

    void meet(Need need) {
        this.met[need.ordinal()] = this.who.level().getGameTime();
    }

    // ---- feelings

    void touch(float by) {
        long now = this.who.level().getGameTime();
        this.touched = Math.clamp(this.fading(now) + by, -100, 100);
        this.touchedAt = now;
    }

    private float fading(long now) {
        // half of it is gone after half a day
        return this.touched * (float) Math.pow(0.5, (now - this.touchedAt) / 12000.0);
    }

    void touched(ServerPlayer player, Deed deed) {
        this.touch(deed.points * 0.8F);
    }

    int mood() {
        float mood = this.fading(this.who.level().getGameTime()) + (this.is(Trait.CHEERFUL) ? 22 : this.is(Trait.GRUMPY) ? -18 : 5);
        if (this.need(Need.COMPANY) > 90) mood -= 8;
        if (this.need(Need.FOOD) > 95) mood -= 8;
        if (this.who.town != null) mood += (this.who.town.feasts() ? 25 : this.who.town.wet() ? -6 : 0) + Math.clamp((this.who.town.fortune().wealth() - 50) / 3, -14, 12);
        return Math.clamp(Math.round(mood), -100, 100);
    }

    // ---- what is told

    boolean knows(Tidings.News news) {
        return this.heard.contains(news.id()) || this.who.level().getGameTime() - news.time() > 30000;
    }

    /** Hears of something, or has seen it. @return whether it was new */
    boolean hear(ServerLevel level, Tidings.News news) {
        if (this.knows(news) || !this.heard.add(news.id())) return false;
        this.touch(news.sort().mood * 0.5F);
        if (news.soul() == 0 || news.soul() == this.who.soul()) return true;
        boolean close = news.soul() == Minds.spouse(this.who) || Kin.pair(news.soul(), this.who.soul()) % 100 < 14;
        if (!close) return true;
        switch (news.sort()) {
            case KILLED -> {
                this.touch(-60);
                news.player().ifPresent(p -> Minds.remember(level, p, this.who.soul(), Deed.KILLED_FRIEND));
            }
            case SAVED -> news.player().ifPresent(p -> Minds.remember(level, p, this.who.soul(), Deed.DEFENDED));
            default -> {
            }
        }
        return true;
    }

    /** The last thing that they could tell somebody who asks, or null. */
    Tidings.@Nullable News latest() {
        if (this.who.town == null) return null;
        for (Tidings.News news : this.who.town.news()) if (this.knows(news)) return news;
        return null;
    }

    /** Two who talk tell each other the last thing that the other one does not know. */
    void gossip(ServerLevel level, Citizen other) {
        if (this.who.town == null) return;
        int left = this.is(Trait.GOSSIP) ? 3 : 1;
        for (Tidings.News news : this.who.town.news()) {
            if (left == 0) break;
            if (this.knows(news) && other.mind.hear(level, news)) left--;
        }
    }

    // ---- where they would rather be

    /** Something that they feel like doing more than what the hour asks for, or null. Every need calls louder the longer it waits. */
    Routine.@Nullable Errand whim(ServerLevel level, Routine.Duty duty) {
        Citizen w = this.who;
        if (duty != Routine.Duty.WORK && duty != Routine.Duty.STROLL || w.town == null || w.guest) return null;
        boolean keeps = switch (w.job()) {
            case COOK, PRIEST, MERCHANT, BEGGAR -> true;
            default -> false;
        };
        float most = (duty == Routine.Duty.WORK ? this.is(Trait.LAZY) ? 46 : 58 : 34) + (keeps ? 24 : 0) + w.getRandom().nextFloat() * 14;
        int hour = Routine.hour(level);
        Pastimes.Idea best = null;
        for (Pastimes idea : Pastimes.values()) {
            float value = idea.worth(level, w, this, hour) + w.getRandom().nextFloat() * 14;
            if (value > most) {
                most = value;
                best = idea.idea;
            }
        }
        return best == null ? null : best.plan(level, w);
    }

    @Nullable
    BlockPos home() {
        return this.who.home;
    }
}
