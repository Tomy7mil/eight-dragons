package dragonaether.portal;

import dragonaether.DragonAether;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What is done on the other side while somebody still stands in the light: the land is loaded there by those who load land, and a place for a new door is looked for a bit in every tick.
 * So nobody who plays has to stand still when the crossing itself comes. Whoever steps in before everything is ready waits in the light until it is.
 */
@EventBusSubscriber(modid = DragonAether.ID)
final class Ahead {
    /** chunks around the place that are loaded: enough for the widest search */
    private static final int AROUND = 3;
    /** how long a tick may search, in nanoseconds; ticks that somebody waits at most beyond what a portal takes; ticks after which who has stepped out again is forgotten */
    private static final long SLICE = 2_500_000;
    private static final int PATIENCE = 300, FORGETS = 60;
    private static final Map<UUID, Ahead> ALL = new HashMap<>();

    private final ServerLevel there;
    final BlockPos to;
    private final Direction.Axis wide;
    private long begun, last;
    private Doors.@Nullable Door door;
    private @Nullable Search search;
    private boolean ready;

    private Ahead(ServerLevel there, BlockPos to, Direction.Axis wide, long now) {
        this.there = there;
        this.to = to;
        this.wide = wide;
        this.begun = this.last = now;
    }

    /** Every tick while somebody is in the light. */
    static void tick(ServerLevel level, ServerPlayer player, BlockPos pos) {
        if (player.isOnPortalCooldown()) return;
        ServerLevel there = Crossing.other(level);
        if (there == null) return;
        long now = level.getServer().getTickCount();
        Ahead ahead = ALL.get(player.getUUID());
        if (ahead != null && ahead.last == now) return;
        BlockPos to = Crossing.goal(level, there, player);
        if (ahead == null || ahead.there != there || now - ahead.last > FORGETS || Math.max(Math.abs(ahead.to.getX() - to.getX()), Math.abs(ahead.to.getZ() - to.getZ())) > 24)
            ALL.put(player.getUUID(), ahead = new Ahead(there, to, level.getBlockState(pos).getOptionalValue(AetherPortalBlock.AXIS).orElse(Direction.Axis.X), now));
        ahead.last = now;
        ahead.work();
    }

    private void load(BlockPos at, int around) {
        this.there.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(at), around);
    }

    private boolean loaded(BlockPos at, int around) {
        ChunkPos c = ChunkPos.containing(at);
        for (int x = -around; x <= around; x++) for (int z = -around; z <= around; z++) if (this.there.getChunkSource().getChunkNow(c.x() + x, c.z() + z) == null) return false;
        return true;
    }

    private void work() {
        if (this.ready) {
            // it stays loaded as long as somebody waits
            if ((this.last - this.begun) % 100 == 0) this.load(this.door == null ? this.to : this.door.frame().corner(), this.door == null ? AROUND : 1);
            return;
        }
        Doors doors = Doors.of(this.there.getServer());
        if (this.search == null) {
            Doors.Door next = doors.nearest(this.there, this.to, Crossing.range(this.there));
            if (next != null) {
                if (!next.equals(this.door)) this.load(next.frame().corner(), 1);
                this.door = next;
                // one that does not stand any more is forgotten, and in the next tick it is the turn of another
                if (this.loaded(next.frame().corner(), 1)) this.ready = doors.stands(this.there, next);
                return;
            }
            this.door = null;
            this.load(this.to, AROUND);
            this.search = new Search(this.there, this.to, this.wide);
        }
        if (this.loaded(this.to, AROUND)) this.ready = this.search.go(System.nanoTime() + SLICE);
    }

    static boolean waits(ServerPlayer player) {
        Ahead ahead = ALL.get(player.getUUID());
        return ahead != null && !ahead.ready && ahead.last - ahead.begun < PATIENCE;
    }

    /** What was found for somebody, once; null if nothing has been looked for, or not to its end. */
    static @Nullable Search found(ServerPlayer player, ServerLevel there) {
        Ahead ahead = ALL.remove(player.getUUID());
        return ahead != null && ahead.ready && ahead.there == there ? ahead.search : null;
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        ALL.clear();
    }
}
