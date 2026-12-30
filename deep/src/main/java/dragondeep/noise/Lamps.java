package dragondeep.noise;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.block.Shy;
import dragondeep.block.WindowBlock;
import dragondeep.mob.DeepCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.function.Predicate;

/**
 * The lights of the Echo are afraid. When somebody is loud they go out around that place, one after the other, from the inside to the outside; when something hunts they go out along its way.
 * They come back when it has been quiet for a while. So one sees in the land itself what the string at the border of the screen says, and from where something comes.
 */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class Lamps {
    /** @param from the tick at which it begins, @param speed blocks each tick */
    private record Wave(long from, double speed, Vec3 at, Deque<BlockPos> next) {
    }

    private static final Predicate<Holder<PoiType>> LIGHTS = h -> h.is(Content.LIGHTS.getId());
    private static final List<Wave> WAVES = new ArrayList<>();
    /** so many may change in one tick */
    private static final int MOST = 5;

    private Lamps() {
    }

    /** They go out around a place. */
    public static void frighten(ServerLevel level, Vec3 at, double reach, double speed) {
        if (!DragonDeep.here(level) || WAVES.size() > 12) return;
        BlockPos middle = BlockPos.containing(at);
        ArrayDeque<BlockPos> all = new ArrayDeque<>();
        level.getPoiManager().getInRange(LIGHTS, middle, (int) Math.ceil(reach), PoiManager.Occupancy.ANY).map(PoiRecord::getPos).sorted(Comparator.comparingDouble(p -> p.distToCenterSqr(at))).limit(220).forEach(all::add);
        if (!all.isEmpty()) WAVES.add(new Wave(level.getGameTime(), speed, at, all));
    }

    /** Whether a light at this place had better stay out. */
    public static boolean danger(ServerLevel level, BlockPos pos) {
        for (ServerPlayer p : level.players()) if (!p.isSpectator() && Noise.of(p) > 34 && p.blockPosition().closerThan(pos, 8 + Noise.of(p) * 0.2)) return true;
        return !level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(pos).inflate(12), m -> m instanceof Dark d && d.dark()).isEmpty();
    }

    /** Whoever puts them out by coming near. */
    public interface Dark {
        boolean dark();
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !DragonDeep.here(level)) return;
        long now = level.getGameTime();
        int left = MOST;
        for (var i = WAVES.iterator(); i.hasNext() && left > 0; ) {
            Wave w = i.next();
            double r = (now - w.from) * w.speed;
            while (left > 0 && !w.next.isEmpty() && w.next.peek().distToCenterSqr(w.at) <= r * r) {
                BlockPos p = w.next.poll();
                if (!level.isLoaded(p)) continue;
                BlockState s = level.getBlockState(p);
                if (!(s.getBlock() instanceof Shy) || !s.getValue(Shy.LIT)) continue;
                Shy.shut(level, p, s);
                left--;
                if (level.getRandom().nextInt(3) == 0) level.playSound(null, p, Content.LIGHT_OUT.get(), SoundSource.BLOCKS, 0.5F, 0.8F + level.getRandom().nextFloat() * 0.4F);
            }
            if (w.next.isEmpty()) i.remove();
        }
        // whoever hunts carries the dark with it, and those behind the windows step back from who comes near
        if (now % 16 == 0) for (ServerPlayer p : level.players()) {
            for (DeepCreature m : level.getEntitiesOfClass(DeepCreature.class, p.getBoundingBox().inflate(48, 24, 48), DeepCreature::dark)) frighten(level, m.position(), 10, 1);
            level.getPoiManager().getInRange(LIGHTS, p.blockPosition(), 19, PoiManager.Occupancy.ANY).map(PoiRecord::getPos).toList().forEach(at -> {
                BlockState s = level.getBlockState(at);
                if (s.getBlock() instanceof WindowBlock && s.getValue(WindowBlock.WHO)) WindowBlock.leave(level, at, s);
            });
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        WAVES.clear();
    }
}
