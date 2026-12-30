package dragonheroes.item;

import dragonheroes.Content;
import dragonheroes.Hero;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Whoever looks into it is born again: the client opens the first screen as soon as it knows. */
public class MirrorItem extends TipItem {
    public MirrorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!Hero.of(player).born() || player.getData(Content.REBIRTH)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) {
            ItemStack stack = player.getItemInHand(hand);
            server.setData(Content.REBIRTH, true);
            stack.consume(1, player);
            level.playSound(null, player, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5F, 0.6F);
        }
        return InteractionResult.SUCCESS;
    }
}
