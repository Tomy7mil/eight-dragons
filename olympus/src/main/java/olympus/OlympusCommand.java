package olympus;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import olympus.boss.Boss;
import olympus.boss.BossKind;
import olympus.boss.Defeated;

import java.util.Arrays;
import java.util.Comparator;

/** /olimpo summon, defeated, attack and phase: for game masters. */
@EventBusSubscriber(modid = Olympus.ID)
public final class OlympusCommand {
    private static final SuggestionProvider<CommandSourceStack> BOSSES = SuggestionProviders.serverOnly((_, _, b) -> SuggestionContext.suggest(Arrays.stream(BossKind.values()).map(BossKind::id), b));

    private OlympusCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var boss = Commands.argument("boss", StringArgument.word()).suggests(BOSSES);
        event.getDispatcher().register(Commands.literal("olimpo").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(Commands.literal("summon").then(boss.executes(c -> summon(c, false)).then(Commands.literal("test").executes(c -> summon(c, true)))))
                .then(Commands.literal("defeated").then(Commands.argument("player", EntityArgument.player()).executes(OlympusCommand::list)
                        .then(Commands.literal("set").then(Commands.argument("boss", StringArgument.word()).suggests(BOSSES).executes(c -> mark(c, 1))))
                        .then(Commands.literal("clear").executes(c -> mark(c, 0)))))
                .then(Commands.literal("attack").then(Commands.argument("name", StringArgument.word()).executes(c -> {
                    Boss b = near(c.getSource());
                    if (b != null && b.force(StringArgument.getString(c, "name"))) return 1;
                    c.getSource().sendFailure(Component.literal(b == null ? "-" : String.join(", ", b.attackNames())));
                    return 0;
                })))
                .then(Commands.literal("phase").executes(c -> {
                    Boss b = near(c.getSource());
                    if (b != null) b.forcePhase();
                    return b == null ? 0 : b.phase();
                })));
    }

    private static Boss near(CommandSourceStack source) {
        return source.getLevel().getEntitiesOfClass(Boss.class, AABB.ofSize(source.getPosition(), 128, 128, 128)).stream().min(Comparator.comparingDouble(b -> b.distanceToSqr(source.getPosition()))).orElse(null);
    }

    private static int summon(CommandContext<CommandSourceStack> c, boolean test) {
        BossKind kind = BossKind.byId(StringArgument.getString(c, "boss"));
        if (kind == null) return 0;
        Boss boss = kind.type.get().create(c.getSource().getLevel(), EntitySpawnReason.COMMAND);
        boss.testing = test;
        var at = c.getSource().getPosition();
        boss.snapTo(at.x, at.y, at.z, c.getSource().getRotation().y + 180, 0);
        boss.settle(boss.blockPosition());
        c.getSource().getLevel().addFreshEntity(boss);
        c.getSource().sendSuccess(() -> Component.translatable("commands.olympus_wrath.summon", kind.title()), true);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(c, "player");
        for (BossKind kind : BossKind.values()) if (Defeated.count(player, kind) > 0) c.getSource().sendSuccess(() -> kind.title().append(" ×" + Defeated.count(player, kind)), false);
        c.getSource().sendSuccess(() -> Component.translatable("commands.olympus_wrath.defeated", player.getDisplayName(), Defeated.total(player), BossKind.values().length), false);
        return Defeated.total(player);
    }

    private static int mark(CommandContext<CommandSourceStack> c, int times) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(c, "player");
        if (times == 0) for (BossKind kind : BossKind.values()) Defeated.set(player, kind, 0);
        else {
            BossKind kind = BossKind.byId(StringArgument.getString(c, "boss"));
            if (kind == null) return 0;
            Defeated.set(player, kind, times);
        }
        return list(c);
    }
}
