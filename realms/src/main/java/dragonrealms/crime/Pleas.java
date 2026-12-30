package dragonrealms.crime;

import dragonrealms.DragonRealms;
import dragonrealms.faith.Devotion;
import dragonrealms.people.Citizen;
import dragonrealms.people.Talk;
import dragonrealms.people.Topic;
import dragonrealms.realm.Job;
import dragonrealms.realm.Realms;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/** What one can ask of those who keep the law: leave to come in, and to pay what one owes. */
public final class Pleas {
    private Pleas() {
    }

    public static void register(IEventBus bus) {
        Pockets.register(bus);
        Amends.register(bus);
        bus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(Pleas::options));
    }

    private static boolean keeper(Citizen who) {
        return who.realm() != null && (who.job() == Job.GUARD || who.job() == Job.LORD);
    }

    private static Realms.Standing standing(ServerPlayer player, Citizen who) {
        return Realms.of(player.level()).standing(who.realm(), player);
    }

    private static void options() {
        Talk.option(Topic.HELP, DragonRealms.id("ask_leave"), 50, 84, Law.text("plea.leave"),
                (player, who) -> keeper(who) && who.realm().kind().walled() && standing(player, who).leave() <= player.level().getGameTime() && !Law.passes(player, who.realm()) && !Devotion.of(player).in(who.realm().faith()),
                (player, who) -> Talk.Answer.say(Law.ask(player, who.realm())));
        Talk.options(Topic.HELP, 51, (player, who) -> !keeper(who) || standing(player, who).bounty() <= 0 ? java.util.List.of() : java.util.List.of(new Talk.Choice(DragonRealms.id("pay_fine"), Law.text("plea.fine"), Component.translatable("talk." + DragonRealms.ID + ".emeralds", standing(player, who).bounty()), true,
                () -> Talk.Answer.say(Law.settle(player, who.realm()) ? Law.text("plea.fine.paid") : Law.text("plea.fine.poor"))).now(92)));
        Amends.options();
        Quests.options();
        dragonrealms.people.Town.onCaught = (who, player) -> who.realm() != null && Law.commit(player, who.realm(), Crime.MURDER, 0, null);
    }
}
