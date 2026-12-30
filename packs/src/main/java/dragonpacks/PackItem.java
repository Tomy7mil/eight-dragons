package dragonpacks;

import dragonpacks.client.ClientAccess;
import dragonpacks.menu.PackMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.neoforged.fml.loading.FMLEnvironment;
import top.theillusivec4.curios.api.CurioAttributeModifiers;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.common.DropRule;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Worn on the back or opened from the hand. What is inside is kept in the stack itself. */
public class PackItem extends Item implements ICurioItem {
    public final Pack pack;

    public PackItem(Properties properties, Pack pack) {
        super(properties);
        this.pack = pack;
    }

    /** @param upgrades of the pack, for the grid of the tooltip */
    public record Preview(ItemContainerContents contents, ItemContainerContents upgrades, int slots) implements TooltipComponent {
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer server) PackMenu.open(server, hand);
        return InteractionResult.SUCCESS;
    }

    /** A click with something in the cursor puts it in without opening the pack. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack self, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess carried) {
        if (action != ClickAction.SECONDARY || other.isEmpty() || !Packs.fits(other) || !slot.allowModification(player)) return false;
        int moved = new Store(self, this.pack.slots()).insert(other, false);
        if (moved > 0) player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.getRandom().nextFloat() * 0.4F);
        return true;
    }

    // ---- as something in the world

    /** No packs inside of packs, bundles or shulker boxes. */
    @Override
    public boolean canFitInsideContainerItems(ItemStack stack) {
        return false;
    }

    @Override
    public void onDestroyed(ItemEntity entity, DamageSource source) {
        ItemStack stack = entity.getItem();
        List<ItemStack> all = Stream.concat(Packs.contents(stack).nonEmptyItemCopyStream(), Packs.upgrades(stack).nonEmptyItemCopyStream()).toList();
        stack.remove(ModContent.CONTENTS);
        stack.remove(ModContent.UPGRADES);
        ItemUtils.onContainerDestroyed(entity, all.stream());
    }

    /** Nobody loses everything because they came back too late. */
    @Override
    public int getEntityLifespan(ItemStack stack, Level level) {
        return Integer.MAX_VALUE;
    }

    /** The hand would jump each time that something inside moves. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(before, now);
    }

    // ---- worn

    /** Sneaking and using puts it on; without sneaking it opens. */
    @Override
    public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
        return context.entity().isShiftKeyDown();
    }

    /** Who puts on a pack wants it to be seen. The slot also counts as filled when its owner comes into the world: then the eye stays as it was. */
    @Override
    public void onEquip(SlotContext context, ItemStack before, ItemStack stack) {
        if (context.entity() instanceof ServerPlayer player && player.tickCount > 40 && !context.cosmetic()) Packs.reveal(player);
    }

    @Override
    public ICurio.SoundInfo getEquipSound(SlotContext context, ItemStack stack) {
        return new ICurio.SoundInfo(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1, 0.9F);
    }

    @Override
    public DropRule getDropRule(SlotContext context, DamageSource source, boolean recentlyHit, ItemStack stack) {
        return Packs.has(stack, Upgrade.SOUL_CHARM) ? DropRule.ALWAYS_KEEP : DropRule.DEFAULT;
    }

    @Override
    public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
        if (this.pack != Pack.DWARVEN) return CurioAttributeModifiers.EMPTY;
        return CurioAttributeModifiers.builder()
                .addModifier(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(DragonPacks.id("dwarven_pack"), 0.4, AttributeModifier.Operation.ADD_VALUE), DragonPacks.SLOT)
                .addModifier(Attributes.ARMOR, new AttributeModifier(DragonPacks.id("dwarven_pack"), 3, AttributeModifier.Operation.ADD_VALUE), DragonPacks.SLOT).build();
    }

    /** The trait says it already. */
    @Override
    public List<Component> getAttributesTooltip(List<Component> tooltips, TooltipContext context, ItemStack stack) {
        return List.of();
    }

    // ---- texts

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        ItemContainerContents contents = Packs.contents(stack), upgrades = Packs.upgrades(stack);
        return contents.nonEmptyItemCopyStream().findAny().isEmpty() && upgrades.nonEmptyItemCopyStream().findAny().isEmpty() ? Optional.empty() : Optional.of(new Preview(contents, upgrades, this.pack.slots()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        String key = "tooltip." + DragonPacks.ID;
        long used = Packs.contents(stack).nonEmptyItemCopyStream().count(), installed = Packs.upgrades(stack).nonEmptyItemCopyStream().count();
        tooltip.accept(Component.translatable(key + ".slots", used, this.pack.slots(), installed, this.pack.upgrades()).withStyle(ChatFormatting.GRAY));
        if (this.pack.special()) {
            tooltip.accept(Component.translatable("trait." + DragonPacks.ID + "." + this.pack.id()).withStyle(ChatFormatting.LIGHT_PURPLE));
            wrap(Component.translatable("trait." + DragonPacks.ID + "." + this.pack.id() + ".desc").getString()).forEach(l -> tooltip.accept(Component.literal(" " + l).withStyle(ChatFormatting.GRAY)));
        }
        if (Packs.fireproof(stack)) tooltip.accept(Component.translatable(key + ".fireproof").withStyle(ChatFormatting.GOLD));
        if (this.pack.dyeable()) tooltip.accept(Component.translatable(key + ".dyeable").withStyle(ChatFormatting.DARK_GRAY));
        wrap(Component.translatable("item." + DragonPacks.ID + "." + this.pack.id() + ".lore").getString()).forEach(l -> tooltip.accept(Component.literal(l).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)));
        tooltip.accept(Component.translatable(key + ".wear").withStyle(ChatFormatting.DARK_GRAY));
        if (FMLEnvironment.getDist().isClient() && ClientAccess.hidden(stack)) wrap(Component.translatable(key + ".hidden").getString()).forEach(l -> tooltip.accept(Component.literal(l).withStyle(ChatFormatting.RED)));
        if (FMLEnvironment.getDist().isClient()) tooltip.accept(Component.translatable(key + ".use", ClientAccess.openKey()).withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Long texts would make a tooltip as wide as the screen. */
    static List<String> wrap(String text) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() + word.length() > 27 && !line.isEmpty()) {
                lines.add(line.toString());
                line.setLength(0);
            }
            line.append(line.isEmpty() ? "" : " ").append(word);
        }
        if (!line.isEmpty()) lines.add(line.toString());
        return lines;
    }
}
