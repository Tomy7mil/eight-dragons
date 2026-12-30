package olympus.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.function.Consumer;

/** Tied to a place while sneaking, it brings its owner back there: the way out of the labyrinth. */
public class ThreadItem extends LoredItem {
    public ThreadItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(world instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        GlobalPos knot = stack.get(Treasure.KNOT);
        if (player.isShiftKeyDown()) {
            stack.set(Treasure.KNOT, GlobalPos.of(level.dimension(), player.blockPosition()));
            player.sendOverlayMessage(Component.translatable("message.olympus_wrath.thread.tied"));
            level.playSound(null, player.blockPosition(), SoundEvents.LEAD_TIED, SoundSource.PLAYERS, 1, 0.8F);
            return InteractionResult.SUCCESS;
        }
        if (knot == null || !knot.dimension().equals(level.dimension())) {
            player.sendOverlayMessage(Component.translatable(knot == null ? "message.olympus_wrath.thread.loose" : "message.olympus_wrath.thread.far"));
            return InteractionResult.FAIL;
        }
        Vec3 to = Vec3.atBottomCenterOf(knot.pos()), from = player.position();
        Payloads.fx(level, FxKind.BEAM, Theme.GOLD, from.add(0, 1, 0), from.add(to.subtract(from).normalize().scale(Math.min(24, to.distanceTo(from)))).add(0, 1, 0), 0.05F, 0, 16, -1);
        player.teleportTo(to.x, to.y, to.z);
        player.resetFallDistance();
        Payloads.fx(level, FxKind.SUMMON, Theme.GOLD, to, 1.6F, 24);
        level.playSound(null, knot.pos(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1, 1.2F);
        stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
        player.getCooldowns().addCooldown(stack, 200);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.olympus_wrath.thread").withStyle(ChatFormatting.GRAY));
        GlobalPos knot = stack.get(Treasure.KNOT);
        if (knot != null) tooltip.accept(Component.translatable("tooltip.olympus_wrath.thread.knot", knot.pos().getX(), knot.pos().getY(), knot.pos().getZ()).withStyle(ChatFormatting.GOLD));
        super.appendHoverText(stack, context, display, tooltip, flag);
    }
}
