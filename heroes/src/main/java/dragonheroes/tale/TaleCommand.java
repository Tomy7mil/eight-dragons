package dragonheroes.tale;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dragonheroes.Content;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.function.Consumer;

/** /heroe historia &lt;players&gt; info|start|rest|reset|old|do &lt;mission&gt;|to &lt;mission&gt;|show &lt;chapter&gt;: for trying the story out. */
public final class TaleCommand {
    private TaleCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        var who = Commands.argument("targets", EntityArgument.players());
        who.then(Commands.literal("info").executes(c -> each(c, _ -> {
        })));
        who.then(Commands.literal("start").executes(c -> each(c, p -> Tales.begin(p, false))));
        who.then(Commands.literal("rest").executes(c -> each(c, p -> Tales.act(p, "rest", ""))));
        who.then(Commands.literal("reset").executes(c -> each(c, p -> {
            p.setData(Content.TALE, Tale.NONE);
            Finder.forget(p.getUUID());
            Tales.begin(p, true);
        })));
        // as if somebody came with a world of before
        who.then(Commands.literal("old").executes(c -> each(c, p -> {
            p.setData(Content.TALE, Tale.NONE.state(Tale.OFFERED));
            Finder.forget(p.getUUID());
        })));
        var one = Commands.literal("do");
        var to = Commands.literal("to");
        for (Story.Mission m : Story.missions()) {
            one.then(Commands.literal(m.id()).executes(c -> each(c, p -> {
                if (!m.scene().isEmpty()) Tales.seen(p, m.scene());
                Tales.finish(p, m, "", true);
                Tales.settle(p);
            })));
            to.then(Commands.literal(m.id()).executes(c -> each(c, p -> to(p, m))));
        }
        who.then(one).then(to);
        var show = Commands.literal("show");
        for (Story.Chapter ch : Story.chapters()) show.then(Commands.literal(ch.id()).executes(c -> each(c, p -> net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new News(List.of(new News.Bit(News.END, ch.id(), "", 0), new News.Bit(News.OPEN, ch.id(), "", 0)))))));
        who.then(show);
        return Commands.literal("historia").then(who);
    }

    /** Everything before it is done, without being paid. */
    private static void to(ServerPlayer player, Story.Mission mission) {
        Tale tale = Tale.of(player).follow("").aside(List.of()).state(Tale.ON);
        boolean before = true;
        List<String> done = new java.util.ArrayList<>(), told = new java.util.ArrayList<>();
        for (Story.Chapter c : Story.chapters()) {
            if (before) told.add(c.id());
            for (Story.Mission m : c.missions()) {
                if (m == mission) before = false;
                if (before && !m.side()) done.add(m.id());
            }
            if (before) told.add("end." + c.id());
        }
        if (mission.id().equals(Story.chapter(mission.chapter()).main().getFirst().id())) told.remove(mission.chapter());
        player.setData(Content.TALE, new Tale(Tale.ON, List.copyOf(done), List.of(), List.copyOf(told), tale.counts(), mission.side() ? mission.id() : "", tale.together(), "", tale.seen()));
        Finder.renew(player);
        Tales.settle(player);
    }

    private static int each(CommandContext<CommandSourceStack> c, Consumer<ServerPlayer> what) throws CommandSyntaxException {
        var players = EntityArgument.getPlayers(c, "targets");
        for (ServerPlayer p : players) {
            what.accept(p);
            Tale t = Tale.of(p);
            Story.Mission now = Story.now(t);
            c.getSource().sendSuccess(() -> Component.literal(p.getGameProfile().name() + ": state " + t.state() + ", done " + t.done().size() + ", now " + (now == null ? "-" : now.id()) + ", aside " + t.aside() + ", counts " + t.counts() + ", " + Finder.look(p)), false);
        }
        return players.size();
    }
}
