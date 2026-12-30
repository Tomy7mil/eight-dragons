package dragondungeons.block;

import dragondungeons.seal.SealBlockEntity;
import dragondungeons.seal.Seals;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;

/** From the entrance to the last floor that was won, and from any other floor back to the entrance. */
public class WaystoneBlock extends Block {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 3, 15), Block.box(4, 3, 4, 12, 16, 12));

    public WaystoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        SealBlockEntity seal = Seals.at(level, pos);
        if (seal == null) return InteractionResult.PASS;
        int reached = seal.reached();
        if (seal.floor() > 0) carry(server, player, seal.outside(), Vec3.atCenterOf(seal.centre()));
        else if (reached > 0) carry(server, player, seal.sibling(reached).door(reached < seal.dungeon().floors - 1), Vec3.atCenterOf(seal.sibling(reached).getBlockPos()));
        else player.sendOverlayMessage(Component.translatable("message.dragon_dungeons.waystone"));
        return InteractionResult.SUCCESS;
    }

    /** @param look what is in front of the player afterwards */
    public static void carry(ServerLevel level, Player player, Vec3 to, Vec3 look) {
        Payloads.fx(level, FxKind.PILLAR, Theme.THUNDER, player.position(), 1.2F, 18);
        place(player, to, look);
        player.resetFallDistance();
        Payloads.fx(level, FxKind.PILLAR, Theme.THUNDER, to, 1.2F, 18);
        level.playSound(null, to.x, to.y, to.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, 1.3F);
    }

    public static void place(Player player, Vec3 to, Vec3 look) {
        float yaw = (float) (Math.toDegrees(Math.atan2(look.z - to.z, look.x - to.x)) - 90);
        if (player instanceof net.minecraft.server.level.ServerPlayer p) p.teleportTo(p.level(), to.x, to.y, to.z, java.util.Set.of(), yaw, 0, true);
    }
}
