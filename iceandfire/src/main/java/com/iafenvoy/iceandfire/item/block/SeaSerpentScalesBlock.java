package com.iafenvoy.iceandfire.item.block;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

public class SeaSerpentScalesBlock extends Block {
    final ChatFormatting color;
    final String name;

    public SeaSerpentScalesBlock(String name, ChatFormatting color) {
        super(Properties.of().mapColor(MapColor.STONE).strength(30F, 500F).sound(BlockSoundSets.STONE).requiresCorrectToolForDrops());
        this.color = color;
        this.name = name;
    }

    public void appendHoverText(@NotNull ItemStack stack, Item.@NotNull TooltipContext context, @NotNull TooltipDisplay display, Consumer<Component> tooltip, @NotNull TooltipFlag options) {
        tooltip.accept(Component.translatable("sea_serpent." + this.name).withStyle(this.color));
    }
}
