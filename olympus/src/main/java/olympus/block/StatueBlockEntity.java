package olympus.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import olympus.rig.Animator;
import olympus.rig.Rig;

import java.util.List;

/** Only there to be drawn; on the client it keeps what the small image is doing. */
public class StatueBlockEntity extends BlockEntity {
    private static final List<String> QUIET = List.of("idle", "walk", "sleep", "death", "stun", "hurt", "wake", "fly");

    public final Animator animator = new Animator();
    public final Rig rig;
    public int age;

    public StatueBlockEntity(BlockPos pos, BlockState state) {
        super(Masonry.STATUE.get(), pos, state);
        this.rig = Rig.get(((StatueBlock) state.getBlock()).who);
    }

    void tick() {
        this.age++;
        this.animator.tick(1, 0, 1);
    }

    @Override
    public boolean triggerEvent(int event, int value) {
        if (event != 1) return super.triggerEvent(event, value);
        List<Rig.Move> moves = this.rig.names.stream().filter(n -> !QUIET.contains(n)).map(this.rig::move).filter(m -> !m.loop && !m.hold).toList();
        if (this.level != null && this.level.isClientSide() && !moves.isEmpty()) this.animator.play(moves.get(value % moves.size()));
        return true;
    }
}
