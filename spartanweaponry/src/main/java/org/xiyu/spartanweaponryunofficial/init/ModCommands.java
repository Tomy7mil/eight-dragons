package org.xiyu.spartanweaponryunofficial.init;

import net.minecraft.commands.CommandPermissionLevels;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.xiyu.spartanweaponryunofficial.ModSpartanWeaponry;
import org.xiyu.spartanweaponryunofficial.api.oil.OilEffect;
import org.xiyu.spartanweaponryunofficial.capability.IOilHandler;
import org.xiyu.spartanweaponryunofficial.command.OilArgument;
import org.xiyu.spartanweaponryunofficial.command.OilInput;
import org.xiyu.spartanweaponryunofficial.command.PotionArgument;
import org.xiyu.spartanweaponryunofficial.command.PotionInput;
import org.xiyu.spartanweaponryunofficial.util.Log;
import org.xiyu.spartanweaponryunofficial.util.OilHelper;

import java.util.function.Predicate;

@EventBusSubscriber(modid = ModSpartanWeaponry.ID)
public class ModCommands {
    private static final DynamicCommandExceptionType ERROR_NO_ITEM = new DynamicCommandExceptionType((object) ->
            Component.translatable("command." + ModSpartanWeaponry.ID + ".apply_oil.error.no_item", object));

    private static final DynamicCommandExceptionType ERROR_INCOMPATIBLE_ITEM = new DynamicCommandExceptionType((object) ->
            Component.translatable("command." + ModSpartanWeaponry.ID + ".apply_oil.error.incompatible_item", object));

    public static void registerCommands(RegisterCommandsEvent ev) {
        // Command "spartan_weaponry_unofficial". Currently only has the "applyOil", "applyPotionOil" and "clearOil" sub-commands
        LiteralArgumentBuilder<CommandSourceStack> command = Commands.literal("spartan_weaponry_unofficial").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS));

        command.then(Commands.literal("applyOil").            // Apply Oil command
                then(Commands.argument("player", EntityArgument.player()).
                then(Commands.argument("oil", OilArgument.oil()).
                        executes((context) -> applyOil(context.getSource(), EntityArgument.getPlayer(context, "player"), OilArgument.getOil(context, "oil"))))));

        command.then(Commands.literal("applyPotionOil").    // Apply Potion Oil command
                then(Commands.argument("player", EntityArgument.player()).
                then(Commands.argument("potion", PotionArgument.potion()).
                        executes((context) -> applyPotionOil(context.getSource(), EntityArgument.getPlayer(context, "player"), PotionArgument.getPotion(context, "potion"))))));

        command.then(Commands.literal("clearOil").            // Clear Oil command
                then(Commands.argument("player", EntityArgument.player()).
                executes((context) -> clearOil(context.getSource(), EntityArgument.getPlayer(context, "player")))));

        LiteralCommandNode<CommandSourceStack> mainCommand = ev.getDispatcher().register(command);    // Requires server op permission
        // Command "sw" is an alias to command "spartan_weaponry_unofficial"
        ev.getDispatcher().register(Commands.literal("sw").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).redirect(mainCommand));
        Log.info("Finished registering commands for " + ModSpartanWeaponry.NAME + "!");
    }

    private static int applyOil(CommandSourceStack commandSourceIn, ServerPlayer playerIn, OilInput oilIn) throws CommandSyntaxException {
        ItemStack applyStack = playerIn.getMainHandItem();
        if (applyStack.isEmpty())
            throw ERROR_NO_ITEM.create(playerIn.getName().getContents());

        IOilHandler oilHandler = applyStack.getCapability(ModCapabilities.OIL_CAPABILITY);
        if (oilHandler == null)
            throw ERROR_INCOMPATIBLE_ITEM.create(applyStack.getItem().getName(applyStack).getString());

        OilEffect oilEffect = oilIn.getEffect();
        ItemStack oilStack = OilHelper.makeOilStack(oilEffect);
        oilHandler.setEffect(oilEffect, ItemStack.EMPTY);
        playerIn.level().playSound(null, playerIn.blockPosition(), ModSounds.OIL_APPLIED.get(), playerIn.getSoundSource(), 1.0f, 1.0f);
        commandSourceIn.sendSuccess(() -> Component.translatable("command." + ModSpartanWeaponry.ID + ".apply_oil.success", oilStack.getHoverName(), applyStack.getItem().getName(applyStack).getString(), playerIn.getName().getString()), true);
        return 1;
    }

    private static int applyPotionOil(CommandSourceStack commandSourceIn, ServerPlayer playerIn, PotionInput potionIn) throws CommandSyntaxException {
        ItemStack applyStack = playerIn.getMainHandItem();
        if (applyStack.isEmpty())
            throw ERROR_NO_ITEM.create(playerIn.getName().getContents());

        IOilHandler oilHandler = applyStack.getCapability(ModCapabilities.OIL_CAPABILITY);
        if (oilHandler == null)
            throw ERROR_INCOMPATIBLE_ITEM.create(applyStack.getItem().getName(applyStack).getString());

        Potion potion = potionIn.getEffect();
        ItemStack oilStack = OilHelper.makePotionOilStack(potion);
        oilHandler.setPotion(potion, ItemStack.EMPTY);
        playerIn.level().playSound(null, playerIn.blockPosition(), ModSounds.OIL_APPLIED.get(), playerIn.getSoundSource(), 1.0f, 1.0f);
        commandSourceIn.sendSuccess(() -> Component.translatable("command." + ModSpartanWeaponry.ID + ".apply_potion_oil.success", oilStack.getHoverName(), applyStack.getItem().getName(applyStack).getString(), playerIn.getName().getString()), true);
        return 1;
    }

    private static int clearOil(CommandSourceStack commandSourceIn, ServerPlayer playerIn) throws CommandSyntaxException {
        ItemStack applyStack = playerIn.getMainHandItem();
        if (applyStack.isEmpty())
            throw ERROR_NO_ITEM.create(playerIn.getName().getContents());

        IOilHandler oilHandler = applyStack.getCapability(ModCapabilities.OIL_CAPABILITY);
        if (oilHandler == null)
            throw ERROR_INCOMPATIBLE_ITEM.create(applyStack.getItem().getName(applyStack).getString());

        oilHandler.clearEffect();
        commandSourceIn.sendSuccess(() -> Component.translatable("command." + ModSpartanWeaponry.ID + ".clear_oil.success", applyStack.getItem().getName(applyStack).getString(), playerIn.getName().getString()), true);

        return 1;
    }

    /**
     * 26.4: argument types are now entries of the {@code command_argument_type} registry
     * ({@link net.minecraft.commands.arguments.SerializableArgument.Type}) and are registered in {@link #registerArgumentTypes(RegisterEvent)}.
     * Registries are frozen by common setup, so this method no longer has anything to do. Kept for API compatibility.
     */
    @Deprecated
    public static void registerArgumentSerializers() {
    }

    @SubscribeEvent
    public static void registerArgumentTypes(RegisterEvent ev) {
        ev.register(Registries.COMMAND_ARGUMENT_TYPE, helper -> {
            helper.register(Identifier.fromNamespaceAndPath(ModSpartanWeaponry.ID, "oil"), OilArgument.TYPE);
            helper.register(Identifier.fromNamespaceAndPath(ModSpartanWeaponry.ID, "potion"), PotionArgument.TYPE);
        });
    }
}
