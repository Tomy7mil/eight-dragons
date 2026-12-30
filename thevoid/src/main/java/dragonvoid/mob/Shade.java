package dragonvoid.mob;

import dragonvoid.DragonVoid;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.rig.RigMob;
import dragonvoid.Content;
import org.jspecify.annotations.Nullable;

/** Somebody it has eaten, as it remembers them: black, with a light in the eyes that was never theirs. It does one thing that they used to do, and is gone. What that does is for {@link VoidFight}. */
public class Shade extends RigMob {
    public enum Whose {
        ZEUS("clap", 34), ODIN("throw", 32), HONDURA("slam", 58);

        final String move;
        final int length;

        Whose(String move, int length) {
            this.move = move;
            this.length = length;
        }

        String rig() {
            return DragonVoid.ID + ":shade_" + this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** ticks from its coming to what it does */
    static final int WAIT = 22;
    private int left = 200;
    private String move = "";
    /** where a copy of the shadow rushes to, a part of the way every tick */
    private Vec3 dash = Vec3.ZERO;
    static final int CROUCHES = 22, RUSHES = 14;

    public Shade(EntityType<? extends Shade> type, Level level) {
        super(type, level, Whose.ZEUS.rig());
        this.setNoGravity(true);
        this.noPhysics = true;
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 100);
    }

    static Shade come(ServerLevel level, Whose whose, Vec3 at, Vec3 look) {
        Shade one = Content.SHADE.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (one == null) return null;
        Vec3 way = look.subtract(at);
        float yaw = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90;
        one.snapTo(at.x, at.y, at.z, yaw, 0);
        one.yBodyRot = yaw;
        one.setYHeadRot(yaw);
        one.shape(whose.rig());
        one.move = whose.move;
        one.left = WAIT + whose.length + 16;
        level.addFreshEntity(one);
        return one;
    }

    /** The shadow is not alone: something that looks like it, half as large, crouches and rushes along a line. */
    static @Nullable Shade copy(ServerLevel level, Vec3 at, Vec3 way) {
        Shade one = Content.SHADE.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (one == null) return null;
        float yaw = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90;
        one.snapTo(at.x, at.y, at.z, yaw, 0);
        one.yBodyRot = yaw;
        one.setYHeadRot(yaw);
        one.shape(TheVoid.SHADOW);
        one.getAttribute(Attributes.SCALE).setBaseValue(0.5);
        one.dash = way;
        one.left = CROUCHES + RUSHES + 6;
        one.play("lunge");
        level.addFreshEntity(one);
        return one;
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public int shimmer() {
        return 10;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.tickCount == WAIT && !this.move.isEmpty()) this.play(this.move);
        if (this.dash.lengthSqr() > 0 && this.tickCount > CROUCHES && this.tickCount <= CROUCHES + RUSHES) this.setPos(this.position().add(this.dash));
        if (--this.left <= 0) {
            olympus.net.Payloads.fx(level, olympus.net.FxKind.SUMMON, olympus.Theme.BLOOD, this.position(), 2.4F, 22);
            this.discard();
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    /** It does not walk, and it does not fall. */
    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public void travel(Vec3 way) {
        this.setDeltaMovement(Vec3.ZERO);
    }

    /** Nobody wastes a blow on it. */
    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean isInvulnerable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity entity) {
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }
}
