package dragonaether.portal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonaether.DragonAether;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Every door that burns, in both worlds. In the Aether they mend themselves, so that nobody is ever left without a way home; only a player can put one out there. */
@EventBusSubscriber(modid = DragonAether.ID)
public final class Doors extends SavedData {
    /** @param world where it stands */
    public record Door(Identifier world, SnowFrame frame) {
        static final Codec<Door> CODEC = RecordCodecBuilder.create(i -> i.group(Identifier.CODEC.fieldOf("world").forGetter(Door::world), SnowFrame.CODEC.fieldOf("frame").forGetter(Door::frame)).apply(i, Door::new));

        boolean in(Level level) {
            return level.dimension().identifier().equals(this.world);
        }
    }

    private static final Codec<Doors> CODEC = Door.CODEC.listOf().xmap(Doors::new, d -> List.copyOf(d.all));
    private static final SavedDataType<Doors> TYPE = new SavedDataType<>(DragonAether.id("doors"), Doors::new, CODEC, null);

    private final List<Door> all = new ArrayList<>();

    private Doors() {
    }

    private Doors(List<Door> all) {
        this.all.addAll(all);
    }

    public static Doors of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public List<Door> all() {
        return this.all;
    }

    public void add(ServerLevel level, SnowFrame frame) {
        this.all.removeIf(d -> d.in(level) && d.frame.corner().equals(frame.corner()));
        this.all.add(new Door(level.dimension().identifier(), frame));
        this.setDirty();
    }

    private void drop(Door door) {
        this.all.remove(door);
        this.setDirty();
    }

    /** The door of which this block is a part. */
    public @Nullable Door at(Level level, BlockPos pos) {
        return this.all.stream().filter(d -> d.in(level) && d.frame.has(pos)).findFirst().orElse(null);
    }

    /** The closest one that is remembered, whether it still stands or not; nothing is loaded for that. */
    @Nullable Door nearest(ServerLevel level, BlockPos to, int range) {
        return this.all.stream().filter(d -> d.in(level) && Math.max(Math.abs(d.frame.corner().getX() - to.getX()), Math.abs(d.frame.corner().getZ() - to.getZ())) <= range)
                .min(Comparator.comparingDouble(d -> d.frame.corner().distToCenterSqr(to.getX(), to.getY(), to.getZ()))).orElse(null);
    }

    /** Whether it burns, or can be put right again; otherwise it is forgotten. */
    boolean stands(ServerLevel level, Door door) {
        if (door.frame.lit(level) || DragonAether.here(level) && door.frame.mend(level)) return true;
        this.drop(door);
        return false;
    }

    /** The closest one to a place that still stands, or can be put right again; the height counts for little. */
    public Door closest(ServerLevel level, BlockPos to, int range) {
        List<Door> near = this.all.stream().filter(d -> d.in(level) && Math.max(Math.abs(d.frame.corner().getX() - to.getX()), Math.abs(d.frame.corner().getZ() - to.getZ())) <= range)
                .sorted(Comparator.comparingDouble(d -> d.frame.corner().distToCenterSqr(to.getX(), to.getY(), to.getZ()))).toList();
        for (Door door : near) {
            level.getChunk(door.frame.corner());
            if (door.frame.lit(level) || DragonAether.here(level) && door.frame.mend(level)) return door;
            this.drop(door);
        }
        return null;
    }

    /** One that somebody has built and lit with their own hands belongs to them, and they may break it. */
    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getPlayer() instanceof ServerPlayer)) return;
        Doors doors = of(level.getServer());
        Door door = doors.at(level, event.getPos());
        if (door != null && door.frame.border(false).contains(event.getPos())) doors.drop(door);
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % 100 != 37 || level.players().isEmpty()) return;
        Doors doors = of(level.getServer());
        for (Door door : List.copyOf(doors.all)) {
            if (!door.in(level) || !level.isLoaded(door.frame.corner()) || door.frame.lit(level)) continue;
            // out there it is forgotten; in here it comes back
            if (!DragonAether.here(level)) doors.drop(door);
            else if (door.frame.mend(level)) level.playSound(null, door.frame.middle(), dragonaether.Content.PORTAL_OPEN.get(), net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.2F);
        }
    }
}
