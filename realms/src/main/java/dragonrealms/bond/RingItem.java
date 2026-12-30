package dragonrealms.bond;

import dragonrealms.DragonRealms;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.UUID;
import java.util.function.Consumer;

/** The ring of a promise, which one gives away, and that of a marriage, which one keeps on the finger: it warms the hand when the other one is near. */
public class RingItem extends Item implements ICurioItem {
    private final boolean wed;

    public RingItem(Properties properties, boolean wed) {
        super(properties);
        this.wed = wed;
    }

    /** Asks another player; people are asked in the window. */
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (this.wed || !(target instanceof Player)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer one && target instanceof ServerPlayer two) Vows.propose(one, two);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean canEquip(SlotContext context, ItemStack stack) {
        return this.wed;
    }

    @Override
    public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
        return this.wed;
    }

    @Override
    public ICurio.SoundInfo getEquipSound(SlotContext context, ItemStack stack) {
        return new ICurio.SoundInfo(SoundEvents.ARMOR_EQUIP_GOLD.value(), 1, 1.4F);
    }

    @Override
    public void curioTick(SlotContext context, ItemStack stack) {
        if (!this.wed || !(context.entity() instanceof ServerPlayer player) || player.tickCount % 60 != 0) return;
        Bonds bonds = Bonds.of(player);
        Soul soul = bonds.spouse(player.getUUID());
        UUID other = bonds.partner(player.getUUID());
        LivingEntity near = soul != null && soul.body != null ? soul.body.entity() : other == null ? null : player.level().getPlayerByUUID(other);
        if (near == null || near.level() != player.level() || near.distanceToSqr(player) > 24 * 24) return;
        for (LivingEntity e : new LivingEntity[]{player, near}) if (e.getHealth() < e.getMaxHealth() && !e.hasEffect(MobEffects.REGENERATION)) e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 70, 0, true, false, true));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("item." + DragonRealms.ID + (this.wed ? ".wedding_ring.desc" : ".promise_ring.desc")).withStyle(ChatFormatting.GRAY));
    }
}
