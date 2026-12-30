package dragonrealms.crime;

import net.minecraft.commands.arguments.IntegerArgument;
import dragonheroes.Race;
import dragonrealms.DragonRealms;
import dragonrealms.build.Builds;
import dragonrealms.people.People;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** For those who run a server, and for trying the law out: how a player stands with the place they are in, and a place without houses. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class LawCommand {
    private LawCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var folk = Commands.literal("folk");
        for (Job job : Job.values()) folk.then(Commands.literal(job.id()).executes(c -> {
            ServerPlayer player = c.getSource().getPlayerOrException();
            Realm realm = Realms.of(player.level()).at(player.position());
            var one = realm == null ? null : People.reinforce(player.level(), realm, job, player.position());
            if (one == null) return 0;
            BlockPos at = player.blockPosition().relative(player.getDirection(), 4);
            one.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, player.getYRot(), 0);
            return 1;
        }));
        var errand = Commands.literal("errand");
        for (String kind : new String[]{Errand.ESCORT, Errand.RESCUE, Errand.CASE, Errand.RUSH, Errand.GUARD, Errand.HUNT, "story0", "story1", "story2", "story3"}) errand.then(Commands.literal(kind).executes(c -> {
            ServerPlayer player = c.getSource().getPlayerOrException();
            Realm realm = Realms.of(player.level()).at(player.position());
            if (realm == null) return 0;
            Errands.take(player, realm, Quests.sample(player.level(), realm, kind, 1));
            Errand e = Errands.of(player).active().getLast();
            c.getSource().sendSuccess(() -> Component.empty().append(e.text()).append(" @ " + e.where().toShortString() + " " + e.tag()), false);
            return 1;
        }));
        event.getDispatcher().register(Commands.literal("reino").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(Commands.literal("law")
                .then(Commands.literal("standing").executes(c -> tell(c.getSource())).then(Commands.argument("regard", IntegerArgument.integer(-100, 100)).then(Commands.argument("bounty", IntegerArgument.integer(0, 9999)).executes(c -> {
                    ServerPlayer player = c.getSource().getPlayerOrException();
                    Realms realms = Realms.of(player.level());
                    Realm realm = realms.at(player.position());
                    if (realm != null) realms.set(realm, player, new Realms.Standing(IntegerArgument.getInteger(c, "regard"), IntegerArgument.getInteger(c, "bounty"), IntegerArgument.getInteger(c, "regard") < 0 ? 0 : player.level().getGameTime() + 48000, player.level().getGameTime(), player.level().getGameTime(), 0));
                    return tell(c.getSource());
                }))))
                .then(Commands.literal("found").executes(c -> {
                    ServerPlayer player = c.getSource().getPlayerOrException();
                    Realms.of(player.level()).meet(new Realm(Kind.TOWN, Race.HUMAN, Faith.CATHOLIC, player.blockPosition(), player.getRandom().nextLong()));
                    return tell(c.getSource());
                }))
                .then(Commands.literal("chest").executes(c -> {
                    ServerPlayer player = c.getSource().getPlayerOrException();
                    ServerLevel level = player.level();
                    BlockPos at = player.blockPosition().relative(player.getDirection(), 2);
                    level.setBlockAndUpdate(at, Blocks.CHEST.defaultBlockState());
                    if (!(level.getBlockEntity(at) instanceof ChestBlockEntity chest)) return 0;
                    chest.setData(Builds.OWNED, true);
                    for (int i = 0; i < 5; i++) chest.setItem(i, new ItemStack(i == 0 ? Items.DIAMOND : Items.GOLD_INGOT, 2 + i));
                    return 1;
                }))
                .then(folk).then(errand)));
    }

    private static int tell(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Realms realms = Realms.of(player.level());
        Realm realm = realms.at(player.position());
        if (realm == null) return 0;
        Realms.Standing now = realms.standing(realm, player);
        source.sendSuccess(() -> Component.literal(realm.name() + ": ").append(Law.text("command", now.regard(), now.bounty())), false);
        return 1;
    }
}
