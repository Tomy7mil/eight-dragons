package dragonrealms.roam;

import dragonheroes.Chimes;
import dragonheroes.Hero;
import dragonheroes.Stat;
import dragonrealms.accord.Accords;
import dragonrealms.bond.Bonds;
import dragonrealms.bond.Soul;
import dragonrealms.bond.Stride;
import dragonrealms.people.*;
import dragonrealms.realm.Realms;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.*;

/**
 * What happens when a party and a player see each other: they notice from afar, talk among themselves, and decide by who they are, who the player is for them and what
 * the moment is like. Nobody ever strikes without having called out before, and there is always time to answer or to walk away.
 */
final class Meetings {
    enum Mood {
        /** go on with what they are at */
        PASS,
        GREET,
        /** come over because they feel like it, or because they know who it is */
        WARM,
        /** "Halt! Who are you?" */
        HAIL,
        /** keep an eye on somebody */
        WARY,
        /** "This is ours." */
        SHOO,
        /** "Your purse or your life!" */
        ROB,
        /** somebody whom they have a score to settle with */
        FOE,
        /** need help */
        PLEA;

        boolean asks() {
            return this == HAIL || this == SHOO || this == ROB || this == FOE || this == PLEA;
        }
    }

    enum Stage {
        /** seen, and nothing said yet */
        SEEN,
        /** somebody has called out and waits for an answer */
        ASKED,
        /** all is said: whatever comes next is for the player */
        KNOWN,
        /** the last word before the first blow */
        WARNED, FIGHT}

    /** One player and this party. */
    static final class One {
        final UUID player;
        Mood mood = Mood.PASS;
        Stage stage = Stage.SEEN;
        @Nullable
        Wanderer speaker;
        int since, patience, trust;
        /** has been told a second time, and has had the window before the eyes once */
        boolean again, shown;
        /** a robber or an enemy has already offered to stop */
        boolean spared;
        /** has been at blows with them already: no mistake any more */
        boolean fought;
        /** until when a blow of somebody who has not seen yet that they have stopped does not count */
        int truce = -1;
        /** what they have done to the player in this moment, and when it began */
        private float hurt;
        private int hurtAt = -100;
        /** gone too far to be seen, since when */
        int gone;

        One(UUID player) {
            this.player = player;
        }
    }

    private record Line(int at, Wanderer who, Component text, @Nullable Act act) {
    }

    private final Guide g;
    private final ServerLevel level;
    private final Map<UUID, One> with = new HashMap<>();
    private final List<Line> lines = new ArrayList<>();
    private int ticks;

    Meetings(Guide g) {
        this.g = g;
        this.level = g.level;
    }

    void close() {
        this.lines.clear();
        this.with.clear();
    }

    Guide g() {
        return this.g;
    }

    int now() {
        return this.ticks;
    }

    private final Set<String> done = new HashSet<>();

    /** Whether it is the first time that this happens between a player and this party, as long as they are here. */
    boolean first(ServerPlayer player, String what) {
        return this.done.add(player.getUUID() + what + (what.equals("join") ? this.ticks / 2400 : Minds.day(this.level)));
    }

    @Nullable
    One with(ServerPlayer player) {
        return this.with.get(player.getUUID());
    }

    One one(ServerPlayer player) {
        return this.with.computeIfAbsent(player.getUUID(), One::new);
    }

    /** Whether they stand still because of somebody. */
    boolean holds() {
        for (Wanderer w : this.g.folk) if (Folks.visitor(w) != null) return true;
        for (One o : this.with.values()) if (o.stage == Stage.ASKED && o.mood != Mood.PLEA || o.stage == Stage.WARNED) return true;
        return false;
    }

    boolean busy(Wanderer w) {
        for (One o : this.with.values()) if (o.speaker == w && (o.stage == Stage.ASKED || o.stage == Stage.WARNED)) return true;
        return false;
    }

    // ---- as time goes by

    void tick(int t) {
        this.ticks = t;
        if (!this.lines.isEmpty()) this.lines.removeIf(l -> {
            if (l.at > t) return false;
            if (l.who.awake() && !l.who.battle.on()) {
                Said.tell(l.who, l.text);
                if (l.act != null && l.who.doing() == null && l.who.stride.idle()) l.who.begin(new Work.Stands(l.act, 40));
            }
            return true;
        });
        if (t % 5 != 0) return;
        for (ServerPlayer player : this.level.players()) {
            One o = this.with.get(player.getUUID());
            if (player.isSpectator() || !player.isAlive()) {
                if (o != null) this.ends(player, o);
                continue;
            }
            double far = this.far(player);
            if (o == null) {
                if (far < 34 && !this.g.party.fellow(player.getUUID()) && this.sees(player, far)) this.notice(player);
                continue;
            }
            if (o.stage == Stage.FIGHT) this.fight(player, o, far);
            else if (far > 70) this.with.remove(player.getUUID());
            else if (!this.g.party.fellow(player.getUUID())) this.go(player, o, far);
        }
        this.with.keySet().removeIf(id -> this.level.getServer().getPlayerList().getPlayer(id) == null);
    }

    private double far(ServerPlayer player) {
        double best = 1.0E9;
        for (Wanderer w : this.g.folk) best = Math.min(best, w.distanceToSqr(player));
        return Math.sqrt(best);
    }

    private boolean sees(ServerPlayer player, double far) {
        if (player.isInvisible() || player.isCreative() && !tries) return false;
        double range = player.isCrouching() ? 9 : this.level.isDarkOutside() && this.level.getMaxLocalRawBrightness(player.blockPosition()) < 6 ? 17 : 32;
        if (far > range) return false;
        for (Wanderer w : this.g.folk) {
            if (!w.awake() || w.distanceToSqr(player) > range * range) continue;
            Vec3 way = player.position().subtract(w.position()).horizontal();
            // a glance behind now and then is part of the road
            if (way.length() > 7 && Vec3.directionFromRotation(0, w.getYHeadRot()).dot(way.normalize()) < 0.1 && w.getRandom().nextInt(5) > 0) continue;
            if (w.hasLineOfSight(player)) return true;
        }
        return false;
    }

    /** players in creative mode are met as well: only to try things out */
    static boolean tries;

    /** Two who walk together are met together. */
    private void notice(ServerPlayer player) {
        One o = this.one(player);
        o.since = this.ticks;
        for (ServerPlayer other : this.level.players()) if (other != player && other.distanceToSqr(player) < 24 * 24 && this.with.get(other.getUUID()) instanceof One known) {
            o.mood = known.mood.asks() && known.stage != Stage.KNOWN ? Mood.PASS : Mood.GREET;
            if (this.g.party.foe(other.getUUID())) {
                o.mood = Mood.FOE;
                this.attack(player, o);
                return;
            }
            o.stage = Stage.KNOWN;
            return;
        }
        o.mood = this.decide(player);
        if (this.g.folk.size() > 1 && o.mood != Mood.PASS && !this.g.fights()) {
            Wanderer a = this.any(null), b = this.any(a);
            if (a != null && b != null) this.talk(a, b, "seen." + (o.mood == Mood.ROB ? "rob" : o.mood == Mood.WARM && this.known(player) ? "friend" : o.mood == Mood.FOE ? "foe" : "any"), player);
        }
        for (Wanderer w : this.g.folk) if (w.awake()) w.getLookControl().setLookAt(player, 30, 30);
    }

    @Nullable
    private Wanderer any(@Nullable Wanderer but) {
        List<Wanderer> all = this.g.folk.stream().filter(w -> w != but && w.awake() && !w.battle.on()).toList();
        return all.isEmpty() ? null : all.get(this.level.getRandom().nextInt(all.size()));
    }

    // ---- what they make of somebody

    private boolean known(ServerPlayer player) {
        for (Soul s : this.g.party.folk) if (Parties.of(this.level).met(s.id, player.getUUID()).times() > 0 || Minds.own(player, s.id) >= 8) return true;
        return false;
    }

    /** What the best and the worst of them think of a player: friends speak up, and so do those who have a grudge. */
    int liking(ServerPlayer player) {
        int best = -100, worst = 100;
        for (Soul s : this.g.party.folk) {
            int own = Minds.own(player, s.id);
            best = Math.max(best, own);
            worst = Math.min(worst, own);
        }
        return worst <= -20 ? worst : best;
    }

    int regard(ServerPlayer player) {
        return this.g.party.home == null ? 0 : Realms.of(this.level).standing(this.g.party.home, player).regard();
    }

    private String how(ServerPlayer player) {
        String how = "";
        int day = -100;
        for (Soul s : this.g.party.folk) {
            Parties.Met m = Parties.of(this.level).met(s.id, player.getUUID());
            if (m.day() >= day && !m.how().isEmpty()) {
                day = m.day();
                how = m.how();
            }
        }
        return how;
    }

    /** the last thing that is decided for whoever tries things out */
    @Nullable
    static Mood forced;

    private Mood decide(ServerPlayer player) {
        Party p = this.g.party;
        if (forced != null) return forced;
        if (p.stage == Party.Stage.CAMP && this.g.folk.stream().filter(Wanderer::awake).count() == 0) return Mood.PASS;
        var dice = this.level.getRandom();
        int liking = this.liking(player), regard = this.regard(player), day = Minds.day(this.level);
        String how = this.how(player);
        float ratio = Threat.side(player) / Threat.of(player, p);
        // whoever has just come into the world is left to look around, and within a place nobody is stopped: that is for its guards
        boolean fresh = player.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.PLAY_TIME)) < 12000, peace = fresh || Realms.of(this.level).at(player.position()) != null;
        boolean hostile = RoamConfig.HOSTILE.get() && !peace, fighters = this.g.folk.stream().anyMatch(w -> w.job().fights || w.job() == dragonrealms.realm.Job.HUNTER || p.free());
        if (p.outlaw) {
            if (how.equals("paid") && p.folk.stream().anyMatch(s -> Parties.of(this.level).met(s.id, player.getUUID()).day() >= day - 2)) return Mood.PASS;
            return hostile && ratio < 1.9F ? Mood.ROB : Mood.PASS;
        }
        if (this.g.plea != null) return fresh ? Mood.PASS : Mood.PLEA;
        int bounty = p.home == null ? 0 : Realms.of(this.level).standing(p.home, player).bounty();
        if (hostile && fighters && (bounty >= 30 || regard <= -45 || how.equals("foe") && liking < -10) && ratio < 1.7F) return Mood.FOE;
        if (bounty > 0 || regard <= -20 || liking <= -15) return ratio > 1.7F ? Mood.PASS : peace ? Mood.WARY : Mood.SHOO;
        // whoever goes with one of a place that they are at war with
        if (p.home != null) for (Soul mate : Bonds.of(player).band(player.getUUID())) if (mate.realm != null && !mate.realm.centre().equals(p.home.centre()) && Accords.of(this.level).state(p.home, mate.realm) == Accords.State.WAR) return peace ? Mood.WARY : Mood.HAIL;
        if (liking >= 28 || how.equals("friend") || how.equals("fellow")) return Mood.WARM;
        if (how.equals("rude")) return Mood.WARY;
        if (fresh) return Mood.GREET;
        if (this.known(player)) return dice.nextInt(3) == 0 ? Mood.WARM : Mood.GREET;
        Wanderer first = this.g.head == null ? this.g.folk.getFirst() : this.g.head;
        boolean armed = player.getAttributeValue(Attributes.ATTACK_DAMAGE) > 4, night = this.level.isDarkOutside(), blood = Folks.bloody(player);
        int odd = (armed ? 12 : 0) + (night ? 22 : 0) + (blood ? 25 : 0) + (player.isCrouching() ? 20 : 0) + (Minds.is(first, Trait.SUSPICIOUS) ? 35 : 0) + (Minds.is(first, Trait.GRUMPY) ? 10 : 0) - (Minds.is(first, Trait.CHEERFUL) ? 15 : 0) - (Minds.is(first, Trait.KIND) ? 12 : 0) - Math.max(0, regard) / 2;
        if (Hero.of(player).born() && dragonheroes.Traits.race(player) == first.race()) odd -= 10;
        if (p.purpose.ordinal() >= Purpose.TRADE.ordinal() && p.purpose != Purpose.WANDER) odd += 12;
        // nor do people ask who somebody is of whom they think well at home
        if (!peace && !(p.home != null && regard >= 10) && dice.nextInt(100) < 26 + odd) return p.stage == Party.Stage.WORK && dice.nextInt(3) == 0 ? Mood.SHOO : Mood.HAIL;
        int warm = 30 + (Minds.is(first, Trait.CURIOUS) ? 25 : 0) + (Minds.is(first, Trait.GOSSIP) ? 15 : 0) + (Minds.is(first, Trait.KIND) ? 12 : 0) - (Minds.is(first, Trait.SHY) ? 30 : 0) + regard / 3;
        return dice.nextInt(100) < warm ? Mood.WARM : dice.nextInt(4) == 0 ? Mood.WARY : Mood.GREET;
    }

    Mood guess(ServerPlayer player) {
        return this.decide(player);
    }

    // ---- what they do about it

    private void go(ServerPlayer player, One o, double far) {
        if (this.g.fights()) return;
        switch (o.stage) {
            case SEEN -> {
                // others come first
                if (far > (o.mood == Mood.HAIL || o.mood == Mood.ROB || o.mood == Mood.FOE ? 17 : o.mood == Mood.PLEA ? 32 : 11) || this.ticks - o.since < 25) return;
                this.speaks(player, o);
            }
            case ASKED -> this.wait(player, o, far);
            case WARNED -> {
                if (far > 24) {
                    this.say(o, "gone");
                    this.peace(player, o, "rude");
                } else if (this.ticks - o.since > o.patience) this.attack(player, o);
                else if (o.speaker != null) o.speaker.getLookControl().setLookAt(player, 40, 40);
            }
            default -> {
            }
        }
    }

    private void speaks(ServerPlayer player, One o) {
        Wanderer who = null;
        for (Wanderer w : this.g.folk) if (w.awake() && !w.battle.on() && Folks.visitor(w) == null && !(w.doing() instanceof Plea.Lies)) {
            // whoever knows the player, or else the one who goes first
            if (who == null || Minds.own(player, w.soul()) > Minds.own(player, who.soul()) + 4 || w == this.g.head && Minds.own(player, who.soul()) < 5) who = w;
        }
        if (who == null) return;
        o.speaker = who;
        o.since = this.ticks;
        // enough whispered
        this.lines.clear();
        who.getLookControl().setLookAt(player, 40, 40);
        String name = player.getGameProfile().name();
        switch (o.mood) {
            case PASS -> o.stage = Stage.KNOWN;
            case GREET, WARY -> {
                o.stage = Stage.KNOWN;
                Said.tell(who, Speech.any(who, o.mood == Mood.WARY ? "wary" : this.known(player) ? "greet.again" : this.level.isDarkOutside() ? "greet.night" : "greet", name));
                this.wave(who, player, o.mood == Mood.WARY ? Act.LOOK : Act.WAVE);
                this.met(player, "greeted", null);
                if (o.mood == Mood.WARY) who.begin(new Shadow(player));
            }
            case WARM -> {
                o.stage = Stage.ASKED;
                o.patience = 260;
                Said.tell(who, Speech.any(who, Minds.own(player, who.soul()) >= 28 ? "warm.friend" : this.known(player) ? "warm.again" : "warm", name));
                this.wave(who, player, Act.WAVE);
            }
            default -> {
                o.stage = Stage.ASKED;
                o.patience = o.mood == Mood.ROB ? 420 : o.mood == Mood.FOE ? 360 : o.mood == Mood.PLEA ? 2400 : 560;
                if (o.mood == Mood.ROB) for (Wanderer w : this.g.folk) w.reveal();
                String key = switch (o.mood) {
                    case ROB -> "rob";
                    case FOE -> "foe";
                    case SHOO -> "shoo";
                    case PLEA -> "plea." + (this.g.plea == null ? "hurt" : this.g.plea.kind().id());
                    default -> "hail";
                };
                Said.tell(who, Speech.any(who, key, name, this.g.party.home == null ? "" : this.g.party.home.name()));
                Folks.shout(who);
                who.begin(null);
                who.stride.stop();
                Speech.hint(player, o.mood);
                Chimes.tell(player, Chimes.WHISTLE, 0.7F, o.mood == Mood.ROB || o.mood == Mood.FOE ? 0.7F : 1);
                if (o.mood == Mood.ROB || o.mood == Mood.FOE) this.surround(player, who);
            }
        }
    }

    private void wave(Wanderer who, ServerPlayer player, Act act) {
        who.turn(player.position(), 60);
        if (who.doing() == null || who.doing() instanceof Ways.March) who.begin(new Work.Stands(act, 35));
    }

    /** Somebody has asked something: closer to the player, with the window as soon as there is time for it; and once more if nothing comes back. */
    private void wait(ServerPlayer player, One o, double far) {
        Wanderer who = o.speaker;
        int t = this.ticks - o.since;
        if (who == null || !who.awake() || who.party != this.g.party) {
            o.stage = Stage.SEEN;
            o.since = this.ticks;
            return;
        }
        if (Folks.visitor(who) == player) {
            // nobody is hurried while reading
            o.since += 5;
            return;
        }
        who.getLookControl().setLookAt(player, 40, 40);
        boolean soft = o.mood == Mood.WARM || o.mood == Mood.PLEA;
        double close = who.distanceTo(player);
        if (far > (o.mood == Mood.ROB || o.mood == Mood.FOE ? 28 : o.mood == Mood.PLEA ? 44 : 24)) {
            if (o.mood == Mood.ROB && t < 200 && player.isSprinting()) {
                // whoever runs has something to lose: a short chase, and no more
                this.say(o, "rob.runs");
                this.attack(player, o);
                this.g.party.foes.put(player.getUUID(), this.level.getGameTime() + 260);
                return;
            }
            if (!soft) this.say(o, "gone");
            this.peace(player, o, soft ? "greeted" : "left");
            return;
        }
        if (t > 15 && !(who.doing() instanceof Speaks)) who.begin(new Speaks(player, o, o.mood == Mood.WARM ? Stride.WALK * 0.9 : Stride.WALK * 0.75));
        boolean time = player.tickCount - player.getLastHurtByMobTimestamp() > 80 && player.containerMenu == player.inventoryMenu && (player.onGround() || player.isInWater());
        // a window in the middle of a fight, a dig or a jump would be a trap: only whoever stands still is spoken to, the others click when they like
        time &= player.getKnownMovement().horizontalDistanceSqr() < 0.004 && !player.isUsingItem() && !player.isSwinging() && player.tickCount - player.getLastHurtMobTimestamp() > 100;
        // whoever only passes by is left in peace
        if (o.mood == Mood.WARM) time &= player.getLookAngle().dot(who.getEyePosition().subtract(player.getEyePosition()).normalize()) > 0.75;
        if (!o.shown && close < 5 && t > 30 && time && who.hasLineOfSight(player)) {
            Talk.Answer words = Speech.first(this, player, who, o);
            if (Talk.address(player, who, words)) o.shown = true;
            return;
        }
        if (t < o.patience) {
            if (!o.again && !soft && t > o.patience / 2) {
                o.again = true;
                this.say(o, o.mood == Mood.ROB ? "rob.again" : o.mood == Mood.FOE ? "foe.again" : o.mood == Mood.SHOO ? "shoo.again" : "hail.again");
            }
            return;
        }
        // no answer is an answer too
        switch (o.mood) {
            case ROB, FOE -> {
                if (!o.spared) this.warn(player, o);
                else {
                    // nobody finishes somebody who can hardly stand and does nothing
                    int has = player.getInventory().countItem(net.minecraft.world.item.Items.EMERALD);
                    if (o.mood == Mood.ROB && has > 0) Wares.pay(player, Math.min(has, 12));
                    this.say(o, o.mood == Mood.ROB ? "takes" : "gone");
                    this.peace(player, o, o.mood == Mood.ROB ? "paid" : "rude");
                }
            }
            case HAIL, SHOO -> {
                if (o.trust <= -30 && this.dares(player)) this.warn(player, o);
                else {
                    this.say(o, "mute");
                    this.peace(player, o, "rude");
                    if (who.doing() == null) who.begin(new Shadow(player));
                }
            }
            default -> this.peace(player, o, "greeted");
        }
    }

    boolean dares(ServerPlayer player) {
        return RoamConfig.HOSTILE.get() && Threat.side(player) / Threat.of(player, this.g.party) < 1.35F && this.g.folk.stream().anyMatch(w -> w.job().fights || Minds.is(w, Trait.BRAVE) || Minds.is(w, Trait.GREEDY));
    }

    private void say(One o, String key) {
        if (o.speaker != null) Said.tell(o.speaker, Speech.any(o.speaker, key));
    }

    /** All is well between them, for now. */
    void peace(ServerPlayer player, One o, String how) {
        o.stage = Stage.KNOWN;
        o.since = this.ticks;
        this.met(player, how, null);
        this.release();
    }

    void met(ServerPlayer player, String how, @Nullable String said) {
        for (Soul s : this.g.party.folk) Parties.of(this.level).meet(this.level, s.id, player.getUUID(), how, said);
    }

    private void release() {
        for (Wanderer w : this.g.folk) if (w.doing() instanceof Around) w.begin(null);
    }

    // ---- when it comes to blows

    /** The last word: some seconds to be somewhere else. */
    void warn(ServerPlayer player, One o) {
        o.stage = Stage.WARNED;
        o.since = this.ticks;
        o.patience = 90;
        this.say(o, o.mood == Mood.ROB ? "rob.now" : "warn");
        Speech.hint(player, null);
        Chimes.tell(player, Chimes.WHISTLE, 0.9F, 0.6F);
        if (o.speaker != null) this.surround(player, o.speaker);
    }

    void attack(ServerPlayer player, One o) {
        o.stage = Stage.FIGHT;
        o.fought = true;
        o.since = this.ticks;
        o.gone = 0;
        this.release();
        this.g.party.foes.put(player.getUUID(), this.level.getGameTime() + 1200);
        this.met(player, "foe", null);
        this.g.stop();
        if (this.g.camp != null) this.g.camp.alarm();
        // nobody is more than a match: neither with the blows nor with what they stand
        float side = Threat.side(player), most = Math.min(Threat.of(player) + 4, side * 1.1F / (1 + 0.7F * (this.g.folk.size() - 1))), mercy = Math.clamp(most, 0.45F, 1);
        for (Wanderer w : this.g.folk) {
            if (w.bond() != null && Threat.of(player, w.bond()) > most) {
                float share = w.getHealth() / w.getMaxHealth();
                dragonrealms.saga.Outfit.fit(w.bond(), Math.max(1, Math.round(most)));
                w.strengthen();
                w.setHealth(w.getMaxHealth() * share);
            }
            w.mercy = mercy;
            Folks.shut(w);
            if (!w.down()) w.battle.order(player);
        }
        for (ServerPlayer mate : this.level.players()) if (mate != player && mate.distanceToSqr(player) < 400 && !mate.isSpectator() && mate.isAlive() && !this.g.party.fellow(mate.getUUID())) {
            One other = this.one(mate);
            if (other.stage != Stage.FIGHT) {
                other.stage = Stage.FIGHT;
                other.mood = o.mood;
                other.since = this.ticks;
                this.g.party.foes.put(mate.getUUID(), this.level.getGameTime() + 1200);
            }
        }
        this.say(o, "attack");
        dragonheroes.Chronicle.learn(player, "travellers");
    }

    private void fight(ServerPlayer player, One o, double far) {
        Party p = this.g.party;
        if (!p.foe(player.getUUID()) || player.isCreative() && !tries) {
            this.ends(player, o);
            return;
        }
        // whoever has got away has got away
        boolean seen = far < 30 && this.g.folk.stream().anyMatch(w -> !w.down() && w.hasLineOfSight(player));
        o.gone = seen ? 0 : o.gone + 5;
        if (o.gone > 160 || far > 44) {
            this.say(o, "escaped");
            this.ends(player, o);
            return;
        }
        if (this.g.standing() == 0) return;
        for (Wanderer w : this.g.folk) if (!w.down() && w.battle.target() == null && w.distanceToSqr(player) < 30 * 30) w.battle.order(player);
        // the last one of several thinks better of it
        if (p.set > 1 && this.g.standing() == 1 && !p.outlaw && this.ticks % 100 == 0 && this.g.head != null && this.g.head.getHealth() < this.g.head.getMaxHealth() * 0.4F) {
            this.say(o, "yield");
            this.ends(player, o);
        }
    }

    /** They put the arms away. */
    void ends(ServerPlayer player, One o) {
        this.g.party.foes.remove(player.getUUID());
        o.stage = Stage.KNOWN;
        o.mood = Mood.WARY;
        for (Wanderer w : this.g.folk) if (w.battle.target() == player || w.battle.target() instanceof dragonrealms.bond.Companion) {
            w.battle.order(null);
            w.battle.stop();
        }
    }

    /** The player would not stand another blow: they stop once, and there is a choice again. @return whether they do */
    boolean spares(ServerPlayer player) {
        One o = this.with(player);
        if (o == null || o.spared || o.stage != Stage.FIGHT) return false;
        o.spared = true;
        o.truce = this.ticks + 90;
        this.ends(player, o);
        if (this.g.standing() == 0) return true;
        o.speaker = this.g.head;
        o.mood = this.g.party.outlaw ? Mood.ROB : Mood.FOE;
        o.stage = Stage.ASKED;
        o.shown = o.again = false;
        o.since = this.ticks;
        o.patience = 300;
        o.trust = 0;
        this.say(o, this.g.party.outlaw ? "spare.rob" : "spare");
        player.sendOverlayMessage(Speech.text("hint.spare").withColor(0xFFE08A));
        return true;
    }

    /** However many they are, there is time to see it coming: only so much in a second and a half. @return what is left of a blow */
    float share(ServerPlayer player, float damage) {
        One o = this.one(player);
        if (this.ticks - o.hurtAt > 30) {
            o.hurtAt = this.ticks;
            o.hurt = 0;
        }
        float left = Math.max(0, player.getMaxHealth() * 0.32F - o.hurt), does = Math.min(damage, Math.min(left, player.getMaxHealth() * 0.24F));
        o.hurt += does;
        return does;
    }

    /** A blow that may have been a mistake. */
    void push(ServerPlayer player, Wanderer who) {
        Said.tell(who, Speech.any(who, "push"));
        who.getLookControl().setLookAt(player, 60, 60);
        Minds.like(player, who.soul(), -4, "push");
        One o = this.one(player);
        o.trust -= 20;
    }

    /** One that was none. */
    void struck(ServerPlayer player, Wanderer who) {
        One o = this.one(player);
        o.speaker = who;
        if (o.stage == Stage.FIGHT) return;
        // they were being robbed: whoever hits first is no criminal
        boolean guilty = !(o.mood == Mood.ROB || o.mood == Mood.FOE && o.stage != Stage.SEEN);
        for (Wanderer w : this.g.folk) if (guilty) {
            Minds.remember(player, w, Deed.HURT);
            if (this.g.party.home != null) this.g.party.news.merge(player.getUUID(), -5, Integer::sum);
        }
        if (this.g.party.outlaw) for (Wanderer w : this.g.folk) w.reveal();
        this.attack(player, o);
    }

    void died(Wanderer who, @Nullable ServerPlayer slayer) {
        if (slayer == null) return;
        One o = this.with(slayer);
        boolean guilty = o != null && !this.g.party.outlaw && o.mood != Mood.FOE;
        for (Wanderer w : this.g.folk) Minds.remember(slayer, w.soul(), Deed.KILLED_FRIEND);
        if (guilty && this.g.party.home != null) this.g.party.news.merge(slayer.getUUID(), -30, Integer::sum);
        if (this.g.party.outlaw && this.g.folk.isEmpty()) Speech.freed(slayer, this.g.party);
    }

    // ---- standing around somebody

    private void surround(ServerPlayer player, Wanderer but) {
        int i = 0;
        for (Wanderer w : this.g.folk) if (w != but && !w.down() && w.awake()) w.begin(new Around(player, i++));
    }

    /** Face to face with somebody, as long as there is something to be answered. */
    private record Speaks(ServerPlayer player, One about, double pace) implements Doing {
        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (this.about.stage != Stage.ASKED || this.about.speaker != w || this.player.isRemoved()) return false;
            w.getLookControl().setLookAt(this.player, 40, 40);
            if (w.distanceToSqr(this.player) > 3.7 * 3.7) w.stride.go(this.player.position(), this.pace, 2);
            else {
                w.stride.stop();
                w.turn(this.player.position(), 20);
            }
            return true;
        }

        @Override
        public void end(Wanderer who) {
            who.stride.stop();
        }
    }

    /** At the side of somebody who is spoken to, not too close. */
    private record Around(ServerPlayer player, int place) implements Doing {
        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (this.player.isRemoved() || w.distanceToSqr(this.player) > 34 * 34) return false;
            Guide g = w.guide();
            Vec3 from = g == null || g.head == null ? w.position() : g.head.position(), way = from.subtract(this.player.position()).horizontal();
            if (way.lengthSqr() < 0.1) way = new Vec3(1, 0, 0);
            Vec3 to = this.player.position().add(way.normalize().yRot((this.place % 2 == 0 ? 1 : -1) * (0.9F + this.place / 2 * 0.7F)).scale(6));
            w.getLookControl().setLookAt(this.player, 40, 40);
            if (Ways.flat(w.position(), to) > 2) w.stride.go(to, Stride.WALK, 1);
            else {
                w.stride.stop();
                w.turn(this.player.position(), 15);
                w.act(Act.GUARD);
            }
            return true;
        }

        @Override
        public void end(Wanderer who) {
            who.act(Act.IDLE);
            who.stride.stop();
        }
    }

    /** Some way behind somebody, for a while, to see what they are up to. */
    private static final class Shadow implements Doing {
        private final ServerPlayer player;
        private int left = 700;

        Shadow(ServerPlayer player) {
            this.player = player;
        }

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            Guide g = w.guide();
            double far = w.distanceTo(this.player);
            if (--this.left < 0 || this.player.isRemoved() || far > 32 || g == null || g.head != null && g.head != w && g.head.distanceToSqr(w) > 24 * 24) return false;
            w.getLookControl().setLookAt(this.player, 30, 30);
            if (far > 13) w.stride.go(this.player.position(), Stride.WALK, 6);
            else {
                w.stride.stop();
                w.act(Act.LOOK);
                w.turn(this.player.position(), 10);
            }
            return true;
        }

        @Override
        public void end(Wanderer who) {
            who.act(Act.IDLE);
            who.stride.stop();
        }
    }

    // ---- words

    /** One of the talks of a list, line by line, between two of them. @param key roam.dragon_realms.KEY.N.0, .1, .2... */
    /** One line in a while. */
    void later(int ticks, Wanderer who, Component line, @Nullable Act act) {
        this.lines.add(new Line(this.ticks + ticks, who, line, act));
    }

    /** Whether somebody has not said everything yet. */
    boolean talking() {
        return !this.lines.isEmpty();
    }

    static boolean hostile(ServerLevel level) {
        return level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL;
    }

    void chat(Wanderer a, Wanderer b, String key) {
        this.talk(a, b, key, null);
    }

    private void talk(Wanderer a, Wanderer b, String key, @Nullable ServerPlayer about) {
        String k = "roam.dragon_realms." + key;
        int n = 0;
        while (Said.count(k + "." + n) > 0) n++;
        if (n == 0) return;
        k += "." + this.level.getRandom().nextInt(n);
        int many = Said.count(k);
        for (int i = 0; i < many; i++) {
            Wanderer who = i % 2 == 0 ? a : b;
            this.lines.add(new Line(this.ticks + i * 62, who, Component.translatable(k + "." + i, (who == a ? b : a).bond() == null ? "" : (who == a ? b : a).bond().shortName(), about == null ? "" : about.getGameProfile().name()), null));
        }
        if (!a.isSleeping()) a.getLookControl().setLookAt(b, 20, 20);
        if (!b.isSleeping()) b.getLookControl().setLookAt(a, 20, 20);
    }

    /** What a player is worth to them, for those who try things out. */
    String state(ServerPlayer player) {
        One o = this.with(player);
        return (o == null ? "unseen" : o.mood + "/" + o.stage + " trust " + o.trust) + " liking " + this.liking(player) + " how " + this.how(player) + String.format(Locale.ROOT, " side %.1f against %.1f", Threat.side(player), Threat.of(player, this.g.party)) + " level " + Stat.level(Hero.of(player));
    }
}
