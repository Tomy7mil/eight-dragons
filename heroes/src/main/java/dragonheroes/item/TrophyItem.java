package dragonheroes.item;

import dragonheroes.Chimes;
import dragonheroes.Dealings;
import dragonheroes.Runes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** To hang on the wall, or to be taken in: crouching, what is left of its strength goes to who holds it. */
public class TrophyItem extends TipItem {
    private static final int RUNES = 800, POINTS = 1;

    public TrophyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isCrouching()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) {
            player.getItemInHand(hand).consume(1, player);
            Runes.prize(server, RUNES);
            Dealings.reward(server, POINTS);
            Chimes.tell(server, Chimes.MASTER);
            server.level().sendParticles(ParticleTypes.SOUL, player.getX(), player.getY(0.6), player.getZ(), 24, 0.4, 0.5, 0.4, 0.05);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected Object[] values() {
        return new Object[]{RUNES, POINTS};
    }
}
