package dragondeep.item;

import dragondeep.DragonDeep;
import dragondeep.portal.Frame;
import dragondeep.portal.Waking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;

/** The heart of a warden. It still beats, and knows a door when it feels one. */
public class HeartItem extends ToldItem {
    public HeartItem(Properties properties) {
        super(properties, ChatFormatting.DARK_AQUA);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!Frame.stone(context.getLevel().getBlockState(context.getClickedPos()))) return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        Frame frame = Frame.around(level, context.getClickedPos());
        String no = frame == null ? "no_frame" : DragonDeep.here(level) || frame.open(level) || Waking.busy(level, frame) ? "open" : null;
        BlockPos in = no == null ? frame.blocked(level) : null;
        if (no == null && in != null) no = "blocked";
        if (no != null) {
            player.sendOverlayMessage(Component.translatable("message.dragon_deep.portal." + no, in == null ? "" : level.getBlockState(in).getBlock().getName()));
            level.playSound(null, context.getClickedPos(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1, 0.5F);
            return InteractionResult.SUCCESS;
        }
        Waking.begin(level, frame, player);
        context.getItemInHand().consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
