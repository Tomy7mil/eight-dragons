package dragondeep.noise;

import dragondeep.Config;
import dragondeep.DragonDeep;
import dragondeep.mob.Creatures;
import dragondeep.mob.StillOne;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Who puts the still one at the border of the fog: far away the first time, a little nearer after each time it was seen. */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class Figures {
    private static final class Haunt {
        int wait = 2400, step, here;
        @Nullable
        StillOne one;
    }

    private static final Map<UUID, Haunt> HAUNTS = new HashMap<>();

    private Figures() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        if (!DragonDeep.here(p.level())) {
            Haunt h = HAUNTS.get(p.getUUID());
            if (h != null) h.here = 0;
            return;
        }
        Haunt h = HAUNTS.computeIfAbsent(p.getUUID(), _ -> new Haunt());
        h.here += 10;
        // the first minute belongs to the silence: whoever strays about there by nature and has noticed nobody was never there
        if (h.here < ARRIVED && !p.isSpectator()) p.level().getEntitiesOfClass(dragondeep.mob.DeepCreature.class, p.getBoundingBox().inflate(56, 32, 56), dragondeep.mob.DeepCreature::strays).forEach(net.minecraft.world.entity.Entity::discard);
        double eerie = Config.EERIENESS.get();
        if (p.isSpectator() || !Config.FIGURES.get() || eerie <= 0.05) return;
        if (h.one != null) {
            if (!h.one.isRemoved()) return;
            if (h.one.seen()) h.step = Math.min(6, h.step + 1);
            h.one = null;
            // the eerier the more often: five minutes on the average as it was meant, half of that at most
            h.wait = (int) ((3000 + p.getRandom().nextInt(4200)) / Math.max(0.4, eerie));
        }
        if ((h.wait -= 10) > 0) return;
        h.wait = 100;
        ServerLevel level = p.level();
        if (Noise.calm(level, p.blockPosition()) || Noise.of(p) > 50 || p.getHealth() < p.getMaxHealth() * 0.4F || elsewhere(level, p)) return;
        if (!level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(40), m -> m.getTarget() == p).isEmpty()) return;
        // whoever has just come through the frame, and those beside them, are let alone for a while
        if (arriving(level, p.blockPosition(), 80)) return;
        h.one = stand(level, p, 46 - h.step * 5);
        if (h.one == null) h.wait = 60;
    }

    /** It does not come for a while: something else has just been seen. */
    static void later(ServerPlayer p, int ticks) {
        Haunt h = HAUNTS.get(p.getUUID());
        if (h != null) h.wait = Math.max(h.wait, ticks);
    }

    /** ticks after the crossing in which nobody is visited */
    private static final int ARRIVED = 1300;

    /** Whether somebody close to a place has only just come through a frame. */
    public static boolean arriving(ServerLevel level, net.minecraft.core.Vec3i at, double around) {
        for (ServerPlayer q : level.players()) if (q.blockPosition().closerThan(at, around) && (!HAUNTS.containsKey(q.getUUID()) || HAUNTS.get(q.getUUID()).here < ARRIVED)) return true;
        return false;
    }

    /** Somebody great is being fought close by: there is enough to be afraid of. */
    public static boolean elsewhere(ServerLevel level, ServerPlayer p) {
        return !level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(70), m -> m.is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES) && (!(m instanceof dragondeep.mob.Hondura h) || h.dark())).isEmpty();
    }

    /** For trying it out: at once, at that distance. */
    public static @Nullable StillOne stand(ServerLevel level, ServerPlayer p, double far) {
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        for (int i = 0; i < 60; i++) {
            // from afar it may appear before one's eyes, the fog hides that; from close by only behind one's back
            double turn = far > 32 ? (p.getRandom().nextDouble() - 0.5) * 1.5 : Math.PI + (p.getRandom().nextDouble() - 0.5) * 1.6;
            Vec3 way = look.yRot((float) turn), at = p.position().add(way.scale(far + p.getRandom().nextDouble() * 5 - 2));
            BlockPos.MutableBlockPos q = BlockPos.containing(at.x, p.getY() + 14, at.z).mutable();
            if (!level.isLoaded(q)) continue;
            for (int down = 0; down < 34; down++, q.move(0, -1, 0)) {
                if (!level.getBlockState(q.below()).isSolidRender() || !level.getBlockState(q).getCollisionShape(level, q).isEmpty()) continue;
                Vec3 foot = Vec3.atBottomCenterOf(q);
                if (!level.noCollision(Creatures.STILL_ONE.get().getDimensions().makeBoundingBox(foot))) break;
                // the whole of it must be seen
                boolean seen = true;
                for (double y : new double[]{0.6, 4}) seen &= level.clip(new ClipContext(p.getEyePosition(), foot.add(0, y, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
                if (!seen) break;
                StillOne one = Creatures.STILL_ONE.get().create(level, EntitySpawnReason.EVENT);
                if (one == null) return null;
                one.snapTo(foot.x, foot.y, foot.z, 0, 0);
                one.watch(p, Math.max(7, far * 0.42));
                level.addFreshEntity(one);
                return one;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Haunt h = HAUNTS.remove(event.getEntity().getUUID());
        if (h != null && h.one != null) h.one.discard();
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        HAUNTS.clear();
    }
}
