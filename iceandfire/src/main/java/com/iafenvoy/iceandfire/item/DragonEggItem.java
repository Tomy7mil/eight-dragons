package com.iafenvoy.iceandfire.item;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.data.DragonColor;
import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.entity.DragonEggEntity;
import com.iafenvoy.iceandfire.registry.IafEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

public class DragonEggItem extends Item {
    public static final Map<DragonColor, Item> EGGS = new HashMap<>();
    public final DragonColor type;

    public DragonEggItem(DragonColor type) {
        super(new Properties().stacksTo(1));
        this.type = type;
        EGGS.put(type, this);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull TooltipDisplay display, @NonNull Consumer<Component> tooltip, @NotNull TooltipFlag type) {
        super.appendHoverText(stack, context, display, tooltip, type);
        // its colour and its element: the bestiary goes by elements
        MutableComponent kind = Component.translatable("dragon." + this.type.getName().toLowerCase(Locale.ROOT)).withStyle(this.type.getColorFormatting());
        DragonElement element = DragonElement.of(this.type.getType());
        if (element != null) kind.append(Component.literal(" · ").withStyle(ChatFormatting.GRAY)).append(element.displayName());
        tooltip.accept(kind);
        // where it has to lie, and for how long
        String minutes = String.valueOf(Math.max(1, Math.round(IafCommonConfig.INSTANCE.dragon.eggBornTime.getValue() / 1200F)));
        for (String line : Language.getInstance().getOrDefault("item.iceandfire.dragonegg.hatch." + this.type.getType().name(), "").replace("%s", minutes).split("\n"))
            if (!line.isEmpty()) tooltip.accept(Component.literal(line).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public @NotNull InteractionResult useOn(UseOnContext context) {
        ItemStack itemstack = context.getPlayer().getItemInHand(context.getHand());
        BlockPos offset = context.getClickedPos().relative(context.getClickedFace());
        DragonEggEntity egg = new DragonEggEntity(IafEntities.DRAGON_EGG.get(), context.getLevel());
        egg.setEggType(this.type);
        egg.snapTo(offset.getX() + 0.5, offset.getY(), offset.getZ() + 0.5, 0, 0);
        egg.onPlayerPlace(context.getPlayer());
        if (itemstack.has(DataComponents.CUSTOM_NAME))
            egg.setCustomName(itemstack.getHoverName());
        if (!context.getLevel().isClientSide())
            context.getLevel().addFreshEntity(egg);
        itemstack.shrink(1);
        return InteractionResult.SUCCESS;
    }
}
