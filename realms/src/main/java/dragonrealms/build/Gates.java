package dragonrealms.build;

import dragonrealms.DragonRealms;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** The portcullis at the main gate of a city. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Gates {
    /** ticks that each row of it takes */
    private static final int PACE = 8;

    private record Way(ServerLevel level, BlockPos gate) {
    }

    /** those that are moving, and whether they go up */
    private static final Map<Way, Boolean> MOVING = new HashMap<>();

    private Gates() {
    }

    /** the middle of the threshold of the main gate, where one stands */
    public static BlockPos pos(Realm realm) {
        return CityShape.at(realm, 0, 1, CityShape.wall(realm.kind()));
    }

    /** on the road, some steps before the main gate */
    public static BlockPos outside(Realm realm) {
        return CityShape.at(realm, 0, 1, CityShape.wall(realm.kind()) + 13);
    }

    /** The middles of the thresholds of all gates; the first one is the main gate. */
    public static List<BlockPos> all(Realm realm) {
        return CityShape.gates(realm);
    }

    /** in the street behind the main gate */
    public static BlockPos inside(Realm realm) {
        return CityShape.at(realm, 0, 1, CityShape.wall(realm.kind()) - 9);
    }

    /** Lets it down or pulls it up, a row after another. May be called as often as one likes; does nothing where nobody is. */
    public static void set(ServerLevel level, Realm realm, boolean open) {
        if (realm.kind().walled()) for (BlockPos gate : all(realm)) set(level, gate, open);
    }

    private static void set(ServerLevel level, BlockPos gate, boolean open) {
        if (!level.isLoaded(gate) || !level.isLoaded(gate.offset(2, 0, 2)) || !level.isLoaded(gate.offset(-2, 0, -2))) return;
        // the last row stays where it can be seen
        if (row(level, gate, CityShape.GATE_HIGH - 1) && row(level, gate, 0) != open) return;
        MOVING.put(new Way(level, gate), open);
    }

    private static boolean row(ServerLevel level, BlockPos gate, int up) {
        return level.getBlockState(gate.above(up)).is(Builds.GATE.get());
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || MOVING.isEmpty() || level.getGameTime() % PACE != 0) return;
        for (Iterator<Map.Entry<Way, Boolean>> it = MOVING.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Way, Boolean> entry = it.next();
            if (entry.getKey().level != level) continue;
            if (!level.isLoaded(entry.getKey().gate) || step(level, entry.getKey().gate, entry.getValue())) it.remove();
        }
    }

    @SubscribeEvent
    public static void onStop(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        MOVING.clear();
    }

    /** @return whether it has got there */
    private static boolean step(ServerLevel level, BlockPos gate, boolean open) {
        int lowest = CityShape.GATE_HIGH;
        while (lowest > 0 && row(level, gate, lowest - 1)) lowest--;
        int next = open ? lowest + 1 : lowest - 1;
        if (next < 0 || next >= CityShape.GATE_HIGH) return true;
        Direction.Axis axis = level.getBlockState(gate.above(CityShape.GATE_HIGH)).getOptionalValue(GateBlock.AXIS).orElseGet(() -> broad(level, gate));
        BlockState bars = Builds.GATE.get().defaultBlockState().setValue(GateBlock.AXIS, axis);
        for (int side = -CityShape.GATE; side <= CityShape.GATE; side++) for (int y = Math.min(next, lowest); y <= Math.max(next, lowest) && y < CityShape.GATE_HIGH; y++) {
            BlockPos at = gate.offset(axis == Direction.Axis.X ? side : 0, y, axis == Direction.Axis.Z ? side : 0);
            level.setBlock(at, y < next ? Blocks.AIR.defaultBlockState() : bars.setValue(GateBlock.BOTTOM, y == next), Block.UPDATE_ALL);
        }
        level.playSound(null, gate.above(3), next == 0 ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 1.6F, 0.6F);
        return next == (open ? CityShape.GATE_HIGH - 1 : 0);
    }

    /** the walls at both sides of the opening tell how it lies */
    private static Direction.Axis broad(ServerLevel level, BlockPos gate) {
        return level.getBlockState(gate.offset(CityShape.GATE + 1, 1, 0)).isSolidRender() ? Direction.Axis.X : Direction.Axis.Z;
    }
}
