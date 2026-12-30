package dragonrelics.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dragonrelics.Affix;
import dragonrelics.Cooldowns;
import dragonrelics.DragonRelics;
import dragonrelics.ModContent;
import dragonrelics.Relic;
import dragonrelics.RelicItem;
import dragonrelics.Tier;
import dragonrelics.gear.Gear;
import dragonrelics.gear.Legend;
import dragonrelics.gear.Temper;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

/** /reliquias give|wear &lt;relic, tier, set or all&gt; [level], /reliquias level &lt;1-5&gt; for what is worn and held, /reliquias cooldowns, /reliquias strip. Operators only. */
@EventBusSubscriber(modid = DragonRelics.ID)
public final class RelicCommand {
    private static final com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack> NAMES = SuggestionProviders.serverOnly((_, _, builder) -> SuggestionContext.suggest(Stream.of(Stream.of("all"),
            Arrays.stream(Tier.values()).map(Tier::id), Relic.ALL.stream().filter(r -> r.element != null).map(r -> "set_" + r.element.id()).distinct(), Relic.ALL.stream().map(r -> r.id)).flatMap(s -> s), builder));

    private RelicCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var root = Commands.literal("reliquias").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS));
        root.then(relics("give", (player, stack) -> player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY))).then(relics("wear", RelicCommand::wear));
        root.then(Commands.literal("level").then(Commands.argument("level", IntegerArgument.integer(1, Relic.MAX_LEVEL)).executes(RelicCommand::level)));
        root.then(Commands.literal("cooldowns").executes(c -> {
            Cooldowns.clear(c.getSource().getPlayerOrException());
            c.getSource().sendSuccess(() -> Component.translatable("commands." + DragonRelics.ID + ".cooldowns"), false);
            return 1;
        }));
        root.then(Commands.literal("strip").executes(c -> strip(c.getSource().getPlayerOrException())));
        // a temper for what is in the hand, or a new thing with one
        var temper = Commands.literal("temple");
        for (Tier tier : Tier.values()) {
            var grade = Commands.literal(tier.id()).executes(c -> temper(c.getSource().getPlayerOrException(), tier, null));
            if (tier == Tier.LEGENDARY) for (Legend legend : Legend.values()) grade.then(Commands.literal(legend.id()).executes(c -> temper(c.getSource().getPlayerOrException(), tier, legend)));
            temper.then(grade);
        }
        root.then(temper);
        event.getDispatcher().register(root);
    }

    private static int temper(ServerPlayer player, Tier tier, @org.jspecify.annotations.Nullable Legend legend) {
        ItemStack held = player.getMainHandItem();
        if (Gear.flags(held) == 0) {
            ItemStack made = Gear.make(player.level(), tier.ordinal() / 2 + player.getRandom().nextInt(2), tier);
            player.getInventory().placeItemBackInInventory(made, Prediction.SERVER_ONLY);
            return 1;
        }
        held.remove(Gear.TEMPER);
        Gear.temper(held, tier, player.getRandom());
        if (legend != null && Gear.of(held) instanceof Temper t) Gear.put(held, new Temper(tier, t.veins(), java.util.Optional.of(legend), t.house(), t.name()));
        return 1;
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> relics(String name, BiConsumer<ServerPlayer, ItemStack> action) {
        return Commands.literal(name).then(Commands.argument("relic", StringArgument.word()).suggests(NAMES).executes(c -> each(c, 1, action))
                .then(Commands.argument("level", IntegerArgument.integer(1, Relic.MAX_LEVEL)).executes(c -> each(c, IntegerArgument.getInteger(c, "level"), action))));
    }

    private static int each(CommandContext<CommandSourceStack> context, int level, BiConsumer<ServerPlayer, ItemStack> action) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String name = StringArgument.getString(context, "relic");
        List<Relic> relics = Relic.ALL.stream().filter(r -> name.equals("all") || name.equals(r.id) || name.equals(r.tier.id()) || r.element != null && name.equals("set_" + r.element.id())).toList();
        if (relics.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("commands." + DragonRelics.ID + ".unknown", name));
            return 0;
        }
        for (Relic relic : relics) {
            ItemStack stack = new ItemStack(ModContent.item(relic));
            stack.set(ModContent.LEVEL, level);
            stack.set(ModContent.AFFIXES, Affix.roll(relic, player.getRandom()));
            action.accept(player, stack);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands." + DragonRelics.ID + ".given", relics.size()), false);
        return relics.size();
    }

    /** Into the first free slot of its kind, or instead of the last thing there. */
    private static void wear(ServerPlayer player, ItemStack stack) {
        var inventory = CuriosApi.getCuriosInventoryOrNull(player);
        if (inventory == null) return;
        inventory.getStacksHandler(((RelicItem) stack.getItem()).relic.slot).ifPresent(handler -> {
            int slot = 0;
            while (slot < handler.getSlots() - 1 && !handler.getStacks().getStackInSlot(slot).isEmpty()) slot++;
            handler.getStacks().setStackInSlot(slot, stack);
        });
    }

    private static int strip(ServerPlayer player) {
        var inventory = CuriosApi.getCuriosInventoryOrNull(player);
        if (inventory == null) return 0;
        int count = 0;
        for (var handler : inventory.getCurios().values()) for (int i = 0; i < handler.getSlots(); i++)
            if (handler.getStacks().getStackInSlot(i).getItem() instanceof RelicItem) {
                player.getInventory().placeItemBackInInventory(handler.getStacks().getStackInSlot(i).copy(), Prediction.SERVER_ONLY);
                handler.getStacks().setStackInSlot(i, ItemStack.EMPTY);
                count++;
            }
        return count;
    }

    private static int level(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        int level = IntegerArgument.getInteger(context, "level"), count = 0;
        if (player.getMainHandItem().getItem() instanceof RelicItem) {
            player.getMainHandItem().set(ModContent.LEVEL, level);
            count++;
        }
        var inventory = CuriosApi.getCuriosInventoryOrNull(player);
        if (inventory != null) for (var handler : inventory.getCurios().values()) for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStacks().getStackInSlot(i);
            if (!(stack.getItem() instanceof RelicItem)) continue;
            stack = stack.copy();
            stack.set(ModContent.LEVEL, level);
            handler.getStacks().setStackInSlot(i, stack);
            count++;
        }
        int done = count;
        context.getSource().sendSuccess(() -> Component.translatable("commands." + DragonRelics.ID + ".level", done, level), false);
        return count;
    }
}
