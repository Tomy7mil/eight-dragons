package dragonaether.item;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;

/** A dispenser with a lighter of ice in it. */
public final class ColdLight implements DispenseBehavior {
    static final ColdLight INSTANCE = new ColdLight();
    public static final MapCodec<ColdLight> CODEC = MapCodec.unit(INSTANCE);

    private ColdLight() {
    }

    @Override
    public DispenseResult execute(BlockSource source, ItemStack stack) {
        Direction facing = source.state().getValue(DispenserBlock.FACING);
        if (!IceLighterItem.spark(source.level(), source.pos().relative(facing), facing.getAxis().isHorizontal() ? facing.getClockWise().getAxis() : Direction.Axis.X, null)) return DispenseResult.failure();
        if (stack.isDamageableItem()) stack.hurtAndBreak(1, source.level(), null, _ -> {
        });
        else stack.shrink(1);
        return DispenseResult.success(stack);
    }

    @Override
    public MapCodec<ColdLight> codec() {
        return CODEC;
    }
}
