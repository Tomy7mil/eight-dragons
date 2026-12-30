package dragonrealms.faith.item;

import dragonrealms.faith.FaithContent;
import dragonrealms.faith.Grace;
import dragonrealms.faith.mob.Sign;
import dragonrealms.realm.Faith;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A doll of straw with a nail: whoever it is shown to is cursed for two minutes. It can be done from afar, and it is used up. */
public class Doll extends Lored {
    public Doll(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(net.minecraft.world.level.Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(world instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        LivingEntity target = Grace.looked(player, 24);
        if (target == null || target instanceof Player other && !player.canHarmPlayer(other)) return InteractionResult.FAIL;
        target.addEffect(new MobEffectInstance(FaithContent.CURSED, 2400), player);
        Sign.put(level, Sign.Kind.CURSE, Faith.SATANIC, player, target.position(), 1.2, 0, 0, 200).on(target);
        level.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 24, 0.4, 0.6, 0.4, 0.02);
        level.playSound(null, target, SoundEvents.WITCH_CELEBRATE, SoundSource.PLAYERS, 1, 0.6F);
        if (target instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == null && mob instanceof net.minecraft.world.entity.monster.Enemy) mob.setTarget(player);
        stack.consume(1, player);
        player.getCooldowns().addCooldown(stack, 60);
        return InteractionResult.SUCCESS;
    }
}
