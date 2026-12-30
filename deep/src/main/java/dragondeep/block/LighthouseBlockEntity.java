package dragondeep.block;

import dragondeep.Content;
import dragondeep.noise.Glimmer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class LighthouseBlockEntity extends BlockEntity {
    /** ticks for one turn */
    public static final int TURN = 260;
    /** how far one sees it */
    public static final int FAR = 46;

    public LighthouseBlockEntity(BlockPos pos, BlockState state) {
        super(Content.LIGHTHOUSE_ENTITY.get(), pos, state);
    }

    /** Where it points now: the same for everybody, from the time of the world. */
    public static double angle(long time, float partial) {
        return (Math.floorMod(time, TURN) + partial) * Math.PI * 2 / TURN;
    }

    static void tick(Level world, BlockPos pos, BlockState state, LighthouseBlockEntity self) {
        long time = world.getGameTime();
        if (time % 4 != 0 || !(world instanceof ServerLevel level) || level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 70, false) == null) return;
        // the ground on which the ray falls is lit for as long as it is there
        double a = angle(time + 3, 0);
        for (int r : new int[]{9, 17, 26}) Glimmer.flash(level, pos.offset((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r)), 34, 13);
    }
}
