package dragonrealms.people;

import dragonrealms.DragonRealms;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.realm.Job;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** The small questions: what are you doing, will you come with me for a moment, wait here for me. Only to those of whom it makes sense to ask it. */
final class Asks {
    /** how long somebody goes along who has work to do, and how long they wait */
    private static final int WALKS = 4800, WAITS = 2400;

    private Asks() {
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("talk." + DragonRealms.ID + "." + key, with);
    }

    static void register() {
        for (String kind : new String[]{Talk.FOLK, Talk.MATE}) Talk.options(kind, Topic.TALK, 11, (player, who) -> who.isCaptive() || who.outlaw() ? List.of() : List.of(new Choice(DragonRealms.id("doing"), text("doing"), null, true, () -> {
            Voices.murmur(who);
            if (!who.bonded()) Minds.like(player, who, 1, "doing");
            return Answer.say(Report.answer(who));
        }).now(12)));
        Talk.options(Topic.US, 42, Asks::along);
    }

    /** Why they cannot leave now, as the end of the name of a text; or null if nothing keeps them. */
    static String tied(ServerPlayer player, Citizen who) {
        ServerLevel level = player.level();
        if (who.job().fights) return "guard";
        if (who.job() == Job.LORD) return "lord";
        Routine.Errand e = who.routine.errand();
        if (e != null && e.worship || who.job() == Job.PRIEST && Routine.hour(level) > 11000 && Routine.hour(level) < 13600) return "service";
        if (who.town.alerted() || level.isDarkOutside() && who.mind.is(Trait.SHY)) return "danger";
        if (e != null && (e.urgent || !e.load.isEmpty() && e.arrived < 0)) return "busy";
        if (who.getHealth() < who.getMaxHealth() * 0.5F) return "hurt";
        return null;
    }

    private static List<Choice> along(ServerPlayer player, Citizen who) {
        if (who.bonded() || who.town == null || who.guest || !who.role().isEmpty() || !who.fair() || who.isCaptive() || who.outlaw()) return List.of();
        long now = player.level().getGameTime();
        if (who.routine.follows(player)) return List.of(new Choice(DragonRealms.id("walk/wait"), text("walk.wait"), null, true, () -> {
            who.routine.waitsFor(player, WAITS);
            return Answer.bye(Said.pick("talk." + DragonRealms.ID + ".walk.waits", who.getRandom()));
        }).now(87), new Choice(DragonRealms.id("walk/thanks"), text("walk.thanks"), null, true, () -> {
            who.routine.release();
            Minds.like(player, who, 2, "walk");
            return Answer.bye(Said.pick("talk." + DragonRealms.ID + ".walk.bye", who.getRandom()));
        }).now(88));
        // only to somebody whom one knows a little: a stranger is not taken along like a dog
        if (Minds.own(player, who.soul()) < 6 || Minds.liking(player, who) < 8 || who.routine.follows()) return List.of();
        boolean waited = who.routine.waitingFor(player);
        String tied = tied(player, who);
        return List.of(new Choice(DragonRealms.id("walk"), text(waited ? "walk.on" : "walk"), tied == null ? text("walk.hint") : text("walk.tied." + tied), tied == null, () -> {
            who.accompany(player, now + WALKS);
            return Answer.bye(Said.pick("talk." + DragonRealms.ID + ".walk.yes", who.getRandom()));
        }).now(waited ? 86 : 24));
    }
}
