package com.iafenvoy.iceandfire.item;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.BestiaryPage;
import com.iafenvoy.iceandfire.item.component.BestiaryPageComponent;
import com.iafenvoy.iceandfire.registry.IafBestiaryPages;
import com.iafenvoy.iceandfire.registry.IafDataComponents;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import com.iafenvoy.iceandfire.screen.menu.BestiaryMenu;
import com.iafenvoy.iceandfire.item.client.ItemClientHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.neoforged.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class BestiaryItem extends Item implements MenuProvider {
    public BestiaryItem() {
        super(new Properties().stacksTo(1).component(IafDataComponents.BESTIARY_PAGES.get(), new BestiaryPageComponent(List.of(IafBestiaryPages.INTRODUCTION))));
    }

    @Override
    public @NotNull InteractionResult use(@NotNull Level worldIn, @NotNull Player playerIn, @NotNull InteractionHand handIn) {
        if (playerIn instanceof ServerPlayer serverPlayer) {
            ItemStack stack = playerIn.getItemInHand(handIn);
            // 26.4: NeoForge removed openMenu(provider, extraDataWriter); extra data is written by the provider itself.
            serverPlayer.openMenu(new MenuProvider() {
                @Override
                public @NotNull Component getDisplayName() {
                    return BestiaryItem.this.getDisplayName();
                }

                @Override
                public AbstractContainerMenu createMenu(int syncId, @NotNull Inventory playerInventory, @NotNull Player player) {
                    return BestiaryItem.this.createMenu(syncId, playerInventory, player);
                }

                @Override
                public void writeClientSideData(@NotNull AbstractContainerMenu menu, @NotNull RegistryFriendlyByteBuf buf) {
                    CompoundTag compound = new CompoundTag();
                    compound.put("data", ItemStack.OPTIONAL_CODEC.encodeStart(NbtOps.INSTANCE, stack).resultOrPartial(IceAndFire.LOGGER::error).orElse(new CompoundTag()));
                    buf.writeNbt(compound);
                }
            });
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull TooltipDisplay display, @NonNull Consumer<Component> tooltip, @NotNull TooltipFlag type) {
        super.appendHoverText(stack, context, display, tooltip, type);
        if (FMLEnvironment.getDist().isClient() && ItemClientHelper.isShiftDown()) {
            tooltip.accept(Component.translatable("bestiary.contains").withStyle(ChatFormatting.GRAY));
            BestiaryPageComponent component = stack.get(IafDataComponents.BESTIARY_PAGES.get());
            if (component != null) {
                // the chapters of the eggs are in all of them: one line is enough for those
                List<BestiaryPage> pages = component.pages().stream().filter(page -> !page.open()).sorted(Comparator.comparingInt(IafRegistries.BESTIARY_PAGE::getId)).toList();
                tooltip.accept(Component.translatable("bestiary.always").withStyle(ChatFormatting.GRAY));
                for (int i = 0; i < pages.size(); i += 2) {
                    MutableComponent line = Component.literal("- ").append(Component.translatable("bestiary." + pages.get(i).name().toLowerCase(Locale.ROOT)));
                    if (i + 1 < pages.size()) line.append(", ").append(Component.translatable("bestiary." + pages.get(i + 1).name().toLowerCase(Locale.ROOT)));
                    tooltip.accept(line.withStyle(ChatFormatting.GRAY));
                }
                int left = BestiaryPage.possiblePages(stack).size();
                if (left > 0) tooltip.accept(Component.translatable("bestiary.missing", left).withStyle(ChatFormatting.DARK_GRAY));
            }
        } else tooltip.accept(Component.translatable("bestiary.hold_shift").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("bestiary_gui");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, @NotNull Inventory playerInventory, @NotNull Player player) {
        return new BestiaryMenu(syncId, playerInventory);
    }
}
