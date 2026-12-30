package dragonrelics;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.element.ElementEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import top.theillusivec4.curios.api.CurioAttributeModifiers;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.List;
import java.util.function.Consumer;

/** A relic: its level and its random bonuses are in the stack, the rest in {@link Relic}. */
public class RelicItem extends Item implements ICurioItem {
    public final Relic relic;

    public RelicItem(Properties properties, Relic relic) {
        super(properties);
        this.relic = relic;
    }

    public static int level(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(ModContent.LEVEL, 1), 1, Relic.MAX_LEVEL);
    }

    public static List<Affix> affixes(ItemStack stack) {
        return stack.getOrDefault(ModContent.AFFIXES, List.of());
    }

    /** Dust that comes out of this one at the altar. What was made by hand is worth hardly more than the dust that is in it, or else iron would turn into relics. */
    public static int salvage(ItemStack stack, Tier tier) {
        int all = tier.salvage(level(stack));
        return stack.getOrDefault(ModContent.CRAFTED, false) ? all - tier.dust + Math.max(1, tier.dust / 15) : all;
    }

    @Override
    public void onCraftedPostProcess(ItemStack stack, Level level) {
        super.onCraftedPostProcess(stack, level);
        stack.set(ModContent.CRAFTED, true);
    }

    /** The bonuses are rolled when somebody gets hold of the relic, wherever it came from. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (!stack.has(ModContent.AFFIXES)) stack.set(ModContent.AFFIXES, Affix.roll(this.relic, level.getRandom()));
    }

    // ---- wearing it

    /** Not left to Curios, which never trades a worn relic for the one in hand. */
    @Override
    public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
        return false;
    }

    @Override
    public boolean canEquip(SlotContext context, ItemStack stack) {
        // two of the same do not add up
        var inventory = CuriosApi.getCuriosInventoryOrNull(context.entity());
        return context.cosmetic() || inventory == null || inventory.findCurios(this).stream().allMatch(r -> r.slotContext().cosmetic()
                || r.slotContext().identifier().equals(context.identifier()) && r.slotContext().index() == context.index());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        var inventory = CuriosApi.getCuriosInventoryOrNull(player);
        var handler = inventory == null ? null : inventory.getStacksHandler(this.relic.slot).orElse(null);
        if (handler == null || handler.getSlots() == 0) return InteractionResult.PASS;
        IDynamicStackHandler stacks = handler.getStacks();
        int free = -1;
        for (int i = 0; i < stacks.getSlots(); i++) {
            ItemStack worn = stacks.getStackInSlot(i);
            if (worn.is(this)) {
                free = i;
                break;
            }
            if (worn.isEmpty() && free < 0) free = i;
        }
        if (free < 0) free = 0;
        if (!level.isClientSide()) {
            ItemStack old = stacks.getStackInSlot(free).copy();
            this.inventoryTick(held, (ServerLevel) level, player, null);
            stacks.setStackInSlot(free, held.copyWithCount(1));
            player.setItemInHand(hand, old);
            level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.PLAYERS, 1, this.relic.tier == Tier.LEGENDARY ? 0.8F : 1.2F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public ICurio.SoundInfo getEquipSound(SlotContext context, ItemStack stack) {
        return new ICurio.SoundInfo(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1, 1.2F);
    }

    @Override
    public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
        CurioAttributeModifiers.Builder builder = CurioAttributeModifiers.builder();
        this.attributes(stack, builder::addModifier);
        List<Affix> affixes = affixes(stack);
        for (int i = 0; i < affixes.size(); i++) {
            Affix affix = affixes.get(i);
            AttributeModifier modifier = new AttributeModifier(DragonRelics.id(this.relic.id + "/bonus_" + i), affix.amount(level(stack)), affix.kind().operation());
            affix.kind().holder().ifPresent(h -> builder.addModifier(h, modifier));
        }
        return builder.build();
    }

    private void attributes(ItemStack stack, java.util.function.BiConsumer<Holder<Attribute>, AttributeModifier> to) {
        int level = level(stack);
        for (Relic.Bonus bonus : this.relic.bonuses)
            bonus.holder().ifPresent(h -> to.accept(h, new AttributeModifier(DragonRelics.id(this.relic.id), bonus.base() + bonus.step() * (level - 1), bonus.operation())));
    }

    @Override
    public int getLootingLevel(SlotContext context, net.minecraft.world.level.storage.loot.@Nullable LootContext loot, ItemStack stack) {
        return this.relic == Relic.GREED_RING ? (int) this.relic.a.at(level(stack)) : 0;
    }

    @Override
    public int getFortuneLevel(SlotContext context, net.minecraft.world.level.storage.loot.LootContext loot, ItemStack stack) {
        return this.getLootingLevel(context, loot, stack);
    }

    @Override
    public boolean canWalkOnPowderedSnow(SlotContext context, ItemStack stack) {
        return this.relic == Relic.FROST_BOOTS;
    }

    // ---- texts

    private static MutableComponent text(String key, Object... values) {
        return Component.translatable("tooltip." + DragonRelics.ID + "." + key, values);
    }

    @Override
    public Component getName(ItemStack stack) {
        MutableComponent name = this.relic.title();
        if (level(stack) > 1) name.append(" ").append(Component.translatable("enchantment.level." + level(stack)));
        return name.withStyle(Style.EMPTY.withColor(this.relic.tier.color));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        int level = level(stack);
        Player reader = context.level() != null && context.level().isClientSide() ? dragonrelics.client.ClientAccess.player() : null;
        MutableComponent stars = Component.empty();
        for (int i = 1; i <= Relic.MAX_LEVEL; i++) stars.append(Component.literal(i <= level ? "●" : "○").withStyle(i <= level ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
        tooltip.accept(this.relic.tier.title().append(Component.literal("  ")).append(stars));

        MutableComponent mark = Component.literal(this.relic.active ? "⚡ " : "✦ ").append(this.relic.ability()).withStyle(ChatFormatting.GOLD);
        if (this.relic.active && reader != null) mark.append(Component.literal("  [").append(dragonrelics.client.ClientAccess.useKey()).append("]").withStyle(ChatFormatting.YELLOW));
        tooltip.accept(mark);
        for (String line : wrap(this.relic.description(level).getString())) tooltip.accept(Component.literal(" " + line).withStyle(ChatFormatting.GRAY));
        if (this.relic.hasCooldown())
            tooltip.accept(Component.literal(" ").append(text("cooldown", Cooldowns.seconds(reader, this.relic, level))).withStyle(ChatFormatting.DARK_AQUA));
        this.attributes(stack, (attribute, modifier) -> tooltip.accept(Component.literal(" ").append(attribute.value().toComponent(modifier, TooltipFlag.NORMAL)).withStyle(ChatFormatting.BLUE)));

        if (this.relic.element != null) this.describeSet(reader, tooltip);
        if (stack.has(ModContent.AFFIXES)) affixes(stack).forEach(a -> tooltip.accept(Component.literal(" ").append(a.text(level))));
        else tooltip.accept(text("unknown_affixes", this.relic.tier.affixes).withStyle(ChatFormatting.DARK_PURPLE));
        for (String line : wrap(Component.translatable("relic." + DragonRelics.ID + "." + this.relic.id + ".lore").getString()))
            tooltip.accept(Component.literal(line).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    private void describeSet(@Nullable Player reader, Consumer<Component> tooltip) {
        DragonElement element = this.relic.element;
        int pieces = reader == null ? 0 : Worn.of(reader).pieces(element);
        tooltip.accept(text("set", Component.translatable("set." + DragonRelics.ID + "." + element.id()).withStyle(element.color()), Math.min(pieces, 4), 4).withStyle(pieces >= 4 ? ChatFormatting.WHITE : ChatFormatting.GRAY));
        Component beaten = ElementEvents.join(element.strengths());
        Object[][] lines = {{beaten}, {element.displayName(), beaten}, {Component.translatable("element.iceandfire." + element.id())}};
        for (int i = 0; i < 3; i++)
            tooltip.accept(Component.literal(" (" + (i + 2) + ") ").append(text("set." + (i + 2), lines[i])).withStyle(pieces >= i + 2 ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
    }

    /** Long texts would make a tooltip as wide as the screen. */
    public static List<String> wrap(String text) {
        List<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() + word.length() > 29 && !line.isEmpty()) {
                lines.add(line.toString());
                line.setLength(0);
            }
            line.append(line.isEmpty() ? "" : " ").append(word);
        }
        if (!line.isEmpty()) lines.add(line.toString());
        return lines;
    }

    /** Everything is in the text above already. */
    @Override
    public List<Component> getAttributesTooltip(List<Component> tooltips, TooltipContext context, ItemStack stack) {
        return List.of();
    }
}
