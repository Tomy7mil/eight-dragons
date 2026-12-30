package dragonheroes.item;

import dragonheroes.Content;
import dragonheroes.Hero;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Breaks into runes; the whole stack while crouching. */
public class RuneItem extends TipItem {
    private final int runes;

    public RuneItem(Properties properties, int runes) {
        super(properties);
        this.runes = runes;
    }

    @Override
    protected Object[] values() {
        return new Object[]{this.runes};
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        Hero hero = Hero.of(player);
        if (!hero.born()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) {
            ItemStack stack = player.getItemInHand(hand);
            int n = player.isCrouching() ? stack.getCount() : 1;
            server.setData(Content.HERO, hero.withRunes(hero.runes() + this.runes * n));
            stack.consume(n, player);
            level.playSound(null, player, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1, 1.3F);
            server.level().sendParticles(ParticleTypes.WAX_ON, player.getX(), player.getY(0.6), player.getZ(), 16, 0.4, 0.5, 0.4, 0);
        }
        return InteractionResult.SUCCESS;
    }
}
