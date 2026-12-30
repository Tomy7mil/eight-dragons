package dragonrealms.faith;

import com.mojang.brigadier.Command;
import net.minecraft.commands.arguments.IntegerArgument;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dragonheroes.Race;
import dragonrealms.DragonRealms;
import dragonrealms.faith.block.Fitting;
import dragonrealms.faith.block.ShrineEntity;
import dragonrealms.faith.mob.Knight;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /faith, for those who may cheat: join, leave, points, bless, service, crusade, knight, altar. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class FaithCommand {
    private interface Deed {
        void of(ServerPlayer player, ServerLevel level) throws CommandSyntaxException;
    }

    private FaithCommand() {
    }

    private static Command<CommandSourceStack> run(Deed deed) {
        return context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            deed.of(player, player.level());
            return 1;
        };
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("faith").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)), join = Commands.literal("join"), bless = Commands.literal("bless"), altar = Commands.literal("temple"), knight = Commands.literal("knight"), ask = Commands.literal("ask");
        for (Faith faith : Faith.values()) {
            join.then(Commands.literal(faith.id()).executes(run((player, _) -> {
                Devotions.set(player, Devotion.NONE);
                Devotions.join(player, faith);
            })));
            bless.then(Commands.literal(faith.id()).executes(run((player, _) -> Devotions.bless(player, faith, Devotions.BLESSING))));
            altar.then(Commands.literal(faith.id()).executes(run((player, level) -> show(player, level, faith))));
            ask.then(Commands.literal(faith.id()).executes(run((player, level) -> {
                Realm realm = Realms.of(level).at(player.position());
                for (Clergy.Option option : Clergy.options(player, faith, realm)) player.sendSystemMessage(Component.literal((option.open() ? "+ " : "- ") + option.id() + ": ").append(option.label()).append(" (").append(option.hint()).append(")"));
            })).then(Commands.argument("what", net.minecraft.commands.arguments.StringArgument.word()).executes(context -> {
                ServerPlayer player = context.getSource().getPlayerOrException();
                Component said = Clergy.choose(player, faith, Realms.of(player.level()).at(player.position()), net.minecraft.commands.arguments.StringArgument.getString(context, "what"), null);
                player.sendSystemMessage(said == null ? Component.literal("-") : said);
                return 1;
            })));
        }
        for (Knight.Order order : Knight.Order.values()) {
            LiteralArgumentBuilder<CommandSourceStack> one = Commands.literal(order.id()).executes(run((player, level) -> put(player, level, order, Race.HUMAN)));
            if (order == Knight.Order.WARDEN) for (Race race : Race.values()) one.then(Commands.literal(race.id()).executes(run((player, level) -> put(player, level, order, race))));
            knight.then(one);
        }
        event.getDispatcher().register(root.then(join).then(bless).then(altar).then(knight).then(ask).then(Commands.literal("leave").executes(run((player, _) -> Devotions.leave(player))))
                .then(Commands.literal("points").then(Commands.argument("amount", IntegerArgument.integer(-10000, 10000)).executes(context -> {
                    Devotions.add(context.getSource().getPlayerOrException(), IntegerArgument.getInteger(context, "amount"));
                    return 1;
                }))).then(Commands.literal("service").executes(run((player, level) -> {
                    for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-16, -5, -16), player.blockPosition().offset(16, 5, 16)))
                        if (level.getBlockState(p).getBlock() instanceof Fitting f && f.role == dragonrealms.faith.block.Role.ALTAR && level.getBlockEntity(p) instanceof ShrineEntity shrine) Rites.begin(level, shrine, f.faith);
                }))).then(Commands.literal("crusade").executes(run((player, level) -> {
                    Realm realm = Realms.of(level).at(player.position());
                    if (realm == null || realm.faith() == Faith.OLD) player.sendSystemMessage(Component.literal("-"));
                    else Crusades.start(level, realm);
                }))));
    }

    private static void put(ServerPlayer player, ServerLevel level, Knight.Order order, Race race) {
        Knight knight = Knights.create(level, order, null, race);
        var at = Grace.ahead(player, 8);
        knight.snapTo(at.x, at.y, at.z, player.getYRot() + 180, 0);
        level.addFreshEntity(knight);
    }

    /** All the pieces of a temple in rows, and that place becomes a hamlet of that faith. */
    private static void show(ServerPlayer player, ServerLevel level, Faith faith) {
        BlockPos at = player.blockPosition().relative(player.getDirection(), 5);
        Realms.of(level).meet(new Realm(Kind.HAMLET, faith == Faith.OLD ? Race.ELF : Race.HUMAN, faith, at, level.getRandom().nextLong()));
        String[] roles = {"altar", "font", "confessional", "bell", "pulpit", "brazier", "statue", "candelabra", "crucifix", "glass", "glass2", "glass3", "pentagram"};
        for (int i = 0; i < roles.length; i++) {
            BlockPos p = at.relative(player.getDirection().getClockWise(), i % 7 * 2 - 6).relative(player.getDirection(), i / 7 * 4);
            level.setBlockAndUpdate(p, Altars.block(faith, roles[i], player.getDirection().getOpposite(), Race.values()[i % 12]));
        }
    }
}
