package dragongrimoires.item;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.ModContent;
import dragongrimoires.School;
import dragongrimoires.spell.CastManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** Casts the selected spell of the worn grimoire; elemental wands strengthen the spells of their school. */
public class WandItem extends Item {
    public final School school;

    public WandItem(Properties properties, School school, float bonus) {
        super(school == null ? properties : properties.attributes(ItemAttributeModifiers.builder()
                .add(school.power(), new AttributeModifier(DragonGrimoires.id("wand"), bonus, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND).build()));
        this.school = school;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        // whoever crouches takes cover: then it is the turn of the shield in the other hand
        if (hand == InteractionHand.MAIN_HAND && player.isSecondaryUseActive() && player.getOffhandItem().has(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) CastManager.start(server, server.getData(ModContent.SELECTED));
        player.startUsingItem(hand);     // channelled spells last while the button is held
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        if (entity instanceof ServerPlayer server) CastManager.release(server);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip." + DragonGrimoires.ID + ".wand_hint").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
