package dragondeep.item;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.Visitor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** A little bell that knows where it was given: rung for four seconds without being hit, it brings whoever holds it back to the light through which they came. */
public class ReturnChimeItem extends ToldItem {
    private static final int LENGTH = 80;

    public ReturnChimeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!DragonDeep.here(level) || Visitor.of(player).home().isEmpty()) {
            if (player instanceof ServerPlayer p) p.sendOverlayMessage(Component.translatable("message.dragon_deep.chime.nowhere"));
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (!(level instanceof ServerLevel server)) return;
        if (user.hurtTime > 0) {
            user.stopUsingItem();
            if (user instanceof ServerPlayer p) {
                p.sendOverlayMessage(Component.translatable("message.dragon_deep.chime.broken"));
                p.getCooldowns().addCooldown(stack, 40);
            }
            return;
        }
        int t = LENGTH - left;
        if (t % 16 == 0) server.playSound(null, user, Content.CHIME.get(), SoundSource.PLAYERS, 0.8F, 0.75F + t * 0.006F);
        server.sendParticles(ParticleTypes.SCULK_SOUL, user.getX(), user.getY() + 0.2, user.getZ(), 1, 0.5, 0.1, 0.5, 0.03);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!(user instanceof ServerPlayer player) || !(level instanceof ServerLevel server)) return stack;
        BlockPos home = Visitor.of(player).home().orElse(null);
        if (home == null) return stack;
        server.getChunk(home);
        player.stopRiding();
        player.setPortalCooldown();
        player.teleport(new TeleportTransition(server, Vec3.atBottomCenterOf(home), Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
        player.resetFallDistance();
        server.playSound(null, home, Content.PORTAL_CROSS.get(), SoundSource.PLAYERS, 1, 1.2F);
        player.getCooldowns().addCooldown(stack, 200);
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return LENGTH;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.TOOT_HORN;
    }
}
