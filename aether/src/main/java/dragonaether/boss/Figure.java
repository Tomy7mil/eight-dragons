package dragonaether.boss;

import dragonaether.Content;
import dragonaether.Learnt;
import dragonaether.DragonAether;
import dragonaether.block.Skulls;
import dragonaether.mob.Creatures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The figure that calls the Solstice, the same as that of the wither: a T of four blocks of sand or soil of the animas, and three hoar skulls on top of it. The last skull has to be set at the end. */
public final class Figure {
    public static final TagKey<Block> BASE = TagKey.create(Registries.BLOCK, DragonAether.id("solstice_summon_base_blocks"));

    private Figure() {
    }

    /** The blocks of a figure, or null when something is missing. @param foot the lowest one @param but a place where nothing has to be yet, or null */
    private static @Nullable List<BlockPos> whole(ServerLevel level, BlockPos foot, Direction wide, @Nullable BlockPos but) {
        List<BlockPos> all = new ArrayList<>();
        for (int x = -1; x <= 1; x++) for (int y = 0; y <= 2; y++) {
            BlockPos at = foot.relative(wide, x).above(y);
            BlockState state = level.getBlockState(at);
            if (y == 0 && x != 0) {
                if (!state.isAir()) return null;
                continue;
            }
            if (y == 2 ? !at.equals(but) && !Skulls.is(state) : !state.is(BASE)) return null;
            all.add(at);
        }
        return all;
    }

    private static final Direction[] WAYS = {Direction.EAST, Direction.SOUTH};

    /** Whether a skull at a place would be the last one that is missing. */
    public static boolean waits(ServerLevel level, BlockPos pos) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        for (Direction wide : WAYS) for (int x = -1; x <= 1; x++) if (whole(level, pos.relative(wide, x).below(2), wide, pos) != null) return true;
        return false;
    }

    /** A skull was set down at a place. */
    public static void check(ServerLevel level, BlockPos pos, @Nullable Entity by) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        for (Direction wide : WAYS) for (int x = -1; x <= 1; x++) {
            BlockPos foot = pos.relative(wide, x).below(2);
            List<BlockPos> all = whole(level, foot, wide, null);
            if (all == null) continue;
            call(level, foot.above(), wide, all, by);
            return;
        }
    }

    private static void call(ServerLevel level, BlockPos middle, Direction wide, List<BlockPos> all, @Nullable Entity by) {
        Solstice boss = Creatures.SOLSTICE.get().create(level, EntitySpawnReason.TRIGGERED);
        if (boss == null) return;
        for (BlockPos at : all) {
            BlockState was = level.getBlockState(at);
            level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, at, Block.getId(was));
        }
        all.forEach(at -> level.updateNeighborsAt(at, Blocks.AIR));
        BlockPos floor = middle.below();
        // it looks at whoever has called it
        float yaw = wide == Direction.EAST ? 0 : 90;
        if (by != null) {
            double dx = by.getX() - middle.getX() - 0.5, dz = by.getZ() - middle.getZ() - 0.5;
            yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        }
        boss.snapTo(floor.getX() + 0.5, floor.getY() + 0.8, floor.getZ() + 0.5, yaw, 0);
        boss.setYHeadRot(yaw);
        boss.yBodyRot = yaw;
        level.addFreshEntity(boss);
        boss.awaken();
        level.playSound(null, middle, Content.SOLSTICE_CALL.get(), SoundSource.HOSTILE, 8, 1);
        for (ServerPlayer p : level.players()) if (p.distanceToSqr(boss) < 60 * 60) {
            Learnt.title(p, Component.translatable("entity.dragon_aether.solstice").withColor(0xFFE9A8), Component.translatable("message.dragon_aether.solstice.rises"));
            dragonheroes.Chronicle.learn(p, "aether.solstice");
        }
    }
}
