package dragonrealms.bond;

import dragonrealms.DragonRealms;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** When the player takes a boat and there is no seat left, they put one of their own into the water and row beside it; the next one gets in with them. It goes back into the bag on the other shore. */
@EventBusSubscriber(modid = DragonRealms.ID)
final class Skiff {
    private static final String TAG = "dragon_realms_skiff";

    private Skiff() {
    }

    static boolean ours(Entity seat) {
        return seat instanceof AbstractBoat && seat.entityTags().contains(TAG);
    }

    /** Now and then while the player sits in a boat without room: gets hold of one. */
    static boolean board(ServerLevel level, Companion who, AbstractBoat lead) {
        if (!BondConfig.HANDS.get() || who.isPassenger() || lead.onGround()) return false;
        for (AbstractBoat b : level.getEntitiesOfClass(AbstractBoat.class, who.getBoundingBox().inflate(4, 2, 4), b -> ours(b) && b.getPassengers().size() == 1 && b.getFirstPassenger() instanceof Companion c && c.lead() == who.lead())) return who.startRiding(b);
        BlockPos at = null;
        for (BlockPos p : BlockPos.betweenClosed(who.blockPosition().offset(-3, -2, -3), who.blockPosition().offset(3, 1, 3))) {
            if (!level.getFluidState(p).is(FluidTags.WATER) || !level.getFluidState(p).isSource() || !level.getBlockState(p.above()).isAir() || !level.getBlockState(p.above(2)).isAir()) continue;
            boolean wide = true;
            for (BlockPos n : BlockPos.betweenClosed(p.offset(-1, 0, -1), p.offset(1, 0, 1))) wide &= level.getFluidState(n).is(FluidTags.WATER) && level.getBlockState(n.above()).getCollisionShape(level, n.above()).isEmpty();
            if (wide && (at == null || p.distToCenterSqr(who.position()) < at.distToCenterSqr(who.position()))) at = p.immutable();
        }
        if (at == null || !level.getEntitiesOfClass(AbstractBoat.class, new AABB(at).inflate(0.6)).isEmpty()) return false;
        AbstractBoat boat = EntityTypes.SPRUCE_BOAT.create(level, EntitySpawnReason.EVENT);
        if (boat == null) return false;
        boat.snapTo(at.getX() + 0.5, at.getY() + 0.9, at.getZ() + 0.5, lead.getYRot(), 0);
        boat.addTag(TAG);
        boat.setPermanentlyInvulnerable(true);
        if (!level.addFreshEntity(boat)) return false;
        level.playSound(null, boat, SoundEvents.PLAYER_SPLASH, SoundSource.NEUTRAL, 0.5F, 1.2F);
        Quips.say(who, "boat", 2400);
        return who.startRiding(boat);
    }

    /** One tick at the oars. */
    static void row(ServerLevel level, Companion who, AbstractBoat boat, ServerPlayer lead) {
        // only who sits in front has the oars
        if (boat.getFirstPassenger() != who) {
            if (!(boat.getFirstPassenger() instanceof Companion)) who.stopRiding();
            return;
        }
        Entity theirs = lead == null ? null : lead.getVehicle();
        boolean afloat = theirs instanceof AbstractBoat, wet = boat.isInWater() || level.getFluidState(boat.blockPosition().below()).is(FluidTags.WATER);
        if (lead == null || !wet && who.tickCount % 10 == 0 && !afloat || !afloat && (lead.distanceToSqr(boat) < 16 || who.stride.stuck() > 60)) {
            leave(who, boat);
            return;
        }
        Vec3 to = afloat ? theirs.position().add(new Vec3(who.slot % 2 == 0 ? -2.7 : 2.7, 0, -1.6).yRot(-theirs.getYRot() * Mth.DEG_TO_RAD)) : lead.position();
        Vec3 way = to.subtract(boat.position()).horizontal();
        double far = way.length(), ahead = afloat ? who.stride.pace() : 0;
        float yaw = far < 1.6 && afloat ? theirs.getYRot() : (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        // round whatever is in the way
        if (who.stride.stuck() > 14) yaw += (who.stride.stuck() / 24 % 2 == 0 ? 70 : -70);
        float now = Mth.approachDegrees(boat.getYRot(), yaw, far < 1.6 ? 4 : 9);
        boat.setYRot(now);
        double v = Math.clamp(ahead + (far - 1.2) * 0.045, 0, 0.5);
        if (Math.abs(Mth.wrapDegrees(yaw - now)) > 60) v *= 0.35;
        Vec3 push = Vec3.directionFromRotation(0, now).scale(v), had = boat.getDeltaMovement();
        // the water takes a tenth of it away
        boat.setDeltaMovement(had.x + (push.x / 0.9 - had.x) * 0.35, had.y, had.z + (push.z / 0.9 - had.z) * 0.35);
        boat.setPaddleState(v > 0.04, v > 0.04);
        who.stride.rowed(v > 0.08 && had.horizontalDistance() < 0.03);
        if (who.tickCount % 50 == 0) who.getLookControl().setLookAt(lead, 20, 30);
    }

    /** Out of it, and the boat back into the bag. */
    static void leave(Companion who, Entity boat) {
        boolean last = boat.getPassengers().size() <= 1 || boat.getFirstPassenger() == who;
        for (Entity e : java.util.List.copyOf(boat.getPassengers())) if (last || e == who) e.stopRiding();
        who.stride.afresh();
        if (!last || boat.isRemoved()) return;
        if (boat.level() instanceof ServerLevel level) level.playSound(null, boat, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.5F, 0.7F);
        boat.discard();
    }

    /** Nobody finds one of theirs in the water when the world comes back. */
    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().entityTags().contains(TAG)) event.setCanceled(true);
    }
}
