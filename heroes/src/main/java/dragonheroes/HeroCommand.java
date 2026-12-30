package dragonheroes;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.function.Consumer;

/** /heroe runes|stat|race|vocation|rebirth|reset|gift &lt;players&gt; ... Operators only. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class HeroCommand {
    private HeroCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var race = Commands.argument("targets", EntityArgument.players());
        for (Race r : Race.values()) race.then(Commands.literal(r.id()).executes(c -> race(c, r, 0, 0, 0))
                .then(Commands.argument("shape", IntegerArgument.integer(0, Race.SHAPES - 1)).then(Commands.argument("main", IntegerArgument.integer(0, 7)).then(Commands.argument("accent", IntegerArgument.integer(0, 5))
                        .executes(c -> race(c, r, IntegerArgument.getInteger(c, "shape"), IntegerArgument.getInteger(c, "main"), IntegerArgument.getInteger(c, "accent")))))));
        var vocation = Commands.argument("targets", EntityArgument.players());
        for (Vocation v : Vocation.values()) vocation.then(Commands.literal(v.id()).executes(c -> each(c, p -> {
            Growth.become(p, Hero.of(p).look(), v);
        })));
        var stat = Commands.argument("targets", EntityArgument.players());
        for (Stat s : Stat.values()) stat.then(Commands.literal(s.id()).then(Commands.argument("points", IntegerArgument.integer(0, Stat.MOST)).executes(c -> each(c, p -> {
            Hero hero = Hero.of(p);
            Growth.set(p, hero.with(s.ordinal(), Math.max(0, IntegerArgument.getInteger(c, "points") - Stat.base(hero.vocation(), s))));
        }))));
        var mastery = Commands.argument("targets", EntityArgument.players());
        for (Weapon w : Weapon.values()) mastery.then(Commands.literal(w.id()).then(Commands.argument("level", IntegerArgument.integer(0, Weapon.MOST)).executes(c -> each(c, p -> {
            int xp = 0;
            for (int i = 0; i < IntegerArgument.getInteger(c, "level"); i++) xp += Weapon.price(i);
            java.util.Map<String, Integer> all = new java.util.HashMap<>(p.getData(Content.MASTERY));
            all.put(w.id(), xp);
            p.setData(Content.MASTERY, java.util.Map.copyOf(all));
        }))));
        var talent = Commands.argument("targets", EntityArgument.players());
        talent.then(Commands.literal("clear").executes(c -> each(c, p -> p.setData(Content.TALENTS, new Talents.Chosen(java.util.List.of(), java.util.List.of())))));
        for (Talent t : Talent.values()) talent.then(Commands.literal(t.id()).executes(c -> each(c, p -> {
            java.util.List<String> owned = new java.util.ArrayList<>(p.getData(Content.TALENTS).owned());
            owned.remove(t.id());
            owned.addFirst(t.id());
            p.setData(Content.TALENTS, new Talents.Chosen(java.util.List.copyOf(owned), java.util.List.of()));
        })));
        event.getDispatcher().register(Commands.literal("heroe").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(Commands.literal("runes").then(Commands.argument("targets", EntityArgument.players()).then(Commands.argument("amount", IntegerArgument.integer())
                        .executes(c -> each(c, p -> Growth.set(p, Hero.of(p).withRunes(Hero.of(p).runes() + IntegerArgument.getInteger(c, "amount"))))))))
                .then(Commands.literal("race").then(race)).then(Commands.literal("vocation").then(vocation)).then(Commands.literal("stat").then(stat))
                .then(dragonheroes.tale.TaleCommand.build())
                .then(Commands.literal("chronicle").then(Commands.argument("targets", EntityArgument.players()).executes(c -> each(c, Chronicle::all))))
                .then(Commands.literal("rebirth").then(Commands.argument("targets", EntityArgument.players()).executes(c -> each(c, p -> p.setData(Content.REBIRTH, true)))))
                .then(Commands.literal("ready").then(Commands.argument("targets", EntityArgument.players()).executes(c -> each(c, p -> {
                    p.setData(Content.GIFT, Gifts.Wait.NONE);
                    p.setData(Content.CRAFT, new Crafts.Craft(0, 1, p.getData(Content.CRAFT).way()));
                }))))
                .then(Commands.literal("craft").then(Commands.argument("targets", EntityArgument.players()).executes(c -> each(c, Crafts::use))
                        .then(Commands.argument("way", IntegerArgument.integer(0, 2)).executes(c -> each(c, p -> p.setData(Content.CRAFT, new Crafts.Craft(0, 1, IntegerArgument.getInteger(c, "way"))))))))
                .then(Commands.literal("mastery").then(mastery)).then(Commands.literal("talent").then(talent)).then(Commands.literal("gesta").then(Commands.argument("targets", EntityArgument.players()).then(Commands.argument("what", net.minecraft.commands.arguments.StringArgument.word())
                        .then(Commands.argument("count", IntegerArgument.integer(1)).executes(c -> each(c, p -> Gestas.did(p, net.minecraft.commands.arguments.StringArgument.getString(c, "what"), IntegerArgument.getInteger(c, "count"))))))))
                .then(Commands.literal("reset").then(Commands.argument("targets", EntityArgument.players()).executes(c -> each(c, p -> {
                    p.setData(Content.KIT, false);
                    Growth.set(p, Hero.UNBORN);
                })))));
    }

    private static int race(CommandContext<CommandSourceStack> c, Race race, int shape, int main, int accent) throws CommandSyntaxException {
        return each(c, p -> {
            Hero hero = Hero.of(p);
            Growth.set(p, new Hero(true, new Look(race, shape, main, accent), hero.vocation().isEmpty() ? Vocation.WANDERER.id() : hero.vocation(), hero.stats(), hero.runes(), hero.title()));
        });
    }

    private static int each(CommandContext<CommandSourceStack> c, Consumer<ServerPlayer> what) throws CommandSyntaxException {
        var players = EntityArgument.getPlayers(c, "targets");
        for (ServerPlayer player : players) {
            what.accept(player);
            Hero hero = Hero.of(player);
            c.getSource().sendSuccess(() -> Component.translatable("commands." + DragonHeroes.ID + ".done", player.getDisplayName(), hero.look().race().title(), Component.translatable("vocation." + DragonHeroes.ID + "." + (hero.vocation().isEmpty() ? "none" : hero.vocation())),
                    Stat.level(hero), hero.runes()), true);
        }
        return players.size();
    }
}
