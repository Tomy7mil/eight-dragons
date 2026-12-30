package dragonrealms.faith.block;

import dragonrealms.faith.Devotions;
import dragonrealms.faith.FaithContent;
import dragonrealms.faith.Rites;
import dragonrealms.realm.Faith;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What has to know the time: a bell that rings the hours, an altar where there is a service. */
public class ShrineEntity extends BlockEntity {
    /** ticks since it was struck, on the client; how hard it still swings */
    public int struck = 1000;
    private int rings, wait;
    private long last = -1;
    /** ticks of the service that is on, or -1 */
    public int service = -1;
    /** free places in front of the altar while there is a service, and who has taken one */
    @Nullable
    public List<BlockPos> places;
    public final Map<UUID, BlockPos> seats = new HashMap<>();
    @Nullable
    public UUID priest;

    public ShrineEntity(BlockPos pos, BlockState state) {
        super(FaithContent.SHRINE.get(), pos, state);
    }

    public void forget() {
        this.places = null;
        this.priest = null;
        this.seats.clear();
    }

    public void ring(int times) {
        this.rings = Math.max(this.rings, times);
    }

    void tick() {
        if (this.level == null) return;
        if (this.struck < 1000) this.struck++;
        if (!(this.level instanceof ServerLevel level) || !(this.getBlockState().getBlock() instanceof Fitting block)) return;
        if (block.role == Role.ALTAR) {
            Rites.tick(level, this, block.faith);
            return;
        }
        if (this.wait > 0) this.wait--;
        else if (this.rings > 0) {
            this.rings--;
            this.wait = block.faith == Faith.SATANIC ? 46 : 34;
            level.playSound(null, this.worldPosition, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.6F, block.faith == Faith.SATANIC ? 0.55F : block.faith == Faith.CATHOLIC ? 0.8F : 1.3F);
            level.blockEvent(this.worldPosition, block, 1, 0);
        }
        // six, nine, noon, three, six and midnight; softly, and only as many as the hour asks for in a day of twenty minutes
        long hour = Math.floorDiv(Devotions.clock(level), 3000L);
        if (this.last >= 0 && hour != this.last) {
            int of = (int) Math.floorMod(hour, 8L);
            this.ring(block.faith == Faith.SATANIC ? of == 6 ? 3 : 0 : of == 4 ? 3 : of < 4 ? 1 : 0);
        }
        this.last = hour;
    }

    @Override
    public boolean triggerEvent(int id, int with) {
        if (id != 1) return super.triggerEvent(id, with);
        this.struck = 0;
        return true;
    }
}
