package dragonrealms.bond.client;

import dragonrealms.bond.Orders;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What the player looks at when an order is given, past those who go along. @param hit whether there is a block at all; top: looked at from above; pitch: how far down the eyes look, in degrees */
record Aim(@Nullable Entity entity, BlockPos at, boolean hit, boolean top, Direction dir, float pitch) {
    static Aim now() {
        Minecraft mc = Minecraft.getInstance();
        Vec3 eye = mc.player.getEyePosition(), end = eye.add(mc.player.getLookAngle().scale(46));
        BlockHitResult block = mc.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(mc.player, eye, end, mc.player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1), e -> !e.isSpectator() && e != mc.player.getVehicle() && !(e instanceof dragonrealms.bond.Companion) && !(e instanceof Player), eye.distanceToSqr(end));
        boolean there = block.getType() != HitResult.Type.MISS;
        return new Aim(hit == null ? null : hit.getEntity(), there ? block.getBlockPos() : mc.player.blockPosition(), there, there && block.getDirection() == Direction.UP, mc.player.getDirection(), mc.player.getXRot());
    }

    int id() {
        return this.entity == null ? -1 : this.entity.getId();
    }

    /** Which way the pick goes: see {@link Orders#MINE}. 0 straight on, 1 down, 2 up, 3 and 4 in steps down and up */
    int way() {
        return this.pitch > 62 ? 1 : this.pitch < -62 ? 2 : this.pitch > 27 ? 3 : this.pitch < -27 ? 4 : 0;
    }
}
