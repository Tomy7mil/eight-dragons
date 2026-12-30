package dragonrealms.people;

import dragonrealms.bond.Companion;
import dragonrealms.bond.Soul;
import dragonrealms.roam.Wanderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What somebody is doing, in words. It is never made up: it comes from what they are really at and where they are really going, the same thing that moves their legs.
 * Every thing there is to do has an {@link Aim}, whose texts say it in the four ways in which it is needed: to go and do it, that they do it, that I do it, and that I have done it.
 */
public final class Report {
    private static final String KEY = "doing.dragon_realms.";

    private Report() {
    }

    /**
     * Something that somebody has set out to do.
     *
     * @param with names of people, things and places, in the order of the text
     */
    record Aim(String what, Object... with) {
        private MutableComponent text(String way) {
            return Component.translatable(KEY + this.what + way, this.with);
        }

        /** "Barre la taberna" */
        MutableComponent they() {
            return this.text(".they");
        }

        /** "Barro la taberna" */
        MutableComponent me() {
            return this.text(".me");
        }

        /** "barrer la taberna" */
        MutableComponent to() {
            return this.text(".to");
        }

        /** "acostarme", where the other one is "acostarse" */
        MutableComponent mine() {
            return this.text(".mine");
        }

        /** "he barrido la taberna" */
        MutableComponent done() {
            return this.text(".done");
        }

        boolean same(@Nullable Aim other) {
            return other != null && other.what.equals(this.what);
        }
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable(KEY + key, with);
    }

    static Component name(Citizen who) {
        String all = who.getName().getString();
        int space = all.indexOf(' ');
        return Component.literal(space < 0 ? all : all.substring(0, space));
    }

    static Component name(LivingEntity who) {
        return who instanceof Citizen c ? name(c) : who instanceof Player p ? Component.literal(p.getGameProfile().name()) : who.getType().getDescription();
    }

    /** The names of beasts are the names of a kind, and go into the sentence in another way. */
    private static String beast(String what, LivingEntity other) {
        return other instanceof Citizen || other instanceof Player ? what : what + ".beast";
    }

    /** What is seen of it: "Va a comer a la taberna" while they are on the way, and then "Come en la taberna". */
    private static Component they(Routine.Errand e) {
        if (e.aim == null) return text("busy.they");
        if (e.arrived >= 0 || e.aim.what.startsWith("load.")) return e.aim.they();
        return text(e.speed > 1.1 ? "runs" : "goes", e.aim.to());
    }

    private static Component me(Routine.Errand e) {
        if (e.aim == null) return text("busy.me");
        if (e.arrived >= 0 || e.aim.what.startsWith("load.")) return e.aim.me();
        return text("goes.me", e.aim.mine());
    }

    /** What has nothing to do with their day: fights, fears, somebody they walk with... or null. */
    @Nullable
    private static Aim apart(ServerLevel level, Citizen w) {
        if (w.isCaptive()) return new Aim(w.role().equals("soldier") ? "yields" : "wounded");
        if (w.isSleeping()) return new Aim("sleep");
        if (!w.awake()) return new Aim("stunned");
        LivingEntity foe = w.fight.target();
        if (foe != null) return new Aim(w.fight.friendly() ? "spar" : foe instanceof Player && !w.outlaw() ? "chase" : beast("fight", foe), name(foe));
        if (w.fight.seeks()) return new Aim("search");
        if (w.fear.on()) return w.fear.telling() ? new Aim("tell") : w.fear.of() == null ? new Aim("fright") : new Aim(beast("flee", w.fear.of()), name(w.fear.of()));
        if (w.taken > 0) return new Aim("prisoner");
        if (w.drive != null) return new Aim("evening");
        if (w.call != null) return new Aim("call", name(w.call.to));
        if (w.errandTo != null) return new Aim("call", name(w.errandTo));
        // whoever is up to no good does not say what it is, but one sees that there is something
        if (w.heist != null) return new Aim("sly");
        LivingEntity lead = w.routine.lead();
        if (lead != null) return new Aim("walk", name(lead));
        if (w.routine.playing()) return new Aim("lute");
        if (w.routine.posed()) return new Aim("posted");
        if (w.routine.travels()) return new Aim(w.role().equals("caravan") ? "caravan" : w.role().equals("pilgrim") || w.role().equals("priest") ? "pilgrim" : w.guest && w.spot != null ? "leaves" : "road");
        if (w.guest && w.routine.errand() == null) return new Aim(w.role().equals("collector") || w.role().equals("envoy") ? "envoy" : w.role().equals("peddler") || w.role().equals("trader") ? "sells" : "visits");
        return null;
    }

    /** One line about what they are doing now, as others see it; null if there is nothing to say. */
    @Nullable
    public static Component now(Citizen who) {
        if (!(who.level() instanceof ServerLevel level) || !who.isAlive()) return null;
        if (who instanceof Wanderer w) return wanderer(w);
        if (who instanceof Companion c) return mate(c, false);
        Aim apart = apart(level, who);
        if (apart != null) return apart.they();
        Routine.Errand e = who.routine.errand();
        return e == null ? text("thinks.they") : they(e);
    }

    // ---- those who go with a player, and those of the road

    @Nullable
    private static Component mate(Companion c, boolean me) {
        Soul soul = c.bond();
        if (soul == null) return null;
        String way = me ? ".me" : ".they";
        LivingEntity lead = c.lead();
        Component name = lead == null ? Component.empty() : name(lead);
        if (c.down()) return text("mate.down" + way);
        if (c.isSleeping()) return text("sleep" + way);
        LivingEntity foe = c.battle().target();
        if (foe != null) return text(beast("fight", foe) + way, name(foe));
        if (c.drive != null) return text("evening" + way);
        Busy busy = c.busy();
        if (busy == Busy.FOLLOW || busy == Busy.NOTHING || busy == Busy.LOST) {
            if (soul.life == Soul.Life.HOME) return text(leisure(c.act(), "mate.home") + way);
            if (busy == Busy.LOST) return text("mate.lost" + way);
            if (c.act() != Act.IDLE) return text(leisure(c.act(), "mate.follow") + way, name);
            return text("mate.follow" + way, name);
        }
        if (busy == Busy.WAIT && c.act() != Act.IDLE) return text(leisure(c.act(), "mate.wait") + way, name);
        return text("busy." + busy.name().toLowerCase(java.util.Locale.ROOT) + way, name);
    }

    /** What the body does when there is nothing else to do. */
    private static String leisure(Act act, String otherwise) {
        return switch (act) {
            case READ -> "mate.read";
            case CARVE -> "mate.carve";
            case EAT, PICNIC -> "mate.eat";
            case SWEEP -> "mate.sweep";
            case STIR -> "mate.cook";
            case SIT, LEAN, LOUNGE -> "mate.rest";
            case CROUCH -> "mate.crouch";
            case LOOK -> "mate.look";
            default -> otherwise;
        };
    }

    @Nullable
    private static Component wanderer(Wanderer w) {
        LivingEntity foe = w.battle().target();
        Busy busy = w.busy();
        if (foe != null && busy == Busy.FIGHT) return text(beast("fight", foe) + ".they", name(foe));
        if (busy == Busy.WAIT) return text("band.wait");
        if (busy == Busy.NOTHING || busy == Busy.WALK || busy == Busy.LEAD) return text(w.bound() == null ? "road.they" : "band." + w.bound());
        return text("busy." + busy.name().toLowerCase(java.util.Locale.ROOT) + ".they", Component.empty());
    }

    // ---- to somebody who asks

    /** "¿Qué haces?": what it is now, what was before, and what comes after it. */
    public static Component answer(Citizen who) {
        if (!(who.level() instanceof ServerLevel level)) return Component.empty();
        if (who instanceof Wanderer w) return text("band.me", java.util.Objects.requireNonNullElse(wanderer(w), Component.empty()));
        if (who instanceof Companion c) return java.util.Objects.requireNonNullElse(mate(c, true), Component.empty());
        Aim apart = apart(level, who);
        List<Component> all = new ArrayList<>();
        Routine.Errand e = who.routine.errand();
        all.add(apart != null ? text("now", apart.me()) : text("now", e == null ? text("thinks.me") : me(e)));
        Aim now = apart != null ? apart : e == null ? null : e.aim, before = who.routine.before();
        if (before != null && !before.same(now)) all.add(text("before", before.done()));
        Aim next = who.routine.next(level);
        if (next != null && !next.same(now)) all.add(text("next", next.mine()));
        MutableComponent said = Component.empty();
        for (int i = 0; i < all.size(); i++) {
            if (i > 0) said.append(" ");
            said.append(all.get(i));
        }
        return said;
    }
}
