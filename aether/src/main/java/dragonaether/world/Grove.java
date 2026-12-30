package dragonaether.world;

import dragonaether.block.Groves;
import dragonaether.world.draw.Dice;
import dragonaether.world.draw.Pen;
import dragonaether.world.draw.Trees;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;

/** What grows in the two groves when somebody helps it with bone meal. */
public final class Grove {
    private Grove() {
    }

    public static BlockState plant(boolean dawn, RandomSource random) {
        if (dawn) return (random.nextInt(9) == 0 ? Groves.DAWN.sprout : random.nextInt(40) == 0 ? Groves.DUSK.sprout : Groves.DAWN.grass).get().defaultBlockState();
        int n = random.nextInt(20);
        return (n < 2 ? Groves.DUSK.sprout : n == 2 ? Groves.DAWN.sprout : n < 9 ? Groves.DUSK_BLADES : Groves.DUSK.grass).get().defaultBlockState();
    }

    /** A tree where a sprout is, as high as there is room; nothing that is there already is replaced, and nothing grows if there is no room at all. */
    public static boolean grow(ServerLevel level, BlockPos pos, boolean dawn, RandomSource random) {
        int room = 1;
        while (room < 40 && level.isEmptyBlock(pos.above(room))) room++;
        int least = dawn ? 8 : 9, height = Math.min(room - 7, least + random.nextInt(dawn ? 9 : 13));
        if (height < least) return false;
        Map<BlockPos, String> tree = new LinkedHashMap<>();
        Pen pen = new Pen() {
            @Override
            public void set(int x, int y, int z, String block) {
                tree.put(new BlockPos(x, y, z), block);
            }

            @Override
            public void put(int x, int y, int z, String block) {
                tree.putIfAbsent(new BlockPos(x, y, z), block);
            }
        };
        BlockPos below = pos.below();
        if (dawn) Trees.dawn(pen, new Dice(random.nextLong()), below.getX(), below.getY(), below.getZ(), height);
        else Trees.dusk(pen, new Dice(random.nextLong()), below.getX(), below.getY(), below.getZ(), height);
        level.removeBlock(pos, false);
        tree.forEach((at, block) -> {
            if (level.getBlockState(at).canBeReplaced()) level.setBlock(at, Palette.of(block), Block.UPDATE_ALL);
        });
        return true;
    }
}
