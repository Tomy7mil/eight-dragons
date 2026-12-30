package dragongrimoires.table;

import dragongrimoires.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Only there to draw the floating book and the circle of runes above the table. */
public class SorceryTableBlockEntity extends BlockEntity {
    public SorceryTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.SORCERY_TABLE_ENTITY.get(), pos, state);
    }
}
