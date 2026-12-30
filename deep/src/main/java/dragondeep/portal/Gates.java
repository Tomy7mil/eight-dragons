package dragondeep.portal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragondeep.DragonDeep;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** All doors that have been opened, and where each one leads. */
public final class Gates extends SavedData {
    /** One door: the frame above, and the one below once somebody has gone through. */
    public static final class Gate {
        static final Codec<Frame> FRAME = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("corner").forGetter(Frame::corner), Direction.Axis.CODEC.fieldOf("wide").forGetter(Frame::wide), Codec.INT.fieldOf("width").forGetter(Frame::width), Codec.INT.fieldOf("height").forGetter(Frame::height)).apply(i, Frame::new));
        static final Codec<Gate> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("world").forGetter(g -> g.world), FRAME.fieldOf("above").forGetter(g -> g.above), FRAME.optionalFieldOf("below").forGetter(g -> Optional.ofNullable(g.below)), Codec.INT.optionalFieldOf("waking", 0).forGetter(g -> g.waking),
                Codec.STRING.optionalFieldOf("by", "").forGetter(g -> g.by)).apply(i, (w, a, b, t, by) -> new Gate(w, a, b.orElse(null), t, by)));

        /** where its upper half stands */
        public final String world;
        public final Frame above;
        public @Nullable Frame below;
        /** ticks until it is open, 0 when it is */
        int waking;
        public final String by;

        Gate(String world, Frame above, @Nullable Frame below, int waking, String by) {
            this.world = world;
            this.above = above;
            this.below = below;
            this.waking = waking;
            this.by = by;
        }

        public boolean open() {
            return this.waking == 0;
        }
    }

    private static final Codec<Gates> CODEC = Gate.CODEC.listOf().xmap(Gates::new, g -> List.copyOf(g.all));
    private static final SavedDataType<Gates> TYPE = new SavedDataType<>(DragonDeep.id("gates"), Gates::new, CODEC, null);

    private final List<Gate> all = new ArrayList<>();

    private Gates() {
    }

    private Gates(List<Gate> all) {
        this.all.addAll(all);
    }

    public static Gates of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** Whether a place in the Echo is close to a yard. */
    public static boolean yard(net.minecraft.server.level.ServerLevel level, BlockPos pos, double around) {
        if (!DragonDeep.here(level)) return false;
        for (Gate g : of(level.getServer()).all) if (g.below != null && g.below.middle().closerThan(pos, around)) return true;
        return false;
    }

    public List<Gate> all() {
        return this.all;
    }

    void add(Gate gate) {
        this.all.removeIf(g -> g.world.equals(gate.world) && g.above.corner().equals(gate.above.corner()));
        this.all.add(gate);
        this.setDirty();
    }

    /** The door whose upper frame has this block, or the closest one around. */
    public @Nullable Gate above(String world, BlockPos pos) {
        return this.all.stream().filter(g -> g.world.equals(world) && g.above.middle().closerThan(pos, 48)).min(Comparator.comparingDouble(g -> g.above.middle().distSqr(pos))).orElse(null);
    }

    /** The door of whose lower frame this is a part. */
    public @Nullable Gate below(BlockPos pos) {
        return this.all.stream().filter(g -> g.below != null).min(Comparator.comparingDouble(g -> g.below.middle().distSqr(pos))).orElse(null);
    }
}
